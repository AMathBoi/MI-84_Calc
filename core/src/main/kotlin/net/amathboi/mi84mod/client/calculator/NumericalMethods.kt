package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.PriorityQueue

/**
 * The methods behind nDeriv(, fnInt( and Σ(. Each one asks for the values of the expression it
 * needs; limiting and stopping that work is up to the expression. Evidence and limits:
 * docs/reference/numerical-calculus.md.
 */
internal object NumericalMethods {
    val DEFAULT_DERIVATIVE_STEP = BigDecimal("0.001")
    val DEFAULT_INTEGRAL_TOLERANCE = BigDecimal("0.00001")

    /** The symmetric difference quotient, which is an estimate and not a limit. */
    fun derivative(at: BigDecimal, step: BigDecimal, value: (BigDecimal) -> BigDecimal): BigDecimal {
        if (step.signum() == 0) fail(CalculatorError.DOMAIN)
        val rise = value(at.add(step, CALCULATION_CONTEXT))
            .subtract(value(at.subtract(step, CALCULATION_CONTEXT)), CALCULATION_CONTEXT)
        return rise.divide(step.multiply(TWO), CALCULATION_CONTEXT)
    }

    /** Adds the terms for [start], [start] + 1 and so on, up to [end]. */
    fun <T : Any> sum(start: BigDecimal, end: BigDecimal, add: (T, T) -> T, term: (BigDecimal) -> T): T {
        if (start > end) fail(CalculatorError.INCREMENT)
        val distance = end.subtract(start)
        // Said at once instead of after adding up as many terms as possible.
        if (distance > MAXIMUM_TERMS) fail(CalculatorError.WORK_LIMIT)
        // Counted, because adding 1 to a number like 1E40 rounds back to it and never reaches the end.
        val steps = distance.toInt()
        var total = term(start)
        for (step in 1..steps) total = add(total, term(advance(start, step)))
        // An end such as 1/3+2 is rounded and can lie just below the term it was meant to include.
        val next = steps + 1
        val isRounded = BigDecimal(next).subtract(distance) < HALF && advance(start, next) <= end
        return if (isRounded) add(total, term(advance(start, next))) else total
    }

    /** Whole numbers stay exact, so that large ones remain different; others round like any sum. */
    private fun advance(start: BigDecimal, steps: Int): BigDecimal =
        start.add(BigDecimal(steps), if (start.scale() <= 0) MathContext.UNLIMITED else CALCULATION_CONTEXT)

    /**
     * Adaptive Gauss-Kronrod quadrature: the part with the largest error estimate is halved until
     * the estimates together are well below [tolerance], or until the parts run out. An integral
     * that still misses its tolerance then is an error, never a partial answer. [tolerance] is
     * absolute for integrals up to 1 and relative to larger ones.
     */
    fun integral(
        lower: BigDecimal,
        upper: BigDecimal,
        tolerance: BigDecimal,
        value: (BigDecimal) -> BigDecimal
    ): BigDecimal {
        if (tolerance.signum() <= 0) fail(CalculatorError.DOMAIN)
        if (lower.compareTo(upper) == 0) {
            // Nothing to add up, but a mistake in the expression must still be reported.
            value(lower)
            return BigDecimal.ZERO
        }
        val parts = PriorityQueue(compareByDescending(Part::error))
        val limits = splitPoints(minOf(lower, upper), maxOf(lower, upper))
        limits.zipWithNext { left, right -> parts += part(left, right, value) }
        var total = parts.sumOf(Part::area)
        var error = parts.sumOf(Part::error)
        repeat(MAXIMUM_SPLITS) {
            val size = maxOf(total.abs(), BigDecimal.ONE)
            if (error <= size.multiply(minOf(tolerance, TARGET_ERROR))) return signed(total, lower, upper)
            val worst = parts.remove()
            val middle = middle(worst.left, worst.right)
            val halves = listOf(part(worst.left, middle, value), part(middle, worst.right, value))
            parts += halves
            total = total.subtract(worst.area).add(halves[0].area).add(halves[1].area, CALCULATION_CONTEXT)
            error = error.subtract(worst.error).add(halves[0].error).add(halves[1].error, CALCULATION_CONTEXT)
        }
        if (error > maxOf(total.abs(), BigDecimal.ONE).multiply(tolerance)) fail(CalculatorError.TOLERANCE)
        return signed(total, lower, upper)
    }

