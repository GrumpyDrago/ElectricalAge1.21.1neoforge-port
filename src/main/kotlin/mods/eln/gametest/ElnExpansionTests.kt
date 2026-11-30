package mods.eln.gametest

import mods.eln.compat.tagCompound
import mods.eln.Eln
import mods.eln.item.ThermalCamera
import mods.eln.misc.Coordinate
import mods.eln.misc.Direction
import mods.eln.misc.LRDU
import mods.eln.misc.removeMultipleItems
import mods.eln.misc.totalItemsCarried
import mods.eln.node.NodeManager
import mods.eln.node.six.SixNode
import mods.eln.node.six.SixNodeElement
import mods.eln.node.transparent.TransparentNode
import mods.eln.node.transparent.TransparentNodeElement
import mods.eln.sim.mna.misc.MnaConst
import mods.eln.sim.renewable.PmgWindSource
import mods.eln.sim.renewable.PvCurveSource
import mods.eln.sixnode.electricalbreaker.ElectricalBreakerContainer
import mods.eln.sixnode.electricalsource.ElectricalSourceElement
import mods.eln.sixnode.mppt.MpptControllerElement
import mods.eln.sixnode.oscilloscope.OscilloscopeElement
import mods.eln.sixnode.protection.OvercurrentRelayElement
import mods.eln.sixnode.protection.OvercurrentRelayLogic
import mods.eln.sixnode.protection.SwitchgearElement
import mods.eln.sixnode.protection.TransferSwitchElement
import mods.eln.sixnode.protection.TransferSwitchLogic
import mods.eln.transparentnode.battery.BatteryContainer
import mods.eln.transparentnode.battery.BatteryDescriptor
import mods.eln.transparentnode.battery.BatteryElement
import mods.eln.sixnode.breakerbox.BreakerBoxElement
import mods.eln.sixnode.breakerbox.BreakerBoxLogic
import mods.eln.sixnode.electricalcable.ElectricalCableElement
import mods.eln.sixnode.electricalcable.PowerBundle
import mods.eln.sixnode.electricalcable.PowerBundleCableElement
import net.minecraft.world.entity.EntityType
import net.minecraft.core.BlockPos
import net.minecraft.gametest.framework.GameTest
import net.minecraft.gametest.framework.GameTestHelper
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.level.block.Blocks
import net.neoforged.neoforge.gametest.GameTestHolder
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import net.minecraft.core.Direction as McDirection

/** The parts added on the expansion-testing branch, wired up in a world. */
@GameTestHolder(Eln.MODID)
@PrefixGameTestTemplate(false)
object ElnExpansionTests {
    private const val EMPTY = "empty"

    @Suppress("DEPRECATION")
    private fun player(helper: GameTestHelper): ServerPlayer = helper.makeMockServerPlayerInLevel()

    private fun floor(helper: GameTestHelper) {
        for (x in 0..10) for (z in 0..10) helper.setBlock(BlockPos(x, 0, z), Blocks.STONE)
    }

