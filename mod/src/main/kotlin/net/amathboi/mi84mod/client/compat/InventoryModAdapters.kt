package net.amathboi.mi84mod.client.compat

import java.lang.reflect.Method
//? if <=1.20.1
//import java.util.Optional
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.renderer.Rect2i
import net.minecraft.world.entity.player.Player

/*
 * Each adapter looks up members of its mod by name when it is made. With a version that has different
 * ones that fails once, before anything is shown, and InventoryModBridge leaves the mod alone.
 */

private fun method(className: String, name: String, vararg parameters: Class<*>): Method =
    Class.forName(className).getMethod(name, *parameters)

private fun Rect2i.toGuiRect() = GuiRect(x, y, x + width, y + height)

/** Its sort, settings and profile buttons, wherever the player put them. */
internal class InventoryProfilesNextControls : InventoryModControls {
    private val handler = Class.forName(HANDLER).getField("INSTANCE").get(null)
    //? if >1.20.1 {
    private val visibleBounds = method(HANDLER, "getWidgetPoints")
    //?} else {
    /*// Its versions for 1.20.1 do not list them: they are the innermost visible widgets of its groups, which are private.
    private val groups = Class.forName(HANDLER).getDeclaredField("currentWidgets").apply { isAccessible = true }
    private val children = method(WIDGET, "getChildren")
    private val visible = method(WIDGET, "getVisible")
    private val absoluteBounds = method(WIDGET, "getAbsoluteBounds")
    *///?}
    private val edges = listOf("getLeft", "getTop", "getRight", "getBottom").map { method(RECTANGLE, it) }

    override fun shown(screen: AbstractContainerScreen<*>, container: GuiRect): List<GuiRect> =
        //? if >1.20.1 {
        (visibleBounds.invoke(handler) as Collection<*>).map { bounds ->
        //?} else {
        /*(groups.get(handler) as List<*>?).orEmpty().flatMap(::innermostVisible).map(absoluteBounds::invoke).map { bounds ->
        *///?}
            val (left, top, right, bottom) = edges.map { it.invoke(bounds) as Int }
            GuiRect(left, top, right, bottom)
        }

    //? if <=1.20.1 {
    /*private fun innermostVisible(group: Any?): List<Any?> =
        (children.invoke(group) as List<*>).filter { visible.invoke(it) as Boolean }.flatMap { child -> innermostVisible(child).ifEmpty { listOf(child) } }

    *///?}
    private companion object {
        const val HANDLER = "org.anti_ad.mc.ipnext.gui.inject.ContainerScreenEventHandler"
        const val RECTANGLE = "org.anti_ad.mc.common.math2d.Rectangle"
        //? if <=1.20.1
        //const val WIDGET = "org.anti_ad.mc.common.gui.widgets.Widget"
    }
}

/** The tabs of the page it shows, and the buttons that turn the page. */
internal class InventoryTabsControls : InventoryModControls {
    private val manager = Class.forName(MANAGER)
    private val currentScreen = manager.getField("currentScreen")
    private val hidden = method(MANAGER, "isHidden")
    private val tabs = manager.getField("tabs")
    private val positions = manager.getField("tabPositions")
    private val page = manager.getField("currentPage")
    private val lastPage = method(MANAGER, "getMaximumPage")
    private val tabArea = method(MANAGER, "getTabArea", Class.forName("folk.sisby.inventory_tabs.util.WidgetPosition"))
    private val pageButton = method(MANAGER, "getPageButton", Boolean::class.java)

    override fun shown(screen: AbstractContainerScreen<*>, container: GuiRect): List<GuiRect> {
        if (currentScreen.get(null) !== screen || hidden.invoke(null) as Boolean) return emptyList()
        val places = positions.get(null) as List<*>
        if (places.isEmpty()) return emptyList()
        val shownTabs = (tabs.get(null) as List<*>).size - page.getInt(null) * places.size
        val areas = places.take(shownTabs.coerceAtLeast(0)).map { tabArea.invoke(null, it) }
        val turning = if (lastPage.invoke(null) as Int > 0) listOf(true, false).map { pageButton.invoke(null, it) } else emptyList()
        return (areas + turning).map { (it as Rect2i).toGuiRect() }
    }

    private companion object {
        const val MANAGER = "folk.sisby.inventory_tabs.TabManager"
    }
}

