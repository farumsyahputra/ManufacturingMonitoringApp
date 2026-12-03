package id.ac.praktikum.monitoringproduksi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ac.praktikum.monitoringproduksi.data.MachineItem
import id.ac.praktikum.monitoringproduksi.data.formatNumber
import id.ac.praktikum.monitoringproduksi.data.formatPercent
import id.ac.praktikum.monitoringproduksi.ui.components.ErrorBanner
import id.ac.praktikum.monitoringproduksi.ui.components.LoadingBox
import id.ac.praktikum.monitoringproduksi.ui.components.QuietSurface
import id.ac.praktikum.monitoringproduksi.ui.components.StatusBadge
import id.ac.praktikum.monitoringproduksi.ui.theme.LocalQuietColors
import id.ac.praktikum.monitoringproduksi.ui.theme.tabular
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

/**
 * MachineMonitoringScreen — Minimalist high-clarity machine status view
 */
@Composable
fun MachineMonitoringScreen(
    lineId: Int,
    viewModel: MonitoringViewModel,
    onQuickInputProduction: (lineId: Int, machineId: Int) -> Unit,
    onQuickReportProblem: (lineId: Int, machineId: Int) -> Unit,
    onOpenServerConfig: () -> Unit = {}
) {
    LaunchedEffect(lineId, viewModel.selectedDate, viewModel.baseUrl, viewModel.apiSessionVersion) {
        viewModel.loadMachines(lineId)
    }

    val line = viewModel.findLine(lineId)
    val machines = viewModel.machines
    val loading = viewModel.isLoadingMachines
    val error = viewModel.machinesError
    var selectedMachine by remember { mutableStateOf<MachineItem?>(null) }

    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current

    val runningCount = machines.count { it.status == "RUNNING" }
    val stopCount = machines.count { it.status == "STOP" }
    val problemCount = machines.count { it.status == "PROBLEM" }
    val maintenanceCount = machines.count { it.status == "MAINTENANCE" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (line != null) {
            item {
                val style = quietColors.forLineStatus(line.status)
                QuietSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(7.dp)
                                ) {
                                    Text(
                                        text = line.lineCode,
                                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "${line.lineName} · 10 Mesin",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorScheme.onSurface
                                )
                            }
                            StatusBadge(
                                text = line.status,
                                fgColor = style.fg,
                                bgColor = style.bg
                            )
                        }
                        Text(
                            text = "Output ${formatNumber(line.productionOk)} / ${formatNumber(line.target)} unit (${formatPercent(line.achievement)})",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Borderless Tonal Status Counters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusCounterBox("RUNNING", runningCount, quietColors.success, quietColors.successBg, Modifier.weight(1f))
                StatusCounterBox("STOP", stopCount, quietColors.danger, quietColors.dangerBg, Modifier.weight(1f))
                StatusCounterBox("PROBLEM", problemCount, quietColors.warning, quietColors.warningBg, Modifier.weight(1f))
                StatusCounterBox("MAINT.", maintenanceCount, quietColors.info, quietColors.infoBg, Modifier.weight(1f))
            }
        }

        if (error != null) {
            item {
                ErrorBanner(
                    message = error,
                    onRetry = { viewModel.loadMachines(lineId) },
                    onOpenServerConfig = onOpenServerConfig
                )
            }
        }

        if (loading && machines.isEmpty()) {
            item { LoadingBox("Memuat data mesin...") }
            return@LazyColumn
        }

        if (machines.isNotEmpty()) {
            item {
                QuietSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        machines.forEachIndexed { index, machine ->
                            MachineRow(
                                machine = machine,
                                onClick = { selectedMachine = machine }
                            )
                            if (index < machines.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.75.dp,
                                    color = colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }
    }

    selectedMachine?.let { machine ->
        val style = quietColors.forMachineStatus(machine.status)
        AlertDialog(
            onDismissRequest = { selectedMachine = null },
            shape = MaterialTheme.shapes.large,
            containerColor = colorScheme.surface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${machine.machineName} (${machine.machineCode})",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusBadge(
                        text = machine.status,
                        fgColor = style.fg,
                        bgColor = style.bg
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Lokasi: ${line?.lineName ?: "Line $lineId"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Produksi OK hari ini",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${formatNumber(machine.productionOk)} unit",
                                style = MaterialTheme.typography.titleLarge.tabular(),
                                color = colorScheme.onSurface
                            )
                        }
                    }
                    if (!machine.activeDescription.isNullOrBlank()) {
                        Surface(
                            color = quietColors.dangerBg,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Problem Aktif",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = quietColors.danger
                                )
                                Text(
                                    text = machine.activeDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val mId = machine.id
                                selectedMachine = null
                                onQuickInputProduction(lineId, mId)
                            },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorScheme.surfaceVariant,
                                contentColor = colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Input OK", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = {
                                val mId = machine.id
                                selectedMachine = null
                                onQuickReportProblem(lineId, mId)
                            },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Lapor", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMachine = null }) {
                    Text("Tutup", color = colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun StatusCounterBox(
    label: String,
    count: Int,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MachineRow(machine: MachineItem, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current
    val style = quietColors.forMachineStatus(machine.status)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(7.dp)
                ) {
                    Text(
                        text = machine.machineCode,
                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = machine.machineName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${formatNumber(machine.productionOk)}",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = colorScheme.onSurface
                )
                StatusBadge(
                    text = machine.status,
                    fgColor = style.fg,
                    bgColor = style.bg
                )
            }
        }

        if (!machine.activeDescription.isNullOrBlank()) {
            Surface(
                color = quietColors.dangerBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = machine.activeDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = quietColors.danger,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
