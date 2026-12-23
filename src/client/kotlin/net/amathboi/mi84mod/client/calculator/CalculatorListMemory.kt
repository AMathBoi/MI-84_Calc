package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.nio.file.Path
import net.fabricmc.loader.api.FabricLoader

/** The six built-in list variables. User-defined names live alongside them in [CalculatorListMemory]. */
enum class CalculatorListName : CalculatorToken {
    L1, L2, L3, L4, L5, L6;

    override val storage: String get() = name
    val token: String get() = storage

    companion object {
        fun fromToken(token: String): CalculatorListName? = entries.firstOrNull { it.token == token }
    }
}

/** The list variables an evaluation may read, or null for a name without a list. It never writes one. */
fun interface CalculatorListStore {
    fun value(name: String): CalculatorListValue?
}

/** List elements as text, each `real[,imaginary]` with all its digits. */
internal object CalculatorListCodec {
    /** The number of elements and every element, tab-separated. */
    fun encode(list: CalculatorListValue): String =
        (listOf(list.dimension.toString()) + list.values.map(::formatValue)).joinToString("\t")

    /** Null for anything but one complete list within the limit. */
    fun decode(text: String): CalculatorListValue? {
        val fields = text.split('\t', limit = CalculatorListValue.MAX_LIST_LENGTH + 2)
        val dimension = fields[0].toIntOrNull()?.takeIf { it in 0..CalculatorListValue.MAX_LIST_LENGTH } ?: return null
        val values = fields.drop(1).map { parseValue(it) ?: return null }
        return values.takeIf { it.size == dimension }?.let(::CalculatorListValue)
    }

    /** Null when either part of [text] is no number. */
    fun parseValue(text: String): CalculatorScalarValue? {
        val parts = text.split(',', limit = 2)
        val real = parts[0].toBigDecimalOrNull() ?: return null
        val imaginary = parts.getOrNull(1)?.toBigDecimalOrNull()
        return CalculatorScalarValue(real, imaginary)
    }

    fun formatValue(value: CalculatorScalarValue): String =
        value.real.toPlainString() + (value.imaginary?.let { ",$it" } ?: "")
}

/**
 * Persistent built-in list storage. The tab-delimited format is deliberately local to this new
 * file: one line per L1-L6, with elements encoded as real[,imaginary].
 */
object CalculatorListMemory : CalculatorListStore {
    private val memoryFile: Path =
        FabricLoader.getInstance().configDir.resolve("mi84_calc_lists.txt")
    private val values = CalculatorListName.entries.associateWith { CalculatorListValue(emptyList()) }
        .toMutableMap()
    private val namedValues = linkedMapOf<String, CalculatorListValue>()
    private val listOrder = CalculatorListName.entries.map(CalculatorListName::token).toMutableList()

    init { load() }

    fun value(name: CalculatorListName): CalculatorListValue = values.getValue(name)

    fun names(): List<String> = listOrder.toList()

    /** Named lists retain table order, but menus place them after the built-in L1–L6 entries. */
    fun namedNames(): List<String> = listOrder.filter { it in namedValues }

    override fun value(name: String): CalculatorListValue? =
        CalculatorListName.fromToken(name)?.let(::value) ?: namedValues[name]

    /** Named-list references cannot collide with Alpha scalar variables in expression storage. */
    fun referenceToken(name: String): String =
        if (CalculatorListName.fromToken(name) != null) name else "$NAME_MARK$name"

    fun set(name: CalculatorListName, value: CalculatorListValue) {
        set(name.token, value)
    }

    fun set(name: String, value: CalculatorListValue): Boolean {
        val builtIn = CalculatorListName.fromToken(name)
        val changes = value(name) != value
        when {
            builtIn != null -> values[builtIn] = value
            name in namedValues -> namedValues[name] = value
            else -> return false
        }
        save()
        if (changes) CalculatorStatisticsMemory.listsChanged(listOf(name))
        return true
    }

    /** Stores what one Home entry changed with a single save. A name that is new is added after the others. */
    fun store(changes: Map<String, CalculatorListValue>) {
        if (changes.isEmpty()) return
        val changed = changes.filter { (name, value) -> value(name) != value }.keys
        changes.forEach { (name, value) ->
            val builtIn = CalculatorListName.fromToken(name)
            if (builtIn != null) {
                values[builtIn] = value
            } else {
                require(isValidNamedList(name)) { "Not a list name: $name" }
                if (namedValues.put(name, value) == null) listOrder += name
            }
        }
        save()
        CalculatorStatisticsMemory.listsChanged(changed)
    }

