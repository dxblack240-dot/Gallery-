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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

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

data class DrawStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<Pair<Float, Float>>, // Normalized 0f..1f coordinates
    val colorArgb: Int,
    val strokeWidthNorm: Float = 0.018f,
    val isMosaic: Boolean = false
)

data class TextOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val colorArgb: Int = Color.WHITE,
    val scale: Float = 1f
)

data class StickerOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val emoji: String? = null,
    val customImageUri: String? = null,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val scale: Float = 1f
)

data class PhotoEditParams(
    val brightness: Float = 0f,     // -0.5f .. +0.5f
    val contrast: Float = 1f,       // 0.5f .. 1.8f
    val saturation: Float = 1f,     // 0f .. 2f
    val warmth: Float = 0f,         // -0.4f .. +0.4f
    val highlights: Float = 0f,     // -0.35f .. +0.35f
    val vignette: Float = 0f,       // 0f .. 0.75f
    val rotationDegrees: Int = 0,   // 0, 90, 180, 270
    val straightenDegrees: Float = 0f, // -45f .. +45f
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
    val stickerOverlays: List<StickerOverlayItem> = emptyList()
) {
    val requiresMask: Boolean
        get() = backgroundMode != BackgroundReplaceMode.ORIGINAL ||
            motionBlurMode == MotionBlurMode.SUBJECT_BG

    val hasPixelPipelineEffects: Boolean
        get() = motionBlurMode != MotionBlurMode.NONE ||
            backgroundMode != BackgroundReplaceMode.ORIGINAL
}

object PhotoEditorEngine {

    fun buildCombinedColorMatrix(params: PhotoEditParams): ColorMatrix {
        val result = ColorMatrix()

        when (params.filterPreset) {
            PhotoFilterPreset.ORIGINAL -> Unit
            PhotoFilterPreset.VIVID -> {
                result.postConcat(ColorMatrix().apply { setSaturation(1.38f) })
                result.postConcat(contrastMatrix(1.12f))
            }
            PhotoFilterPreset.WARM -> result.postConcat(warmthMatrix(0.18f))
            PhotoFilterPreset.COOL -> result.postConcat(warmthMatrix(-0.18f))
            PhotoFilterPreset.MONO -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0f) })
                result.postConcat(contrastMatrix(1.15f))
            }
            PhotoFilterPreset.CINEMATIC -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0.85f) })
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

        if (params.saturation != 1f) {
            result.postConcat(ColorMatrix().apply { setSaturation(params.saturation) })
        }
        if (params.contrast != 1f) {
            result.postConcat(contrastMatrix(params.contrast))
        }
        val combinedBrightness = (params.brightness + params.highlights * 0.45f).coerceIn(-0.6f, 0.6f)
        if (combinedBrightness != 0f) {
            val shift = combinedBrightness * 255f
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, shift,
                        0f, 1f, 0f, 0f, shift,
                        0f, 0f, 1f, 0f, shift,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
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
    ): Bitmap = withContext(Dispatchers.Default) {
        applyPixelPipeline(
            source = baseBitmap,
            params = params,
            maskResult = maskResult,
            customBgBitmap = customBackgroundBitmap,
            applyColorFilter = true
        )
    }

    suspend fun renderAndSaveCopy(
        context: Context,
        sourceUri: Uri,
        params: PhotoEditParams,
        originalName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val decodeMax = if (params.hasPixelPipelineEffects) 1600 else 2560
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
                SubjectMaskExtractor.extractMask(cropped)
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

            // Bake vignette, coretan, blur/mosaic strokes, texts, and emoji/custom stickers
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

        // 1. Vignette overlay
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

        // 2. Mosaic / Blur strokes + Freehand Coretan strokes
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

        // 3. Emoji & Custom Manual Stickers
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

        // 4. Text Overlays
        params.textOverlays.forEach { txt ->
            val cx = txt.xNorm * w
            val cy = txt.yNorm * h
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = txt.colorArgb
                textSize = (minDim * 0.065f * txt.scale).coerceAtLeast(24f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                setShadowLayer(8f, 0f, 3f, Color.argb(180, 0, 0, 0))
            }
            val fm = textPaint.fontMetrics
            val baselineY = cy - (fm.ascent + fm.descent) / 2f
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

        var working = if (params.backgroundMode != BackgroundReplaceMode.ORIGINAL && alignedMask != null) {
            compositeBackground(
                source = source,
                mask = alignedMask,
                mode = params.backgroundMode,
                customBg = customBgBitmap,
                threshold = params.subjectThreshold,
                feather = params.edgeFeather
            )
        } else {
            source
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

        if (!applyColorFilter) return working

        val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildCombinedColorMatrix(params))
        }
        canvas.drawBitmap(working, 0f, 0f, paint)
        if (working !== source) working.recycle()
        return outBitmap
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
