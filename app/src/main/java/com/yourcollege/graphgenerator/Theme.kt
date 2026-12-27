package com.yourcollege.graphgenerator

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext

private val NocturnalGlassDark = darkColorScheme(
    primary = Color(0xFFC0C1FF),
    onPrimary = Color(0xFF1000A9),
    primaryContainer = Color(0xFF8083FF),
    onPrimaryContainer = Color(0xFF0D0096),
    secondary = Color(0xFF4FDBC8),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF04B4A2),
    onSecondaryContainer = Color(0xFF003F38),
    tertiary = Color(0xFFFFB2B7),
    onTertiary = Color(0xFF67001B),
    tertiaryContainer = Color(0xFFFF516A),
    onTertiaryContainer = Color(0xFF5B0017),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0B1326),
    onBackground = Color(0xFFDAE2FD),
    surface = Color(0xFF0B1326),
    surfaceDim = Color(0xFF0B1326),
    surfaceBright = Color(0xFF31394D),
    surfaceContainerLowest = Color(0xFF060E20),
    surfaceContainerLow = Color(0xFF131B2E),
    surfaceContainer = Color(0xFF171F33),
    surfaceContainerHigh = Color(0xFF222A3D),
    surfaceContainerHighest = Color(0xFF2D3449),
    onSurface = Color(0xFFDAE2FD),
    surfaceVariant = Color(0xFF2D3449),
    onSurfaceVariant = Color(0xFFC7C4D7),
    outline = Color(0xFF908FA0),
    outlineVariant = Color(0xFF464554),
    inverseSurface = Color(0xFFDAE2FD),
    inverseOnSurface = Color(0xFF283044),
    inversePrimary = Color(0xFF494BD6),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFFC0C1FF)
)

/**
 * Active color scheme used across the app. Swapped by [NocturnalGlassTheme] so the
 * 100+ direct `NocturnalGlass.*` references follow the selected theme.
 */
var NocturnalGlass: ColorScheme by mutableStateOf(NocturnalGlassDark)
    private set

val LightPrecision = lightColorScheme(
    primary = Color(0xFF24389C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3F51B5),
    onPrimaryContainer = Color(0xFFCACFFF),
    secondary = Color(0xFF006A60),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF85F6E5),
    onSecondaryContainer = Color(0xFF007166),
    tertiary = Color(0xFF4B3386),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF634CA0),
    onTertiaryContainer = Color(0xFFDACBFF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFFDF8FD),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFDF8FD),
    surfaceDim = Color(0xFFDDD9DE),
    surfaceBright = Color(0xFFFDF8FD),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2F8),
    surfaceContainer = Color(0xFFF1ECF2),
    surfaceContainerHigh = Color(0xFFEBE7EC),
    surfaceContainerHighest = Color(0xFFE5E1E7),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE5E1E7),
    onSurfaceVariant = Color(0xFF454652),
    outline = Color(0xFF757684),
    outlineVariant = Color(0xFFC5C5D4),
    inverseSurface = Color(0xFF313034),
    inverseOnSurface = Color(0xFFF4EFF5),
    inversePrimary = Color(0xFFBAC3FF),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF4355B9)
)

@Composable
fun NocturnalGlassTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    NocturnalGlass = if (darkTheme) NocturnalGlassDark else LightPrecision
    MaterialTheme(
        colorScheme = NocturnalGlass,
        typography = MaterialTheme.typography,
        content = content
    )
}

@Composable
fun isSystemInDarkTheme(): Boolean {
    val context = LocalContext.current
    val config = context.resources.configuration
    return config.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES
}

/** CompositionLocal carrying the current dark-mode state and its toggle. */
val LocalThemeToggle = androidx.compose.runtime.staticCompositionLocalOf<Pair<Boolean, () -> Unit>> {
    Pair(true) {}
}