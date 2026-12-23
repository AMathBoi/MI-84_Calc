package net.amathboi.mi84mod.client.calculator

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import net.amathboi.mi84mod.client.calculator.controller.CalculatorController
import net.amathboi.mi84mod.client.calculator.controller.DrawingController
import net.amathboi.mi84mod.client.calculator.controller.GraphCalcController
import net.amathboi.mi84mod.client.calculator.controller.GraphCalcRows
import net.amathboi.mi84mod.client.calculator.controller.TraceController
import net.amathboi.mi84mod.client.calculator.input.CalculatorKeyLayout
import net.amathboi.mi84mod.client.calculator.ui.CalculatorTypography
import net.amathboi.mi84mod.client.calculator.ui.GraphLayout
import net.amathboi.mi84mod.client.calculator.ui.GraphWindow
import net.amathboi.mi84mod.client.calculator.ui.TraceState
import net.amathboi.mi84mod.client.calculator.ui.ZoomGraphOperation
import net.amathboi.mi84mod.client.calculator.ui.LcdPlotInk
import net.minecraft.client.gui.GuiGraphics

/** Graph-only renderer, including axes, functions, trace, and interactive zoom markers. */
class CalculatorGraphRenderer(private val controller: CalculatorController) {
    private var reduceMotion = false
    private var typography = CalculatorTypography.PIXEL

    /** Whether there is only one row of text under the plot, so that some of it goes to the right end of the one above. */
    private var compact = false

    /** The window that was drawn last, for a graph beside WINDOW while a field there cannot be read. */
    private var lastWindow: GraphWindow? = null

    private fun blinkVisible(): Boolean = reduceMotion || (System.currentTimeMillis() / 500L) % 2L == 0L

    /** Without [hasKeys] the graph is beside a screen that has them. Then it shows [mark] and no cursor of its own. */
    fun render(
        guiGraphics: GuiGraphics,
        x: Int,
        y: Int,
        layout: GraphLayout,
        hasKeys: Boolean = true,
        mark: TraceState? = null,
        reduceMotion: Boolean = false,
        typography: CalculatorTypography = CalculatorTypography.PIXEL
    ) {
        this.reduceMotion = reduceMotion
        this.typography = typography
        compact = layout.textRows == 1
        val frame = layout.area
        val contentTop = y + CalculatorKeyLayout.LCD_Y + CalculatorKeyLayout.STATUS_STRIP_HEIGHT + 1
        val contentLeft = x + CalculatorKeyLayout.LCD_X
        val left = contentLeft + layout.plot.left
        val right = contentLeft + layout.plot.right - 1
        val top = contentTop + layout.plot.top
        val bottom = contentTop + layout.plot.bottom - 1
        val labelY = contentTop + frame.top + 1
        val lowerRow = contentTop + frame.bottom - 1 - LcdFace.SMALL.capHeight
        guiGraphics.fill(left, top, right + 1, bottom + 1, PLOT_COLOR)
        val graphWindow = controller.readGraphWindow() ?: lastWindow.takeUnless { hasKeys }
        lastWindow = graphWindow ?: lastWindow

        if (graphWindow == null) {
            CalculatorTextRenderer.draw(guiGraphics, "INVALID WINDOW", left + 1, top + 1, typography = typography)
            return
        }

        if (hasKeys) renderText(guiGraphics, left, right, labelY, lowerRow)
        renderGraphGrid(guiGraphics, left, right, top, bottom, graphWindow)
        if (FormatSettingsMemory.showsAxes()) {
            renderGraphAxes(guiGraphics, left, right, top, bottom, graphWindow)
        }
        if (FormatSettingsMemory.showsLabels()) {
            renderGraphAxisLabels(guiGraphics, left, right, top, bottom, graphWindow)
        }
        // Under the functions and plots, which a fill would hide.
        if (hasKeys || controller.state.drawings.fits(graphWindow)) controller.state.drawings.shades.forEach { renderShade(guiGraphics, it, left, right, top, bottom, graphWindow) }
        val range = DrawingController.range()
        val paths = mutableMapOf<GraphPath, Drawn>()
        YEqualsMemory.used().forEach { index ->
            val look = YEqualsMemory.settings(index)
            if (GraphType.of(index).followsRange) {
                range?.let { renderPath(guiGraphics, GraphCurves.path(index, it), paths, look, left, right, top, bottom, graphWindow) }
                return@forEach
            }
            renderGraphFunction(guiGraphics, look.ink, look.style, left, right, top, bottom, graphWindow) { x ->
                GraphCurves.read(index, x).value
            }
        }
        drawn = paths
        renderStatPlots(guiGraphics, left, right, top, bottom, graphWindow)
        mark?.let { renderTraceMark(guiGraphics, it, left, right, top, bottom, graphWindow) }
        if (!hasKeys) return
        controller.state.graphCalc?.marks?.forEach { (question, at) ->
            renderBound(guiGraphics, question, at.toDouble(), left, right, top, bottom, graphWindow)
        }
        renderGraphTrace(guiGraphics, left, right, top, bottom, graphWindow)
        renderZoomGraphSelection(guiGraphics, left, right, top, bottom, graphWindow)
    }

