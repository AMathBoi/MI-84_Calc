package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Matrix arithmetic for one evaluation. The shape of a result is checked before anything is allocated for
 * it, and every row operation and every element of a product counts in the evaluation's [work].
 *
 * Steps are rounded to 50 digits and results to the engine's 34. Elimination makes a difference zero
 * when it is at most 10⁻¹² of the larger of the two numbers it comes from: such a rest is what rounding
 * leaves of a dependent row. That is the only rule for calling a matrix singular.
 */
internal class CalculatorMatrixOperations(private val work: CalculationWork) {
    fun add(left: CalculatorMatrixValue, right: CalculatorMatrixValue): CalculatorMatrixValue =
        combined(left, right) { a, b -> a.add(b, CALCULATION_CONTEXT) }

    fun subtract(left: CalculatorMatrixValue, right: CalculatorMatrixValue): CalculatorMatrixValue =
        combined(left, right) { a, b -> a.subtract(b, CALCULATION_CONTEXT) }

    fun scaled(matrix: CalculatorMatrixValue, factor: BigDecimal): CalculatorMatrixValue =
        matrix.mapped { it.multiply(factor, CALCULATION_CONTEXT) }

    /** Whether both hold the same numbers; matrices of different sizes cannot be compared. */
    fun equal(left: CalculatorMatrixValue, right: CalculatorMatrixValue): Boolean {
        requireSameSize(left, right)
        return left.cells.indices.all { left.cells[it].compareTo(right.cells[it]) == 0 }
    }

    fun multiply(left: CalculatorMatrixValue, right: CalculatorMatrixValue): CalculatorMatrixValue {
        if (left.columns != right.rows) fail(CalculatorError.DIMENSION_MISMATCH)
        return built(left.rows, right.columns) { row, column ->
            stepAcross(left.columns)
            var sum = BigDecimal.ZERO
            var largest = BigDecimal.ZERO
            for (inner in 1..left.columns) {
                val term = left[row, inner].multiply(right[inner, column], WORKING_CONTEXT)
                sum = sum.add(term, WORKING_CONTEXT)
                largest = largest.max(term.abs())
            }
            if (isNegligible(sum, largest, ROUNDING_REST)) BigDecimal.ZERO else rounded(sum)
        }
    }

    /** By repeated squaring. TI takes whole powers from 0 to 255, and -1 for the inverse. */
    fun power(matrix: CalculatorMatrixValue, exponent: BigDecimal): CalculatorMatrixValue {
        val isInverse = exponent.compareTo(BigDecimal.ONE.negate()) == 0
        if (!isInverse && (exponent.signum() < 0 || exponent > LARGEST_POWER || !RealScalarFunctions.isInteger(exponent))) {
            fail(CalculatorError.DOMAIN)
        }
        requireSquare(matrix)
        if (isInverse) return inverse(matrix)
        var remaining = exponent.toInt()
        if (remaining == 0) return identity(matrix.rows)
        var square = matrix
        var result: CalculatorMatrixValue? = null
        while (true) {
            if (remaining % 2 == 1) result = result?.let { multiply(it, square) } ?: square
            remaining /= 2
            if (remaining == 0) return checkNotNull(result)
            square = multiply(square, square)
        }
    }

    fun determinant(matrix: CalculatorMatrixValue): BigDecimal {
        requireSquare(matrix)
        val rows = rowsOf(matrix)
        var product = BigDecimal.ONE
        for (column in rows.indices) {
            val pivot = pivotRow(rows, column, from = column) ?: return BigDecimal.ZERO
            if (pivot != column) {
                rows.swap(pivot, column)
                product = product.negate()
            }
            product = product.multiply(rows[column][column], WORKING_CONTEXT)
            normalize(rows[column], column)
            for (row in column + 1 until rows.size) eliminate(rows[row], rows[column], column)
        }
        return rounded(product)
    }

    private fun inverse(matrix: CalculatorMatrixValue): CalculatorMatrixValue {
        val size = matrix.rows
        // The identity beside the matrix only collects the steps, so only ordinary rounding is removed from it.
        val rows = Array(size) { row ->
            Array(2 * size) { column ->
                if (column < size) matrix[row + 1, column + 1] else if (column - size == row) BigDecimal.ONE else BigDecimal.ZERO
            }
        }
        for (column in 0 until size) {
            val pivot = pivotRow(rows, column, from = column) ?: fail(CalculatorError.SINGULAR_MATRIX)
            rows.swap(pivot, column)
            normalize(rows[column], column)
            for (row in rows.indices) if (row != column) eliminate(rows[row], rows[column], column, coefficients = size)
        }
        return built(size, size) { row, column -> rounded(rows[row - 1][size + column - 1]) }
    }

