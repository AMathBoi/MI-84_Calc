package net.amathboi.mi84mod.client.calculator

import java.util.concurrent.CountDownLatch
import java.util.concurrent.ThreadPoolExecutor

/**
 * Makes [presses], which start a calculation and stop it, before its thread gets to work. Otherwise a short calculation
 * may be finished before the key that stops it, depending on the machine.
 */
fun stoppedBeforeItRuns(presses: () -> Unit) {
    val pool = Class.forName("net.amathboi.mi84mod.client.calculator.CalculationThreads").getDeclaredField("threads")
        .apply { isAccessible = true }.get(null) as ThreadPoolExecutor
    val threads = pool.threadFactory
    val pressed = CountDownLatch(1)
    pool.setThreadFactory { task ->
        threads.newThread {
            pressed.await()
            task.run()
        }
    }
    // Below its core size a pool starts a new thread for every task, also when one is idle.
    pool.corePoolSize = pool.poolSize + 1
    try {
        presses()
    } finally {
        pressed.countDown()
        pool.corePoolSize = 0
        pool.threadFactory = threads
    }
}
