package mods.eln.transparentnode.battery

import mods.eln.compat.IInventory
import mods.eln.gui.GuiContainerEln
import mods.eln.gui.GuiHelperContainer
import mods.eln.gui.GuiVerticalProgressBar
import mods.eln.gui.HelperStdContainer
import mods.eln.gui.IGuiObject
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Utils
import net.minecraft.world.entity.player.Player

class BatteryGuiDraw(player: Player, inventory: IInventory, var render: BatteryRender) :
    GuiContainerEln(BatteryContainer(player, inventory)) {
    var energyBar: GuiVerticalProgressBar? = null

    override fun initGui() {
        super.initGui()
        energyBar = newGuiVerticalProgressBar(167 - 16, 8, 16, 35)
        energyBar!!.setColor(0.2f, 0.5f, 0.8f)
    }

    override fun guiObjectEvent(`object`: IGuiObject) {
        super.guiObjectEvent(`object`)
    }

    override fun preDraw(f: Float, x: Int, y: Int) {
        super.preDraw(f, x, y)
        energyBar!!.setValue((render.energy / (render.descriptor.electricalStdEnergy * render.life)).toFloat())
        energyBar!!.setComment(0, Utils.plotPercent(tr("Energy: "), energyBar!!.value).replace(" ", ""))
    }

    override fun postDraw(f: Float, x: Int, y: Int) {
        super.postDraw(f, x, y)
        val str1: String
        var str2: String? = ""
        val p = render.power.toDouble()
        val energyMiss = render.descriptor.electricalStdEnergy * render.life - render.energy
        when {
            Math.abs(p) < 5 -> {
                str1 = tr("No charge")
            }
            p > 0 -> {
                str1 = tr("Discharge")
                str2 = Utils.plotTime("", render.energy / p)
            }
            energyMiss > 0 -> {
                str1 = tr("Charge")
                str2 = Utils.plotTime("", -energyMiss / p)
            }
            else -> {
                str1 = tr("Charged")
            }
        }
        val xDelta = 70
        if (render.descriptor.lifeEnable) {
            drawString(8, 8, tr("Life:"))
            drawString(xDelta, 8, Utils.plotPercentFine("", render.life.toDouble()))
        }
        drawString(8, 17, tr("Energy:"))
        drawString(xDelta, 17,
            Utils.plotValue(render.energy.toDouble(), "J/") + Utils.plotValue(render.descriptor.electricalStdEnergy * render.life, "J"))
        if (render.power >= 0) drawString(8, 26, tr("Power out:")) else drawString(8, 26, tr("Power in:"))
        drawString(xDelta, 26, Utils.plotValue(Math.abs(render.power).toDouble(), "W/") + Utils.plotValue(render.descriptor.electricalStdP, "W"))
        drawString(8, 35, str1)
        drawString(xDelta, 35, str2)
        // With one built in there is no slot: the words go where it would be.
        val bmsX = if (render.descriptor.builtInBms) BatteryContainer.BMS_X else BatteryContainer.BMS_X + 22
        val bmsY = BatteryContainer.BMS_Y + 4
        drawString(bmsX, bmsY, when {
            render.descriptor.builtInBms -> tr("BMS built in")
            render.bmsOpen -> tr("BMS: cells cut off")
            render.hasBms -> tr("BMS: managing the cells")
            else -> tr("No BMS: put one in the slot")
        })
    }

    override fun newHelper(): GuiHelperContainer {
        return HelperStdContainer(this)
    }
}
