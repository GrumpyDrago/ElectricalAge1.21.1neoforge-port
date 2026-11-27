package mods.eln.node

import mods.eln.i18n.I18N.tr
import mods.eln.node.six.SixNodeElement
import mods.eln.node.transparent.TransparentNodeElement
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Tells players of the trips and alarms of what they placed: a breaker that tripped, a battery that vented, a generator
 * out of fuel. Each player can turn it off with /eln notify off.
 */
object AlarmNotifications : ElnAlarms.Listener {
    /** The persistent data flag of a player who turned them off. */
    const val OFF_KEY = "elnNotifyOff"
    /** At most one message a player in this many ms, so a storm of trips is not a storm of messages. */
    const val QUIET_MS = 2000L

    private val last = ConcurrentHashMap<UUID, Long>()

    override fun alarm(alarm: ElnAlarms.Alarm) {
        val node = NodeManager.instance?.getNodeFromCoordonate(alarm.coordinate) ?: return
        val owner = node.placedBy ?: return
        val server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer() ?: return
        val player: ServerPlayer = server.playerList.getPlayer(owner) ?: return
        if (player.persistentData.getBoolean(OFF_KEY)) return
        val now = System.currentTimeMillis()
        if (now - (last[owner] ?: 0L) < QUIET_MS) return
        last[owner] = now
        val c = alarm.coordinate
        val what = name(alarm.source)
        player.sendSystemMessage(Component.literal("§c⚠ §f" + tr("%1$ at %2$, %3$, %4$: %5$", what, c.x, c.y, c.z, alarm.detail)))
    }

    private fun name(source: Any?): String = when (source) {
        is SixNodeElement -> source.label.ifEmpty { source.sixNodeElementDescriptor.name }
        is TransparentNodeElement -> source.label.ifEmpty { source.transparentNodeDescriptor.name }
        else -> tr("A device")
    }
}
