package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorVariable
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.SolverMemory

enum class SolverScreen { EQUATION, VALUES }

/** Session state of the Numeric Solver. The equation, bounds and variables have their own stores. */
class SolverState {
    var screen = SolverScreen.EQUATION

    /** The side of the equation being edited: 0 is E1 and 1 is E2. */
    var side = 0

    /** One row each, followed by the row for the bounds. */
    var variables: List<CalculatorVariable> = emptyList()
    var selectedRow = 0

    /** The selected row as text. It is stored only when the row is left or solved. */
    val entry = ExpressionField()

    /** Until a row is edited it shows its stored value, which the first key replaces. */
    var edited = false

    /** The value SOLVE found last, until something is edited. */
    var solved: CalculatorVariable? = null

    /** E1-E2 as shown after the last SOLVE, whether it found a solution or not. */
    var difference: String? = null

    val boundsSelected: Boolean get() = selectedRow == variables.size
    val selectedVariable: CalculatorVariable? get() = variables.getOrNull(selectedRow)

    /** The label of the soft key above GRAPH, or null when GRAPH only opens the graph. */
    val softKey: String?
        get() = when {
            screen == SolverScreen.EQUATION -> "OK"
            selectedVariable != null -> "SOLVE"
            else -> null
        }

    /** The line the keys edit, or null while the row still shows its stored value. */
    val activeField: ExpressionField?
        get() = if (screen == SolverScreen.EQUATION) SolverMemory.sides[side] else entry.takeIf { edited }
}
