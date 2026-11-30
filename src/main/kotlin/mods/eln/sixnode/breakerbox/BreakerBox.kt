package mods.eln.sixnode.breakerbox

import mods.eln.Eln
import mods.eln.cable.CableRenderDescriptor
import mods.eln.gui.GuiButtonEln
import mods.eln.gui.GuiHelper
import mods.eln.gui.GuiScreenEln
import mods.eln.gui.IGuiObject
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.Obj3D
import mods.eln.misc.Utils
import mods.eln.node.NodeBase
import mods.eln.node.NodeConnection
import mods.eln.node.six.SixNode
import mods.eln.node.six.SixNodeDescriptor
import mods.eln.node.six.SixNodeElement
import mods.eln.node.six.SixNodeElementRender
import mods.eln.node.six.SixNodeEntity
import mods.eln.sim.ArcFlash
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.IProcess
import mods.eln.sim.mna.component.Resistor
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.misc.VoltageLevelColor
import mods.eln.sim.process.destruct.VoltageStateWatchDog
import mods.eln.sim.process.destruct.WorldExplosion
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import mods.eln.sixnode.electricalcable.PowerBundle
import mods.eln.node.ComputerControllable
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
 * Sixteen miniature circuit breakers, like those of a house. Each trips by heat on an overload, the sooner the bigger
 * it is (a thermal element), and at once on a short circuit (a magnetic one), as a type B breaker does. Real breakers
 * take minutes on a small overload; these take at most [MAX_TRIP_TIME], so a bad circuit shows up quickly.
 */
