package mods.eln.misc

import kotlin.math.abs
import kotlin.math.max

/**
 * The last minute of a power, one sample every [period] seconds, for a little graph in Jade made of block characters.
 * It is sampled on the slow tick and costs a few numbers.
 */
class PowerHistory(private val size: Int = 30, private val period: Double = 2.0) {
    private val values = DoubleArray(size)
    private var count = 0
    private var timer = 0.0

    fun step(dt: Double, value: Double) {
        timer += dt
        if (timer < period) return
        timer = 0.0
        System.arraycopy(values, 1, values, 0, size - 1)
        values[size - 1] = abs(value)
        if (count < size) count++
    }

    /** The graph, oldest first, scaled to its own largest value; empty until it has a few samples. */
    fun graph(): String {
        if (count < 3) return ""
        val shown = values.copyOfRange(size - count, size)
        val top = max(shown.max(), 1e-9)
        return shown.joinToString("") { BARS[((it / top) * (BARS.length - 1)).toInt().coerceIn(0, BARS.length - 1)].toString() }
    }

    /** Adds the graph to Jade's [info], with the largest value of the minute. */
    fun addTo(info: MutableMap<String, String>, label: String) {
        val g = graph()
        if (g.isEmpty()) return
        info[label] = "§b$g§r " + Utils.plotPower("", values.max()).trim()
    }

    companion object {
        private const val BARS = "▁▂▃▄▅▆▇█"
    }
}
