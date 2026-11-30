package mods.eln.sixnode.panelmeter

import mods.eln.Eln
import mods.eln.cable.CableRenderDescriptor
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.Obj3D
import mods.eln.misc.PortLabels
import mods.eln.misc.SlewLimiter
import mods.eln.misc.Utils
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
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sixnode.protection.PartsDescriptor
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import kotlin.math.abs

/**
 * An analogue panel meter for walls and control panels: a voltmeter (a cable at its front, measured from ground) or
 * an ammeter (in line, front to back). Its needle swings over its scale; use it with an empty hand to change its
 * range.
 */
class PanelMeterDescriptor(name: String, obj: Obj3D, val ammeter: Boolean) :
    PartsDescriptor(name, PanelMeterElement::class.java, PanelMeterRender::class.java, obj, listOf("case", "needle")),
    mods.eln.misc.PortLayout {
    // On a wall, faced so the dial's scale is at the top and its pivot at the bottom (SixNodeDescriptor.wallFront;
    // checked on the smoke test's wall, exp_wall_parts_1 and _2).
    override val wallFront get() = mods.eln.misc.LRDU.Down

    override fun portSpots() = if (ammeter) listOf(mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.FRONT, mods.eln.misc.PortLabels.Kind.SUPPLY), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.BACK, mods.eln.misc.PortLabels.Kind.LOADS)) else listOf(mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.FRONT, mods.eln.misc.PortLabels.Kind.SUPPLY))
    /** Full scale of each range, in V or A. */
    val ranges = if (ammeter) doubleArrayOf(5.0, 20.0, 50.0, 200.0, 1000.0) else doubleArrayOf(50.0, 200.0, 800.0, 3200.0, 12800.0)
    val defaultRange = if (ammeter) 2 else 1

    /** [needle] from 0 (bottom of the scale) to 1 (full scale). */
    fun draw(needle: Float) {
        parts["case"]?.draw()
        parts["needle"]?.draw(NEEDLE_ANGLE - 2 * NEEDLE_ANGLE * needle.coerceIn(-0.03f, 1.05f), 1f, 0f, 0f)
    }

    override fun drawItem() = draw(0.3f)

    fun unit(value: Double) = if (ammeter) Utils.plotAmpere("", value).trim() else Utils.plotVolt("", value).trim()

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        if (ammeter) list.addAll(tr("Measures the current through it:\nfront in, back out.").split("\n"))
        else list.addAll(tr("Measures the voltage of the cable\nat its front, from ground.").split("\n"))
        list.add(tr("Use it with an empty hand to change its range."))
    }

    companion object {
        /** The needle swings from +[NEEDLE_ANGLE] (empty, at the left) to -[NEEDLE_ANGLE] (full scale). */
        const val NEEDLE_ANGLE = 48f
    }
}

