package com.yourcollege.graphgenerator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import kotlin.math.max
import kotlin.math.min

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

enum class IntegrationViewMode(val label: String) {
    REGION_2D("2D"),
    SURFACE_3D("3D Surface"),
    CONVERGENCE("Converge")
}

data class SurfacePoint(val x: Float, val y: Float, val z: Float)

data class ConvergencePoint(
    val n: Int,
    val simpson: Double,
    val trapezoidal: Double,
    val midpoint: Double
)

data class IntegrationPreset(
    val name: String,
    val a: String,
    val b: String,
    val g1: String,
    val g2: String,
    val integrand: String,
    val isVerticalStrip: Boolean = true
)

class DoubleIntegrationViewModel : ViewModel() {
    var outerMin by mutableStateOf("0")
    var outerMax by mutableStateOf("pi/2")
    var innerLower by mutableStateOf("0")
    var innerUpper by mutableStateOf("sin(x)")
    var integrand by mutableStateOf("1")

    var method by mutableStateOf(QuadratureMethod.SIMPSON)
    var viewMode by mutableStateOf(IntegrationViewMode.REGION_2D)
    var subdivisions by mutableStateOf(100)

    var result by mutableStateOf(0.0)
    var isVerticalStrip by mutableStateOf(true)
    var errorMessage by mutableStateOf<String?>(null)
    var isCalculating by mutableStateOf(false)

    val methodComparison = mutableStateMapOf<QuadratureMethod, Double>()
    val boundaryCurves = mutableStateListOf<BoundaryCurve>()
    val surfaceMesh = mutableStateListOf<List<SurfacePoint>>()
    val convergenceData = mutableStateListOf<ConvergencePoint>()
    var plotBounds by mutableStateOf(RectBounds(-1f, 1f, -1f, 1f))
    var zMin by mutableStateOf(0f)
    var zMax by mutableStateOf(1f)

    private var calcJob: Job? = null

    data class RectBounds(val xMin: Float, val xMax: Float, val yMin: Float, val yMax: Float)

    companion object {
        val PRESETS = listOf(
            IntegrationPreset("sin(x)", "0", "pi/2", "0", "sin(x)", "1", true),
            IntegrationPreset("Triangle", "0", "1", "0", "x", "1", true),
            IntegrationPreset("Parabola", "-1", "1", "x^2", "1", "x^2+y", true),
            IntegrationPreset("Semicircle", "-1", "1", "0", "sqrt(1-x^2)", "1", true),
            IntegrationPreset("x = y²", "0", "1", "y^2", "y", "1", false)
        )
        private val CONVERGENCE_STEPS = listOf(6, 12, 24, 48, 80)
    }

    fun applyPreset(preset: IntegrationPreset, async: Boolean = true) {
        outerMin = preset.a
        outerMax = preset.b
        innerLower = preset.g1
        innerUpper = preset.g2
        integrand = preset.integrand
        isVerticalStrip = preset.isVerticalStrip
        if (async) calculateAsync() else calculate()
    }

    fun toggleOrder(async: Boolean = true) {
        isVerticalStrip = !isVerticalStrip
        innerLower = swapXY(innerLower)
        innerUpper = swapXY(innerUpper)
        if (async) calculateAsync() else calculate()
    }

