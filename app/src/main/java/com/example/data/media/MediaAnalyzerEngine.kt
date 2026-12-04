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

        MlKitStorageCompat.prepare(context)

        val uri = Uri.parse(item.uriString)
        val bitmap = decodeScaledBitmap(context, uri, maxDim = 480)
            ?: return@withContext MediaAnalysisResult("", "", 0, item.blurScore)

        val blurScore = MediaInspector.computeBlurScore(context, uri)
        val inputImage = InputImage.fromBitmap(bitmap, 0)

        var faceCount = 0
        var labelsCsv = ""
        var detectedText = ""

        val faceClient = runCatching {
            FaceDetection.getClient(
                FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                    .build()
            )
        }.getOrNull()
        val labelClient = runCatching {
            ImageLabeling.getClient(
                ImageLabelerOptions.Builder().setConfidenceThreshold(0.55f).build()
            )
        }.getOrNull()
        val textClient = runCatching {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }.getOrNull()

        try {
            if (faceClient != null) {
                faceCount = runCatching {
                    faceClient.process(inputImage).awaitTask().size
                }.getOrDefault(0)
            }
            if (labelClient != null) {
                labelsCsv = runCatching {
                    labelClient.process(inputImage).awaitTask()
                        .take(8)
                        .joinToString(", ") { it.text }
                }.getOrDefault("")
            }
            if (textClient != null) {
                detectedText = runCatching {
                    textClient.process(inputImage).awaitTask().text
                        .replace('\n', ' ')
                        .trim()
                        .take(320)
                }.getOrDefault("")
            }
        } finally {
            runCatching { faceClient?.close() }
            runCatching { labelClient?.close() }
            runCatching { textClient?.close() }
            bitmap.recycle()
        }

        MediaAnalysisResult(
            labelsCsv = labelsCsv,
            detectedText = detectedText,
            faceCount = faceCount,
            blurScore = blurScore
        )
    }

    suspend fun analyzeBatch(
        context: Context,
        items: List<MediaItemEntity>,
        onItemAnalyzed: suspend (item: MediaItemEntity, result: MediaAnalysisResult, index: Int, total: Int) -> Unit
    ): Int = withContext(Dispatchers.Default) {
        if (items.isEmpty()) return@withContext 0
        MlKitStorageCompat.prepare(context)

        val faceClient = runCatching {
            FaceDetection.getClient(
                FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                    .build()
            )
        }.getOrNull()
        val labelClient = runCatching {
            ImageLabeling.getClient(
                ImageLabelerOptions.Builder().setConfidenceThreshold(0.55f).build()
            )
        }.getOrNull()
        val textClient = runCatching {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }.getOrNull()

        var count = 0
        try {
            items.forEachIndexed { idx, item ->
                val result = if (item.isVideo || item.mediaFormat == MediaFormat.SVG) {
                    MediaAnalysisResult(
                        labelsCsv = if (item.isVideo) "Video" else "Vektor",
                        detectedText = "",
                        faceCount = 0,
                        blurScore = item.blurScore
                    )
                } else {
                    val uri = Uri.parse(item.uriString)
                    val bitmap = decodeScaledBitmap(context, uri, maxDim = 480)
                    if (bitmap == null) {
                        MediaAnalysisResult("", "", 0, item.blurScore)
                    } else {
                        try {
                            val blurScore = MediaInspector.computeBlurScore(context, uri)
                            val inputImage = InputImage.fromBitmap(bitmap, 0)
                            val faceCount = if (faceClient != null) {
                                runCatching { faceClient.process(inputImage).awaitTask().size }.getOrDefault(0)
                            } else 0
                            val labelsCsv = if (labelClient != null) {
                                runCatching {
                                    labelClient.process(inputImage).awaitTask()
                                        .take(8)
                                        .joinToString(", ") { it.text }
                                }.getOrDefault("")
                            } else ""
                            val detectedText = if (textClient != null) {
                                runCatching {
                                    textClient.process(inputImage).awaitTask().text
                                        .replace('\n', ' ')
                                        .trim()
                                        .take(320)
                                }.getOrDefault("")
                            } else ""
                            MediaAnalysisResult(
                                labelsCsv = labelsCsv,
                                detectedText = detectedText,
                                faceCount = faceCount,
                                blurScore = blurScore
                            )
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
                count++
                onItemAnalyzed(item, result, idx + 1, items.size)
            }
        } finally {
            runCatching { faceClient?.close() }
            runCatching { labelClient?.close() }
            runCatching { textClient?.close() }
        }
        count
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
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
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
