package com.yourcollege.graphgenerator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.min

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
        val bitmap = renderCurvesBitmap(
            targetPoints = targetPoints,
            userPoints = userPoints,
            xMin = xMin,
            xMax = xMax,
            score = score
        )

        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                callback.onLayoutFinished(
                    PrintDocumentInfo.Builder("game_report.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .build(),
                    true
                )
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                val pdfDocument = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)

                paint.textSize = 26f
                paint.isFakeBoldText = true
                canvas.drawText(
                    "Scientific Graphing Game Report",
                    50f, 60f, paint
                )

                paint.textSize = 16f
                paint.isFakeBoldText = false
                canvas.drawText("Level: $level", 50f, 90f, paint)
                canvas.drawText("Target Equation: y = $targetEquation", 50f, 110f, paint)
                canvas.drawText("Your Equation:  y = $userEquation", 50f, 130f, paint)

                val scoreColor = computeScoreColor(score)
                paint.color = scoreColor
                paint.textSize = 22f
                paint.isFakeBoldText = true
                canvas.drawText("Score: $score / 100", 50f, 165f, paint)
                paint.isFakeBoldText = false

                canvas.drawBitmap(bitmap, 50f, 200f, paint)

                pdfDocument.finishPage(page)
                try {
                    pdfDocument.writeTo(FileOutputStream(destination?.fileDescriptor))
                } catch (e: IOException) {
                    callback?.onWriteFailed(e.toString())
                    return
                } finally {
                    pdfDocument.close()
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            }
        }
        printManager.print("Graph Game Report", adapter, null)
    }

    private fun renderCurvesBitmap(
        targetPoints: List<DataPoint>,
        userPoints: List<DataPoint>,
        xMin: Double,
        xMax: Double,
        score: Int
    ): Bitmap {
        val width = 500
        val height = 320
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val pad = 36f
        val plotW = width - 2 * pad
        val plotH = height - 2 * pad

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
        val xRange = if (xMax - xMin < 1e-9) 1.0 else (xMax - xMin)

        fun xToPx(x: Double) = pad + ((x - xMin) / xRange).toFloat() * plotW
        fun yToPx(y: Float) = pad + ((yMax + yPad) - y) / (ySpan + 2 * yPad) * plotH

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.LTGRAY
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        for (i in 0..6) {
            val x = pad + (plotW / 6) * i
            canvas.drawLine(x, pad, x, pad + plotH, gridPaint)
            val y = pad + (plotH / 6) * i
            canvas.drawLine(pad, y, pad + plotW, y, gridPaint)
        }

        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawLine(pad, yToPx(0f), pad + plotW, yToPx(0f), axisPaint)
        canvas.drawLine(xToPx(xMin), pad, xToPx(xMin), pad + plotH, axisPaint)

        // Target curve: dashed grey
        if (finiteTarget.isNotEmpty()) {
            val path = buildSmoothPath(finiteTarget, ::xToPx, ::yToPx)
            val ghostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(180, 130, 130, 130)
                style = Paint.Style.STROKE
                strokeWidth = 5f
                pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
            }
            canvas.drawPath(path, ghostPaint)
        }

        // User curve: colored by score
        if (finiteUser.isNotEmpty()) {
            val path = buildSmoothPath(finiteUser, ::xToPx, ::yToPx)
            val userPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = computeScoreColor(score)
                style = Paint.Style.STROKE
                strokeWidth = 6f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawPath(path, userPaint)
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
        if (points.size == 1) {
            path.moveTo(xToPx(points[0].x), yToPx(points[0].y.toFloat()))
            return path
        }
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

    private val RED = Color.parseColor("#FF5252")
    private val GREEN = Color.parseColor("#4CAF50")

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
