package com.yourcollege.graphgenerator

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialDark = DatasetStore.loadDarkTheme(this, defaultValue = true)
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
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = NocturnalGlass.background
                    ) {
                        AppNavigation()
                    }
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val sharedEngineeringVm: EngineeringViewModel = viewModel()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomNav = currentRoute != "splash" && currentRoute != null

    val navColors = NavigationBarItemDefaults.colors(
        selectedIconColor = NocturnalGlass.primary,
        selectedTextColor = NocturnalGlass.primary,
        unselectedIconColor = NocturnalGlass.onSurfaceVariant,
        unselectedTextColor = NocturnalGlass.onSurfaceVariant,
        indicatorColor = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.5f)
    )

    Scaffold(
        bottomBar = {
            if (showBottomNav) {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Menu") },
                        selected = currentRoute == "menu",
                        onClick = {
                            navController.navigate("menu") {
                                popUpTo("menu") { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        colors = navColors
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text("Plots") },
                        selected = currentRoute == "engineering_plot",
                        onClick = {
                            navController.navigate("engineering_plot") {
                                popUpTo("menu") { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        colors = navColors
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Star, contentDescription = null) },
                        label = { Text("Game") },
                        selected = currentRoute == "science_game",
                        onClick = {
                            navController.navigate("science_game") {
                                popUpTo("menu") { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        colors = navColors
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Build, contentDescription = null) },
                        label = { Text("Visuals") },
                        selected = currentRoute == "double_integration",
                        onClick = {
                            navController.navigate("double_integration") {
                                popUpTo("menu") { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        colors = navColors
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Search, contentDescription = null) },
                        label = { Text("Scan") },
                        selected = currentRoute == "scan_graph",
                        onClick = {
                            navController.navigate("scan_graph") {
                                popUpTo("menu") { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        colors = navColors
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "splash",
            modifier = Modifier.padding(padding)
        ) {
            composable("splash") {
                SplashScreen(onNavigateToMain = {
                    navController.navigate("menu") {
                        popUpTo("splash") { inclusive = true }
                    }
                })
            }
            composable("menu") {
                MainMenuScreen(navController)
            }
            composable("engineering_plot") {
                EngineeringPlotScreen(navController, sharedEngineeringVm)
            }
            composable("science_game") {
                ScienceGameScreen(navController)
            }
            composable("double_integration") {
                DoubleIntegrationScreen(navController)
            }
            composable("scan_graph") {
                ScanScreen(navController, sharedEngineeringVm)
            }
        }
    }
}

@Composable
fun SplashScreen(onNavigateToMain: () -> Unit) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        delay(1500)
        onNavigateToMain()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NocturnalGlass.background),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(500)) + scaleIn(animationSpec = tween(500)),
            exit = fadeOut(animationSpec = tween(500))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = NocturnalGlass.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Scientific Grapher Suite",
                    color = NocturnalGlass.onSurface,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.02f).sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Precision visualization environment",
                    color = NocturnalGlass.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}
