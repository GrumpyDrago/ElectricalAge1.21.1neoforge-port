package mods.eln.item

import mods.eln.Eln
import mods.eln.compat.*
import mods.eln.generic.GenericItemUsingDamageDescriptor
import mods.eln.i18n.I18N.tr
import mods.eln.sixnode.genericcable.GenericCableDescriptor
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.SlotAccess
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ClickAction
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.common.util.TriState
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent

/**
 * A spool of cable: up to [CableSpool.MAX_METRES] blocks of one kind of cable in one slot. It lays the cable as the
 * cable itself would, a block a metre; cable is wound on and off it in the inventory, as with a bundle, and cable of
 * its kind that the player picks up (a broken run) winds back onto it. Its paint is the cable's, picked the same way.
 */
class CableSpoolDescriptor(name: String) : GenericItemUsingDamageDescriptor(name) {

    override fun addInformation(itemStack: ItemStack?, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        val metres = if (itemStack == null) 0 else CableSpool.metres(itemStack)
        val cable = itemStack?.let { CableSpool.cable(it, 1) }
        if (metres == 0 || cable == null) {
            list.add(tr("Empty: holds up to %1$ m of one cable.", CableSpool.MAX_METRES))
        } else {
            list.add(tr("%1$ of %2$ m of %3$", metres, CableSpool.MAX_METRES, cable.plainName))
            val colour = CableColour.of(itemStack)
            if (colour != 0) list.add(tr("Placed painted: %1$", CableColour.name(colour)))
        }
        list.addAll(tr("Use it to lay its cable, a metre a block.\nClick cable onto it to wind it on; right-click\nit onto an empty slot to take a stack off.\nCable of its kind you pick up winds back on.").split("\n"))
    }

    override fun displayName(stack: ItemStack): String? {
        val cable = CableSpool.cable(stack, 1) ?: return null
        return tr("%1$ Spool", cable.plainName)
    }

    override fun barWidth(stack: ItemStack): Int? {
        val metres = CableSpool.metres(stack)
        if (metres == 0) return null
        return (13 * metres / CableSpool.MAX_METRES).coerceIn(1, 13)
    }

    override fun barColour(stack: ItemStack): Int = 0xD87F33

    /** Lays a metre of its cable where the cable itself would go. */
    override fun onItemUse(stack: ItemStack?, player: Player?, world: Level?, x: Int, y: Int, z: Int, side: Int, vx: Float, vy: Float, vz: Float): Boolean {
        if (stack == null || player == null || world == null) return false
        val one = CableSpool.cable(stack, 1) ?: return false
        if (world.isClientSide) return Eln.sixNodeItem.canPlaceItemBlockOnSide(world, x, y, z, side, player, one)
        val done = Eln.sixNodeItem.onItemUse(one, player, world, x, y, z, side)
        // Placing uses the stack it is given up, unless the player is in creative.
        if (one.isEmpty && !player.isCreative) CableSpool.take(stack, 1)
        return done
    }

    /** This spool on the cursor, right-clicked on a slot: a stack off it into an empty slot, or the cable there onto it. */
    override fun clickedOnSlot(stack: ItemStack, slot: Slot, action: ClickAction, player: Player): Boolean {
        if (action != ClickAction.SECONDARY) return false
        val there = slot.item
        if (there.isEmpty) {
            if (CableSpool.metres(stack) == 0 || !slot.mayPlace(CableSpool.cable(stack, 1)!!)) return false
            val rest = slot.safeInsert(CableSpool.take(stack, CableSpool.STACK))
            CableSpool.wind(stack, rest)
            player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 0.8f + player.level().random.nextFloat() * 0.4f)
            return true
        }
        if (!CableSpool.accepts(stack, there)) return false
        val room = CableSpool.MAX_METRES - CableSpool.metres(stack)
        if (room > 0) {
            CableSpool.wind(stack, slot.safeTake(there.count, room, player))
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 0.8f + player.level().random.nextFloat() * 0.4f)
        }
        return true
    }

    /** Cable on the cursor clicked on this spool winds onto it; an empty cursor right-clicked on it takes a stack off. */
    override fun clickedWith(stack: ItemStack, carried: ItemStack, slot: Slot, action: ClickAction, player: Player, cursor: SlotAccess): Boolean {
        if (!slot.allowModification(player)) return false
        if (!carried.isEmpty) {
            if (!CableSpool.accepts(stack, carried)) return false
            if (CableSpool.wind(stack, carried) > 0) {
                slot.setChanged()
                player.playSound(SoundEvents.BUNDLE_INSERT, 0.8f, 0.8f + player.level().random.nextFloat() * 0.4f)
            }
            return true
        }
        if (action != ClickAction.SECONDARY || CableSpool.metres(stack) == 0) return false
        cursor.set(CableSpool.take(stack, CableSpool.STACK))
        slot.setChanged()
        player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8f, 0.8f + player.level().random.nextFloat() * 0.4f)
        return true
    }
}

/** What a cable spool holds, and winding cable on and off it. */
object CableSpool {
    const val MAX_METRES = 256
    /** As much as comes off at once: a stack of cable. */
    const val STACK = 64
    private const val CABLE = "cable"
    private const val METRES = "metres"

