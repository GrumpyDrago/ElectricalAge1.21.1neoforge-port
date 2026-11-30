package mods.eln.gridnode.substation

import mods.eln.Eln
import mods.eln.compat.client.GL11
import mods.eln.gridnode.GridDescriptor
import mods.eln.gridnode.GridElement
import mods.eln.gridnode.GridRender
import mods.eln.gui.GuiButtonEln
import mods.eln.gui.GuiHelper
import mods.eln.gui.GuiScreenEln
import mods.eln.gui.IGuiObject
import mods.eln.i18n.I18N.tr
import mods.eln.item.Lockable
import mods.eln.item.Lockout
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.ModelScreen
import mods.eln.misc.Obj3D
import mods.eln.misc.Utils
import mods.eln.misc.UtilsClient
import mods.eln.node.ComputerControllable
import mods.eln.node.NodeBase
import mods.eln.node.NodePeriodicPublishProcess
import mods.eln.node.transparent.TransparentNode
import mods.eln.node.transparent.TransparentNodeDescriptor
import mods.eln.node.transparent.TransparentNodeEntity
import mods.eln.sim.ArcFlash
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.IProcess
import mods.eln.sim.ThermalLoad
import mods.eln.sim.mna.component.Resistor
import mods.eln.sim.mna.component.VoltageSource
import mods.eln.sim.mna.process.TransformerInterSystemProcess
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import mods.eln.sixnode.protection.OvercurrentRelayLogic
import mods.eln.sixnode.protection.TripCurve
import mods.eln.sound.SoundCommand
import net.minecraft.client.gui.screens.Screen
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.Vec3
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import kotlin.math.abs
import kotlin.math.max

/**
 * A substation joins two levels of the grid through a transformer, with a circuit breaker on each side:
 *
 * - The distribution substation takes the 51.2 kV of T2 transmission lines (left) down to the 12.8 kV of T1
 *   distribution lines (right), for up to 2 MW.
 * - The step-up substation takes the 3.2 kV of a power station's supply cables (front, at the ground) up to 51.2 kV
 *   transmission lines (left), for up to 500 kW.
 *
 * Its breakers are protection relays: they trip on overcurrent (inverse time, at once on a short circuit) and close
 * again once by themselves, to clear passing faults. The transformer trips both on overheating or overvoltage, rather
 * than exploding, and a padlock locks both open.
 *
 * Its transformer has an on-load tap changer: [TAPS] taps either way of [TAP_STEP] each, which change its ratio
 * under load. On automatic it holds the voltage of the side it feeds (the low side of a distribution substation, the
 * high side of a step-up one) within [TAP_BAND] of its nominal voltage, a tap every [TAP_DELAY] seconds while it is
 * outside, as a real one's voltage regulating relay does. By hand, it stays on the tap it is set to.
 */
class SubstationDescriptor(
    name: String, obj: Obj3D, cableTexture: String, cableDescriptor: ElectricalCableDescriptor,
    val highVoltage: Double,
    val lowVoltage: Double,
    /** True when the low voltage side takes grid lines; false when it takes supply cables at the front. */
    val lowSideIsGrid: Boolean,
    val ratedPower: Double,
    private val lowCableOf: () -> ElectricalCableDescriptor?
) : GridDescriptor(name, obj, SubstationElement::class.java, SubstationRender::class.java, cableTexture, cableDescriptor, 96) , mods.eln.misc.PortLayout {
    /** A step-up substation's feeder bays, for the wiring overlay. */
    override fun portSpots(): List<mods.eln.misc.PortLabels.Spot> = if (lowSideIsGrid) emptyList() else
        listOf(mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.FRONT, mods.eln.misc.PortLabels.Kind.SUPPLY)) +
            FeederBays.bays.map { bay ->
                val rel = when (bay.side) {
                    Direction.ZN -> mods.eln.misc.PortLabels.Rel.LEFT
                    Direction.ZP -> mods.eln.misc.PortLabels.Rel.RIGHT
                    else -> mods.eln.misc.PortLabels.Rel.FRONT
                }
                mods.eln.misc.PortLabels.Spot(rel, mods.eln.misc.PortLabels.Kind.SUPPLY, back = bay.x, aside = bay.z)
            }

    val highCurrent get() = ratedPower / highVoltage
    val lowCurrent get() = ratedPower / lowVoltage
    val lowCable get() = lowCableOf()

    val lampHv = obj.getPart("lamphv")
    val tripHv = obj.getPart("triphv")
    val lampLv = obj.getPart("lamplv")
    val tripLv = obj.getPart("triplv")

    override fun rotationIsFixed() = true

    override fun hasCustomIcon() = true

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.add(tr("%1$ kV to %2$ kV, up to %3$ MW.", Utils.plotValue(highVoltage / 1000), Utils.plotValue(lowVoltage / 1000),
            Utils.plotValue(ratedPower / 1e6)))
        list.add(tr("Left: transmission lines (high voltage cable)."))
        if (lowSideIsGrid) list.add(tr("Right: distribution lines (high voltage cable)."))
        else list.add(tr("Front, at the ground: 3.2 kV supply cables."))
        list.add(tr("Each side has a protected circuit breaker."))
    }
}

