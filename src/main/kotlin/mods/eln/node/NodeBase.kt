@file:Suppress("NAME_SHADOWING")
package mods.eln.node

import mods.eln.compat.*

import mods.eln.misc.Utils.println
import mods.eln.misc.Utils.addChatMessage
import mods.eln.misc.Coordinate
import net.minecraft.server.level.ServerPlayer
import mods.eln.misc.LRDUCubeMask
import net.minecraft.world.level.Level
import mods.eln.Eln
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.entity.player.Player
import net.minecraft.nbt.CompoundTag
import mods.eln.sound.SoundCommand
import mods.eln.GuiHandler
import mods.eln.misc.LRDU
import mods.eln.sim.ThermalLoad
import mods.eln.sim.ElectricalLoad
import mods.eln.node.six.SixNode
import mods.eln.sim.IProcess
import mods.eln.misc.INBTTReady
import java.io.IOException
import kotlin.jvm.JvmOverloads
import net.minecraft.core.BlockPos
import net.minecraft.world.level.ChunkPos
import mods.eln.ServerKeyHandler
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.level.block.Blocks
import mods.eln.ghost.GhostBlock
import mods.eln.misc.Direction
import mods.eln.misc.Utils
import mods.eln.sim.ElectricalConnection
import mods.eln.sim.ThermalConnection
import net.minecraft.world.level.block.Block
import net.minecraft.world.entity.Entity
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.ArrayList
import kotlin.experimental.or

abstract class NodeBase {
    var neighborOpaque: Byte = 0
    var neighborWrapable: Byte = 0
    @JvmField
    var coordinate: Coordinate
    @JvmField
    var nodeConnectionList = ArrayList<NodeConnection>(4)
    private var initialized = false
    private var isAdded = false
    /** Whether it is connected into the simulation. */
    val connected: Boolean get() = isAdded
    var needPublish = false
        set(value) {
            if (value && !field) NodeManager.instance?.publishLater(this)
            field = value
        }

    // public static boolean canBePlacedOn(ItemStack itemStack,Direction side)
    open fun mustBeSaved(): Boolean {
        return true
    }

    open val blockMetadata: Int
        get() = 0

    open fun networkUnserialize(stream: DataInputStream, player: ServerPlayer?) {}
    fun notifyNeighbor() {
        coordinate.world().notifyBlockChange(coordinate.x, coordinate.y, coordinate.z, coordinate.block)
    }

    //public abstract Block getBlock();
    abstract val nodeUuid: String?
    @JvmField
    var lrduCubeMask = LRDUCubeMask()
    fun neighborBlockRead() {
        val vector = IntArray(3)
        val world = coordinate.world()
        neighborOpaque = 0
        neighborWrapable = 0
        for (direction in Direction.values()) {
            vector[0] = coordinate.x
            vector[1] = coordinate.y
            vector[2] = coordinate.z
            direction.applyTo(vector, 1)
            val b = world.getBlock(vector[0], vector[1], vector[2])
            neighborOpaque = neighborOpaque or (1 shl direction.int).toByte()
            if (isBlockWrappable(b, world, coordinate.x, coordinate.y, coordinate.z)) neighborWrapable = neighborWrapable or (1 shl direction.int).toByte()
        }
    }

    open fun hasGui(side: Direction): Boolean {
        return false
    }

    open fun onNeighborBlockChange() {
        val opaqueBefore = neighborOpaque
        val wrapableBefore = neighborWrapable
        neighborBlockRead()
        // Nodes that come and go connect and disconnect by themselves. Rebuilding the circuit is expensive, do not do it
        // whenever something nearby blinks.
        if (isAdded && (neighborOpaque != opaqueBefore || neighborWrapable != wrapableBefore)) {
            reconnect()
        }
    }

    fun isBlockWrappable(direction: Direction): Boolean {
        return neighborWrapable.toInt() shr direction.int and 1 != 0
    }

    fun isBlockOpaque(direction: Direction): Boolean {
        return neighborOpaque.toInt() shr direction.int and 1 != 0
    }

