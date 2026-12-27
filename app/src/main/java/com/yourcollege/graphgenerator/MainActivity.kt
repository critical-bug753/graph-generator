package com.yourcollege.graphgenerator

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.github.mikephil.charting.utils.ColorTemplate
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var isDark by rememberSaveable { mutableStateOf(true) }
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as Activity).window
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
            }
            CompositionLocalProvider(
                LocalThemeToggle provides (isDark to { isDark = !isDark })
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
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NocturnalGlass.primary,
                            selectedTextColor = NocturnalGlass.primary,
                            unselectedIconColor = NocturnalGlass.onSurfaceVariant,
                            unselectedTextColor = NocturnalGlass.onSurfaceVariant,
                            indicatorColor = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.5f)
                        )
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.List, contentDescription = null) },
                        label = { Text("Plots") },
                        selected = currentRoute == "engineering_plot",
                        onClick = {
                            navController.navigate("engineering_plot") {
                                popUpTo("menu") { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NocturnalGlass.primary,
                            selectedTextColor = NocturnalGlass.primary,
                            unselectedIconColor = NocturnalGlass.onSurfaceVariant,
                            unselectedTextColor = NocturnalGlass.onSurfaceVariant,
                            indicatorColor = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.5f)
                        )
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
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NocturnalGlass.primary,
                            selectedTextColor = NocturnalGlass.primary,
                            unselectedIconColor = NocturnalGlass.onSurfaceVariant,
                            unselectedTextColor = NocturnalGlass.onSurfaceVariant,
                            indicatorColor = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.5f)
                        )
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
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NocturnalGlass.primary,
                            selectedTextColor = NocturnalGlass.primary,
                            unselectedIconColor = NocturnalGlass.onSurfaceVariant,
                            unselectedTextColor = NocturnalGlass.onSurfaceVariant,
                            indicatorColor = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.5f)
                        )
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
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NocturnalGlass.primary,
                            selectedTextColor = NocturnalGlass.primary,
                            unselectedIconColor = NocturnalGlass.onSurfaceVariant,
                            unselectedTextColor = NocturnalGlass.onSurfaceVariant,
                            indicatorColor = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.5f)
                        )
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
            "Select a module to begin. The suite supports concurrent execution of high-density plotting and analysis tasks.",
            color = NocturnalGlass.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(32.dp))

        BentoGrid {
                BentoCard(
                    icon = Icons.Default.List,
                    iconTint = NocturnalGlass.primary,
                    iconBg = NocturnalGlass.primary.copy(alpha = 0.2f),
                    title = "Multi-Plot",
                    description = "Simultaneous rendering of multiple algebraic and trigonometric functions.",
                    onClick = { navController.navigate("engineering_plot") },
                    glowColor = NocturnalGlass.primary
                )
                BentoCard(
                    icon = Icons.Default.Build,
                    iconTint = NocturnalGlass.secondary,
                    iconBg = NocturnalGlass.secondary.copy(alpha = 0.2f),
                    title = "Visualizer",
                    description = "Interactive 2D integration regions with animated scanning strip.",
                    onClick = { navController.navigate("double_integration") },
                    glowColor = NocturnalGlass.secondary
                )
                BentoCard(
                    icon = Icons.Default.Star,
                    iconTint = NocturnalGlass.tertiary,
                    iconBg = NocturnalGlass.tertiary.copy(alpha = 0.2f),
                    title = "Graphing Game",
                    description = "Gamified challenges to match target curves by constructing functions.",
                    onClick = { navController.navigate("science_game") },
                    glowColor = NocturnalGlass.tertiary
                )
                BentoCard(
                    icon = Icons.Default.Search,
                    iconTint = NocturnalGlass.onSurfaceVariant,
                    iconBg = NocturnalGlass.surfaceContainerHigh.copy(alpha = 0.5f),
                    title = "Scan Data",
                    description = "OCR extraction of data points and equations from physical documents.",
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
        modifier = Modifier
            .fillMaxWidth(),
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
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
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
                        .background(
                            iconBg,
                            RoundedCornerShape(16.dp)
                        ),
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

@Composable
fun MenuButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(
                color = NocturnalGlass.surfaceContainerLow.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = NocturnalGlass.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            ),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = NocturnalGlass.onSurface
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
    ) {
        Icon(icon, contentDescription = null, tint = NocturnalGlass.primary)
        Spacer(Modifier.width(8.dp))
        Text(text, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngineeringPlotScreen(navController: NavController, viewModel: EngineeringViewModel = viewModel()) {
    val context = LocalContext.current
    var xInput by remember { mutableStateOf("") }
    val yInputs = remember { mutableStateListOf<String>().apply { repeat(viewModel.numSeries) { add("") } } }
    var chartInstance by remember { mutableStateOf<LineChart?>(null) }
    var showConfig by remember { mutableStateOf(viewModel.dataPoints.isEmpty()) }
    var editingPoint by remember { mutableStateOf<EngineeringDataPoint?>(null) }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (text != null && viewModel.importCsv(text)) {
                    showConfig = false
                    Toast.makeText(context, "Imported ${viewModel.dataPoints.size} rows", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not parse CSV data", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "CSV import error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(viewModel.numSeries) {
        yInputs.clear()
        repeat(viewModel.numSeries) { yInputs.add("") }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = { Text("Engineering Multi-Plot", fontWeight = FontWeight.Bold) },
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
                    IconButton(onClick = { showConfig = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Config")
                    }
                    IconButton(onClick = {
                        chartInstance?.let { exportEngineeringPdf(context, it, viewModel) }
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Export PDF")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                "Plot up to 5 Y-series, configure axes, and export an A4 PDF report.",
                style = MaterialTheme.typography.bodyMedium,
                color = NocturnalGlass.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = viewModel.yAxisTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = NocturnalGlass.onSurfaceVariant
                )
            }
            EngineeringGraphView(
                viewModel = viewModel,
                modifier = Modifier.fillMaxWidth().height(280.dp),
                onChartCreated = { chartInstance = it }
            )
            Text(
                text = viewModel.xAxisTitle,
                style = MaterialTheme.typography.labelSmall,
                color = NocturnalGlass.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = viewModel.showTrendline,
                    onClick = { viewModel.showTrendline = !viewModel.showTrendline },
                    label = { Text("Linear Fit") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NocturnalGlass.secondaryContainer,
                        selectedLabelColor = NocturnalGlass.onSecondaryContainer
                    )
                )
                AssistChip(
                    onClick = { csvImportLauncher.launch(arrayOf("text/*", "application/csv")) },
                    label = { Text("Import CSV") }
                )
                AssistChip(
                    onClick = {
                        if (viewModel.dataPoints.isEmpty()) {
                            Toast.makeText(context, "Add data points before exporting CSV", Toast.LENGTH_SHORT).show()
                        } else {
                            shareEngineeringCsv(context, viewModel)
                        }
                    },
                    label = { Text("Share CSV") }
                )
                if (viewModel.dataPoints.isNotEmpty()) {
                    AssistChip(
                        onClick = { viewModel.clearAllPoints() },
                        label = { Text("Clear") }
                    )
                }
            }

            viewModel.linearFit?.let { fit ->
                Text(
                    text = fit.formatEquation(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = NocturnalGlass.secondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = xInput,
                        onValueChange = { xInput = it },
                        label = { Text("X (${viewModel.xAxisTitle})") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NocturnalGlass.primary,
                            unfocusedBorderColor = NocturnalGlass.outlineVariant,
                            focusedTextColor = NocturnalGlass.onSurface,
                            unfocusedTextColor = NocturnalGlass.onSurface,
                            focusedLabelColor = NocturnalGlass.primary,
                            unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
                            cursorColor = NocturnalGlass.primary
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val x = xInput.toDoubleOrNull()
                            val ys = yInputs.map { it.toDoubleOrNull() ?: 0.0 }
                            if (x != null) {
                                viewModel.addDataPoint(x, ys)
                                xInput = ""
                                yInputs.indices.forEach { yInputs[it] = "" }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NocturnalGlass.primary,
                            contentColor = NocturnalGlass.onPrimary
                        )
                    ) {
                        Text("Add")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    yInputs.indices.forEach { index ->
                        OutlinedTextField(
                            value = yInputs[index],
                            onValueChange = { yInputs[index] = it },
                            label = { Text(viewModel.seriesLabels[index]) },
                            modifier = Modifier.width(100.dp).padding(end = 4.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NocturnalGlass.primary,
                                unfocusedBorderColor = NocturnalGlass.outlineVariant,
                                focusedTextColor = NocturnalGlass.onSurface,
                                unfocusedTextColor = NocturnalGlass.onSurface,
                                focusedLabelColor = NocturnalGlass.primary,
                                unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
                                cursorColor = NocturnalGlass.primary
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

             LazyColumn(modifier = Modifier.weight(1f)) {
                 item {
                     Row(
                         modifier = Modifier
                             .fillMaxWidth()
                             .background(NocturnalGlass.surfaceVariant.copy(alpha = 0.5f))
                             .padding(4.dp)
                     ) {
                         Text("X", modifier = Modifier.width(60.dp), fontWeight = FontWeight.Bold)
                         viewModel.seriesLabels.forEach { label ->
                             Text(label, modifier = Modifier.width(80.dp), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                         }
                     }
                 }
                 items(viewModel.dataPoints, key = { it.id }) { point ->
                     Row(
                         modifier = Modifier
                             .fillMaxWidth()
                             .background(NocturnalGlass.surfaceContainerLowest.copy(alpha = 0.3f))
                             .clickable { editingPoint = point }
                             .padding(4.dp),
                         verticalAlignment = Alignment.CenterVertically
                     ) {
                         Text("%.2f".format(point.x), modifier = Modifier.width(60.dp))
                         point.yValues.forEach { y ->
                             Text("%.2f".format(y), modifier = Modifier.width(80.dp), textAlign = TextAlign.Center)
                         }
                         IconButton(onClick = { editingPoint = point }) {
                             Icon(Icons.Default.Edit, contentDescription = "Edit", tint = NocturnalGlass.primary)
                         }
                         IconButton(onClick = { viewModel.removeDataPoint(point) }) {
                             Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NocturnalGlass.error)
                         }
                     }
                     HorizontalDivider(color = NocturnalGlass.outlineVariant.copy(alpha = 0.3f))
                 }
             }

            Spacer(Modifier.height(16.dp))

            Text(
                "by Critical_Bug",
                fontSize = 10.sp,
                color = NocturnalGlass.onSurfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        if (showConfig) {
            AlertDialog(
                onDismissRequest = { showConfig = false },
                title = { Text("Configure Plot") },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        OutlinedTextField(
                            value = viewModel.xAxisTitle,
                            onValueChange = { viewModel.xAxisTitle = it },
                            label = { Text("X-Axis Title") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NocturnalGlass.primary,
                                unfocusedBorderColor = NocturnalGlass.outlineVariant,
                                focusedTextColor = NocturnalGlass.onSurface,
                                unfocusedTextColor = NocturnalGlass.onSurface,
                                focusedLabelColor = NocturnalGlass.primary,
                                unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
                                cursorColor = NocturnalGlass.primary
                            )
                        )
                        OutlinedTextField(
                            value = viewModel.yAxisTitle,
                            onValueChange = { viewModel.yAxisTitle = it },
                            label = { Text("Y-Axis Title") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NocturnalGlass.primary,
                                unfocusedBorderColor = NocturnalGlass.outlineVariant,
                                focusedTextColor = NocturnalGlass.onSurface,
                                unfocusedTextColor = NocturnalGlass.onSurface,
                                focusedLabelColor = NocturnalGlass.primary,
                                unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
                                cursorColor = NocturnalGlass.primary
                            )
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("Number of Y-Series:", color = NocturnalGlass.onSurfaceVariant)
                        Slider(
                            value = viewModel.numSeries.toFloat(),
                            onValueChange = { viewModel.configureSeries(it.toInt()) },
                            valueRange = 1f..5f,
                            steps = 3,
                            colors = SliderDefaults.colors(
                                thumbColor = NocturnalGlass.primary,
                                activeTrackColor = NocturnalGlass.primary,
                                inactiveTrackColor = NocturnalGlass.surfaceVariant
                            )
                        )
                        Text("${viewModel.numSeries} Series selected", color = NocturnalGlass.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Text("Series Labels:", color = NocturnalGlass.onSurfaceVariant)
                        viewModel.seriesLabels.indices.forEach { index ->
                            OutlinedTextField(
                                value = viewModel.seriesLabels[index],
                                onValueChange = { viewModel.updateSeriesLabel(index, it) },
                                label = { Text("Series ${index+1}") },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NocturnalGlass.primary,
                                    unfocusedBorderColor = NocturnalGlass.outlineVariant,
                                    focusedTextColor = NocturnalGlass.onSurface,
                                    unfocusedTextColor = NocturnalGlass.onSurface,
                                    focusedLabelColor = NocturnalGlass.primary,
                                    unfocusedLabelColor = NocturnalGlass.onSurfaceVariant,
                                    cursorColor = NocturnalGlass.primary
                                )
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { showConfig = false }) { Text("Done") }
                }
            )
        }

        editingPoint?.let { point ->
            var editX by remember(point.id) { mutableStateOf(point.x.toString()) }
            val editYs = remember(point.id) {
                mutableStateListOf<String>().apply {
                    repeat(viewModel.numSeries) { i -> add(point.yValues.getOrElse(i) { 0.0 }.toString()) }
                }
            }
            AlertDialog(
                onDismissRequest = { editingPoint = null },
                title = { Text("Edit Data Point") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editX,
                            onValueChange = { editX = it },
                            label = { Text("X (${viewModel.xAxisTitle})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                        editYs.indices.forEach { i ->
                            OutlinedTextField(
                                value = editYs[i],
                                onValueChange = { editYs[i] = it },
                                label = { Text(viewModel.seriesLabels.getOrElse(i) { "Series ${i + 1}" }) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val nx = editX.toDoubleOrNull()
                        if (nx != null) {
                            viewModel.updateDataPoint(point.id, nx, editYs.map { it.toDoubleOrNull() ?: 0.0 })
                        }
                        editingPoint = null
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { editingPoint = null }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun EngineeringGraphView(
    viewModel: EngineeringViewModel,
    modifier: Modifier = Modifier,
    onChartCreated: (LineChart) -> Unit = {}
) {
    val bgColor = NocturnalGlass.surfaceContainerLowest.toArgb()
    val textColor = NocturnalGlass.onSurfaceVariant.toArgb()
    val gridColor = NocturnalGlass.outlineVariant.copy(alpha = 0.5f).toArgb()

    AndroidView(
        factory = { context ->
            LineChart(context).apply {
                description.isEnabled = false
                setTouchEnabled(true)
                setPinchZoom(true)
                legend.isEnabled = true
                legend.verticalAlignment = com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.TOP
                legend.horizontalAlignment = com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.RIGHT
                xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
                axisRight.isEnabled = false
                onChartCreated(this)
            }
        },
        modifier = modifier,
        update = { chart ->
            chart.setBackgroundColor(bgColor)
            chart.legend.textColor = textColor
            chart.xAxis.textColor = textColor
            chart.xAxis.gridColor = gridColor
            chart.xAxis.axisLineColor = gridColor
            chart.axisLeft.textColor = textColor
            chart.axisLeft.gridColor = gridColor
            chart.axisLeft.axisLineColor = gridColor

            val dataPoints = viewModel.dataPoints
            val seriesLabels = viewModel.seriesLabels
            if (dataPoints.isEmpty()) {
                chart.clear()
                return@AndroidView
            }
            chart.xAxis.setDrawLabels(true)
            val dataSets = mutableListOf<ILineDataSet>()
            val colors = ColorTemplate.MATERIAL_COLORS.toList()
            val numSeriesInPoints = dataPoints.firstOrNull()?.yValues?.size ?: 0
            for (i in 0 until numSeriesInPoints) {
                val entries = dataPoints.map { point ->
                    Entry(point.x.toFloat(), point.yValues.getOrElse(i) { 0.0 }.toFloat())
                }
                val dataSet = LineDataSet(entries, seriesLabels.getOrElse(i) { "Series ${i+1}" }).apply {
                    val color = colors[i % colors.size]
                    this.color = color
                    setCircleColor(color)
                    lineWidth = 2f
                    circleRadius = 3f
                    setDrawValues(false)
                }
                dataSets.add(dataSet)
            }
            viewModel.linearFit?.let { fit ->
                val minX = dataPoints.minOf { it.x }
                val maxX = dataPoints.maxOf { it.x }
                val trendEntries = listOf(
                    Entry(minX.toFloat(), fit.predict(minX).toFloat()),
                    Entry(maxX.toFloat(), fit.predict(maxX).toFloat())
                )
                val trendColor = android.graphics.Color.parseColor("#4FDBC8")
                val trendSet = LineDataSet(trendEntries, "Linear Fit (R²=${"%.3f".format(fit.rSquared)})").apply {
                    color = trendColor
                    setDrawCircles(false)
                    lineWidth = 2f
                    enableDashedLine(12f, 8f, 0f)
                    setDrawValues(false)
                }
                dataSets.add(trendSet)
            }
            chart.data = LineData(dataSets)
            chart.notifyDataSetChanged()
            chart.invalidate()
        }
    )
}

fun shareEngineeringCsv(context: Context, viewModel: EngineeringViewModel) {
    try {
        val csvFile = File(context.cacheDir, "engineering_data.csv")
        csvFile.writeText(viewModel.exportCsv())
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Graph Generator Data (${viewModel.xAxisTitle} vs ${viewModel.yAxisTitle})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share CSV Data"))
    } catch (e: Exception) {
        Toast.makeText(context, "CSV export failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun exportEngineeringPdf(context: Context, chart: LineChart, viewModel: EngineeringViewModel) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val jobName = "Engineering Report"
    printManager.print(jobName, object : PrintDocumentAdapter() {
        override fun onLayout(oldAttributes: PrintAttributes?, newAttributes: PrintAttributes, cancellationSignal: CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
            callback.onLayoutFinished(PrintDocumentInfo.Builder("report.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(), true)
        }
        override fun onWrite(pages: Array<out PageRange>?, destination: ParcelFileDescriptor?, cancellationSignal: CancellationSignal?, callback: WriteResultCallback?) {
            val pdfDocument = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 28.35f
            val page1Info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = pdfDocument.startPage(page1Info)
            val canvas1 = page1.canvas
            val paint = Paint()
            paint.textSize = 24f
            paint.isFakeBoldText = true
            paint.textAlign = Paint.Align.CENTER
            canvas1.drawText("Engineering Characteristics Report", pageWidth / 2f, margin + 40f, paint)
            val graphWidth = pageWidth - (2 * margin)
            val graphHeight = 500f
            val cw = max(1, chart.width)
            val ch = max(1, chart.height)
            val chartBitmap = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
            chart.draw(Canvas(chartBitmap))
            val scaledGraph = Bitmap.createScaledBitmap(chartBitmap, graphWidth.toInt(), graphHeight.toInt(), true)
            canvas1.drawBitmap(scaledGraph, margin, margin + 80f, paint)
            paint.textAlign = Paint.Align.LEFT
            paint.textSize = 14f
            paint.isFakeBoldText = false
            canvas1.drawText("X-Axis: ${viewModel.xAxisTitle}", margin + 20f, margin + 610f, paint)
            canvas1.drawText("Y-Axis: ${viewModel.yAxisTitle}", margin + 20f, margin + 630f, paint)
            paint.textSize = 12f
            paint.color = android.graphics.Color.GRAY
            paint.textAlign = Paint.Align.RIGHT
            canvas1.drawText("by Critical_bug", pageWidth - margin, pageHeight - margin, paint)
            pdfDocument.finishPage(page1)
            var dataIndex = 0
            var pageNum = 2
            while (dataIndex < viewModel.dataPoints.size) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas
                var currentY = margin + 40f
                paint.color = android.graphics.Color.BLACK
                paint.textSize = 18f
                paint.isFakeBoldText = true
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText("Numerical Data Table (Cont.)", margin, currentY, paint)
                currentY += 40f
                paint.textSize = 12f
                canvas.drawText("X (${viewModel.xAxisTitle})", margin, currentY, paint)
                viewModel.seriesLabels.forEachIndexed { i, label ->
                    canvas.drawText(label, margin + 120f + (i * 85f), currentY, paint)
                }
                currentY += 10f
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, paint)
                currentY += 25f
                paint.isFakeBoldText = false
                while (dataIndex < viewModel.dataPoints.size && currentY < pageHeight - margin - 20f) {
                    val point = viewModel.dataPoints[dataIndex]
                    canvas.drawText("%.2f".format(point.x), margin, currentY, paint)
                    point.yValues.forEachIndexed { i, y ->
                        canvas.drawText("%.2f".format(y), margin + 120f + (i * 85f), currentY, paint)
                    }
                    currentY += 20f
                    dataIndex++
                }
                pdfDocument.finishPage(page)
                pageNum++
            }
            val fd = destination?.fileDescriptor
            if (fd == null) {
                pdfDocument.close()
                callback?.onWriteFailed("Destination file descriptor was null")
                return
            }
            try {
                FileOutputStream(fd).use { pdfDocument.writeTo(it) }
            } catch (e: IOException) {
                callback?.onWriteFailed(e.toString())
                return
            } finally {
                pdfDocument.close()
            }
            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        }
    }, null)
}