package net.amathboi.mi84mod.client.calculator.ui

/** Keycap look on the Quick Start tab: the calculator's own 2nd and Alpha keys keep their colors. */
enum class HelpKeyStyle { PLAIN, UNBOUND, SECOND, ALPHA }

/** One inline piece of a Quick Start line. */
sealed interface HelpPart {
    data class Text(val text: String) : HelpPart
    data class Key(val label: String, val style: HelpKeyStyle = HelpKeyStyle.PLAIN) : HelpPart
}

enum class HelpCardKind { OPEN, FOCUS, CALCULATE }

/** One visual group on the Quick Start tab. */
data class HelpCard(val kind: HelpCardKind, val heading: String, val lines: List<List<HelpPart>>)

/** One key row shown on the Help screen's All Controls tab. */
data class HelpBindingRow(val action: String, val binding: String, val isUnbound: Boolean)

/**
 * Pure, product-focused help content derived from live configured [CalculatorBindingLabels].
 * Quick Start holds only what a first use needs; everything else is a row on All Controls.
 */
object CalculatorHelpContent {
    fun quickStart(bindings: CalculatorBindingLabels): List<HelpCard> = listOf(
        HelpCard(
            HelpCardKind.OPEN,
            "Open",
            listOf(
                listOf(boundKey(bindings.toggleCalculator), HelpPart.Text("opens and closes the calculator")),
                listOf(HelpPart.Text("or click its button in your inventory"))
            )
        ),
        HelpCard(
            HelpCardKind.FOCUS,
            "Focus",
            listOf(
                listOf(HelpPart.Text("Click the calculator to type")),
                listOf(HelpPart.Key("Esc"), HelpPart.Text("steps back out"))
            )
        ),
        HelpCard(
            HelpCardKind.CALCULATE,
            "Calculate",
            listOf(
                listOf(
                    HelpPart.Text("Type"), HelpPart.Key("7"), HelpPart.Key("*"), HelpPart.Key("6"),
                    HelpPart.Text("then"), HelpPart.Key("Enter"), HelpPart.Text("or click the keys")
                ),
                listOf(
                    boundKey(bindings.secondModifier), HelpPart.Text("is"), HelpPart.Key("2nd", HelpKeyStyle.SECOND),
                    HelpPart.Text("and"),
                    boundKey(bindings.alphaModifier), HelpPart.Text("is"), HelpPart.Key("ALPHA", HelpKeyStyle.ALPHA)
                )
            )
        )
    )

    /** Fixed keyboard behavior that is not a rebindable key. */
    fun keyboardRows(): List<HelpBindingRow> = listOf(
        HelpBindingRow("Keypad / Toolbar", "Tab", false),
        HelpBindingRow("Press Selected", "Enter / Space", false),
        HelpBindingRow("Delete Left", "Backspace", false),
        HelpBindingRow("Delete Right", "Delete", false),
        HelpBindingRow("Leave Exponent", "Right", false),
        HelpBindingRow("Insert Mode", "2nd, Delete", false),
        HelpBindingRow("Alpha Lock", "2nd, Alpha", false)
    )

    /** Rebindable keys that open the calculator, arrange it, or shift the keypad. */
    fun generalRows(bindings: CalculatorBindingLabels): List<HelpBindingRow> = listOf(
        row("Open / Close", bindings.toggleCalculator),
        row("Reset Layout", bindings.resetLayout),
        row("Toggle Badge", bindings.toggleBadge),
        row("2nd Modifier", bindings.secondModifier),
        row("Alpha Modifier", bindings.alphaModifier)
    )

    /** Arranging the calculator with the mouse. */
    fun mouseRows(): List<HelpBindingRow> = listOf(HelpBindingRow("Move, Keep Side", "Drag header", false))

    /** Rebindable shortcuts to calculator views and actions. */
    fun viewRows(bindings: CalculatorBindingLabels): List<HelpBindingRow> = listOf(
        row("Home / Quit", bindings.quitToHome),
        row("Clear Entry", bindings.clearEntry),
        row("Y= View", bindings.openYEquals),
        row("Window View", bindings.openWindow),
        row("Zoom View", bindings.openZoom),
        row("Trace", bindings.openTrace),
        row("Graph View", bindings.openGraph),
        row("Mode View", bindings.openMode),
        row("TABLE View", bindings.openTable),
        row("STAT Menu", bindings.openStat),
        row("MATH Menu", bindings.openMath)
    )

    private fun boundKey(label: String?): HelpPart.Key {
        val text = label?.takeIf { it.isNotBlank() }
        return HelpPart.Key(
            text ?: CalculatorBindingLabels.UNBOUND,
            if (text == null) HelpKeyStyle.UNBOUND else HelpKeyStyle.PLAIN
        )
    }

    private fun row(action: String, label: String?): HelpBindingRow {
        val text = label?.takeIf { it.isNotBlank() }
        return HelpBindingRow(action, text ?: CalculatorBindingLabels.UNBOUND, text == null)
    }
}
