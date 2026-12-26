package net.amathboi.mi84mod.client.calculator.ui

import kotlin.math.max

/** Horizontal extent in GUI units, right exclusive. A region without room has a [width] of zero or less. */
data class GuiSpan(val left: Int, val right: Int) {
    val width: Int get() = right - left
}

/**
 * The room around an open inventory, in GUI units. [container] is the screen's real container and
 * [obstacles] are the areas drawn beside it that belong to the inventory, such as an open recipe book.
 * [reservedLeft] and [reservedRight] keep a screen edge free for the badge. [viewerListSide] is the
 * side a recipe viewer reports for its item list, null without one.
 *
 * [controls] are other mods' buttons, tabs and slots: the calculator and the badge never cover them. For
 * [softControls] they step aside where there is room for it, but these decide no side and hide nothing: a recipe
 * viewer's own buttons and fields, and slots or choices of other mods that open only for a moment.
 */
data class SidecarSpace(
    val screenWidth: Int,
    val screenHeight: Int,
    val container: GuiRect,
    val obstacles: List<GuiRect> = emptyList(),
    val reservedLeft: Int = 0,
    val reservedRight: Int = 0,
    val viewerListSide: CalculatorDock? = null,
    val controls: List<GuiRect> = emptyList(),
    val softControls: List<GuiRect> = emptyList()
) {
    /** Everything between the outer edges of the container and its obstacles. */
    val occupied: GuiSpan = (obstacles + container).let { areas ->
        GuiSpan(areas.minOf(GuiRect::left), areas.maxOf(GuiRect::right))
    }

    /** Free extent for the calculator and its toolbar on one [side] of the [occupied] span. */
    fun freeRegion(side: CalculatorDock): GuiSpan = when (side) {
        CalculatorDock.LEFT -> GuiSpan(
            max(CalculatorPresentationLayout.MARGIN, reservedLeft),
            occupied.left - CalculatorPresentationLayout.SIDECAR_GAP
        )
        CalculatorDock.RIGHT -> GuiSpan(
            occupied.right + CalculatorPresentationLayout.SIDECAR_GAP,
            screenWidth - max(CalculatorPresentationLayout.MARGIN, reservedRight)
        )
        CalculatorDock.AUTO -> throw IllegalArgumentException("AUTO is resolved to a side before asking for its region")
    }

    /** Free width beside the inventory, not reduced by the calculator's own badge. */
    fun freeWidth(side: CalculatorDock): Int = copy(reservedLeft = 0, reservedRight = 0).freeRegion(side).width

    /** The [freeWidth] left by controls that stand right at the inventory's side, such as a column of slots. */
    fun freeWidthBesideControls(side: CalculatorDock): Int {
        val gap = CalculatorPresentationLayout.SIDECAR_GAP
        val reach = GuiRect(occupied.left - gap, container.top, occupied.right + gap, container.bottom)
        return copy(obstacles = obstacles + controls.filter(reach::overlaps)).freeWidth(side)
    }

    /** The same space with the screen edge at the [badge] reserved over the whole height. */
    fun keepingClearOf(badge: GuiRect?): SidecarSpace = when {
        badge == null -> this
        badge.left < screenWidth / 2 -> copy(reservedLeft = badge.right + CalculatorPresentationLayout.MARGIN)
        else -> copy(reservedRight = screenWidth - badge.left + CalculatorPresentationLayout.MARGIN)
    }

    companion object {
        private const val RECIPE_BOOK_WIDTH = 147
        private const val RECIPE_BOOK_HEIGHT = 166
        private const val RECIPE_BOOK_OFFSET = 86
        /** The selected category tab sticks out this far on the book's left. */
        private const val RECIPE_BOOK_TABS_WIDTH = 32
        private const val RECIPE_BOOK_TABS_TOP = 3
        private const val RECIPE_BOOK_TABS_HEIGHT = 5 * 27
        private const val EFFECTS_GAP = 2
        private const val EFFECTS_COMPACT_WIDTH = 32
        private const val EFFECTS_FULL_WIDTH = 120

        /**
         * Vanilla's open recipe book with its category tabs. It moves the container out of the center to
         * make room; on a screen too narrow for that it covers the container and takes no space beside it
         * that a calculator could use. Mods with a wider inventory place the book [offset] further out.
         */
        fun recipeBook(screenWidth: Int, screenHeight: Int, container: GuiRect, offset: Int = RECIPE_BOOK_OFFSET): List<GuiRect> {
            if (offset <= 0 || container.left == (screenWidth - (container.right - container.left)) / 2) return emptyList()
            val left = (screenWidth - RECIPE_BOOK_WIDTH) / 2 - offset
            val top = (screenHeight - RECIPE_BOOK_HEIGHT) / 2
            val tabsTop = top + RECIPE_BOOK_TABS_TOP
            return listOf(
                GuiRect(left, top, left + RECIPE_BOOK_WIDTH, top + RECIPE_BOOK_HEIGHT),
                GuiRect(left - RECIPE_BOOK_TABS_WIDTH, tabsTop, left, tabsTop + RECIPE_BOOK_TABS_HEIGHT)
            )
        }

        /** The column vanilla keeps for status effects: with names, icons only, or not drawn for lack of room. */
        fun statusEffects(screenWidth: Int, container: GuiRect): GuiRect? {
            val left = container.right + EFFECTS_GAP
            val room = screenWidth - left
            if (room < EFFECTS_COMPACT_WIDTH) return null
            val width = if (room >= EFFECTS_FULL_WIDTH) EFFECTS_FULL_WIDTH else EFFECTS_COMPACT_WIDTH
            return GuiRect(left, container.top, left + width, container.bottom)
        }
    }
}

/**
 * The side AUTO chose when the sidecar appeared. It is kept while the sidecar stays shown, so an effect or a
 * recipe book does not move the calculator back and forth; [forget] lets AUTO choose again.
 */
class SidecarAutoSide {
    var side: CalculatorDock? = null
        private set

    fun settle(shown: CalculatorFrame?) {
        if (side == null && shown?.requestedDock == CalculatorDock.AUTO) side = shown.side
    }

    fun forget() {
        side = null
    }
}
