package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorRecall
import net.amathboi.mi84mod.client.calculator.RecallContent
import net.amathboi.mi84mod.client.calculator.RecallKind
import net.amathboi.mi84mod.client.calculator.RecallSource

/**
 * The RCL prompt over the editor it was opened from. The view underneath stays active, so its text,
 * cursor and open fraction are untouched until the copy is made. Session state; never saved.
 */
class RecallState(val origin: CatalogOrigin) {
    var source: RecallSource? = null
        private set
    var content: RecallContent? = null
        private set
    private var rejectedLength: Int? = null

    /** Why nothing can be copied here, or null when a copy can be tried. */
    val refusal: String?
        get() {
            if (origin.accepts.isEmpty()) return origin.reason
            val name = source?.label ?: return null
            val contents = content ?: return if (source is RecallSource.Matrix || source is RecallSource.Statistic || source == RecallSource.RegressionEquation) "$name is not defined." else "$name no longer exists."
            return when {
                !accepts(contents.kind) -> origin.reason
                rejectedLength != null -> "Too long: $rejectedLength characters do not fit on this line."
                else -> null
            }
        }

    /** The line above the prompt: a refusal, or the text Enter copies. */
    val message: String?
        get() = refusal ?: content?.text?.ifEmpty { "${source?.label} is empty." }

    /** A chosen name stays until [clear], as on the reference calculator. */
    fun choose(source: RecallSource) {
        if (this.source != null) return
        this.source = source
        refresh()
    }

    /** Reads the store again, so a copy never uses contents that changed while the prompt was open. */
    fun refresh() {
        content = source?.let(CalculatorRecall::contents)
        rejectedLength = null
    }

    /** Records that the editor had no room for [length] characters. */
    fun reject(length: Int) {
        rejectedLength = length
    }

    /** Removes the chosen name, or returns false when there was none. */
    fun clear(): Boolean {
        if (source == null) return false
        source = null
        refresh()
        return true
    }

    private fun accepts(kind: RecallKind): Boolean = when (kind) {
        RecallKind.REAL, RecallKind.EXPRESSION -> CatalogNeed.REAL in origin.accepts
        RecallKind.COMPLEX -> CatalogNeed.COMPLEX in origin.accepts
        // Other lines need one number, and the contents of a list are none.
        RecallKind.LIST -> origin == CatalogOrigin.HOME || origin == CatalogOrigin.LIST_CELL
        RecallKind.MATRIX -> CatalogNeed.COMMAND in origin.accepts
    }
}
