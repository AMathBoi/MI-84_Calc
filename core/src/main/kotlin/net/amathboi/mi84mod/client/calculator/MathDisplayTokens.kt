package net.amathboi.mi84mod.client.calculator

/** Structured LCD-only views of linear evaluator tokens. Raw expressions remain unchanged. */
sealed interface MathDisplayToken {
    val start: Int
    val endExclusive: Int

    data class Fraction(
        override val start: Int,
        override val endExclusive: Int,
        val whole: String?,
        val numerator: String,
        val denominator: String
    ) : MathDisplayToken

    data class Root(
        override val start: Int,
        override val endExclusive: Int,
        val radicand: String,
        val index: String?,
        val fieldOrder: RootFieldOrder,
        val secondFieldEntered: Boolean,
        val complete: Boolean
    ) : MathDisplayToken

    /** Values with their conditions. */
    data class Piecewise(
        override val start: Int,
        override val endExclusive: Int,
        val pieces: List<Pair<String, String>>
    ) : MathDisplayToken

    /** A complete nDeriv(, fnInt( or Σ( call. */
    data class Calculus(
        override val start: Int,
        override val endExclusive: Int,
        val text: String,
        val call: CalculusNotation.Call
    ) : MathDisplayToken

    data class Combinatoric(
        override val start: Int,
        override val endExclusive: Int,
        val leftOperand: String,
        val operator: Char,
        val rightOperand: String,
        val rightOperandEntered: Boolean,
        val complete: Boolean,
        /** An empty operand is a gap to fill, unless its text is drawn outside the notation. */
        val leftMissing: Boolean = leftOperand.isEmpty(),
        val rightMissing: Boolean = rightOperand.isEmpty()
    ) : MathDisplayToken

    /** An exponent, raised over the line: that of a box `^(3)` without its parentheses, or that of `²`, `³` or `⁻¹`. */
    data class Power(
        override val start: Int,
        override val endExclusive: Int,
        val exponent: String
    ) : MathDisplayToken

    /** A typed matrix. */
    data class Matrix(override val start: Int, override val endExclusive: Int, val rows: List<List<String>>) : MathDisplayToken

    /** Parentheses around a [content] with a matrix, which are as tall as it. */
    data class Parentheses(override val start: Int, override val endExclusive: Int, val content: String) : MathDisplayToken
}

enum class RootFieldOrder {
    RADICAND_ONLY,
    RADICAND_THEN_INDEX,
    INDEX_THEN_RADICAND
}

enum class MathCursorField {
    ROOT_INDEX,
    COMBINATORIC_OPERAND
}

/** Finds the first fraction, radical, permutation, combination, piecewise, calculus or power presentation token. */
object MathDisplayTokens {
    private data class FunctionKind(
        val function: CalculatorFunction,
        val type: Type
    ) {
        val name: String get() = function.storage
    }

    private enum class Type {
        FRACTION,
        MIXED,
        SQUARE_ROOT,
        CUBE_ROOT,
        NTH_ROOT,
        INDEXED_ROOT,
        PERMUTATION,
        COMBINATION,
        PIECEWISE
    }

    private val functions = listOf(
        FunctionKind(CalculatorFunction.CUBE_ROOT, Type.CUBE_ROOT),
        FunctionKind(CalculatorFunction.NTH_ROOT, Type.NTH_ROOT),
        FunctionKind(CalculatorFunction.INDEXED_ROOT, Type.INDEXED_ROOT),
        FunctionKind(CalculatorFunction.MIXED_FRACTION, Type.MIXED),
        FunctionKind(CalculatorFunction.SQUARE_ROOT, Type.SQUARE_ROOT),
        FunctionKind(CalculatorFunction.FRACTION, Type.FRACTION),
        FunctionKind(CalculatorFunction.PERMUTATION, Type.PERMUTATION),
        FunctionKind(CalculatorFunction.COMBINATION, Type.COMBINATION),
        FunctionKind(CalculatorFunction.PIECEWISE, Type.PIECEWISE)
    )

