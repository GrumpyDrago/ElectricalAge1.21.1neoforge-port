package mods.eln.simplenode.energyconverter

import mods.eln.gui.GuiHelper
import mods.eln.gui.GuiScreenEln
import mods.eln.gui.GuiTextFieldEln
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Utils

/** Its power limit, and what it draws and for what. */
class EnergyConverterElnToOtherGui(var render: EnergyConverterElnToOtherEntity) : GuiScreenEln() {
    private lateinit var limit: GuiTextFieldEln

    override fun initGui() {
        super.initGui()
        limit = newGuiTextField(110, 8, 70)
        limit.setObserver(this)
        limit.setComment(tr("The most it draws, in W.\nIt draws only what the machines\nbeside it take.").split("\n").toTypedArray())
        sync()
    }

    private fun sync() {
        limit.setText(render.powerLimit.toInt().toString())
        render.hasChanges = false
    }

    override fun textFieldNewValue(textField: GuiTextFieldEln, value: String) {
        val watts = value.trim().toDoubleOrNull() ?: return
        render.sender.clientSendDouble(NetworkType.SET_LIMIT.id, watts)
    }

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        if (render.hasChanges && !limit.isFocused) sync()
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        helper.drawString(8, 10, 0x404040, tr("Power limit (W)"))
        helper.drawString(8, 26, 0x404040, tr("At most: %1$", Utils.plotPower("", render.maxPower).trim()))
        helper.drawString(8, 40, 0x404040, tr("Drawing: %1$", Utils.plotPower("", render.drawPower).trim()))
        helper.drawString(8, 54, 0x404040, tr("Taken: %1$", Utils.plotPower("", render.demand).trim()))
        helper.drawString(8, 68, 0x404040, if (render.feeding.isEmpty()) tr("Feeding: nothing") else tr("Feeding: %1$", render.feeding))
    }

    override fun newHelper(): GuiHelper {
        return GuiHelper(this, 190, 84)
    }
}
