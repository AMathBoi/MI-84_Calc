package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * The statistics variables of VARS. Like a matrix name, each is stored as one sign that cannot be typed by hand,
 * so `ⓐⓑ` can never be read as the start of `abs(` nor `ⓝ` as that of `nDeriv(`; [display] is what is shown for it.
 */
enum class CalculatorStatisticsVariable(val symbol: Char, override val display: String) : CalculatorToken {
    COUNT('ⓝ', "n"),
    MEAN_X('ⓧ', "x̄"),
    SAMPLE_DEVIATION_X('ⓢ', "Sx"),
    DEVIATION_X('ⓞ', "σx"),
    MEAN_Y('ⓨ', "ȳ"),
    SAMPLE_DEVIATION_Y('⒮', "Sy"),
    DEVIATION_Y('⒪', "σy"),
    MINIMUM_X('ⓘ', "minX"),
    MAXIMUM_X('ⓜ', "maxX"),
    MINIMUM_Y('⒤', "minY"),
    MAXIMUM_Y('⒨', "maxY"),
    SUM_X('ⓣ', "Σx"),
    SUM_X_SQUARED('ⓠ', "Σx²"),
    SUM_Y('⒯', "Σy"),
    SUM_Y_SQUARED('⒬', "Σy²"),
    SUM_XY('ⓟ', "Σxy"),
    A('ⓐ', "a"),
    B('ⓑ', "b"),
    CORRELATION('ⓡ', "r"),
    DETERMINATION('ⓦ', "r²"),
    FIRST_QUARTILE('ⓕ', "Q₁"),
    MEDIAN('ⓥ', "Med"),
    THIRD_QUARTILE('ⓗ', "Q₃"),
    C('ⓒ', "c"),
    D('ⓓ', "d"),

    /** The last coefficient of a quartic, which has nothing to do with the constant e. */
    E('ⓔ', "e"),
    POLYNOMIAL_DETERMINATION('Ⓡ', "R²"),
    MEDIAN_X_1('❶', "x₁"),
    MEDIAN_Y_1('❷', "y₁"),
    MEDIAN_X_2('❸', "x₂"),
    MEDIAN_Y_2('❹', "y₂"),
    MEDIAN_X_3('❺', "x₃"),
    MEDIAN_Y_3('❻', "y₃");

    override val storage: String = symbol.toString()

    companion object {
        private val bySymbol = entries.associateBy(CalculatorStatisticsVariable::symbol)

        fun fromSymbol(symbol: Char?): CalculatorStatisticsVariable? = bySymbol[symbol]
    }
}

/**
 * The STAT CALC commands. Each is stored as one sign, the circled place of its menu row, because the letters and
 * parentheses of `LinReg(ax+b)` would otherwise be read as an expression. [title] heads its results, which are the
 * [variables] in this order. [model] is the first row of a regression, and [diagnostics] are shown only while
 * STAT DIAGNOSTICS is on, but always have their values.
 */