    /** Functions the LCD draws as templates, whose closing `)` is not a visible character. */
    val structuredFunctions: Set<CalculatorFunction> = functions.mapTo(mutableSetOf()) { it.function }

    private val cursorFieldFunctions = CalculatorTokenTable(
        listOf(
            CalculatorFunction.NTH_ROOT,
            CalculatorFunction.INDEXED_ROOT,
            CalculatorFunction.PERMUTATION,
            CalculatorFunction.COMBINATION
        )
    )

    private val powerSigns = CalculatorSymbol.powerSigns.map { (sign, exponent) -> sign.storage to exponent.toString() }

    /** Names with a raised sign of their own, as `sin⁻¹(` is stored and `³√(` is shown. */
    private val raisedNames = CalculatorFunction.entries.flatMap { listOf(it.entryText, it.display) }
        .filter { name -> powerSigns.any { (sign, _) -> sign in name } }.distinct()

    /** The exponent that is raised at [position]. One without a box of its own is not; see [PowerNotation.boxed]. */
    fun powerAt(expression: String, position: Int): MathDisplayToken.Power? {
        powerSigns.firstOrNull { (sign, _) -> expression.startsWith(sign, position) }
            ?.let { (sign, exponent) -> return MathDisplayToken.Power(position, position + sign.length, exponent) }
        val box = PowerNotation.boxAt(expression, position) ?: return null
        return MathDisplayToken.Power(position, minOf(box.end + 1, expression.length), expression.substring(box.start, box.end))
    }

    /** The first raised exponent, where it is the only notation. */
    fun firstPowerIn(expression: String): MathDisplayToken.Power? {
        if ('^' !in expression && powerSigns.none { (sign, _) -> sign in expression }) return null
        var nameEnd = 0
        expression.indices.forEach { start ->
            raisedNames.firstOrNull { expression.startsWith(it, start) }?.let { nameEnd = start + it.length }
            if (start >= nameEnd) powerAt(expression, start)?.let { return it }
        }
        return null
    }

    /**
     * [continued] says that [expression] follows notation already drawn, such as a root. Without [calculus],
     * derivatives, integrals and sums are the text they are stored as; without [powers], exponents are, and without
     * [grids], typed matrices.
     */
    fun firstIn(
        expression: String,
        continued: Boolean = false,
        calculus: Boolean = false,
        powers: Boolean = false,
        grids: Boolean = false
    ): MathDisplayToken? {
        val counting = countingIn(expression, continued, calculus).firstOrNull()
        val power = if (powers) firstPowerIn(expression) else null
        val hasGrid = grids && MatrixNotation.occursIn(expression)
        expression.indices.forEach { start ->
            if (start == counting?.start) return counting
            if (start == power?.start) return power
            if (hasGrid) gridAt(expression, start)?.let { return it }
            if (calculus) CalculusNotation.startingAt(expression, start)?.let {
                return MathDisplayToken.Calculus(start, start + it.length, it, CalculusNotation.parse(it)!!)
            }
            functions.firstOrNull { function ->
                expression.startsWith("${function.name}(", start)
            }?.let { function ->
                parse(expression, start, function)?.let { return it }
            }
        }
        return null
    }

    /** The first raised exponent or typed matrix, where these are the only notation. */
    fun firstSmallIn(expression: String, grids: Boolean): MathDisplayToken? {
        val power = firstPowerIn(expression)
        if (!grids || !MatrixNotation.occursIn(expression)) return power
        return (0 until (power?.start ?: expression.length)).firstNotNullOfOrNull { gridAt(expression, it) } ?: power
    }

