package net.amathboi.mi84mod.client.calculator

/** Shared recognition for structured editor tokens whose visible width differs from raw storage. */
object ExpressionEditingTokens {
    data class StructuredFraction(val mixedNumber: Boolean, val fields: List<String>)
    data class TextEdit(val text: String, val cursor: Int)

    /** Tokens the Home cursor crosses, overwrites and forward-deletes as one unit. */
    private val homeTokens: List<CalculatorToken> =
        CalculatorFunction.entries - CalculatorFunction.RANDOM_LIST + CalculatorSymbol.booleanOperators + CalculatorSymbol.conversions +
            CalculatorTokens.namedVariables + CalculatorListName.entries +
            listOf(
                CalculatorSymbol.TEN_POWER,
                CalculatorSymbol.EULER_POWER,
                CalculatorSymbol.ANSWER,
                CalculatorSymbol.RANDOM,
                CalculatorSymbol.CLEAR_LISTS,
                CalculatorSymbol.CLEAR_DRAWINGS,
                CalculatorSymbol.SCIENTIFIC_EXPONENT,
                CalculatorSymbol.RECIPROCAL
            ) + CalculatorSymbol.modeCommands.keys + CalculatorSymbol.FIXED_DECIMALS + CalculatorSymbol.functionSwitches +
            CalculatorSymbol.coordinateCommands.keys
    private val homeTokenTable = CalculatorTokenTable(homeTokens)

    /** Those that also the cursor of Y=, WINDOW and the other lines crosses as one unit. */
    private val lineTokenTable = CalculatorTokenTable(CalculatorTokens.namedVariables + CalculatorSymbol.RECIPROCAL)

    /** Backspace additionally treats the store arrow as a unit in every editor. */
    private val backspaceTokenTable = CalculatorTokenTable(homeTokens + CalculatorSymbol.STORE)

    private val fractions = listOf(CalculatorFunction.FRACTION, CalculatorFunction.MIXED_FRACTION)
    private val fractionTokenTable = CalculatorTokenTable(fractions)

    /** Completed templates that every editor treats as one structured unit. */
    private val templateTokenTable = CalculatorTokenTable(fractions + CalculatorFunction.PIECEWISE)

    private val comparisons = CalculatorSymbol.relations + CalculatorSymbol.booleanOperators

    /** Every spelling that two neighbouring pieces of text could form by accident. */
    private val nameTable = CalculatorTokenTable(CalculatorTokens.all - CalculatorSymbol.TEN_POWER)

    /** The unit under the Home cursor: a completed fraction template or one vocabulary token. */
    fun homeTokenStartingAt(expression: String, position: Int): String? =
        templateStartingAt(expression, position)
            ?: homeTokenTable.startingAt(expression, position)?.text

    fun homeTokenEndingAt(expression: String, position: Int): String? =
        templateEndingAt(expression, position)
            ?: homeTokenTable.endingAt(expression, position)?.text

    /** The unit in a box that shows its text on one line: a fraction or one vocabulary token. */
    fun shownTokenStartingAt(expression: String, position: Int): String? =
        fractionStartingAt(expression, position) ?: homeTokenTable.startingAt(expression, position)?.text

    fun shownTokenEndingAt(expression: String, position: Int): String? =
        (0 until position).firstNotNullOfOrNull { start ->
            fractionStartingAt(expression, start)?.takeIf { start + it.length == position }
        } ?: homeTokenTable.endingAt(expression, position)?.text

    private fun fractionStartingAt(expression: String, position: Int): String? =
        fractionTokenTable.startingAt(expression, position)?.let { callAt(expression, position, it.text) }

    /** The cursor stop at [position], or the start of the token that contains it. */
    fun tokenBoundaryAt(
        expression: String,
        position: Int,
        tokenStartingAt: (Int) -> String?
    ): Int {
        val target = position.coerceIn(0, expression.length)
        var start = 0
        while (start < target) {
            val end = start + (tokenStartingAt(start)?.length ?: 1)
            if (end > target) return start
            start = end
        }
        return target
    }

    /**
     * Whether typing [entry] at [position] overwrites the token there. An nPr or nCr sign keeps its
     * place, so typing completes the number before it; only the other sign replaces it.
     */
    fun overwritesAt(expression: String, position: Int, entry: String): Boolean =
        CalculatorSymbol.countingOperator(expression.getOrNull(position)) == null || isCountingSign(entry)

    /** Cursor movement over inserted [text]: a nPr or nCr sign without a left number waits for one. */
    fun cursorAdvance(text: String, before: String): Int =
        if (isCountingSign(text) && !endsOperandAt(before, before.length)) 0 else text.length

    private fun isCountingSign(text: String): Boolean =
        CalculatorSymbol.countingOperators.any { it.storage == text }

    /** Position of the first `)` without a matching `(`. */
    fun unopenedParenthesis(expression: String): Int? {
        var depth = 0
        expression.forEachIndexed { index, character ->
            if (character == '(') depth++
            if (character == ')' && --depth < 0) return index
        }
        return null
    }

