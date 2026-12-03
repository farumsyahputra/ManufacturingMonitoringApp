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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.praktikum.monitoringproduksi.data.ProblemRecord
import id.ac.praktikum.monitoringproduksi.data.ProductionRecord
import id.ac.praktikum.monitoringproduksi.data.SHIFTS
import id.ac.praktikum.monitoringproduksi.data.formatNumber
import id.ac.praktikum.monitoringproduksi.data.formatPercent2
import id.ac.praktikum.monitoringproduksi.ui.components.ConfirmDialog
import id.ac.praktikum.monitoringproduksi.ui.components.DatePickerField
import id.ac.praktikum.monitoringproduksi.ui.components.DropdownSelector
import id.ac.praktikum.monitoringproduksi.ui.components.EmptyStateBox
import id.ac.praktikum.monitoringproduksi.ui.components.ErrorBanner
import id.ac.praktikum.monitoringproduksi.ui.components.LoadingBox
import id.ac.praktikum.monitoringproduksi.ui.theme.StatusColors
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

@Composable
fun HistoryScreen(viewModel: MonitoringViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Produksi, 1 = Problem
    var useDateFilter by remember { mutableStateOf(true) }
    var filterDate by remember { mutableStateOf(viewModel.selectedDate) }
    var filterLineId by remember { mutableStateOf<Int?>(null) }
    var filterMachineId by remember { mutableStateOf<Int?>(null) }
    var filterShift by remember { mutableStateOf<Int?>(null) }

    var editingProduction by remember { mutableStateOf<ProductionRecord?>(null) }
    var selectedProblem by remember { mutableStateOf<ProblemRecord?>(null) }

    val triggerLoad = {
        viewModel.loadHistory(
            isProblemTab = selectedTab == 1,
            date = if (useDateFilter) filterDate else null,
            lineId = filterLineId,
            machineId = filterMachineId,
            shift = filterShift
        )
    }

    LaunchedEffect(filterLineId) {
        if (filterLineId != null) {
            viewModel.loadFormMachines(filterLineId!!)
        } else {
            filterMachineId = null
        }
    }

    LaunchedEffect(selectedTab, useDateFilter, filterDate, filterLineId, filterMachineId, filterShift) {
        triggerLoad()
    }

    val lines = viewModel.dashboard?.lines.orEmpty()
    val lineOptions = buildList<Pair<Int?, String>> {
        add(null to "Semua Line")
        lines.forEach { add(it.id to it.lineName) }
    }
    val machineOptions = buildList<Pair<Int?, String>> {
        add(null to "Semua Mesin")
        if (filterLineId != null) {
            viewModel.formMachines.forEach { add(it.id to it.machineName) }
        }
    }
    val shiftOptions = buildList<Pair<Int?, String>> {
        add(null to "Semua Shift")
        SHIFTS.forEach { add(it to "Shift $it") }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        // Tab Segmented Control Modern
        Surface(
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Surface(
                    color = Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selectedTab == 0) Color.White else Color.Transparent,
                            border = if (selectedTab == 0) BorderStroke(1.dp, Color(0xFFE2E8F0)) else null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Riwayat Produksi",
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedTab == 0) MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                                )
                            }
                        }
                        Surface(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selectedTab == 1) Color.White else Color.Transparent,
                            border = if (selectedTab == 1) BorderStroke(1.dp, Color(0xFFE2E8F0)) else null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Riwayat Problem",
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedTab == 1) MaterialTheme.colorScheme.primary else Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Filter Bar Rapi
        Surface(
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = useDateFilter,
                        onClick = { useDateFilter = !useDateFilter },
                        label = { Text(if (useDateFilter) "Filter Tanggal: Aktif" else "Semua Tanggal", fontSize = 12.sp) },
                        shape = RoundedCornerShape(8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                if (useDateFilter) {
                    DatePickerField(
                        label = "Tanggal Kerja",
                        isoDate = filterDate,
                        onDateSelected = { filterDate = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DropdownSelector(
                        label = "Line",
                        selectedText = lineOptions.firstOrNull { it.first == filterLineId }?.second ?: "Semua Line",
                        options = lineOptions,
                        onSelected = {
                            filterLineId = it
                            filterMachineId = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector(
                        label = "Shift",
                        selectedText = shiftOptions.firstOrNull { it.first == filterShift }?.second ?: "Semua Shift",
                        options = shiftOptions,
                        onSelected = { filterShift = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (filterLineId != null) {
                    DropdownSelector(
                        label = "Nomor Mesin",
                        selectedText = machineOptions.firstOrNull { it.first == filterMachineId }?.second ?: "Semua Mesin",
                        options = machineOptions,
                        onSelected = { filterMachineId = it }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (viewModel.historyError != null) {
                item { ErrorBanner(message = viewModel.historyError!!, onRetry = triggerLoad) }
            }

            if (viewModel.isLoadingHistory) {
                item { LoadingBox("Memuat riwayat...") }
                return@LazyColumn
            }

            if (selectedTab == 0) {
                val records = viewModel.productionHistory
                if (records.isNotEmpty()) {
                    val sumOk = records.sumOf { it.productionOk }
                    val sumReject = records.sumOf { it.rejectQty }
                    val sumTotal = sumOk + sumReject
                    val rejRate = if (sumTotal > 0) sumReject * 100.0 / sumTotal else 0.0

                    item {
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Rekap Filter (${records.size} log catatan)",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF475569)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("OK: ${formatNumber(sumOk)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    Text("Reject: ${formatNumber(sumReject)}", fontSize = 12.sp, color = Color(0xFF475569))
                                    Text("Total: ${formatNumber(sumTotal)}", fontSize = 12.sp, color = Color(0xFF475569))
                                    Text("Rate: ${formatPercent2(rejRate)}", fontSize = 12.sp, color = Color(0xFF475569))
                                }
                            }
                        }
                    }

                    items(records, key = { it.id }) { rec ->
                        ProductionHistoryCard(record = rec, onClick = { editingProduction = rec })
                    }
                } else {
                    item {
                        EmptyStateBox(
                            title = "Riwayat produksi kosong",
                            subtitle = "Tidak ditemukan catatan produksi pada kriteria filter saat ini."
                        )
                    }
                }
            } else {
                val records = viewModel.problemHistory
                if (records.isNotEmpty()) {
                    items(records, key = { it.id }) { prob ->
                        ProblemCard(problem = prob, onClick = { selectedProblem = prob })
                    }
                } else {
                    item {
                        EmptyStateBox(
                            title = "Riwayat problem kosong",
                            subtitle = "Tidak ditemukan riwayat gangguan mesin pada kriteria filter saat ini."
                        )
                    }
                }
            }
        }
    }

    editingProduction?.let { record ->
        EditProductionDialog(
            record = record,
            viewModel = viewModel,
            onDismiss = { editingProduction = null },
            onChanged = {
                editingProduction = null
                triggerLoad()
            }
        )
    }

    selectedProblem?.let { problem ->
        ProblemDetailDialog(
            problem = problem,
            viewModel = viewModel,
            onDismiss = { selectedProblem = null },
            onUpdated = {
                selectedProblem = null
                triggerLoad()
            }
        )
    }
}

@Composable
private fun ProductionHistoryCard(record: ProductionRecord, onClick: () -> Unit) {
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
                Text(
                    text = "${record.lineName ?: "Line ${record.lineId}"} • ${record.machineName ?: "All Line"}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Shift ${record.shift}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OK: ${formatNumber(record.productionOk)} unit",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusColors.Green
                )
                Text(
                    text = "Reject: ${formatNumber(record.rejectQty)} unit",
                    fontSize = 12.sp,
                    color = if (record.rejectQty > 0) StatusColors.Red else Color(0xFF64748B)
                )
                Text(
                    text = "Total: ${formatNumber(record.totalOutput)} unit",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${record.productionDate} • ${record.productionTime}",
                    fontSize = 11.5.sp,
                    color = Color(0xFF94A3B8)
                )
                Text(
                    text = "Operator: ${record.operatorName}",
                    fontSize = 11.5.sp,
                    color = Color(0xFF64748B)
                )
            }

            if (record.notes.isNotBlank()) {
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Catatan: ${record.notes}",
                        fontSize = 11.5.sp,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditProductionDialog(
    record: ProductionRecord,
    viewModel: MonitoringViewModel,
    onDismiss: () -> Unit,
    onChanged: () -> Unit
) {
    var okText by remember(record.id) { mutableStateOf(record.productionOk.toString()) }
    var rejectText by remember(record.id) { mutableStateOf(record.rejectQty.toString()) }
    var operatorName by remember(record.id) { mutableStateOf(record.operatorName) }
    var notes by remember(record.id) { mutableStateOf(record.notes) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = Color.White,
        title = {
            Text(
                text = "Ubah Catatan Produksi #${record.id}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${record.lineName ?: "Line ${record.lineId}"} • ${record.machineName ?: "All Line"} (${record.productionDate} ${record.productionTime})",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
                OutlinedTextField(
                    value = okText,
                    onValueChange = { if (it.all(Char::isDigit)) okText = it },
                    label = { Text("Jumlah OK") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rejectText,
                    onValueChange = { if (it.all(Char::isDigit)) rejectText = it },
                    label = { Text("Jumlah Reject") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = operatorName,
                    onValueChange = { operatorName = it },
                    label = { Text("Nama Operator") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = okText.toIntOrNull() ?: return@Button
                    val rej = rejectText.toIntOrNull() ?: 0
                    if (operatorName.isBlank()) return@Button
                    viewModel.updateProduction(
                        id = record.id,
                        lineId = record.lineId,
                        machineId = record.machineId,
                        productionDate = record.productionDate,
                        productionTime = record.productionTime,
                        shift = record.shift,
                        productionOk = ok,
                        rejectQty = rej,
                        operatorName = operatorName,
                        notes = notes,
                        onSuccess = onChanged
                    )
                },
                enabled = !viewModel.isSubmitting,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Simpan Perubahan", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { confirmDelete = true }) {
                    Text("Hapus", color = StatusColors.Red, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal", color = Color(0xFF64748B))
                }
            }
        }
    )

    if (confirmDelete) {
        ConfirmDialog(
            title = "Hapus Catatan Produksi?",
            message = "Catatan produksi #${record.id} akan dihapus secara permanen.",
            onConfirm = {
                confirmDelete = false
                viewModel.deleteProduction(record.id, onChanged)
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
