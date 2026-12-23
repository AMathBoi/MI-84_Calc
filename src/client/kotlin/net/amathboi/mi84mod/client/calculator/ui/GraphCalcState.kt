package net.amathboi.mi84mod.client.calculator.ui

import java.math.BigDecimal
import net.amathboi.mi84mod.client.calculator.ExpressionField
import net.amathboi.mi84mod.client.calculator.GraphCalculationKind
import net.amathboi.mi84mod.client.calculator.GraphOutcome
import net.amathboi.mi84mod.client.calculator.GraphQuestion

/**
 * The running item of the CALC menu: what it has been told, and then what it found. The next answer is where the
 * cursor of [CalculatorUiState.trace] stands, or what is typed in [entry]. It ends together with that cursor.
 */
class GraphCalcState(val kind: GraphCalculationKind) {
    private val given = mutableListOf<BigDecimal>()

    /** The curves by their place in Y=, as far as they are settled. */
    var curves: List<Int> = emptyList()
        private set

    /** The bounds, limits and guess answered so far. */
    val points: List<BigDecimal> get() = given

    /** `X=` with what is typed. `value` has nothing else to ask with. */
    var entry: ExpressionField? = if (kind == GraphCalculationKind.VALUE) ExpressionField() else null

    var result: GraphOutcome.Found? = null
        private set

    /** What the question or result on the screen was made from, for the controller to notice a change, and when it last looked. */
    var basis: Any? = null
    var revision = -1

    /** Whether the status line still names the item. Enter on a result ends that. */
    var named = true

    val question: GraphQuestion? get() = if (result != null) null else kind.questions[given.size + curveAnswers]
    val lastQuestion: Boolean get() = question == kind.questions.last()

    /** Up and Down can still choose the curve: at the first question, or where a curve is asked for. */
    val choosesCurve: Boolean get() = question.let { it != null && (it == kind.questions.first() || it.asksCurve) }

    private val curveAnswers: Int get() = if (kind == GraphCalculationKind.INTERSECT) curves.size else 0

    /** The bounds and limits that keep a line on the graph. */
    val marks: List<Pair<GraphQuestion, BigDecimal>>
        get() = if (result != null) emptyList() else kind.questions.filterNot(GraphQuestion::asksCurve).zip(given).filter { it.first.marksAnswer }

    fun chooseCurve(function: Int) {
        curves = curves + function
    }

    /** Takes the answer at the cursor on [function], which the first one settles as the curve. */
    fun answer(function: Int, point: BigDecimal) {
        settleCurve(function)
        given += point
    }

    fun settleCurve(function: Int) {
        if (curves.isEmpty()) curves = listOf(function)
    }

    /** Back to the first question, for bounds in the wrong order. */
    fun askAgain() {
        given.clear()
        if (kind != GraphCalculationKind.INTERSECT) curves = emptyList()
    }

    fun show(found: GraphOutcome.Found) {
        entry = null
        result = found
    }
}
