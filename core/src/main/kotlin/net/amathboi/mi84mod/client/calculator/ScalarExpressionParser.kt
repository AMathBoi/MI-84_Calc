package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal

/** The value of an entry and the postfix conversion, such as `►Rect` or `►Frac`, that chose how to show it, if any. */
internal data class ParsedEntry(val value: CalculatorValue, val conversion: CalculatorSymbol?)

/**
 * The one recursive-descent evaluator, with calculator arithmetic, relation, and Boolean precedence. The type
 * of the operands selects the arithmetic: real operands use the real rules, and a complex operand
 * makes the step complex. [complexResults] lets real operands without a real result continue as
 * complex numbers; otherwise that is `NONREAL ANSWERS`, however many complex values surround it.
 * nDeriv(, fnInt(, Σ(, fMin(, fMax( and solve( read their expression again for each value of their
 * variable, so [work] limits the whole evaluation. [names] are the places of each `(` that stands for a
 * graph name, with the call of an equation that has an argument. Matrices and lists are operands like numbers, and their elements `[A](row,column)` and `L1(n)` are
 * ordinary real numbers. What no matrix rule accepts is `DATA TYPE`. What takes numbers takes a list element
 * by element, see [mapped], and the first element that fails ends the evaluation.
 * Reading an expression changes no store: the commands that do are [CalculatorStoreCommands].
 */
