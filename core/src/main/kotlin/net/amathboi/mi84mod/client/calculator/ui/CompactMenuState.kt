package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorFunction
import net.amathboi.mi84mod.client.calculator.CalculatorListMemory
import net.amathboi.mi84mod.client.calculator.CalculatorListName
import net.amathboi.mi84mod.client.calculator.CalculatorMatrixMemory
import net.amathboi.mi84mod.client.calculator.CalculatorMatrixName
import net.amathboi.mi84mod.client.calculator.CalculatorStatisticsCommand
import net.amathboi.mi84mod.client.calculator.CalculatorStatisticsVariable
import net.amathboi.mi84mod.client.calculator.CalculatorSymbol
import net.amathboi.mi84mod.client.calculator.CalculatorToken
import net.amathboi.mi84mod.client.calculator.CalculatorWindowVariable
import net.amathboi.mi84mod.client.calculator.CalculatorYFunction
import net.amathboi.mi84mod.client.calculator.CalculatorZoomVariable
import net.amathboi.mi84mod.client.calculator.CalculatorParametricFunction
import net.amathboi.mi84mod.client.calculator.CalculatorPolarFunction
import net.amathboi.mi84mod.client.calculator.GraphCalculationKind
import net.amathboi.mi84mod.client.calculator.GraphTypeMemory
import net.amathboi.mi84mod.client.calculator.ModeSettingsMemory
import net.amathboi.mi84mod.client.calculator.RecallSource
import net.amathboi.mi84mod.client.calculator.ModeRow

enum class CompactMenuId {
    MATH,
    TEST,
    ANGLE,
    VARS,
    VARS_WINDOW,
    VARS_ZOOM,
    VARS_STATISTICS,
    Y_VARS_FUNCTION,
    Y_VARS_PARAMETRIC,
    Y_VARS_POLAR,
    Y_VARS_ON_OFF,
    STAT,
    LIST,
    MATRIX,
    DISTRIBUTIONS,
    CALCULATE
}

sealed interface CompactMenuAction {
    /**
     * [source] is the stored variable the token names, which RCL copies instead of the token.
     * [need] decides the origins that can use it.
     */
    data class InsertToken(
        val token: String,
        val source: RecallSource? = null,
        val need: CatalogNeed = CatalogNeed.REAL
    ) : CompactMenuAction
    data class BeginFractionTemplate(val mixedNumber: Boolean) : CompactMenuAction
    data object BeginPiecewise : CompactMenuAction
    data class OpenSubmenu(val definition: CompactMenuDefinition) : CompactMenuAction
    data object OpenListEditor : CompactMenuAction

    /** The form that asks for the lists of a STAT CALC [command]. */
    data class OpenStatisticsForm(val command: CalculatorStatisticsCommand) : CompactMenuAction

    /** The form that asks for the arguments of a DISTR [function] and pastes the call, or draws it. */
    data class OpenDistributionForm(val function: CalculatorFunction) : CompactMenuAction

    /** Inserts the text that [source] holds, as RCL does, because no token stands for it. */
    data class CopyContents(val source: RecallSource) : CompactMenuAction
    data object OpenSolver : CompactMenuAction
    data class OpenMatrixEditor(val name: CalculatorMatrixName) : CompactMenuAction

    /** Asks on the graph for what [kind] needs. */
    data class BeginGraphCalculation(val kind: GraphCalculationKind) : CompactMenuAction
    data object Unavailable : CompactMenuAction
}

data class CompactMenuItem(
    val hotkey: String,
    val label: String,
    val action: CompactMenuAction = CompactMenuAction.Unavailable
) {
    val available: Boolean get() = action != CompactMenuAction.Unavailable

    /** Whether the row leads to a stored variable when the menu was opened from RCL. */
    val recallable: Boolean
        get() = (action as? CompactMenuAction.OpenSubmenu)?.definition?.tabs?.any { tab -> tab.items.any { it.recallable } } == true ||
            action is CompactMenuAction.CopyContents || (action as? CompactMenuAction.InsertToken)?.source != null
}

data class CompactMenuTab(
    val label: String,
    val items: List<CompactMenuItem>
)

data class CompactMenuDefinition(
    val id: CompactMenuId,
    val tabs: List<CompactMenuTab>
)

