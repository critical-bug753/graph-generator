package com.yourcollege.graphgenerator

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

/**
 * Pure-Kotlin analytics, curve fitting, and CSV serialization helpers for Engineering Multi-Plot.
 */
object EngineeringAnalytics {

    enum class CurveFitType(val label: String, val shortLabel: String) {
        LINEAR("Linear", "Linear"),
        QUADRATIC("Quadratic", "Quad"),
        EXPONENTIAL("Exponential", "Exp"),
        POWER("Power", "Power")
    }

    enum class FitMode(val label: String) {
        AUTO("Auto"),
        LINEAR("Linear"),
        QUADRATIC("Quad"),
        EXPONENTIAL("Exp"),
        POWER("Power")
    }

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

    data class CurveFit(
        val type: CurveFitType,
        val equation: String,
        val rSquared: Double,
        val coefficients: DoubleArray
    ) {
        fun predict(x: Double): Double = when (type) {
            CurveFitType.LINEAR -> coefficients[0] * x + coefficients[1]
            CurveFitType.QUADRATIC -> coefficients[0] * x * x + coefficients[1] * x + coefficients[2]
            CurveFitType.EXPONENTIAL -> coefficients[0] * exp(coefficients[1] * x)
            CurveFitType.POWER -> if (x <= 0.0) Double.NaN else coefficients[0] * x.pow(coefficients[1])
        }

        fun formatEquation(): String = "$equation  (R² = %.4f)".format(rSquared)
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

    /** Fits the specified regression model to `(x, y)` pairs. Returns `null` if insufficient or invalid data. */
    fun fit(points: List<Pair<Double, Double>>, type: CurveFitType): CurveFit? {
        val valid = points.filter { it.first.isFinite() && it.second.isFinite() }
        return when (type) {
            CurveFitType.LINEAR -> {
                val lin = linearRegression(valid) ?: return null
                val sign = if (lin.intercept >= 0) "+" else "-"
                val eq = "y = %.4fx %s %.4f".format(lin.slope, sign, abs(lin.intercept))
                CurveFit(CurveFitType.LINEAR, eq, lin.rSquared, doubleArrayOf(lin.slope, lin.intercept))
            }
            CurveFitType.QUADRATIC -> quadraticFit(valid)
            CurveFitType.EXPONENTIAL -> exponentialFit(valid)
            CurveFitType.POWER -> powerFit(valid)
        }
    }

    /** Fits the requested [FitMode], or selects the highest R² model when [FitMode.AUTO] is chosen. */
    fun fitMode(points: List<Pair<Double, Double>>, mode: FitMode): CurveFit? = when (mode) {
        FitMode.AUTO -> bestFit(points)
        FitMode.LINEAR -> fit(points, CurveFitType.LINEAR)
        FitMode.QUADRATIC -> fit(points, CurveFitType.QUADRATIC)
        FitMode.EXPONENTIAL -> fit(points, CurveFitType.EXPONENTIAL)
        FitMode.POWER -> fit(points, CurveFitType.POWER)
    }

    /** Evaluates all applicable regression models and returns the one with the highest R². */
    fun bestFit(points: List<Pair<Double, Double>>): CurveFit? {
        val candidates = CurveFitType.entries.mapNotNull { fit(points, it) }
        if (candidates.isEmpty()) return null
        // Prefer simpler model on near-ties (within 1e-4 R²)
        val maxR2 = candidates.maxOf { it.rSquared }
        return candidates
            .filter { maxR2 - it.rSquared <= 1e-4 }
            .minByOrNull { it.type.ordinal }
    }

    private fun quadraticFit(valid: List<Pair<Double, Double>>): CurveFit? {
        if (valid.size < 3) return null
        var s0 = 0.0; var s1 = 0.0; var s2 = 0.0; var s3 = 0.0; var s4 = 0.0
        var t0 = 0.0; var t1 = 0.0; var t2 = 0.0
        for ((x, y) in valid) {
            val x2 = x * x
            s0 += 1.0
            s1 += x
            s2 += x2
            s3 += x2 * x
            s4 += x2 * x2
            t0 += y
            t1 += x * y
            t2 += x2 * y
        }
        val mat = arrayOf(
            doubleArrayOf(s4, s3, s2, t2),
            doubleArrayOf(s3, s2, s1, t1),
            doubleArrayOf(s2, s1, s0, t0)
        )
        val coeffs = solveGaussian3x3(mat) ?: return null
        val (a, b, c) = coeffs
        if (!a.isFinite() || !b.isFinite() || !c.isFinite()) return null
        val r2 = computeRSquared(valid) { x -> a * x * x + b * x + c }
        val signB = if (b >= 0) "+" else "-"
        val signC = if (c >= 0) "+" else "-"
        val eq = "y = %.4fx² %s %.4fx %s %.4f".format(a, signB, abs(b), signC, abs(c))
        return CurveFit(CurveFitType.QUADRATIC, eq, r2, doubleArrayOf(a, b, c))
    }

    private fun exponentialFit(valid: List<Pair<Double, Double>>): CurveFit? {
        val pos = valid.filter { it.second > 0.0 }
        if (pos.size < 2) return null
        val logPts = pos.map { it.first to ln(it.second) }
        val lin = linearRegression(logPts) ?: return null
        val a = exp(lin.intercept)
        val b = lin.slope
        if (!a.isFinite() || !b.isFinite()) return null
        // Compute R² in original Y space so comparisons with linear/quadratic are fair
        val r2 = computeRSquared(pos) { x -> a * exp(b * x) }
        val eq = "y = %.4f·e^(%.4fx)".format(a, b)
        return CurveFit(CurveFitType.EXPONENTIAL, eq, r2, doubleArrayOf(a, b))
    }

    private fun powerFit(valid: List<Pair<Double, Double>>): CurveFit? {
        val pos = valid.filter { it.first > 0.0 && it.second > 0.0 }
        if (pos.size < 2) return null
        val logPts = pos.map { ln(it.first) to ln(it.second) }
        val lin = linearRegression(logPts) ?: return null
        val a = exp(lin.intercept)
        val b = lin.slope
        if (!a.isFinite() || !b.isFinite()) return null
        val r2 = computeRSquared(pos) { x -> a * x.pow(b) }
        val eq = "y = %.4f·x^(%.4f)".format(a, b)
        return CurveFit(CurveFitType.POWER, eq, r2, doubleArrayOf(a, b))
    }

    private fun computeRSquared(points: List<Pair<Double, Double>>, predict: (Double) -> Double): Double {
        val meanY = points.sumOf { it.second } / points.size
        var sst = 0.0
        var sse = 0.0
        for ((x, y) in points) {
            val dy = y - meanY
            val pred = predict(x)
            if (!pred.isFinite()) return 0.0
            val err = y - pred
            sst += dy * dy
            sse += err * err
        }
        return if (sst < 1e-12) 1.0 else (1.0 - sse / sst).coerceIn(0.0, 1.0)
    }

    private fun solveGaussian3x3(m: Array<DoubleArray>): DoubleArray? {
        val a = Array(3) { r -> m[r].copyOf() }
        for (col in 0..2) {
            var pivot = col
            for (r in col + 1..2) {
                if (abs(a[r][col]) > abs(a[pivot][col])) pivot = r
            }
            if (abs(a[pivot][col]) < 1e-12) return null
            if (pivot != col) {
                val tmp = a[col]; a[col] = a[pivot]; a[pivot] = tmp
            }
            for (r in col + 1..2) {
                val factor = a[r][col] / a[col][col]
                for (c in col..3) a[r][c] -= factor * a[col][c]
            }
        }
        val x = DoubleArray(3)
        for (r in 2 downTo 0) {
            var sum = a[r][3]
            for (c in r + 1..2) sum -= a[r][c] * x[c]
            x[r] = sum / a[r][r]
        }
        return x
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