internal class ScalarExpressionParser(
    private val expression: String,
    private val names: Map<Int, EquationCall?>,
    private val usesDegrees: Boolean,
    private val complexResults: Boolean,
    private val previousAnswer: () -> CalculatorValue?,
    private val variables: ScalarScope,
    private val lists: CalculatorListStore,
    private val matrices: (CalculatorMatrixName) -> CalculatorMatrixValue?,
    private val statistics: (CalculatorStatisticsVariable) -> BigDecimal?,
    private val random: RandomFunctions,
    private val work: CalculationWork
) {
    private val realFunctions = RealFunctionEvaluator(usesDegrees)
    private val matrixOperations = CalculatorMatrixOperations(work)
    private val distributions = ProbabilityDistributions(work)
    private var index = 0

    /** Whether a condition of piecewise( is being read, where `1<X<5` is an interval. */
    private var readsIntervals = false

    /** How many calls of each bound function are evaluating their expression right now. */
    private val nesting = mutableMapOf<CalculatorFunction, Int>()

    /** The value of a scalar expression. */
    fun parse(): CalculatorScalarValue = reading { parseLogic().also { checkEnd() }.let(::requireOneNumber) }

    /** The value of an entry, with the conversion that may end it. */
    fun parseEntry(allowsConversion: Boolean): ParsedEntry = reading {
        val value = parseLogic()
        val conversion = CalculatorSymbol.conversions.firstOrNull { expression.startsWith(it.storage, index) }
        if (conversion != null) {
            // Only the end of a whole entry can choose its display; errors point at the conversion.
            check(allowsConversion && index + conversion.storage.length == expression.length) {
                "A conversion ends an entry"
            }
            if (value is CalculatorListValue && conversion in CalculatorSymbol.complexConversions) {
                fail(CalculatorError.UNSUPPORTED_LIST)
            }
            val showsValue = when (conversion) {
                in CalculatorSymbol.fractionConversions -> true
                CalculatorSymbol.TO_DMS -> (value as? CalculatorScalarValue)?.realOrNull() != null
                else -> (value as? CalculatorScalarValue)?.imaginary != null
            }
            if (!showsValue) fail(CalculatorError.DATA_TYPE)
        } else {
            checkEnd()
        }
        ParsedEntry(value, conversion)
    }

    /** The numbers from 1 to each of [limits] that the whole expression, such as `(row,column)`, stands for. */
    fun parsePosition(limits: List<Int>): List<Int> = reading {
        check(expression.getOrNull(index) == '(') { "An element has a position" }
        positionWithin(limits).also { checkEnd() }
    }

    private fun checkEnd() = check(index == expression.length) { "Unexpected expression content" }

    /** Every failure leaves as a [CalculatorEvaluationException] carrying its source position. */
    private inline fun <T> reading(read: () -> T): T = try {
        read()
    } catch (failure: CalculatorEvaluationException) {
        throw failure.at(index)
    } catch (_: Exception) {
        throw CalculatorEvaluationException(CalculatorError.SYNTAX, index)
    }

    private fun opensLiteralAt(position: Int) = expression.startsWith("[[", position)

    private fun matrixNamed(name: CalculatorMatrixName) = matrices(name) ?: fail(CalculatorError.UNDEFINED)

    /** `[[a,b][c,d]]`: rows of the same length and no comma between them. Its size is checked as it grows. */
    private fun parseMatrixLiteral(): CalculatorMatrixValue {
        val cells = mutableListOf<BigDecimal>()
        var rows = 0
        var columns = 0
        index++
        while (expression.getOrNull(index) == '[') {
            var length = 0
            do {
                index++
                val cell = requireReal(parseLogic())
                length++
                CalculatorMatrixValue.sizeError(rows + 1, maxOf(length, columns))?.let(::fail)
                cells += cell
            } while (expression.getOrNull(index) == ',')
            check(expression.getOrNull(index) == ']') { "A row ends with its bracket" }
            if (rows > 0 && length != columns) fail(CalculatorError.INVALID_DIMENSION)
            columns = length
            rows++
            index++
        }
        check(expression.getOrNull(index) == ']') { "A matrix ends with its bracket" }
        index++
        return CalculatorMatrixValue(rows, columns, cells)
    }

    /** The element of [matrix] at the `(row,column)` that starts here. */
    private fun parseElement(matrix: CalculatorMatrixValue): CalculatorScalarValue {
        val (row, column) = positionWithin(listOf(matrix.rows, matrix.columns))
        return CalculatorScalarValue(matrix[row, column])
    }

    /** The element of [list] at the `(n)` that may start here, or the whole list. */
    private fun parseListOperand(list: CalculatorListValue): CalculatorValue {
        if (expression.getOrNull(index) != '(') return list
        val (position) = positionWithin(listOf(list.dimension))
        return list.values[position - 1]
    }

    private fun positionWithin(limits: List<Int>): List<Int> {
        index++
        val numbers = parseFunctionArguments()
        check(expression.getOrNull(index) == ')') { "Missing closing parenthesis" }
        if (numbers.singleOrNull().let { it is CalculatorMatrixValue || it is CalculatorListValue }) {
            fail(CalculatorError.INVALID_DIMENSION)
        }
        if (numbers.size != limits.size) fail(CalculatorError.ARGUMENT)
        return numbers.map(::requireReal).zip(limits, ::wholeNumber).also { index++ }
    }

    /** [value] as a row, column or size from 1 to [last]. */
    private fun wholeNumber(value: BigDecimal, last: Int): Int {
        if (value.signum() <= 0 || value > BigDecimal(last) || !RealScalarFunctions.isInteger(value)) {
            fail(CalculatorError.INVALID_DIMENSION)
        }
        return value.toInt()
    }

    private fun parseLogic(): CalculatorValue {
        var result = parseAnd()
        while (true) {
            val operator = when {
                expression.startsWith(CalculatorSymbol.OR.storage, index) -> CalculatorSymbol.OR
                expression.startsWith(CalculatorSymbol.XOR.storage, index) -> CalculatorSymbol.XOR
                else -> return result
            }
            index += operator.storage.length
            val right = parseAnd()
            result = mapped(result, right) { (a, b) ->
                booleanResult(if (operator == CalculatorSymbol.OR) isTrue(a) or isTrue(b) else isTrue(a) xor isTrue(b))
            }
        }
    }

    private fun parseAnd(): CalculatorValue {
        var result = parseRelation()
        while (expression.startsWith(CalculatorSymbol.AND.storage, index)) {
            index += CalculatorSymbol.AND.storage.length
            val right = parseRelation()
            result = mapped(result, right) { (a, b) -> booleanResult(isTrue(a) and isTrue(b)) }
        }
        return result
    }

    private fun parseRelation(): CalculatorValue {
        var result = parseSum()
        while (true) {
            val operator = relationAt(index) ?: return result
            index += operator.storage.length
            val middle = index
            val right = parseSum()
            result = compared(result, operator, right)
            if (readsIntervals) relationAt(index)?.let { return parseIntervalEnd(isTrue(result), middle, right, it) }
        }
    }

    /**
     * The second half of an interval such as `1<X≤5`, whose operand in the [middle] belongs to both
     * comparisons. A typed number there, or a third comparison, has no such reading.
     */
    private fun parseIntervalEnd(
        firstHolds: Boolean,
        middle: Int,
        value: CalculatorValue,
        operator: CalculatorSymbol
    ): CalculatorScalarValue {
        check(expression.substring(middle, index).toBigDecimalOrNull() == null) { "An interval surrounds a variable" }
        index += operator.storage.length
        val secondHolds = isTrue(compared(value, operator, parseSum()))
        check(relationAt(index) == null) { "An interval has two ends" }
        return booleanResult(firstHolds && secondHolds)
    }

    private fun relationAt(position: Int): CalculatorSymbol? =
        CalculatorSymbol.relations.firstOrNull { expression.startsWith(it.storage, position) }

    private fun compared(left: CalculatorValue, operator: CalculatorSymbol, right: CalculatorValue): CalculatorValue {
        val isEquality = operator == CalculatorSymbol.EQUAL || operator == CalculatorSymbol.NOT_EQUAL
        if (isEquality && left is CalculatorMatrixValue && right is CalculatorMatrixValue) {
            return booleanResult(matrixOperations.equal(left, right) == (operator == CalculatorSymbol.EQUAL))
        }
        return mapped(left, right) { (first, second) -> booleanResult(holds(first, operator, second)) }
    }

    private fun holds(left: CalculatorScalarValue, operator: CalculatorSymbol, right: CalculatorScalarValue): Boolean =
        when (operator) {
            CalculatorSymbol.EQUAL -> sameValue(left, right)
            CalculatorSymbol.NOT_EQUAL -> !sameValue(left, right)
            else -> {
                val comparison = requireReal(left).compareTo(requireReal(right))
                when (operator) {
                    CalculatorSymbol.GREATER -> comparison > 0
                    CalculatorSymbol.GREATER_OR_EQUAL -> comparison >= 0
                    CalculatorSymbol.LESS -> comparison < 0
                    CalculatorSymbol.LESS_OR_EQUAL -> comparison <= 0
                    else -> error("Unsupported relation: $operator")
                }
            }
        }

    private fun parseSum(): CalculatorValue {
        var result = parseProduct()
        while (index < expression.length && expression[index] in "+-") {
            val adds = expression[index++] == '+'
            val right = parseProduct()
            result = sum(result, right, adds)
        }
        return result
    }

    private fun parseProduct(): CalculatorValue {
        var result = parseCounting()
        while (index < expression.length) {
            result = when {
                expression[index] == '*' -> {
                    index++
                    product(result, parseCounting())
                }
                expression[index] == '/' -> {
                    index++
                    quotient(result, parseCounting())
                }
                startsPrimaryAt(index) -> product(result, parseCounting())
                else -> return result
            }
        }
        return result
    }

    /** nPr and nCr follow powers and negation, precede multiplication, and group from the left. */
    private fun parseCounting(): CalculatorValue {
        var result = parseUnary()
        while (true) {
            val operator = CalculatorSymbol.countingOperator(expression.getOrNull(index)) ?: return result
            index++
            val right = parseUnary()
            result = mapped(result, right) { operands ->
                val (n, r) = operands.map(::requireReal)
                CalculatorScalarValue(
                    if (operator == CalculatorSymbol.PERMUTATIONS) RealScalarFunctions.permutations(n, r)
                    else RealScalarFunctions.combinations(n, r)
                )
            }
        }
    }

    /** Supports calculator notation such as 8X, 2(X+1), and 3sin(X). */
    private fun startsPrimaryAt(position: Int): Boolean =
        position < expression.length && (
            startsNumberAt(position) || expression[position] == '(' ||
                CalculatorVariable.fromSymbol(expression[position]) != null ||
                expression[position] == PI_TOKEN || expression[position] == EULER_TOKEN ||
                expression[position] == IMAGINARY_UNIT || opensLiteralAt(position) ||
                CalculatorMatrixName.fromSymbol(expression[position]) != null ||
                CalculatorStatisticsVariable.fromSymbol(expression[position]) != null ||
                expression[position] in LIST_OPENERS || expression.startsWith(ANSWER_TOKEN, position) ||
                CalculatorTokens.functionIdentifiers.startingAt(expression, position) != null
            )

    /**
     * A value with the signs after it, each of which takes everything before it: `5²³` cubes 25 and `[A]⁻¹ᵀ`
     * transposes the inverse. Only `^` takes the whole power after it, so `2^3^2` is `2^9`. An exponent takes
     * the signs after it too, but a number [inExponent] ends before a `ᵀ`.
     */
    private fun parsePower(inExponent: Boolean): CalculatorValue {
        val isSignedPower = ExpressionEditingTokens.startsSignedPower(expression, index)
        var result = parsePrimary()
        if (isSignedPower) {
            index++
            result = power(result, parsePrimary())
        }
        while (true) {
            if (expression.getOrNull(index) == '^') {
                index++
                result = power(result, parseUnary(inExponent = true))
                continue
            }
            val sign = postfixSigns.firstOrNull { expression.startsWith(it.storage, index) } ?: return result
            if (sign == CalculatorSymbol.TRANSPOSE && inExponent && result !is CalculatorMatrixValue) return result
            result = signed(result, sign)
            // The sign is consumed last, so a rejected operand is reported on the sign itself.
            index += sign.storage.length
        }
    }

    private fun signed(value: CalculatorValue, sign: CalculatorSymbol): CalculatorValue {
        CalculatorSymbol.powerSigns[sign]?.let { return power(value, CalculatorScalarValue(BigDecimal(it))) }
        if (sign == CalculatorSymbol.TRANSPOSE) return matrixOperations.transposed(requireMatrix(value))
        return mapped(value) { (number) ->
            val operand = requireReal(number)
            CalculatorScalarValue(
                when (sign) {
                    CalculatorSymbol.DEGREE ->
                        if (usesDegrees) operand
                        else operand.multiply(BigDecimal.valueOf(Math.PI / 180.0), CALCULATION_CONTEXT)
                    CalculatorSymbol.RADIAN ->
                        if (usesDegrees) operand.multiply(BigDecimal.valueOf(180.0 / Math.PI), CALCULATION_CONTEXT)
                        else operand
                    else -> RealScalarFunctions.factorial(operand, CALCULATION_CONTEXT)
                }
            )
        }
    }

    private fun parseUnary(inExponent: Boolean = false): CalculatorValue =
        if (index < expression.length && expression[index] == '-') {
            index++
            opposite(parseUnary(inExponent))
        } else {
            parsePower(inExponent)
        }

    private fun parsePrimary(): CalculatorValue {
        work.step()
        if (expression.startsWith(ANSWER_TOKEN, index)) {
            index += ANSWER_TOKEN.length
            return when (val answer = previousAnswer()) {
                is CalculatorScalarValue -> answer
                is CalculatorMatrixValue -> if (expression.getOrNull(index) == '(') parseElement(answer) else answer
                is CalculatorListValue -> parseListOperand(answer)
                else -> error("No previous answer is available")
            }
        }
        CalculatorMatrixName.fromSymbol(expression.getOrNull(index))?.let { name ->
            val matrix = matrixNamed(name)
            index++
            return if (expression.getOrNull(index) == '(') parseElement(matrix) else matrix
        }
        CalculatorStatisticsVariable.fromSymbol(expression.getOrNull(index))?.let { variable ->
            val value = statistics(variable) ?: fail(CalculatorError.UNDEFINED)
            index++
            return CalculatorScalarValue(value)
        }
        if (opensLiteralAt(index)) return parseMatrixLiteral()
        listNameAt(index)?.let { name ->
            index += CalculatorListMemory.referenceToken(name).length
            return parseListOperand(checkNotNull(lists.value(name)))
        }
        if (expression.getOrNull(index) == '{') return parseListLiteral()

        CalculatorTokens.functionIdentifiers.startingAt(expression, index)?.let { (function, name) ->
            if (function == CalculatorFunction.RANDOM_LIST && expression.getOrNull(index + name.length) != '(') {
                index += name.length
                return CalculatorScalarValue(random.number())
            }
            return parseFunction(function, name)
        }

        val character = expression.getOrNull(index)
        character?.let(CalculatorVariable::fromSymbol)?.let { variable ->
            index++
            return variables.value(variable)
        }
        val constant = when (character) {
            PI_TOKEN -> PI_VALUE
            EULER_TOKEN -> EULER_VALUE
            IMAGINARY_UNIT -> IMAGINARY_VALUE
            else -> null
        }
        if (constant != null) {
            index++
            return constant
        }

        if (character == '(') {
            // A graph name keeps the value it has everywhere else, also inside a condition.
            val outer = readsIntervals
            if (index in names) readsIntervals = false
            val call = names[index]
            index++
            val result = if (call == null) parseLogic() else parseEquationCall(call)
            readsIntervals = outer
            check(index < expression.length && expression[index] == ')') { "Missing closing parenthesis" }
            index++
            return result
        }

        return CalculatorScalarValue(parseDegreesMinutesSeconds(parseNumber()))
    }

    /**
     * The value of an equation for the real argument after its text, or of a list with one value for each element.
     * The text starts here and is read in place; [index] is left on the `)` of the argument.
     */
    private fun parseEquationCall(call: EquationCall): CalculatorValue {
        val start = index
        index = call.closing + 2
        val argument = parseFunctionArguments().singleOrNull() ?: fail(CalculatorError.DATA_TYPE)
        if (argument is CalculatorListValue) argument.values.forEach(::requireReal) else requireReal(argument)
        val end = index
        fun valueAt(number: CalculatorScalarValue): CalculatorValue {
            index = start
            return variables.binding(call.variable, number, ::parseLogic).also {
                check(index == call.closing) { "Unexpected content of an equation" }
            }
        }
        val value = if (argument is CalculatorScalarValue) valueAt(argument) else mapped(argument) { (number) -> requireScalar(valueAt(number)) }
        index = end
        return value
    }

    /**
     * Completes `degrees°minutes'` or `degrees°minutes'seconds"` after its [degrees]. All parts are
     * plain numbers, so this is one number of degrees that the MODE angle unit does not change.
     * A number typed after `degrees°` is always minutes and needs its mark. Any other factor may
     * follow the postfix marker, as in `30°(2)`, and other operands take a number: `(30)°15`.
     */
    private fun parseDegreesMinutesSeconds(degrees: BigDecimal): BigDecimal {
        if (expression.getOrNull(index) != DEGREE_MARKER || !startsNumberAt(index + 1)) return degrees
        index++
        val minutes = parseNumber()
        check(expression.getOrNull(index) == MINUTES_MARKER) { "Minutes end with their mark" }
        index++
        var seconds = BigDecimal.ZERO
        if (startsNumberAt(index)) {
            seconds = parseNumber()
            check(expression.getOrNull(index) == SECONDS_MARKER) { "Seconds end with their mark" }
            index++
        }
        return DmsNotation.degrees(degrees, minutes, seconds)
    }

    private fun startsNumberAt(position: Int): Boolean =
        expression.getOrNull(position)?.let { it.isDigit() || it == '.' } == true

    private fun parseFunction(function: CalculatorFunction, name: String): CalculatorValue {
        index += name.length
        check(index < expression.length && expression[index] == '(') {
            "Expected opening parenthesis after $name"
        }
        index++
        if (function in CalculatorFunction.boundNesting) return parseBoundFunction(function).also { index++ }
        if (function == CalculatorFunction.PIECEWISE) return parsePiecewise().also { index++ }
        if (function == CalculatorFunction.SEQUENCE) return parseSequence().also { index++ }
        val arguments = parseFunctionArguments(mayEndWithTail = function == CalculatorFunction.INVERSE_NORMAL)
        val tail = CalculatorSymbol.tails.firstOrNull { expression.startsWith(it.storage, index) }?.also { index++ }
        check(index < expression.length && expression[index] == ')') { "Missing closing parenthesis" }
        // A template's result is judged once it is complete; a text function on its `)`.
        if (function in MathDisplayTokens.structuredFunctions) index++
        val result = if (function in CalculatorFunction.distributions) evaluateDistribution(function, arguments, tail)
        else evaluateFunction(function, arguments)
        if (function !in MathDisplayTokens.structuredFunctions) index++
        return result
    }

    private fun parseNumber(): BigDecimal {
        val mantissaStart = index
        var hasDecimalPoint = false
        while (index < expression.length && (expression[index].isDigit() || expression[index] == '.')) {
            if (expression[index] == '.') {
                check(!hasDecimalPoint) { "A number has one decimal point" }
                hasDecimalPoint = true
            }
            index++
        }
        check(mantissaStart != index) { "Expected a number" }
        val mantissa = BigDecimal(expression.substring(mantissaStart, index))

        if (!expression.startsWith(SCIENTIFIC_EXPONENT_TOKEN, index)) return mantissa
        index += SCIENTIFIC_EXPONENT_TOKEN.length
        val negative = index < expression.length && expression[index] == '-'
        if (negative) index++
        val exponentStart = index
        while (index < expression.length && expression[index].isDigit()) index++
        check(exponentStart != index) { "Expected scientific exponent digits" }
        check(index == expression.length || expression[index] != '.') {
            "Scientific exponent must be an integer"
        }

        val magnitude = expression.substring(exponentStart, index).toIntOrNull()
            ?: fail(CalculatorError.RESULT_TOO_LARGE)
        val exponent = if (negative) -magnitude else magnitude
        if (magnitude > MAX_SCIENTIFIC_EXPONENT) {
            fail(if (negative) CalculatorError.RESULT_OUT_OF_RANGE else CalculatorError.RESULT_TOO_LARGE)
        }
        return mantissa.scaleByPowerOfTen(exponent)
    }

    /** The numbers and lists before `)`. The word [mayEndWithTail] allows after a comma is left for the caller. */
    private fun parseFunctionArguments(mayEndWithTail: Boolean = false): List<CalculatorValue> {
        check(index < expression.length && expression[index] != ')') {
            "A function argument is required"
        }
        val arguments = mutableListOf<CalculatorValue>()
        do {
            arguments += parseLogic()
            if (index >= expression.length || expression[index] != ',') break
            index++
            check(index < expression.length && expression[index] != ')') {
                "A function argument is required after comma"
            }
            if (mayEndWithTail && CalculatorSymbol.tails.any { expression.startsWith(it.storage, index) }) break
        } while (true)
        return arguments
    }

    /**
     * `function(expression,variable,numbers...)`. The variable is only a name here, the numbers keep
     * its outer value, and the expression is read in place once per sample. Failures of the call
     * itself are reported on its `)`, where [index] is left; those of a sample stay where they are.
     */
    private fun parseBoundFunction(function: CalculatorFunction): CalculatorScalarValue {
        val arguments = argumentRanges()
        val closing = arguments.last().last + 1
        if (arguments.size !in checkNotNull(function.realArguments)) {
            index = closing
            fail(argumentCountError(function, arguments.size))
        }
        index = arguments[1].first
        val variable = checkNotNull(
            expression.substring(arguments[1]).singleOrNull()?.let(CalculatorVariable::fromSymbol)
        ) { "A single variable is required" }
        val isSolve = function == CalculatorFunction.SOLVE
        val numbers = arguments.drop(2).take(if (isSolve) 1 else arguments.size).map(::parseArgument)
        val bounds = arguments.getOrNull(3)?.takeIf { isSolve }?.let(::parseBounds)
        index = closing
        val depth = nesting[function] ?: 0
        if (depth == CalculatorFunction.boundNesting[function]) fail(CalculatorError.ILLEGAL_NEST)

        fun sample(at: BigDecimal): CalculatorScalarValue {
            nesting[function] = depth + 1
            try {
                val value = variables.binding(variable, CalculatorScalarValue(at)) { parseArgument(arguments[0]) }
                index = closing
                return value
            } finally {
                nesting[function] = depth
            }
        }
        fun realSample(at: BigDecimal): BigDecimal = requireReal(sample(at))
        // A step or tolerance of the wrong type is out of its domain; other numbers are a wrong type.
        fun option(position: Int, default: BigDecimal): BigDecimal =
            numbers.getOrNull(position)?.let { it.realOrNull() ?: fail(CalculatorError.DOMAIN) } ?: default

        return when (function) {
            CalculatorFunction.NUMERICAL_DERIVATIVE -> CalculatorScalarValue(
                NumericalMethods.derivative(
                    requireReal(numbers[0]), option(1, NumericalMethods.DEFAULT_DERIVATIVE_STEP), ::realSample
                )
            )
            CalculatorFunction.FUNCTION_INTEGRAL -> CalculatorScalarValue(
                NumericalMethods.integral(
                    requireReal(numbers[0]), requireReal(numbers[1]),
                    option(2, NumericalMethods.DEFAULT_INTEGRAL_TOLERANCE), ::realSample
                )
            )
            CalculatorFunction.FUNCTION_MINIMUM, CalculatorFunction.FUNCTION_MAXIMUM -> CalculatorScalarValue(
                ExtremumAndRootMethods.minimum(
                    requireReal(numbers[0]), requireReal(numbers[1]),
                    option(2, ExtremumAndRootMethods.DEFAULT_EXTREMUM_TOLERANCE)
                ) { at -> realSample(at).let { if (function == CalculatorFunction.FUNCTION_MAXIMUM) it.negate() else it } }
            )
            CalculatorFunction.SOLVE -> {
                val guess = requireReal(numbers[0])
                val (lower, upper) = bounds
                    ?: (ExtremumAndRootMethods.DEFAULT_LOWER_BOUND to ExtremumAndRootMethods.DEFAULT_UPPER_BOUND)
                if (lower >= upper || guess < lower || guess > upper) fail(CalculatorError.BOUND)
                CalculatorScalarValue(
                    ExtremumAndRootMethods.root(guess, lower, upper) { definedSample(it, ::sample).also { index = closing } }.at
                )
            }
            else -> NumericalMethods.sum(requireReal(numbers[0]), requireReal(numbers[1]), ::add, ::sample)
        }
    }

    /**
     * The value of the first piece whose condition holds. Later pieces and the values of earlier ones are
     * not read, so they may be empty or undefined here. Without such a piece the call fails on its `)`,
     * where [index] is left.
     */
    private fun parsePiecewise(): CalculatorScalarValue {
        val fields = argumentRanges(allowsEmpty = true)
        val closing = fields.last().last + 1
        if (fields.size !in checkNotNull(CalculatorFunction.PIECEWISE.realArguments) || fields.size % 2 != 0) {
            index = closing
            fail(argumentCountError(CalculatorFunction.PIECEWISE, fields.size))
        }
        fun field(range: IntRange, isCondition: Boolean): CalculatorScalarValue {
            val outer = readsIntervals
            readsIntervals = isCondition
            try {
                return parseArgument(range)
            } finally {
                readsIntervals = outer
            }
        }
        val chosen = fields.chunked(2).firstOrNull { (_, condition) -> isTrue(field(condition, isCondition = true)) }
        index = closing
        val (value) = chosen ?: fail(CalculatorError.DOMAIN)
        return field(value, isCondition = false).also { index = closing }
    }

    /** The real value at [at], or null where there is none, so that solve( can look on both sides of it. */
    private inline fun definedSample(at: BigDecimal, sample: (BigDecimal) -> CalculatorScalarValue): BigDecimal? =
        try {
            sample(at).realOrNull()
        } catch (failure: CalculatorEvaluationException) {
            if (failure.error.isUndefinedPoint) null else throw failure
        }

    /** `{lower,upper}` after the guess of solve(, which is no list the variables could hold. */
    private fun parseBounds(range: IntRange): Pair<BigDecimal, BigDecimal> {
        if (expression[range.first] != '{' || expression[range.last] != '}') {
            parseArgument(range)
            fail(CalculatorError.DATA_TYPE)
        }
        index = range.first + 1
        val values = mutableListOf<BigDecimal>()
        while (index < range.last) {
            values += requireReal(parseLogic())
            if (index == range.last) break
            check(expression[index] == ',' && index + 1 < range.last) { "Bounds are separated by a comma" }
            index++
        }
        if (values.size != 2) fail(CalculatorError.INVALID_DIMENSION)
        return values[0] to values[1]
    }

    private fun parseArgument(range: IntRange): CalculatorScalarValue {
        index = range.first
        check(!range.isEmpty()) { "A function argument is required" }
        return requireOneNumber(parseLogic()).also { check(index == range.last + 1) { "Unexpected argument content" } }
    }

    /** The top-level arguments from [index] up to the `)` of the call. */
    private fun argumentRanges(allowsEmpty: Boolean = false): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        var depth = 0
        var start = index
        for (position in index until expression.length) {
            val character = expression[position]
            if (depth == 0 && (character == ',' || character == ')')) {
                index = start
                check(allowsEmpty || start < position) { "A function argument is required" }
                ranges += start until position
                start = position + 1
                if (character == ')') return ranges
            }
            if (character in "({[") depth++
            if (character in ")}]") depth--
        }
        index = expression.length
        error("Missing closing parenthesis")
    }

    private fun evaluateFunction(function: CalculatorFunction, values: List<CalculatorValue>): CalculatorValue {
        check(function !in CalculatorFunction.commands) { "A command is an entry of its own" }
        if (readsList(function, values)) return evaluateListFunction(function, values)
        if (function.matrixArguments != null && (function.realArguments == null || values[0] is CalculatorMatrixValue)) {
            return evaluateMatrixFunction(function, values)
        }
        if (values.any { it is CalculatorListValue }) {
            // A list of counts or limits for random numbers is a form of its own.
            if (function in CalculatorFunction.random) fail(CalculatorError.UNSUPPORTED_LIST)
            if (function == CalculatorFunction.ROUND) values.drop(1).forEach(::requireScalar)
        }
        if (values.size !in checkNotNull(function.realArguments)) fail(argumentCountError(function, values.size))
        return mapped(values) { evaluateScalarFunction(function, it) }
    }

    private fun evaluateDistribution(
        function: CalculatorFunction,
        values: List<CalculatorValue>,
        tail: CalculatorSymbol?
    ): CalculatorValue {
        val counts = checkNotNull(function.realArguments)
        val listsEveryCount = function.listArguments?.contains(values.size) == true
        if (values.size !in counts && !listsEveryCount || tail != null && values.size != counts.last) fail(CalculatorError.ARGUMENT)
        values.forEachIndexed { position, value ->
            if (value !is CalculatorListValue) requireReal(value)
            else if (position !in CalculatorFunction.listPositions(function) || value.hasComplexValues) fail(CalculatorError.DATA_TYPE)
        }
        val numbers = if (values.any { it is CalculatorListValue }) emptyList() else values.map(::requireReal)
        if (listsEveryCount) return realList(distributions.everyCount(function, numbers[0], numbers[1]))
        if (function == CalculatorFunction.INVERSE_NORMAL) {
            val found = distributions.inverseNormal(numbers[0], numbers.drop(1), tail ?: CalculatorSymbol.LEFT_TAIL)
            return found.singleOrNull()?.let { CalculatorScalarValue(it) } ?: realList(found)
        }
        return mapped(values) { CalculatorScalarValue(distributions.value(function, it.map(CalculatorScalarValue::real))) }
    }

    private fun realList(values: List<BigDecimal>) = CalculatorListValue(values.map { CalculatorScalarValue(it) })

    private fun evaluateScalarFunction(
        function: CalculatorFunction,
        arguments: List<CalculatorScalarValue>
    ): CalculatorScalarValue {
        val first = arguments[0]
        return when (function) {
            CalculatorFunction.CONJUGATE -> ComplexScalarFunctions.conjugate(first)
            CalculatorFunction.REAL_PART -> CalculatorScalarValue(first.real)
            CalculatorFunction.IMAGINARY_PART -> CalculatorScalarValue(first.imaginaryPart)
            CalculatorFunction.ANGLE -> CalculatorScalarValue(ComplexScalarFunctions.angle(first, usesDegrees))
            in CalculatorFunction.random ->
                CalculatorScalarValue(random.value(function, arguments.map(::requireReal)))
            else -> realOrComplex(arguments, { realFunctions.evaluate(function, it) }) {
                when (function) {
                    // The real-only functions reject the type instead of dropping an imaginary part.
                    !in CalculatorFunction.complexCapable -> fail(CalculatorError.DATA_TYPE)
                    in COMPONENT_FUNCTIONS -> {
                        val options = arguments.drop(1).map(::requireReal)
                        fun part(component: BigDecimal) =
                            realFunctions.evaluate(function, listOf(component) + options)
                        CalculatorScalarValue(part(first.real), part(first.imaginaryPart))
                    }
                    else -> ComplexScalarFunctions.evaluate(function, arguments)
                }
            }
        }
    }

    /** The list variable at [position], or null. The longest `@NAME` that exists ends where another factor may start. */
    private fun listNameAt(position: Int): String? {
        CalculatorListName.entries.firstOrNull { expression.startsWith(it.storage, position) }?.let { return it.token }
        if (expression.getOrNull(position) != CalculatorListMemory.NAME_MARK) return null
        CalculatorListMemory.namedPrefix(expression, position + 1, lists)?.let { return it }
        if (expression.getOrNull(position + 1) in 'A'..'Z') fail(CalculatorError.UNDEFINED)
        error("A name is required")
    }

    /** `{a,b}`, whose elements are numbers. */
    private fun parseListLiteral(): CalculatorListValue {
        val elements = mutableListOf<CalculatorScalarValue>()
        index++
        if (expression.getOrNull(index) != '}') {
            while (true) {
                if (elements.size == CalculatorListValue.MAX_LIST_LENGTH) fail(CalculatorError.INVALID_DIMENSION)
                elements += requireScalar(parseLogic())
                if (expression.getOrNull(index) != ',') break
                index++
            }
        }
        check(expression.getOrNull(index) == '}') { "A list ends with its brace" }
        index++
        return CalculatorListValue(elements)
    }

    /**
     * `seq(expression,variable,begin,end[,step])` or the plain numbers of `seq(begin,end[,step])`. The numbers are
     * read before the expression, which is read in place once per element. [index] is left on the `)`.
     */
    private fun parseSequence(): CalculatorListValue {
        val arguments = argumentRanges()
        val closing = arguments.last().last + 1
        fun element(range: IntRange): CalculatorScalarValue {
            index = range.first
            val value = requireScalar(parseLogic())
            check(index == range.last + 1) { "Unexpected argument content" }
            requireReal(value)
            return value
        }
        if (arguments.size !in checkNotNull(CalculatorFunction.SEQUENCE.listArguments)) {
            index = closing
            fail(CalculatorError.ARGUMENT)
        }
        val variable = if (arguments.size < 4) null else {
            index = arguments[1].first
            checkNotNull(expression.substring(arguments[1]).singleOrNull()?.let(CalculatorVariable::fromSymbol)) {
                "A single variable is required"
            }
        }
        val numbers = arguments.drop(if (variable == null) 0 else 2).map { element(it).real }
        index = closing
        val counted = CalculatorListOperations.sequence(numbers[0], numbers[1], numbers.getOrNull(2) ?: BigDecimal.ONE)
        if (variable == null) return counted
        val values = counted.values.map { at -> variables.binding(variable, at) { element(arguments[0]) } }
        index = closing
        return CalculatorListValue(values)
    }

    /** Whether [values] call the form of [function] that takes or makes a list. */
    private fun readsList(function: CalculatorFunction, values: List<CalculatorValue>): Boolean = when {
        function.listArguments == null -> false
        function.matrixArguments != null -> values.any { it is CalculatorListValue }
        function.realArguments == null -> true
        function in CalculatorFunction.countedLists -> values.size in function.listArguments
        else -> values.singleOrNull() is CalculatorListValue
    }

    private fun evaluateListFunction(function: CalculatorFunction, arguments: List<CalculatorValue>): CalculatorValue {
        if (arguments.size !in checkNotNull(function.listArguments)) fail(CalculatorError.ARGUMENT)
        if (function in CalculatorFunction.random) {
            if (arguments.any { it is CalculatorListValue }) fail(CalculatorError.UNSUPPORTED_LIST)
            return random.list(function, arguments.map(::requireReal))
        }
        val list = requireList(arguments[0])
        work.step(list.dimension)
        when (function) {
            CalculatorFunction.DIMENSION -> return CalculatorScalarValue(CalculatorListOperations.dimension(list))
            CalculatorFunction.AUGMENT -> return CalculatorListOperations.augment(list, requireList(arguments[1]))
            else -> if (list.hasComplexValues) fail(CalculatorError.UNSUPPORTED_LIST)
        }
        val number = when (function) {
            CalculatorFunction.CUMULATIVE_SUM -> return CalculatorListOperations.cumulativeSum(list)
            CalculatorFunction.DELTA_LIST -> return CalculatorListOperations.deltaList(list)
            CalculatorFunction.MINIMUM -> CalculatorListOperations.minimum(list)
            CalculatorFunction.MAXIMUM -> CalculatorListOperations.maximum(list)
            CalculatorFunction.SUM, CalculatorFunction.PRODUCT -> {
                val places = arguments.drop(1).map(::requireReal)
                val part = if (places.isEmpty()) list else CalculatorListOperations.range(list, places[0], places.getOrNull(1))
                if (function == CalculatorFunction.SUM) CalculatorListOperations.sum(part) else CalculatorListOperations.product(part)
            }
            else -> statistic(function, list, arguments.getOrNull(1)?.let(::requireList))
        }
        return CalculatorScalarValue(number)
    }

    private fun statistic(
        function: CalculatorFunction,
        list: CalculatorListValue,
        frequencies: CalculatorListValue?
    ): BigDecimal {
        if (frequencies != null) {
            if (frequencies.hasComplexValues) fail(CalculatorError.UNSUPPORTED_LIST)
            work.step(frequencies.dimension)
        }
        return when (function) {
            CalculatorFunction.MEAN -> CalculatorListOperations.mean(list, frequencies)
            CalculatorFunction.MEDIAN -> CalculatorListOperations.median(list, frequencies)
            CalculatorFunction.VARIANCE -> CalculatorListOperations.variance(list, frequencies)
            // The same digits as `sqrt(variance(...))`.
            CalculatorFunction.STANDARD_DEVIATION -> realFunctions.evaluate(
                CalculatorFunction.SQUARE_ROOT, listOf(CalculatorListOperations.variance(list, frequencies))
            )
            else -> error("Not a list function: ${function.storage}")
        }
    }

    private fun evaluateMatrixFunction(function: CalculatorFunction, arguments: List<CalculatorValue>): CalculatorValue {
        if (arguments.size !in checkNotNull(function.matrixArguments)) fail(argumentCountError(function, arguments.size))
        fun matrix(position: Int) = requireMatrix(arguments[position])
        fun number(position: Int) = requireReal(arguments[position])
        fun size(position: Int) = wholeNumber(number(position), CalculatorMatrixValue.MAXIMUM_DIMENSION)
        fun rowOf(matrix: CalculatorMatrixValue, position: Int) = wholeNumber(number(position), matrix.rows)
        return when (function) {
            CalculatorFunction.DETERMINANT -> CalculatorScalarValue(matrixOperations.determinant(matrix(0)))
            CalculatorFunction.DIMENSION -> matrix(0).let { matrix ->
                CalculatorListValue(listOf(matrix.rows, matrix.columns).map { CalculatorScalarValue(BigDecimal(it)) })
            }
            CalculatorFunction.IDENTITY -> matrixOperations.identity(size(0))
            CalculatorFunction.RANDOM_MATRIX -> matrixOperations.random(size(0), size(1), random)
            CalculatorFunction.AUGMENT -> matrixOperations.augmented(matrix(0), matrix(1))
            CalculatorFunction.CUMULATIVE_SUM -> matrixOperations.cumulativeSum(matrix(0))
            CalculatorFunction.ROW_ECHELON, CalculatorFunction.REDUCED_ROW_ECHELON ->
                matrixOperations.rowEchelon(matrix(0), reduced = function == CalculatorFunction.REDUCED_ROW_ECHELON)
            CalculatorFunction.ROW_SWAP ->
                matrix(0).let { matrixOperations.rowsSwapped(it, rowOf(it, 1), rowOf(it, 2)) }
            CalculatorFunction.ROW_ADD ->
                matrix(0).let { matrixOperations.rowAdded(it, BigDecimal.ONE, rowOf(it, 1), rowOf(it, 2)) }
            CalculatorFunction.ROW_MULTIPLY ->
                matrix(1).let { matrixOperations.rowMultiplied(it, number(0), rowOf(it, 2)) }
            CalculatorFunction.ROW_MULTIPLY_ADD ->
                matrix(1).let { matrixOperations.rowAdded(it, number(0), rowOf(it, 2), rowOf(it, 3)) }
            in CalculatorFunction.elementwise -> {
                val options = arguments.indices.drop(1).map(::number)
                matrixOperations.elementwise(matrix(0)) { realFunctions.evaluate(function, listOf(it) + options) }
            }
            else -> error("Not a matrix function: ${function.storage}")
        }
    }

    private fun sum(left: CalculatorValue, right: CalculatorValue, adds: Boolean): CalculatorValue {
        if (left is CalculatorMatrixValue && right is CalculatorMatrixValue) {
            return if (adds) matrixOperations.add(left, right) else matrixOperations.subtract(left, right)
        }
        return mapped(left, right) { (first, second) ->
            add(first, if (adds) second else ComplexScalarFunctions.opposite(second))
        }
    }

    private fun product(left: CalculatorValue, right: CalculatorValue): CalculatorValue = when {
        left is CalculatorMatrixValue && right is CalculatorMatrixValue -> matrixOperations.multiply(left, right)
        left is CalculatorMatrixValue -> matrixOperations.scaled(left, requireReal(right))
        right is CalculatorMatrixValue -> matrixOperations.scaled(right, requireReal(left))
        else -> mapped(left, right) { (first, second) -> multiply(first, second) }
    }

    private fun quotient(left: CalculatorValue, right: CalculatorValue): CalculatorValue =
        mapped(left, right) { (first, second) -> divide(first, second) }

    private fun power(base: CalculatorValue, exponent: CalculatorValue): CalculatorValue {
        if (base is CalculatorMatrixValue) return matrixOperations.power(base, requireReal(exponent))
        return mapped(base, exponent) { operands ->
            realOrComplex(
                operands,
                { (value, power) -> realFunctions.power(value, power, oddRoots = !complexResults) },
                { ComplexScalarFunctions.power(operands[0], operands[1]) }
            )
        }
    }

    private fun opposite(value: CalculatorValue): CalculatorValue =
        if (value is CalculatorMatrixValue) matrixOperations.scaled(value, BigDecimal.ONE.negate())
        else mapped(value) { (number) -> negate(number) }

    private fun mapped(
        vararg operands: CalculatorValue,
        calculate: (List<CalculatorScalarValue>) -> CalculatorScalarValue
    ): CalculatorValue = mapped(operands.asList(), calculate)

    /**
     * [calculate] of plain numbers, or a list of it for every element where an operand is a list: a number
     * then stands beside each element, and lists have to be equally long.
     */
    private fun mapped(
        operands: List<CalculatorValue>,
        calculate: (List<CalculatorScalarValue>) -> CalculatorScalarValue
    ): CalculatorValue =
        if (operands.none { it is CalculatorListValue }) calculate(operands.map(::requireScalar))
        else CalculatorListOperations.elementwise(operands, work, calculate)

    /** Applies the real rule to real operands and the complex one when it is needed and allowed. */
    private inline fun realOrComplex(
        operands: List<CalculatorScalarValue>,
        real: (List<BigDecimal>) -> BigDecimal,
        complex: () -> CalculatorScalarValue
    ): CalculatorScalarValue {
        if (operands.all { it.imaginary == null }) {
            try {
                return CalculatorScalarValue(real(operands.map { it.real }))
            } catch (failure: CalculatorEvaluationException) {
                if (!complexResults || failure.error != CalculatorError.NONREAL_ANSWERS) throw failure
            }
        }
        return complex()
    }

    private fun add(left: CalculatorScalarValue, right: CalculatorScalarValue): CalculatorScalarValue =
        if (left.imaginary == null && right.imaginary == null) {
            CalculatorScalarValue(left.real.add(right.real, CALCULATION_CONTEXT))
        } else {
            ComplexScalarFunctions.add(left, right)
        }

    private fun multiply(left: CalculatorScalarValue, right: CalculatorScalarValue): CalculatorScalarValue =
        if (left.imaginary == null && right.imaginary == null) {
            CalculatorScalarValue(left.real.multiply(right.real, CALCULATION_CONTEXT))
        } else {
            ComplexScalarFunctions.multiply(left, right)
        }

    private fun divide(left: CalculatorScalarValue, right: CalculatorScalarValue): CalculatorScalarValue {
        if (left.imaginary != null || right.imaginary != null) return ComplexScalarFunctions.divide(left, right)
        if (right.real.signum() == 0) fail(CalculatorError.DIVISION_BY_ZERO)
        return CalculatorScalarValue(left.real.divide(right.real, CALCULATION_CONTEXT))
    }

    private fun negate(value: CalculatorScalarValue): CalculatorScalarValue =
        if (value.imaginary == null) CalculatorScalarValue(value.real.negate(CALCULATION_CONTEXT))
        else ComplexScalarFunctions.opposite(value)

    private fun requireScalar(value: CalculatorValue): CalculatorScalarValue =
        value as? CalculatorScalarValue ?: fail(CalculatorError.DATA_TYPE)

    /** The same for a field or template that MI-84 cannot calculate for a list, although TI might. */
    private fun requireOneNumber(value: CalculatorValue): CalculatorScalarValue =
        if (value is CalculatorListValue) fail(CalculatorError.UNSUPPORTED_LIST) else requireScalar(value)

    private fun requireList(value: CalculatorValue): CalculatorListValue =
        value as? CalculatorListValue ?: fail(CalculatorError.DATA_TYPE)

    private fun requireMatrix(value: CalculatorValue): CalculatorMatrixValue =
        value as? CalculatorMatrixValue ?: fail(CalculatorError.DATA_TYPE)

    private fun requireReal(value: CalculatorValue): BigDecimal =
        requireScalar(value).realOrNull() ?: fail(CalculatorError.DATA_TYPE)

    private fun sameValue(left: CalculatorScalarValue, right: CalculatorScalarValue): Boolean =
        left.real.compareTo(right.real) == 0 && left.imaginaryPart.compareTo(right.imaginaryPart) == 0

    private fun isTrue(value: CalculatorValue): Boolean = requireReal(requireOneNumber(value)).signum() != 0

    private fun booleanResult(value: Boolean) =
        CalculatorScalarValue(if (value) BigDecimal.ONE else BigDecimal.ZERO)

    private companion object {
        val ANSWER_TOKEN = CalculatorSymbol.ANSWER.storage
        val SCIENTIFIC_EXPONENT_TOKEN = CalculatorSymbol.SCIENTIFIC_EXPONENT.storage
        val PI_TOKEN = CalculatorSymbol.PI.storage.single()
        val EULER_TOKEN = CalculatorSymbol.EULER.storage.single()
        val IMAGINARY_UNIT = CalculatorSymbol.IMAGINARY_UNIT.storage.single()
        val DEGREE_MARKER = CalculatorSymbol.DEGREE.storage.single()
        val MINUTES_MARKER = CalculatorSymbol.MINUTES.storage.single()
        val SECONDS_MARKER = CalculatorSymbol.SECONDS.storage.single()
        val postfixSigns = listOf(
            CalculatorSymbol.DEGREE, CalculatorSymbol.RADIAN, CalculatorSymbol.FACTORIAL, CalculatorSymbol.TRANSPOSE
        ) + CalculatorSymbol.powerSigns.keys
        val PI_VALUE = CalculatorScalarValue(BigDecimal.valueOf(Math.PI))
        val EULER_VALUE = CalculatorScalarValue(BigDecimal.valueOf(Math.E))
        val IMAGINARY_VALUE = CalculatorScalarValue(BigDecimal.ZERO, BigDecimal.ONE)
        const val MAX_SCIENTIFIC_EXPONENT = 308

        /** What a list literal and a named list start with; `L1` starts like the variable L. */
        const val LIST_OPENERS = "{@"

        /** Applied to the real and imaginary parts separately. */
        val COMPONENT_FUNCTIONS = setOf(
            CalculatorFunction.INTEGER_PART, CalculatorFunction.FRACTIONAL_PART,
            CalculatorFunction.GREATEST_INTEGER, CalculatorFunction.ROUND
        )
    }
}
