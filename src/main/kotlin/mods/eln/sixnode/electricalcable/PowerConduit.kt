package mods.eln.sixnode.electricalcable

import mods.eln.cable.CableRender
import mods.eln.cable.CableRenderDescriptor
import mods.eln.compat.client.GL11
import mods.eln.gui.GuiButtonEln
import mods.eln.gui.GuiHelper
import mods.eln.gui.GuiScreenEln
import mods.eln.gui.IGuiObject
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.LRDUMask
import mods.eln.misc.Utils
import mods.eln.misc.UtilsClient
import mods.eln.node.NodeBase
import mods.eln.node.NodeConnection
import mods.eln.node.six.SixNode
import mods.eln.node.six.SixNodeDescriptor
import mods.eln.node.six.SixNodeEntity
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.IProcess
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sim.process.destruct.VoltageStateWatchDog
import mods.eln.sim.process.destruct.WorldExplosion
import mods.eln.sim.process.heater.ElectricalLoadHeatThermalLoad
import net.minecraft.client.gui.screens.Screen
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import kotlin.math.abs

/**
 * A power conduit, as in EnderIO: one pipe carrying the eight lines of a breaker box. It joins other conduits, power
 * bundles and breaker boxes line for line. Where it meets a machine or a plain cable, that side joins one line, which
 * the player picks in its screen and can change at any time; a coloured band on the conduit shows which.
 */
