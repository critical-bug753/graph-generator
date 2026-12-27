package com.yourcollege.graphgenerator

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import net.objecthunter.exp4j.ExpressionBuilder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoubleIntegrationScreen(navController: NavController, viewModel: DoubleIntegrationViewModel = viewModel()) {
    LaunchedEffect(Unit) {
        if (viewModel.boundaryCurves.isEmpty() && !viewModel.isCalculating) {
            viewModel.calculateAsync()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = { Text("Double Integration Visualizer") },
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
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            IntegrationCanvas(viewModel, modifier = Modifier.fillMaxWidth().height(350.dp))

            viewModel.errorMessage?.let {
                Text(it, color = NocturnalGlass.error, modifier = Modifier.padding(vertical = 8.dp))
            }

            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NocturnalGlass.surfaceContainerLowest.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .border(1.dp, NocturnalGlass.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text("Region Analysis", fontWeight = FontWeight.Bold, color = NocturnalGlass.onSurface)
                    Text("Outer Limits: [${viewModel.outerMin}, ${viewModel.outerMax}]", color = NocturnalGlass.onSurfaceVariant)
                    Text("Integrand: f(x,y) = ${viewModel.integrand}", color = NocturnalGlass.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = viewModel.outerMin,
                    onValueChange = { viewModel.outerMin = it },
                    label = { Text("a (Outer Min)") },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NocturnalGlass.primary,
                        unfocusedBorderColor = NocturnalGlass.outlineVariant,
                        focusedTextColor = NocturnalGlass.onSurface,
                        unfocusedTextColor = NocturnalGlass.onSurface,
                        focusedLabelColor = NocturnalGlass.primary,
                        unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
                        cursorColor = NocturnalGlass.primary
                    )
                )
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = viewModel.outerMax,
                    onValueChange = { viewModel.outerMax = it },
                    label = { Text("b (Outer Max)") },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NocturnalGlass.primary,
                        unfocusedBorderColor = NocturnalGlass.outlineVariant,
                        focusedTextColor = NocturnalGlass.onSurface,
                        unfocusedTextColor = NocturnalGlass.onSurface,
                        focusedLabelColor = NocturnalGlass.primary,
                        unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
                        cursorColor = NocturnalGlass.primary
                    )
                )
            }

            OutlinedTextField(
                value = viewModel.innerLower,
                onValueChange = { viewModel.innerLower = it },
                label = { Text("g1(x) (Lower Locus)") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NocturnalGlass.primary,
                    unfocusedBorderColor = NocturnalGlass.outlineVariant,
                    focusedTextColor = NocturnalGlass.onSurface,
                    unfocusedTextColor = NocturnalGlass.onSurface,
                    focusedLabelColor = NocturnalGlass.primary,
                    unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
                    cursorColor = NocturnalGlass.primary
                )
            )
            OutlinedTextField(
                value = viewModel.innerUpper,
                onValueChange = { viewModel.innerUpper = it },
                label = { Text("g2(x) (Upper Locus)") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NocturnalGlass.primary,
                    unfocusedBorderColor = NocturnalGlass.outlineVariant,
                    focusedTextColor = NocturnalGlass.onSurface,
                    unfocusedTextColor = NocturnalGlass.onSurface,
                    focusedLabelColor = NocturnalGlass.primary,
                    unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
                    cursorColor = NocturnalGlass.primary
                )
            )
            OutlinedTextField(
                value = viewModel.integrand,
                onValueChange = { viewModel.integrand = it },
                label = { Text("f(x,y) (Integrand)") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NocturnalGlass.primary,
                    unfocusedBorderColor = NocturnalGlass.outlineVariant,
                    focusedTextColor = NocturnalGlass.onSurface,
                    unfocusedTextColor = NocturnalGlass.onSurface,
                    focusedLabelColor = NocturnalGlass.primary,
                    unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
                    cursorColor = NocturnalGlass.primary
                )
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { viewModel.calculateAsync() },
                enabled = !viewModel.isCalculating,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NocturnalGlass.primary,
                    contentColor = NocturnalGlass.onPrimary
                )
            ) {
                Text(if (viewModel.isCalculating) "Integrating…" else "Visualize & Integrate")
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = if (viewModel.result.isNaN()) "Math Error" else "Value ≈ ${"%.5f".format(viewModel.result)}",
                style = MaterialTheme.typography.headlineMedium,
                color = NocturnalGlass.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DoubleIntegrationViewModel.PRESETS.forEach { preset ->
                    AssistChip(
                        onClick = { viewModel.applyPreset(preset) },
                        label = { Text(preset.name) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.6f),
                            labelColor = NocturnalGlass.onSurface
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuadratureMethod.entries.forEach { m ->
                    FilterChip(
                        selected = viewModel.method == m,
                        onClick = { viewModel.selectMethod(m) },
                        label = { Text(m.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NocturnalGlass.primaryContainer,
                            selectedLabelColor = NocturnalGlass.onPrimaryContainer,
                            containerColor = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.5f),
                            labelColor = NocturnalGlass.onSurfaceVariant
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Grid n = ${viewModel.subdivisions}",
                    style = MaterialTheme.typography.labelMedium,
                    color = NocturnalGlass.onSurfaceVariant,
                    modifier = Modifier.width(84.dp)
                )
                Slider(
                    value = viewModel.subdivisions.toFloat(),
                    onValueChange = { viewModel.subdivisions = (it.toInt() / 2) * 2 },
                    onValueChangeFinished = { viewModel.calculateAsync() },
                    valueRange = 20f..120f,
                    steps = 4,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = NocturnalGlass.primary,
                        activeTrackColor = NocturnalGlass.primary,
                        inactiveTrackColor = NocturnalGlass.surfaceVariant
                    )
                )
            }

            Spacer(Modifier.height(16.dp))

            // Floating data panel
            Card(
                modifier = Modifier
                    .align(Alignment.End)
                    .width(200.dp),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = NocturnalGlass.surfaceContainerHigh.copy(alpha = 0.7f)
                ),
                border = BorderStroke(1.dp, NocturnalGlass.outlineVariant.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Current Variables", fontWeight = FontWeight.Bold, color = NocturnalGlass.onSurface, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Limit a: ${viewModel.outerMin}", color = NocturnalGlass.primary, fontFamily = FontFamily.Monospace)
                    Text("Limit b: ${viewModel.outerMax}", color = NocturnalGlass.primary, fontFamily = FontFamily.Monospace)
                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(color = NocturnalGlass.outlineVariant.copy(alpha = 0.3f), thickness = 1.dp)
                    Spacer(Modifier.height(4.dp))
                    Text("g1(x): ${viewModel.innerLower}", color = NocturnalGlass.secondary, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Text("g2(x): ${viewModel.innerUpper}", color = NocturnalGlass.tertiary, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(color = NocturnalGlass.outlineVariant.copy(alpha = 0.3f), thickness = 1.dp)
                    Spacer(Modifier.height(4.dp))
                    Text("Method: ${viewModel.method.label}", color = NocturnalGlass.onSurfaceVariant, fontSize = 11.sp)
                    Text("Grid n: ${viewModel.subdivisions}", color = NocturnalGlass.onSurfaceVariant, fontSize = 11.sp)
                    Text(
                        "Vol ≈ ${if (viewModel.result.isNaN()) "Error" else "%.3f".format(viewModel.result)}",
                        fontWeight = FontWeight.Bold,
                        color = NocturnalGlass.primary,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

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

@Composable
fun IntegrationCanvas(viewModel: DoubleIntegrationViewModel, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "strip")
    val stripProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pos"
    )

    Box(modifier = modifier
        .background(NocturnalGlass.surfaceContainerLowest)
        .border(1.dp, NocturnalGlass.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bounds = viewModel.plotBounds
            val canvasWidth = size.width
            val canvasHeight = size.height

            fun xToPx(x: Float): Float = (x - bounds.xMin) / (bounds.xMax - bounds.xMin) * canvasWidth
            fun yToPx(y: Float): Float = canvasHeight - (y - bounds.yMin) / (bounds.yMax - bounds.yMin) * canvasHeight

            // Grid & Axis
            drawLine(NocturnalGlass.outlineVariant.copy(alpha = 0.4f), Offset(xToPx(0f), 0f), Offset(xToPx(0f), canvasHeight), 2f)
            drawLine(NocturnalGlass.outlineVariant.copy(alpha = 0.4f), Offset(0f, yToPx(0f)), Offset(canvasWidth, yToPx(0f)), 2f)

            if (viewModel.boundaryCurves.isEmpty()) return@Canvas

            // Shaded Region
            val lowerCurve = viewModel.boundaryCurves.find { it.id == "lower" }
            val upperCurve = viewModel.boundaryCurves.find { it.id == "upper" }

            if (lowerCurve != null && upperCurve != null) {
                val path = Path()
                lowerCurve.points.forEachIndexed { i, p ->
                    if (i == 0) path.moveTo(xToPx(p.x), yToPx(p.y)) else path.lineTo(xToPx(p.x), yToPx(p.y))
                }
                for (i in upperCurve.points.size - 1 downTo 0) {
                    val p = upperCurve.points[i]
                    path.lineTo(xToPx(p.x), yToPx(p.y))
                }
                path.close()
                drawPath(path, NocturnalGlass.secondary.copy(alpha = 0.2f), style = Fill)
            }

            // Draw Boundary Curves with Labels
            viewModel.boundaryCurves.forEach { curve ->
                val path = Path()
                curve.points.forEachIndexed { i, p ->
                    val px = xToPx(p.x)
                    val py = yToPx(p.y)
                    if (px.isFinite() && py.isFinite()) {
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                }
                drawPath(path, curve.color, style = Stroke(width = 3f))

                if (curve.points.isNotEmpty()) {
                    val labelIdx = curve.points.size / 2
                    val labelPos = curve.points[labelIdx]
                    drawContext.canvas.nativeCanvas.apply {
                        val paint = android.graphics.Paint().apply {
                            color = android.graphics.Color.argb(
                                (curve.color.alpha * 255).toInt(),
                                (curve.color.red * 255).toInt(),
                                (curve.color.green * 255).toInt(),
                                (curve.color.blue * 255).toInt()
                            )
                            textSize = 32f
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                        }
                        drawText(curve.equation, xToPx(labelPos.x) + 10f, yToPx(labelPos.y) - 10f, paint)
                    }
                }
            }

            // Animated Scanning Strip
            if (lowerCurve != null && upperCurve != null && lowerCurve.points.isNotEmpty()) {
                val idx = (stripProgress * (lowerCurve.points.size - 1)).toInt()
                val p1 = lowerCurve.points[idx]
                val p2 = upperCurve.points[idx]

                drawLine(
                    color = NocturnalGlass.secondary.copy(alpha = 0.5f),
                    start = Offset(xToPx(p1.x), yToPx(p1.y)),
                    end = Offset(xToPx(p2.x), yToPx(p2.y)),
                    strokeWidth = 6f
                )
            }
        }
    }
}
