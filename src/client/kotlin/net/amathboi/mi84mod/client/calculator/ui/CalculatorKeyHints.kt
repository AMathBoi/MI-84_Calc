package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.GraphTypeMemory
import net.amathboi.mi84mod.client.calculator.ScreenSettingsMemory
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyBindings
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer

/**
 * Snapshot of live user-configured binding labels supplied by `CalculatorKeyMappings` at render/build
 * time. Unbound mappings are represented as `null` so hints and help always report unbound status
 * honestly rather than showing stale default keys.
 */
data class CalculatorBindingLabels(
    val toggleCalculator: String? = "H",
    val resetLayout: String? = "N",
    val toggleBadge: String? = "K",
    val secondModifier: String? = "F6",
    val alphaModifier: String? = "F7",
    val quitToHome: String? = "Home",
    val clearEntry: String? = null,
    val openYEquals: String? = null,
    val openWindow: String? = null,
    val openZoom: String? = null,
    val openTrace: String? = null,
    val openGraph: String? = null,
    val openMode: String? = null,
    val openTable: String? = null,
    val openStat: String? = null,
    val openMath: String? = null
) {
    fun displayOrUnbound(label: String?): String = label?.takeIf { it.isNotBlank() } ?: UNBOUND

    companion object {
        const val UNBOUND = "Unbound"
    }
}

/** Description of one layer action derived from the authoritative typed [CalculatorKeyBindings]. */
data class KeyActionMeaning(val label: String, val available: Boolean)

/** Formatted hover/focus hint for one physical key under the current modifier state. */
data class KeyHintContent(
    val lines: List<String>,
    val activeActionSummary: String,
    val activeAvailable: Boolean
)

/**
 * Pure hint resolver derived directly from [CalculatorKeyBindings.resolve]. Never invents support
 * for deferred commands and always reflects live rebindable shortcuts.
 */
object CalculatorKeyHints {
    fun buildHint(
        key: CalculatorKey,
        activeLayer: ModifierLayer,
        alphaLocked: Boolean,
        bindings: CalculatorBindingLabels,
        keypadFocused: Boolean = false
    ): KeyHintContent {
        val normal = describe(key, ModifierLayer.NORMAL, CalculatorKeyBindings.resolve(key, ModifierLayer.NORMAL))
            ?: KeyActionMeaning(key.primaryLegend, false)
        val second = describe(key, ModifierLayer.SECOND, CalculatorKeyBindings.resolve(key, ModifierLayer.SECOND))
        val alpha = describe(key, ModifierLayer.ALPHA, CalculatorKeyBindings.resolve(key, ModifierLayer.ALPHA))

        val activeMeaning = when (activeLayer) {
            ModifierLayer.NORMAL -> normal
            ModifierLayer.SECOND -> second ?: KeyActionMeaning("No 2nd action (clears 2nd)", false)
            ModifierLayer.ALPHA -> alpha ?: KeyActionMeaning(
                if (alphaLocked) "No Alpha action" else "No Alpha action (clears Alpha)",
                false
            )
        }
        val activeTag = when {
            activeLayer == ModifierLayer.SECOND -> "2nd"
            activeLayer == ModifierLayer.ALPHA && alphaLocked -> "A-LOCK"
            activeLayer == ModifierLayer.ALPHA -> "Alpha"
            else -> null
        }

        val lines = mutableListOf<String>()
        val header = if (activeTag != null) {
            "${key.primaryLegend} [$activeTag]: ${activeMeaning.label}"
        } else {
            "${key.primaryLegend}: ${activeMeaning.label}"
        }
        lines += header

        val secondaryParts = mutableListOf<String>()
        if (activeLayer != ModifierLayer.NORMAL) {
            secondaryParts += "Normal: ${normal.label}"
        }
        if (activeLayer != ModifierLayer.SECOND && second != null) {
            secondaryParts += "2nd: ${second.label}"
        }
        if (activeLayer != ModifierLayer.ALPHA && alpha != null) {
            secondaryParts += "Alpha: ${alpha.label}"
        }
        if (secondaryParts.isNotEmpty()) {
            lines += secondaryParts.joinToString("  |  ")
        }

        shortcutLine(key, activeLayer, bindings)?.let { lines += it }
        if (keypadFocused) {
            lines += "Keypad focus: Arrows move · Enter/Space press · Esc typing"
        }

        return KeyHintContent(
            lines = lines,
            activeActionSummary = activeMeaning.label,
            activeAvailable = activeMeaning.available
        )
    }

