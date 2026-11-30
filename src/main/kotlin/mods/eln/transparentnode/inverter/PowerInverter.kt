package mods.eln.transparentnode.inverter

import mods.eln.Eln
import mods.eln.cable.CableRenderType
import mods.eln.compat.*
import mods.eln.compat.client.GL11
import mods.eln.gui.GuiButtonEln
import mods.eln.gui.GuiHelper
import mods.eln.gui.GuiScreenEln
import mods.eln.gui.GuiTextFieldEln
import mods.eln.gui.IGuiObject
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Coordinate
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.LRDUMask
import mods.eln.misc.ModelScreen
import mods.eln.misc.Obj3D
import mods.eln.misc.Utils
import mods.eln.misc.UtilsClient
import mods.eln.node.ComputerControllable
import mods.eln.node.NodeBase
import mods.eln.node.NodePeriodicPublishProcess
import mods.eln.node.transparent.TransparentNode
import mods.eln.node.transparent.TransparentNodeDescriptor
import mods.eln.node.transparent.TransparentNodeElement
import mods.eln.node.transparent.TransparentNodeElementRender
import mods.eln.node.transparent.TransparentNodeEntity
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.IProcess
import mods.eln.sim.ThermalLoad
import mods.eln.sim.mna.component.Resistor
import mods.eln.sim.mna.component.ResistorSwitch
import mods.eln.sim.mna.misc.MnaConst
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import mods.eln.sixnode.mppt.ChargerSource
import mods.eln.sixnode.mppt.MpptLogic
import mods.eln.sixnode.wirelesssignal.IWirelessSignalTx
import mods.eln.sixnode.wirelesssignal.tx.WirelessSignalTxElement
import net.minecraft.client.gui.screens.Screen
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Inverters that are machines: a hybrid inverter (solar panels, a battery, the grid and a backed-up load in one block,
 * which carries the load through an outage) and a central inverter (the panels of a solar farm, fed into the grid at
 * 3.2 kV). Both track the panels' maximum power point, back off when the grid voltage runs high, can be limited from
 * their screen, SCADA or a computer, and count what they produce.
 */
class PowerInverterDescriptor(
    name: String, private val obj: Obj3D,
    val nominalVoltage: Double,
    val ratedPower: Double,
    val pvMaxVoltage: Double,
    /** For each panel input. */
    val pvMaxCurrent: Double,
    /** A hybrid inverter has a battery, a grid and a load; a central inverter two panel inputs and the grid. */
    val hybrid: Boolean,
    /**
     * Mounted on a wall behind it, two blocks high: the battery comes in at the front of its bottom block, the grid on
     * top of it, the panels and the loads at the left and right of its top block, so no two cables run side by side.
     */
    val wall: Boolean = false,
    private val cableOf: () -> ElectricalCableDescriptor
) : TransparentNodeDescriptor(name, PowerInverterElement::class.java, PowerInverterRender::class.java), mods.eln.misc.PortLayout {
    override fun portSpots() = when {
        wall -> listOf(mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.FRONT, mods.eln.misc.PortLabels.Kind.BATTERY), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.TOP, mods.eln.misc.PortLabels.Kind.GRID, true), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.LEFT, mods.eln.misc.PortLabels.Kind.SOLAR, true), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.RIGHT, mods.eln.misc.PortLabels.Kind.LOADS, true))
        hybrid -> listOf(mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.FRONT, mods.eln.misc.PortLabels.Kind.LOADS), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.BACK, mods.eln.misc.PortLabels.Kind.GRID), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.LEFT, mods.eln.misc.PortLabels.Kind.SOLAR), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.RIGHT, mods.eln.misc.PortLabels.Kind.BATTERY))
        else -> listOf(mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.FRONT, mods.eln.misc.PortLabels.Kind.GRID), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.LEFT, mods.eln.misc.PortLabels.Kind.SOLAR), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.RIGHT, mods.eln.misc.PortLabels.Kind.SOLAR))
    }
    val cable get() = cableOf()
    private val main = obj.getPart("main")
    private val lampGrid = obj.getPart("lampgrid")
    private val lampIsland = obj.getPart("lampisland")
    /** The front's display (script/blender_models/inverters.py): PowerInverterRender writes on it. */
    private val screen = obj.getPart("screen")
    /** Made on first use, by the render (client side). */
    val display by lazy { mods.eln.misc.ModelScreen.fromObj(obj) }
    val efficiency = 0.97
    val standbyPower = ratedPower * 0.002
    val pvInputs = if (hybrid) 1 else 2

    fun draw(gridOn: Boolean, island: Boolean) {
        main?.draw()
        screen?.draw()
        fun lamp(part: mods.eln.misc.Obj3D.Obj3DPart?, on: Boolean) {
            if (on) UtilsClient.drawLight(part) else part?.let {
                GL11.glColor4f(0.3f, 0.3f, 0.3f, 1f); it.draw(); GL11.glColor4f(1f, 1f, 1f, 1f)
            }
        }
        lamp(lampGrid, gridOn)
        lamp(lampIsland, island)
    }

    override fun handleRenderType(item: ItemStack, type: IItemRenderer.ItemRenderType) = true

    override fun shouldUseRenderHelper(type: IItemRenderer.ItemRenderType, item: ItemStack,
                                       helper: IItemRenderer.ItemRendererHelper) =
        type != IItemRenderer.ItemRenderType.INVENTORY

    override fun renderItem(type: IItemRenderer.ItemRenderType, item: ItemStack, vararg data: Any) {
        if (type == IItemRenderer.ItemRenderType.INVENTORY) super.renderItem(type, item, *data)
        else {
            GL11.glPushMatrix()
            if (!hybrid) GL11.glScalef(0.5f, 0.5f, 0.5f)
            draw(false, false)
            GL11.glPopMatrix()
        }
    }

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.add(Utils.plotVolt(tr("Nominal voltage: "), nominalVoltage))
        list.add(Utils.plotPower(tr("Rated power: "), ratedPower))
        list.add(Utils.plotVolt(tr("Maximum input voltage: "), pvMaxVoltage))
        if (hybrid) {
            list.addAll(tr("Solar panels, a battery, the grid and your\nloads in one: it keeps the battery charged,\nruns the loads through an outage, and can\nstart a generator when the battery runs low.").split("\n"))
            if (wall) {
                list.add(tr("Mount it with its back to a wall."))
                list.add(tr("Bottom front: battery. Top: grid."))
                list.add(tr("Upper left: panels. Upper right: loads."))
            } else list.add(tr("Front: loads. Back: grid. Left: panels. Right: battery."))
        } else {
            list.addAll(tr("Feeds a solar farm into the grid. Stops\nwhen the grid is down, and backs off when\nits voltage runs high.").split("\n"))
            list.add(tr("Front: grid. Left and right: panels."))
        }
    }
}

