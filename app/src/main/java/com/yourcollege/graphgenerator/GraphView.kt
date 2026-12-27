package com.yourcollege.graphgenerator

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet

@Composable
fun GraphView(
    dataPoints: List<DataPoint>,
    ghostPoints: List<DataPoint> = emptyList(),
    modifier: Modifier = Modifier,
    xMin: Float? = null,
    xMax: Float? = null,
    yMin: Float? = null,
    yMax: Float? = null,
    onChartCreated: (LineChart) -> Unit = {}
) {
    val bgColor = NocturnalGlass.surfaceContainerLowest.toArgb()
    val textColor = NocturnalGlass.onSurfaceVariant.toArgb()
    val gridColor = NocturnalGlass.outlineVariant.toArgb()
    val primaryColor = NocturnalGlass.primary.toArgb()

    AndroidView(
        factory = { context ->
            LineChart(context).apply {
                description.isEnabled = false
                setTouchEnabled(true)
                setPinchZoom(true)
                isDragEnabled = true
                isScaleXEnabled = true
                isScaleYEnabled = true

                xAxis.setDrawGridLines(true)
                axisLeft.setDrawGridLines(true)
                axisRight.isEnabled = false
                axisLeft.setDrawAxisLine(true)
                xAxis.setDrawAxisLine(true)

                setScaleMinima(1f, 1f)

                onChartCreated(this)
            }
        },
        modifier = modifier,
        update = { chart ->
            chart.setBackgroundColor(bgColor)
            chart.legend.textColor = textColor
            chart.xAxis.setTextColor(textColor)
            chart.axisLeft.setTextColor(textColor)
            chart.xAxis.setGridColor(gridColor)
            chart.axisLeft.setGridColor(gridColor)
            chart.axisLeft.axisLineColor = gridColor
            chart.xAxis.axisLineColor = gridColor

            val dataSets = mutableListOf<ILineDataSet>()

            if (dataPoints.isNotEmpty()) {
                val entries = dataPoints.map { Entry(it.x.toFloat(), it.y.toFloat()) }.sortedBy { it.x }
                val dataSet = LineDataSet(entries, "Your Data").apply {
                    color = primaryColor
                    setCircleColor(primaryColor)
                    setDrawCircles(true)
                    circleRadius = 4f
                    lineWidth = 2.5f
                    mode = LineDataSet.Mode.LINEAR
                    setDrawValues(false)
                }
                dataSets.add(dataSet)
            }

            if (ghostPoints.isNotEmpty()) {
                val ghostEntries = ghostPoints.map { Entry(it.x.toFloat(), it.y.toFloat()) }.sortedBy { it.x }
                val ghostDataSet = LineDataSet(ghostEntries, "Ghost Graph").apply {
                    color = gridColor
                    setDrawCircles(false)
                    lineWidth = 2f
                    enableDashedLine(10f, 10f, 0f)
                    setDrawValues(false)
                }
                dataSets.add(ghostDataSet)
            }

            chart.data = LineData(dataSets)

            if (xMin != null && xMax != null) {
                chart.xAxis.axisMinimum = xMin
                chart.xAxis.axisMaximum = xMax
            } else {
                chart.xAxis.resetAxisMinimum()
                chart.xAxis.resetAxisMaximum()
            }

            if (yMin != null && yMax != null) {
                chart.axisLeft.axisMinimum = yMin
                chart.axisLeft.axisMaximum = yMax
            } else {
                chart.axisLeft.resetAxisMinimum()
                chart.axisLeft.resetAxisMaximum()
            }

            chart.notifyDataSetChanged()
            chart.invalidate()
        }
    )
}
