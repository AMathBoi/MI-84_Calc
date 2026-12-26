package net.amathboi.mi84mod.client.calculator

import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.Future

/** Threads for calculations that may take long. They work on snapshots and never touch a store. */
internal object CalculationThreads {
    private val threads = Executors.newCachedThreadPool { task ->
        Thread(task, "MI-84 calculation").apply {
            isDaemon = true
            priority = Thread.MIN_PRIORITY
        }
    }

    fun <T> start(task: () -> T): Future<T> = threads.submit(Callable(task))
}

/**
 * A calculation on its own thread. It changes nothing itself: the thread that owns the stores calls
 * [finish], which hands the outcome to the code that submitted it.
 */
class RunningCalculation private constructor(
    private val work: CalculationWork,
    private val result: Future<() -> Unit>
) {
    private val started = System.nanoTime()

    /** Whether it has taken long enough to say so; a quick answer should not flash a notice. */
    val noticeable: Boolean get() = System.nanoTime() - started > NOTICEABLE_NANOS

    /** Whether [finish] can be called without waiting. */
    val done: Boolean get() = result.isDone

    fun finish() = result.get().invoke()

    /** Ends the calculation early; its outcome is then BREAK, unless it had already finished. */
    fun stop() = work.stop()

    companion object {
        private const val NOTICEABLE_NANOS = 250_000_000L

        /** Runs [calculate] now; [apply] later receives its outcome on the thread that owns the stores. */
        fun <T> start(calculate: (CalculationWork) -> T, apply: (T) -> Unit): RunningCalculation {
            val work = CalculationWork(CalculationWork.HOME_STEPS)
            return RunningCalculation(work, CalculationThreads.start { calculate(work).let { outcome -> { apply(outcome) } } })
        }
    }
}
