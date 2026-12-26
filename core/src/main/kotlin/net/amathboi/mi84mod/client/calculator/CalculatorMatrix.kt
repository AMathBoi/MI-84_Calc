package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal

/**
 * The matrix variables `[A]`-`[J]`. Each is stored as one circled letter, so a name can neither be typed
 * by hand nor be taken for the scalar A in brackets, which a literal such as `[[A][B]]` contains.
 */
enum class CalculatorMatrixName : CalculatorToken {
    A, B, C, D, E, F, G, H, I, J;

    val symbol: Char = 'Ⓐ' + ordinal
    override val storage: String = symbol.toString()
    override val display: String = "[$name]"

    companion object {
        fun fromSymbol(symbol: Char?): CalculatorMatrixName? = symbol?.let { entries.getOrNull(it - 'Ⓐ') }
    }
}

/**
 * A real matrix with all digits of its cells, row by row. It never changes: an edit makes another one, so a
 * running calculation keeps the values it started with. Rows and columns count from 1, as on the calculator.
 */
class CalculatorMatrixValue(val rows: Int, val columns: Int, cells: List<BigDecimal>) : CalculatorValue {
    val cells: List<BigDecimal> = java.util.List.copyOf(cells)

    init {
        require(sizeError(rows, columns) == null) { "Unsupported matrix size" }
        require(cells.size == rows * columns) { "A matrix has a value in every cell" }
    }

    operator fun get(row: Int, column: Int): BigDecimal = cells[position(row, column)]

    fun with(row: Int, column: Int, value: BigDecimal): CalculatorMatrixValue {
        val changed = position(row, column)
        return CalculatorMatrixValue(rows, columns, cells.mapIndexed { index, old -> if (index == changed) value else old })
    }

    /** Cells keep their row and column. New ones are zero, and those outside are lost. */
    fun resized(rows: Int, columns: Int): CalculatorMatrixValue {
        require(sizeError(rows, columns) == null) { "Unsupported matrix size" }
        return CalculatorMatrixValue(rows, columns, List(rows * columns) { index ->
            val row = index / columns + 1
            val column = index % columns + 1
            if (row <= this.rows && column <= this.columns) this[row, column] else BigDecimal.ZERO
        })
    }

    private fun position(row: Int, column: Int): Int {
        require(row in 1..rows && column in 1..columns) { "Outside the matrix" }
        return (row - 1) * columns + column - 1
    }

    override fun equals(other: Any?): Boolean =
        other is CalculatorMatrixValue && rows == other.rows && columns == other.columns && cells == other.cells

    override fun hashCode(): Int = 31 * (31 * rows + columns) + cells.hashCode()

    override fun toString(): String = "CalculatorMatrixValue($rows×$columns, $cells)"

    companion object {
        /** TI's limits. Every size is checked against them before anything is allocated for it. */
        const val MAXIMUM_DIMENSION = 99
        const val MAXIMUM_CELLS = 400

        /** What a new matrix is until it gets another size. */
        val SMALLEST = CalculatorMatrixValue(1, 1, listOf(BigDecimal.ZERO))

        /** Why there is no matrix of this size, or null when there is one. */
        fun sizeError(rows: Int, columns: Int): CalculatorError? = when {
            rows !in 1..MAXIMUM_DIMENSION || columns !in 1..MAXIMUM_DIMENSION -> CalculatorError.INVALID_DIMENSION
            rows * columns > MAXIMUM_CELLS -> CalculatorError.MEMORY
            else -> null
        }
    }
}

/** A matrix as tab-separated text: rows, columns and every cell with all its digits. */
internal object CalculatorMatrixCodec {
    private val PLAIN_NUMBER = Regex("-?\\d+(\\.\\d+)?")

    fun encode(matrix: CalculatorMatrixValue): String =
        (listOf(matrix.rows.toString(), matrix.columns.toString()) + matrix.cells.map(BigDecimal::toPlainString)).joinToString("\t")

    /** Null for anything but one complete matrix within the limits. */
    fun decode(text: String): CalculatorMatrixValue? {
        val fields = text.split('\t', limit = CalculatorMatrixValue.MAXIMUM_CELLS + 3)
        val rows = fields[0].toIntOrNull() ?: return null
        val columns = fields.getOrNull(1)?.toIntOrNull() ?: return null
        val cells = fields.drop(2)
        if (CalculatorMatrixValue.sizeError(rows, columns) != null || cells.size != rows * columns) return null
        if (!cells.all(PLAIN_NUMBER::matches)) return null
        return CalculatorMatrixValue(rows, columns, cells.map(::BigDecimal))
    }
}

/** The text of a matrix answer, `[[1 2][3 4]]`, for the screen only. Values never come from it. */
object MatrixResultText {
    fun isMatrix(text: String): Boolean = text.startsWith("[[") && text.endsWith("]]")

    fun rows(text: String): List<List<String>> =
        text.removeSurrounding("[[", "]]").split("][").map { it.split(' ') }
}
