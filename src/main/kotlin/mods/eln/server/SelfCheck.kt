package mods.eln.server

import mods.eln.Eln
import mods.eln.compat.*
import mods.eln.ghost.GhostBlock
import mods.eln.misc.Coordinate
import mods.eln.node.NodeBase
import mods.eln.node.NodeBlock
import mods.eln.node.NodeManager
import mods.eln.node.six.SixNode
import mods.eln.node.transparent.TransparentNode
import net.minecraft.core.BlockPos

/**
 * Looks for machines in the loaded world that something went wrong with, and fixes what it safely can:
 * - a ghost block of a machine missing (put back if the place is free),
 * - a ghost block whose machine is gone (removed),
 * - a machine whose block is gone, still simulated (removed),
 * - inventory slots holding emptied or overfull stacks (emptied, or brought down to the stack size).
 * It only looks at loaded chunks, and costs nothing while it is not run.
 */
object SelfCheck {
    class Report(val lines: List<String>, val problems: Int, val fixed: Int)

    fun run(fix: Boolean): Report {
        val lines = ArrayList<String>()
        var problems = 0
        var fixed = 0
        val manager = NodeManager.instance ?: return Report(listOf("No world loaded."), 0, 0)
        for (node in ArrayList(manager.nodeList)) {
            val c = node.coordinate
            if (!c.worldExist) continue
            val level = c.world()
            val pos = BlockPos(c.x, c.y, c.z)
            if (!level.isLoaded(pos)) continue
            val block = level.getBlockState(pos).block
            if (block !is NodeBlock && block !is mods.eln.node.simple.SimpleNodeBlock && block !is GhostBlock) {
                // Left in the save without its block: simulated for nothing, unseen.
                problems++
                if (fix) {
                    try {
                        node.disconnect()
                    } catch (_: RuntimeException) {
                    }
                    manager.removeNode(node)
                    fixed++
                    lines.add("Removed a machine left without its block at ${c.x} ${c.y} ${c.z}")
                } else lines.add("Machine without its block at ${c.x} ${c.y} ${c.z}")
                continue
            }
            if (node is TransparentNode) {
                val element = node.element ?: continue
                val ghosts = element.transparentNodeDescriptor.getGhostGroupFront(element.front)
                if (ghosts != null) for (g in ghosts.elementList) {
                    val gc = c.newWithOffset(g.x, g.y, g.z)
                    val ghost = Eln.ghostManager.getGhost(gc)
                    if (ghost != null && ghost.observatorCoordonate == c) continue
                    problems++
                    val gpos = BlockPos(gc.x, gc.y, gc.z)
                    val free = ghost == null && level.getBlockState(gpos).canBeReplaced()
                    if (fix && free) {
                        Eln.ghostManager.createGhost(gc, c, element.transparentNodeDescriptor.ghostGroupUuid, g.block, g.meta)
                        fixed++
                        lines.add("Put back a ghost block of ${element.transparentNodeDescriptor.name} at ${gc.x} ${gc.y} ${gc.z}")
                    } else {
                        lines.add("Ghost block of ${element.transparentNodeDescriptor.name} missing at ${gc.x} ${gc.y} ${gc.z}" +
                            if (!free) " (something is in the way)" else "")
                    }
                }
                element.inventory?.let { inv -> val (p, f) = checkInventory(inv, fix); problems += p; fixed += f }
            }
            if (node is SixNode) {
                for (e in node.sideElementList) {
                    val inv = e?.inventory ?: continue
                    val (p, f) = checkInventory(inv, fix)
                    problems += p
                    fixed += f
                }
            }
        }
        // Ghost blocks of machines that are gone.
        for ((gc, ghost) in HashMap(Eln.ghostManager.ghostTable)) {
            gc ?: continue
            if (!gc.worldExist) continue
            if (!gc.world().isLoaded(BlockPos(gc.x, gc.y, gc.z))) continue
            val owner = ghost.observatorCoordonate
            if (owner != null && (manager.getNodeFromCoordonate(owner) != null || Eln.ghostManager.getObserver(owner) != null)) continue
            problems++
            if (fix) {
                if (gc.world().getBlockState(BlockPos(gc.x, gc.y, gc.z)).block is GhostBlock) Eln.ghostManager.removeGhostAndBlock(gc)
                else Eln.ghostManager.removeGhost(gc)
                fixed++
                lines.add("Removed a ghost block left behind at ${gc.x} ${gc.y} ${gc.z}")
            } else lines.add("Ghost block left behind at ${gc.x} ${gc.y} ${gc.z}")
        }
        return Report(lines, problems, fixed)
    }

    private fun checkInventory(inv: IInventory, fix: Boolean): Pair<Int, Int> {
        var problems = 0
        var fixed = 0
        for (i in 0 until inv.sizeInventory) {
            // Read the slot without the inventory's own clean-up, which would hide an emptied stack.
            val stack = inv.getItem(i)
            if (stack.isEmpty) continue
            val max = minOf(stack.maxStackSize, inv.inventoryStackLimit)
            if (stack.count > max) {
                problems++
                if (fix) {
                    stack.count = max
                    fixed++
                }
            }
        }
        if (fixed > 0) inv.markDirty()
        return problems to fixed
    }

    /** At server start: fixes what it can, and says so in the log. */
    fun atStartup() {
        val report = run(true)
        if (report.problems == 0) {
            Eln.logger.info("Self-check: no problems found in the loaded machines.")
            return
        }
        Eln.logger.warn("Self-check: {} problems in the loaded machines, {} fixed.", report.problems, report.fixed)
        for (line in report.lines.take(50)) Eln.logger.warn("Self-check: {}", line)
    }
}
