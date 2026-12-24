package net.amathboi.mi84mod.client.calculator

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import net.amathboi.mi84mod.client.calculator.controller.CalculatorController
import net.amathboi.mi84mod.client.calculator.controller.GraphCalcController
import net.amathboi.mi84mod.client.calculator.controller.ListEditorController
import net.amathboi.mi84mod.client.calculator.controller.SolverController
import net.amathboi.mi84mod.client.calculator.controller.StatPlotViewController
import net.amathboi.mi84mod.client.calculator.controller.TableViewController
import net.amathboi.mi84mod.client.calculator.controller.TraceTable
import net.amathboi.mi84mod.client.calculator.controller.TraceTableController
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer
import net.amathboi.mi84mod.client.calculator.ui.BoxTemplateState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.CalculusTemplateState
import net.amathboi.mi84mod.client.calculator.ui.CatalogNeed
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuAction
import net.amathboi.mi84mod.client.calculator.ui.FieldRows
import net.amathboi.mi84mod.client.calculator.ui.FractionTemplateState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuAction
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuDefinitions
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuTab
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorOption
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState
import net.amathboi.mi84mod.client.calculator.ui.LcdPlotInk
import net.amathboi.mi84mod.client.calculator.ui.LinePan
import net.amathboi.mi84mod.client.calculator.ui.ListAnswerLines
import net.amathboi.mi84mod.client.calculator.ui.LcdArea
import net.amathboi.mi84mod.client.calculator.ui.MatrixSizeState
import net.amathboi.mi84mod.client.calculator.ui.ModeRowLayout
import net.amathboi.mi84mod.client.calculator.ui.PieceCountState
import net.amathboi.mi84mod.client.calculator.ui.PiecewiseTemplateState
import net.amathboi.mi84mod.client.calculator.ui.ScreenMode
import net.amathboi.mi84mod.client.calculator.ui.SolverScreen
import net.amathboi.mi84mod.client.calculator.ui.SolverState
import net.amathboi.mi84mod.client.calculator.ui.StatPlotScreen
import net.amathboi.mi84mod.client.calculator.ui.WizardForm
import net.amathboi.mi84mod.client.calculator.ui.YEqualsColumn
import net.amathboi.mi84mod.client.calculator.ui.ZoomTab
import net.minecraft.client.gui.GuiGraphics

/** Draws calculator LCD views. It owns no calculator behavior or persistent state. */
class CalculatorRenderer(private val controller: CalculatorController) {
    companion object {
        // Renderer offsets use quarter-GUI-unit "source" coordinates, the same physical size as the
        // 0.3 texture's pixels, so each view's established spacing keeps its meaning. Geometry comes
        // from the Block Classic physical layout.
        private const val SOURCE_PER_GUI = 4
        private const val TEXTURE_WIDTH = CalculatorKeyLayout.SOURCE_WIDTH * SOURCE_PER_GUI
        private const val TEXTURE_HEIGHT = CalculatorKeyLayout.SOURCE_HEIGHT * SOURCE_PER_GUI

        // Calculator LCD content bounds (below the status strip) in source units.
        private const val DISPLAY_LEFT = CalculatorKeyLayout.LCD_X * SOURCE_PER_GUI
        private const val DISPLAY_TOP =
            (CalculatorKeyLayout.LCD_Y + CalculatorKeyLayout.STATUS_STRIP_HEIGHT + 1) * SOURCE_PER_GUI
        private const val DISPLAY_RIGHT =
            (CalculatorKeyLayout.LCD_X + CalculatorKeyLayout.LCD_WIDTH) * SOURCE_PER_GUI
        private const val DISPLAY_BOTTOM =
            (CalculatorKeyLayout.LCD_Y + CalculatorKeyLayout.LCD_HEIGHT) * SOURCE_PER_GUI
        private const val DISPLAY_PADDING = 8
        /** The same in pixels of the LCD. */
        private const val DISPLAY_INSET = DISPLAY_PADDING / SOURCE_PER_GUI
        /** The first row of text in an editor, which leaves room for notation above it. */
        private const val EDITOR_TOP = 3
        // Structured notation rises above its row; the first compact row starts one unit lower.
        private const val STRUCTURED_SYMBOL_TOP_INSET = 4
        private val FRACTION_NAMES = listOf("frac(", "mixed(")
        /** Stands in the edited line for the fraction whose boxes are open. */
        private const val OPEN_PART = "\uE0FF"
        private const val OPEN_FRACTION = "frac($OPEN_PART,$OPEN_PART)"
        /** The row of its base over which an exponent stands. */
        private const val POWER_BOTTOM = 2
        private val LOGIC_WORDS = Regex(" ?(and|xor|or) ?")
        /** Raw names of older files. Raw `Y0` is Y times 0, so it stays as it is. */
        private val Y_FUNCTION_TOKEN_PATTERN = Regex("Y([1-9])")
        private const val ROOT_CONTENT_GAP = 1
        private const val COMBINATORIC_OPERATOR_GAP = 1
        /** Lines of Y= that fit the screen in every size, which are as many as FUNCTION has rows. */
        private const val DISPLAY_LINE_HEIGHT = 7
        private const val HOME_DIVIDER_BAND = 3

        /** More than the Home screen can hold, so a list of 999 elements is not measured in every frame. */
        private const val LCD_CHARACTERS = 600
        /** The arrow where a line goes on, with the gap beside it. */
        private const val LINE_MARK_WIDTH = 4
        private const val LINE_MARK_HEIGHT = 5
        /** How many digits one press of Left or Right moves a selected history line. */
        private const val HISTORY_SCROLL_CELLS = 4
        private const val WRAPPED_TEXTS_KEPT = 64
        internal const val DISPLAY_TEXT_COLOR = 0xFF1D2A21.toInt()
        internal const val DISPLAY_DIVIDER_COLOR = 0xFF6D7A68.toInt()
        internal const val DISPLAY_DISABLED_TEXT_COLOR = 0xFF5A6858.toInt()
        internal const val DISPLAY_HIGHLIGHT_COLOR = 0xFF97A38D.toInt()
        internal const val DISPLAY_INVERTED_TEXT_COLOR = 0xFFC8D2BC.toInt()
        private const val DISPLAY_MENU_BACKGROUND_COLOR = 0xFFC8D2BC.toInt()
        private const val STATUS_TEXT_COLOR = 0xFFF1F3E7.toInt()
        private const val STATUS_TEXT_INSET = 2
        private const val STATUS_MODIFIER_GAP = 4
        private const val HALVES_WIDTH = 9
        private const val MODE_SELECTION_COLOR = DISPLAY_TEXT_COLOR
        private const val MODE_VISIBLE_ROWS = 10
        private const val ZOOM_VISIBLE_ROWS = 9
        private const val COMPACT_MENU_VISIBLE_ROWS = 9
        private const val FUNCTION_MENU_LINE_HEIGHT = 7
        // The Mode page may use the LCD's bottom padding strip.
        private const val MODE_BOTTOM_EXTENSION = 8
        private const val MODE_SELECTION_PADDING = 1
        private const val SOLUTION_MARK_SIZE = 3
        private const val PIECEWISE_BRACE_WIDTH = 5
        private const val PIECEWISE_SEPARATOR_WIDTH = 8
        /** Space behind a completed template, so that a condition does not run into the text after it. */
        private const val PIECEWISE_END_GAP = 3
        private const val PIECEWISE_FIELD_LINE_HEIGHT = 10
        /** A template next to other text keeps at least this much width; the line pans or wraps instead. */
        private const val PIECEWISE_LEAST_WIDTH = 60
        private const val PARENTHESIS_WIDTH = 3
        private const val MISSING_BOX_WIDTH = 5
        private const val LEAST_EXPRESSION_WIDTH = 16
        private const val SOLVER_SUMMARY_LINES = 3
        /** The open calculus template: room for its sign, d over dX around their line, and between rows. */
        private const val CALCULUS_SIGN_WIDTH = 13
        private const val DERIVATIVE_TOP = -4
        private const val DERIVATIVE_BOTTOM = 10
        private const val CALCULUS_ROW_GAP = 5

        /** Home uses the large TI-style face; every other view keeps the compact menu face. */
        private val HOME_TYPE = LcdTypeScale(LcdFace.LARGE, LcdFace.SMALL, 9, fractionBar = 3, partGap = 1)
        private val COMPACT_TYPE = LcdTypeScale(LcdFace.SMALL, LcdFace.MINI, DISPLAY_LINE_HEIGHT, fractionBar = 2, partGap = 0)
        /** An exponent on Home, and everything that is raised over it. */
        private val POWER_TYPE = LcdTypeScale(LcdFace.SMALL, LcdFace.SMALL, DISPLAY_LINE_HEIGHT, fractionBar = 2, partGap = 1)
        /** The boxes of a fraction and other small parts, which are one line of text with raised exponents. */
        private val SMALL_PART = LcdTypeScale(LcdFace.SMALL, LcdFace.SMALL, DISPLAY_LINE_HEIGHT, fractionBar = 2, partGap = 0, oneLine = true)
        private val MINI_PART = LcdTypeScale(LcdFace.MINI, LcdFace.MINI, DISPLAY_LINE_HEIGHT, fractionBar = 2, partGap = 0, oneLine = true)
    }

    /** Pixel metrics for one LCD text size and its structured-math parts. */
    private data class LcdTypeScale(
        val base: LcdFace,
        val part: LcdFace,
        val lineHeight: Int,
        val fractionBar: Int,
        val partGap: Int,
        /** Whether exponents are the only notation. */
        val oneLine: Boolean = false
    ) {
        val power: LcdTypeScale get() = when {
            oneLine -> if (base == LcdFace.LARGE) SMALL_PART else this
            base == LcdFace.LARGE -> POWER_TYPE
            else -> COMPACT_TYPE
        }
        val parts: LcdTypeScale get() = if (part == LcdFace.MINI) MINI_PART else SMALL_PART
        val numeratorTop get() = fractionBar - partGap - part.capHeight
        val denominatorTop get() = fractionBar + 1 + partGap
        val rootIndexTop get() = 2 - part.capHeight + (base.capHeight - 5) / 2
        val operandTop get() = base.capHeight - part.capHeight + 1
    }

    private val state get() = controller.state
    private val graphRenderer = CalculatorGraphRenderer(controller)
    private val catalogRenderer = CalculatorCatalogRenderer()
    private val recallRenderer = CalculatorRecallRenderer()
    private val matrixRenderer = CalculatorMatrixRenderer()
    private val statisticsRenderer = CalculatorStatisticsRenderer()
    private val functionRenderer = CalculatorFunctionRenderer()
    private data class WrapKey(val text: String, val available: Int, val face: LcdFace, val typography: CalculatorTypography)
    private data class EditorCursorBounds(
        val left: Int,
        val width: Int,
        val topOffset: Int,
        val bottomOffset: Int,
        val fullCell: Boolean,
        val face: LcdFace
    )
    private data class PiecewiseRow(val value: String, val condition: String, val topOffset: Int, val height: Int)
    private data class PiecewiseLayout(val rows: List<PiecewiseRow>, val valueWidth: Int, val conditionWidth: Int) {
        val width get() = PIECEWISE_BRACE_WIDTH + valueWidth + PIECEWISE_SEPARATOR_WIDTH + conditionWidth + PIECEWISE_END_GAP
        /** The brace reaches one unit over the first and under the last row. */
        val height get() = rows.sumOf(PiecewiseRow::height) + 2
    }
    /** Where the parts of one piece of notation go: [expression] on the line, everything else around it. */
    private data class CalculusLayout(
        val expression: String,
        val expressionType: LcdTypeScale,
        val expressionLeft: Int,
        val expressionWidth: Int,
        val expressionTop: Int,
        val expressionBottom: Int,
        /** Text in the compact face with its position from the left edge and the top of the line. */
        val parts: List<CalculusPart>,
        val width: Int,
        val top: Int,
        val bottom: Int
    )
    private data class CalculusPart(val text: String, val left: Int, val top: Int, val missing: Boolean = false)
    /** Where the cells of a typed matrix go. Columns start at the left edge, rows and [top] count from the line that the matrix is centered on. */
    private class GridLayout(val columnLefts: List<Int>, val columnWidths: List<Int>, val rowLines: List<Int>, val top: Int, val height: Int, val width: Int)
    private val linePan = LinePan(LINE_MARK_WIDTH)
    /** The same for the lines of a wrapped entry that is taller than its place. */
    private val entryLines = LinePan(0)
    /** Where a line that is cut may have letters. One that is cut itself could be read as another, such as `+` as `-`. */
    private var wholeLetters: IntRange? = null
    private val wrappedText = HashMap<WrapKey, List<String>>()
    /** Width for a stacked piecewise template, or null in rows of fixed height, which only name it. */
    private var piecewiseRoom: Int? = null
    /** Layouts of the current frame, which measures each template several times. */
    private val piecewiseLayouts = HashMap<Pair<MathDisplayToken.Piecewise, Int>, PiecewiseLayout>()
    /**
     * Width for each derivative, integral or sum, or null where one is drawn as the text that is edited or
     * wrapped. Only with [calculusStacked] it is drawn as notation; a row of fixed height shortens the text.
     */
    private var calculusRoom: Int? = null
    private var calculusStacked = false
    /** Home wraps or pans a call that is text; everywhere else it ends in dots where its room does. */
    private var calculusWraps = false
    private val calculusLayouts = HashMap<Triple<String, Int, LcdTypeScale>, CalculusLayout>()
    /** Whether exponents are raised in MathPrint. The plain rows of TBLSET and of an asked X show `2^3` as it is typed. */
    private var raisesPowers = true
    /** Whether a typed matrix is a grid in MathPrint. Rows of fixed height show it as it is typed. */
    private var grids = false
    private val gridLayouts = HashMap<List<Any?>, GridLayout>()
    private val boxedTexts = HashMap<ExpressionEditingTokens.TextEdit, ExpressionEditingTokens.TextEdit>()
    private var type = COMPACT_TYPE
    /** Where a view that can be in one half of the LCD draws now. */
    private var area = LcdArea.FULL
    /** Whether that half takes the keys and shows a cursor. */
    private var keysHere = true
    private var x = 0
    private var y = 0
    private var width = 0
    private var height = 0
    private var reduceMotion = false
    private var typography = CalculatorTypography.PIXEL

    private fun blinkVisible(): Boolean = reduceMotion || (System.currentTimeMillis() / 500L) % 2L == 0L

    /** The RCL prompt has the only cursor while it is open. */
    private fun entryCursorVisible(): Boolean = keysHere && state.recall == null && state.calculation == null && blinkVisible()

