package mods.eln.sixnode.panelmeter

import mods.eln.Eln
import mods.eln.cable.CableRenderDescriptor
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.ModelScreen
import mods.eln.misc.Obj3D
import mods.eln.misc.PortLabels
import mods.eln.misc.Utils
import mods.eln.node.ComputerControllable
import mods.eln.node.NodeBase
import mods.eln.node.six.SixNode
import mods.eln.node.six.SixNodeDescriptor
import mods.eln.node.six.SixNodeElement
import mods.eln.node.six.SixNodeElementRender
import mods.eln.node.six.SixNodeEntity
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.IProcess
import mods.eln.sim.ThermalLoad
import mods.eln.sim.mna.component.Resistor
import mods.eln.sim.nbt.NbtElectricalGateOutput
import mods.eln.sim.nbt.NbtElectricalGateOutputProcess
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sixnode.protection.PartsDescriptor
import mods.eln.transparentnode.battery.BatteryCellSource
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import kotlin.math.abs

/**
 * A battery shunt monitor, as on boats, vans and off-grid houses: a shunt in a battery bank's + or - line, so all its
 * current goes through it, and a monitor that tells the bank's state of charge, its current and power, how long it
 * lasts or takes to charge, and the energy in and out today. It finds the batteries of its bank on its circuit, and
 * gives the state of charge on its left side as a signal, to start a generator or shed loads.
 */
class BatteryShuntDescriptor(name: String, obj: Obj3D) :
    PartsDescriptor(name, BatteryShuntElement::class.java, BatteryShuntRender::class.java, obj, listOf("case")),
    mods.eln.misc.PortLayout {
    // Made with its top at +y: on a wall, faced so that stays up (SixNodeDescriptor.wallFront).
    override val wallFront get() = mods.eln.misc.LRDU.Left

    override fun portSpots() = listOf(
        PortLabels.Spot(PortLabels.Rel.FRONT, PortLabels.Kind.BATTERY),
        PortLabels.Spot(PortLabels.Rel.BACK, PortLabels.Kind.LOADS),
        PortLabels.Spot(PortLabels.Rel.LEFT, PortLabels.Kind.SIGNAL_OUT)
    )

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(tr("Goes in a battery bank's + or - line:\nthe batteries at its front, everything else\nat its back. It shows the bank's charge,\ncurrent, time left and energy today.").split("\n"))
        list.add(tr("Left: state of charge signal."))
        list.add(tr("Use it with an empty hand for a reading."))
    }
}

