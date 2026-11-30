package mods.eln.transparentnode.battery

import mods.eln.compat.*

import mods.eln.compat.client.GL11
import mods.eln.misc.Direction
import mods.eln.misc.UtilsClient
import mods.eln.misc.LRDUMask
import mods.eln.misc.ModelScreen
import mods.eln.i18n.I18N.tr
import mods.eln.node.transparent.TransparentNodeDescriptor
import mods.eln.node.transparent.TransparentNodeElementInventory
import mods.eln.node.transparent.TransparentNodeElementRender
import mods.eln.node.transparent.TransparentNodeEntity
import net.minecraft.client.gui.screens.Screen
import net.minecraft.world.entity.player.Player
import java.io.DataInputStream
import java.io.IOException

class BatteryRender(tileEntity: TransparentNodeEntity, descriptor: TransparentNodeDescriptor) : TransparentNodeElementRender(tileEntity, descriptor) {
    var energy = 0f
    var life = 0f
    var descriptor: BatteryDescriptor = descriptor as BatteryDescriptor
    var plus = false
    var minus = false
    var lrdu = LRDUMask()
    var power = 0f

    var vented = false
    /** 0 to 1, as the cells near their heat limit. */
    var heat = 0f
    /** Managed by a BMS, built in or in the addon slot, and whether it has cut the cells off. */
    var hasBms = false
    var bmsOpen = false

    override val inventory = TransparentNodeElementInventory(if (this.descriptor.builtInBms) 0 else 1, 1, this)

    override fun draw() {
        front?.glRotateXnRef()
        if (vented) {
            // Glowing red hot, pulsing.
            val pulse = 0.8f + 0.2f * Math.sin(System.currentTimeMillis() / 250.0).toFloat()
            UtilsClient.disableLight()
            GL11.glColor4f(1f, 0.3f * pulse, 0.15f * pulse, 1f)
            descriptor.draw(plus, minus)
            UtilsClient.enableLight()
            GL11.glColor4f(1f, 1f, 1f, 1f)
        } else if (heat > 0) {
            GL11.glColor4f(1f, 1f - 0.55f * heat, 1f - 0.65f * heat, 1f)
            descriptor.draw(plus, minus)
            GL11.glColor4f(1f, 1f, 1f, 1f)
        } else {
            descriptor.draw(plus, minus)
        }
        drawDisplay()
    }

    /** The door's screen, on models that have one: the charge, a bar, what it is doing, its power. */
    private fun drawDisplay() {
        val screen = descriptor.display ?: return
        val full = descriptor.electricalStdEnergy * life
        val charge = if (full > 0) (energy / full).coerceIn(0.0, 1.0) else 0.0
        val (status, colour) = when {
            vented -> tr("Vented") to ModelScreen.RED
            bmsOpen -> tr("Cut off") to ModelScreen.RED
            power > 5 -> tr("Discharging") to ModelScreen.AMBER
            power < -5 -> tr("Charging") to ModelScreen.GREEN
            else -> tr("Idle") to ModelScreen.DIM
        }
        val barColour = if (charge < 0.2) ModelScreen.AMBER else ModelScreen.GREEN
        screen.draw(listOf(
            ModelScreen.Row(ModelScreen.percent(charge), barColour, centred = true),
            ModelScreen.Row("", barColour, bar = charge.toFloat()),
            ModelScreen.Row(status, colour, centred = true),
            ModelScreen.Row(ModelScreen.power(Math.abs(power).toDouble()), ModelScreen.GREEN, centred = true),
            ModelScreen.Row(if (heat > 0.5f) tr("Hot") else "", ModelScreen.RED, centred = true)
        ))
    }

    override fun networkUnserialize(stream: DataInputStream) {
        super.networkUnserialize(stream)
        try {
            power = stream.readFloat()
            energy = stream.readFloat()
            life = stream.readShort() / 1000.0f
            lrdu.deserialize(stream)
            vented = stream.readBoolean()
            heat = (stream.readByte().toInt() and 0xFF) / 255f
            hasBms = stream.readBoolean()
            bmsOpen = stream.readBoolean()
            plus = true
            minus = true
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    override fun newGuiDraw(side: Direction, player: Player): Screen {
        return BatteryGuiDraw(player, inventory, this)
    }
}
