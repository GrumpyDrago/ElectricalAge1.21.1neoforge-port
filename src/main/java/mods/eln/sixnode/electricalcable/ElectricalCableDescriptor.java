package mods.eln.sixnode.electricalcable;

import mods.eln.Eln;
import mods.eln.cable.CableRenderDescriptor;
import mods.eln.misc.RealisticEnum;
import mods.eln.misc.Utils;
import mods.eln.misc.VoltageLevelColor;
import mods.eln.node.NodeBase;
import mods.eln.sim.ElectricalLoad;
import mods.eln.sim.ThermalLoad;
import mods.eln.sim.mna.component.Resistor;
import mods.eln.sim.mna.misc.MnaConst;
import mods.eln.sixnode.genericcable.GenericCableDescriptor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

import static mods.eln.i18n.I18N.tr;

public class ElectricalCableDescriptor extends GenericCableDescriptor {

    public double electricalNominalPowerDropFactor;
    public boolean signalWire;
    /** Supply cables and busways: they do not join machines that only use power (see Feeders). */
    public boolean heavyFeeder;
    /** Its size against the cable of its voltage: -1 light (half the copper), 0 the cable itself, 1 heavy (twice). */
    public int size;

    public double electricalRp = Double.POSITIVE_INFINITY;

    public double electricalRsPerCelcius = 0;

    public double dielectricBreakOhmPerVolt = 0;
    public double dielectricBreakOhm = Double.POSITIVE_INFINITY;
    public double dielectricVoltage = Double.POSITIVE_INFINITY;
    public double dielectricBreakOhmMin = Double.POSITIVE_INFINITY;

    String description = "todo cable";
    public double thermalNominalHeatTime = Eln.cableHeatingTime;

    public ElectricalCableDescriptor(String name, CableRenderDescriptor render, String description, boolean signalWire) {
        super(name, ElectricalCableElement.class, ElectricalCableRender.class);
        thermalRp = 1;
        thermalRs = 1;
        thermalC = 1;
        this.description = description;
        this.render = render;
        this.signalWire = signalWire;
        this.thermalWarmLimit = 100;
        this.thermalCoolLimit = -100;

    }

    public void setPhysicalConstantLikeNormalCable(
        double electricalNominalVoltage, double electricalNominalPower, double electricalNominalPowerDropFactor,
        double electricalMaximalVoltage, double electricalMaximalPower,
        double electricalOverVoltageStartPowerLost,
        double thermalWarmLimit, double thermalCoolLimit,
        double thermalNominalHeatTime, double thermalConductivityTao) {
        this.electricalNominalVoltage = electricalNominalVoltage;
        this.electricalNominalPower = electricalNominalPower;
        this.electricalNominalPowerDropFactor = electricalNominalPowerDropFactor;

        this.thermalWarmLimit = thermalWarmLimit;
        this.thermalCoolLimit = thermalCoolLimit;
        this.electricalMaximalVoltage = electricalMaximalVoltage;

        electricalRp = MnaConst.highImpedance;
        double electricalNorminalI = electricalNominalPower / electricalNominalVoltage;
        electricalRs = (electricalNominalPower * electricalNominalPowerDropFactor) / electricalNorminalI / electricalNorminalI / 2;
        //electricalC = Eln.simulator.getMinimalElectricalC(electricalNominalRs, electricalRp);

        electricalNominalPower = electricalMaximalPower / electricalNominalVoltage;
        double thermalMaximalPowerDissipated = electricalNominalPower * electricalNominalPower * electricalRs * 2;
        thermalC = thermalMaximalPowerDissipated * thermalNominalHeatTime / (thermalWarmLimit);
        this.thermalNominalHeatTime = thermalNominalHeatTime;
        thermalRp = thermalWarmLimit / thermalMaximalPowerDissipated;
        thermalRs = thermalConductivityTao / thermalC / 2;
        if (Eln.cableThermalSpikeLimiterEnabled && thermalNominalHeatTime > 0) {
            thermalSelfHeatingRateLimit = thermalWarmLimit / thermalNominalHeatTime * Eln.cableThermalSpikeLimitFactor;
        } else {
            thermalSelfHeatingRateLimit = Double.POSITIVE_INFINITY;
        }

        Eln.simulator.checkThermalLoad(thermalRs, thermalRp, thermalC);

        electricalRsPerCelcius = 0;

        dielectricBreakOhmPerVolt = 0.95;
        dielectricBreakOhm = electricalMaximalVoltage * electricalMaximalVoltage / electricalOverVoltageStartPowerLost;
        dielectricVoltage = electricalMaximalVoltage;
        dielectricBreakOhmMin = dielectricBreakOhm;

        this.electricalMaximalCurrent = electricalMaximalPower / electricalNominalVoltage;

        if (this.electricalNominalVoltage > 4000.0) {
            voltageLevelColor = VoltageLevelColor.Grid;
        } else {
            voltageLevelColor = VoltageLevelColor.fromCable(this);
        }
    }

