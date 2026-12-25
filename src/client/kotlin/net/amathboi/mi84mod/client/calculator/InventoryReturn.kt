package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.compat.ReplacementInventories
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen

/** The way back to an inventory from Help, Settings and the dedicated calculator. */
internal object InventoryReturn {
    /**
     * Opens the player's inventory again. [InventoryScreen] redirects itself to the Creative screen (and its last
     * tab) when appropriate. When [screen] was another mod's inventory, that mod is asked to open it as well: it
     * comes from the server a moment later, and if it does not come, the player is still in a working inventory.
     */
    fun to(screen: AbstractContainerScreen<*>): () -> Screen? {
        val reopen = ReplacementInventories.reopening(screen)
        return { Minecraft.getInstance().player?.let(::InventoryScreen)?.also { reopen?.invoke() } }
    }
}
