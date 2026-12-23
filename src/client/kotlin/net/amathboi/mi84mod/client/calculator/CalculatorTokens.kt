package net.amathboi.mi84mod.client.calculator

import net.amathboi.mi84mod.client.calculator.ui.ScreenMode

/** Whether the calculator still offers a token for entry or only keeps reading it. */
enum class CalculatorTokenAvailability { ENTERABLE, LEGACY }

/**
 * One item of the expression vocabulary the calculator recognizes today. The implementing constant
 * is the stable identity. [storage] is raw expression text already present in save files, so it must
 * not change; [display] is the menu label. Unimplemented menu rows are not tokens.
 */
sealed interface CalculatorToken {
    val storage: String

    /** Text inserted by a key or menu, including a function's opening parenthesis. */
    val entryText: String get() = storage
    val display: String get() = entryText

    /** Older spelling that remains readable; it is never rewritten or offered for new entry. */
    val legacyStorage: String? get() = null
    val availability: CalculatorTokenAvailability get() = CalculatorTokenAvailability.ENTERABLE
}

/**
 * Functions and the argument counts each value type accepts; a null range rejects that type.
 * Exact fractions are a display refinement of the real [FRACTION] and [MIXED_FRACTION] results.
 */
enum class CalculatorFunction(
    override val storage: String,
    val realArguments: IntRange? = null,
    val complexArguments: IntRange? = null,
    val listArguments: IntRange? = null,
    val matrixArguments: IntRange? = null,
    display: String? = null,
    override val availability: CalculatorTokenAvailability = CalculatorTokenAvailability.ENTERABLE
) : CalculatorToken {
    INVERSE_SINE("sin⁻¹", realArguments = 1..1),
    INVERSE_COSINE("cos⁻¹", realArguments = 1..1),
    INVERSE_TANGENT("tan⁻¹", realArguments = 1..1),
    RECTANGULAR_TO_RADIUS("R►Pr", realArguments = 2..2),
    RECTANGULAR_TO_ANGLE("R►Pθ", realArguments = 2..2),
    POLAR_TO_X("P►Rx", realArguments = 2..2),
    POLAR_TO_Y("P►Ry", realArguments = 2..2),
    MIXED_FRACTION("mixed", realArguments = 3..3, display = "Un/d"),
    LOG_BASE("logBASE", realArguments = 2..2, complexArguments = 2..2),
    /** Radicand-first root from early save files; menus insert index-first [INDEXED_ROOT]. */
    NTH_ROOT(
        "nthRoot", realArguments = 2..2, complexArguments = 2..2,
        availability = CalculatorTokenAvailability.LEGACY
    ),
    INDEXED_ROOT("root", realArguments = 2..2, complexArguments = 2..2, display = "x√("),
    CUBE_ROOT("cubeRoot", realArguments = 1..1, complexArguments = 1..1, display = "³√("),
    REMAINDER("remainder", realArguments = 2..2),
    FRACTION("frac", realArguments = 2..2, complexArguments = 2..2, display = "n/d"),
    SQUARE_ROOT("sqrt", realArguments = 1..1, complexArguments = 1..1),
    /** Prefix `nPr(n,r)` and `nCr(n,r)` from earlier versions; menus insert the infix symbols. */
    PERMUTATION("nPr", realArguments = 2..2, availability = CalculatorTokenAvailability.LEGACY),
    COMBINATION("nCr", realArguments = 2..2, availability = CalculatorTokenAvailability.LEGACY),
    INTEGER_PART("iPart", realArguments = 1..1, complexArguments = 1..1, matrixArguments = 1..1),
    FRACTIONAL_PART("fPart", realArguments = 1..1, complexArguments = 1..1, matrixArguments = 1..1),
    ROUND("round", realArguments = 1..2, complexArguments = 1..2, matrixArguments = 1..2),
    ABSOLUTE_VALUE("abs", realArguments = 1..1, complexArguments = 1..1, matrixArguments = 1..1),
    CONJUGATE("conj", realArguments = 1..1, complexArguments = 1..1),
    REAL_PART("real", realArguments = 1..1, complexArguments = 1..1),
    IMAGINARY_PART("imag", realArguments = 1..1, complexArguments = 1..1),
    ANGLE("angle", realArguments = 1..1, complexArguments = 1..1),
    MINIMUM("min", realArguments = 2..2, listArguments = 1..1),
    MAXIMUM("max", realArguments = 2..2, listArguments = 1..1),
    LEAST_COMMON_MULTIPLE("lcm", realArguments = 2..2),
    GREATEST_COMMON_DIVISOR("gcd", realArguments = 2..2),
    GREATEST_INTEGER("int", realArguments = 1..1, complexArguments = 1..1, matrixArguments = 1..1),
    SORT_ASCENDING("SortA", listArguments = 1..Int.MAX_VALUE),
    SORT_DESCENDING("SortD", listArguments = 1..Int.MAX_VALUE),
    DIMENSION("dim", listArguments = 1..1, matrixArguments = 1..1),
    FILL("Fill", listArguments = 2..2, matrixArguments = 2..2),
    SEQUENCE("seq", listArguments = 2..5),
    CUMULATIVE_SUM("cumSum", listArguments = 1..1, matrixArguments = 1..1),
    DELTA_LIST("ΔList", listArguments = 1..1),
    AUGMENT("augment", listArguments = 2..2, matrixArguments = 2..2),
    MEAN("mean", listArguments = 1..2),
    MEDIAN("median", listArguments = 1..2),
    SUM("sum", listArguments = 1..3),
    PRODUCT("prod", listArguments = 1..3),
    STANDARD_DEVIATION("stdDev", listArguments = 1..2),
    VARIANCE("variance", listArguments = 1..2),
    NOT("not", realArguments = 1..1),
    SINE("sin", realArguments = 1..1),
    COSINE("cos", realArguments = 1..1),
    TANGENT("tan", realArguments = 1..1),
    HYPERBOLIC_SINE("sinh", realArguments = 1..1),
    HYPERBOLIC_COSINE("cosh", realArguments = 1..1),
    HYPERBOLIC_TANGENT("tanh", realArguments = 1..1),
    INVERSE_HYPERBOLIC_SINE("sinh⁻¹", realArguments = 1..1),
    INVERSE_HYPERBOLIC_COSINE("cosh⁻¹", realArguments = 1..1),
    INVERSE_HYPERBOLIC_TANGENT("tanh⁻¹", realArguments = 1..1),
    COMMON_LOGARITHM("log", realArguments = 1..1, complexArguments = 1..1),
    NATURAL_LOGARITHM("ln", realArguments = 1..1, complexArguments = 1..1),
    NUMERICAL_DERIVATIVE("nDeriv", realArguments = 3..4),
    FUNCTION_INTEGRAL("fnInt", realArguments = 4..5),
    SUMMATION("Σ", realArguments = 4..4, complexArguments = 4..4),
    FUNCTION_MINIMUM("fMin", realArguments = 4..5),
    FUNCTION_MAXIMUM("fMax", realArguments = 4..5),

    /**
     * One to five pairs of a value and its condition, so only an even count is accepted. Its editor is a
     * template; [PiecewiseNotation] owns the stored text.
     */
    PIECEWISE("piecewise", realArguments = 2..10, complexArguments = 2..10),

    /** The only scalar function with braces in it: `solve(expression,variable,guess,{lower,upper})`. */
    SOLVE("solve", realArguments = 3..4),

    /** `rand(count)`. It is typed as [CalculatorSymbol.RANDOM] and a parenthesis, so no menu offers it. */
    RANDOM_LIST("rand", listArguments = 1..1),

    /** The next three make one value, or a list when a third argument counts its elements. */
    RANDOM_INTEGER("randInt", realArguments = 2..2, listArguments = 3..3),
    RANDOM_NORMAL("randNorm", realArguments = 2..2, listArguments = 3..3),
    RANDOM_BINOMIAL("randBin", realArguments = 2..2, listArguments = 3..3),
    RANDOM_INTEGERS_WITHOUT_REPETITION("randIntNoRep", listArguments = 2..3),

    DETERMINANT("det", matrixArguments = 1..1),
    IDENTITY("identity", matrixArguments = 1..1),

    /** The M is a sign of its own, because `randM(5)` was already `rand` times the variable M. */
    RANDOM_MATRIX("randⓂ", matrixArguments = 2..2, display = "randM("),
    MATRIX_TO_LISTS("Matr►list", matrixArguments = 2..Int.MAX_VALUE),
    LISTS_TO_MATRIX("List►matr", matrixArguments = 2..Int.MAX_VALUE),
    ROW_ECHELON("ref", matrixArguments = 1..1),
    REDUCED_ROW_ECHELON("rref", matrixArguments = 1..1),
    ROW_SWAP("rowSwap", matrixArguments = 3..3),
    ROW_ADD("row+", matrixArguments = 3..3),

    /** Their star is a sign of its own, because `2*row+(` would otherwise have two readings. */
    ROW_MULTIPLY("✱row", matrixArguments = 3..3, display = "*row("),
    ROW_MULTIPLY_ADD("✱row+", matrixArguments = 4..4, display = "*row+("),

    /** The DISTR menu, in its order. [listPositions] says which arguments may be lists. */
    NORMAL_DENSITY("normalpdf", realArguments = 1..3),
    NORMAL_PROBABILITY("normalcdf", realArguments = 2..4),

    /** One [CalculatorSymbol.tails] sign may follow its three numbers. */
    INVERSE_NORMAL("invNorm", realArguments = 1..3),
    INVERSE_T("invT", realArguments = 2..2),
    T_DENSITY("tpdf", realArguments = 2..2),
    T_PROBABILITY("tcdf", realArguments = 3..3),
    CHI_SQUARE_DENSITY("χ²pdf", realArguments = 2..2),
    CHI_SQUARE_PROBABILITY("χ²cdf", realArguments = 3..3),

    /** The F is a sign of its own, because it would complete the name of a list typed before it. */
    F_DENSITY("⒡pdf", realArguments = 3..3, display = "Fpdf("),
    F_PROBABILITY("⒡cdf", realArguments = 4..4, display = "Fcdf("),

    /** The next two list every count when the last argument, one count, is left out. */
    BINOMIAL_DENSITY("binompdf", realArguments = 3..3, listArguments = 2..2),
    BINOMIAL_PROBABILITY("binomcdf", realArguments = 3..3, listArguments = 2..2),
    INVERSE_BINOMIAL("invBinom", realArguments = 3..3),
    POISSON_DENSITY("poissonpdf", realArguments = 2..2),
    POISSON_PROBABILITY("poissoncdf", realArguments = 2..2),
    GEOMETRIC_DENSITY("geometpdf", realArguments = 2..2),
    GEOMETRIC_PROBABILITY("geometcdf", realArguments = 2..2),

    /** The DRAW tab of that menu: the arguments of a cumulative function, and a color number that may follow them all. */
    SHADE_NORMAL("ShadeNorm", realArguments = 2..5),
    SHADE_T("Shade_t", realArguments = 3..4),
    SHADE_CHI_SQUARE("Shadeχ²", realArguments = 3..4),
    SHADE_F("ShadeF", realArguments = 4..5);

    override val entryText: String = "$storage("
    override val display: String = display ?: entryText

    companion object {
        val hyperbolic = listOf(
            HYPERBOLIC_SINE, HYPERBOLIC_COSINE, HYPERBOLIC_TANGENT,
            INVERSE_HYPERBOLIC_SINE, INVERSE_HYPERBOLIC_COSINE, INVERSE_HYPERBOLIC_TANGENT
        )

        /**
         * Functions that evaluate their first argument again for each value of the variable named
         * in the second, with how deep each may be nested in that first argument.
         */
        val boundNesting = mapOf(
            NUMERICAL_DERIVATIVE to 2, FUNCTION_INTEGRAL to 1, SUMMATION to 1,
            FUNCTION_MINIMUM to 1, FUNCTION_MAXIMUM to 1, SOLVE to 1
        )

        val random = listOf(RANDOM_INTEGER, RANDOM_NORMAL, RANDOM_BINOMIAL) + RANDOM_LIST + RANDOM_INTEGERS_WITHOUT_REPETITION

        val distributions = entries.subList(NORMAL_DENSITY.ordinal, GEOMETRIC_PROBABILITY.ordinal + 1)
        private val densitiesOfOneValue = setOf(NORMAL_DENSITY, T_DENSITY, CHI_SQUARE_DENSITY, F_DENSITY)

        /** The distributions that may add up many terms. */
        val summedDistributions = distributions - densitiesOfOneValue

        /** The arguments of each distribution that take a list on the reference; every other one is a number. */
        fun listPositions(distribution: CalculatorFunction): IntRange = when (distribution) {
            T_DENSITY, CHI_SQUARE_DENSITY, POISSON_DENSITY, POISSON_PROBABILITY, GEOMETRIC_DENSITY, GEOMETRIC_PROBABILITY -> 0..1
            BINOMIAL_DENSITY, BINOMIAL_PROBABILITY -> 2..2
            else -> IntRange.EMPTY
        }

        /** Functions whose argument count alone decides between one value and a list. */
        val countedLists = listOf(RANDOM_INTEGER, RANDOM_NORMAL, RANDOM_BINOMIAL, BINOMIAL_DENSITY, BINOMIAL_PROBABILITY)

        /** Real functions that a matrix takes element by element. */
        val elementwise = entries.filter { it.matrixArguments != null && it.realArguments != null }.toSet()

        /** The function that knows the area of a shade, and the one whose curve it draws. */
        class Shading(val area: CalculatorFunction, val density: CalculatorFunction)

        val shades = mapOf(
            SHADE_NORMAL to Shading(NORMAL_PROBABILITY, NORMAL_DENSITY), SHADE_T to Shading(T_PROBABILITY, T_DENSITY),
            SHADE_CHI_SQUARE to Shading(CHI_SQUARE_PROBABILITY, CHI_SQUARE_DENSITY), SHADE_F to Shading(F_PROBABILITY, F_DENSITY)
        )

        /** With [CalculatorSymbol.CLEAR_LISTS] they only store or draw and answer Done. Only a Home entry of its own can be one. */
        val commands = listOf(FILL, SORT_ASCENDING, SORT_DESCENDING, MATRIX_TO_LISTS, LISTS_TO_MATRIX) + shades.keys

        /** Every other function reports DATA TYPE for a complex operand. */
        val complexCapable = entries.filter { it.complexArguments != null }.toSet()
        private val byStorage = entries.associateBy(CalculatorFunction::storage)

        fun fromStorage(storage: String): CalculatorFunction? = byStorage[storage]
    }
}

