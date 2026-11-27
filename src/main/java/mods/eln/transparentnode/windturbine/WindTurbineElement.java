package mods.eln.transparentnode.windturbine;

import mods.eln.Eln;
import mods.eln.i18n.I18N;
import mods.eln.misc.Direction;
import mods.eln.misc.LRDU;
import mods.eln.misc.Utils;
import mods.eln.node.NodeBase;
import mods.eln.node.NodePeriodicPublishProcess;
import mods.eln.node.transparent.TransparentNode;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.node.transparent.TransparentNodeElement;
import mods.eln.sim.ElectricalLoad;
import mods.eln.sim.ThermalLoad;
import mods.eln.sim.mna.component.PowerSource;
import mods.eln.sim.renewable.PmgWindSource;
import mods.eln.sim.nbt.NbtElectricalLoad;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class WindTurbineElement extends TransparentNodeElement {
    private final NbtElectricalLoad positiveLoad = new NbtElectricalLoad("positiveLoad");
    final PowerSource powerSource;
    private final WindTurbineSlowProcess slowProcess = new WindTurbineSlowProcess("slowProcess", this);
    final WindTurbineDescriptor descriptor;
    private Direction cableFront = Direction.ZP;

    public WindTurbineElement(TransparentNode transparentNode, TransparentNodeDescriptor descriptor) {
        super(transparentNode, descriptor);

        this.descriptor = (WindTurbineDescriptor) descriptor;
        if (this.descriptor.pmg) {
            PmgWindSource pmg = new PmgWindSource("powerSource", positiveLoad, this.descriptor.nominalPower,
                this.descriptor.nominalWind, Eln.LVU, this.descriptor.maxWind);
            powerSource = pmg;
            electricalProcessList.add(pmg.getRotor());
        } else {
            powerSource = new PowerSource("powerSource", positiveLoad);
        }

        electricalLoadList.add(positiveLoad);
        electricalComponentList.add(powerSource);
        slowProcessList.add(new NodePeriodicPublishProcess(transparentNode, 4, 4));
        slowProcessList.add(slowProcess);
    }

    @Override
    public ElectricalLoad getElectricalLoad(Direction side, LRDU lrdu) {
        if (lrdu != LRDU.Down) return null;
        if (side == cableFront.left()) return positiveLoad;
        return null;
    }

    @Nullable
    @Override
    public ThermalLoad getThermalLoad(@NotNull Direction side, @NotNull LRDU lrdu) {
        return null;
    }

    @Override
    public int getConnectionMask(Direction side, LRDU lrdu) {
        if (lrdu != LRDU.Down) return 0;
        if (side == cableFront.left()) return NodeBase.maskElectricalPower;
        if (side == cableFront.right() && !grounded) return NodeBase.maskElectricalPower;
        return 0;
    }

    @NotNull
    @Override
    public String multiMeterString(@NotNull Direction side) {
        return "";
    }

    @NotNull
    @Override
    public String thermoMeterString(@NotNull Direction side) {
        return "";
    }

    @Override
    public void initialize() {
        setPhysicalValue();
        powerSource.setMaximumCurrent(descriptor.nominalPower * 5 / descriptor.maxVoltage);
        connect();
    }

    private void setPhysicalValue() {
        descriptor.cable.applyTo(positiveLoad);
    }

    @Override
    public boolean onBlockActivated(Player player, Direction side, float vx, float vy, float vz) {
        if (Utils.isPlayerUsingWrench(player)) {
            cableFront = cableFront.right();
            reconnect();
        }
        return false;
    }

    @Override
    public void networkSerialize(DataOutputStream stream) {
        super.networkSerialize(stream);
        try {
            stream.writeFloat((float) slowProcess.getWind());
            if (powerSource instanceof PmgWindSource) {
                // The render turns the blades at the square root of this.
                double s = ((PmgWindSource) powerSource).getSpeed() / ((PmgWindSource) powerSource).getRatedSpeed();
                stream.writeFloat((float) (s * s));
            } else {
                stream.writeFloat((float) (powerSource.getPower() / descriptor.nominalPower));
            }
            node.lrduCubeMask.getTranslate(Direction.YN).serialize(stream);
            // Where the rotor faces, from the turbine's front.
            double yaw = Double.isNaN(slowProcess.yaw) ? frontAngle() : slowProcess.yaw;
            stream.writeFloat((float) WindFarm.INSTANCE.turn(frontAngle(), yaw));
        } catch (IOException e) {

            e.printStackTrace();
        }
    }

    @Override
    public void writeToNBT(CompoundTag nbt) {
        super.writeToNBT(nbt);
        cableFront.writeToNBT(nbt, "cableFront");
        Utils.println(cableFront);
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {
        super.readFromNBT(nbt);
        cableFront = Direction.readFromNBT(nbt, "cableFront");
        Utils.println(cableFront);
    }

    /** The compass angle of the turbine's front, as WindFarm.heading: 0 towards +x, 90 towards +z. */
    double frontAngle() {
        switch (front) {
            case XP: return 0;
            case ZP: return 90;
            case XN: return 180;
            default: return 270;
        }
    }

    @Override
    public void connectJob() {
        super.connectJob();
        WindFarm.INSTANCE.getLive().add(this);
    }

    @Override
    public void disconnectJob() {
        super.disconnectJob();
        WindFarm.INSTANCE.getLive().remove(this);
    }

    @NotNull
    @Override
    public Map<String, String> getWaila() {
        Map<String, String> wailaList = new java.util.LinkedHashMap<String, String>();
        wailaList.put(I18N.tr("Generating"), slowProcess.getWind() > 0 ? I18N.tr("Yes") : I18N.tr("No"));
        wailaList.put(I18N.tr("Produced power"), Utils.plotPower("", powerSource.getEffectivePower()));
        wailaList.put(I18N.tr("Wind from"), WindFarm.INSTANCE.fromName());
        wailaList.put(I18N.tr("Facing the wind"), Utils.plotPercent("", WindFarm.INSTANCE.alignment(slowProcess.yaw)).trim());
        if (slowProcess.shadedBy > 0) wailaList.put(I18N.tr("Wake"), I18N.tr("%1$ less wind, behind %2$ turbines",
            Utils.plotPercent("", 1 - slowProcess.wake).trim(), slowProcess.shadedBy));
        if (powerSource instanceof PmgWindSource) {
            PmgWindSource pmg = (PmgWindSource) powerSource;
            wailaList.put(I18N.tr("Produced power"), Utils.plotPower("", pmg.getElectricalPower()));
            wailaList.put(I18N.tr("Wind"), String.format("%.1f m/s", pmg.getWind()));
            wailaList.put(I18N.tr("Rotor"), String.format("%.0f rpm", pmg.getSpeed() * 60 / (2 * Math.PI)));
            wailaList.put(I18N.tr("Blade pitch"), String.format("%.0f°", pmg.getPitch()));
        }
        if (Eln.wailaEasyMode) {
            wailaList.put(I18N.tr("Voltage"), Utils.plotVolt("", powerSource.getVoltage()));
        }
        return wailaList;
    }
}
