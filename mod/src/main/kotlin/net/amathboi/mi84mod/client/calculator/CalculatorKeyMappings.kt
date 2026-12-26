package net.amathboi.mi84mod.client.calculator

import com.mojang.blaze3d.platform.InputConstants
import net.amathboi.mi84mod.client.calculator.input.CalculatorShortcut
import net.amathboi.mi84mod.client.calculator.ui.CalculatorBindingLabels
import net.amathboi.mi84mod.client.platform.ClientHooks
import net.minecraft.client.KeyMapping

/**
 * Rebindable presentation controls (N/H/K, unchanged translation keys/defaults) plus focused
 * calculator keyboard shortcuts (conservative defaults or unbound, active only when calculator
 * keyboard entry is focused and enabled).
 */
object CalculatorKeyMappings {
    lateinit var resetLayout: KeyMapping
        private set
    lateinit var toggleCalculator: KeyMapping
        private set
    lateinit var toggleBadge: KeyMapping
        private set

    lateinit var secondModifier: KeyMapping
        private set
    lateinit var alphaModifier: KeyMapping
        private set
    lateinit var quitToHome: KeyMapping
        private set
    lateinit var clearEntry: KeyMapping
        private set
    lateinit var openYEquals: KeyMapping
        private set
    lateinit var openWindow: KeyMapping
        private set
    lateinit var openZoom: KeyMapping
        private set
    lateinit var openTrace: KeyMapping
        private set
    lateinit var openGraph: KeyMapping
        private set
    lateinit var openMode: KeyMapping
        private set
    lateinit var openTable: KeyMapping
        private set
    lateinit var openStat: KeyMapping
        private set
    lateinit var openMath: KeyMapping
        private set

    private var shortcutPairs: List<Pair<KeyMapping, CalculatorShortcut>> = emptyList()
    private var screenOnlyMappings: List<KeyMapping> = emptyList()

    fun register() {
        resetLayout = register("key.mi84_calc.reset_calculator_position", GameKeys.N)
        toggleCalculator = register("key.mi84_calc.toggle_calculator", GameKeys.H)
        toggleBadge = register("key.mi84_calc.toggle_calculator_button", GameKeys.K)

        secondModifier = register("key.mi84_calc.second", GameKeys.F6)
        alphaModifier = register("key.mi84_calc.alpha", GameKeys.F7)
        quitToHome = register("key.mi84_calc.quit_home", GameKeys.HOME)
        clearEntry = register("key.mi84_calc.clear", InputConstants.UNKNOWN.value)
        openYEquals = register("key.mi84_calc.view_y_equals", InputConstants.UNKNOWN.value)
        openWindow = register("key.mi84_calc.view_window", InputConstants.UNKNOWN.value)
        openZoom = register("key.mi84_calc.view_zoom", InputConstants.UNKNOWN.value)
        openTrace = register("key.mi84_calc.view_trace", InputConstants.UNKNOWN.value)
        openGraph = register("key.mi84_calc.view_graph", InputConstants.UNKNOWN.value)
        openMode = register("key.mi84_calc.view_mode", InputConstants.UNKNOWN.value)
        openTable = register("key.mi84_calc.view_table", InputConstants.UNKNOWN.value)
        openStat = register("key.mi84_calc.view_stat", InputConstants.UNKNOWN.value)
        openMath = register("key.mi84_calc.view_math", InputConstants.UNKNOWN.value)

        shortcutPairs = listOf(
            secondModifier to CalculatorShortcut.SECOND,
            alphaModifier to CalculatorShortcut.ALPHA,
            quitToHome to CalculatorShortcut.QUIT_HOME,
            clearEntry to CalculatorShortcut.CLEAR,
            openYEquals to CalculatorShortcut.VIEW_Y_EQUALS,
            openWindow to CalculatorShortcut.VIEW_WINDOW,
            openZoom to CalculatorShortcut.VIEW_ZOOM,
            openTrace to CalculatorShortcut.VIEW_TRACE,
            openGraph to CalculatorShortcut.VIEW_GRAPH,
            openMode to CalculatorShortcut.VIEW_MODE,
            openTable to CalculatorShortcut.VIEW_TABLE,
            openStat to CalculatorShortcut.VIEW_STAT,
            openMath to CalculatorShortcut.VIEW_MATH
        )
        screenOnlyMappings = listOf(resetLayout, toggleBadge) + shortcutPairs.map { it.first }
    }

    /** Matches a bound calculator-internal shortcut; unbound mappings never match. */
    fun matchCalculatorShortcut(keyCode: Int, scanCode: Int): CalculatorShortcut? =
        shortcutPairs.firstOrNull { (mapping, _) ->
            !mapping.isUnbound && mapping.matches(keyCode, scanCode)
        }?.second

    /** True for every key bound to the calculator, as a shortcut or to show, move or hide it. */
    fun isCalculatorKey(keyCode: Int, scanCode: Int): Boolean = matchCalculatorShortcut(keyCode, scanCode) != null ||
        listOf(toggleCalculator, resetLayout, toggleBadge).any { !it.isUnbound && it.matches(keyCode, scanCode) }

    /** Live binding labels for tooltips, key hints, help, and narration. Unbound keys yield null. */
    fun bindingLabels(): CalculatorBindingLabels {
        if (!::toggleCalculator.isInitialized) return CalculatorBindingLabels()
        return CalculatorBindingLabels(
            toggleCalculator = labelOrNull(toggleCalculator),
            resetLayout = labelOrNull(resetLayout),
            toggleBadge = labelOrNull(toggleBadge),
            secondModifier = labelOrNull(secondModifier),
            alphaModifier = labelOrNull(alphaModifier),
            quitToHome = labelOrNull(quitToHome),
            clearEntry = labelOrNull(clearEntry),
            openYEquals = labelOrNull(openYEquals),
            openWindow = labelOrNull(openWindow),
            openZoom = labelOrNull(openZoom),
            openTrace = labelOrNull(openTrace),
            openGraph = labelOrNull(openGraph),
            openMode = labelOrNull(openMode),
            openTable = labelOrNull(openTable),
            openStat = labelOrNull(openStat),
            openMath = labelOrNull(openMath)
        )
    }

    fun labelOrNull(mapping: KeyMapping): String? =
        if (mapping.isUnbound) null else mapping.translatedKeyMessage.string

    /** Drains stray gameplay presses on screen-only mappings so they never leak or double-fire. */
    fun drainScreenOnlyClicks() {
        screenOnlyMappings.forEach { mapping ->
            while (mapping.consumeClick()) Unit
        }
    }

    //? if >=1.21.11 {
    /*private val category = KeyMapping.Category.register(MinecraftFonts.asset("main"))
    *///?} else {
    private val category = "key.categories.mi84_calc"
    //?}

    private fun register(name: String, key: Int): KeyMapping = ClientHooks.current.registerKey(
        //? if >=26.4 {
        /*KeyMapping(name, InputConstants.Type.KEYBOARD, key, category)
        *///?} else {
        KeyMapping(name, InputConstants.Type.KEYSYM, key, category)
        //?}
    )
}
