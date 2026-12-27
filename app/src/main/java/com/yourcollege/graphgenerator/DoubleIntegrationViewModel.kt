package com.yourcollege.graphgenerator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.objecthunter.exp4j.ExpressionBuilder
import kotlin.math.*

data class BoundaryCurve(
    val id: String,
    val equation: String,
    val color: Color,
    val points: List<Offset> = emptyList(),
    val labelPos: Offset = Offset.Zero
)

enum class QuadratureMethod(val label: String) {
    SIMPSON("Simpson's 1/3"),
    TRAPEZOIDAL("Trapezoidal"),
    MIDPOINT("Midpoint")
}

data class IntegrationPreset(
    val name: String,
    val a: String,
    val b: String,
    val g1: String,
    val g2: String,
    val integrand: String
)

class DoubleIntegrationViewModel : ViewModel() {
    var outerMin by mutableStateOf("0")
    var outerMax by mutableStateOf("pi/2")
    var innerLower by mutableStateOf("0")
    var innerUpper by mutableStateOf("sin(x)")
    var integrand by mutableStateOf("1")

    var method by mutableStateOf(QuadratureMethod.SIMPSON)
    var subdivisions by mutableStateOf(100)

    var result by mutableStateOf(0.0)
    var isVerticalStrip by mutableStateOf(true)
    var errorMessage by mutableStateOf<String?>(null)
    var isCalculating by mutableStateOf(false)

    val boundaryCurves = mutableStateListOf<BoundaryCurve>()
    var plotBounds by mutableStateOf(RectBounds(-1f, 1f, -1f, 1f))

    private var calcJob: Job? = null

    data class RectBounds(val xMin: Float, val xMax: Float, val yMin: Float, val yMax: Float)

    companion object {
        val PRESETS = listOf(
            IntegrationPreset("sin(x)", "0", "pi/2", "0", "sin(x)", "1"),
            IntegrationPreset("Triangle", "0", "1", "0", "x", "1"),
            IntegrationPreset("Parabola", "-1", "1", "x^2", "1", "x^2+y"),
            IntegrationPreset("Semicircle", "-1", "1", "0", "sqrt(1-x^2)", "1")
        )
    }

    fun applyPreset(preset: IntegrationPreset, async: Boolean = true) {
        outerMin = preset.a
        outerMax = preset.b
        innerLower = preset.g1
        innerUpper = preset.g2
        integrand = preset.integrand
        if (async) calculateAsync() else calculate()
    }

    fun selectMethod(newMethod: QuadratureMethod, async: Boolean = true) {
        method = newMethod
        if (async) calculateAsync() else calculate()
    }

    // Custom functions for exp4j to support full trig suite (shared via MathEngine)
    private val customFunctions = MathEngine.customFunctions

    private data class CalculationOutput(
        val errorMessage: String? = null,
        val curves: List<BoundaryCurve> = emptyList(),
        val bounds: RectBounds? = null,
        val value: Double = Double.NaN
    )

    fun calculateAsync() {
        val aStr = outerMin
        val bStr = outerMax
        val g1Str = innerLower
        val g2Str = innerUpper
        val fStr = integrand
        val m = method
        val n = ensureEven(subdivisions)

        calcJob?.cancel()
        isCalculating = true
        calcJob = viewModelScope.launch(Dispatchers.Default) {
            val out = runCalculation(aStr, bStr, g1Str, g2Str, fStr, m, n)
            withContext(Dispatchers.Main) {
                applyOutput(out)
                isCalculating = false
            }
        }
    }

    fun calculate() {
        val out = runCalculation(outerMin, outerMax, innerLower, innerUpper, integrand, method, ensureEven(subdivisions))
        applyOutput(out)
    }

    private fun ensureEven(n: Int): Int {
        val clamped = n.coerceIn(10, 200)
        return if (clamped % 2 == 0) clamped else clamped + 1
    }

    private fun applyOutput(out: CalculationOutput) {
        errorMessage = out.errorMessage
        boundaryCurves.clear()
        if (out.curves.isNotEmpty()) {
            boundaryCurves.addAll(out.curves)
        }
        out.bounds?.let { plotBounds = it }
        if (out.errorMessage == null) {
            result = out.value
        }
    }

