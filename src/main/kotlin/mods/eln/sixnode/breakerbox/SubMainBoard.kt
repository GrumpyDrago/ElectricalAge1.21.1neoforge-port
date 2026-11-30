package mods.eln.sixnode.breakerbox

import mods.eln.cable.CableRenderDescriptor
import mods.eln.cable.CableRenderType
import mods.eln.compat.IItemRenderer
import mods.eln.gui.GuiButtonEln
import mods.eln.gui.GuiHelper
import mods.eln.gui.GuiScreenEln
import mods.eln.gui.IGuiObject
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Coordinate
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.LRDUMask
import mods.eln.misc.Obj3D
import mods.eln.misc.PortLabels
import mods.eln.misc.Utils
import mods.eln.misc.VoltageLevelColor
import mods.eln.node.ComputerControllable
import mods.eln.node.NodeBase
import mods.eln.node.NodePeriodicPublishProcess
import mods.eln.node.six.SixNode
import mods.eln.node.six.SixNodeDescriptor
import mods.eln.node.six.SixNodeElement
import mods.eln.node.six.SixNodeElementRender
import mods.eln.node.six.SixNodeEntity
import mods.eln.node.transparent.TransparentNode
import mods.eln.node.transparent.TransparentNodeDescriptor
import mods.eln.node.transparent.TransparentNodeElement
import mods.eln.node.transparent.TransparentNodeElementRender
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
import mods.eln.sixnode.protection.PartsDescriptor
import mods.eln.sound.SoundCommand
import net.minecraft.client.gui.screens.Screen
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import kotlin.math.abs
import kotlin.math.max

/**
 * A sub-main distribution board (SMDB): one feeder in, through an incoming breaker, and three ways out, each through its
 * own moulded-case breaker, to the breaker boxes of a building or a floor. It takes a supply cable, a heavy supply cable
 * or a busway at each port, and joins nothing else (its ports are feeders' sides).
 *
 * It comes two ways, which behave the same and are crafted into each other: hung on a wall, one block, a six-node part
 * ([SubMainBoardDescriptor]: the feeder in at the top, the ways out on the left, at the bottom and on the right as you
 * face it), or a cabinet two blocks tall standing against a wall ([SubMainCabinetDescriptor]: the feeder in on top,
 * the ways out at the foot, on the left, at the front and on the right), which leaves the sides of its upper block free.
 *
 * Discrimination: its ways' breakers wait [WAY_DELAY] on a short circuit and trip later than a breaker box's on an
 * overload, its incoming breaker later still, so a fault trips the breaker nearest it and leaves the others closed.
 */
class SubMainBoardSpec(
    val nominalVoltage: Double,
    /** The cable its contacts and bars are made like: the heavy supply cable of its voltage. */
    private val cableOf: () -> ElectricalCableDescriptor,
    /** What its ways' breakers can be set to, in amps, and what they come set at. */
    val ratings: DoubleArray,
    val defaultRating: Double,
    /** What its incoming breaker can be set to: from a supply cable's current to a busway's. */
    val incomerRatings: DoubleArray,
    val incomerDefault: Double,
    /** How many ways, and what they are called; a main board's are the four lines of its feeder conduit. */
    val ways: Int = WAYS,
    val wayName: (Int) -> String = { SubMainBoardSpec.wayName(it) },
    /** Seconds a short circuit must last for the ways' and the incomer's instant trips, and their overload curves. */
    val wayDelay: Double = WAY_DELAY,
    val wayTripScale: Double = WAY_TRIP_SCALE,
    val incomerDelay: Double = INCOMER_DELAY,
    val incomerTripScale: Double = INCOMER_TRIP_SCALE,
    /** Its feeder can be a line of a feeder conduit, picked in its screen. */
    val tapsConduit: Boolean = true,
    /** What its incoming breaker is called. */
    val incomerName: () -> String = { tr("Incomer") }
) {
    val cable get() = cableOf()

    fun addInformation(list: MutableList<String>) {
        list.addAll(tr("A sub-main board: one feeder in through its\nincoming breaker, three ways out, each\nwith its own breaker.").split("\n"))
        list.add(Utils.plotVolt(tr("Nominal voltage: "), nominalVoltage))
        list.add(tr("Ways from %1$ to %2$ A, the incomer from %3$ to %4$ A.", Utils.plotValue(ratings.first()),
            Utils.plotValue(ratings.last()), Utils.plotValue(incomerRatings.first()), Utils.plotValue(incomerRatings.last())))
        list.addAll(tr("Takes supply cables, heavy supply cables\nand busways; a heavy supply cable feeds a\nbreaker box at its full output.").split("\n"))
        list.add(tr("Trips after the breaker boxes it feeds."))
        if (tapsConduit) list.add(tr("Fed by a feeder conduit, it takes the line picked in its screen."))
        list.add(tr("Craft it alone to swap the one block board and the two block cabinet."))
    }

    companion object {
        const val WAYS = 3
        /** Seconds a short circuit must last for a way's instant trip: the boxes below trip first. */
        const val WAY_DELAY = 0.1
        /** A way's overload curve against a breaker box's. */
        const val WAY_TRIP_SCALE = 2.0
        /** The incoming breaker's, after the ways'. */
        const val INCOMER_DELAY = 0.2
        const val INCOMER_TRIP_SCALE = 3.0

        /** Way [i], as you face the board. */
        fun wayName(i: Int) = when (i) {
            0 -> tr("Left way")
            1 -> tr("Bottom way")
            else -> tr("Right way")
        }

        /** What the client asks of the board, with the way (or 0) as the value. */
        const val TOGGLE = 1
        const val RATING_UP = 2
        const val RATING_DOWN = 3
        const val INCOMER = 4
        const val INCOMER_UP = 5
        const val INCOMER_DOWN = 6
        const val NEXT_LINE = 7
    }
}

