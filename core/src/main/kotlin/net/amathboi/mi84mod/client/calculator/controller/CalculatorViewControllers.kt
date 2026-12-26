package net.amathboi.mi84mod.client.calculator.controller

import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorEvaluation
import net.amathboi.mi84mod.client.calculator.CalculatorSymbol
import net.amathboi.mi84mod.client.calculator.FormatSettingsMemory
import net.amathboi.mi84mod.client.calculator.MatrixResultText
import net.amathboi.mi84mod.client.calculator.ModeSettingsMemory
import net.amathboi.mi84mod.client.calculator.TableSettingsMemory
import net.amathboi.mi84mod.client.calculator.WindowSettingsMemory
import net.amathboi.mi84mod.client.calculator.YEqualsMemory
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.entryToken
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.FunctionLookState
import net.amathboi.mi84mod.client.calculator.ui.MatrixResultCell
import net.amathboi.mi84mod.client.calculator.ui.YEqualsColumn
import net.amathboi.mi84mod.client.calculator.ui.YEqualsViewState

/** Input behavior for the Home editor and its history-selection substate. */
object HomeViewController {
    fun handle(command: CalculatorCommand, state: CalculatorUiState) {
        if (command == CalculatorCommand.RecallEntry) {
            recallPreviousEntry(state)
            return
        }
        state.entryRecallPosition = 0

        if (state.historyNavigationPosition > 0) {
            if (moveInMatrixResult(command, state)) return
            when (command) {
                CalculatorCommand.Up -> moveHistoryUp(state)
                CalculatorCommand.Down -> moveHistoryDown(state)
                CalculatorCommand.Enter -> acceptHistorySelection(state)
                // A line that is longer than the screen is read by scrolling it.
                CalculatorCommand.Left -> state.historyScroll = (state.historyScroll - 1).coerceAtLeast(0)
                CalculatorCommand.Right -> if (state.historyScroll < Int.MAX_VALUE) state.historyScroll++
                else -> Unit
            }
            return
        }

        when (command) {
            is CalculatorCommand.Digit ->
                CalculatorDisplayMemory.appendDigit(command.value, state.insertMode)
            is CalculatorCommand.Operator ->
                CalculatorDisplayMemory.appendOperator(command.value, state.insertMode)
            is CalculatorCommand.Function ->
                CalculatorDisplayMemory.appendFunction(command.name, state.insertMode)
            is CalculatorCommand.InsertVariable ->
                CalculatorDisplayMemory.appendVariable(command.variable, state.insertMode)
            CalculatorCommand.Decimal -> CalculatorDisplayMemory.appendDecimalPoint(state.insertMode)
            CalculatorCommand.Negative -> CalculatorDisplayMemory.appendSign(state.insertMode)
            CalculatorCommand.Square -> CalculatorDisplayMemory.squareCurrentOperand(state.insertMode)
            CalculatorCommand.Reciprocal ->
                CalculatorDisplayMemory.reciprocalCurrentOperand(state.insertMode)
            CalculatorCommand.OpenParenthesis ->
                CalculatorDisplayMemory.appendOpenParenthesis(state.insertMode)
            CalculatorCommand.CloseParenthesis ->
                CalculatorDisplayMemory.appendCloseParenthesis(state.insertMode)
            CalculatorCommand.Comma -> CalculatorDisplayMemory.appendComma(state.insertMode)
            CalculatorCommand.Variable -> CalculatorDisplayMemory.appendXVariable(state.insertMode)
            CalculatorCommand.Store -> CalculatorDisplayMemory.appendStoreOperator(state.insertMode)
            CalculatorCommand.Left -> CalculatorDisplayMemory.moveCursorLeft()
            CalculatorCommand.Right -> CalculatorDisplayMemory.moveCursorRight()
            CalculatorCommand.Up -> if (!CalculatorDisplayMemory.moveCursorVertically(-1)) moveHistoryUp(state)
            CalculatorCommand.Down -> if (!CalculatorDisplayMemory.moveCursorVertically(1)) moveHistoryDown(state)
            CalculatorCommand.Delete -> CalculatorDisplayMemory.deleteAtCursor()
            CalculatorCommand.Backspace -> CalculatorDisplayMemory.backspaceAtCursor()
            CalculatorCommand.Clear -> CalculatorDisplayMemory.clearCurrent()
            CalculatorCommand.Enter -> CalculationController.submit(state)
            CalculatorCommand.InsertAns -> CalculatorDisplayMemory.appendAns(state.insertMode)
            CalculatorCommand.InsertImaginaryUnit ->
                CalculatorDisplayMemory.appendImaginaryUnit(state.insertMode)
            CalculatorCommand.InsertPi -> CalculatorDisplayMemory.appendPi(state.insertMode)
            CalculatorCommand.InsertEuler -> CalculatorDisplayMemory.appendEuler(state.insertMode)
            CalculatorCommand.InsertInverseSine ->
                CalculatorDisplayMemory.appendInverseSine(state.insertMode)
            CalculatorCommand.InsertInverseCosine ->
                CalculatorDisplayMemory.appendInverseCosine(state.insertMode)
            CalculatorCommand.InsertInverseTangent ->
                CalculatorDisplayMemory.appendInverseTangent(state.insertMode)
            CalculatorCommand.InsertTenPower ->
                CalculatorDisplayMemory.appendTenPower(state.insertMode)
            CalculatorCommand.InsertEulerPower ->
                CalculatorDisplayMemory.appendEulerPower(state.insertMode)
            CalculatorCommand.InsertSquareRoot ->
                CalculatorDisplayMemory.appendSquareRoot(state.insertMode)
            CalculatorCommand.InsertScientificExponent ->
                CalculatorDisplayMemory.appendScientificExponent(state.insertMode)
            CalculatorCommand.InsertSecondsMark, CalculatorCommand.InsertLeftBracket, CalculatorCommand.InsertRightBracket ->
                command.entryToken?.let { CalculatorDisplayMemory.appendMenuToken(it.entryText, state.insertMode) }
            else -> Unit
        }
    }

