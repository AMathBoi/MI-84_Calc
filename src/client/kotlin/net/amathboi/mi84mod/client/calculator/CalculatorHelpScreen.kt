package net.amathboi.mi84mod.client.calculator

import kotlin.math.max
import kotlin.math.min
import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.amathboi.mi84mod.client.calculator.ui.CalculatorBindingLabels
import net.amathboi.mi84mod.client.calculator.ui.CalculatorHelpContent
import net.amathboi.mi84mod.client.calculator.ui.HelpBindingRow
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen
import net.minecraft.network.chat.Component

/**
 * Compact, keyboard-operable Help screen shown on first open (until dismissed) and reopenable
 * anytime from the toolbar's Help control. Quick Start shows three visual groups; All Controls lists
 * every key. Both use live configured bindings including unbound status, and the footer links directly to Minecraft's Key Binds screen without losing live calculator state.
 */
class CalculatorHelpScreen(
    private val returnTo: () -> Screen?,
    private val firstOpen: Boolean = false,
    private val preferences: CalculatorUiPreferenceStore = CalculatorUiPreferenceStore.shared
) : Screen(Component.translatable("mi84_calc.help.title")) {
    private enum class Tab { BASICS, CONTROLS }

    private var activeTab = Tab.BASICS
    private lateinit var basicsTabButton: Button
    private lateinit var controlsTabButton: Button
    private var primaryActionButton: Button? = null

    override fun init() {
        clearWidgets()
        val cardWidth = cardWidth()
        val cardLeft = (width - cardWidth) / 2
        val tabWidth = (cardWidth - TAB_GAP) / 2

        basicsTabButton = addRenderableWidget(
            Button.builder(tabLabel(Tab.BASICS)) { switchTab(Tab.BASICS) }
                .bounds(cardLeft, tabTop(), tabWidth, BUTTON_HEIGHT)
                .build()
        )
        controlsTabButton = addRenderableWidget(
            Button.builder(tabLabel(Tab.CONTROLS)) { switchTab(Tab.CONTROLS) }
                .bounds(cardLeft + tabWidth + TAB_GAP, tabTop(), cardWidth - tabWidth - TAB_GAP, BUTTON_HEIGHT)
                .build()
        )

        val footerY = panelBottom() + PANEL_GAP
        val keyBindsWidth = 84
        val closeWidth = 66
        val primaryWidth = cardWidth - keyBindsWidth - closeWidth - 2 * BUTTON_GAP

        primaryActionButton = if (firstOpen) {
            addRenderableWidget(
                Button.builder(Component.translatable("mi84_calc.help.dismiss")) {
                    preferences.update { it.copy(helpDismissed = true) }
                    onClose()
                }.bounds(cardLeft, footerY, primaryWidth, BUTTON_HEIGHT).build()
            )
        } else {
            addRenderableWidget(
                Button.builder(autoShowLabel()) {
                    preferences.update { it.copy(helpDismissed = !it.helpDismissed) }
                    primaryActionButton?.message = autoShowLabel()
                }.bounds(cardLeft, footerY, primaryWidth, BUTTON_HEIGHT).build()
            )
        }

        addRenderableWidget(
            Button.builder(Component.translatable("mi84_calc.settings.key_binds")) {
                minecraft?.let { mc -> mc.setScreen(KeyBindsScreen(this, mc.options)) }
            }.bounds(cardLeft + primaryWidth + BUTTON_GAP, footerY, keyBindsWidth, BUTTON_HEIGHT).build()
        )

        val closeButton = addRenderableWidget(
            Button.builder(Component.translatable(if (firstOpen) "mi84_calc.help.close" else "gui.done")) {
                onClose()
            }.bounds(cardLeft + primaryWidth + keyBindsWidth + 2 * BUTTON_GAP, footerY, closeWidth, BUTTON_HEIGHT)
                .build()
        )

        setInitialFocus(if (firstOpen) primaryActionButton ?: closeButton else closeButton)
    }

    private fun switchTab(tab: Tab) {
        activeTab = tab
        basicsTabButton.message = tabLabel(Tab.BASICS)
        controlsTabButton.message = tabLabel(Tab.CONTROLS)
    }

    private fun tabLabel(tab: Tab): Component {
        val base = Component.translatable(
            if (tab == Tab.BASICS) "mi84_calc.help.tab.basics" else "mi84_calc.help.tab.controls"
        )
        return if (tab == activeTab) {
            Component.translatable("mi84_calc.settings.selected_choice", base)
        } else {
            base
        }
    }

    private fun autoShowLabel(): Component = Component.translatable(
        "mi84_calc.help.auto_show",
        Component.translatable(
            if (preferences.preferences.helpDismissed) {
                "mi84_calc.settings.first_open_help.dismissed"
            } else {
                "mi84_calc.settings.first_open_help.show"
            }
        )
    )

    override fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        super.render(guiGraphics, mouseX, mouseY, delta)
        val cardWidth = cardWidth()
        val cardLeft = (width - cardWidth) / 2
        val panelTop = panelTop()
        val panelBottom = panelBottom()

        guiGraphics.drawCenteredString(font, title, width / 2, tabTop() - TITLE_OFFSET, TITLE_COLOR)
        guiGraphics.fill(cardLeft, panelTop, cardLeft + cardWidth, panelBottom, PANEL_BG)
        guiGraphics.renderOutline(cardLeft, panelTop, cardWidth, panelBottom - panelTop, PANEL_BORDER)

        val left = cardLeft + PANEL_PAD
        val contentWidth = cardWidth - 2 * PANEL_PAD
        val top = panelTop + PANEL_PAD
        val contentHeight = panelBottom - PANEL_PAD - top
        val bindings = CalculatorKeyMappings.bindingLabels()
        when (activeTab) {
            Tab.BASICS -> renderQuickStart(guiGraphics, left, top, contentWidth, contentHeight, bindings)
            Tab.CONTROLS -> renderControls(guiGraphics, left, top, contentWidth, contentHeight, bindings)
        }
    }

    private fun renderQuickStart(
        guiGraphics: GuiGraphics,
        left: Int,
        top: Int,
        contentWidth: Int,
        contentHeight: Int,
        bindings: CalculatorBindingLabels
    ) {
        val cards = CalculatorHelpContent.quickStart(bindings)
        val cardHeight = (contentHeight - (cards.size - 1) * CARD_GAP) / cards.size
        cards.forEachIndexed { index, card ->
            CalculatorHelpCards.render(
                guiGraphics, font, card, left, top + index * (cardHeight + CARD_GAP), contentWidth, cardHeight,
                preferences.preferences
            )
        }
    }

    /** Two columns: general and fixed keyboard keys on the left, view shortcuts and the mouse on the right. */
    private fun renderControls(
        guiGraphics: GuiGraphics,
        left: Int,
        top: Int,
        contentWidth: Int,
        contentHeight: Int,
        bindings: CalculatorBindingLabels
    ) {
        val columnWidth = (contentWidth - COLUMN_GAP) / 2
        val columns = listOf(
            CalculatorHelpContent.generalRows(bindings) + CalculatorHelpContent.keyboardRows(),
            CalculatorHelpContent.viewRows(bindings) + CalculatorHelpContent.mouseRows()
        )
        val rowHeight = contentHeight / columns.maxOf { it.size }
        columns.forEachIndexed { column, rows ->
            val x = left + column * (columnWidth + COLUMN_GAP)
            rows.forEachIndexed { index, item ->
                val rowTop = top + index * rowHeight
                if (index % 2 == 0) guiGraphics.fill(x, rowTop, x + columnWidth, rowTop + rowHeight, ROW_STRIPE)
                renderRow(guiGraphics, item, x + 4, rowTop + (rowHeight - font.lineHeight + 2) / 2, columnWidth - 8)
            }
        }
    }

    private fun renderRow(guiGraphics: GuiGraphics, item: HelpBindingRow, x: Int, y: Int, rowWidth: Int) {
        guiGraphics.drawString(font, item.action, x, y, BODY_COLOR, false)
        val maxBindingWidth = (rowWidth - font.width(item.action) - 6).coerceAtLeast(24)
        val binding = ellipsize(font, item.binding, maxBindingWidth)
        val color = if (item.isUnbound) UNBOUND_COLOR else KEY_COLOR
        guiGraphics.drawString(font, binding, x + rowWidth - font.width(binding), y, color, false)
    }

    private fun cardWidth(): Int = min(388, width - 20)

    /** The dialog keeps its natural size, centered, and only shrinks when the window is short. */
    private fun panelHeight(): Int = min(
        2 * PANEL_PAD + 3 * CalculatorHelpCards.NATURAL_HEIGHT + 2 * CARD_GAP,
        height - TAB_TOP - 2 * (BUTTON_HEIGHT + PANEL_GAP) - FOOTER_BOTTOM_MARGIN
    )

    /** Never above the vanilla toast slot, which draws over every screen. */
    private fun tabTop(): Int = max(TAB_TOP, (height - panelHeight() - 2 * (BUTTON_HEIGHT + PANEL_GAP)) / 2)
    private fun panelTop(): Int = tabTop() + BUTTON_HEIGHT + PANEL_GAP
    private fun panelBottom(): Int = panelTop() + panelHeight()

    override fun onClose() {
        minecraft?.setScreen(returnTo())
    }

    override fun isPauseScreen(): Boolean = false

    companion object {
        private const val TAB_TOP = 34
        private const val TITLE_OFFSET = 18
        private const val BUTTON_HEIGHT = 20
        private const val TAB_GAP = 6
        private const val BUTTON_GAP = 4
        private const val FOOTER_BOTTOM_MARGIN = 6
        private const val PANEL_GAP = 5
        private const val PANEL_PAD = 5
        private const val CARD_GAP = 4
        private const val COLUMN_GAP = 8
        private const val TITLE_COLOR = 0xFFFFFFFF.toInt()
        private const val BODY_COLOR = 0xFFE6ECE8.toInt()
        private const val KEY_COLOR = 0xFF8FD6FF.toInt()
        private const val UNBOUND_COLOR = 0xFFB0B8BC.toInt()
        private const val PANEL_BG = 0xCC1B1F23.toInt()
        private const val ROW_STRIPE = 0x18FFFFFF
        private const val PANEL_BORDER = 0xFF565E66.toInt()

        fun ellipsize(font: Font, text: String, maxWidth: Int): String =
            if (font.width(text) <= maxWidth) {
                text
            } else {
                font.plainSubstrByWidth(text, (maxWidth - font.width("...")).coerceAtLeast(0)) + "..."
            }

        /**
         * Returns first-open Help wrapping [target] when Help has neither been permanently dismissed
         * nor shown already during this session; otherwise returns [target] directly.
         */
        fun wrapFirstOpen(
            target: Screen,
            session: CalculatorSession = CalculatorSession.shared,
            preferences: CalculatorUiPreferenceStore = CalculatorUiPreferenceStore.shared
        ): Screen {
            if (preferences.preferences.helpDismissed || session.helpPromptedThisSession) {
                return target
            }
            session.markHelpPrompted()
            return CalculatorHelpScreen(returnTo = { target }, firstOpen = true, preferences = preferences)
        }
    }
}
