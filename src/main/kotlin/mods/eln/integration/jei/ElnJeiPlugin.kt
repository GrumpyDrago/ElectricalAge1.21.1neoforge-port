package mods.eln.integration.jei

import mezz.jei.api.IModPlugin
import mezz.jei.api.JeiPlugin
import mezz.jei.api.constants.RecipeTypes
import mezz.jei.api.constants.VanillaTypes
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.builder.IRecipeSlotBuilder
import mezz.jei.api.gui.handlers.IGuiClickableArea
import mezz.jei.api.gui.handlers.IGuiContainerHandler
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder
import mezz.jei.api.helpers.IGuiHelper
import mezz.jei.api.recipe.IFocusGroup
import mezz.jei.api.recipe.RecipeIngredientRole
import mezz.jei.api.recipe.RecipeType
import mezz.jei.api.recipe.category.AbstractRecipeCategory
import mezz.jei.api.registration.IGuiHandlerRegistration
import mezz.jei.api.registration.IRecipeCatalystRegistration
import mezz.jei.api.registration.IRecipeCategoryRegistration
import mezz.jei.api.registration.IRecipeRegistration
import mezz.jei.api.runtime.IJeiRuntime
import mods.eln.Eln
import mods.eln.craft.MachineKind
import mods.eln.craft.MachineRecipe
import mods.eln.craft.MachineRecipes
import mods.eln.i18n.I18N.tr
import mods.eln.integration.CraftableItems
import mods.eln.misc.Utils
import mods.eln.transparentnode.eggincubator.EggIncubatorDescriptor
import mods.eln.transparentnode.electricalfurnace.ElectricalFurnaceDescriptor
import mods.eln.transparentnode.electricalfurnace.ElectricalFurnaceGuiDraw
import mods.eln.transparentnode.electricalmachine.ElectricalMachineGuiDraw
import mods.eln.transparentnode.heatfurnace.HeatFurnaceDescriptor
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import kotlin.math.max

/** Shows in JEI what the machines can do. JEI starts anew, and asks again, whenever the recipes change. */
@JeiPlugin
class ElnJeiPlugin : IModPlugin {
    private var categories = emptyList<MachineCategory>()

    override fun getPluginUid(): ResourceLocation = ResourceLocation.fromNamespaceAndPath(Eln.MODID, "jei")

    /** JEI lists what is in the creative tabs, but older cables, relays and the like can be made without being there. */
    override fun onRuntimeAvailable(jeiRuntime: IJeiRuntime) {
        val level = Minecraft.getInstance().level ?: return
        val items = jeiRuntime.ingredientManager
        val more = CraftableItems.notIn(items.allItemStacks, level.recipeManager, level.registryAccess())
        if (more.isNotEmpty()) items.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, more)
        Eln.logger.info("Listing {} more items in JEI: {}", more.size, more.joinToString { it.hoverName.string })
    }

    override fun registerCategories(registration: IRecipeCategoryRegistration) {
        val helper = registration.jeiHelpers.guiHelper
        categories = MachineRecipes.all().filter { it.machines.isNotEmpty() }.map { MachineCategory(it, helper) }
        categories.forEach { registration.addRecipeCategories(it) }
    }

    override fun registerRecipes(registration: IRecipeRegistration) {
        for (category in categories) registration.addRecipes(category.recipeType, category.kind.recipes)
        Eln.logger.info("Showing {} machine recipes in JEI", categories.sumOf { it.kind.recipes.size })
        registration.addItemStackInfo(
            machines { it is EggIncubatorDescriptor },
            Component.literal(tr("Hatches eggs. The chicks come out on their own."))
        )
        // How the tools and machines of the expansion are used, which their recipes do not tell.
        for ((names, text) in listOf(
            listOf("Label Gun") to tr("Use it in the air to type a label, then on any part or machine to print it on, for a sheet of paper. An empty label takes one off."),
            listOf("Cable Router") to tr("Use it on a block, then on another: it lays cable the shortest way along floors and walls. Sneak and use it in the air to take the last run back."),
            listOf("Cable Spool") to tr("Holds 256 m of one cable. Click cable onto it to wind it on, right-click it onto an empty slot to take a stack off, and use it to lay its cable. Cable of its kind you pick up winds back on."),
            listOf("Wire Cutter") to tr("Use it on two towers, poles or substations to cut the line between them; sneaking, on one to cut all its lines. The cable comes back."),
            listOf("Grid Map") to tr("Use it to see the grid within 512 blocks from above, and what has tripped."),
            listOf("LiFePO4 Cell Pack", "Lead-Acid Cell Pack", "Nickel-Cadmium Cell Pack", "Lithium-Ion Cell Pack",
                "Capacity Oriented LiFePO4 Cell Pack", "Current Oriented LiFePO4 Cell Pack", "Life Oriented LiFePO4 Cell Pack")
                to tr("Nine batteries make a cell pack, and three cell packs a battery container. A cell pack cannot be placed."),
            listOf("200V Hybrid Inverter", "800V Hybrid Inverter") to tr("Two blocks high. Front: loads. Back: grid. Left: solar panels. Right: battery. Runs the loads through an outage."),
            listOf("200V Wall Hybrid Inverter", "800V Wall Hybrid Inverter") to tr("Hangs on a wall. Battery at the front of its bottom block, grid on top, panels at the left and loads at the right of its top block."),
            listOf("Recombiner Box") to tr("Two blocks wide. Four string combiner boxes in (the left and back of its left block, the back and right of its right block), out on a busway at the front of its left block. For a central solar inverter's input."),
            listOf("String Combiner Box") to tr("Three strings of panels in (left, back, right), one cable out (front), a breaker each."),
            listOf("50V Power Conduit", "200V Power Conduit", "800V Power Conduit") to tr("Eight lines in one pipe, from a breaker box. Open it to pick the line each side joins a machine or a cable on."),
            listOf("Small Diesel Generator", "Medium Diesel Generator", "Large Diesel Generator") to tr("Burns diesel, gasoline or gas from buckets or pipes; coal only in an emergency. Start it from its screen, a signal, SCADA or a computer."),
            listOf("Panel Voltmeter", "Panel Ammeter") to tr("Analogue meters for walls. Use one with an empty hand to change its range."),
        )) {
            val stacks = names.mapNotNull { Eln.findItemStack(it, 1).takeIf { s -> !s.isEmpty } }
            if (stacks.isNotEmpty()) registration.addItemStackInfo(stacks, Component.literal(text))
        }
    }

    override fun registerRecipeCatalysts(registration: IRecipeCatalystRegistration) {
        for (category in categories) for (machine in category.kind.machines) registration.addRecipeCatalyst(machine, category.recipeType)
        for (machine in machines { it is ElectricalFurnaceDescriptor }) registration.addRecipeCatalyst(machine, RecipeTypes.SMELTING)
        for (machine in machines { it is HeatFurnaceDescriptor }) registration.addRecipeCatalyst(machine, RecipeTypes.FUELING)
    }

    /** The progress arrows of the machines lead to their recipes. */
    override fun registerGuiHandlers(registration: IGuiHandlerRegistration) {
        registration.addGuiContainerHandler(ElectricalMachineGuiDraw::class.java, object : IGuiContainerHandler<ElectricalMachineGuiDraw> {
            override fun getGuiClickableAreas(screen: ElectricalMachineGuiDraw, mouseX: Double, mouseY: Double): Collection<IGuiClickableArea> {
                val category = categories.firstOrNull { it.kind.list != null && it.kind.list === screen.recipes } ?: return emptyList()
                return listOf(IGuiClickableArea.createBasic(67, 11, 22, 16, category.recipeType))
            }
        })
        registration.addRecipeClickArea(ElectricalFurnaceGuiDraw::class.java, 40, 57, 22, 16, RecipeTypes.SMELTING)
    }

    private fun machines(which: (Any) -> Boolean): List<ItemStack> =
        Eln.transparentNodeItem.subItemList.toSortedMap().values.filter(which).map { it.newItemStack(1) }
}

