package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorFunction
import net.amathboi.mi84mod.client.calculator.CalculatorSymbol
import net.amathboi.mi84mod.client.calculator.CalculatorToken
import net.amathboi.mi84mod.client.calculator.CalculatorYFunction
import net.amathboi.mi84mod.client.calculator.EntryCapacity
import net.amathboi.mi84mod.client.calculator.ExpressionEditingTokens
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.FieldRole
import net.amathboi.mi84mod.client.calculator.GraphType
import net.amathboi.mi84mod.client.calculator.GraphTypeMemory
import net.amathboi.mi84mod.client.calculator.RecallSource
import net.amathboi.mi84mod.client.calculator.ScreenSettingsMemory
import net.amathboi.mi84mod.client.calculator.TemplateNotation

enum class FunctionMenuTab(val label: String) {
    FRAC("FRAC"),
    FUNC("FUNC"),
    MTRX("MTRX"),
    YVAR("YVAR")
}

sealed interface FunctionMenuAction {
    /**
     * [source] is the stored variable the token names, which RCL copies instead of the token.
     * [need] decides the origins that can use it.
     */
    data class InsertToken(
        val token: String,
        val source: RecallSource? = null,
        val need: CatalogNeed = CatalogNeed.REAL
    ) : FunctionMenuAction
    data class BeginFractionTemplate(val mixedNumber: Boolean) : FunctionMenuAction
}

data class FunctionMenuItem(
    val hotkey: String,
    val label: String,
    val action: FunctionMenuAction
) {
    /** Whether the row names a stored variable when the menu was opened from RCL. */
    val recallable: Boolean get() = (action as? FunctionMenuAction.InsertToken)?.source != null
}

/** Approved F1–F4 bottom-tab overlay content. F3 has no rows but asks for a size. */
object FunctionMenuDefinitions {
    private fun token(hotkey: String, token: CalculatorToken) =
        FunctionMenuItem(
            hotkey,
            token.display,
            FunctionMenuAction.InsertToken(token.entryText, RecallSource.of(token), CatalogNeed.of(token))
        )

    private val items = mapOf(
        FunctionMenuTab.FRAC to listOf(
            FunctionMenuItem("1", "n/d", FunctionMenuAction.BeginFractionTemplate(false)),
            FunctionMenuItem("2", "Un/d", FunctionMenuAction.BeginFractionTemplate(true)),
            token("3", CalculatorSymbol.IMPROPER_OR_MIXED),
            token("4", CalculatorSymbol.FRACTION_OR_DECIMAL)
        ),
        FunctionMenuTab.FUNC to listOf(
            token("1", CalculatorFunction.ABSOLUTE_VALUE),
            token("2", CalculatorFunction.NUMERICAL_DERIVATIVE),
            token("3", CalculatorFunction.FUNCTION_INTEGRAL),
            token("4", CalculatorFunction.SUMMATION),
            token("5", CalculatorFunction.LOG_BASE),
            token("6", CalculatorFunction.SQUARE_ROOT),
            token("7", CalculatorFunction.INDEXED_ROOT),
            token("8", CalculatorSymbol.PERMUTATIONS),
            token("9", CalculatorSymbol.COMBINATIONS),
            token("0", CalculatorSymbol.FACTORIAL)
        ),
        FunctionMenuTab.MTRX to emptyList(),
        FunctionMenuTab.YVAR to
            CalculatorYFunction.entries.map { token(it.number.toString(), it) }
    )
    private val otherNames = listOf(GraphType.PARAMETRIC, GraphType.POLAR).associateWith { type ->
        type.equations.mapIndexed { index, name -> token("1234567890AB"[index].toString(), name) }
    }

    /** YVAR has the names of the graph type in use. */
    fun items(tab: FunctionMenuTab): List<FunctionMenuItem> =
        otherNames[GraphTypeMemory.type].takeIf { tab == FunctionMenuTab.YVAR } ?: items.getValue(tab)

    /** Rows in each of the two columns of YVAR. */
    fun columnRows(): Int = items(FunctionMenuTab.YVAR).size / 2
}

/**
 * Transient tab and row selection for an overlay. The view and open fraction under it stay as they
 * are, and [origin] says what can be entered there; a screen without an entry line sends tokens to Home.
 */
