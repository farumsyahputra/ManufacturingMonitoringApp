package id.ac.praktikum.monitoringproduksi.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import id.ac.praktikum.monitoringproduksi.ui.components.MetricChip
import id.ac.praktikum.monitoringproduksi.ui.components.QuietKpiTile
import id.ac.praktikum.monitoringproduksi.ui.components.QuietSurface
import id.ac.praktikum.monitoringproduksi.ui.components.SectionHeader
import id.ac.praktikum.monitoringproduksi.ui.components.StatusBadge
import id.ac.praktikum.monitoringproduksi.ui.theme.LocalQuietColors
import id.ac.praktikum.monitoringproduksi.ui.theme.tabular
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

/**
 * DashboardScreen — Calm Precision Minimalist Layout
 * Hierarki angka tabular, tonal layering tanpa border ramai, daftar line terpadu.
 */
@Composable
fun DashboardScreen(
    viewModel: MonitoringViewModel,
    onOpenLine: (LineSummary) -> Unit,
    onOpenServerConfig: () -> Unit = {}
) {
    val dashboard = viewModel.dashboard
    val error = viewModel.dashboardError
    val loading = viewModel.isLoadingDashboard
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current
    val activeCheck = viewModel.endpointChecks[viewModel.baseUrl]
    val isOnline = error == null && (dashboard != null || activeCheck?.isReachable == true)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Calm Header + Interactive REST API Status Chip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Ringkasan Produksi",
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onBackground
                    )
                    Text(
                        text = "${formatDisplayDate(viewModel.selectedDate)} · ${viewModel.activeEndpointName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val badgeBg = when {
                    error != null -> quietColors.dangerBg
                    loading && dashboard == null -> colorScheme.primaryContainer
                    isOnline -> quietColors.successBg
                    else -> colorScheme.surfaceVariant
                }
                val badgeFg = when {
                    error != null -> quietColors.danger
                    loading && dashboard == null -> colorScheme.primary
                    isOnline -> quietColors.success
                    else -> colorScheme.onSurfaceVariant
                }
                val badgeLabel = when {
                    error != null -> "Offline · API"
                    loading && dashboard == null -> "Menghubungkan"
                    isOnline -> "Live · API"
                    else -> "Pilih API"
                }
                Surface(
                    onClick = onOpenServerConfig,
                    color = badgeBg,
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(badgeFg, CircleShape)
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = badgeFg
                        )
                    }
                }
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

        if (loading && dashboard == null) {
            item { LoadingBox("Memuat data monitoring produksi...") }
            return@LazyColumn
        }

        if (dashboard != null) {
            // 2. Hero Production Overview
            item {
                val achFg = when {
                    dashboard.achievement >= 100.0 -> quietColors.success
                    dashboard.achievement >= 80.0 -> colorScheme.primary
                    else -> quietColors.danger
                }
                val achBg = when {
                    dashboard.achievement >= 100.0 -> quietColors.successBg
                    dashboard.achievement >= 80.0 -> colorScheme.primaryContainer
                    else -> quietColors.dangerBg
                }
                val animatedProgress by animateFloatAsState(
                    targetValue = (dashboard.achievement / 100.0).toFloat().coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                    label = "heroProgress"
                )

                QuietSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OUTPUT HARI INI",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            StatusBadge(
                                text = "Ach ${formatPercent(dashboard.achievement)}",
                                fgColor = achFg,
                                bgColor = achBg
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatNumber(dashboard.productionOk),
                                style = MaterialTheme.typography.displaySmall.tabular(),
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "/ ${formatNumber(dashboard.target)} OK",
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = achFg,
                            trackColor = colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            drawStopIndicator = {}
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricChip(
                                label = "Total",
                                value = "${formatNumber(dashboard.totalOutput)} unit",
                                modifier = Modifier.weight(1f)
                            )
                            val isHighReject = dashboard.rejectRate > 5.0
                            MetricChip(
                                label = "Reject",
                                value = "${formatNumber(dashboard.rejectQty)} (${formatPercent(dashboard.rejectRate)})",
                                color = if (isHighReject) quietColors.danger else colorScheme.onSurface,
                                bgColor = if (isHighReject) quietColors.dangerBg else colorScheme.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. 2x2 Minimal KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuietKpiTile(
                            title = "Line & Mesin",
                            value = "${dashboard.totalLines} Line",
                            subtitle = "${dashboard.machineCount} mesin aktif",
                            icon = Icons.Outlined.Layers,
                            accentFg = colorScheme.primary,
                            accentBg = colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        QuietKpiTile(
                            title = "Line Normal",
                            value = "${dashboard.normalLines}",
                            subtitle = "Tanpa kendala",
                            valueColor = quietColors.success,
                            icon = Icons.Outlined.CheckCircle,
                            accentFg = quietColors.success,
                            accentBg = quietColors.successBg,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val hasProblemLines = dashboard.problemLines > 0
                        QuietKpiTile(
                            title = "Line Kendala",
                            value = "${dashboard.problemLines}",
                            subtitle = if (hasProblemLines) "Perlu perhatian" else "Semua normal",
                            valueColor = if (hasProblemLines) quietColors.danger else quietColors.success,
                            icon = Icons.Outlined.WarningAmber,
                            accentFg = if (hasProblemLines) quietColors.danger else quietColors.success,
                            accentBg = if (hasProblemLines) quietColors.dangerBg else quietColors.successBg,
                            modifier = Modifier.weight(1f)
                        )
                        val hasActiveProb = dashboard.activeProblems > 0
                        QuietKpiTile(
                            title = "Problem Aktif",
                            value = "${dashboard.activeProblems}",
                            subtitle = "${dashboard.problemCount} laporan hari ini",
                            valueColor = if (hasActiveProb) quietColors.warning else quietColors.success,
                            icon = Icons.Outlined.Info,
                            accentFg = if (hasActiveProb) quietColors.warning else quietColors.success,
                            accentBg = if (hasActiveProb) quietColors.warningBg else quietColors.successBg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 4. Section Header
            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "Kondisi 10 Line Produksi",
                    subtitle = "Ketuk baris untuk memeriksa status mesin"
                )
            }

            // 5. Grouped Minimalist Line List (satu wadah bersih + hairline divider)
            item {
                QuietSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        dashboard.lines.forEachIndexed { index, line ->
                            DashboardLineRow(
                                line = line,
                                onClick = { onOpenLine(line) }
                            )
                            if (index < dashboard.lines.lastIndex) {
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

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }
    }
}

@Composable
private fun DashboardLineRow(line: LineSummary, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val quietColors = LocalQuietColors.current
    val style = quietColors.forLineStatus(line.status)

    val animatedProgress by animateFloatAsState(
        targetValue = (line.achievement / 100.0).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "dashLineProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
                        text = line.lineCode,
                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = line.lineName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = formatPercent(line.achievement),
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = style.fg
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "Buka ${line.lineName}",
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${formatNumber(line.productionOk)} / ${formatNumber(line.target)}",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = colorScheme.onSurfaceVariant
            )
            Text(
                text = "Gap ${formatGap(line.gap)}",
                style = MaterialTheme.typography.bodySmall.tabular().copy(
                    fontWeight = FontWeight.Medium
                ),
                color = if (line.gap >= 0) quietColors.success else quietColors.danger
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            if (line.problemMachines > 0) quietColors.danger else quietColors.success,
                            CircleShape
                        )
                )
                Text(
                    text = if (line.problemCount > 0) "${line.problemCount} problem" else "Normal",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (line.problemMachines > 0) FontWeight.Medium else FontWeight.Normal
                    ),
                    color = if (line.problemMachines > 0) quietColors.danger else colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
