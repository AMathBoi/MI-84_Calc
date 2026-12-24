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
import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.CalculatorUiPreferences
import net.amathboi.mi84mod.client.calculator.ui.HelpKeyStyle
import net.amathboi.mi84mod.client.calculator.ui.HelpPart
import net.amathboi.mi84mod.client.calculator.ui.HomeErrorState
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.KeypadDirection
import net.amathboi.mi84mod.client.calculator.ui.LcdPlotInk
import net.amathboi.mi84mod.client.calculator.ui.ModeRowLayout
import net.amathboi.mi84mod.client.calculator.ui.CompactMenuId
import net.amathboi.mi84mod.client.calculator.ui.CatalogOrigin
import net.amathboi.mi84mod.client.calculator.ui.MatrixSizeState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuState
import net.amathboi.mi84mod.client.calculator.ui.FunctionMenuTab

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
            CalculatorPresentationLayout.sidecar(baseline.width, baseline.height, 3, inventoryLeft, inventoryRight, defaults, 34)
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
            CalculatorPresentationLayout.sidecar(
                baseline.width, baseline.height, 3, inventoryLeft, inventoryRight, defaults.copy(dock = CalculatorDock.RIGHT), 34
            )
        )
        assertEquals(CalculatorDock.RIGHT, right.side)
        assertTrue(right.bounds().left >= inventoryRight + CalculatorPresentationLayout.SIDECAR_GAP)
        assertCompleteAndReachable(right, baseline)

        // Shifted recipe book: neither side fits 3 px/texel, so the wider side uses 2 px/texel.
        val withBook = checkNotNull(CalculatorPresentationLayout.sidecar(640, 360, 3, 160, 485, defaults, 34))
        assertEquals(CalculatorDock.RIGHT, withBook.side)
        assertEquals(2, withBook.pixelScale)
        assertCompleteAndReachable(withBook, baseline)

        // 1280x720 at GUI 3 is too tight beside the inventory: the dedicated screen is used instead.
        val (smallLeft, smallRight) = centeredInventory(small)
        assertEquals(null, CalculatorPresentationLayout.sidecar(small.width, small.height, 3, smallLeft, smallRight, defaults, 34))
        val (scaleTwoLeft, scaleTwoRight) = centeredInventory(smallScaleTwo)
        assertCompleteAndReachable(
            checkNotNull(CalculatorPresentationLayout.sidecar(640, 360, 2, scaleTwoLeft, scaleTwoRight, defaults, 34)),
            smallScaleTwo
        )

        // Creative's wider container still leaves room for the full-size sidecar on either side.
        val (creativeLeft, creativeRight) = centeredInventory(baseline, 195)
        CalculatorDock.entries.forEach { dock ->
            val creative = checkNotNull(
                CalculatorPresentationLayout.sidecar(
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
            CalculatorPresentationLayout.sidecar(640, 360, 3, inventoryLeft, inventoryRight, defaults, 34)
        )
        val dragged = sidecar.dragged(defaults, inventoryRight + 100, 0)
        assertEquals(0.0, dragged.sidecarDistance)
        assertEquals(0.0, dragged.sidecarVertical)
        val toEdge = sidecar.dragged(defaults, 0, 400)
        assertEquals(1.0, toEdge.sidecarDistance)
        val moved = checkNotNull(
            CalculatorPresentationLayout.sidecar(640, 360, 3, inventoryLeft, inventoryRight, toEdge, 34)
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
            CalculatorPresentationLayout.sidecar(baseline.width, baseline.height, 3, invLeft, invRight, defaults, 34)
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
                CalculatorPresentationLayout.sidecar(baseline.width, baseline.height, 3, invLeft, invRight, hidden, 34)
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
            CalculatorPresentationLayout.sidecar(640, 360, 3, occupiedLeft = 260, occupiedRight = 560, narrowRightPref, 34)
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
        assertTrue("right" in swapDesc.lowercase() && "left" in swapDesc.lowercase(), swapDesc)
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
                val sidecar = CalculatorPresentationLayout.sidecar(case.width, case.height, case.guiScale, invLeft, invRight, defaults, 34)
                if (expectSidecar) {
                    val frame = checkNotNull(sidecar) { "Expected sidecar to fit at $case" }
                    assertCompleteAndReachable(frame, case)
                    val rightTopShrunk = checkNotNull(
                        CalculatorPresentationLayout.sidecar(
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
                        CalculatorPresentationLayout.sidecar(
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
}
