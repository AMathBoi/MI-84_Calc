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
    val dockFallbackActive: Boolean
        get() = presentation == CalculatorPresentation.SIDECAR &&
            requestedDock != CalculatorDock.AUTO &&
            side != null &&
            side != requestedDock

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

    /** Union of the calculator and its control strip: the only area that intercepts clicks. */
    fun bounds(): GuiRect {
        val stripLeft = controlBounds(controls.first()).left
        val stripTop = controlBounds(controls.first()).top
        val stripBottom = controlBounds(controls.last()).bottom
        return GuiRect(
            min(x, stripLeft),
            min(y, stripTop),
            max(x + width, stripLeft + CalculatorPresentationLayout.CONTROL_SIZE),
            max(y + height, stripBottom)
        )
    }

    fun interceptsPointer(mouseX: Double, mouseY: Double): Boolean =
        containsCalculator(mouseX, mouseY) || controlAt(mouseX, mouseY) != null

    /** Preferences after dragging the calculator's top-left corner to ([newX], [newY]), clamped. */
    fun dragged(preferences: CalculatorUiPreferences, newX: Int, newY: Int): CalculatorUiPreferences {
        val horizontal = fractionWithin(newX, travel.left, travel.right, null)
        val vertical = fractionWithin(newY, travel.top, travel.bottom, null)
        return when (presentation) {
            CalculatorPresentation.DEDICATED -> preferences.copy(
                screenHorizontal = horizontal ?: preferences.screenHorizontal,
                screenVertical = vertical ?: preferences.screenVertical
            )
            CalculatorPresentation.SIDECAR -> preferences.copy(
                sidecarDistance = horizontal?.let { if (side == CalculatorDock.LEFT) 1.0 - it else it }
                    ?: preferences.sidecarDistance,
                sidecarVertical = vertical ?: preferences.sidecarVertical
            )
        }
    }

    /** Preferences after one resize step, clamped to the current fitting maximum. */
    fun resized(preferences: CalculatorUiPreferences, step: Int): CalculatorUiPreferences =
        preferences.copy(pixelScale = (pixelScale + step).coerceIn(CalculatorUiPreferences.MIN_PIXEL_SCALE, maxPixelScale))

    private fun fractionWithin(value: Int, minimum: Int, maximum: Int, fallback: Double?): Double? =
        if (maximum <= minimum) fallback else (value.coerceIn(minimum, maximum) - minimum).toDouble() / (maximum - minimum)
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
    private const val STRIP_WIDTH = CONTROL_SIZE + CONTROL_GAP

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
        val stripLength = count * (CONTROL_SIZE + CONTROL_GAP) - CONTROL_GAP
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

    /**
     * Sidecar beside the occupied inventory span [occupiedLeft, occupiedRight), or null when it would
     * be smaller than [MIN_SIDECAR_PIXEL_SCALE] (and smaller than the dedicated view would be).
     * [reservedLeft] keeps screen-edge controls such as the badge free.
     */
    fun sidecar(
        screenWidth: Int,
        screenHeight: Int,
        guiScale: Int,
        occupiedLeft: Int,
        occupiedRight: Int,
        preferences: CalculatorUiPreferences,
        reservedLeft: Int = MARGIN
    ): CalculatorFrame? {
        val dedicatedScale = dedicated(screenWidth, screenHeight, guiScale, preferences).pixelScale
        val areaHeight = screenHeight - 2 * MARGIN
        val regions = mapOf(
            CalculatorDock.LEFT to (max(MARGIN, reservedLeft) to occupiedLeft - SIDECAR_GAP),
            CalculatorDock.RIGHT to (occupiedRight + SIDECAR_GAP to screenWidth - MARGIN)
        )
        val candidates = regions.mapNotNull { (side, region) ->
            val fit = maxPixelScale(region.second - region.first, areaHeight, guiScale)
            val pixelScale = min(dedicatedScale, fit)
            val usable = pixelScale >= CalculatorUiPreferences.MIN_PIXEL_SCALE &&
                (pixelScale >= MIN_SIDECAR_PIXEL_SCALE || pixelScale >= dedicatedScale)
            if (usable) Triple(side, pixelScale, fit) else null
        }
        val chosen = when (preferences.dock) {
            CalculatorDock.AUTO -> candidates.maxWithOrNull(
                // Largest scale wins; ties keep the familiar 0.3 left-hand placement.
                compareBy<Triple<CalculatorDock, Int, Int>> { it.second }
                    .thenBy { if (it.first == CalculatorDock.LEFT) 1 else 0 }
            )
            else -> candidates.firstOrNull { it.first == preferences.dock } ?: candidates.maxByOrNull { it.second }
        } ?: return null
        val (side, pixelScale, fit) = chosen
        val canSwapSide = candidates.any { it.first != side }
        val (regionLeft, regionRight) = regions.getValue(side)
        val width = scaledSize(CalculatorKeyLayout.SOURCE_WIDTH, pixelScale, guiScale)
        val height = scaledSize(CalculatorKeyLayout.SOURCE_HEIGHT, pixelScale, guiScale)
        val controlsOnLeft = side == CalculatorDock.LEFT
        // Travel is expressed for the calculator's own left edge; the strip sits on the outer side.
        val minX = regionLeft + if (controlsOnLeft) STRIP_WIDTH else 0
        val maxX = regionRight - width - if (controlsOnLeft) 0 else STRIP_WIDTH
        val travel = GuiRect(minX, MARGIN, max(minX, maxX), max(MARGIN, screenHeight - MARGIN - height))
        val towardInventory = if (side == CalculatorDock.LEFT) 1.0 - preferences.sidecarDistance else preferences.sidecarDistance
        val x = interpolate(travel.left, travel.right, towardInventory)
        val y = interpolate(travel.top, travel.bottom, preferences.sidecarVertical)
        val stripLeft = if (controlsOnLeft) x - CONTROL_GAP - CONTROL_SIZE else x + width + CONTROL_GAP
        val controls = if (preferences.toolbarCollapsed) collapsedControls else sidecarControls
        return CalculatorFrame(
            CalculatorPresentation.SIDECAR,
            side,
            x,
            y,
            pixelScale,
            guiScale,
            min(fit, maxPixelScale(screenWidth - 2 * MARGIN, areaHeight, guiScale)),
            controlsOnLeft,
            controls,
            travel,
            controlsTop(stripLeft, y, height, screenWidth, screenHeight, controls.size),
            requestedDock = preferences.dock,
            canSwapSide = canSwapSide
        )
    }

    private fun interpolate(minimum: Int, maximum: Int, fraction: Double): Int =
        minimum + ((maximum - minimum) * fraction.coerceIn(0.0, 1.0)).roundToInt()
}

/** Size in whole GUI units covering [texels] at [pixelScale] physical pixels per texel. */
internal fun scaledSize(texels: Int, pixelScale: Int, guiScale: Int): Int =
    ceil(texels.toDouble() * pixelScale / guiScale).toInt()