class SubstationElement(node: TransparentNode, descriptor: TransparentNodeDescriptor) :
    GridElement(node, descriptor, (descriptor as GridDescriptor).connectRange), Lockable, ComputerControllable {
    private val desc = descriptor as SubstationDescriptor

    val highLoad = NbtElectricalLoad("highLoad")
    private val highWinding = NbtElectricalLoad("highWinding")
    private val lowWinding = NbtElectricalLoad("lowWinding")
    val lowLoad = NbtElectricalLoad("lowLoad")
    val highBreaker = Resistor(highLoad, highWinding)
    val lowBreaker = Resistor(lowWinding, lowLoad)
    private val highSource = VoltageSource("highSource", highWinding, null)
    private val lowSource = VoltageSource("lowSource", lowWinding, null)
    private val transformer = TransformerInterSystemProcess(highWinding, lowWinding, highSource, lowSource)

    /** The protection of each breaker: standard inverse, at the rated current, one reclose after five seconds. */
    val highRelay = relay(desc.highCurrent)
    val lowRelay = relay(desc.lowCurrent)

    /** The rise of the transformer's oil above ambient, in degrees: 50 at its rated load. */
    var oilRise = 0.0
        private set
    var overheated = false
        private set
    var overvoltage = false
        private set
    /** Energy passed from the high to the low side, in J; negative the other way. */
    var energy = 0.0
        private set

    override val lockout = Lockout()

    private var highWasClosed = false
    private var lowWasClosed = false

    /** The tap: 0 is the nominal ratio; each one up raises the voltage of the side it feeds by [TAP_STEP]. */
    var tap = 0
        private set
    /** On automatic, the tap changer holds the voltage of the side it feeds. */
    var tapAuto = true
        private set
    private var tapTimer = 0.0

    /** The side it regulates: the one it feeds. */
    private val regulatedLoad get() = if (desc.lowSideIsGrid) lowLoad else highLoad
    private val regulatedNominal get() = if (desc.lowSideIsGrid) desc.lowVoltage else desc.highVoltage

    /** Sets the ratio for [tap]: a distribution substation's low side goes up with it, a step-up one's high side. */
    private fun applyTap() {
        val nominal = desc.lowVoltage / desc.highVoltage
        val factor = 1 + tap * TAP_STEP
        transformer.setRatio(if (desc.lowSideIsGrid) nominal * factor else nominal / factor)
    }

    /** Moves the tap by [by], within its range, with the clunk of the tap changer; false at the end of its range. */
    fun moveTap(by: Int): Boolean {
        val next = (tap + by).coerceIn(-TAPS, TAPS)
        if (next == tap) return false
        tap = next
        applyTap()
        play(SoundCommand("minecraft:block.iron_door.close").mulVolume(0.6f, 0.55f).mediumRange())
        needPublish()
        return true
    }

    /** Sets the tap by hand, which takes the tap changer off automatic. */
    fun setTapByHand(to: Int) {
        tapAuto = false
        moveTap(to.coerceIn(-TAPS, TAPS) - tap)
        needPublish()
    }

    fun changeTapAuto(on: Boolean) {
        tapAuto = on
        tapTimer = 0.0
        needPublish()
    }

    /** The voltage regulating relay: a tap every [TAP_DELAY] seconds while the voltage it feeds is out of its band. */
    private fun regulate(dt: Double) {
        val v = abs(regulatedLoad.voltage)
        val nominal = regulatedNominal
        // Only on load: both breakers closed and the line it feeds at more than half its voltage.
        if (!tapAuto || !highWasClosed || !lowWasClosed || v < nominal * 0.5) {
            tapTimer = 0.0
            return
        }
        val want = when {
            v < nominal * (1 - TAP_BAND) -> 1
            v > nominal * (1 + TAP_BAND) -> -1
            else -> 0
        }
        if (want == 0) {
            tapTimer = 0.0
            return
        }
        tapTimer += dt
        if (tapTimer >= TAP_DELAY) {
            tapTimer = 0.0
            moveTap(want)
        }
    }

    private fun relay(rated: Double) = OvercurrentRelayLogic().apply {
        defaultPickup = rated
        curve = TripCurve.STANDARD_INVERSE
        tms = 0.2
        instantaneous = 8.0
        recloseShots = 1
        recloseDelay = 5.0
        close()
    }

    init {
        for (load in listOf(highLoad, highWinding, lowWinding, lowLoad)) electricalLoadList.add(load)
        electricalComponentList.add(highBreaker)
        electricalComponentList.add(lowBreaker)
        electricalComponentList.add(highSource)
        electricalComponentList.add(lowSource)
        // Keeps the line sides at the ground when their breaker is open; small next to the megawatts going through.
        electricalComponentList.add(Resistor(highLoad, null).apply { resistance = LINE_PULL_DOWN })
        electricalComponentList.add(Resistor(lowLoad, null).apply { resistance = LINE_PULL_DOWN })
        applyTap()
        electricalProcessList.add(IProcess { dt -> step(dt) })
        slowProcessList.add(NodePeriodicPublishProcess(node, 1.0, 0.5))
    }

    /**
     * The currents the protection sees, smoothed over [INRUSH_FILTER] seconds: the surge of charging a line or the
     * transformer when they are switched on lasts a moment and is not a fault (inrush restraint), while a short
     * circuit lasts and still trips within a fraction of a second.
     */
    private var highSeen = 0.0
    private var lowSeen = 0.0

    private fun step(dt: Double) {
        val highCurrent = if (highWasClosed) highBreaker.current else 0.0
        val lowCurrent = if (lowWasClosed) lowBreaker.current else 0.0
        energy += highWinding.voltage * highCurrent * dt
        val k = (dt / INRUSH_FILTER).coerceAtMost(1.0)
        highSeen += (highCurrent - highSeen) * k
        lowSeen += (lowCurrent - lowSeen) * k

        // Copper losses heat the oil, which the radiators cool, with a time constant of a minute.
        val load = max(abs(highSeen) / desc.highCurrent, abs(lowSeen) / desc.lowCurrent)
        oilRise += dt * (RATED_RISE * load * load - oilRise) / OIL_TIME
        if (oilRise > TRIP_RISE && !overheated) {
            overheated = true
            mods.eln.node.ElnAlarms.raise(this, "overheated", "Transformer overheated")
        }
        if (!overvoltage && (abs(highLoad.voltage) > desc.highVoltage * 1.2 || abs(lowLoad.voltage) > desc.lowVoltage * 1.2)) {
            overvoltage = true
            mods.eln.node.ElnAlarms.raise(this, "overvoltage", "Overvoltage")
        }

        val blocked = lockout.isLocked || overheated || overvoltage
        highRelay.step(dt, highSeen, blocked)
        lowRelay.step(dt, lowSeen, blocked)
        applyBreakers(highCurrent, lowCurrent)
        regulate(dt)
    }

    private fun applyBreakers(highCurrent: Double = 0.0, lowCurrent: Double = 0.0) {
        val high = highRelay.closed
        val low = lowRelay.closed
        if (high != highWasClosed) {
            if (!high) ArcFlash.interrupt(coordinate(), highLoad.voltage, highCurrent, desc.highCurrent)
            if (!high && highRelay.state != OvercurrentRelayLogic.State.OPEN) mods.eln.node.ElnAlarms.raise(this, "tripped", "High voltage breaker tripped at %.0f A".format(highRelay.lastTripCurrent))
            highWasClosed = high
            setBreaker(highBreaker, high)
            breakerSound()
        }
        if (low != lowWasClosed) {
            if (!low) ArcFlash.interrupt(coordinate(), lowLoad.voltage, lowCurrent, desc.lowCurrent)
            if (!low && lowRelay.state != OvercurrentRelayLogic.State.OPEN) mods.eln.node.ElnAlarms.raise(this, "tripped", "Low voltage breaker tripped at %.0f A".format(lowRelay.lastTripCurrent))
            lowWasClosed = low
            setBreaker(lowBreaker, low)
            breakerSound()
        }
    }

    private fun setBreaker(breaker: Resistor, closed: Boolean) {
        breaker.resistance = if (closed) BREAKER_RESISTANCE else BREAKER_OPEN
    }

    private fun breakerSound() {
        play(SoundCommand("eln:substation_breaker").mediumRange())
        needPublish()
    }

    /** The operator closes a breaker: refused while locked out, overheated or overvoltage, and then false. */
    fun closeBreaker(high: Boolean): Boolean {
        if (lockout.isLocked) return false
        if (overheated && oilRise < RESET_RISE) overheated = false
        if (overvoltage && abs(highLoad.voltage) <= desc.highVoltage * 1.2 && abs(lowLoad.voltage) <= desc.lowVoltage * 1.2) overvoltage = false
        if (overheated || overvoltage) return false
        (if (high) highRelay else lowRelay).close()
        applyBreakers()
        return true
    }

    fun openBreaker(high: Boolean) {
        val current = if (high) highBreaker.current else lowBreaker.current
        (if (high) highRelay else lowRelay).open()
        applyBreakers(if (high) current else 0.0, if (high) 0.0 else current)
    }

    override fun lockoutChanged() {
        if (lockout.isLocked) {
            openBreaker(true)
            openBreaker(false)
        }
        needPublish()
    }

    override fun initialize() {
        highLoad.serialResistance = LINE_RESISTANCE
        highWinding.serialResistance = WINDING_RESISTANCE
        lowWinding.serialResistance = WINDING_RESISTANCE
        val cable = desc.lowCable
        if (desc.lowSideIsGrid || cable == null) lowLoad.serialResistance = LINE_RESISTANCE else cable.applyTo(lowLoad)
        highWasClosed = highRelay.closed
        lowWasClosed = lowRelay.closed
        setBreaker(highBreaker, highWasClosed)
        setBreaker(lowBreaker, lowWasClosed)
        super.initialize()
    }

    override fun disconnectJob() {
        super.disconnectJob()
        Eln.simulator.mna.removeProcess(transformer)
    }

    override fun connectJob() {
        Eln.simulator.mna.addProcess(transformer)
        super.connectJob()
    }

    override fun gridSideVoltages(clicked: Direction): Map<Direction, Double?> =
        if (desc.lowSideIsGrid) mapOf(front.left() to desc.highVoltage, front.right() to desc.lowVoltage)
        else mapOf(front.left() to desc.highVoltage)

    override fun getGridElectricalLoad(side: Direction): ElectricalLoad? = when (side) {
        front.left() -> highLoad
        front.right() -> if (desc.lowSideIsGrid) lowLoad else null
        else -> null
    }

    /** A supply cable can join here: the front of its own block, or one of the feeder bays of its ghost blocks. */
    private fun isFeeder(side: Direction, lrdu: LRDU) =
        !desc.lowSideIsGrid && ((side == front && lrdu == LRDU.Down) || FeederBays.keys(front).any { it.first == side && it.second == lrdu })

    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? = if (isFeeder(side, lrdu)) lowLoad else null

    override fun getConnectionMask(side: Direction, lrdu: LRDU): Int = if (isFeeder(side, lrdu)) NodeBase.maskElectricalPower else 0

    override fun ghostPortOffsets(): List<IntArray> =
        if (desc.lowSideIsGrid) emptyList() else FeederBays.blocks().map { FeederBays.world(front, it) }

    override fun ghostPort(dx: Int, dy: Int, dz: Int, side: Direction, lrdu: LRDU): Pair<Direction, LRDU>? {
        if (desc.lowSideIsGrid || dy != 0 || lrdu != LRDU.Down) return null
        val i = FeederBays.bays.indexOfFirst { bay ->
            FeederBays.world(front, intArrayOf(bay.x, 0, bay.z)).contentEquals(intArrayOf(dx, dy, dz)) && FeederBays.side(front, bay.side) == side
        }
        return if (i < 0) null else FeederBays.keys(front)[i]
    }

    /** How many feeder bays have a cable, of [FeederBays.COUNT]. */
    fun feedersConnected(): Int {
        val mask = node?.lrduCubeMask ?: return 0
        return (if (mask[front, LRDU.Down]) 1 else 0) + FeederBays.keys(front).count { mask[it.first, it.second] }
    }

    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? = null

    override fun thermoMeterString(side: Direction): String = Utils.plotCelsius("Oil +", oilRise)

    public override fun getCablePoint(side: Direction, i: Int): Vec3 {
        if (i >= 2) throw AssertionError("Invalid cable point index")
        val idx = if (side == front.right()) 1 else 0
        return (if (i == 0) desc.plus else desc.gnd)[idx].boundingBox().centre()
    }

    private fun power() = highWinding.voltage * (if (highWasClosed) highBreaker.current else 0.0)

    private fun stateName(relay: OvercurrentRelayLogic): String = when {
        lockout.isLocked -> tr("Locked out")
        relay.state == OvercurrentRelayLogic.State.CLOSED -> tr("Closed")
        relay.state == OvercurrentRelayLogic.State.RECLOSING -> tr("Waiting to reclose")
        relay.state == OvercurrentRelayLogic.State.LOCKED_OUT -> tr("Tripped at %1$ A", "%.0f".format(relay.lastTripCurrent))
        else -> tr("Open")
    }

    override fun multiMeterString(side: Direction): String =
        Utils.plotVolt("HV:", highLoad.voltage) + Utils.plotAmpere("", highBreaker.current) +
            Utils.plotVolt("  LV:", lowLoad.voltage) + Utils.plotAmpere("", lowBreaker.current)

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        info[tr("High voltage")] = Utils.plotVolt("", highLoad.voltage) + " " + stateName(highRelay)
        info[tr("Low voltage")] = Utils.plotVolt("", lowLoad.voltage) + " " + stateName(lowRelay)
        info[tr("Power")] = Utils.plotPower("", power())
        info[tr("Transformer")] = Utils.plotCelsius("", oilRise) + " " + tr("above ambient") +
            if (overheated) " " + tr("(overheated)") else if (overvoltage) " " + tr("(overvoltage)") else ""
        if (lockout.isLocked) info[tr("Lockout")] = lockout.describe()
        if (!desc.lowSideIsGrid) info[tr("Feeder bays")] = tr("%1$ of %2$ with a supply cable", feedersConnected(), FeederBays.COUNT)
        info[tr("Tap changer")] = tapName()
        return info
    }

    /** The tap, as on the tap changer's indicator: "+2 (+2.5 %), automatic". */
    private fun tapName(): String = tr("%1$ (%2$), %3$", (if (tap > 0) "+" else "") + tap,
        (if (tap > 0) "+" else "") + "%.2f".format(tap * TAP_STEP * 100).trimEnd('0').trimEnd('.') + " %",
        if (tapAuto) tr("automatic") else tr("by hand"))

    override fun hasGui() = true

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            stream.writeByte(highRelay.state.ordinal)
            stream.writeByte(lowRelay.state.ordinal)
            stream.writeFloat(highLoad.voltage.toFloat())
            stream.writeFloat(lowLoad.voltage.toFloat())
            stream.writeFloat(highBreaker.current.toFloat())
            stream.writeFloat(lowBreaker.current.toFloat())
            stream.writeFloat(power().toFloat())
            stream.writeFloat(oilRise.toFloat())
            stream.writeByte((if (overheated) 1 else 0) or (if (overvoltage) 2 else 0) or (if (lockout.isLocked) 4 else 0))
            stream.writeFloat((max(abs(highBreaker.current) / desc.highCurrent, abs(lowBreaker.current) / desc.lowCurrent)).toFloat())
            stream.writeByte(tap)
            stream.writeBoolean(tapAuto)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream): Byte {
        when (super.networkUnserialize(stream).toInt()) {
            CLOSE_HIGH -> closeBreaker(true)
            CLOSE_LOW -> closeBreaker(false)
            OPEN_HIGH -> openBreaker(true)
            OPEN_LOW -> openBreaker(false)
            TAP_DOWN -> setTapByHand(tap - 1)
            TAP_UP -> setTapByHand(tap + 1)
            TAP_AUTO -> changeTapAuto(!tapAuto)
            else -> return unserializeNulldId
        }
        needPublish()
        return unserializeNulldId
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        if (nbt.contains("high")) highRelay.readFromNBT(nbt.getCompound("high"))
        if (nbt.contains("low")) lowRelay.readFromNBT(nbt.getCompound("low"))
        highRelay.defaultPickup = desc.highCurrent
        lowRelay.defaultPickup = desc.lowCurrent
        oilRise = nbt.getDouble("oilRise")
        overheated = nbt.getBoolean("overheated")
        overvoltage = nbt.getBoolean("overvoltage")
        energy = nbt.getDouble("energy")
        tap = nbt.getInt("tap").coerceIn(-TAPS, TAPS)
        tapAuto = !nbt.contains("tapAuto") || nbt.getBoolean("tapAuto")
        applyTap()
        lockout.readFromNBT(nbt)
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        nbt.put("high", CompoundTag().also { highRelay.writeToNBT(it) })
        nbt.put("low", CompoundTag().also { lowRelay.writeToNBT(it) })
        nbt.putDouble("oilRise", oilRise)
        nbt.putBoolean("overheated", overheated)
        nbt.putBoolean("overvoltage", overvoltage)
        nbt.putDouble("energy", energy)
        nbt.putInt("tap", tap)
        nbt.putBoolean("tapAuto", tapAuto)
        lockout.writeToNBT(nbt)
    }

    override fun computerValues(): Map<String, Any?> = linkedMapOf(
        "highVoltage" to highLoad.voltage,
        "lowVoltage" to lowLoad.voltage,
        "highCurrent" to highBreaker.current,
        "lowCurrent" to lowBreaker.current,
        "power" to power(),
        "energy" to energy,
        "highBreaker" to highRelay.state.name.lowercase(),
        "lowBreaker" to lowRelay.state.name.lowercase(),
        "oilRise" to oilRise,
        "overheated" to overheated,
        "overvoltage" to overvoltage,
        "locked" to lockout.isLocked,
        "ratedPower" to desc.ratedPower,
        "tap" to tap,
        "tapAuto" to tapAuto
    )

    override fun computerActions() = listOf(
        "open(side): opens the \"high\" or \"low\" breaker",
        "close(side): closes it; false while locked out, overheated or overvoltage",
        "setTap(tap): sets the tap changer by hand, from -$TAPS to $TAPS",
        "setTapAuto(on): the tap changer holds the voltage it feeds by itself"
    )

    override fun computerCall(action: String, args: List<Any?>): Any? {
        when (action) {
            "setTap" -> {
                val to = (args.firstOrNull() as? Number)?.toInt() ?: throw IllegalArgumentException("setTap(tap)")
                setTapByHand(to)
                return tap
            }
            "setTapAuto" -> {
                changeTapAuto(ComputerControllable.flag(args, 0, "on"))
                return tapAuto
            }
        }
        val high = when (args.firstOrNull()) {
            "high" -> true
            "low" -> false
            else -> throw IllegalArgumentException("say \"high\" or \"low\"")
        }
        return when (action) {
            "open" -> { openBreaker(high); needPublish(); true }
            "close" -> closeBreaker(high).also { needPublish() }
            else -> throw IllegalArgumentException("no action $action")
        }
    }

    companion object {
        const val CLOSE_HIGH = 1
        const val CLOSE_LOW = 2
        const val OPEN_HIGH = 3
        const val OPEN_LOW = 4
        const val TAP_DOWN = 5
        const val TAP_UP = 6
        const val TAP_AUTO = 7

        /** Taps either way of the nominal one, and how much each changes the voltage. */
        const val TAPS = 8
        /** Seconds the protection smooths the current over, so the surge of switching on does not trip it. */
        const val INRUSH_FILTER = 0.1
        const val TAP_STEP = 0.0125
        /** On automatic it holds the voltage within this fraction, a tap every [TAP_DELAY] seconds outside. */
        const val TAP_BAND = 0.015
        const val TAP_DELAY = 5.0

        const val RATED_RISE = 50.0
        const val TRIP_RISE = 75.0
        const val RESET_RISE = 40.0
        const val OIL_TIME = 60.0

        const val LINE_RESISTANCE = 0.05
        const val WINDING_RESISTANCE = 0.02
        const val BREAKER_RESISTANCE = 0.01
        const val BREAKER_OPEN = 1e10
        const val LINE_PULL_DOWN = 1e7
    }
}

