package mods.eln.transparentnode.genset

import mods.eln.Eln
import mods.eln.cable.CableRenderType
import mods.eln.compat.client.GL11
import mods.eln.compat.*
import mods.eln.fluid.FuelRegistry
import mods.eln.fluid.IElnFluidHandler
import mods.eln.gui.GuiButtonEln
import mods.eln.gui.GuiHelper
import mods.eln.gui.GuiScreenEln
import mods.eln.gui.IGuiObject
import mods.eln.i18n.I18N.tr
import mods.eln.item.Lockable
import mods.eln.item.Lockout
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.LRDUMask
import mods.eln.misc.ModelScreen
import mods.eln.misc.Obj3D
import mods.eln.misc.SlewLimiter
import mods.eln.misc.Utils
import mods.eln.misc.UtilsClient
import mods.eln.node.ComputerControllable
import mods.eln.node.ElnAlarms
import mods.eln.node.NodeBase
import mods.eln.node.NodePeriodicPublishProcess
import mods.eln.node.transparent.EntityMetaTag
import mods.eln.node.transparent.TransparentNode
import mods.eln.node.transparent.TransparentNodeDescriptor
import mods.eln.node.transparent.TransparentNodeElement
import mods.eln.node.transparent.TransparentNodeElementRender
import mods.eln.node.transparent.TransparentNodeEntity
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.IProcess
import mods.eln.sim.ThermalLoad
import mods.eln.sim.mna.component.Resistor
import mods.eln.sim.mna.component.VoltageSource
import mods.eln.sim.mna.misc.MnaConst
import mods.eln.sim.nbt.NbtElectricalGateInput
import mods.eln.sim.nbt.NbtElectricalGateOutput
import mods.eln.sim.nbt.NbtElectricalGateOutputProcess
import mods.eln.sim.nbt.NbtElectricalLoad
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import mods.eln.sound.LoopedSound
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.resources.sounds.SoundInstance
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.material.Fluid
import net.minecraft.world.level.material.Fluids
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.FluidType
import net.neoforged.neoforge.fluids.FluidUtil
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.templates.FluidTank
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import net.minecraft.core.Direction as McDirection

/**
 * A diesel generator set: an engine and an alternator in one enclosure, burning the liquid fuels of the fuel
 * generator (diesel, gasoline, gas...) or solid fuel. It cranks for a few seconds, then holds its voltage up to 130 %
 * of its rating for a few seconds and its rating after that; past that its voltage sags to what the load takes. If the
 * voltage collapses (a load far past its rating, or a short circuit) it trips. A signal on its left starts it, which
 * makes it a standby or black start set.
 *
 * Its controller is automatic by default, as on the sets of off-grid and telecom sites: with a battery on its line it
 * charges it, at its rating until the battery reaches its charge voltage, then holding that voltage while the current
 * tapers; once the battery is full it stops and stands by, and starts again when the battery runs low. Without a
 * battery it holds its nominal voltage. Set by hand (90 to 110 %), it holds what it is set to.
 */
class GeneratorSetDescriptor(
    name: String, private val obj: Obj3D,
    val nominalVoltage: Double,
    val ratedPower: Double,
    /** Litres... millibuckets it holds. */
    val tankCapacity: Int,
    /** Its electricity from its fuel, as a multiple of the small set's: bigger engines are more efficient. */
    val efficiency: Double = 1.0,
    private val cableOf: () -> ElectricalCableDescriptor
) : TransparentNodeDescriptor(name, GeneratorSetElement::class.java, GeneratorSetRender::class.java, EntityMetaTag.Fluid),
    mods.eln.misc.PortLayout {
    override fun portSpots() = listOf(mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.FRONT, mods.eln.misc.PortLabels.Kind.LOADS), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.LEFT, mods.eln.misc.PortLabels.Kind.SIGNAL_IN), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.RIGHT, mods.eln.misc.PortLabels.Kind.SIGNAL_OUT))
    val cable get() = cableOf()
    private val main = obj.getPart("main")
    private val lamp = obj.getPart("lamp")
    /** The control panel's display (script/blender_models/genset.py): GeneratorSetRender writes on it. */
    private val screen = obj.getPart("screen")
    /** Made on first use, by the render (client side). */
    val display by lazy { mods.eln.misc.ModelScreen.fromObj(obj) }
    val fuels = FuelRegistry.engineList

    fun draw(running: Boolean) {
        main?.draw()
        screen?.draw()
        if (running) UtilsClient.drawLight(lamp) else lamp?.let {
            GL11.glColor4f(0.3f, 0.3f, 0.3f, 1f); it.draw(); GL11.glColor4f(1f, 1f, 1f, 1f)
        }
    }

    override fun handleRenderType(item: ItemStack, type: IItemRenderer.ItemRenderType) = true

    override fun shouldUseRenderHelper(type: IItemRenderer.ItemRenderType, item: ItemStack,
                                       helper: IItemRenderer.ItemRendererHelper) =
        type != IItemRenderer.ItemRenderType.INVENTORY

    override fun renderItem(type: IItemRenderer.ItemRenderType, item: ItemStack, vararg data: Any) {
        if (type == IItemRenderer.ItemRenderType.INVENTORY) super.renderItem(type, item, *data)
        else {
            GL11.glPushMatrix()
            GL11.glScalef(0.4f, 0.4f, 0.4f)
            draw(false)
            GL11.glPopMatrix()
        }
    }

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.add(Utils.plotVolt(tr("Nominal voltage: "), nominalVoltage))
        list.add(Utils.plotPower(tr("Rated power: "), ratedPower))
        list.addAll(tr("Burns diesel, gasoline or gas, poured in with\nbuckets or pipes, or coal and other solid fuel.\nFront: power. Left: start signal.\nRight: running signal.").split("\n"))
    }
}

