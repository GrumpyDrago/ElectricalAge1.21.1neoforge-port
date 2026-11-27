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
    class Alarm(val coordinate: Coordinate, val face: String?, val kind: String, val detail: String, val source: Any? = null)

    fun interface Listener {
        fun alarm(alarm: Alarm)
    }

    val listeners = CopyOnWriteArrayList<Listener>(listOf(AlarmNotifications, mods.eln.misc.Achievements.alarms))

    /** The face names the eln peripheral uses for parts on faces. */
    private val faces = mapOf(
        mods.eln.misc.Direction.YN to "down", mods.eln.misc.Direction.YP to "up", mods.eln.misc.Direction.ZN to "north",
        mods.eln.misc.Direction.ZP to "south", mods.eln.misc.Direction.XN to "west", mods.eln.misc.Direction.XP to "east"
    )

    /** A machine's first seconds after it loads: alarms then come of its chunk loading, not of anything happening. */
    const val SETTLE_MS = 5000L

    @JvmStatic
    fun raise(element: Any, kind: String, detail: String) {
        if (listeners.isEmpty()) return
        val node = when (element) {
            is SixNodeElement -> element.sixNode
            is TransparentNodeElement -> element.node
            else -> null
        }
        if (node != null && System.currentTimeMillis() - node.loadedAt < SETTLE_MS) return
        val alarm = when (element) {
            is SixNodeElement -> element.sixNode?.coordinate?.let { Alarm(it, faces[element.side], kind, detail, element) }
            is TransparentNodeElement -> element.node?.coordinate?.let { Alarm(it, null, kind, detail, element) }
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
