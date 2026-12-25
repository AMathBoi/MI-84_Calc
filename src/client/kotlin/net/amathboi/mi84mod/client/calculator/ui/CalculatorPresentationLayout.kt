package net.amathboi.mi84mod.client.calculator.ui

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout

enum class CalculatorPresentation { SIDECAR, DEDICATED }

/** Presentation-only controls. They never produce calculator key semantics. */
enum class CalculatorPresentationControl { TOGGLE_TOOLBAR, CLOSE, HELP, SETTINGS, SWAP_SIDE, SMALLER, LARGER, RESET }

/** Integer GUI-unit rectangle, right/bottom exclusive. */
data class GuiRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    fun contains(x: Double, y: Double): Boolean = x >= left && x < right && y >= top && y < bottom

    /** True when the two share area; rectangles that only touch do not overlap. */
    fun overlaps(other: GuiRect): Boolean =
        left < other.right && other.left < right && top < other.bottom && other.top < bottom
}

/**
 * One resolved placement. The calculator is drawn with [pixelScale] physical pixels per texel; in
 * GUI units that is [scale] = pixelScale / guiScale, so every texel edge lands on a physical pixel.
 * Mouse positions convert back to texel space with [toLocalX]/[toLocalY] for exact hit-testing.
 */
data class CalculatorFrame(
    val presentation: CalculatorPresentation,
    val side: CalculatorDock?,
    val x: Int,
    val y: Int,
    val pixelScale: Int,
    val guiScale: Int,
    val maxPixelScale: Int,
    val controlsOnLeft: Boolean,
    val controls: List<CalculatorPresentationControl>,
    /** Allowed range for the calculator's top-left corner while dragging. */
    val travel: GuiRect,
    /** Top of the control strip; below the vanilla toast slot when the strip would sit under it. */
    val controlsTop: Int = y,
    /** User's requested dock preference, kept so fallback tooltips can report reality honestly. */
    val requestedDock: CalculatorDock = CalculatorDock.AUTO,
    /** Where the sidecar belongs: the pinned side, the one AUTO keeps while it is shown, or that of the 1.0 rule. */
    val homeSide: CalculatorDock? = null,
    /** True when the opposite inventory side also has room for a usable sidecar. */
    val canSwapSide: Boolean = false
) {
    val scale: Double get() = pixelScale.toDouble() / guiScale
    val width: Int get() = scaledSize(CalculatorKeyLayout.SOURCE_WIDTH, pixelScale, guiScale)
    val height: Int get() = scaledSize(CalculatorKeyLayout.SOURCE_HEIGHT, pixelScale, guiScale)

    /** Only the restore button is shown; it keeps the place the full strip starts from. */
    val toolbarCollapsed: Boolean get() = controls == CalculatorPresentationLayout.collapsedControls
    val canShrink: Boolean get() = pixelScale > CalculatorUiPreferences.MIN_PIXEL_SCALE
    val canGrow: Boolean get() = pixelScale < maxPixelScale
    /** The sidecar is on the other side for now because its own side has no room. */
    val dockFallbackActive: Boolean
        get() = presentation == CalculatorPresentation.SIDECAR && homeSide != null && side != homeSide

    fun isControlAvailable(control: CalculatorPresentationControl): Boolean = when (control) {
        CalculatorPresentationControl.SWAP_SIDE -> canSwapSide
        CalculatorPresentationControl.SMALLER -> canShrink
        CalculatorPresentationControl.LARGER -> canGrow
        CalculatorPresentationControl.TOGGLE_TOOLBAR,
        CalculatorPresentationControl.CLOSE,
        CalculatorPresentationControl.HELP,
        CalculatorPresentationControl.SETTINGS,
        CalculatorPresentationControl.RESET -> true
    }

    fun toLocalX(mouseX: Double): Double = (mouseX - x) / scale
    fun toLocalY(mouseY: Double): Double = (mouseY - y) / scale

    fun keyScreenBounds(hitbox: CalculatorKeyLayout.KeyHitbox): GuiRect {
        val left = x + (hitbox.sourceX * scale).roundToInt()
        val top = y + (hitbox.sourceY * scale).roundToInt()
        val right = x + ((hitbox.sourceX + hitbox.width) * scale).roundToInt()
        val bottom = y + ((hitbox.sourceY + hitbox.height) * scale).roundToInt()
        return GuiRect(left, top, max(left + 1, right), max(top + 1, bottom))
    }

    fun containsCalculator(mouseX: Double, mouseY: Double): Boolean {
        val localX = toLocalX(mouseX)
        val localY = toLocalY(mouseY)
        return localX >= 0 && localX < CalculatorKeyLayout.SOURCE_WIDTH &&
            localY >= 0 && localY < CalculatorKeyLayout.SOURCE_HEIGHT
    }

    fun controlBounds(control: CalculatorPresentationControl): GuiRect {
        val index = controls.indexOf(control)
        require(index >= 0) { "$control is not available in $presentation" }
        val left = if (controlsOnLeft) {
            x - CalculatorPresentationLayout.CONTROL_GAP - CalculatorPresentationLayout.CONTROL_SIZE
        } else {
            x + width + CalculatorPresentationLayout.CONTROL_GAP
        }
        val top = controlsTop + index * (CalculatorPresentationLayout.CONTROL_SIZE + CalculatorPresentationLayout.CONTROL_GAP)
        return GuiRect(
            left,
            top,
            left + CalculatorPresentationLayout.CONTROL_SIZE,
            top + CalculatorPresentationLayout.CONTROL_SIZE
        )
    }

    fun controlAt(mouseX: Double, mouseY: Double): CalculatorPresentationControl? =
        controls.firstOrNull { controlBounds(it).contains(mouseX, mouseY) }

    /** The calculator, then the controls that are shown: the only areas that intercept clicks. */
    fun visibleAreas(): List<GuiRect> {
        val first = controlBounds(controls.first())
        return listOf(
            GuiRect(x, y, x + width, y + height),
            GuiRect(first.left, first.top, first.right, controlBounds(controls.last()).bottom)
        )
    }

    /** Union of the [visibleAreas]. */
    fun bounds(): GuiRect {
        val (calculator, strip) = visibleAreas()
        return GuiRect(
            min(calculator.left, strip.left),
            min(calculator.top, strip.top),
            max(calculator.right, strip.right),
            max(calculator.bottom, strip.bottom)
        )
    }

    fun interceptsPointer(mouseX: Double, mouseY: Double): Boolean =
        containsCalculator(mouseX, mouseY) || controlAt(mouseX, mouseY) != null

    /**
     * Preferences after dragging the calculator's top-left corner to ([newX], [newY]), clamped. Moving a
     * sidecar pins the side it is on; without movement along an axis the saved value stays exact.
     */
    fun dragged(preferences: CalculatorUiPreferences, newX: Int, newY: Int): CalculatorUiPreferences {
        val horizontal = fractionWithin(newX, travel.left, travel.right, x)
        val vertical = fractionWithin(newY, travel.top, travel.bottom, y)
        if (horizontal == null && vertical == null) return preferences
        return when (presentation) {
            CalculatorPresentation.DEDICATED -> preferences.copy(
                screenHorizontal = horizontal ?: preferences.screenHorizontal,
                screenVertical = vertical ?: preferences.screenVertical
            )
            CalculatorPresentation.SIDECAR -> preferences.copy(
                dock = side ?: preferences.dock,
                autoRule = CalculatorAutoRule.MORE_SPACE,
                sidecarDistance = horizontal?.let { if (side == CalculatorDock.LEFT) 1.0 - it else it }
                    ?: preferences.sidecarDistance,
                sidecarVertical = vertical ?: preferences.sidecarVertical
            )
        }
    }

    /** Preferences after one resize step, clamped to the current fitting maximum. */
    fun resized(preferences: CalculatorUiPreferences, step: Int): CalculatorUiPreferences =
        preferences.copy(pixelScale = (pixelScale + step).coerceIn(CalculatorUiPreferences.MIN_PIXEL_SCALE, maxPixelScale))

    /** Preferences after Swap Side: the other side, pinned. */
    fun swapped(preferences: CalculatorUiPreferences): CalculatorUiPreferences =
        preferences.copy(
            dock = if (side == CalculatorDock.LEFT) CalculatorDock.RIGHT else CalculatorDock.LEFT,
            autoRule = CalculatorAutoRule.MORE_SPACE
        )

    /** Position within the range as a fraction, or null when it is still [current]. */
    private fun fractionWithin(value: Int, minimum: Int, maximum: Int, current: Int): Double? {
        // A calculator that steps aside for other mods' controls can be outside the range without being moved.
        if (maximum <= minimum || value == current) return null
        val clamped = value.coerceIn(minimum, maximum)
        return if (clamped == current) null else (clamped - minimum).toDouble() / (maximum - minimum)
    }
}