class BreakerBoxLogic(
    /** The ratings it can be set to, in amps: up to what the lines of its voltage are made for. */
    val ratings: DoubleArray = DEFAULT_RATINGS,
    defaultRating: Double = 16.0,
    /** How many breakers. */
    val lines: Int = LINES,
    /**
     * Seconds a short circuit must last before the instant trip acts: 0 for a breaker box's, a little more for the
     * boards upstream of it, so that the breaker nearest a fault trips first and the others hold (discrimination).
     */
    val instantDelay: Double = 0.0,
    /** Stretches the overload curve: above 1 it trips later than a breaker box's on the same overload. */
    val tripTimeScale: Double = 1.0
) {
    enum class State { ON, OFF, TRIPPED }

    val state = Array(lines) { State.ON }
    val rating = IntArray(lines) { ratings.indices.minBy { abs(ratings[it] - defaultRating) } }
    /** How far each thermal element is towards tripping, 0 to 1. */
    val heat = DoubleArray(lines)
    /** The current each last tripped at. */
    val tripCurrent = DoubleArray(lines)
    /** Seconds each has seen a short circuit, against [instantDelay]. */
    private val shortTime = DoubleArray(lines)

    fun ratedCurrent(line: Int) = ratings[rating[line]]

    fun closed(line: Int) = state[line] == State.ON

    /** Advances breaker [line] carrying [current] by [dt]; returns true when it trips. */
    fun step(line: Int, current: Double, dt: Double): Boolean {
        val ratio = abs(current) / ratedCurrent(line)
        if (state[line] != State.ON) {
            heat[line] = max(0.0, heat[line] - dt / COOL_TIME)
            return false
        }
        if (ratio >= MAGNETIC_TRIP) {
            shortTime[line] += dt
            // Waiting out its delay, it is the instant trip that decides, not the thermal element.
            return if (shortTime[line] >= instantDelay) trip(line, current) else false
        }
        shortTime[line] = 0.0
        heat[line] = if (ratio > THERMAL_PICKUP) heat[line] + dt / tripTime(ratio)
        else max(0.0, heat[line] - dt / COOL_TIME)
        return if (heat[line] >= 1) trip(line, current) else false
    }

    private fun trip(line: Int, current: Double): Boolean {
        shortTime[line] = 0.0
        state[line] = State.TRIPPED
        tripCurrent[line] = abs(current)
        return true
    }

    /** The handle: on goes off, off or tripped goes on (a tripped breaker resets by being switched on). */
    fun toggle(line: Int) {
        state[line] = if (state[line] == State.ON) State.OFF else State.ON
    }

    fun cycleRating(line: Int, up: Boolean) {
        rating[line] = Math.floorMod(rating[line] + if (up) 1 else -1, ratings.size)
    }

    /** Seconds it takes to trip at [ratio] times its rating from cold; 0 for at once, infinite for never. */
    fun tripTime(ratio: Double): Double = when {
        ratio >= MAGNETIC_TRIP -> 0.0
        ratio <= THERMAL_PICKUP -> Double.POSITIVE_INFINITY
        // From MAX_TRIP_TIME just above the pickup down to nothing at the magnetic trip.
        else -> tripTimeScale * MAX_TRIP_TIME * Math.pow((MAGNETIC_TRIP - ratio) / (MAGNETIC_TRIP - THERMAL_PICKUP), 1.5)
    }

    /** [prefix] keeps the keys of two sets of breakers in one part apart. */
    fun writeToNBT(nbt: CompoundTag, prefix: String = "") {
        nbt.putByteArray(prefix + "states", ByteArray(lines) { state[it].ordinal.toByte() })
        nbt.putByteArray(prefix + "ratings", ByteArray(lines) { rating[it].toByte() })
        for (i in 0 until lines) nbt.putDouble(prefix + "heat$i", heat[i])
    }

    fun readFromNBT(nbt: CompoundTag, prefix: String = "") {
        val s = nbt.getByteArray(prefix + "states")
        val r = nbt.getByteArray(prefix + "ratings")
        for (i in 0 until lines) {
            if (i < s.size) state[i] = State.entries.getOrElse(s[i].toInt()) { State.OFF }
            if (i < r.size) rating[i] = r[i].toInt().coerceIn(0, ratings.size - 1)
            heat[i] = nbt.getDouble(prefix + "heat$i")
        }
    }

    companion object {
        const val LINES = PowerBundle.LINES
        /** The ratings of the 50 V box, whose lines are made for 20 A. */
        val DEFAULT_RATINGS = doubleArrayOf(2.0, 4.0, 6.0, 10.0, 13.0, 16.0, 20.0)
        /** Up to this many times its rating it never trips. */
        const val THERMAL_PICKUP = 1.13
        /** The longest it takes to trip, in seconds, just above [THERMAL_PICKUP]; about 3.4 s at twice its rating. */
        const val MAX_TRIP_TIME = 5.0
        /** Seconds for a hot element to cool back down. */
        const val COOL_TIME = 30.0
        /** From this many times its rating it trips at once. */
        const val MAGNETIC_TRIP = 5.0
    }
}

/**
 * A breaker box for one voltage: [nominalVoltage] is what it is made for (it burns out above 1.3 times that), [cable]
 * the cable of that voltage, whose resistance its supply and contacts have, and [bundle] the bundle drawn out of it.
 */
