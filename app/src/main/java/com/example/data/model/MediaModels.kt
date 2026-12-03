package com.example.data.model

enum class MediaFormat(
    val badgeLabel: String,
    val isVideo: Boolean,
    val isAnimated: Boolean = false,
    val isProFormat: Boolean = false
) {
    JPEG("JPG", isVideo = false),
    PNG("PNG", isVideo = false),
    WEBP("WEBP", isVideo = false, isAnimated = true),
    GIF("GIF", isVideo = false, isAnimated = true),
    HEIC("HEIC", isVideo = false, isProFormat = true),
    SVG("SVG", isVideo = false, isProFormat = true),
    RAW_DNG("RAW", isVideo = false, isProFormat = true),
    BMP("BMP", isVideo = false),
    MP4("MP4", isVideo = true),
    MKV("MKV", isVideo = true),
    WEBM("WEBM", isVideo = true),
    MOV("MOV", isVideo = true),
    OTHER_IMAGE("IMG", isVideo = false),
    OTHER_VIDEO("VID", isVideo = true);

    companion object {
        fun fromMimeAndName(mimeType: String?, displayName: String): MediaFormat {
            val mime = mimeType?.lowercase().orEmpty()
            val ext = displayName.substringAfterLast('.', "").lowercase()
            return when {
                mime == "image/gif" || ext == "gif" -> GIF
                mime == "image/webp" || ext == "webp" -> WEBP
                mime == "image/svg+xml" || ext == "svg" -> SVG
                mime == "image/heic" || mime == "image/heif" || ext == "heic" || ext == "heif" -> HEIC
                mime.contains("dng") || mime.contains("raw") || ext in setOf("dng", "raw", "cr2", "nef", "arw", "orf") -> RAW_DNG
                mime == "image/png" || ext == "png" -> PNG
                mime == "image/bmp" || ext == "bmp" -> BMP
                mime == "image/jpeg" || mime == "image/jpg" || ext in setOf("jpg", "jpeg") -> JPEG
                mime == "video/x-matroska" || ext == "mkv" -> MKV
                mime == "video/webm" || ext == "webm" -> WEBM
                mime == "video/quicktime" || ext == "mov" -> MOV
                mime == "video/mp4" || ext == "mp4" || ext == "m4v" -> MP4
                mime.startsWith("video/") -> OTHER_VIDEO
                else -> OTHER_IMAGE
            }
        }
    }
}

enum class CloudSyncState(val label: String) {
    LOCAL_ONLY("Lokal"),
    QUEUED("Antre Sync"),
    SYNCED_ARCHIVE("Tersinkron")
}

enum class GalleryFilterChip(val label: String) {
    ALL("Semua"),
    PHOTOS("Foto"),
    VIDEOS("Video"),
    ANIMATED("GIF & WebP"),
    PRO_FORMATS("RAW, HEIC, SVG"),
    MOTION("Motion Photo"),
    FACES("Wajah"),
    FAVORITES("Favorit")
}

enum class TimelineGroupingMode(val label: String) {
    DAY("Hari"),
    MONTH("Bulan"),
    YEAR("Tahun")
}

enum class GallerySortOrder(val label: String) {
    DATE_DESC("Terbaru"),
    DATE_ASC("Terlama"),
    NAME_ASC("Nama A-Z"),
    SIZE_DESC("Terbesar")
}
