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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineeringPlotScreen(
    navController: NavController,
    viewModel: EngineeringViewModel = viewModel()
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    val (isDark, toggleTheme) = LocalThemeToggle.current

    var chartInstance by remember { mutableStateOf<LineChart?>(null) }
    var showConfig by remember { mutableStateOf(false) }
    var showSavedDialog by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingPoint by remember { mutableStateOf<EngineeringDataPoint?>(null) }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (text != null && viewModel.importCsv(text)) {
                    Toast.makeText(context, "Imported ${viewModel.dataPoints.size} rows", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not parse CSV data", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "CSV import error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Minimal Floating Top Bar (no redundant back arrow on top-level tab)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Multi-Plot",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassIconButton(
                        icon = if (isDark) ThemeIcons.Sun else ThemeIcons.Moon,
                        contentDescription = "Toggle theme",
                        size = 36.dp,
                        iconSize = 17.dp,
                        onClick = toggleTheme
                    )
                    GlassIconButton(
                        icon = ThemeIcons.Tune,
                        contentDescription = "Configure axes and series",
                        size = 36.dp,
                        iconSize = 17.dp,
                        onClick = { showConfig = true }
                    )
                    GlassIconButton(
                        icon = ThemeIcons.FolderOpen,
                        contentDescription = "Saved datasets",
                        size = 36.dp,
                        iconSize = 17.dp,
                        onClick = { showSavedDialog = true }
                    )
                    GlassIconButton(
                        icon = Icons.Default.Share,
                        contentDescription = "Export PDF",
                        size = 36.dp,
                        iconSize = 17.dp,
                        onClick = { chartInstance?.let { exportEngineeringPdf(context, it, viewModel) } }
                    )
                }
            }

            // Pinned Panoramic Liquid Glass Chart Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(235.dp)
                            .background(lc.surfaceCanvas, RoundedCornerShape(16.dp))
                            .border(1.dp, cs.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .padding(6.dp)
                    ) {
                        if (viewModel.dataPoints.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No points plotted yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .liquidGlass(shape = CircleShape, shadowElevation = 4.dp)
                                            .clickable {
                                                csvImportLauncher.launch(arrayOf("text/*", "application/csv"))
                                            }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text("Import CSV", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(cs.primary, CircleShape)
                                            .clickable {
                                                viewModel.replaceWithScannedData(
                                                    "Current I (A)",
                                                    listOf("Y1", "Y2"),
                                                    listOf(
                                                        EngineeringDataPoint(x = 0.5, yValues = listOf(1.14, 1.08)),
                                                        EngineeringDataPoint(x = 1.0, yValues = listOf(2.16, 2.05)),
                                                        EngineeringDataPoint(x = 1.5, yValues = listOf(3.18, 3.12)),
                                                        EngineeringDataPoint(x = 2.0, yValues = listOf(4.20, 4.10))
                                                    )
                                                )
                                                viewModel.yAxisTitle = "Voltage V (V)"
                                                viewModel.showTrendline = true
                                            }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text("Load Sample", style = MaterialTheme.typography.labelMedium, color = cs.onPrimary)
                                    }
                                }
                            }
                        } else {
                            EngineeringGraphView(
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxSize(),
                                onChartCreated = { chartInstance = it }
                            )
                            // Legend pills inside top-right corner
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                viewModel.seriesLabels.take(3).forEachIndexed { idx, label ->
                                    val bg = when (idx % 3) {
                                        0 -> cs.primaryContainer
                                        1 -> cs.tertiaryContainer
                                        else -> cs.secondaryContainer
                                    }
                                    val fg = when (idx % 3) {
                                        0 -> cs.onPrimaryContainer
                                        1 -> cs.onTertiaryContainer
                                        else -> cs.onSecondaryContainer
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(bg.copy(alpha = 0.85f), CircleShape)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(label, fontSize = 10.sp, color = fg, maxLines = 1)
                                    }
                                }
                                if (viewModel.linearFit != null) {
                                    Box(
                                        modifier = Modifier
                                            .background(cs.secondaryContainer.copy(alpha = 0.85f), CircleShape)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text("Fit", fontSize = 10.sp, color = cs.onSecondaryContainer)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${viewModel.xAxisTitle} vs ${viewModel.yAxisTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Pinch to zoom",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    }
                }
            }

            // Floating Linear Fit Readout Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = CircleShape, shadowElevation = 6.dp)
                    .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = viewModel.linearFit?.formatEquation() ?: "Toggle Linear Fit for regression equation",
                    style = GrapherMono.Small,
                    color = if (viewModel.linearFit != null) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .background(
                            if (viewModel.showTrendline) cs.secondary else cs.surfaceContainer,
                            CircleShape
                        )
                        .clickable { viewModel.showTrendline = !viewModel.showTrendline }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Linear Fit",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (viewModel.showTrendline) cs.onSecondary else cs.onSurface
                    )
                }
            }

            // Scrollable glass pill action strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlotActionPill("Import CSV", cs.onSurface) {
                    csvImportLauncher.launch(arrayOf("text/*", "application/csv"))
                }
                PlotActionPill("Share CSV", cs.onSurface) {
                    if (viewModel.dataPoints.isEmpty()) {
                        Toast.makeText(context, "Add data points before exporting CSV", Toast.LENGTH_SHORT).show()
                    } else {
                        shareEngineeringCsv(context, viewModel)
                    }
                }
                PlotActionPill("Save Dataset", cs.onSurface) {
                    showSavedDialog = true
                }
                if (viewModel.dataPoints.isNotEmpty()) {
                    PlotActionPill("Clear", cs.error) {
                        viewModel.clearAllPoints()
                    }
                }
            }

            // Lower Floating Frosted Sheet with Tabular Monospace Data Table
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "X",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                        viewModel.seriesLabels.forEachIndexed { i, label ->
                            val color = when (i % 3) {
                                0 -> cs.primary
                                1 -> cs.tertiary
                                else -> cs.secondary
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = color,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.width(72.dp))
                    }
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.3f))

                    if (viewModel.dataPoints.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tap + Add to enter coordinates",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(viewModel.dataPoints, key = { it.id }) { point ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingPoint = point }
                                        .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "%.2f".format(point.x),
                                        style = GrapherMono.Medium,
                                        color = cs.onSurface,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                    point.yValues.forEach { y ->
                                        Text(
                                            text = "%.2f".format(y),
                                            style = GrapherMono.Medium,
                                            color = cs.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { editingPoint = point },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Edit",
                                                tint = cs.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.removeDataPoint(point) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = cs.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = cs.outline.copy(alpha = 0.2f))
                            }
                            item { Spacer(Modifier.height(64.dp)) }
                        }
                    }
                }
            }
        }

        // Glowing Liquid-Primary Floating "+ Add" capsule anchored above nav dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 104.dp)
                .shadow(14.dp, CircleShape, ambientColor = lc.primaryGlow, spotColor = lc.primaryGlow)
                .background(cs.primary, CircleShape)
                .clickable { showAddSheet = true }
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(18.dp))
                Text("Add", style = MaterialTheme.typography.labelLarge, color = cs.onPrimary)
            }
        }
    }

    // Liquid Glass Bottom Sheet for Adding a Data Point
    if (showAddSheet) {
        var newX by remember { mutableStateOf("") }
        val newYs = remember(viewModel.numSeries) {
            mutableStateListOf<String>().apply { repeat(viewModel.numSeries) { add("") } }
        }
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cs.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Add Data Point", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newX,
                        onValueChange = { newX = it },
                        label = { Text("X") },
                        textStyle = GrapherMono.Medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    newYs.indices.forEach { i ->
                        OutlinedTextField(
                            value = newYs[i],
                            onValueChange = { newYs[i] = it },
                            label = { Text(viewModel.seriesLabels.getOrElse(i) { "Y${i + 1}" }) },
                            textStyle = GrapherMono.Medium,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Button(
                    onClick = {
                        val x = newX.toDoubleOrNull()
                        if (x != null) {
                            viewModel.addDataPoint(x, newYs.map { it.toDoubleOrNull() ?: 0.0 })
                            showAddSheet = false
                        } else {
                            Toast.makeText(context, "Enter a valid number for X", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Point", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showConfig) {
        AlertDialog(
            onDismissRequest = { showConfig = false },
            containerColor = cs.surface,
            title = { Text("Configure Plot") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = viewModel.xAxisTitle,
                        onValueChange = { viewModel.xAxisTitle = it },
                        label = { Text("X-Axis Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = viewModel.yAxisTitle,
                        onValueChange = { viewModel.yAxisTitle = it },
                        label = { Text("Y-Axis Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("Y-Series: ${viewModel.numSeries}", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Slider(
                        value = viewModel.numSeries.toFloat(),
                        onValueChange = { viewModel.configureSeries(it.toInt()) },
                        valueRange = 1f..5f,
                        steps = 3
                    )
                    viewModel.seriesLabels.indices.forEach { index ->
                        OutlinedTextField(
                            value = viewModel.seriesLabels[index],
                            onValueChange = { viewModel.updateSeriesLabel(index, it) },
                            label = { Text("Series ${index + 1}") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showConfig = false }, shape = CircleShape) { Text("Done") }
            }
        )
    }

    if (showSavedDialog) {
        var saveName by remember { mutableStateOf("") }
        var savedNames by remember { mutableStateOf(DatasetStore.listNames(context)) }
        AlertDialog(
            onDismissRequest = { showSavedDialog = false },
            containerColor = cs.surface,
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
                            shape = CircleShape,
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
                            color = cs.onSurfaceVariant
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
                                            showSavedDialog = false
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                IconButton(onClick = {
                                    DatasetStore.delete(context, name)
                                    savedNames = DatasetStore.listNames(context)
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete $name", tint = cs.error)
                                }
                            }
                            HorizontalDivider(color = cs.outline.copy(alpha = 0.2f))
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
            containerColor = cs.surface,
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
                        textStyle = GrapherMono.Medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    editYs.indices.forEach { i ->
                        OutlinedTextField(
                            value = editYs[i],
                            onValueChange = { editYs[i] = it },
                            label = { Text(viewModel.seriesLabels.getOrElse(i) { "Series ${i + 1}" }) },
                            textStyle = GrapherMono.Medium,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    onClick = {
                        val nx = editX.toDoubleOrNull()
                        if (nx != null) {
                            viewModel.updateDataPoint(point.id, nx, editYs.map { it.toDoubleOrNull() ?: 0.0 })
                        }
                        editingPoint = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingPoint = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PlotActionPill(label: String, textColor: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .liquidGlass(shape = CircleShape, shadowElevation = 4.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun EngineeringGraphView(
    viewModel: EngineeringViewModel,
    modifier: Modifier = Modifier,
    onChartCreated: (LineChart) -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    val bgColor = lc.surfaceCanvas.toArgb()
    val textColor = cs.onSurfaceVariant.toArgb()
    val gridColor = cs.outline.copy(alpha = 0.45f).toArgb()
    val seriesColors = listOf(
        cs.primary.toArgb(),
        cs.tertiary.toArgb(),
        cs.secondary.toArgb(),
        cs.error.toArgb(),
        Color(0xFFFCD34D).toArgb()
    )
    val fitColor = cs.secondary.toArgb()

    AndroidView(
        factory = { context ->
            LineChart(context).apply {
                description.isEnabled = false
                setTouchEnabled(true)
                setPinchZoom(true)
                legend.isEnabled = false
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                xAxis.enableGridDashedLine(6f, 6f, 0f)
                axisLeft.enableGridDashedLine(6f, 6f, 0f)
                axisRight.isEnabled = false
                onChartCreated(this)
            }
        },
        modifier = modifier,
        update = { chart ->
            chart.setBackgroundColor(bgColor)
            chart.xAxis.textColor = textColor
            chart.xAxis.gridColor = gridColor
            chart.xAxis.axisLineColor = textColor
            chart.axisLeft.textColor = textColor
            chart.axisLeft.gridColor = gridColor
            chart.axisLeft.axisLineColor = textColor

            val dataPoints = viewModel.dataPoints
            val seriesLabels = viewModel.seriesLabels
            if (dataPoints.isEmpty()) {
                chart.clear()
                return@AndroidView
            }
            val dataSets = mutableListOf<ILineDataSet>()
            val numSeriesInPoints = dataPoints.firstOrNull()?.yValues?.size ?: 0
            for (i in 0 until numSeriesInPoints) {
                val entries = dataPoints.map { point ->
                    Entry(point.x.toFloat(), point.yValues.getOrElse(i) { 0.0 }.toFloat())
                }
                val color = seriesColors[i % seriesColors.size]
                val dataSet = LineDataSet(entries, seriesLabels.getOrElse(i) { "Series ${i + 1}" }).apply {
                    this.color = color
                    setCircleColor(color)
                    lineWidth = 2.4f
                    circleRadius = 3.5f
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
                val trendSet = LineDataSet(trendEntries, "Linear Fit").apply {
                    color = fitColor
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
            canvas1.drawText("by Critical Bug", pageWidth - margin, pageHeight - margin, paint)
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
