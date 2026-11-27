package mods.eln.client

import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.RenderType
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.client.event.RenderLevelStageEvent
import java.io.DataInputStream

/** Outlines, for a few seconds, every block of a circuit the player asked about (sneak and use a cable). */
class CircuitHighlightRender {
    @SubscribeEvent
    fun onRenderLevel(event: RenderLevelStageEvent) {
        if (event.stage != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return
        val left = until - System.currentTimeMillis()
        if (left <= 0 || blocks.isEmpty()) return
        val alpha = (left / FADE_MS.toFloat()).coerceIn(0.2f, 1f)
        val camera = event.camera.position
        val pose = event.poseStack
        val buffers = Minecraft.getInstance().renderBuffers().bufferSource()
        val lines = buffers.getBuffer(RenderType.lines())
        pose.pushPose()
        pose.translate(-camera.x, -camera.y, -camera.z)
        for (p in blocks) LevelRenderer.renderLineBox(pose, lines, AABB(p).deflate(0.05), 1f, 0.85f, 0.1f, alpha)
        pose.popPose()
        buffers.endBatch(RenderType.lines())
    }

    companion object {
        const val SHOW_MS = 6000L
        const val FADE_MS = 1500L

        @Volatile
        private var blocks: List<BlockPos> = emptyList()
        @Volatile
        private var until = 0L

        fun receive(stream: DataInputStream) {
            val n = stream.readShort().toInt()
            blocks = List(n) { BlockPos(stream.readInt(), stream.readInt(), stream.readInt()) }
            until = System.currentTimeMillis() + SHOW_MS
        }
    }
}
