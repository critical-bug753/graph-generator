@file:OptIn(ExperimentalMaterial3Api::class)

package com.yourcollege.graphgenerator

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.view.Surface
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import androidx.navigation.NavController
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class ScanViewModel : ViewModel() {
    val parsedPoints = mutableStateListOf<DataPoint>()
    var parsedTable by mutableStateOf<TableParser.ParsedTable?>(null)
        private set
    var isParsing by mutableStateOf(false)
        private set

    private val stabilizer = TableParser.Stabilizer(requiredFrames = 3)
    private val recognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun clearPoints() {
        stabilizer.reset()
        parsedTable = null
        parsedPoints.clear()
    }

    fun recognize(
        image: InputImage,
        frameWidth: Int,
        frameHeight: Int,
        onTable: (TableParser.ParsedTable?) -> Unit
    ) {
        isParsing = true
        recognizer.process(image)
            .addOnSuccessListener { text ->
                val table = TableParser.parse(text, frameWidth, frameHeight)
                val stable = stabilizer.push(table)
                if (stable != null) {
                    parsedTable = stable
                    parsedPoints.clear()
                    parsedPoints.addAll(stable.dataPoints)
                }
                onTable(stable)
            }
            .addOnFailureListener { onTable(null) }
            .addOnCompleteListener { isParsing = false }
    }

    override fun onCleared() {
        super.onCleared()
        recognizer.close()
    }
}

@Composable
fun ScanScreen(navController: NavController, viewModel: ScanViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val bgExecutor = remember { Executors.newSingleThreadExecutor() }
    var hasPermission by remember { mutableStateOf(false) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasPermission = granted }
    )

    DisposableEffect(bgExecutor) {
        onDispose { bgExecutor.shutdown() }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED) {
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
                    viewModel.recognize(image, proxy.width, proxy.height) {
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
        topBar = {
            TopAppBar(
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
        if (!hasPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Camera permission is required to scan graphs.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).also { previewView = it }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Viewfinder overlay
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

                    // Corner brackets
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(2.dp, NocturnalGlass.primary, RoundedCornerShape(topStart = 8.dp))
                            .align(Alignment.TopStart)
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(2.dp, NocturnalGlass.primary, RoundedCornerShape(topEnd = 8.dp))
                            .align(Alignment.TopEnd)
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(2.dp, NocturnalGlass.primary, RoundedCornerShape(bottomStart = 8.dp))
                            .align(Alignment.BottomStart)
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(2.dp, NocturnalGlass.primary, RoundedCornerShape(bottomEnd = 8.dp))
                            .align(Alignment.BottomEnd)
                    )

                    // LIVE indicator
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(NocturnalGlass.surfaceContainerLowest.copy(alpha = 0.75f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .border(1.dp, NocturnalGlass.error, RoundedCornerShape(4.dp))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(NocturnalGlass.error, RoundedCornerShape(4.dp))
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("LIVE", color = NocturnalGlass.error, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Animated scanner line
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

            if (viewModel.isParsing) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("Scanning…", color = NocturnalGlass.onSurfaceVariant)
                }
            }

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
                    modifier = Modifier.padding(12.dp)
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
                        .height(260.dp)
                )

                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(viewModel.parsedPoints, key = { it.id }) { point ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = NocturnalGlass.surfaceContainerLowest.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Text("%.2f".format(point.x), color = NocturnalGlass.onSurfaceVariant)
                                Text("%.2f".format(point.y), color = NocturnalGlass.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            AssistChip(
                onClick = { },
                label = { Text("Align a numeric table to the camera") },
                enabled = !viewModel.isParsing,
                modifier = Modifier.padding(12.dp),
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.5f),
                    labelColor = NocturnalGlass.onSurfaceVariant
                )
            )

            Spacer(Modifier.height(16.dp))

            Text(
                "by Critical_Bug",
                fontSize = 10.sp,
                color = NocturnalGlass.onSurfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
