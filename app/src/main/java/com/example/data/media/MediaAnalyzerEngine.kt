package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.model.MediaFormat
import com.example.data.model.MediaItemEntity
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class MediaAnalysisResult(
    val labelsCsv: String,
    val detectedText: String,
    val faceCount: Int,
    val blurScore: Float
)

object MediaAnalyzerEngine {

    suspend fun analyzeImageItem(
        context: Context,
        item: MediaItemEntity
    ): MediaAnalysisResult = withContext(Dispatchers.Default) {
        if (item.isVideo || item.mediaFormat == MediaFormat.SVG) {
            return@withContext MediaAnalysisResult(
                labelsCsv = if (item.isVideo) "Video" else "Vektor",
                detectedText = "",
                faceCount = 0,
                blurScore = item.blurScore
            )
        }

        val uri = Uri.parse(item.uriString)
        val bitmap = decodeScaledBitmap(context, uri, maxDim = 480)
            ?: return@withContext MediaAnalysisResult("", "", 0, item.blurScore)

        val blurScore = MediaInspector.computeBlurScore(context, uri)
        val inputImage = InputImage.fromBitmap(bitmap, 0)

        var faceCount = 0
        var labelsCsv = ""
        var detectedText = ""

        try {
            val faceOpts = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .build()
            val faceClient = FaceDetection.getClient(faceOpts)
            faceCount = runCatching {
                faceClient.process(inputImage).awaitTask().size
            }.getOrDefault(0)
            runCatching { faceClient.close() }

            val labelClient = ImageLabeling.getClient(
                ImageLabelerOptions.Builder().setConfidenceThreshold(0.55f).build()
            )
            labelsCsv = runCatching {
                labelClient.process(inputImage).awaitTask()
                    .take(8)
                    .joinToString(", ") { it.text }
            }.getOrDefault("")
            runCatching { labelClient.close() }

            val textClient = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            detectedText = runCatching {
                textClient.process(inputImage).awaitTask().text
                    .replace('\n', ' ')
                    .trim()
                    .take(320)
            }.getOrDefault("")
            runCatching { textClient.close() }
        } finally {
            bitmap.recycle()
        }

        MediaAnalysisResult(
            labelsCsv = labelsCsv,
            detectedText = detectedText,
            faceCount = faceCount,
            blurScore = blurScore
        )
    }

    fun findDuplicateGroups(items: List<MediaItemEntity>): List<List<MediaItemEntity>> {
        return items
            .filter { it.sha256Hash.isNotBlank() }
            .groupBy { it.sha256Hash }
            .values
            .filter { it.size > 1 }
            .sortedByDescending { it.size }
    }

    fun findBlurryPhotos(items: List<MediaItemEntity>, threshold: Float = 24f): List<MediaItemEntity> {
        return items
            .filter { !it.isVideo && it.mediaFormat != MediaFormat.SVG && it.blurScore < threshold }
            .sortedBy { it.blurScore }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while ((bounds.outWidth / sample) > maxDim || (bounds.outHeight / sample) > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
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
