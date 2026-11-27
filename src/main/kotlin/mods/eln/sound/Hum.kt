package mods.eln.sound

/**
 * The hum of transformers and substations: a faint one as soon as they are energised (the core magnetising), louder
 * and a little higher with their load, as the windings buzz.
 */
object Hum {
    /** The volume, from [idle] when energised with no load to [full] at full [load] (a fraction of its rating). */
    fun volume(energised: Boolean, load: Float, idle: Float = 0.06f, full: Float = 0.75f): Float =
        if (!energised) 0f else idle + (full - idle) * load.coerceIn(0f, 1.2f)

    fun pitch(load: Float, base: Float = 0.95f): Float = base + 0.12f * load.coerceIn(0f, 1.2f)
}
