package net.amathboi.mi84mod.client.compat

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
