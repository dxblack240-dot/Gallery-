package com.example.data.repo

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.cloud.CloudBackupSummary
import com.example.data.cloud.CloudRestoreSummary
import com.example.data.cloud.EncryptedCloudBackupEngine
import com.example.data.local.GalleryDao
import com.example.data.media.MediaInspector
import com.example.data.media.PhotoEditParams
import com.example.data.media.PhotoEditorEngine
import com.example.data.model.AlbumEntity
import com.example.data.model.CloudSyncState
import com.example.data.model.MediaItemEntity
import com.example.data.model.SyncLogEntity
import com.example.data.prefs.GalleryPreferences
import com.example.data.prefs.GallerySettings
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class GalleryRepository(
    private val context: Context,
    private val dao: GalleryDao,
    private val prefs: GalleryPreferences
) {
    val activeMedia: Flow<List<MediaItemEntity>> = dao.observeActiveMedia()
    val trashedMedia: Flow<List<MediaItemEntity>> = dao.observeTrashedMedia()
    val lockedMedia: Flow<List<MediaItemEntity>> = dao.observeLockedMedia()
    val albums: Flow<List<AlbumEntity>> = dao.observeAlbums()
    val syncLogs: Flow<List<SyncLogEntity>> = dao.observeSyncLogs()
    val settings: Flow<GallerySettings> = prefs.settingsFlow

    suspend fun importMediaUris(
        uris: List<Uri>,
        takePersistablePermission: Boolean,
        copyToAppStorage: Boolean = false,
        albumId: String? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val imported = mutableListOf<MediaItemEntity>()
            for (uri in uris) {
                if (takePersistablePermission) {
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                val item = MediaInspector.inspectAndPersistUri(
                    context = context,
                    uri = uri,
                    copyToPrivateStorage = copyToAppStorage,
                    albumId = albumId
                )
                imported.add(item)
            }
            if (imported.isNotEmpty()) {
                dao.insertMedia(imported)
            }
            imported.size
        }
    }

    suspend fun saveEditedPhoto(
        sourceItem: MediaItemEntity,
        params: PhotoEditParams
    ): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceUri = Uri.parse(sourceItem.uriString)
            val savedUri = PhotoEditorEngine.renderAndSaveCopy(
                context = context,
                sourceUri = sourceUri,
                params = params,
                originalName = sourceItem.displayName
            ).getOrThrow()

            val inspected = MediaInspector.inspectAndPersistUri(
                context = context,
                uri = savedUri,
                copyToPrivateStorage = false,
                albumId = sourceItem.albumId
            )
            dao.insertSingleMedia(inspected)
            inspected
        }
    }

    suspend fun toggleFavorite(ids: List<String>, favorite: Boolean) {
        if (ids.isNotEmpty()) dao.setFavorite(ids, favorite)
    }

    suspend fun moveToTrash(ids: List<String>) {
        if (ids.isNotEmpty()) dao.moveToTrash(ids, System.currentTimeMillis())
    }

    suspend fun restoreFromTrash(ids: List<String>) {
        if (ids.isNotEmpty()) dao.restoreFromTrash(ids)
    }

    suspend fun deletePermanently(ids: List<String>) {
        if (ids.isNotEmpty()) dao.deletePermanently(ids)
    }

    suspend fun emptyTrash() {
        dao.emptyTrash()
    }

    suspend fun purgeExpiredTrashIfEnabled(autoPurgeEnabled: Boolean) {
        if (!autoPurgeEnabled) return
        val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
        dao.purgeExpiredTrash(System.currentTimeMillis() - thirtyDaysMs)
    }

    suspend fun setLocked(ids: List<String>, locked: Boolean) {
        if (ids.isNotEmpty()) dao.setLocked(ids, locked)
    }

    suspend fun assignAlbum(ids: List<String>, albumId: String?) {
        if (ids.isNotEmpty()) dao.assignAlbum(ids, albumId)
    }

    suspend fun createAlbum(name: String): Result<AlbumEntity> = runCatching {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Nama album tidak boleh kosong." }
        val album = AlbumEntity(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            createdAtMs = System.currentTimeMillis()
        )
        dao.insertAlbum(album)
        album
    }

    suspend fun renameAlbum(albumId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) dao.renameAlbum(albumId, trimmed)
    }

    suspend fun deleteAlbum(albumId: String) {
        dao.clearAlbumFromMedia(albumId)
        dao.deleteAlbum(albumId)
    }

    suspend fun markItemsCloudSynced(ids: List<String>) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.updateCloudSyncState(
            ids = ids,
            syncState = CloudSyncState.SYNCED_ARCHIVE.name,
            syncedAtMs = now
        )
        prefs.updateLastCloudBackup(now)
    }

    suspend fun recordCloudSyncLog(
        archiveName: String,
        direction: String,
        itemCount: Int,
        deduplicatedCount: Int,
        totalBytes: Long,
        encrypted: Boolean,
        summaryNote: String
    ) {
        dao.insertSyncLog(
            SyncLogEntity(
                id = UUID.randomUUID().toString(),
                timestampMs = System.currentTimeMillis(),
                archiveName = archiveName,
                direction = direction,
                itemCount = itemCount,
                deduplicatedCount = deduplicatedCount,
                totalBytes = totalBytes,
                encrypted = encrypted,
                summaryNote = summaryNote
            )
        )
    }

    // Cloud Backup & Restore
    suspend fun exportEncryptedCloudBackup(
        targetUri: Uri,
        archiveName: String,
        passphrase: String,
        items: List<MediaItemEntity>,
        albums: List<AlbumEntity>,
        optimizePhotosToWebP: Boolean,
        onProgress: (Int, Int, String) -> Unit
    ): Result<CloudBackupSummary> {
        val result = EncryptedCloudBackupEngine.exportEncryptedBackup(
            context = context,
            targetUri = targetUri,
            passphrase = passphrase,
            items = items,
            albums = albums,
            optimizePhotosToWebP = optimizePhotosToWebP,
            onProgress = onProgress
        )
        result.onSuccess { summary ->
            val now = System.currentTimeMillis()
            if (summary.syncedItemIds.isNotEmpty()) {
                dao.updateCloudSyncState(
                    ids = summary.syncedItemIds,
                    syncState = CloudSyncState.SYNCED_ARCHIVE.name,
                    syncedAtMs = now
                )
            }
            prefs.updateLastCloudBackup(now)
            dao.insertSyncLog(
                SyncLogEntity(
                    id = UUID.randomUUID().toString(),
                    timestampMs = now,
                    archiveName = archiveName,
                    direction = "BACKUP",
                    itemCount = summary.exportedCount,
                    deduplicatedCount = summary.deduplicatedCount,
                    totalBytes = summary.totalArchiveBytes,
                    encrypted = true,
                    summaryNote = "AES-256-GCM • Hemat ${formatReadableBytes(summary.savedByDedupOrCompressionBytes)}"
                )
            )
        }
        return result
    }

    suspend fun restoreEncryptedCloudBackup(
        sourceUri: Uri,
        archiveName: String,
        passphrase: String,
        onProgress: (Int, Int, String) -> Unit
    ): Result<CloudRestoreSummary> {
        val activeHashes = dao.getAllActiveMediaSnapshot()
            .mapNotNull { it.sha256Hash.takeIf { h -> h.isNotBlank() } }
            .toSet()

        val result = EncryptedCloudBackupEngine.restoreEncryptedBackup(
            context = context,
            sourceUri = sourceUri,
            passphrase = passphrase,
            existingSha256Set = activeHashes,
            onProgress = onProgress
        )
        result.onSuccess { summary ->
            summary.restoredAlbums.forEach { dao.insertAlbum(it) }
            if (summary.restoredItems.isNotEmpty()) {
                dao.insertMedia(summary.restoredItems)
            }
            val now = System.currentTimeMillis()
            dao.insertSyncLog(
                SyncLogEntity(
                    id = UUID.randomUUID().toString(),
                    timestampMs = now,
                    archiveName = archiveName,
                    direction = "RESTORE",
                    itemCount = summary.restoredItems.size,
                    deduplicatedCount = summary.skippedDuplicates,
                    totalBytes = summary.restoredItems.sumOf { it.sizeBytes },
                    encrypted = true,
                    summaryNote = "Verifikasi SHA-256 lolos • ${summary.skippedDuplicates} duplikat dilewati"
                )
            )
        }
        return result
    }

    // Preferences
    suspend fun setThemeMode(mode: AppThemeMode) = prefs.setThemeMode(mode)
    suspend fun setDynamicColor(enabled: Boolean) = prefs.setDynamicColor(enabled)
    suspend fun setGridColumns(cols: Int) = prefs.setGridColumns(cols)
    suspend fun setCloudCompressWebP(enabled: Boolean) = prefs.setCloudCompressWebP(enabled)
    suspend fun setAutoPurgeTrash(enabled: Boolean) = prefs.setAutoPurgeTrash(enabled)
    suspend fun setVaultPin(pin: String) = prefs.setVaultPin(pin)
    suspend fun verifyVaultPin(pin: String): Boolean = prefs.verifyVaultPin(pin)
    suspend fun clearVaultPin() = prefs.clearVaultPin()

    private fun formatReadableBytes(bytes: Long): String {
        if (bytes < 1024) return "${bytes} B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format("%.1f MB", mb)
    }
}