    private fun placeSix(helper: GameTestHelper, player: ServerPlayer, name: String, pos: BlockPos): SixNode {
        val p = helper.absolutePos(pos)
        val placed = Eln.sixNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, helper.level, p.x, p.y, p.z, 1)
        helper.assertTrue(placed, "$name was not placed")
        return NodeManager.instance!!.getNodeFromCoordonate(Coordinate(p.x, p.y, p.z, helper.level)) as SixNode
    }

    private fun placeTransparent(helper: GameTestHelper, player: ServerPlayer, name: String, pos: BlockPos): TransparentNode {
        val p = helper.absolutePos(pos)
        val placed = Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, helper.level, p.x, p.y, p.z, 1)
        helper.assertTrue(placed, "$name was not placed")
        return NodeManager.instance!!.getNodeFromCoordonate(Coordinate(p.x, p.y, p.z, helper.level)) as TransparentNode
    }

    /** A part on the floor at [pos]; its front points to [front] in the world. */
    private inline fun <reified T : SixNodeElement> part(
        helper: GameTestHelper, player: ServerPlayer, name: String, pos: BlockPos, front: McDirection
    ): T {
        val element = placeSix(helper, player, name, pos).getElement(Direction.YN) as T
        element.front = Direction.YN.getLRDUGoingTo(Direction.from(front))!!
        return element
    }

    /** Where the [lrdu] side of a part on the floor at [pos] leads. */
    private fun beside(pos: BlockPos, lrdu: LRDU): BlockPos = pos.relative(Direction.YN.applyLRDU(lrdu).toForge())

    private fun source(helper: GameTestHelper, player: ServerPlayer, pos: BlockPos, voltage: Double): ElectricalSourceElement {
        val s = placeSix(helper, player, "Electrical Source", pos).getElement(Direction.YN) as ElectricalSourceElement
        s.voltageSource.setVoltage(voltage)
        return s
    }

    private fun withCable(element: SwitchgearElement) {
        element.inventory.setInventorySlotContents(ElectricalBreakerContainer.cableSlotId, Eln.findItemStack("Low Voltage Cable", 1))
        element.inventory.markDirty()
        element.inventoryChanged()
        element.sixNode!!.reconnect()
    }

    /** A short circuit trips the relay at once and it locks out. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun relayTripsOnAShortCircuit(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val relay = part<OvercurrentRelayElement>(helper, player, "Overcurrent Protection Relay", pos, McDirection.EAST)
        source(helper, player, beside(pos, relay.front), 50.0)
        placeSix(helper, player, "Ground Cable", beside(pos, relay.front.inverse()))
        withCable(relay)
        relay.logic.close()
        helper.succeedWhen {
            helper.assertTrue(relay.logic.state == OvercurrentRelayLogic.State.LOCKED_OUT,
                "still ${relay.logic.state} at ${relay.contact.current} A")
            helper.assertTrue(relay.logic.lastTripCurrent > relay.logic.effectivePickup * 8,
                "tripped at ${relay.logic.lastTripCurrent} A")
            helper.assertTrue(relay.contact.resistance >= MnaConst.highImpedance, "the contact is still closed")
        }
    }

    /** Below its pickup the relay stays closed and passes the current. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun relayCarriesNormalLoad(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val relay = part<OvercurrentRelayElement>(helper, player, "Overcurrent Protection Relay", pos, McDirection.EAST)
        source(helper, player, beside(pos, relay.front), 50.0)
        source(helper, player, beside(pos, relay.front.inverse()), 49.0)
        withCable(relay)
        relay.logic.close()
        helper.runAfterDelay(60) {
            helper.assertTrue(relay.logic.closed, "it tripped: ${relay.logic.state} at ${relay.logic.lastTripCurrent} A")
            helper.assertTrue(abs(relay.contact.current) > 0.1, "no current through it")
            helper.succeed()
        }
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    @JvmStatic
    fun transferSwitchFallsBackAndReturns(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val ats = part<TransferSwitchElement>(helper, player, "Automatic Transfer Switch", pos, McDirection.SOUTH)
        val mains = source(helper, player, beside(pos, ats.front.inverse()), 50.0)
        source(helper, player, beside(pos, ats.front.left()), 50.0)
        withCable(ats)
        ats.logic.retransferDelay = 1.0
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(ats.logic.source == TransferSwitchLogic.Source.PRIMARY, "not on the mains: ${ats.logic.source}") }
            .thenExecute { mains.voltageSource.setVoltage(0.0) }
            .thenWaitUntil {
                helper.assertTrue(ats.logic.source == TransferSwitchLogic.Source.BACKUP, "not on the backup: ${ats.logic.source}")
                helper.assertTrue(abs(ats.outLoad.voltage - 50) < 2, "output at ${ats.outLoad.voltage} V on the backup")
            }
            .thenExecute { mains.voltageSource.setVoltage(50.0) }
            .thenWaitUntil { helper.assertTrue(ats.logic.source == TransferSwitchLogic.Source.PRIMARY, "did not return: ${ats.logic.source}") }
            .thenSucceed()
    }

    /** A battery with a BMS in its addon slot is cut off when flat, and taking the BMS out connects it again. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun batteryManagementAddonCutsOffAFlatBattery(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val battery = placeTransparent(helper, player, "Cost Oriented Battery", BlockPos(5, 1, 5)).element as BatteryElement
        val plain = placeTransparent(helper, player, "Cost Oriented Battery", BlockPos(2, 1, 5)).element as BatteryElement
        for (b in listOf(battery, plain)) {
            b.batteryProcess.charge = 0.02
            b.dischargeResistor.resistance = 5.0
        }
        battery.inventory.setInventorySlotContents(BatteryContainer.BMS_SLOT, Eln.findItemStack("Battery Management System", 1))
        battery.inventory.markDirty()
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(battery.hasBms, "the BMS in the slot is not seen")
                helper.assertTrue(battery.bmsOpen, "not cut off at ${battery.batteryProcess.charge}")
                helper.assertTrue(battery.positiveLoad.serialResistance >= MnaConst.highImpedance, "still connected")
                helper.assertTrue(!plain.bmsOpen, "a battery without a BMS was cut off")
            }
            .thenExecute {
                battery.inventory.setInventorySlotContents(BatteryContainer.BMS_SLOT, null)
                battery.inventory.markDirty()
                helper.assertTrue(!battery.hasBms && !battery.bmsOpen, "still managed with the slot empty")
            }
            .thenSucceed()
    }

    /** The BMS is a battery addon: the server will not place it as a part, whatever the client says. */
    @GameTest(template = EMPTY)
    @JvmStatic
    fun batteryManagementIsNotPlacedAsAPart(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val p = helper.absolutePos(BlockPos(5, 1, 5))
        val placed = Eln.sixNodeItem.placeBlockAt(Eln.findItemStack("Battery Management System", 1), player, helper.level, p.x, p.y, p.z, 1)
        helper.assertTrue(!placed, "the BMS was placed as a part")
        helper.assertTrue(NodeManager.instance!!.getNodeFromCoordonate(Coordinate(p.x, p.y, p.z, helper.level)) == null, "a node was left behind")
        helper.succeed()
    }

    /** The life oriented batteries do not wear out, however hard they are worked, and older worn ones are healed. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    @JvmStatic
    fun lifeOrientedBatteriesDoNotWear(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val names = listOf("Life Oriented Battery", "Life Oriented Lead-Acid Battery", "Life Oriented LiFePO4 Battery", "Cost Oriented Battery")
        val batteries = names.mapIndexed { i, n -> placeTransparent(helper, player, n, BlockPos(1 + 2 * i, 1, 5)).element as BatteryElement }
        for (b in batteries) b.dischargeResistor.resistance = 2.0
        helper.runAfterDelay(60) {
            for ((i, b) in batteries.withIndex()) {
                if (b.descriptor.lifeEnable) {
                    helper.assertTrue(b.batteryProcess.life < 1.0, "${names[i]} did not wear at all")
                } else {
                    helper.assertTrue(b.batteryProcess.life == 1.0, "${names[i]} wore to ${b.batteryProcess.life}")
                }
            }
            helper.succeed()
        }
    }

    /** From a 100 V source into a 50 V "battery", across the voltages, as a buck converter does. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    @JvmStatic
    fun mpptChargesABatteryFromAHigherVoltage(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val mppt = part<MpptControllerElement>(helper, player, "MPPT Charge Controller", pos, McDirection.EAST)
        source(helper, player, beside(pos, mppt.front), 100.0)
        source(helper, player, beside(pos, mppt.front.inverse()), 50.0)
        mppt.sixNode!!.reconnect()
        helper.succeedWhen {
            helper.assertTrue(mppt.outputPower > 500, "gives ${mppt.outputPower} W from ${mppt.inputPower} W, ${mppt.logic.mode}")
            helper.assertTrue(mppt.outputPower <= mppt.inputPower, "makes energy: ${mppt.outputPower} W from ${mppt.inputPower} W")
        }
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun oscilloscopeRecordsAVoltage(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val scope = part<OscilloscopeElement>(helper, player, "Oscilloscope", pos, McDirection.EAST)
        source(helper, player, beside(pos, scope.front), 42.0)
        scope.sixNode!!.reconnect()
        helper.succeedWhen {
            helper.assertTrue(scope.trace.count >= 3, "only ${scope.trace.count} points")
            val last = scope.trace.get(0, scope.trace.count - 1)
            helper.assertTrue(abs(last - 42) < 1, "channel 1 reads $last V")
            helper.assertTrue(scope.trace.scale(0) == 50.0, "scale ${scope.trace.scale(0)}")
        }
    }

    /**
     * Into a real battery, which floats: its + on the back of the controller and its - on ground, which is the
     * controller's common negative. It finds the battery's voltage by itself.
     */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    @JvmStatic
    fun mpptChargesARealBattery(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val batteryPos = BlockPos(5, 1, 5)
        val battery = placeTransparent(helper, player, "Lithium-Ion Battery", batteryPos).element as BatteryElement
        val plus = battery.front.left().toForge()
        val mpptPos = batteryPos.relative(plus)
        val mppt = part<MpptControllerElement>(helper, player, "MPPT Charge Controller", mpptPos, plus)
        source(helper, player, beside(mpptPos, mppt.front), 100.0)
        placeSix(helper, player, "Ground Cable", batteryPos.relative(battery.front.right().toForge()))
        mppt.sixNode!!.reconnect()
        battery.batteryProcess.charge = 0.5
        val start = 0.5
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(mppt.bankSize == 1, "found ${mppt.bankSize} batteries at ${mppt.outSource.restVoltage} V")
                helper.assertTrue(mppt.outputPower > 200, "gives ${mppt.outputPower} W at ${mppt.outLoad.voltage} V, ${mppt.logic.mode}")
                helper.assertTrue(battery.batteryProcess.charge > start, "the battery is not charging: ${battery.batteryProcess.charge}")
                helper.assertTrue(mppt.outLoad.voltage <= mppt.effectiveChargeVoltage + 0.5, "charges at ${mppt.outLoad.voltage} V")
            }
            .thenSucceed()
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    @JvmStatic
    fun chemistryBatteriesFollowTheirCurves(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val names = listOf("Lead-Acid Battery", "Nickel-Cadmium Battery", "Lithium-Ion Battery", "LiFePO4 Battery")
        val batteries = names.mapIndexed { i, n -> placeTransparent(helper, player, n, BlockPos(1 + 2 * i, 1, 5)).element as BatteryElement }
        helper.runAfterDelay(20) {
            for ((i, b) in batteries.withIndex()) {
                val chemistry = b.descriptor.chemistry
                helper.assertTrue(chemistry != null && b.chemistryProcess != null, "${names[i]} has no chemistry")
                val expected = chemistry!!.voltageFunction.getValue(b.batteryProcess.charge) * b.descriptor.electricalU
                helper.assertTrue(abs(b.batteryProcess.u - expected) < 0.5, "${names[i]}: ${b.batteryProcess.u} V, expected $expected")
                helper.assertTrue(b.chemistryProcess!!.celsius in -40.0..60.0, "${names[i]} at ${b.chemistryProcess!!.celsius} °C")
                // Unused, it does not age, whatever its temperature.
                helper.assertTrue(b.batteryProcess.life == 1.0, "${names[i]} aged to ${b.batteryProcess.life} while idle")
            }
            helper.succeed()
        }
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    @JvmStatic
    fun thermalCameraSeesNearbyParts(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val node = placeTransparent(helper, player, "Lead-Acid Battery", BlockPos(5, 1, 5))
        val p = helper.absolutePos(BlockPos(5, 2, 7))
        player.moveTo(p.x + 0.5, p.y.toDouble(), p.z + 0.5)
        helper.runAfterDelay(5) {
            val t = ThermalCamera.hottest(node)
            helper.assertTrue(t != null && t in -40.0..60.0, "the battery reads $t °C")
            val c = node.coordinate
            helper.assertTrue(ThermalCamera.scan(player).any { it.x == c.x && it.y == c.y && it.z == c.z }, "the camera does not see it")
            helper.succeed()
        }
    }

    private fun field(o: Any, name: String): Any? {
        var c: Class<*>? = o.javaClass
        while (c != null) {
            try {
                return c.getDeclaredField(name).apply { isAccessible = true }.get(o)
            } catch (_: NoSuchFieldException) {
                c = c.superclass
            }
        }
        return null
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    @JvmStatic
    fun newGeneratorsUseTheirPhysics(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val turbine = placeTransparent(helper, player, "Permanent-Magnet Wind Turbine", BlockPos(2, 1, 5)).element!!
        helper.assertTrue(field(turbine, "powerSource") is PmgWindSource, "the wind turbine has no rotor")
        val panel = placeTransparent(helper, player, "Monocrystalline Solar Panel", BlockPos(7, 1, 5)).element!!
        helper.assertTrue(field(panel, "powerSource") is PvCurveSource, "the solar panel has no curve")
        helper.succeed()
    }

    /**
     * The 2x3 rotating panel keeps the front it is placed with (it was always made to face north), and looks at the sky
     * from above its own footprint whichever way it faces.
     */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    @JvmStatic
    fun rotatingSolarPanelFacesWhereItIsPlaced(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val fronts = HashSet<Direction>()
        for ((yaw, pos) in listOf(0f to BlockPos(2, 1, 2), 90f to BlockPos(7, 1, 2), 180f to BlockPos(2, 1, 7),
            270f to BlockPos(7, 1, 7))) {
            player.yRot = yaw
            val element = placeTransparent(helper, player, "2x3 Rotating Solar Panel", pos).element
                as mods.eln.transparentnode.solarpanel.SolarPanelElement
            val front = element.front
            fronts.add(front)
            val o = (element.descriptor as mods.eln.transparentnode.solarpanel.SolarPanelDescriptor).solarOffset(front)
            val under = helper.absolutePos(pos).offset(o[0], o[1] - 1, o[2])
            helper.assertTrue(!helper.level.getBlockState(under).isAir, "facing $front, the panel looks at the sky from off its footprint")
        }
        helper.assertTrue(fronts.size == 4, "the panels face only $fronts")
        helper.succeed()
    }

    /**
     * A feeder crossover with a supply cable across and a busway along: an 800 V source feeds a load through the
     * supply cable's line, a 400 V one stands on the busway's, and neither line takes the other's voltage.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun feederCrossoverKeepsItsLinesApart(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val c = BlockPos(5, 1, 5)
        val crossover = placeSix(helper, player, "Feeder Crossover", c).getElement(Direction.YN)
            as mods.eln.sixnode.electricalcable.FeederCrossoverElement
        crossover.inventory.setItem(0, Eln.findItemStack("800V Supply Cable", 1))
        crossover.inventory.setItem(1, Eln.findItemStack("800V Busway", 1))
        crossover.inventoryChanged()
        fun at(lrdu: LRDU, n: Int): BlockPos = c.relative(Direction.YN.applyLRDU(lrdu).toForge(), n)
        placeSix(helper, player, "800V Supply Cable", at(LRDU.Left, 1))
        source(helper, player, at(LRDU.Left, 2), 800.0)
        val far = placeSix(helper, player, "800V Supply Cable", at(LRDU.Right, 1)).getElement(Direction.YN) as ElectricalCableElement
        placeSix(helper, player, "800V Busway", at(LRDU.Down, 1))
        placeSix(helper, player, "800V Busway", at(LRDU.Up, 1))
        source(helper, player, at(LRDU.Down, 2), 400.0)
        // 5 kW at the far end of the supply cable's line.
        Eln.simulator.addElectricalComponent(mods.eln.sim.mna.component.Resistor(far.electricalLoad, null).setResistance(800.0 * 800.0 / 5000.0))
        helper.startSequence()
            .thenWaitUntil {
                val across = crossover.loads[0]
                val along = crossover.loads[1]
                helper.assertTrue(abs(across.voltage - 800) < 10, "the supply line is at ${across.voltage} V")
                helper.assertTrue(abs(far.electricalLoad.current) > 5, "no current through the supply line: ${far.electricalLoad.current} A")
                helper.assertTrue(abs(along.voltage - 400) < 10, "the busway line is at ${along.voltage} V")
            }
            .thenSucceed()
    }

    /**
     * A feeder crossover routed to turn its lines: the supply cable's line from its left to its down side, the busway's
     * from its right to its up side, each still apart from the other.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun feederCrossoverTurnsItsLines(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val c = BlockPos(5, 1, 5)
        val crossover = placeSix(helper, player, "Feeder Crossover", c).getElement(Direction.YN)
            as mods.eln.sixnode.electricalcable.FeederCrossoverElement
        crossover.changeRouting(1)
        crossover.inventory.setItem(0, Eln.findItemStack("800V Supply Cable", 1))
        crossover.inventory.setItem(1, Eln.findItemStack("800V Busway", 1))
        crossover.inventoryChanged()
        fun at(lrdu: LRDU, n: Int): BlockPos = c.relative(Direction.YN.applyLRDU(lrdu).toForge(), n)
        placeSix(helper, player, "800V Supply Cable", at(LRDU.Left, 1))
        source(helper, player, at(LRDU.Left, 2), 800.0)
        val far = placeSix(helper, player, "800V Supply Cable", at(LRDU.Down, 1)).getElement(Direction.YN) as ElectricalCableElement
        placeSix(helper, player, "800V Busway", at(LRDU.Right, 1))
        placeSix(helper, player, "800V Busway", at(LRDU.Up, 1))
        source(helper, player, at(LRDU.Right, 2), 400.0)
        Eln.simulator.addElectricalComponent(mods.eln.sim.mna.component.Resistor(far.electricalLoad, null).setResistance(800.0 * 800.0 / 5000.0))
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(abs(far.electricalLoad.voltage - 800) < 10, "the turned supply line gives ${far.electricalLoad.voltage} V")
                helper.assertTrue(abs(far.electricalLoad.current) > 5, "no current round the turn: ${far.electricalLoad.current} A")
                helper.assertTrue(abs(crossover.loads[1].voltage - 400) < 10, "the busway line is at ${crossover.loads[1].voltage} V")
            }
            .thenSucceed()
    }

    /**
     * The Hub takes no feeder in its slots, and a Hub with a plain cable does not join a supply cable beside it, so no
     * feeder reaches a machine through it.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun hubTakesNoFeeder(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val c = BlockPos(5, 1, 5)
        val hub = placeSix(helper, player, "Hub", c).getElement(Direction.YN) as SixNodeElement
        val container = mods.eln.sixnode.hub.HubContainer(player, hub.inventory!!)
        helper.assertTrue(!container.slots[0].mayPlace(Eln.findItemStack("800V Supply Cable", 1)), "the Hub takes a supply cable")
        helper.assertTrue(!container.slots[0].mayPlace(Eln.findItemStack("800V Busway", 1)), "the Hub takes a busway")
        helper.assertTrue(container.slots[0].mayPlace(Eln.findItemStack("High Voltage Cable", 1)), "the Hub takes no plain cable")
        for (lrdu in listOf(LRDU.Left, LRDU.Right)) hub.inventory!!.setItem(lrdu.toInt(), Eln.findItemStack("High Voltage Cable", 1))
        hub.inventoryChanged()
        val left = c.relative(Direction.YN.applyLRDU(LRDU.Left).toForge())
        placeSix(helper, player, "800V Supply Cable", left)
        source(helper, player, left.relative(Direction.YN.applyLRDU(LRDU.Left).toForge()), 800.0)
        val plain = placeSix(helper, player, "High Voltage Cable", c.relative(Direction.YN.applyLRDU(LRDU.Right).toForge()))
            .getElement(Direction.YN) as ElectricalCableElement
        helper.startSequence()
            .thenIdle(40)
            .thenExecute {
                val l = hub.getElectricalLoad(LRDU.Left, 0)!!
                helper.assertTrue(abs(l.voltage) < 1, "the Hub joined the supply cable: ${l.voltage} V")
                helper.assertTrue(abs(plain.electricalLoad.voltage) < 1, "the plain cable past the Hub is at ${plain.electricalLoad.voltage} V")
            }
            .thenSucceed()
    }

    /**
     * A 200 V sub-main board fed by a supply cable: its left and right ways carry their loads through heavy supply
     * cables; a way set too low trips on the overload, with an alarm; a plain cable on the bottom way joins nothing;
     * the isolator cuts every way.
     */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    @JvmStatic
    fun subMainBoardFeedsItsWaysAndTrips(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val c = BlockPos(5, 1, 5)
        val board = part<mods.eln.sixnode.breakerbox.SubMainBoardElement>(helper, player, "200V Sub-Main Board", c, McDirection.NORTH)
        placeSix(helper, player, "200V Supply Cable", beside(c, board.front))
        source(helper, player, beside(beside(c, board.front), board.front), 200.0)
        fun way(i: Int, name: String) = placeSix(helper, player, name, beside(c, board.sideOf(i))).getElement(Direction.YN) as ElectricalCableElement
        val left = way(0, "200V Heavy Supply Cable")
        val plain = way(1, "Medium Voltage Cable")
        val right = way(2, "200V Heavy Supply Cable")
        board.sixNode!!.reconnect()
        // 30 A on each of the left and right ways, set for 40 A; the right one is then lowered to 20 A and overloaded.
        Eln.simulator.addElectricalComponent(mods.eln.sim.mna.component.Resistor(left.electricalLoad, null).setResistance(200.0 / 30))
        Eln.simulator.addElectricalComponent(mods.eln.sim.mna.component.Resistor(right.electricalLoad, null).setResistance(200.0 / 30))
        val alarms = ArrayList<String>()
        val listener = mods.eln.node.ElnAlarms.Listener { alarms.add(it.kind) }
        mods.eln.node.ElnAlarms.listeners.add(listener)
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(abs(left.electricalLoad.voltage - 200) < 5, "the left way is at ${left.electricalLoad.voltage} V")
                helper.assertTrue(board.core.wayCurrent(0) > 25, "the left way carries ${board.core.wayCurrent(0)} A")
                helper.assertTrue(abs(plain.electricalLoad.voltage) < 1, "a plain cable joined the board: ${plain.electricalLoad.voltage} V")
            }
            .thenExecute { board.computerCall("setRating", listOf(3.0, 20.0)) }
            .thenWaitUntil {
                helper.assertTrue(board.core.logic.state[2] == mods.eln.sixnode.breakerbox.BreakerBoxLogic.State.TRIPPED,
                    "the right way is ${board.core.logic.state[2]} at ${board.core.wayCurrent(2)} A")
                helper.assertTrue("tripped" in alarms, "no alarm: $alarms")
            }
            .thenExecute {
                helper.assertTrue(board.core.logic.state[0] == mods.eln.sixnode.breakerbox.BreakerBoxLogic.State.ON, "the left way tripped too")
                board.core.setIncomer(false)
            }
            .thenWaitUntil { helper.assertTrue(abs(left.electricalLoad.voltage) < 1, "the left way is live through the isolator: ${left.electricalLoad.voltage} V") }
            .thenExecute { mods.eln.node.ElnAlarms.listeners.remove(listener) }
            .thenSucceed()
    }

    /**
     * Discrimination: a breaker box fed from a sub-main board's way, shorted on its red line. The box's breaker trips at
     * once; the board's, which waits a moment on a short circuit, stays closed.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun subMainBoardHoldsWhileTheBoxTrips(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val c = BlockPos(5, 1, 2)
        val board = part<mods.eln.sixnode.breakerbox.SubMainBoardElement>(helper, player, "200V Sub-Main Board", c, McDirection.NORTH)
        placeSix(helper, player, "200V Supply Cable", beside(c, board.front))
        source(helper, player, beside(beside(c, board.front), board.front), 200.0)
        // The bottom way runs south, into a box facing it, whose bundle goes on south to a short on its red line.
        placeSix(helper, player, "200V Heavy Supply Cable", c.south())
        val box = part<BreakerBoxElement>(helper, player, "200V Breaker Box", c.south(2), McDirection.NORTH)
        placeSix(helper, player, "200V Power Bundle Cable", c.south(3))
        cable(helper, player, "Medium Voltage Cable", c.south(4), RED)
        placeSix(helper, player, "Ground Cable", c.south(5))
        helper.assertTrue(beside(c, board.sideOf(1)) == c.south(), "the bottom way does not run south")
        board.sixNode!!.reconnect()
        box.sixNode!!.reconnect()
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(box.logic.state[RED] == BreakerBoxLogic.State.TRIPPED, "the box's red breaker is ${box.logic.state[RED]}") }
            .thenIdle(20)
            .thenExecute {
                helper.assertTrue(board.core.logic.state[1] == mods.eln.sixnode.breakerbox.BreakerBoxLogic.State.ON,
                    "the board's way tripped too: ${board.core.logic.state[1]}")
                helper.assertTrue(box.logic.state.withIndex().all { it.index == RED || it.value == BreakerBoxLogic.State.ON },
                    "other breakers tripped: ${box.logic.state.toList()}")
            }
            .thenSucceed()
    }

    /** A wall along z = 6 (its face to the north, at z = 5), for parts hung on it; the floor under it. */
    private fun northWall(helper: GameTestHelper) {
        floor(helper)
        for (x in 0..10) for (y in 1..6) helper.setBlock(BlockPos(x, y, 6), Blocks.STONE)
    }

    /** A six-node part on the wall's face in the block at [at] (z = 5). */
    private fun onWall(helper: GameTestHelper, player: ServerPlayer, name: String, at: BlockPos): SixNodeElement {
        val a = helper.absolutePos(at)
        helper.assertTrue(Eln.sixNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, helper.level, a.x, a.y, a.z,
            McDirection.NORTH.get3DDataValue()), "no $name on the wall at $at")
        val node = NodeManager.instance!!.getNodeFromCoordonate(Coordinate(a.x, a.y, a.z, helper.level)) as SixNode
        return node.getElement(Direction.ZP)!!
    }

    /** A two block cabinet hung on the wall at [pos], facing north (away from it), placed as a player in front of it. */
    private fun hang(helper: GameTestHelper, player: ServerPlayer, name: String, pos: BlockPos): TransparentNodeElement {
        // Looking south, at the wall.
        player.yRot = 0f
        val e = placeTransparent(helper, player, name, pos).element!!
        helper.assertTrue(e.front == Direction.ZN, "$name faces ${e.front}, not away from the wall")
        return e
    }

    /**
     * The sub-main cabinet hung on a wall, high enough for a way below it: fed from the wall above it, it carries its
     * left and bottom ways' loads on cables along the wall, and a plain cable on the wall at its right joins nothing.
     */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    @JvmStatic
    fun subMainCabinetHangsOnAWall(helper: GameTestHelper) {
        val player = player(helper)
        northWall(helper)
        val pos = BlockPos(5, 2, 5)
        val cabinet = hang(helper, player, "200V Sub-Main Cabinet", pos) as mods.eln.sixnode.breakerbox.SubMainCabinetElement
        val feeder = onWall(helper, player, "Electrical Source", pos.above(2)) as ElectricalSourceElement
        feeder.voltageSource.setVoltage(200.0)
        val left = onWall(helper, player, "200V Heavy Supply Cable", pos.relative(cabinet.sideOf(0).toForge())) as ElectricalCableElement
        val below = onWall(helper, player, "200V Heavy Supply Cable", pos.below()) as ElectricalCableElement
        val plain = onWall(helper, player, "Medium Voltage Cable", pos.relative(cabinet.sideOf(2).toForge())) as ElectricalCableElement
        cabinet.node!!.reconnect()
        for (w in listOf(left, below))
            Eln.simulator.addElectricalComponent(mods.eln.sim.mna.component.Resistor(w.electricalLoad, null).setResistance(200.0 / 30))
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(abs(cabinet.core.inLoad.voltage - 200) < 5, "the feeder on top is at ${cabinet.core.inLoad.voltage} V")
                helper.assertTrue(cabinet.core.wayCurrent(0) > 25, "the left way carries ${cabinet.core.wayCurrent(0)} A")
                helper.assertTrue(cabinet.core.wayCurrent(1) > 25, "the bottom way carries ${cabinet.core.wayCurrent(1)} A")
                helper.assertTrue(abs(plain.electricalLoad.voltage) < 1, "a plain cable joined the cabinet: ${plain.electricalLoad.voltage} V")
            }
            .thenSucceed()
    }

    /** Each sub-main board, crafted alone, becomes the cabinet of its voltage, and back. */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun subMainBoardsCraftIntoEachOther(helper: GameTestHelper) {
        val access = helper.level.registryAccess()
        val recipes = helper.level.recipeManager.recipes.map { it.value() }
        fun turns(from: String, to: String) = recipes.any { r ->
            net.minecraft.world.item.ItemStack.isSameItem(r.getResultItem(access), Eln.findItemStack(to, 1)) &&
                r.ingredients.size == 1 && r.ingredients[0].test(Eln.findItemStack(from, 1))
        }
        for (v in listOf("50V", "200V", "800V")) {
            helper.assertTrue(turns("$v Sub-Main Board", "$v Sub-Main Cabinet"), "no $v board to cabinet")
            helper.assertTrue(turns("$v Sub-Main Cabinet", "$v Sub-Main Board"), "no $v cabinet to board")
        }
        helper.succeed()
    }

    /**
     * A 200 V main board hung on a wall, fed by a busway along the wall, its feeder conduit running along the wall past
     * two sub-main boards hung above it, one on line 1 and one on line 2: each line carries its own board's load, the
     * others nothing; a supply cable on the wall below the conduit joins nothing. Then line 1, set too low, trips on the
     * overload, and the main breaker and the sub-main board hold.
     */
    @GameTest(template = EMPTY, timeoutTicks = 800)
    @JvmStatic
    fun mainBoardFeedsSubMainBoardsByLine(helper: GameTestHelper) {
        val player = player(helper)
        northWall(helper)
        val pos = BlockPos(5, 2, 5)
        val mdb = hang(helper, player, "200V Main Distribution Board", pos) as mods.eln.sixnode.breakerbox.MainBoardElement
        val toBusway = mdb.buswaySide.toForge()
        onWall(helper, player, "200V Busway", pos.relative(toBusway))
        (onWall(helper, player, "Electrical Source", pos.relative(toBusway, 2)) as ElectricalSourceElement).voltageSource.setVoltage(200.0)
        // The conduit: four lengths along the wall out of its right, the boards on the wall above the 2nd and 4th.
        val along = mdb.conduitSide
        val cells = (1..4).map { pos.relative(along.toForge(), it) }
        for (c in cells) onWall(helper, player, "200V Feeder Conduit", c)
        fun board(cell: BlockPos, line: Int): Pair<mods.eln.sixnode.breakerbox.SubMainBoardElement, ElectricalCableElement> {
            val at = cell.above()
            val b = onWall(helper, player, "200V Sub-Main Board", at) as mods.eln.sixnode.breakerbox.SubMainBoardElement
            // Its feeder side down, to the conduit; its bottom way (opposite) then goes up the wall.
            b.front = Direction.ZP.getLRDUGoingTo(Direction.YN)!!
            repeat(line) { b.core.handle(mods.eln.sixnode.breakerbox.SubMainBoardSpec.NEXT_LINE, 0) }
            val way = onWall(helper, player, "200V Heavy Supply Cable", at.above()) as ElectricalCableElement
            b.sixNode!!.reconnect()
            return b to way
        }
        val (first, firstWay) = board(cells[1], 0)
        val (second, secondWay) = board(cells[3], 1)
        // A supply cable at 150 V on the wall below the conduit: it must not join it.
        onWall(helper, player, "200V Supply Cable", cells[0].below())
        source(helper, player, cells[0].below(), 150.0)
        mdb.node!!.reconnect()
        // 30 A on each board's way up the wall.
        for (w in listOf(firstWay, secondWay))
            Eln.simulator.addElectricalComponent(mods.eln.sim.mna.component.Resistor(w.electricalLoad, null).setResistance(200.0 / 30))
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(first.core.wayCurrent(1) > 25, "the board on line 1 carries ${first.core.wayCurrent(1)} A; " +
                    "mdb in ${mdb.core.inLoad.voltage} V, line 1 ${mdb.core.wayLoads[0].voltage} V, board in ${first.core.inLoad.voltage} V")
                helper.assertTrue(second.core.wayCurrent(1) > 25, "the board on line 2 carries ${second.core.wayCurrent(1)} A")
                helper.assertTrue(mdb.core.wayCurrent(0) in 25.0..35.0, "line 1 carries ${mdb.core.wayCurrent(0)} A")
                helper.assertTrue(mdb.core.wayCurrent(1) in 25.0..35.0, "line 2 carries ${mdb.core.wayCurrent(1)} A")
                helper.assertTrue(mdb.core.wayCurrent(2) < 1 && mdb.core.wayCurrent(3) < 1,
                    "lines 3 and 4 carry ${mdb.core.wayCurrent(2)} and ${mdb.core.wayCurrent(3)} A")
            }
            .thenExecute { mdb.computerCall("setRating", listOf(1.0, 10.0)) }
            .thenWaitUntil {
                helper.assertTrue(mdb.core.logic.state[0] == mods.eln.sixnode.breakerbox.BreakerBoxLogic.State.TRIPPED,
                    "line 1 is ${mdb.core.logic.state[0]} at ${mdb.core.wayCurrent(0)} A")
            }
            .thenExecute {
                helper.assertTrue(mdb.core.incomer.closed(0), "the main breaker tripped too")
                helper.assertTrue(mdb.core.logic.closed(1), "line 2 tripped too")
                helper.assertTrue(first.core.logic.closed(1) && first.core.incomer.closed(0), "the board on line 1 tripped instead")
            }
            .thenSucceed()
    }

    /**
     * The 800 V unit substation, fed 3.2 kV on a supply cable: 800 V out on its busway to a 40 kW load, through its
     * transformer and main board, and on all four lines of a feeder conduit. With the 3.2 kV side sagging to 3 kV, its
     * tap changer brings the low side back to 800 V.
     */
    @GameTest(template = EMPTY, timeoutTicks = 1400)
    @JvmStatic
    fun unitSubstationStepsDownAndRegulates(helper: GameTestHelper) =
        unitSubstation(helper, "800V", "3200V Supply Cable", 3200.0, 800.0, 40e3)

    /** The 200 V one, fed 800 V on a busway: 200 V out to a 16 kW load, and on its conduit, regulated as well. */
    @GameTest(template = EMPTY, timeoutTicks = 1400)
    @JvmStatic
    fun unitSubstation200StepsDownAndRegulates(helper: GameTestHelper) =
        unitSubstation(helper, "200V", "800V Busway", 800.0, 200.0, 16e3)

    private fun unitSubstation(helper: GameTestHelper, low: String, feeder: String, high: Double, nominal: Double, load: Double) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(4, 1, 4)
        val unit = placeTransparent(helper, player, "$low Unit Substation", pos).element
            as mods.eln.sixnode.breakerbox.UnitSubstationElement
        placeSix(helper, player, feeder, pos.relative(unit.highSide.toForge()))
        val hv = source(helper, player, pos.relative(unit.highSide.toForge(), 2), high)
        val out = placeSix(helper, player, "$low Busway", pos.relative(unit.buswaySide.toForge())).getElement(Direction.YN) as ElectricalCableElement
        val right = unit.front.right().toForge()
        val conduit = placeSix(helper, player, "$low Feeder Conduit", pos.relative(right, 2)).getElement(Direction.YN)
            as mods.eln.sixnode.electricalcable.FeederConduitElement
        unit.node!!.reconnect()
        Eln.simulator.addElectricalComponent(mods.eln.sim.mna.component.Resistor(out.electricalLoad, null).setResistance(nominal * nominal / load))
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(abs(out.electricalLoad.voltage - nominal) < nominal * 0.05, "the busway out is at ${out.electricalLoad.voltage} V")
                helper.assertTrue(abs(out.electricalLoad.current) > load / nominal * 0.9, "the load takes ${out.electricalLoad.current} A")
                helper.assertTrue(conduit.feederLines.all { abs(it.voltage - nominal) < nominal * 0.05 }, "the conduit's lines: ${conduit.feederLines.map { it.voltage }}")
                helper.assertTrue(abs(unit.hvLoad.voltage - high) < high * 0.03, "the high side is at ${unit.hvLoad.voltage} V")
            }
            .thenExecute { hv.voltageSource.setVoltage(high * 0.9375) }
            .thenWaitUntil {
                helper.assertTrue(unit.tap > 0, "the tap changer did not move: tap ${unit.tap}")
                helper.assertTrue(abs(out.electricalLoad.voltage - nominal) < nominal * 0.02, "the busway out is at ${out.electricalLoad.voltage} V, tap ${unit.tap}")
            }
            .thenSucceed()
    }

    /** A power cable on the floor at [pos], painted [color] (a brush color; 0, black, is unpainted). */
    private fun cable(helper: GameTestHelper, player: ServerPlayer, name: String, pos: BlockPos, color: Int): ElectricalCableElement {
        val element = placeSix(helper, player, name, pos).getElement(Direction.YN) as ElectricalCableElement
        ElectricalCableElement::class.java.getDeclaredField("color").apply { isAccessible = true }.setInt(element, color)
        element.sixNode!!.reconnect()
        return element
    }

    /**
     * Supply, breaker box, two lengths of bundle and a red cable out of it to a slightly lower source: the current
     * flows on the red line only. An unpainted cable on the bundle is on the black line, which is dead once its
     * breaker is off, as the source right beside the bundle does not connect to it.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun bundleCarriesEachColorOnItsOwnLine(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val boxPos = BlockPos(2, 1, 5)
        source(helper, player, BlockPos(1, 1, 5), 50.0)
        val box = part<BreakerBoxElement>(helper, player, "200V Breaker Box", boxPos, McDirection.WEST)
        val first = placeSix(helper, player, "200V Power Bundle Cable", BlockPos(3, 1, 5)).getElement(Direction.YN) as PowerBundleCableElement
        val second = placeSix(helper, player, "200V Power Bundle Cable", BlockPos(4, 1, 5)).getElement(Direction.YN) as PowerBundleCableElement
        val red = cable(helper, player, "Medium Voltage Cable", BlockPos(5, 1, 5), RED)
        // A bundle used as a plain multi-core cable, away from the box.
        val lone = placeSix(helper, player, "200V Power Bundle Cable", BlockPos(8, 1, 8)).getElement(Direction.YN) as PowerBundleCableElement
        placeSix(helper, player, "200V Power Bundle Cable", BlockPos(8, 1, 9))
        source(helper, player, BlockPos(6, 1, 5), 49.0)
        val black = cable(helper, player, "Medium Voltage Cable", BlockPos(4, 1, 6), 0)
        source(helper, player, BlockPos(3, 1, 4), 30.0)
        box.sixNode!!.reconnect()
        helper.startSequence()
            .thenWaitUntil {
                // Every breaker is on: each line is live from the supply, but only the red one carries current.
                helper.assertTrue(abs(red.electricalLoad.current) > 1, "no current on the red line: ${red.electricalLoad.current} A")
                helper.assertTrue(abs(first.bundleLoads[RED].voltage - 49.5) < 1, "red line at ${first.bundleLoads[RED].voltage} V")
                helper.assertTrue(abs(black.electricalLoad.voltage - 50) < 0.5, "the black cable is at ${black.electricalLoad.voltage} V")
                helper.assertTrue(abs(black.electricalLoad.current) < 0.01, "current on the black line: ${black.electricalLoad.current} A")
                // Fed by the box, both lengths are kept from overheating; the lone one is not.
                helper.assertTrue(first.fedByBreakerBox && second.fedByBreakerBox, "the bundle does not see the box")
                helper.assertTrue(!PowerBundle.reachesBreakerBox(lone), "the lone bundle thinks a box feeds it")
            }
            .thenExecute { box.toggle(0) }
            .thenWaitUntil {
                helper.assertTrue(abs(black.electricalLoad.voltage) < 0.5, "the black cable is at ${black.electricalLoad.voltage} V")
                helper.assertTrue(abs(first.bundleLoads[RED].voltage - 49.5) < 1, "red line at ${first.bundleLoads[RED].voltage} V")
                helper.assertTrue(box.logic.state.withIndex().all { it.index == 0 || it.value == BreakerBoxLogic.State.ON },
                    "a breaker tripped: ${box.logic.state.toList()}")
            }
            .thenSucceed()
    }

    /** A short circuit on one line trips its breaker at once, the others stay on, and the arc burns a pig nearby. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun breakerBoxTripsOnAShortCircuitWithAnArcFlash(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val boxPos = BlockPos(2, 1, 5)
        source(helper, player, BlockPos(1, 1, 5), 200.0)
        val box = part<BreakerBoxElement>(helper, player, "200V Breaker Box", boxPos, McDirection.WEST)
        placeSix(helper, player, "200V Power Bundle Cable", BlockPos(3, 1, 5))
        cable(helper, player, "Medium Voltage Cable", BlockPos(4, 1, 5), RED)
        placeSix(helper, player, "Ground Cable", BlockPos(5, 1, 5))
        box.sixNode!!.reconnect()
        val pig = helper.spawn(EntityType.PIG, BlockPos(2, 1, 7))
        val health = pig.health
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(box.logic.state[RED] == BreakerBoxLogic.State.TRIPPED, "the red breaker is ${box.logic.state[RED]}")
                helper.assertTrue(box.logic.tripCurrent[RED] > BreakerBoxLogic.MAGNETIC_TRIP * box.logic.ratedCurrent(RED),
                    "tripped at ${box.logic.tripCurrent[RED]} A")
                helper.assertTrue(box.logic.state.withIndex().all { it.index == RED || it.value == BreakerBoxLogic.State.ON },
                    "others tripped: ${box.logic.state.toList()}")
            }
            .thenWaitUntil { helper.assertTrue(pig.health < health || pig.isOnFire, "the pig was not hurt: ${pig.health}") }
            .thenSucceed()
    }

    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun batteriesStayCoolAtRatedPower(helper: GameTestHelper) {
        // Cooling is welcome, never needed: every battery and container, with nothing around it, stays under its
        // limit at its rated power in a hot place, and at its peak power in a mild one.
        val batteries = Eln.transparentNodeItem.descriptors.filterIsInstance<BatteryDescriptor>()
        helper.assertTrue(batteries.size >= 30, "only ${batteries.size} batteries")
        for (d in batteries) {
            fun rise(power: Double): Double {
                val current = power / d.electricalU
                return current * current * d.electricalRs * 2 * d.thermalRp / d.builtInCooling
            }
            helper.assertTrue(BatteryDescriptor.DESIGN_AMBIENT + rise(d.electricalStdP) < d.thermalWarmLimit - 5,
                "${d.name} rises ${rise(d.electricalStdP)} °C at its rated power")
            helper.assertTrue(20 + rise(d.electricalPMax) < d.thermalWarmLimit - 5,
                "${d.name} rises ${rise(d.electricalPMax)} °C at its peak power")
        }
        helper.succeed()
    }

    /** The 800 V box feeds an 800 V circuit through the 800 V bundle, and nothing burns. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun highVoltageBreakerBoxCarries800Volts(helper: GameTestHelper) =
        breakerBoxCircuit(helper, "800V Breaker Box", "800V Power Bundle Cable", "High Voltage Cable", 800.0, 799.0)

    /** The 50 V box and bundle with a 50 V circuit. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun lowVoltageBreakerBoxCarries50Volts(helper: GameTestHelper) =
        breakerBoxCircuit(helper, "50V Breaker Box", "50V Power Bundle Cable", "Low Voltage Cable", 50.0, 49.5)

    private fun breakerBoxCircuit(helper: GameTestHelper, boxName: String, bundleName: String, cableName: String, voltage: Double, end: Double) {
        val player = player(helper)
        floor(helper)
        val boxPos = BlockPos(2, 1, 5)
        source(helper, player, BlockPos(1, 1, 5), voltage)
        val box = part<BreakerBoxElement>(helper, player, boxName, boxPos, McDirection.WEST)
        val bundle = placeSix(helper, player, bundleName, BlockPos(3, 1, 5)).getElement(Direction.YN) as PowerBundleCableElement
        val red = cable(helper, player, cableName, BlockPos(4, 1, 5), RED)
        // A little below the supply, so a few amps flow, within the rating of the breakers.
        source(helper, player, BlockPos(5, 1, 5), end)
        box.sixNode!!.reconnect()
        helper.runAfterDelay(60) {
            helper.assertTrue(abs(red.electricalLoad.current) > 1, "no current: ${red.electricalLoad.current} A")
            helper.assertTrue(bundle.bundleLoads[RED].voltage > voltage * 0.985, "red line at ${bundle.bundleLoads[RED].voltage} V")
            helper.assertTrue(box.logic.state.all { it == BreakerBoxLogic.State.ON }, "a breaker tripped: ${box.logic.state.toList()}")
            helper.assertTrue(NodeManager.instance!!.getNodeFromCoordonate(box.sixNode!!.coordinate) != null, "the box burned out")
            helper.succeed()
        }
    }

    /** A breaker box feeds a conduit line for line; a plain cable out of the conduit, on the red line, carries it. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun breakerBoxFeedsAConduit(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        source(helper, player, BlockPos(1, 1, 5), 200.0)
        val box = part<BreakerBoxElement>(helper, player, "200V Breaker Box", BlockPos(2, 1, 5), McDirection.WEST)
        val conduit = placeSix(helper, player, "200V Power Conduit", BlockPos(3, 1, 5)).getElement(Direction.YN)
            as mods.eln.sixnode.electricalcable.PowerConduitElement
        conduit.sideLine[Direction.YN.getLRDUGoingTo(Direction.from(McDirection.EAST))!!.toInt()] = RED
        val out = cable(helper, player, "Medium Voltage Cable", BlockPos(4, 1, 5), 0)
        source(helper, player, BlockPos(5, 1, 5), 199.0)
        conduit.sixNode!!.reconnect()
        box.sixNode!!.reconnect()
        helper.runAfterDelay(60) {
            helper.assertTrue(abs(out.electricalLoad.current) > 1, "no current: ${out.electricalLoad.current} A")
            helper.assertTrue(conduit.bundleLoads[RED].voltage > 197, "red line at ${conduit.bundleLoads[RED].voltage} V")
            helper.assertTrue(box.logic.state.all { it == BreakerBoxLogic.State.ON }, "a breaker tripped: ${box.logic.state.toList()}")
            helper.succeed()
        }
    }

    /**
     * Machines stack what they make: four sand give four glass in the electrical furnace, four coal ore twelve coal in
     * the macerator. Their output used to vanish every second item (a negative decrStackSize on a 1.21 stack).
     */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    @JvmStatic
    fun machinesStackTheirOutput(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        fun field(o: Any, name: String): Any {
            var c: Class<*>? = o.javaClass
            while (c != null) {
                try { return c.getDeclaredField(name).apply { isAccessible = true }.get(o) } catch (_: NoSuchFieldException) { c = c.superclass }
            }
            throw IllegalStateException("no $name")
        }
        val furnace = placeTransparent(helper, player, "Electrical Furnace", BlockPos(3, 1, 3)).element
            as mods.eln.transparentnode.electricalfurnace.ElectricalFurnaceElement
        val fInv = furnace.inventory!!
        fInv.setInventorySlotContents(mods.eln.transparentnode.electricalfurnace.ElectricalFurnaceElement.inSlotId,
            net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SAND, 4))
        val fProcess = field(furnace, "slowRefreshProcess") as mods.eln.transparentnode.electricalfurnace.ElectricalFurnaceProcess
        repeat(4) { fProcess.smeltItem() }
        val glass = fInv.getStackInSlot(mods.eln.transparentnode.electricalfurnace.ElectricalFurnaceElement.outSlotId)
        helper.assertTrue(glass?.item == net.minecraft.world.item.Items.GLASS && glass.count == 4, "the furnace made $glass")

        val macerator = placeTransparent(helper, player, "50V Macerator", BlockPos(7, 1, 3)).element
            as mods.eln.transparentnode.electricalmachine.ElectricalMachineElement
        val mInv = macerator.inventory!!
        mInv.setInventorySlotContents(macerator.inSlotId, net.minecraft.world.item.ItemStack(Blocks.COAL_ORE, 4))
        val mProcess = field(macerator, "slowRefreshProcess") as mods.eln.sim.ElectricalStackMachineProcess
        repeat(4) { mProcess.smeltItem() }
        val coal = (0 until macerator.inSlotId).sumOf { mInv.getStackInSlot(it)?.takeIf { s -> s.item == net.minecraft.world.item.Items.COAL }?.count ?: 0 }
        helper.assertTrue(coal == 12, "the macerator made $coal coal")
        helper.assertTrue(mInv.getStackInSlot(macerator.inSlotId)?.isEmpty != false, "ore left: ${mInv.getStackInSlot(macerator.inSlotId)}")
        helper.succeed()
    }

    /** A 50 V box fed 200 V burns out. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun lowVoltageBreakerBoxBurnsOutOnTooHighAVoltage(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val boxPos = BlockPos(2, 1, 5)
        source(helper, player, BlockPos(1, 1, 5), 200.0)
        val box = part<BreakerBoxElement>(helper, player, "50V Breaker Box", boxPos, McDirection.WEST)
        val coordinate = box.sixNode!!.coordinate
        box.sixNode!!.reconnect()
        helper.succeedWhen {
            helper.assertTrue(NodeManager.instance!!.getNodeFromCoordonate(coordinate)?.let { (it as SixNode).getElement(Direction.YN) } !is BreakerBoxElement,
                "the 50 V box takes 200 V")
        }
    }

    /**
     * An overheated battery vents instead of exploding: it is still there, cut off and with less life, and a bucket of
     * water brings it back.
     */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    @JvmStatic
    fun overheatedBatteryVentsAndIsCooledWithWater(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val node = placeTransparent(helper, player, "Cost Oriented Battery", BlockPos(5, 1, 5))
        val battery = node.element as BatteryElement
        val life = battery.batteryProcess.life
        helper.startSequence()
            .thenExecute { battery.thermalLoad.temperatureCelsius = 150.0 }
            .thenWaitUntil { helper.assertTrue(battery.vented, "not vented at ${battery.thermalLoad.temperatureCelsius} degrees above ambient") }
            .thenExecute {
                helper.assertTrue(NodeManager.instance!!.getNodeFromCoordonate(node.coordinate) === node, "the battery is gone")
                helper.assertTrue(battery.positiveLoad.serialResistance >= MnaConst.highImpedance, "still connected")
                helper.assertTrue(battery.batteryProcess.life < life, "lost no life")
                // It stays off however long it waits, until it is cooled.
                battery.thermalLoad.temperatureCelsius = 0.0
            }
            .thenIdle(40)
            .thenExecute { helper.assertTrue(battery.vented, "came back by itself") }
            .thenExecute { battery.coolWithWater() }
            .thenWaitUntil {
                helper.assertTrue(!battery.vented, "still vented")
                helper.assertTrue(battery.positiveLoad.serialResistance < 1, "not reconnected")
            }
            .thenSucceed()
    }

    /**
     * A padlock locks a breaker box off and an electrical breaker open; nobody can switch them on until the lock is
     * taken off, and then they work again.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun lockoutKeepsSwitchesOpen(helper: GameTestHelper) {
        val player = player(helper)
        val other = player(helper)
        floor(helper)
        source(helper, player, BlockPos(1, 1, 5), 50.0)
        val box = part<BreakerBoxElement>(helper, player, "200V Breaker Box", BlockPos(2, 1, 5), McDirection.WEST)
        val bundle = placeSix(helper, player, "200V Power Bundle Cable", BlockPos(3, 1, 5)).getElement(Direction.YN) as PowerBundleCableElement
        box.sixNode!!.reconnect()
        val breaker = placeSix(helper, player, "Electrical Breaker", BlockPos(7, 1, 7)).getElement(Direction.YN)
            as mods.eln.sixnode.electricalbreaker.ElectricalBreakerElement
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(bundle.bundleLoads[RED].voltage > 49, "the line is dead before the lock") }
            .thenExecute {
                box.lockout.use(box, player)
                breaker.lockout.use(breaker, player)
                // Someone else's lock goes on too, and switching on does nothing.
                box.lockout.use(box, other)
                box.toggle(RED)
                box.toggle(RED)
                breaker.setSwitchState(true)
            }
            .thenWaitUntil {
                helper.assertTrue(abs(bundle.bundleLoads[RED].voltage) < 0.5, "the line is live while locked: ${bundle.bundleLoads[RED].voltage} V")
                helper.assertTrue(!breaker.switchState, "the breaker closed while locked")
            }
            .thenExecute {
                // Taking one lock off is not enough.
                box.lockout.use(box, player)
                helper.assertTrue(box.lockout.isLocked, "one lock opened it")
                box.lockout.use(box, other)
                breaker.lockout.use(breaker, player)
                breaker.setSwitchState(true)
            }
            .thenWaitUntil {
                helper.assertTrue(bundle.bundleLoads[RED].voltage > 49, "the line is dead after the locks came off")
                helper.assertTrue(breaker.switchState, "the breaker does not close after the lock came off")
            }
            .thenSucceed()
    }

    /** What a computer sees and does through the eln peripheral: a breaker box switched from afar, and a battery read. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun computersReadAndSwitchParts(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        source(helper, player, BlockPos(1, 1, 5), 50.0)
        val box = part<BreakerBoxElement>(helper, player, "200V Breaker Box", BlockPos(2, 1, 5), McDirection.WEST)
        val bundle = placeSix(helper, player, "200V Power Bundle Cable", BlockPos(3, 1, 5)).getElement(Direction.YN) as PowerBundleCableElement
        box.sixNode!!.reconnect()
        val battery = placeTransparent(helper, player, "Cost Oriented Battery", BlockPos(7, 1, 7)).element as BatteryElement
        val line = RED + 1
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(bundle.bundleLoads[RED].voltage > 49, "the line is dead") }
            .thenExecute {
                helper.assertTrue(box.computerCall("setBreaker", listOf(line.toDouble(), false)) == true, "setBreaker failed")
                helper.assertTrue(box.computerCall("setRating", listOf(line.toDouble(), 9.5)) == 10.0, "setRating did not round to 10 A")
            }
            .thenWaitUntil { helper.assertTrue(abs(bundle.bundleLoads[RED].voltage) < 0.5, "the line is live after switching off") }
            .thenExecute {
                @Suppress("UNCHECKED_CAST")
                val breakers = box.computerValues()["breakers"] as List<Map<String, Any?>>
                helper.assertTrue(breakers[RED]["state"] == "off" && breakers[RED]["rating"] == 10.0, "reads ${breakers[RED]}")
                // Locked out, a computer cannot switch it on.
                box.lockout.use(box, player)
                helper.assertTrue(box.computerCall("setBreaker", listOf(line.toDouble(), true)) == false, "switched on while locked")
                val values = battery.computerValues()
                helper.assertTrue(values["charge"] is Double && values["vented"] == false, "battery reads $values")
            }
            .thenSucceed()
    }

    /**
     * The three tiers: 3.2 kV into a step-up substation, 51.2 kV across to a distribution substation, 12.8 kV out to a
     * utility pole. Then the pole is shorted to the ground: the distribution substation's low voltage breaker trips at
     * once, and nothing burns.
     */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    @JvmStatic
    fun substationsStepUpAndDown(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val stepUp = placeTransparent(helper, player, "Step-Up Substation", BlockPos(2, 1, 2)).element
            as mods.eln.gridnode.substation.SubstationElement
        val distribution = placeTransparent(helper, player, "Distribution Substation", BlockPos(2, 1, 8)).element
            as mods.eln.gridnode.substation.SubstationElement
        val pole = placeTransparent(helper, player, "Direct Utility Pole", BlockPos(8, 1, 8)).element
            as mods.eln.gridnode.GridElement
        // The 3.2 kV supply in front of the step-up substation.
        val front = BlockPos(2, 1, 2).relative(stepUp.front.toForge())
        source(helper, player, front, 3200.0)
        stepUp.node!!.reconnect()
        // Wherever the player clicks, a line finds the side of its voltage, and different voltages are refused.
        val tower = placeTransparent(helper, player, "Transmission Tower", BlockPos(8, 1, 2)).element as mods.eln.gridnode.GridElement
        val choose = mods.eln.gridnode.GridElement.Companion::chooseSides
        for (clicked in Direction.entries) {
            helper.assertTrue(choose(tower, clicked, distribution, clicked)?.second == distribution.front.left(),
                "a tower clicked on $clicked does not go to the 51.2 kV side")
            helper.assertTrue(choose(distribution, clicked, pole, clicked)?.first == distribution.front.right(),
                "a pole clicked on $clicked does not go to the 12.8 kV side")
            helper.assertTrue(choose(stepUp, clicked, distribution, clicked) == stepUp.front.left() to distribution.front.left(),
                "the two substations do not join their 51.2 kV sides")
        }
        helper.assertTrue(choose(tower, Direction.XN, pole, Direction.XN) == null, "a tower joins a utility pole")
        // As a player does it: cable in hand, the tower, then the top of the substation, which is no side of it.
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Eln.findItemStack("High Voltage Cable", 64))
        tower.onBlockActivated(player, Direction.XP, 0f, 0f, 0f)
        distribution.onBlockActivated(player, Direction.YP, 0f, 0f, 0f)
        helper.assertTrue(tower.gridLinkList.any { it.getOtherElement(tower) === distribution }, "clicking did not link the tower")
        helper.assertTrue(tower.gridLinkList.first().getSide(distribution) == distribution.front.left(), "linked to the wrong side")
        val cable = Eln.instance.highVoltageCableDescriptor
        mods.eln.gridnode.GridLink.addLink(stepUp, distribution, stepUp.front.left(), distribution.front.left(), cable, 8)
        mods.eln.gridnode.GridLink.addLink(distribution, pole, distribution.front.right(), Direction.YP, cable, 8)
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(abs(stepUp.highLoad.voltage - 51200) < 1000, "step-up gives ${stepUp.highLoad.voltage} V")
                helper.assertTrue(abs(distribution.lowLoad.voltage - 12800) < 300, "distribution gives ${distribution.lowLoad.voltage} V")
            }
            .thenExecute {
                // Short the pole to the ground.
                val polePos = BlockPos(8, 1, 8)
                placeSix(helper, player, "Ground Cable", polePos.relative(McDirection.NORTH))
                placeSix(helper, player, "Ground Cable", polePos.relative(McDirection.SOUTH))
            }
            .thenWaitUntil {
                helper.assertTrue(distribution.lowRelay.state != mods.eln.sixnode.protection.OvercurrentRelayLogic.State.CLOSED,
                    "the low voltage breaker did not trip: ${distribution.lowRelay.state}")
            }
            .thenExecute {
                helper.assertTrue(distribution.node!!.coordinate.let { NodeManager.instance!!.getNodeFromCoordonate(it) } != null,
                    "the substation burned")
                // Locked out, it will not close.
                distribution.lockout.use(distribution, player)
                helper.assertTrue(!distribution.closeBreaker(false), "closed while locked out")
            }
            .thenSucceed()
    }

    /**
     * A SCADA monitor with an electrical breaker linked by hand and a battery reported by a transmitter next to it:
     * both show, the battery venting raises an alarm, and the monitor's switch opens the breaker.
     */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    @JvmStatic
    fun scadaMonitorShowsAndSwitchesDevices(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val monitor = placeSix(helper, player, "SCADA Monitor", BlockPos(1, 1, 1)).getElement(Direction.YN)
            as mods.eln.sixnode.scada.ScadaMonitorElement
        val breaker = placeSix(helper, player, "Electrical Breaker", BlockPos(5, 1, 1)).getElement(Direction.YN)
            as mods.eln.sixnode.electricalbreaker.ElectricalBreakerElement
        breaker.inventory!!.setInventorySlotContents(ElectricalBreakerContainer.cableSlotId, Eln.findItemStack("Low Voltage Cable", 1))
        breaker.inventoryChanged()
        breaker.setSwitchState(true)
        val battery = placeTransparent(helper, player, "Cost Oriented Battery", BlockPos(8, 1, 8)).element as BatteryElement
        placeSix(helper, player, "SCADA Transmitter", BlockPos(8, 1, 9))
        monitor.addDevices(listOf(mods.eln.sixnode.scada.DeviceRef.of(breaker)!!))
        val lines = { field(monitor, "current") as List<*> }
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(lines().size == 2, "the monitor shows ${lines().size} devices") }
            .thenExecute {
                val info = mods.eln.sixnode.scada.ScadaDevices.info(battery)
                helper.assertTrue(info[0].matches(Regex("Life: [0-9]+[.][0-9][0-9]%  Charge: .*")), "battery line: $info")
                helper.assertTrue(info.none { it.contains("Chemistry") }, "the chemistry is shown: $info")
            }
            .thenExecute { battery.vent() }
            .thenWaitUntil { helper.assertTrue(monitor.alarms == 1, "${monitor.alarms} alarms") }
            .thenExecute {
                val controls = mods.eln.sixnode.scada.ScadaDevices.controls(breaker)
                helper.assertTrue(controls.size == 1 && controls[0].closed, "breaker controls: ${controls.map { it.label to it.closed }}")
                controls[0].toggle()
                helper.assertTrue(!breaker.switchState, "the monitor did not open the breaker")
            }
            .thenSucceed()
    }

    /**
     * A small diesel set, fed coal, started: it cranks, then holds 800 V. Held a little below, it gives its rating and
     * keeps running; far below, it trips on overload with an alarm, and on a short circuit at once. And batteries in
     * ice cool faster.
     */
    @GameTest(template = EMPTY, timeoutTicks = 900)
    @JvmStatic
    fun dieselGeneratorStartsRegulatesAndTrips(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val genset = placeTransparent(helper, player, "Small Diesel Generator", pos).element
            as mods.eln.transparentnode.genset.GeneratorSetElement
        // A cable from its front to a source a little below its voltage, which takes all it can give.
        placeSix(helper, player, "800V Supply Cable", pos.relative(genset.front.toForge()))
        val load = source(helper, player, pos.relative(genset.front.toForge()).relative(genset.front.toForge()), 800.0)
        genset.node!!.reconnect()
        val coal = net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 8)
        repeat(8) { genset.feed(coal) }
        helper.assertTrue(genset.fuelHeat > 0 && coal.count == 0, "it took no coal: ${coal.count} left")
        val alarms = ArrayList<String>()
        val listener = mods.eln.node.ElnAlarms.Listener { alarms.add(it.kind) }
        mods.eln.node.ElnAlarms.listeners.add(listener)
        val battery = placeTransparent(helper, player, "Cost Oriented Battery", BlockPos(1, 1, 1)).element as BatteryElement
        for (d in listOf(McDirection.NORTH, McDirection.SOUTH, McDirection.EAST))
            helper.setBlock(BlockPos(1, 1, 1).relative(d), Blocks.ICE)
        helper.startSequence()
            .thenExecute { helper.assertTrue(genset.start(), "it did not start") }
            .thenWaitUntil {
                helper.assertTrue(genset.state == mods.eln.transparentnode.genset.GeneratorSetElement.State.RUNNING, "still ${genset.state}")
                helper.assertTrue(Math.abs(genset.outLoad.voltage - 800) < 20, "gives ${genset.outLoad.voltage} V")
                helper.assertTrue(genset.power < 1000, "gives ${genset.power} W into an 800 V source")
                helper.assertTrue(battery.cooling > 3.5, "the battery in ice cools ${battery.cooling} times faster")
            }
            // A little low: it gives its peak, then its rating, and keeps running.
            .thenExecute { load.voltageSource.setVoltage(780.0) }
            .thenIdle(200)
            .thenExecute {
                helper.assertTrue(genset.running, "tripped at 780 V: ${genset.fault}")
                helper.assertTrue(abs(genset.power - 10e3) < 1e3, "gives ${genset.power} W, not its 10 kW")
            }
            // Collapsed far below its voltage: it trips on overload, with an alarm.
            .thenExecute { load.voltageSource.setVoltage(600.0) }
            .thenWaitUntil {
                helper.assertTrue(genset.state == mods.eln.transparentnode.genset.GeneratorSetElement.State.FAULT, "not tripped: ${genset.state}, ${genset.power} W at ${genset.outLoad.voltage} V")
                helper.assertTrue("overload" in alarms, "no overload alarm: $alarms")
            }
            // Started again into a short circuit, it trips within a second.
            .thenExecute { load.voltageSource.setVoltage(0.0) }
            .thenExecute { helper.assertTrue(genset.start(), "it did not start again") }
            .thenWaitUntil { helper.assertTrue(genset.fault == mods.eln.i18n.I18N.tr("Short circuit"), "${genset.state}: '${genset.fault}'") }
            .thenExecute { mods.eln.node.ElnAlarms.listeners.remove(listener) }
            .thenSucceed()
    }

    /** A grid-tie inverter feeds a 200 V grid, and stops when the grid goes down (anti-islanding). */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    @JvmStatic
    fun gridTieInverterFeedsTheGridAndStopsWithoutIt(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val inverter = part<MpptControllerElement>(helper, player, "200V Grid-Tie Solar Inverter", pos, McDirection.EAST)
        source(helper, player, beside(pos, inverter.front), 100.0)
        val grid = source(helper, player, beside(pos, inverter.front.inverse()), 200.0)
        inverter.sixNode!!.reconnect()
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(inverter.outputPower > 200, "feeds ${inverter.outputPower} W at ${inverter.outLoad.voltage} V") }
            .thenExecute { grid.voltageSource.setVoltage(0.0) }
            .thenWaitUntil {
                helper.assertTrue(!inverter.gridPresent, "still sees a grid at ${inverter.outSource.restVoltage} V")
                helper.assertTrue(inverter.outputPower < 1, "still feeds ${inverter.outputPower} W into a dead line")
            }
            .thenSucceed()
    }

    /** A hybrid inverter with panels, a battery and a grid (all sources here) and a 2 kW load on its front. */
    private class Hybrid(val inverter: mods.eln.transparentnode.inverter.PowerInverterElement,
                         val grid: ElectricalSourceElement, val battery: ElectricalSourceElement)

    private fun hybrid(helper: GameTestHelper, batteryVoltage: Double): Hybrid {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val inverter = placeTransparent(helper, player, "200V Hybrid Inverter", pos).element
            as mods.eln.transparentnode.inverter.PowerInverterElement
        source(helper, player, pos.relative(inverter.front.left().toForge()), 100.0)
        val battery = source(helper, player, pos.relative(inverter.front.right().toForge()), batteryVoltage)
        val grid = source(helper, player, pos.relative(inverter.front.inverse.toForge()), 200.0)
        inverter.node!!.reconnect()
        Eln.simulator.addElectricalComponent(mods.eln.sim.mna.component.Resistor(inverter.loadLoad, null).setResistance(20.0))
        return Hybrid(inverter, grid, battery)
    }

    /** In an outage it opens from the grid and runs the loads on its own; it joins the grid again when it is back. */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    @JvmStatic
    fun hybridInverterRunsTheLoadsThroughAnOutage(helper: GameTestHelper) {
        val h = hybrid(helper, 200.0)
        val inverter = h.inverter
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(inverter.gridOk && !inverter.islanded, "no grid: ${inverter.state()}") }
            // In self-use, the sun runs the loads and little comes from the grid.
            .thenExecute { inverter.computerCall("setMode", listOf("self_use")) }
            .thenWaitUntil {
                helper.assertTrue(inverter.outputPower > 1500, "gives the loads ${inverter.outputPower} W")
                helper.assertTrue(inverter.importPower < 300, "buys ${inverter.importPower} W from the grid")
            }
            .thenExecute { h.grid.voltageSource.setVoltage(0.0) }
            .thenWaitUntil {
                helper.assertTrue(inverter.islanded, "not islanded: ${inverter.state()}")
                helper.assertTrue(inverter.loadLoad.voltage in 185.0..210.0, "the loads get ${inverter.loadLoad.voltage} V")
                helper.assertTrue(inverter.gridLoad.voltage < 20, "it powers the dead line: ${inverter.gridLoad.voltage} V")
            }
            .thenExecute { h.grid.voltageSource.setVoltage(200.0) }
            .thenWaitUntil { helper.assertTrue(!inverter.islanded && inverter.gridOk, "not back on the grid: ${inverter.state()}") }
            .thenSucceed()
    }

    /**
     * An 800 V hybrid inverter (40 kW) with a small diesel set (10 kW) on its grid side and a half charged battery,
     * keeping it full: it charges the battery with what the set can give, without taking the set's voltage down, so
     * the set does not trip on overload and the inverter does not lose its grid, for half a minute.
     */
    @GameTest(template = EMPTY, timeoutTicks = 1600)
    @JvmStatic
    fun hybridInverterChargesFromASmallerGenerator(helper: GameTestHelper) =
        inverterOnGenerator(helper, "Small Diesel Generator", 10e3, "800V Supply Cable")

    /** The same with the medium set (25 kW): it used to climb past the set's limit and drop it after ten seconds. */
    @GameTest(template = EMPTY, timeoutTicks = 1600)
    @JvmStatic
    fun hybridInverterChargesFromAMediumGenerator(helper: GameTestHelper) =
        inverterOnGenerator(helper, "Medium Diesel Generator", 25e3, "800V Heavy Supply Cable")

    /** [cable] joins them: one that carries the set's peak (a supply cable burns at the medium set's). */
    private fun inverterOnGenerator(helper: GameTestHelper, set: String, rating: Double, cable: String) {
        val player = player(helper)
        floor(helper)
        player.yRot = 0f
        val g = BlockPos(5, 1, 8)
        val genset = placeTransparent(helper, player, set, g).element
            as mods.eln.transparentnode.genset.GeneratorSetElement
        val f = genset.front.toForge()
        val p = g.relative(f, 3)
        placeSix(helper, player, cable, g.relative(f))
        placeSix(helper, player, cable, g.relative(f, 2))
        val inverter = placeTransparent(helper, player, "800V Hybrid Inverter", p).element
            as mods.eln.transparentnode.inverter.PowerInverterElement
        helper.assertTrue(inverter.front == genset.front, "the inverter faces ${inverter.front}, the set ${genset.front}")
        source(helper, player, p.relative(inverter.front.right().toForge()), 760.0)
        genset.node!!.reconnect()
        inverter.node!!.reconnect()
        val coal = net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 64)
        repeat(64) { genset.feed(coal) }
        var least = Double.MAX_VALUE
        helper.startSequence()
            .thenExecute { helper.assertTrue(genset.start(), "it did not start") }
            .thenWaitUntil { helper.assertTrue(genset.running, "the set is ${genset.state}") }
            // Past the set's peak of a few seconds, and the inverter's ramp up to it.
            .thenIdle(400)
            .thenExecute { least = Double.MAX_VALUE }
            .thenExecuteFor(600) {
                helper.assertTrue(genset.running, "the set ${genset.state}: ${genset.fault}")
                helper.assertTrue(inverter.gridOk && !inverter.islanded,
                    "the inverter lost the set: ${inverter.state()} at ${inverter.gridLoad.voltage} V, drawing ${inverter.gridDrawPower} W")
                least = min(least, inverter.chargePower)
            }
            .thenExecute {
                helper.assertTrue(least > rating * 0.5, "charges with only ${least} W")
                // Within the set's short-term peak (130 %), which it gives now and then as it recovers.
                helper.assertTrue(genset.power < rating * 1.3 * 1.02, "the set gives ${genset.power} W, past its peak")
            }
            .thenSucceed()
    }

    /**
     * An 800 V hybrid inverter (40 kW) on the grid charging a battery container (LiFePO4, 18 kW) on its battery side: it
     * keeps to what the container is rated for, which its BMS tells it, as past it the cells wear with the square of
     * the current.
     */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    @JvmStatic
    fun hybridInverterChargesAContainerAtItsRating(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        // Facing south: its battery side is to the east, the container beyond, running north from there.
        player.yRot = 180f
        val p = BlockPos(2, 1, 3)
        val inverter = placeTransparent(helper, player, "800V Hybrid Inverter", p).element
            as mods.eln.transparentnode.inverter.PowerInverterElement
        val end = p.relative(inverter.front.right().toForge())
        placeSix(helper, player, "800V Supply Cable", end)
        val c = end.relative(inverter.front.right().toForge())
        val container = placeTransparent(helper, player, "Battery Container", c).element as BatteryElement
        helper.assertTrue(c.relative(container.front.left().toForge()) == end, "the + of the container is not on the cable")
        container.batteryProcess.charge = 0.5
        placeSix(helper, player, "Ground Cable", c.relative(container.front.right().toForge()))
        source(helper, player, p.relative(inverter.front.inverse.toForge()), 800.0)
        inverter.node!!.reconnect()
        container.node!!.reconnect()
        val rated = container.descriptor.electricalStdP
        var most = 0.0
        helper.startSequence()
            // Its grid charging ramps up over ten seconds.
            .thenIdle(300)
            .thenExecuteFor(100) { most = max(most, inverter.chargePower) }
            .thenExecute {
                helper.assertTrue(abs(inverter.batteryChargeLimit - rated) < rated * 0.02,
                    "its charge limit is ${inverter.batteryChargeLimit} W, the container's rating $rated W")
                helper.assertTrue(most < rated * 1.05, "it charges the container with $most W, past its $rated W")
                helper.assertTrue(most > rated * 0.5, "it charges the container with only $most W")
            }
            .thenSucceed()
    }

    /**
     * An energy exporter placed by a player looking south faces north: it takes the mod's power on its front (north)
     * alone, and gives FE out of its back (south) alone, its capability too.
     */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    @JvmStatic
    fun energyExporterRunsFrontToBack(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        player.yRot = 0f
        val pos = BlockPos(5, 1, 5)
        val block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("eln", "energy_converter"))
        helper.setBlock(pos, block)
        val p = helper.absolutePos(pos)
        block.setPlacedBy(helper.level, p, helper.level.getBlockState(p), player, net.minecraft.world.item.ItemStack(block))
        val entity = helper.level.getBlockEntity(p)
            as mods.eln.simplenode.energyconverter.EnergyConverterElnToOtherEntity
        val node = NodeManager.instance!!.getNodeFromCoordonate(Coordinate(p.x, p.y, p.z, helper.level))
            as mods.eln.simplenode.energyconverter.EnergyConverterElnToOtherNode
        helper.assertTrue(node.front == Direction.ZN, "it faces ${node.front}")
        for (side in Direction.entries) {
            val takes = node.getSideConnectionMask(side, LRDU.Up) != 0
            helper.assertTrue(takes == (side == Direction.ZN), "power on $side: $takes")
        }
        for (side in McDirection.entries) {
            val gives = entity.energyStorageFor(side) != null
            helper.assertTrue(gives == (side == McDirection.SOUTH), "FE on $side: $gives")
        }
        helper.succeed()
    }

    /**
     * Every board's incoming (or main) breaker goes up to what its ways can take together and no further, and a unit
     * substation's high voltage breaker up to its rated power at its high voltage: a setting past that protects nothing.
     */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun boardRatingsAddUp(helper: GameTestHelper) {
        val problems = ArrayList<String>()
        fun check(name: String, spec: mods.eln.sixnode.breakerbox.SubMainBoardSpec) {
            val ways = spec.ratings.last() * spec.ways
            if (abs(spec.incomerRatings.last() - ways) > 1e-6) problems.add("$name: incomer up to ${spec.incomerRatings.last()} A, ways $ways A")
        }
        for (v in listOf("50V", "200V", "800V")) {
            check("$v sub-main board", mods.eln.sixnode.breakerbox.SubMainBoards.spec(v))
            check("$v main board", mods.eln.sixnode.breakerbox.MainBoards.spec(v))
            val u = mods.eln.sixnode.breakerbox.UnitSubstations.spec(v)
            check("$v unit substation", u.board)
            if (abs(u.hvRatings.last() - u.highCurrent) > 1e-6) problems.add("$v unit substation: HV up to ${u.hvRatings.last()} A, rated ${u.highCurrent} A")
            if (abs(u.board.incomerRatings.last() - u.lowCurrent) > 1e-6) problems.add("$v unit substation: LV main up to ${u.board.incomerRatings.last()} A, rated ${u.lowCurrent} A")
        }
        helper.assertTrue(problems.isEmpty(), problems.joinToString("; "))
        helper.succeed()
    }

    /** With no grid and a low battery, it asks for a generator on its wireless channel, until the battery is full. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    @JvmStatic
    fun hybridInverterAsksForAGenerator(helper: GameTestHelper) {
        val h = hybrid(helper, 170.0)
        val inverter = h.inverter
        h.grid.voltageSource.setVoltage(0.0)
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(inverter.generatorWanted, "no generator wanted at ${inverter.batteryVoltage} V")
                val txs = mods.eln.sixnode.wirelesssignal.tx.WirelessSignalTxElement.channelMap[inverter.generatorChannel]
                helper.assertTrue(txs?.any { it === inverter && it.value == 1.0 } == true, "no signal on ${inverter.generatorChannel}")
            }
            .thenExecute {
                h.battery.voltageSource.setVoltage(220.0)
                h.grid.voltageSource.setVoltage(200.0)
            }
            .thenWaitUntil { helper.assertTrue(!inverter.generatorWanted, "still wants a generator at ${inverter.batteryVoltage} V") }
            .thenSucceed()
    }

    /**
     * A wall hybrid inverter: the battery at the front of its bottom block, the grid on top, the panels and the loads
     * at the left and right of its top block (its ghost), on cables along the wall. A cable on the floor beside its
     * bottom block joins nothing.
     */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    @JvmStatic
    fun wallHybridInverterTakesCablesOnItsTopBlock(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val inverter = placeTransparent(helper, player, "200V Wall Hybrid Inverter", pos).element
            as mods.eln.transparentnode.inverter.PowerInverterElement
        val back = inverter.front.inverse.toForge()
        val up = pos.above()
        val upLeft = up.relative(inverter.front.left().toForge())
        val upRight = up.relative(inverter.front.right().toForge())
        val above = up.above()
        // The wall behind it and around it.
        for (p in listOf(pos, up, upLeft, upRight, above, pos.relative(inverter.front.left().toForge())))
            helper.setBlock(p.relative(back), Blocks.STONE)
        fun onWall(at: BlockPos, voltage: Double): ElectricalSourceElement {
            val a = helper.absolutePos(at)
            helper.assertTrue(Eln.sixNodeItem.placeBlockAt(Eln.findItemStack("Electrical Source", 1), player, helper.level, a.x, a.y, a.z,
                back.opposite.get3DDataValue()), "no source on the wall at $at")
            val node = NodeManager.instance!!.getNodeFromCoordonate(Coordinate(a.x, a.y, a.z, helper.level)) as SixNode
            return (node.getElement(Direction.from(back)) as ElectricalSourceElement).also { it.voltageSource.setVoltage(voltage) }
        }
        source(helper, player, pos.relative(inverter.front.toForge()), 200.0)
        // On the floor beside the bottom block: it must not join the panel input.
        source(helper, player, pos.relative(inverter.front.left().toForge()), 290.0)
        onWall(upLeft, 100.0)
        onWall(upRight, 190.0)
        val grid = onWall(above, 200.0)
        inverter.node!!.reconnect()
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(inverter.gridOk, "no grid on top: ${inverter.state()}")
                helper.assertTrue(inverter.pvLoads[0].voltage in 50.0..110.0, "panels at ${inverter.pvLoads[0].voltage} V")
                helper.assertTrue(inverter.batteryVoltage > 150, "no battery at the front: ${inverter.batteryVoltage} V")
            }
            .thenExecute { grid.voltageSource.setVoltage(0.0) }
            .thenWaitUntil {
                helper.assertTrue(inverter.islanded, "not islanded: ${inverter.state()}")
                helper.assertTrue(inverter.outputPower > 500, "gives the loads at the upper right ${inverter.outputPower} W")
            }
            .thenSucceed()
    }

    /** A source on the red line of a conduit reaches the next conduit on red; moved to orange, on orange; off, not at all. */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    @JvmStatic
    fun conduitLinesArePickedPerSide(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val a = placeSix(helper, player, "200V Power Conduit", BlockPos(5, 1, 5)).getElement(Direction.YN)
            as mods.eln.sixnode.electricalcable.PowerConduitElement
        val b = placeSix(helper, player, "200V Power Conduit", BlockPos(4, 1, 5)).getElement(Direction.YN)
            as mods.eln.sixnode.electricalcable.PowerConduitElement
        source(helper, player, BlockPos(6, 1, 5), 200.0)
        val east = Direction.YN.getLRDUGoingTo(Direction.from(McDirection.EAST))!!.toInt()
        val west = Direction.YN.getLRDUGoingTo(Direction.from(McDirection.WEST))!!.toInt()
        fun pick(line: Int) {
            a.sideLine[east] = line
            a.sixNode!!.reconnect()
        }
        pick(1)
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(a.sideKind[east] == mods.eln.sixnode.electricalcable.PowerConduitElement.SINGLE, "the source is not on a side")
                helper.assertTrue(a.sideKind[west] == mods.eln.sixnode.electricalcable.PowerConduitElement.ALL, "the conduits do not join all lines")
                helper.assertTrue(abs(b.bundleLoads[1].voltage - 200) < 2, "red line at ${b.bundleLoads[1].voltage} V")
            }
            .thenExecute { pick(2) }
            .thenWaitUntil { helper.assertTrue(abs(b.bundleLoads[2].voltage - 200) < 2, "orange line at ${b.bundleLoads[2].voltage} V") }
            .thenExecute { pick(-1) }
            .thenWaitUntil { helper.assertTrue(a.sideKind[east] == mods.eln.sixnode.electricalcable.PowerConduitElement.NOTHING, "an off side still joins") }
            .thenSucceed()
    }

    /** A wind turbine downwind of another gets less wind in its wake; the one upwind gets all of it. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    @JvmStatic
    fun windTurbinesShadeEachOtherDownwind(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val wind = Eln.wind
        val before = wind.heading
        // The wind blows towards +x.
        wind.heading = 0.0
        val up = placeTransparent(helper, player, "Wind Turbine", BlockPos(2, 1, 5)).element
            as mods.eln.transparentnode.windturbine.WindTurbineElement
        val down = placeTransparent(helper, player, "Wind Turbine", BlockPos(8, 1, 5)).element
            as mods.eln.transparentnode.windturbine.WindTurbineElement
        val (upWake, upCount) = mods.eln.transparentnode.windturbine.WindFarm.wake(up)
        val (downWake, downCount) = mods.eln.transparentnode.windturbine.WindFarm.wake(down)
        wind.heading = before
        helper.assertTrue(upWake == 1.0 && upCount == 0, "the upwind one is shaded: $upWake, $upCount")
        helper.assertTrue(downWake < 0.95 && downCount == 1, "the downwind one is not: $downWake, $downCount")
        helper.succeed()
    }

    /** A string fed from a higher one has current flowing back into it: its breaker trips, the others stay on. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun combinerBoxTripsAStringOnReverseCurrent(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val box = placeTransparent(helper, player, "String Combiner Box", pos).element
            as mods.eln.transparentnode.combiner.StringCombinerElement
        // String 1 a little above the output, a few amps forward, within its 8 A; string 2 has nothing on it.
        source(helper, player, pos.relative(box.front.left().toForge()), 98.4)
        source(helper, player, pos.relative(box.front.inverse.toForge()), 98.0)
        box.node!!.reconnect()
        helper.succeedWhen {
            helper.assertTrue(box.tripped[1], "string 2 not tripped: ${box.current(1)} A")
            helper.assertTrue(!box.tripped[0], "string 1 tripped too")
        }
    }

    /** The label gun prints its label on a part, for a sheet of paper; with no label it takes one off. */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    @JvmStatic
    fun labelGunLabelsParts(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        player.abilities.instabuild = false
        val relay = part<OvercurrentRelayElement>(helper, player, "Overcurrent Protection Relay", BlockPos(5, 1, 5), McDirection.EAST)
        val gun = Eln.findItemStack("Label Gun", 1)
        val tool = mods.eln.generic.GenericItemUsingDamageDescriptor.getDescriptor(gun) as mods.eln.item.LabelGunDescriptor
        gun.tagCompound = net.minecraft.nbt.CompoundTag().apply { putString("label", "Kitchen") }
        // No paper: nothing printed.
        tool.apply(relay, player, gun)
        helper.assertTrue(relay.label.isEmpty(), "printed without paper")
        player.inventory.add(net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER, 2))
        tool.apply(relay, player, gun)
        helper.assertTrue(relay.label == "Kitchen", "labelled \"${relay.label}\"")
        helper.assertTrue(player.inventory.countItem(net.minecraft.world.item.Items.PAPER) == 1, "paper left: ${player.inventory.countItem(net.minecraft.world.item.Items.PAPER)}")
        helper.assertTrue(mods.eln.sixnode.scada.ScadaDevices.name(relay).startsWith("Kitchen"), "SCADA calls it ${mods.eln.sixnode.scada.ScadaDevices.name(relay)}")
        gun.tagCompound = net.minecraft.nbt.CompoundTag()
        tool.apply(relay, player, gun)
        helper.assertTrue(relay.label.isEmpty(), "still labelled \"${relay.label}\"")
        helper.assertTrue(player.inventory.countItem(net.minecraft.world.item.Items.PAPER) == 1, "taking a label off cost paper")
        helper.succeed()
    }

    /** The wire cutter cuts the line between two poles and gives the cable back, the poles stay. */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    @JvmStatic
    fun wireCutterCutsALine(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val a = placeTransparent(helper, player, "Direct Utility Pole", BlockPos(2, 1, 2)).element as mods.eln.gridnode.GridElement
        val b = placeTransparent(helper, player, "Direct Utility Pole", BlockPos(8, 1, 2)).element as mods.eln.gridnode.GridElement
        val sides = mods.eln.gridnode.GridElement.chooseSides(a, Direction.YP, b, Direction.YP)!!
        mods.eln.gridnode.GridLink.addLink(a, b, sides.first, sides.second, Eln.instance.highVoltageCableDescriptor, 6)
        helper.assertTrue(a.gridLinkList.size == 1, "not linked")
        val cutter = Eln.findItemStack("Wire Cutter", 1)
        val tool = mods.eln.generic.GenericItemUsingDamageDescriptor.getDescriptor(cutter) as mods.eln.item.WireCutterDescriptor
        val before = player.inventory.countItem(Eln.instance.highVoltageCableDescriptor.newItemStack(1).item)
        tool.cut(a, player, cutter)
        tool.cut(b, player, cutter)
        helper.assertTrue(a.gridLinkList.isEmpty() && b.gridLinkList.isEmpty(), "still linked")
        helper.assertTrue(player.isCreative || player.inventory.countItem(Eln.instance.highVoltageCableDescriptor.newItemStack(1).item) > before,
            "no cable back (creative ${player.isCreative}, ${player.inventory.countItem(Eln.instance.highVoltageCableDescriptor.newItemStack(1).item)} of $before)")
        helper.succeed()
    }

    /** The circuit of a cable takes in what it is joined to, and nothing it is not. */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    @JvmStatic
    fun circuitHighlightFollowsTheCables(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val first = placeSix(helper, player, "Low Voltage Cable", BlockPos(2, 1, 5))
        placeSix(helper, player, "Low Voltage Cable", BlockPos(3, 1, 5))
        placeSix(helper, player, "Low Voltage Cable", BlockPos(4, 1, 5))
        placeSix(helper, player, "Low Voltage Cable", BlockPos(8, 1, 5))
        val circuit = mods.eln.item.CircuitHighlight.circuit(first)
        helper.assertTrue(circuit.size == 3, "a circuit of ${circuit.size} blocks")
        helper.succeed()
    }

    /** A machine that lost a ghost block gets it back from the self-check. */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    @JvmStatic
    fun selfCheckPutsBackAGhostBlock(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val inverter = placeTransparent(helper, player, "200V Hybrid Inverter", BlockPos(5, 1, 5)).element!!
        val top = inverter.node!!.coordinate.newWithOffset(0, 1, 0)
        Eln.ghostManager.removeGhost(top)
        helper.level.setBlockAndUpdate(BlockPos(top.x, top.y, top.z), Blocks.AIR.defaultBlockState())
        val report = mods.eln.server.SelfCheck.run(true)
        helper.assertTrue(report.fixed >= 1, "fixed ${report.fixed}: ${report.lines}")
        helper.assertTrue(Eln.ghostManager.getGhost(top)?.observatorCoordonate == inverter.node!!.coordinate, "no ghost block back")
        helper.succeed()
    }

    /** The cable router takes back its last run. */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    @JvmStatic
    fun cableRouterTakesBackItsLastRun(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        player.inventory.add(Eln.findItemStack("Low Voltage Cable", 64))
        val router = Eln.findItemStack("Cable Router", 1)
        val tool = mods.eln.generic.GenericItemUsingDamageDescriptor.getDescriptor(router) as mods.eln.item.CableRouterDescriptor
        val a = helper.absolutePos(BlockPos(2, 0, 3))
        val b = helper.absolutePos(BlockPos(7, 0, 3))
        tool.onItemUse(router, player, helper.level, a.x, a.y, a.z, 1, 0f, 0f, 0f)
        tool.onItemUse(router, player, helper.level, b.x, b.y, b.z, 1, 0f, 0f, 0f)
        val mid = helper.absolutePos(BlockPos(4, 1, 3))
        helper.assertTrue(NodeManager.instance!!.getNodeFromCoordonate(Coordinate(mid.x, mid.y, mid.z, helper.level)) is SixNode, "no run laid")
        player.isShiftKeyDown = true
        tool.onItemRightClick(router, helper.level, player)
        player.isShiftKeyDown = false
        helper.assertTrue(NodeManager.instance!!.getNodeFromCoordonate(Coordinate(mid.x, mid.y, mid.z, helper.level)) == null, "the run is still there")
        helper.succeed()
    }

    /** A cable with a colour picked comes out painted; a bundle does not take it. */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    @JvmStatic
    fun cablesArePlacedInTheirPickedColour(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val stack = Eln.findItemStack("Low Voltage Cable", 1)
        mods.eln.item.CableColour.set(stack, 1)
        val at = helper.absolutePos(BlockPos(5, 1, 5))
        helper.assertTrue(Eln.sixNodeItem.placeBlockAt(stack.copy(), player, helper.level, at.x, at.y, at.z, 1), "not placed")
        val cable = (NodeManager.instance!!.getNodeFromCoordonate(Coordinate(at.x, at.y, at.z, helper.level)) as SixNode)
            .getElement(Direction.YN) as ElectricalCableElement
        val colour = ElectricalCableElement::class.java.getDeclaredField("color").apply { isAccessible = true }.getInt(cable)
        helper.assertTrue(colour == 1, "placed in colour $colour")
        helper.assertTrue(!mods.eln.item.CableColour.paintable(Eln.findItemStack("200V Power Conduit", 1)), "a conduit takes paint")
        helper.succeed()
    }

    /** A SCADA monitor keeps a linked device whose chunk is not loaded, shown offline. */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    @JvmStatic
    fun scadaShowsUnloadedDevicesOffline(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val monitor = placeSix(helper, player, "SCADA Monitor", BlockPos(5, 1, 5)).getElement(Direction.YN)
            as mods.eln.sixnode.scada.ScadaMonitorElement
        val far = helper.absolutePos(BlockPos(5, 1, 5))
        monitor.addDevices(listOf(mods.eln.sixnode.scada.DeviceRef(far.x + 200_000, far.y, far.z, mods.eln.compat.dimensionId(helper.level.dimension()), 0)))
        helper.assertTrue(monitor.getWaila()[mods.eln.i18n.I18N.tr("Offline")] == "1", "${monitor.getWaila()}")
        helper.succeed()
    }

    /** /eln perf has something to say, and placing a SCADA monitor earns its achievement. */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    @JvmStatic
    fun perfReportAndAchievements(helper: GameTestHelper) {
        val player = player(helper)
        val lines = mods.eln.server.PerfReport.lines()
        helper.assertTrue(lines.any { it.startsWith("Tick:") } && lines.any { it.startsWith("Circuits:") }, "$lines")
        mods.eln.misc.Achievements.placed(player, "SCADA Monitor")
        val holder = helper.level.server.advancements.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Eln.MODID, "control_room"))
        helper.assertTrue(holder != null, "no control_room advancement")
        helper.assertTrue(player.advancements.getOrStartProgress(holder!!).isDone, "not given")
        helper.succeed()
    }

    /** A step-up substation takes a supply cable in each of its nine feeder bays. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    @JvmStatic
    fun stepUpSubstationHasNineFeederBays(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val sub = placeTransparent(helper, player, "Step-Up Substation", pos).element
            as mods.eln.gridnode.substation.SubstationElement
        val f = sub.front
        source(helper, player, pos.relative(f.toForge()), 3200.0)
        for (bay in mods.eln.gridnode.substation.FeederBays.bays) {
            val o = mods.eln.gridnode.substation.FeederBays.world(f, intArrayOf(bay.x, 0, bay.z))
            val at = pos.offset(o[0], o[1], o[2]).relative(mods.eln.gridnode.substation.FeederBays.side(f, bay.side).toForge())
            source(helper, player, at, 3200.0)
        }
        sub.node!!.reconnect()
        helper.succeedWhen {
            helper.assertTrue(sub.feedersConnected() == 9, "${sub.feedersConnected()} bays connected")
            helper.assertTrue(abs(sub.lowLoad.voltage - 3200) < 50, "the 3.2 kV side at ${sub.lowLoad.voltage} V")
        }
    }

    /**
     * Every battery, generator and inverter has a cable that can carry its rated current at its voltage: nothing makes
     * more than the player can take out of it.
     */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun everyMachineHasACableForItsCurrent(helper: GameTestHelper) {
        val cables = Eln.sixNodeItem.descriptors.filterIsInstance<mods.eln.sixnode.electricalcable.ElectricalCableDescriptor>()
            .filter { !it.signalWire }
        /** The most current any cable rated for at least [volts] carries. */
        fun best(volts: Double) = cables.filter { it.electricalNominalVoltage >= volts * 0.99 }.maxOfOrNull { it.electricalMaximalCurrent } ?: 0.0
        val gaps = ArrayList<String>()
        fun check(what: String, volts: Double, amps: Double) {
            if (best(volts) < amps) gaps.add("$what: ${amps} A at ${volts} V, best cable ${best(volts)} A")
        }
        for (d in Eln.transparentNodeItem.descriptors) when (d) {
            is BatteryDescriptor -> check(d.name, d.electricalU, d.electricalStdP / d.electricalU)
            is mods.eln.transparentnode.genset.GeneratorSetDescriptor -> check(d.name, d.nominalVoltage, d.ratedPower / d.nominalVoltage)
            is mods.eln.transparentnode.inverter.PowerInverterDescriptor -> {
                check(d.name, d.nominalVoltage, d.ratedPower / d.nominalVoltage)
                // Panels go in series, in strings up to the inverter's panel voltage.
                check(d.name + " panels", d.pvMaxVoltage, d.pvMaxCurrent)
            }
            is mods.eln.transparentnode.combiner.StringCombinerDescriptor -> {
                // Strings of panels in series, up to 600 V, each on its own cable; all three out on one.
                check(d.name + " string", 600.0, d.stringRating)
                check(d.name, 600.0, d.stringRating * d.inputs)
            }
        }
        // The charge controller and the solar inverters: their panels, and what they give.
        for (d in Eln.sixNodeItem.descriptors) if (d is mods.eln.sixnode.mppt.MpptControllerDescriptor) {
            check(d.name + " panels", d.maxInputVoltage, d.maxInputCurrent)
        }
        helper.assertTrue(gaps.isEmpty(), gaps.joinToString("; "))
        helper.succeed()
    }

    /**
     * The cable sizes: light, heavy, supply cable and busway carry 1/2, 2, 4 and 32 times the cable of their voltage, and
     * lose the same share of their voltage at their rating, so their resistance goes down as their copper goes up.
     */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun cableSizesScaleWithTheirCopper(helper: GameTestHelper) {
        fun cable(name: String) = Eln.sixNodeItem.getDescriptor(Eln.findItemStack(name, 1)) as mods.eln.sixnode.electricalcable.ElectricalCableDescriptor
        for ((voltage, name) in listOf("50V" to "Low Voltage Cable", "200V" to "Medium Voltage Cable",
            "800V" to "High Voltage Cable", "3200V" to "Very High Voltage Cable")) {
            val standard = cable(name)
            val sizes = mutableListOf("Light $name" to 0.5, "Heavy $name" to 2.0, "$voltage Supply Cable" to 4.0)
            sizes.add("$voltage Busway" to 32.0)
            if (voltage != "3200V") sizes.add("$voltage Heavy Supply Cable" to 8.0)
            // Each of a feeder conduit's four lines.
            if (voltage != "3200V") sizes.add("$voltage Feeder Conduit" to 8.0)
            for ((other, factor) in sizes) {
                val d = cable(other)
                val power = d.electricalNominalPower / standard.electricalNominalPower
                val resistance = d.electricalRs / standard.electricalRs
                helper.assertTrue(abs(power - factor) < 1e-6, "$other carries $power times $name, not $factor")
                helper.assertTrue(abs(resistance * factor - 1) < 1e-6, "$other has $resistance times the resistance of $name")
            }
        }
        helper.succeed()
    }

    /** A supply cable or busway costs as many cables of its voltage as it carries; a heavy cable two, a light one half. */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun feedersCostTheirCopper(helper: GameTestHelper) {
        val access = helper.level.registryAccess()
        val recipes = helper.level.recipeManager.recipes.map { it.value() }
        /** How many [ingredient] the recipe for [result] takes, and how many it makes. */
        fun cost(result: String, ingredient: String): Pair<Int, Int> {
            val out = Eln.findItemStack(result, 1)
            val probe = Eln.findItemStack(ingredient, 1)
            val recipe = recipes.firstOrNull { r ->
                net.minecraft.world.item.ItemStack.isSameItem(r.getResultItem(access), out) && r.ingredients.any { it.test(probe) }
            } ?: throw net.minecraft.gametest.framework.GameTestAssertException("no recipe for $result from $ingredient")
            return recipe.ingredients.count { it.test(probe) } to recipe.getResultItem(access).count
        }
        for ((voltage, name) in listOf("50V" to "Low Voltage Cable", "200V" to "Medium Voltage Cable",
            "800V" to "High Voltage Cable", "3200V" to "Very High Voltage Cable")) {
            helper.assertTrue(cost("$voltage Supply Cable", name) == (4 to 1), "$voltage supply cable: ${cost("$voltage Supply Cable", name)}")
            helper.assertTrue(cost("Heavy $name", name) == (2 to 1), "heavy $name: ${cost("Heavy $name", name)}")
            helper.assertTrue(cost("Light $name", name) == (1 to 2), "light $name: ${cost("Light $name", name)}")
            helper.assertTrue(cost("$voltage Busway", "$voltage Supply Cable") == (8 to 1),
                "$voltage busway: ${cost("$voltage Busway", "$voltage Supply Cable")}")
            if (voltage != "3200V") helper.assertTrue(cost("$voltage Feeder Conduit", "$voltage Supply Cable") == (8 to 1),
                "$voltage feeder conduit: ${cost("$voltage Feeder Conduit", "$voltage Supply Cable")}")
            if (voltage != "3200V") helper.assertTrue(cost("$voltage Heavy Supply Cable", "$voltage Supply Cable") == (2 to 1),
                "$voltage heavy supply cable: ${cost("$voltage Heavy Supply Cable", "$voltage Supply Cable")}")
        }
        helper.succeed()
    }

    /** Feeders join each other, but not plain cables of any size; plain cables of any size join each other. */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    @JvmStatic
    fun feedersDoNotJoinPlainCables(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        fun pair(a: String, b: String, z: Int): Boolean {
            val first = placeSix(helper, player, a, BlockPos(2, 1, z))
            placeSix(helper, player, b, BlockPos(3, 1, z))
            first.reconnect()
            return first.nodeConnectionList.isNotEmpty()
        }
        helper.assertTrue(!pair("800V Supply Cable", "High Voltage Cable", 1), "a supply cable joins a plain cable")
        helper.assertTrue(!pair("800V Supply Cable", "Heavy High Voltage Cable", 3), "a supply cable joins a heavy cable")
        helper.assertTrue(!pair("800V Busway", "Light High Voltage Cable", 5), "a busway joins a light cable")
        helper.assertTrue(pair("800V Supply Cable", "800V Busway", 7), "a supply cable does not join a busway")
        helper.assertTrue(pair("Heavy High Voltage Cable", "High Voltage Cable", 9), "a heavy cable does not join a cable")
        helper.succeed()
    }

    /**
     * Every inverter can reach its output from its panels alone: strings of monocrystalline panels in series, as many as
     * its input voltage allows, at their maximum power point in full sun, as many strings as its input current allows.
     */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun panelInputsReachTheirOutput(helper: GameTestHelper) {
        val panel = Eln.transparentNodeItem.getDescriptor(Eln.findItemStack("Monocrystalline Solar Panel", 1))
            as mods.eln.transparentnode.solarpanel.SolarPanelDescriptor
        val curve = mods.eln.sim.renewable.PvCurve(panel.electricalUmax, panel.electricalPmax)
        val (panelVmp, _) = curve.maximumPowerPoint(1.0)
        /** The most the panels give through an input of [maxVoltage] and [maxCurrent]. */
        fun reach(maxVoltage: Double, maxCurrent: Double): Double {
            val inSeries = kotlin.math.floor(maxVoltage / panel.electricalUmax)
            return inSeries * panelVmp * maxCurrent
        }
        val short = ArrayList<String>()
        for (d in Eln.transparentNodeItem.descriptors) if (d is mods.eln.transparentnode.inverter.PowerInverterDescriptor) {
            val r = reach(d.pvMaxVoltage, d.pvMaxCurrent) * d.pvInputs
            if (r < d.ratedPower) short.add("${d.name}: ${r.toInt()} W of panels for ${d.ratedPower.toInt()} W")
        }
        for (d in Eln.sixNodeItem.descriptors) if (d is mods.eln.sixnode.mppt.MpptControllerDescriptor) {
            val r = reach(d.maxInputVoltage, d.maxInputCurrent)
            val out = d.maxOutputCurrent * d.defaultChargeVoltage
            if (r < out) short.add("${d.name}: ${r.toInt()} W of panels for ${out.toInt()} W")
        }
        helper.assertTrue(short.isEmpty(), short.joinToString("; "))
        helper.succeed()
    }

    /** The recombiner box takes a combiner on each of its four inputs, two of them on its ghost block. */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    @JvmStatic
    fun recombinerBoxTakesFourInputs(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(4, 1, 4)
        val box = placeTransparent(helper, player, "Recombiner Box", pos).element
            as mods.eln.transparentnode.combiner.StringCombinerElement
        val f = box.front
        val ghost = pos.relative(f.right().toForge())
        for (at in listOf(pos.relative(f.left().toForge()), pos.relative(f.inverse.toForge()),
            ghost.relative(f.inverse.toForge()), ghost.relative(f.right().toForge()))) {
            source(helper, player, at, 98.4)
        }
        source(helper, player, pos.relative(f.toForge()), 98.0)
        box.node!!.reconnect()
        helper.succeedWhen {
            for (i in 0 until 4) {
                helper.assertTrue(!box.tripped[i], "input ${i + 1} tripped")
                helper.assertTrue(box.current(i) > 0.5, "input ${i + 1} carries ${box.current(i)} A")
            }
        }
    }

    /** Parts and machines go on any full face: a top slab or glass, but not a bottom slab, which they would float over. */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun partsGoOnTopSlabsAndGlass(helper: GameTestHelper) {
        val player = player(helper)
        val slab = Blocks.STONE_SLAB.defaultBlockState()
        val half = net.minecraft.world.level.block.SlabBlock.TYPE
        val top = net.minecraft.world.level.block.state.properties.SlabType.TOP
        val bottom = net.minecraft.world.level.block.state.properties.SlabType.BOTTOM
        for (x in 0..10) for (z in 0..10) helper.setBlock(BlockPos(x, 0, z), slab.setValue(half, top))
        helper.setBlock(BlockPos(2, 0, 8), Blocks.GLASS)
        helper.setBlock(BlockPos(6, 0, 8), slab.setValue(half, bottom))
        helper.setBlock(BlockPos(8, 0, 8), slab.setValue(half, bottom))
        placeSix(helper, player, "Low Voltage Cable", BlockPos(2, 1, 2))
        placeTransparent(helper, player, "50V Macerator", BlockPos(5, 1, 2))
        placeSix(helper, player, "Low Voltage Cable", BlockPos(2, 1, 8))
        fun at(p: BlockPos) = helper.absolutePos(p)
        val c = at(BlockPos(6, 1, 8))
        helper.assertTrue(!Eln.sixNodeItem.placeBlockAt(Eln.findItemStack("Low Voltage Cable", 1), player, helper.level, c.x, c.y, c.z, 1),
            "a cable went on a bottom slab")
        val m = at(BlockPos(8, 1, 8))
        helper.assertTrue(!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack("50V Macerator", 1), player, helper.level, m.x, m.y, m.z, 1),
            "a machine went on a bottom slab")
        helper.succeed()
    }

    /** Battery containers empty at full power in a time set by their chemistry, and keep the energy of their cells. */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun containersDischargeByChemistry(helper: GameTestHelper) {
        fun battery(name: String) = (Eln.transparentNodeItem.getDescriptor(Eln.findItemStack(name, 1)) as BatteryDescriptor)
        val factor = Eln.instance.batteryCapacityFactor
        for ((name, cell, minutes) in listOf(
            Triple("Battery Container", "LiFePO4 Battery", 10.0),
            Triple("Lead-Acid Battery Container", "Lead-Acid Battery", 20.0),
            Triple("Nickel-Cadmium Battery Container", "Nickel-Cadmium Battery", 6.0),
            Triple("Lithium-Ion Battery Container", "Lithium-Ion Battery", 16.0),
        )) {
            val c = battery(name)
            val time = c.electricalStdDischargeTime / factor / 60
            helper.assertTrue(abs(time - minutes) < 1e-6, "$name empties in $time minutes, not $minutes")
            val cells = c.electricalStdP * c.electricalStdDischargeTime /
                (battery(cell).electricalStdP * battery(cell).electricalStdDischargeTime)
            helper.assertTrue(abs(cells - 27 * 1.1) < 1e-6, "$name holds $cells cells' energy")
        }
        helper.succeed()
    }

    /** Bigger diesel sets get more electricity from their fuel. */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun biggerDieselSetsAreMoreEfficient(helper: GameTestHelper) {
        val sets = listOf("Small Diesel Generator", "Medium Diesel Generator", "Large Diesel Generator").map {
            Eln.transparentNodeItem.getDescriptor(Eln.findItemStack(it, 1)) as mods.eln.transparentnode.genset.GeneratorSetDescriptor
        }
        helper.assertTrue(sets.zipWithNext().all { (a, b) -> b.ratedPower > a.ratedPower && b.efficiency > a.efficiency },
            sets.joinToString { "${it.name}: ${it.ratedPower} W at ${it.efficiency}" })
        helper.succeed()
    }

    /** Supply cables are feeders: they join a battery, but not a macerator, which an ordinary cable does join. */
    @GameTest(template = EMPTY, timeoutTicks = 60)
    @JvmStatic
    fun supplyCablesJoinBatteriesButNotMachines(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        fun ring(machine: String, cable: String, at: BlockPos): TransparentNode {
            val node = placeTransparent(helper, player, machine, at)
            for (d in listOf(McDirection.NORTH, McDirection.SOUTH, McDirection.EAST, McDirection.WEST)) placeSix(helper, player, cable, at.relative(d))
            node.reconnect()
            return node
        }
        val fed = ring("50V Macerator", "50V Supply Cable", BlockPos(2, 1, 2))
        val wired = ring("50V Macerator", "Low Voltage Cable", BlockPos(6, 1, 2))
        val battery = ring("Lead-Acid Battery", "50V Supply Cable", BlockPos(2, 1, 7))
        helper.succeedWhen {
            helper.assertTrue(fed.nodeConnectionList.isEmpty(), "a supply cable joins a macerator")
            helper.assertTrue(wired.nodeConnectionList.isNotEmpty(), "an ordinary cable does not join a macerator")
            helper.assertTrue(battery.nodeConnectionList.isNotEmpty(), "a supply cable does not join a battery")
        }
    }

    /** A central inverter feeds a 3.2 kV grid, backs off when its voltage runs high, and can be told to stop. */
    @GameTest(template = EMPTY, timeoutTicks = 500)
    @JvmStatic
    fun centralInverterFeedsBacksOffAndStops(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val inverter = placeTransparent(helper, player, "Central Solar Inverter", pos).element
            as mods.eln.transparentnode.inverter.PowerInverterElement
        source(helper, player, pos.relative(inverter.front.left().toForge()), 100.0)
        source(helper, player, pos.relative(inverter.front.right().toForge()), 100.0)
        val grid = source(helper, player, pos.relative(inverter.front.toForge()), 3200.0)
        inverter.node!!.reconnect()
        var full = 0.0
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(inverter.outputPower > 4000, "feeds ${inverter.outputPower} W, ${inverter.state()}") }
            .thenExecute {
                full = inverter.outputPower
                grid.voltageSource.setVoltage(3200.0 * 1.065)
            }
            .thenWaitUntil {
                helper.assertTrue(inverter.state() == "curtailed", "not backing off: ${inverter.state()}")
                helper.assertTrue(inverter.outputPower < full * 0.5, "still feeds ${inverter.outputPower} W of $full")
            }
            .thenExecute {
                grid.voltageSource.setVoltage(3200.0)
                inverter.computerCall("setExporting", listOf(false))
            }
            .thenWaitUntil { helper.assertTrue(inverter.outputPower < 1, "feeds ${inverter.outputPower} W while told not to") }
            .thenExecute { helper.assertTrue(inverter.energyToday > 0, "counted nothing") }
            .thenSucceed()
    }

    /** A 12 kV line through a recloser or a cutout into a short: the recloser tries three times and locks out. */
    private fun shortedLine(helper: GameTestHelper, deviceName: String): mods.eln.gridnode.sectionalizer.SectionalizerElement {
        val player = player(helper)
        floor(helper)
        val feeder = placeTransparent(helper, player, "Direct Utility Pole", BlockPos(2, 1, 2)).element as mods.eln.gridnode.GridElement
        val device = placeTransparent(helper, player, deviceName, BlockPos(5, 1, 2)).element as mods.eln.gridnode.sectionalizer.SectionalizerElement
        val end = placeTransparent(helper, player, "Direct Utility Pole", BlockPos(8, 1, 2)).element as mods.eln.gridnode.GridElement
        source(helper, player, BlockPos(1, 1, 2), 12000.0)
        feeder.node!!.reconnect()
        val cable = Eln.instance.highVoltageCableDescriptor
        // As a player links them: the first line to the device is its supply.
        val first = mods.eln.gridnode.GridElement.chooseSides(feeder, Direction.YP, device, Direction.YP)!!
        mods.eln.gridnode.GridLink.addLink(feeder, device, first.first, first.second, cable, 3)
        val second = mods.eln.gridnode.GridElement.chooseSides(device, Direction.YP, end, Direction.YP)!!
        mods.eln.gridnode.GridLink.addLink(device, end, second.first, second.second, cable, 3)
        helper.assertTrue(first.second != second.first, "supply and load on the same side")
        placeSix(helper, player, "Ground Cable", BlockPos(9, 1, 2))
        end.node!!.reconnect()
        return device
    }

    @GameTest(template = EMPTY, timeoutTicks = 800)
    @JvmStatic
    fun recloserTriesThreeTimesThenLocksOut(helper: GameTestHelper) {
        val recloser = shortedLine(helper, "Recloser Pole")
        var trips = 0
        val at = recloser.node!!.coordinate
        val listener = mods.eln.node.ElnAlarms.Listener { if (it.kind == "tripped" && it.coordinate == at) trips++ }
        mods.eln.node.ElnAlarms.listeners.add(listener)
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(recloser.relay.state == OvercurrentRelayLogic.State.LOCKED_OUT, "${recloser.relay.state}, $trips trips") }
            .thenExecute {
                mods.eln.node.ElnAlarms.listeners.remove(listener)
                helper.assertTrue(trips == 4, "tripped $trips times, not 1 + 3 recloses")
                helper.assertTrue(!recloser.closed, "still closed")
            }
            .thenSucceed()
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    @JvmStatic
    fun cutoutBlowsAndIsRefused(helper: GameTestHelper) {
        val cutout = shortedLine(helper, "Fuse Cutout Pole")
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(cutout.blown && !cutout.closed, "not blown") }
            .thenExecute {
                // A new fuse, with the hook stick, from the inventory.
                val player = player(helper)
                player.inventory.add(Eln.findItemStack("Cutout Fuse", 1))
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Eln.findItemStack("Hook Stick", 1))
                cutout.onBlockActivated(player, Direction.XP, 0f, 0f, 0f)
                helper.assertTrue(!cutout.blown, "the fuse was not replaced")
            }
            .thenSucceed()
    }

    /** A nearly flat battery container cuts its load off, and lets a charger bring it back. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    @JvmStatic
    fun batteryContainerBmsCutsOffAndRecovers(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(3, 1, 5)
        val container = placeTransparent(helper, player, "Battery Container", pos).element as BatteryElement
        container.batteryProcess.charge = 0.03
        val plus = source(helper, player, pos.relative(container.front.left().toForge()), 0.0)
        placeSix(helper, player, "Ground Cable", pos.relative(container.front.right().toForge()))
        container.node!!.reconnect()
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(container.bmsOpen, "still discharging at ${container.batteryProcess.charge}") }
            .thenExecute { plus.voltageSource.setVoltage(container.batteryProcess.u + 20) }
            .thenWaitUntil {
                helper.assertTrue(!container.bmsOpen, "a charger did not bring it back: vented ${container.vented}, ${container.batteryProcess.u} V, ${container.batteryProcess.dischargeCurrent} A, charge ${container.batteryProcess.charge}, source ${plus.voltageSource.voltage} V")
                helper.assertTrue(container.batteryProcess.dischargeCurrent < 0, "not charging: ${container.batteryProcess.dischargeCurrent} A")
            }
            .thenSucceed()
    }

    /**
     * The cable router finds a way over a wall two blocks high: up one side, over the top and down the other, round
     * the edges, and the far end carries the voltage of a source at the start.
     */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun cableRouterClimbsOverAWall(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        player.inventory.add(Eln.findItemStack("Low Voltage Cable", 64))
        for (z in 0..6) for (y in 1..2) helper.setBlock(BlockPos(5, y, z), Blocks.STONE)
        val start = mods.eln.item.CableRouterDescriptor.Spot.clicked(helper.absolutePos(BlockPos(2, 0, 3)), 1)
        val end = mods.eln.item.CableRouterDescriptor.Spot.clicked(helper.absolutePos(BlockPos(8, 0, 3)), 1)
        val path = mods.eln.item.CableRouterDescriptor.route(helper.level, start, end)
        helper.assertTrue(path != null, "no way over the wall")
        // Along the floor, up two, across the top, down two, along the floor: 6 + 2 * 2 + 2 corners and more.
        helper.assertTrue(path!!.size in 10..20, "a way of ${path.size} cables")
        helper.assertTrue(path.any { it.pos.y > start.pos.y + 1 }, "it did not go over the top")
        val laid = mods.eln.item.CableRouterDescriptor.lay(player, helper.level, path)
        helper.assertTrue(laid == path.size, "laid $laid of ${path.size}")
        source(helper, player, BlockPos(1, 1, 3), 40.0)
        helper.succeedWhen {
            val node = NodeManager.instance!!.getNodeFromCoordonate(Coordinate(end.pos.x, end.pos.y, end.pos.z, helper.level)) as? SixNode
            val cable = node?.getElement(Direction.YN) as? ElectricalCableElement
            helper.assertTrue(cable != null, "no cable at the end")
            helper.assertTrue(abs(cable!!.electricalLoad.voltage - 40) < 1, "the end is at ${cable.electricalLoad.voltage} V")
        }
    }

    /**
     * A small diesel set wired to a battery container (its - grounded), started with coal: it gives what it can,
     * the container charges, and it neither trips nor stops while the battery takes all it gives.
     */
    private fun gensetAndContainer(helper: GameTestHelper, charge: Double, set: String = "Small Diesel Generator",
                                   cable: String = "800V Supply Cable"):
        Pair<mods.eln.transparentnode.genset.GeneratorSetElement, BatteryElement> {
        val player = player(helper)
        floor(helper)
        val g = BlockPos(7, 1, 7)
        val genset = placeTransparent(helper, player, set, g).element as mods.eln.transparentnode.genset.GeneratorSetElement
        val f = genset.front.toForge()
        val end = g.relative(f).relative(f)
        placeSix(helper, player, cable, g.relative(f))
        placeSix(helper, player, cable, end)
        // The container's + is on the left of its front block: put that on the end of the cable.
        val c = end.relative(f.clockWise.opposite)
        val container = placeTransparent(helper, player, "Battery Container", c).element as BatteryElement
        helper.assertTrue(c.relative(container.front.left().toForge()) == end, "the + of the container is not on the cable")
        container.batteryProcess.charge = charge
        placeSix(helper, player, "Ground Cable", c.relative(container.front.right().toForge()))
        genset.node!!.reconnect()
        container.node!!.reconnect()
        val coal = net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 8)
        repeat(8) { genset.feed(coal) }
        return genset to container
    }

    /**
     * A medium diesel set (25 kW) wired straight to a battery container (LiFePO4, 18 kW): the container's BMS keeps the
     * charge to its rated current, whatever the set could give, and the set runs on at what the container takes.
     */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    @JvmStatic
    fun containerBmsLimitsAGeneratorsCharge(helper: GameTestHelper) {
        val (genset, container) = gensetAndContainer(helper, 0.2, "Medium Diesel Generator", "800V Heavy Supply Cable")
        val rated = container.descriptor.electricalStdI
        var most = 0.0
        helper.startSequence()
            .thenExecute { helper.assertTrue(genset.start(), "it did not start") }
            .thenIdle(260)
            .thenExecuteFor(100) { most = max(most, -container.batteryProcess.dischargeCurrent) }
            .thenExecute {
                helper.assertTrue(genset.running, "${genset.state}: ${genset.fault}")
                helper.assertTrue(most < rated * 1.06, "the container takes $most A, past its $rated A")
                helper.assertTrue(-container.batteryProcess.dischargeCurrent > rated * 0.8,
                    "the container takes only ${-container.batteryProcess.dischargeCurrent} A of its $rated A")
                helper.assertTrue(container.chargeLimiter > 0, "its BMS is not limiting")
            }
            .thenSucceed()
    }

    /** A diesel set charges a battery container below its voltage at its rating, without tripping. */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    @JvmStatic
    fun dieselGeneratorChargesABatteryContainer(helper: GameTestHelper) {
        val (genset, container) = gensetAndContainer(helper, 0.2)
        val start = container.batteryProcess.charge
        helper.startSequence()
            .thenExecute { helper.assertTrue(genset.start(), "it did not start") }
            // Past its crank and its peak of a few seconds: on its rating.
            .thenIdle(260)
            .thenExecute {
                helper.assertTrue(genset.running, "${genset.state}: ${genset.fault}")
                helper.assertTrue(container.batteryProcess.dischargeCurrent < 0, "not charging: ${container.batteryProcess.dischargeCurrent} A")
                helper.assertTrue(container.batteryProcess.charge > start, "the charge did not rise from $start")
                helper.assertTrue(abs(genset.power - 10e3) < 1e3, "gives ${genset.power} W, not its 10 kW")
            }
            .thenSucceed()
    }

    /**
     * Automatic, a set charges a half charged container (above 800 V) by itself, to its charge voltage. Set by hand
     * to 800 V it gives it nothing; back on automatic it charges it again.
     */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    @JvmStatic
    fun dieselGeneratorChargesAFullerBatteryByItself(helper: GameTestHelper) {
        val (genset, container) = gensetAndContainer(helper, 0.5)
        helper.startSequence()
            .thenExecute { helper.assertTrue(genset.start(), "it did not start") }
            .thenWaitUntil { helper.assertTrue(genset.running, "${genset.state}") }
            .thenIdle(40)
            .thenExecute {
                helper.assertTrue(genset.auto && genset.batteryOnLine, "auto ${genset.auto}, battery seen ${genset.batteryOnLine}")
                helper.assertTrue(abs(genset.targetVoltage - 864) < 0.5, "aims for ${genset.targetVoltage} V")
                helper.assertTrue(container.batteryProcess.dischargeCurrent < 0, "not charging: ${container.batteryProcess.dischargeCurrent} A")
                helper.assertTrue(genset.power > 5e3, "gives only ${genset.power} W")
                genset.computerCall("setVoltage", listOf(800.0))
                helper.assertTrue(!genset.auto, "still automatic when set by hand")
            }
            .thenIdle(40)
            .thenExecute {
                helper.assertTrue(genset.power < 100, "gives ${genset.power} W at 800 V into ${container.batteryProcess.u} V")
                genset.computerCall("setAuto", listOf(true))
            }
            .thenIdle(40)
            .thenExecute { helper.assertTrue(genset.power > 5e3, "back on automatic it gives only ${genset.power} W") }
            .thenSucceed()
    }

    /**
     * Automatic, a set charges a container until it is full (its battery management system cuts it off), then stands
     * by; when the container runs low, it starts again by itself.
     */
    @GameTest(template = EMPTY, timeoutTicks = 1800)
    @JvmStatic
    fun dieselGeneratorStandsByWhenFullAndStartsWhenLow(helper: GameTestHelper) {
        val (genset, container) = gensetAndContainer(helper, 0.995)
        helper.startSequence()
            .thenExecute { helper.assertTrue(genset.start(), "it did not start") }
            .thenWaitUntil {
                helper.assertTrue(genset.standby && genset.state == mods.eln.transparentnode.genset.GeneratorSetElement.State.STOPPED,
                    "${genset.state}, standby ${genset.standby}: ${genset.power} W, charge ${container.batteryProcess.charge}, BMS open ${container.bmsOpen}")
            }
            .thenExecute {
                helper.assertTrue(container.batteryProcess.charge > 0.99, "stood by at ${container.batteryProcess.charge}")
                container.batteryProcess.charge = 0.1
            }
            .thenWaitUntil { helper.assertTrue(genset.state != mods.eln.transparentnode.genset.GeneratorSetElement.State.STOPPED, "did not start: ${genset.state}, standby ${genset.standby}") }
            .thenWaitUntil { helper.assertTrue(genset.running && container.batteryProcess.dischargeCurrent < 0, "not charging: ${genset.state}, ${container.batteryProcess.dischargeCurrent} A") }
            .thenSucceed()
    }

    /** Jade says why a dead cable is off: the open relay between it and a live source, by name; nothing once on. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    @JvmStatic
    fun jadeSaysWhyACableIsOff(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val relay = part<OvercurrentRelayElement>(helper, player, "Overcurrent Protection Relay", pos, McDirection.EAST)
        source(helper, player, beside(pos, relay.front), 50.0)
        val cableNode = placeSix(helper, player, "Low Voltage Cable", beside(pos, relay.front.inverse()))
        val cable = cableNode.getElement(Direction.YN) as ElectricalCableElement
        withCable(relay)
        fun why() = mods.eln.integration.WhyOff.explain(cable, cable.electricalLoadList, cable.electricalComponentList)
        helper.startSequence()
            .thenIdle(10)
            .thenExecute {
                val reason = why()
                helper.assertTrue(reason != null && reason.contains("Overcurrent Protection Relay"), "said: $reason")
                relay.logic.close()
            }
            .thenWaitUntil { helper.assertTrue(why() == null, "still says: ${why()} at ${cable.electricalLoad.voltage} V") }
            .thenSucceed()
    }

    /**
     * A fault indicator on a shorted line flags the fault at once (an alarm, the grid map's flag), stays flagged while
     * the line is dead or faulted, and resets by hand; with the short gone and the line back on, by itself.
     */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    @JvmStatic
    fun faultIndicatorFlagsAFaultAndResets(helper: GameTestHelper) {
        val indicator = shortedLine(helper, "Fault Indicator Pole")
        helper.startSequence()
            .thenWaitUntil { helper.assertTrue(indicator.faultSeen, "no fault seen at ${indicator.computerValues()["current"]} A") }
            .thenExecute {
                helper.assertTrue(indicator.closed, "an indicator opened")
                helper.assertTrue(indicator.computerValues()["state"] == "fault", "says ${indicator.computerValues()["state"]}")
                helper.assertTrue(mods.eln.sixnode.scada.ScadaDevices.alarm(indicator), "no alarm for the grid map")
                // The short goes: the line comes back on.
                helper.setBlock(BlockPos(9, 1, 2), Blocks.AIR)
            }
            .thenWaitUntil { helper.assertTrue(!indicator.faultSeen, "still flagged at ${indicator.computerValues()["current"]} A") }
            .thenSucceed()
    }

    /**
     * Fed 3000 V instead of 3200, a step-up substation taps up until its 51.2 kV side is back within 1.5 %, and the
     * distribution substation after it holds 12.8 kV. Set by hand, the tap changer stays where it is put.
     */
    @GameTest(template = EMPTY, timeoutTicks = 1600)
    @JvmStatic
    fun substationTapChangersHoldTheirVoltage(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val stepUp = placeTransparent(helper, player, "Step-Up Substation", BlockPos(2, 1, 2)).element
            as mods.eln.gridnode.substation.SubstationElement
        val distribution = placeTransparent(helper, player, "Distribution Substation", BlockPos(2, 1, 8)).element
            as mods.eln.gridnode.substation.SubstationElement
        source(helper, player, BlockPos(2, 1, 2).relative(stepUp.front.toForge()), 3000.0)
        stepUp.node!!.reconnect()
        mods.eln.gridnode.GridLink.addLink(stepUp, distribution, stepUp.front.left(), distribution.front.left(),
            Eln.instance.highVoltageCableDescriptor, 8)
        helper.startSequence()
            .thenWaitUntil {
                helper.assertTrue(stepUp.tap > 0, "the step-up did not tap up: ${stepUp.highLoad.voltage} V")
                helper.assertTrue(abs(stepUp.highLoad.voltage / 51200 - 1) < 0.02, "step-up at ${stepUp.highLoad.voltage} V on tap ${stepUp.tap}")
                helper.assertTrue(abs(distribution.lowLoad.voltage / 12800 - 1) < 0.02, "distribution at ${distribution.lowLoad.voltage} V on tap ${distribution.tap}")
            }
            .thenExecute {
                helper.assertTrue(stepUp.computerCall("setTap", listOf(-3)) == -3, "not on tap -3")
                helper.assertTrue(!stepUp.tapAuto, "still automatic when set by hand")
            }
            .thenIdle(200)
            .thenExecute { helper.assertTrue(stepUp.tap == -3, "moved by itself to ${stepUp.tap}") }
            .thenSucceed()
    }

    /**
     * A shunt monitor in a battery's + line finds the battery, reads its state of charge, and tells discharging from
     * charging with the current through it; its signal gives the state of charge.
     */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    @JvmStatic
    fun batteryShuntMonitorReadsTheBank(helper: GameTestHelper) {
        val player = player(helper)
        floor(helper)
        val pos = BlockPos(5, 1, 5)
        val battery = placeTransparent(helper, player, "Cost Oriented Battery", pos).element as BatteryElement
        battery.batteryProcess.charge = 0.6
        placeSix(helper, player, "Ground Cable", pos.relative(battery.front.right().toForge()))
        val plusCell = pos.relative(battery.front.left().toForge())
        val shunt = part<mods.eln.sixnode.panelmeter.BatteryShuntElement>(helper, player, "Battery Shunt Monitor", plusCell,
            battery.front.left().inverse.toForge())
        val other = source(helper, player, beside(plusCell, shunt.front.inverse()), 0.0)
        shunt.sixNode!!.reconnect()
        battery.node!!.reconnect()
        helper.startSequence()
            .thenExecute { other.voltageSource.setVoltage(battery.batteryProcess.u - 1) }
            .thenWaitUntil {
                helper.assertTrue(shunt.batteries == 1, "found ${shunt.batteries} batteries")
                helper.assertTrue(abs(shunt.stateOfCharge - battery.batteryProcess.charge) < 0.05, "reads ${shunt.stateOfCharge}, the battery is at ${battery.batteryProcess.charge}")
                helper.assertTrue(shunt.discharging && shunt.current > 0.5, "not discharging: ${shunt.bankPower} W, ${shunt.current} A")
                helper.assertTrue(abs(shunt.current - battery.batteryProcess.dischargeCurrent) < 0.5, "reads ${shunt.current} A, the battery gives ${battery.batteryProcess.dischargeCurrent} A")
                helper.assertTrue(shunt.timeLeft > 0, "no time left")
            }
            .thenExecute { other.voltageSource.setVoltage(battery.batteryProcess.u + 1) }
            .thenWaitUntil { helper.assertTrue(shunt.charging, "not charging: ${shunt.bankPower} W") }
            .thenExecute { helper.assertTrue(shunt.energyOutToday > 0 && shunt.energyInToday > 0, "today ${shunt.energyInToday} in, ${shunt.energyOutToday} out") }
            .thenSucceed()
    }

    private const val RED = 1

    /**
     * A survival player with an empty inventory, so what they use is used up: the mock player is always creative. A
     * fresh one each time, as fake players are kept by name.
     */
    private fun survivor(helper: GameTestHelper): ServerPlayer {
        val player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.level,
            com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "eln_survivor"))
        val at = helper.absolutePos(BlockPos(5, 1, 5))
        player.moveTo(at.x + 0.5, at.y.toDouble(), at.z + 0.5)
        return player
    }

    /** A cable spool with [metres] of [cable] wound on. */
    private fun spool(cable: String, metres: Int): net.minecraft.world.item.ItemStack {
        val spool = Eln.findItemStack("Cable Spool", 1)
        var left = metres
        while (left > 0) {
            val n = minOf(left, 64)
            mods.eln.item.CableSpool.wind(spool, Eln.findItemStack(cable, n))
            left -= n
        }
        return spool
    }

    /** Cable winds onto a spool up to 256 m, only its own kind, keeps its paint, and comes off again. */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun cableSpoolWindsAndUnwinds(helper: GameTestHelper) {
        val spool = Eln.findItemStack("Cable Spool", 1)
        val s = mods.eln.item.CableSpool
        val red = Eln.findItemStack("Low Voltage Cable", 64)
        mods.eln.item.CableColour.set(red, RED)
        helper.assertTrue(s.wind(spool, red) == 64 && red.isEmpty, "64 cables did not wind on")
        helper.assertTrue(s.metres(spool) == 64, "${s.metres(spool)} m on")
        helper.assertTrue(mods.eln.item.CableColour.of(s.cable(spool, 1)!!) == RED, "the paint was lost")
        val other = Eln.findItemStack("High Voltage Cable", 10)
        helper.assertTrue(s.wind(spool, other) == 0 && other.count == 10, "another cable wound on")
        repeat(3) { s.wind(spool, Eln.findItemStack("Low Voltage Cable", 64)) }
        val rest = Eln.findItemStack("Low Voltage Cable", 64)
        helper.assertTrue(s.wind(spool, rest) == 0 && rest.count == 64, "wound on past 256 m")
        helper.assertTrue(s.metres(spool) == s.MAX_METRES, "${s.metres(spool)} m on a full spool")
        val off = s.take(spool, s.STACK)
        helper.assertTrue(off.count == 64 && s.metres(spool) == 192, "took ${off.count}, left ${s.metres(spool)}")
        helper.assertTrue(Eln.sixNodeItem.getDescriptor(off) == Eln.instance.lowVoltageCableDescriptor, "took off ${off.item}")
        while (s.metres(spool) > 0) s.take(spool, s.STACK)
        helper.assertTrue(s.cable(spool, 1) == null, "an empty spool still holds cable")
        helper.assertTrue(s.wind(spool, other) == 10, "an empty spool did not take another cable")
        helper.succeed()
    }

    /** A spool lays its cable as the cable would, a metre a block. */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun cableSpoolLaysCable(helper: GameTestHelper) {
        val player = survivor(helper)
        floor(helper)
        val spool = spool("Low Voltage Cable", 10)
        val tool = mods.eln.generic.GenericItemUsingDamageDescriptor.getDescriptor(spool) as mods.eln.item.CableSpoolDescriptor
        val at = helper.absolutePos(BlockPos(5, 0, 5))
        helper.assertTrue(tool.onItemUse(spool, player, helper.level, at.x, at.y, at.z, 1, 0.5f, 1f, 0.5f), "not used")
        val node = NodeManager.instance!!.getNodeFromCoordonate(Coordinate(at.x, at.y + 1, at.z, helper.level)) as? SixNode
        helper.assertTrue(node?.getElement(Direction.YN) is ElectricalCableElement, "no cable laid")
        helper.assertTrue(mods.eln.item.CableSpool.metres(spool) == 9, "${mods.eln.item.CableSpool.metres(spool)} m left")
        helper.succeed()
    }

    /**
     * Cable the player picks up winds onto their spool of its kind, the rest of a full spool goes in the inventory,
     * and cable with no spool of its kind is picked up as usual.
     */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun pickedUpCableWindsOntoASpool(helper: GameTestHelper) {
        val player = survivor(helper)
        floor(helper)
        val spool = spool("Low Voltage Cable", 250)
        player.inventory.setItem(3, spool)
        val lv = Eln.instance.lowVoltageCableDescriptor.newItemStack(1).item
        val hv = Eln.instance.highVoltageCableDescriptor.newItemStack(1).item
        fun drop(name: String, n: Int): net.minecraft.world.entity.item.ItemEntity {
            val e = net.minecraft.world.entity.item.ItemEntity(helper.level, player.x, player.y, player.z, Eln.findItemStack(name, n))
            e.setNoPickUpDelay()
            helper.level.addFreshEntity(e)
            e.playerTouch(player)
            return e
        }
        drop("Low Voltage Cable", 4)
        helper.assertTrue(mods.eln.item.CableSpool.metres(player.inventory.getItem(3)) == 254, "${mods.eln.item.CableSpool.metres(player.inventory.getItem(3))} m on the spool")
        helper.assertTrue(player.inventory.countItem(lv) == 0, "loose cable in the inventory")
        drop("Low Voltage Cable", 5)
        helper.assertTrue(mods.eln.item.CableSpool.metres(player.inventory.getItem(3)) == 256, "the spool is not full")
        helper.assertTrue(player.inventory.countItem(lv) == 3, "${player.inventory.countItem(lv)} loose past a full spool")
        drop("High Voltage Cable", 6)
        helper.assertTrue(player.inventory.countItem(hv) == 6, "${player.inventory.countItem(hv)} high voltage cable picked up")
        helper.succeed()
    }

    /** The cable router lays from a spool in the other hand. */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    @JvmStatic
    fun cableRouterLaysFromASpool(helper: GameTestHelper) {
        val player = survivor(helper)
        floor(helper)
        val spool = spool("Low Voltage Cable", 20)
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, spool)
        val start = mods.eln.item.CableRouterDescriptor.Spot.clicked(helper.absolutePos(BlockPos(2, 0, 3)), 1)
        val end = mods.eln.item.CableRouterDescriptor.Spot.clicked(helper.absolutePos(BlockPos(7, 0, 3)), 1)
        val path = mods.eln.item.CableRouterDescriptor.route(helper.level, start, end)
        helper.assertTrue(path != null, "no way found")
        val laid = mods.eln.item.CableRouterDescriptor.lay(player, helper.level, path!!)
        val left = mods.eln.item.CableSpool.metres(player.getItemInHand(net.minecraft.world.InteractionHand.OFF_HAND))
        helper.assertTrue(laid == 6 && left == 14, "laid $laid, $left m left")
        helper.succeed()
    }

    /** Poles and the wire cutter count and give back cable on spools. */
    @GameTest(template = EMPTY, timeoutTicks = 20)
    @JvmStatic
    fun linesTakeAndGiveCableOnSpools(helper: GameTestHelper) {
        val player = survivor(helper)
        player.inventory.setItem(3, spool("High Voltage Cable", 20))
        player.inventory.setItem(4, Eln.findItemStack("High Voltage Cable", 2))
        val hv = Eln.findItemStack("High Voltage Cable", 1)
        helper.assertTrue(player.totalItemsCarried(hv) == 22, "${player.totalItemsCarried(hv)} carried")
        player.removeMultipleItems(hv, 6)
        helper.assertTrue(player.inventory.getItem(4).isEmpty, "the loose cable was not used first")
        helper.assertTrue(mods.eln.item.CableSpool.metres(player.inventory.getItem(3)) == 16, "${mods.eln.item.CableSpool.metres(player.inventory.getItem(3))} m left")
        mods.eln.item.CableSpool.give(player, Eln.findItemStack("High Voltage Cable", 6))
        helper.assertTrue(mods.eln.item.CableSpool.metres(player.inventory.getItem(3)) == 22, "the cut cable did not wind back on")
        helper.succeed()
    }
}