    var isDestructing = false
    fun physicalSelfDestruction(explosionStrength: Float) {
        var explosionStrength = explosionStrength
        if (isDestructing) return
        isDestructing = true
        if (!Eln.explosionEnable) explosionStrength = 0f
        disconnect()
        coordinate.world().setBlockToAir(coordinate.x, coordinate.y, coordinate.z)
        NodeManager.instance!!.removeNode(this)
        if (explosionStrength != 0f) {
            coordinate.world().createExplosion(null as Entity?, coordinate.x.toDouble(), coordinate.y.toDouble(), coordinate.z.toDouble(), explosionStrength, true)
        }
    }

    /** Who placed it, to tell of its trips and alarms; null if not placed by a player. */
    var placedBy: java.util.UUID? = null

    fun onBlockPlacedBy(coordinate: Coordinate, front: Direction, entityLiving: LivingEntity?, itemStack: ItemStack?) {
        this.coordinate = coordinate
        if (entityLiving is Player) placedBy = entityLiving.uuid
        neighborBlockRead()
        NodeManager.instance!!.addNode(this)
        initializeFromThat(front, entityLiving, itemStack)
        if (itemStack != null) println("Node::constructor( meta = " + itemStack.itemDamage + ")")
    }

    abstract fun initializeFromThat(front: Direction, entityLiving: LivingEntity?, itemStack: ItemStack?)

    fun getNeighbor(direction: Direction): NodeBase? {
        val position = IntArray(3)
        position[0] = coordinate.x
        position[1] = coordinate.y
        position[2] = coordinate.z
        direction.applyTo(position, 1)
        val nodeCoordinate = Coordinate(position[0], position[1], position[2], coordinate.dimension)
        return NodeManager.instance!!.getNodeFromCoordonate(nodeCoordinate)
    }

    open fun onBreakBlock() {
        isDestructing = true
        disconnect()
        NodeManager.instance!!.removeNode(this)
        println("Node::onBreakBlock()")
    }

    open fun onBlockActivated(entityPlayer: Player, side: Direction, vx: Float, vy: Float, vz: Float): Boolean {
        val equipped = entityPlayer.currentEquippedItem
        if (!entityPlayer.worldObj.isClientSide && equipped != null) {
            if (Eln.multiMeterElement.checkSameItemStack(equipped)) {
                val str = multiMeterString(side)
                addChatMessage(entityPlayer, str)
                return true
            }
            if (Eln.thermometerElement.checkSameItemStack(equipped)) {
                val str = thermoMeterString(side)
                addChatMessage(entityPlayer, str)
                return true
            }
            if (Eln.allMeterElement.checkSameItemStack(equipped)) {
                val str1 = multiMeterString(side)
                val str2 = thermoMeterString(side)
                var str = ""
                str += str1
                str += str2
                if (str != "") addChatMessage(entityPlayer, str)
                return true
            }
            if (Eln.configCopyToolElement.checkSameItemStack(equipped)) {
                val tag = equipped.tagCompound ?: CompoundTag()
                val act: String
                var snd = beepError
                if (entityPlayer.isShiftKeyDown) {
                    if (writeConfigTool(side, tag, entityPlayer)) snd = beepDownloaded
                    act = "write"
                } else {
                    if (readConfigTool(side, tag, entityPlayer)) {
                        needPublish()
                        snd = beepUploaded
                        if (tag.getBoolean("bulk")) {
                            val n = bulkApply(side, tag, entityPlayer)
                            addChatMessage(entityPlayer, mods.eln.i18n.I18N.tr("Pasted to %1$ more.", n))
                        }
                    }
                    act = "read"
                }
                equipped.tagCompound = tag
                snd.set(
                    entityPlayer.x,
                    entityPlayer.y,
                    entityPlayer.z,
                    entityPlayer.worldObj
                ).play()
                println(String.format("NB.oBA: act %s data %s", act, tag.toString()))
                return true
            }
        }
        if (hasGui(side)) {
            entityPlayer.openGui(Eln.instance, GuiHandler.nodeBaseOpen + side.int, coordinate.world(), coordinate.x, coordinate.y, coordinate.z)
            return true
        }
        return false
    }

