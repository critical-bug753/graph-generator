package com.yourcollege.graphgenerator

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

/**
 * Pure-Kotlin analytics, curve fitting, residuals, and CSV serialization helpers
 * for Engineering Multi-Plot.
 */
object EngineeringAnalytics {

    enum class CurveFitType(val label: String, val shortLabel: String) {
        LINEAR("Linear", "Linear"),
        QUADRATIC("Quadratic", "Quad"),
        POLYNOMIAL("Polynomial", "Poly"),
        EXPONENTIAL("Exponential", "Exp"),
        POWER("Power", "Power")
    }

    enum class FitMode(val label: String) {
        AUTO("Auto"),
        LINEAR("Linear"),
        QUADRATIC("Quad"),
        POLY("Poly"),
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
        val coefficients: DoubleArray,
        val degree: Int = 1
    ) {
        fun predict(x: Double): Double = when (type) {
            CurveFitType.LINEAR -> coefficients[0] * x + coefficients[1]
            CurveFitType.QUADRATIC -> coefficients[0] * x * x + coefficients[1] * x + coefficients[2]
            CurveFitType.POLYNOMIAL -> {
                var acc = 0.0
                for (c in coefficients) acc = acc * x + c
                acc
            }
            CurveFitType.EXPONENTIAL -> coefficients[0] * exp(coefficients[1] * x)
            CurveFitType.POWER -> if (x <= 0.0) Double.NaN else coefficients[0] * x.pow(coefficients[1])
        }

        fun formatEquation(): String = "$equation  (R² = %.4f)".format(rSquared)
    }

