package com.yourcollege.graphgenerator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class EngineeringViewModel : ViewModel() {
    var xAxisTitle by mutableStateOf("X Axis")
    var yAxisTitle by mutableStateOf("Y Axis")

    var numSeries by mutableStateOf(1)
    val seriesLabels = mutableStateListOf<String>("Series 1")
    val dataPoints = mutableStateListOf<EngineeringDataPoint>()

    var showTrendline by mutableStateOf(false)
    var fitMode by mutableStateOf(EngineeringAnalytics.FitMode.AUTO)
    var fitSeriesIndex by mutableStateOf(0)
    var polyDegree by mutableStateOf(3)
    var showResiduals by mutableStateOf(false)
    var logScaleY by mutableStateOf(false)

    var equationOverlay by mutableStateOf("")
    var showEquationOverlay by mutableStateOf(false)

    val safeFitSeriesIndex: Int
        get() = fitSeriesIndex.coerceIn(0, (numSeries - 1).coerceAtLeast(0))

    val fitSourcePoints: List<Pair<Double, Double>>
        get() = dataPoints.map { it.x to it.yValues.getOrElse(safeFitSeriesIndex) { 0.0 } }

    val activeFit: EngineeringAnalytics.CurveFit?
        get() = if (showTrendline) {
            EngineeringAnalytics.fitMode(fitSourcePoints, fitMode, polyDegree)
        } else {
            null
        }

    val residualPoints: List<Pair<Double, Double>>
        get() {
            val fit = activeFit ?: return emptyList()
            return EngineeringAnalytics.residuals(fitSourcePoints, fit)
        }

    val linearFit: EngineeringAnalytics.LinearFit?
        get() = if (showTrendline) {
            EngineeringAnalytics.linearRegression(fitSourcePoints)
        } else {
            null
        }

    val overlayPoints: List<DataPoint>
        get() {
            if (!showEquationOverlay || equationOverlay.isBlank() || dataPoints.size < 2) return emptyList()
            val minX = dataPoints.minOf { it.x }
            val maxX = dataPoints.maxOf { it.x }
            if (maxX - minX < 1e-9) return emptyList()
            val sampled = MathEngine.trySample(equationOverlay, minX, maxX, 120)
            return if (sampled.valid) sampled.points.filter { it.y.isFinite() } else emptyList()
        }

    fun configureSeries(count: Int) {
        val safeCount = count.coerceIn(1, 5)
        if (safeCount == numSeries) return

        val oldLabels = seriesLabels.toList()
        numSeries = safeCount
        fitSeriesIndex = fitSeriesIndex.coerceIn(0, safeCount - 1)
        seriesLabels.clear()
        for (i in 0 until safeCount) {
            seriesLabels.add(oldLabels.getOrNull(i) ?: "Series ${i + 1}")
        }

        val updated = dataPoints.map { point ->
            val adjustedYs = List(safeCount) { i -> point.yValues.getOrElse(i) { 0.0 } }
            point.copy(yValues = adjustedYs)
        }
        dataPoints.clear()
        dataPoints.addAll(updated)
    }

    fun addDataPoint(x: Double, ys: List<Double>) {
        dataPoints.add(EngineeringDataPoint(x = x, yValues = ys))
        dataPoints.sortBy { it.x }
    }

    fun updateDataPoint(id: String, x: Double, ys: List<Double>) {
        val idx = dataPoints.indexOfFirst { it.id == id }
        if (idx >= 0) {
            dataPoints[idx] = EngineeringDataPoint(id = id, x = x, yValues = ys)
            dataPoints.sortBy { it.x }
        }
    }

    fun removeDataPoint(point: EngineeringDataPoint) {
        dataPoints.remove(point)
    }

    fun clearAllPoints() {
        dataPoints.clear()
    }

    fun replaceWithScannedData(
        xTitle: String,
        labels: List<String>,
        points: List<EngineeringDataPoint>
    ) {
        val count = labels.size.coerceIn(1, 5)
        xAxisTitle = xTitle.ifBlank { "X Axis" }
        numSeries = count
        fitSeriesIndex = fitSeriesIndex.coerceIn(0, count - 1)
        seriesLabels.clear()
        for (i in 0 until count) {
            seriesLabels.add(labels.getOrNull(i)?.ifBlank { "Series ${i + 1}" } ?: "Series ${i + 1}")
        }
        dataPoints.clear()
        dataPoints.addAll(points.sortedBy { it.x }.map { p ->
            p.copy(yValues = List(count) { i -> p.yValues.getOrElse(i) { 0.0 } })
        })
    }

    fun importCsv(csv: String): Boolean {
        val parsed = EngineeringAnalytics.parseCsv(csv) ?: return false
        replaceWithScannedData(parsed.xAxisTitle, parsed.seriesLabels, parsed.dataPoints)
        return true
    }

    fun exportCsv(): String =
        EngineeringAnalytics.toCsv(xAxisTitle, seriesLabels.toList(), dataPoints.toList())

    fun updateSeriesLabel(index: Int, label: String) {
        if (index in seriesLabels.indices) {
            seriesLabels[index] = label
        }
    }
}
