package mods.eln.transparentnode.windturbine;

import mods.eln.sim.renewable.PmgWindSource;
import mods.eln.Eln;

import mods.eln.compat.Mc;

import mods.eln.misc.Coordinate;
import mods.eln.misc.INBTTReady;
import mods.eln.misc.Utils;
import mods.eln.sim.IProcess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

class WindTurbineSlowProcess implements IProcess, INBTTReady {
    //private static final double localWinDeriveMax = 0.1;
    private static final double environmentTimeCounterReset = 10.0;
    private static final double localWindTimeCounterReset = 1.0;
    private static final double localWindMax = 3.0;
    private static final double localWinDeriveLostFactor = 0.3;
    private static final double localWinDeriveDeriveMax = 0.1;

    private final WindTurbineElement turbine;
    private final String name;

    private double environmentWindFactor = 0.0;
    private double environmentTimeCounter = 0;
    private double localWind = 0;
    private double localWindDerive = 0;
    private double localWindTimeCounter = 0;
    private int counter = 0;

    WindTurbineSlowProcess(String name, WindTurbineElement turbine) {
        this.turbine = turbine;
        this.name = name;
    }

    /** Where the rotor faces, in degrees (as WindFarm.heading); it turns into the wind. */
    double yaw = Double.NaN;
    /** The fraction of the wind the wakes of turbines upwind leave it, and how many shade it. */
    double wake = 1.0;
    int shadedBy = 0;
    private double wakeTimer = Math.random() * 2;

    /** The wind on the rotor: the wind there, less what the obstacles around take, what it is not facing and the wakes. */
    double getWind() {
        return getFreeWind() * WindFarm.INSTANCE.alignment(yaw) * wake;
    }

    /** The wind there, the obstacles around taken off. */
    double getFreeWind() {
        return Math.abs(localWind + Utils.getWind(turbine.node.coordinate.dimension, turbine.node.coordinate.y +
            turbine.descriptor.offY)) * environmentWindFactor;
    }

    void setWind(double wind) {
        this.localWind = wind;
    }

    @Override
    public void process(double time) {
        WindTurbineDescriptor d = turbine.descriptor;
        environmentTimeCounter -= time;
        if (environmentTimeCounter < 0.0) {
            environmentTimeCounter += environmentTimeCounterReset * (0.75 + Math.random() * 0.5);

            int x1, x2, y1, y2, z1, z2;

            Coordinate coord = new Coordinate(turbine.node.coordinate);

            x1 = coord.x - d.rayX;
            x2 = coord.x + d.rayX;
            y1 = coord.y - d.rayY + d.offY;
            y2 = coord.y + d.rayY + d.offY;
            z1 = coord.z - d.rayZ;
            z2 = coord.z + d.rayZ;

            int blockBusyCount = -d.blockMalusSubCount;
            boolean notInCache = false;
            if (turbine.node.coordinate.getWorldExist()) {
                Level world = turbine.node.coordinate.world();
                //IChunkProvider chunk = world.getChunkProvider();

                for (int x = x1; x <= x2; x++) {
                    for (int y = y1; y <= y2; y++) {
                        for (int z = z1; z <= z2; z++) {
                            if (!Mc.blockExists(world, x, y, z)) {
                                notInCache = true;
                                break;
                            }
                            if (Mc.getBlock(world, x, y, z) != Blocks.AIR) {
                                blockBusyCount++;
                            }
                        }
                        if (notInCache) break;
                    }
                    if (notInCache) break;
                }
            } else {
                notInCache = true;
            }
            if (!notInCache) {
                environmentWindFactor = Math.max(0.0, Math.min(1.0, 1.0 - blockBusyCount * d.blockMalus));

                Utils.println("EnvironementWindFactor : " + environmentWindFactor);
            }
        }

        localWindTimeCounter -= time;
        if (localWindTimeCounter < 0) {
            localWindTimeCounter += localWindTimeCounterReset;

            localWindDerive *= 1 - (localWinDeriveLostFactor * localWindTimeCounterReset);
            localWindDerive += (Math.random() * 2.0 - 1.0) * localWinDeriveDeriveMax * localWindTimeCounterReset;
        }

        localWind += localWindDerive * time;

        if (localWind > localWindMax) {
            localWind = localWindMax;
            localWindDerive = 0.0;
        }
        if (localWind < -localWindMax) {
            localWind = -localWindMax;
            localWindDerive = 0.0;
        }

        localWind = 0;
        // Turning into the wind.
        double target = WindFarm.INSTANCE.target();
        if (Double.isNaN(yaw)) yaw = target;
        double turn = WindFarm.INSTANCE.turn(yaw, target);
        double step = WindFarm.YAW_RATE * time;
        yaw = WindFarm.INSTANCE.wrap(yaw + Math.max(-step, Math.min(step, turn)));
        wakeTimer -= time;
        if (wakeTimer < 0) {
            wakeTimer = 2.0;
            kotlin.Pair<Double, Integer> w = WindFarm.INSTANCE.wake(turbine);
            wake = w.getFirst();
            shadedBy = w.getSecond();
        }
        double P;
        double wind = getWind();

        /*if (wind > d.maxWind) {
            if (Math.random() < (wind - d.maxWind) * 0.02) {
                turbine.selfDestroy();
            }
        }*/

        P = d.PfW.getValue(wind);

        if (turbine.powerSource instanceof PmgWindSource) {
            ((PmgWindSource) turbine.powerSource).setWind(wind);
        } else {
            turbine.powerSource.setPower(P);
            turbine.powerSource.setMaximumVoltage(d.maxVoltage);
        }

        counter++;
        if (counter % 20 == 0 && Eln.debugEnabled) {
            Utils.println("Wind : " + getWind() + "  Derivate : " + localWindDerive + " EPmax : " + P);
        }
    }

    @Override
    public void readFromNBT(CompoundTag nbt, String str) {
        localWind = nbt.getDouble(str + name + "localWind");
        if (nbt.contains(str + name + "yaw")) yaw = nbt.getDouble(str + name + "yaw");
        environmentWindFactor = nbt.getDouble(str + name + "environementWindFactor");
    }

    @Override
    public void writeToNBT(CompoundTag nbt, String str) {
        nbt.putDouble(str + name + "localWind", localWind);
        if (!Double.isNaN(yaw)) nbt.putDouble(str + name + "yaw", yaw);
        nbt.putDouble(str + name + "environementWindFactor", environmentWindFactor);
    }
}
