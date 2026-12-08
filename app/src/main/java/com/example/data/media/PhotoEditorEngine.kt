package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class PhotoFilterPreset(val label: String, val swatchHex: Long) {
    ORIGINAL("Asli", 0xFF9E9E9E),
    VIVID("Vivid", 0xFFFF5252),
    GOLDEN_HOUR("Emas Sampanye", 0xFFC8A97E),
    WARM("Hangat", 0xFFFF9E40),
    COOL("Sejuk", 0xFF4FC3F7),
    CINEMATIC("Sinematik", 0xFF546E7A),
    CYBER_TEAL("Teal Oranye", 0xFF00BFA5),
    PASTEL("Pastel Lembut", 0xFFF48FB1),
    MATTE("Matte Elegan", 0xFF8D6E63),
    FADE_FILM("Film Pudar", 0xFFA1887F),
    FRESH_GREEN("Alami Segar", 0xFF66BB6A),
    DRAMATIC("Dramatis", 0xFF37474F),
    HDR_CLEAR("HDR Jelas", 0xFFFFD54F),
    VINTAGE("Vintage", 0xFFD4A373),
    MONO("Monokrom", 0xFFBDBDBD),
    NOIR("Noir Kontras", 0xFF212121)
}

enum class CropAspectRatio(val label: String, val ratio: Float?) {
    FREE("Asli", null),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    SIXTEEN_NINE("16:9", 16f / 9f)
}

enum class MotionBlurMode(val label: String) {
    NONE("Mati"),
    LINEAR("Gerak Linear"),
    RADIAL_ZOOM("Zoom Aksi"),
    SUBJECT_BG("Latar Bergerak")
}

enum class BackgroundReplaceMode(val label: String, val previewHex: Long?) {
    ORIGINAL("Asli", null),
    BLUR_BOKEH("Blur Bokeh", null),
    STUDIO_WHITE("Putih Studio", 0xFFFFFFFF),
    AMOLED_BLACK("Hitam AMOLED", 0xFF0A0C12),
    GRADIENT_OCEAN("Biru One UI", 0xFF0381FE),
    GRADIENT_SUNSET("Senja Hangat", 0xFFFF6B57),
    GRADIENT_NEON("Neon Studio", 0xFF6B2CF5),
    CUSTOM_PHOTO("Foto Galeri", null)
}

enum class TextOverlayStyle(val label: String) {
    CLASSIC("Klasik"),
    EDITORIAL_SERIF("Editorial"),
    TYPEWRITER("Mesin Ketik"),
    PILL_DARK("Kapsul Gelap"),
    PILL_GOLD("Kapsul Emas"),
    OUTLINE("Garis Tepi"),
    NEON_GLOW("Neon")
}

@Immutable
data class DrawStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<Pair<Float, Float>>, // Normalized 0f..1f coordinates
    val colorArgb: Int,
    val strokeWidthNorm: Float = 0.018f,
    val isMosaic: Boolean = false
)

@Immutable
data class EraserStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<Pair<Float, Float>>, // Normalized 0f..1f coordinates
    val radiusNorm: Float = 0.032f
)

@Immutable
data class TextOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val colorArgb: Int = Color.WHITE,
    val scale: Float = 1f,
    val style: TextOverlayStyle = TextOverlayStyle.CLASSIC
)

@Immutable
data class StickerOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val emoji: String? = null,
    val customImageUri: String? = null,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val scale: Float = 1f
)

@Immutable
data class PhotoEditParams(
    val brightness: Float = 0f,           // -0.5f .. +0.5f
    val contrast: Float = 1f,             // 0.5f .. 1.8f
    val saturation: Float = 1f,           // 0f .. 2f
    val warmth: Float = 0f,               // -0.4f .. +0.4f
    val highlights: Float = 0f,           // -0.35f .. +0.35f
    val vignette: Float = 0f,             // 0f .. 0.75f
    val sharpness: Float = 0f,            // 0f .. 1f
    val denoiseStrength: Float = 0f,      // 0f .. 1f (anti-noise / anti-bintik)
    val highlightProtection: Float = 0f,  // 0f .. 1f (shoulder roll-off prevents overexposure)
    val autoEnhanceApplied: Boolean = false,
    val autoEnhanceSummary: String? = null,
    val rotationDegrees: Int = 0,         // 0, 90, 180, 270
    val straightenDegrees: Float = 0f,    // -45f .. +45f
    val flipHorizontal: Boolean = false,
    val filterPreset: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
    val cropRatio: CropAspectRatio = CropAspectRatio.FREE,
    val motionBlurMode: MotionBlurMode = MotionBlurMode.NONE,
    val motionBlurIntensity: Float = 0.45f,
    val motionBlurAngle: Float = 0f,
    val backgroundMode: BackgroundReplaceMode = BackgroundReplaceMode.ORIGINAL,
    val customBackgroundUri: String? = null,
    val subjectThreshold: Float = 0.5f,
    val edgeFeather: Float = 0.2f,
    val drawStrokes: List<DrawStroke> = emptyList(),
    val textOverlays: List<TextOverlayItem> = emptyList(),
    val stickerOverlays: List<StickerOverlayItem> = emptyList(),
    val eraserStrokes: List<EraserStroke> = emptyList()
) {
    val requiresMask: Boolean
        get() = backgroundMode != BackgroundReplaceMode.ORIGINAL ||
            motionBlurMode == MotionBlurMode.SUBJECT_BG

    val hasPixelPipelineEffects: Boolean
        get() = motionBlurMode != MotionBlurMode.NONE ||
            backgroundMode != BackgroundReplaceMode.ORIGINAL ||
            eraserStrokes.isNotEmpty() ||
            sharpness > 0.02f ||
            denoiseStrength > 0.02f ||
            highlightProtection > 0.02f

    fun extractTransferablePreset(): PhotoEditParams = PhotoEditParams(
        brightness = brightness,
        contrast = contrast,
        saturation = saturation,
        warmth = warmth,
        highlights = highlights,
        vignette = vignette,
        sharpness = sharpness,
        denoiseStrength = denoiseStrength,
        highlightProtection = highlightProtection,
        filterPreset = filterPreset
    )

    fun applyTransferablePreset(preset: PhotoEditParams): PhotoEditParams = copy(
        brightness = preset.brightness,
        contrast = preset.contrast,
        saturation = preset.saturation,
        warmth = preset.warmth,
        highlights = preset.highlights,
        vignette = preset.vignette,
        sharpness = preset.sharpness,
        denoiseStrength = preset.denoiseStrength,
        highlightProtection = preset.highlightProtection,
        filterPreset = preset.filterPreset,
        autoEnhanceApplied = false,
        autoEnhanceSummary = "Tempel Edit Diterapkan"
    )
}

