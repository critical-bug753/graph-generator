package com.yourcollege.graphgenerator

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
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController

@Composable
fun DoubleIntegrationScreen(
    navController: NavController,
    viewModel: DoubleIntegrationViewModel = viewModel()
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    val (isDark, toggleTheme) = LocalThemeToggle.current

    LaunchedEffect(Unit) {
        if (viewModel.boundaryCurves.isEmpty() && !viewModel.isCalculating) {
            viewModel.calculateAsync()
        }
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
        // Minimal Floating Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Visualizer",
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onBackground
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassIconButton(
                    icon = ThemeIcons.Share,
                    contentDescription = "Share PDF report",
                    size = 38.dp,
                    iconSize = 18.dp,
                    onClick = { PdfReportExporter.shareIntegrationPdf(context, viewModel) }
                )
                GlassIconButton(
                    icon = if (isDark) ThemeIcons.Sun else ThemeIcons.Moon,
                    contentDescription = "Toggle theme",
                    size = 38.dp,
                    iconSize = 18.dp,
                    onClick = toggleTheme
                )
            }
        }

        // Segmented 2D / 3D Surface / Convergence View Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = CircleShape, fillColor = lc.glassFillSoft, shadowElevation = 4.dp)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IntegrationViewMode.entries.forEach { vmMode ->
                val selected = viewModel.viewMode == vmMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) cs.primary else Color.Transparent, CircleShape)
                        .clickable { viewModel.viewMode = vmMode }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = vmMode.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // Hero Liquid Glass Coordinate / 3D Surface / Convergence Canvas
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(12.dp)
        ) {
            when (viewModel.viewMode) {
                IntegrationViewMode.REGION_2D -> IntegrationCanvas(
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(225.dp)
                )
                IntegrationViewMode.SURFACE_3D -> Surface3DCanvas(
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(225.dp)
                )
                IntegrationViewMode.CONVERGENCE -> ConvergenceCanvas(
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(225.dp)
                )
            }
        }

        viewModel.errorMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = cs.error,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Luminous Hero Result Capsule
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = CircleShape, shadowElevation = 8.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (viewModel.result.isNaN()) "∬ f(x,y) dA = Error"
                else "∬ f(x,y) dA ≈ ${"%.5f".format(viewModel.result)}",
                style = GrapherMono.Medium,
                color = cs.onSurface
            )
            Box(
                modifier = Modifier
                    .background(cs.secondaryContainer.copy(alpha = 0.8f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${viewModel.method.label.substringBefore(' ')} · n=${viewModel.subdivisions}",
                    style = GrapherMono.Small,
                    fontSize = 10.sp,
                    color = cs.onSecondaryContainer
                )
            }
        }

        // Horizontal Glass Preset Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DoubleIntegrationViewModel.PRESETS.forEach { preset ->
                val active = viewModel.outerMin == preset.a &&
                    viewModel.outerMax == preset.b &&
                    viewModel.innerLower == preset.g1 &&
                    viewModel.innerUpper == preset.g2
                Box(
                    modifier = Modifier
                        .liquidGlass(
                            shape = CircleShape,
                            fillColor = if (active) cs.secondaryContainer.copy(alpha = 0.82f) else lc.glassFill,
                            shadowElevation = 4.dp
                        )
                        .clickable { viewModel.applyPreset(preset) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) cs.onSecondaryContainer else cs.onSurface
                    )
                }
            }
        }

        // Liquid Glass Integral Builder Card styled visually like ∬ f(x,y) dy dx
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Outer integral [a..b]
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GlassMathField(
                        value = viewModel.outerMax,
                        onValueChange = { viewModel.outerMax = it },
                        modifier = Modifier.width(58.dp),
                        textAlign = TextAlign.Center
                    )
                    Text("∫", style = GrapherMono.Large, fontSize = 28.sp, color = cs.primary)
                    GlassMathField(
                        value = viewModel.outerMin,
                        onValueChange = { viewModel.outerMin = it },
                        modifier = Modifier.width(58.dp),
                        textAlign = TextAlign.Center
                    )
                }

                // Inner integral [g1..g2]
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GlassMathField(
                        value = viewModel.innerUpper,
                        onValueChange = { viewModel.innerUpper = it },
                        modifier = Modifier.width(74.dp),
                        textColor = cs.secondary,
                        textAlign = TextAlign.Center
                    )
                    Text("∫", style = GrapherMono.Large, fontSize = 28.sp, color = cs.secondary)
                    GlassMathField(
                        value = viewModel.innerLower,
                        onValueChange = { viewModel.innerLower = it },
                        modifier = Modifier.width(74.dp),
                        textAlign = TextAlign.Center
                    )
                }

                // Integrand f(x,y) + interactive dy dx / dx dy order toggle
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "f(x, y)",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        GlassPressSurface(
                            onClick = { viewModel.toggleOrder() },
                            shape = CircleShape,
                            fillColor = cs.secondaryContainer.copy(alpha = 0.85f),
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                text = if (viewModel.isVerticalStrip) "dy dx ⇄" else "dx dy ⇄",
                                style = GrapherMono.Small,
                                fontSize = 10.sp,
                                color = cs.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    GlassMathField(
                        value = viewModel.integrand,
                        onValueChange = { viewModel.integrand = it },
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )
                }
            }
        }

        // Segmented Glass Sliding Control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = CircleShape, fillColor = lc.glassFillSoft, shadowElevation = 6.dp)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            QuadratureMethod.entries.forEach { m ->
                val selected = viewModel.method == m
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) cs.primary else Color.Transparent, CircleShape)
                        .clickable { viewModel.selectMethod(m) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = m.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        // Slim Glowing Grid n Slider
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Grid n", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Slider(
                value = viewModel.subdivisions.toFloat(),
                onValueChange = { viewModel.subdivisions = (it.toInt() / 2) * 2 },
                onValueChangeFinished = { viewModel.calculateAsync() },
                valueRange = 20f..120f,
                steps = 4,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = cs.primary,
                    activeTrackColor = cs.primary,
                    inactiveTrackColor = cs.outline.copy(alpha = 0.4f)
                )
            )
            Text(
                text = "${viewModel.subdivisions}",
                style = GrapherMono.Medium,
                color = cs.onSurface,
                modifier = Modifier.width(34.dp),
                textAlign = TextAlign.End
            )
        }

        // Side-by-side Quadrature Method Comparison Card
        if (viewModel.methodComparison.isNotEmpty() && viewModel.errorMessage == null) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Method Comparison (n = ${viewModel.subdivisions})",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuadratureMethod.entries.forEach { m ->
                            val value = viewModel.methodComparison[m]
                            val selected = m == viewModel.method
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) cs.secondaryContainer.copy(alpha = 0.72f)
                                        else lc.glassFillSoft
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) cs.secondary.copy(alpha = 0.6f)
                                        else cs.outline.copy(alpha = 0.25f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.selectMethod(m) }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = m.label.substringBefore(' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (value != null && value.isFinite()) "%.5f".format(value) else "—",
                                    style = GrapherMono.Small,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) cs.onSecondaryContainer else cs.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Wide Luminous Pill CTA
        Button(
            onClick = { viewModel.calculateAsync() },
            enabled = !viewModel.isCalculating,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .shadow(12.dp, CircleShape, ambientColor = lc.primaryGlow, spotColor = lc.primaryGlow)
        ) {
            Text(
                text = if (viewModel.isCalculating) "Integrating…" else "Visualize & Integrate",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun GlassMathField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    textAlign: TextAlign = TextAlign.Start
) {
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = GrapherMono.Small.copy(color = textColor, textAlign = textAlign),
        cursorBrush = SolidColor(cs.primary),
        modifier = modifier
            .background(lc.glassFill, RoundedCornerShape(10.dp))
            .border(1.dp, cs.outline.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp)
    )
}