class SubstationRender(entity: TransparentNodeEntity, descriptor: TransparentNodeDescriptor) : GridRender(entity, descriptor) {
    val desc = descriptor as SubstationDescriptor
    var highState = OvercurrentRelayLogic.State.CLOSED
    var lowState = OvercurrentRelayLogic.State.CLOSED
    var highVoltage = 0f
    var lowVoltage = 0f
    var highCurrent = 0f
    var lowCurrent = 0f
    var power = 0f
    var oilRise = 0f
    var flags = 0
    var tap = 0
    var tapAuto = true
    private var load = mods.eln.misc.SlewLimiter(0.5f)

    init {
        addLoopedSound(object : mods.eln.sound.LoopedSound("eln:Transformer", coordinate(),
            net.minecraft.client.resources.sounds.SoundInstance.Attenuation.LINEAR) {
            override fun getVolume() = mods.eln.sound.Hum.volume(highVoltage > 100f || lowVoltage > 50f, load.position, full = 0.9f)
            override fun getPitch() = mods.eln.sound.Hum.pitch(load.position, 0.85f)
        })
    }

    override fun draw() {
        super.draw()
        // The lamps turn with the model, as the grid render turns it for its front.
        val angle = when (front) {
            Direction.XP -> 180f
            Direction.ZN -> 270f
            Direction.ZP -> 90f
            else -> 0f
        }
        GL11.glPushMatrix()
        GL11.glRotatef(angle, 0f, 1f, 0f)
        lamp(desc.lampHv, desc.tripHv, highState)
        lamp(desc.lampLv, desc.tripLv, lowState)
        drawDisplay()
        GL11.glPopMatrix()
    }

