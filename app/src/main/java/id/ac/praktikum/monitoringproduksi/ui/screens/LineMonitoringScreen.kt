package id.ac.praktikum.monitoringproduksi.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ac.praktikum.monitoringproduksi.data.LineSummary
import id.ac.praktikum.monitoringproduksi.data.formatDisplayDate
import id.ac.praktikum.monitoringproduksi.data.formatGap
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
 * LineMonitoringScreen — Minimalist Tonal Cards dengan 4 kolom metrik tabular rapi.
 */
@Composable
fun LineMonitoringScreen(
    viewModel: MonitoringViewModel,
    onSelectLine: (LineSummary) -> Unit,
    onOpenServerConfig: () -> Unit = {}
) {
    val lines = viewModel.dashboard?.lines.orEmpty()
    val error = viewModel.dashboardError
    val loading = viewModel.isLoadingDashboard
    val colorScheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Line 01 – Line 10",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onBackground
                )
                Text(
                    text = "${formatDisplayDate(viewModel.selectedDate)} · Ketuk line untuk detail 10 mesin",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }

        if (error != null) {
            item {
                ErrorBanner(
                    message = error,
                    onRetry = { viewModel.loadDashboard() },
                    onOpenServerConfig = onOpenServerConfig
                )
            }
        }

        if (loading && lines.isEmpty()) {
            item { LoadingBox("Memuat data line produksi...") }
            return@LazyColumn
        }

        items(lines, key = { it.id }) { line ->
            LineDetailCard(line = line, onClick = { onSelectLine(line) })
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }
    }
}

@Composable
private fun LineDetailCard(line: LineSummary, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current
    val style = quietColors.forLineStatus(line.status)

    val animatedProgress by animateFloatAsState(
        targetValue = (line.achievement / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "lineProgress"
    )

    QuietSurface(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = line.lineCode,
                            style = MaterialTheme.typography.labelSmall.tabular().copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = line.lineName,
                            style = MaterialTheme.typography.titleSmall,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = line.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusBadge(
                        text = line.status,
                        fgColor = style.fg,
                        bgColor = style.bg
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Lihat mesin",
                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = style.fg,
                trackColor = colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {}
            )

            // 4 Balanced Tabular Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn("Target", formatNumber(line.target), modifier = Modifier.weight(1f))
                MetricColumn("Aktual OK", formatNumber(line.productionOk), modifier = Modifier.weight(1f))
                MetricColumn(
                    "Gap",
                    formatGap(line.gap),
                    color = if (line.gap >= 0) quietColors.success else quietColors.danger,
                    modifier = Modifier.weight(1f)
                )
                MetricColumn(
                    "Ach",
                    formatPercent(line.achievement),
                    color = style.fg,
                    modifier = Modifier.weight(1f)
                )
            }

            // Quiet Footer Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${line.machineCount} mesin aktif",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
                val hasProb = line.problemMachines > 0
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(
                                if (hasProb) quietColors.danger else quietColors.success,
                                CircleShape
                            )
                    )
                    Text(
                        text = if (hasProb) "${line.problemMachines} mesin kendala" else "Semua normal",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = if (hasProb) quietColors.danger else quietColors.success
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.tabular(),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