/** Operators, constants, markers and power templates with a fixed spelling. */
enum class CalculatorSymbol(override val storage: String, display: String? = null) : CalculatorToken {
    AND("and"),
    OR("or"),
    XOR("xor"),
    EQUAL("="),
    NOT_EQUAL("≠"),
    GREATER(">"),
    GREATER_OR_EQUAL("≥"),
    LESS("<"),
    LESS_OR_EQUAL("≤"),
    ANSWER("Ans"),
    SCIENTIFIC_EXPONENT("EE"),
    STORE("->"),
    TEN_POWER("10^("),
    EULER_POWER("e^("),
    PI("π"),
    EULER("e"),
    IMAGINARY_UNIT("i"),
    DEGREE("°"),
    MINUTES("'"),
    SECONDS("\""),
    RADIAN("ʳ"),
    FACTORIAL("!"),
    TRANSPOSE("ᵀ"),

    /**
     * What `x²`, `x⁻¹` and `³` type. They belong to the value before them, unlike the typed powers `^2`, `^-1` and
     * `^3`, which older versions stored for these keys too and which keep their meaning.
     */
    SQUARED("²"),
    RECIPROCAL("⁻¹"),
    CUBED("³"),

    /** One random number. Followed by a parenthesis it is [CalculatorFunction.RANDOM_LIST] instead. */
    RANDOM("rand"),

