package com.example.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SourceMediaInfo(
    val uri: Uri,
    val kind: MediaKind,
    val displayName: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val durationMs: Long = 0L,
    val bitrateBps: Long = 0L,
) {
    val resolutionLabel: String
        get() = if (width > 0 && height > 0) "${width}×${height}" else "Tidak diketahui"
}

object MediaMetadataReader {

    suspend fun inspect(context: Context, uri: Uri, kind: MediaKind): SourceMediaInfo =
        withContext(Dispatchers.IO) {
            val (name, size) = queryDisplayNameAndSize(context, uri)
            if (kind == MediaKind.IMAGE) {
                var w = 0
                var h = 0
                try {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                    w = opts.outWidth
                    h = opts.outHeight
                } catch (_: Exception) {
                }

                // Sesuaikan orientasi EXIF agar dimensi tampil akurat
                try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val exif = ExifInterface(stream)
                        val orientation = exif.getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL,
                        )
                        if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                            orientation == ExifInterface.ORIENTATION_ROTATE_270
                        ) {
                            val tmp = w
                            w = h
                            h = tmp
                        }
                    }
                } catch (_: Exception) {
                }

                SourceMediaInfo(
                    uri = uri,
                    kind = kind,
                    displayName = name,
                    width = w,
                    height = h,
                    sizeBytes = size,
                )
            } else {
                val retriever = MediaMetadataRetriever()
                var w = 0
                var h = 0
                var dur = 0L
                var bitrate = 0L
                try {
                    retriever.setDataSource(context, uri)
                    val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                    if (rot == 90 || rot == 270) {
                        w = rawH
                        h = rawW
                    } else {
                        w = rawW
                        h = rawH
                    }
                    dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
                } catch (_: Exception) {
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Exception) {
                    }
                }
                SourceMediaInfo(
                    uri = uri,
                    kind = kind,
                    displayName = name,
                    width = w,
                    height = h,
                    sizeBytes = size,
                    durationMs = dur,
                    bitrateBps = bitrate,
                )
            }
        }

    private fun queryDisplayNameAndSize(context: Context, uri: Uri): Pair<String, Long> {
        var name = "media"
        var size = 0L
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        } catch (_: Exception) {
        }
        return name to size
    }
}
