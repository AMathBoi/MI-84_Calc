package net.amathboi.mi84mod.client.compat.rei

import me.shedaniel.math.Rectangle
import me.shedaniel.rei.api.client.REIRuntime
import me.shedaniel.rei.api.client.config.ConfigObject
import me.shedaniel.rei.api.client.gui.config.DisplayPanelLocation
import me.shedaniel.rei.api.client.gui.config.SearchFieldLocation
import me.shedaniel.rei.api.client.plugins.REIClientPlugin
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones
import me.shedaniel.rei.api.client.registry.screen.ExclusionZonesProvider
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry
import net.amathboi.mi84mod.client.calculator.ui.CalculatorDock
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.amathboi.mi84mod.client.compat.RecipeViewer
import net.amathboi.mi84mod.client.compat.RecipeViewerMod
import net.amathboi.mi84mod.client.compat.RecipeViewers
//? if >=26.4
//import net.amathboi.mi84mod.client.calculator.screen
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.events.GuiEventListener
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen

/** Loaded only by REI (entrypoint `rei_client`, or its annotation on Forge and NeoForge): its lists leave out the calculator's areas. */
//? if forge || neoforge
//@me.shedaniel.rei.forge.REIPluginClient
class ReiCalculatorPlugin : REIClientPlugin {
    override fun registerExclusionZones(zones: ExclusionZones) {
        // REI makes room for its page buttons one area at a time, smallest first: next to a separate toolbar
        // it would pick the calculator's side of it and end up without any space.
        zones.register(AbstractContainerScreen::class.java, ExclusionZonesProvider<AbstractContainerScreen<*>> {
            RecipeViewers.areasToAvoid(RecipeViewerMod.REI, asOneBlock = true).map { Rectangle(it.left, it.top, it.right - it.left, it.bottom - it.top) }
        })
        RecipeViewers.bridge.connect(RecipeViewerMod.REI, ReiViewer)
        //? if >=1.21.11 {
        /*// The game's containers now keep a press on any of their children, so REI's favorites would keep one on the
        // calculator above them.
        RecipeViewers.releaseSearch = {
            RecipeViewers.bridge.guarded(RecipeViewerMod.REI) {
                (REIRuntime.getInstance().searchTextField as GuiEventListener?)?.isFocused = false
            }
        }
        *///?}
    }
}

private object ReiViewer : RecipeViewer {
    private val config get() = ConfigObject.getInstance()

    /**
     * Without room for its overlay REI draws no search box and ignores keys, whatever had the focus before.
     * REI's own `TextField.isFocused` has another name in the published mod than in its API, so this asks the
     * search box as the Minecraft widget it also is.
     */
    override val searchFocused: Boolean
        get() = REIRuntime.getInstance().run {
            isOverlayVisible && (searchTextField as GuiEventListener?)?.isFocused == true &&
                overlay.map { !it.bounds.isEmpty }.orElse(false)
        }

    override val listSide: CalculatorDock
        get() = if (config.displayPanelLocation == DisplayPanelLocation.LEFT) CalculatorDock.LEFT else CalculatorDock.RIGHT

    /** The settings button at the top, the button for more favorites and a search row at the bottom of the list. */
    override fun fixedControls(screenWidth: Int, screenHeight: Int, container: GuiRect): List<GuiRect> {
        val runtime = REIRuntime.getInstance()
        val screen = Minecraft.getInstance().screen
        if (screen == null || !runtime.isOverlayVisible) return emptyList()
        val settingsLeft = if (listSide == CalculatorDock.LEFT) screenWidth - 30 else 10
        val favorites = if (config.isFavoritesEnabled) runtime.calculateFavoritesListArea() else Rectangle()
        val searchBelowList = runtime.contextualSearchFieldLocation == SearchFieldLocation.BOTTOM_SIDE
        val list = if (searchBelowList) ScreenRegistry.getInstance().getOverlayBounds(config.displayPanelLocation, screen) else Rectangle()
        return listOfNotNull(
            GuiRect(settingsLeft, 10, settingsLeft + 20, 30).takeIf { !config.isLowerConfigButton },
            GuiRect(favorites.x + 4, favorites.maxY - 20, favorites.x + 20, favorites.maxY - 4).takeIf { !favorites.isEmpty },
            GuiRect(list.x, screenHeight - 23, list.maxX, screenHeight - 2).takeIf { !list.isEmpty }
        )
    }
}