class PowerInverterElement(node: TransparentNode, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElement(node, descriptor), ComputerControllable, IWirelessSignalTx, mods.eln.item.IConfigurable {
    private val desc = descriptor as PowerInverterDescriptor

    override fun readConfigTool(compound: CompoundTag, invoker: Player?) {
        if (!compound.contains("invExport")) return
        mode = Mode.entries.getOrElse(compound.getInt("invMode")) { Mode.BACKUP }
        exportLimit = compound.getDouble("invExport").coerceIn(0.0, 1.0)
        if (compound.contains("invChannel")) changeChannel(compound.getString("invChannel"))
        needPublish()
    }

    override fun writeConfigTool(compound: CompoundTag, invoker: Player?) {
        compound.putInt("invMode", mode.ordinal)
        compound.putDouble("invExport", exportLimit)
        compound.putString("invChannel", generatorChannel)
    }

    /** What a hybrid inverter does with its battery while the grid is up. */
    enum class Mode {
        /** Keeps the battery full for outages, charging it from the grid when the sun does not. */
        BACKUP,
        /** Runs the loads from the sun, then the battery, and buys from the grid only what is missing. */
        SELF_USE,
        /** Sells the sun's power and the battery's, down to half of it, to the grid. */
        EXPORT
    }

    /** Front: the loads (hybrid) or the grid (central). */
    val loadLoad = NbtElectricalLoad("loadLoad")
    /** Back of a hybrid: the grid. */
    val gridLoad = NbtElectricalLoad("gridLoad")
    val batteryLoad = NbtElectricalLoad("batteryLoad")
    val pvLoads = List(desc.pvInputs) { NbtElectricalLoad("pvLoad$it") }
    private val pvResistors = pvLoads.map { Resistor(it, null) }
    private val pvLogic = List(desc.pvInputs) { MpptLogic(desc.pvMaxVoltage, desc.pvMaxCurrent) }
    /** What it gives the loads or the grid. */
    private val outSource = ChargerSource("outSource", loadLoad)
    /** What it charges the battery with, and what it draws from it. */
    private val batterySource = ChargerSource("batterySource", batteryLoad)
    private val batteryDraw = Resistor(batteryLoad, null)
    /** What it draws from the grid to charge the battery. */
    private val gridDraw = Resistor(loadLoad, null)
    /** Between the grid and the loads: opens in an outage, so it never powers a dead line. */
    private val contact = ResistorSwitch("contact", gridLoad, loadLoad)

    var mode = Mode.BACKUP
    /** Of its rated power, what it may send into the grid. */
    var exportLimit = 1.0
    /** The wireless channel on which it asks for a generator when the battery runs low. */
    var generatorChannel = "Generator"
    /** Whether the grid is there; false while islanded. */
    var gridOk = false
        private set
    /** Whether it runs the loads on its own, the grid being down. */
    val islanded get() = desc.hybrid && !contact.state
    var generatorWanted = false
        private set
    /** The fraction of its output the grid voltage lets it give (volt-watt). */
    var voltWatt = 1.0
        private set
    private var gridOkTime = 0.0
    private var batteryLow = false
    private var batteryFull = false
    private var fullTimer = 0.0
    /**
     * What it may draw from the grid to charge the battery: from nothing when it joins the grid, up to its rating over
     * [GRID_RAMP_TIME], and cut back whenever the grid's voltage sags under [GRID_SAG]. So a generator smaller than
     * the inverter on its grid side gives what it can, instead of being pulled down until it trips and the inverter
     * drops it as a dead grid, over and over.
     */
    var gridChargeLimit = 0.0
        private set

    /**
     * What it may charge its battery with: no more than the batteries on its battery side are rated for (their BMS
     * tells it), as they wear with the square of the current past it; its own rating without any. Looked up once a
     * second.
     */
    var batteryChargeLimit = desc.ratedPower
        private set
    private var batteryLookup = 0.0

    var energyTotal = 0.0
        private set
    var energyToday = 0.0
        private set
    private var day = -1L
    private var shown = ""
    private var exporterGiven = false
    private var offGridGiven = false

    init {
        electricalLoadList.add(loadLoad)
        electricalLoadList.addAll(pvLoads)
        electricalComponentList.addAll(pvResistors)
        electricalComponentList.add(outSource)
        electricalComponentList.add(Resistor(loadLoad, null).pullDown())
        electricalComponentList.add(gridDraw)
        if (desc.hybrid) {
            electricalLoadList.add(gridLoad)
            electricalLoadList.add(batteryLoad)
            electricalComponentList.add(batterySource)
            electricalComponentList.add(batteryDraw)
            electricalComponentList.add(contact)
            electricalComponentList.add(Resistor(gridLoad, null).pullDown())
            electricalComponentList.add(Resistor(batteryLoad, null).pullDown())
        }
        electricalProcessList.add(IProcess { dt -> step(dt) })
        slowProcessList.add(NodePeriodicPublishProcess(node, 1.0, 0.5))
        if (desc.hybrid) slowProcessList.add(IProcess { dt ->
            batteryLookup += dt
            if (batteryLookup >= 1.0) {
                batteryLookup = 0.0
                val rated = mods.eln.transparentnode.battery.BatteryCellSource.ratedCurrentOnCircuitOf(batteryLoad)
                batteryChargeLimit = if (rated > 0) min(desc.ratedPower, rated * desc.nominalVoltage) else desc.ratedPower
            }
        })
    }

    val pvPower get() = pvLoads.indices.sumOf { pvLoads[it].voltage * pvLoads[it].voltage / pvResistors[it].resistance }
    val outputPower get() = max(0.0, outSource.voltage * outSource.current)
    val chargePower get() = if (desc.hybrid) max(0.0, batterySource.voltage * batterySource.current) else 0.0
    val dischargePower get() = if (desc.hybrid) batteryDraw.power else 0.0
    val gridDrawPower get() = gridDraw.power
    /** What flows from the grid to the loads: negative when it sells. */
    val importPower get() = if (desc.hybrid && contact.state) contact.current * loadLoad.voltage else 0.0
    /** The voltage of the battery, without its own current; 0 when there is none. */
    val batteryVoltage get() =
        if (desc.hybrid && batterySource.restResistance < 1000 && batterySource.restVoltage > desc.nominalVoltage * 0.5)
            batterySource.restVoltage else 0.0

    private fun inRange(v: Double) = v in (desc.nominalVoltage * 0.85)..(desc.nominalVoltage * 1.1)

    private fun step(dt: Double) {
        val v = desc.nominalVoltage
        val rated = desc.ratedPower
        countEnergy(dt)

        // The grid: seen without its own output, which would otherwise hold a dead line up (anti-islanding).
        val gridSeen = if (!desc.hybrid || contact.state) outSource.restResistance < 1000 && inRange(outSource.restVoltage)
            else inRange(gridLoad.voltage)
        if (desc.hybrid) {
            if (contact.state && !gridSeen) contact.state = false
            if (!contact.state) {
                gridOkTime = if (gridSeen) gridOkTime + dt else 0.0
                // Back on when the grid has been steady a while.
                if (gridOkTime > RECONNECT_TIME) contact.state = true
            }
        }
        gridOk = gridSeen && (!desc.hybrid || contact.state)
        if (!gridOk) gridChargeLimit = 0.0
        else {
            val sag = loadLoad.voltage / v
            // Sagging, it comes down at once to what it is getting, and on from there: a generator past its rating
            // gives what it can, and its voltage is what tells.
            if (sag < GRID_SAG) gridChargeLimit = max(0.0, min(gridChargeLimit, gridDrawPower) - rated * dt / GRID_BACKOFF_TIME)
            else if (sag > GRID_SAG_CLEAR) gridChargeLimit = min(rated, gridChargeLimit + rated * dt / GRID_RAMP_TIME)
        }
        voltWatt = if (gridOk) ((VOLT_WATT_END - outSource.restVoltage / v) / (VOLT_WATT_END - VOLT_WATT_START)).coerceIn(0.0, 1.0)
            else 1.0

        // The battery, from its voltage: low, in between or full.
        val vb = batteryVoltage / v
        val battery = vb > 0
        if (vb < BATTERY_EMPTY) batteryLow = true else if (vb > BATTERY_RESUME) batteryLow = false
        fullTimer = if (battery && batterySource.power > 50 && chargePower < 0.5 * batterySource.power) fullTimer + dt else 0.0
        if (fullTimer > 5 || vb > BATTERY_FULL) batteryFull = true else if (vb < BATTERY_RECHARGE) batteryFull = false
        // A generator, wanted when the battery runs low with no grid, until it is full again.
        if (desc.hybrid) {
            if (battery && vb < GENERATOR_START && !gridOk) generatorWanted = true
            if (!battery || batteryFull) generatorWanted = false
        }

        val pv = pvPower * desc.efficiency
        val delivered = outputPower
        val charged = chargePower
        val chargeMax = if (battery && !batteryFull) batteryChargeLimit else 0.0
        val batteryMax = if (battery && !batteryLow) rated else 0.0
        var out: Double
        var charge = 0.0
        var fromGrid = 0.0
        if (!desc.hybrid) {
            // A central inverter: everything into the grid, if there is one.
            out = if (gridOk) min(pv, rated * exportLimit * voltWatt) else 0.0
        } else if (islanded) {
            // It is the grid now: the loads take what they need, from the sun first, then the battery.
            out = min(rated * 1.1, pv + batteryMax)
            charge = min(chargeMax, max(0.0, pv - delivered))
        } else {
            // The loads' demand: what they take from it and from the grid.
            val load = max(0.0, delivered + importPower + gridDrawPower)
            val exportCap = rated * exportLimit * voltWatt
            val keepFull = mode == Mode.BACKUP || generatorWanted
            when {
                keepFull -> {
                    charge = min(chargeMax, pv + gridChargeLimit)
                    val fromSun = min(pv, charge)
                    fromGrid = charge - fromSun
                    out = min(pv - fromSun, load + exportCap)
                }
                mode == Mode.SELF_USE -> {
                    val sunToLoad = min(pv, load)
                    charge = min(chargeMax, pv - sunToLoad)
                    val spare = pv - sunToLoad - charge
                    out = sunToLoad + min(spare, exportCap) + min(batteryMax, load - sunToLoad)
                }
                else -> {
                    val fromBattery = if (vb > EXPORT_RESERVE) batteryMax else 0.0
                    out = min(pv + fromBattery, load + exportCap)
                }
            }
        }
        out = max(0.0, min(out, rated * 1.1))
        outSource.setMaximumVoltage(if (islanded) v else v * PUSH)
        outSource.setMaximumCurrent(rated * 1.2 / v)
        outSource.power = out
        if (desc.hybrid) {
            batterySource.setMaximumVoltage(if (charge > 0) v * MpptLogic.AUTO_CHARGE_RATIO else 0.0)
            batterySource.setMaximumCurrent(batteryChargeLimit / v)
            batterySource.power = charge
            // What the sun does not cover comes from the battery, or for charging from the grid.
            val needed = (delivered + charged) / desc.efficiency - pvPower - gridDrawPower
            val fromBattery = if (battery && !batteryLow) max(0.0, needed) else 0.0
            batteryDraw.resistance = if (fromBattery > 1) batteryVoltage * batteryVoltage / fromBattery else MnaConst.highImpedance
            // Drawn as a resistance set for the nominal voltage: as the grid's voltage sags, it takes less, instead of
            // more to keep its power, which would pull a generator at its limit down into an outage.
            gridDraw.resistance = if (fromGrid > 1 && loadLoad.voltage > v * 0.5) v * v / fromGrid
                else MnaConst.highImpedance
        } else {
            gridDraw.resistance = MnaConst.highImpedance
        }
        // The panels: take only what can go somewhere.
        val used = if (desc.hybrid) delivered + charged - dischargePower * desc.efficiency - gridDrawPower * desc.efficiency
            else delivered
        val limited = pv - used > max(20.0, 0.1 * pv)
        for (i in pvLoads.indices) {
            if (pvLogic[i].step(dt, pvLoads[i].voltage, limited || (!desc.hybrid && !gridOk))) pvResistors[i].resistance = pvLogic[i].inputResistance
        }

        val now = state()
        if (now == "islanded" && delivered > 100 && !offGridGiven) {
            offGridGiven = true
            mods.eln.misc.Achievements.award(node?.placedBy, mods.eln.misc.Achievements.OFF_GRID)
        }
        if (energyTotal > EXPORTER_ENERGY && !exporterGiven) {
            exporterGiven = true
            mods.eln.misc.Achievements.award(node?.placedBy, mods.eln.misc.Achievements.EXPORTER)
        }
        if (now != shown) {
            shown = now
            needPublish()
        }
    }

    /** Counts what the panels produced. */
    private fun countEnergy(dt: Double) {
        val e = pvPower * desc.efficiency * dt
        energyTotal += e
        val c = node?.coordinate
        val today = if (c != null && c.worldExist) c.world().dayTime / 24000L else day
        if (today != day) {
            day = today
            energyToday = 0.0
        }
        energyToday += e
    }

    fun state(): String = when {
        desc.hybrid && islanded && pvPower < 1 && (batteryVoltage <= 0 || batteryLow) -> "off"
        desc.hybrid && islanded -> "islanded"
        !gridOk -> "no_grid"
        voltWatt < 0.99 -> "curtailed"
        else -> "grid"
    }

    private fun stateName(): String = when (state()) {
        "off" -> tr("Outage: no sun and no battery")
        "islanded" -> tr("Outage: running the loads on its own")
        "no_grid" -> tr("No grid: waiting for it")
        "curtailed" -> tr("Backing off: the grid voltage is high")
        else -> tr("On the grid")
    }

    private fun modeName(m: Mode) = when (m) {
        Mode.BACKUP -> tr("Backup")
        Mode.SELF_USE -> tr("Self-use")
        Mode.EXPORT -> tr("Export")
    }

    // ---------------------------------------------------------------- Wireless generator signal

    override fun getCoordinate(): Coordinate = node!!.coordinate
    override fun getRange() = GENERATOR_RANGE
    override fun getChannel() = generatorChannel
    override fun getValue() = if (generatorWanted) 1.0 else 0.0

    override fun connectJob() {
        super.connectJob()
        if (desc.hybrid) WirelessSignalTxElement.channelRegister(this)
    }

    override fun disconnectJob() {
        super.disconnectJob()
        if (desc.hybrid) WirelessSignalTxElement.channelRemove(this)
    }

    private fun changeChannel(name: String) {
        if (desc.hybrid) WirelessSignalTxElement.channelRemove(this)
        generatorChannel = name.take(32)
        if (desc.hybrid) WirelessSignalTxElement.channelRegister(this)
        needPublish()
    }

    // ---------------------------------------------------------------- Connections

    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? {
        if (desc.wall) {
            // The bottom block takes the battery at its front; the top block's cables come in as keys on the face
            // between the two blocks, which no cable reaches (see ghostPort).
            return when {
                side == front && lrdu == LRDU.Down -> batteryLoad
                side == Direction.YP && lrdu == LRDU.Left -> pvLoads[0]
                side == Direction.YP && lrdu == LRDU.Right -> loadLoad
                side == Direction.YP && lrdu == LRDU.Up -> gridLoad
                else -> null
            }
        }
        if (lrdu != LRDU.Down) return null
        return if (desc.hybrid) when (side) {
            front -> loadLoad
            front.inverse -> gridLoad
            front.left() -> pvLoads[0]
            front.right() -> batteryLoad
            else -> null
        } else when (side) {
            front -> loadLoad
            front.left() -> pvLoads[0]
            front.right() -> pvLoads[1]
            else -> null
        }
    }

    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? = null

    override fun ghostPortOffsets(): List<IntArray> = if (desc.wall) listOf(intArrayOf(0, 1, 0)) else emptyList()

    override fun ghostPort(dx: Int, dy: Int, dz: Int, side: Direction, lrdu: LRDU): Pair<Direction, LRDU>? {
        if (!desc.wall || dx != 0 || dy != 1 || dz != 0) return null
        return when (side) {
            front.left() -> Direction.YP to LRDU.Left
            front.right() -> Direction.YP to LRDU.Right
            Direction.YP -> Direction.YP to LRDU.Up
            else -> null
        }
    }

    override fun getConnectionMask(side: Direction, lrdu: LRDU): Int =
        if (getElectricalLoad(side, lrdu) != null) NodeBase.maskElectricalPower else 0

    override fun initialize() {
        desc.cable.applyTo(loadLoad)
        desc.cable.applyTo(gridLoad)
        desc.cable.applyTo(batteryLoad)
        for (l in pvLoads) Eln.instance.mediumVoltageSupplyCableDescriptor.applyTo(l)
        contact.setResistance(desc.cable.electricalRs)
        for (i in pvLoads.indices) pvResistors[i].resistance = pvLogic[i].inputResistance
        batteryDraw.resistance = MnaConst.highImpedance
        gridDraw.resistance = MnaConst.highImpedance
        connect()
    }

    override fun multiMeterString(side: Direction) = Utils.plotVolt("U:", loadLoad.voltage) + Utils.plotPower("P:", outputPower)

    override fun thermoMeterString(side: Direction) = ""

    override fun hasGui() = true


    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        info[tr("State")] = stateName()
        if (desc.hybrid) info[tr("Mode")] = modeName(mode)
        info[tr("Solar")] = Utils.plotPower("", pvPower)
        info[tr("Output")] = Utils.plotVolt("", loadLoad.voltage) + Utils.plotPower(" ", outputPower)
        if (desc.hybrid) {
            info[tr("Battery")] = if (batteryVoltage > 0) Utils.plotVolt("", batteryVoltage) +
                Utils.plotPower(" ", chargePower - dischargePower) else tr("None")
            if (generatorWanted) info[tr("Generator")] = tr("Asked for on channel %1$", generatorChannel)
            if (gridDrawPower > 1) info[tr("Charging from the grid")] = Utils.plotPower("", gridDrawPower)
            if (batteryChargeLimit < desc.ratedPower) info[tr("Charge limit")] = Utils.plotPower("", batteryChargeLimit) + " " + tr("(battery)")
        }
        if (exportLimit < 1) info[tr("Export limit")] = Utils.plotPercent("", exportLimit).trim()
        info[tr("Produced today")] = Utils.plotEnergy("", energyToday)
        info[tr("Produced in all")] = Utils.plotEnergy("", energyTotal)
        mods.eln.misc.PortLabels.addTo(info, ports())
        return info
    }

    private fun portConnected(side: Direction, lrdu: LRDU = LRDU.Down) = node?.lrduCubeMask?.get(side, lrdu) == true

    private fun ports(): List<mods.eln.misc.PortLabels.Port> = when {
        desc.wall -> listOf(
            mods.eln.misc.PortLabels.Port(tr("Bottom front"), mods.eln.misc.PortLabels.Kind.BATTERY, tr("Battery"), portConnected(front)),
            mods.eln.misc.PortLabels.Port(tr("Top"), mods.eln.misc.PortLabels.Kind.GRID, tr("Grid"), portConnected(Direction.YP, LRDU.Up)),
            mods.eln.misc.PortLabels.Port(tr("Upper left"), mods.eln.misc.PortLabels.Kind.SOLAR, tr("Panels"), portConnected(Direction.YP, LRDU.Left)),
            mods.eln.misc.PortLabels.Port(tr("Upper right"), mods.eln.misc.PortLabels.Kind.LOADS, tr("Loads"), portConnected(Direction.YP, LRDU.Right))
        )
        desc.hybrid -> listOf(
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.front(), mods.eln.misc.PortLabels.Kind.LOADS, tr("Loads"), portConnected(front)),
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.back(), mods.eln.misc.PortLabels.Kind.GRID, tr("Grid"), portConnected(front.inverse)),
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.left(), mods.eln.misc.PortLabels.Kind.SOLAR, tr("Panels"), portConnected(front.left())),
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.right(), mods.eln.misc.PortLabels.Kind.BATTERY, tr("Battery"), portConnected(front.right()))
        )
        else -> listOf(
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.front(), mods.eln.misc.PortLabels.Kind.GRID, tr("Grid"), portConnected(front)),
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.left(), mods.eln.misc.PortLabels.Kind.SOLAR, tr("Panels"), portConnected(front.left())),
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.right(), mods.eln.misc.PortLabels.Kind.SOLAR, tr("Panels"), portConnected(front.right()))
        )
    }

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            node!!.lrduCubeMask.getTranslate(Direction.YN).serialize(stream)
            stream.writeUTF(state())
            stream.writeUTF(stateName())
            stream.writeByte(mode.ordinal)
            stream.writeFloat(exportLimit.toFloat())
            stream.writeUTF(generatorChannel)
            stream.writeFloat(pvPower.toFloat())
            stream.writeFloat(outputPower.toFloat())
            stream.writeFloat((chargePower - dischargePower).toFloat())
            stream.writeFloat(energyToday.toFloat())
            stream.writeBoolean(generatorWanted)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream): Byte {
        val id = super.networkUnserialize(stream).toInt()
        try {
            when (id) {
                NEXT_MODE -> mode = Mode.entries[(mode.ordinal + 1) % Mode.entries.size]
                NEXT_EXPORT -> exportLimit = EXPORT_STEPS[(EXPORT_STEPS.indexOfFirst { it <= exportLimit + 1e-6 } + 1) % EXPORT_STEPS.size]
                SET_CHANNEL -> changeChannel(stream.readUTF())
                else -> return unserializeNulldId
            }
            needPublish()
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return unserializeNulldId
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        mode = Mode.entries.getOrElse(nbt.getInt("mode")) { Mode.BACKUP }
        exportLimit = if (nbt.contains("exportLimit")) nbt.getDouble("exportLimit") else 1.0
        if (nbt.contains("channel")) generatorChannel = nbt.getString("channel")
        energyTotal = nbt.getDouble("energyTotal")
        energyToday = nbt.getDouble("energyToday")
        day = nbt.getLong("day")
        for (i in pvLogic.indices) {
            val t = nbt.getCompound("mppt$i")
            pvLogic[i].readFromNBT(t)
        }
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        nbt.putInt("mode", mode.ordinal)
        nbt.putDouble("exportLimit", exportLimit)
        nbt.putString("channel", generatorChannel)
        nbt.putDouble("energyTotal", energyTotal)
        nbt.putDouble("energyToday", energyToday)
        nbt.putLong("day", day)
        for (i in pvLogic.indices) {
            val t = CompoundTag()
            pvLogic[i].writeToNBT(t)
            nbt.put("mppt$i", t)
        }
    }

    // ---------------------------------------------------------------- Computers and SCADA

    val exporting get() = exportLimit > 0

    override fun computerValues(): Map<String, Any?> = linkedMapOf(
        "state" to state(),
        "mode" to mode.name.lowercase(),
        "solarPower" to pvPower,
        "outputPower" to outputPower,
        "outputVoltage" to loadLoad.voltage,
        "batteryVoltage" to batteryVoltage,
        "batteryPower" to chargePower - dischargePower,
        "gridPresent" to gridOk,
        "islanded" to islanded,
        "exportLimit" to exportLimit,
        "exporting" to exporting,
        "curtailment" to 1 - voltWatt,
        "generatorWanted" to generatorWanted,
        "channel" to generatorChannel,
        "energyToday" to energyToday,
        "energyTotal" to energyTotal
    )

    override fun computerActions() = listOf(
        "setExporting(on): lets it feed the grid, or not",
        "setExportLimit(fraction): the most it feeds the grid, from 0 to 1 of its rating"
    ) + if (desc.hybrid) listOf(
        "setMode(mode): backup, self_use or export",
        "setChannel(name): the wireless channel on which it asks for a generator"
    ) else emptyList()

    override fun computerCall(action: String, args: List<Any?>): Any? {
        when (action) {
            "setExporting" -> exportLimit = if (ComputerControllable.flag(args, 0, "on")) 1.0 else 0.0
            "setExportLimit" -> exportLimit = ((args.getOrNull(0) as? Number)?.toDouble()
                ?: throw IllegalArgumentException("fraction must be a number")).coerceIn(0.0, 1.0)
            "setMode" -> {
                if (!desc.hybrid) throw IllegalArgumentException("no action $action")
                val name = (args.getOrNull(0) as? String)?.uppercase() ?: throw IllegalArgumentException("mode must be a word")
                mode = Mode.entries.firstOrNull { it.name == name } ?: throw IllegalArgumentException("no mode ${args[0]}")
            }
            "setChannel" -> {
                if (!desc.hybrid) throw IllegalArgumentException("no action $action")
                changeChannel((args.getOrNull(0) as? String) ?: throw IllegalArgumentException("channel must be text"))
            }
            else -> throw IllegalArgumentException("no action $action")
        }
        needPublish()
        return true
    }

    companion object {
        const val NEXT_MODE = 1
        const val NEXT_EXPORT = 2
        const val SET_CHANNEL = 3
        val EXPORT_STEPS = doubleArrayOf(1.0, 0.75, 0.5, 0.25, 0.0)
        /** How far above the grid it pushes, to feed it. */
        const val PUSH = 1.04
        /** Seconds the grid must be steady before it joins it again. */
        const val RECONNECT_TIME = 5.0
        /** Under this fraction of its voltage the grid is sagging: it charges less from it, at once. */
        const val GRID_SAG = 0.94
        /** Over this, it may charge more. */
        const val GRID_SAG_CLEAR = 0.96
        /** Seconds to cut its charging from the grid from its rating to nothing, while the grid sags. */
        const val GRID_BACKOFF_TIME = 1.0
        /** Seconds to bring its charging from the grid up to its rating. */
        const val GRID_RAMP_TIME = 10.0
        /** Volt-watt: from this grid voltage (of nominal) it gives less, down to nothing at the end. */
        const val VOLT_WATT_START = 1.02
        const val VOLT_WATT_END = 1.08
        /** Battery voltages, as fractions of nominal, from its voltage at rest: flat at 0.84, full at 1.1. */
        const val BATTERY_EMPTY = 0.88
        const val BATTERY_RESUME = 0.93
        const val BATTERY_FULL = 1.07
        const val BATTERY_RECHARGE = 1.0
        const val GENERATOR_START = 0.91
        /** In export mode, the battery feeds the grid down to about half. */
        const val EXPORT_RESERVE = 1.0
        const val GENERATOR_RANGE = 64
        /** 100 kWh, for the achievement. */
        const val EXPORTER_ENERGY = 3.6e8
    }
}

