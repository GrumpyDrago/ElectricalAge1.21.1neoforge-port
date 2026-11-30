package mods.eln.transparentnode.battery

import mods.eln.compat.*

import mods.eln.Eln
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.Utils
import mods.eln.node.NodeBase
import mods.eln.node.NodePeriodicPublishProcess
import mods.eln.node.transparent.TransparentNode
import mods.eln.node.transparent.TransparentNodeDescriptor
import mods.eln.node.transparent.TransparentNodeElement
import mods.eln.node.transparent.TransparentNodeElementInventory
import mods.eln.sixnode.protection.BatteryManagementDescriptor
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.ThermalLoad
import mods.eln.sim.mna.component.Resistor
import mods.eln.sim.mna.component.VoltageSource
import mods.eln.sim.mna.misc.MnaConst
import mods.eln.sim.nbt.NbtBatteryProcess
import mods.eln.sim.nbt.NbtBatterySlowProcess
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sim.nbt.NbtThermalLoad
import mods.eln.sim.process.destruct.ThermalLoadWatchDog
import mods.eln.sim.IProcess
import mods.eln.sim.process.destruct.IDestructible
import mods.eln.sound.SoundCommand
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import mods.eln.sim.process.heater.ElectricalLoadHeatThermalLoad
import net.minecraft.world.entity.player.Player
import net.minecraft.nbt.CompoundTag
import java.io.DataOutputStream
import java.io.IOException
import java.util.*

/**
 * The cells of a battery, in the simulation. A voltage source like any other, but machines that charge batteries
 * (generator sets) look for one on their circuit, to tell a battery from another generator or the grid.
 */
class BatteryCellSource(name: String, a: mods.eln.sim.mna.state.State, b: mods.eln.sim.mna.state.State) : VoltageSource(name, a, b) {
    /** The battery these cells are, for what reads a bank's charge (the shunt monitor). */
    var battery: mods.eln.sim.BatteryProcess? = null

    /** The current the battery is rated for, which chargers keep to: past it, it wears with the square of the current. */
    var ratedCurrent = 0.0

    companion object {
        /** Whether a battery's cells are on the circuit of [state], or on one joined to it, within a few hops. */
        fun onCircuitOf(state: mods.eln.sim.mna.state.State): Boolean = cellsOnCircuitOf(state, 1).isNotEmpty()

        /** The batteries' cells on the circuit of [state] or joined to it, up to [most]. */
        fun cellsOnCircuitOf(state: mods.eln.sim.mna.state.State, most: Int = 256): List<BatteryCellSource> {
            val first = state.subSystem ?: return emptyList()
            val found = ArrayList<BatteryCellSource>()
            val seen = HashSet<mods.eln.sim.mna.SubSystem>()
            val queue = ArrayDeque<mods.eln.sim.mna.SubSystem>()
            queue.add(first)
            while (queue.isNotEmpty() && seen.size < SEARCH_LIMIT) {
                val s = queue.removeFirst()
                if (!seen.add(s)) continue
                for (c in s.component) if (c is BatteryCellSource) {
                    found.add(c)
                    if (found.size >= most) return found
                }
                queue.addAll(s.interSystemConnectivity)
            }
            return found
        }

        /** What the batteries on the circuit of [state] are rated for together, in A; 0 for none. */
        fun ratedCurrentOnCircuitOf(state: mods.eln.sim.mna.state.State): Double =
            cellsOnCircuitOf(state).sumOf { it.ratedCurrent }

        /** Circuits looked through at most: a battery further than that is not on this line. */
        const val SEARCH_LIMIT = 16
    }
}

