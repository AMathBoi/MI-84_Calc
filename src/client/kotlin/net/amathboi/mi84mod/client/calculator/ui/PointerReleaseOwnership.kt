package net.amathboi.mi84mod.client.calculator.ui

/**
 * Tracks, per mouse button, whether the calculator (or its badge) consumed the press, so the host
 * container screen can skip only the matching release. Vanilla-origin gestures stay untouched.
 */
class PointerReleaseOwnership {
    private val ownedButtons = mutableSetOf<Int>()

    fun press(button: Int, ownedByCalculator: Boolean) {
        if (ownedByCalculator) ownedButtons.add(button) else ownedButtons.remove(button)
    }

    fun isOwned(button: Int): Boolean = button in ownedButtons

    /** True when this release belongs to a calculator-owned press and must not reach vanilla. */
    fun consumeRelease(button: Int): Boolean = ownedButtons.remove(button)
}
