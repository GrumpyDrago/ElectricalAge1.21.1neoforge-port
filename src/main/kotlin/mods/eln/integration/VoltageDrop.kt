package mods.eln.integration

import mods.eln.i18n.I18N.tr
import mods.eln.misc.Utils
import mods.eln.sim.ElectricalLoad
import kotlin.math.abs

/**
 * The voltage drop along a cable, for Jade: how far below its system voltage the line is here, and how much each block
 * of this cable loses at its current. Real installations keep the drop under about 5 %; more means a longer run than
 * the cable is made for, or one too thin.
 */
object VoltageDrop {
    /** The voltages of the mod's systems: what a line is meant to be at. */
    private val TIERS = doubleArrayOf(50.0, 200.0, 800.0, 3200.0, 12800.0, 51200.0)
    /** The drop from which Jade warns. */
    const val WARN = 0.05

    /** The system a line at [voltage] belongs to: the tier it is within -30 % to +15 % of; 0 if none. */
    fun systemVoltage(voltage: Double): Double {
        val v = abs(voltage)
        return TIERS.firstOrNull { v >= it * 0.7 && v <= it * 1.15 } ?: 0.0
    }

    /** Adds the drop of a cable whose [load] has a series resistance of [rs] per half block. */
    @JvmStatic
    fun addTo(info: MutableMap<String, String>, load: ElectricalLoad, rs: Double) {
        val v = load.voltage
        val system = systemVoltage(v)
        val current = load.current
        if (system <= 0 || current < 0.01) return
        val drop = (system - abs(v)) / system
        val perBlock = current * rs * 2
        val line = tr("%1$ below %2$, %3$ a block", Utils.plotPercent("", drop.coerceAtLeast(0.0)).trim(),
            Utils.plotVolt("", system).trim(), Utils.plotVolt("", perBlock).trim())
        info[tr("Voltage drop")] = if (drop > WARN) "§6$line" else line
        if (drop > WARN) info[tr("Too much drop")] = tr("A shorter run, a thicker cable or a higher voltage would lose less")
    }
}
