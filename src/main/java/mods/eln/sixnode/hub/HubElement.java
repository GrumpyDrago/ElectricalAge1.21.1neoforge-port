package mods.eln.sixnode.hub;

import mods.eln.Eln;
import mods.eln.misc.Direction;
import mods.eln.misc.LRDU;
import mods.eln.misc.Utils;
import mods.eln.node.NodeBase;
import mods.eln.node.six.SixNode;
import mods.eln.node.six.SixNodeDescriptor;
import mods.eln.node.six.SixNodeDescriptor;
import mods.eln.node.six.SixNodeElement;
import mods.eln.node.six.SixNodeElementInventory;
import mods.eln.sim.ElectricalLoad;
import mods.eln.sim.ThermalLoad;
import mods.eln.sim.mna.component.Component;
import mods.eln.sim.mna.component.Resistor;
import mods.eln.sim.nbt.NbtElectricalLoad;
import mods.eln.sim.process.destruct.VoltageStateWatchDog;
import mods.eln.sim.process.destruct.WorldExplosion;
import mods.eln.sixnode.electricalcable.ElectricalCableDescriptor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import mods.eln.compat.IInventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class HubElement extends SixNodeElement {

    NbtElectricalLoad[] electricalLoad = new NbtElectricalLoad[4];
    boolean[] connectionGrid = new boolean[]{false, false, false, false, true, true};

    SixNodeElementInventory inventory = new SixNodeElementInventory(4, 64, this);

    public static final byte clientConnectionGridToggle = 1;

    public HubElement(SixNode sixNode, Direction side, SixNodeDescriptor descriptor) {
        super(sixNode, side, descriptor);

        for (int idx = 0; idx < 4; idx++) {
            electricalLoad[idx] = new NbtElectricalLoad("electricalLoad" + idx);
            electricalLoadList.add(electricalLoad[idx]);
        }
    }

    @Override
    public void readFromNBT(@NotNull CompoundTag nbt) {
        super.readFromNBT(nbt);
        for (int idx = 0; idx < 6; idx++) {
            connectionGrid[idx] = nbt.getBoolean("connectionGrid" + idx);
        }
    }

    @Override
    public void writeToNBT(CompoundTag nbt) {
        super.writeToNBT(nbt);
        for (int idx = 0; idx < 6; idx++) {
            nbt.putBoolean("connectionGrid" + idx, connectionGrid[idx]);
        }
    }

    @Override
    public IInventory getInventory() {
        return inventory;
    }

    @Override
    public ElectricalLoad getElectricalLoad(LRDU lrdu, int mask) {
        if (inventory.getStackInSlot(HubContainer.cableSlotId + lrdu.toInt()) != null)
            return electricalLoad[lrdu.toInt()];
        return null;
    }

    @Nullable
    @Override
    public ThermalLoad getThermalLoad(@NotNull LRDU lrdu, int mask) {
        return null;
    }

    /**
     * A side with a plain cable refuses feeders, as the plain cable does; one with a supply cable (from a world made
     * before the Hub stopped taking them) is a feeder's side, joining no machine. So no feeder reaches a machine
     * through a Hub.
     */
    @Override
    public int getConnectionMask(LRDU lrdu) {
        if (getElectricalLoad(lrdu, 0) == null) return 0;
        ElectricalCableDescriptor d = getCableDescriptorFromLrdu(lrdu);
        boolean feeder = d != null && d.heavyFeeder;
        return NodeBase.maskElectricalAll | (feeder ? NodeBase.maskHeavyFeeder : NodeBase.maskRefusesFeeder);
    }

    /** Whether [stack] is a feeder (a supply cable or a busway), which a Hub does not take. */
    public static boolean isFeeder(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !Eln.sixNodeItem.owns(stack.getItem())) return false;
        SixNodeDescriptor d = Eln.sixNodeItem.getDescriptor(stack);
        return d instanceof ElectricalCableDescriptor && ((ElectricalCableDescriptor) d).heavyFeeder;
    }

    @NotNull
    @Override
    public String multiMeterString() {
        return "";
    }

    @NotNull
    @Override
    public String thermoMeterString() {
        return "";
    }

    @Override
    public void networkSerialize(DataOutputStream stream) {
        super.networkSerialize(stream);
        try {
            for (int idx = 0; idx < 4; idx++) {
                Utils.serialiseItemStack(stream, inventory.getStackInSlot(HubContainer.cableSlotId + idx));
            }

            for (int idx = 0; idx < 6; idx++) {
                stream.writeBoolean(connectionGrid[idx]);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void initialize() {
        setup();
        for (int idx = 0; idx < 4; idx++) {
            Eln.applySmallRs(electricalLoad[idx]);
        }
    }

    @Override
    public void inventoryChanged() {
        super.inventoryChanged();
        sixNode.disconnect();
        setup();
        sixNode.connect();
    }

    void setup() {
        slowProcessList.clear();
        WorldExplosion exp = new WorldExplosion(this);
        exp.cableExplosion();

        for (Component c : electricalComponentList) {
            Resistor r = (Resistor) c;
            r.breakConnection();
        }

        electricalComponentList.clear();

        for (LRDU lrdu : LRDU.values()) {
            ElectricalCableDescriptor d = getCableDescriptorFromLrdu(lrdu);
            if (d == null) continue;

            VoltageStateWatchDog watchdog = new VoltageStateWatchDog(electricalLoad[lrdu.toInt()]);
            slowProcessList.add(watchdog);
            watchdog
                .setNominalVoltage(d.electricalNominalVoltage)
                .setDestroys(exp);
        }

        for (int idx = 0; idx < 6; idx++) {
            if (connectionGrid[idx]) {
                LRDU[] lrdu = connectionIdToSide(idx);

                if (inventory.getStackInSlot(HubContainer.cableSlotId + lrdu[0].toInt()) != null && inventory.getStackInSlot(HubContainer.cableSlotId + lrdu[1].toInt()) != null
                    // A feeder and a plain cable are not joined: that would feed machines off the feeder.
                    && getCableDescriptorFromLrdu(lrdu[0]).heavyFeeder == getCableDescriptorFromLrdu(lrdu[1]).heavyFeeder) {
                    Resistor r = new Resistor(electricalLoad[lrdu[0].toInt()], electricalLoad[lrdu[1].toInt()]);
                    r.setResistance(getCableDescriptorFromLrdu(lrdu[0]).electricalRs + getCableDescriptorFromLrdu(lrdu[1]).electricalRs);
                    electricalComponentList.add(r);

                    //ResistorCurrentWatchdog watchdog = new ResistorCurrentWatchdog();
                    //slowProcessList.add(watchdog);
                    /*watchdog
						.set(r)
						.setIAbsMax(Math.min(getCableDescriptorFromLrdu(lrdu[0]).electricalMaximalCurrent, getCableDescriptorFromLrdu(lrdu[1]).electricalMaximalCurrent))
						.set(exp);*/
                }
            }
        }
    }

    ElectricalCableDescriptor getCableDescriptorFromLrdu(LRDU lrdu) {
        ElectricalCableDescriptor cableDescriptor;
        ItemStack cable;
        cable = inventory.getStackInSlot(HubContainer.cableSlotId + lrdu.toInt());
        SixNodeDescriptor descriptor = Eln.sixNodeItem.getDescriptor(cable);
        cableDescriptor = descriptor instanceof ElectricalCableDescriptor ? (ElectricalCableDescriptor) descriptor : null;
        return cableDescriptor;
    }

    static LRDU[] connectionIdToSide(int id) {
        switch (id) {
            case 0:
                return new LRDU[]{LRDU.Left, LRDU.Down};
            case 1:
                return new LRDU[]{LRDU.Right, LRDU.Up};
            case 2:
                return new LRDU[]{LRDU.Down, LRDU.Right};
            case 3:
                return new LRDU[]{LRDU.Up, LRDU.Left};
            case 4:
                return new LRDU[]{LRDU.Left, LRDU.Right};
            case 5:
                return new LRDU[]{LRDU.Down, LRDU.Up};
        }

        return null;
    }

    @Override
    public boolean hasGui() {
        return true;
    }

    @Nullable
    @Override
    public AbstractContainerMenu newContainer(@NotNull Direction side, @NotNull Player player) {
        return new HubContainer(player, inventory);
    }

    @Override
    public boolean onBlockActivated(Player entityPlayer, Direction side, float vx, float vy, float vz) {
        return false;
    }

    @Override
    public void networkUnserialize(DataInputStream stream) {
        super.networkUnserialize(stream);
        try {
            switch (stream.readByte()) {
                case clientConnectionGridToggle:
                    int id = stream.readByte();
                    connectionGrid[id] = !connectionGrid[id];
                    sixNode.disconnect();
                    setup();
                    sixNode.connect();
                    needPublish();
                    break;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
