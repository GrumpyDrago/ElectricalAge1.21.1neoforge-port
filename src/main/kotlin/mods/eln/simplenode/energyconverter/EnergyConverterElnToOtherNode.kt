package mods.eln.simplenode.energyconverter

import mods.eln.compat.*

import mods.eln.Eln
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.node.simple.SimpleNode
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.IProcess
import mods.eln.sim.ThermalLoad
import mods.eln.sim.mna.misc.MnaConst
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sim.nbt.NbtResistor
import net.minecraft.server.level.ServerPlayer
import net.minecraft.nbt.CompoundTag
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.min

/**
 * How much an energy exporter draws: what the machines it feeds take (AE2 and Refined Storage networks, anything with
 * Forge Energy), followed within half a second, plus what refills its small buffer, never above its limit. With
 * nothing taking energy it draws nothing, so it is a load like any machine of the mod.
 */
object FeExportControl {
    /** The time over which it follows the demand, and in which it refills its buffer, in seconds. */
    const val FOLLOW_TIME = 0.5

    /** The demand, eased towards [taken] (W, over [dt]). */
    fun demand(previous: Double, taken: Double, dt: Double) = previous + (taken - previous) * min(1.0, dt / FOLLOW_TIME)

    /** The buffer it keeps: half a second of the demand, at least of 500 W, and at most a second of its limit. */
    fun bufferTarget(demand: Double, limit: Double) = min(max(demand, 500.0) * FOLLOW_TIME, limit)

    /** The power to draw. */
    fun power(demand: Double, buffer: Double, limit: Double): Double {
        val refill = max(0.0, bufferTarget(demand, limit) - buffer) / FOLLOW_TIME
        return (demand + refill).coerceIn(0.0, limit)
    }
}

class EnergyConverterElnToOtherNode : SimpleNode() {
    var load = NbtElectricalLoad("load")
    var powerInResistor = NbtResistor("powerInResistor", load, null)
    var electricalProcess = ElectricalProcess()
    var energyBuffer = 0.0
    var energyBufferMax = 0.0
    var inStdVoltage = 0.0
    /** The most any exporter may draw (the config's limit). */
    var inPowerMax = 0.0
    /** The most this one may draw, set in its screen. */
    var powerLimit = Eln.instance.energyExporterDefaultLimit
    /** What its machines take, in W, followed over half a second. */
    var demand = 0.0
        private set
    /** The energy taken since the last look, in J. */
    private var taken = 0.0
    /** What the machines beside it are, for its screen (set by the block entity). */
    var feeding = ""
    private var publishTimer = 0.0

    val limit get() = min(powerLimit, inPowerMax).coerceAtLeast(0.0)
    val drawPower get() = powerInResistor.power.let { if (it.isFinite()) it else 0.0 }

    init {
        powerInResistor.resistance = MnaConst.highImpedance
    }

    /** The mod's power comes in on its front alone, the face towards whoever placed it; the FE goes out of its back. */
    override fun getSideConnectionMask(side: Direction, lrdu: LRDU): Int {
        return if (side == front) maskElectricalPower else 0
    }

    override fun getThermalLoad(side: Direction, lrdu: LRDU, mask: Int): ThermalLoad? {
        return null
    }

    override fun getElectricalLoad(side: Direction, lrdu: LRDU, mask: Int): ElectricalLoad {
        return load
    }

    override fun initialize() {
        electricalLoadList.add(load)
        electricalComponentList.add(powerInResistor)
        electricalProcessList.add(electricalProcess)
        Eln.applySmallRs(load)
        load.setAsPrivate()
        val descriptor = getDescriptor() as? EnergyConverterElnToOtherDescriptor ?: return
        descriptor.applyTo(this)
        connect()
    }

    inner class ElectricalProcess : IProcess {
        var timeout = 0.0
        var elapsed = 0.0
        override fun process(time: Double) {
            energyBuffer = min(energyBuffer + drawPower * time, energyBufferMax)
            timeout -= time
            elapsed += time
            if (timeout < 0) {
                timeout = LOOK_PERIOD
                demand = FeExportControl.demand(demand, taken / elapsed, elapsed)
                taken = 0.0
                elapsed = 0.0
                val power = FeExportControl.power(demand, energyBuffer, limit)
                val u = load.voltage
                powerInResistor.resistance = if (power > 1 && u > 1) max(Eln.getSmallRs(), u * u / power) else MnaConst.highImpedance
            }
            publishTimer += time
            if (publishTimer > 1.0) {
                publishTimer = 0.0
                needPublish()
            }
        }
    }

    /**
     * @param conversionRatio Conversion Ratio (Input mod conversion ratio here)
     * @return energy buffer in that mod unit (Units are RF/EU/OC, etc.)
     */
    fun availableEnergyInModUnits(conversionRatio: Double): Double {
        return energyBuffer * conversionRatio
    }

    /**
     * @param otherModEnergy Energy from other mod (RF/EU/OC, etc.) to draw
     * @param conversionRatio Conversion Ratio (Input mod conversion ratio here)
     * @return Watts drawn from the energy buffer
     */
    fun drawEnergy(otherModEnergy: Double, conversionRatio: Double): Double {
        val drawEnergy = otherModEnergy / conversionRatio
        energyBuffer -= drawEnergy
        taken += drawEnergy
        return drawEnergy
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        nbt.putDouble("energyBuffer", energyBuffer)
        nbt.putDouble("powerLimit", powerLimit)
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        energyBuffer = nbt.getDouble("energyBuffer")
        // Exporters from before the limit chose a resistance; they start at the default limit.
        if (nbt.contains("powerLimit")) powerLimit = nbt.getDouble("powerLimit")
    }

    override fun hasGui(side: Direction): Boolean {
        return true
    }

    override fun publishSerialize(stream: DataOutputStream) {
        super.publishSerialize(stream)
        try {
            stream.writeDouble(powerLimit)
            stream.writeDouble(inPowerMax)
            stream.writeDouble(drawPower)
            stream.writeDouble(demand)
            stream.writeUTF(feeding)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream, player: ServerPlayer?) {
        try {
            when (stream.readByte()) {
                NetworkType.SET_LIMIT.id -> {
                    val watts = stream.readDouble()
                    if (watts.isFinite()) powerLimit = watts.coerceIn(0.0, inPowerMax)
                    needPublish()
                }
                else -> {}
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override val nodeUuid = "ElnToOther"

    companion object {
        /** Seconds between its looks at the demand. */
        const val LOOK_PERIOD = 0.05

        @JvmStatic
        fun getNodeUuidStatic() = "ElnToOther"
    }
}

enum class NetworkType(val id: Byte) {
    SET_LIMIT(1)
}
