package mods.eln.node

/**
 * Supply cables and busways are feeders: they join batteries, generators, inverters, transformers, substations,
 * breaker boxes and other cables, but not the machines that only use power, which take an ordinary cable.
 */
object Feeders {
    /** Whether [element], a transparent or six node element, is a machine that only uses power. */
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
        is mods.eln.sixnode.EmergencyLampElement -> true
        else -> false
    }

    /** The bit to add to the connection mask of [element]. */
    @JvmStatic
    fun maskOf(element: Any?): Int = if (refuses(element)) NodeBase.maskRefusesFeeder else 0
}
