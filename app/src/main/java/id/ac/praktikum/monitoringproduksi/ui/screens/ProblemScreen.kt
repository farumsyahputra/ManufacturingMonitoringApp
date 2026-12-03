package id.ac.praktikum.monitoringproduksi.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ac.praktikum.monitoringproduksi.data.PROBLEM_STATUSES
import id.ac.praktikum.monitoringproduksi.data.ProblemRecord
import id.ac.praktikum.monitoringproduksi.data.formatTimestampShort
import id.ac.praktikum.monitoringproduksi.ui.components.ConfirmDialog
import id.ac.praktikum.monitoringproduksi.ui.components.DropdownSelector
import id.ac.praktikum.monitoringproduksi.ui.components.EmptyStateBox
import id.ac.praktikum.monitoringproduksi.ui.components.ErrorBanner
import id.ac.praktikum.monitoringproduksi.ui.components.LoadingBox
import id.ac.praktikum.monitoringproduksi.ui.components.QuietSurface
import id.ac.praktikum.monitoringproduksi.ui.components.StatusBadge
import id.ac.praktikum.monitoringproduksi.ui.theme.LocalQuietColors
import id.ac.praktikum.monitoringproduksi.ui.theme.tabular
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

/**
 * ProblemScreen — Calm Minimalist Breakdown Ticket List & Dispatch Dialog
 */
@Composable
fun ProblemScreen(
    viewModel: MonitoringViewModel,
    onOpenServerConfig: () -> Unit = {}
) {
    var filterLineId by remember { mutableStateOf<Int?>(null) }
    var filterStatus by remember { mutableStateOf<String?>(null) }
    var selectedProblem by remember { mutableStateOf<ProblemRecord?>(null) }
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(filterLineId, filterStatus, viewModel.baseUrl, viewModel.apiSessionVersion) {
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
            .background(colorScheme.background)
    ) {
        // Quiet Filter Strip (tanpa kotak border 4 sisi)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    QuietFilterPill(
                        label = "Semua",
                        selected = filterStatus == null,
                        onClick = { filterStatus = null }
                    )
                }
                items(PROBLEM_STATUSES) { status ->
                    val isSelected = filterStatus == status
                    QuietFilterPill(
                        label = status,
                        selected = isSelected,
                        onClick = { filterStatus = if (isSelected) null else status }
                    )
                }
            }

            DropdownSelector(
                label = "Filter Line Produksi",
                selectedText = lineOptions.firstOrNull { it.first == filterLineId }?.second ?: "Semua Line",
                options = lineOptions,
                onSelected = { filterLineId = it }
            )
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
            if (viewModel.problemsError != null) {
                item {
                    ErrorBanner(
                        message = viewModel.problemsError!!,
                        onRetry = { viewModel.loadProblems(lineId = filterLineId, status = filterStatus) },
                        onOpenServerConfig = onOpenServerConfig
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
                        subtitle = "Semua mesin berjalan normal atau tidak ada tiket yang cocok dengan filter."
                    )
                }
            } else {
                items(viewModel.problemList, key = { it.id }) { problem ->
                    ProblemCard(problem = problem, onClick = { selectedProblem = problem })
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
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
private fun QuietFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) colorScheme.primary else colorScheme.surfaceVariant,
        animationSpec = tween(180),
        label = "pillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "pillFg"
    )
    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(100.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun ProblemCard(problem: ProblemRecord, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current
    val style = quietColors.forProblemStatus(problem.problemStatus)
    val impactStyle = quietColors.forProblemImpact(problem.impact)
    val ticketCode = "P${problem.id.toString().padStart(3, '0')}"

    QuietSurface(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            text = ticketCode,
                            style = MaterialTheme.typography.labelSmall.tabular().copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${problem.lineName ?: "Line ${problem.lineId}"} · ${problem.machineName ?: "Mesin ${problem.machineId}"}",
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(
                    text = problem.problemStatus,
                    fgColor = style.fg,
                    bgColor = style.bg
                )
            }

            Text(
                text = problem.description,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = problem.problemCategory,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = impactStyle.bg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = problem.impact,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = impactStyle.fg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = problem.reportedBy,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${formatTimestampShort(problem.reportedAt)} · S${problem.shift}",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colorScheme.onSurfaceVariant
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
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current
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

    val style = quietColors.forProblemStatus(problem.problemStatus)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        containerColor = colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Laporan P${problem.id.toString().padStart(3, '0')}",
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    color = colorScheme.onSurface
                )
                StatusBadge(
                    text = problem.problemStatus,
                    fgColor = style.fg,
                    bgColor = style.bg
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${problem.lineName ?: "Line ${problem.lineId}"} · ${problem.machineName ?: "Mesin ${problem.machineId}"}",
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "${problem.problemCategory} · ${problem.impact}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Pelapor: ${problem.reportedBy} (Shift ${problem.shift})",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Dilaporkan: ${formatTimestampShort(problem.reportedAt)}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = colorScheme.onSurfaceVariant
                        )
                        if (!problem.resolvedAt.isNullOrBlank()) {
                            Text(
                                text = "Selesai: ${formatTimestampShort(problem.resolvedAt)}",
                                style = MaterialTheme.typography.bodySmall.tabular().copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = quietColors.success
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Deskripsi Gangguan",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = problem.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface
                    )
                }

                if (loadingPhoto) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary
                        )
                        Text(
                            text = "Memuat foto lampiran...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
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
                            .clip(MaterialTheme.shapes.small)
                    )
                }

                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = colorScheme.outlineVariant.copy(alpha = 0.6f)
                )

                Text(
                    text = "Ubah Status Penanganan",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PROBLEM_STATUSES.forEach { targetStatus ->
                        val isCurrent = problem.problemStatus == targetStatus
                        val shortLabel = when (targetStatus) {
                            "IN PROGRESS" -> "PROSES"
                            else -> targetStatus
                        }
                        if (isCurrent) {
                            FilledTonalButton(
                                onClick = {},
                                enabled = false,
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    disabledContainerColor = colorScheme.surfaceVariant,
                                    disabledContentColor = colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    viewModel.updateProblemStatus(problem.id, targetStatus, onUpdated)
                                },
                                enabled = !viewModel.isSubmitting,
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (targetStatus == "RESOLVED") quietColors.success else colorScheme.primary,
                                    contentColor = if (targetStatus == "RESOLVED") Color.White else colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = colorScheme.onSurfaceVariant)
            }
        },
        dismissButton = {
            TextButton(onClick = { confirmDelete = true }) {
                Text(
                    text = "Hapus",
                    color = quietColors.danger,
                    style = MaterialTheme.typography.labelLarge
                )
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
