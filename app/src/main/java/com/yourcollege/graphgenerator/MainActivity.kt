package com.yourcollege.graphgenerator

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialDark = DatasetStore.loadDarkTheme(this, defaultValue = true)
        val shortcutRoute = intent?.getStringExtra("route")
        setContent {
            var isDark by rememberSaveable { mutableStateOf(initialDark) }
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as Activity).window
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
            }
            val toggleTheme: () -> Unit = {
                isDark = !isDark
                DatasetStore.saveDarkTheme(this@MainActivity, isDark)
            }
            CompositionLocalProvider(
                LocalThemeToggle provides (isDark to toggleTheme)
            ) {
                NocturnalGlassTheme(darkTheme = isDark) {
                    AppNavigation(initialShortcutRoute = shortcutRoute)
                }
            }
        }
    }
}

@Composable
fun AppNavigation(initialShortcutRoute: String? = null) {
    val navController = rememberNavController()
    val sharedEngineeringVm: EngineeringViewModel = viewModel()
    val sharedGameVm: GameViewModel = viewModel()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        sharedGameVm.attachPrefs(context)
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomDock = currentRoute != "splash" && currentRoute != null

    val navItems = remember {
        listOf(
            GlassNavItem("menu", "Home", ThemeIcons.NavHome),
            GlassNavItem("engineering_plot", "Plots", ThemeIcons.NavPlots),
            GlassNavItem("science_game", "Game", ThemeIcons.NavGame),
            GlassNavItem("double_integration", "Visuals", ThemeIcons.NavVisuals),
            GlassNavItem("scan_graph", "Scan", ThemeIcons.NavScan)
        )
    }

    // Living Cartesian Graph Paper & Animated Curve Particles recorded into PrismalGlassLayer
    // so every Liquid Glass surface refracts the live background with AGSL shaders!
    LiquidGlassBackdropStage(
        modifier = Modifier.fillMaxSize(),
        backgroundContent = {
            MathGraphBackground()
        },
        overlayContent = {
            NavHost(
                navController = navController,
                startDestination = "splash",
                modifier = Modifier.fillMaxSize()
            ) {
                composable("splash") {
                    SplashScreen(onNavigateToMain = {
                        val dest = when (initialShortcutRoute) {
                            "engineering_plot" -> "engineering_plot"
                            "scan_graph" -> "scan_graph"
                            "sandbox" -> {
                                if (!sharedGameVm.isSandboxMode) sharedGameVm.toggleSandboxMode()
                                "science_game"
                            }
                            else -> "menu"
                        }
                        if (dest == "menu") {
                            navController.navigate("menu") {
                                popUpTo("splash") { inclusive = true }
                            }
                        } else {
                            navController.navigate("menu") {
                                popUpTo("splash") { inclusive = true }
                            }
                            navController.navigate(dest) { launchSingleTop = true }
                        }
                    })
                }
                composable("menu") {
                    MainMenuScreen(navController, sharedEngineeringVm, sharedGameVm)
                }
                composable("engineering_plot") {
                    EngineeringPlotScreen(navController, sharedEngineeringVm)
                }
                composable("science_game") {
                    ScienceGameScreen(navController, sharedGameVm)
                }
                composable("double_integration") {
                    DoubleIntegrationScreen(navController)
                }
                composable("scan_graph") {
                    ScanScreen(navController, sharedEngineeringVm)
                }
            }

            if (showBottomDock) {
                FloatingGlassNavDock(
                    items = navItems,
                    currentRoute = currentRoute,
                    onSelect = { route ->
                        navController.navigate(route) {
                            popUpTo("menu") { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    )
}

@Composable
fun SplashScreen(onNavigateToMain: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val waveProgress = remember { Animatable(0f) }
    val cs = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        visible = true
        waveProgress.animateTo(1f, tween(950, easing = LinearEasing))
        delay(550)
        onNavigateToMain()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(420)) + scaleIn(tween(420), initialScale = 0.9f),
            exit = fadeOut(tween(320))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .liquidGlass(shape = RoundedCornerShape(26.dp), shadowElevation = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(56.dp)) {
                        val path = Path()
                        val maxX = size.width * waveProgress.value
                        val midY = size.height / 2f
                        val amp = size.height * 0.3f
                        val steps = 60
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val x = maxX * t
                            val y = midY - sin(t * waveProgress.value * Math.PI * 2.0).toFloat() * amp
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(listOf(cs.secondary, cs.primary, cs.tertiary)),
                            style = Stroke(width = 6f, cap = StrokeCap.Round)
                        )
                        if (waveProgress.value > 0.05f) {
                            val dotX = maxX
                            val dotY = midY - sin(waveProgress.value * Math.PI * 2.0).toFloat() * amp
                            drawCircle(cs.secondary, radius = 6f, center = Offset(dotX, dotY))
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Grapher",
                    color = cs.onBackground,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Scientific Optics Suite",
                    color = cs.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