    private fun runCalculation(
        aStr: String,
        bStr: String,
        g1Str: String,
        g2Str: String,
        fStr: String,
        quadMethod: QuadratureMethod,
        n: Int
    ): CalculationOutput {
        val a = parseMath(aStr) ?: 0.0
        val b = parseMath(bStr) ?: 1.0

        if (a >= b) {
            return CalculationOutput(errorMessage = "Outer limits error: a must be less than b")
        }

        return try {
            val g1Expr = ExpressionBuilder(g1Str).variable("x").functions(customFunctions).build()
            val g2Expr = ExpressionBuilder(g2Str).variable("x").functions(customFunctions).build()

            val samplingCount = 200
            val dx = (b - a) / samplingCount

            val lowerPoints = mutableListOf<Offset>()
            val upperPoints = mutableListOf<Offset>()

            var minValY = Float.MAX_VALUE
            var maxValY = -Float.MAX_VALUE

            for (i in 0..samplingCount) {
                val x = a + i * dx
                g1Expr.setVariable("x", x)
                g2Expr.setVariable("x", x)

                val y1 = g1Expr.evaluate().toFloat()
                val y2 = g2Expr.evaluate().toFloat()

                if (y1.isInfinite() || y1.isNaN() || y2.isInfinite() || y2.isNaN()) {
                    return CalculationOutput(errorMessage = "Region is not closed or contains discontinuities.")
                }

                lowerPoints.add(Offset(x.toFloat(), y1))
                upperPoints.add(Offset(x.toFloat(), y2))

                minValY = min(minValY, min(y1, y2))
                maxValY = max(maxValY, max(y1, y2))
            }

            val curves = mutableListOf<BoundaryCurve>()
            curves.add(BoundaryCurve("lower", "y=$g1Str", Color.Blue, lowerPoints, lowerPoints[samplingCount / 2]))
            curves.add(BoundaryCurve("upper", "y=$g2Str", Color.Red, upperPoints, upperPoints[samplingCount / 2]))

            // Vertical boundaries
            val leftPoints = listOf(Offset(a.toFloat(), lowerPoints.first().y), Offset(a.toFloat(), upperPoints.first().y))
            val rightPoints = listOf(Offset(b.toFloat(), lowerPoints.last().y), Offset(b.toFloat(), upperPoints.last().y))

            curves.add(BoundaryCurve("left", "x=$aStr", Color(0xFF388E3C), leftPoints, Offset(a.toFloat(), (leftPoints[0].y + leftPoints[1].y) / 2)))
            curves.add(BoundaryCurve("right", "x=$bStr", Color(0xFF7B1FA2), rightPoints, Offset(b.toFloat(), (rightPoints[0].y + rightPoints[1].y) / 2)))

            // Auto-scaling logic
            val paddingX = max(0.5, (b - a) * 0.2).toFloat()
            val paddingY = max(0.5, (maxValY - minValY) * 0.2).toFloat()
            val bounds = RectBounds(
                (a - paddingX).toFloat(),
                (b + paddingX).toFloat(),
                minValY - paddingY,
                maxValY + paddingY
            )

            val value = computeIntegralValue(a, b, g1Str, g2Str, fStr, quadMethod, n)
            CalculationOutput(curves = curves, bounds = bounds, value = value)
        } catch (e: Exception) {
            CalculationOutput(errorMessage = "Math Error: ${e.message}")
        }
    }

    private fun computeIntegralValue(
        a: Double,
        b: Double,
        g1Str: String,
        g2Str: String,
        fStr: String,
        quadMethod: QuadratureMethod,
        n: Int
    ): Double {
        return try {
            val f = ExpressionBuilder(fStr).variables("x", "y").functions(customFunctions).build()
            val g1 = ExpressionBuilder(g1Str).variable("x").functions(customFunctions).build()
            val g2 = ExpressionBuilder(g2Str).variable("x").functions(customFunctions).build()

            val hx = (b - a) / n
            when (quadMethod) {
                QuadratureMethod.SIMPSON -> {
                    var totalSum = 0.0
                    for (i in 0..n) {
                        val x = a + i * hx
                        val weightX = if (i == 0 || i == n) 1.0 else if (i % 2 == 1) 4.0 else 2.0

                        g1.setVariable("x", x)
                        g2.setVariable("x", x)
                        val yStart = g1.evaluate()
                        val yEnd = g2.evaluate()

                        val hy = (yEnd - yStart) / n
                        var innerSum = 0.0
                        for (j in 0..n) {
                            val y = yStart + j * hy
                            val weightY = if (j == 0 || j == n) 1.0 else if (j % 2 == 1) 4.0 else 2.0
                            f.setVariable("x", x)
                            f.setVariable("y", y)
                            innerSum += weightY * f.evaluate()
                        }
                        totalSum += weightX * (hy / 3.0) * innerSum
                    }
                    (hx / 3.0) * totalSum
                }
                QuadratureMethod.TRAPEZOIDAL -> {
                    var totalSum = 0.0
                    for (i in 0..n) {
                        val x = a + i * hx
                        val weightX = if (i == 0 || i == n) 0.5 else 1.0

                        g1.setVariable("x", x)
                        g2.setVariable("x", x)
                        val yStart = g1.evaluate()
                        val yEnd = g2.evaluate()

                        val hy = (yEnd - yStart) / n
                        var innerSum = 0.0
                        for (j in 0..n) {
                            val y = yStart + j * hy
                            val weightY = if (j == 0 || j == n) 0.5 else 1.0
                            f.setVariable("x", x)
                            f.setVariable("y", y)
                            innerSum += weightY * f.evaluate()
                        }
                        totalSum += weightX * hy * innerSum
                    }
                    hx * totalSum
                }
                QuadratureMethod.MIDPOINT -> {
                    var totalSum = 0.0
                    for (i in 0 until n) {
                        val x = a + (i + 0.5) * hx

                        g1.setVariable("x", x)
                        g2.setVariable("x", x)
                        val yStart = g1.evaluate()
                        val yEnd = g2.evaluate()

                        val hy = (yEnd - yStart) / n
                        var innerSum = 0.0
                        for (j in 0 until n) {
                            val y = yStart + (j + 0.5) * hy
                            f.setVariable("x", x)
                            f.setVariable("y", y)
                            innerSum += f.evaluate()
                        }
                        totalSum += hy * innerSum
                    }
                    hx * totalSum
                }
            }
        } catch (e: Exception) {
            Double.NaN
        }
    }

    private fun parseMath(input: String): Double? {
        return try {
            ExpressionBuilder(input).build().evaluate()
        } catch (e: Exception) {
            null
        }
    }

    fun getCurveType(expr: String): String {
        val e = expr.lowercase()
        return when {
            e.contains("sqrt") && e.contains("x^2") -> "Circle Segment"
            e.contains("x^2") -> "Parabola"
            e.contains("sin") || e.contains("cos") || e.contains("tan") -> "Trig Curve"
            !e.contains("^") && e.contains("x") -> "Linear"
            !e.contains("x") -> "Constant"
            else -> "Curve"
        }
    }
}
