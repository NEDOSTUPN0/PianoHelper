package me.nedo.pianohelper.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.core.BlockPos
import net.minecraft.util.ARGB

object BlockHighlightRenderer {

    fun render(context: WorldRenderContext, positions: Set<BlockPos>, r: Float, g: Float, b: Float, a: Float = 0.3f) {
        if (positions.isEmpty()) return
        val consumers = context.consumers() ?: return
        val cam = context.worldState().cameraRenderState.pos
        val poseStack = context.matrices()

        poseStack.pushPose()
        poseStack.translate(-cam.x, -cam.y, -cam.z)

        val buffer = consumers.getBuffer(RenderTypes.debugFilledBox())

        for (pos in positions) {
            renderFilledBox(
                poseStack, buffer,
                pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble(),
                (pos.x + 1).toDouble(), (pos.y + 1).toDouble(), (pos.z + 1).toDouble(),
                r, g, b, a
            )
        }

        poseStack.popPose()
    }

    private fun renderFilledBox(
        poseStack: PoseStack,
        buffer: VertexConsumer,
        minX: Double, minY: Double, minZ: Double,
        maxX: Double, maxY: Double, maxZ: Double,
        r: Float, g: Float, b: Float, a: Float
    ) {
        val pose = poseStack.last()
        val x1 = minX.toFloat(); val y1 = minY.toFloat(); val z1 = minZ.toFloat()
        val x2 = maxX.toFloat(); val y2 = maxY.toFloat(); val z2 = maxZ.toFloat()
        val color = ARGB.colorFromFloat(a, r, g, b)

        fun v(x: Float, y: Float, z: Float) {
            buffer.addVertex(pose, x, y, z).setColor(color)
        }

        fun quad(a: Triple<Float,Float,Float>, b: Triple<Float,Float,Float>, c: Triple<Float,Float,Float>, d: Triple<Float,Float,Float>) {
            v(a.first, a.second, a.third); v(b.first, b.second, b.third)
            v(c.first, c.second, c.third); v(d.first, d.second, d.third)
            // opposite winding
            v(a.first, a.second, a.third); v(d.first, d.second, d.third)
            v(c.first, c.second, c.third); v(b.first, b.second, b.third)
        }

        // Each face with both windings so it's visible from both sides
        val b1 = Triple(x1, y1, z1); val b2 = Triple(x2, y1, z1)
        val b3 = Triple(x2, y1, z2); val b4 = Triple(x1, y1, z2)
        val t1 = Triple(x1, y2, z1); val t2 = Triple(x2, y2, z1)
        val t3 = Triple(x2, y2, z2); val t4 = Triple(x1, y2, z2)

        quad(b1, b2, b3, b4) // bottom
        quad(t1, t4, t3, t2) // top
        quad(b4, b3, t3, t4) // front (+z)
        quad(b1, t1, t2, b2) // back (-z)
        quad(b1, b4, t4, t1) // left (-x)
        quad(b2, t2, t3, b3) // right (+x)
    }
}