class BatteryShuntElement(sixNode: SixNode, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElement(sixNode, side, descriptor), ComputerControllable {
    val batteryLoad = NbtElectricalLoad("batteryLoad")
    val loadLoad = NbtElectricalLoad("loadLoad")
    private val shunt = Resistor(batteryLoad, loadLoad)
    private val socOut = NbtElectricalGateOutput("socOut")
    private val socProcess = NbtElectricalGateOutputProcess("socProcess", socOut)

    /** What it read of its bank at its last look. */
    var batteries = 0
        private set
    var energy = 0.0
        private set
    var energyMax = 0.0
        private set
    /** Power out of the bank (discharging) when positive, into it (charging) when negative. */
    var bankPower = 0.0
        private set
    var energyInToday = 0.0
        private set
    var energyOutToday = 0.0
        private set
    private var day = -1L
    private var timer = 0.0
    private var cells: List<BatteryCellSource> = emptyList()

    init {
        electricalLoadList.add(batteryLoad)
        electricalLoadList.add(loadLoad)
        electricalLoadList.add(socOut)
        electricalComponentList.add(shunt)
        electricalComponentList.add(Resistor(batteryLoad, null).pullDown())
        electricalComponentList.add(Resistor(loadLoad, null).pullDown())
        electricalComponentList.add(socProcess)
        slowProcessList.add(IProcess { dt -> look(dt) })
        // For its screen.
        slowProcessList.add(mods.eln.node.NodePeriodicPublishProcess(sixNode, 2.0, 0.5))
    }

    override fun networkSerialize(stream: java.io.DataOutputStream) {
        super.networkSerialize(stream)
        stream.writeByte(batteries.coerceAtMost(127))
        stream.writeFloat(stateOfCharge.toFloat())
        stream.writeFloat(bankPower.toFloat())
    }

    /** The current through the shunt, whichever line it is in. */
    val current get() = abs(shunt.current)
    /** The charge in the bank over what it holds, counted in coulombs (amp-hours), as a real monitor counts. */
    var stateOfCharge = 0.0
        private set
    val charging get() = bankPower < -1
    val discharging get() = bankPower > 1

    /** Seconds until empty while discharging, or full while charging; 0 when idle. */
    val timeLeft get() = when {
        discharging -> energy / bankPower
        charging -> (energyMax - energy) / -bankPower
        else -> 0.0
    }

    private fun look(dt: Double) {
        timer += dt
        if (timer >= LOOK_PERIOD) {
            timer = 0.0
            cells = BatteryCellSource.cellsOnCircuitOf(batteryLoad)
        }
        val processes = cells.mapNotNull { it.battery }
        batteries = processes.size
        energy = processes.sumOf { it.energy }
        energyMax = processes.sumOf { it.energyMax }
        val capacity = processes.sumOf { it.QNominal * it.life }
        stateOfCharge = if (capacity > 0) (processes.sumOf { it.QNominal * it.Q } / capacity).coerceIn(0.0, 1.0) else 0.0
        // The bank's own power: the shunt carries all of it, and the cells know which way it goes, whichever line
        // the shunt is in. Without a bank found, the shunt's own reading in the + line.
        bankPower = if (processes.isNotEmpty()) processes.sumOf { it.u * it.dischargeCurrent }
        else shunt.current * maxOf(abs(batteryLoad.voltage), abs(loadLoad.voltage))
        val c = coordinate
        val today = if (c != null && c.worldExist) c.world().dayTime / 24000L else day
        if (today != day) {
            day = today
            energyInToday = 0.0
            energyOutToday = 0.0
        }
        if (bankPower > 0) energyOutToday += bankPower * dt else energyInToday += -bankPower * dt
        socProcess.setOutputNormalized(stateOfCharge)
    }

    override fun getElectricalLoad(lrdu: LRDU, mask: Int): ElectricalLoad? = when (lrdu) {
        front -> batteryLoad
        front.inverse() -> loadLoad
        front.left() -> socOut
        else -> null
    }

    override fun getThermalLoad(lrdu: LRDU, mask: Int): ThermalLoad? = null

    override fun getConnectionMask(lrdu: LRDU): Int = when (lrdu) {
        front, front.inverse() -> NodeBase.maskElectricalPower
        front.left() -> NodeBase.maskElectricalOutputGate
        else -> 0
    }

    override fun initialize() {
        Eln.applySmallRs(batteryLoad)
        Eln.applySmallRs(loadLoad)
        shunt.resistance = SHUNT_RESISTANCE
    }

    /** Its reading, a few lines. */
    fun readingLines(): MutableMap<String, String> {
        val info = LinkedHashMap<String, String>()
        if (batteries == 0) {
            info[tr("Bank")] = tr("No battery found at its front")
            info[tr("Current")] = Utils.plotAmpere("", current)
            return info
        }
        info[tr("State of charge")] = tr("%1$ (%2$ of %3$)", Utils.plotPercent("", stateOfCharge).trim(),
            Utils.plotEnergy("", energy).trim(), Utils.plotEnergy("", energyMax).trim())
        info[when {
            charging -> tr("Charging")
            discharging -> tr("Discharging")
            else -> tr("Idle")
        }] = Utils.plotAmpere("", current).trim() + ", " + Utils.plotPower("", abs(bankPower)).trim()
        if (charging) info[tr("Full in")] = Utils.plotTime("", timeLeft).trim()
        if (discharging) info[tr("Empty in")] = Utils.plotTime("", timeLeft).trim()
        info[tr("Today")] = tr("%1$ in, %2$ out", Utils.plotEnergy("", energyInToday).trim(), Utils.plotEnergy("", energyOutToday).trim())
        info[tr("Batteries")] = batteries.toString()
        return info
    }

    override fun onBlockActivated(entityPlayer: Player, side: Direction, vx: Float, vy: Float, vz: Float): Boolean {
        if (!entityPlayer.mainHandItem.isEmpty) return false
        if (entityPlayer.level().isClientSide) return true
        for ((k, v) in readingLines()) Utils.addChatMessage(entityPlayer, "$k: $v")
        return true
    }

    override fun multiMeterString(): String = Utils.plotAmpere("I:", current) + Utils.plotPercent("SoC:", stateOfCharge)

    override fun thermoMeterString() = ""

    override fun getWaila(): Map<String, String> {
        val info = readingLines()
        val connected = { l: LRDU -> sixNode?.lrduElementMask?.get(side, l) == true }
        PortLabels.addTo(info, listOf(
            PortLabels.Port(PortLabels.front(), PortLabels.Kind.BATTERY, tr("Battery"), connected(front)),
            PortLabels.Port(PortLabels.back(), PortLabels.Kind.LOADS, tr("Loads and chargers"), connected(front.inverse())),
            PortLabels.Port(PortLabels.left(), PortLabels.Kind.SIGNAL_OUT, tr("State of charge"), connected(front.left()))
        ))
        return info
    }

    override fun computerValues(): Map<String, Any?> = linkedMapOf(
        "stateOfCharge" to stateOfCharge,
        "energy" to energy,
        "energyMax" to energyMax,
        "current" to current,
        "power" to bankPower,
        "charging" to charging,
        "timeLeft" to timeLeft,
        "energyInToday" to energyInToday,
        "energyOutToday" to energyOutToday,
        "batteries" to batteries
    )

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        energyInToday = nbt.getDouble("energyInToday")
        energyOutToday = nbt.getDouble("energyOutToday")
        day = nbt.getLong("day")
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        nbt.putDouble("energyInToday", energyInToday)
        nbt.putDouble("energyOutToday", energyOutToday)
        nbt.putLong("day", day)
    }

    companion object {
        const val SHUNT_RESISTANCE = 1e-3
        /** Seconds between looks for the batteries of its bank. */
        const val LOOK_PERIOD = 2.0
    }
}

