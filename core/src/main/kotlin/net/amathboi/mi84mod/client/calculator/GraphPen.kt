package net.amathboi.mi84mod.client.calculator

/**
 * Draws one curve in its [style] on a plot from [left] to [right] and [top] to [bottom], all inside. The curve goes from
 * column to column, and [fill] gets each piece with exclusive right and lower edges. Solid lines have no gaps where they
 * are steep, so that dots always mean a dotted line.
 */
class GraphPen(
    private val style: FunctionLineStyle,
    private val left: Int,
    private val right: Int,
    private val top: Int,
    private val bottom: Int,
    private val fill: (left: Int, top: Int, right: Int, bottom: Int) -> Unit
) {
    private val size = style.width
    private var y: Int? = null

    /** The way along the curve to the next dot. */
    private var toNextDot = 0

    /** Ends the curve, where the function is undefined or jumps. */
    fun lift() {
        y = null
    }

    /** Goes on to row [y] of [column], or starts there after [lift]. Rows outside the plot are cut off. */
    fun moveTo(column: Int, y: Int) {
        val row = y.coerceIn(top - OUTSIDE, bottom + OUTSIDE)
        val before = this.y
        this.y = row
        if (style.dotted) return dots(column, before, row)
        // From where the last column ended, without its own row.
        val from = if (before == null || before == row) row else if (before < row) before + 1 else before - 1
        draw(column, minOf(from, row), maxOf(from, row) + size)
    }

    private fun dots(column: Int, before: Int?, row: Int) {
        if (before == null) toNextDot = 0
        val way = if (before == null || before == row) listOf(row)
        else if (before < row) (before + 1..row).toList() else (before - 1 downTo row).toList()
        way.forEach { step ->
            if (toNextDot == 0) {
                draw(column, step, step + size)
                toNextDot = style.dotDistance
            }
            toNextDot--
        }
    }

    private fun draw(column: Int, from: Int, until: Int) {
        val upper = maxOf(from, top)
        val lower = minOf(until, bottom + 1)
        val end = minOf(column + size, right + 1)
        if (column in left..right && upper < lower) fill(column, upper, end, lower)
    }

    private companion object {
        /** Far enough that no part of a line outside the plot is seen in it. */
        const val OUTSIDE = 3
    }
}
