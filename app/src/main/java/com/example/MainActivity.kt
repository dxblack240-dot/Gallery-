package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.GalleryDatabase
import com.example.data.media.AudioExportResult
import com.example.data.model.MediaItemEntity
import com.example.data.prefs.GalleryPreferences
import com.example.data.repo.GalleryRepository
import com.example.ui.GalleryViewModel
import com.example.ui.components.AddMediaBottomSheet
import com.example.ui.components.AssignAlbumDialog
import com.example.ui.components.CreateAlbumDialog
import com.example.ui.components.EditorialNavItem
import com.example.ui.components.FloatingCapsuleBottomBar
import com.example.ui.components.LongPressBlurPreviewOverlay
import com.example.ui.components.MenuPanelBottomSheet
import com.example.ui.navigation.GalleryRoute
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AlbumsTabScreen
import com.example.ui.screens.CleanerScreen
import com.example.ui.screens.CloudSyncScreen
import com.example.ui.screens.CollageGifScreen
import com.example.ui.screens.MediaViewerScreen
import com.example.ui.screens.PhotoEditorScreen
import com.example.ui.screens.PhotoMapScreen
import com.example.ui.screens.PicturesTabScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.screens.StoriesTabScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.theme.OneGalleryTheme
import com.example.ui.util.Formatters
import com.example.ui.util.TextShareStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = GalleryDatabase.getInstance(applicationContext)
        val prefs = GalleryPreferences(applicationContext)
        val repository = GalleryRepository(applicationContext, db.galleryDao(), prefs)
        val incomingViewUri = if (intent?.action == Intent.ACTION_VIEW) intent.data else null

        setContent {
            val galleryViewModel: GalleryViewModel = viewModel(
                factory = GalleryViewModel.factory(repository)
            )
            val settings by galleryViewModel.settings.collectAsStateWithLifecycle()

            OneGalleryTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                accentPreset = settings.accentPreset,
                cornerStyle = settings.cornerStyle
            ) {
                OneGalleryApp(
                    viewModel = galleryViewModel,
                    incomingViewUri = incomingViewUri
                )
            }
        }
    }
}