    /** Digits beyond TI's 14 are noise of the method and would turn 9 into 8.99… for `=` and int(. */
    private fun signed(area: BigDecimal, lower: BigDecimal, upper: BigDecimal): BigDecimal =
        (if (lower < upper) area else area.negate()).round(RESULT_PRECISION)

    private class Part(val left: BigDecimal, val right: BigDecimal, val area: BigDecimal, val error: BigDecimal)

    /**
     * A long range is cut at powers of ten first. A single rule over 1 to 1E99 would only look at
     * places where most expressions are practically zero, and take that for the answer.
     */
    private fun splitPoints(lower: BigDecimal, upper: BigDecimal): List<BigDecimal> {
        val farthest = maxOf(lower.abs(), upper.abs())
        val powers = generateSequence(FIRST_SPLIT) { it.scaleByPowerOfTen(1) }.takeWhile { it < farthest }.toList()
        val inside = (powers.map(BigDecimal::negate).reversed() + powers).filter { it > lower && it < upper }
        return listOf(lower) + inside + upper
    }

    private fun middle(left: BigDecimal, right: BigDecimal): BigDecimal =
        left.add(right, CALCULATION_CONTEXT).divide(TWO, CALCULATION_CONTEXT)

    /** The 15-point Kronrod rule, with its distance to the embedded 7-point Gauss rule as error. */
    private fun part(left: BigDecimal, right: BigDecimal, value: (BigDecimal) -> BigDecimal): Part {
        val center = middle(left, right)
        val half = right.subtract(left, CALCULATION_CONTEXT).divide(TWO, CALCULATION_CONTEXT)
        val centerValue = value(center)
        var kronrod = centerValue.multiply(CENTER_KRONROD_WEIGHT, CALCULATION_CONTEXT)
        var gauss = centerValue.multiply(CENTER_GAUSS_WEIGHT, CALCULATION_CONTEXT)
        NODES.forEach { node ->
            val offset = half.multiply(node.position, CALCULATION_CONTEXT)
            val pair = value(center.subtract(offset, CALCULATION_CONTEXT))
                .add(value(center.add(offset, CALCULATION_CONTEXT)), CALCULATION_CONTEXT)
            kronrod = kronrod.add(pair.multiply(node.kronrod, CALCULATION_CONTEXT), CALCULATION_CONTEXT)
            node.gauss?.let { gauss = gauss.add(pair.multiply(it, CALCULATION_CONTEXT), CALCULATION_CONTEXT) }
        }
        return Part(
            left,
            right,
            kronrod.multiply(half, CALCULATION_CONTEXT),
            kronrod.subtract(gauss, CALCULATION_CONTEXT).multiply(half, CALCULATION_CONTEXT).abs()
        )
    }

    private class Node(position: String, kronrod: String, gauss: String? = null) {
        val position = BigDecimal(position)
        val kronrod = BigDecimal(kronrod)
        val gauss = gauss?.let(::BigDecimal)
    }

    private val MAXIMUM_TERMS = BigDecimal(CalculationWork.HOME_STEPS)
    private val TWO = BigDecimal(2)
    private val HALF = BigDecimal("0.5")
    private val RESULT_PRECISION = MathContext(14, RoundingMode.HALF_UP)
    private val FIRST_SPLIT = BigDecimal(100)

    /** Aimed at first, because the default tolerance alone would show wrong digits. */
    private val TARGET_ERROR = BigDecimal("1E-10")
    private const val MAXIMUM_SPLITS = 500

    /** Positions left and right of the center on a half length of 1, and their weights in both rules. */
    private val NODES = listOf(
        Node("0.9914553711208126392068546975263285", "0.0229353220105292249637320080589696"),
        Node("0.9491079123427585245261896840478513", "0.0630920926299785532907006631892043", "0.1294849661688696932706114326790820"),
        Node("0.8648644233597690727897127886409262", "0.1047900103222501838398763225415180"),
        Node("0.7415311855993944398638647732807884", "0.1406532597155259187451895905102379", "0.2797053914892766679014677714237796"),
        Node("0.5860872354676911302941448382587296", "0.1690047266392679028265834265985503"),
        Node("0.4058451513773971669066064120769615", "0.1903505780647854099132564024210137", "0.3818300505051189449503697754889751"),
        Node("0.2077849550078984676006894037732449", "0.2044329400752988924141619992346491")
    )
    private val CENTER_KRONROD_WEIGHT = BigDecimal("0.2094821410847278280129991748917143")
    private val CENTER_GAUSS_WEIGHT = BigDecimal("0.4179591836734693877551020408163265")
}
