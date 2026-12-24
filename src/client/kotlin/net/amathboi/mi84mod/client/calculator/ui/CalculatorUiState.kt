package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorDrawings
import net.amathboi.mi84mod.client.calculator.RunningCalculation
import net.amathboi.mi84mod.client.calculator.ZoomMemory
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer

enum class CalculatorView {
    HOME,
    Y_EQUALS,
    WINDOW,
    TABLE_SETUP,
    STAT_PLOT,
    FORMAT,
    MODE,
    ZOOM,
    ZOOM_FACTORS,
    COMPACT_MENU,
    LIST_EDITOR,
    TABLE,
    GRAPH,
    SOLVER,
    MATRIX_EDITOR,
    STATISTICS_FORM,
    DISTRIBUTION_FORM,
    STATISTICS_RESULTS
}

enum class ZoomTab {
    ZOOM,
    MEMORY
}

enum class ZoomGraphOperation {
    BOX,
    IN,
    OUT
}

data class ZoomMenuOption(val hotkey: String, val label: String)

data class ZoomGraphState(
    val operation: ZoomGraphOperation,
    var x: Double,
    var y: Double,
    var anchorX: Double? = null,
    var anchorY: Double? = null
)

/** The place on the function in [functionIndex], or with none in use a cursor that moves freely over the graph. */
data class TraceState(var functionIndex: Int?, var x: Double, var y: Double = 0.0)

data class GraphWindow(
    val xMin: Double,
    val xMax: Double,
    val xScale: Double,
    val yMin: Double,
    val yMax: Double,
    val yScale: Double,
    val xResolution: Int
)

/** Transient calculator UI state. Persistent calculator data remains in the memory stores. */
class CalculatorUiState {
    /** The screen that takes the keys. */
    var view = CalculatorView.HOME
        set(value) {
            field = value
            if (value in ScreenMode.lowerViews) lowerView = value
        }

    /** What stays under the graph of a [ScreenMode.HORIZONTAL] screen while the graph has the keys. */
    var lowerView = CalculatorView.HOME
        private set
    /** While present, the answer to the Home entry, a SOLVE or an item of the CALC menu is awaited and only stopping it is possible. */
    var calculation: RunningCalculation? = null
    /** ZoomFit was chosen and waits for the values it has to fit. */
    var zoomFitWaiting = false
    /** While present, the error screen over Home, the solver, a matrix, a statistics form or the graph takes every key; see [HomeErrorState]. */
    var homeError: HomeErrorState? = null
    /** While present, CATALOG covers [view], which stays the editor to paste into. */
    var catalog: CatalogState? = null
    /** While present, the RCL prompt or a menu opened from it takes every key over that editor. */
    var recall: RecallState? = null
    /** Why the last key changed nothing in the entry line, if it did not. */
    var notice: EntryNotice? = null
    var modifier = ModifierLayer.NORMAL
    var alphaLocked = false
    /** The selected history line, counted from the newest. */
    var historyNavigationPosition = 0
        set(value) {
            field = value
            historyScroll = 0
        }

    /** How far that line is scrolled, in steps of Right. The renderer keeps it within what there is to see. */
    var historyScroll = 0
    var entryRecallPosition = 0
    var insertMode = false
    /** Another cursor, or none, also ends what the CALC menu asks for with this one. */
    var trace: TraceState? = null
        set(value) {
            if (value == null) lastTrace = field ?: lastTrace
            field = value
            graphCalc = null
        }

    /** Where TRACE was left. */
    var lastTrace: TraceState? = null
        private set

    /** The first row of the table that follows [trace]. */
    var traceTableStart: Double? = null
    /** While present, an item of the CALC menu asks for places with [trace], or shows what it found there. */
    var graphCalc: GraphCalcState? = null
    var zoomGraph: ZoomGraphState? = null
    var zoomTab = ZoomTab.ZOOM
    var zoomSelectedIndex = 0
    var memorySelectedIndex = 0
    var factorSelectedIndex = ZoomMemory.selectedDenominatorIndex()
    var compactMenu: CompactMenuState? = null
    var functionMenu: FunctionMenuState? = null
    val matrixSize = MatrixSizeState()
    var fractionTemplate: FractionTemplateState? = null
    /** While present, the number of pieces is asked over the editor that gets the template. */
    var pieceCount: PieceCountState? = null
    /**
     * The innermost open template of boxes is the editor for everything typed or pasted, also from a menu or a
     * fraction opened over it, until it is put back into its [TemplatePlace].
     */
    var template: BoxTemplateState? = null
    val yEquals = YEqualsViewState()
    var listEditor: ListEditorState? = null
    var table: TableViewState? = null
    var solver: SolverState? = null
    var matrixEditor: MatrixEditorState? = null
    /** Kept after the form closes, so that it opens again with the same lists. */
    var statisticsForm: StatisticsFormState? = null
    /** Kept in the same way. It lies over the entry line that its call is for. */
    var distributionForm: DistributionFormState? = null
    var statisticsResults: StatisticsResultsState? = null
    /** The marked element while a matrix answer is the selected history line. */
    var matrixResultCell = MatrixResultCell(1, 1)
    var statPlot: StatPlotViewState? = null
    val drawings = CalculatorDrawings()
}