    private fun renderZoomGraphSelection(
        guiGraphics: GuiGraphics,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        val zoom = controller.state.zoomGraph ?: return
        val cursorX = graphXToPixel(zoom.x, left, right, graphWindow)
        val cursorY = graphYToPixel(zoom.y, top, bottom, graphWindow)

        if (zoom.operation == ZoomGraphOperation.BOX && zoom.anchorX != null && zoom.anchorY != null) {
            val anchorX = graphXToPixel(zoom.anchorX!!, left, right, graphWindow)
            val anchorY = graphYToPixel(zoom.anchorY!!, top, bottom, graphWindow)
            val boxLeft = min(anchorX, cursorX)
            val boxRight = max(anchorX, cursorX)
            val boxTop = min(anchorY, cursorY)
            val boxBottom = max(anchorY, cursorY)
            guiGraphics.fill(boxLeft, boxTop, boxRight + 1, boxTop + 1, DISPLAY_TEXT_COLOR)
            guiGraphics.fill(boxLeft, boxBottom, boxRight + 1, boxBottom + 1, DISPLAY_TEXT_COLOR)
            guiGraphics.fill(boxLeft, boxTop, boxLeft + 1, boxBottom + 1, DISPLAY_TEXT_COLOR)
            guiGraphics.fill(boxRight, boxTop, boxRight + 1, boxBottom + 1, DISPLAY_TEXT_COLOR)
        }

        if (blinkVisible()) {
            guiGraphics.fill(cursorX - 3, cursorY, cursorX + 4, cursorY + 1, DISPLAY_TEXT_COLOR)
            guiGraphics.fill(cursorX, cursorY - 3, cursorX + 1, cursorY + 4, DISPLAY_TEXT_COLOR)
        }
    }

    /** What TRACE, CALC and a distribution write above and below the plot. */
    private fun renderText(guiGraphics: GuiGraphics, left: Int, right: Int, labelY: Int, lowerRow: Int) {
        val state = controller.state
        val trace = state.trace
        if (trace == null) {
            state.drawings.newest?.let { renderShadeResults(guiGraphics, it, left, right, labelY, lowerRow) }
            return
        }
        val rows = footer(trace, right - left)
        // A curve with two equations fills the row above, so its T is beside X and Y then.
        val pair = trace.functionIndex?.let { YEqualsMemory.rowsOf(it).count() > 1 } == true
        val labelAbove = compact && !pair && rows.label.isNotEmpty()
        val aboveWidth = if (labelAbove) LcdText.inkWidth(rows.label, LcdFace.SMALL, typography) + HALF_ROW_MARGIN else 0
        if (FormatSettingsMemory.showsExpressions()) renderFunctionLabel(guiGraphics, left, right - aboveWidth, labelY)

        fun draw(text: String, at: Int, row: Int, ink: Int?) =
            CalculatorTextRenderer.draw(guiGraphics, NegativeSign.answer(text), at, row, ink ?: DISPLAY_TEXT_COLOR, typography)
        val typed = state.graphCalc?.entry
        val typing = typed != null
        // An exponent in the number reaches into the row of the question, which then makes room for it.
        val raised = typed != null && !ScreenSettingsMemory.classic && MathDisplayTokens.firstPowerIn(PowerNotation.boxed(typed.text)) != null
        val hasLowerRow = typing || rows.first.isNotEmpty() || rows.second.isNotEmpty()
        val labelEnd = right - LcdText.inkWidth(rows.label, LcdFace.SMALL, typography)
        when {
            labelAbove -> draw(rows.label, labelEnd, labelY, rows.labelInk)
            // The number that is typed starts at the left.
            compact -> draw(rows.label, if (typing) labelEnd else left, lowerRow, rows.labelInk)
            else -> draw(rows.label, if (raised) labelEnd else left, if (hasLowerRow) lowerRow - DISPLAY_LINE_HEIGHT else lowerRow, rows.labelInk)
        }
        val columns = if (compact && pair && rows.label.isNotEmpty()) 3 else 2
        draw(rows.first, left + (columns - 2) * (right - left) / columns, lowerRow, rows.ink)
        draw(rows.second, left + (columns - 1) * (right - left) / columns, lowerRow, rows.ink)
    }

