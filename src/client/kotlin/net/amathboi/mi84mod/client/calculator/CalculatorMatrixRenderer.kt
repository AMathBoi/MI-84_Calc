package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.MatrixEditorPart
import net.amathboi.mi84mod.client.calculator.ui.MatrixEditorState
import net.amathboi.mi84mod.client.calculator.ui.MatrixResultCell
import net.minecraft.client.gui.GuiGraphics

/** Draws MATRIX EDIT and matrix answers on Home. Both scroll with the selected cell, so state holds no geometry. */
class CalculatorMatrixRenderer {
    /** The part of a matrix answer that fits: [cells] of the rows and columns shown, and where they are. */
    class ResultLayout internal constructor(
        internal val face: LcdFace,
        internal val cells: List<List<String>>,
        internal val columnWidths: List<Int>,
        internal val firstRow: Int,
        internal val firstColumn: Int,
        /** Size and shown part of a matrix that is larger than the room for it. */
        internal val summary: String?
    ) {
        internal val gridHeight get() = cells.size * lineHeight(face) + 1
        val height get() = gridHeight + 1 + if (summary == null) 0 else lineHeight(LcdFace.SMALL)
        val width get() = columnWidths.sum() + CELL_GAP * (columnWidths.size - 1) + 2 * BRACKET_WIDTH
    }

    /** The texts of recent answers cut into cells, because every frame lays out each visible answer again. */
    private val split = object : LinkedHashMap<String, List<List<String>>>() {
        override fun removeEldestEntry(eldest: Map.Entry<String, List<List<String>>>) = size > KEPT_ANSWERS
    }

    /** Lays out the answer [text] around [selected]. It gets the large face only when all of it then fits. */
    fun layOut(text: String, selected: MatrixResultCell?, width: Int, height: Int, typography: CalculatorTypography): ResultLayout {
        val rows = split.getOrPut(text) { MatrixResultText.rows(text).map { row -> row.map { NegativeSign.answer(it.replace('_', ' ')) } } }
        val columns = rows[0].size
        fun widths(face: LcdFace, shown: List<List<String>>, from: Int): List<Int> = (from until columns).map { column ->
            shown.maxOf { LcdText.inkWidth(it[column], face, typography) }
        }
        fun visible(widths: List<Int>): Int {
            var used = 2 * BRACKET_WIDTH - CELL_GAP
            return widths.takeWhile { used += it + CELL_GAP; used <= width }.size.coerceAtLeast(1)
        }
        for (face in listOf(LcdFace.LARGE, LcdFace.SMALL)) {
            if (rows.size * lineHeight(face) + 2 > height) continue
            // Each column is at least one digit wide, which rules most large answers out unmeasured.
            if (columns * (LcdText.inkWidth("0", face, typography) + CELL_GAP) > width) continue
            val all = widths(face, rows, 0)
            if (visible(all) == columns) return ResultLayout(face, rows, all, 1, 1, null)
        }
        val face = LcdFace.SMALL
        val row = selected?.row ?: 1
        val column = selected?.column ?: 1
        val shownRows = ((height - 2 - lineHeight(face)) / lineHeight(face)).coerceIn(1, rows.size)
        val firstRow = (row - 1 - shownRows / 2).coerceIn(0, rows.size - shownRows)
        val window = rows.subList(firstRow, firstRow + shownRows)
        var firstColumn = 0
        var widths = widths(face, window, 0)
        while (firstColumn + visible(widths) < column) {
            firstColumn++
            widths = widths.drop(1)
        }
        val shownColumns = visible(widths)
        return ResultLayout(
            face,
            window.map { it.subList(firstColumn, firstColumn + shownColumns) },
            widths.take(shownColumns).map { it.coerceAtMost(width - 2 * BRACKET_WIDTH) },
            firstRow + 1,
            firstColumn + 1,
            "${rows.size}×$columns: rows ${firstRow + 1}-${firstRow + shownRows}, cols ${firstColumn + 1}-${firstColumn + shownColumns}"
        )
    }

