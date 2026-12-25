package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen

/**
 * The areas the calculator uses on an inventory screen right now, for anything that must keep clear of
 * them: the calculator body, its visible toolbar and the visible badge, in GUI units. Every query reads
 * the live state, so dragging, resizing, collapsing or hiding needs no notification.
 */
object CalculatorScreenAreas {
    private var attached: Pair<AbstractContainerScreen<*>, CalculatorBadge>? = null

    internal fun attach(screen: AbstractContainerScreen<*>, badge: CalculatorBadge) {
        attached = screen to badge
    }

    internal fun detach(screen: AbstractContainerScreen<*>) {
        if (attached?.first === screen) attached = null
    }

    /** True while the calculator is drawn beside [screen]'s container. */
    fun isCalculatorShown(screen: Screen): Boolean = visibleFrame(screen) != null

    /**
     * Areas on the open screen; empty when it has no calculator controls. With [asOneBlock] the calculator
     * and its open toolbar are one rectangle, for layouts that cannot flow around two that belong together.
     */
    fun current(asOneBlock: Boolean = false): List<GuiRect> =
        Minecraft.getInstance().screen?.let { on(it, asOneBlock) }.orEmpty()

    /** Areas on [screen]; empty unless the calculator is attached to it. */
    fun on(screen: Screen, asOneBlock: Boolean = false): List<GuiRect> {
        val badge = attached?.takeIf { it.first === screen }?.second ?: return emptyList()
        val badgeArea = if (badge.visible) {
            GuiRect(badge.x, badge.y, badge.x + badge.width, badge.y + badge.height)
        } else {
            null
        }
        val calculator = visibleFrame(screen)?.let {
            if (asOneBlock && it.controls.size > 1) listOf(it.bounds()) else it.visibleAreas()
        }
        return calculator.orEmpty() + listOfNotNull(badgeArea)
    }

    private fun visibleFrame(screen: Screen) = attached?.first
        ?.takeIf { it === screen && CalculatorSession.shared.sidecarOpen }
        ?.let(CalculatorInventorySidecar::frame)
}
