package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.BigInteger

/**
 * The calculator's own generator: SplitMix64, whose whole [state] is one number. It shares nothing with
 * the game's random numbers and does not reproduce TI's sequence. An evaluation draws from its own copy,
 * and only the owner of a committed result stores the state it ended with.
 */
internal class CalculatorRandom(state: Long) {
    var state = state
        private set

    private fun next(): Long {
        state += INCREMENT
        return mix(state)
    }

    /** Between 0 and 1, never either of them. */
    fun unit(): Double = ((next() ushr 12) + 0.5) * UNIT_STEP

    /** A whole number from 0 until [bound], each equally likely. */
    fun below(bound: Long): Long {
        while (true) {
            val drawn = next() ushr 1
            val result = drawn % bound
            // The last, incomplete run of [bound] numbers would favor small results.
            if (drawn - result + (bound - 1) >= 0) return result
        }
    }

    /** Standard normal by Box and Muller. It always takes two draws, so nothing is kept between calls. */
    fun normal(): Double {
        val radius = StrictMath.sqrt(-2.0 * StrictMath.log(unit()))
        return radius * StrictMath.cos(2.0 * Math.PI * unit())
    }

    companion object {
        private const val INCREMENT = -0x61c8864680b583ebL
        private const val UNIT_STEP = 1.0 / (1L shl 52)

        /** What a new calculator starts with and what `0→rand` restores. */
        val INITIAL_STATE = stateFor(BigDecimal.ZERO)

        /** The state that `seed→rand` sets. As on the reference, only the size of its whole part counts. */
        fun stateFor(seed: BigDecimal): Long =
            seed.toBigInteger().abs().toByteArray().fold(0L) { state, byte -> mix(state + INCREMENT + byte) }

        /**
         * The generator for the value of [expression] at [x] on a screen. It depends on nothing else but
         * [state], so drawing the same screen again, in any order or thread, shows the same values.
         */
        fun forSample(state: Long, expression: String, x: Double): CalculatorRandom =
            CalculatorRandom(mix(mix(state + expression.hashCode()) + (x + 0.0).toRawBits()))

        private fun mix(value: Long): Long {
            var mixed = value
            mixed = (mixed xor (mixed ushr 30)) * -0x40a7b892e31b1a47L
            mixed = (mixed xor (mixed ushr 27)) * -0x6b2fb644ecceee15L
            return mixed xor (mixed ushr 31)
        }
    }
}

/**
 * `rand`, randInt(, randNorm(, randBin(, randIntNoRep( and the elements of randM(. Every argument is checked before the first
 * draw, and each value drawn is a step of the evaluation's work.
 */
internal class RandomFunctions(private val random: CalculatorRandom, private val work: CalculationWork) {
    fun number(): BigDecimal {
        work.step()
        return BigDecimal.valueOf(random.unit())
    }

    /** One element of randM(, a whole number from -9 to 9. */
    fun matrixElement(): BigDecimal {
        work.step()
        return BigDecimal.valueOf(random.below(MATRIX_ELEMENTS) - LARGEST_MATRIX_ELEMENT)
    }

    /** One value of a function whose last argument, the count of a list, is left out. */
    fun value(function: CalculatorFunction, arguments: List<BigDecimal>): BigDecimal = source(function, arguments)()

    fun list(function: CalculatorFunction, arguments: List<BigDecimal>): CalculatorListValue {
        val values = when (function) {
            CalculatorFunction.RANDOM_LIST -> repeat(arguments[0], ::number)
            CalculatorFunction.RANDOM_INTEGERS_WITHOUT_REPETITION -> distinctIntegers(arguments)
            else -> source(function, arguments.take(2)).let { repeat(arguments[2], it) }
        }
        return CalculatorListValue(values.map { CalculatorScalarValue(it) })
    }

