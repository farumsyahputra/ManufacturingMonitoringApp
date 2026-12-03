package id.ac.praktikum.monitoringproduksi.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ac.praktikum.monitoringproduksi.data.ProblemRecord
import id.ac.praktikum.monitoringproduksi.data.ProductionRecord
import id.ac.praktikum.monitoringproduksi.data.SHIFTS
import id.ac.praktikum.monitoringproduksi.data.formatDisplayDate
import id.ac.praktikum.monitoringproduksi.data.formatNumber
import id.ac.praktikum.monitoringproduksi.data.formatPercent2
import id.ac.praktikum.monitoringproduksi.ui.components.ConfirmDialog
import id.ac.praktikum.monitoringproduksi.ui.components.DatePickerField
import id.ac.praktikum.monitoringproduksi.ui.components.DropdownSelector
import id.ac.praktikum.monitoringproduksi.ui.components.EmptyStateBox
import id.ac.praktikum.monitoringproduksi.ui.components.ErrorBanner
import id.ac.praktikum.monitoringproduksi.ui.components.LoadingBox
import id.ac.praktikum.monitoringproduksi.ui.components.QuietSegmentedControl
import id.ac.praktikum.monitoringproduksi.ui.components.QuietSurface
import id.ac.praktikum.monitoringproduksi.ui.components.quietTextFieldColors
import id.ac.praktikum.monitoringproduksi.ui.theme.LocalQuietColors
import id.ac.praktikum.monitoringproduksi.ui.theme.tabular
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

/**
 * HistoryScreen — Collapsible Filter Bar + Ultra-Clean Audit Trail
 */