    /** The lower rows of the CALC menu, which are those of TRACE without it. */
    private fun footer(trace: TraceState, width: Int): GraphCalcRows {
        val columns = if (compact && GraphTypeMemory.type == GraphType.PARAMETRIC) 3 else 2
        fun fits(text: String, wholeRow: Boolean) =
            LcdText.inkWidth(text, LcdFace.SMALL, typography) <= if (wholeRow) width else width / columns - HALF_ROW_MARGIN
        controller.state.graphCalc?.let { return GraphCalcController.rows(it, trace, ::fits) }
        val ink = trace.functionIndex?.let { YEqualsMemory.settings(it).textInk }
        if (!FormatSettingsMemory.showsCoordinates()) return GraphCalcRows("", ink, "", "", ink)
        val (first, second) = TraceController.labels(trace) { fits(it, wholeRow = false) }
        return GraphCalcRows(TraceController.parameterLabel(trace) { fits(it, wholeRow = false) }.orEmpty(), ink, first, second, ink)
    }

    private fun renderFunctionLabel(guiGraphics: GuiGraphics, left: Int, right: Int, labelY: Int) {
        val function = controller.state.trace?.functionIndex ?: return
        val rows = YEqualsMemory.rowsOf(function)
        val width = (right - left) / rows.count()
        rows.forEachIndexed { place, row ->
            val equation = NegativeSign.entry(ClassicNotation.text(PowerNotation.onOneLine(YEqualsMemory.equation(row))))
            val label = "${YEqualsMemory.name(row)}=$equation"
            val shown = shortenedLabel(label, if (rows.count() == 1) width else width - HALF_ROW_MARGIN)
            CalculatorTextRenderer.draw(guiGraphics, shown, left + place * width, labelY, YEqualsMemory.settings(function).textInk, typography)
        }
    }

    /** A dashed line at an answered bound or limit, with an arrow at the top towards the side that counts. */
    private fun renderBound(
        guiGraphics: GuiGraphics,
        question: GraphQuestion,
        at: Double,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        val function = controller.state.graphCalc?.curves?.firstOrNull() ?: return
        val color = YEqualsMemory.settings(function).textInk
        val lineX = graphXToPixel(at, left, right, graphWindow)
        for (dashY in top..bottom step 4) guiGraphics.fill(lineX, dashY, lineX + 1, min(dashY + 2, bottom + 1), color)
        val direction = if (question == GraphQuestion.RIGHT_BOUND) -1 else 1
        for (offset in 1..3) {
            val arrowX = lineX + direction * offset
            if (arrowX in left..right) guiGraphics.fill(arrowX, top + offset - 1, arrowX + 1, top + 6 - offset, color)
        }
    }

    /** The one-line form of an equation often does not fit, so dots show that it goes on. */
    private fun shortenedLabel(label: String, available: Int): String {
        fun fits(text: String) = LcdText.inkWidth(text, LcdFace.SMALL, typography) <= available
        if (fits(label)) return label
        var shown = label
        while (shown.isNotEmpty() && !fits("$shown...")) shown = shown.dropLast(1)
        return "$shown..."
    }

    private fun renderGraphTrace(
        guiGraphics: GuiGraphics,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        val trace = controller.state.trace ?: return
        val calc = controller.state.graphCalc
        // A typed number has no place on the graph before it is entered.
        if (!blinkVisible() || calc?.entry != null) return

        renderTraceMark(guiGraphics, trace, left, right, top, bottom, graphWindow)
        // While an intersection is asked for, the curve that is already chosen keeps a mark as well.
        calc?.takeIf { it.result == null }?.curves?.filter { it != trace.functionIndex }?.forEach {
            renderTraceMark(guiGraphics, trace.copy(functionIndex = it), left, right, top, bottom, graphWindow)
        }
    }