enum class CalculatorStatisticsCommand(
    val symbol: Char,
    override val display: String,
    val title: String,
    /** How many lists of values it takes. One more may hold how often each element counts. */
    val lists: Int,
    val variables: List<CalculatorStatisticsVariable>,
    val model: String? = null,
    val diagnostics: List<CalculatorStatisticsVariable> = emptyList()
) : CalculatorToken {
    ONE_VARIABLE(
        '①', "1-Var Stats", "1-Var Stats", 1,
        StatisticsRows.sums + StatisticsRows.quartiles
    ),
    TWO_VARIABLES(
        '②', "2-Var Stats", "2-Var Stats", 2,
        StatisticsRows.sums + StatisticsRows.ySums + StatisticsRows.ranges
    ),
    LINEAR_AX_B(
        '④', "LinReg(ax+b)", "LinReg", 2,
        StatisticsRows.coefficients, "y=ax+b", StatisticsRows.correlation
    ),
    LINEAR_A_BX(
        '⑧', "LinReg(a+bx)", "LinReg", 2,
        StatisticsRows.coefficients, "y=a+bx", StatisticsRows.correlation
    ),
    MEDIAN_MEDIAN('③', "Med-Med", "Med-Med", 2, StatisticsRows.coefficients, "y=ax+b"),
    QUADRATIC('⑤', "QuadReg", "QuadReg", 2, StatisticsRows.coefficients(3), "y=ax²+bx+c", StatisticsRows.determination),
    CUBIC('⑥', "CubicReg", "CubicReg", 2, StatisticsRows.coefficients(4), "y=ax³+bx²+cx+d", StatisticsRows.determination),
    QUARTIC('⑦', "QuartReg", "QuartReg", 2, StatisticsRows.coefficients(5), "y=ax^4+...+dx+e", StatisticsRows.determination),
    LOGARITHMIC('⑨', "LnReg", "LnReg", 2, StatisticsRows.coefficients, "y=a+blnx", StatisticsRows.correlation),
    EXPONENTIAL('⑩', "ExpReg", "ExpReg", 2, StatisticsRows.coefficients, "y=a*b^x", StatisticsRows.correlation),
    POWER('⑪', "PwrReg", "PwrReg", 2, StatisticsRows.coefficients, "y=a*x^b", StatisticsRows.correlation),
    LOGISTIC('⑫', "Logistic", "Logistic", 2, StatisticsRows.coefficients(3), "y=c/(1+ae^(-bx))"),
    SINUSOIDAL('⑬', "SinReg", "SinReg", 2, StatisticsRows.coefficients(4), "y=a*sin(bx+c)+d");

    override val storage: String = symbol.toString()
    val isRegression: Boolean get() = model != null

    /** `SinReg [iterations,Xlist,Ylist,period,Yn]` has numbers around its lists and takes no frequencies. */
    val takesPeriod: Boolean get() = this == SINUSOIDAL

    /** Whether the line is fitted to the logarithm of x or y, which has to be positive then. */
    val readsLogarithmOfX: Boolean get() = this == LOGARITHMIC || this == POWER
    val readsLogarithmOfY: Boolean get() = this == EXPONENTIAL || this == POWER

    companion object {
        private val bySymbol = entries.associateBy(CalculatorStatisticsCommand::symbol)

        fun fromSymbol(symbol: Char?): CalculatorStatisticsCommand? = bySymbol[symbol]
    }
}

internal object StatisticsRows {
    val sums = listOf(
        CalculatorStatisticsVariable.MEAN_X, CalculatorStatisticsVariable.SUM_X, CalculatorStatisticsVariable.SUM_X_SQUARED,
        CalculatorStatisticsVariable.SAMPLE_DEVIATION_X, CalculatorStatisticsVariable.DEVIATION_X, CalculatorStatisticsVariable.COUNT
    )
    val quartiles = listOf(
        CalculatorStatisticsVariable.MINIMUM_X, CalculatorStatisticsVariable.FIRST_QUARTILE, CalculatorStatisticsVariable.MEDIAN,
        CalculatorStatisticsVariable.THIRD_QUARTILE, CalculatorStatisticsVariable.MAXIMUM_X
    )
    val ySums = listOf(
        CalculatorStatisticsVariable.MEAN_Y, CalculatorStatisticsVariable.SUM_Y, CalculatorStatisticsVariable.SUM_Y_SQUARED,
        CalculatorStatisticsVariable.SAMPLE_DEVIATION_Y, CalculatorStatisticsVariable.DEVIATION_Y, CalculatorStatisticsVariable.SUM_XY
    )
    val ranges = listOf(
        CalculatorStatisticsVariable.MINIMUM_X, CalculatorStatisticsVariable.MAXIMUM_X,
        CalculatorStatisticsVariable.MINIMUM_Y, CalculatorStatisticsVariable.MAXIMUM_Y
    )
    val coefficients = coefficients(2)
    val correlation = listOf(CalculatorStatisticsVariable.DETERMINATION, CalculatorStatisticsVariable.CORRELATION)
    val determination = listOf(CalculatorStatisticsVariable.POLYNOMIAL_DETERMINATION)

