package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow

/** What an item of the CALC menu asks for on the graph. */
enum class GraphQuestion(val text: String) {
    VALUE(""),
    POINT(""),
    LEFT_BOUND("Left Bound?"),
    RIGHT_BOUND("Right Bound?"),
    GUESS("Guess?"),
    FIRST_CURVE("First curve?"),
    SECOND_CURVE("Second curve?"),
    LOWER_LIMIT("Lower Limit?"),
    UPPER_LIMIT("Upper Limit?");

    val asksCurve: Boolean get() = this == FIRST_CURVE || this == SECOND_CURVE

    /** Whether the graph keeps a line at the answer while the next question is asked. */
    val marksAnswer: Boolean get() = this == LEFT_BOUND || this == RIGHT_BOUND || this == LOWER_LIMIT
}

/**
 * The items of `2nd [CALC]` in TI's order, which depend on the graph type; see [of]. [title] stands in the status line, and [result] beside the answer.
 */
enum class GraphCalculationKind(
    val label: String,
    val title: String?,
    val result: String,
    val questions: List<GraphQuestion>
) {
    VALUE("value", null, "", listOf(GraphQuestion.VALUE)),
    ZERO("zero", "CALC ZERO", "Zero", boundsAndGuess),
    MINIMUM("minimum", "CALC MINIMUM", "Minimum", boundsAndGuess),
    MAXIMUM("maximum", "CALC MAXIMUM", "Maximum", boundsAndGuess),
    INTERSECT(
        "intersect", "CALC INTERSECT", "Intersection",
        listOf(GraphQuestion.FIRST_CURVE, GraphQuestion.SECOND_CURVE, GraphQuestion.GUESS)
    ),
    DERIVATIVE("dy/dx", "CALC DERIVATIVE AT POINT", "dy/dx=", listOf(GraphQuestion.POINT)),
    INTEGRAL(
        "∫f(x)dx", "CALC INTEGRAL OVER INTERVAL", "∫f(x)dx=", listOf(GraphQuestion.LOWER_LIMIT, GraphQuestion.UPPER_LIMIT)
    ),
    DERIVATIVE_OF_Y("dy/dt", "CALC DERIVATIVE AT POINT", "dy/dt=", listOf(GraphQuestion.POINT)),
    DERIVATIVE_OF_X("dx/dt", "CALC DERIVATIVE AT POINT", "dx/dt=", listOf(GraphQuestion.POINT)),
    DERIVATIVE_OF_R("dr/dθ", "CALC DERIVATIVE AT POINT", "dr/dθ=", listOf(GraphQuestion.POINT));

    /** Whether it needs only a few values around one point. */
    val derives: Boolean get() = this == DERIVATIVE || this in ofParameter

    companion object {
        private val ofParameter = setOf(DERIVATIVE_OF_Y, DERIVATIVE_OF_X, DERIVATIVE_OF_R)

        /** The items for the curves of [type]. */
        fun of(type: GraphType): List<GraphCalculationKind> = when (type) {
            GraphType.PARAMETRIC -> listOf(VALUE, DERIVATIVE, DERIVATIVE_OF_Y, DERIVATIVE_OF_X)
            GraphType.POLAR -> listOf(VALUE, DERIVATIVE, DERIVATIVE_OF_R)
            GraphType.FUNCTION, GraphType.SEQUENCE -> entries - ofParameter
        }
    }
}

private val boundsAndGuess get() = listOf(GraphQuestion.LEFT_BOUND, GraphQuestion.RIGHT_BOUND, GraphQuestion.GUESS)

/** What a finished item asks its owner to show and store. Nothing has been stored yet. */
sealed interface GraphOutcome {
    /**
     * The point it found, whose [y] is null where the function has no value. [answer] is for Ans, or null when the
     * item keeps it, and [region] is what an integral fills. On a curve over a range the point belongs to [t], the T or θ
     * there, and [x] can be null too. In POLAR it comes from [r].
     */
    data class Found(
        val x: BigDecimal?,
        val y: BigDecimal?,
        val answer: BigDecimal? = null,
        val region: IntegralShade? = null,
        val t: BigDecimal? = null,
        val r: BigDecimal? = null
    ) : GraphOutcome

    data class Failed(val failure: CalculatorEvaluation.Failure) : GraphOutcome
}

/**
 * One item of the CALC menu with everything it was told and reads. It asks the functions themselves, through the
 * methods of fMin(, solve(, nDeriv( and fnInt(; the [window] only limits where curves are searched for a
 * common point. In PARAMETRIC [curves] are the two rows of a pair. [points] are the bounds or limits and the guess, in the order of the questions.
 */