/**
 * Pure placement policy for the dedicated screen and the inventory sidecar. All inputs are GUI units
 * except [guiScale]. The calculator keeps its full keypad and LCD: when it would not fit at the GUI
 * scale it is drawn with fewer whole physical pixels per texel (for example 2 at 1280x720 / GUI 3).
 */
object CalculatorPresentationLayout {
    const val MARGIN = 4
    const val SIDECAR_GAP = 8
    const val CONTROL_SIZE = 12
    const val CONTROL_GAP = 2
    /** The sidecar may shrink to this many physical pixels per texel before falling back. */
    const val MIN_SIDECAR_PIXEL_SCALE = 2
    /** Vanilla's first toast slot (tutorial hints persist there) at the screen's top right. */
    const val TOAST_WIDTH = 160
    const val TOAST_HEIGHT = 32
    /** Sides whose free width differs by no more than this have equally much space. */
    private const val SPACE_TIE = 8
    private const val STRIP_WIDTH = CONTROL_SIZE + CONTROL_GAP
    /** Distance to another mod's controls after stepping aside for them. */
    private const val CONTROL_CLEARANCE = 2

    val collapsedControls = listOf(CalculatorPresentationControl.TOGGLE_TOOLBAR)
    val sidecarControls = listOf(
        CalculatorPresentationControl.TOGGLE_TOOLBAR,
        CalculatorPresentationControl.CLOSE,
        CalculatorPresentationControl.HELP,
        CalculatorPresentationControl.SETTINGS,
        CalculatorPresentationControl.SWAP_SIDE,
        CalculatorPresentationControl.SMALLER,
        CalculatorPresentationControl.LARGER,
        CalculatorPresentationControl.RESET
    )
    val dedicatedControls = sidecarControls - CalculatorPresentationControl.SWAP_SIDE