class BatteryShuntRender(entity: SixNodeEntity, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElementRender(entity, side, descriptor) {
    private val desc = descriptor as BatteryShuntDescriptor
    var batteries = 0
    var stateOfCharge = 0f
    /** Out of the bank when positive. */
    var bankPower = 0f

    override fun draw() {
        super.draw()
        front!!.glRotateOnX()
        desc.drawItem()
        // The monitor's LCD: the bank's charge, and its power, + into it and - out of it.
        val rows = if (batteries == 0) listOf(ModelScreen.Row(tr("No bank"), ModelScreen.AMBER, centred = true))
        else listOf(
            ModelScreen.Row(tr("SOC %1$", ModelScreen.percent(stateOfCharge.toDouble())),
                if (stateOfCharge < 0.2f) ModelScreen.AMBER else ModelScreen.GREEN, centred = true),
            ModelScreen.Row((if (bankPower > 0) "-" else "+") + ModelScreen.power(kotlin.math.abs(bankPower).toDouble()),
                if (bankPower > 1) ModelScreen.AMBER else ModelScreen.GREEN, centred = true)
        )
        DISPLAY.draw(rows, 2)
    }

    override fun publishUnserialize(stream: java.io.DataInputStream) {
        super.publishUnserialize(stream)
        batteries = stream.readByte().toInt()
        stateOfCharge = stream.readFloat()
        bankPower = stream.readFloat()
    }

    companion object {
        /** The LCD (script/blender_models/batteryshunt.py), facing out of the surface. */
        private val DISPLAY by lazy { ModelScreen(0.136f, 0.11f, 0.23f, -0.24f, 0.18f, 1) }
    }

    override fun getCableRender(lrdu: LRDU): CableRenderDescriptor? = when (lrdu) {
        front, front!!.inverse() -> Eln.instance.meduimVoltageCableDescriptor.render
        front!!.left() -> Eln.instance.signalCableDescriptor.render
        else -> null
    }
}
