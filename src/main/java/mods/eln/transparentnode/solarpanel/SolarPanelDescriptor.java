package mods.eln.transparentnode.solarpanel;

import mods.eln.cable.CableRenderDescriptor;
import mods.eln.ghost.GhostGroup;
import mods.eln.misc.*;
import mods.eln.misc.Obj3D.Obj3DPart;
import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.sim.ElectricalLoad;
import mods.eln.wiki.Data;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.Level;
import mods.eln.compat.client.GL11;

import java.util.List;

import static mods.eln.i18n.I18N.tr;

public class SolarPanelDescriptor extends TransparentNodeDescriptor {

    final Coordinate groundCoordinate;
    boolean basicModel;
    private Obj3D obj;
    private Obj3DPart main;
    private Obj3DPart panel;

    /** Follows the current-voltage curve of a real panel instead of giving its power at any voltage. */
    public boolean pvCurve = false;

    public SolarPanelDescriptor(
            String name,
            Obj3D obj, CableRenderDescriptor cableRender,
            GhostGroup ghostGroup, int solarOffsetX, int solarOffsetY, int solarOffsetZ,
            Coordinate groundCoordinate, double electricalUmax, double electricalPmax,
            double electricalDropFactor,
            double alphaMin, double alphaMax

    ) {
        super(name, SolarPanelElement.class, SolarPanelRender.class);
        this.groundCoordinate = groundCoordinate;
        this.ghostGroup = ghostGroup;

        electricalRs = electricalUmax * electricalUmax * electricalDropFactor
            / electricalPmax / 2.0;
        this.electricalPmax = electricalPmax;
        this.solarOffsetX = solarOffsetX;
        this.solarOffsetY = solarOffsetY;
        this.solarOffsetZ = solarOffsetZ;
        this.alphaMax = alphaMax;
        this.alphaMin = alphaMin;
        basicModel = true;
        this.electricalUmax = electricalUmax;

        this.obj = obj;
        if (obj != null) {
            main = obj.getPart("main");
            panel = obj.getPart("panel");
        }

        this.cableRender = cableRender;

        canRotate = alphaMax != alphaMin;

        voltageLevelColor = VoltageLevelColor.fromVoltage(electricalUmax);
    }


    public void setParent(net.minecraft.world.item.Item item, int damage) {
        super.setParent(item, damage);
        Data.addEnergy(newItemStack());
    }

    CableRenderDescriptor cableRender;
    public double electricalUmax;
    public double electricalPmax;

    int solarOffsetX, solarOffsetY, solarOffsetZ;
    double alphaMin, alphaMax;
    //double efficiency;
    double electricalRs;

    boolean canRotate;

    public void applyTo(ElectricalLoad load) {
        load.setSerialResistance(electricalRs);
    }


    public double alphaTrunk(double alpha) {
        if (alpha > alphaMax) return alphaMax;
        if (alpha < alphaMin) return alphaMin;
        return alpha;
    }

    // Panels used to be drawn tilting about the world's north-south axis whatever their front, so a 2x3 panel facing
    // east or west lay across its own footprint, and the rotating one was always placed facing north to hide it. Now
    // the panel turns with its front, and the tracker still swings it about north-south (see draw), so any front works.

    /**
     * Where the sky is looked at from, from the panel's block, for [front]: the offsets are given for a panel facing
     * north (ZN), as the rotating 2x3 panel always was, and turned with the panel.
     */
    public int[] solarOffset(Direction front) {
        // From the north-facing frame to the XN one rotateFromXN starts from: the inverse of ZN's (x, z) -> (-z, x).
        int[] p = new int[]{solarOffsetZ, solarOffsetY, -solarOffsetX};
        front.rotateFromXN(p);
        return p;
    }

    void draw(float alpha, Direction front) {
        front.glRotateZnRef();
        if (main != null) {
            GL11.glTranslatef(0, 0, main.getFloat("offZ"));
            main.draw();
        }
        if (panel != null) {
            // The panel lies along its body, and turns about the world's north-south axis, across the sun's path from
            // east to west, which is the axis the tracker follows the sun on (SolarPannelSlowProcess). In the body's
            // frame that axis is:
            switch (front) {
                case ZN -> panel.draw(alpha, 0f, 0f, 1f);
                case ZP -> panel.draw(alpha, 0f, 0f, -1f);
                case XN -> panel.draw(alpha, -1f, 0f, 0f);
                case XP -> panel.draw(alpha, 1f, 0f, 0f);
                default -> {
                    front.glRotateZnRefInv();
                    panel.draw(alpha, 0f, 0f, 1f);
                }
            }
        }
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item,
                                         ItemRendererHelper helper) {
        return type != ItemRenderType.INVENTORY;
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        if (type == ItemRenderType.INVENTORY) {
            super.renderItem(type, item, data);
        } else {
            draw((float) alphaMin, Direction.XN);
        }
    }

    @Override
    public void addInformation(ItemStack itemStack, Player entityPlayer, List list, boolean par4) {
        super.addInformation(itemStack, entityPlayer, list, par4);

        list.add(tr("Produces power from solar radiation."));
        list.add("  " + tr("Max. voltage: %1$V", Utils.plotValue(electricalUmax)));
        list.add("  " + tr("Max. power: %1$W", Utils.plotValue(electricalPmax)));
        if (canRotate) list.add(tr("Can be geared towards the sun."));
    }

    @Override
    public void addCollisionBoxesToList(AABB par5AxisAlignedBB, List list, Level world, int x, int y, int z) {
        if (canRotate) {
            super.addCollisionBoxesToList(par5AxisAlignedBB, list, world, x, y, z);
            return;
        }
        AABB bb = new AABB(x, y, z, x + 1, y + 0.5, z + 1);
        if (par5AxisAlignedBB.intersects(bb)) list.add(bb);
    }
}
