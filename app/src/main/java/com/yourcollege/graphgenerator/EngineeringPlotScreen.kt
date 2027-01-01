package com.yourcollege.graphgenerator

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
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
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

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

    var showConfig by remember { mutableStateOf(false) }
    var showSavedDialog by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showOverlayDialog by remember { mutableStateOf(false) }
    var editingPoint by remember { mutableStateOf<EngineeringDataPoint?>(null) }
    var selectedReadout by remember { mutableStateOf<String?>(null) }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                val res = text?.let { DatasetStore.importBackupJson(context, it) }
                if (res != null) {
                    Toast.makeText(context, "Restored ${res.first} dataset(s) & ${res.second} score(s)", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Invalid backup JSON file", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Restore failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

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
                        icon = ThemeIcons.Share,
                        contentDescription = "Share PDF Report",
                        size = 36.dp,
                        iconSize = 17.dp,
                        onClick = { PdfReportExporter.shareEngineeringPdf(context, viewModel) }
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
                                onPointSelected = { readout -> selectedReadout = readout }
                            )
                            selectedReadout?.let { readout ->
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .background(lc.glassFillStrong.copy(alpha = 0.92f), CircleShape)
                                        .border(1.dp, cs.primary.copy(alpha = 0.5f), CircleShape)
                                        .clickable { selectedReadout = null }
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = readout,
                                        style = GrapherMono.Small,
                                        fontSize = 10.sp,
                                        color = cs.onSurface
                                    )
                                }
                            }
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
                                viewModel.activeFit?.let { fit ->
                                    Box(
                                        modifier = Modifier
                                            .background(cs.secondaryContainer.copy(alpha = 0.85f), CircleShape)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(fit.type.shortLabel, fontSize = 10.sp, color = cs.onSecondaryContainer)
                                    }
                                }
                                if (viewModel.overlayPoints.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .background(cs.tertiaryContainer.copy(alpha = 0.85f), CircleShape)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text("Theory", fontSize = 10.sp, color = cs.onTertiaryContainer)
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

            // Floating Curve Fit Readout Pill
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(shape = CircleShape, shadowElevation = 6.dp)
                        .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = viewModel.activeFit?.let { "${it.type.shortLabel}: ${it.formatEquation()}" }
                            ?: "Enable Curve Fit for regression model",
                        style = GrapherMono.Small,
                        color = if (viewModel.activeFit != null) cs.onSurface else cs.onSurfaceVariant,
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
                            text = if (viewModel.showTrendline) viewModel.fitMode.label else "Fit",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (viewModel.showTrendline) cs.onSecondary else cs.onSurface
                        )
                    }
                }

                if (viewModel.showTrendline) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EngineeringAnalytics.FitMode.entries.forEach { mode ->
                            val selected = viewModel.fitMode == mode
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (selected) cs.primary else lc.glassFill,
                                        CircleShape
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) Color.Transparent else cs.outline.copy(alpha = 0.35f),
                                        CircleShape
                                    )
                                    .clickable { viewModel.fitMode = mode }
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant
                                )
                            }
                        }
                        if (viewModel.numSeries > 1) {
                            Spacer(Modifier.width(4.dp))
                            viewModel.seriesLabels.forEachIndexed { idx, lbl ->
                                val active = viewModel.safeFitSeriesIndex == idx
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (active) cs.tertiaryContainer else lc.glassFillSoft,
                                            CircleShape
                                        )
                                        .border(
                                            1.dp,
                                            if (active) cs.tertiary.copy(alpha = 0.6f) else cs.outline.copy(alpha = 0.25f),
                                            CircleShape
                                        )
                                        .clickable { viewModel.fitSeriesIndex = idx }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) cs.onTertiaryContainer else cs.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (viewModel.fitMode == EngineeringAnalytics.FitMode.POLY) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Degree ${viewModel.polyDegree}",
                                style = GrapherMono.Small,
                                fontSize = 11.sp,
                                color = cs.onSurfaceVariant
                            )
                            Slider(
                                value = viewModel.polyDegree.toFloat(),
                                onValueChange = { viewModel.polyDegree = it.toInt().coerceIn(2, 5) },
                                valueRange = 2f..5f,
                                steps = 2,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                            )
                        }
                    }
                }
            }

            // Scrollable glass pill action strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlotActionPill(
                    label = if (viewModel.logScaleY) "Log Y ●" else "Log Y",
                    textColor = if (viewModel.logScaleY) cs.secondary else cs.onSurface
                ) {
                    viewModel.logScaleY = !viewModel.logScaleY
                    if (viewModel.logScaleY) viewModel.showResiduals = false
                }
                if (viewModel.activeFit != null) {
                    PlotActionPill(
                        label = if (viewModel.showResiduals) "Residuals ●" else "Residuals",
                        textColor = if (viewModel.showResiduals) cs.primary else cs.onSurface
                    ) {
                        viewModel.showResiduals = !viewModel.showResiduals
                        if (viewModel.showResiduals) viewModel.logScaleY = false
                    }
                }
                PlotActionPill(
                    label = if (viewModel.showEquationOverlay && viewModel.equationOverlay.isNotBlank()) {
                        "Theory: ${viewModel.equationOverlay}"
                    } else {
                        "Theory y=f(x)"
                    },
                    textColor = if (viewModel.showEquationOverlay && viewModel.equationOverlay.isNotBlank()) {
                        cs.tertiary
                    } else {
                        cs.onSurface
                    }
                ) {
                    showOverlayDialog = true
                }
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
                        selectedReadout = null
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
                                                ThemeIcons.Edit,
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
                                                ThemeIcons.Delete,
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
                Icon(ThemeIcons.Add, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(18.dp))
                Text("Add", style = MaterialTheme.typography.labelLarge, color = cs.onPrimary)
            }
        }
    }

    // Unified Liquid Glass "Add Data Point" Popup
    if (showAddSheet) {
        var newX by remember { mutableStateOf("") }
        val newYs = remember(viewModel.numSeries) {
            mutableStateListOf<String>().apply { repeat(viewModel.numSeries) { add("") } }
        }
        GlassDialogOverlay(
            visible = true,
            title = "Add Data Point",
            onDismiss = { showAddSheet = false },
            actions = {
                TextButton(onClick = { showAddSheet = false }) { Text("Cancel") }
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    onClick = {
                        val x = newX.toDoubleOrNull()
                        if (x != null) {
                            viewModel.addDataPoint(x, newYs.map { it.toDoubleOrNull() ?: 0.0 })
                            showAddSheet = false
                        } else {
                            Toast.makeText(context, "Enter a valid number for X", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) { Text("Save") }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassInputField(
                    label = "X (${viewModel.xAxisTitle})",
                    value = newX,
                    onValueChange = { newX = it },
                    keyboardType = KeyboardType.Decimal,
                    placeholder = "0.00"
                )
                // Compact 2-column grid for Y-series
                val yIndices = newYs.indices.toList().chunked(2)
                yIndices.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { i ->
                            val lblColor = when (i % 3) {
                                0 -> cs.primary
                                1 -> cs.tertiary
                                else -> cs.secondary
                            }
                            GlassInputField(
                                label = viewModel.seriesLabels.getOrElse(i) { "Y${i + 1}" },
                                value = newYs[i],
                                onValueChange = { newYs[i] = it },
                                keyboardType = KeyboardType.Decimal,
                                labelColor = lblColor,
                                placeholder = "0.00",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // Unified Liquid Glass "Configure Plot" Popup
    if (showConfig) {
        GlassDialogOverlay(
            visible = true,
            title = "Configure Plot",
            onDismiss = { showConfig = false },
            actions = {
                Button(onClick = { showConfig = false }, shape = CircleShape) { Text("Done") }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassInputField(
                        label = "X-Axis Title",
                        value = viewModel.xAxisTitle,
                        onValueChange = { viewModel.xAxisTitle = it },
                        monospace = false,
                        modifier = Modifier.weight(1f)
                    )
                    GlassInputField(
                        label = "Y-Axis Title",
                        value = viewModel.yAxisTitle,
                        onValueChange = { viewModel.yAxisTitle = it },
                        monospace = false,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Y-Series: ${viewModel.numSeries}", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Slider(
                    value = viewModel.numSeries.toFloat(),
                    onValueChange = { viewModel.configureSeries(it.toInt()) },
                    valueRange = 1f..5f,
                    steps = 3
                )
                viewModel.seriesLabels.indices.toList().chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { index ->
                            GlassInputField(
                                label = "Series ${index + 1}",
                                value = viewModel.seriesLabels[index],
                                onValueChange = { viewModel.updateSeriesLabel(index, it) },
                                monospace = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // Unified Liquid Glass "Saved Datasets" Popup with search, tags & JSON backup/restore
    if (showSavedDialog) {
        var saveName by remember { mutableStateOf("") }
        var saveTag by remember { mutableStateOf("") }
        var searchQuery by remember { mutableStateOf("") }
        var refreshKey by remember { mutableStateOf(0) }
        val records = remember(searchQuery, refreshKey) {
            DatasetStore.listRecords(context, searchQuery)
        }
        val fmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

        GlassDialogOverlay(
            visible = true,
            title = "Saved Datasets",
            onDismiss = { showSavedDialog = false },
            actions = {
                TextButton(onClick = {
                    backupImportLauncher.launch(arrayOf("application/json", "text/*"))
                    showSavedDialog = false
                }) { Text("Restore") }
                TextButton(onClick = {
                    shareBackupJson(context)
                }) { Text("Backup") }
                TextButton(onClick = { showSavedDialog = false }) { Text("Close") }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassInputField(
                        label = "Dataset name",
                        value = saveName,
                        onValueChange = { saveName = it },
                        monospace = false,
                        placeholder = "Ohm's Law Lab",
                        modifier = Modifier.weight(1.3f)
                    )
                    GlassInputField(
                        label = "Tag",
                        value = saveTag,
                        onValueChange = { saveTag = it },
                        monospace = false,
                        placeholder = "Lab",
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Button(
                    enabled = saveName.isNotBlank() && viewModel.dataPoints.isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (DatasetStore.save(context, saveName, viewModel.exportCsv(), saveTag)) {
                            Toast.makeText(context, "Saved '${saveName.trim()}'", Toast.LENGTH_SHORT).show()
                            saveName = ""
                            saveTag = ""
                            refreshKey++
                        }
                    }
                ) {
                    Text("Save Current Dataset")
                }
                HorizontalDivider(color = cs.outline.copy(alpha = 0.25f))
                GlassInputField(
                    label = "Search datasets or tags",
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    monospace = false,
                    placeholder = "Filter…"
                )
                if (records.isEmpty()) {
                    Text(
                        if (searchQuery.isBlank()) "No saved datasets yet." else "No datasets match '$searchQuery'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                } else {
                    records.forEach { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (viewModel.importCsv(rec.csv)) {
                                        Toast.makeText(context, "Loaded '${rec.name}'", Toast.LENGTH_SHORT).show()
                                        showSavedDialog = false
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(rec.name, fontWeight = FontWeight.Medium, color = cs.onSurface)
                                    if (rec.tag.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .background(cs.primaryContainer.copy(alpha = 0.7f), CircleShape)
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(rec.tag, fontSize = 9.sp, color = cs.onPrimaryContainer)
                                        }
                                    }
                                }
                                if (rec.updatedAt > 0L) {
                                    Text(
                                        text = fmt.format(Date(rec.updatedAt)),
                                        style = GrapherMono.Small,
                                        fontSize = 10.sp,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = {
                                DatasetStore.delete(context, rec.name)
                                refreshKey++
                            }) {
                                Icon(ThemeIcons.Delete, contentDescription = "Delete ${rec.name}", tint = cs.error, modifier = Modifier.size(18.dp))
                            }
                        }
                        HorizontalDivider(color = cs.outline.copy(alpha = 0.2f))
                    }
                }
            }
        }
    }

    // Unified Liquid Glass "Theory Equation Overlay" Popup
    if (showOverlayDialog) {
        var draftEq by remember { mutableStateOf(viewModel.equationOverlay) }
        GlassDialogOverlay(
            visible = true,
            title = "Theory vs. Experiment",
            onDismiss = { showOverlayDialog = false },
            actions = {
                if (viewModel.showEquationOverlay || viewModel.equationOverlay.isNotBlank()) {
                    TextButton(onClick = {
                        viewModel.equationOverlay = ""
                        viewModel.showEquationOverlay = false
                        showOverlayDialog = false
                    }) { Text("Clear", color = cs.error) }
                }
                TextButton(onClick = { showOverlayDialog = false }) { Text("Cancel") }
                Button(
                    shape = CircleShape,
                    onClick = {
                        val trimmed = draftEq.trim()
                        if (trimmed.isEmpty()) {
                            viewModel.equationOverlay = ""
                            viewModel.showEquationOverlay = false
                            showOverlayDialog = false
                        } else {
                            val check = MathEngine.trySample(trimmed, 0.5, 2.0, 8)
                            if (check.valid) {
                                viewModel.equationOverlay = trimmed
                                viewModel.showEquationOverlay = true
                                showOverlayDialog = false
                            } else {
                                Toast.makeText(context, check.error ?: "Invalid equation", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) { Text("Overlay") }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter a theoretical curve y = f(x) to compare against your measured points (e.g. 2*x + 0.1 or exp(-x)).",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                GlassInputField(
                    label = "y = f(x)",
                    value = draftEq,
                    onValueChange = { draftEq = it },
                    placeholder = "2*x",
                    labelColor = cs.tertiary
                )
            }
        }
    }

    // Unified Liquid Glass "Edit Data Point" Popup
    editingPoint?.let { point ->
        var editX by remember(point.id) { mutableStateOf(point.x.toString()) }
        val editYs = remember(point.id) {
            mutableStateListOf<String>().apply {
                repeat(viewModel.numSeries) { i -> add(point.yValues.getOrElse(i) { 0.0 }.toString()) }
            }
        }
        GlassDialogOverlay(
            visible = true,
            title = "Edit Data Point",
            onDismiss = { editingPoint = null },
            actions = {
                TextButton(onClick = { editingPoint = null }) { Text("Cancel") }
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    onClick = {
                        val nx = editX.toDoubleOrNull()
                        if (nx != null) {
                            viewModel.updateDataPoint(point.id, nx, editYs.map { it.toDoubleOrNull() ?: 0.0 })
                        }
                        editingPoint = null
                    }
                ) { Text("Save") }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassInputField(
                    label = "X (${viewModel.xAxisTitle})",
                    value = editX,
                    onValueChange = { editX = it },
                    keyboardType = KeyboardType.Decimal
                )
                // Compact 2-column grid for Y-series
                editYs.indices.toList().chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { i ->
                            val lblColor = when (i % 3) {
                                0 -> cs.primary
                                1 -> cs.tertiary
                                else -> cs.secondary
                            }
                            GlassInputField(
                                label = viewModel.seriesLabels.getOrElse(i) { "Series ${i + 1}" },
                                value = editYs[i],
                                onValueChange = { editYs[i] = it },
                                keyboardType = KeyboardType.Decimal,
                                labelColor = lblColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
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
    onChartCreated: (LineChart) -> Unit = {},
    onPointSelected: (String?) -> Unit = {}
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
    val theoryColor = cs.tertiary.toArgb()
    val zeroLineColor = cs.onSurfaceVariant.copy(alpha = 0.7f).toArgb()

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

            val isResidualMode = viewModel.showResiduals && viewModel.activeFit != null
            val isLogY = viewModel.logScaleY && !isResidualMode

            chart.axisLeft.valueFormatter = if (isLogY) {
                object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        val real = 10.0.pow(value.toDouble())
                        return if (real >= 100.0 || real < 0.01) "%.2g".format(real) else "%.2f".format(real)
                    }
                }
            } else {
                null
            }

            chart.setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                override fun onValueSelected(e: Entry?, h: Highlight?) {
                    if (e == null) {
                        onPointSelected(null)
                        return
                    }
                    val dsLabel = h?.dataSetIndex?.let { idx -> chart.data?.getDataSetByIndex(idx)?.label }
                    val xStr = "%.3f".format(e.x)
                    val yDisplay = if (isLogY) 10.0.pow(e.y.toDouble()) else e.y.toDouble()
                    val yStr = "%.3f".format(yDisplay)
                    val base = if (!dsLabel.isNullOrBlank()) "$dsLabel · ($xStr, $yStr)" else "($xStr, $yStr)"
                    val fit = viewModel.activeFit
                    if (!isResidualMode && fit != null && !isLogY) {
                        val pred = fit.predict(e.x.toDouble())
                        if (pred.isFinite()) {
                            val res = e.y - pred
                            onPointSelected("$base  Δ=${"%.3f".format(res)}")
                            return
                        }
                    }
                    onPointSelected(base)
                }

                override fun onNothingSelected() {
                    onPointSelected(null)
                }
            })

            val dataSets = mutableListOf<ILineDataSet>()

            if (isResidualMode) {
                val res = viewModel.residualPoints
                if (res.isNotEmpty()) {
                    val minX = res.minOf { it.first }
                    val maxX = res.maxOf { it.first }
                    val zeroSet = LineDataSet(
                        listOf(Entry(minX.toFloat(), 0f), Entry(maxX.toFloat(), 0f)),
                        "y=0"
                    ).apply {
                        color = zeroLineColor
                        setDrawCircles(false)
                        lineWidth = 1.4f
                        enableDashedLine(8f, 6f, 0f)
                        setDrawValues(false)
                    }
                    val resEntries = res.map { Entry(it.first.toFloat(), it.second.toFloat()) }
                    val resSet = LineDataSet(resEntries, "Residual Δy").apply {
                        color = seriesColors[0]
                        setCircleColor(fitColor)
                        lineWidth = 1.8f
                        circleRadius = 4f
                        setDrawValues(false)
                    }
                    dataSets.add(zeroSet)
                    dataSets.add(resSet)
                }
            } else {
                val numSeriesInPoints = dataPoints.firstOrNull()?.yValues?.size ?: 0
                for (i in 0 until numSeriesInPoints) {
                    val entries = dataPoints.mapNotNull { point ->
                        val rawY = point.yValues.getOrElse(i) { 0.0 }
                        val y = if (isLogY) {
                            if (rawY > 0.0) log10(rawY) else return@mapNotNull null
                        } else {
                            rawY
                        }
                        if (y.isFinite()) Entry(point.x.toFloat(), y.toFloat()) else null
                    }
                    if (entries.isEmpty()) continue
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
                viewModel.activeFit?.let { fit ->
                    val minX = dataPoints.minOf { it.x }
                    val maxX = dataPoints.maxOf { it.x }
                    if (maxX - minX > 1e-9) {
                        val sampleSteps = if (fit.type == EngineeringAnalytics.CurveFitType.LINEAR) 1 else 60
                        val trendEntries = (0..sampleSteps).mapNotNull { idx ->
                            val x = minX + (maxX - minX) * idx / sampleSteps
                            val rawY = fit.predict(x)
                            val y = if (isLogY) {
                                if (rawY > 0.0) log10(rawY) else return@mapNotNull null
                            } else {
                                rawY
                            }
                            if (y.isFinite()) Entry(x.toFloat(), y.toFloat()) else null
                        }
                        if (trendEntries.size >= 2) {
                            val trendSet = LineDataSet(trendEntries, "${fit.type.shortLabel} Fit").apply {
                                color = fitColor
                                setDrawCircles(false)
                                lineWidth = 2f
                                enableDashedLine(12f, 8f, 0f)
                                setDrawValues(false)
                            }
                            dataSets.add(trendSet)
                        }
                    }
                }
                val theoryPts = viewModel.overlayPoints
                if (theoryPts.size >= 2) {
                    val theoryEntries = theoryPts.mapNotNull { p ->
                        val y = if (isLogY) {
                            if (p.y > 0.0) log10(p.y) else return@mapNotNull null
                        } else {
                            p.y
                        }
                        if (y.isFinite()) Entry(p.x.toFloat(), y.toFloat()) else null
                    }
                    if (theoryEntries.size >= 2) {
                        val theorySet = LineDataSet(theoryEntries, "Theory").apply {
                            color = theoryColor
                            setDrawCircles(false)
                            lineWidth = 2f
                            enableDashedLine(6f, 6f, 0f)
                            setDrawValues(false)
                        }
                        dataSets.add(theorySet)
                    }
                }
            }
            if (dataSets.isEmpty()) {
                chart.clear()
            } else {
                chart.data = LineData(dataSets)
                chart.notifyDataSetChanged()
                chart.invalidate()
            }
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
            putExtra(Intent.EXTRA_SUBJECT, "Grapher Data (${viewModel.xAxisTitle} vs ${viewModel.yAxisTitle})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share CSV Data"))
    } catch (e: Exception) {
        Toast.makeText(context, "CSV export failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun shareBackupJson(context: Context) {
    try {
        val json = DatasetStore.exportBackupJson(context)
        val file = File(context.cacheDir, "grapher_backup.json")
        file.writeText(json)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Grapher Backup (Datasets & High Scores)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export Grapher Backup"))
    } catch (e: Exception) {
        Toast.makeText(context, "Backup failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