class GeneratorSetElement(node: TransparentNode, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElement(node, descriptor), ComputerControllable, Lockable, mods.eln.integration.OffReason {
    override fun offReason(): String? = when (state) {
        State.RUNNING -> null
        State.CRANKING -> tr("starting")
        State.FAULT -> tr("tripped: %1$", fault)
        State.STOPPED -> if (lockout.isLocked) tr("locked out") else if (standby) tr("standing by") else tr("stopped")
    }

    private val desc = descriptor as GeneratorSetDescriptor

    enum class State { STOPPED, CRANKING, RUNNING, FAULT }

    val outLoad = NbtElectricalLoad("outLoad")
    /** What the engine can give, at the voltage its regulator holds: past its power the voltage sags. */
    private val source = mods.eln.sixnode.mppt.ChargerSource("source", outLoad)
    private val startIn = NbtElectricalGateInput("startIn")
    private val runningOut = NbtElectricalGateOutput("runningOut")
    private val runningProcess = NbtElectricalGateOutputProcess("runningProcess", runningOut)

    var state = State.STOPPED
        private set
    var fault = ""
        private set
    /** The voltage behind the winding, which the regulator sets. */
    private var emf = 0.0
    private var timer = 0.0
    /** Seconds it has given more than its rating, for its short-term peak. */
    private var overload = 0.0
    /** Seconds its voltage has been collapsed. */
    private var undervoltage = 0.0
    private var peakSpent = false
    private var shortCircuit = 0.0
    /** The voltage it is set to, as a fraction of its nominal voltage. */
    var setpoint = 1.0
        private set
    val setVoltage get() = desc.nominalVoltage * setpoint
    /** Automatic: charges a battery on its line and stands by when it is full; else it holds [setVoltage]. */
    var auto = true
        private set
    /** Stopped by its controller with the battery full: it starts again when the battery runs low. */
    var standby = false
        private set
    /** A battery's cells are on its line (looked up once a second). */
    var batteryOnLine = false
        private set
    /** A battery was charged in this run, so it may stop when it is full. */
    private var chargedThisRun = false
    private var fullTimer = 0.0
    private var busyTimer = 0.0
    private var lowSteps = 0
    private var batteryCheckTimer = 0.0

    /** Whether a battery at rest is on its line: a battery's cells on its circuit, and the voltage of one. */
    private val batteryPresent get() = batteryOnLine && source.restResistance < 1000 &&
        source.restVoltage > desc.nominalVoltage * BATTERY_MIN

    /** The voltage it holds now. */
    val targetVoltage get() = when {
        !auto -> setVoltage
        batteryPresent -> desc.nominalVoltage * CHARGE_VOLTAGE
        else -> desc.nominalVoltage
    }
    private var smokeTimer = 0.0
    private var deadStart = false

    /** Whether the start signal was high, to start on its rising edge. */
    private var signalWasHigh = false
    /** Started by a signal: it stops when the signal goes low again. */
    private var bySignal = false

    /** The heat of the fuel in it, in J: liquid fuels poured in, or solid ones thrown in. */
    var fuelHeat = 0.0
        private set
    /** The liquid last poured in, to show. */
    var fuel: Fluid = Fluids.EMPTY
        private set
    /** What it holds: its tank full of diesel. */
    val fuelCapacity get() = desc.tankCapacity * FuelRegistry.heatEnergyPerMilliBucket("diesel")

    override val lockout = Lockout()

    init {
        electricalLoadList.add(outLoad)
        electricalLoadList.add(startIn)
        electricalLoadList.add(runningOut)
        electricalComponentList.add(source)
        electricalComponentList.add(Resistor(outLoad, null).pullDown())
        electricalComponentList.add(runningProcess)
        electricalProcessList.add(IProcess { dt -> step(dt) })
        slowProcessList.add(NodePeriodicPublishProcess(node, 1.0, 0.5))
        slowProcessList.add(IProcess { dt ->
            batteryCheckTimer += dt
            if (batteryCheckTimer >= 1.0) {
                batteryCheckTimer = 0.0
                batteryOnLine = mods.eln.transparentnode.battery.BatteryCellSource.onCircuitOf(outLoad)
            }
        })
    }

    val running get() = state == State.RUNNING
    val power get() = if (running) Math.abs(source.effectivePower) else 0.0

    private fun step(dt: Double) {
        val high = startIn.stateHigh()
        if (high && !signalWasHigh && state == State.STOPPED) {
            bySignal = true
            start()
        }
        if (!high && signalWasHigh && bySignal) stop()
        signalWasHigh = high

        when (state) {
            State.STOPPED, State.FAULT -> {
                // Standing by with a full battery: it starts when the battery runs low. A battery behind a battery
                // management system that has cut it off shows only for a moment, every two seconds.
                if (state == State.STOPPED && standby) {
                    val low = batteryOnLine && source.restResistance < 1000 &&
                        source.restVoltage in desc.nominalVoltage * BATTERY_MIN..desc.nominalVoltage * AUTO_START
                    lowSteps = if (low) lowSteps + 1 else 0
                    if (lowSteps >= AUTO_START_STEPS) {
                        lowSteps = 0
                        start()
                    }
                }
                emf = 0.0
                overload = 0.0
                peakSpent = false
                undervoltage = 0.0
                shortCircuit = 0.0
            }
            State.CRANKING -> {
                timer += dt
                burn(desc.ratedPower * IDLE_FRACTION, dt)
                if (timer >= CRANK_TIME) {
                    state = State.RUNNING
                    if (deadStart) mods.eln.misc.Achievements.award(node?.placedBy, mods.eln.misc.Achievements.BLACK_START)
                    emf = desc.nominalVoltage * 0.8
                    needPublish()
                }
            }
            State.RUNNING -> {
                // The voltage regulator brings it up to its voltage as it starts, within a second or so, and follows
                // its setting when it is changed.
                val target = targetVoltage
                emf = if (emf < target) min(target, emf + desc.nominalVoltage * dt / REGULATOR_TIME)
                else max(target, emf - desc.nominalVoltage * dt / REGULATOR_TIME)
                val p = max(0.0, power)
                burn(max(p, desc.ratedPower * IDLE_FRACTION), dt)
                // Past its rating it gives its peak for a few seconds, then its rating: the voltage sags to what
                // the load takes, as an engine at full throttle does. A battery charges at the rating.
                // Once spent, the peak comes back only while it gives less than its rating, and only once whole.
                if (p > desc.ratedPower * 1.01) overload += dt
                else if (p < desc.ratedPower * 0.95) overload = max(0.0, overload - dt * PEAK_RECOVERY)
                if (overload >= OVERLOAD_TIME) peakSpent = true
                if (overload <= 0) peakSpent = false
                // Its protection trips when the voltage collapses: far past its rating, or a short circuit.
                val u = outLoad.voltage
                undervoltage = if (u < desc.nominalVoltage * UNDERVOLTAGE) undervoltage + dt else 0.0
                shortCircuit = if (u < desc.nominalVoltage * SHORT_CIRCUIT) shortCircuit + dt else 0.0
                when {
                    shortCircuit > SHORT_CIRCUIT_TIME -> trip(tr("Short circuit"), "overload")
                    undervoltage > OVERLOAD_TIME -> trip(tr("Overload"), "overload")
                }
                // Automatic: once the battery it charged takes next to nothing at its charge voltage (or its battery
                // management system has cut it off, full), it stops and stands by.
                if (batteryPresent) chargedThisRun = true
                val full = auto && !bySignal && chargedThisRun && p < desc.ratedPower * AUTO_STOP_POWER &&
                    (!batteryPresent || u >= desc.nominalVoltage * CHARGE_VOLTAGE * 0.99)
                // The probes of a battery management system, a moment every two seconds, do not count.
                if (full) {
                    fullTimer += dt
                    busyTimer = 0.0
                } else {
                    busyTimer += dt
                    if (busyTimer > AUTO_STOP_GRACE) fullTimer = 0.0
                }
                if (state == State.RUNNING && fullTimer > AUTO_STOP_TIME) {
                    state = State.STOPPED
                    standby = true
                    fullTimer = 0.0
                    needPublish()
                }
                smoke(dt, p)
            }
        }
        source.setMaximumVoltage(emf)
        source.setMaximumCurrent(desc.ratedPower * PEAK / desc.nominalVoltage * 2)
        source.power = if (!running) 0.0 else if (!peakSpent) desc.ratedPower * PEAK else desc.ratedPower
        runningProcess.setOutputNormalized(if (running) 1.0 else 0.0)
    }

    private fun burn(power: Double, dt: Double) {
        fuelHeat = max(0.0, fuelHeat - power * Eln.instance.generatorSetFuelFactor / (ENERGY_PER_HEAT * desc.efficiency) * dt)
        if (fuelHeat <= 0) {
            fuelHeat = 0.0
            fuel = Fluids.EMPTY
            if (state == State.RUNNING || state == State.CRANKING) trip(tr("Out of fuel"), "out_of_fuel")
        }
    }

    private fun smoke(dt: Double, power: Double) {
        smokeTimer += dt
        if (smokeTimer < 0.5) return
        smokeTimer = 0.0
        val c = node?.coordinate ?: return
        val level = c.world() as? ServerLevel ?: return
        // The exhaust is on top of the enclosure, towards its back.
        val back = front.inverse.toForge()
        val n = 1 + (power / desc.ratedPower * 3).toInt()
        level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x + 0.5 + back.stepX * 1.5, c.y + 1.9, c.z + 0.5 + back.stepZ * 1.5,
            n, 0.05, 0.05, 0.05, 0.01)
    }

    fun start(): Boolean {
        if (lockout.isLocked || state == State.RUNNING || state == State.CRANKING) return false
        if (fuelHeat <= 0) {
            trip(tr("Out of fuel"), "out_of_fuel")
            return false
        }
        state = State.CRANKING
        standby = false
        chargedThisRun = false
        fullTimer = 0.0
        // Started on a dead line: a black start.
        deadStart = Math.abs(outLoad.voltage) < desc.nominalVoltage * 0.05
        fault = ""
        timer = 0.0
        overload = 0.0
        peakSpent = false
        undervoltage = 0.0
        shortCircuit = 0.0
        needPublish()
        return true
    }

    fun stop() {
        state = State.STOPPED
        standby = false
        bySignal = false
        needPublish()
    }

    private fun trip(reason: String, kind: String) {
        state = State.FAULT
        fault = reason
        standby = false
        bySignal = false
        ElnAlarms.raise(this, kind, reason)
        needPublish()
    }

    /** Sets the voltage it holds, as a fraction of its nominal voltage, from 90 to 110 %. */
    fun changeSetpoint(fraction: Double) {
        setpoint = Math.round(fraction.coerceIn(SETPOINT_MIN, SETPOINT_MAX) * 100) / 100.0
        // Turning the knob takes it off automatic, as on a real controller.
        auto = false
        standby = false
        needPublish()
    }

    /** Automatic (charges a battery, stands by when it is full) or by hand (holds what it is set to). */
    fun changeAuto(on: Boolean) {
        auto = on
        if (!on) standby = false
        needPublish()
    }

    override fun lockoutChanged() {
        if (lockout.isLocked && (standby || (state != State.STOPPED && state != State.FAULT))) stop()
        needPublish()
    }

    // ---------------------------------------------------------------- Fuel

    private fun accepts(fluid: Fluid) = FuelRegistry.isOneOf(fluid, desc.fuels) && FuelRegistry.heatEnergyPerMilliBucket(fluid) > 0

    internal fun fill(fluid: Fluid, amount: Int, doFill: Boolean): Int {
        if (!accepts(fluid)) return 0
        val perMb = FuelRegistry.heatEnergyPerMilliBucket(fluid)
        val filled = min(amount, ((fuelCapacity - fuelHeat) / perMb).toInt()).coerceAtLeast(0)
        if (doFill && filled > 0) {
            fuel = fluid
            fuelHeat += filled * perMb
            needPublish()
        }
        return filled
    }

    /**
     * Throws in one solid fuel item from [stack], with the heat the mod's furnaces get from it (80 kJ for coal): a
     * diesel engine is no coal burner, so it is an emergency fuel only. True if it took it.
     */
    fun feed(stack: ItemStack): Boolean {
        if (stack.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING) <= 0 || stack.hasCraftingRemainingItem()) return false
        val heat = Utils.getItemEnergie(stack)
        if (fuelHeat + heat > fuelCapacity) return false
        fuelHeat += heat
        stack.shrink(1)
        needPublish()
        return true
    }

    private val tank = object : IElnFluidHandler {
        override fun fill(from: McDirection?, resource: FluidStack?, doFill: Boolean): Int =
            if (resource == null || resource.isEmpty) 0 else this@GeneratorSetElement.fill(resource.fluid, resource.amount, doFill)
        override fun drain(from: McDirection?, resource: FluidStack?, doDrain: Boolean): FluidStack? = null
        override fun drain(from: McDirection?, maxDrain: Int, doDrain: Boolean): FluidStack? = null
        override fun canFill(from: McDirection?, stack: FluidStack): Boolean = accepts(stack.fluid)
        override fun tankFor(from: McDirection?): FluidTank {
            val t = FluidTank(desc.tankCapacity)
            val perMb = FuelRegistry.heatEnergyPerMilliBucket(fuel)
            if (fuel !== Fluids.EMPTY && perMb > 0 && fuelHeat / perMb >= 1) t.fluid = FluidStack(fuel, (fuelHeat / perMb).toInt())
            return t
        }
        override fun forSide(side: McDirection?): IFluidHandler {
            val owner = this
            return object : IFluidHandler {
                override fun getTanks() = 1
                override fun getFluidInTank(index: Int): FluidStack = owner.tankFor(side).fluid
                override fun getTankCapacity(index: Int) = desc.tankCapacity
                override fun isFluidValid(index: Int, stack: FluidStack) = owner.canFill(side, stack)
                override fun fill(resource: FluidStack, action: IFluidHandler.FluidAction) = owner.fill(side, resource, action.execute())
                override fun drain(resource: FluidStack, action: IFluidHandler.FluidAction): FluidStack = FluidStack.EMPTY
                override fun drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack = FluidStack.EMPTY
            }
        }
    }

    override fun getFluidHandler() = tank

    override fun onBlockActivated(player: Player, side: Direction, vx: Float, vy: Float, vz: Float): Boolean {
        if (player.worldObj.isClientSide) return false
        val bucket = player.currentEquippedItem ?: return false
        // Solid fuel, one at a time.
        if (FluidUtil.getFluidContained(bucket).isEmpty) {
            if (player.isCreativeMode) {
                val copy = bucket.copyWithCount(1)
                return feed(copy)
            }
            return feed(bucket)
        }
        val held = FluidUtil.getFluidContained(bucket).orElse(null) ?: return false
        if (held.isEmpty) return false
        val handler = FluidUtil.getFluidHandler(bucket.copyWithCount(1)).orElse(null) ?: return false
        if (fill(held.fluid, FluidType.BUCKET_VOLUME, false) != FluidType.BUCKET_VOLUME) return false
        val given = handler.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE)
        if (given.amount != FluidType.BUCKET_VOLUME) return false
        fill(given.fluid, given.amount, true)
        if (!player.isCreativeMode) {
            bucket.shrink(1)
            val rest = handler.container
            if (!rest.isEmpty && !player.inventory.add(rest)) player.drop(rest, false)
        }
        return true
    }

    // ---------------------------------------------------------------- Connections

    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? {
        if (lrdu != LRDU.Down) return null
        return when (side) {
            front -> outLoad
            front.left() -> startIn
            front.right() -> runningOut
            else -> null
        }
    }

    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? = null

    override fun getConnectionMask(side: Direction, lrdu: LRDU): Int {
        if (lrdu != LRDU.Down) return 0
        return when (side) {
            front -> NodeBase.maskElectricalPower
            front.left() -> NodeBase.maskElectricalInputGate
            front.right() -> NodeBase.maskElectricalOutputGate
            else -> 0
        }
    }

    override fun initialize() {
        desc.cable.applyTo(outLoad)
        if (state == State.CRANKING) state = State.STOPPED
        connect()
    }

    override fun multiMeterString(side: Direction) = Utils.plotVolt("U:", outLoad.voltage) + Utils.plotPower("P:", power)

    override fun thermoMeterString(side: Direction) = ""

    override fun hasGui() = true

    private fun stateName(): String = when (state) {
        State.STOPPED -> if (lockout.isLocked) tr("Locked out") else if (standby) tr("Standby: starts when the battery runs low") else tr("Stopped")
        State.CRANKING -> tr("Starting")
        State.RUNNING -> tr("Running")
        State.FAULT -> tr("Tripped: %1$", fault)
    }

    /** What its controller is doing, in a few words. */
    private fun controlName(): String = when {
        !auto -> tr("By hand: %1$ (%2$)", Utils.plotVolt("", setVoltage).trim(), Utils.plotPercent("", setpoint).trim())
        standby -> tr("Automatic: battery full")
        batteryPresent -> tr("Automatic: charging the battery to %1$", Utils.plotVolt("", targetVoltage).trim())
        else -> tr("Automatic: %1$, no battery", Utils.plotVolt("", targetVoltage).trim())
    }


    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        info[tr("State")] = stateName()
        info[tr("Output")] = Utils.plotVolt("", outLoad.voltage) + Utils.plotPower(" ", power)
        info[tr("Control")] = controlName()
        info[tr("Fuel")] = if (fuelHeat > 0) Utils.plotPercent("", fuelHeat / fuelCapacity).trim() +
            (if (fuel !== Fluids.EMPTY) " " + FuelRegistry.nameOf(fuel) else "") else tr("Empty")
        if (lockout.isLocked) info[tr("Lockout")] = lockout.describe()
        mods.eln.misc.PortLabels.addTo(info, listOf(
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.front(), mods.eln.misc.PortLabels.Kind.LOADS, tr("Power"), portConnected(front)),
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.left(), mods.eln.misc.PortLabels.Kind.SIGNAL_IN, tr("Start signal"), portConnected(front.left())),
            mods.eln.misc.PortLabels.Port(mods.eln.misc.PortLabels.right(), mods.eln.misc.PortLabels.Kind.SIGNAL_OUT, tr("Running signal"), portConnected(front.right()))
        ))
        return info
    }

    private fun portConnected(side: Direction, lrdu: LRDU = LRDU.Down) = node?.lrduCubeMask?.get(side, lrdu) == true

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            node!!.lrduCubeMask.getTranslate(Direction.YN).serialize(stream)
            stream.writeByte(state.ordinal)
            stream.writeUTF(fault)
            stream.writeFloat(outLoad.voltage.toFloat())
            stream.writeFloat(power.toFloat())
            stream.writeFloat((fuelHeat / fuelCapacity).toFloat())
            stream.writeBoolean(lockout.isLocked)
            stream.writeFloat(setpoint.toFloat())
            stream.writeBoolean(auto)
            stream.writeBoolean(standby)
            stream.writeUTF(controlName())
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream): Byte {
        when (super.networkUnserialize(stream).toInt()) {
            START -> start()
            STOP -> stop()
            SET_DOWN -> changeSetpoint(setpoint - 0.01)
            SET_UP -> changeSetpoint(setpoint + 0.01)
            TOGGLE_AUTO -> changeAuto(!auto)
            else -> return unserializeNulldId
        }
        return unserializeNulldId
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        state = State.entries.getOrElse(nbt.getInt("state")) { State.STOPPED }
        fault = nbt.getString("fault")
        emf = nbt.getDouble("emf")
        // Sets of testing.6 to .7 counted a full tank many times too big.
        fuelHeat = min(nbt.getDouble("fuelHeat"), fuelCapacity)
        fuel = mods.eln.fluid.FluidNames.find(nbt.getString("fuel")) ?: Fluids.EMPTY
        setpoint = if (nbt.contains("setpoint")) nbt.getDouble("setpoint").coerceIn(SETPOINT_MIN, SETPOINT_MAX) else 1.0
        auto = !nbt.contains("auto") || nbt.getBoolean("auto")
        standby = nbt.getBoolean("standby")
        chargedThisRun = nbt.getBoolean("charged")
        lockout.readFromNBT(nbt)
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        nbt.putInt("state", state.ordinal)
        nbt.putString("fault", fault)
        nbt.putDouble("emf", emf)
        nbt.putDouble("fuelHeat", fuelHeat)
        nbt.putString("fuel", mods.eln.fluid.FluidNames.idOf(fuel))
        nbt.putDouble("setpoint", setpoint)
        nbt.putBoolean("auto", auto)
        nbt.putBoolean("standby", standby)
        nbt.putBoolean("charged", chargedThisRun)
        lockout.writeToNBT(nbt)
    }

    override fun computerValues(): Map<String, Any?> = linkedMapOf(
        "state" to state.name.lowercase(),
        "running" to running,
        "fault" to fault,
        "voltage" to outLoad.voltage,
        "power" to power,
        "ratedPower" to desc.ratedPower,
        "setVoltage" to setVoltage,
        "targetVoltage" to targetVoltage,
        "auto" to auto,
        "standby" to standby,
        "chargingBattery" to (running && batteryPresent),
        "fuel" to fuelHeat / fuelCapacity,
        "locked" to lockout.isLocked
    )

    override fun computerActions() = listOf(
        "setRunning(on): starts or stops it; false while locked out or out of fuel",
        "setVoltage(volts): holds this voltage, from 90 to 110 % of its nominal one, by hand; returns the one set",
        "setAuto(on): automatic (charges a battery and stands by when it is full) or by hand"
    )

    override fun computerCall(action: String, args: List<Any?>): Any? = when (action) {
        "setRunning" -> if (ComputerControllable.flag(args, 0, "on")) start() else { stop(); true }
        "setVoltage" -> {
            val volts = (args.getOrNull(0) as? Number)?.toDouble() ?: throw IllegalArgumentException("setVoltage(volts)")
            changeSetpoint(volts / desc.nominalVoltage)
            setVoltage
        }
        "setAuto" -> {
            changeAuto(ComputerControllable.flag(args, 0, "on"))
            auto
        }
        else -> throw IllegalArgumentException("no action $action")
    }

    companion object {
        const val START = 1
        const val STOP = 2
        const val SET_DOWN = 3
        const val SET_UP = 4
        const val TOGGLE_AUTO = 5
        /** What it charges a battery to, as a fraction of its nominal voltage: as the MPPT controller does. */
        const val CHARGE_VOLTAGE = mods.eln.sixnode.mppt.MpptLogic.AUTO_CHARGE_RATIO
        /** A battery on its line at rest is above this fraction of its voltage (a nearly flat one too). */
        const val BATTERY_MIN = 0.3
        /** Standing by, it starts when the battery is below this fraction of its voltage: running low. */
        const val AUTO_START = 0.97
        /** Steps in a row the battery has to be low, so a spike does not start it. */
        const val AUTO_START_STEPS = 3
        /** It stops when it gives less than this fraction of its rating for [AUTO_STOP_TIME] seconds. */
        const val AUTO_STOP_POWER = 0.05
        const val AUTO_STOP_TIME = 30.0
        /** Seconds of more than that before it counts again from zero. */
        const val AUTO_STOP_GRACE = 0.5
        /** How far its voltage can be set, as fractions of its nominal voltage. */
        const val SETPOINT_MIN = 0.9
        const val SETPOINT_MAX = 1.1
        /** Below this fraction of its voltage for [OVERLOAD_TIME] it trips on overload. */
        const val UNDERVOLTAGE = 0.85
        /** Below this fraction of its voltage for [SHORT_CIRCUIT_TIME] it trips on a short circuit. */
        const val SHORT_CIRCUIT = 0.3
        const val SHORT_CIRCUIT_TIME = 0.5
        /** How much faster its peak comes back than it is used. */
        const val PEAK_RECOVERY = 0.5
        /** Seconds it cranks before it gives power. */
        const val CRANK_TIME = 3.0
        /** Seconds for its regulator to bring the voltage back. */
        const val REGULATOR_TIME = 0.8
        /** Seconds it can give its peak, and seconds of collapsed voltage before it trips. */
        const val OVERLOAD_TIME = 5.0
        /**
         * The electricity from a joule of the fuel registry's heat. Its heat values are scaled for the game; this
         * gives about 3 kJ for a millibucket of diesel, a little less than the fuel generators, so a small set at
         * full load drinks a bucket in about two and a half minutes.
         */
        const val ENERGY_PER_HEAT = 1.15
        /** The most it gives, for [OVERLOAD_TIME], as a multiple of its rating. */
        const val PEAK = 1.3
        /** What it burns running with no load, as a fraction of its rating. */
        const val IDLE_FRACTION = 0.08
    }
}

