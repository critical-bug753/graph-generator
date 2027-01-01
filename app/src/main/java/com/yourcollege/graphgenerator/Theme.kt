package com.yourcollege.graphgenerator

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Obsidian Optics (Dark Default) — exact tokens from Stitch DESIGN.md
 */
private val ObsidianOpticsDark = darkColorScheme(
    primary = Color(0xFF7C9AFF),
    onPrimary = Color(0xFF06144A),
    primaryContainer = Color(0xFF1E3485),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF2EF2D4),
    onSecondary = Color(0xFF022C26),
    secondaryContainer = Color(0xFF0B4F47),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFC4B5FD),
    onTertiary = Color(0xFF2E1065),
    tertiaryContainer = Color(0xFF4C1D95),
    onTertiaryContainer = Color(0xFFEDE9FE),
    error = Color(0xFFFDA4AF),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF881337),
    onErrorContainer = Color(0xFFFFE4E6),
    background = Color(0xFF050814),
    onBackground = Color(0xFFF0F4FF),
    surface = Color(0xFF0D1326),
    surfaceDim = Color(0xFF050814),
    surfaceBright = Color(0xFF1E294D),
    surfaceContainerLowest = Color(0xFF040712),
    surfaceContainerLow = Color(0xFF0D1326),
    surfaceContainer = Color(0xFF141C36),
    surfaceContainerHigh = Color(0xFF1B2647),
    surfaceContainerHighest = Color(0xFF233059),
    onSurface = Color(0xFFF0F4FF),
    surfaceVariant = Color(0xFF141C36),
    onSurfaceVariant = Color(0xFFB8C4E0),
    outline = Color(0xFF334166),
    outlineVariant = Color(0xFF334166),
    inverseSurface = Color(0xFFF0F4FF),
    inverseOnSurface = Color(0xFF0D1326),
    inversePrimary = Color(0xFF1E40AF),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF7C9AFF)
)

/**
 * Frosted Quartz (Light Mode) — exact tokens from Stitch DESIGN.md
 */
val FrostedQuartzLight = lightColorScheme(
    primary = Color(0xFF1E40AF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFF6D28D9),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),
    error = Color(0xFFBE123C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = Color(0xFFF4F7FC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE2E8F0),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFF8FAFF),
    surfaceContainerLow = Color(0xFFF1F5FB),
    surfaceContainer = Color(0xFFEAF0FA),
    surfaceContainerHigh = Color(0xFFE2E8F5),
    surfaceContainerHighest = Color(0xFFD8E1F0),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEAF0FA),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFCBD5E1),
    inverseSurface = Color(0xFF0F172A),
    inverseOnSurface = Color(0xFFF8FAFF),
    inversePrimary = Color(0xFF7C9AFF),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF1E40AF)
)

data class LiquidExtraColors(
    val isDark: Boolean,
    val surfaceCanvas: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassFillSoft: Color,
    val dockFill: Color,
    val rimTopLeft: Color,
    val rimMid: Color,
    val rimBottomRight: Color,
    val sheenTop: Color,
    val gridLine: Color,
    val gridLineMinor: Color,
    val axisDash: Color,
    val activeNavGlow: Color,
    val activeNavFill: Color,
    val primaryGlow: Color
)

private val ObsidianExtras = LiquidExtraColors(
    isDark = true,
    surfaceCanvas = Color(0xFF040712),
    glassFill = Color(0x1AFFFFFF),          // white 10%
    glassFillStrong = Color(0xCC0D1326),    // dark surface 80% for sheets/docks
    glassFillSoft = Color(0x12FFFFFF),      // white 7%
    dockFill = Color(0xBF0D1326),           // dark surface 75%
    rimTopLeft = Color(0x73FFFFFF),         // 45%
    rimMid = Color(0x14FFFFFF),             // 8%
    rimBottomRight = Color(0x38FFFFFF),     // 22%
    sheenTop = Color(0x47FFFFFF),           // 28%
    gridLine = Color(0x177C9AFF),           // 9%
    gridLineMinor = Color(0x097C9AFF),      // 3.5%
    axisDash = Color(0x1C7C9AFF),           // 11%
    activeNavGlow = Color(0x3800E5FF),
    activeNavFill = Color(0x33FFFFFF),
    primaryGlow = Color(0x66254BFF)
)

private val QuartzExtras = LiquidExtraColors(
    isDark = false,
    surfaceCanvas = Color(0xFFF8FAFF),
    glassFill = Color(0xA6FFFFFF),          // white 65%
    glassFillStrong = Color(0xE6FFFFFF),    // white 90%
    glassFillSoft = Color(0x8CFFFFFF),      // white 55%
    dockFill = Color(0xB8FFFFFF),           // white 72%
    rimTopLeft = Color(0xE6FFFFFF),         // 90%
    rimMid = Color(0x66FFFFFF),             // 40%
    rimBottomRight = Color(0xB3CBD5E1),     // subtle cool specular rim
    sheenTop = Color(0xD9FFFFFF),
    gridLine = Color(0x161E40AF),           // 8.5%
    gridLineMinor = Color(0x091E40AF),      // 3.5%
    axisDash = Color(0x1A1E40AF),           // 10%
    activeNavGlow = Color(0x281E40AF),
    activeNavFill = Color(0x261E40AF),
    primaryGlow = Color(0x4D1E40AF)
)

val LocalLiquidColors = staticCompositionLocalOf { ObsidianExtras }

/**
 * Bundled Google Fonts (Plus Jakarta Sans + JetBrains Mono) with explicit variable weight axes
 * so Regular/Medium/SemiBold/Bold hierarchy renders crisply regardless of system font overrides.
 */
@OptIn(ExperimentalTextApi::class)
val PlusJakartaSansFamily = FontFamily(
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

@OptIn(ExperimentalTextApi::class)
val JetBrainsMonoFamily = FontFamily(
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

/**
 * Explicit Typography scale matching DESIGN.md (geometric sans UI + tabular monospace math).
 */
object GrapherMono {
    val Large = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    )
    val Medium = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    )
    val Small = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
}

val GrapherTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

/**
 * Snapshot-backed active color scheme so all legacy references stay in sync with theme toggles.
 */
var NocturnalGlass: ColorScheme by mutableStateOf(ObsidianOpticsDark)
    private set

val LiquidColors: LiquidExtraColors
    @Composable get() = LocalLiquidColors.current

@Composable
fun NocturnalGlassTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) ObsidianOpticsDark else FrostedQuartzLight
    val extras = if (darkTheme) ObsidianExtras else QuartzExtras
    NocturnalGlass = scheme
    CompositionLocalProvider(LocalLiquidColors provides extras) {
        MaterialTheme(
            colorScheme = scheme,
            typography = GrapherTypography,
            content = content
        )
    }
}

/** CompositionLocal carrying the current dark-mode state and its toggle. */
val LocalThemeToggle = staticCompositionLocalOf<Pair<Boolean, () -> Unit>> {
    Pair(true) {}
}
