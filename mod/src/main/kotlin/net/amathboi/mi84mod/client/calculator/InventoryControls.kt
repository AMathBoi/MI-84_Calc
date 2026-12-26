package net.amathboi.mi84mod.client.calculator

import java.util.Collections
import java.util.IdentityHashMap
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.amathboi.mi84mod.client.calculator.ui.ModControls
import net.amathboi.mi84mod.client.calculator.ui.ScreenWidgetArea
import net.amathboi.mi84mod.client.calculator.ui.ShownControls
import net.amathboi.mi84mod.client.compat.InventoryMods
import net.amathboi.mi84mod.client.platform.ClientHooks
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.events.ContainerEventHandler
import net.minecraft.client.gui.components.events.GuiEventListener
import net.minecraft.client.gui.layouts.LayoutElement
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
//? if >=26.4 {
/*import net.minecraft.client.gui.components.tabs.TabNavigationBar
import net.minecraft.client.gui.components.inventory.SlotGroup
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent
*///?}

/** The controls other mods show on the open inventory: their widgets, and what [InventoryMods] draw themselves. */
internal class InventoryControls {
    private val shownControls = ShownControls()
    private val openingControls = ShownControls()

    val shown: List<GuiRect> get() = shownControls.areas
    val opening: List<GuiRect> get() = openingControls.areas

    /**
     * Reads [screen] as it is now. Called before each frame, so widgets added, moved or hidden later are noticed.
     * While the player has turned this off, nothing of other mods is looked at.
     */
    fun update(screen: AbstractContainerScreen<*>) {
        if (!CalculatorUiPreferenceStore.shared.preferences.avoidModControls) return forget()
        val container = InventorySpaceReader.containerBounds(screen)
        fun onScreen(areas: Map<Any, List<GuiRect>>) = areas.mapValues { (_, controls) ->
            controls.mapNotNull { ModControls.onScreen(it, screen.width, screen.height) }
        }.filterValues { it.isNotEmpty() }
        shownControls.update(
            container,
            ModControls.outside(widgets(screen), container, screen.width, screen.height) + onScreen(InventoryMods.bridge.shown(screen, container))
        )
        openingControls.update(container, onScreen(InventoryMods.bridge.opening(screen, container)))
    }

    fun forget() {
        shownControls.forget()
        openingControls.forget()
    }

    /** Everything on [screen] except the calculator's own widgets, including widgets that are drawn but take no input. */
    private fun widgets(screen: AbstractContainerScreen<*>): List<ScreenWidgetArea> {
        val visited: MutableSet<Any> = Collections.newSetFromMap(IdentityHashMap())
        fun describe(listener: GuiEventListener): ScreenWidgetArea? {
            if (listener is CalculatorWidget || listener is CalculatorBadge || !visited.add(listener)) return null
            // The inventory's own, which InventorySpaceReader accounts for.
            //? if >=26.4
            //if (listener is SlotGroup || listener is TabNavigationBar || listener is RecipeBookComponent<*>) return null
            val area = if (listener is LayoutElement) {
                GuiRect(listener.x, listener.y, listener.x + listener.width, listener.y + listener.height)
            } else {
                listener.rectangle.let { GuiRect(it.left(), it.top(), it.right(), it.bottom()) }
            }
            val children = (listener as? ContainerEventHandler)?.children().orEmpty().mapNotNull(::describe)
            return ScreenWidgetArea(listener, area, (listener as? AbstractWidget)?.visible != false, children)
        }
        return (screen.children() + ClientHooks.current.widgets(screen)).mapNotNull(::describe)
    }
}