/** The board itself, whichever way it is built; [host] is the part or machine it is in. */
class SubMainBoardCore(val spec: SubMainBoardSpec, private val host: Host) : mods.eln.item.Lockable {
    interface Host {
        fun publish()
        fun play(cmd: SoundCommand)
        fun at(): Coordinate?
        /** The element, for alarms. */
        val element: Any
        /** Joins its cables again, the line it taps having changed. */
        fun reconnectNode()
    }

    val inLoad = NbtElectricalLoad("inLoad")
    val busLoad = NbtElectricalLoad("busLoad")
    val wayLoads = Array(spec.ways) { NbtElectricalLoad("way$it") }
    private val incomerContact = Resistor(inLoad, busLoad)
    val contacts = Array(spec.ways) { Resistor(busLoad, wayLoads[it]) }
    val logic = BreakerBoxLogic(spec.ratings, spec.defaultRating, spec.ways, spec.wayDelay, spec.wayTripScale)
    val incomer = BreakerBoxLogic(spec.incomerRatings, spec.incomerDefault, 1,
        spec.incomerDelay, spec.incomerTripScale)

    /** The line of a feeder conduit its feeder comes in on, 0 to 3. */
    var conduitLine = 0
        private set

    /** The mask of its feeder's port: a feeder's, and a feeder conduit's tap on [conduitLine]. */
    val feederMask: Int get() {
        val tap = if (spec.tapsConduit) mods.eln.sixnode.electricalcable.FeederConduits.tapMask(conduitLine) else 0
        return NodeBase.maskElectricalPower or NodeBase.maskHeavyFeeder or tap
    }

    override val lockout = mods.eln.item.Lockout()

    val loads: List<NbtElectricalLoad> = listOf(inLoad, busLoad) + wayLoads
    val components = listOf(incomerContact, Resistor(inLoad, null).pullDown(), Resistor(busLoad, null).pullDown()) +
        contacts + wayLoads.map { Resistor(it, null).pullDown() }
    val process = IProcess { dt -> step(dt) }

    /** The bus is fed: the incoming breaker closed, and no padlock on it. */
    val fed get() = incomer.closed(0) && !lockout.isLocked

    private fun step(dt: Double) {
        var changed = false
        val inCurrent = if (fed) incomerContact.current else 0.0
        if (incomer.step(0, inCurrent, dt)) {
            ArcFlash.interrupt(host.at(), abs(inLoad.voltage), inCurrent, incomer.ratedCurrent(0))
            applyIncomer()
            changed = true
            mods.eln.node.ElnAlarms.raise(host.element, "tripped", "Incomer tripped at %.0f A".format(abs(inCurrent)))
        }
        for (i in contacts.indices) {
            val current = wayCurrent(i)
            if (logic.step(i, current, dt)) {
                openWay(i, current)
                changed = true
                mods.eln.node.ElnAlarms.raise(host.element, "tripped", "Way %d tripped at %.0f A".format(i + 1, abs(current)))
            }
        }
        if (changed) {
            host.play(SoundCommand("eln:breaker_box_trip").smallRange())
            host.publish()
        }
    }

    private fun openWay(way: Int, current: Double) {
        ArcFlash.interrupt(host.at(), max(abs(busLoad.voltage), abs(wayLoads[way].voltage)), current, logic.ratedCurrent(way))
        contacts[way].resistance = BreakerBoxElement.OPEN_RESISTANCE
    }

    private fun applyWay(way: Int) {
        if (logic.closed(way)) spec.cable.applyTo(contacts[way]) else contacts[way].resistance = BreakerBoxElement.OPEN_RESISTANCE
    }

    private fun applyIncomer() {
        if (fed) spec.cable.applyTo(incomerContact) else incomerContact.resistance = BreakerBoxElement.OPEN_RESISTANCE
    }

    fun wayCurrent(i: Int) = if (logic.closed(i) && fed) abs(contacts[i].current) else 0.0

