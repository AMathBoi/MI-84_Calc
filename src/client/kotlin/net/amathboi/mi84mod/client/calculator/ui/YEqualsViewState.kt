package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.FunctionLineStyle
import net.amathboi.mi84mod.client.calculator.FunctionSettings
import net.amathboi.mi84mod.client.calculator.GraphType

/** Where Left and Right are in a row of Y=. Up and Down keep the column. */
enum class YEqualsColumn { LOOK, EQUALS, EXPRESSION }

/** The column of the selected row and the dialog over it. The equations and their cursors stay in their store. */
class YEqualsViewState {
    var column = YEqualsColumn.EXPRESSION

    /** While present, the dialog for the color and the line takes every key. */
    var dialog: FunctionLookState? = null
}

/** The dialog for the color and line of the function in [slot]. Nothing changes before OK. */
class FunctionLookState(val slot: Int, private val before: FunctionSettings) {
    enum class Row { COLOR, LINE, BUTTONS }

    var chosen = before
        private set
    var row = Row.COLOR
        private set
    var okSelected = true
        private set
    val title = "${GraphType.equations[slot].storage} COLOR/LINE"

    /** Up and Down stop at the ends. */
    fun moveRow(direction: Int) {
        row = Row.entries[(row.ordinal + direction).coerceIn(Row.entries.indices)]
    }

    /** Colors and lines go round. The lines that cannot be drawn have their place among them. */
    fun change(direction: Int) {
        when (row) {
            Row.COLOR -> chosen = chosen.copy(color = FunctionSettings.colors(slot).after(chosen.color, direction))
            Row.LINE -> chosen = chosen.copy(style = FunctionLineStyle.entries.after(chosen.style, direction))
            Row.BUTTONS -> okSelected = direction < 0
        }
    }

    private fun <T> List<T>.after(item: T, direction: Int): T = this[Math.floorMod(indexOf(item) + direction, size)]

    /** What Enter accepts, or null while it only goes on to the next row or back to a line that cannot be drawn. */
    fun accept(): FunctionSettings? {
        when {
            row != Row.BUTTONS -> moveRow(1)
            !okSelected -> return before
            chosen.style.available -> return chosen
            else -> row = Row.LINE
        }
        return null
    }

    val hint: String get() = if (chosen.style.available) "Left/Right: change" else "Not available yet"
}
