package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppUpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val releaseNotes: String,
    val downloadUrl: String,
)

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data object NotConfigured : UpdateCheckResult
    data class UpToDate(val currentVersion: String, val currentCode: Int) : UpdateCheckResult
    data class UpdateAvailable(
        val manifest: AppUpdateManifest,
        val currentVersion: String,
        val currentCode: Int,
    ) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateChecker {

    private const val PREFS_NAME = "hd_ekspor_prefs"
    private const val KEY_MANIFEST_URL = "update_manifest_url"

    val SAMPLE_MANIFEST_JSON: String = """
        {
          "versionCode": 2,
          "versionName": "1.1",
          "releaseNotes": "Peningkatan stabilitas ekspor video 1080p dan preset baru.",
          "downloadUrl": "https://contoh-domain.com/hd-ekspor-latest"
        }
    """.trimIndent()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    fun getSavedManifestUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_MANIFEST_URL, "") ?: ""
    }

    fun saveManifestUrl(context: Context, url: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_MANIFEST_URL, url.trim()).apply()
    }

    fun isValidHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        return trimmed.startsWith("https://", ignoreCase = true) && trimmed.length > 10
    }

    fun parseManifestJson(
        jsonText: String,
        currentCode: Int = BuildConfig.VERSION_CODE,
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult {
        return try {
            val obj = JSONObject(jsonText)
            val versionCode = obj.getInt("versionCode")
            val versionName = obj.getString("versionName").trim()
            val releaseNotes = obj.optString("releaseNotes", "Pembaruan aplikasi tersedia.").trim()
            val downloadUrl = obj.getString("downloadUrl").trim()

            if (versionCode <= 0 || versionName.isEmpty()) {
                return UpdateCheckResult.Error("Format versionCode atau versionName tidak valid.")
            }
            if (!isValidHttpsUrl(downloadUrl)) {
                return UpdateCheckResult.Error("URL unduhan di dalam manifest wajib menggunakan HTTPS.")
            }

            if (versionCode > currentCode) {
                UpdateCheckResult.UpdateAvailable(
                    manifest = AppUpdateManifest(
                        versionCode = versionCode,
                        versionName = versionName,
                        releaseNotes = releaseNotes,
                        downloadUrl = downloadUrl,
                    ),
                    currentVersion = currentVersion,
                    currentCode = currentCode,
                )
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    currentCode = currentCode,
                )
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Gagal membaca format JSON manifest pembaruan.")
        }
    }

    suspend fun checkForUpdate(
        manifestUrl: String,
        currentCode: Int = BuildConfig.VERSION_CODE,
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val trimmed = manifestUrl.trim()
        if (trimmed.isEmpty()) {
            return@withContext UpdateCheckResult.NotConfigured
        }
        if (!isValidHttpsUrl(trimmed)) {
            return@withContext UpdateCheckResult.Error("URL manifest wajib diawali https:// demi keamanan.")
        }

        try {
            val request = Request.Builder()
                .url(trimmed)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("Server merespons kode ${response.code}.")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext UpdateCheckResult.Error("Respons server kosong.")
                }
                parseManifestJson(body, currentCode, currentVersion)
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Tidak dapat terhubung ke server pembaruan. Periksa URL dan koneksi internet.")
        }
    }

    fun openDownloadLink(context: Context, downloadUrl: String) {
        if (!isValidHttpsUrl(downloadUrl)) {
            Toast.makeText(context, "Tautan unduhan tidak aman (harus HTTPS).", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak dapat membuka browser untuk tautan pembaruan.", Toast.LENGTH_SHORT).show()
        }
    }
}