class PowerInverterRender(entity: TransparentNodeEntity, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElementRender(entity, descriptor) {
    val desc = descriptor as PowerInverterDescriptor
    private val connections = LRDUMask()
    private var cableRender: CableRenderType? = null
    var state = "no_grid"
    var stateName = ""
    var mode = PowerInverterElement.Mode.BACKUP
    var exportLimit = 1f
    var channel = ""
    var pv = 0f
    var output = 0f
    var battery = 0f
    var today = 0f
    var generator = false

    init {
        // The whine of its switching, louder with what it gives.
        addLoopedSound(object : mods.eln.sound.LoopedSound("eln:Transformer", coordinate(),
            net.minecraft.client.resources.sounds.SoundInstance.Attenuation.LINEAR) {
            private val load get() = (output / desc.ratedPower.toFloat()).coerceIn(0f, 1.2f)
            override fun getVolume() = mods.eln.sound.Hum.volume(output > 10f, load, idle = 0.03f, full = 0.3f)
            override fun getPitch() = 1.7f + 0.2f * load
        })
    }

    override fun draw() {
        cableRender = drawCable(Direction.YN, desc.cable.render, connections, cableRender)
        front!!.glRotateXnRef()
        desc.draw(state == "grid" || state == "curtailed", state == "islanded")
        drawDisplay()
    }

    /** The front's screen: the grid, the sun, its output, the battery (hybrids) and the energy made today. */
    private fun drawDisplay() {
        val screen = desc.display ?: return
        val (status, colour) = when (state) {
            "grid" -> tr("On grid") to ModelScreen.GREEN
            "curtailed" -> tr("Backing off") to ModelScreen.AMBER
            "islanded" -> tr("Outage") to ModelScreen.AMBER
            "off" -> tr("Off") to ModelScreen.RED
            else -> tr("No grid") to ModelScreen.RED
        }
        val rows = mutableListOf(
            ModelScreen.Row(status, colour),
            ModelScreen.Row(tr("PV %1$", ModelScreen.power(pv.toDouble())), ModelScreen.AMBER),
            ModelScreen.Row(tr("Out %1$", ModelScreen.power(output.toDouble())), ModelScreen.GREEN)
        )
        // Into the battery when positive.
        if (desc.hybrid) rows.add(ModelScreen.Row(tr("Battery %1$",
            (if (battery >= 0) "+" else "-") + ModelScreen.power(Math.abs(battery).toDouble())), ModelScreen.BLUE))
        rows.add(ModelScreen.Row(tr("Today %1$", Utils.plotValue(today / 3600.0, "Wh").trim()), ModelScreen.DIM))
        screen.draw(rows, 5)
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            connections.deserialize(stream)
            state = stream.readUTF()
            stateName = stream.readUTF()
            mode = PowerInverterElement.Mode.entries[stream.readByte().toInt()]
            exportLimit = stream.readFloat()
            channel = stream.readUTF()
            pv = stream.readFloat()
            output = stream.readFloat()
            battery = stream.readFloat()
            today = stream.readFloat()
            generator = stream.readBoolean()
            cableRender = null
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun newGuiDraw(side: Direction, player: Player): Screen = PowerInverterGui(this)
}

class PowerInverterGui(private val render: PowerInverterRender) : GuiScreenEln() {
    private var modeButton: GuiButtonEln? = null
    private lateinit var exportButton: GuiButtonEln
    private var channelField: GuiTextFieldEln? = null
    private val hybrid get() = render.desc.hybrid

    override fun newHelper() = GuiHelper(this, 200, if (hybrid) 130 else 88)

    override fun initGui() {
        super.initGui()
        exportButton = newGuiButton(8, 62, 184, "")
        if (hybrid) {
            modeButton = newGuiButton(8, 84, 184, "")
            channelField = newGuiTextField(110, 110, 82).also {
                it.setText(render.channel)
                it.setObserver(this)
                it.setComment(tr("A wireless signal on this channel asks\nfor a generator when the battery runs low.").split("\n").toTypedArray())
            }
        }
    }

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        exportButton.displayString = tr("Export limit: %1$", Utils.plotPercent("", render.exportLimit.toDouble()).trim())
        modeButton?.displayString = tr("Mode: %1$", when (render.mode) {
            PowerInverterElement.Mode.BACKUP -> tr("Backup")
            PowerInverterElement.Mode.SELF_USE -> tr("Self-use")
            PowerInverterElement.Mode.EXPORT -> tr("Export")
        })
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        val colour = when (render.state) {
            "grid" -> "§2"
            "islanded", "curtailed" -> "§6"
            else -> "§c"
        }
        helper.drawString(8, 8, 0x404040, colour + render.stateName)
        helper.drawString(8, 20, 0x404040, tr("Solar: %1$  Output: %2$", Utils.plotPower("", render.pv.toDouble()).trim(),
            Utils.plotPower("", render.output.toDouble()).trim()))
        if (hybrid) helper.drawString(8, 32, 0x404040, tr("Battery: %1$", Utils.plotPower("", render.battery.toDouble()).trim()) +
            if (render.generator) "  §6" + tr("Generator wanted") else "")
        helper.drawString(8, 44, 0x404040, tr("Produced today: %1$", Utils.plotEnergy("", render.today.toDouble()).trim()))
        if (hybrid) helper.drawString(8, 112, 0x404040, tr("Generator channel"))
    }

    override fun guiObjectEvent(`object`: IGuiObject) {
        super.guiObjectEvent(`object`)
        if (`object` === exportButton) render.clientSendId(PowerInverterElement.NEXT_EXPORT.toByte())
        if (`object` === modeButton) render.clientSendId(PowerInverterElement.NEXT_MODE.toByte())
    }

    override fun textFieldNewValue(textField: GuiTextFieldEln, value: String) {
        if (textField === channelField && value.isNotBlank()) render.clientSendString(PowerInverterElement.SET_CHANNEL.toByte(), value.trim())
    }
}
