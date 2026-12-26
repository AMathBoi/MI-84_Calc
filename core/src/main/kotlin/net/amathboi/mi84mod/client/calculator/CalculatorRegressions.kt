package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/** One element of the lists of a statistics command, which counts [count] times. */
internal class StatisticsPoint(val x: BigDecimal, val y: BigDecimal, val count: BigDecimal)

/** The exact sums that means, deviations and lines are made of. */
internal class StatisticsSums(private val points: List<StatisticsPoint>, private val work: CalculationWork) {
    val n = points.sumOf(StatisticsPoint::count)
    val sumX = total { it.x }
    val sumY = total { it.y }
    val sumXX = total { it.x * it.x }
    val sumYY = total { it.y * it.y }
    val sumXY = total { it.x * it.y }

    /** n² times the variances and the covariance. */
    val spreadX = n * sumXX - sumX * sumX
    val spreadY = n * sumYY - sumY * sumY
    val spreadXY = n * sumXY - sumX * sumY

    private fun total(value: (StatisticsPoint) -> BigDecimal): BigDecimal {
        work.step(points.size)
        return points.sumOf { it.count * value(it) }
    }
}

/**
 * A fitted function: [text] is what Y= and RegEQ hold, [coefficients] and [diagnostics] are its variables and [at] is
 * its value.
 */
internal class RegressionFit(
    val coefficients: Map<CalculatorStatisticsVariable, BigDecimal>,
    val text: String,
    val diagnostics: Map<CalculatorStatisticsVariable, BigDecimal>,
    val at: (BigDecimal) -> BigDecimal
)

/** What only `SinReg` can be told: how many places to look from, and the period to look near. */
internal class SineOptions(val iterations: Int = DEFAULT_ITERATIONS, val period: BigDecimal? = null) {
    companion object {
        const val DEFAULT_ITERATIONS = 3

        /** As many as the reference calculator allows. */
        val ITERATIONS = BigDecimal.ONE..BigDecimal(16)
    }
}