    /** Computes `(x, y_measured - y_predicted)` residuals for finite predictions. */
    fun residuals(
        points: List<Pair<Double, Double>>,
        fit: CurveFit
    ): List<Pair<Double, Double>> = points.mapNotNull { (x, y) ->
        if (!x.isFinite() || !y.isFinite()) return@mapNotNull null
        val pred = fit.predict(x)
        if (!pred.isFinite()) return@mapNotNull null
        x to (y - pred)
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
    fun fit(points: List<Pair<Double, Double>>, type: CurveFitType, polyDegree: Int = 3): CurveFit? {
        val valid = points.filter { it.first.isFinite() && it.second.isFinite() }
        return when (type) {
            CurveFitType.LINEAR -> {
                val lin = linearRegression(valid) ?: return null
                val sign = if (lin.intercept >= 0) "+" else "-"
                val eq = "y = %.4fx %s %.4f".format(lin.slope, sign, abs(lin.intercept))
                CurveFit(CurveFitType.LINEAR, eq, lin.rSquared, doubleArrayOf(lin.slope, lin.intercept), degree = 1)
            }
            CurveFitType.QUADRATIC -> polynomialFit(valid, 2, CurveFitType.QUADRATIC)
            CurveFitType.POLYNOMIAL -> polynomialFit(valid, polyDegree.coerceIn(1, 5), CurveFitType.POLYNOMIAL)
            CurveFitType.EXPONENTIAL -> exponentialFit(valid)
            CurveFitType.POWER -> powerFit(valid)
        }
    }

    /** Fits the requested [FitMode], or selects the highest R² model when [FitMode.AUTO] is chosen. */
    fun fitMode(points: List<Pair<Double, Double>>, mode: FitMode, polyDegree: Int = 3): CurveFit? = when (mode) {
        FitMode.AUTO -> bestFit(points)
        FitMode.LINEAR -> fit(points, CurveFitType.LINEAR)
        FitMode.QUADRATIC -> fit(points, CurveFitType.QUADRATIC)
        FitMode.POLY -> fit(points, CurveFitType.POLYNOMIAL, polyDegree)
        FitMode.EXPONENTIAL -> fit(points, CurveFitType.EXPONENTIAL)
        FitMode.POWER -> fit(points, CurveFitType.POWER)
    }

    /** Evaluates standard regression models and returns the one with the highest R². */
    fun bestFit(points: List<Pair<Double, Double>>): CurveFit? {
        val candidates = listOf(
            CurveFitType.LINEAR,
            CurveFitType.QUADRATIC,
            CurveFitType.EXPONENTIAL,
            CurveFitType.POWER
        ).mapNotNull { fit(points, it) }
        if (candidates.isEmpty()) return null
        val maxR2 = candidates.maxOf { it.rSquared }
        return candidates
            .filter { maxR2 - it.rSquared <= 1e-4 }
            .minByOrNull { it.type.ordinal }
    }

    /**
     * General ordinary least-squares polynomial fit of degree `d` using normal equations
     * solved via Gaussian elimination with partial pivoting.
     * Returned `coefficients` are ordered highest-degree-first `[a_d, ..., a_1, a_0]`.
     */
    fun polynomialFit(
        valid: List<Pair<Double, Double>>,
        degree: Int,
        resultType: CurveFitType = CurveFitType.POLYNOMIAL
    ): CurveFit? {
        val d = degree.coerceIn(1, 5)
        if (valid.size < d + 1) return null
        val m = d + 1
        // Precompute power sums s[0..2d] and right-hand side t[0..d]
        val s = DoubleArray(2 * d + 1)
        val t = DoubleArray(m)
        for ((x, y) in valid) {
            var xp = 1.0
            for (k in 0..2 * d) {
                s[k] += xp
                if (k <= d) t[k] += xp * y
                xp *= x
            }
        }
        // Build augmented matrix for highest degree first: row i corresponds to x^(d-i)
        val mat = Array(m) { r ->
            DoubleArray(m + 1) { c ->
                if (c < m) s[(d - r) + (d - c)] else t[d - r]
            }
        }
        val coeffs = solveGaussian(mat) ?: return null
        if (coeffs.any { !it.isFinite() }) return null

        val r2 = computeRSquared(valid) { x ->
            var acc = 0.0
            for (c in coeffs) acc = acc * x + c
            acc
        }
        val eq = formatPolynomialEquation(coeffs)
        return CurveFit(resultType, eq, r2, coeffs, degree = d)
    }

    private fun formatPolynomialEquation(coeffs: DoubleArray): String {
        val deg = coeffs.size - 1
        val sb = StringBuilder("y = ")
        coeffs.forEachIndexed { idx, c ->
            val p = deg - idx
            if (idx == 0) {
                sb.append("%.3f".format(c))
            } else {
                sb.append(if (c >= 0) " + " else " - ")
                sb.append("%.3f".format(abs(c)))
            }
            when (p) {
                0 -> Unit
                1 -> sb.append("x")
                2 -> sb.append("x²")
                3 -> sb.append("x³")
                else -> sb.append("x^$p")
            }
        }
        return sb.toString()
    }

    private fun exponentialFit(valid: List<Pair<Double, Double>>): CurveFit? {
        val pos = valid.filter { it.second > 0.0 }
        if (pos.size < 2) return null
        val logPts = pos.map { it.first to ln(it.second) }
        val lin = linearRegression(logPts) ?: return null
        val a = exp(lin.intercept)
        val b = lin.slope
        if (!a.isFinite() || !b.isFinite()) return null
        val r2 = computeRSquared(pos) { x -> a * exp(b * x) }
        val eq = "y = %.4f·e^(%.4fx)".format(a, b)
        return CurveFit(CurveFitType.EXPONENTIAL, eq, r2, doubleArrayOf(a, b), degree = 1)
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
        return CurveFit(CurveFitType.POWER, eq, r2, doubleArrayOf(a, b), degree = 1)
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

    private fun solveGaussian(m: Array<DoubleArray>): DoubleArray? {
        val n = m.size
        val a = Array(n) { r -> m[r].copyOf() }
        for (col in 0 until n) {
            var pivot = col
            for (r in col + 1 until n) {
                if (abs(a[r][col]) > abs(a[pivot][col])) pivot = r
            }
            if (abs(a[pivot][col]) < 1e-12) return null
            if (pivot != col) {
                val tmp = a[col]; a[col] = a[pivot]; a[pivot] = tmp
            }
            for (r in col + 1 until n) {
                val factor = a[r][col] / a[col][col]
                for (c in col..n) a[r][c] -= factor * a[col][c]
            }
        }
        val x = DoubleArray(n)
        for (r in n - 1 downTo 0) {
            var sum = a[r][n]
            for (c in r + 1 until n) sum -= a[r][c] * x[c]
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
