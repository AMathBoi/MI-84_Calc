package net.amathboi.mi84mod.client.calculator.ui

/** Places the inventory badge in the chosen screen corner, clear of everything drawn there. */
object BadgePlacement {
    const val SIZE = 20
    const val MARGIN = 10
    /** Width at a screen edge that a badge there keeps free. */
    const val RESERVED_WIDTH = MARGIN + SIZE + CalculatorPresentationLayout.MARGIN
    private const val GAP = 2

    /**
     * The badge's bounds, or null when no corner has room. A blocked badge moves along its screen edge
     * within its own half of the height, then tries the other corners in setting order. It never covers
     * the container, the areas beside it, other mods' controls, vanilla's toast slot or any of the [others].
     */
    fun place(space: SidecarSpace, corner: CalculatorBadgeCorner, others: List<GuiRect> = emptyList()): GuiRect? {
        val blocked = space.obstacles + space.controls + space.softControls + others + space.container +
            CalculatorPresentationLayout.toastZone(space.screenWidth)
        return (listOf(corner) + (CalculatorBadgeCorner.entries - corner)).firstNotNullOfOrNull { candidate ->
            alongEdge(candidate, space.screenWidth, space.screenHeight, blocked)
        }
    }

    private fun alongEdge(corner: CalculatorBadgeCorner, width: Int, height: Int, blocked: List<GuiRect>): GuiRect? {
        val left = if (corner.onLeft) MARGIN else width - MARGIN - SIZE
        var top = if (corner.atTop) MARGIN else height - MARGIN - SIZE
        while (if (corner.atTop) top + SIZE <= height / 2 else top >= height / 2) {
            val badge = GuiRect(left, top, left + SIZE, top + SIZE)
            val blocker = blocked.firstOrNull(badge::overlaps) ?: return badge
            top = if (corner.atTop) blocker.bottom + GAP else blocker.top - GAP - SIZE
        }
        return null
    }
}

/** The calculator beside an inventory together with the badge; null for the one that has no place. */
data class InventoryArrangement(val frame: CalculatorFrame?, val badge: GuiRect?) {
    companion object {
        /**
         * [space] is the room without the badge. The calculator keeps clear of the edge the badge is on.
         * If that leaves it no room on the side where it belongs, or no room at all, the calculator comes
         * first and the badge looks for another place while it is shown. [badgeObstacles] block only the
         * badge; [keptSide] is the side AUTO already chose.
         */
        fun of(
            space: SidecarSpace,
            guiScale: Int,
            preferences: CalculatorUiPreferences,
            keptSide: CalculatorDock? = null,
            calculatorShown: Boolean = true,
            badgeObstacles: List<GuiRect> = emptyList()
        ): InventoryArrangement {
            fun badge(others: List<GuiRect>) =
                if (preferences.badgeVisible) BadgePlacement.place(space, preferences.badgeCorner, others) else null

            fun frame(room: SidecarSpace) =
                if (preferences.preferredPresentation == CalculatorPresentationPreference.DEDICATED) {
                    null
                } else {
                    CalculatorPresentationLayout.sidecar(room, guiScale, preferences, keptSide)
                }

            val badge = badge(badgeObstacles)
            val overBadge = frame(space) ?: return InventoryArrangement(null, badge)
            val besideBadge = frame(space.keepingClearOf(badge))?.copy(canSwapSide = overBadge.canSwapSide)
            val badgeStays = besideBadge != null && (!besideBadge.dockFallbackActive || overBadge.dockFallbackActive)
            if (badgeStays || !calculatorShown) {
                return InventoryArrangement(if (badgeStays) besideBadge else overBadge, badge)
            }
            return InventoryArrangement(overBadge, badge(badgeObstacles + overBadge.visibleAreas()))
        }
    }
}
