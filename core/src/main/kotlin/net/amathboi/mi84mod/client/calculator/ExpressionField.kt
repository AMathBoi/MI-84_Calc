package net.amathboi.mi84mod.client.calculator

/** What an [ExpressionField] is part of, which decides the units its cursor crosses and what it takes. */
enum class FieldRole {
    /** A line of its own, with the rules of WINDOW. */
    LINE,
    /** The same for a side of an equation, which shows a matrix as a grid. */
    EQUATION,
    /** A box of a template. Its cursor crosses words such as `and` whole, as on Home. */
    BOX,
    /** A box of a form, which is one row. */
    FORM_BOX,
    /** A box in a piecewise template, which cannot hold another one. */
    PIECEWISE_BOX,
    /** A box of a fraction, which is shown as text: the cursor crosses only names and a fraction whole. */
    FRACTION_BOX,
    /** A box for one letter. */
    VARIABLE
}

/** One line of expression text with its cursor and editing rules. */
class ExpressionField(text: String = "", private val role: FieldRole = FieldRole.LINE) {
    var text = text
        private set
    var cursor = text.length
        private set

    fun replace(text: String, cursor: Int = text.length) {
        this.text = text
        this.cursor = cursor.coerceIn(0, text.length)
    }

    fun clear() = replace("")

    /** [change] on an empty line in place of the text, which is kept if there is no room. False in that case. */
    fun typeOver(change: (ExpressionField) -> Unit): Boolean {
        val shown = text
        val before = cursor
        clear()
        change(this)
        if (text.isNotEmpty() || !EntryCapacity.refused) return true
        replace(shown, before)
        return false
    }

    fun moveLeft() = show(editor.left(line))

    fun moveRight() = show(editor.right(line))

    /** Up (-1) or Down (1) inside a grid. False where that leaves it. */
    fun moveVertically(direction: Int): Boolean = editor.beside(line, direction)?.let(::show) != null

    fun moveToEdge(end: Boolean) = placeCursor(if (end) text.length else 0)

    /** Puts the cursor at [position], or at the start of the unit around it. */
    fun placeCursor(position: Int) {
        cursor = editor.placed(text, position)
    }

    /** Inserts or overwrites at the cursor; an entry that does not fit changes nothing. */
    fun append(entry: String, insertMode: Boolean = false) = take(editor.typed(line, entry, insertMode))

    fun appendDigit(digit: Char, insertMode: Boolean = false) =
        append(ExpressionEditingTokens.digitEntryText(text, cursor, digit), insertMode)

    /** The sign of what is typed next. */
    fun appendSign(insertMode: Boolean = false) {
        if (role != FieldRole.VARIABLE) take(editor.signed(line, insertMode))
    }

    private fun take(changed: ExpressionEditingTokens.TextEdit) {
        if (changed.text == text || accepts(changed.text)) show(changed)
    }

    private fun show(changed: ExpressionEditingTokens.TextEdit) = replace(changed.text, changed.cursor)

    private val line: ExpressionEditingTokens.TextEdit get() = ExpressionEditingTokens.TextEdit(text, cursor)

    private val editor: LineEditor
        get() = when (role) {
            FieldRole.LINE -> LineEditor.LINE
            FieldRole.EQUATION -> LineEditor.EQUATION
            FieldRole.FORM_BOX, FieldRole.PIECEWISE_BOX -> LineEditor.ROW
            FieldRole.FRACTION_BOX -> LineEditor.FRACTION
            else -> LineEditor.HOME
        }

    fun replaceTemplate(start: Int, original: String, replacement: String): Boolean {
        if (start !in 0..text.length || !text.startsWith(original, start)) return false
        val changed = text.replaceRange(start, start + original.length, replacement)
        if (!accepts(changed)) return false
        replace(changed, start + replacement.length)
        return true
    }

    fun delete() = show(editor.delete(line))

    fun backspace() = show(editor.backspace(line))

    /** Clear empties the exponent or cell with the cursor first, and then the field. */
    fun clearBox() = show(editor.cleared(line))

    /** The cursor goes to another field. */
    fun leave() = show(editor.away(line))

    private val maximumLength: Int get() = if (role == FieldRole.LINE || role == FieldRole.EQUATION) MAXIMUM_LENGTH else EntryCapacity.EXPRESSION

    /** Whether this field may hold [changed]. */
    fun accepts(changed: String): Boolean = when (role) {
        FieldRole.LINE, FieldRole.EQUATION, FieldRole.BOX, FieldRole.FORM_BOX, FieldRole.FRACTION_BOX -> EntryCapacity.takes(changed, maximumLength)
        FieldRole.PIECEWISE_BOX -> !PiecewiseNotation.occursIn(changed) && EntryCapacity.takes(changed, maximumLength)
        FieldRole.VARIABLE -> CalculusNotation.isVariable(changed)
    }

    companion object {
        /** Of a line of its own. Earlier versions cut a longer solver equation when they load it. */
        const val MAXIMUM_LENGTH = EntryCapacity.LINE
    }
}