    private fun source(function: CalculatorFunction, arguments: List<BigDecimal>): () -> BigDecimal {
        val (first, second) = arguments
        return when (function) {
            CalculatorFunction.RANDOM_INTEGER -> {
                val range = range(first, second);
                {
                    work.step()
                    BigDecimal.valueOf(range.first + random.below(size(range)))
                }
            }
            CalculatorFunction.RANDOM_NORMAL -> {
                {
                    work.step()
                    first.add(second.multiply(BigDecimal.valueOf(random.normal()), CALCULATION_CONTEXT), CALCULATION_CONTEXT)
                }
            }
            CalculatorFunction.RANDOM_BINOMIAL -> {
                val trials = positiveInteger(first)
                if (second.signum() < 0 || second > BigDecimal.ONE) fail(CalculatorError.DOMAIN)
                val probability = second.toDouble();
                { BigDecimal.valueOf(successes(trials, probability)) }
            }
            else -> error("Not a random function: ${function.storage}")
        }
    }

    /** Every trial is work, so a huge number of them ends as TOO LONG instead of running on. */
    private fun successes(trials: BigInteger, probability: Double): Long {
        var remaining = trials
        var successes = 0L
        while (remaining.signum() > 0) {
            val part = remaining.min(TRIALS_AT_ONCE).toLong()
            for (trial in 0 until part) {
                work.step()
                if (random.unit() < probability) successes++
            }
            remaining -= BigInteger.valueOf(part)
        }
        return successes
    }

    /**
     * The first places of a shuffled interval. Only places that were swapped are remembered, so a large
     * interval takes no more memory than the list.
     */
    private fun distinctIntegers(arguments: List<BigDecimal>): List<BigDecimal> {
        val range = range(arguments[0], arguments[1])
        val size = size(range)
        val requested = arguments.getOrNull(2) ?: BigDecimal.valueOf(size)
        if (requested > BigDecimal.valueOf(size)) fail(CalculatorError.DOMAIN)
        val count = listLength(requested)
        val moved = HashMap<Long, Long>()
        return List(count) { place ->
            work.step()
            val chosen = place + random.below(size - place)
            val offset = moved[chosen] ?: chosen
            moved[chosen] = moved[place.toLong()] ?: place.toLong()
            BigDecimal.valueOf(range.first + offset)
        }
    }

    private fun repeat(count: BigDecimal, draw: () -> BigDecimal): List<BigDecimal> = List(listLength(count)) { draw() }

    private fun listLength(count: BigDecimal): Int {
        val length = positiveInteger(count)
        if (length > MAXIMUM_LENGTH) fail(CalculatorError.INVALID_DIMENSION)
        return length.toInt()
    }

    private fun positiveInteger(value: BigDecimal): BigInteger =
        integer(value).also { if (it.signum() <= 0) fail(CalculatorError.DOMAIN) }

    private fun integer(value: BigDecimal): BigInteger {
        if (!RealScalarFunctions.isInteger(value)) fail(CalculatorError.DOMAIN)
        return value.toBigInteger()
    }

    /** Both ends belong to the interval, and either may be given first. */
    private fun range(first: BigDecimal, second: BigDecimal): LongRange {
        val ends = listOf(first, second).map { end ->
            integer(end).also { if (it.abs() > LARGEST_END) fail(CalculatorError.UNSUPPORTED_VALUE) }.toLong()
        }
        return ends.min()..ends.max()
    }

    private fun size(range: LongRange): Long = range.last - range.first + 1

    private companion object {
        /** Keeps the size of an interval within a Long. TI itself holds 14 digits. */
        val LARGEST_END: BigInteger = BigInteger.TEN.pow(18)
        const val LARGEST_MATRIX_ELEMENT = 9L
        const val MATRIX_ELEMENTS = 2 * LARGEST_MATRIX_ELEMENT + 1
        val MAXIMUM_LENGTH: BigInteger = BigInteger.valueOf(CalculatorListValue.MAX_LIST_LENGTH.toLong())
        val TRIALS_AT_ONCE: BigInteger = BigInteger.valueOf(1L shl 40)
    }
}