    /** Infix nPr and nCr. One stored character each, so text can never merge with the old `nPr(`. */
    PERMUTATIONS("ℙ", "nPr"),
    COMBINATIONS("ℂ", "nCr"),

    /** The command `ClrList L1,L2`. It has no parenthesis, and its space keeps the first name apart. */
    CLEAR_LISTS("ClrList ", "ClrList"),

    /** The command that erases every drawing over the graph. */
    CLEAR_DRAWINGS("ClrDraw"),

    /** `FnOn 1,3` and `FnOff 1,3` switch functions, all of them without a number. The space is like that of [CLEAR_LISTS]. */
    FUNCTIONS_ON("FnOn ", "FnOn"),
    FUNCTIONS_OFF("FnOff ", "FnOff"),

    /** Commands of one word, which choose a MODE setting. */
    DIAGNOSTICS_ON("DiagnosticOn"),
    DIAGNOSTICS_OFF("DiagnosticOff"),
    STAT_WIZARDS_ON("STATWIZARD ON"),
    STAT_WIZARDS_OFF("STATWIZARD OFF"),

    FUNCTION_GRAPHS("Func"),
    PARAMETRIC_GRAPHS("Param"),
    POLAR_GRAPHS("Polar"),
    NORMAL_NOTATION("Normal"),
    SCIENTIFIC_NOTATION("Sci"),
    ENGINEERING_NOTATION("Eng"),
    FLOATING_DECIMALS("Float"),
    DEGREE_MODE("Degree"),
    RADIAN_MODE("Radian"),
    REAL_MODE("Real"),
    RECTANGULAR_MODE("a+bi"),
    POLAR_MODE("re^θi"),
    FULL_SCREEN("Full"),
    HORIZONTAL_SCREEN("Horiz"),