/** Finds the function of each regression for the [points] that count. */
internal class RegressionCalculation(
    private val points: List<StatisticsPoint>,
    private val sums: StatisticsSums,
    private val work: CalculationWork
) {
    fun fit(command: CalculatorStatisticsCommand, sine: SineOptions): RegressionFit = when (command) {
        CalculatorStatisticsCommand.LINEAR_A_BX -> line(interceptFirst = true)
        CalculatorStatisticsCommand.MEDIAN_MEDIAN -> medianLine()
        CalculatorStatisticsCommand.QUADRATIC -> polynomial(2)
        CalculatorStatisticsCommand.CUBIC -> polynomial(3)
        CalculatorStatisticsCommand.QUARTIC -> polynomial(4)
        CalculatorStatisticsCommand.LOGARITHMIC -> logarithmic()
        CalculatorStatisticsCommand.EXPONENTIAL -> exponential()
        CalculatorStatisticsCommand.POWER -> power()
        CalculatorStatisticsCommand.LOGISTIC -> IterativeRegressions(points, work).logistic()
        CalculatorStatisticsCommand.SINUSOIDAL -> IterativeRegressions(points, work).sinusoidal(sine)
        else -> line(interceptFirst = false)
    }

    private fun line(interceptFirst: Boolean): RegressionFit {
        val (slope, intercept) = line(sums)
        val (first, second) = if (interceptFirst) intercept to slope else slope to intercept
        return RegressionFit(
            coefficients(first, second),
            if (interceptFirst) "${coefficient(intercept)}+${coefficient(slope)}X" else "${coefficient(slope)}X+${coefficient(intercept)}",
            correlation(sums)
        ) { x ->
            // The unrounded line, so that a point on it has no residual.
            quotient(sums.spreadXY * x + sums.sumY * sums.sumXX - sums.sumX * sums.sumXY, sums.spreadX)
        }
    }

    /** The slope and the intercept of the line through [sums]. */
    private fun line(sums: StatisticsSums): Pair<BigDecimal, BigDecimal> {
        if (sums.spreadX.signum() == 0) fail(CalculatorError.DOMAIN)
        return rounded(quotient(sums.spreadXY, sums.spreadX)) to
            rounded(quotient(sums.sumY * sums.sumXX - sums.sumX * sums.sumXY, sums.spreadX))
    }

    /** Undefined for a constant y. */
    private fun correlation(sums: StatisticsSums): Map<CalculatorStatisticsVariable, BigDecimal> {
        if (sums.spreadY.signum() == 0) return emptyMap()
        val determination = quotient(sums.spreadXY * sums.spreadXY, sums.spreadX * sums.spreadY)
        val size = root(determination)
        return mapOf(
            CalculatorStatisticsVariable.DETERMINATION to determination,
            CalculatorStatisticsVariable.CORRELATION to if (sums.spreadXY.signum() < 0) size.negate() else size
        )
    }

    // Transformed models: a line through logarithms, as on the reference. r and r² are those of that line.

    private fun logarithmic(): RegressionFit {
        val sums = transformed(CalculatorStatisticsCommand.LOGARITHMIC)
        val (b, a) = line(sums)
        return RegressionFit(coefficients(a, b), "${coefficient(a)}+${coefficient(b)}ln(X)", correlation(sums)) { x ->
            a + b * logarithm(x)
        }
    }

    private fun exponential(): RegressionFit {
        val sums = transformed(CalculatorStatisticsCommand.EXPONENTIAL)
        val (slope, intercept) = line(sums)
        val a = exponential(intercept)
        val b = exponential(slope)
        return RegressionFit(coefficients(a, b), "${coefficient(a)}*${coefficient(b)}^X", correlation(sums)) { x ->
            exponential(intercept + slope * x)
        }
    }

    private fun power(): RegressionFit {
        val sums = transformed(CalculatorStatisticsCommand.POWER)
        val (b, intercept) = line(sums)
        val a = exponential(intercept)
        return RegressionFit(coefficients(a, b), "${coefficient(a)}*X^${coefficient(b)}", correlation(sums)) { x ->
            exponential(intercept + b * logarithm(x))
        }
    }

    private fun transformed(command: CalculatorStatisticsCommand): StatisticsSums = StatisticsSums(
        points.map {
            StatisticsPoint(
                if (command.readsLogarithmOfX) logarithm(it.x) else it.x, if (command.readsLogarithmOfY) logarithm(it.y) else it.y, it.count
            )
        },
        work
    )

    private fun logarithm(value: BigDecimal): BigDecimal {
        if (value.signum() <= 0) fail(CalculatorError.DOMAIN)
        return decimal(Math.log(requireSupportedDouble(value)))
    }

    private fun exponential(exponent: BigDecimal): BigDecimal {
        val value = Math.exp(requireSupportedDouble(exponent))
        if (value == 0.0) fail(CalculatorError.RESULT_OUT_OF_RANGE)
        return decimal(value)
    }

    /**
     * The least-squares polynomial of [degree], solved exactly in whole numbers: every value is one after moving its
     * decimal point. So offsets such as years cost no digits, and an undetermined system has a pivot of exactly zero.
     */
    private fun polynomial(degree: Int): RegressionFit {
        val xShift = points.maxOf { it.x.stripTrailingZeros().scale() }
        val yShift = points.maxOf { it.y.stripTrailingZeros().scale() }
        val countShift = points.maxOf { it.count.stripTrailingZeros().scale() }
        val xs = points.map { whole(it.x, xShift) }
        val ys = points.map { whole(it.y, yShift) }
        val counts = points.map { whole(it.count, countShift) }

        val powerSums = Array(2 * degree + 1) { BigInteger.ZERO }
        val rows = Array(degree + 1) { Array(degree + 2) { BigInteger.ZERO } }
        for (i in points.indices) {
            work.step(powerSums.size)
            var weighted = counts[i]
            for (power in powerSums.indices) {
                powerSums[power] += weighted
                if (power <= degree) rows[power][degree + 1] += weighted * ys[i]
                weighted *= xs[i]
            }
        }
        for (row in 0..degree) for (column in 0..degree) rows[row][column] = powerSums[row + column]
        val divisor = solveInWholeNumbers(rows)
        val solution = rows.map { it[degree + 1] }

        fun at(x: BigDecimal): BigDecimal = quotient(
            solution.foldRight(BigDecimal.ZERO) { term, sum -> sum * x.movePointRight(xShift) + BigDecimal(term) },
            BigDecimal(divisor).movePointRight(yShift)
        )
        val terms = solution.mapIndexed { power, term ->
            rounded(quotient(BigDecimal(term).movePointRight(power * xShift - yShift), BigDecimal(divisor)))
        }.asReversed()
        val text = terms.mapIndexed { index, term ->
            coefficient(term) + when (val power = degree - index) {
                0 -> ""
                1 -> "X"
                else -> "X^$power"
            }
        }.joinToString("+")

        // R² is one less the squared residuals over the squared distances from the mean, both exact.
        val count = counts.sumOf { it }
        val sumY = points.indices.sumOf { counts[it] * ys[it] }
        val spread = count * points.indices.sumOf { counts[it] * ys[it] * ys[it] } - sumY * sumY
        val error = points.indices.sumOf { i ->
            work.step(powerSums.size)
            val residual = ys[i] * divisor - solution.foldRight(BigInteger.ZERO) { term, sum -> sum * xs[i] + term }
            counts[i] * residual * residual
        }
        val diagnostics = if (spread.signum() == 0) emptyMap() else {
            val whole = divisor * divisor * spread
            mapOf(CalculatorStatisticsVariable.POLYNOMIAL_DETERMINATION to quotient(BigDecimal(whole - error * count), BigDecimal(whole)))
        }
        return RegressionFit(coefficients(*terms.toTypedArray()), text, diagnostics, ::at)
    }

    private fun whole(value: BigDecimal, shift: Int): BigInteger = value.movePointRight(shift).toBigIntegerExact()

    /** Leaves the solutions, each times the returned number, in the last column. Every division here is exact. */
    private fun solveInWholeNumbers(rows: Array<Array<BigInteger>>): BigInteger {
        var previous = BigInteger.ONE
        for (pivotRow in rows.indices) {
            work.step(rows.size)
            val pivot = rows[pivotRow][pivotRow]
            // The leading parts of these equations are never negative, and zero only when x has too few values.
            if (pivot.signum() == 0) fail(CalculatorError.DOMAIN)
            for (row in rows.indices) if (row != pivotRow) {
                val factor = rows[row][pivotRow]
                for (column in rows[row].indices) {
                    rows[row][column] = (rows[row][column] * pivot - factor * rows[pivotRow][column]) / previous
                }
            }
            previous = pivot
        }
        return previous
    }

    /**
     * The median-median line. The elements are put in order of x and shared among three groups; one that is left over
     * goes to the middle group and two go to the outer ones. An element that counts several times is that many elements.
     */
    private fun medianLine(): RegressionFit {
        if (sums.n < THREE) fail(CalculatorError.STAT)
        work.step(points.size)
        val groups = medianGroups()
        val (first, second, third) = groups.map { group -> median(group, StatisticsPoint::x) to median(group, StatisticsPoint::y) }
        val run = third.first - first.first
        val rise = third.second - first.second
        if (run.signum() == 0) fail(CalculatorError.DOMAIN)
        val sumX = first.first + second.first + third.first
        val sumY = first.second + second.second + third.second
        val slope = rounded(quotient(rise, run))
        val intercept = rounded(quotient(sumY * run - rise * sumX, THREE * run))
        return RegressionFit(
            coefficients(slope, intercept) + mapOf(
                CalculatorStatisticsVariable.MEDIAN_X_1 to first.first, CalculatorStatisticsVariable.MEDIAN_Y_1 to first.second,
                CalculatorStatisticsVariable.MEDIAN_X_2 to second.first, CalculatorStatisticsVariable.MEDIAN_Y_2 to second.second,
                CalculatorStatisticsVariable.MEDIAN_X_3 to third.first, CalculatorStatisticsVariable.MEDIAN_Y_3 to third.second
            ),
            "${coefficient(slope)}X+${coefficient(intercept)}", emptyMap()
        ) { x -> quotient(THREE * rise * x + sumY * run - rise * sumX, THREE * run) }
    }

    /** Elements with the same x stay together, in the group that has the most of them; an outer one goes before the middle. */
    private fun medianGroups(): List<List<StatisticsPoint>> {
        val (share, left) = sums.n.divideAndRemainder(THREE)
        val outer = if (left.compareTo(TWO) == 0) share + BigDecimal.ONE else share
        val ends = listOf(outer, sums.n - outer, sums.n)
        val groups = List(ends.size) { mutableListOf<StatisticsPoint>() }
        var start = BigDecimal.ZERO
        for ((_, same) in points.groupBy { it.x.stripTrailingZeros() }.toSortedMap()) {
            val end = start + same.sumOf(StatisticsPoint::count)
            groups[listOf(0, 2, 1).maxBy { group ->
                minOf(end, ends[group]) - maxOf(start, ends.getOrNull(group - 1) ?: BigDecimal.ZERO)
            }] += same
            start = end
        }
        return groups
    }

    /** The middle of the values of [group], or halfway between the middle two. */
    private fun median(group: List<StatisticsPoint>, value: (StatisticsPoint) -> BigDecimal): BigDecimal {
        val sorted = group.sortedBy(value)
        val half = sorted.sumOf(StatisticsPoint::count).divide(TWO)
        var passed = BigDecimal.ZERO
        for ((index, point) in sorted.withIndex()) {
            passed += point.count
            val comparison = passed.compareTo(half)
            if (comparison > 0 || index == sorted.lastIndex) return value(point)
            if (comparison == 0) return (value(point) + value(sorted[index + 1])).divide(TWO)
        }
        fail(CalculatorError.STAT)
    }

    private fun coefficients(vararg values: BigDecimal): Map<CalculatorStatisticsVariable, BigDecimal> =
        regressionCoefficients(values.toList())
}

