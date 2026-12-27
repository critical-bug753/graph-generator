package com.yourcollege.graphgenerator

import net.objecthunter.exp4j.Expression
import net.objecthunter.exp4j.ExpressionBuilder
import net.objecthunter.exp4j.function.Function
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

object MathEngine {

    val customFunctions: List<Function> = listOf(
        object : Function("sec", 1) {
            override fun apply(vararg args: Double) = 1.0 / kotlin.math.cos(args[0])
        },
        object : Function("csc", 1) {
            override fun apply(vararg args: Double) = 1.0 / kotlin.math.sin(args[0])
        },
        object : Function("cot", 1) {
            override fun apply(vararg args: Double) = 1.0 / kotlin.math.tan(args[0])
        }
    )

    fun build(equation: String, vararg variables: String): Expression {
        val vars = if (variables.isEmpty()) arrayOf("x") else variables
        return ExpressionBuilder(equation)
            .variables(*vars)
            .functions(customFunctions)
            .build()
    }

    fun sample(equation: String, from: Double, to: Double, count: Int): List<DataPoint> {
        val expr = build(equation, "x")
        val step = (to - from) / count
        val out = mutableListOf<DataPoint>()
        for (i in 0..count) {
            val x = from + i * step
            expr.setVariable("x", x)
            val y = expr.evaluate()
            out.add(DataPoint(x = x, y = y))
        }
        return out
    }

    data class SampleResult(val points: List<DataPoint>, val valid: Boolean, val error: String? = null)

    fun trySample(equation: String, from: Double, to: Double, count: Int): SampleResult = try {
        SampleResult(sample(equation, from, to, count), valid = true)
    } catch (e: Exception) {
        SampleResult(emptyList(), valid = false, error = e.message)
    }

    fun rmsScore(target: List<DataPoint>, user: List<DataPoint>): ScoreResult {
        if (target.isEmpty() || user.isEmpty()) return ScoreResult(score = 0, rms = Double.NaN, range = 0.0)
        val n = minOf(target.size, user.size)

        var max = -Double.MAX_VALUE
        var min = Double.MAX_VALUE
        for (i in 0 until n) {
            val ty = target[i].y
            if (ty.isFinite()) {
                if (ty > max) max = ty
                if (ty < min) min = ty
            }
        }
        val range = if (max.isFinite() && min.isFinite() && max > min) (max - min) else 1.0

        var sumSq = 0.0
        for (i in 0 until n) {
            val ty = target[i].y
            val uy = if (i < user.size) user[i].y else Double.NaN
            val err = if (ty.isFinite() && uy.isFinite()) abs(ty - uy) else range
            sumSq += err * err
        }
        val mse = sumSq / n
        val rms = sqrt(mse)
        val scoreFraction = max(0.0, 1.0 - rms / range)
        return ScoreResult(score = (scoreFraction * 100).roundToInt(), rms = rms, range = range)
    }

    data class ScoreResult(val score: Int, val rms: Double, val range: Double)
}
