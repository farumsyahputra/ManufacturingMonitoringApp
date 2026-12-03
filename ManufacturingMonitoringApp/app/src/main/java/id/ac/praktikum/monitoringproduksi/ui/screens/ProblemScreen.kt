package id.ac.praktikum.monitoringproduksi.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.praktikum.monitoringproduksi.data.PROBLEM_STATUSES
import id.ac.praktikum.monitoringproduksi.data.ProblemRecord
import id.ac.praktikum.monitoringproduksi.data.formatTimestampShort
import id.ac.praktikum.monitoringproduksi.ui.components.ConfirmDialog
import id.ac.praktikum.monitoringproduksi.ui.components.DropdownSelector
import id.ac.praktikum.monitoringproduksi.ui.components.EmptyStateBox
import id.ac.praktikum.monitoringproduksi.ui.components.ErrorBanner
import id.ac.praktikum.monitoringproduksi.ui.components.LoadingBox
import id.ac.praktikum.monitoringproduksi.ui.components.StatusBadge
import id.ac.praktikum.monitoringproduksi.ui.theme.StatusColors
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

@Composable
fun ProblemScreen(viewModel: MonitoringViewModel) {
    var filterLineId by remember { mutableStateOf<Int?>(null) }
    var filterStatus by remember { mutableStateOf<String?>(null) }
    var selectedProblem by remember { mutableStateOf<ProblemRecord?>(null) }

    LaunchedEffect(filterLineId, filterStatus) {
        viewModel.loadProblems(lineId = filterLineId, status = filterStatus)
    }

    val lines = viewModel.dashboard?.lines.orEmpty()
    val lineOptions = buildList<Pair<Int?, String>> {
        add(null to "Semua Line")
        lines.forEach { add(it.id to it.lineName) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        // Bar Filter Modern & Rapi
        Surface(
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Filter Status Pills
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = filterStatus == null,
                            onClick = { filterStatus = null },
                            label = { Text("Semua Status", fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFFF8FAFC),
                                labelColor = Color(0xFF475569)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = filterStatus == null,
                                borderColor = Color(0xFFE2E8F0),
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                    items(PROBLEM_STATUSES) { status ->
                        val isSelected = filterStatus == status
                        FilterChip(
                            selected = isSelected,
                            onClick = { filterStatus = if (isSelected) null else status },
                            label = { Text(status, fontSize = 12.5.sp, fontWeight = FontWeight.Medium) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFFF8FAFC),
                                labelColor = Color(0xFF475569)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = Color(0xFFE2E8F0),
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                // Filter Line Dropdown
                DropdownSelector(
                    label = "Filter Line Produksi",
                    selectedText = lineOptions.firstOrNull { it.first == filterLineId }?.second ?: "Semua Line",
                    options = lineOptions,
                    onSelected = { filterLineId = it }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (viewModel.problemsError != null) {
                item {
                    ErrorBanner(
                        message = viewModel.problemsError!!,
                        onRetry = { viewModel.loadProblems(lineId = filterLineId, status = filterStatus) }
                    )
                }
            }

            if (viewModel.isLoadingProblems && viewModel.problemList.isEmpty()) {
                item { LoadingBox("Memuat daftar problem mesin...") }
                return@LazyColumn
            }

            if (viewModel.problemList.isEmpty()) {
                item {
                    EmptyStateBox(
                        title = "Tidak ada laporan problem",
                        subtitle = "Semua mesin berjalan normal atau tidak ada problem yang cocok dengan filter saat ini."
                    )
                }
            } else {
                items(viewModel.problemList, key = { it.id }) { problem ->
                    ProblemCard(problem = problem, onClick = { selectedProblem = problem })
                }
            }
        }
    }

    selectedProblem?.let { problem ->
        ProblemDetailDialog(
            problem = problem,
            viewModel = viewModel,
            onDismiss = { selectedProblem = null },
            onUpdated = {
                selectedProblem = null
                viewModel.loadProblems(lineId = filterLineId, status = filterStatus)
            }
        )
    }
}

@Composable
fun ProblemCard(problem: ProblemRecord, onClick: () -> Unit) {
    val style = StatusColors.forProblemStatus(problem.problemStatus)
    val ticketCode = "P${problem.id.toString().padStart(3, '0')}"

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Ticket Code, Line/Machine, Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = ticketCode,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${problem.lineName ?: "Line ${problem.lineId}"} • ${problem.machineName ?: "Mesin ${problem.machineId}"}",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                }
                StatusBadge(
                    text = problem.problemStatus,
                    fgColor = style.fg,
                    bgColor = style.bg,
                    borderColor = style.border
                )
            }

            // Description
            Text(
                text = problem.description,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1E293B),
                lineHeight = 20.sp
            )

            // Tags Row: Kategori & Dampak (Rapi & Terpisah, Anti AI Slop)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Text(
                        text = problem.problemCategory,
                        fontSize = 11.sp,
                        color = Color(0xFF475569),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                val impactColor = when (problem.impact) {
                    "Stop Produksi" -> Color(0xFFE11D48) to Color(0xFFFFF1F2)
                    "Reduced Speed" -> Color(0xFFD97706) to Color(0xFFFFFBEB)
                    else -> Color(0xFF64748B) to Color(0xFFF8FAFC)
                }
                Surface(
                    color = impactColor.second,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, impactColor.first.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = problem.impact,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = impactColor.first,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))

            // Footer Row: Pelapor & Waktu Lapor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pelapor: ${problem.reportedBy}",
                    fontSize = 11.5.sp,
                    color = Color(0xFF64748B)
                )
                Text(
                    text = "${formatTimestampShort(problem.reportedAt)} (Shift ${problem.shift})",
                    fontSize = 11.5.sp,
                    color = Color(0xFF94A3B8)
                )
            }
        }
    }
}

