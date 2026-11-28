package mods.eln.integration

import mods.eln.i18n.I18N.tr
import mods.eln.misc.Coordinate
import mods.eln.node.six.SixNodeElement
import mods.eln.node.transparent.TransparentNodeElement
import mods.eln.sim.ElectricalConnection
import mods.eln.sim.ElectricalLoad
import mods.eln.sim.mna.component.Bipole
import mods.eln.sim.mna.component.Component
import mods.eln.sim.mna.component.CurrentSource
import mods.eln.sim.mna.component.Resistor
import mods.eln.sim.mna.component.VoltageSource
import mods.eln.sim.mna.state.State
import mods.eln.sim.nbt.NbtElectricalGateInput
import mods.eln.sim.nbt.NbtElectricalGateInputOutput
import mods.eln.sim.nbt.NbtElectricalGateOutput
import java.util.ArrayDeque
import java.util.WeakHashMap
import kotlin.math.abs

/**
 * Something that can switch a circuit off, or feed one, and can say why it has: a tripped breaker, a vented battery,
 * a generator out of fuel. Without it, the "why is this off" line of Jade uses the element's own "State" line.
 */
interface OffReason {
    /** Why it is open or gives nothing, in a few words; null when it is closed or running. */
    fun offReason(): String?
}

/** Which element a part of the simulation belongs to, for [WhyOff]. Filled as elements join the simulation. */
object SimOwners {
    private val components = WeakHashMap<Component, Any>()
    private val states = WeakHashMap<State, Any>()

    fun register(owner: Any, components: List<Component>, states: List<State>) {
        for (c in components) this.components[c] = owner
        for (s in states) this.states[s] = owner
    }

    fun of(component: Component): Any? = components[component]
    fun of(state: State): Any? = states[state]
}

/**
 * "Why is this off?", for Jade: from a part or machine with no voltage, it looks along its circuit for what is open
 * between it and a live one (a breaker, a switch, a fuse, a battery cut off) or, with nothing open, for a source that
 * stopped (a generator, a battery), and names it with where it is and why.
 */
object WhyOff {
    /** Below this, a source gives nothing; above [LIVE], the other side of something open is live. */
    private const val DEAD = 1.0
    private const val LIVE = 5.0
    /** A resistance from which a connection counts as open: switches open at 1 GΩ. */
    private const val OPEN = 1e6
    /** States looked at, at most: a big grid is not walked whole for a tooltip. */
    private const val LIMIT = 4000

    /**
     * The line for Jade, or null when it is on, has no power pins, or is a source itself. On means a running source
     * on its side of anything open: a line beyond an open breaker with nothing on it floats at the voltage of the
     * other side, so its own voltage does not tell.
     */
    fun explain(element: Any, loads: List<State>, components: List<Component>): String? {
        val power = loads.filter { it !is NbtElectricalGateInput && it !is NbtElectricalGateOutput && it !is NbtElectricalGateInputOutput }
        if (power.isEmpty() || power.all { it.subSystem == null }) return null
        // Generators and batteries say for themselves why they give nothing.
        if (components.any { it is VoltageSource || it is CurrentSource }) return null

        val seen = HashSet<State>()
        val queue = ArrayDeque<State>()
        for (s in power) if (seen.add(s)) queue.add(s)
        var openLive: Any? = null
        var openDead: Any? = null
        var unknownOpenLive = false
        val stopped = LinkedHashSet<Any>()
        while (queue.isNotEmpty() && seen.size < LIMIT) {
            val s = queue.poll()
            for (c in s.connectedComponents) {
                if (c is VoltageSource || c is CurrentSource) {
                    val owner = SimOwners.of(c)
                    val off = (owner as? OffReason)?.offReason() != null
                    val gives = c !is VoltageSource || abs(c.voltage) > DEAD
                    // A running source on this side: it is on.
                    if (!off && gives && owner !== element) return null
                    if (owner != null && owner !== element) stopped.add(owner)
                }
                val others: List<State> = if (c is Bipole) listOfNotNull(if (c.aPin === s) c.bPin else c.aPin)
                else c.connectedStates.filterNotNull().filter { it !== s }
                for (other in others) {
                    if (c is Resistor && c.resistance >= OPEN) {
                        val owner = ownerOfOpen(c, s, other)
                        if (abs(other.state) > LIVE) {
                            if (owner == null) unknownOpenLive = true
                            else if (openLive == null) openLive = owner
                        } else if (openDead == null && owner != null && owner !== element) openDead = owner
                        continue
                    }
                    if (seen.add(other)) queue.add(other)
                }
            }
        }
        // Too big a circuit to walk for a tooltip: say nothing rather than something wrong.
        if (queue.isNotEmpty()) return null
        openLive?.let { return tr("Open on its way: %1$", describe(it)) }
        stopped.firstOrNull { (it as? OffReason)?.offReason() != null }?.let { return tr("No supply: %1$", describe(it)) }
        if (unknownOpenLive) return tr("An open connection on its way")
        openDead?.let { return tr("Open on its way, and dead beyond: %1$", describe(it)) }
        stopped.firstOrNull()?.let { return tr("No supply: %1$", describe(it)) }
        return tr("No supply: nothing feeds this circuit")
    }

    /** The element that opened [c]: its own, or for a connection between two blocks, the side cut off. */
    private fun ownerOfOpen(c: Component, here: State, there: State): Any? {
        SimOwners.of(c)?.let { return it }
        if (c is ElectricalConnection) {
            val a = here as? ElectricalLoad
            val b = there as? ElectricalLoad
            val cut = listOfNotNull(a, b).maxByOrNull { it.serialResistance } ?: return null
            return SimOwners.of(cut)
        }
        return null
    }

    private fun describe(e: Any): String {
        val (name, at, label) = when (e) {
            is TransparentNodeElement -> Triple(e.transparentNodeDescriptor.name, e.node?.coordinate, e.label)
            is SixNodeElement -> Triple(e.sixNodeElementDescriptor.name, e.coordinate, e.label)
            else -> Triple(e.javaClass.simpleName, null, "")
        }
        val shown = if (label.isNotEmpty()) "$name \"$label\"" else name
        val where = at?.let { where(it) } ?: ""
        val reason = (e as? OffReason)?.offReason() ?: stateLine(e)
        return listOf(shown + where, reason).filterNotNull().filter { it.isNotBlank() }.joinToString(": ")
    }

    private fun where(c: Coordinate) = " (${c.x}, ${c.y}, ${c.z})"

    private fun stateLine(e: Any): String? = try {
        when (e) {
            is TransparentNodeElement -> e.getWaila()[tr("State")]
            is SixNodeElement -> e.getWaila()?.get(tr("State"))
            else -> null
        }
    } catch (_: RuntimeException) {
        null
    }
}
