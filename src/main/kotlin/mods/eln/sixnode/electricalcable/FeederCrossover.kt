package mods.eln.sixnode.electricalcable

import mods.eln.Eln
import mods.eln.cable.CableRender
import mods.eln.cable.CableRenderDescriptor
import mods.eln.compat.IInventory
import mods.eln.compat.client.GL11
import mods.eln.gui.GuiContainerEln
import mods.eln.gui.GuiHelperContainer
import mods.eln.gui.ISlotSkin
import mods.eln.gui.SlotWithSkinAndComment
import mods.eln.i18n.I18N.tr
import mods.eln.misc.BasicContainer
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.LRDUMask
import mods.eln.misc.Obj3D
import mods.eln.misc.Utils
import mods.eln.misc.UtilsClient
import mods.eln.misc.VoltageLevelColor
import mods.eln.node.NodeBase
import mods.eln.node.six.SixNode
import mods.eln.node.six.SixNodeDescriptor
import mods.eln.node.six.SixNodeElement
import mods.eln.node.six.SixNodeElementInventory
import mods.eln.node.six.SixNodeElementRender
import mods.eln.node.six.SixNodeEntity
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.ThermalLoad
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sim.nbt.NbtThermalLoad
import mods.eln.sim.process.destruct.ThermalLoadWatchDog
import mods.eln.sim.process.destruct.VoltageStateWatchDog
import mods.eln.sim.process.destruct.WorldExplosion
import mods.eln.sim.process.heater.ElectricalLoadHeatThermalLoad
import net.minecraft.client.gui.screens.Screen
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/**
 * A feeder crossover: two feeders (supply cables or busways, of any voltage, the same or not) on one block without
 * touching, as the Hub does for plain cables. Each line is the feeder in its slot, with its resistance, its heating and
 * its voltage rating. Its routing sends them straight across (line 0 left to right, line 1 down to up) or turns each
 * through 90 degrees, one way or the other. Its sides are feeders' sides, so they join other feeders and what
 * distributes power, never a machine, and take any colour.
 */
class FeederCrossoverDescriptor(name: String) :
    SixNodeDescriptor(name, FeederCrossoverElement::class.java, FeederCrossoverRender::class.java) {

    /** Its housing and the crossover symbol on it (script/blender_models/feedercrossover.py). */
    private val model = Eln.obj.getObj("feedercrossover")
    val housing: Obj3D.Obj3DPart? = model?.getPart("housing")
    val plate: Obj3D.Obj3DPart? = model?.getPart("plate")

    /** The busway's parts, for a housing without its model: the busway's junction box. */
    val busway: BuswayDescriptor.Fittings? = Eln.obj.getObj("busway800")?.let { BuswayDescriptor.Fittings.of(it) }

    init {
        voltageLevelColor = VoltageLevelColor.Neutral
    }

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(tr("Two supply cables or busways crossing\non one block without touching.").split("\n"))
        list.addAll(tr("Put a feeder in each slot. In its screen,\nsend them straight across or turn them.").split("\n"))
    }

    override fun getFrontFromPlace(side: Direction, player: Player): LRDU = LRDU.Up

    companion object {
        const val LINES = 2

        /**
         * The routings, by the sides of line 0 and of line 1: straight across; turning left to down and right to up;
         * turning left to up and right to down.
         */
        val ROUTINGS = listOf(
            listOf(listOf(LRDU.Left, LRDU.Right), listOf(LRDU.Down, LRDU.Up)),
            listOf(listOf(LRDU.Left, LRDU.Down), listOf(LRDU.Right, LRDU.Up)),
            listOf(listOf(LRDU.Left, LRDU.Up), listOf(LRDU.Right, LRDU.Down))
        )
        const val SET_ROUTING: Byte = 1

        /** The line [lrdu] is on, with [routing]. */
        fun lineOf(lrdu: LRDU, routing: Int) = if (lrdu in ROUTINGS[routing][0]) 0 else 1

        /** The sides of [line], with [routing]. */
        fun sidesOf(line: Int, routing: Int) = ROUTINGS[routing][line]

        fun routingName(routing: Int) = if (routing == 0) tr("Straight across") else tr("Turning")

        /** The feeder [stack] is (a supply cable or a busway), or null. */
        fun feederOf(stack: ItemStack?): ElectricalCableDescriptor? {
            if (stack == null || stack.isEmpty || !Eln.sixNodeItem.owns(stack.item)) return null
            val d = Eln.sixNodeItem.getDescriptor(stack) as? ElectricalCableDescriptor ?: return null
            return if (d.heavyFeeder && !d.signalWire) d else null
        }
    }
}