class PanelMeterElement(sixNode: SixNode, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElement(sixNode, side, descriptor), mods.eln.item.IConfigurable {
    private val desc = descriptor as PanelMeterDescriptor

    override fun readConfigTool(compound: CompoundTag, invoker: Player?) {
        if (!compound.contains("meterRange")) return
        range = compound.getInt("meterRange").coerceIn(0, desc.ranges.size - 1)
        needPublish()
    }

    override fun writeConfigTool(compound: CompoundTag, invoker: Player?) {
        compound.putInt("meterRange", range)
    }

    val aLoad = NbtElectricalLoad("aLoad")
    val bLoad = NbtElectricalLoad("bLoad")
    /** The ammeter's shunt; the voltmeter has none. */
    private val shunt = Resistor(aLoad, bLoad)
    var range = desc.defaultRange
        private set
    private var shown = Float.NaN
    private var timer = 0.0

    init {
        electricalLoadList.add(aLoad)
        electricalComponentList.add(Resistor(aLoad, null).setResistance(VOLTMETER_RESISTANCE))
        if (desc.ammeter) {
            electricalLoadList.add(bLoad)
            electricalComponentList.add(shunt)
        }
        slowProcessList.add(IProcess { dt ->
            timer += dt
            if (timer < PUBLISH_PERIOD) return@IProcess
            timer = 0.0
            val f = fraction()
            if (shown.isNaN() || abs(f - shown) > 0.004f) {
                shown = f
                needPublish()
            }
        })
    }

    val reading get() = if (desc.ammeter) shunt.current else aLoad.voltage
    val fullScale get() = desc.ranges[range]

    /** Where the needle points: the size of the reading over full scale. */
    fun fraction() = (abs(reading) / fullScale).toFloat()

    override fun getElectricalLoad(lrdu: LRDU, mask: Int): ElectricalLoad? = when {
        lrdu == front -> aLoad
        desc.ammeter && lrdu == front.inverse() -> bLoad
        else -> null
    }

    override fun getThermalLoad(lrdu: LRDU, mask: Int): ThermalLoad? = null

    override fun getConnectionMask(lrdu: LRDU): Int =
        if (getElectricalLoad(lrdu, 0) != null) NodeBase.maskElectricalPower else 0

    override fun initialize() {
        Eln.applySmallRs(aLoad)
        Eln.applySmallRs(bLoad)
        shunt.resistance = SHUNT_RESISTANCE
    }

    override fun onBlockActivated(entityPlayer: Player, side: Direction, vx: Float, vy: Float, vz: Float): Boolean {
        if (!entityPlayer.mainHandItem.isEmpty) return false
        range = (range + 1) % desc.ranges.size
        Utils.addChatMessage(entityPlayer, tr("Range: %1$", desc.unit(fullScale)))
        shown = Float.NaN
        needPublish()
        return true
    }

    override fun multiMeterString(): String =
        if (desc.ammeter) Utils.plotAmpere("I:", reading) else Utils.plotVolt("U:", reading)

    override fun thermoMeterString() = ""

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        info[tr("Reading")] = desc.unit(reading)
        info[tr("Range")] = desc.unit(fullScale)
        val connected = { l: LRDU -> sixNode?.lrduElementMask?.get(side, l) == true }
        PortLabels.addTo(info, if (desc.ammeter) listOf(
            PortLabels.Port(PortLabels.front(), PortLabels.Kind.SUPPLY, tr("In"), connected(front)),
            PortLabels.Port(PortLabels.back(), PortLabels.Kind.LOADS, tr("Out"), connected(front.inverse()))
        ) else listOf(PortLabels.Port(PortLabels.front(), PortLabels.Kind.SUPPLY, tr("Measured"), connected(front))))
        return info
    }

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            stream.writeFloat(fraction())
            stream.writeByte(range)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        if (nbt.contains("range")) range = nbt.getInt("range").coerceIn(0, desc.ranges.size - 1)
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        nbt.putInt("range", range)
    }

    companion object {
        const val VOLTMETER_RESISTANCE = 1e8
        const val SHUNT_RESISTANCE = 1e-3
        const val PUBLISH_PERIOD = 0.2
    }
}

class PanelMeterRender(entity: SixNodeEntity, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElementRender(entity, side, descriptor) {
    private val desc = descriptor as PanelMeterDescriptor
    /** The needle eases towards the reading, as a damped movement does. */
    private val needle = SlewLimiter(NEEDLE_SPEED)

    override fun draw() {
        super.draw()
        front!!.glRotateOnX()
        desc.draw(needle.position)
    }

    override fun refresh(deltaT: Float) {
        super.refresh(deltaT)
        needle.step(deltaT)
    }

    override fun publishUnserialize(stream: DataInputStream) {
        super.publishUnserialize(stream)
        try {
            needle.target = stream.readFloat()
            stream.readByte()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun getCableRender(lrdu: LRDU): CableRenderDescriptor? =
        if (lrdu == front || (desc.ammeter && lrdu == front!!.inverse())) Eln.instance.meduimVoltageCableDescriptor.render else null

    companion object {
        const val NEEDLE_SPEED = 1.5f
    }
}
