package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.Segmenter
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

data class SubjectMaskResult(
    val mask: FloatArray,
    val width: Int,
    val height: Int,
    val sourceLabel: String
)

object SubjectMaskExtractor {

    suspend fun extractMask(
        sourceBitmap: Bitmap,
        context: Context? = null
    ): SubjectMaskResult = withContext(Dispatchers.Default) {
        if (context != null) {
            MlKitStorageCompat.prepare(context)
        }
        if (sourceBitmap.isRecycled || sourceBitmap.width <= 0 || sourceBitmap.height <= 0) {
            return@withContext SubjectMaskResult(
                mask = FloatArray(0),
                width = 0,
                height = 0,
                sourceLabel = "Fokus Subjek"
            )
        }
        val workBitmap = ensureOwnedArgb8888(sourceBitmap)
            ?: return@withContext SubjectMaskResult(
                mask = FloatArray(0),
                width = 0,
                height = 0,
                sourceLabel = "Fokus Subjek"
            )
        val w = workBitmap.width
        val h = workBitmap.height

        try {
            // 1. Try ML Kit Subject Segmentation (handles people, pets, objects, food, vehicles)
            val subjectMask = trySubjectSegmentation(workBitmap)
            if (subjectMask != null && hasUsableForeground(subjectMask)) {
                return@withContext SubjectMaskResult(
                    mask = subjectMask,
                    width = w,
                    height = h,
                    sourceLabel = "ML Kit Subjek"
                )
            }

            // 2. Fallback to bundled offline ML Kit Selfie Segmentation (always available offline in APK)
            val selfieMask = trySelfieSegmentation(workBitmap)
            if (selfieMask != null && hasUsableForeground(selfieMask)) {
                return@withContext SubjectMaskResult(
                    mask = selfieMask,
                    width = w,
                    height = h,
                    sourceLabel = "ML Kit Potret"
                )
            }

            // 3. Fallback saliency + border-contrast mask when no recognizable person/Play module is present
            val fallbackMask = buildSaliencyFallbackMask(workBitmap)
            return@withContext SubjectMaskResult(
                mask = fallbackMask,
                width = w,
                height = h,
                sourceLabel = "Fokus Subjek"
            )
        } finally {
            if (workBitmap !== sourceBitmap) {
                workBitmap.recycle()
            }
        }
    }

    private suspend fun trySubjectSegmentation(bitmap: Bitmap): FloatArray? {
        var segmenter: SubjectSegmenter? = null
        return try {
            val options = SubjectSegmenterOptions.Builder()
                .enableForegroundConfidenceMask()
                .build()
            segmenter = SubjectSegmentation.getClient(options)
            val result = segmenter.process(InputImage.fromBitmap(bitmap, 0)).awaitTask()
            val floatBuffer = result.foregroundConfidenceMask ?: return null
            floatBuffer.rewind()
            val expected = bitmap.width * bitmap.height
            if (floatBuffer.remaining() < expected) return null
            FloatArray(expected).also { floatBuffer.get(it) }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { segmenter?.close() }
        }
    }