class FeederCrossoverElement(sixNode: SixNode?, side: Direction?, descriptor: SixNodeDescriptor?) :
    SixNodeElement(sixNode!!, side!!, descriptor!!) {

    override val inventory = SixNodeElementInventory(FeederCrossoverDescriptor.LINES, 1, this)

    /** How its lines run: an index in [FeederCrossoverDescriptor.ROUTINGS]. */
    var routing = 0
        private set

    val loads = Array(FeederCrossoverDescriptor.LINES) { NbtElectricalLoad("line$it") }
    private val thermals = Array(FeederCrossoverDescriptor.LINES) { NbtThermalLoad("thermal$it") }
    private val heaters = Array(FeederCrossoverDescriptor.LINES) { ElectricalLoadHeatThermalLoad(loads[it], thermals[it]) }

    init {
        for (i in 0 until FeederCrossoverDescriptor.LINES) {
            loads[i].setCanBeSimplifiedByLine(true)
            electricalLoadList.add(loads[i])
            thermals[i].setAsSlow()
            thermalLoadList.add(thermals[i])
            thermalSlowProcessList.add(heaters[i])
        }
    }

    /** The feeder in [line]'s slot, or null. */
    fun feeder(line: Int): ElectricalCableDescriptor? = FeederCrossoverDescriptor.feederOf(inventory.getStackInSlot(line))

    /** Each line takes the resistance, heating and ratings of its feeder; an empty one joins nothing. */
    private fun setup() {
        slowProcessList.clear()
        val explosion = WorldExplosion(this).cableExplosion()
        for (i in 0 until FeederCrossoverDescriptor.LINES) {
            // An empty line still needs sane values, though nothing joins it.
            val d = feeder(i) ?: Eln.instance.highVoltageSupplyCableDescriptor
            d.applyTo(loads[i])
            d.applyTo(thermals[i])
            heaters[i].limitTemperatureRate(d.thermalSelfHeatingRateLimit)
            if (feeder(i) == null) continue
            slowProcessList.add(ambientAwareThermalWatchdog(ThermalLoadWatchDog(thermals[i]))
                .setTemperatureLimits(d.thermalWarmLimit, d.thermalCoolLimit).setDestroys(explosion))
            slowProcessList.add(VoltageStateWatchDog(loads[i]).setNominalVoltage(d.electricalNominalVoltage).setDestroys(explosion))
        }
    }

    override fun initialize() {
        setup()
    }

    override fun inventoryChanged() {
        super.inventoryChanged()
        rewire()
    }

    private fun rewire() {
        sixNode?.disconnect()
        setup()
        sixNode?.connect()
        needPublish()
    }

    /** Routes the lines by [r], an index in [FeederCrossoverDescriptor.ROUTINGS]. */
    fun changeRouting(r: Int) {
        val next = r.mod(FeederCrossoverDescriptor.ROUTINGS.size)
        if (next == routing) return
        routing = next
        rewire()
    }

    private fun lineOf(lrdu: LRDU) = FeederCrossoverDescriptor.lineOf(lrdu, routing)

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            if (stream.readByte() == FeederCrossoverDescriptor.SET_ROUTING) changeRouting(stream.readByte().toInt())
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun readFromNBT(nbt: net.minecraft.nbt.CompoundTag) {
        super.readFromNBT(nbt)
        routing = nbt.getInt("routing").coerceIn(0, FeederCrossoverDescriptor.ROUTINGS.size - 1)
    }

    override fun writeToNBT(nbt: net.minecraft.nbt.CompoundTag) {
        super.writeToNBT(nbt)
        nbt.putInt("routing", routing)
    }

    override fun getElectricalLoad(lrdu: LRDU, mask: Int): ElectricalLoad? {
        val line = lineOf(lrdu)
        return if (feeder(line) != null) loads[line] else null
    }

    override fun getThermalLoad(lrdu: LRDU, mask: Int): ThermalLoad? {
        val line = lineOf(lrdu)
        return if (feeder(line) != null) thermals[line] else null
    }

    /** A feeder's side: the feeder bit, so no machine joins it; no colour care, so a feeder of any colour does. */
    override fun getConnectionMask(lrdu: LRDU): Int {
        val d = feeder(lineOf(lrdu)) ?: return 0
        return d.nodeMask or NodeBase.maskHeavyFeeder
    }

    override fun multiMeterString(): String = (0 until FeederCrossoverDescriptor.LINES).filter { feeder(it) != null }
        .joinToString(" ") { Utils.plotUIP(loads[it].voltage, loads[it].current) }

    override fun thermoMeterString(): String = (0 until FeederCrossoverDescriptor.LINES).filter { feeder(it) != null }
        .joinToString(" ") { plotAmbientCelsius("T", thermals[it].temperature) }

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        for (i in 0 until FeederCrossoverDescriptor.LINES) {
            val d = feeder(i)
            val sides = FeederCrossoverDescriptor.sidesOf(i, routing).joinToString(" - ") {
                PowerConduitElement.directionName(side.applyLRDU(it))
            }
            info[sides] = if (d == null) tr("Empty") else d.name + ": " +
                Utils.plotVolt("", loads[i].voltage).trim() + " " + Utils.plotAmpere("", loads[i].current).trim()
        }
        return info
    }

    override fun hasGui() = true

    override fun newContainer(side: Direction, player: Player): AbstractContainerMenu =
        FeederCrossoverContainer(player, inventory)

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            for (i in 0 until FeederCrossoverDescriptor.LINES) Utils.serialiseItemStack(stream, inventory.getStackInSlot(i))
            stream.writeByte(routing)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
}

