@file:OptIn(ExperimentalMaterial3Api::class)

package com.yourcollege.graphgenerator

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController

@Composable
fun ScienceGameScreen(navController: NavController, viewModel: GameViewModel = viewModel()) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.attachPrefs(context)
        viewModel.onLevelUp = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        viewModel.onEquationInvalid = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val errorColor = MaterialTheme.colorScheme.error
    val primaryColor = MaterialTheme.colorScheme.primary
    val colorT = remember { Animatable(0f) }
    LaunchedEffect(viewModel.score) {
        val target = if (viewModel.score >= 90) 1f else (viewModel.score / 90f)
        colorT.animateTo(target.coerceIn(0f, 1f), tween(300, easing = LinearEasing))
    }
    val userColor = lerp(errorColor, primaryColor, colorT.value)

    val drawProgress = remember { Animatable(0f) }
    LaunchedEffect(viewModel.evaluateTrigger) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, tween(1000, easing = LinearEasing))
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = {
                    Column {
                        Text("Graph Match")
                        val best = viewModel.highScores[viewModel.level]
                        Text(
                            buildString {
                                append("Lvl ${viewModel.level} · ${viewModel.levelName}")
                                if (best != null && best > 0) append(" · Best $best%")
                            },
                            fontSize = 12.sp,
                            color = NocturnalGlass.onSurfaceVariant
                        )
                    }
                },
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
                    Text(
                        text = "Score: ${viewModel.score}/100",
                        color = userColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 8.dp),
                        fontSize = 18.sp
                    )
                    IconButton(onClick = {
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
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Export")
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
             GameCanvas(
                targetPoints = viewModel.targetDataPoints,
                userPoints = viewModel.userDataPoints,
                xMin = viewModel.xMin,
                xMax = viewModel.xMax,
                userColor = userColor,
                drawProgress = drawProgress.value,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            )

            // Level selector dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                (1..GameViewModel.MAX_LEVEL).forEach { index ->
                    val isCurrent = index == viewModel.level
                    val cleared = (viewModel.highScores[index] ?: 0) >= GameViewModel.LEVEL_UP_THRESHOLD
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (isCurrent) 24.dp else 18.dp)
                            .background(
                                when {
                                    isCurrent -> NocturnalGlass.primary
                                    cleared -> NocturnalGlass.secondary.copy(alpha = 0.8f)
                                    else -> NocturnalGlass.surfaceVariant
                                },
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.selectLevel(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$index",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isCurrent -> NocturnalGlass.onPrimary
                                cleared -> NocturnalGlass.onSecondary
                                else -> NocturnalGlass.onSurfaceVariant
                            }
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { viewModel.showHint = !viewModel.showHint }) {
                    Text(if (viewModel.showHint) "Hide Hint" else "Hint", fontSize = 12.sp)
                }
            }

            if (viewModel.showHint && viewModel.currentHint.isNotBlank()) {
                Text(
                    text = "Hint: ${viewModel.currentHint}",
                    fontSize = 12.sp,
                    color = NocturnalGlass.secondary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp)
                )
            }

            // Accuracy progress
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = NocturnalGlass.surfaceContainerLowest.copy(alpha = 0.7f)
                ),
                border = BorderStroke(1.dp, NocturnalGlass.outlineVariant.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Match Accuracy", fontSize = 12.sp, color = NocturnalGlass.onSurfaceVariant)
                        Text(
                            "${viewModel.score}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NocturnalGlass.secondary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { viewModel.score / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = NocturnalGlass.secondary,
                        trackColor = NocturnalGlass.surfaceVariant
                    )
                }
            }

            viewModel.errorMessage?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = viewModel.userEquation,
                onValueChange = { viewModel.userEquation = it },
                readOnly = false,
                label = { Text("Build equation y = ...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                singleLine = true,
                trailingIcon = {
                    if (viewModel.userEquation.isNotEmpty()) {
                        TextButton(onClick = { viewModel.backspace() }) { Text("⌫") }
                    }
                }
            )

            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))

            MathKeypad(
                onKey = { token ->
                    when (token) {
                        "C" -> viewModel.clearEquation()
                        "⌫" -> viewModel.backspace()
                        "=" -> viewModel.evaluateUserEquation()
                        "π" -> viewModel.appendToEquation("pi")
                        "e" -> viewModel.appendToEquation("e")
                        else -> viewModel.appendToEquation(token)
                    }
                },
                modifier = Modifier.padding(8.dp)
            )

            Button(
                onClick = { viewModel.evaluateUserEquation() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                enabled = !viewModel.isEvaluating
            ) {
                Text(if (viewModel.isEvaluating) "Evaluating…" else "Evaluate & Score")
            }

            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
        }

        if (viewModel.levelComplete) {
            val isLastLevel = viewModel.level >= GameViewModel.MAX_LEVEL
            AlertDialog(
                onDismissRequest = { viewModel.dismissLevelComplete() },
                title = { Text(if (isLastLevel) "All Levels Complete!" else "Match Achieved!") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Score: ${viewModel.score} / 100", fontWeight = FontWeight.Bold)
                        Text("Target: y = ${viewModel.targetEquation}")
                        Text("Yours:  y = ${viewModel.userEquation}")
                    }
                },
                confirmButton = {
                    if (isLastLevel) {
                        Button(onClick = { viewModel.dismissLevelComplete() }) {
                            Text("Keep Playing")
                        }
                    } else {
                        Button(onClick = { viewModel.advanceToNextLevel() }) {
                            Text("Next Level")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissLevelComplete() }) {
                        Text("Inspect Curve")
                    }
                }
            )
        }
    }
}