    private fun recallPreviousEntry(state: CalculatorUiState) {
        state.historyNavigationPosition = 0
        val nextPosition = state.entryRecallPosition + 1
        val recalled = CalculatorDisplayMemory.submittedInputFromNewest(nextPosition) ?: return
        CalculatorDisplayMemory.replaceCurrentWithSubmittedInput(recalled)
        state.entryRecallPosition = nextPosition
    }

    private fun moveHistoryUp(state: CalculatorUiState) {
        val nextPosition = state.historyNavigationPosition + 1
        if (CalculatorDisplayMemory.historyLineFromNewest(nextPosition) != null) {
            state.historyNavigationPosition = nextPosition
            state.matrixResultCell = MatrixResultCell(1, 1)
        }
    }

    private fun moveHistoryDown(state: CalculatorUiState) {
        state.historyNavigationPosition = (state.historyNavigationPosition - 1).coerceAtLeast(0)
        state.matrixResultCell = MatrixResultCell(1, 1)
    }

    /**
     * The arrows go through the elements of a selected matrix answer, so that one larger than the screen can
     * be read. False where there is no element left that way; Up and Down then leave the answer.
     */
    private fun moveInMatrixResult(command: CalculatorCommand, state: CalculatorUiState): Boolean {
        val line = CalculatorDisplayMemory.historyLineFromNewest(state.historyNavigationPosition) ?: return false
        if (!CalculatorDisplayMemory.isMatrixResult(line)) return false
        val rows = MatrixResultText.rows(line.text)
        val (row, column) = state.matrixResultCell
        val next = when (command) {
            CalculatorCommand.Up -> MatrixResultCell(row - 1, column)
            CalculatorCommand.Down -> MatrixResultCell(row + 1, column)
            CalculatorCommand.Left -> MatrixResultCell(row, column - 1)
            CalculatorCommand.Right -> MatrixResultCell(row, column + 1)
            else -> return false
        }
        if (next.row !in 1..rows.size || next.column !in 1..rows[0].size) return false
        state.matrixResultCell = next
        return true
    }

