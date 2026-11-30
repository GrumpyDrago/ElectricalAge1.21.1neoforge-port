package mods.eln.item

import mods.eln.Eln
import mods.eln.compat.*
import mods.eln.generic.GenericItemUsingDamageDescriptor
import mods.eln.gridnode.GridElement
import mods.eln.gridnode.GridLink
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Coordinate
import mods.eln.misc.Utils
import mods.eln.node.NodeBase
import mods.eln.node.NodeManager
import mods.eln.node.six.SixNode
import mods.eln.node.six.SixNodeElement
import mods.eln.node.transparent.TransparentNode
import mods.eln.node.transparent.TransparentNodeElement
import mods.eln.sixnode.electricalcable.ElectricalCableElement
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

/** The name a player gave a part or machine with a name tag. */
object Labels {
    fun of(element: Any?): String = when (element) {
        is SixNodeElement -> element.label
        is TransparentNodeElement -> element.label
        else -> ""
    }

    fun set(element: Any?, text: String) {
        when (element) {
            is SixNodeElement -> {
                element.label = text
                element.needPublish()
            }
            is TransparentNodeElement -> {
                element.label = text
                element.needPublish()
            }
        }
    }
}

/**
 * Tools that act on any part or machine before it does anything with a click: the label gun labels it, the wire
 * cutter cuts grid lines, and an empty hand, sneaking, on a cable shows its whole circuit.
 */
object WorldTools {
    fun use(element: Any?, player: Player, stack: ItemStack?): Boolean {
        if (element == null || player.level().isClientSide) return false
        val s = stack ?: ItemStack.EMPTY
        if (s.isEmpty && player.isShiftKeyDown && element is ElectricalCableElement) {
            CircuitHighlight.show(element.sixNode ?: return false, player as? ServerPlayer ?: return false)
            return true
        }
        val tool = GenericItemUsingDamageDescriptor.getDescriptor(s)
        if (tool is LabelGunDescriptor) return tool.apply(element, player, s)
        if (tool is WireCutterDescriptor && element is GridElement) return tool.cut(element, player, s)
        return false
    }
}

/**
 * Cuts grid lines without breaking what they hang from: on a tower, pole or substation, then on another, it cuts the
 * line between them; sneaking, all the lines of the one used on. The cable comes back.
 */
/** Drawn with the wire snips icon. */
class WireCutterDescriptor(name: String) : GenericItemUsingDamageDescriptor(name, "wiresnips") {
    override fun addInformation(itemStack: ItemStack?, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(tr("Use it on two towers, poles or substations\nto cut the line between them; sneaking, on one\nto cut all its lines. The cable comes back.").split("\n"))
    }

    fun cut(element: GridElement, player: Player, stack: ItemStack): Boolean {
        if (player.isShiftKeyDown) {
            val links = HashSet(element.gridLinkList)
            for (link in links) give(player, link.onBreakElement())
            Utils.addChatMessage(player, tr("Cut %1$ lines.", links.size))
            return true
        }
        val tag = stack.tagCompound ?: CompoundTag()
        val here = element.coordinate()
        if (!tag.contains("cutX")) {
            tag.putInt("cutX", here.x)
            tag.putInt("cutY", here.y)
            tag.putInt("cutZ", here.z)
            stack.tagCompound = tag
            Utils.addChatMessage(player, tr("Now use it on the other end of the line."))
            return true
        }
        val there = Coordinate(tag.getInt("cutX"), tag.getInt("cutY"), tag.getInt("cutZ"), here.dimension)
        for (k in listOf("cutX", "cutY", "cutZ")) tag.remove(k)
        stack.tagCompound = tag
        val link = element.gridLinkList.firstOrNull { it.getOtherElement(element).coordinate() == there }
        if (link == null) {
            Utils.addChatMessage(player, tr("No line between these two."))
            return true
        }
        give(player, link.onBreakElement())
        Utils.addChatMessage(player, tr("Line cut."))
        return true
    }

    private fun give(player: Player, cable: ItemStack) {
        if (cable.isEmpty || player.isCreative) return
        CableSpool.give(player, cable)
    }
}

/** Finds the circuit a cable is on, as far as cables, parts and machines are joined, and shows it to a player. */
object CircuitHighlight {
    const val LIMIT = 1024

    fun circuit(start: NodeBase): List<Coordinate> {
        val seen = LinkedHashSet<NodeBase>()
        val queue = ArrayDeque<NodeBase>()
        seen.add(start)
        queue.add(start)
        while (queue.isNotEmpty() && seen.size < LIMIT) {
            val node = queue.removeFirst()
            for (c in node.nodeConnectionList) {
                if (c.EC.isEmpty()) continue
                val other = if (c.N1 === node) c.N2 else c.N1
                if (seen.add(other)) queue.add(other)
            }
            // Grid lines join machines that are not next to each other.
            val grid = (node as? TransparentNode)?.element as? GridElement
            if (grid != null) for (link in grid.gridLinkList) {
                val other = GridLink.getElementFromCoordinate(link.getOtherElement(grid).coordinate())?.node ?: continue
                if (seen.add(other)) queue.add(other)
            }
        }
        return seen.map { it.coordinate }
    }

    fun show(start: SixNode, player: ServerPlayer) {
        val blocks = circuit(start)
        val bos = ByteArrayOutputStream()
        val out = DataOutputStream(bos)
        out.writeByte(Eln.packetHighlight.toInt())
        out.writeShort(blocks.size)
        for (c in blocks) {
            out.writeInt(c.x)
            out.writeInt(c.y)
            out.writeInt(c.z)
        }
        Utils.sendPacketToClient(bos, player)
        Utils.addChatMessage(player, tr("This circuit: %1$ blocks.", blocks.size))
    }
}
