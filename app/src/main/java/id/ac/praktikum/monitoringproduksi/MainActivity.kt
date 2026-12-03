package id.ac.praktikum.monitoringproduksi

import android.app.DatePickerDialog
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.ac.praktikum.monitoringproduksi.ui.components.QuietBottomBar
import id.ac.praktikum.monitoringproduksi.ui.components.QuietNavItem
import id.ac.praktikum.monitoringproduksi.ui.components.RestApiSelectorDialog
import id.ac.praktikum.monitoringproduksi.ui.components.ThemeDissolveContainer
import id.ac.praktikum.monitoringproduksi.ui.components.ThemeTransitionController
import id.ac.praktikum.monitoringproduksi.ui.components.rememberThemeTransitionController
import id.ac.praktikum.monitoringproduksi.ui.screens.DashboardScreen
import id.ac.praktikum.monitoringproduksi.ui.screens.HistoryScreen
import id.ac.praktikum.monitoringproduksi.ui.screens.InputScreen
import id.ac.praktikum.monitoringproduksi.ui.screens.LineMonitoringScreen
import id.ac.praktikum.monitoringproduksi.ui.screens.MachineMonitoringScreen
import id.ac.praktikum.monitoringproduksi.ui.screens.ProblemScreen
import id.ac.praktikum.monitoringproduksi.ui.theme.FreshFlowTheme
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel
import java.time.LocalDate
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val appViewModel: MonitoringViewModel = viewModel()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = appViewModel.darkThemeOverride ?: systemDark

            // Sinkronkan ikon status bar & navigation bar dengan pilihan tema di dalam aplikasi
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT
                    ) { darkTheme }
                )
                onDispose {}
            }

            FreshFlowTheme(darkTheme = darkTheme) {
                ManufacturingMonitoringApp(viewModel = appViewModel, isDarkTheme = darkTheme)
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val unselectedIcon: ImageVector,
    val selectedIcon: ImageVector
) {
    DASHBOARD("Dashboard", Icons.Outlined.Home, Icons.Rounded.Home),
    LINES("Line", Icons.Outlined.Layers, Icons.Rounded.Layers),
    INPUT("Input", Icons.Outlined.AddCircleOutline, Icons.Rounded.AddCircle),
    PROBLEMS("Problem", Icons.Outlined.WarningAmber, Icons.Rounded.Warning),
    HISTORY("Riwayat", Icons.Outlined.Schedule, Icons.Rounded.WatchLater)
}

private sealed interface NavDestination {
    val activeTab: MainTab

