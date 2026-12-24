package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import net.amathboi.mi84mod.client.calculator.controller.ListEditorController
import net.amathboi.mi84mod.client.calculator.controller.CalculatorController
import net.amathboi.mi84mod.client.calculator.controller.CalculatorSession
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand
import net.amathboi.mi84mod.client.calculator.input.CalculatorInputEvent
import net.amathboi.mi84mod.client.calculator.input.CalculatorKey
import net.amathboi.mi84mod.client.calculator.ui.CalculatorCatalog
import net.amathboi.mi84mod.client.calculator.ui.CalculatorView
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow
import net.amathboi.mi84mod.client.calculator.ui.ListAnswerLines
import net.amathboi.mi84mod.client.calculator.ui.ListEditorState

class CalculatorListTest {
    // List memory initializes Fabric's config path; make this test independent of execution order.
    private val testConfig = TestFabricEnvironment.configDir

    @BeforeTest
    fun resetLists() {
        Files.deleteIfExists(testConfig.resolve("mi84_calc_lists.txt"))
        resetListMemoryInMemory()
        // REAL and RADIAN, whichever test class ran first.
        setModes()
    }

    @Suppress("UNCHECKED_CAST")
    private fun setModes(angle: Int = 1) {
        val modes = ModeSettingsMemory.javaClass.getDeclaredField("selectedOptions").apply { isAccessible = true }
            .get(ModeSettingsMemory) as MutableList<Int>
        ModeRow.entries.forEach { row -> modes[row.ordinal] = if (row == ModeRow.ANGLE_UNIT) angle else 0 }
    }

    @AfterTest
    fun removeSavedLists() {
        Files.deleteIfExists(testConfig.resolve("mi84_calc_lists.txt"))
        resetListMemoryInMemory()
    }

    @Test
    fun parsesNestedListLiteralElementsWithoutSplittingTheirArguments() {
        val parsed = CalculatorListLiteral.parse("{1,f(2,3),4}") { element ->
            CalculatorScalarValue(BigDecimal(element.filter(Char::isDigit).ifEmpty { "0" }))
        }

        assertEquals(listOf("1", "23", "4"), parsed.values.map { it.real.toPlainString() })
    }

