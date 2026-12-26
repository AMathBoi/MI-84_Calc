package net.amathboi.mi84mod.client.calculator.ui

/** What a line that ends in one real number can use. A list is part of `L1(2)` or `sum(L1)` there. */
private val numbers = setOf(CatalogNeed.REAL, CatalogNeed.LIST, CatalogNeed.LIST_NAME, CatalogNeed.Y_NAME)

/**
 * The place CATALOG, RCL or a menu was opened from. [accepts] lists what its entry line can use, and [reason] tells
 * the user why anything else is refused, or why nothing can be pasted there.
 */
enum class CatalogOrigin(
    val accepts: Set<CatalogNeed>,
    val reason: String,
    private val fractionTemplates: Boolean = false
) {
    HOME(CatalogNeed.entries.toSet(), "", fractionTemplates = true),
    GRAPH_EXPRESSION(numbers, "Y= and WINDOW take real values only.", fractionTemplates = true),
    SOLVER(numbers, "The solver takes real values only.", fractionTemplates = true),
    FRACTION_FIELD(numbers, "Fraction boxes take real values only."),
    PIECEWISE_FIELD(numbers, "Piecewise boxes take real values only.", fractionTemplates = true),
    CALCULUS_FIELD(numbers, "Template boxes take real values only.", fractionTemplates = true),
    VARIABLE_FIELD(emptySet(), "This box takes one letter. Press its key."),
    REAL_FIELD(numbers, "This field takes real values only."),
    MATRIX_CELL(numbers, "A matrix cell takes one real value.", fractionTemplates = true),
    STATISTICS_LIST(setOf(CatalogNeed.LIST_NAME), "This box takes the name of a list."),
    STATISTICS_EQUATION(setOf(CatalogNeed.Y_NAME), "This box takes Y₁ to Y₉ or Y₀."),
    STATISTICS_ITERATIONS(emptySet(), "This box takes a whole number from 1 to 16."),
    STATISTICS_PERIOD(numbers, "This box takes a real value."),
    DISTRIBUTION_FIELD(numbers, "This box takes real values only."),
    STATISTICS_CALCULATE(emptySet(), "Select a box of the form first."),
    MATRIX_DIMENSION(emptySet(), "Select a matrix cell first."),
    LIST_CELL(numbers, "A list cell takes one real value."),
    TABLE_SETUP_CHOICE(emptySet(), "Select TblStart or ΔTbl first."),
    LIST_HEADER(emptySet(), "Select a list cell first."),
    TABLE_VALUE(emptySet(), "TABLE takes entries only in X cells set to Ask."),
    NO_ENTRY_LINE(emptySet(), "The screen you came from has no entry line.");

    /** Why something with this [need] cannot be entered here, or null when it can. */
    fun refusal(need: CatalogNeed): String? = when {
        need in accepts -> null
        need == CatalogNeed.ANSWER_DISPLAY && accepts.isNotEmpty() -> "It shows a Home answer, so it works only on Home."
        else -> reason
    }

    fun refusal(entry: CatalogEntry): String? =
        when (entry.action) {
            is CatalogAction.BeginFraction -> fractionRefusal()
            CatalogAction.BeginPiecewise -> piecewiseRefusal()
            else -> refusal(entry.need)
        }

    fun fractionRefusal(): String? = when {
        accepts.isEmpty() -> reason
        !fractionTemplates -> "Fractions open only on Home, Y=, WINDOW, the solver and matrix cells."
        else -> null
    }

    /** Piecewise templates open where fractions do, but not inside each other. */
    fun piecewiseRefusal(): String? = when {
        accepts.isEmpty() -> reason
        this == PIECEWISE_FIELD -> "A piecewise box cannot hold another one. Use a Y function for it."
        !fractionTemplates -> "piecewise( opens only on Home, Y=, WINDOW, the solver and matrix cells."
        else -> null
    }

    /**
     * What a menu row may not do here. Menus follow CATALOG, except that a screen without an entry line
     * continues on Home, but not for a conversion or `i`.
     */
    fun menuRefusal(need: CatalogNeed): String? = refusal(need).takeUnless { continuesOnHome(need) }

    /** Whether a menu row leaves this screen for Home's entry line. STAT EDIT is where lists are typed that a command then sorts. */
    fun continuesOnHome(need: CatalogNeed): Boolean = when (this) {
        NO_ENTRY_LINE -> need == CatalogNeed.COMMAND || !need.homeOnly
        LIST_CELL, LIST_HEADER -> need == CatalogNeed.COMMAND
        else -> false
    }

    /** The same for a fraction template from a menu or its own key. */
    fun menuFractionRefusal(): String? = fractionRefusal().takeUnless { keepsMenuRoute }

    fun menuPiecewiseRefusal(): String? = piecewiseRefusal().takeUnless { keepsMenuRoute }

    private val keepsMenuRoute get() = this == GRAPH_EXPRESSION || this == NO_ENTRY_LINE
}

/**
 * CATALOG over the editor it was opened from. The calculator view underneath stays active, so its
 * text, cursor and open fraction are untouched until an entry is pasted. Session state; never saved.
 */
class CatalogState(val origin: CatalogOrigin, val previousAlphaLock: Boolean) {
    val entries: List<CatalogEntry> get() = CalculatorCatalog.entries
    var selectedIndex = 0
        private set
    var firstVisibleIndex = 0
        private set
    var helpOpen = false
        private set

    /** Set when the editor did not take a paste, for example because its line is full. */
    private var pasteRejected = false

    val selected: CatalogEntry get() = entries[selectedIndex]

    /** Why the selected entry cannot be pasted, or null when it can be tried. */
    val refusal: String?
        get() = origin.refusal(selected)
            ?: "Not accepted at the cursor. The line may be full.".takeIf { pasteRejected }

    /** Moves by one row and wraps between the first and last entries. */
    fun move(delta: Int) {
        selectedIndex = Math.floorMod(selectedIndex + delta, entries.size)
        firstVisibleIndex = firstVisibleIndex.coerceIn(
            (selectedIndex - VISIBLE_ROWS + 1).coerceAtLeast(0),
            selectedIndex
        )
    }

    /**
     * Shows the first entry filed under [symbol]. A letter without entries continues to the next
     * one that has some, and θ or a letter past the last entry reaches the symbols.
     */
    fun jumpTo(symbol: Char) {
        val index = entries.indexOfFirst { it.letter == null || (symbol in 'A'..'Z' && it.letter >= symbol) }
        select(index)
    }

    fun returnToTop() {
        closeHelp()
        select(0)
    }

    fun openHelp(pasteRejected: Boolean = false) {
        helpOpen = true
        this.pasteRejected = pasteRejected
    }

    fun closeHelp() {
        helpOpen = false
        pasteRejected = false
    }

    private fun select(index: Int) {
        selectedIndex = index
        firstVisibleIndex = index.coerceAtMost((entries.size - VISIBLE_ROWS).coerceAtLeast(0))
    }

    companion object {
        const val VISIBLE_ROWS = 9
    }
}
