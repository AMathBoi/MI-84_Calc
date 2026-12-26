package net.amathboi.mi84mod.client.calculator

/** How [MathDisplay.CLASSIC] shows what is stored: on one line, with the names and signs that CATALOG has for it. */
object ClassicNotation {
    private val names = CalculatorTokenTable(
        listOf(CalculatorFunction.INDEXED_ROOT, CalculatorFunction.CUBE_ROOT, CalculatorFunction.SQUARE_ROOT, CalculatorFunction.NTH_ROOT)
    )

    /** The part of [expression] before [end], with the parentheses that the whole of it needs. */
    fun text(expression: String, end: Int = expression.length): String {
        val shown = StringBuilder()
        var position = 0
        while (position < end) {
            val token = ExpressionEditingTokens.templateStartingAt(expression, position)
            val fraction = token?.let(ExpressionEditingTokens::parseStructuredFraction)
            val name = names.startingAt(expression, position)
            when {
                token != null && fraction != null -> {
                    val after = expression.getOrNull(position + token.length)
                    val alone = expression.getOrNull(position - 1).let { it == null || it in BEFORE } && (after == null || after in AFTER)
                    shown.append(fraction(fraction).let { if (alone) it else "($it)" })
                    position += token.length
                }
                name != null && name.token != CalculatorFunction.NTH_ROOT -> {
                    shown.append(if (name.token == CalculatorFunction.SQUARE_ROOT) "√(" else name.token.display)
                    position += name.text.length
                }
                else -> {
                    val length = name?.text?.length ?: 1
                    shown.append(expression, position, position + length)
                    position += length
                }
            }
        }
        return shown.toString()
    }

    /** `1/2` or `3 1/2`. */
    private fun fraction(fraction: ExpressionEditingTokens.StructuredFraction): String {
        val (numerator, denominator) = fraction.fields.takeLast(2).map(::operand)
        return (if (fraction.mixedNumber) "${text(fraction.fields.first())} " else "") + "$numerator/$denominator"
    }

    /** One [field] of a fraction, in parentheses if it is more than a number or a name. */
    fun operand(field: String): String = text(field).let { if (field.length <= 1 || NUMBER.matches(field)) it else "($it)" }

    /** Neighbors that leave the value of `1/2` as it is. */
    private const val BEFORE = "([{,+-−*=≠<>≥≤"
    private const val AFTER = ")]},+-−*/=≠<>≥≤►"
    private val NUMBER = Regex("[0-9.]+")
}
