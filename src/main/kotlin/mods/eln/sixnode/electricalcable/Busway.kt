package mods.eln.sixnode.electricalcable

import mods.eln.cable.CableRenderDescriptor
import mods.eln.compat.client.GL11
import mods.eln.misc.LRDU
import mods.eln.misc.Obj3D
import mods.eln.misc.Utils
import mods.eln.node.six.SixNodeDescriptor
import mods.eln.node.six.SixNodeEntity
import mods.eln.misc.Direction

/**
 * A busway (bus duct): a cable like any other, drawn from its model (script/blender_models/busway.py) when it has
 * one, as a plain cable from its sprite when not.
 */
open class BuswayDescriptor(name: String, render: CableRenderDescriptor, description: String, obj: Obj3D? = null) :
    ElectricalCableDescriptor(name, render, description, false) {
    init {
        RenderClass = BuswayRender::class.java
    }

    /** The duct and its fittings, from the busway's model; null without it. */
    val fittings: Fittings? = obj?.let { Fittings.of(it) }

    /**
     * The parts, for an arm along +z from the middle of the block: [duct] from 0 to 1, stretched to the arm's length;
     * [joint], a joint pack whose outer face is at 0, moved to the end of each arm; [box] and its voltage plate
     * [boxLabel] at the middle where the run bends, branches or ends.
     */
    class Fittings(val duct: Obj3D.Obj3DPart, val joint: Obj3D.Obj3DPart?, val box: Obj3D.Obj3DPart?,
                   val boxLabel: Obj3D.Obj3DPart?) {
        companion object {
            fun of(obj: Obj3D): Fittings? {
                val duct = obj.getPart("duct") ?: return null
                return Fittings(duct, obj.getPart("joint"), obj.getPart("box"), obj.getPart("boxlabel"))
            }
        }
    }
}

class BuswayRender(entity: SixNodeEntity, side: Direction, descriptor: SixNodeDescriptor) :
    ElectricalCableRender(entity, side, descriptor) {

    // With fittings everything is drawn each frame, from the parts' own meshes; without, as a cable, from a GL list.
    // Asked by the base class's constructor: read the descriptor it already has.
    override fun glListEnable(): Boolean =
        (sixNodeDescriptor as BuswayDescriptor).fittings == null && super.glListEnable()

    override fun draw() {
        val f = (sixNodeDescriptor as BuswayDescriptor).fittings
        if (f == null) {
            super.draw()
            return
        }
        val arms = CableArms.lengths(this)
        GL11.glColor3f(1f, 1f, 1f)
        for (lrdu in LRDU.values()) {
            val i = lrdu.toInt()
            val length = arms[i]
            if (length <= 0f) continue
            GL11.glPushMatrix()
            GL11.glRotatef(CableArms.ANGLE[i], 1f, 0f, 0f)
            GL11.glPushMatrix()
            GL11.glScalef(1f, 1f, length)
            f.duct.draw()
            GL11.glPopMatrix()
            // A joint pack at the end of the arm: two busways meeting make one, a machine's gets a flange. Painted in
            // the busway's colour, so runs side by side that do not join can be told apart.
            GL11.glTranslatef(0f, 0f, length)
            paint()
            f.joint?.draw()
            GL11.glColor3f(1f, 1f, 1f)
            GL11.glPopMatrix()
        }
        if (!CableArms.straight(arms)) {
            paint()
            f.box?.draw()
            GL11.glColor3f(1f, 1f, 1f)
            f.boxLabel?.draw()
        }
    }

    /** Tints what follows in the busway's paint; unpainted (0, which joins only unpainted) stays bare steel. */
    private fun paint() {
        if (color != 0) Utils.setGlColorFromDye(color, 0.8f, 0.2f) else GL11.glColor3f(1f, 1f, 1f)
    }
}