    /** The control panel's screen: each side's voltage (in its breaker's colour), the power, the tap and the oil. */
    private fun drawDisplay() {
        fun side(state: OvercurrentRelayLogic.State) =
            if (state == OvercurrentRelayLogic.State.CLOSED) ModelScreen.GREEN else ModelScreen.RED
        val t = tap
        val oilColour = if (flags and 1 != 0) ModelScreen.RED else if (oilRise > SubstationElement.TRIP_RISE * 0.8) ModelScreen.AMBER
        else ModelScreen.DIM
        DISPLAY.draw(listOf(
            ModelScreen.Row(tr("HV %1$", Utils.plotVolt("", highVoltage.toDouble()).trim()), side(highState)),
            ModelScreen.Row(tr("LV %1$", Utils.plotVolt("", lowVoltage.toDouble()).trim()), side(lowState)),
            ModelScreen.Row(ModelScreen.power(power.toDouble()), ModelScreen.WHITE),
            ModelScreen.Row(if (tapAuto) tr("Tap %1$ auto", (if (t > 0) "+" else "") + t) else tr("Tap %1$", (if (t > 0) "+" else "") + t),
                ModelScreen.BLUE),
            ModelScreen.Row(tr("Oil %1$", Utils.plotCelsius("", oilRise.toDouble()).trim()), oilColour)
        ))
    }

