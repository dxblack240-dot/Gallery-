package com.example.data.media

import android.content.Context
import android.graphics.BitmapFactory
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
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

object MediaInspector {

    suspend fun inspectAndPersistUri(
        context: Context,
        uri: Uri,
        copyToPrivateStorage: Boolean = false,
        albumId: String? = null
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
                }
            } catch (_: Exception) {
                // Fallback safely for uncommon video containers
            } finally {
                runCatching { retriever.release() }
            }
        } else {
            // Read image dimensions without loading full bitmap into RAM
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
                        locationLabel = String.format(Locale.US, "%.4f, %.4f", coords[0], coords[1])
                    }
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
            tagsCsv = format.badgeLabel
        )
    }

    private fun copyUriToAppMediaDir(context: Context, sourceUri: Uri, displayName: String): Uri {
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
