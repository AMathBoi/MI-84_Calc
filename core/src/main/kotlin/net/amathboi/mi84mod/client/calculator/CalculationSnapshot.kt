package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal

/**
 * An immutable copy of everything an evaluation may read. A calculation works on this copy, so it
 * needs no store while it runs and later changes cannot reach it. Equal copies give equal results.
 */
data class CalculationSnapshot(
    override val usesDegrees: Boolean,
    override val complexFormat: ComplexFormat,
    override val fractionForm: FractionForm,
    override val automaticFractions: Boolean,
    override val previousAnswer: CalculatorValue?,
    override val previousAnswerForm: FractionForm?,
    private val scalars: Map<CalculatorVariable, CalculatorScalarValue>,
    private val expressions: Map<CalculatorNamedVariable, String>,
    private val listValues: Map<String, CalculatorListValue>,
    private val matrices: Map<CalculatorMatrixName, CalculatorMatrixValue>,
    private val statistics: Map<CalculatorStatisticsVariable, BigDecimal>,
    private val notation: NumberNotation,
    private val decimals: Int?,
    override val randomState: Long,
    override val graphType: GraphType
) : CalculatorEvaluationEnvironment {
    override val lists = CalculatorListStore(listValues::get)

    override fun scalar(variable: CalculatorVariable) = scalars.getValue(variable)
    override fun matrix(name: CalculatorMatrixName) = matrices[name]
    override fun statistic(variable: CalculatorStatisticsVariable) = statistics[variable]
    override fun expressionFor(variable: CalculatorNamedVariable) = expressions[variable]
    override fun formatNumber(value: BigDecimal) = CalculatorNumberFormat.format(value, notation, decimals)

    companion object {
        /** Reads the persistent stores; only the thread that owns them may call this. */
        fun take(previousAnswer: CalculatorValue?, previousAnswerForm: FractionForm?) = CalculationSnapshot(
            ModeSettingsMemory.usesDegrees(),
            ModeSettingsMemory.complexFormat(),
            ModeSettingsMemory.fractionForm(),
            ModeSettingsMemory.automaticFractions(),
            previousAnswer,
            previousAnswerForm,
            CalculatorVariable.entries.associateWith(CalculatorVariableMemory::value),
            CalculatorTokens.namedVariables.mapNotNull { name -> storedExpression(name)?.let { name to it } }.toMap(),
            CalculatorListMemory.names().mapNotNull { name -> CalculatorListMemory.value(name)?.let { name to it } }.toMap(),
            CalculatorMatrixMemory.all(),
            CalculatorStatisticsMemory.current.values,
            ModeSettingsMemory.numberNotation(),
            ModeSettingsMemory.fixedDecimals(),
            CalculatorRandomMemory.state,
            GraphTypeMemory.type
        )

        /** Text a Y function or a Window/Zoom setting holds now, or null when it has none. */
        fun storedExpression(variable: CalculatorNamedVariable): String? = when (variable) {
            is CalculatorWindowVariable -> WindowSettingsMemory.value(variable.ordinal)
            is CalculatorZoomVariable -> ZoomMemory.value(variable.field)
            is CalculatorEquationName -> YEqualsMemory.equation(variable.slot).ifEmpty { null }
        }
    }
}