class BreakerBoxDescriptor(
    name: String, obj: Obj3D,
    val nominalVoltage: Double,
    private val cableOf: () -> ElectricalCableDescriptor,
    private val bundleOf: () -> ElectricalCableDescriptor?,
    /** The cable its supply needs, to carry all eight lines. */
    private val supplyOf: () -> ElectricalCableDescriptor?,
    /** What its breakers can be set to, in amps, and what they come set at. */
    val ratings: DoubleArray,
    val defaultRating: Double
) : PartsDescriptor(
    name, BreakerBoxElement::class.java, BreakerBoxRender::class.java, obj,
    listOf("case", "door") + (0 until BreakerBoxLogic.LINES).flatMap { listOf("handle$it", "led$it") }
), mods.eln.misc.PortLayout {
    override fun portSpots() = listOf(mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.FRONT, mods.eln.misc.PortLabels.Kind.SUPPLY), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.BACK, mods.eln.misc.PortLabels.Kind.LOADS))
    val cable get() = cableOf()
    val bundle get() = bundleOf()
    val supply get() = supplyOf()

    init {
        voltageLevelColor = VoltageLevelColor.fromVoltage(nominalVoltage)
    }

    /**
     * [handles] from 0 (down, off) through 0.5 (tripped) to 1 (up, on), as they swing; [door] from 0 (shut) to 1
     * (open).
     */
    fun draw(states: Array<BreakerBoxLogic.State>, handles: FloatArray? = null, door: Float = 0f) {
        val lit = HashSet<String>()
        val skip = ArrayList<String>()
        skip.add("door")
        for (i in states.indices) {
            skip.add("handle$i")
            if (states[i] == BreakerBoxLogic.State.TRIPPED) lit.add("led$i")
        }
        drawParts(lit, *skip.toTypedArray())
        // On a wall the model's -z is up and its +y is to the left, so the breakers run along y, their handles turn
        // about y (a positive angle tips them up, on) and the door, hinged on its left (+y) edge, about z.
        for (i in states.indices) {
            val p = handles?.get(i) ?: handleTarget(states[i])
            parts["handle$i"]?.draw(HANDLE_ANGLE * (2 * p - 1), 0f, 1f, 0f)
        }
        parts["door"]?.draw(DOOR_ANGLE * door, 0f, 0f, 1f)
    }

    override fun drawItem() = draw(Array(BreakerBoxLogic.LINES) { BreakerBoxLogic.State.ON })

    companion object {
        const val HANDLE_ANGLE = 35f
        const val DOOR_ANGLE = 105f

        /** Where a handle comes to rest: up when on, down when off, in the middle when tripped. */
        fun handleTarget(state: BreakerBoxLogic.State) = when (state) {
            BreakerBoxLogic.State.ON -> 1f
            BreakerBoxLogic.State.TRIPPED -> 0.5f
            else -> 0f
        }
    }

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(tr("Eight circuit breakers that feed the lines\nof a power bundle cable from one supply.").split("\n"))
        list.add(tr("Front: supply. Back: power bundle cable."))
        list.add(Utils.plotVolt(tr("Nominal voltage: "), nominalVoltage))
        list.add(tr("Breakers from %1$ to %2$ A; feed it with a supply cable.", Utils.plotValue(ratings.first()), Utils.plotValue(ratings.last())))
        list.add(tr("Each trips on a lasting overload or at once on a short circuit."))
        list.add(tr("Breaking a short circuit can make an arc flash."))
    }
}

