package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.amathboi.mi84mod.client.calculator.ui.SidecarSpace
import net.amathboi.mi84mod.client.compat.RecipeViewers
import net.amathboi.mi84mod.client.compat.ReplacementInventories
import net.amathboi.mi84mod.mixin.client.AbstractContainerScreenAccessor
import net.amathboi.mi84mod.mixin.client.RecipeBookComponentAccessor
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener

/** Reads the current geometry of a container screen for the Minecraft-free placement model. */
internal object InventorySpaceReader {
    fun containerBounds(screen: AbstractContainerScreen<*>): GuiRect {
        val bounds = screen as AbstractContainerScreenAccessor
        val left = bounds.`mi84_calc$getLeftPos`()
        val top = bounds.`mi84_calc$getTopPos`()
        return GuiRect(
            left,
            top,
            left + bounds.`mi84_calc$getImageWidth`(),
            top + bounds.`mi84_calc$getImageHeight`()
        )
    }

    fun read(screen: AbstractContainerScreen<*>, controls: InventoryControls): SidecarSpace {
        val container = containerBounds(screen)
        val recipeBook = (screen as? RecipeUpdateListener)?.recipeBookComponent?.takeIf { it.isVisible }
            ?.let { SidecarSpace.recipeBook(screen.width, screen.height, container, (it as RecipeBookComponentAccessor).`mi84_calc$getXOffset`()) }
        val effectsShown = screen is EffectRenderingInventoryScreen<*> &&
            Minecraft.getInstance().player?.activeEffects?.isNotEmpty() == true
        return SidecarSpace(
            screen.width,
            screen.height,
            container,
            recipeBook.orEmpty() + ReplacementInventories.sidePanels(screen) +
                listOfNotNull(if (effectsShown) SidecarSpace.statusEffects(screen.width, container) else null),
            viewerListSide = RecipeViewers.bridge.listSide,
            controls = controls.shown,
            softControls = RecipeViewers.bridge.fixedControls(screen.width, screen.height, container) + controls.opening
        )
    }
}
