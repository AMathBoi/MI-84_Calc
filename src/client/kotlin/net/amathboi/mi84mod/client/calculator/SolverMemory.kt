package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.nio.file.Path
import net.fabricmc.loader.api.FabricLoader

/**
 * The equation E1=E2 of the Numeric Solver and its bounds. Its variables are the ordinary A-Z/θ
 * ones, so their values stay in [CalculatorVariableMemory]. No earlier version wrote this file.
 */
object SolverMemory {
    private val memoryFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_numeric_solver.txt")

    /** E1 and E2. Change them through [edit], which keeps the file and the bounds in step. */
    val sides = List(2) { ExpressionField(role = FieldRole.EQUATION) }
    var lower: BigDecimal = ExtremumAndRootMethods.DEFAULT_LOWER_BOUND
        private set
    var upper: BigDecimal = ExtremumAndRootMethods.DEFAULT_UPPER_BOUND
        private set

    val equation: List<String> get() = sides.map(ExpressionField::text)
    val isEmpty: Boolean get() = sides.all { it.text.isEmpty() }

    init {
        load()
    }

    /** Another equation starts again with the widest bounds, as on the reference calculator. */
    fun edit(side: Int, change: (ExpressionField) -> Unit) {
        val before = sides[side].text
        change(sides[side])
        if (sides[side].text == before) return
        lower = ExtremumAndRootMethods.DEFAULT_LOWER_BOUND
        upper = ExtremumAndRootMethods.DEFAULT_UPPER_BOUND
        save()
    }

    fun setBounds(lower: BigDecimal, upper: BigDecimal) {
        require(lower < upper)
        this.lower = lower
        this.upper = upper
        save()
    }

    private fun load() {
        CalculatorPersistence.load(memoryFile) { lines ->
            sides.forEachIndexed { index, side ->
                side.replace(lines.getOrNull(index).orEmpty().let { EntryCapacity.clip(it, ExpressionField.MAXIMUM_LENGTH) })
            }
            val saved = lines.drop(sides.size).take(2).mapNotNull(String::toBigDecimalOrNull)
            if (saved.size == 2 && saved[0] < saved[1]) {
                lower = saved[0]
                upper = saved[1]
            }
        }
    }

    private fun save() {
        CalculatorPersistence.save(memoryFile) { equation + lower.toString() + upper.toString() }
    }
}