class BatteryElement(transparentNode: TransparentNode, descriptor: TransparentNodeDescriptor) : TransparentNodeElement(transparentNode, descriptor),
    mods.eln.node.ComputerControllable, mods.eln.integration.OffReason {
    override fun offReason(): String? = when {
        vented -> tr("vented: cool it with a water bucket")
        bmsOpen -> if (batteryProcess.charge < 0.5) tr("flat, cut off by its BMS") else tr("full, cut off by its BMS")
        batteryProcess.charge < 0.02 -> tr("flat")
        else -> null
    }

    override fun computerValues(): Map<String, Any?> {
        val ambient = try { getAmbientTemperatureCelsius() } catch (_: IllegalStateException) { 20.0 }
        return linkedMapOf(
            "charge" to batteryProcess.charge,
            "life" to batteryProcess.life,
            "voltage" to batteryProcess.u,
            "current" to batteryProcess.dischargeCurrent,
            "power" to batteryProcess.u * batteryProcess.dischargeCurrent,
            "energy" to batteryProcess.energy,
            "temperature" to thermalLoad.temperatureCelsius + ambient,
            "temperatureLimit" to descriptor.thermalWarmLimit,
            "vented" to vented,
            "bms" to hasBms,
            "bmsOpen" to bmsOpen,
            "chemistry" to descriptor.chemistry?.name?.lowercase()
        )
    }

    override var descriptor: BatteryDescriptor = descriptor as BatteryDescriptor
    var positiveLoad = NbtElectricalLoad("positiveLoad")
    var negativeLoad = NbtElectricalLoad("negativeLoad")
    var voltageSource: VoltageSource = BatteryCellSource("volSrc", positiveLoad, negativeLoad)
    var thermalLoad = NbtThermalLoad("thermalLoad")
    var negativeETProcess = ElectricalLoadHeatThermalLoad(negativeLoad, thermalLoad)
    var thermalWatchdog = ambientAwareThermalWatchdog(ThermalLoadWatchDog(thermalLoad))
    var batteryProcess = NbtBatteryProcess(positiveLoad, negativeLoad, this.descriptor.UfCharge, 0.0, voltageSource, thermalLoad)
        .also {
            (voltageSource as? BatteryCellSource)?.battery = it
            (voltageSource as? BatteryCellSource)?.ratedCurrent = this.descriptor.electricalStdI
        }
    var dischargeResistor = Resistor(positiveLoad, negativeLoad)
    var batterySlowProcess = NbtBatterySlowProcess(node!!, batteryProcess, thermalLoad).also { it.onDestroy = { vent() } }
    val chemistryProcess = this.descriptor.chemistry?.let { BatteryChemistryProcess(this, it) }
    var fromItemStack = false
    var fromItemstackCharge = 0.0
    var fromItemstackLife = 0.0
    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? {
        if (lrdu != LRDU.Down) return null
        if (side == front.left()) return positiveLoad
        return if (side == front.right()) negativeLoad else null
    }

    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? {
        if (lrdu != LRDU.Down) return null
        if (side == front.left()) return thermalLoad
        return if (side == front.right()) thermalLoad else null
    }

    override fun getConnectionMask(side: Direction, lrdu: LRDU): Int {
        if (lrdu != LRDU.Down) return 0
        if (side == front.left()) return NodeBase.maskElectricalPower
        return if (side == front.right()) NodeBase.maskElectricalPower else 0
    }

    override fun multiMeterString(side: Direction): String {
        var str = ""
        str += Utils.plotVolt("Ubat:", batteryProcess.u)
        str += Utils.plotAmpere("I:", batteryProcess.dischargeCurrent)
        str += Utils.plotPercent("Charge:", batteryProcess.charge)
        // batteryProcess.life is a percentage from 1.0 to 0.0.
        str += Utils.plotPercentFine("Life:", batteryProcess.life)
        return str
    }

    override fun thermoMeterString(side: Direction): String {
        return plotAmbientCelsius("Tbat:", thermalLoad.temperatureCelsius)
    }

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            stream.writeFloat((batteryProcess.u * batteryProcess.dischargeCurrent).toFloat())
            stream.writeFloat(batteryProcess.energy.toFloat())
            stream.writeShort((batteryProcess.life * 1000).toInt())
            node!!.lrduCubeMask.getTranslate(Direction.YN).serialize(stream)
            stream.writeBoolean(vented)
            stream.writeByte((heatLevel() * 255).toInt().coerceIn(0, 255))
            stream.writeBoolean(hasBms)
            stream.writeBoolean(bmsOpen)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun initialize() {
        descriptor.applyTo(batteryProcess)
        descriptor.applyTo(thermalLoad)
        baseThermalRp = thermalLoad.Rp
        applyCooling()
        descriptor.applyTo(dischargeResistor)
        descriptor.applyTo(batterySlowProcess)
        applyConnection()
        dischargeResistor.resistance = MnaConst.highImpedance
        if (fromItemStack) {
            batteryProcess.life = fromItemstackLife
            batteryProcess.charge = fromItemstackCharge
            fromItemStack = false
        }
        // The life oriented batteries never wear out. Until this was fixed they aged like the others: give the
        // ones in older worlds back their life, keeping their charge.
        if (!descriptor.lifeEnable && batteryProcess.life < 1.0) {
            val charge = batteryProcess.charge
            batteryProcess.life = 1.0
            batteryProcess.charge = charge
        }
        bmsAddon = hasBmsAddon()
        connect()
    }

    override fun reconnect() {
        disconnect()
        connect()
    }

    override fun onBlockActivated(player: Player, side: Direction, vx: Float, vy: Float, vz: Float): Boolean {
        if (player.mainHandItem.item != Items.WATER_BUCKET) return false
        coolWithWater()
        if (!player.abilities.instabuild) player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack(Items.BUCKET))
        return true
    }

    // ---------------------------------------------------------------- BMS

    /** The addon slot: a Battery Management System put in it manages the cells, like the one built into containers. */
    override val inventory = TransparentNodeElementInventory(if (this.descriptor.builtInBms) 0 else 1, 1, this)

    private var bmsAddon = false

    /** Managed by a BMS, built in or in its addon slot. */
    val hasBms: Boolean
        get() = descriptor.builtInBms || bmsAddon

    private fun hasBmsAddon(): Boolean {
        if (inventory.sizeInventory == 0) return false
        val stack = inventory.getStackInSlot(BatteryContainer.BMS_SLOT) ?: return false
        if (stack.isEmpty || !Eln.sixNodeItem.owns(stack.item)) return false
        return Eln.sixNodeItem.getDescriptor(stack) is BatteryManagementDescriptor
    }

    override fun inventoryChange(inventory: mods.eln.compat.IInventory?) {
        super.inventoryChange(inventory)
        bmsAddon = hasBmsAddon()
        // Taken out, it can no longer hold the cells off.
        if (!hasBms) {
            probing = 0
            bmsTimer = 0.0
            setBms(false)
        }
        needPublish()
    }

    override fun newContainer(side: Direction, player: Player) = BatteryContainer(player, inventory)

    /** Open: the BMS has cut the cells off, flat or full. */
    var bmsOpen = false
        private set
    private var bmsTimer = 0.0
    /** Steps left of a probe: the new connection takes a step or two to show in the current. */
    private var probing = 0

    /**
     * Cuts the cells off when they are flat and discharging, full and charging, or shorted. While cut off, every couple of
     * seconds it closes for a moment to see which way the current would go, and stays closed if that is the way that
     * is allowed: a charger brings a flat bank back, a load a full one.
     */
    /**
     * The BMS's charge limiter: a resistance in series that it raises while a charger pushes more than the cells are
     * rated for, so that whatever charges them (a generator, an inverter, the grid) they take no more than their
     * rated current, as they wear with its square past it. On the positive side, which the cells' heating leaves out:
     * the limiter sheds that heat itself.
     */
    var chargeLimiter = 0.0
        private set

    /** Settles the limiter, a step at a time, where the charging current is the rated one; nothing while discharging. */
    private fun limitCharge() {
        val limit = descriptor.electricalStdI * BMS_CHARGE_LIMIT
        if (limit <= 0) return
        val charging = -batteryProcess.dischargeCurrent
        val base = 2 * descriptor.electricalRs * (chemistryProcess?.appliedFactor ?: 1.0)
        val next = if (charging <= 0) 0.0
        else (chargeLimiter + (base + chargeLimiter) * (charging / limit - 1) * BMS_LIMIT_GAIN).coerceIn(0.0, BMS_LIMIT_MAX)
        // Changed only by a fair step: each change makes the simulation solve its circuit again.
        val changed = if (chargeLimiter == 0.0) next > base * 0.01 else Math.abs(next / chargeLimiter - 1) > 0.03 || next == 0.0
        if (changed && next != chargeLimiter) {
            chargeLimiter = next
            applyConnection()
        }
    }

    private fun bms(dt: Double) {
        if (!hasBms) return
        if (!bmsOpen && !vented) limitCharge()
        val current = batteryProcess.dischargeCurrent
        val charge = batteryProcess.charge
        if (probing > 0) {
            if (--probing > 0) return
            val allowed = Math.abs(current) <= descriptor.IMax &&
                ((charge <= BMS_LOW && current < 0) || (charge >= BMS_HIGH && current > 0) || (charge in BMS_LOW..BMS_HIGH))
            if (!allowed) setBms(true)
            return
        }
        if (!bmsOpen) {
            // Flat and discharging, full and charging, or a short circuit.
            if ((charge < BMS_LOW && current > 0.01) || (charge > BMS_HIGH && current < -0.01) || Math.abs(current) > descriptor.IMax) setBms(true)
        } else {
            bmsTimer += dt
            if (bmsTimer >= 2.0) {
                bmsTimer = 0.0
                probing = 4
                setBms(false)
            }
        }
    }

    private fun setBms(open: Boolean) {
        if (open == bmsOpen) return
        bmsOpen = open
        applyConnection()
        needPublish()
    }

    // ---------------------------------------------------------------- Cooling

    private var baseThermalRp = 0.0
    private var coolingTimer = 0.0

    /** How many times faster than in air the battery sheds its heat. */
    var cooling = 1.0
        private set

    /**
     * Water next to a battery carries its heat away several times faster than air, and ice faster still: a battery
     * bank in a pool, or packed with ice, can be worked harder before it vents.
     */
    fun applyCooling() {
        if (baseThermalRp <= 0) return
        val c = node?.coordinate ?: return
        if (!c.worldExist) return
        val level = c.world()
        var factor = descriptor.builtInCooling
        for (d in net.minecraft.core.Direction.entries) {
            val pos = net.minecraft.core.BlockPos(c.x, c.y, c.z).relative(d)
            if (!level.isLoaded(pos)) continue
            val state = level.getBlockState(pos)
            factor += when {
                state.`is`(net.minecraft.world.level.block.Blocks.BLUE_ICE) -> COOLING_BLUE_ICE
                state.`is`(net.minecraft.world.level.block.Blocks.PACKED_ICE) -> COOLING_ICE * 1.5
                state.`is`(net.minecraft.world.level.block.Blocks.ICE) -> COOLING_ICE
                state.fluidState.`is`(net.minecraft.tags.FluidTags.WATER) -> COOLING_WATER
                else -> 0.0
            }
        }
        if (factor != cooling) {
            cooling = factor
            thermalLoad.Rp = baseThermalRp / factor
        }
    }

    // ---------------------------------------------------------------- Venting

    /**
     * Overheated, overcharged or reversed, a battery vents instead of exploding: its safety vent opens and it cuts
     * itself off, glowing red and smoking, and loses some of its life. It stays off until it is cooled with a bucket
     * of water, or broken and replaced. (Explosions of big battery banks could lag a world, and are no fun to lose a
     * base to.)
     */
    var vented = false
        private set
    private var smokeTimer = 0.0

    fun vent() {
        if (vented) return
        vented = true
        if (descriptor.lifeEnable) batteryProcess.changeLife(Math.max(0.1, batteryProcess.life * (1 - VENT_LIFE_LOSS)))
        // Venting lets out the gas of an overcharge.
        if (batteryProcess.charge > 1.0) batteryProcess.charge = 1.0
        applyConnection()
        mods.eln.node.ElnAlarms.raise(this, "vented", "Battery vented")
        play(SoundCommand("minecraft:block.fire.extinguish").mulVolume(0.8f, 0.6f).smallRange())
        needPublish()
    }

    /** Pours a bucket of water over it: it is back at the ambient temperature and, if it had vented, back on. */
    fun coolWithWater() {
        thermalLoad.temperatureCelsius = 0.0
        val wasVented = vented
        vented = false
        applyConnection()
        play(SoundCommand("minecraft:block.fire.extinguish").mulVolume(1f, 1.2f).smallRange())
        val c = node!!.coordinate
        (c.world() as? ServerLevel)?.sendParticles(ParticleTypes.CLOUD, c.x + 0.5, c.y + 0.9, c.z + 0.5,
            if (wasVented) 20 else 8, 0.3, 0.2, 0.3, 0.02)
        needPublish()
    }

    /** The serial resistance of the cells, with the effect of the cold; cut off while vented, or by its BMS. */
    fun applyConnection(coldFactor: Double = chemistryProcess?.appliedFactor ?: 1.0) {
        val r = if (vented || bmsOpen) MnaConst.highImpedance else descriptor.electricalRs * coldFactor
        positiveLoad.serialResistance = if (vented || bmsOpen || !hasBms) r else r + chargeLimiter
        negativeLoad.serialResistance = r
    }

    /** How close the cells are to their limit, from 0 (20 degrees below it) to 1 (at it). */
    fun heatLevel(): Double {
        val ambient = try { getAmbientTemperatureCelsius() } catch (_: IllegalStateException) { 20.0 }
        val celsius = thermalLoad.temperatureCelsius + ambient
        return ((celsius - (descriptor.thermalWarmLimit - 20)) / 20).coerceIn(0.0, 1.0)
    }

    private fun smoke(dt: Double) {
        smokeTimer += dt
        if (smokeTimer < 0.5) return
        smokeTimer = 0.0
        val heat = heatLevel()
        if (!vented && heat < 0.6) return
        val c = node!!.coordinate
        val level = c.world() as? ServerLevel ?: return
        if (vented) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x + 0.5, c.y + 0.9, c.z + 0.5, 3, 0.25, 0.1, 0.25, 0.01)
            if (Math.random() < 0.15) level.sendParticles(ParticleTypes.LAVA, c.x + 0.5, c.y + 0.9, c.z + 0.5, 1, 0.2, 0.0, 0.2, 0.0)
        } else {
            level.sendParticles(ParticleTypes.SMOKE, c.x + 0.5, c.y + 0.9, c.z + 0.5, 1, 0.25, 0.05, 0.25, 0.005)
        }
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        vented = nbt.getBoolean("vented")
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        nbt.putBoolean("vented", vented)
    }

    override fun hasGui(): Boolean {
        return true
    }

    override fun readItemStackNBT(nbt: CompoundTag?) {
        super.readItemStackNBT(nbt)
        fromItemstackCharge = nbt?.getDouble("charge")?: descriptor.getChargeInTag(this.descriptor.newItemStack())
        fromItemstackLife = nbt?.getDouble("life")?: descriptor.getLifeInTag(this.descriptor.newItemStack())
        fromItemStack = true
    }

    override fun getItemStackNBT(): CompoundTag {
        val nbt = CompoundTag()
        nbt.putDouble("charge", batteryProcess.charge)
        nbt.putDouble("life", batteryProcess.life)
        return nbt
    }


    override fun getWaila(): Map<String, String> {
        val info: MutableMap<String, String> = LinkedHashMap()
        info[tr("Charge")] = Utils.plotPercent("", batteryProcess.charge)
        info[tr("Energy")] = Utils.plotEnergy("", batteryProcess.energy)
        info[tr("Life")] = Utils.plotPercentFine("", batteryProcess.life)
        if (Eln.wailaEasyMode) {
            info[tr("Voltage")] = Utils.plotVolt("", batteryProcess.u)
            info[tr("Current")] = Utils.plotAmpere("", batteryProcess.dischargeCurrent)
            info[tr("Temperature")] = plotAmbientCelsius("", thermalLoad.temperatureCelsius)
        }
        if (vented) info[tr("Vented")] = tr("Overheated and cut off: cool it with a water bucket")
        if (bmsOpen) info[tr("BMS")] = if (batteryProcess.charge < 0.5) tr("Flat: waiting for a charger") else tr("Full: waiting for a load")
        else if (hasBms && chargeLimiter > 0) info[tr("BMS")] = tr("Limiting the charge to %1$", Utils.plotAmpere("", descriptor.electricalStdI * BMS_CHARGE_LIMIT).trim())
        else if (hasBms) info[tr("BMS")] = tr("Managing the cells")
        // Batteries float: wired on one side only, no current goes in or out. Generators and most machines give
        // their voltage against the ground, so the - side wants a ground cable (or a wire back to the source).
        val mask = node?.lrduCubeMask
        if (mask != null && mask.get(front.left(), LRDU.Down) != mask.get(front.right(), LRDU.Down)) {
            info[tr("Not connected")] = if (mask.get(front.left(), LRDU.Down))
                tr("Nothing on its - side: ground it with a ground cable to charge or use it")
            else tr("Nothing on its + side")
        }
        if (cooling > descriptor.builtInCooling) {
            info[tr("Cooling")] = tr("%1$ times faster, by the water or ice next to it", "%.1f".format(cooling / descriptor.builtInCooling))
        } else if (!vented && heatLevel() > WARM_HINT) {
            // Never needed within its rating, but welcome when worked hard or in a hot place.
            info[tr("Running warm")] = tr("Water or ice next to it would cool it")
        }
        this.descriptor.chemistry?.let { info[tr("Chemistry")] = it.displayName() }
        chemistryProcess?.let { info[tr("Cell temperature")] = Utils.plotCelsius("", it.celsius) }
        info[tr("Subsystem Matrix Size")] = Utils.renderSubSystemWaila(positiveLoad.subSystem)
        return info
    }

    init {
        electricalLoadList.add(positiveLoad)
        electricalLoadList.add(negativeLoad)
        electricalComponentList.add(Resistor(positiveLoad, null))
        electricalComponentList.add(Resistor(negativeLoad, null))
        electricalComponentList.add(dischargeResistor)
        electricalComponentList.add(voltageSource)
        thermalLoadList.add(thermalLoad)
        electricalProcessList.add(batteryProcess)
        // Cut off (vented, or by its BMS), the cells carry no current: their heater would otherwise multiply the last
        // current by the cut-off resistance for a step.
        thermalFastProcessList.add(IProcess { dt -> if (!vented && !bmsOpen) negativeETProcess.process(dt) })
        slowProcessList.add(batterySlowProcess)
        slowProcessList.add(NodePeriodicPublishProcess(transparentNode, 1.0, 0.0))
        batteryProcess.IMax = this.descriptor.IMax
        slowProcessList.add(thermalWatchdog)
        chemistryProcess?.let { slowProcessList.add(it) }
        slowProcessList.add(IProcess { dt -> smoke(dt) })
        electricalProcessList.add(IProcess { dt -> bms(dt) })
        slowProcessList.add(IProcess { dt ->
            coolingTimer += dt
            if (coolingTimer >= 2.0) {
                coolingTimer = 0.0
                applyCooling()
            }
        })
        thermalWatchdog
            .setMaximumTemperature(this.descriptor.thermalWarmLimit)
            .setDestroys(object : IDestructible {
                override fun destructImpl() = vent()
                override fun describe() = "battery venting at ${node?.coordinate}"
            })
    }

    companion object {
        /** Life lost each time it vents. */
        const val VENT_LIFE_LOSS = 0.1

        /** The charge below which a built-in BMS stops discharge, and above which it stops charging. */
        const val BMS_LOW = 0.05
        const val BMS_HIGH = 1.0

        /** A BMS keeps the charging current to this many times the cells' rated current. */
        const val BMS_CHARGE_LIMIT = 1.0
        /** How far its limiter moves a step towards the resistance that would hold the current there. */
        const val BMS_LIMIT_GAIN = 0.3
        /** The most it adds, in ohms. */
        const val BMS_LIMIT_MAX = 1e4

        /** From this heat level (within 14 °C of the limit) Jade suggests cooling. */
        const val WARM_HINT = 0.3

        /** What each neighbouring block of water or ice adds to how fast a battery sheds heat (air is 1). */
        const val COOLING_WATER = 1.0
        const val COOLING_ICE = 2.0
        const val COOLING_BLUE_ICE = 4.0
    }
}
