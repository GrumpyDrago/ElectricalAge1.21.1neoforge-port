package mods.eln.sixnode.electricalcable

import mods.eln.Eln
import mods.eln.cable.CableRenderDescriptor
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
import mods.eln.node.transparent.TransparentNode
import mods.eln.sim.ElectricalConnection
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sim.process.destruct.VoltageStateWatchDog
import mods.eln.sim.process.destruct.WorldExplosion
import mods.eln.sim.process.heater.ElectricalLoadHeatThermalLoad
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import kotlin.math.abs

/** A part with the four lines of a feeder conduit on one side: the conduit itself and the main board. */
interface FeederBundle {
    val feederLines: Array<NbtElectricalLoad>
}

/**
 * The feeder conduit's rules. It joins only other feeder conduits, main boards and sub-main boards, through a
 * connection bit of its own ([MASK]) that nothing else carries. Conduits and main boards join all four lines; a sub-main
 * board taps the one it picked, which it says in the colour bits of its mask (with [TAP]), as nothing else is compared
 * there for it.
 */
object FeederConduits {
    const val LINES = 4
    /** Feeder conduits, main boards and the feeder side of sub-main boards. */
    const val MASK = 1 shl 15
    /** A sub-main board, tapping one line. */
    const val TAP = 1 shl 23
    /** The colour of each line, for its band and its screens: red, yellow, blue and white. */
    val lineRgb = intArrayOf(0xD22823, 0xE6C81A, 0x3366E6, 0xF0F0F0)

    fun lineName(i: Int) = when (i) {
        0 -> tr("Line 1 (red)")
        1 -> tr("Line 2 (yellow)")
        2 -> tr("Line 3 (blue)")
        else -> tr("Line 4 (white)")
    }

    /** The mask of a sub-main board's feeder side, tapping [line]. */
    fun tapMask(line: Int) = MASK or TAP or ((line and 3) shl NodeBase.maskColorShift)

    /** The line a part with [mask] takes from a conduit: a tap's, or line 0 (the others are joined by [connectOtherLines]). */
    fun lineFor(mask: Int) = if (mask and TAP != 0) (mask shr NodeBase.maskColorShift) and 3 else 0

    /**
     * Joins lines 1 to 3 of [self], a conduit, to those of the conduit or main board at the other end of [connection]
     * (the connection itself joins line 0). Between two conduits only one of them does it.
     */
    fun connectOtherLines(self: FeederConduitElement, connection: NodeConnection, isA: Boolean) {
        val internal = connection.N1 === connection.N2
        fun at(node: NodeBase, dir: Direction, lrdu: LRDU): Any? = when (node) {
            is SixNode -> node.getElement(if (internal) dir else dir.applyLRDU(lrdu))
            is TransparentNode -> node.element
            else -> null
        }
        val a = at(connection.N1, connection.dir1, connection.lrdu1)
        val b = at(connection.N2, connection.dir2, connection.lrdu2)
        val other = (if (a === self) b else a) as? FeederBundle ?: return
        if (other is SixNodeElement && !isA) return
        for (i in 1 until LINES) {
            val c = ElectricalConnection(self.feederLines[i], other.feederLines[i])
            Eln.simulator.addElectricalComponent(c)
            connection.addConnection(c)
        }
    }
}

/**
 * A feeder conduit, from a main board to its sub-main boards: four lines in one steel trunking, each carrying a heavy
 * supply cable's worth (a breaker box at its full output), so the four make a busway. It joins nothing but conduits and
 * the boards at its ends. Drawn from its model as a busway is (script/blender_models/feederconduit.py).
 */
class FeederConduitDescriptor(name: String, render: CableRenderDescriptor, obj: Obj3D?) :
    BuswayDescriptor(name, render, "", obj) {
    init {
        ElementClass = FeederConduitElement::class.java
    }

    override fun getNodeMask(): Int = FeederConduits.MASK

    @Suppress("UNCHECKED_CAST")
    override fun addInformation(itemStack: ItemStack?, entityPlayer: Player?, rawList: MutableList<Any?>?, par4: Boolean) {
        val list = rawList as MutableList<String>
        list.addAll(tr("Four feeders in one trunking, from a main\nboard to its sub-main boards.").split("\n"))
        list.addAll(tr("It joins only feeder conduits, main boards\nand sub-main boards; each sub-main board\ntakes the line picked in its screen.").split("\n"))
        list.add(tr("Each line: %1$ V, %2$ A.", Utils.plotValue(electricalNominalVoltage), Utils.plotValue(electricalMaximalCurrent / 1.2)))
    }
}

class FeederConduitElement(sixNode: SixNode?, side: Direction?, descriptor: SixNodeDescriptor?) :
    ElectricalCableElement(sixNode, side, descriptor), FeederBundle {

    override val feederLines = Array(FeederConduits.LINES) { NbtElectricalLoad("fline$it") }

    init {
        electricalLoadList.remove(electricalLoad)
        thermalSlowProcessList.remove(heater)
        slowProcessList.remove(voltageWatchdog)
        colorCare = 0
        color = 0
        for (line in feederLines) {
            line.setCanBeSimplifiedByLine(true)
            electricalLoadList.add(line)
            thermalSlowProcessList.add(ElectricalLoadHeatThermalLoad(line, thermalLoad)
                .limitTemperatureRate(this.descriptor.thermalSelfHeatingRateLimit))
            slowProcessList.add(VoltageStateWatchDog(line).setNominalVoltage(this.descriptor.electricalNominalVoltage)
                .setDestroys(WorldExplosion(this).cableExplosion()))
        }
    }

    override fun initialize() {
        for (line in feederLines) descriptor.applyTo(line)
        descriptor.applyTo(thermalLoad)
        // The trunking gets rid of the heat of all its lines at their rating.
        thermalLoad.Rp /= FeederConduits.LINES
        thermalLoad.heatCapacity *= FeederConduits.LINES
    }

    override fun getConnectionMask(lrdu: LRDU): Int = FeederConduits.MASK

    override fun getElectricalLoad(lrdu: LRDU, mask: Int): ElectricalLoad? = feederLines[FeederConduits.lineFor(mask)]

    override fun newConnectionAt(connection: NodeConnection?, isA: Boolean) {
        FeederConduits.connectOtherLines(this, connection ?: return, isA)
    }

    /** No colour from the stack, and no painting: its lines are told apart by their place, not by paint. */
    override fun onPlacedFrom(stack: ItemStack) {}

    override fun onBlockActivated(entityPlayer: Player, side: Direction, vx: Float, vy: Float, vz: Float) = false

    override fun readFromNBT(nbt: net.minecraft.nbt.CompoundTag) {
        super.readFromNBT(nbt)
        colorCare = 0
        color = 0
    }

    private fun busyLines() = feederLines.indices.filter { abs(feederLines[it].current) > 0.01 || abs(feederLines[it].voltage) > 0.5 }

    override fun multiMeterString(): String {
        val lines = busyLines()
        if (lines.isEmpty()) return tr("No line in use")
        return lines.joinToString(" ") { "L${it + 1}: " + Utils.plotUIP(feederLines[it].voltage, feederLines[it].current).trim() }
    }

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        for (i in feederLines.indices) {
            info[FeederConduits.lineName(i)] = Utils.plotVolt("", feederLines[i].voltage) + Utils.plotAmpere(" ", feederLines[i].current)
        }
        info[tr("Temperature")] = plotAmbientCelsius("", thermalLoad.temperature)
        return info
    }
}