/**
 * Pure Kotlin image analyzer + adaptive enhancement planner.
 * Detects underexposure, highlight headroom, and blurriness to avoid overexposure or noise/speckles ("bintik").
 */
object PhotoAutoEnhancer {

    data class ImageMetrics(
        val meanLum: Float,
        val p05Lum: Float,
        val p50Lum: Float,
        val p95Lum: Float,
        val clippedHighlightRatio: Float,
        val meanSaturation: Float,
        val laplacianRms: Float
    )

    data class AutoEnhancePlan(
        val brightness: Float,
        val contrast: Float,
        val saturation: Float,
        val highlights: Float,
        val sharpness: Float,
        val denoiseStrength: Float,
        val highlightProtection: Float,
        val summary: String,
        val metrics: ImageMetrics
    )

    fun analyzePixelsMetrics(pixels: IntArray, width: Int, height: Int): ImageMetrics {
        if (pixels.isEmpty() || width < 4 || height < 4) {
            return ImageMetrics(128f, 32f, 128f, 220f, 0f, 0.35f, 35f)
        }

        val hist = IntArray(256)
        val lumaGrid = FloatArray(width * height)
        var lumSum = 0.0
        var satSum = 0.0
        var clippedCount = 0

        for (i in pixels.indices) {
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val lum = (0.299f * r + 0.587f * g + 0.114f * b)
            lumaGrid[i] = lum
            val lumBin = lum.roundToInt().coerceIn(0, 255)
            hist[lumBin]++
            lumSum += lum
            if (lumBin >= 242) clippedCount++

            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            if (maxC > 0) {
                satSum += (maxC - minC).toFloat() / maxC.toFloat()
            }
        }

        val total = pixels.size.toFloat()
        val meanLum = (lumSum / total).toFloat()
        val meanSat = (satSum / total).toFloat()
        val clippedRatio = clippedCount.toFloat() / total

        val p05Target = (total * 0.05f).toInt()
        val p50Target = (total * 0.50f).toInt()
        val p95Target = (total * 0.95f).toInt()
        var accum = 0
        var p05 = 0f
        var p50 = 128f
        var p95 = 255f
        var gotP05 = false
        var gotP50 = false
        for (bin in 0..255) {
            accum += hist[bin]
            if (!gotP05 && accum >= p05Target) {
                p05 = bin.toFloat()
                gotP05 = true
            }
            if (!gotP50 && accum >= p50Target) {
                p50 = bin.toFloat()
                gotP50 = true
            }
            if (accum >= p95Target) {
                p95 = bin.toFloat()
                break
            }
        }

        var lapSum = 0.0
        var lapSumSq = 0.0
        var lapCount = 0
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val idx = row + x
                val lap = lumaGrid[idx - width] + lumaGrid[idx + width] +
                    lumaGrid[idx - 1] + lumaGrid[idx + 1] - 4f * lumaGrid[idx]
                lapSum += lap
                lapSumSq += lap * lap
                lapCount++
            }
        }
        val lapRms = if (lapCount > 0) {
            val m = lapSum / lapCount
            sqrt(((lapSumSq / lapCount) - m * m).coerceAtLeast(0.0)).toFloat()
        } else 35f

        return ImageMetrics(
            meanLum = meanLum,
            p05Lum = p05,
            p50Lum = p50,
            p95Lum = p95,
            clippedHighlightRatio = clippedRatio,
            meanSaturation = meanSat,
            laplacianRms = lapRms
        )
    }

    fun analyzeBitmapMetrics(bitmap: Bitmap): ImageMetrics {
        val maxSample = 180
        val scale = minOf(1f, maxSample.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1))
        val sampleW = (bitmap.width * scale).roundToInt().coerceAtLeast(16)
        val sampleH = (bitmap.height * scale).roundToInt().coerceAtLeast(16)
        val sampled = if (sampleW < bitmap.width || sampleH < bitmap.height) {
            Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)
        } else {
            bitmap
        }
        val pixels = IntArray(sampled.width * sampled.height)
        sampled.getPixels(pixels, 0, sampled.width, 0, 0, sampled.width, sampled.height)
        val metrics = analyzePixelsMetrics(pixels, sampled.width, sampled.height)
        if (sampled !== bitmap) sampled.recycle()
        return metrics
    }

    fun computePlan(metrics: ImageMetrics): AutoEnhancePlan {
        val isDark = metrics.meanLum < 105f || metrics.p50Lum < 96f
        val isOverBright = metrics.p95Lum > 236f || metrics.clippedHighlightRatio > 0.07f || metrics.meanLum > 188f
        val isBlurry = metrics.laplacianRms < 30f

        var brightness = 0f
        var highlights = 0f
        var highlightProtection = 0.25f
        var denoise = 0f

        if (isDark) {
            // Lift dark shadows toward balanced ~118-128 median, bounded by available highlight headroom
            val desiredLift = ((122f - metrics.p50Lum) / 255f).coerceIn(0.06f, 0.36f)
            val headroom = ((238f - metrics.p95Lum) / 255f).coerceIn(0.05f, 0.42f)
            brightness = min(desiredLift, headroom + 0.14f).coerceIn(0.05f, 0.34f)
            // Protect bright highlights (lamps/windows/sky) while lifting dark areas
            highlightProtection = if (metrics.p95Lum > 190f || metrics.clippedHighlightRatio > 0.02f) {
                0.78f
            } else {
                0.48f
            }
            highlights = if (metrics.p95Lum > 205f) -0.22f else -0.10f
            // Smooth sensor grain / speckles ("bintik") when lifting low-light shadows
            denoise = (brightness * 1.9f).coerceIn(0.22f, 0.68f)
        } else if (isOverBright) {
            // Pull back overly bright highlights without crushing the whole frame
            brightness = (-((metrics.meanLum - 170f) / 380f)).coerceIn(-0.14f, -0.02f)
            highlights = -0.26f
            highlightProtection = 0.85f
            denoise = 0.06f
        } else {
            // Balanced lighting: subtle protective roll-off if bright highlights exist
            if (metrics.p95Lum > 224f) {
                highlights = -0.10f
                highlightProtection = 0.42f
            }
        }

        // Sharpness boost for soft/blurry photos, damped if dark noise is high
        val sharpness = when {
            isBlurry -> {
                val deficit = ((32f - metrics.laplacianRms) / 28f).coerceIn(0.15f, 1f)
                val rawSharpen = 0.28f + deficit * 0.48f
                if (isDark) rawSharpen.coerceAtMost(0.56f) else rawSharpen.coerceAtMost(0.76f)
            }
            metrics.laplacianRms < 45f -> 0.18f
            else -> 0.08f
        }

        // Gentle contrast — avoid amplifying dark noise ("bintik") on low-light photos
        val contrast = when {
            isDark && (metrics.p95Lum - metrics.p05Lum) < 110f -> 1.07f
            isDark -> 1.03f
            isOverBright -> 1.06f
            else -> 1.10f
        }

        // Balanced saturation boost if washed out
        val saturation = when {
            metrics.meanSaturation < 0.22f -> 1.18f
            metrics.meanSaturation < 0.35f -> 1.10f
            else -> 1.04f
        }

        val parts = buildList {
            if (isDark) add("Terangkan Aman + Anti-Bintik")
            if (isOverBright) add("Lindungi Sorotan Berlebih")
            if (isBlurry) add("Pertajam Tepi Jelas")
            if (isEmpty()) add("Keseimbangan Warna & Tajam Halus")
        }

        return AutoEnhancePlan(
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            highlights = highlights,
            sharpness = sharpness,
            denoiseStrength = denoise,
            highlightProtection = highlightProtection,
            summary = parts.joinToString(" • "),
            metrics = metrics
        )
    }

    suspend fun computeAutoEnhance(bitmap: Bitmap): AutoEnhancePlan = withContext(Dispatchers.Default) {
        computePlan(analyzeBitmapMetrics(bitmap))
    }
}

