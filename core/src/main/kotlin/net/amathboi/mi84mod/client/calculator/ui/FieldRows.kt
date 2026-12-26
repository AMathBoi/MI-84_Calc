package net.amathboi.mi84mod.client.calculator.ui

/** The rows of a list of fields that fit on the LCD, where one with a fraction is taller than the others. */
object FieldRows {
    /** Whole rows from as far up as the [selected] one can still be seen; that one always, even if it is too tall. */
    fun around(selected: Int, heights: List<Int>, available: Int): IntRange {
        val first = (0..selected).firstOrNull { heights.subList(it, selected + 1).sum() <= available } ?: selected
        val last = (selected..heights.lastIndex).lastOrNull { heights.subList(first, it + 1).sum() <= available } ?: selected
        return first..last
    }
}