    fun renderResult(
        guiGraphics: GuiGraphics,
        layout: ResultLayout,
        selected: MatrixResultCell?,
        right: Int,
        top: Int,
        typography: CalculatorTypography
    ) {
        val left = right - layout.width
        renderBracket(guiGraphics, left, left + 1, top, layout.gridHeight)
        renderBracket(guiGraphics, right - 1, right - 2, top, layout.gridHeight)
        layout.cells.forEachIndexed { rowIndex, row ->
            val lineY = top + 1 + rowIndex * lineHeight(layout.face)
            var cellLeft = left + BRACKET_WIDTH
            row.forEachIndexed { columnIndex, text ->
                val cellRight = cellLeft + layout.columnWidths[columnIndex]
                if (selected == MatrixResultCell(layout.firstRow + rowIndex, layout.firstColumn + columnIndex)) {
                    guiGraphics.fill(cellLeft - 1, lineY - 1, cellRight + 1, lineY + layout.face.capHeight + 1, HIGHLIGHT_COLOR)
                }
                val textLeft = (cellRight - LcdText.inkWidth(text, layout.face, typography)).coerceAtLeast(cellLeft)
                LcdText.draw(guiGraphics, text, textLeft, lineY, TEXT_COLOR, layout.face, typography)
                cellLeft = cellRight + CELL_GAP
            }
        }
        layout.summary?.let {
            val textLeft = right - LcdText.inkWidth(it, LcdFace.SMALL, typography)
            LcdText.draw(guiGraphics, it, textLeft, top + layout.gridHeight + 1, QUIET_COLOR, LcdFace.SMALL, typography)
        }
    }

    /** One bracket of an answer or a typed matrix: its [stem] and the column with its tips. */
    fun renderBracket(guiGraphics: GuiGraphics, stem: Int, tip: Int, top: Int, height: Int) {
        guiGraphics.fill(stem, top, stem + 1, top + height, TEXT_COLOR)
        guiGraphics.fill(tip, top, tip + 1, top + 1, TEXT_COLOR)
        guiGraphics.fill(tip, top + height - 1, tip + 1, top + height, TEXT_COLOR)
    }

    /**
     * Name and dimensions, a table of short values, and the entry line of the selected cell with all its digits.
     * [renderEntry] draws the text that is being typed between two edges, with its cursor. It reaches [entryRise] over its line.
     */
    fun renderEditor(
        guiGraphics: GuiGraphics,
        editor: MatrixEditorState,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        cursorVisible: Boolean,
        typography: CalculatorTypography,
        entryRise: Int,
        renderEntry: (left: Int, lineY: Int) -> Unit
    ) {
        val line = lineHeight(LcdFace.SMALL)
        val matrix = editor.matrix
        val columnCount = ((right - left) / LEAST_COLUMN_WIDTH).coerceAtLeast(1)
        val columnWidth = (right - left) / columnCount
        val tableTop = top + line + 3
        val entryY = bottom - line
        val entryTop = entryY - entryRise
        val rowCount = ((entryTop - 3 - tableTop) / line).coerceAtLeast(1)
        val firstRow = firstShown(editor.row, rowCount, matrix.rows)
        val firstColumn = firstShown(editor.column, columnCount, matrix.columns)

        renderHeader(guiGraphics, editor, left, top, cursorVisible, typography)
        val more = listOf(
            firstColumn > 1, firstRow > 1, firstRow + rowCount <= matrix.rows, firstColumn + columnCount <= matrix.columns
        )
        more.forEachIndexed { direction, scrolls ->
            if (scrolls) renderScrollMark(guiGraphics, direction, right - (more.size - direction) * (MARK_SIZE + 2) + 2, top)
        }

        guiGraphics.fill(left, tableTop - 2, right, tableTop - 1, DIVIDER_COLOR)
        for (row in firstRow until minOf(firstRow + rowCount, matrix.rows + 1)) {
            val lineY = tableTop + (row - firstRow) * line
            for (column in firstColumn until minOf(firstColumn + columnCount, matrix.columns + 1)) {
                val cellLeft = left + (column - firstColumn) * columnWidth
                if (editor.part == MatrixEditorPart.CELL && row == editor.row && column == editor.column) {
                    guiGraphics.fill(cellLeft, lineY - 1, cellLeft + columnWidth - 2, lineY + line - 1, HIGHLIGHT_COLOR)
                }
                val text = cellText(matrix[row, column]) { LcdText.inkWidth(it, LcdFace.SMALL, typography) <= columnWidth - 4 }
                LcdText.draw(guiGraphics, NegativeSign.answer(text), cellLeft + 1, lineY, TEXT_COLOR, LcdFace.SMALL, typography)
            }
        }

        guiGraphics.fill(left, entryTop - 2, right, entryTop - 1, DIVIDER_COLOR)
        val label = when (editor.part) {
            MatrixEditorPart.ROWS -> "Rows, 1-99. At most 400 cells"
            MatrixEditorPart.COLUMNS -> "Columns, 1-99. At most 400 cells"
            MatrixEditorPart.CELL -> "${editor.name.display}(${editor.row},${editor.column})="
        }
        LcdText.draw(guiGraphics, label, left, entryY, if (editor.part == MatrixEditorPart.CELL) TEXT_COLOR else QUIET_COLOR, LcdFace.SMALL, typography)
        if (editor.part == MatrixEditorPart.CELL) renderEntry(left + LcdText.width(label, LcdFace.SMALL, typography), entryY)
    }

