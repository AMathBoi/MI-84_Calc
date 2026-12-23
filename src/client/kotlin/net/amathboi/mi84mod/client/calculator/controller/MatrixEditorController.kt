package net.amathboi.mi84mod.client.calculator.controller

import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.CalculatorError
import net.amathboi.mi84mod.client.calculator.CalculatorErrorLocation
import net.amathboi.mi84mod.client.calculator.CalculatorEvaluation
import net.amathboi.mi84mod.client.calculator.CalculatorMatrixMemory
import net.amathboi.mi84mod.client.calculator.CalculatorMatrixName
import net.amathboi.mi84mod.client.calculator.CalculatorMatrixValue
import net.amathboi.mi84mod.client.calculator.CalculatorRecall
import net.amathboi.mi84mod.client.calculator.CalculatorScalarValue
import net.amathboi.mi84mod.client.calculator.CalculatorSymbol
import net.amathboi.mi84mod.client.calculator.CalculatorVariable
import net.amathboi.mi84mod.client.calculator.EntryCapacity
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.LocatedFailure
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.entryToken
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState
import net.amathboi.mi84mod.client.calculator.ui.MatrixEditorPart
import net.amathboi.mi84mod.client.calculator.ui.MatrixEditorState

/** MATRIX EDIT: the two dimensions and the cells. [CalculatorController] owns view changes. */
internal object MatrixEditorController {
    /** Digits of [CalculatorMatrixValue.MAXIMUM_DIMENSION]; the reference takes no third one either. */
    private const val DIMENSION_DIGITS = 2

    /** An undefined matrix becomes 1×1 with a zero, as on the reference calculator. */
    fun open(state: CalculatorUiState, name: CalculatorMatrixName) {
        if (CalculatorMatrixMemory.value(name) == null) CalculatorMatrixMemory.set(name, CalculatorMatrixValue.SMALLEST)
        state.matrixEditor = MatrixEditorState(name).also { select(it, MatrixEditorPart.ROWS) }
    }

    /** Text that was not stored is dropped when the editor is left, and the stored value counts again. */
    fun leave(state: CalculatorUiState) {
        state.matrixEditor?.let(::show)
    }

    fun handle(command: CalculatorCommand, state: CalculatorUiState) {
        val editor = state.matrixEditor ?: return
        when (command) {
            CalculatorCommand.Up -> if (storeOrReport(state, editor)) moveUp(editor)
            CalculatorCommand.Down -> if (storeOrReport(state, editor)) moveDown(editor)
            CalculatorCommand.Enter -> enter(state, editor)
            CalculatorCommand.Left -> if (editor.edited) editor.entry.moveLeft() else moveLeft(editor)
            CalculatorCommand.Right -> if (editor.edited) editor.entry.moveRight() else moveRight(editor)
            CalculatorCommand.Delete -> correct(editor, ExpressionField::delete)
            CalculatorCommand.Backspace -> correct(editor, ExpressionField::backspace)
            // A second Clear takes the stored value back.
            CalculatorCommand.Clear -> if (editor.edited && editor.entry.text.isEmpty()) show(editor) else type(editor, ExpressionField::clearBox)
            else -> if (editor.part == MatrixEditorPart.CELL) enterCellText(editor, command, state.insertMode)
            else if (command is CalculatorCommand.Digit) appendDimensionDigit(editor, command.value, state.insertMode)
        }
    }

    /** Puts [text] into the selected cell. A dimension takes digits only. */
    fun append(editor: MatrixEditorState, text: String, insertMode: Boolean) {
        if (editor.part == MatrixEditorPart.CELL) type(editor) { it.append(text, insertMode) }
    }

    fun replaceTemplate(editor: MatrixEditorState, start: Int, original: String, replacement: String): Boolean =
        editor.activeField?.replaceTemplate(start, original, replacement) ?: false

    fun goTo(state: CalculatorUiState, location: CalculatorErrorLocation) {
        val entry = state.matrixEditor?.entry ?: return
        entry.placeCursor((location as? CalculatorErrorLocation.Entry)?.position ?: entry.text.length)
    }

    private fun enterCellText(editor: MatrixEditorState, command: CalculatorCommand, insertMode: Boolean) {
        when (command) {
            is CalculatorCommand.Digit -> type(editor) { it.appendDigit(command.value, insertMode) }
            CalculatorCommand.Negative -> type(editor) { it.appendSign(insertMode) }
            else -> entryText(command)?.let { append(editor, it, insertMode) }
        }
    }

    private fun appendDimensionDigit(editor: MatrixEditorState, digit: Char, insertMode: Boolean) = type(editor) { entry ->
        val before = entry.text
        val cursor = entry.cursor
        entry.appendDigit(digit, insertMode)
        if (entry.text.length > DIMENSION_DIGITS) {
            entry.replace(before, cursor)
            EntryCapacity.refuse()
        }
    }

    private fun entryText(command: CalculatorCommand): String? = when (command) {
        is CalculatorCommand.Operator -> command.value.toString()
        is CalculatorCommand.Function -> "${command.name}("
        is CalculatorCommand.InsertVariable -> command.variable.storage
        CalculatorCommand.Decimal -> "."
        CalculatorCommand.Variable -> CalculatorVariable.X.storage
        CalculatorCommand.Square -> CalculatorSymbol.SQUARED.storage
        CalculatorCommand.Reciprocal -> CalculatorSymbol.RECIPROCAL.storage
        CalculatorCommand.OpenParenthesis -> "("
        CalculatorCommand.CloseParenthesis -> ")"
        CalculatorCommand.Comma -> ","
        else -> command.entryToken?.entryText
    }