    /** A matrix at [position], or parentheses there with one in them. */
    private fun gridAt(expression: String, position: Int): MathDisplayToken? {
        if (expression[position] == '(') {
            val close = matchingClose(expression, position) ?: return null
            val content = expression.substring(position + 1, close)
            return if (MatrixNotation.occursIn(content)) MathDisplayToken.Parentheses(position, close + 1, content) else null
        }
        val grid = MatrixNotation.gridAt(expression, position) ?: return null
        return MathDisplayToken.Matrix(position, grid.endExclusive, grid.rows.map { row -> row.map { expression.substring(it.start, it.end) } })
    }

    /** The matrix, or the parentheses with one in them, right before [position]. */
    fun gridEndingAt(expression: String, position: Int): MathDisplayToken? {
        val start = if (expression.getOrNull(position - 1) == ')') {
            (0 until position).firstOrNull { expression[it] == '(' && matchingClose(expression, it) == position - 1 }
                ?.takeIf { open -> expression.getOrNull(open - 1) != '^' && functions.none { expression.startsWith("${it.name}(", open - it.name.length) } }
        } else {
            MatrixNotation.endingAt(expression, position)?.start
        }
        return start?.let { gridAt(expression, it) }
    }

    /** Start of the lowered left operand that holds [cursor], up to and including its nPr/nCr sign. */
    fun countingLeftOperandAt(expression: String, cursor: Int, calculus: Boolean = false): Int? =
        if (functionFieldAt(expression, cursor) != null) null
        else countingIn(expression, calculus = calculus).firstOrNull {
            cursor in it.start..it.start + it.leftOperand.length && (it.leftMissing || it.leftOperand.isNotEmpty())
        }?.start

    /**
     * Infix nPr and nCr signs with the operands the evaluator gives them. An operand that itself
     * needs notation is drawn full size beside the sign and left out of the token.
     */
    private fun countingIn(
        expression: String,
        continued: Boolean = false,
        calculus: Boolean = false
    ): List<MathDisplayToken.Combinatoric> {
        if (expression.none { CalculatorSymbol.countingOperator(it) != null }) return emptyList()
        val result = mutableListOf<MathDisplayToken.Combinatoric>()
        var index = 0
        var operandStart: Int? = null
        var afterOperand = false
        while (index < expression.length) {
            val sign = CalculatorSymbol.countingOperator(expression[index])
            val end = if (sign == null) operandEnd(expression, index) else index
            when {
                sign != null -> {
                    val rightEnd = operandEnd(expression, index + 1)
                        .takeIf { isPlain(expression, index + 1, it, calculus) } ?: (index + 1)
                    val start = operandStart ?: index
                    result += MathDisplayToken.Combinatoric(
                        start,
                        rightEnd,
                        expression.substring(start, index),
                        if (sign == CalculatorSymbol.PERMUTATIONS) 'P' else 'C',
                        expression.substring(index + 1, rightEnd),
                        rightOperandEntered = true,
                        complete = false,
                        leftMissing = !ExpressionEditingTokens.endsOperandAt(expression, index) &&
                            !(continued && index == 0),
                        rightMissing = operandEnd(expression, index + 1) == index + 1
                    )
                    index = rightEnd
                    operandStart = null
                    afterOperand = rightEnd > result.last().start + result.last().leftOperand.length + 1
                }
                afterOperand && expression[index] == '-' -> {
                    index++
                    afterOperand = false
                }
                end == index -> {
                    afterOperand = expression[index] == ')'
                    index++
                }
                CalculatorSymbol.countingOperator(expression.getOrNull(end)) != null &&
                    isPlain(expression, index, end, calculus) -> {
                    operandStart = index
                    index = end
                }
                else -> {
                    // Look inside the operand's first group; without one there is nothing to find in it.
                    val group = expression.indexOf('(', index).takeIf { it in index until end }
                    index = group?.plus(1) ?: end
                    afterOperand = group == null
                }
            }
        }
        return result
    }

