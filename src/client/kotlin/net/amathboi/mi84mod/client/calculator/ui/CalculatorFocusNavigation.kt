package net.amathboi.mi84mod.client.calculator.ui

import kotlin.math.abs
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout

/** Direction for navigating the 50 physical keys in keyboard keypad-focus mode. */
enum class KeypadDirection { UP, DOWN, LEFT, RIGHT }

/** Active keyboard focus target inside the calculator widget. */
sealed interface CalculatorFocusTarget {
    /** Typing mode: keyboard digits, operators, arrows, Enter, Backspace and shortcuts feed the calculator. */
    data object Entry : CalculatorFocusTarget

    /** Keypad cursor mode: arrows move across all 50 physical keys; Enter/Space invokes the focused key. */
    data class KeypadKey(val key: CalculatorKey) : CalculatorFocusTarget

    /** Side toolbar control focused: Enter/Space activates; Up/Down and Tab step across controls. */
    data class Toolbar(val control: CalculatorPresentationControl) : CalculatorFocusTarget
}

/**
 * Pure, Minecraft-free keyboard focus ring for the calculator widget:
 * `Entry` (when keyboard input is enabled) -> `KeypadKey` (single Tab stop with full 4-way movement
 * across all 50 physical keys) -> each visible `Toolbar` control.
 *
 * Dedicated screens wrap inside this ring; inventory sidecars release focus at either end so
 * vanilla Tab/Shift-Tab reaches the inventory badge and recipe book without a focus trap.
 */