/** Immutable compact-menu content kept outside rendering and controller routing. */
object CompactMenuDefinitions {
    private fun token(hotkey: String, token: CalculatorToken, label: String = token.display) =
        CompactMenuItem(
            hotkey,
            label,
            CompactMenuAction.InsertToken(token.entryText, RecallSource.of(token), CatalogNeed.of(token))
        )

    /** Pastes an editing template outside the registry. */
    private fun token(hotkey: String, label: String) =
        CompactMenuItem(hotkey, label, CompactMenuAction.InsertToken(label))

    private fun fraction(hotkey: String, label: String, mixedNumber: Boolean) =
        CompactMenuItem(
            hotkey,
            label,
            CompactMenuAction.BeginFractionTemplate(mixedNumber)
        )

    private fun unavailable(hotkey: String, label: String) =
        CompactMenuItem(hotkey, label)

    private fun listEditor(hotkey: String, label: String) =
        CompactMenuItem(hotkey, label, CompactMenuAction.OpenListEditor)

    private fun submenu(
        hotkey: String,
        label: String,
        definition: CompactMenuDefinition
    ) = CompactMenuItem(hotkey, label, CompactMenuAction.OpenSubmenu(definition))

    val math = CompactMenuDefinition(
        CompactMenuId.MATH,
        listOf(
            CompactMenuTab(
                "MATH",
                listOf(
                    token("1", CalculatorSymbol.TO_FRACTION),
                    token("2", CalculatorSymbol.TO_DECIMAL),
                    token("3", CalculatorSymbol.CUBED),
                    token("4", CalculatorFunction.CUBE_ROOT),
                    token("5", CalculatorFunction.INDEXED_ROOT),
                    token("6", CalculatorFunction.FUNCTION_MINIMUM),
                    token("7", CalculatorFunction.FUNCTION_MAXIMUM),
                    token("8", CalculatorFunction.NUMERICAL_DERIVATIVE),
                    token("9", CalculatorFunction.FUNCTION_INTEGRAL),
                    token("0", CalculatorFunction.SUMMATION),
                    token("A", CalculatorFunction.LOG_BASE),
                    CompactMenuItem("B", CalculatorFunction.PIECEWISE.display, CompactMenuAction.BeginPiecewise),
                    CompactMenuItem("C", "Numeric Solver...", CompactMenuAction.OpenSolver)
                )
            ),
            CompactMenuTab(
                "NUM",
                listOf(
                    token("1", CalculatorFunction.ABSOLUTE_VALUE),
                    token("2", CalculatorFunction.ROUND),
                    token("3", CalculatorFunction.INTEGER_PART),
                    token("4", CalculatorFunction.FRACTIONAL_PART),
                    token("5", CalculatorFunction.GREATEST_INTEGER),
                    token("6", CalculatorFunction.MINIMUM),
                    token("7", CalculatorFunction.MAXIMUM),
                    token("8", CalculatorFunction.LEAST_COMMON_MULTIPLE),
                    token("9", CalculatorFunction.GREATEST_COMMON_DIVISOR),
                    token("0", CalculatorFunction.REMAINDER),
                    token("A", CalculatorSymbol.IMPROPER_OR_MIXED),
                    token("B", CalculatorSymbol.FRACTION_OR_DECIMAL),
                    fraction("C", "Un/d", mixedNumber = true),
                    fraction("D", "n/d", mixedNumber = false)
                )
            ),
            CompactMenuTab(
                "CMPLX",
                listOf(
                    token("1", CalculatorFunction.CONJUGATE),
                    token("2", CalculatorFunction.REAL_PART),
                    token("3", CalculatorFunction.IMAGINARY_PART),
                    token("4", CalculatorFunction.ANGLE),
                    token("5", CalculatorFunction.ABSOLUTE_VALUE),
                    token("6", CalculatorSymbol.TO_RECTANGULAR),
                    token("7", CalculatorSymbol.TO_POLAR)
                )
            ),
            CompactMenuTab(
                "PROB",
                listOf(
                    token("1", CalculatorSymbol.RANDOM),
                    token("2", CalculatorSymbol.PERMUTATIONS),
                    token("3", CalculatorSymbol.COMBINATIONS),
                    token("4", CalculatorSymbol.FACTORIAL),
                    token("5", CalculatorFunction.RANDOM_INTEGER),
                    token("6", CalculatorFunction.RANDOM_NORMAL),
                    token("7", CalculatorFunction.RANDOM_BINOMIAL),
                    token("8", CalculatorFunction.RANDOM_INTEGERS_WITHOUT_REPETITION)
                )
            ),
            CompactMenuTab(
                "FRAC",
                listOf(
                    fraction("1", "n/d", mixedNumber = false),
                    fraction("2", "Un/d", mixedNumber = true),
                    token("3", CalculatorSymbol.FRACTION_OR_DECIMAL),
                    token("4", CalculatorSymbol.IMPROPER_OR_MIXED)
                )
            )
        )
    )