    /** Works the handle of way [way]: off if on, on if off or tripped. */
    fun toggle(way: Int) {
        if (logic.closed(way)) openWay(way, contacts[way].current)
        logic.toggle(way)
        applyWay(way)
        host.play(SoundCommand(if (logic.closed(way)) "eln:breaker_box_close" else "eln:breaker_box_open").smallRange())
        host.publish()
    }

    /** Switches the incoming breaker on or off (on resets it when tripped); false while it is locked out. */
    fun setIncomer(on: Boolean): Boolean {
        if (on && lockout.isLocked) return false
        if (incomer.closed(0) != on) {
            if (!on) ArcFlash.interrupt(host.at(), abs(inLoad.voltage), incomerContact.current, incomer.ratedCurrent(0))
            incomer.toggle(0)
            applyIncomer()
            host.play(SoundCommand(if (on) "eln:breaker_box_close" else "eln:breaker_box_open").smallRange())
            host.publish()
        }
        return true
    }

    override fun lockoutChanged() {
        applyIncomer()
        host.publish()
    }

    fun initialize() {
        for (l in loads) spec.cable.applyTo(l)
        for (i in contacts.indices) applyWay(i)
        applyIncomer()
    }

    /** What the client asks: [id] one of [SubMainBoardSpec]'s, [value] the way. */
    fun handle(id: Int, value: Int) {
        when (id) {
            SubMainBoardSpec.INCOMER -> setIncomer(!incomer.closed(0))
            SubMainBoardSpec.INCOMER_UP -> incomer.cycleRating(0, true)
            SubMainBoardSpec.INCOMER_DOWN -> incomer.cycleRating(0, false)
            SubMainBoardSpec.NEXT_LINE -> if (spec.tapsConduit) {
                conduitLine = (conduitLine + 1) % mods.eln.sixnode.electricalcable.FeederConduits.LINES
                host.reconnectNode()
            }
            SubMainBoardSpec.TOGGLE, SubMainBoardSpec.RATING_UP, SubMainBoardSpec.RATING_DOWN -> {
                if (value !in 0 until spec.ways) return
                when (id) {
                    SubMainBoardSpec.TOGGLE -> toggle(value)
                    SubMainBoardSpec.RATING_UP -> logic.cycleRating(value, true)
                    else -> logic.cycleRating(value, false)
                }
            }
        }
        host.publish()
    }

    fun serialize(stream: DataOutputStream) {
        stream.writeByte(incomer.state[0].ordinal)
        stream.writeByte(incomer.rating[0])
        stream.writeBoolean(lockout.isLocked)
        stream.writeFloat(abs(inLoad.current).toFloat())
        stream.writeByte(conduitLine)
        for (i in 0 until spec.ways) {
            stream.writeByte(logic.state[i].ordinal)
            stream.writeByte(logic.rating[i])
            stream.writeFloat(wayCurrent(i).toFloat())
        }
    }

    fun readFromNBT(nbt: CompoundTag) {
        logic.readFromNBT(nbt)
        incomer.readFromNBT(nbt, "incomer_")
        lockout.readFromNBT(nbt)
        conduitLine = nbt.getInt("conduitLine").coerceIn(0, mods.eln.sixnode.electricalcable.FeederConduits.LINES - 1)
    }

    fun writeToNBT(nbt: CompoundTag) {
        logic.writeToNBT(nbt)
        incomer.writeToNBT(nbt, "incomer_")
        lockout.writeToNBT(nbt)
        nbt.putInt("conduitLine", conduitLine)
    }

    private fun stateName(l: BreakerBoxLogic, i: Int, current: Double) = when (l.state[i]) {
        BreakerBoxLogic.State.TRIPPED -> tr("Tripped at %1$ A", "%.0f".format(l.tripCurrent[i]))
        BreakerBoxLogic.State.OFF -> tr("Off")
        BreakerBoxLogic.State.ON -> Utils.plotAmpere("", current) + " / " + Utils.plotAmpere("", l.ratedCurrent(i))
    }

    fun waila(info: MutableMap<String, String>) {
        info[tr("Feeder")] = Utils.plotVolt("", inLoad.voltage)
        info[spec.incomerName()] = stateName(incomer, 0, abs(inLoad.current))
        if (lockout.isLocked) info[tr("Lockout")] = lockout.describe()
        for (i in 0 until spec.ways) info[spec.wayName(i)] = stateName(logic, i, wayCurrent(i))
    }

    fun computerValues(): Map<String, Any?> = linkedMapOf(
        "feederVoltage" to inLoad.voltage,
        "feederCurrent" to inLoad.current,
        "nominalVoltage" to spec.nominalVoltage,
        "incomer" to incomer.state[0].name.lowercase(),
        "incomerRating" to incomer.ratedCurrent(0),
        "locked" to lockout.isLocked,
        "lockedBy" to lockout.owners().toList(),
        "conduitLine" to conduitLine + 1,
        "ways" to (0 until spec.ways).map { i ->
            linkedMapOf("way" to i + 1, "state" to logic.state[i].name.lowercase(), "rating" to logic.ratedCurrent(i),
                "current" to wayCurrent(i))
        }
    )