class CalculatorFocusState(
    initialTarget: CalculatorFocusTarget? = null,
    initialKeypadKey: CalculatorKey = CalculatorKey.Y_EQUALS
) {
    var target: CalculatorFocusTarget? = initialTarget
        private set

    var lastKeypadKey: CalculatorKey = initialKeypadKey
        private set

    val isFocused: Boolean get() = target != null
    val isEntryFocused: Boolean get() = target == CalculatorFocusTarget.Entry
    val isNonEntryFocused: Boolean get() = target != null && target != CalculatorFocusTarget.Entry

    fun clear() {
        target = null
    }

    fun focusEntry(entryAllowed: Boolean) {
        target = if (entryAllowed) CalculatorFocusTarget.Entry else null
    }

    fun focusKeypad(key: CalculatorKey = lastKeypadKey) {
        lastKeypadKey = key
        target = CalculatorFocusTarget.KeypadKey(key)
    }

    fun focusToolbar(control: CalculatorPresentationControl) {
        target = CalculatorFocusTarget.Toolbar(control)
    }

    /** Enters the widget from outside (forward Tab -> start, backward Shift-Tab -> end). */
    fun enterFromOutside(frame: CalculatorFrame, entryAllowed: Boolean, forward: Boolean) {
        val stops = tabStops(frame, entryAllowed)
        target = if (forward) stops.firstOrNull() else stops.lastOrNull()
    }

    /**
     * Advances Tab or Shift-Tab within the widget. Returns true if focus remained inside the widget;
     * returns false (and clears [target]) when [wrap] is false and traversal exited the ring.
     */
    fun stepTab(frame: CalculatorFrame, entryAllowed: Boolean, forward: Boolean, wrap: Boolean): Boolean {
        val stops = tabStops(frame, entryAllowed)
        if (stops.isEmpty()) {
            target = null
            return false
        }
        val currentIndex = currentStopIndex(stops)
        if (currentIndex < 0) {
            target = if (forward) stops.first() else stops.last()
            return true
        }
        val nextIndex = if (forward) currentIndex + 1 else currentIndex - 1
        return when {
            nextIndex in stops.indices -> {
                target = stops[nextIndex]
                true
            }
            wrap -> {
                target = if (forward) stops.first() else stops.last()
                true
            }
            else -> {
                target = null
                false
            }
        }
    }

    /** Moves keypad focus geometrically to the nearest physical key in [direction]. */
    fun moveKeypad(direction: KeypadDirection): CalculatorKey {
        val current = (target as? CalculatorFocusTarget.KeypadKey)?.key ?: lastKeypadKey
        val next = adjacentKey(current, direction)
        lastKeypadKey = next
        target = CalculatorFocusTarget.KeypadKey(next)
        return next
    }

    /** Steps within the vertical toolbar strip (wrapping within the strip). */
    fun moveToolbar(frame: CalculatorFrame, delta: Int): CalculatorPresentationControl? {
        if (frame.controls.isEmpty()) return null
        val current = (target as? CalculatorFocusTarget.Toolbar)?.control
        val index = if (current == null) 0 else frame.controls.indexOf(current).coerceAtLeast(0)
        val next = frame.controls[Math.floorMod(index + delta, frame.controls.size)]
        target = CalculatorFocusTarget.Toolbar(next)
        return next
    }

    /** Ensures the current focus target stays valid when frame controls or keyboard setting change. */
    fun reconcile(frame: CalculatorFrame?, entryAllowed: Boolean) {
        if (frame == null) {
            target = null
            return
        }
        when (val current = target) {
            CalculatorFocusTarget.Entry -> if (!entryAllowed) {
                target = frame.controls.firstOrNull()?.let { CalculatorFocusTarget.Toolbar(it) }
            }
            is CalculatorFocusTarget.KeypadKey -> if (!entryAllowed) {
                target = frame.controls.firstOrNull()?.let { CalculatorFocusTarget.Toolbar(it) }
            }
            is CalculatorFocusTarget.Toolbar -> if (current.control !in frame.controls) {
                target = frame.controls.firstOrNull()?.let { CalculatorFocusTarget.Toolbar(it) }
                    ?: if (entryAllowed) CalculatorFocusTarget.Entry else null
            }
            null -> Unit
        }
    }

    private fun tabStops(frame: CalculatorFrame, entryAllowed: Boolean): List<CalculatorFocusTarget> = buildList {
        if (entryAllowed) {
            add(CalculatorFocusTarget.Entry)
            add(CalculatorFocusTarget.KeypadKey(lastKeypadKey))
        }
        frame.controls.forEach { add(CalculatorFocusTarget.Toolbar(it)) }
    }

    private fun currentStopIndex(stops: List<CalculatorFocusTarget>): Int {
        val current = target ?: return -1
        if (current is CalculatorFocusTarget.KeypadKey) {
            return stops.indexOfFirst { it is CalculatorFocusTarget.KeypadKey }
        }
        return stops.indexOf(current)
    }

    companion object {
        /**
         * Geometric 4-way navigation across all 50 physical keys, handling both 5-column rows and
         * the 3-key + plus-shaped D-pad region without dead ends.
         */
        fun adjacentKey(current: CalculatorKey, direction: KeypadDirection): CalculatorKey {
            val origin = CalculatorKeyLayout.hitbox(current)
            val originCx = origin.sourceX + origin.width / 2.0
            val originCy = origin.sourceY + origin.height / 2.0

            val candidates = CalculatorKeyLayout.keys.filter { other ->
                if (other.key == current) return@filter false
                val cx = other.sourceX + other.width / 2.0
                val cy = other.sourceY + other.height / 2.0
                when (direction) {
                    KeypadDirection.LEFT -> cx < originCx - 1.0
                    KeypadDirection.RIGHT -> cx > originCx + 1.0
                    KeypadDirection.UP -> cy < originCy - 1.0
                    KeypadDirection.DOWN -> cy > originCy + 1.0
                }
            }
            if (candidates.isEmpty()) return current

            // Prefer candidates aligned along the orthogonal band (same row for left/right,
            // same column for up/down), then choose the closest weighted Euclidean neighbor.
            fun isAligned(other: CalculatorKeyLayout.KeyHitbox): Boolean = when (direction) {
                KeypadDirection.LEFT, KeypadDirection.RIGHT ->
                    other.sourceY < origin.sourceY + origin.height &&
                        other.sourceY + other.height > origin.sourceY
                KeypadDirection.UP, KeypadDirection.DOWN ->
                    other.sourceX < origin.sourceX + origin.width &&
                        other.sourceX + other.width > origin.sourceX
            }

            fun score(other: CalculatorKeyLayout.KeyHitbox): Double {
                val cx = other.sourceX + other.width / 2.0
                val cy = other.sourceY + other.height / 2.0
                val dx = abs(cx - originCx)
                val dy = abs(cy - originCy)
                val primary = if (direction == KeypadDirection.LEFT || direction == KeypadDirection.RIGHT) dx else dy
                val secondary = if (direction == KeypadDirection.LEFT || direction == KeypadDirection.RIGHT) dy else dx
                val alignedPenalty = if (isAligned(other)) 0.0 else 400.0
                return alignedPenalty + primary + secondary * 2.5
            }

            return candidates.minByOrNull(::score)?.key ?: current
        }
    }
}