    /** One sign each, because their letters are variables. */
    GRAPH_TABLE_SCREEN("◰", "G-T"),
    MATHPRINT("◳", "MATHPRINT"),
    CLASSIC("◱", "CLASSIC"),

    /** `Fix 3`, with the number of decimals. */
    FIXED_DECIMALS("Fix ", "Fix"),

    /** Commands of one word, which choose the coordinates of FORMAT. */
    RECTANGULAR_COORDINATES("RectGC"),
    POLAR_COORDINATES("PolarGC"),

    /** Display conversions of a result. Each ends a Home entry and changes no value or MODE. */
    TO_RECTANGULAR("►Rect"),
    TO_POLAR("►Polar"),
    TO_FRACTION("►Frac"),
    TO_DECIMAL("►Dec"),
    FRACTION_OR_DECIMAL("►F↔D"),
    IMPROPER_OR_MIXED("►n/d↔Un/d"),
    TO_DMS("►DMS"),

    /** The last argument of invNorm(: where the area lies. One sign each, because the letters are variables. */
    LEFT_TAIL("◧", "LEFT"),
    CENTER_TAIL("◫", "CENTER"),
    RIGHT_TAIL("◨", "RIGHT"),

    /** Around a matrix literal and each of its rows. A matrix name is one [CalculatorMatrixName] instead. */
    LEFT_BRACKET("["),
    RIGHT_BRACKET("]");