class FeederCrossoverRender(entity: SixNodeEntity, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElementRender(entity, side, descriptor) {
    private val desc = descriptor as FeederCrossoverDescriptor
    override val inventory = SixNodeElementInventory(FeederCrossoverDescriptor.LINES, 1, this)
    val lines = arrayOfNulls<ElectricalCableDescriptor>(FeederCrossoverDescriptor.LINES)
    var routing = 0

    private fun lineAt(lrdu: LRDU) = lines[FeederCrossoverDescriptor.lineOf(lrdu, routing)]

    override fun publishUnserialize(stream: DataInputStream) {
        super.publishUnserialize(stream)
        try {
            for (i in 0 until FeederCrossoverDescriptor.LINES)
                lines[i] = FeederCrossoverDescriptor.feederOf(Utils.unserialiseItemStack(stream))
            routing = stream.readByte().toInt().coerceIn(0, FeederCrossoverDescriptor.ROUTINGS.size - 1)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    /** The cable its neighbours see on [lrdu], so they draw their ends to meet it. */
    override fun getCableRender(lrdu: LRDU): CableRenderDescriptor? = lineAt(lrdu)?.render

    /** Supply cables are drawn as cables, by the base class; busways from their duct, in [draw]. */
    override fun drawCables() {
        for (idx in 0..3) {
            val lrdu = LRDU.fromInt(idx)
            val line = lineAt(lrdu)
            cableListReady[idx] = false
            if (line != null && line !is BuswayDescriptor && connectedSide.mask and (1 shl idx) != 0) {
                GL11.glNewList(cableList[idx], GL11.GL_COMPILE)
                CableRender.drawCable(line.render, LRDUMask(1 shl idx), connectionType!!)
                GL11.glEndList()
                cableListReady[idx] = true
            }
        }
    }

    override fun draw() {
        super.draw()
        val arms = CableArms.lengths(this)
        GL11.glColor3f(1f, 1f, 1f)
        for (lrdu in LRDU.values()) {
            val f = (lineAt(lrdu) as? BuswayDescriptor)?.fittings ?: continue
            val i = lrdu.toInt()
            val length = arms[i]
            if (length <= 0f) continue
            GL11.glPushMatrix()
            GL11.glRotatef(CableArms.ANGLE[i], 1f, 0f, 0f)
            GL11.glPushMatrix()
            GL11.glScalef(1f, 1f, length)
            f.duct.draw()
            GL11.glPopMatrix()
            GL11.glTranslatef(0f, 0f, length)
            f.joint?.draw()
            GL11.glPopMatrix()
        }
        // The housing where they cross, its bridge carrying the down-up line over the left-right one, with the
        // crossover symbol on it (script/blender_models/feedercrossover.py); smaller when only supply cables cross.
        val big = lines.any { it is BuswayDescriptor }
        GL11.glPushMatrix()
        val housing = desc.housing
        if (housing != null) {
            if (!big) GL11.glScalef(0.6f, 0.6f, 0.6f)
            housing.draw()
            desc.plate?.draw()
        } else {
            // Without its model: the busway's junction box, darker and taller than a busway's own.
            val box = desc.busway?.box
            if (big) GL11.glScalef(1.35f, 1.05f, 1.05f) else GL11.glScalef(0.75f, 0.55f, 0.55f)
            GL11.glColor3f(0.42f, 0.44f, 0.48f)
            box?.draw()
            GL11.glColor3f(1f, 1f, 1f)
        }
        GL11.glPopMatrix()
    }

    override fun newGuiDraw(side: Direction, player: Player): Screen = FeederCrossoverGui(player, inventory, this)

    /** The world direction of [lrdu], for its screen. */
    fun directionOf(lrdu: LRDU): Direction = side.applyLRDU(lrdu)
}

/** A slot that takes one supply cable or busway. */
class FeederSlot(inventory: IInventory, slot: Int, x: Int, y: Int, comment: Array<String>) :
    SlotWithSkinAndComment(inventory, slot, x, y, ISlotSkin.SlotSkin.medium, comment) {
    override fun mayPlace(itemStack: ItemStack) = FeederCrossoverDescriptor.feederOf(itemStack) != null
    override fun getMaxStackSize() = 1
}

class FeederCrossoverContainer(player: Player, inventory: IInventory) : BasicContainer(player, inventory, arrayOf<Slot>(
    FeederSlot(inventory, 0, 150, 8, arrayOf(tr("First line"), tr("A supply cable or a busway"))),
    FeederSlot(inventory, 1, 150, 30, arrayOf(tr("Second line"), tr("A supply cable or a busway")))
))

class FeederCrossoverGui(player: Player, inventory: IInventory, private val render: FeederCrossoverRender) :
    GuiContainerEln(FeederCrossoverContainer(player, inventory)) {
    private var routingButton: mods.eln.gui.GuiButtonEln? = null

    override fun initGui() {
        super.initGui()
        routingButton = newGuiButton(8, 54, 160, "")
    }

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        routingButton?.displayString = tr("Routing: %1$", FeederCrossoverDescriptor.routingName(render.routing))
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        for (i in 0 until FeederCrossoverDescriptor.LINES) {
            val sides = FeederCrossoverDescriptor.sidesOf(i, render.routing)
            helper.drawString(8, 12 + 22 * i, 0x404040, tr("Line %1$ - %2$:",
                PowerConduitElement.directionName(render.directionOf(sides[0])),
                PowerConduitElement.directionName(render.directionOf(sides[1]))))
        }
    }

    override fun guiObjectEvent(guiObject: mods.eln.gui.IGuiObject) {
        super.guiObjectEvent(guiObject)
        if (guiObject === routingButton) {
            // Straight, then the two turns, round and round.
            val next = (render.routing + 1) % FeederCrossoverDescriptor.ROUTINGS.size
            render.routing = next
            render.clientSetByte(FeederCrossoverDescriptor.SET_ROUTING, next.toByte())
        }
    }

    override fun newHelper(): GuiHelperContainer = GuiHelperContainer(this, 176, 166, 8, 84)
}