class GeneratorSetRender(entity: TransparentNodeEntity, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElementRender(entity, descriptor) {
    val desc = descriptor as GeneratorSetDescriptor
    private val connections = LRDUMask()
    private var cableRender: CableRenderType? = null
    var state = GeneratorSetElement.State.STOPPED
    var fault = ""
    var voltage = 0f
    var power = 0f
    var fuel = 0f
    var locked = false
    var setpoint = 1f
    var auto = true
    var standby = false
    var control = ""
    private val load = SlewLimiter(0.6f)

    init {
        addLoopedSound(object : LoopedSound("eln:FuelGenerator", coordinate(), SoundInstance.Attenuation.LINEAR) {
            override fun getVolume() = when (state) {
                GeneratorSetElement.State.RUNNING -> 0.35f
                GeneratorSetElement.State.CRANKING -> 0.2f
                else -> 0f
            }
            override fun getPitch() = if (state == GeneratorSetElement.State.CRANKING) 0.5f else 0.7f + 0.5f * load.position
        })
    }

    override fun draw() {
        cableRender = drawCable(Direction.YN, desc.cable.render, connections, cableRender)
        front!!.glRotateXnRef()
        desc.draw(state == GeneratorSetElement.State.RUNNING)
        drawDisplay()
    }

    /** The control panel's screen: what it is doing, its output and its fuel. */
    private fun drawDisplay() {
        val screen = desc.display ?: return
        val (status, colour) = when (state) {
            GeneratorSetElement.State.STOPPED -> when {
                locked -> tr("Locked out") to ModelScreen.RED
                standby -> tr("Standby") to ModelScreen.BLUE
                else -> tr("Stopped") to ModelScreen.WHITE
            }
            GeneratorSetElement.State.CRANKING -> tr("Starting") to ModelScreen.AMBER
            GeneratorSetElement.State.RUNNING -> tr("Running") to ModelScreen.GREEN
            GeneratorSetElement.State.FAULT -> tr("Tripped") to ModelScreen.RED
        }
        val running = state == GeneratorSetElement.State.RUNNING
        screen.draw(listOf(
            ModelScreen.Row(status, colour),
            ModelScreen.Row(if (running) Utils.plotVolt("", voltage.toDouble()).trim() else "- V", ModelScreen.GREEN),
            ModelScreen.Row(if (running) ModelScreen.power(power.toDouble()) else "- W", ModelScreen.GREEN),
            ModelScreen.Row(tr("Fuel: %1$", ModelScreen.percent(fuel.toDouble())), if (fuel < 0.15f) ModelScreen.AMBER else ModelScreen.DIM),
            ModelScreen.Row("", if (fuel < 0.15f) ModelScreen.AMBER else ModelScreen.GREEN, bar = fuel)
        ))
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            connections.deserialize(stream)
            state = GeneratorSetElement.State.entries[stream.readByte().toInt()]
            fault = stream.readUTF()
            voltage = stream.readFloat()
            power = stream.readFloat()
            fuel = stream.readFloat()
            locked = stream.readBoolean()
            setpoint = stream.readFloat()
            auto = stream.readBoolean()
            standby = stream.readBoolean()
            control = stream.readUTF()
            load.target = (power / desc.ratedPower).toFloat().coerceIn(0f, 1.2f)
            cableRender = null
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun refresh(deltaT: Float) {
        super.refresh(deltaT)
        load.step(deltaT)
    }

    override fun newGuiDraw(side: Direction, player: Player): Screen = GeneratorSetGui(this)
}

class GeneratorSetGui(private val render: GeneratorSetRender) : GuiScreenEln() {
    private lateinit var button: GuiButtonEln
    private lateinit var down: GuiButtonEln
    private lateinit var up: GuiButtonEln
    private lateinit var mode: GuiButtonEln

    override fun newHelper() = GuiHelper(this, 190, 122)

    override fun initGui() {
        super.initGui()
        mode = newGuiButton(8, 74, 124, "")
        mode.setComment(0, tr("Automatic: charges a battery on its line,"))
        mode.setComment(1, tr("stops when it is full and starts when it runs low."))
        mode.setComment(2, tr("By hand: holds the voltage it is set to."))
        down = newGuiButton(138, 74, 20, "-")
        up = newGuiButton(162, 74, 20, "+")
        down.setComment(0, tr("Lower the voltage (by hand)"))
        up.setComment(0, tr("Raise the voltage (by hand)"))
        button = newGuiButton(8, 96, 174, "")
    }

    private fun stopped() = render.state == GeneratorSetElement.State.STOPPED || render.state == GeneratorSetElement.State.FAULT

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        button.displayString = if (stopped() && !render.standby) tr("Start") else tr("Stop")
        mode.displayString = if (render.auto) tr("Automatic") else tr("By hand")
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        val state = when (render.state) {
            GeneratorSetElement.State.STOPPED -> if (render.locked) "§c" + tr("Locked out") else if (render.standby) "§3" + tr("Standby: starts when the battery runs low") else tr("Stopped")
            GeneratorSetElement.State.CRANKING -> "§6" + tr("Starting")
            GeneratorSetElement.State.RUNNING -> "§2" + tr("Running")
            GeneratorSetElement.State.FAULT -> "§c" + tr("Tripped: %1$", render.fault)
        }
        helper.drawString(8, 8, 0x404040, state)
        helper.drawString(8, 20, 0x404040, Utils.plotVolt(tr("Output: "), render.voltage.toDouble()) + Utils.plotPower(" ", render.power.toDouble()))
        helper.drawString(8, 32, 0x404040, tr("Load: %1$ of %2$", Utils.plotPercent("", (render.power / render.desc.ratedPower).toDouble()).trim(),
            Utils.plotPower("", render.desc.ratedPower).trim()))
        helper.drawString(8, 44, 0x404040, tr("Fuel: %1$", Utils.plotPercent("", render.fuel.toDouble()).trim()))
        helper.drawString(8, 58, 0x404040, render.control)
    }

    override fun guiObjectEvent(`object`: IGuiObject) {
        super.guiObjectEvent(`object`)
        when {
            `object` === button -> render.clientSendId((if (stopped() && !render.standby) GeneratorSetElement.START else GeneratorSetElement.STOP).toByte())
            `object` === mode -> render.clientSendId(GeneratorSetElement.TOGGLE_AUTO.toByte())
            `object` === down -> render.clientSendId(GeneratorSetElement.SET_DOWN.toByte())
            `object` === up -> render.clientSendId(GeneratorSetElement.SET_UP.toByte())
        }
    }
}
