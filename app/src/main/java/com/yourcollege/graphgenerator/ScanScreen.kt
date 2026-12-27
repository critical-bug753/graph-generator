@file:OptIn(ExperimentalMaterial3Api::class)

package com.yourcollege.graphgenerator

import android.Manifest
import android.content.pm.PackageManager
import android.view.Surface
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
    var parsedTable by mutableStateOf<TableParser.ParsedTable?>(null)
        private set
    var isParsing by mutableStateOf(false)
        private set
    var isFrozen by mutableStateOf(false)
    var statusMessage by mutableStateOf("Align a numeric table to the camera")
        private set

    private val stabilizer = TableParser.Stabilizer(requiredFrames = 3)
    private val recognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun clearPoints() {
        stabilizer.reset()
        parsedTable = null
        parsedPoints.clear()
        statusMessage = "Align a numeric table to the camera"
    }

    fun toggleFreeze() {
        isFrozen = !isFrozen
        statusMessage = if (isFrozen) {
            "Frame frozen — tap any row to edit"
        } else {
            "Live scanning resumed"
        }
    }

    fun updatePoint(id: String, newX: Double, newY: Double) {
        val idx = parsedPoints.indexOfFirst { it.id == id }
        if (idx >= 0) {
            parsedPoints[idx] = DataPoint(id = id, x = newX, y = newY)
        }
    }

    fun removePoint(id: String) {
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
                val stable = stabilizer.push(table)
                if (stable != null) {
                    parsedTable = stable
                    parsedPoints.clear()
                    parsedPoints.addAll(stable.dataPoints)
                    statusMessage = "Captured ${stable.dataPoints.size} point(s) — tap Freeze or Send"
                } else if (parsedPoints.isEmpty()) {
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

    fun recognizeStatic(
        image: InputImage,
        frameWidth: Int,
        frameHeight: Int
    ) {
        isParsing = true
        isFrozen = true
        statusMessage = "Analyzing selected image…"
        recognizer.process(image)
            .addOnSuccessListener { text ->
                val table = TableParser.parse(text, frameWidth, frameHeight)
                if (table != null && table.dataPoints.isNotEmpty()) {
                    parsedTable = table
                    parsedPoints.clear()
                    parsedPoints.addAll(table.dataPoints)
                    statusMessage = "Extracted ${table.dataPoints.size} point(s) from image"
                } else {
                    statusMessage = "No numeric table found in image"
                }
            }
            .addOnFailureListener { statusMessage = "Could not read image: ${it.message}" }
            .addOnCompleteListener { isParsing = false }
    }

    fun buildEngineeringPayload(): Triple<String, List<String>, List<EngineeringDataPoint>> {
        val headers = parsedTable?.headers?.filter { it.isNotBlank() }.orEmpty()
        val xTitle = headers.getOrNull(0) ?: "X Axis"
        val yLabel = headers.getOrNull(1) ?: "Scanned Y"
        val engPoints = parsedPoints.map { pt ->
            EngineeringDataPoint(id = pt.id, x = pt.x, yValues = listOf(pt.y))
        }
        return Triple(xTitle, listOf(yLabel), engPoints)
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
    val bgExecutor = remember { Executors.newSingleThreadExecutor() }
    var hasPermission by remember { mutableStateOf(false) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var editingPoint by remember { mutableStateOf<DataPoint?>(null) }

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
                    val image = InputImage.fromMediaImage(
                        mediaImage,
                        proxy.imageInfo.rotationDegrees
                    )
                    viewModel.recognizeLive(image, proxy.width, proxy.height) {
                        proxy.close()
                        analyzing.set(false)
                    }
                }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, analysis)
            } catch (e: Exception) {
                Toast.makeText(context, "Camera error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = { Text("Scan Graph Data") },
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
                    if (viewModel.parsedPoints.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearPoints() }) {
                            Icon(Icons.Default.Delete, contentDescription = "Clear")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            if (hasPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.15f)
                        .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).also { previewView = it }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Clean L-shaped corner brackets + animated scan line
                    val bracketColor = NocturnalGlass.primary
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        val scanLineTransition = rememberInfiniteTransition(label = "scanLine")
                        val scannerFraction by scanLineTransition.animateFloat(
                            initialValue = 0.08f,
                            targetValue = 0.92f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(2200, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "scannerFraction"
                        )
                        val scannerY = maxHeight * scannerFraction

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val len = 28.dp.toPx()
                            val stroke = 3.dp.toPx()
                            val w = size.width
                            val h = size.height
                            // Top-left
                            drawLine(bracketColor, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
                            // Top-right
                            drawLine(bracketColor, Offset(w, 0f), Offset(w - len, 0f), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(w, 0f), Offset(w, len), stroke, StrokeCap.Round)
                            // Bottom-left
                            drawLine(bracketColor, Offset(0f, h), Offset(len, h), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(0f, h), Offset(0f, h - len), stroke, StrokeCap.Round)
                            // Bottom-right
                            drawLine(bracketColor, Offset(w, h), Offset(w - len, h), stroke, StrokeCap.Round)
                            drawLine(bracketColor, Offset(w, h), Offset(w, h - len), stroke, StrokeCap.Round)
                        }

                        // LIVE / FROZEN pill positioned cleanly away from corner bracket
                        val badgeColor = if (viewModel.isFrozen) NocturnalGlass.secondary else NocturnalGlass.error
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 12.dp)
                                .background(
                                    NocturnalGlass.surfaceContainerLowest.copy(alpha = 0.78f),
                                    RoundedCornerShape(6.dp)
                                )
                                .border(1.dp, badgeColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(badgeColor, RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (viewModel.isFrozen) "FROZEN" else "LIVE",
                                    color = badgeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (!viewModel.isFrozen) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(y = scannerY)
                                    .height(2.dp)
                                    .background(NocturnalGlass.secondary.copy(alpha = 0.85f))
                                    .shadow(4.dp, RoundedCornerShape(1.dp))
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .padding(16.dp)
                        .background(NocturnalGlass.surfaceContainerLow, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Camera permission denied — you can still import a table photo below.",
                        color = NocturnalGlass.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // Camera / Import controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.toggleFreeze() },
                    modifier = Modifier.weight(1f),
                    enabled = hasPermission
                ) {
                    Text(if (viewModel.isFrozen) "Resume Live" else "Freeze Frame")
                }
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NocturnalGlass.secondary,
                        contentColor = NocturnalGlass.onSecondary
                    )
                ) {
                    Text("Import Photo")
                }
            }

            AssistChip(
                onClick = { },
                label = {
                    Text(
                        if (viewModel.isParsing) "Scanning…" else viewModel.statusMessage,
                        maxLines = 2
                    )
                },
                modifier = Modifier.padding(horizontal = 12.dp),
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.6f),
                    labelColor = NocturnalGlass.onSurfaceVariant
                )
            )

            if (viewModel.parsedPoints.isNotEmpty()) {
                val table = viewModel.parsedTable
                Text(
                    text = if (table != null) {
                        "Detected ${table.rowCount} x ${table.columnCount} grid — ${viewModel.parsedPoints.size} point(s)"
                    } else {
                        "Detected ${viewModel.parsedPoints.size} point(s)"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = NocturnalGlass.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )

                if (table != null && table.headers.isNotEmpty()) {
                    Text(
                        text = "Headers: ${table.headers.filter { it.isNotBlank() }.joinToString(" | ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NocturnalGlass.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                GraphView(
                    dataPoints = viewModel.parsedPoints,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )

                Button(
                    onClick = {
                        val (xTitle, labels, pts) = viewModel.buildEngineeringPayload()
                        engineeringViewModel.replaceWithScannedData(xTitle, labels, pts)
                        Toast.makeText(context, "Sent ${pts.size} point(s) to Multi-Plot", Toast.LENGTH_SHORT).show()
                        navController.navigate("engineering_plot") {
                            popUpTo("menu") { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NocturnalGlass.primary,
                        contentColor = NocturnalGlass.onPrimary
                    )
                ) {
                    Text("Send ${viewModel.parsedPoints.size} Points to Multi-Plot")
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(viewModel.parsedPoints, key = { it.id }) { point ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingPoint = point },
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = NocturnalGlass.surfaceContainerLowest.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("%.3f".format(point.x), color = NocturnalGlass.onSurface)
                                Text("%.3f".format(point.y), color = NocturnalGlass.onSurface)
                                Row {
                                    IconButton(onClick = { editingPoint = point }) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit point",
                                            tint = NocturnalGlass.primary
                                        )
                                    }
                                    IconButton(onClick = { viewModel.removePoint(point.id) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete point",
                                            tint = NocturnalGlass.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "by Critical_Bug",
                fontSize = 10.sp,
                color = NocturnalGlass.onSurfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    editingPoint?.let { point ->
        var editX by remember(point.id) { mutableStateOf(point.x.toString()) }
        var editY by remember(point.id) { mutableStateOf(point.y.toString()) }
        AlertDialog(
            onDismissRequest = { editingPoint = null },
            title = { Text("Edit Scanned Point") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editX,
                        onValueChange = { editX = it },
                        label = { Text("X") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = editY,
                        onValueChange = { editY = it },
                        label = { Text("Y") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val nx = editX.toDoubleOrNull()
                    val ny = editY.toDoubleOrNull()
                    if (nx != null && ny != null) {
                        viewModel.updatePoint(point.id, nx, ny)
                    }
                    editingPoint = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPoint = null }) { Text("Cancel") }
            }
        )
    }
}