    /**
     * Authoritative description of [command] for [key] on [layer]. Returns null for shifted keys
     * that have no shifted function on the artwork (so secondary lines stay uncluttered).
     */
    fun describe(key: CalculatorKey, layer: ModifierLayer, command: CalculatorCommand): KeyActionMeaning? =
        when (command) {
            is CalculatorCommand.Digit -> KeyActionMeaning("Insert ${command.value}", true)
            is CalculatorCommand.Operator -> when (command.value) {
                '+' -> KeyActionMeaning("Add (+)", true)
                '-' -> KeyActionMeaning("Subtract (−)", true)
                '*' -> KeyActionMeaning("Multiply (×)", true)
                '/' -> KeyActionMeaning("Divide (÷)", true)
                '^' -> KeyActionMeaning("Power (^)", true)
                else -> KeyActionMeaning("Operator ${command.value}", true)
            }
            is CalculatorCommand.Function -> KeyActionMeaning("${command.name}(", true)
            is CalculatorCommand.OpenView -> when (command.view) {
                CalculatorView.Y_EQUALS -> KeyActionMeaning("Y= equations", true)
                CalculatorView.WINDOW -> KeyActionMeaning("Window bounds", true)
                CalculatorView.ZOOM -> KeyActionMeaning("Zoom menu", true)
                CalculatorView.GRAPH -> KeyActionMeaning("Graph", true)
                CalculatorView.MODE -> KeyActionMeaning("Mode settings", true)
                CalculatorView.STAT_PLOT -> KeyActionMeaning("STAT PLOT", true)
                CalculatorView.TABLE_SETUP -> KeyActionMeaning("TBLSET", true)
                CalculatorView.FORMAT -> KeyActionMeaning("FORMAT", true)
                CalculatorView.TABLE -> KeyActionMeaning("TABLE", true)
                else -> KeyActionMeaning(command.view.name, true)
            }
            is CalculatorCommand.OpenCompactMenu -> when (command.menu) {
                CompactMenuId.MATH -> KeyActionMeaning("MATH menu", true)
                CompactMenuId.TEST -> KeyActionMeaning("TEST menu", true)
                CompactMenuId.ANGLE -> KeyActionMeaning("ANGLE menu", true)
                CompactMenuId.VARS -> KeyActionMeaning("VARS menu", true)
                CompactMenuId.STAT -> KeyActionMeaning("STAT menu", true)
                CompactMenuId.LIST -> KeyActionMeaning("LIST menu", true)
                CompactMenuId.MATRIX -> KeyActionMeaning("MATRIX menu", true)
                CompactMenuId.DISTRIBUTIONS -> KeyActionMeaning("DISTR menu", true)
                CompactMenuId.CALCULATE -> KeyActionMeaning("CALC menu (on the graph)", true)
                else -> KeyActionMeaning(command.menu.name, true)
            }
            is CalculatorCommand.OpenFunctionMenu -> when (command.tab) {
                FunctionMenuTab.FRAC -> KeyActionMeaning("F1 FRAC menu", true)
                FunctionMenuTab.FUNC -> KeyActionMeaning("F2 FUNC menu", true)
                FunctionMenuTab.MTRX -> if (ScreenSettingsMemory.classic) KeyActionMeaning("F3 MTRX (only in MathPrint)", false) else KeyActionMeaning("F3 MTRX: size of a matrix", true)
                FunctionMenuTab.YVAR -> KeyActionMeaning("F4 YVAR menu", true)
            }
            CalculatorCommand.OpenCatalog -> KeyActionMeaning("CATALOG", true)
            CalculatorCommand.BeginFractionTemplate -> KeyActionMeaning("Fraction template n/d", true)
            CalculatorCommand.QuitToHome -> KeyActionMeaning("QUIT to Home", true)
            CalculatorCommand.BeginTrace -> KeyActionMeaning("Trace graph", true)
            CalculatorCommand.ToggleSecond -> when (layer) {
                ModifierLayer.SECOND -> KeyActionMeaning("Cancel 2nd", true)
                ModifierLayer.ALPHA -> KeyActionMeaning("Switch to 2nd", true)
                ModifierLayer.NORMAL -> KeyActionMeaning("2nd layer (next key)", true)
            }
            CalculatorCommand.ToggleAlpha -> when (layer) {
                ModifierLayer.SECOND -> KeyActionMeaning("A-LOCK (persistent Alpha)", true)
                ModifierLayer.ALPHA -> KeyActionMeaning("Cancel Alpha / A-LOCK", true)
                ModifierLayer.NORMAL -> KeyActionMeaning("Alpha layer (next key)", true)
            }
            CalculatorCommand.Decimal -> KeyActionMeaning("Decimal point (.)", true)
            CalculatorCommand.Negative -> KeyActionMeaning("Negative sign (−)", true)
            CalculatorCommand.Square -> KeyActionMeaning("Square (x²)", true)
            CalculatorCommand.Reciprocal -> KeyActionMeaning("Reciprocal (x⁻¹)", true)
            CalculatorCommand.OpenParenthesis -> KeyActionMeaning("Open parenthesis (", true)
            CalculatorCommand.CloseParenthesis -> KeyActionMeaning("Close parenthesis )", true)
            CalculatorCommand.Comma -> KeyActionMeaning("Comma (,)", true)
            CalculatorCommand.Variable -> KeyActionMeaning("Variable ${GraphTypeMemory.type.variable.storage}", true)
            CalculatorCommand.Store -> KeyActionMeaning("Store (→)", true)
            CalculatorCommand.Left -> KeyActionMeaning("Cursor / select left", true)
            CalculatorCommand.Right -> KeyActionMeaning("Cursor / select right", true)
            CalculatorCommand.LineStart -> KeyActionMeaning("Start of the line", true)
            CalculatorCommand.LineEnd -> KeyActionMeaning("End of the line", true)
            CalculatorCommand.Up -> KeyActionMeaning("Cursor / select up", true)
            CalculatorCommand.Down -> KeyActionMeaning("Cursor / select down", true)
            CalculatorCommand.Delete -> KeyActionMeaning("Forward delete", true)
            CalculatorCommand.Backspace -> KeyActionMeaning("Backspace", true)
            CalculatorCommand.Clear -> KeyActionMeaning("Clear / cancel", true)
            CalculatorCommand.Enter -> KeyActionMeaning("Evaluate / select", true)
            CalculatorCommand.Solve -> KeyActionMeaning("SOLVE (in MATH C: Numeric Solver)", true)
            CalculatorCommand.InsertAns -> KeyActionMeaning("Ans", true)
            CalculatorCommand.InsertImaginaryUnit -> KeyActionMeaning("Imaginary i", true)
            CalculatorCommand.InsertPi -> KeyActionMeaning("π", true)
            CalculatorCommand.InsertEuler -> KeyActionMeaning("Euler e", true)
            CalculatorCommand.InsertInverseSine -> KeyActionMeaning("sin⁻¹(", true)
            CalculatorCommand.InsertInverseCosine -> KeyActionMeaning("cos⁻¹(", true)
            CalculatorCommand.InsertInverseTangent -> KeyActionMeaning("tan⁻¹(", true)
            CalculatorCommand.InsertTenPower -> KeyActionMeaning("10^(", true)
            CalculatorCommand.InsertEulerPower -> KeyActionMeaning("e^(", true)
            CalculatorCommand.InsertSquareRoot -> KeyActionMeaning("√(", true)
            CalculatorCommand.InsertScientificExponent -> KeyActionMeaning("EE exponent", true)
            CalculatorCommand.InsertSecondsMark -> KeyActionMeaning("Seconds mark (\")", true)
            CalculatorCommand.InsertLeftBracket -> KeyActionMeaning("Matrix opener [", true)
            CalculatorCommand.InsertRightBracket -> KeyActionMeaning("Matrix closer ]", true)
            CalculatorCommand.OpenListLiteral -> KeyActionMeaning("List opener {", true)
            CalculatorCommand.CloseListLiteral -> KeyActionMeaning("List closer }", true)
            is CalculatorCommand.InsertListName -> KeyActionMeaning("List ${command.name.token}", true)
            CalculatorCommand.OpenRecall -> KeyActionMeaning("RCL (copy a stored value)", true)
            CalculatorCommand.RecallEntry -> KeyActionMeaning("ENTRY recall", true)
            CalculatorCommand.ToggleInsertMode -> KeyActionMeaning("INS (insert / named list)", true)
            is CalculatorCommand.InsertVariable -> KeyActionMeaning("Letter ${command.variable.symbol}", true)
            is CalculatorCommand.Unsupported -> KeyActionMeaning("${key.primaryLegend} (unavailable)", false)
            is CalculatorCommand.Placeholder -> deferredPlaceholderMeaning(key, layer)
        }

