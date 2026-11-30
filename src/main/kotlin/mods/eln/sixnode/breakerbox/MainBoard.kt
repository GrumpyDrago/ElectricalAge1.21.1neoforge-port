package mods.eln.sixnode.breakerbox

import mods.eln.Eln
import mods.eln.cable.CableRenderDescriptor
import mods.eln.cable.CableRenderType
import mods.eln.compat.IItemRenderer
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Coordinate
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.LRDUMask
import mods.eln.misc.Obj3D
import mods.eln.misc.PortLabels
import mods.eln.misc.Utils
import mods.eln.misc.VoltageLevelColor
import mods.eln.node.ComputerControllable
import mods.eln.node.NodeBase
import mods.eln.node.NodePeriodicPublishProcess
import mods.eln.node.transparent.TransparentNode
import mods.eln.node.transparent.TransparentNodeDescriptor
import mods.eln.node.transparent.TransparentNodeElement
import mods.eln.node.transparent.TransparentNodeElementRender
import mods.eln.node.transparent.TransparentNodeEntity
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.ThermalLoad
import mods.eln.sim.process.destruct.VoltageStateWatchDog
import mods.eln.sim.process.destruct.WorldExplosion
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
import mods.eln.sixnode.electricalcable.FeederBundle
import mods.eln.sixnode.electricalcable.FeederConduits
import net.minecraft.client.gui.screens.Screen
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/**
 * A main distribution board (MDB): the board right after the generators, the batteries or the transformer. A busway
 * comes in through its main breaker, and four breakers feed the four lines of a feeder conduit, each line a sub-main
 * board's (a heavy supply cable's worth: a breaker box at its full output), the four together a busway's.
 *
 * A cabinet two blocks tall hung on a wall at any height, its cables along the wall: the busway comes in on the left of
 * its lower block, the feeder conduit leaves on the right of it, as you face it. It is the same board as a sub-main board inside
 * ([SubMainBoardCore]) with four ways and the slowest breakers of all: its lines wait [LINE_DELAY] on a short circuit,
 * its main breaker [MAIN_DELAY], so the sub-main boards and the breaker boxes below trip first.
 */
object MainBoards {
    const val LINE_DELAY = 0.3
    const val LINE_TRIP_SCALE = 4.0
    const val MAIN_DELAY = 0.4
    const val MAIN_TRIP_SCALE = 5.0

    fun spec(voltage: String): SubMainBoardSpec {
        val sub = SubMainBoards.spec(voltage)
        // Its lines go up to a heavy supply cable's current and come set for it; its main breaker up to its four lines
        // together (a busway's), and comes set for that.
        val main = when (voltage) {
            "50V" -> doubleArrayOf(160.0, 200.0, 250.0, 320.0, 400.0, 500.0, 640.0)
            "200V" -> doubleArrayOf(80.0, 100.0, 125.0, 160.0, 200.0, 250.0, 320.0)
            else -> doubleArrayOf(50.0, 63.0, 80.0, 100.0, 125.0, 160.0, 200.0)
        }
        return SubMainBoardSpec(sub.nominalVoltage, { sub.cable }, sub.ratings, sub.ratings.last(),
            main, main.last(), FeederConduits.LINES, { FeederConduits.lineName(it) },
            LINE_DELAY, LINE_TRIP_SCALE, MAIN_DELAY, MAIN_TRIP_SCALE, tapsConduit = false, incomerName = { tr("Main breaker") })
    }

    fun model(voltage: String) = when (voltage) { "50V" -> "MDB50"; "200V" -> "MDB"; else -> "MDB800" }
}