    private fun isPlain(expression: String, start: Int, end: Int, calculus: Boolean): Boolean =
        (start until end).none { index ->
            calculus && CalculusNotation.startingAt(expression, index) != null ||
            CalculatorSymbol.countingOperator(expression[index]) != null ||
                functions.any { expression.startsWith(it.function.entryText, index) }
        }

    /** End of the signed power starting at [start], as the evaluator reads it; [start] if none does. */
    private fun operandEnd(expression: String, start: Int, primaryEnd: (String, Int) -> Int = ::primaryEnd): Int {
        var index = start
        while (expression.getOrNull(index) == '-') index++
        val primary = primaryEnd(expression, index)
        if (primary == index) return index
        index = primary
        while (true) index += POSTFIX_SIGNS.firstOrNull { expression.startsWith(it, index) }?.length ?: break
        return if (expression.getOrNull(index) == '^') operandEnd(expression, index + 1, primaryEnd) else index
    }

    /** The same where the value may also be a matrix or one of its elements. */
    internal fun powerEnd(expression: String, start: Int): Int = operandEnd(expression, start) { text, position ->
        fun elementEnd(name: Int): Int {
            val close = if (text.getOrNull(name) == '(') matchingClose(text, name) else null
            return if (close != null && topLevelComma(text, name + 1, close) != null) close + 1 else name
        }
        when {
            CalculatorMatrixName.fromSymbol(text.getOrNull(position)) != null -> elementEnd(position + 1)
            text.startsWith(CalculatorSymbol.ANSWER.storage, position) -> elementEnd(position + CalculatorSymbol.ANSWER.storage.length)
            text.getOrNull(position) == '[' -> matrixEnd(text, position)
            else -> primaryEnd(text, position)
        }
    }

    private fun matrixEnd(expression: String, start: Int): Int {
        var depth = 0
        for (index in start until expression.length) when (expression[index]) {
            '[' -> depth++
            ']' -> if (--depth == 0) return index + 1
        }
        return expression.length
    }

    private fun primaryEnd(expression: String, start: Int): Int {
        fun digitsEnd(from: Int): Int {
            var index = from
            while (expression.getOrNull(index)?.let { it.isDigit() || it == '.' } == true) index++
            return index
        }
        DmsNotation.literalEnd(expression, start)?.let { return it }
        val number = digitsEnd(start)
        if (number > start) {
            val exponent = CalculatorSymbol.SCIENTIFIC_EXPONENT.storage
            if (!expression.startsWith(exponent, number)) return number
            val digits = number + exponent.length
            return digitsEnd(if (expression.getOrNull(digits) == '-') digits + 1 else digits)
        }
        fun groupEnd(open: Int) = matchingClose(expression, open)?.plus(1) ?: expression.length
        CalculatorTokens.namedVariableNames.startingAt(expression, start)?.let { (name, text) ->
            val end = start + text.length
            return if (name is CalculatorEquationName && expression.getOrNull(end) == '(') groupEnd(end) else end
        }
        listNameEnd(expression, start)?.let { return if (expression.getOrNull(it) == '(') groupEnd(it) else it }
        functionOpeners.startingAt(expression, start)?.let { return groupEnd(start + it.text.lastIndex) }
        return when {
            expression.startsWith(CalculatorSymbol.ANSWER.storage, start) ->
                start + CalculatorSymbol.ANSWER.storage.length
            expression.startsWith(CalculatorSymbol.RANDOM.storage, start) ->
                start + CalculatorSymbol.RANDOM.storage.length
            expression.getOrNull(start) == '(' -> groupEnd(start)
            expression.getOrNull(start) == '{' ->
                expression.indexOf('}', start).let { if (it < 0) expression.length else it + 1 }
            expression.getOrNull(start)?.let {
                it.toString() in CONSTANTS || CalculatorVariable.fromSymbol(it) != null || CalculatorStatisticsVariable.fromSymbol(it) != null
            } == true -> start + 1
            else -> start
        }
    }

