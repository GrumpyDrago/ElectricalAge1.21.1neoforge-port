package mods.eln.item

import mods.eln.Eln
import mods.eln.compat.*
import mods.eln.generic.GenericItemBlockUsingDamageDescriptor
import mods.eln.generic.GenericItemUsingDamageDescriptor
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Utils
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level

/**
 * Lays a run of cable in one go: use it on a face of one block, then on a face of another, and it finds the shortest
 * way along the surfaces between them, along floors, up and down walls, round corners and over edges, and lays cable
 * from the other hand (or the first in the inventory).
 */
class CableRouterDescriptor(name: String) : GenericItemUsingDamageDescriptor(name) {
    override fun addInformation(itemStack: ItemStack?, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(tr("Use it on a block, then on another: it lays\ncable the shortest way between them, along\nfloors and walls and over edges, from your\nother hand: cable or a cable spool.").split("\n"))
        list.add(tr("Sneak and use it in the air to take back the last run."))
    }

    /** Sneaking, in the air: takes back the last run it laid, and gives the cable back. */
    override fun onItemRightClick(s: ItemStack, w: Level, p: Player): ItemStack {
        if (w.isClientSide || !p.isShiftKeyDown) return s
        val tag = s.tagCompound ?: return s
        val run = tag.getIntArray("lastRun")
        if (run.isEmpty()) {
            Utils.addChatMessage(p, tr("Nothing to take back."))
            return s
        }
        var taken = 0
        for (i in 0 until run.size / 4) {
            val pos = BlockPos(run[4 * i], run[4 * i + 1], run[4 * i + 2])
            val face = mods.eln.misc.Direction.fromIntMinecraftSide(run[4 * i + 3]) ?: continue
            val node = mods.eln.node.NodeManager.instance!!.getNodeFromCoordonate(
                mods.eln.misc.Coordinate(pos.x, pos.y, pos.z, w)) as? mods.eln.node.six.SixNode ?: continue
            if (node.getElement(face) !is mods.eln.sixnode.electricalcable.ElectricalCableElement) continue
            if (node.deleteSubBlock(p as? ServerPlayer, face)) taken++
            if (!node.ifSideRemain) w.removeBlock(pos, false)
        }
        tag.remove("lastRun")
        s.tagCompound = tag
        Utils.addChatMessage(p, tr("Took back %1$ blocks of cable.", taken))
        return s
    }

    override fun onItemUse(stack: ItemStack?, player: Player?, world: Level?, x: Int, y: Int, z: Int, side: Int, vx: Float, vy: Float, vz: Float): Boolean {
        if (stack == null || player == null || world == null || world.isClientSide) return false
        val tag = stack.tagCompound ?: CompoundTag()
        if (!tag.contains("startX")) {
            tag.putInt("startX", x)
            tag.putInt("startY", y)
            tag.putInt("startZ", z)
            tag.putInt("startSide", side)
            stack.tagCompound = tag
            Utils.addChatMessage(player, tr("Start set: now use it where the run ends."))
            return true
        }
        val start = Spot.clicked(BlockPos(tag.getInt("startX"), tag.getInt("startY"), tag.getInt("startZ")), tag.getInt("startSide"))
        for (k in listOf("startX", "startY", "startZ", "startSide")) tag.remove(k)
        stack.tagCompound = tag
        val end = Spot.clicked(BlockPos(x, y, z), side)
        val path = route(world, start, end)
        if (path == null) {
            Utils.addChatMessage(player, tr("No way found within %1$ cables.", MAX_LENGTH))
            return true
        }
        val laid = layAll(player as? ServerPlayer ?: return true, world, path)
        // Remembered, to take back.
        val t = stack.tagCompound ?: CompoundTag()
        t.putIntArray("lastRun", laid.flatMap { listOf(it.pos.x, it.pos.y, it.pos.z, it.face.get3DDataValue()) }.toIntArray())
        stack.tagCompound = t
        if (laid.size >= 32) mods.eln.misc.Achievements.award(player, mods.eln.misc.Achievements.ELECTRICIAN)
        Utils.addChatMessage(player, tr("Laid %1$ blocks of cable.", laid.size))
        return true
    }

