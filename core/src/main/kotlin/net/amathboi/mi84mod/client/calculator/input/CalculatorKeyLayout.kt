package net.amathboi.mi84mod.client.calculator.input

/**
 * Block Classic physical layout in GUI units (one texel of `block_classic.png` per unit).
 * This file deliberately contains no calculator behavior. Rectangles match
 * `scripts/generate_block_classic_assets.py`; tests compare them with the generated texture.
 */
object CalculatorKeyLayout {
    const val SOURCE_WIDTH = 160
    const val SOURCE_HEIGHT = 332

    /** Physical LCD, including the fixed status strip at its top. */
    const val LCD_X = 9
    const val LCD_Y = 21
    const val LCD_WIDTH = 142
    const val LCD_HEIGHT = 84
    const val STATUS_STRIP_HEIGHT = 9

    /** The branded top and screen bezel above the first key legends act as the drag handle. */
    const val KEYPAD_TOP = 115

    private const val KEY_WIDTH = 24
    private const val KEY_HEIGHT = 12
    private const val TALL_KEY_HEIGHT = 13
    private val COLUMN_X = intArrayOf(14, 41, 68, 95, 122)

    data class KeyHitbox(
        val key: CalculatorKey,
        val sourceX: Int,
        val sourceY: Int,
        val width: Int,
        val height: Int
    ) {
        fun contains(
            mouseX: Double,
            mouseY: Double,
            widgetX: Int,
            widgetY: Int,
            widgetWidth: Int,
            widgetHeight: Int
        ): Boolean {
            val scaleX = widgetWidth.toDouble() / SOURCE_WIDTH
            val scaleY = widgetHeight.toDouble() / SOURCE_HEIGHT
            val left = widgetX + sourceX * scaleX
            val top = widgetY + sourceY * scaleY
            return mouseX >= left && mouseX < left + width * scaleX &&
                mouseY >= top && mouseY < top + height * scaleY
        }
    }

    val keys: List<KeyHitbox> = listOf(
        row(127, TALL_KEY_HEIGHT, CalculatorKey.Y_EQUALS, CalculatorKey.WINDOW, CalculatorKey.ZOOM, CalculatorKey.TRACE, CalculatorKey.GRAPH),
        row(148, KEY_HEIGHT, CalculatorKey.SECOND, CalculatorKey.MODE, CalculatorKey.DELETE),
        row(168, KEY_HEIGHT, CalculatorKey.ALPHA, CalculatorKey.VARIABLE, CalculatorKey.STAT),
        // Plus-shaped D-pad arms; the fixed centre hub between them is not a key.
        listOf(
            KeyHitbox(CalculatorKey.UP, 114, 144, 13, 12),
            KeyHitbox(CalculatorKey.LEFT, 97, 156, 17, 13),
            KeyHitbox(CalculatorKey.RIGHT, 127, 156, 17, 13),
            KeyHitbox(CalculatorKey.DOWN, 114, 169, 13, 12)
        ),
        row(188, KEY_HEIGHT, CalculatorKey.MATH, CalculatorKey.APPS, CalculatorKey.PROGRAM, CalculatorKey.VARS, CalculatorKey.CLEAR),
        row(208, KEY_HEIGHT, CalculatorKey.RECIPROCAL, CalculatorKey.SIN, CalculatorKey.COS, CalculatorKey.TAN, CalculatorKey.POWER),
        row(228, KEY_HEIGHT, CalculatorKey.SQUARE, CalculatorKey.COMMA, CalculatorKey.OPEN_PARENTHESIS, CalculatorKey.CLOSE_PARENTHESIS, CalculatorKey.DIVIDE),
        row(248, KEY_HEIGHT, CalculatorKey.LOG, CalculatorKey.DIGIT_7, CalculatorKey.DIGIT_8, CalculatorKey.DIGIT_9, CalculatorKey.MULTIPLY),
        row(268, KEY_HEIGHT, CalculatorKey.LN, CalculatorKey.DIGIT_4, CalculatorKey.DIGIT_5, CalculatorKey.DIGIT_6, CalculatorKey.SUBTRACT),
        row(288, KEY_HEIGHT, CalculatorKey.STORE, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2, CalculatorKey.DIGIT_3, CalculatorKey.ADD),
        row(308, TALL_KEY_HEIGHT, CalculatorKey.ON, CalculatorKey.DIGIT_0, CalculatorKey.DECIMAL, CalculatorKey.NEGATIVE, CalculatorKey.ENTER)
    ).flatten()

    fun hitbox(key: CalculatorKey): KeyHitbox = keys.first { it.key == key }

    fun hitTest(
        mouseX: Double,
        mouseY: Double,
        widgetX: Int,
        widgetY: Int,
        widgetWidth: Int,
        widgetHeight: Int
    ): CalculatorKey? = keyAt(mouseX, mouseY, widgetX, widgetY, widgetWidth, widgetHeight)?.key

    fun keyAt(
        mouseX: Double,
        mouseY: Double,
        widgetX: Int,
        widgetY: Int,
        widgetWidth: Int,
        widgetHeight: Int
    ): KeyHitbox? = keys.firstOrNull {
        it.contains(mouseX, mouseY, widgetX, widgetY, widgetWidth, widgetHeight)
    }

    private fun row(y: Int, height: Int, vararg keys: CalculatorKey): List<KeyHitbox> =
        keys.mapIndexed { index, key -> KeyHitbox(key, COLUMN_X[index], y, KEY_WIDTH, height) }
}
