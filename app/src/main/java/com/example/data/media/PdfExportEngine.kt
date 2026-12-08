package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Clean-room multi-page PDF exporter using Android's native PdfDocument API.
 * Downsamples large photos before drawing to keep peak heap low on mobile devices.
 */
object PdfExportEngine {

    private const val PAGE_WIDTH_PT = 595   // A4 width at 72 DPI
    private const val PAGE_HEIGHT_PT = 842  // A4 height at 72 DPI
    private const val PAGE_MARGIN_PT = 24f

    suspend fun exportImagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        targetPdfUri: Uri,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(imageUris.isNotEmpty()) { "Pilih minimal satu foto untuk diekspor ke PDF." }
            val pdfDoc = PdfDocument()
            val bgPaint = Paint().apply { color = Color.WHITE }
            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            var exportedPages = 0

            try {
                imageUris.forEachIndexed { index, uri ->
                    val bitmap = decodeSampledBitmap(context, uri, maxDim = 1600) ?: return@forEachIndexed
                    try {
                        val pageInfo = PdfDocument.PageInfo.Builder(
                            PAGE_WIDTH_PT,
                            PAGE_HEIGHT_PT,
                            exportedPages + 1
                        ).create()
                        val page = pdfDoc.startPage(pageInfo)
                        val canvas: Canvas = page.canvas
                        canvas.drawRect(0f, 0f, PAGE_WIDTH_PT.toFloat(), PAGE_HEIGHT_PT.toFloat(), bgPaint)

                        val availW = PAGE_WIDTH_PT - PAGE_MARGIN_PT * 2f
                        val availH = PAGE_HEIGHT_PT - PAGE_MARGIN_PT * 2f
                        val scale = minOf(
                            availW / bitmap.width.coerceAtLeast(1),
                            availH / bitmap.height.coerceAtLeast(1)
                        )
                        val drawW = bitmap.width * scale
                        val drawH = bitmap.height * scale
                        val left = (PAGE_WIDTH_PT - drawW) / 2f
                        val top = (PAGE_HEIGHT_PT - drawH) / 2f

                        canvas.drawBitmap(
                            bitmap,
                            null,
                            RectF(left, top, left + drawW, top + drawH),
                            bitmapPaint
                        )
                        pdfDoc.finishPage(page)
                        exportedPages++
                        onProgress(index + 1, imageUris.size)
                    } finally {
                        if (!bitmap.isRecycled) bitmap.recycle()
                    }
                }

                require(exportedPages > 0) { "Tidak ada foto valid yang dapat ditulis ke PDF." }

                context.contentResolver.openOutputStream(targetPdfUri)?.use { out ->
                    pdfDoc.writeTo(out)
                } ?: error("Gagal membuka berkas tujuan PDF.")

                exportedPages
            } finally {
                pdfDoc.close()
            }
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var inSampleSize = 1
        while ((rawW / inSampleSize) > maxDim || (rawH / inSampleSize) > maxDim) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }
}
