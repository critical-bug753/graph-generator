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
import kotlin.math.min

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

    fun shareEngineeringPdf(context: Context, viewModel: EngineeringViewModel) {
        val points = viewModel.dataPoints.toList()
        if (points.isEmpty()) {
            Toast.makeText(context, "Add data points before sharing PDF", Toast.LENGTH_SHORT).show()
            return
        }

        val labels = viewModel.seriesLabels.toList()
        val seriesCount = max(1, labels.size)
        val fit = viewModel.linearFit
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

            // Accent top bar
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

            // Divider
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRID_COLOR; strokeWidth = 1f }
            c1.drawLine(margin, 76f, pageW - margin, 76f, linePaint)

            // Vector chart box
            val chartRect = RectF(margin, 94f, pageW - margin, 490f)
            drawVectorChart(c1, chartRect, points, labels, viewModel.xAxisTitle, viewModel.yAxisTitle, fit)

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
                c1.drawText("Linear Fit", lx + 21f, ly, legText)
            }

            // Summary stats card
            val cardRect = RectF(margin, 540f, pageW - margin, if (fit != null) 675f else 640f)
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
            if (fit != null) {
                monoPaint.color = FIT_COLOR
                monoPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                c1.drawText("Linear Fit  : ${fit.formatEquation()}", margin + 16f, 654f, monoPaint)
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
                // Header row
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

    private fun drawVectorChart(
        canvas: Canvas,
        box: RectF,
        points: List<EngineeringDataPoint>,
        labels: List<String>,
        xTitle: String,
        yTitle: String,
        fit: EngineeringAnalytics.LinearFit?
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
        val allYs = sorted.flatMap { it.yValues }.filter { it.isFinite() }
        val rawMinY = allYs.minOrNull() ?: 0.0
        val rawMaxY = allYs.maxOrNull() ?: 1.0
        val ySpanRaw = (rawMaxY - rawMinY).let { if (it < 1e-9) 1.0 else it }
        val minY = rawMinY - ySpanRaw * 0.08
        val maxY = rawMaxY + ySpanRaw * 0.08
        val xSpan = maxX - minX
        val ySpan = maxY - minY

        fun tx(x: Double) = plotL + ((x - minX) / xSpan).toFloat() * plotW
        fun ty(y: Double) = plotB - ((y - minY) / ySpan).toFloat() * plotH

        // Grid + ticks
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

        // Axes
        val axisP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = INK_MUTED; strokeWidth = 1.2f }
        canvas.drawLine(plotL, plotT, plotL, plotB, axisP)
        canvas.drawLine(plotL, plotB, plotR, plotB, axisP)

        // Axis titles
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

        // Linear fit trendline
        if (fit != null) {
            val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = FIT_COLOR
                strokeWidth = 2f
                style = Paint.Style.STROKE
                pathEffect = DashPathEffect(floatArrayOf(8f, 5f), 0f)
            }
            canvas.save()
            canvas.clipRect(plotL, plotT, plotR, plotB)
            canvas.drawLine(tx(minX), ty(fit.predict(minX)), tx(maxX), ty(fit.predict(maxX)), fp)
            canvas.restore()
        }

        // Series lines + markers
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
        // Keep cache tidy by writing a clean PDF file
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