    override val display: String = display ?: storage

    companion object {
        val relations = listOf(EQUAL, NOT_EQUAL, GREATER, GREATER_OR_EQUAL, LESS, LESS_OR_EQUAL)
        val booleanOperators = listOf(AND, OR, XOR)

        /** The powers with a sign of their own, and their exponents. */
        val powerSigns = mapOf(SQUARED to 2, RECIPROCAL to -1, CUBED to 3)
        val countingOperators = listOf(PERMUTATIONS, COMBINATIONS)
        val tails = listOf(LEFT_TAIL, CENTER_TAIL, RIGHT_TAIL)
        val complexConversions = listOf(TO_RECTANGULAR, TO_POLAR)
        val fractionConversions = listOf(TO_FRACTION, TO_DECIMAL, FRACTION_OR_DECIMAL, IMPROPER_OR_MIXED)
        val conversions = complexConversions + fractionConversions + TO_DMS
        val functionSwitches = listOf(FUNCTIONS_ON, FUNCTIONS_OFF)

        /** The choice in MODE that each of these commands makes. */
        val modeCommands: Map<CalculatorSymbol, ModeChoice> = mapOf(
            DIAGNOSTICS_ON to ModeChoice(ModeRow.STAT_DIAGNOSTICS, "On"), DIAGNOSTICS_OFF to ModeChoice(ModeRow.STAT_DIAGNOSTICS, "Off"),
            STAT_WIZARDS_ON to ModeChoice(ModeRow.STAT_WIZARDS, "On"), STAT_WIZARDS_OFF to ModeChoice(ModeRow.STAT_WIZARDS, "Off"),
            FUNCTION_GRAPHS to ModeChoice(ModeRow.GRAPH_TYPE, GraphType.FUNCTION.label),
            PARAMETRIC_GRAPHS to ModeChoice(ModeRow.GRAPH_TYPE, GraphType.PARAMETRIC.label),
            POLAR_GRAPHS to ModeChoice(ModeRow.GRAPH_TYPE, GraphType.POLAR.label),
            NORMAL_NOTATION to ModeChoice(ModeRow.NUMBER_DISPLAY, "Normal"), SCIENTIFIC_NOTATION to ModeChoice(ModeRow.NUMBER_DISPLAY, "Sci"),
            ENGINEERING_NOTATION to ModeChoice(ModeRow.NUMBER_DISPLAY, "Eng"), FLOATING_DECIMALS to ModeChoice(ModeRow.DECIMAL_DISPLAY, "Float"),
            DEGREE_MODE to ModeChoice(ModeRow.ANGLE_UNIT, "Degree"), RADIAN_MODE to ModeChoice(ModeRow.ANGLE_UNIT, "Radian"),
            REAL_MODE to ModeChoice(ModeRow.COMPLEX_FORMAT, "Real"), RECTANGULAR_MODE to ModeChoice(ModeRow.COMPLEX_FORMAT, "a+bi"),
            POLAR_MODE to ModeChoice(ModeRow.COMPLEX_FORMAT, "re^(θi)"), FULL_SCREEN to ModeChoice(ModeRow.SCREEN, ScreenMode.FULL.label),
            HORIZONTAL_SCREEN to ModeChoice(ModeRow.SCREEN, ScreenMode.HORIZONTAL.label),
            GRAPH_TABLE_SCREEN to ModeChoice(ModeRow.SCREEN, ScreenMode.GRAPH_TABLE.label),
            MATHPRINT to ModeChoice(ModeRow.MATH_DISPLAY, MathDisplay.MATHPRINT.label),
            CLASSIC to ModeChoice(ModeRow.MATH_DISPLAY, MathDisplay.CLASSIC.label)
        )

        /** Stored as one sign that is not what the calculator shows for them. */
        val signs = countingOperators + tails + GRAPH_TABLE_SCREEN + MATHPRINT + CLASSIC

        /** Whether each of these commands chooses PolarGC. */
        val coordinateCommands = mapOf(RECTANGULAR_COORDINATES to false, POLAR_COORDINATES to true)

        /** The nPr or nCr sign stored as [character], if it is one. */
        fun countingOperator(character: Char?): CalculatorSymbol? =
            countingOperators.firstOrNull { it.storage.single() == character }
    }
}

