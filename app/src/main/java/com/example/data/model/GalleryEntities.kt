package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val formatName: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val dateTakenMs: Long,
    val dateAddedMs: Long,
    val albumId: String? = null,
    val isFavorite: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAtMs: Long? = null,
    val isLocked: Boolean = false,
    val sha256Hash: String = "",
    val cloudSyncState: String = CloudSyncState.LOCAL_ONLY.name,
    val lastSyncedAtMs: Long? = null,
    val cameraModel: String? = null,
    val exposureInfo: String? = null,
    val locationLabel: String? = null,
    val tagsCsv: String = ""
) {
    val mediaFormat: MediaFormat
        get() = MediaFormat.entries.firstOrNull { it.name == formatName }
            ?: MediaFormat.fromMimeAndName(mimeType, displayName)

    val syncState: CloudSyncState
        get() = CloudSyncState.entries.firstOrNull { it.name == cloudSyncState }
            ?: CloudSyncState.LOCAL_ONLY
}

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAtMs: Long,
    val coverUriString: String? = null,
    val isPinned: Boolean = false
)

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey val id: String,
    val timestampMs: Long,
    val archiveName: String,
    val direction: String, // "BACKUP" or "RESTORE"
    val itemCount: Int,
    val deduplicatedCount: Int,
    val totalBytes: Long,
    val encrypted: Boolean,
    val summaryNote: String
)