    data class Tab(override val activeTab: MainTab) : NavDestination
    data class MachineDetail(
        val lineId: Int,
        override val activeTab: MainTab
    ) : NavDestination
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManufacturingMonitoringApp(
    viewModel: MonitoringViewModel,
    isDarkTheme: Boolean
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val colorScheme = MaterialTheme.colorScheme
    val themeTransition = rememberThemeTransitionController()

    var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var detailLineId by remember { mutableStateOf<Int?>(null) }
    var inputInitialTab by remember { mutableIntStateOf(0) }
    var prefillLineId by remember { mutableStateOf<Int?>(null) }
    var prefillMachineId by remember { mutableStateOf<Int?>(null) }
    var showServerDialog by remember { mutableStateOf(false) }

    val navItems = remember {
        MainTab.entries.map { tab ->
            QuietNavItem(
                id = tab,
                label = tab.label,
                unselectedIcon = tab.unselectedIcon,
                selectedIcon = tab.selectedIcon
            )
        }
    }

    val destination: NavDestination = detailLineId?.let { lineId ->
        NavDestination.MachineDetail(lineId = lineId, activeTab = currentTab)
    } ?: NavDestination.Tab(activeTab = currentTab)

    LaunchedEffect(viewModel.snackbarMessage) {
        viewModel.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    BackHandler(enabled = detailLineId != null) {
        detailLineId = null
    }

    val topBarTitle = when (destination) {
        is NavDestination.MachineDetail ->
            viewModel.findLine(destination.lineId)?.lineName ?: "Monitoring Mesin"
        is NavDestination.Tab -> when (destination.activeTab) {
            MainTab.DASHBOARD -> "Monitoring Produksi"
            MainTab.LINES -> "Monitoring Line"
            MainTab.INPUT -> "Input Lapangan"
            MainTab.PROBLEMS -> "Problem Mesin"
            MainTab.HISTORY -> "Riwayat Data"
        }
    }

    val openGlobalDatePicker = {
        val current = try {
            LocalDate.parse(viewModel.selectedDate)
        } catch (_: Exception) {
            LocalDate.now()
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                viewModel.updateSelectedDate(picked)
            },
            current.year,
            current.monthValue - 1,
            current.dayOfMonth
        ).show()
    }

    ThemeDissolveContainer(
        controller = themeTransition,
        modifier = Modifier.fillMaxSize()
    ) {
        Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            Column(modifier = Modifier.background(colorScheme.surface)) {
                TopAppBar(
                    title = {
                        AnimatedContent(
                            targetState = topBarTitle,
                            transitionSpec = {
                                (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 4 }) togetherWith
                                    (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 4 })
                            },
                            label = "topBarTitleAnim"
                        ) { title ->
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        if (detailLineId != null) {
                            IconButton(onClick = { detailLineId = null }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Kembali",
                                    tint = colorScheme.onSurface
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = openGlobalDatePicker) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = "Pilih tanggal kerja",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { viewModel.refreshAll() }) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Muat ulang data",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(onClick = { showServerDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Dns,
                                contentDescription = "Pilih server REST API",
                                tint = if (viewModel.dashboardError != null) {
                                    colorScheme.error
                                } else {
                                    colorScheme.primary
                                },
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colorScheme.surface,
                        titleContentColor = colorScheme.onSurface
                    )
                )
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
            }
        },
        bottomBar = {
            QuietBottomBar(
                items = navItems,
                selectedId = currentTab,
                onSelect = { tab ->
                    detailLineId = null
                    currentTab = tab
                }
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = colorScheme.inverseSurface,
                    contentColor = colorScheme.inverseOnSurface,
                    actionColor = colorScheme.inversePrimary
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.background)
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = destination,
                transitionSpec = {
                    when {
                        // Drill-in to Machine Detail
                        initialState is NavDestination.Tab && targetState is NavDestination.MachineDetail -> {
                            (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 8 } +
                                fadeIn(tween(240))) togetherWith
                                (scaleOut(tween(220), targetScale = 0.98f) + fadeOut(tween(180)))
                        }
                        // Return from Machine Detail
                        initialState is NavDestination.MachineDetail && targetState is NavDestination.Tab -> {
                            (scaleIn(tween(240), initialScale = 0.98f) + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 8 } +
                                    fadeOut(tween(180)))
                        }
                        // Directional horizontal slide between MainTabs
                        else -> {
                            val movingRight = targetState.activeTab.ordinal >= initialState.activeTab.ordinal
                            val enterOffset: (Int) -> Int = { if (movingRight) it / 14 else -it / 14 }
                            val exitOffset: (Int) -> Int = { if (movingRight) -it / 18 else it / 18 }
                            (slideInHorizontally(tween(240, easing = FastOutSlowInEasing), enterOffset) +
                                fadeIn(tween(240, easing = FastOutSlowInEasing))) togetherWith
                                (slideOutHorizontally(tween(190, easing = FastOutSlowInEasing), exitOffset) +
                                    fadeOut(tween(170)))
                        }
                    }
                },
                label = "mainContentDirectionalTransition"
            ) { target ->
                when (target) {
                    is NavDestination.MachineDetail -> {
                        MachineMonitoringScreen(
                            lineId = target.lineId,
                            viewModel = viewModel,
                            onQuickInputProduction = { lId, mId ->
                                prefillLineId = lId
                                prefillMachineId = mId
                                inputInitialTab = 0
                                detailLineId = null
                                currentTab = MainTab.INPUT
                            },
                            onQuickReportProblem = { lId, mId ->
                                prefillLineId = lId
                                prefillMachineId = mId
                                inputInitialTab = 1
                                detailLineId = null
                                currentTab = MainTab.INPUT
                            },
                            onOpenServerConfig = { showServerDialog = true }
                        )
                    }

                    is NavDestination.Tab -> when (target.activeTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            viewModel = viewModel,
                            onOpenLine = { line -> detailLineId = line.id },
                            onOpenServerConfig = { showServerDialog = true }
                        )
                        MainTab.LINES -> LineMonitoringScreen(
                            viewModel = viewModel,
                            onSelectLine = { line -> detailLineId = line.id },
                            onOpenServerConfig = { showServerDialog = true }
                        )
                        MainTab.INPUT -> InputScreen(
                            viewModel = viewModel,
                            initialTab = inputInitialTab,
                            prefillLineId = prefillLineId,
                            prefillMachineId = prefillMachineId,
                            onPrefillConsumed = {
                                prefillLineId = null
                                prefillMachineId = null
                            },
                            onOpenServerConfig = { showServerDialog = true }
                        )
                        MainTab.PROBLEMS -> ProblemScreen(
                            viewModel = viewModel,
                            onOpenServerConfig = { showServerDialog = true }
                        )
                        MainTab.HISTORY -> HistoryScreen(
                            viewModel = viewModel,
                            onOpenServerConfig = { showServerDialog = true }
                        )
                    }
                }
            }
        }
    }
    }

    if (showServerDialog) {
        RestApiSelectorDialog(
            currentUrl = viewModel.baseUrl,
            isDarkTheme = isDarkTheme,
            themeTransition = themeTransition,
            onToggleTheme = {
                themeTransition.trigger {
                    viewModel.setDarkTheme(!isDarkTheme)
                }
            },
            endpoints = viewModel.apiEndpoints,
            endpointChecks = viewModel.endpointChecks,
            checkingUrls = viewModel.checkingUrls,
            isProbingAll = viewModel.isProbingAll,
            onSelectUrl = { viewModel.updateServerUrl(it) },
            onAddCustomEndpoint = { name, rawUrl, selectAfterSave ->
                viewModel.addCustomEndpoint(name, rawUrl, selectAfterSave)
            },
            onDeleteCustomEndpoint = { viewModel.deleteCustomEndpoint(it) },
            onTestEndpoint = { rawUrl, onResult -> viewModel.testEndpoint(rawUrl, onResult) },
            onTestAll = { viewModel.testAllEndpoints() },
            onDismiss = { showServerDialog = false }
        )
    }
}