class MainBoardDescriptor(name: String, obj: Obj3D, val spec: SubMainBoardSpec) :
    TransparentNodeDescriptor(name, MainBoardElement::class.java, MainBoardRender::class.java), mods.eln.misc.PortLayout {
    // As the sub-main cabinet: laid out with its front to -x and up +y, its handles turn about z.
    private val model = BoardModel(obj, 0f, 0f, -1f, FeederConduits.LINES)

    init {
        voltageLevelColor = VoltageLevelColor.fromVoltage(spec.nominalVoltage)
    }

    override fun portSpots() = listOf(
        PortLabels.Spot(PortLabels.Rel.LEFT, PortLabels.Kind.SUPPLY), PortLabels.Spot(PortLabels.Rel.RIGHT, PortLabels.Kind.LOADS)
    )

    fun draw(states: Array<BreakerBoxLogic.State>, handles: FloatArray? = null, main: Float = 1f) = model.draw(states, handles, main)

    // Hung on a wall: a wall behind it, no floor needed. Placed on the wall's face it faces out of it; placed from the
    // floor in front of a wall, it faces the player.
    override fun mustHaveFloor() = false
    override fun mustHaveWallFrontInverse() = true

    override fun getFrontFromPlace(side: Direction, entityLiving: net.minecraft.world.entity.LivingEntity?): Direction? =
        if (side == Direction.YN || side == Direction.YP) Utils.entityLivingHorizontalViewDirection(entityLiving!!).inverse else side

    override fun handleRenderType(item: ItemStack, type: IItemRenderer.ItemRenderType) = true

    override fun shouldUseRenderHelper(type: IItemRenderer.ItemRenderType, item: ItemStack,
                                       helper: IItemRenderer.ItemRendererHelper) = type != IItemRenderer.ItemRenderType.INVENTORY

    override fun renderItem(type: IItemRenderer.ItemRenderType, item: ItemStack, vararg data: Any) {
        if (type == IItemRenderer.ItemRenderType.INVENTORY) super.renderItem(type, item, *data)
        else {
            mods.eln.compat.client.GL11.glPushMatrix()
            mods.eln.compat.client.GL11.glScalef(0.5f, 0.5f, 0.5f)
            draw(Array(FeederConduits.LINES) { BreakerBoxLogic.State.ON })
            mods.eln.compat.client.GL11.glPopMatrix()
        }
    }

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(tr("A main board: a busway in through its main\nbreaker, four breakers out on the four lines\nof a feeder conduit, a sub-main board each.").split("\n"))
        list.add(Utils.plotVolt(tr("Nominal voltage: "), spec.nominalVoltage))
        list.add(tr("Lines from %1$ to %2$ A, the main breaker from %3$ to %4$ A.", Utils.plotValue(spec.ratings.first()),
            Utils.plotValue(spec.ratings.last()), Utils.plotValue(spec.incomerRatings.first()), Utils.plotValue(spec.incomerRatings.last())))
        list.add(tr("Hangs on a wall, two blocks tall; its cables run along the wall."))
        list.add(tr("Busway in on the left of its lower block, feeder conduit out on the right."))
        list.add(tr("Trips after the boards it feeds."))
    }
}

