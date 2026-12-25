package net.amathboi.mi84mod.client.calculator

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import net.amathboi.mi84mod.client.calculator.controller.CalculatorController
import net.amathboi.mi84mod.client.calculator.controller.DispatchResult
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.CalculatorInputEvent
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyBindings
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyboardAction
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyboardAdapter
import net.amathboi.mi84mod.client.calculator.input.CalculatorShortcut
import net.amathboi.mi84mod.client.calculator.input.KeyboardModifiers
import net.amathboi.mi84mod.client.calculator.input.KeyboardSpecialKey
import net.amathboi.mi84mod.client.calculator.input.ModifierLayer
import net.amathboi.mi84mod.client.calculator.ui.CalculatorBindingLabels
import net.amathboi.mi84mod.client.calculator.ui.BadgePlacement
import net.amathboi.mi84mod.client.calculator.ui.CalculatorAutoRule
import net.amathboi.mi84mod.client.calculator.ui.CalculatorBadgeCorner
import net.amathboi.mi84mod.client.calculator.ui.CalculatorColorway
import net.amathboi.mi84mod.client.calculator.ui.CalculatorDock
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFocusState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFocusTarget
import net.amathboi.mi84mod.client.calculator.ui.CalculatorFrame
import net.amathboi.mi84mod.client.calculator.ui.CalculatorHelpContent
import net.amathboi.mi84mod.client.calculator.ui.CalculatorKeyHints
import net.amathboi.mi84mod.client.calculator.ui.CalculatorKeyLegends
import net.amathboi.mi84mod.client.calculator.ui.CalculatorNarration
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationControl
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationLayout
import net.amathboi.mi84mod.client.calculator.ui.CalculatorPresentationPreference
import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiPreferences
import net.amathboi.mi84mod.client.calculator.ui.GuiRect
import net.amathboi.mi84mod.client.calculator.ui.GuiSpan
import net.amathboi.mi84mod.client.calculator.ui.HelpKeyStyle
import net.amathboi.mi84mod.client.calculator.ui.HelpPart
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.KeypadDirection
import net.amathboi.mi84mod.client.calculator.ui.LcdPlotInk
import net.amathboi.mi84mod.client.calculator.ui.ModeRowLayout
import net.amathboi.mi84mod.client.calculator.ui.InventoryArrangement
import net.amathboi.mi84mod.client.calculator.ui.ModControls
import net.amathboi.mi84mod.client.calculator.ui.SidecarAutoSide
import net.amathboi.mi84mod.client.calculator.ui.ScreenWidgetArea
import net.amathboi.mi84mod.client.calculator.ui.ShownControls
import net.amathboi.mi84mod.client.calculator.ui.SidecarSpace
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuId
import net.amathboi.mi84mod.client.calculator.ui.CatalogOrigin
import net.amathboi.mi84mod.client.calculator.ui.MatrixSizeState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuTab
import net.amathboi.mi84mod.client.compat.RecipeViewer
import net.amathboi.mi84mod.client.compat.ReplacementInventory
import net.amathboi.mi84mod.client.compat.RecipeViewerBridge
import net.amathboi.mi84mod.client.compat.RecipeViewerMod

class CalculatorArchitectureTest {
    @BeforeTest
    fun configureFabric() {
        TestFabricEnvironment.configure()
    }

    @Test
    fun physicalLayoutContainsEveryKeyExactlyOnce() {
        assertEquals(CalculatorKey.entries.size, CalculatorKeyLayout.keys.size)
        assertEquals(CalculatorKey.entries.toSet(), CalculatorKeyLayout.keys.map { it.key }.toSet())
    }

    @Test
    fun physicalHitboxesStayInsideTextureAndDoNotOverlap() {
        CalculatorKeyLayout.keys.forEach { hitbox ->
            assertTrue(hitbox.width > 0 && hitbox.height > 0, hitbox.key.toString())
            assertTrue(hitbox.sourceX >= 0)
            assertTrue(hitbox.sourceY >= CalculatorKeyLayout.KEYPAD_TOP, hitbox.key.toString())
            assertTrue(hitbox.sourceX + hitbox.width <= CalculatorKeyLayout.SOURCE_WIDTH)
            assertTrue(hitbox.sourceY + hitbox.height <= CalculatorKeyLayout.SOURCE_HEIGHT)
        }

        CalculatorKeyLayout.keys.forEachIndexed { index, first ->
            CalculatorKeyLayout.keys.drop(index + 1).forEach { second ->
                val overlaps =
                    first.sourceX < second.sourceX + second.width &&
                        first.sourceX + first.width > second.sourceX &&
                        first.sourceY < second.sourceY + second.height &&
                        first.sourceY + first.height > second.sourceY
                assertFalse(overlaps, "${first.key} overlaps ${second.key}")
            }
        }
    }

    @Test
    fun hitTestingReturnsTheTypedPhysicalKey() {
        CalculatorKeyLayout.keys.forEach { hitbox ->
            val key = CalculatorKeyLayout.hitTest(
                hitbox.sourceX + hitbox.width / 2.0,
                hitbox.sourceY + hitbox.height / 2.0,
                widgetX = 0,
                widgetY = 0,
                widgetWidth = CalculatorKeyLayout.SOURCE_WIDTH,
                widgetHeight = CalculatorKeyLayout.SOURCE_HEIGHT
            )
            assertEquals(hitbox.key, key)
        }
        // The fixed D-pad hub, the LCD and the space between key rows are not keys.
        listOf(120.0 to 162.0, 80.0 to 60.0, 26.0 to 144.0, 150.0 to 300.0).forEach { (mx, my) ->
            assertEquals(
                null,
                CalculatorKeyLayout.hitTest(mx, my, 0, 0, CalculatorKeyLayout.SOURCE_WIDTH, CalculatorKeyLayout.SOURCE_HEIGHT),
                "($mx, $my)"
            )
        }
    }

    @Test
    fun blockClassicArtworkMatchesTypedHitboxesInEveryColorway() {
        // Colorways change shell colors only: same silhouette, LCD and key outlines on the hitboxes.
        val shells = mapOf(
            CalculatorColorway.TRADITIONAL_WHITE to ("block_classic" to 0xFFECECE7.toInt()),
            CalculatorColorway.BLACK to ("block_classic_black" to 0xFF1D2023.toInt()),
            CalculatorColorway.GRAPHITE to ("block_classic_graphite" to 0xFF686E75.toInt())
        )
        assertEquals(CalculatorColorway.entries.toSet(), shells.keys)
        val images = shells.mapValues { (_, shell) ->
            javax.imageio.ImageIO.read(
                checkNotNull(
                    javaClass.classLoader.getResource("assets/mi84_calc/textures/calculator/${shell.first}.png")
                )
            )
        }
        val white = images.getValue(CalculatorColorway.TRADITIONAL_WHITE)
        images.forEach { (colorway, image) ->
            val shellFace = shells.getValue(colorway).second
            assertEquals(CalculatorKeyLayout.SOURCE_WIDTH, image.width)
            assertEquals(CalculatorKeyLayout.SOURCE_HEIGHT, image.height)
            for (px in 0 until image.width) for (py in 0 until image.height) {
                assertEquals(white.getRGB(px, py) ushr 24, image.getRGB(px, py) ushr 24, "$colorway alpha ($px,$py)")
            }
            val lcd = 0xFFC8D2BC.toInt()
            assertEquals(lcd, image.getRGB(CalculatorKeyLayout.LCD_X + 70, CalculatorKeyLayout.LCD_Y + 40))
            val dpad = setOf(CalculatorKey.UP, CalculatorKey.DOWN, CalculatorKey.LEFT, CalculatorKey.RIGHT)
            CalculatorKeyLayout.keys.forEach { hitbox ->
                val centerY = hitbox.sourceY + hitbox.height / 2
                // The key's raised outline is drawn exactly on the hitbox's first and last rows/columns.
                assertTrue(image.getRGB(hitbox.sourceX + 2, centerY) != shellFace, "$colorway ${hitbox.key} left edge")
                assertTrue(
                    image.getRGB(hitbox.sourceX + hitbox.width - 1, centerY) != shellFace,
                    "$colorway ${hitbox.key} right edge"
                )
                if (hitbox.key !in dpad) {
                    // Rectangular keys sit on the flat shell, with no tray or neighbour beside them.
                    assertEquals(shellFace, image.getRGB(hitbox.sourceX - 1, centerY), "$colorway ${hitbox.key} outside left")
                    assertEquals(
                        shellFace,
                        image.getRGB(hitbox.sourceX + hitbox.width, centerY),
                        "$colorway ${hitbox.key} outside right"
                    )
                }
            }
        }
    }