    /** Typing replaces a stored value that is only shown. */
    private fun type(editor: MatrixEditorState, change: (ExpressionField) -> Unit) {
        if (editor.edited) change(editor.entry)
        else if (editor.entry.typeOver(change)) editor.edited = true
    }

    /** Deleting keeps it, to correct it in place. */
    private fun correct(editor: MatrixEditorState, change: (ExpressionField) -> Unit) {
        editor.edited = true
        change(editor.entry)
    }

    /** Opens a stored cell for correction, or stores what was typed and goes on to the next place. */
    private fun enter(state: CalculatorUiState, editor: MatrixEditorState) {
        if (editor.part == MatrixEditorPart.CELL && !editor.edited) {
            editor.edited = true
            editor.entry.placeCursor(editor.entry.text.length)
            return
        }
        if (!storeOrReport(state, editor)) return
        val matrix = editor.matrix
        when {
            editor.part == MatrixEditorPart.ROWS -> select(editor, MatrixEditorPart.COLUMNS)
            editor.part == MatrixEditorPart.COLUMNS -> selectCell(editor, 1, 1)
            editor.column < matrix.columns -> selectCell(editor, editor.row, editor.column + 1)
            else -> selectCell(editor, editor.row % matrix.rows + 1, 1)
        }
    }

    private fun moveUp(editor: MatrixEditorState) = when {
        editor.part == MatrixEditorPart.CELL && editor.row > 1 -> selectCell(editor, editor.row - 1, editor.column)
        editor.part == MatrixEditorPart.CELL -> select(editor, MatrixEditorPart.COLUMNS)
        else -> select(editor, MatrixEditorPart.ROWS)
    }

    private fun moveDown(editor: MatrixEditorState) = when (editor.part) {
        MatrixEditorPart.ROWS -> select(editor, MatrixEditorPart.COLUMNS)
        MatrixEditorPart.COLUMNS -> selectCell(editor, 1, 1)
        MatrixEditorPart.CELL -> selectCell(editor, editor.row + 1, editor.column)
    }

    private fun moveLeft(editor: MatrixEditorState) = when (editor.part) {
        MatrixEditorPart.CELL -> selectCell(editor, editor.row, editor.column - 1)
        else -> select(editor, MatrixEditorPart.ROWS)
    }

    private fun moveRight(editor: MatrixEditorState) = when (editor.part) {
        MatrixEditorPart.CELL -> selectCell(editor, editor.row, editor.column + 1)
        else -> select(editor, MatrixEditorPart.COLUMNS)
    }

    private fun selectCell(editor: MatrixEditorState, row: Int, column: Int) {
        val matrix = editor.matrix
        editor.row = row.coerceIn(1, matrix.rows)
        editor.column = column.coerceIn(1, matrix.columns)
        select(editor, MatrixEditorPart.CELL)
    }

    private fun select(editor: MatrixEditorState, part: MatrixEditorPart) {
        editor.part = part
        show(editor)
    }

    private fun show(editor: MatrixEditorState) {
        editor.edited = false
        editor.entry.replace(storedText(editor))
    }

    /** The stored value behind the selection, with every digit of a cell that can be edited. */
    private fun storedText(editor: MatrixEditorState): String {
        val matrix = editor.matrix
        return when (editor.part) {
            MatrixEditorPart.ROWS -> matrix.rows.toString()
            MatrixEditorPart.COLUMNS -> matrix.columns.toString()
            MatrixEditorPart.CELL -> CalculatorRecall.shownText(CalculatorScalarValue(matrix[editor.row, editor.column]))
        }
    }

    private fun storeOrReport(state: CalculatorUiState, editor: MatrixEditorState): Boolean {
        val failure = store(editor) ?: return true
        state.homeError = HomeErrorState(failure, CalculatorView.MATRIX_EDITOR)
        return false
    }

    /** Stores what was typed, or says why not and changes nothing. A blank or unchanged entry keeps every digit. */
    private fun store(editor: MatrixEditorState): CalculatorEvaluation.Failure? {
        val text = editor.entry.text
        if (!editor.edited || text.isEmpty() || text == storedText(editor)) return null
        val matrix = editor.matrix
        val changed = if (editor.part == MatrixEditorPart.CELL) {
            val value = try {
                CalculatorDisplayMemory.storeEntry(text) {
                    (it as? CalculatorScalarValue)?.realOrNull() ?: throw LocatedFailure(
                        CalculatorEvaluation.Failure(CalculatorError.DATA_TYPE, CalculatorErrorLocation.Entry(0))
                    )
                }
            } catch (located: LocatedFailure) {
                return located.failure
            }
            matrix.with(editor.row, editor.column, value)
        } else {
            val typed = text.toIntOrNull() ?: 0
            val rows = if (editor.part == MatrixEditorPart.ROWS) typed else matrix.rows
            val columns = if (editor.part == MatrixEditorPart.COLUMNS) typed else matrix.columns
            CalculatorMatrixValue.sizeError(rows, columns)?.let { return failureAtEnd(it, text) }
            matrix.resized(rows, columns)
        }
        CalculatorMatrixMemory.set(editor.name, changed)
        return null
    }

    private fun failureAtEnd(error: CalculatorError, text: String) =
        CalculatorEvaluation.Failure(error, CalculatorErrorLocation.Entry(text.length))
}
