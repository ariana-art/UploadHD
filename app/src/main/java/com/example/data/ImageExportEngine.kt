package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ExportOutputResult(
    val outputUri: Uri,
    val fileName: String,
    val width: Int,
    val height: Int,
    val exportedSizeBytes: Long,
    val mediaKind: MediaKind,
    val actualBitrateBps: Long = 0L,
    val formatLabel: String = "",
    val isSharpened: Boolean = false,
)

object ImageExportEngine {

    suspend fun exportImage(
        context: Context,
        sourceUri: Uri,
        preset: ExportPreset,
        fitMode: FitMode,
        outputFormat: ImageOutputFormat,
        quality: Int,
        subtleSharpen: Boolean,
    ): Result<ExportOutputResult> = withContext(Dispatchers.IO) {
        try {
            val rawBitmap = decodeOrientedBitmap(context, sourceUri, maxDimension = 4096)
                ?: return@withContext Result.failure(IllegalStateException("Gagal membaca gambar sumber."))

            val (targetW, targetH) = computeTargetDimensions(rawBitmap.width, rawBitmap.height, preset)

            val outputBitmap = if (preset.keepAspectWithinMax) {
                progressiveScaleBitmap(rawBitmap, targetW, targetH)
            } else {
                renderFramedBitmap(rawBitmap, targetW, targetH, fitMode)
            }

            if (outputBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }

            val finalBitmap = if (subtleSharpen) {
                applyAntiBlurSharpen(outputBitmap).also {
                    if (it !== outputBitmap) outputBitmap.recycle()
                }
            } else {
                outputBitmap
            }

            val safeQuality = quality.coerceIn(75, 100)
            val fileName = "HD_${preset.platform.shortName}_${preset.id}_${System.currentTimeMillis()}.${outputFormat.extension}"
            val compressFormat = when (outputFormat) {
                ImageOutputFormat.JPEG -> Bitmap.CompressFormat.JPEG
                ImageOutputFormat.PNG -> Bitmap.CompressFormat.PNG
            }

            val (savedUri, byteCount) = saveToGallery(
                context = context,
                bitmap = finalBitmap,
                fileName = fileName,
                mimeType = outputFormat.mimeType,
                format = compressFormat,
                quality = safeQuality,
            )

            val w = finalBitmap.width
            val h = finalBitmap.height
            finalBitmap.recycle()

            val fmtLabel = if (outputFormat == ImageOutputFormat.PNG) {
                "PNG Lossless"
            } else {
                "JPEG $safeQuality%"
            }

            Result.success(
                ExportOutputResult(
                    outputUri = savedUri,
                    fileName = fileName,
                    width = w,
                    height = h,
                    exportedSizeBytes = byteCount,
                    mediaKind = MediaKind.IMAGE,
                    formatLabel = fmtLabel,
                    isSharpened = subtleSharpen,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun computeTargetDimensions(srcW: Int, srcH: Int, preset: ExportPreset): Pair<Int, Int> {
        if (!preset.keepAspectWithinMax) {
            return preset.width to preset.height
        }
        val maxEdge = max(preset.width, preset.height).toFloat()
        val longest = max(srcW, srcH).toFloat()
        if (longest <= maxEdge) {
            return srcW.coerceAtLeast(1) to srcH.coerceAtLeast(1)
        }
        val scale = maxEdge / longest
        return (srcW * scale).roundToInt().coerceAtLeast(1) to (srcH * scale).roundToInt().coerceAtLeast(1)
    }

    private fun decodeOrientedBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        var sample = 1
        while (boundsOpts.outWidth / sample > maxDimension * 2 ||
            boundsOpts.outHeight / sample > maxDimension * 2
        ) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }

        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap) bitmap.recycle()
        return transformed
    }

    /**
     * Progressive half-step bilinear downscaling (mipmap-style pyramid) so shrinking
     * large camera photos preserves fine detail and prevents aliasing/moiré.
     */
    private fun progressiveScaleBitmap(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        var current = src
        var curW = current.width
        var curH = current.height

        while (curW > targetW * 1.6f && curH > targetH * 1.6f) {
            val nextW = (curW / 2).coerceAtLeast(targetW)
            val nextH = (curH / 2).coerceAtLeast(targetH)
            if (nextW == curW && nextH == curH) break
            val step = Bitmap.createScaledBitmap(current, nextW, nextH, true)
            if (current !== src && current !== step) {
                current.recycle()
            }
            current = step
            curW = current.width
            curH = current.height
        }

        if (curW == targetW && curH == targetH) {
            return current
        }

        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(current, null, RectF(0f, 0f, targetW.toFloat(), targetH.toFloat()), paint)
        if (current !== src) {
            current.recycle()
        }
        return out
    }

    private fun renderFramedBitmap(
        src: Bitmap,
        targetW: Int,
        targetH: Int,
        fitMode: FitMode,
    ): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

        when (fitMode) {
            FitMode.CROP -> {
                val scale = max(targetW.toFloat() / src.width, targetH.toFloat() / src.height)
                val cropW = (targetW / scale).roundToInt().coerceIn(1, src.width)
                val cropH = (targetH / scale).roundToInt().coerceIn(1, src.height)
                val cropX = ((src.width - cropW) / 2).coerceAtLeast(0)
                val cropY = ((src.height - cropH) / 2).coerceAtLeast(0)
                val cropped = Bitmap.createBitmap(src, cropX, cropY, cropW, cropH)
                val scaled = progressiveScaleBitmap(cropped, targetW, targetH)
                if (cropped !== src && cropped !== scaled) cropped.recycle()
                canvas.drawBitmap(scaled, 0f, 0f, paint)
                if (scaled !== src) scaled.recycle()
            }
            FitMode.BLUR -> {
                val bgScale = max(targetW.toFloat() / src.width, targetH.toFloat() / src.height)
                val bgW = (src.width * bgScale).roundToInt().coerceAtLeast(1)
                val bgH = (src.height * bgScale).roundToInt().coerceAtLeast(1)
                val tinyW = (targetW / 24).coerceAtLeast(24)
                val tinyH = (targetH / 24).coerceAtLeast(24)
                val tiny = Bitmap.createScaledBitmap(src, tinyW, tinyH, true)
                val blurred = fastBoxBlur(tiny, radius = 4)
                val bgLeft = (targetW - bgW) / 2f
                val bgTop = (targetH - bgH) / 2f
                canvas.drawBitmap(blurred, null, RectF(bgLeft, bgTop, bgLeft + bgW, bgTop + bgH), paint)
                if (blurred !== tiny) blurred.recycle()
                tiny.recycle()
                canvas.drawColor(Color.argb(72, 11, 14, 20))
                drawSharpFitCenter(canvas, src, targetW, targetH, paint)
            }
            FitMode.BLACK -> {
                canvas.drawColor(Color.rgb(11, 14, 20))
                drawSharpFitCenter(canvas, src, targetW, targetH, paint)
            }
        }
        return out
    }