class FunctionMenuState(
    initialTab: FunctionMenuTab,
    val origin: CatalogOrigin,
    val matrixSize: MatrixSizeState = MatrixSizeState(),
    /** Why no grid can be entered there. */
    val matrixRefusal: String? = null
) {
    var selectedTabIndex = initialTab.ordinal
        private set

    /** Classic shows a matrix as text, so it has no use for a grid. */
    val tabs: List<FunctionMenuTab> = FunctionMenuTab.entries.filter { it != FunctionMenuTab.MTRX || !ScreenSettingsMemory.classic }
    private val selectedItemIndices = MutableList(FunctionMenuTab.entries.size) { 0 }

    val selectedTab: FunctionMenuTab get() = FunctionMenuTab.entries[selectedTabIndex]
    val items: List<FunctionMenuItem> get() = FunctionMenuDefinitions.items(selectedTab)

    var selectedItemIndex: Int
        get() = selectedItemIndices[selectedTabIndex]
        set(value) {
            selectedItemIndices[selectedTabIndex] = value.coerceIn(items.indices)
        }

    init {
        matrixSize.open()
    }

    val selectedItem: FunctionMenuItem get() = items[selectedItemIndex]

    /** Whether the origin cannot use [item]. Such a row does nothing. */
    fun refuses(item: FunctionMenuItem): Boolean = when (val action = item.action) {
        is FunctionMenuAction.InsertToken -> origin.menuRefusal(action.need)
        is FunctionMenuAction.BeginFractionTemplate -> origin.menuFractionRefusal()
    } != null

    fun selectTab(tab: FunctionMenuTab) {
        if (tab != selectedTab) matrixSize.open()
        selectedTabIndex = tab.ordinal
    }

    fun selectPreviousTab() = selectTab(tabs[(tabs.indexOf(selectedTab) - 1).coerceAtLeast(0)])

    fun selectNextTab() = selectTab(tabs[(tabs.indexOf(selectedTab) + 1).coerceAtMost(tabs.lastIndex)])

    fun navigateLeft() {
        if (selectedTab == FunctionMenuTab.YVAR && selectedItemIndex >= FunctionMenuDefinitions.columnRows()) {
            selectedItemIndex -= FunctionMenuDefinitions.columnRows()
        } else if (selectedTab != FunctionMenuTab.MTRX || !matrixSize.moveSideways(-1)) {
            selectPreviousTab()
        }
    }

    fun navigateRight() {
        if (selectedTab == FunctionMenuTab.YVAR && selectedItemIndex < FunctionMenuDefinitions.columnRows()) {
            selectedItemIndex += FunctionMenuDefinitions.columnRows()
        } else if (selectedTab != FunctionMenuTab.MTRX || !matrixSize.moveSideways(1)) {
            selectNextTab()
        }
    }

    fun selectPreviousItem() {
        if (selectedTab == FunctionMenuTab.MTRX) return matrixSize.move(-1)
        selectedItemIndex =
            if (selectedTab == FunctionMenuTab.YVAR) {
                (selectedItemIndex - 1).coerceAtLeast(columnStart())
            } else {
                selectedItemIndex - 1
            }
    }

    fun selectNextItem() {
        if (selectedTab == FunctionMenuTab.MTRX) return matrixSize.move(1)
        selectedItemIndex =
            if (selectedTab == FunctionMenuTab.YVAR) {
                (selectedItemIndex + 1).coerceAtMost(columnEnd())
            } else {
                selectedItemIndex + 1
            }
    }

    fun selectHotkey(hotkey: String): Boolean {
        val index = items.indexOfFirst { it.hotkey == hotkey }
        if (index < 0) return false
        selectedItemIndex = index
        return true
    }

    private fun columnStart(): Int =
        if (selectedItemIndex < FunctionMenuDefinitions.columnRows()) 0 else FunctionMenuDefinitions.columnRows()

    private fun columnEnd(): Int =
        if (selectedItemIndex < FunctionMenuDefinitions.columnRows()) {
            FunctionMenuDefinitions.columnRows() - 1
        } else {
            items.lastIndex
        }
}

/**
 * Structured fraction entry stays transient until it is complete, then emits a linear evaluator
 * token into the originating editor.
 */
