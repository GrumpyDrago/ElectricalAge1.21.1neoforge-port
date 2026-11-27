package mods.eln.sixnode.sign

import mods.eln.cable.CableRenderDescriptor
import mods.eln.i18n.I18N.tr
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.Obj3D
import mods.eln.node.six.SixNode
import mods.eln.node.six.SixNodeDescriptor
import mods.eln.node.six.SixNodeElement
import mods.eln.node.six.SixNodeElementRender
import mods.eln.node.six.SixNodeEntity
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.ThermalLoad
import mods.eln.sixnode.protection.PartsDescriptor
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

/** A safety sign for walls, doors and fences: a pictogram, with its words in its name and tooltip. */
class WarningSignDescriptor(name: String, obj: Obj3D, private val part: String, private val meaning: String) :
    PartsDescriptor(name, WarningSignElement::class.java, WarningSignRender::class.java, obj, listOf(part)) {

    fun draw() = drawParts(emptySet())

    override fun addInformation(itemStack: ItemStack, entityPlayer: Player?, list: MutableList<String>, par4: Boolean) {
        super.addInformation(itemStack, entityPlayer, list, par4)
        list.add(meaning)
    }
}

class WarningSignElement(sixNode: SixNode, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElement(sixNode, side, descriptor) {
    override fun getElectricalLoad(lrdu: LRDU, mask: Int): ElectricalLoad? = null
    override fun getThermalLoad(lrdu: LRDU, mask: Int): ThermalLoad? = null
    override fun getConnectionMask(lrdu: LRDU) = 0
    override fun multiMeterString() = ""
    override fun thermoMeterString() = ""
    override fun initialize() {}
    override fun getWaila(): Map<String, String> = emptyMap()
}

class WarningSignRender(entity: SixNodeEntity, side: Direction, descriptor: SixNodeDescriptor) :
    SixNodeElementRender(entity, side, descriptor) {
    private val desc = descriptor as WarningSignDescriptor

    override fun draw() {
        super.draw()
        front!!.glRotateOnX()
        desc.draw()
    }

    override fun getCableRender(lrdu: LRDU): CableRenderDescriptor? = null
}

object WarningSigns {
    /** The signs: item name, model part, and what it means. Names are TR_NAME'd at registration. */
    fun meaning(part: String): String = when (part) {
        "highvoltage" -> tr("Danger: high voltage.")
        "arcflash" -> tr("Arc flash hazard: protective gear required.")
        "noentry" -> tr("Authorized personnel only.")
        else -> tr("Lockout in progress: do not switch on.")
    }
}
