package com.yourcollege.graphgenerator

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.view.Surface
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class ScanViewModel : ViewModel() {
    val parsedPoints = mutableStateListOf<DataPoint>()
    val editableRows = mutableStateListOf<EngineeringDataPoint>()
    val seriesLabels = mutableStateListOf<String>()
    var xAxisTitle by mutableStateOf("X Axis")
        private set
    var parsedTable by mutableStateOf<TableParser.ParsedTable?>(null)
        private set
    var liveCells by mutableStateOf<List<TableParser.ParsedCell>>(emptyList())
        private set
    var isParsing by mutableStateOf(false)
        private set
    var isFrozen by mutableStateOf(false)
    var torchOn by mutableStateOf(false)
    var statusMessage by mutableStateOf("Align a numeric table to the camera")
        private set

    private val stabilizer = TableParser.Stabilizer(requiredFrames = 3)
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private fun applyTable(table: TableParser.ParsedTable) {
        parsedTable = table
        val (xTitle, labels, engPoints) = table.toEngineeringPayload()
        xAxisTitle = xTitle
        seriesLabels.clear()
        seriesLabels.addAll(labels)
        editableRows.clear()
        editableRows.addAll(engPoints)
        parsedPoints.clear()
        parsedPoints.addAll(engPoints.map { DataPoint(id = it.id, x = it.x, y = it.yValues.firstOrNull() ?: 0.0) })
    }

    fun clearPoints() {
        stabilizer.reset()
        parsedTable = null
        liveCells = emptyList()
        seriesLabels.clear()
        editableRows.clear()
        parsedPoints.clear()
        xAxisTitle = "X Axis"
        statusMessage = "Align a numeric table to the camera"
    }

    fun toggleFreeze() {
        isFrozen = !isFrozen
        statusMessage = if (isFrozen) "Frame frozen — tap any row to edit" else "Live scanning resumed"
    }

    fun updatePoint(id: String, newX: Double, newY: Double) {
        updateRow(id, newX, listOf(newY))
    }

    fun updateRow(id: String, newX: Double, newYs: List<Double>) {
        val idx = editableRows.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val count = seriesLabels.size.coerceAtLeast(1)
            val safeYs = List(count) { i -> newYs.getOrElse(i) { 0.0 } }
            editableRows[idx] = EngineeringDataPoint(id = id, x = newX, yValues = safeYs)
            val pIdx = parsedPoints.indexOfFirst { it.id == id }
            if (pIdx >= 0) parsedPoints[pIdx] = DataPoint(id = id, x = newX, y = safeYs.firstOrNull() ?: 0.0)
        }
    }

    fun removePoint(id: String) {
        editableRows.removeAll { it.id == id }
        parsedPoints.removeAll { it.id == id }
    }

    fun recognizeLive(
        image: InputImage,
        frameWidth: Int,
        frameHeight: Int,
        onDone: () -> Unit
    ) {
        if (isFrozen) {
            onDone()
            return
        }
        isParsing = true
        recognizer.process(image)
            .addOnSuccessListener { text ->
                val table = TableParser.parse(text, frameWidth, frameHeight)
                liveCells = table?.cells?.flatten()?.filterNotNull().orEmpty()
                val stable = stabilizer.push(table)
                if (stable != null) {
                    applyTable(stable)
                    val seriesNote = if (seriesLabels.size > 1) " (${seriesLabels.size} Y-series)" else ""
                    statusMessage = "Captured ${editableRows.size} row(s)$seriesNote — Freeze or Send"
                } else if (editableRows.isEmpty()) {
                    statusMessage = if (table != null && table.rowCount > 0) {
                        "Hold steady… detecting ${table.gridSignature} table"
                    } else {
                        "Align a numeric table to the camera"
                    }
                }
            }
            .addOnFailureListener { statusMessage = "OCR failed — try better lighting" }
            .addOnCompleteListener {
                isParsing = false
                onDone()
            }
    }

    fun recognizeStatic(image: InputImage, frameWidth: Int, frameHeight: Int) {
        isParsing = true
        isFrozen = true
        statusMessage = "Analyzing selected image…"
        recognizer.process(image)
            .addOnSuccessListener { text ->
                val table = TableParser.parse(text, frameWidth, frameHeight)
                liveCells = table?.cells?.flatten()?.filterNotNull().orEmpty()
                if (table != null && table.dataPoints.isNotEmpty()) {
                    applyTable(table)
                    val seriesNote = if (seriesLabels.size > 1) " (${seriesLabels.size} Y-series)" else ""
                    statusMessage = "Extracted ${editableRows.size} row(s)$seriesNote from image"
                } else {
                    statusMessage = "No numeric table found in image"
                }
            }
            .addOnFailureListener { statusMessage = "Could not read image: ${it.message}" }
            .addOnCompleteListener { isParsing = false }
    }

    fun buildEngineeringPayload(): Triple<String, List<String>, List<EngineeringDataPoint>> {
        val labels = if (seriesLabels.isNotEmpty()) seriesLabels.toList() else listOf("Scanned Y")
        return Triple(xAxisTitle, labels, editableRows.toList())
    }

    fun exportCsv(): String {
        val labels = if (seriesLabels.isNotEmpty()) seriesLabels.toList() else listOf("Scanned Y")
        return EngineeringAnalytics.toCsv(xAxisTitle, labels, editableRows.toList())
    }

    override fun onCleared() {
        super.onCleared()
        recognizer.close()
    }
}

