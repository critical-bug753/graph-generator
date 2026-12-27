package com.yourcollege.graphgenerator

import android.graphics.Path as AndroidPath
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

@Composable
fun GameCanvas(
    targetPoints: List<DataPoint>,
    userPoints: List<DataPoint>,
    xMin: Double,
    xMax: Double,
    userColor: Color,
    drawProgress: Float,
    modifier: Modifier = Modifier
) {
    val ghostAlpha by rememberInfiniteTransition(label = "ghostPulse").animateFloat(
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        initialValue = 0.35f,
        targetValue = 0.85f,
        label = "alpha"
    )

    val plotBgColor = NocturnalGlass.surfaceContainerLowest
    val gridColor = NocturnalGlass.outlineVariant.copy(alpha = 0.4f)
    val axisColor = NocturnalGlass.outline.copy(alpha = 0.5f)
    val tickColorInt = NocturnalGlass.onSurfaceVariant.toArgb()
    val ghostColorInt = NocturnalGlass.outline.toArgb()
    val userColorInt = userColor.toArgb()

    Canvas(modifier = modifier.fillMaxSize()) {
        val finiteTarget = targetPoints.filter { it.y.isFinite() }
        val finiteUser = userPoints.filter { it.y.isFinite() }

        val rawMax = max(
            finiteTarget.maxOfOrNull { it.y } ?: 1.0,
            finiteUser.maxOfOrNull { it.y } ?: 1.0
        )
        val rawMin = min(
            finiteTarget.minOfOrNull { it.y } ?: -1.0,
            finiteUser.minOfOrNull { it.y } ?: -1.0
        )
        val yMax = rawMax.toFloat()
        val yMin = rawMin.toFloat()
        val ySpan = if (yMax - yMin < 1e-6f) 1f else (yMax - yMin)
        val yPad = ySpan * 0.08f
        val yTopVal = yMax + yPad
        val yTotalSpan = ySpan + 2 * yPad

        val padLeft = 72f
        val padRight = 32f
        val padTop = 16f
        val padBottom = 48f
        val plotW = size.width - padLeft - padRight
        val plotH = size.height - padTop - padBottom
        val xRange = if (xMax - xMin < 1e-9) 1.0 else (xMax - xMin)

        fun xToPx(x: Double) = padLeft + ((x - xMin) / xRange).toFloat() * plotW
        fun yToPx(y: Float) = padTop + (yTopVal - y) / yTotalSpan * plotH

        drawRect(
            color = plotBgColor,
            topLeft = Offset(padLeft, padTop),
            size = Size(plotW, plotH)
        )

        val gridSteps = 8
        for (i in 0..gridSteps) {
            val x = padLeft + (plotW / gridSteps) * i
            drawLine(gridColor, Offset(x, padTop), Offset(x, padTop + plotH), 1f)
            val y = padTop + (plotH / gridSteps) * i
            drawLine(gridColor, Offset(padLeft, y), Offset(padLeft + plotW, y), 1f)
        }
        drawLine(
            axisColor,
            Offset(padLeft, yToPx(0f).coerceIn(padTop, padTop + plotH)),
            Offset(padLeft + plotW, yToPx(0f).coerceIn(padTop, padTop + plotH)),
            1.5f
        )
        drawLine(
            axisColor,
            Offset(xToPx(xMin), padTop),
            Offset(xToPx(xMin), padTop + plotH),
            1.5f
        )

        val nativeCanvas = drawContext.canvas.nativeCanvas
        val tickPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 24f
            color = tickColorInt
        }

        if (finiteTarget.isNotEmpty()) {
            val pts = finiteTarget.map { Offset(xToPx(it.x), yToPx(it.y.toFloat())) }
            val path = smoothPath(pts)
            val ghostPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                color = ghostColorInt
                alpha = (ghostAlpha * 255).toInt().coerceIn(0, 255)
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 4f
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(12f, 10f), 0f)
            }
            nativeCanvas.drawPath(path, ghostPaint)
            val mid = pts[pts.size / 2]
            val labelPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                textSize = 28f
                color = ghostColorInt
                alpha = (ghostAlpha * 255).toInt().coerceIn(0, 255)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            nativeCanvas.drawText("target curve", mid.x + 8f, mid.y - 8f, labelPaint)
        }

        if (finiteUser.isNotEmpty()) {
            val pts = finiteUser.map { Offset(xToPx(it.x), yToPx(it.y.toFloat())) }
            val path = smoothPath(pts)
            val length = max(approximatePathLength(pts), 1f)
            val phase = length * (1f - drawProgress)
            val userPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                color = userColorInt
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 6f
                strokeCap = android.graphics.Paint.Cap.ROUND
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(length, length), phase)
            }
            nativeCanvas.drawPath(path, userPaint)
            val mid = pts.getOrElse(pts.size / 2) { pts.last() }
            val labelPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                textSize = 26f
                color = userColorInt
            }
            nativeCanvas.drawText("yours", mid.x + 8f, mid.y - 8f, labelPaint)
        }

        // X-axis tick labels (align edges so first/last labels never clip)
        for (i in 0..gridSteps step 2) {
            val xv = xMin + xRange * i / gridSteps
            tickPaint.textAlign = when (i) {
                0 -> android.graphics.Paint.Align.LEFT
                gridSteps -> android.graphics.Paint.Align.RIGHT
                else -> android.graphics.Paint.Align.CENTER
            }
            nativeCanvas.drawText(
                formatTick(xv),
                padLeft + (plotW / gridSteps) * i,
                padTop + plotH + 32f,
                tickPaint
            )
        }
        // Y-axis tick labels
        tickPaint.textAlign = android.graphics.Paint.Align.RIGHT
        for (i in 0..gridSteps step 2) {
            val yv = (yTopVal - yTotalSpan * i / gridSteps).toDouble()
            nativeCanvas.drawText(
                formatTick(yv),
                padLeft - 8f,
                padTop + (plotH / gridSteps) * i + 8f,
                tickPaint
            )
        }
    }
}

private fun smoothPath(points: List<Offset>): AndroidPath {
    val path = AndroidPath()
    if (points.isEmpty()) return path
    if (points.size == 1) {
        path.moveTo(points[0].x, points[0].y)
        return path
    }
    path.moveTo(points[0].x, points[0].y)
    for (i in 0 until points.size - 1) {
        val p0 = if (i - 1 >= 0) points[i - 1] else points[0]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = if (i + 2 < points.size) points[i + 2] else points.last()
        path.cubicTo(
            p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
            p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
            p2.x, p2.y
        )
    }
    return path
}

private fun approximatePathLength(points: List<Offset>): Float {
    var len = 0f
    for (i in 1 until points.size) {
        val dx = points[i].x - points[i - 1].x
        val dy = points[i].y - points[i - 1].y
        len += sqrt(dx * dx + dy * dy)
    }
    return len
}

private fun formatTick(v: Double): String {
    val a = if (v < 0) -v else v
    return when {
        a >= 1000 -> "%.0f".format(v)
        a >= 10 -> "%.1f".format(v)
        else -> "%.2f".format(v)
    }
}
