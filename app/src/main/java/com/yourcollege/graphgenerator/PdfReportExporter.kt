package com.yourcollege.graphgenerator

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/**
 * Print-friendly vector A4 PDF exporter that generates a crisp light-paper report
 * (regardless of dark/light app theme) and shares it directly via FileProvider + ACTION_SEND.
 */
object PdfReportExporter {

    private val SERIES_PALETTE = listOf(
        Color.parseColor("#1E40AF"), // deep sapphire
        Color.parseColor("#6D28D9"), // ultraviolet
        Color.parseColor("#0F766E"), // teal
        Color.parseColor("#BE123C"), // crimson
        Color.parseColor("#B45309")  // amber
    )

    private val INK_DARK = Color.parseColor("#0F172A")
    private val INK_MUTED = Color.parseColor("#475569")
    private val GRID_COLOR = Color.parseColor("#CBD5E1")
    private val PAPER_TINT = Color.parseColor("#F1F5F9")
    private val FIT_COLOR = Color.parseColor("#0F766E")
    private val THEORY_COLOR = Color.parseColor("#6D28D9")

    fun shareEngineeringPdf(context: Context, viewModel: EngineeringViewModel) {
        val points = viewModel.dataPoints.toList()
        if (points.isEmpty()) {
            Toast.makeText(context, "Add data points before sharing PDF", Toast.LENGTH_SHORT).show()
            return
        }

        val labels = viewModel.seriesLabels.toList()
        val seriesCount = max(1, labels.size)
        val fit = viewModel.activeFit
        val theoryPts = viewModel.overlayPoints
        val theoryEq = viewModel.equationOverlay.takeIf { viewModel.showEquationOverlay && it.isNotBlank() }
        val pageW = 595
        val pageH = 842
        val margin = 36f
        val contentW = pageW - 2 * margin
        val dateStr = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date())

        val rowsPerExtraPage = 32
        val totalPages = 1 + ceil(points.size.toDouble() / rowsPerExtraPage).toInt()

