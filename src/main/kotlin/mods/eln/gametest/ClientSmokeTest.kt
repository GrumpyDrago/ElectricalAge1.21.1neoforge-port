package mods.eln.gametest

import mods.eln.Eln
import mods.eln.GuiHandler
import mods.eln.compat.client.GuiContainer
import mods.eln.compat.client.GuiScreen
import mods.eln.compat.openGui
import mods.eln.generic.GenericCreativeTab
import mods.eln.misc.Direction
import mods.eln.node.NodeManager
import mods.eln.node.six.SixNode
import mods.eln.node.transparent.TransparentNode
import net.minecraft.client.Minecraft
import net.minecraft.client.Screenshot
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen
import net.minecraft.client.gui.screens.DisconnectedScreen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.Difficulty
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.GameRules
import net.minecraft.world.level.GameType
import net.minecraft.world.level.LevelSettings
import net.minecraft.world.level.WorldDataConfiguration
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.levelgen.WorldOptions
import net.minecraft.world.level.levelgen.presets.WorldPresets
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.common.NeoForge

/**
 * Development aid: builds a flat world showing every component, opens every GUI, takes screenshots and quits.
 * Run with `./gradlew runClientSmokeTest`; the pictures end up in run/screenshots.
 */
object ClientSmokeTest {
    private val mc: Minecraft get() = Minecraft.getInstance()
    private var wait = 100
    private val steps = ArrayDeque<() -> Unit>()
    private var started = false

    private const val GROUND = -60
    private val FPS = java.lang.Boolean.getBoolean("eln.clientSmokeTest.fps")
    private var frames = 0
    private var since = 0L

    @SubscribeEvent
    fun onFrame(@Suppress("UNUSED_PARAMETER") event: net.neoforged.neoforge.client.event.RenderFrameEvent.Post) {
        frames++
    }

    private val JADE = java.lang.Boolean.getBoolean("eln.clientSmokeTest.jade")
    private val JEI = java.lang.Boolean.getBoolean("eln.clientSmokeTest.jei")
    private val ORES = java.lang.Boolean.getBoolean("eln.clientSmokeTest.ores")
    /** Close-ups of the parts added on the expansion-testing branch, at work. */
    private val EXPANSION = java.lang.Boolean.getBoolean("eln.clientSmokeTest.expansion")
    private val sixPositions = ArrayList<Triple<String, BlockPos, Direction>>()
    private val transparentPositions = ArrayList<Pair<String, BlockPos>>()

    @JvmStatic
    fun start() = NeoForge.EVENT_BUS.register(this)

    private fun later(ticks: Int = 2, body: () -> Unit) {
        steps.add {
            body()
            wait = ticks
        }
    }

    private fun onServer(body: (ServerLevel, ServerPlayer) -> Unit) {
        val server = mc.singleplayerServer!!
        server.execute {
            try {
                body(server.overworld(), server.playerList.players.first())
            } catch (e: Throwable) {
                Eln.logger.error("SMOKE server step failed", e)
            }
        }
    }

    private fun shot(name: String) {
        Screenshot.grab(mc.gameDirectory, "eln_$name.png", mc.mainRenderTarget) {}
    }

