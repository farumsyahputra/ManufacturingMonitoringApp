package id.ac.praktikum.monitoringproduksi.data

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

object ApiClient {
    const val LAN_WIFI_URL = "http://192.168.1.6:8765/"
    const val ADB_REVERSE_URL = "http://127.0.0.1:8765/"
    const val EMULATOR_URL = "http://10.0.2.2:8765/"

    const val DEFAULT_BASE_URL = LAN_WIFI_URL

    val DEFAULT_ENDPOINTS: List<ApiEndpointOption> = listOf(
        ApiEndpointOption(
            id = "preset_lan_wifi",
            name = "Wi-Fi Lokal (HP Fisik)",
            url = LAN_WIFI_URL,
            description = "HP & Laptop dalam jaringan Wi-Fi yang sama",
            isPreset = true
        ),
        ApiEndpointOption(
            id = "preset_adb_reverse",
            name = "ADB Reverse (Wireless / USB)",
            url = ADB_REVERSE_URL,
            description = "Debugging nirkabel/USB via adb reverse tcp:8765 tcp:8765",
            isPreset = true
        ),
        ApiEndpointOption(
            id = "preset_emulator",
            name = "Emulator Android (AVD)",
            url = EMULATOR_URL,
            description = "Khusus Android Virtual Device di komputer ini",
            isPreset = true
        )
    )

    private var currentUrl: String = DEFAULT_BASE_URL
    private var serviceInstance: ApiService? = null

    private val gson = GsonBuilder()
        .serializeNulls()
        .create()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .writeTimeout(4, TimeUnit.SECONDS)
        .build()

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Alamat server tidak boleh kosong." }
        val withScheme = when {
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.contains("://") -> throw IllegalArgumentException("Gunakan protokol http:// atau https://.")
            else -> "http://$trimmed"
        }
        val candidate = if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        val parsed = candidate.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Format URL tidak valid. Contoh: http://192.168.1.6:8765/")
        require(parsed.host.isNotBlank()) { "Host / IP server tidak valid." }
        return parsed.toString()
    }

    @Synchronized
    fun getService(baseUrl: String = currentUrl): ApiService {
        val normalized = normalizeUrl(baseUrl)
        if (serviceInstance == null || normalized != currentUrl) {
            val built = Retrofit.Builder()
                .baseUrl(normalized)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(ApiService::class.java)
            currentUrl = normalized
            serviceInstance = built
        }
        return serviceInstance!!
    }

    suspend fun checkHealth(baseUrl: String): ApiCheckResult = withContext(Dispatchers.IO) {
        val normalized = try {
            normalizeUrl(baseUrl)
        } catch (e: Exception) {
            return@withContext ApiCheckResult(
                isReachable = false,
                message = e.message ?: "Alamat server tidak valid."
            )
        }

        val started = System.currentTimeMillis()
        try {
            val probeService = Retrofit.Builder()
                .baseUrl(normalized)
                .client(probeClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(ApiService::class.java)

            val health = probeService.getHealth()
            val latency = System.currentTimeMillis() - started
            if (health.status.equals("ok", ignoreCase = true)) {
                ApiCheckResult(
                    isReachable = true,
                    message = "Terhubung (${latency} ms · ${health.database ?: "SQLite"})",
                    latencyMs = latency,
                    database = health.database,
                    workDate = health.workDate
                )
            } else {
                ApiCheckResult(
                    isReachable = false,
                    message = "Server merespons status '${health.status}'",
                    latencyMs = latency
                )
            }
        } catch (e: Exception) {
            ApiCheckResult(
                isReachable = false,
                message = readableError(e, normalized)
            )
        }
    }

    fun readableError(error: Throwable, targetUrl: String = currentUrl): String {
        return when (error) {
            is HttpException -> {
                val raw = try {
                    error.response()?.errorBody()?.string()
                } catch (_: Exception) {
                    null
                }
                val parsedMessage = try {
                    raw?.let {
                        JsonParser.parseString(it).asJsonObject.get("message")?.asString
                    }
                } catch (_: Exception) {
                    null
                }
                parsedMessage ?: "Permintaan gagal (HTTP ${error.code()})."
            }
            is ConnectException -> {
                "Koneksi ditolak oleh $targetUrl. Pastikan server Python berjalan (python backend\\server.py) atau aktifkan adb reverse."
            }
            is SocketTimeoutException -> {
                "Waktu koneksi habis ke $targetUrl. Pastikan HP & laptop di Wi-Fi yang sama, alamat IP benar, dan Firewall tidak memblokir port 8765."
            }
            is UnknownHostException -> {
                "Host server tidak ditemukan ($targetUrl). Periksa penulisan alamat IP / domain."
            }
            is SSLException -> {
                "Gagal negosiasi HTTPS ke $targetUrl. Untuk server lokal gunakan http://."
            }
            is IllegalArgumentException -> {
                error.message ?: "Alamat server REST API tidak valid."
            }
            is IOException -> {
                "Tidak dapat terhubung ke $targetUrl (${error.localizedMessage ?: "gangguan jaringan"})."
            }
            else -> error.localizedMessage ?: "Terjadi kesalahan tidak terduga."
        }
    }
}
