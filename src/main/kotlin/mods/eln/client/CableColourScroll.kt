package mods.eln.client

import mods.eln.Eln
import mods.eln.item.CableColour
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.client.event.InputEvent
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

/** Sneaking with cables in hand, the mouse wheel picks the colour they are placed with, instead of the hotbar slot. */
class CableColourScroll {
    @SubscribeEvent
    fun onScroll(event: InputEvent.MouseScrollingEvent) {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return
        if (mc.screen != null || !player.isShiftKeyDown) return
        val stack = player.mainHandItem
        if (!CableColour.paintable(stack)) return
        event.isCanceled = true
        val step = if (event.scrollDeltaY > 0) -1 else 1
        val colour = (CableColour.of(stack) + step + 16) % 16
        // Shown at once; the server keeps it on the stack.
        CableColour.set(stack, colour)
        val bos = ByteArrayOutputStream()
        val out = DataOutputStream(bos)
        out.writeByte(Eln.packetCableColour.toInt())
        out.writeByte(colour)
        mods.eln.misc.UtilsClient.sendPacketToServer(bos)
        player.displayClientMessage(Component.literal(CableColour.name(colour)), true)
    }
}