    /** A cable's place: in the air block [pos], on the face towards [face] (the block it lies on). */
    data class Spot(val pos: BlockPos, val face: Direction) {
        companion object {
            /** Where a cable goes when a player uses the face [side] of the block at [support]. */
            fun clicked(support: BlockPos, side: Int): Spot {
                val d = Direction.from3DDataValue(side)
                return Spot(support.relative(d), d.opposite)
            }
        }
    }

    companion object {
        const val MAX_LENGTH = 64
        private const val MAX_SEARCH = 40_000

        private fun free(world: Level, p: BlockPos) = world.isLoaded(p) && world.getBlockState(p).canBeReplaced()
        private fun solid(world: Level, p: BlockPos) = world.isLoaded(p) && !world.getBlockState(p).canBeReplaced()

        /** Where a cable at [s] can lead next, the three ways cables join: straight on, an inside corner, round an edge. */
        fun next(world: Level, s: Spot): List<Spot> {
            val out = ArrayList<Spot>(4)
            for (d in Direction.entries) {
                if (d.axis == s.face.axis) continue
                val n = s.pos.relative(d)
                when {
                    // A wall in the way: up it, in the same block.
                    solid(world, n) -> out.add(Spot(s.pos, d))
                    // The surface goes on.
                    solid(world, n.relative(s.face)) -> out.add(Spot(n, s.face))
                    // An edge: round it, onto the side of the block it lay on.
                    free(world, n.relative(s.face)) -> out.add(Spot(n.relative(s.face), d.opposite))
                }
            }
            return out
        }

        /** The shortest run of cable places from [start] to [end], or null if there is none within [MAX_LENGTH]. */
        fun route(world: Level, start: Spot, end: Spot): List<Spot>? {
            if (!free(world, start.pos) || !free(world, end.pos)) return null
            val from = HashMap<Spot, Spot?>()
            val depth = HashMap<Spot, Int>()
            val queue = ArrayDeque<Spot>()
            from[start] = null
            depth[start] = 1
            queue.add(start)
            while (queue.isNotEmpty() && from.size < MAX_SEARCH) {
                val s = queue.removeFirst()
                if (s == end) {
                    val path = ArrayList<Spot>()
                    var c: Spot? = s
                    while (c != null) {
                        path.add(c)
                        c = from[c]
                    }
                    return path.reversed()
                }
                val dist = depth[s]!!
                if (dist >= MAX_LENGTH) continue
                for (n in next(world, s)) {
                    if (n in from || !free(world, n.pos)) continue
                    from[n] = s
                    depth[n] = dist + 1
                    queue.add(n)
                }
            }
            return null
        }

        /** The cable to lay, or a spool of it: in the other hand, or the first in the inventory. */
        private fun cableStack(player: Player): ItemStack? {
            val off = player.getItemInHand(InteractionHand.OFF_HAND)
            if (!off.isEmpty && isPowerCable(off)) return off
            for (i in 0 until player.inventory.containerSize) {
                val s = player.inventory.getItem(i)
                if (!s.isEmpty && isPowerCable(s)) return s
            }
            return null
        }

        private fun isPowerCable(s: ItemStack): Boolean {
            val cable = if (CableSpool.isSpool(s)) CableSpool.cable(s, 1) ?: return false else s
            return GenericItemBlockUsingDamageDescriptor.getDescriptor(cable) is ElectricalCableDescriptor
        }

        /** Lays cable at each place of [path]; returns how many it laid. */
        fun lay(player: ServerPlayer, world: Level, path: List<Spot>): Int = layAll(player, world, path).size

        /** Lays cable at each place of [path]; returns the places it laid it at. */
        fun layAll(player: ServerPlayer, world: Level, path: List<Spot>): List<Spot> {
            val laid = ArrayList<Spot>()
            for (s in path) {
                val source = cableStack(player) ?: break
                val spool = CableSpool.isSpool(source)
                val one = if (spool) CableSpool.cable(source, 1) ?: break else source.copyWithCount(1)
                // As a player does: using the face of the block it lies on.
                if (!Eln.sixNodeItem.placeBlockAt(one, player, world, s.pos.x, s.pos.y, s.pos.z,
                        s.face.opposite.get3DDataValue())) continue
                if (!player.isCreativeMode) {
                    if (spool) CableSpool.take(source, 1) else source.shrink(1)
                }
                laid.add(s)
            }
            return laid
        }
    }
}