object PhotoEditorEngine {

    fun buildCombinedColorMatrix(
        params: PhotoEditParams,
        includeExposureInMatrix: Boolean = true
    ): ColorMatrix {
        val result = ColorMatrix()

        when (params.filterPreset) {
            PhotoFilterPreset.ORIGINAL -> Unit
            PhotoFilterPreset.VIVID -> {
                result.postConcat(ColorMatrix().apply { setSaturation(1.38f) })
                result.postConcat(contrastMatrix(1.12f))
            }
            PhotoFilterPreset.GOLDEN_HOUR -> {
                result.postConcat(ColorMatrix().apply { setSaturation(1.16f) })
                result.postConcat(warmthMatrix(0.22f))
                result.postConcat(tintRgbScaleMatrix(1.06f, 1.01f, 0.91f))
                result.postConcat(contrastMatrix(1.06f))
            }
            PhotoFilterPreset.WARM -> result.postConcat(warmthMatrix(0.20f))
            PhotoFilterPreset.COOL -> result.postConcat(warmthMatrix(-0.20f))
            PhotoFilterPreset.MONO -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0f) })
                result.postConcat(contrastMatrix(1.14f))
            }
            PhotoFilterPreset.NOIR -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0f) })
                result.postConcat(contrastMatrix(1.42f))
                result.postConcat(shiftMatrix(-10f))
            }
            PhotoFilterPreset.CINEMATIC -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0.84f) })
                result.postConcat(contrastMatrix(1.18f))
                result.postConcat(warmthMatrix(-0.08f))
            }
            PhotoFilterPreset.CYBER_TEAL -> {
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.14f, -0.06f, 0.0f, 0f, 4f,
                            -0.04f, 1.05f, 0.06f, 0f, 2f,
                            0.0f, 0.14f, 1.12f, 0f, -6f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                result.postConcat(contrastMatrix(1.12f))
            }
            PhotoFilterPreset.PASTEL -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0.78f) })
                result.postConcat(contrastMatrix(0.90f))
                result.postConcat(shiftMatrix(16f))
                result.postConcat(tintRgbScaleMatrix(1.04f, 1.0f, 1.03f))
            }
            PhotoFilterPreset.MATTE -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0.88f) })
                result.postConcat(contrastMatrix(0.88f))
                result.postConcat(shiftMatrix(12f))
            }
            PhotoFilterPreset.FADE_FILM -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0.75f) })
                result.postConcat(contrastMatrix(0.92f))
                result.postConcat(warmthMatrix(0.08f))
                result.postConcat(shiftMatrix(14f))
            }
            PhotoFilterPreset.FRESH_GREEN -> {
                result.postConcat(ColorMatrix().apply { setSaturation(1.22f) })
                result.postConcat(tintRgbScaleMatrix(0.96f, 1.08f, 0.99f))
            }
            PhotoFilterPreset.DRAMATIC -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0.76f) })
                result.postConcat(contrastMatrix(1.32f))
            }
            PhotoFilterPreset.HDR_CLEAR -> {
                result.postConcat(ColorMatrix().apply { setSaturation(1.28f) })
                result.postConcat(contrastMatrix(1.22f))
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

        if (params.saturation != 1f) {
            result.postConcat(ColorMatrix().apply { setSaturation(params.saturation) })
        }
        if (params.contrast != 1f) {
            result.postConcat(contrastMatrix(params.contrast))
        }
        if (includeExposureInMatrix) {
            val combinedBrightness = (params.brightness + params.highlights * 0.45f).coerceIn(-0.6f, 0.6f)
            if (combinedBrightness != 0f) {
                result.postConcat(shiftMatrix(combinedBrightness * 255f))
            }
        }
        if (params.warmth != 0f) {
            result.postConcat(warmthMatrix(params.warmth))
        }

        return result
    }

    private fun shiftMatrix(shift: Float): ColorMatrix = ColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, shift,
            0f, 1f, 0f, 0f, shift,
            0f, 0f, 1f, 0f, shift,
            0f, 0f, 0f, 1f, 0f
        )
    )

    private fun tintRgbScaleMatrix(r: Float, g: Float, b: Float): ColorMatrix = ColorMatrix(
        floatArrayOf(
            r, 0f, 0f, 0f, 0f,
            0f, g, 0f, 0f, 0f,
            0f, 0f, b, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )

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

    suspend fun loadPreviewSourceBitmap(
        context: Context,
        sourceUri: Uri,
        rotationDegrees: Int,
        straightenDegrees: Float = 0f,
        flipHorizontal: Boolean,
        cropRatio: CropAspectRatio,
        maxDim: Int = 840
    ): Bitmap? = withContext(Dispatchers.IO) {
        val raw = decodeScaledBitmap(context, sourceUri, maxDim = maxDim) ?: return@withContext null
        val transformed = applyTransformAndCrop(
            rawBitmap = raw,
            rotationDegrees = rotationDegrees,
            straightenDegrees = straightenDegrees,
            flipHorizontal = flipHorizontal,
            cropRatio = cropRatio
        )
        if (transformed.config == Bitmap.Config.ARGB_8888) {
            transformed
        } else {
            transformed.copy(Bitmap.Config.ARGB_8888, false).also { transformed.recycle() }
        }
    }

    suspend fun loadCustomBackgroundBitmap(
        context: Context,
        uriString: String?,
        maxDim: Int = 1080
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (uriString.isNullOrBlank()) return@withContext null
        runCatching {
            decodeScaledBitmap(context, Uri.parse(uriString), maxDim = maxDim)
        }.getOrNull()
    }

    suspend fun renderEffectPreview(
        baseBitmap: Bitmap,
        params: PhotoEditParams,
        maskResult: SubjectMaskResult?,
        customBackgroundBitmap: Bitmap?
    ): Bitmap? = withContext(Dispatchers.Default) {
        if (baseBitmap.isRecycled) return@withContext null
        val safeBg = customBackgroundBitmap?.takeUnless { it.isRecycled }
        runCatching {
            applyPixelPipeline(
                source = baseBitmap,
                params = params,
                maskResult = maskResult,
                customBgBitmap = safeBg,
                applyColorFilter = true
            )
        }.getOrNull()
    }

    suspend fun renderAndSaveCopy(
        context: Context,
        sourceUri: Uri,
        params: PhotoEditParams,
        originalName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val decodeMax = if (params.hasPixelPipelineEffects) 1600 else 2400
            val rawBitmap = decodeScaledBitmap(context, sourceUri, maxDim = decodeMax)
                ?: error("Format gambar ini tidak mendukung pengeditan piksel langsung.")

            val cropped = applyTransformAndCrop(
                rawBitmap = rawBitmap,
                rotationDegrees = params.rotationDegrees,
                straightenDegrees = params.straightenDegrees,
                flipHorizontal = params.flipHorizontal,
                cropRatio = params.cropRatio
            )

            val maskResult = if (params.requiresMask) {
                SubjectMaskExtractor.extractMask(cropped, context)
            } else {
                null
            }

            val customBgBitmap = if (params.backgroundMode == BackgroundReplaceMode.CUSTOM_PHOTO) {
                loadCustomBackgroundBitmap(context, params.customBackgroundUri, maxDim = 1600)
            } else {
                null
            }

            val outBitmap = applyPixelPipeline(
                source = cropped,
                params = params,
                maskResult = maskResult,
                customBgBitmap = customBgBitmap,
                applyColorFilter = true
            )
            if (outBitmap !== cropped) cropped.recycle()
            customBgBitmap?.recycle()

            val mutableFinal = if (outBitmap.isMutable) outBitmap else {
                outBitmap.copy(Bitmap.Config.ARGB_8888, true).also { outBitmap.recycle() }
            }
            applyCreativeOverlays(context, mutableFinal, params)

            val dir = File(context.filesDir, "gallery_media").apply { mkdirs() }
            val baseName = originalName.substringBeforeLast('.').ifBlank { "Foto" }
            val outFile = File(dir, "${baseName}_edit_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                mutableFinal.compress(Bitmap.CompressFormat.JPEG, 93, fos)
            }
            mutableFinal.recycle()
            Uri.fromFile(outFile)
        }
    }

    private fun applyCreativeOverlays(
        context: Context,
        canvasBitmap: Bitmap,
        params: PhotoEditParams
    ) {
        val w = canvasBitmap.width.toFloat()
        val h = canvasBitmap.height.toFloat()
        val minDim = minOf(w, h)
        val canvas = Canvas(canvasBitmap)

        if (params.vignette > 0.02f) {
            val radius = hypot(w * 0.5f, h * 0.5f).coerceAtLeast(1f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w * 0.5f,
                    h * 0.5f,
                    radius,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                        Color.argb((params.vignette * 210).roundToInt().coerceIn(0, 230), 0, 0, 0)
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, paint)
        }

        val mosaicStrokes = params.drawStrokes.filter { it.isMosaic && it.points.isNotEmpty() }
        if (mosaicStrokes.isNotEmpty()) {
            val blockSize = (minDim * 0.022f).roundToInt().coerceIn(10, 44)
            mosaicStrokes.forEach { stroke ->
                val radiusPx = (stroke.strokeWidthNorm * minDim * 1.35f).coerceAtLeast(16f)
                stroke.points.forEach { (nx, ny) ->
                    val cx = (nx * w).roundToInt()
                    val cy = (ny * h).roundToInt()
                    val startX = (cx - radiusPx.toInt()).coerceIn(0, canvasBitmap.width - 1)
                    val endX = (cx + radiusPx.toInt()).coerceIn(0, canvasBitmap.width - 1)
                    val startY = (cy - radiusPx.toInt()).coerceIn(0, canvasBitmap.height - 1)
                    val endY = (cy + radiusPx.toInt()).coerceIn(0, canvasBitmap.height - 1)

                    var by = (startY / blockSize) * blockSize
                    while (by <= endY) {
                        var bx = (startX / blockSize) * blockSize
                        while (bx <= endX) {
                            val dist = hypot((bx + blockSize * 0.5f - cx), (by + blockSize * 0.5f - cy))
                            if (dist <= radiusPx) {
                                val sampleX = (bx + blockSize / 2).coerceIn(0, canvasBitmap.width - 1)
                                val sampleY = (by + blockSize / 2).coerceIn(0, canvasBitmap.height - 1)
                                val blockPaint = Paint().apply {
                                    color = canvasBitmap.getPixel(sampleX, sampleY)
                                    style = Paint.Style.FILL
                                }
                                canvas.drawRect(
                                    bx.toFloat(),
                                    by.toFloat(),
                                    (bx + blockSize).coerceAtMost(canvasBitmap.width).toFloat(),
                                    (by + blockSize).coerceAtMost(canvasBitmap.height).toFloat(),
                                    blockPaint
                                )
                            }
                            bx += blockSize
                        }
                        by += blockSize
                    }
                }
            }
        }

        params.drawStrokes.filter { !it.isMosaic && it.points.isNotEmpty() }.forEach { stroke ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stroke.colorArgb
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = (stroke.strokeWidthNorm * minDim).coerceAtLeast(4f)
            }
            val path = Path()
            stroke.points.forEachIndexed { index, (nx, ny) ->
                val px = nx * w
                val py = ny * h
                if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            if (stroke.points.size == 1) {
                paint.style = Paint.Style.FILL
                canvas.drawCircle(stroke.points[0].first * w, stroke.points[0].second * h, paint.strokeWidth * 0.5f, paint)
            } else {
                canvas.drawPath(path, paint)
            }
        }

        params.stickerOverlays.forEach { sticker ->
            val cx = sticker.xNorm * w
            val cy = sticker.yNorm * h
            val targetSize = minDim * 0.16f * sticker.scale

            if (!sticker.customImageUri.isNullOrBlank()) {
                val stickerBmp = decodeScaledBitmap(context, Uri.parse(sticker.customImageUri), maxDim = 512)
                if (stickerBmp != null) {
                    val aspect = stickerBmp.width.toFloat() / stickerBmp.height.coerceAtLeast(1).toFloat()
                    val drawW = if (aspect >= 1f) targetSize else targetSize * aspect
                    val drawH = if (aspect >= 1f) targetSize / aspect else targetSize
                    val dst = RectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)
                    canvas.drawBitmap(stickerBmp, Rect(0, 0, stickerBmp.width, stickerBmp.height), dst, Paint(Paint.FILTER_BITMAP_FLAG))
                    stickerBmp.recycle()
                }
            } else if (!sticker.emoji.isNullOrBlank()) {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = targetSize * 0.85f
                    textAlign = Paint.Align.CENTER
                }
                val fm = paint.fontMetrics
                val baselineY = cy - (fm.ascent + fm.descent) / 2f
                canvas.drawText(sticker.emoji, cx, baselineY, paint)
            }
        }

        params.textOverlays.forEach { txt ->
            val cx = txt.xNorm * w
            val cy = txt.yNorm * h
            val fontSizePx = (minDim * 0.062f * txt.scale).coerceAtLeast(24f)
            val resolvedTypeface = when (txt.style) {
                TextOverlayStyle.EDITORIAL_SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
                TextOverlayStyle.TYPEWRITER -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                else -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when (txt.style) {
                    TextOverlayStyle.PILL_GOLD -> Color.parseColor("#121212")
                    else -> txt.colorArgb
                }
                textSize = fontSizePx
                typeface = resolvedTypeface
                textAlign = Paint.Align.CENTER
                when (txt.style) {
                    TextOverlayStyle.NEON_GLOW -> setShadowLayer(18f, 0f, 0f, txt.colorArgb)
                    TextOverlayStyle.PILL_DARK, TextOverlayStyle.PILL_GOLD -> Unit
                    else -> setShadowLayer(8f, 0f, 3f, Color.argb(180, 0, 0, 0))
                }
            }
            val fm = textPaint.fontMetrics
            val baselineY = cy - (fm.ascent + fm.descent) / 2f
            val measuredW = textPaint.measureText(txt.text)
            val textH = (fm.descent - fm.ascent)

            if (txt.style == TextOverlayStyle.PILL_DARK || txt.style == TextOverlayStyle.PILL_GOLD) {
                val padX = fontSizePx * 0.65f
                val padY = fontSizePx * 0.34f
                val pillRect = RectF(
                    cx - measuredW / 2f - padX,
                    cy - textH / 2f - padY,
                    cx + measuredW / 2f + padX,
                    cy + textH / 2f + padY
                )
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (txt.style == TextOverlayStyle.PILL_GOLD) {
                        Color.parseColor("#C8A97E")
                    } else {
                        Color.argb(215, 18, 18, 22)
                    }
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(pillRect, pillRect.height() * 0.45f, pillRect.height() * 0.45f, bgPaint)
            }

            if (txt.style == TextOverlayStyle.OUTLINE) {
                val strokePaint = Paint(textPaint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (fontSizePx * 0.14f).coerceAtLeast(3f)
                    strokeJoin = Paint.Join.ROUND
                    color = if (txt.colorArgb == Color.BLACK) Color.WHITE else Color.parseColor("#121212")
                    clearShadowLayer()
                }
                canvas.drawText(txt.text, cx, baselineY, strokePaint)
            }

            canvas.drawText(txt.text, cx, baselineY, textPaint)
        }
    }

    private fun applyTransformAndCrop(
        rawBitmap: Bitmap,
        rotationDegrees: Int,
        straightenDegrees: Float,
        flipHorizontal: Boolean,
        cropRatio: CropAspectRatio
    ): Bitmap {
        var working = if (rotationDegrees != 0 || flipHorizontal) {
            val matrix = Matrix().apply {
                if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
                if (flipHorizontal) postScale(-1f, 1f)
            }
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
                .also { if (it !== rawBitmap) rawBitmap.recycle() }
        } else {
            rawBitmap
        }

        if (abs(straightenDegrees) > 0.2f) {
            val w = working.width
            val h = working.height
            val rad = abs(straightenDegrees) * (PI / 180.0)
            val aspect = maxOf(w.toFloat() / h.toFloat(), h.toFloat() / w.toFloat())
            val zoomScale = (cos(rad) + sin(rad) * aspect).toFloat()

            val straightened = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(straightened)
            val m = Matrix().apply {
                postTranslate(-w / 2f, -h / 2f)
                postRotate(straightenDegrees)
                postScale(zoomScale, zoomScale)
                postTranslate(w / 2f, h / 2f)
            }
            canvas.drawBitmap(working, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (working !== rawBitmap) working.recycle()
            working = straightened
        }

        val cropped = applyAspectCrop(working, cropRatio)
        if (cropped !== working) working.recycle()
        return cropped
    }

    private fun applyPixelPipeline(
        source: Bitmap,
        params: PhotoEditParams,
        maskResult: SubjectMaskResult?,
        customBgBitmap: Bitmap?,
        applyColorFilter: Boolean
    ): Bitmap {
        val w = source.width
        val h = source.height
        val alignedMask = maskResult?.let {
            if (it.width == w && it.height == h) it.mask
            else SubjectMaskExtractor.resizeMask(it.mask, it.width, it.height, w, h)
        }

        var working = if (params.eraserStrokes.isNotEmpty()) {
            applyObjectEraserInpaint(source, params.eraserStrokes)
        } else {
            source
        }

        if (params.backgroundMode != BackgroundReplaceMode.ORIGINAL && alignedMask != null) {
            val composited = compositeBackground(
                source = working,
                mask = alignedMask,
                mode = params.backgroundMode,
                customBg = customBgBitmap,
                threshold = params.subjectThreshold,
                feather = params.edgeFeather
            )
            if (working !== source) working.recycle()
            working = composited
        }

        if (params.motionBlurMode != MotionBlurMode.NONE && params.motionBlurIntensity > 0.02f) {
            val blurred = applyMotionBlur(
                source = working,
                mode = params.motionBlurMode,
                intensity = params.motionBlurIntensity,
                angleDeg = params.motionBlurAngle,
                mask = alignedMask,
                threshold = params.subjectThreshold,
                feather = params.edgeFeather
            )
            if (working !== source) working.recycle()
            working = blurred
        }

        val needsToneOrSharpen = params.sharpness > 0.02f ||
            params.denoiseStrength > 0.02f ||
            params.highlightProtection > 0.02f

        if (needsToneOrSharpen) {
            val enhanced = applyHighlightSafeToneAndSharpen(
                source = working,
                brightness = params.brightness,
                highlights = params.highlights,
                highlightProtection = params.highlightProtection,
                denoiseStrength = params.denoiseStrength,
                sharpness = params.sharpness
            )
            if (working !== source) working.recycle()
            working = enhanced
        }

        if (!applyColorFilter) return working

        val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        val matrix = buildCombinedColorMatrix(
            params = params,
            // If highlightProtection handled brightness/highlights in floating-point shoulder curve, don't linear-clip again
            includeExposureInMatrix = params.highlightProtection <= 0.02f
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(working, 0f, 0f, paint)
        if (working !== source) working.recycle()
        return outBitmap
    }

    /**
     * 1. Filmic shadow lift + highlight shoulder roll-off (brightens dark areas cleanly without blowing out brights)
     * 2. Edge-preserving shadow denoise (prevents grain/speckles "bintik" after brightening)
     * 3. Noise-coring Unsharp Mask sharpening (crisp edges without speckled artifacts)
     */
    /**
     * Clean-room Object Eraser using outward-to-inward multi-pass neighbor diffusion inpainting.
     */
    private fun applyObjectEraserInpaint(
        source: Bitmap,
        strokes: List<EraserStroke>
    ): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 4 || h < 4 || strokes.isEmpty()) return source

        val mask = BooleanArray(w * h)
        val minDim = min(w, h).toFloat()

        for (stroke in strokes) {
            val radiusPx = (stroke.radiusNorm * minDim).coerceAtLeast(4f)
            val rSq = radiusPx * radiusPx
            val rCeil = radiusPx.toInt() + 1
            for (pt in stroke.points) {
                val cx = (pt.first.coerceIn(0f, 1f) * (w - 1)).roundToInt()
                val cy = (pt.second.coerceIn(0f, 1f) * (h - 1)).roundToInt()
                val y0 = (cy - rCeil).coerceAtLeast(0)
                val y1 = (cy + rCeil).coerceAtMost(h - 1)
                val x0 = (cx - rCeil).coerceAtLeast(0)
                val x1 = (cx + rCeil).coerceAtMost(w - 1)
                for (y in y0..y1) {
                    val dy = (y - cy).toFloat()
                    for (x in x0..x1) {
                        val dx = (x - cx).toFloat()
                        if (dx * dx + dy * dy <= rSq) {
                            mask[y * w + x] = true
                        }
                    }
                }
            }
        }

        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val filled = mask.copyOf()
        val frontier = ArrayList<Int>(1024)

        // Iteratively peel boundary pixels of the masked region and fill from known neighbors
        var passes = 0
        val maxPasses = (minDim * 0.25f).toInt().coerceIn(16, 140)
        while (passes < maxPasses) {
            frontier.clear()
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    if (filled[idx]) {
                        if (!filled[idx - 1] || !filled[idx + 1] || !filled[idx - w] || !filled[idx + w]) {
                            frontier.add(idx)
                        }
                    }
                }
            }
            if (frontier.isEmpty()) break

            for (idx in frontier) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                val nOffsets = intArrayOf(-1, 1, -w, w, -w - 1, -w + 1, w - 1, w + 1)
                for (off in nOffsets) {
                    val nIdx = idx + off
                    if (nIdx in pixels.indices && !filled[nIdx]) {
                        val p = pixels[nIdx]
                        rSum += (p shr 16) and 0xFF
                        gSum += (p shr 8) and 0xFF
                        bSum += p and 0xFF
                        count++
                    }
                }
                if (count > 0) {
                    val nr = (rSum / count).coerceIn(0, 255)
                    val ng = (gSum / count).coerceIn(0, 255)
                    val nb = (bSum / count).coerceIn(0, 255)
                    pixels[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
            for (idx in frontier) {
                filled[idx] = false
            }
            passes++
        }

        // Light 3x3 smoothing only on masked pixels to blend seams
        val smoothed = pixels.copyOf()
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                if (mask[idx]) {
                    var rSum = 0
                    var gSum = 0
                    var bSum = 0
                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            val p = pixels[idx + dy * w + dx]
                            rSum += (p shr 16) and 0xFF
                            gSum += (p shr 8) and 0xFF
                            bSum += p and 0xFF
                        }
                    }
                    smoothed[idx] = (0xFF shl 24) or
                        ((rSum / 9) shl 16) or
                        ((gSum / 9) shl 8) or
                        (bSum / 9)
                }
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(smoothed, 0, w, 0, 0, w, h)
        }
    }

    private fun applyHighlightSafeToneAndSharpen(
        source: Bitmap,
        brightness: Float,
        highlights: Float,
        highlightProtection: Float,
        denoiseStrength: Float,
        sharpness: Float
    ): Bitmap {
        val w = source.width
        val h = source.height
        val total = w * h
        var pixels = IntArray(total)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        // Stage A: Highlight-safe filmic shadow lift & shoulder compression
        if (highlightProtection > 0.02f) {
            val liftStrength = brightness.coerceAtLeast(-0.35f)
            val shoulderK = (highlightProtection * 2.2f).coerceIn(0f, 3.0f)
            val hlAdjust = highlights
            for (i in 0 until total) {
                val p = pixels[i]
                val r = ((p shr 16) and 0xFF) / 255f
                val g = ((p shr 8) and 0xFF) / 255f
                val b = (p and 0xFF) / 255f
                val lum = (0.299f * r + 0.587f * g + 0.114f * b).coerceIn(0.001f, 1f)

                var targetLum = lum
                if (liftStrength > 0.005f) {
                    // Shadows get smooth boost while already-bright regions (>0.78) taper to 0 lift
                    val shadowMask = (1f - lum).pow(1.45f)
                    targetLum += liftStrength * 1.38f * shadowMask
                } else if (liftStrength < -0.005f) {
                    targetLum += liftStrength * 0.9f
                }

                // Highlight trim & smooth shoulder compression above 0.72
                if (targetLum > 0.65f && hlAdjust < 0f) {
                    val hiMask = ((targetLum - 0.65f) / 0.35f).coerceIn(0f, 1f)
                    targetLum += hlAdjust * 0.32f * hiMask
                }
                if (targetLum > 0.72f && shoulderK > 0.02f) {
                    val excess = targetLum - 0.72f
                    val maxSpan = 0.28f
                    targetLum = 0.72f + (excess / (1f + shoulderK * (excess / maxSpan)))
                }

                targetLum = targetLum.coerceIn(0f, 0.992f)
                val ratio = (targetLum / lum).coerceIn(0.35f, 3.2f)
                // Gently preserve color without clipping single channels
                val maxCh = maxOf(r * ratio, g * ratio, b * ratio)
                val safeScale = if (maxCh > 1f) ratio / (0.35f + 0.65f * maxCh) else ratio

                val nr = ((r * safeScale) * 255f).roundToInt().coerceIn(0, 255)
                val ng = ((g * safeScale) * 255f).roundToInt().coerceIn(0, 255)
                val nb = ((b * safeScale) * 255f).roundToInt().coerceIn(0, 255)
                pixels[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }

        // Stage B: Edge-preserving 3x3 spatial denoise ("anti-bintik") strongest in shadows/flat zones
        if (denoiseStrength > 0.02f && w >= 3 && h >= 3) {
            val denoised = IntArray(total)
            pixels.copyInto(denoised)
            val edgeDiffThreshold = (20 + (denoiseStrength * 26f).roundToInt()).coerceIn(18, 52)
            val blendWeightMax = (0.38f + denoiseStrength * 0.45f).coerceIn(0.2f, 0.85f)

            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    val c = pixels[idx]
                    val cr = (c shr 16) and 0xFF
                    val cg = (c shr 8) and 0xFF
                    val cb = c and 0xFF
                    val cLum = (cr * 77 + cg * 150 + cb * 29) shr 8

                    var sumR = cr * 2
                    var sumG = cg * 2
                    var sumB = cb * 2
                    var weightSum = 2

                    for (dy in -1..1) {
                        val nRow = (y + dy) * w
                        for (dx in -1..1) {
                            if (dx == 0 && dy == 0) continue
                            val np = pixels[nRow + x + dx]
                            val nr = (np shr 16) and 0xFF
                            val ng = (np shr 8) and 0xFF
                            val nb = np and 0xFF
                            val nLum = (nr * 77 + ng * 150 + nb * 29) shr 8
                            if (abs(nLum - cLum) <= edgeDiffThreshold) {
                                sumR += nr
                                sumG += ng
                                sumB += nb
                                weightSum++
                            }
                        }
                    }

                    if (weightSum > 2) {
                        // Shadows receive stronger smoothing than bright sunlit textures
                        val shadowBoost = if (cLum < 120) 1f else 0.55f
                        val alpha = (blendWeightMax * shadowBoost).coerceIn(0f, 0.85f)
                        val avgR = sumR.toFloat() / weightSum
                        val avgG = sumG.toFloat() / weightSum
                        val avgB = sumB.toFloat() / weightSum
                        val outR = (cr * (1f - alpha) + avgR * alpha).roundToInt().coerceIn(0, 255)
                        val outG = (cg * (1f - alpha) + avgG * alpha).roundToInt().coerceIn(0, 255)
                        val outB = (cb * (1f - alpha) + avgB * alpha).roundToInt().coerceIn(0, 255)
                        denoised[idx] = (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
                    }
                }
            }
            pixels = denoised
        }

        // Stage C: Thresholded Unsharp Mask (edges sharpened cleanly without speckling flat noise)
        if (sharpness > 0.02f && w >= 3 && h >= 3) {
            val luma = FloatArray(total)
            for (i in 0 until total) {
                val p = pixels[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                luma[i] = 0.299f * r + 0.587f * g + 0.114f * b
            }

            val sharpened = IntArray(total)
            pixels.copyInto(sharpened)
            val amount = (sharpness * 1.75f).coerceIn(0f, 1.9f)
            // Higher coring threshold when denoise was active so sensor speckles aren't sharpened back
            val coringMin = 3.5f + denoiseStrength * 9.5f

            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    val centerL = luma[idx]
                    val blurL = (
                        centerL * 4f +
                            (luma[idx - 1] + luma[idx + 1] + luma[idx - w] + luma[idx + w]) * 2f +
                            (luma[idx - w - 1] + luma[idx - w + 1] + luma[idx + w - 1] + luma[idx + w + 1])
                        ) / 16f

                    val diff = centerL - blurL
                    val absDiff = abs(diff)
                    if (absDiff <= coringMin) continue

                    val gate = ((absDiff - coringMin) / (coringMin * 1.4f)).coerceIn(0f, 1f)
                    val delta = (diff * amount * gate).coerceIn(-46f, 46f)

                    val p = pixels[idx]
                    val nr = (((p shr 16) and 0xFF) + delta).roundToInt().coerceIn(0, 255)
                    val ng = (((p shr 8) and 0xFF) + delta).roundToInt().coerceIn(0, 255)
                    val nb = ((p and 0xFF) + delta).roundToInt().coerceIn(0, 255)
                    sharpened[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
            pixels = sharpened
        }

        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun compositeBackground(
        source: Bitmap,
        mask: FloatArray,
        mode: BackgroundReplaceMode,
        customBg: Bitmap?,
        threshold: Float,
        feather: Float
    ): Bitmap {
        val w = source.width
        val h = source.height
        val fgPixels = IntArray(w * h)
        source.getPixels(fgPixels, 0, w, 0, 0, w, h)

        val bgBitmap = createBackgroundBitmap(source, mode, customBg)
        val bgPixels = IntArray(w * h)
        bgBitmap.getPixels(bgPixels, 0, w, 0, 0, w, h)
        if (bgBitmap !== source) bgBitmap.recycle()

        val outPixels = IntArray(w * h)
        val low = (threshold - feather).coerceIn(0f, 0.98f)
        val high = (threshold + feather).coerceIn(low + 0.02f, 1f)
        val span = high - low

        for (i in fgPixels.indices) {
            val conf = mask[i]
            val alpha = when {
                conf <= low -> 0f
                conf >= high -> 1f
                else -> {
                    val t = (conf - low) / span
                    t * t * (3f - 2f * t)
                }
            }
            if (alpha >= 0.995f) {
                outPixels[i] = fgPixels[i]
            } else if (alpha <= 0.005f) {
                outPixels[i] = bgPixels[i]
            } else {
                val fg = fgPixels[i]
                val bg = bgPixels[i]
                val inv = 1f - alpha
                val r = (Color.red(fg) * alpha + Color.red(bg) * inv).roundToInt().coerceIn(0, 255)
                val g = (Color.green(fg) * alpha + Color.green(bg) * inv).roundToInt().coerceIn(0, 255)
                val b = (Color.blue(fg) * alpha + Color.blue(bg) * inv).roundToInt().coerceIn(0, 255)
                outPixels[i] = Color.argb(255, r, g, b)
            }
        }

        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun createBackgroundBitmap(
        source: Bitmap,
        mode: BackgroundReplaceMode,
        customBg: Bitmap?
    ): Bitmap {
        val w = source.width
        val h = source.height

        if (mode == BackgroundReplaceMode.BLUR_BOKEH) {
            return fastBoxBlur(source, radius = (minOf(w, h) * 0.028f).roundToInt().coerceIn(8, 28))
        }

        val bg = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bg)

        when (mode) {
            BackgroundReplaceMode.STUDIO_WHITE -> canvas.drawColor(Color.WHITE)
            BackgroundReplaceMode.AMOLED_BLACK -> canvas.drawColor(Color.parseColor("#0A0C12"))
            BackgroundReplaceMode.GRADIENT_OCEAN -> {
                val paint = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        intArrayOf(
                            Color.parseColor("#0A3D91"),
                            Color.parseColor("#0381FE"),
                            Color.parseColor("#6CE5E8")
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            BackgroundReplaceMode.GRADIENT_SUNSET -> {
                val paint = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        intArrayOf(
                            Color.parseColor("#FF5F6D"),
                            Color.parseColor("#FFC371"),
                            Color.parseColor("#5C258D")
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            BackgroundReplaceMode.GRADIENT_NEON -> {
                val paint = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        intArrayOf(
                            Color.parseColor("#0F0C29"),
                            Color.parseColor("#512DA8"),
                            Color.parseColor("#FF2E93")
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            BackgroundReplaceMode.CUSTOM_PHOTO -> {
                if (customBg != null) {
                    val scale = maxOf(w.toFloat() / customBg.width, h.toFloat() / customBg.height)
                    val drawW = customBg.width * scale
                    val drawH = customBg.height * scale
                    val left = (w - drawW) / 2f
                    val top = (h - drawH) / 2f
                    val matrix = Matrix().apply {
                        postScale(scale, scale)
                        postTranslate(left, top)
                    }
                    canvas.drawBitmap(customBg, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
                } else {
                    canvas.drawColor(Color.parseColor("#161B26"))
                }
            }
            else -> canvas.drawBitmap(source, 0f, 0f, null)
        }
        return bg
    }

    private fun applyMotionBlur(
        source: Bitmap,
        mode: MotionBlurMode,
        intensity: Float,
        angleDeg: Float,
        mask: FloatArray?,
        threshold: Float,
        feather: Float
    ): Bitmap {
        val w = source.width
        val h = source.height
        val src = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)

        when (mode) {
            MotionBlurMode.NONE -> return source
            MotionBlurMode.LINEAR -> {
                applyDirectionalBlurPass(src, out, w, h, intensity, angleDeg)
            }
            MotionBlurMode.SUBJECT_BG -> {
                val blurred = IntArray(w * h)
                applyDirectionalBlurPass(src, blurred, w, h, intensity, angleDeg)
                if (mask == null) {
                    return Bitmap.createBitmap(blurred, w, h, Bitmap.Config.ARGB_8888)
                }
                val low = (threshold - feather).coerceIn(0f, 0.98f)
                val high = (threshold + feather).coerceIn(low + 0.02f, 1f)
                val span = high - low
                for (i in src.indices) {
                    val conf = mask[i]
                    val fgAlpha = when {
                        conf <= low -> 0f
                        conf >= high -> 1f
                        else -> {
                            val t = (conf - low) / span
                            t * t * (3f - 2f * t)
                        }
                    }
                    val inv = 1f - fgAlpha
                    val f = src[i]
                    val b = blurred[i]
                    val r = (Color.red(f) * fgAlpha + Color.red(b) * inv).roundToInt().coerceIn(0, 255)
                    val g = (Color.green(f) * fgAlpha + Color.green(b) * inv).roundToInt().coerceIn(0, 255)
                    val bl = (Color.blue(f) * fgAlpha + Color.blue(b) * inv).roundToInt().coerceIn(0, 255)
                    out[i] = Color.argb(255, r, g, bl)
                }
            }
            MotionBlurMode.RADIAL_ZOOM -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val maxDist = hypot(cx, cy).coerceAtLeast(1f)
                val strength = (0.04f + intensity * 0.22f)
                val samples = 11

                for (y in 0 until h) {
                    val dy = y - cy
                    for (x in 0 until w) {
                        val dx = x - cx
                        val distNorm = (hypot(dx, dy) / maxDist).coerceIn(0f, 1f)
                        if (distNorm < 0.14f) {
                            out[y * w + x] = src[y * w + x]
                            continue
                        }
                        val zoomFactor = ((distNorm - 0.14f) / 0.86f) * strength
                        var sumR = 0
                        var sumG = 0
                        var sumB = 0
                        for (s in 0 until samples) {
                            val t = s.toFloat() / (samples - 1).toFloat()
                            val scale = 1f - t * zoomFactor
                            val sx = (cx + dx * scale).roundToInt().coerceIn(0, w - 1)
                            val sy = (cy + dy * scale).roundToInt().coerceIn(0, h - 1)
                            val p = src[sy * w + sx]
                            sumR += (p shr 16) and 0xFF
                            sumG += (p shr 8) and 0xFF
                            sumB += p and 0xFF
                        }
                        out[y * w + x] = (0xFF shl 24) or
                            ((sumR / samples) shl 16) or
                            ((sumG / samples) shl 8) or
                            (sumB / samples)
                    }
                }
            }
        }

        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyDirectionalBlurPass(
        src: IntArray,
        out: IntArray,
        w: Int,
        h: Int,
        intensity: Float,
        angleDeg: Float
    ) {
        val maxRadius = (minOf(w, h) * 0.06f).coerceIn(14f, 52f)
        val radius = (intensity * maxRadius).coerceAtLeast(2f)
        val rad = angleDeg * (PI / 180.0)
        val dirX = cos(rad).toFloat()
        val dirY = sin(rad).toFloat()

        val halfSamples = 8
        val sampleCount = halfSamples * 2 + 1
        val offsetsX = IntArray(sampleCount)
        val offsetsY = IntArray(sampleCount)
        for (i in -halfSamples..halfSamples) {
            val step = (i.toFloat() / halfSamples.toFloat()) * radius
            offsetsX[i + halfSamples] = (dirX * step).roundToInt()
            offsetsY[i + halfSamples] = (dirY * step).roundToInt()
        }

        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (s in 0 until sampleCount) {
                    val sx = (x + offsetsX[s]).coerceIn(0, w - 1)
                    val sy = (y + offsetsY[s]).coerceIn(0, h - 1)
                    val p = src[sy * w + sx]
                    sumR += (p shr 16) and 0xFF
                    sumG += (p shr 8) and 0xFF
                    sumB += p and 0xFF
                }
                out[rowOffset + x] = (0xFF shl 24) or
                    ((sumR / sampleCount) shl 16) or
                    ((sumG / sampleCount) shl 8) or
                    (sumB / sampleCount)
            }
        }
    }

    private fun fastBoxBlur(source: Bitmap, radius: Int): Bitmap {
        val w = source.width
        val h = source.height
        val src = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)
        val temp = IntArray(w * h)
        val out = IntArray(w * h)
        val div = radius * 2 + 1

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (k in -radius..radius) {
                    val sx = (x + k).coerceIn(0, w - 1)
                    val p = src[row + sx]
                    sumR += (p shr 16) and 0xFF
                    sumG += (p shr 8) and 0xFF
                    sumB += p and 0xFF
                }
                temp[row + x] = (0xFF shl 24) or ((sumR / div) shl 16) or ((sumG / div) shl 8) or (sumB / div)
            }
        }

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (k in -radius..radius) {
                    val sy = (y + k).coerceIn(0, h - 1)
                    val p = temp[sy * w + x]
                    sumR += (p shr 16) and 0xFF
                    sumG += (p shr 8) and 0xFF
                    sumB += p and 0xFF
                }
                out[row + x] = (0xFF shl 24) or ((sumR / div) shl 16) or ((sumG / div) shl 8) or (sumB / div)
            }
        }

        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun applyAspectCrop(src: Bitmap, ratioMode: CropAspectRatio): Bitmap {
        val targetRatio = ratioMode.ratio ?: return src
        val currentRatio = src.width.toFloat() / src.height.toFloat()
        if (abs(currentRatio - targetRatio) < 0.01f) return src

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

    fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxDim || (bounds.outHeight / sampleSize) > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        }.getOrNull()
    }
}