    private fun acceptHistorySelection(state: CalculatorUiState) {
        val selected = CalculatorDisplayMemory.historyLineFromNewest(state.historyNavigationPosition)
        state.historyNavigationPosition = 0
        if (selected == null || CalculatorDisplayMemory.isErrorResult(selected) ||
            CalculatorDisplayMemory.isMatrixResult(selected) || CalculatorDisplayMemory.isDone(selected)
        ) {
            return
        }
        CalculatorDisplayMemory.appendRecalledHistory(
            CalculatorDisplayMemory.editableTextForHistoryLine(selected)
        )
    }
}

object YEqualsViewController {
    /**
     * Takes the keys of the `=` and of the color and line before it. Every other key goes back to the start of the
     * equation first and returns false, because it types there or leaves the screen.
     */
    fun handleColumn(command: CalculatorCommand, view: YEqualsViewState): Boolean {
        val index = YEqualsMemory.selectedIndex
        when (command) {
            CalculatorCommand.Left -> when (view.column) {
                YEqualsColumn.EXPRESSION ->
                    if (YEqualsMemory.cursor(index) > 0) return false else view.column = YEqualsColumn.EQUALS
                // A pair has one look, in its first row.
                YEqualsColumn.EQUALS, YEqualsColumn.LOOK -> if (YEqualsMemory.curve(index) == index) view.column = YEqualsColumn.LOOK
            }
            CalculatorCommand.Right -> when (view.column) {
                YEqualsColumn.LOOK -> view.column = YEqualsColumn.EQUALS
                YEqualsColumn.EQUALS -> moveToStart(view)
                YEqualsColumn.EXPRESSION -> return false
            }
            CalculatorCommand.Up, CalculatorCommand.Down -> {
                if (view.column != YEqualsColumn.LOOK) return false
                val rows = YEqualsMemory.rowsOf(index).count()
                YEqualsMemory.select(if (command == CalculatorCommand.Up) index - rows else minOf(index + rows, YEqualsMemory.curve(YEqualsMemory.rows.last)))
            }
            CalculatorCommand.Enter -> when (view.column) {
                YEqualsColumn.LOOK -> view.dialog = FunctionLookState(index, YEqualsMemory.settings(index))
                YEqualsColumn.EQUALS -> if (YEqualsMemory.rowsOf(YEqualsMemory.curve(index)).all { YEqualsMemory.equation(it).isNotEmpty() }) {
                    YEqualsMemory.setSettings(index, YEqualsMemory.settings(index).let { it.copy(on = !it.on) })
                }
                YEqualsColumn.EXPRESSION -> return false
            }
            CalculatorCommand.Clear, CalculatorCommand.Delete, CalculatorCommand.Backspace ->
                return view.column != YEqualsColumn.EXPRESSION
            else -> {
                if (view.column != YEqualsColumn.EXPRESSION) moveToStart(view)
                return false
            }
        }
        return true
    }

    private fun moveToStart(view: YEqualsViewState) {
        view.column = YEqualsColumn.EXPRESSION
        YEqualsMemory.placeCursor(YEqualsMemory.selectedIndex, 0)
    }

    /** False after closing the dialog for a command that opens something else. */
    fun handleDialog(command: CalculatorCommand, view: YEqualsViewState, dialog: FunctionLookState): Boolean {
        when (command) {
            CalculatorCommand.Left -> dialog.change(-1)
            CalculatorCommand.Right -> dialog.change(1)
            CalculatorCommand.Up -> dialog.moveRow(-1)
            CalculatorCommand.Down -> dialog.moveRow(1)
            CalculatorCommand.Enter -> dialog.accept()?.let {
                YEqualsMemory.setSettings(dialog.slot, it)
                view.dialog = null
            }
            CalculatorCommand.Clear -> view.dialog = null
            CalculatorCommand.BeginTrace,
            CalculatorCommand.QuitToHome,
            CalculatorCommand.OpenCatalog,
            CalculatorCommand.OpenRecall,
            is CalculatorCommand.OpenView,
            is CalculatorCommand.OpenFunctionMenu,
            is CalculatorCommand.OpenCompactMenu -> {
                view.dialog = null
                return false
            }
            else -> Unit
        }
        return true
    }

