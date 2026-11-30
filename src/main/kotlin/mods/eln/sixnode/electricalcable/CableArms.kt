package mods.eln.sixnode.electricalcable

import mods.eln.cable.CableRender
import mods.eln.cable.CableRenderTypeMethodType
import mods.eln.misc.LRDU
import mods.eln.node.six.SixNodeElementRender

/**
 * Where the arms of a cable drawn from a model reach (power conduits, busways): the model's parts are made along +z
 * from the middle of the block, and turned onto each side.
 */
object CableArms {
    /** Turns about x taking an arm along +z (Right) to each side, by LRDU index: Left -z, Right +z, Down -y, Up +y. */
    val ANGLE = floatArrayOf(180f, 0f, 90f, -90f)

    /**
     * How far the arm on each side reaches from the middle (by LRDU index), 0 for none: to the edge of the block, then
     * in or out by what joins there, as CableRender.drawCable draws a cable.
     */
    fun lengths(render: SixNodeElementRender): FloatArray {
        val type = CableRender.connectionType(render, render.side)
        val arms = FloatArray(4)
        for (lrdu in LRDU.values()) {
            if (!render.connectedSide[lrdu]) continue
            val i = lrdu.toInt()
            var end = 0.5f
            when (type.method[i]) {
                CableRenderTypeMethodType.Internal -> end -= type.endAt[i] / 16f
                CableRenderTypeMethodType.Etend -> end += type.endAt[i] / 16f
                else -> {}
            }
            arms[i] = end
        }
        return arms
    }

    /** True for a straight run: arms on two opposite sides and none on the others. */
    fun straight(arms: FloatArray): Boolean {
        val l = arms[LRDU.Left.toInt()] > 0f
        val r = arms[LRDU.Right.toInt()] > 0f
        val d = arms[LRDU.Down.toInt()] > 0f
        val u = arms[LRDU.Up.toInt()] > 0f
        return (l && r && !d && !u) || (d && u && !l && !r)
    }
}