private data class KeypadButton(val label: String, val span: Int = 1)

@Composable
private fun MathKeypad(modifier: Modifier = Modifier, onKey: (String) -> Unit) {
    val buttons = listOf(
        KeypadButton("7"), KeypadButton("8"), KeypadButton("9"),
        KeypadButton("/"), KeypadButton("("),
        KeypadButton("4"), KeypadButton("5"), KeypadButton("6"),
        KeypadButton("*"), KeypadButton(")"),
        KeypadButton("1"), KeypadButton("2"), KeypadButton("3"),
        KeypadButton("-"), KeypadButton("^"),
        KeypadButton("0"), KeypadButton("π"), KeypadButton("e"),
        KeypadButton("+"), KeypadButton("."),
        KeypadButton("sin("), KeypadButton("cos("), KeypadButton("tan("),
        KeypadButton("log("), KeypadButton("abs("),
        KeypadButton("exp("), KeypadButton("sqrt("), KeypadButton("x"),
        KeypadButton("C"), KeypadButton("⌫")
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        userScrollEnabled = false,
        modifier = modifier.height(295.dp),
        contentPadding = PaddingValues(2.dp)
    ) {
        items(
            items = buttons,
            key = { it.label + it.span.toString() },
            span = { GridItemSpan(it.span) }
        ) { btn ->
            val keyPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
            when {
                btn.label == "=" -> Button(
                    onClick = { onKey("=") },
                    contentPadding = keyPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            NocturnalGlass.primary,
                            RoundedCornerShape(12.dp)
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NocturnalGlass.primary,
                        contentColor = NocturnalGlass.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) { Text("=", maxLines = 1, softWrap = false) }
                btn.label == "C" -> Button(
                    onClick = { onKey("C") },
                    contentPadding = keyPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            NocturnalGlass.error.copy(alpha = 0.1f),
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            NocturnalGlass.error.copy(alpha = 0.3f),
                            RoundedCornerShape(12.dp)
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = NocturnalGlass.error
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) { Text("C", maxLines = 1, softWrap = false) }
                btn.label == "⌫" -> Button(
                    onClick = { onKey("⌫") },
                    contentPadding = keyPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            NocturnalGlass.surfaceVariant.copy(alpha = 0.5f),
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            NocturnalGlass.outlineVariant.copy(alpha = 0.3f),
                            RoundedCornerShape(12.dp)
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = NocturnalGlass.onSurfaceVariant
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) { Text("⌫", maxLines = 1, softWrap = false) }
                btn.label in listOf("sin(", "cos(", "tan(", "log(", "sqrt(", "abs(", "exp(") -> Button(
                    onClick = { onKey(btn.label) },
                    contentPadding = keyPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            NocturnalGlass.primary.copy(alpha = 0.1f),
                            RoundedCornerShape(12.dp)
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = NocturnalGlass.primary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) { Text(btn.label, fontSize = 12.sp, maxLines = 1, softWrap = false) }
                btn.label in listOf("π", "e") -> Button(
                    onClick = { onKey(btn.label) },
                    contentPadding = keyPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            NocturnalGlass.tertiary.copy(alpha = 0.1f),
                            RoundedCornerShape(12.dp)
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = NocturnalGlass.tertiary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) { Text(btn.label, maxLines = 1, softWrap = false) }
                else -> Button(
                    onClick = { onKey(btn.label) },
                    contentPadding = keyPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            NocturnalGlass.surfaceVariant.copy(alpha = 0.4f),
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            NocturnalGlass.outlineVariant.copy(alpha = 0.2f),
                            RoundedCornerShape(12.dp)
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = NocturnalGlass.onSurface
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) { Text(btn.label, maxLines = 1, softWrap = false) }
            }
        }
    }

    Spacer(Modifier.height(16.dp))

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            "by Critical_Bug",
            fontSize = 10.sp,
            color = NocturnalGlass.onSurfaceVariant.copy(alpha = 0.3f)
        )
    }
}