    companion object {
        /** The control panel's screen (script/blender_models/substations.py). */
        private val DISPLAY by lazy { ModelScreen(-0.41f, 0.4f, 0.8f, -0.22f, 0.22f) }
    }

    private fun lamp(closedLamp: Obj3D.Obj3DPart?, tripLamp: Obj3D.Obj3DPart?, state: OvercurrentRelayLogic.State) {
        if (state == OvercurrentRelayLogic.State.CLOSED) UtilsClient.drawLight(closedLamp) else closedLamp?.let {
            GL11.glColor4f(0.3f, 0.3f, 0.3f, 1f); it.draw(); GL11.glColor4f(1f, 1f, 1f, 1f)
        }
        if (state == OvercurrentRelayLogic.State.LOCKED_OUT ||
            (state == OvercurrentRelayLogic.State.RECLOSING && System.currentTimeMillis() / 400 % 2 == 0L)) {
            UtilsClient.drawLight(tripLamp)
        } else tripLamp?.let {
            GL11.glColor4f(0.3f, 0.3f, 0.3f, 1f); it.draw(); GL11.glColor4f(1f, 1f, 1f, 1f)
        }
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            highState = OvercurrentRelayLogic.State.entries[stream.readByte().toInt()]
            lowState = OvercurrentRelayLogic.State.entries[stream.readByte().toInt()]
            highVoltage = stream.readFloat()
            lowVoltage = stream.readFloat()
            highCurrent = stream.readFloat()
            lowCurrent = stream.readFloat()
            power = stream.readFloat()
            oilRise = stream.readFloat()
            flags = stream.readByte().toInt()
            load.target = stream.readFloat()
            tap = stream.readByte().toInt()
            tapAuto = stream.readBoolean()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun refresh(deltaT: Float) {
        super.refresh(deltaT)
        load.step(deltaT)
    }

    override fun newGuiDraw(side: Direction, player: Player): Screen = SubstationGui(this)
}

class SubstationGui(private val render: SubstationRender) : GuiScreenEln() {
    private lateinit var high: GuiButtonEln
    private lateinit var low: GuiButtonEln
    private lateinit var tapDown: GuiButtonEln
    private lateinit var tapUp: GuiButtonEln
    private lateinit var tapMode: GuiButtonEln

