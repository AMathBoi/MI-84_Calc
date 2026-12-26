package net.amathboi.mi84mod.client.calculator

/** What the stored calls that open as boxes have in common: arguments that cannot reach into each other. */
object TemplateNotation {
    private val brackets = mapOf('(' to ')', '{' to '}', '[' to ']')

    /** One argument with its position in the call it was read from. */
    data class Field(val start: Int, val text: String)

    /** The complete piecewise or calculus template at [position], or null. */
    fun startingAt(expression: String, position: Int): String? =
        PiecewiseNotation.startingAt(expression, position) ?: CalculusNotation.startingAt(expression, position)

    /** The outermost template around [position] with its start, or null when the position is outside one. */
    fun around(expression: String, position: Int): Pair<Int, String>? {
        var start = 0
        while (start < position) {
            val token = startingAt(expression, start)
            if (token != null && position < start + token.length) return start to token
            start += token?.length ?: 1
        }
        return null
    }

    /** The arguments of the complete call [token], whose first one starts at [start]. */
    fun arguments(token: String, start: Int): List<Field> {
        val fields = mutableListOf<Field>()
        var depth = 0
        var argument = start
        for (index in start..token.lastIndex) {
            val character = token[index]
            if (depth == 0 && character == ',' || index == token.lastIndex) {
                fields += Field(argument, token.substring(argument, index))
                argument = index + 1
            }
            if (character in brackets.keys) depth++
            if (character in brackets.values) depth--
        }
        return fields
    }

    /** [text] with every missing bracket added, and in parentheses if a comma would split it. */
    fun closed(text: String): String {
        val result = StringBuilder()
        val open = ArrayDeque<Char>()
        var splits = false
        fun closeLast() = result.append(brackets.getValue(open.removeLast()))
        text.forEach { character ->
            val opening = brackets.entries.firstOrNull { it.value == character }?.key
            if (character in brackets.keys) open += character
            if (character == ',' && open.isEmpty()) splits = true
            if (opening != null) {
                while (open.isNotEmpty() && (opening !in open || open.last() != opening)) closeLast()
                if (open.removeLastOrNull() == null) {
                    result.insert(0, opening)
                    splits = false
                }
            }
            result.append(character)
        }
        while (open.isNotEmpty()) closeLast()
        return if (splits) "($result)" else result.toString()
    }
}

/**
 * How much an expression line or a template box may hold: its usual number of characters, where a complete
 * template counts as one and the parentheses of an exponent as nothing, and at most [MAXIMUM_TEMPLATES] piecewise and [MAXIMUM_CALCULUS] calculus ones.
 * This is MI-84's limit, not TI's. Every line that was saved as plain characters is within it.
 */
object EntryCapacity {
    const val MAXIMUM_TEMPLATES = 4
    const val MAXIMUM_CALCULUS = 5

    /** A Home line, a Y= equation and a box, which ends up in one of them. */
    const val EXPRESSION = 200

    /** A line for one number or a short formula: a side of the solver, a cell, an X value. */
    const val LINE = 31

    /** Typing stops when a template, with everything nested in it, is as long as this. */
    const val MAXIMUM_TEMPLATE_LENGTH = 2000

    /** Whether an editor has left out a key or a paste since [forgetRefusal]. The controller then says so. */
    var refused = false
        private set

    fun forgetRefusal() {
        refused = false
    }

    /** For a limit that is not one of the length of a text. */
    fun refuse() {
        refused = true
    }

    /** Whether an editor may change its text to [text]. If not it changes nothing, and that is noted. */
    fun takes(text: String, maximum: Int): Boolean = fits(text, maximum).also { if (!it) refuse() }

    fun fits(text: String, maximum: Int): Boolean = clip(text, maximum).length == text.length

    /** As much of the start of [text] as fits; a template is kept or left out whole. */
    fun clip(text: String, maximum: Int): String {
        var position = 0
        var piecewise = 0
        var calculus = 0
        var count = 0
        var boxes = emptyList<Int>()
        while (position < text.length) {
            if (text[position] == '(' && text.getOrNull(position - 1) == '^') {
                boxes = boxes + PowerNotation.boxAt(text, position - 1)!!.end
                position++
                continue
            }
            if (position in boxes) {
                position++
                continue
            }
            if (count++ == maximum) break
            val template = PiecewiseNotation.startingAt(text, position)?.also { piecewise++ }
                ?: CalculusNotation.startingAt(text, position)?.also { calculus++ }
            if (piecewise > MAXIMUM_TEMPLATES || calculus > MAXIMUM_CALCULUS) return text.substring(0, position)
            position += template?.length ?: 1
        }
        return text.substring(0, position)
    }
}
