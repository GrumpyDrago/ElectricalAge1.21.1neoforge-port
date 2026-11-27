package mods.eln.misc

import mods.eln.i18n.I18N.tr

/**
 * The cable ports of machines and parts with several of them, for Jade: where each one is, what goes there, in the
 * colour of its tab on the model, and whether a cable is on it. The colours are the same everywhere (see the guide).
 */
object PortLabels {
    enum class Kind(val code: String) {
        SUPPLY("§6"), LOADS("§a"), GRID("§9"), SOLAR("§e"), BATTERY("§c"), NEGATIVE("§8"), SIGNAL_IN("§f"), SIGNAL_OUT("§b")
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
}
