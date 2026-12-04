package com.example.data.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.opengl.GLES20
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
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
import java.io.FileOutputStream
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
    WARM_CINEMA("Sinematik"),
    GOLDEN("Emas Sampanye"),
    COOL_MINT("Sejuk Mint"),
    TEAL_DEEP("Teal Dalam"),
    PASTEL("Pastel Lembut"),
    MONO("Hitam Putih"),
    NOIR("Noir Kontras"),
    INVERT("Negatif")
}

data class VideoEditConfig(
    val trimStartMs: Long = 0L,
    val trimEndMs: Long? = null,
    val speedMultiplier: Float = 1f, // 0.5f, 1f, 1.5f, 2f
    val removeAudio: Boolean = false,
    val rotationDegrees: Int = 0,
    val brightness: Float = 0f,      // -0.4f..0.4f
    val contrast: Float = 0f,        // -0.4f..0.6f
    val sharpness: Float = 0f,       // 0f..1f (Unsharp Mask GLSL)
    val filterMode: VideoFilterMode = VideoFilterMode.NONE,
    val compression: VideoCompressionPreset = VideoCompressionPreset.ORIGINAL,
    val mergeUris: List<Uri> = emptyList()
)

data class AudioExportResult(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long
)

@OptIn(UnstableApi::class)
private data class VideoSharpenEffect(
    private val sharpness: Float
) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return VideoSharpenShaderProgram(useHdr, sharpness)
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return sharpness <= 0.02f
    }
}

@OptIn(UnstableApi::class)
private class VideoSharpenShaderProgram(
    useHdr: Boolean,
    private val sharpness: Float
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity = */ 1) {

    private var texelStepX = 1f / 1280f
    private var texelStepY = 1f / 720f

    private val glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        val w = inputWidth.coerceAtLeast(1)
        val h = inputHeight.coerceAtLeast(1)
        texelStepX = 1f / w.toFloat()
        texelStepY = 1f / h.toFloat()
        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )
        return Size(w, h)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        glProgram.use()
        glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
        glProgram.setFloatsUniform("uTexelStep", floatArrayOf(texelStepX, texelStepY))
        glProgram.setFloatUniform("uSharpness", sharpness.coerceIn(0f, 1f))
        glProgram.bindAttributesAndUniforms()
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    override fun release() {
        super.release()
        glProgram.delete()
    }

    companion object {
        private val VERTEX_SHADER = """
            #version 100
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
              gl_Position = aFramePosition;
              vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
            }
        """.trimIndent()

        // 5-tap edge-coring Unsharp Mask shader so crisp edges stand out without amplifying grain
        private val FRAGMENT_SHADER = """
            #version 100
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform vec2 uTexelStep;
            uniform float uSharpness;
            varying vec2 vTexSamplingCoord;
            void main() {
              vec4 center = texture2D(uTexSampler, vTexSamplingCoord);
              vec3 n = texture2D(uTexSampler, vTexSamplingCoord + vec2(0.0, uTexelStep.y)).rgb;
              vec3 s = texture2D(uTexSampler, vTexSamplingCoord - vec2(0.0, uTexelStep.y)).rgb;
              vec3 e = texture2D(uTexSampler, vTexSamplingCoord + vec2(uTexelStep.x, 0.0)).rgb;
              vec3 w = texture2D(uTexSampler, vTexSamplingCoord - vec2(uTexelStep.x, 0.0)).rgb;
              vec3 blur = (n + s + e + w) * 0.25;
              vec3 detail = center.rgb - blur;
              float mag = dot(abs(detail), vec3(0.3333));
              float gate = smoothstep(0.014, 0.055, mag);
              vec3 outRgb = clamp(center.rgb + detail * (uSharpness * 1.45 * gate), 0.0, 1.0);
              gl_FragColor = vec4(outRgb, center.a);
            }
        """.trimIndent()
    }
}

object VideoEditorEngine {