    fun clear(name: CalculatorListName) = set(name, CalculatorListValue(emptyList()))

    fun clear(name: String): Boolean = set(name, CalculatorListValue(emptyList()))

    fun createNamed(name: String, before: String? = null): Boolean {
        if (!isValidNamedList(name) || name in namedValues || CalculatorListName.fromToken(name) != null) return false
        namedValues[name] = CalculatorListValue(emptyList())
        val index = before?.let(listOrder::indexOf)?.takeIf { it >= 0 } ?: listOrder.size
        listOrder.add(index, name)
        save()
        return true
    }

    /** The longest existing list name that [text] has at [start], after its `@`. Another factor may follow it. */
    internal fun namedPrefix(text: String, start: Int, lists: CalculatorListStore): String? {
        val letters = text.drop(start).takeWhile { it in 'A'..'Z' }
        return (letters.length downTo 1).map(letters::take).firstOrNull { lists.value(it) != null }
    }

    /** The name a whole [reference] such as `L1` or `@NAME` stands for, whether or not it has a list, or null. */
    internal fun nameOf(reference: String): String? =
        CalculatorListName.fromToken(reference)?.token
            ?: reference.takeIf { it.startsWith(NAME_MARK) }?.drop(1)?.takeIf(::isValidNamedList)

    fun isValidNamedList(name: String): Boolean =
        name.length in 1..5 && name.all { it in 'A'..'Z' }

    private fun load() {
        CalculatorPersistence.load(memoryFile) { lines ->
            lines.forEach { line ->
                val fields = line.split('\t')
                if (fields.firstOrNull() == ORDER_PREFIX) return@forEach
                if (fields.firstOrNull() == NAMED_PREFIX) {
                    val name = fields.getOrNull(1)?.takeIf(::isValidNamedList) ?: return@forEach
                    val parsed = fields.drop(2).mapNotNull(CalculatorListCodec::parseValue)
                    if (parsed.size == fields.size - 2 && parsed.size <= CalculatorListValue.MAX_LIST_LENGTH) {
                        namedValues[name] = CalculatorListValue(parsed)
                    }
                    return@forEach
                }
                val name = fields.firstOrNull()?.let(CalculatorListName::fromToken) ?: return@forEach
                val parsed = fields.drop(1).mapNotNull(CalculatorListCodec::parseValue)
                if (parsed.size == fields.size - 1 && parsed.size <= CalculatorListValue.MAX_LIST_LENGTH) {
                    values[name] = CalculatorListValue(parsed)
                }
            }
            val savedOrder = lines.firstOrNull { it.startsWith("$ORDER_PREFIX\t") }
                ?.split('\t')
                ?.drop(1)
                .orEmpty()
            if (savedOrder.isNotEmpty()) {
                listOrder.clear()
                savedOrder.filter { name ->
                    CalculatorListName.fromToken(name) != null || name in namedValues
                }.distinct().forEach(listOrder::add)
                (CalculatorListName.entries.map(CalculatorListName::token) + namedValues.keys)
                    .filterNot(listOrder::contains)
                    .forEach(listOrder::add)
            } else {
                namedValues.keys.forEach(listOrder::add)
            }
        }
    }

    private fun save() {
        CalculatorPersistence.save(memoryFile) {
            listOf((listOf(ORDER_PREFIX) + listOrder).joinToString("\t")) +
                CalculatorListName.entries.map { name ->
                (listOf(name.token) + value(name).values.map(CalculatorListCodec::formatValue)).joinToString("\t")
            } + listOrder.filter { it in namedValues }.map { name ->
                val value = namedValues.getValue(name)
                (listOf(NAMED_PREFIX, name) + value.values.map(CalculatorListCodec::formatValue)).joinToString("\t")
            }
        }
    }

    /** What a named list starts with in stored text; the LCD shows it as TI's small L. */
    const val NAME_MARK = '@'

    private const val NAMED_PREFIX = "user"
    private const val ORDER_PREFIX = "order"
}
