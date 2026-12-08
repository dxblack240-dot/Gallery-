package com.example.data.repo

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import com.example.data.cloud.CloudBackupSummary
import com.example.data.cloud.CloudRestoreSummary
import com.example.data.cloud.EncryptedCloudBackupEngine
import com.example.data.cloud.VaultCryptoEngine
import com.example.data.local.GalleryDao
import com.example.data.media.AudioExportResult
import com.example.data.media.CollageAndGifEngine
import com.example.data.media.CollageLayoutMode
import com.example.data.media.MediaAnalyzerEngine
import com.example.data.media.MediaInspector
import com.example.data.media.PdfExportEngine
import com.example.data.media.PhotoEditParams
import com.example.data.media.PhotoEditorEngine
import com.example.data.media.VideoEditConfig
import com.example.data.media.VideoEditorEngine
import com.example.data.model.AlbumEntity
import com.example.data.model.CloudSyncState
import com.example.data.model.GallerySortOrder
import com.example.data.model.MediaItemEntity
import com.example.data.model.SyncLogEntity
import com.example.data.model.TimelineGroupingMode
import com.example.data.prefs.GalleryPreferences
import com.example.data.prefs.GallerySettings
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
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
    ): Result<List<MediaItemEntity>> = withContext(Dispatchers.IO) {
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
            imported
        }
    }

    suspend fun analyzeItems(
        items: List<MediaItemEntity>,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): Int = withContext(Dispatchers.IO) {
        val candidates = items.filter { !it.isVideo }
        MediaAnalyzerEngine.analyzeBatch(context, candidates) { item, analysis, idx, total ->
            dao.updateAnalysisMetadata(
                id = item.id,
                labelsCsv = analysis.labelsCsv,
                text = analysis.detectedText,
                faceCount = analysis.faceCount,
                blurScore = analysis.blurScore
            )
            onProgress(idx, total)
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

            val rootOriginal = sourceItem.originalSourceUri ?: sourceItem.uriString
            val inspected = MediaInspector.inspectAndPersistUri(
                context = context,
                uri = savedUri,
                copyToPrivateStorage = false,
                albumId = sourceItem.albumId,
                originalSourceUri = rootOriginal
            )
            dao.insertSingleMedia(inspected)
            inspected
        }
    }

    suspend fun revertItemToOriginal(item: MediaItemEntity): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val originalUriStr = item.originalSourceUri
                ?: error("Media ini tidak memiliki riwayat berkas asli.")
            val originalUri = Uri.parse(originalUriStr)
            val inspected = MediaInspector.inspectAndPersistUri(
                context = context,
                uri = originalUri,
                copyToPrivateStorage = false,
                albumId = item.albumId,
                originalSourceUri = null
            )
            val restored = item.copy(
                uriString = inspected.uriString,
                displayName = inspected.displayName,
                mimeType = inspected.mimeType,
                formatName = inspected.formatName,
                sizeBytes = inspected.sizeBytes,
                width = inspected.width,
                height = inspected.height,
                sha256Hash = inspected.sha256Hash,
                originalSourceUri = null
            )
            dao.updateMedia(restored)
            restored
        }
    }

    suspend fun captureVideoFrame(
        videoItem: MediaItemEntity,
        positionMs: Long
    ): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val frameUri = MediaInspector.captureVideoFrameAsImage(
                context = context,
                videoUri = Uri.parse(videoItem.uriString),
                positionMs = positionMs,
                baseName = videoItem.displayName
            ).getOrThrow()

            val inspected = MediaInspector.inspectAndPersistUri(
                context = context,
                uri = frameUri,
                copyToPrivateStorage = false,
                albumId = videoItem.albumId
            )
            dao.insertSingleMedia(inspected)
            inspected
        }
    }

    suspend fun exportEditedVideo(
        primaryItem: MediaItemEntity,
        config: VideoEditConfig,
        onProgress: (Float) -> Unit
    ): Result<MediaItemEntity> {
        return runCatching {
            val savedUri = VideoEditorEngine.exportEditedOrMergedVideo(
                context = context,
                primaryUri = Uri.parse(primaryItem.uriString),
                baseName = primaryItem.displayName,
                config = config,
                onProgress = onProgress
            ).getOrThrow()

            val inspected = withContext(Dispatchers.IO) {
                MediaInspector.inspectAndPersistUri(
                    context = context,
                    uri = savedUri,
                    copyToPrivateStorage = false,
                    albumId = primaryItem.albumId,
                    originalSourceUri = if (config.mergeUris.size <= 1) primaryItem.uriString else null
                ).also { dao.insertSingleMedia(it) }
            }
            inspected
        }
    }

    suspend fun convertVideoToAudio(
        videoItem: MediaItemEntity,
        trimStartMs: Long = 0L,
        trimEndMs: Long? = null,
        onProgress: (Float) -> Unit
    ): Result<AudioExportResult> {
        return VideoEditorEngine.convertVideoToAudio(
            context = context,
            videoUri = Uri.parse(videoItem.uriString),
            baseName = videoItem.displayName,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs,
            onProgress = onProgress
        )
    }

    suspend fun exportAudioToDocumentUri(
        sourceAudioUri: Uri,
        targetDocumentUri: Uri
    ): Result<Unit> {
        return VideoEditorEngine.copyAudioToDocumentUri(
            context = context,
            sourceAudioUri = sourceAudioUri,
            targetDocumentUri = targetDocumentUri
        )
    }

    suspend fun createCollageOrStitch(
        items: List<MediaItemEntity>,
        layoutMode: CollageLayoutMode,
        spacingPx: Int = 16,
        cornerRadiusPx: Float = 24f,
        bgColorArgb: Int = Color.parseColor("#11131A")
    ): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val uris = items.map { Uri.parse(it.uriString) }
            val savedUri = CollageAndGifEngine.createCollageOrStitch(
                context = context,
                sourceUris = uris,
                layoutMode = layoutMode,
                spacingPx = spacingPx,
                cornerRadiusPx = cornerRadiusPx,
                bgColorArgb = bgColorArgb
            ).getOrThrow()
            val inspected = MediaInspector.inspectAndPersistUri(
                context = context,
                uri = savedUri,
                copyToPrivateStorage = false,
                albumId = items.firstOrNull()?.albumId
            )
            dao.insertSingleMedia(inspected)
            inspected
        }
    }

    suspend fun createAnimatedGif(
        items: List<MediaItemEntity>,
        frameDelayMs: Int
    ): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val uris = items.map { Uri.parse(it.uriString) }
            val savedUri = CollageAndGifEngine.createAnimatedGif(
                context = context,
                sourceUris = uris,
                frameDelayMs = frameDelayMs
            ).getOrThrow()
            val inspected = MediaInspector.inspectAndPersistUri(
                context = context,
                uri = savedUri,
                copyToPrivateStorage = false,
                albumId = items.firstOrNull()?.albumId
            )
            dao.insertSingleMedia(inspected)
            inspected
        }
    }

    suspend fun copyMediaToAlbum(items: List<MediaItemEntity>, targetAlbumId: String?): Int =
        withContext(Dispatchers.IO) {
            val copies = items.map { src ->
                val copiedUri = MediaInspector.copyUriToAppMediaDir(
                    context = context,
                    sourceUri = Uri.parse(src.uriString),
                    displayName = "Salinan_${src.displayName}"
                )
                src.copy(
                    id = UUID.randomUUID().toString(),
                    uriString = copiedUri.toString(),
                    displayName = "Salinan_${src.displayName}",
                    albumId = targetAlbumId,
                    dateAddedMs = System.currentTimeMillis()
                )
            }
            if (copies.isNotEmpty()) dao.insertMedia(copies)
            copies.size
        }

    suspend fun updateTags(mediaId: String, tagsCsv: String) = withContext(Dispatchers.IO) {
        dao.updateTags(mediaId, tagsCsv)
    }

    suspend fun toggleFavorite(ids: List<String>, favorite: Boolean) = withContext(Dispatchers.IO) {
        if (ids.isNotEmpty()) dao.setFavorite(ids, favorite)
    }

    suspend fun moveToTrash(ids: List<String>) = withContext(Dispatchers.IO) {
        if (ids.isNotEmpty()) dao.moveToTrash(ids, System.currentTimeMillis())
    }

    suspend fun restoreFromTrash(ids: List<String>) = withContext(Dispatchers.IO) {
        if (ids.isNotEmpty()) dao.restoreFromTrash(ids)
    }

    suspend fun deletePermanently(ids: List<String>) = withContext(Dispatchers.IO) {
        if (ids.isNotEmpty()) dao.deletePermanently(ids)
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        dao.emptyTrash()
    }

    suspend fun purgeExpiredTrashIfEnabled(autoPurgeEnabled: Boolean) = withContext(Dispatchers.IO) {
        if (!autoPurgeEnabled) return@withContext
        val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
        dao.purgeExpiredTrash(System.currentTimeMillis() - thirtyDaysMs)
    }

    suspend fun lockItemsEncrypted(items: List<MediaItemEntity>): Int = withContext(Dispatchers.IO) {
        var count = 0
        for (item in items) {
            val encResult = VaultCryptoEngine.encryptMediaToVault(
                context = context,
                sourceUri = Uri.parse(item.uriString),
                mediaId = item.id
            )
            val encPath = encResult.getOrNull()
            dao.updateVaultEncryptionState(
                id = item.id,
                locked = true,
                uriString = item.uriString,
                encryptedFilePath = encPath
            )
            count++
        }
        count
    }

    suspend fun unlockItemsDecrypted(items: List<MediaItemEntity>): Int = withContext(Dispatchers.IO) {
        var count = 0
        for (item in items) {
            val encPath = item.encryptedFilePath
            val nextUri = if (!encPath.isNullOrBlank() && File(encPath).exists()) {
                VaultCryptoEngine.restoreDecryptedToGalleryStorage(
                    context = context,
                    encryptedPath = encPath,
                    displayName = item.displayName
                ).getOrNull()?.toString() ?: item.uriString
            } else {
                item.uriString
            }
            dao.updateVaultEncryptionState(
                id = item.id,
                locked = false,
                uriString = nextUri,
                encryptedFilePath = null
            )
            count++
        }
        count
    }

    suspend fun resolveDecryptedVaultMap(items: List<MediaItemEntity>): Map<String, String> =
        withContext(Dispatchers.IO) {
            val map = mutableMapOf<String, String>()
            for (item in items) {
                val encPath = item.encryptedFilePath
                if (!encPath.isNullOrBlank() && File(encPath).exists()) {
                    val temp = VaultCryptoEngine.decryptVaultFileToTempUri(
                        context = context,
                        encryptedPath = encPath,
                        displayName = item.displayName
                    ).getOrNull()
                    map[item.id] = temp?.toString() ?: item.uriString
                } else {
                    map[item.id] = item.uriString
                }
            }
            map
        }

    fun clearVaultTempCache() {
        VaultCryptoEngine.clearUnlockedTempFiles(context)
    }

    suspend fun assignAlbum(ids: List<String>, albumId: String?) = withContext(Dispatchers.IO) {
        if (ids.isNotEmpty()) dao.assignAlbum(ids, albumId)
    }

    suspend fun createAlbum(name: String): Result<AlbumEntity> = withContext(Dispatchers.IO) {
        runCatching {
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
    }

    suspend fun renameAlbum(albumId: String, newName: String) = withContext(Dispatchers.IO) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) dao.renameAlbum(albumId, trimmed)
    }

    suspend fun setAlbumPinned(albumId: String, pinned: Boolean) = withContext(Dispatchers.IO) {
        dao.setAlbumPinned(albumId, pinned)
    }

    suspend fun setAlbumHidden(albumId: String, hidden: Boolean) = withContext(Dispatchers.IO) {
        dao.setAlbumHidden(albumId, hidden)
    }

    suspend fun setAlbumGroup(albumId: String, groupName: String?) = withContext(Dispatchers.IO) {
        val cleaned = groupName?.trim()?.takeIf { it.isNotEmpty() }
        dao.setAlbumGroup(albumId, cleaned)
    }

    suspend fun setAlbumEssential(albumId: String, essential: Boolean) = withContext(Dispatchers.IO) {
        dao.setAlbumEssential(albumId, essential)
    }

    suspend fun exportPhotosToPdf(
        items: List<MediaItemEntity>,
        targetPdfUri: Uri,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): Result<Int> {
        val uris = items.filter { !it.isVideo }.map { Uri.parse(it.uriString) }
        return PdfExportEngine.exportImagesToPdf(context, uris, targetPdfUri, onProgress)
    }

    suspend fun mergeAlbums(sourceAlbumId: String, targetAlbumId: String, deleteSource: Boolean) = withContext(Dispatchers.IO) {
        if (sourceAlbumId == targetAlbumId) return@withContext
        dao.mergeAlbums(sourceAlbumId, targetAlbumId)
        if (deleteSource) {
            dao.deleteAlbum(sourceAlbumId)
        }
    }

    suspend fun deleteAlbum(albumId: String) = withContext(Dispatchers.IO) {
        dao.clearAlbumFromMedia(albumId)
        dao.deleteAlbum(albumId)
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
    ): Result<CloudRestoreSummary> = withContext(Dispatchers.IO) {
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
        result
    }

    // Preferences
    suspend fun setThemeMode(mode: AppThemeMode) = prefs.setThemeMode(mode)
    suspend fun setDynamicColor(enabled: Boolean) = prefs.setDynamicColor(enabled)
    suspend fun setAccentPreset(preset: com.example.ui.theme.AccentPreset) = prefs.setAccentPreset(preset)
    suspend fun setCornerStyle(style: com.example.ui.theme.CornerStyle) = prefs.setCornerStyle(style)
    suspend fun setGridColumns(cols: Int) = prefs.setGridColumns(cols)
    suspend fun setGroupingMode(mode: TimelineGroupingMode) = prefs.setGroupingMode(mode)
    suspend fun setSortOrder(order: GallerySortOrder) = prefs.setSortOrder(order)
    suspend fun setBiometricVaultEnabled(enabled: Boolean) = prefs.setBiometricVaultEnabled(enabled)
    suspend fun setStripLocationOnShare(enabled: Boolean) = prefs.setStripLocationOnShare(enabled)
    suspend fun setShowHiddenAlbums(enabled: Boolean) = prefs.setShowHiddenAlbums(enabled)
    suspend fun setCloudCompressWebP(enabled: Boolean) = prefs.setCloudCompressWebP(enabled)
    suspend fun setAutoPurgeTrash(enabled: Boolean) = prefs.setAutoPurgeTrash(enabled)
    suspend fun setAutoPlayMotionPhotos(enabled: Boolean) = prefs.setAutoPlayMotionPhotos(enabled)
    suspend fun setEssentialAlbumsOnly(enabled: Boolean) = prefs.setEssentialAlbumsOnly(enabled)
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
