package mods.eln.transparentnode.windturbine

import mods.eln.Eln
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Wind turbines in farms: they turn (yaw) slowly into the wind, which changes direction over the day, and give less
 * while they are not facing it; and a turbine behind another, downwind, gets less wind in its wake (the Jensen wake
 * model). Each turbine looks at the others every few seconds: a handful of numbers, nothing for the simulation.
 */
object WindFarm {
    /** The turbines in loaded chunks, to find the wakes. */
    val live: MutableSet<WindTurbineElement> = ConcurrentHashMap.newKeySet()

    /** How fast a turbine turns into the wind, in degrees a second. */
    const val YAW_RATE = 4.0
    /** How fast a wake widens with distance (the Jensen wake decay constant, onshore). */
    const val WAKE_DECAY = 0.075
    /** The thrust coefficient of a rotor near its rated wind. */
    const val THRUST = 0.8
    /** How far behind a turbine its wake is still counted, in rotor diameters. */
    const val WAKE_LENGTH = 15.0

    /** Where the wind blows towards, in degrees (0 towards +x, 90 towards +z). */
    fun heading(): Double = Eln.wind?.heading ?: 0.0

    /** Where a turbine faces to face the wind: into it. */
    fun target(): Double = wrap(heading() + 180.0)

    fun wrap(a: Double): Double = ((a % 360.0) + 360.0) % 360.0

    /** The shortest turn from [from] to [to], in degrees, -180 to 180. */
    fun turn(from: Double, to: Double): Double {
        val d = wrap(to - from)
        return if (d > 180) d - 360 else d
    }

    /** How much of the wind a rotor facing [yaw] catches: the wind across it, cos of the error. */
    fun alignment(yaw: Double): Double = max(0.0, cos(Math.toRadians(turn(yaw, target()))))

    /** The radius of a turbine's rotor, in blocks. */
    fun radius(t: WindTurbineElement): Double = max(1.5, t.descriptor.rayY + 0.5)

    /** The fraction of the wind [t] gets, the wakes of the turbines upwind taken off, and how many shade it. */
    fun wake(t: WindTurbineElement): Pair<Double, Int> {
        val me = t.node?.coordinate ?: return 1.0 to 0
        val h = Math.toRadians(heading())
        val wx = cos(h)
        val wz = sin(h)
        var sum = 0.0
        var count = 0
        for (u in live) {
            if (u === t) continue
            val c = u.node?.coordinate ?: continue
            if (c.dimension != me.dimension) continue
            val r = radius(u)
            val dx = (me.x - c.x).toDouble()
            val dz = (me.z - c.z).toDouble()
            // Downwind distance, and how far off the wake's axis.
            val x = dx * wx + dz * wz
            if (x <= 0.5 || x > WAKE_LENGTH * 2 * r) continue
            val lateral = abs(-dx * wz + dz * wx)
            val vertical = abs((me.y + t.descriptor.offY) - (c.y + u.descriptor.offY)).toDouble()
            val wakeRadius = r + WAKE_DECAY * x
            if (hypot(lateral, vertical) > wakeRadius + radius(t) * 0.5) continue
            val deficit = (1 - sqrt(1 - THRUST)) * (r / wakeRadius) * (r / wakeRadius)
            sum += deficit * deficit
            count++
        }
        return (1 - sqrt(sum)).coerceIn(0.0, 1.0) to count
    }

    /** A compass name for the direction the wind comes from. */
    fun fromName(): String {
        val from = wrap(heading() + 180.0)
        // 0 is east (+x), 90 south (+z).
        val names = arrayOf("E", "SE", "S", "SW", "W", "NW", "N", "NE")
        return names[(((from + 22.5) % 360) / 45).toInt() % 8]
    }
}