    @Test
    fun supportsCoreListOperationsAndRejectsComplexOrdering() {
        val list = CalculatorListValue(listOf("3", "1", "2").map { CalculatorScalarValue(BigDecimal(it)) })
        assertEquals("6", CalculatorListOperations.sum(list).toPlainString())
        assertEquals("2", CalculatorListOperations.mean(list).stripTrailingZeros().toPlainString())
        assertEquals(listOf("1", "2", "3"), CalculatorListOperations.sortAscending(list).values.map { it.real.toPlainString() })
        assertEquals(listOf("-2", "1"), CalculatorListOperations.deltaList(
            CalculatorListValue(listOf("3", "1", "2").map { CalculatorScalarValue(BigDecimal(it)) })
        ).values.map { it.real.toPlainString() })
        assertFailsWith<IllegalArgumentException> {
            CalculatorListOperations.sortAscending(CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal.ONE, BigDecimal.ONE))))
        }
    }

    @Test
    fun listEditorCommitsTheBottomEntryAndMaintainsTheNextEmptyRow() {
        CalculatorListMemory.clear(CalculatorListName.L1)
        val state = ListEditorState()
        ListEditorController.handle(CalculatorCommand.Digit('5'), state)
        ListEditorController.handle(CalculatorCommand.Digit('5'), state)
        ListEditorController.handle(CalculatorCommand.Enter, state)

        assertEquals("55", CalculatorListMemory.value(CalculatorListName.L1).values.single().real.toPlainString())
        assertEquals(1, state.selectedRowIndex)
        assertEquals("", state.entry)
        ListEditorController.handle(CalculatorCommand.Down, state)
        assertEquals(1, state.selectedRowIndex)
        repeat(6) { ListEditorController.handle(CalculatorCommand.Right, state) }
        assertEquals("L6", ListEditorController.selectedName(state))
        assertEquals(3, state.firstVisibleListIndex)
        CalculatorListMemory.clear(CalculatorListName.L1)
    }

    @Test
    fun fullListDoesNotExposeOrCommitAThousandthElement() {
        val fullList = CalculatorListValue(
            List(CalculatorListValue.MAX_LIST_LENGTH) {
                CalculatorScalarValue(BigDecimal.ZERO)
            }
        )
        CalculatorListMemory.set(CalculatorListName.L1, fullList)
        val state = ListEditorState().also {
            it.selectedRowIndex = CalculatorListValue.MAX_LIST_LENGTH
            it.entry = "7"
            it.entryCursor = 1
        }

        ListEditorController.handle(CalculatorCommand.Enter, state)
        assertEquals(CalculatorListValue.MAX_LIST_LENGTH, CalculatorListMemory.value(CalculatorListName.L1).dimension)
        ListEditorController.handle(CalculatorCommand.Down, state)
        assertEquals(CalculatorListValue.MAX_LIST_LENGTH - 1, state.selectedRowIndex)
    }

    @Test
    fun storedCellsUseUpRandomNumbersAndRefusedOnesDoNot() {
        CalculatorListMemory.clear(CalculatorListName.L1)
        fun stored() = CalculatorListMemory.value(CalculatorListName.L1).values.map { it.real }
        val state = ListEditorState()
        fun type(text: String) {
            state.entry = text
            state.entryCursor = text.length
            ListEditorController.handle(CalculatorCommand.Enter, state)
        }
        repeat(2) { type("rand") }
        val cells = stored()
        assertEquals(2, cells.toSet().size, "Each cell draws its own number: $cells")

        ListEditorController.handle(CalculatorCommand.Up, state)
        ListEditorController.handle(CalculatorCommand.Up, state)
        val before = CalculatorRandomMemory.state
        listOf("rand(3)", "rand/0", "rand+", "i*rand").forEach {
            type(it)
            assertEquals(cells to before, stored() to CalculatorRandomMemory.state, it)
        }
        state.entry = ""
        ListEditorController.handle(CalculatorCommand.Up, state)
        assertTrue(ListEditorController.editingHeader(state))
        ListEditorController.handle(CalculatorCommand.Enter, state)
        type("{rand,rand,1/0}")
        assertEquals(cells to before, stored() to CalculatorRandomMemory.state, "A refused literal")
        type("{rand,rand,5}")
        val literal = stored()
        assertEquals(3, literal.toSet().size, "$literal")
        assertTrue(literal.none { it in cells } && CalculatorRandomMemory.state != before)
        CalculatorListMemory.clear(CalculatorListName.L1)
    }

    @Test
    fun listHeaderLoadsAndValidatesTheEditableLiteral() {
        CalculatorListMemory.set(
            CalculatorListName.L1,
            CalculatorListValue(listOf("2", "2", "2").map { CalculatorScalarValue(BigDecimal(it)) })
        )
        val state = ListEditorState()
        ListEditorController.handle(CalculatorCommand.Up, state)
        assertTrue(ListEditorController.editingHeader(state))
        assertEquals("{2,2,2}", state.entry)
        assertFalse(state.headerEntryLocked)

        ListEditorController.handle(CalculatorCommand.Clear, state)
        assertTrue(state.headerEntryLocked)
        assertEquals("", state.entry)
        state.entry = "{2,2,2}"

        ListEditorController.handle(CalculatorCommand.Enter, state)
        assertFalse(state.headerEntryLocked)
        ListEditorController.handle(CalculatorCommand.Enter, state)
        assertTrue(state.headerEntryLocked)
        state.entry = "{8,9"
        state.entryCursor = state.entry.length
        ListEditorController.handle(CalculatorCommand.CloseListLiteral, state)
        assertEquals("{8,9}", state.entry)
        state.entry = "{4,5}"
        ListEditorController.handle(CalculatorCommand.Enter, state)
        assertEquals("{4,5}", state.entry)
        ListEditorController.handle(CalculatorCommand.Enter, state)
        assertTrue(state.headerEntryLocked)
        state.entry = "{4,,5}"
        ListEditorController.handle(CalculatorCommand.Enter, state)
        assertEquals("{4,5}", state.entry)

        state.entry = ""
        ListEditorController.handle(CalculatorCommand.Enter, state)
        assertEquals(0, CalculatorListMemory.value(CalculatorListName.L1).dimension)
    }

    @Test
    fun headerInsertionCreatesAFiveCharacterBoundedNamedListToTheLeft() {
        val state = ListEditorState().also { it.selectedRowIndex = -1 }
        val controller = CalculatorController().also {
            it.state.view = CalculatorView.LIST_EDITOR
            it.state.listEditor = state
        }
        controller.dispatch(CalculatorInputEvent(CalculatorKey.SECOND))
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DELETE))
        assertEquals("_", ListEditorController.names(state).first())
        "ALPHAZ".forEach { character ->
            val variable = CalculatorVariable.fromSymbol(character)!!
            ListEditorController.handle(CalculatorCommand.InsertVariable(variable), state)
        }
        ListEditorController.handle(CalculatorCommand.Enter, state)

        assertEquals("ALPHA", ListEditorController.selectedName(state))
        assertEquals(0, CalculatorListMemory.value("ALPHA")!!.dimension)
        assertEquals("ALPHA", CalculatorListMemory.names().first())
    }

    @Test
    fun listEditorBackspaceHandlesCellsLockedHeadersAndNamedListCreationSafely() {
        CalculatorListMemory.set(
            CalculatorListName.L1,
            CalculatorListValue(listOf("10").map { CalculatorScalarValue(BigDecimal(it)) })
        )
        val state = ListEditorState()

        // Cell entry: token-aware Backspace at end; empty buffer does not touch committed cell.
        ListEditorController.handle(CalculatorCommand.Function("sin"), state)
        ListEditorController.handle(CalculatorCommand.Digit('5'), state)
        ListEditorController.handle(CalculatorCommand.Backspace, state)
        assertEquals("sin(", state.entry)
        ListEditorController.handle(CalculatorCommand.Backspace, state)
        assertEquals("", state.entry)
        ListEditorController.handle(CalculatorCommand.Backspace, state)
        assertEquals("10", CalculatorListMemory.value(CalculatorListName.L1).values.single().real.toPlainString())

        // Unlocked header ignores Backspace; locked header deletes before cursor distinct from forward Del.
        ListEditorController.handle(CalculatorCommand.Up, state)
        assertTrue(ListEditorController.editingHeader(state))
        assertEquals("{10}", state.entry)
        ListEditorController.handle(CalculatorCommand.Backspace, state)
        assertEquals("{10}", state.entry)
        ListEditorController.handle(CalculatorCommand.Enter, state) // lock header
        ListEditorController.handle(CalculatorCommand.Left, state) // before '}'
        ListEditorController.handle(CalculatorCommand.Backspace, state) // deletes '0'
        assertEquals("{1}", state.entry)
        assertEquals(2, state.entryCursor)
        ListEditorController.handle(CalculatorCommand.Delete, state) // forward Del deletes '}'
        assertEquals("{1", state.entry)
        ListEditorController.handle(CalculatorCommand.Clear, state)
        ListEditorController.handle(CalculatorCommand.Backspace, state) // cursor 0 boundary no-op
        assertEquals("", state.entry)

        // Named-list creation supports Backspace without crossing empty boundary.
        ListEditorController.beginNamedListCreation(state)
        ListEditorController.handle(CalculatorCommand.InsertVariable(CalculatorVariable.A), state)
        ListEditorController.handle(CalculatorCommand.InsertVariable(CalculatorVariable.B), state)
        ListEditorController.handle(CalculatorCommand.Backspace, state)
        assertEquals("A", state.pendingListName)
        ListEditorController.handle(CalculatorCommand.Backspace, state)
        ListEditorController.handle(CalculatorCommand.Backspace, state)
        assertEquals("", state.pendingListName)
    }

    @Test
    fun namedListReferencesDoNotCollideWithAlphaScalarVariables() {
        assertTrue(CalculatorListMemory.createNamed("A"))
        CalculatorListMemory.set(
            "A",
            CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal("8"))))
        )
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("3"))
        fun submit(expression: String): String {
            CalculatorDisplayMemory.appendMenuToken(expression)
            CalculatorDisplayMemory.submit()
            return CalculatorDisplayMemory.allSubmitted().last().result
        }

        assertEquals("3", submit("A"))
        assertEquals("{8}", submit("@A"))
    }

    @Test
    fun homeEvaluationDisplaysABuiltInListWithSpaceSeparatedElements() {
        CalculatorListMemory.set(
            CalculatorListName.L1,
            CalculatorListValue(listOf("8", "6").map { CalculatorScalarValue(BigDecimal(it)) })
        )
        CalculatorDisplayMemory.appendMenuToken("L1")
        CalculatorDisplayMemory.submit()

        assertEquals("{8 6}", CalculatorDisplayMemory.allSubmitted().last().result)
        CalculatorListMemory.clear(CalculatorListName.L1)
    }

    @Test
    fun homeEvaluationDisplaysAListLiteralWithScalarExpressions() {
        CalculatorDisplayMemory.appendMenuToken("{2+2,3*2}")
        CalculatorDisplayMemory.submit()

        assertEquals("{4 6}", CalculatorDisplayMemory.allSubmitted().last().result)
    }

    @Test
    fun homeEvaluationSupportsReviewedListOpsAndMath() {
        CalculatorListMemory.set(
            CalculatorListName.L1,
            CalculatorListValue(listOf("3", "1", "2").map { CalculatorScalarValue(BigDecimal(it)) })
        )
        fun submit(expression: String): String {
            CalculatorDisplayMemory.appendMenuToken(expression)
            CalculatorDisplayMemory.submit()
            return CalculatorDisplayMemory.allSubmitted().last().result
        }

        assertEquals("Done", submit("SortA(L1)"))
        assertEquals("{1 3 6}", submit("cumSum(L1)"))
        assertEquals("6", submit("sum(L1)"))
        assertEquals("2", submit("mean(L1)"))
        assertEquals("{2 3 4}", submit("seq(2,4)"))
        assertEquals("{1 4 9}", submit("seq(X^2,X,1,3)"))
        assertEquals("Done", submit("Fill(9,L1)"))
        assertEquals(listOf("9", "9", "9"), CalculatorListMemory.value(CalculatorListName.L1).values.map { it.real.toPlainString() })
        CalculatorListMemory.clear(CalculatorListName.L1)
    }

    @Test
    fun homeStoresTypedListsThroughPhysicalKeys() {
        val controller = CalculatorController()
        fun press(vararg keys: CalculatorKey) =
            keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun second(key: CalculatorKey) = press(CalculatorKey.SECOND, key)
        fun submitted(): Pair<String, String> {
            press(CalculatorKey.ENTER)
            return CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result }
        }
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("4"))
        CalculatorDisplayMemory.clearCurrent()

        // {(−)1,1/3,A}→L1 keeps the sign inside the brace and the unrounded quotient.
        second(CalculatorKey.OPEN_PARENTHESIS)
        press(CalculatorKey.NEGATIVE, CalculatorKey.DIGIT_1, CalculatorKey.COMMA)
        press(CalculatorKey.DIGIT_1, CalculatorKey.DIVIDE, CalculatorKey.DIGIT_3, CalculatorKey.COMMA)
        press(CalculatorKey.ALPHA, CalculatorKey.MATH)
        second(CalculatorKey.CLOSE_PARENTHESIS)
        press(CalculatorKey.STORE)
        second(CalculatorKey.DIGIT_1)
        assertEquals("{-1,1/3,A}->L1", submitted().first)
        val stored = CalculatorListMemory.value(CalculatorListName.L1).values.map { it.real }
        assertEquals(listOf(BigDecimal("-1"), BigDecimal("4")), listOf(stored[0], stored[2]))
        assertTrue(stored[1].precision() > 20)

        // A list-producing function, with X typed after commas, and a list-to-list copy.
        CalculatorDisplayMemory.appendMenuToken("seq(")
        press(CalculatorKey.VARIABLE, CalculatorKey.SQUARE, CalculatorKey.COMMA, CalculatorKey.VARIABLE)
        press(CalculatorKey.COMMA, CalculatorKey.DIGIT_1, CalculatorKey.COMMA, CalculatorKey.DIGIT_3)
        press(CalculatorKey.CLOSE_PARENTHESIS, CalculatorKey.STORE)
        second(CalculatorKey.DIGIT_2)
        press(CalculatorKey.ENTER)
        settle(controller)
        assertEquals("seq(X²,X,1,3)->L2" to "{1 4 9}", CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })
        assertTrue(CalculatorListMemory.createNamed("AB"))
        second(CalculatorKey.DIGIT_2)
        press(CalculatorKey.STORE)
        CalculatorDisplayMemory.appendMenuToken(CalculatorListMemory.referenceToken("AB"))
        assertEquals("L2->@AB" to "{1 4 9}", submitted())
        assertEquals(CalculatorListMemory.value("L2"), CalculatorListMemory.value("AB"))

        // An omitted function parenthesis before the arrow is still supplied.
        CalculatorDisplayMemory.appendMenuToken("cumSum(L2->L3")
        assertEquals("{1 5 14}", submitted().second)
        assertEquals(null, CalculatorDisplayMemory.allSubmitted().last().rawResult)
        CalculatorDisplayMemory.appendMenuToken("sum(L3)->B")
        assertEquals("20", submitted().second)

        reloadLists()
        assertEquals(stored, CalculatorListMemory.value(CalculatorListName.L1).values.map { it.real })
        assertEquals(listOf("1", "4", "9"), CalculatorListMemory.value("AB")?.values?.map { it.real.toPlainString() })
    }

    @Test
    fun reopenedListEditorShowsAndKeepsAListStoredFromHome() {
        val controller = CalculatorController()
        fun press(vararg keys: CalculatorKey) =
            keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun storeFromHome(expression: String) {
            press(CalculatorKey.SECOND, CalculatorKey.MODE)
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendMenuToken(expression)
            press(CalculatorKey.ENTER, CalculatorKey.STAT, CalculatorKey.ENTER)
        }
        storeFromHome("{4,5,6}->L1")
        press(CalculatorKey.UP)
        storeFromHome("{1,2,3,7}->L1")
        assertEquals("{1,2,3,7}", controller.state.listEditor?.entry)
        press(CalculatorKey.ENTER, CalculatorKey.ENTER)
        assertEquals("{1,2,3,7}", ListEditorController.listLiteral("L1"))

        // A row cursor beyond a shorter replacement moves to its first empty row.
        press(CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.DOWN)
        storeFromHome("{8}->L1")
        press(CalculatorKey.DIGIT_9, CalculatorKey.DECIMAL, CalculatorKey.ENTER)
        assertEquals("{8,9}", ListEditorController.listLiteral("L1").replace("9.", "9"))
    }

    @Test
    fun listSyntaxNeverFallsThroughToScalarsAndFailuresChangeNoStore() {
        fun list(vararg values: String) =
            CalculatorListValue(values.map { CalculatorScalarValue(BigDecimal(it)) })
        CalculatorListMemory.set(CalculatorListName.L1, list("3", "1", "2"))
        assertTrue(CalculatorListMemory.createNamed("A"))
        CalculatorListMemory.set("A", list("8"))
        CalculatorVariableMemory.set(CalculatorVariable.L, BigDecimal("7"))
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("5"))
        val lists = testConfig.resolve("mi84_calc_lists.txt")
        val scalars = testConfig.resolve("mi84_calc_scalar_variables.txt")
        val before = Files.readString(lists) to Files.readString(scalars)
        fun result(expression: String): String {
            CalculatorDisplayMemory.appendMenuToken(expression)
            val failure = CalculatorDisplayMemory.submit()
                ?: return CalculatorDisplayMemory.allSubmitted().last().result
            CalculatorDisplayMemory.quitFailedEntry()
            return failure.error.title
        }

        // Valid TI list expressions this engine has not implemented are reported as unsupported.
        listOf(
            "{1,2}->A", "L1->A", "L1►Rect", "piecewise(L1,1)", "nDeriv(L1X,X,1)", "L1*i"
        ).forEach { assertEquals("MI-84: LIST FORM", result(it), it) }
        // Malformed or wrongly typed list expressions are invalid instead.
        listOf(
            "{}->L1", "L6->L1", "{1,,2}", "{1,", "{1,2)", "@", "@1", "{1,2}->", "{1,2}->@", "{1,2}->@ABCDEF", "{1,2}->ABCDEF", "{1,2}->L1+1", "L1->L2->L3", "5->AB",
            "Fill(9,L1)->A", "Fill(9,L1)->L2", "Fill(9,L1)/0", "augment(Fill(9,L1),5)"
        ).forEach { assertEquals("ERROR: SYNTAX", result(it), it) }
        listOf(
            "5->L1", "sum(L1)->L1", "{L1,2}", "{L1*2}", "L1->L1(1)", "seq(L1,X,1,2)", "round(L1,L1)", "sum(5)", "augment(L1,5)"
        ).forEach { assertEquals("ERROR: DATA TYPE", result(it), it) }
        assertEquals("ERROR: ARGUMENT", result("cumSum(L1,2)"))
        assertEquals("ERROR: UNDEFINED", result("@NONE"))
        assertEquals("ERROR: DIVIDE BY 0", result("{1,1/0}->L1"))
        assertEquals(null, CalculatorDisplayMemory.evaluateRealForListEntry("Fill(9,L1)"))
        assertEquals(before, Files.readString(lists) to Files.readString(scalars))

        // Supported neighbours, including the scalar overloads that share a name, still work.
        assertEquals(
            listOf("{3 1 2}", "{8}", "3", "3", "4", "49", "5", "{3 1 2 8}"),
            listOf("L1", "@A", "max(L1)", "max(2,3)", "max(2,3)+1", "L*7", "A", "augment(L1,@A)").map(::result)
        )
    }

    private fun list(vararg values: String) = CalculatorListValue(values.map { CalculatorScalarValue(BigDecimal(it)) })

    private fun calculate(entry: String, work: CalculationWork = CalculationWork(CalculationWork.HOME_STEPS)): HomeOutcome =
        HomeCalculation(entry, CalculatorDisplayMemory.snapshot()).run(work)

    private fun shown(entry: String): String = when (val outcome = calculate(entry)) {
        is HomeOutcome.Succeeded -> outcome.result.display
        is HomeOutcome.Failed -> "${outcome.failure.error} ${(outcome.failure.location as? CalculatorErrorLocation.Entry)?.position}"
    }

    private fun assertShown(vararg expected: Pair<String, String>) {
        val wrong = expected.map { (entry, result) -> Triple(entry, result, shown(entry)) }.filter { it.second != it.third }
        assertEquals(emptyList(), wrong, "Entry, expected and actual result")
    }

    private fun settle(controller: CalculatorController) {
        val deadline = System.nanoTime() + 5_000_000_000L
        while (controller.state.calculation != null) {
            assertTrue(System.nanoTime() < deadline, "Still waiting")
            controller.tick()
            Thread.sleep(1)
        }
    }

    // Results were read from the simulator frames or follow by hand.
    @Test
    fun listsCalculateElementByElementInEveryOperandOrder() {
        CalculatorListMemory.set(CalculatorListName.L1, list("1", "2", "3"))
        CalculatorListMemory.set(CalculatorListName.L2, list("4", "5", "6"))
        assertTrue(CalculatorListMemory.createNamed("AB"))
        CalculatorListMemory.set("AB", list("10", "20", "30"))
        assertShown(
            "L1+10" to "{11 12 13}", "10+L1" to "{11 12 13}", "L1+L2" to "{5 7 9}", "L1-10" to "{-9 -8 -7}", "10-L1" to "{9 8 7}",
            "L2-L1" to "{3 3 3}", "-L1" to "{-1 -2 -3}", "L1*2" to "{2 4 6}", "2*L1" to "{2 4 6}", "2L1" to "{2 4 6}", "L1L2" to "{4 10 18}",
            "L1/2" to "{0.5 1 1.5}", "6/L1" to "{6 3 2}", "L2/L1" to "{4 2.5 2}", "frac(L1,2)" to "{1/2 1 3/2}", "L1^2" to "{1 4 9}",
            "2^L1" to "{2 4 8}", "L1^L2" to "{1 32 729}", "L1^-1*6" to "{6 3 2}", "-L1^2" to "{-1 -4 -9}", "L1!" to "{1 2 6}",
            "(L1)(2)" to "{2 4 6}", "{1,2}(3)" to "{3 6}", "2{1,2}3" to "{6 12}", "3@AB" to "{30 60 90}", "@ABL1" to "{10 40 90}",
            "L1>2" to "{0 0 1}", "2≥L1" to "{1 1 0}", "2=L1" to "{0 1 0}", "L1≠L2" to "{1 1 1}", "L1<L2" to "{1 1 1}", "L1≤2" to "{1 1 0}",
            "L1 and 0".replace(" and ", CalculatorSymbol.AND.storage) to "{0 0 0}", "(L1-1)${CalculatorSymbol.OR.storage}0" to "{0 1 1}",
            "L1${CalculatorSymbol.XOR.storage}(L1-1)" to "{1 0 0}", "not(L1-1)" to "{1 0 0}",
            "sqrt(L1^2)" to "{1 2 3}", "cubeRoot({8,27})" to "{2 3}", "root(2,{4,9})" to "{2 3}", "root({1,2},4)" to "{4 2}", "root({1,2},{4,9})" to "{4 3}",
            "nthRoot({4,9},2)" to "{2 3}", "10^(L1)" to "{10 100 1000}", "ln(e^(L1))" to "{1 2 3}", "log({1,100})" to "{0 2}",
            "logBASE({2,8},2)" to "{1 3}", "sin({0,π/2})" to "{0 1}", "abs({-2,2})" to "{2 2}", "round({1.26,2.34},1)" to "{1.3 2.3}",
            "iPart({1.5,-1.5})" to "{1 -1}", "fPart({1.5,-1.5})" to "{0.5 -0.5}", "int({1.5,-1.5})" to "{1 -2}",
            "5ℂL1" to "{5 10 10}", "L2ℙL1" to "{4 20 120}", "L2ℂ2" to "{6 10 15}", "nCr(5,L1)" to "{5 10 10}",
            "gcd({4,6},{6,9})" to "{2 3}", "lcm({4,6},10)" to "{20 30}", "remainder({7,8},3)" to "{1 2}", "remainder(7,{2,3})" to "{1 1}",
            "remainder({7,8},{4,5})" to "{3 3}", "max(L1,2)" to "{2 2 3}", "max(2,L1)" to "{2 2 3}", "min(L1,L2)" to "{1 2 3}", "min(2,L1)" to "{1 2 2}",
            "L1+L2+1" to "{6 8 10}", "(L1+L2)/2" to "{2.5 3.5 4.5}", "L1/3►Frac" to "{1/3 2/3 1}", "L1°-L1" to "{-0.9825467075 -1.965093415 -2.947640122}"
        )
        // List functions are ordinary operands, also around each other.
        assertShown(
            "sum(L1*L2)" to "32", "mean(L1^2)" to "4.666666667", "sum(L1)/L1(3)" to "2", "max(sum(L1),L1)" to "{6 6 6}", "dim(L1)*2" to "6",
            "sum(seq(X^2,X,1,5))/5" to "11", "2sum(L1)+sum(L2)" to "27", "dim([[1,2,3]])*2" to "{2 6}", "sum(dim([[1,2,3]])*2)" to "8",
            "max(max(L1,L2))" to "6", "seq(sum(L1*X),X,1,3)" to "{6 12 18}", "augment(L1*2,L2-1)" to "{2 4 6 3 4 5}", "cumSum(L1)+1" to "{2 4 7}",
            "{L1(1),sum(L2)}" to "{1 15}", "Σ(L1(X),X,1,3)" to "6", "sum(L1>1)" to "2", "sum(L1)►DMS" to "6°0'0\""
        )
        assertEquals(list("1", "2", "3"), CalculatorListMemory.value(CalculatorListName.L1))
    }

    @Test
    fun oneBadElementOrSizeFailsTheEntryAtItsPlace() {
        CalculatorListMemory.set(CalculatorListName.L1, list("1", "2", "3"))
        CalculatorListMemory.set(CalculatorListName.L3, list("1", "2"))
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, CalculatorMatrixValue(1, 1, listOf(BigDecimal.ONE)))
        val a = CalculatorMatrixName.A.storage
        val full = "seq(1,X,1,999)"
        assertShown(
            "L1+L3" to "DIMENSION_MISMATCH 5", "L1L3" to "DIMENSION_MISMATCH 4", "L1=L3" to "DIMENSION_MISMATCH 5", "max(L1,L3)" to "DIMENSION_MISMATCH 9",
            "1/(L1-2)" to "DIVISION_BY_ZERO 8", "ln({1,0})" to "DOMAIN 8", "(L1-5)!" to "DOMAIN 6", "sqrt({1,-1})" to "NONREAL_ANSWERS 12",
            "L4+1" to "INVALID_DIMENSION 4", "-L4" to "INVALID_DIMENSION 3", "sum(L4)" to "INVALID_DIMENSION 6", "stdDev({5})" to "DOMAIN 10",
            "L1+$a" to "DATA_TYPE 4", "${a}L1" to "DATA_TYPE 3", "L1=$a" to "DATA_TYPE 4", "L1ᵀ" to "DATA_TYPE 2", "det(L1)" to "DATA_TYPE 6", "[[L1]]" to "DATA_TYPE 4",
            "{1,L1*2}" to "DATA_TYPE 7", "L1+i" to "UNSUPPORTED_LIST 4", "augment($full,{1})" to "INVALID_DIMENSION 26", "seq(X,X,0,999)" to "INVALID_DIMENSION 13",
            "{${"1,".repeat(999)}1}" to "INVALID_DIMENSION 1999", "dim(augment($full,{1})-1)" to "INVALID_DIMENSION 30"
        )
        assertEquals(999, assertIs<CalculatorListValue>(assertIs<HomeOutcome.Succeeded>(calculate("$full*2")).result.value).dimension)
        assertEquals("999", shown("sum($full)"))
        // The same list cannot end where one number is stored or shown.
        assertShown("L1->rand" to "DATA_TYPE 4", "L1->L1(1)" to "DATA_TYPE 4", "L1->$a" to "DATA_TYPE 4", "L1►DMS" to "DATA_TYPE 2")
    }

    @Test
    fun listElementsAreNumbersInEveryRealField() {
        CalculatorListMemory.set(CalculatorListName.L1, list("1", "2", "3"))
        assertTrue(CalculatorListMemory.createNamed("AB"))
        CalculatorListMemory.set("AB", list("7", "8.5"))
        assertShown(
            "L1(2)" to "2", "5L1(2)" to "10", "L1(2)^2" to "4", "L1(1)L1(2)" to "2", "@AB(2)*2" to "17", "L1(L1(2)+1)" to "3", "L1(3" to "3",
            "{1,L1(2)}" to "{1 2}", "L1(0)" to "INVALID_DIMENSION 4", "L1(4)" to "INVALID_DIMENSION 4", "L1(1.5)" to "INVALID_DIMENSION 6",
            "L1(-1)" to "INVALID_DIMENSION 5", "L1(L1)" to "INVALID_DIMENSION 5", "L1(1,2)" to "ARGUMENT 6", "L1(i)" to "DATA_TYPE 4", "L4(1)" to "INVALID_DIMENSION 4",
            "L1()" to "SYNTAX 3", "L1(2)►DMS" to "2°0'0\""
        )
        // Y= and tables read elements and nested statistics; a whole list is no point.
        assertEquals(
            listOf(7.0, 12.0, null, null, null),
            listOf("L1(2)X+1", "sum(L1)X-6", "L1X", "L1(X)", "Y₂").map { CalculatorDisplayMemory.evaluateForGraph(it, if (it == "L1(X)") 4.0 else 3.0) }
        )
        assertEquals(20.0, CalculatorDisplayMemory.evaluateForWindow("5L1(2)+10"))
        assertEquals(BigDecimal("8.5"), CalculatorDisplayMemory.evaluateRealForListEntry("@AB(2)"))
        assertEquals(null, CalculatorDisplayMemory.evaluateRealForListEntry("L1*2"))

        // The list keys reach every entry line, and drawing a graph never sorts or fills a stored list.
        val session = CalculatorSession()
        val state = session.controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { session.controller.dispatch(CalculatorInputEvent(it)) }
        fun typeElement() = press(
            CalculatorKey.SECOND, CalculatorKey.DIGIT_1, CalculatorKey.OPEN_PARENTHESIS, CalculatorKey.DIGIT_3, CalculatorKey.CLOSE_PARENTHESIS
        )
        val window = (0..8).map(WindowSettingsMemory::value)
        press(CalculatorKey.WINDOW, CalculatorKey.CLEAR)
        typeElement()
        assertEquals("L1(3)", WindowSettingsMemory.value(0))
        WindowSettingsMemory.restore(window)
        press(CalculatorKey.SECOND, CalculatorKey.WINDOW, CalculatorKey.CLEAR)
        typeElement()
        assertEquals("L1(3)", TableSettingsMemory.value(0))
        press(CalculatorKey.CLEAR, CalculatorKey.DIGIT_0)
        press(CalculatorKey.STAT, CalculatorKey.ENTER, CalculatorKey.DOWN)
        typeElement()
        assertEquals("L1(3)", state.listEditor?.entry)
        press(CalculatorKey.ENTER)
        assertEquals(list("1", "3", "3"), CalculatorListMemory.value(CalculatorListName.L1))
        repeat(3) { press(CalculatorKey.UP) }
        val header = state.listEditor?.entry
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_1)
        assertEquals(header, state.listEditor?.entry)
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("sum(SortD(L1))", 1.0))
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("sum(Fill(X,L1))", 1.0))
        assertEquals(list("1", "3", "3"), CalculatorListMemory.value(CalculatorListName.L1))
    }

    @Test
    fun storingAnElementReplacesOrAddsOneAndIsAtomic() {
        CalculatorListMemory.set(CalculatorListName.L1, list("1", "2", "3"))
        assertTrue(CalculatorListMemory.createNamed("AB"))
        fun submit(entry: String): String {
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory(entry)
            val failure = CalculatorDisplayMemory.submit() ?: return CalculatorDisplayMemory.allSubmitted().last().result
            CalculatorDisplayMemory.quitFailedEntry()
            return failure.error.name
        }
        fun stored(name: String) = CalculatorListMemory.value(name)
        assertEquals("5" to list("1", "5", "3"), submit("5->L1(2)") to stored("L1"))
        assertEquals("9" to list("1", "5", "3", "9"), submit("9->L1(4)") to stored("L1"))
        assertEquals("9" to list("9"), submit("9->@AB(1)") to stored("AB"))
        assertEquals("6" to list("1", "5", "6", "9"), submit("2*3->L1(dim(L1)-1") to stored("L1"))
        // The element keeps all digits of the value.
        submit("1/3->L1(1)")
        assertTrue(checkNotNull(stored("L1")).values.first().real.precision() > 20)
        CalculatorListMemory.set(CalculatorListName.L1, list("1", "2", "3"))

        val random = CalculatorRandomMemory.state
        val before = Files.readString(testConfig.resolve("mi84_calc_lists.txt"))
        assertShown(
            "9->L1(5)" to "INVALID_DIMENSION 7", "9->L1(0)" to "INVALID_DIMENSION 7", "9->L1(1.5)" to "INVALID_DIMENSION 9", "9->L1(1,2)" to "ARGUMENT 9",
            "9->L1(L1)" to "INVALID_DIMENSION 8", "{1,2}->L1(1)" to "DATA_TYPE 7", "[[1]]->L1(1)" to "DATA_TYPE 7", "i->L1(1)" to "DATA_TYPE 3",
            "1/0->L1(1)" to "DIVISION_BY_ZERO 3", "9->L1(1)+1" to "SYNTAX 8", "9->L1(1/0)" to "DIVISION_BY_ZERO 9", "9->L1()" to "SYNTAX 6",
            "9->L1(sum(SortD(L1)))" to "SYNTAX 10", "9->@ABC(2)" to "INVALID_DIMENSION 9"
        )
        listOf("Fill(9,L1)+L4", "rand->L1(9)", "sum(SortD(L1))/0", "{rand,1/0}->L1", "rand->@NEW(2)", "rand->dim(L1)", "{rand,1}->A").forEach {
            assertIs<HomeOutcome.Failed>(calculate(it), it)
            submit(it)
        }
        assertEquals(random to before, CalculatorRandomMemory.state to Files.readString(testConfig.resolve("mi84_calc_lists.txt")))
        CalculatorListMemory.set(CalculatorListName.L1, CalculatorListValue(List(999) { CalculatorScalarValue(BigDecimal.ONE) }))
        assertEquals("INVALID_DIMENSION", submit("5->L1(1000)"))
        assertEquals("5" to 999, submit("5->L1(999)") to stored("L1")?.dimension)
    }

    @Test
    fun longListWorkIsCountedStoppedAndLeftToTheOtherThread() {
        val long = CalculatorListValue(List(999) { CalculatorScalarValue(BigDecimal(it + 1)) })
        CalculatorListMemory.set(CalculatorListName.L1, long)
        CalculatorListMemory.set(CalculatorListName.L2, list("1", "2"))
        fun isLong(entry: String) = HomeCalculation(entry, CalculatorDisplayMemory.snapshot()).mayTakeLong
        assertEquals(
            listOf(true, true, true, false, false),
            listOf("L1*2", "sum(L1)", "seq(X,X,1,2)", "L2*2", "L*1").map(::isLong)
        )
        fun failure(entry: String, work: CalculationWork) = assertIs<HomeOutcome.Failed>(calculate(entry, work), entry).failure.error
        assertIs<HomeOutcome.Succeeded>(calculate("L1*2", CalculationWork(1_010)))
        assertEquals(CalculatorError.WORK_LIMIT, failure("L1*2", CalculationWork(500)))
        assertEquals(CalculatorError.WORK_LIMIT, failure("sum(L1)", CalculationWork(500)))
        assertEquals(CalculatorError.BREAK, failure("L1*L1", CalculationWork(1_000_000).also(CalculationWork::stop)))

        // Clear ends a nested calculation of minutes, and its draws do not count.
        val controller = CalculatorSession().controller
        val random = CalculatorRandomMemory.state
        controller.dispatchCommand(CalculatorCommand.QuitToHome)
        CalculatorDisplayMemory.clearCurrent()
        YEqualsMemory.setEquation(0, "sum(seq(sum(L1XA),X,1,999))")
        YEqualsMemory.setEquation(1, "sum(seq(Y₁,A,1,999))")
        CalculatorDisplayMemory.appendRecalledHistory("sum(rand(9))+Y₂")
        controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
        assertTrue(controller.state.calculation != null)
        controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        settle(controller)
        assertEquals(CalculatorError.BREAK, controller.state.homeError?.failure?.error)
        assertEquals(
            listOf<Any?>(long, list("1", "2"), random),
            listOf(CalculatorListMemory.value("L1"), CalculatorListMemory.value("L2"), CalculatorRandomMemory.state)
        )
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        CalculatorDisplayMemory.clearCurrent()
        repeat(2) { YEqualsMemory.setEquation(it, "") }

        // Draws come from left to right, one for each element, whatever surrounds them.
        fun values(entry: String) = assertIs<HomeOutcome.Succeeded>(calculate(entry)).let { outcome ->
            (outcome.result.value as CalculatorListValue).values.map { it.real.toDouble() } to outcome.randomState
        }
        val (plain, after) = values("{rand,rand,rand,rand}")
        assertEquals(listOf(plain[0] * 2, plain[1] * 2) to plain.drop(2), values("augment(rand(2)*2,{rand,rand})").first.let { it.take(2) to it.drop(2) })
        assertEquals(after, values("rand(2)+rand(2)").second)
    }

    // Values were calculated by mpmath with 60 digits.
    @Test
    fun distributionsKeepTheirDigitsInTheMiddleAndFarOut() {
        val expected = mapOf(
            "normalpdf(0)" to 3.9894228040143269e-1, "normalpdf(2,1,3)" to 1.2579440923099772e-1,
            "normalpdf(37)" to 2.1200065515246056e-298, "normalcdf(0,1)" to 3.4134474606854295e-1,
            "normalcdf(-1,1)" to 6.826894921370859e-1, "normalcdf(5,1EE99)" to 2.866515718791939e-7,
            "normalcdf(8,1EE99)" to 6.2209605742717837e-16, "normalcdf(-1EE99,-10)" to 7.619853024160526e-24,
            "normalcdf(37,1EE99)" to 5.725571222524577e-300, "normalcdf(10,11)" to 7.6196619582030758e-24,
            "normalcdf(-.00000001,.00000001)" to 7.9788456080286538e-9, "normalcdf(1,0)" to -3.4134474606854295e-1,
            "normalcdf(95,1EE99,100,2)" to 9.9379033467422389e-1, "invNorm(.975)" to 1.9599639845400543,
            "invNorm(1EE-20)" to -9.262340089798407, "invNorm(1EE-300)" to -3.70470962993612e1,
            "invNorm(.500000001)" to 2.5066282746310007e-9, "invNorm(.95,100,15)" to 1.2467280440427209e2,
            "tpdf(1,5)" to 2.1967979735098058e-1, "tpdf(1,2.5)" to 2.0079596067092012e-1, "tpdf(0,1)" to 3.1830988618379066e-1,
            "tpdf(20,1000)" to 2.9088386712354777e-74, "tpdf(2,1EE6)" to 5.3991060997102185e-2, "tcdf(0,1,5)" to 3.1839126617543867e-1,
            "tcdf(10,1EE99,5)" to 8.5473787871481797e-5, "tcdf(-2,2,10)" to 9.2661196522925966e-1,
            "tcdf(3,1EE99,1)" to 1.0241638234956674e-1, "tcdf(6,1EE99,1000000)" to 9.8692490617721731e-10,
            "tcdf(-1EE99,-30,100)" to 4.1901662793441457e-52, "invT(.95,5)" to 2.0150483733330242, "invT(.9,2.5)" to 1.7302509288071766,
            "invT(1EE-12,3)" to -1.0331108244292486e4, "invT(.75,1)" to 1.0, "invT(.975,100000)" to 1.9599877075346097,
            "χ²pdf(3,4)" to 1.6734762011132238e-1, "χ²pdf(1,1)" to 2.4197072451914337e-1, "χ²pdf(1000,1000)" to 8.9191339347558891e-3,
            "χ²pdf(0,2)" to 5.0e-1, "χ²cdf(0,3,2)" to 7.7686983985157019e-1, "χ²cdf(50,1EE99,3)" to 7.9891792449514716e-11,
            "χ²cdf(0,.001,10)" to 2.6030818297031986e-19, "χ²cdf(0,500,1000)" to 4.0671656819990014e-44,
            "χ²cdf(100000,101000,100000)" to 4.8653645151797305e-1, "χ²cdf(1400,1EE99,2)" to 9.85967654375977e-305,
            "⒡pdf(1,5,6)" to 4.4505077818904217e-1, "⒡pdf(2.5,3,10)" to 9.2548171690495256e-2, "⒡pdf(0,2,3)" to 1.0,
            "⒡cdf(0,1,2,3)" to 5.3524199845510996e-1, "⒡cdf(50,1EE99,3,10)" to 2.5134704183840495e-6,
            "⒡cdf(0,.0001,10,4)" to 5.8508373975399008e-18, "⒡cdf(2,1EE99,1000,1000)" to 9.9600285327741744e-28,
            "binompdf(5,.3,2)" to 3.0870000000000002e-1, "binompdf(1000,.5,500)" to 2.5225018178360803e-2,
            "binompdf(1000,.001,20)" to 1.2734920889558035e-19, "binompdf(100000,.25,25000)" to 2.9134519607611349e-3,
            "binomcdf(5,.3,2)" to 8.3691999999999993e-1, "binomcdf(30,.5,19)" to 9.5063142664730549e-1,
            "binomcdf(1000,.5,400)" to 1.3642320780330093e-10, "binomcdf(1000,.9,700)" to 6.8233491078449022e-69,
            "poissonpdf(2,3)" to 1.804470443154836e-1, "poissonpdf(1000,1000)" to 1.2614611348721501e-2,
            "poissonpdf(3,100)" to 2.7494028058340021e-112, "poissoncdf(2,1)" to 4.0600584970983808e-1,
            "poissoncdf(100,50)" to 2.4015922356168158e-8, "poissoncdf(1000,700)" to 6.9330099017264146e-24,
            "geometpdf(.3,4)" to 1.0289999999999999e-1, "geometpdf(.01,5000)" to 1.5147389505030517e-24,
            "geometcdf(.3,2)" to 5.0999999999999996e-1, "geometcdf(1EE-9,3)" to 2.9999999970000002e-9
        )
        val wrong = expected.mapNotNull { (entry, value) ->
            val got = (calculate(entry) as? HomeOutcome.Succeeded)?.result?.value as? CalculatorScalarValue
            val error = got?.let { kotlin.math.abs(it.real.toDouble() / value - 1.0) } ?: 1.0
            "$entry: ${got?.real ?: shown(entry)} instead of $value".takeIf { error > 1.0e-12 }
        }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun distributionsAgreeWithEachOtherAndTheirInverses() {
        fun number(entry: String): Double =
            (assertIs<HomeOutcome.Succeeded>(calculate(entry), "$entry ${shown(entry)}").result.value as CalculatorScalarValue).real.toDouble()
        fun assertSame(left: String, right: String) {
            val (first, second) = number(left) to number(right)
            assertTrue(kotlin.math.abs(first - second) <= 2.0e-12 * kotlin.math.abs(second), "$left = $first, $right = $second")
        }
        // Mirrored limits, both parts of 1, and one family written as another.
        assertSame("normalcdf(-1EE99,-6)", "normalcdf(6,1EE99)")
        assertSame("tcdf(-3,-2,4.5)", "tcdf(2,3,4.5)")
        assertSame("normalcdf(-1EE99,1)+normalcdf(1,1EE99)", "1")
        assertSame("χ²cdf(0,9,7)+χ²cdf(9,1EE99,7)", "1")
        assertSame("⒡cdf(0,2,3,4)", "⒡cdf(.5,1EE99,4,3)")
        assertSame("tcdf(-2,2,9)", "⒡cdf(0,4,1,9)")
        assertSame("χ²cdf(4,1EE99,1)", "2*normalcdf(2,1EE99)")
        assertSame("tcdf(4,1EE99,1EE20)", "normalcdf(4,1EE99)")
        assertSame("tcdf(4,1EE99,1EE17)", "normalcdf(4,1EE99)")
        assertSame("poissoncdf(4.5,3)", "χ²cdf(9,1EE99,8)")
        assertSame("binompdf(1,.3,1)", "binomcdf(1,.7,0)")
        assertSame("normalcdf(3,7,5,2)", "-normalcdf(1,-1)")
        // Round trips. Further out the 14 digits of a value no longer decide 12 of its area.
        listOf("1EE-9", ".0001", ".02", ".49999", ".5", ".7").forEach { area ->
            assertSame("normalcdf(-1EE99,invNorm($area))", area)
            listOf(".4", "1", "3.5", "40", "1EE9").forEach { assertSame("tcdf(-1EE99,invT($area,$it),$it)", area) }
        }
        assertSame("invT(.00001,.05)", "-invT(.99999,.05)")
        assertSame("invNorm(.2,3,4,◨)", "invNorm(.8,3,4)")
        assertSame("invNorm(.2,3,4,◧)", "invNorm(.2,3,4)")
        listOf(0, 3, 6, 10).forEach { assertShown("invBinom(binomcdf(10,.4,$it),10,.4)" to "$it") }
    }

    /** Answers and errors are those of the simulator unless a line says otherwise. */
    @Test
    fun distributionsAcceptTheReferenceArgumentsAndNameEveryError() {
        CalculatorListMemory.set(CalculatorListName.L1, list("0", "1", "2"))
        assertShown(
            "binompdf(5,.3,2)=.3087" to "1", "normalcdf(-1EE99,1EE99)" to "1", "normalcdf(1,0)" to "-0.3413447461",
            "normalcdf(4,4)" to "0", "χ²cdf(-1,3,2)" to "0.7768698399", "χ²cdf(-5,-1,2)" to "0", "χ²cdf(3,1,2)" to "-0.3834004996",
            "⒡cdf(-1,1,2,3)" to "0.5352419985", "χ²pdf(-1,2)" to "0", "χ²pdf(0,3)" to "0", "⒡pdf(0,3,3)" to "0",
            "binompdf(5,.3,6)" to "0", "binompdf(5,.3,-1)" to "0", "binomcdf(5,.3,1.5)" to "0.52822", "binomcdf(5,.3,1EE99)" to "1",
            "binompdf(5,0,0)" to "1", "binompdf(5,1,5)" to "1", "binompdf(5,1,4)" to "0", "binomcdf(5,1,4)" to "0",
            "poissoncdf(2,1.5)" to "0.4060058497", "poissoncdf(2,-1)" to "0", "poissoncdf(2,1EE99)" to "1",
            "geometpdf(.3,0)" to "0", "geometpdf(0,1)" to "0", "geometpdf(1,1)" to "1", "geometpdf(1,2)" to "0",
            "geometcdf(.3,2.5)" to "0.51", "geometcdf(1,3)" to "1", "invNorm(0)" to "-1E99", "invNorm(1)" to "1E99",
            "invT(0,5)" to "-1E99", "invT(1,5)" to "1E99", "invT(.5,3)" to "0", "invNorm(.5)" to "0",
            "invBinom(.95,30,.5)" to "19", "invBinom(.5,5,0)" to "0",
            // The simulator never answered the next one.
            "invBinom(1,5,.5)" to "5"
        )
        // Lists where the reference takes them, and every count when it is left out.
        assertShown(
            "binompdf(2,.5)" to "{0.25 0.5 0.25}", "binomcdf(2,.5)" to "{0.25 0.75 1}", "binomcdf(2,.5,L1)" to "{0.25 0.75 1}",
            "geometcdf(.3,{1,2})" to "{0.3 0.51}", "geometpdf({.2,.3},1)" to "{0.2 0.3}", "sum(binompdf(9,.3))" to "1",
            "round(χ²pdf(1,{2,4}),3)" to "{0.303 0.152}", "dim(poissonpdf({2,3},1))" to "2", "tpdf({0,0},{1,1})*π" to "{1 1}",
            "invNorm(.95,0,1,◫)" to "{-1.959963985 1.959963985}", "invNorm(1,2,3,◫)" to "{-1E99 1E99}", "invNorm(0,2,3,◫)" to "{2 2}",
            "poissonpdf({2,3},{1,2,3})" to "DIMENSION_MISMATCH 24", "tpdf({},1)" to "INVALID_DIMENSION 9",
            "normalpdf(L1)" to "DATA_TYPE 12", "normalcdf(0,L1)" to "DATA_TYPE 14", "tcdf(0,L1,5)" to "DATA_TYPE 11",
            "χ²cdf(0,L1,2)" to "DATA_TYPE 12", "invNorm(L1)" to "DATA_TYPE 10", "invT(L1,5)" to "DATA_TYPE 9", "⒡pdf(L1,2,2)" to "DATA_TYPE 11",
            "⒡cdf(0,1,L1,2)" to "DATA_TYPE 13", "binompdf(L1,.3,1)" to "DATA_TYPE 16", "binompdf(5,L1,1)" to "DATA_TYPE 15",
            "invBinom(L1,5,.5)" to "DATA_TYPE 16", "normalpdf(i)" to "DATA_TYPE 11", "tpdf({1,i},2)" to "DATA_TYPE 12"
        )
        listOf(
            "normalpdf(0,1,-1)", "normalcdf(0,1,5,0)", "invNorm(1.5)", "invNorm(.5,1,0)", "invT(.9,0)", "tpdf(1,0)", "tcdf(0,1,-1)",
            "χ²pdf(0,1)", "χ²cdf(0,1,0)", "⒡pdf(0,1,3)", "⒡cdf(0,1,0,3)", "binompdf(5.5,.3,2)", "binompdf(5,.3,1.5)", "binompdf(5,1.1,2)",
            "binompdf(0,.5,0)", "binompdf(5,.3,{0,2.5})", "invBinom(0,5,.5)", "invBinom(1.2,5,.5)", "invBinom(.5,0,.5)", "poissonpdf(0,0)",
            "poissonpdf(2,1.5)", "geometpdf(.3,1.5)", "geometcdf(1.2,1)"
        ).forEach { assertShown(it to "DOMAIN ${it.length - 1}") }
        assertShown(
            "normalcdf(1)" to "ARGUMENT 11", "tpdf(1)" to "ARGUMENT 6", "binompdf(5,.3,2,1)" to "ARGUMENT 17", "normalpdf(1,2,3,4)" to "ARGUMENT 17",
            "invNorm(.9,◧)" to "ARGUMENT 12", "invNorm(.9,0,1,◧,2)" to "SYNTAX 16", "normalcdf(0,1,0,◧)" to "SYNTAX 16", "◧" to "SYNTAX 0",
            // Limits of MI-84.
            "binompdf(1EE17,.5,3)" to "UNSUPPORTED_VALUE 19", "⒡cdf(0,1,1EE16,3)" to "UNSUPPORTED_VALUE 16", "binompdf(999,.5)" to "INVALID_DIMENSION 15",
            "invT(1EE-300,.01)" to "RESULT_TOO_LARGE 16"
        )
    }

    @Test
    fun distributionWorkIsCountedStoppedAndLeftToTheOtherThread() {
        fun isLong(entry: String) = HomeCalculation(entry, CalculatorDisplayMemory.snapshot()).mayTakeLong
        assertEquals(listOf(true, true, false), listOf("χ²cdf(0,1,2)", "invT(.9,5)", "normalpdf(1)").map(::isLong))
        fun failure(entry: String, work: CalculationWork) = assertIs<HomeOutcome.Failed>(calculate(entry, work), entry).failure.error
        assertEquals(CalculatorError.WORK_LIMIT, failure("binomcdf(998,.5)", CalculationWork(900)))
        assertEquals(CalculatorError.WORK_LIMIT, failure("poissoncdf(1EE17,1EE17)", CalculationWork(100_000)))
        assertEquals(CalculatorError.BREAK, failure("poissoncdf(2,1)", CalculationWork(100_000).also(CalculationWork::stop)))
        // The limits of a table or graph value and of a window field leave room for ordinary sizes.
        listOf("binomcdf(998,.5)", "poissoncdf(1EE6,1EE6)", "invBinom(.7,100000,.4)")
            .forEach { assertIs<HomeOutcome.Succeeded>(calculate(it, CalculationWork(CalculationWork.SAMPLE_STEPS)), it) }
        listOf("invT(.9,5000)", "⒡cdf(0,1,300,300)", "invNorm(.001)")
            .forEach { assertIs<HomeOutcome.Succeeded>(calculate(it, CalculationWork(CalculationWork.FIELD_STEPS)), it) }
        assertTrue(listOf("binompdf(5,.3)", "invNorm(.9,0,1,◫)").all(CalculatorTokens::refersToList))
        assertFalse(listOf("binompdf(5,.3,X)", "invNorm(X,0,1,◨)").any(CalculatorTokens::refersToList))
    }

    @Test
    fun distributionFormsPasteTheCallThatMenuCatalogAndTypingWrite() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun type(text: String) = text.forEach {
            press(when (it) { '.' -> CalculatorKey.DECIMAL; '-' -> CalculatorKey.NEGATIVE; else -> CalculatorKey.valueOf("DIGIT_$it") })
        }
        fun choose(row: Int) {
            press(CalculatorKey.SECOND, CalculatorKey.VARS)
            repeat(row) { press(CalculatorKey.DOWN) }
            press(CalculatorKey.ENTER)
        }
        fun down(count: Int = 1) = repeat(count) { press(CalculatorKey.DOWN) }
        val form by lazy { state.distributionForm!! }
        fun rows() = form.lines.map { it.label + CalculatorTokens.readable(it.text) }
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()
        assertEquals("Done", submitted("STATWIZARD ON"))

        press(CalculatorKey.SECOND, CalculatorKey.VARS)
        val menu = state.compactMenu!!
        assertEquals(
            "1:normalpdf( 2:normalcdf( 3:invNorm( 4:invT( 5:tpdf( 6:tcdf( 7:χ²pdf( 8:χ²cdf( 9:Fpdf( 0:Fcdf( A:binompdf( B:binomcdf( " +
                "C:invBinom( D:poissonpdf( E:poissoncdf( F:geometpdf( G:geometcdf(",
            menu.selectedTab.items.joinToString(" ") { "${it.hotkey}:${it.label}" }
        )
        press(CalculatorKey.RIGHT)
        assertEquals(
            listOf("1:ShadeNorm(", "2:Shade_t(", "3:Shadeχ²(", "4:ShadeF(") to true,
            menu.selectedTab.items.map { "${it.hotkey}:${it.label}" } to menu.selectedTab.items.all { it.available }
        )
        press(CalculatorKey.CLEAR)

        // Every form has the reference's rows, and its call has the arguments its function takes.
        val forms = CalculatorFunction.distributions.mapIndexed { row, function ->
            choose(row)
            assertEquals(CalculatorView.DISTRIBUTION_FORM to function, state.view to form.function)
            rows().also { press(CalculatorKey.SECOND, CalculatorKey.MODE) }
        }
        assertEquals(
            listOf(
                "x value: μ:0 σ:1", "lower:-1E99 upper: μ:0 σ:1", "area: μ:0 σ:1 Tail:LEFT", "area: df:", "x value: df:", "lower:-1E99 upper: df:",
                "x value: df:", "lower:0 upper: df:", "x value: dfNumer: dfDenom:", "lower:0 upper: dfNumer: dfDenom:", "trials: p: x value:",
                "trials: p: x value:", "area: trials: p:", "μ: x value:", "μ: x value:", "p: x value:", "p: x value:"
            ),
            forms.map { it.joinToString(" ").replace("EE", "E") }
        )

        // The call joins the line that was begun. A missing box is asked for first.
        type("1"); press(CalculatorKey.ADD)
        choose(1)
        down(4); press(CalculatorKey.ENTER)
        assertEquals(1 to CalculatorView.DISTRIBUTION_FORM, form.selectedRow to state.view)
        type("2"); down(3); press(CalculatorKey.ENTER)
        assertEquals(CalculatorView.HOME to "1+normalcdf(-1EE99,2,0,1)", state.view to CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER); settle(controller)
        assertEquals("1.977249868", CalculatorDisplayMemory.allSubmitted().last().result)
        // Tail words; the boxes stay as they were.
        choose(2)
        type(".95"); down(3); press(CalculatorKey.RIGHT, CalculatorKey.ENTER, CalculatorKey.DOWN, CalculatorKey.ENTER)
        assertEquals("invNorm(.95,0,1,◫)" to "invNorm(.95,0,1,CENTER)", CalculatorDisplayMemory.current().let { it to CalculatorTokens.readable(it) })
        press(CalculatorKey.CLEAR)
        choose(2)
        assertEquals(listOf("area:.95", "μ:0", "σ:1", "Tail:CENTER"), rows())
        repeat(2) { press(CalculatorKey.CLEAR) }
        assertEquals(CalculatorView.HOME to "", state.view to CalculatorDisplayMemory.current())
        // The count of successes may stay empty.
        choose(10)
        type("2"); down(); type(".5"); down(2); press(CalculatorKey.ENTER, CalculatorKey.ENTER); settle(controller)
        assertEquals("binompdf(2,.5)" to "{0.25 0.5 0.25}", CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })

        // A box takes expressions, another distribution, lists and CATALOG names, but no command.
        choose(4)
        choose(0)
        type("0"); press(CalculatorKey.CLOSE_PARENTHESIS, CalculatorKey.DOWN)
        type("5"); press(CalculatorKey.DOWN)
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0, CalculatorKey.ENTER)
        assertTrue(state.catalog?.helpOpen == true, "Paste takes no text")
        repeat(2) { press(CalculatorKey.CLEAR) }
        press(CalculatorKey.ENTER)
        assertEquals("tpdf(normalpdf(0),5)", CalculatorDisplayMemory.current())
        // DEL removes a name whole, and RCL and ENTRY bring back the same text.
        repeat(12) { press(CalculatorKey.LEFT) }
        press(CalculatorKey.DELETE)
        assertEquals("0),5)", CalculatorDisplayMemory.current().takeLast(5))
        press(CalculatorKey.CLEAR)

        // A call that does not fit stays in its form with a reason, and the line stays as it was.
        val long = "1234567890".repeat(19)
        CalculatorDisplayMemory.appendRecalledHistory(long)
        choose(1)
        down(4); press(CalculatorKey.ENTER)
        assertEquals(CalculatorView.DISTRIBUTION_FORM to "Too long to paste.", state.view to form.message)
        assertEquals(long to listOf("lower:-1EE99", "upper:2", "μ:0", "σ:1"), CalculatorDisplayMemory.current() to rows())
        press(CalculatorKey.UP)
        assertEquals(null, form.message)
        press(CalculatorKey.Y_EQUALS)
        assertEquals(CalculatorView.Y_EQUALS to long, state.view to CalculatorDisplayMemory.current())
        press(CalculatorKey.CLEAR)

        // Y= takes it, an open template keeps its boxes under the form, and the graph sends it Home.
        choose(0)
        press(CalculatorKey.VARIABLE); down(3); press(CalculatorKey.ENTER)
        assertEquals(CalculatorView.Y_EQUALS to "normalpdf(X,0,1)", state.view to YEqualsMemory.equation(0))
        assertEquals(0.39894228040143, CalculatorDisplayMemory.evaluateForGraph("Y₁", 0.0))
        assertEquals(null, CalculatorDisplayMemory.evaluateForGraph("binompdf(5,.3)", 0.0))
        press(CalculatorKey.CLEAR, CalculatorKey.SECOND, CalculatorKey.MODE, CalculatorKey.CLEAR)
        press(CalculatorKey.MATH, CalculatorKey.DIGIT_8, CalculatorKey.VARIABLE)
        val template = state.template!!
        choose(0); type("3")
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertTrue(state.template === template && state.view == CalculatorView.HOME, "Clear uncovers the template")
        choose(0); type("3"); down(3); press(CalculatorKey.ENTER)
        assertEquals("normalpdf(3,0,1)" to true, template.active.text to (state.template === template))
        choose(0)
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        assertTrue(state.template == null && "normalpdf(3,0,1)" in CalculatorDisplayMemory.current(), "Quit keeps the template's text")
        CalculatorDisplayMemory.clearCurrent()
        press(CalculatorKey.GRAPH)
        choose(3)
        type(".5"); down(); type("3"); down(); press(CalculatorKey.ENTER)
        assertEquals(CalculatorView.HOME to "invT(.5,3)", state.view to CalculatorDisplayMemory.current())
        press(CalculatorKey.CLEAR)

        // STAT WIZARDS off, and CATALOG in either case, paste the name.
        assertEquals("Done", submitted("STATWIZARD OFF"))
        choose(8)
        assertEquals(CalculatorView.HOME to "⒡pdf(", state.view to CalculatorDisplayMemory.current())
        press(CalculatorKey.CLEAR)
        assertEquals("Done", submitted("STATWIZARD ON"))
        CalculatorFunction.distributions.forEach { function ->
            val entry = CalculatorCatalog.entries.single { it.name == function.display }
            assertEquals(net.amathboi.mi84mod.client.calculator.ui.CatalogAction.Paste(function.entryText), entry.action)
        }
        assertEquals("Fcdf(0,1,2,3)", CalculatorTokens.readable("⒡cdf(0,1,2,3)"))
    }

    // Areas are those of the functions above, texts and errors those of the simulator.
    @Test
    fun shadesTakeTheAreaOfTheirDistributionAndDrawInsideTheWindow() {
        fun shade(entry: String) = assertIs<DrawingChange.Add>(
            assertIs<HomeOutcome.Succeeded>(calculate(entry), "$entry ${shown(entry)}").also { assertEquals("Done", it.result.display) }.drawing
        ).shade
        listOf(
            "ShadeNorm(-1,1)" to "normalcdf(-1,1)", "ShadeNorm(95,1EE99,100,2)" to "normalcdf(95,1EE99,100,2)", "ShadeNorm(1,2,1" to "normalcdf(1,2,1)",
            "ShadeNorm(1,-1)" to "normalcdf(1,-1)", "ShadeNorm(37,1EE99)" to "normalcdf(37,1EE99)", "ShadeNorm(0,.001)" to "normalcdf(0,.001)",
            "Shade_t(-1,2,5)" to "tcdf(-1,2,5)", "Shadeχ²(2,6,4,14)" to "χ²cdf(2,6,4)", "ShadeF(1,2,5,10)" to "⒡cdf(1,2,5,10)"
        ).forEach { (command, function) ->
            val area = (assertIs<HomeOutcome.Succeeded>(calculate(function)).result.value as CalculatorScalarValue).real
            assertEquals(area, shade(command).area, command)
        }
        assertEquals(
            listOf(DrawingColor.BLUE, DrawingColor.RED, DrawingColor.DARKGRAY),
            listOf("ShadeNorm(0,1,0,1)", "ShadeNorm(0,1,0,1,11)", "Shade_t(0,1,5,24)").map { shade(it).color }
        )
        fun results(entry: String) = shade(entry).results().joinToString("|") { "${it.first} ${it.second}".trim() }
        assertEquals(
            listOf(
                "Area=0.68269|low=-1 up=1", "Area=-0.6827|low=1 up=-1", "Area=0.76742 df=5|low=-1 up=2", "Area=0.53661 df=4|low=2 up=6",
                "Area=0.30092|low=1 up=2", "Area=2.87E-7|low=5 up=1E99", "Area=3.99E-4|low=0 up=0.001", "Area=0.0214|low=2 up=3"
            ),
            listOf(
                "ShadeNorm(-1,1)", "ShadeNorm(1,-1)", "Shade_t(-1,2,5)", "Shadeχ²(2,6,4)", "ShadeF(1,2,5,10)", "ShadeNorm(5,1EE99)", "ShadeNorm(0,.001)",
                "ShadeNorm(2,3)"
            ).map(::results)
        )

        // The curve is the density of the same arguments, also where these are huge or tiny.
        listOf("0,1", "-1EE99,2", "3,1EE-9", "1234567,.000000025").forEach { shape ->
            val expected = CalculatorDisplayMemory.evaluateForGraph("normalpdf(X,$shape)", 3.0)
            assertTrue(expected != null)
            assertEquals(expected, CalculatorDisplayMemory.evaluateForGraph(shade("ShadeNorm(0,1,$shape)").curve, 3.0), shape)
        }
        assertEquals("⒡pdf(X,5,10)", shade("ShadeF(1,2,5,10)").curve)

        // Columns from 0 to 100 over -10 to 10; everything outside is left out and a narrow interval keeps one.
        val window = GraphWindow(-10.0, 10.0, 1.0, -1.0, 1.0, 1.0, 1)
        fun columns(entry: String) = shade(entry).columns(window, 100)
        assertEquals(
            listOf(45..55, 45..55, 0..50, 50..100, 0..100, 50..50, 100..100, null, null),
            listOf(
                "ShadeNorm(-1,1)", "ShadeNorm(1,-1)", "ShadeNorm(-1EE99,0)", "ShadeNorm(0,11)", "ShadeNorm(-1EE99,1EE99)", "ShadeNorm(0,.001)",
                "ShadeNorm(10,20)", "ShadeNorm(10.1,1EE99)", "ShadeNorm(-1EE99,-11)"
            ).map(::columns)
        )
        assertEquals(listOf(0.0, 0.0005, 0.001), listOf(-1.0, 0.0005, 0.2).map(shade("ShadeNorm(.001,0)")::inside))

        CalculatorListMemory.set(CalculatorListName.L1, list("0", "1"))
        assertShown(
            "ShadeNorm(1)" to "ARGUMENT 11", "ShadeNorm(0,1,0,1,10,1)" to "ARGUMENT 22", "Shade_t(0,1)" to "ARGUMENT 11", "ShadeF(0,1,2)" to "ARGUMENT 12",
            "ShadeNorm(0,1,0,0)" to "DOMAIN 17", "Shade_t(0,1,0)" to "DOMAIN 13", "Shadeχ²(0,1,-1)" to "DOMAIN 14", "ShadeNorm(0,1,0,1,9)" to "DOMAIN 18",
            "ShadeNorm(0,1,0,1,25)" to "DOMAIN 18", "ShadeNorm(0,1,0,1,10.5)" to "DOMAIN 18", "ShadeNorm(L1,2)" to "DATA_TYPE 12", "ShadeNorm(0,i)" to "DATA_TYPE 13",
            "1+ShadeNorm(0,1)" to "SYNTAX 2", "ShadeNorm(0,1)+1" to "SYNTAX 14", "ShadeNorm(" to "SYNTAX 10", "ShadeNorm(0,,1)" to "SYNTAX 12",
            "ClrDraw" to "Done", "ClrDraw1" to "SYNTAX 7", "1+ClrDraw" to "SYNTAX 2", "ShadeNorm(1/0,1)" to "DIVISION_BY_ZERO 13"
        )
        assertEquals(DrawingChange.Clear, assertIs<HomeOutcome.Succeeded>(calculate("ClrDraw")).drawing)

        // It is left to the other thread and counts its steps, and a stopped or refused one draws nothing.
        assertTrue(HomeCalculation("ShadeNorm(0,1)", CalculatorDisplayMemory.snapshot()).mayTakeLong)
        fun failure(work: CalculationWork) = assertIs<HomeOutcome.Failed>(calculate("Shadeχ²(0,1EE17,1EE17)", work)).failure.error
        assertEquals(CalculatorError.WORK_LIMIT, failure(CalculationWork(1_000)))
        assertEquals(CalculatorError.BREAK, failure(CalculationWork(1_000).also(CalculationWork::stop)))
    }

    @Test
    fun drawingsStayUntilTheirGraphChangesOrClrDrawErasesThem() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun quit() = press(CalculatorKey.SECOND, CalculatorKey.MODE)
        fun enter(entry: String) {
            quit()
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory(entry)
            press(CalculatorKey.ENTER)
            settle(controller)
        }
        fun drawn() = Triple(state.view, state.drawings.shades.size, state.drawings.newest?.lower?.toInt())
        fun last() = CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result }
        ModeSettingsMemory.select(ModeRow.STAT_WIZARDS, "On")
        assertTrue(WindowSettingsMemory.setGraphWindow("-3", "3", "1", "-.1", ".5", "1"))
        val window = WindowSettingsMemory.snapshot()
        YEqualsMemory.setEquation(0, "X^2")

        // Each adds to the last one and shows its own results until the graph is opened again.
        enter("ShadeNorm(-1,1)")
        assertEquals(Triple(CalculatorView.GRAPH, 1, -1), drawn())
        assertEquals("ShadeNorm(-1,1)" to "Done", last())
        enter("Shade_t(2,3,5)")
        assertEquals(Triple(CalculatorView.GRAPH, 2, 2), drawn())
        press(CalculatorKey.GRAPH)
        assertEquals(Triple(CalculatorView.GRAPH, 2, null), drawn())
        enter("ShadeNorm(0,1)")
        press(CalculatorKey.TRACE)
        assertEquals(Triple(CalculatorView.GRAPH, 3, null), drawn())
        assertEquals(window, WindowSettingsMemory.snapshot(), "A shade never moves the window")

        // An error, a stop and Y= leave them alone; MODE only does if the angle unit stays.
        enter("ShadeNorm(0,1,0,0)")
        assertEquals(CalculatorError.DOMAIN, state.homeError?.failure?.error)
        press(CalculatorKey.DIGIT_2)
        assertEquals("ShadeNorm(0,1,0,0)".length - 1, CalculatorDisplayMemory.cursorPosition())
        CalculatorDisplayMemory.clearCurrent()
        CalculatorDisplayMemory.appendRecalledHistory("Shadeχ²(0,1EE17,1EE17)")
        stoppedBeforeItRuns { press(CalculatorKey.ENTER, CalculatorKey.CLEAR) }
        settle(controller)
        assertEquals(CalculatorError.BREAK, state.homeError?.failure?.error)
        press(CalculatorKey.DIGIT_1)
        YEqualsMemory.setEquation(1, "X")
        press(CalculatorKey.MODE, CalculatorKey.GRAPH)
        assertEquals(Triple(CalculatorView.GRAPH, 3, null), drawn())
        setModes(angle = 0)
        press(CalculatorKey.GRAPH)
        assertEquals(Triple(CalculatorView.GRAPH, 0, null), drawn())
        setModes()

        // Another window erases them, whether WINDOW or ZOOM made it, and also before the next one is drawn.
        enter("ShadeNorm(-1,1)")
        press(CalculatorKey.ZOOM, CalculatorKey.DIGIT_6)
        assertEquals(Triple(CalculatorView.GRAPH, 0, null), drawn())
        enter("ShadeNorm(-1,1)")
        assertTrue(WindowSettingsMemory.setGraphWindow("-4", "4", "1", "-.1", ".5", "1"))
        enter("ShadeNorm(0,1)")
        assertEquals(Triple(CalculatorView.GRAPH, 1, 0), drawn())

        // ClrDraw answers on Home and changes nothing else.
        val before = WindowSettingsMemory.snapshot()
        enter("ClrDraw")
        assertEquals(Triple(CalculatorView.HOME, 0, null), drawn())
        assertEquals(("ClrDraw" to "Done") to listOf("X^2", "X"), last() to listOf(0, 1).map(YEqualsMemory::equation))
        assertEquals(before, WindowSettingsMemory.snapshot())
        repeat(CalculatorDrawings.MAXIMUM + 2) { enter("ShadeNorm($it,99)") }
        assertEquals(CalculatorDrawings.MAXIMUM to 2, state.drawings.shades.size to state.drawings.shades.first().lower.toInt())

        // The curve comes from the counted graph work of the other thread.
        val curve = (state.drawings.shades.last() as DistributionShade).curve
        assertTrue(CalculatorDisplayMemory.readInBackground(curve, 0.5).pending)
        val deadline = System.nanoTime() + 5_000_000_000L
        while (CalculatorDisplayMemory.readInBackground(curve, 0.5).pending) {
            assertTrue(System.nanoTime() < deadline, "Still waiting")
            controller.tick()
            Thread.sleep(1)
        }
        assertEquals(0.35206532676430, CalculatorDisplayMemory.readInBackground(curve, 0.5).value!!, 1e-13)
        YEqualsMemory.setEquation(0, ""); YEqualsMemory.setEquation(1, "")
    }

    @Test
    fun shadeFormsRunTheCommandAndCatalogOrWizardsOffPasteIt() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun down(count: Int = 1) = repeat(count) { press(CalculatorKey.DOWN) }
        fun choose(row: Int) {
            press(CalculatorKey.SECOND, CalculatorKey.VARS, CalculatorKey.RIGHT)
            press(CalculatorKey.valueOf("DIGIT_$row"))
        }
        val form by lazy { state.distributionForm!! }
        fun rows() = form.lines.joinToString(" ") { it.label + CalculatorTokens.readable(it.text) } + " " + form.action
        fun last() = CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result }
        ModeSettingsMemory.select(ModeRow.STAT_WIZARDS, "On")
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()
        CalculatorDisplayMemory.appendRecalledHistory("12+")
        assertEquals(
            listOf(
                "ShadeNorm lower:-1E99 upper: μ:0 σ:1 Color:BLUE Draw", "Shade_t lower:-1E99 upper: df: Color:BLUE Draw",
                "Shadeχ² lower:0 upper: df: Color:BLUE Draw", "ShadeF lower:0 upper: dfNumer: dfDenom: Color:BLUE Draw"
            ),
            (1..4).map { row ->
                choose(row)
                "${form.title} ${rows()}".replace("EE", "E").also { press(CalculatorKey.SECOND, CalculatorKey.MODE) }
            }
        )

        // Draw asks for the empty box, then runs the command and leaves the line it lay over alone.
        choose(1)
        down(5); press(CalculatorKey.ENTER)
        assertEquals(1 to CalculatorView.DISTRIBUTION_FORM, form.selectedRow to state.view)
        press(CalculatorKey.DIGIT_2); down(3); press(CalculatorKey.RIGHT, CalculatorKey.ENTER, CalculatorKey.ENTER); settle(controller)
        assertEquals(CalculatorView.GRAPH to DrawingColor.RED, state.view to state.drawings.newest?.color)
        assertEquals("ShadeNorm(-1EE99,2,0,1,11)" to "Done", last())
        assertEquals("12+", CalculatorDisplayMemory.current())
        // The boxes and the color stay, and the colors go round.
        choose(1)
        assertEquals("lower:-1E99 upper:2 μ:0 σ:1 Color:RED Draw", rows().replace("EE", "E"))
        down(4); press(CalculatorKey.LEFT, CalculatorKey.LEFT)
        assertEquals("DARKGRAY", form.selectedLine?.text)

        // A refused command draws nothing. Goto shows it on Home, and Quit records it.
        press(CalculatorKey.UP, CalculatorKey.CLEAR, CalculatorKey.DIGIT_0); down(2); press(CalculatorKey.ENTER); settle(controller)
        assertEquals(CalculatorError.DOMAIN to 1, state.homeError?.failure?.error to state.drawings.shades.size)
        press(CalculatorKey.DIGIT_2)
        assertEquals(Triple(CalculatorView.HOME, "ShadeNorm(-1EE99,2,0,0,24)", 25), Triple(state.view, CalculatorDisplayMemory.current(), CalculatorDisplayMemory.cursorPosition()))
        press(CalculatorKey.CLEAR)

        // A command longer than Home's line stays in its form with a reason.
        choose(1)
        down(); press(CalculatorKey.CLEAR); repeat(180) { press(CalculatorKey.DIGIT_9) }
        down(4); press(CalculatorKey.ENTER)
        assertEquals(CalculatorView.DISTRIBUTION_FORM to "Too long for Home.", state.view to form.message)
        // Clear during the calculation breaks it off without a drawing.
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        choose(3)
        repeat(2) {
            down()
            press(CalculatorKey.DIGIT_1, CalculatorKey.SECOND, CalculatorKey.COMMA, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_7)
        }
        down(2)
        stoppedBeforeItRuns { press(CalculatorKey.ENTER, CalculatorKey.CLEAR) }
        settle(controller)
        assertEquals(CalculatorError.BREAK to 1, state.homeError?.failure?.error to state.drawings.shades.size)
        press(CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.HOME to "Error", state.view to last().second)

        // From Y= and from another form it opens too, because it needs no line there.
        press(CalculatorKey.Y_EQUALS)
        choose(2)
        assertEquals(CalculatorView.DISTRIBUTION_FORM to CalculatorFunction.SHADE_T, state.view to form.function)
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        assertEquals(CalculatorView.Y_EQUALS, state.view)
        press(CalculatorKey.SECOND, CalculatorKey.VARS, CalculatorKey.DIGIT_1)
        choose(2)
        assertEquals(CalculatorView.DISTRIBUTION_FORM to CalculatorFunction.SHADE_T, state.view to form.function)
        press(CalculatorKey.SECOND, CalculatorKey.MODE)

        // The name alone is pasted with the wizards off, and from CATALOG; only Home takes it.
        ModeSettingsMemory.select(ModeRow.STAT_WIZARDS, "Off")
        choose(3)
        assertEquals(CalculatorView.HOME to "Shadeχ²(", state.view to CalculatorDisplayMemory.current())
        press(CalculatorKey.LEFT)
        assertEquals(0, CalculatorDisplayMemory.cursorPosition())
        press(CalculatorKey.CLEAR, CalculatorKey.Y_EQUALS)
        val equation = YEqualsMemory.equation(YEqualsMemory.selectedIndex)
        choose(3)
        assertEquals(equation, YEqualsMemory.equation(YEqualsMemory.selectedIndex))
        press(CalculatorKey.GRAPH)
        choose(4)
        assertEquals(CalculatorView.HOME to "ShadeF(", state.view to CalculatorDisplayMemory.current())
        ModeSettingsMemory.select(ModeRow.STAT_WIZARDS, "On")
        (CalculatorFunction.shades.keys + CalculatorSymbol.CLEAR_DRAWINGS).forEach { token ->
            press(CalculatorKey.CLEAR, CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
            state.catalog!!.move(CalculatorCatalog.entries.indexOfFirst { it.name == token.display })
            press(CalculatorKey.ENTER)
            assertEquals(token.entryText, CalculatorDisplayMemory.current())
        }
        press(CalculatorKey.ENTER)
        assertEquals(("ClrDraw" to "Done") to 0, last() to state.drawings.shades.size)
    }

    // Results are from the simulator frames or follow by hand.
    @Test
    fun listCommandsAnswerDoneAndChangeEveryTargetOrNone() {
        fun submit(entry: String): String {
            CalculatorDisplayMemory.appendRecalledHistory(entry)
            val failure = CalculatorDisplayMemory.submit() ?: return CalculatorDisplayMemory.allSubmitted().last().result
            CalculatorDisplayMemory.quitFailedEntry()
            return failure.error.name
        }
        fun stored(vararg names: String) = names.map(CalculatorListMemory::value)
        CalculatorListMemory.set(CalculatorListName.L1, list("3", "1", "2", "1"))
        CalculatorListMemory.set(CalculatorListName.L2, list("30", "10", "20", "11"))
        CalculatorListMemory.set(CalculatorListName.L3, list("1", "2"))
        assertTrue(CalculatorListMemory.createNamed("AB"))
        CalculatorListMemory.set("AB", list("5", "6"))
        assertEquals("7", submit("7"))
        assertEquals("Done", submit("SortA(L1,L2"))
        assertEquals(listOf(list("1", "1", "2", "3"), list("10", "11", "20", "30")), stored("L1", "L2"))
        assertEquals("Done", submit("SortD(L2,L1)"))
        assertEquals(listOf(list("3", "2", "1", "1"), list("30", "20", "11", "10")), stored("L1", "L2"))
        assertEquals("Done", submit("SortD(@AB,@AB)"))
        assertEquals("Done", submit("Fill(1/4,L3)"))
        assertEquals(listOf(list("6", "5"), list("0.25", "0.25")), stored("AB", "L3"))
        assertEquals("Done", submit("ClrList L1,@AB,@NONE"))
        assertEquals(listOf(list(), list(), null), stored("L1", "AB", "NONE"))
        assertEquals("7", submit("Ans"), "Done is no answer")

        CalculatorListMemory.set(CalculatorListName.L1, list("3", "1", "2"))
        val before = Files.readString(testConfig.resolve("mi84_calc_lists.txt")) to CalculatorRandomMemory.state
        val failures = listOf(
            "SortA(L1,L3)" to "DIMENSION_MISMATCH 11", "SortA(L1,@NONE)" to "UNDEFINED 9", "SortA(L4)" to "INVALID_DIMENSION 6", "SortA({3,1})" to "SYNTAX 6",
            "SortA(L1+1)" to "SYNTAX 6", "SortA()" to "SYNTAX 6", "SortA(L1,)" to "SYNTAX 9", "SortA(L1)+1" to "SYNTAX 9", "1+SortA(L1)" to "SYNTAX 2",
            "SortA(L1)->L2" to "SYNTAX 0", "SortA(L1,A)" to "SYNTAX 9", "SortA(L1" + "))" to "SYNTAX 9", "SortA(L1," to "SYNTAX 9",
            "Fill(rand,@NONE)" to "UNDEFINED 10", "Fill(rand,L4)" to "INVALID_DIMENSION 10", "Fill({1,2},L1)" to "DATA_TYPE 10", "Fill(1,2)" to "SYNTAX 7",
            "Fill(1/0,L1)" to "DIVISION_BY_ZERO 8", "Fill(1)" to "ARGUMENT 6", "Fill(1,L1,L2)" to "ARGUMENT 12", "Fill(i,L1)" to "UNSUPPORTED_LIST 6",
            "ClrList " to "SYNTAX 8", "ClrList L1," to "SYNTAX 11", "ClrList {1,2}" to "SYNTAX 8", "ClrList L1,L2+1" to "SYNTAX 11", "ClrList L1->L2" to "SYNTAX 0",
            "ClrList L1,5" to "SYNTAX 11", "1ClrList L1" to "SYNTAX 1"
        )
        assertShown(*failures.toTypedArray())
        failures.forEach { (entry, _) -> submit(entry) }
        assertEquals("7", submit("Ans"))
        val stopped = CalculationWork(1_000_000).also(CalculationWork::stop)
        assertEquals(CalculatorError.BREAK, assertIs<HomeOutcome.Failed>(calculate("SortA(L1,L2)", stopped)).failure.error)
        assertEquals(CalculatorError.WORK_LIMIT, assertIs<HomeOutcome.Failed>(calculate("SortA(L1,L1)", CalculationWork(5))).failure.error)
        assertEquals(before, Files.readString(testConfig.resolve("mi84_calc_lists.txt")) to CalculatorRandomMemory.state)
        assertEquals("Done", submit("Fill(rand,L1)"))
        assertTrue(CalculatorRandomMemory.state != before.second)
        assertEquals(1, stored("L1").single()!!.values.distinct().size, "One draw fills the list")
    }

    @Test
    fun rangesAndFrequenciesFollowTheReferenceAndPointAtTheCall() {
        CalculatorListMemory.set(CalculatorListName.L1, list("1", "2", "3"))
        CalculatorListMemory.set(CalculatorListName.L2, list("1", "1", "2"))
        CalculatorListMemory.set(CalculatorListName.L3, list("0", "0", "0"))
        assertShown(
            "sum(L1,2,3)" to "5", "sum(L1,2)" to "5", "sum(L1,1,1)" to "1", "prod(L1,2,3)" to "6", "prod(L1,3)" to "3", "sum(L1,1,dim(L1)-1)*2" to "6",
            "mean(L1,L2)" to "2.25", "mean(L1,{0,1,1})" to "2.5", "mean(L1,{.5,.5,1})" to "2.25", "median(L1,L2)" to "2.5", "median(L1,{.5,.5,1})" to "2.5",
            "median({3,1,2},{1,3,1})" to "1", "median({1,9,5},{1,1,0})" to "5", "median(L1,{0,0,2})" to "3",
            // 1, 2, 3, 3: mean 9/4, and the squares 25/16, 1/16, 9/16, 9/16 add up to 11/4, which three divides.
            "variance(L1,L2)" to "0.9166666667", "stdDev(L1,L2)" to "0.9574271078", "variance({1,2},{0,2})" to "0", "stdDev({2,4,4,4,5,5,7,9})^2*7" to "32",
            "variance({1,2,3,4})" to "1.666666667", "mean({1,2},{2,2})" to "1.5"
        )
        assertShown(
            "sum(L1,0)" to "DOMAIN 8", "sum(L1,1.5)" to "DOMAIN 10", "sum(L1,1,1.5)" to "DOMAIN 12", "sum(L1,3,2)" to "INVALID_DIMENSION 10",
            "sum(L1,4)" to "INVALID_DIMENSION 8", "prod(L1,1,4)" to "INVALID_DIMENSION 11", "sum(L1,L2)" to "DATA_TYPE 9", "sum(L1,1,2,3)" to "ARGUMENT 12",
            "mean(L1,{1,2})" to "DIMENSION_MISMATCH 13", "mean(L1,2)" to "DATA_TYPE 9", "mean(L1,L2,L2)" to "ARGUMENT 13", "mean(L1,{1,-1,1})" to "STAT 16",
            "mean(L1,L3)" to "DIVISION_BY_ZERO 10", "median(L1,L3)" to "STAT 12", "median(L1,{1,-1,1})" to "DOMAIN 18", "stdDev(L1,L3)" to "DIVISION_BY_ZERO 12",
            "variance(L1,{1,-1,1})" to "STAT 20", "stdDev(L1,{.5,.5,1})" to "DOMAIN 19", "variance({1,2},{1,0})" to "DOMAIN 20", "variance({5})" to "DOMAIN 12",
            "mean(L4,L4)" to "INVALID_DIMENSION 10", "mean({1},{i})" to "UNSUPPORTED_LIST 12"
        )
        // The root keeps the digits of sqrt(, where it was once cut to 14 decimals.
        fun real(entry: String) = (assertIs<HomeOutcome.Succeeded>(calculate(entry)).result.value as CalculatorScalarValue).real
        assertEquals(real("sqrt(variance(L1,L2))"), real("stdDev(L1,L2)"))
        assertEquals("0.9574271077563381", real("stdDev(L1,L2)").toPlainString())
        assertEquals("1.2909944487358056E-20", real("stdDev({1EE-20,2EE-20,3EE-20,4EE-20})").toString())
        assertEquals("1", shown("stdDev({1EE-10,2EE-10,3EE-10})/1EE-10"))
    }

    @Test
    fun storesResizeAndCreateListsThatSurviveARestart() {
        fun submit(entry: String): String {
            CalculatorDisplayMemory.appendRecalledHistory(entry)
            val failure = CalculatorDisplayMemory.submit() ?: return CalculatorDisplayMemory.allSubmitted().last().result
            CalculatorDisplayMemory.quitFailedEntry()
            return failure.error.name
        }
        fun stored(name: String) = CalculatorListMemory.value(name)
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("4"))
        CalculatorListMemory.set(CalculatorListName.L1, list("1", "2", "3"))
        assertEquals("5" to list("1", "2", "3", "0", "0"), submit("5->dim(L1)") to stored("L1"))
        assertEquals("5", submit("Ans"))
        assertEquals("2" to list("1", "2"), submit("2->dim(L1") to stored("L1"))
        assertEquals("0" to list(), submit("0->dim(L1)") to stored("L1"))
        assertEquals("999" to 999, submit("999->dim(L1)") to stored("L1")?.dimension)
        assertEquals("3" to list("0", "0", "0"), submit("3->dim(@NEW)") to stored("NEW"))
        assertEquals("{1 2}" to list("1", "2"), submit("{1,2}->@A") to stored("A"))
        assertEquals("{3 4}" to list("3", "4"), submit("{3,4}->WORD") to stored("WORD"))
        assertEquals("6" to list("6"), submit("6->@ONE(1)") to stored("ONE"))
        CalculatorMatrixMemory.set(CalculatorMatrixName.A, CalculatorMatrixValue(1, 2, listOf("8", "9").map(::BigDecimal)))
        val matrix = CalculatorMatrixName.A.storage
        assertEquals("Done" to listOf(list("8"), list("9")), submit("Matr►list($matrix,@COLA,L2)") to listOf(stored("COLA"), stored("L2")))
        assertEquals("4", submit("A"), "The letter stays the variable beside list A")

        val names = CalculatorListMemory.names()
        val saved = Files.readString(testConfig.resolve("mi84_calc_lists.txt"))
        val random = CalculatorRandomMemory.state
        assertShown(
            "-1->dim(L1)" to "INVALID_DIMENSION 4", "1.5->dim(L1)" to "INVALID_DIMENSION 5", "1000->dim(L1)" to "INVALID_DIMENSION 6", "{1,2}->dim(L1)" to "DATA_TYPE 7",
            "i->dim(L1)" to "DATA_TYPE 3", "1/0->dim(@X)" to "DIVISION_BY_ZERO 3", "5->dim(L1)+1" to "SYNTAX 3", "{1,2}->A" to "UNSUPPORTED_LIST 7",
            "{1,1/0}->@X" to "DIVISION_BY_ZERO 6", "{}->@X" to "SYNTAX null", "5->@X" to "DATA_TYPE 3", "5->@X(2)" to "INVALID_DIMENSION 7", "5->XY" to "SYNTAX 3",
            "{1,2}->TOOBIG" to "SYNTAX 7", "Matr►list($matrix,@X,2)" to "SYNTAX 15"
        )
        listOf("1000->dim(@X)", "{rand,1/0}->@X", "rand->@X(2)", "{rand}->A", "5->XY", "Matr►list($matrix,@X,2)").forEach { submit(it) }
        assertEquals(saved to random, Files.readString(testConfig.resolve("mi84_calc_lists.txt")) to CalculatorRandomMemory.state)

        reloadLists()
        assertEquals(names, CalculatorListMemory.names())
        assertEquals(listOf("NEW", "A", "WORD", "ONE", "COLA"), CalculatorListMemory.namedNames())
        assertEquals(listOf(list("0", "0", "0"), list("1", "2"), list("6")), listOf("NEW", "A", "ONE").map(::stored))
        assertEquals("{2 3}", submit("@A+1"))
        // A file from before has the same lines, whatever made its names.
        assertTrue(saved.lines().first().startsWith("order\tL1\tL2\tL3\tL4\tL5\tL6\tNEW\tA"))
        assertTrue("user\tA\t1\t2" in saved.lines())
    }

    @Test
    fun listCommandsAndNewNamesAreTypedFromTheirMenus() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun alpha(vararg keys: CalculatorKey) = keys.forEach { press(CalculatorKey.ALPHA, it) }
        fun name(digit: CalculatorKey) = press(CalculatorKey.SECOND, digit)
        CalculatorListMemory.set(CalculatorListName.L1, list("3", "1"))
        CalculatorListMemory.set(CalculatorListName.L2, list("30", "10"))
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        press(CalculatorKey.STAT, CalculatorKey.DIGIT_2)
        name(CalculatorKey.DIGIT_1)
        press(CalculatorKey.COMMA)
        name(CalculatorKey.DIGIT_2)
        press(CalculatorKey.ENTER)
        assertEquals("SortA(L1,L2" to "Done", CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })
        assertEquals(list("10", "30"), CalculatorListMemory.value("L2"))

        // From the list editor a command goes to Home, whose entry takes it; anything else stays in the cell.
        press(CalculatorKey.STAT, CalculatorKey.ENTER, CalculatorKey.DIGIT_5, CalculatorKey.STAT, CalculatorKey.DIGIT_4)
        assertEquals(CalculatorView.HOME to "ClrList ", state.view to CalculatorDisplayMemory.current())
        press(CalculatorKey.LEFT)
        assertEquals(0, CalculatorDisplayMemory.cursorPosition())
        press(CalculatorKey.RIGHT)
        name(CalculatorKey.DIGIT_1)
        press(CalculatorKey.COMMA)
        name(CalculatorKey.DIGIT_2)
        assertEquals("ClrList L1,L2", CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER)
        assertEquals("Done", CalculatorDisplayMemory.allSubmitted().last().result)
        assertEquals(listOf(list(), list()), listOf("L1", "L2").map(CalculatorListMemory::value))
        press(CalculatorKey.STAT, CalculatorKey.DIGIT_5)
        assertEquals(CalculatorView.COMPACT_MENU, state.view, "SetUpEditor is not there yet")
        press(CalculatorKey.CLEAR)

        fun operations() = press(CalculatorKey.SECOND, CalculatorKey.STAT, CalculatorKey.RIGHT)
        operations()
        assertEquals(
            listOf("SortA(", "SortD(", "dim(", "Fill(", "seq(", "cumSum(", "ΔList(", "Select(", "augment(", "List►matr(", "Matr►list(", "L (list name)"),
            state.compactMenu!!.selectedTab.items.map { it.label }
        )
        press(CalculatorKey.DIGIT_8)
        assertEquals(CalculatorView.COMPACT_MENU, state.view, "Select( is not there yet")
        press(CalculatorKey.CLEAR)
        press(CalculatorKey.DIGIT_7, CalculatorKey.STORE)
        operations()
        press(CalculatorKey.DIGIT_3)
        operations()
        alpha(CalculatorKey.APPS)
        // N, E, W.
        alpha(CalculatorKey.LOG, CalculatorKey.SIN, CalculatorKey.SUBTRACT)
        assertEquals("7->dim(@NEW", CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER)
        assertEquals("7", CalculatorDisplayMemory.allSubmitted().last().result)
        assertEquals(7, CalculatorListMemory.value("NEW")?.dimension)

        // Goto stops on the list a command cannot use, and another name replaces all of it.
        CalculatorListMemory.set(CalculatorListName.L1, list("3", "1"))
        press(CalculatorKey.STAT, CalculatorKey.DIGIT_2)
        name(CalculatorKey.DIGIT_4)
        press(CalculatorKey.ENTER, CalculatorKey.DIGIT_2)
        assertEquals(6, CalculatorDisplayMemory.cursorPosition())
        name(CalculatorKey.DIGIT_1)
        assertEquals("SortA(L1", CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER)
        assertEquals(list("1", "3"), CalculatorListMemory.value("L1"))

        // A line for one number takes a name but no command.
        press(CalculatorKey.Y_EQUALS, CalculatorKey.CLEAR)
        operations()
        press(CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.COMPACT_MENU to "", state.view to YEqualsMemory.equation(0))
        press(CalculatorKey.CLEAR)
        operations()
        alpha(CalculatorKey.APPS, CalculatorKey.LOG, CalculatorKey.SIN, CalculatorKey.SUBTRACT)
        press(CalculatorKey.OPEN_PARENTHESIS, CalculatorKey.DIGIT_1, CalculatorKey.CLOSE_PARENTHESIS)
        assertEquals("@NEW(1)", YEqualsMemory.equation(0))
        assertEquals(0.0, CalculatorDisplayMemory.evaluateForGraph("Y₁", 1.0))
        YEqualsMemory.setEquation(0, "")
    }

    @Test
    fun listAnswersBreakOnlyBetweenElementsAndEndAfterAWholeOne() {
        fun rows(text: String, width: Int, room: Int = 99, isStart: Boolean = false) =
            ListAnswerLines({ it.length <= width }, { if ("frac(" in it) 2 else 1 }).of(text, room, isStart)
        assertEquals(listOf("{1 2 3}"), rows("{1 2 3}", 7))
        assertEquals(listOf("{100 200", "300 4000", "5}"), rows("{100 200 300 4000 5}", 8))
        // A number that does not fit beside the others gets a row, also when it fills it.
        assertEquals(listOf("{1", "-1.25E-10", "7}"), rows("{1 -1.25E-10 7}", 9))
        assertEquals(listOf("{frac(1,3)", "3_1/2 2}"), rows("{frac(1,3) 3_1/2 2}", 10))
        // Only a complex element is wider than a row. Each of its rows but the last ends in a sign or `e^(`.
        assertEquals(listOf("{1", "-0.123E-5-", "0.456E-7i", "2}"), rows("{1 -0.123E-5-0.456E-7i 2}", 10))
        assertEquals(listOf("{1.2345e^(", "-1.2345i)", "2}"), rows("{1.2345e^(-1.2345i) 2}", 10))
        // Too tall: the dots follow the last whole element, which stays when they still fit beside it.
        assertEquals(listOf("{10 20", "30 ..."), rows("{10 20 30 40 50 60}", 7, room = 2))
        assertEquals(listOf("{10 20", "3 ..."), rows("{10 20 3 4000 5000}", 7, room = 2))
        assertEquals(listOf("{1000", "..."), rows("{1000 20000 5}", 6, room = 2))
        assertEquals(listOf("{1 2 3", "..."), rows("{1 2 3", 8, isStart = true))
        assertEquals(listOf("{1 2 ..."), rows("{1 2 3", 8, room = 1, isStart = true))
        assertEquals(listOf("{frac(1,3)", "..."), rows("{frac(1,3) frac(2,3) 1}", 10, room = 3))
        assertEquals(listOf("{ ..."), rows("{1234567 89 1}", 8, room = 1))
        assertEquals(listOf("{1", "2}"), rows("{1 2}", 3, room = 0), "Hidden anyway")
        // Joined again, the rows are the answer.
        val long = (1..200).joinToString(" ", "{", "}") { (it * 7919 % 1000).toString() }
        assertEquals(long, rows(long, 23).joinToString(" "))
    }

    @Test
    fun sequenceBindsOnlyCompleteScalarVariableTokens() {
        CalculatorVariableMemory.set(CalculatorVariable.A, BigDecimal("8"))
        CalculatorDisplayMemory.appendMenuToken("5")
        CalculatorDisplayMemory.submit()

        CalculatorDisplayMemory.appendMenuToken("seq(Ans+A,A,1,2)")
        CalculatorDisplayMemory.submit()
        assertEquals("{6 7}", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendMenuToken("seq(logBASE(A,2)+B,B,1,2)")
        CalculatorDisplayMemory.submit()
        assertEquals("{4 5}", CalculatorDisplayMemory.allSubmitted().last().result)

        // Names that contain the variable's letter keep their meaning, and inner variables hide outer ones.
        fun result(expression: String): String {
            CalculatorDisplayMemory.appendRecalledHistory(expression)
            assertEquals(null, CalculatorDisplayMemory.submit(), expression)
            return CalculatorDisplayMemory.allSubmitted().last().result
        }
        WindowSettingsMemory.restore(listOf("-10", "10", "1", "-10", "10", "1", "1", "0.144927536232", "0.144927536232"))
        assertEquals("{-7 -6}", result("seq(Xmin+max(X,2)+X,X,1,2)"))
        assertEquals("{4 1 0 1}", result("seq(X^2,X,-2,1)"))
        assertEquals("{3 6 9}", result("seq(sum(seq(A*B,B,1,2)),A,1,3)"))
        assertEquals("{1 5 14}", result("seq(sum(seq(A^2,A,1,A)),A,1,3)"))
        assertEquals(BigDecimal("8"), CalculatorVariableMemory.value(CalculatorVariable.A).real)
    }

    @Test
    fun listFunctionsAutocloseAndEditAsWholeTokens() {
        CalculatorListMemory.set(
            CalculatorListName.L1,
            CalculatorListValue(listOf("8", "6").map { CalculatorScalarValue(BigDecimal(it)) })
        )
        CalculatorDisplayMemory.appendMenuToken("min(L1")
        CalculatorDisplayMemory.submit()
        assertEquals("6", CalculatorDisplayMemory.allSubmitted().last().result)

        CalculatorDisplayMemory.appendMenuToken("SortA(")
        assertEquals(6, CalculatorDisplayMemory.cursorPosition())
        CalculatorDisplayMemory.moveCursorLeft()
        assertEquals(0, CalculatorDisplayMemory.cursorPosition())
        CalculatorDisplayMemory.deleteAtCursor()
        assertEquals("", CalculatorDisplayMemory.current())
        CalculatorListMemory.clear(CalculatorListName.L1)
    }

    @Test
    fun namedListValuesAndTableOrderReloadFromPersistence() {
        assertTrue(CalculatorListMemory.createNamed("SAVE", before = "L2"))
        assertTrue(
            CalculatorListMemory.set(
                "SAVE",
                CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal("1.23456789"))))
            )
        )

        reloadLists()

        assertEquals(listOf("L1", "SAVE", "L2"), CalculatorListMemory.names().take(3))
        assertEquals("1.23456789", CalculatorListMemory.value("SAVE")!!.values.single().real.toPlainString())
    }

    @Test
    fun listCellsEvaluateFunctionsAndRetainRawPrecision() {
        val state = ListEditorState()
        ListEditorController.handle(CalculatorCommand.Function("sin"), state)
        ListEditorController.handle(CalculatorCommand.Digit('0'), state)
        ListEditorController.handle(CalculatorCommand.Enter, state)
        ListEditorController.handle(CalculatorCommand.Digit('1'), state)
        ListEditorController.handle(CalculatorCommand.Operator('/'), state)
        ListEditorController.handle(CalculatorCommand.Digit('3'), state)
        ListEditorController.handle(CalculatorCommand.Enter, state)

        val stored = CalculatorListMemory.value(CalculatorListName.L1).values
        assertEquals(0, stored[0].real.compareTo(BigDecimal.ZERO))
        assertTrue(stored[1].real.toPlainString().length > 10)
    }

    @Test
    fun dependentListsFollowThePrimarySortPermutation() {
        CalculatorListMemory.set(
            CalculatorListName.L1,
            CalculatorListValue(listOf("3", "1", "2").map { CalculatorScalarValue(BigDecimal(it)) })
        )
        CalculatorListMemory.set(
            CalculatorListName.L2,
            CalculatorListValue(listOf("30", "10", "20").map { CalculatorScalarValue(BigDecimal(it)) })
        )
        CalculatorDisplayMemory.appendMenuToken("SortA(L1,L2)")
        CalculatorDisplayMemory.submit()

        assertEquals(listOf("1", "2", "3"), CalculatorListMemory.value(CalculatorListName.L1).values.map { it.real.toPlainString() })
        assertEquals(listOf("10", "20", "30"), CalculatorListMemory.value(CalculatorListName.L2).values.map { it.real.toPlainString() })
    }

    @Test
    fun statPlotGraphDataPairsRealListsAndRejectsMismatchedDimensions() {
        CalculatorListMemory.set(
            CalculatorListName.L1,
            CalculatorListValue(listOf("-20", "0", "5").map { CalculatorScalarValue(BigDecimal(it)) })
        )
        CalculatorListMemory.set(
            CalculatorListName.L2,
            CalculatorListValue(listOf("1", "2", "3").map { CalculatorScalarValue(BigDecimal(it)) })
        )
        val plot = StatPlotSettingsMemory.plot(0)
        plot.xList = "L1"
        plot.yList = "L2"

        assertEquals(
            listOf(
                StatPlotPoint(-20.0, 1.0),
                StatPlotPoint(0.0, 2.0),
                StatPlotPoint(5.0, 3.0)
            ),
            StatPlotGraphData.points(0)
        )

        CalculatorListMemory.set(
            CalculatorListName.L2,
            CalculatorListValue(listOf(CalculatorScalarValue(BigDecimal.ONE)))
        )
        assertEquals(null, StatPlotGraphData.points(0))
    }

    @Test
    fun aPlotWithListsOfDifferentLengthsIsAnErrorOnTheGraph() {
        fun list(vararg values: Int) = CalculatorListValue(values.map { CalculatorScalarValue(BigDecimal(it)) })
        CalculatorListMemory.set(CalculatorListName.L1, list(1, 2, 3))
        CalculatorListMemory.set(CalculatorListName.L2, list(4, 5))
        StatPlotSettingsMemory.setAllEnabled(false)
        StatPlotSettingsMemory.plot(1).apply { xList = "L1"; yList = "L2"; type = StatPlotType.SCATTER }
        val controller = CalculatorController()
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        press(CalculatorKey.GRAPH)
        assertEquals(null, controller.state.homeError, "A plot that is off does no harm")
        StatPlotSettingsMemory.setEnabled(1, true)
        listOf(listOf(CalculatorKey.GRAPH), listOf(CalculatorKey.TRACE), listOf(CalculatorKey.ZOOM, CalculatorKey.DIGIT_6)).forEach { keys ->
            press(*keys.toTypedArray())
            val error = checkNotNull(controller.state.homeError) { "$keys" }
            assertEquals(CalculatorError.DIMENSION_MISMATCH to null, error.failure.error to controller.state.trace)
            assertEquals("Check the lists of Plot2 in STAT PLOT.", error.explanation.last())
            press(CalculatorKey.DIGIT_1)
            assertEquals(CalculatorView.HOME, controller.state.view)
        }
        press(CalculatorKey.GRAPH, CalculatorKey.DIGIT_2)
        assertEquals(CalculatorView.STAT_PLOT to 1, controller.state.view to controller.state.statPlot!!.selectedPlotIndex)
        CalculatorListMemory.set(CalculatorListName.L2, list(4, 5, 6))
        press(CalculatorKey.GRAPH)
        assertEquals(CalculatorView.GRAPH to null, controller.state.view to controller.state.homeError)
        StatPlotSettingsMemory.setAllEnabled(false)
    }

    @Test
    fun statPlotLineSegmentsClipToTheGraphWindow() {
        assertEquals(
            StatPlotSegment(StatPlotPoint(-10.0, 0.0), StatPlotPoint(10.0, 0.0)),
            StatPlotGraphData.clipSegment(
                StatPlotPoint(-20.0, 0.0),
                StatPlotPoint(20.0, 0.0),
                -10.0,
                10.0,
                -10.0,
                10.0
            )
        )
        assertEquals(
            null,
            StatPlotGraphData.clipSegment(
                StatPlotPoint(-20.0, 20.0),
                StatPlotPoint(20.0, 20.0),
                -10.0,
                10.0,
                -10.0,
                10.0
            )
        )
    }

    // Characterization: what the statistics menus, settings and Y= targets had before and have to keep.
    @Test
    fun menusSettingsAndEquationsAroundStatisticsKeepTheirRowsAndFiles() {
        val controller = CalculatorSession().controller
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun rows() = controller.state.compactMenu!!.selectedTab.items.map { "${it.hotkey}:${it.label}" to it.available }
        press(CalculatorKey.STAT)
        assertEquals(listOf("EDIT", "CALC", "TESTS"), controller.state.compactMenu!!.currentDefinition.tabs.map { it.label })
        assertEquals(
            listOf("1:Edit..." to true, "2:SortA(" to true, "3:SortD(" to true, "4:ClrList" to true, "5:SetUpEditor" to false), rows()
        )
        press(CalculatorKey.RIGHT, CalculatorKey.RIGHT)
        assertEquals(listOf("1:Tests..." to false), rows())
        press(CalculatorKey.VARS)
        assertEquals(listOf(true, true, false, false, false, false, false), rows().take(7).map { it.second })
        assertEquals("8:Statistics...", rows()[7].first)
        press(CalculatorKey.CLEAR)

        val equations = Files.readAllLines(testConfig.resolve("mi84_calc_y_equals_memory.txt").also {
            YEqualsMemory.setEquation(1, "2X+1")
            YEqualsMemory.setEquation(8, "")
        })
        assertEquals("2X+1" to 9, equations[1] to equations.size)
        assertEquals(listOf("Off", "On") to listOf("On", "Off"), ModeRow.STAT_DIAGNOSTICS.options to ModeRow.STAT_WIZARDS.options)
        // A refused command leaves the equations, Ans and lists as they were.
        CalculatorListMemory.set(CalculatorListName.L1, list("1", "2"))
        val before = Triple(equations, CalculatorDisplayMemory.snapshot().previousAnswer, CalculatorListMemory.value("L1"))
        assertIs<HomeOutcome.Failed>(calculate("SortA(L1,L6)"))
        assertEquals(before, Triple(
            Files.readAllLines(testConfig.resolve("mi84_calc_y_equals_memory.txt")),
            CalculatorDisplayMemory.snapshot().previousAnswer, CalculatorListMemory.value("L1")
        ))
        YEqualsMemory.setEquation(1, "")
    }

    // Results are from the simulator frames or follow by hand.
    private fun submitted(entry: String): String {
        CalculatorDisplayMemory.clearCurrent()
        CalculatorDisplayMemory.appendRecalledHistory(entry)
        val failure = CalculatorDisplayMemory.submit() ?: return CalculatorDisplayMemory.allSubmitted().last().result
        CalculatorDisplayMemory.quitFailedEntry()
        return failure.error.name
    }

    private fun setLists(vararg lists: List<String>) = lists.forEachIndexed { index, values ->
        CalculatorListMemory.set(CalculatorListName.entries[index], list(*values.toTypedArray()))
    }

    /** Runs [entry] and shows its [variables], each by its display name. */
    private fun assertStatistics(entry: String, variables: String) {
        assertEquals("Done", submitted(entry), entry)
        val expected = variables.split(' ').map { it.substringBefore('=') to it.substringAfter('=') }
        val actual = expected.map { (name, _) ->
            name to shown(CalculatorStatisticsVariable.entries.single { it.display == name }.storage).substringBefore(" ")
        }
        assertEquals(expected, actual, entry)
    }

    @Test
    fun statisticsCommandsGiveTheReferenceValues() {
        setLists(listOf("1", "2", "3", "4", "5", "6"), listOf("2", "4", "5", "4", "5", "9"))
        val one = "x̄=3.5 Σx=21 Σx²=91 Sx=1.870828693 σx=1.707825128 n=6"
        assertStatistics("①", "$one minX=1 Q₁=2 Med=3.5 Q₃=5 maxX=6 ȳ=UNDEFINED a=UNDEFINED")
        assertStatistics(
            "②L1,L2", "$one ȳ=4.833333333 Σy=29 Σy²=167 Sy=2.316606714 σy=2.114762923 Σxy=120 minX=1 maxX=6 minY=2 maxY=9 Q₁=UNDEFINED"
        )
        assertStatistics("④", "a=1.057142857 b=1.133333333 $one minX=UNDEFINED")
        assertEquals("1.0571428571429X+1.1333333333333", CalculatorStatisticsMemory.current.equation)
        // The variables keep more digits than the equation: this is the slope to 34 digits.
        assertEquals("1.057142857142857142857142857142857", CalculatorStatisticsMemory.current.values[CalculatorStatisticsVariable.A]?.toPlainString())

        setLists(listOf("1", "2", "3"), listOf("2", "4", "7"), listOf("0.5", "1", "1.5"))
        assertStatistics("④L1,L2", "a=2.5 b=-0.6666666667 r²=0.9868421053 r=0.9933992678")
        assertEquals("2.5X+-0.6666666666667", CalculatorStatisticsMemory.current.equation)
        assertShown("@RESID*6" to "{1 -2 1}")
        assertStatistics("⑧L1,L2,Y₄", "a=-0.6666666667 b=2.5 r=0.9933992678")
        assertEquals("-0.6666666666667+2.5X", YEqualsMemory.equation(3))
        assertStatistics("④L1,L2,L3", "a=2.6 b=-0.9 r²=0.9868613139 r=0.9934089359 n=3 Sx=UNDEFINED")
        setLists(listOf("1", "2", "3"), listOf("2", "4", "7"), listOf("1", "0", "1"))
        assertStatistics("④L1,L2,L3", "a=2.5 b=-0.5 n=2")
        assertShown("@RESID" to "{0 -0.5 0}")

        // Frequencies: halves of whole ones, and parts of the running total of others.
        val six = listOf("1", "2", "3", "4", "5", "6")
        listOf(
            listOf("1", "0.5", "0.5", "1", "1", "1") to "σx=1.791647287 n=5 Q₁=2 Med=4 Q₃=5",
            listOf("0.5", "0.5", "1", "1", "1", "0") to "σx=1.316956719 n=4 Q₁=2.5 Med=3.5 Q₃=4.5 maxX=5 Sx=UNDEFINED",
            listOf("0", "2", "1", "0", "0", "1") to "n=4 minX=2 Q₁=2 Med=2.5 Q₃=4.5 maxX=6",
            listOf("0", "0", "0", "0", "1", "0") to "n=1 x̄=5 minX=5 Q₁=5 Med=5 Q₃=5 σx=0 Sx=UNDEFINED"
        ).forEach { (counts, expected) ->
            setLists(six, counts)
            assertStatistics("①L1,L2", expected)
        }
        setLists(listOf("4", "1", "3", "2"), listOf("1", "0.5", "1", "0.5"))
        assertStatistics("①L1,L2", "x̄=2.833333333 σx=1.067187373 n=3 Q₁=2 Med=3 Q₃=4")
        setLists(listOf("9", "1", "5"))
        assertStatistics("①L1", "Q₁=1 Med=5 Q₃=9")

        // Constant y has a line but no correlation, and nearly equal values keep every digit.
        setLists(listOf("1", "2", "3"), listOf("5", "5", "5"))
        assertStatistics("④", "a=0 b=5 r=UNDEFINED r²=UNDEFINED")
        setLists(listOf("1000000000001", "1000000000002", "1000000000003"), listOf("1", "3", "5"))
        assertStatistics("④", "a=2 b=-2E12 r=1 Sx=1")
        assertShown("@RESID" to "{0 0 0}")
    }

    // Coefficients are from the simulator frames or follow by hand.
    private fun fitted(entry: String): Double {
        assertEquals("Done", submitted(entry), entry)
        val residuals = checkNotNull(CalculatorListMemory.value("RESID")).values
        return residuals.sumOf { it.real.toDouble() * it.real.toDouble() }
    }

    @Test
    fun otherRegressionsGiveTheReferenceValues() {
        val seven = (1..7).map(Int::toString)
        setLists(seven, listOf("2", "3", "5", "4", "8", "9", "12"))
        assertStatistics("③", "a=1.6 b=-0.4 x₁=1.5 y₁=2.5 x₂=4 y₂=5 x₃=6.5 y₃=10.5 r=UNDEFINED Q₁=UNDEFINED x̄=4 Σxy=217")
        assertEquals("1.6X+-0.4", CalculatorStatisticsMemory.current.equation)
        assertStatistics("⑤", "a=0.1785714286 b=0.1785714286 c=1.857142857 R²=0.9510869565 r²=UNDEFINED x₁=UNDEFINED d=UNDEFINED")
        assertEquals("0.1785714285714X^2+0.1785714285714X+1.8571428571429", CalculatorStatisticsMemory.current.equation)
        assertStatistics("⑥", "a=0.0277777778 b=-0.1547619048 c=1.317460317 d=0.8571428571 R²=0.9532004831")
        assertStatistics("⑦", "a=-0.0189393939 b=0.3308080808 c=-1.791666667 d=4.715728716 e=-1.285714286 R²=0.9552591129")
        assertStatistics("⑨", "a=0.4724856535 b=4.655935383 r²=0.7735233278 r=0.8795017498 R²=UNDEFINED c=UNDEFINED")
        assertEquals("0.4724856535021+4.6559353828494ln(X)", CalculatorStatisticsMemory.current.equation)
        assertStatistics("⑩", "a=1.650266587 b=1.332733877 r²=0.934597457 r=0.9667458079")
        assertEquals("1.6502665865605*1.3327338769681^X", CalculatorStatisticsMemory.current.equation)
        // Residuals are in the original y, although the line is fitted to its logarithm.
        assertShown("round(@RESID(7)-(12-1.6502665865605*1.3327338769681^7),9)" to "0")
        assertStatistics("⑪", "a=1.760520081 b=0.8902822277 r²=0.9023099474 r=0.949899967")
        // The smallest error to 30 digits is at 30.36675207402, 0.31725103030 and 51.35826005740; the reference stops
        // at 30.36675214, 0.31725103 and 51.35826023.
        assertStatistics("⑫L1,L2,Y₅", "a=30.36675207 b=0.3172510303 c=51.35826006 r=UNDEFINED R²=UNDEFINED")
        assertEquals(CalculatorStatisticsMemory.current.equation, YEqualsMemory.equation(4))
        submitted("1->X")
        assertShown("round(2-Y₅-@RESID(1),9)" to "0")
        YEqualsMemory.setEquation(4, "")

        // Frequencies, where an element counts as often as the list says.
        setLists((1..6).map(Int::toString), listOf("2", "3", "5", "4", "8", "9"), listOf("2", "1", "1", "1", "1", "3"))
        assertStatistics("③L1,L2,L3", "a=1.4 b=0.2 x₁=1 y₁=2 x₂=4 y₂=5 x₃=6 y₃=9 n=9")
        assertStatistics("⑤L1,L2,L3", "a=0.1272630458 b=0.5048988285 c=1.440255591 R²=0.9500476431")
        assertStatistics("⑨L1,L2,L3", "a=1.315337948 b=3.853472812 r²=0.8508903282 r=0.9224371676")
        assertStatistics("⑩L1,L2,L3", "a=1.588748148 b=1.341359209 r²=0.9479758598 r=0.9736405188")
        assertStatistics("⑪L1,L2,L3", "a=1.880448031 b=0.8332534838 r²=0.9346903598 r=0.9667938559")
        assertEquals("Done", submitted("⑫L1,L2,L3"))

        // Years cost no digits: the reference gives the same ten.
        setLists((2001..2006).map(Int::toString), listOf("2", "3", "5", "4", "8", "9"))
        assertStatistics("⑤", "a=0.1428571429 b=-571.0285714 c=570630.1714 R²=0.9028816677")
        assertStatistics("⑥", "a=0.037037037 b=-222.468254 c=445430.1455 d=-297283570.8 R²=0.905170652")
        assertStatistics("⑦", "a=-0.0833333333 b=667.8703704 c=-2007228.028 d=2681134345 e=-1.342986209E12 R²=0.9198855508")
        setLists(listOf("1", "1", "2", "2", "3"), listOf("2", "3", "5", "4", "8"))
        assertStatistics("⑤", "a=0.75 b=-0.25 c=2 R²=0.9528301887")
        setLists(listOf("1", "2", "3", "4"), listOf("5", "5", "5", "5"))
        assertStatistics("⑤", "a=0 b=0 c=5 R²=UNDEFINED")
        assertStatistics("③", "a=0 b=5")
        assertStatistics("⑨", "a=5 b=0 r=UNDEFINED")
        assertStatistics("⑩", "a=5 b=1 r²=UNDEFINED")
    }

    @Test
    fun medianLinesKeepEqualValuesInOneGroup() {
        val nine = (1..9).map(Int::toString)
        // Ten in groups of 3, 4 and 3; an x that is in two groups goes to the one with more of it, or to the outer one.
        listOf(
            Triple("1 2 3 3 3 4 5 6 7 8", "1 3 2 5 4 6 8 7 10 9", "1.5 2 3 5 7 9"),
            Triple("1 1 1 1 2 2 3 3 3", "1 2 3 4 5 6 7 8 10", "1 2.5 2 5.5 3 8"),
            Triple("5 1 3 2 6 4", "9 2 4 3 14 7", "1.5 2.5 3.5 5.5 5.5 11.5"),
            Triple("1 2 3 4 5", "2 3 5 4 8", "1.5 2.5 3 5 4.5 6"),
            Triple("1 2 3 4 5 6 7 8", "2 3 5 4 8 9 12 11", "2 3 4.5 6 7 11"),
            Triple("1 2 3 3 4 5 6 7 8", nine.joinToString(" "), "2.5 2.5 4.5 5.5 7 8"),
            Triple("1 2 3 4 5 6 6 7 8", nine.joinToString(" "), "2 2 4.5 4.5 6.5 7.5"),
            Triple("1 2 3 4 5 6 6 6 7", nine.joinToString(" "), "2 2 4.5 4.5 6 7.5"),
            Triple("1 2 2 2 4 5 6 7 8", nine.joinToString(" "), "2 2.5 4.5 5.5 7 8"),
            Triple("1 2 3 3 3 3 3 4 5", nine.joinToString(" "), "1.5 1.5 3 5 4.5 8.5"),
            Triple("1 2 2 2 2 3 4 5 6", nine.joinToString(" "), "2 3 3 6 5 8")
        ).forEach { (x, y, medians) ->
            setLists(x.split(' '), y.split(' '))
            assertStatistics("③", listOf("x₁", "y₁", "x₂", "y₂", "x₃", "y₃").zip(medians.split(' ')).joinToString(" ") { (name, value) -> "$name=$value" })
        }
        // Frequencies may be parts of an element.
        setLists((1..6).map(Int::toString), listOf("2", "3", "5", "4", "8", "9"), listOf("0.5", "1", "1.5", "1", "1", "1"))
        assertStatistics("③L1,L2,L3", "a=1.571428571 b=0 x₁=2 y₁=3 x₂=3 y₂=5 x₃=5.5 y₃=8.5 n=6")
    }

    @Test
    fun regressionsRecoverTheCurveTheirDataCameFrom() {
        fun values(count: IntRange, value: (Int) -> Double) = count.map { it.toString() } to count.map { BigDecimal(value(it)).toPlainString() }
        fun set(lists: Pair<List<String>, List<String>>) = setLists(lists.first, lists.second)
        // Whole numbers: exact, also for years, and nothing is left over.
        setLists((2001..2010).map(Int::toString), (1..10).map { "${it * it * it * it - 3 * it * it + 7}" })
        assertEquals(0.0, fitted("⑦"))
        assertShown("ⓐ" to "1", "ⓑ" to "-8000", "Ⓡ" to "1", "@RESID" to "{0 0 0 0 0 0 0 0 0 0}")
        set(values(1..9) { 2 * Math.pow(3.0, it.toDouble()) })
        assertStatistics("⑩", "a=2 b=3 r=1")
        assertEquals("2*3^X", CalculatorStatisticsMemory.current.equation)
        set(values(1..9) { 5 * Math.pow(it.toDouble(), -1.5) })
        assertStatistics("⑪", "a=5 b=-1.5 r=-1 r²=1")
        assertEquals("5*X^-1.5", CalculatorStatisticsMemory.current.equation)
        set(values(1..9) { 4 - 2.5 * Math.log(it.toDouble()) })
        assertStatistics("⑨", "a=4 b=-2.5 r=-1")
        assertEquals("4+-2.5ln(X)", CalculatorStatisticsMemory.current.equation)

        // Searched curves, with a falling one and years, whose a is far from 1.
        set(values(0..12) { 50 / (1 + 20 * Math.exp(-0.6 * it)) })
        assertTrue(fitted("⑫") < 1E-20)
        assertStatistics("⑫", "a=20 b=0.6 c=50")
        set(values(0..12) { 50 / (1 + 0.05 * Math.exp(0.6 * it)) })
        assertStatistics("⑫", "a=0.05 b=-0.6 c=50")
        set(values(1990..2010) { 300 / (1 + Math.exp(-0.25 * (it - 2001))) })
        assertStatistics("⑫", "b=0.25 c=300")
        assertTrue(fitted("⑫") < 1E-15)
        for ((a, b, c) in listOf(Triple(3.0, 0.5, 1.0), Triple(10.0, 2 * Math.PI / 12, -2.0), Triple(0.5, 2.5, 3.0))) {
            set(values(0..23) { a * Math.sin(b * it + c) + 20 })
            assertTrue(fitted("⑬") < 1E-18, "$a $b $c")
            assertStatistics("⑬", "a=${shown("$a")} b=${shown("$b")} c=${shown("$c")} d=20")
        }
    }

    @Test
    fun sineRegressionTakesIterationsAndAPeriod() {
        val y = "7.5 8 7.7 6.8 5.4 4 2.7 2.1 2.1 2.9 4.2 5.6".split(' ')
        setLists((0..11).map(Int::toString), y)
        // The smallest error to 30 digits; the reference gives these with 16 iterations and is near with 3.
        val best = "a=2.987142687 b=0.5000346133 c=0.9983449223 d=4.997528242"
        assertStatistics("⑬", "$best n=12 r=UNDEFINED e=UNDEFINED")
        assertEquals("2.9871426873413*sin(0.5000346132705X+0.9983449222863)+4.9975282419973", CalculatorStatisticsMemory.current.equation)
        listOf("⑬1,L1,L2", "⑬16,L1,L2", "⑬L1,L2,12.5", "⑬3,L1,L2,4π,Y₃").forEach { assertStatistics(it, best) }
        assertEquals(CalculatorStatisticsMemory.current.equation, YEqualsMemory.equation(2))
        // The angle is in radians in either mode, as on the reference: Y= then reads the same text in degrees.
        val snapshot = CalculatorDisplayMemory.snapshot()
        val (inRadians, inDegrees) = listOf(false, true).map { HomeCalculation("⑬", snapshot.copy(usesDegrees = it)).run() }
        assertEquals(assertIs<HomeOutcome.Succeeded>(inRadians).statistics, assertIs<HomeOutcome.Succeeded>(inDegrees).statistics)
        YEqualsMemory.setEquation(2, "")
        // Unequal steps, out of order.
        val uneven = listOf(0.0, 0.7, 1.9, 2.2, 3.1, 4.5, 4.9, 6.0, 7.4, 8.8, 9.1, 10.6).reversed()
        setLists(uneven.map(Double::toString), uneven.map { BigDecimal(4 * Math.sin(1.3 * it - 0.5) - 2).toPlainString() })
        assertStatistics("⑬", "a=4 b=1.3 c=-0.5 d=-2")
        assertShown(
            "⑬0,L1,L2" to "DOMAIN 1", "⑬17,L1,L2" to "DOMAIN 1", "⑬2.5,L1,L2" to "DOMAIN 1", "⑬L1,L2,0" to "DOMAIN 7",
            "⑬L1,L2,L1" to "ARGUMENT 9", "⑬5" to "ARGUMENT 2", "⑬3,L1" to "ARGUMENT 5", "⑬3,L1,L2,9,Y₁,2" to "DATA_TYPE 9"
        )
    }

    @Test
    fun regressionsWithoutACurveChangeNothingAndCanBeStopped() {
        setLists(listOf("1", "2", "3"), listOf("2", "3", "7"))
        assertEquals("7", submitted("7"))
        // Residuals in the original y, from the reference.
        assertEquals("Done", submitted("⑩L1,L2,Y₅"))
        assertShown("@RESID" to "{0.1419856039 -0.4760266449 0.4969496138}")
        fun stored() = listOf("lists", "statistics", "y_equals_memory").map { Files.readString(testConfig.resolve("mi84_calc_$it.txt")) } to
            CalculatorStatisticsMemory.current
        // Other lists than the ones that were used, so that setting them keeps the results.
        fun set(x: String, y: String, count: String = "1") {
            CalculatorListMemory.set(CalculatorListName.L3, list(*x.split(' ').toTypedArray()))
            CalculatorListMemory.set(CalculatorListName.L4, list(*y.split(' ').toTypedArray()))
            CalculatorListMemory.set(CalculatorListName.L5, list(*count.split(' ').toTypedArray()))
        }
        fun refuse(entry: String, error: String) {
            val before = stored()
            assertShown(entry to error)
            submitted(entry)
            assertEquals(before, stored(), entry)
        }
        // Too few points, or too few different x.
        for ((x, y) in listOf("1 2" to "2 4", "1 1 2 2 1" to "2 4 5 6 7")) {
            set(x, y)
            listOf("⑤", "⑥", "⑦").forEach { refuse("${it}L3,L4,Y₅", "DOMAIN 1") }
            refuse("⑫L3,L4,Y₅", "STAT 1")
        }
        set("2 2 2 2", "2 3 5 4")
        refuse("③L3,L4", "STAT 1")
        refuse("⑬L3,L4,Y₅", "SINGULAR_MATRIX 1")
        set("1 2", "2 4")
        refuse("③L3,L4", "STAT 1")
        refuse("⑬3,L3,L4", "INVALID_DIMENSION 3")
        // The logarithm is of every element, at the list that has the bad one; also where the frequency is 0.
        set("0 1 2 3", "1 2 3 4", "0 1 1 1")
        refuse("⑨L3,L4,Y₅", "DOMAIN 1")
        refuse("⑪L3,L4", "DOMAIN 1")
        refuse("⑨L3,L4,L5", "DOMAIN 1")
        assertIs<HomeOutcome.Succeeded>(calculate("⑩L3,L4"))
        set("1 2 3 4", "1 -2 3 4")
        refuse("⑩L3,L4,Y₅", "DOMAIN 4")
        refuse("⑪L3,L4", "DOMAIN 4")
        // No curve is best: equal values, growth without an end, no growth at all, a line.
        set("1 2 3 4", "5 5 5 5")
        listOf("⑫", "⑬").forEach { refuse("${it}L3,L4,Y₅", "SINGULAR_MATRIX 1") }
        set("1 2 3 4 5", "0 0 0 0 0")
        listOf("⑫", "⑬").forEach { refuse("${it}L3,L4,Y₅", "SINGULAR_MATRIX 1") }
        for (y in listOf("2 4 8 16 32", "-1 2 -3 4 -5")) {
            set("1 2 3 4 5", y)
            refuse("⑫L3,L4,Y₅", "ITERATIONS 1")
        }
        set("1 2 3 4 5 6", "1 2 3 4 5 6")
        refuse("⑬L3,L4,Y₅", "SINGULAR_MATRIX 1")

        // A search counts its work, stops when asked to and is run away from the game thread.
        set((0..199).joinToString(" "), (0..199).joinToString(" ") { "${it * 7919 % 101}" })
        for (command in listOf("⑫", "⑬")) {
            val before = stored()
            val snapshot = CalculatorDisplayMemory.snapshot()
            assertTrue(HomeCalculation("${command}L3,L4", snapshot).mayTakeLong)
            for ((work, error) in listOf(
                CalculationWork(5_000) to CalculatorError.WORK_LIMIT,
                CalculationWork(100_000_000).also(CalculationWork::stop) to CalculatorError.BREAK
            )) assertEquals(error, assertIs<HomeOutcome.Failed>(calculate("${command}L3,L4,Y₅", work)).failure.error)
            assertEquals(before, stored())
        }
        for (key in listOf(CalculatorKey.CLEAR, CalculatorKey.ON)) {
            val before = stored()
            val controller = CalculatorSession().controller
            controller.dispatchCommand(CalculatorCommand.QuitToHome)
            CalculatorDisplayMemory.clearCurrent()
            CalculatorDisplayMemory.appendRecalledHistory("⑬16,L3,L4,Y₅")
            stoppedBeforeItRuns {
                controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
                controller.dispatch(CalculatorInputEvent(key))
            }
            settle(controller)
            assertEquals(CalculatorError.BREAK to before, controller.state.homeError?.failure?.error to stored())
            controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        }
        assertEquals("7", submitted("Ans"))
        CalculatorDisplayMemory.clearCurrent()
        YEqualsMemory.setEquation(4, "")
    }

    @Test
    fun refusedStatisticsPointAtTheirPlaceAndChangeNothing() {
        setLists(listOf("1", "2", "3"), listOf("2", "4", "7"), listOf("1", "2"), listOf("1", "-1", "1"), listOf("0", "0", "0"))
        CalculatorListMemory.set(CalculatorListName.L6, list("4", "4", "4"))
        assertEquals("7", submitted("7"))
        assertEquals("Done", submitted("④L1,L2,Y₂"))
        val files = listOf("lists", "statistics", "y_equals_memory", "mode_settings").map { testConfig.resolve("mi84_calc_$it.txt") }
        fun stored() = files.map { if (Files.exists(it)) Files.readString(it) else null } to CalculatorStatisticsMemory.current
        val before = stored()
        assertTrue(before.first[1] != null)
        val failures = listOf(
            "①L1,L3" to "DIMENSION_MISMATCH 4", "②L1,L3" to "DIMENSION_MISMATCH 4", "①5" to "DATA_TYPE 1", "①{1,2}" to "SYNTAX 1", "①L1+1" to "SYNTAX 1",
            "②L1" to "ARGUMENT 3", "①L1,L2,L1" to "ARGUMENT 9", "④L1,L2,L1,L1" to "ARGUMENT 12", "①@NONE" to "UNDEFINED 1",
            "①L1,L4" to "STAT 4", "①L1,L5" to "DIVISION_BY_ZERO 4", "④L6,L1" to "DOMAIN 1", "④L6,L1,L2,Y₁" to "DOMAIN 1",
            "①L1," to "SYNTAX 4", "④,L2" to "SYNTAX 1", "④L1,L2,Y₁,L3" to "SYNTAX 7", "①L1,Y₁" to "SYNTAX 4",
            "1+①L1" to "SYNTAX 2", "①L1->A" to "SYNTAX 0", "①L1)" to "SYNTAX 3", "5->ⓧ" to "SYNTAX 3", "ⓨⓨ+ⓕ" to "UNDEFINED 3"
        )
        assertShown(*failures.toTypedArray())
        failures.forEach { (entry, _) -> submitted(entry) }
        assertEquals("7", submitted("Ans"), "No result either way")
        val stopped = CalculationWork(1_000_000).also(CalculationWork::stop)
        assertEquals(CalculatorError.BREAK, assertIs<HomeOutcome.Failed>(calculate("④", stopped)).failure.error)
        assertEquals(CalculatorError.WORK_LIMIT, assertIs<HomeOutcome.Failed>(calculate("④", CalculationWork(20))).failure.error)
        assertEquals(before, stored())

        // One point: divided by zero when it counts once, a vertical line when it counts twice.
        setLists(listOf("3"), listOf("4"), listOf("2"))
        assertShown("②L1,L2" to "DIVISION_BY_ZERO 1", "④L1,L2" to "DIVISION_BY_ZERO 1", "④L1,L2,L3" to "DOMAIN 1")
        setLists(emptyList())
        assertShown("①" to "INVALID_DIMENSION 1")
        setLists(listOf("1E200", "2E200"))
        assertShown("①" to "RESULT_TOO_LARGE 1")

        // As many elements as a list holds, on the other thread, where Clear stops it.
        val long = List(999) { (it + 1).toString() }
        setLists(long, long.map { "${it}.5" })
        assertTrue(HomeCalculation("④", CalculatorDisplayMemory.snapshot()).mayTakeLong)
        assertStatistics("④L1,L2", "a=1 b=0.5 r=1 n=999 Σx²=332833500")
        val controller = CalculatorSession().controller
        controller.dispatchCommand(CalculatorCommand.QuitToHome)
        val kept = stored()
        CalculatorDisplayMemory.appendRecalledHistory("④L2,L1,Y₂")
        stoppedBeforeItRuns {
            controller.dispatch(CalculatorInputEvent(CalculatorKey.ENTER))
            controller.dispatch(CalculatorInputEvent(CalculatorKey.CLEAR))
        }
        settle(controller)
        assertEquals(CalculatorError.BREAK to kept, controller.state.homeError?.failure?.error to stored())
        controller.dispatch(CalculatorInputEvent(CalculatorKey.DIGIT_1))
        CalculatorDisplayMemory.clearCurrent()
        listOf(1, 3).forEach { YEqualsMemory.setEquation(it, "") }
    }

    @Test
    fun statisticsLastUntilTheirListsChangeAndSurviveARestart() {
        val file = testConfig.resolve("mi84_calc_statistics.txt")
        fun reload() = CalculatorStatisticsMemory.javaClass.getDeclaredMethod("load").apply { isAccessible = true }
            .invoke(CalculatorStatisticsMemory)
        // A folder from before this file has no results.
        Files.deleteIfExists(file)
        reload()
        assertEquals(CalculatorStatistics(), CalculatorStatisticsMemory.current)
        assertShown("ⓧ" to "UNDEFINED 0")

        setLists(listOf("1", "2", "3"), listOf("2", "4", "7"))
        submitted("8")
        assertEquals("Done", submitted("④"))
        val found = CalculatorStatisticsMemory.current
        reload()
        assertEquals(found, CalculatorStatisticsMemory.current)
        assertShown("ⓐ*4+ⓝ" to "13", "2ⓧ" to "4", "ⓑⓝ" to "-2", "Ans" to "8", "abs(ⓑ)*3" to "2")
        YEqualsMemory.setEquation(0, "ⓐX+ⓑ")
        assertShown("Y₁*3" to "-2")
        YEqualsMemory.setEquation(0, "")

        // The lists that were used and no other; the same elements are no change.
        CalculatorListMemory.set(CalculatorListName.L3, list("1"))
        CalculatorListMemory.set(CalculatorListName.L1, list("1", "2", "3"))
        assertEquals(found, CalculatorStatisticsMemory.current)
        CalculatorListMemory.set(CalculatorListName.L1, list("1", "2", "4"))
        assertShown("ⓐ" to "UNDEFINED 0")
        reload()
        assertEquals(CalculatorStatistics(), CalculatorStatisticsMemory.current)
        // The variables of every regression are kept in the same file, which still reads one that has only the older ones.
        setLists((1..7).map(Int::toString), listOf("2", "3", "5", "4", "8", "9", "12"))
        for ((entry, names) in listOf("⑦" to "ⓐⓑⓒⓓⓔⓇ", "③" to "ⓐⓑ❶❷❸❹❺❻")) {
            assertEquals("Done", submitted(entry))
            val kept = CalculatorStatisticsMemory.current
            assertTrue(names.all { name -> kept.values.keys.any { it.storage == name.toString() } }, entry)
            reload()
            assertEquals(kept, CalculatorStatisticsMemory.current)
        }
        // The variable e is not the constant, which still multiplies and has powers.
        assertEquals("Done", submitted("⑦"))
        assertShown("ⓔ" to "-1.285714286", "2ⓔ-ⓓ" to "-7.287157287", "round(e^(1),4)" to "2.7183")
        Files.writeString(file, "lists\tL1\tL2\nequation\t2.5X+-0.6666666666667\nvalue\tA\t2.5\nvalue\tB\t-0.6666666667\n")
        reload()
        assertShown("ⓐ" to "2.5", "ⓑ" to "-0.6666666667", "ⓒ" to "UNDEFINED 0", "❶" to "UNDEFINED 0")
        // Damaged lines are left out; the rest is read.
        Files.writeString(file, "lists\tL1\t9\nvalue\tMEAN_X\t2.5\nvalue\tNONE\t1\nvalue\tA\tx\n\n")
        reload()
        assertEquals(
            CalculatorStatistics(mapOf(CalculatorStatisticsVariable.MEAN_X to BigDecimal("2.5")), null, setOf("L1")),
            CalculatorStatisticsMemory.current
        )
    }

    @Test
    fun formMenuCatalogAndTypingRunTheSameStatistics() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun choose(command: CalculatorKey) = press(CalculatorKey.STAT, CalculatorKey.RIGHT, command)
        val form by lazy { state.statisticsForm!! }
        fun boxes() = form.fields.map { form.label(it) + form.box(it).text }
        setLists(listOf("1", "2", "3"), listOf("2", "4", "7"), listOf("1", "0", "1"))
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        submitted("7")
        CalculatorDisplayMemory.appendRecalledHistory("1+2")

        choose(CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.STATISTICS_FORM to listOf("List:L1", "FreqList:"), state.view to boxes())
        // Keys that no list name contains change nothing; a whole name replaces the one that is there.
        press(CalculatorKey.DIGIT_5, CalculatorKey.SIN, CalculatorKey.ADD, CalculatorKey.VARIABLE)
        assertEquals("L1", form.box(form.fields[0]).text)
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_2, CalculatorKey.ENTER, CalculatorKey.SECOND, CalculatorKey.DIGIT_3, CalculatorKey.ENTER)
        assertEquals(listOf("List:L2", "FreqList:L3") to null, boxes() to form.selectedField)
        press(CalculatorKey.ENTER)
        assertEquals(CalculatorView.STATISTICS_RESULTS, state.view)
        val results = state.statisticsResults!!
        assertEquals("1-Var Stats" to listOf("x̄=4.5", "Σx=9", "Σx²=53"), results.title to results.rows.take(3))
        assertEquals(11 to listOf(false, true), results.rows.size to listOf(results.moreAbove, results.moreBelow))
        repeat(20) { press(CalculatorKey.DOWN) }
        assertEquals(4 to listOf(true, false), results.firstRow to listOf(results.moreAbove, results.moreBelow))
        press(CalculatorKey.ENTER)
        assertEquals(CalculatorView.HOME to "1+2", state.view to CalculatorDisplayMemory.current(), "The line that was begun stays")
        assertEquals("①L2,L3" to "Done", CalculatorDisplayMemory.allSubmitted().last().let { it.input to it.result })
        assertShown("Ans" to "7")

        // A regression: the boxes are remembered, names come from their menus, and Y= takes the line.
        choose(CalculatorKey.DIGIT_4)
        assertEquals(listOf("Xlist:L2", "Ylist:L2", "FreqList:L3", "Store RegEQ:"), boxes())
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_1, CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.CLEAR, CalculatorKey.DOWN)
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_1)
        assertEquals("", form.box(form.fields[3]).text, "A list is no equation")
        press(CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.ENTER, CalculatorKey.ENTER)
        assertEquals(CalculatorView.STATISTICS_FORM to "Y₁", state.view to form.box(form.fields[3]).text)
        press(CalculatorKey.ENTER, CalculatorKey.ENTER)
        assertEquals("2.5X+-0.6666666666667", YEqualsMemory.equation(0))
        assertEquals(listOf("y=ax+b", "a=2.5", "b=-0.6666666667"), state.statisticsResults!!.rows)
        press(CalculatorKey.CLEAR)

        // Y₀ is a target like the others, in the form and on Home, and a new line is switched on.
        choose(CalculatorKey.DIGIT_4)
        repeat(3) { press(CalculatorKey.DOWN) }
        press(CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.ENTER, CalculatorKey.DIGIT_0)
        assertEquals("Y₀", form.box(form.fields[3]).text)
        YEqualsMemory.switch(FunctionSwitch(null, on = false))
        press(CalculatorKey.ENTER, CalculatorKey.ENTER, CalculatorKey.CLEAR)
        assertEquals("2.5X+-0.6666666666667" to listOf(9), YEqualsMemory.equation(9) to YEqualsMemory.used())
        YEqualsMemory.setEquation(9, "")
        assertEquals("Done", submitted("④L1,L2,Y₀"))
        assertEquals("2.5X+-0.6666666666667", YEqualsMemory.equation(9))
        YEqualsMemory.switch(FunctionSwitch(null, on = true))

        // DIAGNOSTICS from Home is the MODE setting, and answers Done.
        assertEquals("Done", submitted("DiagnosticOn"))
        assertTrue(ModeSettingsMemory.isOn(ModeRow.STAT_DIAGNOSTICS))
        choose(CalculatorKey.DIGIT_8)
        press(CalculatorKey.UP, CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.CLEAR, CalculatorKey.DOWN, CalculatorKey.ENTER)
        assertEquals(
            listOf("y=a+bx", "a=-0.6666666667", "b=2.5", "r²=0.9868421053", "r=0.9933992678"), state.statisticsResults!!.rows
        )
        press(CalculatorKey.SECOND, CalculatorKey.MODE)

        // An error is corrected on Home, in the entry that the form made.
        CalculatorListMemory.set(CalculatorListName.L2, list("1"))
        CalculatorDisplayMemory.clearCurrent()
        choose(CalculatorKey.DIGIT_4)
        repeat(4) { press(CalculatorKey.DOWN) }
        press(CalculatorKey.ENTER)
        assertEquals(CalculatorError.DIMENSION_MISMATCH, state.homeError?.failure?.error)
        press(CalculatorKey.DIGIT_2)
        assertEquals(Triple(CalculatorView.HOME, "④L1,L2", 4), Triple(state.view, CalculatorDisplayMemory.current(), CalculatorDisplayMemory.cursorPosition()))
        CalculatorListMemory.set(CalculatorListName.L2, list("2", "4", "7"))
        press(CalculatorKey.ENTER)
        assertEquals(CalculatorView.STATISTICS_RESULTS, state.view, "A typed command shows the same screen")
        press(CalculatorKey.ENTER)

        // A missing list is asked for, and Clear leaves by way of an empty box.
        choose(CalculatorKey.DIGIT_2)
        press(CalculatorKey.CLEAR, CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.ENTER)
        assertEquals(CalculatorView.STATISTICS_FORM to 0, state.view to form.selectedRow)
        press(CalculatorKey.CLEAR)
        assertEquals(CalculatorView.HOME, state.view)

        // STAT WIZARDS off: the menu pastes, wherever the word is allowed.
        assertEquals("Done", submitted("STATWIZARD OFF"))
        choose(CalculatorKey.DIGIT_4)
        assertEquals(CalculatorView.HOME to "④", state.view to CalculatorDisplayMemory.current())
        assertEquals("LinReg(ax+b) ", CalculatorTokens.readable("④"))
        press(CalculatorKey.CLEAR)
        assertEquals("Done", submitted("STATWIZARD ON"))

        // VARS Statistics, and RegEQ as text in Y= and through RCL.
        fun statistics(vararg keys: CalculatorKey) = press(CalculatorKey.VARS, CalculatorKey.DIGIT_8, *keys)
        statistics(CalculatorKey.DIGIT_2)
        press(CalculatorKey.ADD)
        statistics(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_2)
        assertEquals("ⓧ+ⓐ", CalculatorDisplayMemory.current())
        press(CalculatorKey.ENTER)
        assertEquals("4.5", CalculatorDisplayMemory.allSubmitted().last().result)
        press(CalculatorKey.Y_EQUALS, CalculatorKey.DOWN)
        val selected = YEqualsMemory.selectedIndex
        YEqualsMemory.setEquation(selected, "")
        statistics(CalculatorKey.RIGHT, CalculatorKey.RIGHT, CalculatorKey.DIGIT_1)
        assertEquals(CalculatorView.Y_EQUALS to "2.5X+-0.6666666666667", state.view to YEqualsMemory.equation(selected))
        press(CalculatorKey.CLEAR, CalculatorKey.SECOND, CalculatorKey.STORE)
        statistics(CalculatorKey.DIGIT_2)
        press(CalculatorKey.ENTER)
        assertEquals("2", YEqualsMemory.equation(selected))
        listOf(0, selected).forEach { YEqualsMemory.setEquation(it, "") }
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0, CalculatorKey.CLOSE_PARENTHESIS)
        val names = CalculatorCatalog.entries.map { it.name }
        repeat(names.indexOf("LinReg(ax+b)") - state.catalog!!.selectedIndex) { press(CalculatorKey.DOWN) }
        press(CalculatorKey.ENTER)
        assertEquals("④", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
    }

    @Test
    fun everyRegressionRunsFromItsFormMenuCatalogAndName() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) = keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun choose(vararg keys: CalculatorKey) = press(CalculatorKey.STAT, CalculatorKey.RIGHT, *keys)
        val alpha = CalculatorKey.ALPHA
        val commands = listOf(
            Triple(listOf(CalculatorKey.DIGIT_3), "③", "Med-Med"), Triple(listOf(CalculatorKey.DIGIT_5), "⑤", "QuadReg"),
            Triple(listOf(CalculatorKey.DIGIT_6), "⑥", "CubicReg"), Triple(listOf(CalculatorKey.DIGIT_7), "⑦", "QuartReg"),
            Triple(listOf(CalculatorKey.DIGIT_9), "⑨", "LnReg"), Triple(listOf(CalculatorKey.DIGIT_0), "⑩", "ExpReg"),
            Triple(listOf(alpha, CalculatorKey.MATH), "⑪", "PwrReg"), Triple(listOf(alpha, CalculatorKey.APPS), "⑫", "Logistic"),
            Triple(listOf(alpha, CalculatorKey.PROGRAM), "⑬", "SinReg")
        )
        setLists((1..9).map(Int::toString), "2.1 3.9 7.2 12.6 20.1 28.4 35.3 40.2 42.9".split(' '))
        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()
        val names = CalculatorCatalog.entries.map { it.name }
        for ((keys, storage, name) in commands) {
            choose(*keys.toTypedArray())
            val form = state.statisticsForm!!
            assertEquals(CalculatorView.STATISTICS_FORM to storage, state.view to form.command.storage)
            repeat(form.fields.size) { press(CalculatorKey.DOWN) }
            press(CalculatorKey.ENTER)
            settle(controller)
            assertEquals(CalculatorView.STATISTICS_RESULTS to name, state.view to state.statisticsResults!!.title)
            assertTrue(state.statisticsResults!!.rows.drop(1).none { it.endsWith("=") }, "$name ${state.statisticsResults!!.rows}")
            val fromForm = CalculatorStatisticsMemory.current
            press(CalculatorKey.ENTER)
            assertEquals("Done", submitted(storage))
            assertEquals(fromForm, CalculatorStatisticsMemory.current, name)

            press(CalculatorKey.SECOND, CalculatorKey.DIGIT_0)
            val steps = names.indexOf(name) - state.catalog!!.selectedIndex
            repeat(steps) { press(CalculatorKey.DOWN) }
            repeat(-steps) { press(CalculatorKey.UP) }
            press(CalculatorKey.ENTER)
            assertEquals(storage to "$name ", CalculatorDisplayMemory.current() to CalculatorTokens.readable(storage))
            CalculatorDisplayMemory.clearCurrent()
        }

        // SinReg has boxes of its own, and Period takes an expression.
        setLists((0..11).map(Int::toString), "7.5 8 7.7 6.8 5.4 4 2.7 2.1 2.1 2.9 4.2 5.6".split(' '))
        choose(alpha, CalculatorKey.PROGRAM)
        val form = state.statisticsForm!!
        assertEquals(
            listOf("Iterations:3", "Xlist:L1", "Ylist:L2", "Period:", "Store RegEQ:"), form.fields.map { form.label(it) + form.box(it).text }
        )
        press(CalculatorKey.CLEAR, CalculatorKey.SIN, CalculatorKey.DECIMAL, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_6, CalculatorKey.DIGIT_0)
        press(CalculatorKey.DOWN, CalculatorKey.DOWN, CalculatorKey.DOWN)
        press(CalculatorKey.DIGIT_4, CalculatorKey.SECOND, CalculatorKey.POWER, CalculatorKey.ADD, CalculatorKey.NEGATIVE, CalculatorKey.DECIMAL, CalculatorKey.DIGIT_5)
        press(CalculatorKey.DOWN, CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.ENTER, CalculatorKey.ENTER, CalculatorKey.ENTER, CalculatorKey.ENTER)
        settle(controller)
        assertEquals(listOf("y=a*sin(bx+c)+d", "a=2.987142687", "b=0.5000346133"), state.statisticsResults!!.rows.take(3))
        assertEquals("⑬16,L1,L2,4π+-.5,Y₁", CalculatorDisplayMemory.allSubmitted().last().input)
        assertEquals(CalculatorStatisticsMemory.current.equation, YEqualsMemory.equation(0))
        press(CalculatorKey.CLEAR)
        // The place of an error is in the entry that the form made.
        choose(alpha, CalculatorKey.PROGRAM)
        press(CalculatorKey.CLEAR, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_7)
        repeat(5) { press(CalculatorKey.DOWN) }
        press(CalculatorKey.ENTER)
        settle(controller)
        assertEquals(CalculatorError.DOMAIN, state.homeError?.failure?.error)
        press(CalculatorKey.DIGIT_2)
        assertEquals("⑬17,L1,L2,4π+-.5,Y₁" to 1, CalculatorDisplayMemory.current() to CalculatorDisplayMemory.cursorPosition())
        CalculatorDisplayMemory.clearCurrent()

        // VARS Statistics: EQ has the coefficients, R² and PTS the median points.
        assertEquals("Done", submitted("⑦"))
        CalculatorDisplayMemory.clearCurrent()
        for ((steps, row, token) in listOf(
            Triple(2, CalculatorKey.DIGIT_4, "ⓒ"), Triple(2, CalculatorKey.DIGIT_5, "ⓓ"), Triple(2, CalculatorKey.DIGIT_6, "ⓔ"),
            Triple(2, CalculatorKey.DIGIT_9, "Ⓡ"), Triple(4, CalculatorKey.DIGIT_1, "❶"), Triple(4, CalculatorKey.DIGIT_6, "❻")
        )) {
            press(CalculatorKey.VARS, CalculatorKey.DIGIT_8)
            repeat(steps) { press(CalculatorKey.RIGHT) }
            press(row)
            assertEquals(CalculatorView.HOME to token, state.view to CalculatorDisplayMemory.current())
            CalculatorDisplayMemory.clearCurrent()
        }
        YEqualsMemory.setEquation(0, "")
    }

    private fun reloadLists() {
        resetListMemoryInMemory()
        CalculatorListMemory.javaClass.getDeclaredMethod("load").apply {
            isAccessible = true
        }.invoke(CalculatorListMemory)
    }

    @Test
    fun recallCopiesListContentsAndRefusesThemOutsideHomeAndListCells() {
        val controller = CalculatorSession().controller
        val state = controller.state
        fun press(vararg keys: CalculatorKey) =
            keys.forEach { controller.dispatch(CalculatorInputEvent(it)) }
        fun open() = press(CalculatorKey.SECOND, CalculatorKey.STORE)
        fun list(vararg values: String) = CalculatorListValue(values.map { CalculatorScalarValue(BigDecimal(it)) })

        CalculatorListMemory.set(CalculatorListName.L1, list("1", "-2.5", "0.0001"))
        assertTrue(CalculatorListMemory.createNamed("AB"))
        CalculatorListMemory.set("AB", list("7", "8"))
        val saved = Files.readString(testConfig.resolve("mi84_calc_lists.txt"))

        press(CalculatorKey.SECOND, CalculatorKey.MODE)
        CalculatorDisplayMemory.clearCurrent()
        open()
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_1, CalculatorKey.ENTER)
        assertEquals("{1,-2.5,1EE-4}", CalculatorDisplayMemory.current())

        // A user-named list comes from the menu; an empty built-in list is still a list.
        CalculatorDisplayMemory.clearCurrent()
        open()
        press(CalculatorKey.SECOND, CalculatorKey.STAT, CalculatorKey.ALPHA, CalculatorKey.MATH)
        assertEquals("AB", state.recall?.source?.label)
        press(CalculatorKey.ENTER)
        assertEquals("{7,8}", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()
        open()
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_2, CalculatorKey.ENTER)
        assertEquals("{}", CalculatorDisplayMemory.current())
        CalculatorDisplayMemory.clearCurrent()

        press(CalculatorKey.Y_EQUALS)
        val equation = YEqualsMemory.equation(YEqualsMemory.selectedIndex)
        open()
        press(CalculatorKey.SECOND, CalculatorKey.DIGIT_1, CalculatorKey.ENTER)
        assertEquals("Y= and WINDOW take real values only.", state.recall?.refusal)
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)
        // Its elements are welcome there, also as the text of another function.
        YEqualsMemory.setEquation(1, "L1(2)")
        press(CalculatorKey.WINDOW)
        val window = (0..8).map(WindowSettingsMemory::value)
        press(CalculatorKey.CLEAR)
        open()
        press(CalculatorKey.VARS, CalculatorKey.RIGHT, CalculatorKey.DIGIT_1, CalculatorKey.DIGIT_2, CalculatorKey.ENTER)
        assertEquals("L1(2)", WindowSettingsMemory.value(0))
        WindowSettingsMemory.restore(window)
        YEqualsMemory.setEquation(1, "")
        press(CalculatorKey.Y_EQUALS)
        open()
        assertEquals(equation, YEqualsMemory.equation(YEqualsMemory.selectedIndex))
        press(CalculatorKey.CLEAR, CalculatorKey.CLEAR)

        // List cells take the text; the header has no entry line for it.
        press(CalculatorKey.STAT, CalculatorKey.ENTER)
        assertEquals(CalculatorView.LIST_EDITOR, state.view)
        press(CalculatorKey.CLEAR)
        open()
        press(CalculatorKey.SECOND, CalculatorKey.STAT, CalculatorKey.DIGIT_1, CalculatorKey.ENTER)
        assertEquals("{1,-2.5,1EE-4}", state.listEditor?.entry)
        press(CalculatorKey.CLEAR, CalculatorKey.UP)
        open()
        assertEquals("Select a list cell first.", state.recall?.message)
        press(CalculatorKey.CLEAR)
        assertEquals(saved, Files.readString(testConfig.resolve("mi84_calc_lists.txt")))
    }

    @Suppress("UNCHECKED_CAST")
    private fun resetListMemoryInMemory() {
        CalculatorStatisticsMemory.store(CalculatorStatistics())
        val values = CalculatorListMemory.javaClass.getDeclaredField("values").apply {
            isAccessible = true
        }.get(CalculatorListMemory) as MutableMap<CalculatorListName, CalculatorListValue>
        CalculatorListName.entries.forEach { values[it] = CalculatorListValue(emptyList()) }
        (CalculatorListMemory.javaClass.getDeclaredField("namedValues").apply {
            isAccessible = true
        }.get(CalculatorListMemory) as MutableMap<String, CalculatorListValue>).clear()
        val order = CalculatorListMemory.javaClass.getDeclaredField("listOrder").apply {
            isAccessible = true
        }.get(CalculatorListMemory) as MutableList<String>
        order.clear()
        order += CalculatorListName.entries.map(CalculatorListName::token)
    }
}