    fun render(
        guiGraphics: GuiGraphics,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        reduceMotion: Boolean = false,
        typography: CalculatorTypography = CalculatorTypography.PIXEL
    ) {
        this.x = x
        this.y = y
        this.width = width
        this.height = height
        this.reduceMotion = reduceMotion
        this.typography = typography
        piecewiseRoom = null
        piecewiseLayouts.clear()
        raisesPowers = true
        calculusRoom = null
        calculusLayouts.clear()
        gridLayouts.clear()
        grids = false
        type = COMPACT_TYPE
        renderModeIndicator(guiGraphics)
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        // Every view is clipped to the LCD glass below the status strip.
        CalculatorClip.push(
            guiGraphics,
            (x + DISPLAY_LEFT * scaleX).toInt(),
            (y + (DISPLAY_TOP - SOURCE_PER_GUI) * scaleY).toInt(),
            (x + DISPLAY_RIGHT * scaleX).toInt(),
            (y + DISPLAY_BOTTOM * scaleY).toInt()
        )
        val catalog = state.catalog
        if (catalog == null) {
            renderActiveView(guiGraphics)
        } else {
            catalogRenderer.render(
                guiGraphics,
                catalog,
                (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt(),
                (y + (DISPLAY_TOP + DISPLAY_PADDING) * scaleY).toInt(),
                (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt(),
                zoomDisplayBottom(),
                typography
            )
        }
        CalculatorClip.pop(guiGraphics)
    }

    private fun renderActiveView(guiGraphics: GuiGraphics) {
        when (val template = state.template.takeIf { state.view != CalculatorView.COMPACT_MENU }) {
            is PiecewiseTemplateState -> renderPiecewiseEditor(guiGraphics, template)
            is CalculusTemplateState -> renderCalculusEditor(guiGraphics, template)
            null -> renderView(guiGraphics)
        }
        piecewiseRoom = null
        calculusRoom = null
        type = COMPACT_TYPE
        state.pieceCount?.let { renderPieceCount(guiGraphics, it) }
        state.yEquals.dialog?.let {
            functionRenderer.renderDialog(
                guiGraphics, it, (x + (DISPLAY_LEFT + DISPLAY_RIGHT) / 2 * width.toFloat() / TEXTURE_WIDTH).toInt(),
                (y + (DISPLAY_TOP + DISPLAY_BOTTOM) / 2 * height.toFloat() / TEXTURE_HEIGHT).toInt(), typography
            )
        }
        val recall = state.recall?.takeIf { state.view != CalculatorView.COMPACT_MENU }
        if (state.functionMenu != null) {
            renderFunctionMenuOverlay(guiGraphics)
        } else if (recall != null) {
            val scaleX = width.toFloat() / TEXTURE_WIDTH
            recallRenderer.render(
                guiGraphics,
                recall,
                (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt(),
                (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt(),
                zoomDisplayBottom(),
                blinkVisible(),
                typography
            )
        }
    }

    private fun renderView(guiGraphics: GuiGraphics) {
        val mode = ScreenSettingsMemory.mode
        if (state.homeError != null || !mode.splits(state.view)) return renderView(guiGraphics, state.view)

        val graphHasKeys = state.view == CalculatorView.GRAPH
        renderGraph(guiGraphics, hasKeys = graphHasKeys)
        area = mode.other
        keysHere = !graphHasKeys
        val clip = if (mode == ScreenMode.GRAPH_TABLE && keysHere) LcdArea.FULL else area
        CalculatorClip.push(guiGraphics, lcdColumn(clip.left), lcdRow(clip.top), lcdColumn(clip.right), lcdRow(clip.bottom))
        val table = if (mode != ScreenMode.GRAPH_TABLE) null
        else TraceTableController.of(state, mode.table.rows, tableGrid(guiGraphics)::fits)
        when {
            table != null -> renderTraceTable(guiGraphics, table)
            mode == ScreenMode.GRAPH_TABLE -> renderTableDisplay(guiGraphics)
            else -> renderView(guiGraphics, state.lowerView)
        }
        CalculatorClip.pop(guiGraphics)
        area = LcdArea.FULL
        keysHere = true
        renderHalves(guiGraphics, mode, graphHasKeys)
    }

    /** Dark lines at the sides of the half that takes the keys, light ones at those of the other. */
    private fun renderHalves(guiGraphics: GuiGraphics, mode: ScreenMode, graphHasKeys: Boolean) {
        fun ink(hasKeys: Boolean) = if (hasKeys) DISPLAY_TEXT_COLOR else DISPLAY_HIGHLIGHT_COLOR
        fun line(left: Int, top: Int, right: Int, bottom: Int, color: Int) =
            guiGraphics.fill(lcdColumn(left), lcdRow(top), lcdColumn(right), lcdRow(bottom), color)
        fun sides(area: LcdArea, hasKeys: Boolean) {
            line(area.left, area.top, area.left + 1, area.bottom, ink(hasKeys))
            line(area.right - 1, area.top, area.right, area.bottom, ink(hasKeys))
        }
        val plot = mode.graph.plot
        sides(LcdArea(plot.left - 1, plot.top, plot.width + 2, plot.height), graphHasKeys)
        sides(mode.other, !graphHasKeys)
        if (mode == ScreenMode.HORIZONTAL) {
            line(0, mode.other.top - 1, LcdArea.FULL.right, mode.other.top, DISPLAY_TEXT_COLOR)
        } else {
            line(mode.other.left, mode.other.top, mode.other.right, mode.other.top + 1, ink(!graphHasKeys))
            line(mode.other.left, mode.other.bottom - 1, mode.other.right, mode.other.bottom, ink(!graphHasKeys))
        }
    }

    private fun renderGraph(guiGraphics: GuiGraphics, hasKeys: Boolean) {
        // The cell that is selected in the table beside the graph is marked on it.
        val mark = if (state.view == CalculatorView.TABLE && ScreenSettingsMemory.mode == ScreenMode.GRAPH_TABLE) {
            TraceTableController.tableCursor(state)
        } else {
            null
        }
        graphRenderer.render(guiGraphics, x, y, ScreenSettingsMemory.graph, hasKeys, mark, reduceMotion, typography)
        if (hasKeys) state.graphCalc?.entry?.let { renderGraphEntry(guiGraphics, it) }
    }

    /** The LCD pixel in [column] and [row] of an [LcdArea]. */
    private fun lcdColumn(column: Int): Int = x + CalculatorKeyLayout.LCD_X + column
    private fun lcdRow(row: Int): Int = y + CalculatorKeyLayout.LCD_Y + CalculatorKeyLayout.STATUS_STRIP_HEIGHT + 1 + row

    private fun renderView(guiGraphics: GuiGraphics, view: CalculatorView) {
        raisesPowers = true
        grids = false
        when (view) {
            CalculatorView.HOME ->
                state.homeError?.let { renderHomeError(guiGraphics, it) } ?: renderDisplay(guiGraphics)
            CalculatorView.Y_EQUALS -> renderYEqualsDisplay(guiGraphics)
            CalculatorView.WINDOW -> renderWindowDisplay(guiGraphics)
            CalculatorView.TABLE_SETUP ->
                state.homeError?.let { renderHomeError(guiGraphics, it) } ?: renderTableSetupDisplay(guiGraphics)
            CalculatorView.STAT_PLOT -> renderStatPlotDisplay(guiGraphics)
            CalculatorView.FORMAT -> renderFormatDisplay(guiGraphics)
            CalculatorView.MODE -> renderModeDisplay(guiGraphics)
            CalculatorView.ZOOM -> renderZoomDisplay(guiGraphics)
            CalculatorView.ZOOM_FACTORS -> renderZoomFactorsDisplay(guiGraphics)
            CalculatorView.COMPACT_MENU -> renderCompactMenuDisplay(guiGraphics)
            CalculatorView.LIST_EDITOR -> renderListEditorDisplay(guiGraphics)
            CalculatorView.TABLE -> renderTableDisplay(guiGraphics)
            CalculatorView.GRAPH -> state.homeError?.let { renderHomeError(guiGraphics, it) } ?: renderGraph(guiGraphics, hasKeys = true)
            CalculatorView.SOLVER ->
                state.homeError?.let { renderHomeError(guiGraphics, it) } ?: renderSolverDisplay(guiGraphics)
            CalculatorView.MATRIX_EDITOR ->
                state.homeError?.let { renderHomeError(guiGraphics, it) } ?: renderMatrixEditorDisplay(guiGraphics)
            CalculatorView.STATISTICS_FORM ->
                state.homeError?.let { renderHomeError(guiGraphics, it) } ?: state.statisticsForm?.let { renderForm(guiGraphics, it) }
            CalculatorView.DISTRIBUTION_FORM ->
                state.homeError?.let { renderHomeError(guiGraphics, it) } ?: state.distributionForm?.let { renderForm(guiGraphics, it) }
            CalculatorView.STATISTICS_RESULTS -> state.statisticsResults?.let {
                val scaleX = width.toFloat() / TEXTURE_WIDTH
                statisticsRenderer.renderResults(
                    guiGraphics, it, (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt(),
                    (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt(),
                    (y + DISPLAY_TOP * height / TEXTURE_HEIGHT) + 2, zoomDisplayBottom(), typography
                )
            }
        }
    }

    private fun tableGrid(guiGraphics: GuiGraphics) =
        CalculatorTableGrid(guiGraphics, ScreenSettingsMemory.mode.table, typography, lcdColumn(0), lcdRow(0))

    /** Approved TI-84-style STAT→Edit table for the built-in lists. */
    private fun renderListEditorDisplay(guiGraphics: GuiGraphics) {
        val editor = state.listEditor ?: return
        val layout = ScreenSettingsMemory.mode.table
        val grid = tableGrid(guiGraphics)
        val names = ListEditorController.names(editor)
        val editingHeader = ListEditorController.editingHeader(editor)
        repeat(layout.columns) { column ->
            val listIndex = editor.firstVisibleListIndex + column
            val name = names.getOrNull(listIndex) ?: return@repeat
            val header = if (editor.creatingNamedList && name == "_") editor.pendingListName.ifEmpty { "_" } else name
            grid.header(column, header, selected = keysHere && listIndex == editor.selectedListIndex)
        }
        grid.lines()
        repeat(layout.rows) { visibleRow ->
            val row = editor.firstVisibleRowIndex + visibleRow
            repeat(layout.columns) { column ->
                val listIndex = editor.firstVisibleListIndex + column
                val name = names.getOrNull(listIndex) ?: return@repeat
                val value = ListEditorController.valueAt(name, row)
                val text = when {
                    value != null -> listCellText(value, grid::fits)
                    row == (CalculatorListMemory.value(name)?.dimension ?: -1) -> "_"
                    else -> ""
                }
                val selected = keysHere && !editingHeader && listIndex == editor.selectedListIndex && row == editor.selectedRowIndex
                grid.cell(column, visibleRow, text, selected)
            }
        }
        if (!keysHere) return
        val left = lcdColumn(DISPLAY_INSET)
        grid.entryLine(left, lcdColumn(LcdArea.FULL.right - DISPLAY_INSET))
        val entryY = grid.entryY
        val entryPrefix = ListEditorController.selectedName(editor) + if (editingHeader) "=" else "(${editor.selectedRowNumber()})="
        drawDisplayText(guiGraphics, entryPrefix, left, entryY)
        val entryLeft = left + measureDisplayText(entryPrefix)
        val right = lcdColumn(LcdArea.FULL.right - DISPLAY_INSET)
        val editing = !editingHeader || editor.headerEntryLocked
        val cursor = if (editor.headerEntryLocked) editor.entryCursor else editor.entry.length
        val cursorAt = measureDisplayText(editor.entry.take(cursor))
        val lineWidth = maxOf(measureDisplayText(editor.entry) - LcdText.trailingGap(typography), if (editing) cursorAt + 1 else 0)
        val offset = linePan.follow(editor.selectedListIndex to editor.selectedRowIndex, if (editing) cursorAt else 0, cursorAt + 1, lineWidth, right - entryLeft)
            .takeIf { editing } ?: 0
        inPannedLine(guiGraphics, offset, lineWidth, entryLeft, right, entryY) {
            drawDisplayText(guiGraphics, if (editing) NegativeSign.entry(editor.entry) else NegativeSign.answer(editor.entry), entryLeft - offset, entryY)
            if (editing && entryCursorVisible()) {
                val cursorLeft = entryLeft - offset + cursorAt
                guiGraphics.fill(cursorLeft, entryY, cursorLeft + 1, minOf(entryY + DISPLAY_LINE_HEIGHT - 1, lcdRow(LcdArea.FULL.bottom)), DISPLAY_TEXT_COLOR)
            }
        }
    }

    private fun listCellText(value: CalculatorScalarValue, fits: (String) -> Boolean): String =
        CalculatorNumberFormat.fitting(fits) { digits ->
            val real = ModeSettingsMemory.formatNumber(value.real, digits)
            value.imaginary?.let { "$real+${ModeSettingsMemory.formatNumber(it, digits)}i" } ?: real
        }

    /** Draws the graph TABLE with a packed column for each function in use and a list-style entry footer. */
    private fun renderTableDisplay(guiGraphics: GuiGraphics) {
        val table = state.table ?: return
        val layout = ScreenSettingsMemory.mode.table
        val grid = tableGrid(guiGraphics)
        val columns = TableViewController.columns()
        val editingHeader = TableViewController.editingHeader(table)
        val shown = (0 until layout.columns).mapNotNull { place -> TableViewController.columnIndexAtVisiblePosition(table, place)?.let { place to it } }
        shown.forEach { (place, column) ->
            val header = columns[column]?.let(YEqualsMemory::name) ?: GraphTypeMemory.type.variable.storage
            grid.header(place, header, selected = keysHere && editingHeader && column == table.selectedColumnIndex)
        }
        grid.lines()
        repeat(layout.rows) { visibleRow ->
            val row = table.firstVisibleRowIndex + visibleRow
            shown.forEach { (place, column) ->
                val function = columns[column]
                val text = if (function == null) TableViewController.xCellText(table, row, grid::fits)
                else TableViewController.yCellText(table, function, row, grid::fits)
                val selected = keysHere && !editingHeader && column == table.selectedColumnIndex && row == table.selectedRowIndex
                grid.cell(place, visibleRow, text, selected)
            }
        }
        if (!keysHere) return

        val left = lcdColumn(DISPLAY_INSET)
        val right = lcdColumn(LcdArea.FULL.right - DISPLAY_INSET)
        val entryPrefix = TableViewController.bottomPrefix(table)
        val entryValue = TableViewController.bottomValue(table)
        raisesPowers = editingHeader
        val entryValueLeft = left + measureDisplayText(entryPrefix)
        if (!table.headerEntryLocked) useFixedRow(entryValue, right - entryValueLeft)
        val shownValue = if (table.headerEntryLocked) editedField(table.entry, table.entryCursor) else entryValue
        val entryY = grid.entryLine(left, right, -mathExpressionTopOffset(shownValue), mathExpressionBottomOffset(shownValue))
        drawDisplayText(guiGraphics, entryPrefix, left, entryY)
        if (editingHeader && table.headerEntryLocked) {
            renderEditedLine(guiGraphics, table.entry, table.entryCursor, entryValueLeft, right, entryY)
            return
        }
        if (TableViewController.editingAskedX(table)) {
            renderEditedLine(guiGraphics, table.entry, table.entry.length, entryValueLeft, right, entryY)
        } else {
            drawMathExpression(guiGraphics, if (editingHeader) entryValue else NegativeSign.markedAnswer(entryValue), entryValueLeft, entryY)
        }
    }

    /** The places before and after the cursor of TRACE, whose row is marked. */
    private fun renderTraceTable(guiGraphics: GuiGraphics, table: TraceTable) {
        val grid = tableGrid(guiGraphics)
        table.headers.forEachIndexed { column, header -> grid.header(column, header, selected = false, ink = table.ink) }
        grid.lines()
        table.rows.forEachIndexed { row, cells ->
            cells.forEachIndexed { column, text -> grid.cell(column, row, text, selected = row == table.selected, ink = table.ink) }
        }
    }

    /**
     * Fixed status strip: active Mode values on the left and the 2ND / ALPHA / A-LOCK modifier on the
     * right. Modifier state is shown only here and in the cursor, never on keypad art.
     */
    private fun renderModeIndicator(guiGraphics: GuiGraphics) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + DISPLAY_LEFT * scaleX).toInt() + STATUS_TEXT_INSET
        val right = (x + DISPLAY_RIGHT * scaleX).toInt() - STATUS_TEXT_INSET
        val top = (y + CalculatorKeyLayout.LCD_Y * SOURCE_PER_GUI * scaleY).toInt() + STATUS_TEXT_INSET
        val modifierText = listOfNotNull(
            "BUSY".takeIf { controller.busy },
            when (state.modifier) {
                ModifierLayer.NORMAL -> "A-LOCK".takeIf { state.alphaLocked }
                ModifierLayer.SECOND -> "2ND"
                ModifierLayer.ALPHA -> "ALPHA"
            }
        ).joinToString(" ")
        val trailingGap = LcdText.trailingGap(typography)
        val modifierWidth = LcdText.width(modifierText, LcdFace.SMALL, typography)
        val mode = ScreenSettingsMemory.mode
        val divided = mode.splits(state.view) && state.homeError == null && state.catalog == null && state.template == null
        val textRight = if (divided) right - HALVES_WIDTH - STATUS_MODIFIER_GAP else right
        val available =
            textRight - left - if (modifierText.isEmpty()) 0 else modifierWidth - trailingGap + STATUS_MODIFIER_GAP
        val values = ModeSettingsMemory.indicatorValues()
        val notice = state.notice.takeUnless { state.calculation?.noticeable == true }
        val modeText = notice?.text ?: if (state.calculation?.noticeable == true) "ON OR CLEAR STOPS" else GraphCalcController.title(state) ?: statusText(values, compact = false)
            .takeIf { LcdText.inkWidth(it, LcdFace.SMALL, typography) <= available }
            ?: statusText(values, compact = true)

        CalculatorClip.push(guiGraphics, left, top - 1, right, top + LcdFace.SMALL.capHeight + 1)
        if (notice == null) {
            LcdText.draw(guiGraphics, modeText, left, top, STATUS_TEXT_COLOR, LcdFace.SMALL, typography)
        } else {
            // Inverted, so that it is not taken for one more mode.
            val noticeRight = left + minOf(LcdText.inkWidth(modeText, LcdFace.SMALL, typography) + 2, available)
            guiGraphics.fill(left, top - 1, noticeRight, top + LcdFace.SMALL.capHeight + 1, STATUS_TEXT_COLOR)
            LcdText.draw(guiGraphics, modeText, left + 1, top, DISPLAY_TEXT_COLOR, LcdFace.SMALL, typography)
        }
        LcdText.draw(
            guiGraphics,
            modifierText,
            textRight - modifierWidth + trailingGap,
            top,
            STATUS_TEXT_COLOR,
            LcdFace.SMALL,
            typography
        )
        if (divided) renderHalvesMark(guiGraphics, mode, right - HALVES_WIDTH, top)
        CalculatorClip.pop(guiGraphics)
    }

    /** A small LCD in the status strip, whose filled half takes the keys. */
    private fun renderHalvesMark(guiGraphics: GuiGraphics, mode: ScreenMode, left: Int, top: Int) {
        val graphHasKeys = state.view == CalculatorView.GRAPH
        fun box(width: Int, height: Int, atX: Int, atY: Int, filled: Boolean) {
            fun fill(fromX: Int, fromY: Int, toX: Int, toY: Int) =
                guiGraphics.fill(left + atX + fromX, top + atY + fromY, left + atX + toX, top + atY + toY, STATUS_TEXT_COLOR)
            if (filled) return fill(0, 0, width, height)
            fill(0, 0, width, 1)
            fill(0, height - 1, width, height)
            fill(0, 0, 1, height)
            fill(width - 1, 0, width, height)
        }
        if (mode == ScreenMode.HORIZONTAL) {
            box(HALVES_WIDTH, 3, 0, 0, graphHasKeys)
            box(HALVES_WIDTH, 3, 0, 2, !graphHasKeys)
        } else {
            box(5, 5, 0, 0, graphHasKeys)
            box(5, 5, 4, 0, !graphHasKeys)
        }
    }

    /** TI-style capitalised status words; complex formats keep their notation's case. */
    private fun statusText(values: List<String>, compact: Boolean): String =
        values.joinToString(" ") { value ->
            when {
                compact && value == "Degree" -> "DEG"
                compact && value == "Radian" -> "RAD"
                compact && value == "re^(θi)" -> "re^θi"
                value.any { it.isLowerCase() } && value.any { !it.isLetter() } -> value
                else -> value.uppercase()
            }
        }

    /**
     * Home: submitted input on the left, its result on the right and a dotted divider, then the live
     * entry. Rows use the large face and grow only as much as structured notation needs.
     */
    private fun renderDisplay(guiGraphics: GuiGraphics) {
        type = HOME_TYPE
        grids = true
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = lcdRow(area.top) + 1
        // Half an LCD has no row to spare under the last line.
        val bottom = state.recall?.let { zoomDisplayBottom() - recallRenderer.height(it, right - left, typography) }
            ?: (lcdRow(area.bottom) - if (area == LcdArea.FULL) 1 else 0)

        val selectedLine =
            CalculatorDisplayMemory.historyLineFromNewest(state.historyNavigationPosition)
        val candidates = if (state.historyNavigationPosition > 0 && selectedLine != null) {
            // When browsing older history, newer rows fall off the bottom of the LCD.
            CalculatorDisplayMemory.allSubmitted().take(selectedLine.entryIndex + 1)
        } else {
            CalculatorDisplayMemory.submitted()
        }

        val currentEntry = CalculatorDisplayMemory.current()
        val homeTemplate = state.fractionTemplate?.takeIf { it.targetView == CalculatorView.HOME }
        val browsing = selectedLine.takeIf { state.historyNavigationPosition > 0 }
        // Classic wraps the entry. While history is browsed it leaves room for the line that is selected.
        val wrapped = if (ScreenSettingsMemory.classic) wrappedEntry(currentEntry, right - left) else null
        val shownLines = wrapped?.let { lines ->
            useRoom(right - left, wraps = true)
            val wanted = browsing?.let {
                val entry = CalculatorDisplayMemory.allSubmitted()[it.entryIndex]
                historyEntryHeight(entry, it.entryIndex, bottom - top - type.lineHeight)
            } ?: 0
            ((bottom - top - wanted) / type.lineHeight).coerceIn(1, lines.text.size)
        } ?: 1
        // A template in the live entry leaves room for the text around it and for the cursor.
        val entryRoom = templateRoom(currentEntry, right - left)
        useRoom(entryRoom, wraps = true)
        val shownEntry = if (homeTemplate == null) currentEntry else withOpenFraction(currentEntry, CalculatorDisplayMemory.cursorPosition())
        val entryAscent = -mathExpressionTopOffset(shownEntry)
        val wholeHeight =
            if (wrapped != null) shownLines * type.lineHeight
            else entryAscent + maxOf(type.lineHeight, mathExpressionBottomOffset(shownEntry) + 1)
        // Only a matrix can be taller than the glass. It then moves up and down with its cursor.
        val entryHeight = if (hasGrid(shownEntry)) wholeHeight.coerceAtMost(bottom - top) else wholeHeight
        useRoom(right - left, wraps = true)
        // Hide the oldest visible entries that no longer fit above the live entry (0.3 behavior).
        val room = bottom - top - entryHeight
        // Counted from the newest row, so older history, which may hold long lists, is not laid out.
        var roomLeft = room
        var counted = selectedLine?.takeIf { state.historyNavigationPosition > 0 }?.entryIndex
            ?: CalculatorDisplayMemory.allSubmitted().lastIndex
        val submitted = candidates.takeLastWhile { entry ->
            val entryHeight = historyEntryHeight(entry, counted, room)
            (entryHeight <= roomLeft).also { fits ->
                if (!fits) return@also
                roomLeft -= entryHeight
                counted--
            }
        }
        // Rows hidden only by the RCL prompt or by half an LCD come back, and so does the newest one after a long entry.
        if (state.historyNavigationPosition == 0 && state.recall == null && area == LcdArea.FULL) {
            repeat(candidates.size - submitted.size.coerceAtLeast(1)) { CalculatorDisplayMemory.discardOldestSubmitted() }
        }

        val firstEntryIndex = if (state.historyNavigationPosition > 0) {
            selectedLine!!.entryIndex + 1 - submitted.size
        } else {
            CalculatorDisplayMemory.allSubmitted().size - submitted.size
        }
        var rowTop = top
        /** The input, or as much of it as [space] has: what is scrolled to if it is selected, or else its end. */
        fun drawInput(entry: CalculatorDisplayMemory.SubmittedEntry, entryIndex: Int, space: Int = Int.MAX_VALUE) {
            val selected = selectedLine?.entryIndex == entryIndex && !selectedLine.isResult
            if (!ScreenSettingsMemory.classic) {
                val whole = inputHeight(entry.input)
                if (whole > space && inHistoryRoom(entry.input) { hasGrid(entry.input) }) {
                    // The rows of a matrix over the edge are left out, down to the last ones.
                    if (space < type.lineHeight) return
                    CalculatorClip.push(guiGraphics, left - 2, rowTop, right + 1, rowTop + space)
                    drawHistoryInput(guiGraphics, entry.input, selected, left, right, rowTop + space - whole)
                    CalculatorClip.pop(guiGraphics)
                    rowTop += space
                } else if (selected || whole <= space) {
                    rowTop += drawHistoryInput(guiGraphics, entry.input, selected, left, right, rowTop)
                }
                return
            }
            val lines = wrappedClassic(classicText(entry.input), right - left)
            val shown = (space / type.lineHeight).coerceIn(if (selected) 1 else 0, lines.size)
            if (selected) state.historyScroll = state.historyScroll.coerceIn(0, lines.size - shown)
            val first = if (selected) state.historyScroll else lines.size - shown
            if (selected) {
                guiGraphics.fill(
                    left - 1, rowTop - 1, right + 1, rowTop + (shown - 1) * type.lineHeight + type.base.capHeight + 1, DISPLAY_HIGHLIGHT_COLOR
                )
            }
            drawWrapped(guiGraphics, lines, first, shown, left, right, rowTop)
            rowTop += shown * type.lineHeight
        }
        fun drawResult(entry: CalculatorDisplayMemory.SubmittedEntry, entryIndex: Int) {
            matrixLayout(entry, entryIndex, right - left, room)?.let { layout ->
                val cell = state.matrixResultCell.takeIf { selectedLine?.entryIndex == entryIndex && selectedLine.isResult }
                matrixRenderer.renderResult(guiGraphics, layout, cell, right, rowTop, typography)
                rowTop += layout.height
            } ?: resultLines(entry, right - left, room).forEach { line ->
                val lineY = rowTop - mathExpressionTopOffset(line)
                if (selectedLine?.entryIndex == entryIndex && selectedLine.isResult) {
                    renderHistoryHighlight(guiGraphics, line, left - 1, right + 1, lineY)
                }
                val lineWidth = measureMathExpression(line)
                val trailingGap = LcdText.trailingGap(typography)
                drawMathExpression(
                    guiGraphics,
                    line,
                    if (lineWidth <= right - left) right - lineWidth + trailingGap else left,
                    lineY
                )
                rowTop += rowHeight(line)
            }
            drawDottedDivider(guiGraphics, left, right, rowTop + HOME_DIVIDER_BAND / 2 - 1)
            rowTop += HOME_DIVIDER_BAND
        }
        // An entry that is too tall is cut. Older ones stay hidden, but half an LCD still shows the answer of the last of them.
        val cut = if (area == LcdArea.FULL && submitted.isNotEmpty()) null else candidates.getOrNull(candidates.size - submitted.size - 1)
        if (cut != null && selectedLine?.entryIndex == counted && !selectedLine.isResult) {
            drawInput(cut, counted, roomLeft)
        } else if (cut != null) {
            val space = roomLeft - resultHeight(cut, counted, room)
            // Over a longer entry there may be no place for it.
            if (space >= 0 || submitted.isEmpty() && shownLines == 1 && !hasGrid(currentEntry)) {
                drawInput(cut, counted, space.coerceAtLeast(0))
                drawResult(cut, counted)
            }
        }
        submitted.forEachIndexed { visibleIndex, entry ->
            drawInput(entry, firstEntryIndex + visibleIndex)
            drawResult(entry, firstEntryIndex + visibleIndex)
        }

        if (wrapped != null) {
            val first = entryLines.follow(CalculatorView.HOME, wrapped.cursorLine, wrapped.cursorLine + 1, wrapped.text.size, shownLines)
            drawWrapped(guiGraphics, wrapped.text, first, shownLines, left, right, rowTop)
            if (state.historyNavigationPosition == 0 && wrapped.cursorLine - first in 0 until shownLines) {
                val cursorLeft = left + measureDisplayText(wrapped.text[wrapped.cursorLine].take(wrapped.cursorColumn))
                val cursorTop = rowTop + (wrapped.cursorLine - first) * type.lineHeight
                renderClassicCursor(guiGraphics, currentEntry, wrapped.text[wrapped.cursorLine], wrapped.cursorColumn, cursorLeft, cursorTop)
            }
            return
        }
        // The live entry starts at the left edge and pans left to keep its cursor on the glass.
        useRoom(entryRoom, wraps = true)
        val cursor = CalculatorDisplayMemory.cursorPosition().coerceIn(0, currentEntry.length)
        val (cursorTop, cursorBottom) = if (entryHeight == wholeHeight) 0 to 0 else cursorRows(currentEntry, cursor)
        val above = entryLines.follow(CalculatorView.HOME, entryAscent + cursorTop, entryAscent + cursorBottom, wholeHeight, entryHeight)
        if (entryHeight < wholeHeight) CalculatorClip.push(guiGraphics, left - 2, rowTop, right + 1, rowTop + entryHeight)
        renderEditedLine(
            guiGraphics, currentEntry, cursor, left, right, rowTop + entryAscent - above, CalculatorView.HOME,
            showsCursor = state.historyNavigationPosition == 0
        )
        if (entryHeight == wholeHeight) return
        if (above > 0) drawLineArrow(guiGraphics, right, rowTop + 2, -1)
        if (above + entryHeight < wholeHeight) drawLineArrow(guiGraphics, right, rowTop + entryHeight - 4, 1)
        CalculatorClip.pop(guiGraphics)
    }

    /** From where to where the cursor of an edited line reaches, or its open fraction, counted from the line. */
    private fun cursorRows(text: String, cursor: Int): Pair<Int, Int> {
        val fraction = state.fractionTemplate ?: return atCursor(text, cursor) { shown, at, _, line ->
            editorCursorBounds(shown, at, 0, line).let { it.topOffset - 1 to it.bottomOffset + 1 }
        }
        return atCursor(withOpenFraction(text, cursor), fraction.replacementStart ?: cursor) { _, _, _, line ->
            line + mathExpressionTopOffset(OPEN_FRACTION) to line + mathExpressionBottomOffset(OPEN_FRACTION)
        }
    }

    /** A small arrow at the right edge that points up (-1) or down (1), where a line goes on. */
    private fun drawLineArrow(guiGraphics: GuiGraphics, right: Int, widest: Int, step: Int) = repeat(2) { row ->
        guiGraphics.fill(right - 3 + row, widest + row * step, right - row, widest + row * step + 1, DISPLAY_TEXT_COLOR)
    }

    /** An entry in Classic with the place of its cursor, which may be on a line of its own. */
    private class WrappedEntry(val text: List<String>, val cursorLine: Int, val cursorColumn: Int)

    private fun wrappedEntry(text: String, available: Int): WrappedEntry {
        val (shown, at) = classicEntry(text, CalculatorDisplayMemory.cursorPosition().coerceIn(0, text.length))
        val lines = wrappedClassic(shown, available).toMutableList()
        var line = 0
        var column = at
        while (line < lines.lastIndex && column >= lines[line].length) column -= lines[line++].length
        val cell = LcdText.inkWidth("0", type.base, typography)
        if (column == lines[line].length && measureDisplayText(lines[line]) + cell > available - LINE_MARK_WIDTH) {
            lines += ""
            line++
            column = 0
        }
        return WrappedEntry(lines, line, column)
    }

    /**
     * What Classic shows for the edited line and where its cursor is in that. An open fraction is part of the text, with its
     * finished parentheses, `□` in an empty box and a blank for the cursor after the last letter of a box.
     */
    private fun classicEntry(text: String, cursor: Int): Pair<String, Int> {
        fun shown(part: String, end: Int = part.length) = ClassicNotation.text(numberedFunctions(classicMarks(part)), end)
        val template = state.fractionTemplate ?: return shown(text) to shown(text, cursor).length
        val start = template.replacementStart ?: cursor
        val before = StringBuilder(shown(text.substring(0, start)))
        var at = 0
        val fields = if (template.mixedNumber) 0..2 else 0..1
        fields.forEach { index ->
            val field = template.field(index)
            val whole = template.mixedNumber && index == 0
            val grouped = !whole && ClassicNotation.operand(field).startsWith('(')
            if (grouped) before.append('(')
            if (index == template.selectedFieldIndex) at = before.length + shown(field, template.cursor(index)).length
            before.append(shown(field).ifEmpty { "□" })
            if (index == template.selectedFieldIndex && field.isNotEmpty() && template.cursor(index) == field.length) {
                val blank = LcdText.width(" ", type.base, typography).coerceAtLeast(1)
                before.append(" ".repeat((LcdText.width("0", type.base, typography) + blank - 1) / blank))
            }
            if (grouped) before.append(')')
            if (whole) before.append(' ') else if (index < fields.last) before.append('/')
        }
        return before.append(shown(NegativeSign.markedAfterValue(text.substring(start + (template.originalToken?.length ?: 0))))).toString() to at
    }

    private fun classicMarks(text: String): String = NegativeSign.marked(listReferenceDisplayText(text))

    private fun classicText(text: String): String = ClassicNotation.text(classicMarks(text))

    /** [text] in lines that end at the last column, wherever that is, with room for the arrow of a cut entry. */
    private fun wrappedClassic(text: String, available: Int): List<String> {
        if (wrappedText.size > WRAPPED_TEXTS_KEPT) wrappedText.clear()
        return wrappedText.getOrPut(WrapKey(text, available, type.base, typography)) {
            val room = available - LINE_MARK_WIDTH + LcdText.trailingGap(typography)
            val lines = mutableListOf("")
            // As it is drawn, because the store arrow may be cut in two.
            NegativeSign.drawn(text).forEach { letter ->
                val extended = lines.last() + letter
                if (lines.last().isEmpty() || measureDisplayText(extended) <= room) lines[lines.lastIndex] = extended else lines += letter.toString()
            }
            lines
        }
    }

    /** [shown] of [lines] from [first] on, with arrows at the right edge where there are more. */
    private fun drawWrapped(guiGraphics: GuiGraphics, lines: List<String>, first: Int, shown: Int, left: Int, right: Int, top: Int) {
        lines.subList(first, first + shown).forEachIndexed { row, line -> drawDisplayText(guiGraphics, line, left, top + row * type.lineHeight) }
        if (shown == 0) return
        if (first > 0) drawLineArrow(guiGraphics, right, top + 2, -1)
        if (first + shown < lines.size) drawLineArrow(guiGraphics, right, top + (shown - 1) * type.lineHeight + type.base.capHeight - 3, 1)
    }

    /** The cursor in text that Classic shows for [entry]; in an open fraction it is inverted. */
    private fun renderClassicCursor(guiGraphics: GuiGraphics, entry: String, shown: String, column: Int, left: Int, lineY: Int) {
        if (!entryCursorVisible()) return
        if (state.fractionTemplate == null) {
            val bounds = editorCursorBounds(entry, CalculatorDisplayMemory.cursorPosition(), left)
            return renderEditorCursor(guiGraphics, bounds, lineY, MODE_SELECTION_COLOR)
        }
        val letter = shown.getOrNull(column)?.toString() ?: " "
        val cursorWidth = maxOf(LcdText.inkWidth(letter, type.base, typography), if (letter == " ") LcdText.inkWidth("0", type.base, typography) else 1)
        guiGraphics.fill(left, lineY, left + cursorWidth, lineY + type.base.capHeight, MODE_SELECTION_COLOR)
        drawMathText(guiGraphics, letter, left, lineY, DISPLAY_INVERTED_TEXT_COLOR)
    }

    /** A finished entry on its one MathPrint line. A selected one is scrolled with Left and Right. Returns its height. */
    private fun drawHistoryInput(guiGraphics: GuiGraphics, input: String, selected: Boolean, left: Int, right: Int, top: Int): Int =
        inHistoryRoom(input) {
            val lineY = top - mathExpressionTopOffset(input)
            if (selected) renderHistoryHighlight(guiGraphics, input, left - 1, right + 1, lineY)
            val lineWidth = measureMathExpression(input) - LcdText.trailingGap(typography)
            var offset = 0
            if (selected) {
                val farthest = (lineWidth - (right - left)).coerceAtLeast(0)
                val step = HISTORY_SCROLL_CELLS * LcdText.width("0", type.base, typography)
                state.historyScroll = state.historyScroll.coerceAtMost((farthest + step - 1) / step)
                offset = (state.historyScroll * step).coerceAtMost(farthest)
            }
            inPannedLine(guiGraphics, offset, lineWidth, left, right, lineY) { drawMathExpression(guiGraphics, input, left - offset, lineY) }
            rowHeight(input)
        }

    /** Its templates get the same room as while it was entered. */
    private fun <T> inHistoryRoom(input: String, use: () -> T): T {
        useRoom(templateRoom(input, homeTextWidth()), wraps = true)
        return use().also { useRoom(homeTextWidth(), wraps = true) }
    }

    private fun inputHeight(input: String): Int =
        if (!ScreenSettingsMemory.classic) inHistoryRoom(input) { rowHeight(input) }
        else wrappedClassic(classicText(input), homeTextWidth()).size * type.lineHeight

    /** What an input takes from the room of an answer that can be shortened: a long one is cut instead. */
    private fun inputShare(input: String, room: Int): Int =
        if (ScreenSettingsMemory.classic) inputHeight(input).coerceAtMost(maxOf(room / 2, type.lineHeight)) else inputHeight(input)

    /** The error screen: inverted title, two choices, a rule and the wrapped explanation. */
    private fun renderHomeError(guiGraphics: GuiGraphics, error: HomeErrorState) {
        type = HOME_TYPE
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        var lineY = (y + DISPLAY_TOP * scaleY).toInt() + 2

        // The longest titles only fit in the smaller face.
        if (measureDisplayText(error.title) - LcdText.trailingGap(typography) > right - left) type = COMPACT_TYPE
        val titleWidth = measureDisplayText(error.title)
        val titleLeft = left + ((right - left - titleWidth) / 2).coerceAtLeast(0)
        renderInvertedText(guiGraphics, error.title, titleLeft, lineY)
        type = HOME_TYPE
        lineY += type.lineHeight + 1
        HomeErrorOption.entries.forEach { option ->
            val number = "${option.hotkey}:"
            if (option == error.selected) renderInvertedText(guiGraphics, number, left, lineY)
            else drawDisplayText(guiGraphics, number, left, lineY)
            drawDisplayText(guiGraphics, error.label(option), left + measureDisplayText(number) + 2, lineY)
            lineY += type.lineHeight
        }
        guiGraphics.fill(left, lineY, right, lineY + 1, DISPLAY_DIVIDER_COLOR)
        lineY += 3

        type = COMPACT_TYPE
        error.explanation.forEach { sentence ->
            wrapWords(sentence, right - left).forEach { line ->
                drawDisplayText(guiGraphics, line, left, lineY)
                lineY += type.lineHeight
            }
        }
    }

    private fun renderInvertedText(guiGraphics: GuiGraphics, text: String, left: Int, lineY: Int) {
        guiGraphics.fill(
            left - MODE_SELECTION_PADDING,
            lineY - 1,
            left + measureDisplayText(text) + MODE_SELECTION_PADDING - LcdText.trailingGap(typography),
            lineY + type.base.capHeight + 1,
            MODE_SELECTION_COLOR
        )
        drawDisplayText(guiGraphics, text, left, lineY, DISPLAY_INVERTED_TEXT_COLOR)
    }

    private fun wrapWords(text: String, available: Int): List<String> {
        val lines = mutableListOf<String>()
        text.split(' ').forEach { word ->
            val extended = lines.lastOrNull()?.let { "$it $word" }
            if (extended != null && measureDisplayText(extended) <= available) lines[lines.lastIndex] = extended
            else lines += word
        }
        return lines
    }

    private fun rowHeight(expression: String): Int =
        -mathExpressionTopOffset(expression) +
            maxOf(type.lineHeight, mathExpressionBottomOffset(expression) + 2)

    private fun historyEntryHeight(entry: CalculatorDisplayMemory.SubmittedEntry, entryIndex: Int, room: Int): Int =
        inputHeight(entry.input) + resultHeight(entry, entryIndex, room)

    private fun resultHeight(entry: CalculatorDisplayMemory.SubmittedEntry, entryIndex: Int, room: Int): Int =
        HOME_DIVIDER_BAND + (matrixLayout(entry, entryIndex, homeTextWidth(), room)?.height
            ?: resultLines(entry, homeTextWidth(), room).sumOf(::rowHeight))

    /** A matrix answer in the [room] that its input leaves, or null for every other answer. */
    private fun matrixLayout(
        entry: CalculatorDisplayMemory.SubmittedEntry,
        entryIndex: Int,
        width: Int,
        room: Int
    ): CalculatorMatrixRenderer.ResultLayout? {
        if (!MatrixResultText.isMatrix(entry.result)) return null
        val selected = CalculatorDisplayMemory.historyLineFromNewest(state.historyNavigationPosition)
        fun layOut(height: Int) = matrixRenderer.layOut(
            entry.result, state.matrixResultCell.takeIf { selected?.entryIndex == entryIndex && selected.isResult },
            width, height, typography
        )
        val left = room - HOME_DIVIDER_BAND
        val beside = layOut(left - inputShare(entry.input, room))
        // A tall matrix in the input gives way to an answer that is not shown whole beside it.
        return if (beside.summary == null || !hasGrid(entry.input)) beside else layOut(left)
    }

    /** Only the LCD text of a list that is too tall for the [room] that its input leaves is shortened. */
    private fun resultLines(entry: CalculatorDisplayMemory.SubmittedEntry, width: Int, room: Int): List<String> {
        val result = entry.result
        if (!result.startsWith('{')) return historyLines(mathResultText(result), width)
        val isStart = result.length > LCD_CHARACTERS
        // The element at the cut may be incomplete.
        val text = if (isStart) result.take(LCD_CHARACTERS).substringBeforeLast(' ') else result
        val left = room - HOME_DIVIDER_BAND - inputShare(entry.input, room)
        return ListAnswerLines({ measureMathExpression(it) - LcdText.trailingGap(typography) <= width }, ::rowHeight)
            .of(mathResultText(text), left, isStart)
    }

    private fun homeTextWidth(): Int {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        return (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt() -
            (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
    }

    /**
     * Splits a history result or the equation of the solver that is wider than the glass into lines that fit, so long
     * values (for example 1/7 at full precision) wrap instead of being clipped. A stacked fraction,
     * a piecewise template, a conversion and a DMS value that fits are never split; rows with roots, nPr or nCr and rows that
     * already fit stay on one line.
     */
    private fun historyLines(stored: String, available: Int): List<String> {
        val text = lcdText(stored)
        if (measureMathExpression(text) <= available) return listOf(text)
        if (ScreenSettingsMemory.classic && text != ClassicNotation.text(text)) return historyLines(ClassicNotation.text(text), available)
        val units = mutableListOf<String>()
        var position = 0
        while (position < text.length) {
            raisedAt(text, position)?.let {
                // An exponent stays with what it belongs to.
                units += units.removeLastOrNull().orEmpty() + it
                position += it.length
                continue
            }
            units += ExpressionEditingTokens.templateStartingAt(text, position)
                    ?.takeUnless { calculusRoom == null && CalculusNotation.startingAt(it, 0) != null || wrapsAsText(it) }
                ?: DmsNotation.literalEnd(text, position)?.let { text.substring(position, it) }
                    ?.takeIf { measureMathExpression(it) <= available }
                ?: CalculatorSymbol.conversions.firstOrNull { text.startsWith(it.storage, position) }?.storage
                ?: text[position].toString()
            position += units.last().length
        }
        val withoutFractions = units.filter { it.length == 1 }.joinToString("")
        if (MathDisplayTokens.firstIn(withoutFractions, continued = false, calculus = false) != null) return listOf(text)
        val lines = mutableListOf<String>()
        val trailingGap = LcdText.trailingGap(typography)
        units.forEach { unit ->
            val extended = lines.lastOrNull()?.plus(unit)
            if (extended != null && measureMathExpression(extended) - trailingGap <= available) {
                lines[lines.lastIndex] = extended
            } else {
                lines += unit
            }
        }
        return lines
    }

    /** Notation has no place for an explicit step or tolerance, so such a call is text and wraps as before. */
    private fun wrapsAsText(template: String): Boolean = CalculusNotation.parse(template)?.precision != null

    private fun drawDottedDivider(guiGraphics: GuiGraphics, left: Int, right: Int, lineY: Int) {
        for (dotX in left until right step 2) {
            guiGraphics.fill(dotX, lineY, dotX + 1, lineY + 1, DISPLAY_DIVIDER_COLOR)
        }
    }

    /**
     * Draws the ten Y= equations inside the calculator LCD. A row with piecewise or calculus notation is as tall as
     * the notation, and the list then starts as far down as the selected equation needs to be seen.
     */
    private fun renderYEqualsDisplay(guiGraphics: GuiGraphics) {
        grids = true
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = lcdRow(area.top) + EDITOR_TOP
        val labelWidth = functionRenderer.labelWidth(typography)
        val room = right - left - labelWidth
        val slots = YEqualsMemory.rows
        val rows = slots.count()
        fun shownText(slot: Int) =
            if (slot == YEqualsMemory.selectedIndex && opensStackedFraction) withOpenFraction(YEqualsMemory.equation(slot), YEqualsMemory.cursor(slot))
            else YEqualsMemory.equation(slot)
        val heights = slots.map { slot ->
            val expression = shownText(slot)
            useRoom(templateRoom(expression, room))
            if (PiecewiseNotation.occursIn(expression) || CalculusNotation.occursIn(expression)) rowHeight(expression)
            else fieldHeight(expression)
        }
        val selected = YEqualsMemory.selectedIndex - slots.first
        val available = lcdRow(area.bottom) - top
        val first = FieldRows.around(selected, heights, available).first
        var rowTop = top

        for (row in first until rows) {
            // Only a tall row may be cut at the bottom, where it shows that the list goes on.
            val space = top + available - rowTop
            if (space <= 0 || heights[row] == DISPLAY_LINE_HEIGHT && space < DISPLAY_LINE_HEIGHT) break
            val equationIndex = slots.first + row
            useRoom(templateRoom(YEqualsMemory.equation(equationIndex), room))
            val lineY = rowTop -
                if (heights[row] == DISPLAY_LINE_HEIGHT) 0 else mathExpressionTopOffset(shownText(equationIndex))
            rowTop += heights[row]
            val column = state.yEquals.column.takeIf { keysHere && row == selected }
            val name = YEqualsMemory.name(equationIndex)
            functionRenderer.renderLook(
                guiGraphics, name, YEqualsMemory.settings(equationIndex).takeIf { YEqualsMemory.curve(equationIndex) == equationIndex }, column == YEqualsColumn.LOOK, left, lineY, typography
            )
            functionRenderer.renderEquals(
                guiGraphics, YEqualsMemory.isUsed(equationIndex), column == YEqualsColumn.EQUALS, left, lineY, typography
            )
            val expressionLeft = left + labelWidth
            val expression = YEqualsMemory.equation(equationIndex)
            if (column == YEqualsColumn.EXPRESSION) {
                renderEditedLine(guiGraphics, expression, YEqualsMemory.cursor(equationIndex), expressionLeft, right, lineY)
            } else {
                renderCutLine(guiGraphics, expression, expressionLeft, right, lineY)
            }
        }
    }

    /** Whether the selected field shows the boxes of a fraction above each other. */
    private val opensStackedFraction get() = keysHere && state.fractionTemplate != null && !ScreenSettingsMemory.classic

    /** A field takes one line, or as much as its fraction or its exponent needs to stay clear of the rows beside it. */
    private fun fieldHeight(text: String): Int =
        if (!ScreenSettingsMemory.classic && (FRACTION_NAMES.any(text::contains) || raisesIn(text) || hasGrid(text))) rowHeight(text) else DISPLAY_LINE_HEIGHT

    /** How far exponents make [text] reach over its line, which has no room for more in a row of fixed height. */
    private fun raisedOver(text: String): Int = if (raisesIn(text)) -mathExpressionTopOffset(text) else 0

    /** [text] of the field that is edited as [renderEditedLine] draws it. */
    private fun editedField(text: String, cursor: Int): String = if (opensStackedFraction) withOpenFraction(text, cursor) else text

    /** Draws the graph-window configuration view inside the calculator LCD. */
    private fun renderWindowDisplay(guiGraphics: GuiGraphics) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = lcdRow(area.top) + EDITOR_TOP
        val rows = WindowSettingsMemory.rows
        val selected = rows.indexOf(WindowSettingsMemory.selectedIndex)
        val shownTexts = rows.mapIndexed { row, setting ->
            WindowSettingsMemory.value(setting).let { if (row == selected) editedField(it, WindowSettingsMemory.cursor(setting)) else it }
        }
        val heights = shownTexts.map(::fieldHeight)
        val firstTop = top + DISPLAY_LINE_HEIGHT
        val shown = FieldRows.around(selected, heights, lcdRow(area.bottom) - firstTop)

        drawDisplayText(guiGraphics, "WINDOW", left, top)
        // Arrows say that the LCD does not show every row.
        val arrowLeft = right - LcdText.inkWidth("↓", type.base, typography)
        if (shown.first > 0) drawDisplayText(guiGraphics, "↑", arrowLeft, firstTop)
        if (shown.last < rows.lastIndex) {
            drawDisplayText(guiGraphics, "↓", arrowLeft, firstTop + shown.sumOf(heights::get) - DISPLAY_LINE_HEIGHT)
        }
        var rowTop = firstTop
        shown.forEach { row ->
            val settingIndex = rows[row]
            val value = WindowSettingsMemory.value(settingIndex)
            val lineY = rowTop - if (heights[row] == DISPLAY_LINE_HEIGHT) 0 else mathExpressionTopOffset(shownTexts[row])
            rowTop += heights[row]
            val label = "${WindowSettingsMemory.label(settingIndex)}="
            drawDisplayText(guiGraphics, label, left, lineY)
            val valueLeft = left + measureDisplayText(label) + 3
            useFixedRow(value, right - valueLeft)
            if (row == selected) {
                renderEditedLine(guiGraphics, value, WindowSettingsMemory.cursor(settingIndex), valueLeft, right, lineY)
            } else {
                drawMathExpression(guiGraphics, value, valueLeft, lineY)
            }
        }
    }

    /** Draws the Numeric Solver: E1 and E2 to fill in, or the equation with its variables and bounds. */
    private fun renderSolverDisplay(guiGraphics: GuiGraphics) {
        val solver = state.solver ?: return
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = (y + DISPLAY_TOP * scaleY).toInt() + 2
        val keyLineY = zoomDisplayBottom() - DISPLAY_LINE_HEIGHT
        solver.softKey?.let { label ->
            val labelWidth = measureDisplayText(label) - LcdText.trailingGap(typography)
            renderInvertedText(guiGraphics, label, right - labelWidth - MODE_SELECTION_PADDING, keyLineY)
        }
        if (solver.screen == SolverScreen.EQUATION) {
            renderSolverEquation(guiGraphics, solver, left, right, top, keyLineY - 2)
        } else {
            renderSolverValues(guiGraphics, solver, left, right, top, keyLineY)
        }
    }

    private fun renderForm(guiGraphics: GuiGraphics, form: WizardForm) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        statisticsRenderer.renderForm(
            guiGraphics, form, (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt(), right,
            (y + DISPLAY_TOP * height / TEXTURE_HEIGHT) + 2, zoomDisplayBottom(), typography, entryCursorVisible(),
            rise = { box, selected, face ->
                type = if (face == HOME_TYPE.base) HOME_TYPE else COMPACT_TYPE
                raisedOver(if (selected) editedField(box.text, box.cursor) else box.text)
            }
        ) { box, selected, face, entryLeft, lineY ->
            type = if (face == HOME_TYPE.base) HOME_TYPE else COMPACT_TYPE
            if (selected) renderEditedLine(guiGraphics, box.text, box.cursor, entryLeft, right, lineY)
            else drawMathExpression(guiGraphics, shortened(box.text, right - entryLeft), entryLeft, lineY)
        }
    }

    /** Draws MATRIX EDIT. Its entry line has the solver's structured text. */
    private fun renderMatrixEditorDisplay(guiGraphics: GuiGraphics) {
        val editor = state.matrixEditor ?: return
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        matrixRenderer.renderEditor(
            guiGraphics, editor, left, right, (y + DISPLAY_TOP * scaleY).toInt() + 2, zoomDisplayBottom(),
            entryCursorVisible(), typography,
            entryRise = raisedOver(if (editor.edited) editedField(editor.entry.text, editor.entry.cursor) else editedField("", 0))
        ) { entryLeft, lineY ->
            if (!editor.edited && state.fractionTemplate == null) {
                drawMathExpression(guiGraphics, shortened(editor.entry.text, right - entryLeft), entryLeft, lineY)
            } else {
                val shown = editor.entry.takeIf { editor.edited }
                useFixedRow(shown?.text.orEmpty(), right - entryLeft)
                CalculatorClip.push(guiGraphics, entryLeft - 2, y, right + 1, lineY + DISPLAY_LINE_HEIGHT + 4)
                renderEditedLine(guiGraphics, shown?.text.orEmpty(), shown?.cursor ?: 0, entryLeft, right, lineY)
                CalculatorClip.pop(guiGraphics)
                calculusRoom = null
            }
        }
    }

    private fun renderSolverEquation(
        guiGraphics: GuiGraphics,
        solver: SolverState,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int
    ) {
        val title = "EQUATION SOLVER"
        renderInvertedText(guiGraphics, title, left + (right - left - measureDisplayText(title)) / 2, top)
        val firstTop = top + DISPLAY_LINE_HEIGHT + 2
        val boxHeight = (bottom - firstTop) / SolverMemory.sides.size
        val boxLeft = left + measureDisplayText("E1:") + 1
        SolverMemory.sides.forEachIndexed { index, field ->
            val boxTop = firstTop + index * boxHeight
            val boxBottom = boxTop + boxHeight - 2
            guiGraphics.fill(boxLeft, boxTop, right, boxTop + 1, DISPLAY_DIVIDER_COLOR)
            guiGraphics.fill(boxLeft, boxBottom - 1, right, boxBottom, DISPLAY_DIVIDER_COLOR)
            guiGraphics.fill(boxLeft, boxTop, boxLeft + 1, boxBottom, DISPLAY_DIVIDER_COLOR)
            guiGraphics.fill(right - 1, boxTop, right, boxBottom, DISPLAY_DIVIDER_COLOR)
            val room = templateRoom(field.text, right - boxLeft - 5)
            useCalculusRoom(room)
            val shownText = if (index == solver.side) editedField(field.text, field.cursor) else field.text
            // A matrix with more rows than the box has room for is shown as it is typed.
            grids = true
            grids = mathExpressionBottomOffset(shownText) - mathExpressionTopOffset(shownText) <= boxBottom - boxTop - 2
            val topOffset = mathExpressionTopOffset(shownText)
            val fieldHeight = mathExpressionBottomOffset(shownText) - topOffset
            if (fieldHeight > boxBottom - boxTop - 2) useFixedRow(field.text, right - boxLeft - 5)
            val textTop = boxTop + (boxBottom - boxTop - type.base.capHeight) / 2
            val lineY =
                if (calculusStacked && CalculusNotation.occursIn(field.text) || raisesIn(field.text) || hasGrid(field.text)) boxTop + (boxBottom - boxTop - fieldHeight) / 2 - topOffset
                else textTop
            drawDisplayText(guiGraphics, "E${index + 1}:", left, textTop)
            CalculatorClip.push(guiGraphics, boxLeft + 2, boxTop + 1, right - 2, boxBottom - 1)
            if (index == solver.side) {
                renderEditedLine(guiGraphics, field.text, field.cursor, boxLeft + 3, right - 2, lineY)
            } else {
                renderCutLine(guiGraphics, field.text, boxLeft + 3, right - 2, lineY)
            }
            CalculatorClip.pop(guiGraphics)
        }
        grids = false
    }

    private fun renderSolverValues(
        guiGraphics: GuiGraphics,
        solver: SolverState,
        left: Int,
        right: Int,
        top: Int,
        keyLineY: Int
    ) {
        var rowTop = top
        // Notation that would take more than a few lines from the variables is summed up in one.
        val equation = SolverMemory.equation.joinToString("=") { it.ifEmpty { "0" } }
        useCalculusRoom(right - left)
        if (historyLines(equation, right - left).sumOf(::rowHeight) > SOLVER_SUMMARY_LINES * DISPLAY_LINE_HEIGHT) {
            useFixedRow(equation, right - left)
        }
        historyLines(equation, right - left).forEach { line ->
            drawMathExpression(guiGraphics, line, left, rowTop - mathExpressionTopOffset(line))
            rowTop += rowHeight(line)
        }
        calculusRoom = null
        guiGraphics.fill(left, rowTop, right, rowTop + 1, DISPLAY_DIVIDER_COLOR)
        rowTop += 3

        // The list scrolls to the selected row; E1-E2 follows it, or keeps the last line to itself.
        val rows = solver.variables.size + 1
        val entered = solver.entry.takeIf { solver.edited || state.fractionTemplate == null }
        val rise = raisedOver(editedField(entered?.text.orEmpty(), entered?.cursor ?: 0))
        val visible = ((keyLineY - rowTop - rise) / DISPLAY_LINE_HEIGHT).coerceAtLeast(1)
        val first = (solver.selectedRow - visible + 1).coerceAtLeast(0)
        val rowLeft = left + SOLUTION_MARK_SIZE + 2
        for (row in first until minOf(rows, first + visible)) {
            val lineY = rowTop + (row - first) * DISPLAY_LINE_HEIGHT + if (row >= solver.selectedRow) rise else 0
            val variable = solver.variables.getOrNull(row)
            if (variable != null && variable == solver.solved) renderSolutionMark(guiGraphics, left, lineY)
            val label = "${variable?.symbol ?: "bound"}="
            drawDisplayText(guiGraphics, label, rowLeft, lineY)
            val valueLeft = rowLeft + measureDisplayText(label)
            CalculatorClip.push(guiGraphics, valueLeft, rowTop - 1, right + 1, keyLineY)
            if (row != solver.selectedRow) {
                drawMathExpression(guiGraphics, SolverController.rowText(variable), valueLeft, lineY)
            } else {
                useFixedRow(solver.entry.text, right - valueLeft)
                renderEditedLine(guiGraphics, entered?.text.orEmpty(), entered?.cursor ?: 0, valueLeft, right, lineY)
            }
            calculusRoom = null
            CalculatorClip.pop(guiGraphics)
        }
        solver.difference?.let { difference ->
            val lineY = if (rows < visible) rowTop + rows * DISPLAY_LINE_HEIGHT + rise else keyLineY
            if (solver.solved != null) renderSolutionMark(guiGraphics, left, lineY)
            drawDisplayText(guiGraphics, NegativeSign.answer("E1-E2=$difference"), rowLeft, lineY)
        }
    }

    private fun renderSolutionMark(guiGraphics: GuiGraphics, left: Int, lineY: Int) =
        guiGraphics.fill(left, lineY + 1, left + SOLUTION_MARK_SIZE, lineY + 1 + SOLUTION_MARK_SIZE, DISPLAY_TEXT_COLOR)

    /** `X=` in the lowest row of the graph, which leaves that row free. */
    private fun renderGraphEntry(guiGraphics: GuiGraphics, field: ExpressionField) {
        val graph = ScreenSettingsMemory.graph.area
        val left = lcdColumn(graph.left + 1)
        val right = lcdColumn(graph.right - 2)
        val lineY = lcdRow(graph.bottom) - 1 - type.base.capHeight
        drawDisplayText(guiGraphics, GraphCalcController.entryPrefix, left, lineY)
        val textLeft = left + measureDisplayText(GraphCalcController.entryPrefix)
        useFixedRow(field.text, right - textLeft)
        renderEditedLine(guiGraphics, field.text, field.cursor, textLeft, right, lineY)
    }

    /**
     * The edited line of a field with its cursor or its open fraction. What is wider than from [left] to [right] is moved
     * as far as the cursor needs, with an arrow where the text goes on. [line] tells one line from another.
     */
    private fun renderEditedLine(
        guiGraphics: GuiGraphics,
        entry: String,
        entryCursor: Int,
        left: Int,
        right: Int,
        lineY: Int,
        line: Any = Triple(state.template ?: state.view, left, lineY),
        showsCursor: Boolean = true
    ) {
        val edited = ExpressionEditingTokens.TextEdit(entry, entryCursor)
        val (text, cursor) = if (state.fractionTemplate == null) withCursorRoom(edited) else edited
        val template = state.fractionTemplate
        val gap = LcdText.trailingGap(typography)
        val cell = LcdText.inkWidth("0", type.base, typography)
        if (template == null) {
            val (bounds, cursorEnd) = atCursor(text, cursor) { shown, at, cursorLeft, cursorLine ->
                editorCursorBounds(shown, at, cursorLeft, cursorLine) to cursorLeft + LcdText.inkWidth("0", type.base, typography)
            }
            val lineWidth = maxOf(measureMathExpression(text) - gap, if (cursor >= text.length || raisesIn(text)) bounds.left + bounds.width else 0)
            val offset = linePan.follow(line, bounds.left, cursorEnd, lineWidth, right - left)
            inPannedLine(guiGraphics, offset, lineWidth, left, right, lineY) {
                drawMathExpression(guiGraphics, text, left - offset, lineY)
                if (showsCursor && entryCursorVisible()) {
                    renderEditorCursor(guiGraphics, bounds.copy(left = bounds.left + left - offset), lineY, DISPLAY_TEXT_COLOR)
                }
            }
            return
        }
        if (ScreenSettingsMemory.classic) {
            val (shown, column) = classicEntry(text, cursor)
            val at = measureDisplayText(shown.take(column))
            val lineWidth = measureDisplayText(shown) - gap
            val offset = linePan.follow(line, at, at + cell, lineWidth, right - left)
            inPannedLine(guiGraphics, offset, lineWidth, left, right, lineY) {
                drawMathText(guiGraphics, shown, left - offset, lineY)
                renderClassicCursor(guiGraphics, text, shown, column, left - offset + at, lineY)
            }
            return
        }
        val shown = withOpenFraction(text, cursor)
        val (cursorLeft, cursorRight) = atCursor(shown, template.replacementStart ?: cursor) { _, _, fractionLeft, _ ->
            val (from, to) = fractionCursor(template)
            fractionLeft + from to fractionLeft + to
        }
        val lineWidth = maxOf(measureMathExpression(shown) - if (shown.endsWith(OPEN_FRACTION)) 0 else gap, cursorRight)
        val offset = linePan.follow(line, cursorLeft, cursorRight, lineWidth, right - left)
        inPannedLine(guiGraphics, offset, lineWidth, left, right, lineY) { drawMathExpression(guiGraphics, shown, left - offset, lineY) }
    }

    /** An edited [line] with blanks for the cursor at the end of a cell, so that its column has room for it. */
    private fun withCursorRoom(line: ExpressionEditingTokens.TextEdit): ExpressionEditingTokens.TextEdit {
        if (!showsGrids) return line
        val shown = lcdText(line)
        val cell = MatrixNotation.around(shown.text, shown.cursor).lastOrNull()?.second?.takeIf { it.start < it.end } ?: return line
        // The end of an exponent or a root there counts too, where the cursor reaches over the cell.
        if (shown.cursor < cell.end) {
            if (shown.text.substring(shown.cursor, cell.end).any { it != ')' }) return line
            val content = shown.text.substring(cell.start, cell.end)
            val cursorEnd = atCursor(content, shown.cursor - cell.start) { text, at, left, row ->
                editorCursorBounds(text, at, left, row).let { it.left + it.width }
            }
            if (cursorEnd <= gridCellWidth(content)) return line
        }
        val blank = LcdText.width(" ", type.base, typography).coerceAtLeast(1)
        val blanks = " ".repeat((LcdText.width("0", type.base, typography) + blank - 1) / blank)
        return ExpressionEditingTokens.TextEdit(StringBuilder(shown.text).insert(cell.end, blanks).toString(), shown.cursor)
    }

    /** The edited [text] with [OPEN_FRACTION] where the boxes of the open one are drawn. */
    private fun withOpenFraction(text: String, cursor: Int): String {
        val template = state.fractionTemplate ?: return text
        if (ScreenSettingsMemory.classic) return text
        val start = template.replacementStart ?: cursor
        // In a cell the character that the fraction replaces, such as the 0 of a new grid, no longer shows.
        val typedOver = template.originalToken == null && !state.insertMode && showsGrids && MatrixNotation.around(text, start).isNotEmpty()
        val replaced = template.originalToken?.length
            ?: if (typedOver) LineEditor.HOME.replacedLength(ExpressionEditingTokens.TextEdit(text, start), OPEN_FRACTION) else 0
        return text.replaceRange(start, start + replaced, OPEN_FRACTION)
    }

    /** The start of a line that is not edited, with an arrow if there is more. */
    private fun renderCutLine(guiGraphics: GuiGraphics, text: String, left: Int, right: Int, lineY: Int) =
        inPannedLine(guiGraphics, 0, measureMathExpression(text) - LcdText.trailingGap(typography), left, right, lineY) {
            drawMathExpression(guiGraphics, text, left, lineY)
        }

    /** Draws a line of [lineWidth] that is moved to the left by [offset], between the arrows where it goes on. */
    private fun inPannedLine(guiGraphics: GuiGraphics, offset: Int, lineWidth: Int, left: Int, right: Int, lineY: Int, draw: () -> Unit) {
        val goesOn = lineWidth - offset > right - left
        // The cursor before a fraction stands a little to the left of it.
        val clipLeft = if (offset > 0) left + LINE_MARK_WIDTH else left - 2
        val clipRight = if (goesOn) right - LINE_MARK_WIDTH else right + 1
        CalculatorClip.push(guiGraphics, clipLeft, y, clipRight, y + height)
        if (offset > 0 || goesOn) wholeLetters = clipLeft..clipRight
        draw()
        wholeLetters = null
        CalculatorClip.pop(guiGraphics)
        val top = lineY + (type.base.capHeight - LINE_MARK_HEIGHT) / 2
        repeat(LINE_MARK_WIDTH - 1) { column ->
            if (offset > 0) guiGraphics.fill(left + 2 - column, top + column, left + 3 - column, top + LINE_MARK_HEIGHT - column, DISPLAY_TEXT_COLOR)
            if (goesOn) guiGraphics.fill(right - 3 + column, top + column, right - 2 + column, top + LINE_MARK_HEIGHT - column, DISPLAY_TEXT_COLOR)
        }
    }

    /** Draws the table inputs and Auto/Ask choices used by TABLE. */
    private fun renderTableSetupDisplay(guiGraphics: GuiGraphics) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = editorDisplayTop(scaleY)

        raisesPowers = false
        drawDisplayText(guiGraphics, "TABLE SETUP", left, top)
        repeat(TableSettingsMemory.size()) { settingIndex ->
            val lineY = top + (settingIndex + 1) * DISPLAY_LINE_HEIGHT
            val label = TableSettingsMemory.label(settingIndex)
            if (settingIndex < 2) {
                val labelText = "$label="
                drawDisplayText(guiGraphics, labelText, left, lineY)
                val valueLeft =
                    left + measureDisplayText(labelText) + 3
                val value = TableSettingsMemory.value(settingIndex)
                if (settingIndex == TableSettingsMemory.selectedIndex) {
                    renderEditedLine(guiGraphics, value, TableSettingsMemory.cursor(settingIndex), valueLeft, right, lineY)
                } else {
                    drawMathExpression(guiGraphics, value, valueLeft, lineY)
                }
            } else {
                val rowText = "$label: Auto Ask"
                drawDisplayText(guiGraphics, rowText, left, lineY)
                val option = TableSettingsMemory.mode(settingIndex).displayName
                val optionStart = rowText.indexOf(option, startIndex = label.length + 2)
                renderModeSelection(
                    guiGraphics,
                    rowText,
                    option,
                    optionStart,
                    optionStart + option.length,
                    left,
                    lineY,
                    blink = settingIndex == TableSettingsMemory.selectedIndex
                )
            }
        }
    }

    /** Draws persistent graph FORMAT options; every row is honored by the graph renderer. */
    private fun renderFormatDisplay(guiGraphics: GuiGraphics) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val top = editorDisplayTop(scaleY)

        drawDisplayText(guiGraphics, "FORMAT", left, top)
        repeat(FormatSettingsMemory.size()) { settingIndex ->
            val options = FormatSettingsMemory.options(settingIndex)
            val selectedIndex = FormatSettingsMemory.selectedOptionIndex(settingIndex)
            val rowText = options.joinToString(" ")
            val optionText = options[selectedIndex]
            val optionStart = options.take(selectedIndex).sumOf { it.length + 1 }
            val lineY = top + (settingIndex + 1) * DISPLAY_LINE_HEIGHT
            drawDisplayText(guiGraphics, rowText, left, lineY)
            renderModeSelection(
                guiGraphics,
                rowText,
                optionText,
                optionStart,
                optionStart + optionText.length,
                left,
                lineY,
                blink = settingIndex == FormatSettingsMemory.selectedSettingIndex
            )
        }
    }

    /** Draws the approved two-line STAT PLOT summary or nested per-plot editor tabs. */
    private fun renderStatPlotDisplay(guiGraphics: GuiGraphics) {
        val plotState = state.statPlot ?: return
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val top = editorDisplayTop(scaleY)

        if (plotState.screen == StatPlotScreen.MAIN) {
            renderStatPlotMain(guiGraphics, plotState.selectedMainItem, left, top)
        } else {
            renderStatPlotEditor(guiGraphics, left, top)
        }
    }

    private fun renderStatPlotMain(
        guiGraphics: GuiGraphics,
        selectedItem: Int,
        left: Int,
        top: Int
    ) {
        drawDisplayText(guiGraphics, "STAT PLOT", left, top)
        repeat(StatPlotSettingsMemory.size()) { plotIndex ->
            val plot = StatPlotSettingsMemory.plot(plotIndex)
            val firstLineY = top + (1 + plotIndex * 2) * DISPLAY_LINE_HEIGHT
            val secondLineY = firstLineY + DISPLAY_LINE_HEIGHT
            val numberPrefix = "${plotIndex + 1}:"
            val firstLine =
                "$numberPrefix Stat Plot ${plotIndex + 1}...${if (plot.enabled) "On" else "Off"}"
            val typeLabel = plot.type.displayName +
                if (StatPlotSettingsMemory.typeRendersOnGraph(plot.type)) "" else " [deferred]"
            val secondLine = when (plot.type) {
                StatPlotType.HISTOGRAM, StatPlotType.MODIFIED_BOX ->
                    "$typeLabel ${plot.xList} F:${plot.yList} ${plot.mark.displayName}"
                StatPlotType.BOX ->
                    "$typeLabel ${plot.xList} F:${plot.yList}"
                StatPlotType.RELATIVE_FREQUENCY ->
                    "$typeLabel ${plot.xList} Axis:${plot.dataAxis} ${plot.mark.displayName}"
                else ->
                    "$typeLabel ${plot.xList} ${plot.yList} ${plot.mark.displayName}"
            }
            val selected = selectedItem == plotIndex
            drawDisplayText(guiGraphics, firstLine, left, firstLineY, LcdPlotInk.forIdentity(plot.color))
            if (selected) renderStatPlotNumberSelection(
                guiGraphics,
                numberPrefix,
                left,
                firstLineY
            )
            drawDisplayText(guiGraphics, secondLine, left, secondLineY, LcdPlotInk.forIdentity(plot.color))
        }

        listOf("4: PlotsOff", "5: PlotsOn").forEachIndexed { index, label ->
            val itemIndex = index + StatPlotSettingsMemory.size()
            val lineY = top + (7 + index) * DISPLAY_LINE_HEIGHT
            drawDisplayText(guiGraphics, label, left, lineY)
            if (selectedItem == itemIndex) {
                renderStatPlotNumberSelection(
                    guiGraphics,
                    "${itemIndex + 1}:",
                    left,
                    lineY
                )
            }
        }
    }

    private fun renderStatPlotNumberSelection(
        guiGraphics: GuiGraphics,
        prefix: String,
        left: Int,
        lineY: Int
    ) {
        val prefixWidth = measureDisplayText(prefix).coerceAtLeast(2)
        guiGraphics.fill(
            left - MODE_SELECTION_PADDING,
            lineY - 1,
            left + prefixWidth + MODE_SELECTION_PADDING,
            lineY + DISPLAY_LINE_HEIGHT,
            MODE_SELECTION_COLOR
        )
        drawDisplayText(guiGraphics, prefix, left, lineY, DISPLAY_INVERTED_TEXT_COLOR)
    }

    private fun renderStatPlotEditor(guiGraphics: GuiGraphics, left: Int, top: Int) {
        val plotState = state.statPlot ?: return
        var tabLeft = left
        repeat(StatPlotSettingsMemory.size()) { plotIndex ->
            val label = "PLOT${plotIndex + 1}"
            val plot = StatPlotSettingsMemory.plot(plotIndex)
            if (plotIndex == plotState.selectedPlotIndex) {
                renderInvertedRow(guiGraphics, label, tabLeft, top)
            } else {
                drawDisplayText(guiGraphics, label, tabLeft, top, LcdPlotInk.forIdentity(plot.color))
            }
            tabLeft += measureDisplayText("$label  ")
        }

        val plot = StatPlotSettingsMemory.plot(plotState.selectedPlotIndex)
        val enabledText = if (plot.enabled) "On" else "Off"
        renderStatPlotEditorRow(
            guiGraphics,
            "On/Off: Off On",
            enabledText,
            top + DISPLAY_LINE_HEIGHT,
            rowIndex = 1,
            left = left
        )
        renderStatPlotEditorRow(
            guiGraphics,
            "Type: ${plot.type.displayName}${
                if (StatPlotSettingsMemory.typeRendersOnGraph(plot.type)) "" else " [deferred]"
            }",
            plot.type.displayName,
            top + DISPLAY_LINE_HEIGHT * 2,
            rowIndex = 2,
            left = left
        )
        renderStatPlotEditorRow(
            guiGraphics,
            "${if (plot.type == StatPlotType.RELATIVE_FREQUENCY) "Data List" else "XList"}: ${plot.xList}",
            plot.xList,
            top + DISPLAY_LINE_HEIGHT * 3,
            rowIndex = 3,
            left = left
        )
        renderStatPlotEditorRow(
            guiGraphics,
            when (plot.type) {
                StatPlotType.HISTOGRAM, StatPlotType.MODIFIED_BOX, StatPlotType.BOX ->
                    "Freq: ${plot.yList}"
                StatPlotType.RELATIVE_FREQUENCY -> "Data Axis: ${plot.dataAxis}"
                else -> "YList: ${plot.yList}"
            },
            if (plot.type == StatPlotType.RELATIVE_FREQUENCY) {
                plot.dataAxis.name
            } else {
                plot.yList
            },
            top + DISPLAY_LINE_HEIGHT * 4,
            rowIndex = 4,
            left = left
        )
        if (plot.type != StatPlotType.BOX) {
            renderStatPlotEditorRow(
                guiGraphics,
                "Mark: ${StatPlotMark.entries.joinToString(" ") { it.displayName }}",
                plot.mark.displayName,
                top + DISPLAY_LINE_HEIGHT * 5,
                rowIndex = 5,
                left = left
            )
        }
    }

    private fun renderStatPlotEditorRow(
        guiGraphics: GuiGraphics,
        rowText: String,
        selectedText: String,
        lineY: Int,
        rowIndex: Int,
        left: Int
    ) {
        drawDisplayText(guiGraphics, rowText, left, lineY)
        val optionStart = rowText.lastIndexOf(selectedText).coerceAtLeast(0)
        renderModeSelection(
            guiGraphics,
            rowText,
            selectedText,
            optionStart,
            optionStart + selectedText.length,
            left,
            lineY,
            blink = state.statPlot?.selectedEditorRow == rowIndex
        )
    }

    /**
     * Draws the scrollable Mode list with inverted chosen options and a blinking active choice. Rows
     * wider than the glass wrap onto continuation lines, so every option stays fully visible.
     */
    private fun renderModeDisplay(guiGraphics: GuiGraphics) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = (y + (DISPLAY_TOP + DISPLAY_PADDING) * scaleY).toInt()
        val bottom = (y + (DISPLAY_BOTTOM - DISPLAY_PADDING + MODE_BOTTOM_EXTENSION) * scaleY).toInt()
        val selectedCategory = ModeSettingsMemory.selectedCategoryIndex
        val rows = (0 until ModeSettingsMemory.size()).map { categoryIndex ->
            ModeRowLayout.wrap(
                ModeSettingsMemory.category(categoryIndex),
                ModeSettingsMemory.options(categoryIndex),
                right - left,
                trailingGap = LcdText.trailingGap(typography)
            ) { measureDisplayText(it) }
        }
        val firstLines = rows.runningFold(0) { line, row -> line + row.size }
        val visibleLines = MODE_VISIBLE_ROWS
        val firstVisibleLine = ModeRowLayout.firstVisibleLine(
            firstLines.last(),
            visibleLines,
            firstLines[selectedCategory],
            firstLines[selectedCategory + 1] - 1
        )

        CalculatorClip.push(
            guiGraphics,
            left - MODE_SELECTION_PADDING,
            top - 1,
            right + MODE_SELECTION_PADDING,
            bottom
        )
        rows.forEachIndexed { categoryIndex, lines ->
            val selectedOptionIndex = ModeSettingsMemory.selectedOptionIndex(categoryIndex)
            lines.forEachIndexed { lineIndex, line ->
                val visibleLine = firstLines[categoryIndex] + lineIndex - firstVisibleLine
                if (visibleLine !in 0 until visibleLines) return@forEachIndexed
                val lineLeft = left + line.indent
                val lineY = top + visibleLine * DISPLAY_LINE_HEIGHT
                val refused = line.options.filterNot { ModeSettingsMemory.isAvailable(categoryIndex, it.optionIndex) }
                val firstRefused = refused.firstOrNull()?.start ?: line.text.length
                drawDisplayText(guiGraphics, line.text.substring(0, firstRefused), lineLeft, lineY)
                refused.forEach { option ->
                    val optionLeft = lineLeft + measureDisplayText(line.text.substring(0, option.start))
                    drawDisplayText(guiGraphics, line.text.substring(option.start, option.end), optionLeft, lineY, DISPLAY_DISABLED_TEXT_COLOR)
                }
                line.options.firstOrNull { it.optionIndex == selectedOptionIndex }?.let { option ->
                    renderModeSelection(
                        guiGraphics,
                        line.text,
                        line.text.substring(option.start, option.end),
                        option.start,
                        option.end,
                        lineLeft,
                        lineY,
                        blink = categoryIndex == selectedCategory
                    )
                }
            }
        }
        CalculatorClip.pop(guiGraphics)
    }

    /** Draws the two-tab Zoom/Memory menu with a scrolling, inverted active entry. */
    private fun renderZoomDisplay(guiGraphics: GuiGraphics) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = (y + (DISPLAY_TOP + DISPLAY_PADDING) * scaleY).toInt()
        val memoryLeft = left + measureDisplayText("ZOOM   ")

        drawZoomTab(guiGraphics, "ZOOM", left, top, state.zoomTab == ZoomTab.ZOOM)
        drawZoomTab(guiGraphics, "MEMORY", memoryLeft, top, state.zoomTab == ZoomTab.MEMORY)

        val options = controller.currentZoomOptions()
        val selectedIndex = controller.currentZoomSelectedIndex()
        val firstVisibleIndex = (selectedIndex - ZOOM_VISIBLE_ROWS / 2)
            .coerceIn(0, (options.size - ZOOM_VISIBLE_ROWS).coerceAtLeast(0))
        CalculatorClip.push(
            guiGraphics,
            left - MODE_SELECTION_PADDING,
            top + DISPLAY_LINE_HEIGHT - 1,
            right + MODE_SELECTION_PADDING,
            zoomDisplayBottom()
        )
        repeat(ZOOM_VISIBLE_ROWS) { visibleRow ->
            val optionIndex = firstVisibleIndex + visibleRow
            if (optionIndex >= options.size) return@repeat
            val option = options[optionIndex]
            val rowText = "${option.hotkey}: ${option.label}"
            val lineY = top + (visibleRow + 1) * DISPLAY_LINE_HEIGHT
            if (optionIndex == selectedIndex) {
                renderInvertedRow(guiGraphics, rowText, left, lineY)
            } else {
                drawDisplayText(guiGraphics, rowText, left, lineY)
            }
        }
        CalculatorClip.pop(guiGraphics)
    }