    fun isSpool(stack: ItemStack?): Boolean =
        stack != null && !stack.isEmpty && GenericItemUsingDamageDescriptor.getDescriptor(stack) is CableSpoolDescriptor

    /** Whether [stack] is cable a spool can hold. */
    fun isCable(stack: ItemStack): Boolean = !stack.isEmpty && Eln.sixNodeItem.getDescriptor(stack) is GenericCableDescriptor

    fun metres(spool: ItemStack): Int = spool.tagCompound?.getInt(METRES) ?: 0

    private fun cableItem(spool: ItemStack): Item? {
        if (metres(spool) == 0) return null
        val id = spool.tagCompound?.getString(CABLE) ?: return null
        val rl = ResourceLocation.tryParse(id) ?: return null
        return BuiltInRegistries.ITEM.getOptional(rl).orElse(null)
    }

    /** [count] of the spool's cable, painted as it is (it is not taken off), or null if it is empty. */
    fun cable(spool: ItemStack, count: Int): ItemStack? {
        val item = cableItem(spool) ?: return null
        val stack = ItemStack(item, count)
        CableColour.set(stack, CableColour.of(spool))
        return stack
    }

    /** Whether [cable] can wind onto [spool]: an empty one takes any cable, one in use only its own. */
    fun accepts(spool: ItemStack, cable: ItemStack): Boolean {
        if (!isSpool(spool) || !isCable(cable)) return false
        val own = cableItem(spool) ?: return true
        return cable.item === own
    }

    /** Winds as much of [cable] as fits onto [spool], taking it from [cable]; returns how much. */
    fun wind(spool: ItemStack, cable: ItemStack): Int {
        if (cable.isEmpty || !accepts(spool, cable)) return 0
        val had = metres(spool)
        val n = minOf(cable.count, MAX_METRES - had)
        if (n <= 0) return 0
        spool.updateTag {
            if (had == 0) {
                it.putString(CABLE, BuiltInRegistries.ITEM.getKey(cable.item).toString())
                // An empty spool takes the paint of the first cable wound on; after, the spool's own is kept.
                val colour = CableColour.of(cable)
                if (colour == 0) it.remove(CableColour.KEY) else it.putInt(CableColour.KEY, colour)
            }
            it.putInt(METRES, had + n)
        }
        cable.shrink(n)
        return n
    }

    /** Takes up to [count] metres off [spool], as cable; empty if there was none. */
    fun take(spool: ItemStack, count: Int): ItemStack {
        val out = cable(spool, 1) ?: return ItemStack.EMPTY
        val had = metres(spool)
        val n = minOf(count, had)
        out.count = n
        spool.updateTag {
            if (had - n == 0) {
                it.remove(METRES)
                it.remove(CABLE)
            } else {
                it.putInt(METRES, had - n)
            }
        }
        if (spool.tagCompound?.isEmpty == true) spool.tagCompound = null
        return out
    }

    /** Winds [cable] onto the spools of its kind the player carries, as far as they have room; it keeps the rest. */
    fun windIntoInventory(player: Player, cable: ItemStack) {
        if (!isCable(cable)) return
        val inventory = player.inventory
        for (i in 0 until inventory.containerSize) {
            if (cable.isEmpty) return
            val s = inventory.getItem(i)
            if (isSpool(s) && metres(s) > 0 && accepts(s, cable)) wind(s, cable)
        }
        inventory.setChanged()
    }

    /** Gives [cable] to the player: onto their spools of its kind first, the rest as it is. */
    fun give(player: Player, cable: ItemStack) {
        val rest = cable.copy()
        windIntoInventory(player, rest)
        if (!rest.isEmpty && !player.inventory.add(rest)) player.drop(rest, false)
    }

    /** How many metres of [cable]'s kind the player carries on spools. */
    fun metresCarried(player: Player, cable: ItemStack): Int {
        val inventory = player.inventory
        var total = 0
        for (i in 0 until inventory.containerSize) {
            val s = inventory.getItem(i)
            if (isSpool(s) && cableItem(s) === cable.item) total += metres(s)
        }
        return total
    }

    /** Takes up to [count] metres of [cable]'s kind off the player's spools; returns how many it took. */
    fun takeCarried(player: Player, cable: ItemStack, count: Int): Int {
        val inventory = player.inventory
        var left = count
        for (i in 0 until inventory.containerSize) {
            if (left == 0) break
            val s = inventory.getItem(i)
            if (isSpool(s) && cableItem(s) === cable.item) left -= take(s, left).count
        }
        inventory.setChanged()
        return count - left
    }

    /** Cable the player walks over (a run they broke) winds onto their spools of its kind before their inventory. */
    @SubscribeEvent
    fun onPickup(event: ItemEntityPickupEvent.Pre) {
        val entity = event.itemEntity
        if (entity.hasPickUpDelay() || event.canPickup() == TriState.FALSE) return
        val stack = entity.item
        if (!isCable(stack)) return
        val before = stack.count
        windIntoInventory(event.player, stack)
        val wound = before - stack.count
        if (wound == 0) return
        event.player.take(entity, wound)
        if (stack.isEmpty) {
            entity.discard()
            event.setCanPickup(TriState.FALSE)
        }
    }
}