    private fun renderTraceMark(
        guiGraphics: GuiGraphics,
        trace: TraceState,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        val place = TraceController.place(trace)
        val graphX = place.x.value ?: return
        val graphY = place.y.value ?: return
        if (!graphY.isFinite() || graphX !in graphWindow.xMin..graphWindow.xMax ||
            graphY !in graphWindow.yMin..graphWindow.yMax
        ) return

        val markerX = graphXToPixel(graphX, left, right, graphWindow)
        val markerY = graphYToPixel(graphY, top, bottom, graphWindow)
        for (offset in -2..2) {
            guiGraphics.fill(
                markerX + offset,
                markerY + offset,
                markerX + offset + 1,
                markerY + offset + 1,
                DISPLAY_TEXT_COLOR
            )
            guiGraphics.fill(
                markerX + offset,
                markerY - offset,
                markerX + offset + 1,
                markerY - offset + 1,
                DISPLAY_TEXT_COLOR
            )
        }
    }

    private fun renderGraphAxes(
        guiGraphics: GuiGraphics,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        val xAxisY = if (0.0 in graphWindow.yMin..graphWindow.yMax) {
            graphYToPixel(0.0, top, bottom, graphWindow)
        } else {
            null
        }
        val yAxisX = if (0.0 in graphWindow.xMin..graphWindow.xMax) {
            graphXToPixel(0.0, left, right, graphWindow)
        } else {
            null
        }
        xAxisY?.let { guiGraphics.fill(left, it, right + 1, it + 1, GRAPH_AXIS_COLOR) }
        yAxisX?.let { guiGraphics.fill(it, top, it + 1, bottom + 1, GRAPH_AXIS_COLOR) }

        if (xAxisY != null) {
            forEachTick(graphWindow.xMin, graphWindow.xMax, graphWindow.xScale) { tick ->
                val tickX = graphXToPixel(tick, left, right, graphWindow)
                guiGraphics.fill(tickX, xAxisY - 1, tickX + 1, xAxisY + 2, GRAPH_AXIS_COLOR)
            }
        }
        if (yAxisX != null) {
            forEachTick(graphWindow.yMin, graphWindow.yMax, graphWindow.yScale) { tick ->
                val tickY = graphYToPixel(tick, top, bottom, graphWindow)
                guiGraphics.fill(yAxisX - 1, tickY, yAxisX + 2, tickY + 1, GRAPH_AXIS_COLOR)
            }
        }
    }

    private fun renderGraphGrid(
        guiGraphics: GuiGraphics,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        val style = FormatSettingsMemory.gridStyle()
        if (style == "GridOff") return
        val xTicks = tickValues(graphWindow.xMin, graphWindow.xMax, graphWindow.xScale)
        val yTicks = tickValues(graphWindow.yMin, graphWindow.yMax, graphWindow.yScale)
        if (xTicks.size.toLong() * yTicks.size.toLong() > MAX_GRID_POINTS) return

        if (style == "GridLine") {
            xTicks.forEach { tick ->
                val tickX = graphXToPixel(tick, left, right, graphWindow)
                guiGraphics.fill(tickX, top, tickX + 1, bottom + 1, GRAPH_GRID_COLOR)
            }
            yTicks.forEach { tick ->
                val tickY = graphYToPixel(tick, top, bottom, graphWindow)
                guiGraphics.fill(left, tickY, right + 1, tickY + 1, GRAPH_GRID_COLOR)
            }
        } else {
            xTicks.forEach { xTick ->
                val tickX = graphXToPixel(xTick, left, right, graphWindow)
                yTicks.forEach { yTick ->
                    val tickY = graphYToPixel(yTick, top, bottom, graphWindow)
                    guiGraphics.fill(tickX, tickY, tickX + 1, tickY + 1, GRAPH_GRID_COLOR)
                }
            }
        }
    }