    private fun listNameEnd(expression: String, start: Int): Int? {
        CalculatorListName.entries.firstOrNull { expression.startsWith(it.storage, start) }?.let { return start + it.storage.length }
        if (expression.getOrNull(start) != '@') return null
        return start + 1 + expression.drop(start + 1).takeWhile { it in 'A'..'Z' }.length
    }

    private val functionOpeners = CalculatorTokenTable(CalculatorFunction.entries)
    private val POSTFIX_SIGNS =
        (listOf(CalculatorSymbol.DEGREE, CalculatorSymbol.RADIAN, CalculatorSymbol.FACTORIAL) + CalculatorSymbol.powerSigns.keys).map { it.storage }
    private val CONSTANTS =
        listOf(CalculatorSymbol.PI, CalculatorSymbol.EULER, CalculatorSymbol.IMAGINARY_UNIT).map { it.storage }

    fun incompleteEndingAt(expression: String, endExclusive: Int): MathDisplayToken? {
        if (endExclusive !in 0..expression.length) return null
        val prefix = expression.substring(0, endExclusive)
        var result: MathDisplayToken? = null
        prefix.indices.forEach { start ->
            functions.firstOrNull { function ->
                prefix.startsWith("${function.name}(", start)
            }?.let { function ->
                val token = parse(prefix, start, function)
                if (token != null && !isComplete(token) && token.endExclusive == prefix.length) {
                    result = token
                }
            }
        }
        return result
    }

    fun cursorFieldAt(expression: String, cursor: Int, calculus: Boolean = false): MathCursorField? =
        functionFieldAt(expression, cursor)
            ?: MathCursorField.COMBINATORIC_OPERAND.takeIf {
                countingIn(expression, calculus = calculus).any { token ->
                    val sign = token.start + token.leftOperand.length
                    cursor in token.start..sign ||
                        (cursor in sign + 1..token.endExclusive &&
                            (cursor < token.endExclusive || token.rightMissing ||
                                (cursor == expression.length && token.rightOperand.isNotEmpty())))
                }
            }

    /** The lowered or raised field of a function template at [cursor]. */
    private fun functionFieldAt(expression: String, cursor: Int): MathCursorField? {
        if (cursor !in 0..expression.length) return null
        var result: MathCursorField? = null
        var latestStart = -1
        expression.indices.forEach { start ->
            val (function, opener) = cursorFieldFunctions.startingAt(expression, start)
                ?: return@forEach
            val openIndex = start + opener.lastIndex
            val closeIndex = matchingClose(expression, openIndex) ?: expression.length
            val contentStart = openIndex + 1
            if (cursor !in contentStart..closeIndex || start < latestStart) return@forEach
            val commaIndex = topLevelComma(expression, contentStart, closeIndex)
            val field = when (function) {
                CalculatorFunction.PERMUTATION, CalculatorFunction.COMBINATION ->
                    MathCursorField.COMBINATORIC_OPERAND
                CalculatorFunction.INDEXED_ROOT ->
                    if (commaIndex == null || cursor <= commaIndex) MathCursorField.ROOT_INDEX
                    else null
                CalculatorFunction.NTH_ROOT ->
                    if (commaIndex != null && cursor > commaIndex) MathCursorField.ROOT_INDEX
                    else null
                else -> null
            }
            if (field != null) {
                latestStart = start
                result = field
            }
        }
        return result
    }