class FractionTemplateState(
    val mixedNumber: Boolean,
    val targetView: CalculatorView,
    initialValues: List<String>? = null,
    val replacementStart: Int? = null,
    val originalToken: String? = null,
    reopenFromStart: Boolean = false
) {
    private val fields = (initialValues ?: List(if (mixedNumber) 3 else 2) { "" })
        .map { ExpressionField(it, FieldRole.FRACTION_BOX).apply { placeCursor(0) } }
    var selectedFieldIndex =
        if (originalToken == null || reopenFromStart) 0 else fields.lastIndex
        private set
    private val selected: ExpressionField get() = fields[selectedFieldIndex]

    /** Whether the line that gets this fraction takes it as the given text. */
    var fits: (String) -> Boolean = { true }

    init {
        require(fields.size == if (mixedNumber) 3 else 2)
    }

    fun fieldCount(): Int = fields.size

    fun field(index: Int): String = fields[index].text

    fun cursor(index: Int): Int = fields[index].cursor

    val isEmpty: Boolean get() = fields.all { it.text.isEmpty() }

    fun append(entry: String, insertMode: Boolean = false) {
        if (entry.isEmpty()) return
        val digit = entry.singleOrNull()?.takeIf(Char::isDigit)
        edit { if (digit != null) it.appendDigit(digit, insertMode) else it.append(entry, insertMode) }
    }

    fun appendSign(insertMode: Boolean = false) = edit { it.appendSign(insertMode) }

    fun deleteAtCursor() = selected.delete()

    /** Token-aware backward deletion within the active field only; stops safely at cursor 0. */
    fun backspace() = selected.backspace()

    /** Changes the selected box, unless the line would then have no room for the finished fraction. */
    private fun edit(change: (ExpressionField) -> Unit) {
        val text = selected.text
        val cursor = selected.cursor
        val length = expression("0").length
        change(selected)
        val changed = expression("0")
        if (changed.length <= length || fits(changed)) return
        selected.replace(text, cursor)
        EntryCapacity.refuse()
    }

    fun moveToEdge(end: Boolean) = selected.moveToEdge(end)

    fun clearSelectedField(): Boolean {
        if (selected.text.isEmpty()) return false
        selected.clearBox()
        return true
    }

    /** Returns true when movement passes the first field and the template should be exited. */
    fun moveLeft(): Boolean {
        if (selected.cursor > 0) {
            selected.moveLeft()
        } else if (selectedFieldIndex > 0) {
            selectedFieldIndex--
            selected.placeCursor(selected.text.length - 1)
        } else {
            return true
        }
        return false
    }

    /** Returns true when movement passes the final field and the template should be committed. */
    fun moveRight(): Boolean {
        if (selected.cursor < selected.text.length) {
            selected.moveRight()
        } else if (selectedFieldIndex < fields.lastIndex) {
            selectedFieldIndex++
            selected.placeCursor(0)
        } else {
            return true
        }
        return false
    }

    fun moveUp() {
        if (selected.moveVertically(-1)) return
        if (selectedFieldIndex > 0) {
            selectedFieldIndex--
            selected.placeCursor(minOf(selected.cursor, selected.text.length - 1))
        }
    }

    /** Returns true when Down passes the final field and the template should be committed. */
    fun moveDown(): Boolean {
        if (selected.moveVertically(1)) return false
        if (selectedFieldIndex == fields.lastIndex) return true
        selectedFieldIndex++
        return false
    }

    fun completedExpression(): String? = if (fields.any { it.text.isBlank() }) null else expression("")

    /** The stored text with [blank] in empty boxes. As in every template no box reaches into its neighbors. */
    private fun expression(blank: String): String =
        fields.joinToString(",", if (mixedNumber) "mixed(" else "frac(", ")") { TemplateNotation.closed(it.text.ifBlank { blank }) }

    companion object {
        fun reopen(
            token: String,
            start: Int,
            targetView: CalculatorView,
            fromStart: Boolean = false
        ): FractionTemplateState? {
            val fraction = ExpressionEditingTokens.parseStructuredFraction(token) ?: return null
            return FractionTemplateState(
                fraction.mixedNumber,
                targetView,
                fraction.fields,
                start,
                token,
                fromStart
            )
        }
    }
}
