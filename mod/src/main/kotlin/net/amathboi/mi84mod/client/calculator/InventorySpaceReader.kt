package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.amathboi.mi84mod.client.calculator.ui.SidecarSpace
import net.amathboi.mi84mod.client.compat.RecipeViewers
import net.amathboi.mi84mod.client.compat.ReplacementInventories
import net.amathboi.mi84mod.mixin.client.AbstractContainerScreenAccessor
import net.amathboi.mi84mod.mixin.client.RecipeBookComponentAccessor
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent
//? if >=26.4 {
/*import net.minecraft.network.chat.Component
*///?} elif >=1.21.11 {
/*import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.network.chat.Component
*///?} else {
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener
//?}

/** Reads the current geometry of a container screen for the Minecraft-free placement model. */
internal object InventorySpaceReader {
    fun containerBounds(screen: AbstractContainerScreen<*>): GuiRect {
        val accessor = screen as AbstractContainerScreenAccessor
        val left = accessor.`mi84_calc$getLeftPos`()
        val top = accessor.`mi84_calc$getTopPos`()
        return GuiRect(
            left,
            top,
            left + accessor.`mi84_calc$getImageWidth`(),
            top + accessor.`mi84_calc$getImageHeight`()
        )
    }

    /** The recipe book of [screen], open or closed; null on a screen that has none. */
    //? if >=1.21.11 {
    /*fun recipeBook(screen: AbstractContainerScreen<*>): RecipeBookComponent<*>? =
        screen.children().firstNotNullOfOrNull { it as? RecipeBookComponent<*> }
    *///?} else {
    fun recipeBook(screen: AbstractContainerScreen<*>): RecipeBookComponent? = (screen as? RecipeUpdateListener)?.recipeBookComponent
    //?}

    //? if >=1.21.11 {
    /*private const val EFFECT_ICON = 32
    private const val EFFECT_MARGIN = 7
    *///?}

    /** The column of status effects beside [container], while the player has any. */
    private fun statusEffects(screen: AbstractContainerScreen<*>, container: GuiRect): GuiRect? {
        val effects = Minecraft.getInstance().player?.activeEffects.orEmpty()
        if (effects.isEmpty()) return null
        //? if >=26.4 {
        /*if (!screen.showsActiveEffects()) return null
        val column = SidecarSpace.statusEffects(screen.width, container) ?: return null
        if (column.right - column.left <= EFFECT_ICON) return column
        // Long names make the column wider than it used to be, up to the margin of the screen.
        val widestName = effects.maxOf { effect ->
            val name = effect.effect.value().displayName.copy()
            if (effect.amplifier in 1..9) name.append(" ").append(Component.translatable("enchantment.level.${effect.amplifier + 1}"))
            Minecraft.getInstance().font.width(name)
        }
        val right = (column.left + EFFECT_ICON + widestName + EFFECT_MARGIN).coerceAtMost(screen.width - EFFECT_MARGIN)
        return column.copy(right = maxOf(column.right, right))
        *///?} elif >=1.21.11 {
        /*if (screen !is InventoryScreen && screen !is CreativeModeInventoryScreen) return null
        val column = SidecarSpace.statusEffects(screen.width, container) ?: return null
        if (column.right - column.left <= EFFECT_ICON) return column
        // Unlike in 1.21.1, a long name makes its row wider, up to the edge of the screen.
        val names = effects.map { effect ->
            val level = if (effect.amplifier in 1..9) " " + Component.translatable("enchantment.level.${effect.amplifier + 1}").string else ""
            effect.effect.value().displayName.string + level
        }
        val widest = names.maxOf { Minecraft.getInstance().font.width(it) } + EFFECT_ICON + EFFECT_MARGIN
        return column.copy(right = maxOf(column.right, minOf(column.left + widest, screen.width - EFFECT_MARGIN)))
        *///?} else {
        return if (screen is EffectRenderingInventoryScreen<*>) SidecarSpace.statusEffects(screen.width, container) else null
        //?}
    }

    fun read(screen: AbstractContainerScreen<*>, controls: InventoryControls): SidecarSpace {
        val container = containerBounds(screen)
        val recipeBook = recipeBook(screen)?.takeIf { it.isVisible }
            ?.let { SidecarSpace.recipeBook(screen.width, screen.height, container, (it as RecipeBookComponentAccessor).`mi84_calc$getXOffset`()) }
        return SidecarSpace(
            screen.width,
            screen.height,
            container,
            recipeBook.orEmpty() + ReplacementInventories.sidePanels(screen) +
                listOfNotNull(statusEffects(screen, container)),
            viewerListSide = RecipeViewers.bridge.listSide,
            controls = controls.shown,
            softControls = RecipeViewers.bridge.fixedControls(screen.width, screen.height, container) + controls.opening
        )
    }
}