class MainBoardElement(node: TransparentNode, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElement(node, descriptor), mods.eln.item.Lockable, ComputerControllable, SubMainBoardCore.Host, FeederBundle {
    private val desc = descriptor as MainBoardDescriptor
    val core = SubMainBoardCore(desc.spec, this)
    override val element: Any get() = this
    override val lockout get() = core.lockout
    override fun lockoutChanged() = core.lockoutChanged()
    override fun publish() = needPublish()
    override fun at(): Coordinate? = node?.coordinate
    override fun reconnectNode() {
        node?.reconnect()
    }

    /** The conduit's four lines are its four ways. */
    override val feederLines get() = core.wayLoads

    init {
        electricalLoadList.addAll(core.loads)
        electricalComponentList.addAll(core.components)
        electricalProcessList.add(core.process)
        slowProcessList.add(NodePeriodicPublishProcess(node, 1.0, 0.5))
        slowProcessList.add(VoltageStateWatchDog(core.inLoad).setNominalVoltage(desc.spec.nominalVoltage)
            .setDestroys(WorldExplosion(this).machineExplosion()))
    }

    /** The busway's side and the conduit's, of its lower block, as you face it. */
    val buswaySide get() = front.left()
    val conduitSide get() = front.right()

    /** A cable on the wall beside [side]: on the face of the block there towards the wall. */
    fun alongWall(side: Direction): LRDU? = side.getLRDUGoingTo(front.inverse)

    override fun initialize() {
        core.initialize()
        connect()
    }

    override fun getElectricalLoad(side: Direction, lrdu: LRDU): ElectricalLoad? {
        if (lrdu != alongWall(side)) return null
        return when (side) {
            buswaySide -> core.inLoad
            // The conduit joins line 1 here and the other three itself (FeederConduits.connectOtherLines).
            conduitSide -> core.wayLoads[0]
            else -> null
        }
    }

    override fun getThermalLoad(side: Direction, lrdu: LRDU): ThermalLoad? = null

    override fun getConnectionMask(side: Direction, lrdu: LRDU): Int = when {
        side != buswaySide && side != conduitSide -> 0
        lrdu != alongWall(side) -> 0
        side == buswaySide -> NodeBase.maskElectricalPower or NodeBase.maskHeavyFeeder
        side == conduitSide -> FeederConduits.MASK
        else -> 0
    }

    override fun multiMeterString(side: Direction) = Utils.plotVolt("U:", core.inLoad.voltage) + Utils.plotAmpere("I:", core.inLoad.current)
    override fun thermoMeterString(side: Direction) = ""

    private fun portConnected(side: Direction) = alongWall(side)?.let { node?.lrduCubeMask?.get(side, it) } == true

    override fun getWaila(): Map<String, String> {
        val info = LinkedHashMap<String, String>()
        core.waila(info)
        PortLabels.addTo(info, listOf(
            PortLabels.Port(PortLabels.left(), PortLabels.Kind.SUPPLY, tr("Busway in"), portConnected(buswaySide)),
            PortLabels.Port(PortLabels.right(), PortLabels.Kind.LOADS, tr("Feeder conduit out"), portConnected(conduitSide))
        ))
        return info
    }

    override fun computerValues() = core.computerValues()
    override fun computerActions() = core.computerActions()
    override fun computerCall(action: String, args: List<Any?>) = core.computerCall(action, args)

    override fun hasGui() = true

    override fun networkSerialize(stream: DataOutputStream) {
        super.networkSerialize(stream)
        try {
            node!!.lrduCubeMask.getTranslate(Direction.YN).serialize(stream)
            core.serialize(stream)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun networkUnserialize(stream: DataInputStream): Byte {
        val id = super.networkUnserialize(stream).toInt()
        try {
            core.handle(id, stream.readInt())
        } catch (e: IOException) {
            e.printStackTrace()
        }
        return unserializeNulldId
    }

    override fun readFromNBT(nbt: CompoundTag) {
        super.readFromNBT(nbt)
        core.readFromNBT(nbt)
    }

    override fun writeToNBT(nbt: CompoundTag) {
        super.writeToNBT(nbt)
        core.writeToNBT(nbt)
    }
}

class MainBoardRender(entity: TransparentNodeEntity, descriptor: TransparentNodeDescriptor) :
    TransparentNodeElementRender(entity, descriptor) {
    private val desc = descriptor as MainBoardDescriptor
    val view = SubMainBoardView(desc.spec)
    private val connections = LRDUMask()
    private var cableRender: CableRenderType? = null

    override fun draw() {
        // No cable stubs: its glands reach the edges of its blocks, and busways and conduits draw their own ends.
        front!!.glRotateXnRef()
        desc.draw(view.states, view.handlePositions(), view.incomerPosition)
    }

    override fun refresh(deltaT: Float) {
        super.refresh(deltaT)
        view.refresh(deltaT)
    }

    override fun getCableRenderSide(side: Direction, lrdu: LRDU): CableRenderDescriptor? = desc.spec.cable.render

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            connections.deserialize(stream)
            cableRender = null
            view.read(stream)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun newGuiDraw(side: Direction, player: Player): Screen = SubMainBoardGui(view) { id, v -> clientSendInt(id, v) }
}
