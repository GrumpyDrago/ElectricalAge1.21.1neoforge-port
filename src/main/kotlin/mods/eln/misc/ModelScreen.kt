package mods.eln.misc

import mods.eln.compat.client.GL11
import net.minecraft.client.Minecraft

/**
 * A display on a model that code writes on: a flat rectangle in the model's frame, facing -x (seen from -x, up is +y
 * and right is +z) or +x (up +y, right -z). The machines' screens are dark in their textures, with their corners in
 * the model's .txt (screenX, screenY0/Y1, screenZ0/Z1 on the part 'screen'); [fromObj] reads them.
 *
 * [draw] fills it with rows, top to bottom: lines of text, shrunk to fit its width, and bars. It glows, as a lit
 * display does. Client side only.
 */
class ModelScreen(
    val x: Float, val y0: Float, val y1: Float, val z0: Float, val z1: Float,
    /** -1 when it faces -x, +1 when it faces +x. */
    val facing: Int = -1
) {
    /** A row: [text] in [colour], or, with [bar] from 0 to 1, a bar that full in [colour]. */
    class Row(val text: String, val colour: Int = GREEN, val bar: Float = -1f, val centred: Boolean = false)

    fun draw(rows: List<Row>, slots: Int = rows.size) {
        if (rows.isEmpty()) return
        val width = z1 - z0
        val height = y1 - y0
        val margin = minOf(width, height) * 0.07f
        val rowHeight = (height - 2 * margin) / slots
        // Font pixels: a line is 9 high, with one between lines.
        val scale = rowHeight / 10f
        val font = Minecraft.getInstance().font
        GL11.glPushMatrix()
        // To the top left corner as it is seen, a little in front of the face, then x right, y up, z out of it.
        if (facing < 0) {
            GL11.glTranslatef(x - OFFSET, y1, z0)
            GL11.glRotatef(-90f, 0f, 1f, 0f)
        } else {
            GL11.glTranslatef(x + OFFSET, y1, z1)
            GL11.glRotatef(90f, 0f, 1f, 0f)
        }
        UtilsClient.disableLight()
        for ((k, row) in rows.withIndex()) {
            if (k >= slots) break
            val top = -(margin + k * rowHeight)
            if (row.bar >= 0f) {
                bar(margin, top - rowHeight * 0.2f, width - margin, top - rowHeight * 0.8f, row.bar.coerceIn(0f, 1f), row.colour)
                continue
            }
            if (row.text.isEmpty()) continue
            val room = (width - 2 * margin) / scale
            val textWidth = font.width(row.text).toFloat()
            val fit = if (textWidth > room) room / textWidth else 1f
            val left = if (row.centred) margin + (room - textWidth * fit) * scale / 2 else margin
            GL11.glPushMatrix()
            // Centred in its row, whatever it was shrunk to.
            GL11.glTranslatef(left, top - (rowHeight - 8f * scale * fit) / 2, 0f)
            GL11.glScalef(scale * fit, -scale * fit, scale * fit)
            GL11.drawString(row.text, 0f, 0f, row.colour, false)
            GL11.glPopMatrix()
        }
        UtilsClient.enableLight()
        GL11.glPopMatrix()
    }

    /** A bar from (xa, ya) to (xb, yb) in the screen's frame: dim, then lit to [fill]. */
    private fun bar(xa: Float, ya: Float, xb: Float, yb: Float, fill: Float, colour: Int) {
        GL11.glDisable(GL11.GL_TEXTURE_2D)
        UtilsClient.disableCulling()
        fun quad(x0: Float, x1: Float, z: Float, c: Int, k: Float) {
            GL11.glColor4f((c shr 16 and 0xFF) / 255f * k, (c shr 8 and 0xFF) / 255f * k, (c and 0xFF) / 255f * k, 1f)
            GL11.glBegin(GL11.GL_QUADS)
            GL11.glVertex3f(x0, yb, z)
            GL11.glVertex3f(x1, yb, z)
            GL11.glVertex3f(x1, ya, z)
            GL11.glVertex3f(x0, ya, z)
            GL11.glEnd()
        }
        quad(xa, xb, 0f, colour, 0.25f)
        if (fill > 0f) quad(xa, xa + (xb - xa) * fill, 0.0008f, colour, 1f)
        GL11.glColor4f(1f, 1f, 1f, 1f)
        UtilsClient.enableCulling()
        GL11.glEnable(GL11.GL_TEXTURE_2D)
    }

    companion object {
        /** How far in front of the face it draws, so it is not lost in it. */
        const val OFFSET = 0.003f
        const val GREEN = 0x8CF08C
        const val AMBER = 0xFFB030
        const val RED = 0xFF5040
        const val BLUE = 0x60B0FF
        const val WHITE = 0xE8F0E8
        const val DIM = 0x5A8A5A

        /** The screen of [obj]'s part 'screen', from its .txt; null when it has none. */
        fun fromObj(obj: Obj3D?): ModelScreen? {
            val part = obj?.getPart("screen") ?: return null
            val y0 = part.getFloat("screenY0")
            val y1 = part.getFloat("screenY1")
            if (y1 <= y0) return null
            return ModelScreen(part.getFloat("screenX"), y0, y1, part.getFloat("screenZ0"), part.getFloat("screenZ1"))
        }

        /** A power for a small display: 1.2 kW, 850 W. */
        fun power(watts: Double) = Utils.plotValue(watts, "W").trim()

        fun percent(fraction: Double) = String.format("%.0f%%", fraction * 100)
    }
}
