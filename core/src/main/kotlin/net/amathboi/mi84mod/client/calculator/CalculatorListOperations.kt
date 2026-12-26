package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext

/** Pure list operations. Menu routing and list-editor presentation deliberately do not live here. */
object CalculatorListOperations {
    private val mc = MathContext.DECIMAL128

    fun dimension(list: CalculatorListValue): BigDecimal = BigDecimal.valueOf(list.dimension.toLong())

    /**
     * A list of [calculate] for each element. Every operand is a number, which stands beside all of them, or a
     * real list; the lists have to be equally long and not empty. Each element is a step of [work].
     */
    internal fun elementwise(
        operands: List<CalculatorValue>,
        work: CalculationWork,
        calculate: (List<CalculatorScalarValue>) -> CalculatorScalarValue
    ): CalculatorListValue {
        val lists = operands.filterIsInstance<CalculatorListValue>()
        if (operands.any { it !is CalculatorListValue && it !is CalculatorScalarValue }) fail(CalculatorError.DATA_TYPE)
        val dimension = lists.first().dimension
        if (lists.any { it.dimension != dimension }) fail(CalculatorError.DIMENSION_MISMATCH)
        if (dimension == 0) fail(CalculatorError.INVALID_DIMENSION)
        if (lists.any { it.hasComplexValues } || operands.any { (it as? CalculatorScalarValue)?.imaginary != null }) {
            fail(CalculatorError.UNSUPPORTED_LIST)
        }
        return CalculatorListValue(List(dimension) { position ->
            work.step()
            calculate(operands.map { (it as? CalculatorListValue)?.values?.get(position) ?: it as CalculatorScalarValue })
                .also { if (it.imaginary != null) fail(CalculatorError.UNSUPPORTED_LIST) }
        })
    }

    fun sequence(start: BigDecimal, end: BigDecimal, step: BigDecimal = BigDecimal.ONE): CalculatorListValue {
        require(step.compareTo(BigDecimal.ZERO) != 0) { "Invalid step" }
        require((end - start).signum() == 0 || (end - start).signum() == step.signum()) { "Invalid step" }
        val result = mutableListOf<CalculatorScalarValue>()
        var current = start
        while ((step.signum() > 0 && current <= end) || (step.signum() < 0 && current >= end)) {
            if (result.size == CalculatorListValue.MAX_LIST_LENGTH) fail(CalculatorError.INVALID_DIMENSION)
            result += CalculatorScalarValue(current)
            current = current.add(step, mc)
        }
        return CalculatorListValue(result)
    }

    fun cumulativeSum(list: CalculatorListValue): CalculatorListValue {
        requireReal(list)
        var sum = BigDecimal.ZERO
        return CalculatorListValue(list.values.map { value ->
            sum = sum.add(value.real, mc)
            CalculatorScalarValue(sum)
        })
    }

    fun deltaList(list: CalculatorListValue): CalculatorListValue {
        requireReal(list)
        return CalculatorListValue(list.values.zipWithNext { left, right ->
            CalculatorScalarValue(right.real.subtract(left.real, mc))
        })
    }

    fun augment(first: CalculatorListValue, second: CalculatorListValue): CalculatorListValue {
        if (first.dimension + second.dimension > CalculatorListValue.MAX_LIST_LENGTH) fail(CalculatorError.INVALID_DIMENSION)
        return CalculatorListValue(first.values + second.values)
    }

    fun sortAscending(list: CalculatorListValue): CalculatorListValue {
        requireReal(list)
        return CalculatorListValue(list.values.sortedBy { it.real })
    }

    fun sortDescending(list: CalculatorListValue): CalculatorListValue {
        requireReal(list)
        return CalculatorListValue(list.values.sortedByDescending { it.real })
    }

    /** Sorts the primary list and applies the same permutation to every dependent list. */
    fun sortTogether(lists: List<CalculatorListValue>, ascending: Boolean): List<CalculatorListValue> {
        require(lists.isNotEmpty()) { "A list is required" }
        lists.forEach(::requireReal)
        val dimension = lists.first().dimension
        require(lists.all { it.dimension == dimension }) { "Invalid dimension" }
        val indices = lists.first().values.indices.sortedWith { left, right ->
            val comparison = lists.first().values[left].real.compareTo(lists.first().values[right].real)
            if (ascending) comparison else -comparison
        }
        return lists.map { list -> CalculatorListValue(indices.map(list.values::get)) }
    }

