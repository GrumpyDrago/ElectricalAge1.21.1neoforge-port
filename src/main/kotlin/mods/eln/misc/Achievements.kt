package mods.eln.misc

import mods.eln.Eln
import mods.eln.node.ElnAlarms
import mods.eln.node.NodeManager
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player
import net.neoforged.neoforge.server.ServerLifecycleHooks
import java.util.UUID

/**
 * The mod's achievements, as advancements in data/eln/advancement (each with one "done" criterion, given from here).
 * Giving one a player has is free, so they are given wherever they happen.
 */
object Achievements {
    const val FIRST_TRIP = "first_trip"
    const val VENTED = "vented"
    const val BLACK_START = "black_start"
    const val OFF_GRID = "off_grid"
    const val GRID_STORAGE = "grid_storage"
    const val TRANSMISSION = "transmission"
    const val SOLAR_FARM = "solar_farm"
    const val WIRED_HOUSE = "wired_house"
    const val CONTROL_ROOM = "control_room"
    const val LABEL_MAKER = "label_maker"
    const val ELECTRICIAN = "electrician"
    const val ARC_FLASH = "arc_flash"
    const val EXPORTER = "exporter"

    fun award(player: Player?, id: String) {
        val p = player as? ServerPlayer ?: return
        val holder = p.server.advancements.get(ResourceLocation.fromNamespaceAndPath(Eln.MODID, id)) ?: return
        if (!p.advancements.getOrStartProgress(holder).isDone) p.advancements.award(holder, "done")
    }

    /** To whoever placed it, if they are online. */
    fun award(placedBy: UUID?, id: String) {
        val uuid = placedBy ?: return
        award(ServerLifecycleHooks.getCurrentServer()?.playerList?.getPlayer(uuid), id)
    }

    /** For what a player places. */
    fun placed(player: Player?, name: String) {
        when {
            name.contains("Battery Container") -> award(player, GRID_STORAGE)
            name == "Step-Up Substation" || name == "Transmission Tower" -> award(player, TRANSMISSION)
            name == "Central Solar Inverter" || name == "String Combiner Box" -> award(player, SOLAR_FARM)
            name.endsWith("Breaker Box") -> award(player, WIRED_HOUSE)
            name == "SCADA Monitor" -> award(player, CONTROL_ROOM)
        }
    }

    /** Trips and vents earn their achievement for whoever placed the device. */
    val alarms = ElnAlarms.Listener { alarm ->
        val node = NodeManager.instance?.getNodeFromCoordonate(alarm.coordinate) ?: return@Listener
        when (alarm.kind) {
            "tripped", "blown" -> award(node.placedBy, FIRST_TRIP)
            "vented" -> award(node.placedBy, VENTED)
        }
    }
}
