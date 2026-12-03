package id.ac.praktikum.monitoringproduksi.data

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object ApiClient {
    const val DEFAULT_BASE_URL = "http://192.168.1.6:8765/"

    private var currentUrl: String = DEFAULT_BASE_URL
    private var serviceInstance: ApiService? = null

    private val gson = GsonBuilder()
        .serializeNulls()
        .create()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    @Synchronized
    fun getService(baseUrl: String = currentUrl): ApiService {
        val normalized = normalizeUrl(baseUrl)
        if (serviceInstance == null || normalized != currentUrl) {
            currentUrl = normalized
            serviceInstance = Retrofit.Builder()
                .baseUrl(currentUrl)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(ApiService::class.java)
        }
        return serviceInstance!!
    }

    fun readableError(error: Throwable): String {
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
            is IOException -> {
                "Tidak dapat terhubung ke server ($currentUrl). Pastikan server Python berjalan dan alamat IP sudah benar."
            }
            else -> error.localizedMessage ?: "Terjadi kesalahan tidak terduga."
        }
    }
}