    private fun swapXY(expr: String): String = buildString {
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            val prevIsLetter = i > 0 && expr[i - 1].isLetter()
            val nextIsLetter = i + 1 < expr.length && expr[i + 1].isLetter()
            if (!prevIsLetter && !nextIsLetter && (c == 'x' || c == 'y')) {
                append(if (c == 'x') 'y' else 'x')
            } else {
                append(c)
            }
            i++
        }
    }

    fun selectMethod(newMethod: QuadratureMethod, async: Boolean = true) {
        method = newMethod
        val cached = methodComparison[newMethod]
        if (cached != null && !cached.isNaN()) {
            result = cached
        }
        if (async) calculateAsync() else calculate()
    }

    private val customFunctions = MathEngine.customFunctions

    private data class CalculationOutput(
        val errorMessage: String? = null,
        val curves: List<BoundaryCurve> = emptyList(),
        val bounds: RectBounds? = null,
        val value: Double = Double.NaN,
        val comparison: Map<QuadratureMethod, Double> = emptyMap(),
        val mesh: List<List<SurfacePoint>> = emptyList(),
        val zMin: Float = 0f,
        val zMax: Float = 1f,
        val convergence: List<ConvergencePoint> = emptyList()
    )

    fun calculateAsync() {
        val aStr = outerMin
        val bStr = outerMax
        val g1Str = innerLower
        val g2Str = innerUpper
        val fStr = integrand
        val m = method
        val vertical = isVerticalStrip
        val n = ensureEven(subdivisions)

        calcJob?.cancel()
        isCalculating = true
        calcJob = viewModelScope.launch(Dispatchers.Default) {
            val out = runCalculation(aStr, bStr, g1Str, g2Str, fStr, m, n, vertical)
            withContext(Dispatchers.Main) {
                applyOutput(out)
                isCalculating = false
            }
        }
    }

    fun calculate() {
        val out = runCalculation(
            outerMin, outerMax, innerLower, innerUpper, integrand,
            method, ensureEven(subdivisions), isVerticalStrip
        )
        applyOutput(out)
    }

    private fun ensureEven(n: Int): Int {
        val clamped = n.coerceIn(10, 200)
        return if (clamped % 2 == 0) clamped else clamped + 1
    }

    private fun applyOutput(out: CalculationOutput) {
        errorMessage = out.errorMessage
        boundaryCurves.clear()
        if (out.curves.isNotEmpty()) boundaryCurves.addAll(out.curves)
        out.bounds?.let { plotBounds = it }
        methodComparison.clear()
        surfaceMesh.clear()
        convergenceData.clear()
        if (out.errorMessage == null) {
            result = out.value
            methodComparison.putAll(out.comparison)
            surfaceMesh.addAll(out.mesh)
            zMin = out.zMin
            zMax = out.zMax
            convergenceData.addAll(out.convergence)
        }
    }

    private fun runCalculation(
        aStr: String,
        bStr: String,
        g1Str: String,
        g2Str: String,
        fStr: String,
        quadMethod: QuadratureMethod,
        n: Int,
        vertical: Boolean
    ): CalculationOutput {
        val a = parseMath(aStr) ?: 0.0
        val b = parseMath(bStr) ?: 1.0

        if (a >= b) {
            return CalculationOutput(errorMessage = "Outer limits error: a must be less than b")
        }

        val outerVar = if (vertical) "x" else "y"
        val innerVar = if (vertical) "y" else "x"

        return try {
            val g1Expr = ExpressionBuilder(g1Str).variable(outerVar).functions(customFunctions).build()
            val g2Expr = ExpressionBuilder(g2Str).variable(outerVar).functions(customFunctions).build()

            val samplingCount = 200
            val dOuter = (b - a) / samplingCount

            val lowerPoints = mutableListOf<Offset>()
            val upperPoints = mutableListOf<Offset>()

            var minInner = Float.MAX_VALUE
            var maxInner = -Float.MAX_VALUE

            for (i in 0..samplingCount) {
                val t = a + i * dOuter
                g1Expr.setVariable(outerVar, t)
                g2Expr.setVariable(outerVar, t)

                val v1 = g1Expr.evaluate().toFloat()
                val v2 = g2Expr.evaluate().toFloat()

                if (v1.isInfinite() || v1.isNaN() || v2.isInfinite() || v2.isNaN()) {
                    return CalculationOutput(errorMessage = "Region is not closed or contains discontinuities.")
                }

                if (vertical) {
                    lowerPoints.add(Offset(t.toFloat(), v1))
                    upperPoints.add(Offset(t.toFloat(), v2))
                } else {
                    lowerPoints.add(Offset(v1, t.toFloat()))
                    upperPoints.add(Offset(v2, t.toFloat()))
                }

                minInner = min(minInner, min(v1, v2))
                maxInner = max(maxInner, max(v1, v2))
            }

            val curves = mutableListOf<BoundaryCurve>()
            curves.add(BoundaryCurve("lower", "$innerVar=$g1Str", Color.Blue, lowerPoints, lowerPoints[samplingCount / 2]))
            curves.add(BoundaryCurve("upper", "$innerVar=$g2Str", Color.Red, upperPoints, upperPoints[samplingCount / 2]))

            val leftPoints = listOf(lowerPoints.first(), upperPoints.first())
            val rightPoints = listOf(lowerPoints.last(), upperPoints.last())
            val midLeft = Offset((leftPoints[0].x + leftPoints[1].x) / 2f, (leftPoints[0].y + leftPoints[1].y) / 2f)
            val midRight = Offset((rightPoints[0].x + rightPoints[1].x) / 2f, (rightPoints[0].y + rightPoints[1].y) / 2f)

            curves.add(BoundaryCurve("left", "$outerVar=$aStr", Color(0xFF388E3C), leftPoints, midLeft))
            curves.add(BoundaryCurve("right", "$outerVar=$bStr", Color(0xFF7B1FA2), rightPoints, midRight))

            val bounds = if (vertical) {
                val padX = max(0.5, (b - a) * 0.2).toFloat()
                val padY = max(0.5, (maxInner - minInner) * 0.2).toFloat()
                RectBounds((a - padX).toFloat(), (b + padX).toFloat(), minInner - padY, maxInner + padY)
            } else {
                val padX = max(0.5, (maxInner - minInner) * 0.2).toFloat()
                val padY = max(0.5, (b - a) * 0.2).toFloat()
                RectBounds(minInner - padX, maxInner + padX, (a - padY).toFloat(), (b + padY).toFloat())
            }

            val cmp = QuadratureMethod.entries.associateWith { m ->
                computeIntegralValue(a, b, g1Str, g2Str, fStr, m, n, vertical)
            }
            val value = cmp[quadMethod] ?: Double.NaN

            // Build 15x15 3D surface mesh over region D
            val mesh = mutableListOf<List<SurfacePoint>>()
            var minZ = Float.MAX_VALUE
            var maxZ = -Float.MAX_VALUE
            val fMesh = ExpressionBuilder(fStr).variables("x", "y").functions(customFunctions).build()
            val meshRes = 14
            for (i in 0..meshRes) {
                val u = a + (b - a) * i / meshRes
                g1Expr.setVariable(outerVar, u)
                g2Expr.setVariable(outerVar, u)
                val vStart = g1Expr.evaluate()
                val vEnd = g2Expr.evaluate()
                val row = mutableListOf<SurfacePoint>()
                for (j in 0..meshRes) {
                    val v = vStart + (vEnd - vStart) * j / meshRes
                    val x = if (vertical) u else v
                    val y = if (vertical) v else u
                    fMesh.setVariable("x", x)
                    fMesh.setVariable("y", y)
                    val z = runCatching { fMesh.evaluate() }.getOrDefault(0.0)
                    val zf = if (z.isFinite()) z.toFloat() else 0f
                    minZ = min(minZ, zf)
                    maxZ = max(maxZ, zf)
                    row.add(SurfacePoint(x.toFloat(), y.toFloat(), zf))
                }
                mesh.add(row)
            }
            if (!minZ.isFinite() || !maxZ.isFinite()) {
                minZ = 0f; maxZ = 1f
            }

            // Compute fast convergence curve across increasing grid resolutions
            val convergence = CONVERGENCE_STEPS.map { stepN ->
                ConvergencePoint(
                    n = stepN,
                    simpson = computeIntegralValue(a, b, g1Str, g2Str, fStr, QuadratureMethod.SIMPSON, stepN, vertical),
                    trapezoidal = computeIntegralValue(a, b, g1Str, g2Str, fStr, QuadratureMethod.TRAPEZOIDAL, stepN, vertical),
                    midpoint = computeIntegralValue(a, b, g1Str, g2Str, fStr, QuadratureMethod.MIDPOINT, stepN, vertical)
                )
            }

            CalculationOutput(
                curves = curves,
                bounds = bounds,
                value = value,
                comparison = cmp,
                mesh = mesh,
                zMin = minZ,
                zMax = maxZ,
                convergence = convergence
            )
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
        n: Int,
        vertical: Boolean
    ): Double {
        val outerVar = if (vertical) "x" else "y"
        return try {
            val f = ExpressionBuilder(fStr).variables("x", "y").functions(customFunctions).build()
            val g1 = ExpressionBuilder(g1Str).variable(outerVar).functions(customFunctions).build()
            val g2 = ExpressionBuilder(g2Str).variable(outerVar).functions(customFunctions).build()

            fun evalIntegrand(outerVal: Double, innerVal: Double): Double {
                if (vertical) {
                    f.setVariable("x", outerVal)
                    f.setVariable("y", innerVal)
                } else {
                    f.setVariable("x", innerVal)
                    f.setVariable("y", outerVal)
                }
                return f.evaluate()
            }

            val hOuter = (b - a) / n
            when (quadMethod) {
                QuadratureMethod.SIMPSON -> {
                    var totalSum = 0.0
                    for (i in 0..n) {
                        val u = a + i * hOuter
                        val wU = if (i == 0 || i == n) 1.0 else if (i % 2 == 1) 4.0 else 2.0

                        g1.setVariable(outerVar, u)
                        g2.setVariable(outerVar, u)
                        val vStart = g1.evaluate()
                        val vEnd = g2.evaluate()

                        val hInner = (vEnd - vStart) / n
                        var innerSum = 0.0
                        for (j in 0..n) {
                            val v = vStart + j * hInner
                            val wV = if (j == 0 || j == n) 1.0 else if (j % 2 == 1) 4.0 else 2.0
                            innerSum += wV * evalIntegrand(u, v)
                        }
                        totalSum += wU * (hInner / 3.0) * innerSum
                    }
                    (hOuter / 3.0) * totalSum
                }
                QuadratureMethod.TRAPEZOIDAL -> {
                    var totalSum = 0.0
                    for (i in 0..n) {
                        val u = a + i * hOuter
                        val wU = if (i == 0 || i == n) 0.5 else 1.0

                        g1.setVariable(outerVar, u)
                        g2.setVariable(outerVar, u)
                        val vStart = g1.evaluate()
                        val vEnd = g2.evaluate()

                        val hInner = (vEnd - vStart) / n
                        var innerSum = 0.0
                        for (j in 0..n) {
                            val v = vStart + j * hInner
                            val wV = if (j == 0 || j == n) 0.5 else 1.0
                            innerSum += wV * evalIntegrand(u, v)
                        }
                        totalSum += wU * hInner * innerSum
                    }
                    hOuter * totalSum
                }
                QuadratureMethod.MIDPOINT -> {
                    var totalSum = 0.0
                    for (i in 0 until n) {
                        val u = a + (i + 0.5) * hOuter

                        g1.setVariable(outerVar, u)
                        g2.setVariable(outerVar, u)
                        val vStart = g1.evaluate()
                        val vEnd = g2.evaluate()

                        val hInner = (vEnd - vStart) / n
                        var innerSum = 0.0
                        for (j in 0 until n) {
                            val v = vStart + (j + 0.5) * hInner
                            innerSum += evalIntegrand(u, v)
                        }
                        totalSum += hInner * innerSum
                    }
                    hOuter * totalSum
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
}