class MachineCategory(val kind: MachineKind, helper: IGuiHelper) : AbstractRecipeCategory<MachineRecipe>(
    RecipeType.create(Eln.MODID, kind.id, MachineRecipe::class.java),
    Component.literal(kind.title), helper.createDrawableItemStack(kind.machines[0]), width(kind), height(kind)
) {
    override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: MachineRecipe, focuses: IFocusGroup) {
        val left = left(recipe)
        val needed = recipe.inputs.map { RecipeIngredientRole.INPUT to it } + recipe.tools.map { RecipeIngredientRole.CATALYST to it }
        needed.forEachIndexed { i, (role, choice) ->
            val slot: IRecipeSlotBuilder = builder.addSlot(role, left + i * SLOT + 1, 1).setStandardSlotBackground().addItemStacks(choice)
            if (role == RecipeIngredientRole.CATALYST) {
                slot.addRichTooltipCallback { _, tooltip -> tooltip.add(Component.literal(tr("Not used up"))) }
            }
        }
        val x = left + needed.size * SLOT + ARROW
        recipe.outputs.forEachIndexed { i, stack ->
            builder.addOutputSlot(x + i * SLOT + 1, 1).setStandardSlotBackground().addItemStack(stack)
        }
    }

    override fun createRecipeExtras(builder: IRecipeExtrasBuilder, recipe: MachineRecipe, focuses: IFocusGroup) {
        builder.addRecipeArrow(left(recipe) + (recipe.inputs.size + recipe.tools.size) * SLOT + (ARROW - 24) / 2, 1)
        val text = text(recipe)
        if (text.isNotEmpty()) {
            builder.addText(Component.literal(text), width, 10).setPosition(0, height - 10).alignHorizontalCenter().setColor(0xFF808080.toInt())
        }
    }

    private fun left(recipe: MachineRecipe) = (width - slots(recipe) * SLOT - ARROW) / 2

    companion object {
        private const val SLOT = 18
        private const val ARROW = 32
        private const val MIN_WIDTH = 110

        private fun slots(recipe: MachineRecipe) = recipe.inputs.size + recipe.tools.size + recipe.outputs.size

        private fun text(recipe: MachineRecipe): String = listOfNotNull(
            if (recipe.energy > 0) tr("Energy: %1$", Utils.plotEnergy(recipe.energy).trim()) else null,
            if (recipe.chance < 1) tr("Success: %1$", Utils.plotPercent("", recipe.chance).trim()) else null
        ).joinToString("   ")

        private fun height(kind: MachineKind) = if (kind.recipes.any { text(it).isNotEmpty() }) SLOT + 12 else SLOT

        private fun width(kind: MachineKind): Int {
            val font = Minecraft.getInstance().font
            return kind.recipes.maxOfOrNull { max(slots(it) * SLOT + ARROW, font.width(text(it)) + 4) }?.coerceAtLeast(MIN_WIDTH) ?: MIN_WIDTH
        }
    }
}