    fun sum(list: CalculatorListValue): BigDecimal = elements(list).fold(BigDecimal.ZERO) { a, b -> a.add(b, mc) }
    fun product(list: CalculatorListValue): BigDecimal = elements(list).fold(BigDecimal.ONE) { a, b -> a.multiply(b, mc) }
    fun minimum(list: CalculatorListValue): BigDecimal = elements(list).min()
    fun maximum(list: CalculatorListValue): BigDecimal = elements(list).max()

    /** The elements from place [start] to [end], both counted from 1. */
    fun range(list: CalculatorListValue, start: BigDecimal, end: BigDecimal?): CalculatorListValue {
        if (listOfNotNull(start, end).any { !RealScalarFunctions.isInteger(it) } || start.signum() <= 0) fail(CalculatorError.DOMAIN)
        val last = end ?: dimension(list)
        if (start > last || last > dimension(list)) fail(CalculatorError.INVALID_DIMENSION)
        return CalculatorListValue(list.values.subList(start.toInt() - 1, last.toInt()))
    }

    /** With [frequencies], each element counts as often as the number beside it says, which may be a fraction. */
    fun mean(list: CalculatorListValue, frequencies: CalculatorListValue? = null): BigDecimal {
        val values = weighted(list, frequencies)
        if (values.any { it.count.signum() < 0 }) fail(CalculatorError.STAT)
        return average(values)
    }

    fun median(list: CalculatorListValue, frequencies: CalculatorListValue? = null): BigDecimal {
        val values = weighted(list, frequencies)
        if (values.any { it.count.signum() < 0 }) fail(CalculatorError.DOMAIN)
        val counted = values.filter { it.count.signum() > 0 }.sortedBy { it.value }
        if (counted.isEmpty()) fail(CalculatorError.STAT)
        val half = total(counted).divide(TWO, mc)
        var passed = BigDecimal.ZERO
        counted.forEachIndexed { index, element ->
            passed = passed.add(element.count, mc)
            if (passed > half) return element.value
            if (passed.compareTo(half) == 0) return element.value.add(counted[index + 1].value, mc).divide(TWO, mc)
        }
        error("Half of the elements are never passed")
    }

    /** Of a sample: the reference divides by the count less one, which has no value for a single element. */
    fun variance(list: CalculatorListValue, frequencies: CalculatorListValue? = null): BigDecimal {
        val values = weighted(list, frequencies)
        if (values.any { it.count.signum() < 0 }) fail(CalculatorError.STAT)
        if (values.any { !RealScalarFunctions.isInteger(it.count) }) fail(CalculatorError.DOMAIN)
        val average = average(values)
        val others = total(values).subtract(BigDecimal.ONE, mc)
        if (others.signum() == 0) fail(CalculatorError.DOMAIN)
        return values.fold(BigDecimal.ZERO) { sum, (value, count) ->
            sum.add(value.subtract(average, mc).pow(2, mc).multiply(count, mc), mc)
        }.divide(others, mc)
    }

    private data class Counted(val value: BigDecimal, val count: BigDecimal)

    private fun weighted(list: CalculatorListValue, frequencies: CalculatorListValue?): List<Counted> {
        val values = elements(list)
        if (frequencies == null) return values.map { Counted(it, BigDecimal.ONE) }
        if (frequencies.dimension != list.dimension) fail(CalculatorError.DIMENSION_MISMATCH)
        return values.zip(elements(frequencies), ::Counted)
    }

    private fun total(values: List<Counted>): BigDecimal = values.fold(BigDecimal.ZERO) { sum, it -> sum.add(it.count, mc) }

    private fun average(values: List<Counted>): BigDecimal {
        val total = total(values)
        if (total.signum() == 0) fail(CalculatorError.DIVISION_BY_ZERO)
        return values.fold(BigDecimal.ZERO) { sum, (value, count) -> sum.add(value.multiply(count, mc), mc) }.divide(total, mc)
    }

    private val TWO = BigDecimal("2")

    private fun elements(list: CalculatorListValue): List<BigDecimal> {
        requireReal(list)
        if (list.dimension == 0) fail(CalculatorError.INVALID_DIMENSION)
        return list.values.map { it.real }
    }
    private fun requireReal(list: CalculatorListValue) {
        require(!list.hasComplexValues) { "Complex list unsupported" }
    }
}
