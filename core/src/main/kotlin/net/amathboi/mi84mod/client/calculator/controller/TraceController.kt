package net.amathboi.mi84mod.client.calculator.controller

import kotlin.math.abs
import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorNumberFormat
import net.amathboi.mi84mod.client.calculator.FormatSettingsMemory
import net.amathboi.mi84mod.client.calculator.GraphCurves
import net.amathboi.mi84mod.client.calculator.GraphNavigationMath
import net.amathboi.mi84mod.client.calculator.GraphReading
import net.amathboi.mi84mod.client.calculator.GraphType
import net.amathboi.mi84mod.client.calculator.GraphTypeMemory
import net.amathboi.mi84mod.client.calculator.ModeSettingsMemory
import net.amathboi.mi84mod.client.calculator.PolarCoordinates
import net.amathboi.mi84mod.client.calculator.ScreenSettingsMemory
import net.amathboi.mi84mod.client.calculator.WindowSettingsMemory
import net.amathboi.mi84mod.client.calculator.YEqualsMemory
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow
import net.amathboi.mi84mod.client.calculator.ui.TraceState

/**
 * TRACE on the curves in use, or a free cursor while there is none, and what its footer shows. On a curve over a range
 * [TraceState.x] is the T or θ that both coordinates are calculated from.
 */
object TraceController {
    private const val ROUNDING = 1.0E-12

    /** In the middle of [window] or at the start of the range, unless the place of [last] is still on the graph. */
    fun begin(window: GraphWindow, last: TraceState? = null): TraceState {
        if (last != null && last.functionIndex in YEqualsMemory.used()) {
            val range = DrawingController.range()
            if (if (range == null) last.x in window.xMin..window.xMax else last.x in range) return last.copy()
        }
        val curve = YEqualsMemory.used().firstOrNull()
        val start = DrawingController.range()?.first?.takeIf { curve != null }
        return TraceState(curve, start ?: ((window.xMin + window.xMax) / 2.0), (window.yMin + window.yMax) / 2.0)
    }

    fun handle(command: CalculatorCommand, trace: TraceState, window: GraphWindow) {
        when (command) {
            CalculatorCommand.Left -> moveX(trace, -1, window)
            CalculatorCommand.Right -> moveX(trace, 1, window)
            CalculatorCommand.Up -> moveVertically(trace, -1, window)
            CalculatorCommand.Down -> moveVertically(trace, 1, window)
            else -> Unit
        }
    }

    private fun moveX(trace: TraceState, direction: Int, window: GraphWindow) {
        if (followsRange(trace)) {
            DrawingController.range()?.let { trace.x = it.next(trace.x, direction) }
            return
        }
        val step = if (trace.functionIndex == null) (window.xMax - window.xMin) / ScreenSettingsMemory.graph.columns
        else WindowSettingsMemory.traceStep() ?: return
        if (step.isFinite() && step > 0.0) {
            trace.x = GraphNavigationMath.clampedTraceX(trace.x, direction, step, window.xMin, window.xMax)
        }
    }

    /** To the next function in use, from the last one to the first. */
    private fun moveVertically(trace: TraceState, direction: Int, window: GraphWindow) {
        val current = trace.functionIndex
        if (current == null) {
            trace.y = (trace.y - direction * (window.yMax - window.yMin) / ScreenSettingsMemory.graph.rows).coerceIn(window.yMin, window.yMax)
            return
        }
        val used = YEqualsMemory.used().ifEmpty { return }
        val place = used.indexOf(current)
        trace.functionIndex = used[if (place < 0) 0 else Math.floorMod(place + direction, used.size)]
    }

    /** Whether the cursor goes through the range of the graph type and not along X. */
    private fun followsRange(trace: TraceState): Boolean = trace.functionIndex?.let { GraphType.of(it).followsRange } == true

    fun place(trace: TraceState): GraphCurves.Point =
        trace.functionIndex?.takeIf { followsRange(trace) }?.let { GraphCurves.point(it, trace.x) }
            ?: GraphCurves.Point(GraphReading(trace.x, pending = false), reading(trace))

    /** `T=` or `θ=` with the place on a curve over a range, unless [labels] have it already as the angle of PolarGC. */
    fun parameterLabel(trace: TraceState, fits: (String) -> Boolean = { true }): String? =
        if (followsRange(trace) && !showsOwnAngle(trace)) text("${GraphTypeMemory.type.variable.storage}=", trace.x, fits) else null

    /** With PolarGC a curve of POLAR shows its own r and θ, which can be negative or beyond a full turn. */
    private fun showsOwnAngle(trace: TraceState): Boolean =
        trace.functionIndex?.let(GraphType::of) == GraphType.POLAR && FormatSettingsMemory.usesPolarCoordinates()

    /** The height of the cursor on a function, from one read, so that no value can be taken for undefined while it is calculated. */
    fun reading(trace: TraceState): GraphReading =
        trace.functionIndex?.let { GraphCurves.read(it, trace.x) }
            ?: GraphReading(trace.y, pending = false)

    /**
     * Both coordinates of the footer, in the form FORMAT asks for, with [undefined] in the place of a missing value, which
     * a curve over a range leaves empty. Each has as many digits as [fits].
     */
    fun labels(
        trace: TraceState,
        undefined: String = if (followsRange(trace)) "" else "ERR",
        fits: (String) -> Boolean = { true }
    ): Pair<String, String> {
        val place = place(trace)
        val x = place.x.value
        val y = place.y.value
        fun unknown(reading: GraphReading) = if (reading.pending) "" else undefined
        fun label(name: String, value: Double) = text(name, value, fits)
        if (showsOwnAngle(trace)) return (place.r?.value?.let { label("R=", it) } ?: "R=") to label("θ=", trace.x)
        if (!FormatSettingsMemory.usesPolarCoordinates()) {
            return (x?.let { label("X=", it) } ?: "X=${unknown(place.x)}") to (y?.let { label("Y=", it) } ?: "Y=${unknown(place.y)}")
        }
        if (x == null || y == null) return unknown(if (x == null) place.x else place.y).let { "R=$it" to "θ=$it" }
        return polar(x, y).let { (distance, angle) -> label("R=", distance) to label("θ=", angle) }
    }

    /**
     * R and θ of a point on the graph. What steps or a search leave of a 0 is nothing beside the window, but it would turn
     * the angle at the origin and on the axes.
     */
    fun polar(x: Double, y: Double): Pair<Double, Double> {
        val window = DrawingController.window()
        fun clean(value: Double, span: Double?) = if (span != null && abs(value) < span * ROUNDING) 0.0 else value
        val left = clean(x, window?.let { it.xMax - it.xMin })
        val up = clean(y, window?.let { it.yMax - it.yMin })
        return PolarCoordinates.ofMode().run { distance(left, up) to angle(left, up) }
    }

    private fun text(name: String, value: Double, fits: (String) -> Boolean): String =
        name + CalculatorNumberFormat.trace(value, ModeSettingsMemory.fixedDecimals()) { fits(name + it) }
}
