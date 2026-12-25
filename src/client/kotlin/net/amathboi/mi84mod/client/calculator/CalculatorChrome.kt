package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.BadgePlacement
import net.amathboi.mi84mod.client.calculator.ui.CalculatorBindingLabels
import net.amathboi.mi84mod.client.calculator.ui.CalculatorClickSound
import net.amathboi.mi84mod.client.calculator.ui.CalculatorColorway
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFrame
import net.amathboi.mi84mod.client.calculator.ui.CalculatorKeyHints
import net.amathboi.mi84mod.client.calculator.ui.CalculatorNarration
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationControl
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.amathboi.mi84mod.client.calculator.ui.KeyHintContent
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.narration.NarratedElementType
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.screens.inventory.tooltip.BelowOrAboveWidgetTooltipPositioner
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents

/**
 * Presentation chrome in the selected colorway: the collapsible close/help/settings/side/size/reset
 * strip beside the calculator, anchored tooltips, quiet click sound, and the inventory badge icon. Icons are 8x8 pixel patterns drawn in whole GUI units.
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
        guiGraphics: GuiGraphics,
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
            guiGraphics.fill(bounds.left, bounds.top, bounds.right, bounds.bottom, border)
            guiGraphics.fill(bounds.left + 1, bounds.top + 1, bounds.right - 1, bounds.bottom - 1, face)
            drawPattern(guiGraphics, icon(control, frame), bounds.left + ICON_INSET, bounds.top + ICON_INSET, ink)
        }
        return hovered
    }

    private fun icon(control: CalculatorPresentationControl, frame: CalculatorFrame): List<String> = when {
        control != CalculatorPresentationControl.TOGGLE_TOOLBAR -> icons.getValue(control)
        frame.toolbarCollapsed -> expandIcon
        else -> collapseIcon
    }

    fun tooltip(
        control: CalculatorPresentationControl,
        frame: CalculatorFrame,
        bindings: CalculatorBindingLabels
    ): Component = Component.literal(CalculatorNarration.describeControl(control, frame, bindings))

    fun showControlTooltip(
        control: CalculatorPresentationControl,
        frame: CalculatorFrame,
        bindings: CalculatorBindingLabels,
        anchorToControl: Boolean
    ) {
        val screen = Minecraft.getInstance().screen ?: return
        val text = tooltip(control, frame, bindings)
        if (anchorToControl) {
            val rect = frame.controlBounds(control)
            screen.setTooltipForNextRenderPass(
                Tooltip.create(text),
                BelowOrAboveWidgetTooltipPositioner(toScreenRectangle(rect)),
                true
            )
        } else {
            screen.setTooltipForNextRenderPass(text)
        }
    }

    private fun showKeyHintTooltip(hint: KeyHintContent, anchorRect: GuiRect) {
        val screen = Minecraft.getInstance().screen ?: return
        val font = Minecraft.getInstance().font
        screen.setTooltipForNextRenderPass(
            hint.lines.flatMap { font.split(Component.literal(it), 220) },
            BelowOrAboveWidgetTooltipPositioner(toScreenRectangle(anchorRect)),
            true
        )
    }

    /** Toolbar tooltips, plus a hint for the key selected with the keyboard. Hovering a key shows nothing. */
    fun renderActiveTooltip(
        frame: CalculatorFrame,
        hoveredControl: CalculatorPresentationControl?,
        focusedControl: CalculatorPresentationControl?,
        focusedKey: CalculatorKeyLayout.KeyHitbox?,
        hintsEnabled: Boolean,
        activeLayer: ModifierLayer,
        alphaLocked: Boolean,
        bindings: CalculatorBindingLabels
    ) {
        when {
            hoveredControl != null -> showControlTooltip(hoveredControl, frame, bindings, anchorToControl = false)
            focusedControl != null -> showControlTooltip(focusedControl, frame, bindings, anchorToControl = true)
            hintsEnabled && focusedKey != null -> showKeyHintTooltip(
                CalculatorKeyHints.buildHint(focusedKey.key, activeLayer, alphaLocked, bindings, keypadFocused = true),
                frame.keyScreenBounds(focusedKey)
            )
        }
    }

    fun playClickSound(setting: CalculatorClickSound) {
        if (setting != CalculatorClickSound.QUIET) return
        Minecraft.getInstance().soundManager.play(
            SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.15f, 0.2f)
        )
    }

    /** A 10x14 pixel calculator in the colorway: body, LCD, a cyan 2nd key and a key grid. */
    fun drawCalculatorIcon(guiGraphics: GuiGraphics, x: Int, y: Int, colorway: CalculatorColorway) {
        val palette = palettes.getValue(colorway)
        val keyColor = if (colorway == CalculatorColorway.TRADITIONAL_WHITE) palette.edge else palette.ink
        guiGraphics.fill(x, y, x + 10, y + 14, palette.edge)
        guiGraphics.fill(x + 1, y + 1, x + 9, y + 13, palette.face)
        guiGraphics.fill(x + 2, y + 2, x + 8, y + 6, LCD)
        for (row in 0 until 3) {
            for (column in 0 until 3) {
                val color = if (row == 0 && column == 0) SECOND else keyColor
                val keyX = x + 2 + column * 2
                val keyY = y + 7 + row * 2
                guiGraphics.fill(keyX, keyY, keyX + 1, keyY + 1, color)
            }
        }
    }

    private fun toScreenRectangle(rect: GuiRect): ScreenRectangle =
        ScreenRectangle(rect.left, rect.top, rect.right - rect.left, rect.bottom - rect.top)

    fun drawPattern(guiGraphics: GuiGraphics, rows: List<String>, x: Int, y: Int, color: Int) {
        rows.forEachIndexed { row, pattern ->
            pattern.forEachIndexed { column, cell ->
                if (cell == '#') guiGraphics.fill(x + column, y + row, x + column + 1, y + row + 1, color)
            }
        }
    }
}

