package net.amathboi.mi84mod.client.calculator.ui

/**
 * Calculator typography style. [PIXEL] preserves the default Block Classic pixel-bitmap shell
 * legends and pixel LCD faces unchanged. [CLEAN] renders bundled non-pixel TrueType typography
 * across brand, version, normal/2nd/Alpha key legends, and all LCD surfaces while keeping the
 * identical Block Classic pixel-art case, bevels, LCD bounds, and 50 physical hitboxes.
 *
 * [id] is the stable value stored in the UI preference file; missing or unknown values default to
 * [DEFAULT].
 */
enum class CalculatorTypography(val id: String) {
    PIXEL("pixel"),
    CLEAN("clean");

    companion object {
        val DEFAULT = PIXEL

        fun fromId(id: String?): CalculatorTypography =
            entries.firstOrNull { it.id == id?.trim()?.lowercase() } ?: DEFAULT
    }
}
