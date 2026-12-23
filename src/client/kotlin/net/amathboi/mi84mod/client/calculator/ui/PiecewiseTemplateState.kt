package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.FieldRole
import net.amathboi.mi84mod.client.calculator.PiecewiseNotation

/** The question asked before a piecewise template opens. The number of pieces is fixed afterwards. */
class PieceCountState {
    enum class Choice { COUNT, OK, CLEAR }

    var count = 3
        private set
    var choice = Choice.COUNT
        private set

    /** Left and Right change the number, which wraps, or go between the two buttons under it. */
    fun move(direction: Int) {
        if (choice == Choice.COUNT) count = Math.floorMod(count - 1 + direction, PiecewiseNotation.MAXIMUM_PIECES) + 1
        else choice = if (direction < 0) Choice.OK else Choice.CLEAR
    }

    fun up() {
        choice = Choice.COUNT
    }

    fun down() {
        if (choice == Choice.COUNT) choice = Choice.OK
    }

    fun choose(count: Int) {
        if (count !in 1..PiecewiseNotation.MAXIMUM_PIECES) return
        this.count = count
        choice = Choice.OK
    }
}

/** An open piecewise template: one value and one condition box per piece. */
class PiecewiseTemplateState private constructor(texts: List<String>, place: TemplatePlace) : BoxTemplateState(place) {
    constructor(pieces: Int, place: TemplatePlace) : this(List(pieces * 2) { "" }, place)

    override val fields = texts.map { ExpressionField(it, FieldRole.PIECEWISE_BOX) }
    val pieces: Int get() = fields.size / 2
    val selectedPiece: Int get() = selectedIndex / 2
    val conditionSelected: Boolean get() = selectedIndex % 2 == 1
    override val expression: String get() = PiecewiseNotation.text(fields.map { it.text })

    /** The same column of the next piece. */
    override fun indexBeside(direction: Int): Int? = (selectedIndex + 2 * direction).takeIf { it in fields.indices }

    override fun originalStarts(): List<Int> = PiecewiseNotation.fields(place.original.orEmpty())!!.map { it.start }

    companion object {
        internal fun open(place: TemplatePlace): PiecewiseTemplateState? =
            PiecewiseNotation.fields(place.original.orEmpty())?.let { fields ->
                PiecewiseTemplateState(fields.map { it.text }, place)
            }
    }
}