    fun coefficients(count: Int): List<CalculatorStatisticsVariable> = listOf(
        CalculatorStatisticsVariable.A, CalculatorStatisticsVariable.B, CalculatorStatisticsVariable.C,
        CalculatorStatisticsVariable.D, CalculatorStatisticsVariable.E
    ).take(count)
}

/**
 * Everything one command found. A variable without an entry in [values] is undefined, [equation] is the text of
 * RegEQ, and [sources] are the lists it came from: a change to one of them makes all of it out of date.
 */
data class CalculatorStatistics(
    val values: Map<CalculatorStatisticsVariable, BigDecimal> = emptyMap(),
    val equation: String? = null,
    val sources: Set<String> = emptySet()
)

/** What a statistics command stores besides lists, once all of it has succeeded. */
data class StatisticsChanges(
    val command: CalculatorStatisticsCommand? = null,
    val statistics: CalculatorStatistics? = null,
    /** The Y= equation that takes the regression. */
    val target: CalculatorYFunction? = null
)

/**
 * The calculation behind [CalculatorStatisticsCommand]. Sums, and the differences of their products that deviations and
 * slopes are made of, are exact, so large values close to each other lose nothing; each result is rounded once.
 */
internal class StatisticsCalculation(
    x: CalculatorListValue,
    y: CalculatorListValue?,
    frequencies: CalculatorListValue?,
    private val work: CalculationWork
) {
    private val all: List<StatisticsPoint>
    private val used: List<StatisticsPoint>
    private val hasY = y != null
    private val sums: StatisticsSums

    init {
        val xs = exact(x)
        val ys = y?.let(::exact) ?: xs
        val counts = frequencies?.let(::exact) ?: List(xs.size) { BigDecimal.ONE }
        if (counts.any { it.signum() < 0 }) fail(CalculatorError.STAT)
        all = xs.indices.map { StatisticsPoint(xs[it], ys[it], counts[it]) }
        used = all.filter { it.count.signum() > 0 }
        val n = used.sumOf(StatisticsPoint::count)
        if (used.isEmpty()) fail(CalculatorError.DIVISION_BY_ZERO)
        // The reference divides by zero for one point that counts once, but not for several that count once together.
        if (hasY && used.size == 1 && n <= BigDecimal.ONE) fail(CalculatorError.DIVISION_BY_ZERO)
        sums = StatisticsSums(used, work)
    }

    private val n get() = sums.n

    /** The variables of [command], with its residuals for a regression. */
    fun run(
        command: CalculatorStatisticsCommand, sine: SineOptions = SineOptions()
    ): Pair<Map<CalculatorStatisticsVariable, BigDecimal>, RegressionFit?> {
        val values = mutableMapOf<CalculatorStatisticsVariable, BigDecimal>()
        fun put(variable: CalculatorStatisticsVariable, value: BigDecimal?) {
            if (value != null) values[variable] = rounded(value)
        }
        put(CalculatorStatisticsVariable.COUNT, n)
        put(CalculatorStatisticsVariable.MEAN_X, quotient(sums.sumX, n))
        put(CalculatorStatisticsVariable.SUM_X, sums.sumX)
        put(CalculatorStatisticsVariable.SUM_X_SQUARED, sums.sumXX)
        put(CalculatorStatisticsVariable.SAMPLE_DEVIATION_X, sampleDeviation(sums.spreadX))
        put(CalculatorStatisticsVariable.DEVIATION_X, root(quotient(sums.spreadX, n * n)))
        if (hasY) {
            put(CalculatorStatisticsVariable.MEAN_Y, quotient(sums.sumY, n))
            put(CalculatorStatisticsVariable.SUM_Y, sums.sumY)
            put(CalculatorStatisticsVariable.SUM_Y_SQUARED, sums.sumYY)
            put(CalculatorStatisticsVariable.SAMPLE_DEVIATION_Y, sampleDeviation(sums.spreadY))
            put(CalculatorStatisticsVariable.DEVIATION_Y, root(quotient(sums.spreadY, n * n)))
            put(CalculatorStatisticsVariable.SUM_XY, sums.sumXY)
        }
        if (!command.isRegression) {
            put(CalculatorStatisticsVariable.MINIMUM_X, used.minOf(StatisticsPoint::x))
            put(CalculatorStatisticsVariable.MAXIMUM_X, used.maxOf(StatisticsPoint::x))
            if (hasY) {
                put(CalculatorStatisticsVariable.MINIMUM_Y, used.minOf(StatisticsPoint::y))
                put(CalculatorStatisticsVariable.MAXIMUM_Y, used.maxOf(StatisticsPoint::y))
            } else {
                val (first, median, third) = quartiles()
                put(CalculatorStatisticsVariable.FIRST_QUARTILE, first)
                put(CalculatorStatisticsVariable.MEDIAN, median)
                put(CalculatorStatisticsVariable.THIRD_QUARTILE, third)
            }
            return values to null
        }
        val fit = RegressionCalculation(used, sums, work).fit(command, sine)
        (fit.coefficients + fit.diagnostics).forEach { (variable, value) -> put(variable, value) }
        return values to fit
    }

    /** Whether [command] can read each x and, as the second value, each y. */
    fun canRead(command: CalculatorStatisticsCommand): Pair<Boolean, Boolean> =
        (!command.readsLogarithmOfX || all.all { it.x.signum() > 0 }) to (!command.readsLogarithmOfY || all.all { it.y.signum() > 0 })

    /** What is left of each y after the fitted value, also for elements that do not count. */
    fun residuals(fit: RegressionFit): CalculatorListValue {
        work.step(all.size)
        return CalculatorListValue(all.map { CalculatorScalarValue(rounded(it.y - fit.at(it.x))) })
    }

    /** Of a sample: undefined for a single element and for elements that count in part. */
    private fun sampleDeviation(spread: BigDecimal): BigDecimal? =
        if (n <= BigDecimal.ONE || used.any { !RealScalarFunctions.isInteger(it.count) }) null
        else root(quotient(spread, n * (n - BigDecimal.ONE)))

    /**
     * The medians of the lower half, of all and of the upper half; the middle element of an odd number is in neither
     * half. Elements that count in part have no halves, so there each quartile is where that part of the total is passed.
     */
    private fun quartiles(): Triple<BigDecimal, BigDecimal, BigDecimal> {
        work.step(used.size)
        val sorted = used.sortedBy(StatisticsPoint::x)
        val passed = sorted.runningFold(BigDecimal.ZERO) { sum, point -> sum + point.count }.drop(1)

        /** The element after [before] others, averaged with the one there when [before] falls between two. */
        fun after(before: BigDecimal): BigDecimal {
            val index = passed.indexOfFirst { it >= before }
            val value = sorted[index].x
            return if (passed[index].compareTo(before) != 0 || index == sorted.lastIndex) value
            else (value + sorted[index + 1].x).divide(TWO)
        }
        if (used.any { !RealScalarFunctions.isInteger(it.count) }) {
            val quarter = n.divide(FOUR)
            return Triple(after(quarter), after(quarter * TWO), after(quarter * BigDecimal(3)))
        }
        val half = n.divideToIntegralValue(TWO)
        // The middle of the first [half] elements, and as far from the end.
        val quarter = half.divide(TWO)
        if (half.signum() == 0) return sorted[0].x.let { Triple(it, it, it) }
        return Triple(after(quarter), after(n.divide(TWO)), after(n - quarter))
    }

    private fun exact(list: CalculatorListValue): List<BigDecimal> {
        work.step(list.dimension)
        return list.values.map { element ->
            // The range keeps exact products to some thousand digits.
            requireSupportedDouble(element.real)
            element.real.round(CALCULATION_CONTEXT)
        }
    }

    private companion object {
        val TWO = BigDecimal(2)
        val FOUR = BigDecimal(4)
    }
}