    fun reconnect() {
        disconnect()
        connect()
    }

    /** What part or machine a config tool used on [side] of this pastes to: its descriptor. */
    private fun configKind(side: Direction): Any? = when (this) {
        is SixNode -> getElement(side)?.sixNodeElementDescriptor
        is mods.eln.node.transparent.TransparentNode -> element?.transparentNodeDescriptor
        else -> null
    }

    /** Pastes [tag] to every part or machine of the same kind as the one on [side], within [BULK_RANGE] blocks. */
    private fun bulkApply(side: Direction, tag: CompoundTag, player: Player): Int {
        val kind = configKind(side) ?: return 0
        var n = 0
        for (node in ArrayList(NodeManager.instance!!.nodeList)) {
            if (node === this || node.coordinate.dimension != coordinate.dimension) continue
            if (Math.abs(node.coordinate.x - coordinate.x) > BULK_RANGE || Math.abs(node.coordinate.y - coordinate.y) > BULK_RANGE ||
                Math.abs(node.coordinate.z - coordinate.z) > BULK_RANGE) continue
            when (node) {
                is SixNode -> for (d in Direction.values()) {
                    if (node.getElement(d)?.sixNodeElementDescriptor === kind && node.readConfigTool(d, tag, player)) {
                        node.needPublish()
                        n++
                    }
                }
                is mods.eln.node.transparent.TransparentNode ->
                    if (node.element?.transparentNodeDescriptor === kind && node.readConfigTool(side, tag, player)) {
                        node.needPublish()
                        n++
                    }
            }
        }
        return n
    }

    abstract fun getSideConnectionMask(side: Direction, lrdu: LRDU): Int
    abstract fun getThermalLoad(side: Direction, lrdu: LRDU, mask: Int): ThermalLoad?
    abstract fun getElectricalLoad(side: Direction, lrdu: LRDU, mask: Int): ElectricalLoad?
    open fun checkCanStay(onCreate: Boolean) {}
    open fun connectJob() {
        // EXTERNAL OTHERS SIXNODE
        run {
            val emptyBlockCoord = IntArray(3)
            val otherBlockCoord = IntArray(3)
            for (direction in Direction.values()) {
                if (isBlockWrappable(direction)) {
                    emptyBlockCoord[0] = coordinate.x
                    emptyBlockCoord[1] = coordinate.y
                    emptyBlockCoord[2] = coordinate.z
                    direction.applyTo(emptyBlockCoord, 1)
                    for (lrdu in LRDU.values()) {
                        val elementSide = direction.applyLRDU(lrdu)
                        otherBlockCoord[0] = emptyBlockCoord[0]
                        otherBlockCoord[1] = emptyBlockCoord[1]
                        otherBlockCoord[2] = emptyBlockCoord[2]
                        elementSide.applyTo(otherBlockCoord, 1)
                        val otherNode = NodeManager.instance!!.getNodeFromCoordonate(Coordinate(otherBlockCoord[0], otherBlockCoord[1], otherBlockCoord[2], coordinate.dimension))
                            ?: continue
                        val otherDirection = elementSide.inverse
                        val otherLRDU = otherDirection.getLRDUGoingTo(direction)!!.inverse()
                        if (this is SixNode || otherNode is SixNode) {
                            tryConnectTwoNode(this, direction, lrdu, otherNode, otherDirection, otherLRDU)
                        }
                    }
                }
            }
        }
        run {
            for (dir in Direction.values()) {
                val otherNode = getNeighbor(dir)
                if (otherNode != null && otherNode.isAdded) {
                    for (lrdu in LRDU.values()) {
                        tryConnectTwoNode(this, dir, lrdu, otherNode, dir.inverse, lrdu.inverseIfLR())
                    }
                } else if (otherNode == null && this is SixNode) {
                    connectToGhostPort(dir)
                }
            }
        }
    }

