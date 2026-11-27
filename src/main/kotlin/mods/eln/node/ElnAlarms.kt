package mods.eln.node

import mods.eln.misc.Coordinate
import mods.eln.node.six.SixNodeElement
import mods.eln.node.transparent.TransparentNodeElement
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Something went wrong with a device: a trip, a vented battery, an overheated transformer. Devices raise alarms here;
 * whoever listens hears them (computers through CC: Tweaked). Nothing here depends on another mod.
 */
object ElnAlarms {
    /** An alarm: [kind] is a short word for programs ("tripped", "vented", ...), [detail] text for people. */
    class Alarm(val coordinate: Coordinate, val face: String?, val kind: String, val detail: String)

    fun interface Listener {
        fun alarm(alarm: Alarm)
    }

    val listeners = CopyOnWriteArrayList<Listener>()

    /** The face names the eln peripheral uses for parts on faces. */
    private val faces = mapOf(
        mods.eln.misc.Direction.YN to "down", mods.eln.misc.Direction.YP to "up", mods.eln.misc.Direction.ZN to "north",
        mods.eln.misc.Direction.ZP to "south", mods.eln.misc.Direction.XN to "west", mods.eln.misc.Direction.XP to "east"
    )

    @JvmStatic
    fun raise(element: Any, kind: String, detail: String) {
        if (listeners.isEmpty()) return
        val alarm = when (element) {
            is SixNodeElement -> element.sixNode?.coordinate?.let { Alarm(it, faces[element.side], kind, detail) }
            is TransparentNodeElement -> element.node?.coordinate?.let { Alarm(it, null, kind, detail) }
            else -> null
        } ?: return
        for (l in listeners) {
            try {
                l.alarm(alarm)
            } catch (e: Exception) {
                mods.eln.Eln.logger.warn("Alarm listener failed: {}", e.toString())
            }
        }
    }
}
