package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import kotlin.math.roundToInt
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow

/**
 * The colors a drawing command names by number, from [FIRST_NUMBER] in this order. [ink] suits the light LCD, and
 * text in one too pale to read is written in [textInk].
 */
enum class DrawingColor(val ink: Int, val textInk: Int = ink) {
    BLUE(0xFF1F5FD0.toInt()),
    RED(0xFFC81E1E.toInt()),
    BLACK(0xFF1D2A21.toInt()),
    MAGENTA(0xFFC8287A.toInt()),
    GREEN(0xFF167A22.toInt()),
    ORANGE(0xFFB25A00.toInt()),
    BROWN(0xFF6B4423.toInt()),
    NAVY(0xFF1E2A78.toInt()),
    LTBLUE(0xFF00808C.toInt()),
    YELLOW(0xFF7F6E00.toInt()),
    WHITE(0xFFF8FAF4.toInt(), 0xFF1D2A21.toInt()),
    LTGRAY(0xFFA3AA9E.toInt(), 0xFF1D2A21.toInt()),
    MEDGRAY(0xFF868C86.toInt(), 0xFF1D2A21.toInt()),
    GRAY(0xFF5A5F63.toInt()),
    DARKGRAY(0xFF3C4146.toInt());

    val number: Int get() = FIRST_NUMBER + ordinal

    companion object {
        private const val FIRST_NUMBER = 10
        val numbers = BigDecimal(FIRST_NUMBER)..BigDecimal(FIRST_NUMBER + entries.size - 1)

        fun numbered(number: Int): DrawingColor = entries[number - FIRST_NUMBER]
    }
}

/** A region between a curve and the x-axis that the graph fills in [ink]. */
sealed interface GraphShade {
    val lower: BigDecimal
    val upper: BigDecimal
    val ink: Int

    private val from: Double get() = minOf(lower, upper).toDouble()
    private val to: Double get() = maxOf(lower, upper).toDouble()

    /** [x], or the nearest end of the region, so that a column at its edge shows a height the region has. */
    fun inside(x: Double): Double = x.coerceIn(from, to)

    /** The columns of a plot over the region, counted from 0 to [width]. One narrower than a pixel still has one. */
    fun columns(window: GraphWindow, width: Int): IntRange? {
        if (to < window.xMin || from > window.xMax) return null
        fun column(x: Double) =
            ((x.coerceIn(window.xMin, window.xMax) - window.xMin) / (window.xMax - window.xMin) * width).roundToInt()
        return column(from)..column(to)
    }
}

/**
 * What one of [CalculatorFunction.shades] draws: the curve of its density and the region under it from [lower] to
 * [upper]. The [area] is that of the cumulative function, which knows nothing of the window or its pixels.
 */
data class DistributionShade(
    val function: CalculatorFunction,
    override val lower: BigDecimal,
    override val upper: BigDecimal,
    /** The arguments after the bounds, as far as they were given. */
    val shape: List<BigDecimal>,
    val color: DrawingColor,
    val area: BigDecimal
) : GraphShade {
    override val ink: Int get() = color.ink

    /** The density as an expression in X, for the values a graph asks for. */
    val curve: String = (listOf("X") + shape.map { it.toString().replace("E+", "E").replace("E", "EE") })
        .joinToString(",", CalculatorFunction.shades.getValue(function).density.entryText, ")")

    /** The two rows under the graph, each with a left and a right half that has as many digits as [fits]. */
    fun results(fits: (String) -> Boolean = { true }): List<Pair<String, String>> {
        fun short(name: String, value: BigDecimal): String {
            fun number(digits: Int) = CalculatorNumberFormat.format(value, digits = digits)
            return CalculatorNumberFormat.fitting({ it.length <= name.length + RESULT_CHARACTERS && fits(it) }) { name + number(it) }
        }
        val freedom = shape.singleOrNull()?.takeIf { function != CalculatorFunction.SHADE_NORMAL }
        return listOf(
            short("Area=", area) to freedom?.let { short("df=", it) }.orEmpty(),
            short("low=", lower) to short("up=", upper)
        )
    }

    private companion object {
        const val RESULT_CHARACTERS = 7
    }
}

