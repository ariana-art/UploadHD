package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AiChatMessage
import com.example.data.AiPlaygroundClient
import com.example.data.AiProvider
import com.example.data.AiSettings
import com.example.data.AiSettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface ConnectionTestState {
    data object Idle : ConnectionTestState
    data object Testing : ConnectionTestState
    data class Success(val reply: String) : ConnectionTestState
    data class Failure(val error: String) : ConnectionTestState
}

class AiPlaygroundViewModel(
    private val appContext: Context,
) : ViewModel() {

    private val _settings = MutableStateFlow(AiSettingsStore.load(appContext))
    val settings: StateFlow<AiSettings> = _settings.asStateFlow()

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _testState = MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
    val testState: StateFlow<ConnectionTestState> = _testState.asStateFlow()

    fun saveSettings(updated: AiSettings) {
        _settings.value = updated
        AiSettingsStore.save(appContext, updated)
        _testState.value = ConnectionTestState.Idle
        _errorMessage.value = null
    }

    fun clearApiKey() {
        AiSettingsStore.clearApiKey(appContext)
        _settings.value = _settings.value.copy(apiKey = "")
        _testState.value = ConnectionTestState.Idle
    }

    fun testConnection(candidateSettings: AiSettings) {
        if (_testState.value is ConnectionTestState.Testing) return
        _testState.value = ConnectionTestState.Testing
        viewModelScope.launch {
            val res = AiPlaygroundClient.testConnection(candidateSettings)
            res.fold(
                onSuccess = { reply ->
                    _testState.value = ConnectionTestState.Success(reply)
                },
                onFailure = { err ->
                    _testState.value = ConnectionTestState.Failure(
                        err.localizedMessage ?: "Gagal terhubung ke ${candidateSettings.provider.displayName}."
                    )
                },
            )
        }
    }

    fun resetTestState() {
        _testState.value = ConnectionTestState.Idle
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isSending.value) return
        val currentSettings = _settings.value
        if (!currentSettings.isConfigured) {
            _errorMessage.value = "Atur API key & provider terlebih dahulu di tombol Pengaturan AI."
            return
        }

        _errorMessage.value = null
        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt,
        )
        val previousHistory = _messages.value
        _messages.value = previousHistory + userMsg
        _isSending.value = true

        viewModelScope.launch {
            val result = AiPlaygroundClient.sendChat(
                settings = currentSettings,
                history = previousHistory,
                userPrompt = prompt,
            )
            result.fold(
                onSuccess = { reply ->
                    val aiMsg = AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = reply,
                        providerName = currentSettings.provider.shortName,
                        modelName = currentSettings.effectiveModel,
                    )
                    _messages.value = _messages.value + aiMsg
                },
                onFailure = { err ->
                    _errorMessage.value = err.localizedMessage ?: "Terjadi kesalahan saat menghubungi AI."
                },
            )
            _isSending.value = false
        }
    }

    fun clearChat() {
        _messages.value = emptyList()
        _errorMessage.value = null
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    fun detectProviderForKey(key: String): AiProvider? = AiProvider.detectFromKey(key)

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val appCtx = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AiPlaygroundViewModel(appCtx) as T
                }
            }
        }
    }
}
