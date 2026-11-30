package mods.eln.transparentnode.combiner

import mods.eln.Eln
import mods.eln.cable.CableRenderType
import mods.eln.compat.*
import mods.eln.compat.client.GL11
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.LRDUMask
import mods.eln.misc.Obj3D
import mods.eln.misc.PortLabels
import mods.eln.misc.PortLayout
import mods.eln.misc.Utils
import mods.eln.misc.UtilsClient
import mods.eln.node.ComputerControllable
import mods.eln.node.ElnAlarms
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
import mods.eln.sim.mna.misc.MnaConst
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sound.SoundCommand
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import kotlin.math.abs

/**
 * A string combiner box for solar farms: three strings of panels come in (left, back and right), each through its
 * own DC breaker, and leave together at the front, to a charge controller or an inverter. A breaker trips on an
 * overcurrent, or on current flowing back into its string (a shorted or shaded string), so one bad string does not
 * take the others with it. Use it with an empty hand to reset tripped breakers, or to open and close them all.
 *
 * With [wide], it is the recombiner box: two blocks wide (a ghost block to its right), four combiner boxes in (the left
 * and back of its block, the back and right of the ghost block), out at the front of its block on a busway.
 */
class StringCombinerDescriptor(
    name: String, private val obj: Obj3D, val stringRating: Double,
    /** How many inputs it has, each through its own breaker. */
    val inputs: Int = STRINGS,
    val wide: Boolean = false
) : TransparentNodeDescriptor(name, StringCombinerElement::class.java, StringCombinerRender::class.java), PortLayout {
    private val main = obj.getPart("main")
    private val lamps = List(inputs) { obj.getPart("lamp$it") }
    /** Each breaker's handle (script/blender_models/stringcombiner.py, recombiner.py), turned about z at its pivot. */
    private val handles = List(inputs) { obj.getPart("handle$it") }
    /** Its inputs' cable, and its output's: they set the resistance of its contacts. */
    val inCable: mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
        get() = if (wide) Eln.instance.highVoltageSupplyCableDescriptor else Eln.instance.meduimVoltageCableDescriptor
    val outCable: mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
        get() = if (wide) busway else Eln.instance.mediumVoltageSupplyCableDescriptor
    private val busway by lazy {
        Eln.sixNodeItem.getDescriptor(Eln.findItemStack("800V Busway", 1)) as mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
    }

    override fun portSpots() = listOf(
        PortLabels.Spot(PortLabels.Rel.FRONT, PortLabels.Kind.LOADS),
        PortLabels.Spot(PortLabels.Rel.LEFT, PortLabels.Kind.SOLAR),
        PortLabels.Spot(PortLabels.Rel.BACK, PortLabels.Kind.SOLAR),
        PortLabels.Spot(PortLabels.Rel.RIGHT, PortLabels.Kind.SOLAR)
    )

    /** [closed] per string; a lit lamp is a closed breaker. */
    fun draw(closed: BooleanArray) {
        main?.draw()
        for (i in 0 until inputs) {
            // The handle stands out of the front (-x): a negative turn about z tips it up.
            handles[i]?.draw(if (closed[i]) -HANDLE_ANGLE else HANDLE_ANGLE, 0f, 0f, 1f)
            if (closed[i]) UtilsClient.drawLight(lamps[i]) else lamps[i]?.let {
                GL11.glColor4f(0.3f, 0.3f, 0.3f, 1f); it.draw(); GL11.glColor4f(1f, 1f, 1f, 1f)
            }
        }
    }

    override fun handleRenderType(item: ItemStack, type: IItemRenderer.ItemRenderType) = true

    override fun shouldUseRenderHelper(type: IItemRenderer.ItemRenderType, item: ItemStack,
                                       helper: IItemRenderer.ItemRendererHelper) = type != IItemRenderer.ItemRenderType.INVENTORY

    override fun renderItem(type: IItemRenderer.ItemRenderType, item: ItemStack, vararg data: Any) {
        if (type == IItemRenderer.ItemRenderType.INVENTORY) super.renderItem(type, item, *data) else draw(BooleanArray(inputs) { true })
    }

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        if (wide) {
            list.addAll(tr("Four string combiner boxes in, one busway\nout, each through its own breaker.").split("\n"))
            list.addAll(tr("Left and back of its left block, back and\nright of its right block: in. Front of its\nleft block: out.").split("\n"))
            list.add(Utils.plotAmpere(tr("Each input: "), stringRating))
        } else {
            list.addAll(tr("Three strings of solar panels in, one cable\nout, each string through its own breaker.").split("\n"))
            list.add(tr("Left, back and right: strings. Front: out."))
            list.add(Utils.plotAmpere(tr("Each string: "), stringRating))
        }
    }

    companion object {
        const val STRINGS = 3
        const val HANDLE_ANGLE = 35f
    }
}

