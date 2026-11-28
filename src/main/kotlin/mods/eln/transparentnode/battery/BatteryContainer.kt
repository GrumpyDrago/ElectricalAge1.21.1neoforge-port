package mods.eln.transparentnode.battery

import mods.eln.compat.IInventory
import mods.eln.gui.ISlotSkin.SlotSkin
import mods.eln.i18n.I18N.tr
import mods.eln.misc.BasicContainer
import mods.eln.node.six.SixNodeItemSlot
import mods.eln.sixnode.protection.BatteryManagementDescriptor
import net.minecraft.world.entity.player.Player

/**
 * A battery's addon slot: a Battery Management System put in it manages the cells by itself. Batteries with one built
 * in (the containers) take nothing in it.
 */
class BatteryContainer(player: Player, inventory: IInventory, acceptsBms: Boolean = true) : BasicContainer(
    player, inventory,
    arrayOf(
        SixNodeItemSlot(
            inventory, BMS_SLOT, BMS_X, BMS_Y, 1,
            if (acceptsBms) arrayOf<Class<*>>(BatteryManagementDescriptor::class.java) else arrayOf(),
            SlotSkin.medium,
            arrayOf(tr("Battery Management System slot"), tr("Stops discharge when flat,"), tr("charging when full, and overcurrent"))
        )
    )
) {
    companion object {
        const val BMS_SLOT = 0
        const val BMS_X = 8
        const val BMS_Y = 56
    }
}
