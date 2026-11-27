package mods.eln.misc

import mods.eln.compat.*

import mods.eln.sim.IProcess
import net.minecraft.nbt.CompoundTag
import kotlin.math.pow

class WindProcess : IProcess, INBTTReady {
    var windHit = 5.0
    var windTarget = 5.0
    var windVariation = 0.0
    var windTargetNoose = 0.0
    var windTargetFiltered = RcInterpolator(60f)
    /** Where the wind blows towards, in degrees (0 towards +x, 90 towards +z); it wanders over the day. */
    var heading = 225.0
    private var headingRate = 0.0

    override fun process(time: Double) {
        val varF = 0.01
        windHit += windVariation * time
        windVariation += (target - windHit) * varF * time + (Math.random() * 2 - 1) * 0.1 * time
        windVariation *= 1 - 0.01 * time
        if (Math.random() < time / 1200) {
            newWindTarget()
        }
        if (Math.random() < time / 120) {
            windTargetNoose = (Math.random() * 2 - 1) * 1.2
        }
        windTargetFiltered.target = windTarget.toFloat()
        windTargetFiltered.step(time.toFloat())
        // A slow random walk: a few degrees a minute, now and then a turn.
        headingRate += (Math.random() * 2 - 1) * 0.15 * time
        headingRate = (headingRate * (1 - 0.02 * time)).coerceIn(-1.5, 1.5)
        heading = ((heading + headingRate * time) % 360 + 360) % 360
    }

    fun newWindTarget() {
        val next = (Math.random().pow(3.0) * 20).toFloat()
        windTarget += (next - windTarget) * 0.7
    }

    val target: Double
        get() = windTargetNoose + windTargetFiltered.get()
    val targetNotFiltered: Double
        get() = windTargetNoose + windTargetFiltered.target

    fun getWind(y: Int): Double {
        return y.toDouble().coerceIn(windHit * y / 100.0, 100.0)
    }

    override fun readFromNBT(nbt: CompoundTag, str: String) {
        windHit = nbt.getDouble(str + "windHit")
        windTarget = nbt.getDouble(str + "windTarget")
        windVariation = nbt.getDouble(str + "windVariation")
        if (nbt.contains(str + "windHeading")) heading = nbt.getDouble(str + "windHeading")
        // NOTE: Please leave this for backwards compatibility
        if (nbt.contains(str + "windTargetFiltred")) {
            windTargetFiltered.setValue(nbt.getFloat(str + "windTargetFiltred"))
        } else {
            windTargetFiltered.setValue(nbt.getFloat(str + "windTargetFiltered"))
        }
    }

    override fun writeToNBT(nbt: CompoundTag, str: String) {
        nbt.putDouble(str + "windHit", windHit)
        nbt.putDouble(str + "windTarget", windTarget)
        nbt.putDouble(str + "windVariation", windVariation)
        nbt.putDouble(str + "windHeading", heading)
        nbt.putFloat(str + "windTargetFiltered", windTargetFiltered.get())
    }
}