/** [values] as `a`, `b` and so on. */
internal fun regressionCoefficients(values: List<BigDecimal>): Map<CalculatorStatisticsVariable, BigDecimal> =
    StatisticsRows.coefficients(values.size).zip(values).toMap()

/** More digits than a result, so that rounding one does not depend on them. */
private val WORKING = MathContext(CALCULATION_CONTEXT.precision + 6, RoundingMode.HALF_UP)
private const val EQUATION_DIGITS = 14
private val TWO = BigDecimal(2)
private val THREE = BigDecimal(3)
private val SMALLEST_PLAIN = BigDecimal("0.001")

internal fun quotient(dividend: BigDecimal, divisor: BigDecimal): BigDecimal = dividend.divide(divisor, WORKING)
internal fun root(value: BigDecimal): BigDecimal = value.sqrt(WORKING)

internal fun rounded(value: BigDecimal): BigDecimal =
    value.round(CALCULATION_CONTEXT).also(::requireSupportedDouble).stripTrailingZeros()
        .let { if (it.scale() < 0) it.setScale(0) else it }

/** [value] in an equation: 14 digits, of which the zero before a decimal point is one. */
internal fun coefficient(value: BigDecimal): String {
    val short = value.round(MathContext(EQUATION_DIGITS, RoundingMode.HALF_UP))
    val startsWithZero = short.signum() != 0 && short.abs() < BigDecimal.ONE && short.abs() >= SMALLEST_PLAIN
    return CalculatorRecall.scalarText(
        CalculatorScalarValue(if (startsWithZero) value.setScale(EQUATION_DIGITS - 1, RoundingMode.HALF_UP) else short)
    )
}
