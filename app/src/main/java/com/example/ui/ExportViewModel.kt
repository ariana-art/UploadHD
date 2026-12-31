package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ExportDatabase
import com.example.data.ExportOutputResult
import com.example.data.ExportPreset
import com.example.data.ExportPresets
import com.example.data.ExportRecordEntity
import com.example.data.ExportRepository
import com.example.data.FitMode
import com.example.data.ImageExportEngine
import com.example.data.ImageOutputFormat
import com.example.data.MediaKind
import com.example.data.MediaMetadataReader
import com.example.data.SocialPlatform
import com.example.data.SourceMediaInfo
import com.example.data.VideoExportEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    STUDIO,
    GUIDE,
    HISTORY,
    PLAYGROUND,
}

sealed interface ExportState {
    data object Idle : ExportState
    data class Exporting(val progress: Int, val label: String) : ExportState
    data class Completed(
        val result: ExportOutputResult,
        val source: SourceMediaInfo,
        val preset: ExportPreset,
    ) : ExportState
    data class Error(val message: String) : ExportState
}

class ExportViewModel(
    private val appContext: Context,
    private val repository: ExportRepository,
    private val videoExportEngine: VideoExportEngine,
) : ViewModel() {

    private val _activeTab = MutableStateFlow(AppTab.STUDIO)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _selectedPlatform = MutableStateFlow(SocialPlatform.WHATSAPP)
    val selectedPlatform: StateFlow<SocialPlatform> = _selectedPlatform.asStateFlow()

    private val _selectedMediaKind = MutableStateFlow(MediaKind.IMAGE)
    val selectedMediaKind: StateFlow<MediaKind> = _selectedMediaKind.asStateFlow()

    private val _selectedPreset = MutableStateFlow(
        ExportPresets.forPlatformAndKind(SocialPlatform.WHATSAPP, MediaKind.IMAGE).first()
    )
    val selectedPreset: StateFlow<ExportPreset> = _selectedPreset.asStateFlow()

    private val _sourceMedia = MutableStateFlow<SourceMediaInfo?>(null)
    val sourceMedia: StateFlow<SourceMediaInfo?> = _sourceMedia.asStateFlow()

    private val _isInspecting = MutableStateFlow(false)
    val isInspecting: StateFlow<Boolean> = _isInspecting.asStateFlow()

    private val _fitMode = MutableStateFlow(FitMode.CROP)
    val fitMode: StateFlow<FitMode> = _fitMode.asStateFlow()

    private val _imageFormat = MutableStateFlow(ImageOutputFormat.JPEG)
    val imageFormat: StateFlow<ImageOutputFormat> = _imageFormat.asStateFlow()

    private val _jpegQuality = MutableStateFlow(95)
    val jpegQuality: StateFlow<Int> = _jpegQuality.asStateFlow()

    private val _subtleSharpen = MutableStateFlow(true)
    val subtleSharpen: StateFlow<Boolean> = _subtleSharpen.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val historyRecords: StateFlow<List<ExportRecordEntity>> = repository
        .observeRecords()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun selectPlatform(platform: SocialPlatform) {
        _selectedPlatform.value = platform
        val kind = _sourceMedia.value?.kind ?: _selectedMediaKind.value
        val candidates = ExportPresets.forPlatformAndKind(platform, kind)
        val nextPreset = candidates.firstOrNull() ?: return
        _selectedPreset.value = nextPreset
        if (nextPreset.mediaKind == MediaKind.IMAGE) {
            _jpegQuality.value = nextPreset.defaultQuality
        }
        if (_exportState.value is ExportState.Completed || _exportState.value is ExportState.Error) {
            _exportState.value = ExportState.Idle
        }
    }

    fun selectPreset(preset: ExportPreset) {
        _selectedPlatform.value = preset.platform
        _selectedMediaKind.value = preset.mediaKind
        _selectedPreset.value = preset
        if (preset.mediaKind == MediaKind.IMAGE) {
            _jpegQuality.value = preset.defaultQuality
        } else if (_fitMode.value == FitMode.BLUR) {
            _fitMode.value = FitMode.CROP
        }
        if (_exportState.value is ExportState.Completed || _exportState.value is ExportState.Error) {
            _exportState.value = ExportState.Idle
        }
    }

    fun selectPresetFromGuide(preset: ExportPreset) {
        val currentMedia = _sourceMedia.value
        selectPreset(preset)
        if (currentMedia != null && currentMedia.kind != preset.mediaKind) {
            _sourceMedia.value = null
            _messages.tryEmit("Preset ${preset.name} dipilih. Silakan pilih ${preset.mediaKind.label.lowercase()}.")
        } else {
            _messages.tryEmit("Preset ${preset.platform.displayName} • ${preset.name} aktif.")
        }
        _activeTab.value = AppTab.STUDIO
    }

    fun onMediaPicked(uri: Uri, kind: MediaKind) {
        if (_exportState.value is ExportState.Exporting) return
        _selectedMediaKind.value = kind
        _exportState.value = ExportState.Idle

        val matchingPreset = ExportPresets.forPlatformAndKind(_selectedPlatform.value, kind).firstOrNull()
        if (matchingPreset != null && _selectedPreset.value.mediaKind != kind) {
            _selectedPreset.value = matchingPreset
            if (kind == MediaKind.IMAGE) {
                _jpegQuality.value = matchingPreset.defaultQuality
            }
        }
        if (kind == MediaKind.VIDEO && _fitMode.value == FitMode.BLUR) {
            _fitMode.value = FitMode.CROP
        }

        _isInspecting.value = true
        viewModelScope.launch {
            val info = MediaMetadataReader.inspect(appContext, uri, kind)
            _sourceMedia.value = info
            _isInspecting.value = false
        }
    }

    fun clearSourceMedia() {
        if (_exportState.value is ExportState.Exporting) return
        _sourceMedia.value = null
        _exportState.value = ExportState.Idle
    }

    fun setFitMode(mode: FitMode) {
        val kind = _sourceMedia.value?.kind ?: _selectedPreset.value.mediaKind
        _fitMode.value = if (kind == MediaKind.VIDEO && mode == FitMode.BLUR) FitMode.BLACK else mode
    }

    fun setImageFormat(format: ImageOutputFormat) {
        _imageFormat.value = format
    }

    fun setJpegQuality(quality: Int) {
        _jpegQuality.value = quality.coerceIn(75, 100)
    }

    fun setSubtleSharpen(enabled: Boolean) {
        _subtleSharpen.value = enabled
    }

    fun dismissExportResult() {
        _exportState.value = ExportState.Idle
    }

    fun startExport() {
        val source = _sourceMedia.value
        if (source == null) {
            _messages.tryEmit("Pilih foto atau video terlebih dahulu.")
            return
        }
        if (_exportState.value is ExportState.Exporting) return

        val preset = _selectedPreset.value
        if (source.kind != preset.mediaKind) {
            _messages.tryEmit("Jenis file tidak cocok dengan preset ${preset.mediaKind.label}.")
            return
        }

        if (source.kind == MediaKind.IMAGE) {
            exportImage(source, preset)
        } else {
            exportVideo(source, preset)
        }
    }

    private fun exportImage(source: SourceMediaInfo, preset: ExportPreset) {
        val fitMode = _fitMode.value
        val format = _imageFormat.value
        val quality = _jpegQuality.value
        val sharpen = _subtleSharpen.value

        _exportState.value = ExportState.Exporting(
            progress = 20,
            label = "Menyesuaikan resolusi ${preset.resolutionLabel}...",
        )

        viewModelScope.launch {
            _exportState.value = ExportState.Exporting(
                progress = 55,
                label = if (sharpen) "Menajamkan & mengoptimalkan gambar..." else "Mengoptimalkan kualitas gambar...",
            )
            val result = ImageExportEngine.exportImage(
                context = appContext,
                sourceUri = source.uri,
                preset = preset,
                fitMode = fitMode,
                outputFormat = format,
                quality = quality,
                subtleSharpen = sharpen,
            )
            result.fold(
                onSuccess = { output ->
                    repository.saveRecord(preset = preset, source = source, output = output)
                    _exportState.value = ExportState.Completed(
                        result = output,
                        source = source,
                        preset = preset,
                    )
                    _messages.tryEmit("Foto HD berhasil disimpan ke Galeri!")
                },
                onFailure = { error ->
                    _exportState.value = ExportState.Error(
                        error.localizedMessage ?: "Gagal mengekspor foto. Coba pilih file lain."
                    )
                },
            )
        }
    }

    private fun exportVideo(source: SourceMediaInfo, preset: ExportPreset) {
        val effectiveFitMode = if (_fitMode.value == FitMode.BLUR) FitMode.BLACK else _fitMode.value
        _exportState.value = ExportState.Exporting(
            progress = 0,
            label = "Menyiapkan encoder H.264 ${preset.resolutionLabel}...",
        )

        videoExportEngine.startExport(
            sourceUri = source.uri,
            preset = preset,
            fitMode = effectiveFitMode,
            onProgress = { progress ->
                if (_exportState.value is ExportState.Exporting) {
                    _exportState.value = ExportState.Exporting(
                        progress = progress,
                        label = "Memproses video HD (${preset.bitrateLabel})...",
                    )
                }
            },
            onSuccess = { output ->
                viewModelScope.launch {
                    repository.saveRecord(preset = preset, source = source, output = output)
                    _exportState.value = ExportState.Completed(
                        result = output,
                        source = source,
                        preset = preset,
                    )
                    _messages.tryEmit("Video HD berhasil disimpan ke Galeri!")
                }
            },
            onError = { errorMsg ->
                _exportState.value = ExportState.Error(errorMsg)
            },
        )
    }

    fun cancelExport() {
        videoExportEngine.cancel()
        if (_exportState.value is ExportState.Exporting) {
            _exportState.value = ExportState.Idle
            _messages.tryEmit("Proses ekspor dibatalkan.")
        }
    }

    fun deleteRecord(id: String) {
        viewModelScope.launch {
            repository.deleteRecord(id)
            _messages.tryEmit("Catatan riwayat dihapus.")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _messages.tryEmit("Semua riwayat ekspor dibersihkan.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        videoExportEngine.cancel()
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val appCtx = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val dao = ExportDatabase.getInstance(appCtx).exportDao()
                    val repo = ExportRepository(dao)
                    val videoEngine = VideoExportEngine(appCtx)
                    return ExportViewModel(appCtx, repo, videoEngine) as T
                }
            }
        }
    }
}