    /**
     * Returns the atomic editor token ending immediately at [position], if any. Used by
     * computer-keyboard backward deletion so multi-character tokens are removed cleanly as units.
     */
    fun atomicTokenEndingAt(expression: String, position: Int, calculus: Boolean = true): String? {
        if (position <= 0 || position > expression.length) return null
        templateEndingAt(expression, position, calculus)?.let { return it }
        namedListReferenceEndingAt(expression, position)?.let { return it }
        return backspaceTokenTable.endingAt(expression, position)?.text
    }

    /** Deletes one atomic token (or single character) immediately before [cursor], respecting 0. */
    fun backwardDelete(expression: String, cursor: Int, calculus: Boolean = true): TextEdit {
        val clamped = cursor.coerceIn(0, expression.length)
        if (clamped == 0) return TextEdit(expression, 0)
        val length = atomicTokenEndingAt(expression, clamped, calculus)?.length ?: 1
        val start = (clamped - length).coerceAtLeast(0)
        return TextEdit(expression.removeRange(start, clamped), start)
    }

    private fun namedListReferenceEndingAt(expression: String, position: Int): String? {
        var index = position - 1
        while (index >= 0 && position - index <= 5 && expression[index] in 'A'..'Z') {
            index--
        }
        val letterCount = position - 1 - index
        return if (letterCount in 1..5 && index >= 0 && expression[index] == '@') {
            expression.substring(index, position)
        } else {
            null
        }
    }

    /** New insertions use a distinct token; raw Y1-Y9 remain readable for existing save files. */
    fun yFunctionToken(index: Int): String = CalculatorYFunction.entries[index - 1].storage

    /**
     * Y followed by a typed digit means scalar multiplication. Named Y functions enter through
     * [yFunctionToken], so their identity no longer depends on an ambiguous raw Y-plus-digit pair.
     * Scalar L before 1-6 is separated the same way because stored `L1`-`L6` always name lists.
     */
    fun digitEntryText(expression: String, cursor: Int, digit: Char): String {
        val previous = expression.getOrNull(cursor - 1)
        val separated = when (previous) {
            'Y' -> lineTokenEndingAt(expression, cursor) == null
            'L' -> digit in LIST_DIGITS
            else -> false
        }
        return if (separated) "*$digit" else digit.toString()
    }

    /** The other half of [digitEntryText]: scalar L placed in front of an existing 1-6. */
    fun entryTextBefore(text: String, following: Char?): String =
        if (text == CalculatorVariable.L.storage && following != null && following in LIST_DIGITS) "$text*"
        else text

    /**
     * [text] as inserted between [before] and [after]. A `*` is added only where joining would change
     * the meaning: a sign beside an operand would subtract, and `L` beside `1` would name a list.
     */
    fun insertionText(text: String, before: String, after: String): String {
        if (text.isEmpty()) return text
        val afterOperand = endsOperandAt(before, before.length) &&
            !before.endsWith(CalculatorSymbol.SCIENTIFIC_EXPONENT.storage)
        val lead = (text.startsWith('-') && afterOperand) || formsOtherToken(before, text)
        val inserted = if (lead) "*$text" else text
        val joined = before + inserted
        val signFollows = after.startsWith('-') && !afterOperand && endsOperandAt(joined, joined.length)
        return if (signFollows || formsOtherToken(joined, after)) "$inserted*" else inserted
    }

    /** Whether a name would span the end of [left] and the start of [right]. */
    private fun formsOtherToken(left: String, right: String): Boolean {
        val first = right.firstOrNull()?.takeIf(Char::isLetterOrDigit) ?: return false
        if (first in 'A'..'Z' && namedListReferenceEndingAt(left, left.length) != null) return true
        val joined = left + right
        return ((left.length - LONGEST_NAME).coerceAtLeast(0) until left.length).any { start ->
            val name = nameTable.startingAt(joined, start)?.text
            name != null && start + name.length > left.length
        }
    }

    fun lineTokenStartingAt(expression: String, position: Int): String? =
        lineTokenTable.startingAt(expression, position)?.text

    fun lineTokenEndingAt(expression: String, position: Int): String? =
        lineTokenTable.endingAt(expression, position)?.text

    /**
     * The completed template at [position]. An editor that shows derivatives, integrals and sums as typed
     * passes false for [calculus], so that its cursor still goes through their arguments. In Classic everything but a
     * fraction is typed in this way.
     */
    fun templateStartingAt(expression: String, position: Int, calculus: Boolean = true): String? {
        if (ScreenSettingsMemory.classic) {
            return fractionStartingAt(expression, position)
        }
        val opener = templateTokenTable.startingAt(expression, position)?.text
            ?: return if (calculus) CalculusNotation.startingAt(expression, position) else null
        return callAt(expression, position, opener)
    }