    /** Beginnings of a condition. Those with two sides leave the gap before `X` for the lower end. */
    private val conditions = listOf(
        "X≤", "X<", "X≥", "X>",
        "≤XandX≤", "<XandX<", "≤XandX<", "<XandX≤",
        "X=", "X≠",
        "abs(X)≤", "abs(X)<", "abs(X)≥", "abs(X)>", "abs(X)=", "abs(X)≠"
    )

    val test = CompactMenuDefinition(
        CompactMenuId.TEST,
        listOf(
            CompactMenuTab(
                "TEST",
                CalculatorSymbol.relations.mapIndexed { index, symbol ->
                    token((index + 1).toString(), symbol)
                }
            ),
            CompactMenuTab(
                "LOGIC",
                (CalculatorSymbol.booleanOperators + CalculatorFunction.NOT).mapIndexed { index, operator ->
                    token((index + 1).toString(), operator)
                }
            ),
            CompactMenuTab(
                "CONDITIONS",
                conditions.mapIndexed { index, text ->
                    val label = text.replace("abs(X)", "|X|").replace("and", " and ")
                    CompactMenuItem(HOTKEYS[index].toString(), label, CompactMenuAction.InsertToken(text))
                }
            )
        )
    )

    val angle = CompactMenuDefinition(
        CompactMenuId.ANGLE,
        listOf(
            CompactMenuTab(
                "ANGLE",
                listOf(
                    token("1", CalculatorSymbol.DEGREE),
                    token("2", CalculatorSymbol.MINUTES),
                    token("3", CalculatorSymbol.RADIAN),
                    token("4", CalculatorSymbol.TO_DMS),
                    token("5", CalculatorFunction.RECTANGULAR_TO_RADIUS),
                    token("6", CalculatorFunction.RECTANGULAR_TO_ANGLE),
                    token("7", CalculatorFunction.POLAR_TO_X),
                    token("8", CalculatorFunction.POLAR_TO_Y)
                )
            )
        )
    )

    val windowVariables = CompactMenuDefinition(
        CompactMenuId.VARS_WINDOW,
        listOf(
            CompactMenuTab(
                "X/Y",
                listOf(
                    token("1", CalculatorWindowVariable.X_MIN),
                    token("2", CalculatorWindowVariable.X_MAX),
                    token("3", CalculatorWindowVariable.X_SCALE),
                    token("4", CalculatorWindowVariable.Y_MIN),
                    token("5", CalculatorWindowVariable.Y_MAX),
                    token("6", CalculatorWindowVariable.Y_SCALE),
                    token("7", CalculatorWindowVariable.X_RESOLUTION),
                    token("8", CalculatorWindowVariable.DELTA_X),
                    unavailable("9", "ΔY"),
                    unavailable("0", "XFact"),
                    unavailable("A", "YFact"),
                    token("B", CalculatorWindowVariable.TRACE_STEP)
                )
            ),
            CompactMenuTab(
                "T/θ",
                CalculatorWindowVariable.entries.drop(CalculatorWindowVariable.T_MIN.ordinal)
                    .mapIndexed { index, field -> token("${index + 1}", field) }
            ),
            CompactMenuTab(
                "U/V/W",
                listOf(unavailable("1", "U/V/W variables"))
            )
        )
    )

    val zoomVariables = CompactMenuDefinition(
        CompactMenuId.VARS_ZOOM,
        listOf(
            CompactMenuTab(
                "ZX/ZY",
                listOf(
                    token("1", CalculatorZoomVariable.X_MIN),
                    token("2", CalculatorZoomVariable.X_MAX),
                    token("3", CalculatorZoomVariable.X_SCALE),
                    token("4", CalculatorZoomVariable.Y_MIN),
                    token("5", CalculatorZoomVariable.Y_MAX),
                    token("6", CalculatorZoomVariable.Y_SCALE),
                    token("7", CalculatorZoomVariable.X_RESOLUTION)
                )
            ),
            CompactMenuTab(
                "ZT/Zθ",
                CalculatorZoomVariable.entries.drop(CalculatorZoomVariable.T_MIN.ordinal)
                    .mapIndexed { index, field -> token("${index + 1}", field) }
            ),
            CompactMenuTab(
                "ZU",
                listOf(unavailable("1", "ZU variables"))
            )
        )
    )

