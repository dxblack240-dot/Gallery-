package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.CloudAlbum
import com.example.data.firebase.CloudMediaItem
import com.example.data.firebase.FirestoreCloudSyncRepository
import com.example.data.media.PhotoEditParams
import com.example.data.model.AlbumEntity
import com.example.data.model.GalleryFilterChip
import com.example.data.model.MediaItemEntity
import com.example.data.model.SyncLogEntity
import com.example.data.prefs.GallerySettings
import com.example.data.repo.GalleryRepository
import com.example.ui.theme.AppThemeMode
import com.example.ui.util.Formatters
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AlbumSummary(
    val id: String,
    val name: String,
    val count: Int,
    val coverUri: String?,
    val isSmartVirtual: Boolean,
    val isPinned: Boolean = false
)

sealed interface CloudSyncUiState {
    data object Idle : CloudSyncUiState
    data class Running(val current: Int, val total: Int, val label: String) : CloudSyncUiState
    data class Success(val message: String) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

sealed interface CloudItemsUiState {
    data object Loading : CloudItemsUiState
    data class Success(val items: List<CloudMediaItem>) : CloudItemsUiState
    data class Error(val message: String) : CloudItemsUiState
}

data class TimelineSection(
    val header: String,
    val items: List<MediaItemEntity>
)

class GalleryViewModel(
    private val repository: GalleryRepository,
    private val cloudRepository: FirestoreCloudSyncRepository,
    private val currentUserId: String
) : ViewModel() {

    val activeMedia: StateFlow<List<MediaItemEntity>> = repository.activeMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedMedia: StateFlow<List<MediaItemEntity>> = repository.trashedMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lockedMedia: StateFlow<List<MediaItemEntity>> = repository.lockedMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userAlbums: StateFlow<List<AlbumEntity>> = repository.albums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncLogs: StateFlow<List<SyncLogEntity>> = repository.syncLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<GallerySettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GallerySettings())