    /** Largest whole pixel scale whose calculator plus control strip fits in the area. */
    fun maxPixelScale(areaWidth: Int, areaHeight: Int, guiScale: Int): Int {
        val byWidth = (areaWidth - STRIP_WIDTH) * guiScale / CalculatorKeyLayout.SOURCE_WIDTH
        val byHeight = areaHeight * guiScale / CalculatorKeyLayout.SOURCE_HEIGHT
        return min(byWidth, byHeight).coerceAtMost(CalculatorUiPreferences.MAX_PIXEL_SCALE)
    }

    /** The top-right region where vanilla draws toasts, which render above every screen. */
    fun toastZone(screenWidth: Int): GuiRect = GuiRect(screenWidth - TOAST_WIDTH, 0, screenWidth, TOAST_HEIGHT)

    /**
     * Top of a control strip of [count] controls beside a calculator at [y] with [height]. A strip
     * that would sit under the toast slot moves down along the calculator's side so that every
     * presentation control stays visible while a tutorial toast is shown, and stays clamped inside
     * the screen even if the calculator is shrunk shorter than its toolbar.
     */
    private fun controlsTop(
        stripLeft: Int,
        y: Int,
        height: Int,
        screenWidth: Int,
        screenHeight: Int,
        count: Int
    ): Int {
        val zone = toastZone(screenWidth)
        val stripLength = stripLength(count)
        val maxTop = max(MARGIN, screenHeight - MARGIN - stripLength)
        if (stripLeft + CONTROL_SIZE <= zone.left || y >= zone.bottom + CONTROL_GAP) {
            return y.coerceIn(MARGIN, maxTop)
        }
        val preferredTop = min(zone.bottom + CONTROL_GAP, max(y, y + height - stripLength))
        return max(preferredTop, min(zone.bottom + CONTROL_GAP, maxTop)).coerceIn(MARGIN, maxTop)
    }

