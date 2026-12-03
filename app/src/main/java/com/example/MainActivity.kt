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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.GalleryDatabase
import com.example.data.model.CloudSyncState
import com.example.data.prefs.GalleryPreferences
import com.example.data.repo.GalleryRepository
import com.example.ui.GalleryViewModel
import com.example.ui.components.AddMediaBottomSheet
import com.example.ui.components.AssignAlbumDialog
import com.example.ui.components.CreateAlbumDialog
import com.example.ui.navigation.GalleryRoute
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AlbumsTabScreen
import com.example.ui.screens.CleanerScreen
import com.example.ui.screens.CloudSyncScreen
import com.example.ui.screens.CollageGifScreen
import com.example.ui.screens.MediaViewerScreen
import com.example.ui.screens.MenuTabScreen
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
                dynamicColor = settings.dynamicColor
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
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PICTURES("Foto", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary, "nav_pictures"),
    ALBUMS("Album", Icons.Filled.Collections, Icons.Outlined.Collections, "nav_albums"),
    STORIES("Cerita", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_stories"),
    MENU("Menu", Icons.Filled.Menu, Icons.Outlined.Menu, "nav_menu")
}

@Composable
private fun OneGalleryApp(
    viewModel: GalleryViewModel,
    incomingViewUri: Uri?
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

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
    val aiScanProgress by viewModel.aiScanProgress.collectAsStateWithLifecycle()

    var pendingTargetAlbumId by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCloudPassphrase by remember { mutableStateOf("") }

    var showImportSheet by remember { mutableStateOf(false) }
    var assignAlbumTargetIds by remember { mutableStateOf<List<String>?>(null) }
    var showQuickCreateAlbum by remember { mutableStateOf(false) }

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

    NavHost(
        navController = navController,
        startDestination = GalleryRoute.Home
    ) {
        composable<GalleryRoute.Home> {
            var currentTabIndex by rememberSaveable { mutableIntStateOf(0) }
            val currentTab = HomeTab.entries[currentTabIndex]

            if (selectedIds.isNotEmpty() && currentTab == HomeTab.PICTURES) {
                BackHandler { viewModel.clearSelection() }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useRail && selectedIds.isEmpty()) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                HomeTab.entries.forEachIndexed { index, tab ->
                                    val selected = index == currentTabIndex
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTabIndex = index },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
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
                                    val selected = index == currentTabIndex
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTabIndex = index },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (currentTab) {
                                HomeTab.PICTURES -> {
                                    PicturesTabScreen(
                                        sections = timelineSections,
                                        allActiveMedia = activeMedia,
                                        selectedFilter = selectedFilter,
                                        searchQuery = searchQuery,
                                        gridColumns = settings.gridColumns,
                                        groupingMode = settings.groupingMode,
                                        selectedIds = selectedIds,
                                        onSelectFilter = viewModel::selectFilter,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onSelectGroupingMode = viewModel::setGroupingMode,
                                        onSetGridColumns = viewModel::setGridColumns,
                                        onMediaClick = { item ->
                                            navController.navigate(GalleryRoute.Viewer(mediaId = item.id))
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
                                            Formatters.shareMediaItems(
                                                context = context,
                                                items = selectedItems,
                                                stripLocation = settings.stripLocationOnShare
                                            )
                                            viewModel.clearSelection()
                                        },
                                        onDeleteSelected = {
                                            viewModel.moveSelectedToTrash(selectedIds.toList())
                                        }
                                    )
                                }

                                HomeTab.ALBUMS -> {
                                    AlbumsTabScreen(
                                        albums = albumSummaries,
                                        userAlbums = userAlbums,
                                        showHiddenAlbums = settings.showHiddenAlbums,
                                        onToggleShowHidden = viewModel::setShowHiddenAlbums,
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
                                        onMergeAlbums = viewModel::mergeAlbums,
                                        onDeleteAlbum = viewModel::deleteAlbum
                                    )
                                }

                                HomeTab.STORIES -> {
                                    StoriesTabScreen(
                                        activeMedia = activeMedia,
                                        stories = storyCollections,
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

                                HomeTab.MENU -> {
                                    val extraDuplicateCount = remember(duplicateGroups) {
                                        duplicateGroups.sumOf { (it.size - 1).coerceAtLeast(0) }
                                    }
                                    MenuTabScreen(
                                        trashCount = trashedMedia.size,
                                        lockedCount = lockedMedia.size,
                                        favoriteCount = activeMedia.count { it.isFavorite },
                                        videoCount = activeMedia.count { it.isVideo },
                                        syncedCount = activeMedia.count {
                                            it.syncState == CloudSyncState.SYNCED_ARCHIVE
                                        },
                                        duplicateCount = extraDuplicateCount,
                                        blurryCount = blurryPhotos.size,
                                        geotaggedCount = activeMedia.count { it.latitude != null && it.longitude != null },
                                        onOpenTrash = { navController.navigate(GalleryRoute.Trash) },
                                        onOpenVault = { navController.navigate(GalleryRoute.Vault) },
                                        onOpenCloudSync = { navController.navigate(GalleryRoute.CloudSync) },
                                        onOpenSmartSearch = { navController.navigate(GalleryRoute.SmartSearch) },
                                        onOpenPhotoMap = { navController.navigate(GalleryRoute.PhotoMap) },
                                        onOpenCleaner = { navController.navigate(GalleryRoute.Cleaner) },
                                        onOpenCollageGif = { navController.navigate(GalleryRoute.CollageGif()) },
                                        onOpenFavorites = {
                                            navController.navigate(
                                                GalleryRoute.AlbumDetail(
                                                    GalleryViewModel.VIRTUAL_FAVORITES,
                                                    "Favorit"
                                                )
                                            )
                                        },
                                        onOpenVideos = {
                                            navController.navigate(
                                                GalleryRoute.AlbumDetail(
                                                    GalleryViewModel.VIRTUAL_VIDEOS,
                                                    "Video"
                                                )
                                            )
                                        },
                                        onOpenSettings = { navController.navigate(GalleryRoute.Settings) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        composable<GalleryRoute.AlbumDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<GalleryRoute.AlbumDetail>()
            val items = remember(rawActiveMedia, route.albumId) {
                viewModel.itemsForAlbum(route.albumId, rawActiveMedia)
            }
            val currentName = userAlbums.firstOrNull { it.id == route.albumId }?.name ?: route.albumName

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
                decryptedUriMap = if (route.isVaultScope) decryptedVaultUriMap else emptyMap(),
                onBack = { navController.popBackStack() },
                onToggleFavorite = { item ->
                    viewModel.toggleFavorite(listOf(item.id), !item.isFavorite)
                },
                onEditPhoto = { item ->
                    navController.navigate(GalleryRoute.Editor(mediaId = item.id))
                },
                onEditVideo = { item ->
                    navController.navigate(GalleryRoute.VideoEditor(mediaId = item.id))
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
                onShare = { item, stripOverride ->
                    Formatters.shareMediaItems(
                        context = context,
                        items = listOf(item),
                        stripLocation = stripOverride ?: settings.stripLocationOnShare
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
                    onCancel = { navController.popBackStack() },
                    onExportVideo = { config ->
                        viewModel.exportEditedVideo(targetItem, config) { savedItem ->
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
                onSelectGridColumns = viewModel::setGridColumns,
                onSelectGroupingMode = viewModel::setGroupingMode,
                onSelectSortOrder = viewModel::setSortOrder,
                onToggleBiometricVault = viewModel::setBiometricVaultEnabled,
                onToggleStripLocationOnShare = viewModel::setStripLocationOnShare,
                onToggleShowHiddenAlbums = viewModel::setShowHiddenAlbums,
                onToggleAutoPurgeTrash = viewModel::setAutoPurgeTrash,
                onToggleCloudCompressWebP = viewModel::setCloudCompressWebP
            )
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
}