class BreakerBoxElement(sixNode: SixNode, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElement(sixNode, side, descriptor), PowerBundle, mods.eln.item.Lockable, mods.eln.node.ComputerControllable,
    mods.eln.item.IConfigurable {

    /** What each circuit feeds, as named in the box's screen; empty for none. */
    val names = Array(BreakerBoxLogic.LINES) { "" }
    /** The hour of the Minecraft day each circuit switches itself on and off at; -1 for never. */
    val onHour = IntArray(BreakerBoxLogic.LINES) { -1 }
    val offHour = IntArray(BreakerBoxLogic.LINES) { -1 }
    private var lastHour = -1

    /** The hour of the Minecraft day, 0 to 23 (the day starts at 6 o'clock). */
    private fun hour(): Int {
        val c = sixNode?.coordinate ?: return -1
        if (!c.worldExist) return -1
        return (((c.world().dayTime + 6000) % 24000) / 1000).toInt()
    }

    /** Switches the circuits whose hour has come; a tripped one stays tripped. */
    private fun schedule() {
        val h = hour()
        if (h < 0 || h == lastHour) return
        val first = lastHour < 0
        lastHour = h
        if (first) return
        for (i in 0 until BreakerBoxLogic.LINES) {
            if (onHour[i] == h && logic.state[i] == BreakerBoxLogic.State.OFF && !lockout.isLocked) toggle(i)
            if (offHour[i] == h && logic.state[i] == BreakerBoxLogic.State.ON) toggle(i)
        }
    }

    override fun readConfigTool(compound: CompoundTag, invoker: Player?) {
        if (!compound.contains("bbRatings")) return
        val ratings = compound.getIntArray("bbRatings")
        val on = compound.getIntArray("bbOn")
        val off = compound.getIntArray("bbOff")
        for (i in 0 until BreakerBoxLogic.LINES) {
            if (i < ratings.size) logic.rating[i] = ratings[i].coerceIn(0, desc.ratings.size - 1)
            if (i < on.size) onHour[i] = on[i]
            if (i < off.size) offHour[i] = off[i]
            names[i] = compound.getString("bbName$i")
        }
        needPublish()
    }

    override fun writeConfigTool(compound: CompoundTag, invoker: Player?) {
        compound.putIntArray("bbRatings", IntArray(BreakerBoxLogic.LINES) { logic.rating[it] })
        compound.putIntArray("bbOn", onHour.copyOf())
        compound.putIntArray("bbOff", offHour.copyOf())
        for (i in 0 until BreakerBoxLogic.LINES) compound.putString("bbName$i", names[i])
    }

    override fun computerValues(): Map<String, Any?> = linkedMapOf(
        "supplyVoltage" to inLoad.voltage,
        "supplyCurrent" to inLoad.current,
        "nominalVoltage" to desc.nominalVoltage,
        "locked" to lockout.isLocked,
        "lockedBy" to lockout.owners().toList(),
        "breakers" to (0 until BreakerBoxLogic.LINES).map { i ->
            linkedMapOf(
                "line" to i + 1,
                "color" to PowerBundle.colorName(i),
                "name" to names[i],
                "state" to logic.state[i].name.lowercase(),
                "rating" to logic.ratedCurrent(i),
                "current" to if (logic.closed(i) && !lockout.isLocked) Math.abs(contacts[i].current) else 0.0
            )
        }
    )

    override fun computerActions() = listOf(
        "setBreaker(line, on): switches breaker 1 to 8 on or off; false while the box is locked out",
        "setRating(line, amps): sets its rating, rounded to one it has"
    )

    override fun computerCall(action: String, args: List<Any?>): Any? {
        val line = ComputerControllable.number(args, 0, "line").toInt() - 1
        if (line !in 0 until BreakerBoxLogic.LINES) throw IllegalArgumentException("line must be 1 to 8")
        return when (action) {
            "setBreaker" -> {
                val on = ComputerControllable.flag(args, 1, "on")
                if (on && lockout.isLocked) return false
                if (logic.closed(line) != on) toggle(line)
                true
            }
            "setRating" -> {
                val amps = ComputerControllable.number(args, 1, "amps")
                val ratings = logic.ratings
                logic.rating[line] = ratings.indices.minBy { Math.abs(ratings[it] - amps) }
                needPublish()
                logic.ratedCurrent(line)
            }
            else -> throw IllegalArgumentException("no action $action")
        }
    }

    /** A padlock locks the main switch of the box off: every line is dead, whatever its breaker. */
    override val lockout = mods.eln.item.Lockout()

    override fun lockoutChanged() {
        for (i in contacts.indices) {
            if (lockout.isLocked && logic.closed(i)) open(i, contacts[i].current)
            applyContact(i)
        }
        needPublish()
    }
    private val desc = descriptor as BreakerBoxDescriptor

    val inLoad = NbtElectricalLoad("inLoad")
    override val bundleLoads = Array(BreakerBoxLogic.LINES) { NbtElectricalLoad("line$it") }
    val contacts = Array(BreakerBoxLogic.LINES) { Resistor(inLoad, bundleLoads[it]) }
    val logic = BreakerBoxLogic(desc.ratings, desc.defaultRating)

    init {
        electricalLoadList.add(inLoad)
        electricalComponentList.add(Resistor(inLoad, null).pullDown())
        for (i in bundleLoads.indices) {
            electricalLoadList.add(bundleLoads[i])
            electricalComponentList.add(contacts[i])
            electricalComponentList.add(Resistor(bundleLoads[i], null).pullDown())
        }
        electricalProcessList.add(IProcess { dt -> step(dt) })
        slowProcessList.add(IProcess { _ -> schedule() })
        // Fed above what it is made for, it burns out.
        slowProcessList.add(VoltageStateWatchDog(inLoad).setNominalVoltage(desc.nominalVoltage)
            .setDestroys(WorldExplosion(this).machineExplosion()))
    }

    private fun step(dt: Double) {
        var changed = false
        for (i in contacts.indices) {
            val current = if (logic.closed(i) && !lockout.isLocked) contacts[i].current else 0.0
            if (logic.step(i, current, dt)) {
                open(i, current)
                changed = true
                mods.eln.node.ElnAlarms.raise(this, "tripped", "Line %d (%s) tripped at %.0f A".format(i + 1, PowerBundle.colorName(i), Math.abs(current)))
            }
        }
        if (changed) {
            play(SoundCommand("eln:breaker_box_trip").smallRange())
            needPublish()
        }
    }

    private fun open(line: Int, current: Double) {
        ArcFlash.interrupt(coordinate, max(abs(inLoad.voltage), abs(bundleLoads[line].voltage)), current,
            logic.ratedCurrent(line))
        contacts[line].resistance = OPEN_RESISTANCE
    }

    /** Works the handle of breaker [line]: off if on, on if off or tripped. */
    fun toggle(line: Int) {
        if (logic.closed(line)) open(line, contacts[line].current)
        logic.toggle(line)
        applyContact(line)
        play(SoundCommand(if (logic.closed(line)) "eln:breaker_box_close" else "eln:breaker_box_open").smallRange())
        needPublish()
    }

    private fun applyContact(line: Int) {
        if (logic.closed(line) && !lockout.isLocked) desc.cable.applyTo(contacts[line])
        else contacts[line].resistance = OPEN_RESISTANCE
    }

    override fun initialize() {
        (desc.supply ?: desc.cable).applyTo(inLoad)
        for (i in bundleLoads.indices) {
            desc.cable.applyTo(bundleLoads[i])
            applyContact(i)
        }
    }

    override fun getElectricalLoad(lrdu: LRDU, mask: Int): ElectricalLoad? = when (lrdu) {
        front -> inLoad
        front.inverse() -> bundleLoads.getOrNull(PowerBundle.lineFor(mask))
        else -> null
    }

    override fun getThermalLoad(lrdu: LRDU, mask: Int) = null

    override fun getConnectionMask(lrdu: LRDU): Int = when (lrdu) {
        front -> NodeBase.maskElectricalPower
        front.inverse() -> NodeBase.maskPowerBundle
        else -> 0
    }

    override fun newConnectionAt(connection: NodeConnection?, isA: Boolean) {
        PowerBundle.connectOtherLines(this, connection ?: return, isA)
    }

    override fun multiMeterString(): String = Utils.plotVolt("U:", inLoad.voltage) + Utils.plotAmpere("I:", inLoad.current)

    override fun thermoMeterString(): String = ""

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        info[tr("Supply")] = Utils.plotVolt("", inLoad.voltage) + Utils.plotAmpere(" ", inLoad.current)
        if (lockout.isLocked) info[tr("Lockout")] = lockout.describe()
        for (i in 0 until BreakerBoxLogic.LINES) {
            val current = abs(contacts[i].current)
            val line = when (logic.state[i]) {
                BreakerBoxLogic.State.TRIPPED -> tr("Tripped at %1$ A", "%.0f".format(logic.tripCurrent[i]))
                BreakerBoxLogic.State.OFF -> continue
                BreakerBoxLogic.State.ON -> if (current < 0.05) continue
                else Utils.plotAmpere("", current) + " / " + Utils.plotAmpere("", logic.ratedCurrent(i))
            }
            info[if (names[i].isEmpty()) PowerBundle.colorName(i) else PowerBundle.colorName(i) + " (" + names[i] + ")"] = line
        }
        mods.eln.misc.PortLabels.addTo(info, listOf(
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.front(), mods.eln.misc.PortLabels.Kind.SUPPLY, tr("Supply"), portConnected(front)),
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.back(), mods.eln.misc.PortLabels.Kind.LOADS, tr("Circuits"), portConnected(front.inverse()))
        ))
        return info
    }

    private fun portConnected(lrdu: LRDU) = sixNode?.lrduElementMask?.get(side, lrdu) == true

    override fun hasGui() = true

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            for (i in 0 until BreakerBoxLogic.LINES) {
                stream.writeByte(logic.state[i].ordinal)
                stream.writeByte(logic.rating[i])
                stream.writeUTF(names[i])
                stream.writeByte(onHour[i])
                stream.writeByte(offHour[i])
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            val id = stream.readByte().toInt()
            when (id) {
                SET_NAME -> {
                    val text = stream.readUTF()
                    val line = text.substringBefore(':').toIntOrNull() ?: return
                    if (line !in 0 until BreakerBoxLogic.LINES) return
                    names[line] = text.substringAfter(':').trim().take(24)
                }
                ON_HOUR, OFF_HOUR -> {
                    val v = stream.readInt()
                    val line = v shr 8
                    if (line !in 0 until BreakerBoxLogic.LINES) return
                    val hour = ((v and 0xFF).toByte().toInt()).coerceIn(-1, 23)
                    if (id == ON_HOUR) onHour[line] = hour else offHour[line] = hour
                }
                TOGGLE, RATING_UP, RATING_DOWN -> {
                    val line = stream.readInt()
                    if (line !in 0 until BreakerBoxLogic.LINES) return
                    when (id) {
                        TOGGLE -> toggle(line)
                        RATING_UP -> logic.cycleRating(line, true)
                        RATING_DOWN -> logic.cycleRating(line, false)
                    }
                }
            }
            needPublish()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        logic.readFromNBT(nbt)
        lockout.readFromNBT(nbt)
        for (i in 0 until BreakerBoxLogic.LINES) {
            names[i] = nbt.getString("name$i")
            onHour[i] = if (nbt.contains("on$i")) nbt.getInt("on$i") else -1
            offHour[i] = if (nbt.contains("off$i")) nbt.getInt("off$i") else -1
        }
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        logic.writeToNBT(nbt)
        lockout.writeToNBT(nbt)
        for (i in 0 until BreakerBoxLogic.LINES) {
            nbt.putString("name$i", names[i])
            nbt.putInt("on$i", onHour[i])
            nbt.putInt("off$i", offHour[i])
        }
    }

    companion object {
        const val TOGGLE = 1
        const val RATING_UP = 2
        const val RATING_DOWN = 3
        const val SET_NAME = 4
        const val ON_HOUR = 5
        const val OFF_HOUR = 6
        /** An open breaker: far above the pull-down of the line, so a dead line reads 0 V and not half the supply. */
        const val OPEN_RESISTANCE = mods.eln.sim.mna.misc.MnaConst.ultraImpedance
    }
}