    private fun parse(
        expression: String,
        start: Int,
        function: FunctionKind
    ): MathDisplayToken? {
        if (function.type == Type.PIECEWISE) {
            val token = PiecewiseNotation.startingAt(expression, start) ?: return null
            val fields = PiecewiseNotation.fields(token) ?: return null
            return MathDisplayToken.Piecewise(
                start, start + token.length, fields.chunked(2).map { (value, condition) -> value.text to condition.text }
            )
        }
        val openIndex = start + function.name.length
        val closeIndex = matchingClose(expression, openIndex)
        val complete = closeIndex != null
        val endExclusive = closeIndex?.plus(1) ?: expression.length
        val argumentEnd = closeIndex ?: expression.length
        val arguments = splitTopLevelArguments(expression.substring(openIndex + 1, argumentEnd))

        return when (function.type) {
            Type.FRACTION, Type.MIXED -> {
                if (!complete) return null
                val expectedSize = if (function.type == Type.MIXED) 3 else 2
                if (arguments.size != expectedSize) return null
                MathDisplayToken.Fraction(
                    start,
                    endExclusive,
                    arguments.getOrNull(0).takeIf { function.type == Type.MIXED },
                    arguments[if (function.type == Type.MIXED) 1 else 0],
                    arguments[if (function.type == Type.MIXED) 2 else 1]
                )
            }
            Type.SQUARE_ROOT, Type.CUBE_ROOT -> {
                if (arguments.size != 1) return null
                MathDisplayToken.Root(
                    start,
                    endExclusive,
                    arguments.single(),
                    if (function.type == Type.CUBE_ROOT) "3" else null,
                    RootFieldOrder.RADICAND_ONLY,
                    secondFieldEntered = false,
                    complete
                )
            }
            Type.NTH_ROOT -> {
                if (arguments.size > 2) return null
                MathDisplayToken.Root(
                    start,
                    endExclusive,
                    arguments.firstOrNull().orEmpty(),
                    arguments.getOrNull(1).orEmpty(),
                    RootFieldOrder.RADICAND_THEN_INDEX,
                    secondFieldEntered = arguments.size == 2,
                    complete
                )
            }
            Type.INDEXED_ROOT -> {
                if (arguments.size > 2) return null
                MathDisplayToken.Root(
                    start,
                    endExclusive,
                    arguments.getOrNull(1).orEmpty(),
                    arguments.firstOrNull().orEmpty(),
                    RootFieldOrder.INDEX_THEN_RADICAND,
                    secondFieldEntered = arguments.size == 2,
                    complete
                )
            }
            Type.PERMUTATION, Type.COMBINATION -> {
                if (arguments.size > 2) return null
                MathDisplayToken.Combinatoric(
                    start,
                    endExclusive,
                    arguments.firstOrNull().orEmpty(),
                    if (function.type == Type.PERMUTATION) 'P' else 'C',
                    arguments.getOrNull(1).orEmpty(),
                    rightOperandEntered = arguments.size == 2,
                    complete
                )
            }
            Type.PIECEWISE -> null
        }
    }

    private fun isComplete(token: MathDisplayToken): Boolean = when (token) {
        is MathDisplayToken.Fraction, is MathDisplayToken.Piecewise, is MathDisplayToken.Calculus, is MathDisplayToken.Power,
        is MathDisplayToken.Matrix, is MathDisplayToken.Parentheses -> true
        is MathDisplayToken.Root -> token.complete
        is MathDisplayToken.Combinatoric -> token.complete
    }

    private fun matchingClose(expression: String, openIndex: Int): Int? {
        var depth = 0
        for (index in openIndex until expression.length) {
            when (expression[index]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return index
                }
            }
        }
        return null
    }

    private fun topLevelComma(
        expression: String,
        contentStart: Int,
        contentEnd: Int
    ): Int? {
        var depth = 0
        for (index in contentStart until contentEnd) {
            when (expression[index]) {
                '(', '[' -> depth++
                ')', ']' -> depth--
                ',' -> if (depth == 0) return index
            }
        }
        return null
    }

    private fun splitTopLevelArguments(arguments: String): List<String> {
        val result = mutableListOf<String>()
        var depth = 0
        var start = 0
        arguments.forEachIndexed { index, character ->
            when (character) {
                '(', '{', '[' -> depth++
                ')', '}', ']' -> depth--
                ',' -> if (depth == 0) {
                    result += arguments.substring(start, index)
                    start = index + 1
                }
            }
        }
        result += arguments.substring(start)
        return result
    }
}
