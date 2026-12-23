package net.amathboi.mi84mod.client.calculator

/**
 * Reads and writes `piecewise(value,condition,value,condition,…)`, the stored text of one to five
 * pieces. A field may be empty; it is an error only once its piece is evaluated.
 */
object PiecewiseNotation {
    const val MAXIMUM_PIECES = 5
    private val opener = CalculatorFunction.PIECEWISE.entryText

    fun occursIn(expression: String): Boolean = opener in expression

    /** The complete template at [position], or null. */
    fun startingAt(expression: String, position: Int): String? =
        if (expression.startsWith(opener, position)) ExpressionEditingTokens.templateStartingAt(expression, position) else null

    /** Alternating values and conditions of [token], or null when it is not one well-formed template. */
    internal fun fields(token: String): List<TemplateNotation.Field>? {
        if (startingAt(token, 0) != token) return null
        val fields = TemplateNotation.arguments(token, opener.length)
        return fields.takeIf { it.size % 2 == 0 && it.size / 2 in 1..MAXIMUM_PIECES }
    }

    /** The template of [fields], each closed so that it cannot reach into its neighbours. */
    fun text(fields: List<String>): String =
        fields.joinToString(",", opener, ")", transform = TemplateNotation::closed)
}