    /** ref( and, when [reduced], rref(. TI refuses matrices with more rows than columns. */
    fun rowEchelon(matrix: CalculatorMatrixValue, reduced: Boolean): CalculatorMatrixValue {
        if (matrix.rows > matrix.columns) fail(CalculatorError.INVALID_DIMENSION)
        val rows = rowsOf(matrix)
        var next = 0
        for (column in 0 until matrix.columns) {
            if (next == rows.size) break
            val pivot = pivotRow(rows, column, from = next) ?: continue
            rows.swap(pivot, next)
            normalize(rows[next], column)
            for (row in (if (reduced) 0 else next + 1) until rows.size) {
                if (row != next) eliminate(rows[row], rows[next], column)
            }
            next++
        }
        return built(matrix.rows, matrix.columns) { row, column -> rounded(rows[row - 1][column - 1]) }
    }

    fun transposed(matrix: CalculatorMatrixValue): CalculatorMatrixValue =
        built(matrix.columns, matrix.rows) { row, column -> matrix[column, row] }

    /** The columns of [right] after those of [left]. */
    fun augmented(left: CalculatorMatrixValue, right: CalculatorMatrixValue): CalculatorMatrixValue {
        if (left.rows != right.rows) fail(CalculatorError.DIMENSION_MISMATCH)
        return built(left.rows, left.columns + right.columns) { row, column ->
            if (column <= left.columns) left[row, column] else right[row, column - left.columns]
        }
    }

    /** Running totals down each column. */
    fun cumulativeSum(matrix: CalculatorMatrixValue): CalculatorMatrixValue {
        val totals = Array(matrix.columns) { BigDecimal.ZERO }
        return built(matrix.rows, matrix.columns) { row, column ->
            totals[column - 1].add(matrix[row, column], CALCULATION_CONTEXT).also { totals[column - 1] = it }
        }
    }

    fun identity(size: Int): CalculatorMatrixValue =
        built(size, size) { row, column -> if (row == column) BigDecimal.ONE else BigDecimal.ZERO }

    fun random(rows: Int, columns: Int, random: RandomFunctions): CalculatorMatrixValue =
        built(rows, columns) { _, _ -> random.matrixElement() }

    fun rowsSwapped(matrix: CalculatorMatrixValue, first: Int, second: Int): CalculatorMatrixValue =
        built(matrix.rows, matrix.columns) { row, column ->
            matrix[if (row == first) second else if (row == second) first else row, column]
        }

    fun rowMultiplied(matrix: CalculatorMatrixValue, factor: BigDecimal, row: Int): CalculatorMatrixValue =
        built(matrix.rows, matrix.columns) { at, column ->
            matrix[at, column].let { if (at == row) it.multiply(factor, CALCULATION_CONTEXT) else it }
        }

    /** Adds [factor] times row [source] to row [target]. */
    fun rowAdded(matrix: CalculatorMatrixValue, factor: BigDecimal, source: Int, target: Int): CalculatorMatrixValue =
        built(matrix.rows, matrix.columns) { row, column ->
            val cell = matrix[row, column]
            if (row != target) cell else cell.add(matrix[source, column].multiply(factor, WORKING_CONTEXT), CALCULATION_CONTEXT)
        }

    /** Applies a scalar function to each element. */
    fun elementwise(matrix: CalculatorMatrixValue, function: (BigDecimal) -> BigDecimal): CalculatorMatrixValue =
        matrix.mapped(function)

    private fun combined(
        left: CalculatorMatrixValue,
        right: CalculatorMatrixValue,
        operation: (BigDecimal, BigDecimal) -> BigDecimal
    ): CalculatorMatrixValue {
        requireSameSize(left, right)
        return built(left.rows, left.columns) { row, column -> operation(left[row, column], right[row, column]) }
    }

    private fun CalculatorMatrixValue.mapped(operation: (BigDecimal) -> BigDecimal) =
        built(rows, columns) { row, column -> operation(this[row, column]) }

