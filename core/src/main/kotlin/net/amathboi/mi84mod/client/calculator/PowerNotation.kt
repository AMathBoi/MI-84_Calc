package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ExpressionEditingTokens.TextEdit

/**
 * Exponents as [MathDisplay.MATHPRINT] shows them. The parentheses right behind a `^`, also that of `e^(` and `10^(`,
 * are the raised box and are not drawn. Every other exponent gets them here, at the place where the evaluator ends it.
 */
object PowerNotation {
    /** The places in a text where a box opens at its `(`, and where it ends at its `)` or at the end of the text. */
    data class Box(val open: Int, val end: Int) {
        val start: Int get() = open + 1
    }

    /** What the power keys type, with an empty box. */
    private val typed = listOf(CalculatorSymbol.TEN_POWER.storage, CalculatorSymbol.EULER_POWER.storage, "^").associateWith { it.removeSuffix("(") + "()" }
    private val raisedSigns = CalculatorSymbol.powerSigns.keys.map { it.storage }
    private val laterSigns = listOf(CalculatorSymbol.FACTORIAL, CalculatorSymbol.DEGREE, CalculatorSymbol.RADIAN).map { it.storage }

    /** Names that contain a raised sign of their own, such as `sin⁻¹(`. */
    private val names = CalculatorTokenTable(CalculatorFunction.entries + CalculatorTokens.namedVariables)

    /** [entry] with the box that opens for it, and how far the cursor goes into that. */
    fun opened(entry: String): TextEdit = typed[entry]?.let { TextEdit(it, it.length - 1) } ?: TextEdit(entry, entry.length)

    /** The box whose `^` is at [position], or null. */
    fun boxAt(text: String, position: Int): Box? =
        if (text.startsWith("^(", position)) Box(position + 1, closing(text, position + 1) ?: text.length) else null

    /** Length of the power that opens at [position] up to its box: 2 for `^(`, more for `e^(` and `10^(`. */
    fun openerLength(text: String, position: Int): Int? = when {
        text.startsWith("^(", position) -> 2
        startsKeyPower(text, position) -> text.indexOf('(', position) + 1 - position
        else -> null
    }

    /** The innermost box that holds [cursor]. */
    fun boxAround(text: String, cursor: Int): Box? {
        val open = mutableListOf<Int>()
        for (index in 0 until cursor.coerceAtMost(text.length)) when (text[index]) {
            '(' -> open += index
            ')' -> open.removeLastOrNull()
        }
        return open.lastOrNull { text.getOrNull(it - 1) == '^' }?.let { boxAt(text, it - 1) }
    }

    /** The outermost box that holds [cursor]. */
    fun outerBox(text: String, cursor: Int): Box? =
        (0 until cursor).firstNotNullOfOrNull { position -> boxAt(text, position)?.takeIf { cursor in it.start..it.end } }

    /** The box whose `)` is right before [position]. */
    fun boxEndingAt(text: String, position: Int): Box? {
        if (text.getOrNull(position - 1) != ')') return null
        var depth = 0
        for (index in position - 1 downTo 0) when (text[index]) {
            ')' -> depth++
            '(' -> if (--depth == 0) return if (text.getOrNull(index - 1) == '^') Box(index, position - 1) else null
        }
        return null
    }

    /** `10^(` or `e^(` that the evaluator reads as such, not the end of `210^(`. */
    private fun startsKeyPower(text: String, position: Int): Boolean =
        text.startsWith(CalculatorSymbol.EULER_POWER.storage, position) ||
            text.startsWith(CalculatorSymbol.TEN_POWER.storage, position) &&
            text.getOrNull(position - 1).let { it == null || !it.isDigit() && it != '.' && it != 'E' }

    /**
     * [line] with every exponent in a box and every value the same: `2^3+1` as `2^(3)+1`. A sign behind a power goes behind
     * parentheses, because two raised signs in a row would read as one exponent: `5²⁻¹` as `(5²)⁻¹`.
     */
    fun boxed(line: TextEdit): TextEdit {
        if (line.text.none { it == '^' } && raisedSigns.none(line.text::contains)) return line
        var shown = line
        // Each step settles one power for good, so the count only guards against a mistake here.
        repeat(line.text.length * 2 + 2) { shown = settled(shown) ?: return shown }
        return line
    }

    fun boxed(text: String): String = boxed(TextEdit(text, text.length)).text

    /** [text] without the parentheses of the boxes that hold no more than a number or a letter: `2^3+1` for `2^(3)+1`. */
    fun onOneLine(text: String): String = PLAIN_BOX.replace(text) { "^${it.groupValues[1]}" }

    /** The first power of [line] that is not a box of its own yet made one, or null when there is none. */
    private fun settled(line: TextEdit): TextEdit? {
        val text = line.text
        var index = 0
        while (index < text.length) {
            names.startingAt(text, index)?.let { index += it.text.length } ?: run {
                val signed = signedKeyPowerAt(text, index)
                if (signed != null) return enclosed(line, index, signed)
                val follows = text[index] == '^' || raisedSigns.any { text.startsWith(it, index) }
                if (follows && endsWithSign(text, index)) baseStart(text, index)?.let { return enclosed(line, it, index) }
                if (text[index] == '^') boxedAt(line, index)?.let { return it }
                index++
            }
        }
        return null
    }