class StringCombinerElement(node: TransparentNode, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElement(node, descriptor), ComputerControllable {
    private val desc = descriptor as StringCombinerDescriptor

    val outLoad = NbtElectricalLoad("outLoad")
    val inLoads = List(desc.inputs) { NbtElectricalLoad("inLoad$it") }
    private val breakers = inLoads.map { Resistor(it, outLoad) }
    val closed = BooleanArray(desc.inputs) { true }
    val tripped = BooleanArray(desc.inputs)
    private val overTime = DoubleArray(desc.inputs)
    /** What its alarms and Jade call an input. */
    private fun inputName(i: Int) = if (desc.wide) tr("Input %1$", i + 1) else tr("String %1$", i + 1)

    init {
        electricalLoadList.add(outLoad)
        electricalLoadList.addAll(inLoads)
        electricalComponentList.addAll(breakers)
        electricalComponentList.add(Resistor(outLoad, null).pullDown())
        for (l in inLoads) electricalComponentList.add(Resistor(l, null).pullDown())
        electricalProcessList.add(IProcess { dt -> step(dt) })
        slowProcessList.add(NodePeriodicPublishProcess(node, 2.0, 1.0))
    }

    /** The current from string [i] towards the output: negative when it flows back into the string. */
    fun current(i: Int) = if (closed[i]) breakers[i].current else 0.0

    private fun step(dt: Double) {
        for (i in breakers.indices) {
            if (!closed[i]) continue
            val c = current(i)
            val bad = c > desc.stringRating * OVERLOAD || c < -REVERSE_CURRENT
            overTime[i] = if (bad) overTime[i] + dt else 0.0
            if (overTime[i] > TRIP_TIME) {
                closed[i] = false
                tripped[i] = true
                overTime[i] = 0.0
                apply(i)
                play(SoundCommand("eln:combiner_trip").smallRange())
                val what = if (desc.wide) "Input" else "String"
                ElnAlarms.raise(this, "tripped", if (c < 0) "%s %d tripped on reverse current".format(what, i + 1)
                    else "%s %d tripped at %.0f A".format(what, i + 1, c))
                needPublish()
            }
        }
    }

    private fun apply(i: Int) {
        if (closed[i]) desc.outCable.applyTo(breakers[i]) else breakers[i].resistance = MnaConst.highImpedance
    }

    override fun onBlockActivated(player: Player, side: Direction, vx: Float, vy: Float, vz: Float): Boolean {
        if (player.worldObj.isClientSide || !player.mainHandItem.isEmpty) return false
        if (tripped.any { it }) {
            for (i in tripped.indices) if (tripped[i]) {
                tripped[i] = false
                closed[i] = true
                apply(i)
            }
            Utils.addChatMessage(player, tr("Tripped strings reset."))
        } else {
            val on = !closed.all { it }
            setAll(on)
            Utils.addChatMessage(player, if (on) tr("All strings on.") else tr("All strings off."))
        }
        play(SoundCommand("eln:combiner_switch").smallRange())
        needPublish()
        return true
    }

    private fun setAll(on: Boolean) {
        for (i in closed.indices) {
            closed[i] = on
            if (on) tripped[i] = false
            apply(i)
        }
    }

    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? {
        if (desc.wide) {
            // Its ghost block is on its right, so no cable reaches that face: the ghost block's two ports join there.
            return when {
                lrdu == LRDU.Down && side == front -> outLoad
                lrdu == LRDU.Down && side == front.left() -> inLoads[0]
                lrdu == LRDU.Down && side == front.inverse -> inLoads[1]
                lrdu == LRDU.Down && side == front.right() -> inLoads[2]
                lrdu == LRDU.Left && side == front.right() -> inLoads[3]
                else -> null
            }
        }
        if (lrdu != LRDU.Down) return null
        return when (side) {
            front -> outLoad
            front.left() -> inLoads[0]
            front.inverse -> inLoads[1]
            front.right() -> inLoads[2]
            else -> null
        }
    }

    /** The ghost block to its right, in the world. */
    private fun ghostOffset() = intArrayOf(0, 0, 1).also { front.rotateFromXN(it) }

    override fun ghostPortOffsets(): List<IntArray> = if (desc.wide) listOf(ghostOffset()) else emptyList()

    override fun ghostPort(dx: Int, dy: Int, dz: Int, side: Direction, lrdu: LRDU): Pair<Direction, LRDU>? {
        if (!desc.wide || lrdu != LRDU.Down || !ghostOffset().contentEquals(intArrayOf(dx, dy, dz))) return null
        return when (side) {
            front.inverse -> front.right() to LRDU.Down
            front.right() -> front.right() to LRDU.Left
            else -> null
        }
    }

    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? = null

    override fun getConnectionMask(side: Direction, lrdu: LRDU): Int =
        if (getElectricalLoad(side, lrdu) != null) NodeBase.maskElectricalPower else 0

    override fun initialize() {
        desc.outCable.applyTo(outLoad)
        for (l in inLoads) desc.inCable.applyTo(l)
        for (i in breakers.indices) apply(i)
        connect()
    }

    override fun multiMeterString(side: Direction) = Utils.plotVolt("U:", outLoad.voltage) + Utils.plotAmpere("I:", outLoad.current)

    override fun thermoMeterString(side: Direction) = ""

    private fun portConnected(side: Direction, lrdu: LRDU = LRDU.Down) = node?.lrduCubeMask?.get(side, lrdu) == true

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        info[tr("Output")] = Utils.plotVolt("", outLoad.voltage) + Utils.plotAmpere(" ", inLoads.indices.sumOf { current(it) })
        for (i in inLoads.indices) {
            info[inputName(i)] = when {
                tripped[i] -> "§c" + tr("Tripped")
                !closed[i] -> tr("Off")
                else -> Utils.plotAmpere("", current(i)).trim()
            }
        }
        PortLabels.addTo(info, if (desc.wide) listOf(
            PortLabels.Port(PortLabels.front(), PortLabels.Kind.LOADS, tr("Out"), portConnected(front)),
            PortLabels.Port(PortLabels.left(), PortLabels.Kind.SOLAR, inputName(0), portConnected(front.left())),
            PortLabels.Port(PortLabels.back(), PortLabels.Kind.SOLAR, inputName(1), portConnected(front.inverse)),
            PortLabels.Port(PortLabels.back(), PortLabels.Kind.SOLAR, inputName(2), portConnected(front.right())),
            PortLabels.Port(PortLabels.right(), PortLabels.Kind.SOLAR, inputName(3), portConnected(front.right(), LRDU.Left))
        ) else listOf(
            PortLabels.Port(PortLabels.front(), PortLabels.Kind.LOADS, tr("Out"), portConnected(front)),
            PortLabels.Port(PortLabels.left(), PortLabels.Kind.SOLAR, inputName(0), portConnected(front.left())),
            PortLabels.Port(PortLabels.back(), PortLabels.Kind.SOLAR, inputName(1), portConnected(front.inverse)),
            PortLabels.Port(PortLabels.right(), PortLabels.Kind.SOLAR, inputName(2), portConnected(front.right()))
        ))
        return info
    }

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            node!!.lrduCubeMask.getTranslate(Direction.YN).serialize(stream)
            for (c in closed) stream.writeBoolean(c)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        for (i in closed.indices) {
            closed[i] = !nbt.contains("closed$i") || nbt.getBoolean("closed$i")
            tripped[i] = nbt.getBoolean("tripped$i")
        }
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        for (i in closed.indices) {
            nbt.putBoolean("closed$i", closed[i])
            nbt.putBoolean("tripped$i", tripped[i])
        }
    }

    override fun computerValues(): Map<String, Any?> = linkedMapOf(
        "closed" to closed.all { it },
        "voltage" to outLoad.voltage,
        "strings" to inLoads.indices.map { i ->
            linkedMapOf("string" to i + 1, "closed" to closed[i], "tripped" to tripped[i], "current" to current(i))
        },
        "fault" to if (tripped.any { it }) "tripped" else ""
    )

    override fun computerActions() = listOf("setClosed(on): opens or closes every string (and resets tripped ones)")

    override fun computerCall(action: String, args: List<Any?>): Any? {
        if (action != "setClosed") throw IllegalArgumentException("no action $action")
        setAll(ComputerControllable.flag(args, 0, "on"))
        needPublish()
        return true
    }

    companion object {
        /** It trips above this times its rating, or this much current back into a string, for [TRIP_TIME]. */
        const val OVERLOAD = 1.35
        const val REVERSE_CURRENT = 2.0
        const val TRIP_TIME = 1.0
    }
}

class StringCombinerRender(entity: TransparentNodeEntity, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElementRender(entity, descriptor) {
    private val desc = descriptor as StringCombinerDescriptor
    private val connections = LRDUMask()
    private var cableRender: CableRenderType? = null
    private val closed = BooleanArray(desc.inputs) { true }

    override fun draw() {
        cableRender = drawCable(Direction.YN, Eln.instance.meduimVoltageCableDescriptor.render, connections, cableRender)
        front!!.glRotateXnRef()
        desc.draw(closed)
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            connections.deserialize(stream)
            for (i in closed.indices) closed[i] = stream.readBoolean()
            cableRender = null
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
}