    private fun drawZoomTab(
        guiGraphics: GuiGraphics,
        text: String,
        left: Int,
        lineY: Int,
        selected: Boolean
    ) {
        if (selected) {
            renderInvertedRow(guiGraphics, text, left, lineY)
        } else {
            drawDisplayText(guiGraphics, text, left, lineY)
        }
    }

    private fun renderInvertedRow(
        guiGraphics: GuiGraphics,
        text: String,
        left: Int,
        lineY: Int,
        textColor: Int = DISPLAY_INVERTED_TEXT_COLOR
    ) {
        val textWidth =
            measureDisplayText(text).coerceAtLeast(2)
        guiGraphics.fill(
            left - MODE_SELECTION_PADDING,
            lineY - 1,
            left + textWidth + MODE_SELECTION_PADDING,
            // Clear of the next row, where a letter may have a bar over it.
            lineY + type.base.capHeight + 1,
            MODE_SELECTION_COLOR
        )
        drawDisplayText(guiGraphics, text, left, lineY, textColor)
    }

    private fun zoomDisplayBottom(): Int {
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        return (y + (DISPLAY_BOTTOM - DISPLAY_PADDING + MODE_BOTTOM_EXTENSION) * scaleY).toInt()
    }

    /** Draws the denominator picker opened by MEMORY > SetFactors. */
    private fun renderZoomFactorsDisplay(guiGraphics: GuiGraphics) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val top = (y + (DISPLAY_TOP + DISPLAY_PADDING) * scaleY).toInt()

