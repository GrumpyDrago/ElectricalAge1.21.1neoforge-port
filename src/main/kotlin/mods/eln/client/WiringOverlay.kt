package mods.eln.client

import mods.eln.Eln
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.PortLabels
import mods.eln.misc.PortLayout
import mods.eln.node.six.SixNodeEntity
import mods.eln.node.transparent.TransparentNodeEntity
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.RenderType
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.Vec3
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.RenderLevelStageEvent

/**
 * While the player holds a cable, every port of the parts and machines with several of them nearby shows as a small
 * cube in its port colour, where a cable joins it. It looks for them twice a second, in the chunks around the player.
 */
class WiringOverlay {
    private class Marker(val at: Vec3, val rgb: Int)

    private var markers: List<Marker> = emptyList()
    private var ticks = 0

    private fun holdingCable(): Boolean {
        val player = Minecraft.getInstance().player ?: return false
        val stack = player.mainHandItem
        if (stack.isEmpty) return false
        return Eln.sixNodeItem.getDescriptor(stack) is ElectricalCableDescriptor
    }

    @SubscribeEvent
    fun onTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent.Post) {
        if (!holdingCable()) {
            markers = emptyList()
            return
        }
        if (ticks++ % 10 != 0) return
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return
        val center = mc.player?.blockPosition() ?: return
        val out = ArrayList<Marker>()
        val cx = center.x shr 4
        val cz = center.z shr 4
        for (x in cx - 1..cx + 1) for (z in cz - 1..cz + 1) {
            val chunk = level.chunkSource.getChunk(x, z, false) ?: continue
            for (entity in chunk.blockEntities.values) {
                val pos = entity.blockPos
                if (pos.distManhattan(center) > RANGE) continue
                when (entity) {
                    is SixNodeEntity -> for (render in entity.elementRenderList) {
                        val layout = render?.sixNodeDescriptor as? PortLayout ?: continue
                        val front = render.front ?: continue
                        for (spot in layout.portSpots()) out.add(Marker(sixSpot(pos, render.side, front, spot.rel), spot.kind.rgb))
                    }
                    is TransparentNodeEntity -> {
                        val render = entity.elementRender ?: continue
                        val layout = render.transparentNodeDescriptor as? PortLayout ?: continue
                        val front = render.front ?: continue
                        for (spot in layout.portSpots()) out.add(Marker(machineSpot(pos, front, spot), spot.kind.rgb))
                    }
                }
            }
        }
        markers = out
    }

    @SubscribeEvent
    fun onRenderLevel(event: RenderLevelStageEvent) {
        if (event.stage != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || markers.isEmpty()) return
        val camera = event.camera.position
        val pose = event.poseStack
        val buffers = Minecraft.getInstance().renderBuffers().bufferSource()
        val fill = buffers.getBuffer(RenderType.debugFilledBox())
        pose.pushPose()
        pose.translate(-camera.x, -camera.y, -camera.z)
        // A slow pulse, so the markers stand out from the tabs on the models.
        val a = 0.55f + 0.3f * Math.sin(System.currentTimeMillis() / 250.0).toFloat()
        for (m in markers) {
            val r = (m.rgb shr 16 and 0xFF) / 255f
            val g = (m.rgb shr 8 and 0xFF) / 255f
            val b = (m.rgb and 0xFF) / 255f
            LevelRenderer.addChainedFilledBoxVertices(pose, fill, m.at.x - S, m.at.y - S, m.at.z - S, m.at.x + S, m.at.y + S, m.at.z + S, r, g, b, a)
        }
        pose.popPose()
        buffers.endBatch(RenderType.debugFilledBox())
    }

    companion object {
        const val RANGE = 14
        private const val S = 0.07

        private fun vec(d: Direction): Vec3 = Vec3(d.toForge().stepX.toDouble(), d.toForge().stepY.toDouble(), d.toForge().stepZ.toDouble())

        private fun lrdu(front: LRDU, rel: PortLabels.Rel): LRDU = when (rel) {
            PortLabels.Rel.FRONT -> front
            PortLabels.Rel.BACK -> front.inverse()
            PortLabels.Rel.LEFT -> front.left()
            PortLabels.Rel.RIGHT -> front.right()
            PortLabels.Rel.TOP -> front
        }

        /** A part on the [side] face of its block: the port at the edge towards [rel]. */
        fun sixSpot(pos: BlockPos, side: Direction, front: LRDU, rel: PortLabels.Rel): Vec3 =
            Vec3.atCenterOf(pos).add(vec(side).scale(0.42)).add(vec(side.applyLRDU(lrdu(front, rel))).scale(0.45))

        /** A machine: the port on the [Spot.rel] side, at the floor (or the middle of the block above for [Spot.upper]). */
        fun machineSpot(pos: BlockPos, front: Direction, spot: PortLabels.Spot): Vec3 {
            val off = intArrayOf(spot.back, 0, spot.aside)
            front.rotateFromXN(off)
            val block = pos.offset(off[0], off[1], off[2])
            val base = Vec3.atCenterOf(if (spot.upper) block.above() else block)
            val dir = when (spot.rel) {
                PortLabels.Rel.FRONT -> front
                PortLabels.Rel.BACK -> front.inverse
                PortLabels.Rel.LEFT -> front.left()
                PortLabels.Rel.RIGHT -> front.right()
                PortLabels.Rel.TOP -> Direction.YP
            }
            val down = if (spot.upper || spot.rel == PortLabels.Rel.TOP) 0.0 else -0.38
            return base.add(vec(dir).scale(0.5)).add(0.0, down, 0.0)
        }
    }
}