        val pdf = PdfDocument()
        try {
            // ── Page 1: Header + Vector Chart + Summary Stats ──
            val p1 = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            val c1 = p1.canvas
            c1.drawColor(Color.WHITE)

            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SERIES_PALETTE[0] }
            c1.drawRect(0f, 0f, pageW.toFloat(), 6f, barPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_DARK
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_MUTED
                textSize = 10f
                typeface = Typeface.SANS_SERIF
            }
            c1.drawText("Engineering Multi-Plot Report", margin, 46f, titlePaint)
            c1.drawText("${viewModel.yAxisTitle} vs ${viewModel.xAxisTitle}  ·  $dateStr", margin, 64f, subPaint)

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRID_COLOR; strokeWidth = 1f }
            c1.drawLine(margin, 76f, pageW - margin, 76f, linePaint)

            val chartRect = RectF(margin, 94f, pageW - margin, 490f)
            drawVectorChart(c1, chartRect, points, labels, viewModel.xAxisTitle, viewModel.yAxisTitle, fit, theoryPts)

            // Legend pills directly below chart
            var lx = margin
            val ly = 516f
            val legText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            labels.take(seriesCount).forEachIndexed { idx, label ->
                val col = SERIES_PALETTE[idx % SERIES_PALETTE.size]
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
                c1.drawCircle(lx + 5f, ly - 3f, 4f, dot)
                legText.color = INK_DARK
                c1.drawText(label, lx + 14f, ly, legText)
                lx += 28f + legText.measureText(label)
            }
            if (fit != null) {
                val dashP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = FIT_COLOR
                    strokeWidth = 2f
                    pathEffect = DashPathEffect(floatArrayOf(5f, 3f), 0f)
                }
                c1.drawLine(lx, ly - 3f, lx + 16f, ly - 3f, dashP)
                legText.color = FIT_COLOR
                val leg = "${fit.type.shortLabel} Fit"
                c1.drawText(leg, lx + 21f, ly, legText)
                lx += 34f + legText.measureText(leg)
            }
            if (theoryEq != null && theoryPts.size >= 2) {
                val dashP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = THEORY_COLOR
                    strokeWidth = 2f
                    pathEffect = DashPathEffect(floatArrayOf(3f, 3f), 0f)
                }
                c1.drawLine(lx, ly - 3f, lx + 16f, ly - 3f, dashP)
                legText.color = THEORY_COLOR
                c1.drawText("Theory", lx + 21f, ly, legText)
            }

            // Summary stats card
            val extraLines = (if (fit != null) 1 else 0) + (if (theoryEq != null) 1 else 0)
            val cardRect = RectF(margin, 540f, pageW - margin, 640f + extraLines * 24f)
            val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER_TINT }
            val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = GRID_COLOR
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            c1.drawRoundRect(cardRect, 10f, 10f, cardFill)
            c1.drawRoundRect(cardRect, 10f, 10f, cardBorder)

            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_DARK
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_DARK
                textSize = 10f
                typeface = Typeface.MONOSPACE
            }
            val minX = points.minOf { it.x }
            val maxX = points.maxOf { it.x }
            val allYs = points.flatMap { it.yValues }
            val minY = allYs.minOrNull() ?: 0.0
            val maxY = allYs.maxOrNull() ?: 0.0

            c1.drawText("Summary", margin + 16f, 566f, sectionPaint)
            c1.drawText("Data Points : ${points.size}", margin + 16f, 590f, monoPaint)
            c1.drawText("Series      : $seriesCount (${labels.joinToString(", ")})", margin + 16f, 608f, monoPaint)
            c1.drawText("X Range     : [%.3f, %.3f]".format(minX, maxX), margin + 16f, 626f, monoPaint)
            c1.drawText("Y Range     : [%.3f, %.3f]".format(minY, maxY), margin + 270f, 590f, monoPaint)
            var nextY = 650f
            if (fit != null) {
                monoPaint.color = FIT_COLOR
                monoPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                c1.drawText("${fit.type.label} Fit : ${fit.formatEquation()}", margin + 16f, nextY, monoPaint)
                nextY += 20f
            }
            if (theoryEq != null) {
                monoPaint.color = THEORY_COLOR
                monoPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                c1.drawText("Theory Overlay : y = $theoryEq", margin + 16f, nextY, monoPaint)
            }

            drawFooter(c1, pageW, pageH, margin, 1, totalPages)
            pdf.finishPage(p1)

            // ── Pages 2+: Clean Paginated Data Table ──
            val colCount = 1 + seriesCount
            val colW = contentW / colCount
            var idx = 0
            var pageNum = 2
            while (idx < points.size) {
                val p = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                val c = p.canvas
                c.drawColor(Color.WHITE)
                c.drawRect(0f, 0f, pageW.toFloat(), 6f, barPaint)
                c.drawText("Data Table", margin, 44f, titlePaint)
                c.drawText("${viewModel.yAxisTitle} vs ${viewModel.xAxisTitle}", margin, 60f, subPaint)

                var y = 84f
                c.drawRect(margin, y - 14f, pageW - margin, y + 8f, cardFill)
                val hdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = INK_DARK
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                c.drawText("X", margin + colW - 8f, y, hdrPaint)
                labels.forEachIndexed { sIdx, lbl ->
                    hdrPaint.color = SERIES_PALETTE[sIdx % SERIES_PALETTE.size]
                    val clipped = if (lbl.length > 14) lbl.take(13) + "…" else lbl
                    c.drawText(clipped, margin + (sIdx + 2) * colW - 8f, y, hdrPaint)
                }
                y += 22f

                val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = INK_DARK
                    textSize = 9.5f
                    typeface = Typeface.MONOSPACE
                    textAlign = Paint.Align.RIGHT
                }
                var rowsOnPage = 0
                while (idx < points.size && rowsOnPage < rowsPerExtraPage) {
                    val pt = points[idx]
                    if (rowsOnPage % 2 == 1) {
                        val zebra = Paint().apply { color = Color.parseColor("#F8FAFC") }
                        c.drawRect(margin, y - 13f, pageW - margin, y + 6f, zebra)
                    }
                    c.drawText("%.3f".format(pt.x), margin + colW - 8f, y, rowPaint)
                    for (sIdx in 0 until seriesCount) {
                        val v = pt.yValues.getOrElse(sIdx) { 0.0 }
                        c.drawText("%.3f".format(v), margin + (sIdx + 2) * colW - 8f, y, rowPaint)
                    }
                    y += 20f
                    idx++
                    rowsOnPage++
                }

                drawFooter(c, pageW, pageH, margin, pageNum, totalPages)
                pdf.finishPage(p)
                pageNum++
            }

            sharePdfDocument(
                context = context,
                pdf = pdf,
                fileName = "engineering_report_${System.currentTimeMillis()}.pdf",
                subject = "Engineering Plot Report (${viewModel.xAxisTitle} vs ${viewModel.yAxisTitle})"
            )
        } finally {
            pdf.close()
        }
    }

    /** Generates a white-paper A4 vector PDF report for the Double Integration Visualizer. */
    fun shareIntegrationPdf(context: Context, viewModel: DoubleIntegrationViewModel) {
        if (viewModel.boundaryCurves.isEmpty() || viewModel.result.isNaN()) {
            Toast.makeText(context, "Compute a valid integral before sharing PDF", Toast.LENGTH_SHORT).show()
            return
        }

        val pageW = 595
        val pageH = 842
        val margin = 36f
        val dateStr = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date())
        val orderText = if (viewModel.isVerticalStrip) "dy dx" else "dx dy"

        val pdf = PdfDocument()
        try {
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            val c = page.canvas
            c.drawColor(Color.WHITE)

            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FIT_COLOR }
            c.drawRect(0f, 0f, pageW.toFloat(), 6f, barPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_DARK
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_MUTED
                textSize = 10f
                typeface = Typeface.SANS_SERIF
            }
            c.drawText("Double Integration Report", margin, 46f, titlePaint)
            c.drawText("Order: $orderText  ·  Grid n = ${viewModel.subdivisions}  ·  $dateStr", margin, 64f, subPaint)

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRID_COLOR; strokeWidth = 1f }
            c.drawLine(margin, 76f, pageW - margin, 76f, linePaint)

            // Vector plot of shaded region
            val chartRect = RectF(margin, 96f, pageW - margin, 470f)
            drawIntegrationRegionChart(c, chartRect, viewModel)

            // Result card
            val cardRect = RectF(margin, 496f, pageW - margin, 636f)
            val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER_TINT }
            val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = GRID_COLOR
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            c.drawRoundRect(cardRect, 10f, 10f, cardFill)
            c.drawRoundRect(cardRect, 10f, 10f, cardBorder)

            val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_DARK
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val mono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_DARK
                textSize = 10.5f
                typeface = Typeface.MONOSPACE
            }
            val outerVar = if (viewModel.isVerticalStrip) "x" else "y"
            val innerVar = if (viewModel.isVerticalStrip) "y" else "x"

            c.drawText("Integral Formulation", margin + 16f, 522f, secPaint)
            c.drawText("Integrand    : f(x, y) = ${viewModel.integrand}", margin + 16f, 546f, mono)
            c.drawText("Outer ($outerVar)    : [${viewModel.outerMin}, ${viewModel.outerMax}]", margin + 16f, 566f, mono)
            c.drawText("Inner ($innerVar)    : [${viewModel.innerLower}, ${viewModel.innerUpper}]", margin + 16f, 586f, mono)

            val resPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = SERIES_PALETTE[0]
                textSize = 14f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            c.drawText("∬ f(x,y) dA ≈ %.6f  (${viewModel.method.label})".format(viewModel.result), margin + 16f, 616f, resPaint)

            // Side-by-side quadrature method comparison table
            val cmpRect = RectF(margin, 654f, pageW - margin, 774f)
            c.drawRoundRect(cmpRect, 10f, 10f, cardFill)
            c.drawRoundRect(cmpRect, 10f, 10f, cardBorder)
            c.drawText("Quadrature Method Comparison (n = ${viewModel.subdivisions})", margin + 16f, 680f, secPaint)

            var rowY = 708f
            QuadratureMethod.entries.forEach { m ->
                val valNum = viewModel.methodComparison[m]
                val isSelected = m == viewModel.method
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isSelected) FIT_COLOR else INK_DARK
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.MONOSPACE, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
                }
                val marker = if (isSelected) "● " else "  "
                c.drawText("$marker${m.label.padEnd(15)}", margin + 16f, rowY, p)
                c.drawText(
                    if (valNum != null && valNum.isFinite()) "%.8f".format(valNum) else "N/A",
                    margin + 220f,
                    rowY,
                    p
                )
                rowY += 22f
            }

            drawFooter(c, pageW, pageH, margin, 1, 1)
            pdf.finishPage(page)

            sharePdfDocument(
                context = context,
                pdf = pdf,
                fileName = "integration_report_${System.currentTimeMillis()}.pdf",
                subject = "Double Integration Report (∬ ${viewModel.integrand} $orderText)"
            )
        } finally {
            pdf.close()
        }
    }

    private fun drawIntegrationRegionChart(
        canvas: Canvas,
        box: RectF,
        viewModel: DoubleIntegrationViewModel
    ) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFF") }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GRID_COLOR
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(box, 10f, 10f, bg)
        canvas.drawRoundRect(box, 10f, 10f, border)

        val padL = 56f; val padR = 24f; val padT = 22f; val padB = 40f
        val plotL = box.left + padL; val plotR = box.right - padR
        val plotT = box.top + padT; val plotB = box.bottom - padB
        val plotW = plotR - plotL; val plotH = plotB - plotT

        val b = viewModel.plotBounds
        val xSpan = (b.xMax - b.xMin).coerceAtLeast(1e-4f)
        val ySpan = (b.yMax - b.yMin).coerceAtLeast(1e-4f)
        fun tx(x: Float) = plotL + (x - b.xMin) / xSpan * plotW
        fun ty(y: Float) = plotB - (y - b.yMin) / ySpan * plotH

        val gridP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GRID_COLOR
            strokeWidth = 0.7f
            pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
        }
        val tickP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_MUTED
            textSize = 8.5f
            typeface = Typeface.MONOSPACE
        }
        for (i in 0..4) {
            val gx = plotL + plotW * i / 4
            val gy = plotT + plotH * i / 4
            canvas.drawLine(gx, plotT, gx, plotB, gridP)
            canvas.drawLine(plotL, gy, plotR, gy, gridP)
            tickP.textAlign = Paint.Align.RIGHT
            canvas.drawText("%.2f".format(b.yMax - ySpan * i / 4), plotL - 6f, gy + 3f, tickP)
            tickP.textAlign = Paint.Align.CENTER
            canvas.drawText("%.2f".format(b.xMin + xSpan * i / 4), gx, plotB + 15f, tickP)
        }

        val axisP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK_MUTED; strokeWidth = 1.2f }
        val zeroX = tx(0f).coerceIn(plotL, plotR)
        val zeroY = ty(0f).coerceIn(plotT, plotB)
        canvas.drawLine(zeroX, plotT, zeroX, plotB, axisP)
        canvas.drawLine(plotL, zeroY, plotR, zeroY, axisP)

        val lower = viewModel.boundaryCurves.find { it.id == "lower" }
        val upper = viewModel.boundaryCurves.find { it.id == "upper" }
        val left = viewModel.boundaryCurves.find { it.id == "left" }
        val right = viewModel.boundaryCurves.find { it.id == "right" }

        if (lower != null && upper != null && lower.points.isNotEmpty()) {
            val path = android.graphics.Path()
            lower.points.forEachIndexed { i, p ->
                if (i == 0) path.moveTo(tx(p.x), ty(p.y)) else path.lineTo(tx(p.x), ty(p.y))
            }
            for (i in upper.points.size - 1 downTo 0) {
                val p = upper.points[i]
                path.lineTo(tx(p.x), ty(p.y))
            }
            path.close()
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#330F766E")
                style = Paint.Style.FILL
            })
        }

        val boundP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = THEORY_COLOR
            strokeWidth = 1.6f
            pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
        }
        listOfNotNull(left, right).forEach { curve ->
            val p0 = curve.points.firstOrNull() ?: return@forEach
            val p1 = curve.points.lastOrNull() ?: return@forEach
            canvas.drawLine(tx(p0.x), ty(p0.y), tx(p1.x), ty(p1.y), boundP)
        }

        listOf(lower to INK_MUTED, upper to SERIES_PALETTE[0]).forEach { (curve, col) ->
            if (curve == null || curve.points.isEmpty()) return@forEach
            val path = android.graphics.Path()
            curve.points.forEachIndexed { i, p ->
                if (i == 0) path.moveTo(tx(p.x), ty(p.y)) else path.lineTo(tx(p.x), ty(p.y))
            }
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = col
                strokeWidth = 2.4f
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            })
        }
    }

    private fun drawVectorChart(
        canvas: Canvas,
        box: RectF,
        points: List<EngineeringDataPoint>,
        labels: List<String>,
        xTitle: String,
        yTitle: String,
        fit: EngineeringAnalytics.CurveFit?,
        theoryPts: List<DataPoint>
    ) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFF") }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GRID_COLOR
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(box, 10f, 10f, bg)
        canvas.drawRoundRect(box, 10f, 10f, border)

        val padL = 56f
        val padR = 20f
        val padT = 22f
        val padB = 42f
        val plotL = box.left + padL
        val plotR = box.right - padR
        val plotT = box.top + padT
        val plotB = box.bottom - padB
        val plotW = plotR - plotL
        val plotH = plotB - plotT

        val sorted = points.sortedBy { it.x }
        val minX = sorted.first().x
        val maxX = sorted.last().x.let { if (it - minX < 1e-9) minX + 1.0 else it }
        val allYs = sorted.flatMap { it.yValues }.filter { it.isFinite() } +
            theoryPts.map { it.y }.filter { it.isFinite() }
        val rawMinY = allYs.minOrNull() ?: 0.0
        val rawMaxY = allYs.maxOrNull() ?: 1.0
        val ySpanRaw = (rawMaxY - rawMinY).let { if (it < 1e-9) 1.0 else it }
        val minY = rawMinY - ySpanRaw * 0.08
        val maxY = rawMaxY + ySpanRaw * 0.08
        val xSpan = maxX - minX
        val ySpan = maxY - minY

        fun tx(x: Double) = plotL + ((x - minX) / xSpan).toFloat() * plotW
        fun ty(y: Double) = plotB - ((y - minY) / ySpan).toFloat() * plotH

        val gridP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GRID_COLOR
            strokeWidth = 0.7f
            pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
        }
        val tickP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_MUTED
            textSize = 8.5f
            typeface = Typeface.MONOSPACE
        }
        val steps = 4
        for (i in 0..steps) {
            val gx = plotL + plotW * i / steps
            val gy = plotT + plotH * i / steps
            canvas.drawLine(gx, plotT, gx, plotB, gridP)
            canvas.drawLine(plotL, gy, plotR, gy, gridP)
            tickP.textAlign = Paint.Align.RIGHT
            canvas.drawText("%.2f".format(maxY - ySpan * i / steps), plotL - 6f, gy + 3f, tickP)
            tickP.textAlign = Paint.Align.CENTER
            canvas.drawText("%.2f".format(minX + xSpan * i / steps), gx, plotB + 14f, tickP)
        }

        val axisP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK_MUTED; strokeWidth = 1.2f }
        canvas.drawLine(plotL, plotT, plotL, plotB, axisP)
        canvas.drawLine(plotL, plotB, plotR, plotB, axisP)

        val labelP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_DARK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(xTitle, (plotL + plotR) / 2f, box.bottom - 10f, labelP)
        canvas.save()
        canvas.rotate(-90f, box.left + 15f, (plotT + plotB) / 2f)
        canvas.drawText(yTitle, box.left + 15f, (plotT + plotB) / 2f, labelP)
        canvas.restore()

        canvas.save()
        canvas.clipRect(plotL, plotT, plotR, plotB)

        if (fit != null) {
            val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = FIT_COLOR
                strokeWidth = 2f
                style = Paint.Style.STROKE
                pathEffect = DashPathEffect(floatArrayOf(8f, 5f), 0f)
            }
            val fitPath = android.graphics.Path()
            var started = false
            val segs = if (fit.type == EngineeringAnalytics.CurveFitType.LINEAR) 1 else 64
            for (i in 0..segs) {
                val x = minX + xSpan * i / segs
                val y = fit.predict(x)
                if (y.isFinite()) {
                    if (!started) {
                        fitPath.moveTo(tx(x), ty(y))
                        started = true
                    } else {
                        fitPath.lineTo(tx(x), ty(y))
                    }
                }
            }
            if (started) canvas.drawPath(fitPath, fp)
        }

        if (theoryPts.size >= 2) {
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = THEORY_COLOR
                strokeWidth = 1.9f
                style = Paint.Style.STROKE
                pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
            }
            val tPath = android.graphics.Path()
            theoryPts.forEachIndexed { i, p ->
                if (i == 0) tPath.moveTo(tx(p.x), ty(p.y)) else tPath.lineTo(tx(p.x), ty(p.y))
            }
            canvas.drawPath(tPath, tp)
        }

        canvas.restore()

        val sCount = max(1, labels.size)
        for (sIdx in 0 until sCount) {
            val col = SERIES_PALETTE[sIdx % SERIES_PALETTE.size]
            val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = col
                strokeWidth = 2.2f
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
            val path = android.graphics.Path()
            sorted.forEachIndexed { i, pt ->
                val px = tx(pt.x)
                val py = ty(pt.yValues.getOrElse(sIdx) { 0.0 })
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            canvas.drawPath(path, lineP)
            sorted.forEach { pt ->
                canvas.drawCircle(tx(pt.x), ty(pt.yValues.getOrElse(sIdx) { 0.0 }), 3f, dotP)
            }
        }
    }

    private fun drawFooter(canvas: Canvas, pageW: Int, pageH: Int, margin: Float, page: Int, total: Int) {
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK_MUTED
            textSize = 8.5f
            typeface = Typeface.SANS_SERIF
        }
        canvas.drawText("Grapher · by Critical Bug", margin, pageH - 18f, fp)
        fp.textAlign = Paint.Align.RIGHT
        canvas.drawText("Page $page of $total", pageW - margin, pageH - 18f, fp)
    }

    fun sharePdfDocument(context: Context, pdf: PdfDocument, fileName: String, subject: String) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { pdf.writeTo(it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF Report"))
    }
}
