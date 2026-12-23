package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculusBox
import net.amathboi.mi84mod.client.calculator.CalculusKind
import net.amathboi.mi84mod.client.calculator.CalculusNotation
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.FieldRole

/** An open derivative, integral or summation. Its precision box is there only once it is asked for. */
class CalculusTemplateState private constructor(
    val kind: CalculusKind,
    private val saved: CalculusNotation.Call?,
    place: TemplatePlace
) : BoxTemplateState(place) {
    constructor(kind: CalculusKind, place: TemplatePlace) : this(kind, null, place)

    var boxes = kind.entryOrder.filter { it != CalculusBox.PRECISION || saved?.precision != null }
        private set
    override var fields = boxes.map(::newField)
        private set

    val selectedBox: CalculusBox get() = boxes[selectedIndex]
    val variableSelected: Boolean get() = selectedBox == CalculusBox.VARIABLE

    fun text(box: CalculusBox): String = boxes.indexOf(box).takeIf { it >= 0 }?.let { fields[it].text }.orEmpty()

    override val expression: String get() = CalculusNotation.text(kind, boxes.associateWith(::text))

    override fun originalStarts(): List<Int> = boxes.map { saved!!.fields.getValue(it).start }

    /** The box in the row above or below, which is not the variable's: that one is reached sideways. */
    override fun indexBeside(direction: Int): Int? {
        val rows = kind.rows.map { row -> row.filter(boxes::contains) }.filter { it.isNotEmpty() }
        val row = rows.indexOfFirst { selectedBox in it } + direction
        return rows.getOrNull(row)?.first { it != CalculusBox.VARIABLE }?.let(boxes::indexOf)
    }

    /** Names the variable and goes on. Returns false behind the last box, where that leaves the template. */
    fun nameVariable(symbol: Char): Boolean {
        active.replace(symbol.toString())
        return moveRight()
    }

    /**
     * A comma that would end the last argument asks for the precision instead. Returns false where it is an
     * ordinary comma, such as in a function's brackets.
     */
    fun askPrecision(): Boolean {
        if (kind.precisionLabel == null || selectedBox != kind.lastRequired) return false
        if (active.text.take(active.cursor).fold(0) { depth, it -> depth + (if (it in "({") 1 else if (it in ")}") -1 else 0) } > 0) {
            return false
        }
        if (CalculusBox.PRECISION !in boxes) {
            val index = selectedIndex + 1
            boxes = boxes.toMutableList().apply { add(index, CalculusBox.PRECISION) }
            fields = fields.toMutableList().apply { add(index, newField(CalculusBox.PRECISION)) }
        }
        select(boxes.indexOf(CalculusBox.PRECISION), atEnd = true)
        return true
    }

    private fun newField(box: CalculusBox) = ExpressionField(
        saved?.text(box).orEmpty(),
        when {
            box == CalculusBox.VARIABLE -> FieldRole.VARIABLE
            insidePiecewise -> FieldRole.PIECEWISE_BOX
            else -> FieldRole.BOX
        }
    )

    companion object {
        internal fun open(place: TemplatePlace): CalculusTemplateState? =
            CalculusNotation.parse(place.original.orEmpty())?.let { CalculusTemplateState(it.kind, it, place) }
    }
}
