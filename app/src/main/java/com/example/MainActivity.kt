package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Explore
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.firebase.FirestoreCloudSyncRepository
import com.example.data.firebase.GoogleAuthHelper
import com.example.data.local.GalleryDatabase
import com.example.data.prefs.GalleryPreferences
import com.example.data.prefs.GallerySettings
import com.example.data.repo.GalleryRepository
import com.example.ui.GalleryViewModel
import com.example.ui.components.AddMediaBottomSheet
import com.example.ui.components.AssignAlbumDialog
import com.example.ui.components.CreateAlbumDialog
import com.example.ui.navigation.GalleryRoute
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AlbumsTabScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CloudSyncScreen
import com.example.ui.screens.ExploreTabScreen
import com.example.ui.screens.MediaViewerScreen
import com.example.ui.screens.MenuTabScreen
import com.example.ui.screens.PhotoEditorScreen
import com.example.ui.screens.PicturesTabScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.OneGalleryTheme
import com.example.ui.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = GalleryDatabase.getInstance(applicationContext)
        val prefs = GalleryPreferences(applicationContext)
        val repository = GalleryRepository(applicationContext, db.galleryDao(), prefs)
        val incomingViewUri = if (intent?.action == Intent.ACTION_VIEW) intent.data else null

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }
            val rootSettings by prefs.settingsFlow.collectAsStateWithLifecycle(initialValue = GallerySettings())

            var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    currentUser = firebaseAuth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            LaunchedEffect(Unit) {
                if (Firebase.auth.currentUser == null) {
                    GoogleAuthHelper.attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                        onUnauthenticated = {}
                    )
                }
            }

            OneGalleryTheme(
                themeMode = rootSettings.themeMode,
                dynamicColor = rootSettings.dynamicColor
            ) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                    )
                } else {
                    key(user.uid) {
                        val firestoreDb = remember {
                            FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                        }
                        val cloudRepository = remember(firestoreDb) {
                            FirestoreCloudSyncRepository(applicationContext, firestoreDb)
                        }
                        val galleryViewModel: GalleryViewModel = viewModel(
                            key = user.uid,
                            factory = GalleryViewModel.factory(
                                repository = repository,
                                cloudRepository = cloudRepository,
                                currentUserId = user.uid
                            )
                        )
                        OneGalleryApp(
                            viewModel = galleryViewModel,
                            userEmail = user.email,
                            userDisplayName = user.displayName,
                            incomingViewUri = incomingViewUri,
                            onSignOut = {
                                GoogleAuthHelper.signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = { currentUser = null }
                                )
                            }
                        )
                    }
                }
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
    EXPLORE("Jelajah", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    MENU("Menu", Icons.Filled.Menu, Icons.Outlined.Menu, "nav_menu")
}

