package mods.eln.node

/**
 * Heavy feeders (supply cables and busways) carry the power of a battery, generator or inverter to where it is shared
 * out: breaker boxes, switchgear, transformers and substations. They do not join the machines that only use power, nor
 * plain cables, so a load is always fed through something that protects or switches it, not straight off a feeder.
 */
object Feeders {
    /** Whether [element], a transparent or six node element, refuses to be joined by a heavy feeder. */
    @JvmStatic
    fun refuses(element: Any?): Boolean = when (element) {
        is mods.eln.transparentnode.electricalmachine.ElectricalMachineElement,
        is mods.eln.transparentnode.electricalfurnace.ElectricalFurnaceElement,
        is mods.eln.transparentnode.autominer.AutoMinerElement,
        is mods.eln.transparentnode.eggincubator.EggIncubatorElement,
        is mods.eln.transparentnode.ArcFurnaceElement,
        is mods.eln.transparentnode.FabricatorElement,
        is mods.eln.transparentnode.teleporter.TeleporterElement,
        is mods.eln.transparentnode.turret.TurretElement,
        is mods.eln.transparentnode.floodlight.FloodlightElement,
        is mods.eln.transparentnode.festive.FestiveElement,
        is mods.eln.transparentnode.StreetLightWallElement,
        is mods.eln.transparentnode.NixieTubeElement,
        is mods.eln.transparentnode.thermaldissipatoractive.ThermalDissipatorActiveElement,
        is mods.eln.transparentnode.electricalantennatx.ElectricalAntennaTxElement,
        is mods.eln.sixnode.lampsocket.LampSocketElement,
        is mods.eln.sixnode.batterycharger.BatteryChargerElement,
        is mods.eln.sixnode.powersocket.PowerSocketElement,
        is mods.eln.sixnode.EmergencyLampElement,
        // Plain cables, of any size, and the current cables.
        is mods.eln.sixnode.currentcable.CurrentCableElement -> true
        // Plain power cables, bundles and conduits; feeders join each other.
        is mods.eln.sixnode.electricalcable.ElectricalCableElement -> isPlainCable(element)
        else -> false
    }

    private fun isPlainCable(element: mods.eln.sixnode.electricalcable.ElectricalCableElement): Boolean {
        val d = element.descriptor
        // A feeder conduit is no plain cable: it joins only conduits and boards, through its own bit.
        if (d is mods.eln.sixnode.electricalcable.FeederConduitDescriptor) return false
        return !d.heavyFeeder && !d.signalWire
    }

    /** The bit to add to the connection mask of [element]. */
    @JvmStatic
    fun maskOf(element: Any?): Int = if (refuses(element)) NodeBase.maskRefusesFeeder else 0
}