    private suspend fun trySelfieSegmentation(bitmap: Bitmap): FloatArray? {
        var segmenter: Segmenter? = null
        return try {
            val options = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .build()
            segmenter = Segmentation.getClient(options)
            val segMask = segmenter.process(InputImage.fromBitmap(bitmap, 0)).awaitTask()
            val byteBuffer = segMask.buffer
            byteBuffer.rewind()
            byteBuffer.order(ByteOrder.nativeOrder())
            val floatBuffer = byteBuffer.asFloatBuffer()
            val mw = segMask.width
            val mh = segMask.height
            val rawCount = mw * mh
            if (floatBuffer.remaining() < rawCount) return null
            val raw = FloatArray(rawCount)
            floatBuffer.get(raw)
            if (mw == bitmap.width && mh == bitmap.height) {
                raw
            } else {
                resizeMask(raw, mw, mh, bitmap.width, bitmap.height)
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { segmenter?.close() }
        }
    }

    private fun hasUsableForeground(mask: FloatArray): Boolean {
        if (mask.isEmpty()) return false
        var fgCount = 0
        for (value in mask) {
            if (value >= 0.4f) fgCount++
        }
        val ratio = fgCount.toFloat() / mask.size.toFloat()
        return ratio in 0.015f..0.985f
    }

    private fun buildSaliencyFallbackMask(bitmap: Bitmap): FloatArray {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        // Estimate average border background color from outer edges
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var borderCount = 0L
        val borderMarginX = (w * 0.06f).toInt().coerceAtLeast(1)
        val borderMarginY = (h * 0.06f).toInt().coerceAtLeast(1)

        for (y in 0 until h) {
            for (x in 0 until w) {
                if (x < borderMarginX || x >= w - borderMarginX || y < borderMarginY || y >= h - borderMarginY) {
                    val c = pixels[y * w + x]
                    sumR += Color.red(c)
                    sumG += Color.green(c)
                    sumB += Color.blue(c)
                    borderCount++
                }
            }
        }

        val bgR = (sumR / borderCount.coerceAtLeast(1L)).toFloat()
        val bgG = (sumG / borderCount.coerceAtLeast(1L)).toFloat()
        val bgB = (sumB / borderCount.coerceAtLeast(1L)).toFloat()

        val cx = w * 0.5f
        val cy = h * 0.48f
        val rx = (w * 0.38f).coerceAtLeast(1f)
        val ry = (h * 0.42f).coerceAtLeast(1f)

        val mask = FloatArray(w * h)
        for (y in 0 until h) {
            val dy = (y - cy) / ry
            for (x in 0 until w) {
                val dx = (x - cx) / rx
                val radialDist = hypot(dx, dy)
                val centerPrior = (1f - ((radialDist - 0.35f) / 0.85f)).coerceIn(0f, 1f)

                val c = pixels[y * w + x]
                val dr = Color.red(c) - bgR
                val dg = Color.green(c) - bgG
                val db = Color.blue(c) - bgB
                val colorDiff = (abs(dr) + abs(dg) + abs(db)) / (3f * 110f)
                val contrastScore = colorDiff.coerceIn(0f, 1f)

                mask[y * w + x] = (centerPrior * 0.65f + contrastScore * 0.35f).coerceIn(0f, 1f)
            }
        }
        return mask
    }

    fun resizeMask(src: FloatArray, srcW: Int, srcH: Int, dstW: Int, dstH: Int): FloatArray {
        if (srcW == dstW && srcH == dstH) return src
        val out = FloatArray(dstW * dstH)
        val scaleX = srcW.toFloat() / dstW.toFloat()
        val scaleY = srcH.toFloat() / dstH.toFloat()
        for (y in 0 until dstH) {
            val sy = (y * scaleY).coerceIn(0f, (srcH - 1).toFloat())
            val y0 = sy.toInt()
            val y1 = min(y0 + 1, srcH - 1)
            val wy = sy - y0
            for (x in 0 until dstW) {
                val sx = (x * scaleX).coerceIn(0f, (srcW - 1).toFloat())
                val x0 = sx.toInt()
                val x1 = min(x0 + 1, srcW - 1)
                val wx = sx - x0

                val v00 = src[y0 * srcW + x0]
                val v10 = src[y0 * srcW + x1]
                val v01 = src[y1 * srcW + x0]
                val v11 = src[y1 * srcW + x1]

                val top = v00 + (v10 - v00) * wx
                val bot = v01 + (v11 - v01) * wx
                out[y * dstW + x] = top + (bot - top) * wy
            }
        }
        return out
    }

    private fun ensureOwnedArgb8888(bitmap: Bitmap): Bitmap? {
        return runCatching {
            if (bitmap.isRecycled) null
            else bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }.getOrNull()
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { error ->
            if (cont.isActive) cont.resumeWithException(error)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }
}