/** A name that expands to an expression owned by another store when it is evaluated. */
sealed interface CalculatorNamedVariable : CalculatorToken

/** The name of one row of Y=, whatever graph type it belongs to. */
sealed interface CalculatorEquationName : CalculatorNamedVariable {
    /** Its place among the rows of all graph types; see [GraphType.slots]. */
    val slot: Int
}

/**
 * WINDOW fields. The first nine are in their editor and save-file order. The others belong to one graph type each and
 * start with a sign of their own that is shown as `T` or `θ`, because `Tmin(` already is the variable T times `min(`.
 */
enum class CalculatorWindowVariable(override val storage: String, override val display: String = storage) : CalculatorNamedVariable {
    X_MIN("Xmin"),
    X_MAX("Xmax"),
    X_SCALE("Xscl"),
    Y_MIN("Ymin"),
    Y_MAX("Ymax"),
    Y_SCALE("Yscl"),
    X_RESOLUTION("Xres"),
    DELTA_X("ΔX"),
    TRACE_STEP("TraceStep"),
    T_MIN("Ⓣmin", "Tmin"),
    T_MAX("Ⓣmax", "Tmax"),
    T_STEP("Ⓣstep", "Tstep"),
    THETA_MIN("Ⓞmin", "θmin"),
    THETA_MAX("Ⓞmax", "θmax"),
    THETA_STEP("Ⓞstep", "θstep")
}

