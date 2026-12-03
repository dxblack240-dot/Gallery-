package com.example

import com.example.data.model.MediaFormat
import com.example.ui.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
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
}