    public void applyTo(ElectricalLoad electricalLoad, double rsFactor) {
        electricalLoad.setSerialResistance(electricalRs * rsFactor);
    }

    public void applyTo(ElectricalLoad electricalLoad) {
        applyTo(electricalLoad, 1);
    }

    public void applyTo(Resistor resistor) {
        applyTo(resistor, 1);
    }

    public void applyTo(Resistor resistor, double factor) {
        resistor.setResistance(electricalRs * factor);
    }

    public void applyTo(ThermalLoad thermalLoad) {
        thermalLoad.Rs = this.thermalRs;
        thermalLoad.heatCapacity = this.thermalC;
        thermalLoad.Rp = this.thermalRp;
    }

    @Override
    public void addInformation(ItemStack itemStack, Player entityPlayer, List list, boolean par4) {
        super.addInformation(itemStack, entityPlayer, list, par4);
        if (itemStack != null && mods.eln.item.CableColour.INSTANCE.paintable(itemStack)) {
            int colour = mods.eln.item.CableColour.INSTANCE.of(itemStack);
            if (colour != 0) list.add(tr("Placed painted: %1$", mods.eln.item.CableColour.INSTANCE.name(colour)));
            list.add(tr("Sneak and scroll to pick its colour."));
        }
        if (signalWire) {
            Collections.addAll(list, tr("Cable is adapted to conduct\nelectrical signals.").split("\n"));
            Collections.addAll(list, tr("A signal is electrical information\nwhich must be between 0V and %1$", Utils.plotVolt(Eln.SVU)).split("\n"));
            list.add(tr("Not adapted to transport power."));

			/*String lol = "";
			for (int idx = 0; idx < 15; idx++) {
				if (idx < 10) {
					lol += "\u00a7" + idx + "" +  idx;
				} else {
					lol += "\u00a7" + "abcdef".charAt(idx - 10) + "abcdef".charAt(idx - 10);
				}
			}
			list.add(lol);*/
        } else {
            //list.add("Low resistor => low power lost");
            if (size < 0) {
                Collections.addAll(list, tr("Light: half the copper of a cable of its\nvoltage, half the current, twice the loss\nper block. Two make a cable.").split("\n"));
            }
            if (size > 0) {
                Collections.addAll(list, tr("Heavy: twice the copper of a cable of its\nvoltage, twice the current, half the loss\nper block.").split("\n"));
            }
            if (heavyFeeder) {
                Collections.addAll(list, tr("A feeder: joins batteries, generators, inverters,\nbreaker boxes, switchgear and other feeders,\nnot plain cables or machines that only use power.").split("\n"));
            }
            list.add(tr("Nominal Ratings:"));
            list.add("  " + tr("Voltage: %1$V", Utils.plotValue(electricalNominalVoltage)));
            list.add("  " + tr("Current: %1$A", Utils.plotValue(electricalNominalPower / electricalNominalVoltage)));
            list.add("  " + tr("Power: %1$W", Utils.plotValue(electricalNominalPower)));
            list.add("  " + tr("Serial resistance: %1$\u2126", Utils.plotValue(electricalRs * 2)));
            // Its copper, at about 4 A a square millimetre: what sets its current and its loss (not for creative ones).
            if (electricalNominalVoltage <= Eln.VVU) list.add("  " + tr("Conductor: %1$ mm\u00b2", String.format(java.util.Locale.ROOT, "%.1f",
                electricalNominalPower / electricalNominalVoltage / AMPS_PER_MM2)));
        }
    }

    /** The current a square millimetre of its copper carries, for the conductor size shown. */
    public static final double AMPS_PER_MM2 = 4.0;

    @Override
    public RealisticEnum addRealismContext(List list) {
        list.add(tr("Has some caveats:"));
        list.add(tr("  * Wire resistance is much higher than normal"));
        list.add(tr("  * Wire resistance is not impacted by temperature"));
        list.add(tr("  * Wire voltage/current limits are arbitrary values, added as a gameplay mechanic"));
        return RealisticEnum.REALISTIC;
    }

    @Override
    public int getNodeMask() {
        if (signalWire)
            return NodeBase.maskElectricalGate;
        else
            return NodeBase.maskElectricalPower;
    }

    public void bindCableTexture() {
        this.render.bindCableTexture();
    }
}