    fun handle(command: CalculatorCommand, state: CalculatorUiState) {
        when (command) {
            is CalculatorCommand.Digit ->
                YEqualsMemory.appendDigit(command.value, state.insertMode)
            is CalculatorCommand.Operator ->
                YEqualsMemory.append(command.value.toString(), state.insertMode)
            is CalculatorCommand.Function ->
                YEqualsMemory.append("${command.name}(", state.insertMode)
            is CalculatorCommand.InsertVariable ->
                YEqualsMemory.append(command.variable.symbol.toString(), state.insertMode)
            CalculatorCommand.Decimal -> YEqualsMemory.append(".", state.insertMode)
            CalculatorCommand.Variable -> YEqualsMemory.append("X", state.insertMode)
            CalculatorCommand.Square -> YEqualsMemory.append(CalculatorSymbol.SQUARED.storage, state.insertMode)
            CalculatorCommand.Reciprocal -> YEqualsMemory.append(CalculatorSymbol.RECIPROCAL.storage, state.insertMode)
            CalculatorCommand.OpenParenthesis -> YEqualsMemory.append("(", state.insertMode)
            CalculatorCommand.CloseParenthesis -> YEqualsMemory.append(")", state.insertMode)
            CalculatorCommand.Comma -> YEqualsMemory.append(",", state.insertMode)
            CalculatorCommand.Negative -> YEqualsMemory.appendSign(state.insertMode)
            CalculatorCommand.Left -> YEqualsMemory.moveCursorLeft()
            CalculatorCommand.Right -> YEqualsMemory.moveCursorRight()
            CalculatorCommand.Up -> if (!YEqualsMemory.moveCursorVertically(-1)) YEqualsMemory.selectPrevious()
            CalculatorCommand.Down -> if (!YEqualsMemory.moveCursorVertically(1)) YEqualsMemory.selectNext()
            CalculatorCommand.Enter -> YEqualsMemory.selectNext()
            CalculatorCommand.Delete -> YEqualsMemory.deleteAtCursor()
            CalculatorCommand.Backspace -> YEqualsMemory.backspaceAtCursor()
            CalculatorCommand.Clear -> YEqualsMemory.clearSelected()
            else -> command.entryToken?.entryText?.let { YEqualsMemory.append(it, state.insertMode) }
        }
    }
}

object WindowViewController {
    fun handle(command: CalculatorCommand, state: CalculatorUiState) {
        when (command) {
            is CalculatorCommand.Digit ->
                WindowSettingsMemory.appendDigit(command.value, state.insertMode)
            is CalculatorCommand.Operator ->
                WindowSettingsMemory.append(command.value.toString(), state.insertMode)
            is CalculatorCommand.Function ->
                WindowSettingsMemory.append("${command.name}(", state.insertMode)
            is CalculatorCommand.InsertVariable ->
                WindowSettingsMemory.append(command.variable.symbol.toString(), state.insertMode)
            CalculatorCommand.Square -> WindowSettingsMemory.append(CalculatorSymbol.SQUARED.storage, state.insertMode)
            CalculatorCommand.Reciprocal -> WindowSettingsMemory.append(CalculatorSymbol.RECIPROCAL.storage, state.insertMode)
            CalculatorCommand.Variable -> WindowSettingsMemory.append("X", state.insertMode)
            CalculatorCommand.Decimal -> WindowSettingsMemory.append(".", state.insertMode)
            CalculatorCommand.OpenParenthesis -> WindowSettingsMemory.append("(", state.insertMode)
            CalculatorCommand.CloseParenthesis -> WindowSettingsMemory.append(")", state.insertMode)
            CalculatorCommand.Comma -> WindowSettingsMemory.append(",", state.insertMode)
            CalculatorCommand.Negative -> WindowSettingsMemory.appendSign(state.insertMode)
            CalculatorCommand.Left -> WindowSettingsMemory.moveCursorLeft()
            CalculatorCommand.Right -> WindowSettingsMemory.moveCursorRight()
            CalculatorCommand.Up -> WindowSettingsMemory.selectPrevious()
            CalculatorCommand.Down, CalculatorCommand.Enter -> WindowSettingsMemory.selectNext()
            CalculatorCommand.Delete -> WindowSettingsMemory.deleteAtCursor()
            CalculatorCommand.Backspace -> WindowSettingsMemory.backspaceAtCursor()
            CalculatorCommand.Clear -> WindowSettingsMemory.clearSelected()
            else ->
                command.entryToken?.entryText?.let { WindowSettingsMemory.append(it, state.insertMode) }
        }
    }
}

