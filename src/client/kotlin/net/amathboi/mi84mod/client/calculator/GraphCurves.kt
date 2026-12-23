package net.amathboi.mi84mod.client.calculator

/** Reads the equations of Y= for GRAPH, TRACE, TABLE and ZoomFit, each over the variable of its graph type. */
object GraphCurves {
    /** A place on a curve. Its coordinates can be undefined or pending, and [r] is what they come from in POLAR. */
    class Point(val x: GraphReading, val y: GraphReading, val r: GraphReading? = null)

    /** The place of the curve that starts at [curve], of a type that [follows][GraphType.followsRange] a range. */
    fun point(curve: Int, at: Double): Point {
        val rows = YEqualsMemory.rowsOf(curve).map { read(it, at) }
        if (GraphType.of(curve) != GraphType.POLAR) return Point(rows.first(), rows.last())
        val r = rows.single()
        val polar = PolarCoordinates.ofMode()
        fun coordinate(of: (Double, Double) -> Double) = GraphReading(r.value?.let { of(it, at) }, r.pending)
        return Point(coordinate(polar::x), coordinate(polar::y), r)
    }

    /** The equation in [slot] where its variable is [at]. A slow one is pending while another thread calculates it. */
    fun read(slot: Int, at: Double): GraphReading =
        CalculatorDisplayMemory.readForGraph(YEqualsMemory.equation(slot), at, GraphType.of(slot).variable)

    /** The points over [range] of the curve that starts at [curve], of a type that [follows][GraphType.followsRange] one. */
    fun path(curve: Int, range: ParameterRange): GraphPath =
        CalculatorDisplayMemory.samples.path(YEqualsMemory.rowsOf(curve).map(YEqualsMemory::equation), GraphType.of(curve), range)
}
