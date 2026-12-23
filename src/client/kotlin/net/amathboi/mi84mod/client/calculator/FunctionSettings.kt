package net.amathboi.mi84mod.client.calculator

/** The line styles in the order of the reference's dialog. Those not [available] are shown there and refused. */
enum class FunctionLineStyle(val label: String, val available: Boolean = true) {
    THICK("Thick"),
    SHADE_ABOVE("Shade above", available = false),
    SHADE_BELOW("Shade below", available = false),
    PATH("Path", available = false),
    ANIMATE("Animate", available = false),
    DOT_THICK("Dot-thick"),
    DOT_THIN("Dot-thin"),
    THIN("Thin");

    val dotted: Boolean get() = this == DOT_THICK || this == DOT_THIN
    val thick: Boolean get() = this == THICK || this == DOT_THICK

    /** Pixels of the line across. */
    val width: Int get() = if (thick) 2 else 1

    /** Pixels along the line from one mark to the next. */
    val dotDistance: Int get() = if (!dotted) 1 else if (thick) 5 else 3
}

/** The switch, color and line of one function. A null [color] is purple, which only Y5 starts with and has no number. */
data class FunctionSettings(
    val color: DrawingColor?,
    val style: FunctionLineStyle = FunctionLineStyle.THIN,
    val on: Boolean = true
) {
    val ink: Int get() = color?.ink ?: PURPLE_INK

    /** The same for text, which a pale color would make unreadable. */
    val textInk: Int get() = color?.textInk ?: PURPLE_INK
    val colorName: String get() = color?.name ?: PURPLE

    /** `On<tab>BLUE<tab>THIN`. */
    fun encode(): String = listOf(if (on) "On" else "Off", colorName, style.name).joinToString("\t")

    companion object {
        private const val PURPLE = "PURPLE"
        private const val PURPLE_INK = 0xFF7A2FD0.toInt()
        private const val Y0_EQUATION = "Y0="

        /** What each of Y1 to Y9 and Y0 starts with: on, one thin line and the color it has always had. */
        val defaults: List<FunctionSettings> = listOf(
            DrawingColor.BLUE, DrawingColor.RED, DrawingColor.GREEN, DrawingColor.ORANGE, null,
            DrawingColor.LTBLUE, DrawingColor.MAGENTA, DrawingColor.YELLOW, DrawingColor.GRAY, DrawingColor.BLACK
        ).map { FunctionSettings(it) }

        /** The colors of the curves of every other type, as the reference starts with them. */
        private val others = listOf(
            DrawingColor.BLUE, DrawingColor.RED, DrawingColor.BLACK, DrawingColor.MAGENTA, DrawingColor.GREEN, DrawingColor.ORANGE
        ).map { FunctionSettings(it) }

        /** What the curve in [slot] starts with. Only the first row of a curve counts. */
        fun default(slot: Int): FunctionSettings {
            val type = GraphType.of(slot)
            val curves = if (type == GraphType.FUNCTION) defaults else others
            return curves[(slot - type.slots.first) / type.rowsPerCurve]
        }

        private fun name(slot: Int) = CalculatorYFunction.entries[slot].name

        /** The colors that the function in [slot] can have, in the order of their numbers. */
        fun colors(slot: Int): List<DrawingColor?> = if (default(slot).color == null) DrawingColor.entries + null else DrawingColor.entries

        /**
         * The lines of the file beside the equations of Y1 to Y9: `Y1<tab>On<tab>BLUE<tab>THIN` for each function,
         * and the equation of Y0. Older versions never open it, so they can neither lose nor change it.
         */
        fun encode(settings: List<FunctionSettings>, y0: String): List<String> =
            settings.mapIndexed { slot, it -> name(slot) + "\t" + it.encode() } + "$Y0_EQUATION\t$y0"

        /** Every value of [lines] that can be read. Any other keeps its default, and lines may be in any order. */
        fun decode(lines: List<String>): Pair<List<FunctionSettings>, String> {
            val values = lines.map { it.split('\t') }.associateBy(List<String>::first)
            val settings = defaults.indices.map { decode(it, values[name(it)].orEmpty().drop(1)) }
            return settings to values[Y0_EQUATION]?.getOrNull(1).orEmpty()
        }

        /** The look of the curve in [slot] from the [fields] that [encode] wrote. */
        fun decode(slot: Int, fields: List<String>): FunctionSettings {
            val default = default(slot)
            val color = fields.getOrNull(1)
            return FunctionSettings(
                colors(slot).firstOrNull { (it?.name ?: PURPLE) == color } ?: default.color,
                FunctionLineStyle.entries.firstOrNull { it.name == fields.getOrNull(2) && it.available } ?: default.style,
                fields.getOrNull(0) != "Off"
            )
        }
    }
}

/** What a finished `FnOn` or `FnOff` does. [functions] is null for all curves of the graph type in use. */
data class FunctionSwitch(val functions: Set<CalculatorEquationName>?, val on: Boolean)