    private fun desiredPixelScale(preferences: CalculatorUiPreferences, guiScale: Int): Int =
        preferences.pixelScale ?: guiScale

    fun dedicated(
        screenWidth: Int,
        screenHeight: Int,
        guiScale: Int,
        preferences: CalculatorUiPreferences
    ): CalculatorFrame {
        val fit = maxPixelScale(screenWidth - 2 * MARGIN, screenHeight - 2 * MARGIN, guiScale)
            .coerceAtLeast(CalculatorUiPreferences.MIN_PIXEL_SCALE)
        val pixelScale = desiredPixelScale(preferences, guiScale).coerceIn(CalculatorUiPreferences.MIN_PIXEL_SCALE, fit)
        val width = scaledSize(CalculatorKeyLayout.SOURCE_WIDTH, pixelScale, guiScale)
        val height = scaledSize(CalculatorKeyLayout.SOURCE_HEIGHT, pixelScale, guiScale)
        val travel = GuiRect(
            MARGIN,
            MARGIN,
            max(MARGIN, screenWidth - MARGIN - width - STRIP_WIDTH),
            max(MARGIN, screenHeight - MARGIN - height)
        )
        val x = interpolate(travel.left, travel.right, preferences.screenHorizontal)
        val y = interpolate(travel.top, travel.bottom, preferences.screenVertical)
        val controls = if (preferences.toolbarCollapsed) collapsedControls else dedicatedControls
        return CalculatorFrame(
            CalculatorPresentation.DEDICATED,
            null,
            x,
            y,
            pixelScale,
            guiScale,
            fit,
            controlsOnLeft = false,
            controls = controls,
            travel = travel,
            controlsTop = controlsTop(x + width + CONTROL_GAP, y, height, screenWidth, screenHeight, controls.size),
            requestedDock = preferences.dock,
            canSwapSide = false
        )
    }

    /** A side with enough room: the size used there and the largest one its width and height allow. */
    private data class UsableSide(val side: CalculatorDock, val pixelScale: Int, val fit: Int)

    /** The larger calculator; ties keep the familiar left-hand side. */
    private val largerThenLeft = compareBy<UsableSide> { it.pixelScale }
        .thenBy { if (it.side == CalculatorDock.LEFT) 1 else 0 }

    /**
     * Where AUTO opens: more free space beside the inventory, then away from a recipe viewer's item list, then the
     * larger calculator, then more space beside other mods' controls, then left.
     */
    private fun sideWithMoreSpace(space: SidecarSpace, usable: List<UsableSide>): UsableSide? {
        fun List<UsableSide>.widest(width: (CalculatorDock) -> Int): List<UsableSide> {
            val most = maxOfOrNull { width(it.side) } ?: return this
            return filter { most - width(it.side) <= SPACE_TIE }
        }
        val tied = usable.widest(space::freeWidth)
        val awayFromList = tied.filter { it.side != space.viewerListSide }.ifEmpty { tied }
        val largest = awayFromList.filter { side -> awayFromList.none { it.pixelScale > side.pixelScale } }
        return largest.widest(space::freeWidthBesideControls).maxWithOrNull(largerThenLeft)
    }

    /**
     * The sides of [space] with room for the calculator, clear of other mods' controls: at least
     * [MIN_SIDECAR_PIXEL_SCALE] or its dedicated size.
     */
    private fun usableSides(space: SidecarSpace, guiScale: Int, preferences: CalculatorUiPreferences): List<UsableSide> {
        val dedicatedScale = dedicated(space.screenWidth, space.screenHeight, guiScale, preferences).pixelScale
        val smallest = min(MIN_SIDECAR_PIXEL_SCALE, dedicatedScale)
        return listOf(CalculatorDock.LEFT, CalculatorDock.RIGHT).mapNotNull { side ->
            val fit = maxPixelScale(space.freeRegion(side).width, space.screenHeight - 2 * MARGIN, guiScale)
            (min(dedicatedScale, fit) downTo smallest)
                .firstOrNull { SidecarPlace(space, side, it, guiScale, preferences).clearPosition(space.controls) != null }
                ?.let { UsableSide(side, it, fit) }
        }
    }