    @OptIn(UnstableApi::class)
    fun buildPreviewVideoEffects(
        filterMode: VideoFilterMode,
        brightness: Float,
        contrast: Float,
        sharpness: Float,
        rotationDegrees: Int
    ): List<Effect> = buildList {
        if (rotationDegrees != 0) {
            add(
                ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees(rotationDegrees.toFloat())
                    .build()
            )
        }
        when (filterMode) {
            VideoFilterMode.NONE -> Unit
            VideoFilterMode.MONO -> add(RgbFilter.createGrayscaleFilter())
            VideoFilterMode.NOIR -> {
                add(RgbFilter.createGrayscaleFilter())
                add(Contrast(0.36f))
            }
            VideoFilterMode.INVERT -> add(RgbFilter.createInvertedFilter())
            VideoFilterMode.VIVID -> add(HslAdjustment.Builder().adjustSaturation(40f).build())
            VideoFilterMode.WARM_CINEMA -> add(
                HslAdjustment.Builder().adjustHue(-8f).adjustSaturation(-15f).build()
            )
            VideoFilterMode.GOLDEN -> {
                add(HslAdjustment.Builder().adjustHue(-6f).adjustSaturation(18f).build())
                add(Contrast(0.08f))
            }
            VideoFilterMode.COOL_MINT -> add(
                HslAdjustment.Builder().adjustHue(14f).adjustSaturation(10f).build()
            )
            VideoFilterMode.TEAL_DEEP -> {
                add(HslAdjustment.Builder().adjustHue(20f).adjustSaturation(-12f).build())
                add(Contrast(0.16f))
            }
            VideoFilterMode.PASTEL -> add(
                HslAdjustment.Builder().adjustSaturation(-22f).adjustLightness(12f).build()
            )
        }
        if (kotlin.math.abs(brightness) > 0.02f) {
            add(Brightness(brightness.coerceIn(-0.8f, 0.8f)))
        }
        if (kotlin.math.abs(contrast) > 0.02f) {
            add(Contrast(contrast.coerceIn(-0.8f, 0.8f)))
        }
        if (sharpness > 0.02f) {
            add(VideoSharpenEffect(sharpness))
        }
    }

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
                addAll(
                    buildPreviewVideoEffects(
                        filterMode = config.filterMode,
                        brightness = config.brightness,
                        contrast = config.contrast,
                        sharpness = config.sharpness,
                        rotationDegrees = config.rotationDegrees
                    )
                )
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
    suspend fun convertVideoToAudio(
        context: Context,
        videoUri: Uri,
        baseName: String,
        trimStartMs: Long = 0L,
        trimEndMs: Long? = null,
        onProgress: (Float) -> Unit
    ): Result<AudioExportResult> = withContext(Dispatchers.Main) {
        runCatching {
            val hasAudio = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, videoUri)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
                } catch (_: Throwable) {
                    true
                } finally {
                    runCatching { retriever.release() }
                }
            }
            require(hasAudio) { "Video ini tidak memiliki trek audio yang dapat diekstrak." }

            val outDir = File(context.filesDir, "converted_audio").apply { mkdirs() }
            val cleanBase = baseName.substringBeforeLast('.').ifBlank { "Audio" }
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val fileName = "${cleanBase}_${System.currentTimeMillis()}.m4a"
            val outFile = File(outDir, fileName)

            val itemBuilder = MediaItem.Builder().setUri(videoUri)
            if (trimStartMs > 0L || (trimEndMs != null && trimEndMs > trimStartMs)) {
                val clipBuilder = MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(trimStartMs.coerceAtLeast(0L))
                if (trimEndMs != null && trimEndMs > trimStartMs) {
                    clipBuilder.setEndPositionMs(trimEndMs)
                }
                itemBuilder.setClippingConfiguration(clipBuilder.build())
            }

            val editedAudioItem = EditedMediaItem.Builder(itemBuilder.build())
                .setRemoveVideo(true)
                .build()

            exportAudioItemWithTransformer(
                context = context,
                editedMediaItem = editedAudioItem,
                outputPath = outFile.absolutePath,
                onProgress = onProgress
            )

            val durationMs = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(outFile.absolutePath)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                } catch (_: Throwable) {
                    0L
                } finally {
                    runCatching { retriever.release() }
                }
            }

            AudioExportResult(
                uri = Uri.fromFile(outFile),
                displayName = fileName,
                sizeBytes = outFile.length(),
                durationMs = durationMs
            )
        }
    }

    suspend fun copyAudioToDocumentUri(
        context: Context,
        sourceAudioUri: Uri,
        targetDocumentUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceStream = context.contentResolver.openInputStream(sourceAudioUri)
                ?: error("File audio tidak ditemukan.")
            val targetStream = context.contentResolver.openOutputStream(targetDocumentUri)
                ?: error("Tidak dapat menulis ke lokasi tujuan.")
            sourceStream.use { input ->
                targetStream.use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            Unit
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
        pollProgress(mainHandler, transformer, progressHolder, { finished }, onProgress)

        cont.invokeOnCancellation {
            finished = true
            mainHandler.removeCallbacksAndMessages(null)
            runCatching { transformer.cancel() }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun exportAudioItemWithTransformer(
        context: Context,
        editedMediaItem: EditedMediaItem,
        outputPath: String,
        onProgress: (Float) -> Unit
    ) = suspendCancellableCoroutine { cont ->
        val mainHandler = Handler(Looper.getMainLooper())
        var finished = false
        val progressHolder = ProgressHolder()

        val transformer = Transformer.Builder(context)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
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

        transformer.start(editedMediaItem, outputPath)
        pollProgress(mainHandler, transformer, progressHolder, { finished }, onProgress)

        cont.invokeOnCancellation {
            finished = true
            mainHandler.removeCallbacksAndMessages(null)
            runCatching { transformer.cancel() }
        }
    }

    @OptIn(UnstableApi::class)
    private fun pollProgress(
        mainHandler: Handler,
        transformer: Transformer,
        progressHolder: ProgressHolder,
        isFinished: () -> Boolean,
        onProgress: (Float) -> Unit
    ) {
        val pollRunnable = object : Runnable {
            override fun run() {
                if (isFinished()) return
                val state = transformer.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress((progressHolder.progress / 100f).coerceIn(0f, 0.99f))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED && !isFinished()) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }
        mainHandler.postDelayed(pollRunnable, 200L)
    }
}