@Composable
fun HistoryScreen(
    viewModel: MonitoringViewModel,
    onOpenServerConfig: () -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Produksi, 1 = Problem
    var filtersExpanded by remember { mutableStateOf(false) }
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

    LaunchedEffect(filterLineId, viewModel.baseUrl, viewModel.apiSessionVersion) {
        if (filterLineId != null) {
            viewModel.loadFormMachines(filterLineId!!)
        } else {
            filterMachineId = null
        }
    }

    LaunchedEffect(
        selectedTab,
        useDateFilter,
        filterDate,
        filterLineId,
        filterMachineId,
        filterShift,
        viewModel.baseUrl,
        viewModel.apiSessionVersion
    ) {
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

    val activeLineLabel = lineOptions.firstOrNull { it.first == filterLineId }?.second ?: "Semua Line"
    val activeShiftLabel = shiftOptions.firstOrNull { it.first == filterShift }?.second ?: "Semua Shift"
    val summaryFilterText = buildList {
        add(if (useDateFilter) formatDisplayDate(filterDate) else "Semua Waktu")
        if (filterLineId != null) add(activeLineLabel)
        if (filterShift != null) add(activeShiftLabel)
    }.joinToString(" · ")

    val chevronRotation by animateFloatAsState(
        targetValue = if (filtersExpanded) 180f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "filterChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        // Compact Top Strip: Segmented Switcher + Collapsible Filter Summary
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuietSegmentedControl(
                options = listOf("Riwayat Produksi", "Riwayat Problem"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )

            // Collapsible Filter Header Row
            Surface(
                color = colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { filtersExpanded = !filtersExpanded }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FilterList,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = summaryFilterText,
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (filtersExpanded) "Tutup" else "Filter",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Buka filter",
                            tint = colorScheme.primary,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(chevronRotation)
                        )
                    }
                }
            }

            // Expandable Filter Controls
            AnimatedVisibility(
                visible = filtersExpanded,
                enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dateChipBg by animateColorAsState(
                            targetValue = if (useDateFilter) colorScheme.primaryContainer else colorScheme.surfaceVariant,
                            animationSpec = tween(180),
                            label = "dateChipBg"
                        )
                        val dateChipFg by animateColorAsState(
                            targetValue = if (useDateFilter) colorScheme.primary else colorScheme.onSurfaceVariant,
                            animationSpec = tween(180),
                            label = "dateChipFg"
                        )
                        Surface(
                            onClick = { useDateFilter = !useDateFilter },
                            color = dateChipBg,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = if (useDateFilter) "Per Tanggal" else "Semua Waktu",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = dateChipFg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                            )
                        }
                        if (useDateFilter) {
                            DatePickerField(
                                label = "Tanggal",
                                isoDate = filterDate,
                                onDateSelected = { filterDate = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DropdownSelector(
                            label = "Line",
                            selectedText = activeLineLabel,
                            options = lineOptions,
                            onSelected = {
                                filterLineId = it
                                filterMachineId = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        DropdownSelector(
                            label = "Shift",
                            selectedText = activeShiftLabel,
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
        }
        HorizontalDivider(
            thickness = 0.75.dp,
            color = colorScheme.outlineVariant.copy(alpha = 0.6f)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (viewModel.historyError != null) {
                item {
                    ErrorBanner(
                        message = viewModel.historyError!!,
                        onRetry = triggerLoad,
                        onOpenServerConfig = onOpenServerConfig
                    )
                }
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
                            color = colorScheme.primaryContainer.copy(alpha = 0.6f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "REKAP (${records.size} CATATAN)",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    RecapStat("OK", formatNumber(sumOk))
                                    RecapStat("Reject", formatNumber(sumReject))
                                    RecapStat("Total", formatNumber(sumTotal))
                                    RecapStat("Rate", formatPercent2(rejRate))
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

            item { Spacer(modifier = Modifier.height(6.dp)) }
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
private fun RecapStat(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.tabular(),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ProductionHistoryCard(record: ProductionRecord, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current

    QuietSurface(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        onClick = onClick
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
                Text(
                    text = "${record.lineName ?: "Line ${record.lineId}"} · ${record.machineName ?: "All Line"}",
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Shift ${record.shift}",
                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OK ${formatNumber(record.productionOk)}",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = quietColors.success
                )
                Text(
                    text = "Reject ${formatNumber(record.rejectQty)}",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = if (record.rejectQty > 0) quietColors.danger else colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Total ${formatNumber(record.totalOutput)} unit",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${record.productionDate} · ${record.productionTime}",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colorScheme.onSurfaceVariant
                )
                Text(
                    text = record.operatorName,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            if (record.notes.isNotBlank()) {
                Surface(
                    color = colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = record.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current
    var okText by remember(record.id) { mutableStateOf(record.productionOk.toString()) }
    var rejectText by remember(record.id) { mutableStateOf(record.rejectQty.toString()) }
    var operatorName by remember(record.id) { mutableStateOf(record.operatorName) }
    var notes by remember(record.id) { mutableStateOf(record.notes) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = colorScheme.surface,
        title = {
            Text(
                text = "Ubah Catatan #${record.id}",
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${record.lineName ?: "Line ${record.lineId}"} · ${record.machineName ?: "All Line"} (${record.productionDate} ${record.productionTime})",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = okText,
                    onValueChange = { if (it.all(Char::isDigit)) okText = it },
                    label = { Text("Jumlah OK") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = quietTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium.tabular(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rejectText,
                    onValueChange = { if (it.all(Char::isDigit)) rejectText = it },
                    label = { Text("Jumlah Reject") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = quietTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium.tabular(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = operatorName,
                    onValueChange = { operatorName = it },
                    label = { Text("Nama Operator") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = quietTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Tambahan") },
                    minLines = 2,
                    shape = MaterialTheme.shapes.small,
                    colors = quietTextFieldColors(),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = okText.toIntOrNull() ?: record.productionOk
                    val rej = rejectText.toIntOrNull() ?: record.rejectQty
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
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                )
            ) {
                Text(
                    text = if (viewModel.isSubmitting) "Menyimpan..." else "Simpan",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { confirmDelete = true }) {
                    Text(
                        text = "Hapus",
                        color = quietColors.danger,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal", color = colorScheme.onSurfaceVariant)
                }
            }
        }
    )

    if (confirmDelete) {
        ConfirmDialog(
            title = "Hapus Data Produksi?",
            message = "Catatan produksi #${record.id} (${record.productionOk} OK) akan dihapus secara permanen.",
            onConfirm = {
                confirmDelete = false
                viewModel.deleteProduction(record.id, onChanged)
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