    @Test
    fun plotInksKeepIdentitiesDistinctAndReadableOnTheLcd() {
        fun luminance(color: Int): Double {
            fun channel(shift: Int): Double {
                val c = ((color shr shift) and 0xFF) / 255.0
                return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
        }
        val lcd = luminance(0xFFC8D2BC.toInt())
        val inks = FunctionSettings.defaults.map(FunctionSettings::ink)
        assertEquals(inks.size, inks.toSet().size, "each Y= function starts with its own color")
        val plots = (0 until StatPlotSettingsMemory.size()).map { LcdPlotInk.forIdentity(StatPlotSettingsMemory.plot(it).color) }
        // Any color can be chosen, and the text of TRACE stays readable in all of them.
        val texts = DrawingColor.entries.map { FunctionSettings(it).textInk }
        (inks + plots + texts).forEach { ink ->
            val contrast = (lcd + 0.05) / (luminance(ink) + 0.05)
            assertTrue(contrast >= 3.0, "ink ${Integer.toHexString(ink)}: $contrast")
        }
    }

    @Test
    fun longModeRowsWrapWithoutClippingAnyOption() {
        // Four units per character plus the trailing gap, like the compact LCD face.
        val measure = { text: String -> text.length * 4 }
        val available = 134
        val lines = ModeRowLayout.wrap("Decimal Display", listOf("Float") + (0..9).map(Int::toString), available, measure)
        assertTrue(lines.size > 1)
        assertEquals((0..10).toList(), lines.flatMap { line -> line.options.map { it.optionIndex } })
        lines.forEach { line ->
            assertTrue(line.indent + measure(line.text) - 1 <= available, "$line")
            line.options.forEach { assertTrue(line.text.substring(it.start, it.end).isNotBlank()) }
        }
        // Continuation lines align under the first option.
        assertEquals(measure("Decimal Display: "), lines[1].indent)
        assertEquals(listOf("Short: A B"), ModeRowLayout.wrap("Short", listOf("A", "B"), available, measure).map { it.text })
        // The selected category's lines stay visible.
        assertEquals(1, ModeRowLayout.firstVisibleLine(11, 10, 9, 10))
        assertEquals(0, ModeRowLayout.firstVisibleLine(11, 10, 1, 2))
    }

    @Test
    fun everyPrimaryKeyHasAnExplicitCommand() {
        CalculatorKey.entries.forEach { key ->
            val command = CalculatorKeyBindings.resolve(key, ModifierLayer.NORMAL)
            assertFalse(command is CalculatorCommand.Placeholder, key.toString())
        }
    }

    @Test
    fun secondAndAlphaLayersHaveExplicitShiftedCommands() {
        val nonModifierKeys = CalculatorKey.entries - setOf(CalculatorKey.SECOND, CalculatorKey.ALPHA)
        val implementedSecondCommands = mapOf(
            CalculatorKey.LEFT to CalculatorCommand.LineStart,
            CalculatorKey.RIGHT to CalculatorCommand.LineEnd,
            CalculatorKey.Y_EQUALS to CalculatorCommand.OpenView(CalculatorView.STAT_PLOT),
            CalculatorKey.WINDOW to CalculatorCommand.OpenView(CalculatorView.TABLE_SETUP),
            CalculatorKey.GRAPH to CalculatorCommand.OpenView(CalculatorView.TABLE),
            CalculatorKey.ZOOM to CalculatorCommand.OpenView(CalculatorView.FORMAT),
            CalculatorKey.NEGATIVE to CalculatorCommand.InsertAns,
            CalculatorKey.DECIMAL to CalculatorCommand.InsertImaginaryUnit,
            CalculatorKey.POWER to CalculatorCommand.InsertPi,
            CalculatorKey.DIVIDE to CalculatorCommand.InsertEuler,
            CalculatorKey.SIN to CalculatorCommand.InsertInverseSine,
            CalculatorKey.COS to CalculatorCommand.InsertInverseCosine,
            CalculatorKey.TAN to CalculatorCommand.InsertInverseTangent,
            CalculatorKey.LOG to CalculatorCommand.InsertTenPower,
            CalculatorKey.LN to CalculatorCommand.InsertEulerPower,
            CalculatorKey.SQUARE to CalculatorCommand.InsertSquareRoot,
            CalculatorKey.COMMA to CalculatorCommand.InsertScientificExponent,
            CalculatorKey.ENTER to CalculatorCommand.RecallEntry,
            CalculatorKey.STORE to CalculatorCommand.OpenRecall,
            CalculatorKey.DELETE to CalculatorCommand.ToggleInsertMode,
            CalculatorKey.MATH to CalculatorCommand.OpenCompactMenu(CompactMenuId.TEST),
            CalculatorKey.STAT to CalculatorCommand.OpenCompactMenu(CompactMenuId.LIST),
            CalculatorKey.APPS to CalculatorCommand.OpenCompactMenu(CompactMenuId.ANGLE),
            CalculatorKey.VARS to CalculatorCommand.OpenCompactMenu(CompactMenuId.DISTRIBUTIONS),
            CalculatorKey.OPEN_PARENTHESIS to CalculatorCommand.OpenListLiteral,
            CalculatorKey.CLOSE_PARENTHESIS to CalculatorCommand.CloseListLiteral,
            CalculatorKey.RECIPROCAL to CalculatorCommand.OpenCompactMenu(CompactMenuId.MATRIX),
            CalculatorKey.TRACE to CalculatorCommand.OpenCompactMenu(CompactMenuId.CALCULATE),
            CalculatorKey.MULTIPLY to CalculatorCommand.InsertLeftBracket,
            CalculatorKey.SUBTRACT to CalculatorCommand.InsertRightBracket,
            CalculatorKey.DIGIT_0 to CalculatorCommand.OpenCatalog,
            CalculatorKey.DIGIT_1 to CalculatorCommand.InsertListName(CalculatorListName.L1),
            CalculatorKey.DIGIT_2 to CalculatorCommand.InsertListName(CalculatorListName.L2),
            CalculatorKey.DIGIT_3 to CalculatorCommand.InsertListName(CalculatorListName.L3),
            CalculatorKey.DIGIT_4 to CalculatorCommand.InsertListName(CalculatorListName.L4),
            CalculatorKey.DIGIT_5 to CalculatorCommand.InsertListName(CalculatorListName.L5),
            CalculatorKey.DIGIT_6 to CalculatorCommand.InsertListName(CalculatorListName.L6)
        )
        val implementedAlphaCommands = listOf(
            CalculatorKey.MATH,
            CalculatorKey.APPS,
            CalculatorKey.PROGRAM,
            CalculatorKey.RECIPROCAL,
            CalculatorKey.SIN,
            CalculatorKey.COS,
            CalculatorKey.TAN,
            CalculatorKey.POWER,
            CalculatorKey.SQUARE,
            CalculatorKey.COMMA,
            CalculatorKey.OPEN_PARENTHESIS,
            CalculatorKey.CLOSE_PARENTHESIS,
            CalculatorKey.DIVIDE,
            CalculatorKey.LOG,
            CalculatorKey.DIGIT_7,
            CalculatorKey.DIGIT_8,
            CalculatorKey.DIGIT_9,
            CalculatorKey.MULTIPLY,
            CalculatorKey.LN,
            CalculatorKey.DIGIT_4,
            CalculatorKey.DIGIT_5,
            CalculatorKey.DIGIT_6,
            CalculatorKey.SUBTRACT,
            CalculatorKey.STORE,
            CalculatorKey.DIGIT_1,
            CalculatorKey.DIGIT_2,
            CalculatorKey.DIGIT_3
        ).zip(CalculatorVariable.entries).toMap()
        val implementedAlphaMenus = mapOf(
            CalculatorKey.ADD to CalculatorCommand.InsertSecondsMark,
            CalculatorKey.Y_EQUALS to CalculatorCommand.OpenFunctionMenu(FunctionMenuTab.FRAC),
            CalculatorKey.WINDOW to CalculatorCommand.OpenFunctionMenu(FunctionMenuTab.FUNC),
            CalculatorKey.ZOOM to CalculatorCommand.OpenFunctionMenu(FunctionMenuTab.MTRX),
            CalculatorKey.TRACE to CalculatorCommand.OpenFunctionMenu(FunctionMenuTab.YVAR),
            CalculatorKey.VARIABLE to CalculatorCommand.BeginFractionTemplate
        )
        nonModifierKeys.forEach { key ->
            when {
                key == CalculatorKey.MODE ->
                    assertIs<CalculatorCommand.QuitToHome>(
                        CalculatorKeyBindings.resolve(key, ModifierLayer.SECOND)
                    )
                key in implementedSecondCommands ->
                    assertEquals(
                        implementedSecondCommands.getValue(key),
                        CalculatorKeyBindings.resolve(key, ModifierLayer.SECOND)
                    )
                else ->
                    assertIs<CalculatorCommand.Placeholder>(
                        CalculatorKeyBindings.resolve(key, ModifierLayer.SECOND)
                    )
            }
            if (key in implementedAlphaMenus) {
                assertEquals(
                    implementedAlphaMenus.getValue(key),
                    CalculatorKeyBindings.resolve(key, ModifierLayer.ALPHA)
                )
            } else if (key in implementedAlphaCommands) {
                assertEquals(
                    CalculatorCommand.InsertVariable(implementedAlphaCommands.getValue(key)),
                    CalculatorKeyBindings.resolve(key, ModifierLayer.ALPHA)
                )
            } else if (key == CalculatorKey.ENTER) {
                assertEquals(CalculatorCommand.Solve, CalculatorKeyBindings.resolve(key, ModifierLayer.ALPHA))
            } else {
                assertIs<CalculatorCommand.Placeholder>(
                    CalculatorKeyBindings.resolve(key, ModifierLayer.ALPHA)
                )
            }
        }
    }

    @Test
    fun secondModeQuitsToHomeAndConsumesTheModifier() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MODE))
        controller.state.historyNavigationPosition = 4
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        assertEquals(ModifierLayer.SECOND, controller.state.modifier)

        val result = controller.dispatch(CalculatorInputEvent(CalculatorKey.MODE))
        assertIs<DispatchResult.Handled>(result)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals(0, controller.state.historyNavigationPosition)

    }

    @Test
    fun shiftedPlaceholdersAreOneShotAndDoNotFallThroughToPrimaryAction() {
        val controller = CalculatorController()
        val beforeAlphaPlaceholder = CalculatorDisplayMemory.current()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        assertEquals(ModifierLayer.ALPHA, controller.state.modifier)
        val alphaResult = controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_0))
        assertIs<DispatchResult.Placeholder>(alphaResult)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)
        assertEquals(beforeAlphaPlaceholder, CalculatorDisplayMemory.current())
    }

    @Test
    fun pressingTheActiveModifierAgainCancelsIt() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)
    }

    @Test
    fun alphaLockPersistsAcrossCommandsAndTemporarySecondThenAlphaCancelsIt() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))

        assertTrue(controller.state.alphaLocked)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)

        assertIs<DispatchResult.Placeholder>(
            controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_0))
        )
        assertTrue(controller.state.alphaLocked)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        assertIs<DispatchResult.Placeholder>(
            controller.dispatch(CalculatorInputEvent(CalculatorKey.PROGRAM))
        )
        assertTrue(controller.state.alphaLocked)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)

        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        assertFalse(controller.state.alphaLocked)
    }

    @Test
    fun directViewKeysUseExplicitTransitionsAndResetTransientState() {
        val controller = CalculatorController()
        controller.state.historyNavigationPosition = 4
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MODE))

        assertEquals(CalculatorView.MODE, controller.state.view)
        assertEquals(0, controller.state.historyNavigationPosition)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)
    }

    @Test
    fun approvedStatEditOpensFromTheExplicitStatMenu() {
        val controller = CalculatorController()
        val result = controller.dispatch(CalculatorInputEvent(CalculatorKey.STAT))

        assertEquals(DispatchResult.Handled, result)
        assertEquals(CalculatorView.COMPACT_MENU, controller.state.view)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        assertEquals(CalculatorView.LIST_EDITOR, controller.state.view)
    }

    @Test
    fun approvedPhaseFourMenusUseExplicitTypedMappings() {
        assertEquals(
            CalculatorCommand.OpenCompactMenu(CompactMenuId.MATH),
            CalculatorKeyBindings.resolve(CalculatorKey.MATH, ModifierLayer.NORMAL)
        )
        assertEquals(
            CalculatorCommand.OpenCompactMenu(CompactMenuId.TEST),
            CalculatorKeyBindings.resolve(CalculatorKey.MATH, ModifierLayer.SECOND)
        )
        assertEquals(
            CalculatorCommand.OpenCompactMenu(CompactMenuId.ANGLE),
            CalculatorKeyBindings.resolve(CalculatorKey.APPS, ModifierLayer.SECOND)
        )
        assertEquals(
            CalculatorCommand.OpenFunctionMenu(FunctionMenuTab.FRAC),
            CalculatorKeyBindings.resolve(CalculatorKey.Y_EQUALS, ModifierLayer.ALPHA)
        )
        assertEquals(
            CalculatorCommand.OpenFunctionMenu(FunctionMenuTab.FUNC),
            CalculatorKeyBindings.resolve(CalculatorKey.WINDOW, ModifierLayer.ALPHA)
        )
        assertEquals(
            CalculatorCommand.OpenCompactMenu(CompactMenuId.VARS),
            CalculatorKeyBindings.resolve(CalculatorKey.VARS, ModifierLayer.NORMAL)
        )
        assertEquals(
            CalculatorCommand.OpenFunctionMenu(FunctionMenuTab.YVAR),
            CalculatorKeyBindings.resolve(CalculatorKey.TRACE, ModifierLayer.ALPHA)
        )
        assertEquals(
            CalculatorCommand.BeginFractionTemplate,
            CalculatorKeyBindings.resolve(CalculatorKey.VARIABLE, ModifierLayer.ALPHA)
        )
        assertEquals(
            CalculatorCommand.OpenCompactMenu(CompactMenuId.DISTRIBUTIONS),
            CalculatorKeyBindings.resolve(CalculatorKey.VARS, ModifierLayer.SECOND)
        )
    }

    @Test
    fun zoomAlphaShortcutRequiresPhysicalAlphaLayer() {
        val controller = CalculatorController()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ZOOM))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))

        assertIs<DispatchResult.Handled>(
            controller.dispatch(CalculatorInputEvent(CalculatorKey.SIN))
        )
        assertEquals(CalculatorView.GRAPH, controller.state.view)
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)
    }

    /** Screens in GUI units: 1920x1080 and 1280x720 at GUI scale 3, and 1280x720 at GUI scale 2. */
    private data class ScreenCase(val width: Int, val height: Int, val guiScale: Int)

    private val baseline = ScreenCase(640, 360, 3)
    private val small = ScreenCase(426, 240, 3)
    private val smallScaleTwo = ScreenCase(640, 360, 2)

    /** Survival's container is 176 GUI units wide, Creative's 195 (its tabs stay inside that span). */
    private fun centeredInventory(case: ScreenCase, width: Int = 176) =
        (case.width - width) / 2 to (case.width - width) / 2 + width

    private fun assertCompleteAndReachable(frame: CalculatorFrame, case: ScreenCase) {
        // Whole physical pixels per texel, and the complete LCD + keypad + controls on screen.
        assertEquals(frame.scale * frame.guiScale, frame.pixelScale.toDouble())
        val bounds = frame.bounds()
        assertTrue(bounds.left >= 0 && bounds.top >= 0, "$frame")
        assertTrue(bounds.right <= case.width && bounds.bottom <= case.height, "$frame in $case")
        CalculatorKeyLayout.keys.forEach { hitbox ->
            val mouseX = frame.x + (hitbox.sourceX + hitbox.width / 2.0) * frame.scale
            val mouseY = frame.y + (hitbox.sourceY + hitbox.height / 2.0) * frame.scale
            assertTrue(frame.containsCalculator(mouseX, mouseY))
            assertEquals(null, frame.controlAt(mouseX, mouseY))
            assertEquals(
                hitbox.key,
                CalculatorKeyLayout.hitTest(
                    frame.toLocalX(mouseX),
                    frame.toLocalY(mouseY),
                    0,
                    0,
                    CalculatorKeyLayout.SOURCE_WIDTH,
                    CalculatorKeyLayout.SOURCE_HEIGHT
                ),
                "${hitbox.key} at ${frame.pixelScale}px/texel"
            )
        }
        // The D-pad hub stays a dead zone after the inverse transform.
        val hubX = frame.x + 120.5 * frame.scale
        val hubY = frame.y + 162.5 * frame.scale
        assertEquals(null, CalculatorKeyLayout.hitTest(frame.toLocalX(hubX), frame.toLocalY(hubY), 0, 0, 160, 332))
        val toast = CalculatorPresentationLayout.toastZone(case.width)
        frame.controls.forEach { control ->
            val rect = frame.controlBounds(control)
            assertEquals(control, frame.controlAt(rect.left + 0.5, rect.top + 0.5))
            // Vanilla toasts draw above screens: presentation controls stay outside the first slot.
            assertTrue(
                rect.right <= toast.left || rect.top >= toast.bottom,
                "$control under the toast slot in $frame"
            )
            assertFalse(frame.containsCalculator(rect.left + 0.5, rect.top + 0.5))
        }
    }

    @Test
    fun dedicatedPresentationFitsWithWholePixelScaleAndExactHitboxes() {
        val defaults = CalculatorUiPreferences()
        val native = CalculatorPresentationLayout.dedicated(baseline.width, baseline.height, 3, defaults)
        assertEquals(3, native.pixelScale)
        assertCompleteAndReachable(native, baseline)

        // 332 texels cannot fit 240 GUI units at 3 px/texel; 2 px/texel (664 of 720 px) keeps every key.
        val fallback = CalculatorPresentationLayout.dedicated(small.width, small.height, 3, defaults)
        assertEquals(2, fallback.pixelScale)
        assertEquals(1, CalculatorPresentationLayout.dedicated(small.width, small.height, 3, defaults.copy(pixelScale = 1)).pixelScale)
        assertCompleteAndReachable(fallback, small)
        assertCompleteAndReachable(
            CalculatorPresentationLayout.dedicated(smallScaleTwo.width, smallScaleTwo.height, 2, defaults),
            smallScaleTwo
        )
    }

    @Test
    fun sidecarDocksBesideInventoryOrFallsBackWhenTooTight() {
        val defaults = CalculatorUiPreferences()
        val (inventoryLeft, inventoryRight) = centeredInventory(baseline)
        val left = checkNotNull(
            sidecarBeside(baseline.width, baseline.height, 3, inventoryLeft, inventoryRight, defaults, 34)
        )
        assertEquals(CalculatorDock.LEFT, left.side)
        assertEquals(3, left.pixelScale)
        assertTrue(left.bounds().right <= inventoryLeft - CalculatorPresentationLayout.SIDECAR_GAP)
        assertTrue(left.bounds().left >= 34)
        assertCompleteAndReachable(left, baseline)
        // Item slots beside the calculator are not intercepted.
        assertFalse(left.interceptsPointer(inventoryLeft + 8.0, 200.0))
        assertFalse(left.interceptsPointer(10.0, 340.0))

        val right = checkNotNull(
            sidecarBeside(
                baseline.width, baseline.height, 3, inventoryLeft, inventoryRight, defaults.copy(dock = CalculatorDock.RIGHT), 34
            )
        )
        assertEquals(CalculatorDock.RIGHT, right.side)
        assertTrue(right.bounds().left >= inventoryRight + CalculatorPresentationLayout.SIDECAR_GAP)
        assertCompleteAndReachable(right, baseline)

        // Shifted recipe book: neither side fits 3 px/texel, so the wider side uses 2 px/texel.
        val withBook = checkNotNull(sidecarBeside(640, 360, 3, 160, 485, defaults, 34))
        assertEquals(CalculatorDock.RIGHT, withBook.side)
        assertEquals(2, withBook.pixelScale)
        assertCompleteAndReachable(withBook, baseline)

        // 1280x720 at GUI 3 is too tight beside the inventory: the dedicated screen is used instead.
        val (smallLeft, smallRight) = centeredInventory(small)
        assertEquals(null, sidecarBeside(small.width, small.height, 3, smallLeft, smallRight, defaults, 34))
        val (scaleTwoLeft, scaleTwoRight) = centeredInventory(smallScaleTwo)
        assertCompleteAndReachable(
            checkNotNull(sidecarBeside(640, 360, 2, scaleTwoLeft, scaleTwoRight, defaults, 34)),
            smallScaleTwo
        )

        // Creative's wider container still leaves room for the full-size sidecar on either side.
        val (creativeLeft, creativeRight) = centeredInventory(baseline, 195)
        CalculatorDock.entries.forEach { dock ->
            val creative = checkNotNull(
                sidecarBeside(
                    baseline.width, baseline.height, 3, creativeLeft, creativeRight, defaults.copy(dock = dock), 34
                )
            )
            assertEquals(if (dock == CalculatorDock.RIGHT) CalculatorDock.RIGHT else CalculatorDock.LEFT, creative.side)
            assertEquals(3, creative.pixelScale)
            assertTrue(creative.bounds().right < creativeLeft || creative.bounds().left > creativeRight)
            assertTrue(creative.bounds().left >= 34)
            assertCompleteAndReachable(creative, baseline)
        }
    }

    /** The sidecar beside an inventory that occupies [occupiedLeft, occupiedRight). */
    private fun sidecarBeside(
        screenWidth: Int,
        screenHeight: Int,
        guiScale: Int,
        occupiedLeft: Int,
        occupiedRight: Int,
        preferences: CalculatorUiPreferences,
        reservedLeft: Int = CalculatorPresentationLayout.MARGIN
    ): CalculatorFrame? = CalculatorPresentationLayout.sidecar(
        SidecarSpace(
            screenWidth,
            screenHeight,
            GuiRect(occupiedLeft, 0, occupiedRight, screenHeight),
            reservedLeft = reservedLeft
        ),
        guiScale,
        preferences
    )

    /**
     * Inventory states at the normal window sizes: the horizontal span the inventory occupies, then the
     * AUTO sidecar with the badge shown, AUTO with the badge hidden, a right-docked one with the badge, and
     * AUTO by the 1.0 rule with the badge.
     */
    private val inventoryStates = """
        960x540@2 | survival | 392..568 | LEFT 224,104 x2 swap | LEFT 224,104 x2 swap | RIGHT 576,104 x2 swap | LEFT 224,104 x2 swap
        960x540@2 | recipe book | 288..645 | RIGHT 653,104 x2 swap | RIGHT 653,104 x2 swap | RIGHT 653,104 x2 swap | LEFT 120,104 x2 swap
        960x540@2 | effects | 392..690 | LEFT 224,104 x2 swap | LEFT 224,104 x2 swap | RIGHT 698,104 x2 swap | LEFT 224,104 x2 swap
        960x540@2 | recipe book + effects | 288..767 | LEFT 120,104 x2 swap | LEFT 120,104 x2 swap | RIGHT 775,104 x2 swap | LEFT 120,104 x2 swap
        960x540@2 | creative | 382..577 | LEFT 214,104 x2 swap | LEFT 214,104 x2 swap | RIGHT 585,104 x2 swap | LEFT 214,104 x2 swap
        960x540@2 | creative + effects | 382..699 | LEFT 214,104 x2 swap | LEFT 214,104 x2 swap | RIGHT 707,104 x2 swap | LEFT 214,104 x2 swap
        640x360@3 | survival | 232..408 | LEFT 64,14 x3 swap | LEFT 64,14 x3 swap | RIGHT 416,14 x3 swap | LEFT 64,14 x3 swap
        640x360@3 | recipe book | 128..485 | RIGHT 493,69 x2 | RIGHT 493,69 x2 | RIGHT 493,69 x2 | RIGHT 493,69 x2
        640x360@3 | effects | 232..530 | LEFT 64,14 x3 | LEFT 64,14 x3 | LEFT 64,14 x3 | LEFT 64,14 x3
        640x360@3 | recipe book + effects | 128..607 | dedicated | dedicated | dedicated | dedicated
        640x360@3 | creative | 222..417 | LEFT 54,14 x3 swap | LEFT 54,14 x3 swap | RIGHT 425,14 x3 swap | LEFT 54,14 x3 swap
        640x360@3 | creative + effects | 222..539 | LEFT 54,14 x3 | LEFT 54,14 x3 | LEFT 54,14 x3 | LEFT 54,14 x3
        480x270@4 | survival | 152..328 | RIGHT 336,11 x3 swap | LEFT 24,11 x3 swap | RIGHT 336,11 x3 swap | RIGHT 336,11 x3 swap
        480x270@4 | recipe book | 48..405 | dedicated | dedicated | dedicated | dedicated
        480x270@4 | effects | 152..450 | LEFT 64,52 x2 | LEFT 24,11 x3 | LEFT 64,52 x2 | LEFT 64,52 x2
        480x270@4 | recipe book + effects | 48..439 | dedicated | dedicated | dedicated | dedicated
        480x270@4 | creative | 142..337 | LEFT 54,52 x2 swap | LEFT 54,52 x2 swap | RIGHT 345,52 x2 swap | LEFT 54,52 x2 swap
        480x270@4 | creative + effects | 142..459 | LEFT 54,52 x2 | LEFT 54,52 x2 | LEFT 54,52 x2 | LEFT 54,52 x2
        640x360@2 | survival | 232..408 | LEFT 64,14 x2 swap | LEFT 64,14 x2 swap | RIGHT 416,14 x2 swap | LEFT 64,14 x2 swap
        640x360@2 | recipe book | 128..485 | dedicated | dedicated | dedicated | dedicated
        640x360@2 | effects | 232..530 | LEFT 64,14 x2 | LEFT 64,14 x2 | LEFT 64,14 x2 | LEFT 64,14 x2
        640x360@2 | recipe book + effects | 128..607 | dedicated | dedicated | dedicated | dedicated
        640x360@2 | creative | 222..417 | LEFT 54,14 x2 swap | LEFT 54,14 x2 swap | RIGHT 425,14 x2 swap | LEFT 54,14 x2 swap
        640x360@2 | creative + effects | 222..539 | LEFT 54,14 x2 | LEFT 54,14 x2 | LEFT 54,14 x2 | LEFT 54,14 x2
        427x240@3 | survival | 125..301 | dedicated | dedicated | dedicated | dedicated
        427x240@3 | recipe book | 22..378 | dedicated | dedicated | dedicated | dedicated
        427x240@3 | effects | 125..423 | dedicated | dedicated | dedicated | dedicated
        427x240@3 | recipe book + effects | 22..412 | dedicated | dedicated | dedicated | dedicated
        427x240@3 | creative | 116..311 | dedicated | dedicated | dedicated | dedicated
        427x240@3 | creative + effects | 116..345 | dedicated | dedicated | dedicated | dedicated
        854x480@3 | survival | 339..515 | LEFT 171,74 x3 swap | LEFT 171,74 x3 swap | RIGHT 523,74 x3 swap | LEFT 171,74 x3 swap
        854x480@3 | recipe book | 235..592 | RIGHT 600,74 x3 swap | RIGHT 600,74 x3 swap | RIGHT 600,74 x3 swap | LEFT 67,74 x3 swap
        854x480@3 | effects | 339..637 | LEFT 171,74 x3 swap | LEFT 171,74 x3 swap | RIGHT 645,74 x3 swap | LEFT 171,74 x3 swap
        854x480@3 | recipe book + effects | 235..714 | LEFT 67,74 x3 swap | LEFT 67,74 x3 swap | RIGHT 722,129 x2 swap | LEFT 67,74 x3 swap
        854x480@3 | creative | 329..524 | LEFT 161,74 x3 swap | LEFT 161,74 x3 swap | RIGHT 532,74 x3 swap | LEFT 161,74 x3 swap
        854x480@3 | creative + effects | 329..646 | LEFT 161,74 x3 swap | LEFT 161,74 x3 swap | RIGHT 654,74 x3 swap | LEFT 161,74 x3 swap
        640x360@4 | survival | 232..408 | LEFT 64,14 x4 swap | LEFT 64,14 x4 swap | RIGHT 416,14 x4 swap | LEFT 64,14 x4 swap
        640x360@4 | recipe book | 128..485 | RIGHT 493,56 x3 | RIGHT 493,56 x3 swap | RIGHT 493,56 x3 | RIGHT 493,56 x3
        640x360@4 | effects | 232..530 | LEFT 64,14 x4 swap | LEFT 64,14 x4 swap | RIGHT 538,97 x2 swap | LEFT 64,14 x4 swap
        640x360@4 | recipe book + effects | 128..607 | dedicated | LEFT 40,97 x2 | dedicated | dedicated
        640x360@4 | creative | 222..417 | LEFT 54,14 x4 swap | LEFT 54,14 x4 swap | RIGHT 425,14 x4 swap | LEFT 54,14 x4 swap
        640x360@4 | creative + effects | 222..539 | LEFT 54,14 x4 | LEFT 54,14 x4 | LEFT 54,14 x4 | LEFT 54,14 x4
        320x180@4 | survival | 72..248 | dedicated | dedicated | dedicated | dedicated
        320x180@4 | recipe book | 72..248 | dedicated | dedicated | dedicated | dedicated
        320x180@4 | effects | 72..282 | dedicated | dedicated | dedicated | dedicated
        320x180@4 | recipe book + effects | 72..282 | dedicated | dedicated | dedicated | dedicated
        320x180@4 | creative | 62..257 | dedicated | dedicated | dedicated | dedicated
        320x180@4 | creative + effects | 62..291 | dedicated | dedicated | dedicated | dedicated
    """.trimIndent().lines()

    private fun describePlacement(frame: CalculatorFrame?): String =
        frame?.run { "$side $x,$y x$pixelScale${if (canSwapSide) " swap" else ""}" } ?: "dedicated"

    @Test
    fun inventoryStatesKeepTheirOccupiedSpanAndPlacement() {
        val defaults = CalculatorUiPreferences()
        val actual = inventoryStates.map { row ->
            val (screen, state) = row.split('|').map(String::trim)
            val (width, height, guiScale) = screen.split('x', '@').map(String::toInt)
            // Vanilla's own container position: an open recipe book shifts it unless the screen is too narrow.
            val creative = state.startsWith("creative")
            val containerWidth = if (creative) 195 else 176
            val containerHeight = if (creative) 136 else 166
            val bookOpen = "recipe book" in state
            val containerLeft =
                if (bookOpen && width >= 379) 177 + (width - containerWidth - 200) / 2 else (width - containerWidth) / 2
            val containerTop = (height - containerHeight) / 2
            val container =
                GuiRect(containerLeft, containerTop, containerLeft + containerWidth, containerTop + containerHeight)
            val space = SidecarSpace(
                width,
                height,
                container,
                (if (bookOpen) SidecarSpace.recipeBook(width, height, container) else emptyList()) +
                    listOfNotNull(if ("effects" in state) SidecarSpace.statusEffects(width, container) else null)
            )
            val placements = listOf(
                defaults to 34,
                defaults.copy(badgeVisible = false) to CalculatorPresentationLayout.MARGIN,
                defaults.copy(dock = CalculatorDock.RIGHT) to 34,
                defaults.copy(autoRule = CalculatorAutoRule.VERSION_1_0) to 34
            ).map { (preferences, reservedLeft) ->
                describePlacement(
                    CalculatorPresentationLayout.sidecar(space.copy(reservedLeft = reservedLeft), guiScale, preferences)
                )
            }
            (listOf(screen, state, space.occupied.run { "$left..$right" }) + placements).joinToString(" | ")
        }
        assertEquals(inventoryStates.joinToString("\n"), actual.joinToString("\n"))
    }

    @Test
    fun obstaclesNarrowOnlyTheirOwnSideAndVisibleAreasFollowTheToolbar() {
        val container = GuiRect(232, 97, 408, 263)
        val open = SidecarSpace(640, 360, container, reservedLeft = 34)
        assertEquals(GuiSpan(34, 224), open.freeRegion(CalculatorDock.LEFT))
        assertEquals(GuiSpan(416, 636), open.freeRegion(CalculatorDock.RIGHT))
        // Without a reservation the ordinary screen margin still applies.
        assertEquals(4, open.copy(reservedLeft = 0).freeRegion(CalculatorDock.LEFT).left)
        val inside = open.copy(obstacles = listOf(GuiRect(300, 100, 320, 120)))
        assertEquals(open.occupied, inside.occupied)
        val beside = open.copy(obstacles = listOf(GuiRect(410, 97, 442, 263)))
        assertEquals(open.freeRegion(CalculatorDock.LEFT), beside.freeRegion(CalculatorDock.LEFT))
        assertEquals(GuiSpan(450, 636), beside.freeRegion(CalculatorDock.RIGHT))

        val defaults = CalculatorUiPreferences()
        val expanded = checkNotNull(CalculatorPresentationLayout.sidecar(open, 3, defaults))
        assertEquals(listOf(GuiRect(64, 14, 224, 346), GuiRect(50, 14, 62, 124)), expanded.visibleAreas())
        val collapsed = checkNotNull(
            CalculatorPresentationLayout.sidecar(open, 3, defaults.copy(toolbarCollapsed = true))
        )
        assertEquals(listOf(GuiRect(64, 14, 224, 346), GuiRect(50, 14, 62, 26)), collapsed.visibleAreas())
    }

    /** The side the sidecar uses beside a container spanning [left, right) and what is drawn next to it. */
    private fun SidecarSpace.sideFor(
        preferences: CalculatorUiPreferences,
        guiScale: Int = 3,
        kept: CalculatorDock? = null
    ): CalculatorDock? = CalculatorPresentationLayout.sidecar(this, guiScale, preferences, kept)?.side

    @Test
    fun autoOpensOnTheSideWithMoreSpaceAndTiesStayLeft() {
        val auto = CalculatorUiPreferences()
        val left = CalculatorDock.LEFT
        val right = CalculatorDock.RIGHT
        fun space(width: Int, containerLeft: Int, containerRight: Int, vararg obstacles: GuiRect) =
            SidecarSpace(width, 360, GuiRect(containerLeft, 97, containerRight, 263), obstacles.toList(), 34)

        // The badge takes room only on the left. It must not make the right side count as the larger one.
        assertEquals(left, space(640, 232, 408).sideFor(auto))
        // An odd screen width leaves one unit more on the right; that is a tie, up to a difference of 8.
        assertEquals(left, space(641, 232, 408).sideFor(auto))
        assertEquals(left, space(700, 258, 434).sideFor(auto))
        assertEquals(right, space(701, 258, 434).sideFor(auto))
        // Beyond a tie the wider side wins even when both would show the calculator equally large.
        assertEquals(right, space(700, 220, 420).sideFor(auto))
        assertEquals(left, space(700, 270, 470).sideFor(auto))
        assertEquals(left, space(700, 262, 438, GuiRect(440, 97, 472, 263)).sideFor(auto))
        assertEquals(right, space(700, 262, 438, GuiRect(220, 97, 260, 263)).sideFor(auto))
        // The wider side is skipped when it is unusable for another reason, here the badge on a narrow screen.
        val badgeBlocks = SidecarSpace(452, 360, GuiRect(152, 97, 318, 263), reservedLeft = 34)
        assertEquals(140 to 122, badgeBlocks.freeWidth(left) to badgeBlocks.freeWidth(right))
        assertEquals(right, badgeBlocks.sideFor(auto))
        assertEquals(left, badgeBlocks.copy(reservedLeft = 4).sideFor(auto))

        // Ties: away from a recipe viewer's item list first, then the larger calculator, then left.
        val even = space(640, 232, 408)
        assertEquals(right, even.copy(viewerListSide = left).sideFor(auto))
        assertEquals(left, even.copy(viewerListSide = right).sideFor(auto))
        assertEquals(right, space(700, 220, 420).copy(viewerListSide = right).sideFor(auto))
        val scaleFour = SidecarSpace(480, 270, GuiRect(152, 52, 328, 218), reservedLeft = 34)
        assertEquals(right, scaleFour.sideFor(auto, guiScale = 4))
        assertEquals(left, scaleFour.copy(reservedLeft = 4).sideFor(auto, guiScale = 4))

        // Neither side usable: no sidecar, whatever is preferred or kept.
        val tight = SidecarSpace(427, 240, GuiRect(125, 37, 301, 203), reservedLeft = 34)
        CalculatorDock.entries.forEach { assertEquals(null, tight.sideFor(auto.copy(dock = it), kept = left)) }

        // A calculator moved in 1.0 keeps 1.0's rule: the larger calculator, ties left, whatever is roomier.
        val old = auto.copy(autoRule = CalculatorAutoRule.VERSION_1_0, sidecarDistance = 0.4)
        assertEquals(left, space(700, 220, 420).sideFor(old))
        assertEquals(right, space(640, 191, 409).sideFor(old))
    }

    @Test
    fun autoKeepsItsSideWhileShownAndAPinnedSideReturns() {
        val auto = CalculatorUiPreferences()
        val left = CalculatorDock.LEFT
        val right = CalculatorDock.RIGHT
        val container = GuiRect(232, 97, 408, 263)
        val plain = SidecarSpace(640, 360, container, reservedLeft = 34)
        val memory = SidecarAutoSide()
        fun show(space: SidecarSpace, preferences: CalculatorUiPreferences = auto): CalculatorFrame? =
            CalculatorPresentationLayout.sidecar(space, 3, preferences, memory.side).also(memory::settle)

        assertEquals(left, show(plain)?.side)
        // The left side becomes narrower than the right, but the calculator still fits there.
        val narrowed = plain.copy(obstacles = listOf(GuiRect(215, 97, 232, 263)))
        assertEquals(right, narrowed.sideFor(auto))
        assertEquals(left, show(narrowed)?.side)
        // Showing or hiding the badge does not move it either.
        assertEquals(left, show(plain.copy(reservedLeft = 4))?.side)
        assertEquals(left, show(plain)?.side)
        // No room on its side: the other one is used for that time and reported, then the calculator returns.
        val blocked = plain.copy(obstacles = listOf(GuiRect(100, 97, 232, 263)))
        val away = checkNotNull(show(blocked))
        assertEquals(right, away.side)
        assertEquals(left, away.homeSide)
        assertTrue(away.dockFallbackActive)
        assertEquals(left, show(plain)?.side)
        assertFalse(checkNotNull(show(plain)).dockFallbackActive)
        // Shown nowhere for a while, it still comes back to its side.
        assertEquals(null, show(blocked.copy(obstacles = blocked.obstacles + GuiRect(408, 97, 600, 263))))
        assertEquals(left, show(plain)?.side)
        // Opening again, resizing or resetting the layout chooses anew.
        memory.forget()
        assertEquals(right, show(narrowed)?.side)
        assertEquals(right, show(plain)?.side)

        // The 1.0 rule also decides only when opening: making the calculator smaller must not move it.
        memory.forget()
        val old = auto.copy(autoRule = CalculatorAutoRule.VERSION_1_0, sidecarDistance = 0.4)
        assertEquals(right, narrowed.sideFor(old))
        assertEquals(right, show(narrowed, old)?.side)
        assertEquals(left, narrowed.sideFor(old.copy(pixelScale = 2)))
        assertEquals(right, show(narrowed, old.copy(pixelScale = 2))?.side)

        // A pinned side behaves the same without any memory and never becomes AUTO's choice.
        memory.forget()
        val pinnedLeft = auto.copy(dock = left)
        assertEquals(right, show(blocked, pinnedLeft)?.side)
        assertEquals(null, memory.side)
        assertEquals(left, show(plain, pinnedLeft)?.side)
    }

    @Test
    fun movingTheSidecarPinsItsSide() {
        val auto = CalculatorUiPreferences()
        val left = CalculatorDock.LEFT
        val right = CalculatorDock.RIGHT
        val space = SidecarSpace(640, 360, GuiRect(232, 97, 408, 263), reservedLeft = 34)
        val shown = checkNotNull(CalculatorPresentationLayout.sidecar(space, 3, auto))

        // A press without movement changes nothing, also where the saved fraction is not a whole unit.
        assertEquals(auto, shown.dragged(auto, shown.x, shown.y))
        assertEquals(auto, shown.dragged(auto, 5_000, shown.y))
        val between = auto.copy(sidecarDistance = 0.333, sidecarVertical = 0.52)
        val resting = checkNotNull(CalculatorPresentationLayout.sidecar(space, 3, between))
        assertEquals(between, resting.dragged(between, resting.x, resting.y))
        // Resizing keeps AUTO.
        assertEquals(CalculatorDock.AUTO, shown.resized(auto, -1).dock)

        // Movement pins the side it is on; an axis that did not move keeps its exact value.
        val moved = shown.dragged(auto, shown.x, shown.y - 5)
        assertEquals(left, moved.dock)
        assertEquals(auto.sidecarDistance, moved.sidecarDistance)
        assertEquals(0.25, moved.sidecarVertical)
        val old = auto.copy(autoRule = CalculatorAutoRule.VERSION_1_0, sidecarDistance = 0.5)
        val oldShown = checkNotNull(CalculatorPresentationLayout.sidecar(space, 3, old))
        assertEquals(CalculatorAutoRule.MORE_SPACE, oldShown.dragged(old, oldShown.x - 4, oldShown.y).autoRule)
        // Away from a pinned side that has no room, the side it is on now counts.
        val fallback = checkNotNull(
            CalculatorPresentationLayout.sidecar(
                space.copy(obstacles = listOf(GuiRect(410, 97, 600, 263))), 3, auto.copy(dock = right)
            )
        )
        assertEquals(left, fallback.dragged(auto.copy(dock = right), fallback.x, fallback.y - 3).dock)

        // Swap Side pins the other side, Reset layout returns to AUTO.
        assertEquals(right, shown.swapped(auto).dock)
        assertEquals(left, checkNotNull(CalculatorPresentationLayout.sidecar(space, 3, shown.swapped(auto))).swapped(auto).dock)
        assertEquals(CalculatorAutoRule.MORE_SPACE, oldShown.swapped(old).autoRule)
        assertEquals(auto, moved.resetLayout())

        // The dedicated screen has no side to pin.
        val dedicated = CalculatorPresentationLayout.dedicated(640, 360, 3, auto)
        assertEquals(CalculatorDock.AUTO, dedicated.dragged(auto, 10, 10).dock)
    }

    @Test
    fun badgeUsesItsCornerAndMovesAsideForWhatIsDrawnThere() {
        val plain = SidecarSpace(640, 360, GuiRect(232, 97, 408, 263))
        fun place(corner: CalculatorBadgeCorner, vararg blocked: GuiRect, space: SidecarSpace = plain) =
            BadgePlacement.place(space, corner, blocked.toList())

        val bottomLeft = GuiRect(10, 330, 30, 350)
        val bottomRight = GuiRect(610, 330, 630, 350)
        val topLeft = GuiRect(10, 10, 30, 30)
        assertEquals(bottomLeft, place(CalculatorBadgeCorner.BOTTOM_LEFT))
        assertEquals(bottomRight, place(CalculatorBadgeCorner.BOTTOM_RIGHT))
        assertEquals(topLeft, place(CalculatorBadgeCorner.TOP_LEFT))
        // The top right corner belongs to vanilla's toasts, so its badge sits below them.
        assertEquals(GuiRect(610, 34, 630, 54), place(CalculatorBadgeCorner.TOP_RIGHT))

        // Buttons in the corner: along the screen edge, past all of them.
        assertEquals(GuiRect(10, 316, 30, 336), place(CalculatorBadgeCorner.BOTTOM_LEFT, GuiRect(2, 338, 22, 358)))
        assertEquals(
            GuiRect(10, 290, 30, 310),
            place(CalculatorBadgeCorner.BOTTOM_LEFT, GuiRect(2, 312, 22, 330), GuiRect(2, 338, 22, 358))
        )
        assertEquals(GuiRect(10, 42, 30, 62), place(CalculatorBadgeCorner.TOP_LEFT, GuiRect(0, 0, 60, 40)))
        // Touching is not blocking.
        assertEquals(bottomLeft, place(CalculatorBadgeCorner.BOTTOM_LEFT, GuiRect(30, 300, 80, 360)))
        // A list along the whole edge: the next free corner. Everything taken: no badge.
        val leftList = GuiRect(0, 0, 90, 360)
        val rightList = GuiRect(550, 0, 640, 360)
        assertEquals(bottomRight, place(CalculatorBadgeCorner.BOTTOM_LEFT, leftList))
        assertEquals(bottomLeft, place(CalculatorBadgeCorner.TOP_RIGHT, rightList))
        assertEquals(null, place(CalculatorBadgeCorner.BOTTOM_LEFT, leftList, rightList))
        // What fills only the lower half sends the badge to another corner, not up the edge.
        assertEquals(bottomRight, place(CalculatorBadgeCorner.BOTTOM_LEFT, GuiRect(0, 190, 90, 360)))
        // Neither the container nor what belongs to it is ever covered.
        val wide = SidecarSpace(320, 180, GuiRect(20, 10, 300, 170))
        assertEquals(null, place(CalculatorBadgeCorner.BOTTOM_LEFT, space = wide))
        assertEquals(
            bottomRight,
            place(CalculatorBadgeCorner.BOTTOM_LEFT, space = plain.copy(obstacles = listOf(GuiRect(0, 97, 232, 360))))
        )
    }

    @Test
    fun calculatorKeepsClearOfTheBadgeOnEitherSide() {
        val auto = CalculatorUiPreferences()
        val plain = SidecarSpace(640, 360, GuiRect(232, 97, 408, 263))
        fun CalculatorFrame.isClearOf(badge: GuiRect?) = badge == null || visibleAreas().none(badge::overlaps)

        // The outermost sidecar position stops at the badge, whichever corner it is in; the default as in 1.0.
        val outermost = auto.copy(sidecarDistance = 1.0)
        CalculatorBadgeCorner.entries.forEach { corner ->
            listOf(CalculatorDock.LEFT, CalculatorDock.RIGHT).forEach { dock ->
                val preferences = outermost.copy(dock = dock, badgeCorner = corner)
                val arrangement = InventoryArrangement.of(plain, 3, preferences)
                val frame = checkNotNull(arrangement.frame)
                assertEquals(dock, frame.side)
                assertTrue(frame.isClearOf(arrangement.badge), "$corner $dock")
                val besideBadge = corner.onLeft == (dock == CalculatorDock.LEFT)
                val bounds = frame.bounds()
                if (dock == CalculatorDock.LEFT) {
                    assertEquals(if (besideBadge) 34 else 4, bounds.left, "$corner")
                } else {
                    assertEquals(if (besideBadge) 606 else 636, bounds.right, "$corner")
                }
                val hidden = InventoryArrangement.of(plain, 3, preferences.copy(badgeVisible = false))
                assertEquals(null, hidden.badge)
                assertEquals(
                    if (dock == CalculatorDock.LEFT) 4 else 636,
                    checkNotNull(hidden.frame).bounds().let { if (dock == CalculatorDock.LEFT) it.left else it.right }
                )
            }
        }
        // The corner is not part of the space that decides AUTO's side.
        CalculatorBadgeCorner.entries.forEach { corner ->
            assertEquals(
                CalculatorDock.LEFT,
                InventoryArrangement.of(plain, 3, auto.copy(badgeCorner = corner)).frame?.side
            )
        }

        // An open recipe book leaves room only on the right, and a badge there would take it from the
        // calculator. The calculator is more useful: it is shown and the badge goes elsewhere if necessary.
        val container = GuiRect(309, 97, 485, 263)
        val withBook = SidecarSpace(640, 360, container, SidecarSpace.recipeBook(640, 360, container))
        val right = auto.copy(badgeCorner = CalculatorBadgeCorner.BOTTOM_RIGHT, sidecarDistance = 1.0)
        val shown = InventoryArrangement.of(withBook, 3, right)
        assertEquals(CalculatorDock.RIGHT, shown.frame?.side)
        assertEquals(2, shown.frame?.pixelScale)
        assertTrue(checkNotNull(shown.frame).isClearOf(checkNotNull(shown.badge)))
        val low = InventoryArrangement.of(withBook, 3, right.copy(sidecarVertical = 1.0))
        assertTrue(checkNotNull(low.frame).isClearOf(checkNotNull(low.badge)))
        assertEquals(GuiRect(10, 330, 30, 350), low.badge)
        // Until the calculator is opened the badge stays in its corner.
        assertEquals(
            GuiRect(610, 330, 630, 350),
            InventoryArrangement.of(withBook, 3, right.copy(sidecarVertical = 1.0), calculatorShown = false).badge
        )
        // The dedicated presentation has no sidecar, only the badge.
        val dedicated = auto.copy(preferredPresentation = CalculatorPresentationPreference.DEDICATED)
        assertEquals(InventoryArrangement(null, GuiRect(10, 330, 30, 350)), InventoryArrangement.of(plain, 3, dedicated))
        // A viewer's list pushes the badge to the other edge, and the calculator's margin follows it there.
        val pushed = InventoryArrangement.of(
            plain, 3, outermost.copy(dock = CalculatorDock.RIGHT), badgeObstacles = listOf(GuiRect(0, 0, 40, 360))
        )
        assertEquals(GuiRect(610, 330, 630, 350), pushed.badge)
        assertEquals(606, pushed.frame?.bounds()?.right)
    }

    @Test
    fun calculatorAndBadgeStepAsideForAViewersFixedControls() {
        val auto = CalculatorUiPreferences()
        val left = CalculatorDock.LEFT
        val right = CalculatorDock.RIGHT
        val plain = SidecarSpace(640, 360, GuiRect(232, 97, 408, 263))
        // Two buttons in the bottom left corner and a search row at the bottom right, as at 1080p GUI scale 3.
        val buttons = GuiRect(6, 334, 48, 354)
        val search = GuiRect(414, 334, 634, 354)
        val space = plain.copy(softControls = listOf(buttons, search), viewerListSide = right)
        fun arrange(preferences: CalculatorUiPreferences, room: SidecarSpace = space, scale: Int = 3) =
            InventoryArrangement.of(room, scale, preferences)
        fun InventoryArrangement.body() = checkNotNull(frame).visibleAreas().first()

        // The badge goes above the buttons, the calculator does not touch them and stays where it was.
        val opened = arrange(auto)
        assertEquals(GuiRect(10, 312, 30, 332), opened.badge)
        assertEquals(GuiRect(64, 14, 224, 346), opened.body())
        // Without a badge the outermost position would cover them: the shortest way out is upwards.
        val outermost = auto.copy(badgeVisible = false, sidecarDistance = 1.0)
        assertEquals(GuiRect(18, 14, 178, 346), arrange(outermost, plain).body())
        assertEquals(GuiRect(18, 0, 178, 332), arrange(outermost).body())
        // On the right the search row leaves the full height above it, up to the edge of the screen.
        val onRight = arrange(auto.copy(dock = right))
        assertEquals(3, onRight.frame?.pixelScale)
        assertEquals(GuiRect(416, 0, 576, 332), onRight.body())
        // Stepping aside is not moving: a click keeps the saved place, a sideways drag the saved height.
        val pinned = auto.copy(dock = right)
        val frame = checkNotNull(onRight.frame)
        assertEquals(pinned, frame.dragged(pinned, frame.x, frame.y))
        assertEquals(pinned.sidecarVertical, frame.dragged(pinned, frame.x + 10, frame.y).sidecarVertical)

        // Less height: the largest size that stays clear, and no Larger button that would do nothing.
        val higher = plain.copy(softControls = listOf(GuiRect(414, 300, 634, 320)))
        val smaller = checkNotNull(arrange(pinned, higher).frame)
        assertEquals(2 to 2, smaller.pixelScale to smaller.maxPixelScale)
        assertFalse(smaller.canGrow)
        assertTrue(smaller.visibleAreas().none(higher.softControls.single()::overlaps))
        // No place at all: the calculator is still shown where it belongs.
        val everywhere = plain.copy(softControls = listOf(GuiRect(0, 0, 640, 360)))
        assertEquals(arrange(pinned.copy(badgeVisible = false), plain).body(), arrange(pinned, everywhere).body())
        assertEquals(null, arrange(pinned, everywhere).badge)

        // They never decide the side, neither when opening nor while it is shown.
        listOf(listOf(buttons), listOf(search), listOf(GuiRect(0, 0, 230, 360)), listOf(GuiRect(410, 0, 640, 360))).forEach {
            val room = plain.copy(softControls = it)
            assertEquals(left, arrange(auto, room).frame?.side)
            listOf(left, right).forEach { side ->
                assertEquals(side, InventoryArrangement.of(room, 3, auto, keptSide = side).frame?.side)
            }
        }
    }

    @Test
    fun onlyListedInventoriesOfOtherModsGetTheCalculator() {
        assertEquals(
            ReplacementInventory.INVENTORIO,
            ReplacementInventory.ofScreen("de.rubixdev.inventorio.client.ui.InventorioScreen")
        )
        assertEquals(
            ReplacementInventory.ACCESSORIES,
            ReplacementInventory.ofScreen("io.wispforest.accessories.client.gui.AccessoriesScreen")
        )
        listOf(
            "io.wispforest.accessories.client.gui.AccessoriesExperimentalScreen",
            "net.minecraft.client.gui.screens.inventory.ContainerScreen",
            "net.minecraft.client.gui.screens.inventory.FurnaceScreen",
            "net.minecraft.client.gui.screens.inventory.CraftingScreen",
            "net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackScreen"
        ).forEach { assertEquals(null, ReplacementInventory.ofScreen(it), it) }
    }

    @Test
    fun theRecipeBookOfAWiderInventoryIsFoundWhereItStands() {
        // A 198 wide inventory at 640x360 with its book 100 to the left of the middle.
        val container = GuiRect(295, 97, 493, 263)
        val book = SidecarSpace.recipeBook(640, 360, container, offset = 100)
        assertEquals(GuiRect(146, 97, 293, 263), book.first())
        assertEquals(114, SidecarSpace(640, 360, container, book).occupied.left)
        // On a narrow screen the book covers the inventory and takes no room beside it.
        assertEquals(emptyList(), SidecarSpace.recipeBook(360, 240, GuiRect(81, 37, 279, 203), offset = 0))
        assertEquals(emptyList(), SidecarSpace.recipeBook(360, 240, GuiRect(177, 37, 353, 203), offset = 0))
    }

    @Test
    fun onlyVisibleControlsBesideTheInventoryAreKeptClear() {
        val container = GuiRect(232, 97, 408, 263)
        fun widget(area: GuiRect, visible: Boolean = true, vararg children: ScreenWidgetArea) =
            ScreenWidgetArea(Any(), area, visible, children.toList())
        fun areas(vararg widgets: ScreenWidgetArea) =
            ModControls.outside(widgets.toList(), container, 640, 360).values.flatten()
        val beside = GuiRect(410, 101, 419, 110)
        val corner = GuiRect(10, 10, 20, 20)

        assertEquals(listOf(beside, corner), areas(widget(beside), widget(corner)))
        // Above the container and partly over its edge.
        assertEquals(listOf(GuiRect(380, 69, 408, 97), GuiRect(400, 120, 420, 140)),
            areas(widget(GuiRect(380, 69, 408, 97)), widget(GuiRect(400, 120, 420, 140))))
        // Inside the container, hidden, empty, inside out or off the screen: nothing to keep clear.
        assertEquals(emptyList(), areas(
            widget(GuiRect(336, 157, 356, 177)), widget(container), widget(beside, visible = false),
            widget(GuiRect(100, 100, 100, 120)), widget(GuiRect(100, 100, 80, 120)),
            widget(GuiRect(-30, 10, 0, 30)), widget(GuiRect(640, 0, 700, 20))
        ))
        assertEquals(listOf(GuiRect(0, 10, 12, 30)), areas(widget(GuiRect(-8, 10, 12, 30))))
        // One that is visible but in nobody's way is told apart from a hidden one, which may come back.
        val inside = widget(GuiRect(336, 157, 356, 177))
        assertEquals(mapOf(inside.key to emptyList()), ModControls.outside(listOf(inside, widget(beside, visible = false)), container, 640, 360))
        // Something over the whole container or screen only groups the real controls, however deep they are.
        val group = widget(GuiRect(0, 0, 640, 360), true, widget(GuiRect(200, 80, 440, 280), true, widget(beside), widget(corner, false)))
        assertEquals(listOf(beside), areas(group))
        assertEquals(emptyList(), areas(widget(GuiRect(0, 0, 640, 360), false, widget(beside))))
        assertEquals(listOf(corner), areas(widget(GuiRect(0, 0, 0, 0), true, widget(corner))))
        // A panel counts as a whole; only what sticks out of it is another area.
        val panel = GuiRect(180, 97, 230, 200)
        assertEquals(listOf(panel, GuiRect(170, 100, 180, 110)),
            areas(widget(panel, true, widget(GuiRect(190, 100, 200, 110)), widget(GuiRect(170, 100, 180, 110)))))
    }

    @Test
    fun aControlThatWasShownKeepsItsPlaceUntilTheCalculatorIsOpenedAgain() {
        val container = GuiRect(232, 97, 408, 263)
        val shown = ShownControls()
        val fixed = "fixed"
        val hover = "hover"
        val other = "other"
        val button = GuiRect(10, 10, 20, 20)
        val slots = GuiRect(219, 100, 232, 123)
        fun frame(vararg now: Pair<Any, List<GuiRect>>, at: GuiRect = container): List<GuiRect> {
            shown.update(at, linkedMapOf(*now))
            return shown.areas
        }

        assertEquals(listOf(button), frame(fixed to listOf(button)))
        assertEquals(listOf(button, slots), frame(fixed to listOf(button), hover to listOf(slots)))
        frame(fixed to listOf(button), hover to listOf(slots))
        // The pointer leaves and comes back: hidden or removed, nothing moves.
        assertEquals(listOf(button, slots), frame(fixed to listOf(button)))
        assertEquals(listOf(button, slots), frame(fixed to listOf(button)))
        assertEquals(listOf(button, slots), frame(fixed to listOf(button), hover to listOf(slots)))
        // Something that moves leaves no trail.
        val moved = GuiRect(30, 10, 40, 20)
        assertEquals(listOf(moved, slots), frame(fixed to listOf(moved)))
        frame(fixed to listOf(moved))
        assertEquals(listOf(moved, slots), frame(other to emptyList()))
        // Placed in the screen corner until its mod moves it into the inventory, where it needs no space.
        shown.forget()
        repeat(3) { frame(other to listOf(button)) }
        assertEquals(emptyList(), frame(other to emptyList()))
        assertEquals(emptyList(), frame())
        // Set up on the first frame and hidden at once: it was never really there.
        shown.forget()
        assertEquals(emptyList(), shown.areas)
        frame(hover to listOf(slots))
        assertEquals(emptyList(), frame())
        // An inventory that moves, as for its recipe book, takes its controls along.
        repeat(2) { frame(hover to listOf(slots)) }
        assertEquals(emptyList(), frame(at = GuiRect(309, 97, 485, 263)))
    }

    @Test
    fun calculatorAndBadgeKeepClearOfOtherModsControls() {
        val auto = CalculatorUiPreferences()
        val left = CalculatorDock.LEFT
        val right = CalculatorDock.RIGHT
        val plain = SidecarSpace(640, 360, GuiRect(232, 97, 408, 263))
        fun arrange(preferences: CalculatorUiPreferences, vararg controls: GuiRect, kept: CalculatorDock? = null, viewer: CalculatorDock? = null) =
            InventoryArrangement.of(plain.copy(controls = controls.toList(), viewerListSide = viewer), 3, preferences, kept)
        fun InventoryArrangement.body() = checkNotNull(frame).visibleAreas().first()

        // Two small buttons in the screen corner take nothing from the calculator beside the inventory.
        val corner = arrayOf(GuiRect(10, 10, 20, 20), GuiRect(10, 25, 20, 35))
        assertEquals(arrange(auto), arrange(auto, *corner))
        assertEquals(GuiRect(10, 37, 30, 57), arrange(auto.copy(badgeCorner = CalculatorBadgeCorner.TOP_LEFT), *corner).badge)
        assertEquals(left, arrange(auto, *corner, viewer = right).frame?.side)
        // At the screen edge it stops beside them, still at full size.
        val edge = arrange(auto.copy(badgeVisible = false, sidecarDistance = 1.0), *corner)
        assertEquals(GuiRect(18, 14, 178, 346), arrange(auto.copy(badgeVisible = false, sidecarDistance = 1.0)).body())
        assertTrue(edge.frame!!.visibleAreas().none { area -> corner.any(area::overlaps) })
        assertEquals(3, edge.frame?.pixelScale)

        // A button right beside the inventory: just past it, without going to the other side.
        val button = GuiRect(410, 101, 419, 110)
        assertEquals(GuiRect(421, 14, 581, 346), arrange(auto.copy(dock = right), button).body())
        assertEquals(left, arrange(auto, button).frame?.side)
        // Several on one side.
        val several = arrange(auto.copy(dock = right), button, GuiRect(600, 60, 620, 80), GuiRect(425, 340, 445, 360))
        assertEquals(right to 3, several.frame?.side to several.frame?.pixelScale)
        assertEquals(GuiRect(421, 6, 581, 338), several.body())

        // One that only the open toolbar would cover: up by what the toolbar needs, not to the screen's edge.
        assertEquals(GuiRect(64, 14, 224, 346), arrange(auto).body())
        assertEquals(GuiRect(64, 6, 224, 338), arrange(auto, GuiRect(40, 118, 62, 130)).body())
        assertEquals(arrange(auto.copy(toolbarCollapsed = true)), arrange(auto.copy(toolbarCollapsed = true), GuiRect(40, 118, 62, 130)))

        // A column of slots at the inventory: more space on the other side, unless a viewer's list is there.
        val column = GuiRect(210, 97, 230, 200)
        assertEquals(right, arrange(auto, column).frame?.side)
        assertEquals(GuiRect(48, 14, 208, 346), arrange(auto, column, viewer = right).body())
        assertEquals(GuiRect(48, 14, 208, 346), arrange(auto, column, kept = left).body())
        // A wide panel: smaller beside it when the calculator belongs there, else the other side.
        val panel = GuiRect(150, 97, 230, 263)
        assertEquals(right to 3, arrange(auto, panel).frame?.let { it.side to it.pixelScale })
        val pinned = arrange(auto.copy(dock = left), panel)
        assertEquals(left to 2, pinned.frame?.let { it.side to it.pixelScale })
        assertTrue(pinned.frame!!.visibleAreas().none(panel::overlaps))
        assertEquals(null, pinned.badge?.takeIf { badge -> pinned.frame!!.visibleAreas().any(badge::overlaps) || badge.overlaps(panel) })

        // No usable room on a side: the other one, and back; none at all: the calculator's own screen.
        val leftSide = GuiRect(0, 0, 230, 360)
        val rightSide = GuiRect(410, 0, 640, 360)
        listOf(auto to null, auto to left, auto.copy(dock = left) to null).forEach { (preferences, kept) ->
            val frame = arrange(preferences, leftSide, kept = kept).frame
            assertEquals(right to false, frame?.side to frame?.canSwapSide)
        }
        assertTrue(arrange(auto.copy(dock = left), leftSide).frame!!.dockFallbackActive)
        assertEquals(InventoryArrangement(null, null), arrange(auto, leftSide, rightSide))
        // Something that opens only for a moment shifts the calculator but never sends it away.
        val opening = plain.copy(softControls = listOf(GuiRect(370, 77, 420, 102)))
        assertEquals(GuiRect(422, 14, 582, 346), InventoryArrangement.of(opening, 3, auto.copy(dock = right)).body())
        assertEquals(left, InventoryArrangement.of(plain.copy(softControls = listOf(leftSide)), 3, auto, left).frame?.side)
    }

    @Test
    fun badgeNeverChoosesTheSideOfAMovedOrShownCalculator() {
        val left = CalculatorDock.LEFT
        val right = CalculatorDock.RIGHT
        val old = CalculatorUiPreferences(
            autoRule = CalculatorAutoRule.VERSION_1_0, sidecarDistance = 0.4, sidecarVertical = 0.1
        )
        // 1080p at GUI scale 4: version 1.0 shows it on the right, because its badge narrowed the left.
        val scaleFour = SidecarSpace(480, 270, GuiRect(152, 52, 328, 218))
        // 1366x768 at GUI scale 3: beside a badge there is no room at all.
        val narrow = SidecarSpace(456, 256, GuiRect(140, 45, 316, 211))
        listOf(scaleFour to 4, narrow to 3).forEach { (space, guiScale) ->
            CalculatorBadgeCorner.entries.forEach { corner ->
                listOf(false, true).forEach { shown ->
                    val preferences = old.copy(badgeCorner = corner)
                    val arrangement = InventoryArrangement.of(space, guiScale, preferences, calculatorShown = shown)
                    assertEquals(right, arrangement.frame?.side, "$corner in $space")
                }
            }
            // Without a badge 1.0 had equal room on both sides and used the left.
            assertEquals(left, InventoryArrangement.of(space, guiScale, old.copy(badgeVisible = false)).frame?.side)
        }

        // Showing the badge makes it look for another place; the calculator stays where it is or was pinned.
        val auto = CalculatorUiPreferences()
        CalculatorBadgeCorner.entries.forEach { corner ->
            listOf(left, right).forEach { side ->
                listOf(
                    InventoryArrangement.of(narrow, 3, auto.copy(badgeCorner = corner), keptSide = side),
                    InventoryArrangement.of(narrow, 3, auto.copy(badgeCorner = corner, dock = side))
                ).forEach { arrangement ->
                    val frame = checkNotNull(arrangement.frame)
                    assertEquals(side, frame.side, "$corner")
                    assertTrue(frame.canSwapSide, "$corner $side")
                    assertTrue(frame.visibleAreas().none(checkNotNull(arrangement.badge)::overlaps))
                }
            }
        }
    }

    /** One generated inventory: its room, what else blocks the badge, and the saved preferences. */
    private data class Layout(
        val space: SidecarSpace, val guiScale: Int, val preferences: CalculatorUiPreferences, val others: List<GuiRect>
    ) {
        fun arrange(
            kept: CalculatorDock? = null, shown: Boolean = true, preferences: CalculatorUiPreferences = this.preferences
        ) = InventoryArrangement.of(space, guiScale, preferences, kept, shown, others)

        /** Whether the smallest acceptable calculator with its controls fits on [side], worked out from texels. */
        fun hasRoom(side: CalculatorDock): Boolean {
            val normal = CalculatorPresentationLayout
                .dedicated(space.screenWidth, space.screenHeight, guiScale, preferences).pixelScale
            val needed = minOf(normal, 2)
            val occupied = space.obstacles + space.container
            val free = if (side == CalculatorDock.LEFT) {
                occupied.minOf(GuiRect::left) - 8 - 4
            } else {
                space.screenWidth - 4 - occupied.maxOf(GuiRect::right) - 8
            }
            return (free - 14) * guiScale >= 160 * needed && (space.screenHeight - 8) * guiScale >= 332 * needed
        }

        /** Whether the smallest calculator [shown] may shrink to would be clear of all controls anywhere on its side. */
        fun hasPlaceBesideControls(shown: CalculatorFrame): Boolean =
            isClearSomewhere(minOf(shown.pixelScale, 2), shown.controlsOnLeft, shown.travel.left..shown.travel.right, space.controls + space.softControls)

        /** Whether the smallest acceptable calculator would be clear of other mods' controls somewhere on [side]. */
        fun hasPlaceOn(side: CalculatorDock): Boolean {
            if (!hasRoom(side) || space.controls.isEmpty()) return hasRoom(side)
            val normal = CalculatorPresentationLayout
                .dedicated(space.screenWidth, space.screenHeight, guiScale, preferences).pixelScale
            val scale = minOf(normal, 2)
            val width = (160 * scale + guiScale - 1) / guiScale
            val occupied = space.obstacles + space.container
            val range = if (side == CalculatorDock.LEFT) {
                18..occupied.minOf(GuiRect::left) - 8 - width
            } else {
                occupied.maxOf(GuiRect::right) + 8..space.screenWidth - 18 - width
            }
            return isClearSomewhere(scale, side == CalculatorDock.LEFT, range, space.controls)
        }

        private fun isClearSomewhere(scale: Int, controlsOnLeft: Boolean, range: IntRange, controls: List<GuiRect>): Boolean {
            val (width, height) = (160 * scale + guiScale - 1) / guiScale to (332 * scale + guiScale - 1) / guiScale
            val stripLength = (if (preferences.toolbarCollapsed) 1 else 8) * 14 - 2
            return range.any { x ->
                (0..space.screenHeight - height).any { y ->
                    val strip = if (controlsOnLeft) x - 14 else x + width + 2
                    // The toolbar starts beside the calculator's top, but below the toast slot.
                    val top = if (strip + 12 > space.screenWidth - 160) maxOf(y, 34) else y
                    listOf(GuiRect(x, y, x + width, y + height), GuiRect(strip, top, strip + 12, top + stripLength)).all { area ->
                        // With clearance for rounding, and no toolbar that has to be pushed back onto the screen.
                        val roomy = GuiRect(area.left - 2, area.top - 2, area.right + 2, area.bottom + 2)
                        area.bottom <= space.screenHeight - (if (area.left == strip) 4 else 0) &&
                            area.top >= (if (area.left == strip) 4 else 0) && controls.none(roomy::overlaps)
                    }
                }
            }
        }

        /** Whether a badge would be free with a little clearance anywhere along the two screen edges. */
        fun hasBadgePlace(calculator: List<GuiRect>): Boolean {
            val (width, height) = space.screenWidth to space.screenHeight
            val blocked = space.obstacles + space.container + space.controls + space.softControls + others + calculator +
                GuiRect(width - 160, 0, width, 32)
            val tops = (10..height / 2 - 20) + ((height + 1) / 2..height - 30)
            return listOf(10, width - 30).any { x ->
                tops.any { y -> blocked.none(GuiRect(x, y - 2, x + 20, y + 22)::overlaps) }
            }
        }
    }

    private fun java.util.Random.layout(): Layout {
        fun chance(percent: Int) = nextInt(100) < percent
        fun <T> pick(values: List<T>): T = values[nextInt(values.size)]
        val (pixelWidth, pixelHeight) = pick(
            listOf(1280 to 720, 1366 to 768, 1600 to 900, 1920 to 1080, 2560 to 1440, 3840 to 2160, 1024 to 768) +
                (640 + nextInt(2000) to 480 + nextInt(1200))
        )
        // Vanilla never scales a window to fewer than 320x240 units.
        val guiScale = 1 + nextInt(minOf(6, pixelWidth / 320, pixelHeight / 240))
        val width = (pixelWidth + guiScale - 1) / guiScale
        val height = (pixelHeight + guiScale - 1) / guiScale
        fun rect(maxWidth: Int, maxHeight: Int): GuiRect {
            val left = nextInt(width)
            val top = nextInt(height)
            return GuiRect(left, top, minOf(width, left + 1 + nextInt(maxWidth)), minOf(height, top + 1 + nextInt(maxHeight)))
        }
        val (containerWidth, containerHeight) = pick(listOf(176 to 166, 195 to 136, 176 to 222, 248 to 166, 300 to 230))
        val book = containerWidth == 176 && width >= 379 && chance(25)
        val containerLeft =
            if (book) 177 + (width - containerWidth - 200) / 2 else (width - containerWidth) / 2 + pick(listOf(0, 0, 0, -30, 41))
        val containerTop = (height - containerHeight) / 2
        val container = GuiRect(containerLeft, containerTop, containerLeft + containerWidth, containerTop + containerHeight)
        val beside = (if (book) SidecarSpace.recipeBook(width, height, container) else emptyList()) +
            listOfNotNull(if (chance(25)) SidecarSpace.statusEffects(width, container) else null) +
            List(if (chance(20)) 1 + nextInt(2) else 0) { rect(80, 80) }
        // Viewer lists along a whole edge, bars along the bottom, and buttons in the corners or anywhere.
        val others = listOfNotNull(
            if (chance(25)) GuiRect(0, nextInt(60), 20 + nextInt(90), height - nextInt(60)) else null,
            if (chance(25)) GuiRect(width - 20 - nextInt(90), nextInt(60), width, height - nextInt(60)) else null,
            if (chance(15)) GuiRect(0, height - 24, width, height) else null
        ) + List(nextInt(5)) { rect(40, 40) }
        // Buttons and search rows of a viewer, mostly along the bottom.
        val softControls = listOfNotNull(
            if (chance(20)) GuiRect(2 + nextInt(6), height - 26, 44 + nextInt(6), height - 4) else null,
            if (chance(20)) GuiRect(container.right + 6, height - 26, width - 6, height - 6) else null,
            if (chance(10)) GuiRect(6, height - 30 - nextInt(90), container.left - 6, height - 6) else null,
            if (chance(10)) GuiRect(10, 10, 30, 30) else null,
            if (chance(10)) rect(120, 160) else null
        )
        // Other mods' controls: small buttons anywhere, right beside the inventory or in a corner, and columns of slots.
        val controls = if (chance(60)) emptyList() else listOfNotNull(
            if (chance(30)) container.top.plus(nextInt(40)).let { GuiRect(container.right + 2, it, container.right + 11, it + 9) } else null,
            if (chance(30)) GuiRect(container.left - 2 - 18 * (1 + nextInt(6)), container.top, container.left - 2, container.bottom - nextInt(60)) else null,
            if (chance(30)) GuiRect(10, 10, 20, 35) else null,
            if (chance(10)) GuiRect(width - 30 - nextInt(200), 0, width, height) else null,
            if (chance(10)) GuiRect(0, 0, 30 + nextInt(200), height) else null
        ).filter { it.left < it.right && it.left >= 0 && it.right <= width } + List(nextInt(4)) { rect(30, 30) }
        return Layout(
            SidecarSpace(
                width, height, container, beside,
                viewerListSide = pick(listOf(null, null, CalculatorDock.LEFT, CalculatorDock.RIGHT)),
                controls = controls,
                softControls = softControls
            ),
            guiScale,
            CalculatorUiPreferences(
                dock = pick(listOf(CalculatorDock.AUTO, CalculatorDock.AUTO, CalculatorDock.LEFT, CalculatorDock.RIGHT)),
                pixelScale = pick(listOf(null, null, 1, 2, 3, 4)),
                sidecarDistance = pick(listOf(0.0, 1.0, nextDouble())),
                sidecarVertical = pick(listOf(0.0, 0.5, 1.0, nextDouble())),
                badgeVisible = chance(85),
                toolbarCollapsed = chance(30),
                autoRule = pick(CalculatorAutoRule.entries),
                badgeCorner = pick(CalculatorBadgeCorner.entries)
            ),
            others
        )
    }

    @Test
    fun placementHoldsItsRulesOverManyGeneratedInventories() {
        val random = java.util.Random(84)
        val reached = sortedMapOf<String, Int>()
        fun reached(state: String, really: Boolean) = reached.merge(state, if (really) 1 else 0, Int::plus)
        // What a player sees: AUTO's remembered side is not part of it.
        fun InventoryArrangement.seen() = frame?.copy(homeSide = null) to badge

        repeat(40_000) { number ->
            val layout = random.layout()
            val (space, _, preferences, others) = layout
            val kept = listOf(null, CalculatorDock.LEFT, CalculatorDock.RIGHT)[random.nextInt(3)]
            val shown = random.nextInt(4) > 0
            fun where() = "layout $number, kept $kept, shown $shown: $layout"
            val arrangement = layout.arrange(kept, shown)
            assertEquals(arrangement, layout.arrange(kept, shown), where())
            val frame = arrangement.frame
            val areas = frame?.visibleAreas().orEmpty()
            val screen = GuiRect(0, 0, space.screenWidth, space.screenHeight)
            fun GuiRect.isOnScreen() =
                left >= screen.left && top >= screen.top && right <= screen.right && bottom <= screen.bottom

            // The badge: on screen, over nothing, in its corner if that is free, hidden only without any place.
            val inTheWay = space.obstacles + space.container
            val controls = space.controls + space.softControls
            val calculator = if (shown) areas else emptyList()
            val badge = arrangement.badge
            if (badge != null) {
                assertTrue(preferences.badgeVisible && badge.isOnScreen(), where())
                val toast = CalculatorPresentationLayout.toastZone(space.screenWidth)
                assertTrue((inTheWay + controls + others + calculator + toast).none(badge::overlaps), "$badge in ${where()}")
            } else if (preferences.badgeVisible) {
                assertFalse(layout.hasBadgePlace(calculator), where())
            }

            // The calculator with its toolbar: complete, on screen, beside the inventory.
            areas.forEach { area ->
                assertTrue(area.isOnScreen(), "$area in ${where()}")
                assertTrue((inTheWay + space.controls).none(area::overlaps), "$area in ${where()}")
            }
            val both = listOf(CalculatorDock.LEFT, CalculatorDock.RIGHT)
            // Beside other mods' controls the search keeps a little clearance: a side it finds must be used, and
            // without room beside the inventory there is none.
            val sides = both.filter(layout::hasPlaceOn)
            if (space.controls.isEmpty() || frame == null) assertEquals(sides.isNotEmpty(), frame != null, where())
            if (frame != null) assertTrue(layout.hasRoom(checkNotNull(frame.side)), where())
            reached("no place beside other mods' controls", frame == null && both.any(layout::hasRoom))
            val home = if (preferences.dock == CalculatorDock.AUTO) kept else preferences.dock
            reached("badge hidden", badge == null && preferences.badgeVisible)
            reached("badge moved along its edge", badge != null && badge.left == (if (preferences.badgeCorner.onLeft) 10 else space.screenWidth - 30) &&
                badge.top != (if (preferences.badgeCorner.atTop) 10 else space.screenHeight - 30))
            reached("badge in another corner", badge != null && (badge.left == 10) != preferences.badgeCorner.onLeft)
            reached("badge gives way", shown && badge != layout.arrange(kept, false).badge)
            if (frame == null) return@repeat
            if (home != null && (home in sides || space.controls.isEmpty())) {
                assertEquals(if (home in sides) home else sides.single(), frame.side, where())
            }
            reached("sent away by other mods' controls", home != null && layout.hasRoom(home) && frame.side != home)
            val plain = layout.copy(space = space.copy(controls = emptyList())).arrange(kept, shown)
            val without = checkNotNull(plain.frame)
            reached("beside other mods' controls", space.controls.any { control -> without.visibleAreas().any(control::overlaps) } && frame.side == without.side)
            if (frame.side == without.side && badge == plain.badge) assertTrue(frame.maxPixelScale <= without.maxPixelScale, where())

            // Soft controls: never the reason to leave a side, covered only if nothing else is possible.
            val uncontrolled = layout.copy(space = space.copy(softControls = emptyList())).arrange(kept, shown)
            val free = checkNotNull(uncontrolled.frame)
            if (space.softControls.isEmpty()) assertEquals(free, frame, where())
            // On opening, a badge they push to the other edge has the same say in a tie as one placed there.
            val sameBadgeEdge = badge?.left == uncontrolled.badge?.left
            if (home != null || sameBadgeEdge) assertEquals(free.side, frame.side, where())
            if (sameBadgeEdge) assertTrue(frame.pixelScale <= free.pixelScale, where())
            val covered = space.softControls.any { control -> areas.any(control::overlaps) }
            val coveredBefore = space.softControls.any { control -> free.visibleAreas().any(control::overlaps) }
            reached("steps aside for a control", coveredBefore && !covered)
            reached("smaller for a control", frame.pixelScale < free.pixelScale)
            reached("a control stays covered", covered)
            if (covered) assertFalse(layout.hasPlaceBesideControls(frame), where())
            if (space.controls.isEmpty() || both.first { it != frame.side } in sides) {
                assertEquals(sides.size == 2 || frame.side !in sides, frame.canSwapSide, where())
            }
            reached("away from its side", frame.dockFallbackActive)
            reached("1.0 rule on the right", frame.side == CalculatorDock.RIGHT && kept == null &&
                preferences.dock == CalculatorDock.AUTO && preferences.autoRule == CalculatorAutoRule.VERSION_1_0)

            // Opening, settling AUTO's side and asking again never moves anything.
            val memory = SidecarAutoSide()
            val opened = layout.arrange(null, shown = false)
            val first = layout.arrange(memory.side)
            assertEquals(opened.frame, first.frame, where())
            repeat(3) {
                memory.settle(layout.arrange(memory.side).frame)
                assertEquals(first.seen(), layout.arrange(memory.side).seen(), where())
            }
            // Neither do the badge's own settings, for the shown calculator or for one moved in 1.0.
            val openedFrame = checkNotNull(first.frame)
            val movedIn10 = preferences.dock == CalculatorDock.AUTO && preferences.autoRule == CalculatorAutoRule.VERSION_1_0
            CalculatorBadgeCorner.entries.forEach { corner ->
                val other = preferences.copy(badgeCorner = corner)
                assertEquals(openedFrame.side, layout.arrange(memory.side, preferences = other).frame?.side, where())
                if (movedIn10) assertEquals(openedFrame.side, layout.arrange(preferences = other).frame?.side, where())
            }
            val toggled = preferences.copy(badgeVisible = !preferences.badgeVisible)
            assertEquals(openedFrame.side, layout.arrange(memory.side, preferences = toggled).frame?.side, where())
            listOf(-1, 1).forEach { step ->
                // A size that fits on its own side again brings a calculator back that was away from it.
                val resized = openedFrame.resized(preferences, step)
                val back = openedFrame.dockFallbackActive && layout.copy(preferences = resized).hasRoom(preferences.dock)
                if (space.controls.isEmpty() || !openedFrame.dockFallbackActive) assertEquals(
                    if (back) preferences.dock else openedFrame.side,
                    layout.arrange(memory.side, preferences = resized).frame?.side,
                    where()
                )
            }

            // A drag ends where it was released, now and when the inventory is opened again. Controls of other
            // mods may keep it from there, so that part is checked without them.
            assertEquals(preferences, openedFrame.dragged(preferences, openedFrame.x, openedFrame.y), where())
            val x = openedFrame.x + random.nextInt(81) - 40
            val y = openedFrame.y + random.nextInt(81) - 40
            val dragged = openedFrame.dragged(preferences, x, y)
            val travel = openedFrame.travel
            if (controls.isEmpty()) listOf(memory.side, null).forEach { side ->
                val released = checkNotNull(layout.arrange(side, preferences = dragged).frame)
                assertEquals(
                    Triple(openedFrame.side, x.coerceIn(travel.left, travel.right), y.coerceIn(travel.top, travel.bottom)),
                    Triple(released.side, released.x, released.y),
                    "dragged to $x,$y in ${where()}"
                )
            }
            if (openedFrame.canSwapSide) {
                val swapped = checkNotNull(layout.arrange(memory.side, preferences = openedFrame.swapped(preferences)).frame)
                assertTrue(swapped.side != openedFrame.side && !swapped.dockFallbackActive, where())
            }
        }
        // The generated inventories reach every rare state often enough to mean something.
        reached.forEach { (state, count) -> assertTrue(count >= 200, "$state only $count times") }
    }

    @Test
    fun draggingAndResizingClampWithoutLosingPreferredPlacement() {
        val defaults = CalculatorUiPreferences()
        val frame = CalculatorPresentationLayout.dedicated(baseline.width, baseline.height, 3, defaults)
        val farAway = frame.dragged(defaults, 5_000, -5_000)
        assertEquals(1.0, farAway.screenHorizontal)
        assertEquals(0.0, farAway.screenVertical)
        val clamped = CalculatorPresentationLayout.dedicated(baseline.width, baseline.height, 3, farAway)
        assertEquals(clamped.travel.right, clamped.x)
        assertTrue(clamped.bounds().right <= baseline.width)
        // Dragged to the top-right corner, the control strip moves below the toast slot.
        assertCompleteAndReachable(clamped, baseline)
        assertTrue(clamped.controlsTop > clamped.y)
        assertCompleteAndReachable(CalculatorPresentationLayout.dedicated(small.width, small.height, 3, farAway), small)
        assertEquals(frame.y, frame.controlsTop)

        // A temporarily smaller window clamps the effective size/position but keeps the preference.
        val larger = frame.resized(defaults, 1)
        assertEquals(3, larger.pixelScale)
        val preferred = farAway.copy(pixelScale = 3)
        val shrunk = CalculatorPresentationLayout.dedicated(small.width, small.height, 3, preferred)
        assertEquals(2, shrunk.pixelScale)
        assertCompleteAndReachable(shrunk, small)
        assertEquals(clamped, CalculatorPresentationLayout.dedicated(baseline.width, baseline.height, 3, preferred))
        assertEquals(1, shrunk.resized(preferred, -5).pixelScale)

        // Sidecar drags stay on their side; distance is measured from the inventory edge.
        val (inventoryLeft, inventoryRight) = centeredInventory(baseline)
        val sidecar = checkNotNull(
            sidecarBeside(640, 360, 3, inventoryLeft, inventoryRight, defaults, 34)
        )
        val dragged = sidecar.dragged(defaults, inventoryRight + 100, 0)
        assertEquals(0.0, dragged.sidecarDistance)
        assertEquals(0.0, dragged.sidecarVertical)
        val toEdge = sidecar.dragged(defaults, 0, 400)
        assertEquals(1.0, toEdge.sidecarDistance)
        val moved = checkNotNull(
            sidecarBeside(640, 360, 3, inventoryLeft, inventoryRight, toEdge, 34)
        )
        assertTrue(moved.bounds().left >= 34 && moved.bounds().bottom <= 360)
    }

    @Test
    fun keyboardAdapterTranslatesCharactersNumpadShortcutsAndPreservesSystemKeys() {
        val adapter = CalculatorKeyboardAdapter()
        val normal = ModifierLayer.NORMAL
        val none = KeyboardModifiers()

        // Shifted punctuation on top row: Shift + keyPressed(9) + charTyped('(') emits only '('.
        assertFalse(adapter.onKeyPress(340, true, KeyboardModifiers(shift = true), null, null, normal).consumed)
        val nineDown = adapter.onKeyPress(57, false, KeyboardModifiers(shift = true), null, null, normal)
        assertTrue(nineDown.consumed)
        assertEquals(null, nineDown.action)
        val openParen = adapter.onCharTyped('(', KeyboardModifiers(shift = true), normal)
        assertEquals(CalculatorKeyboardAction.PressKey(CalculatorKey.OPEN_PARENTHESIS), openParen.action)
        adapter.onKeyRelease(57)
        adapter.onKeyRelease(340)

        // Numpad press emits immediately and suppresses its paired charTyped (no double entry).
        val kp7 = adapter.onKeyPress(327, false, none, null, KeyboardSpecialKey.KP_7, normal)
        assertEquals(CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_7), kp7.action)
        val pairedChar = adapter.onCharTyped('7', none, normal)
        assertTrue(pairedChar.consumed)
        assertEquals(null, pairedChar.action)
        adapter.onKeyRelease(327)

        // Numpad with NumLock off (no charTyped) followed by top-row '7' does not suppress the next key.
        assertEquals(
            CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_7),
            adapter.onKeyPress(327, false, none, null, KeyboardSpecialKey.KP_7, normal).action
        )
        adapter.onKeyRelease(327)
        adapter.onKeyPress(55, false, none, null, null, normal)
        assertEquals(
            CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_7),
            adapter.onCharTyped('7', none, normal).action
        )
        adapter.onKeyRelease(55)

        // Direct character translations: operators, negate, braces, X, and Alpha A-Z.
        assertEquals(
            CalculatorKeyboardAction.PressKey(CalculatorKey.NEGATIVE),
            CalculatorKeyboardAdapter.translateCharacter('_', normal)
        )
        assertEquals(
            CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenListLiteral),
            CalculatorKeyboardAdapter.translateCharacter('{', normal)
        )
        assertEquals(
            null,
            CalculatorKeyboardAdapter.translateCharacter('{', ModifierLayer.SECOND)
        )
        assertEquals(
            CalculatorKeyboardAction.PressKey(CalculatorKey.VARIABLE),
            CalculatorKeyboardAdapter.translateCharacter('x', normal)
        )
        assertEquals(null, CalculatorKeyboardAdapter.translateCharacter('a', normal))
        // Under Alpha/A-LOCK, every letter A-Z maps to its physical Alpha key (X -> STORE, not VARIABLE).
        ('A'..'Z').forEach { letter ->
            val action = assertIs<CalculatorKeyboardAction.PressKey>(
                CalculatorKeyboardAdapter.translateCharacter(letter.lowercaseChar(), ModifierLayer.ALPHA)
            )
            assertEquals(
                CalculatorCommand.InsertVariable(CalculatorVariable.fromSymbol(letter)!!),
                CalculatorKeyBindings.resolve(action.key, ModifierLayer.ALPHA),
                "Alpha $letter"
            )
        }

        // Backspace is its own command, distinct from forward Delete.
        assertEquals(
            CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.Backspace),
            CalculatorKeyboardAdapter.actionForSpecialKey(KeyboardSpecialKey.BACKSPACE)
        )
        assertEquals(
            CalculatorKeyboardAction.PressKey(CalculatorKey.DELETE),
            CalculatorKeyboardAdapter.actionForSpecialKey(KeyboardSpecialKey.DELETE)
        )

        // System/OS modifiers and unbound F-keys (F2 screenshot, F3 debug, F11 fullscreen) pass through.
        assertFalse(
            adapter.onKeyPress(67, false, KeyboardModifiers(control = true), null, null, normal).consumed
        )
        assertFalse(
            adapter.onCharTyped('c', KeyboardModifiers(control = true), normal).consumed
        )
        assertFalse(
            adapter.onKeyPress(291, false, none, null, null, normal, isSystemPassThroughKey = true).consumed
        )

        // Rebound printable shortcut suppresses its paired charTyped; outer suppressNextChar suppresses N/K.
        val yView = adapter.onKeyPress(89, false, none, CalculatorShortcut.VIEW_Y_EQUALS, null, normal)
        assertEquals(
            CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenView(CalculatorView.Y_EQUALS)),
            yView.action
        )
        assertEquals(null, adapter.onCharTyped('y', none, normal).action)
        adapter.onKeyRelease(89)

        adapter.suppressNextChar()
        assertEquals(null, adapter.onCharTyped('n', none, ModifierLayer.ALPHA).action)
    }

    @Test
    fun keyboardAdapterAllowsNavigationAndDeletionRepeatAndSuppressesSubmitAndModifierRepeats() {
        val adapter = CalculatorKeyboardAdapter()
        val none = KeyboardModifiers()
        val normal = ModifierLayer.NORMAL

        // Backspace and arrows repeat while held.
        listOf(
            259 to KeyboardSpecialKey.BACKSPACE,
            263 to KeyboardSpecialKey.LEFT,
            262 to KeyboardSpecialKey.RIGHT,
            265 to KeyboardSpecialKey.UP,
            264 to KeyboardSpecialKey.DOWN
        ).forEach { (keyId, special) ->
            assertTrue(adapter.onKeyPress(keyId, false, none, null, special, normal).action != null)
            assertTrue(adapter.onKeyPress(keyId, false, none, null, special, normal).action != null, "repeat $special")
            adapter.onKeyRelease(keyId)
        }

        // Normal forward Delete repeats, but 2nd+Delete (INS toggle) does not repeat into forward deletes.
        assertEquals(
            CalculatorKeyboardAction.PressKey(CalculatorKey.DELETE),
            adapter.onKeyPress(261, false, none, null, KeyboardSpecialKey.DELETE, normal).action
        )
        assertEquals(
            CalculatorKeyboardAction.PressKey(CalculatorKey.DELETE),
            adapter.onKeyPress(261, false, none, null, KeyboardSpecialKey.DELETE, normal).action
        )
        adapter.onKeyRelease(261)

        assertEquals(
            CalculatorKeyboardAction.PressKey(CalculatorKey.DELETE),
            adapter.onKeyPress(261, false, none, null, KeyboardSpecialKey.DELETE, ModifierLayer.SECOND).action
        )
        assertEquals(
            null,
            adapter.onKeyPress(261, false, none, null, KeyboardSpecialKey.DELETE, normal).action
        )
        adapter.onKeyRelease(261)

        // Enter, KP_Enter, 2nd/Alpha toggles, shortcuts, and held printable chars suppress repeat.
        assertTrue(adapter.onKeyPress(257, false, none, null, KeyboardSpecialKey.ENTER, normal).action != null)
        assertEquals(null, adapter.onKeyPress(257, false, none, null, KeyboardSpecialKey.ENTER, normal).action)
        adapter.onKeyRelease(257)

        assertTrue(adapter.onKeyPress(295, false, none, CalculatorShortcut.SECOND, null, normal).action != null)
        assertEquals(null, adapter.onKeyPress(295, false, none, CalculatorShortcut.SECOND, null, ModifierLayer.SECOND).action)
        adapter.onKeyRelease(295)

        adapter.onKeyPress(53, false, none, null, null, normal)
        assertEquals(CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_5), adapter.onCharTyped('5', none, normal).action)
        adapter.onKeyPress(53, false, none, null, null, normal) // OS repeat
        assertEquals(null, adapter.onCharTyped('5', none, normal).action)
        // Reset on blur/focus loss clears held keys cleanly.
        adapter.reset()
        adapter.onKeyPress(53, false, none, null, null, normal)
        assertEquals(CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_5), adapter.onCharTyped('5', none, normal).action)
    }

    @Test
    fun keyboardModifiersAndTransientOverlayDismissalMatchPhysicalRules() {
        val controller = CalculatorController()
        CalculatorDisplayMemory.clearCurrent()
        // Keyboard 2nd + 7 is a shifted placeholder: consumes 2nd without inserting 7.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        assertIs<DispatchResult.Placeholder>(controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_7)))
        assertEquals(ModifierLayer.NORMAL, controller.state.modifier)
        assertEquals("", CalculatorDisplayMemory.current())

        // 2nd + Alpha enables A-LOCK; letters and Backspace preserve A-LOCK.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        assertTrue(controller.state.alphaLocked)
        listOf('a', 'b').forEach { ch ->
            val action = assertIs<CalculatorKeyboardAction.PressKey>(
                CalculatorKeyboardAdapter.translateCharacter(ch, controller.effectiveModifierLayer())
            )
            controller.dispatch(CalculatorInputEvent(action.key))
        }
        assertEquals("AB", CalculatorDisplayMemory.current())
        controller.dispatchCommand(CalculatorCommand.Backspace)
        assertEquals("A", CalculatorDisplayMemory.current())
        assertTrue(controller.state.alphaLocked)

        // Dismissing F-menu and compact menu overlays preserves live Home entry without committing/discarding.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA)) // cancel A-LOCK
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.Y_EQUALS)) // F1 FRAC overlay
        assertTrue(controller.state.functionMenu != null)
        assertTrue(controller.dismissTransientOverlay())
        assertEquals(null, controller.state.functionMenu)
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals("A", CalculatorDisplayMemory.current())

        controller.dispatch(CalculatorInputEvent(CalculatorKey.MATH))
        assertEquals(CalculatorView.COMPACT_MENU, controller.state.view)
        assertTrue(controller.dismissTransientOverlay())
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals("A", CalculatorDisplayMemory.current())
        assertFalse(controller.dismissTransientOverlay())

        // Direct Quit shortcut closes F-menu without discarding Home entry, then switches other views to Home.
        controller.dispatch(CalculatorInputEvent(CalculatorKey.MODE))
        controller.dispatchCommand(CalculatorCommand.QuitToHome)
        assertEquals(CalculatorView.HOME, controller.state.view)
        assertEquals("A", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
    }

    @Test
    fun focusedAlphaAndALockLetterEntryTakesPrecedenceOverPrintablePresentationBindings() {
        val adapter = CalculatorKeyboardAdapter()
        val none = KeyboardModifiers()

        // Focused Alpha / A-LOCK yields colliding letter keys (E/H/N/K or rebound letter G) to Alpha entry.
        listOf(69, 72, 78, 75, 71).forEach { letterKey ->
            assertTrue(
                adapter.shouldYieldPresentationKey(letterKey, true, ModifierLayer.ALPHA, none, isAlphabeticKey = true),
                "focused Alpha should yield letter key $letterKey"
            )
            // Unfocused, Normal, 2nd, non-letter bindings (e.g. F8/Escape), and Ctrl/Alt/Super never yield.
            assertFalse(
                adapter.shouldYieldPresentationKey(letterKey, false, ModifierLayer.ALPHA, none, isAlphabeticKey = true)
            )
            assertFalse(
                adapter.shouldYieldPresentationKey(letterKey, true, ModifierLayer.NORMAL, none, isAlphabeticKey = true)
            )
            assertFalse(
                adapter.shouldYieldPresentationKey(letterKey, true, ModifierLayer.SECOND, none, isAlphabeticKey = true)
            )
            assertFalse(
                adapter.shouldYieldPresentationKey(
                    letterKey, true, ModifierLayer.ALPHA, KeyboardModifiers(control = true), isAlphabeticKey = true
                )
            )
        }
        assertFalse(
            adapter.shouldYieldPresentationKey(297, true, ModifierLayer.ALPHA, none, isAlphabeticKey = false),
            "non-letter binding (e.g. F8) must still work during Alpha/A-LOCK"
        )

        // Holding a colliding letter (e.g. H) across one-shot Alpha consumption keeps yielding on repeat
        // until released, preventing accidental close, then restores Normal H after release.
        val controller = CalculatorController()
        CalculatorDisplayMemory.clearCurrent()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        assertTrue(
            adapter.shouldYieldPresentationKey(72, true, controller.effectiveModifierLayer(), none, isAlphabeticKey = true)
        )
        assertTrue(adapter.onKeyPress(72, false, none, null, null, controller.effectiveModifierLayer()).consumed)
        val hAction = assertIs<CalculatorKeyboardAction.PressKey>(
            adapter.onCharTyped('h', none, controller.effectiveModifierLayer()).action
        )
        controller.dispatch(CalculatorInputEvent(hAction.key))
        assertEquals("H", CalculatorDisplayMemory.current())
        assertEquals(ModifierLayer.NORMAL, controller.effectiveModifierLayer())
        // Still held while repeating -> must keep yielding and swallow repeat without closing!
        assertTrue(
            adapter.shouldYieldPresentationKey(72, true, controller.effectiveModifierLayer(), none, isAlphabeticKey = true)
        )
        assertTrue(adapter.onKeyPress(72, false, none, null, null, controller.effectiveModifierLayer()).consumed)
        assertEquals(null, adapter.onCharTyped('h', none, controller.effectiveModifierLayer()).action)
        // Released -> next fresh press in Normal mode no longer yields to Alpha!
        adapter.onKeyRelease(72)
        assertFalse(
            adapter.shouldYieldPresentationKey(72, true, controller.effectiveModifierLayer(), none, isAlphabeticKey = true)
        )

        // Full A-LOCK dispatch of colliding letters E, H, N, K plus rebound-like letter G inserts "EHNKg" -> "EHNKG".
        CalculatorDisplayMemory.clearCurrent()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ALPHA))
        assertTrue(controller.state.alphaLocked)
        listOf(69 to 'e', 72 to 'h', 78 to 'n', 75 to 'k', 71 to 'g').forEach { (keyId, ch) ->
            assertTrue(
                adapter.shouldYieldPresentationKey(keyId, true, controller.effectiveModifierLayer(), none, isAlphabeticKey = true)
            )
            adapter.onKeyPress(keyId, false, none, null, null, controller.effectiveModifierLayer())
            val action = assertIs<CalculatorKeyboardAction.PressKey>(
                adapter.onCharTyped(ch, none, controller.effectiveModifierLayer()).action
            )
            controller.dispatch(CalculatorInputEvent(action.key))
            adapter.onKeyRelease(keyId)
        }
        assertEquals("EHNKG", CalculatorDisplayMemory.current())
        assertTrue(controller.state.alphaLocked)
        CalculatorDisplayMemory.clearCurrent()
    }

    @Test
    fun focusTraversalCoversEntryKeypadToolbarWithoutFocusTrapsAndReachesAllFiftyKeys() {
        val defaults = CalculatorUiPreferences()
        val dedicated = CalculatorPresentationLayout.dedicated(baseline.width, baseline.height, 3, defaults)
        val (invLeft, invRight) = centeredInventory(baseline)
        val sidecar = checkNotNull(
            sidecarBeside(baseline.width, baseline.height, 3, invLeft, invRight, defaults, 34)
        )

        // Dedicated Tab ring wraps predictably: Entry -> Keypad -> toolbar toggle..Reset -> Entry.
        val dedicatedFocus = CalculatorFocusState(CalculatorFocusTarget.Entry)
        assertTrue(dedicatedFocus.stepTab(dedicated, entryAllowed = true, forward = true, wrap = true))
        assertIs<CalculatorFocusTarget.KeypadKey>(dedicatedFocus.target)
        dedicated.controls.forEach { control ->
            assertTrue(dedicatedFocus.stepTab(dedicated, entryAllowed = true, forward = true, wrap = true))
            assertEquals(CalculatorFocusTarget.Toolbar(control), dedicatedFocus.target)
        }
        assertTrue(dedicatedFocus.stepTab(dedicated, entryAllowed = true, forward = true, wrap = true))
        assertEquals(CalculatorFocusTarget.Entry, dedicatedFocus.target)
        // Shift-Tab from Entry wraps back to the last toolbar control (Reset).
        assertTrue(dedicatedFocus.stepTab(dedicated, entryAllowed = true, forward = false, wrap = true))
        assertEquals(CalculatorFocusTarget.Toolbar(CalculatorPresentationControl.RESET), dedicatedFocus.target)

        // Sidecar Tab ring exits cleanly at both ends (no focus trap with inventory badge/recipe book).
        val sidecarFocus = CalculatorFocusState()
        sidecarFocus.enterFromOutside(sidecar, entryAllowed = true, forward = true)
        assertEquals(CalculatorFocusTarget.Entry, sidecarFocus.target)
        // Shift-Tab at start exits to outer screen.
        assertFalse(sidecarFocus.stepTab(sidecar, entryAllowed = true, forward = false, wrap = false))
        assertEquals(null, sidecarFocus.target)
        // Backward entry lands on last toolbar control; Tab from there exits forward cleanly.
        sidecarFocus.enterFromOutside(sidecar, entryAllowed = true, forward = false)
        assertEquals(CalculatorFocusTarget.Toolbar(CalculatorPresentationControl.RESET), sidecarFocus.target)
        assertFalse(sidecarFocus.stepTab(sidecar, entryAllowed = true, forward = true, wrap = false))
        assertEquals(null, sidecarFocus.target)

        // Collapsing keeps the calculator in place, leaves one reachable restore button and keeps focus on it.
        val hidden = defaults.copy(toolbarCollapsed = true)
        listOf(
            dedicated to CalculatorPresentationLayout.dedicated(baseline.width, baseline.height, 3, hidden),
            sidecar to checkNotNull(
                sidecarBeside(baseline.width, baseline.height, 3, invLeft, invRight, hidden, 34)
            )
        ).forEach { (expanded, collapsed) ->
            val toggle = CalculatorPresentationControl.TOGGLE_TOOLBAR
            assertTrue(collapsed.toolbarCollapsed && !expanded.toolbarCollapsed)
            assertEquals(listOf(toggle), collapsed.controls)
            assertEquals(expanded.x to expanded.y, collapsed.x to collapsed.y)
            assertEquals(expanded.controlBounds(toggle), collapsed.controlBounds(toggle))
            // The space the other controls used no longer takes clicks from the container.
            val freed = expanded.controlBounds(CalculatorPresentationControl.SETTINGS)
            assertFalse(collapsed.interceptsPointer(freed.left + 0.5, freed.top + 0.5))
            val focus = CalculatorFocusState(CalculatorFocusTarget.Toolbar(toggle))
            focus.reconcile(collapsed, entryAllowed = true)
            assertEquals(CalculatorFocusTarget.Toolbar(toggle), focus.target)
            focus.focusToolbar(CalculatorPresentationControl.SETTINGS)
            focus.reconcile(collapsed, entryAllowed = true)
            assertEquals(CalculatorFocusTarget.Toolbar(toggle), focus.target)
            assertTrue(focus.stepTab(collapsed, entryAllowed = true, forward = false, wrap = false))
            assertIs<CalculatorFocusTarget.KeypadKey>(focus.target)
            assertTrue("Show" in CalculatorNarration.describeControl(toggle, collapsed, CalculatorBindingLabels()))
            assertTrue("Hide" in CalculatorNarration.describeControl(toggle, expanded, CalculatorBindingLabels()))
        }

        // With keyboard input disabled, Entry/Keypad are skipped while Toolbar remains keyboard-operable.
        val disabledFocus = CalculatorFocusState(CalculatorFocusTarget.Entry)
        disabledFocus.reconcile(dedicated, entryAllowed = false)
        assertEquals(CalculatorFocusTarget.Toolbar(CalculatorPresentationControl.TOGGLE_TOOLBAR), disabledFocus.target)
        assertTrue(disabledFocus.stepTab(dedicated, entryAllowed = false, forward = true, wrap = true))
        assertEquals(CalculatorFocusTarget.Toolbar(CalculatorPresentationControl.CLOSE), disabledFocus.target)

        // 4-way geometric keypad navigation reaches every single one of the 50 physical keys from Y=.
        val visited = mutableSetOf(CalculatorKey.Y_EQUALS)
        val queue = ArrayDeque(listOf(CalculatorKey.Y_EQUALS))
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            KeypadDirection.entries.forEach { dir ->
                val neighbor = CalculatorFocusState.adjacentKey(current, dir)
                if (visited.add(neighbor)) queue.add(neighbor)
            }
        }
        assertEquals(CalculatorKey.entries.toSet(), visited, "All 50 physical keys must be reachable via 4-way keypad arrows")

        // Toolbar availability and honest dock fallback when requested right side cannot fit.
        val narrowRightPref = defaults.copy(dock = CalculatorDock.RIGHT)
        val forcedLeft = checkNotNull(
            sidecarBeside(640, 360, 3, occupiedLeft = 260, occupiedRight = 560, narrowRightPref, 34)
        )
        assertEquals(CalculatorDock.LEFT, forcedLeft.side)
        assertTrue(forcedLeft.dockFallbackActive)
        assertFalse(forcedLeft.canSwapSide)
        assertFalse(forcedLeft.isControlAvailable(CalculatorPresentationControl.SWAP_SIDE))
        assertTrue(forcedLeft.isControlAvailable(CalculatorPresentationControl.HELP))
        assertTrue(forcedLeft.isControlAvailable(CalculatorPresentationControl.SETTINGS))
        val swapDesc = CalculatorNarration.describeControl(
            CalculatorPresentationControl.SWAP_SIDE, forcedLeft, CalculatorBindingLabels()
        )
        assertEquals("No room on the right; docked left for now (swap unavailable)", swapDesc)

        // Swap Side says when it will pin the side, and a side AUTO left for a while is reported like a pinned one.
        fun swapText(space: SidecarSpace, preferences: CalculatorUiPreferences, kept: CalculatorDock? = null) =
            CalculatorNarration.describeControl(
                CalculatorPresentationControl.SWAP_SIDE,
                CalculatorPresentationLayout.sidecar(space, 3, preferences, kept),
                CalculatorBindingLabels()
            )
        val roomy = SidecarSpace(640, 360, GuiRect(232, 97, 408, 263))
        val leftTaken = roomy.copy(obstacles = listOf(GuiRect(80, 97, 232, 263)))
        assertEquals("Dock on right side and keep it there", swapText(roomy, defaults))
        assertEquals("Dock on left side and keep it there", swapText(roomy, defaults, CalculatorDock.RIGHT))
        assertEquals("Dock on left side", swapText(roomy, defaults.copy(dock = CalculatorDock.RIGHT)))
        assertEquals(
            "No room on the left; docked right for now (swap unavailable)",
            swapText(leftTaken, defaults, CalculatorDock.LEFT)
        )
        assertEquals("Dock on other side (unavailable: not enough space)", swapText(leftTaken, defaults))
    }

    @Test
    fun keyHintsHelpAndNarrationReflectLiveBindingsDeferredHonestyWithoutMutatingEditor() {
        val controller = CalculatorController()
        CalculatorDisplayMemory.clearCurrent()
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_2))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ADD))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        val beforeExpr = CalculatorDisplayMemory.current()
        val beforeModifier = controller.state.modifier

        val rebound = CalculatorBindingLabels(
            toggleCalculator = "G",
            resetLayout = null,
            toggleBadge = "B",
            secondModifier = "F8",
            alphaModifier = null,
            quitToHome = "End",
            openYEquals = "Y"
        )

        // Every one of the 50 keys resolves hints cleanly across all 3 layers without mutating editor/modifiers.
        CalculatorKey.entries.forEach { key ->
            ModifierLayer.entries.forEach { layer ->
                val hint = CalculatorKeyHints.buildHint(key, layer, alphaLocked = false, bindings = rebound)
                assertTrue(hint.lines.isNotEmpty(), "$key/$layer")
            }
        }

        // 2nd+0 names CATALOG; deferred keys report unavailable honestly.
        val secondZero = CalculatorKeyHints.buildHint(CalculatorKey.DIGIT_0, ModifierLayer.SECOND, false, rebound)
        assertTrue(secondZero.activeAvailable)
        assertTrue(secondZero.lines.joinToString("\n").contains("CATALOG"))
        val secondStore = CalculatorKeyHints.buildHint(CalculatorKey.STORE, ModifierLayer.SECOND, false, rebound)
        assertTrue(secondStore.activeAvailable)
        assertTrue("RCL" in secondStore.activeActionSummary)

        val secondTrace = CalculatorKeyHints.buildHint(CalculatorKey.TRACE, ModifierLayer.SECOND, false, rebound)
        assertTrue(secondTrace.activeAvailable && "CALC" in secondTrace.activeActionSummary)
        val secondProgram = CalculatorKeyHints.buildHint(CalculatorKey.PROGRAM, ModifierLayer.SECOND, false, rebound)
        assertFalse(secondProgram.activeAvailable)
        assertTrue(secondProgram.activeActionSummary.contains("unavailable", ignoreCase = true))

        val appsHint = CalculatorKeyHints.buildHint(CalculatorKey.APPS, ModifierLayer.NORMAL, false, rebound)
        assertFalse(appsHint.activeAvailable)
        assertTrue(appsHint.activeActionSummary.contains("unavailable", ignoreCase = true))

        // Active modifier updates hint text accurately without changing underlying keypad contract.
        val secondSin = CalculatorKeyHints.buildHint(CalculatorKey.SIN, ModifierLayer.SECOND, false, rebound)
        assertTrue(secondSin.activeAvailable)
        assertTrue(secondSin.lines.first().contains("[2nd]") && secondSin.lines.first().contains("sin⁻¹("))

        val alphaLockSin = CalculatorKeyHints.buildHint(CalculatorKey.SIN, ModifierLayer.ALPHA, true, rebound)
        assertTrue(alphaLockSin.lines.first().contains("[A-LOCK]") && alphaLockSin.lines.first().contains("E"))
        assertTrue(alphaLockSin.lines.any { it.contains("Key: E") })

        // Rebound & unbound shortcuts appear immediately in hints, help, badge, and toolbar descriptions.
        val secondKeyHint = CalculatorKeyHints.buildHint(CalculatorKey.SECOND, ModifierLayer.NORMAL, false, rebound)
        assertTrue(secondKeyHint.lines.any { it.contains("F8") }, secondKeyHint.lines.toString())
        val alphaKeyHint = CalculatorKeyHints.buildHint(CalculatorKey.ALPHA, ModifierLayer.NORMAL, false, rebound)
        assertTrue(alphaKeyHint.lines.any { it.contains("Unbound") }, alphaKeyHint.lines.toString())
        val yEqHint = CalculatorKeyHints.buildHint(CalculatorKey.Y_EQUALS, ModifierLayer.NORMAL, false, rebound)
        assertTrue(yEqHint.lines.any { it.contains("Key: Y") }, yEqHint.lines.toString())

        val helpKeys = CalculatorHelpContent.quickStart(rebound).flatMap { it.lines.flatten() }
            .filterIsInstance<HelpPart.Key>()
        assertTrue(helpKeys.map { it.label }.containsAll(listOf("G", "F8")), helpKeys.toString())
        assertEquals(HelpKeyStyle.UNBOUND, helpKeys.single { it.label == "Unbound" }.style)
        val helpRows = (CalculatorHelpContent.generalRows(rebound) + CalculatorHelpContent.viewRows(rebound))
            .associateBy { it.action }
        assertEquals("G", helpRows.getValue("Open / Close").binding)
        assertEquals("Unbound", helpRows.getValue("Reset Layout").binding)
        assertTrue(helpRows.getValue("Reset Layout").isUnbound)

        val badgeNarration = CalculatorNarration.describeBadge(rebound)
        assertTrue("G" in badgeNarration.title && badgeNarration.usage.isNotBlank())

        // Widget narration exposes view, modifier, keypad key, and toolbar status deterministically (no time spam).
        val frame = CalculatorPresentationLayout.dedicated(baseline.width, baseline.height, 3, CalculatorUiPreferences())
        val entryNarration1 = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Entry, CalculatorView.HOME, ModifierLayer.SECOND, false, frame, rebound
        )
        val entryNarration2 = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Entry, CalculatorView.HOME, ModifierLayer.SECOND, false, frame, rebound
        )
        assertEquals(entryNarration1, entryNarration2)
        assertTrue("Home" in entryNarration1.title && "2nd active" in entryNarration1.title)
        assertTrue(entryNarration1.usage.isNotBlank())

        // An open Home error is announced with its explanation and the selected choice.
        val homeError = HomeErrorState(CalculatorEvaluation.Failure(CalculatorError.NONREAL_ANSWERS))
        homeError.selectOther()
        val errorNarration = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Entry, CalculatorView.HOME, ModifierLayer.NORMAL, false, frame, rebound, homeError
        )
        assertTrue("ERROR: NONREAL ANSWERS" in errorNarration.title && "real number" in errorNarration.title)
        assertTrue("2 Goto entry selected" in errorNarration.title && "2 to go" in errorNarration.usage)

        // F3 says the size of the matrix and where its cursor is, or why there is no grid.
        fun matrixNarration(refusal: String? = null, move: MatrixSizeState.() -> Unit = {}) = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Entry, CalculatorView.HOME, ModifierLayer.NORMAL, false, frame, rebound,
            functionMenu = FunctionMenuState(FunctionMenuTab.MTRX, CatalogOrigin.HOME, matrixRefusal = refusal).apply { matrixSize.move() }
        )
        assertTrue("Matrix, 2 rows by 2 columns, at OK" in matrixNarration().title && "Enter" in matrixNarration().usage)
        assertTrue("2 rows by 3 columns, at 3 columns" in matrixNarration { repeat(4) { move(-1) }; moveSideways(1); choose() }.title)
        val refusedNarration = matrixNarration("Only on Home.")
        assertTrue("no grid here. Only on Home." in refusedNarration.title && "OK" !in refusedNarration.usage)
        fun matrixHint() = CalculatorKeyHints.buildHint(CalculatorKey.ZOOM, ModifierLayer.ALPHA, false, rebound).toString()
        assertTrue("F3 MTRX: size of a matrix" in matrixHint())
        ScreenSettingsMemory.select(MathDisplay.CLASSIC)
        assertTrue("F3 MTRX (only in MathPrint)" in matrixHint())
        ScreenSettingsMemory.select(MathDisplay.MATHPRINT)

        val keypadNarration = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.KeypadKey(CalculatorKey.SIN), CalculatorView.HOME, ModifierLayer.SECOND, false, frame, rebound
        )
        assertTrue("sin" in keypadNarration.title && "sin⁻¹(" in keypadNarration.title)

        val toolbarNarration = CalculatorNarration.describeWidget(
            CalculatorFocusTarget.Toolbar(CalculatorPresentationControl.CLOSE), CalculatorView.HOME, ModifierLayer.NORMAL, false, frame, rebound
        )
        assertTrue("Close (G)" in toolbarNarration.title)

        // None of hints, help, or narration mutated live editor text or pending modifiers.
        assertEquals(beforeExpr, CalculatorDisplayMemory.current())
        assertEquals(beforeModifier, controller.state.modifier)
        CalculatorDisplayMemory.clearCurrent()
    }

    @Test
    fun normalSizeMatrixFitsWithoutClippingOrToastObstruction() {
        val matrix = listOf(
            // clientPixels -> logical GUI (ceil(w/s), ceil(h/s)), expectedAutoDedicatedScale, expectSidecar
            Triple(ScreenCase(640, 360, 3), 3, true),   // 1920x1080 @ GUI 3
            Triple(ScreenCase(640, 360, 2), 2, true),   // 1280x720  @ GUI 2
            Triple(ScreenCase(427, 240, 3), 2, false),  // 1280x720  @ GUI 3 (inventory fallback)
            Triple(ScreenCase(960, 540, 2), 2, true),   // 1920x1080 @ GUI 2
            Triple(ScreenCase(480, 270, 4), 3, true),   // 1920x1080 @ GUI 4 (auto right @ 3px, left @ 2px)
            Triple(ScreenCase(854, 480, 3), 3, true),   // 2560x1440 @ GUI 3
            Triple(ScreenCase(640, 360, 4), 4, true)    // 2560x1440 @ GUI 4
        )
        val defaults = CalculatorUiPreferences()
        val draggedTopRight = defaults.copy(screenHorizontal = 1.0, screenVertical = 0.0)
        val shrunkTopRight = draggedTopRight.copy(pixelScale = 1)
        val shrunkBottomRight = defaults.copy(screenHorizontal = 1.0, screenVertical = 1.0, pixelScale = 1)

        matrix.forEach { (case, expectedDedicatedScale, expectSidecar) ->
            val dedicated = CalculatorPresentationLayout.dedicated(case.width, case.height, case.guiScale, defaults)
            assertEquals(expectedDedicatedScale, dedicated.pixelScale, "$case")
            assertCompleteAndReachable(dedicated, case)
            listOf(draggedTopRight, draggedTopRight.copy(toolbarCollapsed = true)).forEach { preferences ->
                assertCompleteAndReachable(
                    CalculatorPresentationLayout.dedicated(case.width, case.height, case.guiScale, preferences),
                    case
                )
            }
            assertCompleteAndReachable(
                CalculatorPresentationLayout.dedicated(case.width, case.height, case.guiScale, shrunkTopRight),
                case
            )
            assertCompleteAndReachable(
                CalculatorPresentationLayout.dedicated(case.width, case.height, case.guiScale, shrunkBottomRight),
                case
            )

            listOf(176, 195).forEach { containerWidth ->
                val (invLeft, invRight) = centeredInventory(case, containerWidth)
                val sidecar = sidecarBeside(case.width, case.height, case.guiScale, invLeft, invRight, defaults, 34)
                if (expectSidecar) {
                    val frame = checkNotNull(sidecar) { "Expected sidecar to fit at $case" }
                    assertCompleteAndReachable(frame, case)
                    val rightTopShrunk = checkNotNull(
                        sidecarBeside(
                            case.width,
                            case.height,
                            case.guiScale,
                            invLeft,
                            invRight,
                            defaults.copy(dock = CalculatorDock.RIGHT, sidecarVertical = 0.0, pixelScale = 1),
                            34
                        )
                    )
                    assertCompleteAndReachable(rightTopShrunk, case)
                    val rightBottomShrunk = checkNotNull(
                        sidecarBeside(
                            case.width,
                            case.height,
                            case.guiScale,
                            invLeft,
                            invRight,
                            defaults.copy(dock = CalculatorDock.RIGHT, sidecarVertical = 1.0, pixelScale = 1),
                            34
                        )
                    )
                    assertCompleteAndReachable(rightBottomShrunk, case)
                } else {
                    assertEquals(null, sidecar, "Expected dedicated fallback at $case")
                }
            }
        }
    }

    @Test
    fun focusedAlphaLettersBeatReboundViewShortcuts() {
        val adapter = CalculatorKeyboardAdapter()
        // In Normal mode, a letter-bound view shortcut (e.g., Y -> Y=) fires and suppresses charTyped.
        val normalPress = adapter.onKeyPress(
            keyId = 'Y'.code,
            isModifierOnlyKey = false,
            modifiers = KeyboardModifiers(),
            shortcut = CalculatorShortcut.VIEW_Y_EQUALS,
            specialKey = null,
            activeLayer = ModifierLayer.NORMAL,
            isAlphabeticKey = true
        )
        assertTrue(normalPress.consumed)
        assertEquals(
            CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.OpenView(CalculatorView.Y_EQUALS)),
            normalPress.action
        )
        assertEquals(null, adapter.onCharTyped('y', KeyboardModifiers(), ModifierLayer.NORMAL).action)
        adapter.onKeyRelease('Y'.code)

        // In focused Alpha/A-LOCK mode, the same letter-bound view shortcut yields to letter Y entry.
        val alphaPress = adapter.onKeyPress(
            keyId = 'Y'.code,
            isModifierOnlyKey = false,
            modifiers = KeyboardModifiers(),
            shortcut = CalculatorShortcut.VIEW_Y_EQUALS,
            specialKey = null,
            activeLayer = ModifierLayer.ALPHA,
            isAlphabeticKey = true
        )
        assertTrue(alphaPress.consumed)
        assertEquals(null, alphaPress.action)
        val alphaChar = adapter.onCharTyped('y', KeyboardModifiers(), ModifierLayer.ALPHA)
        assertTrue(alphaChar.consumed)
        assertEquals(CalculatorKeyboardAction.PressKey(CalculatorKey.DIGIT_1), alphaChar.action)
        adapter.onKeyRelease('Y'.code)

        // Non-letter shortcuts (e.g. Home -> Quit) still work even while Alpha is active.
        val nonLetterPress = adapter.onKeyPress(
            keyId = 268,
            isModifierOnlyKey = false,
            modifiers = KeyboardModifiers(),
            shortcut = CalculatorShortcut.QUIT_HOME,
            specialKey = null,
            activeLayer = ModifierLayer.ALPHA,
            isAlphabeticKey = false
        )
        assertEquals(
            CalculatorKeyboardAction.ExecuteCommand(CalculatorCommand.QuitToHome),
            nonLetterPress.action
        )
        adapter.onKeyRelease(268)
    }

    @Test
    fun cleanTypographyAssetsAndKeyLegendsAlignWithTypedLayout() {
        val dpad = setOf(CalculatorKey.UP, CalculatorKey.DOWN, CalculatorKey.LEFT, CalculatorKey.RIGHT)
        val expectedRectangular = CalculatorKey.entries.toSet() - dpad
        assertEquals(expectedRectangular.size, CalculatorKeyLegends.rectangularKeys.size)
        assertEquals(expectedRectangular, CalculatorKeyLegends.rectangularKeys.map { it.key }.toSet())
        CalculatorKeyLegends.rectangularKeys.forEach { legend ->
            assertTrue(legend.label.isNotBlank(), legend.key.toString())
            // Every legend maps to a real typed hitbox inside the 160x332 shell.
            val hitbox = CalculatorKeyLayout.hitbox(legend.key)
            assertTrue(hitbox.width == 24 && hitbox.height in 12..13, legend.key.toString())
        }

        // Clean blank shells match pixel shells' exact dimensions, silhouette alpha, LCD, and hitbox edges.
        val cleanShells = mapOf(
            CalculatorColorway.TRADITIONAL_WHITE to ("block_classic" to "block_classic_clean"),
            CalculatorColorway.BLACK to ("block_classic_black" to "block_classic_clean_black"),
            CalculatorColorway.GRAPHITE to ("block_classic_graphite" to "block_classic_clean_graphite")
        )
        cleanShells.forEach { (colorway, pair) ->
            val pixelImage = javax.imageio.ImageIO.read(
                checkNotNull(javaClass.classLoader.getResource("assets/mi84_calc/textures/calculator/${pair.first}.png"))
            )
            val cleanImage = javax.imageio.ImageIO.read(
                checkNotNull(javaClass.classLoader.getResource("assets/mi84_calc/textures/calculator/${pair.second}.png"))
            )
            assertEquals(pixelImage.width, cleanImage.width, colorway.id)
            assertEquals(pixelImage.height, cleanImage.height, colorway.id)
            for (px in 0 until pixelImage.width) for (py in 0 until pixelImage.height) {
                assertEquals(pixelImage.getRGB(px, py) ushr 24, cleanImage.getRGB(px, py) ushr 24, "$colorway alpha ($px,$py)")
            }
            assertEquals(0xFFC8D2BC.toInt(), cleanImage.getRGB(CalculatorKeyLayout.LCD_X + 70, CalculatorKeyLayout.LCD_Y + 40))
        }

        // Bundled clean TTF fonts and all clean font definitions exist in resources.
        val ttfNames = listOf("mi84_clean_mono.ttf", "mi84_clean_mono_bold.ttf")
        ttfNames.forEach { fileName ->
            val bytes = checkNotNull(javaClass.classLoader.getResourceAsStream("assets/mi84_calc/font/$fileName"))
                .use { it.readBytes() }
            assertTrue(bytes.size in 10_000..200_000, "$fileName unexpected size ${bytes.size}")
            // Standard TrueType sfnt version 0x00010000.
            assertEquals(0x00, bytes[0].toInt() and 0xFF)
            assertEquals(0x01, bytes[1].toInt() and 0xFF)
            assertEquals(0x00, bytes[2].toInt() and 0xFF)
            assertEquals(0x00, bytes[3].toInt() and 0xFF)
        }
        val cleanFontJsons = listOf(
            "clean_lcd_large", "clean_lcd_small", "clean_lcd_mini",
            "clean_brand", "clean_key_big", "clean_key_word",
            "clean_key_tight", "clean_key_legend", "clean_key_alpha"
        )
        cleanFontJsons.forEach { fontName ->
            val json = checkNotNull(javaClass.classLoader.getResourceAsStream("assets/mi84_calc/font/$fontName.json"))
                .bufferedReader().use { it.readText() }
            assertTrue("\"type\": \"ttf\"" in json, "$fontName must declare a TTF provider")
            assertTrue("\"mi84_calc:mi84_clean_mono" in json, "$fontName must reference bundled clean TTF")
        }

        // The sign of a number, a subtraction and what is typed are equally wide, so that telling them apart moves nothing.
        val signs = listOf(NegativeSign.SIGN, NegativeSign.SUBTRACTION, '-')
        val outline = java.awt.font.FontRenderContext(null, false, true)
        ttfNames.forEach { fileName ->
            val font = checkNotNull(javaClass.classLoader.getResourceAsStream("assets/mi84_calc/font/$fileName")).use {
                java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, it).deriveFont(1000f)
            }
            assertTrue(signs.all(font::canDisplay), fileName)
            assertEquals(1, signs.map { font.createGlyphVector(outline, "$it").getGlyphMetrics(0).advance }.distinct().size, fileName)
            val (sign, subtraction) = signs.map { font.createGlyphVector(outline, "$it").visualBounds }
            assertTrue(sign.width < subtraction.width && sign.centerY < subtraction.minY, fileName)
        }
        listOf("lcd_large", "lcd_small", "lcd_mini").forEach { fontName ->
            val json = checkNotNull(javaClass.classLoader.getResourceAsStream("assets/mi84_calc/font/$fontName.json"))
                .use { com.google.gson.JsonParser.parseReader(it.reader()) }.asJsonObject
            val bitmap = json.getAsJsonArray("providers").map { it.asJsonObject }.first { it["type"].asString == "bitmap" }
            val image = javax.imageio.ImageIO.read(
                checkNotNull(javaClass.classLoader.getResource("assets/mi84_calc/textures/${bitmap["file"].asString.substringAfter(':')}"))
            )
            val table = bitmap.getAsJsonArray("chars").map { it.asString }
            val (cellWidth, cellHeight) = image.width / table[0].length to image.height / table.size
            // The faint point in the last row only gives a letter its width.
            fun pixels(letter: Char, seen: Boolean = true): Set<Pair<Int, Int>> {
                val row = table.indexOfFirst { letter in it }
                val left = table[row].indexOf(letter) * cellWidth
                return (0 until cellWidth).flatMap { x -> (0 until cellHeight).map { x to it } }
                    .filter { (x, y) -> image.getRGB(left + x, row * cellHeight + y) ushr 24 > if (seen) 0x7F else 0 }.toSet()
            }
            assertEquals(1, signs.map { letter -> pixels(letter, seen = false).maxOf { it.first } }.distinct().size, fontName)
            val (sign, subtraction) = signs.map { pixels(it) }
            assertTrue(sign.size < subtraction.size && sign.maxOf { it.second } < subtraction.minOf { it.second }, fontName)
            // An x has its four corners and a middle, a star more than that.
            listOf('x', 'X', '×').filter { letter -> table.any { letter in it } }.forEach { assertTrue((pixels('*') - pixels(it)).size >= 4, "$fontName * and $it") }
        }

        // Clean Mode wrapping (trailingGap=0) wraps long rows without clipping any option.
        val cleanMeasure = { text: String -> kotlin.math.ceil(text.length * 3.8).toInt() }
        val cleanLines = ModeRowLayout.wrap(
            "Decimal Display",
            listOf("Float") + (0..9).map(Int::toString),
            availableWidth = 134,
            trailingGap = 0,
            measure = cleanMeasure
        )
        assertEquals((0..10).toList(), cleanLines.flatMap { line -> line.options.map { it.optionIndex } })
        cleanLines.forEach { line ->
            assertTrue(line.indent + cleanMeasure(line.text) <= 134, "$line")
        }

        // Typography enum stays independent and defaults unknown values safely to Pixel.
        assertEquals(CalculatorTypography.PIXEL, CalculatorTypography.DEFAULT)
        assertEquals(CalculatorTypography.PIXEL, CalculatorTypography.fromId(null))
        assertEquals(CalculatorTypography.PIXEL, CalculatorTypography.fromId("sans"))
        assertEquals(CalculatorTypography.CLEAN, CalculatorTypography.fromId("CLEAN"))
    }

    @Test
    fun loadedViewersReportOnlyWhileConnectedAndEmiReplacesJei() {
        val bridge = RecipeViewerBridge { mod, cause -> throw AssertionError("$mod failed", cause) }
        val container = GuiRect(232, 97, 408, 263)
        assertFalse(bridge.searchFocused)
        assertEquals(null, bridge.listSide)
        assertEquals(emptyList(), bridge.fixedControls(640, 360, container))

        val jei = TestViewer(CalculatorDock.RIGHT, GuiRect(6, 334, 48, 354))
        bridge.connect(RecipeViewerMod.JEI, jei)
        assertTrue(bridge.isActive(RecipeViewerMod.JEI))
        assertEquals(CalculatorDock.RIGHT, bridge.listSide)
        assertEquals(listOf(jei.control), bridge.fixedControls(640, 360, container))
        jei.searchFocused = true
        assertTrue(bridge.searchFocused)

        // EMI draws JEI's items itself, so the hidden JEI must neither claim space nor keys.
        val emi = TestViewer(null, GuiRect(2, 338, 44, 358))
        bridge.connect(RecipeViewerMod.EMI, emi)
        assertFalse(bridge.isActive(RecipeViewerMod.JEI))
        assertFalse(bridge.searchFocused)
        assertEquals(null, bridge.listSide)
        assertEquals(listOf(emi.control), bridge.fixedControls(640, 360, container))

        // Reloading resources connects the plugins again.
        val reloaded = TestViewer(CalculatorDock.LEFT, GuiRect(0, 0, 9, 9))
        bridge.connect(RecipeViewerMod.EMI, reloaded)
        assertEquals(listOf(reloaded.control), bridge.fixedControls(640, 360, container))
        bridge.connect(RecipeViewerMod.REI, TestViewer(CalculatorDock.RIGHT, GuiRect(10, 10, 30, 30)))
        assertEquals(null, bridge.listSide, "viewers on both sides leave neither side free")

        bridge.disconnect(RecipeViewerMod.REI)
        bridge.disconnect(RecipeViewerMod.EMI)
        assertTrue(bridge.isActive(RecipeViewerMod.JEI))
        bridge.disconnect(RecipeViewerMod.JEI)
        assertFalse(bridge.searchFocused)
    }

    @Test
    fun aFailingViewerIsReportedOnceAndLeavesTheOthersWorking() {
        val container = GuiRect(232, 97, 408, 263)
        listOf(IllegalStateException("broken"), NoSuchMethodError("other version")).forEach { cause ->
            val failures = mutableListOf<Pair<RecipeViewerMod, Throwable>>()
            val bridge = RecipeViewerBridge { mod, thrown -> failures += mod to thrown }
            val rei = TestViewer(CalculatorDock.LEFT, GuiRect(610, 10, 630, 30))
            val broken = TestViewer(CalculatorDock.RIGHT, GuiRect(0, 0, 9, 9), cause)
            bridge.connect(RecipeViewerMod.EMI, broken)
            bridge.connect(RecipeViewerMod.REI, rei)

            repeat(3) {
                assertEquals(listOf(rei.control), bridge.fixedControls(640, 360, container))
                assertEquals(CalculatorDock.LEFT, bridge.listSide)
                bridge.connect(RecipeViewerMod.EMI, broken)
                assertFalse(bridge.isActive(RecipeViewerMod.EMI))
            }
            assertEquals(listOf<Pair<RecipeViewerMod, Throwable>>(RecipeViewerMod.EMI to cause), failures)
        }
    }

    private class TestViewer(
        override val listSide: CalculatorDock?,
        val control: GuiRect,
        private val failure: Throwable? = null
    ) : RecipeViewer {
        override var searchFocused = false

        override fun fixedControls(screenWidth: Int, screenHeight: Int, container: GuiRect): List<GuiRect> {
            failure?.let { throw it }
            return listOf(control)
        }
    }
}
