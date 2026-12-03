package id.ac.praktikum.monitoringproduksi.data

import com.google.gson.annotations.SerializedName
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

val JAKARTA_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")
private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")

val PROBLEM_CATEGORIES = listOf("Electrical", "Mechanical", "Sensor", "Quality", "Other")
val PROBLEM_IMPACTS = listOf("Stop Produksi", "Reduced Speed", "Minor")
val PROBLEM_STATUSES = listOf("OPEN", "IN PROGRESS", "RESOLVED")
val SHIFTS = listOf(1, 2, 3)

data class HealthResponse(
    val status: String,
    val database: String? = null,
    @SerializedName("work_date") val workDate: String? = null
)

data class ApiEndpointOption(
    val id: String,
    val name: String,
    val url: String,
    val description: String = "",
    val isPreset: Boolean = false
)

data class ApiCheckResult(
    val isReachable: Boolean,
    val message: String,
    val latencyMs: Long? = null,
    val database: String? = null,
    val workDate: String? = null
)

data class DashboardResponse(
    val date: String,
    @SerializedName("total_lines") val totalLines: Int,
    @SerializedName("machine_count") val machineCount: Int,
    val target: Int,
    @SerializedName("production_ok") val productionOk: Int,
    @SerializedName("reject_qty") val rejectQty: Int,
    @SerializedName("total_output") val totalOutput: Int,
    val achievement: Double,
    @SerializedName("reject_rate") val rejectRate: Double,
    @SerializedName("normal_lines") val normalLines: Int,
    @SerializedName("problem_lines") val problemLines: Int,
    @SerializedName("active_problems") val activeProblems: Int,
    @SerializedName("problem_count") val problemCount: Int,
    val lines: List<LineSummary>
)

data class LineSummary(
    val id: Int,
    @SerializedName("line_code") val lineCode: String,
    @SerializedName("line_name") val lineName: String,
    val description: String,
    val target: Int,
    @SerializedName("production_ok") val productionOk: Int,
    @SerializedName("reject_qty") val rejectQty: Int,
    @SerializedName("total_output") val totalOutput: Int,
    val achievement: Double,
    val gap: Int,
    @SerializedName("reject_rate") val rejectRate: Double,
    val status: String,
    @SerializedName("machine_count") val machineCount: Int,
    @SerializedName("problem_machines") val problemMachines: Int,
    @SerializedName("problem_count") val problemCount: Int
)

data class MachineItem(
    val id: Int,
    @SerializedName("line_id") val lineId: Int,
    @SerializedName("machine_code") val machineCode: String,
    @SerializedName("machine_name") val machineName: String,
    val status: String,
    @SerializedName("production_ok") val productionOk: Int,
    @SerializedName("active_description") val activeDescription: String?
)

data class ProductionRecord(
    val id: Int,
    @SerializedName("line_id") val lineId: Int,
    @SerializedName("line_code") val lineCode: String? = null,
    @SerializedName("line_name") val lineName: String? = null,
    @SerializedName("machine_id") val machineId: Int? = null,
    @SerializedName("machine_code") val machineCode: String? = null,
    @SerializedName("machine_name") val machineName: String? = null,
    @SerializedName("production_date") val productionDate: String,
    @SerializedName("production_time") val productionTime: String,
    val shift: Int,
    @SerializedName("production_ok") val productionOk: Int,
    @SerializedName("reject_qty") val rejectQty: Int,
    @SerializedName("operator_name") val operatorName: String,
    val notes: String,
    @SerializedName("created_at") val createdAt: String? = null
) {
    val totalOutput: Int get() = productionOk + rejectQty
    val rejectRate: Double get() = if (totalOutput > 0) rejectQty * 100.0 / totalOutput else 0.0
}

data class ProblemRecord(
    val id: Int,
    @SerializedName("line_id") val lineId: Int,
    @SerializedName("line_code") val lineCode: String? = null,
    @SerializedName("line_name") val lineName: String? = null,
    @SerializedName("machine_id") val machineId: Int,
    @SerializedName("machine_code") val machineCode: String? = null,
    @SerializedName("machine_name") val machineName: String? = null,
    @SerializedName("problem_category") val problemCategory: String,
    val description: String,
    val impact: String,
    @SerializedName("reported_by") val reportedBy: String,
    @SerializedName("problem_status") val problemStatus: String,
    @SerializedName("reported_at") val reportedAt: String,
    @SerializedName("work_date") val workDate: String,
    val shift: Int,
    @SerializedName("resolved_at") val resolvedAt: String? = null,
    @SerializedName("photo_url") val photoUrl: String? = null
)

fun currentWorkDate(): String {
    val now = ZonedDateTime.now(JAKARTA_ZONE)
    return now.minusHours(6).toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
}

fun currentTimeHHmm(): String {
    val now = LocalTime.now(JAKARTA_ZONE)
    return now.format(DateTimeFormatter.ofPattern("HH:mm"))
}

fun currentShift(): Int {
    val hour = ZonedDateTime.now(JAKARTA_ZONE).hour
    return ((hour - 6 + 24) % 24) / 8 + 1
}

fun currentIsoTimestamp(): String {
    return ZonedDateTime.now(JAKARTA_ZONE)
        .withNano(0)
        .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
}

fun formatNumber(value: Int): String {
    return NumberFormat.getIntegerInstance(ID_LOCALE).format(value)
}

fun formatPercent(value: Double): String {
    return String.format(ID_LOCALE, "%.1f%%", value)
}

fun formatPercent2(value: Double): String {
    return String.format(ID_LOCALE, "%.2f%%", value)
}

fun formatGap(gap: Int): String {
    val prefix = if (gap > 0) "+" else ""
    return "$prefix${formatNumber(gap)}"
}

fun formatTimestampShort(iso: String?): String {
    if (iso.isNullOrBlank()) return "-"
    return try {
        val parsed = OffsetDateTime.parse(iso).atZoneSameInstant(JAKARTA_ZONE)
        parsed.format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", ID_LOCALE))
    } catch (_: Exception) {
        iso
    }
}

fun formatDisplayDate(isoDate: String): String {
    return try {
        LocalDate.parse(isoDate).format(DateTimeFormatter.ofPattern("dd MMM yyyy", ID_LOCALE))
    } catch (_: Exception) {
        isoDate
    }
}
