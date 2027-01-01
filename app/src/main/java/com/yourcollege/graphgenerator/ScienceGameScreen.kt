package com.yourcollege.graphgenerator

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController

private enum class KeyRole { DIGIT, OPERATOR, FUNCTION, VARIABLE, CONSTANT, CLEAR, EVAL }
private data class GameKey(val label: String, val role: KeyRole)

private val KEYPAD_ROWS = listOf(
    listOf(
        GameKey("sin(", KeyRole.FUNCTION),
        GameKey("cos(", KeyRole.FUNCTION),
        GameKey("tan(", KeyRole.FUNCTION),
        GameKey("log(", KeyRole.FUNCTION),
        GameKey("abs(", KeyRole.FUNCTION)
    ),
    listOf(
        GameKey("exp(", KeyRole.FUNCTION),
        GameKey("sqrt(", KeyRole.FUNCTION),
        GameKey("x", KeyRole.VARIABLE),
        GameKey("π", KeyRole.CONSTANT),
        GameKey("e", KeyRole.CONSTANT)
    ),
    listOf(
        GameKey("7", KeyRole.DIGIT),
        GameKey("8", KeyRole.DIGIT),
        GameKey("9", KeyRole.DIGIT),
        GameKey("/", KeyRole.OPERATOR),
        GameKey("(", KeyRole.OPERATOR)
    ),
    listOf(
        GameKey("4", KeyRole.DIGIT),
        GameKey("5", KeyRole.DIGIT),
        GameKey("6", KeyRole.DIGIT),
        GameKey("*", KeyRole.OPERATOR),
        GameKey(")", KeyRole.OPERATOR)
    ),
    listOf(
        GameKey("1", KeyRole.DIGIT),
        GameKey("2", KeyRole.DIGIT),
        GameKey("3", KeyRole.DIGIT),
        GameKey("-", KeyRole.OPERATOR),
        GameKey("^", KeyRole.OPERATOR)
    ),
    listOf(
        GameKey("C", KeyRole.CLEAR),
        GameKey("0", KeyRole.DIGIT),
        GameKey(".", KeyRole.DIGIT),
        GameKey("+", KeyRole.OPERATOR),
        GameKey("=", KeyRole.EVAL)
    )
)

