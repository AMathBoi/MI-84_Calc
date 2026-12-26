package net.amathboi.mi84mod.client.calculator.ui

import net.amathboi.mi84mod.client.calculator.CalculatorFunction
import net.amathboi.mi84mod.client.calculator.CalculatorListName
import net.amathboi.mi84mod.client.calculator.CalculatorStatisticsCommand
import net.amathboi.mi84mod.client.calculator.CalculatorSymbol
import net.amathboi.mi84mod.client.calculator.CalculatorToken
import net.amathboi.mi84mod.client.calculator.CalculatorYFunction
import net.amathboi.mi84mod.client.calculator.input.CalculatorCommand

/** How a chosen entry reaches the editor. Every action uses a route the keys or menus already use. */
sealed interface CatalogAction {
    data class Paste(val text: String) : CatalogAction
    data class Press(val command: CalculatorCommand) : CatalogAction
    data class BeginFraction(val mixedNumber: Boolean) : CatalogAction
    data object BeginPiecewise : CatalogAction
}

/** What an entry works on, which decides the editors that can use it. */
enum class CatalogNeed {
    REAL, COMPLEX, LIST,

    /** Names that a form can ask for. Everywhere else they stand for their contents. */
    LIST_NAME, Y_NAME,

    /**
     * A command that only stores or draws something, or a whole matrix that RCL copies. Other matrix tokens are
     * REAL, because `det(` or an element makes a number of them.
     */
    COMMAND,

    /** Chooses how the answer of a Home entry is shown, so it means nothing in a field or cell. */
    ANSWER_DISPLAY;

    /** Whether menus outside Home refuse it, even where they pass other text on. */
    val homeOnly get() = this == COMPLEX || this == ANSWER_DISPLAY || this == COMMAND

    companion object {
        /** COMPLEX marks tokens that are useless where only real results are taken. */
        fun of(token: CalculatorToken): CatalogNeed = when {
            token in CalculatorSymbol.fractionConversions || token == CalculatorSymbol.TO_DMS -> ANSWER_DISPLAY
            token == CalculatorSymbol.IMAGINARY_UNIT || token in CalculatorSymbol.complexConversions -> COMPLEX
            token is CalculatorListName -> LIST_NAME
            token is CalculatorYFunction -> Y_NAME
            token == CalculatorSymbol.CLEAR_LISTS || token == CalculatorSymbol.CLEAR_DRAWINGS || token in CalculatorFunction.commands ||
                token is CalculatorStatisticsCommand || token in CalculatorSymbol.modeCommands ||
                token == CalculatorSymbol.FIXED_DECIMALS || token in CalculatorSymbol.coordinateCommands || token in CalculatorSymbol.functionSwitches -> COMMAND
            token !is CalculatorFunction -> REAL
            token == CalculatorFunction.DIMENSION -> LIST
            token.realArguments == null && token.complexArguments == null && token.matrixArguments == null -> LIST
            else -> REAL
        }
    }
}

/**
 * One CATALOG row. [letter] is the letter it is filed under, or null in the symbol section after Z.
 * [syntax] and [note] describe what MI-84 accepts, which can be less than TI does.
 */
class CatalogEntry(
    val name: String,
    val action: CatalogAction,
    val need: CatalogNeed,
    val letter: Char?,
    val syntax: List<String>,
    val note: String,
    private val function: CalculatorFunction? = null
) {
    /** Accepted value types, read from the function's own evaluator ranges. */
    val accepts: String? = function?.takeIf { it !in CalculatorFunction.random }?.let {
        val scalar = when {
            it.complexArguments != null -> "real or complex values"
            it.realArguments != null -> "real values"
            else -> return@let null
        }
        val other = if (it.listArguments != null && it !in CalculatorFunction.countedLists) " or one list" else if (it.matrixArguments != null) " or a matrix" else ""
        "Takes $scalar$other."
    }
}

/**
 * The CATALOG commands MI-84 can already run, in the order the reference simulator lists them.
 * This is part of TI's catalog, not all of it. To add a command, give its token here once the
 * evaluator supports it; navigation, help and the allowed editors follow from the entry.
 */
