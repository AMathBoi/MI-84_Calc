package net.amathboi.mi84mod.client.calculator

/**
 * Tells the sign of a number from a subtraction in a text that the LCD draws. Both are stored, calculated and spoken as `-`.
 * What is drawn keeps `-` for the sign and has [SUBTRACTION] for the other, so that a piece of it, such as an exponent or a
 * wrapped line, still says which one it was. All three signs are equally wide in every LCD font, and every text keeps its length.
 */
object NegativeSign {
    /** The short raised sign of the LCD fonts, which Unicode does not have, in their private area. */
    const val SIGN = '\uE001'
    const val SUBTRACTION = '−'

    /** In an answer, `1E-5`. What is typed has EE there, and `E` is a variable. */
    private val exponentSign = Regex("(?<=[0-9.]E)-")

    /** [text] of an entry with its subtractions marked. Marked text stays as it is. */
    fun marked(text: String): String {
        if ('-' !in text) return text
        val marked = StringBuilder(text)
        text.indices.forEach { if (text[it] == '-' && subtracts(text, it)) marked[it] = SUBTRACTION }
        return marked.toString()
    }

    /** The same for an answer or another number that is not typed. */
    fun markedAnswer(text: String): String = marked(exponentSign.replace(text, SIGN.toString()))

    /** The end of an entry behind a value that [text] does not have. */
    fun markedAfterValue(text: String): String = marked(")$text").drop(1)

    /** What the LCD fonts draw for marked [text]. */
    fun drawn(text: String): String {
        if ('-' !in text) return text
        val drawn = StringBuilder(text)
        text.indices.forEach { if (text[it] == '-' && !isArrow(text, it)) drawn[it] = SIGN }
        return drawn.toString()
    }

    /** What the LCD fonts draw for an answer or another number that is not typed. */
    fun answer(text: String): String = drawn(markedAnswer(text))

    /** What the LCD fonts draw for a line of an entry. */
    fun entry(text: String): String = drawn(marked(text))

    private fun subtracts(text: String, position: Int): Boolean =
        !isArrow(text, position) && !text.startsWith(CalculatorSymbol.SCIENTIFIC_EXPONENT.storage, position - 2) &&
            ExpressionEditingTokens.endsOperandAt(text, position)

    /** The `-` of the store arrow. */
    private fun isArrow(text: String, position: Int): Boolean = text.startsWith(CalculatorSymbol.STORE.storage, position)
}
