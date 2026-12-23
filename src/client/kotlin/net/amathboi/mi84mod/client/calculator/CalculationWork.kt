package net.amathboi.mi84mod.client.calculator

/**
 * The work one evaluation may do, counted in values and graph names read. Nested calls, list elements and Y
 * functions share it, so repeating an expression inside another cannot start a new allowance.
 * Any thread may [stop] it; the evaluation then ends as BREAK at the next value it reads.
 */
class CalculationWork(private val limit: Int) {
    @Volatile
    private var stopped = false
    private var used = 0

    fun stop() {
        stopped = true
    }

    /** Counts [amount] values at once, for a matrix row that is worked through as one. */
    fun step(amount: Int = 1) {
        if (stopped) fail(CalculatorError.BREAK)
        if (amount > limit - used) fail(CalculatorError.WORK_LIMIT)
        used += amount
    }

    companion object {
        /** A Home entry, which can be stopped while it runs. */
        const val HOME_STEPS = 50_000_000

        /** One graph or table value. A screen needs hundreds of them, all away from the game thread. */
        const val SAMPLE_STEPS = 100_000

        /** A window field or a cell, which the game thread calculates itself. */
        const val FIELD_STEPS = 10_000

        /** Characters that graph names in one expression may stand for, which are all kept in memory. */
        const val EXPANSION_LENGTH = 100_000

        /** Up to this length an expression without repetition is answered at once, like any other. */
        const val QUICK_LENGTH = 2_000
    }
}