@Composable
fun ScienceGameScreen(
    navController: NavController,
    viewModel: GameViewModel = viewModel()
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    val (isDark, toggleTheme) = LocalThemeToggle.current
    var showSandboxDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.attachPrefs(context)
        viewModel.onLevelUp = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        viewModel.onEquationInvalid = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    }

    val colorT = remember { Animatable(0f) }
    LaunchedEffect(viewModel.score, viewModel.isSandboxMode) {
        val target = when {
            viewModel.isSandboxMode -> 1f
            viewModel.score >= 90 -> 1f
            else -> (viewModel.score / 90f)
        }
        colorT.animateTo(target.coerceIn(0f, 1f), tween(300, easing = LinearEasing))
    }
    val userColor = lerp(cs.error, cs.secondary, colorT.value)

    val drawProgress = remember { Animatable(0f) }
    LaunchedEffect(viewModel.evaluateTrigger) {
        if (viewModel.livePreview) {
            drawProgress.snapTo(1f)
        } else {
            drawProgress.snapTo(0f)
            drawProgress.animateTo(1f, tween(900, easing = LinearEasing))
        }
    }

    // Zero-scroll single-screen layout matching Stitch GraphingGame.html
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Slim Floating Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (viewModel.isSandboxMode) "Sandbox · Free-Play"
                    else "Lvl ${viewModel.level} · ${viewModel.levelName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!viewModel.isSandboxMode) {
                    Box(
                        modifier = Modifier
                            .background(cs.secondaryContainer.copy(alpha = 0.85f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${viewModel.score}%",
                            style = GrapherMono.Small,
                            color = cs.onSecondaryContainer
                        )
                    }
                    val best = viewModel.highScores[viewModel.level] ?: 0
                    if (best > 0) {
                        Box(
                            modifier = Modifier
                                .liquidGlass(shape = CircleShape, shadowElevation = 2.dp)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Best $best%",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassIconButton(
                    icon = if (isDark) ThemeIcons.Sun else ThemeIcons.Moon,
                    contentDescription = "Toggle theme",
                    size = 34.dp,
                    iconSize = 16.dp,
                    onClick = toggleTheme
                )
                GlassIconButton(
                    icon = ThemeIcons.Share,
                    contentDescription = "Export PDF",
                    size = 34.dp,
                    iconSize = 16.dp,
                    onClick = {
                        GameReportExporter.exportGamePdf(
                            context = context,
                            targetEquation = viewModel.targetEquation,
                            userEquation = viewModel.userEquation,
                            score = viewModel.score,
                            level = viewModel.level,
                            targetPoints = viewModel.targetDataPoints,
                            userPoints = viewModel.userDataPoints,
                            xMin = viewModel.xMin,
                            xMax = viewModel.xMax
                        )
                    }
                )
            }
        }

        // Crisp Liquid Glass Graph Card (takes remaining flexible height so keypad never scrolls)
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(lc.surfaceCanvas, RoundedCornerShape(16.dp))
                    .border(1.dp, cs.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                GameCanvas(
                    targetPoints = viewModel.targetDataPoints,
                    userPoints = viewModel.userDataPoints,
                    xMin = viewModel.xMin,
                    xMax = viewModel.xMax,
                    userColor = userColor,
                    drawProgress = drawProgress.value,
                    extraCurves = if (viewModel.isSandboxMode) viewModel.extraSandboxPoints else emptyList(),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Pack Selector + Sandbox & Live-Preview Toggles (single slim strip)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LevelPack.entries.forEach { pack ->
                val active = !viewModel.isSandboxMode && viewModel.selectedPack == pack
                GlassPressSurface(
                    onClick = { viewModel.selectPack(pack) },
                    shape = CircleShape,
                    fillColor = if (active) cs.primary else lc.glassFillSoft,
                    solidAccent = active,
                    shadowElevation = if (active) 5.dp else 1.dp,
                    modifier = Modifier.height(25.dp)
                ) {
                    Text(
                        text = pack.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (active) cs.onPrimary else cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            GlassPressSurface(
                onClick = { viewModel.toggleSandboxMode() },
                shape = CircleShape,
                fillColor = if (viewModel.isSandboxMode) cs.tertiaryContainer else lc.glassFillSoft,
                shadowElevation = if (viewModel.isSandboxMode) 4.dp else 1.dp,
                modifier = Modifier.height(25.dp)
            ) {
                Text(
                    text = "Sandbox",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = if (viewModel.isSandboxMode) cs.onTertiaryContainer else cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp)
                )
            }
            GlassPressSurface(
                onClick = { viewModel.toggleLivePreview() },
                shape = CircleShape,
                fillColor = if (viewModel.livePreview) cs.secondaryContainer else lc.glassFillSoft,
                shadowElevation = if (viewModel.livePreview) 4.dp else 1.dp,
                modifier = Modifier.height(25.dp)
            ) {
                Text(
                    text = if (viewModel.livePreview) "Live ●" else "Live",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = if (viewModel.livePreview) cs.onSecondaryContainer else cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp)
                )
            }
        }

        // Pack-scoped Circular Glass Level Nodes + Hint
        if (!viewModel.isSandboxMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    viewModel.levelsInPack(viewModel.selectedPack).forEach { spec ->
                        val isCurrent = spec.id == viewModel.level
                        val cleared = (viewModel.highScores[spec.id] ?: 0) >= GameViewModel.LEVEL_UP_THRESHOLD
                        val fill = when {
                            isCurrent -> cs.primary
                            cleared -> cs.secondaryContainer.copy(alpha = 0.85f)
                            else -> lc.glassFillSoft
                        }
                        val fg = when {
                            isCurrent -> cs.onPrimary
                            cleared -> cs.onSecondaryContainer
                            else -> cs.onSurfaceVariant
                        }
                        GlassPressSurface(
                            onClick = { viewModel.selectLevel(spec.id) },
                            shape = CircleShape,
                            fillColor = fill,
                            solidAccent = isCurrent,
                            shadowElevation = if (isCurrent) 8.dp else 2.dp,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Text(
                                text = "${spec.id}",
                                style = GrapherMono.Small,
                                fontSize = 11.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = fg
                            )
                        }
                    }
                }
                GlassPressSurface(
                    onClick = { viewModel.showHint = !viewModel.showHint },
                    shape = CircleShape,
                    fillColor = lc.glassFill,
                    shadowElevation = 3.dp,
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        text = if (viewModel.showHint) "Hide" else "Hint",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        } else {
            // Compact Sandbox controls row: domain range + multi-curve overlay
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassPressSurface(
                    onClick = { showSandboxDialog = true },
                    shape = CircleShape,
                    fillColor = lc.glassFill,
                    shadowElevation = 3.dp,
                    modifier = Modifier.height(26.dp)
                ) {
                    Text(
                        text = "x∈[${"%.1f".format(viewModel.xMin)}, ${"%.1f".format(viewModel.xMax)}] · +f₂",
                        style = GrapherMono.Small,
                        fontSize = 10.sp,
                        color = cs.primary,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
                viewModel.extraSandboxEquations.forEachIndexed { idx, eq ->
                    GlassPressSurface(
                        onClick = { viewModel.removeExtraSandboxCurve(idx) },
                        shape = CircleShape,
                        fillColor = if (idx == 0) cs.primaryContainer else cs.tertiaryContainer,
                        shadowElevation = 2.dp,
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text(
                            text = "f${idx + 2}: $eq ×",
                            style = GrapherMono.Small,
                            fontSize = 10.sp,
                            color = if (idx == 0) cs.onPrimaryContainer else cs.onTertiaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }

        if (viewModel.showHint && viewModel.currentHint.isNotBlank()) {
            Text(
                text = "Hint: ${viewModel.currentHint}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.secondary,
                maxLines = 2,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        viewModel.errorMessage?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = cs.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Recessed Liquid Glass Calculator Display
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = RoundedCornerShape(16.dp), shadowElevation = 6.dp)
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "y = ${viewModel.userEquation.ifEmpty { "0" }}",
                style = GrapherMono.Large,
                color = if (viewModel.userEquation.isEmpty()) cs.onSurfaceVariant else cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            GlassPressSurface(
                onClick = { viewModel.backspace() },
                shape = CircleShape,
                fillColor = Color.Transparent,
                shadowElevation = 0.dp,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = ThemeIcons.Backspace,
                    contentDescription = "Backspace",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 5-Column Color-Coded Liquid Glass Math Keypad (6 compact rows, zero wrapping)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KEYPAD_ROWS.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { key ->
                        val bg = when (key.role) {
                            KeyRole.FUNCTION -> cs.secondaryContainer.copy(alpha = if (lc.isDark) 0.62f else 0.78f)
                            KeyRole.VARIABLE -> if (lc.isDark) Color(0x40FFFFFF) else Color(0xD9FFFFFF)
                            KeyRole.CONSTANT -> cs.tertiaryContainer.copy(alpha = if (lc.isDark) 0.62f else 0.78f)
                            KeyRole.OPERATOR -> cs.primaryContainer.copy(alpha = if (lc.isDark) 0.62f else 0.78f)
                            KeyRole.CLEAR -> cs.errorContainer.copy(alpha = if (lc.isDark) 0.72f else 0.85f)
                            KeyRole.EVAL -> cs.primary
                            KeyRole.DIGIT -> lc.glassFill
                        }
                        val fg = when (key.role) {
                            KeyRole.FUNCTION -> cs.onSecondaryContainer
                            KeyRole.VARIABLE -> cs.onSurface
                            KeyRole.CONSTANT -> cs.onTertiaryContainer
                            KeyRole.OPERATOR -> cs.onPrimaryContainer
                            KeyRole.CLEAR -> cs.onErrorContainer
                            KeyRole.EVAL -> cs.onPrimary
                            KeyRole.DIGIT -> cs.onSurface
                        }
                        val shape = if (key.role == KeyRole.EVAL) CircleShape else RoundedCornerShape(14.dp)
                        GlassPressSurface(
                            onClick = {
                                when (key.label) {
                                    "C" -> viewModel.clearEquation()
                                    "=" -> viewModel.evaluateUserEquation()
                                    "π" -> viewModel.appendToEquation("pi")
                                    "e" -> viewModel.appendToEquation("e")
                                    else -> viewModel.appendToEquation(key.label)
                                }
                            },
                            shape = shape,
                            fillColor = bg,
                            solidAccent = key.role == KeyRole.EVAL,
                            shadowElevation = if (key.role == KeyRole.EVAL) 10.dp else 4.dp,
                            blurRadius = 10.dp,
                            refractionHeight = 12.dp,
                            refractionAmount = 22.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Text(
                                text = key.label,
                                style = if (key.role == KeyRole.FUNCTION) GrapherMono.Small else GrapherMono.Medium,
                                color = fg,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSandboxDialog) {
        var minText by remember { mutableStateOf(viewModel.xMin.toString()) }
        var maxText by remember { mutableStateOf(viewModel.xMax.toString()) }
        var extraEq by remember { mutableStateOf("") }
        GlassDialogOverlay(
            visible = true,
            title = "Sandbox Range & Curves",
            onDismiss = { showSandboxDialog = false },
            actions = {
                TextButton(onClick = { showSandboxDialog = false }) { Text("Close") }
                Button(
                    shape = CircleShape,
                    onClick = {
                        val nMin = minText.toDoubleOrNull()
                        val nMax = maxText.toDoubleOrNull()
                        if (nMin != null && nMax != null && nMax - nMin >= 0.1) {
                            viewModel.setSandboxDomain(nMin, nMax)
                        }
                        if (extraEq.isNotBlank()) {
                            viewModel.addExtraSandboxCurve(extraEq)
                        }
                        showSandboxDialog = false
                    }
                ) { Text("Apply") }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassInputField(
                        label = "xMin",
                        value = minText,
                        onValueChange = { minText = it },
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    GlassInputField(
                        label = "xMax",
                        value = maxText,
                        onValueChange = { maxText = it },
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (viewModel.extraSandboxEquations.size < 2) {
                    GlassInputField(
                        label = "Overlay curve f${viewModel.extraSandboxEquations.size + 2}(x)",
                        value = extraEq,
                        onValueChange = { extraEq = it },
                        placeholder = "cos(x)"
                    )
                }
            }
        }
    }

    if (viewModel.levelComplete) {
        val isLastLevel = viewModel.level >= GameViewModel.MAX_LEVEL
        GlassDialogOverlay(
            visible = true,
            title = if (isLastLevel) "All Levels Complete!" else "Match Achieved!",
            onDismiss = { viewModel.dismissLevelComplete() },
            actions = {
                TextButton(onClick = { viewModel.dismissLevelComplete() }) {
                    Text("Inspect Curve")
                }
                Button(
                    shape = CircleShape,
                    onClick = {
                        if (isLastLevel) viewModel.dismissLevelComplete() else viewModel.advanceToNextLevel()
                    }
                ) {
                    Text(if (isLastLevel) "Keep Playing" else "Next Level")
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${viewModel.score}%",
                    style = GrapherMono.Large,
                    fontSize = 36.sp,
                    color = cs.secondary
                )
                Text("Target: y = ${viewModel.targetEquation}", style = GrapherMono.Small, color = cs.onSurfaceVariant)
                Text("Yours:  y = ${viewModel.userEquation}", style = GrapherMono.Small, color = cs.onSurface)
            }
        }
    }
}