@Composable
fun IntegrationCanvas(viewModel: DoubleIntegrationViewModel, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    val infiniteTransition = rememberInfiniteTransition(label = "strip")
    val stripProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pos"
    )

    val gridColor = cs.outline.copy(alpha = 0.35f)
    val axisColor = cs.onSurfaceVariant.copy(alpha = 0.7f)
    val regionColor = cs.secondary
    val upperColor = cs.primary
    val lowerColor = cs.onSurfaceVariant
    val boundColor = cs.tertiary
    val tickColorInt = cs.onSurfaceVariant.toArgb()
    val pillBgInt = lc.surfaceCanvas.copy(alpha = 0.85f).toArgb()

    Box(
        modifier = modifier
            .background(lc.surfaceCanvas, RoundedCornerShape(16.dp))
            .border(1.dp, cs.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bounds = viewModel.plotBounds
            val padLeft = 74f
            val padRight = 24f
            val padTop = 20f
            val padBottom = 46f
            val plotW = size.width - padLeft - padRight
            val plotH = size.height - padTop - padBottom
            val xSpan = (bounds.xMax - bounds.xMin).coerceAtLeast(1e-4f)
            val ySpan = (bounds.yMax - bounds.yMin).coerceAtLeast(1e-4f)

            fun xToPx(x: Float) = padLeft + (x - bounds.xMin) / xSpan * plotW
            fun yToPx(y: Float) = padTop + plotH - (y - bounds.yMin) / ySpan * plotH

            // Dashed grid lines
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            val steps = 4
            for (i in 0..steps) {
                val gx = padLeft + (plotW / steps) * i
                drawLine(gridColor, Offset(gx, padTop), Offset(gx, padTop + plotH), 1.2f, pathEffect = dash)
                val gy = padTop + (plotH / steps) * i
                drawLine(gridColor, Offset(padLeft, gy), Offset(padLeft + plotW, gy), 1.2f, pathEffect = dash)
            }

            // Principal axes (clamped into plot box)
            val zeroX = xToPx(0f).coerceIn(padLeft, padLeft + plotW)
            val zeroY = yToPx(0f).coerceIn(padTop, padTop + plotH)
            drawLine(axisColor, Offset(zeroX, padTop), Offset(zeroX, padTop + plotH), 2f)
            drawLine(axisColor, Offset(padLeft, zeroY), Offset(padLeft + plotW, zeroY), 2f)

            // Numeric tick labels
            val native = drawContext.canvas.nativeCanvas
            val tickPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                textSize = 22f
                color = tickColorInt
                typeface = android.graphics.Typeface.MONOSPACE
            }
            tickPaint.textAlign = android.graphics.Paint.Align.RIGHT
            for (i in 0..steps step 2) {
                val yv = bounds.yMax - ySpan * i / steps
                val yOffset = if (i == steps) -2f else if (i == 0) 14f else 7f
                native.drawText("%.1f".format(yv), padLeft - 10f, padTop + (plotH / steps) * i + yOffset, tickPaint)
            }
            for (i in 0..steps step 2) {
                val xv = bounds.xMin + xSpan * i / steps
                tickPaint.textAlign = when (i) {
                    0 -> android.graphics.Paint.Align.LEFT
                    steps -> android.graphics.Paint.Align.RIGHT
                    else -> android.graphics.Paint.Align.CENTER
                }
                native.drawText("%.2f".format(xv), padLeft + (plotW / steps) * i, padTop + plotH + 34f, tickPaint)
            }

            if (viewModel.boundaryCurves.isEmpty()) return@Canvas

            val lowerCurve = viewModel.boundaryCurves.find { it.id == "lower" }
            val upperCurve = viewModel.boundaryCurves.find { it.id == "upper" }
            val leftCurve = viewModel.boundaryCurves.find { it.id == "left" }
            val rightCurve = viewModel.boundaryCurves.find { it.id == "right" }

            // Luminous translucent shaded region
            if (lowerCurve != null && upperCurve != null && lowerCurve.points.isNotEmpty()) {
                val path = Path()
                lowerCurve.points.forEachIndexed { i, p ->
                    if (i == 0) path.moveTo(xToPx(p.x), yToPx(p.y)) else path.lineTo(xToPx(p.x), yToPx(p.y))
                }
                for (i in upperCurve.points.size - 1 downTo 0) {
                    val p = upperCurve.points[i]
                    path.lineTo(xToPx(p.x), yToPx(p.y))
                }
                path.close()
                drawPath(path, regionColor.copy(alpha = 0.24f), style = Fill)
            }

            // Animated glowing vertical scanning strip
            if (lowerCurve != null && upperCurve != null && lowerCurve.points.isNotEmpty()) {
                val idx = (stripProgress * (lowerCurve.points.size - 1)).toInt()
                val p1 = lowerCurve.points[idx]
                val p2 = upperCurve.points[idx]
                drawLine(
                    color = regionColor.copy(alpha = 0.22f),
                    start = Offset(xToPx(p1.x), yToPx(p1.y)),
                    end = Offset(xToPx(p2.x), yToPx(p2.y)),
                    strokeWidth = 18f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = regionColor.copy(alpha = 0.85f),
                    start = Offset(xToPx(p1.x), yToPx(p1.y)),
                    end = Offset(xToPx(p2.x), yToPx(p2.y)),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }

            // Dashed outer bounds (vertical for dy dx, horizontal for dx dy) in tertiary color
            listOfNotNull(leftCurve, rightCurve).forEach { curve ->
                val p0 = curve.points.firstOrNull() ?: return@forEach
                val p1 = curve.points.lastOrNull() ?: return@forEach
                drawLine(
                    color = boundColor,
                    start = Offset(xToPx(p0.x), yToPx(p0.y)),
                    end = Offset(xToPx(p1.x), yToPx(p1.y)),
                    strokeWidth = 3f,
                    pathEffect = dash
                )
            }

            // Lower & upper boundary curves
            listOfNotNull(lowerCurve to lowerColor, upperCurve to upperColor).forEach { (curve, col) ->
                if (curve == null) return@forEach
                val path = Path()
                curve.points.forEachIndexed { i, p ->
                    val px = xToPx(p.x)
                    val py = yToPx(p.y)
                    if (px.isFinite() && py.isFinite()) {
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                }
                drawPath(path, col, style = Stroke(width = 5f, cap = StrokeCap.Round))
            }

            // Pill-backed curve labels (zero overlap with lines)
            fun drawPillLabel(text: String, cx: Float, cy: Float, textCol: Color) {
                val p = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textSize = 23f
                    color = textCol.toArgb()
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
                }
                val tw = p.measureText(text)
                val padX = 12f
                val h = 30f
                val clampedX = cx.coerceIn(padLeft + 4f, (padLeft + plotW - tw - 2 * padX).coerceAtLeast(padLeft + 4f))
                val clampedY = cy.coerceIn(padTop + 4f, (padTop + plotH - h - 4f).coerceAtLeast(padTop + 4f))
                val bgPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = pillBgInt
                    style = android.graphics.Paint.Style.FILL
                }
                val borderPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = textCol.copy(alpha = 0.55f).toArgb()
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 1.5f
                }
                val rect = android.graphics.RectF(clampedX, clampedY, clampedX + tw + 2 * padX, clampedY + h)
                native.drawRoundRect(rect, 15f, 15f, bgPaint)
                native.drawRoundRect(rect, 15f, 15f, borderPaint)
                native.drawText(text, clampedX + padX, clampedY + h - 8f, p)
            }

            if (upperCurve != null && upperCurve.points.isNotEmpty()) {
                val mid = upperCurve.points[upperCurve.points.size / 2]
                drawPillLabel(upperCurve.equation, xToPx(mid.x) - 36f, yToPx(mid.y) - 42f, upperColor)
            }
            if (rightCurve != null && rightCurve.points.isNotEmpty()) {
                val top = rightCurve.points.last()
                drawPillLabel(rightCurve.equation, xToPx(top.x) - 48f, yToPx(top.y) + 12f, boundColor)
            }
        }
    }
}

