package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.util.concurrent.ConcurrentHashMap

/**
 * What one read knows of a graph point: its [value], or null while [pending] and when undefined.
 * Another thread finishes values, so asking for the two separately can take a point that has just
 * been finished for an undefined one.
 */
class GraphReading(val value: Double?, val pending: Boolean)

/**
 * Values of expressions that [may take long][CalculatorExpressionEvaluator.mayTakeLong], such as
 * those with nDeriv(, fnInt( or Σ(, for the screens that draw them. Graph
 * and table values are calculated by another thread and appear as they are finished; a field is
 * short enough to calculate at once. Everything is remembered until something it reads changes,
 * and then dropped together with the calculation still running for it.
 *
 * Every function here belongs to the thread that owns the stores.
 */
internal class CalculatorSamples(
    /** Whether the curves appear together, and not one after the other. */
    private val together: () -> Boolean = { false },
    private val snapshot: () -> CalculationSnapshot
) {
    /** An [expression] where [variable] is [at], or has its stored value when that is null. */
    private data class Sample(val expression: String, val at: Double?, val variable: CalculatorVariable = CalculatorVariable.X)

    /** Boxed because a failed value is remembered too. */
    private class Result<T>(val value: T?)

    /** What the points of a [GraphPath] are made from. */
    private data class Curve(val rows: List<String>, val type: GraphType, val range: List<Double>)

    private class Generation(val snapshot: CalculationSnapshot) {
        val evaluator = CalculatorExpressionEvaluator(snapshot)
        val polar = PolarCoordinates(snapshot.usesDegrees)
        val long = mutableMapOf<String, Boolean>()
        val fields = mutableMapOf<Sample, Result<BigDecimal>>()
        val values = ConcurrentHashMap<Sample, Result<Double>>()
        val waiting = linkedSetOf<Sample>()
        val paths = mutableMapOf<Curve, GraphPath>()
        val waitingPaths = linkedMapOf<Curve, GraphPath>()
        var batch: Batch? = null

        /** Adds the next point of [curve] to [path], but none that was [stopped], which would look undefined. */
        fun addPoint(curve: Curve, path: GraphPath, stopped: () -> Boolean = { false }, started: (CalculationWork) -> Unit = {}): Boolean {
            val values = curve.rows.map { row ->
                val work = CalculationWork(CalculationWork.SAMPLE_STEPS).also(started)
                if (stopped()) return false
                evaluator.evaluateAt(row, path.next, work, curve.type.variable)
            }
            if (stopped()) return false
            val at = path.next
            if (curve.type == GraphType.POLAR) values.single().let { r -> path.add(r?.let { polar.x(it, at) }, r?.let { polar.y(it, at) }) }
            else path.add(values.first(), values.last())
            return true
        }
    }

    /**
     * Works on [samples] and then on [paths] in order, or on all paths [together], for a short time only, so that TRACE
     * need not wait for a whole slow graph.
     */
    private class Batch(
        val generation: Generation,
        val samples: Set<Sample>,
        val paths: Map<Curve, GraphPath>,
        private val together: Boolean
    ) {
        @Volatile
        private var stopped = false

        @Volatile
        private var work: CalculationWork? = null
        private val result = CalculationThreads.start(::run)
        val done: Boolean get() = result.isDone

        private fun run() {
            val started = System.nanoTime()
            for (sample in samples) {
                if (System.nanoTime() - started > BATCH_NANOSECONDS) return
                val work = CalculationWork(CalculationWork.SAMPLE_STEPS).also { work = it }
                if (stopped) return
                val value = generation.evaluator.evaluateAt(sample.expression, checkNotNull(sample.at), work, sample.variable)
                if (!stopped) generation.values[sample] = Result(value)
            }
            var unfinished = paths.filterValues { !it.done }
            while (unfinished.isNotEmpty()) {
                for ((curve, path) in if (together) unfinished.entries else unfinished.entries.take(1)) {
                    if (System.nanoTime() - started > BATCH_NANOSECONDS) return
                    if (!generation.addPoint(curve, path, stopped = { stopped }, started = { work = it })) return
                }
                if (unfinished.values.any(GraphPath::done)) unfinished = unfinished.filterValues { !it.done }
            }
        }

        fun stop() {
            stopped = true
            work?.stop()
        }
    }

    private var revision = -1
    private var generation: Generation? = null
    private var idleTicks = 0

    /** Whether values asked for recently are still being calculated. */
    val busy: Boolean get() = generation?.run { batch != null || waiting.isNotEmpty() || waitingPaths.isNotEmpty() } == true

    /** Whether [expression] belongs here; every other one is quick enough to evaluate directly. */
    fun handles(expression: String): Boolean = current().run {
        long.getOrPut(expression) { evaluator.mayTakeLong(expression) }
    }

    /** The value where [variable] is [at], which is asked for when it is still unknown. */
    fun read(expression: String, at: Double, variable: CalculatorVariable = CalculatorVariable.X): GraphReading {
        val current = current()
        val sample = Sample(expression, at, variable)
        idleTicks = 0
        current.values[sample]?.let { return GraphReading(it.value, pending = false) }
        if (current.batch?.samples?.contains(sample) != true) current.waiting += sample
        return GraphReading(null, pending = true)
    }

    /**
     * The points where the variable of [type] goes through [range] and [rows] are the equations of its curve, as far as
     * they are known. A short curve that is quick to evaluate is finished at once, every other one by the other thread.
     */
    fun path(rows: List<String>, type: GraphType, range: ParameterRange): GraphPath {
        val current = current()
        idleTicks = 0
        val curve = Curve(rows, type, listOf(range.first, range.at(range.steps), range.steps.toDouble()))
        val path = current.paths.getOrPut(curve) { GraphPath(range) }
        if (path.done || current.batch?.paths?.containsKey(curve) == true) return path
        if (range.steps > MAXIMUM_DIRECT_STEPS || rows.any(::handles)) {
            current.waitingPaths[curve] = path
            return path
        }
        while (!path.done) current.addPoint(curve, path)
        return path
    }

    /** A real value for a field or cell, at [x] or the stored X. Too much work leaves it undefined. */
    fun field(expression: String, x: Double? = null): BigDecimal? = current().run {
        fields.getOrPut(Sample(expression, x)) {
            val work = CalculationWork(CalculationWork.FIELD_STEPS)
            Result(
                if (x != null) evaluator.evaluateAt(expression, x, work)?.let(BigDecimal::valueOf)
                else evaluator.calculate(expression, work).result.scalarOrNull()?.realOrNull()
            )
        }.value
    }

    /** Starts what the last frames asked for and stops what no screen asks for any more. */
    fun tick() {
        val current = generation ?: return
        current.batch?.takeIf(Batch::done)?.let { finished ->
            // What was asked for in the meantime goes first.
            current.waiting += finished.samples.filterNot(current.values::containsKey)
            finished.paths.filterValues { !it.done }.forEach(current.waitingPaths::putIfAbsent)
            current.batch = null
        }
        if (++idleTicks > IDLE_TICKS) {
            stop(current)
        } else if (current.batch == null && (current.waiting.isNotEmpty() || current.waitingPaths.isNotEmpty())) {
            val together = together()
            val samples = if (together) inTurn(current.waiting, Sample::expression) else current.waiting.toList()
            current.batch = Batch(current, samples.toSet(), current.waitingPaths.toMap(), together)
            current.waiting.clear()
            current.waitingPaths.clear()
        }
    }

    private fun current(): Generation {
        val known = generation
        if (known != null && revision == CalculatorPersistence.revision && known.values.size < MAXIMUM_VALUES) return known
        revision = CalculatorPersistence.revision
        val now = snapshot()
        if (known != null && known.snapshot == now && known.values.size < MAXIMUM_VALUES) return known
        known?.let(::stop)
        return Generation(now).also { generation = it }
    }

    private fun stop(generation: Generation) {
        generation.batch?.stop()
        generation.batch = null
        generation.waiting.clear()
        generation.waitingPaths.clear()
    }

    companion object {
        /** One of each group before the second of any, so that all of them grow at the same speed. */
        fun <T, G> inTurn(items: Collection<T>, group: (T) -> G): List<T> {
            val places = mutableMapOf<G, Int>()
            return items.map { it to places.merge(group(it), 1, Int::plus)!! }.sortedBy { it.second }.map { it.first }
        }

        /** Half a second, so a slow frame rate is not taken for a closed screen. */
        private const val IDLE_TICKS = 10
        private const val MAXIMUM_VALUES = 20_000

        /** About as many values as a function needs for one graph. */
        private const val MAXIMUM_DIRECT_STEPS = 200
        private const val BATCH_NANOSECONDS = 200_000_000L
    }
}