/** ZoomSto copies of the window fields that VARS exposes. */
enum class CalculatorZoomVariable(val field: CalculatorWindowVariable) : CalculatorNamedVariable {
    X_MIN(CalculatorWindowVariable.X_MIN),
    X_MAX(CalculatorWindowVariable.X_MAX),
    X_SCALE(CalculatorWindowVariable.X_SCALE),
    Y_MIN(CalculatorWindowVariable.Y_MIN),
    Y_MAX(CalculatorWindowVariable.Y_MAX),
    Y_SCALE(CalculatorWindowVariable.Y_SCALE),
    X_RESOLUTION(CalculatorWindowVariable.X_RESOLUTION),
    T_MIN(CalculatorWindowVariable.T_MIN),
    T_MAX(CalculatorWindowVariable.T_MAX),
    T_STEP(CalculatorWindowVariable.T_STEP),
    THETA_MIN(CalculatorWindowVariable.THETA_MIN),
    THETA_MAX(CalculatorWindowVariable.THETA_MAX),
    THETA_STEP(CalculatorWindowVariable.THETA_STEP);

    override val storage: String = "Z${field.storage}"
    override val display: String = "Z${field.display}"
}

/**
 * Y= function references. New entries use the subscript spelling, which cannot be confused with the
 * scalar Y followed by a digit; raw `Y1` to `Y9` stay readable for existing save files. Raw `Y0` was
 * always Y times 0 there and still is. The order is that of the Y= screen.
 */
enum class CalculatorYFunction : CalculatorEquationName {
    Y1, Y2, Y3, Y4, Y5, Y6, Y7, Y8, Y9, Y0;

    override val slot: Int get() = ordinal
    val number: Int = (ordinal + 1) % 10
    val subscript: String = "₀₁₂₃₄₅₆₇₈₉"[number].toString()
    override val storage: String = "Y$subscript"
    override val legacyStorage: String? = name.takeIf { number != 0 }

    companion object {
        fun numbered(number: Int): CalculatorYFunction = entries.first { it.number == number }
    }
}

/**
 * The rows of the six pairs in PARAMETRIC, in the order of the Y= screen. Each name is one token, whose small `ᴛ` keeps it
 * apart from X, from T and from the function names.
 */
enum class CalculatorParametricFunction : CalculatorEquationName {
    X1, Y1, X2, Y2, X3, Y3, X4, Y4, X5, Y5, X6, Y6;

    override val slot: Int get() = CalculatorYFunction.entries.size + ordinal
    override val storage: String = "${name[0]}${"₀₁₂₃₄₅₆"[ordinal / 2 + 1]}ᴛ"
}

/** The functions of POLAR. The small number keeps each name apart from the variable R and from the r of a regression. */
enum class CalculatorPolarFunction : CalculatorEquationName {
    R1, R2, R3, R4, R5, R6;

    override val slot: Int get() = CalculatorYFunction.entries.size + CalculatorParametricFunction.entries.size + ordinal
    override val storage: String = "r${"₁₂₃₄₅₆"[ordinal]}"
}

/** One spelling found in an expression. [text] is what is stored there, possibly a legacy alias. */
data class CalculatorTokenMatch<out T : CalculatorToken>(val token: T, val text: String)

/**
 * Longest-spelling-first recognition for one group of tokens, so `logBASE` wins over `log` and
 * `ZXmin` over `Xmin`. Case matters, and identical spellings within a group are rejected.
 */
class CalculatorTokenTable<T : CalculatorToken>(
    tokens: Iterable<T>,
    spelling: (T) -> String = CalculatorToken::entryText
) {
    private val spellings: List<CalculatorTokenMatch<T>> = tokens.flatMap { token ->
        listOfNotNull(spelling(token), token.legacyStorage).map { CalculatorTokenMatch(token, it) }
    }.sortedByDescending { it.text.length }

    init {
        require(spellings.distinctBy { it.text }.size == spellings.size) { "Ambiguous token spelling" }
    }

    fun startingAt(expression: String, position: Int): CalculatorTokenMatch<T>? =
        spellings.firstOrNull { expression.startsWith(it.text, position) }

    fun endingAt(expression: String, position: Int): CalculatorTokenMatch<T>? =
        spellings.firstOrNull { (_, text) ->
            position >= text.length &&
                expression.regionMatches(position - text.length, text, 0, text.length)
        }
}

/** The complete recognized vocabulary. User-named `@NAME` lists are data, not registry entries. */
object CalculatorTokens {
    val namedVariables: List<CalculatorNamedVariable> =
        CalculatorWindowVariable.entries + CalculatorZoomVariable.entries + GraphType.equations

