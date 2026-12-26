package net.amathboi.mi84mod.client.calculator.controller

import net.amathboi.mi84mod.client.calculator.CalculatorDisplayMemory
import net.amathboi.mi84mod.client.calculator.HomeCalculation
import net.amathboi.mi84mod.client.calculator.HomeOutcome
import net.amathboi.mi84mod.client.calculator.RunningCalculation
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiState
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState

/** Submitting a Home entry, and the time until any answer that has to be waited for. */
internal object CalculationController {
    fun submit(state: CalculatorUiState) {
        CalculatorDisplayMemory.repeatLastEntry()
        val calculation = CalculatorDisplayMemory.calculation() ?: return
        start(state, calculation) { outcome ->
            // Another entry makes the outcome obsolete.
            if (calculation.entry == CalculatorDisplayMemory.current()) {
                state.homeError = CalculatorDisplayMemory.finish(outcome)?.let(::HomeErrorState)
                StatisticsController.showResults(state, outcome)
                DrawingController.apply(state, outcome)
            }
        }
    }

    /** An ordinary [calculation] is answered at once; one that may take long is left to another thread. */
    fun start(state: CalculatorUiState, calculation: HomeCalculation, finish: (HomeOutcome) -> Unit) {
        if (calculation.mayTakeLong) state.calculation = RunningCalculation.start(calculation::run, finish)
        else finish(calculation.run())
    }

    /** Applies a finished outcome, unless [abandon] dropped it. */
    fun poll(state: CalculatorUiState) {
        val running = state.calculation?.takeIf(RunningCalculation::done) ?: return
        state.calculation = null
        running.finish()
    }

    /** ON and Clear break as on TI, Quit returns to the entry, and every other key waits. */
    fun handle(command: CalculatorCommand, state: CalculatorUiState) {
        when (command) {
            CalculatorCommand.Clear, CalculatorCommand.Unsupported(CalculatorKey.ON) -> state.calculation?.stop()
            CalculatorCommand.QuitToHome -> abandon(state)
            else -> Unit
        }
    }

    /** Drops the calculation without a trace: nothing is stored and the entry stays as it was typed. */
    fun abandon(state: CalculatorUiState) {
        state.calculation?.stop()
        state.calculation = null
    }
}
