package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ExpressionEditingTokens.TextEdit

/**
 * Typing, deleting and moving in one line of expression text, for every editor that keeps such a line. In MathPrint the
 * box of an exponent and the cell of a matrix are edited like a line of their own, and what is changed there stays in it.
 */
class LineEditor(
    private val unitStartingAt: (String, Int) -> String?,
    private val unitEndingAt: (String, Int) -> String?,
    /** Whether derivatives, integrals and sums are one unit here. */
    private val calculus: Boolean = true,
    /** Whether this line shows exponents raised. */
    private val raisesPowers: Boolean = true,
    /** Whether this line shows a typed matrix as a grid. */
    private val showsGrids: Boolean = false
) {
    private val raised: Boolean get() = raisesPowers && !ScreenSettingsMemory.classic
    private val grids: Boolean get() = showsGrids && !ScreenSettingsMemory.classic

    /** Types [entry] over the unit at the cursor, or in front of it with [insertMode]. An exponent or a cell cannot be stored. */
    fun typed(line: TextEdit, entry: String, insertMode: Boolean): TextEdit = if (entry == CalculatorSymbol.STORE.storage && isInBox(line)) line else inBox(line, closes = entry == ")") { content ->
        // A `)` that the box has added is stepped over in either mode.
        typedOver(content, entry, insertMode && !(entry == ")" && content.text != line.text && content.text.startsWith(")", content.cursor)), sign = false)
    }

    /** What `(−)` types: a sign that belongs to what comes after it. Behind a value it multiplies and never subtracts. */
    fun signed(line: TextEdit, insertMode: Boolean): TextEdit = inBox(line) { typedOver(it, "-", insertMode, sign = true) }

    /** The same behind [text] in a cell, whose entry is only added to. */
    fun signAfter(text: String): String = if (endsValue(text)) "*-" else "-"

    /** Puts in [text] that was made elsewhere, such as an answer. Its own sign stays a sign. */
    fun pasted(line: TextEdit, text: String): TextEdit = inBox(line) { typedOver(it, text, insertMode = true, sign = text.startsWith('-')) }

    /** Deletes the unit at the cursor. A `^` leaves its exponent in the line, and an empty box goes with its `^`. A cell stays. */
    fun delete(line: TextEdit): TextEdit {
        val shown = shown(line)
        val empty = boxAround(shown)?.takeIf { it.start == it.end }
        if (empty != null) return if (isCell(shown.text, empty)) shown else withoutBox(shown, empty)
        return inBox(shown) { content ->
            when {
                content.cursor == content.text.length -> content
                keepsApart(content.text, content.cursor) -> TextEdit(content.text, content.cursor + 1)
                else -> openedAt(content)?.let { withoutBox(content, it) } ?: without(content, content.cursor, content.cursor + unitAt(content))
            }
        }
    }

    fun backspace(line: TextEdit): TextEdit {
        val shown = shown(line)
        if (shown.cursor == 0) return shown
        val box = boxAround(shown)
        if (box != null && shown.cursor == box.start) return if (isCell(shown.text, box)) shown else withoutBox(shown, box)
        if (raised) PowerNotation.boxEndingAt(shown.text, shown.cursor)?.let { return backspace(TextEdit(shown.text, it.end)) }
        return inBox(shown) { content ->
            val grid = if (grids) MatrixNotation.endingAt(content.text, content.cursor) else null
            if (grid != null) without(content, grid.start, content.cursor)
            else if (keepsApart(content.text, content.cursor - 1)) TextEdit(content.text, content.cursor - 1)
            else without(content, ExpressionEditingTokens.backwardDelete(content.text, content.cursor, calculus).cursor, content.cursor)
        }
    }

    fun left(line: TextEdit): TextEdit {
        val (text, cursor) = shown(line)
        if (cursor == 0) return TextEdit(text, cursor)
        val box = boxAround(TextEdit(text, cursor))
        if (box?.start == cursor) return TextEdit(text, if (isCell(text, box)) gridAround(text, cursor)!!.before(box) else openerStart(text, box))
        if (raised) PowerNotation.boxEndingAt(text, cursor)?.let { return TextEdit(text, it.end) }
        if (grids) MatrixNotation.endingAt(text, cursor)?.let { return TextEdit(text, it.cells.last().end) }
        return TextEdit(text, cursor - (unitEndingAt(text, cursor)?.length ?: 1))
    }

    fun right(line: TextEdit): TextEdit {
        val (text, cursor) = shown(line)
        if (cursor == text.length) return TextEdit(text, cursor)
        if (raised) PowerNotation.openerLength(text, cursor)?.let { return TextEdit(text, cursor + it) }
        val box = boxAround(TextEdit(text, cursor))
        if (box?.end == cursor) return TextEdit(text, if (isCell(text, box)) gridAround(text, cursor)!!.after(box) else cursor + 1)
        if (grids) MatrixNotation.gridAt(text, cursor)?.let { return TextEdit(text, it.cells.first().start) }
        return TextEdit(text, cursor + unitAt(TextEdit(text, cursor)))
    }

    /** Up (-1) or Down (1) inside a grid, or null where that leaves it. */
    fun beside(line: TextEdit, direction: Int): TextEdit? {
        if (!grids) return null
        val (text, cursor) = shown(line)
        return MatrixNotation.beside(text, cursor, direction)?.let { TextEdit(text, it) }
    }

    /** Clear empties the box with the cursor first, and then the line. */
    fun cleared(line: TextEdit): TextEdit {
        val shown = shown(line)
        val box = boxAround(shown)
        return if (box == null || box.start == box.end) TextEdit("", 0) else TextEdit(shown.text.removeRange(box.start, box.end), box.start)
    }

    /** [line] for a row that the cursor leaves: behind the exponent or grid that it was in, so that Clear then means the whole row. */
    fun away(line: TextEdit): TextEdit {
        val power = if (raised) PowerNotation.outerBox(line.text, line.cursor) else null
        val grid = if (grids) MatrixNotation.around(line.text, line.cursor).firstOrNull()?.first else null
        val end = if (grid != null && (power == null || grid.start < power.open)) grid.endExclusive else power?.let { it.end + 1 } ?: return line
        return TextEdit(line.text, minOf(end, line.text.length))
    }

    /** The cursor stop at [position], or the start of the unit around it. */
    fun placed(text: String, position: Int): Int = ExpressionEditingTokens.tokenBoundaryAt(text, position) { start ->
        val opener = if (raised) PowerNotation.openerLength(text, start) else null
        opener?.let { text.substring(start, start + it) } ?: (if (grids) MatrixNotation.gapAt(text, start) else null) ?: unitStartingAt(text, start)
    }

    /** Whether the cursor is in the raised box of an exponent or in a cell. */
    fun isInBox(line: TextEdit): Boolean = boxAround(shown(line)) != null

    /** How much typing at the cursor replaces. */
    fun replacedLength(line: TextEdit, entry: String): Int {
        if (!ExpressionEditingTokens.overwritesAt(line.text, line.cursor, entry)) return 0
        // In front of a raised exponent is a place between the base and it, not a character.
        if (raised && line.text.startsWith("^(", line.cursor) || boxAround(line)?.end == line.cursor) return 0
        return unitAt(line)
    }

    private fun shown(line: TextEdit): TextEdit = if (raised) PowerNotation.boxed(line) else line

    /** The innermost exponent box or cell that holds the cursor of a [shown] line. */
    private fun boxAround(line: TextEdit): PowerNotation.Box? = listOfNotNull(
        if (raised) PowerNotation.boxAround(line.text, line.cursor) else null,
        if (grids) MatrixNotation.around(line.text, line.cursor).lastOrNull()?.second else null
    ).maxByOrNull { it.open }

    private fun gridAround(text: String, cursor: Int): MatrixNotation.Grid? = MatrixNotation.around(text, cursor).lastOrNull()?.first

    private fun isCell(text: String, box: PowerNotation.Box): Boolean = text[box.open] != '('

    /** Makes [change] in the innermost box, or in the whole line outside one. */
    private fun inBox(line: TextEdit, closes: Boolean = false, change: (TextEdit) -> TextEdit): TextEdit {
        val shown = shown(line)
        val box = boxAround(shown) ?: return change(shown)
        val changed = change(TextEdit(shown.text.substring(box.start, box.end), shown.cursor - box.start))
        val content = PowerNotation.balanced(changed, closes).let { if (isCell(shown.text, box)) MatrixNotation.undivided(it) else it }
        return TextEdit(shown.text.replaceRange(box.start, box.end, content.text), box.start + content.cursor)
    }

    private fun typedOver(line: TextEdit, entry: String, insertMode: Boolean, sign: Boolean): TextEdit {
        if (!insertMode && !line.text.startsWith("^", line.cursor)) openedAt(line)?.let { return typedOver(withoutBox(line, it), entry, insertMode = true, sign) }
        val (text, cursor) = line
        val replaced = if (insertMode) 0 else replacedLength(line, entry)
        val before = text.substring(0, cursor)
        val after = text.substring(cursor + replaced)
        val opened = MatrixNotation.opened(entry) ?: if (raised) PowerNotation.opened(entry) else TextEdit(entry, entry.length)
        val lead = if (sign && endsValue(before)) "*" else ""
        val inserted = lead + ExpressionEditingTokens.entryTextBefore(opened.text, after.firstOrNull())
        val advance = if (opened.text == entry) ExpressionEditingTokens.cursorAdvance(inserted, before) else opened.cursor
        val follows = isSign(text, cursor + replaced) && endsValue(before + inserted)
        val changed = TextEdit(before + inserted + (if (follows) "*" else "") + after, cursor + advance)
        return apart(apart(changed, changed.text.length - after.length), cursor)
    }

    private fun without(line: TextEdit, start: Int, end: Int): TextEdit {
        val before = line.text.substring(0, start)
        val joins = if (isSign(line.text, end) && endsValue(before)) "*" else ""
        return apart(TextEdit(before + joins + line.text.substring(end), start), start)
    }

    private fun apart(line: TextEdit, position: Int): TextEdit = if (raised) PowerNotation.separated(line, position) else line

    /** Leaves out the box and its `^`; the exponent in it goes back into the line. */
    private fun withoutBox(line: TextEdit, box: PowerNotation.Box): TextEdit {
        val start = openerStart(line.text, box)
        val exponent = line.text.substring(box.start, box.end)
        val closed = without(line, box.end, (box.end + 1).coerceAtMost(line.text.length)).text
        return without(TextEdit(closed, start), start, box.start).takeIf { exponent.isNotEmpty() } ?: without(line, start, (box.end + 1).coerceAtMost(line.text.length))
    }

    private fun openerStart(text: String, box: PowerNotation.Box): Int =
        (box.start - LONGEST_OPENER..box.start - 2).first { start -> start >= 0 && PowerNotation.openerLength(text, start) == box.start - start }

    /** The box of the `^`, `e^(` or `10^(` right at the cursor. */
    private fun openedAt(line: TextEdit): PowerNotation.Box? {
        if (!raised) return null
        val opener = PowerNotation.openerLength(line.text, line.cursor) ?: return null
        return PowerNotation.boxAt(line.text, line.cursor + opener - 2)
    }

    private fun unitAt(line: TextEdit): Int =
        (if (grids) MatrixNotation.gridAt(line.text, line.cursor) else null)?.let { it.endExclusive - it.start } ?: unitStartingAt(line.text, line.cursor)?.length ?: minOf(1, line.text.length - line.cursor)

    /** Whether the `*` at [position] is what keeps the sign after it from subtracting. */
    private fun keepsApart(text: String, position: Int): Boolean =
        text.startsWith("*-", position) && endsValue(text.substring(0, position))

    private fun isSign(text: String, position: Int): Boolean = text.startsWith("-", position) && !endsValue(text.substring(0, position))

    /** Whether a `-` behind [text] would subtract from it. */
    private fun endsValue(text: String): Boolean =
        ExpressionEditingTokens.endsOperandAt(text, text.length) && !text.endsWith(CalculatorSymbol.SCIENTIFIC_EXPONENT.storage)

    companion object {
        private const val LONGEST_OPENER = 4

        /** WINDOW and the other lines, whose cursor goes through a function name letter by letter. */
        val LINE = line(calculus = true)

        /** The same for an equation of Y= or the solver. */
        val EQUATION = line(calculus = true, grids = true)

        /** The same where the cursor also goes through the arguments of nDeriv(, fnInt( and Σ(. */
        val TEXT_LINE = line(calculus = false)

        private fun line(calculus: Boolean, grids: Boolean = false) = LineEditor(
            { text, position ->
                ExpressionEditingTokens.templateStartingAt(text, position, calculus) ?: ExpressionEditingTokens.lineTokenStartingAt(text, position)
            },
            { text, position ->
                ExpressionEditingTokens.templateEndingAt(text, position, calculus) ?: ExpressionEditingTokens.lineTokenEndingAt(text, position)
            },
            calculus,
            showsGrids = grids
        )

        /** Home and the boxes of derivatives, integrals and sums, whose cursor crosses every name whole. */
        val HOME = LineEditor(ExpressionEditingTokens::homeTokenStartingAt, ExpressionEditingTokens::homeTokenEndingAt, showsGrids = true)

        /** The boxes of a form or a piecewise template, whose rows have no room for a grid. */
        val ROW = LineEditor(ExpressionEditingTokens::homeTokenStartingAt, ExpressionEditingTokens::homeTokenEndingAt)

        /** The boxes of a fraction. */
        val FRACTION = LineEditor(ExpressionEditingTokens::shownTokenStartingAt, ExpressionEditingTokens::shownTokenEndingAt, calculus = false, showsGrids = true)

        /** Lines that show every character as it is stored. */
        val PLAIN = LineEditor({ _, _ -> null }, { _, _ -> null }, calculus = false, raisesPowers = false)
    }
}
