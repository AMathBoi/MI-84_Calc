package net.amathboi.mi84mod.client.calculator

import java.nio.file.Path
import net.fabricmc.loader.api.FabricLoader

/**
 * Where the calculator's random sequence stands, so it goes on after a restart instead of starting
 * over. No earlier version wrote this file; without a readable one the sequence starts at seed 0.
 */
object CalculatorRandomMemory {
    private val memoryFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_random.txt")

    var state = CalculatorRandom.INITIAL_STATE
        private set

    init {
        load()
    }

    /** Called once for each committed result that drew random numbers or set the seed. */
    fun commit(state: Long) {
        if (state == this.state) return
        this.state = state
        CalculatorPersistence.save(memoryFile) { listOf(state.toString()) }
    }

    private fun load() {
        CalculatorPersistence.load(memoryFile) { lines ->
            lines.firstOrNull()?.trim()?.toLongOrNull()?.let { state = it }
        }
    }
}