    fun computerActions() = listOf(
        "setIncomer(on): switches the incoming breaker on or off; false while the board is locked out",
        "setIncomerRating(amps): sets the incoming breaker's rating, rounded to one it has",
        "setBreaker(way, on): switches the breaker of a way (from 1) on or off",
        "setRating(way, amps): sets its rating, rounded to one it has"
    )

    fun computerCall(action: String, args: List<Any?>): Any? {
        when (action) {
            "setIncomer" -> return setIncomer(ComputerControllable.flag(args, 0, "on"))
            "setIncomerRating" -> {
                val amps = ComputerControllable.number(args, 0, "amps")
                incomer.rating[0] = incomer.ratings.indices.minBy { abs(incomer.ratings[it] - amps) }
                host.publish()
                return incomer.ratedCurrent(0)
            }
        }
        val way = ComputerControllable.number(args, 0, "way").toInt() - 1
        if (way !in 0 until spec.ways) throw IllegalArgumentException("way must be 1 to ${spec.ways}")
        return when (action) {
            "setBreaker" -> {
                if (logic.closed(way) != ComputerControllable.flag(args, 1, "on")) toggle(way)
                true
            }
            "setRating" -> {
                val amps = ComputerControllable.number(args, 1, "amps")
                logic.rating[way] = logic.ratings.indices.minBy { abs(logic.ratings[it] - amps) }
                host.publish()
                logic.ratedCurrent(way)
            }
            else -> throw IllegalArgumentException("no action $action")
        }
    }
}

/** What the client knows of a board, for its model and its screen. */
class SubMainBoardView(val spec: SubMainBoardSpec) {
    var incomer = BreakerBoxLogic.State.ON
    var incomerRating = 0
    var locked = false
    var inCurrent = 0f
    var conduitLine = 0
    val states = Array(spec.ways) { BreakerBoxLogic.State.ON }
    val ratings = IntArray(spec.ways)
    val currents = FloatArray(spec.ways)

    private val handles = Array(spec.ways) { mods.eln.misc.SlewLimiter(BreakerBoxRender.HANDLE_SPEED) }
    private val incomerHandle = mods.eln.misc.SlewLimiter(BreakerBoxRender.HANDLE_SPEED)
    private var shown = false

    fun read(stream: DataInputStream) {
        incomer = BreakerBoxLogic.State.entries[stream.readByte().toInt()]
        incomerRating = stream.readByte().toInt()
        locked = stream.readBoolean()
        inCurrent = stream.readFloat()
        conduitLine = stream.readByte().toInt()
        for (i in 0 until spec.ways) {
            states[i] = BreakerBoxLogic.State.entries[stream.readByte().toInt()]
            ratings[i] = stream.readByte().toInt()
            currents[i] = stream.readFloat()
        }
    }

    fun refresh(deltaT: Float) {
        for (i in handles.indices) {
            handles[i].target = BreakerBoxDescriptor.handleTarget(states[i])
            if (!shown) handles[i].position = handles[i].target
            handles[i].step(deltaT)
        }
        incomerHandle.target = if (locked) 0f else BreakerBoxDescriptor.handleTarget(incomer)
        if (!shown) incomerHandle.position = incomerHandle.target
        incomerHandle.step(deltaT)
        shown = true
    }

    fun handlePositions() = FloatArray(spec.ways) { handles[it].position }
    val incomerPosition get() = incomerHandle.position
}

/**
 * Draws a board's model: [axisSign] and the axis its handles turn about, as the model is laid out (about y on a wall,
 * a positive angle tipping them up; about z in a cabinet, where that is a negative angle).
 */
internal class BoardModel(obj: Obj3D, private val ax: Float, private val ay: Float, private val az: Float,
                          private val ways: Int = SubMainBoardSpec.WAYS) {
    private val names = listOf("case", "isolator") + (0 until ways).flatMap { listOf("handle$it", "led$it") }
    private val parts = names.associateWith { obj.getPart(it) }

    fun draw(states: Array<BreakerBoxLogic.State>, handles: FloatArray? = null, incomer: Float = 1f) {
        parts["case"]?.draw()
        for (i in states.indices) {
            val p = handles?.get(i) ?: BreakerBoxDescriptor.handleTarget(states[i])
            parts["handle$i"]?.draw(BreakerBoxDescriptor.HANDLE_ANGLE * (2 * p - 1), ax, ay, az)
            val led = parts["led$i"]
            if (states[i] == BreakerBoxLogic.State.TRIPPED) mods.eln.misc.UtilsClient.drawLight(led) else PartsDescriptor.drawDim(led)
        }
        parts["isolator"]?.draw(INCOMER_ANGLE * (2 * incomer - 1), ax, ay, az)
    }

    companion object {
        const val INCOMER_ANGLE = 40f
    }
}

