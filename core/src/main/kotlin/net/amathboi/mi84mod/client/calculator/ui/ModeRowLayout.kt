package net.amathboi.mi84mod.client.calculator.ui

/** One LCD line of a wrapped Mode row: its text and the options that start on it. */
data class ModeRowLine(val text: String, val indent: Int, val options: List<ModeRowOption>)

/** An option's character span within its line's [ModeRowLine.text]. */
data class ModeRowOption(val optionIndex: Int, val start: Int, val end: Int)

/**
 * Wraps a Mode row (`Category: opt opt ...`) onto as many LCD lines as needed so that no option is
 * clipped by the glass. Continuation lines align under the first option when every option fits
 * there, otherwise they use a small fixed indent. Widths come from [measure] (the LCD face).
 */
object ModeRowLayout {
    const val FALLBACK_INDENT = 6

    fun wrap(
        label: String,
        options: List<String>,
        availableWidth: Int,
        measure: (String) -> Int
    ): List<ModeRowLine> = wrap(label, options, availableWidth, trailingGap = 1, measure = measure)

    fun wrap(
        label: String,
        options: List<String>,
        availableWidth: Int,
        trailingGap: Int,
        measure: (String) -> Int
    ): List<ModeRowLine> {
        val prefix = "$label: "
        val labelWidth = measure(prefix)
        val alignedFits = options.all { labelWidth + ink(measure, it, trailingGap) <= availableWidth }
        val indent = if (alignedFits) labelWidth else FALLBACK_INDENT
        val lines = mutableListOf<ModeRowLine>()
        var text = prefix
        var lineIndent = 0
        var spans = mutableListOf<ModeRowOption>()
        options.forEachIndexed { index, option ->
            val separator = if (spans.isEmpty()) "" else " "
            val candidate = text + separator + option
            if (spans.isNotEmpty() && lineIndent + ink(measure, candidate, trailingGap) > availableWidth) {
                lines += ModeRowLine(text, lineIndent, spans)
                text = ""
                lineIndent = indent
                spans = mutableListOf()
            }
            val start = text.length + if (spans.isEmpty()) 0 else 1
            text = if (spans.isEmpty()) text + option else "$text $option"
            spans += ModeRowOption(index, start, text.length)
        }
        lines += ModeRowLine(text, lineIndent, spans)
        return lines
    }

    /** Visible ink width: pixel advances include one trailing gap; clean TTF advances do not. */
    private fun ink(measure: (String) -> Int, text: String, trailingGap: Int): Int =
        (measure(text) - trailingGap).coerceAtLeast(0)

    /** First line to show so that lines [selectedFirst]..[selectedLast] are visible. */
    fun firstVisibleLine(totalLines: Int, visibleLines: Int, selectedFirst: Int, selectedLast: Int): Int {
        val maxFirst = (totalLines - visibleLines).coerceAtLeast(0)
        val centered = selectedFirst - (visibleLines - (selectedLast - selectedFirst + 1)) / 2
        return centered.coerceIn(0, maxFirst)
    }
}