class PowerConduitDescriptor(name: String, render: CableRenderDescriptor, obj: mods.eln.misc.Obj3D? = null) :
    ElectricalCableDescriptor(name, render, "", false) {
    init {
        ElementClass = PowerConduitElement::class.java
        RenderClass = PowerConduitRender::class.java
    }

    /** The coloured band drawn where a side joins a machine, when there are no [fittings]. */
    val plugRender = CableRenderDescriptor("eln", "sprites/conduitplug.png", render.widthPixel + 1f, render.heightPixel + 1f)

    /** The pipe and its fittings, from the conduit's model; without it, the conduit is drawn as a plain cable. */
    val fittings: Fittings? = obj?.let { Fittings.of(it) }

    /**
     * The parts of a conduit (script/blender_models/powerconduit.py), for an arm along +z from the middle of the block:
     * [pipe] from 0 to 1, stretched to the arm's length; [band], the voltage's colour, near the middle; [hub] where an
     * arm enters the [box], at the middle where the run bends, branches or ends; [sleeve], a coupling at the middle of a
     * straight run; [collar], white, tinted in a line's colour where a side joins a machine or a cable.
     */
    class Fittings(
        val pipe: mods.eln.misc.Obj3D.Obj3DPart, val band: mods.eln.misc.Obj3D.Obj3DPart?,
        val sleeve: mods.eln.misc.Obj3D.Obj3DPart?, val box: mods.eln.misc.Obj3D.Obj3DPart?,
        val hub: mods.eln.misc.Obj3D.Obj3DPart?, val collar: mods.eln.misc.Obj3D.Obj3DPart?
    ) {
        companion object {
            fun of(obj: mods.eln.misc.Obj3D): Fittings? {
                val pipe = obj.getPart("pipe") ?: return null
                return Fittings(pipe, obj.getPart("band"), obj.getPart("sleeve"), obj.getPart("box"), obj.getPart("hub"),
                    obj.getPart("collar"))
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun addInformation(itemStack: ItemStack?, entityPlayer: Player?, rawList: MutableList<Any?>?, par4: Boolean) {
        val list = rawList as MutableList<String>
        list.addAll(tr("Eight circuits in one pipe. It joins other\nconduits, bundles and breaker boxes line for line.").split("\n"))
        list.addAll(tr("Where it meets a machine or a cable, open it\nto pick the line that side joins.").split("\n"))
        list.add(tr("Each line: %1$ V, %2$ A.", Utils.plotValue(electricalNominalVoltage), Utils.plotValue(electricalMaximalCurrent / 1.2)))
    }

    override fun getNodeMask(): Int = PowerConduitElement.MASK

}

class PowerConduitElement(sixNode: SixNode?, side: Direction?, descriptor: SixNodeDescriptor?) :
    ElectricalCableElement(sixNode, side, descriptor), PowerBundle {

    override val bundleLoads = Array(PowerBundle.LINES) { NbtElectricalLoad("line$it") }

    /** The line each side (by LRDU) joins a machine or a cable on; -1 for none. */
    val sideLine = IntArray(4)

    /** What is on each side: [NOTHING], [SINGLE] (a machine or a cable) or [ALL] (a conduit, bundle or breaker box). */
    val sideKind = IntArray(4)

    init {
        electricalLoadList.remove(electricalLoad)
        thermalSlowProcessList.remove(heater)
        slowProcessList.remove(voltageWatchdog)
        colorCare = 0
        color = 15
        for (line in bundleLoads) {
            line.setCanBeSimplifiedByLine(true)
            electricalLoadList.add(line)
            thermalSlowProcessList.add(ElectricalLoadHeatThermalLoad(line, thermalLoad)
                .limitTemperatureRate(this.descriptor.thermalSelfHeatingRateLimit))
            slowProcessList.add(VoltageStateWatchDog(line).setNominalVoltage(this.descriptor.electricalNominalVoltage)
                .setDestroys(WorldExplosion(this).cableExplosion()))
        }
    }

    override fun initialize() {
        for (line in bundleLoads) descriptor.applyTo(line)
        descriptor.applyTo(thermalLoad)
        // The pipe gets rid of the heat of all its lines at their rating.
        thermalLoad.Rp /= PowerBundle.LINES
        thermalLoad.heatCapacity *= PowerBundle.LINES
    }

    override fun getConnectionMask(lrdu: LRDU): Int = if (sideLine[lrdu.toInt()] < 0) MASK_CONDUIT_ONLY else MASK

    override fun getElectricalLoad(lrdu: LRDU, mask: Int): ElectricalLoad? {
        val i = lrdu.toInt()
        val allLines = mask and MASK_POWER_CONDUIT != 0 ||
            (mask and NodeBase.maskPowerBundle != 0 && mask and NodeBase.maskElectricalPower == 0)
        if (allLines) {
            setKind(i, ALL)
            return bundleLoads[0]
        }
        setKind(i, SINGLE)
        return bundleLoads.getOrNull(sideLine[i])
    }

    private fun setKind(i: Int, kind: Int) {
        if (sideKind[i] != kind) {
            sideKind[i] = kind
            needPublish()
        }
    }

    override fun newConnectionAt(connection: NodeConnection?, isA: Boolean) {
        PowerBundle.connectOtherLines(this, connection ?: return, isA)
    }

    override fun disconnectJob() {
        super.disconnectJob()
        sideKind.fill(NOTHING)
    }

    /** No colour from the stack: its lines are not picked by paint. */
    override fun onPlacedFrom(stack: ItemStack) {}

    /** No painting: its screen picks the lines. */
    override fun onBlockActivated(entityPlayer: Player, side: Direction, vx: Float, vy: Float, vz: Float) = false

    override fun hasGui() = true

    /** The world direction of [lrdu], for its screen. */
    fun directionOf(lrdu: LRDU): Direction = side.applyLRDU(lrdu)

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            for (i in 0 until 4) {
                stream.writeByte(sideLine[i])
                stream.writeByte(sideKind[i])
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            when (stream.readByte().toInt()) {
                SET_SIDE -> {
                    val v = stream.readDouble().toInt()
                    val i = (v shr 4).coerceIn(0, 3)
                    sideLine[i] = ((v and 0xF) - 1).coerceIn(-1, PowerBundle.LINES - 1)
                    sixNode?.reconnect()
                    needPublish()
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        colorCare = 0
        color = 15
        if (nbt.contains("sideLine0")) for (i in 0 until 4) sideLine[i] = nbt.getInt("sideLine$i").coerceIn(-1, PowerBundle.LINES - 1)
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        for (i in 0 until 4) nbt.putInt("sideLine$i", sideLine[i])
    }

    private fun busyLines() = bundleLoads.indices.filter { abs(bundleLoads[it].current) > 0.01 || abs(bundleLoads[it].voltage) > 0.5 }

    override fun multiMeterString(): String {
        val lines = busyLines()
        if (lines.isEmpty()) return tr("No line in use")
        return lines.joinToString(" ") { PowerBundle.colorName(it) + ": " + Utils.plotUIP(bundleLoads[it].voltage, bundleLoads[it].current).trim() }
    }

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        for (i in busyLines()) {
            info[PowerBundle.colorName(i)] = Utils.plotVolt("", bundleLoads[i].voltage) + Utils.plotAmpere(" ", bundleLoads[i].current)
        }
        if (info.isEmpty()) info[tr("Lines")] = tr("No line in use")
        for (lrdu in LRDU.values()) {
            if (sideKind[lrdu.toInt()] == SINGLE) {
                val line = sideLine[lrdu.toInt()]
                info[directionName(directionOf(lrdu))] = if (line < 0) tr("Off") else tr("%1$ line", PowerBundle.colorName(line))
            }
        }
        info[tr("Temperature")] = plotAmbientCelsius("", thermalLoad.temperature)
        return info
    }

    companion object {
        /** Marks a conduit, so two conduits join all their lines. */
        const val MASK_POWER_CONDUIT = 1 shl 14
        const val MASK = NodeBase.maskElectricalPower or NodeBase.maskPowerBundle or MASK_POWER_CONDUIT
        /** A side turned off still joins other conduits. */
        const val MASK_CONDUIT_ONLY = MASK_POWER_CONDUIT
        const val SET_SIDE = 1
        const val NOTHING = 0
        const val SINGLE = 1
        const val ALL = 2

        fun directionName(d: Direction): String = when (d) {
            Direction.XN -> tr("West")
            Direction.XP -> tr("East")
            Direction.ZN -> tr("North")
            Direction.ZP -> tr("South")
            Direction.YN -> tr("Down")
            Direction.YP -> tr("Up")
        }
    }
}

class PowerConduitRender(entity: SixNodeEntity, side: Direction, descriptor: SixNodeDescriptor) :
    ElectricalCableRender(entity, side, descriptor) {
    private val desc = descriptor as PowerConduitDescriptor
    val sideLine = IntArray(4)
    val sideKind = IntArray(4)

    // With fittings everything is drawn each frame, from the parts' own meshes; without, as a cable, from a GL list.
    // Asked by the base class's constructor, before [desc] is set: read the descriptor it already has.
    override fun glListEnable(): Boolean =
        (sixNodeDescriptor as PowerConduitDescriptor).fittings == null && super.glListEnable()

    override fun draw() {
        val fittings = desc.fittings
        if (fittings != null) {
            drawFittings(fittings)
            return
        }
        super.draw()
        // A band in the colour of its line on each side joining a machine or a cable.
        for (lrdu in LRDU.values()) {
            val i = lrdu.toInt()
            if (sideKind[i] != PowerConduitElement.SINGLE) continue
            val line = sideLine[i]
            val rgb = if (line < 0) 0x555555 else PowerBundle.colorRgb[line]
            GL11.glColor3f((rgb shr 16 and 0xFF) / 255f, (rgb shr 8 and 0xFF) / 255f, (rgb and 0xFF) / 255f)
            UtilsClient.bindTexture(desc.plugRender.cableTexture)
            val mask = LRDUMask()
            mask[lrdu] = true
            // A collar, short of the edge of the block: what joins there (a cable, its widened end) draws up to the
            // edge and a little into this block, and two faces in the same place flicker.
            CableRender.drawCable(desc.plugRender, mask, collar, desc.render.widthDiv2)
        }
        GL11.glColor3f(1f, 1f, 1f)
    }

    /**
     * The pipe out along each connected side, as far as a cable would reach (CableRender.drawCable: to the edge, then
     * in or out by what joins there), with a coupling at the middle of a straight run or a junction box anywhere else.
     */
    private fun drawFittings(f: PowerConduitDescriptor.Fittings) {
        val arms = CableArms.lengths(this)
        val straight = CableArms.straight(arms)
        GL11.glColor3f(1f, 1f, 1f)
        for (lrdu in LRDU.values()) {
            val i = lrdu.toInt()
            val length = arms[i]
            if (length <= 0f) continue
            GL11.glPushMatrix()
            // The parts are made along +z (Right); the others turn about the surface's normal.
            GL11.glRotatef(CableArms.ANGLE[i], 1f, 0f, 0f)
            GL11.glPushMatrix()
            GL11.glScalef(1f, 1f, length)
            f.pipe.draw()
            GL11.glPopMatrix()
            if (length >= BAND_END) f.band?.draw()
            if (!straight) f.hub?.draw()
            if (sideKind[i] == PowerConduitElement.SINGLE && length >= COLLAR_START) {
                val line = sideLine[i]
                val rgb = if (line < 0) 0x555555 else PowerBundle.colorRgb[line]
                GL11.glColor3f((rgb shr 16 and 0xFF) / 255f, (rgb shr 8 and 0xFF) / 255f, (rgb and 0xFF) / 255f)
                f.collar?.draw()
                GL11.glColor3f(1f, 1f, 1f)
            }
            GL11.glPopMatrix()
        }
        if (straight) {
            GL11.glPushMatrix()
            val alongZ = arms[LRDU.Left.toInt()] > 0f
            GL11.glRotatef(if (alongZ) 0f else CableArms.ANGLE[LRDU.Up.toInt()], 1f, 0f, 0f)
            f.sleeve?.draw()
            GL11.glPopMatrix()
        } else {
            f.box?.draw()
        }
    }

    /** The band of a side: from [COLLAR_START] of a block from the middle to [COLLAR_END] pixels short of its edge. */
    private val collar = mods.eln.cable.CableRenderType().apply {
        for (i in 0 until 4) {
            startAt[i] = COLLAR_START
            method[i] = mods.eln.cable.CableRenderTypeMethodType.Internal
            endAt[i] = COLLAR_END
        }
    }

    override fun publishUnserialize(stream: DataInputStream) {
        super.publishUnserialize(stream)
        try {
            for (i in 0 until 4) {
                sideLine[i] = stream.readByte().toInt()
                sideKind[i] = stream.readByte().toInt()
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun newGuiDraw(side: Direction, player: Player): Screen = PowerConduitGui(this)

    fun directionOf(lrdu: LRDU): Direction = side.applyLRDU(lrdu)

    companion object {
        const val COLLAR_START = 0.2f
        /** In pixels: past what a cable joining here draws into this block (its widened end, up to about 2.5). */
        const val COLLAR_END = 3.5f
        /** How far out the voltage band reaches: shorter arms do not show it. */
        const val BAND_END = 0.245f
    }
}

class PowerConduitGui(private val render: PowerConduitRender) : GuiScreenEln() {
    private val buttons = arrayOfNulls<GuiButtonEln>(4)

    override fun newHelper() = GuiHelper(this, 220, 112)

    override fun initGui() {
        super.initGui()
        for (lrdu in LRDU.values()) buttons[lrdu.toInt()] = newGuiButton(110, 20 + lrdu.toInt() * 22, 102, "")
    }

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        for (lrdu in LRDU.values()) {
            val i = lrdu.toInt()
            val line = render.sideLine[i]
            buttons[i]?.displayString = if (line < 0) tr("Off") else PowerBundle.colorName(line)
        }
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        helper.drawString(8, 6, 0x404040, tr("The line each side joins a machine on"))
        for (lrdu in LRDU.values()) {
            val i = lrdu.toInt()
            val what = when (render.sideKind[i]) {
                PowerConduitElement.SINGLE -> tr("machine or cable")
                PowerConduitElement.ALL -> tr("conduit: all lines")
                else -> tr("nothing")
            }
            helper.drawString(8, 26 + i * 22, 0x404040, PowerConduitElement.directionName(render.directionOf(lrdu)) + ": " + what)
        }
    }

    override fun guiObjectEvent(`object`: IGuiObject) {
        super.guiObjectEvent(`object`)
        for (lrdu in LRDU.values()) {
            val i = lrdu.toInt()
            if (`object` === buttons[i]) {
                // Off, then the eight lines, round and round; shift goes back.
                val n = PowerBundle.LINES + 1
                val step = if (net.minecraft.client.gui.screens.Screen.hasShiftDown()) -1 else 1
                val next = (render.sideLine[i] + 1 + step + n) % n - 1
                render.sideLine[i] = next
                render.clientSetDouble(PowerConduitElement.SET_SIDE.toByte(), ((i shl 4) + next + 1).toDouble())
            }
        }
    }
}
