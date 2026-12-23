package net.amathboi.mi84mod.client.calculator

import kotlin.math.ceil
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout
import net.amathboi.mi84mod.client.calculator.ui.CalculatorColorway
import net.amathboi.mi84mod.client.calculator.ui.CalculatorKeyKind
import net.amathboi.mi84mod.client.calculator.ui.CalculatorKeyLegend
import net.amathboi.mi84mod.client.calculator.ui.CalculatorKeyLegends
import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.resources.ResourceLocation

/**
 * Draws the static Block Classic shell for the selected colorway and typography, the runtime
 * package version, and independent pointer/keyboard-focus feedback: hover/focus recolors only a
 * key's outer edge ring, and a physical press lowers the key face by one texel. Neither covers a
 * legend or changes a hitbox, and the keypad art/legends never depend on 2nd/Alpha/A-LOCK state;
 * those live only in the LCD. While the calculator owns input, a small tag follows the header brand.
 */
object CalculatorShellRenderer {
    private const val VERSION_RIGHT_INSET = 9
    private const val VERSION_TOP = 8
    private const val CLEAN_BRAND_LEFT = 9f
    private const val CLEAN_BRAND_TOP = 6.5f
    private const val PIXEL_BRAND_RIGHT = 40
    private const val TAG_TEXT = "Focused"
    private const val TAG_TINT_ALPHA = 0x26000000
    private const val TAG_TOP = 6
    private const val TAG_HEIGHT = 9
    private const val TAG_GAP = 4
    private const val TAG_PAD = 3
    private const val PRESSED_SHADE = 0x66000000
    private val D_PAD = setOf(CalculatorKey.UP, CalculatorKey.DOWN, CalculatorKey.LEFT, CalculatorKey.RIGHT)

    /** Per-colorway shell textures and the runtime ink colors that sit on the shell. */
    private data class ShellPalette(
        val pixelTexture: ResourceLocation,
        val cleanTexture: ResourceLocation,
        val face: Int,
        val brand: Int,
        val version: Int,
        val legend2: Int,
        val hover: Int,
        val keyboardFocus: Int
    )

    private data class KeyInk(val primary: Int, val alpha: Int)

    private fun texture(name: String) =
        ResourceLocation.fromNamespaceAndPath("mi84_calc", "textures/calculator/$name.png")

    private val palettes = mapOf(
        CalculatorColorway.TRADITIONAL_WHITE to ShellPalette(
            pixelTexture = texture("block_classic"),
            cleanTexture = texture("block_classic_clean"),
            face = 0xFFECECE7.toInt(),
            brand = 0xFF2B2F33.toInt(),
            version = 0xFF73787D.toInt(),
            legend2 = 0xFF1670B0.toInt(),
            hover = 0xFF1F86D6.toInt(),
            keyboardFocus = 0xFFD97706.toInt()
        ),
        CalculatorColorway.BLACK to ShellPalette(
            pixelTexture = texture("block_classic_black"),
            cleanTexture = texture("block_classic_clean_black"),
            face = 0xFF1D2023.toInt(),
            brand = 0xFFEEF0EE.toInt(),
            version = 0xFFA3A9AF.toInt(),
            legend2 = 0xFF5CBCF2.toInt(),
            hover = 0xFF5CC0FF.toInt(),
            keyboardFocus = 0xFFFFB74D.toInt()
        ),
        CalculatorColorway.GRAPHITE to ShellPalette(
            pixelTexture = texture("block_classic_graphite"),
            cleanTexture = texture("block_classic_clean_graphite"),
            face = 0xFF686E75.toInt(),
            brand = 0xFFF4F5F0.toInt(),
            version = 0xFFD9DDE1.toInt(),
            legend2 = 0xFFBFE9FF.toInt(),
            hover = 0xFF8FD6FF.toInt(),
            keyboardFocus = 0xFFFFCC66.toInt()
        )
    )

    private val keyInks = mapOf(
        CalculatorKeyKind.FUNCTION to KeyInk(primary = 0xFFF4F5F0.toInt(), alpha = 0xFF93DF86.toInt()),
        CalculatorKeyKind.GRAPH to KeyInk(primary = 0xFF1D2226.toInt(), alpha = 0xFF257A2E.toInt()),
        CalculatorKeyKind.NUMBER to KeyInk(primary = 0xFF1D2226.toInt(), alpha = 0xFF257A2E.toInt()),
        CalculatorKeyKind.ENTER to KeyInk(primary = 0xFFF4F5F0.toInt(), alpha = 0xFF93DF86.toInt()),
        CalculatorKeyKind.SECOND to KeyInk(primary = 0xFFFFFFFF.toInt(), alpha = 0xFFFFFFFF.toInt()),
        CalculatorKeyKind.ALPHA to KeyInk(primary = 0xFFFFFFFF.toInt(), alpha = 0xFFFFFFFF.toInt())
    )

    /** Real package version (for example `v1.0`), read from the loaded mod metadata. */
    private val versionLabel: String by lazy {
        FabricLoader.getInstance().getModContainer("mi84_calc")
            .map { "v" + it.metadata.version.friendlyString }
            .orElse("")
    }

