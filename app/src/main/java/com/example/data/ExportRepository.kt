package com.example.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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

    private fun packagesForPlatform(platform: SocialPlatform): List<String> = when (platform) {
        SocialPlatform.WHATSAPP -> listOf("com.whatsapp", "com.whatsapp.w4b")
        SocialPlatform.TIKTOK -> listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
        SocialPlatform.INSTAGRAM -> listOf("com.instagram.android")
    }

    private fun findInstalledPackage(context: Context, candidates: List<String>): String? {
        val pm = context.packageManager
        return candidates.firstOrNull { pkg ->
            try {
                pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * Membuka langsung WhatsApp / TikTok / Instagram dengan file HD hasil ekspor
     * yang sudah terlampir (ClipData + FLAG_GRANT_READ_URI_PERMISSION).
     * Jika aplikasi tujuan tidak terpasang, otomatis membuka menu berbagi sistem.
     */
    fun uploadToPlatform(
        context: Context,
        uri: Uri,
        kind: MediaKind,
        platform: SocialPlatform,
        presetId: String = "",
    ) {
        val mime = if (kind == MediaKind.VIDEO) "video/mp4" else "image/*"
        val targetPackage = findInstalledPackage(context, packagesForPlatform(platform))

        if (targetPackage == null) {
            Toast.makeText(
                context,
                "${platform.displayName} tidak ditemukan, membuka menu berbagi.",
                Toast.LENGTH_SHORT,
            ).show()
            shareMedia(context, uri, kind)
            return
        }

        // Khusus Instagram Story / Reels, coba langsung ke layar Story terlebih dulu
        if (platform == SocialPlatform.INSTAGRAM &&
            (presetId == "ig_img_story" || presetId == "ig_vid_reels")
        ) {
            try {
                val storyIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
                    setDataAndType(uri, mime)
                    setPackage(targetPackage)
                    clipData = ClipData.newRawUri("HD Ekspor", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(storyIntent)
                return
            } catch (_: Exception) {
                // Fallback ke Intent.ACTION_SEND Instagram
            }
        }

        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                setPackage(targetPackage)
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("HD Ekspor", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(sendIntent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Membuka pilihan berbagi untuk ${platform.displayName}.",
                Toast.LENGTH_SHORT,
            ).show()
            shareMedia(context, uri, kind)
        }
    }

    fun shareMedia(context: Context, uri: Uri, kind: MediaKind) {
        val mime = if (kind == MediaKind.VIDEO) "video/mp4" else "image/*"
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("HD Ekspor", uri)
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
