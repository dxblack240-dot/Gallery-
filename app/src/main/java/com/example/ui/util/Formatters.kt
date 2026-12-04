package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.example.data.model.MediaItemEntity
import com.example.data.model.TimelineGroupingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TextShareStyle(val label: String) {
    POLOS("Polos"),
    KUTIPAN_EDITORIAL("Kutipan"),
    KAPSUL_ARTISTIK("Bingkai"),
    CATATAN_LENSA("Catatan")
}

object Formatters {
    private fun threadLocalFormat(pattern: String): ThreadLocal<SimpleDateFormat> =
        object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = SimpleDateFormat(pattern, Locale("id", "ID"))
        }

    private val fullDateFormat = threadLocalFormat("dd MMM yyyy, HH:mm")
    private val groupDateFormat = threadLocalFormat("EEEE, dd MMM yyyy")
    private val monthYearFormat = threadLocalFormat("MMMM yyyy")
    private val yearOnlyFormat = threadLocalFormat("yyyy")
    private val shortDateFormat = threadLocalFormat("dd MMM yyyy")

    fun formatDateTime(ms: Long): String = fullDateFormat.get()!!.format(Date(ms))

    fun formatTimelineHeader(
        ms: Long,
        mode: TimelineGroupingMode = TimelineGroupingMode.DAY
    ): String {
        return when (mode) {
            TimelineGroupingMode.YEAR -> yearOnlyFormat.get()!!.format(Date(ms))
            TimelineGroupingMode.MONTH -> monthYearFormat.get()!!.format(Date(ms))
            TimelineGroupingMode.DAY -> {
                val nowCal = Calendar.getInstance()
                val itemCal = Calendar.getInstance().apply { timeInMillis = ms }

                val sameYear = nowCal.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR)
                val todayDoy = nowCal.get(Calendar.DAY_OF_YEAR)
                val itemDoy = itemCal.get(Calendar.DAY_OF_YEAR)

                when {
                    sameYear && todayDoy == itemDoy -> "Hari Ini"
                    sameYear && todayDoy - 1 == itemDoy -> "Kemarin"
                    sameYear -> groupDateFormat.get()!!.format(Date(ms))
                    else -> monthYearFormat.get()!!.format(Date(ms))
                }
            }
        }
    }

    fun formatFastScrollLabel(ms: Long, mode: TimelineGroupingMode): String {
        return when (mode) {
            TimelineGroupingMode.YEAR -> yearOnlyFormat.get()!!.format(Date(ms))
            TimelineGroupingMode.MONTH -> monthYearFormat.get()!!.format(Date(ms))
            TimelineGroupingMode.DAY -> shortDateFormat.get()!!.format(Date(ms))
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun resolveDisplayName(context: Context, uri: Uri, fallback: String): String {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
    }

    fun formatStyledShareText(
        rawText: String,
        style: TextShareStyle,
        metadataLabel: String? = null
    ): String {
        val clean = rawText.trim()
        if (clean.isEmpty()) return ""
        val footer = metadataLabel?.takeIf { it.isNotBlank() }?.let { "\n\n— $it" }.orEmpty()
        return when (style) {
            TextShareStyle.POLOS -> "$clean$footer"
            TextShareStyle.KUTIPAN_EDITORIAL -> "“$clean”$footer\n✦ Dibagikan dari One Gallery"
            TextShareStyle.KAPSUL_ARTISTIK -> "╭──────────────╮\n  $clean\n╰──────────────╯$footer"
            TextShareStyle.CATATAN_LENSA -> "✦ $clean ✦${metadataLabel?.takeIf { it.isNotBlank() }?.let { "\n📷 $it" }.orEmpty()}"
        }
    }

    fun shareStyledText(
        context: Context,
        rawText: String,
        style: TextShareStyle,
        metadataLabel: String? = null,
        title: String = "Bagikan Teks"
    ) {
        val formatted = formatStyledShareText(rawText, style, metadataLabel)
        if (formatted.isBlank()) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, formatted)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    suspend fun shareMediaItemsAsync(
        context: Context,
        items: List<MediaItemEntity>,
        stripLocation: Boolean = false,
        captionText: String? = null,
        captionStyle: TextShareStyle = TextShareStyle.KUTIPAN_EDITORIAL
    ) {
        if (items.isEmpty()) return
        val shareUris = withContext(Dispatchers.IO) {
            items.mapNotNull { item ->
                val rawUri = Uri.parse(item.uriString)
                if (stripLocation && !item.isVideo) {
                    createLocationStrippedShareUri(context, rawUri, item.displayName)
                        ?: toShareableUri(context, rawUri)
                } else {
                    toShareableUri(context, rawUri)
                }
            }
        }
        if (shareUris.isEmpty()) return

        val styledCaption = captionText?.takeIf { it.isNotBlank() }?.let {
            formatStyledShareText(
                rawText = it,
                style = captionStyle,
                metadataLabel = items.firstOrNull()?.cameraModel
            )
        }

        val intent = if (shareUris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = items.first().mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, shareUris.first())
                if (!styledCaption.isNullOrBlank()) {
                    putExtra(Intent.EXTRA_TEXT, styledCaption)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(shareUris))
                if (!styledCaption.isNullOrBlank()) {
                    putExtra(Intent.EXTRA_TEXT, styledCaption)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val chooser = Intent.createChooser(
            intent,
            if (stripLocation) "Bagikan (Tanpa Data Lokasi)" else "Bagikan via"
        )
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun toShareableUri(context: Context, rawUri: Uri): Uri? {
        return if (rawUri.scheme == "file") {
            val file = rawUri.path?.let(::File)
            if (file != null && file.exists()) {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } else null
        } else {
            rawUri
        }
    }

    private fun createLocationStrippedShareUri(
        context: Context,
        sourceUri: Uri,
        displayName: String
    ): Uri? {
        return runCatching {
            val dir = File(context.cacheDir, "share_clean").apply { mkdirs() }
            val safeName = "clean_${System.currentTimeMillis()}_${displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
            val outFile = File(dir, safeName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            }
            val exif = ExifInterface(outFile.absolutePath)
            val gpsTags = listOf(
                ExifInterface.TAG_GPS_LATITUDE,
                ExifInterface.TAG_GPS_LATITUDE_REF,
                ExifInterface.TAG_GPS_LONGITUDE,
                ExifInterface.TAG_GPS_LONGITUDE_REF,
                ExifInterface.TAG_GPS_ALTITUDE,
                ExifInterface.TAG_GPS_ALTITUDE_REF,
                ExifInterface.TAG_GPS_TIMESTAMP,
                ExifInterface.TAG_GPS_DATESTAMP,
                ExifInterface.TAG_GPS_PROCESSING_METHOD,
                ExifInterface.TAG_GPS_AREA_INFORMATION
            )
            gpsTags.forEach { exif.setAttribute(it, null) }
            exif.saveAttributes()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
    }

    fun createCameraCaptureUri(context: Context): Uri {
        val cacheDir = File(context.cacheDir, "camera_cache").apply { mkdirs() }
        val photoFile = File(cacheDir, "CAM_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
    }

    fun shareAudioFile(context: Context, audioUri: Uri, title: String = "Bagikan Audio (.m4a)") {
        val shareUri = toShareableUri(context, audioUri) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mp4"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
