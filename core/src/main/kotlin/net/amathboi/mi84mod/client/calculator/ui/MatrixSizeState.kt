package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.MatrixNotation

/** The size that F3 MTRX asks for. The session keeps the last one; the cursor starts on OK each time. */
class MatrixSizeState {
    var rows = 2
        private set
    var columns = 2
        private set

    /** Whether the cursor is in the list of columns, and at which number. Past the last number it is on OK. */
    var inColumns = false
        private set
    var number = OK
        private set
    val onOk: Boolean get() = number == OK

    fun open() {
        inColumns = false
        number = OK
    }

    fun move(direction: Int) {
        if (onOk) inColumns = false
        number = (number + direction).coerceIn(1, OK)
    }

    /** To the list beside this one. False where the menu goes on to the next tab. */
    fun moveSideways(direction: Int): Boolean {
        if (onOk || inColumns == (direction > 0)) return false
        inColumns = !inColumns
        return true
    }

    /** Takes the number at the cursor. False on OK, which puts the grid in. */
    fun choose(): Boolean {
        if (onOk) return false
        if (inColumns) columns = number else rows = number
        return true
    }

    companion object {
        const val OK = MatrixNotation.LARGEST + 1
    }
}
