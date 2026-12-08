package com.example

import com.example.data.media.CropAspectRatio
import com.example.data.media.EraserStroke
import com.example.data.media.PhotoEditParams
import com.example.data.media.PhotoFilterPreset
import com.example.data.model.AlbumEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SamsungParityUnitTest {

    @Test
    fun copyAndPasteEdits_transfersToneAndFilterWithoutGeometry() {
        val source = PhotoEditParams(
            brightness = 0.18f,
            contrast = 1.25f,
            saturation = 1.15f,
            warmth = 0.12f,
            filterPreset = PhotoFilterPreset.GOLDEN_HOUR,
            rotationDegrees = 90,
            cropRatio = CropAspectRatio.SQUARE,
            eraserStrokes = listOf(EraserStroke(points = listOf(0.5f to 0.5f)))
        )

        val preset = source.extractTransferablePreset()
        val pasted = PhotoEditParams(rotationDegrees = 180).applyTransferablePreset(preset)

        assertEquals(0.18f, pasted.brightness, 0.001f)
        assertEquals(1.25f, pasted.contrast, 0.001f)
        assertEquals(PhotoFilterPreset.GOLDEN_HOUR, pasted.filterPreset)
        assertEquals(180, pasted.rotationDegrees)
        assertEquals(CropAspectRatio.FREE, pasted.cropRatio)
        assertTrue(pasted.eraserStrokes.isEmpty())
    }

    @Test
    fun eraserStroke_triggersPixelPipelineEffects() {
        val params = PhotoEditParams(
            eraserStrokes = listOf(EraserStroke(points = listOf(0.2f to 0.3f, 0.4f to 0.5f)))
        )
        assertTrue(params.hasPixelPipelineEffects)
    }

    @Test
    fun albumEntity_defaultsForGroupAndEssential() {
        val album = AlbumEntity(id = "a1", name = "Liburan", createdAtMs = 1000L)
        assertNull(album.groupName)
        assertEquals(false, album.isEssential)
    }
}