/** Inventory badge that opens/toggles the calculator; replaces the ambiguous 0.3 `X` button. */
class CalculatorBadge(onPress: OnPress) :
    Button(0, 0, SIZE, SIZE, Component.translatable("mi84_calc.badge"), onPress, DEFAULT_NARRATION) {
    private var lastTooltipKey: String? = null

    init {
        refreshTooltip()
    }

    /** Shows the badge at [bounds], or hides it when there is no place for it. */
    fun moveTo(bounds: GuiRect?) {
        visible = bounds != null
        bounds?.let { setPosition(it.left, it.top) }
    }

    private fun refreshTooltip() {
        val bindings = CalculatorKeyMappings.bindingLabels()
        val keyLabel = bindings.displayOrUnbound(bindings.toggleCalculator)
        if (keyLabel != lastTooltipKey) {
            lastTooltipKey = keyLabel
            setTooltip(Tooltip.create(Component.translatable("mi84_calc.badge.tooltip", keyLabel)))
        }
    }

    override fun renderWidget(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        refreshTooltip()
        super.renderWidget(guiGraphics, mouseX, mouseY, delta)
    }

    override fun renderString(guiGraphics: GuiGraphics, font: Font, color: Int) {
        CalculatorChrome.drawCalculatorIcon(
            guiGraphics,
            x + (SIZE - 10) / 2,
            y + (SIZE - 14) / 2,
            CalculatorUiPreferenceStore.shared.preferences.colorway
        )
    }

    override fun updateWidgetNarration(narrationElementOutput: NarrationElementOutput) {
        val narration = CalculatorNarration.describeBadge(CalculatorKeyMappings.bindingLabels())
        narrationElementOutput.add(NarratedElementType.TITLE, Component.literal(narration.title))
        narrationElementOutput.add(NarratedElementType.USAGE, Component.literal(narration.usage))
    }

    companion object {
        const val SIZE = BadgePlacement.SIZE
    }
}
