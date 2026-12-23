package net.amathboi.mi84mod.client.calculator

/** One box of a derivative, integral or summation template. */
enum class CalculusBox {
    EXPRESSION,
    VARIABLE,
    /** Where the derivative is taken. */
    VALUE,
    LOWER,
    UPPER,
    /** The step of nDeriv( or the tolerance of fnInt(, which most calls leave out. */
    PRECISION
}

/**
 * The calls that open as templates. [arguments] is their stored order, [entryOrder] the order in which
 * Right goes through the boxes, and [rows] how the open template lays them out from top to bottom.
 */
enum class CalculusKind(
    val function: CalculatorFunction,
    val title: String,
    val arguments: List<CalculusBox>,
    val entryOrder: List<CalculusBox>,
    val rows: List<List<CalculusBox>>,
    val precisionLabel: String? = null
) {
    DERIVATIVE(
        CalculatorFunction.NUMERICAL_DERIVATIVE, "DERIVATIVE",
        listOf(CalculusBox.EXPRESSION, CalculusBox.VARIABLE, CalculusBox.VALUE, CalculusBox.PRECISION),
        listOf(CalculusBox.VARIABLE, CalculusBox.EXPRESSION, CalculusBox.VALUE, CalculusBox.PRECISION),
        listOf(
            listOf(CalculusBox.VARIABLE, CalculusBox.EXPRESSION), listOf(CalculusBox.VALUE), listOf(CalculusBox.PRECISION)
        ),
        precisionLabel = "step"
    ),
    INTEGRAL(
        CalculatorFunction.FUNCTION_INTEGRAL, "INTEGRAL",
        listOf(
            CalculusBox.EXPRESSION, CalculusBox.VARIABLE, CalculusBox.LOWER, CalculusBox.UPPER, CalculusBox.PRECISION
        ),
        listOf(
            CalculusBox.LOWER, CalculusBox.UPPER, CalculusBox.PRECISION, CalculusBox.EXPRESSION, CalculusBox.VARIABLE
        ),
        listOf(
            listOf(CalculusBox.UPPER), listOf(CalculusBox.EXPRESSION, CalculusBox.VARIABLE),
            listOf(CalculusBox.LOWER), listOf(CalculusBox.PRECISION)
        ),
        precisionLabel = "tol"
    ),
    SUMMATION(
        CalculatorFunction.SUMMATION, "SUMMATION",
        listOf(CalculusBox.EXPRESSION, CalculusBox.VARIABLE, CalculusBox.LOWER, CalculusBox.UPPER),
        listOf(CalculusBox.VARIABLE, CalculusBox.LOWER, CalculusBox.UPPER, CalculusBox.EXPRESSION),
        listOf(
            listOf(CalculusBox.UPPER), listOf(CalculusBox.EXPRESSION), listOf(CalculusBox.VARIABLE, CalculusBox.LOWER)
        )
    );

    /** A comma behind this box asks for the precision, where a typed call has it too. */
    val lastRequired: CalculusBox get() = arguments.last { it != CalculusBox.PRECISION }

    companion object {
        /** The template a menu row or CATALOG entry that pastes [text] stands for. */
        fun openedBy(text: String): CalculusKind? = entries.firstOrNull { it.function.entryText == text }
    }
}

/**
 * Reads and writes the stored text of the calculus templates, which is the call the evaluator reads and
 * older versions saved. Any box may be empty. A call that has no boxes for what it holds, such as one with
 * a missing argument, stays ordinary text.
 */
object CalculusNotation {
    data class Call(val kind: CalculusKind, internal val fields: Map<CalculusBox, TemplateNotation.Field>) {
        fun text(box: CalculusBox): String = fields[box]?.text.orEmpty()
        val precision: String? get() = fields[CalculusBox.PRECISION]?.text
    }

    fun occursIn(expression: String): Boolean = expression.indices.any { startingAt(expression, it) != null }

    /** The complete call at [position], or null. */
    fun startingAt(expression: String, position: Int): String? {
        val kind = CalculusKind.entries.firstOrNull { expression.startsWith(it.function.entryText, position) } ?: return null
        val token = ExpressionEditingTokens.callAt(expression, position, kind.function.entryText) ?: return null
        return token.takeIf { parse(kind, it) != null }
    }

    /** The boxes of [token], or null when it is not one well-formed call. */
    fun parse(token: String): Call? =
        if (startingAt(token, 0) != token) null
        else CalculusKind.entries.firstNotNullOf { if (token.startsWith(it.function.entryText)) parse(it, token) else null }

    private fun parse(kind: CalculusKind, token: String): Call? {
        val arguments = TemplateNotation.arguments(token, kind.function.entryText.length)
        if (arguments.size !in kind.function.realArguments!!) return null
        val fields = kind.arguments.zip(arguments).toMap()
        return Call(kind, fields).takeIf {
            isVariable(it.text(CalculusBox.VARIABLE)) && it.precision?.isBlank() != true
        }
    }

    /** The variable box holds one letter or nothing. */
    fun isVariable(text: String): Boolean =
        text.isEmpty() || text.length == 1 && CalculatorVariable.fromSymbol(text.single()) != null

    /** The call with [texts] in its boxes, each closed so that it cannot reach into its neighbours. */
    fun text(kind: CalculusKind, texts: Map<CalculusBox, String>): String =
        kind.arguments.filter { it != CalculusBox.PRECISION || !texts[it].isNullOrBlank() }
            .joinToString(",", kind.function.entryText, ")") { TemplateNotation.closed(texts[it].orEmpty()) }
}
