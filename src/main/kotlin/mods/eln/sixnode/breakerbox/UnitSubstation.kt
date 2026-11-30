package mods.eln.sixnode.breakerbox

import mods.eln.Eln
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
import mods.eln.misc.UtilsClient
import mods.eln.misc.VoltageLevelColor
import mods.eln.node.ComputerControllable
import mods.eln.node.NodeBase
import mods.eln.node.NodePeriodicPublishProcess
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
import mods.eln.sim.mna.component.VoltageSource
import mods.eln.sim.mna.process.TransformerInterSystemProcess
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import mods.eln.sixnode.electricalcable.FeederBundle
import mods.eln.sixnode.electricalcable.FeederConduits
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
 * A unit substation (a packaged or kiosk substation): a high voltage switch, a 4:1 transformer and a main board in one
 * enclosure, two blocks wide and two tall, one for each step of the voltage ladder ([UnitSubstationSpec]): 3200 to
 * 800 V, 800 to 200 V and 200 to 50 V, each rated a busway's worth of its low side (160, 64 and 32 kW).
 *
 * At its foot, as you face it: its high voltage in on the left of its left block (a busway or a supply cable of that
 * voltage); its low voltage out in front of its left block on a busway, straight from its low voltage bus behind the
 * main breaker; and the main board's four lines out on the right of its right block, on a feeder conduit.
 *
 * Inside: the high voltage breaker (the slowest of all, after the main board's), the transformer with an on-load tap
 * changer holding the low voltage side at 800 V as the step-up substation's does, its oil heating with the load and
 * tripping the high voltage breaker when too hot; then the main board ([SubMainBoardCore], as [MainBoards]).
 */
/** One step of the ladder: [lowVoltage] out of [highVoltage], up to [ratedPower]. */
class UnitSubstationSpec(
    val highVoltage: Double,
    val lowVoltage: Double,
    val ratedPower: Double,
    /** What its high voltage breaker can be set to; it comes set for its rated current. */
    val hvRatings: DoubleArray,
    /** The cable its high voltage side is made like: the busway of that voltage. */
    private val highCableOf: () -> ElectricalCableDescriptor,
    /** Its main board's, the low side's. */
    val board: SubMainBoardSpec
) {
    val highCurrent get() = ratedPower / highVoltage
    val lowCurrent get() = ratedPower / lowVoltage
    val highCable get() = highCableOf()
}

object UnitSubstations {
    /** The high voltage breaker: after everything below it. */
    const val HV_DELAY = 0.5
    const val HV_TRIP_SCALE = 6.0

    /** The tap changer, as the substations': taps of [TAP_STEP] either way, a tap every [TAP_DELAY] s out of [TAP_BAND]. */
    const val TAPS = 8
    const val TAP_STEP = 0.0125
    const val TAP_BAND = 0.015
    const val TAP_DELAY = 5.0
    /** The oil's rise above ambient: [RATED_RISE] at the rated load, a trip at [TRIP_RISE], a close again under [RESET_RISE]. */
    const val RATED_RISE = 50.0
    const val TRIP_RISE = 75.0
    const val RESET_RISE = 40.0
    const val OIL_TIME = 60.0
    const val WINDING_RESISTANCE = 0.02

    /** What the client asks of it, besides its main board's ([SubMainBoardSpec]'s ids). */
    const val HV_TOGGLE = 20
    const val HV_UP = 21
    const val HV_DOWN = 22
    const val TAP_DOWN = 23
    const val TAP_UP = 24
    const val TAP_AUTO = 25

    /** The unit substation whose low side is [voltage]: "800V", "200V" or "50V". */
    fun spec(voltage: String): UnitSubstationSpec {
        val mdb = MainBoards.spec(voltage)
        val board = SubMainBoardSpec(mdb.nominalVoltage, { mdb.cable }, mdb.ratings, mdb.defaultRating, mdb.incomerRatings,
            mdb.incomerDefault, mdb.ways, mdb.wayName, mdb.wayDelay, mdb.wayTripScale, mdb.incomerDelay, mdb.incomerTripScale,
            tapsConduit = false, incomerName = { tr("LV main breaker") })
        fun busway(v: String) = { Eln.sixNodeItem.getDescriptor(Eln.findItemStack("$v Busway", 1)) as ElectricalCableDescriptor }
        // The high voltage breaker goes up to the current of its rated power at its high voltage, what its low side's
        // four lines take together through the transformer, and no further.
        return when (voltage) {
            "800V" -> UnitSubstationSpec(Eln.VVU, Eln.HVU, 160e3, doubleArrayOf(10.0, 16.0, 20.0, 25.0, 32.0, 40.0, 50.0),
                busway("3200V"), board)
            "200V" -> UnitSubstationSpec(Eln.HVU, Eln.MVU, 64e3, doubleArrayOf(16.0, 25.0, 32.0, 40.0, 50.0, 63.0, 80.0),
                busway("800V"), board)
            else -> UnitSubstationSpec(Eln.MVU, Eln.LVU, 32e3, doubleArrayOf(32.0, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0, 160.0),
                busway("200V"), board)
        }
    }

    fun model(voltage: String) = when (voltage) { "800V" -> "UnitSubstation"; "200V" -> "UnitSubstation200"; else -> "UnitSubstation50" }
}

class UnitSubstationDescriptor(name: String, private val obj: Obj3D, val unit: UnitSubstationSpec) :
    TransparentNodeDescriptor(name, UnitSubstationElement::class.java, UnitSubstationRender::class.java), mods.eln.misc.PortLayout {
    val spec get() = unit.board
    private val model = BoardModel(obj, 0f, 0f, -1f, FeederConduits.LINES)
    private val hvHandle = obj.getPart("hvhandle")
    private val lamp = obj.getPart("lamp")

    init {
        voltageLevelColor = VoltageLevelColor.fromVoltage(unit.highVoltage)
    }

    override fun portSpots() = listOf(
        PortLabels.Spot(PortLabels.Rel.LEFT, PortLabels.Kind.SUPPLY), PortLabels.Spot(PortLabels.Rel.FRONT, PortLabels.Kind.LOADS),
        PortLabels.Spot(PortLabels.Rel.RIGHT, PortLabels.Kind.LOADS, aside = 1)
    )

    fun draw(states: Array<BreakerBoxLogic.State>, handles: FloatArray?, main: Float, hv: Float, energised: Boolean) {
        model.draw(states, handles, main)
        hvHandle?.draw(BoardModel.INCOMER_ANGLE * (2 * hv - 1), 0f, 0f, -1f)
        if (energised) UtilsClient.drawLight(lamp) else mods.eln.sixnode.protection.PartsDescriptor.drawDim(lamp)
    }

    override fun handleRenderType(item: ItemStack, type: IItemRenderer.ItemRenderType) = true

    override fun shouldUseRenderHelper(type: IItemRenderer.ItemRenderType, item: ItemStack,
                                       helper: IItemRenderer.ItemRendererHelper) = type != IItemRenderer.ItemRenderType.INVENTORY

    override fun renderItem(type: IItemRenderer.ItemRenderType, item: ItemStack, vararg data: Any) {
        if (type == IItemRenderer.ItemRenderType.INVENTORY) super.renderItem(type, item, *data)
        else {
            mods.eln.compat.client.GL11.glPushMatrix()
            mods.eln.compat.client.GL11.glScalef(0.4f, 0.4f, 0.4f)
            draw(Array(FeederConduits.LINES) { BreakerBoxLogic.State.ON }, null, 1f, 1f, false)
            mods.eln.compat.client.GL11.glPopMatrix()
        }
    }

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(tr("A unit substation: a high voltage breaker,\na transformer and a main board in one,\n%1$ V to %2$ V, up to %3$ kW.",
            Utils.plotValue(unit.highVoltage), Utils.plotValue(unit.lowVoltage), Utils.plotValue(unit.ratedPower / 1000)).split("\n"))
        list.add(tr("Two blocks wide and two tall, on the floor."))
        list.add(tr("At its foot: %1$ V in on the left, a busway out in front, a feeder conduit out on the right.",
            Utils.plotValue(unit.highVoltage)))
        list.add(tr("Its tap changer holds the low side at %1$ V.", Utils.plotValue(unit.lowVoltage)))
    }
}

