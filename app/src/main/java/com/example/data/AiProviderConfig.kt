package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class AiProvider(
    val displayName: String,
    val shortName: String,
    val colorHex: Long,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val suggestedModels: List<String>,
    val keyHint: String,
    val description: String,
) {
    GEMINI(
        displayName = "Google Gemini",
        shortName = "Gemini",
        colorHex = 0xFF4285F4,
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-2.5-flash",
        suggestedModels = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash"),
        keyHint = "AIza...",
        description = "Cepat & cerdas, cocok untuk caption, ide konten, dan tanya jawab.",
    ),
    OPENAI(
        displayName = "OpenAI",
        shortName = "OpenAI",
        colorHex = 0xFF10A37F,
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        suggestedModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini"),
        keyHint = "sk-...",
        description = "Model GPT standar industri untuk percakapan umum & copywriting.",
    ),
    GROQ(
        displayName = "Groq",
        shortName = "Groq",
        colorHex = 0xFFF55036,
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile",
        suggestedModels = listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "gemma2-9b-it"),
        keyHint = "gsk_...",
        description = "Respon sangat cepat dengan model open-source populer.",
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        shortName = "OpenRouter",
        colorHex = 0xFFA78BFA,
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "google/gemini-2.5-flash",
        suggestedModels = listOf(
            "google/gemini-2.5-flash",
            "openai/gpt-4o-mini",
            "meta-llama/llama-3.3-70b-instruct",
        ),
        keyHint = "sk-or-...",
        description = "Satu API key untuk puluhan model AI berbeda.",
    ),
    ANTHROPIC(
        displayName = "Anthropic Claude",
        shortName = "Claude",
        colorHex = 0xFFD97757,
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-3-5-sonnet-latest",
        suggestedModels = listOf("claude-3-5-sonnet-latest", "claude-3-5-haiku-latest"),
        keyHint = "sk-ant-...",
        description = "Kuat untuk penulisan panjang, analisis halus, dan naskah video.",
    ),
    CUSTOM(
        displayName = "Custom (OpenAI-Compatible)",
        shortName = "Custom",
        colorHex = 0xFF2EE5E0,
        defaultBaseUrl = "",
        defaultModel = "",
        suggestedModels = emptyList(),
        keyHint = "API Key provider Anda",
        description = "Hubungkan ke endpoint HTTPS lain yang kompatibel dengan format OpenAI.",
    );

    companion object {
        fun detectFromKey(rawKey: String): AiProvider? {
            val key = rawKey.trim()
            return when {
                key.startsWith("AIza") -> GEMINI
                key.startsWith("sk-or-") -> OPENROUTER
                key.startsWith("sk-ant-") -> ANTHROPIC
                key.startsWith("gsk_") -> GROQ
                key.startsWith("sk-") -> OPENAI
                else -> null
            }
        }
    }
}

data class AiSettings(
    val provider: AiProvider = AiProvider.GEMINI,
    val apiKey: String = "",
    val model: String = AiProvider.GEMINI.defaultModel,
    val customBaseUrl: String = "",
    val systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
    val temperature: Float = 0.7f,
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && effectiveModel.isNotBlank() && effectiveBaseUrl.startsWith("https://", ignoreCase = true)

    val effectiveBaseUrl: String
        get() = if (provider == AiProvider.CUSTOM) customBaseUrl.trim().trimEnd('/') else provider.defaultBaseUrl

    val effectiveModel: String
        get() = model.trim().ifEmpty { provider.defaultModel }

    companion object {
        const val DEFAULT_SYSTEM_PROMPT =
            "Kamu adalah asisten kreatif berbahasa Indonesia di dalam aplikasi HD Ekspor. Bantu pengguna membuat caption, ide konten, hook video, tips fotografi/videografi anti-pecah untuk WhatsApp, TikTok, dan Instagram, serta menjawab pertanyaan secara ramah, ringkas, dan praktis."
    }
}

object AiSettingsStore {

    private const val PREFS_NAME = "hd_ekspor_ai_prefs"
    private const val KEY_PROVIDER = "ai_provider"
    private const val KEY_API_KEY_ENC = "ai_api_key_enc"
    private const val KEY_MODEL = "ai_model"
    private const val KEY_CUSTOM_BASE_URL = "ai_custom_base_url"
    private const val KEY_SYSTEM_PROMPT = "ai_system_prompt"
    private const val KEY_TEMPERATURE = "ai_temperature"
    private const val KEYSTORE_ALIAS = "hd_ekspor_ai_key_aes"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"

    fun load(context: Context): AiSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val providerName = prefs.getString(KEY_PROVIDER, AiProvider.GEMINI.name)
        val provider = AiProvider.entries.firstOrNull { it.name == providerName } ?: AiProvider.GEMINI
        val encKey = prefs.getString(KEY_API_KEY_ENC, "").orEmpty()
        val apiKey = if (encKey.isNotBlank()) decryptSecret(encKey) else ""
        val model = prefs.getString(KEY_MODEL, provider.defaultModel).orEmpty()
        val baseUrl = prefs.getString(KEY_CUSTOM_BASE_URL, "").orEmpty()
        val sysPrompt = prefs.getString(KEY_SYSTEM_PROMPT, AiSettings.DEFAULT_SYSTEM_PROMPT)
            ?.ifBlank { AiSettings.DEFAULT_SYSTEM_PROMPT } ?: AiSettings.DEFAULT_SYSTEM_PROMPT
        val temp = prefs.getFloat(KEY_TEMPERATURE, 0.7f).coerceIn(0f, 1.2f)
        return AiSettings(
            provider = provider,
            apiKey = apiKey,
            model = model,
            customBaseUrl = baseUrl,
            systemPrompt = sysPrompt,
            temperature = temp,
        )
    }

    fun save(context: Context, settings: AiSettings) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encodedKey = if (settings.apiKey.isNotBlank()) encryptSecret(settings.apiKey.trim()) else ""
        prefs.edit()
            .putString(KEY_PROVIDER, settings.provider.name)
            .putString(KEY_API_KEY_ENC, encodedKey)
            .putString(KEY_MODEL, settings.model.trim())
            .putString(KEY_CUSTOM_BASE_URL, settings.customBaseUrl.trim())
            .putString(KEY_SYSTEM_PROMPT, settings.systemPrompt.trim())
            .putFloat(KEY_TEMPERATURE, settings.temperature.coerceIn(0f, 1.2f))
            .apply()
    }

    fun clearApiKey(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_API_KEY_ENC).apply()
    }

    private fun getOrCreateKey(): SecretKey? {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Exception) {
            null
        }
    }

    private fun encryptSecret(plain: String): String {
        val key = getOrCreateKey() ?: return "plain:" + Base64.encodeToString(plain.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "gcm:$ivB64:$ctB64"
        } catch (_: Exception) {
            "plain:" + Base64.encodeToString(plain.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
    }

    private fun decryptSecret(stored: String): String {
        return try {
            when {
                stored.startsWith("gcm:") -> {
                    val parts = stored.split(":")
                    if (parts.size != 3) return ""
                    val key = getOrCreateKey() ?: return ""
                    val iv = Base64.decode(parts[1], Base64.NO_WRAP)
                    val ct = Base64.decode(parts[2], Base64.NO_WRAP)
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
                    String(cipher.doFinal(ct), Charsets.UTF_8)
                }
                stored.startsWith("plain:") -> {
                    String(Base64.decode(stored.removePrefix("plain:"), Base64.NO_WRAP), Charsets.UTF_8)
                }
                else -> ""
            }
        } catch (_: Exception) {
            ""
        }
    }
}
