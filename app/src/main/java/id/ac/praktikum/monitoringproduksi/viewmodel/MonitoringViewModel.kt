package id.ac.praktikum.monitoringproduksi.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import id.ac.praktikum.monitoringproduksi.data.ApiCheckResult
import id.ac.praktikum.monitoringproduksi.data.ApiClient
import id.ac.praktikum.monitoringproduksi.data.ApiEndpointOption
import id.ac.praktikum.monitoringproduksi.data.DashboardResponse
import id.ac.praktikum.monitoringproduksi.data.LineSummary
import id.ac.praktikum.monitoringproduksi.data.MachineItem
import id.ac.praktikum.monitoringproduksi.data.ProblemRecord
import id.ac.praktikum.monitoringproduksi.data.ProductionRecord
import id.ac.praktikum.monitoringproduksi.data.currentIsoTimestamp
import id.ac.praktikum.monitoringproduksi.data.currentWorkDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class MonitoringViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("monitoring_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    var baseUrl by mutableStateOf(loadSafeSavedUrl())
        private set

    var customEndpoints by mutableStateOf(loadSavedCustomEndpoints())
        private set

    val apiEndpoints: List<ApiEndpointOption>
        get() = ApiClient.DEFAULT_ENDPOINTS + customEndpoints

    val activeEndpointName: String
        get() = apiEndpoints.firstOrNull { it.url == baseUrl }?.name
            ?: baseUrl.removePrefix("http://").removePrefix("https://").removeSuffix("/")

    var endpointChecks by mutableStateOf<Map<String, ApiCheckResult>>(emptyMap())
        private set

    var checkingUrls by mutableStateOf<Set<String>>(emptySet())
        private set

    var isProbingAll by mutableStateOf(false)
        private set

    var apiSessionVersion by mutableIntStateOf(0)
        private set

    // null = ikuti pengaturan sistem, true/false = pilihan manual pengguna
    var darkThemeOverride by mutableStateOf<Boolean?>(
        if (prefs.contains("dark_theme")) prefs.getBoolean("dark_theme", false) else null
    )
        private set

    fun setDarkTheme(enabled: Boolean) {
        darkThemeOverride = enabled
        prefs.edit().putBoolean("dark_theme", enabled).apply()
    }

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
    private var lastFormLineId: Int? = null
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

    private fun loadSafeSavedUrl(): String {
        val raw = prefs.getString("server_url", ApiClient.DEFAULT_BASE_URL) ?: ApiClient.DEFAULT_BASE_URL
        return try {
            ApiClient.normalizeUrl(raw)
        } catch (_: Exception) {
            ApiClient.DEFAULT_BASE_URL
        }
    }

    private fun loadSavedCustomEndpoints(): List<ApiEndpointOption> {
        val json = prefs.getString("custom_api_endpoints", null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ApiEndpointOption>>() {}.type
            val parsed: List<ApiEndpointOption> = gson.fromJson(json, type) ?: emptyList()
            parsed.mapNotNull { item ->
                try {
                    item.copy(
                        url = ApiClient.normalizeUrl(item.url),
                        isPreset = false
                    )
                } catch (_: Exception) {
                    null
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistCustomEndpoints(list: List<ApiEndpointOption>) {
        customEndpoints = list
        prefs.edit().putString("custom_api_endpoints", gson.toJson(list)).apply()
    }

    private fun api() = ApiClient.getService(baseUrl)

    init {
        testEndpoint(baseUrl)
        loadDashboard()
        loadProblems()
    }

    fun consumeSnackbar() {
        snackbarMessage = null
    }

    fun updateServerUrl(newUrl: String) {
        val normalized = try {
            ApiClient.normalizeUrl(newUrl)
        } catch (e: Exception) {
            snackbarMessage = e.message ?: "Alamat server tidak valid."
            return
        }
        val urlChanged = normalized != baseUrl
        baseUrl = normalized
        prefs.edit().putString("server_url", normalized).apply()

        if (urlChanged) {
            dashboard = null
            machines = emptyList()
            formMachines = emptyList()
            problemList = emptyList()
            productionHistory = emptyList()
            problemHistory = emptyList()
            dashboardError = null
            machinesError = null
            problemsError = null
            historyError = null
        }

        apiSessionVersion += 1
        snackbarMessage = "REST API aktif: $activeEndpointName ($normalized)"
        testEndpoint(normalized)
        refreshAll()
    }

    fun addCustomEndpoint(
        name: String,
        rawUrl: String,
        selectAfterSave: Boolean = true
    ): String? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return "Nama server wajib diisi."
        }
        val normalized = try {
            ApiClient.normalizeUrl(rawUrl)
        } catch (e: Exception) {
            return e.message ?: "Alamat URL tidak valid."
        }

        val existingPreset = ApiClient.DEFAULT_ENDPOINTS.firstOrNull { it.url == normalized }
        if (existingPreset != null) {
            if (selectAfterSave) {
                updateServerUrl(existingPreset.url)
            }
            return null
        }

        val updated = customEndpoints.filterNot { it.url == normalized } + ApiEndpointOption(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            url = normalized,
            description = "Server custom tersimpan",
            isPreset = false
        )
        persistCustomEndpoints(updated)
        if (selectAfterSave) {
            updateServerUrl(normalized)
        } else {
            testEndpoint(normalized)
            snackbarMessage = "REST API \"$cleanName\" ditambahkan."
        }
        return null
    }

    fun deleteCustomEndpoint(id: String) {
        val target = customEndpoints.firstOrNull { it.id == id } ?: return
        val remaining = customEndpoints.filterNot { it.id == id }
        persistCustomEndpoints(remaining)
        if (baseUrl == target.url) {
            updateServerUrl(ApiClient.DEFAULT_BASE_URL)
        } else {
            snackbarMessage = "Server \"${target.name}\" dihapus."
        }
    }

    fun testEndpoint(rawUrl: String, onResult: ((ApiCheckResult) -> Unit)? = null) {
        val normalized = try {
            ApiClient.normalizeUrl(rawUrl)
        } catch (e: Exception) {
            val invalid = ApiCheckResult(
                isReachable = false,
                message = e.message ?: "Alamat URL tidak valid."
            )
            onResult?.invoke(invalid)
            return
        }

        viewModelScope.launch {
            checkingUrls = checkingUrls + normalized
            try {
                val result = ApiClient.checkHealth(normalized)
                endpointChecks = endpointChecks + (normalized to result)
                onResult?.invoke(result)
            } finally {
                checkingUrls = checkingUrls - normalized
            }
        }
    }

    fun testAllEndpoints() {
        val targets = apiEndpoints.map { it.url }.distinct()
        viewModelScope.launch {
            isProbingAll = true
            checkingUrls = checkingUrls + targets
            try {
                coroutineScope {
                    targets.forEach { url ->
                        launch {
                            try {
                                val result = ApiClient.checkHealth(url)
                                endpointChecks = endpointChecks + (url to result)
                            } finally {
                                checkingUrls = checkingUrls - url
                            }
                        }
                    }
                }
            } finally {
                isProbingAll = false
            }
        }
    }

    fun updateSelectedDate(date: String) {
        selectedDate = date
        loadDashboard()
        activeLineId?.let { loadMachines(it) }
    }

    fun refreshAll() {
        apiSessionVersion += 1
        testEndpoint(baseUrl)
        loadDashboard()
        activeLineId?.let { loadMachines(it) }
        lastFormLineId?.let { loadFormMachines(it) }
        loadProblems()
    }

    fun loadDashboard() {
        val targetUrl = baseUrl
        viewModelScope.launch {
            isLoadingDashboard = true
            dashboardError = null
            try {
                dashboard = api().getDashboard(selectedDate)
            } catch (e: Exception) {
                dashboardError = ApiClient.readableError(e, targetUrl)
            } finally {
                isLoadingDashboard = false
            }
        }
    }

    fun loadMachines(lineId: Int) {
        activeLineId = lineId
        val targetUrl = baseUrl
        viewModelScope.launch {
            isLoadingMachines = true
            machinesError = null
            try {
                machines = api().getMachines(lineId, selectedDate)
            } catch (e: Exception) {
                machinesError = ApiClient.readableError(e, targetUrl)
            } finally {
                isLoadingMachines = false
            }
        }
    }

    fun loadFormMachines(lineId: Int) {
        lastFormLineId = lineId
        viewModelScope.launch {
            try {
                formMachines = api().getMachines(lineId, selectedDate)
            } catch (_: Exception) {
                formMachines = emptyList()
            }
        }
    }

    fun loadProblems(lineId: Int? = null, machineId: Int? = null, status: String? = null) {
        val targetUrl = baseUrl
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
                problemsError = ApiClient.readableError(e, targetUrl)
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
        val targetUrl = baseUrl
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
                historyError = ApiClient.readableError(e, targetUrl)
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
        val targetUrl = baseUrl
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
                snackbarMessage = ApiClient.readableError(e, targetUrl)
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
        val targetUrl = baseUrl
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
                snackbarMessage = ApiClient.readableError(e, targetUrl)
            } finally {
                isSubmitting = false
            }
        }
    }

    fun deleteProduction(id: Int, onSuccess: () -> Unit) {
        val targetUrl = baseUrl
        viewModelScope.launch {
            isSubmitting = true
            try {
                api().deleteProduction(id)
                snackbarMessage = "Catatan produksi dihapus."
                loadDashboard()
                onSuccess()
            } catch (e: Exception) {
                snackbarMessage = ApiClient.readableError(e, targetUrl)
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
        val targetUrl = baseUrl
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
                snackbarMessage = ApiClient.readableError(e, targetUrl)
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
        val targetUrl = baseUrl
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
                snackbarMessage = ApiClient.readableError(e, targetUrl)
            } finally {
                isSubmitting = false
            }
        }
    }

    fun deleteProblem(problemId: Int, onSuccess: () -> Unit) {
        val targetUrl = baseUrl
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
                snackbarMessage = ApiClient.readableError(e, targetUrl)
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