/**
 * What `∫f(x)dx` fills, on both sides of the x-axis. The [heights] were read together with the [area], and the region
 * is gone once an equation is another one.
 */
data class IntegralShade(
    override val lower: BigDecimal,
    override val upper: BigDecimal,
    val area: BigDecimal,
    override val ink: Int,
    /** At even distances from the lower to the upper limit; null where the function has no value. */
    private val heights: List<Double?>
) : GraphShade {
    /** The height at the place read nearest to [x]. */
    fun height(x: Double): Double? {
        val span = upper.toDouble() - lower.toDouble()
        val place = if (span == 0.0) 0.0 else (x - lower.toDouble()) / span * heights.lastIndex
        return heights[place.roundToInt().coerceIn(heights.indices)]
    }

    companion object {
        /** More than the graph has columns. */
        private const val READINGS = 300

        internal fun of(lower: BigDecimal, upper: BigDecimal, area: BigDecimal, ink: Int, value: (BigDecimal) -> BigDecimal?): IntegralShade {
            val step = upper.subtract(lower).divide(BigDecimal(READINGS), CALCULATION_CONTEXT)
            return IntegralShade(
                lower, upper, area, ink,
                (0..READINGS).map { value(lower.add(step.multiply(BigDecimal(it)), CALCULATION_CONTEXT))?.toDouble()?.takeIf(Double::isFinite) }
            )
        }
    }
}

/** What a finished command does to the drawings. */
sealed interface DrawingChange {
    data class Add(val shade: DistributionShade) : DrawingChange
    data object Clear : DrawingChange
}

/** What drawings were made for. They are no longer true to a graph with another one. */
data class DrawingBasis(val window: GraphWindow?, val degrees: Boolean, val type: GraphType = GraphType.FUNCTION)

/** What the curves were made from: the equations with their switches, and the values of the variables in them. */
data class GraphSources(val equations: List<Pair<String, Boolean>>, val variables: Map<CalculatorVariable, CalculatorScalarValue>)

/**
 * The drawings over the graph, oldest first. They last until `ClrDraw`, another [DrawingBasis], for a region also other
 * [GraphSources], or the end of the session, and are never saved.
 */
class CalculatorDrawings {
    private val drawn = mutableListOf<GraphShade>()
    private var basis: DrawingBasis? = null

    /** What the regions of functions were made with, and when it was last found unchanged. */
    private var sources: GraphSources? = null
    private var revision = -1

    /** Those that are still true, as the reference keeps them: a distribution knows nothing of Y=, a region does. */
    val shades: List<GraphShade>
        get() {
            if (revision != CalculatorPersistence.revision && drawn.any { it is IntegralShade }) {
                if (sources != CalculatorDisplayMemory.graphSources()) drawn.removeAll { it is IntegralShade }
                revision = CalculatorPersistence.revision
            }
            return drawn
        }

    /** The newest distribution while its results are under the graph, which is until the graph is opened again. */
    var newest: DistributionShade? = null
        private set

    fun add(shade: GraphShade, basis: DrawingBasis) {
        open(basis)
        if (shade is IntegralShade) {
            // Those before it are judged by what they were made with.
            shades
            sources = CalculatorDisplayMemory.graphSources()
            revision = CalculatorPersistence.revision
        }
        if (drawn.size == MAXIMUM) drawn.removeFirst()
        drawn += shade
        newest = shade as? DistributionShade
    }

    /** Whether they are true to a graph in [window] that is beside another screen. */
    fun fits(window: GraphWindow): Boolean =
        basis == DrawingBasis(window, ModeSettingsMemory.usesDegrees(), GraphTypeMemory.type)

    /** The graph is shown for [basis]. */
    fun open(basis: DrawingBasis) {
        if (basis != this.basis) drawn.clear()
        this.basis = basis
        newest = null
    }

    fun clear() {
        drawn.clear()
        newest = null
    }

    companion object {
        /** Far more than a screen can show apart. It keeps their curves within what [CalculatorSamples] remembers. */
        const val MAXIMUM = 40
    }
}