    /** End of a `10^(3)` at [position] that has a raised sign behind it, which takes all of it. */
    private fun signedKeyPowerAt(text: String, position: Int): Int? {
        if (!startsKeyPower(text, position) || !ExpressionEditingTokens.startsSignedPower(text, position)) return null
        return closing(text, text.indexOf('(', position))?.plus(1)
    }

    private fun boxedAt(line: TextEdit, power: Int): TextEdit? {
        val text = line.text
        val start = power + 1
        val end = MathDisplayTokens.powerEnd(text, start)
        if (end == start) {
            val next = text.getOrNull(start)
            if (next != null && next !in AFTER_POWER) return null
            return TextEdit(text.replaceRange(start, start, "()"), line.cursor + if (line.cursor >= start) if (line.cursor == start) 1 else 2 else 0)
        }
        if (text[start] == '(') {
            val close = closing(text, start)
            if (close == null) {
                val missing = openEnd(text, start)
                return TextEdit(text.replaceRange(missing, missing, ")"), line.cursor + if (line.cursor > missing) 1 else 0)
            }
            if (close + 1 == end) return null
        }
        return enclosed(line, start, end, inside = true)
    }

    /** Where the group that opens at [open] and has no `)` stops, as [BracketCompletion] adds it. */
    private fun openEnd(text: String, open: Int): Int {
        val other = ArrayDeque<Char>()
        for (index in open + 1 until text.length) {
            if (CalculatorSymbol.conversions.any { text.substring(index) == it.storage }) return index
            when (val character = text[index]) {
                '(', '{', '[' -> other += character
                ')', '}', ']' -> if (other.removeLastOrNull() == null) return index
            }
        }
        return text.length
    }

    /** Parentheses around [start] until [end]. A cursor at [start] is behind the `(` only if it is [inside] that power. */
    private fun enclosed(line: TextEdit, start: Int, end: Int, inside: Boolean = false): TextEdit {
        val text = line.text.substring(0, start) + '(' + line.text.substring(start, end) + ')' + line.text.substring(end)
        val moved = (if (line.cursor > start || inside && line.cursor == start) 1 else 0) + if (line.cursor >= end) 1 else 0
        return TextEdit(text, line.cursor + moved)
    }

    /**
     * [line] with a power that ends at [position] in parentheses, if what stands there now would become part of its
     * exponent or be raised right beside it.
     */
    fun separated(line: TextEdit, position: Int): TextEdit {
        val text = line.text
        val raises = text.startsWith("^", position) || raisedSigns.any { text.startsWith(it, position) }
        val boxed = boxEndingAt(text, position) != null
        val meets = raises && (boxed || endsWithSign(text, position)) || boxed && laterSigns.any { text.startsWith(it, position) }
        if (!meets) return line
        return baseStart(text, position)?.let { enclosed(line, it, position) } ?: line
    }

    private fun endsWithSign(text: String, position: Int): Boolean = raisedSigns.any { sign ->
        text.startsWith(sign, position - sign.length) && names.endingAt(text, position) == null
    }

    /** Where the value that ends at [end] with a power starts. */
    private fun baseStart(text: String, end: Int): Int? = (0 until end).firstOrNull { start ->
        text[start] != '-' && MathDisplayTokens.powerEnd(text.substring(0, end), start) == end && closes(text, start, end)
    }

    private fun closes(text: String, start: Int, end: Int): Boolean =
        BracketCompletion.misplaced(text.substring(start, end)) == null && BracketCompletion.completed(text.substring(start, end)).length == end - start

    /**
     * What a box holds with brackets that match, so that its own `)` stays the one that closes it. A missing one is added
     * where it is needed; one too many is left out, or gets its `(` in front if it was [typed][opens].
     */
    fun balanced(content: TextEdit, opens: Boolean): TextEdit {
        val result = StringBuilder()
        val open = ArrayDeque<Char>()
        var cursor = content.cursor
        fun insert(character: Char, position: Int) {
            result.append(character)
            if (position < content.cursor) cursor++
        }
        content.text.forEachIndexed { index, character ->
            val kind = CLOSING.indexOf(character)
            if (character in OPENING) open += character
            if (kind >= 0) {
                val opening = OPENING[kind]
                if (opening !in open) {
                    if (opens) {
                        result.insert(0, opening)
                        cursor++
                    } else {
                        if (index < content.cursor) cursor--
                        return@forEachIndexed
                    }
                } else {
                    while (open.last() != opening) insert(CLOSING[OPENING.indexOf(open.removeLast())], index)
                    open.removeLast()
                }
            }
            result.append(character)
        }
        while (open.isNotEmpty()) result.append(CLOSING[OPENING.indexOf(open.removeLast())])
        return TextEdit(result.toString(), cursor)
    }

    /** The `)` of the `(` at [open]. */
    private fun closing(text: String, open: Int): Int? {
        var depth = 0
        for (index in open until text.length) when (text[index]) {
            '(' -> depth++
            ')' -> if (--depth == 0) return index
        }
        return null
    }

    private val PLAIN_BOX = Regex("\\^\\(([0-9]+|[A-Zθ])\\)(?=[-+*/)},=]|$)")
    private const val OPENING = "({["
    private const val CLOSING = ")}]"

    /** What can stand behind a `^` that has no exponent yet. */
    private const val AFTER_POWER = ")}],+*/=≠<>≥≤►→^²³⁻!"
}
