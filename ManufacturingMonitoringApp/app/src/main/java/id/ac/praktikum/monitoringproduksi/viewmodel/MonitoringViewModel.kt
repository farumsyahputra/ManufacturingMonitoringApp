package id.ac.praktikum.monitoringproduksi.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.ac.praktikum.monitoringproduksi.data.ApiClient
import id.ac.praktikum.monitoringproduksi.data.DashboardResponse
import id.ac.praktikum.monitoringproduksi.data.LineSummary
import id.ac.praktikum.monitoringproduksi.data.MachineItem
import id.ac.praktikum.monitoringproduksi.data.ProblemRecord
import id.ac.praktikum.monitoringproduksi.data.ProductionRecord
import id.ac.praktikum.monitoringproduksi.data.currentIsoTimestamp
import id.ac.praktikum.monitoringproduksi.data.currentWorkDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class MonitoringViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("monitoring_prefs", Context.MODE_PRIVATE)

    var baseUrl by mutableStateOf(
        prefs.getString("server_url", ApiClient.DEFAULT_BASE_URL) ?: ApiClient.DEFAULT_BASE_URL
    )
        private set

    var selectedDate by mutableStateOf(currentWorkDate())
        private set

    // Dashboard & Line Monitoring
    var dashboard by mutableStateOf<DashboardResponse?>(null)
        private set
    var isLoadingDashboard by mutableStateOf(false)
        private set
    var dashboardError by mutableStateOf<String?>(null)
        private set

    // Machine Monitoring per Line
    var activeLineId by mutableStateOf<Int?>(null)
        private set
    var machines by mutableStateOf<List<MachineItem>>(emptyList())
        private set
    var isLoadingMachines by mutableStateOf(false)
        private set
    var machinesError by mutableStateOf<String?>(null)
        private set

    // Cache mesin untuk dropdown form/filter
    var formMachines by mutableStateOf<List<MachineItem>>(emptyList())
        private set

    // Problem list screen
    var problemList by mutableStateOf<List<ProblemRecord>>(emptyList())
        private set
    var isLoadingProblems by mutableStateOf(false)
        private set
    var problemsError by mutableStateOf<String?>(null)
        private set

    // History screen
    var productionHistory by mutableStateOf<List<ProductionRecord>>(emptyList())
        private set
    var problemHistory by mutableStateOf<List<ProblemRecord>>(emptyList())
        private set
    var isLoadingHistory by mutableStateOf(false)
        private set
    var historyError by mutableStateOf<String?>(null)
        private set

    // Submission & feedback
    var isSubmitting by mutableStateOf(false)
        private set
    var snackbarMessage by mutableStateOf<String?>(null)
        private set

    private fun api() = ApiClient.getService(baseUrl)

    init {
        loadDashboard()
        loadProblems()
    }

    fun consumeSnackbar() {
        snackbarMessage = null
    }

    fun updateServerUrl(newUrl: String) {
        val normalized = try {
            ApiClient.normalizeUrl(newUrl)
        } catch (_: Exception) {
            snackbarMessage = "Alamat server tidak valid."
            return
        }
        baseUrl = normalized
        prefs.edit().putString("server_url", normalized).apply()
        snackbarMessage = "Server diubah ke $normalized"
        refreshAll()
    }

    fun updateSelectedDate(date: String) {
        selectedDate = date
        loadDashboard()
        activeLineId?.let { loadMachines(it) }
    }

    fun refreshAll() {
        loadDashboard()
        activeLineId?.let { loadMachines(it) }
        loadProblems()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            isLoadingDashboard = true
            dashboardError = null
            try {
                dashboard = api().getDashboard(selectedDate)
            } catch (e: Exception) {
                dashboardError = ApiClient.readableError(e)
            } finally {
                isLoadingDashboard = false
            }
        }
    }

    fun loadMachines(lineId: Int) {
        activeLineId = lineId
        viewModelScope.launch {
            isLoadingMachines = true
            machinesError = null
            try {
                machines = api().getMachines(lineId, selectedDate)
            } catch (e: Exception) {
                machinesError = ApiClient.readableError(e)
            } finally {
                isLoadingMachines = false
            }
        }
    }

    fun loadFormMachines(lineId: Int) {
        viewModelScope.launch {
            try {
                formMachines = api().getMachines(lineId, selectedDate)
            } catch (_: Exception) {
                formMachines = emptyList()
            }
        }
    }

    fun loadProblems(lineId: Int? = null, machineId: Int? = null, status: String? = null) {
        viewModelScope.launch {
            isLoadingProblems = true
            problemsError = null
            try {
                problemList = api().getProblems(
                    lineId = lineId,
                    machineId = machineId,
                    status = status
                )
            } catch (e: Exception) {
                problemsError = ApiClient.readableError(e)
            } finally {
                isLoadingProblems = false
            }
        }
    }

    fun loadHistory(
        isProblemTab: Boolean,
        date: String?,
        lineId: Int?,
        machineId: Int?,
        shift: Int?
    ) {
        viewModelScope.launch {
            isLoadingHistory = true
            historyError = null
            try {
                if (isProblemTab) {
                    problemHistory = api().getProblems(
                        date = date,
                        lineId = lineId,
                        machineId = machineId,
                        shift = shift
                    )
                } else {
                    productionHistory = api().getProduction(
                        date = date,
                        lineId = lineId,
                        machineId = machineId,
                        shift = shift
                    )
                }
            } catch (e: Exception) {
                historyError = ApiClient.readableError(e)
            } finally {
                isLoadingHistory = false
            }
        }
    }

    fun submitProduction(
        lineId: Int,
        machineId: Int?,
        productionDate: String,
        productionTime: String,
        shift: Int,
        productionOk: Int,
        rejectQty: Int,
        operatorName: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isSubmitting = true
            try {
                val payload = mapOf<String, Any?>(
                    "line_id" to lineId,
                    "machine_id" to machineId,
                    "production_date" to productionDate,
                    "production_time" to productionTime,
                    "shift" to shift,
                    "production_ok" to productionOk,
                    "reject_qty" to rejectQty,
                    "operator_name" to operatorName.trim(),
                    "notes" to notes.trim(),
                    "request_id" to UUID.randomUUID().toString()
                )
                api().createProduction(payload)
                snackbarMessage = "Data produksi berhasil disimpan."
                loadDashboard()
                if (activeLineId == lineId) loadMachines(lineId)
                onSuccess()
            } catch (e: Exception) {
                snackbarMessage = ApiClient.readableError(e)
            } finally {
                isSubmitting = false
            }
        }
    }

    fun updateProduction(
        id: Int,
        lineId: Int,
        machineId: Int?,
        productionDate: String,
        productionTime: String,
        shift: Int,
        productionOk: Int,
        rejectQty: Int,
        operatorName: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isSubmitting = true
            try {
                val payload = mapOf<String, Any?>(
                    "line_id" to lineId,
                    "machine_id" to machineId,
                    "production_date" to productionDate,
                    "production_time" to productionTime,
                    "shift" to shift,
                    "production_ok" to productionOk,
                    "reject_qty" to rejectQty,
                    "operator_name" to operatorName.trim(),
                    "notes" to notes.trim()
                )
                api().updateProduction(id, payload)
                snackbarMessage = "Catatan produksi berhasil diperbarui."
                loadDashboard()
                onSuccess()
            } catch (e: Exception) {
                snackbarMessage = ApiClient.readableError(e)
            } finally {
                isSubmitting = false
            }
        }
    }

    fun deleteProduction(id: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isSubmitting = true
            try {
                api().deleteProduction(id)
                snackbarMessage = "Catatan produksi dihapus."
                loadDashboard()
                onSuccess()
            } catch (e: Exception) {
                snackbarMessage = ApiClient.readableError(e)
            } finally {
                isSubmitting = false
            }
        }
    }

    fun submitProblem(
        lineId: Int,
        machineId: Int,
        category: String,
        description: String,
        impact: String,
        reportedBy: String,
        photoBase64: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isSubmitting = true
            try {
                val payload = mutableMapOf<String, Any?>(
                    "line_id" to lineId,
                    "machine_id" to machineId,
                    "problem_category" to category,
                    "description" to description.trim(),
                    "impact" to impact,
                    "reported_by" to reportedBy.trim(),
                    "problem_status" to "OPEN",
                    "reported_at" to currentIsoTimestamp(),
                    "request_id" to UUID.randomUUID().toString()
                )
                if (!photoBase64.isNullOrBlank()) {
                    payload["photo_base64"] = photoBase64
                }
                api().createProblem(payload)
                snackbarMessage = "Laporan problem berhasil dikirim ke server."
                loadDashboard()
                loadProblems()
                if (activeLineId == lineId) loadMachines(lineId)
                onSuccess()
            } catch (e: Exception) {
                snackbarMessage = ApiClient.readableError(e)
            } finally {
                isSubmitting = false
            }
        }
    }

    fun updateProblemStatus(
        problemId: Int,
        newStatus: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isSubmitting = true
            try {
                api().updateProblem(problemId, mapOf("problem_status" to newStatus))
                snackbarMessage = "Status problem diperbarui menjadi $newStatus."
                loadDashboard()
                loadProblems()
                activeLineId?.let { loadMachines(it) }
                onSuccess()
            } catch (e: Exception) {
                snackbarMessage = ApiClient.readableError(e)
            } finally {
                isSubmitting = false
            }
        }
    }

    fun deleteProblem(problemId: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isSubmitting = true
            try {
                api().deleteProblem(problemId)
                snackbarMessage = "Laporan problem dihapus."
                loadDashboard()
                loadProblems()
                activeLineId?.let { loadMachines(it) }
                onSuccess()
            } catch (e: Exception) {
                snackbarMessage = ApiClient.readableError(e)
            } finally {
                isSubmitting = false
            }
        }
    }

    fun loadProblemPhoto(problemId: Int, onLoaded: (Bitmap?) -> Unit) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                try {
                    val body = api().getProblemPhoto(problemId)
                    val bytes = body.bytes()
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } catch (_: Exception) {
                    null
                }
            }
            onLoaded(bitmap)
        }
    }

    fun findLine(lineId: Int): LineSummary? = dashboard?.lines?.firstOrNull { it.id == lineId }
}
