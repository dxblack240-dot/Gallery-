package com.example.ui

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.media.AudioExportResult
import com.example.data.media.CollageLayoutMode
import com.example.data.media.MediaAnalyzerEngine
import com.example.data.media.PhotoEditParams
import com.example.data.media.VideoEditConfig
import com.example.data.model.AlbumEntity
import com.example.data.model.GalleryFilterChip
import com.example.data.model.GallerySortOrder
import com.example.data.model.MediaItemEntity
import com.example.data.model.SyncLogEntity
import com.example.data.model.TimelineGroupingMode
import com.example.data.prefs.GallerySettings
import com.example.data.repo.GalleryRepository
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CornerStyle
import com.example.ui.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class AlbumSummary(
    val id: String,
    val name: String,
    val count: Int,
    val coverUri: String?,
    val isSmartVirtual: Boolean,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val groupName: String? = null,
    val isEssential: Boolean = false
)

@Immutable
data class StoryCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUri: String?,
    val items: List<MediaItemEntity>
)

sealed interface CloudSyncUiState {
    data object Idle : CloudSyncUiState
    data class Running(val current: Int, val total: Int, val label: String) : CloudSyncUiState
    data class Success(val message: String) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

@Immutable
data class TimelineSection(
    val header: String,
    val items: List<MediaItemEntity>
)

class GalleryViewModel(
    private val repository: GalleryRepository
) : ViewModel() {

    val activeMedia: StateFlow<List<MediaItemEntity>> = repository.activeMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

    val trashedMedia: StateFlow<List<MediaItemEntity>> = repository.trashedMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

    val lockedMedia: StateFlow<List<MediaItemEntity>> = repository.lockedMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

    val userAlbums: StateFlow<List<AlbumEntity>> = repository.albums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

    val syncLogs: StateFlow<List<SyncLogEntity>> = repository.syncLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

    val settings: StateFlow<GallerySettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), GallerySettings())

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

    private val _decryptedVaultUriMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val decryptedVaultUriMap: StateFlow<Map<String, String>> = _decryptedVaultUriMap.asStateFlow()

    private val _isSavingEdit = MutableStateFlow(false)
    val isSavingEdit: StateFlow<Boolean> = _isSavingEdit.asStateFlow()

    private val _videoExportProgress = MutableStateFlow<Float?>(null)
    val videoExportProgress: StateFlow<Float?> = _videoExportProgress.asStateFlow()

    private val _audioConvertProgress = MutableStateFlow<Float?>(null)
    val audioConvertProgress: StateFlow<Float?> = _audioConvertProgress.asStateFlow()

    private val _convertedAudioResult = MutableStateFlow<AudioExportResult?>(null)
    val convertedAudioResult: StateFlow<AudioExportResult?> = _convertedAudioResult.asStateFlow()

    private val _aiScanProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val aiScanProgress: StateFlow<Pair<Int, Int>?> = _aiScanProgress.asStateFlow()

    private val _copiedEditPreset = MutableStateFlow<PhotoEditParams?>(null)
    val copiedEditPreset: StateFlow<PhotoEditParams?> = _copiedEditPreset.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val visibleActiveMedia: StateFlow<List<MediaItemEntity>> = combine(
        activeMedia,
        userAlbums,
        settings
    ) { media, albums, prefs ->
        val hiddenIds = albums.filter { it.isHidden }.map { it.id }.toSet()
        val unhidden = if (prefs.showHiddenAlbums) media else media.filter { it.albumId !in hiddenIds }
        sortMediaList(unhidden, prefs.sortOrder)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

    val filteredTimelineSections: StateFlow<List<TimelineSection>> = combine(
        visibleActiveMedia,
        selectedFilter,
        searchQuery,
        settings
    ) { items, filter, query, prefs ->
        val filtered = filterAndSearchMedia(items, filter, query)
        filtered.groupBy { Formatters.formatTimelineHeader(it.dateTakenMs, prefs.groupingMode) }
            .map { (header, groupItems) -> TimelineSection(header = header, items = groupItems) }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

    val albumSummaries: StateFlow<List<AlbumSummary>> = combine(
        userAlbums,
        activeMedia,
        settings
    ) { albums, media, prefs ->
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

        val visibleCustomAlbums = albums
            .filter { prefs.showHiddenAlbums || !it.isHidden }
            .filter { !prefs.essentialAlbumsOnly || it.isEssential || it.isPinned }
        val custom = visibleCustomAlbums
            .sortedWith(compareByDescending<AlbumEntity> { it.isPinned }.thenByDescending { it.createdAtMs })
            .map { album ->
                val albumItems = media.filter { it.albumId == album.id }
                AlbumSummary(
                    id = album.id,
                    name = album.name,
                    count = albumItems.size,
                    coverUri = album.coverUriString ?: albumItems.firstOrNull()?.uriString,
                    isSmartVirtual = false,
                    isPinned = album.isPinned,
                    isHidden = album.isHidden,
                    groupName = album.groupName,
                    isEssential = album.isEssential
                )
            }
        val displayedSmart = if (prefs.essentialAlbumsOnly) {
            smart.filter { it.id == VIRTUAL_ALL || it.id == VIRTUAL_VIDEOS || it.id == VIRTUAL_FAVORITES }
        } else smart
        displayedSmart + custom
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

    val storyCollections: StateFlow<List<StoryCollection>> = combine(
        visibleActiveMedia,
        userAlbums
    ) { media, _ ->
        buildStories(media)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

    val duplicateGroups: StateFlow<List<List<MediaItemEntity>>> = combine(activeMedia) { (media) ->
        MediaAnalyzerEngine.findDuplicateGroups(media)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

    val blurryPhotos: StateFlow<List<MediaItemEntity>> = combine(activeMedia) { (media) ->
        MediaAnalyzerEngine.findBlurryPhotos(media)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(2000), emptyList())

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

    fun setSelection(id: String, selected: Boolean) {
        val current = _selectedIds.value
        _selectedIds.value = if (selected) current + id else current - id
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
                .onSuccess { imported ->
                    _messages.tryEmit("${imported.size} media berhasil ditambahkan ke galeri")
                    // Background ML Kit indexing (faces, objects, OCR) capped per import batch to preserve low background RAM
                    val batch = imported.take(6)
                    if (batch.isNotEmpty()) {
                        repository.analyzeItems(batch)
                    }
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Gagal mengimpor media")
                }
        }
    }

    fun scanAllLibraryWithAi() {
        if (_aiScanProgress.value != null) return
        viewModelScope.launch {
            val target = activeMedia.value.filter { !it.isVideo }
            if (target.isEmpty()) {
                _messages.tryEmit("Tidak ada foto untuk dipindai.")
                return@launch
            }
            _aiScanProgress.value = 0 to target.size
            val done = repository.analyzeItems(target) { cur, total ->
                _aiScanProgress.value = cur to total
            }
            _aiScanProgress.value = null
            _messages.tryEmit("Pemindaian AI selesai untuk $done foto (Wajah, Objek & OCR)")
        }
    }

    fun toggleFavorite(ids: List<String>, favorite: Boolean) {
        viewModelScope.launch { repository.toggleFavorite(ids, favorite) }
    }

    fun updateTags(mediaId: String, tagsCsv: String) {
        viewModelScope.launch {
            repository.updateTags(mediaId, tagsCsv)
            _messages.tryEmit("Tag media diperbarui")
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
            val targetItems = activeMedia.value.filter { it.id in ids }
            val count = repository.lockItemsEncrypted(targetItems)
            clearSelection()
            _messages.tryEmit("$count item dienkripsi (AES-256) ke Brankas Pribadi")
        }
    }

    fun unlockItemsFromVault(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val targetItems = lockedMedia.value.filter { it.id in ids }
            val count = repository.unlockItemsDecrypted(targetItems)
            _messages.tryEmit("$count item didekripsi & dikeluarkan dari Brankas")
        }
    }

    fun moveMediaToAlbum(ids: List<String>, albumId: String?) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.assignAlbum(ids, albumId)
            clearSelection()
            _messages.tryEmit("Item dipindahkan ke album")
        }
    }

    fun copyMediaToAlbum(ids: List<String>, albumId: String?) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val targets = activeMedia.value.filter { it.id in ids }
            val count = repository.copyMediaToAlbum(targets, albumId)
            clearSelection()
            _messages.tryEmit("$count item disalin ke album")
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

    fun setAlbumPinned(albumId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.setAlbumPinned(albumId, pinned)
            _messages.tryEmit(if (pinned) "Album disematkan" else "Sematkan album dilepas")
        }
    }

    fun setAlbumHidden(albumId: String, hidden: Boolean) {
        viewModelScope.launch {
            repository.setAlbumHidden(albumId, hidden)
            _messages.tryEmit(if (hidden) "Album disembunyikan" else "Album ditampilkan kembali")
        }
    }

    fun mergeAlbums(sourceAlbumId: String, targetAlbumId: String, deleteSource: Boolean) {
        viewModelScope.launch {
            repository.mergeAlbums(sourceAlbumId, targetAlbumId, deleteSource)
            _messages.tryEmit("Album berhasil digabungkan")
        }
    }

    fun deleteAlbum(albumId: String) {
        viewModelScope.launch {
            repository.deleteAlbum(albumId)
            _messages.tryEmit("Album dihapus (media tetap di Galeri)")
        }
    }

    fun setAlbumGroup(albumId: String, groupName: String?) {
        viewModelScope.launch {
            repository.setAlbumGroup(albumId, groupName)
            val label = groupName?.trim()?.takeIf { it.isNotEmpty() }
            _messages.tryEmit(if (label != null) "Album dimasukkan ke grup \"$label\"" else "Album dikeluarkan dari grup")
        }
    }

    fun setAlbumEssential(albumId: String, essential: Boolean) {
        viewModelScope.launch {
            repository.setAlbumEssential(albumId, essential)
            _messages.tryEmit(if (essential) "Ditandai sebagai Album Penting" else "Dihapus dari Album Penting")
        }
    }

    fun copyEditPreset(params: PhotoEditParams) {
        _copiedEditPreset.value = params.extractTransferablePreset()
        _messages.tryEmit("Pengaturan edit disalin — siap ditempel ke foto lain")
    }

    fun clearCopiedEditPreset() {
        _copiedEditPreset.value = null
    }

    fun applyCopiedEditsToSelection(ids: List<String>) {
        val preset = _copiedEditPreset.value
        if (preset == null) {
            _messages.tryEmit("Belum ada pengaturan edit yang disalin")
            return
        }
        val targets = activeMedia.value.filter { it.id in ids && !it.isVideo }
        if (targets.isEmpty()) {
            _messages.tryEmit("Pilih minimal satu foto untuk ditempel edit")
            return
        }
        viewModelScope.launch {
            _isSavingEdit.value = true
            var successCount = 0
            targets.forEach { item ->
                val result = repository.saveEditedPhoto(item, PhotoEditParams().applyTransferablePreset(preset))
                if (result.isSuccess) successCount++
            }
            _isSavingEdit.value = false
            clearSelection()
            _messages.tryEmit("Edit ditempel & disimpan untuk $successCount foto")
        }
    }

    fun exportPhotosToPdf(ids: List<String>, targetPdfUri: Uri) {
        val targets = activeMedia.value.filter { it.id in ids && !it.isVideo }
        if (targets.isEmpty()) {
            _messages.tryEmit("Pilih minimal satu foto untuk disimpan sebagai PDF")
            return
        }
        viewModelScope.launch {
            _isSavingEdit.value = true
            repository.exportPhotosToPdf(targets, targetPdfUri)
                .onSuccess { pages ->
                    _isSavingEdit.value = false
                    clearSelection()
                    _messages.tryEmit("PDF berhasil disimpan ($pages halaman)")
                }
                .onFailure { err ->
                    _isSavingEdit.value = false
                    _messages.tryEmit(err.localizedMessage ?: "Gagal mengekspor PDF")
                }
        }
    }

    fun setAutoPlayMotionPhotos(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoPlayMotionPhotos(enabled) }
    }

    fun setEssentialAlbumsOnly(enabled: Boolean) {
        viewModelScope.launch { repository.setEssentialAlbumsOnly(enabled) }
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

    fun revertToOriginal(item: MediaItemEntity) {
        viewModelScope.launch {
            repository.revertItemToOriginal(item)
                .onSuccess { _messages.tryEmit("Foto dikembalikan ke versi asli") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal mengembalikan ke asli") }
        }
    }

    fun captureVideoFrame(videoItem: MediaItemEntity, positionMs: Long) {
        viewModelScope.launch {
            repository.captureVideoFrame(videoItem, positionMs)
                .onSuccess { frameItem ->
                    _messages.tryEmit("Frame disimpan sebagai foto: ${frameItem.displayName}")
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Gagal mengambil frame video")
                }
        }
    }

    fun exportEditedVideo(
        primaryItem: MediaItemEntity,
        config: VideoEditConfig,
        onSaved: (MediaItemEntity) -> Unit
    ) {
        viewModelScope.launch {
            _videoExportProgress.value = 0f
            repository.exportEditedVideo(primaryItem, config) { progress ->
                _videoExportProgress.value = progress
            }.onSuccess { savedItem ->
                _videoExportProgress.value = null
                _messages.tryEmit("Video hasil edit disimpan: ${savedItem.displayName}")
                onSaved(savedItem)
            }.onFailure { err ->
                _videoExportProgress.value = null
                _messages.tryEmit(err.localizedMessage ?: "Gagal memproses video")
            }
        }
    }

    fun convertVideoToAudio(
        videoItem: MediaItemEntity,
        trimStartMs: Long = 0L,
        trimEndMs: Long? = null
    ) {
        if (_audioConvertProgress.value != null) return
        viewModelScope.launch {
            _audioConvertProgress.value = 0f
            repository.convertVideoToAudio(videoItem, trimStartMs, trimEndMs) { progress ->
                _audioConvertProgress.value = progress
            }.onSuccess { audio ->
                _audioConvertProgress.value = null
                _convertedAudioResult.value = audio
                _messages.tryEmit("Audio berhasil diekstrak: ${audio.displayName}")
            }.onFailure { err ->
                _audioConvertProgress.value = null
                _messages.tryEmit(err.localizedMessage ?: "Gagal mengonversi video ke audio")
            }
        }
    }

    fun exportAudioToDocumentUri(audioResult: AudioExportResult, targetUri: Uri) {
        viewModelScope.launch {
            repository.exportAudioToDocumentUri(audioResult.uri, targetUri)
                .onSuccess { _messages.tryEmit("File audio (.m4a) berhasil disimpan ke perangkat") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan file audio") }
        }
    }

    fun dismissConvertedAudioResult() {
        _convertedAudioResult.value = null
    }

    fun createCollageOrStitch(
        items: List<MediaItemEntity>,
        layoutMode: CollageLayoutMode,
        spacingPx: Int,
        cornerRadiusPx: Float,
        bgColorArgb: Int,
        onSaved: (MediaItemEntity) -> Unit
    ) {
        viewModelScope.launch {
            _isSavingEdit.value = true
            repository.createCollageOrStitch(items, layoutMode, spacingPx, cornerRadiusPx, bgColorArgb)
                .onSuccess { saved ->
                    _isSavingEdit.value = false
                    _messages.tryEmit("Berhasil disimpan: ${saved.displayName}")
                    onSaved(saved)
                }
                .onFailure { err ->
                    _isSavingEdit.value = false
                    _messages.tryEmit(err.localizedMessage ?: "Gagal membuat kolase")
                }
        }
    }

    fun createAnimatedGif(
        items: List<MediaItemEntity>,
        frameDelayMs: Int,
        onSaved: (MediaItemEntity) -> Unit
    ) {
        viewModelScope.launch {
            _isSavingEdit.value = true
            repository.createAnimatedGif(items, frameDelayMs)
                .onSuccess { saved ->
                    _isSavingEdit.value = false
                    _messages.tryEmit("GIF animasi berhasil dibuat: ${saved.displayName}")
                    onSaved(saved)
                }
                .onFailure { err ->
                    _isSavingEdit.value = false
                    _messages.tryEmit(err.localizedMessage ?: "Gagal membuat GIF animasi")
                }
        }
    }

    // Encrypted .ogcloud Archive Backup & Restore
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

    // Vault PIN + Biometric + Decrypted Cache
    fun setVaultPin(pin: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.setVaultPin(pin)
            unlockVaultAndPrepareDecrypted()
            _messages.tryEmit("PIN Brankas berhasil diatur")
            onComplete()
        }
    }

    fun verifyVaultPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.verifyVaultPin(pin)
            if (ok) unlockVaultAndPrepareDecrypted()
            onResult(ok)
        }
    }

    fun unlockVaultViaBiometric() {
        viewModelScope.launch {
            unlockVaultAndPrepareDecrypted()
        }
    }

    private suspend fun unlockVaultAndPrepareDecrypted() {
        _vaultUnlocked.value = true
        _decryptedVaultUriMap.value = repository.resolveDecryptedVaultMap(lockedMedia.value)
    }

    fun lockVault() {
        _vaultUnlocked.value = false
        _decryptedVaultUriMap.value = emptyMap()
        repository.clearVaultTempCache()
    }

    // Settings & Personalization
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { repository.setDynamicColor(enabled) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { repository.setAccentPreset(preset) }
    fun setCornerStyle(style: CornerStyle) = viewModelScope.launch { repository.setCornerStyle(style) }
    fun setGridColumns(columns: Int) = viewModelScope.launch { repository.setGridColumns(columns) }
    fun setGroupingMode(mode: TimelineGroupingMode) = viewModelScope.launch { repository.setGroupingMode(mode) }
    fun setSortOrder(order: GallerySortOrder) = viewModelScope.launch { repository.setSortOrder(order) }
    fun setBiometricVaultEnabled(enabled: Boolean) = viewModelScope.launch { repository.setBiometricVaultEnabled(enabled) }
    fun setStripLocationOnShare(enabled: Boolean) = viewModelScope.launch { repository.setStripLocationOnShare(enabled) }
    fun setShowHiddenAlbums(enabled: Boolean) = viewModelScope.launch { repository.setShowHiddenAlbums(enabled) }
    fun setCloudCompressWebP(enabled: Boolean) = viewModelScope.launch { repository.setCloudCompressWebP(enabled) }
    fun setAutoPurgeTrash(enabled: Boolean) = viewModelScope.launch { repository.setAutoPurgeTrash(enabled) }

    fun itemsForAlbum(albumId: String, allItems: List<MediaItemEntity>): List<MediaItemEntity> {
        return when {
            albumId == VIRTUAL_ALL -> allItems
            albumId == VIRTUAL_VIDEOS -> allItems.filter { it.isVideo }
            albumId == VIRTUAL_FAVORITES -> allItems.filter { it.isFavorite }
            albumId == VIRTUAL_ANIMATED -> allItems.filter { it.mediaFormat.isAnimated }
            albumId == VIRTUAL_PRO -> allItems.filter { it.mediaFormat.isProFormat }
            albumId.startsWith(STORY_PREFIX) -> {
                val stories = storyCollections.value
                stories.firstOrNull { it.id == albumId }?.items ?: emptyList()
            }
            else -> allItems.filter { it.albumId == albumId }
        }
    }

    fun filterAndSearchMedia(
        items: List<MediaItemEntity>,
        filter: GalleryFilterChip,
        query: String
    ): List<MediaItemEntity> {
        val q = query.trim().lowercase()
        return items.filter { item ->
            val matchesFilter = when (filter) {
                GalleryFilterChip.ALL -> true
                GalleryFilterChip.PHOTOS -> !item.isVideo
                GalleryFilterChip.VIDEOS -> item.isVideo
                GalleryFilterChip.ANIMATED -> item.mediaFormat.isAnimated
                GalleryFilterChip.PRO_FORMATS -> item.mediaFormat.isProFormat
                GalleryFilterChip.MOTION -> item.isMotionPhoto
                GalleryFilterChip.FACES -> item.faceCount > 0
                GalleryFilterChip.FAVORITES -> item.isFavorite
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) return@filter true

            val dateStr = Formatters.formatDateTime(item.dateTakenMs).lowercase()
            val headerStr = Formatters.formatTimelineHeader(item.dateTakenMs, TimelineGroupingMode.DAY).lowercase()
            item.displayName.lowercase().contains(q) ||
                item.mediaFormat.badgeLabel.lowercase().contains(q) ||
                item.cameraModel?.lowercase()?.contains(q) == true ||
                item.locationLabel?.lowercase()?.contains(q) == true ||
                item.tagsCsv.lowercase().contains(q) ||
                item.detectedLabelsCsv.lowercase().contains(q) ||
                item.detectedText.lowercase().contains(q) ||
                dateStr.contains(q) ||
                headerStr.contains(q) ||
                (q in listOf("wajah", "orang", "selfie", "face") && item.faceCount > 0) ||
                (q in listOf("motion", "gerak") && item.isMotionPhoto)
        }
    }

    private fun sortMediaList(items: List<MediaItemEntity>, order: GallerySortOrder): List<MediaItemEntity> {
        return when (order) {
            GallerySortOrder.DATE_DESC -> items.sortedByDescending { it.dateTakenMs }
            GallerySortOrder.DATE_ASC -> items.sortedBy { it.dateTakenMs }
            GallerySortOrder.NAME_ASC -> items.sortedBy { it.displayName.lowercase() }
            GallerySortOrder.SIZE_DESC -> items.sortedByDescending { it.sizeBytes }
        }
    }

    private fun buildStories(items: List<MediaItemEntity>): List<StoryCollection> {
        if (items.isEmpty()) return emptyList()
        val stories = mutableListOf<StoryCollection>()

        val favs = items.filter { it.isFavorite }
        if (favs.isNotEmpty()) {
            stories += StoryCollection(
                id = "${STORY_PREFIX}favorites",
                title = "Momen Favorit Anda",
                subtitle = "${favs.size} kenangan pilihan terbaik",
                coverUri = favs.first().uriString,
                items = favs
            )
        }

        val withFaces = items.filter { it.faceCount > 0 }
        if (withFaces.isNotEmpty()) {
            stories += StoryCollection(
                id = "${STORY_PREFIX}people",
                title = "Potret & Wajah",
                subtitle = "${withFaces.size} foto dengan deteksi wajah AI",
                coverUri = withFaces.first().uriString,
                items = withFaces
            )
        }

        val withLocation = items.filter { it.latitude != null && it.longitude != null }
        if (withLocation.isNotEmpty()) {
            stories += StoryCollection(
                id = "${STORY_PREFIX}trips",
                title = "Jejak Perjalanan GPS",
                subtitle = "${withLocation.size} momen terekam di peta",
                coverUri = withLocation.first().uriString,
                items = withLocation
            )
        }

        val videos = items.filter { it.isVideo }
        if (videos.isNotEmpty()) {
            stories += StoryCollection(
                id = "${STORY_PREFIX}videos",
                title = "Kilas Video",
                subtitle = "${videos.size} klip video siap diputar",
                coverUri = videos.first().uriString,
                items = videos
            )
        }

        // Chronological Month Stories
        items.groupBy { Formatters.formatTimelineHeader(it.dateTakenMs, TimelineGroupingMode.MONTH) }
            .entries
            .take(4)
            .forEach { (monthTitle, monthItems) ->
                if (monthItems.size >= 2) {
                    stories += StoryCollection(
                        id = "${STORY_PREFIX}month_${monthTitle.hashCode()}",
                        title = "Cerita $monthTitle",
                        subtitle = "${monthItems.size} foto & video bulan ini",
                        coverUri = monthItems.first().uriString,
                        items = monthItems
                    )
                }
            }

        return stories
    }

    companion object {
        const val VIRTUAL_ALL = "__virtual_all__"
        const val VIRTUAL_VIDEOS = "__virtual_videos__"
        const val VIRTUAL_FAVORITES = "__virtual_favorites__"
        const val VIRTUAL_ANIMATED = "__virtual_animated__"
        const val VIRTUAL_PRO = "__virtual_pro__"
        const val STORY_PREFIX = "__story_"

        fun factory(repository: GalleryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GalleryViewModel(repository) as T
                }
            }
    }
}