object ModeViewController {
    fun handle(command: CalculatorCommand) {
        when (command) {
            CalculatorCommand.Left -> ModeSettingsMemory.selectPreviousOption()
            CalculatorCommand.Right -> ModeSettingsMemory.selectNextOption()
            CalculatorCommand.Up -> ModeSettingsMemory.selectPreviousCategory()
            CalculatorCommand.Down, CalculatorCommand.Enter -> ModeSettingsMemory.selectNextCategory()
            else -> Unit
        }
    }
}

object FormatViewController {
    fun handle(command: CalculatorCommand) {
        when (command) {
            CalculatorCommand.Left -> FormatSettingsMemory.selectPreviousOption()
            CalculatorCommand.Right -> FormatSettingsMemory.selectNextOption()
            CalculatorCommand.Up -> FormatSettingsMemory.selectPreviousSetting()
            CalculatorCommand.Down, CalculatorCommand.Enter ->
                FormatSettingsMemory.selectNextSetting()
            else -> Unit
        }
    }
}

object TableSetupViewController {
    /** Returns why a value cannot be left, which the row then keeps. */
    fun handle(command: CalculatorCommand, state: CalculatorUiState): CalculatorEvaluation.Failure? {
        when (command) {
            is CalculatorCommand.Digit ->
                TableSettingsMemory.appendDigit(command.value, state.insertMode)
            is CalculatorCommand.Operator ->
                TableSettingsMemory.append(command.value.toString(), state.insertMode)
            is CalculatorCommand.Function ->
                TableSettingsMemory.append("${command.name}(", state.insertMode)
            is CalculatorCommand.InsertVariable ->
                TableSettingsMemory.append(command.variable.symbol.toString(), state.insertMode)
            CalculatorCommand.Decimal -> TableSettingsMemory.append(".", state.insertMode)
            CalculatorCommand.Variable -> TableSettingsMemory.append("X", state.insertMode)
            CalculatorCommand.Square -> TableSettingsMemory.append(CalculatorSymbol.SQUARED.storage, state.insertMode)
            CalculatorCommand.Reciprocal -> TableSettingsMemory.append(CalculatorSymbol.RECIPROCAL.storage, state.insertMode)
            CalculatorCommand.OpenParenthesis -> TableSettingsMemory.append("(", state.insertMode)
            CalculatorCommand.CloseParenthesis -> TableSettingsMemory.append(")", state.insertMode)
            CalculatorCommand.Comma -> TableSettingsMemory.append(",", state.insertMode)
            CalculatorCommand.Negative -> TableSettingsMemory.appendSign(state.insertMode)
            CalculatorCommand.Left -> TableSettingsMemory.moveLeft()
            CalculatorCommand.Right -> TableSettingsMemory.moveRight()
            CalculatorCommand.Up, CalculatorCommand.Down, CalculatorCommand.Enter -> {
                TableSettingsMemory.finishRow()?.let { return it }
                if (command == CalculatorCommand.Up) TableSettingsMemory.selectPrevious() else TableSettingsMemory.selectNext()
            }
            CalculatorCommand.Delete -> TableSettingsMemory.deleteAtCursor()
            CalculatorCommand.Backspace -> TableSettingsMemory.backspaceAtCursor()
            CalculatorCommand.Clear -> TableSettingsMemory.clearSelected()
            else -> command.entryToken?.entryText?.let {
                TableSettingsMemory.append(it, state.insertMode)
            }
        }
        return null
    }
}

/** Entry-key text for the real-only table and list cells, which ignore the imaginary-unit key. */
internal fun realEntryText(command: CalculatorCommand): String? =
    command.entryToken?.takeUnless { it == CalculatorSymbol.IMAGINARY_UNIT }?.entryText
