package com.yourcollege.graphgenerator

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.github.mikephil.charting.utils.ColorTemplate
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineeringPlotScreen(navController: NavController, viewModel: EngineeringViewModel = viewModel()) {
    val context = LocalContext.current
    var xInput by remember { mutableStateOf("") }
    val yInputs = remember { mutableStateListOf<String>().apply { repeat(viewModel.numSeries) { add("") } } }
    var chartInstance by remember { mutableStateOf<LineChart?>(null) }
    var showConfig by remember { mutableStateOf(viewModel.dataPoints.isEmpty()) }
    var showSavedDialog by remember { mutableStateOf(false) }
    var editingPoint by remember { mutableStateOf<EngineeringDataPoint?>(null) }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (text != null && viewModel.importCsv(text)) {
                    showConfig = false
                    Toast.makeText(context, "Imported ${viewModel.dataPoints.size} rows", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not parse CSV data", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "CSV import error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(viewModel.numSeries) {
        yInputs.clear()
        repeat(viewModel.numSeries) { yInputs.add("") }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NocturnalGlass.primary,
        unfocusedBorderColor = NocturnalGlass.outlineVariant,
        focusedTextColor = NocturnalGlass.onSurface,
        unfocusedTextColor = NocturnalGlass.onSurface,
        focusedLabelColor = NocturnalGlass.primary,
        unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
        cursorColor = NocturnalGlass.primary
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = { Text("Engineering Multi-Plot", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val (isDark, toggleTheme) = LocalThemeToggle.current
                    IconButton(onClick = toggleTheme) {
                        Icon(
                            imageVector = if (isDark) ThemeIcons.Sun else ThemeIcons.Moon,
                            contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme"
                        )
                    }
                    IconButton(onClick = { showConfig = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Config")
                    }
                    IconButton(onClick = {
                        chartInstance?.let { exportEngineeringPdf(context, it, viewModel) }
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Export PDF")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                "Plot up to 5 Y-series, configure axes, and export an A4 PDF report.",
                style = MaterialTheme.typography.bodyMedium,
                color = NocturnalGlass.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            Text(
                text = viewModel.yAxisTitle,
                style = MaterialTheme.typography.labelSmall,
                color = NocturnalGlass.onSurfaceVariant
            )
            EngineeringGraphView(
                viewModel = viewModel,
                modifier = Modifier.fillMaxWidth().height(260.dp),
                onChartCreated = { chartInstance = it }
            )
            Text(
                text = viewModel.xAxisTitle,
                style = MaterialTheme.typography.labelSmall,
                color = NocturnalGlass.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = viewModel.showTrendline,
                    onClick = { viewModel.showTrendline = !viewModel.showTrendline },
                    label = { Text("Linear Fit") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NocturnalGlass.secondaryContainer,
                        selectedLabelColor = NocturnalGlass.onSecondaryContainer
                    )
                )
                AssistChip(
                    onClick = { showSavedDialog = true },
                    label = { Text("Saved") }
                )
                AssistChip(
                    onClick = { csvImportLauncher.launch(arrayOf("text/*", "application/csv")) },
                    label = { Text("Import CSV") }
                )
                AssistChip(
                    onClick = {
                        if (viewModel.dataPoints.isEmpty()) {
                            Toast.makeText(context, "Add data points before exporting CSV", Toast.LENGTH_SHORT).show()
                        } else {
                            shareEngineeringCsv(context, viewModel)
                        }
                    },
                    label = { Text("Share CSV") }
                )
                if (viewModel.dataPoints.isNotEmpty()) {
                    AssistChip(
                        onClick = { viewModel.clearAllPoints() },
                        label = { Text("Clear") }
                    )
                }
            }

            viewModel.linearFit?.let { fit ->
                Text(
                    text = fit.formatEquation(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = NocturnalGlass.secondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = xInput,
                        onValueChange = { xInput = it },
                        label = { Text("X (${viewModel.xAxisTitle})") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val x = xInput.toDoubleOrNull()
                            val ys = yInputs.map { it.toDoubleOrNull() ?: 0.0 }
                            if (x != null) {
                                viewModel.addDataPoint(x, ys)
                                xInput = ""
                                yInputs.indices.forEach { yInputs[it] = "" }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NocturnalGlass.primary,
                            contentColor = NocturnalGlass.onPrimary
                        )
                    ) {
                        Text("Add")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    yInputs.indices.forEach { index ->
                        OutlinedTextField(
                            value = yInputs[index],
                            onValueChange = { yInputs[index] = it },
                            label = { Text(viewModel.seriesLabels[index]) },
                            modifier = Modifier.width(100.dp).padding(end = 4.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = fieldColors
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(modifier = Modifier.weight(1f)) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NocturnalGlass.surfaceVariant.copy(alpha = 0.5f))
                            .padding(4.dp)
                    ) {
                        Text("X", modifier = Modifier.width(60.dp), fontWeight = FontWeight.Bold)
                        viewModel.seriesLabels.forEach { label ->
                            Text(label, modifier = Modifier.width(80.dp), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
                items(viewModel.dataPoints, key = { it.id }) { point ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NocturnalGlass.surfaceContainerLowest.copy(alpha = 0.3f))
                            .clickable { editingPoint = point }
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("%.2f".format(point.x), modifier = Modifier.width(60.dp))
                        point.yValues.forEach { y ->
                            Text("%.2f".format(y), modifier = Modifier.width(80.dp), textAlign = TextAlign.Center)
                        }
                        IconButton(onClick = { editingPoint = point }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = NocturnalGlass.primary)
                        }
                        IconButton(onClick = { viewModel.removeDataPoint(point) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NocturnalGlass.error)
                        }
                    }
                    HorizontalDivider(color = NocturnalGlass.outlineVariant.copy(alpha = 0.3f))
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                "by Critical_Bug",
                fontSize = 10.sp,
                color = NocturnalGlass.onSurfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        if (showConfig) {
            AlertDialog(
                onDismissRequest = { showConfig = false },
                title = { Text("Configure Plot") },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        OutlinedTextField(
                            value = viewModel.xAxisTitle,
                            onValueChange = { viewModel.xAxisTitle = it },
                            label = { Text("X-Axis Title") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = fieldColors
                        )
                        OutlinedTextField(
                            value = viewModel.yAxisTitle,
                            onValueChange = { viewModel.yAxisTitle = it },
                            label = { Text("Y-Axis Title") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = fieldColors
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("Number of Y-Series:", color = NocturnalGlass.onSurfaceVariant)
                        Slider(
                            value = viewModel.numSeries.toFloat(),
                            onValueChange = { viewModel.configureSeries(it.toInt()) },
                            valueRange = 1f..5f,
                            steps = 3,
                            colors = SliderDefaults.colors(
                                thumbColor = NocturnalGlass.primary,
                                activeTrackColor = NocturnalGlass.primary,
                                inactiveTrackColor = NocturnalGlass.surfaceVariant
                            )
                        )
                        Text("${viewModel.numSeries} Series selected", color = NocturnalGlass.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Text("Series Labels:", color = NocturnalGlass.onSurfaceVariant)
                        viewModel.seriesLabels.indices.forEach { index ->
                            OutlinedTextField(
                                value = viewModel.seriesLabels[index],
                                onValueChange = { viewModel.updateSeriesLabel(index, it) },
                                label = { Text("Series ${index + 1}") },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                colors = fieldColors
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { showConfig = false }) { Text("Done") }
                }
            )
        }

        if (showSavedDialog) {
            var saveName by remember { mutableStateOf("") }
            var savedNames by remember { mutableStateOf(DatasetStore.listNames(context)) }
            AlertDialog(
                onDismissRequest = { showSavedDialog = false },
                title = { Text("Saved Datasets") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = saveName,
                                onValueChange = { saveName = it },
                                label = { Text("Dataset name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                enabled = saveName.isNotBlank() && viewModel.dataPoints.isNotEmpty(),
                                onClick = {
                                    if (DatasetStore.save(context, saveName, viewModel.exportCsv())) {
                                        Toast.makeText(context, "Saved '${saveName.trim()}'", Toast.LENGTH_SHORT).show()
                                        saveName = ""
                                        savedNames = DatasetStore.listNames(context)
                                    }
                                }
                            ) {
                                Text("Save")
                            }
                        }
                        HorizontalDivider()
                        if (savedNames.isEmpty()) {
                            Text(
                                "No saved datasets yet. Enter a name above to save your current table.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NocturnalGlass.onSurfaceVariant
                            )
                        } else {
                            savedNames.forEach { name ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val csv = DatasetStore.load(context, name)
                                            if (csv != null && viewModel.importCsv(csv)) {
                                                Toast.makeText(context, "Loaded '$name'", Toast.LENGTH_SHORT).show()
                                                showConfig = false
                                                showSavedDialog = false
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                    IconButton(onClick = {
                                        DatasetStore.delete(context, name)
                                        savedNames = DatasetStore.listNames(context)
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete $name", tint = NocturnalGlass.error)
                                    }
                                }
                                HorizontalDivider(color = NocturnalGlass.outlineVariant.copy(alpha = 0.2f))
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSavedDialog = false }) { Text("Close") }
                }
            )
        }

        editingPoint?.let { point ->
            var editX by remember(point.id) { mutableStateOf(point.x.toString()) }
            val editYs = remember(point.id) {
                mutableStateListOf<String>().apply {
                    repeat(viewModel.numSeries) { i -> add(point.yValues.getOrElse(i) { 0.0 }.toString()) }
                }
            }
            AlertDialog(
                onDismissRequest = { editingPoint = null },
                title = { Text("Edit Data Point") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editX,
                            onValueChange = { editX = it },
                            label = { Text("X (${viewModel.xAxisTitle})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                        editYs.indices.forEach { i ->
                            OutlinedTextField(
                                value = editYs[i],
                                onValueChange = { editYs[i] = it },
                                label = { Text(viewModel.seriesLabels.getOrElse(i) { "Series ${i + 1}" }) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val nx = editX.toDoubleOrNull()
                        if (nx != null) {
                            viewModel.updateDataPoint(point.id, nx, editYs.map { it.toDoubleOrNull() ?: 0.0 })
                        }
                        editingPoint = null
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { editingPoint = null }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun EngineeringGraphView(
    viewModel: EngineeringViewModel,
    modifier: Modifier = Modifier,
    onChartCreated: (LineChart) -> Unit = {}
) {
    val bgColor = NocturnalGlass.surfaceContainerLowest.toArgb()
    val textColor = NocturnalGlass.onSurfaceVariant.toArgb()
    val gridColor = NocturnalGlass.outlineVariant.copy(alpha = 0.5f).toArgb()

    AndroidView(
        factory = { context ->
            LineChart(context).apply {
                description.isEnabled = false
                setTouchEnabled(true)
                setPinchZoom(true)
                legend.isEnabled = true
                legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
                legend.horizontalAlignment = Legend.LegendHorizontalAlignment.RIGHT
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                axisRight.isEnabled = false
                onChartCreated(this)
            }
        },
        modifier = modifier,
        update = { chart ->
            chart.setBackgroundColor(bgColor)
            chart.legend.textColor = textColor
            chart.xAxis.textColor = textColor
            chart.xAxis.gridColor = gridColor
            chart.xAxis.axisLineColor = gridColor
            chart.axisLeft.textColor = textColor
            chart.axisLeft.gridColor = gridColor
            chart.axisLeft.axisLineColor = gridColor

            val dataPoints = viewModel.dataPoints
            val seriesLabels = viewModel.seriesLabels
            if (dataPoints.isEmpty()) {
                chart.clear()
                return@AndroidView
            }
            chart.xAxis.setDrawLabels(true)
            val dataSets = mutableListOf<ILineDataSet>()
            val colors = ColorTemplate.MATERIAL_COLORS.toList()
            val numSeriesInPoints = dataPoints.firstOrNull()?.yValues?.size ?: 0
            for (i in 0 until numSeriesInPoints) {
                val entries = dataPoints.map { point ->
                    Entry(point.x.toFloat(), point.yValues.getOrElse(i) { 0.0 }.toFloat())
                }
                val dataSet = LineDataSet(entries, seriesLabels.getOrElse(i) { "Series ${i + 1}" }).apply {
                    val color = colors[i % colors.size]
                    this.color = color
                    setCircleColor(color)
                    lineWidth = 2f
                    circleRadius = 3f
                    setDrawValues(false)
                }
                dataSets.add(dataSet)
            }
            viewModel.linearFit?.let { fit ->
                val minX = dataPoints.minOf { it.x }
                val maxX = dataPoints.maxOf { it.x }
                val trendEntries = listOf(
                    Entry(minX.toFloat(), fit.predict(minX).toFloat()),
                    Entry(maxX.toFloat(), fit.predict(maxX).toFloat())
                )
                val trendColor = android.graphics.Color.parseColor("#4FDBC8")
                val trendSet = LineDataSet(trendEntries, "Linear Fit (R²=${"%.3f".format(fit.rSquared)})").apply {
                    color = trendColor
                    setDrawCircles(false)
                    lineWidth = 2f
                    enableDashedLine(12f, 8f, 0f)
                    setDrawValues(false)
                }
                dataSets.add(trendSet)
            }
            chart.data = LineData(dataSets)
            chart.notifyDataSetChanged()
            chart.invalidate()
        }
    )
}

fun shareEngineeringCsv(context: Context, viewModel: EngineeringViewModel) {
    try {
        val csvFile = File(context.cacheDir, "engineering_data.csv")
        csvFile.writeText(viewModel.exportCsv())
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Graph Generator Data (${viewModel.xAxisTitle} vs ${viewModel.yAxisTitle})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share CSV Data"))
    } catch (e: Exception) {
        Toast.makeText(context, "CSV export failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun exportEngineeringPdf(context: Context, chart: LineChart, viewModel: EngineeringViewModel) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val jobName = "Engineering Report"
    printManager.print(jobName, object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            callback.onLayoutFinished(
                PrintDocumentInfo.Builder("report.pdf")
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
            val pageWidth = 595
            val pageHeight = 842
            val margin = 28.35f
            val page1Info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = pdfDocument.startPage(page1Info)
            val canvas1 = page1.canvas
            val paint = Paint()
            paint.textSize = 24f
            paint.isFakeBoldText = true
            paint.textAlign = Paint.Align.CENTER
            canvas1.drawText("Engineering Characteristics Report", pageWidth / 2f, margin + 40f, paint)
            val graphWidth = pageWidth - (2 * margin)
            val graphHeight = 500f
            val cw = max(1, chart.width)
            val ch = max(1, chart.height)
            val chartBitmap = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
            chart.draw(Canvas(chartBitmap))
            val scaledGraph = Bitmap.createScaledBitmap(chartBitmap, graphWidth.toInt(), graphHeight.toInt(), true)
            canvas1.drawBitmap(scaledGraph, margin, margin + 80f, paint)
            paint.textAlign = Paint.Align.LEFT
            paint.textSize = 14f
            paint.isFakeBoldText = false
            canvas1.drawText("X-Axis: ${viewModel.xAxisTitle}", margin + 20f, margin + 610f, paint)
            canvas1.drawText("Y-Axis: ${viewModel.yAxisTitle}", margin + 20f, margin + 630f, paint)
            viewModel.linearFit?.let { fit ->
                canvas1.drawText("Linear Fit: ${fit.formatEquation()}", margin + 20f, margin + 655f, paint)
            }
            paint.textSize = 12f
            paint.color = android.graphics.Color.GRAY
            paint.textAlign = Paint.Align.RIGHT
            canvas1.drawText("by Critical_bug", pageWidth - margin, pageHeight - margin, paint)
            pdfDocument.finishPage(page1)

            var dataIndex = 0
            var pageNum = 2
            while (dataIndex < viewModel.dataPoints.size) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas
                var currentY = margin + 40f
                paint.color = android.graphics.Color.BLACK
                paint.textSize = 18f
                paint.isFakeBoldText = true
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText("Numerical Data Table (Cont.)", margin, currentY, paint)
                currentY += 40f
                paint.textSize = 12f
                canvas.drawText("X (${viewModel.xAxisTitle})", margin, currentY, paint)
                viewModel.seriesLabels.forEachIndexed { i, label ->
                    canvas.drawText(label, margin + 120f + (i * 85f), currentY, paint)
                }
                currentY += 10f
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, paint)
                currentY += 25f
                paint.isFakeBoldText = false
                while (dataIndex < viewModel.dataPoints.size && currentY < pageHeight - margin - 20f) {
                    val point = viewModel.dataPoints[dataIndex]
                    canvas.drawText("%.2f".format(point.x), margin, currentY, paint)
                    point.yValues.forEachIndexed { i, y ->
                        canvas.drawText("%.2f".format(y), margin + 120f + (i * 85f), currentY, paint)
                    }
                    currentY += 20f
                    dataIndex++
                }
                pdfDocument.finishPage(page)
                pageNum++
            }
            val fd = destination?.fileDescriptor
            if (fd == null) {
                pdfDocument.close()
                callback?.onWriteFailed("Destination file descriptor was null")
                return
            }
            try {
                FileOutputStream(fd).use { pdfDocument.writeTo(it) }
            } catch (e: IOException) {
                callback?.onWriteFailed(e.toString())
                return
            } finally {
                pdfDocument.close()
            }
            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        }
    }, null)
}