// ---------------------------------------------------------------- Hung on a wall

class SubMainBoardDescriptor(name: String, obj: Obj3D, val spec: SubMainBoardSpec) : PartsDescriptor(
    name, SubMainBoardElement::class.java, SubMainBoardRender::class.java, obj, emptyList()
), mods.eln.misc.PortLayout {
    private val model = BoardModel(obj, 0f, 1f, 0f)

    override fun portSpots() = listOf(
        PortLabels.Spot(PortLabels.Rel.FRONT, PortLabels.Kind.SUPPLY), PortLabels.Spot(PortLabels.Rel.LEFT, PortLabels.Kind.LOADS),
        PortLabels.Spot(PortLabels.Rel.BACK, PortLabels.Kind.LOADS), PortLabels.Spot(PortLabels.Rel.RIGHT, PortLabels.Kind.LOADS)
    )

    init {
        voltageLevelColor = VoltageLevelColor.fromVoltage(spec.nominalVoltage)
    }

    fun draw(states: Array<BreakerBoxLogic.State>, handles: FloatArray? = null, incomer: Float = 1f) =
        model.draw(states, handles, incomer)

    override fun drawItem() = draw(Array(SubMainBoardSpec.WAYS) { BreakerBoxLogic.State.ON })

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        spec.addInformation(list)
        list.add(tr("Hung on a wall. Top: feeder in. Left, bottom and right: ways out."))
    }
}

class SubMainBoardElement(sixNode: SixNode, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElement(sixNode, side, descriptor), mods.eln.item.Lockable, ComputerControllable, SubMainBoardCore.Host {
    private val desc = descriptor as SubMainBoardDescriptor
    val core = SubMainBoardCore(desc.spec, this)
    override val element: Any get() = this
    override val lockout get() = core.lockout
    override fun lockoutChanged() = core.lockoutChanged()
    override fun publish() = needPublish()
    override fun at(): Coordinate? = coordinate
    override fun reconnectNode() {
        sixNode?.reconnect()
    }

    init {
        electricalLoadList.addAll(core.loads)
        electricalComponentList.addAll(core.components)
        electricalProcessList.add(core.process)
        // Its screen shows the currents.
        slowProcessList.add(NodePeriodicPublishProcess(sixNode, 1.0, 0.5))
        slowProcessList.add(VoltageStateWatchDog(core.inLoad).setNominalVoltage(desc.spec.nominalVoltage)
            .setDestroys(WorldExplosion(this).machineExplosion()))
    }

    /** The side of way [i]: as you face it, 0 on the left, 1 at the bottom, 2 on the right (the feeder at the top). */
    fun sideOf(i: Int): LRDU = when (i) {
        0 -> front.right()
        1 -> front.inverse()
        else -> front.left()
    }

    override fun initialize() = core.initialize()

    override fun getElectricalLoad(lrdu: LRDU, mask: Int): ElectricalLoad? {
        if (lrdu == front) return core.inLoad
        val way = (0 until SubMainBoardSpec.WAYS).firstOrNull { sideOf(it) == lrdu } ?: return null
        return core.wayLoads[way]
    }

    override fun getThermalLoad(lrdu: LRDU, mask: Int): ThermalLoad? = null

    /** Feeders' sides, all four: no machine and no plain cable joins them; the feeder can be a conduit's line. */
    override fun getConnectionMask(lrdu: LRDU): Int = when {
        lrdu == front -> core.feederMask
        getElectricalLoad(lrdu, 0) != null -> NodeBase.maskElectricalPower or NodeBase.maskHeavyFeeder
        else -> 0
    }

    override fun multiMeterString(): String = Utils.plotVolt("U:", core.inLoad.voltage) + Utils.plotAmpere("I:", core.inLoad.current)
    override fun thermoMeterString(): String = ""

    private fun portConnected(lrdu: LRDU) = sixNode?.lrduElementMask?.get(side, lrdu) == true

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        core.waila(info)
        PortLabels.addTo(info, listOf(PortLabels.Port(tr("Top"), PortLabels.Kind.SUPPLY, tr("Feeder"), portConnected(front))) +
            (0 until SubMainBoardSpec.WAYS).map {
                PortLabels.Port(SubMainBoardSpec.wayName(it), PortLabels.Kind.LOADS, tr("Way out"), portConnected(sideOf(it)))
            })
        return info
    }

    override fun computerValues() = core.computerValues()
    override fun computerActions() = core.computerActions()
    override fun computerCall(action: String, args: List<Any?>) = core.computerCall(action, args)

    override fun hasGui() = true

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            core.serialize(stream)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            core.handle(stream.readByte().toInt(), stream.readInt())
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        core.readFromNBT(nbt)
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        core.writeToNBT(nbt)
    }
}