    private fun renderGraphAxisLabels(
        guiGraphics: GuiGraphics,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        val xAxisY = if (0.0 in graphWindow.yMin..graphWindow.yMax) {
            graphYToPixel(0.0, top, bottom, graphWindow)
        } else {
            bottom - DISPLAY_LINE_HEIGHT
        }
        val yAxisX = if (0.0 in graphWindow.xMin..graphWindow.xMax) {
            graphXToPixel(0.0, left, right, graphWindow)
        } else {
            left
        }
        val xLabelWidth = LcdText.inkWidth("X", LcdFace.SMALL, typography).coerceAtLeast(3)
        CalculatorTextRenderer.draw(guiGraphics, "X", right - xLabelWidth, xAxisY + 2, GRAPH_AXIS_COLOR, typography)
        CalculatorTextRenderer.draw(guiGraphics, "Y", yAxisX + 2, top, GRAPH_AXIS_COLOR, typography)
    }

    private fun renderGraphFunction(
        guiGraphics: GuiGraphics,
        color: Int,
        style: FunctionLineStyle,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow,
        valueAt: (Double) -> Double?
    ) {
        val plotWidth = (right - left).coerceAtLeast(1)
        val sampleColumns =
            (0..plotWidth step graphWindow.xResolution.coerceAtMost(plotWidth)).toMutableList()
        if (sampleColumns.lastOrNull() != plotWidth) sampleColumns += plotWidth
        val pen = GraphPen(style, left, right, top, bottom) { fillLeft, fillTop, fillRight, fillBottom ->
            guiGraphics.fill(fillLeft, fillTop, fillRight, fillBottom, color)
        }

        var previous: GraphSample? = null
        sampleColumns.forEach { column ->
            val graphX =
                graphWindow.xMin + column.toDouble() / plotWidth * (graphWindow.xMax - graphWindow.xMin)
            val current = valueAt(graphX)?.takeIf(Double::isFinite)?.let { GraphSample(left + column, graphX, it) }
            val prior = previous
            val connected = prior != null && current != null && GraphNavigationMath.shouldConnectSamples(
                prior.x, prior.y, current.x, current.y, graphWindow.yMin, graphWindow.yMax, valueAt
            )
            if (!connected) pen.lift()
            if (current != null) {
                val first = if (connected) checkNotNull(prior).pixelX + 1 else current.pixelX
                for (pixelX in first..current.pixelX) {
                    val graphY = if (prior == null || pixelX == current.pixelX) current.y
                    else prior.y + (current.y - prior.y) * (pixelX - prior.pixelX) / (current.pixelX - prior.pixelX)
                    pen.moveTo(pixelX, graphYToPixel(graphY, top, bottom, graphWindow))
                }
            }
            previous = current
        }
    }

    /** The pixels of a path in a plot, kept while it is shown because it can have thousands of points and only grows. */
    private class Drawn(val basis: List<Any>, val raster: GraphRaster)

    private var drawn = emptyMap<GraphPath, Drawn>()

    private fun renderPath(
        guiGraphics: GuiGraphics,
        path: GraphPath,
        kept: MutableMap<GraphPath, Drawn>,
        look: FunctionSettings,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        val basis = listOf(graphWindow, look.style, right - left, bottom - top)
        val shown = drawn[path]?.takeIf { it.basis == basis }
            ?: Drawn(basis, GraphRaster(path, graphWindow, look.style, right - left, bottom - top))
        kept[path] = shown
        shown.raster.runs().forEach { guiGraphics.fill(left + it.left, top + it.row, left + it.right, top + it.row + 1, look.ink) }
    }

    private fun renderShade(
        guiGraphics: GuiGraphics,
        shade: GraphShade,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) = when (shade) {
        is DistributionShade -> renderDistribution(guiGraphics, shade, left, right, top, bottom, graphWindow)
        is IntegralShade -> renderRegion(guiGraphics, shade, left, right, top, bottom, graphWindow, shade::height)
    }