object CalculatorCatalog {
    private const val NO_ARGUMENTS = "No arguments."
    private const val ALONE = "A Home entry of its own."
    private const val REGRESSION_ARGUMENTS = "[Xlist,Ylist,frequencies,Yn]"
    private const val HYPERBOLIC_NOTE = "The MODE angle unit does not apply."
    private const val SHADE_NOTE = "Colors are 10 to 24, BLUE unless given. A Home entry of its own."

    private fun function(
        token: CalculatorFunction,
        arguments: String,
        note: String,
        vararg otherArguments: String,
        name: String = token.display,
        letter: Char? = name.first().uppercaseChar()
    ) = CatalogEntry(
        name,
        CatalogAction.Paste(token.entryText),
        CatalogNeed.of(token),
        letter,
        (listOf(arguments) + otherArguments).map { "${name.removeSuffix("(")}($it)" },
        note,
        token
    )

    private fun token(
        token: CalculatorToken,
        syntax: String,
        note: String,
        letter: Char? = null,
        name: String = token.display
    ) = CatalogEntry(
        name,
        CatalogAction.Paste(token.entryText),
        CatalogNeed.of(token),
        letter,
        listOf(syntax),
        note
    )

    private fun statistics(command: CalculatorStatisticsCommand, arguments: String, letter: Char, note: String) =
        token(command, "${command.display} $arguments", "$note A Home entry of its own.", letter)

    /** A command of one word that makes the same choice as MODE. */
    private fun mode(token: CalculatorSymbol, letter: Char, effect: String) =
        token(token, token.display, "$effect. The same as MODE ${CalculatorSymbol.modeCommands.getValue(token).option}. $ALONE", letter)

    private fun conversion(token: CalculatorSymbol, letter: Char, note: String) =
        token(token, "value${token.display}", note, letter)

    private fun key(
        name: String,
        command: CalculatorCommand,
        syntax: String,
        note: String,
        need: CatalogNeed = CatalogNeed.REAL
    ) = CatalogEntry(name, CatalogAction.Press(command), need, null, listOf(syntax), note)

    private fun fraction(name: String, mixedNumber: Boolean, note: String) = CatalogEntry(
        name,
        CatalogAction.BeginFraction(mixedNumber),
        CatalogNeed.REAL,
        name.first().uppercaseChar(),
        listOf(name),
        note
    )

    val entries: List<CatalogEntry> = listOf(
        function(CalculatorFunction.ABSOLUTE_VALUE, "value", "Distance from zero."),
        token(CalculatorSymbol.AND, "valueA and valueB", "1 if both are nonzero, otherwise 0.", 'A'),
        function(CalculatorFunction.ANGLE, "value", "Polar angle, in the MODE angle unit."),
        token(CalculatorSymbol.ANSWER, "Ans", "The last answer. $NO_ARGUMENTS", 'A'),
        function(CalculatorFunction.AUGMENT, "listA,listB", "Joins two lists, or the columns of two matrices.", "matrixA,matrixB"),
        mode(CalculatorSymbol.RECTANGULAR_MODE, 'A', "Allows complex answers and shows them as a+bi"),
        function(CalculatorFunction.BINOMIAL_PROBABILITY, "trials,p[,x]", "Chance of at most x successes, or a list for every count without x."),
        function(CalculatorFunction.BINOMIAL_DENSITY, "trials,p[,x]", "Chance of exactly x successes, or a list for every count without x."),
        token(CalculatorSymbol.CENTER_TAIL, "invNorm(area,μ,σ,CENTER)", "Asks invNorm( for both ends of an area around the mean.", 'C'),
        function(CalculatorFunction.CHI_SQUARE_PROBABILITY, "lower,upper,df", "Chi-square probability between two values.", letter = 'C'),
        function(CalculatorFunction.CHI_SQUARE_DENSITY, "x,df", "Chi-square density.", letter = 'C'),
        mode(CalculatorSymbol.CLASSIC, 'C', "Types and shows expressions on one line"),
        token(CalculatorSymbol.CLEAR_DRAWINGS, "ClrDraw", "Erases every drawing. Y= and plots stay. A Home entry of its own.", 'C'),
        token(
            CalculatorSymbol.CLEAR_LISTS, "ClrList listname[,listname...]", "Empties stored lists. A Home entry of its own.", 'C'
        ),
        function(CalculatorFunction.CONJUGATE, "value", "Complex conjugate: a+bi becomes a-bi."),
        function(CalculatorFunction.COSINE, "angle", "Uses the MODE angle unit."),
        function(CalculatorFunction.INVERSE_COSINE, "value", "Answers in the MODE angle unit."),
        function(CalculatorFunction.HYPERBOLIC_COSINE, "value", HYPERBOLIC_NOTE),
        function(CalculatorFunction.INVERSE_HYPERBOLIC_COSINE, "value", "For values of 1 or more. $HYPERBOLIC_NOTE"),
        statistics(
            CalculatorStatisticsCommand.CUBIC, REGRESSION_ARGUMENTS, 'C',
            "Fits y=ax³+bx²+cx+d. Residuals go to RESID."
        ),
        function(CalculatorFunction.CUMULATIVE_SUM, "list", "Running totals of a list, or down each column of a matrix.", "matrix"),
        conversion(CalculatorSymbol.TO_DECIMAL, 'D', "Shows the answer in decimals. Ends the entry."),
        mode(CalculatorSymbol.DEGREE_MODE, 'D', "Measures angles in degrees"),
        function(CalculatorFunction.DETERMINANT, "matrix", "Determinant of a square matrix."),
        token(CalculatorSymbol.DIAGNOSTICS_OFF, "DiagnosticOff", "Hides r² and r with a regression. $NO_ARGUMENTS", 'D'),
        token(CalculatorSymbol.DIAGNOSTICS_ON, "DiagnosticOn", "Shows r² and r with a regression. $NO_ARGUMENTS", 'D'),
        function(
            CalculatorFunction.DIMENSION, "list",
            "Elements of a list, or rows and columns of a matrix. A size→dim(name) changes them.", "matrix"
        ),
        conversion(CalculatorSymbol.TO_DMS, 'D', "Shows a real answer in degrees, minutes and seconds. Ends the entry."),
        token(CalculatorSymbol.EULER, "e", "About 2.71828. $NO_ARGUMENTS", 'E'),
        token(CalculatorSymbol.EULER_POWER, "e^(power)", "e raised to a power.", 'E'),
        token(CalculatorSymbol.SCIENTIFIC_EXPONENT, "valueEEexponent", "Times ten to a whole exponent.", 'E'),
        mode(CalculatorSymbol.ENGINEERING_NOTATION, 'E', "Shows numbers with powers of ten in steps of three"),
        statistics(
            CalculatorStatisticsCommand.EXPONENTIAL, REGRESSION_ARGUMENTS, 'E',
            "Fits y=a(b^x), for y above 0. Residuals go to RESID."
        ),
        function(CalculatorFunction.F_PROBABILITY, "lower,upper,dfNumer,dfDenom", "F probability between two values."),
        conversion(CalculatorSymbol.FRACTION_OR_DECIMAL, 'F', "Changes a fraction to decimals or back. Ends the entry."),
        function(CalculatorFunction.FILL, "value,listname", "Sets every element of a stored list or matrix. A Home entry of its own.",
            "value,matrixname"),
        token(CalculatorSymbol.FIXED_DECIMALS, "Fix decimals", "Shows 0 to 9 decimals. $ALONE", 'F'),
        mode(CalculatorSymbol.FLOATING_DECIMALS, 'F', "Shows as many decimals as a number has"),
        function(
            CalculatorFunction.FUNCTION_MAXIMUM, "expression,variable,lower,upper[,tolerance]",
            "Where the expression is largest, or one such place; tolerance is 1E-5 unless given."
        ),
        function(
            CalculatorFunction.FUNCTION_MINIMUM, "expression,variable,lower,upper[,tolerance]",
            "Where the expression is smallest, or one such place; tolerance is 1E-5 unless given."
        ),
        function(
            CalculatorFunction.FUNCTION_INTEGRAL, "expression,variable,lower,upper[,tolerance]",
            "Estimates the integral; tolerance is 1E-5 unless given. ON or Clear stops it."
        ),
        token(CalculatorSymbol.FUNCTIONS_OFF, "FnOff [number,...]", "Switches the curves of the graph type off, all of them without a number. 0 is Y₀, 1 is X₁ᴛ,Y₁ᴛ or r₁. A Home entry of its own.", 'F'),
        token(CalculatorSymbol.FUNCTIONS_ON, "FnOn [number,...]", "Switches the curves of the graph type on, all of them without a number. 0 is Y₀, 1 is X₁ᴛ,Y₁ᴛ or r₁. A Home entry of its own.", 'F'),
        function(CalculatorFunction.FRACTIONAL_PART, "value", "The part after the decimal point."),
        function(CalculatorFunction.F_DENSITY, "x,dfNumer,dfDenom", "F density."),
        conversion(CalculatorSymbol.TO_FRACTION, 'F', "Shows a simple fraction if one matches. Ends the entry."),
        mode(CalculatorSymbol.FULL_SCREEN, 'F', "Gives every screen the whole LCD"),
        token(CalculatorSymbol.FUNCTION_GRAPHS, "Func", "Graphs Y₁ to Y₀ over X. The same as MODE Function. A Home entry of its own.", 'F'),
        function(CalculatorFunction.GREATEST_COMMON_DIVISOR, "valueA,valueB", "Greatest common divisor."),
        function(CalculatorFunction.GEOMETRIC_PROBABILITY, "p,x", "Chance that the first success comes by trial x."),
        function(CalculatorFunction.GEOMETRIC_DENSITY, "p,x", "Chance that the first success comes at trial x."),
        mode(CalculatorSymbol.GRAPH_TABLE_SCREEN, 'G', "Shows the table to the right of the graph"),
        mode(CalculatorSymbol.HORIZONTAL_SCREEN, 'H', "Shows the graph over Home, Y= and other screens"),
        token(CalculatorSymbol.IMAGINARY_UNIT, "i", "Imaginary unit. $NO_ARGUMENTS", 'I'),
        function(CalculatorFunction.IDENTITY, "size", "Square matrix with ones from corner to corner."),
        function(CalculatorFunction.IMAGINARY_PART, "value", "The imaginary part, without i."),
        function(CalculatorFunction.INVERSE_BINOMIAL, "area,trials,p", "Fewest successes whose binomcdf( reaches the area."),
        function(CalculatorFunction.GREATEST_INTEGER, "value", "Largest integer not above the value."),
        function(CalculatorFunction.INVERSE_NORMAL, "area[,μ,σ[,tail]]", "Value with the area below it, or placed by LEFT, CENTER or RIGHT. μ is 0 and σ is 1 unless given."),
        function(CalculatorFunction.INVERSE_T, "area,df", "Value of the t distribution with the area below it."),
        function(CalculatorFunction.INTEGER_PART, "value", "The part before the decimal point."),
        function(CalculatorFunction.LEAST_COMMON_MULTIPLE, "valueA,valueB", "Least common multiple."),
        token(CalculatorSymbol.LEFT_TAIL, "invNorm(area,μ,σ,LEFT)", "Tells invNorm( that the area lies below the value, as without it.", 'L'),
        statistics(
            CalculatorStatisticsCommand.LINEAR_A_BX, REGRESSION_ARGUMENTS, 'L',
            "Fits y=a+bx and leaves the residuals in list RESID. Uses L1,L2 unless given."
        ),
        statistics(
            CalculatorStatisticsCommand.LINEAR_AX_B, REGRESSION_ARGUMENTS, 'L',
            "Fits y=ax+b and leaves the residuals in list RESID. Uses L1,L2 unless given."
        ),
        function(CalculatorFunction.DELTA_LIST, "list", "Differences between neighbors.", letter = 'L'),
        function(
            CalculatorFunction.LISTS_TO_MATRIX, "list[,list...],matrixname",
            "Stores lists as the columns of a matrix, filled up with zeros. A Home entry of its own."
        ),
        function(CalculatorFunction.NATURAL_LOGARITHM, "value", "Logarithm to base e."),
        statistics(
            CalculatorStatisticsCommand.LOGARITHMIC, REGRESSION_ARGUMENTS, 'L',
            "Fits y=a+b(ln(x)), for x above 0. Residuals go to RESID."
        ),
        function(CalculatorFunction.COMMON_LOGARITHM, "value", "Logarithm to base 10."),
        function(CalculatorFunction.LOG_BASE, "value,base", "Logarithm to any base."),
        statistics(
            CalculatorStatisticsCommand.LOGISTIC, REGRESSION_ARGUMENTS, 'L',
            "Fits y=c/(1+ae^(-bx)) by steps. ON or Clear stops it. Residuals go to RESID."
        ),
        mode(CalculatorSymbol.MATHPRINT, 'M', "Types and shows expressions as in print"),
        function(
            CalculatorFunction.MATRIX_TO_LISTS, "matrix,listname[,listname...]",
            "Stores columns in lists, all from the first on or one by its number. A Home entry of its own.",
            "matrix,column,listname"
        ),
        function(CalculatorFunction.MAXIMUM, "valueA,valueB", "The larger value, also element by element of lists.", "list"),
        function(CalculatorFunction.MEAN, "list[,frequencies]", "Average, with a list of how often each element counts."),
        function(CalculatorFunction.MEDIAN, "list[,frequencies]", "Middle value, with a list of how often each element counts."),
        statistics(
            CalculatorStatisticsCommand.MEDIAN_MEDIAN, REGRESSION_ARGUMENTS, 'M',
            "Fits y=ax+b through the medians of three groups, which outliers hardly move. Residuals go to RESID."
        ),
        function(CalculatorFunction.MINIMUM, "valueA,valueB", "The smaller value, also element by element of lists.", "list"),
        token(CalculatorSymbol.COMBINATIONS, "valueA nCr valueB", "Combinations of A things taken B at a time.", 'N'),
        fraction("n/d", mixedNumber = false, "Opens a fraction to fill in."),
        function(
            CalculatorFunction.NUMERICAL_DERIVATIVE, "expression,variable,value[,step]",
            "Slope between value−step and value+step; step is 0.001 unless given."
        ),
        conversion(CalculatorSymbol.IMPROPER_OR_MIXED, 'N', "Changes between 7/2 and 3 1/2. Ends the entry."),
        mode(CalculatorSymbol.NORMAL_NOTATION, 'N', "Shows numbers without powers of ten where they fit"),
        function(CalculatorFunction.NORMAL_PROBABILITY, "lower,upper[,μ,σ]", "Normal probability between two values. μ is 0 and σ is 1 unless given."),
        function(CalculatorFunction.NORMAL_DENSITY, "x[,μ,σ]", "Normal density. μ is 0 and σ is 1 unless given."),
        function(CalculatorFunction.NOT, "value", "1 if the value is zero, otherwise 0."),
        token(CalculatorSymbol.PERMUTATIONS, "valueA nPr valueB", "Permutations of A things taken B at a time.", 'N'),
        token(CalculatorSymbol.OR, "valueA or valueB", "1 if either is nonzero, otherwise 0.", 'O'),
        token(
            CalculatorSymbol.PARAMETRIC_GRAPHS, "Param",
            "Graphs the pairs X₁ᴛ,Y₁ᴛ to X₆ᴛ,Y₆ᴛ over T. The same as MODE Parametric. A Home entry of its own.", 'P'
        ),
        CatalogEntry(
            CalculatorFunction.PIECEWISE.display, CatalogAction.BeginPiecewise, CatalogNeed.REAL, 'P',
            listOf("piecewise(value,condition,...)"),
            "Asks for 1 to 5 pieces, then opens them to fill in. The first true condition gives the value.",
            CalculatorFunction.PIECEWISE
        ),
        function(CalculatorFunction.POISSON_PROBABILITY, "μ,x", "Chance of at most x events when μ are expected."),
        function(CalculatorFunction.POISSON_DENSITY, "μ,x", "Chance of exactly x events when μ are expected."),
        token(CalculatorSymbol.POLAR_GRAPHS, "Polar", "Graphs r₁ to r₆ over θ. The same as MODE Polar. A Home entry of its own.", 'P'),
        conversion(CalculatorSymbol.TO_POLAR, 'P', "Shows a complex answer as re^(θi). Ends the entry."),
        token(CalculatorSymbol.POLAR_COORDINATES, "PolarGC", "Shows R and θ under the graph, as FORMAT does. A Home entry of its own.", 'P'),
        function(CalculatorFunction.PRODUCT, "list[,start,end]", "Product of a list, or of its elements from start to end."),
        function(CalculatorFunction.POLAR_TO_X, "r,θ", "X from polar coordinates."),
        function(CalculatorFunction.POLAR_TO_Y, "r,θ", "Y from polar coordinates."),
        statistics(
            CalculatorStatisticsCommand.POWER, REGRESSION_ARGUMENTS, 'P',
            "Fits y=a(x^b), for x and y above 0. Residuals go to RESID."
        ),
        statistics(
            CalculatorStatisticsCommand.QUADRATIC, REGRESSION_ARGUMENTS, 'Q',
            "Fits y=ax²+bx+c. Residuals go to RESID."
        ),
        statistics(
            CalculatorStatisticsCommand.QUARTIC, REGRESSION_ARGUMENTS, 'Q',
            "Fits y=ax^4+bx³+cx²+dx+e. Residuals go to RESID."
        ),
        mode(CalculatorSymbol.RADIAN_MODE, 'R', "Measures angles in radians"),
        token(CalculatorSymbol.RANDOM, "rand or rand(count)", "Numbers between 0 and 1. seed→rand restarts them.", 'R'),
        function(
            CalculatorFunction.RANDOM_BINOMIAL, "trials,probability[,count]",
            "Successes in random trials; count makes a list."
        ),
        function(
            CalculatorFunction.RANDOM_INTEGER, "lower,upper[,count]",
            "Whole numbers from lower to upper; count makes a list."
        ),
        function(
            CalculatorFunction.RANDOM_INTEGERS_WITHOUT_REPETITION, "lower,upper[,count]",
            "A list of different whole numbers, all of them unless count is given."
        ),
        function(CalculatorFunction.RANDOM_MATRIX, "rows,columns", "A matrix of random whole numbers from −9 to 9."),
        function(
            CalculatorFunction.RANDOM_NORMAL, "mean,deviation[,count]",
            "Normally distributed numbers; count makes a list."
        ),
        mode(CalculatorSymbol.POLAR_MODE, 'R', "Allows complex answers and shows them as re^(θi)"),
        mode(CalculatorSymbol.REAL_MODE, 'R', "Refuses complex answers"),
        function(CalculatorFunction.REAL_PART, "value", "The real part."),
        conversion(CalculatorSymbol.TO_RECTANGULAR, 'R', "Shows a complex answer as a+bi. Ends the entry."),
        token(CalculatorSymbol.RECTANGULAR_COORDINATES, "RectGC", "Shows X and Y under the graph, as FORMAT does. A Home entry of its own.", 'R'),
        function(CalculatorFunction.ROW_ECHELON, "matrix", "Row echelon form."),
        function(CalculatorFunction.REMAINDER, "dividend,divisor", "What is left after whole division."),
        token(CalculatorSymbol.RIGHT_TAIL, "invNorm(area,μ,σ,RIGHT)", "Tells invNorm( that the area lies above the value.", 'R'),
        function(CalculatorFunction.ROUND, "value[,decimals]", "Rounds to a number of decimals."),
        function(CalculatorFunction.ROW_MULTIPLY, "value,matrix,row", "Multiplies one row of a matrix.", letter = 'R'),
        function(CalculatorFunction.ROW_ADD, "matrix,rowA,rowB", "Adds row A to row B."),
        function(
            CalculatorFunction.ROW_MULTIPLY_ADD, "value,matrix,rowA,rowB", "Adds value times row A to row B.", letter = 'R'
        ),
        function(CalculatorFunction.ROW_SWAP, "matrix,rowA,rowB", "Swaps two rows of a matrix."),
        function(CalculatorFunction.REDUCED_ROW_ECHELON, "matrix", "Reduced row echelon form, which solves a system."),
        function(CalculatorFunction.RECTANGULAR_TO_RADIUS, "x,y", "Polar radius of a point."),
        function(CalculatorFunction.RECTANGULAR_TO_ANGLE, "x,y", "Polar angle of a point."),
        mode(CalculatorSymbol.SCIENTIFIC_NOTATION, 'S', "Shows numbers with a power of ten"),
        function(
            CalculatorFunction.SEQUENCE, "expression,variable,begin,end[,step]",
            "Makes a list from an expression."
        ),
        function(CalculatorFunction.SHADE_CHI_SQUARE, "lower,upper,df[,color]", "Shades the χ² curve in the window as it is. $SHADE_NOTE"),
        function(CalculatorFunction.SHADE_F, "lower,upper,dfNumer,dfDenom[,color]", "Shades the F curve in the window as it is. $SHADE_NOTE"),
        function(CalculatorFunction.SHADE_NORMAL, "lower,upper[,μ,σ[,color]]", "Shades the normal curve in the window as it is. $SHADE_NOTE"),
        function(CalculatorFunction.SHADE_T, "lower,upper,df[,color]", "Shades the t curve in the window as it is. $SHADE_NOTE"),
        function(CalculatorFunction.SINE, "angle", "Uses the MODE angle unit."),
        function(CalculatorFunction.INVERSE_SINE, "value", "Answers in the MODE angle unit."),
        function(CalculatorFunction.HYPERBOLIC_SINE, "value", HYPERBOLIC_NOTE),
        function(CalculatorFunction.INVERSE_HYPERBOLIC_SINE, "value", HYPERBOLIC_NOTE),
        statistics(
            CalculatorStatisticsCommand.SINUSOIDAL, "[iterations,Xlist,Ylist,period,Yn]", 'S',
            "Fits y=a(sin(bx+c))+d in radians by steps. ON or Clear stops it. Residuals go to RESID."
        ),
        function(
            CalculatorFunction.SOLVE, "expression,variable,guess[,{lower,upper}]",
            "Where the expression is zero, near the guess. Stores nothing. ON or Clear stops it."
        ),
        function(CalculatorFunction.SORT_ASCENDING, "listname[,listname...]", "Sorts up; other lists follow the first. A Home entry of its own."),
        function(CalculatorFunction.SORT_DESCENDING, "listname[,listname...]", "Sorts down; other lists follow the first. A Home entry of its own."),
        token(CalculatorSymbol.STAT_WIZARDS_OFF, "STATWIZARD OFF", "STAT CALC and DISTR paste names. $NO_ARGUMENTS", 'S'),
        token(CalculatorSymbol.STAT_WIZARDS_ON, "STATWIZARD ON", "STAT CALC and DISTR open forms. $NO_ARGUMENTS", 'S'),
        function(CalculatorFunction.STANDARD_DEVIATION, "list[,frequencies]", "Sample deviation. Frequencies are whole numbers."),
        function(CalculatorFunction.SUM, "list[,start,end]", "Total of a list, or of its elements from start to end."),
        function(
            CalculatorFunction.SUMMATION, "expression,variable,start,end",
            "Adds the expression for start, start+1 and so on. ON or Clear stops it.", letter = 'S'
        ),
        function(CalculatorFunction.TANGENT, "angle", "Uses the MODE angle unit."),
        function(CalculatorFunction.INVERSE_TANGENT, "value", "Answers in the MODE angle unit."),
        function(CalculatorFunction.HYPERBOLIC_TANGENT, "value", HYPERBOLIC_NOTE),
        function(CalculatorFunction.INVERSE_HYPERBOLIC_TANGENT, "value", "For values between −1 and 1. $HYPERBOLIC_NOTE"),
        function(CalculatorFunction.T_PROBABILITY, "lower,upper,df", "Probability of the t distribution between two values."),
        function(CalculatorFunction.T_DENSITY, "x,df", "Density of the t distribution."),
        fraction("Un/d", mixedNumber = true, "Opens a mixed number to fill in."),
        statistics(
            CalculatorStatisticsCommand.ONE_VARIABLE, "[list,frequencies]", 'V',
            "Mean, sums, deviations and quartiles of a list. Uses L1 unless given."
        ),
        statistics(
            CalculatorStatisticsCommand.TWO_VARIABLES, "[Xlist,Ylist,frequencies]", 'V',
            "Means, sums and deviations of two lists. Uses L1,L2 unless given."
        ),
        function(CalculatorFunction.VARIANCE, "list[,frequencies]", "Sample variance. Frequencies are whole numbers."),
        token(CalculatorSymbol.XOR, "valueA xor valueB", "1 if exactly one is nonzero, otherwise 0.", 'X'),

        token(CalculatorSymbol.FACTORIAL, "value!", "Factorial of a whole number, or a half from −0.5 up."),
        token(CalculatorSymbol.DEGREE, "angle°", "Reads the angle in degrees."),
        token(CalculatorSymbol.RADIAN, "angleʳ", "Reads the angle in radians."),
        token(CalculatorSymbol.TRANSPOSE, "matrixᵀ", "Swaps rows and columns."),
        function(CalculatorFunction.INDEXED_ROOT, "index,value", "Root with any index.", letter = null),
        CatalogEntry(
            "³", CatalogAction.Paste(CalculatorSymbol.CUBED.storage), CatalogNeed.REAL, null, listOf("value³"), "Third power."
        ),
        function(CalculatorFunction.CUBE_ROOT, "value", "Cube root.", letter = null),
        token(CalculatorSymbol.EQUAL, "valueA=valueB", "1 if true, otherwise 0."),
        token(CalculatorSymbol.NOT_EQUAL, "valueA≠valueB", "1 if true, otherwise 0."),
        token(CalculatorSymbol.LESS, "valueA<valueB", "1 if true, otherwise 0."),
        token(CalculatorSymbol.GREATER, "valueA>valueB", "1 if true, otherwise 0."),
        token(CalculatorSymbol.LESS_OR_EQUAL, "valueA≤valueB", "1 if true, otherwise 0."),
        token(CalculatorSymbol.GREATER_OR_EQUAL, "valueA≥valueB", "1 if true, otherwise 0."),
        key("⁻¹", CalculatorCommand.Reciprocal, "value⁻¹", "Reciprocal, or the inverse of a square matrix."),
        key("²", CalculatorCommand.Square, "value²", "Second power."),
        key("^", CalculatorCommand.Operator('^'), "value^power", "Any power. Right leaves the raised exponent."),
        token(CalculatorSymbol.TEN_POWER, "10^(power)", "10 raised to a power."),
        function(CalculatorFunction.SQUARE_ROOT, "value", "Square root.", name = "√(", letter = null),
        key("*", CalculatorCommand.Operator('*'), "valueA*valueB", "Multiplies."),
        key("/", CalculatorCommand.Operator('/'), "valueA/valueB", "Divides."),
        key("+", CalculatorCommand.Operator('+'), "valueA+valueB", "Adds."),
        key("−", CalculatorCommand.Operator('-'), "valueA−valueB", "Subtracts."),
        key("{", CalculatorCommand.OpenListLiteral, "{value,value,...}", "Starts a list.", CatalogNeed.LIST),
        token(CalculatorSymbol.LEFT_BRACKET, "[[a,b][c,d]]", "Starts a matrix or one of its rows."),
        key("(", CalculatorCommand.OpenParenthesis, "(expression)", "Opens a group."),
        key("}", CalculatorCommand.CloseListLiteral, "{value,value,...}", "Ends a list.", CatalogNeed.LIST),
        token(CalculatorSymbol.RIGHT_BRACKET, "[[a,b][c,d]]", "Ends a matrix or one of its rows."),
        key(")", CalculatorCommand.CloseParenthesis, "(expression)", "Closes a group."),
        key(",", CalculatorCommand.Comma, "value,value", "Separates arguments or list elements."),
        token(CalculatorSymbol.MINUTES, "degrees°minutes'", "Ends the minutes. The result is in degrees."),
        token(CalculatorSymbol.SECONDS, "degrees°minutes'seconds\"", "Ends the seconds. The result is in degrees."),
        token(CalculatorSymbol.PI, "π", "About 3.14159. $NO_ARGUMENTS")
    )
}
