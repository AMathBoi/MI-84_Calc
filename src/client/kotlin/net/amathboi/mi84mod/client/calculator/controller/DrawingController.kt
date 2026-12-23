package net.amathboi.mi84mod.client.calculator.controller

import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorEvaluation
import net.amathboi.mi84mod.client.calculator.DrawingBasis
import net.amathboi.mi84mod.client.calculator.DrawingChange
import net.amathboi.mi84mod.client.calculator.GraphShade
import net.amathboi.mi84mod.client.calculator.GraphTypeMemory
import net.amathboi.mi84mod.client.calculator.HomeOutcome
import net.amathboi.mi84mod.client.calculator.LocatedFailure
import net.amathboi.mi84mod.client.calculator.ModeSettingsMemory
import net.amathboi.mi84mod.client.calculator.ParameterRange
import net.amathboi.mi84mod.client.calculator.ScreenSettingsMemory
import net.amathboi.mi84mod.client.calculator.StatPlotGraphData
import net.amathboi.mi84mod.client.calculator.WindowSettingsMemory
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState
import net.amathboi.mi84mod.client.calculator.ui.ScreenMode
import net.amathboi.mi84mod.client.calculator.ui.TableViewState

/** The graph's window, and the drawings that stay over the graph while it is the same. */
internal object DrawingController {
    /** The WINDOW fields as numbers, or null while they are no window to draw in. */
    fun window(): GraphWindow? {
        val values = (0..6).map { index ->
            CalculatorDisplayMemory.evaluateForWindow(WindowSettingsMemory.value(index)) ?: return null
        }
        val window = GraphWindow(values[0], values[1], values[2], values[3], values[4], values[5], values[6].toInt())
        return window.takeIf {
            WindowSettingsMemory.supportsGraphBounds(it.xMin, it.xMax, it.yMin, it.yMax) &&
                it.xScale > 0.0 && it.yScale > 0.0 && WindowSettingsMemory.supportsXResolution(values[6])
        }
    }

    /** What the curves of the graph type go through, or null in FUNCTION and while WINDOW holds no such range. */
    fun range(): ParameterRange? = try {
        readRange()
    } catch (_: LocatedFailure) {
        null
    }

    private fun readRange(): ParameterRange? {
        val fields = GraphTypeMemory.type.range.ifEmpty { return null }
        val (first, last, step) = WindowSettingsMemory.range().map(CalculatorDisplayMemory::evaluateForWindow)
        return ParameterRange.of(first, last, step, fields)
    }

    private fun rangeFailure(): CalculatorEvaluation.Failure? = try {
        readRange()
        null
    } catch (located: LocatedFailure) {
        located.failure
    }

    private fun basis() = DrawingBasis(window(), ModeSettingsMemory.usesDegrees(), GraphTypeMemory.type)

    /**
     * Every way to the graph ends here, so that no drawing outlives the window, angle unit or graph type it was made
     * for. A range that no curve can go through, or a plot with lists of different lengths, is an error, and nothing on
     * the graph starts then.
     */
    fun openGraph(state: CalculatorUiState) {
        state.view = CalculatorView.GRAPH
        WindowSettingsMemory.fitSteps()
        state.drawings.open(basis())
        showTable(state)
        (rangeFailure() ?: StatPlotGraphData.failure())?.let {
            state.trace = null
            state.homeError = HomeErrorState(it, CalculatorView.GRAPH)
        }
    }

    /** The table beside the graph needs its place also before it was ever opened. */
    private fun showTable(state: CalculatorUiState) {
        if (ScreenSettingsMemory.mode == ScreenMode.GRAPH_TABLE) {
            TableViewController.show(state.table ?: TableViewState().also { state.table = it })
        }
    }

    /** Adds a region found on the graph that is shown. */
    fun add(state: CalculatorUiState, shade: GraphShade) = state.drawings.add(shade, basis())

    /** Draws what a finished entry asks for and shows it, or erases everything. */
    fun apply(state: CalculatorUiState, outcome: HomeOutcome) {
        when (val change = (outcome as? HomeOutcome.Succeeded)?.drawing) {
            is DrawingChange.Add -> {
                state.view = CalculatorView.GRAPH
                showTable(state)
                state.drawings.add(change.shade, basis())
            }
            DrawingChange.Clear -> state.drawings.clear()
            null -> Unit
        }
    }
}
