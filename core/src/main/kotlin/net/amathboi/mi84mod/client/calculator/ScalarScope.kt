package net.amathboi.mi84mod.client.calculator

import java.util.EnumMap

/**
 * Scalar variables as one evaluation sees them. A binding hides the [stored] value of the same
 * variable while its expression is evaluated and never reaches a store.
 */
internal class ScalarScope(
    bindings: Map<CalculatorVariable, CalculatorScalarValue> = emptyMap(),
    private val stored: (CalculatorVariable) -> CalculatorScalarValue
) {
    private val bound =
        EnumMap<CalculatorVariable, CalculatorScalarValue>(CalculatorVariable::class.java).apply { putAll(bindings) }

    fun value(variable: CalculatorVariable): CalculatorScalarValue = bound[variable] ?: stored(variable)

    /** Evaluates [expression] with [variable] bound to [value], then restores the outer meaning. */
    fun <T> binding(variable: CalculatorVariable, value: CalculatorScalarValue, expression: () -> T): T {
        val outer = bound.put(variable, value)
        try {
            return expression()
        } finally {
            if (outer == null) bound.remove(variable) else bound[variable] = outer
        }
    }
}
