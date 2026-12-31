package com.example.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

@OptIn(UnstableApi::class)
class VideoExportEngine(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var tempFile: File? = null
    private var progressRunnable: Runnable? = null

    fun startExport(
        sourceUri: Uri,
        preset: ExportPreset,
        fitMode: FitMode,
        onProgress: (Int) -> Unit,
        onSuccess: (ExportOutputResult) -> Unit,
        onError: (String) -> Unit,
    ) {
        cancel()

        val cacheDir = File(context.cacheDir, "hd_exports").apply { mkdirs() }
        val fileName = "HD_${preset.platform.shortName}_${preset.id}_${System.currentTimeMillis()}.mp4"
        val outFile = File(cacheDir, fileName)
        tempFile = outFile

        // Dimensi H.264 wajib genap agar semua hardware encoder Android kompatibel
        val safeW = evenDimension(preset.width)
        val safeH = evenDimension(preset.height)

        val layoutMode = when (fitMode) {
            FitMode.CROP -> Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
            FitMode.BLUR, FitMode.BLACK -> Presentation.LAYOUT_SCALE_TO_FIT
        }

        val presentation = Presentation.createForWidthAndHeight(
            safeW,
            safeH,
            layoutMode,
        )
        val effects = Effects(
            emptyList(),
            listOf<Effect>(presentation),
        )
        val editedItem = EditedMediaItem.Builder(MediaItem.fromUri(sourceUri))
            .setEffects(effects)
            .build()

        val videoEncoderSettings = VideoEncoderSettings.Builder()
            .setBitrate(preset.bitrateBps.coerceAtLeast(1_500_000))
            .build()

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(videoEncoderSettings)
            .setEnableFallback(true)
            .build()

        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                stopPolling()
                activeTransformer = null
                try {
                    val verified = verifyExportedVideo(outFile, safeW, safeH, preset.bitrateBps.toLong())
                    val (savedUri, byteCount) = copyTempToGallery(outFile, fileName)
                    outFile.delete()
                    tempFile = null
                    onProgress(100)
                    onSuccess(
                        ExportOutputResult(
                            outputUri = savedUri,
                            fileName = fileName,
                            width = verified.width,
                            height = verified.height,
                            exportedSizeBytes = byteCount,
                            mediaKind = MediaKind.VIDEO,
                            actualBitrateBps = verified.bitrateBps,
                            formatLabel = "MP4 H.264 + AAC • ${preset.fps} fps",
                        )
                    )
                } catch (e: Exception) {
                    outFile.delete()
                    tempFile = null
                    onError(e.localizedMessage ?: "Gagal menyimpan video ke Galeri.")
                }
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException,
            ) {
                stopPolling()
                activeTransformer = null
                outFile.delete()
                tempFile = null
                onError(exportException.localizedMessage ?: "Ekspor video gagal diproses.")
            }
        }

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(encoderFactory)
            .addListener(listener)
            .build()

        activeTransformer = transformer
        try {
            transformer.start(editedItem, outFile.absolutePath)
            startPolling(transformer, onProgress)
        } catch (e: Exception) {
            stopPolling()
            activeTransformer = null
            outFile.delete()
            tempFile = null
            onError(e.localizedMessage ?: "Tidak dapat memulai proses ekspor video.")
        }
    }

    private data class VerifiedVideoMeta(
        val width: Int,
        val height: Int,
        val bitrateBps: Long,
    )

    private fun verifyExportedVideo(
        file: File,
        fallbackW: Int,
        fallbackH: Int,
        fallbackBitrate: Long,
    ): VerifiedVideoMeta {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: fallbackW
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: fallbackH
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val w = if (rot == 90 || rot == 270) rawH else rawW
            val h = if (rot == 90 || rot == 270) rawW else rawH
            val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: fallbackBitrate
            VerifiedVideoMeta(width = w, height = h, bitrateBps = bitrate)
        } catch (_: Exception) {
            VerifiedVideoMeta(width = fallbackW, height = fallbackH, bitrateBps = fallbackBitrate)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun startPolling(transformer: Transformer, onProgress: (Int) -> Unit) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val active = activeTransformer ?: return
                val state = active.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(holder.progress.coerceIn(0, 99))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED && active === transformer) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.post(runnable)
    }

    private fun stopPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    fun cancel() {
        stopPolling()
        try {
            activeTransformer?.cancel()
        } catch (_: Exception) {
        }
        activeTransformer = null
        tempFile?.delete()
        tempFile = null
    }

    private fun copyTempToGallery(srcFile: File, fileName: String): Pair<Uri, Long> {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/HD Ekspor")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Gagal membuat file video di Galeri.")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(srcFile).use { input ->
                        input.copyTo(out)
                    }
                    out.flush()
                } ?: throw IllegalStateException("Gagal menyalin hasil video.")
                val finalize = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                resolver.update(uri, finalize, null, null)
                return uri to srcFile.length()
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "HD Ekspor",
            ).apply { mkdirs() }
            val dest = File(dir, fileName)
            FileInputStream(srcFile).use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf("video/mp4"), null)
            return Uri.fromFile(dest) to dest.length()
        }
    }

    companion object {
        internal fun evenDimension(value: Int): Int {
            val coerced = value.coerceAtLeast(2)
            return if (coerced % 2 == 0) coerced else coerced - 1
        }
    }
}
