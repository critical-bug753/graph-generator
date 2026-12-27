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

    fun configureSeries(count: Int) {
        val safeCount = count.coerceIn(1, 5)
        if (safeCount == numSeries) return

        val oldLabels = seriesLabels.toList()
        numSeries = safeCount
        seriesLabels.clear()
        for (i in 0 until safeCount) {
            seriesLabels.add(oldLabels.getOrNull(i) ?: "Series ${i + 1}")
        }

        // Preserve existing points by padding or trimming yValues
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

    fun removeDataPoint(point: EngineeringDataPoint) {
        dataPoints.remove(point)
    }
    
    fun updateSeriesLabel(index: Int, label: String) {
        if (index in seriesLabels.indices) {
            seriesLabels[index] = label
        }
    }
}
