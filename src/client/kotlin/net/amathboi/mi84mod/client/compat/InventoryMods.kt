package net.amathboi.mi84mod.client.compat

import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import org.slf4j.LoggerFactory

/** Mods that draw controls on the inventory themselves, so that its list of widgets does not show them. */
enum class InventoryMod(val id: String) {
    INVENTORY_PROFILES_NEXT("inventoryprofilesnext"),
    INVENTORY_TABS("inventory_tabs"),
    POLYMORPH("polymorph"),
    TRINKETS("trinkets")
}

/** Where one of these mods has controls on an inventory screen, in GUI units. */
interface InventoryModControls {
    /** Controls that are there all the time. */
    fun shown(screen: AbstractContainerScreen<*>, container: GuiRect): List<GuiRect> = emptyList()

    /**
     * Where controls open for a moment, for example under the pointer. Reported before they open wherever
     * possible, so that nothing has to move when they do.
     */
    fun opening(screen: AbstractContainerScreen<*>, container: GuiRect): List<GuiRect> = emptyList()
}

class InventoryModBridge(onFailure: (InventoryMod, Throwable) -> Unit) :
    OptionalModBridge<InventoryMod, InventoryModControls>(onFailure) {

    fun shown(screen: AbstractContainerScreen<*>, container: GuiRect): Map<Any, List<GuiRect>> =
        activeByMod { it.shown(screen, container) }

    fun opening(screen: AbstractContainerScreen<*>, container: GuiRect): Map<Any, List<GuiRect>> =
        activeByMod { it.opening(screen, container) }
}

/** The running game's mods of this kind; without them none of their classes is looked for. */
object InventoryMods {
    private val logger = LoggerFactory.getLogger("mi84_calc/compat")

    /** Connected when the first inventory opens, so that no mod's classes load earlier than they would by themselves. */
    val bridge: InventoryModBridge by lazy {
        InventoryModBridge { mod, cause ->
            logger.warn("Turned off the calculator's {} support, which does not work with the installed version", mod, cause)
        }.also { bridge ->
            InventoryMod.entries.filter { FabricLoader.getInstance().isModLoaded(it.id) }.forEach { mod ->
                bridge.guarded(mod) { bridge.connect(mod, adapter(mod)) }
            }
        }
    }

    private fun adapter(mod: InventoryMod): InventoryModControls = when (mod) {
        InventoryMod.INVENTORY_PROFILES_NEXT -> InventoryProfilesNextControls()
        InventoryMod.INVENTORY_TABS -> InventoryTabsControls()
        InventoryMod.POLYMORPH -> PolymorphControls()
        InventoryMod.TRINKETS -> TrinketsControls()
    }
}