    private fun variables(vararg variables: CalculatorStatisticsVariable): List<CompactMenuItem> =
        variables.mapIndexed { index, variable -> token(HOTKEYS[index].toString(), variable) }

    val statisticsVariables = CompactMenuDefinition(
        CompactMenuId.VARS_STATISTICS,
        listOf(
            CompactMenuTab(
                "XY",
                variables(
                    CalculatorStatisticsVariable.COUNT, CalculatorStatisticsVariable.MEAN_X,
                    CalculatorStatisticsVariable.SAMPLE_DEVIATION_X, CalculatorStatisticsVariable.DEVIATION_X,
                    CalculatorStatisticsVariable.MEAN_Y, CalculatorStatisticsVariable.SAMPLE_DEVIATION_Y,
                    CalculatorStatisticsVariable.DEVIATION_Y, CalculatorStatisticsVariable.MINIMUM_X,
                    CalculatorStatisticsVariable.MAXIMUM_X, CalculatorStatisticsVariable.MINIMUM_Y,
                    CalculatorStatisticsVariable.MAXIMUM_Y
                )
            ),
            CompactMenuTab(
                "Σ",
                variables(
                    CalculatorStatisticsVariable.SUM_X, CalculatorStatisticsVariable.SUM_X_SQUARED,
                    CalculatorStatisticsVariable.SUM_Y, CalculatorStatisticsVariable.SUM_Y_SQUARED, CalculatorStatisticsVariable.SUM_XY
                )
            ),
            CompactMenuTab(
                "EQ",
                listOf(
                    CompactMenuItem("1", "RegEQ", CompactMenuAction.CopyContents(RecallSource.RegressionEquation)),
                    token("2", CalculatorStatisticsVariable.A),
                    token("3", CalculatorStatisticsVariable.B),
                    token("4", CalculatorStatisticsVariable.C),
                    token("5", CalculatorStatisticsVariable.D),
                    token("6", CalculatorStatisticsVariable.E),
                    token("7", CalculatorStatisticsVariable.CORRELATION),
                    token("8", CalculatorStatisticsVariable.DETERMINATION),
                    token("9", CalculatorStatisticsVariable.POLYNOMIAL_DETERMINATION)
                )
            ),
            CompactMenuTab("TEST", listOf(unavailable("1", "Test variables"))),
            CompactMenuTab(
                "PTS",
                variables(
                    CalculatorStatisticsVariable.MEDIAN_X_1, CalculatorStatisticsVariable.MEDIAN_Y_1,
                    CalculatorStatisticsVariable.MEDIAN_X_2, CalculatorStatisticsVariable.MEDIAN_Y_2,
                    CalculatorStatisticsVariable.MEDIAN_X_3, CalculatorStatisticsVariable.MEDIAN_Y_3,
                    CalculatorStatisticsVariable.FIRST_QUARTILE, CalculatorStatisticsVariable.MEDIAN,
                    CalculatorStatisticsVariable.THIRD_QUARTILE
                )
            )
        )
    )

    val functionVariables = CompactMenuDefinition(
        CompactMenuId.Y_VARS_FUNCTION,
        listOf(
            CompactMenuTab(
                "FUNCTION",
                CalculatorYFunction.entries.map { token(it.number.toString(), it, label = it.name) }
            )
        )
    )

    val parametricVariables = CompactMenuDefinition(
        CompactMenuId.Y_VARS_PARAMETRIC,
        listOf(
            CompactMenuTab(
                "PARAMETRIC",
                CalculatorParametricFunction.entries.mapIndexed { index, name -> token(HOTKEYS[index].toString(), name) }
            )
        )
    )

    val polarVariables = CompactMenuDefinition(
        CompactMenuId.Y_VARS_POLAR,
        listOf(CompactMenuTab("POLAR", CalculatorPolarFunction.entries.mapIndexed { index, name -> token(HOTKEYS[index].toString(), name) }))
    )