    /**
     * A cable beside the ghost block of a machine that takes cables there (see
     * [mods.eln.node.transparent.TransparentNodeElement.ghostPort]) joins the machine itself.
     */
    private fun connectToGhostPort(dir: Direction) {
        val p = intArrayOf(coordinate.x, coordinate.y, coordinate.z)
        dir.applyTo(p, 1)
        val ghost = Eln.ghostManager.getGhost(Coordinate(p[0], p[1], p[2], coordinate.dimension)) ?: return
        val ownerAt = ghost.observatorCoordonate ?: return
        val owner = NodeManager.instance!!.getNodeFromCoordonate(ownerAt) as? mods.eln.node.transparent.TransparentNode ?: return
        if (!owner.connected) return
        val element = owner.element ?: return
        for (lrdu in LRDU.values()) {
            val key = element.ghostPort(p[0] - ownerAt.x, p[1] - ownerAt.y, p[2] - ownerAt.z, dir.inverse, lrdu.inverseIfLR()) ?: continue
            tryConnectTwoNode(this, dir, lrdu, owner, key.first, key.second)
        }
    }

    open fun disconnectJob() {
        for (c in nodeConnectionList) {
            if (c.N1 !== this) {
                c.N1.nodeConnectionList.remove(c)
                c.N1.needPublish = true
                c.N1.lrduCubeMask[c.dir1, c.lrdu1] = false
            }
            if (c.N2 !== this) {
                c.N2.nodeConnectionList.remove(c)
                c.N2.needPublish = true
                c.N2.lrduCubeMask[c.dir2, c.lrdu2] = false
            }
            c.destroy()
        }
        lrduCubeMask.clear()
        nodeConnectionList.clear()
    }

    open fun externalDisconnect(side: Direction?, lrdu: LRDU?) {}
    open fun newConnectionAt(connection: NodeConnection?, isA: Boolean) {}
    open fun connectInit() {
        lrduCubeMask.clear()
        nodeConnectionList.clear()
    }

    /** When it was loaded from the save (0 if placed), to hold back the alarms of a machine just loaded. */
    var loadedAt = 0L
        private set

    fun connect() {
        if (isAdded) {
            disconnect()
        }
        connectInit()
        connectJob()
        isAdded = true
        needPublish = true
    }

    fun disconnect() {
        if (!isAdded) {
            println("Node destroy error already destroy")
            return
        }
        disconnectJob()
        isAdded = false
    }

    open fun nodeAutoSave(): Boolean {
        return true
    }

    open fun readFromNBT(nbt: CompoundTag) {
        coordinate.readFromNBT(nbt, "c")
        neighborOpaque = nbt.getByte("NBOpaque")
        loadedAt = System.currentTimeMillis()
        placedBy = if (nbt.hasUUID("elnOwner")) nbt.getUUID("elnOwner") else null
        neighborWrapable = nbt.getByte("NBWrap")
        initialized = true
    }

    open fun writeToNBT(nbt: CompoundTag) {
        coordinate.writeToNBT(nbt, "c")
        nbt.putByte("NBOpaque", neighborOpaque)
        placedBy?.let { nbt.putUUID("elnOwner", it) }
        nbt.putByte("NBWrap", neighborWrapable)
    }

    open fun multiMeterString(side: Direction): String {
        return ""
    }

    open fun thermoMeterString(side: Direction): String {
        return ""
    }

    open fun readConfigTool(side: Direction?, tag: CompoundTag?, invoker: Player?): Boolean {
        return false
    }

    open fun writeConfigTool(side: Direction?, tag: CompoundTag?, invoker: Player?): Boolean {
        return false
    }

    private fun isINodeProcess(process: IProcess): Boolean {
        for (c in process.javaClass.interfaces) {
            if (c == INBTTReady::class.java) return true
        }
        return false
    }

