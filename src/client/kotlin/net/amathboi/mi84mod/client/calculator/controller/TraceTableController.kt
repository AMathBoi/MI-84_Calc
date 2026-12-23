package net.amathboi.mi84mod.client.calculator.controller

import java.math.BigDecimal
import kotlin.math.abs
import net.amathboi.mi84mod.client.calculator.CalculatorVariable
import net.amathboi.mi84mod.client.calculator.GraphCurves
import net.amathboi.mi84mod.client.calculator.GraphNavigationMath
import net.amathboi.mi84mod.client.calculator.GraphReading
import net.amathboi.mi84mod.client.calculator.GraphType
import net.amathboi.mi84mod.client.calculator.WindowSettingsMemory
import net.amathboi.mi84mod.client.calculator.YEqualsMemory
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow
import net.amathboi.mi84mod.client.calculator.ui.TraceState

/** Two columns of the places that TRACE goes through next. Row [selected] is where its cursor is now. */
class TraceTable(val headers: List<String>, val rows: List<List<String>>, val selected: Int, val ink: Int)

/**
 * The table beside TRACE and CALC on a Graph-Table screen. It starts at the cursor, which then goes down through its
 * rows and scrolls it at the end. Any place without a row, also one before the first, starts it again.
 */
object TraceTableController {
    /** How much of a step may be lost by going there and back. */
    private const val TOLERANCE = 1.0E-6

    /** The table for [count] rows, or null without a cursor on a curve. */
    fun of(state: CalculatorUiState, count: Int, fits: (String) -> Boolean): TraceTable? {
        val trace = state.trace ?: return null
        val curve = trace.functionIndex ?: return null
        val window = DrawingController.window() ?: return null
        val places = places(state, trace, window, count)
        val at = places.indexOfFirst { same(it, trace.x, places) }
        fun cell(reading: GraphReading): String {
            val value = reading.value?.takeIf(Double::isFinite)
            return when {
                value != null -> TableViewController.cellText(BigDecimal.valueOf(value), fits)
                reading.pending -> ""
                else -> "ERR"
            }
        }
        fun known(value: Double) = GraphReading(value, pending = false)
        val rows = places.map { place ->
            when (GraphType.of(curve)) {
                GraphType.PARAMETRIC -> GraphCurves.point(curve, place).let { listOf(cell(it.x), cell(it.y)) }
                else -> listOf(cell(known(place)), cell(GraphCurves.read(curve, place)))
            }
        }
        val names = YEqualsMemory.rowsOf(curve).map(YEqualsMemory::name)
        val headers = if (names.size > 1) names else listOf(GraphType.of(curve).variable.storage) + names
        return TraceTable(headers, rows, at, YEqualsMemory.settings(curve).textInk)
    }

    private fun places(state: CalculatorUiState, trace: TraceState, window: GraphWindow, count: Int): List<Double> {
        state.traceTableStart?.let { start ->
            val places = from(start, trace, window, count + 1)
            val at = places.indexOfFirst { same(it, trace.x, places) }
            if (at in 0 until count) return places.take(count)
            // One step beyond the last row scrolls the others up.
            if (at == count) return places.drop(1).also { state.traceTableStart = it.first() }
        }
        state.traceTableStart = trace.x
        return from(trace.x, trace, window, count)
    }

    private fun from(start: Double, trace: TraceState, window: GraphWindow, count: Int): List<Double> {
        val range = DrawingController.range().takeIf { trace.functionIndex?.let(GraphType::of)?.followsRange == true }
        val step = if (range == null) WindowSettingsMemory.traceStep()?.takeIf { it.isFinite() && it > 0.0 } ?: return listOf(start) else 0.0
        val places = mutableListOf(start)
        while (places.size < count) {
            val next = range?.next(places.last(), 1) ?: GraphNavigationMath.clampedTraceX(places.last(), 1, step, window.xMin, window.xMax)
            if (next == places.last()) break
            places += next
        }
        return places
    }

    private fun same(place: Double, cursor: Double, places: List<Double>): Boolean {
        val step = if (places.size > 1) abs(places[1] - places[0]) else 0.0
        return abs(place - cursor) <= step * TOLERANCE
    }

    /** The place on a function that the selected cell of TABLE stands for, which the graph beside it marks. */
    fun tableCursor(state: CalculatorUiState): TraceState? {
        val table = state.table ?: return null
        val function = TableViewController.selectedFunctionIndex(table) ?: TableViewController.columnIndexAtVisiblePosition(table, 1)
            ?.let { TableViewController.columns()[it] } ?: return null
        if (GraphType.of(function).variable != CalculatorVariable.X) return null
        return TableViewController.xValueAt(table, table.selectedRowIndex)?.let { TraceState(function, it.toDouble()) }
    }
}
