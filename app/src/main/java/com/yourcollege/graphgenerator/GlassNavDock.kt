package com.yourcollege.graphgenerator

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.styropyr0.prismal.components.LocalPrismalBottomTabHighlightedIndex
import com.styropyr0.prismal.components.PrismalGlassBottomTab
import com.styropyr0.prismal.components.PrismalGlassBottomTabs

data class GlassNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Detached floating Liquid Glass bottom navigation dock powered by `PrismalGlassBottomTabs`.
 * Displays labels exclusively for the currently selected tab.
 */
@Composable
fun FloatingGlassNavDock(
    items: List<GlassNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lc = LiquidColors
    val cs = MaterialTheme.colorScheme
    val isDark = lc.isDark
    val supported = LocalPrismalSupported.current
    val backdrop = LocalPrismalBackdrop.current
    val selectedColor = cs.primary
    val unselectedColor = cs.onSurfaceVariant

    var lastValidTabIndex by remember { mutableIntStateOf(0) }
    val matchingTabIndex = items.indexOfFirst { it.route == currentRoute }
    if (matchingTabIndex >= 0) {
        lastValidTabIndex = matchingTabIndex
    }
    val latestSelectedIndex by rememberUpdatedState(lastValidTabIndex)
    val stableSelectedTabIndex = remember { { latestSelectedIndex } }
    val latestCurrentRoute by rememberUpdatedState(currentRoute)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        if (supported && backdrop != null) {
            val baseConfig = LocalConfiguration.current
            val themedConfig = remember(baseConfig, isDark) {
                Configuration(baseConfig).apply {
                    uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                        if (isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                }
            }
            CompositionLocalProvider(LocalConfiguration provides themedConfig) {
                PrismalGlassBottomTabs(
                    selectedTabIndex = stableSelectedTabIndex,
                    onTabSelected = { idx ->
                        val target = items.getOrNull(idx) ?: return@PrismalGlassBottomTabs
                        if (target.route != latestCurrentRoute) {
                            onSelect(target.route)
                        }
                    },
                    backdrop = backdrop,
                    tabsCount = items.size,
                    modifier = Modifier.fillMaxWidth(),
                    adaptiveLuminance = false,
                    luminance = { if (isDark) 0.18f else 0.82f },
                    tintDropletContent = true,
                    dropletContentTint = selectedColor,
                    blurRadius = 4.dp,
                    refractionHeight = 12.dp,
                    refractionAmount = 22.dp,
                    dropletChromaticAberration = 0.25f,
                    dropletRefractionHeight = 10.dp,
                    dropletRefractionAmount = 14.dp,
                    dropletContentScaleX = 0.90f,
                    dropletContentScaleY = 0.90f,
                    renderWithLowOverhead = true
                ) {
                    val highlightedIndex = LocalPrismalBottomTabHighlightedIndex.current
                    items.forEachIndexed { index, item ->
                        val isHighlighted = highlightedIndex() == index
                        PrismalGlassBottomTab(
                            onClick = {
                                if (item.route != latestCurrentRoute) {
                                    onSelect(item.route)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (isHighlighted) selectedColor else unselectedColor,
                                modifier = Modifier.size(if (isHighlighted) 20.dp else 22.dp)
                            )
                            AnimatedVisibility(visible = isHighlighted) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = selectedColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(999.dp), fillColor = lc.dockFill, shadowElevation = 16.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    val tint = if (selected) selectedColor else unselectedColor
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) lc.activeNavFill else Color.Transparent, CircleShape)
                            .clickable { onSelect(item.route) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(if (selected) 19.dp else 21.dp))
                        if (selected) {
                            Text(item.label, fontSize = 10.sp, color = tint, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
