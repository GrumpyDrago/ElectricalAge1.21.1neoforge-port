package mods.eln.misc

import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.SupportType

/**
 * What a part or machine may be placed against: any block whose face towards it is full and solid, as vanilla asks of
 * a torch's or a button's support. So a top or double slab, an upside-down stair, glass or a full block hold one up; a
 * bottom slab does not (its surface is half a block down, and the part would float above it).
 */
object Support {
    /** Whether the block at [pos] holds up a part on its [face] (the face towards the part). */
    @JvmStatic
    fun holds(level: Level, pos: BlockPos, face: net.minecraft.core.Direction): Boolean =
        level.getBlockState(pos).isFaceSturdy(level, pos, face, SupportType.FULL)

    /** Whether the block next to [coord] towards [towards] holds up a part at [coord]. */
    @JvmStatic
    fun holds(coord: Coordinate, towards: Direction): Boolean {
        val support = coord.blockPos.relative(towards.toForge())
        return holds(coord.world(), support, towards.inverse.toForge())
    }
}
