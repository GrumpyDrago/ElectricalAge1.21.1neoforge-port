package mods.eln.sixnode.electricalcable;

import mods.eln.compat.Mc;

import mods.eln.Eln;
import mods.eln.generic.GenericItemUsingDamageDescriptor;
import mods.eln.i18n.I18N;
import mods.eln.item.BrushDescriptor;
import mods.eln.misc.Direction;
import mods.eln.misc.LRDU;
import mods.eln.misc.Utils;
import mods.eln.node.NodeBase;
import mods.eln.node.six.SixNode;
import mods.eln.node.six.SixNodeDescriptor;
import mods.eln.node.six.SixNodeElement;
import mods.eln.sim.ElectricalLoad;
import mods.eln.sim.ThermalLoad;
import mods.eln.sim.nbt.NbtElectricalLoad;
import mods.eln.sim.nbt.NbtThermalLoad;
import mods.eln.sim.process.destruct.ThermalLoadWatchDog;
import mods.eln.sim.process.destruct.VoltageStateWatchDog;
import mods.eln.sim.process.destruct.WorldExplosion;
import mods.eln.sim.process.heater.ElectricalLoadHeatThermalLoad;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class ElectricalCableElement extends SixNodeElement {

    public ElectricalCableDescriptor descriptor;

    public NbtElectricalLoad electricalLoad = new NbtElectricalLoad("electricalLoad");
    NbtThermalLoad thermalLoad = new NbtThermalLoad("thermalLoad");

    ElectricalLoadHeatThermalLoad heater = new ElectricalLoadHeatThermalLoad(electricalLoad, thermalLoad);
    ThermalLoadWatchDog thermalWatchdog = ambientAwareThermalWatchdog(new ThermalLoadWatchDog(thermalLoad));
    VoltageStateWatchDog voltageWatchdog = new VoltageStateWatchDog(electricalLoad);

    int color;
    int colorCare;

    public ElectricalCableElement(SixNode sixNode, Direction side, SixNodeDescriptor descriptor) {
        super(sixNode, side, descriptor);
        this.descriptor = (ElectricalCableDescriptor) descriptor;
        heater.limitTemperatureRate(this.descriptor.thermalSelfHeatingRateLimit);
        color = 0;
        colorCare = 1;
        electricalLoad.setCanBeSimplifiedByLine(true);
        electricalLoadList.add(electricalLoad);

        if (!this.descriptor.signalWire) {
            thermalLoadList.add(thermalLoad);
            thermalSlowProcessList.add(heater);
            thermalLoad.setAsSlow();
            slowProcessList.add(thermalWatchdog);
            thermalWatchdog
                .setTemperatureLimits(this.descriptor.thermalWarmLimit, this.descriptor.thermalCoolLimit)
                .setDestroys(new WorldExplosion(this).cableExplosion());
        }

        slowProcessList.add(voltageWatchdog);
        voltageWatchdog
            .setNominalVoltage(this.descriptor.electricalNominalVoltage)
            .setDestroys(new WorldExplosion(this).cableExplosion());


    }

    @Override
    public void readFromNBT(@NotNull CompoundTag nbt) {
        super.readFromNBT(nbt);
        byte b = nbt.getByte("color");
        color = b & 0xF;
        colorCare = (b >> 4) & 1;
    }

    @Override
    public void writeToNBT(CompoundTag nbt) {
        super.writeToNBT(nbt);
        nbt.putByte("color", (byte) (color + (colorCare << 4)));
    }

    @Nullable
    @Override
    public ElectricalLoad getElectricalLoad(@NotNull LRDU lrdu, int mask) {
        return electricalLoad;
    }

    @Nullable
    @Override
    public ThermalLoad getThermalLoad(@NotNull LRDU lrdu, int mask) {
        if (!descriptor.signalWire)
            return thermalLoad;
        else
            return null;
    }

    @Override
    public int getConnectionMask(@NotNull LRDU lrdu) {
        // Power cables also join power bundles, on the line of their color.
        int bundle = descriptor.signalWire ? 0 : NodeBase.maskPowerBundle;
        int feeder = descriptor.heavyFeeder ? NodeBase.maskHeavyFeeder : 0;
        return descriptor.getNodeMask() + bundle + feeder /*+ NodeBase.maskElectricalWire*/ + (color << NodeBase.maskColorShift) + (colorCare << NodeBase.maskColorCareShift);
    }

    @Override
    public String multiMeterString() {
        if (!descriptor.signalWire)
            return Utils.plotUIP(electricalLoad.getVoltage(), electricalLoad.getCurrent()) + " " + Utils.plotPower("Cable Power Loss", electricalLoad.getCurrent() * electricalLoad.getCurrent() * electricalLoad.getSerialResistance());
        else
            return Utils.plotSignal(electricalLoad.getVoltage());
    }

    @NotNull
    @Override
    public Map<String, String> getWaila() {
        Map<String, String> info = new HashMap<String, String>();
        if (descriptor.signalWire) {
            info.put(I18N.tr("Signal Voltage"), Utils.plotVolt("", electricalLoad.getVoltage()));
        } else {
            info.put(I18N.tr("Current"), Utils.plotAmpere("", electricalLoad.getCurrent()));
            mods.eln.integration.VoltageDrop.addTo(info, electricalLoad, electricalLoad.getSerialResistance());
            info.put(I18N.tr("Temperature"), plotAmbientCelsius("", thermalLoad.getTemperature()));
            if (Eln.wailaEasyMode) {
                info.put(I18N.tr("Voltage"), Utils.plotVolt("", electricalLoad.getVoltage()));
            }
        }
        // Painted cables only join cables of their colour: say which, as a busway's colour is only on its joints.
        if (color != 0) info.put(I18N.tr("Colour"), mods.eln.item.CableColour.INSTANCE.name(color));
        info.put(I18N.tr("Subsystem Matrix Size"), Utils.renderSubSystemWaila(electricalLoad.getSubSystem()));
        return info;
    }

    @NotNull
    @Override
    public String thermoMeterString() {
        if (!descriptor.signalWire)
            return plotAmbientCelsius("T", thermalLoad.temperatureCelsius);
        else
            return null;
    }

    /** Placed from a stack with a colour picked (sneak and scroll), it comes out painted. */
    @Override
    public void onPlacedFrom(@NotNull ItemStack stack) {
        CompoundTag tag = Mc.getTagCompound(stack);
        if (tag != null && tag.contains(mods.eln.item.CableColour.KEY)) color = tag.getInt(mods.eln.item.CableColour.KEY) & 0xF;
    }

    @Override
    public void networkSerialize(DataOutputStream stream) {
        super.networkSerialize(stream);
        try {
            stream.writeByte(color << 4);
        /*	stream.writeShort((short) (electricalLoad.Uc * NodeBase.networkSerializeUFactor));
	    	stream.writeShort((short) (electricalLoad.getCurrent() * NodeBase.networkSerializeIFactor));
	    	stream.writeShort((short) (thermalLoad.Tc * NodeBase.networkSerializeTFactor));*/
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void initialize() {
        descriptor.applyTo(electricalLoad);
        descriptor.applyTo(thermalLoad);
        //heater.setDeltaTPerSecondMax(30);
    }

    @Override
    public boolean onBlockActivated(Player entityPlayer, Direction side, float vx, float vy, float vz) {
	/*	World w = sixNode.coordonate.world();
		boolean exist = Mc.blockExists(w, 10000, 0, 0);
		int id = w.getBlockId(10000, 0, 0);*/
        ItemStack currentItemStack = Mc.getCurrentEquippedItem(entityPlayer);
        //int i;
        if (Utils.isPlayerUsingWrench(entityPlayer)) {
            colorCare = colorCare ^ 1;
            Utils.addChatMessage(entityPlayer, "Wire color care " + colorCare);
            sixNode.reconnect();
        } else if (currentItemStack != null) {
            Item item = currentItemStack.getItem();

            GenericItemUsingDamageDescriptor gen = GenericItemUsingDamageDescriptor.getDescriptor(currentItemStack);
            if (gen instanceof BrushDescriptor) {
                BrushDescriptor brush = (BrushDescriptor) gen;
                int brushColor = brush.getColor(currentItemStack);
                if (brushColor != color && brush.use(currentItemStack, entityPlayer)) {
                    color = brushColor;
                    sixNode.reconnect();
                }
            }
        }
        return false;
    }
}