    val all: List<CalculatorToken> =
        CalculatorFunction.entries + CalculatorSymbol.entries + namedVariables +
            CalculatorVariable.entries + CalculatorListName.entries + CalculatorMatrixName.entries +
            CalculatorStatisticsVariable.entries + CalculatorStatisticsCommand.entries

    /** Signs stored as one character that is not what the calculator shows for them. */
    private val coded: Map<Char, String> =
        (CalculatorSymbol.signs + CalculatorMatrixName.entries + CalculatorStatisticsVariable.entries)
            .associate { it.storage.single() to it.display } +
            CalculatorStatisticsCommand.entries.associate { it.symbol to "${it.display} " } + mapOf('Ⓜ' to "M", 'Ⓣ' to "T", 'Ⓞ' to "θ", '✱' to "*", '⒡' to "F")

    /** [text] as it is shown and spoken, with the name of every sign that is stored as one character. */
    fun readable(text: String): String =
        if (text.none(coded::containsKey)) text else text.map { coded[it] ?: it.toString() }.joinToString("")

    /** Function identifiers without their parenthesis, as the expression parsers read them. */
    val functionIdentifiers = CalculatorTokenTable(CalculatorFunction.entries, CalculatorFunction::storage)
    val namedVariableNames = CalculatorTokenTable(namedVariables)

    /** dim(, cumSum( and augment( also take matrices, so only a list in their arguments makes them list forms. */
    private val listOnlyFunctions = CalculatorFunction.entries.filter {
        it.listArguments != null && it.realArguments == null && it.complexArguments == null && it.matrixArguments == null
    }

    /**
     * Whether [expression] names a list, holds a list literal or calls a list-only function, for readers
     * that know no lists and would take `L1` for scalar L times 1. The
     * bounds of solve( only look like a list; one named inside them still counts.
     */
    fun refersToList(expression: String): Boolean {
        val bounds = solverBoundBraces(expression)
        return expression.withIndex().any { (index, it) ->
            it == '@' || (it == '{' || it == '}') && index !in bounds
        } ||
            CalculatorListName.entries.any { it.storage in expression } ||
            listOnlyFunctions.any { it.entryText in expression } ||
            CalculatorSymbol.CENTER_TAIL.storage in expression ||
            CalculatorFunction.countedLists.any { makesList(expression, it) }
    }

    /** Whether a call of [function] in [expression] has the argument that counts list elements. */
    private fun makesList(expression: String, function: CalculatorFunction): Boolean {
        val opener = function.entryText
        return generateSequence(expression.indexOf(opener)) { expression.indexOf(opener, it + 1) }
            .takeWhile { it >= 0 }
            .any { argumentCount(expression, it + opener.length) in checkNotNull(function.listArguments) }
    }

    /** Arguments from [start] to the `)` of their call, or to the end when it is left out. */
    private fun argumentCount(expression: String, start: Int): Int {
        var depth = 0
        var count = 1
        for (position in start until expression.length) {
            when (expression[position]) {
                '(', '{', '[' -> depth++
                ')', '}', ']' -> if (--depth < 0) return count
                ',' -> if (depth == 0) count++
            }
        }
        return count
    }

    /** Where the braces around the fourth argument of each solve( are. */
    private fun solverBoundBraces(expression: String): Set<Int> {
        val solve = CalculatorFunction.SOLVE.entryText
        if (solve !in expression) return emptySet()
        val braces = mutableSetOf<Int>()
        var call = expression.indexOf(solve)
        while (call >= 0) {
            var depth = 0
            var argument = 1
            var opening: Int? = null
            for (position in call + solve.length until expression.length) {
                val character = expression[position]
                if (depth == 0 && character == ')') break
                when (character) {
                    '(', '{' -> {
                        if (depth == 0 && argument == BOUNDS_ARGUMENT && character == '{') opening = position
                        depth++
                    }
                    ')', '}' -> {
                        depth--
                        if (depth == 0 && character == '}') opening?.let { braces += listOf(it, position) }
                        opening = opening.takeUnless { depth == 0 }
                    }
                    ',' -> if (depth == 0) argument++
                }
            }
            call = expression.indexOf(solve, call + 1)
        }
        return braces
    }

    private const val BOUNDS_ARGUMENT = 4
}