class BreakerBoxRender(entity: SixNodeEntity, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElementRender(entity, side, descriptor) {
    private val desc = descriptor as BreakerBoxDescriptor
    val states = Array(BreakerBoxLogic.LINES) { BreakerBoxLogic.State.ON }
    val ratings = IntArray(BreakerBoxLogic.LINES)
    val names = Array(BreakerBoxLogic.LINES) { "" }
    val onHour = IntArray(BreakerBoxLogic.LINES) { -1 }
    val offHour = IntArray(BreakerBoxLogic.LINES) { -1 }
    val ratingList get() = desc.ratings

    private val handles = Array(BreakerBoxLogic.LINES) { mods.eln.misc.SlewLimiter(HANDLE_SPEED) }
    private val door = mods.eln.misc.SlewLimiter(DOOR_SPEED)
    private var shown = false

    private var lastDraw = 0L
    private var doorHold = 0f

    override fun draw() {
        super.draw()
        // The door follows the screen in real time: a screen pauses a single player game, and its ticks with it.
        val now = System.nanoTime()
        val dt = if (lastDraw == 0L) 0f else ((now - lastDraw) / 1e9f).coerceIn(0f, 0.1f)
        lastDraw = now
        val screen = net.minecraft.client.Minecraft.getInstance().screen
        // It stays open a few seconds after the screen closes, to see the handles that were just switched.
        if (screen is BreakerBoxGui && screen.render === this) doorHold = DOOR_HOLD else doorHold -= dt
        door.target = if (doorHold > 0f) 1f else 0f
        door.step(dt)
        front!!.glRotateOnX()
        desc.draw(states, FloatArray(BreakerBoxLogic.LINES) { handles[it].position }, door.position)
    }

    override fun refresh(deltaT: Float) {
        super.refresh(deltaT)
        for (i in handles.indices) {
            handles[i].target = BreakerBoxDescriptor.handleTarget(states[i])
            // Fresh on screen, the handles are where they are, not swinging into place.
            if (!shown) handles[i].position = handles[i].target
            handles[i].step(deltaT)
        }
        shown = true
    }

    override fun publishUnserialize(stream: DataInputStream) {
        super.publishUnserialize(stream)
        try {
            for (i in 0 until BreakerBoxLogic.LINES) {
                states[i] = BreakerBoxLogic.State.entries[stream.readByte().toInt()]
                ratings[i] = stream.readByte().toInt()
                names[i] = stream.readUTF()
                onHour[i] = stream.readByte().toInt()
                offHour[i] = stream.readByte().toInt()
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun getCableRender(lrdu: LRDU): CableRenderDescriptor? = when (lrdu) {
        front -> (desc.supply ?: desc.cable).render
        front!!.inverse() -> desc.bundle?.render
        else -> null
    }

    override fun newGuiDraw(side: Direction, player: Player): Screen = BreakerBoxGui(this)

    companion object {
        /** How fast a handle swings and the door opens, in their range a second. */
        const val HANDLE_SPEED = 6f
        const val DOOR_SPEED = 2.5f
        /** Seconds the door stays open after its screen closes. */
        const val DOOR_HOLD = 3f
    }
}

/** Two columns of four breakers: a color tag, the handle (on, off or tripped) and the rating. */
/**
 * Two columns of four breakers: a color tag (which picks the circuit to name and schedule below), the handle (on, off
 * or tripped) and the rating; under them, the picked circuit's name and the hours it switches itself on and off.
 */
class BreakerBoxGui(val render: BreakerBoxRender) : GuiScreenEln() {
    private val handles = arrayOfNulls<GuiButtonEln>(BreakerBoxLogic.LINES)
    private val ratings = arrayOfNulls<GuiButtonEln>(BreakerBoxLogic.LINES)
    private val tags = arrayOfNulls<GuiButtonEln>(BreakerBoxLogic.LINES)
    private lateinit var name: mods.eln.gui.GuiTextFieldEln
    private lateinit var onButton: GuiButtonEln
    private lateinit var offButton: GuiButtonEln
    private var picked = 0

    override fun newHelper() = GuiHelper(this, 2 * COLUMN + 8, 14 + 4 * ROW + 4 + 46)

    private fun x(line: Int) = 6 + (line / 4) * COLUMN
    private fun y(line: Int) = 14 + (line % 4) * ROW
    private val bottom get() = 14 + 4 * ROW + 4

    override fun initGui() {
        super.initGui()
        for (i in 0 until BreakerBoxLogic.LINES) {
            tags[i] = newGuiButton(x(i), y(i), 12, "")
            handles[i] = newGuiButton(x(i) + 14, y(i), 52, "")
            ratings[i] = newGuiButton(x(i) + 68, y(i), 34, "")
        }
        name = newGuiTextField(70, bottom + 4, 140)
        name.setObserver(this)
        name.setComment(arrayOf(tr("What this circuit feeds.")))
        onButton = newGuiButton(6, bottom + 22, 100, "")
        offButton = newGuiButton(110, bottom + 22, 100, "")
        pick(0)
    }

    private fun pick(line: Int) {
        picked = line
        name.setText(render.names[line])
    }

    private fun hourText(h: Int) = if (h < 0) tr("never") else "%02d:00".format(h)

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        for (i in 0 until BreakerBoxLogic.LINES) {
            handles[i]!!.displayString = when (render.states[i]) {
                BreakerBoxLogic.State.ON -> tr("On")
                BreakerBoxLogic.State.OFF -> tr("Off")
                BreakerBoxLogic.State.TRIPPED -> "§c" + tr("Tripped")
            }
            val rating = render.ratingList.getOrElse(render.ratings[i]) { 0.0 }
            ratings[i]!!.displayString = "%.0f A".format(rating)
            tags[i]!!.displayString = if (i == picked) "\u25b6" else ""
        }
        onButton.displayString = tr("Switch on: %1$", hourText(render.onHour[picked]))
        offButton.displayString = tr("Switch off: %1$", hourText(render.offHour[picked]))
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        helper.drawString(6, 3, 0x404040, tr("Shift-click a rating to lower it."))
        for (i in 0 until BreakerBoxLogic.LINES) {
            val rgb = PowerBundle.colorRgb[i]
            if (i != picked) {
                helper.drawRect(x(i) + 1, y(i) + 5, x(i) + 11, y(i) + 15, 0xFF000000.toInt())
                helper.drawRect(x(i) + 2, y(i) + 6, x(i) + 10, y(i) + 14, 0xFF000000.toInt() or rgb)
            }
        }
        helper.drawString(6, bottom + 6, 0x404040, PowerBundle.colorName(picked) + ":")
    }

    override fun textFieldNewValue(textField: mods.eln.gui.GuiTextFieldEln, value: String) {
        if (textField === name) render.clientSetString(BreakerBoxElement.SET_NAME.toByte(), "$picked:$value")
    }

    override fun guiObjectEvent(`object`: IGuiObject) {
        super.guiObjectEvent(`object`)
        for (i in 0 until BreakerBoxLogic.LINES) {
            if (`object` === tags[i]) pick(i)
            if (`object` === handles[i]) render.clientSetInt(BreakerBoxElement.TOGGLE.toByte(), i)
            if (`object` === ratings[i]) {
                val down = Screen.hasShiftDown()
                render.clientSetInt((if (down) BreakerBoxElement.RATING_DOWN else BreakerBoxElement.RATING_UP).toByte(), i)
            }
        }
        // The hours go never, 0, 1 ... 23, never; shift goes back.
        fun next(h: Int) = if (Screen.hasShiftDown()) (if (h < 0) 23 else h - 1) else (if (h >= 23) -1 else h + 1)
        if (`object` === onButton) {
            val h = next(render.onHour[picked])
            render.onHour[picked] = h
            render.clientSetInt(BreakerBoxElement.ON_HOUR.toByte(), (picked shl 8) or (h and 0xFF))
        }
        if (`object` === offButton) {
            val h = next(render.offHour[picked])
            render.offHour[picked] = h
            render.clientSetInt(BreakerBoxElement.OFF_HOUR.toByte(), (picked shl 8) or (h and 0xFF))
        }
    }

    companion object {
        const val COLUMN = 108
        const val ROW = 21
    }
}