    @SubscribeEvent
    fun onTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent.Post) {
        if (wait-- > 0) return
        wait = 2
        try {
            if (!started) {
                if (mc.overlay == null && (mc.screen is TitleScreen || mc.screen is AccessibilityOnboardingScreen)) {
                    started = true
                    plan()
                    createWorld()
                    wait = 200
                }
                return
            }
            if (mc.level == null) {
                if (mc.screen is DisconnectedScreen) {
                    Eln.logger.error("SMOKE disconnected")
                    mc.stop()
                }
                return
            }
            val step = steps.removeFirstOrNull() ?: return
            step()
        } catch (e: Throwable) {
            Eln.logger.error("SMOKE step failed", e)
        }
    }

    private fun createWorld() {
        val settings = LevelSettings("elntest", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, GameRules(), WorldDataConfiguration.DEFAULT)
        mc.createWorldOpenFlows().createFreshLevel(
            "elntest" + System.currentTimeMillis(), settings, WorldOptions(0L, ORES, false),
            { it.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(if (ORES) WorldPresets.NORMAL else WorldPresets.FLAT).value().createWorldDimensions() }, mc.screen
        )
    }

    private fun look(x: Double, y: Double, z: Double, yaw: Float, pitch: Float) {
        onServer { level, player ->
            player.abilities.mayfly = true
            player.abilities.flying = true
            player.onUpdateAbilities()
            player.teleportTo(level, x, y, z, yaw, pitch)
        }
    }

    /** Counts the ores in freshly generated terrain. */
    private fun planOres() {
        later(400) {
            onServer { level, _ ->
                val found = HashMap<String, Int>()
                val pos = BlockPos.MutableBlockPos()
                for (cx in 0..7) for (cz in 0..7) {
                    val chunk = level.getChunk(cx, cz)
                    for (x in 0..15) for (z in 0..15) for (y in level.minBuildHeight until 128) {
                        val id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(pos.set(x, y, z)).block)
                        if (id.namespace == Eln.MODID) found.merge(id.path, 1, Int::plus)
                    }
                }
                Eln.logger.info("SMOKE ores in 64 chunks: {}", found)
            }
        }
        later { mc.stop() }
    }

    /** Looks up recipes; JEI has to be in the mods folder. */
    private fun planJei() {
        fun look(name: String, stack: ItemStack, uses: Boolean) {
            later(10) {
                mc.setScreen(InventoryScreen(mc.player!!))
                val found = if (uses) JeiSmokeTest.showUses(stack) else JeiSmokeTest.showRecipes(stack)
                Eln.logger.info("SMOKE JEI {} {}: {}", if (uses) "uses of" else "recipes for", name, found)
            }
            later(5) { shot("jei_" + name.lowercase().replace(Regex("[^a-z0-9]+"), "_")) }
        }
        later(100) { mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE }
        for (name in listOf(
            "50V Macerator", "200V Macerator", "50V Plate Machine", "Rolling Shaft Machine", "50V Compressor", "50V Magnetizer",
            "Old 800V Arc Furnace", "Fabricator", "Electrical Furnace",
            "Stone Heat Furnace", "50V Egg Incubator", "Label Gun", "200V Wall Hybrid Inverter"
        )) look(name, Eln.findItemStack(name, 1), true)
        look("Sand", ItemStack(Items.SAND), true)
        // Not in the creative tabs.
        for (name in listOf("Low Voltage Cable", "Medium Voltage Relay")) look(name, Eln.findItemStack(name, 1), false)
        for (text in listOf("voltage cable", "current cable", "voltage relay", "signal")) {
            later(10) {
                mc.setScreen(InventoryScreen(mc.player!!))
                Eln.logger.info("SMOKE JEI finds for {}: {}", text, JeiSmokeTest.search(text).joinToString { it.hoverName.string })
            }
            later(5) { shot("jei_search_" + text.replace(' ', '_')) }
        }
        later { JeiSmokeTest.search("") }
        look("Silicon Dust", Eln.findItemStack("Silicon Dust", 1), false)
        later(5) {
            for (name in listOf("50V Macerator", "200V Compressor", "Electrical Furnace")) {
                val (_, pos) = transparentPositions.first { it.first == name }
                gui("transparent", name, pos, Direction.YP) {
                    Eln.logger.info("SMOKE JEI {} pixels of the {} GUI show recipes", JeiSmokeTest.clickAreas(it), name)
                }
            }
            later {
                Eln.logger.info("SMOKE done")
                mc.stop()
            }
        }
    }

    /** Looks at everything; Jade has to be in the mods folder. */
    private fun planJade() {
        var seen = 0
        var wrong = 0
        val items = (Eln.sixNodeItem.subItemList.values + Eln.transparentNodeItem.subItemList.values).associate { it.name to it.newItemStack(1) }
        fun at(name: String, pos: BlockPos, side: Direction) {
            // Elements on the floor and machines from above, others from the north.
            fun look() = if (side == Direction.YN) look(pos.x + 0.5, pos.y + 0.8, pos.z + 0.5, 0f, 90f)
            else look(pos.x + 0.5, pos.y + (if (side == Direction.YP) 0.95 else 0.5) - 1.62, pos.z - 1.5, 0f, 0f)
            later(9) { look() }
            later(0) {
                val expected = items.getValue(name).hoverName.string
                fun check(last: Boolean) {
                    val text = JadeSmokeTest.text.trim().replace(Regex("\\s*[\\r\\n]+"), " | ")
                    val right = JadeSmokeTest.name == expected
                    if (!right && !last) {
                        steps.addFirst { check(true) }
                        look()
                        wait = 40
                        return
                    }
                    seen++
                    if (right) Eln.logger.info("SMOKE Jade at {}: {}", JadeSmokeTest.pos, text)
                    else {
                        wrong++
                        Eln.logger.error("SMOKE Jade shows '{}' at {} instead of '{}' at {}: {}", JadeSmokeTest.name, JadeSmokeTest.pos, expected, pos, text)
                    }
                    if (name in setOf("Tree Resin Collector", "Low Voltage Cable", "50V Macerator", "Large Steam Turbine")) {
                        shot("jade_" + name.lowercase().replace(' ', '_'))
                    }
                }
                check(false)
            }
        }
        later(60) { mc.options.hideGui = false }
        later(5) {
            for ((name, pos, side) in sixPositions) at(name, pos, side)
            for ((name, pos) in transparentPositions) {
                at(name, pos, Direction.YN)
                // The other blocks of large machines.
                Eln.ghostManager.ghostTable.values.filter { it.observatorCoordonate!!.blockPos == pos }.maxByOrNull { it.elementCoordinate!!.blockPos.distSqr(pos) }
                    ?.let { at(name, it.elementCoordinate!!.blockPos, Direction.YN) }
            }
            later {
                Eln.logger.info("SMOKE Jade showed {}, {} wrong", seen, wrong)
                mc.stop()
            }
        }
    }

    private fun plan() {
        if (ORES) return planOres()
        later(40) {
            mc.options.hideGui = true
            mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE
            mc.tutorial.setStep(net.minecraft.client.tutorial.TutorialSteps.NONE)
            mc.options.pauseOnLostFocus = false
            onServer { level, player ->
                level.setDayTime(6000)
                level.gameRules.getRule(GameRules.RULE_DAYLIGHT).set(false, level.server)
                player.abilities.mayfly = true
                player.abilities.flying = true
                player.onUpdateAbilities()
                placeAll(level, player)
            }
        }
        if (JEI) return planJei()
        if (JADE) return planJade()
        if (EXPANSION) return planExpansion()
        // Rows of six nodes on the floor.
        val columns = 20
        val rows = (Eln.sixNodeItem.subItemList.size + columns - 1) / columns
        for (row in 0 until rows step 4) {
            later(30) { look(columns.toDouble(), GROUND + 5.0, row * 3.0 - 3.5, 0f, 40f) }
            later { shot("six_%02d".format(row)) }
        }
        val transparentRows = (Eln.transparentNodeItem.subItemList.size + 9) / 10
        for (row in 0 until transparentRows) {
            later(30) { look(150.0, GROUND + 7.0, row * 14.0 - 12.0, 0f, 25f) }
            later { shot("transparent_%02d".format(row)) }
        }
        if (FPS) {
            for ((name, x, z) in listOf(Triple("six", 20.0, -6.0), Triple("transparent", 150.0, -14.0), Triple("sky", 20.0, -60.0))) {
                later(60) {
                    mc.options.enableVsync().set(false)
                    mc.options.framerateLimit().set(260)
                    look(x, GROUND + 7.0, z, if (name == "sky") 180f else 0f, if (name == "sky") -60f else 25f)
                }
                later(160) { frames = 0; since = System.nanoTime() }
                later { shot("fps_$name") }
                later { Eln.logger.info("SMOKE fps {}: {}", name, frames * 1000000000L / (System.nanoTime() - since)) }
            }
            later { mc.stop() }
            return
        }
        // Inventory icons.
        later(10) { mc.options.hideGui = false }
        val tabs = listOf(
            "power" to { Eln.creativeTabPowerElectronics },
            "signal" to { Eln.creativeTabSignalProcessing },
            "lighting" to { Eln.creativeTabLighting }, "machines" to { Eln.creativeTabMachines },
            "tools" to { Eln.creativeTabToolsArmor }, "ores" to { Eln.creativeTabOresMaterials }, "creative" to { Eln.creativeTabCreative }
        )
        for ((name, tab) in tabs) {
            later(10) { mc.setScreen(IconScreen(tab())) }
            later { shot("icons_$name") }
        }
        later { mc.setScreen(null) }
        later(10) {
            mc.setScreen(
                net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player!!, mc.connection!!.enabledFeatures(), false)
            )
        }
        later {
            val tabs = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB
            for (id in tabs.keySet().filter { it.namespace == Eln.MODID }) {
                Eln.logger.info("SMOKE creative tab {}: {} items, {}", id, tabs.get(id)!!.displayItems.size, tabs.get(id)!!.displayName.string)
            }
            shot("creative")
            mc.setScreen(null)
        }
        // The real inventory screens; mods that make rendering faster treat their slots differently.
        val creativeTabs = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB
        for (id in creativeTabs.keySet().filter { it.namespace == Eln.MODID }) {
            later(10) {
                val screen = net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player!!, mc.connection!!.enabledFeatures(), false)
                mc.setScreen(screen)
                screen.javaClass.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab::class.java)
                    .apply { isAccessible = true }.invoke(screen, creativeTabs.get(id))
            }
            later { shot("tab_${id.path}") }
        }
        later(20) {
            mc.setScreen(null)
            onServer { _, player ->
                val items = net.minecraft.core.registries.BuiltInRegistries.ITEM.filter {
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(it).namespace == Eln.MODID
                }
                for (slot in 0 until 36) player.inventory.setItem(slot, net.minecraft.world.item.ItemStack(items[slot * items.size / 36], 1))
            }
        }
        later(20) { mc.setScreen(net.minecraft.client.gui.screens.inventory.ContainerScreen(
            net.minecraft.world.inventory.ChestMenu.sixRows(0, mc.player!!.inventory), mc.player!!.inventory, net.minecraft.network.chat.Component.empty())) }
        later { shot("inventory") }
        later { mc.setScreen(null) }
        // Items as /give makes them: without data.
        later(5) { mc.setScreen(PlainItemScreen()) }
        later { mc.setScreen(null) }
        // Things in the hand.
        for (name in listOf(
            "Portable Electrical Mining Drill", "X-Ray Scanner", "MultiMeter", "Small Flashlight", "Copper Plate",
            "Data Logger", "Steam Turbine", "Battery Charger", "Cost Oriented Battery", "Small Solar Panel", "Stone Heat Furnace", "Autominer", "Wind Turbine", "Large Steam Turbine", "Low Voltage Cable", "Portable Battery", "200V Macerator"
        )) {
            later(20) {
                onServer { _, player ->
                    player.inventory.selected = 0
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Eln.findItemStack(name, 1))
                    player.connection.send(net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0))
                }
            }
            later { shot("hand_" + name.lowercase().replace(Regex("[^a-z0-9]+"), "_")) }
        }
        later(10) { mc.options.cameraType = net.minecraft.client.CameraType.THIRD_PERSON_FRONT }
        later { shot("hand_third_person") }
        later { mc.options.cameraType = net.minecraft.client.CameraType.FIRST_PERSON }
        for (name in listOf("200V Macerator", "Copper Plate", "Portable Electrical Mining Drill")) {
            later(10) { mc.setScreen(TooltipScreen(Eln.findItemStack(name, 1))) }
            later { shot("tooltip_" + name.lowercase().replace(Regex("[^a-z0-9]+"), "_")) }
        }
        later { mc.setScreen(null) }
        // Every GUI.
        later(5) {
            if (!java.lang.Boolean.getBoolean("eln.clientSmokeTest.noGuis")) for ((name, pos, side) in sixPositions.toList()) gui("six", name, pos, side)
            if (!java.lang.Boolean.getBoolean("eln.clientSmokeTest.noGuis")) for ((name, pos) in transparentPositions.toList()) gui("transparent", name, pos, Direction.YP)
            later(10) { Eln.logger.info("SMOKE {} GUIs", guiCount) }
            reload()
        }
    }

    private val showcase = ArrayList<Pair<String, BlockPos>>()
    private val scopeSources = ArrayList<mods.eln.sixnode.electricalsource.ElectricalSourceElement>()

    private fun planExpansion() {
        val z = 30
        val x0 = 60
        val parts = listOf(
            "Overcurrent Protection Relay", "Automatic Transfer Switch",
            "MPPT Charge Controller", "Oscilloscope", "200V Breaker Box", "50V Breaker Box", "800V Breaker Box", "SCADA Monitor",
            "Panel Voltmeter", "Panel Ammeter", "Battery Shunt Monitor"
        )
        later(20) { onServer { level, player -> buildShowcase(level, player, parts, x0, z) } }
        later(40) { look(x0 + 8.0, GROUND + 3.5, z - 3.5, 0f, 40f) }
        later { shot("exp_six_overview") }
        // The oscilloscope gets a changing voltage on both channels, and is looked at while it does.
        later(10) { look(x0 + 16.5, GROUND + 1.6, z - 0.9, 0f, 50f) }
        for (i in 0 until 70) {
            later(2) {
                onServer { _, _ ->
                    scopeSources.getOrNull(0)?.voltageSource?.setVoltage(30 + 20 * Math.sin(i * 0.15))
                    scopeSources.getOrNull(1)?.voltageSource?.setVoltage(if ((i / 12) % 2 == 0) 40.0 else 10.0)
                }
            }
        }
        later { shot("exp_oscilloscope") }
        for ((k, name) in parts.withIndex()) {
            if (name == "Oscilloscope") continue
            val x = x0 + k * 4
            later(20) { look(x + 0.5, GROUND + 1.6, z - 0.9, 0f, 50f) }
            later { shot("exp_" + name.lowercase().replace(Regex("[^a-z0-9]+"), "_")) }
        }
        // The 200 V breaker box with its door open, as while its screen is open; shot as the screen closes.
        later(10) { look(x0 + 20.5, GROUND + 1.6, z - 0.9, 0f, 50f) }
        later(5) {
            val entity = mc.level?.getBlockEntity(BlockPos(x0 + 20, GROUND, z)) as? mods.eln.node.six.SixNodeEntity
            val render = entity?.elementRenderList?.get(Direction.YN.int) as? mods.eln.sixnode.breakerbox.BreakerBoxRender
            if (render != null) mc.setScreen(mods.eln.sixnode.breakerbox.BreakerBoxGui(render))
        }
        later(30) { mc.setScreen(null) }
        later(40) { shot("exp_breaker_box_door") }
        // Holding a generator set: the outline of where it will go.
        later(5) {
            onServer { _, player ->
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Eln.findItemStack("Large Diesel Generator", 1))
            }
        }
        later(10) { look(x0 + 30.5, GROUND + 0.6, z - 6.0, 0f, 40f) }
        later(20) { shot("exp_placement_preview") }
        later(5) { mc.setScreen(mods.eln.client.LabelGunScreen("Kitchen lights")) }
        later(10) { shot("exp_label_gun") }
        later(2) { mc.setScreen(null) }
        later(5) {
            onServer { _, player -> player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY) }
        }
        // The bundle out of the breaker box, with cables of three colors leaving it.
        later(20) { look(x0 + 19.5, GROUND + 2.2, z - 1.5, 0f, 45f) }
        later { shot("exp_power_bundle") }
        // The breaker boxes on a wall, as players mount them: placed against the wall, so they face as placed parts do.
        val wallZ = z - 16
        val wallX = listOf(x0 - 14, x0 - 11, x0 - 8)
        val wall2Z = z - 26
        val wallParts = listOf(
            "Overcurrent Protection Relay", "Automatic Transfer Switch", "MPPT Charge Controller", "200V Grid-Tie Solar Inverter",
            "800V Grid-Tie Solar Inverter", "200V Off-Grid Solar Inverter", "Oscilloscope", "Panel Voltmeter",
            "Panel Ammeter", "Battery Shunt Monitor", "SCADA Monitor", "SCADA Transmitter"
        )
        val wall2X = wallParts.indices.map { x0 - 22 + 2 * it }
        later(5) {
            onServer { level, player ->
                for (x in x0 - 17..x0 - 5) {
                    for (dz in 0..4) level.setBlock(BlockPos(x, GROUND - 1, wallZ + dz), Blocks.SMOOTH_STONE.defaultBlockState(), 2)
                    for (y in GROUND..GROUND + 2) level.setBlock(BlockPos(x, y, wallZ), Blocks.STONE_BRICKS.defaultBlockState(), 2)
                }
                for ((k, name) in listOf("50V Breaker Box", "200V Breaker Box", "800V Breaker Box").withIndex()) {
                    // Side 3 is the wall's south face: the part goes on it, on the block south of the wall.
                    if (!Eln.sixNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, wallX[k], GROUND + 1, wallZ + 1, 3))
                        Eln.logger.error("SMOKE could not place {} on the wall", name)
                }
                // Sub-main boards at either end of the same wall.
                for ((x, name) in listOf(x0 - 17 to "50V Sub-Main Board", x0 - 16 to "800V Sub-Main Board", x0 - 5 to "200V Sub-Main Board")) {
                    if (!Eln.sixNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x, GROUND + 1, wallZ + 1, 3))
                        Eln.logger.error("SMOKE could not place {} on the wall", name)
                }
                // A second wall with every other wall-mountable part on it, placed as a player would, to see each
                // hangs the right way up (the breaker box did not, until it was turned).
                for (x in wall2X.first() - 2..wall2X.last() + 2) {
                    for (dz in 0..4) level.setBlock(BlockPos(x, GROUND - 1, wall2Z + dz), Blocks.SMOOTH_STONE.defaultBlockState(), 2)
                    for (y in GROUND..GROUND + 2) level.setBlock(BlockPos(x, y, wall2Z), Blocks.STONE_BRICKS.defaultBlockState(), 2)
                }
                for ((k, name) in wallParts.withIndex()) {
                    if (!Eln.sixNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, wall2X[k], GROUND + 1, wall2Z + 1, 3))
                        Eln.logger.error("SMOKE could not place {} on the wall", name)
                }
                // Busways on the floor in front of the wall: an 800 V run with a tee, and 200 V and 3200 V runs, apart,
                // painted red and yellow: the paint shows on their joints.
                fun floor(name: String, x: Int, zz: Int, colour: Int = 0) {
                    val stack = Eln.findItemStack(name, 1)
                    if (colour != 0) mods.eln.item.CableColour.set(stack, colour)
                    if (!Eln.sixNodeItem.placeBlockAt(stack, player, level, x, GROUND, zz, 1))
                        Eln.logger.error("SMOKE could not place {} on the floor", name)
                }
                for (x in x0 - 16..x0 - 13) floor("800V Busway", x, wallZ + 3)
                floor("800V Busway", x0 - 14, wallZ + 2)
                for (x in x0 - 11..x0 - 10) floor("200V Busway", x, wallZ + 3, 1)
                for (x in x0 - 8..x0 - 7) floor("3200V Busway", x, wallZ + 3, 11)
                // A feeder crossover: an 800 V busway running north-south over an 800 V supply cable running east-west.
                run {
                    val cx = x0 - 5
                    val cz = wallZ + 2
                    floor("800V Busway", cx, cz - 1)
                    floor("800V Busway", cx, cz + 1)
                    floor("800V Supply Cable", cx - 1, cz)
                    floor("800V Supply Cable", cx + 1, cz)
                    floor("Feeder Crossover", cx, cz)
                    val six = NodeManager.instance!!.getNodeFromCoordonate(mods.eln.misc.Coordinate(cx, GROUND, cz, level)) as? mods.eln.node.six.SixNode
                    val crossover = six?.getElement(Direction.YN) as? mods.eln.sixnode.electricalcable.FeederCrossoverElement
                    if (crossover == null) Eln.logger.error("SMOKE no feeder crossover")
                    else {
                        val leftAlongZ = Direction.YN.applyLRDU(mods.eln.misc.LRDU.Left).let { it == Direction.ZN || it == Direction.ZP }
                        crossover.inventory.setItem(if (leftAlongZ) 0 else 1, Eln.findItemStack("800V Busway", 1))
                        crossover.inventory.setItem(if (leftAlongZ) 1 else 0, Eln.findItemStack("800V Supply Cable", 1))
                        crossover.inventoryChanged()
                    }
                }
                // Rotating 2x3 solar panels facing north, east and west: each lies along its own footprint.
                for (x in x0 - 19..x0 - 3) for (zz in wallZ + 7..wallZ + 11) {
                    level.setBlock(BlockPos(x, GROUND - 1, zz), Blocks.SMOOTH_STONE.defaultBlockState(), 2)
                    for (y in GROUND..GROUND + 3) level.setBlock(BlockPos(x, y, zz), Blocks.AIR.defaultBlockState(), 2)
                }
                val yaw = player.yRot
                for ((x, y) in listOf(x0 - 16 to 0f, x0 - 11 to 90f, x0 - 6 to 270f)) {
                    player.yRot = y
                    if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack("2x3 Rotating Solar Panel", 1), player, level, x, GROUND, wallZ + 9, 1))
                        Eln.logger.error("SMOKE could not place a rotating solar panel facing {}", y)
                    // With a tracker, to see them all turn the same way, to the sun.
                    val node = NodeManager.instance!!.getNodeFromCoordonate(mods.eln.misc.Coordinate(x, GROUND, wallZ + 9, level)) as? TransparentNode
                    node?.element?.inventory?.setItem(0, Eln.findItemStack("Solar Tracker", 1))
                    node?.element?.needPublish()
                }
                // A unit substation at the west end of the row, on the floor, facing south (its right block to the east),
                // a busway out of its front and a supply cable into its left.
                player.yRot = 180f
                if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack("800V Unit Substation", 1), player, level, x0 - 18, GROUND, wallZ + 7, 1))
                    Eln.logger.error("SMOKE could not place the unit substation")
                floor("800V Busway", x0 - 18, wallZ + 8)
                floor("3200V Supply Cable", x0 - 19, wallZ + 7)
                floor("800V Feeder Conduit", x0 - 16, wallZ + 7)
                player.yRot = yaw
                // The sub-main cabinets and a main board, hung on the north face of the second wall, facing north,
                // their cables along the wall: a feeder down onto the 200 V cabinet and two of its ways; a busway into
                // the main board and its feeder conduit out along the wall.
                fun onNorthWall(name: String, x: Int, y: Int) {
                    if (!Eln.sixNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x, y, wall2Z - 1, 2))
                        Eln.logger.error("SMOKE could not place {} on the wall's north face", name)
                }
                player.yRot = 0f
                for ((x, v) in listOf(x0 - 23 to "50V", x0 - 20 to "200V", x0 - 17 to "800V")) {
                    if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack("$v Sub-Main Cabinet", 1), player, level, x, GROUND, wall2Z - 1, 1))
                        Eln.logger.error("SMOKE could not place the {} sub-main cabinet on the wall", v)
                }
                onNorthWall("200V Supply Cable", x0 - 20, GROUND + 2)
                onNorthWall("200V Heavy Supply Cable", x0 - 19, GROUND)
                onNorthWall("200V Heavy Supply Cable", x0 - 21, GROUND)
                if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack("200V Main Distribution Board", 1), player, level, x0 - 11, GROUND, wall2Z - 1, 1))
                    Eln.logger.error("SMOKE could not place the main board on the wall")
                for (x in x0 - 10..x0 - 9) onNorthWall("200V Busway", x, GROUND)
                for (x in x0 - 14..x0 - 12) onNorthWall("200V Feeder Conduit", x, GROUND)
                player.yRot = yaw
                // A conduit run on the wall out of the bottom of the 200 V box: a bend, a straight length, an end.
                for (dx in 0..2) {
                    if (!Eln.sixNodeItem.placeBlockAt(Eln.findItemStack("200V Power Conduit", 1), player, level, wallX[1] + dx, GROUND, wallZ + 1, 3))
                        Eln.logger.error("SMOKE could not place a conduit on the wall")
                }
            }
        }
        later(20) { look(x0 - 10.5, GROUND - 0.12, wallZ + 4.5, 180f, 0f) }
        later(10) { shot("exp_breaker_boxes_wall") }
        // look() places the feet: the eyes are 1.62 above, level with the box.
        later(5) { look(wallX[1] + 0.5, GROUND - 0.12, wallZ + 2.3, 180f, 0f) }
        later(10) { shot("exp_breaker_box_wall_200v") }
        later(5) {
            val entity = mc.level?.getBlockEntity(BlockPos(wallX[1], GROUND + 1, wallZ + 1)) as? mods.eln.node.six.SixNodeEntity
            val render = entity?.elementRenderList?.get(Direction.ZN.int) as? mods.eln.sixnode.breakerbox.BreakerBoxRender
            if (render != null) mc.setScreen(mods.eln.sixnode.breakerbox.BreakerBoxGui(render))
            else Eln.logger.error("SMOKE no breaker box render on the wall")
        }
        later(30) { mc.setScreen(null) }
        later(30) { shot("exp_breaker_box_wall_200v_open") }
        later(5) { look(wallX[1] + 1.5, GROUND - 0.9, wallZ + 2.6, 180f, 10f) }
        later(10) { shot("exp_power_conduit_wall") }
        later(5) { look(x0 - 11.5, GROUND + 1.2, wallZ + 6.8, 180f, 40f) }
        later(10) { shot("exp_busways") }
        later(5) { look(x0 - 4.5, GROUND + 0.6, wallZ + 4.4, 180f, 45f) }
        later(10) { shot("exp_feeder_crossover") }
        later(5) { look(x0 - 16.0, GROUND - 0.12, wallZ + 3.0, 180f, 0f) }
        later(10) { shot("exp_sub_main_boards") }
        later(5) { look(x0 - 19.5, GROUND + 0.2, wall2Z - 5.5, 0f, 5f) }
        later(10) { shot("exp_sub_main_cabinets") }
        later(5) { look(x0 - 11.5, GROUND + 0.2, wall2Z - 5.0, 0f, 5f) }
        later(10) { shot("exp_main_board_conduit") }
        later(5) { look(x0 - 17.0, GROUND + 0.4, wallZ + 10.5, 180f, 10f) }
        later(10) { shot("exp_unit_substation") }
        // In the morning, the sun in the east: from the south, low down, all three should face east.
        later(5) { onServer { level, _ -> level.setDayTime(2000) } }
        later(5) { look(x0 - 11.5, GROUND + 0.5, wallZ + 17.5, 180f, 8f) }
        later(60) { shot("exp_solar_panels_turned") }
        later(5) { onServer { level, _ -> level.setDayTime(6000) } }
        // The second wall, four parts a shot, from eye level in front of it.
        for (g in 0 until 3) {
            val mid = (wall2X[4 * g] + wall2X[4 * g + 3]) / 2.0 + 0.5
            later(10) { look(mid, GROUND - 0.12, wall2Z + 5.2, 180f, 0f) }
            later(15) { shot("exp_wall_parts_$g") }
        }
        // The lead-acid battery vented: glowing red and smoking.
        later(5) {
            onServer { _, _ ->
                for (n in NodeManager.instance!!.nodeList.filterIsInstance<TransparentNode>()) {
                    val b = n.element as? mods.eln.transparentnode.battery.BatteryElement ?: continue
                    if (n.coordinate.x == x0 && n.coordinate.z == z + 5) b.vent()
                }
            }
        }
        later(20) { look(x0 + 3.5, GROUND + 2.5, z + 1.5, 0f, 30f) }
        later(20) { shot("exp_batteries") }
        later(40) { look(x0 + 7.0, GROUND + 6.0, z + 2.0, 0f, 15f) }
        later { shot("exp_generators") }
        // Close up: the generator sets' and the containers' fronts, with their control panels and screens.
        later(20) { look(x0 + 4.5, GROUND + 0.4, z + 15.8, 0f, 10f) }
        later(20) { shot("exp_generator_sets_close") }
        later(20) { look(x0 + 12.5, GROUND + 0.4, z + 15.3, 0f, 10f) }
        later(20) { shot("exp_battery_containers_close") }
        // The pole devices from the ground, looking up: the recloser, the fuse cutout and the fault indicator.
        later(20) { look(x0 + 17.5, GROUND - 0.6, z + 16.2, 0f, -20f) }
        later(20) { shot("exp_pole_devices_close") }
        later(20) { look(x0 + 33.5, GROUND - 1.0, z + 15.3, 0f, 12f) }
        later(20) { shot("exp_string_combiner_close") }
        later(30) { look(x0 + 25.5, GROUND + 4.0, z + 1.0, 0f, 35f) }
        later(10) { shot("exp_substations") }
        later(30) { look(x0 + 14.0, GROUND + 4.0, z + 14.0, 0f, 30f) }
        later(20) { shot("exp_new_parts") }
        // Behind them, in a row of their own: the medium diesel set and the recombiner box.
        later(30) { look(x0 + 5.5, GROUND + 0.9, z + 24.3, 0f, 12f) }
        later(20) { shot("exp_medium_genset_recombiner") }
        later(30) { look(x0 + 31.0, GROUND + 3.0, z + 15.5, 0f, 25f) }
        later(20) { shot("exp_inverters") }
        // With a cable in hand: the ports light up in their colours.
        later(5) {
            onServer { _, player ->
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Eln.findItemStack("Low Voltage Cable", 1))
            }
        }
        later(30) { shot("exp_wiring_overlay") }
        later(5) {
            onServer { _, player -> player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY) }
        }
        later(30) { look(x0 + 22.0, GROUND + 9.0, z + 18.0, 0f, 35f) }
        later(30) { shot("exp_grid_chain") }
        later(5) { onServer { _, player -> mods.eln.item.GridMap.send(player) } }
        later(20) { shot("exp_grid_map") }
        later(5) { mc.setScreen(null) }
        // The energy exporter, placed facing each of the six ways (north, south, east, west, up, down): its copper
        // input to its front, its amber output behind. The one facing down hangs a block up.
        val ez = z + 40
        later(5) {
            onServer { level, player ->
                for (x in x0 - 3..x0 + 14) for (dz in -4..3) {
                    level.setBlock(BlockPos(x, GROUND - 1, ez + dz), Blocks.SMOOTH_STONE.defaultBlockState(), 2)
                    for (y in GROUND..GROUND + 3) level.setBlock(BlockPos(x, y, ez + dz), Blocks.AIR.defaultBlockState(), 2)
                }
                val block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("eln", "energy_converter"))
                val yaw = player.yRot
                val pitch = player.xRot
                for ((k, view) in listOf(0f to 0f, 180f to 0f, 90f to 0f, -90f to 0f, 0f to 90f, 0f to -90f).withIndex()) {
                    val pos = BlockPos(x0 + 2 * k, GROUND + (if (k == 5) 1 else 0), ez)
                    player.yRot = view.first
                    player.xRot = view.second
                    level.setBlock(pos, block.defaultBlockState(), 3)
                    block.setPlacedBy(level, pos, level.getBlockState(pos), player, net.minecraft.world.item.ItemStack(block))
                }
                player.yRot = yaw
                player.xRot = pitch
            }
        }
        later(30) { look(x0 + 5.5, GROUND + 2.2, ez - 3.5, 0f, 25f) }
        later(20) { shot("exp_energy_exporter_facings") }
        later(10) { look(x0 + 5.5, GROUND + 2.2, ez + 3.5, 180f, 25f) }
        later(20) { shot("exp_energy_exporter_facings_back") }
        later(10) { look(x0 + 1.4, GROUND + 1.0, ez - 1.1, 35f, 25f) }
        later(20) { shot("exp_energy_exporter_close") }
        // The thermal camera, with one battery hot and one warm.
        later(10) {
            mc.options.hideGui = false
            onServer { _, player ->
                player.inventory.selected = 0
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Eln.findItemStack("Thermal Camera", 1))
                player.connection.send(net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0))
            }
            look(x0 + 3.5, GROUND + 2.5, z + 1.5, 0f, 30f)
        }
        for (i in 0 until 30) {
            later(2) {
                onServer { _, _ ->
                    for (n in NodeManager.instance!!.nodeList.filterIsInstance<TransparentNode>()) {
                        val b = n.element as? mods.eln.transparentnode.battery.BatteryElement ?: continue
                        if (n.coordinate.x == x0 && n.coordinate.z == z + 5) b.thermalLoad.temperatureCelsius = 45.0
                        if (n.coordinate.x == x0 + 2 && n.coordinate.z == z + 5) b.thermalLoad.temperatureCelsius = 15.0
                    }
                }
            }
        }
        later { shot("exp_thermal_camera") }
        later(10) { look(x0 + 8.0, GROUND + 3.5, z - 3.5, 0f, 40f) }
        later(40) { shot("exp_thermal_camera_switchgear") }
        // The guidebook, when GuideME is there; reflection keeps this class loading without it.
        for (page in listOf("index", "grid", "breaker-boxes", "items-power", "items-signals", "examples", "example-steam-turbine")) {
            later(10) {
                try {
                    val rl = net.minecraft.resources.ResourceLocation::class.java
                    val anchor = Class.forName("guideme.PageAnchor").getMethod("page", rl)
                        .invoke(null, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("eln", "$page.md"))
                    Class.forName("guideme.GuidesCommon")
                        .getMethod("openGuide", net.minecraft.world.entity.player.Player::class.java, rl, anchor.javaClass)
                        .invoke(null, mc.player, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("eln", "guide"), anchor)
                } catch (e: Exception) {
                    Eln.logger.error("SMOKE could not open the guide: {}", e.toString())
                }
            }
            later(30) { shot("guide_" + page.replace('-', '_')) }
        }
        later(5) { mc.setScreen(null) }
        later(5) {
            mc.options.hideGui = true
            for ((name, pos) in showcase) gui("six", name, pos, Direction.YN)
            gui("transparent", "Distribution Substation", BlockPos(x0 + 22, GROUND, z + 6), Direction.YP)
            later(10) { mc.stop() }
        }
    }

    private fun buildShowcase(level: ServerLevel, player: ServerPlayer, parts: List<String>, x0: Int, z: Int) {
        for (x in x0 - 4..x0 + 48) for (dz in -6..40) {
            level.setBlock(BlockPos(x, GROUND - 1, z + dz), Blocks.SMOOTH_STONE.defaultBlockState(), 2)
        }
        fun six(name: String, x: Int, zz: Int): SixNode? {
            if (!Eln.sixNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x, GROUND, zz, 1)) {
                Eln.logger.error("SMOKE could not place {}", name)
                return null
            }
            return NodeManager.instance!!.nodeList.filterIsInstance<SixNode>()
                .first { it.coordinate.x == x && it.coordinate.y == GROUND && it.coordinate.z == zz }
        }
        fun source(x: Int, zz: Int, voltage: Double) =
            (six("Electrical Source", x, zz)?.getElement(Direction.YN) as? mods.eln.sixnode.electricalsource.ElectricalSourceElement)
                ?.also { it.voltageSource.setVoltage(voltage) }
        val east = Direction.YN.getLRDUGoingTo(Direction.XP)!!
        for ((k, name) in parts.withIndex()) {
            val x = x0 + k * 4
            val node = six(name, x, z) ?: continue
            val element = node.getElement(Direction.YN)!!
            element.front = east
            showcase.add(name to BlockPos(x, GROUND, z))
            if (element is mods.eln.sixnode.protection.SwitchgearElement) {
                element.inventory.setInventorySlotContents(0, Eln.findItemStack("Low Voltage Cable", 1))
                element.inventory.markDirty()
                element.inventoryChanged()
            }
            when (element) {
                is mods.eln.sixnode.protection.OvercurrentRelayElement -> {
                    source(x + 1, z, 50.0)
                    six("Low Voltage Cable", x - 1, z)
                    element.logic.close()
                }
                is mods.eln.sixnode.panelmeter.PanelMeterElement -> {
                    // 160 V on the 200 V range: the needle at four fifths.
                    if (name == "Panel Voltmeter") source(x + 1, z, 160.0)
                }
                is mods.eln.sixnode.protection.TransferSwitchElement -> {
                    // The load is east, the mains west and the backup to the left.
                    six("Low Voltage Cable", x + 1, z)
                    source(x - 1, z, 50.0)
                    val b = BlockPos(x, GROUND, z).relative(Direction.YN.applyLRDU(east.left()).toForge())
                    source(b.x, b.z, 50.0)
                }
                is mods.eln.sixnode.breakerbox.BreakerBoxElement -> {
                    source(x + 1, z, 50.0)
                    val conduit = when {
                        name.startsWith("800V") -> "800V Power Conduit"
                        name.startsWith("50V") -> "50V Power Conduit"
                        else -> "200V Power Conduit"
                    }
                    val near = six(conduit, x - 1, z)?.getElement(Direction.YN) as? mods.eln.sixnode.electricalcable.PowerConduitElement
                    val far = six(conduit, x - 2, z)?.getElement(Direction.YN) as? mods.eln.sixnode.electricalcable.PowerConduitElement
                    // Cables off the sides of the conduit, on the red, blue and yellow lines picked in its screen.
                    val south = Direction.YN.getLRDUGoingTo(Direction.ZP)!!.toInt()
                    val north = Direction.YN.getLRDUGoingTo(Direction.ZN)!!.toInt()
                    far?.sideLine?.set(south, 1)
                    far?.sideLine?.set(north, 5)
                    near?.sideLine?.set(south, 3)
                    for (at in listOf(Pair(x - 2, z + 1), Pair(x - 2, z - 1), Pair(x - 1, z + 1))) six("Medium Voltage Cable", at.first, at.second)
                    near?.sixNode?.reconnect()
                    far?.sixNode?.reconnect()
                    element.toggle(5)
                    element.toggle(3)
                    element.logic.state[3] = mods.eln.sixnode.breakerbox.BreakerBoxLogic.State.TRIPPED
                }
                is mods.eln.sixnode.mppt.MpptControllerElement -> {
                    source(x + 1, z, 100.0)
                    source(x - 1, z, 50.0)
                }
                is mods.eln.sixnode.oscilloscope.OscilloscopeElement -> {
                    source(x + 1, z, 30.0)?.let { scopeSources.add(it) }
                    source(x - 1, z, 10.0)?.let { scopeSources.add(it) }
                }
            }
            node.reconnect()
        }
        // The SCADA monitor shows the other parts.
        val parts2 = NodeManager.instance!!.nodeList.filterIsInstance<SixNode>()
            .filter { it.coordinate.y == GROUND && it.coordinate.z == z && it.coordinate.x in x0..x0 + 40 }
        val monitor = parts2.firstNotNullOfOrNull { it.getElement(Direction.YN) as? mods.eln.sixnode.scada.ScadaMonitorElement }
        monitor?.addDevices(parts2.mapNotNull { n ->
            n.getElement(Direction.YN)?.takeIf { it !is mods.eln.sixnode.scada.ScadaMonitorElement }?.let { mods.eln.sixnode.scada.DeviceRef.of(it) }
        })
        val batteries = listOf("Lead-Acid Battery", "Nickel-Cadmium Battery", "Lithium-Ion Battery", "LiFePO4 Battery")
        for ((k, name) in batteries.withIndex()) {
            if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x0 + k * 2, GROUND, z + 5, 1)) {
                Eln.logger.error("SMOKE could not place {}", name)
            }
        }
        for ((x, name) in listOf(x0 + 22 to "Distribution Substation", x0 + 28 to "Step-Up Substation")) {
            if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x, GROUND, z + 6, 1)) {
                Eln.logger.error("SMOKE could not place {}", name)
            }
        }
        // The new machines and poles, in a row.
        for ((x, name) in listOf(x0 + 2 to "Small Diesel Generator", x0 + 6 to "Large Diesel Generator", x0 + 10 to "Battery Container",
            x0 + 16 to "Recloser Pole", x0 + 19 to "Fuse Cutout Pole")) {
            if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x, GROUND, z + 20, 1)) {
                Eln.logger.error("SMOKE could not place {}", name)
            }
        }
        if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack("Medium Diesel Generator", 1), player, level, x0 + 2, GROUND, z + 28, 1)) {
            Eln.logger.error("SMOKE could not place {}", "Medium Diesel Generator")
        }
        if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack("Recombiner Box", 1), player, level, x0 + 7, GROUND, z + 28, 1)) {
            Eln.logger.error("SMOKE could not place {}", "Recombiner Box")
        }
        if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack("Fault Indicator Pole", 1), player, level, x0 + 16, GROUND, z + 24, 1)) {
            Eln.logger.error("SMOKE could not place {}", "Fault Indicator Pole")
        }
        if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack("String Combiner Box", 1), player, level, x0 + 33, GROUND, z + 17, 1)) {
            Eln.logger.error("SMOKE could not place {}", "String Combiner Box")
        } else {
            // String 3 off: its handle down and its lamp dark, the others up and lit.
            val combiner = NodeManager.instance!!.nodeList.filterIsInstance<TransparentNode>()
                .firstOrNull { it.coordinate.x == x0 + 33 && it.coordinate.y == GROUND && it.coordinate.z == z + 17 }
                ?.element as? mods.eln.transparentnode.combiner.StringCombinerElement
            combiner?.closed?.set(2, false)
            combiner?.needPublish()
        }
        for ((x, name) in listOf(x0 + 29 to "200V Hybrid Inverter", x0 + 31 to "800V Hybrid Inverter", x0 + 33 to "Central Solar Inverter")) {
            if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x, GROUND, z + 20, 1)) {
                Eln.logger.error("SMOKE could not place {}", name)
            }
        }
        // The wall hybrid inverters, on a wall behind them (front 1 faces -x, so the wall is at +x).
        for (dz in 0..4) for (y in 0..2) level.setBlockAndUpdate(net.minecraft.core.BlockPos(x0 + 36, GROUND + y, z + 19 + dz),
            net.minecraft.world.level.block.Blocks.BRICKS.defaultBlockState())
        for ((dz, name) in listOf(0 to "200V Wall Hybrid Inverter", 3 to "800V Wall Hybrid Inverter")) {
            if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x0 + 35, GROUND, z + 20 + dz, 1)) {
                Eln.logger.error("SMOKE could not place {}", name)
            }
        }
        // The other containers beside the first one, to show their colours.
        for ((dx, name) in listOf(1 to "Lead-Acid Battery Container", 2 to "Nickel-Cadmium Battery Container",
            3 to "Lithium-Ion Battery Container")) {
            if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x0 + 10 + dx, GROUND, z + 20, 1)) {
                Eln.logger.error("SMOKE could not place {}", name)
            }
        }
        for ((x, name) in listOf(x0 + 22 to "High Voltage Sign", x0 + 23 to "Arc Flash Sign", x0 + 24 to "Authorized Personnel Only Sign",
            x0 + 25 to "Lockout Sign", x0 + 27 to "200V Grid-Tie Solar Inverter")) {
            six(name, x, z + 20)?.getElement(Direction.YN)?.front = east
        }
        // A grid: step-up substation, a transmission tower, a distribution substation, a recloser and a cutout pole.
        val chain = listOf(x0 + 2 to "Step-Up Substation", x0 + 12 to "Transmission Tower", x0 + 22 to "Distribution Substation",
            x0 + 32 to "Recloser Pole", x0 + 40 to "Fuse Cutout Pole")
        val grid = ArrayList<mods.eln.gridnode.GridElement>()
        for ((x, name) in chain) {
            if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x, GROUND, z + 32, 1)) {
                Eln.logger.error("SMOKE could not place {}", name)
                continue
            }
            (NodeManager.instance!!.nodeList.filterIsInstance<TransparentNode>()
                .firstOrNull { it.coordinate.x == x && it.coordinate.y == GROUND && it.coordinate.z == z + 32 }?.element as? mods.eln.gridnode.GridElement)
                ?.let { grid.add(it) }
        }
        for (i in 0 until grid.size - 1) {
            val sides = mods.eln.gridnode.GridElement.chooseSides(grid[i], Direction.YP, grid[i + 1], Direction.YP) ?: continue
            try {
                mods.eln.gridnode.GridLink.addLink(grid[i], grid[i + 1], sides.first, sides.second, Eln.instance.highVoltageCableDescriptor, 10)
            } catch (e: Exception) {
                Eln.logger.error("SMOKE could not link {}", e.toString())
            }
        }
        for ((x, name) in listOf(x0 + 2 to "Monocrystalline Solar Panel", x0 + 12 to "Permanent-Magnet Wind Turbine")) {
            if (!Eln.transparentNodeItem.placeBlockAt(Eln.findItemStack(name, 1), player, level, x, GROUND, z + 12, 1)) {
                Eln.logger.error("SMOKE could not place {}", name)
            }
        }
    }

    /** Leaves the world, opens it again and compares the nodes. */
    private fun reload() {
        var before = emptyMap<String, Int>()
        var id = ""
        fun census() = NodeManager.instance!!.nodeList.groupingBy { it.javaClass.simpleName }.eachCount()
        later(20) {
            before = census()
            id = mc.singleplayerServer!!.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).parent.fileName.toString()
            mc.level!!.disconnect()
            mc.disconnect()
            mc.setScreen(TitleScreen())
            mc.createWorldOpenFlows().openWorld(id) { Eln.logger.error("SMOKE could not reopen the world") }
            wait = 100
        }
        later(60) { look(20.0, GROUND + 5.0, 20.5, 0f, 40f) }
        later(10) {
            shot("reloaded")
            val after = census()
            if (after == before) Eln.logger.info("SMOKE nodes survived a reload: {}", after)
            else Eln.logger.error("SMOKE nodes changed over a reload: {} -> {}", before, after)
        }
        later {
            Eln.logger.info("SMOKE done")
            mc.stop()
        }
    }

    private var guiCount = 0

    private fun gui(kind: String, name: String, pos: BlockPos, side: Direction, look: (AbstractContainerScreen<*>) -> Unit = {}) {
        // Out of the client's loaded chunks (the player far away): there first, and a moment for the chunk to come.
        steps.add {
            wait = 4
            if (mc.level?.getBlockEntity(pos) == null) {
                onServer { level, player -> player.teleportTo(level, pos.x + 0.5, pos.y + 1.5, pos.z + 0.5, 0f, 60f) }
                wait = 40
            }
        }
        later(4) {
            // Opened only where the client has the block, as its screen is made from it.
            if (mc.level?.getBlockEntity(pos) == null) {
                Eln.logger.error("SMOKE the client has no {} at {} to open", name, pos)
                return@later
            }
            onServer { level, player ->
                val node = NodeManager.instance!!.nodeList.firstOrNull {
                    it.coordinate.x == pos.x && it.coordinate.y == pos.y && it.coordinate.z == pos.z
                }
                if (node != null && node.hasGui(side)) {
                    // Menus close when the player is out of reach.
                    player.teleportTo(level, pos.x + 0.5, pos.y + 1.5, pos.z + 0.5, 0f, 60f)
                    player.openGui(Eln.instance, GuiHandler.nodeBaseOpen + side.int, level, pos.x, pos.y, pos.z)
                }
            }
        }
        later(0) {
            val screen = mc.screen
            if (screen is GuiScreen || screen is GuiContainer) {
                guiCount++
                if (screen is AbstractContainerScreen<*>) look(screen)
                shot("gui_${kind}_" + name.lowercase().replace(Regex("[^a-z0-9]+"), "_"))
                screen.onClose()
            } else if (screen != null) {
                Eln.logger.error("SMOKE unexpected screen {} for {}", screen, name)
            }
        }
    }

    private fun placeAll(level: ServerLevel, player: ServerPlayer) {
        for (x in -2..45) for (z in -2..60) level.setBlock(BlockPos(x, GROUND - 1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2)
        var n = 0
        for ((id, descriptor) in Eln.sixNodeItem.subItemList.toSortedMap()) {
            // A battery addon now, not a part.
            if (descriptor is mods.eln.sixnode.protection.BatteryManagementDescriptor) continue
            val pos = BlockPos(n % 20 * 2, GROUND, n / 20 * 3)
            n++
            var ok = Eln.sixNodeItem.placeBlockAt(descriptor.newItemStack(1), player, level, pos.x, pos.y, pos.z, 1)
            if (!ok) {
                level.setBlock(pos.south(), Blocks.OAK_LOG.defaultBlockState(), 3)
                ok = Eln.sixNodeItem.placeBlockAt(descriptor.newItemStack(1), player, level, pos.x, pos.y, pos.z, 2)
            }
            if (!ok) {
                level.setBlock(pos.above(), Blocks.SMOOTH_STONE.defaultBlockState(), 3)
                ok = Eln.sixNodeItem.placeBlockAt(descriptor.newItemStack(1), player, level, pos.x, pos.y, pos.z, 0)
            }
            if (!ok) {
                Eln.logger.error("SMOKE could not place {} {}", id, descriptor.name)
                continue
            }
            val node = NodeManager.instance!!.nodeList.filterIsInstance<SixNode>()
                .first { it.coordinate.x == pos.x && it.coordinate.y == pos.y && it.coordinate.z == pos.z }
            val side = Direction.values().first { node.getSideEnable(it) }
            sixPositions.add(Triple(descriptor.name, pos, side))
        }
        n = 0
        for (x in 100..200) for (z in -5..150) level.setBlock(BlockPos(x, GROUND - 1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2)
        for ((id, descriptor) in Eln.transparentNodeItem.subItemList.toSortedMap()) {
            val pos = BlockPos(110 + n % 10 * 9, GROUND, n / 10 * 14)
            n++
            if (descriptor.mustHaveCeiling()) level.setBlock(pos.above(), Blocks.SMOOTH_STONE.defaultBlockState(), 3)
            if (descriptor.mustHaveWall() || descriptor.mustHaveWallFrontInverse()) {
                level.setBlock(pos.south(), Blocks.SMOOTH_STONE.defaultBlockState(), 3)
                level.setBlock(pos.north(), Blocks.SMOOTH_STONE.defaultBlockState(), 3)
            }
            if (!Eln.transparentNodeItem.placeBlockAt(descriptor.newItemStack(1), player, level, pos.x, pos.y, pos.z, 1)) {
                Eln.logger.error("SMOKE could not place {} {}", id, descriptor.name)
                continue
            }
            val node = NodeManager.instance!!.nodeList.filterIsInstance<TransparentNode>().last { it.elementId == id }
            transparentPositions.add(descriptor.name to BlockPos(node.coordinate.x, node.coordinate.y, node.coordinate.z))
        }
        Eln.logger.info("SMOKE placed {} six nodes, {} transparent nodes", sixPositions.size, transparentPositions.size)
    }
}

/** Tooltips and all the ways to draw each item. */
private class PlainItemScreen : GuiScreen() {
    private var done = false

    override fun drawScreen(x: Int, y: Int, partialTick: Float) {
        if (done) return
        done = true
        val g = mods.eln.compat.client.GL11.guiGraphics ?: return
        val mc = Minecraft.getInstance()
        var failures = 0
        var count = 0
        for (item in net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            val id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item)
            if (id.namespace != Eln.MODID) continue
            count++
            val stack = net.minecraft.world.item.ItemStack(item)
            try {
                for (flag in listOf(net.minecraft.world.item.TooltipFlag.NORMAL, net.minecraft.world.item.TooltipFlag.ADVANCED)) {
                    stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, flag)
                }
                for (context in net.minecraft.world.item.ItemDisplayContext.entries) {
                    g.pose().pushPose()
                    mc.itemRenderer.renderStatic(
                        stack, context, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, g.pose(), g.bufferSource(), mc.level, 0
                    )
                    g.pose().popPose()
                }
                g.flush()
            } catch (e: Throwable) {
                failures++
                Eln.logger.error("SMOKE plain item {}", id, e)
            }
        }
        Eln.logger.info("SMOKE {} plain items, {} failures", count, failures)
    }
}

private class TooltipScreen(private val stack: net.minecraft.world.item.ItemStack) : GuiScreen() {
    override fun drawScreen(x: Int, y: Int, partialTick: Float) {
        drawDefaultBackground()
        val g = mods.eln.compat.client.GL11.guiGraphics ?: return
        g.renderItem(stack, 10, 10)
        g.renderTooltip(Minecraft.getInstance().font, stack, 30, 30)
    }
}

/** All icons of a creative tab at once. */
private class IconScreen(private val tab: GenericCreativeTab) : GuiScreen() {
    private val stacks by lazy { ArrayList<net.minecraft.world.item.ItemStack>().also { mods.eln.generic.CreativeTabPopulator.addEntries(tab, it) } }

    override fun drawScreen(x: Int, y: Int, partialTick: Float) {
        drawDefaultBackground()
        val g = mods.eln.compat.client.GL11.guiGraphics ?: return
        for ((i, stack) in stacks.withIndex()) {
            g.renderItem(stack, 6 + i % 22 * 18, 6 + i / 22 * 18)
        }
    }
}