    /**
     * Honest deferred labels matching `BUTTON_MATRIX.md`. Returns null when the matrix specifies
     * "No shifted function".
     */
    private fun deferredPlaceholderMeaning(key: CalculatorKey, layer: ModifierLayer): KeyActionMeaning? {
        val deferredName = when (layer) {
            ModifierLayer.SECOND -> when (key) {
                CalculatorKey.VARIABLE -> "LINK"
                CalculatorKey.PROGRAM -> "DRAW"
                CalculatorKey.DIGIT_7 -> "u"
                CalculatorKey.DIGIT_8 -> "v"
                CalculatorKey.DIGIT_9 -> "w"
                CalculatorKey.ADD -> "MEM"
                CalculatorKey.ON -> "OFF"
                else -> null
            }
            ModifierLayer.ALPHA -> when (key) {
                CalculatorKey.GRAPH -> "F5"
                CalculatorKey.DIGIT_0 -> "space"
                CalculatorKey.DECIMAL -> ":"
                CalculatorKey.NEGATIVE -> "?"
                else -> null
            }
            ModifierLayer.NORMAL -> null
        } ?: return null
        return KeyActionMeaning("$deferredName (unavailable)", false)
    }

    /** Returns the live keyboard shortcut hint for [key], reflecting rebinds and unbound status. */
    fun shortcutLine(key: CalculatorKey, activeLayer: ModifierLayer, bindings: CalculatorBindingLabels): String? {
        // Under Alpha/A-LOCK, A-Z letter keys accept direct keyboard letters.
        if (activeLayer == ModifierLayer.ALPHA) {
            val alphaCmd = CalculatorKeyBindings.resolve(key, ModifierLayer.ALPHA)
            if (alphaCmd is CalculatorCommand.InsertVariable && alphaCmd.variable.symbol in 'A'..'Z') {
                return "Key: ${alphaCmd.variable.symbol} (while Alpha active)"
            }
        }
        return when (key) {
            CalculatorKey.SECOND -> "Key: ${bindings.displayOrUnbound(bindings.secondModifier)}"
            CalculatorKey.ALPHA -> "Key: ${bindings.displayOrUnbound(bindings.alphaModifier)}"
            CalculatorKey.MODE -> buildString {
                append("Key: ${bindings.displayOrUnbound(bindings.openMode)}")
                append("  |  2nd Quit: ${bindings.displayOrUnbound(bindings.quitToHome)}")
            }
            CalculatorKey.CLEAR -> "Key: ${bindings.displayOrUnbound(bindings.clearEntry)}"
            CalculatorKey.Y_EQUALS -> "Key: ${bindings.displayOrUnbound(bindings.openYEquals)}"
            CalculatorKey.WINDOW -> "Key: ${bindings.displayOrUnbound(bindings.openWindow)}"
            CalculatorKey.ZOOM -> "Key: ${bindings.displayOrUnbound(bindings.openZoom)}"
            CalculatorKey.TRACE -> "Key: ${bindings.displayOrUnbound(bindings.openTrace)}"
            CalculatorKey.GRAPH -> buildString {
                append("Key: ${bindings.displayOrUnbound(bindings.openGraph)}")
                append("  |  2nd Table: ${bindings.displayOrUnbound(bindings.openTable)}")
            }
            CalculatorKey.STAT -> "Key: ${bindings.displayOrUnbound(bindings.openStat)}"
            CalculatorKey.MATH -> "Key: ${bindings.displayOrUnbound(bindings.openMath)}"
            CalculatorKey.DELETE -> "Key: Delete (forward) · Backspace (back)"
            CalculatorKey.ENTER -> "Key: Enter / Numpad Enter"
            CalculatorKey.UP -> "Key: Up Arrow"
            CalculatorKey.DOWN -> "Key: Down Arrow"
            CalculatorKey.LEFT -> "Key: Left Arrow"
            CalculatorKey.RIGHT -> "Key: Right Arrow"
            CalculatorKey.DIGIT_0,
            CalculatorKey.DIGIT_1,
            CalculatorKey.DIGIT_2,
            CalculatorKey.DIGIT_3,
            CalculatorKey.DIGIT_4,
            CalculatorKey.DIGIT_5,
            CalculatorKey.DIGIT_6,
            CalculatorKey.DIGIT_7,
            CalculatorKey.DIGIT_8,
            CalculatorKey.DIGIT_9 -> "Key: ${key.primaryLegend} / Numpad ${key.primaryLegend}"
            CalculatorKey.DECIMAL -> "Key: . / Numpad ."
            CalculatorKey.ADD -> "Key: + / Numpad +"
            CalculatorKey.SUBTRACT -> "Key: - / Numpad -  |  2nd: ]"
            CalculatorKey.MULTIPLY -> "Key: * / Numpad *  |  2nd: ["
            CalculatorKey.DIVIDE -> "Key: / / Numpad /"
            CalculatorKey.POWER -> "Key: ^"
            CalculatorKey.COMMA -> "Key: ,"
            CalculatorKey.OPEN_PARENTHESIS -> "Key: (  |  2nd: {"
            CalculatorKey.CLOSE_PARENTHESIS -> "Key: )  |  2nd: }"
            CalculatorKey.NEGATIVE -> "Key: _"
            CalculatorKey.VARIABLE -> "Key: ${GraphTypeMemory.type.variable.storage}"
            else -> null
        }
    }
}