class UnitSubstationElement(node: TransparentNode, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElement(node, descriptor), mods.eln.item.Lockable, ComputerControllable, SubMainBoardCore.Host, FeederBundle {
    private val desc = descriptor as UnitSubstationDescriptor
    private val unit get() = desc.unit
    val core = SubMainBoardCore(desc.spec, this)
    override val element: Any get() = this
    override val lockout get() = core.lockout
    override fun publish() = needPublish()
    override fun at(): Coordinate? = node?.coordinate
    override fun reconnectNode() {
        node?.reconnect()
    }
    override val feederLines get() = core.wayLoads

    val hvLoad = NbtElectricalLoad("hvLoad")
    private val highWinding = NbtElectricalLoad("highWinding")
    private val lowWinding = NbtElectricalLoad("lowWinding")
    private val hvContact = Resistor(hvLoad, highWinding)
    private val lowLink = Resistor(lowWinding, core.inLoad)
    private val highSource = VoltageSource("highSource", highWinding, null)
    private val lowSource = VoltageSource("lowSource", lowWinding, null)
    private val transformer = TransformerInterSystemProcess(highWinding, lowWinding, highSource, lowSource)
    val hv = BreakerBoxLogic(desc.unit.hvRatings, desc.unit.highCurrent, 1,
        UnitSubstations.HV_DELAY, UnitSubstations.HV_TRIP_SCALE)

    var tap = 0
        private set
    var tapAuto = true
        private set
    private var tapTimer = 0.0
    var oilRise = 0.0
        private set
    var overheated = false
        private set

    val hvClosed get() = hv.closed(0) && !lockout.isLocked && !overheated

    init {
        electricalLoadList.addAll(listOf(hvLoad, highWinding, lowWinding))
        electricalLoadList.addAll(core.loads)
        electricalComponentList.addAll(listOf(hvContact, lowLink, highSource, lowSource, Resistor(hvLoad, null).pullDown()))
        electricalComponentList.addAll(core.components)
        electricalProcessList.add(core.process)
        electricalProcessList.add(IProcess { dt -> step(dt) })
        slowProcessList.add(NodePeriodicPublishProcess(node, 1.0, 0.5))
        applyTap()
    }

    // ---------------------------------------------------------------- the high voltage side and the transformer

    private fun applyTap() {
        transformer.setRatio(unit.lowVoltage / unit.highVoltage * (1 + tap * UnitSubstations.TAP_STEP))
    }

    fun moveTap(by: Int): Boolean {
        val next = (tap + by).coerceIn(-UnitSubstations.TAPS, UnitSubstations.TAPS)
        if (next == tap) return false
        tap = next
        applyTap()
        play(SoundCommand("minecraft:block.iron_door.close").mulVolume(0.6f, 0.55f).mediumRange())
        needPublish()
        return true
    }

    private fun applyHv() {
        if (hvClosed) unit.highCable.applyTo(hvContact) else hvContact.resistance = BreakerBoxElement.OPEN_RESISTANCE
    }

    /** Switches the high voltage breaker; closing it after an overheat waits for the oil to cool. */
    fun setHv(on: Boolean): Boolean {
        if (on && lockout.isLocked) return false
        if (on && overheated) {
            if (oilRise > UnitSubstations.RESET_RISE) return false
            overheated = false
        }
        if (hv.closed(0) != on) {
            if (!on) ArcFlash.interrupt(at(), abs(hvLoad.voltage), hvContact.current, hv.ratedCurrent(0))
            hv.toggle(0)
        }
        applyHv()
        play(SoundCommand(if (on) "eln:breaker_box_close" else "eln:breaker_box_open").smallRange())
        needPublish()
        return true
    }

    override fun lockoutChanged() {
        applyHv()
        core.lockoutChanged()
    }

    private fun step(dt: Double) {
        val hvCurrent = if (hvClosed) hvContact.current else 0.0
        if (hv.step(0, hvCurrent, dt)) {
            ArcFlash.interrupt(at(), abs(hvLoad.voltage), hvCurrent, hv.ratedCurrent(0))
            applyHv()
            mods.eln.node.ElnAlarms.raise(this, "tripped", "High voltage breaker tripped at %.0f A".format(abs(hvCurrent)))
            play(SoundCommand("eln:substation_breaker").mediumRange())
            needPublish()
        }
        // Copper losses heat the oil, which the radiators cool, with a time constant of a minute.
        val load = max(abs(hvCurrent) / unit.highCurrent, abs(lowLink.current) / unit.lowCurrent)
        oilRise += dt * (UnitSubstations.RATED_RISE * load * load - oilRise) / UnitSubstations.OIL_TIME
        if (oilRise > UnitSubstations.TRIP_RISE && !overheated) {
            overheated = true
            applyHv()
            mods.eln.node.ElnAlarms.raise(this, "overheated", "Transformer overheated")
            needPublish()
        }
        regulate(dt)
    }

    /** The voltage regulating relay: a tap every [UnitSubstations.TAP_DELAY] s while the low side is out of its band. */
    private fun regulate(dt: Double) {
        val v = abs(lowWinding.voltage)
        val nominal = unit.lowVoltage
        if (!tapAuto || !hvClosed || v < nominal * 0.5) {
            tapTimer = 0.0
            return
        }
        val want = when {
            v < nominal * (1 - UnitSubstations.TAP_BAND) -> 1
            v > nominal * (1 + UnitSubstations.TAP_BAND) -> -1
            else -> 0
        }
        if (want == 0) {
            tapTimer = 0.0
            return
        }
        tapTimer += dt
        if (tapTimer >= UnitSubstations.TAP_DELAY) {
            tapTimer = 0.0
            moveTap(want)
        }
    }

    // ---------------------------------------------------------------- its ports

    /** At its foot: the high voltage in left of its left block, the busway out in front of it. */
    val highSide get() = front.left()
    val buswaySide get() = front
    /** The conduit, right of its right block (the ghost on its right): joined as a key no cable reaches (see ghostPort). */
    private val conduitKey get() = front.right() to LRDU.Left

    private fun ghostOffset() = intArrayOf(0, 0, 1).also { front.rotateFromXN(it) }

    override fun ghostPortOffsets(): List<IntArray> = listOf(ghostOffset())

    override fun ghostPort(dx: Int, dy: Int, dz: Int, side: Direction, lrdu: LRDU): Pair<Direction, LRDU>? {
        if (lrdu != LRDU.Down || !ghostOffset().contentEquals(intArrayOf(dx, dy, dz))) return null
        return if (side == front.right()) conduitKey else null
    }

    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? = when {
        side == conduitKey.first && lrdu == conduitKey.second -> core.wayLoads[0]
        lrdu != LRDU.Down -> null
        side == highSide -> hvLoad
        side == buswaySide -> core.busLoad
        else -> null
    }

    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? = null

    override fun getConnectionMask(side: Direction, lrdu: LRDU): Int = when {
        side == conduitKey.first && lrdu == conduitKey.second -> FeederConduits.MASK
        getElectricalLoad(side, lrdu) != null -> NodeBase.maskElectricalPower or NodeBase.maskHeavyFeeder
        else -> 0
    }

    override fun initialize() {
        unit.highCable.applyTo(hvLoad)
        highWinding.serialResistance = UnitSubstations.WINDING_RESISTANCE
        lowWinding.serialResistance = UnitSubstations.WINDING_RESISTANCE
        lowLink.resistance = UnitSubstations.WINDING_RESISTANCE
        core.initialize()
        applyTap()
        applyHv()
        connect()
    }

    override fun connectJob() {
        super.connectJob()
        Eln.simulator.mna.addProcess(transformer)
    }

    override fun disconnectJob() {
        super.disconnectJob()
        Eln.simulator.mna.removeProcess(transformer)
    }

    override fun multiMeterString(side: Direction) = Utils.plotVolt("HV:", hvLoad.voltage) + Utils.plotVolt(" LV:", core.busLoad.voltage)
    override fun thermoMeterString(side: Direction) = Utils.plotCelsius("Oil:", oilRise + getAmbientTemperatureCelsius())

    private fun portConnected(side: Direction, lrdu: LRDU = LRDU.Down) = node?.lrduCubeMask?.get(side, lrdu) == true

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        info[tr("High voltage")] = Utils.plotVolt("", hvLoad.voltage) + Utils.plotAmpere(" ", abs(hvContact.current))
        info[tr("HV breaker")] = when {
            overheated -> "§c" + tr("Tripped: overheated")
            hv.state[0] == BreakerBoxLogic.State.TRIPPED -> "§c" + tr("Tripped at %1$ A", "%.0f".format(hv.tripCurrent[0]))
            hv.closed(0) -> tr("On")
            else -> tr("Off")
        }
        info[tr("Tap")] = (if (tap > 0) "+$tap" else "$tap") + " " + (if (tapAuto) tr("(automatic)") else tr("(by hand)"))
        info[tr("Transformer")] = Utils.plotCelsius("", oilRise) + " " + tr("above ambient")
        core.waila(info)
        PortLabels.addTo(info, listOf(
            PortLabels.Port(PortLabels.left(), PortLabels.Kind.SUPPLY, tr("High voltage in"), portConnected(highSide)),
            PortLabels.Port(PortLabels.front(), PortLabels.Kind.LOADS, tr("Busway out"), portConnected(buswaySide)),
            PortLabels.Port(PortLabels.right(), PortLabels.Kind.LOADS, tr("Feeder conduit out"), portConnected(conduitKey.first, conduitKey.second))
        ))
        return info
    }

    override fun computerValues(): Map<String, Any?> = linkedMapOf<String, Any?>(
        "highVoltage" to hvLoad.voltage,
        "highCurrent" to hvContact.current,
        "hvBreaker" to hv.state[0].name.lowercase(),
        "overheated" to overheated,
        "oilRise" to oilRise,
        "tap" to tap,
        "tapAuto" to tapAuto
    ) + core.computerValues()

    override fun computerActions() = listOf(
        "setHvBreaker(on): switches the high voltage breaker; false while locked out or still too hot",
        "setTap(n): sets the tap by hand, from -8 to 8, taking the tap changer off automatic",
        "setTapAuto(on): the tap changer holds the low side's voltage by itself"
    ) + core.computerActions()

    override fun computerCall(action: String, args: List<Any?>): Any? = when (action) {
        "setHvBreaker" -> setHv(ComputerControllable.flag(args, 0, "on"))
        "setTap" -> {
            tapAuto = false
            moveTap(ComputerControllable.number(args, 0, "n").toInt().coerceIn(-UnitSubstations.TAPS, UnitSubstations.TAPS) - tap)
            needPublish()
            tap
        }
        "setTapAuto" -> {
            tapAuto = ComputerControllable.flag(args, 0, "on")
            needPublish()
            tapAuto
        }
        else -> core.computerCall(action, args)
    }

    override fun hasGui() = true

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            node!!.lrduCubeMask.getTranslate(Direction.YN).serialize(stream)
            stream.writeByte(hv.state[0].ordinal)
            stream.writeByte(hv.rating[0])
            stream.writeBoolean(overheated)
            stream.writeByte(tap)
            stream.writeBoolean(tapAuto)
            stream.writeFloat(oilRise.toFloat())
            stream.writeFloat(hvLoad.voltage.toFloat())
            stream.writeFloat(abs(core.busLoad.voltage).toFloat())
            core.serialize(stream)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream): Byte {
        val id = super.networkUnserialize(stream).toInt()
        try {
            val value = stream.readInt()
            when (id) {
                UnitSubstations.HV_TOGGLE -> setHv(!hv.closed(0) || overheated)
                UnitSubstations.HV_UP -> hv.cycleRating(0, true)
                UnitSubstations.HV_DOWN -> hv.cycleRating(0, false)
                UnitSubstations.TAP_DOWN, UnitSubstations.TAP_UP -> {
                    tapAuto = false
                    moveTap(if (id == UnitSubstations.TAP_UP) 1 else -1)
                }
                UnitSubstations.TAP_AUTO -> {
                    tapAuto = !tapAuto
                    tapTimer = 0.0
                }
                else -> core.handle(id, value)
            }
            needPublish()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return unserializeNulldId
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        core.readFromNBT(nbt)
        hv.readFromNBT(nbt, "hv_")
        tap = nbt.getInt("tap").coerceIn(-UnitSubstations.TAPS, UnitSubstations.TAPS)
        tapAuto = !nbt.contains("tapAuto") || nbt.getBoolean("tapAuto")
        oilRise = nbt.getDouble("oilRise")
        overheated = nbt.getBoolean("overheated")
        applyTap()
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        core.writeToNBT(nbt)
        hv.writeToNBT(nbt, "hv_")
        nbt.putInt("tap", tap)
        nbt.putBoolean("tapAuto", tapAuto)
        nbt.putDouble("oilRise", oilRise)
        nbt.putBoolean("overheated", overheated)
    }
}

