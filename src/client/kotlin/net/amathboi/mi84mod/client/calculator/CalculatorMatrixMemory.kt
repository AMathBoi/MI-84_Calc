package net.amathboi.mi84mod.client.calculator

import java.nio.file.Path
import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory

/**
 * The matrices `[A]`-`[J]`; a name without one is undefined. No earlier version wrote this file: a header
 * with its version, then a line for each matrix as [CalculatorMatrixCodec] writes it after the letter.
 */
object CalculatorMatrixMemory {
    private val logger = LoggerFactory.getLogger("mi84_calc/matrices")
    private val memoryFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_matrices.txt")
    private val values = mutableMapOf<CalculatorMatrixName, CalculatorMatrixValue>()

    /** Damaged lines, which are written back until their matrix gets a new value. */
    private val unread = mutableListOf<String>()

    /** False for the file of a later version, which is neither read nor replaced. */
    private var writable = true

    init {
        load()
    }

    fun value(name: CalculatorMatrixName): CalculatorMatrixValue? = values[name]

    /** Every defined matrix, as a copy that later changes do not reach. */
    fun all(): Map<CalculatorMatrixName, CalculatorMatrixValue> = values.toMap()

    fun set(name: CalculatorMatrixName, value: CalculatorMatrixValue) {
        if (values[name] == value) return
        values[name] = value
        unread.removeAll { it.substringBefore('\t') == name.name }
        save()
    }

    private fun load() {
        CalculatorPersistence.load(memoryFile) { lines ->
            val version = lines.firstOrNull()?.takeIf { it.startsWith(HEADER_PREFIX) }?.removePrefix(HEADER_PREFIX)?.toIntOrNull()
            if (version != null && version > VERSION) {
                logger.warn("Not reading or replacing matrices of a later version in {}", memoryFile)
                writable = false
                return@load
            }
            lines.filterNot { it.isEmpty() || it.startsWith(HEADER_PREFIX) }.forEach { line ->
                val name = CalculatorMatrixName.entries.firstOrNull { it.name == line.substringBefore('\t') }
                val matrix = CalculatorMatrixCodec.decode(line.substringAfter('\t', ""))
                if (name != null && matrix != null) values[name] = matrix else unread += line
            }
            if (unread.isNotEmpty()) logger.warn("{} damaged lines were left alone in {}", unread.size, memoryFile)
        }
    }

    private fun save() {
        if (!writable) {
            // The store still counts as changed, so nothing goes on showing an old value.
            CalculatorPersistence.touch()
            return
        }
        CalculatorPersistence.save(memoryFile) {
            listOf(HEADER_PREFIX + VERSION) +
                values.toSortedMap().map { (name, matrix) -> name.name + '\t' + CalculatorMatrixCodec.encode(matrix) } + unread
        }
    }

    private const val HEADER_PREFIX = "matrices\t"
    private const val VERSION = 1
}
