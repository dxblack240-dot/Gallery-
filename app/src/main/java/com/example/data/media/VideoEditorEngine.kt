package com.example.data.media

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class VideoCompressionPreset(val label: String, val targetHeight: Int?) {
    ORIGINAL("Asli", null),
    HD_1080("1080p Full HD", 1080),
    HD_720("720p Hemat", 720),
    SD_480("480p Ringan", 480)
}

enum class VideoFilterMode(val label: String) {
    NONE("Asli"),
    VIVID("Vivid"),
    MONO("Hitam Putih"),
    WARM_CINEMA("Sinematik"),
    INVERT("Negatif")
}

data class VideoEditConfig(
    val trimStartMs: Long = 0L,
    val trimEndMs: Long? = null,
    val speedMultiplier: Float = 1f, // 0.5f, 1f, 1.5f, 2f
    val removeAudio: Boolean = false,
    val rotationDegrees: Int = 0,
    val brightness: Float = 0f, // -0.4f..0.4f
    val contrast: Float = 0f,   // -0.4f..0.6f
    val filterMode: VideoFilterMode = VideoFilterMode.NONE,
    val compression: VideoCompressionPreset = VideoCompressionPreset.ORIGINAL,
    val mergeUris: List<Uri> = emptyList()
)

object VideoEditorEngine {

    @OptIn(UnstableApi::class)
    suspend fun exportEditedOrMergedVideo(
        context: Context,
        primaryUri: Uri,
        baseName: String,
        config: VideoEditConfig,
        onProgress: (Float) -> Unit
    ): Result<Uri> = withContext(Dispatchers.Main) {
        runCatching {
            val outDir = File(context.filesDir, "gallery_media").apply { mkdirs() }
            val cleanBase = baseName.substringBeforeLast('.').ifBlank { "Video" }
            val tag = if (config.mergeUris.size > 1) "gabung" else "edit"
            val outFile = File(outDir, "${cleanBase}_${tag}_${System.currentTimeMillis()}.mp4")

            val sourceUris = if (config.mergeUris.size > 1) config.mergeUris else listOf(primaryUri)

            val videoEffects = buildList<Effect> {
                if (config.rotationDegrees != 0) {
                    add(
                        ScaleAndRotateTransformation.Builder()
                            .setRotationDegrees(config.rotationDegrees.toFloat())
                            .build()
                    )
                }
                when (config.filterMode) {
                    VideoFilterMode.NONE -> Unit
                    VideoFilterMode.MONO -> add(RgbFilter.createGrayscaleFilter())
                    VideoFilterMode.INVERT -> add(RgbFilter.createInvertedFilter())
                    VideoFilterMode.VIVID -> add(HslAdjustment.Builder().adjustSaturation(38f).build())
                    VideoFilterMode.WARM_CINEMA -> add(
                        HslAdjustment.Builder().adjustHue(-8f).adjustSaturation(-15f).build()
                    )
                }
                if (kotlin.math.abs(config.brightness) > 0.02f) {
                    add(Brightness(config.brightness.coerceIn(-0.8f, 0.8f)))
                }
                if (kotlin.math.abs(config.contrast) > 0.02f) {
                    add(Contrast(config.contrast.coerceIn(-0.8f, 0.8f)))
                }
                config.compression.targetHeight?.let { h ->
                    add(Presentation.createForHeight(h))
                }
            }

            val audioProcessors = mutableListOf<AudioProcessor>()
            val finalVideoEffects = videoEffects.toMutableList()

            if (kotlin.math.abs(config.speedMultiplier - 1f) > 0.05f) {
                val speed = config.speedMultiplier.coerceIn(0.5f, 2.5f)
                val speedProvider = object : SpeedProvider {
                    override fun getSpeed(presentationTimeUs: Long): Float = speed
                    override fun getNextSpeedChangeTimeUs(presentationTimeUs: Long): Long = Long.MAX_VALUE
                }
                val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
                audioProcessors.add(speedPair.first)
                finalVideoEffects.add(speedPair.second)
            }

            val editedItems = sourceUris.mapIndexed { index, uri ->
                val builder = MediaItem.Builder().setUri(uri)
                if (index == 0 && (config.trimStartMs > 0L || (config.trimEndMs != null && config.trimEndMs > config.trimStartMs))) {
                    val clipBuilder = MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(config.trimStartMs.coerceAtLeast(0L))
                    if (config.trimEndMs != null && config.trimEndMs > config.trimStartMs) {
                        clipBuilder.setEndPositionMs(config.trimEndMs)
                    }
                    builder.setClippingConfiguration(clipBuilder.build())
                }
                EditedMediaItem.Builder(builder.build())
                    .setRemoveAudio(config.removeAudio)
                    .setEffects(Effects(audioProcessors, finalVideoEffects))
                    .build()
            }

            val composition = Composition.Builder(
                EditedMediaItemSequence.withAudioAndVideoFrom(editedItems)
            ).build()

            exportWithTransformer(context, composition, outFile.absolutePath, onProgress)
            Uri.fromFile(outFile)
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun exportWithTransformer(
        context: Context,
        composition: Composition,
        outputPath: String,
        onProgress: (Float) -> Unit
    ) = suspendCancellableCoroutine { cont ->
        val mainHandler = Handler(Looper.getMainLooper())
        var finished = false
        val progressHolder = ProgressHolder()

        val transformer = Transformer.Builder(context)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(comp: Composition, result: ExportResult) {
                    if (!finished) {
                        finished = true
                        mainHandler.removeCallbacksAndMessages(null)
                        onProgress(1f)
                        if (cont.isActive) cont.resume(Unit)
                    }
                }

                override fun onError(comp: Composition, result: ExportResult, exception: ExportException) {
                    if (!finished) {
                        finished = true
                        mainHandler.removeCallbacksAndMessages(null)
                        if (cont.isActive) cont.resumeWithException(exception)
                    }
                }
            })
            .build()

        transformer.start(composition, outputPath)

        val pollRunnable = object : Runnable {
            override fun run() {
                if (finished) return
                val state = transformer.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress((progressHolder.progress / 100f).coerceIn(0f, 0.99f))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED && !finished) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }
        mainHandler.postDelayed(pollRunnable, 200L)

        cont.invokeOnCancellation {
            finished = true
            mainHandler.removeCallbacksAndMessages(null)
            runCatching { transformer.cancel() }
        }
    }
}
