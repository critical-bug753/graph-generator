package com.yourcollege.graphgenerator

import kotlin.math.abs

/**
 * Pure-Kotlin analytics and CSV serialization helpers for Engineering Multi-Plot.
 */
object EngineeringAnalytics {

    data class LinearFit(
        val slope: Double,
        val intercept: Double,
        val rSquared: Double
    ) {
        fun predict(x: Double): Double = slope * x + intercept

        fun formatEquation(): String {
            val sign = if (intercept >= 0) "+" else "-"
            return "y = %.4fx %s %.4f  (R² = %.4f)".format(slope, sign, abs(intercept), rSquared)
        }
    }

    /**
     * Ordinary least-squares linear fit for the given `(x, y)` pairs.
     * Returns `null` when fewer than 2 finite points exist or all `x` values are identical.
     */
    fun linearRegression(points: List<Pair<Double, Double>>): LinearFit? {
        val valid = points.filter { it.first.isFinite() && it.second.isFinite() }
        if (valid.size < 2) return null

        val n = valid.size.toDouble()
        val sumX = valid.sumOf { it.first }
        val sumY = valid.sumOf { it.second }
        val meanX = sumX / n
        val meanY = sumY / n

        var sxx = 0.0
        var sxy = 0.0
        var sst = 0.0
        for ((x, y) in valid) {
            val dx = x - meanX
            val dy = y - meanY
            sxx += dx * dx
            sxy += dx * dy
            sst += dy * dy
        }
        if (abs(sxx) < 1e-12) return null

        val slope = sxy / sxx
        val intercept = meanY - slope * meanX

        var sse = 0.0
        for ((x, y) in valid) {
            val err = y - (slope * x + intercept)
            sse += err * err
        }
        val rSquared = if (sst < 1e-12) 1.0 else (1.0 - sse / sst).coerceIn(0.0, 1.0)
        return LinearFit(slope = slope, intercept = intercept, rSquared = rSquared)
    }

    /** Exports headers and data points to RFC-4180 style CSV text. */
    fun toCsv(
        xAxisTitle: String,
        seriesLabels: List<String>,
        dataPoints: List<EngineeringDataPoint>
    ): String {
        val sb = StringBuilder()
        val header = listOf(xAxisTitle) + seriesLabels
        sb.appendLine(header.joinToString(",") { escapeCsv(it) })
        for (p in dataPoints) {
            val cols = listOf("%.6g".format(p.x)) +
                List(seriesLabels.size) { i -> "%.6g".format(p.yValues.getOrElse(i) { 0.0 }) }
            sb.appendLine(cols.joinToString(","))
        }
        return sb.toString()
    }

    data class ParsedCsv(
        val xAxisTitle: String,
        val seriesLabels: List<String>,
        val dataPoints: List<EngineeringDataPoint>
    )

    /** Parses a CSV string into headers + numeric rows (capped at 5 Y-series). */
    fun parseCsv(csv: String): ParsedCsv? {
        val lines = csv.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.isEmpty()) return null

        val firstCols = splitCsvLine(lines.first())
        val firstIsHeader = firstCols.any { it.toDoubleOrNull() == null }

        val xTitle: String
        val labels: List<String>
        val startIdx: Int

        if (firstIsHeader && firstCols.size >= 2) {
            xTitle = firstCols[0].ifBlank { "X Axis" }
            labels = firstCols.drop(1).take(5).mapIndexed { i, s -> s.ifBlank { "Series ${i + 1}" } }
            startIdx = 1
        } else {
            val yCount = (firstCols.size - 1).coerceIn(1, 5)
            xTitle = "X Axis"
            labels = List(yCount) { i -> "Series ${i + 1}" }
            startIdx = 0
        }

        val yCount = labels.size.coerceIn(1, 5)
        val pts = mutableListOf<EngineeringDataPoint>()
        for (i in startIdx until lines.size) {
            val cols = splitCsvLine(lines[i])
            val x = cols.getOrNull(0)?.trim()?.toDoubleOrNull() ?: continue
            val ys = List(yCount) { j -> cols.getOrNull(j + 1)?.trim()?.toDoubleOrNull() ?: 0.0 }
            pts.add(EngineeringDataPoint(x = x, yValues = ys))
        }
        if (pts.isEmpty()) return null
        pts.sortBy { it.x }
        return ParsedCsv(xTitle, labels, pts)
    }

    private fun escapeCsv(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuote) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    private fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    out.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        out.add(current.toString().trim())
        return out
    }
}
