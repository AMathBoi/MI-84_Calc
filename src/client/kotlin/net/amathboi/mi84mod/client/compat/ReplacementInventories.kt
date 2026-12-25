package net.amathboi.mi84mod.client.compat

import java.lang.reflect.Method
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import org.slf4j.LoggerFactory

/**
 * The player inventories of other mods that get the calculator, besides the game's own two. This list is the whole
 * support: any other container screen, such as a chest, a machine or a backpack, never gets it.
 */
enum class ReplacementInventory(val modId: String, val screenClass: String) {
    INVENTORIO("inventorio", "de.rubixdev.inventorio.client.ui.InventorioScreen"),
    ACCESSORIES("accessories", "io.wispforest.accessories.client.gui.AccessoriesScreen");

    companion object {
        fun ofScreen(className: String): ReplacementInventory? = entries.firstOrNull { it.screenClass == className }
    }
}

/** What the calculator has to know about such a screen beyond its container and its widgets. */
interface ReplacementInventoryScreen {
    /** Parts of the inventory outside its container, in GUI units. */
    fun sidePanels(screen: AbstractContainerScreen<*>): List<GuiRect> = emptyList()

    /** Asks the mod to open the inventory [screen] shows again; null when it cannot be asked for that one. */
    fun reopening(screen: AbstractContainerScreen<*>): (() -> Unit)?
}

class ReplacementInventoryBridge(onFailure: (ReplacementInventory, Throwable) -> Unit) :
    OptionalModBridge<ReplacementInventory, ReplacementInventoryScreen>(onFailure) {

    /** Runs [call] with the adapter of the mod that made [screen]; null for every other screen. */
    fun <T : Any> on(screen: Screen, call: (ReplacementInventoryScreen, AbstractContainerScreen<*>) -> T?): T? {
        val container = screen as? AbstractContainerScreen<*> ?: return null
        val mod = ReplacementInventory.ofScreen(screen.javaClass.name) ?: return null
        return adapter(mod)?.let { adapter -> guarded(mod) { call(adapter, container) } }
    }
}

object ReplacementInventories {
    private val logger = LoggerFactory.getLogger("mi84_calc/compat")

    val bridge: ReplacementInventoryBridge by lazy {
        ReplacementInventoryBridge { mod, cause ->
            logger.warn("No calculator on the inventory of {}, which does not work with the installed version", mod.modId, cause)
        }.also { bridge ->
            ReplacementInventory.entries.filter { FabricLoader.getInstance().isModLoaded(it.modId) }.forEach { mod ->
                bridge.guarded(mod) {
                    bridge.connect(
                        mod,
                        when (mod) {
                            ReplacementInventory.INVENTORIO -> InventorioInventory()
                            ReplacementInventory.ACCESSORIES -> AccessoriesInventory()
                        }
                    )
                }
            }
        }
    }

    /** True for a screen of the list whose mod has the members this needs; asked before the calculator is added to it. */
    fun isSupported(screen: Screen): Boolean = bridge.on(screen) { adapter, container -> adapter.sidePanels(container) } != null

    fun sidePanels(screen: AbstractContainerScreen<*>): List<GuiRect> =
        bridge.on(screen) { adapter, container -> adapter.sidePanels(container) }.orEmpty()

    fun reopening(screen: AbstractContainerScreen<*>): (() -> Unit)? =
        bridge.on(screen) { adapter, container -> adapter.reopening(container) }
}

/** Its screen is one container; only the server can open it. */
private class InventorioInventory : ReplacementInventoryScreen {
    private val networking = Class.forName("de.rubixdev.inventorio.packet.InventorioNetworking")
    private val instance = networking.getMethod("getInstance")
    private val open = networking.getMethod("c2sOpenInventorioScreen")

    override fun reopening(screen: AbstractContainerScreen<*>): () -> Unit = { open.invoke(instance.invoke(null)) }
}

/** Its slots stand in a panel left of the container, with tabs for the slot groups beside that when it scrolls. */
private class AccessoriesInventory : ReplacementInventoryScreen {
    private val screenType = Class.forName(ReplacementInventory.ACCESSORIES.screenClass)
    private val left = number("getStartingPanelX")
    private val width = number("getPanelWidth")
    private val height = number("getPanelHeight")
    private val top = number("topPos")
    private val scrollableRows = Class.forName("io.wispforest.accessories.menu.variants.AccessoriesMenu").getMethod("maxScrollableIndex")
    private val owner = screenType.getMethod("targetEntityDefaulted")
    private val open = Class.forName("io.wispforest.accessories.client.AccessoriesClient").getMethod("attemptToOpenScreen")

    private fun number(name: String): Method = screenType.getMethod(name)

    override fun sidePanels(screen: AbstractContainerScreen<*>): List<GuiRect> {
        val (panelLeft, panelWidth, panelHeight, panelTop) = listOf(left, width, height, top).map { it.invoke(screen) as Int }
        val panel = GuiRect(panelLeft + PANEL_INSET, panelTop, panelLeft + PANEL_INSET + panelWidth, panelTop + panelHeight)
        val hasTabs = scrollableRows.invoke(screen.menu) as Int > 0
        return listOfNotNull(panel, if (hasTabs) panel.copy(left = panelLeft - TABS_REACH, right = panel.left) else null)
    }

    /** The mod opens the player's own; another creature's accessories are left for the normal inventory. */
    override fun reopening(screen: AbstractContainerScreen<*>): (() -> Unit)? =
        if (owner.invoke(screen) === Minecraft.getInstance().player) ({ open.invoke(null) }) else null

    private companion object {
        const val PANEL_INSET = 6
        const val TABS_REACH = 9
    }
}
