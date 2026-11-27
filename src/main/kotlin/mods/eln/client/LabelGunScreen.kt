package mods.eln.client

import mods.eln.i18n.I18N.tr
import mods.eln.item.LabelGunClient
import mods.eln.item.LabelGunDescriptor
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

/** Where a label gun's label is typed. Enter or Done keeps it; Escape leaves it as it was. */
class LabelGunScreen(private val initial: String) : Screen(Component.literal(tr("Label gun"))) {
    private lateinit var box: EditBox

    override fun init() {
        super.init()
        box = EditBox(font, width / 2 - 100, height / 2 - 10, 200, 20, Component.literal(tr("Label")))
        box.setMaxLength(LabelGunDescriptor.MAX_LABEL)
        box.value = initial
        addRenderableWidget(box)
        setInitialFocus(box)
        addRenderableWidget(Button.builder(Component.literal(tr("Done"))) { done() }
            .bounds(width / 2 - 50, height / 2 + 18, 100, 20).build())
    }

    private fun done() {
        LabelGunClient.send(box.value)
        onClose()
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        // Enter keeps the label.
        if (keyCode == 257 || keyCode == 335) {
            done()
            return true
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun render(g: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.render(g, mouseX, mouseY, partialTick)
        g.drawCenteredString(font, tr("The label it prints (empty takes labels off)"), width / 2, height / 2 - 26, 0xFFFFFF)
    }

    override fun isPauseScreen() = false
}
