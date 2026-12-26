package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import kotlin.math.atan2
import kotlin.math.hypot

/** The distance and the angle of a point and the way back, with angles in degrees where [usesDegrees] says so. */
class PolarCoordinates(private val usesDegrees: Boolean) {
    private val functions = RealFunctionEvaluator(usesDegrees)

    /** The coordinates of [distance], which can be negative, at [angle]. They are those of `cos(` and `sin(`, so 90° has an X of 0. */
    fun x(distance: Double, angle: Double): Double = distance * turn(CalculatorFunction.COSINE, angle)
    fun y(distance: Double, angle: Double): Double = distance * turn(CalculatorFunction.SINE, angle)

    private fun turn(function: CalculatorFunction, angle: Double) = functions.evaluate(function, listOf(BigDecimal.valueOf(angle))).toDouble()

    fun distance(x: Double, y: Double): Double = hypot(x, y)

    /** Above −180° up to 180°, and 0 at the origin. Adding 0.0 takes the sign from a -0.0, which would turn 180° round. */
    fun angle(x: Double, y: Double): Double = atan2(y + 0.0, x + 0.0).let { if (usesDegrees) Math.toDegrees(it) else it }

    companion object {
        /** In the angle unit of MODE. */
        fun ofMode() = PolarCoordinates(ModeSettingsMemory.usesDegrees())
    }
}