    /** Fills [shade] from the x-axis to the [height] of its curve, above and below it. */
    private fun renderRegion(
        guiGraphics: GuiGraphics,
        shade: GraphShade,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow,
        height: (Double) -> Double?
    ) {
        val plotWidth = (right - left).coerceAtLeast(1)
        shade.columns(graphWindow, plotWidth)?.forEach { column ->
            val x = graphWindow.xMin + column.toDouble() / plotWidth * (graphWindow.xMax - graphWindow.xMin)
            val curve = height(shade.inside(x)) ?: return@forEach
            val (low, high) = min(curve, 0.0) to max(curve, 0.0)
            if (curve == 0.0 || high < graphWindow.yMin || low > graphWindow.yMax) return@forEach
            val fillTop = graphYToPixel(high.coerceAtMost(graphWindow.yMax), top, bottom, graphWindow)
            val fillBottom = graphYToPixel(low.coerceAtLeast(graphWindow.yMin), top, bottom, graphWindow)
            guiGraphics.fill(left + column, fillTop, left + column + 1, fillBottom + 1, shade.ink)
        }
    }

    /** Another thread calculates the curve, which appears with its fill as the values arrive. */
    private fun renderDistribution(
        guiGraphics: GuiGraphics,
        shade: DistributionShade,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        fun density(x: Double) = CalculatorDisplayMemory.readInBackground(shade.curve, x).value
        renderRegion(guiGraphics, shade, left, right, top, bottom, graphWindow, ::density)
        renderGraphFunction(
            guiGraphics, shade.color.ink, FunctionLineStyle.THIN, left, right, top, bottom, graphWindow.copy(xResolution = 1), ::density
        )
    }

    private fun renderShadeResults(guiGraphics: GuiGraphics, shade: DistributionShade, left: Int, right: Int, labelY: Int, lowerRow: Int) {
        fun fits(text: String) = LcdText.inkWidth(text, LcdFace.SMALL, typography) <= (right - left) / 2 - HALF_ROW_MARGIN
        shade.results(::fits).asReversed().forEachIndexed { row, (first, second) ->
            val rowY = if (compact && row > 0) labelY else lowerRow - row * DISPLAY_LINE_HEIGHT
            CalculatorTextRenderer.draw(guiGraphics, NegativeSign.answer(first), left, rowY, shade.color.textInk, typography)
            CalculatorTextRenderer.draw(guiGraphics, NegativeSign.answer(second), (left + right) / 2, rowY, shade.color.textInk, typography)
        }
    }

    /** Phase 6 graph integration begins with the point-based Scatter and Line types. */
    private fun renderStatPlots(
        guiGraphics: GuiGraphics,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        CalculatorClip.push(guiGraphics, left, top, right + 1, bottom + 1)
        repeat(StatPlotSettingsMemory.size()) { plotIndex ->
            val plot = StatPlotSettingsMemory.plot(plotIndex)
            if (!plot.enabled || !StatPlotSettingsMemory.typeRendersOnGraph(plot.type)) {
                return@repeat
            }
            val points = StatPlotGraphData.points(plotIndex) ?: return@repeat
            var previous: StatPlotPoint? = null
            points.forEach { point ->
                if (point == null) {
                    previous = null
                    return@forEach
                }
                if (plot.type == StatPlotType.LINE) {
                    previous?.let { prior ->
                        StatPlotGraphData.clipSegment(
                            prior,
                            point,
                            graphWindow.xMin,
                            graphWindow.xMax,
                            graphWindow.yMin,
                            graphWindow.yMax
                        )?.let { segment ->
                            drawStatPlotSegment(
                                guiGraphics,
                                segment,
                                LcdPlotInk.forIdentity(plot.color),
                                left,
                                right,
                                top,
                                bottom,
                                graphWindow
                            )
                        }
                    }
                }
                if (point.x in graphWindow.xMin..graphWindow.xMax &&
                    point.y in graphWindow.yMin..graphWindow.yMax
                ) {
                    drawStatPlotMark(
                        guiGraphics,
                        graphXToPixel(point.x, left, right, graphWindow),
                        graphYToPixel(point.y, top, bottom, graphWindow),
                        plot.mark,
                        LcdPlotInk.forIdentity(plot.color)
                    )
                }
                previous = point
            }
        }
        CalculatorClip.pop(guiGraphics)
    }