    val functionSwitches = CompactMenuDefinition(
        CompactMenuId.Y_VARS_ON_OFF,
        listOf(
            CompactMenuTab("ON/OFF", listOf(token("1", CalculatorSymbol.FUNCTIONS_ON), token("2", CalculatorSymbol.FUNCTIONS_OFF)))
        )
    )

    val vars = CompactMenuDefinition(
        CompactMenuId.VARS,
        listOf(
            CompactMenuTab(
                "VARS",
                listOf(
                    submenu("1", "Window...", windowVariables),
                    submenu("2", "Zoom...", zoomVariables),
                    unavailable("3", "GDB..."),
                    unavailable("4", "Picture..."),
                    unavailable("5", "Image..."),
                    unavailable("6", "String..."),
                    unavailable("7", "Table..."),
                    submenu("8", "Statistics...", statisticsVariables)
                )
            ),
            CompactMenuTab(
                "Y-VARS",
                listOf(
                    submenu("1", "Function...", functionVariables),
                    submenu("2", "Parametric...", parametricVariables),
                    submenu("3", "Polar...", polarVariables),
                    submenu("4", "On/Off...", functionSwitches),
                    unavailable("5", "Sequence..."),
                    unavailable("6", "Background...")
                )
            )
        )
    )

    /** The CALC tab opens forms, or pastes the commands while STAT WIZARDS is off. */
    fun stat() = CompactMenuDefinition(
        CompactMenuId.STAT,
        listOf(
            CompactMenuTab(
                "EDIT",
                listOf(
                    listEditor("1", "Edit..."),
                    token("2", CalculatorFunction.SORT_ASCENDING),
                    token("3", CalculatorFunction.SORT_DESCENDING),
                    token("4", CalculatorSymbol.CLEAR_LISTS),
                    unavailable("5", "SetUpEditor")
                )
            ),
            CompactMenuTab("CALC", calculations()),
            CompactMenuTab("TESTS", listOf(unavailable("1", "Tests...")))
        )
    )

    private fun calculations(): List<CompactMenuItem> {
        val forms = ModeSettingsMemory.isOn(ModeRow.STAT_WIZARDS)
        fun command(hotkey: String, command: CalculatorStatisticsCommand) =
            if (forms) CompactMenuItem(hotkey, command.display, CompactMenuAction.OpenStatisticsForm(command)) else token(hotkey, command)
        return listOf(
            command("1", CalculatorStatisticsCommand.ONE_VARIABLE),
            command("2", CalculatorStatisticsCommand.TWO_VARIABLES),
            command("3", CalculatorStatisticsCommand.MEDIAN_MEDIAN),
            command("4", CalculatorStatisticsCommand.LINEAR_AX_B),
            command("5", CalculatorStatisticsCommand.QUADRATIC),
            command("6", CalculatorStatisticsCommand.CUBIC),
            command("7", CalculatorStatisticsCommand.QUARTIC),
            command("8", CalculatorStatisticsCommand.LINEAR_A_BX),
            command("9", CalculatorStatisticsCommand.LOGARITHMIC),
            command("0", CalculatorStatisticsCommand.EXPONENTIAL),
            command("A", CalculatorStatisticsCommand.POWER),
            command("B", CalculatorStatisticsCommand.LOGISTIC),
            command("C", CalculatorStatisticsCommand.SINUSOIDAL),
            unavailable("D", "Manual-Fit")
        )
    }

