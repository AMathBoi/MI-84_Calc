package net.amathboi.mi84mod.client.calculator

import java.nio.file.Path
import net.fabricmc.loader.api.FabricLoader

/**
 * The graph types of MODE. Each has its own rows in Y=, which [equations] names in their order, and [rowsPerCurve] of
 * them together make one curve over [variable]. Those without equations are shown and refused.
 */
enum class GraphType(
    val label: String,
    val variable: CalculatorVariable,
    val equations: List<CalculatorEquationName>,
    val rowsPerCurve: Int = 1
) {
    FUNCTION("Function", CalculatorVariable.X, CalculatorYFunction.entries),
    PARAMETRIC("Parametric", CalculatorVariable.T, CalculatorParametricFunction.entries, rowsPerCurve = 2),
    POLAR("Polar", CalculatorVariable.THETA, CalculatorPolarFunction.entries),
    SEQUENCE("Seq", CalculatorVariable.N, emptyList());

    val available: Boolean get() = equations.isNotEmpty()

    /** The places of its equations in the one numbering that every graph screen uses. */
    val slots: IntRange get() = if (available) equations.first().slot..equations.last().slot else IntRange.EMPTY

    /** The WINDOW rows of the range that [variable] goes through, or none where a curve goes through the columns of the graph. */
    val range: List<CalculatorWindowVariable>
        get() = when (this) {
            PARAMETRIC -> listOf(CalculatorWindowVariable.T_MIN, CalculatorWindowVariable.T_MAX, CalculatorWindowVariable.T_STEP)
            POLAR -> listOf(CalculatorWindowVariable.THETA_MIN, CalculatorWindowVariable.THETA_MAX, CalculatorWindowVariable.THETA_STEP)
            FUNCTION, SEQUENCE -> emptyList()
        }

    /** Whether its curves go through [range] and not through the columns of the graph. */
    val followsRange: Boolean get() = range.isNotEmpty()

    /** The first equation of each curve by the number that `FnOn` and `FnOff` take. */
    val numbered: Map<Int, CalculatorEquationName>
        get() = if (this == FUNCTION) CalculatorYFunction.entries.associateBy(CalculatorYFunction::number)
        else equations.chunked(rowsPerCurve).withIndex().associate { (index, rows) -> index + 1 to rows.first() }

    companion object {
        /** Every equation at its slot. */
        val equations: List<CalculatorEquationName> = entries.flatMap(GraphType::equations)

        /** The type of the equation in [slot]. */
        fun of(slot: Int): GraphType = entries.first { slot in it.slots }
    }
}

/**
 * The graph type in use, and the one file for what belongs to a type other than FUNCTION and for newer rows of MODE. Older versions
 * never open it. A line is `name<tab>value`, and one with a name that this version does not know stays as it is.
 */
object GraphTypeMemory {
    private const val TYPE = "Type"
    private val file: Path = FabricLoader.getInstance().configDir.resolve("mi84_calc_graph_types.txt")
    private val values = linkedMapOf<String, String>()

    var type = GraphType.FUNCTION
        private set

    init {
        load()
    }

    /** False for a type that is not available, which changes nothing. */
    fun select(chosen: GraphType): Boolean {
        if (!chosen.available) return false
        if (chosen != type) {
            type = chosen
            store(mapOf(TYPE to chosen.name))
        }
        return true
    }

    /** What another store keeps here under [name]. */
    fun stored(name: String): String? = values[name]

    fun store(changes: Map<String, String>) {
        values += changes
        CalculatorPersistence.save(file) { values.map { (name, value) -> "$name\t$value" } }
    }

    private fun load() {
        CalculatorPersistence.load(file, lenient = true) { lines ->
            lines.filter { '\t' in it }.forEach { values[it.substringBefore('\t')] = it.substringAfter('\t') }
        }
        type = GraphType.entries.firstOrNull { it.name == values[TYPE] && it.available } ?: GraphType.FUNCTION
    }
}
