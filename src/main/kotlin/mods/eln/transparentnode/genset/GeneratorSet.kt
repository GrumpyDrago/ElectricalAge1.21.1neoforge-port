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
 * of its rating, past which its voltage sags; above 110 % for a few seconds it trips. A signal on its left starts it,
 * which makes it a standby or black start set.
 */
class GeneratorSetDescriptor(
    name: String, private val obj: Obj3D,
    val nominalVoltage: Double,
    val ratedPower: Double,
    /** Litres... millibuckets it holds. */
    val tankCapacity: Int,
    private val cableOf: () -> ElectricalCableDescriptor
) : TransparentNodeDescriptor(name, GeneratorSetElement::class.java, GeneratorSetRender::class.java, EntityMetaTag.Fluid),
    mods.eln.misc.PortLayout {
    override fun portSpots() = listOf(mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.FRONT, mods.eln.misc.PortLabels.Kind.LOADS), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.LEFT, mods.eln.misc.PortLabels.Kind.SIGNAL_IN), mods.eln.misc.PortLabels.Spot(mods.eln.misc.PortLabels.Rel.RIGHT, mods.eln.misc.PortLabels.Kind.SIGNAL_OUT))
    val cable get() = cableOf()
    private val main = obj.getPart("main")
    private val lamp = obj.getPart("lamp")
    val fuels = FuelRegistry.engineList

    fun draw(running: Boolean) {
        main?.draw()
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
    TransparentNodeElement(node, descriptor), ComputerControllable, Lockable {
    private val desc = descriptor as GeneratorSetDescriptor

    enum class State { STOPPED, CRANKING, RUNNING, FAULT }

    val outLoad = NbtElectricalLoad("outLoad")
    /** What the engine can give, at the voltage its regulator holds: past its power the voltage sags. */
    private val source = mods.eln.sim.mna.component.PowerSource("source", outLoad)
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
    private var overload = 0.0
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
        slowProcessList.add(IProcess { dt -> history.step(dt, power) })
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
                emf = 0.0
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
                // The voltage regulator brings it up to its voltage as it starts, within a second or so.
                emf = min(desc.nominalVoltage, emf + desc.nominalVoltage * dt / REGULATOR_TIME)
                val p = max(0.0, power)
                burn(max(p, desc.ratedPower * IDLE_FRACTION), dt)
                overload = if (p > desc.ratedPower * 1.1) overload + dt else max(0.0, overload - dt)
                if (overload > OVERLOAD_TIME) trip(tr("Overload"), "overload")
                smoke(dt, p)
            }
        }
        source.setMaximumVoltage(emf)
        source.setMaximumCurrent(desc.ratedPower * PEAK / desc.nominalVoltage * 2)
        source.power = if (running) desc.ratedPower * PEAK else 0.0
        runningProcess.setOutputNormalized(if (running) 1.0 else 0.0)
    }

    private fun burn(power: Double, dt: Double) {
        fuelHeat = max(0.0, fuelHeat - power * Eln.instance.generatorSetFuelFactor / ENERGY_PER_HEAT * dt)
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
        // Started on a dead line: a black start.
        deadStart = Math.abs(outLoad.voltage) < desc.nominalVoltage * 0.05
        fault = ""
        timer = 0.0
        overload = 0.0
        needPublish()
        return true
    }

    fun stop() {
        state = State.STOPPED
        bySignal = false
        needPublish()
    }

    private fun trip(reason: String, kind: String) {
        state = State.FAULT
        fault = reason
        bySignal = false
        ElnAlarms.raise(this, kind, reason)
        needPublish()
    }

    override fun lockoutChanged() {
        if (lockout.isLocked && state != State.STOPPED && state != State.FAULT) stop()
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
        State.STOPPED -> if (lockout.isLocked) tr("Locked out") else tr("Stopped")
        State.CRANKING -> tr("Starting")
        State.RUNNING -> tr("Running")
        State.FAULT -> tr("Tripped: %1$", fault)
    }

    private val history = mods.eln.misc.PowerHistory()

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        info[tr("State")] = stateName()
        history.addTo(info, tr("Last minute"))
        info[tr("Output")] = Utils.plotVolt("", outLoad.voltage) + Utils.plotPower(" ", power)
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
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream): Byte {
        when (super.networkUnserialize(stream).toInt()) {
            START -> start()
            STOP -> stop()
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
        lockout.readFromNBT(nbt)
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        nbt.putInt("state", state.ordinal)
        nbt.putString("fault", fault)
        nbt.putDouble("emf", emf)
        nbt.putDouble("fuelHeat", fuelHeat)
        nbt.putString("fuel", mods.eln.fluid.FluidNames.idOf(fuel))
        lockout.writeToNBT(nbt)
    }

    override fun computerValues(): Map<String, Any?> = linkedMapOf(
        "state" to state.name.lowercase(),
        "running" to running,
        "fault" to fault,
        "voltage" to outLoad.voltage,
        "power" to power,
        "ratedPower" to desc.ratedPower,
        "fuel" to fuelHeat / fuelCapacity,
        "locked" to lockout.isLocked
    )

    override fun computerActions() = listOf("setRunning(on): starts or stops it; false while locked out or out of fuel")

    override fun computerCall(action: String, args: List<Any?>): Any? {
        if (action != "setRunning") throw IllegalArgumentException("no action $action")
        return if (ComputerControllable.flag(args, 0, "on")) start() else { stop(); true }
    }

    companion object {
        const val START = 1
        const val STOP = 2
        /** Seconds it cranks before it gives power. */
        const val CRANK_TIME = 3.0
        /** Seconds for its regulator to bring the voltage back. */
        const val REGULATOR_TIME = 0.8
        /** Seconds above 110 % of its rating before it trips. */
        const val OVERLOAD_TIME = 5.0
        /**
         * The electricity from a joule of the fuel registry's heat. Its heat values are scaled for the game; this
         * gives about 3 kJ for a millibucket of diesel, a little less than the fuel generators, so a small set at
         * full load drinks a bucket in about two and a half minutes.
         */
        const val ENERGY_PER_HEAT = 1.15
        /** The most it gives, for a moment, as a multiple of its rating. */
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

    override fun newHelper() = GuiHelper(this, 190, 82)

    override fun initGui() {
        super.initGui()
        button = newGuiButton(8, 56, 174, "")
    }

    private fun stopped() = render.state == GeneratorSetElement.State.STOPPED || render.state == GeneratorSetElement.State.FAULT

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        button.displayString = if (stopped()) tr("Start") else tr("Stop")
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        val state = when (render.state) {
            GeneratorSetElement.State.STOPPED -> if (render.locked) "§c" + tr("Locked out") else tr("Stopped")
            GeneratorSetElement.State.CRANKING -> "§6" + tr("Starting")
            GeneratorSetElement.State.RUNNING -> "§2" + tr("Running")
            GeneratorSetElement.State.FAULT -> "§c" + tr("Tripped: %1$", render.fault)
        }
        helper.drawString(8, 8, 0x404040, state)
        helper.drawString(8, 20, 0x404040, Utils.plotVolt(tr("Output: "), render.voltage.toDouble()) + Utils.plotPower(" ", render.power.toDouble()))
        helper.drawString(8, 32, 0x404040, tr("Load: %1$ of %2$", Utils.plotPercent("", (render.power / render.desc.ratedPower).toDouble()).trim(),
            Utils.plotPower("", render.desc.ratedPower).trim()))
        helper.drawString(8, 44, 0x404040, tr("Fuel: %1$", Utils.plotPercent("", render.fuel.toDouble()).trim()))
    }

    override fun guiObjectEvent(`object`: IGuiObject) {
        super.guiObjectEvent(`object`)
        if (`object` === button) render.clientSendId((if (stopped()) GeneratorSetElement.START else GeneratorSetElement.STOP).toByte())
    }
}