    fun list() = CompactMenuDefinition(
        CompactMenuId.LIST,
        listOf(
            CompactMenuTab(
                "NAMES",
                (CalculatorListName.entries.map(CalculatorListName::token) + CalculatorListMemory.namedNames())
                    .mapIndexed { index, name ->
                    CompactMenuItem(
                        when (index) {
                            in 0..5 -> (index + 1).toString()
                            in 6..31 -> ('A' + index - 6).toString()
                            else -> " "
                        },
                        name,
                        CompactMenuAction.InsertToken(
                            CalculatorListMemory.referenceToken(name),
                            RecallSource.NamedList(name),
                            CatalogNeed.LIST_NAME
                        )
                    )
                }
            ),
            CompactMenuTab(
                "OPS",
                listOf(
                    token("1", CalculatorFunction.SORT_ASCENDING),
                    token("2", CalculatorFunction.SORT_DESCENDING),
                    token("3", CalculatorFunction.DIMENSION),
                    token("4", CalculatorFunction.FILL),
                    token("5", CalculatorFunction.SEQUENCE),
                    token("6", CalculatorFunction.CUMULATIVE_SUM),
                    token("7", CalculatorFunction.DELTA_LIST),
                    unavailable("8", "Select("),
                    token("9", CalculatorFunction.AUGMENT),
                    token("0", CalculatorFunction.LISTS_TO_MATRIX),
                    token("A", CalculatorFunction.MATRIX_TO_LISTS),
                    CompactMenuItem(
                        "B",
                        "L (list name)",
                        CompactMenuAction.InsertToken(CalculatorListMemory.NAME_MARK.toString(), need = CatalogNeed.LIST_NAME)
                    )
                )
            ),
            CompactMenuTab(
                "MATH",
                listOf(
                    token("1", CalculatorFunction.MINIMUM),
                    token("2", CalculatorFunction.MAXIMUM),
                    token("3", CalculatorFunction.MEAN),
                    token("4", CalculatorFunction.MEDIAN),
                    token("5", CalculatorFunction.SUM),
                    token("6", CalculatorFunction.PRODUCT),
                    token("7", CalculatorFunction.STANDARD_DEVIATION),
                    token("8", CalculatorFunction.VARIANCE)
                )
            )
        )
    )

    /** Opens forms, or pastes the names while STAT WIZARDS is off. */
    fun distributions() = CompactMenuDefinition(
        CompactMenuId.DISTRIBUTIONS,
        listOf(
            CompactMenuTab("DISTR", formsOrNames(CalculatorFunction.distributions)),
            CompactMenuTab("DRAW", formsOrNames(CalculatorFunction.shades.keys))
        )
    )

    private fun formsOrNames(functions: Collection<CalculatorFunction>) = functions.mapIndexed { index, function ->
        val hotkey = HOTKEYS[index].toString()
        if (ModeSettingsMemory.isOn(ModeRow.STAT_WIZARDS)) {
            CompactMenuItem(hotkey, function.display, CompactMenuAction.OpenDistributionForm(function))
        } else {
            token(hotkey, function)
        }
    }

    private const val HOTKEYS = "1234567890ABCDEFG"

    /** The MATH tab in TI's order. */
    private val matrixMath = listOf(
        CalculatorFunction.DETERMINANT, CalculatorSymbol.TRANSPOSE, CalculatorFunction.DIMENSION,
        CalculatorFunction.FILL, CalculatorFunction.IDENTITY, CalculatorFunction.RANDOM_MATRIX,
        CalculatorFunction.AUGMENT, CalculatorFunction.MATRIX_TO_LISTS, CalculatorFunction.LISTS_TO_MATRIX,
        CalculatorFunction.CUMULATIVE_SUM, CalculatorFunction.ROW_ECHELON, CalculatorFunction.REDUCED_ROW_ECHELON,
        CalculatorFunction.ROW_SWAP, CalculatorFunction.ROW_ADD, CalculatorFunction.ROW_MULTIPLY,
        CalculatorFunction.ROW_MULTIPLY_ADD
    ).mapIndexed { index, command -> token(HOTKEYS[index].toString(), command) }

    /** NAMES and EDIT show the size of each matrix that is defined when the menu opens. */
    fun matrix(): CompactMenuDefinition {
        fun names(action: (CalculatorMatrixName) -> CompactMenuAction) =
            CalculatorMatrixName.entries.mapIndexed { index, name ->
                val size = CalculatorMatrixMemory.value(name)?.let { "  ${it.rows}×${it.columns}" }.orEmpty()
                CompactMenuItem(HOTKEYS[index].toString(), name.display + size, action(name))
            }
        return CompactMenuDefinition(
            CompactMenuId.MATRIX,
            listOf(
                CompactMenuTab("NAMES", names { CompactMenuAction.InsertToken(it.entryText, RecallSource.of(it), CatalogNeed.of(it)) }),
                CompactMenuTab("MATH", matrixMath),
                CompactMenuTab("EDIT", names(CompactMenuAction::OpenMatrixEditor))
            )
        )
    }

    /** The items for the curves of the graph type in use. */
    private fun calculate() = CompactMenuDefinition(
        CompactMenuId.CALCULATE,
        listOf(
            CompactMenuTab(
                "CALCULATE",
                GraphCalculationKind.of(GraphTypeMemory.type).mapIndexed { index, kind ->
                    CompactMenuItem("${index + 1}", kind.label, CompactMenuAction.BeginGraphCalculation(kind))
                }
            )
        )
    )