/** The row of results it opens above the crafting result when a recipe has several. Its own button is inside the inventory. */
internal class PolymorphControls : InventoryModControls {
    //? if >1.20.1 {
    private val instance = method(WIDGETS, "getInstance")
    private val current = method(WIDGETS, "getCurrentWidget")
    private val outputs = method("$CLIENT.widgets.children.SelectionWidget", "getOutputWidgets")
    //?} else {
    /*private val current = method("com.illusivesoulworks.polymorph.client.recipe.RecipesWidget", "get")
    private val outputs = method("$CLIENT.widget.SelectionWidget", "getOutputWidgets")
    *///?}
    private val selection = method("$CLIENT.base.IRecipesWidget", "getSelectionWidget")

    override fun opening(screen: AbstractContainerScreen<*>, container: GuiRect): List<GuiRect> {
        //? if >1.20.1 {
        val widget = current.invoke(instance.invoke(null))
        //?} else {
        /*val widget = (current.invoke(null) as Optional<*>).orElse(null)
        *///?}
        val choices = widget?.let(selection::invoke)?.let(outputs::invoke) as List<*>?
        if (choices == null || choices.size < 2) return emptyList()
        return choices.map { choice ->
            with(choice as AbstractWidget) { GuiRect(x, y, x + width, y + height) }
        }
    }

    private companion object {
        const val CLIENT = "com.illusivesoulworks.polymorph.api.client"
        //? if >1.20.1
        const val WIDGETS = "$CLIENT.PolymorphWidgets"
    }
}

/**
 * Its slot groups: a slot under the pointer opens a row that can reach out of the inventory, and groups without a
 * place in the inventory stand in columns to its left.
 */
internal class TrinketsControls : InventoryModControls {
    private val group = Class.forName("dev.emi.trinkets.api.SlotGroup")
    private val groups = method("dev.emi.trinkets.api.TrinketsApi", "getPlayerSlots", Player::class.java)
    private val slotId = group.getMethod("getSlotId")
    private val screenType = Class.forName(SCREEN)
    private val groupArea = method(SCREEN, "trinkets\$getGroupRect", group)
    private val recipeBookOpen = method(SCREEN, "trinkets\$isRecipeBookOpen")
    private val handler = method(SCREEN, "trinkets\$getHandler")
    private val moreSlots = method("dev.emi.trinkets.TrinketPlayerScreenHandler", "trinkets\$getSlotWidth", group)

    override fun shown(screen: AbstractContainerScreen<*>, container: GuiRect): List<GuiRect> =
        visibleGroups(screen, container).filter { (_, area) -> area.left < container.left }.map { (_, area) ->
            GuiRect(area.left - FRAME, area.top - FRAME, area.right + FRAME, area.bottom + FRAME)
        }

    override fun opening(screen: AbstractContainerScreen<*>, container: GuiRect): List<GuiRect> = visibleGroups(screen, container).mapNotNull { (group, area) ->
        // A group on a vanilla slot has that slot as well.
        val slots = moreSlots.invoke(handler.invoke(screen), group) as Int + if (slotId.invoke(group) == -1) 0 else 1
        if (slots <= 1) return@mapNotNull null
        val left = area.left - (slots - 1) / 2 * SLOT - OPEN_MARGIN
        // Slots of the same type open up and down from the row: the whole height next to it is taken.
        GuiRect(left, container.top, left + slots * SLOT + 2 * OPEN_MARGIN, container.bottom)
    }

    /** The groups on [screen] with their closed slot. */
    private fun visibleGroups(screen: AbstractContainerScreen<*>, container: GuiRect): List<Pair<Any, GuiRect>> {
        if (!screenType.isInstance(screen) || (screen as? CreativeModeInventoryScreen)?.isInventoryOpen == false) return emptyList()
        val player = Minecraft.getInstance().player ?: return emptyList()
        return (groups.invoke(null, player) as Map<*, *>).values.filterNotNull().mapNotNull { group ->
            val area = groupArea.invoke(screen, group) as Rect2i?
            when {
                area == null || area.width <= 0 -> null
                area.x < 0 && recipeBookOpen.invoke(screen) as Boolean -> null
                else -> group to Rect2i(container.left + area.x, container.top + area.y, area.width, area.height).toGuiRect()
            }
        }
    }

    private companion object {
        const val SCREEN = "dev.emi.trinkets.TrinketScreen"
        const val SLOT = 18
        const val FRAME = 7
        const val OPEN_MARGIN = 5
    }
}
