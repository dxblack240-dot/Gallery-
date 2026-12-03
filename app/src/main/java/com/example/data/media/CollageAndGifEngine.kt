package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.roundToInt

enum class CollageLayoutMode(val label: String) {
    GRID_AUTO("Kolase Grid"),
    STITCH_HORIZONTAL("Gabung Horizontal"),
    STITCH_VERTICAL("Gabung Vertikal")
}

object CollageAndGifEngine {

    suspend fun createCollageOrStitch(
        context: Context,
        sourceUris: List<Uri>,
        layoutMode: CollageLayoutMode,
        spacingPx: Int = 16,
        cornerRadiusPx: Float = 24f,
        bgColorArgb: Int = Color.parseColor("#11131A")
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            require(sourceUris.size >= 2) { "Pilih minimal 2 foto untuk digabungkan." }
            val limited = sourceUris.take(9)
            val bitmaps = limited.mapNotNull { PhotoEditorEngine.decodeScaledBitmap(context, it, maxDim = 1080) }
            require(bitmaps.size >= 2) { "Gagal memuat minimal 2 foto untuk kolase." }

            val outBitmap: Bitmap
            try {
                outBitmap = when (layoutMode) {
                    CollageLayoutMode.STITCH_HORIZONTAL -> renderHorizontalStitch(bitmaps, spacingPx, cornerRadiusPx, bgColorArgb)
                    CollageLayoutMode.STITCH_VERTICAL -> renderVerticalStitch(bitmaps, spacingPx, cornerRadiusPx, bgColorArgb)
                    CollageLayoutMode.GRID_AUTO -> renderGridCollage(bitmaps, spacingPx, cornerRadiusPx, bgColorArgb)
                }
            } finally {
                bitmaps.forEach { it.recycle() }
            }

            val dir = File(context.filesDir, "gallery_media").apply { mkdirs() }
            val prefix = if (layoutMode == CollageLayoutMode.GRID_AUTO) "Kolase" else "Gabung"
            val outFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                outBitmap.compress(Bitmap.CompressFormat.JPEG, 93, fos)
            }
            outBitmap.recycle()
            Uri.fromFile(outFile)
        }
    }

    private fun renderGridCollage(
        bitmaps: List<Bitmap>,
        spacing: Int,
        cornerRadius: Float,
        bgColor: Int
    ): Bitmap {
        val canvasW = 1600
        val count = bitmaps.size
        val cols = when {
            count <= 2 -> 2
            count <= 4 -> 2
            else -> 3
        }
        val rows = (count + cols - 1) / cols
        val cellW = (canvasW - spacing * (cols + 1)) / cols
        val cellH = if (count == 2) (cellW * 1.25f).roundToInt() else cellW
        val canvasH = spacing * (rows + 1) + cellH * rows

        val out = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(bgColor)

        bitmaps.forEachIndexed { idx, bmp ->
            val r = idx / cols
            val c = idx % cols
            val isLastRowPartial = (r == rows - 1) && (count % cols != 0)
            val actualW = if (isLastRowPartial && c == 0 && (count % cols == 1)) {
                canvasW - spacing * 2
            } else {
                cellW
            }
            val left = (spacing + c * (cellW + spacing)).toFloat()
            val top = (spacing + r * (cellH + spacing)).toFloat()
            val rect = RectF(left, top, left + actualW, top + cellH)
            drawCenterCroppedRounded(canvas, bmp, rect, cornerRadius)
        }
        return out
    }

    private fun renderHorizontalStitch(
        bitmaps: List<Bitmap>,
        spacing: Int,
        cornerRadius: Float,
        bgColor: Int
    ): Bitmap {
        val targetH = 1200
        val widths = bitmaps.map { ((it.width.toFloat() / it.height.coerceAtLeast(1)) * targetH).roundToInt().coerceIn(320, 1800) }
        val totalW = widths.sum() + spacing * (bitmaps.size + 1)
        val totalH = targetH + spacing * 2

        val out = Bitmap.createBitmap(totalW.coerceAtMost(4800), totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(bgColor)

        var xCursor = spacing.toFloat()
        bitmaps.forEachIndexed { i, bmp ->
            val w = widths[i].toFloat()
            val rect = RectF(xCursor, spacing.toFloat(), xCursor + w, (spacing + targetH).toFloat())
            drawCenterCroppedRounded(canvas, bmp, rect, cornerRadius)
            xCursor += w + spacing
        }
        return out
    }

    private fun renderVerticalStitch(
        bitmaps: List<Bitmap>,
        spacing: Int,
        cornerRadius: Float,
        bgColor: Int
    ): Bitmap {
        val targetW = 1200
        val heights = bitmaps.map { ((it.height.toFloat() / it.width.coerceAtLeast(1)) * targetW).roundToInt().coerceIn(320, 2200) }
        val totalW = targetW + spacing * 2
        val totalH = heights.sum() + spacing * (bitmaps.size + 1)

        val out = Bitmap.createBitmap(totalW, totalH.coerceAtMost(6000), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(bgColor)

        var yCursor = spacing.toFloat()
        bitmaps.forEachIndexed { i, bmp ->
            val h = heights[i].toFloat()
            val rect = RectF(spacing.toFloat(), yCursor, (spacing + targetW).toFloat(), yCursor + h)
            drawCenterCroppedRounded(canvas, bmp, rect, cornerRadius)
            yCursor += h + spacing
        }
        return out
    }

    private fun drawCenterCroppedRounded(
        canvas: Canvas,
        bmp: Bitmap,
        dst: RectF,
        cornerRadius: Float
    ) {
        canvas.save()
        val path = Path().apply {
            addRoundRect(dst, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.clipPath(path)

        val dstAspect = dst.width() / dst.height().coerceAtLeast(1f)
        val srcAspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
        val srcRect = if (srcAspect > dstAspect) {
            val cropW = (bmp.height * dstAspect).roundToInt().coerceAtMost(bmp.width)
            val left = (bmp.width - cropW) / 2
            Rect(left, 0, left + cropW, bmp.height)
        } else {
            val cropH = (bmp.width / dstAspect).roundToInt().coerceAtMost(bmp.height)
            val top = (bmp.height - cropH) / 2
            Rect(0, top, bmp.width, top + cropH)
        }
        canvas.drawBitmap(bmp, srcRect, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
    }

    suspend fun createAnimatedGif(
        context: Context,
        sourceUris: List<Uri>,
        frameDelayMs: Int = 500,
        targetSizePx: Int = 480
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            require(sourceUris.size >= 2) { "Pilih minimal 2 foto untuk membuat GIF." }
            val frames = sourceUris.take(24).mapNotNull { uri ->
                val raw = PhotoEditorEngine.decodeScaledBitmap(context, uri, maxDim = targetSizePx) ?: return@mapNotNull null
                val square = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(square)
                canvas.drawColor(Color.BLACK)
                drawCenterCroppedRounded(canvas, raw, RectF(0f, 0f, targetSizePx.toFloat(), targetSizePx.toFloat()), 0f)
                raw.recycle()
                square
            }
            require(frames.size >= 2) { "Gagal memuat frame foto untuk GIF." }

            val dir = File(context.filesDir, "gallery_media").apply { mkdirs() }
            val outFile = File(dir, "GIF_${System.currentTimeMillis()}.gif")
            try {
                FileOutputStream(outFile).use { fos ->
                    SimpleGif89aEncoder.encode(
                        frames = frames,
                        delayMs = frameDelayMs,
                        output = fos
                    )
                }
            } finally {
                frames.forEach { it.recycle() }
            }
            Uri.fromFile(outFile)
        }
    }
}

/**
 * Pure Kotlin GIF89a encoder with 6-6-6 web-safe 216-color + grayscale palette and LZW compression.
 */
private object SimpleGif89aEncoder {

    private val globalPalette = ByteArray(256 * 3).apply {
        var idx = 0
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    this[idx++] = (r * 51).toByte()
                    this[idx++] = (g * 51).toByte()
                    this[idx++] = (b * 51).toByte()
                }
            }
        }
        // Fill remaining 40 slots with smooth grays
        for (i in 0 until 40) {
            val v = ((i * 255) / 39).toByte()
            this[idx++] = v
            this[idx++] = v
            this[idx++] = v
        }
    }

    fun encode(frames: List<Bitmap>, delayMs: Int, output: OutputStream) {
        val w = frames.first().width
        val h = frames.first().height
        val delayCs = (delayMs / 10).coerceIn(2, 500)

        // Header GIF89a
        output.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShort(output, w)
        writeShort(output, h)
        // GCT flag = 1, Color res = 7, Sort = 0, GCT size = 7 (256 colors) -> 0xF7
        output.write(0xF7)
        output.write(0) // Background color index
        output.write(0) // Pixel aspect ratio
        output.write(globalPalette)

        // Netscape 2.0 infinite loop extension
        output.write(0x21)
        output.write(0xFF)
        output.write(11)
        output.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        output.write(3)
        output.write(1)
        writeShort(output, 0) // loop forever
        output.write(0)

        val pixels = IntArray(w * h)
        val indices = ByteArray(w * h)

        frames.forEach { frame ->
            frame.getPixels(pixels, 0, w, 0, 0, w, h)
            for (i in pixels.indices) {
                val c = pixels[i]
                val r = ((Color.red(c) + 25) / 51).coerceIn(0, 5)
                val g = ((Color.green(c) + 25) / 51).coerceIn(0, 5)
                val b = ((Color.blue(c) + 25) / 51).coerceIn(0, 5)
                indices[i] = (r * 36 + g * 6 + b).toByte()
            }

            // Graphic Control Extension
            output.write(0x21)
            output.write(0xF9)
            output.write(4)
            output.write(0) // disposal=0
            writeShort(output, delayCs)
            output.write(0) // transparent index
            output.write(0)

            // Image Descriptor
            output.write(0x2C)
            writeShort(output, 0)
            writeShort(output, 0)
            writeShort(output, w)
            writeShort(output, h)
            output.write(0) // No local color table

            // LZW Image Data (minimum code size = 8)
            output.write(8)
            writeLzwPixels(indices, output)
            output.write(0) // Block terminator
        }

        // Trailer
        output.write(0x3B)
        output.flush()
    }

    private fun writeLzwPixels(indices: ByteArray, output: OutputStream) {
        val clearCode = 256
        val eoiCode = 257
        val maxTableSize = 4096

        val blockBuffer = ByteArrayOutputStream()
        var bitBuf = 0
        var bitCount = 0

        fun emitBits(code: Int, size: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += size
            while (bitCount >= 8) {
                blockBuffer.write(bitBuf and 0xFF)
                bitBuf = bitBuf ushr 8
                bitCount -= 8
                if (blockBuffer.size() == 255) {
                    output.write(255)
                    output.write(blockBuffer.toByteArray())
                    blockBuffer.reset()
                }
            }
        }

        val dict = HashMap<Int, Int>(4096)
        var nextCode = 258
        var codeSize = 9

        fun resetDict() {
            dict.clear()
            nextCode = 258
            codeSize = 9
        }

        emitBits(clearCode, codeSize)
        var prefix = indices[0].toInt() and 0xFF

        for (i in 1 until indices.size) {
            val k = indices[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            val existing = dict[key]
            if (existing != null) {
                prefix = existing
            } else {
                emitBits(prefix, codeSize)
                if (nextCode < maxTableSize) {
                    dict[key] = nextCode++
                    if (nextCode > (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                } else {
                    emitBits(clearCode, codeSize)
                    resetDict()
                }
                prefix = k
            }
        }

        emitBits(prefix, codeSize)
        emitBits(eoiCode, codeSize)
        if (bitCount > 0) {
            blockBuffer.write(bitBuf and 0xFF)
        }
        if (blockBuffer.size() > 0) {
            output.write(blockBuffer.size())
            output.write(blockBuffer.toByteArray())
        }
    }

    private fun writeShort(output: OutputStream, value: Int) {
        output.write(value and 0xFF)
        output.write((value ushr 8) and 0xFF)
    }
}
