package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.input.CalculatorKey

/** Visual category of a rectangular calculator keycap for palette selection. */
enum class CalculatorKeyKind {
    GRAPH,
    SECOND,
    ALPHA,
    FUNCTION,
    NUMBER,
    ENTER
}

/**
 * Declarative display legends for one rectangular physical key. Owned purely for Clean-typography
 * shell rendering; calculator input routing never reads or depends on label strings.
 */
data class CalculatorKeyLegend(
    val key: CalculatorKey,
    val kind: CalculatorKeyKind,
    val label: String,
    val second: String = "",
    val alpha: String = "",
    val bigLabel: Boolean = false
)

/**
 * Static legend table for all 46 rectangular Block Classic keys (the 4 D-pad arms carry directional
 * arrows on the shell texture). Every legend mirrors `scripts/generate_block_classic_assets.py`
 * and `BUTTON_MATRIX.md`; modifier state never alters these static key legends.
 */
object CalculatorKeyLegends {
    val rectangularKeys: List<CalculatorKeyLegend> = listOf(
        // Top graph row
        CalculatorKeyLegend(CalculatorKey.Y_EQUALS, CalculatorKeyKind.GRAPH, "Y=", "STAT\nPLOT", "F1"),
        CalculatorKeyLegend(CalculatorKey.WINDOW, CalculatorKeyKind.GRAPH, "WINDOW", "TBLSET", "F2"),
        CalculatorKeyLegend(CalculatorKey.ZOOM, CalculatorKeyKind.GRAPH, "ZOOM", "FORMAT", "F3"),
        CalculatorKeyLegend(CalculatorKey.TRACE, CalculatorKeyKind.GRAPH, "TRACE", "CALC", "F4"),
        CalculatorKeyLegend(CalculatorKey.GRAPH, CalculatorKeyKind.GRAPH, "GRAPH", "TABLE", "F5"),
        // Control cluster left of D-pad
        CalculatorKeyLegend(CalculatorKey.SECOND, CalculatorKeyKind.SECOND, "2nd"),
        CalculatorKeyLegend(CalculatorKey.MODE, CalculatorKeyKind.FUNCTION, "MODE", "QUIT"),
        CalculatorKeyLegend(CalculatorKey.DELETE, CalculatorKeyKind.FUNCTION, "DEL", "INS"),
        CalculatorKeyLegend(CalculatorKey.ALPHA, CalculatorKeyKind.ALPHA, "ALPHA", "A-LOCK"),
        CalculatorKeyLegend(CalculatorKey.VARIABLE, CalculatorKeyKind.FUNCTION, "X,T,θ,n", "LINK"),
        CalculatorKeyLegend(CalculatorKey.STAT, CalculatorKeyKind.FUNCTION, "STAT", "LIST"),
        // Main 7x5 keypad
        CalculatorKeyLegend(CalculatorKey.MATH, CalculatorKeyKind.FUNCTION, "MATH", "TEST", "A"),
        CalculatorKeyLegend(CalculatorKey.APPS, CalculatorKeyKind.FUNCTION, "APPS", "ANGLE", "B"),
        CalculatorKeyLegend(CalculatorKey.PROGRAM, CalculatorKeyKind.FUNCTION, "PRGM", "DRAW", "C"),
        CalculatorKeyLegend(CalculatorKey.VARS, CalculatorKeyKind.FUNCTION, "VARS", "DISTR"),
        CalculatorKeyLegend(CalculatorKey.CLEAR, CalculatorKeyKind.FUNCTION, "CLEAR"),
        CalculatorKeyLegend(CalculatorKey.RECIPROCAL, CalculatorKeyKind.FUNCTION, "x⁻¹", "MATRIX", "D", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.SIN, CalculatorKeyKind.FUNCTION, "SIN", "SIN⁻¹", "E"),
        CalculatorKeyLegend(CalculatorKey.COS, CalculatorKeyKind.FUNCTION, "COS", "COS⁻¹", "F"),
        CalculatorKeyLegend(CalculatorKey.TAN, CalculatorKeyKind.FUNCTION, "TAN", "TAN⁻¹", "G"),
        CalculatorKeyLegend(CalculatorKey.POWER, CalculatorKeyKind.FUNCTION, "^", "π", "H", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.SQUARE, CalculatorKeyKind.FUNCTION, "x²", "√", "I", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.COMMA, CalculatorKeyKind.FUNCTION, ",", "EE", "J", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.OPEN_PARENTHESIS, CalculatorKeyKind.FUNCTION, "(", "{", "K", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.CLOSE_PARENTHESIS, CalculatorKeyKind.FUNCTION, ")", "}", "L", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.DIVIDE, CalculatorKeyKind.FUNCTION, "÷", "e", "M", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.LOG, CalculatorKeyKind.FUNCTION, "LOG", "10ˣ", "N"),
        CalculatorKeyLegend(CalculatorKey.DIGIT_7, CalculatorKeyKind.NUMBER, "7", "u", "O", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.DIGIT_8, CalculatorKeyKind.NUMBER, "8", "v", "P", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.DIGIT_9, CalculatorKeyKind.NUMBER, "9", "w", "Q", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.MULTIPLY, CalculatorKeyKind.FUNCTION, "×", "[", "R", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.LN, CalculatorKeyKind.FUNCTION, "LN", "eˣ", "S"),
        CalculatorKeyLegend(CalculatorKey.DIGIT_4, CalculatorKeyKind.NUMBER, "4", "L4", "T", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.DIGIT_5, CalculatorKeyKind.NUMBER, "5", "L5", "U", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.DIGIT_6, CalculatorKeyKind.NUMBER, "6", "L6", "V", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.SUBTRACT, CalculatorKeyKind.FUNCTION, "−", "]", "W", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.STORE, CalculatorKeyKind.FUNCTION, "STO→", "RCL", "X"),
        CalculatorKeyLegend(CalculatorKey.DIGIT_1, CalculatorKeyKind.NUMBER, "1", "L1", "Y", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.DIGIT_2, CalculatorKeyKind.NUMBER, "2", "L2", "Z", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.DIGIT_3, CalculatorKeyKind.NUMBER, "3", "L3", "θ", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.ADD, CalculatorKeyKind.FUNCTION, "+", "MEM", "\"", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.ON, CalculatorKeyKind.FUNCTION, "ON", "OFF"),
        CalculatorKeyLegend(CalculatorKey.DIGIT_0, CalculatorKeyKind.NUMBER, "0", "CATALOG", "␣", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.DECIMAL, CalculatorKeyKind.NUMBER, ".", "i", ":", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.NEGATIVE, CalculatorKeyKind.NUMBER, "(−)", "ANS", "?", bigLabel = true),
        CalculatorKeyLegend(CalculatorKey.ENTER, CalculatorKeyKind.ENTER, "ENTER", "ENTRY", "SOLVE")
    )

    val byKey: Map<CalculatorKey, CalculatorKeyLegend> = rectangularKeys.associateBy { it.key }
}
