package mods.eln.sixnode.hub;

import mods.eln.gui.ISlotSkin.SlotSkin;
import mods.eln.misc.BasicContainer;
import mods.eln.node.six.SixNodeItemSlot;
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor;
import net.minecraft.world.entity.player.Player;
import mods.eln.compat.IInventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import static mods.eln.i18n.I18N.tr;

public class HubContainer extends BasicContainer {

    public static final int cableSlotId = 0;

    public HubContainer(Player player, IInventory inventory) {
        super(player, inventory, new Slot[]{
            new PlainCableSlot(inventory, cableSlotId + 0, 176 / 2 + 80 / 2 + 2, 134 / 2 - 9),
            new PlainCableSlot(inventory, cableSlotId + 1, 176 / 2 - 80 / 2 - 20, 134 / 2 - 9),
            new PlainCableSlot(inventory, cableSlotId + 2, 176 / 2 - 9, 134 / 2 + 80 / 2 + 2),
            new PlainCableSlot(inventory, cableSlotId + 3, 176 / 2 - 9, 134 / 2 - 80 / 2 - 20),
            //		new SixNodeItemSlot(inventory, cableSlotId + 4, 176 / 4 + 18 * 4 - 8, 8, 1, new Class[]{ElectricalCableDescriptor.class}, SlotSkin.medium, new String[]{"Electrical Cable Slot"}),
            //		new SixNodeItemSlot(inventory, cableSlotId + 5, 176 / 4 + 18 * 5 - 8, 8, 1, new Class[]{ElectricalCableDescriptor.class}, SlotSkin.medium, new String[]{"Electrical Cable Slot"})
        });
    }

    /**
     * A plain cable: no supply cable (or busway, whose class it is not), which would let a feeder reach a machine
     * through the Hub. Feeders cross on a Feeder Crossover.
     */
    static class PlainCableSlot extends SixNodeItemSlot {
        PlainCableSlot(IInventory inventory, int slot, int x, int y) {
            super(inventory, slot, x, y, 1, new Class[]{ElectricalCableDescriptor.class}, SlotSkin.medium,
                new String[]{tr("Electrical cable slot"), tr("Feeders cross on a Feeder Crossover")});
        }

        @Override
        public boolean mayPlace(ItemStack itemStack) {
            return super.mayPlace(itemStack) && !HubElement.isFeeder(itemStack);
        }
    }
}