    override fun newHelper() = GuiHelper(this, 220, 134)

    override fun initGui() {
        super.initGui()
        tapDown = newGuiButton(118, 80, 20, "-")
        tapUp = newGuiButton(140, 80, 20, "+")
        tapMode = newGuiButton(162, 80, 50, "")
        tapDown.setComment(0, tr("Lower the voltage it feeds a tap (by hand)"))
        tapUp.setComment(0, tr("Raise the voltage it feeds a tap (by hand)"))
        tapMode.setComment(0, tr("Automatic: holds the voltage it feeds within 1.5 %,"))
        tapMode.setComment(1, tr("a tap every 5 seconds while it is outside."))
        high = newGuiButton(8, 106, 98, "")
        low = newGuiButton(114, 106, 98, "")
    }

    private fun closed(state: OvercurrentRelayLogic.State) = state == OvercurrentRelayLogic.State.CLOSED

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        high.displayString = if (closed(render.highState)) tr("Open HV breaker") else tr("Close HV breaker")
        low.displayString = if (closed(render.lowState)) tr("Open LV breaker") else tr("Close LV breaker")
        tapMode.displayString = if (render.tapAuto) tr("Auto") else tr("By hand")
    }

    private fun state(s: OvercurrentRelayLogic.State): String = when (s) {
        OvercurrentRelayLogic.State.CLOSED -> "§2" + tr("Closed")
        OvercurrentRelayLogic.State.RECLOSING -> "§6" + tr("Waiting to reclose")
        OvercurrentRelayLogic.State.LOCKED_OUT -> "§c" + tr("Tripped")
        else -> tr("Open")
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        val d = render.desc
        helper.drawString(8, 6, 0x404040, tr("High voltage side (%1$ kV)", Utils.plotValue(d.highVoltage / 1000)))
        helper.drawString(8, 17, 0x404040, Utils.plotVolt("", render.highVoltage.toDouble()) + Utils.plotAmpere("  ", render.highCurrent.toDouble()) + "  " + state(render.highState))
        helper.drawString(8, 31, 0x404040, tr("Low voltage side (%1$ kV)", Utils.plotValue(d.lowVoltage / 1000)))
        helper.drawString(8, 42, 0x404040, Utils.plotVolt("", render.lowVoltage.toDouble()) + Utils.plotAmpere("  ", render.lowCurrent.toDouble()) + "  " + state(render.lowState))
        helper.drawString(8, 56, 0x404040, tr("Power: %1$ of %2$", Utils.plotPower("", render.power.toDouble()).trim(), Utils.plotPower("", d.ratedPower).trim()))
        val warn = when {
            render.flags and 4 != 0 -> "§c" + tr("Locked out")
            render.flags and 1 != 0 -> "§c" + tr("Tripped: transformer overheated")
            render.flags and 2 != 0 -> "§c" + tr("Tripped: overvoltage")
            else -> ""
        }
        helper.drawString(8, 67, 0x404040, tr("Oil: %1$ above ambient", Utils.plotCelsius("", render.oilRise.toDouble()).trim()) + "  " + warn)
        val t = render.tap
        helper.drawString(8, 86, 0x404040, tr("Tap: %1$ (%2$)", (if (t > 0) "+" else "") + t,
            (if (t > 0) "+" else "") + "%.2f".format(t * SubstationElement.TAP_STEP * 100).trimEnd('0').trimEnd('.') + " %"))
    }

