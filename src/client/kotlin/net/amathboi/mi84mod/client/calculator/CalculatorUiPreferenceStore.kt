package net.amathboi.mi84mod.client.calculator

import java.nio.file.Path
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiPreferences
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiPreferencesCodec
import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory

/**
 * Versioned presentation preferences (dock, position, size, badge visibility), kept apart from
 * calculator domain data. Missing files use defaults; an unsupported version is left untouched.
 */
class CalculatorUiPreferenceStore(private val file: Path) {
    private val logger = LoggerFactory.getLogger("mi84_calc/ui-preferences")
    private var loaded = false
    private var writable = true

    /** Live value; drag previews update it in memory and [commit] writes it. */
    var preferences: CalculatorUiPreferences = CalculatorUiPreferences()
        get() {
            ensureLoaded()
            return field
        }
        private set

    fun preview(updated: CalculatorUiPreferences) {
        ensureLoaded()
        preferences = updated
    }

    fun update(transform: (CalculatorUiPreferences) -> CalculatorUiPreferences) {
        preview(transform(preferences))
        commit()
    }

    fun commit() {
        ensureLoaded()
        if (!writable) {
            logger.warn("Not overwriting unsupported calculator UI preference file {}", file)
            return
        }
        val snapshot = preferences
        CalculatorPersistence.save(file) { CalculatorUiPreferencesCodec.encode(snapshot) }
    }

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        CalculatorPersistence.load(file) { lines ->
            val decoded = CalculatorUiPreferencesCodec.decode(lines)
            preferences = decoded.preferences
            writable = decoded.writable
        }
    }

    companion object {
        const val FILE_NAME = "mi84_calc_ui_preferences.txt"

        val shared: CalculatorUiPreferenceStore by lazy {
            CalculatorUiPreferenceStore(FabricLoader.getInstance().configDir.resolve(FILE_NAME))
        }
    }
}
