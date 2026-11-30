package mods.eln.simplenode.energyconverter

import mods.eln.Other
import mods.eln.compat.*
import mods.eln.misc.Direction
import mods.eln.node.simple.SimpleNodeEntity
import mods.eln.registration.SingleNodeRegistration
import net.minecraft.client.gui.screens.Screen
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.neoforged.fml.ModList
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.energy.IEnergyStorage
import java.io.DataInputStream
import java.io.IOException

/**
 * Turns electrical power into NeoForge energy (FE) for the machine behind it: AE2's energy acceptor and controller
 * blocks, the Refined Storage controller, and anything else that takes FE. The power comes in on its front (the block
 * state's facing), the FE goes out of its back, the face opposite, and nowhere else.
 */
class EnergyConverterElnToOtherEntity(pos: BlockPos, state: BlockState) :
    SimpleNodeEntity(SingleNodeRegistration.energyConverter, pos, state, EnergyConverterElnToOtherNode.getNodeUuidStatic()) {
    /** On the client: what the server published. */
    @JvmField var powerLimit = 0.0
    @JvmField var maxPower = 0.0
    @JvmField var drawPower = 0.0
    @JvmField var demand = 0.0
    @JvmField var feeding = ""

    @JvmField
    var hasChanges = false

    private var ticks = 0

    override fun newGuiDraw(side: Direction, player: Player): Screen = EnergyConverterElnToOtherGui(this)

    override fun serverPublishUnserialize(stream: DataInputStream) {
        super.serverPublishUnserialize(stream)
        try {
            powerLimit = stream.readDouble()
            maxPower = stream.readDouble()
            drawPower = stream.readDouble()
            demand = stream.readDouble()
            feeding = stream.readUTF()
            hasChanges = true
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    private val converter: EnergyConverterElnToOtherNode?
        get() = if (level?.isClientSide != false) null else node as? EnergyConverterElnToOtherNode

    /** Other mods may also draw the energy themselves. */
    val energyStorage: IEnergyStorage = object : IEnergyStorage {
        override fun receiveEnergy(toReceive: Int, simulate: Boolean): Int = 0

        override fun extractEnergy(toExtract: Int, simulate: Boolean): Int {
            val node = converter ?: return 0
            val extract = minOf(toExtract, energyStored).coerceAtLeast(0)
            if (!simulate) node.drawEnergy(extract.toDouble(), Other.wattsToRf)
            return extract
        }

        override fun getEnergyStored(): Int = converter?.availableEnergyInModUnits(Other.wattsToRf)?.toInt()?.coerceAtLeast(0) ?: 0
        override fun getMaxEnergyStored(): Int = converter?.let { (it.energyBufferMax * Other.wattsToRf).toInt() } ?: 0
        override fun canExtract(): Boolean = true
        override fun canReceive(): Boolean = false
    }

    /** The face the FE goes out of: its back, opposite its front. */
    val outputSide: net.minecraft.core.Direction
        get() = blockState.getValue(BlockStateProperties.FACING).opposite

    /** Its energy, to a machine on its back (or to a query with no side); nothing on its other faces. */
    fun energyStorageFor(side: net.minecraft.core.Direction?): IEnergyStorage? =
        if (side == null || side == outputSide) energyStorage else null

    /** Offers the buffered energy to the machine on its back, at most its limit. */
    fun pushEnergy() {
        val node = converter ?: return
        val level = level ?: return
        val sides = listOf(outputSide).mapNotNull { d ->
            level.getCapability(Capabilities.EnergyStorage.BLOCK, blockPos.relative(d), d.opposite)?.let { d to it }
        }.filter { it.second.canReceive() }
        if (ticks++ % 20 == 0) node.feeding = sides.map { modName(it.first) }.distinct().joinToString(", ")
        push(node, sides.map { it.second })
    }

    private fun modName(d: net.minecraft.core.Direction): String {
        val block = level?.getBlockState(blockPos.relative(d))?.block ?: return ""
        val mod = BuiltInRegistries.BLOCK.getKey(block).namespace
        return ModList.get().getModContainerById(mod).map { it.modInfo.displayName }.orElse(mod)
    }

    companion object {
        /** Offers what [node] has, within its limit for a tick, to [sinks] in equal shares; returns the FE given. */
        @JvmStatic
        fun push(node: EnergyConverterElnToOtherNode, sinks: List<IEnergyStorage>): Int {
            if (sinks.isEmpty()) return 0
            val perTick = node.limit / 20 * Other.wattsToRf
            val available = minOf(node.availableEnergyInModUnits(Other.wattsToRf), perTick)
            val share = (available / sinks.size).toInt()
            if (share <= 0) return 0
            var used = 0
            for (sink in sinks) used += sink.receiveEnergy(share, false)
            if (used > 0) node.drawEnergy(used.toDouble(), Other.wattsToRf)
            return used
        }
    }
}
