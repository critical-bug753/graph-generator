package com.yourcollege.graphgenerator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

@Composable
fun MainMenuScreen(navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        NocturnalGlass.primary.copy(alpha = 0.1f),
                        NocturnalGlass.background,
                        NocturnalGlass.secondary.copy(alpha = 0.1f)
                    )
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Welcome to Workspace",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = NocturnalGlass.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Select a module to begin. The suite supports multi-series plotting, curve matching, double integration, and OCR table capture.",
            color = NocturnalGlass.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(32.dp))

        BentoGrid {
            BentoCard(
                icon = Icons.AutoMirrored.Filled.List,
                iconTint = NocturnalGlass.primary,
                iconBg = NocturnalGlass.primary.copy(alpha = 0.2f),
                title = "Multi-Plot",
                description = "Plot up to 5 Y-series with linear fit, CSV import/export, saved datasets, and PDF reports.",
                onClick = { navController.navigate("engineering_plot") },
                glowColor = NocturnalGlass.primary
            )
            BentoCard(
                icon = Icons.Default.Build,
                iconTint = NocturnalGlass.secondary,
                iconBg = NocturnalGlass.secondary.copy(alpha = 0.2f),
                title = "Visualizer",
                description = "Interactive 2D integration regions with Simpson's 1/3, Trapezoidal, and Midpoint rules.",
                onClick = { navController.navigate("double_integration") },
                glowColor = NocturnalGlass.secondary
            )
            BentoCard(
                icon = Icons.Default.Star,
                iconTint = NocturnalGlass.tertiary,
                iconBg = NocturnalGlass.tertiary.copy(alpha = 0.2f),
                title = "Graphing Game",
                description = "Match target curves across 7 levels with hints and saved high scores.",
                onClick = { navController.navigate("science_game") },
                glowColor = NocturnalGlass.tertiary
            )
            BentoCard(
                icon = Icons.Default.Search,
                iconTint = NocturnalGlass.onSurfaceVariant,
                iconBg = NocturnalGlass.surfaceContainerHigh.copy(alpha = 0.5f),
                title = "Scan Data",
                description = "Extract numeric tables from live camera or photos, edit values, and send to Multi-Plot.",
                onClick = { navController.navigate("scan_graph") },
                glowColor = NocturnalGlass.outline
            )
        }

        Spacer(Modifier.height(32.dp))

        Text(
            "by Critical_Bug",
            fontSize = 10.sp,
            color = NocturnalGlass.onSurfaceVariant.copy(alpha = 0.3f),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
fun BentoGrid(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        content()
    }
}

@Composable
fun BentoCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    description: String,
    onClick: () -> Unit,
    glowColor: Color
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(
                color = NocturnalGlass.surfaceContainer.copy(alpha = 0.8f),
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = glowColor.copy(alpha = 0.35f),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    color = NocturnalGlass.surfaceContainerLowest.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(16.dp)
                )
                .border(
                    width = 1.dp,
                    color = NocturnalGlass.outlineVariant.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(iconBg, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = NocturnalGlass.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NocturnalGlass.onSurfaceVariant
                )
            }
        }
    }
}