    private fun drawStatPlotSegment(
        guiGraphics: GuiGraphics,
        segment: StatPlotSegment,
        color: Int,
        left: Int,
        right: Int,
        top: Int,
        bottom: Int,
        graphWindow: GraphWindow
    ) {
        val startX = graphXToPixel(segment.start.x, left, right, graphWindow)
        val startY = graphYToPixel(segment.start.y, top, bottom, graphWindow)
        val endX = graphXToPixel(segment.end.x, left, right, graphWindow)
        val endY = graphYToPixel(segment.end.y, top, bottom, graphWindow)
        val steps = max(abs(endX - startX), abs(endY - startY)).coerceAtLeast(1)
        repeat(steps + 1) { step ->
            val progress = step.toDouble() / steps
            val pixelX = (startX + (endX - startX) * progress).roundToInt()
            val pixelY = (startY + (endY - startY) * progress).roundToInt()
            guiGraphics.fill(pixelX, pixelY, pixelX + 1, pixelY + 1, color)
        }
    }

    private fun drawStatPlotMark(
        guiGraphics: GuiGraphics,
        pixelX: Int,
        pixelY: Int,
        mark: StatPlotMark,
        color: Int
    ) {
        when (mark) {
            StatPlotMark.OPEN_SQUARE -> {
                guiGraphics.fill(pixelX - 2, pixelY - 2, pixelX + 3, pixelY - 1, color)
                guiGraphics.fill(pixelX - 2, pixelY + 2, pixelX + 3, pixelY + 3, color)
                guiGraphics.fill(pixelX - 2, pixelY - 1, pixelX - 1, pixelY + 2, color)
                guiGraphics.fill(pixelX + 2, pixelY - 1, pixelX + 3, pixelY + 2, color)
            }
            StatPlotMark.PLUS -> {
                guiGraphics.fill(pixelX - 2, pixelY, pixelX + 3, pixelY + 1, color)
                guiGraphics.fill(pixelX, pixelY - 2, pixelX + 1, pixelY + 3, color)
            }
            StatPlotMark.DOT ->
                guiGraphics.fill(pixelX - 1, pixelY - 1, pixelX + 2, pixelY + 2, color)
            StatPlotMark.SMALL_DOT ->
                guiGraphics.fill(pixelX, pixelY, pixelX + 1, pixelY + 1, color)
        }
    }

    private fun graphXToPixel(value: Double, left: Int, right: Int, graphWindow: GraphWindow): Int =
        (left + (value - graphWindow.xMin) / (graphWindow.xMax - graphWindow.xMin) * (right - left))
            .roundToInt()

    private fun graphYToPixel(value: Double, top: Int, bottom: Int, graphWindow: GraphWindow): Int =
        (bottom - (value - graphWindow.yMin) / (graphWindow.yMax - graphWindow.yMin) * (bottom - top))
            .roundToInt()

    private fun forEachTick(
        minimum: Double,
        maximum: Double,
        spacing: Double,
        action: (Double) -> Unit
    ) {
        val firstTickValue = ceil(minimum / spacing)
        val lastTickValue = floor(maximum / spacing)
        val tickCount = lastTickValue - firstTickValue
        if (!firstTickValue.isFinite() || !lastTickValue.isFinite() ||
            tickCount !in 0.0..1_000.0
        ) return
        for (multiple in firstTickValue.toLong()..lastTickValue.toLong()) {
            action(multiple * spacing)
        }
    }

    private fun tickValues(minimum: Double, maximum: Double, spacing: Double): List<Double> =
        buildList {
            forEachTick(minimum, maximum, spacing, ::add)
        }

    private data class GraphSample(val pixelX: Int, val x: Double, val y: Double)

    companion object {
        private const val DISPLAY_LINE_HEIGHT = 7
        /** Keeps two results in one row apart. */
        private const val HALF_ROW_MARGIN = 4
        /** Lighter than the rows of text around it. */
        private const val PLOT_COLOR = 0xFFD8E0CE.toInt()
        private const val DISPLAY_TEXT_COLOR = 0xFF1D2A21.toInt()
        private const val GRAPH_AXIS_COLOR = 0xFF3B4838.toInt()
        private const val GRAPH_GRID_COLOR = 0xFF9DA994.toInt()
        private const val MAX_GRID_POINTS = 5_000L
    }
}

/** Graph-screen text primitive: the compact LCD face in the active typography. */
object CalculatorTextRenderer {
    fun draw(
        guiGraphics: GuiGraphics,
        text: String,
        x: Int,
        y: Int,
        color: Int = 0xFF1D2A21.toInt(),
        typography: CalculatorTypography = CalculatorTypography.PIXEL
    ) {
        LcdText.draw(guiGraphics, text, x, y, color, LcdFace.SMALL, typography)
    }
}
