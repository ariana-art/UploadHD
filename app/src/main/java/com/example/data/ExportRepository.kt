package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ExportRepository(private val dao: ExportDao) {

    fun observeRecords(): Flow<List<ExportRecordEntity>> = dao.observeAll()

    suspend fun saveRecord(
        preset: ExportPreset,
        source: SourceMediaInfo,
        output: ExportOutputResult,
    ) {
        dao.insert(
            ExportRecordEntity(
                id = UUID.randomUUID().toString(),
                platformName = preset.platform.name,
                presetId = preset.id,
                presetLabel = preset.name,
                mediaKind = preset.mediaKind.name,
                sourceResolution = source.resolutionLabel,
                targetResolution = "${output.width}×${output.height}",
                originalSizeBytes = source.sizeBytes,
                exportedSizeBytes = output.exportedSizeBytes,
                outputUri = output.outputUri.toString(),
                fileName = output.fileName,
                createdAtMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteRecord(id: String) = dao.deleteById(id)

    suspend fun clearHistory() = dao.clearAll()
}

object MediaShareHelpers {
    private val dateFmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))

    fun formatDateTime(millis: Long): String = dateFmt.format(Date(millis))

    fun shareMedia(context: Context, uri: Uri, kind: MediaKind) {
        val mime = if (kind == MediaKind.VIDEO) "video/mp4" else "image/*"
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan hasil ekspor HD"))
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak dapat membuka menu berbagi.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openInGallery(context: Context, uri: Uri, kind: MediaKind) {
        val mime = if (kind == MediaKind.VIDEO) "video/mp4" else "image/*"
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak ada aplikasi galeri untuk membuka file ini.", Toast.LENGTH_SHORT).show()
        }
    }
}