    private fun drawSharpFitCenter(
        canvas: Canvas,
        src: Bitmap,
        targetW: Int,
        targetH: Int,
        paint: Paint,
    ) {
        val scale = min(targetW.toFloat() / src.width, targetH.toFloat() / src.height)
        val drawW = (src.width * scale).roundToInt().coerceAtLeast(1)
        val drawH = (src.height * scale).roundToInt().coerceAtLeast(1)
        val sharpScaled = progressiveScaleBitmap(src, drawW, drawH)
        val left = (targetW - drawW) / 2f
        val top = (targetH - drawH) / 2f
        canvas.drawBitmap(sharpScaled, left, top, paint)
        if (sharpScaled !== src) sharpScaled.recycle()
    }

    private fun fastBoxBlur(source: Bitmap, radius: Int): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val temp = IntArray(w * h)

        repeat(2) {
            for (y in 0 until h) {
                for (x in 0 until w) {
                    var r = 0
                    var g = 0
                    var b = 0
                    var count = 0
                    for (dx in -radius..radius) {
                        val nx = (x + dx).coerceIn(0, w - 1)
                        val c = pixels[y * w + nx]
                        r += Color.red(c)
                        g += Color.green(c)
                        b += Color.blue(c)
                        count++
                    }
                    temp[y * w + x] = Color.rgb(r / count, g / count, b / count)
                }
            }
            for (y in 0 until h) {
                for (x in 0 until w) {
                    var r = 0
                    var g = 0
                    var b = 0
                    var count = 0
                    for (dy in -radius..radius) {
                        val ny = (y + dy).coerceIn(0, h - 1)
                        val c = temp[ny * w + x]
                        r += Color.red(c)
                        g += Color.green(c)
                        b += Color.blue(c)
                        count++
                    }
                    pixels[y * w + x] = Color.rgb(r / count, g / count, b / count)
                }
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Penajaman anti-buram terkalibrasi (center = 1.8, cardinal = -0.2, sum = 1.0)
     * agar detail tepi tetap jernih setelah re-kompresi WA/TikTok/IG tanpa halo berlebihan.
     */
    private fun applyAntiBlurSharpen(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 3 || h < 3) return src

        val srcPixels = IntArray(w * h)
        src.getPixels(srcPixels, 0, w, 0, 0, w, h)
        val outPixels = srcPixels.copyOf()

        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val c = srcPixels[row + x]
                val u = srcPixels[row - w + x]
                val d = srcPixels[row + w + x]
                val l = srcPixels[row + x - 1]
                val r = srcPixels[row + x + 1]

                val red = (Color.red(c) * 1.8f - (Color.red(u) + Color.red(d) + Color.red(l) + Color.red(r)) * 0.2f)
                    .roundToInt().coerceIn(0, 255)
                val grn = (Color.green(c) * 1.8f - (Color.green(u) + Color.green(d) + Color.green(l) + Color.green(r)) * 0.2f)
                    .roundToInt().coerceIn(0, 255)
                val blu = (Color.blue(c) * 1.8f - (Color.blue(u) + Color.blue(d) + Color.blue(l) + Color.blue(r)) * 0.2f)
                    .roundToInt().coerceIn(0, 255)

                outPixels[row + x] = Color.rgb(red, grn, blu)
            }
        }
        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        mimeType: String,
        format: Bitmap.CompressFormat,
        quality: Int,
    ): Pair<Uri, Long> {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/HD Ekspor")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Gagal membuat file di Galeri.")
            var size = 0L
            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(format, quality, stream)
                    stream.flush()
                } ?: throw IllegalStateException("Gagal menulis file gambar.")
                val finalize = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                resolver.update(uri, finalize, null, null)
                resolver.openFileDescriptor(uri, "r")?.use { pfd -> size = pfd.statSize }
                return uri to size.coerceAtLeast(0L)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "HD Ekspor",
            ).apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { stream ->
                bitmap.compress(format, quality, stream)
                stream.flush()
            }
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mimeType), null)
            return Uri.fromFile(file) to file.length()
        }
    }
}
