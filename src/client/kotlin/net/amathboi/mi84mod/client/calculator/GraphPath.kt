package net.amathboi.mi84mod.client.calculator

import java.util.BitSet
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow

/**
 * The points of one curve over [range], in order and as far as they are known. One thread at a time adds to it while
 * another may read. A point with an undefined coordinate is not there, so it has [Double.NaN] twice.
 */
class GraphPath(private val range: ParameterRange) {
    private val xs = DoubleArray(range.steps + 1)
    private val ys = DoubleArray(range.steps + 1)

    /** How many points are known. */
    @Volatile
    var size = 0
        private set
    val done: Boolean get() = size == xs.size

    /** Where the next point is. */
    val next: Double get() = range.at(size)

    fun add(x: Double?, y: Double?) {
        val defined = x != null && y != null && x.isFinite() && y.isFinite()
        xs[size] = if (defined) checkNotNull(x) else Double.NaN
        ys[size] = if (defined) checkNotNull(y) else Double.NaN
        size++
    }

    /** The point at [index], or null where there is none. */
    fun point(index: Int): StatPlotPoint? = if (xs[index].isNaN()) null else StatPlotPoint(xs[index], ys[index])
}

/**
 * The pixels of a [path] in a plot of [width] by [height] pixels, both counted from 0 to their last one. Neighboring points
 * are connected and an undefined one leaves a gap. Only new points are drawn, and however many there are, no more
 * than the plot has to be filled.
 */
class GraphRaster(
    private val path: GraphPath,
    private val window: GraphWindow,
    private val style: FunctionLineStyle,
    private val width: Int,
    private val height: Int
) {
    /** Pixels from [left] until [right] of one row. */
    data class Run(val left: Int, val right: Int, val row: Int)

    private val pixels = BitSet((width + 1) * (height + 1))
    private var drawn = 0
    private var toNextDot = 0
    private var runs = emptyList<Run>()

    /** Everything that is known now. */
    fun runs(): List<Run> {
        val known = path.size
        if (drawn == known) return runs
        for (index in drawn until known) connect(if (index == 0) null else path.point(index - 1), path.point(index))
        drawn = known
        runs = (0..height).flatMap(::rowRuns)
        return runs
    }

    private fun connect(from: StatPlotPoint?, to: StatPlotPoint?) {
        if (to == null) return
        if (from == null) toNextDot = 0
        val segment = StatPlotGraphData.clipSegment(from ?: to, to, window.xMin, window.xMax, window.yMin, window.yMax) ?: return
        val startX = column(segment.start.x) ?: return
        val startY = row(segment.start.y) ?: return
        val endX = column(segment.end.x) ?: return
        val endY = row(segment.end.y) ?: return
        val steps = max(abs(endX - startX), abs(endY - startY))
        // The last point of the segment before is already there, unless this one only comes into the plot.
        for (step in (if (segment.start != from || steps == 0) 0 else 1)..steps) {
            val progress = if (steps == 0) 0.0 else step.toDouble() / steps
            dot((startX + (endX - startX) * progress).roundToInt(), (startY + (endY - startY) * progress).roundToInt())
        }
    }

    private fun dot(column: Int, row: Int) {
        if (toNextDot == 0) {
            for (y in row until row + style.width) for (x in column until column + style.width) {
                if (x in 0..width && y in 0..height) pixels.set(y * (width + 1) + x)
            }
            toNextDot = style.dotDistance
        }
        toNextDot--
    }

    private fun column(x: Double): Int? = ((x - window.xMin) / (window.xMax - window.xMin) * width).takeIf(Double::isFinite)?.roundToInt()

    private fun row(y: Double): Int? = (height - (y - window.yMin) / (window.yMax - window.yMin) * height).takeIf(Double::isFinite)?.roundToInt()

    private fun rowRuns(row: Int): List<Run> = buildList {
        val start = row * (width + 1)
        var from = pixels.nextSetBit(start)
        while (from in start..start + width) {
            val until = pixels.nextClearBit(from).coerceAtMost(start + width + 1)
            add(Run(from - start, until - start, row))
            from = pixels.nextSetBit(until)
        }
    }
}
