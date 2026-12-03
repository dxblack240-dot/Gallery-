package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class PhotoFilterPreset(val label: String) {
    ORIGINAL("Asli"),
    VIVID("Vivid"),
    WARM("Hangat"),
    COOL("Sejuk"),
    MONO("Monokrom"),
    CINEMATIC("Sinematik"),
    VINTAGE("Vintage")
}

enum class CropAspectRatio(val label: String, val ratio: Float?) {
    FREE("Asli", null),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    SIXTEEN_NINE("16:9", 16f / 9f)
}

data class PhotoEditParams(
    val brightness: Float = 0f,     // -0.5f .. +0.5f
    val contrast: Float = 1f,       // 0.5f .. 1.8f
    val saturation: Float = 1f,     // 0f .. 2f
    val warmth: Float = 0f,         // -0.4f .. +0.4f
    val rotationDegrees: Int = 0,   // 0, 90, 180, 270
    val flipHorizontal: Boolean = false,
    val filterPreset: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
    val cropRatio: CropAspectRatio = CropAspectRatio.FREE
)

object PhotoEditorEngine {

    fun buildCombinedColorMatrix(params: PhotoEditParams): ColorMatrix {
        val result = ColorMatrix()

        // Apply filter preset base
        when (params.filterPreset) {
            PhotoFilterPreset.ORIGINAL -> Unit
            PhotoFilterPreset.VIVID -> {
                val sat = ColorMatrix().apply { setSaturation(1.38f) }
                result.postConcat(sat)
                val con = contrastMatrix(1.12f)
                result.postConcat(con)
            }
            PhotoFilterPreset.WARM -> {
                result.postConcat(warmthMatrix(0.18f))
            }
            PhotoFilterPreset.COOL -> {
                result.postConcat(warmthMatrix(-0.18f))
            }
            PhotoFilterPreset.MONO -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                result.postConcat(gray)
                result.postConcat(contrastMatrix(1.15f))
            }
            PhotoFilterPreset.CINEMATIC -> {
                val sat = ColorMatrix().apply { setSaturation(0.85f) }
                result.postConcat(sat)
                result.postConcat(contrastMatrix(1.18f))
                result.postConcat(warmthMatrix(-0.08f))
            }
            PhotoFilterPreset.VINTAGE -> {
                val sepia = ColorMatrix().apply {
                    set(
                        floatArrayOf(
                            0.393f, 0.769f, 0.189f, 0f, 10f,
                            0.349f, 0.686f, 0.168f, 0f, 4f,
                            0.272f, 0.534f, 0.131f, 0f, -8f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                }
                result.postConcat(sepia)
            }
        }

        // User saturation
        if (params.saturation != 1f) {
            result.postConcat(ColorMatrix().apply { setSaturation(params.saturation) })
        }

        // User contrast
        if (params.contrast != 1f) {
            result.postConcat(contrastMatrix(params.contrast))
        }

        // User brightness
        if (params.brightness != 0f) {
            val shift = params.brightness * 255f
            val bright = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, shift,
                    0f, 1f, 0f, 0f, shift,
                    0f, 0f, 1f, 0f, shift,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(bright)
        }

        // User warmth
        if (params.warmth != 0f) {
            result.postConcat(warmthMatrix(params.warmth))
        }

        return result
    }

    private fun contrastMatrix(contrast: Float): ColorMatrix {
        val translate = (-0.5f * contrast + 0.5f) * 255f
        return ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    private fun warmthMatrix(warmth: Float): ColorMatrix {
        val rShift = warmth * 45f
        val bShift = -warmth * 45f
        return ColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, rShift,
                0f, 1f, 0f, 0f, 0f,
                0f, 0f, 1f, 0f, bShift,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    suspend fun renderAndSaveCopy(
        context: Context,
        sourceUri: Uri,
        params: PhotoEditParams,
        originalName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBitmap = decodeScaledBitmap(context, sourceUri, maxDim = 2560)
                ?: error("Format gambar ini tidak mendukung pengeditan piksel langsung.")

            // Step 1: Rotate & flip
            val matrix = Matrix().apply {
                if (params.rotationDegrees != 0) postRotate(params.rotationDegrees.toFloat())
                if (params.flipHorizontal) postScale(-1f, 1f)
            }
            val transformed = Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
            if (transformed !== rawBitmap) rawBitmap.recycle()

            // Step 2: Center-crop if aspect ratio selected
            val cropped = applyAspectCrop(transformed, params.cropRatio)
            if (cropped !== transformed) transformed.recycle()

            // Step 3: Draw with ColorMatrix
            val outBitmap = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(buildCombinedColorMatrix(params))
            }
            canvas.drawBitmap(cropped, 0f, 0f, paint)
            cropped.recycle()

            val dir = File(context.filesDir, "gallery_media").apply { mkdirs() }
            val baseName = originalName.substringBeforeLast('.').ifBlank { "Foto" }
            val outFile = File(dir, "${baseName}_edit_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                outBitmap.compress(Bitmap.CompressFormat.JPEG, 93, fos)
            }
            outBitmap.recycle()
            Uri.fromFile(outFile)
        }
    }

    private fun applyAspectCrop(src: Bitmap, ratioMode: CropAspectRatio): Bitmap {
        val targetRatio = ratioMode.ratio ?: return src
        val currentRatio = src.width.toFloat() / src.height.toFloat()
        if (kotlin.math.abs(currentRatio - targetRatio) < 0.01f) return src

        val cropW: Int
        val cropH: Int
        if (currentRatio > targetRatio) {
            cropH = src.height
            cropW = (cropH * targetRatio).toInt().coerceAtMost(src.width)
        } else {
            cropW = src.width
            cropH = (cropW / targetRatio).toInt().coerceAtMost(src.height)
        }
        val x = ((src.width - cropW) / 2).coerceAtLeast(0)
        val y = ((src.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(src, x, y, cropW, cropH)
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while ((bounds.outWidth / sampleSize) > maxDim || (bounds.outHeight / sampleSize) > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }
}
