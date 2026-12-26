package net.amathboi.mi84mod.client.calculator

import kotlin.math.max
import kotlin.math.min
import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout
import net.amathboi.mi84mod.client.calculator.ui.CalculatorAutoRule
import net.amathboi.mi84mod.client.calculator.ui.CalculatorBadgeCorner
import net.amathboi.mi84mod.client.calculator.ui.CalculatorClickSound
import net.amathboi.mi84mod.client.calculator.ui.CalculatorColorway
import net.amathboi.mi84mod.client.calculator.ui.CalculatorDock
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationLayout
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationPreference
import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiPreferences
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.Screen
//? if >1.20.1 {
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen
//?} else
//import net.minecraft.client.gui.screens.controls.KeyBindsScreen
import net.minecraft.network.chat.Component

/**
 * Grouped calculator settings screen (Appearance / Layout / Input & A11y) with a live preview of
 * the calculator on the right. Every group fits at 1280x720 / GUI scale 3 with full-size vanilla
 * buttons, non-color selected markers, full Tab/arrow/Enter/Escape navigation, and direct access
 * to Minecraft's Key Binds screen without losing live calculator state.
 */
class CalculatorSettingsScreen(
    private val returnTo: () -> Screen?,
    private val session: CalculatorSession = CalculatorSession.shared,
    private val preferences: CalculatorUiPreferenceStore = CalculatorUiPreferenceStore.shared
) : GameScreen(Component.translatable("mi84_calc.settings.title")) {
    private enum class Group(val translationKey: String) {
        APPEARANCE("mi84_calc.settings.tab.appearance"),
        LAYOUT("mi84_calc.settings.tab.layout"),
        INPUT("mi84_calc.settings.tab.input")
    }

    private enum class AppearanceFocus { COLORWAY, TYPOGRAPHY }

    private val renderer = CalculatorRenderer(session.controller)
    private var activeGroup = Group.APPEARANCE
    private val groupButtons = mutableMapOf<Group, Button>()

    override fun init() {
        rebuildWidgets(focusActiveTab = false)
    }

    private fun rebuildWidgets(
        focusActiveTab: Boolean,
        appearanceFocus: AppearanceFocus = AppearanceFocus.COLORWAY
    ) {
        clearWidgets()
        groupButtons.clear()
        val left = columnLeft()
        val columnWidth = columnWidth()
        val tabGap = 4
        val tabWidth = (columnWidth - 2 * tabGap) / 3
        Group.entries.forEachIndexed { index, group ->
            val x = left + index * (tabWidth + tabGap)
            val w = if (index == Group.entries.lastIndex) columnWidth - 2 * (tabWidth + tabGap) else tabWidth
            val button = Button.builder(groupLabel(group)) { selectGroup(group) }
                .bounds(x, TABS_TOP, w, BUTTON_HEIGHT)
                .build()
            groupButtons[group] = addRenderableWidget(button)
        }

        var firstContentFocus: Button? = null
        when (activeGroup) {
            Group.APPEARANCE -> firstContentFocus = addAppearanceControls(left, columnWidth, appearanceFocus)
            Group.LAYOUT -> firstContentFocus = addLayoutControls(left, columnWidth)
            Group.INPUT -> firstContentFocus = addInputControls(left, columnWidth)
        }

        val doneY = height - FOOTER_MARGIN - BUTTON_HEIGHT
        addRenderableWidget(
            Button.builder(Component.translatable("gui.done")) { onClose() }
                .bounds(left, doneY, columnWidth, BUTTON_HEIGHT)
                .build()
        )

        val initialFocus = if (focusActiveTab) {
            groupButtons[activeGroup]
        } else {
            firstContentFocus ?: groupButtons[activeGroup]
        }
        initialFocus?.let { setInitialFocus(it) }
    }

    private fun selectGroup(group: Group) {
        if (activeGroup == group) return
        activeGroup = group
        rebuildWidgets(focusActiveTab = true)
    }

    private fun addAppearanceControls(
        left: Int,
        columnWidth: Int,
        appearanceFocus: AppearanceFocus
    ): Button? {
        var top = CONTENT_TOP + 14
        var selectedColorwayButton: Button? = null
        CalculatorColorway.entries.forEach { colorway ->
            val button = addRenderableWidget(
                Button.builder(colorwayChoiceLabel(colorway)) {
                    preferences.update { it.copy(colorway = colorway) }
                    rebuildWidgets(focusActiveTab = false, appearanceFocus = AppearanceFocus.COLORWAY)
                }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
            )
            if (colorway == preferences.preferences.colorway) selectedColorwayButton = button
            top += BUTTON_HEIGHT + BUTTON_GAP
        }
        val typographyTop = TYPOGRAPHY_BUTTONS_TOP
        val buttonGap = 4
        val halfWidth = (columnWidth - buttonGap) / 2
        var selectedTypographyButton: Button? = null
        CalculatorTypography.entries.forEachIndexed { index, typography ->
            val bx = left + index * (halfWidth + buttonGap)
            val bw = if (index == CalculatorTypography.entries.lastIndex) columnWidth - halfWidth - buttonGap else halfWidth
            val button = addRenderableWidget(
                Button.builder(typographyChoiceLabel(typography)) {
                    preferences.update { it.copy(typography = typography) }
                    rebuildWidgets(focusActiveTab = false, appearanceFocus = AppearanceFocus.TYPOGRAPHY)
                }.bounds(bx, typographyTop, bw, BUTTON_HEIGHT).build()
            )
            if (typography == preferences.preferences.typography) selectedTypographyButton = button
        }
        return if (appearanceFocus == AppearanceFocus.TYPOGRAPHY) {
            selectedTypographyButton ?: selectedColorwayButton
        } else {
            selectedColorwayButton ?: selectedTypographyButton
        }
    }

    private fun addLayoutControls(left: Int, columnWidth: Int): Button {
        var top = CONTENT_TOP
        lateinit var presentationButton: Button
        lateinit var dockButton: Button
        lateinit var sizeButton: Button
        lateinit var badgeButton: Button

        presentationButton = addRenderableWidget(
            Button.builder(presentationLabel()) {
                preferences.update {
                    val next = if (it.preferredPresentation == CalculatorPresentationPreference.SIDECAR) {
                        CalculatorPresentationPreference.DEDICATED
                    } else {
                        CalculatorPresentationPreference.SIDECAR
                    }
                    it.copy(preferredPresentation = next)
                }
                presentationButton.message = presentationLabel()
            }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
        )
        top += BUTTON_HEIGHT + BUTTON_GAP

        dockButton = addRenderableWidget(
            Button.builder(dockLabel()) {
                preferences.update {
                    val values = CalculatorDock.entries
                    val next = values[(values.indexOf(it.dock) + 1) % values.size]
                    it.copy(dock = next, autoRule = CalculatorAutoRule.MORE_SPACE)
                }
                refreshDock(dockButton)
            }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
        )
        refreshDock(dockButton)
        top += BUTTON_HEIGHT + BUTTON_GAP

        sizeButton = addRenderableWidget(
            Button.builder(sizeLabel()) {
                preferences.update { it.copy(pixelScale = nextPixelScale(it.pixelScale)) }
                sizeButton.message = sizeLabel()
            }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
        )
        top += BUTTON_HEIGHT + BUTTON_GAP

        val badgeWidth = min(82, (columnWidth - BUTTON_GAP) / 2)
        badgeButton = addRenderableWidget(
            Button.builder(badgeLabel()) {
                preferences.update { it.copy(badgeVisible = !it.badgeVisible) }
                badgeButton.message = badgeLabel()
            }.bounds(left, top, badgeWidth, BUTTON_HEIGHT).build()
        )
        badgeButton.setTooltip(Tooltip.create(Component.translatable("mi84_calc.settings.badge.tooltip")))
        lateinit var cornerButton: Button
        cornerButton = addRenderableWidget(
            Button.builder(badgeCornerLabel()) {
                preferences.update {
                    val corners = CalculatorBadgeCorner.entries
                    it.copy(badgeCorner = corners[(corners.indexOf(it.badgeCorner) + 1) % corners.size])
                }
                cornerButton.message = badgeCornerLabel()
            }.bounds(left + badgeWidth + BUTTON_GAP, top, columnWidth - badgeWidth - BUTTON_GAP, BUTTON_HEIGHT).build()
        )
        cornerButton.setTooltip(Tooltip.create(Component.translatable("mi84_calc.settings.badge.tooltip")))
        top += BUTTON_HEIGHT + BUTTON_GAP

        lateinit var toolbarButton: Button
        toolbarButton = addRenderableWidget(
            Button.builder(toolbarLabel()) {
                preferences.update { it.copy(toolbarCollapsed = !it.toolbarCollapsed) }
                toolbarButton.message = toolbarLabel()
            }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
        )
        top += BUTTON_HEIGHT + BUTTON_GAP

        val resetWidth = min(82, (columnWidth - BUTTON_GAP) / 2)
        lateinit var modControlsButton: Button
        modControlsButton = addRenderableWidget(
            Button.builder(modControlsLabel()) {
                preferences.update { it.copy(avoidModControls = !it.avoidModControls) }
                modControlsButton.message = modControlsLabel()
            }.bounds(left, top, columnWidth - resetWidth - BUTTON_GAP, BUTTON_HEIGHT)
                .tooltip(Tooltip.create(Component.translatable("mi84_calc.settings.avoid_mod_controls.tooltip")))
                .build()
        )
        addRenderableWidget(
            Button.builder(Component.translatable("mi84_calc.settings.reset_layout")) {
                preferences.update { it.resetLayout() }
                refreshDock(dockButton)
                sizeButton.message = sizeLabel()
            }.bounds(left + columnWidth - resetWidth, top, resetWidth, BUTTON_HEIGHT)
                .tooltip(Tooltip.create(Component.translatable("mi84_calc.settings.reset_layout.tooltip")))
                .build()
        )
        return presentationButton
    }

    private fun addInputControls(left: Int, columnWidth: Int): Button {
        var top = CONTENT_TOP
        lateinit var keyboardButton: Button
        lateinit var hintsButton: Button
        lateinit var soundButton: Button
        lateinit var motionButton: Button
        lateinit var helpButton: Button

        keyboardButton = addRenderableWidget(
            Button.builder(toggleLabel("mi84_calc.settings.keyboard_input", preferences.preferences.keyboardInputEnabled)) {
                preferences.update { it.copy(keyboardInputEnabled = !it.keyboardInputEnabled) }
                keyboardButton.message = toggleLabel("mi84_calc.settings.keyboard_input", preferences.preferences.keyboardInputEnabled)
            }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
        )
        top += BUTTON_HEIGHT + BUTTON_GAP

        hintsButton = addRenderableWidget(
            Button.builder(toggleLabel("mi84_calc.settings.hints", preferences.preferences.hintsEnabled)) {
                preferences.update { it.copy(hintsEnabled = !it.hintsEnabled) }
                hintsButton.message = toggleLabel("mi84_calc.settings.hints", preferences.preferences.hintsEnabled)
            }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
        )
        top += BUTTON_HEIGHT + BUTTON_GAP

        soundButton = addRenderableWidget(
            Button.builder(soundLabel()) {
                preferences.update {
                    val next = if (it.clickSound == CalculatorClickSound.OFF) {
                        CalculatorClickSound.QUIET
                    } else {
                        CalculatorClickSound.OFF
                    }
                    it.copy(clickSound = next)
                }
                soundButton.message = soundLabel()
                CalculatorFeedback.playClickSound(preferences.preferences.clickSound)
            }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
        )
        top += BUTTON_HEIGHT + BUTTON_GAP

        motionButton = addRenderableWidget(
            Button.builder(toggleLabel("mi84_calc.settings.reduce_motion", preferences.preferences.reduceMotion)) {
                preferences.update { it.copy(reduceMotion = !it.reduceMotion) }
                motionButton.message = toggleLabel("mi84_calc.settings.reduce_motion", preferences.preferences.reduceMotion)
            }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
        )
        top += BUTTON_HEIGHT + BUTTON_GAP

        helpButton = addRenderableWidget(
            Button.builder(firstOpenHelpLabel()) {
                preferences.update { it.copy(helpDismissed = !it.helpDismissed) }
                if (!preferences.preferences.helpDismissed) {
                    session.resetHelpPromptForSession()
                }
                helpButton.message = firstOpenHelpLabel()
            }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
        )
        top += BUTTON_HEIGHT + BUTTON_GAP

        addRenderableWidget(
            Button.builder(Component.translatable("mi84_calc.settings.key_binds")) {
                minecraft?.let { mc -> mc.setScreen(KeyBindsScreen(this, mc.options)) }
            }.bounds(left, top, columnWidth, BUTTON_HEIGHT).build()
        )
        return keyboardButton
    }

    private fun nextPixelScale(current: Int?): Int? {
        val guiScale = minecraft?.window?.guiScale?.toInt() ?: 1
        val maxFit = CalculatorPresentationLayout.maxPixelScale(
            width - 2 * CalculatorPresentationLayout.MARGIN,
            height - 2 * CalculatorPresentationLayout.MARGIN,
            guiScale
        ).coerceIn(CalculatorUiPreferences.MIN_PIXEL_SCALE, CalculatorUiPreferences.MAX_PIXEL_SCALE)
        val options = listOf<Int?>(null) + (CalculatorUiPreferences.MIN_PIXEL_SCALE..max(maxFit, 3)).toList()
        val index = options.indexOf(current)
        return options[(index + 1) % options.size]
    }

    private fun groupLabel(group: Group): Component {
        val name = Component.translatable(group.translationKey)
        return if (group == activeGroup) {
            Component.translatable("mi84_calc.settings.selected_choice", name)
        } else {
            name
        }
    }

    private fun colorwayChoiceLabel(colorway: CalculatorColorway): Component {
        val name = colorwayName(colorway)
        return if (colorway == preferences.preferences.colorway) {
            Component.translatable("mi84_calc.settings.selected_choice", name)
        } else {
            name
        }
    }

    private fun typographyChoiceLabel(typography: CalculatorTypography): Component {
        val name = typographyName(typography)
        return if (typography == preferences.preferences.typography) {
            Component.translatable("mi84_calc.settings.selected_choice", name)
        } else {
            name
        }
    }

    private fun presentationLabel(): Component = Component.translatable(
        "mi84_calc.settings.presentation",
        Component.translatable("mi84_calc.settings.presentation.${preferences.preferences.preferredPresentation.id}")
    )

    private fun dockLabel(): Component =
        Component.translatable("mi84_calc.settings.dock", Component.translatable(dockKey()))

    private fun dockKey(): String {
        val current = preferences.preferences
        val movedInVersion10 =
            current.dock == CalculatorDock.AUTO && current.autoRule == CalculatorAutoRule.VERSION_1_0
        return "mi84_calc.settings.dock." + if (movedInVersion10) "auto_1_0" else current.dock.name.lowercase()
    }

    private fun refreshDock(button: Button) {
        button.message = dockLabel()
        button.setTooltip(Tooltip.create(Component.translatable("${dockKey()}.tooltip")))
    }

    private fun sizeLabel(): Component {
        val scale = preferences.preferences.pixelScale
        val value = if (scale == null) {
            Component.translatable("mi84_calc.settings.size.auto")
        } else {
            Component.translatable("mi84_calc.settings.size.px", scale)
        }
        return Component.translatable("mi84_calc.settings.size", value)
    }

    private fun badgeLabel(): Component =
        toggleLabel("mi84_calc.settings.badge", preferences.preferences.badgeVisible)

    private fun badgeCornerLabel(): Component = Component.translatable(
        "mi84_calc.settings.badge_corner",
        Component.translatable("mi84_calc.settings.badge_corner.${preferences.preferences.badgeCorner.id}")
    )

    private fun toolbarLabel(): Component = Component.translatable(
        "mi84_calc.settings.toolbar",
        Component.translatable(
            if (preferences.preferences.toolbarCollapsed) {
                "mi84_calc.settings.toolbar.collapsed"
            } else {
                "mi84_calc.settings.toolbar.shown"
            }
        )
    )

    private fun modControlsLabel(): Component =
        toggleLabel("mi84_calc.settings.avoid_mod_controls", preferences.preferences.avoidModControls)

    private fun soundLabel(): Component = Component.translatable(
        "mi84_calc.settings.click_sound",
        Component.translatable("mi84_calc.settings.click_sound.${preferences.preferences.clickSound.id}")
    )

    private fun firstOpenHelpLabel(): Component = Component.translatable(
        "mi84_calc.settings.first_open_help",
        Component.translatable(
            if (preferences.preferences.helpDismissed) {
                "mi84_calc.settings.first_open_help.dismissed"
            } else {
                "mi84_calc.settings.first_open_help.show"
            }
        )
    )

    private fun toggleLabel(key: String, enabled: Boolean): Component = Component.translatable(
        key,
        Component.translatable(if (enabled) "mi84_calc.settings.on" else "mi84_calc.settings.off")
    )

    override fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        //? if <=1.20.1
        //renderBackground(guiGraphics)
        super.render(guiGraphics, mouseX, mouseY, delta)
        val canvas = MinecraftCanvas(guiGraphics)
        val left = columnLeft()
        canvas.label(title, left, TITLE_TOP, TEXT_COLOR)
        if (activeGroup == Group.APPEARANCE) {
            canvas.label(
                Component.translatable("mi84_calc.settings.colorway", colorwayName(preferences.preferences.colorway)),
                left,
                CONTENT_TOP + 2,
                TEXT_COLOR
            )
            canvas.label(
                Component.translatable(
                    "mi84_calc.settings.typography",
                    typographyName(preferences.preferences.typography)
                ),
                left,
                TYPOGRAPHY_LABEL_TOP,
                TEXT_COLOR
            )
        }
        renderPreview(canvas, left + columnWidth() + PREVIEW_GAP)
    }

    /** The calculator in the selected colorway and typography, at whole physical pixels per texel. */
    private fun renderPreview(canvas: LcdCanvas, left: Int) {
        val guiScale = minecraft?.window?.guiScale?.toInt() ?: 1
        val pixelScale = max(1, (height - 2 * PREVIEW_MARGIN) * guiScale / CalculatorKeyLayout.SOURCE_HEIGHT)
        val scale = pixelScale.toFloat() / guiScale
        val prefs = preferences.preferences
        canvas.transformed(left.toFloat(), PREVIEW_MARGIN.toFloat(), scale) {
            CalculatorShellRenderer.renderShell(canvas, 0, 0, prefs.colorway, prefs.typography)
            renderer.render(
                canvas,
                0,
                0,
                CalculatorKeyLayout.SOURCE_WIDTH,
                CalculatorKeyLayout.SOURCE_HEIGHT,
                reduceMotion = prefs.reduceMotion,
                typography = prefs.typography
            )
        }
    }

    private fun previewWidth(): Int {
        val guiScale = minecraft?.window?.guiScale?.toInt() ?: 1
        val pixelScale = max(1, (height - 2 * PREVIEW_MARGIN) * guiScale / CalculatorKeyLayout.SOURCE_HEIGHT)
        return CalculatorKeyLayout.SOURCE_WIDTH * pixelScale / guiScale
    }

    private fun columnWidth(): Int = min(MAX_COLUMN_WIDTH, max(190, width - previewWidth() - PREVIEW_GAP - 2 * PREVIEW_MARGIN))

    /** Centers the control column plus preview, shifting left of vanilla's top-right toast slot when room allows. */
    private fun columnLeft(): Int {
        val totalWidth = columnWidth() + PREVIEW_GAP + previewWidth()
        val centered = (width - totalWidth) / 2
        val toastLeft = width - CalculatorPresentationLayout.TOAST_WIDTH - 4
        val adjusted = if (centered + totalWidth > toastLeft && toastLeft - totalWidth >= PREVIEW_MARGIN) {
            toastLeft - totalWidth
        } else {
            centered
        }
        return max(PREVIEW_MARGIN, adjusted)
    }

    override fun onClose() {
        minecraft?.setScreen(returnTo())
    }

    override fun isPauseScreen(): Boolean = false

    companion object {
        private const val TEXT_COLOR = 0xFFFFFFFF.toInt()
        private const val TITLE_TOP = 8
        private const val TABS_TOP = 22
        private const val CONTENT_TOP = 48
        private const val TYPOGRAPHY_LABEL_TOP = 138
        private const val TYPOGRAPHY_BUTTONS_TOP = 150
        private const val FOOTER_MARGIN = 8
        private const val MAX_COLUMN_WIDTH = 228
        private const val BUTTON_HEIGHT = 20
        private const val BUTTON_GAP = 4
        private const val PREVIEW_GAP = 14
        private const val PREVIEW_MARGIN = 8

        fun colorwayName(colorway: CalculatorColorway): Component =
            Component.translatable("mi84_calc.colorway.${colorway.id}")

        fun typographyName(typography: CalculatorTypography): Component =
            Component.translatable("mi84_calc.typography.${typography.id}")
    }
}
