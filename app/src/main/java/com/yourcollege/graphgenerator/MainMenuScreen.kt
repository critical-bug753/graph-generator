package com.yourcollege.graphgenerator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

    val clearedLevels = remember(gameViewModel.highScores.size) {
        gameViewModel.highScores.values.count { it >= GameViewModel.LEVEL_UP_THRESHOLD }
    }
    val savedDatasets = remember { DatasetStore.listNames(context) }
    val resumeLabel = remember(savedDatasets, engineeringViewModel.dataPoints.size) {
        when {
            engineeringViewModel.dataPoints.isNotEmpty() -> {
                val fit = EngineeringAnalytics.linearRegression(
                    engineeringViewModel.dataPoints.map { it.x to it.yValues.getOrElse(0) { 0.0 } }
                )
                if (fit != null) {
                    "Active plot · ${engineeringViewModel.dataPoints.size} pts · R²=${"%.3f".format(fit.rSquared)}"
                } else {
                    "Active plot · ${engineeringViewModel.dataPoints.size} pts"
                }
            }
            savedDatasets.isNotEmpty() -> "Last saved · ${savedDatasets.last()}"
            else -> "Ready · Tap Multi-Plot to start"
        }
    }

    // Zero-scroll single-screen Command Canvas matching Stitch HomeMenu.html
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal Floating Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Grapher",
                    style = MaterialTheme.typography.headlineLarge,
                    color = cs.onBackground
                )
                Text(
                    text = "Scientific Suite",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            GlassIconButton(
                icon = if (isDark) ThemeIcons.Sun else ThemeIcons.Moon,
                contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme",
                size = 40.dp,
                iconSize = 20.dp,
                onClick = toggleTheme
            )
        }

        // Asymmetric Liquid Glass Bento Layout
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            // 1. Hero Card: Multi-Plot Studio with live sparkline
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(16.dp),
                onClick = { navController.navigate("engineering_plot") }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Multi-Plot Studio",
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .background(cs.primaryContainer.copy(alpha = 0.78f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Up to 5 series",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onPrimaryContainer
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .liquidGlass(
                                    shape = CircleShape,
                                    fillColor = cs.primary.copy(alpha = if (lc.isDark) 0.22f else 0.14f),
                                    shadowElevation = 4.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Open Multi-Plot",
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Recessed sparkline graphic
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .background(lc.surfaceCanvas.copy(alpha = if (lc.isDark) 0.72f else 0.8f), RoundedCornerShape(16.dp))
                            .border(1.dp, cs.outline.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            // Series 1 (primary)
                            val p1 = Path().apply {
                                moveTo(0f, h * 0.84f)
                                cubicTo(w * 0.22f, h * 0.72f, w * 0.48f, h * 0.50f, w, h * 0.14f)
                            }
                            drawPath(p1, cs.primary, style = Stroke(5f, cap = StrokeCap.Round))
                            // Series 2 (secondary dashed)
                            val p2 = Path().apply {
                                moveTo(0f, h * 0.88f)
                                cubicTo(w * 0.26f, h * 0.52f, w * 0.56f, h * 0.42f, w, h * 0.28f)
                            }
                            drawPath(
                                p2,
                                cs.secondary,
                                style = Stroke(4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                            )
                            // Series 3 (tertiary)
                            val p3 = Path().apply {
                                moveTo(0f, h * 0.68f)
                                cubicTo(w * 0.30f, h * 0.86f, w * 0.62f, h * 0.58f, w, h * 0.42f)
                            }
                            drawPath(p3, cs.tertiary, style = Stroke(3.5f, cap = StrokeCap.Round))
                        }
                    }
                }
            }

            // 2. Side-by-side square glass tiles: Visualizer & Graph Match
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(148.dp),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(16.dp),
                    onClick = { navController.navigate("double_integration") }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(cs.secondaryContainer.copy(alpha = 0.78f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(22.dp)) {
                                val w = size.width
                                val h = size.height
                                val fillPath = Path().apply {
                                    moveTo(w * 0.62f, h * 0.8f)
                                    cubicTo(w * 0.7f, h * 0.5f, w * 0.82f, h * 0.42f, w * 0.94f, h * 0.42f)
                                    lineTo(w * 0.94f, h * 0.8f)
                                    close()
                                }
                                drawPath(fillPath, cs.secondary.copy(alpha = 0.32f), style = Fill)
                                drawPath(
                                    Path().apply {
                                        moveTo(w * 0.32f, h * 0.14f)
                                        cubicTo(w * 0.24f, h * 0.14f, w * 0.22f, h * 0.26f, w * 0.22f, h * 0.42f)
                                        lineTo(w * 0.22f, h * 0.64f)
                                        cubicTo(w * 0.22f, h * 0.76f, w * 0.18f, h * 0.86f, w * 0.1f, h * 0.86f)
                                    },
                                    cs.secondary,
                                    style = Stroke(3.6f, cap = StrokeCap.Round)
                                )
                                drawPath(
                                    Path().apply {
                                        moveTo(w * 0.62f, h * 0.14f)
                                        cubicTo(w * 0.54f, h * 0.14f, w * 0.52f, h * 0.26f, w * 0.52f, h * 0.42f)
                                        lineTo(w * 0.52f, h * 0.64f)
                                        cubicTo(w * 0.52f, h * 0.76f, w * 0.48f, h * 0.86f, w * 0.4f, h * 0.86f)
                                    },
                                    cs.secondary,
                                    style = Stroke(3.6f, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Visualizer",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .background(cs.secondaryContainer.copy(alpha = 0.78f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "2D Integrals",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(148.dp),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(16.dp),
                    onClick = { navController.navigate("science_game") }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(cs.tertiaryContainer.copy(alpha = 0.78f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = ThemeIcons.NavGame,
                                contentDescription = null,
                                tint = cs.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Graph Match",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .background(cs.tertiaryContainer.copy(alpha = 0.78f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "$clearedLevels/${GameViewModel.MAX_LEVEL} cleared",
                                    style = GrapherMono.Small,
                                    fontSize = 11.sp,
                                    color = cs.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // 3. Slim bottom glass tile: Scan Table OCR
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                onClick = { navController.navigate("scan_graph") }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(cs.surfaceContainer.copy(alpha = 0.75f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = ThemeIcons.NavScan,
                                contentDescription = null,
                                tint = cs.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Scan Table OCR",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                            Text(
                                text = "Camera & Photo",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = ThemeIcons.ChevronRight,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 4. Resume capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = CircleShape,
                        fillColor = lc.glassFillSoft,
                        shadowElevation = 6.dp
                    )
                    .clickable {
                        if (savedDatasets.isNotEmpty() && engineeringViewModel.dataPoints.isEmpty()) {
                            val csv = DatasetStore.load(context, savedDatasets.last())
                            if (csv != null) engineeringViewModel.importCsv(csv)
                        }
                        navController.navigate("engineering_plot")
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(cs.secondary, CircleShape)
                    )
                    Text(
                        text = resumeLabel,
                        style = GrapherMono.Small,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Ultra-subtle footer caption
        Text(
            text = "by Critical Bug",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant.copy(alpha = 0.7f),
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 4.dp)
        )
    }
}