    // Two-tier Flow error unwrapping for real-time Firestore cloud media
    val cloudMediaState: StateFlow<CloudItemsUiState> = cloudRepository.observeCloudMedia(currentUserId)
        .map<List<CloudMediaItem>, CloudItemsUiState> { CloudItemsUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud media", rootError)
            emit(CloudItemsUiState.Error(rootError.message ?: "Gagal memuat data cloud"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudItemsUiState.Loading)

    val cloudAlbums: StateFlow<List<CloudAlbum>> = cloudRepository.observeCloudAlbums(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing cloud albums", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedFilter = MutableStateFlow(GalleryFilterChip.ALL)
    val selectedFilter: StateFlow<GalleryFilterChip> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedIds: StateFlow<Set<String>> = _selectedIds.asStateFlow()

    private val _cloudSyncState = MutableStateFlow<CloudSyncUiState>(CloudSyncUiState.Idle)
    val cloudSyncState: StateFlow<CloudSyncUiState> = _cloudSyncState.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _isSavingEdit = MutableStateFlow(false)
    val isSavingEdit: StateFlow<Boolean> = _isSavingEdit.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val filteredTimelineSections: StateFlow<List<TimelineSection>> = combine(
        activeMedia,
        selectedFilter,
        searchQuery
    ) { items, filter, query ->
        val filtered = items.filter { item ->
            val matchesFilter = when (filter) {
                GalleryFilterChip.ALL -> true
                GalleryFilterChip.PHOTOS -> !item.isVideo
                GalleryFilterChip.VIDEOS -> item.isVideo
                GalleryFilterChip.ANIMATED -> item.mediaFormat.isAnimated
                GalleryFilterChip.PRO_FORMATS -> item.mediaFormat.isProFormat
                GalleryFilterChip.FAVORITES -> item.isFavorite
            }
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                item.displayName.lowercase().contains(q) ||
                item.mediaFormat.badgeLabel.lowercase().contains(q) ||
                (item.cameraModel?.lowercase()?.contains(q) == true) ||
                (item.tagsCsv.lowercase().contains(q))
            matchesFilter && matchesQuery
        }

        filtered.groupBy { Formatters.formatTimelineHeader(it.dateTakenMs) }
            .map { (header, groupItems) -> TimelineSection(header = header, items = groupItems) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albumSummaries: StateFlow<List<AlbumSummary>> = combine(
        userAlbums,
        activeMedia
    ) { albums, media ->
        val smart = listOf(
            AlbumSummary(
                id = VIRTUAL_ALL,
                name = "Semua Media",
                count = media.size,
                coverUri = media.firstOrNull()?.uriString,
                isSmartVirtual = true,
                isPinned = true
            ),
            AlbumSummary(
                id = VIRTUAL_VIDEOS,
                name = "Video",
                count = media.count { it.isVideo },
                coverUri = media.firstOrNull { it.isVideo }?.uriString,
                isSmartVirtual = true,
                isPinned = true
            ),
            AlbumSummary(
                id = VIRTUAL_FAVORITES,
                name = "Favorit",
                count = media.count { it.isFavorite },
                coverUri = media.firstOrNull { it.isFavorite }?.uriString,
                isSmartVirtual = true
            ),
            AlbumSummary(
                id = VIRTUAL_ANIMATED,
                name = "GIF & WebP",
                count = media.count { it.mediaFormat.isAnimated },
                coverUri = media.firstOrNull { it.mediaFormat.isAnimated }?.uriString,
                isSmartVirtual = true
            ),
            AlbumSummary(
                id = VIRTUAL_PRO,
                name = "RAW, HEIC & SVG",
                count = media.count { it.mediaFormat.isProFormat },
                coverUri = media.firstOrNull { it.mediaFormat.isProFormat }?.uriString,
                isSmartVirtual = true
            )
        )

        val custom = albums.map { album ->
            val albumItems = media.filter { it.albumId == album.id }
            AlbumSummary(
                id = album.id,
                name = album.name,
                count = albumItems.size,
                coverUri = album.coverUriString ?: albumItems.firstOrNull()?.uriString,
                isSmartVirtual = false,
                isPinned = album.isPinned
            )
        }
        smart + custom
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val currentSettings = repository.settings.first()
            repository.purgeExpiredTrashIfEnabled(currentSettings.autoPurgeTrash)
        }
    }

    fun selectFilter(chip: GalleryFilterChip) {
        _selectedFilter.value = chip
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSelection(id: String) {
        val current = _selectedIds.value
        _selectedIds.value = if (id in current) current - id else current + id
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun selectAll(ids: List<String>) {
        _selectedIds.value = ids.toSet()
    }

    fun importMedia(
        uris: List<Uri>,
        takePersistablePermission: Boolean,
        copyToAppStorage: Boolean = false,
        albumId: String? = null
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            repository.importMediaUris(uris, takePersistablePermission, copyToAppStorage, albumId)
                .onSuccess { count ->
                    _messages.tryEmit("$count media berhasil ditambahkan ke galeri")
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Gagal mengimpor media")
                }
        }
    }

    fun toggleFavorite(ids: List<String>, favorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(ids, favorite)
        }
    }

    fun moveSelectedToTrash(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.moveToTrash(ids)
            clearSelection()
            _messages.tryEmit("${ids.size} item dipindahkan ke Sampah")
        }
    }

    fun restoreFromTrash(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.restoreFromTrash(ids)
            _messages.tryEmit("${ids.size} item dipulihkan ke Galeri")
        }
    }

    fun deletePermanently(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.deletePermanently(ids)
            _messages.tryEmit("${ids.size} item dihapus permanen")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            _messages.tryEmit("Sampah berhasil dikosongkan")
        }
    }

    fun moveItemsToVault(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.setLocked(ids, locked = true)
            clearSelection()
            _messages.tryEmit("${ids.size} item dikunci ke Brankas Pribadi")
        }
    }