@Composable
fun ProblemDetailDialog(
    problem: ProblemRecord,
    viewModel: MonitoringViewModel,
    onDismiss: () -> Unit,
    onUpdated: () -> Unit
) {
    var photo by remember(problem.id) { mutableStateOf<Bitmap?>(null) }
    var loadingPhoto by remember(problem.id) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(problem.id, problem.photoUrl) {
        if (!problem.photoUrl.isNullOrBlank()) {
            loadingPhoto = true
            viewModel.loadProblemPhoto(problem.id) { bmp ->
                photo = bmp
                loadingPhoto = false
            }
        }
    }

    val style = StatusColors.forProblemStatus(problem.problemStatus)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = Color.White,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Laporan P${problem.id.toString().padStart(3, '0')}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                StatusBadge(
                    text = problem.problemStatus,
                    fgColor = style.fg,
                    bgColor = style.bg,
                    borderColor = style.border
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${problem.lineName ?: "Line ${problem.lineId}"} — ${problem.machineName ?: "Mesin ${problem.machineId}"}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Kategori: ${problem.problemCategory} • Dampak: ${problem.impact}",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                        Text(
                            text = "Pelapor: ${problem.reportedBy} (Shift ${problem.shift})",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                        Text(
                            text = "Waktu Lapor: ${formatTimestampShort(problem.reportedAt)}",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                        if (!problem.resolvedAt.isNullOrBlank()) {
                            Text(
                                text = "Selesai: ${formatTimestampShort(problem.resolvedAt)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusColors.Green
                            )
                        }
                    }
                }

                Text(
                    text = "Deskripsi Gangguan:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B)
                )
                Text(
                    text = problem.description,
                    fontSize = 14.sp,
                    color = Color(0xFF1E293B),
                    lineHeight = 20.sp
                )

                if (loadingPhoto) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Memuat foto lampiran...", fontSize = 12.sp, color = Color(0xFF64748B))
                    }
                }

                photo?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Foto kondisi mesin",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                HorizontalDivider(color = Color(0xFFF1F5F9))

                Text(
                    text = "Ubah Status Penanganan:",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0F172A)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PROBLEM_STATUSES.forEach { targetStatus ->
                        val isCurrent = problem.problemStatus == targetStatus
                        if (isCurrent) {
                            OutlinedButton(
                                onClick = {},
                                enabled = false,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("✓ $targetStatus", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = {
                                    viewModel.updateProblemStatus(problem.id, targetStatus, onUpdated)
                                },
                                enabled = !viewModel.isSubmitting,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (targetStatus == "RESOLVED") StatusColors.Green else MaterialTheme.colorScheme.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(targetStatus, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = Color(0xFF64748B))
            }
        },
        dismissButton = {
            TextButton(onClick = { confirmDelete = true }) {
                Text("Hapus Laporan", color = StatusColors.Red, fontWeight = FontWeight.SemiBold)
            }
        }
    )

    if (confirmDelete) {
        ConfirmDialog(
            title = "Hapus Laporan Problem?",
            message = "Laporan P${problem.id.toString().padStart(3, '0')} akan dihapus secara permanen dari sistem.",
            onConfirm = {
                confirmDelete = false
                viewModel.deleteProblem(problem.id, onUpdated)
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
