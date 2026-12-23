package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorMatrixMemory
import net.amathboi.mi84mod.client.calculator.CalculatorMatrixName
import net.amathboi.mi84mod.client.calculator.CalculatorMatrixValue
import net.amathboi.mi84mod.client.calculator.ExpressionField

enum class MatrixEditorPart { ROWS, COLUMNS, CELL }

/** Session state of MATRIX EDIT. The matrix itself stays in [CalculatorMatrixMemory]. */
class MatrixEditorState(val name: CalculatorMatrixName) {
    var part = MatrixEditorPart.ROWS

    /** The selected cell, counted from 1. It is kept while a dimension is selected. */
    var row = 1
    var column = 1

    /** What is typed for the selected dimension or cell. It is stored when that is left with Enter, Up or Down. */
    val entry = ExpressionField()

    /** Until something is typed, [entry] shows the stored value, which the first key replaces. */
    var edited = false

    val matrix: CalculatorMatrixValue get() = CalculatorMatrixMemory.value(name) ?: CalculatorMatrixValue.SMALLEST

    /** The line the keys edit, or null while the stored value is shown. */
    val activeField: ExpressionField? get() = entry.takeIf { edited }
}

/** The element of a selected matrix answer in Home history that is marked. The screen scrolls to it. */
data class MatrixResultCell(val row: Int, val column: Int)
