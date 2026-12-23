package net.amathboi.mi84mod.client.calculator

/** The brackets `(`, `{` and `[` of a text: which are missing at its end, and which close nothing. */
internal object BracketCompletion {
    private const val OPENING = "({["
    private const val CLOSING = ")}]"

    /** Position of the first closing bracket without an opening one of its kind directly around it, or null. */
    fun misplaced(text: String): Int? = scan(text).second

    /**
     * [text] with every bracket that is still open at its end closed, the innermost first: `mean({1,2` becomes
     * `mean({1,2})`. A text with a [misplaced] bracket stays as it is, so that it is reported there.
     */
    fun completed(text: String): String {
        val (open, misplaced) = scan(text)
        return if (misplaced != null || open.isEmpty()) text else text + open.asReversed().joinToString("")
    }

    /** The same for a Home [entry], whose conversion belongs to all of it: `(.25►Frac` becomes `(.25)►Frac`. */
    fun completedEntry(entry: String): String = valueEnd(entry).let { completed(entry.substring(0, it)) + entry.substring(it) }

    /** The place in [entry] of a [position] in its completed text. What was added stands where the value ends. */
    fun placeIn(entry: String, position: Int): Int {
        val end = valueEnd(entry)
        return if (position <= end) position else maxOf(end, position - (completedEntry(entry).length - entry.length))
    }

    private fun valueEnd(entry: String): Int =
        entry.length - (CalculatorSymbol.conversions.firstOrNull { entry.endsWith(it.storage) }?.storage?.length ?: 0)

    /** The closing brackets that [text] still needs from the outermost on, and the first misplaced one. */
    private fun scan(text: String): Pair<List<Char>, Int?> {
        val open = mutableListOf<Char>()
        text.forEachIndexed { index, character ->
            val kind = OPENING.indexOf(character)
            if (kind >= 0) open += CLOSING[kind]
            else if (character in CLOSING && open.removeLastOrNull() != character) return open to index
        }
        return open to null
    }
}
