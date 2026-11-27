package mods.eln.client

import mods.eln.misc.Coordinate
import mods.eln.misc.Direction.Companion.fromIntMinecraftSide
import mods.eln.node.transparent.TransparentNodeDescriptorItem
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.RenderType
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.client.event.RenderLevelStageEvent

/**
 * Holding a machine bigger than one block, the player sees where it will go: an outline of every block it will take,
 * green if it fits, red if it does not (and why, above the hotbar). Placement itself still decides; this asks the
 * same questions of the same rules.
 */
class PlacementPreview {
    private var lastMessage = 0L

    /** The blocks the held machine would take and the reason it cannot go there (null if it can), or null. */
    fun preview(): Pair<List<BlockPos>, String?>? {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return null
        val level = mc.level ?: return null
        val item = player.mainHandItem.item as? TransparentNodeDescriptorItem ?: return null
        val descriptor = item.descriptor
        val ghosts = descriptor.ghostGroup ?: return null
        val hit = mc.hitResult as? BlockHitResult ?: return null
        if (hit.type != HitResult.Type.BLOCK) return null
        val clicked = hit.blockPos
        val pos = if (level.getBlockState(clicked).canBeReplaced()) clicked else clicked.relative(hit.direction)
        val front = descriptor.getFrontFromPlace(fromIntMinecraftSide(hit.direction.get3DDataValue())!!.inverse, player) ?: return null
        val v = intArrayOf(descriptor.spawnDeltaX, descriptor.spawnDeltaY, descriptor.spawnDeltaZ)
        front.rotateFromXN(v)
        val at = pos.offset(v[0], v[1], v[2])
        val error = try {
            descriptor.checkCanPlace(Coordinate(at.x, at.y, at.z, level), front)
        } catch (_: RuntimeException) {
            null
        }
        val blocks = ArrayList<BlockPos>()
        blocks.add(at)
        for (e in ghosts.newRotate(front).elementList) blocks.add(at.offset(e.x, e.y, e.z))
        return blocks to error
    }

    @SubscribeEvent
    fun onRenderLevel(event: RenderLevelStageEvent) {
        if (event.stage != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return
        val (blocks, error) = preview() ?: return
        val camera = event.camera.position
        val pose = event.poseStack
        val buffers = Minecraft.getInstance().renderBuffers().bufferSource()
        val lines = buffers.getBuffer(RenderType.lines())
        val (r, g, b) = if (error == null) Triple(0.3f, 1f, 0.4f) else Triple(1f, 0.25f, 0.2f)
        pose.pushPose()
        pose.translate(-camera.x, -camera.y, -camera.z)
        for (p in blocks) {
            LevelRenderer.renderLineBox(pose, lines, AABB(p).inflate(0.002), r, g, b, 0.9f)
        }
        pose.popPose()
        buffers.endBatch(RenderType.lines())
        if (error != null && System.currentTimeMillis() - lastMessage > 500) {
            lastMessage = System.currentTimeMillis()
            Minecraft.getInstance().player?.displayClientMessage(Component.literal(error), true)
        }
    }
}
