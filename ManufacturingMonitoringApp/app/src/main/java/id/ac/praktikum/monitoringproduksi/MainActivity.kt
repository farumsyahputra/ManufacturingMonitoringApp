package id.ac.praktikum.monitoringproduksi

import android.app.DatePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.ac.praktikum.monitoringproduksi.ui.components.ServerConfigDialog
import id.ac.praktikum.monitoringproduksi.ui.screens.DashboardScreen
import id.ac.praktikum.monitoringproduksi.ui.screens.HistoryScreen
import id.ac.praktikum.monitoringproduksi.ui.screens.InputScreen
import id.ac.praktikum.monitoringproduksi.ui.screens.LineMonitoringScreen
import id.ac.praktikum.monitoringproduksi.ui.screens.MachineMonitoringScreen
import id.ac.praktikum.monitoringproduksi.ui.screens.ProblemScreen
import id.ac.praktikum.monitoringproduksi.ui.theme.StockAndroidMonitoringTheme
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel
import java.time.LocalDate
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StockAndroidMonitoringTheme {
                ManufacturingMonitoringApp()
            }
        }
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Outlined.Home),
    LINES("Line", Icons.AutoMirrored.Outlined.List),
    INPUT("Input", Icons.Outlined.AddCircle),
    PROBLEMS("Problem", Icons.Outlined.Warning),
    HISTORY("Riwayat", Icons.Outlined.DateRange)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManufacturingMonitoringApp(viewModel: MonitoringViewModel = viewModel()) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var detailLineId by remember { mutableStateOf<Int?>(null) }
    var inputInitialTab by remember { mutableIntStateOf(0) }
    var prefillLineId by remember { mutableStateOf<Int?>(null) }
    var prefillMachineId by remember { mutableStateOf<Int?>(null) }
    var showServerDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel.snackbarMessage) {
        viewModel.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    BackHandler(enabled = detailLineId != null) {
        detailLineId = null
    }

    val topBarTitle = when {
        detailLineId != null -> viewModel.findLine(detailLineId!!)?.lineName ?: "Monitoring Mesin"
        currentTab == MainTab.DASHBOARD -> "Monitoring Produksi"
        currentTab == MainTab.LINES -> "Monitoring Line"
        currentTab == MainTab.INPUT -> "Input Data Lapangan"
        currentTab == MainTab.PROBLEMS -> "Daftar Problem Mesin"
        else -> "Riwayat Produksi & Problem"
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

    Scaffold(
        topBar = {
            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                TopAppBar(
                    title = {
                        Text(
                            text = topBarTitle,
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    },
                    navigationIcon = {
                        if (detailLineId != null) {
                            IconButton(onClick = { detailLineId = null }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Kembali",
                                    tint = Color(0xFF334155)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = openGlobalDatePicker) {
                            Icon(
                                imageVector = Icons.Outlined.DateRange,
                                contentDescription = "Pilih tanggal kerja",
                                tint = Color(0xFF475569)
                            )
                        }
                        IconButton(onClick = { viewModel.refreshAll() }) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Muat ulang data",
                                tint = Color(0xFF475569)
                            )
                        }
                        IconButton(onClick = { showServerDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Pengaturan server API",
                                tint = Color(0xFF475569)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.White,
                        titleContentColor = Color(0xFF0F172A)
                    )
                )
            }
        },
        bottomBar = {
            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                NavigationBar(
                    containerColor = Color.White,
                    windowInsets = NavigationBarDefaults.windowInsets
                ) {
                    MainTab.entries.forEach { tab ->
                        val isSelected = detailLineId == null && currentTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                detailLineId = null
                                currentTab = tab
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = Color(0xFFEFF6FF),
                                unselectedIconColor = Color(0xFF64748B),
                                unselectedTextColor = Color(0xFF64748B)
                            )
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val activeDetailLine = detailLineId
            if (activeDetailLine != null) {
                MachineMonitoringScreen(
                    lineId = activeDetailLine,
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
                    }
                )
            } else {
                when (currentTab) {
                    MainTab.DASHBOARD -> DashboardScreen(
                        viewModel = viewModel,
                        onOpenLine = { line -> detailLineId = line.id }
                    )
                    MainTab.LINES -> LineMonitoringScreen(
                        viewModel = viewModel,
                        onSelectLine = { line -> detailLineId = line.id }
                    )
                    MainTab.INPUT -> InputScreen(
                        viewModel = viewModel,
                        initialTab = inputInitialTab,
                        prefillLineId = prefillLineId,
                        prefillMachineId = prefillMachineId,
                        onPrefillConsumed = {
                            prefillLineId = null
                            prefillMachineId = null
                        }
                    )
                    MainTab.PROBLEMS -> ProblemScreen(viewModel = viewModel)
                    MainTab.HISTORY -> HistoryScreen(viewModel = viewModel)
                }
            }
        }
    }

    if (showServerDialog) {
        ServerConfigDialog(
            currentUrl = viewModel.baseUrl,
            onSave = { viewModel.updateServerUrl(it) },
            onDismiss = { showServerDialog = false }
        )
    }
}