@Composable
private fun OneGalleryApp(
    viewModel: GalleryViewModel,
    userEmail: String?,
    userDisplayName: String?,
    incomingViewUri: Uri?,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val activeMedia by viewModel.activeMedia.collectAsStateWithLifecycle()
    val trashedMedia by viewModel.trashedMedia.collectAsStateWithLifecycle()
    val lockedMedia by viewModel.lockedMedia.collectAsStateWithLifecycle()
    val userAlbums by viewModel.userAlbums.collectAsStateWithLifecycle()
    val albumSummaries by viewModel.albumSummaries.collectAsStateWithLifecycle()
    val timelineSections by viewModel.filteredTimelineSections.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val cloudMediaState by viewModel.cloudMediaState.collectAsStateWithLifecycle()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()
    val isSavingEdit by viewModel.isSavingEdit.collectAsStateWithLifecycle()

    var pendingTargetAlbumId by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCloudPassphrase by remember { mutableStateOf("") }

    var showImportSheet by remember { mutableStateOf(false) }
    var assignAlbumTargetIds by remember { mutableStateOf<List<String>?>(null) }
    var showQuickCreateAlbum by remember { mutableStateOf(false) }

    // Zero-permission Photo Picker launcher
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

    // Zero-permission SAF multi-format document launcher (RAW, SVG, MKV, GIF, HEIC, Drive)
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

    // System Camera launcher using FileProvider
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

    // SAF Cloud Backup Export launcher (.ogcloud)
    val cloudBackupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null && pendingCloudPassphrase.isNotEmpty()) {
            val name = Formatters.resolveDisplayName(context, uri, "OneGallery_Backup.ogcloud")
            viewModel.exportEncryptedCloudBackup(uri, name, pendingCloudPassphrase)
        }
        pendingCloudPassphrase = ""
    }

    // SAF Cloud Restore Open launcher (.ogcloud)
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
                                        selectedIds = selectedIds,
                                        onSelectFilter = viewModel::selectFilter,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onCycleGridColumns = {
                                            val next = when (settings.gridColumns) {
                                                3 -> 4
                                                4 -> 5
                                                else -> 3
                                            }
                                            viewModel.setGridColumns(next)
                                        },
                                        onMediaClick = { item ->
                                            navController.navigate(GalleryRoute.Viewer(mediaId = item.id))
                                        },
                                        onToggleSelection = viewModel::toggleSelection,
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
                                            Formatters.shareMediaItems(context, selectedItems)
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
                                        onAlbumClick = { summary ->
                                            navController.navigate(
                                                GalleryRoute.AlbumDetail(
                                                    albumId = summary.id,
                                                    albumName = summary.name
                                                )
                                            )
                                        },
                                        onCreateAlbum = viewModel::createAlbum
                                    )
                                }

                                HomeTab.EXPLORE -> {
                                    ExploreTabScreen(
                                        activeMedia = activeMedia,
                                        onMediaClick = { item ->
                                            navController.navigate(GalleryRoute.Viewer(mediaId = item.id))
                                        },
                                        onOpenAlbum = { albumId, albumName ->
                                            navController.navigate(GalleryRoute.AlbumDetail(albumId, albumName))
                                        },
                                        onOpenCloudSync = { navController.navigate(GalleryRoute.CloudSync) }
                                    )
                                }

                                HomeTab.MENU -> {
                                    MenuTabScreen(
                                        trashCount = trashedMedia.size,
                                        lockedCount = lockedMedia.size,
                                        favoriteCount = activeMedia.count { it.isFavorite },
                                        videoCount = activeMedia.count { it.isVideo },
                                        syncedCount = activeMedia.count {
                                            it.syncState == com.example.data.model.CloudSyncState.SYNCED_ARCHIVE
                                        },
                                        onOpenTrash = { navController.navigate(GalleryRoute.Trash) },
                                        onOpenVault = { navController.navigate(GalleryRoute.Vault) },
                                        onOpenCloudSync = { navController.navigate(GalleryRoute.CloudSync) },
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
            val items = remember(activeMedia, route.albumId) {
                viewModel.itemsForAlbum(route.albumId, activeMedia)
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
                onAddToThisAlbum = { launchPhotoPicker(route.albumId) },
                onRenameAlbum = { newName -> viewModel.renameAlbum(route.albumId, newName) },
                onDeleteAlbum = { viewModel.deleteAlbum(route.albumId) }
            )
        }

        composable<GalleryRoute.Viewer> { backStackEntry ->
            val route = backStackEntry.toRoute<GalleryRoute.Viewer>()
            val scopedItems = remember(activeMedia, lockedMedia, route.scopeAlbumId, route.isVaultScope) {
                when {
                    route.isVaultScope -> lockedMedia
                    route.scopeAlbumId != null -> viewModel.itemsForAlbum(route.scopeAlbumId, activeMedia)
                    else -> activeMedia
                }
            }

            MediaViewerScreen(
                items = scopedItems,
                initialMediaId = route.mediaId,
                isVaultScope = route.isVaultScope,
                onBack = { navController.popBackStack() },
                onToggleFavorite = { item ->
                    viewModel.toggleFavorite(listOf(item.id), !item.isFavorite)
                },
                onEdit = { item ->
                    navController.navigate(GalleryRoute.Editor(mediaId = item.id))
                },
                onShare = { item ->
                    Formatters.shareMediaItems(context, listOf(item))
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
            val targetItem = remember(activeMedia, lockedMedia, route.mediaId) {
                (activeMedia + lockedMedia).firstOrNull { it.id == route.mediaId }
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
                lockedItems = lockedMedia,
                gridColumns = settings.gridColumns,
                onBack = { navController.popBackStack() },
                onSetPin = { pin -> viewModel.setVaultPin(pin) {} },
                onVerifyPin = viewModel::verifyVaultPin,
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
                userEmail = userEmail,
                userDisplayName = userDisplayName,
                cloudMediaState = cloudMediaState,
                onBack = { navController.popBackStack() },
                onSyncToFirebaseCloud = viewModel::syncToFirebaseCloud,
                onDeleteCloudItem = viewModel::deleteCloudItem,
                onSignOut = onSignOut,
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
            onSelectAlbum = { albumId ->
                viewModel.assignAlbum(targetIds, albumId)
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