    /**
     * The side version 1.0 used on AUTO: the larger calculator, ties left. Its badge was always at the bottom
     * left, so the left edge counts as reserved while the badge is shown, wherever the badge is now.
     */
    private fun version10Side(space: SidecarSpace, guiScale: Int, preferences: CalculatorUiPreferences): CalculatorDock? {
        val reserved = if (preferences.badgeVisible) BadgePlacement.RESERVED_WIDTH else 0
        return usableSides(space.copy(reservedLeft = reserved, reservedRight = 0, controls = emptyList()), guiScale, preferences)
            .maxWithOrNull(largerThenLeft)?.side
    }

    /**
     * Sidecar in one of the free regions of [space], or null when neither has room. A pinned side, the
     * [keptSide] AUTO already chose, or else the side of the 1.0 rule is left only while it has no room.
     * There it steps aside for other mods' controls, and as far as possible for the soft ones, which have no say in
     * the choice of the side.
     */
    fun sidecar(
        space: SidecarSpace,
        guiScale: Int,
        preferences: CalculatorUiPreferences,
        keptSide: CalculatorDock? = null
    ): CalculatorFrame? {
        val screenWidth = space.screenWidth
        val screenHeight = space.screenHeight
        val areaHeight = screenHeight - 2 * MARGIN
        val candidates = usableSides(space, guiScale, preferences)
        val homeSide = when {
            preferences.dock != CalculatorDock.AUTO -> preferences.dock
            keptSide == null && preferences.autoRule == CalculatorAutoRule.VERSION_1_0 ->
                version10Side(space, guiScale, preferences)
            else -> keptSide
        }
        val chosen = candidates.firstOrNull { it.side == homeSide } ?: sideWithMoreSpace(space, candidates) ?: return null
        val (side, pixelScale, fit) = chosen
        val canSwapSide = candidates.any { it.side != side }
        val largest = min(fit, maxPixelScale(screenWidth - 2 * MARGIN, areaHeight, guiScale))
        fun place(scale: Int): SidecarPlace = SidecarPlace(space, side, scale, guiScale, preferences)
        fun frame(place: SidecarPlace, x: Int, y: Int, maxScale: Int) = CalculatorFrame(
            CalculatorPresentation.SIDECAR,
            side,
            x,
            y,
            place.pixelScale,
            guiScale,
            maxScale,
            place.controlsOnLeft,
            place.controls,
            place.travel,
            place.controlsTop(x, y),
            requestedDock = preferences.dock,
            homeSide = homeSide,
            canSwapSide = canSwapSide
        )

        /** As large as possible while covering none of the [controls]. */
        fun besides(controls: List<GuiRect>): CalculatorFrame? {
            val smallest = min(pixelScale, MIN_SIDECAR_PIXEL_SCALE)
            val (place, position) = (pixelScale downTo smallest).firstNotNullOfOrNull { scale ->
                place(scale).let { place -> place.clearPosition(controls)?.let { place to it } }
            } ?: return null
            val larger = (largest downTo place.pixelScale + 1).firstOrNull { place(it).clearPosition(controls) != null }
            return frame(place, position.first, position.second, larger ?: place.pixelScale)
        }
        // Covering soft controls is the last resort. A usable side always has a place beside the others.
        return besides(space.controls + space.softControls) ?: besides(space.controls)
    }

