package mods.eln.server

import mods.eln.Eln
import mods.eln.misc.FC
import mods.eln.node.NodeManager
import mods.eln.node.six.SixNode
import mods.eln.node.transparent.TransparentNode

/**
 * What the mod's simulation costs a server, and where, for pack admins looking for lag: the last second's tick times,
 * the heaviest circuits (by the size of their matrix and how often it is rebuilt, the costly part), the most common
 * machines and the chunks with the most of them. It only reads counters the simulation keeps anyway.
 */
object PerfReport {
    private var lastReport = System.nanoTime()

    fun lines(): List<String> {
        val out = ArrayList<String>()
        val sim = Eln.simulator
        val now = System.nanoTime()
        val seconds = ((now - lastReport) / 1e9).coerceAtLeast(1e-3)
        lastReport = now
        out.add(FC.BRIGHT_YELLOW + "Electrical Age: the last second")
        out.add("Tick: %.2f ms (electrical %.2f, thermal %.2f + %.2f, slow %.2f)".format(
            sim.lastTickUs / 1000, sim.lastElectricalUs / 1000, sim.lastThermalFastUs / 1000, sim.lastThermalSlowUs / 1000,
            sim.lastSlowUs / 1000))
        val systems = ArrayList(sim.mna.systems)
        out.add("Circuits: ${systems.size}, ${systems.sumOf { it.states.size }} nodes, ${systems.sumOf { it.component.size }} components")

        // The heaviest circuits: solving costs about the square of the size each step; a rebuild its cube.
        class Heavy(val size: Int, val rebuilds: Int, val rebuildMs: Double, val where: String)
        val heavy = systems.map { s ->
            val h = Heavy(s.states.size, s.rebuilds, s.rebuildNs / 1e6, where(s))
            s.rebuilds = 0
            s.rebuildNs = 0
            h
        }.sortedByDescending { it.size.toDouble() * it.size + it.rebuildMs * 1000 / seconds }
        out.add(FC.BRIGHT_YELLOW + "Heaviest circuits (rebuilds a second since the last report):")
        for (h in heavy.take(8)) {
            out.add("  %d nodes, %.1f rebuilds/s (%.2f ms/s) at %s".format(h.size, h.rebuilds / seconds, h.rebuildMs / seconds, h.where))
        }

        val manager = NodeManager.instance
        if (manager != null) {
            val kinds = HashMap<String, Int>()
            val chunks = HashMap<String, Int>()
            for (node in ArrayList(manager.nodeList)) {
                val names = when (node) {
                    is SixNode -> node.sideElementList.mapNotNull { it?.sixNodeElementDescriptor?.name }
                    is TransparentNode -> listOfNotNull(node.element?.transparentNodeDescriptor?.name)
                    else -> listOf(node.javaClass.simpleName)
                }
                for (n in names) kinds[n] = (kinds[n] ?: 0) + 1
                val c = node.coordinate
                val key = "dim ${c.dimension} chunk ${c.x shr 4}, ${c.z shr 4} (around ${c.x}, ${c.z})"
                chunks[key] = (chunks[key] ?: 0) + 1
            }
            out.add(FC.BRIGHT_YELLOW + "Most common (of ${manager.nodeList.size} blocks):")
            for ((k, n) in kinds.entries.sortedByDescending { it.value }.take(8)) out.add("  $n x $k")
            out.add(FC.BRIGHT_YELLOW + "Busiest chunks:")
            for ((k, n) in chunks.entries.sortedByDescending { it.value }.take(5)) out.add("  $n blocks in $k")
        }
        return out
    }

    /** Where a circuit is: the first of its nodes with an owner, as "Machine at x y z". */
    private fun where(s: mods.eln.sim.mna.SubSystem): String {
        val owner = s.states.firstNotNullOfOrNull { it?.owner?.takeIf { o -> o.isNotEmpty() } } ?: return "?"
        // Owners read "ElementClass@Coordinate".
        val at = owner.indexOf('@')
        return if (at < 0) owner else owner.substring(0, at).removeSuffix("Element") + " at " + owner.substring(at + 1)
    }
}