class UnitSubstationRender(entity: TransparentNodeEntity, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElementRender(entity, descriptor) {
    private val desc = descriptor as UnitSubstationDescriptor
    val unit get() = desc.unit
    val view = SubMainBoardView(desc.spec)
    private val connections = LRDUMask()
    private var cableRender: CableRenderType? = null
    var hvState = BreakerBoxLogic.State.ON
    var hvRating = 0
    var overheated = false
    var tap = 0
    var tapAuto = true
    var oilRise = 0f
    var highVoltage = 0f
    var lowVoltage = 0f
    private val hvHandle = mods.eln.misc.SlewLimiter(BreakerBoxRender.HANDLE_SPEED)

    override fun draw() {
        // No cable stubs: its glands reach the edges of its blocks, and busways and conduits draw their own ends.
        front!!.glRotateXnRef()
        desc.draw(view.states, view.handlePositions(), view.incomerPosition, hvHandle.position, lowVoltage > desc.unit.lowVoltage * 0.5)
    }

    override fun refresh(deltaT: Float) {
        super.refresh(deltaT)
        view.refresh(deltaT)
        hvHandle.target = if (view.locked || overheated) 0f else BreakerBoxDescriptor.handleTarget(hvState)
        hvHandle.step(deltaT)
    }

    override fun getCableRenderSide(side: Direction, lrdu: LRDU): CableRenderDescriptor? = desc.spec.cable.render

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            connections.deserialize(stream)
            cableRender = null
            hvState = BreakerBoxLogic.State.entries[stream.readByte().toInt()]
            hvRating = stream.readByte().toInt()
            overheated = stream.readBoolean()
            tap = stream.readByte().toInt()
            tapAuto = stream.readBoolean()
            oilRise = stream.readFloat()
            highVoltage = stream.readFloat()
            lowVoltage = stream.readFloat()
            view.read(stream)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun newGuiDraw(side: Direction, player: Player): Screen = UnitSubstationGui(this)
}

/**
 * The high voltage side at the top (its breaker, the tap changer, the oil), then the main board's: its main breaker
 * and its four lines.
 */
class UnitSubstationGui(private val render: UnitSubstationRender) : GuiScreenEln() {
    private lateinit var hv: GuiButtonEln
    private lateinit var hvRating: GuiButtonEln
    private lateinit var tapDown: GuiButtonEln
    private lateinit var tapUp: GuiButtonEln
    private lateinit var tapAuto: GuiButtonEln
    private lateinit var incomer: GuiButtonEln
    private lateinit var incomerRating: GuiButtonEln
    private val handles = arrayOfNulls<GuiButtonEln>(FeederConduits.LINES)
    private val ratings = arrayOfNulls<GuiButtonEln>(FeederConduits.LINES)
    private val view get() = render.view
    private val unit get() = render.unit

    override fun newHelper() = GuiHelper(this, 240, LINES_Y + FeederConduits.LINES * ROW + 6)

    private fun y(line: Int) = LINES_Y + line * ROW

    override fun initGui() {
        super.initGui()
        hv = newGuiButton(90, 16, 56, "")
        hvRating = newGuiButton(150, 16, 44, "")
        tapDown = newGuiButton(90, 38, 20, "-")
        tapUp = newGuiButton(114, 38, 20, "+")
        tapAuto = newGuiButton(138, 38, 56, "")
        incomer = newGuiButton(90, 70, 56, "")
        incomerRating = newGuiButton(150, 70, 44, "")
        for (i in 0 until FeederConduits.LINES) {
            handles[i] = newGuiButton(90, y(i), 56, "")
            ratings[i] = newGuiButton(150, y(i), 44, "")
        }
    }

    private fun stateText(s: BreakerBoxLogic.State) = when (s) {
        BreakerBoxLogic.State.ON -> tr("On")
        BreakerBoxLogic.State.OFF -> tr("Off")
        BreakerBoxLogic.State.TRIPPED -> "§c" + tr("Tripped")
    }

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        hv.displayString = when {
            view.locked -> "§c" + tr("Locked")
            render.overheated -> "§c" + tr("Too hot")
            else -> stateText(render.hvState)
        }
        hvRating.displayString = "%.0f A".format(unit.hvRatings.getOrElse(render.hvRating) { 0.0 })
        tapAuto.displayString = if (render.tapAuto) tr("Automatic") else tr("By hand")
        incomer.displayString = if (view.locked) "§c" + tr("Locked") else stateText(view.incomer)
        incomerRating.displayString = "%.0f A".format(view.spec.incomerRatings.getOrElse(view.incomerRating) { 0.0 })
        for (i in 0 until FeederConduits.LINES) {
            handles[i]!!.displayString = stateText(view.states[i])
            ratings[i]!!.displayString = "%.0f A".format(view.spec.ratings.getOrElse(view.ratings[i]) { 0.0 })
        }
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        helper.drawString(6, 3, 0x404040, tr("Shift-click a rating to lower it."))
        helper.drawString(6, 21, 0x404040, tr("HV breaker"))
        helper.drawString(198, 21, 0x404040, Utils.plotVolt("", render.highVoltage.toDouble()).trim())
        helper.drawString(6, 43, 0x404040, tr("Tap %1$", if (render.tap > 0) "+${render.tap}" else "${render.tap}"))
        helper.drawString(198, 43, 0x404040, Utils.plotCelsius("", render.oilRise.toDouble()).trim())
        helper.drawString(6, 75, 0x404040, view.spec.incomerName())
        helper.drawString(198, 75, 0x404040, Utils.plotVolt("", render.lowVoltage.toDouble()).trim())
        for (i in 0 until FeederConduits.LINES) {
            helper.drawString(6, y(i) + 5, 0x404040, view.spec.wayName(i))
            helper.drawString(198, y(i) + 5, 0x404040, Utils.plotAmpere("", view.currents[i].toDouble()).trim())
        }
    }

    override fun guiObjectEvent(`object`: IGuiObject) {
        super.guiObjectEvent(`object`)
        val down = Screen.hasShiftDown()
        fun send(id: Int, v: Int = 0) = render.clientSendInt(id.toByte(), v)
        when {
            `object` === hv -> send(UnitSubstations.HV_TOGGLE)
            `object` === hvRating -> send(if (down) UnitSubstations.HV_DOWN else UnitSubstations.HV_UP)
            `object` === tapDown -> send(UnitSubstations.TAP_DOWN)
            `object` === tapUp -> send(UnitSubstations.TAP_UP)
            `object` === tapAuto -> send(UnitSubstations.TAP_AUTO)
            `object` === incomer -> send(SubMainBoardSpec.INCOMER)
            `object` === incomerRating -> send(if (down) SubMainBoardSpec.INCOMER_DOWN else SubMainBoardSpec.INCOMER_UP)
        }
        for (i in 0 until FeederConduits.LINES) {
            if (`object` === handles[i]) send(SubMainBoardSpec.TOGGLE, i)
            if (`object` === ratings[i]) send(if (down) SubMainBoardSpec.RATING_DOWN else SubMainBoardSpec.RATING_UP, i)
        }
    }

    companion object {
        const val ROW = 22
        const val LINES_Y = 94
    }
}