        drawDisplayText(guiGraphics, "SET FACTORS", left, top)
        ZoomMemory.denominators().forEachIndexed { index, denominator ->
            val rowText = "${index + 1}: 1/$denominator"
            val lineY = top + (index + 1) * DISPLAY_LINE_HEIGHT
            if (index == state.factorSelectedIndex) {
                renderInvertedRow(guiGraphics, rowText, left, lineY)
            } else {
                drawDisplayText(guiGraphics, rowText, left, lineY)
            }
        }
    }

    /** Draws approved compact token menus without owning navigation or insertion behavior. */
    private fun renderCompactMenuDisplay(guiGraphics: GuiGraphics) {
        val menu = state.compactMenu ?: return
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val clipLeft = (x + DISPLAY_LEFT * scaleX).toInt()
        val clipTop = (y + DISPLAY_TOP * scaleY).toInt()
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = (y + (DISPLAY_TOP + DISPLAY_PADDING) * scaleY).toInt()
        val bottom = zoomDisplayBottom()

        // Leave the outer display padding inside the scissor so selected tabs are centered in
        // their inverted box instead of clipping its top and left padding.
        CalculatorClip.push(guiGraphics, clipLeft, clipTop, right, bottom)
        var tabLeft = left
        menu.currentDefinition.tabs.forEachIndexed { index, tab ->
            drawZoomTab(guiGraphics, tab.label, tabLeft, top, menu.selectedTabIndex == index)
            tabLeft += measureDisplayText("${tab.label}   ")
        }

        val items = menu.selectedTab.items
        val firstVisibleIndex = (menu.selectedItemIndex - COMPACT_MENU_VISIBLE_ROWS / 2)
            .coerceIn(0, (items.size - COMPACT_MENU_VISIBLE_ROWS).coerceAtLeast(0))
        repeat(COMPACT_MENU_VISIBLE_ROWS) { visibleRow ->
            val itemIndex = firstVisibleIndex + visibleRow
            if (itemIndex >= items.size) return@repeat
            val item = items[itemIndex]
            val refused = state.recall == null && menu.refuses(item)
            val need = (item.action as? CompactMenuAction.InsertToken)?.need
            val suffix = menuRowSuffix(item.available, refused, need)
            val usable = item.available && !refused && (state.recall == null || item.recallable)
            val rowText = "${item.hotkey}: ${item.label}$suffix"
            val lineY = top + (visibleRow + 1) * DISPLAY_LINE_HEIGHT
            when {
                itemIndex == menu.selectedItemIndex ->
                    renderInvertedRow(
                        guiGraphics,
                        rowText,
                        left,
                        lineY,
                        if (usable) DISPLAY_INVERTED_TEXT_COLOR else DISPLAY_HIGHLIGHT_COLOR
                    )
                usable -> drawDisplayText(guiGraphics, rowText, left, lineY)
                else -> drawDisplayText(guiGraphics, rowText, left, lineY, DISPLAY_DISABLED_TEXT_COLOR)
            }
        }

        CalculatorClip.pop(guiGraphics)
    }

    private fun menuRowSuffix(available: Boolean, refused: Boolean, need: CatalogNeed?): String = when {
        !available -> " [deferred]"
        !refused -> ""
        need?.homeOnly == true -> " [Home only]"
        else -> " [not here]"
    }

    /** Draws the F1–F4 option box and bottom tabs over the retained view. */
    private fun renderFunctionMenuOverlay(guiGraphics: GuiGraphics) {
        val menu = state.functionMenu ?: return
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = (y + (DISPLAY_TOP + DISPLAY_PADDING) * scaleY).toInt()
        val bottom = zoomDisplayBottom()
        val tabLineY = bottom - DISPLAY_LINE_HEIGHT
        val menuBottom = tabLineY - 1
        val displayedRows = when (menu.selectedTab) {
            FunctionMenuTab.YVAR -> FunctionMenuDefinitions.columnRows()
            FunctionMenuTab.MTRX -> if (menu.matrixRefusal == null) MatrixSizeState.OK + 1 else 2
            else -> menu.items.size
        }
        val menuTop =
            (menuBottom - displayedRows * FUNCTION_MENU_LINE_HEIGHT - if (menu.selectedTab == FunctionMenuTab.MTRX) 4 else 2).coerceAtLeast(top)

        if (menuTop - top < 2 * DISPLAY_LINE_HEIGHT) {
            // A menu of almost the full height also hides the underlying view's ink between it and the status strip.
            guiGraphics.fill(
                (x + DISPLAY_LEFT * scaleX).toInt(),
                (y + (DISPLAY_TOP - SOURCE_PER_GUI) * scaleY).toInt(),
                (x + DISPLAY_RIGHT * scaleX).toInt(),
                menuTop,
                DISPLAY_MENU_BACKGROUND_COLOR
            )
        }
        guiGraphics.fill(left, menuTop, right, menuBottom, DISPLAY_MENU_BACKGROUND_COLOR)
        guiGraphics.fill(left, menuTop, right, menuTop + 1, MODE_SELECTION_COLOR)
        guiGraphics.fill(left, menuBottom - 1, right, menuBottom, MODE_SELECTION_COLOR)
        guiGraphics.fill(left, menuTop, left + 1, menuBottom, MODE_SELECTION_COLOR)
        guiGraphics.fill(right - 1, menuTop, right, menuBottom, MODE_SELECTION_COLOR)

        menu.items.forEachIndexed { index, item ->
            val refused = state.recall == null && menu.refuses(item)
            val need = (item.action as? FunctionMenuAction.InsertToken)?.need
            val usable = !refused && (state.recall == null || item.recallable)
            val hotkey = item.hotkey.takeIf(String::isNotEmpty)?.let { "$it: " }.orEmpty()
            val twoColumnYVar = menu.selectedTab == FunctionMenuTab.YVAR
            // Half-width YVAR rows have no room for a reason and are only dimmed.
            val suffix = if (twoColumnYVar) "" else menuRowSuffix(available = true, refused, need)
            val rowText = "$hotkey${item.label}$suffix"
            val column = if (twoColumnYVar && index >= displayedRows) 1 else 0
            val row = if (twoColumnYVar) index % displayedRows else index
            val columnLeft = if (column == 0) left else (left + right) / 2
            val columnRight = if (column == 0 && twoColumnYVar) (left + right) / 2 else right
            val lineY = menuTop + 1 + row * FUNCTION_MENU_LINE_HEIGHT
            if (index == menu.selectedItemIndex) {
                guiGraphics.fill(
                    columnLeft + 1,
                    lineY,
                    columnRight - 1,
                    (lineY + FUNCTION_MENU_LINE_HEIGHT).coerceAtMost(menuBottom - 1),
                    MODE_SELECTION_COLOR
                )
                drawDisplayText(
                    guiGraphics,
                    rowText,
                    columnLeft + 2,
                    lineY,
                    if (usable) DISPLAY_INVERTED_TEXT_COLOR else DISPLAY_HIGHLIGHT_COLOR
                )
            } else {
                drawDisplayText(
                    guiGraphics,
                    rowText,
                    columnLeft + 2,
                    lineY,
                    if (usable) DISPLAY_TEXT_COLOR else DISPLAY_DISABLED_TEXT_COLOR
                )
            }
        }

        if (menu.selectedTab == FunctionMenuTab.MTRX) renderMatrixSize(guiGraphics, menu, left + 3, menuTop + 3)

        guiGraphics.fill(left, tabLineY - 1, right, bottom, DISPLAY_MENU_BACKGROUND_COLOR)
        var tabLeft = left
        menu.tabs.forEach { tab ->
            drawZoomTab(
                guiGraphics,
                tab.label,
                tabLeft,
                tabLineY,
                menu.selectedTab == tab
            )
            tabLeft += measureDisplayText("${tab.label}  ")
        }
    }

    /** The numbers of rows and columns that F3 asks for. The chosen ones are inverted, and a wider frame is the cursor. */
    private fun renderMatrixSize(guiGraphics: GuiGraphics, menu: FunctionMenuState, left: Int, top: Int) {
        menu.matrixRefusal?.let { reason ->
            drawDisplayText(guiGraphics, "No matrix grid here.", left, top, DISPLAY_DISABLED_TEXT_COLOR)
            return drawDisplayText(guiGraphics, reason, left, top + FUNCTION_MENU_LINE_HEIGHT, DISPLAY_DISABLED_TEXT_COLOR)
        }
        val size = menu.matrixSize
        val columnLeft = left + measureDisplayText("Row  ")
        fun choice(text: String, choiceLeft: Int, lineY: Int, chosen: Boolean, atCursor: Boolean) {
            val right = choiceLeft + LcdText.inkWidth(text, type.base, typography)
            val (rowTop, rowBottom) = lineY - 1 to lineY + type.base.capHeight + 1
            if (atCursor) {
                guiGraphics.fill(choiceLeft - 3, rowTop, right + 3, rowBottom, MODE_SELECTION_COLOR)
                guiGraphics.fill(choiceLeft - 2, rowTop + 1, right + 2, rowBottom - 1, DISPLAY_MENU_BACKGROUND_COLOR)
            }
            if (chosen) guiGraphics.fill(choiceLeft - 1, rowTop, right + 1, rowBottom, MODE_SELECTION_COLOR)
            drawDisplayText(guiGraphics, text, choiceLeft, lineY, if (chosen) DISPLAY_INVERTED_TEXT_COLOR else DISPLAY_TEXT_COLOR)
        }
        drawDisplayText(guiGraphics, "Row", left, top)
        drawDisplayText(guiGraphics, "Col", columnLeft, top)
        for (number in 1..MatrixNotation.LARGEST) {
            val lineY = top + number * FUNCTION_MENU_LINE_HEIGHT
            choice("$number", left + 5, lineY, size.rows == number, !size.inColumns && size.number == number)
            choice("$number", columnLeft + 5, lineY, size.columns == number, size.inColumns && size.number == number)
        }
        choice("OK", left + 2, top + MatrixSizeState.OK * FUNCTION_MENU_LINE_HEIGHT, chosen = false, atCursor = size.onOk)
    }

    /** The popup that asks for the number of pieces, over the view that gets the template. */
    private fun renderPieceCount(guiGraphics: GuiGraphics, question: PieceCountState) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val title = "PIECEWISE"
        val label = "Pieces (1-${PiecewiseNotation.MAXIMUM_PIECES}): "
        val boxWidth = measureDisplayText(label) + 22
        val boxHeight = 4 * DISPLAY_LINE_HEIGHT + 6
        val left = (x + (DISPLAY_LEFT + DISPLAY_RIGHT) / 2 * scaleX).toInt() - boxWidth / 2
        val top = (y + (DISPLAY_TOP + DISPLAY_BOTTOM) / 2 * scaleY).toInt() - boxHeight / 2
        guiGraphics.fill(left, top, left + boxWidth, top + boxHeight, DISPLAY_TEXT_COLOR)
        guiGraphics.fill(left + 1, top + 1, left + boxWidth - 1, top + boxHeight - 1, DISPLAY_MENU_BACKGROUND_COLOR)
        guiGraphics.fill(left + 1, top + 1, left + boxWidth - 1, top + DISPLAY_LINE_HEIGHT + 2, DISPLAY_TEXT_COLOR)
        drawDisplayText(
            guiGraphics, title, left + (boxWidth - measureDisplayText(title)) / 2, top + 2, DISPLAY_INVERTED_TEXT_COLOR
        )
        fun choice(text: String, choiceLeft: Int, lineY: Int, choice: PieceCountState.Choice) =
            if (question.choice == choice) renderInvertedText(guiGraphics, text, choiceLeft, lineY)
            else drawDisplayText(guiGraphics, text, choiceLeft, lineY)
        val countY = top + DISPLAY_LINE_HEIGHT + 6
        drawDisplayText(guiGraphics, label, left + 6, countY)
        choice("${question.count}", left + 6 + measureDisplayText(label), countY, PieceCountState.Choice.COUNT)
        val buttonY = countY + DISPLAY_LINE_HEIGHT + 3
        choice("OK", left + 12, buttonY, PieceCountState.Choice.OK)
        choice("CLEAR", left + boxWidth - 12 - measureDisplayText("CLEAR"), buttonY, PieceCountState.Choice.CLEAR)
    }

    /**
     * The open template: one line per piece with its value and condition. The selected field follows its
     * cursor, any other text that is wider than its column ends in dots.
     */
    private fun renderPiecewiseEditor(guiGraphics: GuiGraphics, template: PiecewiseTemplateState) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = (y + DISPLAY_TOP * scaleY).toInt() + 2
        val bottom = zoomDisplayBottom() - (state.recall?.let { recallRenderer.height(it, right - left, typography) } ?: 0)
        renderInvertedText(guiGraphics, "PIECEWISE", left + 1, top)
        val target = template.place.outer?.let { "in ${templateTitle(it)}" } ?: piecewiseTargetLabel(template.place.view)
        drawDisplayText(guiGraphics, target, right - measureDisplayText(target), top)

        val rowsTop = top + DISPLAY_LINE_HEIGHT + 3
        // A row has room for one exponent over its line.
        val rise = template.fields.mapIndexed { index, field ->
            raisedOver(if (index == template.selectedIndex) editedField(field.text, field.cursor) else field.text)
        }.max().minus(3).coerceAtLeast(0)
        val pieceHeight = PIECEWISE_FIELD_LINE_HEIGHT + rise
        val visible = ((bottom - rowsTop) / pieceHeight).coerceIn(1, template.pieces)
        val first = (template.selectedPiece - visible + 1).coerceAtLeast(0)
        val valueLeft = left + PIECEWISE_BRACE_WIDTH
        val room = right - valueLeft - PIECEWISE_SEPARATOR_WIDTH
        val cell = LcdText.width("0", type.base, typography) + 1
        val (valueWidth, conditionWidth) = columnWidths(
            template.fields.filterIndexed { index, _ -> index % 2 == 0 }.maxOf { measureMathExpression(it.text) + cell },
            template.fields.filterIndexed { index, _ -> index % 2 == 1 }.maxOf { measureMathExpression(it.text) + cell },
            room
        )
        val conditionLeft = valueLeft + valueWidth + PIECEWISE_SEPARATOR_WIDTH
        drawBrace(guiGraphics, left, rowsTop, visible * pieceHeight - 1)
        repeat(visible) { row ->
            val piece = first + row
            val lineY = rowsTop + row * pieceHeight + rise + 2
            drawDisplayText(guiGraphics, ";", conditionLeft - PIECEWISE_SEPARATOR_WIDTH + 3, lineY)
            renderPiecewiseField(guiGraphics, template, piece * 2, valueLeft, valueWidth, lineY)
            renderPiecewiseField(guiGraphics, template, piece * 2 + 1, conditionLeft, conditionWidth, lineY)
        }
    }

    private fun renderPiecewiseField(
        guiGraphics: GuiGraphics,
        template: PiecewiseTemplateState,
        index: Int,
        left: Int,
        fieldWidth: Int,
        lineY: Int
    ) {
        val field = template.fields[index]
        val selected = index == template.selectedIndex
        if (field.text.isEmpty() && !(selected && state.fractionTemplate != null)) {
            drawDottedBox(guiGraphics, left - 1, lineY - 1, left + LcdText.width("0", type.base, typography), lineY + type.base.capHeight + 1)
        }
        if (!selected) {
            drawMathExpression(guiGraphics, shortened(field.text, fieldWidth), left, lineY)
            return
        }
        CalculatorClip.push(guiGraphics, left - 2, y, left + fieldWidth, lineY + PIECEWISE_FIELD_LINE_HEIGHT - 2)
        renderEditedLine(guiGraphics, field.text, field.cursor, left, left + fieldWidth, lineY)
        CalculatorClip.pop(guiGraphics)
    }

    private fun piecewiseTargetLabel(view: CalculatorView): String = when (view) {
        CalculatorView.Y_EQUALS -> "${YEqualsMemory.name(YEqualsMemory.selectedIndex)}="
        CalculatorView.WINDOW -> "${WindowSettingsMemory.label(WindowSettingsMemory.selectedIndex)}="
        CalculatorView.SOLVER -> state.solver?.takeIf { it.screen == SolverScreen.EQUATION }?.let { "E${it.side + 1}" } ?: "SOLVER"
        CalculatorView.MATRIX_EDITOR -> state.matrixEditor?.let { "${it.name.display}(${it.row},${it.column})" }.orEmpty()
        else -> "HOME"
    }

    /** Shares [room] between two columns; a narrow one leaves the rest to the other. */
    private fun columnWidths(value: Int, condition: Int, room: Int): Pair<Int, Int> {
        val half = room / 2
        val valueWidth = when {
            condition <= half -> maxOf(value, half).coerceAtMost(room - condition)
            else -> minOf(value, half)
        }
        return valueWidth to room - valueWidth
    }

    /** [whole], or as much of its start as fits before three dots. */
    private fun shortened(whole: String, available: Int): String {
        val gap = LcdText.trailingGap(typography)
        if (measureMathExpression(whole) - gap <= available) return whole
        val text = lcdText(whole)
        var shown = ""
        var position = 0
        while (position < text.length) {
            val unit = (if (showsGrids) MatrixNotation.gridAt(text, position) else null)?.let { text.substring(position, it.endExclusive) }
                ?: ExpressionEditingTokens.templateStartingAt(text, position, calculus = calculusRoom != null)
                ?: raisedAt(text, position)
                ?: text[position].toString()
            if (measureMathExpression("$shown$unit...") - gap > available) break
            shown += unit
            position += unit.length
        }
        return "$shown..."
    }

    private fun drawBrace(guiGraphics: GuiGraphics, left: Int, top: Int, height: Int) {
        val middle = top + height / 2
        guiGraphics.fill(left + 1, top + 1, left + 2, middle, DISPLAY_TEXT_COLOR)
        guiGraphics.fill(left + 1, middle + 1, left + 2, top + height - 1, DISPLAY_TEXT_COLOR)
        guiGraphics.fill(left, middle, left + 1, middle + 1, DISPLAY_TEXT_COLOR)
        guiGraphics.fill(left + 2, top, left + 3, top + 1, DISPLAY_TEXT_COLOR)
        guiGraphics.fill(left + 2, top + height - 1, left + 3, top + height, DISPLAY_TEXT_COLOR)
    }

    /** Width for each template of [expression] in a line of [available] units that cannot scroll. */
    private fun templateRoom(expression: String, available: Int): Int {
        val others = StringBuilder()
        var templates = 0
        var position = 0
        while (position < expression.length) {
            val template = TemplateNotation.startingAt(expression, position)
            if (template == null) others.append(expression[position]) else templates++
            position += template?.length ?: 1
        }
        if (templates == 0) return available
        val rest = measureMathExpression(others.toString()) + LcdText.width("0", type.base, typography)
        return ((available - rest) / templates).coerceAtLeast(PIECEWISE_LEAST_WIDTH)
    }

    /** Draws templates stacked, each at most [room] units wide. */
    private fun useRoom(room: Int, wraps: Boolean = false) {
        piecewiseRoom = room
        useCalculusRoom(room)
        calculusWraps = wraps
    }

    private fun useCalculusRoom(room: Int) {
        calculusRoom = room
        calculusStacked = true
        calculusWraps = false
    }

    /** For a row that cannot grow: calculus calls are text, shortened where [text] is too wide for [available]. */
    private fun useFixedRow(text: String, available: Int) {
        calculusRoom = null
        if (!CalculusNotation.occursIn(text) || measureMathExpression(text) - LcdText.trailingGap(typography) <= available) return
        useCalculusRoom(templateRoom(text, available))
        calculusStacked = false
    }

    /** The first notation of [text], which Classic shows as text on one line. */
    private fun firstToken(text: String, continued: Boolean = false): MathDisplayToken? = when {
        ScreenSettingsMemory.classic -> null
        type.oneLine -> MathDisplayTokens.firstSmallIn(text, grids)
        else -> MathDisplayTokens.firstIn(text, continued, calculus = calculusRoom != null, powers = raisesPowers, grids = grids)
    }

    private val showsGrids get() = grids && !ScreenSettingsMemory.classic

    private fun hasGrid(text: String): Boolean = showsGrids && MatrixNotation.occursIn(text)

    private val boxesPowers get() = raisesPowers && !ScreenSettingsMemory.classic

    /** What is drawn for [text]: the readable names of lists, every exponent in the box that raises it, and signs told from subtractions. */
    private fun lcdText(text: String): String = lcdText(ExpressionEditingTokens.TextEdit(text, 0)).text

    private fun lcdText(line: ExpressionEditingTokens.TextEdit): ExpressionEditingTokens.TextEdit {
        val named = line.copy(text = listReferenceDisplayText(line.text))
        // A small part is a piece of a text that has its boxes.
        if (!boxesPowers || type.oneLine) return named.copy(text = NegativeSign.marked(named.text))
        if (boxedTexts.size > WRAPPED_TEXTS_KEPT) boxedTexts.clear()
        return boxedTexts.getOrPut(named) { PowerNotation.boxed(named).let { it.copy(text = NegativeSign.marked(it.text)) } }
    }

    private fun raisedAt(text: String, position: Int): String? =
        if (boxesPowers) MathDisplayTokens.powerAt(text, position)?.let { text.substring(it.start, it.endExclusive) } else null

    private fun raisesIn(text: String): Boolean = boxesPowers && MathDisplayTokens.firstPowerIn(lcdText(text)) != null

    /** Draws or measures what is raised over the line. */
    private fun <T> inPower(draw: () -> T): T = inTemplate(type.power, calculusRoom = null, draw)

    private fun <T> inPart(draw: () -> T): T = inTemplate(type.parts, calculusRoom = null, draw)

    /** The line of an [exponent] in its own type, which ends over the base and grows upwards. */
    private fun powerLine(exponent: String): Int = POWER_BOTTOM - mathExpressionBottomOffset(exponent)

    private fun powerTop(exponent: String): Int =
        inPower { powerLine(exponent) + if (exponent.isEmpty()) -1 else mathExpressionTopOffset(exponent) }

    private fun powerWidth(exponent: String): Int =
        inPower { if (exponent.isEmpty()) emptyRadicandWidth() + 1 else measureMathExpression(exponent) }

    private fun drawPower(guiGraphics: GuiGraphics, exponent: String, left: Int, lineY: Int): Int {
        inPower {
            val top = lineY + powerLine(exponent)
            if (exponent.isEmpty()) drawDottedBox(guiGraphics, left, top - 1, left + emptyRadicandWidth() + 1, top + type.base.capHeight + 1)
            else drawMathExpression(guiGraphics, exponent, left, top)
        }
        return powerWidth(exponent)
    }

    private fun partWidth(text: String): Int = inPart { measureMathExpression(text) }

    /** How far the exponents of a small part rise over its line. */
    private fun partRise(text: String): Int = inPart { -mathExpressionTopOffset(text) }

    private fun drawPart(guiGraphics: GuiGraphics, text: String, left: Int, top: Int) = inPart { drawMathExpression(guiGraphics, text, left, top) }

    /** The small part of a root, an nPr or an nCr that the cursor is in. */
    private fun cursorField(text: String, cursor: Int): MathCursorField? =
        if (ScreenSettingsMemory.classic || type.oneLine) null else MathDisplayTokens.cursorFieldAt(text, cursor, calculusRoom != null)

    private fun fieldTop(field: MathCursorField?): Int = when (field) {
        MathCursorField.ROOT_INDEX -> type.rootIndexTop
        MathCursorField.COMBINATORIC_OPERAND -> type.operandTop
        null -> 0
    }

    /** Calls [use] with the innermost text that holds the cursor, the cursor in that, and where its left edge and its line are. */
    private fun <T> atCursor(text: String, cursor: Int, left: Int = 0, line: Int = 0, use: (String, Int, Int, Int) -> T): T {
        val (shown, at) = lcdText(ExpressionEditingTokens.TextEdit(text, cursor))
        val box = if (boxesPowers) PowerNotation.outerBox(shown, at) else null
        val place = if (showsGrids) MatrixNotation.around(shown, at).firstOrNull() else null
        if (place != null && (box == null || place.first.start < box.open)) {
            val (grid, cell) = place
            val field = cursorField(shown, grid.start)
            val gridLeft = left + measureMathCursor(shown, grid.start)
            val inCell = {
                val layout = gridLayout(grid.rows.map { row -> row.map { shown.substring(it.start, it.end) } })
                val row = grid.rows.indexOfFirst { cell in it }
                val content = shown.substring(cell.start, cell.end)
                val cellLeft = layout.cellLeft(grid.rows[row].indexOf(cell), gridCellWidth(content))
                atCursor(content, at - cell.start, gridLeft + cellLeft, line + fieldTop(field) + layout.rowLines[row], use)
            }
            return if (field == null) inCell() else inPart(inCell)
        }
        if (box == null) return use(shown, at, left + measureMathCursor(shown, at), line)
        val power = box.open - 1
        val field = cursorField(shown, power)
        val baseLine = line + fieldTop(field) + (if (showsGrids) MathDisplayTokens.gridEndingAt(shown, power)?.let(::baseTop) else null).let { it ?: 0 }
        val exponent = shown.substring(box.start, box.end)
        val powerLeft = left + measureMathCursor(shown, power)
        return inTemplate((if (field == null) type else type.parts).power, calculusRoom = null) {
            atCursor(exponent, at - box.start, powerLeft, baseLine + powerLine(exponent), use)
        }
    }

    private fun piecewiseName(token: MathDisplayToken.Piecewise): String =
        if (token.pieces.size == 1) "{1 piece}" else "{${token.pieces.size} pieces}"

    /** Rows and columns of a completed template, in the compact face. Null where only its name is shown. */
    private fun piecewiseLayout(token: MathDisplayToken.Piecewise): PiecewiseLayout? {
        val room = piecewiseRoom ?: return null
        return piecewiseLayouts.getOrPut(token to room) { layPiecewiseOut(token, room) }
    }

    private fun layPiecewiseOut(token: MathDisplayToken.Piecewise, room: Int): PiecewiseLayout =
        inPiecewise {
            val texts = token.pieces.map { (value, condition) -> value to spacedCondition(condition) }
            val gap = LcdText.trailingGap(typography)
            val columns = room - PIECEWISE_BRACE_WIDTH - PIECEWISE_SEPARATOR_WIDTH - PIECEWISE_END_GAP
            val value = texts.maxOf { measureMathExpression(it.first) } - gap
            val condition = texts.maxOf { measureMathExpression(it.second) } - gap
            val (valueWidth, conditionWidth) =
                if (value + condition <= columns) value to condition else columnWidths(value, condition, columns)
            PiecewiseLayout(texts.map { (first, second) ->
                val shownValue = shortened(first, valueWidth)
                val shownCondition = shortened(second, conditionWidth)
                val topOffset = minOf(mathExpressionTopOffset(shownValue), mathExpressionTopOffset(shownCondition))
                val bottom = maxOf(mathExpressionBottomOffset(shownValue), mathExpressionBottomOffset(shownCondition))
                PiecewiseRow(shownValue, shownCondition, topOffset, bottom - topOffset + 2)
            }, valueWidth, conditionWidth)
        }

    /** `X≥1and X<2` is hard to read in a small column, so completed templates space the words. */
    private fun spacedCondition(condition: String): String =
        condition.replace(LOGIC_WORDS) { " ${it.value.trim()} " }

    /** A template inside a template is only named, so nothing grows without bound. */
    private fun <T> inPiecewise(draw: () -> T): T {
        val outerGrids = grids
        grids = false
        return inTemplate(COMPACT_TYPE, calculusRoom = null, draw).also { grids = outerGrids }
    }

    /** Inside a template, a piecewise one is only named, and calculus is notation only with a [calculusRoom]. */
    private fun <T> inTemplate(type: LcdTypeScale, calculusRoom: Int?, draw: () -> T): T {
        val outerType = this.type
        val outerPiecewise = piecewiseRoom
        val outerCalculus = this.calculusRoom
        val outerStacked = calculusStacked
        val outerWraps = calculusWraps
        this.type = type
        piecewiseRoom = null
        this.calculusRoom = calculusRoom
        calculusStacked = true
        calculusWraps = false
        return draw().also {
            this.type = outerType
            piecewiseRoom = outerPiecewise
            this.calculusRoom = outerCalculus
            calculusStacked = outerStacked
            calculusWraps = outerWraps
        }
    }

    private fun piecewiseTop(layout: PiecewiseLayout): Int = (type.base.capHeight - layout.height + 1) / 2

    private fun measurePiecewise(token: MathDisplayToken.Piecewise): Int =
        piecewiseLayout(token)?.width ?: measureDisplayText(piecewiseName(token))

    private fun drawPiecewise(guiGraphics: GuiGraphics, token: MathDisplayToken.Piecewise, left: Int, lineY: Int): Int {
        val layout = piecewiseLayout(token)
        if (layout == null) {
            drawDisplayText(guiGraphics, piecewiseName(token), left, lineY)
            return measurePiecewise(token)
        }
        var rowTop = lineY + piecewiseTop(layout)
        drawBrace(guiGraphics, left + 1, rowTop, layout.height - 1)
        rowTop++
        inPiecewise {
            val valueLeft = left + PIECEWISE_BRACE_WIDTH
            val conditionLeft = valueLeft + layout.valueWidth + PIECEWISE_SEPARATOR_WIDTH
            layout.rows.forEach { row ->
                val rowLine = rowTop - row.topOffset
                drawMathExpression(guiGraphics, row.value, valueLeft, rowLine)
                drawDisplayText(guiGraphics, ";", conditionLeft - PIECEWISE_SEPARATOR_WIDTH + 3, rowLine)
                drawMathExpression(guiGraphics, row.condition, conditionLeft, rowLine)
                rowTop += row.height
            }
        }
        return layout.width
    }

    /** The notation for a call that has room for it, or null where it is text. */
    private fun calculusLayout(token: MathDisplayToken.Calculus): CalculusLayout? {
        val room = calculusRoom?.takeIf { calculusStacked } ?: return null
        if (token.call.precision != null) return null
        return calculusLayouts.getOrPut(Triple(token.text, room, type)) { layCalculusOut(token.call, room) }
    }

    private fun gridCellWidth(text: String): Int =
        if (text.isEmpty()) LcdText.inkWidth("0", type.base, typography) else measureMathExpression(text) - LcdText.trailingGap(typography)

    /** Cells in the type of the line around them, each column as wide and each row as tall as it needs. */
    private fun gridLayout(rows: List<List<String>>): GridLayout = gridLayouts.getOrPut(listOf(rows, type, calculusRoom, piecewiseRoom)) {
        val capHeight = type.base.capHeight
        val widths = rows[0].indices.map { column -> rows.maxOf { gridCellWidth(it[column]) }.coerceAtLeast(LcdText.inkWidth("0", type.base, typography)) }
        val lefts = widths.runningFold(CalculatorMatrixRenderer.BRACKET_WIDTH) { left, width -> left + width + CalculatorMatrixRenderer.CELL_GAP }
        var next = 1
        val lines = rows.map { row ->
            val line = next - row.minOf { minOf(0, mathExpressionTopOffset(it)) }
            next = line + row.maxOf { maxOf(capHeight, mathExpressionBottomOffset(it)) } + CalculatorMatrixRenderer.lineHeight(type.base) - capHeight
            line
        }
        val top = (capHeight - next + 1) / 2
        GridLayout(
            lefts.dropLast(1), widths, lines.map { it + top }, top, next,
            lefts.last() - CalculatorMatrixRenderer.CELL_GAP + CalculatorMatrixRenderer.BRACKET_WIDTH + LcdText.trailingGap(typography)
        )
    }

    /** A cell is in the middle of its column. */
    private fun GridLayout.cellLeft(column: Int, cellWidth: Int): Int = columnLefts[column] + (columnWidths[column] - cellWidth) / 2

    private fun drawGrid(guiGraphics: GuiGraphics, token: MathDisplayToken.Matrix, left: Int, lineY: Int): Int {
        val layout = gridLayout(token.rows)
        val right = left + layout.width - LcdText.trailingGap(typography)
        matrixRenderer.renderBracket(guiGraphics, left, left + 1, lineY + layout.top, layout.height)
        matrixRenderer.renderBracket(guiGraphics, right - 1, right - 2, lineY + layout.top, layout.height)
        token.rows.forEachIndexed { row, cells ->
            cells.forEachIndexed { column, cell ->
                val cellLeft = left + layout.cellLeft(column, gridCellWidth(cell))
                val cellY = lineY + layout.rowLines[row]
                if (cell.isEmpty()) drawDottedBox(guiGraphics, cellLeft, cellY, cellLeft + gridCellWidth(cell), cellY + type.base.capHeight)
                else drawMathExpression(guiGraphics, cell, cellLeft, cellY)
            }
        }
        return layout.width
    }

    /** Parentheses as wide as in a line of text, around everything that is between them. */
    private fun drawTallParentheses(guiGraphics: GuiGraphics, token: MathDisplayToken.Parentheses, left: Int, lineY: Int): Int {
        val contentLeft = left + measureDisplayText("(")
        val right = contentLeft + drawMathExpression(guiGraphics, token.content, contentLeft, lineY)
        val top = mathExpressionTopOffset(token.content)
        val bottom = mathExpressionBottomOffset(token.content)
        CalculusSigns.drawParentheses(guiGraphics, left, right, lineY + top, bottom - top, DISPLAY_TEXT_COLOR)
        return right + measureDisplayText(")") - left
    }

    /** How far a matrix, or the parentheses around one, reach over the line. A power of it is raised as far. */
    private fun baseTop(token: MathDisplayToken): Int = when (token) {
        is MathDisplayToken.Matrix -> gridLayout(token.rows).top
        is MathDisplayToken.Parentheses -> mathExpressionTopOffset(token.content)
        else -> 0
    }

    /** Uses a call as the text it is stored as, as much of it as fits. */
    private fun <T> calculusAsText(token: MathDisplayToken.Calculus, use: (String) -> T): T {
        val room = calculusRoom.takeUnless { calculusWraps } ?: Int.MAX_VALUE
        return inTemplate(type, calculusRoom = null) { use(shortened(token.text, room)) }
    }

    private fun drawCalculus(guiGraphics: GuiGraphics, token: MathDisplayToken.Calculus, left: Int, lineY: Int): Int {
        val layout = calculusLayout(token) ?: return calculusAsText(token) { drawMathExpression(guiGraphics, it, left, lineY) }
        val capHeight = type.base.capHeight
        when (token.call.kind) {
            CalculusKind.DERIVATIVE -> {
                val barY = lineY + capHeight / 2
                guiGraphics.fill(left, barY, left + layout.expressionLeft - PARENTHESIS_WIDTH - 1, barY + 1, DISPLAY_TEXT_COLOR)
                val lineX = left + layout.expressionLeft + layout.expressionWidth + PARENTHESIS_WIDTH + 2
                guiGraphics.fill(lineX, lineY + layout.top, lineX + 1, lineY + layout.bottom, DISPLAY_TEXT_COLOR)
            }
            CalculusKind.INTEGRAL ->
                CalculusSigns.drawIntegral(guiGraphics, left, lineY + layout.top, layout.bottom - layout.top, DISPLAY_TEXT_COLOR)
            CalculusKind.SUMMATION -> {
                val signWidth = LcdText.inkWidth("Σ", type.base, typography)
                val columnWidth = layout.expressionLeft - PARENTHESIS_WIDTH - 1
                drawDisplayText(guiGraphics, "Σ", left + (columnWidth - signWidth) / 2, lineY)
            }
        }
        val parenthesisTop = lineY + layout.expressionTop - 1
        val parenthesisHeight = layout.expressionBottom - layout.expressionTop + 2
        CalculusSigns.drawParentheses(
            guiGraphics, left + layout.expressionLeft - PARENTHESIS_WIDTH, left + layout.expressionLeft + layout.expressionWidth,
            parenthesisTop, parenthesisHeight, DISPLAY_TEXT_COLOR
        )
        inTemplate(layout.expressionType, layout.expressionWidth) {
            drawMathExpression(guiGraphics, layout.expression, left + layout.expressionLeft, lineY + lineShift(layout, capHeight))
            if (layout.expression.isEmpty()) {
                drawMissingBox(guiGraphics, left + layout.expressionLeft, lineY + lineShift(layout, capHeight))
            }
        }
        inTemplate(COMPACT_TYPE, calculusRoom = null) {
            layout.parts.forEach { part ->
                if (part.missing) drawMissingBox(guiGraphics, left + part.left, lineY + part.top)
                else drawMathExpression(guiGraphics, part.text, left + part.left, lineY + part.top)
            }
        }
        return layout.width
    }

    /** Centers an expression in the compact face on a line of the large one. */
    private fun lineShift(layout: CalculusLayout, capHeight: Int): Int = (capHeight - layout.expressionType.base.capHeight) / 2

    private fun drawMissingBox(guiGraphics: GuiGraphics, left: Int, lineY: Int) =
        drawDottedBox(guiGraphics, left, lineY, left + MISSING_BOX_WIDTH, lineY + type.base.capHeight)

    /**
     * Places the parts of a call in [room]. The expression keeps the face of the line if it fits, then goes to
     * the compact one and at last ends in dots. The limits are compact and take at most a third of the room.
     */
    private fun layCalculusOut(call: CalculusNotation.Call, room: Int): CalculusLayout {
        val lineType = type
        val capHeight = lineType.base.capHeight
        val small = COMPACT_TYPE.base.capHeight
        val gap = LcdText.trailingGap(typography)
        fun width(text: String) = if (text.isEmpty()) MISSING_BOX_WIDTH else measureMathExpression(text) - gap
        fun limit(box: CalculusBox) = shortened(call.text(box), room / 3)
        val variable = call.text(CalculusBox.VARIABLE)
        val parts = mutableListOf<CalculusPart>()
        /** Adds [text] with its line at [top], clear of what is above or below it, and returns its extent. */
        fun place(text: String, left: Int, above: Int? = null, below: Int? = null): IntRange {
            val textTop = if (text.isEmpty()) 0 else mathExpressionTopOffset(text)
            val textBottom = if (text.isEmpty()) small else mathExpressionBottomOffset(text)
            val top = if (above != null) above - textBottom else below!! - textTop
            parts += CalculusPart(text, left, top, missing = text.isEmpty())
            return top + textTop..top + textBottom
        }

        return inTemplate(COMPACT_TYPE, calculusRoom = null) {
            val lower: IntRange
            var upper = 0..0
            val signWidth: Int
            var tailWidth = 0
            val placeTail: (Int) -> IntRange
            when (call.kind) {
                CalculusKind.DERIVATIVE -> {
                    val bar = capHeight / 2
                    val names = width("d") + 1 + width(variable)
                    signWidth = names + 1
                    upper = place("d", (names - width("d")) / 2, above = bar - 1)
                    lower = place("d", 0, below = bar + 2)
                    place(variable, width("d") + 1, below = bar + 2)
                    val value = limit(CalculusBox.VALUE)
                    val nameWidth = measureMathExpression("$variable=") + if (variable.isEmpty()) MISSING_BOX_WIDTH + 1 else 0
                    tailWidth = 4 + nameWidth + width(value) + gap
                    placeTail = { left ->
                        val nameLeft = left + 4
                        if (variable.isEmpty()) place("", nameLeft, below = capHeight - 2)
                        place("$variable=", nameLeft + if (variable.isEmpty()) MISSING_BOX_WIDTH + 1 else 0, below = capHeight - 2)
                        val valueTop = if (value.isEmpty()) 0 else mathExpressionTopOffset(value)
                        place(value, nameLeft + nameWidth, below = capHeight - 2 + valueTop)
                    }
                }
                CalculusKind.INTEGRAL -> {
                    val upperText = limit(CalculusBox.UPPER)
                    val lowerText = limit(CalculusBox.LOWER)
                    upper = place(upperText, CalculusSigns.INTEGRAL_WIDTH + 1, above = capHeight / 2 - 2)
                    lower = place(lowerText, CalculusSigns.INTEGRAL_WIDTH + 1, below = capHeight / 2 + 3)
                    signWidth = CalculusSigns.INTEGRAL_WIDTH + 2 + maxOf(width(upperText), width(lowerText))
                    tailWidth = 1 + measureMathExpression("d") + width(variable) + gap
                    placeTail = { left ->
                        val nameTop = (capHeight - small) / 2
                        place("d", left + 1, below = nameTop)
                        place(variable, left + 1 + measureMathExpression("d"), below = nameTop)
                    }
                }
                CalculusKind.SUMMATION -> {
                    val upperText = limit(CalculusBox.UPPER)
                    val lowerText = limit(CalculusBox.LOWER)
                    val nameWidth = if (variable.isEmpty()) MISSING_BOX_WIDTH + 1 else measureMathExpression(variable)
                    val equalsWidth = measureMathExpression("=")
                    val lowerWidth = nameWidth + equalsWidth + width(lowerText)
                    signWidth = maxOf(LcdText.inkWidth("Σ", lineType.base, typography), width(upperText), lowerWidth)
                    upper = place(upperText, (signWidth - width(upperText)) / 2, above = -1)
                    val lowerLeft = (signWidth - lowerWidth) / 2
                    val valueTop = if (lowerText.isEmpty()) 0 else mathExpressionTopOffset(lowerText)
                    place(variable, lowerLeft, below = capHeight + 1 - valueTop)
                    place("=", lowerLeft + nameWidth, below = capHeight + 1 - valueTop)
                    lower = place(lowerText, lowerLeft + nameWidth + equalsWidth, below = capHeight + 1)
                    placeTail = { 0..0 }
                }
            }
            val expressionLeft = signWidth + 1 + PARENTHESIS_WIDTH
            val left = room - expressionLeft - PARENTHESIS_WIDTH - tailWidth
            val expressionRoom = left.coerceAtLeast(LEAST_EXPRESSION_WIDTH)
            val whole = call.text(CalculusBox.EXPRESSION)
            fun widthIn(scale: LcdTypeScale) = inTemplate(scale, expressionRoom) { width(whole) }
            val expressionType = if (widthIn(lineType) <= expressionRoom) lineType else COMPACT_TYPE
            var expression = whole
            var expressionWidth = 0
            var expressionTop = 0
            var expressionBottom = 0
            val shift = (capHeight - expressionType.base.capHeight) / 2
            inTemplate(expressionType, expressionRoom) {
                expression = shortened(whole, expressionRoom)
                expressionWidth = width(expression)
                expressionTop = mathExpressionTopOffset(expression) + shift
                expressionBottom = mathExpressionBottomOffset(expression) + shift
            }
            val tailLeft = expressionLeft + expressionWidth + PARENTHESIS_WIDTH
            val tail = placeTail(tailLeft + if (call.kind == CalculusKind.DERIVATIVE) 1 else 0)
            CalculusLayout(
                expression, expressionType, expressionLeft, expressionWidth, expressionTop, expressionBottom, parts.toList(),
                tailLeft + tailWidth + 1,
                top = minOf(upper.first, tail.first, expressionTop - 1),
                bottom = maxOf(lower.last, tail.last, expressionBottom + 1)
            )
        }
    }

    /**
     * An open derivative, integral or sum: its boxes in the places the notation gives them, each on as much
     * of the glass as there is. The rows scroll when a prompt or tall contents leave no room for all of them.
     */
    private fun renderCalculusEditor(guiGraphics: GuiGraphics, template: CalculusTemplateState) {
        val scaleX = width.toFloat() / TEXTURE_WIDTH
        val scaleY = height.toFloat() / TEXTURE_HEIGHT
        val left = (x + (DISPLAY_LEFT + DISPLAY_PADDING) * scaleX).toInt()
        val right = (x + (DISPLAY_RIGHT - DISPLAY_PADDING) * scaleX).toInt()
        val top = (y + DISPLAY_TOP * scaleY).toInt() + 2
        val bottom = zoomDisplayBottom() - (state.recall?.let { recallRenderer.height(it, right - left, typography) } ?: 0)
        renderInvertedText(guiGraphics, template.kind.title, left + 1, top)
        val target = template.place.outer?.let { "in ${templateTitle(it)}" } ?: piecewiseTargetLabel(template.place.view)
        drawDisplayText(guiGraphics, target, right - measureDisplayText(target), top)

        val rowsTop = top + DISPLAY_LINE_HEIGHT + 3
        val variable = template.text(CalculusBox.VARIABLE)
        val letterWidth = LcdText.width("0", type.base, typography) + 1
        val signRight = left + CALCULUS_SIGN_WIDTH
        val rows = template.kind.rows.map { row -> row.filter(template.boxes::contains) }.filter { it.isNotEmpty() }

        /** Where the boxes of a row start, and what is written in front of the last one. */
        fun boxLeft(box: CalculusBox): Int = when (box) {
            CalculusBox.EXPRESSION -> signRight + PARENTHESIS_WIDTH + 1
            CalculusBox.VARIABLE -> when (template.kind) {
                CalculusKind.DERIVATIVE -> left + measureDisplayText("d") + 1
                CalculusKind.INTEGRAL -> right - letterWidth
                CalculusKind.SUMMATION -> left + 2
            }
            CalculusBox.VALUE -> signRight + 4 + letterWidth + measureDisplayText("=")
            CalculusBox.LOWER ->
                if (template.kind == CalculusKind.SUMMATION) left + 2 + letterWidth + measureDisplayText("=") else signRight
            CalculusBox.UPPER -> signRight
            CalculusBox.PRECISION -> signRight + measureDisplayText("${template.kind.precisionLabel}=")
        }
        fun boxRight(box: CalculusBox): Int = when {
            box == CalculusBox.VARIABLE -> boxLeft(box) + letterWidth
            box != CalculusBox.EXPRESSION -> right
            template.kind == CalculusKind.INTEGRAL -> right - letterWidth - measureDisplayText("d") - PARENTHESIS_WIDTH - 3
            else -> right - PARENTHESIS_WIDTH - 1
        }
        /** Top and bottom of a box's contents from its line. */
        fun extent(box: CalculusBox): Pair<Int, Int> {
            val text = template.text(box)
            useCalculusRoom(templateRoom(text, boxRight(box) - boxLeft(box)))
            val shown = if (box == template.selectedBox) withOpenFraction(text, template.fields[template.boxes.indexOf(box)].cursor) else text
            return mathExpressionTopOffset(shown) to mathExpressionBottomOffset(shown)
        }
        grids = !template.insidePiecewise
        val extents = rows.map { row ->
            val sizes = row.map(::extent)
            // d over dX is higher than a line of text.
            val derivative = template.kind == CalculusKind.DERIVATIVE && CalculusBox.EXPRESSION in row
            (sizes.minOf { it.first }.let { if (derivative) minOf(it, DERIVATIVE_TOP) else it }) to
                (sizes.maxOf { it.second }.let { if (derivative) maxOf(it, DERIVATIVE_BOTTOM) else it })
        }
        val heights = extents.map { (first, last) -> last - first + CALCULUS_ROW_GAP }
        val selected = rows.indexOfFirst { template.selectedBox in it }
        val available = bottom - rowsTop
        val firstRow = (0..selected).firstOrNull { heights.subList(it, selected + 1).sum() <= available } ?: selected

        CalculatorClip.push(guiGraphics, left - 1, rowsTop - 1, right + 2, bottom)
        var rowTop = rowsTop
        val lines = HashMap<Int, Int>()
        for (index in firstRow until rows.size) {
            if (index > selected && rowTop + heights[index] > bottom + CALCULUS_ROW_GAP) break
            val lineY = rowTop - extents[index].first + 1
            lines[index] = lineY
            rowTop += heights[index]
            rows[index].forEach { box ->
                renderCalculusLabel(guiGraphics, template, box, boxLeft(box), lineY, left, signRight, variable)
                if (box == CalculusBox.EXPRESSION) {
                    CalculusSigns.drawParentheses(
                        guiGraphics, boxLeft(box) - PARENTHESIS_WIDTH - 1, boxRight(box) + 1,
                        lineY + extents[index].first - 1, extents[index].second - extents[index].first + 2, DISPLAY_TEXT_COLOR
                    )
                }
                renderCalculusField(guiGraphics, template, box, boxLeft(box), boxRight(box), lineY, extent(box))
            }
        }
        if (template.kind == CalculusKind.INTEGRAL) {
            val limits = rows.indices.filter { it in lines && CalculusBox.PRECISION !in rows[it] }
            val signTop = lines.getValue(limits.first()) + extents[limits.first()].first
            val signBottom = lines.getValue(limits.last()) + extents[limits.last()].second
            CalculusSigns.drawIntegral(
                guiGraphics, left + (CALCULUS_SIGN_WIDTH - CalculusSigns.INTEGRAL_WIDTH) / 2 - 1, signTop, signBottom - signTop,
                DISPLAY_TEXT_COLOR
            )
        }
        CalculatorClip.pop(guiGraphics)
        calculusRoom = null
        grids = false
    }

    private fun templateTitle(template: BoxTemplateState): String =
        if (template is CalculusTemplateState) template.kind.title else "PIECEWISE"

    /** The signs and names written around the box at [boxLeft], which are not part of its text. */
    private fun renderCalculusLabel(
        guiGraphics: GuiGraphics,
        template: CalculusTemplateState,
        box: CalculusBox,
        boxLeft: Int,
        lineY: Int,
        left: Int,
        signRight: Int,
        variable: String
    ) {
        val capHeight = type.base.capHeight
        when (box) {
            CalculusBox.VARIABLE -> when (template.kind) {
                CalculusKind.DERIVATIVE -> {
                    val barY = lineY + capHeight / 2
                    drawDisplayText(guiGraphics, "d", left + (signRight - left - measureDisplayText("d")) / 2, barY - 1 - capHeight)
                    guiGraphics.fill(left, barY, signRight - 1, barY + 1, DISPLAY_TEXT_COLOR)
                    drawDisplayText(guiGraphics, "d", left, barY + 3)
                }
                CalculusKind.INTEGRAL -> drawDisplayText(guiGraphics, "d", boxLeft - measureDisplayText("d"), lineY)
                CalculusKind.SUMMATION -> Unit
            }
            CalculusBox.EXPRESSION -> if (template.kind == CalculusKind.SUMMATION) {
                val signWidth = LcdText.inkWidth("Σ", LcdFace.LARGE, typography)
                LcdText.draw(
                    guiGraphics, "Σ", left + (signRight - left - signWidth) / 2, lineY - 1, DISPLAY_TEXT_COLOR, LcdFace.LARGE, typography
                )
            }
            CalculusBox.VALUE -> {
                // The variable named in the first box appears here as well.
                guiGraphics.fill(signRight, lineY - 3, signRight + 1, lineY + capHeight + 1, DISPLAY_TEXT_COLOR)
                val equalsLeft = boxLeft - measureDisplayText("=")
                if (variable.isEmpty()) drawMissingBox(guiGraphics, signRight + 3, lineY)
                else drawDisplayText(guiGraphics, variable, signRight + 3, lineY)
                drawDisplayText(guiGraphics, "=", equalsLeft, lineY)
            }
            CalculusBox.LOWER -> if (template.kind == CalculusKind.SUMMATION) {
                drawDisplayText(guiGraphics, "=", boxLeft - measureDisplayText("="), lineY)
            }
            CalculusBox.UPPER -> Unit
            CalculusBox.PRECISION -> drawDisplayText(guiGraphics, "${template.kind.precisionLabel}=", signRight, lineY)
        }
    }

    private fun renderCalculusField(
        guiGraphics: GuiGraphics,
        template: CalculusTemplateState,
        box: CalculusBox,
        left: Int,
        right: Int,
        lineY: Int,
        extent: Pair<Int, Int>
    ) {
        // Under the bar of d/dX, one line lower than the rest of its row.
        val fieldY = if (box == CalculusBox.VARIABLE && template.kind == CalculusKind.DERIVATIVE) lineY + type.base.capHeight / 2 + 3 else lineY
        val field = template.fields[template.boxes.indexOf(box)]
        val selected = box == template.selectedBox
        if (field.text.isEmpty() && !(selected && state.fractionTemplate != null)) {
            drawDottedBox(
                guiGraphics, left - 1, fieldY - 1, left + LcdText.width("0", type.base, typography), fieldY + type.base.capHeight + 1
            )
        }
        useCalculusRoom(templateRoom(field.text, right - left))
        if (!selected) {
            drawMathExpression(guiGraphics, shortened(field.text, right - left), left, fieldY)
            return
        }
        if (box == CalculusBox.VARIABLE) {
            // The whole box is the cursor. It shows its letter, or the A of the ALPHA it turns on by itself.
            if (!entryCursorVisible()) return drawDisplayText(guiGraphics, field.text, left, fieldY)
            guiGraphics.fill(
                left - 1, fieldY - 1, left + LcdText.width("0", type.base, typography), fieldY + type.base.capHeight + 1, DISPLAY_TEXT_COLOR
            )
            drawDisplayText(guiGraphics, field.text.ifEmpty { "A" }, left, fieldY, DISPLAY_INVERTED_TEXT_COLOR)
            return
        }
        CalculatorClip.push(guiGraphics, left - 2, fieldY + minOf(extent.first, 0) - 2, right + 1, fieldY + extent.second + 2)
        renderEditedLine(guiGraphics, field.text, field.cursor, left, right, fieldY)
        CalculatorClip.pop(guiGraphics)
    }

    /** Left and right edge of the cursor in an open MathPrint fraction, from the left edge of the fraction. */
    private fun fractionCursor(template: FractionTemplateState): Pair<Int, Int> {
        val index = template.selectedFieldIndex
        val whole = template.mixedNumber && index == 0
        val slot = if (whole) wholeWidth(template) else openPartsWidth(template)
        val left = if (template.mixedNumber && !whole) wholeWidth(template) + 1 else 0
        return inTemplate(openPartType(whole), calculusRoom = null) {
            val shown = openPart(template, index)
            atCursor(shown.text, shown.cursor, left + partLeft(shown.text.ifEmpty { "□" }, slot)) { _, _, at, _ ->
                at to at + LcdText.inkWidth("0", type.base, typography)
            }
        }
    }

    private fun openPartType(whole: Boolean): LcdTypeScale =
        if (whole) LcdTypeScale(type.base, type.part, type.lineHeight, type.fractionBar, type.partGap, oneLine = true) else type.parts

    /** Box [index] of an open fraction as it is drawn, with its cursor. */
    private fun openPart(template: FractionTemplateState, index: Int): ExpressionEditingTokens.TextEdit {
        val field = ExpressionEditingTokens.TextEdit(listReferenceDisplayText(template.field(index)), template.cursor(index))
            .let { if (index == template.selectedFieldIndex) withCursorRoom(it) else it }
        val (text, cursor) = if (boxesPowers) PowerNotation.boxed(field) else field
        return ExpressionEditingTokens.TextEdit(partText(text), ClassicNotation.text(text, cursor).length)
    }

    /** Where [text] starts in a slot of [width] units whose middle it is in. */
    private fun partLeft(text: String, width: Int): Int =
        ((width - measureMathExpression(text) + LcdText.trailingGap(typography)) / 2).coerceAtLeast(0)

    private fun wholeWidth(template: FractionTemplateState): Int = inTemplate(openPartType(whole = true), calculusRoom = null) {
        measureMathExpression(openPart(template, 0).text.ifEmpty { "□" })
    }.coerceAtLeast(4) + 1

    /** The width of the bar. The cursor after the last letter of the wider part stands past it. */
    private fun openPartsWidth(template: FractionTemplateState): Int {
        val first = if (template.mixedNumber) 1 else 0
        return completedFractionWidth(template.field(first).ifEmpty { "□" }, template.field(first + 1).ifEmpty { "□" })
    }

    private fun openFractionWidth(template: FractionTemplateState): Int =
        maxOf((if (template.mixedNumber) wholeWidth(template) + 1 else 0) + openPartsWidth(template) + 1, fractionCursor(template).second)

    /** Draws the active fraction compactly at the insertion cursor without replacing the view. */
    private fun renderFractionTemplateEditor(guiGraphics: GuiGraphics, template: FractionTemplateState, left: Int, lineY: Int) {
        var fractionLeft = left
        fun field(index: Int, top: Int, width: Int, whole: Boolean = false) = inTemplate(openPartType(whole), calculusRoom = null) {
            val part = openPart(template, index)
            renderInlineTemplateField(guiGraphics, part, fractionLeft + partLeft(part.text.ifEmpty { "□" }, width), top, template.selectedFieldIndex == index)
        }
        if (template.mixedNumber) {
            field(0, lineY, wholeWidth(template), whole = true)
            fractionLeft += wholeWidth(template) + 1
        }
        val numerator = if (template.mixedNumber) 1 else 0
        val partsWidth = openPartsWidth(template)
        field(numerator, lineY + numeratorLine(template.field(numerator)), partsWidth)
        drawFractionBar(guiGraphics, fractionLeft, lineY, partsWidth)
        field(numerator + 1, lineY + denominatorLine(template.field(numerator + 1)), partsWidth)
    }

    /** One editable template field in its own type, with an inverted block cursor. */
    private fun renderInlineTemplateField(
        guiGraphics: GuiGraphics,
        part: ExpressionEditingTokens.TextEdit,
        left: Int,
        top: Int,
        selected: Boolean
    ) {
        drawMathExpression(guiGraphics, part.text.ifEmpty { "□" }, left, top)
        if (!selected || !entryCursorVisible()) return
        atCursor(part.text.ifEmpty { "□" }, part.cursor, left, top) { text, cursor, cursorLeft, lineY ->
            val bounds = editorCursorBounds(text, cursor, cursorLeft, lineY)
            guiGraphics.fill(
                bounds.left, bounds.topOffset, bounds.left + bounds.width, bounds.bottomOffset, MODE_SELECTION_COLOR
            )
            val letter = NegativeSign.drawn(text.getOrNull(cursor)?.toString().orEmpty())
            if (bounds.fullCell) LcdText.draw(guiGraphics, letter, cursorLeft, lineY, DISPLAY_INVERTED_TEXT_COLOR, bounds.face, typography)
        }
    }

    /** Draws linear text while replacing completed frac/mixed tokens with a compact stacked form. */
    private fun drawMathExpression(
        guiGraphics: GuiGraphics,
        text: String,
        left: Int,
        lineY: Int,
        continued: Boolean = false,
        /** How far what [text] continues reaches over the line. */
        baseTop: Int = 0
    ): Int {
        val displayText = lcdText(text)
        if (displayText != text) return drawMathExpression(guiGraphics, displayText, left, lineY, continued, baseTop)
        val token = firstToken(text, continued)
        if (token == null) {
            val displayText = oneLine(text)
            drawMathText(guiGraphics, displayText, left, lineY)
            return measureDisplayText(displayText)
        }

        var drawLeft = left
        val prefix = text.substring(0, token.start)
        val displayPrefix = oneLine(prefix)
        drawMathText(guiGraphics, displayPrefix, drawLeft, lineY)
        drawLeft += measureDisplayText(displayPrefix)

        drawLeft += when (token) {
            is MathDisplayToken.Power -> drawPower(guiGraphics, token.exponent, drawLeft, lineY + if (token.start == 0) baseTop else 0)
            is MathDisplayToken.Matrix -> drawGrid(guiGraphics, token, drawLeft, lineY)
            is MathDisplayToken.Parentheses -> drawTallParentheses(guiGraphics, token, drawLeft, lineY)
            is MathDisplayToken.Fraction -> if (token.numerator == OPEN_PART) {
                state.fractionTemplate?.let { renderFractionTemplateEditor(guiGraphics, it, drawLeft, lineY) }
                measureMathToken(token)
            } else {
                val wholeWidth = token.whole?.let { measureDisplayText(it) + 1 } ?: 0
                token.whole?.let { drawMathText(guiGraphics, it, drawLeft, lineY) }
                val fractionWidth =
                    completedFractionWidth(token.numerator, token.denominator)
                drawCompletedFraction(
                    guiGraphics,
                    token.numerator,
                    token.denominator,
                    drawLeft + wholeWidth,
                    lineY,
                    fractionWidth
                )
                wholeWidth + fractionWidth + 1
            }
            is MathDisplayToken.Root ->
                drawRoot(guiGraphics, token, drawLeft, lineY)
            is MathDisplayToken.Combinatoric ->
                drawCombinatoric(guiGraphics, token, drawLeft, lineY)
            is MathDisplayToken.Piecewise ->
                drawPiecewise(guiGraphics, token, drawLeft, lineY)
            is MathDisplayToken.Calculus ->
                drawCalculus(guiGraphics, token, drawLeft, lineY)
        }

        val suffix = text.substring(token.endExclusive)
        drawLeft += drawMathExpression(guiGraphics, suffix, drawLeft, lineY, continued = true, baseTop(token))
        return drawLeft - left
    }

    private fun measureMathExpression(text: String, continued: Boolean = false): Int {
        val displayText = lcdText(text)
        if (displayText != text) return measureMathExpression(displayText, continued)
        val token =
            firstToken(text, continued)
                ?: return measureDisplayText(oneLine(text))
        return measureDisplayText(oneLine(text.substring(0, token.start))) +
            measureMathToken(token) +
            measureMathExpression(text.substring(token.endExclusive), continued = true)
    }

    /** Returns the highest ascent (negative offset from the row top) of any nonlinear token. */
    private fun mathExpressionTopOffset(text: String, baseTop: Int = 0): Int {
        val displayText = lcdText(text)
        if (displayText != text) return mathExpressionTopOffset(displayText, baseTop)
        val token = firstToken(text) ?: return 0
        val tokenTopOffset = when (token) {
            is MathDisplayToken.Power -> powerTop(token.exponent) + if (token.start == 0) baseTop else 0
            is MathDisplayToken.Matrix, is MathDisplayToken.Parentheses -> baseTop(token)
            is MathDisplayToken.Fraction -> numeratorTop(token)
            is MathDisplayToken.Root -> minOf(type.rootIndexTop - partRise(token.index.orEmpty()), -1)
            is MathDisplayToken.Combinatoric -> minOf(0, type.operandTop - maxOf(partRise(token.leftOperand), partRise(token.rightOperand)))
            is MathDisplayToken.Piecewise -> piecewiseLayout(token)?.let(::piecewiseTop) ?: 0
            is MathDisplayToken.Calculus -> calculusLayout(token)?.top ?: calculusAsText(token) { mathExpressionTopOffset(it) }
        }
        return minOf(
            tokenTopOffset,
            mathExpressionTopOffset(text.substring(0, token.start)),
            mathExpressionTopOffset(text.substring(token.endExclusive), baseTop(token))
        ).let { minOf(it, nestedTopOffset(token)) }
    }

    /** Lowest row (exclusive, from the row top) drawn by any nonlinear token in an expression. */
    private fun mathExpressionBottomOffset(text: String): Int {
        val displayText = lcdText(text)
        if (displayText != text) return mathExpressionBottomOffset(displayText)
        val token = firstToken(text) ?: return type.base.capHeight
        val tokenBottom = when (token) {
            is MathDisplayToken.Power -> type.base.capHeight
            is MathDisplayToken.Matrix -> gridLayout(token.rows).let { it.top + it.height }
            is MathDisplayToken.Parentheses -> mathExpressionBottomOffset(token.content)
            is MathDisplayToken.Fraction -> fractionBottom(token)
            is MathDisplayToken.Root -> mathExpressionBottomOffset(token.radicand)
            is MathDisplayToken.Combinatoric -> type.operandTop + type.part.capHeight
            is MathDisplayToken.Piecewise ->
                piecewiseLayout(token)?.let { piecewiseTop(it) + it.height - 1 } ?: type.base.capHeight
            is MathDisplayToken.Calculus ->
                calculusLayout(token)?.bottom ?: calculusAsText(token) { mathExpressionBottomOffset(it) }
        }
        return maxOf(tokenBottom, mathExpressionBottomOffset(text.substring(token.endExclusive)))
    }

    /** The boxes of the open fraction, or the parts of a finished one. */
    private fun partsOf(token: MathDisplayToken.Fraction): Pair<String, String> {
        val template = state.fractionTemplate?.takeIf { token.numerator == OPEN_PART } ?: return token.numerator to token.denominator
        val first = if (template.mixedNumber) 1 else 0
        return template.field(first) to template.field(first + 1)
    }

    private fun numeratorTop(token: MathDisplayToken.Fraction): Int =
        partsOf(token).first.let { numeratorLine(it) - partRise(partText(it)) }

    /** The line of a numerator, high enough for a matrix in it to stay over the bar. */
    private fun numeratorLine(numerator: String): Int = type.numeratorTop + type.part.capHeight - partBottom(numerator)

    private fun partBottom(part: String): Int = inPart { mathExpressionBottomOffset(partText(part)) }

    /** The line of a denominator, low enough for its exponents to stay under the bar. */
    private fun denominatorLine(denominator: String): Int = type.denominatorTop + partRise(partText(denominator))

    private fun fractionBottom(token: MathDisplayToken.Fraction): Int = denominatorLine(partsOf(token).second) + partBottom(partsOf(token).second)

    private fun nestedTopOffset(token: MathDisplayToken): Int =
        if (token is MathDisplayToken.Root) vinculumTop(token.radicand) else 0

    /** Highlights the full visual height of a selected history expression, not just its baseline. */
    private fun renderHistoryHighlight(
        guiGraphics: GuiGraphics,
        expression: String,
        left: Int,
        right: Int,
        lineY: Int
    ) {
        guiGraphics.fill(
            left,
            lineY + mathExpressionTopOffset(expression) - 1,
            right,
            lineY + maxOf(mathExpressionBottomOffset(expression), type.base.capHeight) + 1,
            DISPLAY_HIGHLIGHT_COLOR
        )
    }

    /**
     * Where the cursor is drawn. The number before an nPr or nCr sign is lowered because of the text
     * after the cursor, so that part cannot be measured from the prefix alone.
     */
    private fun measureMathCursor(text: String, cursor: Int): Int {
        if (ScreenSettingsMemory.classic) return measureDisplayText(ClassicNotation.text(listReferenceDisplayText(text), cursor))
        val operandStart = MathDisplayTokens.countingLeftOperandAt(text, cursor, calculusRoom != null)
            ?: return measureMathCursorPrefix(text.substring(0, cursor))
        return measureMathCursorPrefix(text.substring(0, operandStart)) +
            partWidth(text.substring(operandStart, cursor))
    }

    /** Maps a raw editor prefix to the matching position inside nonlinear notation. */
    private fun measureMathCursorPrefix(text: String, continued: Boolean = false): Int {
        val displayText = listReferenceDisplayText(text)
        if (displayText != text) return measureMathCursorPrefix(displayText, continued)
        val token =
            firstToken(text, continued)
                ?: return measureDisplayText(oneLine(text))
        val prefixWidth =
            measureDisplayText(oneLine(text.substring(0, token.start)))
        val tokenWidth = when (token) {
            is MathDisplayToken.Combinatoric ->
                if (!token.complete && !token.rightOperandEntered) {
                    partWidth(token.leftOperand)
                } else if (!token.complete) {
                    combinatoricOperandWidth(token.leftOperand, token.leftMissing) +
                        COMBINATORIC_OPERATOR_GAP +
                        measureDisplayText(token.operator.toString()) +
                        partWidth(token.rightOperand)
                } else {
                    measureMathToken(token)
                }
            is MathDisplayToken.Root ->
                if (!token.complete) measureIncompleteRootCursor(token)
                else measureMathToken(token)
            is MathDisplayToken.Fraction, is MathDisplayToken.Piecewise, is MathDisplayToken.Calculus, is MathDisplayToken.Power,
            is MathDisplayToken.Matrix, is MathDisplayToken.Parentheses -> measureMathToken(token)
        }
        return prefixWidth + tokenWidth +
            measureMathCursorPrefix(text.substring(token.endExclusive), continued = true)
    }

    private fun oneLine(text: String): String =
        numberedFunctions(text).let { if (ScreenSettingsMemory.classic) ClassicNotation.text(it) else it }

    /** `Y1` of old files as `Y₁`, which is as long. */
    private fun numberedFunctions(text: String): String =
        Y_FUNCTION_TOKEN_PATTERN.replace(text) { match -> CalculatorYFunction.numbered(match.groupValues[1].toInt()).storage }

    private fun measureMathToken(token: MathDisplayToken): Int = when (token) {
        is MathDisplayToken.Power -> powerWidth(token.exponent)
        is MathDisplayToken.Matrix -> gridLayout(token.rows).width
        is MathDisplayToken.Parentheses -> measureDisplayText("(") + measureMathExpression(token.content) + measureDisplayText(")")
        is MathDisplayToken.Fraction -> if (token.numerator == OPEN_PART) state.fractionTemplate?.let(::openFractionWidth) ?: 0 else
            (token.whole?.let(::measureDisplayText) ?: 0) +
                (if (token.whole == null) 0 else 1) +
                completedFractionWidth(token.numerator, token.denominator) +
                1
        is MathDisplayToken.Root -> measureRoot(token)
        is MathDisplayToken.Combinatoric -> measureCombinatoric(token)
        is MathDisplayToken.Piecewise -> measurePiecewise(token)
        is MathDisplayToken.Calculus ->
            calculusLayout(token)?.width ?: calculusAsText(token) { measureMathExpression(it) }
    }

    private fun drawRoot(
        guiGraphics: GuiGraphics,
        root: MathDisplayToken.Root,
        left: Int,
        lineY: Int
    ): Int {
        val index = root.index.orEmpty()
        val indexWidth = rootIndexWidth(root)
        val indexTop = lineY + type.rootIndexTop
        if (index.isNotEmpty()) {
            drawPart(guiGraphics, index, left, indexTop)
        }
        if (root.fieldOrder != RootFieldOrder.RADICAND_ONLY && index.isEmpty()) {
            drawDottedBox(
                guiGraphics,
                left - 1,
                indexTop - 1,
                left + indexWidth,
                indexTop + type.part.capHeight + 1
            )
        }

        // The radical glyph's top row starts the vinculum one unit above the radicand.
        // Clean TTF's radical naturally ascends above cap top, so draw it at lineY to meet the bar flush.
        val radicalLeft = left + indexWidth
        val radicalDrawY = if (typography == CalculatorTypography.CLEAN) lineY else lineY - 1
        drawDisplayText(guiGraphics, "√", radicalLeft, radicalDrawY)
        val radicalWidth = radicalWidth()
        val radicandLeft = radicalLeft + radicalWidth + ROOT_CONTENT_GAP
        val radicandWidth = measureMathExpression(root.radicand).coerceAtLeast(emptyRadicandWidth())
        drawMathExpression(guiGraphics, root.radicand, radicandLeft, lineY)
        val vinculumY = lineY + vinculumTop(root.radicand)
        val vinculumStart = radicalLeft + radicalWidth - if (typography == CalculatorTypography.CLEAN) 1 else 2
        // The sign reaches up to a bar that notation under it has raised.
        guiGraphics.fill(vinculumStart, vinculumY, vinculumStart + 1, lineY, DISPLAY_TEXT_COLOR)
        guiGraphics.fill(
            vinculumStart,
            vinculumY,
            radicandLeft + radicandWidth,
            vinculumY + 1,
            DISPLAY_TEXT_COLOR
        )
        return indexWidth + radicalWidth + ROOT_CONTENT_GAP + radicandWidth
    }

    /** The bar is over the radicand, with a blank row above the small letters of an exponent. */
    private fun vinculumTop(radicand: String): Int = mathExpressionTopOffset(radicand) - if (raisesIn(radicand)) 2 else 1

    private fun radicalWidth(): Int = LcdText.width("√", type.base, typography)

    private fun emptyRadicandWidth(): Int = LcdText.width("0", type.base, typography)

    private fun measureRoot(root: MathDisplayToken.Root): Int =
        rootIndexWidth(root) + radicalWidth() + ROOT_CONTENT_GAP +
            measureMathExpression(root.radicand).coerceAtLeast(emptyRadicandWidth())

    private fun rootIndexWidth(root: MathDisplayToken.Root): Int =
        root.index.orEmpty().takeIf(String::isNotEmpty)
            ?.let(::partWidth)
            ?: if (root.fieldOrder != RootFieldOrder.RADICAND_ONLY) {
                LcdText.width("0", type.part, typography)
            } else {
                0
            }

    private fun measureIncompleteRootCursor(root: MathDisplayToken.Root): Int {
        val indexCursor = partWidth(root.index.orEmpty())
        val radicandCursor =
            rootIndexWidth(root) + radicalWidth() + ROOT_CONTENT_GAP +
                measureMathExpression(root.radicand)
        return when (root.fieldOrder) {
            RootFieldOrder.INDEX_THEN_RADICAND ->
                if (root.secondFieldEntered) radicandCursor else indexCursor
            RootFieldOrder.RADICAND_THEN_INDEX ->
                if (root.secondFieldEntered) indexCursor else radicandCursor
            RootFieldOrder.RADICAND_ONLY -> radicandCursor
        }
    }

    private fun drawCombinatoric(
        guiGraphics: GuiGraphics,
        token: MathDisplayToken.Combinatoric,
        left: Int,
        lineY: Int
    ): Int {
        val operandTop = lineY + type.operandTop
        val leftWidth = combinatoricOperandWidth(token.leftOperand, token.leftMissing)
        drawPart(guiGraphics, token.leftOperand, left, operandTop)
        if (token.leftMissing) {
            drawDottedBox(guiGraphics, left - 1, operandTop - 1, left + leftWidth, operandTop + type.part.capHeight + 1)
        }
        val operatorLeft = left + leftWidth + COMBINATORIC_OPERATOR_GAP
        val operator = token.operator.toString()
        drawDisplayText(guiGraphics, operator, operatorLeft, lineY)
        val operatorWidth = measureDisplayText(operator)
        drawPart(guiGraphics, token.rightOperand, operatorLeft + operatorWidth, operandTop)
        if (token.rightMissing) {
            val rightLeft = operatorLeft + operatorWidth
            drawDottedBox(
                guiGraphics,
                rightLeft - 1,
                operandTop - 1,
                rightLeft + combinatoricOperandWidth(token.rightOperand, missing = true),
                operandTop + type.part.capHeight + 1
            )
        }
        return measureCombinatoric(token)
    }

    private fun measureCombinatoric(token: MathDisplayToken.Combinatoric): Int =
        combinatoricOperandWidth(token.leftOperand, token.leftMissing) +
            COMBINATORIC_OPERATOR_GAP +
            measureDisplayText(token.operator.toString()) +
            combinatoricOperandWidth(token.rightOperand, token.rightMissing)

    private fun combinatoricOperandWidth(text: String, missing: Boolean): Int =
        if (text.isEmpty() && !missing) 0
        else partWidth(text)
            .coerceAtLeast(LcdText.width("0", type.part, typography))

    private fun drawDottedBox(
        guiGraphics: GuiGraphics,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int
    ) {
        for (dotX in left until right step 2) {
            guiGraphics.fill(dotX, top, dotX + 1, top + 1, DISPLAY_HIGHLIGHT_COLOR)
            guiGraphics.fill(dotX, bottom - 1, dotX + 1, bottom, DISPLAY_HIGHLIGHT_COLOR)
        }
        for (dotY in top + 1 until bottom - 1 step 2) {
            guiGraphics.fill(left, dotY, left + 1, dotY + 1, DISPLAY_HIGHLIGHT_COLOR)
            guiGraphics.fill(right - 1, dotY, right, dotY + 1, DISPLAY_HIGHLIGHT_COLOR)
        }
    }

    private fun drawCompletedFraction(
        guiGraphics: GuiGraphics,
        numerator: String,
        denominator: String,
        left: Int,
        lineY: Int,
        width: Int
    ) {
        val (upper, lower) = partText(numerator) to partText(denominator)
        drawPart(guiGraphics, upper, left + ((width - partWidth(upper) + 1) / 2).coerceAtLeast(0), lineY + numeratorLine(numerator))
        drawFractionBar(guiGraphics, left, lineY, width)
        drawPart(guiGraphics, lower, left + ((width - partWidth(lower) + 1) / 2).coerceAtLeast(0), lineY + denominatorLine(denominator))
    }

    private fun drawFractionBar(
        guiGraphics: GuiGraphics,
        left: Int,
        lineY: Int,
        fieldWidth: Int
    ) {
        val barY = lineY + type.fractionBar
        guiGraphics.fill(left, barY, left + fieldWidth, barY + 1, DISPLAY_TEXT_COLOR)
    }

    /** Bar width: the wider part plus one unit of overhang on each side. */
    private fun completedFractionWidth(numerator: String, denominator: String): Int =
        maxOf(partWidth(partText(numerator)), partWidth(partText(denominator))).coerceAtLeast(3) + 1

    /** A part of a fraction, which is on one line but for its exponents: `√(` for a root and `(1/2)` for a fraction in it. */
    private fun partText(text: String): String = ClassicNotation.text(numberedFunctions(lcdText(text)))

    private fun mathResultText(result: String): String = NegativeSign.markedAnswer(CalculatorFractionDisplay.entryText(result))

    /** Raw `@NAME` list references render with a readable L prefix beside their list name. */
    private fun listReferenceDisplayText(text: String): String =
        text.replace(CalculatorListMemory.NAME_MARK, 'L')

    private fun measureDisplayText(text: String): Int = LcdText.width(text, type.base, typography)

    /** Keeps tall fraction, root, and combinatoric notation out of the mode-indicator strip. */
    private fun editorDisplayTop(scaleY: Float): Int =
        (y + (DISPLAY_TOP + DISPLAY_PADDING + STRUCTURED_SYMBOL_TOP_INSET) * scaleY).toInt()

    /**
     * Block cursor over the glyph cell; insert mode uses an underline below it. While 2nd or Alpha
     * is pending the block shows TI's ↑ / A marker; this is the only in-display modifier cue.
     */
    private fun renderEditorCursor(
        guiGraphics: GuiGraphics,
        cursorBounds: EditorCursorBounds,
        lineY: Int,
        color: Int
    ) {
        val top =
            if (state.insertMode) lineY + cursorBounds.bottomOffset
            else lineY + cursorBounds.topOffset
        val bottom = if (state.insertMode) top + 1 else lineY + cursorBounds.bottomOffset
        guiGraphics.fill(
            cursorBounds.left,
            top,
            cursorBounds.left + cursorBounds.width,
            bottom,
            color
        )
        val marker = when {
            state.modifier == ModifierLayer.SECOND -> "↑"
            state.modifier == ModifierLayer.ALPHA || state.alphaLocked -> "A"
            else -> return
        }
        if (state.insertMode || !cursorBounds.fullCell) return
        LcdText.draw(guiGraphics, marker, cursorBounds.left, top, DISPLAY_INVERTED_TEXT_COLOR, cursorBounds.face, typography)
    }

    /**
     * A structured fraction is entered with Right rather than selected as one oversized glyph.
     * Its leading cursor therefore sits just before the stacked symbol.
     */
    private fun editorCursorBounds(
        text: String,
        cursorPosition: Int,
        measuredLeft: Int,
        line: Int = 0
    ): EditorCursorBounds {
        val field = cursorField(text, cursorPosition)
        val fieldTop = fieldTop(field)
        fun bounds(left: Int, width: Int, top: Int, bottom: Int, face: LcdFace = type.base, fullCell: Boolean = false) =
            EditorCursorBounds(left, width, line + top, line + bottom, fullCell, face)
        val power = if (boxesPowers) MathDisplayTokens.powerAt(text, cursorPosition) else null
        if (power != null) return inTemplate(if (field == null) type else type.parts, calculusRoom) {
            val base = (if (showsGrids) MathDisplayTokens.gridEndingAt(text, cursorPosition)?.let(::baseTop) else null) ?: 0
            val top = fieldTop + base + powerTop(power.exponent)
            // What is typed before a box goes in there; it takes the place of a sign such as `²`.
            if (text[cursorPosition] == '^') bounds(measuredLeft - 1, 1, top, fieldTop + type.base.capHeight)
            else bounds(measuredLeft, powerWidth(power.exponent) - LcdText.trailingGap(typography), top, fieldTop + base + POWER_BOTTOM, type.power.base)
        }
        if (showsGrids) MatrixNotation.gridAt(text, cursorPosition)?.let {
            val grid = text.substring(cursorPosition, it.endExclusive)
            return bounds(measuredLeft - 1, 1, mathExpressionTopOffset(grid), mathExpressionBottomOffset(grid))
        }
        val template = PiecewiseNotation.startingAt(text, cursorPosition)
            ?: CalculusNotation.startingAt(text, cursorPosition)?.takeIf { calculusRoom != null }
        if (template != null) {
            return bounds(measuredLeft - 1, 1, mathExpressionTopOffset(template), mathExpressionBottomOffset(template))
        }
        if (!ScreenSettingsMemory.classic) {
            ExpressionEditingTokens.templateStartingAt(text, cursorPosition, calculus = false)?.let {
                return bounds(measuredLeft - 2, 1, mathExpressionTopOffset(it), mathExpressionBottomOffset(it))
            }
        }
        val trailingGap = LcdText.trailingGap(typography)
        val cursorText = text.getOrNull(cursorPosition)
            ?.takeUnless { it == ',' || it == ')' || CalculatorSymbol.countingOperator(it) != null }
            ?.toString()
            ?: "0"
        if (field != null) {
            val width = (LcdText.width(cursorText, type.part, typography) - trailingGap).coerceAtLeast(1)
            return bounds(measuredLeft, width, fieldTop, fieldTop + type.part.capHeight)
        }
        // Over the name of a whole command the block stays a letter wide.
        val glyph = text.getOrNull(cursorPosition)?.toString()?.takeIf { CalculatorTokens.readable(it).length <= 3 } ?: "0"
        val zero = LcdText.width("0", type.base, typography)
        val glyphWidth = LcdText.width(glyph, type.base, typography)
        return bounds(
            measuredLeft, (if (type.oneLine) glyphWidth else maxOf(zero, glyphWidth)) - trailingGap, 0, type.base.capHeight, fullCell = true
        )
    }

    /** Inverts a chosen Mode option while leaving its category and other options untouched. */
    private fun renderModeSelection(
        guiGraphics: GuiGraphics,
        rowText: String,
        optionText: String,
        optionStart: Int,
        optionEnd: Int,
        left: Int,
        lineY: Int,
        blink: Boolean
    ) {
        if (blink && !blinkVisible()) return

        val cursorLeft = left + measureDisplayText(rowText.substring(0, optionStart))
        val cursorRight = left + measureDisplayText(rowText.substring(0, optionEnd))
        val trailingGap = LcdText.trailingGap(typography)
        guiGraphics.fill(
            cursorLeft - MODE_SELECTION_PADDING,
            lineY - 1,
            maxOf(cursorLeft + 2, cursorRight + MODE_SELECTION_PADDING - trailingGap),
            lineY + type.base.capHeight + 1,
            DISPLAY_TEXT_COLOR
        )
        drawDisplayText(guiGraphics, optionText, cursorLeft, lineY, DISPLAY_INVERTED_TEXT_COLOR)
    }

    /** The same for marked text, with the sign of a number shorter and higher than a subtraction. */
    private fun drawMathText(guiGraphics: GuiGraphics, text: String, x: Int, y: Int, color: Int = DISPLAY_TEXT_COLOR) =
        drawDisplayText(guiGraphics, NegativeSign.drawn(text), x, y, color)

    /** Draws full-size LCD text in the active view's base face. */
    private fun drawDisplayText(
        guiGraphics: GuiGraphics,
        text: String,
        x: Int,
        y: Int,
        color: Int = DISPLAY_TEXT_COLOR
    ) {
        drawLetters(guiGraphics, text, x, y, color, type.base)
    }

    private fun drawLetters(guiGraphics: GuiGraphics, text: String, x: Int, y: Int, color: Int, face: LcdFace) {
        val place = wholeLetters ?: return LcdText.draw(guiGraphics, text, x, y, color, face, typography)
        fun widthOf(letters: Int) = LcdText.width(text.take(letters), face, typography)
        /** How many letters from the start [holds] is true for. */
        fun lettersWhile(holds: (Int) -> Boolean): Int {
            var low = 0
            var high = text.length
            while (low < high) {
                val middle = (low + high + 1) / 2
                if (holds(middle)) low = middle else high = middle - 1
            }
            return low
        }
        val before = lettersWhile { x + widthOf(it) <= place.first }
        val first = if (x + widthOf(before) < place.first) before + 1 else before
        val end = lettersWhile { x + widthOf(it) - LcdText.trailingGap(typography) <= place.last }
        if (first < end) LcdText.draw(guiGraphics, text.substring(first, end), x + widthOf(first), y, color, face, typography)
    }

    private fun drawDisplayText(
        guiGraphics: GuiGraphics,
        text: String,
        x: Int,
        y: Float,
        color: Int = DISPLAY_TEXT_COLOR
    ) {
        drawDisplayText(guiGraphics, text, x, y.roundToInt(), color)
    }
}
