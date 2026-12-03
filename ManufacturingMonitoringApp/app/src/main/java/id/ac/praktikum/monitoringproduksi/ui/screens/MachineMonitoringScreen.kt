package id.ac.praktikum.monitoringproduksi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.praktikum.monitoringproduksi.data.MachineItem
import id.ac.praktikum.monitoringproduksi.data.formatNumber
import id.ac.praktikum.monitoringproduksi.data.formatPercent
import id.ac.praktikum.monitoringproduksi.ui.components.ErrorBanner
import id.ac.praktikum.monitoringproduksi.ui.components.LoadingBox
import id.ac.praktikum.monitoringproduksi.ui.components.StatusBadge
import id.ac.praktikum.monitoringproduksi.ui.theme.StatusColors
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

@Composable
fun MachineMonitoringScreen(
    lineId: Int,
    viewModel: MonitoringViewModel,
    onQuickInputProduction: (lineId: Int, machineId: Int) -> Unit,
    onQuickReportProblem: (lineId: Int, machineId: Int) -> Unit
) {
    LaunchedEffect(lineId, viewModel.selectedDate) {
        viewModel.loadMachines(lineId)
    }

    val line = viewModel.findLine(lineId)
    val machines = viewModel.machines
    val loading = viewModel.isLoadingMachines
    val error = viewModel.machinesError
    var selectedMachine by remember { mutableStateOf<MachineItem?>(null) }

    val runningCount = machines.count { it.status == "RUNNING" }
    val stopCount = machines.count { it.status == "STOP" }
    val problemCount = machines.count { it.status == "PROBLEM" }
    val maintenanceCount = machines.count { it.status == "MAINTENANCE" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (line != null) {
            item {
                val style = StatusColors.forLineStatus(line.status)
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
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
                                    color = Color(0xFFF1F5F9),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = line.lineCode,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF334155),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "${line.lineName} • 10 Mesin",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }
                            StatusBadge(
                                text = line.status,
                                fgColor = style.fg,
                                bgColor = style.bg,
                                borderColor = style.border
                            )
                        }
                        Text(
                            text = "Output Line: ${formatNumber(line.productionOk)} / ${formatNumber(line.target)} unit (${formatPercent(line.achievement)})",
                            fontSize = 12.5.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
        }

        // Rekap jumlah mesin per status
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusCounterBox("RUNNING", runningCount, StatusColors.Green, StatusColors.GreenBg, StatusColors.GreenBorder, Modifier.weight(1f))
                StatusCounterBox("STOP", stopCount, StatusColors.Red, StatusColors.RedBg, StatusColors.RedBorder, Modifier.weight(1f))
                StatusCounterBox("PROBLEM", problemCount, StatusColors.Orange, StatusColors.OrangeBg, StatusColors.OrangeBorder, Modifier.weight(1f))
                StatusCounterBox("MAINT.", maintenanceCount, StatusColors.Blue, StatusColors.BlueBg, StatusColors.BlueBorder, Modifier.weight(1f))
            }
        }

        if (error != null) {
            item { ErrorBanner(message = error, onRetry = { viewModel.loadMachines(lineId) }) }
        }

        if (loading && machines.isEmpty()) {
            item { LoadingBox("Memuat data mesin...") }
            return@LazyColumn
        }

        items(machines, key = { it.id }) { machine ->
            MachineCard(machine = machine, onClick = { selectedMachine = machine })
        }
    }

    selectedMachine?.let { machine ->
        val style = StatusColors.forMachineStatus(machine.status)
        AlertDialog(
            onDismissRequest = { selectedMachine = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${machine.machineName} (${machine.machineCode})",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    StatusBadge(
                        text = machine.status,
                        fgColor = style.fg,
                        bgColor = style.bg,
                        borderColor = style.border
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Lokasi: ${line?.lineName ?: "Line $lineId"}",
                        fontSize = 13.5.sp,
                        color = Color(0xFF64748B)
                    )
                    Surface(
                        color = Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Produksi OK hari ini:",
                                fontSize = 11.5.sp,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = "${formatNumber(machine.productionOk)} unit",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }
                    if (!machine.activeDescription.isNullOrBlank()) {
                        Surface(
                            color = Color(0xFFFFF1F2),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFFECDD3)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Problem Aktif:",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFBE123C)
                                )
                                Text(
                                    text = machine.activeDescription,
                                    fontSize = 13.sp,
                                    color = Color(0xFF881337)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val mId = machine.id
                                selectedMachine = null
                                onQuickInputProduction(lineId, mId)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Input OK", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                val mId = machine.id
                                selectedMachine = null
                                onQuickReportProblem(lineId, mId)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Lapor Problem", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMachine = null }) {
                    Text("Tutup", color = Color(0xFF64748B))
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
    border: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = fg
            )
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                letterSpacing = 0.3.sp
            )
        }
    }
}

@Composable
private fun MachineCard(machine: MachineItem, onClick: () -> Unit) {
    val style = StatusColors.forMachineStatus(machine.status)

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = machine.machineCode,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = machine.machineName,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${formatNumber(machine.productionOk)} unit",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF334155)
                    )
                    StatusBadge(
                        text = machine.status,
                        fgColor = style.fg,
                        bgColor = style.bg,
                        borderColor = style.border
                    )
                }
            }

            if (!machine.activeDescription.isNullOrBlank()) {
                Surface(
                    color = Color(0xFFFFF1F2),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFFECDD3)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Problem: ${machine.activeDescription}",
                        fontSize = 12.sp,
                        color = Color(0xFFBE123C),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
