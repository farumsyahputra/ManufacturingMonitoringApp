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
import id.ac.praktikum.monitoringproduksi.ui.components.LoadingBox
import id.ac.praktikum.monitoringproduksi.ui.components.StatusBadge
import id.ac.praktikum.monitoringproduksi.ui.theme.StatusColors
import id.ac.praktikum.monitoringproduksi.viewmodel.MonitoringViewModel

@Composable
fun LineMonitoringScreen(
    viewModel: MonitoringViewModel,
    onSelectLine: (LineSummary) -> Unit
) {
    val lines = viewModel.dashboard?.lines.orEmpty()
    val error = viewModel.dashboardError
    val loading = viewModel.isLoadingDashboard

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Monitoring Line 01 - Line 10",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "Tanggal kerja: ${formatDisplayDate(viewModel.selectedDate)} • Ketuk line untuk detail mesin",
                    fontSize = 12.5.sp,
                    color = Color(0xFF64748B)
                )
            }
        }

        if (error != null) {
            item { ErrorBanner(message = error, onRetry = { viewModel.loadDashboard() }) }
        }

        if (loading && lines.isEmpty()) {
            item { LoadingBox() }
            return@LazyColumn
        }

        items(lines, key = { it.id }) { line ->
            LineDetailCard(line = line, onClick = { onSelectLine(line) })
        }
    }
}

@Composable
private fun LineDetailCard(line: LineSummary, onClick: () -> Unit) {
    val style = StatusColors.forLineStatus(line.status)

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
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Column {
                        Text(
                            text = line.lineName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = line.description,
                            fontSize = 11.5.sp,
                            color = Color(0xFF64748B)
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
                        bgColor = style.bg,
                        borderColor = style.border
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Lihat mesin",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (line.achievement / 100.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = style.fg,
                trackColor = Color(0xFFF1F5F9)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricPair("Target", "${formatNumber(line.target)}")
                MetricPair("Aktual OK", "${formatNumber(line.productionOk)}")
                MetricPair(
                    "Gap",
                    formatGap(line.gap),
                    color = if (line.gap >= 0) StatusColors.Green else StatusColors.Red
                )
                MetricPair("Achievement", formatPercent(line.achievement), color = style.fg)
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${line.machineCount} Mesin aktif",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
                Text(
                    text = if (line.problemMachines > 0) "⚠️ ${line.problemMachines} mesin bermasalah" else "✓ Semua mesin lancar",
                    fontSize = 12.sp,
                    fontWeight = if (line.problemMachines > 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (line.problemMachines > 0) StatusColors.Red else StatusColors.Green
                )
            }
        }
    }
}

@Composable
private fun MetricPair(
    label: String,
    value: String,
    color: Color = Color(0xFF0F172A)
) {
    Column {
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color(0xFF94A3B8)
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
