package mods.eln.item

import mods.eln.Eln
import mods.eln.compat.*
import mods.eln.i18n.I18N.tr
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import mods.eln.sixnode.electricalcable.PowerBundleCableDescriptor
import mods.eln.sixnode.electricalcable.PowerConduitDescriptor
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack
import java.io.DataInputStream

/**
 * The paint a cable is placed with: sneak and scroll with cables in hand to pick it, so a run comes out painted, as a
 * brush would paint it after. Stored on the stack; 0 is unpainted (black), as the brush's colours.
 */
object CableColour {
    const val KEY = "elnColor"

    /** The brush colours, by dye number. */
    fun name(colour: Int): String = when (colour) {
        0 -> tr("Unpainted")
        1 -> tr("Red")
        2 -> tr("Green")
        3 -> tr("Brown")
        4 -> tr("Blue")
        5 -> tr("Purple")
        6 -> tr("Cyan")
        7 -> tr("Light grey")
        8 -> tr("Grey")
        9 -> tr("Pink")
        10 -> tr("Lime")
        11 -> tr("Yellow")
        12 -> tr("Light blue")
        13 -> tr("Magenta")
        14 -> tr("Orange")
        else -> tr("White")
    }

    /** Cables that can be painted: not bundles or conduits, whose lines are not picked by paint. */
    fun paintable(stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        if (CableSpool.isSpool(stack)) return CableSpool.cable(stack, 1)?.let { paintable(it) } ?: false
        val d = Eln.sixNodeItem.getDescriptor(stack) ?: return false
        return d is ElectricalCableDescriptor && d !is PowerBundleCableDescriptor && d !is PowerConduitDescriptor
    }

    fun of(stack: ItemStack): Int = stack.tagCompound?.takeIf { it.contains(KEY) }?.getInt(KEY)?.and(0xF) ?: 0

    fun set(stack: ItemStack, colour: Int) {
        val tag = stack.tagCompound ?: CompoundTag()
        if (colour == 0) tag.remove(KEY) else tag.putInt(KEY, colour and 0xF)
        stack.tagCompound = if (tag.isEmpty) null else tag
    }

    /** From the client: the colour picked for the cables in the player's hand. */
    fun receive(stream: DataInputStream, player: ServerPlayer) {
        val colour = stream.readByte().toInt()
        val stack = player.mainHandItem
        if (paintable(stack)) set(stack, colour)
    }
}