    /** The call at [position] from its [opener] to the matching `)`, or null when that is missing. */
    internal fun callAt(expression: String, position: Int, opener: String): String? {
        var depth = 0
        for (index in position + opener.lastIndex until expression.length) {
            when (expression[index]) {
                '(' -> depth++
                ')' -> if (--depth == 0) return expression.substring(position, index + 1)
            }
        }
        return null
    }

    /**
     * Whether `10^(power)` or `e^(power)` stands at [position] with one of [CalculatorSymbol.powerSigns] behind it. The
     * keys enter it as one value, so the sign takes all of it: `10^(3)²` is a million.
     */
    fun startsSignedPower(expression: String, position: Int): Boolean =
        listOf(CalculatorSymbol.TEN_POWER, CalculatorSymbol.EULER_POWER).any { power ->
            expression.startsWith(power.storage, position) && callAt(expression, position, power.storage)
                ?.let { call -> CalculatorSymbol.powerSigns.keys.any { expression.startsWith(it.storage, position + call.length) } } == true
        }

    fun templateEndingAt(expression: String, position: Int, calculus: Boolean = true): String? {
        if (position <= 0 || expression.getOrNull(position - 1) != ')') return null
        return (0 until position).firstNotNullOfOrNull { start ->
            templateStartingAt(expression, start, calculus)?.takeIf { start + it.length == position }
        }
    }

    fun parseStructuredFraction(token: String): StructuredFraction? {
        val (function, opener) = fractionTokenTable.startingAt(token, 0) ?: return null
        if (templateStartingAt(token, 0) != token) return null
        val arguments = splitTopLevelArguments(
            token.substring(opener.length, token.lastIndex)
        )
        if (function.realArguments?.contains(arguments.size) != true) return null
        return StructuredFraction(function == CalculatorFunction.MIXED_FRACTION, arguments)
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

    /** Whether a relation or a Boolean operator ends at [cursor], so that another operand has to follow. */
    fun followsComparison(expression: String, cursor: Int): Boolean =
        nameTable.endingAt(expression, cursor)?.token in comparisons

    /** Start of the signed operand before [cursor]. */
    fun operandStart(expression: String, cursor: Int, calculus: Boolean = true): Int {
        // The `/` in `►n/d↔Un/d` is part of its name, so a sign goes before the value it converts.
        val conversion = CalculatorSymbol.conversions.firstOrNull { expression.startsWith(it.storage, cursor - it.storage.length) }
        var index = cursor - (conversion?.storage?.length ?: 0)
        while (--index >= 0) {
            // Nothing inside a template of boxes is part of the line around it.
            while (true) index -= boxesEndingAt(expression, index + 1, calculus)?.length ?: break
            if (index < 0) return 0
            if (followsComparison(expression, index + 1)) return index + 1
            if (CalculatorStatisticsCommand.fromSymbol(expression[index]) != null) return index + 1
            when (expression[index]) {
                '+', '*', '/', '^', '(', '{', '[', ',', 'ℙ', 'ℂ' -> return index + 1
                '-' -> if (index > 0 && endsOperandAt(expression, index)) return index + 1
            }
        }
        return 0
    }

    private fun boxesEndingAt(expression: String, position: Int, calculus: Boolean): String? =
        templateEndingAt(expression, position, calculus)?.takeIf {
            PiecewiseNotation.occursIn(it) || calculus && CalculusNotation.startingAt(it, 0) != null
        }

    /**
     * Whether a complete operand ends at [endExclusive], so an operator, store arrow or closing
     * bracket may follow. A trailing decimal point (`1.`), a list's closing brace and a bracket all count.
     */
    fun endsOperandAt(expression: String, endExclusive: Int): Boolean {
        if (lineTokenEndingAt(expression, endExclusive) != null ||
            templateEndingAt(expression, endExclusive) != null
        ) {
            return true
        }
        val previous = expression.getOrNull(endExclusive - 1) ?: return false
        return previous.isDigit() || previous == '.' || previous == ')' || previous == '}' || previous == ']' ||
            previous.toString() in POSTFIX_MARKS ||
            CalculatorVariable.fromSymbol(previous) != null || CalculatorMatrixName.fromSymbol(previous) != null ||
            CalculatorStatisticsVariable.fromSymbol(previous) != null ||
            previous == 'i' || previous == 'π' || previous == 'e' ||
            (CalculatorSymbol.conversions + CalculatorSymbol.ANSWER + CalculatorSymbol.RANDOM).any {
                expression.substring(0, endExclusive).endsWith(it.storage)
            }
    }

    /** Marks that complete the number or value before them. */
    private val POSTFIX_MARKS = listOf(
        CalculatorSymbol.FACTORIAL, CalculatorSymbol.TRANSPOSE, CalculatorSymbol.DEGREE, CalculatorSymbol.MINUTES,
        CalculatorSymbol.SECONDS, CalculatorSymbol.RADIAN, CalculatorSymbol.SQUARED, CalculatorSymbol.CUBED
    ).map(CalculatorSymbol::storage)
    private val LIST_DIGITS = '1'..'6'
    private const val LONGEST_NAME = 10
}