    fun render(
        guiGraphics: GuiGraphics,
        x: Int,
        y: Int,
        colorway: CalculatorColorway,
        hovered: CalculatorKeyLayout.KeyHitbox?,
        pressed: CalculatorKeyLayout.KeyHitbox?,
        focused: CalculatorKeyLayout.KeyHitbox? = null,
        typography: CalculatorTypography = CalculatorTypography.PIXEL,
        inputFocused: Boolean = false
    ) {
        val palette = palettes.getValue(colorway)
        val shellTexture = if (typography == CalculatorTypography.CLEAN) palette.cleanTexture else palette.pixelTexture
        blitRegion(guiGraphics, shellTexture, x, y, 0, 0, CalculatorKeyLayout.SOURCE_WIDTH, CalculatorKeyLayout.SOURCE_HEIGHT)
        val version = versionLabel
        if (typography == CalculatorTypography.CLEAN) {
            LcdText.drawShell(guiGraphics, "MI-84", x + CLEAN_BRAND_LEFT, y + CLEAN_BRAND_TOP, palette.brand, CleanShellFace.BRAND)
            val versionWidth = LcdText.widthFloat(version, LcdFace.SMALL, CalculatorTypography.CLEAN)
            val versionX = x + CalculatorKeyLayout.SOURCE_WIDTH - VERSION_RIGHT_INSET - versionWidth
            LcdText.drawFloat(guiGraphics, version, versionX, (y + VERSION_TOP).toFloat(), palette.version, LcdFace.SMALL, CalculatorTypography.CLEAN)
        } else {
            val versionX =
                x + CalculatorKeyLayout.SOURCE_WIDTH - VERSION_RIGHT_INSET - LcdText.width(version) + 1
            LcdText.draw(guiGraphics, version, versionX, y + VERSION_TOP, palette.version)
        }
        if (inputFocused) renderFocusedTag(guiGraphics, palette, x, y, typography)
        pressed?.let { renderPressed(guiGraphics, shellTexture, palette, x, y, it) }
        if (typography == CalculatorTypography.CLEAN) {
            renderCleanKeyLegends(guiGraphics, palette, x, y, pressed?.key)
        }
        hovered?.let { renderEdgeRing(guiGraphics, palette.hover, x, y, it) }
        focused?.let { renderEdgeRing(guiGraphics, palette.keyboardFocus, x, y, it) }
    }

    /** Draws the shell alone (settings preview). */
    fun renderShell(
        guiGraphics: GuiGraphics,
        x: Int,
        y: Int,
        colorway: CalculatorColorway,
        typography: CalculatorTypography = CalculatorTypography.PIXEL
    ) = render(guiGraphics, x, y, colorway, null, null, null, typography)

    /** Quiet `Focused` tag to the right of the MI-84 brand: a tinted chip in the shell's own text ink. */
    private fun renderFocusedTag(
        guiGraphics: GuiGraphics,
        palette: ShellPalette,
        x: Int,
        y: Int,
        typography: CalculatorTypography
    ) {
        val brandRight = if (typography == CalculatorTypography.CLEAN) {
            ceil(CLEAN_BRAND_LEFT + LcdText.widthFloat("MI-84", CleanShellFace.BRAND)).toInt()
        } else {
            PIXEL_BRAND_RIGHT
        }
        val left = x + brandRight + TAG_GAP
        val top = y + TAG_TOP
        val right = left + LcdText.inkWidth(TAG_TEXT, LcdFace.SMALL, typography) + 2 * TAG_PAD
        val tint = (palette.brand and 0xFFFFFF) or TAG_TINT_ALPHA
        guiGraphics.fill(left + 1, top, right - 1, top + 1, tint)
        guiGraphics.fill(left, top + 1, right, top + TAG_HEIGHT - 1, tint)
        guiGraphics.fill(left + 1, top + TAG_HEIGHT - 1, right - 1, top + TAG_HEIGHT, tint)
        LcdText.draw(guiGraphics, TAG_TEXT, left + TAG_PAD, y + VERSION_TOP, palette.brand, LcdFace.SMALL, typography)
    }

    private fun renderCleanKeyLegends(
        guiGraphics: GuiGraphics,
        palette: ShellPalette,
        x: Int,
        y: Int,
        pressedKey: CalculatorKey?
    ) {
        CalculatorKeyLegends.rectangularKeys.forEach { legend ->
            val hitbox = CalculatorKeyLayout.hitbox(legend.key)
            val ink = keyInks.getValue(legend.kind)
            val pressOffsetY = if (legend.key == pressedKey) 1f else 0f
            drawCleanKeyLegend(guiGraphics, legend, hitbox, palette, ink, x, y, pressOffsetY)
        }
    }

