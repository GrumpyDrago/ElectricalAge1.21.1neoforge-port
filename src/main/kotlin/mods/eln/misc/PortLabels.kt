package mods.eln.misc

import mods.eln.i18n.I18N.tr

/**
 * The cable ports of machines and parts with several of them, for Jade: where each one is, what goes there, in the
 * colour of its tab on the model, and whether a cable is on it. The colours are the same everywhere (see the guide).
 */
object PortLabels {
    enum class Kind(val code: String, val rgb: Int) {
        SUPPLY("§6", 0xF08C14), LOADS("§a", 0x3CC846), GRID("§9", 0x376EDC), SOLAR("§e", 0xEBCD28),
        BATTERY("§c", 0xD22823), NEGATIVE("§8", 0x28282C), SIGNAL_IN("§f", 0xF0F0F0), SIGNAL_OUT("§b", 0x5ADCE6)
    }

    class Port(val where: String, val kind: Kind, val what: String, val connected: Boolean)

    /** Adds a line for each port to [info]. */
    fun addTo(info: MutableMap<String, String>, ports: List<Port>) {
        for (p in ports) {
            info[p.where] = p.kind.code + "■§r " + p.what + ": " + if (p.connected) "§a" + tr("connected") else "§7" + tr("free")
        }
    }

    fun front() = tr("Front")
    fun back() = tr("Back")
    fun left() = tr("Left")
    fun right() = tr("Right")

    /** Where a port is, from the part's or machine's front; [upper] for the block above a machine's own. */
    enum class Rel { FRONT, BACK, LEFT, RIGHT, TOP }

    /** A port: on the [rel] side of the block [back] blocks behind the front and [aside] to the right (or of the one above). */
    class Spot(val rel: Rel, val kind: Kind, val upper: Boolean = false, val back: Int = 0, val aside: Int = 0)
}

/** Descriptors of parts and machines with several ports, for the wiring overlay: where they are and what they take. */
interface PortLayout {
    fun portSpots(): List<PortLabels.Spot>
}
