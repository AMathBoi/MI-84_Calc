package net.amathboi.mi84mod.client.calculator.ui

/** A part of the LCD in its pixels, counted from the left edge and from the first row under the status strip. */
data class LcdArea(val left: Int, val top: Int, val width: Int, val height: Int) {
    /** The first column and row after it. */
    val right: Int get() = left + width
    val bottom: Int get() = top + height

    companion object {
        /** All rows under the status strip. */
        val FULL = LcdArea(0, 0, 142, 74)
    }
}

/**
 * Where a graph goes in its [area]. The [plot] is the same in GRAPH, TRACE and CALC. The rows above and below it are kept
 * for text, which therefore never covers a curve or changes the scale.
 */
data class GraphLayout(val area: LcdArea, val plot: LcdArea, /** The rows of text under the plot. */ val textRows: Int) {
    /** The steps of one pixel from the first to the last column. They are even, so that the middle of a window has a column. */
    val columns: Int get() = plot.width - 1

    /** The steps of one pixel from the first to the last row. */
    val rows: Int get() = plot.height - 1
}

/**
 * The rows of the LCD in which TABLE, the list editor and the trace table draw, over [width] pixels from [left]. The full
 * value of the selected cell is under them, over the whole LCD.
 */
data class TableLayout(
    val left: Int, val width: Int, val columns: Int, val rows: Int, val rowHeight: Int,
    val header: Int, val headerLine: Int, val firstRow: Int, val entryLine: Int, val entry: Int
) {
    /**
     * Where the full value goes that reaches [rise] over its row and ends [depth] under the start of that. It uses the free
     * rows at the bottom of the LCD first and takes the others from the table, of which only whole rows stay.
     */
    fun footer(rise: Int, depth: Int): TableFooter {
        val moved = minOf(rise, LcdArea.FULL.bottom - 1 - depth - entry)
        val line = entryLine - (rise - moved)
        val cut = (0 until rows).map { firstRow + it * rowHeight }.firstOrNull { it + rowHeight > line }
        return TableFooter(line, entry + moved, if (line < entryLine) minOf(line, cut ?: line) - 1 else line)
    }
}

/** The rows of the [line] under a table and of the [text] below it. What the table has from [clearFrom] on is not shown. */
data class TableFooter(val line: Int, val text: Int, val clearFrom: Int)

/** The screen row of MODE: how the graph shares the LCD, and where everything that is drawn beside it goes. */
enum class ScreenMode(val label: String, val graph: GraphLayout, /** The other half, or all of it. */ val other: LcdArea, val table: TableLayout) {
    FULL(
        "Full", GraphLayout(LcdArea.FULL, LcdArea(1, 7, 139, 53), textRows = 2), LcdArea.FULL,
        TableLayout(0, 142, columns = 3, rows = 6, rowHeight = 7, header = 3, headerLine = 11, firstRow = 14, entryLine = 63, entry = 65)
    ),

    /** The graph over Home, Y=, WINDOW, TABLE or the list editor. */
    HORIZONTAL(
        "Horizontal", GraphLayout(LcdArea(0, 0, 142, 37), LcdArea(1, 6, 139, 25), textRows = 1), LcdArea(0, 38, 142, 36),
        TableLayout(0, 142, columns = 3, rows = 3, rowHeight = 6, header = 39, headerLine = 45, firstRow = 47, entryLine = 65, entry = 67)
    ),

    /** The graph to the left of TABLE. */
    GRAPH_TABLE(
        "Graph-Table", GraphLayout(LcdArea(0, 0, 86, 74), LcdArea(1, 7, 83, 53), textRows = 2), LcdArea(87, 0, 55, 66),
        TableLayout(87, 55, columns = 2, rows = 8, rowHeight = 7, header = 1, headerLine = 7, firstRow = 9, entryLine = 65, entry = 67)
    );

    /** Whether the graph shares the LCD while [view] has the keys. */
    fun splits(view: CalculatorView): Boolean = view in when (this) {
        FULL -> emptySet()
        HORIZONTAL -> lowerViews + CalculatorView.GRAPH
        GRAPH_TABLE -> setOf(CalculatorView.GRAPH, CalculatorView.TABLE)
    }

    /** Which half [view] is while it has the keys, for the screen reader. */
    fun placeOf(view: CalculatorView): String = when {
        !splits(view) -> ""
        view == CalculatorView.GRAPH -> if (this == HORIZONTAL) ", in the upper half" else ", in the left half"
        else -> if (this == HORIZONTAL) ", in the lower half" else ", in the right half"
    }

    companion object {
        /** What can be under the graph. Every other screen takes the whole LCD. */
        val lowerViews = setOf(
            CalculatorView.HOME, CalculatorView.Y_EQUALS, CalculatorView.WINDOW, CalculatorView.TABLE, CalculatorView.LIST_EDITOR
        )
    }
}