    private fun drawCleanKeyLegend(
        guiGraphics: GuiGraphics,
        legend: CalculatorKeyLegend,
        hitbox: CalculatorKeyLayout.KeyHitbox,
        palette: ShellPalette,
        ink: KeyInk,
        originX: Int,
        originY: Int,
        pressOffsetY: Float
    ) {
        val keyX = originX + hitbox.sourceX
        val keyY = originY + hitbox.sourceY
        val keyW = hitbox.width.toFloat()
        val keyH = hitbox.height.toFloat()

        // 2nd legend sits in the fixed shell band above the key and never moves with key press.
        if (legend.second.isNotEmpty()) {
            val lines = legend.second.split('\n')
            val lineStep = if (lines.size > 1) 4.8f else 4.9f
            lines.forEachIndexed { index, line ->
                val lineWidth = LcdText.widthFloat(line, CleanShellFace.KEY_LEGEND)
                val lineX = keyX + (keyW - lineWidth) / 2f
                val lineY = keyY - 0.6f - (lines.size - index) * lineStep
                LcdText.drawShell(guiGraphics, line, lineX, lineY, palette.legend2, CleanShellFace.KEY_LEGEND)
            }
        }

        // Choose primary label face from measured width so wide words (X,T,θ,n) fit inside the bevel.
        val labelFace = when {
            legend.bigLabel -> CleanShellFace.KEY_BIG
            LcdText.widthFloat(legend.label, CleanShellFace.KEY_WORD) <= keyW - 3.5f -> CleanShellFace.KEY_WORD
            else -> CleanShellFace.KEY_TIGHT
        }
        val labelWidth = LcdText.widthFloat(legend.label, labelFace)
        val alphaWidth = if (legend.alpha.isNotEmpty()) LcdText.widthFloat(legend.alpha, CleanShellFace.KEY_ALPHA) else 0f
        val alphaX = keyX + keyW - 1.6f - alphaWidth
        var labelX = keyX + (keyW - labelWidth) / 2f
        if (legend.alpha.isNotEmpty() && labelX + labelWidth > alphaX - 0.8f) {
            val shifted = alphaX - 1.0f - labelWidth
            if (shifted >= keyX + 1.8f) labelX = shifted
        }
        val beside = legend.alpha.isEmpty() || (labelX + labelWidth <= alphaX - 0.6f)

        val labelY = if (beside) {
            keyY + (keyH - labelFace.capHeight) / 2f + pressOffsetY
        } else {
            // Tall rows (WINDOW, TRACE, GRAPH, ENTER): stack Alpha in top-right and primary below.
            keyY + keyH - 1.8f - labelFace.capHeight + pressOffsetY
        }
        LcdText.drawShell(guiGraphics, legend.label, labelX, labelY, ink.primary, labelFace)

        if (legend.alpha.isNotEmpty()) {
            val alphaY = keyY + 1.6f + pressOffsetY
            LcdText.drawShell(guiGraphics, legend.alpha, alphaX, alphaY, ink.alpha, CleanShellFace.KEY_ALPHA)
        }
    }

    private fun blitRegion(
        guiGraphics: GuiGraphics,
        shellTexture: ResourceLocation,
        x: Int,
        y: Int,
        u: Int,
        v: Int,
        width: Int,
        height: Int
    ) {
        guiGraphics.blit(
            shellTexture,
            x,
            y,
            u.toFloat(),
            v.toFloat(),
            width,
            height,
            CalculatorKeyLayout.SOURCE_WIDTH,
            CalculatorKeyLayout.SOURCE_HEIGHT
        )
    }

    /**
     * Lowers the key face one texel inside the unchanged outline, shades the exposed top row and,
     * for raised rectangular keys, removes the drop shadow below the key.
     */
    private fun renderPressed(
        guiGraphics: GuiGraphics,
        shellTexture: ResourceLocation,
        palette: ShellPalette,
        x: Int,
        y: Int,
        key: CalculatorKeyLayout.KeyHitbox
    ) {
        val inset = if (key.key in D_PAD) 0 else 1
        val left = key.sourceX + inset
        val top = key.sourceY + inset
        val width = key.width - 2 * inset
        val height = key.height - 2 * inset
        blitRegion(guiGraphics, shellTexture, x + left, y + top + 1, left, top, width, height - 1)
        guiGraphics.fill(x + left, y + top, x + left + width, y + top + 1, PRESSED_SHADE)
        if (inset == 1) {
            val shadowY = y + key.sourceY + key.height
            guiGraphics.fill(x + left, shadowY, x + left + width, shadowY + 1, palette.face)
        }
    }

    /** Recolors the key's outer edge ring; the face, legends and neighbours are untouched. */
    private fun renderEdgeRing(
        guiGraphics: GuiGraphics,
        color: Int,
        x: Int,
        y: Int,
        key: CalculatorKeyLayout.KeyHitbox
    ) {
        val corner = if (key.key in D_PAD) 0 else 1
        val left = x + key.sourceX
        val top = y + key.sourceY
        val right = left + key.width
        val bottom = top + key.height
        guiGraphics.fill(left + corner, top, right - corner, top + 1, color)
        guiGraphics.fill(left + corner, bottom - 1, right - corner, bottom, color)
        guiGraphics.fill(left, top + corner, left + 1, bottom - corner, color)
        guiGraphics.fill(right - 1, top + corner, right, bottom - corner, color)
    }
}
