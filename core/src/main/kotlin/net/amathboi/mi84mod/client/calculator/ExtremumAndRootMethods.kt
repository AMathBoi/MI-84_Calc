package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * The methods behind fMin(, fMax(, solve( and the Numeric Solver. Like [NumericalMethods] they only
 * ask for values; limiting and stopping that work is up to the expression. Evidence and limits:
 * docs/reference/numerical-solving.md.
 */
internal object ExtremumAndRootMethods {
    val DEFAULT_EXTREMUM_TOLERANCE = BigDecimal("0.00001")
    val DEFAULT_LOWER_BOUND = BigDecimal("-1E99")
    val DEFAULT_UPPER_BOUND = BigDecimal("1E99")

    /**
     * Where [value] is smallest between [lower] and [upper] as golden-section search sees it. With
     * several minima it finds one of them, and near an end it stays just inside, as TI does.
     */
    fun minimum(
        lower: BigDecimal,
        upper: BigDecimal,
        tolerance: BigDecimal,
        value: (BigDecimal) -> BigDecimal
    ): BigDecimal {
        if (lower >= upper) fail(CalculatorError.BOUND)
        if (tolerance.signum() <= 0) fail(CalculatorError.DOMAIN)
        var low = lower
        var high = upper
        var best = low.add(GOLDEN.multiply(high.subtract(low, TI_DIGITS), TI_DIGITS), TI_DIGITS)
        var bestValue = value(best).round(TI_DIGITS)
        repeat(MAXIMUM_GOLDEN_STEPS) {
            val middle = low.add(high, TI_DIGITS).divide(TWO, TI_DIGITS)
            val smallest = EXTREMUM_PRECISION.multiply(best.abs(), TI_DIGITS)
                .add(tolerance.divide(THREE, TI_DIGITS), TI_DIGITS)
            val left = high.subtract(low, TI_DIGITS).divide(TWO, TI_DIGITS)
            if (best.subtract(middle, TI_DIGITS).abs() <= smallest.multiply(TWO).subtract(left, TI_DIGITS)) return best
            val step = GOLDEN.multiply((if (best >= middle) low else high).subtract(best, TI_DIGITS), TI_DIGITS)
            val moved = if (step.abs() >= smallest) step else if (step.signum() < 0) smallest.negate() else smallest
            val next = best.add(moved, TI_DIGITS)
            val nextValue = value(next).round(TI_DIGITS)
            if (nextValue <= bestValue) {
                if (next >= best) low = best else high = best
                best = next
                bestValue = nextValue
            } else {
                if (next < best) low = next else high = next
            }
        }
        fail(CalculatorError.ITERATIONS)
    }

    /** A root to 14 digits and what the expression still differs from zero there. */
    data class Root(val at: BigDecimal, val residual: BigDecimal)

    /** A sample; null where the expression has no real value. */
    private class Point(val at: BigDecimal, val value: BigDecimal?)

    /** How far the search has come on one side. [defined] is the last sample there with a value. */
    private class Side(var last: Point) {
        var defined = last.takeIf { it.value != null }

        fun advance(next: Point) {
            last = next
            if (next.value != null) defined = next
        }
    }

    /**
     * The root of [value] nearest to [guess] that a change of sign or an exact zero shows, looking
     * outwards from the guess to both bounds. A change of sign alone is never a root: at a pole or a
     * jump the values around it do not shrink. [value] returns null where it is undefined.
     */
    fun root(
        guess: BigDecimal,
        lower: BigDecimal,
        upper: BigDecimal,
        value: (BigDecimal) -> BigDecimal?
    ): Root {
        fun point(at: BigDecimal) = Point(at, value(at))
        val start = point(guess)
        if (start.value?.signum() == 0) return Root(guess, BigDecimal.ZERO)
        val above = Side(start)
        val below = Side(start)
        var undefined = start.value == null
        var failure: CalculatorError? = null
        distances(guess).forEachIndexed { step, distance ->
            // The upper side comes first, so it also wins when both roots are equally near.
            val nexts = listOfNotNull(
                (above to minOf(guess.add(distance, WORKING), upper)).takeIf { above.last.at < upper },
                (below to maxOf(guess.subtract(distance, WORKING), lower)).takeIf { below.last.at > lower }
            ).map { (side, at) -> side to point(at) }
            if (nexts.isEmpty()) return@forEachIndexed
            undefined = undefined && nexts.all { (_, next) -> next.value == null }
            if (undefined && step + 1 == UNDEFINED_STEPS) fail(CalculatorError.BAD_GUESS)
            val roots = nexts.mapNotNull { (side, next) ->
                try {
                    rootBetween(side, next, value)
                } catch (failed: CalculatorEvaluationException) {
                    // A pole or jump does not hide a root farther away, but it is what is reported without one.
                    if (failed.error !in UNSETTLED) throw failed
                    failure = failure ?: failed.error
                    null
                } finally {
                    side.advance(next)
                }
            }
            roots.minByOrNull { it.at.subtract(guess).abs() }?.let { return it }
        }
        fail(if (undefined) CalculatorError.BAD_GUESS else failure ?: CalculatorError.NO_SIGN_CHANGE)
    }

    /** Growing distances from the guess, on round numbers so that simple roots are met exactly. */
    private fun distances(guess: BigDecimal): Sequence<BigDecimal> {
        val magnitude = if (guess.signum() == 0) 0 else guess.precision() - guess.scale() - 1
        return (magnitude - FIRST_DISTANCE..MAXIMUM_MAGNITUDE).asSequence().flatMap { power ->
            DISTANCE_STEPS.asSequence().map { it.scaleByPowerOfTen(power) }
        }
    }

    /** The root between the end of [side] and its neighbour [next], or null when their signs show none. */
    private fun rootBetween(side: Side, next: Point, value: (BigDecimal) -> BigDecimal?): Root? {
        val nextValue = next.value ?: return null
        if (nextValue.signum() == 0) return Root(next.at, BigDecimal.ZERO)
        val previous = side.defined ?: return null
        if (previous.value!!.signum() == nextValue.signum()) return null
        // The sign changed across a sample without a value.
        if (previous !== side.last) fail(CalculatorError.SINGULARITY)
        return refine(previous, next, maxOf(previous.value.abs(), nextValue.abs()), value)
    }

    /**
     * Narrows a change of sign with secant steps and, whenever those stop paying off, by halving.
     * It ends far below the 14 digits shown, so that a steep root still differs from a jump.
     */
    private fun refine(first: Point, second: Point, scale: BigDecimal, value: (BigDecimal) -> BigDecimal?): Root {
        var a = first
        var b = second
        if (a.at.signum() * b.at.signum() < 0) {
            // Zero can only be approached forever, so it is tried at once.
            val zero = Point(BigDecimal.ZERO, value(BigDecimal.ZERO))
            if (zero.value?.signum() == 0) return Root(BigDecimal.ZERO, BigDecimal.ZERO)
            if (zero.value != null) if (zero.value.signum() == a.value!!.signum()) a = zero else b = zero
        }
        var halve = false
        repeat(MAXIMUM_ROOT_STEPS) {
            val width = b.at.subtract(a.at, WORKING).abs()
            if (width <= maxOf(a.at.abs(), b.at.abs()).multiply(ROOT_PRECISION, WORKING)) {
                return settled(a, b, scale)
            }
            val middle = middle(a.at, b.at)
            val target = secant(a, b).takeUnless { halve } ?: middle
            val next = (listOf(target, middle) + NEARBY.map { a.at.add(b.at.subtract(a.at).multiply(it), WORKING) })
                .asSequence().filter { it.signum() != 0 }.map { Point(it, value(it)) }.firstOrNull { it.value != null }
                ?: fail(CalculatorError.SINGULARITY)
            if (next.value!!.signum() == 0) return Root(centered(next.at, value).round(RESULT), BigDecimal.ZERO)
            if (next.value.signum() == a.value!!.signum()) a = next else b = next
            halve = b.at.subtract(a.at, WORKING).abs() > width.multiply(HALF)
        }
        fail(CalculatorError.ITERATIONS)
    }

    /**
     * Functions round tiny values to zero, so a zero may lie anywhere in a short stretch of zeros;
     * the root is in the middle of it. A single zero and a long stretch are left as they are.
     */
    private fun centered(zero: BigDecimal, value: (BigDecimal) -> BigDecimal?): BigDecimal {
        fun isZero(at: BigDecimal) = value(at)?.signum() == 0
        fun neighbours(distance: BigDecimal) = zero.multiply(distance, WORKING).let { zero.subtract(it) to zero.add(it) }
        val (nearLeft, nearRight) = neighbours(SHORTEST_STRETCH)
        if (!isZero(nearLeft) && !isZero(nearRight)) return zero
        val (farLeft, farRight) = neighbours(LONGEST_STRETCH)
        if (isZero(farLeft) || isZero(farRight)) return zero
        fun edge(outside: BigDecimal): BigDecimal {
            var inside = zero
            var beyond = outside
            repeat(EDGE_STEPS) {
                val middle = inside.add(beyond, WORKING).divide(TWO, WORKING)
                if (isZero(middle)) inside = middle else beyond = middle
            }
            return inside
        }
        return edge(farLeft).add(edge(farRight), WORKING).divide(TWO, WORKING)
    }

    /** The end nearer to zero, if both are small enough for a continuous expression. */
    private fun settled(a: Point, b: Point, scale: BigDecimal): Root {
        val (near, far) = listOf(a, b).sortedBy { it.value!!.abs() }
        if (far.value!!.abs() > scale.multiply(ROOT_SIZE)) fail(CalculatorError.SINGULARITY)
        val negligible = near.value!!.abs() <= scale.multiply(NEGLIGIBLE)
        return Root(near.at.round(RESULT), if (negligible) BigDecimal.ZERO else near.value)
    }

    /**
     * Where the straight line through both ends is zero, moved a little beyond it. Without that the
     * same end would move every time, and the other would never come closer.
     */
    private fun secant(a: Point, b: Point): BigDecimal? {
        val rise = b.value!!.subtract(a.value, WORKING)
        val width = b.at.subtract(a.at, WORKING)
        val zero = a.at.subtract(a.value!!.multiply(width.divide(rise, WORKING), WORKING), WORKING)
        val margin = maxOf(a.at.abs(), b.at.abs()).multiply(ROOT_MARGIN, WORKING)
        val toFarther = if (a.value.abs() < b.value.abs()) width.signum() else -width.signum()
        val moved = zero.add(if (toFarther > 0) margin else margin.negate(), WORKING)
        return moved.takeIf { it > minOf(a.at, b.at) && it < maxOf(a.at, b.at) }
    }

    /** Halves the distance, or the number of digits when the ends are of very different size. */
    private fun middle(a: BigDecimal, b: BigDecimal): BigDecimal {
        val smaller = minOf(a.abs(), b.abs())
        val larger = maxOf(a.abs(), b.abs())
        if (a.signum() != b.signum() || larger < smaller.multiply(WIDE_RATIO)) {
            return a.add(b, WORKING).divide(TWO, WORKING)
        }
        val size = smaller.multiply(larger, WORKING).sqrt(TI_DIGITS)
        return if (a.signum() < 0) size.negate() else size
    }

    private val WORKING = CALCULATION_CONTEXT
    private val TI_DIGITS = MathContext(14, RoundingMode.HALF_UP)
    private val RESULT = TI_DIGITS
    private val TWO = BigDecimal(2)
    private val THREE = BigDecimal(3)
    private val HALF = BigDecimal("0.5")

    /** (3-√5)/2 */
    private val GOLDEN = BigDecimal("0.38196601125011")

    /** The square root of the 14-digit rounding error: a minimum is not sharper than this. */
    private val EXTREMUM_PRECISION = BigDecimal("1E-7")
    private const val MAXIMUM_GOLDEN_STEPS = 5_000

    private val DISTANCE_STEPS = listOf("1", "1.5", "2", "3", "4", "5", "6", "8").map(::BigDecimal)

    /** The first distance is this many powers of ten below the guess. */
    private const val FIRST_DISTANCE = 3
    private const val MAXIMUM_MAGNITUDE = 99

    /** Neighbours on each side that must be undefined with the guess before it is refused. */
    private const val UNDEFINED_STEPS = 8
    private val UNSETTLED = setOf(CalculatorError.SINGULARITY, CalculatorError.ITERATIONS)
    private const val MAXIMUM_ROOT_STEPS = 300
    private val ROOT_PRECISION = BigDecimal("1E-28")
    private val ROOT_MARGIN = BigDecimal("1E-29")

    /** Values this much smaller than those around the change of sign show that it is a root. */
    private val ROOT_SIZE = BigDecimal("1E-6")
    private val SHORTEST_STRETCH = BigDecimal("1E-14")
    private val LONGEST_STRETCH = BigDecimal("1E-9")
    private const val EDGE_STEPS = 24
    private val NEGLIGIBLE = BigDecimal("1E-12")
    private val WIDE_RATIO = BigDecimal(100)
    private val NEARBY = listOf("0.38", "0.62", "0.21", "0.83").map(::BigDecimal)
}
