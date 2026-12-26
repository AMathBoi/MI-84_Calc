package net.amathboi.mi84mod.client.calculator.ui

/**
 * The LCD rows of a list answer such as `{1 2.5 3}`. A row ends only between two elements, so a number is never
 * read as two. Only a complex element can be wider than a row. It then starts a row of its own and is continued
 * after its middle sign or its `e^(`, which cannot end an element, so the row shows that more follows.
 */
class ListAnswerLines(
    private val fits: (String) -> Boolean,
    private val height: (String) -> Int
) {
    /** One row and how many elements are complete at its end. */
    private class Row(val text: String, val elements: Int)

    /**
     * The rows of [text] in [room]. When they need more, or when [text] is only the start of the list, the last row ends in `...`
     * after a whole element. Without room for one row all are returned, for a caller that hides them.
     */
    fun of(text: String, room: Int, isStart: Boolean = false): List<String> {
        val elements = text.split(' ')
        val rows = rows(elements)
        var left = room
        val visible = rows.takeWhile { row -> height(row.text).let { left -= it; left >= 0 } }
        if (visible.isEmpty() || visible.size == rows.size && !isStart) return rows.map(Row::text)
        return (visible.last().elements downTo 1).firstNotNullOfOrNull { count ->
            rows(elements.take(count) + ENDING).map(Row::text).takeIf { it.sumOf(height) <= room }
        } ?: listOf("{ $ENDING")
    }

    private fun rows(elements: List<String>): List<Row> {
        val rows = mutableListOf<Row>()
        elements.forEachIndexed { index, element ->
            val extended = rows.lastOrNull()?.let { "${it.text} $element" }
            if (extended != null && fits(extended)) {
                rows[rows.lastIndex] = Row(extended, index + 1)
            } else {
                val parts = if (fits(element)) listOf(element) else parts(element)
                parts.forEachIndexed { at, part -> rows += Row(part, if (at == parts.lastIndex) index + 1 else index) }
            }
        }
        return rows
    }

    private fun parts(element: String): List<String> {
        val parts = mutableListOf<String>()
        element.split(CONTINUES).forEach { piece ->
            val extended = parts.lastOrNull()?.plus(piece)
            if (extended != null && fits(extended)) parts[parts.lastIndex] = extended else parts += piece
        }
        return parts
    }

    private companion object {
        const val ENDING = "..."

        /** After a sign that joins two parts, which the one of an exponent or a first sign does not, and after `e^(`. */
        val CONTINUES = Regex("(?<=[0-9)][+-])|(?<=e\\^\\()")
    }
}