    /** The sidecar at one size on one side: where the preferences put it and where else it may go. */
    private class SidecarPlace(
        private val space: SidecarSpace,
        side: CalculatorDock,
        val pixelScale: Int,
        guiScale: Int,
        preferences: CalculatorUiPreferences
    ) {
        private val width = scaledSize(CalculatorKeyLayout.SOURCE_WIDTH, pixelScale, guiScale)
        private val height = scaledSize(CalculatorKeyLayout.SOURCE_HEIGHT, pixelScale, guiScale)
        val controlsOnLeft = side == CalculatorDock.LEFT
        val controls = if (preferences.toolbarCollapsed) collapsedControls else sidecarControls

        /** Travel is expressed for the calculator's own left edge; the strip sits on the outer side. */
        val travel: GuiRect = space.freeRegion(side).let { region ->
            val minX = region.left + if (controlsOnLeft) STRIP_WIDTH else 0
            val maxX = region.right - width - if (controlsOnLeft) 0 else STRIP_WIDTH
            GuiRect(minX, MARGIN, max(minX, maxX), max(MARGIN, space.screenHeight - MARGIN - height))
        }

        /** Everywhere the calculator and its toolbar can be. */
        private val reach = GuiRect(travel.left - STRIP_WIDTH, 0, travel.right + width + STRIP_WIDTH, space.screenHeight)
        val x = interpolate(
            travel.left, travel.right, if (controlsOnLeft) 1.0 - preferences.sidecarDistance else preferences.sidecarDistance
        )
        val y = interpolate(travel.top, travel.bottom, preferences.sidecarVertical)

        private fun stripLeft(x: Int): Int = if (controlsOnLeft) x - STRIP_WIDTH else x + width + CONTROL_GAP

        fun controlsTop(x: Int, y: Int): Int =
            controlsTop(stripLeft(x), y, height, space.screenWidth, space.screenHeight, controls.size)

        /**
         * The position nearest to the preferred one that covers none of the [obstacles], or null.
         * Across it stays in its range; up and down it may use the margin at the screen's edge as well.
         */
        fun clearPosition(obstacles: List<GuiRect>): Pair<Int, Int>? {
            val nearby = obstacles.filter(reach::overlaps)
            fun isClear(x: Int, y: Int) = visibleAreas(x, y).none { area -> nearby.any(area::overlaps) }
            if (isClear(x, y)) return x to y
            val lowest = space.screenHeight - height
            val columns = nearby.flatMap { control ->
                val before = control.left - CONTROL_CLEARANCE
                val after = control.right + CONTROL_CLEARANCE
                val bodies = listOf(before - width, after)
                bodies + listOf(before - CONTROL_SIZE, after).map { strip -> strip + x - stripLeft(x) }
            }.filter { it in travel.left..travel.right } + listOf(x, travel.left, travel.right)
            val rows = nearby.flatMap { control ->
                val above = control.top - CONTROL_CLEARANCE
                listOf(above - height, above - stripLength(controls.size), control.bottom + CONTROL_CLEARANCE)
            }.filter { it in 0..lowest } + listOf(y, 0, lowest)
            return columns.distinct().flatMap { column -> rows.distinct().map { row -> column to row } }
                .filter { (column, row) -> isClear(column, row) }
                .minWithOrNull(
                    compareBy<Pair<Int, Int>> { (column, row) -> (column - x) * (column - x) + (row - y) * (row - y) }
                        .thenBy { it.first }.thenBy { it.second }
                )
        }

        private fun visibleAreas(x: Int, y: Int): List<GuiRect> {
            val top = controlsTop(x, y)
            return listOf(
                GuiRect(x, y, x + width, y + height),
                GuiRect(stripLeft(x), top, stripLeft(x) + CONTROL_SIZE, top + stripLength(controls.size))
            )
        }
    }

    private fun stripLength(count: Int): Int = count * (CONTROL_SIZE + CONTROL_GAP) - CONTROL_GAP

    private fun interpolate(minimum: Int, maximum: Int, fraction: Double): Int =
        minimum + ((maximum - minimum) * fraction.coerceIn(0.0, 1.0)).roundToInt()
}

/** Size in whole GUI units covering [texels] at [pixelScale] physical pixels per texel. */
internal fun scaledSize(texels: Int, pixelScale: Int, guiScale: Int): Int =
    ceil(texels.toDouble() * pixelScale / guiScale).toInt()