@Composable
fun Surface3DCanvas(viewModel: DoubleIntegrationViewModel, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    var yaw by remember { mutableFloatStateOf(0.72f) }
    var pitch by remember { mutableFloatStateOf(0.55f) }

    val gridCol = cs.outline.copy(alpha = 0.25f)
    val lowCol = cs.primary
    val highCol = cs.secondary
    val baseCol = cs.tertiary

    Box(
        modifier = modifier
            .background(lc.surfaceCanvas, RoundedCornerShape(16.dp))
            .border(1.dp, cs.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    yaw += drag.x * 0.01f
                    pitch = (pitch + drag.y * 0.008f).coerceIn(0.22f, 1.35f)
                }
            }
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val mesh = viewModel.surfaceMesh
            if (mesh.size < 2 || mesh.first().size < 2) return@Canvas

            val all = mesh.flatten()
            val xMin = all.minOf { it.x }
            val xMax = all.maxOf { it.x }.let { if (it - xMin < 1e-4f) xMin + 1f else it }
            val yMin = all.minOf { it.y }
            val yMax = all.maxOf { it.y }.let { if (it - yMin < 1e-4f) yMin + 1f else it }
            val zMin = minOf(0f, viewModel.zMin)
            val zMax = maxOf(viewModel.zMax, zMin + 0.5f)
            val xMid = (xMin + xMax) / 2f
            val yMid = (yMin + yMax) / 2f
            val zMid = (zMin + zMax) / 2f
            val xSpan = (xMax - xMin).coerceAtLeast(1e-4f)
            val ySpan = (yMax - yMin).coerceAtLeast(1e-4f)
            val zSpan = (zMax - zMin).coerceAtLeast(1e-4f)

            val scaleBase = 1f
            val cyaw = cos(yaw); val syaw = sin(yaw)
            val cpitch = cos(pitch); val spitch = sin(pitch)

            fun rawProject(x: Float, y: Float, z: Float): Offset {
                val nx = (x - xMid) / (xSpan * 0.5f)
                val ny = (y - yMid) / (ySpan * 0.5f)
                val nz = (z - zMid) / (zSpan * 0.5f) * 0.72f
                val rx = nx * cyaw - ny * syaw
                val ry = nx * syaw + ny * cyaw
                val py = ry * spitch - nz * cpitch
                return Offset(rx * scaleBase, py * scaleBase)
            }

            // Auto-fit projected 3D bounding box (both surface & z=0 footprint) with generous padding
            val rawPts = all.flatMap { listOf(rawProject(it.x, it.y, it.z), rawProject(it.x, it.y, 0f)) }
            val rMinX = rawPts.minOf { it.x }
            val rMaxX = rawPts.maxOf { it.x }
            val rMinY = rawPts.minOf { it.y }
            val rMaxY = rawPts.maxOf { it.y }
            val rW = (rMaxX - rMinX).coerceAtLeast(1e-3f)
            val rH = (rMaxY - rMinY).coerceAtLeast(1e-3f)
            val padTopPx = 30f
            val padSidePx = 24f
            val padBotPx = 16f
            val availW = (size.width - padSidePx * 2).coerceAtLeast(10f)
            val availH = (size.height - padTopPx - padBotPx).coerceAtLeast(10f)
            val fitScale = minOf(availW / rW, availH / rH)
            val rCx = (rMinX + rMaxX) / 2f
            val rCy = (rMinY + rMaxY) / 2f
            val outCx = size.width / 2f
            val outCy = padTopPx + availH / 2f

            fun project(x: Float, y: Float, z: Float): Offset {
                val p = rawProject(x, y, z)
                return Offset(outCx + (p.x - rCx) * fitScale, outCy + (p.y - rCy) * fitScale)
            }

            // Draw base footprint mesh on z = 0 plane
            val rows = mesh.size
            val cols = mesh.first().size
            for (i in 0 until rows step 2) {
                val p = Path()
                for (j in 0 until cols) {
                    val pt = mesh[i][j]
                    val pr = project(pt.x, pt.y, 0f)
                    if (j == 0) p.moveTo(pr.x, pr.y) else p.lineTo(pr.x, pr.y)
                }
                drawPath(p, baseCol.copy(alpha = 0.25f), style = Stroke(1.5f))
            }

            // Draw translucent shaded surface quads (painter order simplified)
            for (i in 0 until rows - 1) {
                for (j in 0 until cols - 1) {
                    val a = mesh[i][j]
                    val b = mesh[i + 1][j]
                    val c = mesh[i + 1][j + 1]
                    val d = mesh[i][j + 1]
                    val zAvg = (a.z + b.z + c.z + d.z) * 0.25f
                    val t = ((zAvg - zMin) / zSpan).coerceIn(0f, 1f)
                    val col = lerp(lowCol, highCol, t)
                    val quad = Path().apply {
                        val pa = project(a.x, a.y, a.z)
                        val pb = project(b.x, b.y, b.z)
                        val pc = project(c.x, c.y, c.z)
                        val pd = project(d.x, d.y, d.z)
                        moveTo(pa.x, pa.y)
                        lineTo(pb.x, pb.y)
                        lineTo(pc.x, pc.y)
                        lineTo(pd.x, pd.y)
                        close()
                    }
                    drawPath(quad, col.copy(alpha = 0.24f), style = Fill)
                    drawPath(quad, col.copy(alpha = 0.72f), style = Stroke(1.2f))
                }
            }

            // Vertical corners dropping down to base z=0
            val corners = listOf(mesh.first().first(), mesh.first().last(), mesh.last().first(), mesh.last().last())
            corners.forEach { pt ->
                drawLine(gridCol, project(pt.x, pt.y, 0f), project(pt.x, pt.y, pt.z), 1.6f)
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .background(lc.glassFillStrong.copy(alpha = 0.85f), CircleShape)
                .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Text(
                text = "Drag to orbit · z∈[${"%.1f".format(viewModel.zMin)}, ${"%.1f".format(viewModel.zMax)}]",
                style = GrapherMono.Small,
                fontSize = 10.sp,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ConvergenceCanvas(viewModel: DoubleIntegrationViewModel, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    val gridCol = cs.outline.copy(alpha = 0.35f)
    val tickInt = cs.onSurfaceVariant.toArgb()
    val simpCol = cs.secondary
    val trapCol = cs.primary
    val midCol = cs.tertiary

    Box(
        modifier = modifier
            .background(lc.surfaceCanvas, RoundedCornerShape(16.dp))
            .border(1.dp, cs.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val data = viewModel.convergenceData
            if (data.size < 2) return@Canvas

            val padL = 96f; val padR = 26f; val padT = 30f; val padB = 38f
            val pw = size.width - padL - padR
            val ph = size.height - padT - padB
            val vals = data.flatMap { listOf(it.simpson, it.trapezoidal, it.midpoint) }.filter { it.isFinite() }
            if (vals.isEmpty()) return@Canvas
            val minV = vals.minOrNull()!!
            val maxV = vals.maxOrNull()!!
            val span = (maxV - minV).let { if (it < 1e-6) 0.01 else it }
            val lo = minV - span * 0.15
            val hi = maxV + span * 0.15
            val minN = data.first().n.toFloat()
            val maxN = data.last().n.toFloat().coerceAtLeast(minN + 1f)

            fun tx(n: Int) = padL + ((n - minN) / (maxN - minN)) * pw
            fun ty(v: Double) = padT + ph - ((v - lo) / (hi - lo)).toFloat() * ph

            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            val native = drawContext.canvas.nativeCanvas
            val tickPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                textSize = 20f
                color = tickInt
                typeface = android.graphics.Typeface.MONOSPACE
            }
            for (i in 0..2) {
                val gy = padT + ph * i / 2f
                drawLine(gridCol, Offset(padL, gy), Offset(padL + pw, gy), 1.1f, pathEffect = dash)
                tickPaint.textAlign = android.graphics.Paint.Align.RIGHT
                native.drawText("%.4f".format(hi - (hi - lo) * i / 2.0), padL - 8f, gy + 7f, tickPaint)
            }
            tickPaint.textAlign = android.graphics.Paint.Align.CENTER
            data.forEach { pt ->
                native.drawText("n=${pt.n}", tx(pt.n), padT + ph + 26f, tickPaint)
            }

            fun drawSeries(col: Color, selector: (ConvergencePoint) -> Double) {
                val path = Path()
                var started = false
                data.forEach { pt ->
                    val v = selector(pt)
                    if (v.isFinite()) {
                        val px = tx(pt.n); val py = ty(v)
                        if (!started) { path.moveTo(px, py); started = true } else path.lineTo(px, py)
                        drawCircle(col, 5f, Offset(px, py))
                    }
                }
                if (started) drawPath(path, col, style = Stroke(3.6f, cap = StrokeCap.Round))
            }
            drawSeries(trapCol) { it.trapezoidal }
            drawSeries(midCol) { it.midpoint }
            drawSeries(simpCol) { it.simpson }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Simpson" to simpCol, "Trap" to trapCol, "Mid" to midCol).forEach { (lbl, col) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.size(7.dp).background(col, CircleShape))
                    Text(lbl, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = cs.onSurfaceVariant)
                }
            }
        }
    }
}
