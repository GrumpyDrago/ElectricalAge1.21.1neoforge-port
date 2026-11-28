package mods.eln.item

import mods.eln.Eln
import mods.eln.generic.GenericItemUsingDamageDescriptor
import mods.eln.gridnode.GridElement
import mods.eln.gridnode.electricalpole.ElectricalPoleElement
import mods.eln.gridnode.sectionalizer.SectionalizerElement
import mods.eln.gridnode.substation.SubstationElement
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Utils
import mods.eln.node.NodeManager
import mods.eln.node.transparent.TransparentNode
import mods.eln.sixnode.scada.ScadaDevices
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * A map of the grid around you: towers, poles, substations, reclosers, cutouts and fault indicators, the lines between
 * them, and trips and faults.
 */
class GridMapDescriptor(name: String) : GenericItemUsingDamageDescriptor(name) {
    override fun addInformation(itemStack: ItemStack?, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(tr("Use it to see the grid within %1$ blocks:\ntowers, poles, substations and the lines\nbetween them, with what has tripped.", GridMap.RANGE).split("\n"))
    }

    override fun onItemRightClick(s: ItemStack, w: Level, p: Player): ItemStack {
        if (!w.isClientSide && p is ServerPlayer) GridMap.send(p)
        return s
    }
}

object GridMap {
    const val RANGE = 512

    /** What a map shows of a grid part. */
    enum class Kind { TOWER, POLE, SUBSTATION, RECLOSER, CUTOUT, OTHER, INDICATOR }

    class Point(val x: Int, val z: Int, val kind: Kind, val alarm: Boolean, val name: String)

    class Map(val px: Int, val pz: Int, val points: List<Point>, val links: List<IntArray>)

    private fun kind(e: GridElement): Kind = when (e) {
        is SubstationElement -> Kind.SUBSTATION
        is SectionalizerElement -> {
            val d = e.transparentNodeDescriptor as? mods.eln.gridnode.sectionalizer.SectionalizerDescriptor
            if (d?.indicator == true) Kind.INDICATOR else if (d?.recloser == true) Kind.RECLOSER else Kind.CUTOUT
        }
        is ElectricalPoleElement -> if (e.transparentNodeDescriptor.name.contains("Tower")) Kind.TOWER else Kind.POLE
        else -> Kind.OTHER
    }

    /** Sends [player] the map of the grid around them. */
    fun send(player: ServerPlayer) {
        val c = player.blockPosition()
        val dim = mods.eln.compat.dimensionId(player.level().dimension())
        val elements = ArrayList<GridElement>()
        for (node in NodeManager.instance?.nodeList ?: return) {
            if (node !is TransparentNode) continue
            val e = node.element as? GridElement ?: continue
            val n = node.coordinate
            if (n.dimension != dim || Math.abs(n.x - c.x) > RANGE || Math.abs(n.z - c.z) > RANGE) continue
            elements.add(e)
        }
        val index = elements.withIndex().associate { it.value to it.index }
        val links = ArrayList<IntArray>()
        for ((i, e) in elements.withIndex()) {
            for (link in e.gridLinkList) {
                val j = index[link.getOtherElement(e)] ?: continue
                if (j > i) links.add(intArrayOf(i, j))
            }
        }
        val bos = ByteArrayOutputStream()
        val out = DataOutputStream(bos)
        out.writeByte(Eln.packetGridMap.toInt())
        out.writeInt(c.x)
        out.writeInt(c.z)
        out.writeShort(elements.size)
        for (e in elements) {
            val n = e.node!!.coordinate
            out.writeInt(n.x)
            out.writeInt(n.z)
            out.writeByte(kind(e).ordinal)
            out.writeBoolean(ScadaDevices.alarm(e))
            out.writeUTF(if (e.label.isNotEmpty()) e.label + " (" + e.transparentNodeDescriptor.name + ")" else e.transparentNodeDescriptor.name)
        }
        out.writeShort(links.size)
        for (l in links) {
            out.writeShort(l[0])
            out.writeShort(l[1])
        }
        Utils.sendPacketToClient(bos, player)
    }

    /** On the client: reads a map and opens it. */
    fun receive(stream: DataInputStream) {
        val px = stream.readInt()
        val pz = stream.readInt()
        val points = List(stream.readShort().toInt()) {
            Point(stream.readInt(), stream.readInt(), Kind.entries[stream.readByte().toInt()], stream.readBoolean(), stream.readUTF())
        }
        val links = List(stream.readShort().toInt()) { intArrayOf(stream.readShort().toInt(), stream.readShort().toInt()) }
        val map = Map(px, pz, points, links)
        val mc = net.minecraft.client.Minecraft.getInstance()
        mc.execute { mc.setScreen(mods.eln.client.GridMapScreen(map)) }
    }
}
