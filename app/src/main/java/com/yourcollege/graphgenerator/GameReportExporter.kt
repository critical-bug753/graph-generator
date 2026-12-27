package com.yourcollege.graphgenerator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Generates a print-friendly A4 Graph Match PDF report and shares it directly
 * via FileProvider + ACTION_SEND (matching PdfReportExporter).
 */
object GameReportExporter {

    fun exportGamePdf(
        context: Context,
        targetEquation: String,
        userEquation: String,
        score: Int,
        level: Int,
        targetPoints: List<DataPoint>,
        userPoints: List<DataPoint>,
        xMin: Double,
        xMax: Double
    ) {
        val pageW = 595
        val pageH = 842
        val margin = 36f
        val dateStr = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date())
        val scoreColor = computeScoreColor(score)

        val pdf = PdfDocument()
        try {
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            val c = page.canvas
            c.drawColor(Color.WHITE)

            // Accent top bar
            val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E40AF") }
            c.drawRect(0f, 0f, pageW.toFloat(), 6f, bar)

            val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 10f
                typeface = Typeface.SANS_SERIF
            }
            c.drawText("Graph Match Report", margin, 46f, titleP)
            c.drawText("Level $level  ·  $dateStr", margin, 64f, subP)

            val rule = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }
            c.drawLine(margin, 76f, pageW - margin, 76f, rule)

            // Equation & Score Card
            val cardRect = RectF(margin, 94f, pageW - margin, 190f)
            c.drawRoundRect(cardRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") })
            c.drawRoundRect(cardRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 1f
            })

            val monoP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 11.5f
                typeface = Typeface.MONOSPACE
            }
            c.drawText("Target : y = $targetEquation", margin + 16f, 128f, monoP)
            c.drawText("Yours  : y = ${userEquation.ifBlank { "(empty)" }}", margin + 16f, 152f, monoP)
            monoP.color = Color.parseColor("#475569")
            monoP.textSize = 9.5f
            c.drawText("Domain : [%.2f, %.2f]".format(xMin, xMax), margin + 16f, 174f, monoP)

            val scoreP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = scoreColor
                textSize = 30f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            c.drawText("$score%", pageW - margin - 18f, 148f, scoreP)
            subP.textAlign = Paint.Align.RIGHT
            c.drawText("ACCURACY", pageW - margin - 18f, 168f, subP)
            subP.textAlign = Paint.Align.LEFT

            // Crisp vector plot bitmap
            val bmp = renderCurvesBitmap(targetPoints, userPoints, xMin, xMax, scoreColor)
            val plotRect = RectF(margin, 212f, pageW - margin, 560f)
            c.drawBitmap(bmp, null, plotRect, Paint(Paint.FILTER_BITMAP_FLAG))
            c.drawRoundRect(plotRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 1f
            })

            // Legend
            val legP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 10f
                typeface = Typeface.SANS_SERIF
            }
            val dashLeg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6D28D9")
                strokeWidth = 2f
                pathEffect = DashPathEffect(floatArrayOf(5f, 3f), 0f)
            }
            c.drawLine(margin, 584f, margin + 22f, 584f, dashLeg)
            c.drawText("Target curve", margin + 28f, 588f, legP)
            val userLeg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = scoreColor; strokeWidth = 2.5f }
            c.drawLine(margin + 120f, 584f, margin + 142f, 584f, userLeg)
            c.drawText("Your curve", margin + 148f, 588f, legP)

            // Footer
            val footP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 8.5f
                typeface = Typeface.SANS_SERIF
            }
            c.drawText("Grapher · by Critical Bug", margin, pageH - 18f, footP)
            footP.textAlign = Paint.Align.RIGHT
            c.drawText("Page 1 of 1", pageW - margin, pageH - 18f, footP)

            pdf.finishPage(page)

            PdfReportExporter.sharePdfDocument(
                context = context,
                pdf = pdf,
                fileName = "graph_match_lvl${level}_${System.currentTimeMillis()}.pdf",
                subject = "Graph Match Level $level Report ($score%)"
            )
        } finally {
            pdf.close()
        }
    }

    private fun renderCurvesBitmap(
        targetPoints: List<DataPoint>,
        userPoints: List<DataPoint>,
        xMin: Double,
        xMax: Double,
        userColor: Int
    ): Bitmap {
        val width = 1040
        val height = 680
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#F8FAFF"))

        val padL = 78f
        val padR = 36f
        val padT = 36f
        val padB = 64f
        val plotW = width - padL - padR
        val plotH = height - padT - padB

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
        val ySpan = (rawMax - rawMin).toFloat().let { if (it < 1e-6f) 1f else it }
        val yPad = ySpan * 0.10f
        val yTop = rawMax.toFloat() + yPad
        val yTotal = ySpan + 2 * yPad
        val xRange = (xMax - xMin).let { if (it < 1e-9) 1.0 else it }

        fun xToPx(x: Double) = padL + ((x - xMin) / xRange).toFloat() * plotW
        fun yToPx(y: Float) = padT + (yTop - y) / yTotal * plotH

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.4f
            pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
        }
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 22f
            typeface = Typeface.MONOSPACE
        }
        val steps = 4
        for (i in 0..steps) {
            val x = padL + plotW * i / steps
            val y = padT + plotH * i / steps
            canvas.drawLine(x, padT, x, padT + plotH, gridPaint)
            canvas.drawLine(padL, y, padL + plotW, y, gridPaint)
            tickPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("%.2f".format(yTop - yTotal * i / steps), padL - 12f, y + 8f, tickPaint)
            tickPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("%.2f".format(xMin + xRange * i / steps), x, padT + plotH + 34f, tickPaint)
        }

        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            strokeWidth = 2.4f
        }
        canvas.drawLine(padL, yToPx(0f).coerceIn(padT, padT + plotH), padL + plotW, yToPx(0f).coerceIn(padT, padT + plotH), axisPaint)
        canvas.drawLine(xToPx(0.0).coerceIn(padL, padL + plotW), padT, xToPx(0.0).coerceIn(padL, padL + plotW), padT + plotH, axisPaint)

        if (finiteTarget.isNotEmpty() && finiteUser.isNotEmpty()) {
            val band = Path()
            finiteTarget.forEachIndexed { i, p ->
                val px = xToPx(p.x); val py = yToPx(p.y.toFloat())
                if (i == 0) band.moveTo(px, py) else band.lineTo(px, py)
            }
            for (i in finiteUser.size - 1 downTo 0) {
                band.lineTo(xToPx(finiteUser[i].x), yToPx(finiteUser[i].y.toFloat()))
            }
            band.close()
            canvas.drawPath(band, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(36, 109, 40, 217); style = Paint.Style.FILL
            })
        }

        if (finiteTarget.isNotEmpty()) {
            val path = buildSmoothPath(finiteTarget, ::xToPx, ::yToPx)
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6D28D9")
                style = Paint.Style.STROKE
                strokeWidth = 5f
                pathEffect = DashPathEffect(floatArrayOf(16f, 12f), 0f)
            })
        }

        if (finiteUser.isNotEmpty()) {
            val path = buildSmoothPath(finiteUser, ::xToPx, ::yToPx)
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = userColor
                style = Paint.Style.STROKE
                strokeWidth = 6f
                strokeCap = Paint.Cap.ROUND
            })
        }

        return bmp
    }

    private fun buildSmoothPath(
        points: List<DataPoint>,
        xToPx: (Double) -> Float,
        yToPx: (Float) -> Float
    ): Path {
        val path = Path()
        if (points.isEmpty()) return path
        path.moveTo(xToPx(points[0].x), yToPx(points[0].y.toFloat()))
        for (i in 0 until points.size - 1) {
            val p0 = if (i - 1 >= 0) points[i - 1] else points[0]
            val p1 = points[i]
            val p2 = points[i + 1]
            val p3 = if (i + 2 < points.size) points[i + 2] else points.last()
            val p1x = xToPx(p1.x); val p1y = yToPx(p1.y.toFloat())
            val p2x = xToPx(p2.x); val p2y = yToPx(p2.y.toFloat())
            path.cubicTo(
                p1x + (xToPx(p2.x) - xToPx(p0.x)) / 6f, p1y + (yToPx(p2.y.toFloat()) - yToPx(p0.y.toFloat())) / 6f,
                p2x - (xToPx(p3.x) - xToPx(p1.x)) / 6f, p2y - (yToPx(p3.y.toFloat()) - yToPx(p1.y.toFloat())) / 6f,
                p2x, p2y
            )
        }
        return path
    }

    private val RED = Color.parseColor("#BE123C")
    private val GREEN = Color.parseColor("#0F766E")

    private fun computeScoreColor(score: Int): Int {
        val t = if (score >= 90) 1f else (score / 90f).coerceIn(0f, 1f)
        return Color.argb(
            255,
            (Color.red(RED) * (1 - t) + Color.red(GREEN) * t).toInt(),
            (Color.green(RED) * (1 - t) + Color.green(GREEN) * t).toInt(),
            (Color.blue(RED) * (1 - t) + Color.blue(GREEN) * t).toInt()
        )
    }
}
