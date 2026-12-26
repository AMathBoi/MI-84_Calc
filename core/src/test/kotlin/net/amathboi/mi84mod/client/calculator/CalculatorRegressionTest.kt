package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Collections
import kotlin.math.abs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue
import net.amathboi.mi84mod.client.calculator.controller.CalculatorController
import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.amathboi.mi84mod.client.calculator.controller.InventoryToggleResult
import net.amathboi.mi84mod.client.calculator.controller.DispatchResult
import net.amathboi.mi84mod.client.calculator.controller.GraphCalcController
import net.amathboi.mi84mod.client.calculator.controller.TableViewController
import net.amathboi.mi84mod.client.calculator.controller.TraceController
import net.amathboi.mi84mod.client.calculator.ui.YEqualsColumn
import net.amathboi.mi84mod.client.calculator.ui.TableViewState
import net.amathboi.mi84mod.client.calculator.ui.TraceState
import net.amathboi.mi84mod.client.calculator.ui.FunctionLookState
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.CalculatorInputEvent
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyBindings
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyboardAction
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyboardAdapter
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer
import net.amathboi.mi84mod.client.calculator.ui.BoxTemplateState
import net.amathboi.mi84mod.client.calculator.ui.CalculusTemplateState
import net.amathboi.mi84mod.client.calculator.ui.TemplatePlace
import net.amathboi.mi84mod.client.calculator.ui.CalculatorBindingLabels
import net.amathboi.mi84mod.client.calculator.ui.CalculatorCatalog
import net.amathboi.mi84mod.client.calculator.ui.CalculatorAutoRule
import net.amathboi.mi84mod.client.calculator.ui.CalculatorBadgeCorner
import net.amathboi.mi84mod.client.calculator.ui.CalculatorClickSound
import net.amathboi.mi84mod.client.calculator.ui.CalculatorColorway
import net.amathboi.mi84mod.client.calculator.ui.CalculatorDock
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFocusTarget
import net.amathboi.mi84mod.client.calculator.ui.CalculatorNarration
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationPreference
import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiPreferences
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiPreferencesCodec
import net.amathboi.mi84mod.client.calculator.controller.TraceTableController
import net.amathboi.mi84mod.client.calculator.ui.LcdArea
import net.amathboi.mi84mod.client.calculator.ui.ScreenMode
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.DecodedUiPreferences
import net.amathboi.mi84mod.client.calculator.ui.PointerReleaseOwnership
import net.amathboi.mi84mod.client.calculator.ui.CatalogAction
import net.amathboi.mi84mod.client.calculator.ui.CatalogNeed
import net.amathboi.mi84mod.client.calculator.ui.CatalogOrigin
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuAction
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuDefinitions
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuId
import net.amathboi.mi84mod.client.calculator.ui.EntryNotice
import net.amathboi.mi84mod.client.calculator.ui.FieldRows
import net.amathboi.mi84mod.client.calculator.ui.FractionTemplateState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuAction
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuDefinitions
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuTab
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorOption
import net.amathboi.mi84mod.client.calculator.ui.LinePan
import net.amathboi.mi84mod.client.calculator.ui.MatrixEditorPart
import net.amathboi.mi84mod.client.calculator.ui.MatrixResultCell
import net.amathboi.mi84mod.client.calculator.ui.LcdPlotInk
import net.amathboi.mi84mod.client.calculator.ui.PieceCountState
import net.amathboi.mi84mod.client.calculator.ui.PiecewiseTemplateState
import net.amathboi.mi84mod.client.calculator.ui.SidecarInput
import net.amathboi.mi84mod.client.compat.InvMoveModule
import net.amathboi.mi84mod.client.calculator.ui.SolverScreen
import net.amathboi.mi84mod.client.calculator.ui.StatPlotScreen

class CalculatorRegressionTest {
    @BeforeTest
    fun resetCalculatorState() {
        resetDisplayMemory()
        resetVariableMemory()
        resetModeMemory()
        resetFormatMemory()
        resetStatPlotMemory()
        resetGraphType()
        resetYEqualsMemory()
        WindowSettingsMemory.restore(DEFAULT_WINDOW)
        setField(WindowSettingsMemory, "selectedIndex", 0)
        TableSettingsMemory.restore("0", "1", TableEntryMode.AUTO, TableEntryMode.AUTO)
        setField(TableSettingsMemory, "selectedIndex", 0)
        setField(ZoomMemory, "storedWindow", null)
        setField(ZoomMemory, "previousWindow", null)
        SolverMemory.sides.indices.forEach { side -> SolverMemory.edit(side, ExpressionField::clear) }
        setField(CalculatorRandomMemory, "state", NEW_RANDOM_STATE)
        resetMatrixMemory()
    }

    @AfterTest
    fun removeSavedTestState() {
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_display_memory.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_mode_settings.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_format_settings.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_numeric_solver.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_random.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_matrices.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_stat_plot_settings.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_window_settings.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_table_settings.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_y_equals_memory.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_function_settings.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_scalar_variables.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_zoom_memory.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve("atomic-test.txt"))
        Files.deleteIfExists(TEST_CONFIG.resolve(CalculatorUiPreferenceStore.FILE_NAME))
    }

    @Test
    fun rejectsPowerResultsThatWouldBeUnreasonablyLarge() {
        enter("9^1000000")
        assertEquals("ERROR: OVERFLOW", submitEntry())
    }

    @Test
    fun preservesSmallDivisionResultsAndDisplaysThemScientifically() {
        enter("1/100000000000")
        CalculatorDisplayMemory.submit()

        val result = CalculatorDisplayMemory.allSubmitted().last()
        assertEquals("1E-11", result.result)
        assertEquals(0, result.rawResult!!.compareTo(BigDecimal("0.00000000001")))
    }

    @Test
    fun preservesSmallComplexComponentsAndDisplaysThemScientifically() {
        selectRectangularComplexMode()
        enter("(-1)^0.5")
        CalculatorDisplayMemory.submit()
        enter("Ans/10000000000000")
        CalculatorDisplayMemory.submit()

        val result = CalculatorDisplayMemory.allSubmitted().last()
        assertEquals("1E-13i", result.result)
        assertEquals(1.0e-13, result.rawImaginaryResult!!.toDouble(), 1.0e-28)
    }

    @Test
    fun complexDivisionRemainsStableAcrossExtremeFiniteMagnitudes() {
        selectRectangularComplexMode()
        listOf("1EE200i/(1EE200i)", "1EE-200i/(1EE-200i)").forEach { expression ->
            submitRaw(expression)
            val result = CalculatorDisplayMemory.allSubmitted().last()
            assertEquals("1+0i", result.result, expression)
            assertEquals(0, result.rawResult!!.compareTo(BigDecimal.ONE))
        }
    }

    @Test
    fun exponentiationBindsMoreTightlyThanUnaryMinus() {
        enter("-2^2")
        CalculatorDisplayMemory.submit()
        enter("(-2)^2")
        CalculatorDisplayMemory.submit()

        assertEquals("-4", CalculatorDisplayMemory.allSubmitted()[0].result)
        assertEquals("4", CalculatorDisplayMemory.allSubmitted()[1].result)
    }

    @Test
    fun rejectsWindowBoundsThatCannotBeStoredSafely() {
        assertTrue(
            WindowSettingsMemory.setGraphWindow("-10", "10", "1", "-10", "10", "1")
        )
        val validWindow = WindowSettingsMemory.snapshot()

        assertFalse(
            WindowSettingsMemory.setGraphWindow(
                "-0.000000000000001",
                "0.000000000000001",
                "1",
                "-10",
                "10",
                "1"
            )
        )
        assertFalse(
            WindowSettingsMemory.setGraphWindow("-10000000000000", "10", "1", "-10", "10", "1")
        )
        assertEquals(validWindow, WindowSettingsMemory.snapshot())
    }

    @Test
    fun xResolutionRequiresAnExactTi84ValueFromOneThroughEight() {
        listOf("0", "0.5", "1.5", "9").forEach { xResolution ->
            assertFalse(
                WindowSettingsMemory.setGraphWindow(
                    "-10", "10", "1", "-10", "10", "1", xResolution
                ),
                xResolution
            )
        }

        assertTrue(
            WindowSettingsMemory.setGraphWindow("-10", "10", "1", "-10", "10", "1", "2+2")
        )
        assertEquals(4, CalculatorController().readGraphWindow()!!.xResolution)
        assertTrue(
            WindowSettingsMemory.setGraphWindow("-10", "10", "1", "-10", "10", "1", "8")
        )
        assertEquals(8, CalculatorController().readGraphWindow()!!.xResolution)

        WindowSettingsMemory.restore(DEFAULT_WINDOW.toMutableList().also { it[6] = "2.5" })
        assertEquals(null, CalculatorController().readGraphWindow())
    }

    @Test
    fun secondWindowOpensTableSetupAndConsumesTheModifier() {
        val controller = CalculatorController()

        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        val result = controller.dispatch(CalculatorInputEvent(CalculatorKey.WINDOW))

        assertIs<DispatchResult.Handled>(result)
        assertEquals(CalculatorView.TABLE_SETUP, controller.state.view)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)
    }

    @Test
    fun tableSetupEditsValuesAndSelectsAutoOrAskByRow() {
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.WINDOW)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        // The sign is typed before its number, as in every field. It no longer changes a finished one.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.NEGATIVE))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        assertEquals("-2", TableSettingsMemory.tblStart())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_5))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIVIDE))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        assertEquals("5/2", TableSettingsMemory.deltaTbl())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals(TableEntryMode.ASK, TableSettingsMemory.independentMode())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        assertEquals(TableEntryMode.AUTO, TableSettingsMemory.independentMode())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals(TableEntryMode.ASK, TableSettingsMemory.dependentMode())
    }

    @Test
    fun tableSetupPersistsAllFourSettings() {
        TableSettingsMemory.restore("-3", "0.5", TableEntryMode.ASK, TableEntryMode.AUTO)

        assertEquals(
            listOf("TblStart\t-3", "ΔTbl\t0.5", "Indpnt\tAsk", "Depend\tAuto"),
            Files.readAllLines(TEST_CONFIG.resolve("mi84_calc_table_settings.txt"))
        )
    }

    @Test
    fun secondGraphOpensTableAndConsumesTheModifier() {
        val controller = CalculatorController()

        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        val result = controller.dispatch(CalculatorInputEvent(CalculatorKey.GRAPH))

        assertIs<DispatchResult.Handled>(result)
        assertEquals(CalculatorView.TABLE, controller.state.view)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)
    }

    @Test
    fun tableShowsXAloneAndSelectsNoHeaderWhenNoFunctionIsUsed() {
        YEqualsMemory.setEquation(1, "X")
        YEqualsMemory.switch(FunctionSwitch(null, on = false))
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.GRAPH)
        val table = controller.state.table!!

        assertEquals(listOf<Int?>(null), TableViewController.columns())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.UP))
        assertEquals(0, table.selectedColumnIndex)
        assertFalse(TableViewController.editingHeader(table))
        assertEquals(listOf("-1", "0", "1"), (-1..1).map { TableViewController.xCellText(table, it) })
    }

    @Test
    fun automaticTableUsesTblStartDeltaTblAndGraphFunctions() {
        TableSettingsMemory.restore("-1", "0.5", TableEntryMode.AUTO, TableEntryMode.AUTO)
        YEqualsMemory.setEquation(0, "X^2")
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.GRAPH)
        val table = controller.state.table!!

        assertEquals(listOf(null, 0), TableViewController.columns())
        assertEquals(0, BigDecimal("0.5").compareTo(TableViewController.xValueAt(table, 3)))
        assertEquals("0.25", TableViewController.yCellText(table, 0, 3))
    }

    @Test
    fun automaticTableScrollsXNegativeButYUpSelectsItsHeaderAtTheSameX() {
        YEqualsMemory.setEquation(0, "X")
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.GRAPH)
        val table = controller.state.table!!

        controller.dispatch(CalculatorInputEvent(CalculatorKey.UP))
        assertFalse(TableViewController.editingHeader(table))
        assertEquals(-1, table.selectedRowIndex)
        assertEquals(0, BigDecimal("-1").compareTo(TableViewController.xValueAt(table, -1)))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        val selectedX = TableViewController.xValueAt(table, table.selectedRowIndex)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.UP))
        assertTrue(TableViewController.editingHeader(table))
        assertEquals(0, table.selectedRowIndex)
        assertEquals(selectedX, TableViewController.xValueAt(table, table.selectedRowIndex))
        assertEquals("X", table.entry)
    }

    @Test
    fun secondZoomOpensFormatAndEveryChoiceChangesRendererFacingState() {
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.ZOOM)

        assertEquals(CalculatorView.FORMAT, controller.state.view)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertTrue(FormatSettingsMemory.usesPolarCoordinates())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertFalse(FormatSettingsMemory.showsCoordinates())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("GridLine", FormatSettingsMemory.gridStyle())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertFalse(FormatSettingsMemory.showsAxes())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertTrue(FormatSettingsMemory.showsLabels())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertFalse(FormatSettingsMemory.showsExpressions())
        assertEquals(
            listOf("PolarGC", "CoordOff", "GridLine", "AxesOff", "LabelOn", "ExprOff"),
            Files.readAllLines(TEST_CONFIG.resolve("mi84_calc_format_settings.txt"))
        )
    }

    @Test
    fun statPlotMainMenuAndNestedEditorPersistAllApprovedSettings() {
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.Y_EQUALS)
        val state = controller.state.statPlot!!

        assertEquals(CalculatorView.STAT_PLOT, controller.state.view)
        assertEquals(0xFF55AAFF.toInt(), StatPlotSettingsMemory.plot(0).color)
        assertEquals(0xFFFF5555.toInt(), StatPlotSettingsMemory.plot(1).color)
        assertEquals(0xFF000000.toInt(), StatPlotSettingsMemory.plot(2).color)

        // 4 is PlotsOff and 5 PlotsOn, as on the reference calculator.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_5))
        assertTrue((0..2).all { StatPlotSettingsMemory.plot(it).enabled })
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_4))
        assertTrue((0..2).none { StatPlotSettingsMemory.plot(it).enabled })

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        assertEquals(StatPlotScreen.EDITOR, state.screen)
        assertEquals(1, state.selectedPlotIndex)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals(1, state.selectedPlotIndex)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))

        val plot2 = StatPlotSettingsMemory.plot(1)
        assertTrue(plot2.enabled)
        assertEquals(StatPlotType.LINE, plot2.type)
        assertEquals("L2", plot2.xList)
        assertEquals("L3", plot2.yList)
        assertEquals(StatPlotMark.PLUS, plot2.mark)
        assertEquals(
            listOf(
                "Off\tSCATTER\tL1\tL2\tOPEN_SQUARE\tX",
                "On\tLINE\tL2\tL3\tPLUS\tX",
                "Off\tSCATTER\tL1\tL2\tOPEN_SQUARE\tX"
            ),
            Files.readAllLines(TEST_CONFIG.resolve("mi84_calc_stat_plot_settings.txt"))
        )

        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        assertEquals(StatPlotScreen.MAIN, state.screen)
        assertEquals(1, state.selectedMainItem)
    }

    @Test
    fun statPlotEditorUsesTypeSpecificFrequencyAndAxisFields() {
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.Y_EQUALS)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        val state = controller.state.statPlot!!
        val plot = StatPlotSettingsMemory.plot(0)

        plot.type = StatPlotType.HISTOGRAM
        assertFalse(StatPlotSettingsMemory.typeRendersOnGraph(plot.type))
        state.selectedEditorRow = 4
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("L3", plot.yList)

        plot.type = StatPlotType.BOX
        state.selectedEditorRow = 4
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        assertEquals(4, state.selectedEditorRow)

        plot.type = StatPlotType.RELATIVE_FREQUENCY
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals(StatPlotDataAxis.Y, plot.dataAxis)
        assertTrue(StatPlotSettingsMemory.typeRendersOnGraph(StatPlotType.SCATTER))
        assertTrue(StatPlotSettingsMemory.typeRendersOnGraph(StatPlotType.LINE))
    }

    @Test
    fun tablePacksOnlyNonemptyYColumnsAndNeverSelectsABlankColumn() {
        YEqualsMemory.setEquation(0, "X")
        YEqualsMemory.setEquation(2, "X+2")
        YEqualsMemory.setEquation(4, "X+4")
        YEqualsMemory.setEquation(6, "X+6")
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.GRAPH)
        val table = controller.state.table!!

        assertEquals(listOf(null, 0, 2, 4, 6), TableViewController.columns())
        repeat(5) { controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT)) }
        assertEquals(4, table.selectedColumnIndex)
        assertEquals(6, TableViewController.selectedFunctionIndex(table))
        assertEquals(0, TableViewController.columnIndexAtVisiblePosition(table, 0))
        assertEquals(3, TableViewController.columnIndexAtVisiblePosition(table, 1))
        assertEquals(4, TableViewController.columnIndexAtVisiblePosition(table, 2))
    }

    @Test
    fun tableYHeaderCanReplaceOrClearThePersistentYFunction() {
        YEqualsMemory.setEquation(0, "X^2")
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.GRAPH)
        val table = controller.state.table!!

        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.UP))
        assertTrue(TableViewController.editingHeader(table))
        assertEquals("X^2", table.entry)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.VARIABLE))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ADD))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        assertEquals("X+1", YEqualsMemory.equation(0))
        assertFalse(TableViewController.editingHeader(table), "Enter goes back to the first cell")
        assertEquals(1 to 0, table.selectedColumnIndex to table.selectedRowIndex)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.UP))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        assertEquals("", YEqualsMemory.equation(0))
        assertEquals(0, table.selectedColumnIndex)
        assertEquals(0, table.selectedRowIndex)
    }

    @Test
    fun tableAskModesAcceptXAndEvaluateOnlyRequestedYCells() {
        TableSettingsMemory.restore("0", "1", TableEntryMode.ASK, TableEntryMode.ASK)
        YEqualsMemory.setEquation(0, "X*2")
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.GRAPH)
        val table = controller.state.table!!

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_3))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        assertEquals(0, BigDecimal("3").compareTo(TableViewController.xValueAt(table, 0)))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals(0, table.selectedRowIndex)
        assertEquals("", TableViewController.yCellText(table, 0, 0))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        assertEquals("6", TableViewController.yCellText(table, 0, 0))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.GRAPH))
        dispatchSecond(controller, CalculatorKey.GRAPH)
        assertEquals("", TableViewController.yCellText(table, 0, 0))
    }

    @Test
    fun tableShowsEvaluationErrorsWithoutLeavingTheView() {
        YEqualsMemory.setEquation(0, "1/(X-X)")
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.GRAPH)
        val table = controller.state.table!!

        assertEquals("ERR", TableViewController.yCellText(table, 0, 0))
        assertEquals(CalculatorView.TABLE, controller.state.view)
    }

    @Test
    fun aSecondDecimalProducesSyntaxErrorInsteadOfBeingIgnored() {
        enter("12.3")
        CalculatorDisplayMemory.appendDecimalPoint()
        assertEquals("ERROR: SYNTAX", submitEntry())
    }

    @Test
    fun aSignAfterAnsSubtractionBelongsToTheNextOperand() {
        enter("2")
        CalculatorDisplayMemory.submit()
        CalculatorDisplayMemory.appendOperator('-')
        // (−) is typed before the 2 now. After it, it would start another factor.
        CalculatorDisplayMemory.appendSign()
        CalculatorDisplayMemory.appendDigit('2')

        assertEquals("Ans--2", CalculatorDisplayMemory.current())
    }

    @Test
    fun homeEditorAllowsImplicitMultiplicationTokens() {
        CalculatorDisplayMemory.appendDigit('8')
        CalculatorDisplayMemory.appendXVariable()
        assertEquals("8X", CalculatorDisplayMemory.current())

        CalculatorDisplayMemory.clearCurrent()
        CalculatorDisplayMemory.appendDigit('2')
        CalculatorDisplayMemory.appendOpenParenthesis()
        assertEquals("2(", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.appendDigit('3')
        CalculatorDisplayMemory.appendCloseParenthesis()
        CalculatorDisplayMemory.submit()
        assertEquals("6", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.clearCurrent()
        CalculatorDisplayMemory.appendDigit('3')
        CalculatorDisplayMemory.appendFunction("sin")
        assertEquals("3sin(", CalculatorDisplayMemory.current())
    }

    @Test
    fun historyEvictsTheOldestEntryWhenOneThousandAreStored() {
        @Suppress("UNCHECKED_CAST")
        val entries = field(CalculatorDisplayMemory, "submittedEntries")
            .get(CalculatorDisplayMemory) as MutableList<CalculatorDisplayMemory.SubmittedEntry>
        repeat(1_000) { index ->
            entries += CalculatorDisplayMemory.SubmittedEntry("old-$index", index.toString())
        }

        enter("7")
        CalculatorDisplayMemory.submit()

        assertEquals(1_000, CalculatorDisplayMemory.allSubmitted().size)
        assertEquals("old-1", CalculatorDisplayMemory.allSubmitted().first().input)
        assertEquals("7", CalculatorDisplayMemory.allSubmitted().last().input)
    }

    @Test
    fun traceMovementStopsAtBothXBounds() {
        assertEquals(
            10.0,
            GraphNavigationMath.clampedTraceX(9.75, direction = 1, step = 1.0, xMin = -10.0, xMax = 10.0)
        )
        assertEquals(
            -10.0,
            GraphNavigationMath.clampedTraceX(-9.75, direction = -1, step = 1.0, xMin = -10.0, xMax = 10.0)
        )
    }

    @Test
    fun graphSamplingBreaksAtUndefinedOrPoleLikeMidpoints() {
        assertTrue(
            GraphNavigationMath.shouldConnectSamples(
                0.0,
                0.0,
                1.0,
                100.0,
                -10.0,
                10.0
            ) { x -> x * 100.0 }
        )
        assertFalse(
            GraphNavigationMath.shouldConnectSamples(
                1.4893617021276597,
                12.25263201580879,
                1.7021276595744688,
                -7.570501652965523,
                -10.0,
                10.0,
                Math::tan
            )
        )
        assertFalse(
            GraphNavigationMath.shouldConnectSamples(
                -1.0,
                -1.0,
                1.0,
                1.0,
                -10.0,
                10.0
            ) { null }
        )
    }

    @Test
    fun atomicPersistenceKeepsLastGoodFileWhenTheNextSaveFails() {
        val stateFile = TEST_CONFIG.resolve("atomic-test.txt")
        CalculatorPersistence.save(stateFile) { listOf("last-good") }
        CalculatorPersistence.save(stateFile) { error("simulated serialization failure") }

        var loaded = emptyList<String>()
        CalculatorPersistence.load(stateFile) { loaded = it }
        assertEquals(listOf("last-good"), loaded)
        Files.list(TEST_CONFIG).use { paths ->
            assertFalse(paths.anyMatch { it.fileName.toString().endsWith(".tmp") })
        }
    }

    @Test
    fun zoomsAndCursorsCountThePixelsOfTheDrawnGraph() {
        val controller = CalculatorController()
        val state = controller.state
        fun fields(vararg index: Int) = index.map(WindowSettingsMemory::value)
        fun window() = controller.readGraphWindow()!!
        fun zoom(key: CalculatorKey) = controller.press(CalculatorKey.ZOOM, key)

        // Text has rows of its own, and the middle of a window has a pixel.
        val layout = ScreenSettingsMemory.graph
        assertEquals(0 to 0, layout.columns % 2 to layout.rows % 2)
        assertTrue(layout.plot.top >= 7 && layout.area.bottom - layout.plot.bottom >= 14)
        assertTrue(layout.plot.left >= 0 && layout.plot.right <= layout.area.right)

        // A pixel is as wide as it is high after ZSquare, and TRACE and CALC keep the window.
        YEqualsMemory.setEquation(0, "sqrt(25-X^2)")
        WindowSettingsMemory.restore(DEFAULT_WINDOW)
        zoom(CalculatorKey.DIGIT_5)
        fun pixel() = window().let { (it.xMax - it.xMin) / layout.columns to (it.yMax - it.yMin) / layout.rows }
        assertEquals(pixel().second, pixel().first, 1e-9)
        assertEquals(pixel().first, WindowSettingsMemory.value(7).toDouble(), 1e-9)
        val square = WindowSettingsMemory.snapshot()
        controller.press(CalculatorKey.TRACE, CalculatorKey.RIGHT)
        assertEquals(pixel().first, state.trace!!.x, 1e-9)
        controller.calc(1)
        assertEquals(square, WindowSettingsMemory.snapshot())

        zoom(CalculatorKey.DIGIT_4)
        assertEquals(listOf("-6.9", "6.9", "1", "-2.6", "2.6", "1", "1", "0.1", "0.1"), WindowSettingsMemory.snapshot())
        controller.press(CalculatorKey.TRACE, CalculatorKey.RIGHT)
        assertEquals("X=0.1", TraceController.labels(state.trace!!).first)
        WindowSettingsMemory.setGraphWindow("-8", "12.4", "1", "0", "7", "1")
        zoom(CalculatorKey.DIGIT_8)
        assertEquals(listOf("-67", "71", "10", "-22", "30", "10", "1", "1", "1"), WindowSettingsMemory.snapshot())
        YEqualsMemory.setEquation(0, "")
        controller.press(CalculatorKey.TRACE, CalculatorKey.RIGHT, CalculatorKey.UP)
        assertEquals(TraceState(null, 3.0, 5.0), state.trace)

        // ΔX follows the bounds, a typed ΔX moves Xmax, and a typed TraceStep stays while the pixels do.
        fun type(field: CalculatorWindowVariable, text: String) {
            WindowSettingsMemory.select(field)
            WindowSettingsMemory.clearSelected()
            text.forEach { WindowSettingsMemory.append(it.toString()) }
            controller.press(CalculatorKey.UP)
        }
        WindowSettingsMemory.restore(DEFAULT_WINDOW)
        controller.press(CalculatorKey.WINDOW)
        type(CalculatorWindowVariable.X_MAX, "3.8")
        assertEquals(listOf("0.1", "0.1"), fields(7, 8))
        type(CalculatorWindowVariable.TRACE_STEP, "0.5")
        controller.press(CalculatorKey.GRAPH, CalculatorKey.WINDOW)
        assertEquals(listOf("3.8", "0.1", "0.5"), fields(1, 7, 8))
        type(CalculatorWindowVariable.DELTA_X, "0.2")
        assertEquals(listOf("-10", "17.6", "0.2", "0.2"), fields(0, 1, 7, 8))
        // Bounds that are no window, and a ΔX without a meaning, leave the others as they are.
        type(CalculatorWindowVariable.X_MIN, "20")
        assertEquals(listOf("17.6", "0.2"), fields(1, 7))
        type(CalculatorWindowVariable.X_MIN, "-10")
        type(CalculatorWindowVariable.DELTA_X, "0")
        assertEquals(listOf("17.6", "0.2"), fields(1, 7))
    }

    @Test
    fun everySplitGivesItsHalvesTheirOwnPixelsAndScale() {
        val controller = CalculatorController()
        YEqualsMemory.setEquation(0, "sqrt(25-X^2)")
        ScreenMode.entries.forEach { mode ->
            WindowSettingsMemory.restore(DEFAULT_WINDOW)
            ScreenSettingsMemory.select(mode)
            assertEquals(listOf("-10", "10", "1", "-10", "10", "1"), WindowSettingsMemory.snapshot().take(6), mode.name)
            val graph = mode.graph
            val pixels = listOf(LcdArea.FULL, graph.area, graph.plot, mode.other)
            pixels.forEach { assertTrue(it.left >= 0 && it.top >= 0 && it.right <= LcdArea.FULL.right && it.bottom <= LcdArea.FULL.bottom, "$mode $it") }
            assertEquals(0 to 0, graph.columns % 2 to graph.rows % 2, mode.name)
            assertEquals(20.0 / graph.columns, WindowSettingsMemory.value(7).toDouble(), 1e-9, "ΔX is one pixel in $mode")
            // A row of text above the plot and the others below it, in the area of the graph.
            assertTrue(graph.plot.top - graph.area.top >= 6 && graph.area.bottom - graph.plot.bottom >= 6 * graph.textRows, mode.name)
            if (mode != ScreenMode.FULL) assertTrue(mode.other.top > graph.area.bottom || mode.other.left > graph.area.right, mode.name)
            val table = mode.table
            assertTrue(table.header in mode.other.top until table.headerLine && table.headerLine < table.firstRow, mode.name)
            assertTrue(table.firstRow + table.rows * table.rowHeight <= table.entryLine + 1 && table.entryLine < table.entry, mode.name)
            assertTrue(table.entry + 5 <= LcdArea.FULL.bottom, mode.name)

            controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_5)
            val square = controller.readGraphWindow()!!
            val pixel = (square.xMax - square.xMin) / graph.columns
            assertEquals((square.yMax - square.yMin) / graph.rows, pixel, 1e-9, "$mode draws a circle round")
            val before = WindowSettingsMemory.snapshot()
            controller.press(CalculatorKey.TRACE)
            controller.calc(2)
            assertEquals(before, WindowSettingsMemory.snapshot())
            controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_4)
            val decimal = controller.readGraphWindow()!!
            assertEquals(graph.columns / 10.0 to graph.rows / 10.0, decimal.xMax - decimal.xMin to decimal.yMax - decimal.yMin, mode.name)
            controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_8)
            val whole = controller.readGraphWindow()!!
            assertEquals(graph.columns.toDouble() to graph.rows.toDouble(), whole.xMax - whole.xMin to whole.yMax - whole.yMin, mode.name)
        }
        assertFalse(CalculatorView.entries.any(ScreenMode.FULL::splits))
        assertEquals(ScreenMode.lowerViews + CalculatorView.GRAPH, CalculatorView.entries.filter(ScreenMode.HORIZONTAL::splits).toSet())
        assertEquals(setOf(CalculatorView.TABLE, CalculatorView.GRAPH), CalculatorView.entries.filter(ScreenMode.GRAPH_TABLE::splits).toSet())
    }

    @Test
    fun traceAndTheTableBesideItShowTheSamePlaces() {
        val controller = CalculatorController()
        val state = controller.state
        fun table() = TraceTableController.of(state, 4) { it.length <= 7 }!!
        fun checkCursor() {
            val row = table().run { rows[selected] }
            assertEquals(TraceController.labels(state.trace!!).toList().map { it.substringAfter('=').take(4) }, row.takeLast(2).map { it.take(4) })
        }
        ScreenSettingsMemory.select(ScreenMode.GRAPH_TABLE)
        YEqualsMemory.setEquation(0, "X^2")
        YEqualsMemory.setEquation(1, "2X")
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_4)
        assertEquals(CalculatorView.GRAPH to true, state.view to (state.table != null), "The table is there before it was opened")
        assertEquals(null, TraceTableController.of(state, 4) { true })

        controller.press(CalculatorKey.TRACE)
        assertEquals(listOf("X", "Y₁"), table().headers)
        assertEquals(listOf(listOf("0", "0"), listOf("0.1", "0.01"), listOf("0.2", "0.04"), listOf("0.3", "0.09")), table().rows)
        controller.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT)
        assertEquals(2 to "0", table().selected to table().rows.first().first(), "The cursor goes down")
        controller.press(CalculatorKey.RIGHT)
        table()
        controller.press(CalculatorKey.RIGHT)
        assertEquals(3 to "0.1", table().selected to table().rows.first().first(), "Past the end the rows go up")
        checkCursor()
        controller.press(CalculatorKey.DOWN)
        assertEquals(3 to "Y₂", table().selected to table().headers.last())
        checkCursor()
        repeat(4) { controller.press(CalculatorKey.LEFT); table() }
        assertEquals(0 to "0", table().selected to table().rows.first().first(), "Before the first row they start again")

        // TABLE has the keys and its own rows. The graph marks its cell, and TRACE goes on where it was.
        controller.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.SECOND, CalculatorKey.GRAPH, CalculatorKey.DOWN, CalculatorKey.DOWN)
        assertEquals(CalculatorView.TABLE to null, state.view to state.trace)
        assertEquals(TraceState(0, 2.0), TraceTableController.tableCursor(state))
        controller.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT)
        assertEquals(1 to 2, state.table!!.firstVisibleColumnIndex - 1 to state.table!!.selectedColumnIndex, "One curve fits")
        assertEquals(TraceState(1, 2.0), TraceTableController.tableCursor(state))
        controller.press(CalculatorKey.TRACE)
        assertEquals(1 to 0.2, state.trace!!.functionIndex to state.trace!!.x)
        controller.press(CalculatorKey.GRAPH, CalculatorKey.TRACE)
        assertEquals(TraceState(0, 0.0), state.trace)
        repeat(12) { controller.press(CalculatorKey.SECOND, CalculatorKey.GRAPH, CalculatorKey.DOWN) }
        assertEquals(state.table!!.selectedRowIndex - 7, state.table!!.firstVisibleRowIndex, "All eight rows are used")
        ScreenSettingsMemory.select(ScreenMode.HORIZONTAL)
        controller.press(CalculatorKey.GRAPH, CalculatorKey.SECOND, CalculatorKey.GRAPH)
        assertEquals(state.table!!.selectedRowIndex - 2, state.table!!.firstVisibleRowIndex, "Three rows still show the selected one")

        // The other types list both coordinates, or the angle with r.
        ScreenSettingsMemory.select(ScreenMode.GRAPH_TABLE)
        GraphTypeMemory.select(GraphType.PARAMETRIC)
        WindowSettingsMemory.setRange(listOf("0", "2", "1"))
        YEqualsMemory.setEquation(FIRST_PAIR, "T+1")
        YEqualsMemory.setEquation(FIRST_PAIR + 1, "3T")
        controller.press(CalculatorKey.TRACE, CalculatorKey.RIGHT)
        assertEquals(listOf("X₁ᴛ", "Y₁ᴛ") to listOf(listOf("2", "3"), listOf("3", "6")), table().headers to table().rows)
        controller.press(CalculatorKey.SECOND, CalculatorKey.GRAPH)
        assertEquals(null, TraceTableController.tableCursor(state))
        GraphTypeMemory.select(GraphType.POLAR)
        WindowSettingsMemory.setRange(listOf("0", "2", "1"))
        YEqualsMemory.setEquation(FIRST_POLAR, "θ+4")
        controller.press(CalculatorKey.TRACE)
        assertEquals(listOf("θ", "r₁") to listOf(listOf("0", "4"), listOf("1", "5"), listOf("2", "6")), table().headers to table().rows)
    }

    @Test
    fun aNarrowTableCellNeverLosesAPartOfItsExponent() {
        fun cell(value: String) = TableViewController.cellText(BigDecimal(value)) { it.length <= 5 }
        assertEquals(listOf("0.564", "-3.03", "1E-10", "-2E..."), listOf("0.56448", "-3.027", "1.3E-10", "-2.3E-10").map(::cell))
        submitRaw("Eng")
        assertEquals(listOf("0.564", "-3E0", "12E3", "-2E..."), listOf("0.56448", "-3.027", "12000", "-2.3E-10").map(::cell))
        submitRaw("Normal"); submitRaw("Fix 9")
        assertEquals(listOf("0.500", "12.00"), listOf("0.5", "12").map(::cell))
    }

    @Test
    fun choosingAScreenEndsTraceAndKeepsEverythingElse() {
        val controller = CalculatorController()
        val state = controller.state
        fun narrated() = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Entry, state.view, controller.effectiveModifierLayer(), state.alphaLocked, frame = null, bindings = CalculatorBindingLabels()
        ).title
        YEqualsMemory.setEquation(0, "X^2-4")
        submitRaw("1+2")
        controller.press(CalculatorKey.DIGIT_7, CalculatorKey.ADD, CalculatorKey.TRACE, CalculatorKey.RIGHT)
        controller.calc(2)
        controller.press(CalculatorKey.MODE)
        setField(ModeSettingsMemory, "selectedCategoryIndex", ModeRow.SCREEN.ordinal)
        controller.press(CalculatorKey.RIGHT)
        assertEquals(ScreenMode.HORIZONTAL, ScreenSettingsMemory.mode)
        assertEquals(null to null, state.trace to state.graphCalc)
        assertTrue("Mode" in narrated() && "half" !in narrated(), narrated())
        controller.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        assertTrue("Home, in the lower half" in narrated(), narrated())
        assertEquals("7+" to 1, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.allSubmitted().size)
        controller.press(CalculatorKey.WINDOW, CalculatorKey.GRAPH)
        assertTrue("Graph, in the upper half" in narrated(), narrated())
        assertEquals(CalculatorView.WINDOW, state.lowerView, "The graph leaves the other half as it was")
        controller.press(CalculatorKey.MODE, CalculatorKey.GRAPH)
        assertEquals(CalculatorView.WINDOW, state.lowerView, "A screen on the whole LCD is not remembered")
        assertEquals("X^2-4" to listOf("-10", "10"), YEqualsMemory.equation(0) to WindowSettingsMemory.snapshot().take(2))

        // An error takes the whole LCD, and Goto goes back to the half it came from.
        controller.press(CalculatorKey.SECOND, CalculatorKey.MODE, CalculatorKey.CLEAR)
        CalculatorDisplayMemory.appendRecalledHistory("1/0")
        controller.press(CalculatorKey.ENTER)
        assertTrue(state.homeError != null)
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals(CalculatorView.HOME to "1/0", state.view to CalculatorDisplayMemory.current())
        ScreenSettingsMemory.select(ScreenMode.GRAPH_TABLE)
        controller.press(CalculatorKey.SECOND, CalculatorKey.GRAPH)
        assertTrue("Table, in the right half" in narrated(), narrated())
    }

    @Test
    fun modeCommandsMakeTheChoiceOfModeAndKeepTheirNamesApart() {
        fun shows(row: ModeRow) = ModeSettingsMemory.selectedOption(row)
        CalculatorSymbol.modeCommands.forEach { (command, choice) ->
            choice.row.options.last { it != choice.option && !(choice.row == ModeRow.GRAPH_TYPE && it == "Seq") }.let { ModeSettingsMemory.select(choice.row, it) }
            assertEquals("Done", submitRaw(command.storage), command.name)
            assertEquals(choice.option, shows(choice.row), command.name)
            assertEquals("ERROR: SYNTAX", submitRaw("${command.storage}1"), command.name)
            assertEquals("ERROR: SYNTAX", submitRaw("1+${command.storage}"), command.name)
            val entry = CalculatorCatalog.entries.single { it.action == CatalogAction.Paste(command.entryText) }
            assertEquals(CatalogNeed.COMMAND to command.display, entry.need to entry.name)
            assertEquals(command.storage, ExpressionEditingTokens.homeTokenStartingAt(command.storage, 0), "One step for the cursor")
        }
        submitRaw("Normal")
        assertEquals("Done", submitRaw("Fix 2+1"))
        assertEquals("3" to "0.333", shows(ModeRow.DECIMAL_DISPLAY) to submitRaw("1/3"))
        listOf("Fix 10" to "ERROR: DOMAIN", "Fix -1" to "ERROR: DOMAIN", "Fix " to "ERROR: SYNTAX", "Fix 1,2" to "ERROR: ARGUMENT", "1+Fix 2" to "ERROR: SYNTAX")
            .forEach { (entry, error) -> assertEquals(error, submitRaw(entry), entry) }
        assertEquals("3", shows(ModeRow.DECIMAL_DISPLAY))
        assertEquals("Done", submitRaw("Float"))
        // The letters of these names are variables, which can be typed next to each other.
        submitRaw("7->G"); submitRaw("3->T")
        assertEquals("4", submitRaw("G-T"))
        assertEquals("0", submitRaw("CLASSIC"))
        assertEquals("G-T" to "CLASSIC", CalculatorTokens.readable(CalculatorSymbol.GRAPH_TABLE_SCREEN.storage) to CalculatorTokens.readable(CalculatorSymbol.CLASSIC.storage))
    }

    /** An older version, which has neither row, reads and writes these two files in the same way. */
    @Test
    fun newRowsOfModeAreAddedBesideTheOldFile() {
        val modeFile = TEST_CONFIG.resolve("mi84_calc_mode_settings.txt")
        val old = listOf(
            "Number Display\tSci", "Decimal Display\t3", "Angle Unit\tDegree", "Graphing Order\tSimul", "Complex Number Format\ta+bi",
            "Fraction Type\tUn/d", "Answers\tDec", "Stat Diagnostics\tOn", "Stat Wizards\tOff"
        )
        Files.write(modeFile, old, StandardCharsets.UTF_8)
        invokePrivateNoArg(ModeSettingsMemory, "load")
        assertEquals("MathPrint" to "Full", ModeSettingsMemory.selectedOption(ModeRow.MATH_DISPLAY) to ModeSettingsMemory.selectedOption(ModeRow.SCREEN))
        ModeSettingsMemory.select(ModeRow.SCREEN, "Graph-Table")
        ModeSettingsMemory.select(ModeRow.MATH_DISPLAY, "Classic")
        assertEquals(old, Files.readAllLines(modeFile), "Only their own file has them")
        val saved = Files.readAllLines(GRAPH_TYPES)
        assertEquals(setOf("Screen\tGRAPH_TABLE", "Math Display\tCLASSIC"), saved.toSet())
        ModeSettingsMemory.select(ModeRow.ANGLE_UNIT, "Radian")
        assertEquals(old.map { if (it.startsWith("Angle")) "Angle Unit\tRadian" else it }, Files.readAllLines(modeFile))

        reloadGraphTypes(null)
        assertEquals(ScreenMode.FULL to false, ScreenSettingsMemory.mode to ScreenSettingsMemory.classic)
        reloadGraphTypes(saved + "Type\tPOLAR")
        assertEquals(ScreenMode.GRAPH_TABLE to true, ScreenSettingsMemory.mode to ScreenSettingsMemory.classic)
        assertEquals(GraphType.POLAR, GraphTypeMemory.type)
        reloadGraphTypes(listOf("Screen\tDIAGONAL", "Math Display\t"))
        assertEquals(ScreenMode.FULL to false, ScreenSettingsMemory.mode to ScreenSettingsMemory.classic)
        assertTrue("Screen\tDIAGONAL" in Files.readAllLines(GRAPH_TYPES), "A choice of a newer version stays")
    }

    @Test
    fun classicTypesAndShowsOneLineAndStoresTheSame() {
        listOf(
            "sqrt(25)+5^2" to "√(25)+5^2", "cubeRoot(8" to "³√(8", "root(3,8)" to "x√(3,8)", "nthRoot(8,3)" to "nthRoot(8,3)",
            "frac(1,2)" to "1/2", "frac(1,2)^2" to "(1/2)^2", "2frac(1,2)" to "2(1/2)", "1/frac(1,2)" to "1/(1/2)", "frac(1,2)X" to "(1/2)X",
            "frac(X+1,2X)+3" to "(X+1)/(2X)+3", "mixed(3,1,2)-1" to "3 1/2-1", "frac(frac(1,2),3)" to "(1/2)/3", "sqrt(frac(1,2))" to "√(1/2)",
            "nDeriv(X^2,X,3)" to "nDeriv(X^2,X,3)", "piecewise(X,X<0,1,X≥0)" to "piecewise(X,X<0,1,X≥0)", "frac(1" to "frac(1"
        ).forEach { (stored, shown) -> assertEquals(shown, ClassicNotation.text(stored), stored) }
        assertEquals("(1/2)", ClassicNotation.text("frac(1,2)^2", end = 9), "The cursor stands where the whole line puts it")

        val keys = TemplateKeys()
        val state = keys.state
        val lines = listOf("frac(1,2)+sqrt(X)", "nDeriv(X^2,X,3)", "piecewise(X,X<0,1,X≥0)", "5ℙ2")
        fun stored() = CalculatorDisplayMemory.allSubmitted().map { listOf(it.input, it.result) } to (0..3).map(YEqualsMemory::equation)
        lines.forEachIndexed { index, line -> submitRaw(line); YEqualsMemory.setEquation(index, line) }
        val before = stored()
        val files = listOf("mi84_calc_display_memory.txt", "mi84_calc_y_equals_memory.txt").map { Files.readAllLines(TEST_CONFIG.resolve(it)) }

        // A template that is open goes back into its line first, and the line can go on in either way.
        keys.type("2+")
        keys.press(CalculatorKey.MATH, CalculatorKey.DIGIT_8)
        keys.press(CalculatorKey.VARIABLE)
        assertTrue(state.template != null)
        keys.press(CalculatorKey.MODE)
        val line = CalculatorDisplayMemory.current()
        assertEquals(CalculatorView.MODE to true, state.view to line.startsWith("2+nDeriv("))
        ModeSettingsMemory.select(ModeRow.MATH_DISPLAY, "Classic")
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        assertEquals(line, CalculatorDisplayMemory.current())
        assertEquals(null, ExpressionEditingTokens.templateStartingAt("nDeriv(X^2,X,3)", 0))
        keys.press(CalculatorKey.CLEAR, CalculatorKey.MATH, CalculatorKey.DIGIT_8)
        assertEquals("nDeriv(" to null, CalculatorDisplayMemory.current() to state.template)
        keys.type("X,X,3)")
        repeat(3) { keys.press(CalculatorKey.LEFT) }
        assertEquals("nDeriv(X,X,3)".length - 3 to null, CalculatorDisplayMemory.cursorPosition() to state.template)
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals("1", CalculatorDisplayMemory.allSubmitted().last().result)
        keys.ask()
        assertEquals("piecewise(" to null, CalculatorDisplayMemory.current() to state.pieceCount)
        keys.press(CalculatorKey.CLEAR)
        // A fraction keeps its boxes, on one line.
        keys.press(CalculatorKey.ALPHA, CalculatorKey.Y_EQUALS, CalculatorKey.DIGIT_1)
        assertTrue(state.fractionTemplate != null)
        keys.type("1"); keys.press(CalculatorKey.RIGHT); keys.type("4"); keys.press(CalculatorKey.RIGHT)
        assertEquals("frac(1,4)", CalculatorDisplayMemory.current())
        keys.press(CalculatorKey.ENTER)

        CalculatorDisplayMemory.allSubmitted().takeLast(2).map { it.input }.let { assertEquals(listOf("nDeriv(X,X,3)", "frac(1,4)"), it) }
        ModeSettingsMemory.select(ModeRow.MATH_DISPLAY, "MathPrint")
        assertEquals(before, stored().let { (history, equations) -> history.dropLast(2) to equations })
        assertEquals(files[1], Files.readAllLines(TEST_CONFIG.resolve("mi84_calc_y_equals_memory.txt")))
        assertEquals("nDeriv(X^2,X,3)", ExpressionEditingTokens.templateStartingAt("nDeriv(X^2,X,3)", 0))
    }

    @Test
    fun graphingOrderDecidesWhichCurveGrows() {
        val controller = CalculatorController()
        val slow = listOf("1", "2").map { "fnInt(X^$it,X,0,θ)" }
        slow.forEachIndexed { index, r -> YEqualsMemory.setEquation(FIRST_POLAR + index, r) }
        val curves = listOf(FIRST_POLAR, FIRST_POLAR + 1)

        /** How much of the first and of the second is there when some of both could be. */
        fun grown(order: String, sizes: () -> List<Int>): Pair<Int, Int> {
            ModeSettingsMemory.select(ModeRow.GRAPHING_ORDER, order)
            sizes()
            settle(controller) { sizes().sum() < 20 }
            return sizes().let { it[0] to it[1] }
        }
        fun check(sizes: () -> List<Int>) {
            grown("Sequential", sizes).let { (first, second) -> assertTrue(first >= 20 && second == 0, "$first and $second") }
            grown("Simul", sizes).let { (first, second) -> assertTrue(second >= 5 && first - second in -20..20, "$first and $second") }
        }
        GraphTypeMemory.select(GraphType.POLAR)
        // Another end for each order, so that the second starts with nothing known.
        fun end() = if (ModeSettingsMemory.graphsTogether()) 4.0123 else 4.0
        check { curves.map { GraphCurves.path(it, ParameterRange.of(0.0, end(), 0.001, GraphType.POLAR.range)).size } }
        check { listOf("1", "2").map { n -> (1..400).count { !CalculatorDisplayMemory.readInBackground("fnInt(θ^$n,θ,0,X)", end() * it / 400).pending } } }
    }

    /** A file from before ΔX was calculated: its first values are replaced, and a TraceStep of the user's own is kept. */
    @Test
    fun oldWindowFilesGetThePixelsOfTheGraph() {
        val file = TEST_CONFIG.resolve("mi84_calc_window_settings.txt")
        fun load(vararg steps: String): List<String> {
            Files.write(file, listOf("-6.9", "6.9", "1", "-10", "10", "1", "1") + steps, StandardCharsets.UTF_8)
            invokePrivateNoArg(WindowSettingsMemory, "load")
            WindowSettingsMemory.fitSteps()
            return WindowSettingsMemory.snapshot().drop(7)
        }
        assertEquals(listOf("0.1", "0.1"), load("5/66", "5/33"))
        assertEquals(listOf("0.1", "0.25"), load("5/66", "0.25"))
        assertEquals(listOf("0.1", "0.25"), Files.readAllLines(file, StandardCharsets.UTF_8).drop(7))
    }

    @Test
    fun integerZoomRemainsCorrectBeyondIntRange() {
        assertEquals("3000000000", GraphNavigationMath.nearestInteger(3_000_000_000.25).toPlainString())
        assertEquals("3000000001", GraphNavigationMath.nearestInteger(3_000_000_000.75).toPlainString())
    }

    @Test
    fun exactDegreeTrigIdentitiesStoreExactResults() {
        selectDegreeMode()
        CalculatorDisplayMemory.appendFunction("sin")
        enter("180")
        CalculatorDisplayMemory.submit()
        CalculatorDisplayMemory.appendFunction("cos")
        enter("90")
        CalculatorDisplayMemory.submit()
        CalculatorDisplayMemory.appendFunction("tan")
        enter("180")
        CalculatorDisplayMemory.submit()

        CalculatorDisplayMemory.allSubmitted().forEach { result ->
            assertEquals("0", result.result)
            assertEquals(0, result.rawResult!!.compareTo(BigDecimal.ZERO))
        }

        CalculatorDisplayMemory.appendFunction("sin")
        enter("0.0000000000001")
        CalculatorDisplayMemory.submit()
        assertTrue(CalculatorDisplayMemory.allSubmitted().last().rawResult!! > BigDecimal.ZERO)
    }

    @Test
    fun commonDegreeTrigAndInverseTrigIdentitiesAreDeterministic() {
        selectDegreeMode()
        listOf(
            "sin(30)" to "0.5",
            "sin(45)" to "0.7071067811865476",
            "sin(90)" to "1",
            "cos(30)" to "0.8660254037844386",
            "cos(45)" to "0.7071067811865476",
            "cos(90)" to "0",
            "tan(30)" to "0.5773502691896258",
            "tan(45)" to "1",
            "tan(60)" to "1.7320508075688772",
            "tan(90)" to "ERROR: DOMAIN",
            "tan(270)" to "ERROR: DOMAIN",
            "sin(-90)" to "-1",
            "cos(-90)" to "0",
            "tan(-90)" to "ERROR: DOMAIN",
            "sin⁻¹(0.5)" to "30",
            "sin⁻¹(1)" to "90",
            "cos⁻¹(-0.5)" to "120",
            "cos⁻¹(0)" to "90",
            "tan⁻¹(1)" to "45",
            "sin⁻¹(sin(45))" to "45",
            "cos⁻¹(cos(45))" to "45",
            "tan⁻¹(tan(45))" to "45"
        ).forEach { (expression, expected) ->
            val shown = submitRaw(expression)
            val value = CalculatorDisplayMemory.allSubmitted().last().rawResult
            assertEquals(expected, value?.stripTrailingZeros()?.toPlainString() ?: shown, expression)
        }
        assertEquals("0.7071067812", submitRaw("sin(45)"))

        selectRectangularComplexMode()
        assertEquals("ERROR: DOMAIN", submitRaw("tan(90)"))
    }

    @Test
    fun commonRadianTrigIdentitiesNormalizePiExpressions() {
        listOf(
            "sin(π)" to "0",
            "cos(π/2)" to "0",
            "tan(π/4)" to "1"
        ).forEach { (expression, expected) ->
            assertEquals(expected, submitRaw(expression), expression)
        }
    }

    @Test
    fun phaseOneSecondMappingsInsertTypedTokensAndConsumeTheModifier() {
        val controller = CalculatorController()
        val mappings = listOf(
            CalculatorKey.NEGATIVE to "Ans",
            CalculatorKey.DECIMAL to "i",
            CalculatorKey.POWER to "π",
            CalculatorKey.DIVIDE to "e",
            CalculatorKey.SIN to "sin⁻¹(",
            CalculatorKey.COS to "cos⁻¹(",
            CalculatorKey.TAN to "tan⁻¹(",
            // These two open a raised box, which has both of its parentheses.
            CalculatorKey.LOG to "10^()",
            CalculatorKey.LN to "e^()",
            CalculatorKey.SQUARE to "sqrt("
        )

        mappings.forEach { (key, expected) ->
            CalculatorDisplayMemory.clearCurrent()
            controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
            val result = controller.dispatch(CalculatorInputEvent(key))
            assertIs<DispatchResult.Handled>(result)
            assertEquals(ModifierLayer.NORMAL, controller.state.modifier)
            assertEquals(expected, CalculatorDisplayMemory.current())
        }

        CalculatorDisplayMemory.clearCurrent()
        CalculatorDisplayMemory.appendDigit('1')
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.COMMA))
        assertEquals("1EE", CalculatorDisplayMemory.current())
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)
    }

    @Test
    fun phaseOneTokensRouteThroughYEqualsAndWindowEditors() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.POWER))
        assertEquals("π", YEqualsMemory.equation(0))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.WINDOW))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SIN))
        assertEquals("sin⁻¹(", WindowSettingsMemory.value(0))
    }

    @Test
    fun negativeKeyTypesASignInYEqualsAndWindow() {
        // The key toggled the finished operand before. The simulator puts a sign at the cursor.
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_5))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.NEGATIVE))
        assertEquals("5*-", YEqualsMemory.equation(0))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.NEGATIVE))
        assertEquals("5*--", YEqualsMemory.equation(0))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.WINDOW))
        WindowSettingsMemory.clearSelected()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.NEGATIVE))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_5))
        assertEquals("-5", WindowSettingsMemory.value(0))

        WindowSettingsMemory.clearSelected()
        WindowSettingsMemory.append("1EE")
        controller.dispatch(CalculatorInputEvent(CalculatorKey.NEGATIVE))
        assertEquals("1EE-", WindowSettingsMemory.value(0))
    }

    @Test
    fun explicitAnsUsesTheLatestValidRawAnswerInNonemptyAndComplexExpressions() {
        CalculatorDisplayMemory.appendAns()
        assertEquals("ERROR: SYNTAX", submitEntry())

        enter("7")
        CalculatorDisplayMemory.submit()
        enter("1/0")
        assertEquals("ERROR: DIVIDE BY 0", submitEntry())

        CalculatorDisplayMemory.appendRecalledHistory("2+")
        CalculatorDisplayMemory.appendAns()
        assertEquals("2+Ans", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.submit()
        assertEquals("9", CalculatorDisplayMemory.allSubmitted().last().result)

        selectRectangularComplexMode()
        CalculatorDisplayMemory.appendImaginaryUnit()
        CalculatorDisplayMemory.submit()
        CalculatorDisplayMemory.appendAns()
        CalculatorDisplayMemory.submit()
        assertEquals("i", CalculatorDisplayMemory.allSubmitted().last().result)
    }

    @Test
    fun imaginaryUnitWorksInRealModeAndSupportsImplicitMultiplication() {
        CalculatorDisplayMemory.appendDigit('2')
        CalculatorDisplayMemory.appendImaginaryUnit()
        CalculatorDisplayMemory.submit()
        val result = CalculatorDisplayMemory.allSubmitted().last()
        assertEquals("2i", result.result)
        assertEquals(2.0, result.rawImaginaryResult!!.toDouble())
    }

    @Test
    fun constantsAndPowerTemplatesEvaluateWithOmittedClosingParentheses() {
        CalculatorDisplayMemory.appendPi()
        CalculatorDisplayMemory.submit()
        assertEquals(Math.PI, CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toDouble())

        CalculatorDisplayMemory.appendDigit('2')
        CalculatorDisplayMemory.appendPi()
        CalculatorDisplayMemory.submit()
        assertEquals(
            2.0 * Math.PI,
            CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toDouble()
        )

        CalculatorDisplayMemory.appendDigit('2')
        CalculatorDisplayMemory.appendOperator('+')
        CalculatorDisplayMemory.appendPi()
        CalculatorDisplayMemory.appendOperator('*')
        CalculatorDisplayMemory.appendDigit('2')
        CalculatorDisplayMemory.submit()
        assertEquals(
            2.0 + 2.0 * Math.PI,
            CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toDouble()
        )

        CalculatorDisplayMemory.appendEuler()
        CalculatorDisplayMemory.submit()
        assertEquals(Math.E, CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toDouble())

        CalculatorDisplayMemory.appendTenPower()
        CalculatorDisplayMemory.appendDigit('2')
        CalculatorDisplayMemory.submit()
        assertEquals("100", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendEulerPower()
        CalculatorDisplayMemory.appendDigit('1')
        CalculatorDisplayMemory.submit()
        assertEquals(
            Math.E,
            CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toDouble(),
            1.0e-15
        )
    }

    @Test
    fun inverseTrigRespectsAngleModeAndTakesRealValuesOnly() {
        CalculatorDisplayMemory.appendInverseSine()
        CalculatorDisplayMemory.appendDigit('1')
        CalculatorDisplayMemory.submit()
        assertEquals(
            Math.PI / 2.0,
            CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toDouble()
        )

        selectDegreeMode()
        CalculatorDisplayMemory.appendInverseSine()
        CalculatorDisplayMemory.appendDigit('1')
        CalculatorDisplayMemory.submit()
        assertEquals("90", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendInverseCosine()
        CalculatorDisplayMemory.appendSign()
        CalculatorDisplayMemory.appendDigit('1')
        CalculatorDisplayMemory.submit()
        assertEquals("180", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendInverseTangent()
        CalculatorDisplayMemory.appendDigit('1')
        CalculatorDisplayMemory.submit()
        assertEquals("45", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendInverseSine()
        CalculatorDisplayMemory.appendDigit('2')
        assertEquals("ERROR: DOMAIN", submitEntry())

        selectRectangularComplexMode()
        listOf("sin⁻¹(2)", "cos⁻¹(-1.5)").forEach { assertEquals("ERROR: DOMAIN", submitRaw(it), it) }
        listOf("sin⁻¹(2+0i)", "cos⁻¹(i)", "tan⁻¹(2i)").forEach {
            assertEquals("ERROR: DATA TYPE", submitRaw(it), it)
        }
    }

    @Test
    fun squareRootUsesRealAndPrincipalComplexDomains() {
        CalculatorDisplayMemory.appendSquareRoot()
        CalculatorDisplayMemory.appendDigit('9')
        CalculatorDisplayMemory.submit()
        assertEquals("3", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendSquareRoot()
        CalculatorDisplayMemory.appendSign()
        CalculatorDisplayMemory.appendDigit('1')
        assertEquals("ERROR: NONREAL ANSWERS", submitEntry())

        selectRectangularComplexMode()
        CalculatorDisplayMemory.appendSquareRoot()
        CalculatorDisplayMemory.appendSign()
        CalculatorDisplayMemory.appendDigit('1')
        CalculatorDisplayMemory.submit()
        assertEquals("i", CalculatorDisplayMemory.allSubmitted().last().result)
    }

    @Test
    fun scientificExponentValidatesPlacementSignsAndMalformedInput() {
        CalculatorDisplayMemory.appendScientificExponent()
        assertEquals("", CalculatorDisplayMemory.current())

        CalculatorDisplayMemory.appendDigit('1')
        CalculatorDisplayMemory.appendDecimalPoint()
        CalculatorDisplayMemory.appendDigit('2')
        CalculatorDisplayMemory.appendScientificExponent()
        CalculatorDisplayMemory.appendSign()
        CalculatorDisplayMemory.appendDigit('3')
        assertEquals("1.2EE-3", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.submit()
        assertEquals("0.0012", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendDigit('2')
        CalculatorDisplayMemory.appendScientificExponent()
        CalculatorDisplayMemory.appendDigit('3')
        CalculatorDisplayMemory.appendOperator('^')
        CalculatorDisplayMemory.appendDigit('2')
        CalculatorDisplayMemory.submit()
        assertEquals("4000000", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendDigit('1')
        CalculatorDisplayMemory.appendScientificExponent()
        CalculatorDisplayMemory.appendDecimalPoint()
        CalculatorDisplayMemory.appendDigit('5')
        assertEquals("ERROR: SYNTAX", submitEntry())

        ModeSettingsMemory.select(ModeRow.NUMBER_DISPLAY, "Sci")
        CalculatorDisplayMemory.appendDigit('1')
        CalculatorDisplayMemory.appendScientificExponent()
        CalculatorDisplayMemory.appendDigit('3')
        CalculatorDisplayMemory.submit()
        assertEquals("1E3", CalculatorDisplayMemory.allSubmitted().last().result)
    }

    @Test
    fun scientificAndFunctionRangesRejectOverflowAndUnderflow() {
        assertEquals("MI-84: TOO SMALL", submitRaw("1EE-309"))

        assertEquals("ERROR: OVERFLOW", submitRaw("1EE309"))

        assertEquals("ERROR: OVERFLOW", submitRaw("sqrt(1EE308*10)"))

        submitRaw("sqrt(1EE-308)")
        assertEquals("1E-154", CalculatorDisplayMemory.allSubmitted().last().result)

        assertEquals("MI-84: TOO SMALL", submitRaw("sqrt((1EE-308)^3)"))

        selectRectangularComplexMode()
        assertEquals("MI-84: TOO SMALL", submitRaw("sqrt((1EE-308)^3)"))

        assertEquals("MI-84: TOO SMALL", submitRaw("1EE-309i"))
    }

    @Test
    fun entryRecallReplacesTheEditLineAndWalksBackwardThroughSubmittedInputs() {
        enter("1+1")
        CalculatorDisplayMemory.submit()
        enter("3*4")
        CalculatorDisplayMemory.submit()
        CalculatorDisplayMemory.appendDigit('9')

        val controller = CalculatorController()
        controller.state.historyNavigationPosition = 1
        dispatchSecond(controller, CalculatorKey.ENTER)
        assertEquals("3*4", CalculatorDisplayMemory.current())
        assertEquals(1, controller.state.entryRecallPosition)
        assertEquals(0, controller.state.historyNavigationPosition)

        dispatchSecond(controller, CalculatorKey.ENTER)
        assertEquals("1+1", CalculatorDisplayMemory.current())
        assertEquals(2, controller.state.entryRecallPosition)

        dispatchSecond(controller, CalculatorKey.ENTER)
        assertEquals("1+1", CalculatorDisplayMemory.current())
        assertEquals(2, controller.state.entryRecallPosition)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_5))
        assertEquals(0, controller.state.entryRecallPosition)
        dispatchSecond(controller, CalculatorKey.ENTER)
        assertEquals("3*4", CalculatorDisplayMemory.current())
    }

    @Test
    fun insertModeHasDeterministicHomeYEqualsAndWindowCursorBehavior() {
        val controller = CalculatorController()
        enter("123")
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_9))
        assertEquals("193", CalculatorDisplayMemory.current())

        CalculatorDisplayMemory.clearCurrent()
        enter("123")
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        dispatchSecond(controller, CalculatorKey.DELETE)
        assertTrue(controller.state.insertMode)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_9))
        assertEquals("1923", CalculatorDisplayMemory.current())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        YEqualsMemory.append("123")
        YEqualsMemory.moveCursorLeft()
        YEqualsMemory.moveCursorLeft()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_9))
        assertEquals("1923", YEqualsMemory.equation(0))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.WINDOW))
        WindowSettingsMemory.clearSelected()
        WindowSettingsMemory.append("123")
        WindowSettingsMemory.moveCursorLeft()
        WindowSettingsMemory.moveCursorLeft()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_9))
        assertEquals("1923", WindowSettingsMemory.value(0))

        dispatchSecond(controller, CalculatorKey.DELETE)
        assertFalse(controller.state.insertMode)
    }

    @Test
    fun insertModeDoesNotExceedTheHomeInputLimit() {
        repeat(200) { CalculatorDisplayMemory.appendDigit('1') }
        CalculatorDisplayMemory.moveCursorLeft()
        val cursorBeforeInsert = CalculatorDisplayMemory.cursorPosition()

        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.DELETE)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))

        assertEquals(200, CalculatorDisplayMemory.current().length)
        assertEquals(cursorBeforeInsert, CalculatorDisplayMemory.cursorPosition())
    }

    @Test
    fun alphaVariablesInsertOutsideZoomAndZoomKeepsItsPhysicalShortcuts() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        assertEquals("A", CalculatorDisplayMemory.current())
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_3))
        assertEquals("θ", YEqualsMemory.equation(0))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.WINDOW))
        WindowSettingsMemory.clearSelected()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        assertEquals("Z", WindowSettingsMemory.value(0))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.ZOOM))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.POWER))
        assertEquals(CalculatorView.ZOOM, controller.state.view)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        assertEquals(CalculatorView.GRAPH, controller.state.view)

        val homeExpression = CalculatorDisplayMemory.current()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.POWER))
        assertEquals(CalculatorView.GRAPH, controller.state.view)
        assertEquals(homeExpression, CalculatorDisplayMemory.current())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.MODE))
        val selectedModeCategory = ModeSettingsMemory.selectedCategoryIndex
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        assertEquals(selectedModeCategory, ModeSettingsMemory.selectedCategoryIndex)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.TRACE))
        val traceBeforeAlpha = controller.state.trace
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.APPS))
        assertEquals(traceBeforeAlpha, controller.state.trace)
    }

    @Test
    fun scalarVariablesDefaultToZeroStoreRealAndComplexValuesAndSupportGraphs() {
        CalculatorDisplayMemory.appendVariable(CalculatorVariable.A)
        CalculatorDisplayMemory.submit()
        assertEquals("0", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendDigit('5')
        CalculatorDisplayMemory.appendStoreOperator()
        CalculatorDisplayMemory.appendVariable(CalculatorVariable.A)
        CalculatorDisplayMemory.submit()
        assertEquals(
            0,
            CalculatorVariableMemory.value(CalculatorVariable.A).real.compareTo(BigDecimal("5"))
        )

        CalculatorDisplayMemory.appendDigit('2')
        CalculatorDisplayMemory.appendVariable(CalculatorVariable.A)
        CalculatorDisplayMemory.submit()
        assertEquals("10", CalculatorDisplayMemory.allSubmitted().last().result)
        assertEquals(10.0, CalculatorDisplayMemory.evaluateForGraph("AX", 2.0))

        selectRectangularComplexMode()
        CalculatorDisplayMemory.appendImaginaryUnit()
        CalculatorDisplayMemory.appendStoreOperator()
        CalculatorDisplayMemory.appendVariable(CalculatorVariable.B)
        CalculatorDisplayMemory.submit()
        assertEquals(
            0,
            CalculatorVariableMemory.value(CalculatorVariable.B).imaginary!!.compareTo(BigDecimal.ONE)
        )

        CalculatorDisplayMemory.appendVariable(CalculatorVariable.B)
        CalculatorDisplayMemory.squareCurrentOperand()
        CalculatorDisplayMemory.submit()
        assertEquals("-1+0i", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendImaginaryUnit()
        CalculatorDisplayMemory.appendStoreOperator()
        CalculatorDisplayMemory.appendVariable(CalculatorVariable.A)
        CalculatorDisplayMemory.submit()
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("A", 0.0))
    }

    @Test
    fun xStorageKeepsLegacyPersistenceAndGraphXStillOverridesTheStoredValue() {
        CalculatorDisplayMemory.appendDigit('7')
        CalculatorDisplayMemory.appendStoreOperator()
        CalculatorDisplayMemory.appendXVariable()
        CalculatorDisplayMemory.submit()

        assertEquals(
            0,
            CalculatorVariableMemory.value(CalculatorVariable.X).real.compareTo(BigDecimal("7"))
        )
        assertEquals(7.0, CalculatorDisplayMemory.evaluateForGraph("X", 7.0))
        assertEquals(2.0, CalculatorDisplayMemory.evaluateForGraph("X", 2.0))
        assertTrue(
            Files.readAllLines(TEST_CONFIG.resolve("mi84_calc_display_memory.txt"))
                .contains("x\t7")
        )
    }

    @Test
    fun scalarVariablePersistenceRoundTripsAndImportsLegacyX() {
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("12.5"))
        CalculatorVariableMemory.set(
            CalculatorVariable.B,
            BigDecimal.ONE,
            BigDecimal("-2.25")
        )
        resetVariableMemory()
        invokePrivateNoArg(CalculatorVariableMemory, "load")

        assertEquals(
            CalculatorScalarValue(BigDecimal("12.5")),
            CalculatorVariableMemory.value(CalculatorVariable.A)
        )
        assertEquals(
            CalculatorScalarValue(BigDecimal.ONE, BigDecimal("-2.25")),
            CalculatorVariableMemory.value(CalculatorVariable.B)
        )

        Files.deleteIfExists(TEST_CONFIG.resolve("mi84_calc_scalar_variables.txt"))
        resetVariableMemory()
        CalculatorVariableMemory.initializeLegacyX(BigDecimal("9"))
        assertEquals(
            CalculatorScalarValue(BigDecimal("9")),
            CalculatorVariableMemory.value(CalculatorVariable.X)
        )
        assertTrue(Files.exists(TEST_CONFIG.resolve("mi84_calc_scalar_variables.txt")))
    }

    @Test
    fun phaseThreeRelationsReturnNumericBooleansAfterArithmeticEvaluation() {
        listOf(
            "2+3=5" to "1",
            "2≠3" to "1",
            "3>2" to "1",
            "3≥3" to "1",
            "2<3" to "1",
            "2≤2" to "1",
            "2+3*4>13" to "1",
            "4<2" to "0"
        ).forEach { (expression, expected) ->
            assertEquals(expected, submitRaw(expression), expression)
        }
    }

    @Test
    fun phaseThreeBooleanOperationsUseNumericTruthAndDocumentedPrecedence() {
        listOf(
            "1or0and0" to "1",
            "1xor1" to "0",
            "1or1xor1" to "0",
            "not(0)" to "1",
            "not(-2)" to "0",
            "2<3and4≥4" to "1",
            "2>3or4<1" to "0"
        ).forEach { (expression, expected) ->
            assertEquals(expected, submitRaw(expression), expression)
        }
    }

    @Test
    fun phaseThreeMultiArgumentParsingRejectsStrayCommasAndBadArity() {
        listOf(
            "min(3,1)" to "1",
            "max(1,min(3,2))" to "2",
            "min(3,2" to "2",
            "1,2" to "ERROR: SYNTAX",
            "gcd(1)" to "ERROR: ARGUMENT",
            "min(1,)" to "ERROR: SYNTAX",
            "min(3,1,2)" to "ERROR: ARGUMENT"
        ).forEach { (expression, expected) ->
            assertEquals(expected, submitRaw(expression), expression)
        }
    }

    @Test
    fun phaseThreeMathAndNumberHelpersUseDefinedScalarSemantics() {
        listOf(
            "abs(-3)" to "3",
            "round(1.235,2)" to "1.24",
            "round(-1.5)" to "-1.5",
            "round(1.234567890123)" to "1.23456789",
            "iPart(-1.7)" to "-1",
            "fPart(-1.7)" to "-0.7",
            "int(-1.7)" to "-2",
            "gcd(48,18)" to "6",
            "lcm(48,18)" to "144",
            "remainder(7,3)" to "1",
            "gcd(1.5,2)" to "ERROR: DOMAIN",
            "gcd(-1,2)" to "ERROR: DOMAIN",
            "lcm(1000000000001,2)" to "MI-84: NOT SUPPORTED",
            "remainder(-7,3)" to "ERROR: DOMAIN",
            "remainder(7.5,3)" to "ERROR: DOMAIN",
            "remainder(1,0)" to "ERROR: DIVIDE BY 0"
        ).forEach { (expression, expected) ->
            assertEquals(expected, submitRaw(expression), expression)
        }
    }

    @Test
    fun phaseThreeComplexRelationsBooleansAndAbsoluteValueAreExplicit() {
        selectRectangularComplexMode()

        listOf(
            "i=i" to "1",
            "i≠1" to "1",
            "i=2" to "0",
            "2+0i=2" to "1",
            "not(i)" to "ERROR: DATA TYPE",
            "iand1" to "ERROR: DATA TYPE",
            "abs(3+4i)" to "5",
            "i>0" to "ERROR: DATA TYPE"
        ).forEach { (expression, expected) ->
            assertEquals(expected, submitRaw(expression), expression)
        }
    }

    @Test
    fun phaseThreeExpressionsWorkForGraphsAndCommaRoutesThroughExistingEditors() {
        assertEquals(1.0, CalculatorDisplayMemory.evaluateForGraph("X>0andX≤2", 1.0))
        assertEquals(0.0, CalculatorDisplayMemory.evaluateForGraph("X>0andX≤2", 3.0))
        assertEquals(2.0, CalculatorDisplayMemory.evaluateForGraph("min(X,2)", 3.0))

        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.COMMA))
        assertEquals(",", YEqualsMemory.equation(0))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.WINDOW))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.COMMA))
        assertEquals(",", WindowSettingsMemory.value(0))
    }

    @Test
    fun approvedAlphaLockPersistsUsesTemporarySecondAndCancelsWithAlpha() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        assertEquals("A", CalculatorDisplayMemory.current())
        assertTrue(controller.state.alphaLocked)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SIN))
        assertEquals("Asin⁻¹(", CalculatorDisplayMemory.current())
        assertTrue(controller.state.alphaLocked)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        assertEquals(CalculatorView.COMPACT_MENU, controller.state.view)
        assertTrue(controller.state.alphaLocked)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals("Asin⁻¹(=", CalculatorDisplayMemory.current())
        assertTrue(controller.state.alphaLocked)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.WINDOW))
        assertEquals(CalculatorView.WINDOW, controller.state.view)
        assertTrue(controller.state.alphaLocked)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        assertFalse(controller.state.alphaLocked)
    }

    @Test
    fun testMenuNavigatesTabsRowsAndPastesLogicTokensIntoTheOriginEditor() {
        val controller = CalculatorController()
        CalculatorDisplayMemory.appendDigit('1')
        dispatchSecond(controller, CalculatorKey.MATH)

        val menu = controller.state.compactMenu!!
        assertEquals(CalculatorView.COMPACT_MENU, controller.state.view)
        assertEquals("TEST", menu.selectedTab.label)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("LOGIC", menu.selectedTab.label)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        assertEquals("or", menu.selectedItem.label)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        assertEquals(2, menu.selectedItemIndex)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))

        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals("1or", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.appendDigit('0')
        CalculatorDisplayMemory.submit()
        assertEquals("1", CalculatorDisplayMemory.allSubmitted().last().result)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        dispatchSecond(controller, CalculatorKey.MATH)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_3))
        assertEquals(CalculatorView.Y_EQUALS, controller.state.view)
        assertEquals(">", YEqualsMemory.equation(0))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.WINDOW))
        WindowSettingsMemory.clearSelected()
        dispatchSecond(controller, CalculatorKey.MATH)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_4))
        assertEquals(CalculatorView.WINDOW, controller.state.view)
        assertEquals("≥", WindowSettingsMemory.value(0))
    }

    @Test
    fun operandsAndSignsFollowComparisonsInEveryEditor() {
        val controller = CalculatorController()
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun relation(key: CalculatorKey) { dispatchSecond(controller, CalculatorKey.MATH); press(key) }
        fun logic(key: CalculatorKey) { dispatchSecond(controller, CalculatorKey.MATH); press(CalculatorKey.RIGHT, key) }

        // Home used to drop everything but digits here, because it did not know that an operand may follow.
        listOf(CalculatorKey.DIGIT_1 to "=", CalculatorKey.DIGIT_4 to "≥").forEach { (key, sign) ->
            press(CalculatorKey.CLEAR, CalculatorKey.DIGIT_5)
            relation(key)
            press(CalculatorKey.VARIABLE)
            assertEquals("5${sign}X", CalculatorDisplayMemory.current())
            CalculatorDisplayMemory.backspaceAtCursor()
            press(CalculatorKey.SIN, CalculatorKey.DIGIT_2, CalculatorKey.CLOSE_PARENTHESIS)
            assertEquals("5${sign}sin(2)", CalculatorDisplayMemory.current())
        }
        press(CalculatorKey.CLEAR, CalculatorKey.DIGIT_5)
        relation(CalculatorKey.DIGIT_1)
        press(CalculatorKey.DIGIT_5)
        dispatchSecond(controller, CalculatorKey.COMMA)
        press(CalculatorKey.DIGIT_0)
        logic(CalculatorKey.DIGIT_1)
        press(CalculatorKey.OPEN_PARENTHESIS, CalculatorKey.DECIMAL, CalculatorKey.DIGIT_5, CalculatorKey.CLOSE_PARENTHESIS)
        assertEquals("5=5EE0and(0.5)", CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER)
        assertEquals("1", CalculatorDisplayMemory.allSubmitted().last().result)

        listOf<Pair<() -> Unit, () -> String>>(
            { dispatchSecond(controller, CalculatorKey.MODE) } to CalculatorDisplayMemory::current,
            { press(CalculatorKey.Y_EQUALS) } to { YEqualsMemory.equation(0) },
            { press(CalculatorKey.WINDOW, CalculatorKey.CLEAR) } to { WindowSettingsMemory.value(0) }
        ).forEach { (open, text) ->
            open()
            press(CalculatorKey.DIGIT_1)
            relation(CalculatorKey.DIGIT_3)
            press(CalculatorKey.DIGIT_2)
            listOf(CalculatorKey.DIGIT_1 to "and", CalculatorKey.DIGIT_3 to "xor").forEach { (key, operator) ->
                val before = text()
                logic(key)
                press(CalculatorKey.NEGATIVE, CalculatorKey.DIGIT_3)
                // The sign belongs to the operand after the word, not to the one before it.
                assertEquals("$before$operator-3", text())
            }
        }
    }

    @Test
    fun conditionsMenuPastesItsSixteenFormsAndClearChangesNothing() {
        val controller = CalculatorController()
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun openConditions() = press(CalculatorKey.SECOND, CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.RIGHT)
        press(CalculatorKey.DIGIT_7)
        openConditions()
        assertEquals("CONDITIONS", controller.state.compactMenu!!.selectedTab.label)
        press(CalculatorKey.CLEAR)
        assertEquals(CalculatorView.HOME to "7", controller.state.view to CalculatorDisplayMemory.current())

        val digits = listOf(
            CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_4, CalculatorKey.DIGIT_5,
            CalculatorKey.DIGIT_6, CalculatorKey.DIGIT_7, CalculatorKey.DIGIT_8, CalculatorKey.DIGIT_9, CalculatorKey.DIGIT_0
        ).map(::listOf)
        val letters = "ABCDEF".map { letter -> listOf(CalculatorKey.ALPHA, alphaKey(CalculatorVariable.fromSymbol(letter)!!)) }
        val pasted = (digits + letters).map { keys ->
            CalculatorDisplayMemory.clearCurrent()
            openConditions()
            press(*keys.toTypedArray())
            assertEquals(CalculatorView.HOME, controller.state.view, keys.toString())
            assertEquals(CalculatorDisplayMemory.current().length, CalculatorDisplayMemory.cursorPosition())
            CalculatorDisplayMemory.current()
        }
        assertEquals(
            listOf(
                "X≤", "X<", "X≥", "X>", "≤XandX≤", "<XandX<", "≤XandX<", "<XandX≤", "X=", "X≠",
                "abs(X)≤", "abs(X)<", "abs(X)≥", "abs(X)>", "abs(X)=", "abs(X)≠"
            ),
            pasted
        )
    }

    @Test
    fun mathMenuExposesApprovedTabsTokensAndDeferredRows() {
        val controller = CalculatorController()
        CalculatorDisplayMemory.appendDigit('2')
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))

        val menu = controller.state.compactMenu!!
        assertEquals(listOf("MATH", "NUM", "CMPLX", "PROB", "FRAC"), menu.definition.tabs.map { it.label })
        assertEquals(13, menu.selectedTab.items.size)
        assertEquals(emptyList(), menu.selectedTab.items.filterNot { it.available }.map { it.label })

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_3))
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals("2³", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.submit()
        assertEquals("8", CalculatorDisplayMemory.allSubmitted().last().result)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals("logBASE(", CalculatorDisplayMemory.current())
    }

    @Test
    fun mathMenuCubeRootAndProbabilityRowsEvaluate() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_4))
        enter("27")
        CalculatorDisplayMemory.submit()
        assertEquals("3", CalculatorDisplayMemory.allSubmitted().last().result)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        repeat(3) { controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT)) }
        assertEquals("PROB", controller.state.compactMenu!!.selectedTab.label)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_5))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        repeat(3) { controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT)) }
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        CalculatorDisplayMemory.submit()
        assertEquals("20", CalculatorDisplayMemory.allSubmitted().last().result)

        listOf("rand", "randInt(", "randNorm(", "randBin(", "randIntNoRep(").zip(
            listOf(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_5, CalculatorKey.DIGIT_6, CalculatorKey.DIGIT_7, CalculatorKey.DIGIT_8)
        ).forEach { (text, key) ->
            (listOf(CalculatorKey.MATH) + List(3) { CalculatorKey.RIGHT } + key).forEach { controller.dispatch(CalculatorInputEvent(it)) }
            assertEquals(text, CalculatorDisplayMemory.current())
            CalculatorDisplayMemory.clearCurrent()
        }
    }

    private fun randomList(entry: String, work: CalculationWork = CalculationWork(CalculationWork.HOME_STEPS)): List<BigDecimal> {
        val outcome = HomeCalculation(entry, CalculatorDisplayMemory.snapshot()).run(work)
        return when (val value = assertIs<HomeOutcome.Succeeded>(outcome, "$entry: $outcome").result.value) {
            is CalculatorListValue -> value.values.map { it.real }
            is CalculatorScalarValue -> listOf(value.real)
            is CalculatorMatrixValue -> value.cells
            CalculatorDone -> emptyList()
        }
    }

    @Test
    fun aSeedRepeatsEveryRandomFunctionAndSurvivesARestart() {
        val file = TEST_CONFIG.resolve("mi84_calc_random.txt")
        val entries = listOf("rand", "rand+rand", "10rand", "randInt(1,1EE12)", "randNorm(0,1,3)", "randBin(20,.5)", "randIntNoRep(1,20)", "rand(3")
        fun answers() = entries.map(::submitRaw)
        val fresh = answers()
        assertEquals("7", submitRaw("7->rand"))
        val seven = answers()
        assertTrue(fresh.indices.all { fresh[it] != seven[it] || entries[it].startsWith("randBin") })
        submitRaw("0->rand")
        assertEquals(fresh, answers(), "0 is the seed of a new calculator")
        // As on the reference, the sign and the fraction of a seed do not count, but are answered.
        assertEquals("-7.9", submitRaw("-7.9->rand"))
        assertEquals(seven, answers())
        assertEquals("0.5", submitRaw("rand*0+.5->rand"))
        assertEquals(fresh, answers())

        // A restart goes on with the sequence; a damaged or missing file leaves the seed of a new one.
        val saved = Files.readAllLines(file, StandardCharsets.UTF_8)
        val next = answers()
        setField(CalculatorRandomMemory, "state", NEW_RANDOM_STATE)
        Files.write(file, saved, StandardCharsets.UTF_8)
        invokePrivateNoArg(CalculatorRandomMemory, "load")
        assertEquals(next, answers())
        setField(CalculatorRandomMemory, "state", NEW_RANDOM_STATE)
        listOf(listOf("not a state"), emptyList()).forEach {
            Files.write(file, it, StandardCharsets.UTF_8)
            invokePrivateNoArg(CalculatorRandomMemory, "load")
            assertEquals(NEW_RANDOM_STATE, CalculatorRandomMemory.state)
        }
        assertEquals(fresh, answers())
        // The first numbers of a new calculator are part of what saved states mean.
        setField(CalculatorRandomMemory, "state", NEW_RANDOM_STATE)
        assertEquals(FIRST_RANDOM_NUMBERS, List(3) { submitRaw("rand") })
    }

    @Test
    fun randomFunctionsStayInTheirRangesAndLookRandom() {
        fun List<BigDecimal>.whole() = map { it.toBigIntegerExact().toLong() }
        val unit = randomList("rand(999)")
        assertTrue(unit.all { it.signum() > 0 && it < BigDecimal.ONE } && unit.toSet().size == 999)
        assertEquals(0.5, unit.sumOf { it.toDouble() } / 999, 0.05)
        // Either end may come first, and both can be drawn about equally often.
        listOf("randInt(-1,4,999)", "randInt(4,-1,999)").forEach { entry ->
            val counts = randomList(entry).whole().groupingBy { it }.eachCount()
            assertEquals((-1L..4L).toSet(), counts.keys)
            assertTrue(counts.values.all { it in 110..230 }, "$entry: $counts")
        }
        assertEquals(listOf(2L, 2L, 2L), randomList("randInt(2,2,3)").whole())
        val normal = randomList("randNorm(100,15,999)").map { it.toDouble() }
        val mean = normal.average()
        assertEquals(100.0, mean, 2.5)
        assertEquals(15.0, Math.sqrt(normal.sumOf { (it - mean) * (it - mean) } / 998), 2.0)
        assertEquals(listOf(5L, 5L), randomList("randNorm(5,0,2)").whole())
        val binomial = randomList("randBin(20,.3,999)").whole()
        assertTrue(binomial.all { it in 0..20 })
        assertEquals(6.0, binomial.average(), 0.4)
        assertEquals(listOf(0L, 0L, 0L, 10L), randomList("randBin(10,0,3)").whole() + randomList("randBin(10,1)").whole())

        // Every element is there once; an interval larger than any list is never written out.
        assertEquals((1L..999L).toSet(), randomList("randIntNoRep(1,999)").whole().toSet())
        assertEquals((1L..6L).toList(), randomList("randIntNoRep(6,1)").whole().sorted())
        listOf("randIntNoRep(1,1EE18,999)" to 1000000000000000000L, "randIntNoRep(1,1000,999)" to 1000L).forEach { (entry, last) ->
            val values = randomList(entry).whole()
            assertTrue(values.toSet().size == 999 && values.all { it in 1..last }, entry)
        }
        assertEquals(1, randomList("randInt(1,6,1)").size)
        listOf("mean(randInt(1,6,50))", "max(randInt(1,6),0)", "sum(rand(5))", "dim(randIntNoRep(1,9))", "Σ(rand,K,1,5)", "rand5", "2^rand")
            .forEach { assertEquals(1, randomList(it).size, it) }
    }

    @Test
    fun randomFunctionsCheckTheirArgumentsFirst() {
        submitRaw("42->rand")
        submitRaw("{1,2}->L1")
        val state = CalculatorRandomMemory.state
        mapOf(
            CalculatorError.DOMAIN to listOf(
                "rand(0)", "rand(-1)", "rand(2.5)", "randInt(1.5,6)", "randInt(1,6,0)", "randInt(1,6,2.5)", "randNorm(0,1,0)",
                "randBin(0,.5)", "randBin(1.5,.5)", "randBin(-1,.5)", "randBin(10,1.1)", "randBin(10,-.1,3)", "randBin(10,.5,0)",
                "randIntNoRep(1,6,7)", "randIntNoRep(1,6,0)", "randIntNoRep(1.5,6)", "randIntNoRep(1,6,1000)"
            ),
            CalculatorError.INVALID_DIMENSION to listOf("rand(1000)", "randInt(1,6,1000)", "randIntNoRep(1,1000)", "randIntNoRep(1,1EE12)"),
            CalculatorError.ARGUMENT to listOf("randInt(1)", "randNorm(1,2,3,4)", "randBin(10)", "randIntNoRep(1)", "rand(1,2)"),
            CalculatorError.DATA_TYPE to listOf(
                "randInt(i,6)", "rand(i)", "randNorm(0,i,3)", "i->rand", "{1,2}->rand", "sum(randInt(1,6))", "{rand(3)}", "rand(3)+[[1]]"
            ),
            CalculatorError.SYNTAX to listOf("5->rand(2)", "5->randInt(1,6)", "randInt(1,6))"),
            CalculatorError.UNSUPPORTED_VALUE to listOf("randInt(1,1EE20)"),
            CalculatorError.DIMENSION_MISMATCH to listOf("rand(3)+{1,2}"),
            CalculatorError.UNSUPPORTED_LIST to listOf("randInt(L1,6)", "randInt(1,L1,3)", "rand(L1)", "rand(2)->A", "randIntNoRep({1},6)"),
            CalculatorError.DIVISION_BY_ZERO to listOf("rand/0", "{rand,1/0}")
        ).forEach { (error, entries) ->
            entries.forEach { entry ->
                val actual = (HomeCalculation(entry, CalculatorDisplayMemory.snapshot()).run() as? HomeOutcome.Failed)?.failure?.error
                assertEquals(error, actual, entry)
                submitRaw(entry)
                assertEquals(state, CalculatorRandomMemory.state, "$entry must draw nothing")
            }
        }
        assertEquals("{1 2}", submitRaw("L1"))

        // Trials are work: many of them wait on the other thread, and end at the limit or a stop.
        fun error(entry: String, work: CalculationWork) =
            (HomeCalculation(entry, CalculatorDisplayMemory.snapshot()).run(work) as? HomeOutcome.Failed)?.failure?.error
        assertEquals(CalculatorError.WORK_LIMIT, error("randBin(1EE30,.5)", CalculationWork(1000)))
        assertEquals(CalculatorError.WORK_LIMIT, error("randInt(1,6,900)", CalculationWork(800)))
        assertEquals(CalculatorError.BREAK, error("randBin(1000,.5)", CalculationWork(CalculationWork.HOME_STEPS).also(CalculationWork::stop)))
        val calculation = HomeCalculation("randBin(1000,.5)", CalculatorDisplayMemory.snapshot())
        assertTrue(calculation.mayTakeLong && calculation.run() == calculation.run())
        assertEquals(state, CalculatorRandomMemory.state)
        val controller = CalculatorSession().controller
        CalculatorDisplayMemory.appendRecalledHistory("randBin(1EE9,.5)")
        stoppedBeforeItRuns {
            controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
            controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        }
        settle(controller) { controller.state.calculation != null }
        assertEquals(CalculatorError.BREAK, controller.state.homeError?.failure?.error)
        assertEquals(state, CalculatorRandomMemory.state)
    }

    @Test
    fun onlyCommittedResultsUseUpRandomNumbers() {
        val session = CalculatorSession()
        val controller = session.controller
        val answer = submitRaw("randInt(1,1EE9)")
        val state = CalculatorRandomMemory.state
        val file = TEST_CONFIG.resolve("mi84_calc_random.txt")
        val written = Files.getLastModifiedTime(file)
        // Reading, recalling and changing how the answer is shown keep it.
        assertEquals(answer, submitRaw("Ans"))
        // Screens show one value for each place however often, and in which order, they are drawn.
        YEqualsMemory.setEquation(0, "rand")
        val points = listOf(-1.0, 0.0, 0.5, 3.0)
        fun drawn(points: List<Double>, text: String = "Y₁") = points.associateWith { CalculatorDisplayMemory.evaluateForGraph(text, it) }
        val shown = drawn(points)
        assertTrue(shown.values.all { it!! > 0 && it < 1 } && shown.values.toSet().size == 4)
        assertEquals(shown, drawn(points.reversed()))
        val binomial = "randBin(50,.5)+X"
        settle(controller) { drawn(points, binomial).values.any { it == null } }
        assertEquals(drawn(points, binomial), drawn(points.reversed(), binomial))
        TableSettingsMemory.restore("rand", "1", TableEntryMode.AUTO, TableEntryMode.AUTO)
        assertEquals(1, List(3) { CalculatorDisplayMemory.evaluateRealForListEntry("rand") }.toSet().size)
        assertEquals(state, CalculatorRandomMemory.state)
        TableSettingsMemory.restore("0", "1", TableEntryMode.AUTO, TableEntryMode.AUTO)
        assertEquals(written, Files.getLastModifiedTime(file), "Nothing is written while a screen is drawn")
        // The numbers belong to the state, so an answer that draws changes the graph.
        submitRaw("rand")
        assertTrue(drawn(points).values.none { it in shown.values })
    }

    @Test
    fun randIsOneTokenBesideItsParenthesis() {
        fun editing(text: String) = text.indices.map { ExpressionEditingTokens.tokenBoundaryAt(text, it) { start ->
            ExpressionEditingTokens.homeTokenStartingAt(text, start)
        } }
        assertEquals(listOf(0, 0, 0, 0, 4, 5), editing("rand(3"))
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 0, 0, 8), editing("randInt(1"))
        CalculatorDisplayMemory.appendMenuToken("rand")
        CalculatorDisplayMemory.appendOpenParenthesis()
        enter("3")
        assertEquals("rand(3", CalculatorDisplayMemory.current())
        repeat(3) { CalculatorDisplayMemory.backspaceAtCursor() }
        assertEquals("", CalculatorDisplayMemory.current())
        // `and` at the end of rand is not the operator.
        listOf("randand1", "rand>0", "not(rand)").forEach { assertTrue(submitRaw(it) in setOf("0", "1"), it) }
    }

    @Test
    fun mathDisplayTokensRecognizeCompleteAndInProgressNotation() {
        val squareRoot =
            assertIs<MathDisplayToken.Root>(MathDisplayTokens.firstIn("2+sqrt(1+frac(1,2))"))
        assertEquals(2, squareRoot.start)
        assertEquals("1+frac(1,2)", squareRoot.radicand)
        assertEquals(null, squareRoot.index)
        assertTrue(squareRoot.complete)

        val nthRoot =
            assertIs<MathDisplayToken.Root>(MathDisplayTokens.firstIn("nthRoot(27,3"))
        assertEquals("27", nthRoot.radicand)
        assertEquals("3", nthRoot.index)
        assertEquals(RootFieldOrder.RADICAND_THEN_INDEX, nthRoot.fieldOrder)
        assertTrue(nthRoot.secondFieldEntered)
        assertFalse(nthRoot.complete)

        val indexedRoot =
            assertIs<MathDisplayToken.Root>(MathDisplayTokens.firstIn("root(3,27"))
        assertEquals("27", indexedRoot.radicand)
        assertEquals("3", indexedRoot.index)
        assertEquals(RootFieldOrder.INDEX_THEN_RADICAND, indexedRoot.fieldOrder)
        assertTrue(indexedRoot.secondFieldEntered)

        val permutation =
            assertIs<MathDisplayToken.Combinatoric>(MathDisplayTokens.firstIn("nPr(10,2"))
        assertEquals("10", permutation.leftOperand)
        assertEquals('P', permutation.operator)
        assertEquals("2", permutation.rightOperand)
        assertTrue(permutation.rightOperandEntered)
        assertFalse(permutation.complete)

        val combination =
            assertIs<MathDisplayToken.Combinatoric>(MathDisplayTokens.firstIn("4+nCr(8,3)"))
        assertEquals(2, combination.start)
        assertEquals('C', combination.operator)
        assertTrue(combination.complete)
    }

    @Test
    fun mathMenuNumAndFracRowsOpenTheSharedFractionEditor() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("NUM", controller.state.compactMenu!!.selectedTab.label)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RECIPROCAL))
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertFalse(controller.state.fractionTemplate!!.mixedNumber)

        controller.state.fractionTemplate = null
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        repeat(4) { controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT)) }
        assertEquals("FRAC", controller.state.compactMenu!!.selectedTab.label)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        assertTrue(controller.state.fractionTemplate!!.mixedNumber)
    }

    @Test
    fun rightAdvancesIndexedRootAndCombinatoricFieldsThenExitsTheirNotation() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_5))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_3))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("root(3,", CalculatorDisplayMemory.current())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_7))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("root(3,27)", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.submit()
        assertEquals("3", CalculatorDisplayMemory.allSubmitted().last().result)

        // An unfinished prefix entry saved by an earlier version still advances field by field.
        CalculatorDisplayMemory.appendMenuToken("nPr(5")
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("nPr(5,", CalculatorDisplayMemory.current())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ADD))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        assertEquals("nPr(5,2)+1", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.submit()
        assertEquals("21", CalculatorDisplayMemory.allSubmitted().last().result)

        // The same key presses, starting from the menu, now fill the two sides of the infix sign.
        listOf(CalculatorKey.DIGIT_2 to "5ℙ2+1", CalculatorKey.DIGIT_3 to "5ℂ2+1").forEach { (row, expected) ->
            controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
            repeat(3) { controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT)) }
            controller.dispatch(CalculatorInputEvent(row))
            assertEquals(0, CalculatorDisplayMemory.cursorPosition())
            listOf(
                CalculatorKey.DIGIT_5, CalculatorKey.RIGHT, CalculatorKey.DIGIT_2, CalculatorKey.RIGHT,
                CalculatorKey.ADD, CalculatorKey.DIGIT_1
            ).forEach { controller.dispatch(CalculatorInputEvent(it)) }
            assertEquals(expected, CalculatorDisplayMemory.current())
            CalculatorDisplayMemory.submit()
        }
        assertEquals(listOf("21", "11"), CalculatorDisplayMemory.allSubmitted().takeLast(2).map { it.result })
    }

    @Test
    fun completedCombinatoricsTraverseBothOperandsWithoutHiddenCursorStops() {
        listOf("nPr(12,3)", "nCr(12,3)").forEach { expression ->
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendMenuToken(expression)
            val controller = CalculatorController()

            controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
            assertEquals(expression.lastIndex, CalculatorDisplayMemory.cursorPosition())
            controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
            assertEquals(expression.lastIndex - 1, CalculatorDisplayMemory.cursorPosition())
            controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
            assertEquals(expression.indexOf(','), CalculatorDisplayMemory.cursorPosition())
            assertEquals(
                MathCursorField.COMBINATORIC_OPERAND,
                MathDisplayTokens.cursorFieldAt(
                    expression,
                    CalculatorDisplayMemory.cursorPosition()
                )
            )

            controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
            assertEquals(expression.indexOf(',') + 1, CalculatorDisplayMemory.cursorPosition())
            controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
            assertEquals(expression.lastIndex, CalculatorDisplayMemory.cursorPosition())
            controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
            assertEquals(expression.length, CalculatorDisplayMemory.cursorPosition())
            assertEquals(
                null,
                MathDisplayTokens.cursorFieldAt(
                    expression,
                    CalculatorDisplayMemory.cursorPosition()
                )
            )
        }
    }

    @Test
    fun compactMenuDirectViewKeysCancelItAndNonEditorOriginsReturnHome() {
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.MATH)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.WINDOW))
        assertEquals(CalculatorView.WINDOW, controller.state.view)
        assertEquals(null, controller.state.compactMenu)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.MODE))
        dispatchSecond(controller, CalculatorKey.MATH)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals("=", CalculatorDisplayMemory.current())
    }

    @Test
    fun booleanWordOperatorsMoveOverwriteAndDeleteAsWholeEditorTokens() {
        listOf("and", "or", "xor").forEach { operator ->
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory("1${operator}0")

            CalculatorDisplayMemory.moveCursorLeft()
            assertEquals(operator.length + 1, CalculatorDisplayMemory.cursorPosition())
            CalculatorDisplayMemory.moveCursorLeft()
            assertEquals(1, CalculatorDisplayMemory.cursorPosition())
            CalculatorDisplayMemory.moveCursorRight()
            assertEquals(operator.length + 1, CalculatorDisplayMemory.cursorPosition())
            CalculatorDisplayMemory.moveCursorLeft()
            CalculatorDisplayMemory.appendDigit('9')
            assertEquals("190", CalculatorDisplayMemory.current())

            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory("1${operator}0")
            CalculatorDisplayMemory.moveCursorLeft()
            CalculatorDisplayMemory.moveCursorLeft()
            CalculatorDisplayMemory.deleteAtCursor()
            assertEquals("10", CalculatorDisplayMemory.current())
        }
    }

    @Test
    fun angleMarkersOverrideTheActiveAngleMode() {
        submitRaw("sin(30°)")
        assertEquals(
            0.5,
            CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toDouble(),
            1.0e-15
        )

        selectDegreeMode()
        submitRaw("sin((π/2)ʳ)")
        assertEquals(
            1.0,
            CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toDouble(),
            1.0e-15
        )
    }

    @Test
    fun angleCoordinateConversionsRespectDegreeAndRadianModes() {
        listOf(
            "R►Pr(3,4)" to 5.0,
            "R►Pθ(0,1)" to Math.PI / 2.0,
            "P►Rx(2,π)" to -2.0,
            "P►Ry(2,π/2)" to 2.0
        ).forEach { (expression, expected) ->
            submitRaw(expression)
            assertEquals(
                expected,
                CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toDouble(),
                1.0e-12
            )
        }

        selectDegreeMode()
        listOf(
            "R►Pθ(0,1)" to "90",
            "P►Rx(2,60)" to "1",
            "P►Ry(2,30)" to "1"
        ).forEach { (expression, expected) ->
            assertEquals(expected, submitRaw(expression), expression)
        }
    }

    @Test
    fun degreesMinutesSecondsAreOneNumberOfDegreesInBothAngleModes() {
        fun shows(vararg cases: Pair<String, String>) = cases.forEach { (entry, shown) -> assertEquals(shown, submitRaw(entry), entry) }
        // Captured in Radian mode: the value itself is not converted, a marker after it converts all of it.
        shows(
            "30°15'30\"" to "30.25833333", "30°15'" to "30.25", "-30°15'" to "-30.25", "30°75'90\"" to "31.275",
            "1.5°30.5'10.25\"" to "2.011180556", "1EE1°30'" to "10.5", ".5°.5'" to "0.5083333333",
            "30°15'+1" to "31.25", "30°15'(2)" to "60.5", "30°15'π" to "95.03317777", "2(30°15')" to "60.5",
            "30°15'^2" to "915.0625", "30°15'*-2" to "-60.5", "{30°15',-1°30'}" to "{30.25 -1.5}",
            "sin(30°15')" to "-0.9191536942", "30°15'°" to "0.5279620987", "sin(30°15'°)" to "0.503773977",
            "30°15'ʳ" to "30.25",
            // Alone the degree marker keeps its earlier meaning, also before every factor but a typed number.
            "30°" to "0.5235987756", "30°+1" to "1.523598776", "30°^2" to "0.2741556778", "30°(2)" to "1.047197551",
            "30°*2" to "1.047197551", "30°π" to "1.644934067", "(30)°15" to "7.853981634", "(30°)15" to "7.853981634",
            "30ʳ15" to "450", "30°15'(30)" to "907.5"
        )
        submitRaw("30->A")
        shows("A°15" to "7.853981634", "30°A" to "15.70796327")
        // A typed number after typed degrees is minutes; without its mark it is never a factor.
        val incomplete = listOf("30°15", "30°2", "30°.5", "30°15°", "30°15ʳ", "30°15+1", "30°15(2)", "sin(30°15)", "{1,30°15}", "30°15►DMS")
        fun rejectsIncomplete() = incomplete.forEach { entry ->
            assertEquals("ERROR: SYNTAX", submitRaw(entry), entry)
            assertEquals(null, CalculatorDisplayMemory.evaluateForGraph(entry, 1.0), entry)
        }
        rejectsIncomplete()
        assertEquals(31.25, CalculatorDisplayMemory.evaluateForGraph("X+30°15'", 1.0))
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("X+30°15'10", 1.0))
        assertEquals(0, BigDecimal("30.255").compareTo(CalculatorDisplayMemory.evaluateRealForListEntry("30°15'18\"")))

        selectDegreeMode()
        shows("30°" to "30", "30°15'" to "30.25", "sin(30°15')" to "0.503773977", "30°15'°" to "30.25", "30°15'ʳ" to "1733.19733",
            "30°(2)" to "60", "30°*2" to "60", "(30)°15" to "450")
        rejectsIncomplete()

        // An answer saved when 30°15 still multiplied keeps its bytes; only evaluating it again fails.
        val displayFile = TEST_CONFIG.resolve("mi84_calc_display_memory.txt")
        val legacyRow = "entry\t30°15\t450\t450\t"
        Files.write(displayFile, listOf("current\t30°15", "x\t0", legacyRow), StandardCharsets.UTF_8)
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals("30°15" to "450", CalculatorDisplayMemory.current() to CalculatorDisplayMemory.allSubmitted().single().result)
        CalculatorDisplayMemory.clearCurrent()
        assertEquals(listOf("451", "ERROR: SYNTAX"), listOf("Ans+1", "30°15").map(::submitRaw))
        assertEquals(legacyRow, Files.readAllLines(displayFile, StandardCharsets.UTF_8)[2])
    }

    @Test
    fun dmsConversionOnlyChangesHowARealAnswerIsShown() {
        fun shows(vararg cases: Pair<String, String>) = cases.forEach { (entry, shown) -> assertEquals(shown, submitRaw(entry), entry) }
        shows(
            "30°15'30\"►DMS" to "30°15'30\"", "Ans►DMS" to "30°15'30\"", "30.5►DMS" to "30°30'0\"", "-30.5►DMS" to "-30°30'0\"",
            "0►DMS" to "0°0'0\"", "1/3►DMS" to "0°20'0\"", ".5°►DMS" to "0°0'31.416\"", "π►DMS" to "3°8'29.734\"",
            // Thousandths of a second, or hundredths below one second and from 100000 degrees.
            "1.23456789►DMS" to "1°14'4.444\"", "12345.6789123►DMS" to "12345°40'44.084\"",
            "123456.789123►DMS" to "123456°47'20.84\"", ".001►DMS" to "0°0'3.6\"", ".00012345►DMS" to "0°0'0.44\"",
            "1EE-5►DMS" to "0°0'0.04\"", "-1EE-5►DMS" to "-0°0'0.04\"", "1EE-6►DMS" to "0°0'0\"",
            // Seconds carry into minutes and degrees; from a million on the answer stays a number.
            "59.9999999►DMS" to "60°0'0\"", ".9999998►DMS" to "0°59'59.999\"", "999999.9999999►DMS" to "1000000°0'0\"",
            "1234567.891►DMS" to "1234567.891", "1EE10►DMS" to "1E10",
            // Ans is the value, never the text, and no longer counts as a fraction.
            "1.99999999►DMS" to "2°0'0\"", "Ans" to "1.99999999", "frac(1,2)►DMS" to "0°30'0\"", "Ans" to "0.5",
            "Ans►Frac" to "1/2", "Ans►DMS" to "0°30'0\"", "Ans+frac(1,2)" to "1"
        )
        selectNumberDisplay("Sci", "2")
        shows("30.5►DMS" to "30°30'0\"", "1.23456789►DMS" to "1°14'4.444\"", "1EE10►DMS" to "1.00E10")
        selectNumberDisplay("Normal", "Float")
        selectRectangularComplexMode()
        shows("sqrt(-4)►DMS" to "ERROR: DATA TYPE", "i*i►DMS" to "ERROR: DATA TYPE", "real(i*i)►DMS" to "-1°0'0\"")

        // Reusing the row types the shown value; storing and reloading keep every digit.
        submitRaw("30.123456789►DMS")
        val row = CalculatorDisplayMemory.historyLineFromNewest(1)!!
        assertEquals("30°7'24.444\"" to row.text, row.text to CalculatorDisplayMemory.editableTextForHistoryLine(row))
        invokePrivateNoArg(CalculatorDisplayMemory, "save")
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals("30°7'24.444\"", CalculatorDisplayMemory.allSubmitted().last().result)
        submitRaw("Ans->A")
        assertEquals(0, BigDecimal("30.123456789").compareTo(CalculatorVariableMemory.value(CalculatorVariable.A).real))
        assertEquals("30.12345667", submitRaw(row.text))
    }

    @Test
    fun angleMarksAreCompleteOperandsForEveryFollowingKey() {
        val controller = CalculatorController()
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun angle(row: CalculatorKey) = dispatchSecond(controller, CalculatorKey.APPS).also { press(row) }
        press(CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_0)
        angle(CalculatorKey.DIGIT_1)
        press(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_5)
        angle(CalculatorKey.DIGIT_2)
        press(CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_0)
        dispatchAlpha(controller, CalculatorKey.ADD)
        assertEquals("30°15'30\"" to ModifierLayer.NORMAL, CalculatorDisplayMemory.current() to controller.state.modifier)

        // Every mark is one cursor step.
        press(CalculatorKey.LEFT, CalculatorKey.DELETE, CalculatorKey.LEFT, CalculatorKey.LEFT)
        assertEquals("30°15'30" to 6, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition())
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("30°1530" to 5, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition())

        listOf("30°", "30°15'", "30°15'30\"", "(π/6)ʳ").forEach { angle ->
            listOf(
                CalculatorKey.ADD to "+", CalculatorKey.SUBTRACT to "-", CalculatorKey.MULTIPLY to "*",
                CalculatorKey.DIVIDE to "/", CalculatorKey.POWER to "^()", CalculatorKey.SQUARE to "²",
                CalculatorKey.RECIPROCAL to "⁻¹", CalculatorKey.STORE to "->", CalculatorKey.VARIABLE to "X"
            ).forEach { (key, text) ->
                CalculatorDisplayMemory.clearCurrent()
                CalculatorDisplayMemory.appendRecalledHistory(angle)
                press(key)
                assertEquals(angle + text, CalculatorDisplayMemory.current())
            }
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory("sin($angle")
            press(CalculatorKey.CLOSE_PARENTHESIS)
            assertEquals("sin($angle)", CalculatorDisplayMemory.current())
        }
        // ►DMS converts Ans on a blank line; the marks need a number of their own.
        submitRaw("30.5")
        listOf(CalculatorKey.DIGIT_4 to "Ans►DMS", CalculatorKey.DIGIT_2 to "'").forEach { (row, text) ->
            angle(row)
            assertEquals(CalculatorView.HOME to text, controller.state.view to CalculatorDisplayMemory.current())
            CalculatorDisplayMemory.clearCurrent()
        }
    }

    @Test
    fun angleMenuShowsAllRowsAndPastesEveryToken() {
        val controller = CalculatorController()
        CalculatorDisplayMemory.appendDigit('3')
        CalculatorDisplayMemory.appendDigit('0')
        dispatchSecond(controller, CalculatorKey.APPS)

        val menu = controller.state.compactMenu!!
        assertEquals("ANGLE", menu.selectedTab.label)
        assertEquals(8, menu.selectedTab.items.size)
        assertEquals(
            listOf("°", "'", "ʳ", "►DMS", "R►Pr(", "R►Pθ(", "P►Rx(", "P►Ry("), menu.selectedTab.items.map { it.label }
        )
        assertTrue(menu.selectedTab.items.all { it.available })

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals("30°", CalculatorDisplayMemory.current())

        CalculatorDisplayMemory.clearCurrent()
        dispatchSecond(controller, CalculatorKey.APPS)
        repeat(7) { controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN)) }
        assertEquals("P►Ry(", controller.state.compactMenu!!.selectedItem.label)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        assertEquals("P►Ry(", CalculatorDisplayMemory.current())
    }

    @Test
    fun functionMenusOverlayTheirOriginAndContinueOnHomeOnlyFromScreensWithoutAnEntryLine() {
        val controller = CalculatorController()
        dispatchAlpha(controller, CalculatorKey.Y_EQUALS)

        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals(FunctionMenuTab.FRAC, controller.state.functionMenu!!.selectedTab)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals(FunctionMenuTab.FUNC, controller.state.functionMenu!!.selectedTab)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals(FunctionMenuTab.MTRX, controller.state.functionMenu!!.selectedTab)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals(FunctionMenuTab.YVAR, controller.state.functionMenu!!.selectedTab)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        dispatchAlpha(controller, CalculatorKey.WINDOW)
        assertEquals(CalculatorView.Y_EQUALS, controller.state.view)
        assertEquals(CatalogOrigin.GRAPH_EXPRESSION, controller.state.functionMenu!!.origin)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        assertEquals("abs(", YEqualsMemory.equation(0))
        assertEquals(null, controller.state.functionMenu)

        // A screen without an entry line stays until a row is chosen, which then continues on Home.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MODE))
        dispatchAlpha(controller, CalculatorKey.Y_EQUALS)
        assertEquals(CalculatorView.MODE, controller.state.view)
        assertEquals(CatalogOrigin.NO_ENTRY_LINE, controller.state.functionMenu!!.origin)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        assertEquals(CalculatorView.MODE, controller.state.view)
        dispatchAlpha(controller, CalculatorKey.WINDOW)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        assertEquals(CalculatorView.HOME to "abs(", controller.state.view to CalculatorDisplayMemory.current())
    }

    @Test
    fun varsUsesNestedWindowAndZoomTabsWithDeferredSiblingDomains() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.VARS))
        val menu = controller.state.compactMenu!!
        assertEquals(CompactMenuId.VARS, menu.currentDefinition.id)
        assertEquals(listOf("VARS", "Y-VARS"), menu.currentDefinition.tabs.map { it.label })

        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        assertEquals(CompactMenuId.VARS_WINDOW, menu.currentDefinition.id)
        assertEquals(listOf("X/Y", "T/θ", "U/V/W"), menu.currentDefinition.tabs.map { it.label })
        assertEquals(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "A", "B"),
            menu.selectedTab.items.map { it.hotkey }
        )
        assertEquals(
            listOf(
                "Xmin",
                "Xmax",
                "Xscl",
                "Ymin",
                "Ymax",
                "Yscl",
                "Xres",
                "ΔX",
                "ΔY",
                "XFact",
                "YFact",
                "TraceStep"
            ),
            menu.selectedTab.items.map { it.label }
        )
        assertFalse(menu.selectedTab.items[8].available)
        assertFalse(menu.selectedTab.items[9].available)
        assertFalse(menu.selectedTab.items[10].available)
        assertTrue(menu.selectedTab.items[11].available)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        assertEquals(CompactMenuId.VARS, menu.currentDefinition.id)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        assertEquals(CompactMenuId.VARS_ZOOM, menu.currentDefinition.id)
        assertEquals(listOf("ZX/ZY", "ZT/Zθ", "ZU"), menu.currentDefinition.tabs.map { it.label })
        assertEquals(
            listOf("ZXmin", "ZXmax", "ZXscl", "ZYmin", "ZYmax", "ZYscl", "ZXres"),
            menu.selectedTab.items.map { it.label }
        )
        assertTrue(menu.selectedTab.items.none { "ΔX" in it.label || "TraceStep" in it.label })

        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        assertEquals(CompactMenuId.Y_VARS_FUNCTION, menu.currentDefinition.id)
        assertEquals((1..9).map { "Y$it" } + "Y0", menu.selectedTab.items.map { it.label })
        assertEquals("0", menu.selectedTab.items.last().hotkey)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_4))
        assertEquals(CompactMenuId.Y_VARS_ON_OFF, menu.currentDefinition.id)
        assertEquals(listOf("1" to "FnOn", "2" to "FnOff"), menu.selectedTab.items.map { it.hotkey to it.label })
    }

    @Test
    fun varsSelectionsInsertBackedValuesAndRejectDeferredRows() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.VARS))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_9))
        assertEquals(CompactMenuId.VARS_WINDOW, controller.state.compactMenu!!.currentDefinition.id)
        assertEquals("", CalculatorDisplayMemory.current())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.APPS))
        assertEquals("TraceStep", CalculatorDisplayMemory.current())
        assertEquals(
            0.144927536232,
            CalculatorDisplayMemory.evaluateForGraph("TraceStep", 0.0)
        )
        CalculatorDisplayMemory.submit()
        val traceStep = CalculatorDisplayMemory.allSubmitted().last()
        assertEquals("0.1449275362", traceStep.result)
        assertEquals("0.144927536232", traceStep.rawResult!!.toPlainString())

        WindowSettingsMemory.restore(listOf("-4", "8", "2", "-3", "9", "3", "1", "0.25", "0.5"))
        ZoomMemory.storeCurrent()
        WindowSettingsMemory.restore(DEFAULT_WINDOW)
        submitRaw("ZXmin+ZYmax")
        assertEquals("5", CalculatorDisplayMemory.allSubmitted().last().result)
    }

    @Test
    fun f4YVarUsesTwoColumnNavigationWithY0Last() {
        val controller = CalculatorController()
        dispatchAlpha(controller, CalculatorKey.TRACE)
        val menu = controller.state.functionMenu!!
        assertEquals(FunctionMenuTab.YVAR, menu.selectedTab)
        assertEquals((1..9).map { it.toString() } + "0", menu.items.map { it.hotkey })

        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals(5, menu.selectedItemIndex)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        assertEquals(6, menu.selectedItemIndex)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        assertEquals(1, menu.selectedItemIndex)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_0))
        assertEquals("Y₀", CalculatorDisplayMemory.current())
        assertEquals(null, controller.state.functionMenu)
    }

    @Test
    fun yFunctionVariablesEvaluateAtTheCurrentGraphCoordinateAndDetectCycles() {
        YEqualsMemory.append("X+1")
        assertEquals(4.0, CalculatorDisplayMemory.evaluateForGraph("Y1", 3.0))
        assertEquals(4.0, CalculatorDisplayMemory.evaluateForGraph("Y₁", 3.0))

        YEqualsMemory.select(1)
        YEqualsMemory.append("2Y1")
        assertEquals(8.0, CalculatorDisplayMemory.evaluateForGraph("Y2", 3.0))

        YEqualsMemory.clearSelected()
        YEqualsMemory.append("Y2")
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("Y2", 3.0))
    }

    @Test
    fun scalarYFollowedByADigitCannotBecomeAYFunctionToken() {
        CalculatorVariableMemory.set(CalculatorVariable.Y, BigDecimal("5"))
        CalculatorDisplayMemory.appendVariable(CalculatorVariable.Y)
        CalculatorDisplayMemory.appendDigit('1')
        assertEquals("Y*1", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.submit()
        assertEquals("5", CalculatorDisplayMemory.allSubmitted().last().result)

        YEqualsMemory.append("X+1")
        submitRaw(ExpressionEditingTokens.yFunctionToken(1))
        assertEquals("1", CalculatorDisplayMemory.allSubmitted().last().result)
        assertEquals(4.0, CalculatorDisplayMemory.evaluateForGraph("Y₁", 3.0))

        YEqualsMemory.select(1)
        YEqualsMemory.append("Y")
        YEqualsMemory.appendDigit('2')
        assertEquals("Y*2", YEqualsMemory.equation(1))
    }

    @Test
    fun quitClosesTheFunctionMenuWithoutLeavingItsEditableView() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        dispatchAlpha(controller, CalculatorKey.WINDOW)
        assertEquals(CalculatorView.Y_EQUALS, controller.state.view)
        assertTrue(controller.state.functionMenu != null)

        dispatchSecond(controller, CalculatorKey.MODE)

        assertEquals(CalculatorView.Y_EQUALS, controller.state.view)
        assertEquals(null, controller.state.functionMenu)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)

        dispatchSecond(controller, CalculatorKey.MODE)
        assertEquals(CalculatorView.HOME, controller.state.view)
    }

    @Test
    fun fractionTemplatesProduceReducedFractionsUnlessDecimalInputIsPresent() {
        val controller = CalculatorController()
        dispatchAlpha(controller, CalculatorKey.Y_EQUALS)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        assertTrue(controller.state.fractionTemplate != null)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("frac(1,2)", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.submit()
        assertEquals("1/2", CalculatorDisplayMemory.allSubmitted().last().result)

        submitRaw("frac(1,2)+frac(1,3)")
        assertEquals("5/6", CalculatorDisplayMemory.allSubmitted().last().result)

        submitRaw("frac(1,2)+0.25")
        assertEquals("0.75", CalculatorDisplayMemory.allSubmitted().last().result)

        submitRaw("mixed(2,1,4)")
        assertEquals("9/4", CalculatorDisplayMemory.allSubmitted().last().result)
    }

    @Test
    fun answersAndFractionTypeChooseHowFractionsAreShown() {
        fun shows(vararg cases: Pair<String, String>) = cases.forEach { (entry, shown) -> assertEquals(shown, submitRaw(entry), entry) }
        shows(
            "frac(6,8)" to "3/4", "frac(4,2)" to "2", "frac(0,5)" to "0", "frac(-7,2)" to "-7/2", "frac(7,-2)" to "-7/2",
            "mixed(-2,1,3)+1" to "-4/3", "mixed(0,3,4)" to "3/4", "1/2" to "0.5", "frac(1.5,2)" to "0.75",
            "frac(1,2)+1/3" to "5/6", "frac(1,2)^2" to "1/4", "sqrt(frac(4,9))" to "2/3", "ln(1)+frac(1,3)" to "1/3",
            "frac(1,2)*π" to "1.570796327", "sqrt(2)*frac(1,2)" to "0.7071067812", "frac(1,2)+5EE-1" to "1",
            // Numerators have six digits at most and denominators four.
            "frac(1,9999)" to "1/9999", "frac(1,10000)" to "1E-4", "frac(999999,2)" to "999999/2",
            "frac(1000001,2)" to "500000.5", "frac(1,10000)+frac(1,2)" to "0.5001",
            // Ans continues as it was shown.
            "frac(1,3)" to "1/3", "Ans+1" to "4/3", ".25" to "0.25", "Ans+frac(1,2)" to "0.75", "2" to "2", "Ans+frac(1,2)" to "5/2",
            "{frac(1,2),1,.25}" to "{0.5 1 0.25}", "{frac(1,2),1,frac(-7,2)}" to "{1/2 1 -7/2}",
            "frac(1,3)->A" to "1/3", "A+frac(2,3)" to "1"
        )
        selectFractionModes(type = "Un/d")
        shows(
            "frac(7,2)" to "3_1/2", "frac(-7,2)" to "-3_1/2", "frac(1,2)" to "1/2", "frac(1999,2)" to "999_1/2",
            "frac(2001,2)" to "1000.5", "frac(1002,1001)" to "1_1/1001", "frac(1,2)+mixed(1,1,3)" to "1_5/6",
            "{frac(7,2),2}" to "{3_1/2 2}"
        )
        selectNumberDisplay("Sci", "2")
        shows("frac(7,2)" to "3_1/2", "frac(4,2)" to "2.00E0")
        selectNumberDisplay("Normal", "Float")
        selectFractionModes(type = "n/d", answers = "Dec")
        shows(
            "frac(7,2)" to "3.5", "Ans+1" to "4.5", "mixed(2,5,3)" to "3.666666667", "frac(1,1001)" to "9.99000999E-4",
            "3.5►Frac" to "7/2", "3.5►F↔D" to "7/2", "frac(7,2)►F↔D" to "3.5", "frac(7,2)►n/d↔Un/d" to "3_1/2"
        )
    }

    @Test
    fun fractionConversionsApproximateWithinTheStatedToleranceAndKeepRawAnswers() {
        fun shows(vararg cases: Pair<String, String>) = cases.forEach { (entry, shown) -> assertEquals(shown, submitRaw(entry), entry) }
        shows(
            ".75►Frac" to "3/4", "1/3►Frac" to "1/3", "355/113►Frac" to "355/113", "-.125►Frac" to "-1/8", "0►Frac" to "0",
            "5►Frac" to "5", "π►Frac" to "3.141592654", "sqrt(2)►Frac" to "1.414213562", "1/10000►Frac" to "1E-4",
            "123456/7►Frac" to "123456/7", "1234567/7►Frac" to "176366.7143", "1EE50►Frac" to "1E50", "1EE-50►Frac" to "1E-50",
            // One unit of the eleventh significant digit, as captured.
            ".33333333333►Frac" to "1/3", ".3333333333►Frac" to "0.3333333333", ".33333333332►Frac" to "0.3333333333",
            ".11111111112►Frac" to "1/9", ".11111111115►Frac" to "0.1111111112", "1234.3333333►Frac" to "3703/3",
            ".03333333333►Frac" to "0.0333333333", ".8888888888►Frac" to "0.8888888888",
            "frac(1,3)►Dec" to "0.3333333333", ".75►F↔D" to "3/4", "Ans►F↔D" to "0.75", "Ans►F↔D" to "3/4",
            "3.5►F↔D" to "7/2", "Ans►n/d↔Un/d" to "3_1/2", "Ans►n/d↔Un/d" to "7/2", "Ans►n/d↔Un/d" to "3_1/2",
            // Only Ans has its own form: other values change away from the MODE form, or stay without another one.
            "Ans" to "7/2", "mixed(3,1,2)►n/d↔Un/d" to "3_1/2", "frac(1,2)►n/d↔Un/d" to "1/2", "1000.5►n/d↔Un/d" to "2001/2",
            "{.5,.25,π}►Frac" to "{1/2 1/4 3.141592654}", "{frac(1,2),frac(7,2)}►Dec" to "{0.5 3.5}", "sum({.5,.25})►Frac" to "3/4"
        )
        // Every menu row starts from Ans on a blank line; F1 has the guide's row order.
        val controller = CalculatorController()
        fun rows(vararg choices: Pair<CalculatorKey, String>, open: () -> Unit) = choices.forEach { (key, text) ->
            open()
            controller.dispatch(CalculatorInputEvent(key))
            assertEquals(CalculatorView.HOME to text, controller.state.view to CalculatorDisplayMemory.current())
            CalculatorDisplayMemory.clearCurrent()
        }
        fun mathTab(tab: Int) = repeat(tab + 1) {
            controller.dispatch(CalculatorInputEvent(if (it == 0) CalculatorKey.MATH else CalculatorKey.RIGHT))
        }
        rows(CalculatorKey.DIGIT_1 to "Ans►Frac", CalculatorKey.DIGIT_2 to "Ans►Dec") { mathTab(0) }
        rows(CalculatorKey.MATH to "Ans►n/d↔Un/d", CalculatorKey.APPS to "Ans►F↔D") {
            mathTab(1)
            controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        }
        rows(CalculatorKey.DIGIT_3 to "Ans►F↔D", CalculatorKey.DIGIT_4 to "Ans►n/d↔Un/d") { mathTab(4) }
        rows(CalculatorKey.DIGIT_3 to "Ans►n/d↔Un/d", CalculatorKey.DIGIT_4 to "Ans►F↔D") {
            dispatchAlpha(controller, CalculatorKey.Y_EQUALS)
        }

        selectFractionModes(type = "Un/d")
        shows("3.5►Frac" to "3_1/2", "3.5►n/d↔Un/d" to "7/2", "1000.5►Frac" to "1000.5", "1000.5►n/d↔Un/d" to "2001/2")
        selectFractionModes(type = "n/d")

        // The text never becomes the value of Ans, a store or a list.
        submitRaw(".33333333333►Frac")
        assertEquals(BigDecimal("0.33333333333"), CalculatorDisplayMemory.allSubmitted().last().rawResult)
        assertEquals("0.99999999999", submitRaw("Ans*3-0").let { CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toPlainString() })
        submitRaw("frac(1,3)->A")
        assertEquals(34, CalculatorVariableMemory.value(CalculatorVariable.A).real.precision())

        // Up and Enter bring back the shown fraction as a template, and saved rows keep their form.
        fun reused(entry: String): String {
            submitRaw(entry)
            return CalculatorDisplayMemory.editableTextForHistoryLine(CalculatorDisplayMemory.historyLineFromNewest(1)!!)
        }
        assertEquals("mixed(-3,1,2)", reused("-3.5►n/d↔Un/d"))
        assertEquals("frac(-7,2)-frac(5,3)i", reused("frac(-7,2)-frac(5,3)*i"))
        assertEquals("{frac(-1,2) 2}", reused("{frac(-1,2),2}"))
        assertEquals("-7/2-5/3i", submitRaw("frac(-7,2)-frac(5,3)i"))
        invokePrivateNoArg(CalculatorDisplayMemory, "save")
        submitRaw("3.5►n/d↔Un/d")
        val saved = CalculatorDisplayMemory.allSubmitted().map { it.result to it.rawResult?.toPlainString() }
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals(saved, CalculatorDisplayMemory.allSubmitted().map { it.result to it.rawResult?.toPlainString() })
        assertEquals("7/2", submitRaw("Ans►n/d↔Un/d"))
    }

    @Test
    fun complexFractionsShowEachPartAndPolarFormStaysDecimal() {
        fun shows(vararg cases: Pair<String, String>) = cases.forEach { (entry, shown) -> assertEquals(shown, submitRaw(entry), entry) }
        selectRectangularComplexMode()
        selectFractionModes(type = "Un/d")
        shows(
            "frac(i,2)" to "1/2i", "frac(7,2)+frac(5,3)*i" to "7/2+5/3i", "frac(1,2)+i" to "1/2+i", "frac(i,2)+.25" to "0.25+0.5i",
            "sqrt(2)+.5i►Frac" to "1.414213562+1/2i", ".75+i►Frac" to "3/4+i", "Ans+1" to "7/4+i", "Ans►Dec" to "1.75+i",
            "i►Frac" to "i", "3.5i►n/d↔Un/d" to "7/2i", "-.5i►F↔D" to "-1/2i", "Ans►F↔D" to "-0.5i", "frac(1,2)*i►Rect" to "1/2i",
            "frac(1,2)*i►Polar" to "0.5e^(1.570796327i)"
        )
        assertEquals("0.5", CalculatorDisplayMemory.allSubmitted().last().rawImaginaryResult!!.toPlainString())
        selectComplexMode("re^(θi)")
        shows("frac(i,2)" to "0.5e^(1.570796327i)", "Ans►Frac" to "0.5e^(1.570796327i)", "frac(1,2)" to "1/2")
    }

    @Test
    fun alphaVariableOpensTheDirectFractionTemplateInTheCorrectEditor() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        dispatchAlpha(controller, CalculatorKey.VARIABLE)

        val template = controller.state.fractionTemplate!!
        assertFalse(template.mixedNumber)
        assertEquals(CalculatorView.Y_EQUALS, controller.state.view)
        assertEquals(CalculatorView.Y_EQUALS, template.targetView)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_3))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_4))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("frac(3,4)", YEqualsMemory.equation(0))
        assertEquals(null, controller.state.fractionTemplate)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.MODE))
        dispatchAlpha(controller, CalculatorKey.VARIABLE)
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals(CalculatorView.HOME, controller.state.fractionTemplate!!.targetView)
    }

    @Test
    fun completedStructuredFractionsRemainAtomicAcrossEditableViews() {
        val fraction = "frac(1,2)"
        CalculatorDisplayMemory.appendMenuToken(fraction)
        CalculatorDisplayMemory.moveCursorLeft()
        assertEquals(0, CalculatorDisplayMemory.cursorPosition())
        CalculatorDisplayMemory.moveCursorRight()
        assertEquals(fraction.length, CalculatorDisplayMemory.cursorPosition())

        YEqualsMemory.append(fraction)
        YEqualsMemory.moveCursorLeft()
        assertEquals(0, YEqualsMemory.cursor(0))
        YEqualsMemory.moveCursorRight()
        assertEquals(fraction.length, YEqualsMemory.cursor(0))

        WindowSettingsMemory.clearSelected()
        WindowSettingsMemory.append(fraction)
        WindowSettingsMemory.moveCursorLeft()
        assertEquals(0, WindowSettingsMemory.cursor(0))
        WindowSettingsMemory.deleteAtCursor()
        assertEquals("", WindowSettingsMemory.value(0))
    }

    @Test
    fun leftReopensACompletedFractionAtDenominatorThenNumerator() {
        val original = "frac(12,34)"
        CalculatorDisplayMemory.appendMenuToken(original)
        val controller = CalculatorController()

        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        val template = controller.state.fractionTemplate!!
        assertEquals(1, template.selectedFieldIndex)
        assertEquals("34", template.field(1))
        assertEquals(0, template.cursor(1))
        assertEquals(original, CalculatorDisplayMemory.current())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        assertEquals(0, template.selectedFieldIndex)
        assertEquals("12", template.field(0))
        assertEquals(1, template.cursor(0))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_5))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("frac(12,5)", CalculatorDisplayMemory.current())
        assertEquals(null, controller.state.fractionTemplate)
    }

    @Test
    fun leftFromTheFirstNumeratorElementExitsBeforeTheCompletedFraction() {
        val original = "frac(12,34)"
        CalculatorDisplayMemory.appendMenuToken(original)
        val controller = CalculatorController()

        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))

        assertEquals(null, controller.state.fractionTemplate)
        assertEquals(original, CalculatorDisplayMemory.current())
        assertEquals(0, CalculatorDisplayMemory.cursorPosition())
    }

    @Test
    fun rightBeforeACompletedFractionReopensNumeratorFirstAndExitsAfterDenominator() {
        val original = "frac(12,34)"
        CalculatorDisplayMemory.appendMenuToken(original)
        CalculatorDisplayMemory.moveCursorLeft()
        val controller = CalculatorController()

        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        val template = controller.state.fractionTemplate!!
        assertEquals(0, template.selectedFieldIndex)
        assertEquals(0, template.cursor(0))

        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_9))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals(1, template.selectedFieldIndex)
        assertEquals(0, template.cursor(1))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_5))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))

        assertEquals(null, controller.state.fractionTemplate)
        assertEquals("frac(92,54)", CalculatorDisplayMemory.current())
        assertEquals("frac(92,54)".length, CalculatorDisplayMemory.cursorPosition())
    }

    @Test
    fun recallingAFractionResultPreservesItsStructuredFractionBehavior() {
        submitRaw("frac(1,2)")
        val controller = CalculatorController()

        controller.dispatch(CalculatorInputEvent(CalculatorKey.UP))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))

        assertEquals("frac(1,2)", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.submit()
        assertEquals("1/2", CalculatorDisplayMemory.allSubmitted().last().result)
    }

    @Test
    fun functionMenuScalarOperationsEvaluateAndEnterOnANumberOfRowsKeepsTheMenuOpen() {
        val controller = CalculatorController()
        dispatchAlpha(controller, CalculatorKey.WINDOW)
        val menu = controller.state.functionMenu!!
        assertEquals(FunctionMenuTab.FUNC, menu.selectedTab)
        assertEquals(10, menu.items.size)

        controller.press(CalculatorKey.RIGHT, CalculatorKey.UP, CalculatorKey.ENTER)
        assertEquals(menu to FunctionMenuTab.MTRX, controller.state.functionMenu to menu.selectedTab)
        assertEquals(6 to 2, menu.matrixSize.rows to menu.matrixSize.columns)
        assertEquals("", CalculatorDisplayMemory.current())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_5))
        assertEquals("logBASE(", CalculatorDisplayMemory.current())

        CalculatorDisplayMemory.clearCurrent()
        listOf(
            "abs(-5)" to "5",
            "logBASE(8,2)" to "3",
            "nthRoot(27,3)" to "3",
            "root(3,27)" to "3",
            "nPr(5,2)" to "20",
            "nCr(5,2)" to "10",
            "5!" to "120"
        ).forEach { (expression, expected) ->
            assertEquals(expected, submitRaw(expression), expression)
        }
    }

    @Test
    fun calculatorOwnedPressesSuppressOnlyTheirOwnReleasePerButton() {
        val ownership = PointerReleaseOwnership()
        // Calculator-owned left press: its release must not reach vanilla (would throw a carried stack).
        ownership.press(0, ownedByCalculator = true)
        assertTrue(ownership.isOwned(0))
        assertFalse(ownership.isOwned(1))
        assertTrue(ownership.consumeRelease(0))
        assertFalse(ownership.isOwned(0))
        assertFalse(ownership.consumeRelease(0), "ownership is consumed by the matching release")
        // A different button's release never cancels or clears the owned gesture.
        ownership.press(0, ownedByCalculator = true)
        assertFalse(ownership.consumeRelease(1))
        assertTrue(ownership.consumeRelease(0))
        // Vanilla-origin presses (slot pickup/drag) keep their releases, even after an owned press.
        ownership.press(1, ownedByCalculator = true)
        ownership.press(1, ownedByCalculator = false)
        assertFalse(ownership.consumeRelease(1))
        ownership.press(0, ownedByCalculator = false)
        assertFalse(ownership.consumeRelease(0))
    }

    @Test
    fun aFocusedCalculatorClaimsItsKeysBeforeOtherModsButNotTheGamesOwn() {
        fun claims(modifierOnly: Boolean = false, functionKey: Boolean = false, calculatorKey: Boolean = false, gameShortcut: Boolean = false) =
            SidecarInput.claimsKey(modifierOnly, functionKey, calculatorKey, gameShortcut)

        assertTrue(claims(), "a letter that sorts or drops in another mod is typed")
        assertTrue(claims(calculatorKey = true))
        assertFalse(claims(modifierOnly = true), "Shift alone is seen by everybody, so that it cannot stick anywhere")
        assertFalse(claims(functionKey = true), "function keys the calculator does not use stay with other mods")
        assertTrue(claims(functionKey = true, calculatorKey = true))
        assertFalse(claims(gameShortcut = true), "screenshots, full screen, the narrator and F3 combinations keep working")
        assertFalse(claims(calculatorKey = true, gameShortcut = true))
    }

    @Test
    fun onlyKeysThatCloseTheInventoryOrLeaveTheCalculatorReachIt() {
        // Ctrl+Q would throw the stack under the pointer while the calculator has the focus.
        assertFalse(SidecarInput.reachesInventory(closesInventory = false, focusKept = true, creativeSearchActive = false))
        assertTrue(SidecarInput.reachesInventory(closesInventory = true, focusKept = true, creativeSearchActive = false))
        assertTrue(SidecarInput.reachesInventory(closesInventory = false, focusKept = false, creativeSearchActive = false))
        listOf(true, false).forEach { kept ->
            assertFalse(SidecarInput.reachesInventory(closesInventory = true, kept, creativeSearchActive = true))
        }
    }

    class Screen

    /** The part of InvMove's public API the calculator implements and calls. */
    interface MovementModule {
        enum class Movement { PASS, FORCE_DISABLE }
        enum class Background { PASS, FORCE_SHOW }

        fun getId(): String
        fun getTitle(): String = "title of " + getId()
        fun shouldAllowMovement(screen: Screen?): Movement
        fun shouldHideBackground(screen: Screen?): Background
        fun getMovementConfig(): MovementConfig
        fun getBackgroundConfig(): MovementConfig
    }

    class MovementConfig(val id: String)

    object MovementRegistry {
        val modules = mutableListOf<MovementModule>()

        @JvmStatic
        fun registerModule(module: MovementModule) { modules += module }
    }

    @Test
    fun typingInTheCalculatorForbidsWalkingWithAnOpenInventory() {
        var typing = true
        InvMoveModule(MovementModule::class.java, MovementConfig::class.java, Screen::class.java) { typing }.register(MovementRegistry::class.java)
        val module = MovementRegistry.modules.single()
        assertEquals(MovementModule.Movement.FORCE_DISABLE, module.shouldAllowMovement(null))
        typing = false
        assertEquals(MovementModule.Movement.PASS, module.shouldAllowMovement(null), "the player's own settings decide again")
        assertEquals(MovementModule.Background.PASS, module.shouldHideBackground(null))
        assertEquals("mi84_calc", module.getId())
        assertEquals("title of mi84_calc", module.getTitle(), "methods with a default keep it")
        assertEquals(listOf("movement", "background"), listOf(module.getMovementConfig().id, module.getBackgroundConfig().id))
        assertTrue(module in setOf(module))
        // A version without a needed member is noticed before anything is registered.
        assertFailsWith<ReflectiveOperationException> { InvMoveModule(Runnable::class.java, MovementConfig::class.java, Screen::class.java) { true } }
    }

    @Test
    fun aPressOnTheCalculatorIsSharedOnlyToReleaseAViewersSearch() {
        fun press(on: Boolean = true, left: Boolean = true, search: Boolean = false, carrying: Boolean = false) =
            SidecarInput.press(on, left, search, carrying)

        assertEquals(SidecarInput.Press.CALCULATOR, press())
        assertEquals(SidecarInput.Press.SHARED, press(search = true))
        assertEquals(SidecarInput.Press.CALCULATOR, press(left = false, search = true))
        assertEquals(SidecarInput.Press.CALCULATOR, press(search = true, carrying = true), "a carried stack is never at risk")
        for (search in listOf(true, false)) for (carrying in listOf(true, false)) {
            assertEquals(SidecarInput.Press.INVENTORY, press(on = false, search = search, carrying = carrying))
        }
    }

    @Test
    fun sharedSessionKeepsLiveStateAcrossPresentationChanges() {
        val session = CalculatorSession()
        val sidecarController = session.controller
        listOf(CalculatorKey.DIGIT_1, CalculatorKey.ADD).forEach {
            sidecarController.dispatch(CalculatorInputEvent(it))
        }
        sidecarController.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))

        // Closing the sidecar and reopening as the dedicated screen reuses the same live controller.
        assertEquals(InventoryToggleResult.SIDECAR_SHOWN, session.inventoryToggle(sidecarFits = true))
        assertEquals(InventoryToggleResult.SIDECAR_HIDDEN, session.inventoryToggle(sidecarFits = true))
        assertEquals(InventoryToggleResult.OPEN_DEDICATED, session.inventoryToggle(sidecarFits = false))
        assertFalse(session.sidecarOpen)
        val dedicatedController = session.controller
        assertTrue(sidecarController === dedicatedController)
        assertEquals("1+", CalculatorDisplayMemory.current())
        assertEquals(ModifierLayer.SECOND, dedicatedController.state.modifier)

        dedicatedController.dispatch(CalculatorInputEvent(CalculatorKey.MODE))
        assertEquals(CalculatorView.HOME, dedicatedController.state.view)
        dedicatedController.dispatch(CalculatorInputEvent(CalculatorKey.MODE))
        assertEquals(CalculatorView.MODE, session.controller.state.view)
        assertTrue(CalculatorSession.shared === CalculatorSession.shared)
    }

    @Test
    fun uiPreferencesRoundTripAndRejectMalformedValuesPerKey() {
        val saved = CalculatorUiPreferences(
            dock = CalculatorDock.RIGHT,
            pixelScale = 2,
            sidecarDistance = 0.25,
            sidecarVertical = 0.0,
            screenHorizontal = 1.0,
            screenVertical = 0.75,
            badgeVisible = false,
            toolbarCollapsed = true,
            colorway = CalculatorColorway.GRAPHITE,
            typography = CalculatorTypography.CLEAN,
            keyboardInputEnabled = false,
            preferredPresentation = CalculatorPresentationPreference.DEDICATED,
            hintsEnabled = false,
            clickSound = CalculatorClickSound.QUIET,
            reduceMotion = true,
            helpDismissed = true
        )
        val encoded = CalculatorUiPreferencesCodec.encode(saved)
        assertTrue("colorway=graphite" in encoded)
        assertTrue("typography=clean" in encoded)
        assertTrue("toolbarCollapsed=true" in encoded)
        assertTrue("keyboardInput=false" in encoded)
        assertTrue("presentation=dedicated" in encoded)
        assertTrue("hints=false" in encoded)
        assertTrue("clickSound=quiet" in encoded)
        assertTrue("reduceMotion=true" in encoded)
        assertTrue("helpDismissed=true" in encoded)
        assertEquals("version=1", encoded[1])
        assertEquals(DecodedUiPreferences(saved, writable = true), CalculatorUiPreferencesCodec.decode(encoded))

        val malformed = CalculatorUiPreferencesCodec.decode(
            listOf(
                "format=mi84_calc_ui_preferences",
                "version=1",
                "dock=TOP",
                "pixelScale=99",
                "sidecarDistance=NaN",
                "sidecarVertical=7",
                "screenHorizontal=-3",
                "screenVertical=not-a-number",
                "badgeVisible=maybe",
                "toolbarCollapsed=half",
                "colorway=PURPLE",
                "typography=COMIC",
                "keyboardInput=sometimes",
                "presentation=popup",
                "hints=dunno",
                "clickSound=loud",
                "reduceMotion=yes",
                "helpDismissed=nope",
                "futureSetting=ignored",
                "no separator"
            )
        )
        assertTrue(malformed.writable)
        assertEquals(
            CalculatorUiPreferences(
                sidecarVertical = 1.0,
                screenHorizontal = 0.0,
                autoRule = CalculatorAutoRule.VERSION_1_0
            ),
            malformed.preferences
        )
        assertEquals(DecodedUiPreferences(CalculatorUiPreferences(), true), CalculatorUiPreferencesCodec.decode(listOf("garbage")))
        assertEquals(
            DecodedUiPreferences(CalculatorUiPreferences(), writable = false),
            CalculatorUiPreferencesCodec.decode(listOf("format=mi84_calc_ui_preferences", "version=2", "dock=LEFT"))
        )
        // Reset layout restores placement/size only; theme, typography, presentation, badge, toolbar, input, help and accessibility survive.
        assertEquals(
            CalculatorUiPreferences(
                badgeVisible = false,
                toolbarCollapsed = true,
                colorway = CalculatorColorway.GRAPHITE,
                typography = CalculatorTypography.CLEAN,
                keyboardInputEnabled = false,
                preferredPresentation = CalculatorPresentationPreference.DEDICATED,
                hintsEnabled = false,
                clickSound = CalculatorClickSound.QUIET,
                reduceMotion = true,
                helpDismissed = true
            ),
            saved.resetLayout()
        )
        // An early v1 file without typography and toolbar keys loads stable defaults cleanly (Pixel default).
        val u2File = listOf(
            "format=mi84_calc_ui_preferences", "version=1", "dock=LEFT", "pixelScale=2",
            "sidecarDistance=0.5", "sidecarVertical=0.25", "screenHorizontal=1.0", "screenVertical=0.0",
            "badgeVisible=true"
        )
        val fromU2 = CalculatorUiPreferencesCodec.decode(u2File)
        assertEquals(
            CalculatorUiPreferences(
                dock = CalculatorDock.LEFT,
                pixelScale = 2,
                sidecarDistance = 0.5,
                sidecarVertical = 0.25,
                screenHorizontal = 1.0,
                screenVertical = 0.0,
                badgeVisible = true,
                toolbarCollapsed = false,
                colorway = CalculatorColorway.TRADITIONAL_WHITE,
                typography = CalculatorTypography.PIXEL,
                keyboardInputEnabled = true,
                preferredPresentation = CalculatorPresentationPreference.SIDECAR,
                hintsEnabled = true,
                clickSound = CalculatorClickSound.OFF,
                reduceMotion = false,
                helpDismissed = false
            ),
            fromU2.preferences
        )
        assertTrue(fromU2.writable)
        assertEquals(CalculatorColorway.BLACK, CalculatorUiPreferencesCodec.decode(u2File + " colorway = BLACK ").preferences.colorway)
        assertEquals(CalculatorTypography.CLEAN, CalculatorUiPreferencesCodec.decode(u2File + " typography = CLEAN ").preferences.typography)
        assertEquals(CalculatorTypography.PIXEL, CalculatorUiPreferencesCodec.decode(u2File + " typography = unknown ").preferences.typography)
        assertFalse(CalculatorUiPreferencesCodec.decode(u2File + " keyboardInput = false ").preferences.keyboardInputEnabled)
        assertTrue(CalculatorUiPreferencesCodec.decode(u2File + " helpDismissed = true ").preferences.helpDismissed)
        assertTrue(CalculatorUiPreferencesCodec.decode(u2File + " reduceMotion = true ").preferences.reduceMotion)
        assertEquals(CalculatorClickSound.QUIET, CalculatorUiPreferencesCodec.decode(u2File + " clickSound = QUIET ").preferences.clickSound)
    }

    /** A complete file as 1.0 wrote it, with the placement lines replaced by [changes]. */
    private fun version10PreferenceFile(vararg changes: Pair<String, String>): List<String> {
        val replaced = changes.toMap()
        return """
            format=mi84_calc_ui_preferences
            version=1
            dock=AUTO
            pixelScale=auto
            sidecarDistance=0.0
            sidecarVertical=0.5
            screenHorizontal=0.5
            screenVertical=0.5
            badgeVisible=true
            toolbarCollapsed=false
            colorway=white
            typography=pixel
            keyboardInput=true
            presentation=sidecar
            hints=true
            clickSound=off
            reduceMotion=false
            helpDismissed=true
        """.trimIndent().lines().map { line ->
            val key = line.substringBefore('=')
            replaced[key]?.let { "$key=$it" } ?: line
        }
    }

    @Test
    fun filesFromVersion10KeepAMovedCalculatorOnItsOldRule() {
        fun load(lines: List<String>) = CalculatorUiPreferencesCodec.decode(lines).preferences
        val oldRule = CalculatorAutoRule.VERSION_1_0
        val moreSpace = CalculatorAutoRule.MORE_SPACE

        // Never moved, including a changed size or a moved dedicated screen: the more-space rule applies.
        listOf(
            version10PreferenceFile(),
            version10PreferenceFile("pixelScale" to "2"),
            version10PreferenceFile("screenHorizontal" to "1.0", "screenVertical" to "0.0")
        ).forEach { file ->
            assertEquals(CalculatorDock.AUTO, load(file).dock)
            assertEquals(moreSpace, load(file).autoRule, file.toString())
        }
        // Moved along either axis: the file does not say on which side, so 1.0's own rule keeps deciding.
        listOf("sidecarDistance" to "0.4", "sidecarVertical" to "0.1").forEach { offset ->
            val moved = load(version10PreferenceFile(offset))
            assertEquals(CalculatorDock.AUTO, moved.dock)
            assertEquals(oldRule, moved.autoRule, offset.toString())
        }
        assertEquals(0.4, load(version10PreferenceFile("sidecarDistance" to "0.4")).sidecarDistance)
        // The earliest preference files have fewer lines and follow the same rule.
        val early = listOf("format=mi84_calc_ui_preferences", "version=1", "dock=AUTO", "sidecarDistance=1.0")
        assertEquals(oldRule, load(early).autoRule)
        assertEquals(moreSpace, load(early.dropLast(1)).autoRule)
        // Version 0.3 had no preference file; anything unrecognizable means defaults.
        assertEquals(CalculatorUiPreferences(), load(emptyList()))
        // A saved side needs no rule, wherever the calculator was moved.
        listOf(CalculatorDock.LEFT, CalculatorDock.RIGHT).forEach { dock ->
            val pinned = load(version10PreferenceFile("dock" to dock.name, "sidecarDistance" to "0.4"))
            assertEquals(dock, pinned.dock)
            assertEquals(moreSpace, pinned.autoRule)
        }

        // Saving keeps the state, and an offset kept after choosing Auto is not mistaken for an old file.
        val moved = load(version10PreferenceFile("sidecarDistance" to "0.4"))
        assertEquals(moved, load(CalculatorUiPreferencesCodec.encode(moved)))
        val chosenAuto = moved.copy(autoRule = moreSpace)
        assertEquals(chosenAuto, load(CalculatorUiPreferencesCodec.encode(chosenAuto)))
        assertEquals(moreSpace, moved.resetLayout().autoRule)

        // An unreadable rule counts as missing, and the old rule never applies to an unmoved calculator.
        val movedFile = version10PreferenceFile("sidecarVertical" to "0.1")
        assertEquals(oldRule, load(movedFile + "autoRule=sideways").autoRule)
        assertEquals(moreSpace, load(movedFile + "autoRule=space").autoRule)
        assertEquals(moreSpace, load(version10PreferenceFile() + "autoRule=sideways").autoRule)
        assertEquals(moreSpace, load(version10PreferenceFile() + "autoRule=v1.0").autoRule)

        // The badge corner is its own choice: default without a readable value, kept by Reset layout.
        assertEquals(CalculatorBadgeCorner.BOTTOM_LEFT, load(version10PreferenceFile()).badgeCorner)
        assertEquals(CalculatorBadgeCorner.BOTTOM_LEFT, load(version10PreferenceFile() + "badgeCorner=middle").badgeCorner)
        CalculatorBadgeCorner.entries.forEach { corner ->
            val saved = CalculatorUiPreferences(badgeCorner = corner)
            assertEquals(saved, load(CalculatorUiPreferencesCodec.encode(saved)))
            assertEquals(corner, saved.resetLayout().badgeCorner)
        }
        // So is keeping clear of other mods' controls: on until it is turned off.
        listOf(emptyList(), listOf("avoidModControls=maybe"), listOf("avoidModControls=true")).forEach { line ->
            assertTrue(load(version10PreferenceFile() + line).avoidModControls)
        }
        val covering = CalculatorUiPreferences(avoidModControls = false)
        assertEquals(covering, load(CalculatorUiPreferencesCodec.encode(covering)))
        assertFalse(covering.resetLayout().avoidModControls)

        // Version 1.0 reads only its own lines, so every one of them stays as it was.
        val encoded = CalculatorUiPreferencesCodec.encode(moved)
        assertEquals(version10PreferenceFile("sidecarDistance" to "0.4"), encoded.take(18))
        assertEquals(listOf("autoRule=v1.0", "badgeCorner=bottom-left", "avoidModControls=true"), encoded.drop(18))
    }

    @Test
    fun uiPreferenceStorePersistsSeparatelyAndNeverOverwritesNewerVersions() {
        val file = TEST_CONFIG.resolve(CalculatorUiPreferenceStore.FILE_NAME)
        enter("12")
        CalculatorDisplayMemory.submit()
        val displayFile = TEST_CONFIG.resolve("mi84_calc_display_memory.txt")
        val displayBefore = Files.readAllLines(displayFile)

        CalculatorUiPreferenceStore(file).update { it.copy(dock = CalculatorDock.LEFT, pixelScale = 3) }
        CalculatorUiPreferenceStore(file).update {
            it.copy(
                colorway = CalculatorColorway.BLACK,
                typography = CalculatorTypography.CLEAN,
                keyboardInputEnabled = false,
                preferredPresentation = CalculatorPresentationPreference.DEDICATED,
                hintsEnabled = false,
                clickSound = CalculatorClickSound.QUIET,
                reduceMotion = true,
                helpDismissed = true
            )
        }
        val restarted = CalculatorUiPreferenceStore(file)
        assertEquals(CalculatorDock.LEFT, restarted.preferences.dock)
        assertEquals(3, restarted.preferences.pixelScale)
        assertEquals(CalculatorColorway.BLACK, restarted.preferences.colorway)
        assertEquals(CalculatorTypography.CLEAN, restarted.preferences.typography)
        assertFalse(restarted.preferences.keyboardInputEnabled)
        assertEquals(CalculatorPresentationPreference.DEDICATED, restarted.preferences.preferredPresentation)
        assertFalse(restarted.preferences.hintsEnabled)
        assertEquals(CalculatorClickSound.QUIET, restarted.preferences.clickSound)
        assertTrue(restarted.preferences.reduceMotion)
        assertTrue(restarted.preferences.helpDismissed)
        restarted.preview(restarted.preferences.copy(screenVertical = 0.1))
        assertEquals(0.5, CalculatorUiPreferenceStore(file).preferences.screenVertical)
        assertEquals(displayBefore, Files.readAllLines(displayFile))

        val newer = listOf("format=mi84_calc_ui_preferences", "version=9", "dock=RIGHT")
        Files.write(file, newer)
        val fromNewer = CalculatorUiPreferenceStore(file)
        assertEquals(CalculatorUiPreferences(), fromNewer.preferences)
        fromNewer.update { it.copy(badgeVisible = false, keyboardInputEnabled = false, helpDismissed = true) }
        fromNewer.update { it.copy(colorway = CalculatorColorway.GRAPHITE, typography = CalculatorTypography.CLEAN) }
        assertFalse(fromNewer.preferences.badgeVisible)
        assertFalse(fromNewer.preferences.keyboardInputEnabled)
        assertTrue(fromNewer.preferences.helpDismissed)
        assertEquals(CalculatorColorway.GRAPHITE, fromNewer.preferences.colorway)
        assertEquals(CalculatorTypography.CLEAN, fromNewer.preferences.typography)
        assertEquals(newer, Files.readAllLines(file))
    }

    @Test
    fun backspaceDiffersFromForwardDeleteAndRespectsAtomicTokensAcrossEditableDomains() {
        val controller = CalculatorController()

        // Home: start boundary no-op, middle Backspace vs forward Del, and atomic tokens.
        enter("123")
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT)) // cursor between 2 and 3
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("13", CalculatorDisplayMemory.current())
        assertEquals(1, CalculatorDisplayMemory.cursorPosition())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DELETE)) // forward Del removes '3'
        assertEquals("1", CalculatorDisplayMemory.current())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT)) // cursor 0
        controller.dispatchCommand(CalculatorCommand.Backspace) // boundary no-op
        assertEquals("1", CalculatorDisplayMemory.current())
        assertEquals(0, CalculatorDisplayMemory.cursorPosition())

        // Atomic tokens in Home: functions, Ans, EE, store ->, boolean words, Y-ref, L1, @NAME, structured fraction.
        listOf(
            "2+sin(" to "2+",
            "2+sin⁻¹(" to "2+",
            "2+sqrt(" to "2+",
            "2+10^(" to "2+",
            "2+e^(" to "2+",
            "2+Ans" to "2+",
            "1EE" to "1",
            "5->" to "5",
            "1xor" to "1",
            "2+${ExpressionEditingTokens.yFunctionToken(1)}" to "2+",
            "2+Xmin" to "2+",
            "2+L1" to "2+",
            "2+@ALPHA" to "2+",
            "1+frac(1,2)" to "1+",
            "1+mixed(1,2,3)" to "1+"
        ).forEach { (before, expected) ->
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendMenuToken(before)
            controller.dispatchCommand(CalculatorCommand.Backspace)
            assertEquals(expected, CalculatorDisplayMemory.current(), "Home backspace on '$before'")
        }

        // Home history navigation substate is non-editable: Backspace must not mutate live entry.
        CalculatorDisplayMemory.clearCurrent()
        enter("9")
        CalculatorDisplayMemory.submit()
        enter("42")
        controller.dispatch(CalculatorInputEvent(CalculatorKey.UP))
        assertTrue(controller.state.historyNavigationPosition > 0)
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("42", CalculatorDisplayMemory.current())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))

        // Y= editor: middle Backspace vs Del + atomic fraction/function tokens.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        YEqualsMemory.clearSelected()
        YEqualsMemory.append("sin(X)+frac(1,2)")
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("sin(X)+", YEqualsMemory.equation(0))
        YEqualsMemory.moveCursorLeft() // before '+'
        YEqualsMemory.moveCursorLeft() // before ')'
        YEqualsMemory.moveCursorLeft() // before 'X'
        controller.dispatchCommand(CalculatorCommand.Backspace) // removes atomic sin(
        assertEquals("X)+", YEqualsMemory.equation(0))
        assertEquals(0, YEqualsMemory.cursor(0))
        controller.dispatchCommand(CalculatorCommand.Backspace) // cursor 0 boundary no-op
        assertEquals("X)+", YEqualsMemory.equation(0))

        // Window editor: Backspace before cursor + boundary.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.WINDOW))
        WindowSettingsMemory.clearSelected()
        WindowSettingsMemory.append("-10")
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT))
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("-0", WindowSettingsMemory.value(0))
        assertEquals(1, WindowSettingsMemory.cursor(0))

        // TBLSET: editable TblStart/ΔTbl rows vs non-editable Auto/Ask rows.
        dispatchSecond(controller, CalculatorKey.WINDOW)
        TableSettingsMemory.restore("12", "1", TableEntryMode.AUTO, TableEntryMode.AUTO)
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("1", TableSettingsMemory.tblStart())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN)) // Indpnt Auto/Ask
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("1", TableSettingsMemory.tblStart())
        assertEquals(TableEntryMode.AUTO, TableSettingsMemory.independentMode())

        // TABLE: Ask X entry, locked Y-header, and non-editable unlocked header / Auto cell.
        YEqualsMemory.setEquation(0, "2X+1")
        TableSettingsMemory.restore("0", "1", TableEntryMode.ASK, TableEntryMode.AUTO)
        dispatchSecond(controller, CalculatorKey.GRAPH)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SIN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_3))
        assertEquals("sin(3", controller.state.table!!.entry)
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("sin(", controller.state.table!!.entry)
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("", controller.state.table!!.entry)
        // Navigate to Y1 header: unlocked header ignores Backspace; locked header edits before cursor.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.UP))
        assertTrue(TableViewController.editingHeader(controller.state.table!!))
        assertFalse(controller.state.table!!.headerEntryLocked)
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("2X+1", controller.state.table!!.entry)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER)) // lock header
        controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT)) // before '1'
        controller.dispatchCommand(CalculatorCommand.Backspace) // deletes '+'
        assertEquals("2X1", controller.state.table!!.entry)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DELETE)) // forward Del deletes '1'
        assertEquals("2X", controller.state.table!!.entry)

        // Active structured fraction template: Backspace stays inside active field and never mutates backing Home.
        controller.dispatchCommand(CalculatorCommand.QuitToHome)
        CalculatorDisplayMemory.clearCurrent()
        enter("7+")
        dispatchAlpha(controller, CalculatorKey.VARIABLE) // open n/d template
        val template = controller.state.fractionTemplate!!
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SIN))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("sin(", template.field(0))
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("", template.field(0))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_3))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DOWN)) // denominator (empty, cursor 0)
        controller.dispatchCommand(CalculatorCommand.Backspace) // must not delete numerator or Home!
        assertEquals("3", template.field(0))
        assertEquals("", template.field(1))
        assertEquals("7+", CalculatorDisplayMemory.current())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_4))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("7+frac(3,4)", CalculatorDisplayMemory.current())

        // Non-editable views and F-menu overlay must never mutate hidden Home/Y= editors.
        val homeBefore = CalculatorDisplayMemory.current()
        val y1Before = YEqualsMemory.equation(0)
        dispatchAlpha(controller, CalculatorKey.Y_EQUALS) // F1 overlay
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals(homeBefore, CalculatorDisplayMemory.current())
        controller.dismissTransientOverlay()
        listOf(
            CalculatorView.MODE,
            CalculatorView.FORMAT,
            CalculatorView.STAT_PLOT,
            CalculatorView.ZOOM,
            CalculatorView.ZOOM_FACTORS,
            CalculatorView.GRAPH
        ).forEach { view ->
            controller.state.view = view
            controller.dispatchCommand(CalculatorCommand.Backspace)
            assertEquals(homeBefore, CalculatorDisplayMemory.current(), "Hidden Home in $view")
            assertEquals(y1Before, YEqualsMemory.equation(0), "Hidden Y1 in $view")
        }
    }

    // Characterization: persistence contracts of older files.
    @Test
    fun modeFileRoundTripsEveryStoredChoiceAndIgnoresUnknownOrInvalidLines() {
        val modeFile = TEST_CONFIG.resolve("mi84_calc_mode_settings.txt")
        Files.write(
            modeFile,
            listOf(
                "Number Display\tSci", "Decimal Display\t3", "Angle Unit\tDegree",
                "Graphing Order\tSimul", "Complex Number Format\tre^(θi)", "Fraction Type\tUn/d",
                "Answers\tDec", "Stat Diagnostics\tOn", "Stat Wizards\tOff",
                "Unknown Category\tX", "Number Display\tBogus", "malformed"
            ),
            StandardCharsets.UTF_8
        )
        invokePrivateNoArg(ModeSettingsMemory, "load")

        // Stored-but-unused choices survive reload; this asserts persistence, not TI behavior.
        assertEquals(
            listOf("MathPrint", "Sci", "3", "Degree", "Function", "Simul", "re^(θi)", "Full", "Un/d", "Dec", "On", "Off"),
            ModeRow.entries.map(ModeSettingsMemory::selectedOption)
        )
        assertEquals(listOf("Sci", "FIX3", "Dec", "re^(θi)", "Degree"), ModeSettingsMemory.indicatorValues())

        setField(ModeSettingsMemory, "selectedCategoryIndex", ModeRow.NUMBER_DISPLAY.ordinal)
        ModeSettingsMemory.selectPreviousOption()
        assertEquals(
            listOf(
                "Number Display\tNormal", "Decimal Display\t3", "Angle Unit\tDegree",
                "Graphing Order\tSimul", "Complex Number Format\tre^(θi)", "Fraction Type\tUn/d",
                "Answers\tDec", "Stat Diagnostics\tOn", "Stat Wizards\tOff"
            ),
            Files.readAllLines(modeFile, StandardCharsets.UTF_8)
        )
    }

    @Test
    fun yEqualsAndStatPlotFilesKeepTheirPositionalLegacyFormats() {
        val yFile = TEST_CONFIG.resolve("mi84_calc_y_equals_memory.txt")
        Files.write(yFile, listOf("X^2", "", "2X+1", "", "", "", "", "", "sin(X)"), StandardCharsets.UTF_8)
        invokePrivateNoArg(YEqualsMemory, "load")
        assertEquals(listOf("X^2", "", "2X+1"), (0..2).map(YEqualsMemory::equation))
        assertEquals("sin(X)", YEqualsMemory.equation(8))
        YEqualsMemory.setEquation(1, "X")
        assertEquals(
            listOf("X^2", "X", "2X+1", "", "", "", "", "", "sin(X)"),
            Files.readAllLines(yFile, StandardCharsets.UTF_8)
        )

        // Persisted enum names (including the sixth-position RELATIVE_FREQUENCY name) and the
        // five-field pre-axis layout must stay readable until an explicit migration owns them.
        val plotFile = TEST_CONFIG.resolve("mi84_calc_stat_plot_settings.txt")
        Files.write(
            plotFile,
            listOf(
                "On\tHISTOGRAM\tL3\tL2\tDOT\tX",
                "Off\tRELATIVE_FREQUENCY\tL4\tL2\tPLUS\tY",
                "On\tBOX\tL1\tL2\tSMALL_DOT"
            ),
            StandardCharsets.UTF_8
        )
        invokePrivateNoArg(StatPlotSettingsMemory, "load")
        assertEquals(
            listOf(StatPlotType.HISTOGRAM, StatPlotType.RELATIVE_FREQUENCY, StatPlotType.BOX),
            (0..2).map { StatPlotSettingsMemory.plot(it).type }
        )
        assertEquals(StatPlotDataAxis.Y, StatPlotSettingsMemory.plot(1).dataAxis)
        assertEquals(StatPlotDataAxis.X, StatPlotSettingsMemory.plot(2).dataAxis)
        assertTrue((0..2).none { StatPlotSettingsMemory.typeRendersOnGraph(StatPlotSettingsMemory.plot(it).type) })
        StatPlotSettingsMemory.setEnabled(2, true)
        assertEquals(
            listOf(
                "On\tHISTOGRAM\tL3\tL2\tDOT\tX",
                "Off\tRELATIVE_FREQUENCY\tL4\tL2\tPLUS\tY",
                "On\tBOX\tL1\tL2\tSMALL_DOT\tX"
            ),
            Files.readAllLines(plotFile, StandardCharsets.UTF_8)
        )
    }

    @Test
    fun rowsThatAreTallerForAFractionScrollSoThatTheSelectedOneIsWhole() {
        val lines = List(9) { 7 }
        assertEquals(0..8, FieldRows.around(8, lines, 63))
        assertEquals(listOf(0..2, 0..2, 1..3, 6..8), listOf(0, 2, 3, 8).map { FieldRows.around(it, lines, 21) })
        // Xmin, Xmax and Ymin hold fractions of 13 units.
        val fractions = lines.mapIndexed { row, height -> if (row in listOf(0, 1, 3)) 13 else height }
        assertEquals(listOf(0..6, 0..6, 1..7, 2..8), listOf(0, 6, 7, 8).map { FieldRows.around(it, fractions, 67) })
        assertEquals(1..2, FieldRows.around(2, fractions, 21))
        assertEquals(3..3, FieldRows.around(3, fractions, 9), "a row taller than its place is still shown")
    }

    @Test
    fun aFormulaUnderTheTableIsWholeWhateverItsHeight() {
        val line = 5
        ScreenMode.entries.forEach { mode ->
            val table = mode.table
            assertEquals(table.entryLine to table.entry, table.footer(0, line).let { it.line to it.text }, "${mode.name}: plain text stays")
            // Exponents rise, a fraction also ends lower, and a nested one needs more of both.
            for ((rise, depth) in listOf(4 to line, 4 to 10, 0 to 12, 9 to 17)) {
                val footer = table.footer(rise, depth)
                assertTrue(footer.text + depth < LcdArea.FULL.bottom, "${mode.name} $rise/$depth reaches the edge of the LCD")
                assertEquals(table.entry - table.entryLine, footer.text - rise - footer.line, "${mode.name} $rise/$depth touches the line")
                val rows = (0 until table.rows).map { table.firstRow + it * table.rowHeight }
                assertTrue(rows.all { it + line < footer.line || it > footer.clearFrom }, "${mode.name} $rise/$depth shows half a row")
            }
        }
    }

    @Test
    fun windowValuesTakeEveryKeyThatTheirTextCanHold() {
        val controller = CalculatorController()
        controller.state.view = CalculatorView.WINDOW
        fun typed(vararg keys: CalculatorKey): Pair<String, Double?> {
            (listOf(CalculatorKey.CLEAR) + keys).forEach { controller.dispatch(CalculatorInputEvent(it)) }
            return WindowSettingsMemory.value(0).let { it to CalculatorDisplayMemory.evaluateForWindow(it) }
        }
        assertEquals("3²" to 9.0, typed(CalculatorKey.DIGIT_3, CalculatorKey.SQUARE))
        assertEquals("4⁻¹" to 0.25, typed(CalculatorKey.DIGIT_4, CalculatorKey.RECIPROCAL))
        assertEquals("cos(0" to 1.0, typed(CalculatorKey.COS, CalculatorKey.DIGIT_0))
    }

    @Test
    fun zoomFitShortensBoundsThatAreLongerThanAWindowValue() {
        val controller = CalculatorController()
        fun fitted(equation: String): List<Double> {
            WindowSettingsMemory.restore(DEFAULT_WINDOW)
            YEqualsMemory.setEquation(0, equation)
            listOf(CalculatorKey.ZOOM, CalculatorKey.DIGIT_0).forEach { controller.dispatch(CalculatorInputEvent(it)) }
            assertEquals(CalculatorView.GRAPH, controller.state.view, equation)
            return controller.readGraphWindow()!!.let { listOf(it.yMin, it.yMax) }
        }
        // 5% beyond the values on both sides.
        listOf("X/30000" to 1 / 3000.0, "X*123456789" to 1234567890.0, "0.000001X" to 0.00001, "X/3EE7" to 1 / 3e6).forEach { (equation, top) ->
            val (yMin, yMax) = fitted(equation)
            assertEquals(-1.1 * top, yMin, top * 1e-6, equation)
            assertEquals(1.1 * top, yMax, top * 1e-6, equation)
            assertTrue((3..4).all { WindowSettingsMemory.value(it).length <= 16 })
        }
    }

    @Test
    fun valuesThatFinishBetweenTwoFramesAreNeverShownAsErrors() {
        val controller = CalculatorController()
        YEqualsMemory.setEquation(0, "fnInt(θ^2,θ,0,X)")
        TableSettingsMemory.restore("1", "1", TableEntryMode.AUTO, TableEntryMode.AUTO)
        dispatchSecond(controller, CalculatorKey.GRAPH)
        val table = controller.state.table!!
        // Read without a pause, so that another thread finishes most values in the middle of a frame.
        val cells = (1..400).flatMap { row ->
            val shown = mutableSetOf<String>()
            while (shown.isEmpty() || shown.last().isEmpty()) {
                shown += TableViewController.yCellText(table, 0, row)
                controller.tick()
            }
            shown
        }
        assertFalse("ERR" in cells)
    }

    /** Keys on a new calculator; `2nd` and ALPHA are keys of their own. */
    private fun CalculatorController.press(vararg keys: CalculatorKey) = keys.forEach { dispatch(CalculatorInputEvent(it)) }

    @Test
    fun theEqualsSignSwitchesAFunctionAndTheBoxBeforeItOpensItsLook() {
        val controller = CalculatorController()
        val view = controller.state.yEquals
        YEqualsMemory.setEquation(0, "X+1")
        controller.press(CalculatorKey.Y_EQUALS)
        YEqualsMemory.placeCursor(0, 1)
        val columns = (1..4).map { controller.press(CalculatorKey.LEFT); view.column }
        assertEquals(listOf(YEqualsColumn.EXPRESSION, YEqualsColumn.EQUALS, YEqualsColumn.LOOK, YEqualsColumn.LOOK), columns)
        controller.press(CalculatorKey.RIGHT)

        // Enter on `=` switches; Clear and DEL do nothing there, and an empty function stays as it is.
        controller.press(CalculatorKey.ENTER)
        assertFalse(YEqualsMemory.isUsed(0))
        controller.press(CalculatorKey.CLEAR, CalculatorKey.DELETE)
        assertEquals("X+1" to false, YEqualsMemory.equation(0) to YEqualsMemory.settings(0).on)
        controller.press(CalculatorKey.DOWN)
        assertEquals(1 to YEqualsColumn.EQUALS, YEqualsMemory.selectedIndex to view.column)
        controller.press(CalculatorKey.ENTER)
        assertEquals(FunctionSettings.defaults[1], YEqualsMemory.settings(1))

        // Typing goes on at the start of the equation, and every change of it switches the function on.
        controller.press(CalculatorKey.UP, CalculatorKey.DIGIT_2)
        assertEquals(Triple("2+1", true, YEqualsColumn.EXPRESSION), Triple(YEqualsMemory.equation(0), YEqualsMemory.isUsed(0), view.column))
        YEqualsMemory.switch(FunctionSwitch(null, on = false))
        controller.press(CalculatorKey.DELETE)
        assertEquals("21" to true, YEqualsMemory.equation(0) to YEqualsMemory.settings(0).on)
        assertFalse(YEqualsMemory.settings(1).on)

        // The dialog: Black is two after Blue, and Thin is one before Thick.
        controller.press(CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.ENTER)
        val dialog = view.dialog!!
        controller.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.ENTER, CalculatorKey.RIGHT)
        assertEquals(DrawingColor.BLACK to FunctionLineStyle.THICK, dialog.chosen.color to dialog.chosen.style)
        assertEquals(FunctionSettings.defaults[0], YEqualsMemory.settings(0), "Nothing changes before OK")
        // A line that cannot be drawn is refused.
        controller.press(CalculatorKey.RIGHT, CalculatorKey.ENTER, CalculatorKey.ENTER)
        assertEquals(FunctionLineStyle.SHADE_ABOVE to FunctionLookState.Row.LINE, dialog.chosen.style to dialog.row)
        controller.press(CalculatorKey.LEFT, CalculatorKey.DOWN, CalculatorKey.ENTER)
        assertEquals(null, view.dialog)
        assertEquals(FunctionSettings(DrawingColor.BLACK, FunctionLineStyle.THICK), YEqualsMemory.settings(0))
        // CLEAR, as a key or a button, and leaving the screen keep the old look.
        controller.press(CalculatorKey.ENTER, CalculatorKey.LEFT, CalculatorKey.CLEAR)
        controller.press(CalculatorKey.ENTER, CalculatorKey.LEFT, CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.RIGHT, CalculatorKey.ENTER)
        controller.press(CalculatorKey.ENTER, CalculatorKey.LEFT, CalculatorKey.GRAPH, CalculatorKey.Y_EQUALS)
        assertEquals(null to YEqualsColumn.EXPRESSION, view.dialog to view.column)
        assertEquals(FunctionSettings(DrawingColor.BLACK, FunctionLineStyle.THICK), YEqualsMemory.settings(0))

        // Clear empties the equation and keeps the look, and a second one brings the first look back.
        controller.press(CalculatorKey.CLEAR)
        assertEquals("" to DrawingColor.BLACK, YEqualsMemory.equation(0) to YEqualsMemory.settings(0).color)
        controller.press(CalculatorKey.CLEAR)
        assertEquals(FunctionSettings.defaults[0], YEqualsMemory.settings(0))

        // All colors in the order of their numbers, and purple only where it comes from.
        assertEquals(DrawingColor.entries.toList(), FunctionSettings.colors(9))
        assertEquals(DrawingColor.entries + null, FunctionSettings.colors(4))
        assertEquals(
            listOf("Shade above", "Shade below", "Path", "Animate"), FunctionLineStyle.entries.filterNot { it.available }.map { it.label }
        )
    }

    @Test
    fun everyScreenUsesTheSameSwitchedOnFunctions() {
        val controller = CalculatorController()
        listOf(0 to "X", 1 to "X+100", 2 to "X^2", 9 to "3").forEach { (slot, equation) -> YEqualsMemory.setEquation(slot, equation) }
        YEqualsMemory.switch(FunctionSwitch(setOf(CalculatorYFunction.Y1, CalculatorYFunction.Y2), on = false))
        assertEquals(listOf(2, 9), YEqualsMemory.used())
        assertEquals(listOf(null, 2, 9), TableViewController.columns())

        // TRACE starts at the first one and goes round both ways.
        controller.press(CalculatorKey.TRACE)
        val traced = listOf(CalculatorKey.UP, CalculatorKey.UP, CalculatorKey.DOWN, CalculatorKey.DOWN).map {
            controller.press(it)
            controller.state.trace!!.functionIndex
        }
        assertEquals(listOf<Int?>(9, 2, 9, 2), traced)

        // ZoomFit leaves out Y2, whose values reach 110.
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_0)
        assertEquals(CalculatorView.GRAPH to 105.0, controller.state.view to controller.readGraphWindow()!!.yMax)

        // A function that is off still has its value in an expression.
        assertEquals(106.0, CalculatorDisplayMemory.evaluateForGraph("Y₂+Y₁", 3.0))
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal(5))
        submitRaw("Y₂+Y₀")
        assertEquals("108", CalculatorDisplayMemory.allSubmitted().last().result)

        // With none in use the graph stays as it is and TRACE has a free cursor.
        YEqualsMemory.switch(FunctionSwitch(null, on = false))
        WindowSettingsMemory.restore(DEFAULT_WINDOW)
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_0)
        assertEquals(CalculatorView.GRAPH to DEFAULT_WINDOW, controller.state.view to WindowSettingsMemory.snapshot())
        controller.press(CalculatorKey.TRACE, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.UP)
        assertEquals(TraceState(null, 40 / 138.0, 20 / 52.0), controller.state.trace)
        assertEquals("X=0.289855" to "Y=0.384615", TraceController.labels(controller.state.trace!!))
    }

    /** Runs an item of the CALC menu on Y1, and Y2 for an intersection, in the standard window or a wider one. */
    private fun calculateOnGraph(kind: GraphCalculationKind, equations: List<String>, vararg points: String, wide: Double = 10.0): GraphOutcome {
        equations.forEachIndexed { slot, equation -> YEqualsMemory.setEquation(slot, equation) }
        return GraphCalculation(
            kind, equations.indices.map { CalculatorYFunction.entries[it].storage }, points.map(::BigDecimal),
            GraphWindow(-wide, wide, 1.0, -10.0, 10.0, 1.0, 1), 0, CalculatorDisplayMemory.snapshot()
        ).run()
    }

    @Test
    fun calcItemsFindTheirPointsWithTheAcceptedMethods() {
        fun check(
            kind: GraphCalculationKind, equation: String, points: List<String>, x: Double, y: Double, answer: Double? = x,
            tolerance: Double = 1e-10, height: Double = 1e-9
        ) {
            val name = "$kind $equation $points"
            val found = assertIs<GraphOutcome.Found>(calculateOnGraph(kind, equation.split(" and "), *points.toTypedArray()), name)
            assertEquals(x, found.x!!.toDouble(), abs(x) * tolerance + 1e-300, name)
            assertEquals(y, found.y!!.toDouble(), height, name)
            if (answer == null) assertEquals(null, found.answer, name) else assertEquals(answer, found.answer!!.toDouble(), abs(answer) * tolerance + 1e-300, name)
        }
        fun fails(kind: GraphCalculationKind, equation: String, vararg points: String) =
            assertIs<GraphOutcome.Failed>(calculateOnGraph(kind, equation.split(" and "), *points), "$kind $equation").failure.error
        val zero = GraphCalculationKind.ZERO
        val minimum = GraphCalculationKind.MINIMUM
        val maximum = GraphCalculationKind.MAXIMUM
        val intersect = GraphCalculationKind.INTERSECT
        val slope = GraphCalculationKind.DERIVATIVE
        val integral = GraphCalculationKind.INTEGRAL

        check(GraphCalculationKind.VALUE, "X^2-4", listOf("3"), 3.0, 5.0, answer = null)
        check(zero, "X^2-4", listOf("0", "5", "1"), 2.0, 0.0)
        // The guess decides between several zeros.
        check(zero, "X^2-4", listOf("-5", "5", "-1.3"), -2.0, 0.0)
        check(zero, "cos(X)", listOf("0", "8", "4.1"), 4.71238898038, 0.0)
        check(zero, "cos(X)", listOf("0", "8", "1"), 1.57079632679, 0.0)
        // One that only touches the axis, met exactly or not, and one of two.
        check(zero, "(X-1)^2", listOf("0", "3", "1.7373"), 1.0, 0.0)
        check(zero, "(X^2-2)^2", listOf("0", "5", "3.33"), 1.41421356237, 0.0)
        check(zero, "(X^2-4)^2", listOf("-5", "5", "-3.1"), -2.0, 0.0)
        check(zero, "abs(X-1)", listOf("0", "3", "2.123"), 1.0, 0.0)
        check(zero, "0", listOf("0", "3", "2.123"), 2.123, 0.0)
        // Tiny bounds, also far from zero, and huge ones.
        check(zero, "X-2EE-9", listOf("0", "1E-8", "7E-9"), 2e-9, 0.0)
        check(zero, "sin((X-1000)*10000)", listOf("1000.0001", "1000.001", "1000.0004"), 1000.000314159265, 0.0)
        check(zero, "X^2-4", listOf("-1E10", "1E10", "5000"), 2.0, 0.0)

        // Asymptotes, a small distance and undefined parts are no zeros; a pole or a jump is said to be one.
        listOf("X^2+1EE-9", "e^(X)", "(e^(X)+e^(-X))/2", "5", "1/X^2", "sqrt(X)+1").forEach {
            assertEquals(CalculatorError.NO_SIGN_CHANGE, fails(zero, it, "-50", "50", "1.2"), it)
        }
        assertEquals(
            listOf(CalculatorError.SINGULARITY, CalculatorError.SINGULARITY),
            listOf(fails(zero, "1/X", "-1", "2", "1"), fails(zero, "int(X)-.5", "0", "3", "1.2"))
        )
        // The function may be undefined at the bounds and the guess.
        check(zero, "ln(X)", listOf("-5", "5", "-4"), 1.0, 0.0)
        listOf(listOf("2", "1", "1.5"), listOf("1", "1", "1"), listOf("0", "1", "3")).forEach {
            assertEquals(CalculatorError.BOUND, fails(zero, "X", *it.toTypedArray()), it.toString())
            assertEquals(CalculatorError.BOUND, fails(minimum, "X", *it.toTypedArray()), it.toString())
        }

        // Smooth extrema have all their digits. At a bound, also of a flat or broken function, they stay just inside like fMin(.
        check(minimum, "X^2-4", listOf("-3", "4", "1"), 0.0, -4.0)
        check(minimum, "X^3-3X", listOf("-3", "3", "1"), 1.0, -2.0)
        check(maximum, "sin(X)", listOf("0", "3", "1"), 1.57079632679, 1.0)
        check(minimum, "abs(X)-1", listOf("-1", "2", "1"), 0.0, -1.0)
        check(minimum, "(X-1000.0003)^2", listOf("1000", "1000.001", "1000.0005"), 1000.0003, 0.0)
        check(minimum, "X^2-4X", listOf("-1E10", "1E10", "1"), 2.0, -4.0)
        check(maximum, "X^2-4", listOf("-3", "4", "1"), 3.9999939, 11.9999513, tolerance = 1e-8, height = 1e-6)
        check(minimum, "5", listOf("0", "5", "2"), 4.99999296, 5.0, tolerance = 1e-8)
        check(minimum, "1/X", listOf("-1", "2", "1"), 1.99999317, .5000017, tolerance = 1e-8, height = 1e-7)
        listOf(minimum to "-1/X^2", maximum to "tan(X)", minimum to "ln(abs(X))").forEach { (kind, equation) ->
            assertEquals(CalculatorError.SINGULARITY, fails(kind, equation, "-1", "2", "1"), equation)
        }
        assertEquals(CalculatorError.NONREAL_ANSWERS, fails(minimum, "sqrt(X)", "-1", "2", "1"))

        check(intersect, "X^2-4 and X+1", listOf("4"), 2.79128784747792, 3.79128784747792)
        check(intersect, "X^2-4 and X+1", listOf("-1"), -1.79128784747792, -.79128784747792)
        check(intersect, "X^2 and 2X-1", listOf("3.21"), 1.0, 1.0)
        check(intersect, "abs(X) and X", listOf("-3"), 0.0, 0.0)
        listOf("X and X+1", "X and X", "(X+1)^2 and X^2+2X+1", "sin(X) and cos(X-π/2)").forEach {
            assertEquals(CalculatorError.NO_SIGN_CHANGE, fails(intersect, it, "1.234"), it)
        }
        assertEquals(CalculatorError.SINGULARITY, fails(intersect, "1/X and 0", "1"))

        // The slope is that of nDeriv(, unless the function changes within its step.
        check(slope, "X^2-4", listOf("2"), 2.0, 0.0, answer = 4.0)
        check(slope, "X^3", listOf("2"), 2.0, 8.0, answer = 12.000001)
        check(slope, "abs(X)", listOf("0"), 0.0, 0.0, answer = 0.0)
        check(slope, "sin(1EE6X)", listOf("1E-7"), 1e-7, .0998334166468, answer = 995004.0, tolerance = 1e-6)
        check(slope, "1/X", listOf("0.0005"), .0005, 2000.0, answer = -4e6, tolerance = 1e-5)
        assertEquals(CalculatorError.NONREAL_ANSWERS, fails(slope, "sqrt(X)", "0"))

        check(integral, "X^2-4", listOf("0", "3"), 3.0, 5.0, answer = -3.0)
        check(integral, "X^2-4", listOf("3", "0"), 0.0, -4.0, answer = 3.0)
        check(integral, "X", listOf("2", "2"), 2.0, 2.0, answer = 0.0)
        check(integral, "sin(1EE8X)^2", listOf("0", "1E-6"), 1e-6, .2564061624965, answer = 5.02183243243e-7)
        assertEquals(CalculatorError.DIVISION_BY_ZERO, fails(integral, "1/X", "-1", "1"))
        assertEquals(CalculatorError.TOLERANCE, fails(integral, "1/X", "-1", "2"))
        assertEquals(CalculatorError.NONREAL_ANSWERS, fails(integral, "sqrt(X)", "-1", "2"))

        // Without a value there is a place but no answer.
        listOf(GraphCalculationKind.VALUE, slope).forEach {
            assertEquals(GraphOutcome.Found(BigDecimal.ZERO, null), calculateOnGraph(it, listOf("1/X"), "0"))
        }
        // Nothing depends on a window that only shows more, and a stopped search says so.
        assertEquals(
            calculateOnGraph(intersect, listOf("X^2-4", "X+1"), "4"), calculateOnGraph(intersect, listOf("X^2-4", "X+1"), "4", wide = 1e6)
        )
        val stopped = GraphCalculation(
            zero, listOf("Y₁"), listOf("0", "5", "1").map(::BigDecimal), GraphWindow(-9.0, 9.0, 1.0, -9.0, 9.0, 1.0, 1), 0, CalculatorDisplayMemory.snapshot()
        ).run(CalculationWork(CalculationWork.HOME_STEPS).also(CalculationWork::stop))
        assertEquals(CalculatorError.BREAK, assertIs<GraphOutcome.Failed>(stopped).failure.error)
    }

    /** Opens item [number] of the CALC menu. */
    private fun CalculatorController.calc(number: Int) = press(
        CalculatorKey.SECOND, CalculatorKey.TRACE, CalculatorKey.entries.first { it.name == "DIGIT_$number" }
    )

    /** Types each number and enters it. */
    private fun CalculatorController.answer(vararg numbers: String) = numbers.forEach { number ->
        number.forEach { symbol ->
            when (symbol) {
                '-' -> press(CalculatorKey.NEGATIVE)
                '.' -> press(CalculatorKey.DECIMAL)
                '/' -> press(CalculatorKey.DIVIDE)
                'π' -> press(CalculatorKey.SECOND, CalculatorKey.POWER)
                else -> press(CalculatorKey.entries.first { it.name == "DIGIT_$symbol" })
            }
        }
        press(CalculatorKey.ENTER)
    }

    private fun CalculatorController.calcRows() = GraphCalcController.rows(state.graphCalc!!, state.trace!!) { _, _ -> true }
        .let { listOf(it.label, it.first, it.second) }

    /** X, Y and Ans as the next entry on Home reads them. */
    private fun graphStores(): List<BigDecimal?> = listOf(CalculatorVariable.X, CalculatorVariable.Y).map { CalculatorVariableMemory.value(it).real } +
        (CalculatorDisplayMemory.snapshot().previousAnswer as? CalculatorScalarValue)?.real

    private fun restart() {
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
    }

    private fun numbers(vararg values: String?): List<BigDecimal?> = values.map { it?.let(::BigDecimal) }

    @Test
    fun calcMenuAsksOnTheGraphAndStoresWhatItFinds() {
        val controller = CalculatorController()
        val state = controller.state
        YEqualsMemory.setEquation(0, "X^2-4")
        YEqualsMemory.setEquation(1, "X+1")
        submitRaw("77")

        controller.press(CalculatorKey.SECOND, CalculatorKey.TRACE)
        assertEquals(
            listOf("value", "zero", "minimum", "maximum", "intersect", "dy/dx", "∫f(x)dx"),
            state.compactMenu!!.selectedTab.items.map { it.label }
        )
        // 8 is no item, and Clear leaves.
        controller.press(CalculatorKey.DIGIT_8)
        assertEquals(CalculatorView.COMPACT_MENU, state.view)
        controller.press(CalculatorKey.CLEAR)
        assertEquals(CalculatorView.HOME, state.view)

        // value: a number, stored without touching Ans, then the other function there, and a new number.
        controller.calc(1)
        assertEquals(CalculatorView.GRAPH to listOf("", "", ""), state.view to controller.calcRows())
        controller.answer("3")
        assertEquals(listOf("", "X=3", "Y=5"), controller.calcRows())
        assertEquals(numbers("3", "5", "77"), graphStores())
        controller.press(CalculatorKey.DOWN)
        assertEquals(TraceState(1, 3.0) to null, state.trace to state.graphCalc)
        assertEquals(numbers("3", "5", "77"), graphStores())
        controller.calc(1)
        controller.answer("1")
        controller.answer("2")
        assertEquals(listOf("", "X=2", "Y=0"), controller.calcRows())

        // zero: the function is chosen at the first question only, a bound by arrows and one by a number.
        controller.calc(2)
        assertEquals(listOf("Left Bound?", "X=0", "Y=-4") to "CALC ZERO", controller.calcRows() to GraphCalcController.title(state))
        controller.press(CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.ENTER)
        assertEquals("Right Bound?" to listOf(0), controller.calcRows().first() to state.graphCalc!!.curves)
        controller.press(CalculatorKey.DOWN)
        assertEquals(0, state.trace!!.functionIndex)
        controller.press(CalculatorKey.DIGIT_5)
        assertEquals("5", state.graphCalc!!.entry!!.text)
        controller.press(CalculatorKey.ENTER)
        assertEquals(listOf("Guess?", "X=5", "Y=21"), controller.calcRows())
        assertEquals(listOf(GraphQuestion.LEFT_BOUND, GraphQuestion.RIGHT_BOUND), state.graphCalc!!.marks.map { it.first })
        repeat(5) { controller.press(CalculatorKey.LEFT) }
        controller.press(CalculatorKey.ENTER)
        settle(controller)
        assertEquals(listOf("Zero", "X=2", "Y=0"), controller.calcRows())
        assertEquals(numbers("2", "0", "2"), graphStores())
        assertEquals(emptyList(), state.graphCalc!!.marks)
        // Enter puts the name away, and Clear the result.
        controller.press(CalculatorKey.ENTER)
        assertEquals(null to "Zero", GraphCalcController.title(state) to controller.calcRows().first())
        controller.press(CalculatorKey.CLEAR)
        assertEquals(Triple(CalculatorView.GRAPH, null, null), Triple(state.view, state.trace, state.graphCalc))

        // The guess decides, and the arrows go on freely from a result.
        controller.calc(2)
        controller.answer("-5", "5", "-1")
        settle(controller)
        assertEquals(listOf("Zero", "X=-2", "Y=0"), controller.calcRows())
        controller.press(CalculatorKey.RIGHT)
        assertEquals(TraceState(null, -2 + 20 / 138.0, 0.0) to null, state.trace to state.graphCalc)

        controller.calc(3)
        controller.answer("-3", "4", "1")
        settle(controller)
        assertEquals(listOf("Minimum", "X=0", "Y=-4") to numbers("0", "-4", "0"), controller.calcRows() to graphStores())
        controller.calc(6)
        assertEquals(listOf("", "X=0", "Y=-4"), controller.calcRows())
        controller.answer("3")
        assertEquals(listOf("dy/dx=6", "X=3", "Y=5") to numbers("3", "5", "6"), controller.calcRows() to graphStores())

        // A digit on a result asks for the value there.
        controller.answer("4")
        assertEquals(listOf("", "X=4", "Y=12") to numbers("4", "12", "6"), controller.calcRows() to graphStores())

        // Home and a restart read the same numbers, until the next answer.
        controller.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        restart()
        assertEquals(numbers("4", "12", "6"), graphStores())
        assertEquals("16", submitRaw("Ans+X+Y-6"))
        assertEquals(BigDecimal(16), graphStores().last())
        restart()
        assertEquals(BigDecimal(16), graphStores().last()!!.stripTrailingZeros())
    }

    @Test
    fun calcIntersectTakesTwoOfTheCurvesAndTheIntegralFillsItsRegion() {
        val controller = CalculatorController()
        val state = controller.state
        listOf("cos(X)", "X", "3").forEachIndexed { slot, equation -> YEqualsMemory.setEquation(slot, equation) }
        controller.calc(5)
        assertEquals("First curve?" to 0, controller.calcRows().first() to state.trace!!.functionIndex)
        // A number is no curve.
        controller.press(CalculatorKey.DIGIT_4)
        assertEquals(null, state.graphCalc!!.entry)
        controller.press(CalculatorKey.DOWN, CalculatorKey.ENTER)
        assertEquals("Second curve?" to 2, controller.calcRows().first() to state.trace!!.functionIndex)
        // The first curve cannot be the second one as well.
        controller.press(CalculatorKey.UP, CalculatorKey.ENTER)
        assertEquals("Second curve?" to listOf(1), controller.calcRows().first() to state.graphCalc!!.curves)
        controller.press(CalculatorKey.DOWN, CalculatorKey.ENTER)
        assertEquals(listOf("Guess?", "X=0", "Y=3") to listOf(1, 2), controller.calcRows() to state.graphCalc!!.curves)
        controller.answer("1")
        settle(controller)
        assertEquals(listOf("Intersection", "X=3", "Y=3") to numbers("3", "3", "3"), controller.calcRows() to graphStores())

        // With one function there is no second curve to take, and with none an item only shows the graph.
        YEqualsMemory.switch(FunctionSwitch(setOf(CalculatorYFunction.Y1, CalculatorYFunction.Y3), on = false))
        controller.calc(5)
        controller.press(CalculatorKey.ENTER, CalculatorKey.ENTER, CalculatorKey.DOWN, CalculatorKey.ENTER)
        assertEquals("Second curve?", controller.calcRows().first())
        YEqualsMemory.switch(FunctionSwitch(null, on = false))
        controller.calc(2)
        assertEquals(Triple(CalculatorView.GRAPH, null, null), Triple(state.view, state.trace, state.graphCalc))

        YEqualsMemory.setEquation(0, "X^2-4")
        controller.calc(7)
        assertEquals("Lower Limit?", controller.calcRows().first())
        controller.answer("3", "0")
        settle(controller)
        assertEquals(listOf("∫f(x)dx=3", "[3,0]", "") to numbers("0", "-4", "3"), controller.calcRows() to graphStores())
        val region = assertIs<IntegralShade>(state.drawings.shades.single())
        assertEquals(listOf(-4.0, -3.0, 5.0), listOf(-7.0, 1.0, 3.0).map { region.height(region.inside(it)) })
        assertEquals(YEqualsMemory.settings(0).ink to 71..92, region.ink to region.columns(controller.readGraphWindow()!!, 141))

        // The region stays through other items and a look at Y=; a second one adds to it. A new window erases both.
        controller.press(CalculatorKey.Y_EQUALS)
        controller.calc(7)
        controller.answer("-1", "1")
        settle(controller)
        assertEquals(-3.0, (state.drawings.shades.first() as IntegralShade).height(1.0))
        assertEquals(2 to null, state.drawings.shades.size to state.drawings.newest)
        controller.press(CalculatorKey.GRAPH)
        assertEquals(2, state.drawings.shades.size)
        // So does another equation, also one that was only added, as on the reference.
        listOf({ YEqualsMemory.setEquation(1, "X+3") }, { YEqualsMemory.setEquation(0, "5") }).forEach { change ->
            controller.calc(7)
            controller.answer("-1", "1")
            settle(controller)
            assertTrue(state.drawings.shades.isNotEmpty())
            change()
            assertEquals(0, state.drawings.shades.size)
            controller.press(CalculatorKey.GRAPH)
            assertEquals(0, state.drawings.shades.size)
        }
        // And a new value of a variable the function reads, also through another name, but not of any other one.
        YEqualsMemory.setEquation(0, "AX^2")
        YEqualsMemory.setEquation(1, CalculatorYFunction.Y1.storage + "+1")
        YEqualsMemory.switch(FunctionSwitch(setOf(CalculatorYFunction.Y1), on = false))
        controller.calc(7)
        controller.answer("-1", "1")
        settle(controller)
        listOf(CalculatorVariable.B, CalculatorVariable.X, CalculatorVariable.Y).forEach { CalculatorVariableMemory.set(it, BigDecimal(6)) }
        assertEquals(1, state.drawings.shades.size)
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal(2))
        assertEquals(0, state.drawings.shades.size)
        controller.calc(7)
        controller.answer("-1", "1")
        settle(controller)
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_4)
        assertEquals(0, state.drawings.shades.size)
    }

    @Test
    fun calcErrorsLeadBackAndNothingStaleOrStoppedIsShownOrStored() {
        val session = CalculatorSession()
        val controller = session.controller
        val state = controller.state
        YEqualsMemory.setEquation(0, "X^2-4")
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal(8))
        submitRaw("77")
        val before = numbers("8", "0", "77")
        fun plain() = assertEquals(Triple(null, null, null), Triple(state.trace, state.graphCalc, state.calculation))

        // A number outside the window: Goto returns to it, at its start. A list is no place either.
        controller.calc(1)
        controller.answer("15")
        assertEquals("ERROR: INVALID" to CalculatorView.GRAPH, state.homeError!!.title to state.view)
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals("15" to 0, state.graphCalc!!.entry!!.let { it.text to it.cursor })
        controller.press(CalculatorKey.DELETE, CalculatorKey.CLEAR, CalculatorKey.SECOND, CalculatorKey.OPEN_PARENTHESIS)
        controller.press(CalculatorKey.DIGIT_1, CalculatorKey.SECOND, CalculatorKey.CLOSE_PARENTHESIS, CalculatorKey.ENTER)
        assertEquals(CalculatorError.DATA_TYPE, state.homeError!!.failure.error)
        controller.press(CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.HOME, state.view)
        plain()

        // Clear empties X=, then leaves; at a later question it goes back to the cursor first.
        controller.calc(1)
        controller.press(CalculatorKey.DIGIT_1, CalculatorKey.CLEAR)
        assertEquals("", state.graphCalc!!.entry!!.text)
        controller.press(CalculatorKey.CLEAR)
        plain()
        controller.calc(2)
        controller.press(CalculatorKey.DIGIT_1, CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals("Left Bound?" to null, controller.calcRows().first() to state.graphCalc!!.entry)

        // Reversed bounds are noticed after the guess, and Goto asks for them again. Other failures ask for the guess again.
        controller.answer("3", "1", "2")
        settle(controller)
        assertEquals("ERROR: BOUND", state.homeError!!.title)
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals("Left Bound?" to emptyList(), controller.calcRows().first() to state.graphCalc!!.points)
        controller.answer("3", "5", "4")
        settle(controller)
        assertEquals("ERROR: NO SIGN CHANGE", state.homeError!!.title)
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals("Guess?", controller.calcRows().first())
        // A failure in the function is shown in Y=.
        YEqualsMemory.setEquation(0, "2+sqrt(X)")
        controller.calc(7)
        controller.answer("-1", "1")
        settle(controller)
        assertEquals("ERROR: NONREAL ANSWERS", state.homeError!!.title)
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals(CalculatorView.Y_EQUALS, state.view)
        plain()
        assertEquals(before to 0, graphStores() to state.drawings.shades.size)

        // Without a value nothing is stored, and the row says so.
        YEqualsMemory.setEquation(0, "1/X")
        controller.calc(6)
        controller.answer("0")
        assertEquals(listOf("", "X=0", "Y=") to before, controller.calcRows() to graphStores())

        // Every way out, and a changed function, window or mode, ends the question or the result.
        val exits = listOf(
            CalculatorCommand.QuitToHome, CalculatorCommand.OpenView(CalculatorView.GRAPH), CalculatorCommand.OpenView(CalculatorView.Y_EQUALS),
            CalculatorCommand.OpenView(CalculatorView.WINDOW), CalculatorCommand.OpenCompactMenu(CompactMenuId.MATH)
        )
        exits.forEach { exit ->
            controller.calc(6)
            controller.dispatchCommand(exit)
            assertEquals(null to null, state.trace to state.graphCalc, exit.toString())
        }
        listOf(
            { YEqualsMemory.setEquation(0, "X^2-4") }, { WindowSettingsMemory.setGraphWindow("-5", "5", "1", "-5", "5", "1") }, ::selectDegreeMode,
            { YEqualsMemory.switch(FunctionSwitch(setOf(CalculatorYFunction.Y1), on = false)) }
        ).forEachIndexed { index, change ->
            controller.press(CalculatorKey.CLEAR)
            controller.calc(6)
            controller.answer("2")
            assertTrue(state.graphCalc != null, "$index")
            change()
            controller.tick()
            assertEquals(null to null, state.trace to state.graphCalc, "$index")
        }

        // A slow function: other keys wait, ON stops it, and Goto returns to the guess. Quit and closing leave.
        YEqualsMemory.setEquation(0, "Σ(fnInt(X,X,0,A),A,1,9^7)-X")
        fun start() {
            controller.calc(2)
            controller.answer("0", "3", "1")
            assertTrue(state.calculation != null)
        }
        val stores = graphStores()
        start()
        controller.press(CalculatorKey.LEFT, CalculatorKey.GRAPH)
        assertTrue(state.calculation != null)
        controller.press(CalculatorKey.ON)
        settle(controller)
        assertEquals("ERROR: BREAK", state.homeError!!.title)
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals("Guess?" to 1.0, controller.calcRows().first() to state.trace!!.x)
        controller.press(CalculatorKey.ENTER)
        assertTrue(controller.dismissTransientOverlay())
        assertEquals("Guess?" to null, controller.calcRows().first() to state.calculation)
        controller.press(CalculatorKey.ENTER, CalculatorKey.SECOND, CalculatorKey.MODE)
        assertEquals(CalculatorView.HOME, state.view)
        plain()
        start()
        controller.tick(shown = false)
        plain()
        // An answer that comes after a change is dropped.
        start()
        YEqualsMemory.setEquation(0, "X-1")
        controller.press(CalculatorKey.CLEAR)
        settle(controller)
        plain()
        assertEquals(Triple(null, stores, 0), Triple(state.homeError, graphStores(), state.drawings.shades.size))
    }

    @Test
    fun calcRowsFollowTheNumberFormatAndFormatSettings() {
        val controller = CalculatorController()
        YEqualsMemory.setEquation(0, "X^2-3")
        fun narration() = GraphCalcController.narration(controller.state)!!
        controller.calc(2)
        assertTrue("CALC ZERO, Y₁, Left Bound?, X=0, Y=-3" in narration().title, narration().title)
        controller.answer("0", "3", "1")
        settle(controller)
        assertEquals(listOf("Zero", "X=1.732050808", "Y=0"), controller.calcRows())
        // The row takes as many digits as it has room for, and the store has them all.
        val short = GraphCalcController.rows(controller.state.graphCalc!!, controller.state.trace!!) { text, _ -> text.length <= 8 }
        assertEquals("X=1.7321" to BigDecimal("1.7320508075689"), short.first to graphStores().first())

        selectNumberDisplay("Sci", "2")
        controller.calc(6)
        controller.answer("3")
        assertEquals(listOf("dy/dx=6.00E0", "X=3.00E0", "Y=6.00E0"), controller.calcRows())
        assertTrue("dy/dx=6.00E0, X=3.00E0" in narration().title, narration().title)
        selectFormat(row = 1, option = 1)
        controller.calc(2)
        assertEquals(listOf("Left Bound?", "", ""), controller.calcRows())
        controller.answer("0", "3", "1")
        settle(controller)
        assertEquals("X=1.73E0", controller.calcRows()[1])
    }

    @Test
    fun rawY0OfOldTextStaysYTimesZeroWhileTheNamedFunctionWorksEverywhere() {
        CalculatorVariableMemory.set(CalculatorVariable.Y, BigDecimal(5))
        YEqualsMemory.setEquation(9, "X+7")
        assertEquals(listOf(3.0, 12.0), listOf("Y0+3", "Y₀+3").map { CalculatorDisplayMemory.evaluateForGraph(it, 2.0) })
        assertEquals("X+7", CalculatorRecall.contents(RecallSource.of(CalculatorYFunction.Y0)!!)?.text)
        assertEquals(CalculatorYFunction.entries.toList(), (1..9).plus(0).map(CalculatorYFunction::numbered))

        val controller = CalculatorController()
        // VARS, Y-VARS, Function, 0.
        controller.press(CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_0)
        controller.press(CalculatorKey.ADD, CalculatorKey.DIGIT_1, CalculatorKey.ENTER)
        assertEquals("Y₀+1" to "8", CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })
        // The cursor crosses the name in one step, and DEL takes all of it.
        CalculatorDisplayMemory.appendRecalledHistory("2Y₀")
        CalculatorDisplayMemory.moveCursorLeft()
        assertEquals(1, CalculatorDisplayMemory.cursorPosition())
        CalculatorDisplayMemory.deleteAtCursor()
        assertEquals("2", CalculatorDisplayMemory.current())
    }

    @Test
    fun functionSwitchesAreHomeCommandsWithTheReferenceErrors() {
        fun on() = (0..9).filter { YEqualsMemory.settings(it).on }
        assertEquals(listOf("Done", "Done"), listOf("FnOff ", "FnOn 1,0").map(::submitRaw))
        assertEquals(listOf(0, 9), on())
        assertEquals("Done", submitRaw("FnOn "))
        assertEquals((0..9).toList(), on())
        // Each number may be calculated, and 3 is there twice.
        assertEquals("Done", submitRaw("FnOff 1+2,3,abs(-5)"))
        assertEquals(listOf(0, 1, 3, 5, 6, 7, 8, 9), on())
        val entries = listOf("FnOff 11", "FnOff 1,-1", "FnOn 1.5", "FnOn {1,2}", "1+FnOn ", "FnOn 1,", "FnOff 1/0")
        val before = on()
        val failures = entries.map { entry ->
            CalculatorDisplayMemory.appendRecalledHistory(entry)
            val failure = CalculatorDisplayMemory.submit()!!
            CalculatorDisplayMemory.quitFailedEntry()
            failure.error to (failure.location as? CalculatorErrorLocation.Entry)?.position
        }
        assertEquals(
            listOf(
                CalculatorError.DOMAIN to 6, CalculatorError.DOMAIN to 8, CalculatorError.DOMAIN to 5, CalculatorError.DATA_TYPE to 10,
                CalculatorError.SYNTAX to 2, CalculatorError.SYNTAX to 7
            ),
            failures.take(6)
        )
        assertEquals(listOf("Done", CalculatorError.DIVISION_BY_ZERO), listOf(submitRaw("FnOff (1"), failures.last().first))
        assertEquals(before - 0, on(), "An entry with an error switches nothing")

        // The same two commands from VARS and CATALOG, and only on Home.
        val session = CalculatorSession()
        val controller = session.controller
        val state = controller.state
        controller.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        controller.press(CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.DIGIT_4, CalculatorKey.DIGIT_1)
        assertEquals("FnOn ", CalculatorDisplayMemory.current())
        // One step over the word, and DEL takes all of it.
        controller.press(CalculatorKey.LEFT)
        assertEquals(0, CalculatorDisplayMemory.cursorPosition())
        controller.press(CalculatorKey.DELETE)
        assertEquals("", CalculatorDisplayMemory.current())
        controller.press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
        state.catalog!!.move(CalculatorCatalog.entries.indexOfFirst { it.name == "FnOff" })
        controller.press(CalculatorKey.ENTER, CalculatorKey.DIGIT_9, CalculatorKey.ENTER)
        assertEquals("FnOff 9" to false, CalculatorDisplayMemory.allSubmitted().last().input to YEqualsMemory.settings(8).on)
        controller.press(CalculatorKey.Y_EQUALS, CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.DIGIT_4, CalculatorKey.DIGIT_1)
        assertEquals("" to true, YEqualsMemory.equation(YEqualsMemory.selectedIndex) to state.compactMenu!!.refuses(state.compactMenu!!.selectedItem))
        controller.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR, CalculatorKey.CLEAR, CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
        state.catalog!!.move(CalculatorCatalog.entries.indexOfFirst { it.name == "FnOn" })
        controller.press(CalculatorKey.ENTER)
        assertEquals(CatalogOrigin.GRAPH_EXPRESSION to true, state.catalog?.origin to (state.catalog?.refusal != null))
    }

    @Test
    fun solidLinesHaveNoGapsAndDottedOnesKeepTheirDistance() {
        /** The cells of a plot of 10 by 10, with X for ink, after a line through [rows]. */
        fun drawn(style: FunctionLineStyle, vararg rows: Int?): List<String> {
            val cells = Array(10) { CharArray(10) { '.' } }
            val pen = GraphPen(style, 0, 9, 0, 9) { left, top, right, bottom ->
                for (y in top until bottom) for (x in left until right) cells[y][x] = 'X'
            }
            rows.forEachIndexed { column, row -> if (row == null) pen.lift() else pen.moveTo(column, row) }
            return cells.map { it.concatToString() }
        }
        fun inked(rows: List<String>) = rows.withIndex().filter { 'X' in it.value }.map { it.index }
        // One column after another, as before; a steep part is filled in between.
        assertEquals("XXXX......", drawn(FunctionLineStyle.THIN, 4, 4, 4, 4)[4])
        assertEquals((1..8).toList(), inked(drawn(FunctionLineStyle.THIN, 1, 8)))
        assertEquals(1, drawn(FunctionLineStyle.THIN, 1, 8).maxOf { row -> row.count { it == 'X' } })
        assertEquals(listOf(4, 5), inked(drawn(FunctionLineStyle.THICK, 4, 4, 4)))
        assertEquals("X..X..X...", drawn(FunctionLineStyle.DOT_THIN, 4, 4, 4, 4, 4, 4, 4, 4)[4])
        assertEquals("XX...XX...", drawn(FunctionLineStyle.DOT_THICK, 4, 4, 4, 4, 4, 4, 4, 4)[4])
        assertEquals(listOf(0, 3, 6, 9), inked(drawn(FunctionLineStyle.DOT_THIN, 0, 9)))
        // A gap ends the line, and nothing leaves the plot, however far the function goes.
        assertEquals("X.X.......", drawn(FunctionLineStyle.THIN, 4, null, 4)[4])
        assertEquals((0..5).toList(), inked(drawn(FunctionLineStyle.THIN, 5, Int.MIN_VALUE)))
        assertEquals(listOf(9), inked(drawn(FunctionLineStyle.THICK, 9, 9)))
        assertEquals(emptyList(), inked(drawn(FunctionLineStyle.THICK, Int.MAX_VALUE, Int.MAX_VALUE)))
    }

    @Test
    fun tableSetupStoresNumbersAndTableRefusesAStepOfZero() {
        val controller = CalculatorController()
        val state = controller.state
        fun setStep(vararg keys: CalculatorKey) {
            controller.press(CalculatorKey.SECOND, CalculatorKey.WINDOW)
            repeat(3) { TableSettingsMemory.selectPrevious() }
            controller.press(CalculatorKey.DOWN)
            controller.press(CalculatorKey.CLEAR)
            controller.press(*keys, CalculatorKey.ENTER)
        }
        fun column() = TableViewController.let { table -> (0..2).map { table.xCellText(state.table!!, it) } }
        fun open(): List<String> {
            controller.press(CalculatorKey.SECOND, CalculatorKey.GRAPH)
            return column()
        }
        setStep(CalculatorKey.DIGIT_3, CalculatorKey.SQUARE)
        assertEquals("9" to listOf("0", "9", "18"), TableSettingsMemory.deltaTbl() to open())
        setStep(CalculatorKey.DIGIT_1, CalculatorKey.DIVIDE, CalculatorKey.DIGIT_3)
        assertEquals("0.33333333333333" to listOf("0", "0.3333333333", "0.6666666667"), TableSettingsMemory.deltaTbl() to open())
        setStep(CalculatorKey.NEGATIVE, CalculatorKey.DECIMAL, CalculatorKey.DIGIT_5)
        assertEquals(listOf("0", "-0.5", "-1"), open())
        // An emptied value comes back, also when the screen is left without Enter.
        setStep()
        assertEquals("-.5".toBigDecimal(), TableSettingsMemory.deltaTbl().toBigDecimal())
        controller.press(CalculatorKey.SECOND, CalculatorKey.WINDOW)
        TableSettingsMemory.clearSelected()
        assertEquals(listOf("0", "-0.5", "-1"), open())

        // Zero is a value of its own, but no step to count with.
        setStep(CalculatorKey.DIGIT_0)
        assertEquals(null, state.homeError)
        controller.press(CalculatorKey.SECOND, CalculatorKey.GRAPH)
        assertEquals(CalculatorView.TABLE_SETUP to CalculatorError.DOMAIN, state.view to state.homeError?.failure?.error)
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals(Triple(CalculatorView.TABLE_SETUP, null, 1), Triple(state.view, state.homeError, TableSettingsMemory.selectedIndex))
        // Text that is no number stops where the error is.
        controller.press(CalculatorKey.CLEAR, CalculatorKey.DIGIT_1, CalculatorKey.DIVIDE, CalculatorKey.DIGIT_0, CalculatorKey.ENTER)
        assertEquals(CalculatorError.DIVISION_BY_ZERO, state.homeError?.failure?.error)
        controller.press(CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.HOME, state.view)
        // With Ask the step is not needed.
        TableSettingsMemory.restore("0", "0", TableEntryMode.ASK, TableEntryMode.AUTO)
        assertEquals(listOf("_", "", ""), open())
        assertEquals(CalculatorView.TABLE to null, state.view to state.homeError)
        // Text that an older version saved is not rewritten before it is edited.
        TableSettingsMemory.restore("0", "1/4", TableEntryMode.AUTO, TableEntryMode.AUTO)
        assertEquals(listOf("0", "0.25", "0.5"), open())
        controller.press(CalculatorKey.SECOND, CalculatorKey.WINDOW, CalculatorKey.DOWN, CalculatorKey.DOWN)
        assertEquals("1/4", TableSettingsMemory.deltaTbl())
        TableSettingsMemory.restore("0", "1/0", TableEntryMode.AUTO, TableEntryMode.AUTO)
        controller.press(CalculatorKey.SECOND, CalculatorKey.GRAPH)
        assertEquals(CalculatorError.DIVISION_BY_ZERO, state.homeError?.failure?.error)
    }

    @Test
    fun askedRowsCanBeRemovedAndKeepTheValuesAskedForBesideThem() {
        TableSettingsMemory.restore("0", "1", TableEntryMode.ASK, TableEntryMode.ASK)
        YEqualsMemory.setEquation(9, "X^2")
        val controller = CalculatorController()
        controller.press(CalculatorKey.SECOND, CalculatorKey.GRAPH)
        val table = controller.state.table!!
        fun rows() = (0..2).map { TableViewController.xCellText(table, it) to TableViewController.yCellText(table, 9, it) }
        assertEquals("_" to "", rows()[0])
        listOf(CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_4).forEach { controller.press(it, CalculatorKey.ENTER) }
        assertEquals(listOf("2" to "", "3" to "", "4" to ""), rows())
        controller.press(CalculatorKey.RIGHT, CalculatorKey.ENTER)
        assertEquals("16", rows()[2].second)
        controller.press(CalculatorKey.LEFT, CalculatorKey.UP, CalculatorKey.DELETE)
        assertEquals(listOf("2" to "", "4" to "16", "_" to ""), rows())
        // DEL still edits what is being typed.
        controller.press(CalculatorKey.DIGIT_7, CalculatorKey.DELETE)
        assertEquals("" to 2, table.entry to table.askedXValues.size)
    }

    @Test
    fun aTracedPointIsNotKeptWaitingByTheRestOfASlowGraph() {
        val slow = "fnInt(sin(θ^2),θ,0,99X)"
        fun pending(points: IntRange) = points.count { CalculatorDisplayMemory.readForGraph(slow, 1 + it / 1000.0).pending }
        val controller = CalculatorController()
        assertEquals(2000, pending(1..2000))
        controller.tick()
        settle(controller) { CalculatorDisplayMemory.readForGraph("fnInt(θ,θ,0,X)", 4.0).pending }
        assertEquals(8.0, CalculatorDisplayMemory.evaluateForGraph("fnInt(θ,θ,0,X)", 4.0)!!, 1e-9)
        assertTrue(pending(1..2000) > 0, "The graph goes on after the traced point")
    }

    @Test
    fun tableFollowsChangesWhileItsValuesAreStillCalculated() {
        TableSettingsMemory.restore("1", "1", TableEntryMode.AUTO, TableEntryMode.AUTO)
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal(2)))))
        YEqualsMemory.setEquation(0, "fnInt(θ*L1(1),θ,0,X)")
        YEqualsMemory.setEquation(1, "X")
        val controller = CalculatorController()
        controller.press(CalculatorKey.SECOND, CalculatorKey.GRAPH)
        val table = controller.state.table!!
        fun column() = (0..2).map { TableViewController.yCellText(table, 0, it) }
        fun settled(): List<String> {
            settle(controller) { "" in column() }
            return column()
        }
        assertEquals(listOf("", "", ""), column())
        controller.tick()
        // Each change leaves the cells empty until they are right again.
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal(4)))))
        assertEquals(listOf("", "", "") to listOf("2", "8", "18"), column() to settled())
        YEqualsMemory.setEquation(0, "fnInt(θ,θ,0,2X)")
        controller.tick()
        TableSettingsMemory.restore("2", "2", TableEntryMode.AUTO, TableEntryMode.AUTO)
        assertEquals(listOf("", "", "") to listOf("8", "32", "72"), column() to settled())
        CalculatorListMemory.clear(CalculatorListName.L1)

        // A header that was being edited belongs to its function, not to its place.
        controller.press(CalculatorKey.RIGHT, CalculatorKey.UP, CalculatorKey.ENTER, CalculatorKey.CLEAR, CalculatorKey.DIGIT_9)
        controller.press(CalculatorKey.Y_EQUALS)
        YEqualsMemory.switch(FunctionSwitch(setOf(CalculatorYFunction.Y1), on = false))
        controller.press(CalculatorKey.SECOND, CalculatorKey.GRAPH, CalculatorKey.ENTER)
        assertEquals(listOf("fnInt(θ,θ,0,2X)", "X") to false, listOf(0, 1).map(YEqualsMemory::equation) to table.headerSelected)
    }

    /** Starts the Y= store again from its two files, where null is a missing one. */
    private fun reloadYEquals(equations: List<String>?, settings: List<String>?) {
        resetYEqualsMemory()
        listOf("mi84_calc_y_equals_memory.txt" to equations, "mi84_calc_function_settings.txt" to settings).forEach { (name, lines) ->
            val file = TEST_CONFIG.resolve(name)
            if (lines == null) Files.deleteIfExists(file) else Files.write(file, lines, StandardCharsets.UTF_8)
        }
        invokePrivateNoArg(YEqualsMemory, "load")
    }

    @Test
    fun functionSettingsLiveBesideTheNineEquationLinesThatOlderVersionsKeepReading() {
        val yFile = TEST_CONFIG.resolve("mi84_calc_y_equals_memory.txt")
        val settingsFile = TEST_CONFIG.resolve("mi84_calc_function_settings.txt")
        fun functions() = (0..9).map(YEqualsMemory::equation)
        fun settings() = (0..9).map(YEqualsMemory::settings)

        // A file of an older version: nine lines, with raw names. Everything is on and looks as it did.
        val old = listOf("X^2", "", "sin(X)+Y1", "Y0+3", "frac(1,X)", "", "", "", "L2+X")
        reloadYEquals(old, null)
        assertEquals(old + "", functions())
        assertEquals(FunctionSettings.defaults, settings())
        assertEquals(
            OLD_FUNCTION_COLORS.map(LcdPlotInk::forIdentity), settings().take(9).map(FunctionSettings::ink),
            "The first nine keep the inks they had"
        )
        assertTrue(settings().all { it.on && it.style == FunctionLineStyle.THIN })
        assertFalse(Files.exists(settingsFile), "Reading an old file writes nothing")

        // Settings and Y0 go to the new file only, and an equation only to the old one.
        val oldBytes = Files.readAllBytes(yFile).toList()
        YEqualsMemory.setSettings(0, FunctionSettings(DrawingColor.WHITE, FunctionLineStyle.DOT_THICK, on = false))
        YEqualsMemory.setSettings(4, YEqualsMemory.settings(4).copy(style = FunctionLineStyle.THICK))
        YEqualsMemory.setEquation(9, "Y₁+cos(X)")
        assertEquals(oldBytes, Files.readAllBytes(yFile).toList())
        val saved = listOf(
            "Y1\tOff\tWHITE\tDOT_THICK", "Y2\tOn\tRED\tTHIN", "Y3\tOn\tGREEN\tTHIN", "Y4\tOn\tORANGE\tTHIN",
            "Y5\tOn\tPURPLE\tTHICK", "Y6\tOn\tLTBLUE\tTHIN", "Y7\tOn\tMAGENTA\tTHIN", "Y8\tOn\tYELLOW\tTHIN",
            "Y9\tOn\tGRAY\tTHIN", "Y0\tOn\tBLACK\tTHIN", "Y0=\tY₁+cos(X)"
        )
        assertEquals(saved, Files.readAllLines(settingsFile))
        YEqualsMemory.setEquation(1, "7")
        assertEquals(old.toMutableList().also { it[1] = "7" }, Files.readAllLines(yFile))
        assertEquals(saved, Files.readAllLines(settingsFile))

        // An older version reads nine lines, writes nine lines and never opens the other file.
        val olderVersion = Files.readAllLines(yFile).take(9).toMutableList().also { it[2] = "X-5" }
        Files.write(yFile, olderVersion)
        val changed = settings()
        reloadYEquals(olderVersion, Files.readAllLines(settingsFile))
        assertEquals(olderVersion + "Y₁+cos(X)", functions())
        assertEquals(changed, settings())
        assertEquals(DrawingColor.WHITE to false, settings()[0].let { it.color to it.on })
    }

    @Test
    fun damagedFunctionFilesKeepEveryValueThatCanBeRead() {
        fun functions() = (0..9).map(YEqualsMemory::equation)
        reloadYEquals(listOf("X", "2X"), listOf("Y3\tOff"))
        assertEquals(listOf("X", "2X") + List(8) { "" }, functions(), "Short")
        assertEquals(FunctionSettings.defaults[2].copy(on = false), YEqualsMemory.settings(2))

        reloadYEquals((1..12).map { "$it" }, listOf("Y0=\t5\tjunk", "Y11\tOff\tRED\tTHICK", "Y0=\tX^3"))
        assertEquals((1..9).map { "$it" } + "X^3", functions(), "Long, with the last of two equal names")
        assertEquals(FunctionSettings.defaults, (0..9).map(YEqualsMemory::settings))

        // Each field stands for itself: purple belongs to Y5 alone, and SHADE_ABOVE is not drawn yet.
        reloadYEquals(
            null,
            listOf("", "junk", "Y2\tMaybe\tBROWN\tDOT_THIN", "Y4\tOff\tPURPLE\tWIDE", "Y1\tOff\tpink\tSHADE_ABOVE", "Y5\tOn\tPURPLE\tDOT_THIN")
        )
        assertEquals(List(10) { "" }, functions(), "Missing")
        assertEquals(FunctionSettings(DrawingColor.BROWN, FunctionLineStyle.DOT_THIN), YEqualsMemory.settings(1))
        assertEquals(FunctionSettings(DrawingColor.ORANGE, on = false), YEqualsMemory.settings(3))
        assertEquals(FunctionSettings(DrawingColor.BLUE, on = false), YEqualsMemory.settings(0))
        assertEquals(FunctionSettings(null, FunctionLineStyle.DOT_THIN), YEqualsMemory.settings(4))

        // One byte that is no text loses its own place and nothing else.
        val yFile = TEST_CONFIG.resolve("mi84_calc_y_equals_memory.txt")
        val settingsFile = TEST_CONFIG.resolve("mi84_calc_function_settings.txt")
        resetYEqualsMemory()
        Files.write(yFile, "X^2\n2".toByteArray() + 0xFF.toByte() + "X\nsin(X)\n".toByteArray())
        Files.write(settingsFile, "Y1\tOff\t".toByteArray() + 0xC3.toByte() + "\tTHICK\nY0=\t4X\n".toByteArray())
        invokePrivateNoArg(YEqualsMemory, "load")
        assertEquals(listOf("X^2", "2\uFFFDX", "sin(X)", ""), functions().take(4))
        assertEquals("4X", functions()[9])
        assertEquals(FunctionSettings(DrawingColor.BLUE, FunctionLineStyle.THICK, on = false), YEqualsMemory.settings(0))

        resetYEqualsMemory()
        listOf(yFile, settingsFile).forEach { Files.write(it, ByteArray(0)) }
        invokePrivateNoArg(YEqualsMemory, "load")
        assertEquals(List(10) { "" } to FunctionSettings.defaults, functions() to (0..9).map(YEqualsMemory::settings), "Empty")
    }

    /**
     * Older versions saved scalar L then 2 and the list name L2 as the same bytes. They now always
     * mean the list; the file is neither rewritten nor migrated, and `L*2` is the scalar spelling.
     */
    @Test
    fun savedScalarLDigitTextIsReadAsAListNameWithoutRewritingTheFile() {
        CalculatorListMemory.clear(CalculatorListName.L2)
        CalculatorVariableMemory.set(CalculatorVariable.L, BigDecimal("7"))
        val yFile = TEST_CONFIG.resolve("mi84_calc_y_equals_memory.txt")
        val windowFile = TEST_CONFIG.resolve("mi84_calc_window_settings.txt")
        val displayFile = TEST_CONFIG.resolve("mi84_calc_display_memory.txt")
        val yLines = listOf("L2+X", "L*2+X", "L7+X", "Y₁+1", "", "", "", "", "")
        val windowLines = listOf("0", "L2", "1", "-10", "10", "1", "1", "5/66", "5/33")
        val displayLines = listOf("current\tL2+X", "x\t0", "entry\tL2+X\t14\t14\t")
        val saved = mapOf(yFile to yLines, windowFile to windowLines, displayFile to displayLines)
        saved.forEach { (file, lines) -> Files.write(file, lines, StandardCharsets.UTF_8) }
        val bytes = saved.keys.associateWith { Files.readAllBytes(it).toList() }
        listOf(YEqualsMemory, WindowSettingsMemory, CalculatorDisplayMemory).forEach {
            invokePrivateNoArg(it, "load")
        }

        assertEquals(yLines, (0..8).map(YEqualsMemory::equation))
        assertEquals(
            listOf(null, 15.0, 50.0, null),
            (0..3).map { CalculatorDisplayMemory.evaluateForGraph(YEqualsMemory.equation(it), 1.0) }
        )
        assertEquals("L2", WindowSettingsMemory.value(1))
        assertEquals(null, CalculatorController().readGraphWindow())
        assertEquals("L2+X", CalculatorDisplayMemory.current())
        assertEquals("14", CalculatorDisplayMemory.allSubmitted().single().result)
        assertEquals(bytes, saved.keys.associateWith { Files.readAllBytes(it).toList() })

        // Resubmitting reads the list, which is empty here; the old history row and its Ans value stay.
        assertEquals("ERROR: INVALID DIMENSION", submitEntry())
        submitRaw("Ans+1")
        assertEquals(
            listOf("14", "Error", "15"),
            CalculatorDisplayMemory.allSubmitted().map { it.result }
        )
        assertEquals(displayLines.last(), Files.readAllLines(displayFile, StandardCharsets.UTF_8)[2])

        // Later saves keep untouched ambiguous text; retyping it as L*2 restores the scalar value.
        YEqualsMemory.setEquation(4, "X")
        assertEquals("L2+X", Files.readAllLines(yFile, StandardCharsets.UTF_8)[0])
        YEqualsMemory.setEquation(0, "L*2+X")
        assertEquals(15.0, CalculatorDisplayMemory.evaluateForGraph("Y₁", 1.0))
        assertTrue(WindowSettingsMemory.setGraphWindow("0", "L*2", "1", "-10", "10", "1"))
        assertEquals(14.0, CalculatorController().readGraphWindow()?.xMax)
    }

    @Test
    fun displayHistoryFileKeepsRawAnswersAndReadsTheLegacyNumberOnlyFormat() {
        val displayFile = TEST_CONFIG.resolve("mi84_calc_display_memory.txt")
        enter("1/3")
        CalculatorDisplayMemory.submit()
        CalculatorDisplayMemory.appendAns()
        CalculatorDisplayMemory.appendOperator('*')
        CalculatorDisplayMemory.appendDigit('3')
        CalculatorDisplayMemory.submit()
        val inSessionAnsTimesThree = CalculatorDisplayMemory.allSubmitted().last().result
        resetDisplayMemory()
        Files.deleteIfExists(displayFile)

        enter("1/3")
        CalculatorDisplayMemory.submit()
        enter("1/0")
        submitEntry()
        enter("2+")
        val saved = Files.readAllLines(displayFile, StandardCharsets.UTF_8)
        assertEquals(listOf("current\t2+", "x\t0"), saved.take(2))
        val thirdEntry = saved[2].split('\t')
        assertEquals(listOf("entry", "1/3"), thirdEntry.take(2))
        assertEquals(5, thirdEntry.size)
        assertTrue(thirdEntry[3].startsWith("0.3333333333") && thirdEntry[4].isEmpty())
        assertEquals("entry\t1/0\tError\t\t", saved[3])

        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals("2+", CalculatorDisplayMemory.current())
        assertEquals(listOf("1/3", "1/0"), CalculatorDisplayMemory.allSubmitted().map { it.input })

        // Reloaded Ans skips the error entry and reuses the persisted raw value exactly as the live
        // session does. TI shows a rounded 1 there.
        CalculatorDisplayMemory.clearCurrent()
        CalculatorDisplayMemory.appendAns()
        CalculatorDisplayMemory.appendOperator('*')
        CalculatorDisplayMemory.appendDigit('3')
        CalculatorDisplayMemory.submit()
        assertEquals(inSessionAnsTimesThree, CalculatorDisplayMemory.allSubmitted().last().result)

        Files.write(displayFile, listOf("123", "45", "ab6", "xyz"), StandardCharsets.UTF_8)
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals("123", CalculatorDisplayMemory.current())
        assertEquals(
            listOf("45" to "45", "6" to "6"),
            CalculatorDisplayMemory.allSubmitted().map { it.input to it.result }
        )
    }

    // R2D: recorded on the unchanged parser, before its operators also took matrices.
    @Test
    fun scalarOperatorsAndListFormsKeepTheirGrammarAndErrorPlaces() {
        fun outcome(entry: String) = when (val outcome = calculate(entry)) {
            is HomeOutcome.Succeeded -> outcome.result.display
            is HomeOutcome.Failed -> "${outcome.failure.error} ${(outcome.failure.location as? CalculatorErrorLocation.Entry)?.position}"
        }
        CalculatorVariableMemory.set(CalculatorVariable.M, BigDecimal("3"))
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(listOf("1", "2").map { CalculatorScalarValue(BigDecimal(it)) }))
        val expected = mapOf(
            "2+3*4" to "14", "-3^2" to "-9", "2^3^2" to "512", "2^-1" to "0.5", "2^-1^2" to "0.5", "2^3!" to "64", "2(3)(4)" to "24",
            "6/2(3)" to "9", "2M3" to "18", "(1+2)3^2" to "27", "-2-3-4" to "-9", "1=1=1" to "1", "3≠4 and" to "SYNTAX 3",
            "2>1and0or1" to "1", "5nCr2".replace("nCr", "ℂ") to "10", "2+" to "SYNTAX 2", "2**3" to "SYNTAX 2", "(2,3)" to "SYNTAX 2",
            "(1+2)(1,2)" to "SYNTAX 7", "i>1" to "DATA_TYPE 3", "1+i>1" to "DATA_TYPE 5", "not(i)" to "DATA_TYPE 5", "0^-1" to "DIVISION_BY_ZERO 4",
            "1/0+2" to "DIVISION_BY_ZERO 3", "i!" to "DATA_TYPE 1", "i°" to "DATA_TYPE 1", "abs(1,2)" to "ARGUMENT 7", "round(2.567,1)" to "2.6",
            "iPart(-2.5)" to "-2", "int(-2.5)" to "-3", "fPart(-2.5)" to "-0.5", "sin(i)" to "DATA_TYPE 5", "2EE3^2" to "4000000",
            "dim(L1)" to "2", "dim({4,5,6})" to "3", "cumSum(L1)" to "{1 3}", "augment(L1,{9})" to "{1 2 9}", "Fill(7,L1)" to "Done",
            "Fill(3,2)" to "SYNTAX 7", "cumSum(seq(X,X,1,3))" to "{1 3 6}", "sum(augment(L1,L1))" to "6", "dim(augment(L1,L1))" to "4",
            // Lists are operands now, and their errors have a place.
            "2dim(L1)" to "4", "L1+1" to "{2 3}", "augment(L1,5)" to "DATA_TYPE 12",
            "augment(L1)" to "ARGUMENT 10", "cumSum(L1,L1)" to "ARGUMENT 12", "Fill(L1,3)" to "DATA_TYPE 7", "{1,2}+[[1]]" to "DATA_TYPE 11"
        )
        assertEquals(expected, expected.mapValues { (entry, _) -> outcome(entry) })
    }

    // A list was no answer in older versions. This file is what earlier versions wrote.
    @Test
    fun historyIgnoresLinesItDoesNotKnowAndOldListRowsAreNoAnswer() {
        val displayFile = TEST_CONFIG.resolve("mi84_calc_display_memory.txt")
        val saved = listOf(
            "current\t", "x\t0", "entry\t1/4\t0.25\t0.25\t", "entry\t{1,2}\t{1 2}\t\t",
            "entry\tAns*2\t0.5\t0.50\t", "entry\t{3,4}\t{3 4}\t\t"
        )

        // How an older version reads a file with a line that only a newer one knows.
        Files.write(displayFile, saved + "later\t2\t1\t7\t8", StandardCharsets.UTF_8)
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals(4, CalculatorDisplayMemory.allSubmitted().size)
        assertEquals("1.5", submitRaw("Ans+1"))
        assertEquals("SYNTAX", (calculate("Ans(1,2)") as HomeOutcome.Failed).failure.error.tiType)
    }

    // Results and errors were read from simulator frames.
    @Test
    fun matrixLiteralsNamesAndElementsMatchTheReferenceFrames() {
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(2, 3, "1", "2", "3", "4", "5", "6"))
        CalculatorMatrixMemory.set(CalculatorMatrixName.B, matrix(2, 2, "1", "2", "3", "4"))
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("9"))
        fun shown(entry: String) = assertIs<HomeOutcome.Succeeded>(calculate(named(entry)), entry).result.display
        mapOf(
            "#A" to "[[1 2 3][4 5 6]]", "[[1,2][3,4]]" to "[[1 2][3 4]]", "[[7]]" to "[[7]]",
            // The scalar A in brackets is a row, never the matrix [A].
            "[[A][2A]]" to "[[9][18]]", "[[1/3,-2][sqrt(4),#B(2,1)]]" to "[[0.3333333333 -2][2 3]]",
            "#A(2,3)" to "6", "#A(1+1,#B(1,2))*2" to "10", "2#A(1,2)" to "4", "#A(1,2" to "2", "[[1,2][3,4" to "[[1 2][3 4]]", "[[1,2" to "[[1 2]]", "-#A(1,1)^2" to "-1",
            "abs(#A(1,1)-#A(2,3))" to "5", "{#A(1,1),#A(2,3)}" to "{1 6}", "[[frac(1,2),3]]" to "[[1/2 3]]"
        ).forEach { (entry, result) -> assertEquals(result, shown(entry), entry) }

        fun fails(entry: String, error: CalculatorError, position: Int?) = assertFails(named(entry), error, position)
        fails("#E", CalculatorError.UNDEFINED, 0)
        fails("1+#E(1,1)", CalculatorError.UNDEFINED, 2)
        fails("[[1,2][3]]", CalculatorError.INVALID_DIMENSION, 8)
        fails("[[1,2],[3,4]]", CalculatorError.SYNTAX, 6)
        fails("[1,2]", CalculatorError.SYNTAX, 0)
        fails("[A]", CalculatorError.SYNTAX, 0)
        fails("[[1,2][3,4]](1,2)", CalculatorError.SYNTAX, 14)
        fails("[[1,", CalculatorError.SYNTAX, 4)
        fails("[[1,]]", CalculatorError.SYNTAX, 4)
        fails("[[]]", CalculatorError.SYNTAX, 2)
        fails("[[1,i]]", CalculatorError.DATA_TYPE, 5)
        fails("[[1,#A]]", CalculatorError.DATA_TYPE, 5)
        fails("#B(1)", CalculatorError.ARGUMENT, 3)
        fails("#B(1,1,1)", CalculatorError.ARGUMENT, 7)
        listOf("0,1", "1,0", "3,1", "1,3", "1.5,1", "-1,1", "1EE99,1").forEach {
            fails("#B($it)", CalculatorError.INVALID_DIMENSION, it.length + 2)
        }
        fails("#B(i,1)", CalculatorError.DATA_TYPE, 5)
        fails("#B►DMS", CalculatorError.DATA_TYPE, 1)

        assertEquals("Ⓐ", CalculatorMatrixName.A.entryText)
        assertEquals("2[A](1,2)", CalculatorTokens.readable(named("2#A(1,2)")))
        assertEquals("[[1 2/3][4 5]]", shown("[[1,frac(2,3)][4,5]]►Frac"))
    }

    // R2D: values were worked out by hand; errors were read from simulator frames.
    @Test
    fun matrixArithmeticMatchesHandWorkedResults() {
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(2, 2, "1", "2", "3", "4"))
        CalculatorMatrixMemory.set(CalculatorMatrixName.B, matrix(2, 2, "0", "1", "-1", "2"))
        CalculatorMatrixMemory.set(CalculatorMatrixName.C, matrix(2, 3, "1", "2", "3", "4", "5", "6"))
        CalculatorMatrixMemory.set(CalculatorMatrixName.D, matrix(2, 1, "5", "11"))
        val expected = mapOf(
            "#A+#B" to "[[1 3][2 6]]", "#A-#B" to "[[1 1][4 2]]", "2#A" to "[[2 4][6 8]]", "#A*.5" to "[[0.5 1][1.5 2]]", "#A3" to "[[3 6][9 12]]",
            "#A#B" to "[[-2 5][-4 11]]", "#B*#A" to "[[3 4][5 6]]", "#A#C" to "[[9 12 15][19 26 33]]", "-#A" to "[[-1 -2][-3 -4]]",
            "#A^2" to "[[7 10][15 22]]", "#A^3" to "[[37 54][81 118]]", "#A^0" to "[[1 0][0 1]]", "#A^-1" to "[[-2 1][1.5 -0.5]]", "-#A^2" to "[[-7 -10][-15 -22]]",
            "[[1,1][0,1]]^255" to "[[1 255][0 1]]", "[[4]]^-1" to "[[0.25]]", "(#A+#A)^-1" to "[[-1 0.5][0.75 -0.25]]", "#A^-1#D" to "[[1][2]]", "#A^-1*#A" to "[[1 0][0 1]]",
            "#A=#A" to "1", "#A≠#A" to "0", "#A=#B" to "0", "#A≠#B" to "1", "(#A)(2)" to "[[2 4][6 8]]", "[[1,2]][[3][4]]" to "[[11]]", "#A(1,2)#B" to "[[0 2][-2 4]]",
            "det(#A)" to "-2", "det([[7]])" to "7", "det([[2,0,1][1,3,2][1,1,1]])" to "0", "det([[0,1][1,0]])" to "-1", "2det(#A)+1" to "-3", "sin(0)det(#A)" to "0",
            "#Cᵀ" to "[[1 4][2 5][3 6]]", "#A#Bᵀ" to "[[2 3][4 5]]", "#Aᵀ^-1" to "[[-2 1.5][1 -0.5]]", "#A^-1ᵀ" to "[[-2 1.5][1 -0.5]]", "#A^2ᵀ" to "[[7 15][10 22]]", "#Cᵀᵀ" to "[[1 2 3][4 5 6]]",
            "dim(#C)" to "{2 3}", "sum(dim(#C))" to "5", "identity(3)" to "[[1 0 0][0 1 0][0 0 1]]", "augment(#A,#D)" to "[[1 2 5][3 4 11]]",
            "cumSum(#C)" to "[[1 2 3][5 7 9]]", "ref(#A)" to "[[1 1.333333333][0 1]]", "rref(augment(#A,#D))" to "[[1 0 1][0 1 2]]",
            "ref([[0,0][0,2]])" to "[[0 1][0 0]]", "rref([[1,2,3][2,4,7]])" to "[[1 2 0][0 0 1]]", "rref([[0,0]])" to "[[0 0]]",
            "rowSwap(#C,1,2)" to "[[4 5 6][1 2 3]]", "row+(#A,1,2)" to "[[1 2][4 6]]", "✱row(3,#A,2)" to "[[1 2][9 12]]", "✱row+(-3,#A,1,2)" to "[[1 2][0 -2]]", "2✱row(3,#A,1)" to "[[6 12][6 8]]",
            "abs(-#A)" to "[[1 2][3 4]]", "round([[1.26,-2.34]],1)" to "[[1.3 -2.3]]", "iPart([[2.5,-2.5]])" to "[[2 -2]]", "fPart([[2.5,-2.5]])" to "[[0.5 -0.5]]", "int([[2.5,-2.5]])" to "[[2 -3]]",
            "Σ(det([[X,1][1,X]]),X,1,3)" to "11", "seq(det([[X,0][0,2]]),X,1,3)" to "{2 4 6}", "{det(#A),#A(1,1)}" to "{-2 1}", "[[det(#A),2]]" to "[[-2 2]]",
            "[[1/3,2/3][1,2]]" to "[[0.3333333333 0.6666666667][1 2]]", "det(#A" to "-2"
        )
        fun shown(entry: String) = when (val outcome = calculate(named(entry))) {
            is HomeOutcome.Succeeded -> outcome.result.display
            is HomeOutcome.Failed -> outcome.failure.toString()
        }
        assertEquals(expected, expected.mapValues { (entry, _) -> shown(entry) })
        // rand times M is still what the text rand M means.
        CalculatorVariableMemory.set(CalculatorVariable.M, BigDecimal.ZERO)
        assertEquals("0", shown("randM(5)"))
        assertEquals("randM(2*row(", CalculatorTokens.readable("randⓂ(2✱row("))
    }

    @Test
    fun matrixErrorsNameTheReasonAndPlaceOfTheReferenceFrames() {
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(2, 2, "1", "2", "3", "4"))
        CalculatorMatrixMemory.set(CalculatorMatrixName.B, matrix(2, 3, "1", "2", "3", "4", "5", "6"))
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal.ONE))))
        CalculatorListMemory.set(CalculatorListName.L2, CalculatorListValue(emptyList()))
        fun failures(error: CalculatorError, vararg entries: String) = entries.forEach { entry ->
            val outcome = calculate(named(entry))
            assertEquals(error, assertIs<HomeOutcome.Failed>(outcome, "$entry: $outcome").failure.error, entry)
        }
        failures(
            CalculatorError.DATA_TYPE, "#A/2", "2/#A", "#A+1", "1-#A", "#A>#B", "2^#A", "#A^#A", "i#A", "#Aand1", "not(#A)", "sin(#A)", "#A!", "#A°", "det(5)", "5ᵀ",
            "cumSum(5)", "dim(5)", "ref(5)", "augment(#A,L1)", "augment(#A,1)", "identity(#A)", "rowSwap(#A,#A,1)", "✱row(#A,#A,1)", "round(#A,#A)", "max(#A,1)", "nDeriv(#A,X,1)",
            "Matr►list(5,L1)", "Matr►list(#A,i,L1)", "List►matr(5,#A)", "List►matr({i},#A)", "Fill(#A,#A)", "#A=1", "5->dim(#A)", "#A->dim(#A)", "L1->dim(L1)", "#A->dim(L1)", "piecewise(1,#A)", "#Aℂ1"
        )
        failures(CalculatorError.DOMAIN, "#A^-2", "#A^.5", "#A^256")
        failures(CalculatorError.DIMENSION_MISMATCH, "#A+#B", "#B#A", "#B*#B", "augment(#A,[[1]])", "#A=#B")
        failures(
            CalculatorError.INVALID_DIMENSION, "#B^2", "#B^-1", "det(#B)", "ref(#Bᵀ)", "rref(#Bᵀ)", "rowSwap(#A,1,3)", "row+(#A,0,1)", "✱row(2,#A,1.5)", "✱row+(2,#A,1,3)",
            "identity(0)", "identity(2.5)", "identity(100)", "randⓂ(0,2)", "#A(#B)", "Matr►list(#A,3,L1)", "List►matr(L2,#A)", "{2}->dim(#A)", "{100,1}->dim(#A)", "{1,2,3}->dim(#A)", "{1.5,1}->dim(#A)"
        )
        failures(CalculatorError.MEMORY, "identity(21)", "randⓂ(21,20)", "{21,20}->dim(#A)", "augment(identity(20),identity(20))")
        failures(CalculatorError.SINGULAR_MATRIX, "[[0]]^-1", "[[1,2][2,4]]^-1", "[[1/3,2/3][1,2]]^-1")
        failures(CalculatorError.UNDEFINED, "#E+1", "Fill(7,#C)", "det(#E)", "Matr►list(#E,L1)")
        failures(CalculatorError.ARGUMENT, "rowSwap(#A,1)", "det(#A,#A)", "randⓂ(2)", "augment(#A)", "identity(1,2)", "✱row(#A,1)", "Matr►list(#A)", "Matr►list(#A,1)", "List►matr(L1,L1)", "round(#A,1,2)")
        failures(
            CalculatorError.SYNTAX, "(#A+#A)(1,2)", "Fill(7,[[1,2]])", "Fill(7,#B)+1", "1+Fill(7,#B)", "Fill(7,#A+1)", "Matr►list(#A,L1,2)", "Matr►list(#A,L1)+1", "2Matr►list(#A,L1)", "List►matr(L1,#A,#B)",
            "identity()", "Matr►list(#A,,L1)", "ᵀ", "#A+", "Fill(7,#A)->#B", "List►matr(L1,#A)->#B", "det(Fill(1,#A))"
        )
        failures(CalculatorError.UNSUPPORTED_LIST, "Σ(dim(#A),X,1,2)")
        listOf(
            Triple("#A+#B", CalculatorError.DIMENSION_MISMATCH, 3), Triple("1+#B^-1", CalculatorError.INVALID_DIMENSION, 6), Triple("det(5)", CalculatorError.DATA_TYPE, 5),
            Triple("5ᵀ", CalculatorError.DATA_TYPE, 1), Triple("Fill(7,#C)", CalculatorError.UNDEFINED, 7), Triple("1+Fill(7,#A)", CalculatorError.SYNTAX, 2),
            Triple("Fill(1/0,#A)", CalculatorError.DIVISION_BY_ZERO, 8), Triple("Matr►list(#A+#B,L1)", CalculatorError.DIMENSION_MISMATCH, 13),
            Triple("Matr►list(#A,L1,2)", CalculatorError.SYNTAX, 15), Triple("{21,20}->dim(#A)", CalculatorError.MEMORY, 9)
        ).forEach { (entry, error, position) -> assertFails(named(entry), error, position) }
        assertEquals("SINGULAR MATRIX" to "DIMENSION MISMATCH", CalculatorError.SINGULAR_MATRIX.tiType to CalculatorError.DIMENSION_MISMATCH.tiType)
    }

    @Test
    fun matrixEliminationKeepsItsDigitsAndHasOneRuleForSingular() {
        fun value(entry: String) = assertIs<HomeOutcome.Succeeded>(calculate(named(entry)), entry).result.value
        fun number(entry: String) = (value(entry) as CalculatorScalarValue).real.stripTrailingZeros().toPlainString()
        // A rest of 10⁻¹² of its operands is rounding and ten times more is a number.
        assertEquals("0.00000000001", number("det([[1,1][1,1.00000000001]])"))
        assertEquals("0", number("det([[1,1][1,1.000000000001]])"))
        assertEquals("0", number("det([[1/3,2/3][1,2]])"))
        // Small numbers alone make nothing singular.
        assertEquals("1000000000000", number("det([[1EE-12,0][0,1]]^-1)"))
        // Pivoting: without it the 1 below would be lost in 10²⁰.
        assertEquals(matrix(2, 3, "1", "0", "1", "0", "1", "1"), (value("round(rref([[1EE-20,1,1][1,1,2]]),9)") as CalculatorMatrixValue).let { result ->
            CalculatorMatrixValue(2, 3, result.cells.map { BigDecimal(it.stripTrailingZeros().toPlainString()) })
        })

        val hilbert = CalculatorMatrixValue(5, 5, (1..5).flatMap { row -> (0..4).map { BigDecimal.ONE.divide(BigDecimal(row + it), MathContext(34)) } })
        val large = CalculatorMatrixValue(20, 20, List(400) { BigDecimal(if (it % 21 == 0) 21 else 1) })
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, hilbert)
        CalculatorMatrixMemory.set(CalculatorMatrixName.B, large)
        assertEquals("1", number("round(det(#A)*266716800000,9)"))
        val display = assertIs<HomeOutcome.Succeeded>(calculate(named("#A^-1*#A"))).result.display
        assertEquals("[[1 0 0 0 0][0 1 0 0 0][0 0 1 0 0][0 0 0 1 0][0 0 0 0 1]]", display)
        // 21 on the diagonal and 1 elsewhere: the determinant is 40·20¹⁹.
        assertEquals(BigDecimal(40).multiply(BigDecimal(20).pow(19)).toPlainString(), number("det(#B)"))
        assertEquals("1", number("#B^-1*#B=identity(20)"))
        // Both ways to solve a system agree.
        assertEquals(
            "1", number("round(rref(augment([[2,1][1,3]],[[1/3][1/7]])),9)=round(augment(identity(2),[[2,1][1,3]]^-1[[1/3][1/7]]),9)")
        )
    }

    @Test
    fun matrixCommandsStoreAllOfTheirTargetsOrNone() {
        fun stored(name: CalculatorMatrixName) = CalculatorMatrixMemory.value(name)
        fun list(name: CalculatorListName) = CalculatorListMemory.value(name).values.joinToString(" ") { it.real.toPlainString() }
        val original = matrix(2, 3, "1", "2", "3", "4", "5", "6")
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, original)
        listOf(CalculatorListName.L1, CalculatorListName.L2, CalculatorListName.L3, CalculatorListName.L4).forEach {
            CalculatorListMemory.set(it, CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal.TEN))))
        }
        assertEquals("0.25", submitRaw("1/4"))
        assertEquals("Done", submitRaw(named("Matr►list(#A,L1,L2)")))
        assertEquals("1 4" to "2 5", list(CalculatorListName.L1) to list(CalculatorListName.L2))
        assertEquals("Done", submitRaw(named("Matr►list(#Aᵀ,L1,L2,L3)")))
        assertEquals(listOf("1 2 3", "4 5 6", "10"), listOf(CalculatorListName.L1, CalculatorListName.L2, CalculatorListName.L3).map(::list))
        assertEquals("Done", submitRaw(named("Matr►list(#A,3,L4")))
        assertEquals("3 6", list(CalculatorListName.L4))
        assertEquals("Done", submitRaw(named("List►matr(L1,L4,{9},#B)")))
        assertEquals(matrix(3, 3, "1", "3", "9", "2", "6", "0", "3", "0", "0"), stored(CalculatorMatrixName.B))
        assertEquals("Done", submitRaw(named("Fill(1/4,#B)")))
        assertEquals(List(9) { BigDecimal("0.25") }, stored(CalculatorMatrixName.B)!!.cells)
        // Done is no answer and is not pasted.
        assertEquals("0.25", submitRaw("Ans"))
        assertTrue(CalculatorDisplayMemory.isDone(CalculatorDisplayMemory.historyLineFromNewest(3)!!))

        assertEquals("{3 2}", submitRaw(named("{3,2}->dim(#A)")))
        assertEquals(matrix(3, 2, "1", "2", "4", "5", "0", "0"), stored(CalculatorMatrixName.A))
        assertEquals("{1 2}", submitRaw(named("{1,2}->dim(#D")))
        assertEquals(matrix(1, 2, "0", "0"), stored(CalculatorMatrixName.D))
        assertEquals("[[2 4][8 10][0 0]]", submitRaw(named("2#A->#C")))
        assertEquals("[[3 6][12 15][0 0]]", submitRaw(named("Ans+#A")))
        assertEquals("[[3 12 0][6 15 0]]", submitRaw("Ansᵀ"))

        val matrices = CalculatorMatrixMemory.all()
        val lists = CalculatorListName.entries.map(CalculatorListMemory::value)
        val random = CalculatorRandomMemory.state
        listOf(
            "Matr►list(#A,L1,@NONE+1)", "Matr►list(randⓂ(2,2),L1,2)", "List►matr(seq(rand,X,1,2),5,#A)", "Fill(rand,#E)", "{rand,2}->dim(#A)",
            "randⓂ(2,2)+randⓂ(3,3)->#A", "det(randⓂ(2,3))", "randⓂ(2,2)->#A+1", "Fill(randⓂ(2,2),#A)"
        ).forEach { entry ->
            assertIs<HomeOutcome.Failed>(calculate(named(entry)), entry)
            CalculatorDisplayMemory.appendRecalledHistory(named(entry))
            assertTrue(CalculatorDisplayMemory.submit() != null, entry)
            CalculatorDisplayMemory.quitFailedEntry()
        }
        assertEquals(Triple(matrices, lists, random), Triple(CalculatorMatrixMemory.all(), CalculatorListName.entries.map(CalculatorListMemory::value), CalculatorRandomMemory.state))
        assertEquals("[[3 12 0][6 15 0]]", submitRaw("Ans"))
    }

    @Test
    fun randomMatricesRepeatFromTheirSeedAndCommitOnlyOnSuccess() {
        submitRaw("7->rand")
        val seeded = CalculatorRandomMemory.state
        val first = submitRaw("randⓂ(20,20)")
        val after = CalculatorRandomMemory.state
        submitRaw("7->rand")
        assertEquals(seeded, CalculatorRandomMemory.state)
        assertEquals(first to after, submitRaw("randⓂ(20,20)") to CalculatorRandomMemory.state)
        val cells = randomList("randⓂ(20,20)")
        assertEquals((-9L..9L).toList(), cells.map { it.longValueExact() }.distinct().sorted())
    }

    @Test
    fun largeMatrixWorkIsCountedStoppedAndKeptFromTheGameThread() {
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(2, 2, "1", "2", "3", "4"))
        CalculatorMatrixMemory.set(CalculatorMatrixName.B, CalculatorMatrixValue(20, 20, List(400) { BigDecimal(it % 7 - 3).movePointLeft(3) }))
        fun takesLong(entry: String) = HomeCalculation(named(entry), CalculatorDisplayMemory.snapshot()).mayTakeLong
        assertEquals(listOf(false, false, true, true, true), listOf("#A^255", "det(#A)", "#B^255", "#B", "identity(20)^255").map(::takesLong))
        YEqualsMemory.setEquation(0, named("det(#B)"))
        assertTrue(takesLong("Y₁+1"))

        val limited = HomeCalculation(named("#B^255->#A"), CalculatorDisplayMemory.snapshot()).run(CalculationWork(CalculationWork.FIELD_STEPS))
        assertEquals(CalculatorError.WORK_LIMIT, assertIs<HomeOutcome.Failed>(limited).failure.error)
        val work = CalculationWork(CalculationWork.HOME_STEPS)
        val stopper = Thread { Thread.sleep(150); work.stop() }.also(Thread::start)
        val stopped = HomeCalculation(named("Σ(det(#B^255+identity(20)),X,1,9999)->C"), CalculatorDisplayMemory.snapshot()).run(work)
        stopper.join()
        assertEquals(CalculatorError.BREAK, assertIs<HomeOutcome.Failed>(stopped).failure.error)
        assertEquals(matrix(2, 2, "1", "2", "3", "4"), CalculatorMatrixMemory.value(CalculatorMatrixName.A))
    }

    @Test
    fun matrixFunctionsReachEveryScalarEditorThroughMenuCatalogAndTyping() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun menu(vararg keys: CalculatorKey) = press(CalculatorKey.SECOND, CalculatorKey.RECIPROCAL, *keys)
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(2, 2, "1", "2", "3", "4"))
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        val expected = listOf(
            "det(", "ᵀ", "dim(", "Fill(", "identity(", "randM(", "augment(", "Matr►list(", "List►matr(", "cumSum(", "ref(", "rref(", "rowSwap(", "row+(", "*row(", "*row+("
        )
        menu(CalculatorKey.RIGHT)
        val items = checkNotNull(state.compactMenu).selectedTab.items
        assertEquals(expected, items.map { it.label })
        assertTrue(items.all { it.available })
        press(CalculatorKey.CLEAR)
        // The same names and texts in CATALOG, where each entry says how it is used.
        items.forEach { item ->
            val text = assertIs<CompactMenuAction.InsertToken>(item.action).token
            val entry = CalculatorCatalog.entries.single { it.action == CatalogAction.Paste(text) }
            assertEquals(item.label to item.action.let { (it as CompactMenuAction.InsertToken).need }, entry.name to entry.need)
            assertEquals(item.label, CalculatorTokens.readable(text))
        }

        // Typed after a value, ᵀ and the row functions stay one unit for the cursor and Backspace.
        menu(CalculatorKey.DIGIT_1); menu(CalculatorKey.RIGHT, CalculatorKey.DIGIT_2)
        assertEquals(named("#Aᵀ"), CalculatorDisplayMemory.current())
        assertEquals("[[1 3][2 4]]", submitEntry())
        menu(CalculatorKey.RIGHT, CalculatorKey.DIGIT_2)
        assertEquals("[[1 2][3 4]]", submitEntry())
        assertEquals("Ansᵀ", CalculatorDisplayMemory.allSubmitted().last().input)
        CalculatorDisplayMemory.appendRecalledHistory("✱row+(")
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("", CalculatorDisplayMemory.current())

        press(CalculatorKey.Y_EQUALS); menu(CalculatorKey.RIGHT, CalculatorKey.DIGIT_1); menu(CalculatorKey.DIGIT_1)
        press(CalculatorKey.CLOSE_PARENTHESIS, CalculatorKey.MULTIPLY, CalculatorKey.DIGIT_3)
        assertEquals(named("det(#A)*3"), YEqualsMemory.equation(0))
        assertEquals(-6.0, CalculatorDisplayMemory.evaluateForGraph("Y₁", 1.0))
        val before = YEqualsMemory.equation(0)
        menu(CalculatorKey.RIGHT, CalculatorKey.DIGIT_8)
        assertEquals(true, state.compactMenu?.let { it.refuses(it.selectedItem) })
        assertEquals(before, YEqualsMemory.equation(0))
        press(CalculatorKey.CLEAR)

        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(emptyList()))
        press(CalculatorKey.STAT, CalculatorKey.DIGIT_1)
        menu(CalculatorKey.RIGHT, CalculatorKey.DIGIT_1); menu(CalculatorKey.DIGIT_1); press(CalculatorKey.ENTER)
        assertEquals("-2", CalculatorListMemory.value(CalculatorListName.L1).values.single().real.toPlainString())
        menu(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_1)
        press(CalculatorKey.DOWN)
        press(CalculatorKey.DOWN)
        assertEquals(MatrixEditorPart.CELL, state.matrixEditor?.part)
        menu(CalculatorKey.RIGHT, CalculatorKey.DIGIT_1); menu(CalculatorKey.DIGIT_1); press(CalculatorKey.ENTER)
        assertEquals(matrix(2, 2, "-2", "2", "3", "4"), CalculatorMatrixMemory.value(CalculatorMatrixName.A))
    }

    @Test
    fun matrixStoresAreAtomicAndKeepEveryDigit() {
        fun stored(name: CalculatorMatrixName) = CalculatorMatrixMemory.value(name)
        assertEquals("[[1 2][3 4]]", submitRaw(named("[[1,2][3,4]]->#B")))
        assertEquals("[[1 2][3 4]]", submitRaw(named("Ans->#C")))
        assertEquals("[[1 2][3 4]]", submitRaw(named("#C->#D")))
        val original = matrix(2, 2, "1", "2", "3", "4")
        assertEquals(listOf(original, original, original), "BCD".map { stored(CalculatorMatrixName.valueOf(it.toString())) })
        assertEquals("2.333333333", submitRaw(named("7/3->#B(1,2)")))
        assertTrue(stored(CalculatorMatrixName.B)!![1, 2].precision() > 20)
        assertEquals("7", submitRaw(named("#B(1,2)*3")))
        assertEquals(original, stored(CalculatorMatrixName.C))
        assertEquals("5", submitRaw(named("5->#B(1,#B(1,1)")))
        assertEquals(BigDecimal("5"), stored(CalculatorMatrixName.B)!![1, 1])

        val before = CalculatorMatrixMemory.all()
        val random = CalculatorRandomMemory.state
        listOf(
            Triple("5->#D(3,1)", CalculatorError.INVALID_DIMENSION, 8), Triple("rand->#D(0,1)", CalculatorError.INVALID_DIMENSION, 11),
            Triple("rand->#D(1,1,1)", CalculatorError.ARGUMENT, 13), Triple("5->#E(1,1)", CalculatorError.UNDEFINED, 3),
            Triple("{1,2}->#A", CalculatorError.DATA_TYPE, 7), Triple("5->#A", CalculatorError.DATA_TYPE, 3),
            Triple("#D->C", CalculatorError.DATA_TYPE, 3), Triple("#D->L₁", CalculatorError.SYNTAX, 3),
            Triple("#D->L1", CalculatorError.DATA_TYPE, 3), Triple("i->#D(1,1)", CalculatorError.DATA_TYPE, 3),
            Triple("#D->#D(1,1)", CalculatorError.DATA_TYPE, 3), Triple("[[1,2][3]]->#D", CalculatorError.INVALID_DIMENSION, 8),
            Triple("5->#D+1", CalculatorError.SYNTAX, 3), Triple("1/0->#D(1,1)", CalculatorError.DIVISION_BY_ZERO, 3),
            Triple("#D->rand", CalculatorError.DATA_TYPE, 3), Triple("5->Ans(1,1)", CalculatorError.SYNTAX, 3)
        ).forEach { (entry, error, position) ->
            assertFails(named(entry), error, position)
            CalculatorDisplayMemory.appendRecalledHistory(named(entry))
            assertEquals(error, CalculatorDisplayMemory.submit()?.error, entry)
            CalculatorDisplayMemory.quitFailedEntry()
        }
        assertEquals(before, CalculatorMatrixMemory.all())
        assertEquals(random, CalculatorRandomMemory.state)

        // The value draws first, then its position, and one success commits both.
        submitRaw("0->rand")
        submitRaw(named("rand->#D(randInt(1,2),1)"))
        val afterStore = CalculatorRandomMemory.state
        submitRaw("0->rand")
        submitRaw("rand+randInt(1,2)")
        assertEquals(CalculatorRandomMemory.state, afterStore)
    }

    @Test
    fun matrixSizesAreCheckedAndResizingKeepsCellsByRowAndColumn() {
        mapOf(
            (1 to 1) to null, (99 to 4) to null, (20 to 20) to null, (4 to 99) to null,
            (0 to 1) to CalculatorError.INVALID_DIMENSION, (100 to 1) to CalculatorError.INVALID_DIMENSION,
            (Int.MAX_VALUE to Int.MAX_VALUE) to CalculatorError.INVALID_DIMENSION,
            (21 to 20) to CalculatorError.MEMORY, (99 to 99) to CalculatorError.MEMORY
        ).forEach { (size, error) -> assertEquals(error, CalculatorMatrixValue.sizeError(size.first, size.second), "$size") }
        val small = matrix(2, 2, "1", "2", "3", "4")
        assertEquals(matrix(3, 3, "1", "2", "0", "3", "4", "0", "0", "0", "0"), small.resized(3, 3))
        assertEquals(matrix(1, 2, "1", "2"), small.resized(3, 3).resized(1, 2))

        // A value never shares its cells with the list it was made from, or with a changed copy.
        val cells = mutableListOf(BigDecimal.ONE, BigDecimal.TEN)
        val value = CalculatorMatrixValue(1, 2, cells)
        cells[0] = BigDecimal.ZERO
        assertEquals(matrix(1, 2, "1", "10"), value)
        assertEquals(matrix(1, 2, "1", "7"), value.with(1, 2, BigDecimal("7")))
        assertEquals(matrix(1, 2, "1", "10"), value)

        // A name that stands for a long row cannot make a literal larger than a matrix may be.
        val row = "[" + List(100) { "1" }.joinToString(",") + "]"
        assertFails("[$row]", CalculatorError.INVALID_DIMENSION, 201)
        val fits = "[" + List(20) { "1" }.joinToString(",") + "]"
        assertEquals(400, (assertIs<HomeOutcome.Succeeded>(calculate("[${fits.repeat(20)}]")).result.value as CalculatorMatrixValue).cells.size)
        assertFails("[${fits.repeat(21)}]", CalculatorError.MEMORY, 1 + 41 * 20 + 2)
    }

    @Test
    fun matrixAnsIsTypedAndSurvivesARestartWithoutChangingOldHistory() {
        val displayFile = TEST_CONFIG.resolve("mi84_calc_display_memory.txt")
        assertEquals("0.25", submitRaw("1/4"))
        assertEquals("[[0.3333333333 2]]", submitRaw("[[1/3,2]]"))
        assertFails("Ans+1", CalculatorError.DATA_TYPE, 5)
        assertEquals("[[0 0]]", submitRaw("Ans-Ans"))
        assertEquals("[[0.3333333333 2]]", submitRaw("[[1/3,2]]"))
        assertCalculates("Ans(1,1)*3-1", 0.0, 1e-30)

        val saved = Files.readAllLines(displayFile, StandardCharsets.UTF_8)
        assertEquals("entry\t[[1/3,2]]\t[[0.3333333333 2]]\t\t", saved[3])
        assertTrue(saved.last().startsWith("matrix\t1\t2\t0.33333333333333333"))
        fun reload(lines: List<String>) {
            Files.write(displayFile, lines, StandardCharsets.UTF_8)
            resetDisplayMemory()
            invokePrivateNoArg(CalculatorDisplayMemory, "load")
        }
        reload(saved)
        assertCalculates("Ans(1,1)*3-1", 0.0, 1e-30)
        assertEquals("[[0.3333333333 2]]", submitRaw(named("Ans->#A")))

        // An older version drops the line, and a damaged one is not used: Ans is the scalar before it.
        listOf(saved.dropLast(1), saved.dropLast(1) + "matrix\t2\t2\t1\t2", saved.dropLast(1) + "matrix\t1\t1\t1E999999999")
            .forEach { lines ->
                reload(lines)
                assertEquals("0.5", submitRaw("Ans*2"), lines.last())
            }

        // The next scalar answer replaces it, and the file has its old form again.
        reload(saved)
        assertEquals("2", submitRaw("Ans(1,2)"))
        assertEquals("3", submitRaw("Ans+1"))
        assertFalse(Files.readAllLines(displayFile).any { it.startsWith("matrix") })
        submitRaw("[[1,2]]")
        assertEquals("ERROR: DIVIDE BY 0", submitRaw("1/0"))
        assertEquals("2", submitRaw("Ans(1,2)"))
    }

    // The same for lists, with at most one added line for either.
    @Test
    fun listAnsIsTypedAndSurvivesARestartWithoutChangingOldHistory() {
        val displayFile = TEST_CONFIG.resolve("mi84_calc_display_memory.txt")
        fun reload(lines: List<String>) {
            Files.write(displayFile, lines, StandardCharsets.UTF_8)
            resetDisplayMemory()
            invokePrivateNoArg(CalculatorDisplayMemory, "load")
        }
        assertEquals("0.25", submitRaw("1/4"))
        submitRaw("[[1,2]]")
        assertEquals("{0.3333333333 2}", submitRaw("{1/3,2}"))
        val saved = Files.readAllLines(displayFile, StandardCharsets.UTF_8)
        assertEquals("entry\t{1/3,2}\t{0.3333333333 2}\t\t", saved[4])
        assertTrue(saved.last().startsWith("list\t2\t0.33333333333333333"))
        assertEquals(1, saved.count { !it.startsWith("entry\t") && !it.startsWith("current\t") && !it.startsWith("x\t") })

        reload(saved)
        assertCalculates("Ans(1)*3-1", 0.0, 1e-30)
        assertEquals("{1.333333333 3}", submitRaw("Ans+1"))
        assertEquals("{1.777777778 9}", submitRaw("Ans^2"))
        // Every other list form of Ans: an element, an argument, a copy to a list and the key that starts with Ans.
        assertEquals("9", submitRaw("Ans(2)"))
        submitRaw("{4,1}")
        assertEquals("5", submitRaw("sum(Ans)"))
        submitRaw("{4,1}")
        assertEquals("{4 1}", submitRaw("Ans->L1"))
        CalculatorDisplayMemory.appendOperator('*')
        CalculatorDisplayMemory.appendDigit('2')
        assertEquals("{8 2}", submitEntry())
        // Stores answer their value, so that is Ans; a failure and Done leave it.
        assertEquals("{8 2}", submitRaw("Ans->L1"))
        assertEquals("Done", submitRaw("SortA(L1)"))
        assertEquals("ERROR: INVALID DIMENSION", submitRaw("Ans(3)"))
        assertEquals("Done", submitRaw(named("List►matr(L1,#A)")))
        assertEquals("{9 3}", submitRaw("Ans+1"))
        assertEquals("7", submitRaw("7->L1(1)"))
        assertEquals("8", submitRaw("Ans+1"))
        assertEquals("{7 8}", submitRaw("L1"))
        CalculatorListMemory.clear(CalculatorListName.L1)

        // Empty, complex and full lists survive too.
        selectRectangularComplexMode()
        listOf("{}" to "{}", "{1,2-3i}" to "{1 2-3i}", "seq(1/3,X,1,999)" to null).forEach { (entry, shown) ->
            val result = submitRaw(entry)
            if (shown != null) assertEquals(shown, result)
            reload(Files.readAllLines(displayFile))
            assertEquals(result, submitRaw("Ans"))
        }

        // An older version drops the line, and a damaged one is not used: Ans is the scalar before it.
        val old = saved.dropLast(1)
        listOf(
            old, old + "list\t3\t1\t2", old + "list\t1\t1\t2", old + "list\t2\t1\tx", old + "list\t1000\t1", old + "list\t-1", old + "list\t",
            old + ("list\t1000" + "\t1".repeat(1000))
        ).forEach { lines ->
            reload(lines)
            assertEquals("0.5", submitRaw("Ans*2"), lines.last().take(20))
        }
        // The next number replaces it, and the file has its old form again.
        reload(saved)
        submitRaw("Ans(2)")
        assertFalse(Files.readAllLines(displayFile).any { it.startsWith("list") || it.startsWith("matrix") })
    }

    @Test
    fun matrixFileKeepsDamagedLinesAndLaterVersions() {
        val file = TEST_CONFIG.resolve("mi84_calc_matrices.txt")
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("12"))
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal.TEN))))
        val others = Files.list(TEST_CONFIG).use { paths -> paths.toList() }.associateWith { Files.readString(it) }
        val third = BigDecimal.ONE.divide(BigDecimal(3), MathContext.DECIMAL128)
        CalculatorMatrixMemory.set(CalculatorMatrixName.J, CalculatorMatrixValue(1, 2, listOf(third, BigDecimal("-1E+20"))))
        assertEquals(listOf("matrices\t1", "J\t1\t2\t$third\t-100000000000000000000"), Files.readAllLines(file))
        reloadMatrices()
        assertEquals(third, CalculatorMatrixMemory.value(CalculatorMatrixName.J)!![1, 1])

        // Missing file: nothing is defined. Damaged lines: only those matrices are, and nothing is lost.
        Files.delete(file)
        reloadMatrices()
        assertEquals(emptyMap(), CalculatorMatrixMemory.all())
        val damaged = listOf("B\t2\t2\t1\t2\t3", "C\t99\t99\t1", "D\t1\t1\t1E999999999", "Z\t1\t1\t1", "E\t-1\t-1\t1", "F")
        reloadMatrices(listOf("matrices\t1", "A\t1\t1\t5") + damaged)
        assertEquals(mapOf(CalculatorMatrixName.A to matrix(1, 1, "5")), CalculatorMatrixMemory.all())
        CalculatorMatrixMemory.set(CalculatorMatrixName.B, matrix(1, 1, "6"))
        assertEquals(listOf("matrices\t1", "A\t1\t1\t5", "B\t1\t1\t6") + damaged.drop(1), Files.readAllLines(file))

        val later = listOf("matrices\t2", "A\tanother format")
        reloadMatrices(later)
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(1, 1, "7"))
        assertCalculates(named("#A(1,1)"), 7.0)
        assertEquals(later, Files.readAllLines(file))
        others.forEach { (path, text) -> assertEquals(text, Files.readString(path), "$path") }
    }

    @Test
    fun runningCalculationsAndGraphsReadOneMatrixState() {
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(1, 2, "2", "3"))
        val calculation = HomeCalculation(named("#A(1,1)+#A(1,2)"), CalculatorDisplayMemory.snapshot())
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(1, 1, "50"))
        assertEquals("5", assertIs<HomeOutcome.Succeeded>(calculation.run()).result.display)

        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(1, 2, "2", "3"))
        YEqualsMemory.setEquation(0, named("#A(1,2)X"))
        assertEquals(12.0, CalculatorDisplayMemory.evaluateForGraph("Y₁", 4.0))
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(1, 2, "2", "5"))
        assertEquals(20.0, CalculatorDisplayMemory.evaluateForGraph("Y₁", 4.0))
        listOf("#A", "[[1,2]]", "#A(1,3)", "#B(1,1)").forEach {
            assertEquals(null, CalculatorDisplayMemory.evaluateForGraph(named(it), 1.0), it)
        }
    }

    @Test
    fun matrixMenuPastesNamesOpensTheEditorAndReturnsToItsOrigin() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun menu() = press(CalculatorKey.SECOND, CalculatorKey.RECIPROCAL)
        CalculatorMatrixMemory.set(CalculatorMatrixName.B, matrix(2, 3, "1", "2", "3", "4", "5", "6"))
        press(CalculatorKey.SECOND, CalculatorKey.MODE)

        menu()
        val menuState = checkNotNull(state.compactMenu)
        assertEquals(listOf("NAMES", "MATH", "EDIT"), menuState.currentDefinition.tabs.map { it.label })
        assertEquals(listOf("[A]", "[B]  2×3", "[C]"), menuState.selectedTab.items.take(3).map { it.label })
        assertEquals("1234567890", menuState.selectedTab.items.joinToString("") { it.hotkey })
        press(CalculatorKey.RIGHT)
        assertEquals("det(" to "*row+(", menuState.selectedTab.items.let { it.first().label to it.last().label })
        assertEquals("1234567890ABCDEF", menuState.selectedTab.items.joinToString("") { it.hotkey })
        press(CalculatorKey.DIGIT_1); menu(); press(CalculatorKey.DIGIT_2, CalculatorKey.CLEAR)
        menu(); press(CalculatorKey.DIGIT_2)
        press(CalculatorKey.OPEN_PARENTHESIS, CalculatorKey.DIGIT_2, CalculatorKey.COMMA, CalculatorKey.DIGIT_3, CalculatorKey.ENTER)
        assertEquals("6", CalculatorDisplayMemory.allSubmitted().last().result)

        // A name is one unit for the cursor, Backspace and overwriting.
        CalculatorDisplayMemory.appendRecalledHistory(named("#B+1"))
        press(CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.LEFT)
        menu(); press(CalculatorKey.DIGIT_3)
        assertEquals(named("#C+1"), CalculatorDisplayMemory.current())
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("+1", CalculatorDisplayMemory.current())
        press(CalculatorKey.CLEAR)

        // Bracket keys and characters.
        press(CalculatorKey.SECOND, CalculatorKey.MULTIPLY)
        val typed = CalculatorKeyboardAdapter.translateCharacter('[', ModifierLayer.NORMAL)
        controller.dispatchCommand(assertIs<CalculatorKeyboardAction.ExecuteCommand>(typed).command)
        press(CalculatorKey.DIGIT_1, CalculatorKey.COMMA, CalculatorKey.NEGATIVE, CalculatorKey.DIGIT_2)
        repeat(2) { press(CalculatorKey.SECOND, CalculatorKey.SUBTRACT) }
        assertEquals("[[1,-2]]", CalculatorDisplayMemory.current())
        assertEquals(null, CalculatorKeyboardAdapter.translateCharacter(']', ModifierLayer.ALPHA))
        press(CalculatorKey.STORE); menu(); press(CalculatorKey.DIGIT_0, CalculatorKey.ENTER)
        assertEquals(matrix(1, 2, "1", "-2"), CalculatorMatrixMemory.value(CalculatorMatrixName.J))

        // Every scalar editor takes an element from the menu and keeps its text when a whole matrix is refused.
        press(CalculatorKey.Y_EQUALS); menu(); press(CalculatorKey.DIGIT_2)
        assertEquals(CalculatorView.Y_EQUALS to named("#B"), state.view to YEqualsMemory.equation(0))
        press(CalculatorKey.CLEAR)
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(emptyList()))
        press(CalculatorKey.STAT, CalculatorKey.DIGIT_1)
        menu(); press(CalculatorKey.DIGIT_2, CalculatorKey.ENTER)
        assertEquals(named("#B") to 0, state.listEditor?.entry to CalculatorListMemory.value(CalculatorListName.L1).dimension)
        press(CalculatorKey.CLEAR); menu(); press(CalculatorKey.DIGIT_2, CalculatorKey.OPEN_PARENTHESIS, CalculatorKey.DIGIT_2, CalculatorKey.COMMA)
        press(CalculatorKey.DIGIT_2, CalculatorKey.CLOSE_PARENTHESIS, CalculatorKey.ENTER)
        assertEquals("5", CalculatorListMemory.value(CalculatorListName.L1).values.single().real.toPlainString())

        // Clear goes back to the origin; EDIT opens from anywhere.
        menu(); press(CalculatorKey.CLEAR)
        assertEquals(CalculatorView.LIST_EDITOR, state.view)
        menu(); press(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_2)
        assertEquals(CalculatorView.MATRIX_EDITOR to CalculatorMatrixName.B, state.view to state.matrixEditor?.name)
        val narration = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Entry, state.view, ModifierLayer.NORMAL, alphaLocked = false,
            frame = null, bindings = CalculatorBindingLabels(), matrixEditor = state.matrixEditor
        )
        assertEquals("MI-84 Calculator, Matrix B, 2 by 3, rows 2", narration.title)
    }

    @Test
    fun recallCopiesAMatrixAsATypedLiteralToHomeOnly() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun recall(digit: CalculatorKey) = press(CalculatorKey.SECOND, CalculatorKey.STORE, CalculatorKey.SECOND, CalculatorKey.RECIPROCAL, digit)
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(2, 2, "1", "-2.5", "0.0001", "4"))
        CalculatorMatrixMemory.set(CalculatorMatrixName.C, CalculatorMatrixValue(9, 12, List(108) { BigDecimal.ONE }))
        press(CalculatorKey.SECOND, CalculatorKey.MODE)

        recall(CalculatorKey.DIGIT_1)
        assertEquals("[A]", state.recall?.source?.label)
        press(CalculatorKey.ENTER)
        assertEquals("[[1,-2.5][1EE-4,4]]", CalculatorDisplayMemory.current())
        assertEquals("[[1 -2.5][1E-4 4]]", submitEntry())
        recall(CalculatorKey.DIGIT_2)
        assertEquals("[B] is not defined.", state.recall?.refusal)
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        recall(CalculatorKey.DIGIT_3)
        press(CalculatorKey.ENTER)
        assertTrue("Too long" in state.recall?.refusal.orEmpty())
        assertEquals("", CalculatorDisplayMemory.current())
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR, CalculatorKey.Y_EQUALS)
        recall(CalculatorKey.DIGIT_1)
        assertEquals("Y= and WINDOW take real values only.", state.recall?.refusal)
        press(CalculatorKey.ENTER)
        assertEquals("", YEqualsMemory.equation(0))
    }

    @Test
    fun matrixEditorResizesEditsAndRefusesLikeTheReference() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun value() = CalculatorMatrixMemory.value(CalculatorMatrixName.A)
        fun editor() = checkNotNull(state.matrixEditor)
        fun place() = Triple(editor().part, editor().row, editor().column)
        fun open() = press(CalculatorKey.SECOND, CalculatorKey.RECIPROCAL, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_1)
        fun error() = state.homeError?.failure?.let { it.error to it.location }
        fun type(text: String) {
            press(CalculatorKey.DIGIT_0)
            editor().entry.replace(text)
        }

        open()
        assertEquals(matrix(1, 1, "0"), value())
        assertEquals(Triple(MatrixEditorPart.ROWS, 1, 1), place())
        // A dimension takes two digits and no other text; it counts once it is entered.
        press(CalculatorKey.SIN, CalculatorKey.DECIMAL, CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_0, CalculatorKey.DIGIT_0)
        assertEquals("20" to 1, editor().entry.text to value()?.rows)
        press(CalculatorKey.ENTER, CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_1, CalculatorKey.ENTER)
        assertEquals(CalculatorError.MEMORY to CalculatorErrorLocation.Entry(2), error())
        press(CalculatorKey.DIGIT_2)
        assertEquals("21" to 20, editor().entry.text to value()?.rows)
        press(CalculatorKey.CLEAR, CalculatorKey.DIGIT_0, CalculatorKey.ENTER)
        assertEquals(CalculatorError.INVALID_DIMENSION, error()?.first)
        press(CalculatorKey.DIGIT_2)
        controller.dispatchCommand(CalculatorCommand.Backspace)
        press(CalculatorKey.DIGIT_3, CalculatorKey.UP, CalculatorKey.DIGIT_2, CalculatorKey.DOWN, CalculatorKey.DOWN)
        assertEquals(CalculatorMatrixValue(2, 3, List(6) { BigDecimal.ZERO }), value())

        // Enter stores and goes on by row, and from the last cell to the first.
        assertEquals(Triple(MatrixEditorPart.CELL, 1, 1), place())
        listOf(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_4, CalculatorKey.DIGIT_5, CalculatorKey.DIGIT_6)
            .forEach { press(it, CalculatorKey.ENTER) }
        assertEquals(matrix(2, 3, "1", "2", "3", "4", "5", "6") to Triple(MatrixEditorPart.CELL, 1, 1), value() to place())

        // Arrows move between cells, but inside text that is being typed Left and Right move its cursor.
        press(CalculatorKey.RIGHT, CalculatorKey.DOWN)
        assertEquals(2 to 2, editor().row to editor().column)
        press(CalculatorKey.DIGIT_1, CalculatorKey.DIVIDE, CalculatorKey.DIGIT_4, CalculatorKey.LEFT, CalculatorKey.DIGIT_3)
        assertEquals("1/3" to (2 to 2), editor().entry.text to (editor().row to editor().column))
        press(CalculatorKey.LEFT, CalculatorKey.SECOND, CalculatorKey.DELETE, CalculatorKey.DIGIT_9, CalculatorKey.SECOND, CalculatorKey.DELETE)
        assertEquals("1/93", editor().entry.text)
        press(CalculatorKey.LEFT, CalculatorKey.DELETE, CalculatorKey.UP)
        assertEquals(1 to 2, editor().row to editor().column)
        assertTrue(value()!![2, 2].precision() > 20)
        val stored = value()

        // Looking at a cell, or opening and closing it, keeps all its digits. Clear takes typing back.
        press(CalculatorKey.DOWN)
        assertEquals("0.33333333333333", editor().entry.text)
        press(CalculatorKey.ENTER, CalculatorKey.ENTER, CalculatorKey.LEFT, CalculatorKey.DIGIT_7, CalculatorKey.CLEAR)
        assertEquals("", editor().entry.text)
        press(CalculatorKey.CLEAR)
        assertEquals("0.33333333333333" to false, editor().entry.text to editor().edited)
        press(CalculatorKey.NEGATIVE, CalculatorKey.DIGIT_8)
        assertEquals("-8", editor().entry.text)
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        assertEquals(CalculatorView.HOME to stored, state.view to value())

        // Errors keep the text and the cell; Goto returns to the place and Quit leaves.
        val random = CalculatorRandomMemory.state
        open()
        press(CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.DIGIT_5, CalculatorKey.ADD, CalculatorKey.ENTER)
        assertEquals(CalculatorError.SYNTAX to CalculatorErrorLocation.Entry(2), error())
        press(CalculatorKey.DIGIT_2)
        assertEquals("5+" to 2, editor().entry.text to editor().entry.cursor)
        press(CalculatorKey.CLEAR)
        listOf("i" to CalculatorError.DATA_TYPE, "#A" to CalculatorError.DATA_TYPE, "{1,2}" to CalculatorError.DATA_TYPE,
            "rand/0" to CalculatorError.DIVISION_BY_ZERO, "#A(3,1)" to CalculatorError.INVALID_DIMENSION).forEach { (text, expected) ->
            type(named(text))
            press(CalculatorKey.ENTER)
            assertEquals(expected, error()?.first, text)
            press(CalculatorKey.DIGIT_2, CalculatorKey.CLEAR)
        }
        assertEquals(stored to random, value() to CalculatorRandomMemory.state)
        type("rand")
        press(CalculatorKey.ENTER)
        assertTrue(random != CalculatorRandomMemory.state)

        // Elements, fractions, menus and CATALOG work in a cell, and in a dimension nothing is pasted.
        press(CalculatorKey.SECOND, CalculatorKey.RECIPROCAL, CalculatorKey.DIGIT_1)
        press(CalculatorKey.OPEN_PARENTHESIS, CalculatorKey.DIGIT_2, CalculatorKey.COMMA, CalculatorKey.DIGIT_3, CalculatorKey.ENTER)
        assertEquals(BigDecimal("6"), value()!![1, 2])
        press(CalculatorKey.ALPHA, CalculatorKey.VARIABLE, CalculatorKey.DIGIT_1, CalculatorKey.DOWN, CalculatorKey.DIGIT_8, CalculatorKey.RIGHT)
        assertEquals("frac(1,8)", editor().entry.text)
        press(CalculatorKey.ENTER)
        assertEquals("0.125", value()!![1, 3].toPlainString())
        press(CalculatorKey.UP, CalculatorKey.UP, CalculatorKey.SECOND, CalculatorKey.RECIPROCAL, CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.COMPACT_MENU, state.view)
        press(CalculatorKey.CLEAR)
        assertEquals(CalculatorView.MATRIX_EDITOR to "3", state.view to editor().entry.text)
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
        assertEquals("Select a matrix cell first.", state.catalog?.refusal)
        press(CalculatorKey.CLEAR)

        // A smaller size loses the cells outside it for good.
        press(CalculatorKey.DIGIT_1, CalculatorKey.ENTER, CalculatorKey.UP, CalculatorKey.DIGIT_2, CalculatorKey.ENTER)
        assertEquals(2 to 2, value()?.rows to value()?.columns)
        assertEquals(BigDecimal.ZERO, value()!![1, 2])
    }

    @Test
    fun aSelectedMatrixAnswerIsReadCellByCellAndIsNotPasted() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        submitRaw("1+1")
        submitRaw("[[1,2,3][4,5,6]]")
        press(CalculatorKey.UP)
        assertEquals(1 to MatrixResultCell(1, 1), state.historyNavigationPosition to state.matrixResultCell)
        press(CalculatorKey.LEFT, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DOWN)
        assertEquals(1 to MatrixResultCell(2, 3), state.historyNavigationPosition to state.matrixResultCell)
        press(CalculatorKey.ENTER)
        assertEquals(0 to "", state.historyNavigationPosition to CalculatorDisplayMemory.current())
        press(CalculatorKey.UP, CalculatorKey.UP)
        assertEquals(2, state.historyNavigationPosition)
        press(CalculatorKey.ENTER)
        assertEquals("[[1,2,3][4,5,6]]", CalculatorDisplayMemory.current())
        press(CalculatorKey.CLEAR, CalculatorKey.UP, CalculatorKey.DOWN, CalculatorKey.DOWN)
        assertEquals(0, state.historyNavigationPosition)
        assertEquals(listOf(listOf("1", "2", "3"), listOf("4", "5", "6")), MatrixResultText.rows("[[1 2 3][4 5 6]]"))
        assertFalse(MatrixResultText.isMatrix("{1 2}") || MatrixResultText.isMatrix("Error"))
    }

    // Expected texts were read from simulator frames.
    @Test
    fun numberDisplayModesMatchTheReferenceFrames() {
        listOf(
            Triple("Normal", "Float", listOf(
                "0" to "0", "0.001" to "0.001", "0.000999" to "9.99E-4", "0.00099999999999" to "1E-3",
                "0.00123456789012" to "0.0012345679", "0.01234567890123" to "0.0123456789",
                "1.00000000005" to "1", "9999999999" to "9999999999", "12345678905" to "1.234567891E10",
                "-9999999999.6" to "-1E10", "-1E-99" to "-1E-99"
            )),
            Triple("Normal", "2", listOf(
                "0" to "0.00", "0.125" to "0.13", "-0.001" to "-0.00", "9.999" to "10.00",
                "1E+10" to "1.00E10", "1234567890.5" to "1234567891", "99999999.999" to "100000000.0",
                "0.00099999999999" to "1.00E-3"
            )),
            Triple("Normal", "0", listOf("2.5" to "3", "-0.4" to "-0", "0.5" to "1")),
            Triple("Normal", "4", listOf("0.001" to "0.0010", "0.0001" to "1.0000E-4")),
            Triple("Normal", "9", listOf(
                "1234567.891" to "1234567.891", "12.3456789012" to "12.34567890", "0.0005" to "5.000000000E-4"
            )),
            Triple("Sci", "Float", listOf("12345" to "1.2345E4", "0" to "0E0", "-0.00012" to "-1.2E-4")),
            Triple("Sci", "0", listOf("12345" to "1E4", "9.6" to "1E1", "0" to "0E0")),
            Triple("Sci", "1", listOf("999.96" to "1.0E3", "0" to "0.0E0", "99999" to "1.0E5")),
            Triple("Eng", "Float", listOf(
                "12345" to "12.345E3", "0.00012" to "120E-6", "123456789012" to "123.456789E9",
                "999999999999" to "1E12", "0" to "0E0"
            )),
            Triple("Eng", "0", listOf("999999" to "1E6", "0.5" to "500E-3", "999.4" to "999E0")),
            Triple("Eng", "1", listOf("999.96" to "1.0E3", "0.0123" to "12.3E-3")),
            Triple("Eng", "9", listOf("12345" to "12.34500000E3", "123456.789012" to "123.4567890E3"))
        ).forEach { (notation, decimals, cases) ->
            selectNumberDisplay(notation, decimals)
            cases.forEach { (value, text) ->
                assertEquals(text, ModeSettingsMemory.formatNumber(BigDecimal(value)), "$notation $decimals: $value")
            }
        }

        // Real, complex and list results use the same rules for every component.
        selectNumberDisplay("Normal", "Float")
        assertEquals("0.3333333333", submitRaw("1/3"))
        assertEquals("1", submitRaw("Ans*3"))
        assertEquals("0.6666666667", submitRaw("2/3"))
        assertEquals("{0.3333333333 2E10 -5}", submitRaw("{1/3,2EE10,-5}"))
        selectRectangularComplexMode()
        assertEquals("0.3333333333+0.6666666667i", submitRaw("1/3+2/3*i"))
        selectNumberDisplay("Normal", "2")
        assertEquals("{0.33 2.00E10 -5.00}", submitRaw("{1/3,2EE10,-5}"))
        assertEquals("0.33+0.67i", submitRaw("1/3+2/3*i"))
        assertEquals("1.00+i", submitRaw("1+i"))
        assertEquals("0.00-0.00i", submitRaw("0.001-0.001*i"))
        selectNumberDisplay("Sci", "Float")
        assertEquals("1E0+i", submitRaw("1+i"))
    }

    @Test
    fun displayModesNeverChangeAnswersStoresHistoryOrWhatRclCopies() {
        val displayFile = TEST_CONFIG.resolve("mi84_calc_display_memory.txt")
        val variableFile = TEST_CONFIG.resolve("mi84_calc_scalar_variables.txt")
        val third = "0." + "3".repeat(34)
        submitRaw("1/3->A")
        submitRaw("1/300000")
        val storedVariables = Files.readAllLines(variableFile, StandardCharsets.UTF_8)
        selectNumberDisplay("Eng", "2")
        assertEquals("333.33E-3", submitRaw("A"))
        assertEquals("0.33", submitRaw("Ans").let { shown ->
            assertEquals("333.33E-3", shown)
            selectNumberDisplay("Normal", "2")
            submitRaw("Ans")
        })

        // Rows already shown keep their text, and every raw value keeps all engine digits.
        val rows = CalculatorDisplayMemory.allSubmitted()
        assertEquals(listOf("0.3333333333", "3.333333333E-6", "333.33E-3", "333.33E-3", "0.33"), rows.map { it.result })
        listOf(0, 2, 3, 4).forEach { assertEquals(third, rows[it].rawResult!!.toPlainString()) }
        assertEquals(third, CalculatorVariableMemory.value(CalculatorVariable.A).real.toPlainString())
        assertEquals(storedVariables, Files.readAllLines(variableFile, StandardCharsets.UTF_8))

        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals(rows, CalculatorDisplayMemory.allSubmitted())
        submitRaw("Ans-A")
        assertEquals(0, CalculatorDisplayMemory.allSubmitted().last().rawResult!!.signum())

        // Reusing a result enters the digits shown, with its exponent as EE rather than the letter E.
        fun reuse(position: Int): String {
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory(
                CalculatorDisplayMemory.editableTextForHistoryLine(
                    CalculatorDisplayMemory.historyLineFromNewest(position)!!
                )
            )
            return CalculatorDisplayMemory.current()
        }
        assertEquals("3.333333333EE-6", reuse(9))
        CalculatorDisplayMemory.submit()
        val reused = CalculatorDisplayMemory.allSubmitted().last().rawResult!!
        assertEquals(0, reused.compareTo(BigDecimal("0.000003333333333")))

        // Long rows written by earlier versions stay readable, byte for byte, and still supply Ans.
        val oldRow = "entry\t1/3\t$third\t$third\t"
        Files.write(displayFile, listOf("current\t", "x\t0", oldRow), StandardCharsets.UTF_8)
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals("0.33", submitRaw("Ans"))
        assertEquals(third, CalculatorDisplayMemory.allSubmitted().last().rawResult!!.toPlainString())
        assertEquals(oldRow, Files.readAllLines(displayFile, StandardCharsets.UTF_8)[2])
    }

    @Test
    fun tableCellsUseFewerDigitsWhileTheBottomLineIgnoresTheDisplayMode() {
        TableSettingsMemory.restore("0", "1", TableEntryMode.AUTO, TableEntryMode.AUTO)
        val controller = CalculatorController()
        fun cells(notation: String, decimals: String, vararg values: String): List<String> {
            selectNumberDisplay(notation, decimals)
            return values.map { value ->
                YEqualsMemory.setEquation(0, value)
                dispatchSecond(controller, CalculatorKey.GRAPH)
                TableViewController.yCellText(controller.state.table!!, 0, 0) { it.length <= 6 }
            }
        }
        // The reference columns hold six characters.
        assertEquals(
            listOf("0.3333", "2E10", "-1E-5", "12346", "1.23E8", "100000", "1E6"),
            cells("Normal", "Float", "1/3", "2EE10", "-0.0000123456789", "12345.678", "123456789", "100000", "1000000")
        )
        assertEquals(
            listOf("100.00", "1000.0", "10000", "1.00E6", "1.0E10"),
            cells("Normal", "2", "100", "1000", "10000", "1000000", "1EE10")
        )
        assertEquals(listOf("3.3E-1", "1.23E4"), cells("Sci", "3", "1/3", "12345.678"))

        YEqualsMemory.setEquation(0, "X+1/3")
        dispatchSecond(controller, CalculatorKey.GRAPH)
        val table = controller.state.table!!
        assertEquals("0", TableViewController.bottomValue(table))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.RIGHT))
        assertEquals("3.333E-1", TableViewController.yCellText(table, 0, 0))
        assertEquals("0.33333333333333", TableViewController.bottomValue(table))

        // Trace coordinates follow Fix, drop trailing zeros and otherwise keep their old readout.
        val x = 10.0 / 33.0
        assertEquals(
            listOf("0.30303", "0", "0.3", "0.303", "0.30303"),
            listOf(null, 0, 2, 4, 9).map { CalculatorNumberFormat.trace(x, it) }
        )
        assertEquals("-12.5", CalculatorNumberFormat.trace(-12.5, 4))
        assertEquals("ERR", CalculatorNumberFormat.trace(Double.NaN, 2))
    }

    // Characterization: contracts the typed value/token boundary must keep. These describe the
    // retained 0.3 engine, not verified TI behavior, except where list routing was corrected.
    @Test
    fun listAndComplexResultsNeverMasqueradeAsRealAnswersOrStores() {
        val listA = CalculatorScalarValue(BigDecimal.ONE)
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(listOf(listA, listA)))
        submitRaw("5")
        submitRaw("L1")
        val listEntry = CalculatorDisplayMemory.allSubmitted().last()
        assertEquals("{1 1}", listEntry.result)
        assertEquals(null, listEntry.rawResult)
        assertEquals("{2 2}", submitRaw("Ans+1"))

        // TI would create a list named A; until MI-84 can, the store fails and scalar A is kept.
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("9"))
        submitRaw("dim(L1)->A")
        assertEquals(BigDecimal("2"), CalculatorVariableMemory.value(CalculatorVariable.A).real)
        assertEquals("MI-84: LIST FORM", submitRaw("cumSum(L1)->A"))
        assertEquals(BigDecimal("2"), CalculatorVariableMemory.value(CalculatorVariable.A).real)
        assertEquals(null, CalculatorDisplayMemory.evaluateRealForListEntry("cumSum(L1)"))
        CalculatorListMemory.clear(CalculatorListName.L1)

        selectRectangularComplexMode()
        submitRaw("1-2i")
        assertEquals(null, CalculatorDisplayMemory.evaluateRealForListEntry("Ans"))
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("Ans", 1.0))
        assertEquals("{2 1-2i}", submitRaw("{2,Ans}"))
        // A complex list keeps its elements in Ans, but nothing calculates with them yet.
        assertEquals("MI-84: LIST FORM", submitRaw("Ans*2"))
        assertEquals("1-2i", submitRaw("Ans(2)"))
        submitRaw("Ans*i->B")
        assertEquals(
            CalculatorScalarValue(BigDecimal("2"), BigDecimal("1")),
            CalculatorVariableMemory.value(CalculatorVariable.B)
        )
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("B", 1.0))
    }

    @Test
    fun onlyNonrealResultsDependOnTheComplexMode() {
        assertEquals(
            listOf("ERROR: NONREAL ANSWERS", "ERROR: DIVIDE BY 0", "ERROR: OVERFLOW", "ERROR: DOMAIN"),
            listOf("sqrt(-4)", "1/0", "1EE309", "ln(0)").map(::submitRaw)
        )
        selectRectangularComplexMode()
        assertEquals(
            listOf("2i", "ERROR: DIVIDE BY 0", "ERROR: DOMAIN", "ERROR: DOMAIN", "ERROR: DOMAIN"),
            listOf("sqrt(-4)", "i/0", "tan(π/2)+i", "ln(0)", "0^i").map(::submitRaw)
        )
        // Real-only functions keep working beside a complex value.
        assertEquals("2+2i", submitRaw("sqrt(-4)+gcd(4,2)"))
        assertEquals("ERROR: DIVIDE BY 0", submitRaw("remainder(5,0)"))
    }

    @Test
    fun longestIdentifiersWinOverSharedPrefixesScalarLettersAndLegacyAliases() {
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal("3"))
        CalculatorVariableMemory.set(CalculatorVariable.Y, BigDecimal("5"))
        CalculatorVariableMemory.set(CalculatorVariable.E, BigDecimal("7"))
        YEqualsMemory.setEquation(0, "X^2")
        fun result(expression: String): String {
            submitRaw(expression)
            return CalculatorDisplayMemory.allSubmitted().last().result
        }
        assertEquals("3", result("logBASE(8,2)"))
        assertEquals("2", result("log(100)"))
        assertEquals("2", result("root(3,8)"))
        assertEquals("2", result("nthRoot(8,3)"))
        assertEquals("2", result("cubeRoot(8)"))
        assertEquals("0", result("sin⁻¹(sin(0))"))
        assertEquals("200", result("2EE2"))
        assertEquals("14", result("2E"))
        assertEquals("5", result("Y*1"))
        assertEquals(listOf("9", "9"), listOf("Y1", "Y₁").map(::result))
        assertEquals("-10", result("Xmin"))
        // Each spelling is kept exactly as it was entered or loaded.
        assertEquals(listOf("Y1", "Y₁"), CalculatorDisplayMemory.allSubmitted().takeLast(3).take(2).map { it.input })

        assertEquals("logBASE(", ExpressionEditingTokens.atomicTokenEndingAt("2+logBASE(", 10))
        assertEquals("nthRoot(", ExpressionEditingTokens.atomicTokenEndingAt("nthRoot(", 8))
        assertEquals("ZXmin", ExpressionEditingTokens.atomicTokenEndingAt("ZXmin", 5))
    }

    @Test
    fun forwardTokenScopeDiffersBetweenHomeAndGraphFieldsWhileBackspaceIsShared() {
        val text = "sin(Y1+Ans"
        CalculatorDisplayMemory.appendMenuToken(text)
        YEqualsMemory.append(text)
        fun homeStops() = buildList {
            add(CalculatorDisplayMemory.cursorPosition())
            while (last() > 0) {
                CalculatorDisplayMemory.moveCursorLeft()
                add(CalculatorDisplayMemory.cursorPosition())
            }
        }
        fun graphStops() = buildList {
            add(YEqualsMemory.cursor(0))
            while (last() > 0) {
                YEqualsMemory.moveCursorLeft()
                add(YEqualsMemory.cursor(0))
            }
        }
        assertEquals(listOf(10, 7, 6, 4, 0), homeStops())
        assertEquals(listOf(10, 9, 8, 7, 6, 4, 3, 2, 1, 0), graphStops())

        repeat(4) { YEqualsMemory.moveCursorRight() }
        YEqualsMemory.backspaceAtCursor()
        assertEquals("Y1+Ans", YEqualsMemory.equation(0))
    }

    @Test
    fun tokenRegistryMatchesMenuEntryAndWhatEachEvaluatorAccepts() {
        val offered = (
            CompactMenuId.entries.flatMap { id -> CompactMenuDefinitions.get(id).tabs }
                .flatMap { it.items }.mapNotNull { (it.action as? CompactMenuAction.InsertToken)?.token } +
                FunctionMenuTab.entries.flatMap(FunctionMenuDefinitions::items)
                    .mapNotNull { (it.action as? FunctionMenuAction.InsertToken)?.token }
            ).toSet()
        val enterable = CalculatorTokens.all
            .filter { it.availability == CalculatorTokenAvailability.ENTERABLE }.map { it.entryText }
        val conditions = CompactMenuDefinitions.get(CompactMenuId.TEST).tabs.last().items
            .map { (it.action as CompactMenuAction.InsertToken).token }
        assertEquals(setOf("@") + conditions, offered - enterable.toSet(), "Menus may only paste registered tokens and the mark of a list name")
        assertEquals(enterable.distinct(), enterable)
        CalculatorTokens.all.mapNotNull { it.legacyStorage }.plus(listOf("nthRoot(", "nPr(", "nCr(")).forEach {
            assertFalse(it in offered, "Legacy spelling $it must stay read-only")
        }

        // A new function or symbol must be given a CATALOG row, or be left out here on purpose.
        val catalogText = CalculatorCatalog.entries.mapNotNull { (it.action as? CatalogAction.Paste)?.text }
        val catalogTokens = (CalculatorFunction.entries + CalculatorSymbol.entries).map { it.entryText }
        assertEquals(emptySet(), catalogText.toSet() - enterable.toSet())
        assertEquals(setOf("nthRoot(", "nPr(", "nCr(", "frac(", "mixed(", "piecewise(", "rand(", "->", "²", "⁻¹"), catalogTokens.toSet() - catalogText.toSet())

        CalculatorListMemory.set(
            CalculatorListName.L1,
            CalculatorListValue(listOf("4", "2").map { CalculatorScalarValue(BigDecimal(it)) })
        )
        // The first two arguments of these are an expression and its variable; solve( ends with its bounds.
        fun boundArguments(function: CalculatorFunction, count: Int) =
            listOf("X", "X", "2", if (function == CalculatorFunction.SOLVE) "{0,3}" else "3", "1").take(count).joinToString(",")
        fun succeeds(function: CalculatorFunction, arguments: String): Boolean {
            val outcome = submitRaw("${function.entryText}$arguments)")
            return CalculatorError.entries.none { it.title == outcome }
        }
        // cosh⁻¹ ([1, ∞)) and tanh⁻¹ ((-1, 1)) have disjoint real domains, so each gets an in-domain 1-arg scalar.
        val multiArgScalars = listOf("4,2", "4,2,3", "4,2,3,1")
        CalculatorFunction.boundNesting.keys.forEach { function ->
            (1..5).forEach {
                assertEquals(it in function.realArguments!!, succeeds(function, boundArguments(function, it)), "${function.storage} $it")
            }
        }
        // The random families turn a count into a list, which randomFunctionsCheckTheirArgumentsFirst covers.
        // Those that make or store a matrix are counted by the matrix tests.
        // The distributions have domains that share no arguments, and distributionsAcceptTheReferenceArgumentsAndNameEveryError counts theirs.
        val makesMatrix = setOf(CalculatorFunction.IDENTITY, CalculatorFunction.RANDOM_MATRIX)
        val countedElsewhere = CalculatorFunction.random + CalculatorFunction.distributions + CalculatorFunction.shades.keys + makesMatrix
        (CalculatorFunction.entries - CalculatorFunction.boundNesting.keys - countedElsewhere).forEach { function ->
            // seq is the list form that takes scalar arguments.
            // piecewise( takes pairs, which its own test counts.
            if (function !in setOf(CalculatorFunction.SEQUENCE, CalculatorFunction.PIECEWISE)) {
                val oneArg = if (function == CalculatorFunction.INVERSE_HYPERBOLIC_TANGENT) "0.5" else "1"
                (listOf(oneArg) + multiArgScalars).forEachIndexed { index, arguments ->
                    assertEquals(
                        function.realArguments?.contains(index + 1) == true,
                        succeeds(function, arguments),
                        "${function.storage}($arguments)"
                    )
                }
            }
            if (function.listArguments != null) {
                val arguments = when (function) {
                    CalculatorFunction.FILL -> "1,L1"
                    CalculatorFunction.AUGMENT -> "L1,L1"
                    CalculatorFunction.SEQUENCE -> "1,2"
                    else -> "L1"
                }
                assertTrue(succeeds(function, arguments), "${function.storage}($arguments)")
            }
        }
        selectRectangularComplexMode()
        CalculatorFunction.entries.forEach { function ->
            val count = function.realArguments?.first ?: return@forEach
            val arguments = if (function in CalculatorFunction.boundNesting) "i*" + boundArguments(function, count)
            else listOf("2i", "2", "2", "2").take(count).joinToString(",")
            val outcome = submitRaw("${function.entryText}$arguments)")
            assertEquals(
                function.complexArguments == null,
                // solve( sees a place without a real value, as the reference does.
                outcome == if (function == CalculatorFunction.SOLVE) "ERROR: BAD GUESS" else "ERROR: DATA TYPE",
                "${function.storage}($arguments)"
            )
            assertEquals(function.complexArguments != null, succeeds(function, arguments), "${function.storage}($arguments)")
        }
        CalculatorListMemory.clear(CalculatorListName.L1)
    }

    @Test
    fun trailingDecimalPointIsACompleteOperandForEveryFollowingKey() {
        val controller = CalculatorController()
        fun entered(vararg keys: CalculatorKey): Pair<String, String> {
            CalculatorDisplayMemory.clearCurrent()
            keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
            val entry = CalculatorDisplayMemory.current()
            return entry to submitEntry()
        }
        val one = CalculatorKey.DIGIT_1
        val two = CalculatorKey.DIGIT_2
        val point = CalculatorKey.DECIMAL
        val five = CalculatorKey.DIGIT_5
        assertEquals("1.+5" to "6", entered(one, point, CalculatorKey.ADD, five))
        assertEquals("1.-5" to "-4", entered(one, point, CalculatorKey.SUBTRACT, five))
        assertEquals("2.*5" to "10", entered(two, point, CalculatorKey.MULTIPLY, five))
        assertEquals("1./2" to "0.5", entered(one, point, CalculatorKey.DIVIDE, two))
        assertEquals("5.^(2)" to "25", entered(five, point, CalculatorKey.POWER, two))
        assertEquals("5.²" to "25", entered(five, point, CalculatorKey.SQUARE))
        assertEquals("5.⁻¹" to "0.2", entered(five, point, CalculatorKey.RECIPROCAL))
        assertEquals("(1.)+5" to "6", entered(
            CalculatorKey.OPEN_PARENTHESIS, one, point, CalculatorKey.CLOSE_PARENTHESIS, CalculatorKey.ADD, five
        ))
        assertEquals("1." to "1", entered(one, point))
        assertEquals("5.EE2" to "500", entered(five, point, CalculatorKey.SECOND, CalculatorKey.COMMA, two))
        assertEquals("5.->A" to "5", entered(
            five, point, CalculatorKey.STORE, CalculatorKey.ALPHA, CalculatorKey.MATH
        ))
        assertEquals(0, BigDecimal("5").compareTo(CalculatorVariableMemory.value(CalculatorVariable.A).real))
        assertEquals("2.A" to "10", entered(two, point, CalculatorKey.ALPHA, CalculatorKey.MATH))

        // Subtraction stays binary, (−) after it negates only the next operand, and (−) directly
        // after the point starts another factor. In 0.3 it negated the operand it was typed behind.
        assertEquals("1.--5" to "6", entered(one, point, CalculatorKey.SUBTRACT, CalculatorKey.NEGATIVE, five))
        assertEquals("1.*-5" to "-5", entered(one, point, CalculatorKey.NEGATIVE, five))

        // The point is also a boundary before the cursor: overwrite replaces the 5, insert keeps it.
        assertEquals("1.+2" to "3", entered(one, point, five, CalculatorKey.LEFT, CalculatorKey.ADD, two))
        assertEquals("1.+5" to "6", entered(
            one, point, five, CalculatorKey.LEFT, CalculatorKey.SECOND, CalculatorKey.DELETE, CalculatorKey.ADD
        ))
        dispatchSecond(controller, CalculatorKey.DELETE)

        // A second point is kept and rejected instead of swallowing the operator.
        assertEquals("1..+5" to "ERROR: SYNTAX", entered(one, point, point, CalculatorKey.ADD, five))
        assertEquals("0.+5" to "5", entered(point, CalculatorKey.ADD, five))
        assertEquals(BigDecimal.ONE, CalculatorDisplayMemory.evaluateRealForListEntry("1.")?.stripTrailingZeros())
    }

    @Test
    fun scalarLFollowedByADigitCannotBecomeABuiltInList() {
        CalculatorVariableMemory.set(CalculatorVariable.L, BigDecimal("7"))
        val controller = CalculatorController()
        fun alphaLThen(vararg keys: CalculatorKey) {
            dispatchAlpha(controller, CalculatorKey.CLOSE_PARENTHESIS)
            keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        }
        alphaLThen(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2)
        assertEquals("L*12", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.submit()
        assertEquals("84", CalculatorDisplayMemory.allSubmitted().last().result)
        alphaLThen(CalculatorKey.DIGIT_9)
        assertEquals("L9", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()

        // Typing L over the first digit of 12 leaves the 2 behind it.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        repeat(2) { controller.dispatch(CalculatorInputEvent(CalculatorKey.LEFT)) }
        alphaLThen()
        assertEquals("L*2", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()

        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS))
        alphaLThen(CalculatorKey.DIGIT_2)
        assertEquals("L*2", YEqualsMemory.equation(0))
        assertEquals(14.0, CalculatorDisplayMemory.evaluateForGraph("Y₁", 1.0))
        // A stored list name is never graphed or tabulated as scalar L times a digit.
        YEqualsMemory.setEquation(0, "L2+X")
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("Y₁", 1.0))
        assertEquals("ERROR: INVALID DIMENSION", submitRaw("Y₁"))
        CalculatorListMemory.set(CalculatorListName.L2, CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal.TEN))))
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("Y₁", 1.0))
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal.ONE)
        assertEquals("{11}", submitRaw("Y₁"))

        val fraction = FractionTemplateState(false, CalculatorView.HOME)
        fraction.append("L")
        fraction.append("4")
        assertEquals("L*4", fraction.field(0))
    }

    @Test
    fun homeErrorsReportTypeAndEditablePosition() {
        fun failureOf(expression: String): Pair<CalculatorError, Int?> {
            CalculatorDisplayMemory.appendRecalledHistory(expression)
            assertEquals(expression, CalculatorDisplayMemory.current())
            val before = CalculatorDisplayMemory.allSubmitted()
            val failure = CalculatorDisplayMemory.submit() ?: throw AssertionError("$expression succeeded")
            assertEquals(expression, CalculatorDisplayMemory.current(), "A failure keeps the entry")
            assertEquals(before, CalculatorDisplayMemory.allSubmitted(), "A failure records nothing")
            CalculatorDisplayMemory.clearCurrent()
            return failure.error to (failure.location as? CalculatorErrorLocation.Entry)?.position
        }
        // `|` marks the captured reference cursor, except a trailing radical, where MI-84 uses the
        // position after it instead of the simulator's line start.
        val cases = mapOf(
            CalculatorError.SYNTAX to listOf(
                "1+|", "1.|.2", "2+3|)", "5+|*3", "(2+3)|)+1", "1+sin(|)+1", "5->|", "5->|5", "1/0|)",
                "(2+|", "5->A|->B",
                "1+i|►Polar+1", "1+i|►Polar->A", "(1+i|►Rect)", "1+i|►Rect►Polar",
                ".5|►Frac->A", ".5|►Frac+1", ".5|►Frac►Dec", "sin(1|►Dec)", "5|►F↔D->A", "1+mixed(1.5,1,2)|+1",
                "mixed(1,.5,2)|", "mixed(1,-1,2)|", "mixed(1,1,-2)|",
                "15|'", "30|\"", "30°30|\"", "15|'30\"", "15|'30°", "30|'15'", "30°15'15|'", "30°15'10|", "30°15'30\"45|\"",
                "30°15|", "30°15|°", "30°2|", "30°15|+1", "sin(30°15|)", "30°15|►DMS", "30°15|(2)", "30°15|π", "30°15|ʳ",
                "30°15|^2", "30°15|°30'", "5+30°15|->A", "A°15|'", "(30)°(15)|'", "30|►DMS+1", "30|►DMS->A", "(30.5|►DMS)", "30|►DMS►Dec"
            ),
            CalculatorError.DIVISION_BY_ZERO to listOf(
                "5+1/0|", "1/0|+5", "1/0|->A", "1+remainder(5,0|)+1", "1+frac(1,0)|+5", "mixed(1,1,0)|", "1/0|►Frac", "0^-1|", "5+0^-1|+1", "5+i/0|+1"
            ),
            CalculatorError.DOMAIN to listOf(
                "3+ln(0|)", "ln(0|", "ln(0|->A", "sin⁻¹(2|)", "tan(π/2|)", ".3|!", "round(2,10|)",
                "round(2,.5|)", "gcd(-2,4|)", "gcd(.5,4|)", "remainder(-5,2|)", "remainder(.5,2|)",
                "logBASE(0,2|)", "root(0,4)|", "5+0^0|+1", "5+0^-2|+1", "0^-.5|", "5+.25|!+1", "(-1.5)|!",
                "5ℂ2.5|+1", "-5ℂ2|", "nCr(5,2.5)|+1", "1+cosh⁻¹(.5|)", "tanh⁻¹(-1|)", "0^-1.5|"
            ),
            CalculatorError.NONREAL_ANSWERS to listOf(
                "3+ln(-1|)", "1+sqrt(-4)|+ln(0)", "ln(sqrt(-4)|)+1", "logBASE(-4,2|)", "root(2,-4)|",
                "(-8)^.5|+1", "sqrt(-4)|", "sqrt(-4|", "sqrt(-4|->A"
            ),
            CalculatorError.RESULT_TOO_LARGE to listOf("1EE309|+1", "9^99999|+1", "1001|!+1", "1000.5|!", "1EE9ℙ500|+1", "sinh(711|)"),
            CalculatorError.ARGUMENT to listOf("1+sin(1,2|)+1"),
            CalculatorError.DATA_TYPE to listOf(
                "1+max(5|)+1", "5->|L1", "1+sin(i|)+1", "5+i|!+1", "4+i>0+1|", "2+iℂ2|+1", "iand1|",
                "not(i|)", "i|°+1", "min(i,2|)", "5|►Polar", "sqrt(4)|►Rect", "i|►DMS", "{30.5,1.25}|►DMS", "i|°15"
            ),
            // MI-84 limits stay distinct from TI types.
            CalculatorError.UNSUPPORTED_VALUE to listOf("gcd(1EE13,2|)"),
            CalculatorError.UNSUPPORTED_LIST to listOf("{1,2}->|A", "nDeriv({1}|,X,1)")
        )
        cases.forEach { (error, expressions) ->
            expressions.forEach { marked ->
                val expression = marked.replace("|", "")
                assertEquals(error to marked.indexOf('|'), failureOf(expression), marked)
            }
        }
        assertEquals(CalculatorError.DIVISION_BY_ZERO to 6, failureOf("{1,1/0}"))
        assertEquals(CalculatorError.DATA_TYPE to 5, failureOf("sum(5)"))

        selectRectangularComplexMode()
        assertEquals(CalculatorError.DOMAIN to 6, failureOf("3+ln(0)+1"))
        assertEquals(CalculatorError.DIVISION_BY_ZERO to 12, failureOf("sqrt(-4)+1/0"))
        assertEquals(CalculatorError.ARGUMENT to 9, failureOf("i+sin(1,2)"))
    }

    @Test
    fun errorsInsideNamedExpressionsPointAtTheTextThatOwnsThem() {
        fun locationOf(expression: String): CalculatorErrorLocation? {
            CalculatorDisplayMemory.appendRecalledHistory(expression)
            val location = CalculatorDisplayMemory.submit()?.location
            CalculatorDisplayMemory.clearCurrent()
            return location
        }
        YEqualsMemory.setEquation(0, "5+1/0")
        YEqualsMemory.setEquation(1, "2*Y₁+X")
        YEqualsMemory.setEquation(2, "0")
        val inY1 = CalculatorErrorLocation.YEquation(CalculatorYFunction.Y1, 5)
        assertEquals(inY1, locationOf("3+Y₁"))
        assertEquals(inY1, locationOf("Y1+3"))
        assertEquals(inY1, locationOf("Y₂+1"))
        assertEquals(CalculatorErrorLocation.Entry(4), locationOf("1/Y₃+2"))
        // An undefined or circular name is reported where it is written.
        assertEquals(CalculatorErrorLocation.Entry(2), locationOf("1+Y₅"))
        YEqualsMemory.setEquation(3, "1+Y₄")
        assertEquals(CalculatorErrorLocation.YEquation(CalculatorYFunction.Y4, 2), locationOf("Y₄"))
        WindowSettingsMemory.append("1/0")
        assertEquals(CalculatorErrorLocation.Unknown, locationOf("Xmin+1"))

        // Graph and table points stay undefined instead of raising an error.
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("Y₁", 1.0))
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("sqrt(X)", -4.0))
        YEqualsMemory.setEquation(0, "frac(1/0,2)+1")
        YEqualsMemory.placeCursor(0, 8)
        assertEquals(0, YEqualsMemory.cursor(0), "A cursor cannot stop inside a template")
    }

    @Test
    fun catalogOpensLockedNavigatesJumpsAndLeavesTheEntryUntouched() {
        val session = CalculatorSession()
        val controller = session.controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) =
            keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun selected() = state.catalog?.selected?.name
        fun narration(state: CalculatorUiState) = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Entry, state.view, controller.effectiveModifierLayer(), state.alphaLocked,
            frame = null, bindings = CalculatorBindingLabels(), catalog = state.catalog
        ).title
        val entries = CalculatorCatalog.entries
        val letters = entries.mapNotNull { it.letter }
        assertEquals(letters.sorted(), letters)
        assertEquals(entries.drop(letters.size), entries.filter { it.letter == null })
        assertEquals(entries.size, entries.distinctBy { it.name }.size)
        assertTrue(entries.all { it.syntax.isNotEmpty() && it.note.isNotEmpty() })

        enter("12+3")
        press(CalculatorKey.LEFT)
        val entry = CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition()
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
        assertEquals("abs(", selected())
        assertTrue(state.alphaLocked)
        assertEquals(ModifierLayer.NORMAL, state.modifier)
        assertEquals(CalculatorView.HOME, state.view)

        // Both ends wrap, and the list scrolls only as far as needed.
        press(CalculatorKey.UP)
        assertEquals("π" to entries.size - 9, selected() to state.catalog?.firstVisibleIndex)
        press(CalculatorKey.DOWN)
        assertEquals("abs(" to 0, selected() to state.catalog?.firstVisibleIndex)
        repeat(9) { press(CalculatorKey.DOWN) }
        assertEquals(9 to 1, state.catalog!!.selectedIndex to state.catalog!!.firstVisibleIndex)

        // Letters land on their first entry, the next filed letter, or the symbols.
        listOf(
            CalculatorKey.LN to "Sci", CalculatorKey.CLOSE_PARENTHESIS to "lcm(",
            CalculatorKey.TAN to "gcd(", CalculatorKey.POWER to "Horiz", CalculatorKey.SUBTRACT to "xor",
            CalculatorKey.DIGIT_1 to "!", CalculatorKey.MATH to "abs(", CalculatorKey.DIGIT_3 to "!"
        ).forEach { (key, name) ->
            press(key)
            assertEquals(name, selected(), key.name)
            assertEquals(name, entries[state.catalog!!.firstVisibleIndex].name, "Jumped rows go to the top")
        }
        // Keys without a letter do nothing and still use up a one-shot modifier.
        press(
            CalculatorKey.DIGIT_0, CalculatorKey.DECIMAL, CalculatorKey.LEFT, CalculatorKey.RIGHT,
            CalculatorKey.DELETE, CalculatorKey.ON, CalculatorKey.SECOND, CalculatorKey.DIGIT_1
        )
        assertEquals("!" to ModifierLayer.NORMAL, selected() to state.modifier)
        press(CalculatorKey.ALPHA, CalculatorKey.DIGIT_4)
        assertEquals("!", selected(), "Without A-LOCK a digit is not a letter")
        press(CalculatorKey.ALPHA, CalculatorKey.DIGIT_4)
        assertEquals("tan(", selected())
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
        assertEquals("abs(" to true, selected() to state.alphaLocked)
        assertTrue("CATALOG, abs(, 1 of ${entries.size}" in narration(state))

        // Help steps back to the same row; it never edits the entry or jumps.
        press(CalculatorKey.LN)
        repeat(7) { press(CalculatorKey.DOWN) }
        press(CalculatorKey.ADD)
        assertTrue(state.catalog!!.helpOpen)
        assertFalse(state.alphaLocked)
        assertTrue("CATALOG help, sin⁻¹(value)" in narration(state))
        press(CalculatorKey.LN, CalculatorKey.DIGIT_4, CalculatorKey.DOWN)
        listOf(
            listOf(CalculatorKey.GRAPH), listOf(CalculatorKey.CLEAR), listOf(CalculatorKey.ADD),
            listOf(CalculatorKey.SECOND, CalculatorKey.MODE)
        ).forEach { back ->
            assertTrue(state.catalog!!.helpOpen)
            press(*back.toTypedArray())
            assertFalse(state.catalog!!.helpOpen)
            assertEquals("sin⁻¹(" to true, selected() to state.alphaLocked)
            press(CalculatorKey.ADD)
        }
        assertTrue(controller.dismissTransientOverlay())
        assertFalse(state.catalog!!.helpOpen)

        // Every way out leaves the entry and an earlier A-LOCK as they were.
        listOf<() -> Unit>(
            { press(CalculatorKey.CLEAR) },
            { assertTrue(controller.dismissTransientOverlay()) },
            { press(CalculatorKey.SECOND, CalculatorKey.MODE) },
            { press(CalculatorKey.GRAPH, CalculatorKey.SECOND, CalculatorKey.MODE) }
        ).forEach { leave ->
            listOf(false, true).forEach { locked ->
                if (state.catalog != null) leave()
                state.alphaLocked = locked
                press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
                leave()
                assertEquals(null, state.catalog)
                assertEquals(locked, state.alphaLocked)
                assertEquals(CalculatorView.HOME, state.view)
                state.alphaLocked = false
            }
        }
        assertEquals(entry, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition())

        // Menus hand over their origin and an error screen keeps the key to itself.
        press(CalculatorKey.Y_EQUALS, CalculatorKey.MATH, CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
        assertEquals(CalculatorView.Y_EQUALS, state.view)
        assertEquals(CatalogOrigin.GRAPH_EXPRESSION, state.catalog?.origin)
        press(CalculatorKey.CLEAR, CalculatorKey.SECOND, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()
        enter("1/0")
        press(CalculatorKey.ENTER, CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
        assertTrue(state.homeError != null && state.catalog == null)
        assertEquals(ModifierLayer.NORMAL, state.modifier)
    }

    @Test
    fun catalogPastesIntoTheEditorItWasOpenedFromOrExplainsWhyNot() {
        val session = CalculatorSession()
        val controller = session.controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) =
            keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun open(name: String) {
            press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
            state.catalog!!.move(CalculatorCatalog.entries.indexOfFirst { it.name == name })
            assertEquals(name, state.catalog!!.selected.name)
        }
        fun paste(name: String) {
            open(name)
            press(CalculatorKey.ENTER)
            assertEquals(null, state.catalog, name)
            assertFalse(state.alphaLocked)
        }
        fun refused(name: String, origin: CatalogOrigin) {
            open(name)
            press(CalculatorKey.ENTER)
            assertEquals(origin, state.catalog?.origin, name)
            assertTrue(state.catalog!!.helpOpen)
            assertTrue(state.catalog!!.refusal != null)
            press(CalculatorKey.TRACE)
            assertTrue(state.catalog!!.helpOpen, "PASTE is not offered")
            press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
            assertEquals(null, state.catalog)
        }

        // Every offered row reaches an empty or started Home entry through its existing route.
        CalculatorCatalog.entries.forEach { entry ->
            CalculatorDisplayMemory.clearCurrent()
            press(CalculatorKey.OPEN_PARENTHESIS, CalculatorKey.DIGIT_4)
            paste(entry.name)
            assertTrue(
                CalculatorDisplayMemory.current().length > 2 || state.fractionTemplate != null || state.pieceCount != null ||
                    state.template != null,
                entry.name
            )
            state.fractionTemplate = null
            state.template = null
            state.pieceCount = null
        }

        // Paste follows overwrite and insert mode, and PASTE in help does the same.
        CalculatorDisplayMemory.clearCurrent()
        press(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_3, CalculatorKey.LEFT)
        paste("and")
        assertEquals("12and", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        press(CalculatorKey.DIGIT_9, CalculatorKey.LEFT)
        state.insertMode = true
        open("√(")
        press(CalculatorKey.ADD, CalculatorKey.TRACE)
        assertEquals("sqrt(9", CalculatorDisplayMemory.current())
        state.insertMode = false
        press(CalculatorKey.ENTER)
        assertEquals("3", CalculatorDisplayMemory.allSubmitted().last().result)

        // Graph expressions and fraction boxes take real tokens at their own cursor.
        press(CalculatorKey.DIGIT_7, CalculatorKey.Y_EQUALS, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2, CalculatorKey.LEFT)
        paste("Ans")
        assertEquals("1Ans", YEqualsMemory.equation(0))
        refused("SortA(", CatalogOrigin.GRAPH_EXPRESSION)
        refused("i", CatalogOrigin.GRAPH_EXPRESSION)
        assertEquals("1Ans", YEqualsMemory.equation(0))
        paste("n/d")
        paste("π")
        assertEquals("π", state.fractionTemplate?.field(0))
        refused("Un/d", CatalogOrigin.FRACTION_FIELD)
        assertEquals("π", state.fractionTemplate?.field(0))
        press(CalculatorKey.CLEAR)
        press(CalculatorKey.WINDOW)
        paste("log(")
        assertTrue("log(" in WindowSettingsMemory.value(0))

        // Table values and list cells take a real value; other rows have no entry line.
        press(CalculatorKey.SECOND, CalculatorKey.WINDOW)
        paste("e")
        assertEquals("e", TableSettingsMemory.value(0))
        refused("n/d", CatalogOrigin.REAL_FIELD)
        press(CalculatorKey.DOWN, CalculatorKey.DOWN)
        refused("π", CatalogOrigin.TABLE_SETUP_CHOICE)
        press(CalculatorKey.SECOND, CalculatorKey.GRAPH)
        refused("π", CatalogOrigin.TABLE_VALUE)
        press(CalculatorKey.STAT, CalculatorKey.ENTER)
        assertEquals(CalculatorView.LIST_EDITOR, state.view)
        paste("ln(")
        assertEquals("ln(", state.listEditor?.entry)
        refused("SortA(", CatalogOrigin.LIST_CELL)
        press(CalculatorKey.CLEAR, CalculatorKey.UP)
        refused("π", CatalogOrigin.LIST_HEADER)
        press(CalculatorKey.MODE)
        refused("π", CatalogOrigin.NO_ENTRY_LINE)

        // An editor that is full keeps CATALOG open instead of losing the choice silently.
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        assertEquals("7", CalculatorDisplayMemory.current())
        press(CalculatorKey.Y_EQUALS)
        YEqualsMemory.setEquation(0, "1".repeat(200))
        val full = YEqualsMemory.equation(0)
        YEqualsMemory.placeCursor(0, full.length)
        open("augment(")
        press(CalculatorKey.CLEAR)
        open("remainder(")
        press(CalculatorKey.ENTER)
        assertTrue(state.catalog!!.helpOpen && state.catalog!!.refusal != null)
        assertEquals(full, YEqualsMemory.equation(0))
        press(CalculatorKey.CLEAR)
        assertEquals(null, state.catalog!!.refusal)
    }

    @Test
    fun recallCopiesExactStoredContentsAtTheCursorItWasOpenedFrom() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) =
            keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun name(variable: CalculatorVariable) = press(CalculatorKey.ALPHA, alphaKey(variable))
        fun recall(variable: CalculatorVariable) {
            dispatchSecond(controller, CalculatorKey.STORE)
            name(variable)
            press(CalculatorKey.ENTER)
        }
        fun recallY(hotkey: CalculatorKey) {
            dispatchSecond(controller, CalculatorKey.STORE)
            dispatchAlpha(controller, CalculatorKey.TRACE)
            press(hotkey, CalculatorKey.ENTER)
        }
        fun store(variable: CalculatorVariable, real: String, imaginary: String? = null) =
            CalculatorVariableMemory.set(variable, BigDecimal(real), imaginary?.let(::BigDecimal))

        // Every stored digit is copied; only very small and large values use EE.
        val third = "0." + "3".repeat(34)
        listOf(
            Triple("0", null, "0"), Triple("-1.50", null, "-1.5"), Triple("0.001", null, "0.001"),
            Triple("0.00012", null, "1.2EE-4"), Triple("1E+9", null, "1000000000"),
            Triple("1E+12", null, "1EE12"), Triple("-123456789012", null, "-1.23456789012EE11"),
            Triple("1234.56789012345678901234", null, "1234.56789012345678901234"),
            Triple("1", "-1", "1-i"), Triple("0", "1", "i"), Triple("0", "-2.5", "-2.5i"),
            Triple("-3", "0.0002", "-3+2EE-4i")
        ).forEach { (real, imaginary, text) ->
            store(CalculatorVariable.A, real, imaginary)
            CalculatorDisplayMemory.clearCurrent()
            recall(CalculatorVariable.A)
            assertEquals(null, state.recall, text)
            assertEquals(text, CalculatorDisplayMemory.current())
            assertEquals(text.length, CalculatorDisplayMemory.cursorPosition())
            if (imaginary == null) {
                CalculatorDisplayMemory.submit()
                assertEquals(0, CalculatorDisplayMemory.allSubmitted().last().rawResult!!.compareTo(BigDecimal(real)))
            }
        }

        // Overwrite mode still inserts, and a product stays a product.
        store(CalculatorVariable.A, "-1.5")
        store(CalculatorVariable.B, "15")
        CalculatorDisplayMemory.clearCurrent()
        press(CalculatorKey.DIGIT_2, CalculatorKey.ADD, CalculatorKey.DIGIT_4, CalculatorKey.LEFT)
        recall(CalculatorVariable.B)
        assertEquals("2+154" to 4, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition())
        CalculatorDisplayMemory.clearCurrent()
        press(CalculatorKey.DIGIT_2)
        recall(CalculatorVariable.A)
        assertEquals("2*-1.5", CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER)
        assertEquals("-3", CalculatorDisplayMemory.allSubmitted().last().result)
        CalculatorDisplayMemory.clearCurrent()
        name(CalculatorVariable.L)
        recall(CalculatorVariable.B)
        assertEquals("L*15", CalculatorDisplayMemory.current())

        // A line without room for the whole copy keeps the prompt and stays as it was.
        CalculatorVariableMemory.set(CalculatorVariable.C, BigDecimal(third))
        CalculatorDisplayMemory.clearCurrent()
        val almostFull = "7" + "8".repeat(169)
        CalculatorDisplayMemory.appendRecalledHistory(almostFull)
        CalculatorDisplayMemory.placeCursor(1)
        recall(CalculatorVariable.C)
        assertEquals("Too long: 36 characters do not fit on this line.", state.recall?.refusal)
        assertEquals(almostFull to 1, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition())
        assertEquals(0, CalculatorVariableMemory.value(CalculatorVariable.C).real.compareTo(BigDecimal(third)))
        press(CalculatorKey.CLEAR)
        assertEquals(null, state.recall?.source)
        name(CalculatorVariable.B)
        press(CalculatorKey.ENTER)
        assertEquals("715" + "8".repeat(169), CalculatorDisplayMemory.current())

        // A Y function copies its text, never its value or name; an empty one copies nothing.
        YEqualsMemory.setEquation(0, "X^2-1")
        store(CalculatorVariable.X, "9")
        press(CalculatorKey.Y_EQUALS, CalculatorKey.DOWN, CalculatorKey.DIGIT_3, CalculatorKey.LEFT)
        recallY(CalculatorKey.DIGIT_1)
        assertEquals("X^2-13", YEqualsMemory.equation(1))
        recallY(CalculatorKey.DIGIT_9)
        assertEquals(null, state.recall)
        assertEquals("X^2-13" to "X^2-1", YEqualsMemory.equation(1) to YEqualsMemory.equation(0))
        store(CalculatorVariable.D, "2", "1")
        recall(CalculatorVariable.D)
        assertEquals(CatalogOrigin.GRAPH_EXPRESSION.reason, state.recall?.refusal)
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals("X^2-13", YEqualsMemory.equation(1))

        // Fractions, WINDOW and TBLSET use their own cursor and room.
        press(CalculatorKey.CLEAR)
        dispatchAlpha(controller, CalculatorKey.VARIABLE)
        recall(CalculatorVariable.B)
        assertEquals("15", state.fractionTemplate?.field(0))
        recall(CalculatorVariable.D)
        assertEquals(CatalogOrigin.FRACTION_FIELD.reason, state.recall?.refusal)
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        dispatchSecond(controller, CalculatorKey.STORE)
        dispatchAlpha(controller, CalculatorKey.TRACE)
        press(CalculatorKey.CLEAR)
        assertTrue(state.functionMenu == null && state.recall != null)
        press(CalculatorKey.CLEAR)
        assertEquals("15", state.fractionTemplate?.field(0))
        press(CalculatorKey.CLEAR, CalculatorKey.WINDOW, CalculatorKey.CLEAR)
        dispatchSecond(controller, CalculatorKey.STORE)
        press(CalculatorKey.VARS, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2)
        assertEquals("Xmax", state.recall?.source?.label)
        press(CalculatorKey.ENTER)
        assertEquals("10" to "10", WindowSettingsMemory.value(0) to WindowSettingsMemory.value(1))
        store(CalculatorVariable.E, "1.23456789012345678")
        dispatchSecond(controller, CalculatorKey.WINDOW)
        press(CalculatorKey.CLEAR)
        val start = TableSettingsMemory.value(0)
        recall(CalculatorVariable.E)
        assertTrue(state.recall?.refusal.orEmpty().startsWith("Too long: 19"))
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals(start, TableSettingsMemory.value(0))
        recall(CalculatorVariable.B)
        assertEquals("15", TableSettingsMemory.value(0))

        // Screens without an entry line say so and copy nothing, even without a name.
        press(CalculatorKey.DOWN, CalculatorKey.DOWN)
        listOf(
            { } to CatalogOrigin.TABLE_SETUP_CHOICE,
            { dispatchSecond(controller, CalculatorKey.GRAPH) } to CatalogOrigin.TABLE_VALUE,
            { press(CalculatorKey.MODE) } to CatalogOrigin.NO_ENTRY_LINE,
            { press(CalculatorKey.GRAPH) } to CatalogOrigin.NO_ENTRY_LINE
        ).forEach { (go, origin) ->
            go()
            val view = state.view
            dispatchSecond(controller, CalculatorKey.STORE)
            assertEquals(origin.reason, state.recall?.message)
            name(CalculatorVariable.B)
            press(CalculatorKey.ENTER)
            assertEquals(origin.reason, state.recall?.refusal)
            press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
            assertEquals(null to view, state.recall to state.view)
        }

        // An Ask X cell takes a real value and refuses a complex one.
        TableSettingsMemory.restore("0", "1", TableEntryMode.ASK, TableEntryMode.AUTO)
        press(CalculatorKey.Y_EQUALS)
        dispatchSecond(controller, CalculatorKey.GRAPH)
        recall(CalculatorVariable.D)
        assertEquals(CatalogOrigin.REAL_FIELD.reason, state.recall?.refusal)
        press(CalculatorKey.CLEAR)
        name(CalculatorVariable.A)
        press(CalculatorKey.ENTER)
        assertEquals(null to "-1.5", state.recall to state.table?.entry)
    }

    @Test
    fun recallPromptOwnsItsKeysAndLeavesStoresAndEntryUntouched() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) =
            keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun open() = dispatchSecond(controller, CalculatorKey.STORE)
        fun narration() = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Entry, state.view, controller.effectiveModifierLayer(), state.alphaLocked,
            frame = null, bindings = CalculatorBindingLabels(), recall = state.recall
        ).title
        fun savedFiles() = Files.list(TEST_CONFIG).use { files ->
            files.toList().filter { Files.isRegularFile(it) }
                .associate { it.fileName.toString() to Files.readString(it) }
        }

        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("-1.5"))
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal("8"))
        YEqualsMemory.setEquation(0, "X+1")
        press(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2, CalculatorKey.LEFT)
        val entry = CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition()
        val saved = savedFiles()

        // Only names, their menus, Enter and Clear mean anything; one-shot modifiers are used up.
        open()
        assertEquals(ModifierLayer.NORMAL to null, state.modifier to state.recall?.message)
        press(CalculatorKey.DIGIT_5, CalculatorKey.DELETE, CalculatorKey.LEFT, CalculatorKey.MATH, CalculatorKey.STAT)
        dispatchSecond(controller, CalculatorKey.DIGIT_0)
        open()
        dispatchSecond(controller, CalculatorKey.DELETE)
        dispatchAlpha(controller, CalculatorKey.Y_EQUALS)
        assertTrue(state.recall != null && state.recall?.source == null)
        assertTrue(state.catalog == null && state.functionMenu == null && !state.insertMode)
        assertEquals(CalculatorView.HOME to ModifierLayer.NORMAL, state.view to state.modifier)
        assertTrue("RCL" in narration())

        // The first name stays until Clear, which then leaves the prompt; X has its own key.
        press(CalculatorKey.VARIABLE)
        dispatchAlpha(controller, CalculatorKey.MATH)
        assertEquals("X" to "8", state.recall?.source?.label to state.recall?.message)
        assertTrue("RCL, X, 8" in narration())
        press(CalculatorKey.CLEAR)
        assertTrue(state.recall != null && state.recall?.source == null)
        press(CalculatorKey.CLEAR)
        assertEquals(null, state.recall)
        open()
        press(CalculatorKey.ENTER)
        assertEquals(null, state.recall, "Enter without a name only closes")

        // Menus hand a name back, ignore rows without one, and step back into the prompt.
        open()
        press(CalculatorKey.VARS, CalculatorKey.DIGIT_4)
        assertEquals(CalculatorView.COMPACT_MENU, state.view)
        press(CalculatorKey.RIGHT, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.HOME, state.view)
        assertEquals("Y₁" to "X+1", state.recall?.source?.label to state.recall?.message)
        press(CalculatorKey.CLEAR)
        dispatchSecond(controller, CalculatorKey.STAT)
        press(CalculatorKey.RIGHT, CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.COMPACT_MENU, state.view, "SortA( holds nothing")
        press(CalculatorKey.CLEAR)
        assertTrue(state.recall != null && state.view == CalculatorView.HOME)
        press(CalculatorKey.VARS)
        dispatchAlpha(controller, CalculatorKey.TRACE)
        assertTrue(state.functionMenu != null && state.compactMenu == null)
        assertTrue(controller.dismissTransientOverlay())
        dispatchAlpha(controller, CalculatorKey.MATH)
        assertTrue(controller.dismissTransientOverlay())
        assertTrue(state.recall != null && state.recall?.source == null)
        assertTrue(controller.dismissTransientOverlay())
        assertEquals(null, state.recall)
        assertFalse(controller.dismissTransientOverlay())

        // A-LOCK names a variable, lets Enter finish and stays on.
        dispatchSecond(controller, CalculatorKey.ALPHA)
        assertTrue(state.alphaLocked)
        open()
        press(CalculatorKey.MATH, CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertTrue(state.alphaLocked && state.recall == null)
        state.alphaLocked = false

        // Leaving for another screen or Quit drops the prompt; nothing above edited or saved anything.
        listOf<Pair<() -> Unit, CalculatorView>>(
            { dispatchSecond(controller, CalculatorKey.MODE) } to CalculatorView.HOME,
            { press(CalculatorKey.VARS); dispatchSecond(controller, CalculatorKey.MODE) } to CalculatorView.HOME,
            { press(CalculatorKey.Y_EQUALS) } to CalculatorView.Y_EQUALS,
            { press(CalculatorKey.TRACE) } to CalculatorView.GRAPH
        ).forEach { (leave, view) ->
            open()
            dispatchAlpha(controller, CalculatorKey.MATH)
            leave()
            assertTrue(state.recall == null && state.compactMenu == null)
            assertEquals(view, state.view)
            dispatchSecond(controller, CalculatorKey.MODE)
        }
        assertEquals(entry, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition())
        assertEquals(saved, savedFiles())

        // CATALOG and the error screen keep the key to themselves.
        dispatchSecond(controller, CalculatorKey.DIGIT_0)
        open()
        assertTrue(state.catalog != null && state.recall == null)
        press(CalculatorKey.CLEAR)
        CalculatorDisplayMemory.clearCurrent()
        enter("1/0")
        press(CalculatorKey.ENTER)
        open()
        assertTrue(state.homeError != null && state.recall == null)
    }

    @Test
    fun homeErrorScreenTakesEveryKeyUntilQuitOrGoto() {
        val session = CalculatorSession()
        val controller = session.controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) =
            keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun fail(expression: String) {
            CalculatorDisplayMemory.appendRecalledHistory(expression)
            press(CalculatorKey.ENTER)
            assertTrue(state.homeError != null, expression)
        }
        submitRaw("7")

        fail("1+sqrt(-4)+2")
        assertEquals("ERROR: NONREAL ANSWERS", state.homeError?.title)
        val failed = state.homeError
        // Ignored keys neither edit the entry, switch views nor leave a modifier armed.
        press(
            CalculatorKey.DIGIT_3, CalculatorKey.DELETE, CalculatorKey.RIGHT, CalculatorKey.Y_EQUALS,
            CalculatorKey.GRAPH, CalculatorKey.MODE, CalculatorKey.MATH, CalculatorKey.STAT, CalculatorKey.ON
        )
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_2)
        assertEquals(ModifierLayer.NORMAL, state.modifier)
        press(CalculatorKey.SECOND, CalculatorKey.ENTER, CalculatorKey.ALPHA, CalculatorKey.ENTER)
        controller.dispatchCommand(CalculatorCommand.Backspace)
        controller.dispatchCommand(CalculatorCommand.OpenView(CalculatorView.GRAPH))
        assertTrue(state.homeError === failed)
        assertEquals(CalculatorView.HOME, state.view)
        assertEquals("1+sqrt(-4)+2", CalculatorDisplayMemory.current())
        assertEquals(1, CalculatorDisplayMemory.allSubmitted().size)

        // Down then Enter chooses Goto; the corrected entry is the only one recorded.
        press(CalculatorKey.DOWN)
        assertEquals(HomeErrorOption.GOTO, failed?.selected)
        press(CalculatorKey.UP, CalculatorKey.UP, CalculatorKey.ENTER)
        assertEquals(null, state.homeError)
        assertEquals(10, CalculatorDisplayMemory.cursorPosition())
        press(CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.DELETE, CalculatorKey.ENTER)
        assertEquals(null, state.homeError)
        assertEquals(
            listOf("7" to "7", "1+sqrt(4)+2" to "5"),
            CalculatorDisplayMemory.allSubmitted().map { it.input to it.result }
        )

        // Quit keeps a recallable row without a value, so Ans is still 5.
        listOf<() -> Unit>(
            { press(CalculatorKey.DIGIT_1) },
            { press(CalculatorKey.ENTER) },
            { press(CalculatorKey.CLEAR) },
            { press(CalculatorKey.SECOND, CalculatorKey.MODE) },
            { controller.dispatchCommand(CalculatorCommand.QuitToHome) },
            { assertTrue(controller.dismissTransientOverlay()) }
        ).forEach { quit ->
            fail("Ans/0")
            quit()
            assertEquals(null, state.homeError)
            assertEquals("", CalculatorDisplayMemory.current())
            val row = CalculatorDisplayMemory.allSubmitted().last()
            assertEquals(Triple("Ans/0", "Error", null), Triple(row.input, row.result, row.rawResult))
        }
        assertEquals("6", submitRaw("Ans+1"))
        fail("Ans/0")
        press(CalculatorKey.DIGIT_1, CalculatorKey.UP, CalculatorKey.ENTER)
        assertEquals("", CalculatorDisplayMemory.current(), "An error row cannot be pasted")
        press(CalculatorKey.SECOND, CalculatorKey.ENTER)
        assertEquals("Ans/0", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()

        // A-LOCK does not hide the numbered choices and stays locked.
        fail("5+*3")
        press(CalculatorKey.SECOND, CalculatorKey.ALPHA, CalculatorKey.DIGIT_2)
        assertEquals(null, state.homeError)
        assertEquals(2, CalculatorDisplayMemory.cursorPosition())
        assertTrue(state.alphaLocked)
        press(CalculatorKey.ALPHA)
        CalculatorDisplayMemory.clearCurrent()

        // Goto opens the owning Y= equation; the unsent Home entry waits.
        YEqualsMemory.setEquation(1, "5+1/0-3")
        fail("3+Y₂")
        press(CalculatorKey.DIGIT_2)
        assertEquals(CalculatorView.Y_EQUALS, state.view)
        assertEquals(1 to 5, YEqualsMemory.selectedIndex to YEqualsMemory.cursor(1))
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        assertEquals("3+Y₂", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()

        // An untraced position is announced instead of guessed.
        WindowSettingsMemory.restore(listOf("1/0", "10", "1", "-10", "10", "1", "1", "5/66", "5/33"))
        fail("Xmin+12")
        assertEquals("Goto entry", state.homeError?.label(HomeErrorOption.GOTO))
        press(CalculatorKey.DIGIT_2)
        assertEquals(7, CalculatorDisplayMemory.cursorPosition())
        CalculatorDisplayMemory.clearCurrent()
    }

    @Test
    fun realPowersCountingAndFactorialsMatchTheReferenceFrames() {
        // Simulator frames (OS unknown), linear CLASSIC entry; the guide's EOS table agrees.
        val frames = mapOf(
            "0^2" to "0", "0^.5" to "0", "-2^2" to "-4", "(-2)^2" to "4", "2^-1" to "0.5", "2^3!" to "64",
            "(-1)^1EE13" to "1", "(-1)^1000000000001" to "-1", "1^1EE13" to "1", "0^1EE13" to "0", "(2^3)!" to "40320",
            "5ℂ2+1" to "11", "2+3ℂ2*2" to "8", "2*5ℂ2*3" to "60", "10/5ℂ2" to "1", "5ℂ2^2" to "5",
            "2^3ℂ2" to "28", "4!ℂ2" to "276", "6ℂ3ℂ2" to "190", "6ℂ(3ℂ2)" to "20", "(2+3)ℂ2" to "10",
            "(2)(5)ℂ2" to "20", "5ℂ2(3)" to "30",
            "3ℂ5" to "0", "3ℙ5" to "0", "0ℂ0" to "1", "5ℂ0" to "1", "5ℙ5" to "120", "1000ℂ3" to "166167000",
            "1EE10ℂ2" to "5E19", "69ℙ69" to "1.711224524E98", "1000ℙ33" to "5.863638488E98",
            ".5!" to "0.8862269255", "1.5!" to "1.329340388", "2.5!" to "3.32335097", "-.5!" to "-0.8862269255",
            "(-.5)!" to "1.772453851", "69.5!" to "1.429158828E99", "0!" to "1", "3!!" to "720", "-3!" to "-6",
            "2.5!^2" to "11.04466167", "(1/2)!" to "0.8862269255", "10.5!" to "11899423.08"
        )
        frames.forEach { (expression, expected) -> assertEquals(expected, submitRaw(expression), expression) }
        // MathPrint alone nests this entry; MI-84 keeps its earlier linear reading.
        assertEquals("512", submitRaw("2^3^2"))

        fun raw(expression: String): BigDecimal {
            submitRaw(expression)
            return CalculatorDisplayMemory.allSubmitted().last().rawResult!!
        }
        // Whole results are exact; half factorials are correct to all 34 stored digits.
        assertEquals(BigDecimal("2432902008176640000"), raw("20!"))
        assertEquals(BigDecimal("4999999999950000000000"), raw("1EE11ℂ2"))
        assertEquals(BigDecimal("0.8862269254527580136490837416705726"), raw(".5!"))
        assertEquals(BigDecimal("1.772453850905516027298167483341145"), raw("(-.5)!"))
        assertEquals(BigDecimal("1.429158828303246846573838562651631E+99"), raw("69.5!"))
        assertEquals(BigDecimal("1.272301195695055464182244180377445E+2566"), raw("999.5!"))

        // Oversized counts stop early instead of building the whole product.
        listOf("1EE300ℙ1EE299", "1EE300ℂ(1EE300/2)", "10000ℙ10000").forEach {
            assertEquals("ERROR: OVERFLOW", submitRaw(it), it)
        }
        assertEquals("1", submitRaw("1EE300ℂ1EE300"))
        assertEquals("1E300", submitRaw("1EE300ℂ1"))
        // Additional zero-power and factorial domain boundaries.
        listOf("-0^0", "(0/5)^(3-3)", "(-1)!", "-.25!", "1000.25!", "2^-1ℂ0").forEach {
            assertEquals("ERROR: DOMAIN", submitRaw(it), it)
        }
        assertEquals("ERROR: DIVIDE BY 0", submitRaw("0^-1.0"))

        // Real rules hold in a+bi mode, also beside a complex value.
        selectRectangularComplexMode()
        assertEquals(
            listOf("ERROR: DOMAIN", "ERROR: DOMAIN", "ERROR: DIVIDE BY 0", "10+i", "10"),
            listOf("0^0", "i+0^0", "i+0^-1", "i+5ℂ2", "5ℂ2").map(::submitRaw)
        )
    }

    @Test
    fun hyperbolicFunctionsKeepRelativePrecisionInBothAngleModes() {
        // 24-digit values computed independently with 80-digit decimal exp/ln.
        val references = listOf(
            "sinh(1)" to "1.175201193643801456882382", "sinh(-2.5)" to "-6.050204481039787321450324",
            "sinh(1EE-9)" to "1.000000000000000000166667E-9", "sinh(700)" to "5.071160273675022547276648E+303",
            "cosh(1)" to "1.543080634815243778477906", "cosh(-2.5)" to "6.132289479663686116619852",
            "tanh(.5)" to "4.621171572600097585023185E-1", "tanh(-1)" to "-7.615941559557648881194583E-1",
            "tanh(1EE-9)" to "9.999999999999999996666667E-10", "tanh(18)" to "9.999999999999995360954340E-1",
            "sinh⁻¹(1)" to "8.813735870195430252326093E-1", "sinh⁻¹(-3)" to "-1.818446459232066823483699",
            "sinh⁻¹(1EE-9)" to "9.999999999999999998333333E-10", "sinh⁻¹(.001)" to "9.999998333334083332886905E-4",
            "sinh⁻¹(99999999)" to "19.11382791451231075656116", "sinh⁻¹(100000001)" to "19.11382793451231075656116",
            "sinh⁻¹(1EE50)" to "115.8224018302622295103168",
            "cosh⁻¹(2)" to "1.316957896924816708625046", "cosh⁻¹(1.0000000001)" to "1.414213562361309935782178E-5",
            "cosh⁻¹(1+1EE-20)" to "1.414213562373095048800510E-10", "cosh⁻¹(1EE50)" to "115.8224018302622295103168",
            "tanh⁻¹(.5)" to "5.493061443340548456976226E-1", "tanh⁻¹(1EE-9)" to "1.000000000000000000333333E-9",
            "tanh⁻¹(.001)" to "1.000000333333533333476191E-3",
            "tanh⁻¹(.999999999999)" to "14.16208414824399675881656",
            "tanh⁻¹(1EE-20-1)" to "-23.37242452022042949488603"
        )
        val tolerance = BigDecimal("1E-14")
        fun check() = references.forEach { (expression, reference) ->
            submitRaw(expression)
            val actual = CalculatorDisplayMemory.allSubmitted().last().rawResult!!
            val expected = BigDecimal(reference)
            assertTrue((actual - expected).abs() <= expected.abs() * tolerance, "$expression gave $actual")
        }
        check()
        assertEquals(
            listOf("0", "1", "0", "0", "0", "0", "1", "-1", "1E-10"),
            listOf(
                "sinh(0)", "cosh(0)", "tanh(0)", "sinh⁻¹(0)", "cosh⁻¹(1)", "tanh⁻¹(0)",
                "tanh(1000)", "tanh(-1000)", "sinh(1EE-10)"
            ).map(::submitRaw)
        )
        // Very large inverse-hyperbolic arguments use the asymptotic branch without squaring overflow.
        listOf("sinh⁻¹(1EE300)", "cosh⁻¹(1EE300)").forEach { expr ->
            submitRaw(expr)
            val actual = CalculatorDisplayMemory.allSubmitted().last().rawResult!!
            assertTrue((actual - BigDecimal("691.4686750787736")).abs() <= BigDecimal("1E-11"), "$expr gave $actual")
        }
        selectDegreeMode()
        check()

        // Display rounding (FIX2) rounds visible text while keeping raw precision and Ans intact.
        setField(ModeSettingsMemory, "selectedCategoryIndex", ModeRow.DECIMAL_DISPLAY.ordinal)
        repeat(3) { ModeSettingsMemory.selectNextOption() } // Float -> 0 -> 1 -> 2
        assertEquals("1.18", submitRaw("sinh(1)"))
        val sinhOneRaw = CalculatorDisplayMemory.allSubmitted().last().rawResult!!
        assertTrue((sinhOneRaw - BigDecimal("1.1752011936438015")).abs() <= BigDecimal("1E-14"))
        assertEquals("1175.20", submitRaw("Ans*1000"))
        repeat(3) { ModeSettingsMemory.selectPreviousOption() }

        val invalid = listOf("cosh⁻¹(.5)", "cosh⁻¹(-1)", "tanh⁻¹(1)", "tanh⁻¹(-1)", "tanh⁻¹(2)")
        invalid.forEach { assertEquals("ERROR: DOMAIN", submitRaw(it), it) }
        assertEquals("ERROR: OVERFLOW", submitRaw("cosh(1000)"))
        assertEquals("ERROR: ARGUMENT", submitRaw("sinh(1,2)"))
        selectRectangularComplexMode()
        invalid.forEach { assertEquals("ERROR: DOMAIN", submitRaw(it), it) }
        assertEquals("ERROR: DATA TYPE", submitRaw("sinh(i)"))
        assertEquals("{0 0}", submitRaw("sinh({0,1})-{sinh(0),sinh(1)}"))
        assertEquals("{0 1}", submitRaw("{sinh(0),cosh(0)}"))
    }

    @Test
    fun infixCountingEntryEditsStoresAndReadsBackBesideLegacyPrefixText() {
        val controller = CalculatorController()
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun nPr() = press(CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_2)
        fun nCr() = press(CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_3)
        fun factorial() = press(CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_4)

        // Menu choice after a number, a negative right side, and correction after an error.
        press(CalculatorKey.DIGIT_5); nCr(); press(CalculatorKey.NEGATIVE, CalculatorKey.DIGIT_2)
        assertEquals("5ℂ-2", CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER)
        assertEquals(CalculatorError.DOMAIN, controller.state.homeError?.failure?.error)
        press(CalculatorKey.DIGIT_2)
        assertEquals("5ℂ-2" to 4, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition())
        press(CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.DELETE, CalculatorKey.ENTER)
        assertEquals("10", CalculatorDisplayMemory.allSubmitted().last().result)

        // Overwrite mode completes the number before the sign; only the other sign replaces it.
        press(CalculatorKey.DIGIT_1); nCr(); press(CalculatorKey.DIGIT_3, CalculatorKey.LEFT, CalculatorKey.LEFT)
        press(CalculatorKey.DIGIT_2)
        assertEquals("12ℂ3", CalculatorDisplayMemory.current())
        nPr()
        assertEquals("12ℙ3", CalculatorDisplayMemory.current())
        press(CalculatorKey.RIGHT)
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("12ℙ", CalculatorDisplayMemory.current())
        assertEquals("ERROR: SYNTAX", submitEntry())

        // A blank postfix factorial uses Ans, as the reference does.
        submitRaw("3")
        factorial()
        assertEquals("Ans!", CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER)
        assertEquals("6", CalculatorDisplayMemory.allSubmitted().last().result)

        // The same rules in Y=, WINDOW, TABLE SETUP, ALPHA F2 FUNC, CATALOG and a fraction box.
        press(CalculatorKey.Y_EQUALS); nCr(); press(CalculatorKey.VARIABLE, CalculatorKey.RIGHT, CalculatorKey.DIGIT_2)
        assertEquals("Xℂ2", YEqualsMemory.equation(0))
        assertEquals(10.0, CalculatorDisplayMemory.evaluateForGraph("Y₁", 5.0))
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("Y₁", 5.5))
        press(CalculatorKey.WINDOW, CalculatorKey.DOWN, CalculatorKey.CLEAR, CalculatorKey.DIGIT_5); nPr()
        press(CalculatorKey.DIGIT_2)
        assertEquals("5ℙ2", WindowSettingsMemory.value(1))
        // TABLE SETUP accepts infix counting and hyperbolic entries via CATALOG.
        press(CalculatorKey.SECOND, CalculatorKey.WINDOW, CalculatorKey.CLEAR)
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0, CalculatorKey.PROGRAM) // jump to C (CENTER)
        repeat(9) { press(CalculatorKey.DOWN) } // cosh(
        assertEquals("cosh(", controller.state.catalog?.selected?.name)
        press(CalculatorKey.ENTER, CalculatorKey.DIGIT_0, CalculatorKey.CLOSE_PARENTHESIS)
        assertEquals("cosh(0)", TableSettingsMemory.tblStart())
        // ALPHA F2 (FUNC) offers infix nPr (8), nCr (9) and ! (0).
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        press(CalculatorKey.DIGIT_5, CalculatorKey.ALPHA, CalculatorKey.WINDOW, CalculatorKey.DIGIT_8, CalculatorKey.DIGIT_2)
        assertEquals("5ℙ2", CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER)
        assertEquals("20", CalculatorDisplayMemory.allSubmitted().last().result)
        // CATALOG lists all six hyperbolics at their TI positions and pastes them into Home.
        val catalogNames = CalculatorCatalog.entries.map { it.name }
        assertEquals(187, catalogNames.size)
        assertEquals(listOf("{", "[", "(", "}", "]", ")"), catalogNames.dropWhile { it != "{" }.take(6))
        assertEquals(
            listOf("P►Ry(", "PwrReg", "QuadReg", "QuartReg", "Radian", "rand", "randBin(", "randInt(", "randIntNoRep(", "randM(", "randNorm("),
            catalogNames.dropWhile { it != "P►Ry(" }.take(11)
        )
        listOf(
            listOf("cos(", "cos⁻¹(", "cosh(", "cosh⁻¹("),
            listOf("sin(", "sin⁻¹(", "sinh(", "sinh⁻¹("),
            listOf("tan(", "tan⁻¹(", "tanh(", "tanh⁻¹(")
        ).forEach { group ->
            val indices = group.map { catalogNames.indexOf(it) }
            assertTrue(indices.all { it >= 0 } && indices == indices.sorted(), "CATALOG order $group")
        }
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0, CalculatorKey.LN) // jump to S (seq()
        repeat(8) { press(CalculatorKey.DOWN) } // sinh(
        assertEquals("sinh(", controller.state.catalog?.selected?.name)
        press(CalculatorKey.ADD) // open help
        assertTrue(controller.state.catalog?.helpOpen == true)
        press(CalculatorKey.ENTER, CalculatorKey.DIGIT_1, CalculatorKey.CLOSE_PARENTHESIS, CalculatorKey.ENTER)
        assertEquals("1.175201194", CalculatorDisplayMemory.allSubmitted().last().result)
        val fraction = FractionTemplateState(false, CalculatorView.HOME)
        listOf("ℂ", "5").forEach(fraction::append)
        fraction.moveRight()
        fraction.append("2")
        assertEquals("5ℂ2", fraction.field(0))
        assertEquals("21/2", submitRaw("frac(1,2)+Y₁(1)*0+5ℂ2"))
        assertEquals("Xℂ2", CalculatorRecall.contents(RecallSource.Expression(CalculatorYFunction.Y1))?.text)

        // Files: old prefix rows are untouched, a prefix call after a number still multiplies, and the
        // new sign is saved as itself.
        val displayFile = TEST_CONFIG.resolve("mi84_calc_display_memory.txt")
        val legacyRows = listOf("entry\tnCr(5,2)\t10\t10\t", "entry\t3nPr(5,2)\t60\t60\t", "entry\tnCr(2,3)\tError\t\t")
        Files.write(displayFile, listOf("current\tnCr(5,", "x\t0") + legacyRows, StandardCharsets.UTF_8)
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals("nCr(5,", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        assertEquals(listOf("10", "60", "0", "10"), listOf("nCr(5,2)", "3nPr(5,2)", "nCr(2,3)", "5ℂ2").map(::submitRaw))
        val saved = Files.readAllLines(displayFile, StandardCharsets.UTF_8)
        assertEquals(legacyRows, saved.slice(2..4))
        assertEquals("entry\t5ℂ2\t10\t10\t", saved.last())
        assertEquals("Xℂ2", Files.readAllLines(TEST_CONFIG.resolve("mi84_calc_y_equals_memory.txt"), StandardCharsets.UTF_8).first())
    }

    @Test
    fun infixCountingNotationUsesTheEvaluatorsOperands() {
        fun shown(expression: String, continued: Boolean = false): List<String> = buildList {
            var rest = expression
            var follows = continued
            while (true) {
                val token = MathDisplayTokens.firstIn(rest, follows) as? MathDisplayToken.Combinatoric ?: break
                val left = if (token.leftMissing) "□" else token.leftOperand
                val right = if (token.rightMissing) "□" else token.rightOperand
                add("${rest.substring(0, token.start)}[$left${token.operator}$right]")
                rest = rest.substring(token.endExclusive)
                follows = true
            }
            if (rest.isNotEmpty()) add(rest)
        }
        mapOf(
            "5ℂ2" to listOf("[5C2]"),
            "ℂ" to listOf("[□C□]"),
            "2+ℙ3" to listOf("2+[□P3]"),
            "2*5ℂ2+1" to listOf("2*[5C2]", "+1"),
            "7-5ℂ2" to listOf("7-[5C2]"),
            "-5ℂ-2" to listOf("[-5C-2]"),
            "2^3ℂ4!^2X" to listOf("[2^3C4!^2]", "X"),
            "1.5EE-3ℂAns" to listOf("[1.5EE-3CAns]"),
            "(2)(5)ℂ2" to listOf("(2)[(5)C2]"),
            "6ℂ3ℂ2" to listOf("[6C3]", "[C2]"),
            "sin(5ℂ2)" to listOf("sin([5C2]", ")"),
            "(5ℂ2)ℂ3" to listOf("([5C2]", ")[C3]"),
            "5ℂsqrt(4)" to listOf("[5C]"),
            "L2ℂL1" to listOf("[L2CL1]"),
            "2+L1(2)ℙ@AB+1" to listOf("2+[L1(2)P@AB]", "+1"),
            "{5,6}ℂ{1,2}*2" to listOf("[{5,6}C{1,2}]", "*2"),
            "L*2ℂ2" to listOf("L*[2C2]")
        ).forEach { (expression, expected) ->
            assertEquals(expected, shown(expression).take(expected.size), expression)
        }
        // A cursor beside the sign is drawn in the lowered operand; past the operand it is not.
        val field = MathCursorField.COMBINATORIC_OPERAND
        assertEquals(
            listOf(null, null, field, field, field, null, null),
            (0..6).map { MathDisplayTokens.cursorFieldAt("2+5ℂ2+", it) }
        )
        assertEquals(field, MathDisplayTokens.cursorFieldAt("5ℂ23", 4))
        assertEquals(2, MathDisplayTokens.countingLeftOperandAt("2+15ℂ2", 4))
        assertEquals(null, MathDisplayTokens.countingLeftOperandAt("2+15ℂ2", 5))
    }

    @Test
    fun openErrorsAreNotSavedAndEarlierErrorRowsAreNotRewritten() {
        val displayFile = TEST_CONFIG.resolve("mi84_calc_display_memory.txt")
        val legacyRows = listOf(
            "entry\t8\t8\t8\t",
            "entry\tsqrt(-4)\tError: Syntax\t\t",
            "entry\tln(0)\tFunction result is outside the supported range\t\t"
        )
        Files.write(displayFile, listOf("current\t", "x\t0") + legacyRows, StandardCharsets.UTF_8)
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        val controller = CalculatorController()
        // Neither legacy message can be pasted back as an expression.
        listOf(1, 3).forEach { rowsUp ->
            repeat(rowsUp) { controller.dispatch(CalculatorInputEvent(CalculatorKey.UP)) }
            controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
            assertEquals("", CalculatorDisplayMemory.current())
        }

        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("4"))
        CalculatorDisplayMemory.appendRecalledHistory("Ans/0->A")
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        assertTrue(controller.state.homeError != null)
        assertEquals(BigDecimal("4"), CalculatorVariableMemory.value(CalculatorVariable.A).real)
        assertEquals(
            listOf("current\tAns/0->A", "x\t0") + legacyRows,
            Files.readAllLines(displayFile, StandardCharsets.UTF_8)
        )

        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals(null, CalculatorController().state.homeError)
        assertEquals("Ans/0->A", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        assertEquals("9", submitRaw("Ans+1"))
        assertEquals(legacyRows, Files.readAllLines(displayFile, StandardCharsets.UTF_8).slice(2..4))
    }

    /** Simulator frames: docs/reference/complex-numbers.md. */
    @Test
    fun complexTypeFollowsTheOperandsInEveryMode() {
        // Explicit complex values calculate in every mode and stay complex with a zero part.
        val everywhere = listOf(
            "2+i" to "2+i", "i^2" to "-1+0i", "0i" to "0+0i", "i^0" to "1+0i", "5+0i" to "5+0i",
            "-i" to "-i", "i-i" to "0+0i", "sqrt(-4+0i)" to "2i", "ln(-1+0i)" to "3.141592654i",
            "conj(3-4i)" to "3+4i", "conj(-5)" to "-5", "real(3-4i)" to "3", "imag(3-4i)" to "-4",
            "imag(7)" to "0", "angle(-1)" to "3.141592654", "angle(0)" to "0", "angle(-i)" to "-1.570796327",
            "angle(-1-i)" to "-2.35619449", "abs(3-4i)" to "5", "abs(1+i)=sqrt(2)" to "1",
            "imag(3-4i)>-5" to "1", "iPart(1.5-2.5i)" to "1-2i", "fPart(1.5-2.5i)" to "0.5-0.5i",
            "int(1.5-2.5i)" to "1-3i", "round(1.26+2.34i,1)" to "1.3+2.3i", "round(1,imag(2i))" to "1",
            "(1+2i)^3" to "-11-2i", "(1+i)/(3-4i)" to "-0.04+0.28i", "(0i)^2" to "0+0i", "frac(i,2)" to "1/2i",
            "i^1EE300" to "1+0i", "(-i)^-3" to "-i", "i+5ℂ2" to "10+i", "i+nPr(5,2)" to "20+i",
            "i*3!" to "6i", "i+sinh(0)+gcd(4,6)" to "2+i", "i+remainder(7,4)" to "3+i", "5ℂreal(2+i)" to "10",
            "0^i" to "ERROR: DOMAIN", "(0i)^0" to "ERROR: DOMAIN", "ln(0i)" to "ERROR: DOMAIN",
            "logBASE(i,1)" to "ERROR: DOMAIN", "root(0i,2)" to "ERROR: DOMAIN", "i/0" to "ERROR: DIVIDE BY 0",
            "1/(0i)" to "ERROR: DIVIDE BY 0", "(0i)^-1" to "ERROR: DIVIDE BY 0", "sin(i)" to "ERROR: DATA TYPE",
            "(5+0i)!" to "ERROR: DATA TYPE", "(5+0i)ℂ2" to "ERROR: DATA TYPE", "i^2>0" to "ERROR: DATA TYPE",
            "mixed(1,i,2)" to "ERROR: DATA TYPE", "round(i,2i)" to "ERROR: DATA TYPE",
            "conj(1,2)" to "ERROR: ARGUMENT", "e^(1000+i)" to "ERROR: OVERFLOW",
            "(1+i)^99999" to "ERROR: OVERFLOW", "(1+i)^-99999" to "MI-84: TOO SMALL",
            "(.6+.8i)^1EE16" to "MI-84: NOT SUPPORTED"
        )
        everywhere.forEach { (expression, expected) -> assertEquals(expected, submitRaw(expression), expression) }

        // Real operands need a complex mode for a nonreal answer, whatever surrounds them.
        val dependent = listOf(
            "sqrt(-4)" to "2i", "i+sqrt(-4)" to "3i", "(-4)^.5" to "2i", "(-4)^-.5" to "-0.5i", "ln(-1)" to "3.141592654i",
            "log(-1)" to "1.364376354i", "root(2,-4)" to "2i", "logBASE(8,-2)" to "0.1392609706-0.6311808726i"
        )
        dependent.forEach { (expression, _) ->
            assertEquals("ERROR: NONREAL ANSWERS", submitRaw(expression), expression)
        }
        selectRectangularComplexMode()
        (everywhere + dependent).forEach { (expression, expected) ->
            assertEquals(expected, submitRaw(expression), expression)
        }
        // Real rules answer first, so real roots and real errors do not change with the mode.
        listOf("cubeRoot(-8)" to "-2", "root(3,-8)" to "-2", "(-8)^3" to "-512", "ln(0)" to "ERROR: DOMAIN").forEach {
            assertEquals(it.second, submitRaw(it.first), it.first)
        }
    }

    @Test
    fun complexResultsMatchIndependentHighPrecisionValues() {
        selectRectangularComplexMode()
        // mpmath at 60 digits. Each part may be off by 1E-14 of |re|+|im|.
        val references = listOf(
            Triple("i^i", "0.207879576350761908547", "0"),
            Triple("(2+i)^1.5", "2.567132630728197152107", "2.1424681896703797364"),
            Triple("(2+3i)^(1-i)", "9.20434248861135040244", "-2.844019508370223714603"),
            Triple("(-2)^(1/3+i)", "-0.009187089268109529734164", "0.05366542599834101984371"),
            Triple("e^(1+2i)", "-1.131204383756813638431", "2.471726672004818927617"),
            Triple("10^(2-i)", "-66.82015101903129462423", "-74.39803369574931876584"),
            Triple("ln(3-4i)", "1.609437912434100374601", "-0.9272952180016122324285"),
            Triple("ln(1+1EE-9i)", "4.9999999999999999975e-19", "9.999999999999999996667e-10"),
            Triple("ln(-5)", "1.609437912434100374601", "3.141592653589793238463"),
            Triple("log(-1+i)", "0.1505149978319905976069", "1.023282265381381010614"),
            Triple("logBASE(i,2)", "0", "2.266180070913596904814"),
            Triple("logBASE(8,-2)", "0.1392609706362243841722", "-0.6311808726237906223874"),
            Triple("sqrt(3-4i)", "2.0", "-1.0"),
            Triple("sqrt(-1-1EE-9i)", "4.999999999999999999375e-10", "-1.000000000000000000125"),
            Triple("sqrt(1EE300i-1EE300)", "4.550898605622273413044e+149", "1.09868411346780996604e+150"),
            Triple("root(3,i)", "0.8660254037844386467637", "0.5"),
            Triple("root(4,-16)", "1.414213562373095048802", "1.414213562373095048802"),
            Triple("root(i,2)", "0.7692389013639721265783", "-0.63896127631363480115"),
            Triple("cubeRoot(-8+0i)", "1.0", "1.732050807568877293527"),
            Triple("(1+2i)^-3", "-0.088", "0.016"),
            Triple("(1+i)^100", "-1125899906842624.0", "0"),
            Triple("(1+1EE-9i)^1EE9", "0.540302306138290870683", "0.8414709852286319989815"),
            Triple("(.1+.2i)^7", "0.0000029", "0.0000278"),
            Triple("(1+i)/(3-4i)", "-0.04", "0.28"),
        )
        references.forEach { (expression, real, imaginary) ->
            submitRaw(expression)
            val entry = CalculatorDisplayMemory.allSubmitted().last()
            assertEquals(expression, entry.input)
            val expected = CalculatorScalarValue(BigDecimal(real), BigDecimal(imaginary))
            val limit = (expected.real.abs() + expected.imaginaryPart.abs()) * BigDecimal("1E-14")
            assertTrue((entry.rawResult!! - expected.real).abs() <= limit, "$expression real ${entry.rawResult}")
            assertTrue(
                (entry.rawImaginaryResult!! - expected.imaginaryPart).abs() <= limit,
                "$expression imaginary ${entry.rawImaginaryResult}"
            )
        }
        // The small real part of these is not lost beside the imaginary one.
        listOf("ln(1+1EE-9i)" to "5E-19", "sqrt(-1-1EE-9i)" to "5E-10").forEach { (expression, real) ->
            submitRaw(expression)
            val error = CalculatorDisplayMemory.allSubmitted().last().rawResult!! / BigDecimal(real) - BigDecimal.ONE
            assertTrue(error.abs() < BigDecimal("1E-14"), "$expression $error")
        }
    }

    @Test
    fun polarModeAndConversionsChangeOnlyTheShownText() {
        val rawParts = { CalculatorDisplayMemory.allSubmitted().last().let { it.rawResult to it.rawImaginaryResult } }
        assertEquals("1.414213562e^(0.7853981634i)", submitRaw("1+i►Polar"))
        assertEquals(BigDecimal.ONE to BigDecimal.ONE, rawParts())
        assertEquals("1+i", submitRaw("Ans"))
        assertEquals("1+i", submitRaw("Ans►Rect"))
        listOf("5►Polar", "sqrt(4)►Rect").forEach {
            assertEquals("ERROR: DATA TYPE", submitRaw(it), it)
        }
        assertEquals("ERROR: NONREAL ANSWERS", submitRaw("sqrt(-4)►Polar"))
        assertEquals("MI-84: LIST FORM", submitRaw("{1+i}►Polar"))

        selectComplexMode("re^(θi)")
        val polar = listOf(
            "2i" to "2e^(1.570796327i)", "i^2" to "1e^(3.141592654i)", "0i" to "0e^(0i)", "5+0i" to "5e^(0i)",
            "-5+0i" to "5e^(3.141592654i)", "1-i" to "1.414213562e^(-0.7853981634i)",
            "sqrt(-4)" to "2e^(1.570796327i)", "e^(2πi)" to "1e^(0i)",
            "5" to "5", "cubeRoot(-8)" to "-2", "abs(3+4i)" to "5", "real(3+4i)" to "3"
        )
        polar.forEach { (expression, text) -> assertEquals(text, submitRaw(expression), expression) }
        assertEquals("1+i", submitRaw("1+i►Rect"))
        // A tiny part is kept in the value and its angle; residue below Double precision is only hidden.
        assertEquals("1e^(1E-14i)", submitRaw("1+1EE-14i"))
        assertEquals("1+1E-14i", submitRaw("Ans►Rect"))
        assertEquals("1+0i", submitRaw("1+1EE-30i►Rect"))
        assertEquals("1E-30", submitRaw("imag(Ans)"))

        // Each part follows the number display, and θ follows the angle unit.
        selectDegreeMode()
        assertEquals("1.414213562e^(45i)", submitRaw("1+i"))
        assertEquals("90", submitRaw("angle(i)"))
        assertEquals("1e^(180i)", submitRaw("i^2"))
        // Complex exponents and logarithms stay in radians, as the guide says; the simulator reports DOMAIN.
        assertEquals("1e^(180i)", submitRaw("e^(πi)"))
        assertEquals("3.141592654i", submitRaw("ln(-1)►Rect"))
        selectNumberDisplay("Sci", "2")
        assertEquals("1.41E0e^(4.50E1i)", submitRaw("1+i"))
        selectNumberDisplay("Normal", "2")
        assertEquals("1.41e^(-135.00i)", submitRaw("-1-i"))
        assertEquals("-1.00+0.00i", submitRaw("i^2►Rect"))
        assertEquals("re^(θi)", ModeSettingsMemory.selectedOption(ModeRow.COMPLEX_FORMAT), "Conversions leave MODE alone")

        // Recalling a polar row inserts rectangular text, which means the same in either angle unit.
        submitRaw("1EE-5-sqrt(2)i")
        val line = CalculatorDisplayMemory.historyLineFromNewest(1)!!
        assertEquals("1EE-5-1.414213562i", CalculatorDisplayMemory.editableTextForHistoryLine(line))
    }

    @Test
    fun complexTypeAndRawPartsSurviveStoresRecallReloadAndFailedEntries() {
        val variableFile = TEST_CONFIG.resolve("mi84_calc_scalar_variables.txt")
        submitRaw("i^2->A")
        submitRaw("1/3-2i/3->B")
        assertEquals("0+0i", submitRaw("A+1"))
        assertEquals("i", submitRaw("A^.5"))
        assertEquals("-1+0i", CalculatorRecall.contents(RecallSource.Scalar(CalculatorVariable.A))!!.text)
        assertEquals(RecallKind.COMPLEX, CalculatorRecall.contents(RecallSource.Scalar(CalculatorVariable.A))!!.kind)
        submitRaw("Ans*0")
        assertEquals("0i", submitRaw("Ans->C").let {
            CalculatorRecall.contents(RecallSource.Scalar(CalculatorVariable.C))!!.text
        })

        val stored = Files.readAllLines(variableFile, StandardCharsets.UTF_8)
        assertTrue("A\t-1\t0" in stored, stored.toString())
        // Rejected conversions, targets and types leave every store as it was.
        listOf("i►Polar->A", "i->A►Polar", "i->L1", "sin(i)->A", "sqrt(-1)->A").forEach {
            assertTrue(submitRaw(it).startsWith("ERROR"), it)
        }
        assertEquals(stored, Files.readAllLines(variableFile, StandardCharsets.UTF_8))

        // Older files hold real values with an empty field and complex ones with nonzero parts.
        Files.write(variableFile, listOf("A\t-1\t0", "B\t2.50\t", "D\t1.5\t-2"), StandardCharsets.UTF_8)
        resetVariableMemory()
        invokePrivateNoArg(CalculatorVariableMemory, "load")
        assertEquals(listOf("-1+0i", "2.5", "1.5-2i"), listOf("A", "B", "D").map(::submitRaw))
        val history = CalculatorDisplayMemory.allSubmitted()
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals(history, CalculatorDisplayMemory.allSubmitted())
        assertEquals("1.5+2i", submitRaw("conj(Ans)"))

        // A graph or table point needs a real result, however it was reached.
        assertEquals(2.5, CalculatorDisplayMemory.evaluateForGraph("abs(X+D)", 0.0))
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("X+D", 0.0))
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("imag(sqrt(X))", -4.0))
        selectRectangularComplexMode()
        assertEquals(2.0, CalculatorDisplayMemory.evaluateForGraph("imag(sqrt(X))", -4.0))
    }

    @Test
    fun complexMenuAndCatalogPasteTheSameTokensAndConversionsStartFromAns() {
        val controller = CalculatorController()
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun complexMenu(row: CalculatorKey) = press(CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.RIGHT, row)
        listOf(
            CalculatorKey.DIGIT_1 to "conj(", CalculatorKey.DIGIT_2 to "real(", CalculatorKey.DIGIT_3 to "imag(",
            CalculatorKey.DIGIT_4 to "angle(", CalculatorKey.DIGIT_5 to "abs(", CalculatorKey.DIGIT_6 to "►Rect",
            CalculatorKey.DIGIT_7 to "►Polar"
        ).forEach { (key, text) ->
            complexMenu(key)
            assertEquals(text, CalculatorDisplayMemory.current())
            assertEquals(CalculatorView.HOME, controller.state.view)
            press(CalculatorKey.LEFT)
            assertEquals(0 to text.length, CalculatorDisplayMemory.cursorPosition() to CalculatorDisplayMemory.cursorTokenLength())
            press(CalculatorKey.DELETE)
            assertEquals("", CalculatorDisplayMemory.current())
        }
        submitRaw("2i")
        complexMenu(CalculatorKey.DIGIT_7)
        assertEquals("Ans►Polar", CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER)
        assertEquals("2e^(1.570796327i)", CalculatorDisplayMemory.allSubmitted().last().result)

        // Conversions need a complex value; the helpers return real ones.
        val entries = CalculatorCatalog.entries.associateBy { it.name }
        listOf("►Rect", "►Polar", "i").forEach { assertEquals(CatalogNeed.COMPLEX, entries.getValue(it).need, it) }
        listOf("conj(", "real(", "imag(", "angle(").forEach {
            assertEquals(CatalogNeed.REAL, entries.getValue(it).need, it)
            assertEquals("Takes real or complex values.", entries.getValue(it).accepts, it)
        }
        val names = CalculatorCatalog.entries.map { it.name }
        listOf(
            listOf("and", "angle(", "Ans"), listOf("augment(", "a+bi", "binomcdf(", "binompdf(", "CENTER", "χ²cdf(", "χ²pdf(", "CLASSIC", "ClrDraw", "ClrList", "conj(", "cos("), listOf("i", "identity(", "imag(", "invBinom(", "int("),
            listOf("or", "Param", "piecewise("), listOf("Polar", "►Polar", "PolarGC", "prod("), listOf("randNorm(", "re^θi", "Real", "real(", "►Rect", "RectGC", "ref(", "remainder(", "RIGHT", "round(", "*row(", "row+(", "*row+(", "rowSwap(", "rref(", "R►Pr("), listOf("cumSum(", "►Dec", "Degree", "det(", "DiagnosticOff", "DiagnosticOn", "dim(", "►DMS", "e"), listOf(",", "'", "\"", "π"),
            listOf("Fcdf(", "►F↔D", "Fill(", "Fix", "Float", "fMax(", "fMin(", "fnInt(", "FnOff", "FnOn", "fPart(", "Fpdf(", "►Frac", "Full", "Func", "gcd(", "geometcdf(", "geometpdf(", "G-T", "Horiz", "i"), listOf("n/d", "nDeriv(", "►n/d↔Un/d", "Normal", "normalcdf(", "normalpdf(", "not("),
            listOf("invBinom(", "int(", "invNorm(", "invT(", "iPart(", "lcm(", "LEFT"), listOf("poissoncdf(", "poissonpdf(", "Polar"), listOf("tcdf(", "tpdf(", "Un/d"),
            listOf("sum(", "Σ(", "tan("), listOf("Sci", "seq(", "Shadeχ²(", "ShadeF(", "ShadeNorm(", "Shade_t(", "sin("), listOf("sinh⁻¹(", "SinReg", "solve(", "SortA("), listOf("ln(", "LnReg", "log("), listOf("cosh⁻¹(", "CubicReg", "cumSum("), listOf("median(", "Med-Med", "min("),
            listOf("ΔList(", "List►matr(", "ln("), listOf("MATHPRINT", "Matr►list(", "max("), listOf("e^(", "EE", "Eng"), listOf("Radian", "rand"), listOf("!", "°", "ʳ", "ᵀ")
        ).forEach { assertTrue(Collections.indexOfSubList(names, it) >= 0, it.toString()) }
        listOf("►Frac", "►Dec", "►F↔D", "►n/d↔Un/d", "►DMS").forEach {
            assertEquals(CatalogNeed.ANSWER_DISPLAY, entries.getValue(it).need, it)
            // Its letters and slash are one token for the cursor.
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory("Ans+-5$it")
            CalculatorDisplayMemory.backspaceAtCursor()
            assertEquals("Ans+-5", CalculatorDisplayMemory.current())
        }
        CalculatorDisplayMemory.clearCurrent()
    }

    @Test
    fun complexMenuInsertsHelpersAtItsOriginAndConversionsOnlyOnHome() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun complexMenu() = press(CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.RIGHT)
        fun chooseInCatalog(name: String) {
            dispatchSecond(controller, CalculatorKey.DIGIT_0)
            state.catalog!!.move(CalculatorCatalog.entries.indexOfFirst { it.name == name })
            press(CalculatorKey.ENTER)
        }
        fun situation() = listOf(
            state.view, state.compactMenu, state.catalog, state.modifier, state.alphaLocked, state.insertMode,
            CalculatorDisplayMemory.current(), CalculatorDisplayMemory.cursorPosition(),
            YEqualsMemory.selectedIndex, YEqualsMemory.equation(0), YEqualsMemory.cursor(0),
            WindowSettingsMemory.selectedIndex, WindowSettingsMemory.value(0), WindowSettingsMemory.cursor(0),
            TableSettingsMemory.selectedIndex, TableSettingsMemory.value(0), TableSettingsMemory.cursor(0),
            state.listEditor?.run { listOf(selectedListIndex, selectedRowIndex, entry, entryCursor) },
            state.table?.run { listOf(selectedColumnIndex, selectedRowIndex, entry, entryCursor) },
            state.fractionTemplate?.run {
                listOf(this, targetView, selectedFieldIndex, field(0), field(1), cursor(0), cursor(1))
            }
        )

        fun entryLine(): Pair<String, Int> = state.fractionTemplate?.run { field(selectedFieldIndex) to cursor(selectedFieldIndex) }
            ?: when (state.view) {
                CalculatorView.HOME -> CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition()
                CalculatorView.Y_EQUALS -> YEqualsMemory.equation(0) to YEqualsMemory.cursor(0)
                CalculatorView.WINDOW -> WindowSettingsMemory.value(0) to WindowSettingsMemory.cursor(0)
                CalculatorView.TABLE_SETUP -> TableSettingsMemory.value(0) to TableSettingsMemory.cursor(0)
                CalculatorView.LIST_EDITOR -> state.listEditor!!.run { entry to entryCursor }
                CalculatorView.TABLE -> state.table!!.run { entry to entryCursor }
                else -> error("${state.view} has no entry line")
            }

        val origins = listOf<Pair<CatalogOrigin, () -> Unit>>(
            CatalogOrigin.GRAPH_EXPRESSION to {
                press(CalculatorKey.Y_EQUALS, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2, CalculatorKey.LEFT)
            },
            CatalogOrigin.FRACTION_FIELD to {
                dispatchAlpha(controller, CalculatorKey.VARIABLE)
                press(CalculatorKey.DIGIT_3, CalculatorKey.DOWN, CalculatorKey.DIGIT_4, CalculatorKey.DIGIT_5, CalculatorKey.LEFT)
            },
            CatalogOrigin.GRAPH_EXPRESSION to { press(CalculatorKey.WINDOW, CalculatorKey.DIGIT_6) },
            CatalogOrigin.REAL_FIELD to {
                dispatchSecond(controller, CalculatorKey.WINDOW)
                press(CalculatorKey.DIGIT_8)
            },
            CatalogOrigin.TABLE_SETUP_CHOICE to { press(CalculatorKey.DOWN, CalculatorKey.DOWN) },
            CatalogOrigin.TABLE_VALUE to { dispatchSecond(controller, CalculatorKey.GRAPH) },
            CatalogOrigin.REAL_FIELD to {
                TableSettingsMemory.restore("0", "1", TableEntryMode.ASK, TableEntryMode.AUTO)
                press(CalculatorKey.Y_EQUALS)
                dispatchSecond(controller, CalculatorKey.GRAPH)
                press(CalculatorKey.DIGIT_9)
                assertEquals("9", state.table?.entry)
            },
            CatalogOrigin.LIST_CELL to {
                press(CalculatorKey.STAT, CalculatorKey.ENTER, CalculatorKey.DIGIT_7)
                assertEquals("7", state.listEditor?.entry)
            },
            CatalogOrigin.LIST_HEADER to { press(CalculatorKey.CLEAR, CalculatorKey.UP) },
            CatalogOrigin.NO_ENTRY_LINE to { press(CalculatorKey.MODE) },
            CatalogOrigin.FRACTION_FIELD to {
                dispatchSecond(controller, CalculatorKey.MODE)
                dispatchAlpha(controller, CalculatorKey.VARIABLE)
                press(CalculatorKey.DIGIT_2)
            }
        )
        press(CalculatorKey.DIGIT_4, CalculatorKey.DIGIT_2, CalculatorKey.LEFT)
        origins.forEach { (origin, go) ->
            go()
            val before = situation()
            val edited = before.drop(6).dropLast(1)
            complexMenu()
            // A second MATH press must not turn the origin into Home.
            complexMenu()
            val menu = state.compactMenu!!
            assertEquals(origin, menu.origin)
            val readOnly = origin.accepts.isEmpty() && origin != CatalogOrigin.NO_ENTRY_LINE
            val rows = menu.selectedTab.items
            assertEquals(if (readOnly) rows else rows.takeLast(2), rows.filter(menu::refuses), origin.name)
            val attempts = listOf(
                { if (readOnly) press(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_5) },
                { press(CalculatorKey.DIGIT_6) }, { press(CalculatorKey.ENTER) }, { press(CalculatorKey.DIGIT_7) },
                { controller.dispatchCommand(CalculatorCommand.Digit('6')) },
                { controller.dispatchCommand(CalculatorCommand.Enter) }
            )
            attempts.forEach { attempt ->
                attempt()
                assertEquals(CalculatorView.COMPACT_MENU to menu, state.view to state.compactMenu)
                assertEquals(edited, situation().drop(6).dropLast(1), origin.name)
            }
            press(CalculatorKey.CLEAR)
            assertEquals(before, situation(), "$origin after MATH")
            complexMenu()
            assertTrue(controller.dismissTransientOverlay())
            assertEquals(before, situation(), "$origin after Escape")

            listOf("►Rect", "►Polar").forEach { name ->
                chooseInCatalog(name)
                assertEquals(origin to origin.reason, state.catalog?.origin to state.catalog?.refusal)
                press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
                assertEquals(before, situation(), "$origin after CATALOG $name")
            }
            // The fraction conversions follow the same origins from MATH, F1 and CATALOG.
            fun mathTab(tab: Int) = press(CalculatorKey.MATH, *Array(tab) { CalculatorKey.RIGHT })
            fun shortcut() = dispatchAlpha(controller, CalculatorKey.Y_EQUALS)
            listOf<() -> Unit>(
                { mathTab(0); press(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2) },
                { mathTab(1); state.compactMenu!!.selectHotkey("A"); press(CalculatorKey.ENTER, CalculatorKey.DOWN, CalculatorKey.ENTER) },
                { mathTab(4); press(CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_4) },
                { shortcut(); press(CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_4) },
                { dispatchSecond(controller, CalculatorKey.APPS); press(CalculatorKey.DIGIT_4) },
                { complexMenu(); shortcut(); press(CalculatorKey.ENTER.takeIf { origin.menuFractionRefusal() != null } ?: CalculatorKey.DIGIT_4) }
            ).forEach { attempt ->
                attempt()
                assertTrue(state.compactMenu != null || state.functionMenu != null, origin.name)
                assertEquals(edited, situation().drop(6).dropLast(1), origin.name)
                assertTrue(controller.dismissTransientOverlay())
                assertEquals(before, situation(), "$origin after a fraction menu")
            }
            listOf("►Frac", "►Dec", "►F↔D", "►n/d↔Un/d", "►DMS").forEach { name ->
                chooseInCatalog(name)
                assertEquals(origin, state.catalog?.origin)
                assertTrue(state.catalog?.refusal != null, name)
                press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
                assertEquals(before, situation(), "$origin after CATALOG $name")
            }
            // The n/d key keeps an open box and never opens one where it cannot be entered.
            if (origin.menuFractionRefusal() != null) {
                dispatchAlpha(controller, CalculatorKey.VARIABLE)
                assertEquals(before, situation(), "$origin after ALPHA n/d")
            }
            // F2 pastes at the origin's cursor.
            if (origin.accepts.isNotEmpty()) {
                state.insertMode = true
                val (text, cursor) = entryLine()
                dispatchAlpha(controller, CalculatorKey.WINDOW)
                press(CalculatorKey.DIGIT_1)
                assertEquals(text.take(cursor) + "abs(" + text.drop(cursor) to cursor + 4, entryLine(), origin.name)
                controller.dispatchCommand(CalculatorCommand.Backspace)
                state.insertMode = false
                assertEquals(before, situation(), "$origin after F2")
                // The minute row and the seconds key write at the same place.
                listOf<Pair<String, () -> Unit>>(
                    "'" to { dispatchSecond(controller, CalculatorKey.APPS); press(CalculatorKey.DIGIT_2) },
                    "\"" to { dispatchAlpha(controller, CalculatorKey.ADD) }
                ).forEach { (mark, enter) ->
                    state.insertMode = true
                    enter()
                    assertEquals(text.take(cursor) + mark + text.drop(cursor) to cursor + 1, entryLine(), origin.name)
                    controller.dispatchCommand(CalculatorCommand.Backspace)
                    state.insertMode = false
                    assertEquals(before, situation(), "$origin after $mark")
                }
            }

            // CATALOG over MATH still answers for the screen below both.
            complexMenu()
            chooseInCatalog("►Polar")
            assertEquals(origin, state.catalog?.origin)
            press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
            assertEquals(before, situation(), "$origin after CATALOG over MATH")

            // Every helper goes to the entry line MATH was opened over, at its cursor.
            if (origin.accepts.isNotEmpty()) {
                state.insertMode = true
                val (text, cursor) = entryLine()
                listOf(
                    CalculatorKey.DIGIT_1 to "conj(", CalculatorKey.DIGIT_2 to "real(", CalculatorKey.DIGIT_3 to "imag(",
                    CalculatorKey.DIGIT_4 to "angle(", CalculatorKey.DIGIT_5 to "abs("
                ).forEach { (key, token) ->
                    complexMenu()
                    press(key)
                    assertEquals(
                        text.take(cursor) + token + text.drop(cursor) to cursor + token.length,
                        entryLine(),
                        origin.name
                    )
                    controller.dispatchCommand(CalculatorCommand.Backspace)
                    state.insertMode = false
                    assertEquals(before, situation(), "$origin after $token")
                    state.insertMode = true
                }
                state.insertMode = false
            }
        }

        // The helpers calculate a real result in each kind of field; Home and the other fields keep their text.
        // The negative key negates a whole cell entry there, so the operand is written 0-9.
        fun imaginaryRootOfMinusNine() {
            complexMenu()
            press(CalculatorKey.DIGIT_3, CalculatorKey.SECOND, CalculatorKey.SQUARE, CalculatorKey.DIGIT_0)
            press(CalculatorKey.SUBTRACT, CalculatorKey.DIGIT_9)
            press(CalculatorKey.CLOSE_PARENTHESIS, CalculatorKey.CLOSE_PARENTHESIS)
        }
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals(null, state.fractionTemplate)
        selectRectangularComplexMode()
        val home = CalculatorDisplayMemory.current()
        val equation = YEqualsMemory.equation(0)
        press(CalculatorKey.Y_EQUALS)
        dispatchSecond(controller, CalculatorKey.GRAPH)
        press(CalculatorKey.CLEAR)
        imaginaryRootOfMinusNine()
        press(CalculatorKey.ENTER)
        assertEquals(listOf(BigDecimal(3)), state.table!!.askedXValues.map { it.stripTrailingZeros() })
        val listName = CalculatorListMemory.names()[state.listEditor!!.selectedListIndex]
        val list = CalculatorListMemory.value(listName)!!
        press(CalculatorKey.STAT, CalculatorKey.ENTER, CalculatorKey.DOWN, CalculatorKey.CLEAR)
        imaginaryRootOfMinusNine()
        press(CalculatorKey.ENTER)
        assertEquals(3.0, CalculatorListMemory.value(listName)!!.values.first().real.toDouble(), listName)
        CalculatorListMemory.set(listName, list)
        assertEquals(home to equation, CalculatorDisplayMemory.current() to YEqualsMemory.equation(0))
        dispatchSecond(controller, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()
        dispatchAlpha(controller, CalculatorKey.VARIABLE)
        complexMenu()
        press(CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_3, CalculatorKey.CLOSE_PARENTHESIS, CalculatorKey.DOWN)
        complexMenu()
        press(CalculatorKey.DIGIT_5, CalculatorKey.DIGIT_0, CalculatorKey.SUBTRACT, CalculatorKey.DIGIT_6, CalculatorKey.CLOSE_PARENTHESIS)
        press(CalculatorKey.ENTER, CalculatorKey.ENTER)
        assertEquals(0.5, CalculatorDisplayMemory.allSubmitted().last().rawResult?.toDouble())

        // Other menus share the rule: a value or list name is taken, a list command or fraction is refused.
        dispatchAlpha(controller, CalculatorKey.VARIABLE)
        val fraction = state.fractionTemplate
        press(CalculatorKey.VARS, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_1)
        assertEquals("Xmin", state.fractionTemplate?.field(0))
        val refusing = listOf<() -> Unit>(
            { dispatchSecond(controller, CalculatorKey.STAT); press(CalculatorKey.RIGHT, CalculatorKey.DIGIT_1) },
            { press(CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_1) }
        )
        refusing.forEach { choose ->
            choose()
            assertEquals(CalculatorView.COMPACT_MENU, state.view)
            press(CalculatorKey.CLEAR)
            assertEquals(fraction to "Xmin", state.fractionTemplate to state.fractionTemplate?.field(0))
        }
        dispatchSecond(controller, CalculatorKey.MODE)

        // In Y= the real result of a helper is graphed.
        selectRectangularComplexMode()
        press(CalculatorKey.Y_EQUALS, CalculatorKey.CLEAR)
        complexMenu()
        assertFalse(state.compactMenu!!.selectedTab.items.take(5).any(state.compactMenu!!::refuses))
        press(CalculatorKey.DIGIT_3)
        assertEquals(CalculatorView.Y_EQUALS to "imag(", state.view to YEqualsMemory.equation(0))
        assertEquals(2.0, CalculatorDisplayMemory.evaluateForGraph("imag(sqrt(X)", -4.0))

        // Home takes both conversions from either route, also after a second MATH press.
        dispatchSecond(controller, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()
        listOf<Pair<() -> Unit, String>>(
            { complexMenu(); press(CalculatorKey.DIGIT_7) } to "2e^(1.570796327i)",
            { complexMenu(); complexMenu(); press(CalculatorKey.DIGIT_6) } to "2i",
            { chooseInCatalog("►Polar") } to "2e^(1.570796327i)",
            { chooseInCatalog("►Rect") } to "2i"
        ).forEach { (convert, result) ->
            CalculatorDisplayMemory.appendRecalledHistory("2i")
            convert()
            press(CalculatorKey.ENTER)
            assertEquals(CalculatorView.HOME to result, state.view to CalculatorDisplayMemory.allSubmitted().last().result)
        }
    }

    /** [tolerance] is null where the answer must be exact. */
    private fun assertCalculates(expression: String, expected: Double, tolerance: Double? = null) {
        val outcome = calculate(expression)
        val value = assertIs<HomeOutcome.Succeeded>(outcome, "$expression: $outcome").result.scalarOrNull()?.realOrNull()!!
        if (tolerance == null) assertEquals(0, BigDecimal(expected.toString()).compareTo(value), "$expression = $value")
        else assertEquals(expected, value.toDouble(), tolerance, expression)
    }

    private fun assertFails(expression: String, error: CalculatorError, position: Int?) {
        val failure = assertIs<HomeOutcome.Failed>(calculate(expression), expression).failure
        val location = position?.let(CalculatorErrorLocation::Entry) ?: CalculatorErrorLocation.Unknown
        assertEquals(error to location, failure.error to failure.location, expression)
    }

    /** Calculates like Home does, but without the length of its entry line or a store. */
    private fun calculate(expression: String): HomeOutcome =
        HomeCalculation(expression, CalculatorDisplayMemory.snapshot()).run()

    @Test
    fun boundFunctionsMatchAnalyticValuesAndTheReferenceFrames() {
        // nDeriv is the symmetric quotient itself, so these are exact and equal the reference digits.
        mapOf(
            "nDeriv(X^2,X,3)" to 6.0, "nDeriv(X^3,X,2)" to 12.000001, "nDeriv(X^3,X,2,1)" to 13.0,
            "nDeriv(X^3,X,2,.1)" to 12.01, "nDeriv(X^3,X,2,-1)" to 13.0, "nDeriv(abs(X),X,0)" to 0.0,
            "nDeriv(X^-1,X,0)" to 1000000.0, "nDeriv(5,X,1)" to 0.0
        ).forEach { (expression, value) -> assertCalculates(expression, value) }
        assertCalculates("nDeriv(sin(X),X,0)", Math.sin(0.001) / 0.001, 1e-12)
        assertCalculates("nDeriv(e^(X),X,1)", Math.E * Math.sinh(0.001) / 0.001, 1e-11)

        // Polynomials up to degree 22 are exact for the rule; the others are analytic integrals.
        mapOf(
            "fnInt(X^2,X,0,3)" to 9.0, "fnInt(X^2,X,3,0)" to -9.0, "fnInt(X^2,X,2,2)" to 0.0,
            "fnInt(X^3-X,X,-1,1)" to 0.0, "fnInt(2,X,-1,4)" to 10.0, "fnInt(X^9,X,0,1)" to 0.1
        ).forEach { (expression, value) -> assertCalculates(expression, value) }
        listOf(
            Triple("fnInt(sin(X),X,0,π)", 2.0, 1e-10), Triple("fnInt(X^-1,X,1,2)", Math.log(2.0), 1e-10),
            Triple("fnInt(4/(1+X^2),X,0,1)", Math.PI, 1e-10), Triple("fnInt(e^(-X^2),X,-10,10)", Math.sqrt(Math.PI), 1e-10),
            Triple("fnInt(abs(X),X,-1,2)", 2.5, 1e-9), Triple("fnInt(sin(100X),X,0,1)", (1 - Math.cos(100.0)) / 100, 1e-10),
            // Endpoint singularities need the adaptive part; the default tolerance is 1E-5.
            Triple("fnInt(sqrt(X),X,0,1)", 2 / 3.0, 1e-9), Triple("fnInt(1/sqrt(X),X,0,1)", 2.0, 1e-5),
            Triple("fnInt(ln(X),X,0,1)", -1.0, 1e-5), Triple("fnInt(int(X),X,0,5.5)", 12.5, 1e-5),
            // A long range must not be mistaken for one where nothing happens.
            Triple("fnInt(1/X^2,X,1,1EE99)", 1.0, 1e-9), Triple("fnInt(1/(1+X^2),X,-1EE9,1EE9)", Math.PI, 1e-8),
            Triple("fnInt(X^2,X,0,3,.1)", 9.0, 0.1)
        ).forEach { (expression, value, tolerance) -> assertCalculates(expression, value, tolerance) }

        mapOf(
            "Σ(X,X,1,5)" to 15.0, "Σ(X^2,X,1,10)" to 385.0, "Σ(X,X,5,5)" to 5.0, "Σ(X,X,-2,3)" to 3.0,
            // Steps of one from the start; the end only limits it.
            "Σ(X,X,1.5,4)" to 7.5, "Σ(X,X,1,4.5)" to 10.0, "Σ(X,X,.5,2.5)" to 4.5, "Σ(3,X,1,1000)" to 3000.0
        ).forEach { (expression, value) -> assertCalculates(expression, value) }

        selectDegreeMode()
        assertCalculates("nDeriv(sin(X),X,60)", Math.sin(Math.toRadians(0.001)) / 0.002, 1e-10)
        assertCalculates("fnInt(sin(X),X,0,180)", 360 / Math.PI, 1e-8)
    }

    @Test
    fun boundVariablesHideStoredOnesOnlyInsideTheirExpression() {
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal(7))
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal(2))
        YEqualsMemory.setEquation(0, "A*X^2")
        YEqualsMemory.setEquation(1, "fnInt(X,X,0,X)")
        mapOf(
            // Values, bounds and everything after the call use the outer X.
            "2nDeriv(X^2,X,1)X" to 28.0, "nDeriv(X^2,X,X)+X" to 21.0, "Σ(X,X,1,X)" to 28.0,
            "nDeriv(nDeriv(X^3,X,X),X,2)" to 12.0, "Σ(A+X,A,1,X)" to 77.0,
            "Σ(X,X,1,Σ(Y,Y,1,3))" to 21.0, "fnInt(X,X,0,fnInt(Y,Y,0,2))" to 2.0,
            "fnInt(Σ(θ*X,θ,1,3),X,0,1)" to 3.0, "Σ(fnInt(X,X,0,A),A,1,3)" to 7.0,
            // Named expressions see the binding of the call around them.
            "nDeriv(Y₁,X,3)" to 12.0, "nDeriv(Y1,A,3)" to 49.0, "fnInt(Y₁,X,0,3)" to 18.0, "Y₂" to 24.5,
            "fnInt(X,X,0,Xmax)" to 50.0
        ).forEach { (expression, value) -> assertCalculates(expression, value) }

        // A sequence variable is bound the same way, also through a Y function.
        fun list(expression: String) =
            (assertIs<HomeOutcome.Succeeded>(calculate(expression), expression).result.value as CalculatorListValue)
                .values.map { it.real.toDouble() }
        assertEquals(listOf(0.5, 2.0, 4.5), list("seq(fnInt(X,X,0,X),X,1,3)"))
        assertEquals(listOf(2.0, 8.0), list("seq(Y₁,X,1,2)"))
        assertEquals(listOf(4.0, 6.0), list("{nDeriv(X^2,X,2),Σ(X,X,1,3)}"))

        // Nothing leaks into the stores; storing keeps the raw value that history and Ans use.
        submitRaw("nDeriv(X^3,X,2)->B")
        val stored = CalculatorVariableMemory.value(CalculatorVariable.B).real
        assertEquals(0, BigDecimal("12.000001").compareTo(stored))
        assertEquals("24.000002", submitRaw("Ans+B"))
        assertEquals(BigDecimal(7), CalculatorVariableMemory.value(CalculatorVariable.X).real)
        // A fraction in the expression is answered with one, as for every other function.
        assertEquals("1/2", submitRaw("nDeriv(frac(X,2),X,1)"))
        assertEquals("6", submitRaw("Σ(X,X,1,3"))
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal(4)))))
        assertEquals("4", submitRaw("sum(L1)"))
        CalculatorListMemory.clear(CalculatorListName.L1)
    }

    @Test
    fun boundFunctionErrorsPointAtTheCallOrTheFailingSample() {
        listOf(
            Triple("nDeriv(X,X)", CalculatorError.ARGUMENT, 10), Triple("nDeriv(X,X,1,1,1)", CalculatorError.ARGUMENT, 16),
            Triple("fnInt(X,X,1)", CalculatorError.ARGUMENT, 11), Triple("Σ(X,X,1,3,1)", CalculatorError.ARGUMENT, 11),
            Triple("nDeriv(X^2,3,1)", CalculatorError.SYNTAX, 11), Triple("nDeriv(X^2,2X,1)", CalculatorError.SYNTAX, 11),
            Triple("nDeriv(X^2,,1)", CalculatorError.SYNTAX, 11), Triple("nDeriv(,X,1)", CalculatorError.SYNTAX, 7),
            Triple("nDeriv(X+,X,1)", CalculatorError.SYNTAX, 9), Triple("Σ(X)X,X,1,2)", CalculatorError.SYNTAX, 11),
            Triple("nDeriv(X^2,X,1,0)", CalculatorError.DOMAIN, 16), Triple("nDeriv(X^2,X,1,i)", CalculatorError.DOMAIN, 16),
            Triple("fnInt(X,X,0,1,0)", CalculatorError.DOMAIN, 15), Triple("fnInt(X,X,0,1,-1)", CalculatorError.DOMAIN, 16),
            Triple("nDeriv(X^2,X,i)", CalculatorError.DATA_TYPE, 14), Triple("Σ(X,X,1,i)", CalculatorError.DATA_TYPE, 9),
            Triple("nDeriv(iX,X,1)", CalculatorError.DATA_TYPE, 13), Triple("fnInt(iX,X,0,1)", CalculatorError.DATA_TYPE, 14),
            Triple("Σ(X,X,5,1)", CalculatorError.INCREMENT, 9),
            // A sample that fails is found inside the expression, also when there is nothing to add up.
            Triple("nDeriv(1/X,X,1,1)", CalculatorError.DIVISION_BY_ZERO, 10), Triple("fnInt(1/X,X,-1,1)", CalculatorError.DIVISION_BY_ZERO, 9),
            Triple("fnInt(1/X,X,0,0)", CalculatorError.DIVISION_BY_ZERO, 9), Triple("nDeriv(ln(X),X,0)", CalculatorError.NONREAL_ANSWERS, 11),
            Triple("Σ(1/(X-3),X,1,5)", CalculatorError.DIVISION_BY_ZERO, 9),
            Triple("2/Σ(X,X,1/0,5)", CalculatorError.DIVISION_BY_ZERO, 11),
            // Integrals that do not exist run out of parts instead of giving their last sum.
            Triple("fnInt(1/X,X,0,1)", CalculatorError.TOLERANCE, 15), Triple("fnInt(1/X,X,-1,2)", CalculatorError.TOLERANCE, 16),
            Triple("fnInt(1/X^2,X,0,1)", CalculatorError.TOLERANCE, 17), Triple("fnInt(tan(X),X,0,3)", CalculatorError.DOMAIN, 11),
            // Nesting counts only inside the expression, however the inner call got there.
            Triple("fnInt(fnInt(X,X,0,1),X,0,1)", CalculatorError.ILLEGAL_NEST, 19), Triple("Σ(Σ(X,X,1,2),Y,1,2)", CalculatorError.ILLEGAL_NEST, 11),
            Triple("Σ(fnInt(Σ(X,X,1,2),Y,1,2),Z,1,2)", CalculatorError.ILLEGAL_NEST, 17),
            Triple("nDeriv(nDeriv(nDeriv(X,X,1),X,1),X,1)", CalculatorError.ILLEGAL_NEST, 26),
            Triple("Σ(X,X,1,1EE9)", CalculatorError.WORK_LIMIT, 12)
        ).forEach { (expression, error, position) -> assertFails(expression, error, position) }

        YEqualsMemory.setEquation(0, "Σ(X,X,1,2)/(X-3)")
        val nested = assertIs<HomeOutcome.Failed>(calculate("Σ(Y₁,X,1,5)")).failure
        assertEquals(CalculatorError.ILLEGAL_NEST to CalculatorErrorLocation.YEquation(CalculatorYFunction.Y1, 9), nested.error to nested.location)
        YEqualsMemory.setEquation(0, "1/(X-3)")
        val sampled = assertIs<HomeOutcome.Failed>(calculate("Σ(Y₁,X,1,5)")).failure
        assertEquals(CalculatorErrorLocation.YEquation(CalculatorYFunction.Y1, 7), sampled.location)

        // Σ adds complex terms even in REAL, as the reference does; nDeriv and fnInt never take them.
        assertEquals("6i", submitRaw("Σ(iX,X,1,3)"))
        selectRectangularComplexMode()
        assertFails("fnInt(sqrt(X),X,-1,1)", CalculatorError.DATA_TYPE, 20)
        // A list has no derivative here, and says so instead of being misread.
        assertFails("nDeriv({1,2},X,1)", CalculatorError.UNSUPPORTED_LIST, 12)
        assertTrue(CalculatorError.entries.all { (it.tiType == null) != (it.miTitle == null) })
    }

    @Test
    fun extremaAndRootsMatchTheReferenceAndTheirResiduals() {
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal(7))
        // Golden-section search gives the coordinate TI shows, digit for digit, and stores nothing.
        mapOf(
            "fMin(X^2-4X,X,0,5)" to "2.000001075", "fMax(X^2-4X,X,0,5)" to "4.999992964",
            "fMin(X^2-4X,X,0,5,.1)" to "2.016261238", "fMin(X,X,1,3)" to "1.000003935", "fMax(X,X,1,3)" to "2.999996265",
            "fMin(3,X,1,3)" to "2.999996265", "fMax(3,X,1,3)" to "2.999996265", "fMin(sin(X),X,0,2π)" to "4.712389825",
            "fMin(sin(X),X,0,20)" to "10.99557464", "fMax(sin(X),X,0,20)" to "7.853983649",
            "fMin((X-1EE-8)^2,X,0,1EE-7)" to "3.819660113EE-8",
            "fMax((X-1)^2*(X-3),X,0,4)" to ".9999994625", "fMax(-abs(X-2),X,0,5" to "2.000001075",
            "fMin((X-2)^2,X,0,X)" to "1.999999589", "2fMin((X-1)^2,X,0,3)+1" to "3.000002814"
        ).forEach { (expression, value) ->
            assertCalculates(expression, value.replace("EE", "E").toDouble(), Math.abs(value.replace("EE", "E").toDouble()) * 6e-10)
        }
        assertCalculates("fMin(A^2,A,-1,3)", -5.3749051e-7, 1e-13)
        assertCalculates("fMin(1/X,X,-1,1)", -2.27684631e-6, 1e-13)
        // A range this long loses the last digits on the way, but not the tolerance.
        assertCalculates("fMin(X^2,X,-1EE10,1EE10)", 0.0, 1e-5)
        // Roots: an exact zero is exact, also on a bound; two are chosen by their distance to the guess.
        mapOf(
            "solve(X^2-4,X,1)" to 2.0, "solve(X^2-4,X,-1)" to -2.0, "solve(X^2-4,X,0)" to 2.0, "solve(X^2-4,X,3,{0,5})" to 2.0,
            "solve(X^2-4,X,3,{-5,5})" to 2.0, "solve(X^2-4,X,2,{2,5})" to 2.0, "solve(X^2-4,X,5,{2,5}" to 2.0,
            "solve((X-1)^2,X,3)" to 1.0, "solve(0,X,1)" to 1.0, "solve(X^3-X,X,.4)" to 0.0, "solve(X^3-X,X,.6)" to 1.0,
            "solve(√(X)-2,X,1)".replace("√", "sqrt") to 4.0, "solve(X-1EE20,X,1)" to 1e20, "solve(X-1EE-20,X,1)" to 1e-20, "solve(X,X,5)" to 0.0,
            "2solve(X-3,X,1)+1" to 7.0, "solve(X^3,X,1)" to 0.0, "solve(A-B,A,1)" to 0.0, "solve(ln(X),X,2)" to 1.0,
            "sum(seq(solve(X-K,X,1,{0,9}),K,1,3))" to 6.0, "solve(X-3,X,solve(X-1,X,0))" to 3.0
        ).forEach { (expression, value) -> assertCalculates(expression, value) }
        listOf(
            Triple("solve(X^2-X-1,X,1)", (1 + Math.sqrt(5.0)) / 2, 1e-13), Triple("solve(cos(X)-X,X,1)", 0.7390851332151607, 1e-13),
            Triple("solve(e^(X)-3,X,0)", Math.log(3.0), 1e-13), Triple("solve(sin(X),X,3)", Math.PI, 1e-13),
            Triple("solve(sin(X),X,20)", 6 * Math.PI, 1e-12), Triple("solve(X^5-X-1,X,1)", 1.1673039782614187, 1e-13),
            Triple("solve(1EE12(X-1/3),X,0)", 1 / 3.0, 1e-13), Triple("solve(tan(X),X,1,{1,4})", Math.PI, 1e-13),
            Triple("solve((X-1/3)^3,X,0)", 1 / 3.0, 1e-9), Triple("solve(fnInt(T,T,0,X)-2,X,1)", 2.0, 1e-13),
            Triple("solve(e^(X)-1EE50,X,0)", 50 * Math.log(10.0), 1e-11)
        ).forEach { (expression, value, tolerance) -> assertCalculates(expression, value, tolerance) }
        assertEquals(BigDecimal(7), CalculatorVariableMemory.value(CalculatorVariable.X).real)
        assertEquals(listOf(1.0, 2.0), (assertIs<HomeOutcome.Succeeded>(calculate("{solve(X-1,X,0,{0,5}),2}")).result.value as CalculatorListValue).values.map { it.real.toDouble() })
    }

    @Test
    fun polesJumpsAndMissingRootsAreErrorsInsteadOfRoots() {
        listOf(
            // The value near a pole grows and beside a jump stays; neither change of sign is a root.
            Triple("solve(1/X,X,1.1)", CalculatorError.ITERATIONS, 15), Triple("solve(1/X,X,1.1,{-2,2})", CalculatorError.ITERATIONS, 22),
            Triple("solve(1/X,X,1)", CalculatorError.SINGULARITY, 13), Triple("solve(1/X^2,X,1)", CalculatorError.NO_SIGN_CHANGE, 15),
            Triple("solve(tan(X),X,1,{1,2})", CalculatorError.SINGULARITY, 22), Triple("solve(1/(X-π),X,3)", CalculatorError.SINGULARITY, 17),
            Triple("solve(int(X)-.5,X,2.3)", CalculatorError.SINGULARITY, 21), Triple("solve(abs(X-π)/(X-π),X,1)", CalculatorError.SINGULARITY, 24),
            Triple("solve(X^2+4,X,1)", CalculatorError.NO_SIGN_CHANGE, 15), Triple("solve(3,X,1)", CalculatorError.NO_SIGN_CHANGE, 11),
            Triple("solve(X^2-4,X,3,{3,5})", CalculatorError.NO_SIGN_CHANGE, 21), Triple("solve(1/(X-1),X,3,{0,5})", CalculatorError.SINGULARITY, 23),
            Triple("solve(e^(X),X,0)", CalculatorError.NO_SIGN_CHANGE, 15),
            Triple("solve(ln(X),X,-2)", CalculatorError.BAD_GUESS, 16), Triple("solve(iX,X,1)", CalculatorError.BAD_GUESS, 12),
            Triple("solve(X,X,9,{0,5})", CalculatorError.BOUND, 17), Triple("solve(X,X,1,{5,0})", CalculatorError.BOUND, 17),
            Triple("solve(X,X,1,{1,1})", CalculatorError.BOUND, 17),
            Triple("solve(X,X)", CalculatorError.ARGUMENT, 9), Triple("solve(X,X,1,{0,5},1)", CalculatorError.ARGUMENT, 19),
            Triple("solve(X,3,1)", CalculatorError.SYNTAX, 8), Triple("solve(X,X,1,5)", CalculatorError.DATA_TYPE, 13),
            Triple("solve(X,X,i)", CalculatorError.DATA_TYPE, 11), Triple("solve(X,X,1,{0,i})", CalculatorError.DATA_TYPE, 16),
            Triple("solve(X,X,1,{0,1,2})", CalculatorError.INVALID_DIMENSION, 18), Triple("solve(X,X,1,{0})", CalculatorError.INVALID_DIMENSION, 14),
            Triple("solve(X,X,1,{0,})", CalculatorError.SYNTAX, 14), Triple("solve(X+,X,1)", CalculatorError.SYNTAX, 8),
            Triple("solve(solve(A-X,A,1),X,1)", CalculatorError.ILLEGAL_NEST, 19), Triple("solve(X,X,1,L1)", CalculatorError.UNSUPPORTED_LIST, 14),
            Triple("solve(X,X,1,{L1,2})", CalculatorError.DATA_TYPE, 15), Triple("solve(X,X,{1,2})", CalculatorError.UNSUPPORTED_LIST, 15),
            Triple("fMin(X,X,1)", CalculatorError.ARGUMENT, 10), Triple("fMin(X,X,1,3,1,1)", CalculatorError.ARGUMENT, 16),
            Triple("fMin(X,X,3,1)", CalculatorError.BOUND, 12), Triple("fMax(X,X,1,1)", CalculatorError.BOUND, 12),
            Triple("fMin(X,X,1,3,0)", CalculatorError.DOMAIN, 14), Triple("fMin(X,2X,1,3)", CalculatorError.SYNTAX, 7),
            Triple("fMin(X,X,i,3)", CalculatorError.DATA_TYPE, 12), Triple("fMin(iX,X,1,3)", CalculatorError.DATA_TYPE, 13),
            Triple("fMin(ln(X),X,-1,1)", CalculatorError.NONREAL_ANSWERS, 9),
            Triple("fMin(fMin(X,X,0,1)*A,A,0,1)", CalculatorError.ILLEGAL_NEST, 17),
            Triple("fMin(fnInt(fMin(X,X,0,1),A,0,1)B,B,0,1)", CalculatorError.ILLEGAL_NEST, 23)
        ).forEach { (expression, error, position) -> assertFails(expression, error, position) }

        // Looking for a root that is not there ends by itself, and obeys a small limit and a stop.
        fun error(expression: String, work: CalculationWork) =
            (HomeCalculation(expression, CalculatorDisplayMemory.snapshot()).run(work) as? HomeOutcome.Failed)?.failure?.error
        assertEquals(CalculatorError.NO_SIGN_CHANGE, error("solve(X^2+1,X,1)", CalculationWork(10_000)))
        listOf("solve(X^2+1,X,1)", "fMin(X^2,X,0,1)").forEach { expression ->
            assertEquals(CalculatorError.WORK_LIMIT, error(expression, CalculationWork(20)))
            assertEquals(CalculatorError.BREAK, error(expression, CalculationWork(CalculationWork.HOME_STEPS).also(CalculationWork::stop)))
        }
        listOf("fMin(X,X,0,1)", "fMax(X,X,0,1)", "solve(X,X,1,{0,1})").forEach {
            assertTrue(HomeCalculation(it, CalculatorDisplayMemory.snapshot()).mayTakeLong, it)
        }
    }

    @Test
    fun nestedCallsShareOneWorkLimitAndStopWhenAsked() {
        fun used(expression: String, limit: Int): CalculatorError? =
            (HomeCalculation(expression, CalculatorDisplayMemory.snapshot()).run(CalculationWork(limit)) as? HomeOutcome.Failed)?.failure?.error
        // One for the call and each bound, then one per term; the inner call takes four per term.
        assertEquals(CalculatorError.WORK_LIMIT, used("Σ(X,X,1,100)", 102))
        assertEquals(null, used("Σ(X,X,1,100)", 103))
        val nested = "Σ(nDeriv(Y,Y,X),X,1,100)"
        assertEquals(null, used(nested, 403))
        assertEquals(CalculatorError.WORK_LIMIT, used(nested, 402))
        assertEquals(CalculatorError.WORK_LIMIT, used("{Σ(X,X,1,90),Σ(X,X,1,90)}", 180))
        // A list function asks for a list of its own accord, but its elements still share the limit.
        assertEquals(CalculatorError.WORK_LIMIT, used("sum(seq(Σ(X,X,1,90),K,1,9))", 500))

        val work = CalculationWork(CalculationWork.HOME_STEPS).also(CalculationWork::stop)
        val stopped = HomeCalculation("1+Σ(X,X,1,5)", CalculatorDisplayMemory.snapshot()).run(work)
        assertEquals(CalculatorError.BREAK, (stopped as HomeOutcome.Failed).failure.error)
    }

    @Test
    fun sumsOfLargeNumbersEndAndKeepEveryTerm() {
        fun sum(expression: String, terms: Int): BigDecimal {
            // One step for the call and one for each value read; a sum that does not end uses them up.
            val outcome = HomeCalculation(expression, CalculatorDisplayMemory.snapshot()).run(CalculationWork(20 + 3 * terms))
            return assertIs<HomeOutcome.Succeeded>(outcome, "$expression: $outcome").result.scalarOrNull()!!.real
        }
        // 1E40 + 1 is 1E40 in 34 digits, so counting up alone never passes the end.
        listOf("1EE40", "-1EE40", "1EE300", "1EE33", "5").forEach {
            assertEquals(0, sum("Σ(X,X,$it,$it)", 1).compareTo(BigDecimal(it.replace("EE", "E"))), it)
        }
        // Further terms are still told apart, and the count follows the numbers entered.
        assertEquals(0, sum("Σ(X-1EE34,X,1EE34,1EE34+10)", 11).compareTo(BigDecimal(55)))
        assertEquals(0, sum("Σ(X-1EE40,X,1EE40,1EE40+3)", 1).signum())
        assertFails("Σ(X,X,1EE40,1EE41)", CalculatorError.WORK_LIMIT, 17)
        // A rounded end such as 1/3+2 still takes its last term, and one just short of a step does not.
        mapOf("1/3,1/3+2" to 3, "1/3,7/3" to 3, "2/3,2/3+9" to 10, "-1/3,-1/3+2" to 3, ".1,3.05" to 3, ".1,3.1" to 4, "9.5,10.4" to 1)
            .forEach { (range, terms) -> assertEquals(BigDecimal(terms), sum("Σ(1,X,$range)", terms), range) }
    }

    @Test
    fun repeatedGraphNamesAreLimitedBeforeTheyAreExpanded() {
        fun repeat(first: String) {
            YEqualsMemory.setEquation(0, first)
            // Ten references each, so Y₉ stands for a hundred million copies of Y₁.
            for (index in 1..8) YEqualsMemory.setEquation(index, List(10) { "Y" + "₁₂₃₄₅₆₇₈₉"[index - 1] }.joinToString("+"))
        }
        fun calculation(entry: String) = HomeCalculation(entry, CalculatorDisplayMemory.snapshot())
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal(7))

        repeat("X")
        assertFails("Y₉", CalculatorError.WORK_LIMIT, 0)
        assertFails("2+Y₈*Y₉", CalculatorError.WORK_LIMIT, 2)
        assertFails("nDeriv(Y₉,X,1)", CalculatorError.WORK_LIMIT, 7)
        assertFails("Y₉->B", CalculatorError.WORK_LIMIT, 0)
        assertFails("{1,Y₉}", CalculatorError.WORK_LIMIT, 3)
        // Ordinary use keeps its value and is answered at once; a long one is left to the other thread.
        assertCalculates("Y₃", 700.0)
        assertCalculates("Y₄", 7000.0)
        assertEquals(listOf(false, true, true), listOf("Y₃", "Y₄", "Y₉").map { calculation(it).mayTakeLong })

        // Reading a name is work, so a stop and a small limit end it before anything is calculated.
        val stopped = CalculationWork(CalculationWork.HOME_STEPS).also(CalculationWork::stop)
        assertEquals(CalculatorError.BREAK, (calculation("Y₉").run(stopped) as HomeOutcome.Failed).failure.error)
        assertEquals(CalculatorError.WORK_LIMIT, (calculation("Y₃").run(CalculationWork(50)) as HomeOutcome.Failed).failure.error)

        // The same names around a bound function, circular and undefined.
        repeat("nDeriv(X,X,1)")
        assertEquals(listOf(true, true), listOf("Y₁", "Y₉").map { calculation(it).mayTakeLong })
        assertCalculates("Y₂", 10.0)
        assertFails("Y₉", CalculatorError.WORK_LIMIT, 0)
        listOf("Y₁" to CalculatorError.ILLEGAL_NEST, "" to CalculatorError.SYNTAX).forEach { (first, error) ->
            repeat(first)
            assertFalse(calculation("Y₂").mayTakeLong)
            assertEquals(error, assertIs<HomeOutcome.Failed>(calculate("Y₂")).failure.error)
        }

        // Fields, cells and graph points become undefined instead of holding up the game.
        repeat("X")
        assertEquals(null, CalculatorDisplayMemory.evaluateRealForListEntry("Y₉"))
        assertEquals(null, CalculatorDisplayMemory.evaluateForWindow("Y₉"))
        assertEquals(20.0, CalculatorDisplayMemory.evaluateForGraph("Y₂", 2.0))
        val controller = CalculatorSession().controller
        fun waiting() = CalculatorDisplayMemory.evaluateForGraph("Y₉", 2.0) == null && CalculatorDisplayMemory.readForGraph("Y₉", 2.0).pending
        assertTrue(waiting())
        settle(controller, ::waiting)
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("Y₉", 2.0))

        // Home reports the limit like any other error and stores nothing; leaving drops it.
        val state = controller.state
        fun start(entry: String) {
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory(entry)
            controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
            assertTrue(state.calculation != null, entry)
        }
        start("Y₉->X")
        controller.dispatchCommand(CalculatorCommand.QuitToHome)
        repeat(5) { controller.tick() }
        assertEquals(listOf(null, null, "Y₉->X"), listOf(state.calculation, state.homeError, CalculatorDisplayMemory.current()))
        start("Y₉->X")
        settle(controller)
        assertEquals("MI-84: TOO LONG", state.homeError?.title)
        assertEquals("Y₉->X" to BigDecimal(7), CalculatorDisplayMemory.current() to CalculatorVariableMemory.value(CalculatorVariable.X).real)
        assertEquals(emptyList(), CalculatorDisplayMemory.allSubmitted())
    }

    /** Runs game ticks until the calculator has nothing left to wait for. */
    private fun settle(controller: CalculatorController, waiting: () -> Boolean = { controller.state.calculation != null }) {
        val deadline = System.nanoTime() + 5_000_000_000L
        while (waiting()) {
            assertTrue(System.nanoTime() < deadline, "Still waiting")
            controller.tick()
            Thread.sleep(1)
        }
    }

    @Test
    fun longHomeCalculationsWaitStopAndNeverCommitLateResults() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun start(entry: String) {
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory(entry)
            press(CalculatorKey.ENTER)
            assertTrue(state.calculation != null, entry)
        }
        fun stores() = Triple(
            CalculatorDisplayMemory.allSubmitted(), CalculatorVariable.entries.map(CalculatorVariableMemory::value),
            CalculatorListMemory.names().map(CalculatorListMemory::value)
        )
        // Minutes of work if nothing stops it; it stores twice when it finishes.
        val long = "Σ(fnInt(X,X,0,A),A,1,9^7)->B"
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal(7))

        // Ordinary entries are answered at once, also while the expression comes from a Y function.
        CalculatorDisplayMemory.appendRecalledHistory("2+3")
        press(CalculatorKey.ENTER)
        assertEquals(null to "5", state.calculation to CalculatorDisplayMemory.allSubmitted().last().result)
        YEqualsMemory.setEquation(0, "fnInt(X^2,X,0,3)")
        listOf("nDeriv(X^3,X,2)->B" to "12.000001", "Y₁+Ans" to "21.000001").forEach { (entry, result) ->
            start(entry)
            assertEquals(entry, CalculatorDisplayMemory.current())
            settle(controller)
            assertEquals(entry to result, CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })
        }
        assertEquals("", CalculatorDisplayMemory.current())
        assertEquals(0, BigDecimal("12.000001").compareTo(CalculatorVariableMemory.value(CalculatorVariable.B).real))

        val before = stores()
        // While it runs only stopping works; the entry, view and stores stay as they are.
        start(long)
        press(CalculatorKey.DIGIT_5, CalculatorKey.ENTER, CalculatorKey.LEFT, CalculatorKey.MATH, CalculatorKey.GRAPH, CalculatorKey.DELETE)
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
        listOf(CalculatorCommand.Backspace, CalculatorCommand.Digit('1'), CalculatorCommand.OpenCatalog).forEach(controller::dispatchCommand)
        controller.tick()
        assertEquals(listOf(CalculatorView.HOME, null, null, long, long.length), listOf(state.view, state.catalog, state.homeError, CalculatorDisplayMemory.current(), CalculatorDisplayMemory.cursorPosition()))
        assertTrue(state.calculation != null)
        // ON breaks with TI's error, whose Goto leads back into the entry.
        press(CalculatorKey.ON)
        settle(controller)
        assertEquals(CalculatorError.BREAK, state.homeError?.failure?.error)
        // Where it stopped depends on how far it was, which is anywhere in the entry.
        val stoppedAt = assertIs<CalculatorErrorLocation.Entry>(state.homeError?.failure?.location).position
        assertTrue(stoppedAt in 0..long.length, "Stopped at $stoppedAt")
        press(CalculatorKey.DIGIT_2)
        assertEquals(long to before, CalculatorDisplayMemory.current() to stores())
        // Clear breaks as well, and Quit in the error screen records the entry without a value.
        press(CalculatorKey.ENTER, CalculatorKey.CLEAR)
        settle(controller)
        assertEquals("ERROR: BREAK", state.homeError?.title)
        press(CalculatorKey.DIGIT_1)
        assertEquals("Error", CalculatorDisplayMemory.allSubmitted().last().result)
        assertEquals(before.second to before.third, stores().let { it.second to it.third })

        // Quit, Escape and closing drop the calculation, and its entry can be edited at once.
        val recorded = stores()
        listOf<Pair<String, () -> Unit>>(
            "Quit" to { press(CalculatorKey.SECOND, CalculatorKey.MODE) },
            "Quit command" to { controller.dispatchCommand(CalculatorCommand.QuitToHome) },
            "Escape" to { assertTrue(controller.dismissTransientOverlay()) },
            "Close" to { controller.tick(shown = false) }
        ).forEach { (name, leave) ->
            start(long)
            leave()
            assertEquals(null to long, state.calculation to CalculatorDisplayMemory.current(), name)
            press(CalculatorKey.CLEAR)
            CalculatorDisplayMemory.appendRecalledHistory("nDeriv(X^2,X,1")
            repeat(5) { controller.tick() }
            assertEquals("nDeriv(X^2,X,1" to recorded, CalculatorDisplayMemory.current() to stores(), name)
        }

        // An answer that is ready but was not collected before closing is dropped too.
        start("Σ(X,X,1,3)->C")
        val running = state.calculation!!
        while (!running.done) Thread.sleep(1)
        controller.tick(shown = false)
        controller.tick()
        assertEquals("Σ(X,X,1,3)->C" to recorded, CalculatorDisplayMemory.current() to stores())
        press(CalculatorKey.ENTER)
        settle(controller)
        assertEquals(BigDecimal(6), CalculatorVariableMemory.value(CalculatorVariable.C).real)

        // A calculation reads the values from the moment it was submitted.
        start("Σ(D,X,1,3EE5)")
        CalculatorVariableMemory.set(CalculatorVariable.D, BigDecimal(9))
        settle(controller)
        assertEquals("0", CalculatorDisplayMemory.allSubmitted().last().result)
        // Errors that are found later open the same screen as immediate ones.
        start("fnInt(1/X,X,0,1)")
        settle(controller)
        assertEquals("ERROR: TOLERANCE NOT MET" to CalculatorErrorLocation.Entry(15), state.homeError!!.let { it.title to it.failure.location })
        press(CalculatorKey.DIGIT_2)
        // Behind the upper limit, which is where the evaluator places it in the text.
        val template = state.template as CalculusTemplateState
        assertEquals(CalculusBox.UPPER to 1, template.selectedBox to template.active.cursor)
        press(CalculatorKey.ENTER)
        settle(controller)
        assertEquals("ERROR: TOLERANCE NOT MET", state.homeError!!.title)
    }

    @Test
    fun numericSolverSolvesForTheSelectedVariableAndStoresItsAnswer() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun value(variable: CalculatorVariable) = CalculatorVariableMemory.value(variable).real
        fun solve() {
            dispatchAlpha(controller, CalculatorKey.ENTER)
            settle(controller)
        }
        fun error() = state.homeError?.let { it.title to it.failure.location }
        submitRaw("4+4")
        CalculatorVariableMemory.set(CalculatorVariable.B, BigDecimal(3))
        CalculatorDisplayMemory.appendRecalledHistory("12+")

        // MATH C, with C typed as the letter it is.
        press(CalculatorKey.MATH)
        dispatchAlpha(controller, CalculatorKey.PROGRAM)
        val solver = state.solver!!
        assertEquals(CalculatorView.SOLVER to SolverScreen.EQUATION, state.view to solver.screen)
        press(CalculatorKey.ENTER, CalculatorKey.ENTER, CalculatorKey.GRAPH)
        solve()
        assertEquals(SolverScreen.EQUATION to null, solver.screen to state.homeError, "Nothing to solve yet")
        // A^2-B on one side, X on the other; the variables follow in the order they appear.
        press(CalculatorKey.UP)
        dispatchAlpha(controller, CalculatorKey.MATH)
        press(CalculatorKey.SQUARE, CalculatorKey.SUBTRACT)
        dispatchAlpha(controller, CalculatorKey.APPS)
        press(CalculatorKey.DOWN, CalculatorKey.VARIABLE)
        assertEquals(listOf("A²-B", "X"), SolverMemory.equation)
        press(CalculatorKey.ENTER)
        assertEquals(listOf(CalculatorVariable.A, CalculatorVariable.B, CalculatorVariable.X), solver.variables)
        assertEquals("0", solver.entry.text)
        // An expression is a value once its row is left, and only the selected variable is solved for.
        press(CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.DIGIT_2, CalculatorKey.ADD, CalculatorKey.DIGIT_4)
        assertEquals(BigDecimal.ZERO, value(CalculatorVariable.X))
        press(CalculatorKey.UP, CalculatorKey.UP, CalculatorKey.DIGIT_1)
        assertEquals(BigDecimal(6), value(CalculatorVariable.X))
        solve()
        assertEquals(listOf(null, CalculatorVariable.A, "0", "3"), listOf(error(), solver.solved, solver.difference, solver.entry.text))
        assertEquals(listOf(3, 3, 6), listOf(CalculatorVariable.A, CalculatorVariable.B, CalculatorVariable.X).map { value(it).toInt() })
        // Another guess, with the key under the SOLVE label, gives the other solution.
        press(CalculatorKey.NEGATIVE, CalculatorKey.DIGIT_1)
        assertEquals(null, solver.solved)
        press(CalculatorKey.GRAPH)
        settle(controller)
        assertEquals("-3" to CalculatorVariable.A, solver.entry.text to solver.solved)
        press(CalculatorKey.DOWN)
        solve()
        assertEquals("3" to CalculatorVariable.B, solver.entry.text to solver.solved)

        // The row of the bounds has nothing to solve for, and GRAPH is the graph again there.
        press(CalculatorKey.DOWN, CalculatorKey.DOWN)
        assertEquals("{-1EE99,1EE99}" to null, solver.entry.text to solver.softKey)
        solve()
        assertEquals(null, state.calculation)
        dispatchSecond(controller, CalculatorKey.OPEN_PARENTHESIS)
        press(CalculatorKey.DIGIT_0, CalculatorKey.COMMA, CalculatorKey.DIGIT_9, CalculatorKey.GRAPH)
        assertEquals(listOf(CalculatorView.GRAPH, 0, 9), listOf(state.view, SolverMemory.lower.toInt(), SolverMemory.upper.toInt()))
        // Coming back shows the values, and Home kept its entry and Ans.
        press(CalculatorKey.MATH)
        dispatchAlpha(controller, CalculatorKey.PROGRAM)
        assertEquals(SolverScreen.VALUES to "{0,9}", solver.screen to solver.entry.text)
        press(CalculatorKey.UP, CalculatorKey.UP, CalculatorKey.UP)
        assertEquals("ERROR: BAD GUESS" to CalculatorErrorLocation.Entry(0), solve().let { error() })
        press(CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_5)
        solve()
        assertEquals("3", solver.entry.text)
        dispatchSecond(controller, CalculatorKey.MODE)
        assertEquals(listOf(CalculatorView.HOME, "12+", "8"), listOf(state.view, CalculatorDisplayMemory.current(), CalculatorDisplayMemory.allSubmitted().last().result))

        // Alpha ENTER means nothing outside the solver and never falls through to ENTER.
        assertEquals(
            DispatchResult.Placeholder(CalculatorKey.ENTER, ModifierLayer.ALPHA),
            controller.dispatchCommand(CalculatorCommand.Solve)
        )
        dispatchAlpha(controller, CalculatorKey.ENTER)
        assertEquals("12+" to 1, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.allSubmitted().size)

        // The file holds the equation and bounds, and a new session starts from them.
        val saved = Files.readAllLines(TEST_CONFIG.resolve("mi84_calc_numeric_solver.txt"))
        assertEquals(listOf("A²-B", "X", "0", "9"), saved)
        SolverMemory.edit(0) { it.replace("5") }
        assertEquals(BigDecimal("1E99"), SolverMemory.upper, "Another equation has the widest bounds")
        fun reload(lines: List<String>) {
            Files.write(TEST_CONFIG.resolve("mi84_calc_numeric_solver.txt"), lines)
            SolverMemory::class.java.getDeclaredMethod("load").apply { isAccessible = true }.invoke(SolverMemory)
        }
        reload(saved)
        val restarted = CalculatorSession().controller
        restarted.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        dispatchAlpha(restarted, CalculatorKey.PROGRAM)
        assertEquals(SolverScreen.VALUES to "3", restarted.state.solver!!.run { screen to entry.text })
        // A damaged file loses only what is damaged.
        reload(listOf("X-1", "", "9", "x"))
        assertEquals(listOf("X-1", ""), SolverMemory.equation)
        assertEquals(9, SolverMemory.upper.toInt())
    }

    @Test
    fun numericSolverReportsWhereToCorrectAndKeepsWhatWasTyped() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun open(left: String, right: String = "", vararg values: Pair<CalculatorVariable, String>) {
            dispatchSecond(controller, CalculatorKey.MODE)
            values.forEach { (variable, text) -> CalculatorVariableMemory.set(variable, BigDecimal(text)) }
            SolverMemory.edit(0) { it.replace(left) }
            SolverMemory.edit(1) { it.replace(right) }
            state.solver = null
            press(CalculatorKey.MATH)
            dispatchAlpha(controller, CalculatorKey.PROGRAM)
        }
        fun solve(): String? {
            dispatchAlpha(controller, CalculatorKey.ENTER)
            settle(controller)
            return state.homeError?.title
        }
        val x = CalculatorVariable.X
        fun type(text: String) = state.solver!!.run {
            entry.replace(text)
            edited = true
        }

        // No failure changes the variable, and none is marked as a solution.
        listOf(
            Triple("X^2+4", "1", "ERROR: NO SIGN CHANGE"), Triple("1/X", "1.1", "ERROR: ITERATIONS"),
            Triple("tan(X)-1/X^2", "1.6", null), Triple("1/(X-π)", "3", "ERROR: SINGULARITY"),
            Triple("int(X)-.5", "3", "ERROR: SINGULARITY"), Triple("ln(X)", "-2", "ERROR: BAD GUESS")
        ).forEach { (equation, guess, error) ->
            open(equation, values = arrayOf(x to guess))
            assertEquals(error, solve(), equation)
            if (error == null) return@forEach
            assertEquals(listOf(null, BigDecimal(guess)), listOf(state.solver!!.solved, CalculatorVariableMemory.value(x).real), equation)
            press(CalculatorKey.DIGIT_2)
            assertEquals(listOf(CalculatorView.SOLVER, null, guess, 0), listOf(state.view, state.homeError, state.solver!!.entry.text, state.solver!!.entry.cursor))
        }
        assertEquals(null, state.solver!!.difference, "ln(-2) has no value to show")
        open("X^2+4", values = arrayOf(x to "1"))
        solve()
        assertEquals("5", state.solver!!.difference)
        press(CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.HOME, state.view)

        // A mistake in the equation leads to its side, and one in Y₁ to Y=.
        YEqualsMemory.setEquation(0, "X^2+")
        listOf(
            Triple("X+", "2", CalculatorErrorLocation.SolverEquation(0, 2)), Triple("X", "3)", CalculatorErrorLocation.SolverEquation(1, 1)),
            Triple("X", "Y₁", CalculatorErrorLocation.YEquation(CalculatorYFunction.Y1, 4)),
            Triple("X", "L1", CalculatorErrorLocation.SolverEquation(1, 2))
        ).forEach { (left, right, location) ->
            open(left, right)
            assertEquals(SolverScreen.EQUATION, state.solver!!.screen)
            press(CalculatorKey.GRAPH)
            assertEquals(location, state.homeError?.failure?.location)
            press(CalculatorKey.DIGIT_2)
            if (location is CalculatorErrorLocation.SolverEquation) {
                assertEquals(location.side to location.position, state.solver!!.side to SolverMemory.sides[location.side].cursor)
            }
        }
        YEqualsMemory.setEquation(0, "A*X^2")
        open("Y₁", "fnInt(T,T,0,B)")
        assertEquals(listOf("A", "X", "B"), state.solver!!.variables.map { it.storage }, "T belongs to fnInt(")

        // Neither do the letters of a list name or those that seq( binds; a list element solves like a number.
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(listOf("3", "9").map { CalculatorScalarValue(BigDecimal(it)) }))
        open("X-L1(2)", "sum(seq(A*B,A,1,2))", x to "1", CalculatorVariable.B to "2")
        press(CalculatorKey.GRAPH)
        assertEquals(listOf("X", "B"), state.solver!!.variables.map { it.storage })
        assertEquals(null, solve())
        assertEquals(15.0, CalculatorVariableMemory.value(x).real.toDouble(), 1e-9)
        CalculatorListMemory.clear(CalculatorListName.L1)

        // Entries: a row that cannot be a value stays until it is corrected, also when the solver is left.
        open("X-A", "", x to "7", CalculatorVariable.A to "5")
        type("2+")
        press(CalculatorKey.ENTER)
        assertEquals("ERROR: SYNTAX" to CalculatorErrorLocation.Entry(2), state.homeError!!.let { it.title to it.failure.location })
        press(CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.HOME to 7, state.view to CalculatorVariableMemory.value(x).real.toInt())
        press(CalculatorKey.MATH)
        dispatchAlpha(controller, CalculatorKey.PROGRAM)
        assertEquals("2+", state.solver!!.entry.text)
        press(CalculatorKey.DIGIT_1)
        dispatchSecond(controller, CalculatorKey.MODE)
        assertEquals(3, CalculatorVariableMemory.value(x).real.toInt(), "Leaving stores a valid entry")
        open("X-A")
        press(CalculatorKey.CLEAR, CalculatorKey.DOWN, CalculatorKey.UP)
        assertEquals("3", state.solver!!.entry.text, "A blank row keeps its value")
        CalculatorVariableMemory.set(x, BigDecimal(1).divide(BigDecimal(3), MathContext(34)))
        open("X-A")
        press(CalculatorKey.RIGHT, CalculatorKey.DOWN)
        assertEquals(34, CalculatorVariableMemory.value(x).real.precision(), "Looking at a value does not round it")
        listOf("i" to "ERROR: DATA TYPE", "{1,2}" to "ERROR: DATA TYPE", "1/0" to "ERROR: DIVIDE BY 0").forEach { (text, error) ->
            type(text)
            press(CalculatorKey.ENTER)
            assertEquals(error, state.homeError?.title, text)
            press(CalculatorKey.DIGIT_2, CalculatorKey.CLEAR, CalculatorKey.ENTER, CalculatorKey.UP)
        }
        press(CalculatorKey.DOWN)
        listOf(
            "{5,1}" to "ERROR: BOUND", "{1,1}" to "ERROR: BOUND", "5" to "ERROR: DATA TYPE", "{1,2,3}" to "ERROR: INVALID DIMENSION", "{0,i}" to "ERROR: DATA TYPE"
        ).forEach { (text, error) ->
            type(text)
            press(CalculatorKey.ENTER)
            assertEquals(error, state.homeError?.title, text)
            press(CalculatorKey.DIGIT_2, CalculatorKey.CLEAR)
        }
        assertEquals(BigDecimal("-1E99"), SolverMemory.lower)
        // A complex value cannot take part.
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal.ONE, BigDecimal.ONE)
        open("X-A")
        assertEquals("ERROR: DATA TYPE", solve())
        press(CalculatorKey.DIGIT_2)

        // Lists and conversions are refused with the line untouched; a fraction and RCL go to the cursor.
        open("X-A", "", CalculatorVariable.A to "5")
        press(CalculatorKey.UP)
        assertEquals(SolverScreen.EQUATION to 1, state.solver!!.screen to state.solver!!.side)
        press(CalculatorKey.MATH, CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.COMPACT_MENU, state.view)
        press(CalculatorKey.CLEAR)
        dispatchAlpha(controller, CalculatorKey.VARIABLE)
        press(CalculatorKey.DIGIT_1, CalculatorKey.DOWN, CalculatorKey.DIGIT_4)
        dispatchSecond(controller, CalculatorKey.DIGIT_0)
        state.catalog!!.run { while (selected.name != "SortA(") move(1) }
        press(CalculatorKey.ENTER)
        assertTrue(state.catalog!!.helpOpen)
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals("4", state.fractionTemplate?.field(1))
        press(CalculatorKey.GRAPH)
        assertEquals("frac(1,4)" to SolverScreen.VALUES, SolverMemory.sides[1].text to state.solver!!.screen)
        dispatchSecond(controller, CalculatorKey.STORE)
        dispatchAlpha(controller, CalculatorKey.MATH)
        press(CalculatorKey.ENTER)
        assertEquals("5", state.solver!!.entry.text)
        assertEquals(null, solve())
        assertEquals("5.25", state.solver!!.entry.text)
    }

    @Test
    fun numericSolverWaitsWithoutStoringAnythingUntilItIsDone() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        val x = CalculatorVariable.X
        CalculatorVariableMemory.set(x, BigDecimal.ONE)
        SolverMemory.edit(0) { it.replace("Σ(T-X,T,1,9^7)") }
        press(CalculatorKey.MATH)
        dispatchAlpha(controller, CalculatorKey.PROGRAM)
        fun start() {
            dispatchAlpha(controller, CalculatorKey.ENTER)
            assertTrue(state.calculation != null)
        }
        fun stored() = Triple(CalculatorVariableMemory.value(x).real, SolverMemory.equation, state.solver!!.solved)
        val before = stored()
        // Only stopping works, and it is answered like any other error.
        start()
        press(CalculatorKey.DIGIT_5, CalculatorKey.UP, CalculatorKey.GRAPH, CalculatorKey.MATH, CalculatorKey.CLEAR)
        settle(controller)
        assertEquals("ERROR: BREAK", state.homeError?.title)
        press(CalculatorKey.DIGIT_2)
        assertEquals(CalculatorView.SOLVER to before, state.view to stored())
        // Quit and Escape return to the row, closing keeps the screen, and no late answer arrives.
        listOf<() -> Unit>(
            { press(CalculatorKey.SECOND, CalculatorKey.MODE) }, { controller.dismissTransientOverlay() }, { controller.tick(shown = false) }
        ).forEach { leave ->
            start()
            leave()
            repeat(3) { controller.tick() }
            assertEquals(listOf(null, null, CalculatorView.SOLVER, before), listOf(state.calculation, state.homeError, state.view, stored()))
        }
        // An answer that is ready, but not collected before closing, is dropped as well.
        SolverMemory.edit(0) { it.replace("X-3") }
        start()
        while (!state.calculation!!.done) Thread.sleep(1)
        controller.tick(shown = false)
        controller.tick()
        assertEquals(BigDecimal.ONE to null, CalculatorVariableMemory.value(x).real to state.solver!!.solved)
        start()
        settle(controller)
        assertEquals("3" to x, state.solver!!.entry.text to state.solver!!.solved)
    }

    @Test
    fun screensWaitForBoundFunctionValuesWithoutCallingThemErrors() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun value(expression: String, x: Double): Double? {
            CalculatorDisplayMemory.evaluateForGraph(expression, x)
            settle(controller) {
                // A screen asks again in every frame.
                CalculatorDisplayMemory.evaluateForGraph(expression, x)
                CalculatorDisplayMemory.readForGraph(expression, x).pending
            }
            return CalculatorDisplayMemory.evaluateForGraph(expression, x)
        }
        val integral = "fnInt(θ*A,θ,0,X)"
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal(2))
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph(integral, 3.0))
        assertTrue(CalculatorDisplayMemory.readForGraph(integral, 3.0).pending)
        assertEquals(9.0, value(integral, 3.0))
        // The variable of the call hides the graph's X; a changed store makes every value unknown again.
        assertEquals(4.5, value("fnInt(X,X,0,3)", 100.0))
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal(4))
        assertTrue(CalculatorDisplayMemory.readForGraph(integral, 3.0).pending)
        assertEquals(18.0, value(integral, 3.0))
        // Undefined and too expensive points are known to be undefined.
        assertEquals(null, value("fnInt(1/θ,θ,0,X)", 1.0))
        assertEquals(null, value("Σ(X,A,1,1EE6)", 1.0))
        assertFalse(CalculatorDisplayMemory.readForGraph("X^2", 1.0).pending)

        // TABLE leaves an unfinished cell empty instead of showing ERR.
        YEqualsMemory.setEquation(0, "nDeriv(X^2,X,X)")
        YEqualsMemory.setEquation(1, "fnInt(1/θ,θ,0,X)")
        dispatchSecond(controller, CalculatorKey.GRAPH)
        val table = state.table!!
        fun row(row: Int) = listOf(0, 1).map { TableViewController.yCellText(table, it, row) }
        assertEquals(listOf("", ""), row(2))
        assertTrue(controller.busy)
        settle(controller) { "" in row(2) }
        assertEquals(listOf("4", "ERR"), row(2))

        // WINDOW fields and table steps are short enough to calculate at once, or are refused.
        press(CalculatorKey.WINDOW)
        WindowSettingsMemory.restore(listOf("-10", "fnInt(X,X,0,4)", "1", "-10", "10", "1", "1", "5/66", "5/33"))
        assertEquals(8.0, controller.readGraphWindow()?.xMax)
        WindowSettingsMemory.restore(listOf("-10", "Σ(X,X,1,1EE5)", "1", "-10", "10", "1", "1", "5/66", "5/33"))
        assertEquals(null, controller.readGraphWindow())
        WindowSettingsMemory.restore(DEFAULT_WINDOW)
        assertEquals(BigDecimal(6), CalculatorDisplayMemory.evaluateRealForListEntry("Σ(X,X,1,3"))
        assertEquals(null, CalculatorDisplayMemory.evaluateRealForListEntry("Σ(X,X,1,1EE5)"))

        // ZoomFit waits for all of its values, and any key gives it up.
        YEqualsMemory.setEquation(1, "")
        fun zoomFit() = press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_0)
        zoomFit()
        assertEquals(CalculatorView.ZOOM to true, state.view to state.zoomFitWaiting)
        press(CalculatorKey.UP)
        repeat(3) { controller.tick() }
        assertEquals(CalculatorView.ZOOM to DEFAULT_WINDOW, state.view to WindowSettingsMemory.snapshot())
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal(5))
        zoomFit()
        settle(controller) { state.zoomFitWaiting }
        assertEquals(CalculatorView.GRAPH, state.view)
        assertEquals(22.0, WindowSettingsMemory.value(4).toDouble(), 1e-9)

        // A value finished right after it was found pending is waited for, not taken for an undefined one.
        val finished = mutableMapOf<Int, Double?>()
        fun fit() = GraphNavigationMath.valuesToFit(listOf("quick", "long"), 0.0, 100.0) { expression, x ->
            val point = Math.round(x).toInt()
            when {
                expression == "quick" -> GraphReading(if (point == 0) Double.POSITIVE_INFINITY else -1.0 * point, pending = false)
                point in finished -> GraphReading(finished[point], pending = false)
                else -> GraphReading(null, pending = true).also { finished[point] = if (point < 50) null else 2.0 * point }
            }
        }
        assertEquals(null, fit())
        assertEquals(101, finished.size)
        val expected = (1..100).map { -it.toDouble() } + (50..100).map { 2.0 * it }
        assertEquals(expected.sorted(), fit()?.sorted())
        // The real readings keep what they said when a worker finishes the point later.
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal(6))
        val undefined = "fnInt(1/θ,θ,0,X)"
        val before = listOf(integral, undefined).map { CalculatorDisplayMemory.readForGraph(it, 1.0) }
        settle(controller) { listOf(integral, undefined).any { CalculatorDisplayMemory.readForGraph(it, 1.0).pending } }
        val after = listOf(integral, undefined).map { CalculatorDisplayMemory.readForGraph(it, 1.0) }
        assertEquals(listOf(null to true, null to true), before.map { it.value to it.pending })
        assertEquals(listOf(3.0 to false, null to false), after.map { it.value to it.pending })

        // Values nobody looks at any more are not calculated on.
        CalculatorDisplayMemory.evaluateForGraph("Σ(X,A,1,9EE4)", 1.0)
        repeat(20) { controller.tick() }
        assertFalse(controller.busy)
        assertEquals(CalculatorView.GRAPH, state.view)
    }

    @Test
    fun boundFunctionsPasteTheSameTokensFromMathF2AndCatalogAtEveryOrigin() {
        val controller = CalculatorController()
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        // solve( is only in CATALOG, and F2 has no row for the extrema.
        val tokens = listOf("nDeriv(", "fnInt(", "Σ(", "fMin(", "fMax(", "solve(")
        val mathKeys = listOf(CalculatorKey.DIGIT_8, CalculatorKey.DIGIT_9, CalculatorKey.DIGIT_0, CalculatorKey.DIGIT_6, CalculatorKey.DIGIT_7)
        val shortcutKeys = listOf(CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_4)
        val origins = listOf<Triple<String, () -> Unit, () -> String>>(
            Triple("Home", { dispatchSecond(controller, CalculatorKey.MODE) }, CalculatorDisplayMemory::current),
            Triple("Y=", { press(CalculatorKey.Y_EQUALS) }, { YEqualsMemory.equation(0) }),
            Triple("WINDOW", { press(CalculatorKey.WINDOW, CalculatorKey.CLEAR) }, { WindowSettingsMemory.value(0) }),
            Triple("TABLE SETUP", { dispatchSecond(controller, CalculatorKey.WINDOW); press(CalculatorKey.CLEAR) }, { TableSettingsMemory.value(0) }),
            Triple("List cell", { press(CalculatorKey.STAT, CalculatorKey.ENTER) }, { state.listEditor!!.entry }),
            Triple("Solver equation", { press(CalculatorKey.MATH); dispatchAlpha(controller, CalculatorKey.PROGRAM) }, { SolverMemory.sides[0].text }),
            Triple("Fraction box", { dispatchSecond(controller, CalculatorKey.MODE); dispatchAlpha(controller, CalculatorKey.VARIABLE) }, { state.fractionTemplate!!.field(0) })
        )
        origins.forEach { (name, open, text) ->
            open()
            assertEquals("", text(), name)
            tokens.forEachIndexed { index, token ->
                listOfNotNull<() -> Unit>(
                    mathKeys.getOrNull(index)?.let { { press(CalculatorKey.MATH, it) } },
                    shortcutKeys.getOrNull(index)?.let { { dispatchAlpha(controller, CalculatorKey.WINDOW); press(it) } },
                    {
                        dispatchSecond(controller, CalculatorKey.DIGIT_0)
                        state.catalog!!.run { while (selected.name != token) move(1) }
                        press(CalculatorKey.ENTER)
                    }
                ).forEach { choose ->
                    choose()
                    // Boxes where they can be drawn, and the same text as before everywhere else.
                    val kind = CalculusKind.openedBy(token).takeUnless { name in setOf("TABLE SETUP", "List cell", "Fraction box") }
                    if (kind == null) {
                        assertEquals(token, text(), "$name $token")
                    } else {
                        assertEquals("" to kind, text() to (state.template as CalculusTemplateState).kind, "$name $token")
                        press(CalculatorKey.LEFT, CalculatorKey.RIGHT)
                        assertEquals(token + ",".repeat(kind.function.realArguments!!.first - 1) + ")", text(), "$name $token")
                        assertEquals(0, state.template!!.selectedIndex)
                        repeat(kind.function.realArguments!!.first) { press(CalculatorKey.RIGHT) }
                        assertEquals(null, state.template, "$name $token")
                    }
                    // One token for deletion in every editor.
                    controller.dispatchCommand(CalculatorCommand.Backspace)
                    assertEquals("", text(), "$name $token")
                }
            }
            // The variable key names the bound variable everywhere the call can be typed.
            press(CalculatorKey.VARIABLE)
            assertEquals("X", text(), name)
            controller.dispatchCommand(CalculatorCommand.Backspace)
        }

        // A call without all of its arguments has no boxes. It is corrected as text, as saved ones always were.
        press(CalculatorKey.CLEAR)
        dispatchSecond(controller, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()
        CalculatorDisplayMemory.appendRecalledHistory("fnInt(X^2,X,3)")
        CalculatorDisplayMemory.placeCursor(4)
        assertEquals(0 to 6, CalculatorDisplayMemory.cursorPosition() to CalculatorDisplayMemory.cursorTokenLength())
        press(CalculatorKey.ENTER)
        settle(controller)
        assertEquals(CalculatorError.ARGUMENT, state.homeError?.failure?.error)
        press(CalculatorKey.DIGIT_2)
        assertEquals(null, state.template)
        state.insertMode = true
        press(CalculatorKey.COMMA, CalculatorKey.DIGIT_0, CalculatorKey.ENTER)
        settle(controller)
        assertEquals("fnInt(X^(2),X,3,0)" to "-9", CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })
    }

    @Test
    fun piecewiseTakesTheFirstTruePieceAndLeavesTheOthersAlone() {
        // The order decides, both ends count, and a condition is true unless it is zero.
        assertCalculates("piecewise(1,1=1,2,1=1)", 1.0)
        listOf(0 to 0.0, 1 to 10.0, 2 to 10.0, 3 to 9.0).forEach { (x, expected) ->
            submitRaw("$x->X")
            assertCalculates("piecewise(X^2,X<1,10,1≤XandX≤2,X^2,X>2)", expected)
        }
        assertCalculates("piecewise(5,-1)", 5.0)
        assertCalculates("piecewise(5,.0001,6,1)", 5.0)
        assertCalculates("piecewise(1,0,2,0,3,0,4,0,5,1)", 5.0)

        // Pieces that are not used may be impossible or empty; those that are reached may not.
        assertCalculates("piecewise(1/0,0,7,1,sqrt(-1),1)", 7.0)
        assertCalculates("piecewise(,0,7,1,,)", 7.0)
        assertFails("piecewise(1/0,1)", CalculatorError.DIVISION_BY_ZERO, 13)
        assertFails("piecewise(1,0,,1)", CalculatorError.SYNTAX, 14)
        assertFails("piecewise(1,,2,1)", CalculatorError.SYNTAX, 12)
        assertFails("piecewise(1,1/0,2,1)", CalculatorError.DIVISION_BY_ZERO, 15)
        assertFails("2+piecewise(1,0,2,0)", CalculatorError.DOMAIN, 19)
        listOf(1, 3, 11, 12).forEach { count ->
            assertFails("piecewise(${List(count) { "1" }.joinToString(",")})", CalculatorError.ARGUMENT, 9 + 2 * count)
        }

        // It is an ordinary operand: it nests, multiplies, and works in scoped and named expressions.
        assertCalculates("2piecewise(3,1)^2", 18.0)
        assertCalculates("piecewise(piecewise(1/0,0,4,1),piecewise(1,1),9,1)", 4.0)
        assertCalculates("Σ(piecewise(X,X≤2,0,X>2),X,1,5)", 3.0)
        assertCalculates("nDeriv(piecewise(X^2,X<9,1,1),X,3)", 6.0, 1e-9)
        assertCalculates("X", 3.0)
        YEqualsMemory.setEquation(0, "piecewise(1/X,X≠0,8,1)")
        YEqualsMemory.setEquation(1, "piecewise(Y₁+1,Y₁>7,0,1)")
        submitRaw("0->X")
        assertCalculates("Y₂", 9.0)
        assertEquals(listOf(9.0, 0.0), listOf(0.0, 2.0).map { CalculatorDisplayMemory.evaluateForGraph("Y₂", it) })
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("piecewise(1,X>5)", 2.0))
        YEqualsMemory.setEquation(0, "piecewise(Y₂,1)")
        assertIs<HomeOutcome.Failed>(calculate("Y₂"))

        // Long work counts and can be stopped inside a piece, but only in the pieces that are read.
        val long = "Σ(X,X,1,99999999)"
        assertCalculates("piecewise($long,0,7,1)", 7.0)
        listOf("piecewise($long,1)", "piecewise(1,$long)").forEach {
            assertEquals(CalculatorError.WORK_LIMIT, assertIs<HomeOutcome.Failed>(calculate(it)).failure.error, it)
        }
        val keys = TemplateKeys()
        CalculatorDisplayMemory.appendRecalledHistory("piecewise($long,1)")
        stoppedBeforeItRuns {
            keys.press(CalculatorKey.ENTER)
            assertTrue(keys.state.calculation != null)
            keys.press(CalculatorKey.ON)
        }
        settle(keys.controller)
        assertEquals(CalculatorError.BREAK, keys.state.homeError?.failure?.error)
        keys.press(CalculatorKey.DIGIT_2)
        // A stop has no exact place, so Goto returns to the end of the unchanged entry.
        assertEquals(null to "piecewise($long,1)", keys.state.template to CalculatorDisplayMemory.current())
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()

        // Complex values are kept. Conditions have to be real, and lists are not calculated yet.
        selectRectangularComplexMode()
        assertEquals("2i", submitRaw("piecewise(2i,1,3,1)"))
        assertFails("piecewise(1,i)", CalculatorError.DATA_TYPE, 13)
        listOf("piecewise({1,2},1)", "piecewise(1,{1,0})").forEach {
            assertEquals(CalculatorError.UNSUPPORTED_LIST, assertIs<HomeOutcome.Failed>(calculate(it)).failure.error, it)
        }
        // A failed store changes nothing, a successful one keeps the full value.
        submitRaw("piecewise(1/3,1)->A")
        val third = CalculatorVariableMemory.value(CalculatorVariable.A)
        assertEquals("ERROR: DOMAIN", submitRaw("piecewise(5,0)->A"))
        assertEquals(third, CalculatorVariableMemory.value(CalculatorVariable.A))
        assertCalculates("A-1/3", 0.0)
    }

    @Test
    fun onlyPiecewiseConditionsReadIntervals() {
        fun holds(x: Int, condition: String): Boolean {
            submitRaw("$x->X")
            return submitRaw("piecewise(1,$condition,0,1)") == "1"
        }
        assertEquals(listOf(false, true, true, false), listOf(1, 2, 4, 5).map { holds(it, "2≤X<5") })
        assertEquals(listOf(false, true, true), listOf(2, 3, 5).map { holds(it, "2<X≤5") })
        assertEquals(listOf(true, false, true), listOf(1, 3, 6).map { holds(it, "not(2≤X<5)") })
        assertEquals(listOf(true, false), listOf(3, 9).map { holds(it, "(2<X<5)and1") })
        assertEquals(listOf(true, false), listOf(7, 1).map { holds(it, "7=X=7") })
        assertFalse(holds(1, "2<X>-1"))
        assertTrue(holds(3, "2<X<5or7<X<9"))
        assertTrue(holds(8, "2<X<5or7<X<9"))
        assertEquals(listOf(true, false), listOf(2, 3).map { holds(it, "0<2X<5") })

        // Everywhere else a chain still compares the truth of the first part with the rest.
        submitRaw("9->X")
        listOf("2<X<5", "piecewise(2<X<5,1)", "piecewise(piecewise(2<X<5,1),1)").forEach { assertCalculates(it, 1.0) }
        YEqualsMemory.setEquation(0, "2<X<5")
        assertCalculates("piecewise(4,Y₁,3,1)", 4.0)
        listOf("2<3<5" to 15, "X=7=7" to 15, "1<X<20<8" to 18).forEach { (condition, position) ->
            assertFails("piecewise(1,$condition)", CalculatorError.SYNTAX, position)
        }
    }

    /** Presses keys on a new session, with the few steps every template test needs. */
    private class TemplateKeys {
        val session = CalculatorSession()
        val controller get() = session.controller
        val state get() = controller.state
        val template get() = state.template as PiecewiseTemplateState
        val calculus get() = state.template as CalculusTemplateState

        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }

        fun type(text: String) = text.forEach { character ->
            press(
                when (character) {
                    'X' -> CalculatorKey.VARIABLE
                    '+' -> CalculatorKey.ADD
                    '/' -> CalculatorKey.DIVIDE
                    '-' -> CalculatorKey.NEGATIVE
                    '(' -> CalculatorKey.OPEN_PARENTHESIS
                    ')' -> CalculatorKey.CLOSE_PARENTHESIS
                    ',' -> CalculatorKey.COMMA
                    else -> CalculatorKey.valueOf("DIGIT_$character")
                }
            )
        }

        fun relation(row: Int) =
            press(CalculatorKey.SECOND, CalculatorKey.MATH, CalculatorKey.valueOf("DIGIT_$row"))

        /** MATH B, then the number of pieces. */
        fun ask() = press(CalculatorKey.MATH, CalculatorKey.ALPHA, CalculatorKey.APPS)

        fun open(pieces: Int) {
            ask()
            press(CalculatorKey.valueOf("DIGIT_$pieces"), CalculatorKey.ENTER)
        }
    }

    @Test
    fun piecewiseAsksForItsPiecesAndPutsEveryBoxInTheLine() {
        val keys = TemplateKeys()
        val state = keys.state
        keys.type("2+")
        keys.ask()
        assertEquals(CalculatorView.HOME to 3, state.view to state.pieceCount!!.count)
        keys.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.RIGHT)
        assertEquals(1, state.pieceCount!!.count)
        keys.press(CalculatorKey.LEFT, CalculatorKey.DOWN)
        assertEquals(5 to PieceCountState.Choice.OK, state.pieceCount!!.let { it.count to it.choice })
        keys.press(CalculatorKey.RIGHT, CalculatorKey.ENTER)
        assertEquals(listOf(null, null, "2+"), listOf(state.pieceCount, state.template, CalculatorDisplayMemory.current()))
        listOf(CalculatorKey.CLEAR, CalculatorKey.GRAPH).forEach {
            keys.ask()
            keys.press(it)
            assertEquals(null to "2+", state.pieceCount to CalculatorDisplayMemory.current())
        }
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)

        // Digits answer the question even while A-LOCK is on.
        keys.ask()
        keys.press(CalculatorKey.SECOND, CalculatorKey.ALPHA, CalculatorKey.DIGIT_2, CalculatorKey.ENTER, CalculatorKey.ALPHA)
        assertEquals(2 to "2+", keys.template.pieces to CalculatorDisplayMemory.current())
        keys.type("X")
        keys.press(CalculatorKey.SQUARE, CalculatorKey.RIGHT)
        keys.type("X")
        keys.relation(5)
        keys.type("1")
        assertTrue(keys.template.conditionSelected)
        keys.press(CalculatorKey.DOWN)
        assertEquals(1 to true, keys.template.selectedPiece to keys.template.conditionSelected)
        // A row of the CONDITIONS menu, then the end it leaves open at the cursor.
        keys.press(CalculatorKey.SECOND, CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_3)
        keys.type("1")
        keys.press(CalculatorKey.UP, CalculatorKey.DOWN, CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.LEFT)
        assertEquals(1 to false, keys.template.selectedPiece to keys.template.conditionSelected)
        keys.type("4")
        assertEquals(listOf("X²", "X<1", "4", "X≥1"), keys.template.fields.map { it.text })
        assertEquals("2+", CalculatorDisplayMemory.current())

        // Editing inside a box: overwrite, insert, delete, sign and clear stay in that box.
        keys.type("56")
        keys.press(CalculatorKey.LEFT, CalculatorKey.LEFT)
        keys.type("7")
        keys.press(CalculatorKey.SECOND, CalculatorKey.DELETE)
        keys.type("8")
        assertEquals("4786", keys.template.active.text)
        keys.press(CalculatorKey.DELETE)
        // The sign starts a factor of its own here.
        keys.press(CalculatorKey.NEGATIVE)
        assertEquals("478*-", keys.template.active.text)
        keys.controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("478*", keys.template.active.text)
        keys.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals(listOf("X²", "X<1", "", "X≥1"), keys.template.fields.map { it.text })
        keys.press(CalculatorKey.SECOND, CalculatorKey.DELETE)
        keys.type("4")

        // Enter finishes the template and calculates the line; the raw answer is an ordinary Ans.
        storeValue("3", CalculatorVariable.X)
        keys.press(CalculatorKey.ENTER)
        val entry = CalculatorDisplayMemory.allSubmitted().last()
        assertEquals("2+piecewise(X²,X<1,4,X≥1)" to "6", entry.input to entry.result)
        assertEquals(null, state.template)
    }

    private fun storeValue(value: String, variable: CalculatorVariable) =
        CalculatorVariableMemory.set(variable, BigDecimal(value))

    @Test
    fun openPiecewiseTemplatesReopenAndNeverLoseWhatWasTyped() {
        val keys = TemplateKeys()
        val state = keys.state
        fun leftBehind(line: String) {
            assertEquals(null, state.template)
            assertEquals(line, CalculatorDisplayMemory.current())
        }

        // Right leaves behind the last box; an empty template is kept as text too. Left enters it again.
        keys.open(1)
        keys.type("5")
        keys.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT)
        leftBehind("piecewise(5,)")
        keys.press(CalculatorKey.LEFT)
        assertTrue(keys.template.conditionSelected)
        keys.type("(1")
        keys.press(CalculatorKey.RIGHT)
        leftBehind("piecewise(5,(1))")
        keys.type("+2")
        keys.press(CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.LEFT)
        keys.press(*Array(6) { CalculatorKey.LEFT })
        leftBehind("piecewise(5,(1))+2")
        assertEquals(0, CalculatorDisplayMemory.cursorPosition())
        keys.press(CalculatorKey.RIGHT)
        assertEquals(0 to 0, keys.template.selectedIndex to keys.template.active.cursor)
        keys.type("7")
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        leftBehind("piecewise(7,(1))+2")
        keys.press(CalculatorKey.ENTER)
        assertEquals("9", CalculatorDisplayMemory.allSubmitted().last().result)

        // Clear in a template without text removes it, also one that was in the line before.
        keys.open(2)
        keys.press(CalculatorKey.CLEAR)
        leftBehind("")
        keys.type("3")
        keys.open(1)
        keys.type("4")
        keys.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.LEFT, CalculatorKey.LEFT)
        keys.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        leftBehind("3")

        // Every way out of the view keeps the boxes, with an open fraction in them if it is complete.
        listOf(CalculatorKey.Y_EQUALS, CalculatorKey.WINDOW, CalculatorKey.GRAPH, CalculatorKey.TRACE, CalculatorKey.MODE).forEach { way ->
            CalculatorDisplayMemory.clearCurrent()
            keys.open(1)
            keys.press(CalculatorKey.ALPHA, CalculatorKey.Y_EQUALS, CalculatorKey.DIGIT_1)
            assertTrue(state.fractionTemplate != null, way.name)
            keys.type("1")
            keys.press(CalculatorKey.DOWN)
            keys.type("2")
            keys.press(way)
            leftBehind("piecewise(frac(1,2),)")
            assertEquals(null, state.fractionTemplate)
            keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        }

        // Menus, CATALOG and RCL lie over the template and paste into its box.
        CalculatorDisplayMemory.clearCurrent()
        keys.open(1)
        keys.press(CalculatorKey.MATH, CalculatorKey.CLEAR)
        assertEquals(CalculatorView.HOME, state.view)
        keys.press(CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.DIGIT_1)
        keys.type("X)")
        assertEquals("abs(X)", keys.template.active.text)
        keys.press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0, CalculatorKey.CLEAR, CalculatorKey.RIGHT)
        storeValue("6", CalculatorVariable.B)
        keys.press(CalculatorKey.SECOND, CalculatorKey.STORE, CalculatorKey.ALPHA, CalculatorKey.APPS, CalculatorKey.ENTER)
        assertEquals("6", keys.template.active.text)
        // Another template, a list or a store has no place in a box, and says so without closing it.
        keys.ask()
        assertEquals(CalculatorView.COMPACT_MENU to null, state.view to state.pieceCount)
        keys.press(CalculatorKey.CLEAR, CalculatorKey.STORE)
        assertEquals(listOf("abs(X)", "6"), keys.template.fields.map { it.text })
        keys.press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
        state.catalog!!.move(CalculatorCatalog.entries.indexOfFirst { it.name == "piecewise(" })
        keys.press(CalculatorKey.ENTER)
        assertEquals(CatalogOrigin.PIECEWISE_FIELD, state.catalog?.origin)
        assertTrue(state.catalog!!.refusal != null)
        keys.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR, CalculatorKey.RIGHT)
        leftBehind("piecewise(abs(X),6)")

        // Letter rows of a menu belong to the menu, whichever template is under it.
        listOf(false, true).forEach { insidePiecewise ->
            CalculatorDisplayMemory.clearCurrent()
            if (insidePiecewise) keys.open(1)
            keys.press(CalculatorKey.ALPHA, CalculatorKey.Y_EQUALS, CalculatorKey.DIGIT_1)
            keys.press(CalculatorKey.MATH, CalculatorKey.ALPHA, CalculatorKey.DOWN)
            assertEquals(CalculatorView.COMPACT_MENU, state.view)
            keys.press(CalculatorKey.ALPHA, CalculatorKey.MATH)
            assertEquals(CalculatorView.HOME to "logBASE(", state.view to state.fractionTemplate!!.field(0))
            state.fractionTemplate = null
            state.template = null
        }

        CalculatorDisplayMemory.clearCurrent()
        keys.open(1)
        keys.press(CalculatorKey.RIGHT)
        keys.type("6")
        val spoken = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Entry, state.view, ModifierLayer.NORMAL, false, null, CalculatorBindingLabels(),
            template = state.template
        )
        assertEquals("MI-84 Calculator, Piecewise, piece 1 of 1, condition 6", spoken.title)
        keys.press(CalculatorKey.RIGHT)

        // Delete, Backspace and overwriting treat a finished template as one unit.
        keys.type("+")
        keys.controller.dispatchCommand(CalculatorCommand.Backspace)
        keys.controller.dispatchCommand(CalculatorCommand.Backspace)
        leftBehind("")
    }

    @Test
    fun piecewiseErrorsGoToTheirBoxAndCorrectionsCalculate() {
        val keys = TemplateKeys()
        val state = keys.state
        keys.type("1+")
        keys.open(2)
        keys.type("5")
        keys.press(CalculatorKey.RIGHT)
        keys.type("0")
        keys.press(CalculatorKey.RIGHT)
        keys.type("6/0")
        keys.press(CalculatorKey.RIGHT)
        keys.type("0")
        keys.press(CalculatorKey.ENTER)
        // No piece applies: the place is behind the last condition.
        assertEquals(CalculatorError.DOMAIN, state.homeError?.failure?.error)
        keys.press(CalculatorKey.DIGIT_2)
        assertEquals(listOf(3, 1), listOf(keys.template.selectedIndex, keys.template.active.cursor))
        keys.press(CalculatorKey.CLEAR)
        keys.type("1")
        keys.press(CalculatorKey.ENTER)
        assertEquals(CalculatorError.DIVISION_BY_ZERO, state.homeError?.failure?.error)
        keys.press(CalculatorKey.DIGIT_2)
        assertEquals(listOf(2, 3), listOf(keys.template.selectedIndex, keys.template.active.cursor))
        keys.press(CalculatorKey.LEFT)
        keys.type("2")
        keys.press(CalculatorKey.ENTER)
        assertEquals("1+piecewise(5,0,6/2,1)" to "4", CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })

        // An empty box that is reached, and an error inside a function behind Home.
        keys.open(1)
        keys.type("3")
        keys.press(CalculatorKey.ENTER, CalculatorKey.DIGIT_2)
        assertEquals(1, keys.template.selectedIndex)
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()
        YEqualsMemory.setEquation(3, "2piecewise(1,X>50,1/0,1)")
        CalculatorDisplayMemory.appendRecalledHistory("Y₄")
        keys.press(CalculatorKey.ENTER, CalculatorKey.DIGIT_2)
        assertEquals(CalculatorView.Y_EQUALS to 3, state.view to YEqualsMemory.selectedIndex)
        assertEquals(CalculatorView.Y_EQUALS to 2, keys.template.place.view to keys.template.selectedIndex)
        keys.press(CalculatorKey.CLEAR)
        keys.type("8")
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        assertEquals("2piecewise(1,X>50,8,1)", YEqualsMemory.equation(3))
    }

    @Test
    fun piecewiseWorksInEveryEditorAndSurvivesRestart() {
        val keys = TemplateKeys()
        val state = keys.state
        // Y=: five full boxes, one unit of the line, and Down or Enter goes to the next function.
        keys.press(CalculatorKey.Y_EQUALS)
        keys.open(5)
        repeat(5) { piece ->
            keys.type("X+${piece}11111")
            keys.press(CalculatorKey.RIGHT)
            keys.type("X")
            keys.relation(5)
            keys.type("${piece + 1}")
            if (piece < 4) keys.press(CalculatorKey.RIGHT)
        }
        assertEquals("", YEqualsMemory.equation(0))
        keys.press(CalculatorKey.DOWN)
        val stored = (0..4).joinToString(",", "piecewise(", ")") { "X+${it}11111,X<${it + 1}" }
        assertEquals(stored to 1, YEqualsMemory.equation(0) to YEqualsMemory.selectedIndex)
        assertEquals(listOf(11111.0, 311114.5, null), listOf(0.0, 3.5, 5.0).map { CalculatorDisplayMemory.evaluateForGraph("Y₁", it) })
        keys.press(CalculatorKey.UP)
        keys.type("+1")
        assertEquals("$stored+1", YEqualsMemory.equation(0))
        assertEquals(stored.length + 2, YEqualsMemory.cursor(0))
        keys.press(CalculatorKey.LEFT, CalculatorKey.LEFT)
        keys.press(CalculatorKey.LEFT)
        assertEquals(9 to CalculatorView.Y_EQUALS, keys.template.selectedIndex to keys.template.place.view)
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)

        // TABLE and a stored function show the same values; a value without a piece is undefined.
        CalculatorDisplayMemory.appendRecalledHistory(stored)
        storeValue("2", CalculatorVariable.X)
        keys.press(CalculatorKey.ENTER)
        assertEquals("211113", CalculatorDisplayMemory.allSubmitted().last().result)
        val history = CalculatorDisplayMemory.allSubmitted()
        resetYEqualsMemory()
        resetDisplayMemory()
        invokePrivateNoArg(YEqualsMemory, "load")
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals("$stored+1", YEqualsMemory.equation(0))
        assertEquals(history, CalculatorDisplayMemory.allSubmitted())
        val line = CalculatorDisplayMemory.historyLineFromNewest(2)!!
        assertEquals(stored, CalculatorDisplayMemory.editableTextForHistoryLine(line))

        // WINDOW takes the template as one value; TblStart and the solver use the same boxes.
        keys.press(CalculatorKey.WINDOW, CalculatorKey.CLEAR)
        keys.open(2)
        keys.type("-12")
        keys.press(CalculatorKey.RIGHT)
        keys.type("1")
        keys.press(CalculatorKey.ENTER)
        assertEquals("piecewise(-12,1,,)", WindowSettingsMemory.value(0))
        assertEquals(-12.0, keys.controller.readGraphWindow()?.xMin)
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE, CalculatorKey.MATH, CalculatorKey.ALPHA, CalculatorKey.PROGRAM)
        assertEquals(CalculatorView.SOLVER, state.view)
        keys.open(1)
        keys.type("X+1")
        keys.press(CalculatorKey.RIGHT)
        keys.type("1")
        keys.press(CalculatorKey.DOWN)
        assertEquals("piecewise(X+1,1)", SolverMemory.sides[0].text)
        SolverMemory.edit(0) { it.clear() }
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)

        // The line's own limits: a template counts as one character, and four fit in a line.
        CalculatorDisplayMemory.clearCurrent()
        repeat(EntryCapacity.MAXIMUM_TEMPLATES) {
            keys.open(1)
            keys.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT)
        }
        val full = CalculatorDisplayMemory.current()
        assertEquals("piecewise(,)".repeat(4), full)
        keys.press(CalculatorKey.MATH, CalculatorKey.ALPHA, CalculatorKey.APPS)
        assertEquals(null to full, state.pieceCount to CalculatorDisplayMemory.current())
        // Damaged text loads as it is and never opens a template.
        listOf("piecewise(1", "piecewise(1,2,3)", "piecewise()").forEach {
            assertEquals(null, BoxTemplateState.reopen(TemplatePlace(CalculatorView.HOME, start = 0, original = it), atEnd = true), it)
        }
        assertEquals("piecewise((1),2,(3,4),{5})", PiecewiseNotation.text(listOf("1)", "2", "3,4", "{5")))
    }

    @Test
    fun calculusTemplatesGoThroughTheirBoxesInTheObservedOrder() {
        val keys = TemplateKeys()
        val state = keys.state
        fun leftBehind(line: String) {
            assertEquals(null, state.template)
            assertEquals(line, CalculatorDisplayMemory.current())
        }

        // nDeriv(: the letter of a key names the variable without ALPHA and goes on to the next box.
        keys.type("2+")
        keys.press(CalculatorKey.MATH, CalculatorKey.DIGIT_8)
        assertEquals("2+" to CalculusBox.VARIABLE, CalculatorDisplayMemory.current() to keys.calculus.selectedBox)
        assertEquals(ModifierLayer.ALPHA to ModifierLayer.NORMAL, keys.controller.effectiveModifierLayer() to state.modifier)
        keys.press(CalculatorKey.DIGIT_5)
        assertEquals("U" to CalculusBox.EXPRESSION, keys.calculus.text(CalculusBox.VARIABLE) to keys.calculus.selectedBox)
        assertEquals(ModifierLayer.NORMAL, keys.controller.effectiveModifierLayer())
        // Going back, another letter replaces it; signs, digits and menus have no place there.
        keys.press(CalculatorKey.LEFT, CalculatorKey.NEGATIVE, CalculatorKey.DIGIT_0, CalculatorKey.DECIMAL)
        assertEquals("U" to CalculusBox.VARIABLE, keys.calculus.active.text to keys.calculus.selectedBox)
        keys.press(CalculatorKey.VARIABLE)
        keys.type("X")
        keys.press(CalculatorKey.SQUARE, CalculatorKey.RIGHT)
        keys.type("5")
        assertEquals(CalculusBox.VALUE, keys.calculus.selectedBox)
        // Boxes above and below each other; the one of the variable is reached sideways.
        keys.press(CalculatorKey.UP)
        assertEquals(CalculusBox.EXPRESSION, keys.calculus.selectedBox)
        keys.press(CalculatorKey.DOWN, CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals("2+nDeriv(X²,X,5)" to "12", CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })

        // fnInt(: limits first, and the letter behind the last box leaves the template.
        keys.press(CalculatorKey.ALPHA, CalculatorKey.WINDOW, CalculatorKey.DIGIT_3)
        assertEquals(CalculusBox.LOWER, keys.calculus.selectedBox)
        keys.type("0")
        keys.press(CalculatorKey.UP)
        assertEquals("" to CalculusBox.EXPRESSION, keys.calculus.active.text to keys.calculus.selectedBox)
        keys.press(CalculatorKey.UP)
        assertEquals(CalculusBox.UPPER, keys.calculus.selectedBox)
        keys.type("3")
        keys.press(CalculatorKey.RIGHT)
        keys.type("X")
        keys.press(CalculatorKey.SQUARE, CalculatorKey.RIGHT, CalculatorKey.STORE)
        leftBehind("fnInt(X²,X,0,3)")
        keys.type("+1")
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals("10", CalculatorDisplayMemory.allSubmitted().last().result)

        // Σ( from CATALOG, over the open template of which menus, RCL and CATALOG paste into the box.
        keys.press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
        state.catalog!!.move(CalculatorCatalog.entries.indexOfFirst { it.name == "Σ(" })
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals(null to CalculusBox.VARIABLE, state.catalog to keys.calculus.selectedBox)
        // The box of the variable refuses all of them, and CATALOG says why.
        keys.press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0, CalculatorKey.ENTER)
        assertEquals(CatalogOrigin.VARIABLE_FIELD, state.catalog?.origin)
        assertTrue(state.catalog!!.helpOpen)
        keys.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR, CalculatorKey.ALPHA, CalculatorKey.VARIABLE)
        assertEquals(null, state.fractionTemplate)
        keys.controller.dispatchCommand(CalculatorCommand.OpenCompactMenu(CompactMenuId.MATH))
        keys.press(CalculatorKey.DIGIT_4)
        assertEquals("" to CalculatorView.COMPACT_MENU, keys.calculus.active.text to state.view)
        keys.press(CalculatorKey.CLEAR, CalculatorKey.MATH, CalculatorKey.RIGHT)
        assertEquals("A" to CalculusBox.UPPER, keys.calculus.text(CalculusBox.VARIABLE) to keys.calculus.selectedBox)
        keys.press(CalculatorKey.LEFT)
        keys.type("1")
        keys.press(CalculatorKey.RIGHT)
        storeValue("4", CalculatorVariable.B)
        keys.press(CalculatorKey.SECOND, CalculatorKey.STORE, CalculatorKey.ALPHA, CalculatorKey.APPS, CalculatorKey.ENTER)
        keys.press(CalculatorKey.RIGHT, CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.DIGIT_1)
        keys.press(CalculatorKey.ALPHA, CalculatorKey.MATH, CalculatorKey.CLOSE_PARENTHESIS)
        assertEquals("abs(A)", keys.calculus.active.text)
        assertEquals(
            "MI-84 Calculator, Summation, expression abs(A)",
            CalculatorNarration.describeWidget(
                CalculatorFocusTarget.Entry, state.view, ModifierLayer.NORMAL, false, null, CalculatorBindingLabels(),
                template = state.template
            ).title
        )
        keys.press(CalculatorKey.RIGHT)
        leftBehind("Σ(abs(A),A,1,4)")
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals("10", CalculatorDisplayMemory.allSubmitted().last().result)

        // 2nd ENTRY brings the call back, which opens again from either side with its boxes.
        keys.press(CalculatorKey.SECOND, CalculatorKey.ENTER)
        leftBehind("Σ(abs(A),A,1,4)")
        keys.press(CalculatorKey.LEFT)
        assertEquals(CalculusBox.EXPRESSION to 6, keys.calculus.selectedBox to keys.calculus.active.cursor)
        keys.press(CalculatorKey.UP, CalculatorKey.UP)
        assertEquals(1, state.historyNavigationPosition)
        keys.press(CalculatorKey.DOWN)
        // The sign before it belongs to the whole call, and Delete, Backspace and overwriting take it as one unit.
        keys.controller.dispatchCommand(CalculatorCommand.LineStart)
        keys.press(CalculatorKey.SECOND, CalculatorKey.DELETE, CalculatorKey.NEGATIVE)
        leftBehind("-Σ(abs(A),A,1,4)")
        keys.controller.dispatchCommand(CalculatorCommand.LineEnd)
        keys.controller.dispatchCommand(CalculatorCommand.Backspace)
        leftBehind("-")
    }

    @Test
    fun calculusTemplatesKeepThePrecisionNestAndNeverLoseWhatWasTyped() {
        val keys = TemplateKeys()
        val state = keys.state
        fun line() = CalculatorDisplayMemory.current()
        fun recall(text: String) {
            while (state.template != null) keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory(text)
        }

        // A comma behind the last argument asks for the step, one in brackets does not.
        keys.press(CalculatorKey.MATH, CalculatorKey.DIGIT_8)
        keys.type("XX")
        keys.press(CalculatorKey.RIGHT, CalculatorKey.MATH, CalculatorKey.RIGHT, CalculatorKey.DIGIT_7)
        keys.type("1,2),")
        assertEquals("max(1,2)" to CalculusBox.PRECISION, keys.calculus.text(CalculusBox.VALUE) to keys.calculus.selectedBox)
        keys.press(CalculatorKey.DECIMAL)
        keys.type("1")
        keys.press(CalculatorKey.RIGHT)
        assertEquals("nDeriv(X,X,max(1,2),.1)", line())
        keys.press(CalculatorKey.LEFT)
        assertEquals(CalculusBox.PRECISION, keys.calculus.selectedBox)
        // Left empty, it is not stored.
        keys.press(CalculatorKey.CLEAR, CalculatorKey.RIGHT)
        assertEquals("nDeriv(X,X,max(1,2))", line())
        // The tolerance follows the upper limit, and going through a saved call only gives its power the box it is shown in.
        recall("fnInt(X^2,X,0,1,1EE-5)")
        keys.press(CalculatorKey.LEFT)
        assertEquals(CalculusKind.INTEGRAL.entryOrder to CalculusBox.VARIABLE, keys.calculus.boxes to keys.calculus.selectedBox)
        repeat(20) { if (state.template != null) keys.press(CalculatorKey.LEFT) }
        assertEquals("fnInt(X^(2),X,0,1,1EE-5)" to 0, line() to CalculatorDisplayMemory.cursorPosition())

        // Every way out keeps the boxes of every level, and a comma or bracket cannot reach out of its box.
        listOf(CalculatorKey.Y_EQUALS, CalculatorKey.WINDOW, CalculatorKey.GRAPH, CalculatorKey.TRACE, CalculatorKey.STAT).forEach { way ->
            recall("5+")
            keys.press(CalculatorKey.ALPHA, CalculatorKey.WINDOW, CalculatorKey.DIGIT_4)
            keys.type("X1,2")
            keys.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.MATH, CalculatorKey.DIGIT_9)
            assertEquals(2, state.template!!.level)
            keys.type("(3")
            keys.press(CalculatorKey.RIGHT, CalculatorKey.ALPHA, CalculatorKey.Y_EQUALS, CalculatorKey.DIGIT_1)
            keys.type("1")
            keys.press(CalculatorKey.DOWN)
            keys.type("2")
            if (way == CalculatorKey.STAT) {
                // Closing a menu goes back to the open box; the menu's own screens leave it.
                keys.press(way, CalculatorKey.CLEAR)
                assertEquals(2, state.template?.level)
                keys.press(way, CalculatorKey.ENTER)
            } else {
                keys.press(way)
            }
            assertEquals(null to null, state.template to state.fractionTemplate, way.name)
            assertEquals("5+Σ(fnInt(,,(3),frac(1,2)),X,(1,2),)", line(), way.name)
            keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        }

        // Clear empties a box, then an empty template, also one that was in the line before.
        recall("3+nDeriv(X,,)")
        keys.press(CalculatorKey.LEFT, CalculatorKey.LEFT)
        assertEquals(CalculusBox.EXPRESSION, keys.calculus.selectedBox)
        keys.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals("3+" to null, line() to state.template)

        // The fifth level is text, a piecewise box holds calculus, and nothing in one holds another piecewise.
        recall("")
        keys.open(1)
        repeat(4) { keys.press(CalculatorKey.MATH, CalculatorKey.DIGIT_9) }
        assertEquals(4 to "fnInt(", state.template!!.level to keys.calculus.active.text)
        keys.ask()
        assertEquals(CalculatorView.COMPACT_MENU to null, state.view to state.pieceCount)
        keys.press(CalculatorKey.CLEAR, CalculatorKey.SECOND, CalculatorKey.MODE)
        assertEquals("piecewise(fnInt(,,fnInt(,,fnInt(,,fnInt(),),),),)", line())
        keys.press(CalculatorKey.CLEAR)

        // INS changed while the template is open does not change how it enters the line.
        recall("X".repeat(200))
        CalculatorDisplayMemory.placeCursor(4)
        keys.press(CalculatorKey.MATH, CalculatorKey.DIGIT_8, CalculatorKey.SECOND, CalculatorKey.DELETE)
        keys.type("X")
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        assertEquals("XXXXnDeriv(,X,)" + "X".repeat(195), line())
        assertTrue(state.insertMode)
        // A line without room refuses a new template; the number of calls has its own limit.
        CalculatorDisplayMemory.placeCursor(0)
        keys.press(CalculatorKey.MATH, CalculatorKey.DIGIT_8)
        assertEquals(null, state.template)
        recall("Σ(,,,)".repeat(5))
        keys.press(CalculatorKey.MATH, CalculatorKey.DIGIT_0)
        assertEquals(null to "Σ(,,,)".repeat(5), state.template to line())
    }

    @Test
    fun nestedTemplatesStopTypingAtTheStoredLengthInsteadOfLosingIt() {
        val digits = "1".repeat(31)
        val inner = "Σ($digits,X,$digits,$digits)".repeat(EntryCapacity.MAXIMUM_CALCULUS)
        val middle = "Σ(X,X,$inner,$inner)"
        val whole = "Σ(X,X,$middle,1)"
        val place = TemplatePlace(CalculatorView.HOME, start = 0, original = whole)
        val outer = BoxTemplateState.reopen(place, atEnd = true)!!.apply { selectAt(whole.lastIndex) }
        // One unit of the line, however long it is; a box that is one level up counts with what is in it.
        assertTrue(EntryCapacity.fits("$whole+1", 3))
        outer.edit { it.append(middle, insertMode = true) }
        assertEquals(whole, outer.expression)
        outer.edit { it.append("+1", insertMode = true) }
        assertEquals("Σ(X,X,$middle,1+1)", outer.expression)
        val nested = BoxTemplateState.reopen(TemplatePlace(CalculatorView.HOME, outer, insertMode = true), atEnd = false)
        assertEquals(null, nested)
        val opened = CalculusTemplateState(CalculusKind.SUMMATION, TemplatePlace(CalculatorView.HOME, outer, insertMode = true))
        opened.moveVertically(-1)
        opened.edit { it.append(inner, insertMode = true) }
        assertEquals(inner, opened.active.text)
        opened.moveVertically(-1)
        opened.edit { it.append(inner, insertMode = true) }
        assertEquals("", opened.active.text)
    }

    @Test
    fun calculusErrorsGoToTheirBoxAndTheEvaluationIsUnchanged() {
        val keys = TemplateKeys()
        val state = keys.state
        // An empty box, a division in a nested limit, and a correction there.
        CalculatorDisplayMemory.appendRecalledHistory("1+nDeriv(X^2,X,)")
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        keys.press(CalculatorKey.DIGIT_2)
        assertEquals(CalculusBox.VALUE, keys.calculus.selectedBox)
        keys.type("3")
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals("1+nDeriv(X^2,X,3)" to "7", CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })
        CalculatorDisplayMemory.appendRecalledHistory("nDeriv(fnInt(T,T,1/0,X),X,2)")
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals(CalculatorError.DIVISION_BY_ZERO, state.homeError?.failure?.error)
        keys.press(CalculatorKey.DIGIT_2)
        assertEquals(listOf(2, CalculusBox.LOWER, 3), listOf(state.template!!.level, keys.calculus.selectedBox, keys.calculus.active.cursor))
        keys.press(CalculatorKey.LEFT)
        keys.type("1")
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals("nDeriv(fnInt(T,T,1/1,X),X,2)", CalculatorDisplayMemory.allSubmitted().last().input)
        assertEquals(submitRaw("nDeriv(fnInt(T,T,1/1,X),X,2)"), CalculatorDisplayMemory.allSubmitted().dropLast(1).last().result)

        // The error of a Y function opens the box in Y=, and a solver error the one in its side.
        YEqualsMemory.setEquation(2, "2Σ(1/(A-2),A,1,3)")
        CalculatorDisplayMemory.appendRecalledHistory("Y₃")
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        keys.press(CalculatorKey.DIGIT_2)
        assertEquals(CalculatorView.Y_EQUALS to 2, state.view to YEqualsMemory.selectedIndex)
        assertEquals(CalculusBox.EXPRESSION, keys.calculus.selectedBox)
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)
        assertEquals("2Σ(1/(A-2),A,1,3)", YEqualsMemory.equation(2))
        CalculatorDisplayMemory.clearCurrent()

        // Boxes and typed text give the same raw answer, and neither touches the bound variable.
        storeValue("7", CalculatorVariable.X)
        val typed = submitRaw("fnInt(sin(X),X,0,1)")
        keys.press(CalculatorKey.MATH, CalculatorKey.DIGIT_9)
        keys.type("0")
        keys.press(CalculatorKey.RIGHT)
        keys.type("1")
        keys.press(CalculatorKey.RIGHT, CalculatorKey.SIN)
        keys.type("X)")
        keys.press(CalculatorKey.RIGHT, CalculatorKey.VARIABLE, CalculatorKey.ENTER)
        settle(keys.controller)
        val (first, second) = CalculatorDisplayMemory.allSubmitted().takeLast(2)
        assertEquals(typed to first, second.result to second)
        assertEquals(BigDecimal(7), CalculatorVariableMemory.value(CalculatorVariable.X).real)
    }

    @Test
    fun calculusTemplatesWorkInEveryEditorAndOldAndNewLinesReload() {
        val keys = TemplateKeys()
        val state = keys.state
        val long = "123456789+123456789+123456789+X"
        // Y=: boxes hold more than the line ever could, which is one unit of it and survives a restart.
        keys.press(CalculatorKey.Y_EQUALS, CalculatorKey.MATH, CalculatorKey.DIGIT_8)
        keys.type("X$long")
        keys.press(CalculatorKey.RIGHT)
        keys.type(long)
        assertEquals("", YEqualsMemory.equation(0))
        keys.press(CalculatorKey.DOWN)
        val stored = "nDeriv($long,X,$long)"
        assertEquals(stored to 1, YEqualsMemory.equation(0) to YEqualsMemory.selectedIndex)
        // Text that an older version saved: whole, unfinished and with a step. None of it changes.
        val old = listOf("nDeriv(X^2,X,X)+Σ(A,A,1,3)", "fnInt(X^2,X,0", "nDeriv(X^3,X,X,1EE-2)", "fnInt(X^2,X,3)", "Σ(X,5,1,3)")
        old.forEachIndexed { index, text -> YEqualsMemory.setEquation(index + 1, text) }
        resetYEqualsMemory()
        invokePrivateNoArg(YEqualsMemory, "load")
        assertEquals(listOf(stored) + old, (0..5).map(YEqualsMemory::equation))
        assertEquals(listOf(true, true, false, true, false, false), (0..5).map { CalculusNotation.occursIn(YEqualsMemory.equation(it)) })
        YEqualsMemory.select(3)
        keys.press(CalculatorKey.RIGHT)
        assertEquals("1EE-2" to CalculusBox.VARIABLE, keys.calculus.text(CalculusBox.PRECISION) to keys.calculus.selectedBox)
        keys.press(CalculatorKey.LEFT)
        assertEquals("nDeriv(X^(3),X,X,1EE-2)" to 0, YEqualsMemory.equation(3) to YEqualsMemory.cursor(3))

        // The header of TABLE is plain text: its cursor goes through short calls and keeps long ones whole.
        dispatchSecond(keys.controller, CalculatorKey.GRAPH)
        keys.press(CalculatorKey.RIGHT, CalculatorKey.UP)
        val table = state.table!!
        assertEquals(stored, table.entry)
        keys.press(CalculatorKey.ENTER, CalculatorKey.LEFT)
        assertEquals(0, table.entryCursor)
        keys.press(CalculatorKey.RIGHT, CalculatorKey.ADD, CalculatorKey.DIGIT_1, CalculatorKey.ENTER)
        assertEquals("$stored+1", YEqualsMemory.equation(0))
        keys.press(CalculatorKey.RIGHT, CalculatorKey.UP, CalculatorKey.ENTER, CalculatorKey.LEFT, CalculatorKey.LEFT)
        // Its power has the two parentheses of its box by now.
        assertEquals(old[0].length + 2 - 2, table.entryCursor)
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)

        // WINDOW and both sides of the solver.
        keys.press(CalculatorKey.WINDOW, CalculatorKey.CLEAR, CalculatorKey.MATH, CalculatorKey.DIGIT_0)
        keys.type("X-9")
        keys.press(CalculatorKey.RIGHT)
        keys.type("-9")
        keys.press(CalculatorKey.RIGHT)
        keys.type("X")
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals("Σ(X,X,-9,-9)" to 1, WindowSettingsMemory.value(0) to WindowSettingsMemory.selectedIndex)
        assertEquals(-9.0, keys.controller.readGraphWindow()?.xMin)
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE, CalculatorKey.MATH, CalculatorKey.ALPHA, CalculatorKey.PROGRAM)
        keys.press(CalculatorKey.MATH, CalculatorKey.DIGIT_8)
        keys.type("X")
        keys.type("X")
        keys.press(CalculatorKey.SQUARE, CalculatorKey.RIGHT, CalculatorKey.ALPHA, CalculatorKey.MATH, CalculatorKey.DOWN)
        assertEquals("nDeriv(X²,X,A)" to 1, SolverMemory.sides[0].text to state.solver!!.side)
        keys.type("6")
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals(listOf(CalculatorVariable.A), state.solver!!.variables)
        keys.type("1")
        dispatchAlpha(keys.controller, CalculatorKey.ENTER)
        settle(keys.controller)
        assertEquals(3.0, CalculatorVariableMemory.value(CalculatorVariable.A).real.toDouble(), 1e-6)
        SolverMemory.edit(0) { it.clear() }
        SolverMemory.edit(1) { it.clear() }
        keys.press(CalculatorKey.SECOND, CalculatorKey.MODE)

        // Home history, the entry in progress and its answer.
        storeValue("2", CalculatorVariable.X)
        CalculatorDisplayMemory.appendRecalledHistory("nDeriv(${long.dropLast(1)}X^2,X,X)")
        keys.press(CalculatorKey.ENTER)
        settle(keys.controller)
        val submitted = CalculatorDisplayMemory.allSubmitted()
        keys.press(CalculatorKey.SECOND, CalculatorKey.ENTER)
        val current = CalculatorDisplayMemory.current()
        assertEquals(submitted.last().input, current)
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        assertEquals(submitted to current, CalculatorDisplayMemory.allSubmitted() to CalculatorDisplayMemory.current())
    }

    /** PARAMETRIC with the given pairs of X and Y, from the first one. */
    private fun usePairs(vararg pairs: Pair<String, String>) {
        GraphTypeMemory.select(GraphType.PARAMETRIC)
        pairs.forEachIndexed { index, (x, y) ->
            YEqualsMemory.setEquation(FIRST_PAIR + 2 * index, x)
            YEqualsMemory.setEquation(FIRST_PAIR + 2 * index + 1, y)
        }
    }

    private fun range(first: Double, last: Double, step: Double): ParameterRange =
        ParameterRange.of(first, last, step, GraphType.PARAMETRIC.range)

    /** Starts the stores of the graph types again, with [lines] in their file, or none when it is null. */
    @Suppress("UNCHECKED_CAST")
    private fun reloadGraphTypes(lines: List<String>?) {
        val equations = (0..9).map(YEqualsMemory::equation)
        val window = WindowSettingsMemory.snapshot()
        resetGraphType()
        lines?.let { Files.write(GRAPH_TYPES, it, StandardCharsets.UTF_8) }
        val values = field(GraphTypeMemory, "values").get(GraphTypeMemory) as MutableMap<String, String>
        invokePrivateNoArg(GraphTypeMemory, "load")
        invokePrivateNoArg(ScreenSettingsMemory, "load")
        assertEquals(lines.orEmpty().count { '\t' in it }, values.size)
        resetYEqualsMemory()
        invokePrivateNoArg(YEqualsMemory, "load")
        invokePrivateNoArg(WindowSettingsMemory, "load")
        assertEquals(equations to window, (0..9).map(YEqualsMemory::equation) to WindowSettingsMemory.snapshot())
    }

    @Test
    fun graphTypesKeepTheirStateInAFileThatOlderVersionsNeverOpen() {
        val controller = CalculatorController()
        val modeFile = TEST_CONFIG.resolve("mi84_calc_mode_settings.txt")
        val yFile = TEST_CONFIG.resolve("mi84_calc_y_equals_memory.txt")
        val windowFile = TEST_CONFIG.resolve("mi84_calc_window_settings.txt")
        YEqualsMemory.setEquation(0, "X^2")
        WindowSettingsMemory.restore(DEFAULT_WINDOW)
        selectDegreeMode()
        val old = listOf(modeFile, yFile, windowFile).map { Files.readAllLines(it) }
        assertEquals(9, old[0].size, "The nine rows that the MODE file has always had")
        assertFalse(Files.exists(GRAPH_TYPES), "Nothing of the other types is written for FUNCTION")

        // The row chooses between the types that have equations and refuses the other, and the MODE file never hears of it.
        controller.press(CalculatorKey.MODE)
        assertEquals("Graph Type", ModeRow.GRAPH_TYPE.category)
        assertEquals(listOf("Function", "Parametric", "Polar", "Seq"), ModeRow.GRAPH_TYPE.options)
        setField(ModeSettingsMemory, "selectedCategoryIndex", ModeRow.GRAPH_TYPE.ordinal)
        repeat(4) { controller.press(CalculatorKey.RIGHT) }
        assertEquals("Polar" to GraphType.POLAR, ModeSettingsMemory.selectedOption(ModeRow.GRAPH_TYPE) to GraphTypeMemory.type)
        assertEquals(listOf(true, true, true, false), (0..3).map { ModeSettingsMemory.isAvailable(ModeRow.GRAPH_TYPE.ordinal, it) })
        assertFalse(GraphTypeMemory.select(GraphType.SEQUENCE))
        controller.press(CalculatorKey.LEFT)
        assertEquals("Parametric" to GraphType.PARAMETRIC, ModeSettingsMemory.selectedOption(ModeRow.GRAPH_TYPE) to GraphTypeMemory.type)

        YEqualsMemory.setEquation(FIRST_PAIR, "4cos(T)")
        YEqualsMemory.setEquation(FIRST_PAIR + 1, "Y₁+T")
        YEqualsMemory.setSettings(FIRST_PAIR + 3, FunctionSettings(DrawingColor.GRAY, FunctionLineStyle.DOT_THIN, on = false))
        WindowSettingsMemory.setRange(listOf("1", "2π", "-0.5"))
        assertEquals(old, listOf(modeFile, yFile, windowFile).map { Files.readAllLines(it) })
        val saved = Files.readAllLines(GRAPH_TYPES)
        assertTrue(
            saved.containsAll(listOf("Type\tPARAMETRIC", "X₁ᴛ\t4cos(T)", "Y₁ᴛ\tY₁+T", "X₂ᴛ look\tOff\tGRAY\tDOT_THIN", "Tmin\t1", "Tmax\t2π", "Tstep\t-0.5")),
            saved.toString()
        )
        fun state() = listOf(GraphTypeMemory.type, (10..21).map(YEqualsMemory::equation), (10..21).map(YEqualsMemory::settings), WindowSettingsMemory.range())
        val before = state()
        reloadGraphTypes(saved)
        assertEquals(before, state())

        // What cannot be read keeps its default, and what a newer version added stays in the file.
        reloadGraphTypes(listOf("Type\tSEQUENCE", "u(n)\t2n", "nonsense", "X₁ᴛ look\tOff\tPINK\tSHADE_ABOVE", "Tstep\t0.5"))
        assertEquals(GraphType.FUNCTION, GraphTypeMemory.type)
        assertEquals(FunctionSettings(DrawingColor.BLUE, on = false), YEqualsMemory.settings(FIRST_PAIR))
        GraphTypeMemory.select(GraphType.PARAMETRIC)
        assertEquals(listOf("0", "6.283185307", "0.5"), WindowSettingsMemory.range())
        assertTrue("u(n)\t2n" in Files.readAllLines(GRAPH_TYPES))
    }

    @Test
    fun eachGraphTypeKeepsItsOwnRowsAndNothingStaleSurvivesTheSwitch() {
        val controller = CalculatorController()
        val state = controller.state
        YEqualsMemory.setEquation(0, "X^2")
        YEqualsMemory.setEquation(1, "X")
        usePairs("4cos(T)" to "4sin(T)", "T" to "", "2T" to "T")
        YEqualsMemory.switch(FunctionSwitch(setOf(CalculatorParametricFunction.X3), on = false))
        assertEquals(listOf(FIRST_PAIR), YEqualsMemory.used(), "Neither half a pair nor one that is off")
        assertEquals(listOf(null, 10, 11), TableViewController.columns())
        assertEquals("T=", TableViewController.bottomPrefix(TableViewState()))
        assertEquals(FIRST_PAIR to 9, YEqualsMemory.selectedIndex to WindowSettingsMemory.selectedIndex)
        assertEquals(listOf("Tmin", "Tmax", "Tstep", "Xmin"), WindowSettingsMemory.rows.take(4).map { CalculatorWindowVariable.entries[it].display })
        assertEquals(9, WindowSettingsMemory.rows.size, "Nothing of ΔX and TraceStep")

        // A question, a result and a trace belong to the type they were asked in.
        controller.calc(2)
        controller.press(CalculatorKey.DIGIT_1, CalculatorKey.ENTER)
        assertTrue(state.graphCalc?.result != null)
        CalculatorDisplayMemory.clearCurrent()
        GraphTypeMemory.select(GraphType.FUNCTION)
        controller.tick()
        assertEquals(null to null, state.graphCalc to state.trace)
        assertEquals(listOf(0, 1) to 0, YEqualsMemory.used() to YEqualsMemory.selectedIndex)
        assertEquals((0..8).toList(), WindowSettingsMemory.rows)
        controller.press(CalculatorKey.TRACE)
        assertEquals(0 to 0.0, state.trace!!.functionIndex to state.trace!!.x)

        // X and Y of the window are shared; T is not.
        WindowSettingsMemory.setGraphWindow("-5", "5", "1", "-4", "4", "1")
        GraphTypeMemory.select(GraphType.PARAMETRIC)
        assertEquals("-5" to listOf("0", "6.283185307", "0.13089969389957"), WindowSettingsMemory.value(0) to WindowSettingsMemory.range())
        assertEquals(listOf("4cos(T)", "4sin(T)", "T", ""), (10..13).map(YEqualsMemory::equation))
        controller.press(CalculatorKey.TRACE)
        assertEquals(FIRST_PAIR to 0.0, state.trace!!.functionIndex to state.trace!!.x)

        // Home changes the type like MODE, but only when the entry succeeds.
        CalculatorDisplayMemory.clearCurrent()
        assertEquals(listOf("Done", "Done"), listOf("Func", "FnOff 2").map(::submitRaw))
        assertEquals(GraphType.FUNCTION to listOf(0), GraphTypeMemory.type to YEqualsMemory.used())
        assertEquals(listOf("Done", "Done"), listOf("Param", "FnOn 3").map(::submitRaw))
        assertEquals(GraphType.PARAMETRIC to listOf(10, 14), GraphTypeMemory.type to YEqualsMemory.used())
        assertEquals("ERROR: DOMAIN", submitRaw("FnOff 7"))
        assertEquals("ERROR: SYNTAX", submitRaw("1+Func"))
        assertEquals("Done", submitRaw("FnOff "))
        assertEquals(emptyList(), YEqualsMemory.used())
        GraphTypeMemory.select(GraphType.FUNCTION)
        assertEquals(listOf(0), YEqualsMemory.used(), "The other type keeps its switches")
    }

    @Test
    fun parameterRangesIncludeBothEndsAndRefuseWhatHasNoEnd() {
        fun values(range: ParameterRange) = (0..range.steps).map(range::at)
        assertEquals(listOf(0.0, 1.0, 2.0), values(range(0.0, 2.0, 1.0)))
        assertEquals(listOf(2.0, 1.0, 0.0), values(range(2.0, 0.0, -1.0)))
        assertEquals(listOf(0.0, 4.0), values(range(0.0, 6.28, 4.0)), "A step that misses the end stops before it")
        assertEquals(listOf(3.0), values(range(3.0, 3.0, 1.0)))
        // The standard range ends exactly, although 48 steps go a little beyond it.
        range(0.0, 6.283185307, 0.13089969389957).let { assertEquals(48 to 6.283185307, it.steps to it.at(48)) }
        assertEquals(10, range(0.0, 1.0, 0.1).steps)
        assertEquals(ParameterRange.MAXIMUM_STEPS, range(0.0, 5.0, 0.001).steps)

        GraphTypeMemory.select(GraphType.PARAMETRIC)
        fun refused(first: String, last: String, step: String): Pair<CalculatorError, CalculatorErrorLocation> {
            WindowSettingsMemory.setRange(listOf(first, last, step))
            val controller = CalculatorController()
            controller.press(CalculatorKey.GRAPH)
            return controller.state.homeError!!.failure.let { it.error to it.location }
        }
        val step = CalculatorErrorLocation.WindowField(CalculatorWindowVariable.T_STEP)
        assertEquals(CalculatorError.DOMAIN to step, refused("0", "1", "0"))
        listOf(Triple("0", "1", "-0.1"), Triple("1", "0", "0.1"), Triple("0", "1", "1EE-9"), Triple("-1EE90", "1EE90", "1")).forEach { (first, last, by) ->
            assertEquals(CalculatorError.WINDOW_RANGE to step, refused(first, last, by))
        }
        assertEquals(CalculatorError.WINDOW_RANGE to CalculatorErrorLocation.WindowField(CalculatorWindowVariable.T_MIN), refused("", "1", "0.1"))
        assertEquals(
            CalculatorError.WINDOW_RANGE to CalculatorErrorLocation.WindowField(CalculatorWindowVariable.T_MAX), refused("0", "1/0", "0.1")
        )

        // Arrows stay on the steps, from between two of them too, and stop at the ends of either way.
        val up = range(0.0, 2.0, 0.5)
        assertEquals(listOf(0.5, 0.0, 2.0, 1.0, 0.5), listOf(up.next(0.0, 1), up.next(0.0, -1), up.next(2.0, 1), up.next(0.7, 1), up.next(0.7, -1)))
        val down = range(2.0, 0.0, -0.5)
        assertEquals(listOf(1.5, 2.0, 0.0), listOf(down.next(2.0, 1), down.next(2.0, -1), down.next(0.0, 1)))
        assertEquals(listOf(true, true, false), listOf(0.0, 1.234, 2.1).map { it in down })
    }

    @Test
    fun pairsAreSampledInBothAnglesUnitsAndBreakWhereTheyAreUndefined() {
        val window = GraphWindow(-10.0, 10.0, 1.0, -10.0, 10.0, 1.0, 1)
        fun path(x: String, y: String, range: ParameterRange): GraphPath {
            usePairs(x to y)
            return GraphCurves.path(FIRST_PAIR, range).also { assertTrue(it.done, "$x $y") }
        }
        fun runs(path: GraphPath, style: FunctionLineStyle = FunctionLineStyle.THIN) = GraphRaster(path, window, style, 200, 200).runs()

        // A circle has its points at one distance in radians, and as many with the degree range.
        fun isCircle(path: GraphPath) {
            assertEquals(49, path.size)
            repeat(path.size) { index -> path.point(index)!!.let { assertEquals(4.0, hypot(it.x, it.y), 1e-9) } }
            assertEquals(4.0 to 0.0, path.point(0)!!.let { it.x to it.y })
            val pixels = runs(path)
            // Closed: every row between the top and the bottom has two sides.
            assertEquals((60..140).toList(), pixels.map { it.row }.distinct())
            assertTrue((65..135).all { row -> pixels.count { it.row == row } == 2 })
        }
        isCircle(path("4cos(T)", "4sin(T)", range(0.0, 6.283185307, 0.13089969389957)))
        selectDegreeMode()
        isCircle(path("4cos(T)", "4sin(T)", range(0.0, 360.0, 7.5)))

        // Two points make a whole line, also from a point far outside. One point and nothing defined are no error.
        assertEquals(201, runs(path("T", "T", range(-1e6, 1e6, 2e6))).size)
        assertEquals(listOf(GraphRaster.Run(130, 131, 60)), runs(path("3", "4", range(1.0, 1.0, 1.0))))
        assertEquals(emptyList(), runs(path("ln(T)", "T", range(-3.0, -1.0, 1.0))))
        assertEquals(emptyList(), runs(path("T", "50", range(-3.0, 3.0, 1.0))))

        // One undefined coordinate leaves a gap between its neighbors and nothing else.
        path("T", "1/T", range(-2.0, 2.0, 1.0)).let { broken ->
            assertEquals(listOf(-2.0, -1.0, null, 1.0, 2.0), (0..4).map { broken.point(it)?.x })
            assertTrue(runs(broken).none { it.left < 109 && it.right > 91 })
        }

        // Dots keep their distance across the samples, so a finer step does not fill the line.
        val dotted = listOf(0.4, 0.1).map { runs(path("T", "0", range(-10.0, 10.0, it)), FunctionLineStyle.DOT_THIN) }
        assertEquals(dotted[0], dotted[1])
        assertEquals((0..200 step 3).toList(), dotted[0].map { it.left })
        assertEquals(listOf(GraphRaster.Run(0, 201, 100), GraphRaster.Run(0, 201, 101)), runs(path("T", "0", range(-10.0, 10.0, 5.0)), FunctionLineStyle.THICK))
    }

    @Test
    fun slowAndLongPairsAreCalculatedAwayFromTheScreenThread() {
        val controller = CalculatorController()
        usePairs("fnInt(θ,θ,0,T)" to "T", "T" to "T^2")
        val range = range(0.0, 2.0, 0.1)
        val slow = GraphCurves.path(FIRST_PAIR, range)
        assertFalse(slow.done)
        assertTrue(GraphCurves.path(FIRST_PAIR + 2, range).done)
        assertFalse(GraphCurves.path(FIRST_PAIR + 2, range(0.0, 5.0, 0.001)).done, "Many points are not calculated in one frame either")
        val raster = GraphRaster(slow, GraphWindow(-10.0, 10.0, 1.0, -10.0, 10.0, 1.0, 1), FunctionLineStyle.THIN, 200, 200)
        settle(controller) {
            raster.runs()
            !GraphCurves.path(FIRST_PAIR, range).done
        }
        assertSame(slow, GraphCurves.path(FIRST_PAIR, range), "What is known stays while nothing changes")
        assertEquals(2.0, slow.point(20)!!.x, 1e-9)
        assertEquals(GraphRaster(slow, GraphWindow(-10.0, 10.0, 1.0, -10.0, 10.0, 1.0, 1), FunctionLineStyle.THIN, 200, 200).runs(), raster.runs(), "As if drawn at once")

        // Another equation is another curve, also while the old one is still running.
        YEqualsMemory.setEquation(FIRST_PAIR, "fnInt(θ,θ,0,2T)")
        val next = GraphCurves.path(FIRST_PAIR, range)
        settle(controller) { !GraphCurves.path(FIRST_PAIR, range).done }
        assertEquals(8.0, GraphCurves.path(FIRST_PAIR, range).point(20)!!.x, 1e-9)
        assertTrue(next !== slow)

        // ZoomFit waits for them.
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_0)
        settle(controller) { controller.state.zoomFitWaiting }
        assertEquals(CalculatorView.GRAPH, controller.state.view)
        assertTrue(controller.readGraphWindow()!!.xMax > 78)
    }

    @Test
    fun traceTableAndZoomFollowTheParameter() {
        val controller = CalculatorController()
        val state = controller.state
        usePairs("4cos(T)" to "4sin(T)", "T+5" to "T+7", "1/T" to "T")
        fun footer() = state.trace!!.let { listOf(TraceController.parameterLabel(it)) + TraceController.labels(it).toList() }
        controller.press(CalculatorKey.TRACE)
        assertEquals(FIRST_PAIR to listOf("T=0", "X=4", "Y=0"), state.trace!!.functionIndex to footer())
        controller.press(CalculatorKey.LEFT)
        assertEquals("T=0", footer()[0])
        controller.press(CalculatorKey.RIGHT)
        assertEquals(listOf("T=0.1309", "X=3.965779", "Y=0.522105"), footer())
        // The same T on the next pair, which lies outside the window, and around to the first one.
        controller.press(CalculatorKey.DOWN)
        assertEquals(listOf("T=0.1309", "X=5.1309", "Y=7.1309"), footer())
        controller.press(CalculatorKey.LEFT, CalculatorKey.DOWN)
        assertEquals(listOf("T=0", "X=", "Y=0"), footer(), "Undefined is left empty")
        controller.press(CalculatorKey.DOWN)
        assertEquals(FIRST_PAIR, state.trace!!.functionIndex)
        repeat(60) { controller.press(CalculatorKey.RIGHT) }
        assertEquals(6.283185307, state.trace!!.x)

        // TABLE: T, then both columns of every pair in use. The header edits its own row only.
        controller.press(CalculatorKey.SECOND, CalculatorKey.GRAPH)
        val table = state.table!!
        YEqualsMemory.switch(FunctionSwitch(setOf(CalculatorParametricFunction.X2), on = false))
        assertEquals(listOf(null, 10, 11, 14, 15), TableViewController.columns())
        assertEquals(listOf("4", "2.1612", "ERR", "1"), listOf(10 to 0, 10 to 1, 14 to 0, 15 to 1).map { (slot, row) ->
            TableViewController.yCellText(table, slot, row) { it.length <= 6 }
        })
        controller.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.UP, CalculatorKey.ENTER, CalculatorKey.CLEAR)
        controller.press(CalculatorKey.DIGIT_2, CalculatorKey.VARIABLE, CalculatorKey.ENTER)
        assertEquals("4cos(T)" to "2T", YEqualsMemory.equation(10) to YEqualsMemory.equation(11))
        assertEquals("Y₁ᴛ=", TableViewController.bottomPrefix(table))
        YEqualsMemory.setEquation(11, "4sin(T)")

        // ZoomFit has 0 in X and fits Y exactly.
        YEqualsMemory.switch(FunctionSwitch(null, on = false))
        YEqualsMemory.switch(FunctionSwitch(setOf(CalculatorParametricFunction.X2), on = true))
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_0)
        controller.readGraphWindow()!!.let {
            assertEquals(CalculatorView.GRAPH, state.view)
            listOf(0.0 to it.xMin, 11.283185307 to it.xMax, 7.0 to it.yMin, 13.283185307 to it.yMax).forEach { (expected, actual) ->
                assertEquals(expected, actual, 1e-6)
            }
        }
        // Only ZStandard sets T again, for the angle unit in use. ZoomSto and ZoomRcl keep it with the window, ZPrevious does not.
        WindowSettingsMemory.setRange(listOf("1", "2", "0.5"))
        ZoomMemory.storeCurrent()
        listOf(CalculatorKey.DIGIT_4, CalculatorKey.DIGIT_5, CalculatorKey.DIGIT_7, CalculatorKey.DIGIT_8).forEach { digit ->
            controller.press(CalculatorKey.ZOOM, digit)
            assertEquals(listOf("1", "2", "0.5"), WindowSettingsMemory.range(), digit.name)
        }
        selectDegreeMode()
        assertEquals(listOf("1", "2", "0.5"), WindowSettingsMemory.range())
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_6)
        assertEquals(listOf("0", "360", "7.5") to "-10", WindowSettingsMemory.range() to WindowSettingsMemory.value(0))
        assertTrue(ZoomMemory.restorePrevious())
        assertEquals(listOf("0", "360", "7.5"), WindowSettingsMemory.range())
        assertTrue(ZoomMemory.recallStored())
        assertEquals(listOf("1", "2", "0.5"), WindowSettingsMemory.range())
    }

    @Test
    fun calcFindsDerivativesOfAPairAtItsParameter() {
        val controller = CalculatorController()
        val state = controller.state
        usePairs("4cos(T)" to "4sin(T)", "ln(T)" to "T")
        controller.press(CalculatorKey.SECOND, CalculatorKey.TRACE)
        assertEquals(listOf("value", "dy/dx", "dy/dt", "dx/dt"), state.compactMenu!!.selectedTab.items.map { it.label })
        controller.press(CalculatorKey.CLEAR)
        fun stores() = listOf(CalculatorVariable.T, CalculatorVariable.X, CalculatorVariable.Y).map { CalculatorVariableMemory.value(it).real?.toDouble() }
        fun found(item: Int, at: String): Double? {
            controller.calc(item)
            controller.answer(at)
            settle(controller)
            return state.graphCalc!!.result!!.answer?.toDouble()
        }
        assertEquals(null, found(1, "1"))
        assertEquals("T=1", controller.calcRows()[0])
        assertEquals(listOf(1.0, 4 * cos(1.0), 4 * sin(1.0)), stores().map { it!! }.zip(listOf(1.0, 4 * cos(1.0), 4 * sin(1.0))) { value, expected ->
            assertEquals(expected, value, 1e-9)
            expected
        })
        listOf(2 to -.642093, 3 to 2.1612089, 4 to -3.365883).forEach { (item, expected) ->
            assertEquals(expected, found(item, "1")!!, 1e-6, "$item")
            assertEquals(listOf("", ""), controller.calcRows().drop(1), "The answer has the footer for itself")
            assertEquals(expected, (CalculatorDisplayMemory.snapshot().previousAnswer as CalculatorScalarValue).real!!.toDouble(), 1e-6)
        }
        // The tangent stands upright at 0, and dx/dt is exactly 0 there.
        assertEquals(0.0, found(4, "0"))
        controller.calc(2)
        controller.answer("0")
        assertEquals("ERROR: DIVIDE BY 0", state.homeError!!.title)
        controller.press(CalculatorKey.DIGIT_1)

        // Without a point there is no derivative, and nothing is stored.
        val before = stores()
        controller.calc(3)
        controller.press(CalculatorKey.DOWN)
        controller.answer("0")
        assertEquals(listOf("T=0", "X=", "Y=0"), controller.calcRows())
        assertEquals(before, stores())
        // Left and right go on along the curve.
        controller.press(CalculatorKey.RIGHT)
        assertEquals(FIRST_PAIR + 2 to 0.13089969389957, state.trace!!.functionIndex to state.trace!!.x)

        controller.calc(1)
        controller.answer("7")
        assertEquals("ERROR: INVALID", state.homeError!!.title)
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals("7", state.graphCalc!!.entry!!.text)
        controller.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)

        // Degrees change the derivative as they change the curve.
        selectDegreeMode()
        WindowSettingsMemory.setStandardRange()
        assertEquals(-sqrt(3.0) / 3, found(2, "60")!!, 1e-6)
        // A straight line through both, whichever way T goes.
        YEqualsMemory.setEquation(10, "2T")
        YEqualsMemory.setEquation(11, "3T+1")
        WindowSettingsMemory.setRange(listOf("5", "-5", "-1"))
        assertEquals(1.5, found(2, "0")!!, 1e-12)
    }

    @Test
    fun pairNamesAreTokensOfTheirOwnThatReadTheStoredT() {
        val controller = CalculatorController()
        val state = controller.state
        fun type(name: String) = CalculatorDisplayMemory.appendRecalledHistory(name)
        YEqualsMemory.setEquation(0, "X+100")
        usePairs("4T" to "X₁ᴛ+1", "Y₃ᴛ" to "1", "1" to "X₂ᴛ")
        CalculatorVariableMemory.set(CalculatorVariable.T, BigDecimal(3))
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal(5))
        // Also in FUNCTION, and beside the names that look like them.
        listOf(GraphType.PARAMETRIC, GraphType.FUNCTION).forEach { type ->
            GraphTypeMemory.select(type)
            assertEquals(
                listOf("12", "13", "125", "123", "60", "ERROR: ILLEGAL NEST", "ERROR: SYNTAX"),
                listOf("X₁ᴛ", "Y₁ᴛ", "X₁ᴛ+Y₁+2T+2", "Y₁+Y₁ᴛ+X", "X₁ᴛX", "X₂ᴛ", "X₆ᴛ").map(::submitRaw), type.name
            )
        }
        // The variable that a graph goes through wins over the stored one.
        assertEquals(8.0, CalculatorDisplayMemory.readForGraph("X₁ᴛ", 2.0, CalculatorVariable.T).value)

        // One token to move over and to delete.
        type("X₁ᴛ+Y₁ᴛ")
        controller.press(CalculatorKey.LEFT)
        assertEquals(4, CalculatorDisplayMemory.cursorPosition())
        controller.press(CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.DELETE)
        assertEquals("+Y₁ᴛ", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()

        // VARS: the second list of Y-VARS, in either graph type.
        controller.press(CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.DIGIT_2)
        assertEquals(CompactMenuId.Y_VARS_PARAMETRIC, state.compactMenu!!.currentDefinition.id)
        assertEquals(CalculatorParametricFunction.entries.map { it.storage }, state.compactMenu!!.selectedTab.items.map { it.label })
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals("Y₁ᴛ", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        // RCL copies the equation.
        controller.press(CalculatorKey.SECOND, CalculatorKey.STORE, CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_2)
        controller.press(CalculatorKey.ENTER)
        assertEquals("X₁ᴛ+1", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        // F4 has the names of the type in use, in two columns.
        GraphTypeMemory.select(GraphType.PARAMETRIC)
        controller.press(CalculatorKey.ALPHA, CalculatorKey.TRACE, CalculatorKey.RIGHT, CalculatorKey.ENTER)
        assertEquals(1, CalculatorTokens.namedVariables.count { it.storage == CalculatorDisplayMemory.current() }, CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()

        // The key of the variable types that of the type, and the names of the range read WINDOW.
        controller.press(CalculatorKey.VARIABLE)
        assertEquals("T", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        assertEquals(listOf("0", "6.283185307"), listOf("Ⓣmin", "Ⓣmax").map(::submitRaw))
        assertEquals("T=" to "Tmin", GraphCalcController.entryPrefix to CalculatorTokens.readable("Ⓣmin"))
    }

    @Test
    fun yEqualsAndWindowEditPairsAndGoToTheirErrors() {
        val controller = CalculatorController()
        val state = controller.state
        GraphTypeMemory.select(GraphType.PARAMETRIC)
        controller.press(CalculatorKey.Y_EQUALS, CalculatorKey.VARIABLE, CalculatorKey.DOWN, CalculatorKey.DIGIT_2)
        assertEquals("T" to "2", YEqualsMemory.equation(10) to YEqualsMemory.equation(11))
        // `=` on either row switches the pair; its look stands before the first row only.
        controller.press(CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.ENTER)
        assertEquals(YEqualsColumn.EQUALS to false, state.yEquals.column to YEqualsMemory.isUsed(10))
        controller.press(CalculatorKey.LEFT)
        assertEquals(YEqualsColumn.EQUALS, state.yEquals.column)
        controller.press(CalculatorKey.ENTER, CalculatorKey.UP, CalculatorKey.LEFT)
        assertEquals(YEqualsColumn.LOOK to true, state.yEquals.column to YEqualsMemory.isUsed(10))
        controller.press(CalculatorKey.DOWN)
        assertEquals(12 to YEqualsColumn.LOOK, YEqualsMemory.selectedIndex to state.yEquals.column)
        controller.press(CalculatorKey.UP, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.CLEAR)
        assertEquals(listOf("", "2") to false, listOf(10, 11).map(YEqualsMemory::equation) to YEqualsMemory.isUsed(11))

        // A range without an end is an error at the graph, and Goto stands on its row.
        YEqualsMemory.setEquation(10, "T")
        listOf(Triple("0", "ERROR: DOMAIN", "Tstep"), Triple("-1", "ERROR: WINDOW RANGE", "Tstep"), Triple("1EE-9", "ERROR: WINDOW RANGE", "Tstep")).forEach { (step, title, row) ->
            WindowSettingsMemory.setRange(listOf("0", "1", step))
            controller.press(CalculatorKey.GRAPH)
            assertEquals(title, state.homeError!!.title, step)
            controller.press(CalculatorKey.DIGIT_2)
            assertEquals(CalculatorView.WINDOW to row, state.view to CalculatorWindowVariable.entries[WindowSettingsMemory.selectedIndex].display)
            controller.press(CalculatorKey.TRACE)
            assertEquals(title to null, state.homeError!!.title to state.trace)
            controller.press(CalculatorKey.DIGIT_1)
        }
        GraphTypeMemory.select(GraphType.FUNCTION)
        controller.press(CalculatorKey.GRAPH)
        assertEquals(null, state.homeError, "FUNCTION does not use it")
    }

    /** POLAR with the given functions, from the first one. */
    private fun usePolar(vararg functions: String) {
        GraphTypeMemory.select(GraphType.POLAR)
        functions.forEachIndexed { index, r -> YEqualsMemory.setEquation(FIRST_POLAR + index, r) }
    }

    /** The rows under TRACE, from top to bottom. */
    private fun footer(state: CalculatorUiState): List<String> =
        state.trace!!.let { listOfNotNull(TraceController.parameterLabel(it)) + TraceController.labels(it).toList() }

    @Test
    fun polarFunctionsKeepTheirStateBesideThoseOfTheOtherTypes() {
        val controller = CalculatorController()
        // What the version with PARAMETRIC alone wrote.
        val before = listOf("Type\tPARAMETRIC", "X₁ᴛ\tT", "Y₁ᴛ\tT^2", "X₁ᴛ look\tOn\tGREEN\tTHIN", "Tmin\t1", "Tmax\t2", "Tstep\t0.5")
        reloadGraphTypes(before)
        assertEquals(GraphType.PARAMETRIC to listOf(10), GraphTypeMemory.type to YEqualsMemory.used())
        GraphTypeMemory.select(GraphType.POLAR)
        assertEquals((22..27).toList() to emptyList(), YEqualsMemory.rows.toList() to YEqualsMemory.used())
        assertEquals(listOf("0", "6.283185307", "0.13089969389957"), WindowSettingsMemory.range())
        assertEquals(listOf("θmin", "θmax", "θstep", "Xmin"), WindowSettingsMemory.rows.take(4).map { CalculatorWindowVariable.entries[it].display })
        assertEquals(
            listOf(DrawingColor.BLUE, DrawingColor.RED, DrawingColor.BLACK, DrawingColor.MAGENTA, DrawingColor.GREEN, DrawingColor.ORANGE),
            YEqualsMemory.rows.map { YEqualsMemory.settings(it).color }
        )

        controller.press(CalculatorKey.Y_EQUALS, CalculatorKey.DIGIT_2, CalculatorKey.VARIABLE)
        YEqualsMemory.setSettings(23, FunctionSettings(DrawingColor.GRAY, FunctionLineStyle.DOT_THIN, on = false))
        WindowSettingsMemory.setRange(listOf("-π", "π", "0.1"))
        ZoomMemory.storeCurrent()
        val saved = Files.readAllLines(GRAPH_TYPES)
        assertTrue(
            saved.containsAll(
                before.drop(1) + listOf("Type\tPOLAR", "r₁\t2θ", "r₂ look\tOff\tGRAY\tDOT_THIN", "θmin\t-π", "θmax\tπ", "θstep\t0.1", "Zθmin\t-π")
            ),
            saved.toString()
        )
        fun state() = listOf(GraphTypeMemory.type, (10..27).map(YEqualsMemory::equation), (10..27).map(YEqualsMemory::settings), WindowSettingsMemory.range())
        val now = state()
        reloadGraphTypes(saved)
        assertEquals(now, state())
        assertEquals("-π", ZoomMemory.value(CalculatorWindowVariable.THETA_MIN))

        // Through all three types and back: each has its own rows, range, key and TRACE.
        controller.press(CalculatorKey.TRACE)
        assertEquals(22, controller.state.trace!!.functionIndex)
        YEqualsMemory.setEquation(0, "X")
        listOf(
            Triple("Func", listOf(0), "X"), Triple("Param", listOf(10), "T"), Triple("Polar", listOf(22), "θ"), Triple("Param", listOf(10), "T"), Triple("Func", listOf(0), "X")
        ).forEach { (command, used, variable) ->
            assertEquals("Done", submitRaw(command))
            assertEquals(used, YEqualsMemory.used())
            controller.press(CalculatorKey.TRACE)
            assertEquals(used.first(), controller.state.trace!!.functionIndex)
            controller.press(CalculatorKey.SECOND, CalculatorKey.MODE, CalculatorKey.VARIABLE)
            assertEquals(variable, CalculatorDisplayMemory.current())
            CalculatorDisplayMemory.clearCurrent()
        }
        assertEquals(now.drop(1).take(2), state().drop(1).take(2))
    }

    @Test
    fun polarCurvesHaveTheirKnownPointsInBothAngleUnits() {
        fun range(first: Double, last: Double, step: Double) = ParameterRange.of(first, last, step, GraphType.POLAR.range)
        fun path(r: String, range: ParameterRange): GraphPath {
            usePolar(r)
            return GraphCurves.path(FIRST_POLAR, range).also { assertTrue(it.done, r) }
        }
        fun isAt(x: Double, y: Double, point: StatPlotPoint?) {
            assertEquals(x, point!!.x, 1e-9)
            assertEquals(y, point.y, 1e-9)
        }
        val turn = range(0.0, 6.283185307, 0.13089969389957)
        listOf(false, true).forEach { degrees ->
            if (degrees) selectDegreeMode()
            val range = if (degrees) range(0.0, 360.0, 7.5) else turn
            // Steps 12, 24 and 36 are quarters of a turn.
            path("2+2cos(θ)", range).let {
                assertEquals(49, it.size)
                listOf(0 to (4.0 to 0.0), 12 to (0.0 to 2.0), 24 to (0.0 to 0.0), 36 to (0.0 to -2.0)).forEach { (index, at) -> isAt(at.first, at.second, it.point(index)) }
                assertEquals(it.point(0)!!.x, it.point(48)!!.x, 1e-8, "It closes")
                assertEquals(it.point(0)!!.y, it.point(48)!!.y, 1e-8)
            }
            // A negative r lies on the other side: the rose with three leaves goes through each of them twice.
            path("4sin(3θ)", range).let {
                isAt(0.0, -4.0, it.point(12))
                isAt(it.point(5)!!.x, it.point(5)!!.y, it.point(29))
            }
            path("-3", range).let { isAt(-3.0, 0.0, it.point(0)) }
            path("1/cos(θ)", range).let { line ->
                assertEquals(null, line.point(12), "Undefined at a quarter turn")
                (0..48).mapNotNull(line::point).forEach { assertEquals(1.0, it.x, 1e-9) }
            }
        }
        // A spiral over degrees counts them, a step beyond the end draws one point, and the range can go down.
        isAt(-180.0, 0.0, path("θ", range(0.0, 360.0, 90.0)).point(2))
        assertEquals(1, path("θ", range(0.0, 360.0, 1000.0)).size)
        isAt(360.0, 0.0, path("θ", range(360.0, 0.0, -90.0)).point(0))

        GraphTypeMemory.select(GraphType.POLAR)
        val controller = CalculatorController()
        listOf("0" to CalculatorError.DOMAIN, "-1" to CalculatorError.WINDOW_RANGE, "1EE-9" to CalculatorError.WINDOW_RANGE).forEach { (step, error) ->
            WindowSettingsMemory.setRange(listOf("0", "1", step))
            controller.press(CalculatorKey.GRAPH)
            assertEquals(error to CalculatorErrorLocation.WindowField(CalculatorWindowVariable.THETA_STEP), controller.state.homeError!!.failure.let { it.error to it.location })
            controller.press(CalculatorKey.DIGIT_1)
        }
        // A slow function is left to the other thread, and ZoomFit waits for it.
        selectMode(ModeRow.ANGLE_UNIT, "Radian")
        usePolar("fnInt(T,T,0,2)")
        WindowSettingsMemory.setStandardRange()
        assertFalse(GraphCurves.path(FIRST_POLAR, turn).done)
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_0)
        settle(controller) { controller.state.zoomFitWaiting }
        controller.readGraphWindow()!!.let { assertEquals(listOf(-2.0, 2.0, -2.0, 2.0), listOf(it.xMin, it.xMax, it.yMin, it.yMax).map { bound -> round(bound * 1e6) / 1e6 }) }
        YEqualsMemory.setEquation(FIRST_POLAR, "2+2cos(θ)")
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_0)
        controller.readGraphWindow()!!.let {
            listOf(-0.5 to it.xMin, 4.0 to it.xMax, -2.598076211 to it.yMin, 2.598076211 to it.yMax).forEach { (expected, actual) -> assertEquals(expected, actual, 1e-6) }
        }
    }

    @Test
    fun polarCoordinatesReplaceXAndYInEveryGraphType() {
        listOf(false to PI, true to 180.0).forEach { (degrees, half) ->
            val polar = PolarCoordinates(degrees)
            listOf(
                (3.0 to 0.0) to 0.0, (2.0 to 2.0) to half / 4, (0.0 to 2.0) to half / 2, (-2.0 to 2.0) to half * 3 / 4, (-2.0 to 0.0) to half, (-2.0 to -0.0) to half,
                (-2.0 to -2.0) to -half * 3 / 4, (0.0 to -2.0) to -half / 2, (2.0 to -2.0) to -half / 4, (0.0 to 0.0) to 0.0, (-0.0 to -0.0) to 0.0
            ).forEach { (point, angle) ->
                val (x, y) = point
                assertEquals(angle, polar.angle(x, y), 1e-12, "$point")
                assertEquals(x, polar.x(polar.distance(x, y), polar.angle(x, y)), 1e-12)
                assertEquals(y, polar.y(polar.distance(x, y), polar.angle(x, y)), 1e-12)
            }
        }
        val controller = CalculatorController()
        val state = controller.state
        fun stored() = listOf(CalculatorVariable.R, CalculatorVariable.THETA, CalculatorVariable.X, CalculatorVariable.Y, CalculatorVariable.T)
            .map { round(CalculatorVariableMemory.value(it).real.toDouble() * 1e6) / 1e6 }
        fun forget() = CalculatorVariable.entries.forEach { CalculatorVariableMemory.set(it, BigDecimal(9)) }
        fun value(at: String): List<String> {
            forget()
            controller.calc(1)
            controller.answer(at)
            return controller.calcRows().filter(String::isNotEmpty)
        }
        forget()

        // FUNCTION: the whole footer is R and θ, and CALC stores them beside X and Y only with PolarGC.
        YEqualsMemory.setEquation(0, "X-3")
        assertEquals(listOf("X=-2", "Y=-5"), value("-2"))
        assertEquals(listOf(9.0, 9.0, -2.0, -5.0, 9.0), stored())
        assertEquals("Done", submitRaw("PolarGC"))
        assertTrue(FormatSettingsMemory.usesPolarCoordinates())
        assertEquals(listOf("R=5.385164807", "θ=-1.951302704"), value("-2"))
        assertEquals(listOf(5.385165, -1.951303, -2.0, -5.0, 9.0), stored())
        controller.press(CalculatorKey.CLEAR, CalculatorKey.TRACE)
        assertEquals(listOf("R=3", "θ=-1.570796"), footer(state))
        // The graph itself does not change, and undefined stays undefined.
        assertEquals(0.0 to -3.0, TraceController.place(state.trace!!).let { it.x.value to it.y.value })
        YEqualsMemory.setEquation(0, "1/X")
        assertEquals(listOf("R=ERR", "θ=ERR"), footer(state))
        // The free cursor.
        YEqualsMemory.switch(FunctionSwitch(null, on = false))
        controller.press(CalculatorKey.TRACE)
        assertEquals(null to listOf("R=0", "θ=0"), state.trace!!.functionIndex to footer(state))
        controller.press(CalculatorKey.LEFT)
        assertEquals(listOf("R=0.144928", "θ=3.141593"), footer(state))
        // Steps that come back leave some rounding, which neither turns the angle there nor at the origin.
        repeat(3) { controller.press(CalculatorKey.UP) }
        repeat(3) { controller.press(CalculatorKey.DOWN) }
        assertTrue(state.trace!!.y != 0.0)
        assertEquals(listOf("R=0.144928", "θ=3.141593"), footer(state))
        controller.press(CalculatorKey.RIGHT)
        assertEquals(listOf("R=0", "θ=0"), footer(state))

        // PARAMETRIC keeps its T above them, and the angle is that of the point.
        usePairs("3cos(T)" to "3sin(T)", "1/T" to "1")
        assertEquals(listOf("T=4", "R=3", "θ=-2.283185307"), value("4"))
        assertEquals(listOf(3.0, -2.283185, -1.960931, -2.270407, 4.0), stored())
        controller.press(CalculatorKey.CLEAR, CalculatorKey.TRACE, CalculatorKey.RIGHT)
        assertEquals(listOf("T=0.1309", "R=3", "θ=0.1309"), footer(state))
        controller.press(CalculatorKey.LEFT, CalculatorKey.DOWN)
        assertEquals(listOf("T=0", "R=", "θ="), footer(state))

        // POLAR shows the r and θ of its function, whatever their signs are, and stores them with either format.
        usePolar("4sin(3θ)", "1/θ")
        assertEquals(listOf("R=0.5644800322", "θ=1"), value("1"))
        assertEquals(listOf(0.56448, 1.0, 0.30499, 0.474994, 9.0), stored())
        controller.press(CalculatorKey.CLEAR, CalculatorKey.TRACE)
        repeat(13) { controller.press(CalculatorKey.RIGHT) }
        assertEquals(listOf("R=-3.695518", "θ=1.701696"), footer(state))
        controller.press(CalculatorKey.DOWN)
        repeat(13) { controller.press(CalculatorKey.LEFT) }
        assertEquals(listOf("R=", "θ=0"), footer(state))
        assertEquals("Done", submitRaw("RectGC"))
        assertEquals(listOf("θ=0", "X=", "Y="), footer(state))
        assertEquals(listOf("θ=1.5", "X=-0.2765909803", "Y=-3.900325567"), value("1.5"))
        assertEquals(listOf(-3.91012, 1.5, -0.276591, -3.900326, 9.0), stored())

        // Degrees.
        selectDegreeMode()
        WindowSettingsMemory.setStandardRange()
        assertEquals("Done", submitRaw("PolarGC"))
        YEqualsMemory.setEquation(FIRST_POLAR, "2+2cos(θ)")
        assertEquals(listOf("R=2", "θ=90"), value("90"))
        assertEquals(listOf(2.0, 90.0, 0.0, 2.0, 9.0), stored())
        GraphTypeMemory.select(GraphType.FUNCTION)
        YEqualsMemory.setEquation(0, "X")
        assertEquals(listOf("R=1.414213562", "θ=-135"), value("-1"))

        // The file is the one that has always had the line, so other versions still read the rest of it.
        val file = TEST_CONFIG.resolve("mi84_calc_format_settings.txt")
        assertEquals(listOf("PolarGC", "CoordOn", "GridOff", "AxesOn", "LabelOff", "ExprOn"), Files.readAllLines(file))
        resetFormatMemory()
        invokePrivateNoArg(FormatSettingsMemory, "load")
        assertTrue(FormatSettingsMemory.usesPolarCoordinates())
    }

    @Test
    fun calcFindsDerivativesOfAPolarFunctionAtItsAngle() {
        val controller = CalculatorController()
        val state = controller.state
        usePolar("4sin(3θ)", "2+2cos(θ)", "1/θ", "1/cos(θ)")
        controller.press(CalculatorKey.SECOND, CalculatorKey.TRACE)
        assertEquals(listOf("value", "dy/dx", "dr/dθ"), state.compactMenu!!.selectedTab.items.map { it.label })
        controller.press(CalculatorKey.CLEAR)
        fun ask(item: Int, curve: Int, at: String) {
            controller.calc(item)
            repeat(curve - 1) { controller.press(CalculatorKey.DOWN) }
            controller.answer(at)
            settle(controller)
        }
        fun found(item: Int, curve: Int, at: String): Double {
            ask(item, curve, at)
            return state.graphCalc!!.result!!.answer!!.toDouble()
        }
        // The values of the reference.
        listOf(Triple(2, "1", 1.4058571), Triple(2, "1.5", -.752353), Triple(2, "0", 0.0), Triple(3, "1", -11.87989)).forEach { (item, at, expected) ->
            assertEquals(expected, found(item, 1, at), 1e-5, "$item at $at")
            assertEquals(listOf("", ""), controller.calcRows().drop(1), "The answer has the footer for itself")
        }
        assertEquals(-1.000001, found(3, 3, "1"), 1e-9)
        assertEquals(1.0, found(2, 2, "π/2"), 1e-5)

        // Upright tangents, a cusp and a straight upright line have no dy/dx, but a dr/dθ.
        listOf(2 to "0", 2 to "π", 4 to "1").forEach { (curve, at) ->
            ask(2, curve, at)
            assertEquals("ERROR: DIVIDE BY 0", state.homeError?.title, "$curve at $at")
            controller.press(CalculatorKey.DIGIT_1)
        }
        listOf("0", "π").forEach { assertEquals(0.0, found(3, 2, it), it) }
        // Through the origin, where r is 0 but the curve has a direction.
        YEqualsMemory.setEquation(FIRST_POLAR, "sin(θ)")
        assertEquals(0.0 to 1.0, found(2, 1, "0") to round(found(3, 1, "0") * 1e6) / 1e6)

        // Without a point there is no derivative, and nothing is stored.
        YEqualsMemory.setEquation(FIRST_POLAR, "1/θ")
        CalculatorVariableMemory.set(CalculatorVariable.R, BigDecimal(9))
        listOf(1, 2, 3).forEach { item ->
            ask(item, 1, "0")
            assertEquals(listOf("θ=0", "X=", "Y="), controller.calcRows(), "$item")
        }
        assertEquals(BigDecimal(9), CalculatorVariableMemory.value(CalculatorVariable.R).real)
        controller.calc(1)
        controller.answer("7")
        assertEquals("ERROR: INVALID", state.homeError!!.title)
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals("7" to "θ=", state.graphCalc!!.entry!!.text to GraphCalcController.entryPrefix)
        controller.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        // An error in the function itself goes to Y=.
        YEqualsMemory.setEquation(FIRST_POLAR, "2+)")
        ask(1, 1, "1")
        assertEquals("ERROR: SYNTAX", state.homeError!!.title)
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals(CalculatorView.Y_EQUALS to FIRST_POLAR, state.view to YEqualsMemory.selectedIndex)
        YEqualsMemory.setEquation(FIRST_POLAR, "")

        selectDegreeMode()
        WindowSettingsMemory.setStandardRange()
        assertEquals(-.034907, found(3, 1, "90"), 1e-6)
        assertEquals(1.0, found(2, 1, "90"), 1e-5)
    }

    @Test
    fun polarNamesAreTokensOfTheirOwnThatReadTheStoredAngle() {
        val controller = CalculatorController()
        val state = controller.state
        usePolar("2θ", "r₁+R", "r₃")
        CalculatorVariableMemory.set(CalculatorVariable.THETA, BigDecimal(3))
        CalculatorVariableMemory.set(CalculatorVariable.R, BigDecimal(5))
        GraphType.entries.filter(GraphType::available).forEach { type ->
            GraphTypeMemory.select(type)
            assertEquals(
                listOf("6", "11", "30", "17", "ERROR: ILLEGAL NEST", "ERROR: SYNTAX"),
                listOf("r₁", "r₂", "R*r₁", "r₁r₂-49", "r₃", "r₆").map(::submitRaw), type.name
            )
        }
        // Neither the r of a regression nor that of a radian sign.
        assertEquals(1, CalculatorTokens.all.count { it.storage == "r₁" })
        CalculatorDisplayMemory.appendRecalledHistory("R+r₁")
        controller.press(CalculatorKey.LEFT, CalculatorKey.DELETE)
        assertEquals("R+", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()

        controller.press(CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.DIGIT_3)
        assertEquals(CompactMenuId.Y_VARS_POLAR, state.compactMenu!!.currentDefinition.id)
        assertEquals(listOf("r₁", "r₂", "r₃", "r₄", "r₅", "r₆"), state.compactMenu!!.selectedTab.items.map { it.label })
        controller.press(CalculatorKey.DIGIT_2)
        assertEquals("r₂", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        controller.press(CalculatorKey.SECOND, CalculatorKey.STORE, CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_2, CalculatorKey.ENTER)
        assertEquals("r₁+R", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        GraphTypeMemory.select(GraphType.POLAR)
        controller.press(CalculatorKey.ALPHA, CalculatorKey.TRACE, CalculatorKey.DIGIT_6)
        assertEquals("r₆", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        // The range in VARS, and in the entry line.
        listOf(CalculatorKey.DIGIT_1 to "Ⓞmax", CalculatorKey.DIGIT_2 to "ZⓄmax").forEach { (menu, name) ->
            controller.press(CalculatorKey.VARS, menu, CalculatorKey.RIGHT)
            assertEquals(6, state.compactMenu!!.selectedTab.items.size)
            controller.press(CalculatorKey.DIGIT_5)
            assertEquals(name to "6.283185307", CalculatorDisplayMemory.current() to submitEntry())
        }
        assertEquals("Zθmax", CalculatorTokens.readable("ZⓄmax"))

        assertEquals(listOf(22, 23, 24), YEqualsMemory.used())
        assertEquals(listOf("Done", "Done"), listOf("FnOff ", "FnOn 1,3").map(::submitRaw))
        assertEquals(listOf(22, 24), YEqualsMemory.used())
        // The commands stand alone, and `►Polar` is still the conversion.
        assertEquals(
            listOf("ERROR: DOMAIN", "ERROR: SYNTAX", "ERROR: SYNTAX", "ERROR: SYNTAX", "Done", "1.414213562e^(0.7853981634i)"),
            listOf("FnOff 7", "PolarGC+1", "1+Polar", "Polar,RectGC", "Polar", "1+i►Polar").map(::submitRaw)
        )
        listOf("Polar", "PolarGC", "RectGC", "FnOn").forEach { name -> assertEquals(CatalogNeed.COMMAND, CalculatorCatalog.entries.first { it.name == name }.need, name) }
    }

    @Test
    fun zoomStatFitsThePointsOfThePlotsAndNotTheFunctions() {
        val controller = CalculatorController()
        fun window() = listOf(0, 1, 3, 4).map { WindowSettingsMemory.value(it).toDouble() }
        fun zoomStat() = controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_9)
        listOf("{1,2,3,4,5}->L1", "{2.2,4.1,6.2,7.9,10.1}->L2", "{-3}->L3").forEach(::submitRaw)
        YEqualsMemory.setEquation(0, "100X")
        try {
            // Without a plot the window stays.
            controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_6)
            zoomStat()
            assertEquals(listOf(-10.0, 10.0, -10.0, 10.0), window())
            assertEquals(CalculatorView.GRAPH, controller.state.view)

            // The window of the reference.
            StatPlotSettingsMemory.setEnabled(0, true)
            zoomStat()
            listOf(.6, 5.4, .857, 11.443).zip(window()) { expected, value -> assertEquals(expected, value, 1e-9) }
            controller.press(CalculatorKey.ZOOM, CalculatorKey.RIGHT, CalculatorKey.DIGIT_1)
            assertEquals(listOf(-10.0, 10.0, -10.0, 10.0), window(), "ZPrevious")

            // One point still gets a window around it, and a plot that cannot be drawn is left out.
            StatPlotSettingsMemory.plot(0).let { it.xList = "L3"; it.yList = "L3" }
            zoomStat()
            assertEquals(listOf(-4.0, -2.0, -4.0, -2.0), window())
            StatPlotSettingsMemory.plot(0).yList = "L2"
            zoomStat()
            assertEquals(listOf(-4.0, -2.0, -4.0, -2.0), window())
        } finally {
            StatPlotSettingsMemory.plot(0).let { it.xList = "L1"; it.yList = "L2" }
            StatPlotSettingsMemory.setAllEnabled(false)
            listOf(CalculatorListName.L1, CalculatorListName.L2, CalculatorListName.L3).forEach(CalculatorListMemory::clear)
        }
    }

    @Test
    fun typingReplacesTheValueThatAWindowTableOrDistributionRowShows() {
        val controller = CalculatorController()
        val state = controller.state
        fun window(index: Int) = WindowSettingsMemory.value(index)
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_6, CalculatorKey.WINDOW, CalculatorKey.DIGIT_5, CalculatorKey.DECIMAL, CalculatorKey.DIGIT_2, CalculatorKey.ENTER)
        assertEquals("5.2", window(0))
        controller.press(CalculatorKey.NEGATIVE, CalculatorKey.DIGIT_7, CalculatorKey.DOWN, CalculatorKey.DOWN)
        assertEquals("-7", window(1))
        // The arrows and the deleting keys edit what is there, from its first character on.
        controller.press(CalculatorKey.DELETE)
        assertEquals("10", window(3))
        controller.press(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_3, CalculatorKey.UP, CalculatorKey.DOWN)
        assertEquals("103", window(3))
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("10", window(3))
        controller.press(CalculatorKey.DIGIT_4)
        assertEquals("104", window(3))
        // So does a value from a menu, and one that is only looked at stays.
        controller.press(CalculatorKey.DOWN, CalculatorKey.SECOND, CalculatorKey.POWER, CalculatorKey.DOWN, CalculatorKey.UP)
        assertEquals("π", window(4))
        controller.press(CalculatorKey.WINDOW, CalculatorKey.DIGIT_9)
        assertEquals("9", window(4))
        controller.press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_6)

        controller.press(CalculatorKey.SECOND, CalculatorKey.WINDOW, CalculatorKey.DIGIT_3, CalculatorKey.ENTER, CalculatorKey.DIGIT_5, CalculatorKey.ENTER, CalculatorKey.UP, CalculatorKey.UP)
        assertEquals("3" to "5", TableSettingsMemory.tblStart() to TableSettingsMemory.deltaTbl())
        controller.press(CalculatorKey.NEGATIVE, CalculatorKey.DIGIT_2, CalculatorKey.DOWN, CalculatorKey.CLEAR, CalculatorKey.DIGIT_1, CalculatorKey.UP, CalculatorKey.DIGIT_0, CalculatorKey.DOWN)
        assertEquals("0" to "1", TableSettingsMemory.tblStart() to TableSettingsMemory.deltaTbl())

        controller.press(CalculatorKey.SECOND, CalculatorKey.MODE, CalculatorKey.SECOND, CalculatorKey.VARS, CalculatorKey.DIGIT_2)
        fun boxes() = state.distributionForm!!.lines.map { it.box!!.text }
        assertEquals(listOf("-1EE99", "", "0", "1"), boxes())
        "85,115,100,15,".forEach { controller.press(if (it == ',') CalculatorKey.ENTER else CalculatorKey.valueOf("DIGIT_$it")) }
        assertEquals(listOf("85", "115", "100", "15"), boxes())
        controller.press(CalculatorKey.ENTER, CalculatorKey.ENTER)
        settle(controller)
        assertEquals("normalcdf(85,115,100,15)" to "0.6826894921", CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })
    }

    @Test
    fun schoolWorkTypedAsOnTheReferenceGivesItsAnswers() {
        val controller = CalculatorController()
        val state = controller.state
        fun answer() = CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result }

        // Right leaves a root, so what follows is not under it.
        controller.press(CalculatorKey.SECOND, CalculatorKey.SQUARE, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_6, CalculatorKey.RIGHT, CalculatorKey.ADD, CalculatorKey.DIGIT_9, CalculatorKey.ENTER)
        assertEquals("sqrt(16)+9" to "13", answer())
        controller.press(CalculatorKey.MATH, CalculatorKey.DIGIT_4, CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_7, CalculatorKey.RIGHT, CalculatorKey.ADD, CalculatorKey.DIGIT_1, CalculatorKey.ENTER)
        assertEquals("cubeRoot(27)+1" to "4", answer())
        // The brackets still open in it are closed with it, and an outer root stays open.
        controller.press(CalculatorKey.SECOND, CalculatorKey.SQUARE, CalculatorKey.SECOND, CalculatorKey.SQUARE, CalculatorKey.COS, CalculatorKey.DIGIT_0, CalculatorKey.RIGHT)
        assertEquals("sqrt(sqrt(cos(0))", CalculatorDisplayMemory.current())
        controller.press(CalculatorKey.ADD, CalculatorKey.DIGIT_3, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.SUBTRACT, CalculatorKey.DIGIT_2, CalculatorKey.ENTER)
        assertEquals("sqrt(sqrt(cos(0))+3)-2" to "0", answer())
        // An empty root is not left, and Classic shows the bracket that has to be typed.
        controller.press(CalculatorKey.SECOND, CalculatorKey.SQUARE, CalculatorKey.RIGHT)
        assertEquals("sqrt(", CalculatorDisplayMemory.current())
        ScreenSettingsMemory.select(MathDisplay.CLASSIC)
        controller.press(CalculatorKey.DIGIT_4, CalculatorKey.RIGHT)
        assertEquals("sqrt(4", CalculatorDisplayMemory.current())
        ScreenSettingsMemory.select(MathDisplay.MATHPRINT)
        controller.press(CalculatorKey.CLEAR)

        // Menus go on at their other end, so Left reaches PROB and Up the last row.
        controller.press(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_0, CalculatorKey.MATH, CalculatorKey.LEFT)
        assertEquals("FRAC", state.compactMenu!!.selectedTab.label)
        controller.press(CalculatorKey.LEFT, CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_3, CalculatorKey.ENTER)
        assertEquals("120", answer().second)
        controller.press(CalculatorKey.MATH, CalculatorKey.UP)
        assertEquals(state.compactMenu!!.selectedTab.items.last(), state.compactMenu!!.selectedItem)
        controller.press(CalculatorKey.DOWN)
        assertEquals(0, state.compactMenu!!.selectedItemIndex)
        repeat(state.compactMenu!!.currentDefinition.tabs.size) { controller.press(CalculatorKey.RIGHT) }
        assertEquals(0, state.compactMenu!!.selectedTabIndex)
        controller.press(CalculatorKey.CLEAR)

        controller.press(CalculatorKey.ZOOM, CalculatorKey.LEFT)
        assertEquals("ZPrevious", controller.currentZoomOptions()[controller.currentZoomSelectedIndex()].label)
        controller.press(CalculatorKey.UP)
        assertEquals("SetFactors...", controller.currentZoomOptions()[controller.currentZoomSelectedIndex()].label)
        controller.press(CalculatorKey.RIGHT, CalculatorKey.UP, CalculatorKey.DOWN)
        assertEquals("ZBox", controller.currentZoomOptions()[controller.currentZoomSelectedIndex()].label)
        controller.press(CalculatorKey.SECOND, CalculatorKey.MODE)

        // Enter repeats the last entry on an empty line, with the answer it gave.
        controller.press(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_0, CalculatorKey.DIGIT_0, CalculatorKey.ENTER, CalculatorKey.MULTIPLY, CalculatorKey.DIGIT_2, CalculatorKey.ENTER, CalculatorKey.ENTER, CalculatorKey.ENTER)
        assertEquals("Ans*2" to "800", answer())
        assertEquals(listOf("200", "400", "800"), CalculatorDisplayMemory.allSubmitted().takeLast(3).map { it.result })
        resetDisplayMemory()
        controller.press(CalculatorKey.ENTER)
        assertEquals(0, CalculatorDisplayMemory.allSubmitted().size, "Nothing to repeat")

        // A power from MATH follows the answer as x² does.
        controller.press(CalculatorKey.DIGIT_4, CalculatorKey.ENTER, CalculatorKey.MATH, CalculatorKey.DIGIT_3, CalculatorKey.ENTER)
        assertEquals("Ans³" to "64", answer())

        // So does a store: without the answer in front, the arrow was dropped and the old value of A shown.
        controller.press(CalculatorKey.STORE)
        assertEquals("Ans->", CalculatorDisplayMemory.current())
        controller.press(CalculatorKey.ALPHA, CalculatorKey.MATH, CalculatorKey.ENTER)
        assertEquals("Ans->A" to "64", answer())
        assertEquals("64", CalculatorVariableMemory.value(CalculatorVariable.A).real.toPlainString())

        // Enter calculates from inside a fraction, as from any other box, and stays in one that is not filled.
        controller.press(CalculatorKey.ALPHA, CalculatorKey.VARIABLE, CalculatorKey.DIGIT_3, CalculatorKey.DOWN, CalculatorKey.ENTER)
        assertTrue(state.fractionTemplate != null)
        controller.press(CalculatorKey.DIGIT_4, CalculatorKey.ENTER)
        assertEquals("3/4", answer().second)
        assertEquals("", CalculatorDisplayMemory.current())
    }

    @Test
    fun everyEnabledMenuRowAndCatalogCommandDoesSomethingOnHome() {
        val controller = CalculatorController()
        val state = controller.state
        val before = mapOf(
            CompactMenuId.MATH to listOf(CalculatorKey.MATH), CompactMenuId.TEST to listOf(CalculatorKey.SECOND, CalculatorKey.MATH),
            CompactMenuId.ANGLE to listOf(CalculatorKey.SECOND, CalculatorKey.APPS), CompactMenuId.VARS to listOf(CalculatorKey.VARS),
            CompactMenuId.STAT to listOf(CalculatorKey.STAT), CompactMenuId.LIST to listOf(CalculatorKey.SECOND, CalculatorKey.STAT),
            CompactMenuId.MATRIX to listOf(CalculatorKey.SECOND, CalculatorKey.RECIPROCAL),
            CompactMenuId.DISTRIBUTIONS to listOf(CalculatorKey.SECOND, CalculatorKey.VARS),
            CompactMenuId.CALCULATE to listOf(CalculatorKey.SECOND, CalculatorKey.TRACE)
        ) + listOf(CompactMenuId.VARS_WINDOW to 1, CompactMenuId.VARS_ZOOM to 2, CompactMenuId.VARS_STATISTICS to 8).associate { (id, row) ->
            id to listOf(CalculatorKey.VARS, CalculatorKey.valueOf("DIGIT_$row"))
        } + listOf(CompactMenuId.Y_VARS_FUNCTION, CompactMenuId.Y_VARS_PARAMETRIC, CompactMenuId.Y_VARS_POLAR, CompactMenuId.Y_VARS_ON_OFF)
            .withIndex().associate { (index, id) -> id to listOf(CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.valueOf("DIGIT_${index + 1}")) }
        assertEquals(CompactMenuId.entries.toSet(), before.keys, "A new menu belongs in this walk")

        fun home() {
            controller.press(CalculatorKey.SECOND, CalculatorKey.MODE)
            if (CalculatorDisplayMemory.current().isNotEmpty()) controller.press(CalculatorKey.CLEAR)
            assertEquals(CalculatorView.HOME to "", state.view to CalculatorDisplayMemory.current())
        }
        fun seen() = listOf(
            state.view, CalculatorDisplayMemory.current(), CalculatorDisplayMemory.allSubmitted().size, state.homeError != null, state.fractionTemplate != null,
            state.template != null, state.pieceCount != null, state.compactMenu?.currentDefinition?.id, state.catalog?.helpOpen, state.statisticsForm != null,
            state.distributionForm != null, state.graphCalc != null, state.recall?.message
        )
        val silent = mutableListOf<String>()
        for ((id, keys) in before) CompactMenuDefinitions.get(id).tabs.forEachIndexed { tab, rows ->
            rows.items.forEachIndexed { row, item ->
                home()
                val blank = seen()
                controller.press(*keys.toTypedArray())
                repeat(tab) { controller.press(CalculatorKey.RIGHT) }
                repeat(row) { controller.press(CalculatorKey.DOWN) }
                val menu = state.compactMenu!!
                assertEquals(item, menu.selectedItem, "$id")
                val refused = !item.available || menu.refuses(item)
                controller.press(CalculatorKey.ENTER)
                // A row that is not available says so and leaves its menu open.
                if (if (refused) state.compactMenu !== menu else seen() == blank) silent += "$id ${rows.label} ${item.label}"
            }
        }
        CalculatorCatalog.entries.forEachIndexed { index, entry ->
            home()
            val blank = seen()
            controller.press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
            state.catalog!!.move(index - state.catalog!!.selectedIndex)
            controller.press(CalculatorKey.ENTER)
            if (seen() == blank) silent += "CATALOG ${entry.name}"
        }
        assertEquals(emptyList(), silent)

        // Without a regression the RegEQ row says so instead of closing the menu over an unchanged line.
        home()
        controller.press(CalculatorKey.VARS, CalculatorKey.DIGIT_8, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.ENTER)
        assertEquals("RegEQ is not defined.", state.recall?.message)
        controller.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals(null to CalculatorView.HOME, state.recall to state.view)
    }

    // The keys and answers of the user's problems; every sign takes the value before it.
    @Test
    fun squareInverseAndCubeTakeTheValueBeforeThemWhateverFollows() {
        val controller = CalculatorController()
        val five = CalculatorKey.DIGIT_5
        val cube = arrayOf(CalculatorKey.MATH, CalculatorKey.DIGIT_3)
        val factorial = arrayOf(CalculatorKey.MATH, CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.DIGIT_4)
        fun entered(vararg keys: CalculatorKey): Pair<String, String> {
            controller.press(CalculatorKey.CLEAR, *keys, CalculatorKey.ENTER)
            return CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result }
        }
        // A power of a power gets parentheses, because two raised signs in a row read as one exponent.
        assertEquals("(5²)^(3)" to "15625", entered(five, CalculatorKey.SQUARE, CalculatorKey.POWER, CalculatorKey.DIGIT_3))
        assertEquals("(5³)²" to "15625", entered(five, *cube, CalculatorKey.SQUARE))
        assertEquals("(5²)³" to "15625", entered(five, CalculatorKey.SQUARE, *cube))
        assertEquals("(2⁻¹)²" to "0.25", entered(CalculatorKey.DIGIT_2, CalculatorKey.RECIPROCAL, CalculatorKey.SQUARE))
        assertEquals("(2²)⁻¹" to "0.25", entered(CalculatorKey.DIGIT_2, CalculatorKey.SQUARE, CalculatorKey.RECIPROCAL))
        assertEquals("(4⁻¹)⁻¹" to "4", entered(CalculatorKey.DIGIT_4, CalculatorKey.RECIPROCAL, CalculatorKey.RECIPROCAL))
        assertEquals("3²!" to "362880", entered(CalculatorKey.DIGIT_3, CalculatorKey.SQUARE, *factorial))
        assertEquals("2^(3^(2))" to "512", entered(CalculatorKey.DIGIT_2, CalculatorKey.POWER, CalculatorKey.DIGIT_3, CalculatorKey.POWER, CalculatorKey.DIGIT_2))
        assertEquals("-3²" to "-9", entered(CalculatorKey.NEGATIVE, CalculatorKey.DIGIT_3, CalculatorKey.SQUARE))
        // A digit after the sign is another factor and no longer part of the exponent.
        assertEquals("5²3" to "75", entered(five, CalculatorKey.SQUARE, CalculatorKey.DIGIT_3))

        CalculatorMatrixMemory.set(CalculatorMatrixName.A, matrix(2, 2, "1", "2", "3", "4"))
        mapOf(
            "{1,2}²^3" to "{1 64}", "{1,2}³²" to "{1 64}", "{2,4}⁻¹⁻¹" to "{2 4}", "#A²^2" to "[[199 290][435 634]]", "#A²³" to "[[5743 8370][12555 18298]]",
            "#A⁻¹⁻¹" to "[[1 2][3 4]]", "#A⁻¹ᵀ" to "[[-2 1.5][1 -0.5]]", "#Aᵀ²" to "[[7 15][10 22]]", "2#A²" to "[[14 20][30 44]]",
            "2^3²" to "512", "(5²)³" to "15625", "frac(1,2)²³" to "1/64", "frac(2,3)⁻¹²" to "9/4", "3²ℂ2" to "36", "30°²" to "0.2741556778", "{1,2}²" to "{1 4}",
            "10^(3)²" to "1000000", "e^(1)²" to "7.389056099", "10^(1)⁻¹" to "0.1", "2*10^(1)³+1" to "2001", "10^(1)²^3" to "1000000", "frac(1,2)10^(1)²" to "50",
            // Saved texts keep the power they always had.
            "10^(2)^2" to "10000", "10^(3)" to "1000",
            "5^2^3" to "390625", "2^-1^2" to "0.5", "{1,2}^2^3" to "{1 256}"
        ).forEach { (entry, result) -> assertEquals(result, submitRaw(named(entry)), entry) }
        assertFails("0⁻¹", CalculatorError.DIVISION_BY_ZERO, 1)
        assertFails("²", CalculatorError.SYNTAX, 0)
        selectRectangularComplexMode()
        mapOf("(1+i)²³" to "-8i", "(1+i)²^2" to "-4+0i", "i⁻¹²" to "-1+0i").forEach { (entry, result) -> assertEquals(result, submitRaw(entry), entry) }

        // The same text means the same on the graph, and each sign is one step for the cursor of every editor.
        assertEquals(64.0, CalculatorDisplayMemory.evaluateForGraph("X²^3", 2.0))
        CalculatorDisplayMemory.appendRecalledHistory("4⁻¹")
        CalculatorDisplayMemory.moveCursorLeft()
        assertEquals(1, CalculatorDisplayMemory.cursorPosition())
        CalculatorDisplayMemory.moveCursorRight()
        CalculatorDisplayMemory.backspaceAtCursor()
        assertEquals("4", CalculatorDisplayMemory.current())
        controller.press(CalculatorKey.Y_EQUALS, CalculatorKey.CLEAR, CalculatorKey.VARIABLE, CalculatorKey.RECIPROCAL, CalculatorKey.LEFT)
        assertEquals("X⁻¹" to 1, YEqualsMemory.equation(0) to YEqualsMemory.cursor(0))
        controller.press(CalculatorKey.DELETE)
        assertEquals("X", YEqualsMemory.equation(0))
    }

    @Test
    fun equationsTakeAnArgumentAndLeaveTheirVariableAlone() {
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal("7"))
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue((1..5).map { CalculatorScalarValue(BigDecimal(it)) }))
        listOf("X²", "Y₁(X-1)+1", "fnInt(Y₁(T),T,0,X)", "5", "Y₆(X)").forEachIndexed { slot, text -> YEqualsMemory.setEquation(slot, text) }
        YEqualsMemory.setEquation(5, "Y₅(X)")
        YEqualsMemory.setEquation(FIRST_POLAR, "2sin(θ)")
        YEqualsMemory.setEquation(GraphType.PARAMETRIC.slots.first, "3T")
        fun answers(vararg expected: Pair<String, String>) = expected.forEach { (entry, result) -> assertEquals(result, submitRaw(entry), entry) }
        answers(
            "Y₁(6)" to "36", "Y₁(X+1)" to "64", "Y₁(L1)" to "{1 4 9 16 25}", "Y₁({1,2})" to "{1 4}", "Y₁(3)²" to "81", "Y₁(6" to "36", "Y₁(3)(2)" to "18",
            "Y₁(Y₁(2))" to "16", "2Y₁(3)X" to "126", "Y₂(3)" to "5", "Y₂(Y₂(3))" to "17", "Y₃(3)" to "9", "Y₄({1,2})" to "{5 5}", "Y1(6)" to "36",
            "r₁(π/2)" to "2", "r₁({0,π/2})" to "{0 2}", "X₁ᴛ(4)" to "12", "sum(seq(Y₁(X),X,1,3))" to "14", "nDeriv(Y₁(X),X,3)" to "6",
            "fnInt(Y₁(T),T,0,3)" to "9", "piecewise(Y₁(2),X>5)" to "4",
            // Only a bracket directly behind the name holds an argument.
            "Y₁*(6)" to "294", "Y₁²(6)" to "14406", "(Y₁)(6)" to "294", "X" to "7"
        )
        assertEquals("7", CalculatorVariableMemory.value(CalculatorVariable.X).real.toPlainString())
        assertEquals("Done", submitRaw("FnOff "))
        answers("Y₁(6)" to "36", "FnOn " to "Done")

        assertFails("Y₁(1,2)", CalculatorError.DATA_TYPE, 6)
        assertFails("Y₁(i)", CalculatorError.DATA_TYPE, 4)
        assertFails(named("Y₁([[1,2]])"), CalculatorError.DATA_TYPE, 10)
        assertFails("Y₁()", CalculatorError.SYNTAX, 3)
        assertFails("Y₁(1/0)", CalculatorError.DIVISION_BY_ZERO, 6)
        assertFails("Y₀(2)", CalculatorError.SYNTAX, 0)
        // Y₅ and Y₆ call each other. The error is found before anything is calculated, and sits on the name that closes the circle.
        val circle = assertIs<HomeOutcome.Failed>(calculate("Y₅(1)")).failure
        assertEquals(CalculatorError.ILLEGAL_NEST to CalculatorErrorLocation.YEquation(CalculatorYFunction.Y6, 0), circle.error to circle.location)
        // Each call is counted, so that a tower of them ends with the usual limit.
        listOf("Y₂(X)+Y₂(X+1)", "Y₃(X)+Y₃(X+1)", "sum(seq(X,A,1,900))").forEachIndexed { index, text -> YEqualsMemory.setEquation(index, text) }
        assertEquals(CalculatorError.WORK_LIMIT, assertIs<HomeOutcome.Failed>(HomeCalculation("Y₁(1)", CalculatorDisplayMemory.snapshot()).run(CalculationWork(2_000))).failure.error)

        // On the graph, in the table and in a function that uses it, the argument is what counts.
        YEqualsMemory.setEquation(0, "X²")
        YEqualsMemory.setEquation(1, "Y₁(X-1)+1")
        listOf(0.0 to 2.0, 3.0 to 5.0).forEach { (x, y) -> assertEquals(y, CalculatorDisplayMemory.evaluateForGraph("Y₂", x)); assertEquals(y, CalculatorDisplayMemory.evaluateForGraph("Y₁(X-1)+1", x)) }
        assertEquals("0.5", submitRaw("solve(Y₁(A)-.25,A,1)"))
        // The solver asks only for what is read from memory.
        SolverMemory.edit(0) { it.replace("Y₁(A)-B") }
        val controller = CalculatorController()
        controller.press(CalculatorKey.MATH, CalculatorKey.ALPHA, CalculatorKey.PROGRAM, CalculatorKey.ENTER, CalculatorKey.ENTER)
        assertEquals(listOf(CalculatorVariable.A, CalculatorVariable.B), controller.state.solver!!.variables)
        SolverMemory.edit(0) { it.clear() }
    }

    @Test
    fun bracketsLeftOpenEndWithTheEntryAndWithTheirEquation() {
        CalculatorVariableMemory.set(CalculatorVariable.X, BigDecimal("2"))
        mapOf(
            "(1+2" to "3", "2(3+(4" to "14", "{1,2,3" to "{1 2 3}", "mean({85,90" to "87.5", "[[1,2][3,4" to "[[1 2][3 4]]", "det([[1,2][3,4" to "-2", "{1,(2" to "{1 2}",
            "sin(0" to "0", "abs((-3" to "3", "(1+2->A" to "3", "A" to "3",
            // A conversion belongs to the whole entry, so what is open ends before it.
            "(.25►Frac" to "1/4", "cos(0►Frac" to "1", "{.25►Frac" to "{1/4}"
        ).forEach { (entry, result) -> assertEquals(result, submitRaw(entry), entry) }
        assertFails("(1+", CalculatorError.SYNTAX, 3)
        assertFails("{1,", CalculatorError.SYNTAX, 3)
        assertFails("{1,2)", CalculatorError.SYNTAX, 4)
        assertFails("1+2)", CalculatorError.SYNTAX, 3)
        assertFails("(1/0", CalculatorError.DIVISION_BY_ZERO, 4)
        assertFails("(sqrt(4►Rect", CalculatorError.DATA_TYPE, 7)
        assertFails("(1►Frac+1", CalculatorError.SYNTAX, 2)

        // An equation means everywhere what it means as its own graph.
        listOf("4sin(X", "(X+1", "Y₁+1", "X)+(2").forEachIndexed { slot, text -> YEqualsMemory.setEquation(slot, text) }
        val own = CalculatorDisplayMemory.evaluateForGraph("4sin(X", 2.0)!!
        assertEquals(own + 1, CalculatorDisplayMemory.evaluateForGraph("Y₃", 2.0)!!, 1e-12)
        mapOf("Y₁" to "3.637189707", "Y₁+1" to "4.637189707", "Y₁(0)+5" to "5", "Y₂²" to "9", "Y₂(2)*3" to "9", "fnInt(Y₂,X,0,2)" to "4", "nDeriv(Y₂,X,1)" to "1")
            .forEach { (entry, result) -> assertEquals(result, submitRaw(entry), entry) }
        val wrong = assertIs<HomeOutcome.Failed>(calculate("Y₄")).failure
        assertEquals(CalculatorError.SYNTAX to CalculatorErrorLocation.YEquation(CalculatorYFunction.Y4, 1), wrong.error to wrong.location)
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("X)+(2", 2.0))
    }

    @Test
    fun negativeNumbersHaveOddRootsInRealMode() {
        val real = mapOf(
            "(-8)^(1/3)" to "-2", "(-8)^(2/3)" to "4", "(-8)^(-1/3)" to "-0.5", "(-8)^(5/3)" to "-32", "(-8)^(1/7)" to "-1.345900193", "(-8)^(3/7)" to "-2.438027308",
            "(-8)^(2/101)" to "1.042036592", "(-8)^.12" to "-1.283425898", "(-8)^1.4" to "-18.37917368", "(-8)^(1/1001)" to "-1.002079523", "(-32)^.2" to "-2",
            "(-8)^.3333333333333" to "-2", "{-8,27}^(1/3)" to "{-2 3}"
        )
        real.forEach { (entry, result) -> assertEquals(result, submitRaw(entry), entry) }
        listOf("(-8)^(1/2)", "(-8)^(1/6)", "(-8)^.3", "(-8)^.333333333333", "(-8)^π").forEach { assertEquals("ERROR: NONREAL ANSWERS", submitRaw(it), it) }
        assertEquals(-2.0, CalculatorDisplayMemory.evaluateForGraph("X^(1/3)", -8.0))
        // A complex mode keeps the principal value.
        selectRectangularComplexMode()
        assertEquals("1+1.732050808i", submitRaw("(-8)^(1/3)"))
    }

    @Test
    fun relationsAndLogicOnABlankLineCompareTheAnswer() {
        val controller = CalculatorController()
        fun after(vararg keys: CalculatorKey): Pair<String, String> {
            controller.press(CalculatorKey.CLEAR, CalculatorKey.DIGIT_5, CalculatorKey.ENTER, CalculatorKey.SECOND, CalculatorKey.MATH, *keys, CalculatorKey.ENTER)
            return CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result }
        }
        assertEquals("Ans=5" to "1", after(CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_5))
        assertEquals("Ans>7" to "0", after(CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_7))
        assertEquals("Ansand1" to "1", after(CalculatorKey.RIGHT, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_1))
        assertEquals("Ansor0" to "1", after(CalculatorKey.RIGHT, CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_0))
        assertEquals("Ansxor1" to "0", after(CalculatorKey.RIGHT, CalculatorKey.DIGIT_3, CalculatorKey.DIGIT_1))
    }

    // What is typed is what is calculated.

    /**
     * Keys by their sign: digits, `+ - * / ( ) , . ^ X`, `n` for (−), `r` for √, `q` for x², `i` for x⁻¹, `e` for e^, `t` for 10^, `E` for EE,
     * `f` for the fraction key, `m` for the size of a matrix and `M` for that size put in, `s` for STO, `d` for DEL, `I` for INS, `c` for Clear, and `<`,
     * `>`, `u`, `v` for the arrows.
     */
    private fun CalculatorController.typeKeys(text: String) = text.forEach { sign ->
        when (sign) {
            'r' -> dispatchSecond(this, CalculatorKey.SQUARE)
            'e' -> dispatchSecond(this, CalculatorKey.LN)
            't' -> dispatchSecond(this, CalculatorKey.LOG)
            'E' -> dispatchSecond(this, CalculatorKey.COMMA)
            'I' -> dispatchSecond(this, CalculatorKey.DELETE)
            'f' -> dispatchAlpha(this, CalculatorKey.VARIABLE)
            'm' -> dispatchAlpha(this, CalculatorKey.ZOOM)
            'M' -> dispatchAlpha(this, CalculatorKey.ZOOM).also { press(CalculatorKey.ENTER) }
            '[' -> dispatchSecond(this, CalculatorKey.MULTIPLY)
            ']' -> dispatchSecond(this, CalculatorKey.SUBTRACT)
            else -> press(
                when (sign) {
                    '+' -> CalculatorKey.ADD
                    '-' -> CalculatorKey.SUBTRACT
                    '*' -> CalculatorKey.MULTIPLY
                    '/' -> CalculatorKey.DIVIDE
                    '(' -> CalculatorKey.OPEN_PARENTHESIS
                    ')' -> CalculatorKey.CLOSE_PARENTHESIS
                    ',' -> CalculatorKey.COMMA
                    '.' -> CalculatorKey.DECIMAL
                    '^' -> CalculatorKey.POWER
                    'X' -> CalculatorKey.VARIABLE
                    'n' -> CalculatorKey.NEGATIVE
                    'q' -> CalculatorKey.SQUARE
                    'i' -> CalculatorKey.RECIPROCAL
                    'd' -> CalculatorKey.DELETE
                    'c' -> CalculatorKey.CLEAR
                    '<' -> CalculatorKey.LEFT
                    '>' -> CalculatorKey.RIGHT
                    'v' -> CalculatorKey.DOWN
                    'u' -> CalculatorKey.UP
                    's' -> CalculatorKey.STORE
                    '=' -> CalculatorKey.ENTER
                    else -> CalculatorKey.valueOf("DIGIT_$sign")
                }
            )
        }
    }

    private fun lastEntry() = CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result }

    private fun restartHome() {
        resetDisplayMemory()
        invokePrivateNoArg(CalculatorDisplayMemory, "load")
        setField(CalculatorDisplayMemory, "cursor", CalculatorDisplayMemory.current().length)
    }

    @Test
    fun aHomeLineTakesALongEntryAndEveryWayBackToItKeepsItWhole() {
        val controller = CalculatorController()
        val ones = List(19) { "1" }.joinToString("+")
        controller.typeKeys("$ones=")
        settle(controller)
        assertEquals(ones to "19", lastEntry())
        // ENTRY, then a change in the middle: the token under the cursor, INS and DEL.
        dispatchSecond(controller, CalculatorKey.ENTER)
        controller.typeKeys("<".repeat(18) + "7")
        dispatchSecond(controller, CalculatorKey.DELETE)
        controller.typeKeys("00")
        dispatchSecond(controller, CalculatorKey.DELETE)
        controller.press(CalculatorKey.DELETE, CalculatorKey.DELETE)
        controller.typeKeys("=")
        settle(controller)
        assertEquals(ones.replaceRange(19, 22, "700"), lastEntry().first)
        // Reused from history, stored, and copied by RCL behind other text.
        controller.press(CalculatorKey.UP, CalculatorKey.UP, CalculatorKey.UP, CalculatorKey.UP, CalculatorKey.ENTER)
        assertEquals(ones, CalculatorDisplayMemory.current())
        controller.press(CalculatorKey.STORE)
        dispatchAlpha(controller, CalculatorKey.MATH)
        controller.typeKeys("=")
        settle(controller)
        assertEquals("$ones->A" to "19", lastEntry())
        YEqualsMemory.setEquation(0, ones)
        controller.typeKeys("2*(")
        dispatchSecond(controller, CalculatorKey.STORE)
        controller.press(CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_1, CalculatorKey.ENTER)
        controller.typeKeys(")=")
        settle(controller)
        assertEquals("2*($ones)" to "38", lastEntry())
        // Goto finds the error far behind character 31, and the correction is calculated.
        controller.typeKeys("$ones/0=")
        settle(controller)
        assertEquals("$ones/0" to CalculatorError.DIVISION_BY_ZERO, CalculatorDisplayMemory.current() to controller.state.homeError?.failure?.error)
        controller.typeKeys("2")
        assertEquals(39, CalculatorDisplayMemory.cursorPosition())
        controller.typeKeys("<1=")
        settle(controller)
        assertEquals("$ones/1" to "19", lastEntry())
        // An unfinished line and the history are the same after a restart.
        controller.typeKeys("$ones+")
        val history = CalculatorDisplayMemory.allSubmitted()
        restartHome()
        assertEquals("$ones+" to history, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.allSubmitted())
    }

    @Test
    fun aHomeLineHoldsTwoHundredCharactersAndRefusesTheNextWithoutAChange() {
        val controller = CalculatorController()
        controller.typeKeys("1+".repeat(99) + "12")
        val full = "1+".repeat(99) + "12"
        assertEquals(full, CalculatorDisplayMemory.current())
        controller.typeKeys("3")
        assertEquals(full to 200, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition())
        controller.typeKeys("=")
        settle(controller)
        assertEquals(full to "111", lastEntry())
        // As deep as the line lets brackets go, it calculates and does not break off.
        CalculatorDisplayMemory.appendRecalledHistory("(".repeat(99) + "1" + ")".repeat(99))
        controller.typeKeys("=")
        settle(controller)
        assertEquals("1", lastEntry().second)
        CalculatorDisplayMemory.appendRecalledHistory("sqrt(".repeat(39) + "1")
        controller.typeKeys("=")
        settle(controller)
        assertEquals("1", lastEntry().second)
        // An entry that an earlier version could not have made is not brought back in part.
        CalculatorDisplayMemory.replaceCurrentWithSubmittedInput("9".repeat(150) + "+" + "8".repeat(60))
        assertEquals("", CalculatorDisplayMemory.current())
    }

    @Test
    fun fractionBoxesHoldOrdinaryFormulasAndAFinishedOneIsNeverLost() {
        val controller = CalculatorController()
        fun line() = CalculatorDisplayMemory.current()
        controller.typeKeys("f(n5+r5q-4*6))v2=")
        settle(controller)
        assertEquals("frac((-5+sqrt(5²-4*6)),2)" to "-2", lastEntry())
        controller.typeKeys("f1234567+123456v1=")
        settle(controller)
        assertEquals("1358023", lastEntry().second)
        // A name is one step of the cursor and one key, in the box as on the line.
        controller.typeKeys("f")
        controller.press(CalculatorKey.MATH, CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.DIGIT_8)
        controller.typeKeys("1,2,2")
        assertEquals("randIntNoRep(1,2,2", controller.state.fractionTemplate!!.field(0))
        controller.typeKeys("<<<<<<")
        assertEquals(0, controller.state.fractionTemplate!!.cursor(0))
        controller.press(CalculatorKey.DELETE)
        assertEquals("1,2,2", controller.state.fractionTemplate!!.field(0))
        controller.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        // (−) is the sign of the next operand, as everywhere else.
        controller.typeKeys("f8*n3v5>")
        assertEquals("frac(8*-3,5)", line())
        controller.press(CalculatorKey.CLEAR)

        controller.typeKeys("f1+2v3>+f4+5v6>+f7+8v9>")
        assertEquals("frac(1+2,3)+frac(4+5,6)+frac(7+8,9)", line())
        controller.press(CalculatorKey.CLEAR)
        // However full the line is, every way out of a fraction leaves what its boxes showed.
        (180..200).forEach { length ->
            val before = "1".repeat(length)
            CalculatorDisplayMemory.appendRecalledHistory(before)
            controller.typeKeys("f123456v789")
            val shown = controller.state.fractionTemplate?.let { "frac(${it.field(0)},${it.field(1)})" }
            if (shown == null) assertTrue(line().startsWith(before), "$length")
            else {
                controller.typeKeys(">")
                assertEquals(before + shown, line(), "$length")
            }
            assertEquals(null, controller.state.fractionTemplate)
            controller.press(CalculatorKey.CLEAR)
        }
        // The same in a WINDOW value and in a box of a template.
        controller.press(CalculatorKey.WINDOW)
        controller.typeKeys("f12345678v12345678")
        val shown = controller.state.fractionTemplate!!.let { "frac(${it.field(0)},${it.field(1)})" }
        controller.typeKeys(">")
        assertEquals(shown, WindowSettingsMemory.value(0))
    }

    @Test
    fun everyFieldThatRefusesAKeyKeepsItsTextAndSaysSo() {
        val second = CalculatorKey.SECOND
        // How each field is opened and how many digits it takes.
        val fields = listOf(
            Triple("Home", listOf<CalculatorKey>(), 200),
            Triple("Y=", listOf(CalculatorKey.Y_EQUALS), 200),
            Triple("WINDOW", listOf(CalculatorKey.WINDOW), 16),
            Triple("TBLSET", listOf(second, CalculatorKey.WINDOW), 16),
            Triple("Solver", listOf(CalculatorKey.MATH, CalculatorKey.ALPHA, CalculatorKey.PROGRAM), 31),
            Triple("Matrix size", listOf(second, CalculatorKey.RECIPROCAL, CalculatorKey.LEFT, CalculatorKey.DIGIT_1), 2),
            Triple("Matrix cell", listOf(second, CalculatorKey.RECIPROCAL, CalculatorKey.LEFT, CalculatorKey.DIGIT_1, CalculatorKey.ENTER, CalculatorKey.ENTER), 31),
            Triple("List cell", listOf(CalculatorKey.STAT, CalculatorKey.DIGIT_1), 31),
            Triple("List header", listOf(CalculatorKey.STAT, CalculatorKey.DIGIT_1, CalculatorKey.UP, CalculatorKey.CLEAR), 200),
            Triple("DISTR box", listOf(second, CalculatorKey.VARS, CalculatorKey.DIGIT_2), 200),
            Triple("Template box", listOf(CalculatorKey.MATH, CalculatorKey.DIGIT_8, CalculatorKey.VARIABLE), 200),
            // The rest of the line belongs to `frac(,0)`, and a WINDOW value to `frac(,0)` too.
            Triple("Fraction", listOf(CalculatorKey.ALPHA, CalculatorKey.VARIABLE), 192),
            Triple("Fraction in WINDOW", listOf(CalculatorKey.WINDOW, CalculatorKey.ALPHA, CalculatorKey.VARIABLE), 8)
        )
        fields.forEach { (name, keys, limit) ->
            resetCalculatorState()
            val controller = CalculatorSession().controller
            val state = controller.state
            fun line() = editedLine(controller)
            controller.press(*keys.toTypedArray())
            val open = state.view
            repeat(limit) {
                controller.typeKeys("1")
                assertEquals(null, state.notice, "$name, digit ${it + 1}")
            }
            assertEquals("1".repeat(limit) to limit, line(), name)
            controller.typeKeys("2")
            assertEquals("1".repeat(limit) to limit, line(), name)
            assertEquals(EntryNotice.FULL to open, state.notice to state.view, name)
            // The next key takes the sign away. A sign and a name have no room either, and a name is never cut.
            controller.press(second)
            assertEquals(null, state.notice, name)
            controller.press(second)
            controller.press(CalculatorKey.NEGATIVE)
            assertEquals("1".repeat(limit), line().first, name)
            assertTrue(state.notice != null, name)
            controller.press(CalculatorKey.LN)
            assertEquals("1".repeat(limit), line().first, name)
            assertTrue(state.notice != null, name)
        }
    }

    @Test
    fun aRefusedPasteOrTemplateChangesNothingAndSaysWhy() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun line() = CalculatorDisplayMemory.current()
        val almost = "1".repeat(195)
        CalculatorDisplayMemory.appendRecalledHistory(almost)
        // A fraction, a menu name and a template need more than is left. Nothing of them is entered.
        controller.typeKeys("f")
        assertEquals(Triple(null, EntryNotice.FULL, almost), Triple(state.fractionTemplate, state.notice, line()))
        controller.press(CalculatorKey.MATH, CalculatorKey.LEFT, CalculatorKey.LEFT, CalculatorKey.DIGIT_8)
        assertEquals(EntryNotice.FULL to almost, state.notice to line())
        controller.press(CalculatorKey.MATH, CalculatorKey.DIGIT_8)
        assertTrue(state.template != null, "A template counts as one character")
        controller.press(CalculatorKey.CLEAR)
        assertEquals(almost to null, line() to state.template)
        // RCL and CATALOG keep the reason they have always given.
        CalculatorVariableMemory.set(CalculatorVariable.C, BigDecimal("123456789"))
        dispatchSecond(controller, CalculatorKey.STORE)
        dispatchAlpha(controller, CalculatorKey.PROGRAM)
        controller.press(CalculatorKey.ENTER)
        assertEquals("Too long: 9 characters do not fit on this line." to null, state.recall?.refusal to state.notice)
        controller.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals("" to null, line() to state.notice)
        // History and ENTRY.
        CalculatorDisplayMemory.appendRecalledHistory("1".repeat(150))
        controller.typeKeys("=")
        settle(controller)
        controller.typeKeys("2".repeat(60))
        controller.press(CalculatorKey.UP, CalculatorKey.UP, CalculatorKey.ENTER)
        assertEquals(EntryNotice.FULL to "2".repeat(60), state.notice to line())
        controller.press(CalculatorKey.CLEAR)

        // A key that the line does not take at the cursor says that too, and one that types does not.
        controller.typeKeys("(")
        controller.typeKeys("+")
        assertEquals(EntryNotice.NOT_HERE to "(", state.notice to line())
        controller.typeKeys("8")
        assertEquals(null to "(8", state.notice to line())
        controller.press(CalculatorKey.CLEAR)
        // A box that is still empty keeps ENTER, and a fraction that is not finished is not dropped in silence.
        controller.typeKeys("f7=")
        assertEquals(EntryNotice.EMPTY_BOX to "7", state.notice to state.fractionTemplate?.field(0))
        controller.press(CalculatorKey.Y_EQUALS)
        assertEquals(EntryNotice.FRACTION_REMOVED to null, state.notice to state.fractionTemplate)
        dispatchSecond(controller, CalculatorKey.MODE)
        assertEquals("" to null, line() to state.notice)
        // A finished one goes into the line on every way out, also through a menu.
        listOf(CalculatorKey.Y_EQUALS, CalculatorKey.WINDOW, CalculatorKey.GRAPH, CalculatorKey.TRACE, CalculatorKey.STAT).forEach { way ->
            controller.typeKeys("5+f1v2")
            controller.press(way)
            if (way == CalculatorKey.STAT) controller.press(CalculatorKey.ENTER)
            assertEquals("5+frac(1,2)" to null, line() to state.fractionTemplate, way.name)
            dispatchSecond(controller, CalculatorKey.MODE)
            controller.press(CalculatorKey.CLEAR)
        }
        // What is left open in a box is closed there and cannot reach into the next one.
        controller.typeKeys("fr16v(1+1>")
        assertEquals("frac(sqrt(16),(1+1))", line())
        controller.typeKeys("=")
        settle(controller)
        assertEquals("2", lastEntry().second)
        // A value that was only shown stays when what would replace it has no room.
        controller.press(CalculatorKey.WINDOW)
        CalculatorVariableMemory.set(CalculatorVariable.C, BigDecimal("0.12345678901234567"))
        dispatchSecond(controller, CalculatorKey.STORE)
        dispatchAlpha(controller, CalculatorKey.PROGRAM)
        controller.press(CalculatorKey.ENTER, CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals("-10", WindowSettingsMemory.value(0))
        controller.typeKeys("5")
        assertEquals("5", WindowSettingsMemory.value(0))
    }

    @Test
    fun secondLeftAndRightGoToTheEndsOfEveryLine() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun ends(vararg keys: CalculatorKey) {
            controller.press(*keys)
            controller.typeKeys("12345")
            fun cursor() = editedLine(controller).second
            assertEquals(5, cursor(), state.view.name)
            dispatchSecond(controller, CalculatorKey.LEFT)
            assertEquals(0, cursor(), state.view.name)
            assertEquals(null, state.notice)
            dispatchSecond(controller, CalculatorKey.RIGHT)
            assertEquals(5, cursor(), state.view.name)
        }
        ends()
        ends(CalculatorKey.Y_EQUALS)
        ends(CalculatorKey.WINDOW)
        ends(CalculatorKey.SECOND, CalculatorKey.WINDOW)
        ends(CalculatorKey.MATH, CalculatorKey.ALPHA, CalculatorKey.PROGRAM)
        ends(CalculatorKey.SECOND, CalculatorKey.RECIPROCAL, CalculatorKey.LEFT, CalculatorKey.DIGIT_1, CalculatorKey.ENTER, CalculatorKey.ENTER)
        ends(CalculatorKey.SECOND, CalculatorKey.VARS, CalculatorKey.DIGIT_2)
        ends(CalculatorKey.SECOND, CalculatorKey.MODE, CalculatorKey.ALPHA, CalculatorKey.VARIABLE)
        controller.press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        ends(CalculatorKey.CLEAR, CalculatorKey.MATH, CalculatorKey.DIGIT_9)
    }

    @Test
    fun leftAndRightScrollASelectedHistoryLineAndNarrationSaysWhatWasRefused() {
        val controller = CalculatorSession().controller
        val state = controller.state
        controller.typeKeys("1".repeat(100) + "=")
        settle(controller)
        controller.press(CalculatorKey.UP, CalculatorKey.UP, CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.LEFT)
        assertEquals(1, state.historyScroll)
        dispatchSecond(controller, CalculatorKey.RIGHT)
        assertEquals(Int.MAX_VALUE, state.historyScroll)
        controller.press(CalculatorKey.RIGHT)
        assertEquals(Int.MAX_VALUE, state.historyScroll)
        dispatchSecond(controller, CalculatorKey.LEFT)
        assertEquals(0, state.historyScroll)
        controller.press(CalculatorKey.RIGHT, CalculatorKey.DOWN)
        assertEquals(0, state.historyScroll, "Another line starts at its left end")
        controller.press(CalculatorKey.UP, CalculatorKey.ENTER)
        assertEquals("1".repeat(100), CalculatorDisplayMemory.current())

        fun spoken(notice: EntryNotice?) = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Entry, CalculatorView.HOME, ModifierLayer.NORMAL, false, null, CalculatorBindingLabels(), notice = notice
        ).title
        assertEquals("The line is full, nothing was added. ${spoken(null)}", spoken(EntryNotice.FULL))
    }

    @Test
    fun aPannedLineMovesOnlyWhenItsCursorLeavesIt() {
        val pan = LinePan(mark = 4)
        // 30 cells of 6 on a line of 60: at the end, back inside the view, out of it, and to the start.
        fun at(cell: Int, line: Any = "a") = pan.follow(line, cell * 6, cell * 6 + 6, 186, 60)
        assertEquals(126, at(30))
        assertEquals(126, at(23))
        assertEquals(116, at(20))
        assertEquals(116, at(21))
        assertEquals(0, at(0))
        assertEquals(0, at(8))
        assertEquals(4, at(9))
        assertEquals(126, at(30))
        // Another line starts at its left edge, and one that fits is never moved.
        assertEquals(0, at(2, "b"))
        assertEquals(0, pan.follow("b", 54, 60, 60, 60))
    }

    // (−) is the sign of what comes after it, and exponents are raised boxes. Keys and answers as on the simulator (OS unknown).

    /** What each of the key texts leaves on an empty Home line, with `|` at the cursor, and its answer if it ends with Enter. */
    private fun assertHomeKeys(vararg cases: Pair<String, String>) = cases.forEach { (keys, expected) ->
        val controller = CalculatorController()
        CalculatorDisplayMemory.placeCursor(CalculatorDisplayMemory.current().length)
        while (CalculatorDisplayMemory.current().isNotEmpty()) CalculatorDisplayMemory.clearCurrent()
        controller.typeKeys(keys)
        val shown = if (keys.endsWith("=")) controller.state.homeError?.failure?.error?.title ?: lastEntry().let { (input, answer) -> "$input=$answer" }
        else editedLine(controller).let { (text, cursor) -> StringBuilder(text).insert(cursor, '|').toString() }
        assertEquals(expected, shown, keys)
    }

    @Test
    fun theNegativeKeyPutsASignAtTheCursorAndNeverSubtracts() {
        assertHomeKeys(
            "5n2=" to "5*-2=-10", "8n5=" to "8*-5=-40", "4qn3=" to "4²*-3=-48", "2+3n4=" to "2+3*-4=-10", "5-n2=" to "5--2=7",
            "nn3=" to "--3=3", "(2)n3=" to "(2)*-3=-6", "Xn2=" to "X*-2=0", "3En2=" to "3EE-2=${CalculatorNumberFormat.format(BigDecimal("0.03"))}",
            "3E2n1=" to "3EE2*-1=-300", "n5" to "-5|", "5n" to "5*-|", "12<n" to "1*-|", "12<In" to "1*-|2",
            // Nothing that is changed beside a sign makes it subtract either.
            "n2<<I5=" to "5*-2=-10", "5+n2<<<d=" to "5*-2=-10", "5n2<<<d=" to "5*-2=-10", "5*n2<<<3=" to "53*-2=-106"
        )
    }

    @Test
    fun aSignBehindAnAnswerOrInFrontOfOneKeepsItsMeaning() {
        assertHomeKeys("7=" to "7=7", "n=" to "ERROR: SYNTAX", "0-3=" to "0-3=-3")
        CalculatorDisplayMemory.clearCurrent()
        CalculatorController().typeKeys("5")
        CalculatorDisplayMemory.appendRecalledHistory("-3")
        assertEquals("5*-3", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.submit()
        assertEquals("5*-3" to "-15", lastEntry())
    }

    @Test
    fun theNegativeKeyWritesTheSameInEveryOtherField() {
        val controller = CalculatorController()
        fun CalculatorController.line() = editedLine(this).first
        controller.press(CalculatorKey.Y_EQUALS)
        controller.typeKeys("Xqn3")
        assertEquals("X²*-3", controller.line())
        // A stored value is replaced by the sign that starts the new one.
        controller.press(CalculatorKey.WINDOW)
        controller.typeKeys("n5n2")
        assertEquals("-5*-2", controller.line())
        dispatchSecond(controller, CalculatorKey.WINDOW)
        controller.typeKeys("5n2")
        assertEquals("5*-2", controller.line())
        controller.press(CalculatorKey.DOWN)
        assertEquals("-10", TableSettingsMemory.value(0))
        controller.press(CalculatorKey.STAT, CalculatorKey.DIGIT_1)
        controller.typeKeys("5n2")
        assertEquals("5*-2", controller.line())
        // A box of a fraction, and that fraction in the line.
        controller.press(CalculatorKey.MODE)
        dispatchSecond(controller, CalculatorKey.MODE)
        controller.typeKeys("f5n2")
        assertEquals("5*-2", controller.line())
    }

    @Test
    fun anExponentIsAnOwnBoxInMathPrintUntilRightLeavesIt() {
        assertHomeKeys(
            "2^" to "2^(|)", "2^3+1=" to "2^(3+1)=16", "2^3>+1=" to "2^(3)+1=9", "2^3^2=" to "2^(3^(2))=512", "2^n3=" to "2^(-3)=0.125",
            "2^3n1=" to "2^(3*-1)=0.125", "e2>+1=" to "e^(2)+1=8.389056099", "t3>+1=" to "10^(3)+1=1001", "2^3>4=" to "2^(3)4=32",
            "2^3>n4=" to "2^(3)*-4=-32", "n2^2=" to "-2^(2)=-4", "2^=" to "ERROR: SYNTAX", "2^>+1=" to "ERROR: SYNTAX",
            "45<^" to "4^(|)", "45<I^2" to "4^(2|)5",
            // Its parentheses are the ones that are typed there, and a missing one is added.
            "2^(3+1)=" to "2^((3+1))=16", "t3)=" to "10^((3))=1000", "2^r9" to "2^(sqrt(9|))",
            // The arrows go in and out on both sides.
            "2^3<" to "2^(|3)", "2^3<<" to "2|^(3)", "2^3<<>>>" to "2^(3)|", "2^3><" to "2^(3|)",
            // DEL and Clear stay in the box as long as there is something in it.
            "2^34d" to "2^(34|)", "2^34<<d" to "2^(|4)", "2^34<<dd" to "2^(|)", "2^34<<ddd" to "2|", "ed" to "|", "2^34c" to "2^(|)", "2^34cc" to "|",
            "2^34>+5<<<6" to "2^(346|)+5", "e2<<d" to "|2"
        )
    }

    @Test
    fun aPowerOfAPowerGetsTheParenthesesThatShowIt() {
        assertHomeKeys(
            "2^3>^2=" to "(2^(3))^(2)=64", "2^3>q=" to "(2^(3))²=64", "2^3>i=" to "(2^(3))⁻¹=0.125", "5qi=" to "(5²)⁻¹=0.04", "2^3q=" to "2^(3²)=512",
            "t3>q=" to "(10^(3))²=1000000", "5q<I^2=" to "(5^(2))²=625"
        )
    }

    @Test
    fun boxesShowEveryStoredPowerWithoutChangingItsValue() {
        mapOf(
            "2^3+1" to "2^(3)+1", "2^3^2" to "2^(3^(2))", "2^(3+1)" to "2^(3+1)", "(2^3)^2" to "(2^(3))^(2)", "-2^2" to "-2^(2)", "2^-1" to "2^(-1)",
            "2^3²" to "2^(3²)", "2^(3)²" to "2^((3)²)", "5²⁻¹" to "(5²)⁻¹", "3²³" to "(3²)³", "10^(3)²" to "(10^(3))²", "2*10^(2)⁻¹" to "2*(10^(2))⁻¹",
            "210^(2)²" to "210^((2)²)", "2^3!" to "2^(3!)", "2^(1+1" to "2^(1+1)", "2^sqrt(9)" to "2^(sqrt(9))", "sin⁻¹(0)²" to "sin⁻¹(0)²",
            "2^-3^2" to "2^(-3^(2))", "2^3X" to "2^(3)X", "2^3(4)" to "2^(3)(4)", "(1+1)^2" to "(1+1)^(2)", "4^.5►Frac" to "4^(.5)►Frac", "4^(1►Frac" to "4^(1)►Frac",
            "[[1,2][3,4]]²⁻¹" to "([[1,2][3,4]]²)⁻¹", "[[1,2][3,4]]^2ᵀ" to "[[1,2][3,4]]^(2)ᵀ", "{1,2}^2²" to "{1,2}^(2²)", "2^" to "2^()", "3+4" to "3+4"
        ).forEach { (stored, shown) ->
            assertEquals(shown, PowerNotation.boxed(stored), stored)
            assertEquals(shown, PowerNotation.boxed(shown), "$stored again")
            fun answer(text: String) = when (val outcome = calculate(text)) {
                is HomeOutcome.Succeeded -> outcome.result.display
                is HomeOutcome.Failed -> outcome.failure.error.title
            }
            assertEquals(answer(stored), answer(shown), stored)
        }
    }

    @Test
    fun classicKeepsThePowerOnOneLineAndTheSignAtTheCursor() {
        ScreenSettingsMemory.select(MathDisplay.CLASSIC)
        try {
            assertHomeKeys(
                "2^3^2=" to "2^3^2=512", "2^3+1=" to "2^3+1=9", "e2)+1=" to "e^(2)+1=8.389056099", "5n2=" to "5*-2=-10", "2^3q=" to "2^3²=512",
                "2^3>q" to "2^3²|", "2^3<<" to "2|^3"
            )
        } finally {
            ScreenSettingsMemory.select(MathDisplay.MATHPRINT)
        }
    }

    @Test
    fun aRecalledPowerKeepsItsTextUntilItIsEdited() {
        val controller = CalculatorController()
        CalculatorDisplayMemory.replaceCurrentWithSubmittedInput("2^3+1")
        assertEquals("2^3+1", CalculatorDisplayMemory.current())
        controller.typeKeys("+1")
        assertEquals("2^(3)+1+1", CalculatorDisplayMemory.current())
        assertEquals("10", submitEntry())
    }

    @Test
    fun raisedExponentsAreFoundOutsideNamesAndShownOnOneLineWithoutNeedlessParentheses() {
        fun raised(text: String) = MathDisplayTokens.firstPowerIn(text)?.let { "${text.substring(0, it.start)}[${it.exponent}]${text.substring(it.endExclusive)}" }
        mapOf(
            "2^(3+1)*4" to "2[3+1]*4", "2^(3^(2))" to "2[3^(2)]", "e^()" to "e[]", "X²+1" to "X[2]+1", "5³" to "5[3]", "Ⓐ⁻¹" to "Ⓐ[-1]",
            "sin⁻¹(X)²" to "sin⁻¹(X)[2]", "³√(8)" to null, "χ²cdf(1,2,3" to null, "2^3" to null, "7+1" to null
        ).forEach { (text, shown) -> assertEquals(shown, raised(text), text) }
        assertIs<MathDisplayToken.Power>(MathDisplayTokens.firstIn("X^(sqrt(2))", powers = true))
        assertIs<MathDisplayToken.Root>(MathDisplayTokens.firstIn("sqrt(X^(2))", powers = true))
        mapOf(
            "2^(3)+1" to "2^3+1", "X^(2)" to "X^2", "X^(12)-X" to "X^12-X", "2^(3)4" to "2^(3)4", "2^(3)^(2)" to "2^(3)^2", "X^(-1)" to "X^(-1)", "2^(X+1)" to "2^(X+1)"
        ).forEach { (text, line) -> assertEquals(line, PowerNotation.onOneLine(text)) }
    }

    @Test
    fun aDrawnTextTellsTheSignOfANumberFromASubtraction() {
        // ~ is the sign of a number, − a subtraction.
        fun drawn(text: String) = text.replace(NegativeSign.SIGN, '~')
        mapOf(
            "5*-2" to "5*~2", "5-2" to "5−2", "5--2" to "5−~2", "--3" to "~~3", "-" to "~", "(-X)-Y₁-1" to "(~X)−Y₁−1", "2^(-1)-1" to "2^(~1)−1",
            "3EE-2-1" to "3EE~2−1", "E-5" to "E−5", "2E-5" to "2E−5", "X²-3⁻¹-1" to "X²−3⁻¹−1", "{-1,L1-2}" to "{~1,L1−2}", "@AB-1" to "@AB−1",
            "frac(-1,2)-frac(1,-2)" to "frac(~1,2)−frac(1,~2)", "X=-1 and-2<-X" to "X=~1 and~2<~X", "Ans-1->A" to "Ans−1->A", "30°-15'" to "30°−15'",
            "5ℂ-2" to "5ℂ~2", "[[-1,2][3-4,-5]]" to "[[~1,2][3−4,~5]]", "Xmin-Xmax" to "Xmin−Xmax", "sin⁻¹(-.5)" to "sin⁻¹(~.5)"
        ).forEach { (text, shown) ->
            assertEquals(shown, drawn(NegativeSign.entry(text)), text)
            assertEquals(text.length, NegativeSign.entry(text).length, text)
            // A piece of marked text, such as an exponent or what follows a template, is drawn as in the whole.
            val marked = NegativeSign.marked(text)
            text.indices.filterNot { cut -> listOf("->", "EE").any { text.startsWith(it, cut - 1) } }.forEach { cut ->
                assertEquals(shown, drawn(NegativeSign.entry(marked.take(cut)) + NegativeSign.entry(marked.drop(cut))), "$text cut at $cut")
            }
            // Boxes, templates and the parts of a line are found in it as before.
            assertEquals(NegativeSign.marked(PowerNotation.boxed(text)), NegativeSign.marked(PowerNotation.boxed(marked)), text)
        }
        mapOf(
            "-1.5E-5" to "~1.5E~5", "1E-5-2E-3i" to "1E~5−2E~3i", "{-1 2 -3}" to "{~1 2 ~3}", "3-2i" to "3−2i", "1e^(-3.14i)" to "1e^(~3.14i)",
            "X=-2.5" to "X=~2.5", "-30°15'30\"" to "~30°15'30\"", "r²=1E-3" to "r²=1E~3", "E1-E2=-1E-12" to "E1−E2=~1E~12"
        ).forEach { (text, shown) -> assertEquals(shown, drawn(NegativeSign.answer(text)), text) }
        assertEquals("−2+~3", drawn(NegativeSign.drawn(NegativeSign.markedAfterValue("-2+-3"))))
        assertEquals("(~1)/(X−2)", drawn(NegativeSign.drawn(ClassicNotation.text(NegativeSign.marked("frac(-1,X-2)")))))
        // Nothing that is stored or spoken has these signs.
        CalculatorDisplayMemory.replaceCurrentWithSubmittedInput("5--2")
        assertEquals("7", submitEntry())
        assertEquals("5--2", lastEntry().first)
    }

    @Test
    fun aRowThatIsLeftAlsoLeavesItsExponentSoThatClearEmptiesIt() {
        val controller = CalculatorController()
        fun equation() = YEqualsMemory.equation(YEqualsMemory.selectedIndex)
        listOf(
            listOf(CalculatorKey.DOWN, CalculatorKey.UP), listOf(CalculatorKey.WINDOW, CalculatorKey.Y_EQUALS), listOf(CalculatorKey.GRAPH, CalculatorKey.Y_EQUALS)
        ).forEach { away ->
            controller.press(CalculatorKey.Y_EQUALS)
            repeat(10) { controller.press(CalculatorKey.UP) }
            controller.press(CalculatorKey.CLEAR)
            controller.typeKeys("2^X+3")
            away.forEach { controller.press(it) }
            assertEquals("2^(X+3)", equation())
            controller.press(CalculatorKey.CLEAR)
            assertEquals("", equation(), "$away")
        }
        // While the row is still edited, Clear empties the exponent first.
        controller.typeKeys("2^3")
        controller.press(CalculatorKey.CLEAR)
        assertEquals("2^()", equation())
        controller.press(CalculatorKey.CLEAR)
        assertEquals("", equation())
    }

    @Test
    fun theParenthesesOfABoxDoNotCountInAShortField() {
        val controller = CalculatorController()
        controller.press(CalculatorKey.WINDOW)
        controller.typeKeys("n2^3>*2^3>+12345678")
        assertEquals("-2^(3)*2^(3)+1234567", WindowSettingsMemory.value(0))
        assertEquals(EntryNotice.FULL, controller.state.notice)
        val text = WindowSettingsMemory.value(0)
        assertEquals(text, EntryCapacity.clip(text, 16))
    }

    // The matrix grid of F3. Keys and answers as on the simulator (OS unknown).

    @Test
    fun theMatrixShortcutAsksForASizeAndPutsAGridAtTheCursor() {
        assertHomeKeys(
            "M" to "[[|0,0][0,0]]", "M=" to "[[0,0][0,0]]=[[0 0][0 0]]", "M1>2>3>4" to "[[1,2][3,4|]]", "M1>2>3>4>=" to "[[1,2][3,4]]=[[1 2][3 4]]",
            // Up from OK is the last row; Enter takes a number, and Down goes back to OK.
            "muuuuuuuu=>vv=vvvvvv=1" to "[[1|,0,0]]", "muuuuuu=>=vvvvvv=1" to "[[1|]]", "mu=>=v=1" to "[[1|,0,0,0,0,0][0,0,0,0,0,0][0,0,0,0,0,0][0,0,0,0,0,0][0,0,0,0,0,0][0,0,0,0,0,0]]",
            "mc" to "|", "m<c" to "|", "m12dc" to "|",
            "5*M" to "5*[[|0,0][0,0]]", "123<<<M" to "[[|0,0][0,0]]23", "123<<<IM" to "[[|0,0][0,0]]123"
        )
    }

    @Test
    fun theArrowsGoThroughTheCellsOfAGrid() {
        assertHomeKeys(
            "M12>3" to "[[12,3|][0,0]]", "M>>>>>>>>" to "[[0,0][0,0]]|", "M>>>>>>>>>5" to "[[0,0][0,0]]5|", "M>>" to "[[0,|0][0,0]]", "M<" to "|[[0,0][0,0]]",
            "M<>" to "[[|0,0][0,0]]", "M12>34<<<" to "[[12|,34][0,0]]", "M>>>>>>>><" to "[[0,0][0,0|]]",
            "M12>v" to "[[12,0][0,|0]]", "M12v345u" to "[[12|,0][345,0]]", "M1v2v3" to "[[1,0][23|,0]]", "M1^2v3" to "[[1^(2),0][3|,0]]",
            "M1>M7v8vv9" to "[[1,[[7,0][8,0]]][0,9|]]"
        )
    }

    @Test
    fun deleteAndClearStayInACellOrTakeTheWholeGrid() {
        assertHomeKeys(
            "Md" to "[[|,0][0,0]]", "Mdddd" to "[[|,0][0,0]]", "M12<<d" to "[[|2,0][0,0]]", "M12d" to "[[12|,0][0,0]]", "M12c" to "[[|,0][0,0]]", "M12cc" to "|",
            "5+M<d" to "5+|", "M<7" to "7|", "M12<<I3" to "[[3|12,0][0,0]]", "M1+2^3cc" to "|"
        )
    }

    @Test
    fun aCellHoldsAFormulaAndNothingTypedThereLeavesIt() {
        assertHomeKeys(
            "M2^3>>r9>>n5>1/4=" to "[[2^(3),sqrt(9)][-5,1/4]]=[[8 3][-5 0.25]]", "M(1" to "[[(1|),0][0,0]]", "M1+2)" to "[[(1+2)|,0][0,0]]", "M1,2" to "[[(1,2|),0][0,0]]",
            "M1,2=" to "ERROR: SYNTAX", "M1s" to "[[1|,0][0,0]]", "M1]" to "[[1|,0][0,0]]", "Mf1>2>+1" to "[[frac(1,2)+1|,0][0,0]]", "M5>>>6" to "[[5,0][6|,0]]"
        )
    }

    @Test
    fun aGridIsAnOrdinaryMatrixForEverythingAroundIt() {
        assertHomeKeys(
            "M1>2>3>4>q=" to "[[1,2][3,4]]²=[[7 10][15 22]]", "M1>2>3>4>i=" to "[[1,2][3,4]]⁻¹=[[-2 1][1.5 -0.5]]", "M1>2>3>4>^2=" to "[[1,2][3,4]]^(2)=[[7 10][15 22]]",
            "2M1>2>3>4>=" to "2[[1,2][3,4]]=[[2 4][6 8]]", "M1>2>3>4>+M1>1>1>1>=" to "[[1,2][3,4]]+[[1,1][1,1]]=[[2 3][4 5]]"
        )
        CalculatorDisplayMemory.clearCurrent()
        val controller = CalculatorController()
        CalculatorDisplayMemory.appendMenuToken(CalculatorFunction.DETERMINANT.entryText)
        controller.typeKeys("M1>2>3>4>)=")
        assertEquals("det([[1,2][3,4]])" to "-2", lastEntry())
        controller.typeKeys("M1>2>3>4>s")
        CalculatorDisplayMemory.appendMenuToken(CalculatorMatrixName.B.entryText)
        controller.typeKeys("=")
        assertEquals("[[1 2][3 4]]", lastEntry().second)
        assertEquals(matrix(2, 2, "1", "2", "3", "4"), CalculatorMatrixMemory.value(CalculatorMatrixName.B))
        controller.typeKeys("*2=")
        assertEquals("Ans*2" to "[[2 4][6 8]]", lastEntry())
    }

    @Test
    fun anEmptyCellIsAnErrorWithTheCursorInIt() {
        val controller = CalculatorController()
        controller.typeKeys("M1>d>3>4=")
        assertEquals("ERROR: SYNTAX", controller.state.homeError!!.failure.error.title)
        controller.typeKeys("2")
        assertEquals("[[1,][3,4]]" to 4, editedLine(controller))
        controller.typeKeys("2=")
        assertEquals("[[1 2][3 4]]", lastEntry().second)
    }

    @Test
    fun aGridThatDoesNotFitIsRefusedWhole() {
        val controller = CalculatorController()
        val ones = List(80) { "1" }.joinToString("+")
        controller.typeKeys("${ones}muuuuuu=vvvvvv=")
        assertEquals("$ones[[0,0]]", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        CalculatorDisplayMemory.clearCurrent()
        controller.typeKeys("$ones+mu=>=v=")
        assertEquals("$ones+", CalculatorDisplayMemory.current())
        assertEquals(EntryNotice.FULL, controller.state.notice)
    }

    @Test
    fun aTypedMatrixIsAGridAsSoonAsItIsComplete() {
        assertHomeKeys(
            "[[1,2][3,4" to "[[1,2][3,4|", "[[1,2][3,4]]" to "[[1,2][3,4]]|", "[[1,2][3,4]]<9" to "[[1,2][3,49|]]", "[[1,2][3]]<<" to "[[1,2][3|]]", "[[1,2][3]]<<I,4" to "[[1,2][3,4|]]"
        )
    }

    @Test
    fun yEqualsAndTheSolverTakeAGridAndOtherScreensSayWhyNot() {
        val controller = CalculatorController()
        controller.press(CalculatorKey.Y_EQUALS)
        controller.typeKeys("M1v2")
        assertEquals("[[1,0][2|,0]]", editedLine(controller).let { (text, cursor) -> StringBuilder(text).insert(cursor, '|').toString() })
        controller.typeKeys("v")
        assertEquals(1, YEqualsMemory.selectedIndex)
        assertEquals("[[1,0][2,0]]", YEqualsMemory.equation(0))
        controller.press(CalculatorKey.WINDOW)
        val before = editedLine(controller)
        controller.typeKeys("M")
        assertEquals(before, editedLine(controller))
        assertTrue(controller.state.functionMenu != null)
        controller.typeKeys("c")
        // A screen without an entry line continues on Home, as with the other tabs.
        controller.press(CalculatorKey.MODE)
        controller.typeKeys("M")
        assertEquals(CalculatorView.HOME to "[[0,0][0,0]]", controller.state.view to CalculatorDisplayMemory.current())
    }

    @Test
    fun aGridGoesIntoFractionsExponentsTemplatesAndTheSolver() {
        val controller = CalculatorController()
        fun line() = editedLine(controller).let { (text, cursor) -> StringBuilder(text).insert(cursor, '|').toString() }
        // The box of a fraction keeps the grid without parentheses of its own, and opens it again as one.
        controller.typeKeys("fM1v>>2")
        assertEquals("[[1,0][0,2|]]", line())
        controller.typeKeys(">>4>")
        assertEquals("frac([[1,0][0,2]],4)|", line())
        controller.typeKeys("<<")
        assertEquals("[[1,0][0,2|]]", line())
        controller.typeKeys("u")
        assertEquals("[[1,0|][0,2]]", line())
        controller.typeKeys(">>>>>>>>")
        assertEquals("frac([[1,0][0,2]],4)|", line())
        assertHomeKeys(
            "2^M3" to "2^([[3|,0][0,0]])", "Mf1>2>v3" to "[[frac(1,2),0][3|,0]]", "Mf1>2>^2>" to "[[frac(1,2)^(2)|,0][0,0]]",
            "M12f3>4>" to "[[12frac(3,4)|,0][0,0]]"
        )
        CalculatorDisplayMemory.clearCurrent()
        CalculatorDisplayMemory.clearCurrent()
        CalculatorController().run {
            press(CalculatorKey.MATH, CalculatorKey.DIGIT_8)
            typeKeys("XM1v2v")
            assertEquals("[[1,0][2,0]]", state.template!!.fields[1].text)
            assertEquals(2, state.template!!.selectedIndex)
            typeKeys("5>")
            assertEquals("nDeriv([[1,0][2,0]],X,5)", CalculatorDisplayMemory.current())
        }
        // A side of the solver holds less, and Down leaves it from the last row.
        controller.press(CalculatorKey.MATH, CalculatorKey.UP, CalculatorKey.ENTER)
        controller.typeKeys("M7v8v")
        assertEquals("[[7,0][8,0]]", SolverMemory.sides[0].text)
        assertEquals(1, controller.state.solver!!.side)
        controller.typeKeys("mu=>=v=")
        assertEquals("" to EntryNotice.FULL, SolverMemory.sides[1].text to controller.state.notice)
    }

    @Test
    fun gridsAreFoundByTheirBracketsAndDrawnAsNotation() {
        fun shown(text: String) = MatrixNotation.gridAt(text, 0)?.rows?.joinToString("/") { row -> row.joinToString("|") { text.substring(it.start, it.end) } }
        mapOf(
            "[[1,2][3,4]]" to "1|2/3|4", "[[,0][-1,2^(3)]]+1" to "|0/-1|2^(3)", "[[max(1,2),{1,2}]]" to "max(1,2)|{1,2}", "[[[[1,2]],3]]" to "[[1,2]]|3",
            "[[1,2][3]]" to null, "[[1,2],[3,4]]" to null, "[[1,2][3,4" to null, "[[(1][2)]]" to null, "[1]" to null, "[]" to null, "[[]]" to ""
        ).forEach { (text, cells) -> assertEquals(cells, shown(text), text) }
        // A typed one may be larger than those of the shortcut.
        assertEquals(8, MatrixNotation.gridAt("[" + (1..8).joinToString("") { "[$it]" } + "]", 0)!!.rows.size)
        fun first(text: String) = MathDisplayTokens.firstIn(text, powers = true, grids = true)
        assertEquals(MathDisplayToken.Matrix(2, 14, listOf(listOf("1", "2"), listOf("3", "4"))), first("5*[[1,2][3,4]]²"))
        assertEquals(MathDisplayToken.Parentheses(3, 11, "[[1,2]]").let { it.copy(endExclusive = 12) }, first("det([[1,2]])"))
        assertIs<MathDisplayToken.Root>(first("sqrt([[1,2][3,4]])"))
        assertEquals("[[1,2]]", assertIs<MathDisplayToken.Fraction>(first("frac([[1,2]],3)")).numerator)
        assertEquals(null, MathDisplayTokens.firstIn("[[1,2]]", powers = true))
        // The places for a cursor are those that the arrows stop at.
        CalculatorDisplayMemory.replaceCurrentWithSubmittedInput("5[[12,3][4,5]]")
        assertEquals(
            listOf(0, 1, 1, 3, 4, 5, 6, 7, 7, 9, 10, 11, 12, 12, 14),
            (0..14).map { position -> CalculatorDisplayMemory.placeCursor(position); CalculatorDisplayMemory.cursorPosition() }
        )
    }

    @Test
    fun aTypedMatrixOfAnOldHistoryIsEditedAsAGridAndKeepsItsText() {
        assertEquals("[[1 2][3 4]]", submitRaw("[[1,2][3,4]]"))
        restartHome()
        val controller = CalculatorController()
        dispatchSecond(controller, CalculatorKey.ENTER)
        assertEquals("[[1,2][3,4]]" to 12, editedLine(controller))
        controller.typeKeys("<5=")
        assertEquals("[[1,2][3,45]]" to "[[1 2][3 45]]", lastEntry())
        assertEquals("[[1,2][3,4]]", CalculatorDisplayMemory.allSubmitted().first().input)
    }

    @Test
    fun classicHasNoMatrixShortcut() {
        ScreenSettingsMemory.select(MathDisplay.CLASSIC)
        try {
            val controller = CalculatorController()
            controller.typeKeys("m")
            assertEquals(null, controller.state.functionMenu)
            dispatchAlpha(controller, CalculatorKey.WINDOW)
            controller.typeKeys(">")
            assertEquals(FunctionMenuTab.YVAR, controller.state.functionMenu!!.selectedTab)
            controller.typeKeys("<")
            assertEquals(FunctionMenuTab.FUNC, controller.state.functionMenu!!.selectedTab)
            controller.typeKeys("c[[1,2][3,4]]<<,")
            assertEquals("[[1,2][3,4,]", CalculatorDisplayMemory.current())
        } finally {
            ScreenSettingsMemory.select(MathDisplay.MATHPRINT)
        }
    }

    /** The text and cursor of the field that takes the keys. */
    private fun editedLine(controller: CalculatorController): Pair<String, Int> {
        val state = controller.state
        fun ExpressionField.line() = text to cursor
        state.fractionTemplate?.let { return it.field(it.selectedFieldIndex) to it.cursor(it.selectedFieldIndex) }
        state.template?.let { return it.active.line() }
        return when (state.view) {
            CalculatorView.HOME -> CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition()
            CalculatorView.Y_EQUALS -> YEqualsMemory.selectedIndex.let { YEqualsMemory.equation(it) to YEqualsMemory.cursor(it) }
            CalculatorView.WINDOW -> WindowSettingsMemory.selectedIndex.let { WindowSettingsMemory.value(it) to WindowSettingsMemory.cursor(it) }
            CalculatorView.TABLE_SETUP -> TableSettingsMemory.selectedIndex.let { TableSettingsMemory.value(it) to TableSettingsMemory.cursor(it) }
            CalculatorView.LIST_EDITOR -> state.listEditor!!.let { it.entry to if (it.headerEntryLocked) it.entryCursor else it.entry.length }
            CalculatorView.SOLVER -> state.solver!!.activeField!!.line()
            CalculatorView.MATRIX_EDITOR -> state.matrixEditor!!.activeField!!.line()
            CalculatorView.DISTRIBUTION_FORM -> state.distributionForm!!.selectedLine!!.box!!.line()
            else -> error(state.view.name)
        }
    }

    private fun submitRaw(expression: String): String {
        CalculatorDisplayMemory.appendRecalledHistory(expression)
        return submitEntry()
    }

    /** Submits the entry and quits any error, returning the error title or the new result. */
    private fun submitEntry(): String {
        val failure = CalculatorDisplayMemory.submit()
            ?: return CalculatorDisplayMemory.allSubmitted().last().result
        CalculatorDisplayMemory.quitFailedEntry()
        return failure.error.title
    }

    private fun enter(expression: String) {
        expression.forEach { character ->
            when {
                character.isDigit() -> CalculatorDisplayMemory.appendDigit(character)
                character == '-' && (
                    CalculatorDisplayMemory.current().isEmpty() ||
                        CalculatorDisplayMemory.current().last() in "(+*/^-"
                    ) -> CalculatorDisplayMemory.appendSign()
                character in "+-*/^" -> CalculatorDisplayMemory.appendOperator(character)
                character == '.' -> CalculatorDisplayMemory.appendDecimalPoint()
                character == '(' -> CalculatorDisplayMemory.appendOpenParenthesis()
                character == ')' -> CalculatorDisplayMemory.appendCloseParenthesis()
                character == 'X' -> CalculatorDisplayMemory.appendXVariable()
                else -> Unit
            }
        }
    }

    private fun selectNumberDisplay(notation: String, decimals: String) {
        selectMode(ModeRow.NUMBER_DISPLAY, notation)
        selectMode(ModeRow.DECIMAL_DISPLAY, decimals)
    }

    /** Makes the same moves as the MODE screen. */
    private fun selectMode(row: ModeRow, option: String) {
        setField(ModeSettingsMemory, "selectedCategoryIndex", row.ordinal)
        repeat(row.options.size) { ModeSettingsMemory.selectPreviousOption() }
        repeat(row.options.indexOf(option)) { ModeSettingsMemory.selectNextOption() }
    }

    private fun selectRectangularComplexMode() = selectComplexMode("a+bi")

    private fun selectComplexMode(option: String) = selectMode(ModeRow.COMPLEX_FORMAT, option)

    private fun selectFractionModes(type: String, answers: String = "Auto") {
        selectMode(ModeRow.FRACTION_TYPE, type)
        selectMode(ModeRow.ANSWERS, answers)
    }

    private fun selectDegreeMode() = selectMode(ModeRow.ANGLE_UNIT, "Degree")

    private fun alphaKey(variable: CalculatorVariable): CalculatorKey = CalculatorKey.entries.first {
        CalculatorKeyBindings.resolve(it, ModifierLayer.ALPHA) == CalculatorCommand.InsertVariable(variable)
    }

    private fun dispatchSecond(controller: CalculatorController, key: CalculatorKey) {
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(key))
    }

    private fun dispatchAlpha(controller: CalculatorController, key: CalculatorKey) {
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(key))
    }

    @Suppress("UNCHECKED_CAST")
    private fun resetDisplayMemory() {
        field(CalculatorDisplayMemory, "submittedEntries")
            .get(CalculatorDisplayMemory)
            .let { it as MutableList<CalculatorDisplayMemory.SubmittedEntry> }
            .clear()
        setField(CalculatorDisplayMemory, "currentEntry", "")
        setField(CalculatorDisplayMemory, "cursor", 0)
        setField(CalculatorDisplayMemory, "xValue", BigDecimal.ZERO)
        setField(CalculatorDisplayMemory, "firstVisibleSubmittedIndex", 0)
        setField(CalculatorDisplayMemory, "typedAnswer", null)
    }

    @Suppress("UNCHECKED_CAST")
    private fun resetMatrixMemory() {
        (field(CalculatorMatrixMemory, "values").get(CalculatorMatrixMemory) as MutableMap<Any, Any>).clear()
        (field(CalculatorMatrixMemory, "unread").get(CalculatorMatrixMemory) as MutableList<String>).clear()
        setField(CalculatorMatrixMemory, "writable", true)
    }

    private fun reloadMatrices(lines: List<String>? = null) {
        val file = TEST_CONFIG.resolve("mi84_calc_matrices.txt")
        lines?.let { Files.write(file, it, StandardCharsets.UTF_8) }
        resetMatrixMemory()
        invokePrivateNoArg(CalculatorMatrixMemory, "load")
    }

    private fun matrix(rows: Int, columns: Int, vararg cells: String) =
        CalculatorMatrixValue(rows, columns, cells.map(::BigDecimal))

    /** [text] with every `[A]`-`[J]` that is a matrix name, not a bracketed scalar, as its token. */
    private fun named(text: String): String =
        CalculatorMatrixName.entries.fold(text) { result, name -> result.replace("#${name.name}", name.storage) }

    @Suppress("UNCHECKED_CAST")
    private fun resetYEqualsMemory() {
        val equations = field(YEqualsMemory, "equations").get(YEqualsMemory) as MutableList<String>
        val cursors = field(YEqualsMemory, "cursors").get(YEqualsMemory) as MutableList<Int>
        val settings = field(YEqualsMemory, "settings").get(YEqualsMemory) as MutableList<FunctionSettings>
        settings.indices.forEach { settings[it] = FunctionSettings.default(it) }
        equations.indices.forEach { index ->
            equations[index] = ""
            cursors[index] = 0
        }
        setField(YEqualsMemory, "selectedIndex", 0)
    }

    /** FUNCTION, with nothing of the other types stored and their range as it starts. */
    @Suppress("UNCHECKED_CAST")
    private fun resetGraphType() {
        (field(GraphTypeMemory, "values").get(GraphTypeMemory) as MutableMap<String, String>).clear()
        setField(GraphTypeMemory, "type", GraphType.FUNCTION)
        val window = field(WindowSettingsMemory, "values").get(WindowSettingsMemory) as MutableList<String>
        listOf("0", "6.283185307", "0.13089969389957").forEachIndexed { index, value -> listOf(9, 12).forEach { window[it + index] = value } }
        Files.deleteIfExists(GRAPH_TYPES)
        invokePrivateNoArg(ScreenSettingsMemory, "load")
    }

    @Suppress("UNCHECKED_CAST")
    private fun resetVariableMemory() {
        val values = field(CalculatorVariableMemory, "values")
            .get(CalculatorVariableMemory) as MutableMap<CalculatorVariable, CalculatorScalarValue>
        CalculatorVariable.entries.forEach { variable ->
            values[variable] = CalculatorScalarValue(BigDecimal.ZERO)
        }
        val loadedVariables = field(CalculatorVariableMemory, "loadedVariables")
            .get(CalculatorVariableMemory) as MutableSet<CalculatorVariable>
        loadedVariables.clear()
    }

    @Suppress("UNCHECKED_CAST")
    private fun resetModeMemory() {
        val selectedOptions = field(ModeSettingsMemory, "selectedOptions")
            .get(ModeSettingsMemory) as MutableList<Int>
        ModeRow.entries.forEach { selectedOptions[it.ordinal] = it.options.indexOf(field(it, "defaultOption").get(it)) }
        setField(ModeSettingsMemory, "selectedCategoryIndex", 0)
    }

    @Suppress("UNCHECKED_CAST")
    private fun selectFormat(row: Int, option: Int) {
        (field(FormatSettingsMemory, "selectedOptions").get(FormatSettingsMemory) as MutableList<Int>)[row] = option
    }

    @Suppress("UNCHECKED_CAST")
    private fun resetFormatMemory() {
        val selectedOptions = field(FormatSettingsMemory, "selectedOptions")
            .get(FormatSettingsMemory) as MutableList<Int>
        selectedOptions.indices.forEach { selectedOptions[it] = 0 }
        setField(FormatSettingsMemory, "selectedSettingIndex", 0)
    }

    private fun resetStatPlotMemory() {
        repeat(StatPlotSettingsMemory.size()) { index ->
            val plot = StatPlotSettingsMemory.plot(index)
            plot.enabled = false
            plot.type = StatPlotType.SCATTER
            plot.xList = "L1"
            plot.yList = "L2"
            plot.mark = StatPlotMark.OPEN_SQUARE
            plot.dataAxis = StatPlotDataAxis.X
        }
    }

    private fun setField(target: Any, name: String, value: Any?) {
        field(target, name).set(target, value)
    }

    private fun field(target: Any, name: String) =
        target.javaClass.getDeclaredField(name).apply { isAccessible = true }

    private fun invokePrivateNoArg(target: Any, name: String) {
        target.javaClass.getDeclaredMethod(name).apply { isAccessible = true }.invoke(target)
    }

    companion object {
        private val TEST_CONFIG: Path = TestEnvironment.configDir
        private val GRAPH_TYPES: Path = TEST_CONFIG.resolve("mi84_calc_graph_types.txt")
        /** The place of X1T among all equations. */
        private const val FIRST_PAIR = 10
        const val FIRST_POLAR = 22
        /** The color identities of Y1 to Y9 before their looks could be chosen. */
        private val OLD_FUNCTION_COLORS = listOf(
            0xFF55AAFF, 0xFFFF5555, 0xFF55FF55, 0xFFFFAA00, 0xFFAA55FF, 0xFF55FFFF, 0xFFFF55AA, 0xFFFFFF55, 0xFFAAAAAA
        ).map(Long::toInt)
        private const val NEW_RANDOM_STATE = -2152535657050944081L
        private val FIRST_RANDOM_NUMBERS = listOf("0.6524484864", "0.7012121095", "0.387124141")
        private val DEFAULT_WINDOW =
            listOf("-10", "10", "1", "-10", "10", "1", "1", "0.144927536232", "0.144927536232")

    }
}