class GraphCalculation(
    private val kind: GraphCalculationKind,
    private val curves: List<String>,
    private val points: List<BigDecimal>,
    private val window: GraphWindow,
    /** The color of the first curve, which a region keeps. */
    private val ink: Int,
    environment: CalculationSnapshot,
    private val type: GraphType = GraphType.FUNCTION
) {
    private val evaluator = CalculatorExpressionEvaluator(environment)

    /** Only one or a few values of a function that is quick itself are found at once. */
    val mayTakeLong: Boolean
        get() = kind != GraphCalculationKind.VALUE && !kind.derives || curves.any(evaluator::mayTakeLong)

    fun run(work: CalculationWork = CalculationWork(CalculationWork.HOME_STEPS)): GraphOutcome = try {
        val functions = curves.map { Curve(it, work) }
        val curve = functions.first()
        if (type == GraphType.POLAR) curves.single().let { r ->
            onPath(Curve("$r*cos(θ)", work), Curve("$r*sin(θ)", work), curve)
        } else if (type == GraphType.PARAMETRIC) onPath(functions[0], functions[1])
        else when (kind) {
            GraphCalculationKind.VALUE -> found(points[0], curve.valueOrNull(points[0]))
            GraphCalculationKind.ZERO -> {
                val root = guided { low, high, guess -> zero(low, high, guess, curve::valueOrNull) }
                found(root.at, root.residual, root.at)
            }
            GraphCalculationKind.MINIMUM -> extremum { curve.value(it) }.let { found(it, curve.value(it), it) }
            GraphCalculationKind.MAXIMUM -> extremum { curve.value(it).negate() }.let { found(it, curve.value(it), it) }
            GraphCalculationKind.INTERSECT -> intersection(curve, functions[1])
            GraphCalculationKind.DERIVATIVE -> {
                val y = curve.valueOrNull(points[0])
                found(points[0], y, if (y == null) null else slope(points[0], curve::value))
            }
            GraphCalculationKind.INTEGRAL -> {
                val (lower, upper) = points
                val area = integral(lower, upper, curve::value)
                found(upper, curve.value(upper), area, IntegralShade.of(lower, upper, area, ink, curve::valueOrNull))
            }
            GraphCalculationKind.DERIVATIVE_OF_Y, GraphCalculationKind.DERIVATIVE_OF_X, GraphCalculationKind.DERIVATIVE_OF_R ->
                fail(CalculatorError.ARGUMENT)
        }
    } catch (failure: LocatedFailure) {
        // Where a function was being read when it was stopped says nothing about it.
        when (val error = failure.failure.error) {
            CalculatorError.BREAK, CalculatorError.WORK_LIMIT -> failed(error)
            else -> GraphOutcome.Failed(failure.failure)
        }
    } catch (failure: CalculatorEvaluationException) {
        failed(failure.error)
    }

    /** Without both coordinates there is no point, and so no derivative either. */
    private fun onPath(x: Curve, y: Curve, r: Curve? = null): GraphOutcome {
        val at = points[0]
        val left = x.valueOrNull(at)
        val up = y.valueOrNull(at)
        val answer = if (left == null || up == null) null else when (kind) {
            GraphCalculationKind.DERIVATIVE_OF_X -> change(x, at)
            GraphCalculationKind.DERIVATIVE_OF_Y -> change(y, at)
            GraphCalculationKind.DERIVATIVE_OF_R -> change(checkNotNull(r), at)
            GraphCalculationKind.DERIVATIVE -> {
                val run = change(x, at)
                if (run.signum() == 0) fail(CalculatorError.DIVISION_BY_ZERO)
                change(y, at).divide(run, RESULT)
            }
            else -> null
        }
        return GraphOutcome.Found(
            left?.stripTrailingZeros(), up?.stripTrailingZeros(), answer?.stripTrailingZeros(), t = at.stripTrailingZeros(),
            r = r?.valueOrNull(at)?.stripTrailingZeros()
        )
    }

    /**
     * The derivative of one coordinate or of r, which is 0 where nothing but rounding is left of it: that of the values
     * themselves, or that of a T or θ like π, near which the coordinate turns round.
     */
    private fun change(coordinate: Curve, at: BigDecimal): BigDecimal {
        val step = NumericalMethods.DEFAULT_DERIVATIVE_STEP
        val slope = slope(at, coordinate::value)
        val around = listOf(at.subtract(step), at, at.add(step)).map { coordinate.valueOrNull(it) ?: return slope }
        val bend = (around[0] + around[2] - around[1] - around[1]).abs().divide(step.multiply(step), CALCULATION_CONTEXT)
        val rounding = around.maxOf(BigDecimal::abs).divide(step, CALCULATION_CONTEXT).multiply(VALUE_ROUNDING) +
            bend.multiply(at.abs(), CALCULATION_CONTEXT).multiply(POINT_ROUNDING)
        return if (slope.abs() <= rounding) BigDecimal.ZERO else slope
    }

    private fun found(x: BigDecimal, y: BigDecimal?, answer: BigDecimal? = null, region: IntegralShade? = null) =
        GraphOutcome.Found(x.stripTrailingZeros(), y?.stripTrailingZeros(), answer?.stripTrailingZeros(), region)

    /** A failure of the search belongs to the question that started it. */
    private fun failed(error: CalculatorError) =
        GraphOutcome.Failed(CalculatorEvaluation.Failure(error, CalculatorErrorLocation.Entry(0)))

    private inner class Curve(expression: String, work: CalculationWork) {
        private val prepared = evaluator.prepare(expression, work)

        fun value(at: BigDecimal): BigDecimal =
            prepared.evaluate(mapOf(type.variable to CalculatorScalarValue(at))).realOrNull() ?: fail(CalculatorError.DATA_TYPE)

        /** The value, or null where there is none. */
        fun valueOrNull(at: BigDecimal): BigDecimal? = try {
            prepared.evaluate(mapOf(type.variable to CalculatorScalarValue(at))).realOrNull()
        } catch (failure: LocatedFailure) {
            if (failure.failure.error.isUndefinedPoint) null else throw failure
        }
    }

    private inline fun <T> guided(search: (lower: BigDecimal, upper: BigDecimal, guess: BigDecimal) -> T): T {
        val (lower, upper, guess) = points
        if (lower >= upper || guess < lower || guess > upper) fail(CalculatorError.BOUND)
        return search(lower, upper, guess)
    }

    /**
     * The zero nearest to [guess] that the solver finds, with steps that suit the size of the guess and with steps
     * that suit the bounds, whatever their distance is. Without a change of sign the function may still touch zero.
     */
    private fun zero(
        lower: BigDecimal, upper: BigDecimal, guess: BigDecimal, value: (BigDecimal) -> BigDecimal?
    ): ExtremumAndRootMethods.Root {
        val span = upper.subtract(lower)
        val failures = mutableListOf<CalculatorError>()
        fun attempt(search: () -> ExtremumAndRootMethods.Root) = try {
            search()
        } catch (failure: CalculatorEvaluationException) {
            failures += failure.error
            null
        }
        fun distance(root: ExtremumAndRootMethods.Root) = root.at.subtract(guess).abs()
        val near = attempt { ExtremumAndRootMethods.root(guess, lower, upper, value) }
        if (near != null && near.at.compareTo(guess) == 0) return near
        val spread = attempt {
            val share = ExtremumAndRootMethods.root(
                BigDecimal.ZERO, lower.subtract(guess).divide(span, CALCULATION_CONTEXT), upper.subtract(guess).divide(span, CALCULATION_CONTEXT)
            ) { value(guess.add(it.multiply(span), CALCULATION_CONTEXT)) }.at
            val about = guess.add(share.multiply(span), CALCULATION_CONTEXT)
            // Once more close by, for all the digits of the zero itself and not only of its distance.
            val reach = span.multiply(CLOSE_BY)
            val (low, high) = maxOf(lower, about.subtract(reach)) to minOf(upper, about.add(reach))
            ExtremumAndRootMethods.root(about.coerceIn(low, high), low, high, value)
        }
        val margin = span.multiply(SAME_POINT)
        return when {
            near == null -> spread
            spread != null && distance(spread) < distance(near).subtract(margin) -> spread
            else -> near
        } ?: touchingZero(lower, upper, guess, value) ?: fail(
            failures.firstOrNull { it != CalculatorError.NO_SIGN_CHANGE } ?: CalculatorError.NO_SIGN_CHANGE
        )
    }

    /**
     * A zero that only touches the axis: the smallest distance from it around [guess], taken in ever larger parts of
     * the bounds. It counts where the slope changes its sign and the function almost vanishes beside its neighbors.
     */
    private fun touchingZero(
        lower: BigDecimal, upper: BigDecimal, guess: BigDecimal, value: (BigDecimal) -> BigDecimal?
    ): ExtremumAndRootMethods.Root? = TOUCH_PARTS.firstNotNullOfOrNull { part ->
        val reach = upper.subtract(lower).multiply(part)
        val low = maxOf(lower.subtract(guess), reach.negate())
        val high = minOf(upper.subtract(guess), reach)
        fun height(at: BigDecimal) = value(at)?.abs()
        try {
            val lowest = guess.add(
                ExtremumAndRootMethods.minimum(low, high, reach.multiply(TOUCH_TOLERANCE)) {
                    height(guess.add(it, CALCULATION_CONTEXT)) ?: UNDEFINED_HEIGHT
                },
                CALCULATION_CONTEXT
            )
            turningPoint(lowest, guess.add(low), guess.add(high), ::height)?.let { at ->
                val here = height(at)
                val around = listOf(at.subtract(reach.multiply(BESIDE)), at.add(reach.multiply(BESIDE))).map(::height)
                ExtremumAndRootMethods.Root(at, BigDecimal.ZERO)
                    .takeIf { here != null && around.all { it != null && here <= it.multiply(VANISHING) } }
            }
        } catch (_: CalculatorEvaluationException) {
            null
        }
    }

    /**
     * Where the slope of [value] changes its sign close to the minimum [about], which golden-section search only knows
     * to about 7 digits. Null at a bound and wherever else the slope does not say it.
     */
    private fun turningPoint(
        about: BigDecimal, lower: BigDecimal, upper: BigDecimal, value: (BigDecimal) -> BigDecimal?
    ): BigDecimal? {
        val span = upper.subtract(lower)
        val step = span.multiply(CLOSE_BY)
        val width = span.multiply(BESIDE)
        val offset = try {
            ExtremumAndRootMethods.root(
                BigDecimal.ZERO, maxOf(lower.subtract(about), width.negate()), minOf(upper.subtract(about), width)
            ) { near ->
                val at = about.add(near, CALCULATION_CONTEXT)
                val sides = value(at.add(step)) to value(at.subtract(step))
                if (sides.first == null || sides.second == null) null
                else NumericalMethods.derivative(at, step) { checkNotNull(if (it > at) sides.first else sides.second) }
            }.at
        } catch (_: CalculatorEvaluationException) {
            return null
        }
        val at = about.add(offset, CALCULATION_CONTEXT).round(RESULT)
        val height = value(at) ?: return null
        // The digits below those of the slope are chance, so a rounder place that is as low is the better answer.
        val rounder = at.setScale(ROUND_DIGITS - (span.precision() - span.scale()), RoundingMode.HALF_UP)
        return if (rounder in lower..upper && value(rounder).let { it != null && it <= height }) rounder else at
    }

    /**
     * Where [value] is smallest between the bounds, as fMin( sees it. The guess only has to lie between them. A
     * function that keeps falling when it is looked at more closely has a pole there and no extremum.
     */
    private fun extremum(value: (BigDecimal) -> BigDecimal): BigDecimal = guided { lower, upper, _ ->
        val span = upper.subtract(lower)
        val tolerance = minOf(ExtremumAndRootMethods.DEFAULT_EXTREMUM_TOLERANCE, span.multiply(ExtremumAndRootMethods.DEFAULT_EXTREMUM_TOLERANCE))
        // The search is as fine as the size of its numbers, so bounds close together but far from 0 count from the lower one.
        val origin = if (span.multiply(BigDecimal.TEN) < maxOf(lower.abs(), upper.abs())) lower else BigDecimal.ZERO
        var largest = BigDecimal.ZERO
        val at = origin.add(
            ExtremumAndRootMethods.minimum(lower.subtract(origin), upper.subtract(origin), tolerance) { offset ->
                value(origin.add(offset, CALCULATION_CONTEXT)).also { largest = maxOf(largest, it.abs()) }
            },
            CALCULATION_CONTEXT
        )
        val reach = tolerance.multiply(BigDecimal.TEN).add(at.abs().multiply(tolerance))
        val closer = try {
            val offset = ExtremumAndRootMethods.minimum(
                maxOf(lower.subtract(at), reach.negate()), minOf(upper.subtract(at), reach), reach.multiply(CLOSE_BY)
            ) { value(at.add(it, CALCULATION_CONTEXT)) }
            value(at.add(offset, CALCULATION_CONTEXT))
        } catch (failure: LocatedFailure) {
            if (failure.failure.error.isUndefinedPoint) null else throw failure
        }
        val height = value(at)
        if (closer == null || height.subtract(closer) > largest.multiply(HALF)) fail(CalculatorError.SINGULARITY)
        turningPoint(at, lower, upper) { x ->
            try {
                value(x)
            } catch (failure: LocatedFailure) {
                if (failure.failure.error.isUndefinedPoint) null else throw failure
            }
        }?.takeIf { value(it) <= height } ?: at.round(RESULT)
    }

    /** Where the difference of both curves is zero within the window. Curves that run together have no such point. */
    private fun intersection(first: Curve, second: Curve): GraphOutcome {
        val guess = points[0]
        val lower = BigDecimal.valueOf(window.xMin)
        val upper = BigDecimal.valueOf(window.xMax)
        if (guess < lower || guess > upper) fail(CalculatorError.BAD_GUESS)
        val at = zero(lower, upper, guess) { x ->
            first.valueOrNull(x)?.let { height -> second.valueOrNull(x)?.let { height.subtract(it, CALCULATION_CONTEXT) } }
        }.at
        val step = upper.subtract(lower).multiply(BESIDE)
        val together = listOf(at.subtract(step), at.add(step)).all { x ->
            val heights = listOf(first, second).map { it.valueOrNull(x) }
            val (one, other) = heights
            one != null && other != null && one.subtract(other).abs() <= maxOf(one.abs(), other.abs()).multiply(VANISHING)
        }
        if (together) fail(CalculatorError.NO_SIGN_CHANGE)
        return found(at, first.value(at), at)
    }

    /**
     * nDeriv( with its usual step, which TI shows too. A function that changes within that step gives another value
     * for a finer one; the first of two steps that agree is taken then.
     */
    private fun slope(at: BigDecimal, value: (BigDecimal) -> BigDecimal): BigDecimal {
        var failure: LocatedFailure? = null
        val slopes = SLOPE_STEPS.map { step ->
            try {
                NumericalMethods.derivative(at, step, value)
            } catch (undefined: LocatedFailure) {
                if (!undefined.failure.error.isUndefinedPoint) throw undefined
                failure = failure ?: undefined
                null
            }
        }
        val settled = slopes.zipWithNext().firstOrNull { (coarse, fine) ->
            coarse != null && fine != null && coarse.subtract(fine).abs() <= maxOf(coarse.abs(), fine.abs()).multiply(SLOPES_AGREE)
        }
        return (settled?.first ?: slopes[0])?.round(RESULT) ?: throw checkNotNull(failure)
    }

    /** fnInt( with its usual tolerance, which counts for the size of a small region instead of for 1. */
    private fun integral(lower: BigDecimal, upper: BigDecimal, value: (BigDecimal) -> BigDecimal): BigDecimal {
        val span = upper.subtract(lower)
        val height = INSIDE.maxOf { value(lower.add(span.multiply(it), CALCULATION_CONTEXT)).abs() }
        val size = span.abs().multiply(height, CALCULATION_CONTEXT)
        if (size.signum() == 0 || size >= BigDecimal.ONE) {
            return NumericalMethods.integral(lower, upper, NumericalMethods.DEFAULT_INTEGRAL_TOLERANCE, value)
        }
        return NumericalMethods.integral(lower, upper, NumericalMethods.DEFAULT_INTEGRAL_TOLERANCE) {
            value(it).divide(size, CALCULATION_CONTEXT)
        }.multiply(size, RESULT)
    }

    private companion object {
        val RESULT = MathContext(14, RoundingMode.HALF_UP)
        val HALF = BigDecimal("0.5")
        val CLOSE_BY = BigDecimal("1E-6")

        /** Two zeros this near to each other, as a part of the bounds, are one. */
        val SAME_POINT = BigDecimal("1E-9")
        val TOUCH_PARTS = listOf("0.0625", "0.125", "0.25", "0.5", "1").map(::BigDecimal)
        val TOUCH_TOLERANCE = BigDecimal("1E-9")
        val UNDEFINED_HEIGHT = BigDecimal("1E99")

        /** So small beside a neighbor or the whole value that only rounding is left. */
        val VANISHING = BigDecimal("1E-12")
        val BESIDE = BigDecimal("0.001")
        val SLOPE_STEPS = listOf(NumericalMethods.DEFAULT_DERIVATIVE_STEP, BigDecimal("1E-6"), BigDecimal("1E-9"), BigDecimal("1E-12"))
        val SLOPES_AGREE = BigDecimal("0.01")

        /** What a value of a function, and a number with 14 digits, may be off by as a part of it. */
        val VALUE_ROUNDING = BigDecimal("1E-15")
        val POINT_ROUNDING = BigDecimal("1E-13")

        /** Decimals that a place between bounds of the size of 1 is tried with. */
        const val ROUND_DIGITS = 11
        val INSIDE = listOf("0.1", "0.3", "0.5", "0.7", "0.9").map(::BigDecimal)
    }
}