    override fun guiObjectEvent(`object`: IGuiObject) {
        super.guiObjectEvent(`object`)
        if (`object` === high) render.clientSendId((if (closed(render.highState)) SubstationElement.OPEN_HIGH else SubstationElement.CLOSE_HIGH).toByte())
        if (`object` === low) render.clientSendId((if (closed(render.lowState)) SubstationElement.OPEN_LOW else SubstationElement.CLOSE_LOW).toByte())
        if (`object` === tapDown) render.clientSendId(SubstationElement.TAP_DOWN.toByte())
        if (`object` === tapUp) render.clientSendId(SubstationElement.TAP_UP.toByte())
        if (`object` === tapMode) render.clientSendId(SubstationElement.TAP_AUTO.toByte())
    }
}

/**
 * The feeder bays of a step-up substation: its 3.2 kV side takes a supply cable at the ground on the front of its own
 * block and on eight faces of its ghost blocks, the other two front blocks and the three blocks down each side, nine
 * in all, about 540 kW with a 3200V supply cable in each. They all join its low voltage side.
 */
object FeederBays {
    /** A bay: a ghost block (x back from the front, z to the right, as the model) and the side its cable comes from. */
    class Bay(val x: Int, val z: Int, val side: Direction)

    val bays = listOf(
        Bay(0, -1, Direction.XN), Bay(0, 1, Direction.XN),
        Bay(0, -1, Direction.ZN), Bay(1, -1, Direction.ZN), Bay(2, -1, Direction.ZN),
        Bay(0, 1, Direction.ZP), Bay(1, 1, Direction.ZP), Bay(2, 1, Direction.ZP)
    )

    /** With the node's own front, the number of bays. */
    const val COUNT = 9

    /**
     * The (side, LRDU) each bay joins the node as: faces of the node block no cable reaches, its back and its top,
     * which are its own ghost blocks.
     */
    fun keys(front: Direction): List<Pair<Direction, LRDU>> = List(8) { i ->
        if (i < 4) front.inverse to LRDU.values()[i] else Direction.YP to LRDU.values()[i - 4]
    }

    fun blocks(): List<IntArray> = bays.map { intArrayOf(it.x, 0, it.z) }.distinctBy { it.toList() }

    /** A canonical offset (front towards -x) turned to [front]. */
    fun world(front: Direction, canonical: IntArray): IntArray = canonical.copyOf().also { front.rotateFromXN(it) }

    /** A canonical side (front -x, left -z, right +z) turned to [front]. */
    fun side(front: Direction, canonical: Direction): Direction = when (canonical) {
        Direction.XN -> front
        Direction.ZN -> front.left()
        Direction.ZP -> front.right()
        else -> canonical
    }
}

