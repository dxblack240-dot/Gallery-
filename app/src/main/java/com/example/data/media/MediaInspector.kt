package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.example.data.model.MediaFormat
import com.example.data.model.MediaItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

object MediaInspector {

    suspend fun inspectAndPersistUri(
        context: Context,
        uri: Uri,
        copyToPrivateStorage: Boolean = false,
        albumId: String? = null,
        originalSourceUri: String? = null
    ): MediaItemEntity = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "Media_${System.currentTimeMillis()}"
        var sizeBytes = 0L

        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }

        if (uri.scheme == "file" && displayName.startsWith("Media_")) {
            uri.lastPathSegment?.takeIf { it.isNotBlank() }?.let { displayName = it }
        }

        val mimeType = resolver.getType(uri) ?: guessMimeFromName(displayName)
        val format = MediaFormat.fromMimeAndName(mimeType, displayName)
        val finalUri: Uri = if (copyToPrivateStorage) {
            copyUriToAppMediaDir(context, uri, displayName)
        } else {
            uri
        }

        val sha256 = computeSha256(context, finalUri)
        if (sizeBytes <= 0L) {
            sizeBytes = estimateSize(context, finalUri)
        }

        var width = 0
        var height = 0
        var durationMs = 0L
        var dateTakenMs = System.currentTimeMillis()
        var cameraModel: String? = null
        var exposureInfo: String? = null
        var locationLabel: String? = null
        var latitude: Double? = null
        var longitude: Double? = null
        var isMotionPhoto = false
        var motionVideoOffsetBytes = 0L
        var blurScore = 100f

        if (format.isVideo) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, finalUri)
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val rawDate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
                parseVideoDate(rawDate)?.let { dateTakenMs = it }
                val location = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_LOCATION)
                if (!location.isNullOrBlank()) {
                    locationLabel = location
                    parseIso6709LatLng(location)?.let { (lat, lon) ->
                        latitude = lat
                        longitude = lon
                        locationLabel = String.format(Locale.US, "%.4f, %.4f", lat, lon)
                    }
                }
            } catch (_: Exception) {
                // Fallback safely for uncommon video containers
            } finally {
                runCatching { retriever.release() }
            }
        } else {
            if (format != MediaFormat.SVG) {
                runCatching {
                    resolver.openInputStream(finalUri)?.use { stream ->
                        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeStream(stream, null, options)
                        if (options.outWidth > 0 && options.outHeight > 0) {
                            width = options.outWidth
                            height = options.outHeight
                        }
                    }
                }
                blurScore = computeBlurScore(context, finalUri)
            }

            // Extract EXIF if available
            runCatching {
                resolver.openInputStream(finalUri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    val exifW = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
                    val exifH = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
                    if (width == 0 && exifW > 0) width = exifW
                    if (height == 0 && exifH > 0) height = exifH

                    val make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim().orEmpty()
                    val model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim().orEmpty()
                    val combinedModel = listOf(make, model)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" ")
                    if (combinedModel.isNotBlank()) cameraModel = combinedModel

                    val fNumber = exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.let { "f/$it" }
                    val exposureTime = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)?.toDoubleOrNull()?.let { sec ->
                        if (sec > 0 && sec < 1.0) "1/${(1.0 / sec).toInt()}s" else "${sec}s"
                    }
                    val iso = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)?.let { "ISO $it" }
                    val focal = exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, -1.0)
                        .takeIf { it > 0 }
                        ?.let { "${it.toInt()}mm" }

                    val expParts = listOfNotNull(fNumber, exposureTime, iso, focal)
                    if (expParts.isNotEmpty()) {
                        exposureInfo = expParts.joinToString(" • ")
                    }

                    val dateStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                        ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                    parseExifDate(dateStr)?.let { dateTakenMs = it }

                    exif.latLong?.let { coords ->
                        latitude = coords[0]
                        longitude = coords[1]
                        locationLabel = String.format(Locale.US, "%.4f, %.4f", coords[0], coords[1])
                    }
                }
            }

            if (format == MediaFormat.JPEG || format == MediaFormat.HEIC) {
                val motionOffset = detectMotionPhotoOffset(context, finalUri, sizeBytes)
                if (motionOffset > 0L) {
                    isMotionPhoto = true
                    motionVideoOffsetBytes = motionOffset
                }
            }
        }

        val now = System.currentTimeMillis()
        MediaItemEntity(
            id = UUID.randomUUID().toString(),
            uriString = finalUri.toString(),
            displayName = displayName,
            mimeType = mimeType,
            formatName = format.name,
            isVideo = format.isVideo,
            sizeBytes = sizeBytes,
            width = width,
            height = height,
            durationMs = durationMs,
            dateTakenMs = dateTakenMs,
            dateAddedMs = now,
            albumId = albumId,
            sha256Hash = sha256,
            cameraModel = cameraModel,
            exposureInfo = exposureInfo,
            locationLabel = locationLabel,
            tagsCsv = format.badgeLabel,
            latitude = latitude,
            longitude = longitude,
            isMotionPhoto = isMotionPhoto,
            motionVideoOffsetBytes = motionVideoOffsetBytes,
            blurScore = blurScore,
            originalSourceUri = originalSourceUri
        )
    }

    /**
     * Detects Google Camera / Samsung Motion Photo embedded trailing MP4 offset.
     */
    private fun detectMotionPhotoOffset(context: Context, uri: Uri, totalSize: Long): Long {
        if (totalSize <= 1024L) return 0L
        return runCatching {
            val headBytes = ByteArray(minOf(96 * 1024, totalSize.toInt()))
            context.contentResolver.openInputStream(uri)?.use { input ->
                var read = 0
                while (read < headBytes.size) {
                    val count = input.read(headBytes, read, headBytes.size - read)
                    if (count <= 0) break
                    read += count
                }
            }
            val headerStr = String(headBytes, StandardCharsets.ISO_8859_1)
            val microOffsetMatch = Regex("""GCamera:MicroVideoOffset="(\d+)"""").find(headerStr)
                ?: Regex("""Item:Mime="video/mp4"[^>]*Item:Length="(\d+)"""").find(headerStr)
                ?: Regex("""Item:Length="(\d+)"[^>]*Item:Mime="video/mp4"""").find(headerStr)

            val fromTailLength = microOffsetMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
            if (fromTailLength != null && fromTailLength in 1024 until totalSize) {
                return@runCatching totalSize - fromTailLength
            }

            if (headerStr.contains("MotionPhoto_Data") || headerStr.contains("GCamera:MotionPhoto=\"1\"")) {
                val fullBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching 0L
                val ftypMarker = byteArrayOf('f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte())
                for (i in 12 until fullBytes.size - 8) {
                    if (fullBytes[i] == ftypMarker[0] &&
                        fullBytes[i + 1] == ftypMarker[1] &&
                        fullBytes[i + 2] == ftypMarker[2] &&
                        fullBytes[i + 3] == ftypMarker[3]
                    ) {
                        return@runCatching (i - 4).toLong().coerceAtLeast(0L)
                    }
                }
            }
            0L
        }.getOrDefault(0L)
    }

    suspend fun extractMotionVideoTempUri(context: Context, item: MediaItemEntity): Uri? = withContext(Dispatchers.IO) {
        if (!item.isMotionPhoto || item.motionVideoOffsetBytes <= 0L) return@withContext null
        runCatching {
            val cacheDir = File(context.cacheDir, "motion_cache").apply { mkdirs() }
            val outFile = File(cacheDir, "motion_${item.id}.mp4")
            if (outFile.exists() && outFile.length() > 1024L) {
                return@runCatching Uri.fromFile(outFile)
            }
            context.contentResolver.openInputStream(Uri.parse(item.uriString))?.use { input ->
                var remainingSkip = item.motionVideoOffsetBytes
                while (remainingSkip > 0L) {
                    val skipped = input.skip(remainingSkip)
                    if (skipped <= 0L) {
                        val b = input.read()
                        if (b < 0) break
                        remainingSkip--
                    } else {
                        remainingSkip -= skipped
                    }
                }
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            }
            if (outFile.exists() && outFile.length() > 1024L) Uri.fromFile(outFile) else null
        }.getOrNull()
    }

    /**
     * Computes Laplacian variance as an objective image sharpness / blur metric.
     * Scores below ~24 generally indicate blurry / out-of-focus photos.
     */
    fun computeBlurScore(context: Context, uri: Uri): Float {
        return runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching 100f

            var sample = 1
            while ((bounds.outWidth / sample) > 160 || (bounds.outHeight / sample) > 160) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return@runCatching 100f

            val w = bmp.width
            val h = bmp.height
            if (w < 8 || h < 8) {
                bmp.recycle()
                return@runCatching 100f
            }
            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            bmp.recycle()

            val luma = FloatArray(w * h)
            for (i in pixels.indices) {
                val c = pixels[i]
                luma[i] = 0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
            }

            var sum = 0.0
            var sumSq = 0.0
            var count = 0
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    val lap = luma[idx - w] + luma[idx + w] + luma[idx - 1] + luma[idx + 1] - 4f * luma[idx]
                    sum += lap
                    sumSq += lap * lap
                    count++
                }
            }
            if (count <= 0) return@runCatching 100f
            val mean = sum / count
            val variance = (sumSq / count) - (mean * mean)
            kotlin.math.sqrt(variance.coerceAtLeast(0.0)).toFloat()
        }.getOrDefault(100f)
    }

    suspend fun captureVideoFrameAsImage(
        context: Context,
        videoUri: Uri,
        positionMs: Long,
        baseName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, videoUri)
                val frame: Bitmap = retriever.getFrameAtTime(
                    (positionMs.coerceAtLeast(0L)) * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST
                ) ?: retriever.getFrameAtTime(0L)
                    ?: error("Tidak dapat mengekstrak frame dari video ini.")

                val dir = File(context.filesDir, "gallery_media").apply { mkdirs() }
                val cleanBase = baseName.substringBeforeLast('.').ifBlank { "Video" }
                val outFile = File(dir, "${cleanBase}_frame_${System.currentTimeMillis()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    frame.compress(Bitmap.CompressFormat.JPEG, 94, fos)
                }
                frame.recycle()
                Uri.fromFile(outFile)
            } finally {
                runCatching { retriever.release() }
            }
        }
    }

    fun copyUriToAppMediaDir(context: Context, sourceUri: Uri, displayName: String): Uri {
        val dir = File(context.filesDir, "gallery_media").apply { mkdirs() }
        val safeName = "${System.currentTimeMillis()}_${displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
        val outFile = File(dir, safeName)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        }
        return Uri.fromFile(outFile)
    }

    fun computeSha256(context: Context, uri: Uri): String {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                var read = stream.read(buffer)
                while (read > 0) {
                    digest.update(buffer, 0, read)
                    read = stream.read(buffer)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
    }

    private fun estimateSize(context: Context, uri: Uri): Long {
        if (uri.scheme == "file") {
            uri.path?.let { return File(it).length() }
        }
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
        }.getOrDefault(0L)
    }

    private fun parseExifDate(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        return runCatching {
            SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).parse(value)?.time
        }.getOrNull()
    }

    private fun parseVideoDate(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        val patterns = listOf("yyyyMMdd'T'HHmmss.SSS'Z'", "yyyyMMdd'T'HHmmss'Z'", "yyyy-MM-dd'T'HH:mm:ss")
        for (pattern in patterns) {
            val parsed = runCatching { SimpleDateFormat(pattern, Locale.US).parse(value)?.time }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseIso6709LatLng(raw: String): Pair<Double, Double>? {
        val match = Regex("""([+-]\d+(?:\.\d+)?)([+-]\d+(?:\.\d+)?)""").find(raw) ?: return null
        val lat = match.groupValues[1].toDoubleOrNull() ?: return null
        val lon = match.groupValues[2].toDoubleOrNull() ?: return null
        return lat to lon
    }

    private fun guessMimeFromName(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "heic", "heif" -> "image/heic"
            "svg" -> "image/svg+xml"
            "dng", "raw" -> "image/x-adobe-dng"
            "bmp" -> "image/bmp"
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mov" -> "video/quicktime"
            else -> "image/*"
        }
    }
}
