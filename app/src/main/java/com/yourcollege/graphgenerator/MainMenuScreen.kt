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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    navController: NavController,
    engineeringViewModel: EngineeringViewModel,
    gameViewModel: GameViewModel
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    val (isDark, toggleTheme) = LocalThemeToggle.current
    var showAbout by remember { mutableStateOf(false) }

    val clearedLevels = remember(gameViewModel.highScores.size) {
        gameViewModel.highScores.values.count { it >= GameViewModel.LEVEL_UP_THRESHOLD }
    }
    val savedDatasets = remember { DatasetStore.listNames(context) }
    val activePoints = engineeringViewModel.dataPoints.toList()
    val hasActivePlot = activePoints.isNotEmpty()
    val hasSavedDataset = savedDatasets.isNotEmpty()

    val resumeBannerText = remember(savedDatasets, activePoints) {
        when {
            activePoints.isNotEmpty() -> {
                val fit = EngineeringAnalytics.bestFit(
                    activePoints.map { it.x to it.yValues.getOrElse(0) { 0.0 } }
                )
                if (fit != null) {
                    "Resume plot · ${activePoints.size} pts · ${fit.type.shortLabel} R²=${"%.3f".format(fit.rSquared)}"
                } else {
                    "Resume plot · ${activePoints.size} pts"
                }
            }
            savedDatasets.isNotEmpty() -> "Load saved · ${savedDatasets.last()}"
            else -> null
        }
    }

    // Single continuous periodic clock: phase ∈ [0, 1) mapped to θ = 2π·phase.
    // Every animated motion uses integer multiples of θ so frame 1.0 == frame 0.0 seamlessly
    // with zero jumps, resets, or hard direction reversals.
    val ambient = rememberInfiniteTransition(label = "homeAmbient")
    val phase by ambient.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val angle = (phase * 2.0 * PI).toFloat()
    val smoothSweep = 0.5f - 0.40f * cos(angle)

    // Full-screen Command Canvas — fills vertically with balanced visual rhythm
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── 1. Crisp Header ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Grapher",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = "Plot · Integrate · Match · Scan",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassIconButton(
                    icon = ThemeIcons.Help,
                    contentDescription = "Formula help and about Grapher",
                    size = 40.dp,
                    iconSize = 20.dp,
                    onClick = { showAbout = true }
                )
                GlassIconButton(
                    icon = if (isDark) ThemeIcons.Sun else ThemeIcons.Moon,
                    contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme",
                    size = 40.dp,
                    iconSize = 20.dp,
                    onClick = toggleTheme
                )
            }
        }

        // ── 2. Conditional Resume Pill (only shown when active plot or saved dataset exists) ──
        if (resumeBannerText != null) {
            GlassPressSurface(
                onClick = {
                    if (hasSavedDataset && !hasActivePlot) {
                        val csv = DatasetStore.load(context, savedDatasets.last())
                        if (csv != null) engineeringViewModel.importCsv(csv)
                    }
                    navController.navigate("engineering_plot")
                },
                shape = CircleShape,
                fillColor = lc.glassFillSoft,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(cs.secondary, CircleShape)
                        )
                        Text(
                            text = resumeBannerText,
                            style = GrapherMono.Small,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = ThemeIcons.ChevronRight,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // ── 3. Tall Live Hero Card: Multi-Plot Studio ──
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.18f),
            shape = RoundedCornerShape(26.dp),
            contentPadding = PaddingValues(16.dp),
            onClick = { navController.navigate("engineering_plot") }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Multi-Plot Studio",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Text(
                            text = if (hasActivePlot) {
                                "${engineeringViewModel.yAxisTitle} vs ${engineeringViewModel.xAxisTitle} · ${activePoints.size} points"
                            } else {
                                "Up to 5 series · Auto curve fit · Theory overlay"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    GlassPressSurface(
                        onClick = { navController.navigate("engineering_plot") },
                        shape = CircleShape,
                        fillColor = cs.primary,
                        solidAccent = true,
                        shadowElevation = 8.dp,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = ThemeIcons.Add,
                            contentDescription = "Open Multi-Plot",
                            tint = cs.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Expansive live preview canvas (plots real active data or animated multi-series demo)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(lc.surfaceCanvas.copy(alpha = if (lc.isDark) 0.78f else 0.88f))
                        .border(1.dp, cs.outline.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                        .padding(10.dp)
                ) {
                    HeroPlotPreviewCanvas(
                        points = activePoints,
                        angle = angle,
                        primary = cs.primary,
                        secondary = cs.secondary,
                        tertiary = cs.tertiary,
                        gridColor = cs.outline.copy(alpha = 0.28f),
                        modifier = Modifier.fillMaxSize()
                    )
                    // Corner status chip
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(
                                if (hasActivePlot) cs.secondaryContainer.copy(alpha = 0.88f)
                                else cs.primaryContainer.copy(alpha = 0.78f),
                                CircleShape
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (hasActivePlot) "Live Data" else "5 Series",
                            style = GrapherMono.Small,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasActivePlot) cs.onSecondaryContainer else cs.onPrimaryContainer
                        )
                    }
                }

                // Feature capability pills row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniBadge("Curve Fit", cs.primaryContainer, cs.onPrimaryContainer)
                        MiniBadge("CSV · PDF", cs.surfaceContainer, cs.onSurfaceVariant)
                        MiniBadge("y = f(x)", cs.tertiaryContainer, cs.onTertiaryContainer)
                    }
                    Text(
                        text = "Open →",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.primary
                    )
                }
            }
        }

        // ── 4. Rich Side-by-Side Preview Tiles: Visualizer & Graph Match ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.95f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Visualizer Card with live shaded integral + scanning strip
            GlassCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(14.dp),
                onClick = { navController.navigate("double_integration") }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Visualizer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        MiniBadge("dy dx", cs.secondaryContainer, cs.onSecondaryContainer)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(lc.surfaceCanvas.copy(alpha = if (lc.isDark) 0.75f else 0.86f))
                            .border(1.dp, cs.outline.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .padding(8.dp)
                    ) {
                        IntegralMiniPreview(
                            sweep = smoothSweep,
                            regionColor = cs.secondary,
                            curveColor = cs.primary,
                            gridColor = cs.outline.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Text(
                        text = "Simpson · Trap · Mid",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Graph Match Card with live pulsing target + drawing wave
            GlassCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(14.dp),
                onClick = { navController.navigate("science_game") }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Graph Match",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            maxLines = 1
                        )
                        MiniBadge(
                            text = "$clearedLevels/${GameViewModel.MAX_LEVEL}",
                            bg = cs.tertiaryContainer,
                            fg = cs.onTertiaryContainer,
                            mono = true
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(lc.surfaceCanvas.copy(alpha = if (lc.isDark) 0.75f else 0.86f))
                            .border(1.dp, cs.outline.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .padding(8.dp)
                    ) {
                        GameWaveMiniPreview(
                            angle = angle,
                            targetColor = cs.tertiary,
                            userColor = cs.secondary,
                            gridColor = cs.outline.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Text(
                        text = "3 packs · Sandbox",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // ── 5. Compact Scan Table OCR Card with Live Viewfinder Preview ──
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(102.dp),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(14.dp),
            onClick = { navController.navigate("scan_graph") }
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Scan Table OCR",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        MiniBadge("ML Kit", cs.surfaceContainer, cs.onSurfaceVariant)
                    }
                    Text(
                        text = "Camera & photo · Live cell boxes · Multi-series",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Miniature live viewfinder preview with corner brackets + OCR boxes + laser beam
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 68.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(lc.surfaceCanvas.copy(alpha = if (lc.isDark) 0.8f else 0.9f))
                        .border(1.dp, cs.outline.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                        .padding(6.dp)
                ) {
                    ScanMiniPreview(
                        sweep = smoothSweep,
                        accent = cs.secondary,
                        boxColor = cs.primary,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // ── 6. Quick-Start Action Strip ──
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(
                text = "QUICK START",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.1.sp,
                    fontSize = 10.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickStartChip(
                    label = "Sample Plot",
                    dotColor = cs.primary,
                    onClick = {
                        engineeringViewModel.replaceWithScannedData(
                            "Current I (A)",
                            listOf("Ch 1", "Ch 2"),
                            listOf(
                                EngineeringDataPoint(x = 0.5, yValues = listOf(1.12, 0.98)),
                                EngineeringDataPoint(x = 1.0, yValues = listOf(2.18, 1.94)),
                                EngineeringDataPoint(x = 1.5, yValues = listOf(3.15, 2.88)),
                                EngineeringDataPoint(x = 2.0, yValues = listOf(4.22, 3.86)),
                                EngineeringDataPoint(x = 2.5, yValues = listOf(5.18, 4.74))
                            )
                        )
                        engineeringViewModel.yAxisTitle = "Voltage V (V)"
                        engineeringViewModel.showTrendline = true
                        engineeringViewModel.fitMode = EngineeringAnalytics.FitMode.AUTO
                        navController.navigate("engineering_plot")
                    }
                )
                QuickStartChip(
                    label = "Sandbox",
                    dotColor = cs.tertiary,
                    onClick = {
                        if (!gameViewModel.isSandboxMode) gameViewModel.toggleSandboxMode()
                        navController.navigate("science_game")
                    }
                )
                QuickStartChip(
                    label = "2D Integral",
                    dotColor = cs.secondary,
                    onClick = { navController.navigate("double_integration") }
                )
                QuickStartChip(
                    label = "Signal Pack",
                    dotColor = cs.primary,
                    onClick = {
                        gameViewModel.selectPack(LevelPack.ELECTRONICS)
                        navController.navigate("science_game")
                    }
                )
                QuickStartChip(
                    label = "Photo OCR",
                    dotColor = cs.secondary,
                    onClick = { navController.navigate("scan_graph") }
                )
            }
        }

        // Subtle footer caption
        Text(
            text = "by Critical Bug",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant.copy(alpha = 0.6f),
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 2.dp)
        )
    }

    if (showAbout) {
        GlassDialogOverlay(
            visible = true,
            title = "About Grapher · v2.0",
            onDismiss = { showAbout = false },
            actions = {
                Button(onClick = { showAbout = false }, shape = CircleShape) { Text("Got it") }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Scientific Grapher Suite by Critical Bug — built with Kotlin, Jetpack Compose, and PrismalAGSL liquid glass.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                HorizontalDivider(color = cs.outline.copy(alpha = 0.25f))
                Text("Supported Math Syntax", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(
                    "Functions: sin(x), cos(x), tan(x), sec(x), csc(x), cot(x), log(x), exp(x), sqrt(x), abs(x)\n" +
                        "Constants: pi, e\n" +
                        "Operators: +  -  *  /  ^  ( )\n" +
                        "Example: exp(-x/4)*sin(x)",
                    style = GrapherMono.Small,
                    color = cs.onSurface
                )
                HorizontalDivider(color = cs.outline.copy(alpha = 0.25f))
                Text("Tips", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(
                    "• Multi-Plot: tap any point to inspect (x, y) & residual Δy.\n" +
                        "• Visualizer: switch to 3D Surface and drag to orbit.\n" +
                        "• Sandbox: tap the range pill to edit xMin/xMax or add f₂/f₃.\n" +
                        "• Long-press the app icon for quick launcher shortcuts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MiniBadge(
    text: String,
    bg: Color,
    fg: Color,
    mono: Boolean = false
) {
    Box(
        modifier = Modifier
            .background(bg.copy(alpha = 0.78f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = if (mono) GrapherMono.Small else MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickStartChip(
    label: String,
    dotColor: Color,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    GlassPressSurface(
        onClick = onClick,
        shape = CircleShape,
        fillColor = lc.glassFill,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HeroPlotPreviewCanvas(
    points: List<EngineeringDataPoint>,
    angle: Float,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 6f
        val pw = w - pad * 2
        val ph = h - pad * 2

        // Crisp subtle grid
        val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
        for (i in 0..4) {
            val gy = pad + ph * i / 4f
            val gx = pad + pw * i / 4f
            drawLine(gridColor, Offset(pad, gy), Offset(w - pad, gy), 1f, pathEffect = dash)
            drawLine(gridColor, Offset(gx, pad), Offset(gx, h - pad), 1f, pathEffect = dash)
        }

        if (points.size >= 2) {
            // Render actual user data series + dashed best-fit line
            val sorted = points.sortedBy { it.x }
            val minX = sorted.first().x
            val maxX = sorted.last().x.let { if (it - minX < 1e-9) minX + 1.0 else it }
            val allYs = sorted.flatMap { it.yValues }.filter { it.isFinite() }
            val minY = allYs.minOrNull() ?: 0.0
            val maxY = allYs.maxOrNull()?.let { if (it - minY < 1e-9) minY + 1.0 else it } ?: 1.0
            val yPad = (maxY - minY) * 0.12
            val loY = minY - yPad
            val hiY = maxY + yPad
            fun tx(x: Double) = pad + ((x - minX) / (maxX - minX)).toFloat() * pw
            fun ty(y: Double) = pad + ph - ((y - loY) / (hiY - loY)).toFloat() * ph

            val colors = listOf(primary, tertiary, secondary)
            val seriesCount = (sorted.firstOrNull()?.yValues?.size ?: 1).coerceAtMost(3)
            for (s in 0 until seriesCount) {
                val path = Path()
                sorted.forEachIndexed { i, p ->
                    val y = p.yValues.getOrElse(s) { 0.0 }
                    if (i == 0) path.moveTo(tx(p.x), ty(y)) else path.lineTo(tx(p.x), ty(y))
                }
                drawPath(path, colors[s % colors.size], style = Stroke(4.5f, cap = StrokeCap.Round))
                sorted.forEach { p ->
                    val y = p.yValues.getOrElse(s) { 0.0 }
                    drawCircle(colors[s % colors.size], 4.5f, Offset(tx(p.x), ty(y)))
                }
            }

            EngineeringAnalytics.bestFit(sorted.map { it.x to it.yValues.getOrElse(0) { 0.0 } })?.let { fit ->
                val fp = Path()
                var started = false
                for (i in 0..40) {
                    val x = minX + (maxX - minX) * i / 40.0
                    val y = fit.predict(x)
                    if (y.isFinite()) {
                        if (!started) {
                            fp.moveTo(tx(x), ty(y)); started = true
                        } else {
                            fp.lineTo(tx(x), ty(y))
                        }
                    }
                }
                drawPath(
                    fp,
                    secondary,
                    style = Stroke(3.2f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                )
            }
        } else {
            // Seamlessly looping multi-series engineering preview (exact 2π period)
            val fillPath = Path()
            val s1 = Path()
            val s2 = Path()
            val s3 = Path()
            val steps = 64
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = pad + t * pw
                val y1 = pad + ph * (0.78f - 0.52f * t - 0.12f * sin(t * 5.2f + angle))
                val y2 = pad + ph * (0.85f - 0.58f * t - 0.04f * cos(t * 4.0f))
                val y3 = pad + ph * (0.62f - 0.25f * t + 0.16f * sin(t * 6.5f - angle))
                if (i == 0) {
                    s1.moveTo(x, y1)
                    s2.moveTo(x, y2)
                    s3.moveTo(x, y3)
                    fillPath.moveTo(x, h - pad)
                    fillPath.lineTo(x, y1)
                } else {
                    s1.lineTo(x, y1)
                    s2.lineTo(x, y2)
                    s3.lineTo(x, y3)
                    fillPath.lineTo(x, y1)
                }
            }
            fillPath.lineTo(w - pad, h - pad)
            fillPath.close()
            drawPath(
                fillPath,
                brush = Brush.verticalGradient(listOf(primary.copy(alpha = 0.20f), Color.Transparent)),
                style = Fill
            )
            drawPath(s3, tertiary.copy(alpha = 0.85f), style = Stroke(3.2f, cap = StrokeCap.Round))
            drawPath(
                s2,
                secondary,
                style = Stroke(3.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            )
            drawPath(s1, primary, style = Stroke(4.8f, cap = StrokeCap.Round))

            // Glowing tracer node gliding smoothly back and forth (zero teleport at edges)
            val tt = 0.5f - 0.44f * cos(angle)
            val mx = pad + tt * pw
            val my = pad + ph * (0.78f - 0.52f * tt - 0.12f * sin(tt * 5.2f + angle))
            drawCircle(primary.copy(alpha = 0.28f), radius = 12f, center = Offset(mx, my))
            drawCircle(secondary, radius = 4.5f, center = Offset(mx, my))
        }
    }
}

@Composable
private fun IntegralMiniPreview(
    sweep: Float,
    regionColor: Color,
    curveColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 4f
        val pw = w - pad * 2
        val ph = h - pad * 2
        val baseY = h - pad - ph * 0.12f

        // Axes
        drawLine(gridColor, Offset(pad, baseY), Offset(w - pad, baseY), 1.4f)
        drawLine(gridColor, Offset(pad + pw * 0.08f, pad), Offset(pad + pw * 0.08f, h - pad), 1.4f)

        val steps = 40
        val startX = pad + pw * 0.08f
        val spanW = pw * 0.84f
        val area = Path().apply { moveTo(startX, baseY) }
        val curve = Path()
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = startX + t * spanW
            val y = baseY - sin(t * PI * 0.82).toFloat() * ph * 0.72f
            area.lineTo(x, y)
            if (i == 0) curve.moveTo(x, y) else curve.lineTo(x, y)
        }
        area.lineTo(startX + spanW, baseY)
        area.close()
        drawPath(area, regionColor.copy(alpha = 0.26f), style = Fill)

        // Sweeping scanning strip
        val st = sweep.coerceIn(0.05f, 0.95f)
        val sx = startX + st * spanW
        val sy = baseY - sin(st * PI * 0.82).toFloat() * ph * 0.72f
        drawLine(regionColor.copy(alpha = 0.28f), Offset(sx, baseY), Offset(sx, sy), 12f, cap = StrokeCap.Round)
        drawLine(regionColor, Offset(sx, baseY), Offset(sx, sy), 3.2f, cap = StrokeCap.Round)

        drawPath(curve, curveColor, style = Stroke(4f, cap = StrokeCap.Round))
    }
}

@Composable
private fun GameWaveMiniPreview(
    angle: Float,
    targetColor: Color,
    userColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 4f
        val midY = h / 2f
        val amp = (h - pad * 2) * 0.34f
        val pw = w - pad * 2

        // Axes
        drawLine(gridColor, Offset(pad, midY), Offset(w - pad, midY), 1.4f)
        drawLine(gridColor, Offset(w / 2f, pad), Offset(w / 2f, h - pad), 1.4f)

        val steps = 48
        val target = Path()
        val user = Path()
        // Smooth harmonic "tuning into target" motion — continuous forever with zero snap
        val phaseErr = 0.28f * sin(angle)
        val ampFactor = 0.90f + 0.10f * cos(angle)
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = pad + t * pw
            val u = ((t * 2.0 - 1.0) * PI).toFloat()
            val yTarget = midY - sin(u) * amp
            val yUser = midY - sin(u + phaseErr) * amp * ampFactor
            if (i == 0) {
                target.moveTo(x, yTarget)
                user.moveTo(x, yUser)
            } else {
                target.lineTo(x, yTarget)
                user.lineTo(x, yUser)
            }
        }

        val targetAlpha = 0.65f + 0.20f * cos(angle)
        drawPath(
            target,
            targetColor.copy(alpha = targetAlpha),
            style = Stroke(3.2f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f)))
        )
        drawPath(user, userColor, style = Stroke(4f, cap = StrokeCap.Round))

        // Glowing tracer dot sliding gracefully along the user curve
        val tt = 0.5f - 0.44f * sin(angle)
        val tx = pad + tt * pw
        val tu = ((tt * 2.0 - 1.0) * PI).toFloat()
        val ty = midY - sin(tu + phaseErr) * amp * ampFactor
        drawCircle(userColor.copy(alpha = 0.28f), radius = 10f, center = Offset(tx, ty))
        drawCircle(userColor, radius = 4f, center = Offset(tx, ty))
    }
}

@Composable
private fun ScanMiniPreview(
    sweep: Float,
    accent: Color,
    boxColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val m = 2f
        val len = 10f
        val st = 2.6f

        // Miniature L-shaped optical brackets
        drawLine(accent, Offset(m, m), Offset(m + len, m), st, StrokeCap.Round)
        drawLine(accent, Offset(m, m), Offset(m, m + len), st, StrokeCap.Round)
        drawLine(accent, Offset(w - m, m), Offset(w - m - len, m), st, StrokeCap.Round)
        drawLine(accent, Offset(w - m, m), Offset(w - m, m + len), st, StrokeCap.Round)
        drawLine(accent, Offset(m, h - m), Offset(m + len, h - m), st, StrokeCap.Round)
        drawLine(accent, Offset(m, h - m), Offset(m, h - m - len), st, StrokeCap.Round)
        drawLine(accent, Offset(w - m, h - m), Offset(w - m - len, h - m), st, StrokeCap.Round)
        drawLine(accent, Offset(w - m, h - m), Offset(w - m, h - m - len), st, StrokeCap.Round)

        // 2x3 miniature OCR table cell boxes
        val cols = 3
        val rows = 2
        val gap = 4f
        val innerX = 9f
        val innerY = 10f
        val cellW = (w - innerX * 2 - gap * (cols - 1)) / cols
        val cellH = (h - innerY * 2 - gap * (rows - 1)) / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val col = if (r == 0) boxColor else accent
                drawRoundRect(
                    color = col.copy(alpha = 0.2f),
                    topLeft = Offset(innerX + c * (cellW + gap), innerY + r * (cellH + gap)),
                    size = Size(cellW, cellH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = col.copy(alpha = 0.72f),
                    topLeft = Offset(innerX + c * (cellW + gap), innerY + r * (cellH + gap)),
                    size = Size(cellW, cellH),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(1.2f)
                )
            }
        }

        // Scanning laser line
        val ly = 8f + (h - 16f) * sweep
        drawLine(accent.copy(alpha = 0.9f), Offset(5f, ly), Offset(w - 5f, ly), 2.4f, StrokeCap.Round)
    }
}
