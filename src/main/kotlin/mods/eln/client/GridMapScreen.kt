package mods.eln.client

import mods.eln.i18n.I18N.tr
import mods.eln.item.GridMap
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import kotlin.math.abs
import kotlin.math.max

/** The grid map: a top view of the grid around the player, north up. Hover a part to see its name. */
class GridMapScreen(private val map: GridMap.Map) : Screen(Component.literal("Grid map")) {
    private var scale = 1.0
    private var cx = 0
    private var cy = 0
    private var left = 0
    private var top = 0
    private var size = 0

    override fun init() {
        super.init()
        size = minOf(width - 40, height - 64)
        // Shrink the map until the legend fits below it.
        while (size > 60 && top0 + size + 6 + legendRows(size) * 11 > height - 4) size -= 4
        left = (width - size) / 2
        top = top0
        cx = left + size / 2
        cy = top + size / 2
        // Fit everything, with the player in the middle.
        var reach = 32
        for (p in map.points) reach = max(reach, max(abs(p.x - map.px), abs(p.z - map.pz)))
        scale = (size / 2 - 8).toDouble() / reach
    }

    private val top0 = 30

    private fun legend() = listOf(
        GridMap.Kind.TOWER to tr("Transmission tower"), GridMap.Kind.POLE to tr("Utility pole"),
        GridMap.Kind.SUBSTATION to tr("Substation"), GridMap.Kind.RECLOSER to tr("Recloser"), GridMap.Kind.CUTOUT to tr("Fuse cutout"),
        GridMap.Kind.INDICATOR to tr("Fault indicator")
    )

    /** How many rows the legend takes under a map this wide. */
    private fun legendRows(size: Int): Int {
        var rows = 1
        var x = 0
        for ((_, label) in legend()) {
            if (x > 0 && x + font.width(label) + 8 > size) {
                rows++
                x = 0
            }
            x += font.width(label) + 18
        }
        return rows
    }

    private fun sx(x: Int) = cx + ((x - map.px) * scale).toInt()
    private fun sy(z: Int) = cy + ((z - map.pz) * scale).toInt()

    private fun colour(kind: GridMap.Kind): Int = when (kind) {
        GridMap.Kind.TOWER -> 0xFFDC2626.toInt()
        GridMap.Kind.POLE -> 0xFF2563EB.toInt()
        GridMap.Kind.SUBSTATION -> 0xFF9333EA.toInt()
        GridMap.Kind.RECLOSER -> 0xFFF97316.toInt()
        GridMap.Kind.CUTOUT -> 0xFFEAB308.toInt()
        GridMap.Kind.OTHER -> 0xFF64748B.toInt()
        GridMap.Kind.INDICATOR -> 0xFFE2E8F0.toInt()
    }

    /** A line of little squares: GuiGraphics has no lines. */
    private fun line(g: GuiGraphics, x0: Int, y0: Int, x1: Int, y1: Int, c: Int) {
        val steps = max(abs(x1 - x0), abs(y1 - y0)).coerceAtLeast(1)
        for (i in 0..steps) {
            val x = x0 + (x1 - x0) * i / steps
            val y = y0 + (y1 - y0) * i / steps
            g.fill(x, y, x + 1, y + 1, c)
        }
    }

    override fun render(g: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.render(g, mouseX, mouseY, partialTick)
        g.fill(left - 2, top - 2, left + size + 2, top + size + 2, 0xFF475569.toInt())
        g.fill(left, top, left + size, top + size, 0xFF0F172A.toInt())
        g.drawCenteredString(font, tr("Grid map (north up, %1$ blocks around you)", GridMap.RANGE), width / 2, 10, 0xFFFFFF)
        for (l in map.links) {
            val a = map.points[l[0]]
            val b = map.points[l[1]]
            line(g, sx(a.x), sy(a.z), sx(b.x), sy(b.z), 0xFF94A3B8.toInt())
        }
        val blink = System.currentTimeMillis() / 400 % 2 == 0L
        var hover: GridMap.Point? = null
        for (p in map.points) {
            val x = sx(p.x)
            val y = sy(p.z)
            val r = if (p.kind == GridMap.Kind.SUBSTATION) 4 else 2
            if (p.alarm && blink) g.fill(x - r - 2, y - r - 2, x + r + 3, y + r + 3, 0xFFFF0000.toInt())
            g.fill(x - r, y - r, x + r + 1, y + r + 1, colour(p.kind))
            if (abs(mouseX - x) <= r + 1 && abs(mouseY - y) <= r + 1) hover = p
        }
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF.toInt())
        // The legend.
        var y = top + size + 6
        var x = left
        for ((k, label) in legend()) {
            if (x > left && x + font.width(label) + 8 > left + size) {
                x = left
                y += 11
            }
            g.fill(x, y + 2, x + 5, y + 7, colour(k))
            g.drawString(font, label, x + 8, y, 0xDDDDDD)
            x += font.width(label) + 18
        }
        hover?.let {
            g.renderTooltip(font, listOf(Component.literal(it.name), Component.literal("${it.x}, ${it.z}" + if (!it.alarm) "" else "  " +
                if (it.kind == GridMap.Kind.INDICATOR) tr("a fault passed it") else tr("tripped"))),
                java.util.Optional.empty(), mouseX, mouseY)
        }
    }

    override fun isPauseScreen() = false
}
