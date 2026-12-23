package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorErrorLocation
import net.amathboi.mi84mod.client.calculator.CalculatorEvaluation

enum class HomeErrorOption(val hotkey: String) {
    QUIT("1"),
    GOTO("2")
}

/**
 * The error screen over an unfinished Home entry, or over the solver or matrix editor when that is its [view]. It is
 * session state and is never saved.
 */
class HomeErrorState(val failure: CalculatorEvaluation.Failure, val view: CalculatorView = CalculatorView.HOME) {
    var selected = HomeErrorOption.QUIT
        private set

    val title: String get() = failure.error.title

    /** What to check, followed by where to look whenever Goto cannot show the exact place. */
    val explanation: List<String> = listOfNotNull(
        failure.error.explanation,
        when (val location = failure.location) {
            is CalculatorErrorLocation.Entry -> null
            is CalculatorErrorLocation.SolverEquation -> "The error is in E${location.side + 1}."
            is CalculatorErrorLocation.WindowField -> "Check ${location.field.display} in WINDOW."
            is CalculatorErrorLocation.StatPlot -> "Check the lists of Plot${location.index + 1} in STAT PLOT."
            is CalculatorErrorLocation.YEquation -> "The error is in ${location.function.storage}."
            CalculatorErrorLocation.Unknown -> "The exact position is not known."
        }
    )

    /** With two options, wrapping makes Up and Down equivalent. */
    fun selectOther() {
        selected = HomeErrorOption.entries.first { it != selected }
    }

    fun label(option: HomeErrorOption): String = when {
        option == HomeErrorOption.QUIT -> "Quit"
        failure.location == CalculatorErrorLocation.Unknown -> "Goto entry"
        else -> "Goto"
    }
}
