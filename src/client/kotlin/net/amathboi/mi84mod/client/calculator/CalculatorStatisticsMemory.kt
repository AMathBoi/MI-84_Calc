package net.amathboi.mi84mod.client.calculator

import java.nio.file.Path
import net.fabricmc.loader.api.FabricLoader

/**
 * The results of the last statistics command, with all their digits. Each command replaces the whole set, and a change
 * to a list it used clears it, as on the reference calculator.
 */
object CalculatorStatisticsMemory {
    private val memoryFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_statistics.txt")

    var current = CalculatorStatistics()
        private set

    init { load() }

    fun store(statistics: CalculatorStatistics) {
        current = statistics
        save()
    }

    fun listsChanged(names: Collection<String>) {
        if (names.any { it in current.sources }) store(CalculatorStatistics())
    }

    private fun load() {
        current = CalculatorStatistics()
        CalculatorPersistence.load(memoryFile) { lines ->
            val fields = lines.map { it.split('\t') }
            current = CalculatorStatistics(
                fields.filter { it.size == 3 && it[0] == VALUE_PREFIX }.mapNotNull { (_, name, text) ->
                    val variable = CalculatorStatisticsVariable.entries.firstOrNull { it.name == name }
                    text.toBigDecimalOrNull()?.let { value -> variable?.to(value) }
                }.toMap(),
                fields.firstOrNull { it.size == 2 && it[0] == EQUATION_PREFIX }?.get(1)
                    ?.takeIf { EntryCapacity.fits(it, YEqualsMemory.MAXIMUM_LENGTH) },
                fields.firstOrNull { it[0] == LISTS_PREFIX }?.drop(1).orEmpty()
                    .filter { CalculatorListName.fromToken(it) != null || CalculatorListMemory.isValidNamedList(it) }.toSet()
            )
        }
    }

    private fun save() {
        CalculatorPersistence.save(memoryFile) {
            listOf((listOf(LISTS_PREFIX) + current.sources).joinToString("\t")) +
                listOfNotNull(current.equation?.let { "$EQUATION_PREFIX\t$it" }) +
                current.values.map { (variable, value) -> "$VALUE_PREFIX\t${variable.name}\t$value" }
        }
    }

    private const val LISTS_PREFIX = "lists"
    private const val EQUATION_PREFIX = "equation"
    private const val VALUE_PREFIX = "value"
}
