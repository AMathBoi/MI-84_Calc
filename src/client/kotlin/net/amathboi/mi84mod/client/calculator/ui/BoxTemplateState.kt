package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.EntryCapacity
import net.amathboi.mi84mod.client.calculator.ExpressionField

/**
 * Where an open template goes back to: the selected box of [outer], or else the entry line of [view]. It
 * replaces [original] at [start], or it is new and enters at the cursor as [insertMode] was when it opened.
 */
class TemplatePlace(
    val view: CalculatorView,
    val outer: BoxTemplateState? = null,
    val insertMode: Boolean = false,
    val start: Int? = null,
    val original: String? = null
)

/** An open template of boxes. What it is opened from keeps its text until the template is put back. */
sealed class BoxTemplateState(val place: TemplatePlace) {
    /** In the order Right goes through them. */
    abstract val fields: List<ExpressionField>
    var selectedIndex = 0
        private set

    val active: ExpressionField get() = fields[selectedIndex]
    val isEmpty: Boolean get() = fields.all { it.text.isEmpty() }
    val level: Int get() = (place.outer?.level ?: 0) + 1

    /** Whether this is a piecewise template or stands in one, which cannot hold another. */
    val insidePiecewise: Boolean get() = this is PiecewiseTemplateState || place.outer?.insidePiecewise == true

    /** The stored text, in which no box can reach into its neighbours. */
    abstract val expression: String

    /** Length of the outermost template with this one put back into it. */
    private val storedLength: Int
        get() = expression.length + (place.outer?.let { it.storedLength - (place.original?.length ?: 0) } ?: 0)

    /** Returns false at the start of the first field, where Left leaves the template. */
    fun moveLeft(): Boolean {
        if (active.cursor > 0) active.moveLeft()
        else if (selectedIndex > 0) select(selectedIndex - 1, atEnd = true)
        else return false
        return true
    }

    /** Returns false at the end of the last field, where Right leaves the template. */
    fun moveRight(): Boolean {
        if (active.cursor < active.text.length) active.moveRight()
        else if (selectedIndex < fields.lastIndex) select(selectedIndex + 1, atEnd = false)
        else return false
        return true
    }

    /** Up or down, to the box that is drawn there. Returns false where that leaves the template. */
    fun moveVertically(direction: Int): Boolean {
        if (active.moveVertically(direction)) return true
        select(indexBeside(direction) ?: return false, active.cursor)
        return true
    }

    protected abstract fun indexBeside(direction: Int): Int?

    /** Where each field starts in the text the template was opened from. */
    protected abstract fun originalStarts(): List<Int>

    fun select(index: Int, atEnd: Boolean) = select(index, if (atEnd) fields[index].text.length else 0)

    private fun select(index: Int, cursor: Int) {
        selectedIndex = index
        active.placeCursor(cursor)
    }

    /**
     * Selects the field at [position] of the text the template was opened from, such as the place of an
     * error, and returns the position in that field.
     */
    fun selectAt(position: Int): Int {
        val starts = originalStarts()
        val index = starts.indices.filter { starts[it] <= position }.maxByOrNull(starts::get)
            ?: starts.indices.minBy(starts::get)
        select(index, position - starts[index])
        return position - starts[index]
    }

    /** Changes the selected field, unless the outermost template would then grow past what is stored. */
    fun edit(change: (ExpressionField) -> Unit) {
        val length = storedLength
        val text = active.text
        val cursor = active.cursor
        change(active)
        if (storedLength <= maxOf(length, EntryCapacity.MAXIMUM_TEMPLATE_LENGTH)) return
        active.replace(text, cursor)
        EntryCapacity.refuse()
    }

    /** Whether the selected field may hold [changed]. */
    fun holds(changed: String): Boolean {
        val text = active.text
        val cursor = active.cursor
        if (!active.accepts(changed)) return false
        active.replace(changed)
        return (storedLength <= EntryCapacity.MAXIMUM_TEMPLATE_LENGTH).also { active.replace(text, cursor) }
    }

    companion object {
        /** Nested as deep as this, a template no longer opens, and its name is typed as text instead. */
        const val MAXIMUM_LEVEL = 4

        /** Opens the stored text at [place], in its first or last field, or null when it is no template. */
        fun reopen(place: TemplatePlace, atEnd: Boolean): BoxTemplateState? =
            (PiecewiseTemplateState.open(place) ?: CalculusTemplateState.open(place))
                ?.apply { select(if (atEnd) fields.lastIndex else 0, atEnd) }
    }
}
