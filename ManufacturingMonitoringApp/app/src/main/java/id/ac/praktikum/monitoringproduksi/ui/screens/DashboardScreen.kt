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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.praktikum.monitoringproduksi.data.LineSummary
import id.ac.praktikum.monitoringproduksi.data.formatDisplayDate
import id.ac.praktikum.monitoringproduksi.data.formatGap
import id.ac.praktikum.monitoringproduksi.data.formatNumber
import id.ac.praktikum.monitoringproduksi.data.formatPercent
import id.ac.praktikum.monitoringproduksi.ui.components.ErrorBanner
import id.ac.praktikum.monitoringproduksi.ui.components.KpiCard
import id.ac.praktikum.monitoringproduksi.ui.components.LoadingBox
import id.ac.praktikum.monitoringproduksi.ui.components.StatusBadge
import id.ac.praktikum.monitoringproduksi.ui.theme.StatusColors
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

@Composable
fun DashboardScreen(
    viewModel: MonitoringViewModel,
    onOpenLine: (LineSummary) -> Unit
) {
    val dashboard = viewModel.dashboard
    val error = viewModel.dashboardError
    val loading = viewModel.isLoadingDashboard

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Ringkasan Produksi",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = formatDisplayDate(viewModel.selectedDate),
                        fontSize = 12.5.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }

        if (error != null) {
            item {
                ErrorBanner(message = error, onRetry = { viewModel.loadDashboard() })
            }
        }

        if (loading && dashboard == null) {
            item { LoadingBox() }
            return@LazyColumn
        }

        if (dashboard != null) {
            // Hero Card Utama: Elegan, Terstruktur & Lembut di Mata
            item {
                val achStyle = when {
                    dashboard.achievement >= 100.0 -> StatusColors.Green to StatusColors.GreenBg
                    dashboard.achievement >= 80.0 -> StatusColors.Blue to StatusColors.BlueBg
                    else -> StatusColors.Red to StatusColors.RedBg
                }

                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    colors = CardDefaults.outlinedCardColors(containerColor = Color.White)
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
                                text = "TOTAL OUTPUT HARI INI",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF64748B),
                                letterSpacing = 0.5.sp
                            )
                            StatusBadge(
                                text = "Ach: ${formatPercent(dashboard.achievement)}",
                                fgColor = achStyle.first,
                                bgColor = achStyle.second
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatNumber(dashboard.productionOk),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "/ ${formatNumber(dashboard.target)} unit OK",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        LinearProgressIndicator(
                            progress = { (dashboard.achievement / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = achStyle.first,
                            trackColor = Color(0xFFF1F5F9)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Text(
                                    text = "Total Output: ${formatNumber(dashboard.totalOutput)} unit",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF475569),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                color = if (dashboard.rejectRate > 5.0) Color(0xFFFFF1F2) else Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (dashboard.rejectRate > 5.0) Color(0xFFFECDD3) else Color(0xFFE2E8F0))
                            ) {
                                Text(
                                    text = "Reject: ${formatNumber(dashboard.rejectQty)} (${formatPercent(dashboard.rejectRate)})",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (dashboard.rejectRate > 5.0) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (dashboard.rejectRate > 5.0) Color(0xFFE11D48) else Color(0xFF475569),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Grid KPI 2x2
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Total Line & Mesin",
                        value = "${dashboard.totalLines} Line",
                        subtitle = "${dashboard.machineCount} Mesin aktif",
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Line Normal",
                        value = "${dashboard.normalLines}",
                        subtitle = "Tanpa kendala",
                        valueColor = StatusColors.Green,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Line Bermasalah",
                        value = "${dashboard.problemLines}",
                        subtitle = "Ada mesin STOP/PROBLEM",
                        valueColor = if (dashboard.problemLines > 0) StatusColors.Red else StatusColors.Green,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Problem Mesin Aktif",
                        value = "${dashboard.activeProblems}",
                        subtitle = "Hari ini: ${dashboard.problemCount} laporan",
                        valueColor = if (dashboard.activeProblems > 0) StatusColors.Orange else StatusColors.Green,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kondisi 10 Line Produksi",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Ketuk untuk mesin",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }

            items(dashboard.lines, key = { it.id }) { line ->
                DashboardLineRow(line = line, onClick = { onOpenLine(line) })
            }
        }
    }
}

@Composable
private fun DashboardLineRow(line: LineSummary, onClick: () -> Unit) {
    val style = StatusColors.forLineStatus(line.status)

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
                            text = line.lineCode,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = line.lineName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    StatusBadge(
                        text = line.status,
                        fgColor = style.fg,
                        bgColor = style.bg,
                        borderColor = style.border
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatPercent(line.achievement),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = style.fg
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Buka ${line.lineName}",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (line.achievement / 100.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp),
                color = style.fg,
                trackColor = Color(0xFFF1F5F9)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aktual: ${formatNumber(line.productionOk)} / ${formatNumber(line.target)}",
                    fontSize = 11.5.sp,
                    color = Color(0xFF64748B)
                )
                Text(
                    text = "Gap: ${formatGap(line.gap)}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (line.gap >= 0) StatusColors.Green else StatusColors.Red
                )
                Text(
                    text = if (line.problemCount > 0) "${line.problemCount} Problem" else "Normal",
                    fontSize = 11.5.sp,
                    fontWeight = if (line.problemMachines > 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (line.problemMachines > 0) StatusColors.Red else Color(0xFF64748B)
                )
            }
        }
    }
}
