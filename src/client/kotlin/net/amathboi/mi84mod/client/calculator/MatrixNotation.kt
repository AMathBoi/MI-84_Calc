package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ExpressionEditingTokens.TextEdit

/**
 * Typed matrices as [MathDisplay.MATHPRINT] shows and edits them. The text stays `[[1,2][3,4]]`; it is a grid as soon as
 * every row is closed and as long as the first one. Anything else in brackets stays text.
 */
object MatrixNotation {
    /** Rows and columns that F3 offers. A typed grid may have more. */
    const val LARGEST = 6

    /** A matrix that starts at [start]. A cell opens at the `[` or `,` before it and ends at the `,` or `]` behind it. */
    data class Grid(val start: Int, val rows: List<List<PowerNotation.Box>>) {
        val cells: List<PowerNotation.Box> = rows.flatten()
        val endExclusive: Int get() = cells.last().end + 2

        /** Where the cursor goes from the end of [cell]: into the next one, or behind the grid. */
        fun after(cell: PowerNotation.Box): Int = cells.getOrNull(cells.indexOf(cell) + 1)?.start ?: endExclusive

        fun before(cell: PowerNotation.Box): Int = cells.getOrNull(cells.indexOf(cell) - 1)?.end ?: start
    }

    /** What F3 types for a chosen size. */
    fun entry(rows: Int, columns: Int): String = "[$rows×$columns]"

    /** [entry] as the grid of zeros that it stands for, with the cursor in the first cell, or null for any other text. */
    fun opened(entry: String): TextEdit? = SIZE.matchEntire(entry)?.destructured?.let { (rows, columns) ->
        TextEdit(List(rows.toInt()) { List(columns.toInt()) { "0" }.joinToString(",", "[", "]") }.joinToString("", "[", "]"), 2)
    }

    /** The grid at [position], or null. */
    fun gridAt(text: String, position: Int): Grid? {
        if (!text.startsWith("[[", position)) return null
        val rows = mutableListOf<List<PowerNotation.Box>>()
        var index = position + 1
        while (text.getOrNull(index) == '[') {
            val row = mutableListOf<PowerNotation.Box>()
            do {
                val end = cellEnd(text, index + 1) ?: return null
                row += PowerNotation.Box(index, end)
                index = end
            } while (text[index] == ',')
            if (rows.isNotEmpty() && row.size != rows[0].size) return null
            rows += row
            index++
        }
        return if (text.getOrNull(index) == ']') Grid(position, rows) else null
    }

    fun occursIn(text: String): Boolean = firstIn(text) != null

    fun firstIn(text: String, from: Int = 0): Grid? {
        var position = text.indexOf("[[", from)
        while (position >= 0) {
            gridAt(text, position)?.let { return it }
            position = text.indexOf("[[", position + 1)
        }
        return null
    }

    /** Where the cell that starts at [start] ends, or null when its brackets do not match. */
    private fun cellEnd(text: String, start: Int): Int? {
        val open = ArrayDeque<Char>()
        for (index in start until text.length) when (val character = text[index]) {
            '(', '{', '[' -> open += character
            ',' -> if (open.isEmpty()) return index
            ')', '}', ']' -> {
                if (open.isEmpty()) return index.takeIf { character == ']' }
                if (OPENING[CLOSING.indexOf(character)] != open.removeLast()) return null
            }
        }
        return null
    }

    /** The grids whose cells hold [cursor], each inside the one before it. */
    fun around(text: String, cursor: Int): List<Pair<Grid, PowerNotation.Box>> {
        val result = mutableListOf<Pair<Grid, PowerNotation.Box>>()
        var grid = firstIn(text)
        while (grid != null && grid.start < cursor) {
            val cell = grid.cells.firstOrNull { cursor in it.start..it.end }
            if (cell != null) result += grid to cell
            grid = firstIn(text, cell?.start ?: grid.endExclusive)
        }
        return result
    }

    /** The grid that ends right before [position]. */
    fun endingAt(text: String, position: Int): Grid? {
        if (!text.startsWith("]]", position - 2)) return null
        var grid = firstIn(text, around(text, position).lastOrNull()?.second?.start ?: 0)
        while (grid != null && grid.endExclusive < position) grid = firstIn(text, grid.endExclusive)
        return grid?.takeIf { it.endExclusive == position }
    }

    /** Where Up (-1) goes from the cell with [cursor]: to the end of the one above; Down (1) to the start of the one below. */
    fun beside(text: String, cursor: Int, direction: Int): Int? = around(text, cursor).asReversed().firstNotNullOfOrNull { (grid, cell) ->
        val row = grid.rows.indexOfFirst { cell in it }
        grid.rows.getOrNull(row + direction)?.get(grid.rows[row].indexOf(cell))?.let { if (direction < 0) it.end else it.start }
    }

    /** What separates the places for a cursor at [position]: the brackets that open a grid, or what is between two cells. */
    fun gapAt(text: String, position: Int): String? {
        val end = if (gridAt(text, position) != null) position + 2 else around(text, position).lastOrNull()?.let { (grid, cell) ->
            grid.after(cell).takeIf { position == cell.end }
        }
        return end?.let { text.substring(position, it) }
    }

    /** [content] of a cell, which cannot become two: a comma that would split it puts it in parentheses. */
    fun undivided(content: TextEdit): TextEdit {
        val end = cellEnd("${content.text}]", 0) ?: return content
        return if (end == content.text.length) content else TextEdit("(${content.text})", content.cursor + 1)
    }

    private val SIZE = Regex("\\[([1-9])×([1-9])]")
    private const val OPENING = "({["
    private const val CLOSING = ")}]"
}