    @JvmField
    var needNotify = false
    open fun publishSerialize(stream: DataOutputStream) {}
    fun preparePacketForClient(stream: DataOutputStream) {
        try {
            stream.writeByte(Eln.packetForClientNode.toInt())
            stream.writeInt(coordinate.x)
            stream.writeInt(coordinate.y)
            stream.writeInt(coordinate.z)
            stream.writeInt(coordinate.dimension)
            stream.writeUTF(nodeUuid!!)
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    fun sendPacketToClient(bos: ByteArrayOutputStream?, player: ServerPlayer?) {
        Utils.sendPacketToClient(bos!!, player!!)
    }

    /** Players that have the chunk this node is in. */
    private fun watchingPlayers(): List<ServerPlayer> {
        val world = serverLevelOrNull(coordinate.dimension) ?: return emptyList()
        return world.chunkSource.chunkMap.getPlayers(ChunkPos(BlockPos(coordinate.x, coordinate.y, coordinate.z)), false)
    }

    @JvmOverloads
    fun sendPacketToAllClient(bos: ByteArrayOutputStream?, range: Double = 100000.0) {
        for (player in watchingPlayers()) {
            if (coordinate.distanceTo(player) > range) continue
            Utils.sendPacketToClient(bos!!, player)
        }
    }

    val publishPacket: ByteArrayOutputStream?
        get() {
            val bos = ByteArrayOutputStream(64)
            val stream = DataOutputStream(bos)
            try {
                stream.writeByte(Eln.packetNodeSingleSerialized.toInt())
                stream.writeInt(coordinate.x)
                stream.writeInt(coordinate.y)
                stream.writeInt(coordinate.z)
                stream.writeInt(coordinate.dimension)
                stream.writeUTF(nodeUuid!!)
                publishSerialize(stream)
                return bos
            } catch (e: IOException) {
                e.printStackTrace()
            }
            return null
        }

    fun publishToAllPlayer() {
        val players = watchingPlayers()
        if (players.isNotEmpty()) {
            val packet = publishPacket
            if (packet != null) for (player in players) Utils.sendPacketToClient(packet, player)
        }
        if (needNotify) {
            needNotify = false
            notifyNeighbor()
        }
        needPublish = false
    }

    fun publishToPlayer(player: ServerPlayer?) {
        Utils.sendPacketToClient(publishPacket!!, player!!)
    }

    /** Whether the node is still there, with the player next to it. */
    fun isUsableBy(player: Player): Boolean {
        if (isDestructing || NodeManager.instance!!.getNodeFromCoordonate(coordinate) !== this) return false
        if (player.dimension != coordinate.dimension) return false
        return player.distanceToSqr(coordinate.x + 0.5, coordinate.y + 0.5, coordinate.z + 0.5) < MAX_USE_DISTANCE * MAX_USE_DISTANCE
    }

    fun dropItem(itemStack: ItemStack?) {
        if (itemStack == null) return
        Utils.dropItem(itemStack, coordinate)
    }

    fun dropInventory(inventory: IInventory?) {
        if (inventory == null) return
        for (idx in 0 until inventory.sizeInventory) {
            val stack = inventory.getStackInSlot(idx) ?: continue
            // Someone may still be looking at it.
            inventory.setInventorySlotContents(idx, null)
            dropItem(stack)
        }
    }

    abstract fun initializeFromNBT()
    open fun globalBoot() {}
    fun needPublish() {
        needPublish = true
    }

    open fun unload() {
        disconnect()
    }

    companion object {
        /** How far bulk pasting of the config copy tool reaches, in blocks. */
        const val BULK_RANGE = 8

        /** Machines can be several blocks big. */
        private const val MAX_USE_DISTANCE = 16.0
        const val maskElectricalPower = 1 shl 0
        const val maskThermal = 1 shl 1
        const val maskElectricalGate = 1 shl 2
        const val maskElectricalAll = maskElectricalPower or maskElectricalGate
        const val maskElectricalInputGate = maskElectricalGate
        const val maskElectricalOutputGate = maskElectricalGate
        const val maskWire = 0
        const val maskElectricalWire = 1 shl 3
        const val maskThermalWire = maskWire + maskThermal
        const val maskSignal = 1 shl 9
        const val maskRs485 = 1 shl 10
        const val maskSignalBus = 1 shl 11
        const val maskConduit = 1 shl 12
        /** Power bundle cables; power cables have it too, so a bundle joins cables but no machine. */
        const val maskPowerBundle = 1 shl 13
        const val maskColorData = 0xF shl 16
        const val maskColorShift = 16
        const val maskColorCareShift = 20
        const val maskColorCareData = 1 shl 20
        /** Supply cables and busways: heavy feeders, for what makes, stores or distributes power. */
        const val maskHeavyFeeder = 1 shl 21
        /** Machines that only use power (see [Feeders]): no heavy feeder joins them. */
        const val maskRefusesFeeder = 1 shl 22
        const val networkSerializeUFactor = 10.0
        const val networkSerializeIFactor = 100.0
        const val networkSerializeTFactor = 10.0
        var teststatic = 0
        @JvmStatic
        fun isBlockWrappable(block: Block, w: Level?, x: Int, y: Int, z: Int): Boolean {
            if (block.isReplaceable(w, x, y, z)) return true
            if (block === Blocks.AIR) return true
            if (block === Eln.sixNodeBlock) return true
            if (block is GhostBlock) return true
            if (block === Blocks.TORCH) return true
            if (block === Blocks.REDSTONE_TORCH) return true
            if (block === Blocks.WALL_TORCH) return true
            if (block === Blocks.REDSTONE_WALL_TORCH) return true
            return block === Blocks.REDSTONE_WIRE
        }

        var beepUploaded = SoundCommand("eln:beep_accept_2").smallRange()
        var beepDownloaded = SoundCommand("eln:beep_accept").smallRange()
        var beepError = SoundCommand("eln:beep_error").smallRange()

        fun tryConnectTwoNode(nodeA: NodeBase, directionA: Direction, lrduA: LRDU, nodeB: NodeBase, directionB: Direction, lrduB: LRDU) {
            val mskA = nodeA.getSideConnectionMask(directionA, lrduA)
            val mskB = nodeB.getSideConnectionMask(directionB, lrduB)
            if (compareConnectionMask(mskA, mskB)) {
                val eCon: ElectricalConnection?
                val tCon: ThermalConnection?
                val nodeConnection = NodeConnection(nodeA, directionA, lrduA, nodeB, directionB, lrduB)
                nodeA.nodeConnectionList.add(nodeConnection)
                nodeB.nodeConnectionList.add(nodeConnection)
                nodeA.needPublish = true
                nodeB.needPublish = true
                nodeA.lrduCubeMask[directionA, lrduA] = true
                nodeB.lrduCubeMask[directionB, lrduB] = true
                nodeA.newConnectionAt(nodeConnection, true)
                nodeB.newConnectionAt(nodeConnection, false)
                var eLoad: ElectricalLoad?
                if (nodeA.getElectricalLoad(directionA, lrduA, mskB).also { eLoad = it } != null) {
                    val otherELoad = nodeB.getElectricalLoad(directionB, lrduB, mskA)
                    if (otherELoad != null) {
                        eCon = ElectricalConnection(eLoad, otherELoad)
                        Eln.simulator.addElectricalComponent(eCon)
                        nodeConnection.addConnection(eCon)
                    }
                }
                var tLoad: ThermalLoad?
                if (nodeA.getThermalLoad(directionA, lrduA, mskB).also { tLoad = it } != null) {
                    val otherTLoad = nodeB.getThermalLoad(directionB, lrduB, mskA)
                    if (otherTLoad != null) {
                        tCon = ThermalConnection(tLoad, otherTLoad)
                        Eln.simulator.addThermalConnection(tCon)
                        nodeConnection.addConnection(tCon)
                    }
                }
            }
        }

        @JvmStatic
        fun compareConnectionMask(mask1: Int, mask2: Int): Boolean {
            if (mask1 and maskHeavyFeeder != 0 && mask2 and maskRefusesFeeder != 0) return false
            if (mask2 and maskHeavyFeeder != 0 && mask1 and maskRefusesFeeder != 0) return false
            if (mask1 and 0xFFFF and (mask2 and 0xFFFF) == 0) return false
            if (mask1 and maskColorCareData and (mask2 and maskColorCareData) == 0) return true
            return mask1 and maskColorData == mask2 and maskColorData
        }
    }

    init {
        coordinate = Coordinate()
    }
}
