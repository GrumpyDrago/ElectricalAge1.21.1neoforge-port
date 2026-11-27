package mods.eln.item

import mods.eln.Eln
import mods.eln.compat.*
import mods.eln.generic.GenericItemBlockUsingDamageDescriptor
import mods.eln.generic.GenericItemUsingDamageDescriptor
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Utils
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level

/**
 * Lays a run of cable along the floor in one go: use it on the top of one block, then on another at the same height,
 * and it lays cable along x then z between them, from the cable in the other hand (or the first in the inventory).
 */
class CableRouterDescriptor(name: String) : GenericItemUsingDamageDescriptor(name) {
    override fun addInformation(itemStack: ItemStack?, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(tr("Use it on the top of a block, then on another\nat the same height: it lays cable along the\nfloor between them, from your other hand.").split("\n"))
    }

    override fun onItemUse(stack: ItemStack?, player: Player?, world: Level?, x: Int, y: Int, z: Int, side: Int, vx: Float, vy: Float, vz: Float): Boolean {
        if (stack == null || player == null || world == null || world.isClientSide) return false
        // Only on the top of a block: the cable goes on the floor of the block above.
        if (side != 1) {
            Utils.addChatMessage(player, tr("Use it on the top of a block."))
            return true
        }
        val tag = stack.tagCompound ?: CompoundTag()
        if (!tag.contains("startX")) {
            tag.putInt("startX", x)
            tag.putInt("startY", y)
            tag.putInt("startZ", z)
            stack.tagCompound = tag
            Utils.addChatMessage(player, tr("Start set: now use it where the run ends."))
            return true
        }
        val sx = tag.getInt("startX")
        val sy = tag.getInt("startY")
        val sz = tag.getInt("startZ")
        tag.remove("startX")
        tag.remove("startY")
        tag.remove("startZ")
        stack.tagCompound = tag
        if (sy != y) {
            Utils.addChatMessage(player, tr("Both ends must be at the same height."))
            return true
        }
        val path = path(sx, sz, x, z)
        if (path.size > MAX_LENGTH) {
            Utils.addChatMessage(player, tr("Too long: at most %1$ blocks.", MAX_LENGTH))
            return true
        }
        val laid = lay(player as? ServerPlayer ?: return true, world, path, y + 1)
        Utils.addChatMessage(player, tr("Laid %1$ blocks of cable.", laid))
        return true
    }

    companion object {
        const val MAX_LENGTH = 64

        /** The blocks from (x0, z0) to (x1, z1): along x, then along z. */
        fun path(x0: Int, z0: Int, x1: Int, z1: Int): List<Pair<Int, Int>> {
            val out = ArrayList<Pair<Int, Int>>()
            val dx = Integer.signum(x1 - x0)
            val dz = Integer.signum(z1 - z0)
            var x = x0
            var z = z0
            out.add(x to z)
            while (x != x1) { x += dx; out.add(x to z) }
            while (z != z1) { z += dz; out.add(x to z) }
            return out
        }

        /** The cable to lay: in the other hand, or the first in the inventory. */
        private fun cableStack(player: Player): ItemStack? {
            val off = player.getItemInHand(InteractionHand.OFF_HAND)
            if (!off.isEmpty && isPowerCable(off)) return off
            for (i in 0 until player.inventory.containerSize) {
                val s = player.inventory.getItem(i)
                if (!s.isEmpty && isPowerCable(s)) return s
            }
            return null
        }

        private fun isPowerCable(s: ItemStack) = GenericItemBlockUsingDamageDescriptor.getDescriptor(s) is ElectricalCableDescriptor

        /** Lays cable on the floor at height [y] along [path]; returns how many blocks it laid. */
        fun lay(player: ServerPlayer, world: Level, path: List<Pair<Int, Int>>, y: Int): Int {
            var laid = 0
            for ((x, z) in path) {
                val cable = cableStack(player) ?: break
                if (!Eln.sixNodeItem.placeBlockAt(cable.copyWithCount(1), player, world, x, y, z, 1)) continue
                if (!player.isCreativeMode) cable.shrink(1)
                laid++
            }
            return laid
        }
    }
}
