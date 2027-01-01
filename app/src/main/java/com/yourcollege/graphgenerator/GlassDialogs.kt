package com.yourcollege.graphgenerator

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * In-window Liquid Glass modal popup overlay (uses the Activity window's `PrismalGlassLayer`
 * so the real chart, glowing curves, and UI visibly refract through the popup surface!).
 */
@Composable
fun GlassDialogOverlay(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    if (visible) {
        BackHandler(onBack = onDismiss)
    }
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    val scrimColor = if (lc.isDark) Color(0x88020617) else Color(0x440F172A)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(140))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .animateEnterExit(
                        enter = scaleIn(tween(200), initialScale = 0.93f) + fadeIn(tween(180)),
                        exit = scaleOut(tween(140), targetScale = 0.95f) + fadeOut(tween(120))
                    )
                    .liquidGlass(
                        shape = RoundedCornerShape(28.dp),
                        fillColor = if (lc.isDark) Color(0x990D1326) else Color(0xCCF8FAFF),
                        shadowElevation = 20.dp,
                        blurRadius = 22.dp,
                        refractionHeight = 20.dp,
                        refractionAmount = 38.dp
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onSurface
                    )
                    content()
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions
                    )
                }
            }
        }
    }
}

/**
 * Unified Liquid Glass input field used across all popups and editors.
 */
@Composable
fun GlassInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    monospace: Boolean = true,
    textAlign: TextAlign = TextAlign.Start,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    placeholder: String = ""
) {
    val cs = MaterialTheme.colorScheme
    val lc = LiquidColors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = if (lc.isDark) Color(0x22FFFFFF) else Color(0xBFFFFFFF),
                    shape = RoundedCornerShape(14.dp)
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(lc.rimTopLeft.copy(alpha = 0.55f), lc.rimMid, lc.rimBottomRight.copy(alpha = 0.45f))
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = (if (monospace) GrapherMono.Medium else MaterialTheme.typography.bodyMedium).copy(
                        color = cs.onSurfaceVariant.copy(alpha = 0.55f),
                        textAlign = textAlign
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = (if (monospace) GrapherMono.Medium else MaterialTheme.typography.bodyMedium).copy(
                    color = cs.onSurface,
                    textAlign = textAlign
                ),
                cursorBrush = SolidColor(cs.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
