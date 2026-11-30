package mods.eln.misc

import mods.eln.compat.*
import mods.eln.item.CableSpool

import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerPlayer

/**
 * Contains utilities for dealing with player entities.
 */

/** How many of [stack]'s item the player carries, counting cable on their cable spools. */
fun Player.totalItemsCarried(stack: ItemStack): Int {
    return inventory.items
        .filter { it.isItemEqual(stack) }
        .sumOf { it.count } + CableSpool.metresCarried(this, stack)
}

/** Takes [count] of [stack]'s item from the player: loose ones first, then off their cable spools. */
fun Player.removeMultipleItems(stack: ItemStack, count: Int) {
    if (Utils.isCreative(this as ServerPlayer)) return
    assert(count <= totalItemsCarried(stack))
    var left = count
    try {
        for (invStack in inventory.items.reversed()) {
            if (invStack.isItemEqual(stack)) {
                left -= invStack.split(invStack.count.coerceAtMost(left)).count
                if (left == 0) return
            }
        }
        CableSpool.takeCarried(this, stack, left)
    } finally {
        inventory.setChanged()
        inventoryMenu.broadcastChanges()
    }
}
