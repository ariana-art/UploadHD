package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val providerName: String = "",
    val modelName: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

object AiPlaygroundClient {

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    suspend fun sendChat(
        settings: AiSettings,
        history: List<AiChatMessage>,
        userPrompt: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (settings.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("API key belum diisi. Buka Pengaturan AI terlebih dahulu."))
        }
        val baseUrl = settings.effectiveBaseUrl
        if (!baseUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalStateException("URL provider wajib diawali https:// demi keamanan."))
        }
        val model = settings.effectiveModel
        if (model.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Nama model AI belum diisi."))
        }

        try {
            when (settings.provider) {
                AiProvider.GEMINI -> callGemini(settings, baseUrl, model, history, userPrompt)
                AiProvider.ANTHROPIC -> callAnthropic(settings, baseUrl, model, history, userPrompt)
                AiProvider.OPENAI,
                AiProvider.GROQ,
                AiProvider.OPENROUTER,
                AiProvider.CUSTOM,
                -> callOpenAiCompatible(settings, baseUrl, model, history, userPrompt)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Gagal terhubung ke provider AI."))
        }
    }

    suspend fun testConnection(settings: AiSettings): Result<String> {
        return sendChat(
            settings = settings.copy(temperature = 0.2f),
            history = emptyList(),
            userPrompt = "Balas singkat: Koneksi berhasil.",
        )
    }

    private fun callGemini(
        settings: AiSettings,
        baseUrl: String,
        model: String,
        history: List<AiChatMessage>,
        userPrompt: String,
    ): Result<String> {
        val url = "$baseUrl/models/$model:generateContent"
        val contents = JSONArray()
        history.takeLast(14).forEach { msg ->
            contents.put(
                JSONObject()
                    .put("role", if (msg.isUser) "user" else "model")
                    .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
            )
        }
        contents.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
        )

        val payload = JSONObject().apply {
            if (settings.systemPrompt.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", settings.systemPrompt)))
                )
            }
            put("contents", contents)
            put("generationConfig", JSONObject().put("temperature", settings.temperature.toDouble()))
        }

        val request = Request.Builder()
            .url(url)
            .header("x-goog-api-key", settings.apiKey.trim())
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException(formatHttpError(response.code, body, "Gemini")))
            }
            val text = parseGeminiResponse(body)
            return if (text.isNotBlank()) {
                Result.success(text)
            } else {
                Result.failure(IllegalStateException("Gemini tidak mengembalikan teks balasan."))
            }
        }
    }

    private fun callAnthropic(
        settings: AiSettings,
        baseUrl: String,
        model: String,
        history: List<AiChatMessage>,
        userPrompt: String,
    ): Result<String> {
        val url = "$baseUrl/messages"
        val messages = JSONArray()
        history.takeLast(14).forEach { msg ->
            messages.put(
                JSONObject()
                    .put("role", if (msg.isUser) "user" else "assistant")
                    .put("content", msg.text)
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject().apply {
            put("model", model)
            put("max_tokens", 1024)
            put("temperature", settings.temperature.toDouble().coerceIn(0.0, 1.0))
            if (settings.systemPrompt.isNotBlank()) {
                put("system", settings.systemPrompt)
            }
            put("messages", messages)
        }

        val request = Request.Builder()
            .url(url)
            .header("x-api-key", settings.apiKey.trim())
            .header("anthropic-version", "2023-06-01")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException(formatHttpError(response.code, body, "Claude")))
            }
            val text = parseAnthropicResponse(body)
            return if (text.isNotBlank()) {
                Result.success(text)
            } else {
                Result.failure(IllegalStateException("Claude tidak mengembalikan teks balasan."))
            }
        }
    }

    private fun callOpenAiCompatible(
        settings: AiSettings,
        baseUrl: String,
        model: String,
        history: List<AiChatMessage>,
        userPrompt: String,
    ): Result<String> {
        val url = "$baseUrl/chat/completions"
        val messages = JSONArray()
        if (settings.systemPrompt.isNotBlank()) {
            messages.put(JSONObject().put("role", "system").put("content", settings.systemPrompt))
        }
        history.takeLast(14).forEach { msg ->
            messages.put(
                JSONObject()
                    .put("role", if (msg.isUser) "user" else "assistant")
                    .put("content", msg.text)
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", settings.temperature.toDouble())
            put("messages", messages)
        }

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${settings.apiKey.trim()}")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return Result.failure(
                    IllegalStateException(formatHttpError(response.code, body, settings.provider.shortName))
                )
            }
            val text = parseOpenAiResponse(body)
            return if (text.isNotBlank()) {
                Result.success(text)
            } else {
                Result.failure(IllegalStateException("${settings.provider.shortName} tidak mengembalikan teks balasan."))
            }
        }
    }

    internal fun parseGeminiResponse(body: String): String {
        val obj = JSONObject(body)
        val candidates = obj.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val text = parts.getJSONObject(i).optString("text", "")
            if (text.isNotEmpty()) sb.append(text)
        }
        return sb.toString().trim()
    }

    internal fun parseAnthropicResponse(body: String): String {
        val obj = JSONObject(body)
        val content = obj.optJSONArray("content") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until content.length()) {
            val item = content.getJSONObject(i)
            if (item.optString("type") == "text") {
                sb.append(item.optString("text", ""))
            }
        }
        return sb.toString().trim()
    }

    internal fun parseOpenAiResponse(body: String): String {
        val obj = JSONObject(body)
        val choices = obj.optJSONArray("choices") ?: return ""
        if (choices.length() == 0) return ""
        return choices.getJSONObject(0)
            .optJSONObject("message")
            ?.optString("content", "")
            ?.trim()
            .orEmpty()
    }

    private fun formatHttpError(code: Int, body: String, provider: String): String {
        val serverMsg = try {
            val obj = JSONObject(body)
            obj.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
        return when (code) {
            401, 403 -> "$provider menolak API key ($code). Periksa kembali key Anda di Pengaturan AI."
            404 -> "Model atau endpoint $provider tidak ditemukan ($code).${serverMsg?.let { " $it" } ?: ""}"
            429 -> "Batas kuota / rate limit $provider tercapai (429). Coba lagi sebentar."
            else -> "Gagal dari $provider (HTTP $code).${serverMsg?.let { " $it" } ?: ""}"
        }
    }
}