    fun unlockItemsFromVault(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.setLocked(ids, locked = false)
            _messages.tryEmit("${ids.size} item dikeluarkan dari Brankas")
        }
    }

    fun assignAlbum(ids: List<String>, albumId: String?) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.assignAlbum(ids, albumId)
            clearSelection()
            _messages.tryEmit("Item diperbarui ke album")
        }
    }

    fun createAlbum(name: String) {
        viewModelScope.launch {
            repository.createAlbum(name)
                .onSuccess { _messages.tryEmit("Album \"${it.name}\" dibuat") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal membuat album") }
        }
    }

    fun renameAlbum(albumId: String, newName: String) {
        viewModelScope.launch {
            repository.renameAlbum(albumId, newName)
            _messages.tryEmit("Nama album diperbarui")
        }
    }

    fun deleteAlbum(albumId: String) {
        viewModelScope.launch {
            repository.deleteAlbum(albumId)
            _messages.tryEmit("Album dihapus (media tetap di Galeri)")
        }
    }

    fun saveEditedPhoto(
        sourceItem: MediaItemEntity,
        params: PhotoEditParams,
        onSaved: (MediaItemEntity) -> Unit
    ) {
        viewModelScope.launch {
            _isSavingEdit.value = true
            repository.saveEditedPhoto(sourceItem, params)
                .onSuccess { newItem ->
                    _isSavingEdit.value = false
                    _messages.tryEmit("Salinan edit disimpan: ${newItem.displayName}")
                    onSaved(newItem)
                }
                .onFailure { err ->
                    _isSavingEdit.value = false
                    _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan hasil edit")
                }
        }
    }

    // Real-time Firebase Firestore Cloud Sync
    fun syncToFirebaseCloud() {
        viewModelScope.launch {
            val items = activeMedia.value
            val albums = userAlbums.value
            if (items.isEmpty() && albums.isEmpty()) {
                _cloudSyncState.value = CloudSyncUiState.Error("Tambahkan media terlebih dahulu sebelum sinkronisasi.")
                return@launch
            }
            val existingCloud = (cloudMediaState.value as? CloudItemsUiState.Success)?.items ?: emptyList()
            _cloudSyncState.value = CloudSyncUiState.Running(0, items.size.coerceAtLeast(1), "Menghubungkan Firebase Firestore...")

            cloudRepository.syncMediaAndAlbumsToCloud(
                userId = currentUserId,
                localItems = items,
                localAlbums = albums,
                existingCloudMedia = existingCloud,
                onProgress = { cur, total, label ->
                    _cloudSyncState.value = CloudSyncUiState.Running(cur, total, label)
                }
            ).onSuccess { result ->
                repository.markItemsCloudSynced(result.syncedIds)
                repository.recordCloudSyncLog(
                    archiveName = "Firebase Firestore Cloud",
                    direction = "BACKUP",
                    itemCount = result.syncedIds.size,
                    deduplicatedCount = result.deduplicatedCount,
                    totalBytes = items.sumOf { it.sizeBytes },
                    encrypted = true,
                    summaryNote = "Firebase Sync • ${result.uploadedCount} baru, ${result.deduplicatedCount} deduplikasi"
                )
                _cloudSyncState.value = CloudSyncUiState.Success(
                    "Sinkronisasi Firebase selesai: ${result.uploadedCount} media diunggah, ${result.deduplicatedCount} duplikat dilewati."
                )
            }.onFailure { err ->
                _cloudSyncState.value = CloudSyncUiState.Error(
                    err.localizedMessage ?: "Gagal menyinkronkan ke Firebase Cloud"
                )
            }
        }
    }

    fun deleteCloudItem(mediaId: String) {
        viewModelScope.launch {
            cloudRepository.deleteCloudMedia(currentUserId, mediaId)
                .onSuccess { _messages.tryEmit("Item dihapus dari Firebase Cloud") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menghapus item cloud") }
        }
    }

    // Encrypted .ogcloud Archive Backup & Restore (SAF / Google Drive)
    fun exportEncryptedCloudBackup(targetUri: Uri, archiveName: String, passphrase: String) {
        viewModelScope.launch {
            val items = activeMedia.value
            val albums = userAlbums.value
            val optimizeWebp = settings.value.cloudCompressWebP
            _cloudSyncState.value = CloudSyncUiState.Running(0, items.size, "Menyiapkan enkripsi AES-256...")

            repository.exportEncryptedCloudBackup(
                targetUri = targetUri,
                archiveName = archiveName,
                passphrase = passphrase,
                items = items,
                albums = albums,
                optimizePhotosToWebP = optimizeWebp,
                onProgress = { cur, total, label ->
                    _cloudSyncState.value = CloudSyncUiState.Running(cur, total, label)
                }
            ).onSuccess { summary ->
                val savedStr = Formatters.formatFileSize(summary.savedByDedupOrCompressionBytes)
                _cloudSyncState.value = CloudSyncUiState.Success(
                    "Cadangan arsip terenkripsi selesai: ${summary.exportedCount} media, ${summary.deduplicatedCount} duplikat dideduplikasi (hemat $savedStr)."
                )
            }.onFailure { err ->
                _cloudSyncState.value = CloudSyncUiState.Error(
                    err.localizedMessage ?: "Gagal membuat cadangan arsip"
                )
            }
        }
    }

    fun restoreEncryptedCloudBackup(sourceUri: Uri, archiveName: String, passphrase: String) {
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncUiState.Running(0, 1, "Mendekripsi arsip cloud...")
            repository.restoreEncryptedCloudBackup(
                sourceUri = sourceUri,
                archiveName = archiveName,
                passphrase = passphrase,
                onProgress = { cur, total, label ->
                    _cloudSyncState.value = CloudSyncUiState.Running(cur, total, label)
                }
            ).onSuccess { summary ->
                _cloudSyncState.value = CloudSyncUiState.Success(
                    "Pemulihan selesai: ${summary.restoredItems.size} media dipulihkan, ${summary.skippedDuplicates} duplikat sudah ada."
                )
            }.onFailure { err ->
                _cloudSyncState.value = CloudSyncUiState.Error(
                    err.localizedMessage ?: "Gagal memulihkan cadangan arsip"
                )
            }
        }
    }

    fun resetCloudSyncState() {
        _cloudSyncState.value = CloudSyncUiState.Idle
    }

    // Vault PIN
    fun setVaultPin(pin: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.setVaultPin(pin)
            _vaultUnlocked.value = true
            _messages.tryEmit("PIN Brankas berhasil diatur")
            onComplete()
        }
    }

    fun verifyVaultPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.verifyVaultPin(pin)
            _vaultUnlocked.value = ok
            onResult(ok)
        }
    }

    fun lockVault() {
        _vaultUnlocked.value = false
    }

    // Settings
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun setGridColumns(columns: Int) {
        viewModelScope.launch { repository.setGridColumns(columns) }
    }

    fun setCloudCompressWebP(enabled: Boolean) {
        viewModelScope.launch { repository.setCloudCompressWebP(enabled) }
    }

    fun setAutoPurgeTrash(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoPurgeTrash(enabled) }
    }

    fun itemsForAlbum(albumId: String, allItems: List<MediaItemEntity>): List<MediaItemEntity> {
        return when (albumId) {
            VIRTUAL_ALL -> allItems
            VIRTUAL_VIDEOS -> allItems.filter { it.isVideo }
            VIRTUAL_FAVORITES -> allItems.filter { it.isFavorite }
            VIRTUAL_ANIMATED -> allItems.filter { it.mediaFormat.isAnimated }
            VIRTUAL_PRO -> allItems.filter { it.mediaFormat.isProFormat }
            else -> allItems.filter { it.albumId == albumId }
        }
    }

    companion object {
        private const val TAG = "GalleryVM"
        const val VIRTUAL_ALL = "__virtual_all__"
        const val VIRTUAL_VIDEOS = "__virtual_videos__"
        const val VIRTUAL_FAVORITES = "__virtual_favorites__"
        const val VIRTUAL_ANIMATED = "__virtual_animated__"
        const val VIRTUAL_PRO = "__virtual_pro__"

        fun factory(
            repository: GalleryRepository,
            cloudRepository: FirestoreCloudSyncRepository,
            currentUserId: String
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GalleryViewModel(repository, cloudRepository, currentUserId) as T
                }
            }
    }
}
