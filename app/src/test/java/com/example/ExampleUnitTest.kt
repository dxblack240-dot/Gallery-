package com.example

import com.example.data.media.MlKitStorageCompat
import com.example.data.media.PhotoAutoEnhancer
import com.example.data.media.PhotoFilterPreset
import com.example.data.media.TextOverlayStyle
import com.example.data.media.VideoFilterMode
import com.example.data.model.MediaFormat
import com.example.ui.util.Formatters
import com.example.ui.util.TextShareStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ExampleUnitTest {

    private fun argb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    @Test
    fun mediaFormat_detectsAllSupportedFormats() {
        assertEquals(MediaFormat.HEIC, MediaFormat.fromMimeAndName("image/heic", "IMG_01.heic"))
        assertEquals(MediaFormat.RAW_DNG, MediaFormat.fromMimeAndName("image/x-adobe-dng", "DSC_01.DNG"))
        assertEquals(MediaFormat.SVG, MediaFormat.fromMimeAndName("image/svg+xml", "vector_logo.svg"))
        assertEquals(MediaFormat.GIF, MediaFormat.fromMimeAndName("image/gif", "meme.gif"))
        assertEquals(MediaFormat.WEBP, MediaFormat.fromMimeAndName("image/webp", "sticker.webp"))
        assertEquals(MediaFormat.MKV, MediaFormat.fromMimeAndName("video/x-matroska", "movie.mkv"))
        assertEquals(MediaFormat.MP4, MediaFormat.fromMimeAndName("video/mp4", "clip.mp4"))

        assertTrue(MediaFormat.GIF.isAnimated)
        assertTrue(MediaFormat.RAW_DNG.isProFormat)
        assertTrue(MediaFormat.MKV.isVideo)
        assertFalse(MediaFormat.HEIC.isVideo)
    }

    @Test
    fun formatters_formatDurationAndFileSize() {
        assertEquals("0:05", Formatters.formatDuration(5_000L))
        assertEquals("1:05", Formatters.formatDuration(65_000L))
        assertEquals("1:01:05", Formatters.formatDuration(3_665_000L))
        assertEquals("512 B", Formatters.formatFileSize(512L))
        assertEquals("2.0 MB", Formatters.formatFileSize(2L * 1024L * 1024L))
    }

    @Test
    fun photoAutoEnhancer_darkAndBlurry_brightensWithDenoiseAndHighlightProtection() {
        val w = 24
        val h = 24
        // Dark, low-contrast blurry gradient with a soft blurred warm lamp glow
        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            val dx = x - 19
            val dy = y - 4
            val distSq = dx * dx + dy * dy
            val glow = kotlin.math.max(0, 180 - distSq * 18)
            val base = 24 + (x + y) / 2
            val r = (base + glow).coerceAtMost(240)
            val g = (base + 2 + (glow * 0.92f).toInt()).coerceAtMost(235)
            val b = (base + 4 + (glow * 0.78f).toInt()).coerceAtMost(220)
            argb(r, g, b)
        }
        val metrics = PhotoAutoEnhancer.analyzePixelsMetrics(pixels, w, h)
        assertTrue(metrics.meanLum < 70f)
        assertTrue(metrics.laplacianRms < 30f)

        val plan = PhotoAutoEnhancer.computePlan(metrics)
        assertTrue("Expected positive brightness lift", plan.brightness > 0.08f)
        assertTrue("Expected anti-bintik denoise > 0.2", plan.denoiseStrength >= 0.22f)
        assertTrue("Expected highlight protection enabled", plan.highlightProtection >= 0.45f)
        assertTrue("Expected sharpness boost for blurry frame", plan.sharpness > 0.25f)
    }

    @Test
    fun photoAutoEnhancer_overexposedImage_reducesHighlightsSafely() {
        val w = 24
        val h = 24
        val pixels = IntArray(w * h) { idx ->
            val mod = (idx % 5) * 2
            argb(240 + mod, 238 + mod, 232 + mod)
        }
        val metrics = PhotoAutoEnhancer.analyzePixelsMetrics(pixels, w, h)
        val plan = PhotoAutoEnhancer.computePlan(metrics)

        assertTrue("Expected negative brightness/exposure adjustment", plan.brightness < 0f)
        assertTrue("Expected negative highlights roll-off", plan.highlights <= -0.2f)
        assertTrue("Expected strong highlight protection", plan.highlightProtection >= 0.8f)
    }

    @Test
    fun expandedFilterCatalogs_containAddedPresets() {
        assertEquals(16, PhotoFilterPreset.entries.size)
        assertEquals(10, VideoFilterMode.entries.size)
        assertEquals(7, TextOverlayStyle.entries.size)
        assertEquals(4, TextShareStyle.entries.size)
    }

    @Test
    fun styledShareText_formatsAllShareStylesCorrectly() {
        val quote = Formatters.formatStyledShareText("Senja di Pantai", TextShareStyle.KUTIPAN_EDITORIAL, "Kamera Pro")
        assertTrue(quote.contains("“Senja di Pantai”"))
        assertTrue(quote.contains("Kamera Pro"))

        val frame = Formatters.formatStyledShareText("Catatan", TextShareStyle.KAPSUL_ARTISTIK, null)
        assertTrue(frame.contains("╭") && frame.contains("Catatan"))

        val lens = Formatters.formatStyledShareText("Momen Emas", TextShareStyle.CATATAN_LENSA, "50mm")
        assertTrue(lens.contains("✦ Momen Emas ✦") && lens.contains("50mm"))
    }

    @Test
    fun mlKitStorageCompat_createsAccelerationDirectoryAndAnalyticsFile() {
        val tempRoot = Files.createTempDirectory("mlkit_test_").toFile()
        try {
            MlKitStorageCompat.prepareInFilesDir(tempRoot)
            val accelDir = File(tempRoot, "com.google.mlkit.acceleration")
            val storeFile = File(accelDir, "com.google.perception.acceleration_analytics_storage_v2.")
            assertTrue(accelDir.exists() && accelDir.isDirectory)
            assertTrue(storeFile.exists() && storeFile.isFile)
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}

