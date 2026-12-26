package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.CalculatorColorway
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFrame
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationControl

/**
 * Presentation chrome in the selected colorway: the collapsible close/help/settings/side/size/reset
 * strip beside the calculator and the inventory badge icon. Icons are 8x8 pixel patterns drawn in whole GUI units.
 */
object CalculatorChrome {
    private const val LCD = 0xFFC8D2BC.toInt()
    private const val SECOND = 0xFF3FA9DF.toInt()
    private const val ICON_INSET = 2

    private data class ChromePalette(
        val face: Int,
        val disabledFace: Int,
        val edge: Int,
        val disabledEdge: Int,
        val ink: Int,
        val disabledInk: Int,
        val hover: Int,
        val keyboardFocus: Int
    )

    private val palettes = mapOf(
        CalculatorColorway.TRADITIONAL_WHITE to ChromePalette(
            face = 0xFFECECE7.toInt(),
            disabledFace = 0xFFD9DAD4.toInt(),
            edge = 0xFF3A3D40.toInt(),
            disabledEdge = 0xFF8C9094.toInt(),
            ink = 0xFF2B2E31.toInt(),
            disabledInk = 0xFF8A8E92.toInt(),
            hover = 0xFF1F86D6.toInt(),
            keyboardFocus = 0xFFD97706.toInt()
        ),
        CalculatorColorway.BLACK to ChromePalette(
            face = 0xFF2A2E32.toInt(),
            disabledFace = 0xFF1F2225.toInt(),
            edge = 0xFF08090A.toInt(),
            disabledEdge = 0xFF363A3F.toInt(),
            ink = 0xFFEEF0EE.toInt(),
            disabledInk = 0xFF6B7178.toInt(),
            hover = 0xFF5CC0FF.toInt(),
            keyboardFocus = 0xFFFFB74D.toInt()
        ),
        CalculatorColorway.GRAPHITE to ChromePalette(
            face = 0xFF686E75.toInt(),
            disabledFace = 0xFF585E64.toInt(),
            edge = 0xFF25282B.toInt(),
            disabledEdge = 0xFF474C52.toInt(),
            ink = 0xFFF4F5F0.toInt(),
            disabledInk = 0xFF9EA4AA.toInt(),
            hover = 0xFF8FD6FF.toInt(),
            keyboardFocus = 0xFFFFCC66.toInt()
        )
    )

    private val collapseIcon = listOf(
        "........", "...##...", "..####..", ".##..##.", "##....##", "#......#", "........", "........"
    )
    private val expandIcon = collapseIcon.reversed()

    private val icons = mapOf(
        CalculatorPresentationControl.CLOSE to listOf(
            "##....##", ".##..##.", "..####..", "...##...", "..####..", ".##..##.", "##....##", "........"
        ),
        CalculatorPresentationControl.HELP to listOf(
            "..####..", ".##..##.", ".....##.", "....##..", "...##...", "........", "...##...", "...##..."
        ),
        CalculatorPresentationControl.SETTINGS to listOf(
            ".#.##.#.", "..####..", ".##..##.", "###..###", "###..###", ".##..##.", "..####..", ".#.##.#."
        ),
        CalculatorPresentationControl.SWAP_SIDE to listOf(
            ".....#..", "########", ".....#..", "........", "..#.....", "########", "..#.....", "........"
        ),
        CalculatorPresentationControl.SMALLER to listOf(
            "........", "........", "........", "########", "########", "........", "........", "........"
        ),
        CalculatorPresentationControl.LARGER to listOf(
            "...##...", "...##...", "...##...", "########", "########", "...##...", "...##...", "...##..."
        ),
        CalculatorPresentationControl.RESET to listOf(
            ".#.###..", ".##...#.", ".###...#", ".......#", "#......#", ".#....#.", "..####..", "........"
        )
    )

    /** Draws the control strip with availability and keyboard-focus styling; returns hovered control. */
    fun renderControls(
        canvas: LcdCanvas,
        frame: CalculatorFrame,
        colorway: CalculatorColorway,
        mouseX: Int,
        mouseY: Int,
        focusedControl: CalculatorPresentationControl? = null
    ): CalculatorPresentationControl? {
        val palette = palettes.getValue(colorway)
        var hovered: CalculatorPresentationControl? = null
        frame.controls.forEach { control ->
            val bounds = frame.controlBounds(control)
            val available = frame.isControlAvailable(control)
            val isHovered = bounds.contains(mouseX.toDouble(), mouseY.toDouble())
            val isFocused = focusedControl == control
            if (isHovered) hovered = control
            val border = when {
                isFocused -> palette.keyboardFocus
                isHovered && available -> palette.hover
                isHovered -> palette.edge
                available -> palette.edge
                else -> palette.disabledEdge
            }
            val face = if (available) palette.face else palette.disabledFace
            val ink = if (available) palette.ink else palette.disabledInk
            canvas.fill(bounds.left, bounds.top, bounds.right, bounds.bottom, border)
            canvas.fill(bounds.left + 1, bounds.top + 1, bounds.right - 1, bounds.bottom - 1, face)
            drawPattern(canvas, icon(control, frame), bounds.left + ICON_INSET, bounds.top + ICON_INSET, ink)
        }
        return hovered
    }

    private fun icon(control: CalculatorPresentationControl, frame: CalculatorFrame): List<String> = when {
        control != CalculatorPresentationControl.TOGGLE_TOOLBAR -> icons.getValue(control)
        frame.toolbarCollapsed -> expandIcon
        else -> collapseIcon
    }

    /** A 10x14 pixel calculator in the colorway: body, LCD, a cyan 2nd key and a key grid. */
    fun drawCalculatorIcon(canvas: LcdCanvas, x: Int, y: Int, colorway: CalculatorColorway) {
        val palette = palettes.getValue(colorway)
        val keyColor = if (colorway == CalculatorColorway.TRADITIONAL_WHITE) palette.edge else palette.ink
        canvas.fill(x, y, x + 10, y + 14, palette.edge)
        canvas.fill(x + 1, y + 1, x + 9, y + 13, palette.face)
        canvas.fill(x + 2, y + 2, x + 8, y + 6, LCD)
        for (row in 0 until 3) {
            for (column in 0 until 3) {
                val color = if (row == 0 && column == 0) SECOND else keyColor
                val keyX = x + 2 + column * 2
                val keyY = y + 7 + row * 2
                canvas.fill(keyX, keyY, keyX + 1, keyY + 1, color)
            }
        }
    }

    fun drawPattern(canvas: LcdCanvas, rows: List<String>, x: Int, y: Int, color: Int) {
        rows.forEachIndexed { row, pattern ->
            pattern.forEachIndexed { column, cell ->
                if (cell == '#') canvas.fill(x + column, y + row, x + column + 1, y + row + 1, color)
            }
        }
    }
}