    /** `MATRIX [A] 2 ×3` with the selected dimension inverted, or its digits and cursor while it is typed. */
    private fun renderHeader(
        guiGraphics: GuiGraphics,
        editor: MatrixEditorState,
        left: Int,
        top: Int,
        cursorVisible: Boolean,
        typography: CalculatorTypography
    ) {
        var textLeft = left
        fun draw(text: String, color: Int = TEXT_COLOR) {
            LcdText.draw(guiGraphics, text, textLeft, top, color, LcdFace.SMALL, typography)
            textLeft += LcdText.width(text, LcdFace.SMALL, typography)
        }
        fun dimension(part: MatrixEditorPart, stored: Int) {
            if (editor.part != part) return draw(stored.toString())
            if (!editor.edited) {
                val ink = LcdText.inkWidth(stored.toString(), LcdFace.SMALL, typography)
                guiGraphics.fill(textLeft - 1, top - 1, textLeft + ink + 1, top + LcdFace.SMALL.capHeight + 1, TEXT_COLOR)
                return draw(stored.toString(), CalculatorRenderer.DISPLAY_INVERTED_TEXT_COLOR)
            }
            val cursorLeft = textLeft + LcdText.width(editor.entry.text.take(editor.entry.cursor), LcdFace.SMALL, typography)
            draw(editor.entry.text)
            if (cursorVisible) {
                val cursorWidth = LcdText.inkWidth("0", LcdFace.SMALL, typography)
                guiGraphics.fill(cursorLeft, top, cursorLeft + cursorWidth, top + LcdFace.SMALL.capHeight, TEXT_COLOR)
            }
            // The cursor after the last digit needs its own place.
            if (editor.entry.cursor == editor.entry.text.length) textLeft += LcdText.width("0", LcdFace.SMALL, typography)
        }
        draw("MATRIX ${editor.name.display} ")
        dimension(MatrixEditorPart.ROWS, editor.matrix.rows)
        draw(" × ")
        dimension(MatrixEditorPart.COLUMNS, editor.matrix.columns)
    }

    /** A small triangle: 0 left, 1 up, 2 down, 3 right. */
    private fun renderScrollMark(guiGraphics: GuiGraphics, direction: Int, left: Int, top: Int) {
        repeat(MARK_SIZE / 2 + 1) { step ->
            val spread = if (direction == 0 || direction == 1) step else MARK_SIZE / 2 - step
            val from = MARK_SIZE / 2 - spread
            val to = MARK_SIZE / 2 + spread + 1
            if (direction == 1 || direction == 2) {
                guiGraphics.fill(left + from, top + 1 + step, left + to, top + 2 + step, TEXT_COLOR)
            } else {
                guiGraphics.fill(left + 1 + step, top + from, left + 2 + step, top + to, TEXT_COLOR)
            }
        }
    }

    private fun firstShown(selected: Int, shown: Int, size: Int): Int =
        (selected - shown / 2).coerceIn(1, (size - shown + 1).coerceAtLeast(1))

    private fun cellText(value: BigDecimal, fits: (String) -> Boolean): String =
        CalculatorNumberFormat.fitting(fits) { digits -> ModeSettingsMemory.formatNumber(value, digits) }

    companion object {
        private const val TEXT_COLOR = CalculatorRenderer.DISPLAY_TEXT_COLOR
        private const val QUIET_COLOR = CalculatorRenderer.DISPLAY_DISABLED_TEXT_COLOR
        private const val DIVIDER_COLOR = CalculatorRenderer.DISPLAY_DIVIDER_COLOR
        private const val HIGHLIGHT_COLOR = CalculatorRenderer.DISPLAY_HIGHLIGHT_COLOR
        const val CELL_GAP = 5
        const val BRACKET_WIDTH = 4
        private const val LEAST_COLUMN_WIDTH = 34
        private const val MARK_SIZE = 5
        private const val KEPT_ANSWERS = 16

        fun lineHeight(face: LcdFace) = if (face == LcdFace.LARGE) 9 else 7
    }
}