private enum class HomeTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String
) {
    PICTURES("Foto", Icons.Outlined.PhotoLibrary, "nav_pictures"),
    ALBUMS("Album", Icons.Outlined.Collections, "nav_albums"),
    STORIES("Cerita", Icons.Outlined.AutoAwesome, "nav_stories"),
    MENU("Menu", Icons.Outlined.Menu, "nav_menu")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OneGalleryApp(
    viewModel: GalleryViewModel,
    incomingViewUri: Uri?
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()

    val activeMedia by viewModel.visibleActiveMedia.collectAsStateWithLifecycle()
    val rawActiveMedia by viewModel.activeMedia.collectAsStateWithLifecycle()
    val trashedMedia by viewModel.trashedMedia.collectAsStateWithLifecycle()
    val lockedMedia by viewModel.lockedMedia.collectAsStateWithLifecycle()
    val userAlbums by viewModel.userAlbums.collectAsStateWithLifecycle()
    val albumSummaries by viewModel.albumSummaries.collectAsStateWithLifecycle()
    val timelineSections by viewModel.filteredTimelineSections.collectAsStateWithLifecycle()
    val storyCollections by viewModel.storyCollections.collectAsStateWithLifecycle()
    val duplicateGroups by viewModel.duplicateGroups.collectAsStateWithLifecycle()
    val blurryPhotos by viewModel.blurryPhotos.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()
    val decryptedVaultUriMap by viewModel.decryptedVaultUriMap.collectAsStateWithLifecycle()
    val isSavingEdit by viewModel.isSavingEdit.collectAsStateWithLifecycle()
    val videoExportProgress by viewModel.videoExportProgress.collectAsStateWithLifecycle()
    val audioConvertProgress by viewModel.audioConvertProgress.collectAsStateWithLifecycle()
    val convertedAudioResult by viewModel.convertedAudioResult.collectAsStateWithLifecycle()
    val aiScanProgress by viewModel.aiScanProgress.collectAsStateWithLifecycle()
    val copiedEditPreset by viewModel.copiedEditPreset.collectAsStateWithLifecycle()

    var pendingTargetAlbumId by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCloudPassphrase by remember { mutableStateOf("") }
    var pendingPdfExportIds by remember { mutableStateOf<List<String>>(emptyList()) }

    var showImportSheet by remember { mutableStateOf(false) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var assignAlbumTargetIds by remember { mutableStateOf<List<String>?>(null) }
    var showQuickCreateAlbum by remember { mutableStateOf(false) }
    var longPressedPreviewItem by remember { mutableStateOf<MediaItemEntity?>(null) }
    var quickInfoItem by remember { mutableStateOf<MediaItemEntity?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importMedia(
                uris = uris,
                takePersistablePermission = true,
                copyToAppStorage = false,
                albumId = pendingTargetAlbumId
            )
        }
        pendingTargetAlbumId = null
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importMedia(
                uris = uris,
                takePersistablePermission = true,
                copyToAppStorage = false,
                albumId = pendingTargetAlbumId
            )
        }
        pendingTargetAlbumId = null
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.importMedia(
                uris = listOf(uri),
                takePersistablePermission = false,
                copyToAppStorage = true,
                albumId = pendingTargetAlbumId
            )
        }
        pendingCameraUri = null
        pendingTargetAlbumId = null
    }

    val cloudBackupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null && pendingCloudPassphrase.isNotEmpty()) {
            val name = Formatters.resolveDisplayName(context, uri, "OneGallery_Backup.ogcloud")
            viewModel.exportEncryptedCloudBackup(uri, name, pendingCloudPassphrase)
        }
        pendingCloudPassphrase = ""
    }

    val cloudRestoreOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && pendingCloudPassphrase.isNotEmpty()) {
            val name = Formatters.resolveDisplayName(context, uri, "OneGallery_Backup.ogcloud")
            viewModel.restoreEncryptedCloudBackup(uri, name, pendingCloudPassphrase)
        }
        pendingCloudPassphrase = ""
    }

    val saveConvertedAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mp4")
    ) { targetUri ->
        val audioResult = convertedAudioResult
        if (targetUri != null && audioResult != null) {
            viewModel.exportAudioToDocumentUri(audioResult, targetUri)
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { targetUri ->
        if (targetUri != null && pendingPdfExportIds.isNotEmpty()) {
            viewModel.exportPhotosToPdf(pendingPdfExportIds, targetUri)
        }
        pendingPdfExportIds = emptyList()
    }

    LaunchedEffect(incomingViewUri) {
        if (incomingViewUri != null) {
            viewModel.importMedia(
                uris = listOf(incomingViewUri),
                takePersistablePermission = false,
                copyToAppStorage = true
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val launchPhotoPicker: (String?) -> Unit = { albumId ->
        pendingTargetAlbumId = albumId
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
        )
    }

    val launchDocumentPicker: (String?) -> Unit = { albumId ->
        pendingTargetAlbumId = albumId
        documentPickerLauncher.launch(arrayOf("image/*", "video/*"))
    }

    val launchCamera: (String?) -> Unit = { albumId ->
        pendingTargetAlbumId = albumId
        val uri = Formatters.createCameraCaptureUri(context)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val openLatestInStudio: (Int) -> Unit = { tabIdx ->
        val latestPhoto = activeMedia.firstOrNull { !it.isVideo }
        if (latestPhoto != null) {
            navController.navigate(GalleryRoute.Editor(mediaId = latestPhoto.id, initialTab = tabIdx))
        } else {
            uiScope.launch {
                snackbarHostState.showSnackbar("Tambahkan foto terlebih dahulu untuk dibuka di Studio Kreatif.")
            }
            showImportSheet = true
        }
    }

    val convertLatestVideoToAudio: () -> Unit = {
        val latestVideo = activeMedia.firstOrNull { it.isVideo }
        if (latestVideo != null) {
            viewModel.convertVideoToAudio(latestVideo)
        } else {
            uiScope.launch {
                snackbarHostState.showSnackbar("Tambahkan video terlebih dahulu untuk dikonversi ke audio.")
            }
            showImportSheet = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = GalleryRoute.Home,
        enterTransition = {
            fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 14 }
        },
        exitTransition = {
            fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 16 }
        },
        popEnterTransition = {
            fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 14 }
        },
        popExitTransition = {
            fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 12 }
        }
    ) {
        composable<GalleryRoute.Home> {
            var currentTabIndex by rememberSaveable { mutableIntStateOf(0) }
            // Bitmask tab yang sudah pernah disusun (bit0=Foto, bit1=Album, bit2=Cerita).
            // Tab yang sudah disusun TIDAK dibuang lagi, jadi pindah tab hanya mengubah alpha (murah).
            var visitedTabsMask by rememberSaveable { mutableIntStateOf(1) }
            val currentTab = HomeTab.entries[currentTabIndex.coerceIn(0, 2)]
            var isCapsuleVisible by remember { mutableStateOf(true) }

            val selectHomeTab: (Int) -> Unit = remember {
                { idx ->
                    val safe = idx.coerceIn(0, 2)
                    visitedTabsMask = visitedTabsMask or (1 shl safe)
                    isCapsuleVisible = true
                    currentTabIndex = safe
                }
            }

            // Siapkan tab lain di latar belakang saat idle supaya ketukan pertama tidak menyusun dari nol.
            LaunchedEffect(Unit) {
                delay(900)
                visitedTabsMask = visitedTabsMask or 2
                delay(700)
                visitedTabsMask = visitedTabsMask or 4
            }

            if (selectedIds.isNotEmpty() && currentTab == HomeTab.PICTURES) {
                BackHandler { viewModel.clearSelection() }
            }

            val capsuleScrollConnection = remember {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (available.y < -12f) {
                            isCapsuleVisible = false
                        } else if (available.y > 12f) {
                            isCapsuleVisible = true
                        }
                        return Offset.Zero
                    }
                }
            }

            val backgroundBlurRadius by animateDpAsState(
                targetValue = if (longPressedPreviewItem != null) 18.dp else 0.dp,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                label = "bg_blur"
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (backgroundBlurRadius > 0.dp) Modifier.blur(backgroundBlurRadius) else Modifier)
                ) {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail && selectedIds.isEmpty()) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    HomeTab.entries.forEachIndexed { index, tab ->
                                        val selected = if (tab == HomeTab.MENU) showMenuSheet else index == currentTabIndex
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = {
                                                if (tab == HomeTab.MENU) showMenuSheet = true
                                                else selectHomeTab(index)
                                            },
                                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .nestedScroll(capsuleScrollConnection)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if ((visitedTabsMask and 1) != 0) KeepAliveHomeTab(active = currentTab == HomeTab.PICTURES) {
                                        PicturesTabScreen(
                                            sections = timelineSections,
                                            allActiveMedia = activeMedia,
                                            selectedFilter = selectedFilter,
                                            searchQuery = searchQuery,
                                            gridColumns = settings.gridColumns,
                                            groupingMode = settings.groupingMode,
                                            sortOrder = settings.sortOrder,
                                            selectedIds = selectedIds,
                                            onSelectFilter = viewModel::selectFilter,
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onSelectGroupingMode = viewModel::setGroupingMode,
                                            onSelectSortOrder = viewModel::setSortOrder,
                                            onSetGridColumns = viewModel::setGridColumns,
                                            onMediaClick = { item ->
                                                navController.navigate(GalleryRoute.Viewer(mediaId = item.id))
                                            },
                                            onLongPressPreview = { item ->
                                                longPressedPreviewItem = item
                                            },
                                            onToggleSelection = viewModel::toggleSelection,
                                            onSetSelection = viewModel::setSelection,
                                            onSelectAll = {
                                                val allVisibleIds = timelineSections.flatMap { it.items }.map { it.id }
                                                viewModel.selectAll(allVisibleIds)
                                            },
                                            onClearSelection = viewModel::clearSelection,
                                            onOpenImportSheet = { showImportSheet = true },
                                            onPickPhotoPickerDirect = { launchPhotoPicker(null) },
                                            onPickDocumentsDirect = { launchDocumentPicker(null) },
                                            onTakePhotoDirect = { launchCamera(null) },
                                            onOpenCloudSync = { navController.navigate(GalleryRoute.CloudSync) },
                                            onOpenSmartSearch = { navController.navigate(GalleryRoute.SmartSearch) },
                                            onOpenCollageGif = { ids ->
                                                navController.navigate(
                                                    GalleryRoute.CollageGif(initialIdsCsv = ids.joinToString(","))
                                                )
                                            },
                                            onFavoriteSelected = {
                                                val ids = selectedIds.toList()
                                                val selectedItems = activeMedia.filter { it.id in selectedIds }
                                                val targetFav = selectedItems.any { !it.isFavorite }
                                                viewModel.toggleFavorite(ids, targetFav)
                                                viewModel.clearSelection()
                                            },
                                            onMoveToAlbumSelected = {
                                                assignAlbumTargetIds = selectedIds.toList()
                                            },
                                            onLockSelected = {
                                                viewModel.moveItemsToVault(selectedIds.toList())
                                            },
                                            onShareSelected = {
                                                val selectedItems = activeMedia.filter { it.id in selectedIds }
                                                uiScope.launch {
                                                    Formatters.shareMediaItemsAsync(
                                                        context = context,
                                                        items = selectedItems,
                                                        stripLocation = settings.stripLocationOnShare
                                                    )
                                                }
                                                viewModel.clearSelection()
                                            },
                                            copiedEditPresetAvailable = copiedEditPreset != null,
                                            onSavePdfSelected = {
                                                val photoIds = activeMedia
                                                    .filter { it.id in selectedIds && !it.isVideo }
                                                    .map { it.id }
                                                if (photoIds.isNotEmpty()) {
                                                    pendingPdfExportIds = photoIds
                                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                                    savePdfLauncher.launch("Galeri_$stamp.pdf")
                                                }
                                            },
                                            onPasteEditsSelected = {
                                                viewModel.applyCopiedEditsToSelection(selectedIds.toList())
                                            },
                                            onDeleteSelected = {
                                                viewModel.moveSelectedToTrash(selectedIds.toList())
                                            }
                                        )
                                    }

                                    if ((visitedTabsMask and 2) != 0) KeepAliveHomeTab(active = currentTab == HomeTab.ALBUMS) {
                                        AlbumsTabScreen(
                                            albums = albumSummaries,
                                            userAlbums = userAlbums,
                                            showHiddenAlbums = settings.showHiddenAlbums,
                                            essentialAlbumsOnly = settings.essentialAlbumsOnly,
                                            sortOrder = settings.sortOrder,
                                            onToggleShowHidden = viewModel::setShowHiddenAlbums,
                                            onToggleEssentialOnly = viewModel::setEssentialAlbumsOnly,
                                            onSelectSortOrder = viewModel::setSortOrder,
                                            onOpenSmartSearch = { navController.navigate(GalleryRoute.SmartSearch) },
                                            onAlbumClick = { summary ->
                                                navController.navigate(
                                                    GalleryRoute.AlbumDetail(
                                                        albumId = summary.id,
                                                        albumName = summary.name
                                                    )
                                                )
                                            },
                                            onCreateAlbum = viewModel::createAlbum,
                                            onRenameAlbum = viewModel::renameAlbum,
                                            onSetAlbumPinned = viewModel::setAlbumPinned,
                                            onSetAlbumHidden = viewModel::setAlbumHidden,
                                            onSetAlbumEssential = viewModel::setAlbumEssential,
                                            onSetAlbumGroup = viewModel::setAlbumGroup,
                                            onMergeAlbums = viewModel::mergeAlbums,
                                            onDeleteAlbum = viewModel::deleteAlbum
                                        )
                                    }

                                    if ((visitedTabsMask and 4) != 0) KeepAliveHomeTab(active = currentTab == HomeTab.STORIES) {
                                        StoriesTabScreen(
                                            activeMedia = activeMedia,
                                            stories = storyCollections,
                                            gridColumns = settings.gridColumns,
                                            onSetGridColumns = viewModel::setGridColumns,
                                            onOpenStory = { story, startSlideshow ->
                                                if (startSlideshow && story.items.isNotEmpty()) {
                                                    navController.navigate(
                                                        GalleryRoute.Viewer(
                                                            mediaId = story.items.first().id,
                                                            scopeAlbumId = story.id,
                                                            startSlideshow = true
                                                        )
                                                    )
                                                } else {
                                                    navController.navigate(
                                                        GalleryRoute.AlbumDetail(story.id, story.title)
                                                    )
                                                }
                                            },
                                            onMediaClick = { item ->
                                                navController.navigate(GalleryRoute.Viewer(mediaId = item.id))
                                            },
                                            onOpenAlbum = { albumId, albumName ->
                                                navController.navigate(GalleryRoute.AlbumDetail(albumId, albumName))
                                            },
                                            onOpenSmartSearch = { navController.navigate(GalleryRoute.SmartSearch) },
                                            onOpenPhotoMap = { navController.navigate(GalleryRoute.PhotoMap) },
                                            onOpenCleaner = { navController.navigate(GalleryRoute.Cleaner) },
                                            onOpenCollageGif = {
                                                navController.navigate(GalleryRoute.CollageGif())
                                            },
                                            onOpenCloudSync = { navController.navigate(GalleryRoute.CloudSync) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floating Capsule Navigation Bar (hides on scroll, slides active pill smoothly)
                    if (!useRail) {
                        val navItems = remember {
                            HomeTab.entries.map { EditorialNavItem(it.label, it.icon, it.testTag) }
                        }
                        FloatingCapsuleBottomBar(
                            items = navItems,
                            selectedIndex = if (showMenuSheet) 3 else currentTabIndex,
                            visibleProvider = { isCapsuleVisible && selectedIds.isEmpty() && longPressedPreviewItem == null },
                            onSelectIndex = { idx ->
                                if (idx == 3) {
                                    showMenuSheet = true
                                } else {
                                    selectHomeTab(idx)
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }

            // Slide-up Panel "Menu" (geser dari bawah)
            if (showMenuSheet) {
                val extraDuplicateCount = remember(duplicateGroups) {
                    duplicateGroups.sumOf { (it.size - 1).coerceAtLeast(0) }
                }
                MenuPanelBottomSheet(
                    settings = settings,
                    favoriteCount = activeMedia.count { it.isFavorite },
                    videoCount = activeMedia.count { it.isVideo },
                    hiddenOrLockedCount = lockedMedia.size + userAlbums.count { it.isHidden },
                    trashCount = trashedMedia.size,
                    duplicateCount = extraDuplicateCount,
                    blurryCount = blurryPhotos.size,
                    geotaggedCount = activeMedia.count { it.latitude != null && it.longitude != null },
                    onDismiss = { showMenuSheet = false },
                    onOpenFavorites = {
                        navController.navigate(
                            GalleryRoute.AlbumDetail(GalleryViewModel.VIRTUAL_FAVORITES, "Favorit")
                        )
                    },
                    onOpenVideos = {
                        navController.navigate(
                            GalleryRoute.AlbumDetail(GalleryViewModel.VIRTUAL_VIDEOS, "Video")
                        )
                    },
                    onOpenHiddenOrVault = { navController.navigate(GalleryRoute.Vault) },
                    onOpenTrash = { navController.navigate(GalleryRoute.Trash) },
                    onOpenStudioEdit = { openLatestInStudio(0) },
                    onOpenStudioSticker = { openLatestInStudio(4) },
                    onOpenStudioEmoji = { openLatestInStudio(4) },
                    onOpenStudioCollage = { navController.navigate(GalleryRoute.CollageGif()) },
                    onSelectTheme = viewModel::setThemeMode,
                    onSelectAccentPreset = viewModel::setAccentPreset,
                    onSelectCornerStyle = viewModel::setCornerStyle,
                    onSelectGridColumns = viewModel::setGridColumns,
                    onOpenPhotoMap = { navController.navigate(GalleryRoute.PhotoMap) },
                    onOpenCleaner = { navController.navigate(GalleryRoute.Cleaner) },
                    onOpenCloudSync = { navController.navigate(GalleryRoute.CloudSync) },
                    onConvertLatestVideoToAudio = convertLatestVideoToAudio,
                    onOpenSettings = { navController.navigate(GalleryRoute.Settings) }
                )
            }
        }

        composable<GalleryRoute.AlbumDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<GalleryRoute.AlbumDetail>()
            val items = remember(rawActiveMedia, route.albumId) {
                viewModel.itemsForAlbum(route.albumId, rawActiveMedia)
            }
            val currentName = userAlbums.firstOrNull { it.id == route.albumId }?.name ?: route.albumName

            val blurRadius by animateDpAsState(
                targetValue = if (longPressedPreviewItem != null) 18.dp else 0.dp,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                label = "album_detail_blur"
            )

            Box(modifier = Modifier.fillMaxSize().then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier)) {
                AlbumDetailScreen(
                    albumId = route.albumId,
                    albumName = currentName,
                    items = items,
                    gridColumns = settings.gridColumns,
                    onBack = { navController.popBackStack() },
                    onMediaClick = { item ->
                        navController.navigate(
                            GalleryRoute.Viewer(mediaId = item.id, scopeAlbumId = route.albumId)
                        )
                    },
                    onLongPressPreview = { item -> longPressedPreviewItem = item },
                    onStartSlideshow = {
                        items.firstOrNull()?.let { firstItem ->
                            navController.navigate(
                                GalleryRoute.Viewer(
                                    mediaId = firstItem.id,
                                    scopeAlbumId = route.albumId,
                                    startSlideshow = true
                                )
                            )
                        }
                    },
                    onAddToThisAlbum = { launchPhotoPicker(route.albumId) },
                    onRenameAlbum = { newName -> viewModel.renameAlbum(route.albumId, newName) },
                    onDeleteAlbum = { viewModel.deleteAlbum(route.albumId) }
                )
            }
        }

        composable<GalleryRoute.Viewer> { backStackEntry ->
            val route = backStackEntry.toRoute<GalleryRoute.Viewer>()
            val scopedItems = remember(rawActiveMedia, activeMedia, lockedMedia, route.scopeAlbumId, route.isVaultScope) {
                when {
                    route.isVaultScope -> lockedMedia
                    route.scopeAlbumId != null -> viewModel.itemsForAlbum(route.scopeAlbumId, rawActiveMedia)
                    else -> activeMedia
                }
            }

            MediaViewerScreen(
                items = scopedItems,
                initialMediaId = route.mediaId,
                isVaultScope = route.isVaultScope,
                startSlideshow = route.startSlideshow,
                autoPlayMotionPhotos = settings.autoPlayMotionPhotos,
                copiedEditPresetAvailable = copiedEditPreset != null,
                decryptedUriMap = if (route.isVaultScope) decryptedVaultUriMap else emptyMap(),
                onBack = { navController.popBackStack() },
                onToggleFavorite = { item ->
                    viewModel.toggleFavorite(listOf(item.id), !item.isFavorite)
                },
                onEditPhoto = { item ->
                    navController.navigate(GalleryRoute.Editor(mediaId = item.id))
                },
                onRemasterPhoto = { item ->
                    navController.navigate(GalleryRoute.Editor(mediaId = item.id, initialTab = 1, initialAutoEnhance = true))
                },
                onEraseObjectsPhoto = { item ->
                    navController.navigate(GalleryRoute.Editor(mediaId = item.id, initialTab = 7))
                },
                onBackgroundBokehPhoto = { item ->
                    navController.navigate(GalleryRoute.Editor(mediaId = item.id, initialTab = 6))
                },
                onPasteEditsToPhoto = { item ->
                    viewModel.applyCopiedEditsToSelection(listOf(item.id))
                },
                onEditVideo = { item ->
                    navController.navigate(GalleryRoute.VideoEditor(mediaId = item.id))
                },
                onConvertVideoToAudio = { item ->
                    viewModel.convertVideoToAudio(item)
                },
                onCaptureVideoFrame = { item, posMs ->
                    viewModel.captureVideoFrame(item, posMs)
                },
                onRevertToOriginal = { item ->
                    viewModel.revertToOriginal(item)
                },
                onUpdateTags = { item, tagsCsv ->
                    viewModel.updateTags(item.id, tagsCsv)
                },
                onShare = { item, stripOverride, captionText, captionStyle ->
                    uiScope.launch {
                        Formatters.shareMediaItemsAsync(
                            context = context,
                            items = listOf(item),
                            stripLocation = stripOverride ?: settings.stripLocationOnShare,
                            captionText = captionText,
                            captionStyle = captionStyle
                        )
                    }
                },
                onShareStyledTextOnly = { rawText, style, label ->
                    Formatters.shareStyledText(
                        context = context,
                        rawText = rawText,
                        style = style,
                        metadataLabel = label
                    )
                },
                onMoveToAlbum = { item ->
                    assignAlbumTargetIds = listOf(item.id)
                },
                onToggleVaultLock = { item ->
                    if (route.isVaultScope) {
                        viewModel.unlockItemsFromVault(listOf(item.id))
                    } else {
                        viewModel.moveItemsToVault(listOf(item.id))
                    }
                    if (scopedItems.size <= 1) navController.popBackStack()
                },
                onDelete = { item ->
                    viewModel.moveSelectedToTrash(listOf(item.id))
                    if (scopedItems.size <= 1) navController.popBackStack()
                }
            )
        }

        composable<GalleryRoute.Editor> { backStackEntry ->
            val route = backStackEntry.toRoute<GalleryRoute.Editor>()
            val targetItem = remember(rawActiveMedia, lockedMedia, route.mediaId) {
                (rawActiveMedia + lockedMedia).firstOrNull { it.id == route.mediaId }
            }

            if (targetItem != null) {
                PhotoEditorScreen(
                    item = targetItem,
                    isSaving = isSavingEdit,
                    initialTab = route.initialTab,
                    initialAutoEnhance = route.initialAutoEnhance,
                    copiedEditPreset = copiedEditPreset,
                    onCopyEdits = viewModel::copyEditPreset,
                    onCancel = { navController.popBackStack() },
                    onSaveCopy = { editParams ->
                        viewModel.saveEditedPhoto(targetItem, editParams) { savedItem ->
                            navController.popBackStack()
                            navController.navigate(GalleryRoute.Viewer(mediaId = savedItem.id)) {
                                launchSingleTop = true
                            }
                        }
                    }
                )
            } else {
                LaunchedEffect(Unit) { navController.popBackStack() }
            }
        }

        composable<GalleryRoute.VideoEditor> { backStackEntry ->
            val route = backStackEntry.toRoute<GalleryRoute.VideoEditor>()
            val targetItem = remember(rawActiveMedia, route.mediaId) {
                rawActiveMedia.firstOrNull { it.id == route.mediaId && it.isVideo }
            }
            val allVideos = remember(rawActiveMedia) {
                rawActiveMedia.filter { it.isVideo }
            }

            if (targetItem != null) {
                VideoEditorScreen(
                    primaryItem = targetItem,
                    allVideos = allVideos,
                    exportProgress = videoExportProgress,
                    audioConvertProgress = audioConvertProgress,
                    onCancel = { navController.popBackStack() },
                    onExportVideo = { config ->
                        viewModel.exportEditedVideo(targetItem, config) { savedItem ->
                            navController.popBackStack()
                            navController.navigate(GalleryRoute.Viewer(mediaId = savedItem.id)) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onConvertToAudio = { trimStartMs, trimEndMs ->
                        viewModel.convertVideoToAudio(targetItem, trimStartMs, trimEndMs)
                    }
                )
            } else {
                LaunchedEffect(Unit) { navController.popBackStack() }
            }
        }

        composable<GalleryRoute.CollageGif> { backStackEntry ->
            val route = backStackEntry.toRoute<GalleryRoute.CollageGif>()
            val allPhotos = remember(activeMedia) {
                activeMedia.filter { !it.isVideo }
            }
            val initialIds = remember(route.initialIdsCsv) {
                route.initialIdsCsv.split(",").filter { it.isNotBlank() }
            }

            CollageGifScreen(
                allPhotos = allPhotos,
                initialIds = initialIds,
                startWithGif = route.startWithGif,
                isSaving = isSavingEdit,
                onBack = { navController.popBackStack() },
                onCreateCollage = { items, layout, spacing, radius, bgColor ->
                    viewModel.createCollageOrStitch(items, layout, spacing, radius, bgColor) { saved ->
                        navController.popBackStack()
                        navController.navigate(GalleryRoute.Viewer(mediaId = saved.id))
                    }
                },
                onCreateGif = { items, delayMs ->
                    viewModel.createAnimatedGif(items, delayMs) { saved ->
                        navController.popBackStack()
                        navController.navigate(GalleryRoute.Viewer(mediaId = saved.id))
                    }
                }
            )
        }

        composable<GalleryRoute.SmartSearch> {
            SmartSearchScreen(
                allMedia = activeMedia,
                query = searchQuery,
                selectedFilter = selectedFilter,
                sortOrder = settings.sortOrder,
                gridColumns = settings.gridColumns,
                aiScanProgress = aiScanProgress,
                filterAndSearch = viewModel::filterAndSearchMedia,
                onQueryChange = viewModel::updateSearchQuery,
                onSelectFilter = viewModel::selectFilter,
                onSelectSortOrder = viewModel::setSortOrder,
                onScanAi = viewModel::scanAllLibraryWithAi,
                onMediaClick = { item ->
                    navController.navigate(GalleryRoute.Viewer(mediaId = item.id))
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable<GalleryRoute.PhotoMap> {
            PhotoMapScreen(
                activeMedia = activeMedia,
                onBack = { navController.popBackStack() },
                onMediaClick = { item ->
                    navController.navigate(GalleryRoute.Viewer(mediaId = item.id))
                }
            )
        }

        composable<GalleryRoute.Cleaner> {
            CleanerScreen(
                duplicateGroups = duplicateGroups,
                blurryPhotos = blurryPhotos,
                onMoveToTrash = viewModel::moveSelectedToTrash,
                onRescanAiAndBlur = viewModel::scanAllLibraryWithAi,
                onMediaClick = { item ->
                    navController.navigate(GalleryRoute.Viewer(mediaId = item.id))
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable<GalleryRoute.Trash> {
            TrashScreen(
                trashedItems = trashedMedia,
                gridColumns = settings.gridColumns,
                onBack = { navController.popBackStack() },
                onRestoreItem = { viewModel.restoreFromTrash(listOf(it.id)) },
                onDeletePermanently = { viewModel.deletePermanently(listOf(it.id)) },
                onEmptyTrash = viewModel::emptyTrash
            )
        }

        composable<GalleryRoute.Vault> {
            VaultScreen(
                hasPin = settings.hasVaultPin,
                isUnlocked = vaultUnlocked,
                biometricEnabled = settings.biometricVaultEnabled,
                lockedItems = lockedMedia,
                decryptedUriMap = decryptedVaultUriMap,
                gridColumns = settings.gridColumns,
                onBack = { navController.popBackStack() },
                onSetPin = { pin -> viewModel.setVaultPin(pin) {} },
                onVerifyPin = viewModel::verifyVaultPin,
                onUnlockWithBiometric = viewModel::unlockVaultViaBiometric,
                onLockVault = viewModel::lockVault,
                onMediaClick = { item ->
                    navController.navigate(
                        GalleryRoute.Viewer(mediaId = item.id, isVaultScope = true)
                    )
                },
                onUnlockItem = { item -> viewModel.unlockItemsFromVault(listOf(item.id)) }
            )
        }

        composable<GalleryRoute.CloudSync> {
            CloudSyncScreen(
                activeMedia = activeMedia,
                syncLogs = syncLogs,
                settings = settings,
                syncState = cloudSyncState,
                onBack = { navController.popBackStack() },
                onToggleCompressWebP = viewModel::setCloudCompressWebP,
                onStartEncryptedBackup = { passphrase ->
                    pendingCloudPassphrase = passphrase
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                    cloudBackupCreateLauncher.launch("OneGallery_$stamp.ogcloud")
                },
                onStartEncryptedRestore = { passphrase ->
                    pendingCloudPassphrase = passphrase
                    cloudRestoreOpenLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                },
                onDismissSyncMessage = viewModel::resetCloudSyncState
            )
        }

        composable<GalleryRoute.Settings> {
            SettingsScreen(
                settings = settings,
                onBack = { navController.popBackStack() },
                onSelectTheme = viewModel::setThemeMode,
                onToggleDynamicColor = viewModel::setDynamicColor,
                onSelectAccentPreset = viewModel::setAccentPreset,
                onSelectCornerStyle = viewModel::setCornerStyle,
                onSelectGridColumns = viewModel::setGridColumns,
                onSelectGroupingMode = viewModel::setGroupingMode,
                onSelectSortOrder = viewModel::setSortOrder,
                onToggleBiometricVault = viewModel::setBiometricVaultEnabled,
                onToggleStripLocationOnShare = viewModel::setStripLocationOnShare,
                onToggleShowHiddenAlbums = viewModel::setShowHiddenAlbums,
                onToggleAutoPurgeTrash = viewModel::setAutoPurgeTrash,
                onToggleCloudCompressWebP = viewModel::setCloudCompressWebP,
                onToggleAutoPlayMotionPhotos = viewModel::setAutoPlayMotionPhotos
            )
        }
    }

    // Long-Press Blurred Context Preview Overlay (Bagikan · Favorit · Edit · Info · Hapus)
    LongPressBlurPreviewOverlay(
        item = longPressedPreviewItem,
        onDismiss = { longPressedPreviewItem = null },
        onShare = { item ->
            uiScope.launch {
                Formatters.shareMediaItemsAsync(
                    context = context,
                    items = listOf(item),
                    stripLocation = settings.stripLocationOnShare
                )
            }
        },
        onToggleFavorite = { item ->
            viewModel.toggleFavorite(listOf(item.id), !item.isFavorite)
        },
        onEdit = { item ->
            if (item.isVideo) {
                navController.navigate(GalleryRoute.VideoEditor(mediaId = item.id))
            } else {
                navController.navigate(GalleryRoute.Editor(mediaId = item.id))
            }
        },
        onShowInfo = { item ->
            quickInfoItem = item
        },
        onDelete = { item ->
            viewModel.moveSelectedToTrash(listOf(item.id))
        }
    )

    // Quick Info Bottom Sheet when "Info" chosen from Long-Press Menu
    quickInfoItem?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { quickInfoItem = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 8.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Informasi Media", style = MaterialTheme.typography.titleLarge)
                QuickInfoRow("Nama Berkas", item.displayName)
                QuickInfoRow("Format", "${item.mediaFormat.badgeLabel} (${item.mimeType})")
                QuickInfoRow("Ukuran", Formatters.formatFileSize(item.sizeBytes))
                if (item.width > 0 && item.height > 0) {
                    QuickInfoRow("Resolusi", "${item.width} x ${item.height}")
                }
                QuickInfoRow("Tanggal", Formatters.formatDateTime(item.dateTakenMs))
                item.cameraModel?.let { QuickInfoRow("Kamera", it) }
                item.locationLabel?.let { QuickInfoRow("Lokasi GPS", it) }
            }
        }
    }

    if (showImportSheet) {
        AddMediaBottomSheet(
            onDismiss = { showImportSheet = false },
            onPickPhotoPicker = { launchPhotoPicker(null) },
            onPickDocuments = { launchDocumentPicker(null) },
            onTakePhoto = { launchCamera(null) }
        )
    }

    assignAlbumTargetIds?.let { targetIds ->
        AssignAlbumDialog(
            albums = userAlbums,
            onDismiss = { assignAlbumTargetIds = null },
            onSelectAlbum = { albumId, copyInsteadOfMove ->
                if (copyInsteadOfMove) {
                    viewModel.copyMediaToAlbum(targetIds, albumId)
                } else {
                    viewModel.moveMediaToAlbum(targetIds, albumId)
                }
                assignAlbumTargetIds = null
            },
            onCreateNewAlbum = {
                showQuickCreateAlbum = true
            }
        )
    }

    if (showQuickCreateAlbum) {
        CreateAlbumDialog(
            onDismiss = { showQuickCreateAlbum = false },
            onConfirm = { name ->
                viewModel.createAlbum(name)
                showQuickCreateAlbum = false
            }
        )
    }

    audioConvertProgress?.let { progress ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 72.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Audiotrack,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Mengekstrak Audio (.m4a)...",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "${(progress * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    convertedAudioResult?.let { audioResult ->
        ConvertedAudioReadyDialog(
            audioResult = audioResult,
            onDismiss = viewModel::dismissConvertedAudioResult,
            onSaveToDevice = {
                saveConvertedAudioLauncher.launch(audioResult.displayName)
            },
            onShare = {
                Formatters.shareAudioFile(
                    context = context,
                    audioUri = audioResult.uri,
                    title = "Bagikan ${audioResult.displayName}"
                )
            }
        )
    }
}

@Composable
private fun ConvertedAudioReadyDialog(
    audioResult: AudioExportResult,
    onDismiss: () -> Unit,
    onSaveToDevice: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isPlaying by remember { mutableStateOf(false) }

    val audioPlayer = remember(audioResult.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(audioResult.uri))
            repeatMode = Player.REPEAT_MODE_OFF
            prepare()
        }
    }

    DisposableEffect(audioPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    isPlaying = false
                    audioPlayer.seekTo(0L)
                    audioPlayer.pause()
                }
            }
        }
        audioPlayer.addListener(listener)
        onDispose {
            audioPlayer.removeListener(listener)
            audioPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, audioPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                audioPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Audiotrack,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Audio Siap (.m4a)")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                if (isPlaying) audioPlayer.pause() else audioPlayer.play()
                            },
                            modifier = Modifier.testTag("audio_preview_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Jeda audio" else "Putar audio"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = audioResult.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${Formatters.formatDuration(audioResult.durationMs)} · ${Formatters.formatFileSize(audioResult.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    text = "Track audio AAC diekstrak langsung dari video tanpa menurunkan kejernihan suara.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSaveToDevice,
                modifier = Modifier.testTag("save_audio_m4a_button")
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simpan .m4a")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_audio_m4a_button")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Bagikan")
                }
                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        }
    )
}

@Composable
private fun QuickInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.62f)
        )
    }
}


/**
 * Menjaga tab tetap hidup di komposisi. Tab non-aktif hanya disembunyikan lewat alpha (fase Draw),
 * disembunyikan dari aksesibilitas dan tidak menerima sentuhan. Posisi scroll & gambar tetap terjaga.
 */
@Composable
private fun KeepAliveHomeTab(
    active: Boolean,
    content: @Composable () -> Unit
) {
    val tabAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
        label = "home_tab_alpha"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (active) 1f else 0f)
            .graphicsLayer { alpha = tabAlpha }
            .then(
                if (active) {
                    Modifier
                } else {
                    Modifier
                        .clearAndSetSemantics { }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                }
            )
    ) {
        content()
    }
}
