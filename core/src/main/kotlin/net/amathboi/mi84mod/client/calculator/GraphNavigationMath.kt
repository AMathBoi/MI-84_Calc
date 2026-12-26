package net.amathboi.mi84mod.client.calculator

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

object GraphNavigationMath {
    /** One step to the side. What earlier steps leave of a 0 is a 0. */
    fun clampedTraceX(currentX: Double, direction: Int, step: Double, xMin: Double, xMax: Double): Double =
        (currentX + direction * step).let { if (abs(it) < step * 1.0E-9) 0.0 else it }.coerceIn(xMin, xMax)

    fun nearestInteger(value: Double): BigDecimal = BigDecimal.valueOf(value).setScale(0, RoundingMode.HALF_EVEN)

    /**
     * The finite values ZoomFit has to show, or null while a point is still pending. Every point is
     * read once, also after a pending one, so that all of them are asked for together.
     */
    fun valuesToFit(
        expressions: List<String>,
        xMin: Double,
        xMax: Double,
        read: (String, Double) -> GraphReading
    ): List<Double>? {
        val readings = (0..FIT_INTERVALS).flatMap { index ->
            val x = xMin + index / FIT_INTERVALS.toDouble() * (xMax - xMin)
            expressions.map { read(it, x) }
        }
        if (readings.any(GraphReading::pending)) return null
        return readings.mapNotNull(GraphReading::value).filter(Double::isFinite)
    }

    /**
     * Rejects segments whose actual midpoint disagrees sharply with straight-line interpolation.
     * Undefined midpoints and pole-like curvature break the graph instead of drawing an asymptote.
     */
    fun shouldConnectSamples(
        startX: Double,
        startY: Double,
        endX: Double,
        endY: Double,
        yMin: Double,
        yMax: Double,
        evaluate: (Double) -> Double?
    ): Boolean {
        if (!startX.isFinite() || !startY.isFinite() ||
            !endX.isFinite() || !endY.isFinite() ||
            !yMin.isFinite() || !yMax.isFinite() ||
            endX <= startX || yMax <= yMin
        ) {
            return false
        }

        val midpointX = startX + (endX - startX) / 2.0
        val midpointY = evaluate(midpointX)?.takeIf(Double::isFinite) ?: return false
        val interpolatedMidpointY = startY + (endY - startY) / 2.0
        val allowedDeviation = (yMax - yMin) * MAX_MIDPOINT_DEVIATION_IN_WINDOW_SPANS
        return abs(midpointY - interpolatedMidpointY) <= allowedDeviation
    }

    private const val FIT_INTERVALS = 100
    private const val MAX_MIDPOINT_DEVIATION_IN_WINDOW_SPANS = 0.25
}
