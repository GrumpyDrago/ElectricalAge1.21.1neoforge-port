package mods.eln.gridnode.sectionalizer

import mods.eln.Eln
import mods.eln.compat.*
import mods.eln.compat.client.GL11
import mods.eln.generic.GenericItemUsingDamageDescriptor
import mods.eln.gridnode.GridDescriptor
import mods.eln.gridnode.GridElement
import mods.eln.gridnode.GridRender
import mods.eln.i18n.I18N.tr
import mods.eln.item.Lockable
import mods.eln.item.Lockout
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.Obj3D
import mods.eln.misc.Utils
import mods.eln.misc.UtilsClient
import mods.eln.node.ComputerControllable
import mods.eln.node.ElnAlarms
import mods.eln.node.NodePeriodicPublishProcess
import mods.eln.node.transparent.TransparentNode
import mods.eln.node.transparent.TransparentNodeDescriptor
import mods.eln.node.transparent.TransparentNodeEntity
import mods.eln.sim.ArcFlash
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.IProcess
import mods.eln.sim.ThermalLoad
import mods.eln.sim.mna.component.Resistor
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sim.process.destruct.VoltageStateWatchDog
import mods.eln.sim.process.destruct.WorldExplosion
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import mods.eln.sixnode.protection.OvercurrentRelayLogic
import mods.eln.sixnode.protection.TripCurve
import mods.eln.sound.SoundCommand
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import kotlin.math.abs
import kotlin.math.max

/**
 * Protection out on the distribution lines, so that a fault on one street does not black out the whole town:
 *
 * - A **recloser** is a breaker on a pole: on a fault it trips, waits and closes again, up to three times, which
 *   clears most passing faults (a branch, lightning), and then locks out until someone resets it.
 * - A **fuse cutout** blows on a fault and its fuse tube drops open and hangs there, so a line worker sees from the
 *   ground which one went; they put a new fuse in with a hook stick.
 *
 * - A **faulted circuit indicator** never opens: it watches the current through it, and when a fault current passes
 *   its red lamp flashes, until the line has been back on for a while or someone resets it. The fault is beyond the
 *   last one flashing, before the first one dark: line workers walk the line to find it, or read the grid map.
 *
 * All are utility poles for 12.8 kV lines with a supply side and a load side: the first line linked to one is its
 * supply, the lines linked after it are the load.
 */
class SectionalizerDescriptor(
    name: String, poleObj: Obj3D, private val deviceObj: Obj3D, cableDescriptor: ElectricalCableDescriptor,
    val recloser: Boolean,
    val voltage: Double,
    val ratedCurrent: Double,
    /** A faulted circuit indicator: it never opens, and flags fault currents. */
    val indicator: Boolean = false
) : GridDescriptor(name, poleObj, SectionalizerElement::class.java, SectionalizerRender::class.java, "textures/wire.png", cableDescriptor, 40) {
    private val body = deviceObj.getPart("body")
    private val closedLamp = deviceObj.getPart("lampclosed")
    private val openLamp = deviceObj.getPart("lampopen")
    private val tube = deviceObj.getPart("tube")
    private val lens = deviceObj.getPart("lens")
    private val lamp = deviceObj.getPart("lamp")

    /** The resistance and heat of a line at this voltage, like the conductor of a utility pole. */
    val conductor = ElectricalCableDescriptor("$name conductor", cableDescriptor.render, "", false).apply {
        setPhysicalConstantLikeNormalCable(voltage, voltage * ratedCurrent, 0.0005, voltage * 1.3, voltage * ratedCurrent * 1.2,
            40.0, Eln.cableWarmLimit, -100.0, Eln.cableHeatingTime, Eln.cableThermalConductionTao)
    }

    fun drawDevice(closed: Boolean, blinking: Boolean) {
        body?.draw()
        if (indicator) {
            // Blinking: it has seen a fault. Its lamp flashes, a short flash every second, as real ones do.
            if (blinking && System.currentTimeMillis() % 1000 < 250) UtilsClient.drawLight(lamp) else lens?.draw()
        } else if (recloser) {
            if (closed) UtilsClient.drawLight(closedLamp) else dim(closedLamp)
            if (!closed && (!blinking || System.currentTimeMillis() / 400 % 2 == 0L)) UtilsClient.drawLight(openLamp) else dim(openLamp)
        } else {
            // A blown cutout's tube swings down and hangs from its hinge.
            tube?.draw(if (closed) 0f else tube.getFloat("alphaOpen"), 0f, 0f, 1f)
        }
    }

    private fun dim(part: Obj3D.Obj3DPart?) {
        if (part == null) return
        GL11.glColor4f(0.3f, 0.3f, 0.3f, 1f)
        part.draw()
        GL11.glColor4f(1f, 1f, 1f, 1f)
    }

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.add(tr("A utility pole for %1$ kV lines, rated %2$ A.", Utils.plotValue(voltage / 1000), Utils.plotValue(ratedCurrent)))
        list.add(tr("Link its supply first: later lines are its load."))
        if (indicator) list.addAll(tr("Never opens. Its red lamp flashes once a fault\ncurrent has passed it: the fault is beyond the\nlast one flashing. It resets when the line has\nbeen back on for 30 s, or used with an empty hand.").split("\n"))
        else if (recloser) list.addAll(tr("Trips on a fault and closes again up to\nthree times, then locks out. Use it with an\nempty hand to open it, or to reset it.").split("\n"))
        else list.addAll(tr("Its fuse blows on a fault and hangs open.\nUse a hook stick on it, with a cutout fuse\nin your inventory, to put a new one in.").split("\n"))
    }
}

