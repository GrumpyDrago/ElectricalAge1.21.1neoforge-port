package mods.eln.item

import mods.eln.Eln
import mods.eln.compat.*
import mods.eln.generic.GenericItemUsingDamageDescriptor
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Utils
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import java.io.DataInputStream

/**
 * A label gun: use it in the air to type a label, then on any part or machine to print it on, for a sheet of paper
 * from the inventory. The label shows in Jade, SCADA and the grid map; an empty label takes one off, for free.
 */
class LabelGunDescriptor(name: String) : GenericItemUsingDamageDescriptor(name) {
    override fun addInformation(itemStack: ItemStack?, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.addAll(tr("Use it in the air to type a label, then on a\npart or machine to print it on: a sheet of\npaper each. An empty label takes one off.").split("\n"))
        val text = text(itemStack)
        list.add(if (text.isEmpty()) tr("Label: none (takes labels off)") else tr("Label: %1$", text))
    }

    /** In the air: the screen to type the label (on the client). */
    override fun onItemRightClick(s: ItemStack, w: Level, p: Player): ItemStack {
        if (w.isClientSide) LabelGunClient.open(text(s))
        return s
    }

    /** Prints its label on [element]; true if it did something. */
    fun apply(element: Any, player: Player, stack: ItemStack): Boolean {
        val text = text(stack)
        if (text.isEmpty()) {
            if (Labels.of(element).isEmpty()) {
                Utils.addChatMessage(player, tr("Type a label first: use the label gun in the air."))
                return true
            }
            Labels.set(element, "")
            Utils.addChatMessage(player, tr("Label removed."))
            return true
        }
        if (!player.abilities.instabuild && !takePaper(player)) {
            Utils.addChatMessage(player, tr("The label gun needs paper."))
            return true
        }
        Labels.set(element, text)
        mods.eln.misc.Achievements.award(player, mods.eln.misc.Achievements.LABEL_MAKER)
        Utils.addChatMessage(player, tr("Labelled \"%1$\".", text))
        return true
    }

    private fun takePaper(player: Player): Boolean {
        val inv = player.inventory
        for (i in 0 until inv.containerSize) {
            val s = inv.getItem(i)
            if (!s.isEmpty && s.`is`(Items.PAPER)) {
                s.shrink(1)
                return true
            }
        }
        return false
    }

    companion object {
        const val MAX_LABEL = 32

        fun text(stack: ItemStack?): String = stack?.tagCompound?.getString("label") ?: ""

        /** From the client's screen: the label typed, for the label gun in the player's hand. */
        fun receive(stream: DataInputStream, player: ServerPlayer) {
            val text = stream.readUTF().trim().take(MAX_LABEL)
            val stack = player.mainHandItem
            if (GenericItemUsingDamageDescriptor.getDescriptor(stack) !is LabelGunDescriptor) return
            val tag = stack.tagCompound ?: CompoundTag()
            tag.putString("label", text)
            stack.tagCompound = tag
        }
    }
}

/** The client side of the label gun: its screen, kept apart so servers never load it. */
object LabelGunClient {
    fun open(text: String) {
        val mc = net.minecraft.client.Minecraft.getInstance()
        mc.execute { mc.setScreen(mods.eln.client.LabelGunScreen(text)) }
    }

    fun send(text: String) {
        val bos = java.io.ByteArrayOutputStream()
        val out = java.io.DataOutputStream(bos)
        out.writeByte(Eln.packetLabelGunText.toInt())
        out.writeUTF(text)
        mods.eln.misc.UtilsClient.sendPacketToServer(bos)
    }
}