class SubMainBoardRender(entity: SixNodeEntity, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElementRender(entity, side, descriptor) {
    private val desc = descriptor as SubMainBoardDescriptor
    val view = SubMainBoardView(desc.spec)

    override fun draw() {
        super.draw()
        front!!.glRotateOnX()
        desc.draw(view.states, view.handlePositions(), view.incomerPosition)
    }

    override fun refresh(deltaT: Float) {
        super.refresh(deltaT)
        view.refresh(deltaT)
    }

    override fun publishUnserialize(stream: DataInputStream) {
        super.publishUnserialize(stream)
        try {
            view.read(stream)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    /** Every side is drawn as the heavy supply cable of its voltage meets it. */
    override fun getCableRender(lrdu: LRDU): CableRenderDescriptor? = desc.spec.cable.render

    override fun newGuiDraw(side: Direction, player: Player): Screen = SubMainBoardGui(view) { id, v -> clientSetInt(id, v) }
}

// ---------------------------------------------------------------- A cabinet on the floor

/**
 * The board as a cabinet two blocks tall, hung on a wall at any height: its cables run along the wall. The feeder comes
 * down onto the top of its upper block; the ways leave its lower block along the wall, on its left and right as you
 * face it, and down from its bottom. It leaves the sides of its upper block free.
 */
class SubMainCabinetDescriptor(name: String, private val obj: Obj3D, val spec: SubMainBoardSpec) :
    TransparentNodeDescriptor(name, SubMainCabinetElement::class.java, SubMainCabinetRender::class.java), mods.eln.misc.PortLayout {
    // Laid out with its front to -x and up +y, the handles turn about z: up is a negative angle.
    private val model = BoardModel(obj, 0f, 0f, -1f)

    init {
        voltageLevelColor = VoltageLevelColor.fromVoltage(spec.nominalVoltage)
    }

    override fun portSpots() = listOf(
        PortLabels.Spot(PortLabels.Rel.TOP, PortLabels.Kind.SUPPLY, true), PortLabels.Spot(PortLabels.Rel.LEFT, PortLabels.Kind.LOADS),
        PortLabels.Spot(PortLabels.Rel.RIGHT, PortLabels.Kind.LOADS)
    )

    fun draw(states: Array<BreakerBoxLogic.State>, handles: FloatArray? = null, incomer: Float = 1f) =
        model.draw(states, handles, incomer)

    // Hung on a wall: a wall behind it, no floor needed. Placed on the wall's face it faces out of it; placed from the
    // floor in front of a wall, it faces the player.
    override fun mustHaveFloor() = false
    override fun mustHaveWallFrontInverse() = true

    override fun getFrontFromPlace(side: Direction, entityLiving: net.minecraft.world.entity.LivingEntity?): Direction? =
        if (side == Direction.YN || side == Direction.YP) Utils.entityLivingHorizontalViewDirection(entityLiving!!).inverse else side

    override fun handleRenderType(item: ItemStack, type: IItemRenderer.ItemRenderType) = true

    override fun shouldUseRenderHelper(type: IItemRenderer.ItemRenderType, item: ItemStack,
                                       helper: IItemRenderer.ItemRendererHelper) = type != IItemRenderer.ItemRenderType.INVENTORY

    override fun renderItem(type: IItemRenderer.ItemRenderType, item: ItemStack, vararg data: Any) {
        if (type == IItemRenderer.ItemRenderType.INVENTORY) super.renderItem(type, item, *data)
        else {
            mods.eln.compat.client.GL11.glPushMatrix()
            mods.eln.compat.client.GL11.glScalef(0.5f, 0.5f, 0.5f)
            draw(Array(SubMainBoardSpec.WAYS) { BreakerBoxLogic.State.ON })
            mods.eln.compat.client.GL11.glPopMatrix()
        }
    }

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        spec.addInformation(list)
        list.add(tr("Hangs on a wall, two blocks tall; its cables run along the wall."))
        list.add(tr("Top: feeder in. Left, right and below its lower block: ways out."))
    }
}

class SubMainCabinetElement(node: TransparentNode, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElement(node, descriptor), mods.eln.item.Lockable, ComputerControllable, SubMainBoardCore.Host {
    private val desc = descriptor as SubMainCabinetDescriptor
    val core = SubMainBoardCore(desc.spec, this)
    override val element: Any get() = this
    override val lockout get() = core.lockout
    override fun lockoutChanged() = core.lockoutChanged()
    override fun publish() = needPublish()
    override fun at(): Coordinate? = node?.coordinate
    override fun reconnectNode() {
        node?.reconnect()
    }

    init {
        electricalLoadList.addAll(core.loads)
        electricalComponentList.addAll(core.components)
        electricalProcessList.add(core.process)
        slowProcessList.add(NodePeriodicPublishProcess(node, 1.0, 0.5))
        slowProcessList.add(VoltageStateWatchDog(core.inLoad).setNominalVoltage(desc.spec.nominalVoltage)
            .setDestroys(WorldExplosion(this).machineExplosion()))
    }

    /** The side of way [i], of its lower block: as you face it, 0 on the left, 1 below, 2 on the right. */
    fun sideOf(i: Int): Direction = when (i) {
        0 -> front.left()
        1 -> Direction.YN
        else -> front.right()
    }

    /** A cable on the wall beside [side]: on the face of the block there towards the wall. */
    fun alongWall(side: Direction): LRDU? = side.getLRDUGoingTo(front.inverse)

    override fun initialize() {
        core.initialize()
        connect()
    }

    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? {
        // The feeder comes in on top of the upper block, a key on the face between the two blocks (see ghostPort).
        if (side == Direction.YP && lrdu == LRDU.Up) return core.inLoad
        val way = (0 until SubMainBoardSpec.WAYS).firstOrNull { sideOf(it) == side } ?: return null
        return if (lrdu == alongWall(side)) core.wayLoads[way] else null
    }

    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? = null

    override fun getConnectionMask(side: Direction, lrdu: LRDU): Int = when {
        side == Direction.YP && lrdu == LRDU.Up -> core.feederMask
        getElectricalLoad(side, lrdu) != null -> NodeBase.maskElectricalPower or NodeBase.maskHeavyFeeder
        else -> 0
    }

    override fun ghostPortOffsets(): List<IntArray> = listOf(intArrayOf(0, 1, 0))

    override fun ghostPort(dx: Int, dy: Int, dz: Int, side: Direction, lrdu: LRDU): Pair<Direction, LRDU>? =
        if (dx == 0 && dy == 1 && dz == 0 && side == Direction.YP) Direction.YP to LRDU.Up else null

    override fun multiMeterString(side: Direction) = Utils.plotVolt("U:", core.inLoad.voltage) + Utils.plotAmpere("I:", core.inLoad.current)
    override fun thermoMeterString(side: Direction) = ""

    private fun portConnected(side: Direction, lrdu: LRDU) = node?.lrduCubeMask?.get(side, lrdu) == true

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        core.waila(info)
        PortLabels.addTo(info, listOf(PortLabels.Port(tr("Top"), PortLabels.Kind.SUPPLY, tr("Feeder"), portConnected(Direction.YP, LRDU.Up))) +
            (0 until SubMainBoardSpec.WAYS).map {
                PortLabels.Port(SubMainBoardSpec.wayName(it), PortLabels.Kind.LOADS, tr("Way out"), portConnected(sideOf(it), alongWall(sideOf(it))!!))
            })
        return info
    }

    override fun computerValues() = core.computerValues()
    override fun computerActions() = core.computerActions()
    override fun computerCall(action: String, args: List<Any?>) = core.computerCall(action, args)

    override fun hasGui() = true

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            node!!.lrduCubeMask.getTranslate(Direction.YN).serialize(stream)
            core.serialize(stream)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream): Byte {
        val id = super.networkUnserialize(stream).toInt()
        try {
            core.handle(id, stream.readInt())
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return unserializeNulldId
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        core.readFromNBT(nbt)
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        core.writeToNBT(nbt)
    }
}

class SubMainCabinetRender(entity: TransparentNodeEntity, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElementRender(entity, descriptor) {
    private val desc = descriptor as SubMainCabinetDescriptor
    val view = SubMainBoardView(desc.spec)
    private val connections = LRDUMask()
    private var cableRender: CableRenderType? = null

    override fun draw() {
        // No cable stubs: its glands reach the edges of its blocks, and busways and conduits draw their own ends.
        front!!.glRotateXnRef()
        desc.draw(view.states, view.handlePositions(), view.incomerPosition)
    }

    override fun refresh(deltaT: Float) {
        super.refresh(deltaT)
        view.refresh(deltaT)
    }

    override fun getCableRenderSide(side: Direction, lrdu: LRDU): CableRenderDescriptor? = desc.spec.cable.render

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            connections.deserialize(stream)
            cableRender = null
            view.read(stream)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun newGuiDraw(side: Direction, player: Player): Screen = SubMainBoardGui(view) { id, v -> clientSendInt(id, v) }
}

// ---------------------------------------------------------------- Its screen

/** The incoming breaker at the top, then a row per way: its name, its handle, its rating and its current. */
class SubMainBoardGui(val view: SubMainBoardView, private val send: (Byte, Int) -> Unit) : GuiScreenEln() {
    private lateinit var incomer: GuiButtonEln
    private lateinit var incomerRating: GuiButtonEln
    private var line: GuiButtonEln? = null
    private val handles = arrayOfNulls<GuiButtonEln>(view.spec.ways)
    private val ratings = arrayOfNulls<GuiButtonEln>(view.spec.ways)

    override fun newHelper() = GuiHelper(this, 230, 44 + view.spec.ways * ROW + 6 + if (view.spec.tapsConduit) ROW else 0)

    private fun y(way: Int) = 44 + way * ROW

    override fun initGui() {
        super.initGui()
        incomer = newGuiButton(80, 16, 56, "")
        incomerRating = newGuiButton(140, 16, 44, "")
        for (i in 0 until view.spec.ways) {
            handles[i] = newGuiButton(80, y(i), 56, "")
            ratings[i] = newGuiButton(140, y(i), 44, "")
        }
        if (view.spec.tapsConduit) line = newGuiButton(80, y(view.spec.ways) + 2, 104, "")
    }

    private fun stateText(s: BreakerBoxLogic.State) = when (s) {
        BreakerBoxLogic.State.ON -> tr("On")
        BreakerBoxLogic.State.OFF -> tr("Off")
        BreakerBoxLogic.State.TRIPPED -> "§c" + tr("Tripped")
    }

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        incomer.displayString = if (view.locked) "§c" + tr("Locked") else stateText(view.incomer)
        line?.displayString = mods.eln.sixnode.electricalcable.FeederConduits.lineName(view.conduitLine)
        incomerRating.displayString = "%.0f A".format(view.spec.incomerRatings.getOrElse(view.incomerRating) { 0.0 })
        for (i in 0 until view.spec.ways) {
            handles[i]!!.displayString = stateText(view.states[i])
            ratings[i]!!.displayString = "%.0f A".format(view.spec.ratings.getOrElse(view.ratings[i]) { 0.0 })
        }
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        helper.drawString(6, 3, 0x404040, tr("Shift-click a rating to lower it."))
        helper.drawString(6, 21, 0x404040, view.spec.incomerName())
        helper.drawString(188, 21, 0x404040, Utils.plotAmpere("", view.inCurrent.toDouble()).trim())
        if (line != null) helper.drawString(6, y(view.spec.ways) + 7, 0x404040, tr("Conduit line"))
        for (i in 0 until view.spec.ways) {
            helper.drawString(6, y(i) + 5, 0x404040, view.spec.wayName(i))
            helper.drawString(188, y(i) + 5, 0x404040, Utils.plotAmpere("", view.currents[i].toDouble()).trim())
        }
    }

    override fun guiObjectEvent(`object`: IGuiObject) {
        super.guiObjectEvent(`object`)
        val down = Screen.hasShiftDown()
        if (`object` === incomer) send(SubMainBoardSpec.INCOMER.toByte(), 0)
        if (`object` === line) send(SubMainBoardSpec.NEXT_LINE.toByte(), 0)
        if (`object` === incomerRating) send((if (down) SubMainBoardSpec.INCOMER_DOWN else SubMainBoardSpec.INCOMER_UP).toByte(), 0)
        for (i in 0 until view.spec.ways) {
            if (`object` === handles[i]) send(SubMainBoardSpec.TOGGLE.toByte(), i)
            if (`object` === ratings[i]) send((if (down) SubMainBoardSpec.RATING_DOWN else SubMainBoardSpec.RATING_UP).toByte(), i)
        }
    }

    companion object {
        const val ROW = 22
    }
}

/** The settings of the boards of each voltage, the same for the wall board and the cabinet. */
object SubMainBoards {
    val VOLTAGES = listOf("50V", "200V", "800V")

    fun spec(voltage: String): SubMainBoardSpec {
        val cable = {
            mods.eln.Eln.sixNodeItem.getDescriptor(mods.eln.Eln.findItemStack("$voltage Heavy Supply Cable", 1)) as ElectricalCableDescriptor
        }
        return when (voltage) {
            // Ways up to a heavy supply cable's current, set for a supply cable's; the incomer from a supply cable's
            // up to what its three ways take at the most (no more is of any use), set for a heavy supply cable's (a
            // feeder conduit line's).
            "50V" -> SubMainBoardSpec(mods.eln.Eln.LVU, cable,
                doubleArrayOf(20.0, 25.0, 32.0, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0, 160.0), 80.0,
                doubleArrayOf(80.0, 100.0, 125.0, 160.0, 200.0, 250.0, 320.0, 400.0, 480.0), 160.0)
            "200V" -> SubMainBoardSpec(mods.eln.Eln.MVU, cable,
                doubleArrayOf(10.0, 16.0, 20.0, 25.0, 32.0, 40.0, 50.0, 63.0, 80.0), 40.0,
                doubleArrayOf(40.0, 50.0, 63.0, 80.0, 100.0, 125.0, 160.0, 200.0, 240.0), 80.0)
            else -> SubMainBoardSpec(mods.eln.Eln.HVU, cable,
                doubleArrayOf(6.0, 10.0, 13.0, 16.0, 20.0, 25.0, 32.0, 40.0, 50.0), 25.0,
                doubleArrayOf(25.0, 32.0, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0, 150.0), 50.0)
        }
    }

    /** The wall board's model, and the cabinet's. */
    fun wallModel(voltage: String) = when (voltage) { "50V" -> "SMDB50"; "200V" -> "SMDB"; else -> "SMDB800" }
    fun cabinetModel(voltage: String) = when (voltage) { "50V" -> "SMDBTall50"; "200V" -> "SMDBTall"; else -> "SMDBTall800" }
}