class SectionalizerElement(node: TransparentNode, descriptor: TransparentNodeDescriptor) :
    GridElement(node, descriptor, (descriptor as GridDescriptor).connectRange), Lockable, ComputerControllable {
    private val desc = descriptor as SectionalizerDescriptor

    val supplyLoad = NbtElectricalLoad("supplyLoad")
    val loadLoad = NbtElectricalLoad("loadLoad")
    val contact = Resistor(supplyLoad, loadLoad)
    /** The recloser's relay; the cutout uses only its open and closed state. */
    val relay = OvercurrentRelayLogic().apply {
        defaultPickup = desc.ratedCurrent
        curve = TripCurve.STANDARD_INVERSE
        tms = 0.1
        instantaneous = 6.0
        recloseShots = if (desc.recloser) 3 else 0
        recloseDelay = 3.0
        close()
    }
    /** How far the cutout's fuse element is to melting, 0 to 1. */
    private var fuseHeat = 0.0
    var blown = false
        private set
    private var wasClosed = true
    /** The indicator has seen a fault current, of [faultCurrent] A. */
    var faultSeen = false
        private set
    var faultCurrent = 0.0
        private set
    private var resetTimer = 0.0

    override val lockout = Lockout()

    init {
        electricalLoadList.add(supplyLoad)
        electricalLoadList.add(loadLoad)
        electricalComponentList.add(contact)
        electricalComponentList.add(Resistor(supplyLoad, null).apply { resistance = 1e7 })
        electricalComponentList.add(Resistor(loadLoad, null).apply { resistance = 1e7 })
        slowProcessList.add(VoltageStateWatchDog(supplyLoad).setNominalVoltage(desc.voltage).setDestroys(WorldExplosion(this).cableExplosion()))
        electricalProcessList.add(IProcess { dt -> step(dt) })
        slowProcessList.add(NodePeriodicPublishProcess(node, 2.0, 1.0))
    }

    val closed get() = if (desc.indicator) true else if (desc.recloser) relay.closed && !lockout.isLocked else !blown && relay.closed && !lockout.isLocked

    private fun step(dt: Double) {
        if (desc.indicator) {
            indicate(dt)
            return
        }
        val current = if (wasClosed) contact.current else 0.0
        if (desc.recloser) {
            relay.step(dt, current, lockout.isLocked)
        } else if (!blown && wasClosed) {
            // A fuse element heats with the square of the current; past ten times its rating it goes at once.
            val ratio = abs(current) / desc.ratedCurrent
            fuseHeat = if (ratio >= 10) 1.0 else if (ratio > 1.3) fuseHeat + dt * (ratio * ratio - 1) / FUSE_CONSTANT
            else max(0.0, fuseHeat - dt / 30)
            if (fuseHeat >= 1) {
                blown = true
                ElnAlarms.raise(this, "blown", "Fuse blown at %.0f A".format(abs(current)))
            }
        }
        apply(current)
    }

    /**
     * The indicator: a current past [FAULT_MULTIPLE] times the rating is a fault; it flags it at once. It resets when the
     * line has been back on, without a fault, for [RESET_TIME] seconds.
     */
    private fun indicate(dt: Double) {
        val current = abs(contact.current)
        if (current > desc.ratedCurrent * FAULT_MULTIPLE) {
            resetTimer = 0.0
            if (!faultSeen || current > faultCurrent) {
                if (!faultSeen) ElnAlarms.raise(this, "fault_passed", "Fault current passed: %.0f A".format(current))
                faultSeen = true
                faultCurrent = current
                needPublish()
            }
        } else if (faultSeen && abs(supplyLoad.voltage) > desc.voltage * 0.8) {
            resetTimer += dt
            if (resetTimer > RESET_TIME) resetIndicator()
        } else {
            resetTimer = 0.0
        }
    }

    fun resetIndicator() {
        faultSeen = false
        faultCurrent = 0.0
        resetTimer = 0.0
        needPublish()
    }

    private fun apply(current: Double = 0.0) {
        val c = closed
        if (c == wasClosed) return
        if (!c) {
            ArcFlash.interrupt(coordinate(), max(abs(supplyLoad.voltage), abs(loadLoad.voltage)), current, desc.ratedCurrent)
            if (desc.recloser && relay.state != OvercurrentRelayLogic.State.OPEN) {
                ElnAlarms.raise(this, "tripped", "Recloser tripped at %.0f A".format(relay.lastTripCurrent))
            }
        }
        wasClosed = c
        contact.resistance = if (c) CLOSED_RESISTANCE else OPEN_RESISTANCE
        play(SoundCommand(if (desc.recloser) "eln:recloser_operate" else "eln:cutout_operate")
            .mulVolume(1f, 0.7f).mediumRange())
        needPublish()
    }

    override fun lockoutChanged() {
        if (desc.indicator) return
        if (lockout.isLocked) relay.open()
        apply()
        needPublish()
    }

    /** Opens it, or closes (resets) it; false while locked out or blown. */
    fun operate(close: Boolean): Boolean {
        if (close) {
            if (lockout.isLocked || blown) return false
            relay.close()
        } else {
            relay.open()
        }
        apply(if (close) 0.0 else contact.current)
        return true
    }

    /** Puts a new fuse in a cutout. */
    fun refuse(): Boolean {
        if (desc.recloser || !blown) return false
        blown = false
        fuseHeat = 0.0
        relay.close()
        apply()
        return true
    }

    override fun onBlockActivated(player: Player, side: Direction, vx: Float, vy: Float, vz: Float): Boolean {
        if (player.worldObj.isClientSide) return false
        val held = player.currentEquippedItem
        if (desc.indicator) {
            if (held != null && !held.isEmpty) return super.onBlockActivated(player, side, vx, vy, vz)
            resetIndicator()
            Utils.addChatMessage(player, tr("Fault indicator reset."))
            return true
        }
        if (desc.recloser) {
            if (held != null && !held.isEmpty) return super.onBlockActivated(player, side, vx, vy, vz)
            operate(!relay.closed)
            Utils.addChatMessage(player, if (closed) tr("Recloser closed.") else tr("Recloser open."))
            return true
        }
        val hookStick = Eln.hookStickElement ?: return super.onBlockActivated(player, side, vx, vy, vz)
        if (held == null || !hookStick.checkSameItemStack(held)) return super.onBlockActivated(player, side, vx, vy, vz)
        if (blown || !relay.closed) {
            val fuse = Eln.cutoutFuseElement
            val slot = (0 until player.inventory.containerSize).firstOrNull { fuse != null && fuse.checkSameItemStack(player.inventory.getItem(it)) }
            if (blown && slot == null && !player.isCreativeMode) {
                Utils.addChatMessage(player, tr("You need a cutout fuse."))
                return true
            }
            if (blown) {
                if (slot != null && !player.isCreativeMode) player.inventory.getItem(slot).shrink(1)
                refuse()
            } else {
                operate(true)
            }
            Utils.addChatMessage(player, tr("Cutout closed."))
        } else {
            operate(false)
            Utils.addChatMessage(player, tr("Cutout opened."))
        }
        return true
    }

    // ---------------------------------------------------------------- Grid

    private fun linksOn(side: Direction) = gridLinkList.count { it.getSide(this) == side }

    /** The first line linked goes to the supply side; after that, lines go to the load side. */
    override fun gridSideVoltages(clicked: Direction): Map<Direction, Double?> =
        if (linksOn(front.left()) == 0) mapOf(front.left() to desc.voltage) else mapOf(front.right() to desc.voltage)

    override fun getGridElectricalLoad(side: Direction): ElectricalLoad? = when (side) {
        front.left() -> supplyLoad
        front.right() -> loadLoad
        else -> null
    }

    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? = null
    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? = null
    override fun getConnectionMask(side: Direction, lrdu: LRDU) = 0
    override fun thermoMeterString(side: Direction) = ""

    override fun initialize() {
        desc.conductor.applyTo(supplyLoad)
        desc.conductor.applyTo(loadLoad)
        wasClosed = closed
        contact.resistance = if (wasClosed) CLOSED_RESISTANCE else OPEN_RESISTANCE
        super.initialize()
    }

    private fun stateName(): String = when {
        desc.indicator -> if (faultSeen) tr("Fault passed: %1$ A", "%.0f".format(faultCurrent)) else tr("Normal")
        lockout.isLocked -> tr("Locked out")
        blown -> tr("Fuse blown")
        relay.state == OvercurrentRelayLogic.State.RECLOSING -> tr("Waiting to reclose")
        relay.state == OvercurrentRelayLogic.State.LOCKED_OUT -> tr("Tripped at %1$ A", "%.0f".format(relay.lastTripCurrent))
        relay.closed -> tr("Closed")
        else -> tr("Open")
    }

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        info[tr("State")] = stateName()
        info[tr("Current")] = Utils.plotAmpere("", abs(contact.current)) + " / " + Utils.plotAmpere("", desc.ratedCurrent)
        info[tr("Voltage")] = Utils.plotVolt("", supplyLoad.voltage)
        if (lockout.isLocked) info[tr("Lockout")] = lockout.describe()
        return info
    }

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            stream.writeBoolean(closed)
            // For an indicator, whether it flashes.
            stream.writeBoolean(if (desc.indicator) faultSeen else relay.state == OvercurrentRelayLogic.State.RECLOSING)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        if (nbt.contains("relay")) relay.readFromNBT(nbt.getCompound("relay"))
        relay.defaultPickup = desc.ratedCurrent
        blown = nbt.getBoolean("blown")
        fuseHeat = nbt.getDouble("fuseHeat")
        faultSeen = nbt.getBoolean("faultSeen")
        faultCurrent = nbt.getDouble("faultCurrent")
        lockout.readFromNBT(nbt)
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        nbt.put("relay", CompoundTag().also { relay.writeToNBT(it) })
        nbt.putBoolean("blown", blown)
        nbt.putDouble("fuseHeat", fuseHeat)
        nbt.putBoolean("faultSeen", faultSeen)
        nbt.putDouble("faultCurrent", faultCurrent)
        lockout.writeToNBT(nbt)
    }

    override fun computerValues(): Map<String, Any?> = if (desc.indicator) linkedMapOf(
        "state" to (if (faultSeen) "fault" else "normal"),
        "faultCurrent" to faultCurrent,
        "current" to abs(contact.current),
        "rating" to desc.ratedCurrent
    ) else linkedMapOf(
        "state" to (if (blown) "blown" else relay.state.name.lowercase()),
        "closed" to closed,
        "current" to abs(contact.current),
        "rating" to desc.ratedCurrent,
        "locked" to lockout.isLocked
    )

    override fun computerActions() = if (desc.indicator) listOf("reset(): puts its lamp out")
    else listOf("setClosed(closed): opens it, or closes (resets) it; false while locked out or blown")

    override fun computerCall(action: String, args: List<Any?>): Any? {
        if (desc.indicator && action == "reset") {
            resetIndicator()
            return true
        }
        if (action != "setClosed") throw IllegalArgumentException("no action $action")
        return operate(ComputerControllable.flag(args, 0, "closed"))
    }

    companion object {
        const val CLOSED_RESISTANCE = 0.01
        const val OPEN_RESISTANCE = 1e10
        /** Seconds; a cutout fuse blows in about 13 s at twice its rating. */
        const val FUSE_CONSTANT = 40.0
        /** An indicator flags a current past this multiple of its rating as a fault. */
        const val FAULT_MULTIPLE = 2.0
        /** Seconds the line has to be back on, without a fault, before an indicator resets. */
        const val RESET_TIME = 30.0
    }
}

class SectionalizerRender(entity: TransparentNodeEntity, descriptor: TransparentNodeDescriptor) : GridRender(entity, descriptor) {
    private val desc = descriptor as SectionalizerDescriptor
    private var closed = true
    private var reclosing = false

    override fun draw() {
        super.draw()
        desc.drawDevice(closed, reclosing)
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            closed = stream.readBoolean()
            reclosing = stream.readBoolean()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
}

/** A simple item: the hook stick, the cutout fuse. */
class SimpleToolDescriptor(name: String, private val text: String) : GenericItemUsingDamageDescriptor(name) {
    override fun addInformation(itemStack: ItemStack?, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(text.split("\n"))
    }
}