@Composable
fun ScanScreen(
    navController: NavController,
    engineeringViewModel: EngineeringViewModel,
    viewModel: ScanViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    val (isDark, toggleTheme) = LocalThemeToggle.current

    val bgExecutor = remember { Executors.newSingleThreadExecutor() }
    var hasPermission by remember { mutableStateOf(false) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var editingRow by remember { mutableStateOf<EngineeringDataPoint?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasPermission = granted }
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val inputImage = InputImage.fromFilePath(context, uri)
                viewModel.recognizeStatic(inputImage, inputImage.width, inputImage.height)
            } catch (e: Exception) {
                Toast.makeText(context, "Unable to open image: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(bgExecutor) {
        onDispose { bgExecutor.shutdown() }
    }

    LaunchedEffect(viewModel.torchOn, boundCamera) {
        boundCamera?.cameraControl?.enableTorch(viewModel.torchOn)
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            hasPermission = true
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(hasPermission, previewView) {
        if (!hasPermission || previewView == null) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val pv = previewView ?: run {
                    providerFuture.cancel(false)
                    return@addListener
                }
                val cameraProvider = providerFuture.get()
                val preview = Preview.Builder().build()
                    .also { it.setSurfaceProvider(pv.surfaceProvider) }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setTargetRotation(pv.display?.rotation ?: Surface.ROTATION_0)
                    .build()

                val analyzing = AtomicBoolean(false)
                analysis.setAnalyzer(bgExecutor) { proxy ->
                    if (!analyzing.compareAndSet(false, true)) {
                        proxy.close()
                        return@setAnalyzer
                    }
                    val mediaImage = proxy.image
                    if (mediaImage == null) {
                        proxy.close()
                        analyzing.set(false)
                        return@setAnalyzer
                    }
                    val image = InputImage.fromMediaImage(mediaImage, proxy.imageInfo.rotationDegrees)
                    viewModel.recognizeLive(image, proxy.width, proxy.height) {
                        proxy.close()
                        analyzing.set(false)
                    }
                }

                cameraProvider.unbindAll()
                boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            } catch (e: Exception) {
                Toast.makeText(context, "Camera error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Minimal Floating Header + LIVE/FROZEN status pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Scan Data",
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onBackground
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeColor = if (viewModel.isFrozen) cs.secondary else cs.error
                Row(
                    modifier = Modifier
                        .liquidGlass(shape = CircleShape, shadowElevation = 4.dp)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(7.dp).background(badgeColor, CircleShape))
                    Text(
                        text = if (viewModel.isFrozen) "FROZEN" else "LIVE",
                        style = GrapherMono.Small,
                        fontSize = 11.sp,
                        color = cs.onSurface
                    )
                }
                if (viewModel.parsedPoints.isNotEmpty()) {
                    GlassIconButton(
                        icon = ThemeIcons.Delete,
                        contentDescription = "Clear scanned points",
                        size = 36.dp,
                        iconSize = 17.dp,
                        tint = cs.error,
                        onClick = { viewModel.clearPoints() }
                    )
                }
                GlassIconButton(
                    icon = if (isDark) ThemeIcons.Sun else ThemeIcons.Moon,
                    contentDescription = "Toggle theme",
                    size = 36.dp,
                    iconSize = 17.dp,
                    onClick = toggleTheme
                )
            }
        }

        // Camera Viewfinder with Dimmed Mask + Glowing L-Shaped Optical Brackets
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp)
                .shadow(14.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(lc.surfaceCanvas)
        ) {
            if (hasPermission) {
                AndroidView(
                    factory = { ctx -> PreviewView(ctx).also { previewView = it } },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Camera permission denied — tap Import Photo below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }

            // Dimmed vignette border outside the scanning frame
            val maskColor = Color(0x99050814)
            val bracketColor = cs.secondary
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val scanBeam by rememberInfiniteTransition(label = "beam").animateFloat(
                    initialValue = 0.14f,
                    targetValue = 0.86f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2400, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "beamY"
                )
                val beamOffset = maxHeight * scanBeam

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val m = 16.dp.toPx()
                    val stroke = 3.dp.toPx()
                    val len = 26.dp.toPx()
                    val w = size.width
                    val h = size.height
                    // Dimmed strips outside viewfinder window
                    drawRect(maskColor, Offset.Zero, Size(w, m))
                    drawRect(maskColor, Offset(0f, h - m), Size(w, m))
                    drawRect(maskColor, Offset(0f, m), Size(m, h - 2 * m))
                    drawRect(maskColor, Offset(w - m, m), Size(m, h - 2 * m))

                    // Live OCR cell bounding boxes overlay (normalized [0,1] bounds from TableParser)
                    if (!viewModel.isFrozen && viewModel.liveCells.isNotEmpty()) {
                        val boxStroke = 1.5.dp.toPx()
                        val boxRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        viewModel.liveCells.forEach { cell ->
                            val b = cell.bounds
                            val isNum = TableParser.isNumericToken(cell.text)
                            val col = if (isNum) cs.secondary else cs.primary
                            val left = b.left.coerceIn(0f, 1f) * w
                            val top = b.top.coerceIn(0f, 1f) * h
                            val cw = (b.width().coerceIn(0.02f, 1f) * w).coerceAtMost(w - left)
                            val ch = (b.height().coerceIn(0.02f, 1f) * h).coerceAtMost(h - top)
                            drawRoundRect(
                                color = col.copy(alpha = 0.16f),
                                topLeft = Offset(left, top),
                                size = Size(cw, ch),
                                cornerRadius = boxRadius
                            )
                            drawRoundRect(
                                color = col.copy(alpha = 0.85f),
                                topLeft = Offset(left, top),
                                size = Size(cw, ch),
                                cornerRadius = boxRadius,
                                style = Stroke(width = boxStroke)
                            )
                        }
                    }

                    // Subtle L-shaped corner brackets
                    drawLine(bracketColor, Offset(m, m), Offset(m + len, m), stroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(m, m), Offset(m, m + len), stroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - m, m), Offset(w - m - len, m), stroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - m, m), Offset(w - m, m + len), stroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(m, h - m), Offset(m + len, h - m), stroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(m, h - m), Offset(m, h - m - len), stroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - m, h - m), Offset(w - m - len, h - m), stroke, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - m, h - m), Offset(w - m, h - m - len), stroke, StrokeCap.Round)
                }

                if (hasPermission && !viewModel.isFrozen) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .offset(y = beamOffset)
                            .height(3.dp)
                            .shadow(10.dp, CircleShape, ambientColor = cs.secondary, spotColor = cs.secondary)
                            .background(cs.secondary, CircleShape)
                    )
                }
            }
        }

        // Detached Floating Liquid Glass 3-Button Control Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = CircleShape, shadowElevation = 8.dp)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(ThemeIcons.Photo, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Import", style = MaterialTheme.typography.labelSmall, color = cs.onSurface, maxLines = 1)
            }

            Row(
                modifier = Modifier
                    .weight(1.2f)
                    .shadow(8.dp, CircleShape, ambientColor = lc.primaryGlow, spotColor = lc.primaryGlow)
                    .background(cs.primary, CircleShape)
                    .clickable(enabled = hasPermission) { viewModel.toggleFreeze() }
                    .padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(ThemeIcons.Pause, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (viewModel.isFrozen) "Resume" else "Freeze",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (viewModel.torchOn) cs.secondaryContainer.copy(alpha = 0.7f) else Color.Transparent, CircleShape)
                    .clickable(enabled = hasPermission) { viewModel.torchOn = !viewModel.torchOn }
                    .padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    ThemeIcons.Torch,
                    contentDescription = null,
                    tint = if (viewModel.torchOn) cs.onSecondaryContainer else cs.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Torch",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (viewModel.torchOn) cs.onSecondaryContainer else cs.onSurface,
                    maxLines = 1
                )
            }
        }

        // Subtle Frosted Status Pill
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .liquidGlass(shape = CircleShape, fillColor = lc.glassFillSoft, shadowElevation = 3.dp)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (viewModel.isParsing) "Scanning…" else viewModel.statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1
            )
        }

        // Rising Frosted Results Sheet when points are captured
        if (viewModel.parsedPoints.isNotEmpty()) {
            val table = viewModel.parsedTable
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                fillColor = lc.glassFillStrong,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (table != null) {
                                    "${table.rowCount} × ${table.columnCount} Grid · ${viewModel.parsedPoints.size} points"
                                } else {
                                    "${viewModel.parsedPoints.size} point(s)"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            if (table != null && table.headers.any { it.isNotBlank() }) {
                                Text(
                                    text = table.headers.filter { it.isNotBlank() }.joinToString(" | "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        // Compact live mini-plot sparkline
                        MiniPlotPreview(
                            points = viewModel.parsedPoints,
                            modifier = Modifier.size(width = 88.dp, height = 30.dp)
                        )
                    }

                    // Editable multi-column table container (up to 5 Y-series)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(lc.glassFillSoft, RoundedCornerShape(16.dp))
                            .border(1.dp, cs.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    ) {
                        val labels = viewModel.seriesLabels.ifEmpty { listOf("Y") }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("X", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            labels.forEachIndexed { i, lbl ->
                                val col = when (i % 3) {
                                    0 -> cs.primary
                                    1 -> cs.tertiary
                                    else -> cs.secondary
                                }
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = col, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.width(72.dp))
                        }
                        HorizontalDivider(color = cs.outline.copy(alpha = 0.3f))
                        viewModel.editableRows.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingRow = row }
                                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("%.2f".format(row.x), style = GrapherMono.Small, color = cs.onSurface, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                labels.indices.forEach { i ->
                                    Text("%.2f".format(row.yValues.getOrElse(i) { 0.0 }), style = GrapherMono.Small, color = cs.onSurface, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                }
                                IconButton(onClick = { editingRow = row }, modifier = Modifier.size(32.dp)) {
                                    Icon(ThemeIcons.Edit, contentDescription = "Edit", tint = cs.primary, modifier = Modifier.size(15.dp))
                                }
                                IconButton(onClick = { viewModel.removePoint(row.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(ThemeIcons.Delete, contentDescription = "Delete", tint = cs.error, modifier = Modifier.size(15.dp))
                                }
                            }
                            HorizontalDivider(color = cs.outline.copy(alpha = 0.2f))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassPressSurface(
                            onClick = {
                                runCatching {
                                    val file = File(context.cacheDir, "scanned_table.csv")
                                    file.writeText(viewModel.exportCsv())
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/csv"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, "Grapher Scanned Table")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Scanned CSV"))
                                }.onFailure {
                                    Toast.makeText(context, "CSV share failed: ${it.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = CircleShape,
                            fillColor = lc.glassFill,
                            shadowElevation = 4.dp,
                            modifier = Modifier.height(46.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(ThemeIcons.Share, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(16.dp))
                                Text("CSV", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                            }
                        }

                        Button(
                            onClick = {
                                val (xTitle, labels, pts) = viewModel.buildEngineeringPayload()
                                engineeringViewModel.replaceWithScannedData(xTitle, labels, pts)
                                Toast.makeText(context, "Sent ${pts.size} row(s) to Multi-Plot", Toast.LENGTH_SHORT).show()
                                navController.navigate("engineering_plot") {
                                    popUpTo("menu") { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .shadow(12.dp, CircleShape, ambientColor = lc.primaryGlow, spotColor = lc.primaryGlow)
                        ) {
                            Text(
                                text = if (viewModel.seriesLabels.size > 1) {
                                    "Send (${viewModel.seriesLabels.size} Series) to Plot"
                                } else {
                                    "Send ${viewModel.editableRows.size} Points to Multi-Plot"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }

    editingRow?.let { row ->
        val labels = viewModel.seriesLabels.ifEmpty { listOf("Y") }
        var editX by remember(row.id) { mutableStateOf(row.x.toString()) }
        val editYs = remember(row.id) {
            mutableStateListOf<String>().apply {
                labels.indices.forEach { i -> add(row.yValues.getOrElse(i) { 0.0 }.toString()) }
            }
        }
        GlassDialogOverlay(
            visible = true,
            title = "Edit Scanned Row",
            onDismiss = { editingRow = null },
            actions = {
                TextButton(onClick = { editingRow = null }) { Text("Cancel") }
                Button(
                    shape = CircleShape,
                    onClick = {
                        val nx = editX.toDoubleOrNull()
                        if (nx != null) {
                            viewModel.updateRow(row.id, nx, editYs.map { it.toDoubleOrNull() ?: 0.0 })
                        }
                        editingRow = null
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
                editYs.indices.toList().chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { i ->
                            val lblCol = when (i % 3) {
                                0 -> cs.primary
                                1 -> cs.tertiary
                                else -> cs.secondary
                            }
                            GlassInputField(
                                label = labels.getOrElse(i) { "Y${i + 1}" },
                                value = editYs[i],
                                onValueChange = { editYs[i] = it },
                                keyboardType = KeyboardType.Decimal,
                                labelColor = lblCol,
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
private fun MiniPlotPreview(points: List<DataPoint>, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val sorted = points.sortedBy { it.x }
        val minX = sorted.first().x
        val maxX = sorted.last().x.takeIf { it > minX } ?: (minX + 1.0)
        val minY = sorted.minOf { it.y }
        val maxY = sorted.maxOf { it.y }.takeIf { it > minY } ?: (minY + 1.0)
        val pad = 4f
        val w = size.width - 2 * pad
        val h = size.height - 2 * pad
        val path = Path()
        sorted.forEachIndexed { idx, p ->
            val px = pad + ((p.x - minX) / (maxX - minX)).toFloat() * w
            val py = pad + h - ((p.y - minY) / (maxY - minY)).toFloat() * h
            if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, cs.secondary, style = Stroke(3.5f, cap = StrokeCap.Round))
        sorted.forEach { p ->
            val px = pad + ((p.x - minX) / (maxX - minX)).toFloat() * w
            val py = pad + h - ((p.y - minY) / (maxY - minY)).toFloat() * h
            drawCircle(cs.primary, radius = 4f, center = Offset(px, py))
        }
    }
}