    fun get(id: CompactMenuId): CompactMenuDefinition = when (id) {
        CompactMenuId.MATH -> math
        CompactMenuId.TEST -> test
        CompactMenuId.ANGLE -> angle
        CompactMenuId.VARS -> vars
        CompactMenuId.VARS_WINDOW -> windowVariables
        CompactMenuId.VARS_ZOOM -> zoomVariables
        CompactMenuId.VARS_STATISTICS -> statisticsVariables
        CompactMenuId.Y_VARS_FUNCTION -> functionVariables
        CompactMenuId.Y_VARS_PARAMETRIC -> parametricVariables
        CompactMenuId.Y_VARS_POLAR -> polarVariables
        CompactMenuId.Y_VARS_ON_OFF -> functionSwitches
        CompactMenuId.STAT -> stat()
        CompactMenuId.LIST -> list()
        CompactMenuId.MATRIX -> matrix()
        CompactMenuId.DISTRIBUTIONS -> distributions()
        CompactMenuId.CALCULATE -> calculate()
    }
}

/**
 * Transient selection for one compact token menu. A chosen token goes to the entry line of [originView]
 * or its open [originFraction], and leaving without a choice goes back there. [origin] says what can be
 * entered; a screen without an entry line sends tokens to Home.
 */
class CompactMenuState(
    val definition: CompactMenuDefinition,
    val origin: CatalogOrigin,
    val originView: CalculatorView,
    val originFraction: FractionTemplateState?
) {
    private data class Frame(
        val definition: CompactMenuDefinition,
        var selectedTabIndex: Int = 0,
        val selectedItemIndices: MutableList<Int> =
            MutableList(definition.tabs.size) { 0 }
    )

    private val frames = mutableListOf(Frame(definition))
    private val frame: Frame get() = frames.last()

    val currentDefinition: CompactMenuDefinition get() = frame.definition
    val selectedTabIndex: Int get() = frame.selectedTabIndex
    val selectedTab: CompactMenuTab get() = currentDefinition.tabs[selectedTabIndex]

    var selectedItemIndex: Int
        get() = frame.selectedItemIndices[selectedTabIndex]
        set(value) {
            frame.selectedItemIndices[selectedTabIndex] =
                value.coerceIn(selectedTab.items.indices)
        }

    val selectedItem: CompactMenuItem get() = selectedTab.items[selectedItemIndex]

    /** Whether the origin cannot use [item]. Such a row does nothing. */
    fun refuses(item: CompactMenuItem): Boolean = when (val action = item.action) {
        is CompactMenuAction.InsertToken -> origin.menuRefusal(action.need)
        is CompactMenuAction.CopyContents -> origin.menuRefusal(CatalogNeed.REAL)
        // A shade is run from its form, so it needs no line to paste into.
        is CompactMenuAction.OpenDistributionForm ->
            if (action.function in CalculatorFunction.shades) null else origin.menuRefusal(CatalogNeed.REAL)
        is CompactMenuAction.BeginFractionTemplate -> origin.menuFractionRefusal()
        CompactMenuAction.BeginPiecewise -> origin.menuPiecewiseRefusal()
        else -> null
    } != null

    fun selectPreviousTab() {
        frame.selectedTabIndex = (selectedTabIndex - 1).mod(currentDefinition.tabs.size)
    }

    fun selectNextTab() {
        frame.selectedTabIndex = (selectedTabIndex + 1).mod(currentDefinition.tabs.size)
    }

    fun selectPreviousItem() {
        selectedItemIndex = (selectedItemIndex - 1).mod(selectedTab.items.size)
    }

    fun selectNextItem() {
        selectedItemIndex = (selectedItemIndex + 1).mod(selectedTab.items.size)
    }

    fun selectHotkey(hotkey: String): Boolean {
        val index = selectedTab.items.indexOfFirst { it.hotkey == hotkey }
        if (index < 0) return false
        selectedItemIndex = index
        return true
    }

    fun openSubmenu(definition: CompactMenuDefinition) {
        frames += Frame(definition)
    }

    /** Returns true when a nested level was closed; false means the root is already active. */
    fun navigateBack(): Boolean {
        if (frames.size == 1) return false
        frames.removeLast()
        return true
    }
}