    /** The only place where a result gets its cells, row by row, once its size is known to be allowed. */
    private inline fun built(rows: Int, columns: Int, cell: (Int, Int) -> BigDecimal): CalculatorMatrixValue {
        CalculatorMatrixValue.sizeError(rows, columns)?.let(::fail)
        val cells = ArrayList<BigDecimal>(rows * columns)
        for (row in 1..rows) {
            stepAcross(columns)
            for (column in 1..columns) cells += requireRange(cell(row, column))
        }
        return CalculatorMatrixValue(rows, columns, cells)
    }

    private fun requireSquare(matrix: CalculatorMatrixValue) {
        if (matrix.rows != matrix.columns) fail(CalculatorError.INVALID_DIMENSION)
    }

    private fun requireSameSize(left: CalculatorMatrixValue, right: CalculatorMatrixValue) {
        if (left.rows != right.rows || left.columns != right.columns) fail(CalculatorError.DIMENSION_MISMATCH)
    }

    private fun rowsOf(matrix: CalculatorMatrixValue): Array<Array<BigDecimal>> =
        Array(matrix.rows) { row -> Array(matrix.columns) { column -> matrix[row + 1, column + 1] } }

    private fun Array<Array<BigDecimal>>.swap(first: Int, second: Int) {
        val row = this[first]
        this[first] = this[second]
        this[second] = row
    }

    /** The row from [from] down with the largest number in [column], or null when all of them are zero. */
    private fun pivotRow(rows: Array<Array<BigDecimal>>, column: Int, from: Int): Int? =
        (from until rows.size).maxByOrNull { rows[it][column].abs() }?.takeIf { rows[it][column].signum() != 0 }

    /** Divides [row] by its number in [column], which becomes exactly 1. */
    private fun normalize(row: Array<BigDecimal>, column: Int) {
        stepAcross(row.size - column)
        val pivot = row[column]
        for (at in column until row.size) {
            if (row[at].signum() != 0) row[at] = row[at].divide(pivot, WORKING_CONTEXT)
        }
        row[column] = BigDecimal.ONE
    }

    /** Subtracts the multiple of [pivot] that clears [column]. The first [coefficients] decide what is singular. */
    private fun eliminate(row: Array<BigDecimal>, pivot: Array<BigDecimal>, column: Int, coefficients: Int = row.size) {
        val factor = row[column]
        if (factor.signum() == 0) return
        stepAcross(row.size - column)
        for (at in column + 1 until row.size) {
            if (pivot[at].signum() == 0) continue
            val removed = factor.multiply(pivot[at], WORKING_CONTEXT)
            val rest = row[at].subtract(removed, WORKING_CONTEXT)
            val limit = if (at < coefficients) DEPENDENT_REST else ROUNDING_REST
            row[at] = if (isNegligible(rest, row[at].abs().max(removed.abs()), limit)) BigDecimal.ZERO else rest
        }
        row[column] = BigDecimal.ZERO
    }

    /** A multiplication and an addition cost far less than reading a value of an expression does. */
    private fun stepAcross(cells: Int) = work.step(1 + cells / CELLS_PER_STEP)

    private fun isNegligible(rest: BigDecimal, source: BigDecimal, limit: Int): Boolean =
        rest.signum() != 0 && rest.abs() <= source.scaleByPowerOfTen(-limit)

    private fun rounded(value: BigDecimal): BigDecimal =
        requireRange(value.round(CALCULATION_CONTEXT).stripTrailingZeros())

    /** Repeated products grow without limit, so they stop where powers of numbers do. */
    private fun requireRange(value: BigDecimal): BigDecimal {
        val digits = value.precision().toLong() - value.scale()
        if (value.signum() != 0) {
            if (digits > RealScalarFunctions.MAX_RESULT_DIGITS) fail(CalculatorError.RESULT_TOO_LARGE)
            if (digits < -RealScalarFunctions.MAX_RESULT_DIGITS) fail(CalculatorError.RESULT_OUT_OF_RANGE)
        }
        return value
    }

    private companion object {
        val WORKING_CONTEXT = MathContext(50, RoundingMode.HALF_UP)
        val LARGEST_POWER = BigDecimal(255)
        const val CELLS_PER_STEP = 4

        /** Digits that have to cancel before a rest counts as zero: in a coefficient, and anywhere else. */
        const val DEPENDENT_REST = 12
        const val ROUNDING_REST = 28
    }
}
