package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RawOn
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.R
import com.example.data.media.GalleryImageLoader
import com.example.data.model.AlbumEntity
import com.example.data.model.GallerySortOrder
import com.example.data.model.MediaFormat
import com.example.data.model.MediaItemEntity
import com.example.ui.AlbumSummary
import com.example.ui.GalleryViewModel
import com.example.ui.StoryCollection
import com.example.ui.components.CreateAlbumDialog
import com.example.ui.components.EditorialCollapsingTopBar
import com.example.ui.components.MediaThumbnailTile
import com.example.ui.theme.LocalEditorialCornerDp
import com.example.ui.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AlbumsTabScreen(
    albums: List<AlbumSummary>,
    userAlbums: List<AlbumEntity>,
    showHiddenAlbums: Boolean,
    essentialAlbumsOnly: Boolean = false,
    sortOrder: GallerySortOrder,
    onToggleShowHidden: (Boolean) -> Unit,
    onToggleEssentialOnly: (Boolean) -> Unit = {},
    onSelectSortOrder: (GallerySortOrder) -> Unit,
    onOpenSmartSearch: () -> Unit,
    onAlbumClick: (AlbumSummary) -> Unit,
    onCreateAlbum: (String) -> Unit,
    onRenameAlbum: (String, String) -> Unit,
    onSetAlbumPinned: (String, Boolean) -> Unit,
    onSetAlbumHidden: (String, Boolean) -> Unit,
    onSetAlbumEssential: (String, Boolean) -> Unit = { _, _ -> },
    onSetAlbumGroup: (String, String?) -> Unit = { _, _ -> },
    onMergeAlbums: (sourceId: String, targetId: String, deleteSource: Boolean) -> Unit,
    onDeleteAlbum: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<AlbumSummary?>(null) }
    var mergeSourceTarget by remember { mutableStateOf<AlbumSummary?>(null) }
    var groupEditTarget by remember { mutableStateOf<AlbumSummary?>(null) }
    var groupNameInput by remember { mutableStateOf("") }
    var activeGroupFilter by remember { mutableStateOf<String?>(null) }

    val availableGroups = remember(albums) {
        albums.mapNotNull { it.groupName?.takeIf { g -> g.isNotBlank() } }.distinct().sorted()
    }
    val displayedAlbums = remember(albums, activeGroupFilter) {
        if (activeGroupFilter == null) albums
        else albums.filter { it.groupName == activeGroupFilter }
    }

    val context = LocalContext.current
    val imageLoader = remember(context) { GalleryImageLoader.get(context) }
    val cornerDp = LocalEditorialCornerDp.current
    val gridState = rememberLazyGridState()
    val isHeaderCollapsed by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 36
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        EditorialCollapsingTopBar(
            title = "Album",
            subtitle = "${albums.size} koleksi kurasi & album pribadi",
            isCollapsed = isHeaderCollapsed,
            onSearchClick = onOpenSmartSearch,
            extraAction = {
                IconButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.size(48.dp).testTag("create_album_btn")
                ) {
                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = "Buat Album Baru")
                }
            },
            overflowMenuContent = { dismiss ->
                DropdownMenuItem(
                    text = { Text("Buat Album Baru") },
                    leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, null) },
                    onClick = {
                        dismiss()
                        showCreateDialog = true
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(if (showHiddenAlbums) "Sembunyikan Album Tersembunyi" else "Tampilkan Album Tersembunyi")
                    },
                    leadingIcon = {
                        Icon(if (showHiddenAlbums) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null)
                    },
                    onClick = {
                        dismiss()
                        onToggleShowHidden(!showHiddenAlbums)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Urutan: ${sortOrder.label}") },
                    leadingIcon = { Icon(Icons.Outlined.Sort, null) },
                    onClick = {
                        val next = GallerySortOrder.entries[
                            (GallerySortOrder.entries.indexOf(sortOrder) + 1) % GallerySortOrder.entries.size
                        ]
                        onSelectSortOrder(next)
                        dismiss()
                    }
                )
            }
        )

        // Samsung Gallery: Essential Albums & Album Groups Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "filter_all_albums") {
                FilterChip(
                    selected = !essentialAlbumsOnly && activeGroupFilter == null,
                    onClick = {
                        onToggleEssentialOnly(false)
                        activeGroupFilter = null
                    },
                    label = { Text("Semua Album") },
                    shape = RoundedCornerShape(20.dp)
                )
            }
            item(key = "filter_essential_albums") {
                FilterChip(
                    selected = essentialAlbumsOnly,
                    onClick = { onToggleEssentialOnly(!essentialAlbumsOnly) },
                    leadingIcon = { Icon(Icons.Filled.Star, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Album Penting") },
                    shape = RoundedCornerShape(20.dp)
                )
            }
            items(items = availableGroups, key = { "grp_$it" }, contentType = { "group_chip" }) { grp ->
                FilterChip(
                    selected = activeGroupFilter == grp,
                    onClick = {
                        activeGroupFilter = if (activeGroupFilter == grp) null else grp
                    },
                    leadingIcon = { Icon(Icons.Filled.FolderSpecial, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(grp) },
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val cols = if (maxWidth >= 700.dp) 3 else 2
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 108.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = displayedAlbums,
                    key = { it.id },
                    contentType = { "album_card" }
                ) { album ->
                    AlbumEditorialCard(
                        album = album,
                        parentContext = context,
                        parentImageLoader = imageLoader,
                        parentCornerDp = cornerDp,
                        canMerge = userAlbums.size >= 2,
                        onClick = { onAlbumClick(album) },
                        onPinToggle = { onSetAlbumPinned(album.id, !album.isPinned) },
                        onHideToggle = { onSetAlbumHidden(album.id, !album.isHidden) },
                        onEssentialToggle = { onSetAlbumEssential(album.id, !album.isEssential) },
                        onGroupEdit = {
                            groupNameInput = album.groupName.orEmpty()
                            groupEditTarget = album
                        },
                        onRename = { renameTarget = album },
                        onMerge = { mergeSourceTarget = album },
                        onDelete = { onDeleteAlbum(album.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAlbumDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreateAlbum(name)
                showCreateDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        CreateAlbumDialog(
            initialName = target.name,
            title = "Ubah Nama Album",
            confirmLabel = "Simpan",
            onDismiss = { renameTarget = null },
            onConfirm = { updated ->
                onRenameAlbum(target.id, updated)
                renameTarget = null
            }
        )
    }

    mergeSourceTarget?.let { source ->
        val destinations = userAlbums.filter { it.id != source.id }
        AlertDialog(
            onDismissRequest = { mergeSourceTarget = null },
            title = { Text("Gabung \"${source.name}\" ke...") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Semua media dari \"${source.name}\" akan dipindahkan ke album tujuan dan album sumber dihapus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    destinations.forEach { dest ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onMergeAlbums(source.id, dest.id, true)
                                    mergeSourceTarget = null
                                }
                        ) {
                            Text(dest.name, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mergeSourceTarget = null }) { Text("Batal") }
            }
        )
    }

    groupEditTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { groupEditTarget = null },
            title = { Text("Grup Album \"${target.name}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = groupNameInput,
                        onValueChange = { groupNameInput = it },
                        label = { Text("Nama Grup (misal: Kerja, Liburan)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (availableGroups.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(availableGroups, key = { it }, contentType = { "group_chip" }) { existing ->
                                FilterChip(
                                    selected = groupNameInput == existing,
                                    onClick = { groupNameInput = existing },
                                    label = { Text(existing) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetAlbumGroup(target.id, groupNameInput.ifBlank { null })
                    groupEditTarget = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                Row {
                    if (!target.groupName.isNullOrBlank()) {
                        TextButton(onClick = {
                            onSetAlbumGroup(target.id, null)
                            groupEditTarget = null
                        }) { Text("Keluarkan") }
                    }
                    TextButton(onClick = { groupEditTarget = null }) { Text("Batal") }
                }
            }
        )
    }
}

@Composable
private fun AlbumEditorialCard(
    album: AlbumSummary,
    parentContext: android.content.Context,
    parentImageLoader: ImageLoader,
    parentCornerDp: Dp,
    canMerge: Boolean,
    onClick: () -> Unit,
    onPinToggle: () -> Unit,
    onHideToggle: () -> Unit,
    onEssentialToggle: () -> Unit,
    onGroupEdit: () -> Unit,
    onRename: () -> Unit,
    onMerge: () -> Unit,
    onDelete: () -> Unit
) {
    val context = parentContext
    val imageLoader = parentImageLoader
    var menuExpanded by remember { mutableStateOf(false) }
    val cornerDp = parentCornerDp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("album_card_${album.id}")
    ) {
        // Large rounded album cover (24dp editorial corners)
        Surface(
            shape = RoundedCornerShape(cornerDp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.92f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (album.coverUri != null) {
                    val isVideoCover = album.id == GalleryViewModel.VIRTUAL_VIDEOS
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(album.coverUri)
                            .size(640)
                            .allowRgb565(true)
                            .apply { if (isVideoCover) videoFrameMillis(700) }
                            .crossfade(true)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = album.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = iconForAlbum(album.id),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(46.dp)
                            .align(Alignment.Center)
                    )
                }

                if (album.isPinned && !album.isSmartVirtual) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.PushPin,
                            contentDescription = "Disematkan",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(5.dp).size(13.dp)
                        )
                    }
                }

                if (album.isHidden) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                    ) {
                        Text(
                            text = "Tersembunyi",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                if (!album.isSmartVirtual) {
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)) {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.50f))
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Opsi album", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(if (album.isPinned) "Lepas Sematan" else "Sematkan Album") },
                                leadingIcon = { Icon(Icons.Filled.PushPin, null) },
                                onClick = {
                                    menuExpanded = false
                                    onPinToggle()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (album.isHidden) "Tampilkan Album" else "Sembunyikan Album") },
                                leadingIcon = { Icon(if (album.isHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, null) },
                                onClick = {
                                    menuExpanded = false
                                    onHideToggle()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (album.isEssential) "Hapus dari Penting" else "Tandai Album Penting") },
                                leadingIcon = { Icon(if (album.isEssential) Icons.Filled.Star else Icons.Outlined.StarBorder, null) },
                                onClick = {
                                    menuExpanded = false
                                    onEssentialToggle()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Atur Grup Album...") },
                                leadingIcon = { Icon(Icons.Filled.FolderSpecial, null) },
                                onClick = {
                                    menuExpanded = false
                                    onGroupEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Ubah Nama") },
                                leadingIcon = { Icon(Icons.Filled.DriveFileRenameOutline, null) },
                                onClick = {
                                    menuExpanded = false
                                    onRename()
                                }
                            )
                            if (canMerge) {
                                DropdownMenuItem(
                                    text = { Text("Gabung ke Album Lain") },
                                    leadingIcon = { Icon(Icons.Filled.MergeType, null) },
                                    onClick = {
                                        menuExpanded = false
                                        onMerge()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Hapus Album", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Filled.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = album.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        val subtitleMeta = buildString {
            append("${album.count} item")
            if (!album.groupName.isNullOrBlank()) append(" • ${album.groupName}")
            if (album.isEssential) append(" ★")
        }
        Text(
            text = subtitleMeta,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

private fun iconForAlbum(albumId: String): ImageVector {
    return when (albumId) {
        GalleryViewModel.VIRTUAL_ALL -> Icons.Filled.PhotoLibrary
        GalleryViewModel.VIRTUAL_VIDEOS -> Icons.Filled.Videocam
        GalleryViewModel.VIRTUAL_FAVORITES -> Icons.Filled.Favorite
        GalleryViewModel.VIRTUAL_ANIMATED -> Icons.Filled.GifBox
        GalleryViewModel.VIRTUAL_PRO -> Icons.Filled.RawOn
        else -> Icons.Filled.Collections
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(
    albumId: String,
    albumName: String,
    items: List<MediaItemEntity>,
    gridColumns: Int,
    onBack: () -> Unit,
    onMediaClick: (MediaItemEntity) -> Unit,
    onLongPressPreview: (MediaItemEntity) -> Unit,
    onStartSlideshow: () -> Unit,
    onAddToThisAlbum: () -> Unit,
    onRenameAlbum: (String) -> Unit,
    onDeleteAlbum: () -> Unit
) {
    val isCustom = !albumId.startsWith("__virtual_") && !albumId.startsWith(GalleryViewModel.STORY_PREFIX)
    var showMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(albumName, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${items.size} item",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (items.isNotEmpty()) {
                        IconButton(onClick = onStartSlideshow) {
                            Icon(Icons.Filled.Slideshow, contentDescription = "Putar Slideshow")
                        }
                    }
                    if (isCustom) {
                        IconButton(onClick = onAddToThisAlbum) {
                            Icon(Icons.Filled.Add, contentDescription = "Tambah ke album")
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Opsi album")
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Ubah Nama Album") },
                                    leadingIcon = { Icon(Icons.Filled.DriveFileRenameOutline, null) },
                                    onClick = {
                                        showMenu = false
                                        showRenameDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Hapus Album", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Filled.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showMenu = false
                                        onDeleteAlbum()
                                        onBack()
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada media di album ini.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                items(
                    items = items,
                    key = { it.id },
                    contentType = { if (it.isVideo) "video_tile" else "photo_tile" }
                ) { item ->
                    MediaThumbnailTile(
                        item = item,
                        isSelectionMode = false,
                        isSelected = false,
                        onClick = { onMediaClick(item) },
                        onLongClick = { onLongPressPreview(item) }
                    )
                }
            }
        }
    }

    if (showRenameDialog) {
        CreateAlbumDialog(
            initialName = albumName,
            title = "Ubah Nama Album",
            confirmLabel = "Simpan",
            onDismiss = { showRenameDialog = false },
            onConfirm = { updated ->
                onRenameAlbum(updated)
                showRenameDialog = false
            }
        )
    }
}

@Composable
fun StoriesTabScreen(
    activeMedia: List<MediaItemEntity>,
    stories: List<StoryCollection>,
    gridColumns: Int,
    onSetGridColumns: (Int) -> Unit,
    onOpenStory: (StoryCollection, Boolean) -> Unit,
    onMediaClick: (MediaItemEntity) -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    onOpenSmartSearch: () -> Unit,
    onOpenPhotoMap: () -> Unit,
    onOpenCleaner: () -> Unit,
    onOpenCollageGif: () -> Unit,
    onOpenCloudSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { GalleryImageLoader.get(context) }
    val cornerDp = LocalEditorialCornerDp.current
    val listState = rememberLazyListState()
    val isHeaderCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }

    // Perhitungan O(N) dipindah ke Dispatchers.Default agar tidak memblok frame saat tab dibuka.
    val formatGroups by produceState(
        initialValue = emptyList<Map.Entry<MediaFormat, List<MediaItemEntity>>>(),
        key1 = activeMedia
    ) {
        value = withContext(Dispatchers.Default) {
            activeMedia.groupBy { it.mediaFormat }.entries.sortedByDescending { it.value.size }
        }
    }
    val cameraGroups by produceState(
        initialValue = emptyList<Map.Entry<String, List<MediaItemEntity>>>(),
        key1 = activeMedia
    ) {
        value = withContext(Dispatchers.Default) {
            activeMedia.filter { !it.cameraModel.isNullOrBlank() }
                .groupBy { it.cameraModel!! }
                .entries
                .sortedByDescending { it.value.size }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        EditorialCollapsingTopBar(
            title = "Cerita",
            subtitle = "Kenangan otomatis bergaya majalah",
            isCollapsed = isHeaderCollapsed,
            onSearchClick = onOpenSmartSearch,
            overflowMenuContent = { dismiss ->
                DropdownMenuItem(
                    text = { Text("Buat Kolase & GIF") },
                    leadingIcon = { Icon(Icons.Outlined.ViewCarousel, null) },
                    onClick = { dismiss(); onOpenCollageGif() }
                )
                DropdownMenuItem(
                    text = { Text("Peta Foto GPS") },
                    leadingIcon = { Icon(Icons.Outlined.Map, null) },
                    onClick = { dismiss(); onOpenPhotoMap() }
                )
                DropdownMenuItem(
                    text = { Text("Duplikat & Buram") },
                    leadingIcon = { Icon(Icons.Outlined.AutoFixHigh, null) },
                    onClick = { dismiss(); onOpenCleaner() }
                )
                DropdownMenuItem(
                    text = { Text("Ukuran Grid (${gridColumns} Kolom)") },
                    onClick = {
                        val next = if (gridColumns >= 6) 2 else gridColumns + 1
                        onSetGridColumns(next)
                        dismiss()
                    }
                )
            }
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (stories.isNotEmpty()) {
                val leadStory = stories.first()
                // Editorial Magazine Cover Feature
                item {
                    Card(
                        onClick = { onOpenStory(leadStory, false) },
                        shape = RoundedCornerShape(cornerDp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp)
                            .testTag("story_card_${leadStory.id}")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (leadStory.coverUri != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(leadStory.coverUri)
                                        .size(720)
                                        .allowRgb565(true)
                                        .crossfade(true)
                                        .build(),
                                    imageLoader = imageLoader,
                                    contentDescription = leadStory.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.10f),
                                                Color.Black.copy(alpha = 0.88f)
                                            )
                                        )
                                    )
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                                onClick = { onOpenStory(leadStory, true) },
                                modifier = Modifier.align(Alignment.TopEnd).padding(18.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Filled.Slideshow, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Putar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(22.dp)
                            ) {
                                Text(
                                    text = "EDISI PILIHAN • ${leadStory.items.size} MOMEN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = leadStory.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = leadStory.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                // Secondary Magazine Features
                if (stories.size > 1) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Arsip Kenangan Lainnya",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                items(stories.drop(1), key = { it.id }) { story ->
                                    Card(
                                        onClick = { onOpenStory(story, false) },
                                        shape = RoundedCornerShape(cornerDp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .width(220.dp)
                                            .height(260.dp)
                                            .testTag("story_card_${story.id}")
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            if (story.coverUri != null) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(story.coverUri)
                                                        .size(540)
                                                        .allowRgb565(true)
                                                        .crossfade(false)
                                                        .build(),
                                                    imageLoader = imageLoader,
                                                    contentDescription = story.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                                        )
                                                    )
                                            )
                                            IconButton(
                                                onClick = { onOpenStory(story, true) },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(48.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.Black.copy(alpha = 0.58f)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Slideshow,
                                                        contentDescription = "Slideshow",
                                                        tint = Color.White,
                                                        modifier = Modifier.padding(8.dp).size(16.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                                                Text(
                                                    text = "${story.items.size} FOTO",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = story.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = Color.White,
                                                    maxLines = 2
                                                )
                                                Text(
                                                    text = story.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.White.copy(alpha = 0.78f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(
                        shape = RoundedCornerShape(cornerDp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Edisi Pertama Menanti Anda", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Tambahkan foto, tandai favorit, atau pindai AI agar Cerita otomatis merangkai kenangan bergaya majalah.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Editorial Curated Index (Format & Camera)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Indeks Kurasi & Format", style = MaterialTheme.typography.titleLarge)
                    if (formatGroups.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(cornerDp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Mendukung JPG, PNG, WebP, GIF, HEIC, SVG, Motion Photo, RAW/DNG & Video 4K.", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(formatGroups, key = { it.key.name }, contentType = { "format_chip" }) { (format, list) ->
                                Surface(
                                    onClick = {
                                        val targetAlbum = when {
                                            format.isVideo -> GalleryViewModel.VIRTUAL_VIDEOS to "Video"
                                            format.isAnimated -> GalleryViewModel.VIRTUAL_ANIMATED to "GIF & WebP"
                                            format.isProFormat -> GalleryViewModel.VIRTUAL_PRO to "RAW, HEIC & SVG"
                                            else -> GalleryViewModel.VIRTUAL_ALL to "Semua Media"
                                        }
                                        onOpenAlbum(targetAlbum.first, targetAlbum.second)
                                    },
                                    shape = RoundedCornerShape(cornerDp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                                        Text(format.badgeLabel, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${list.size} item", style = MaterialTheme.typography.titleSmall)
                                        Text(Formatters.formatFileSize(list.sumOf { it.sizeBytes }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (cameraGroups.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Lensa & Kamera (EXIF)", style = MaterialTheme.typography.titleLarge)
                        cameraGroups.forEach { (camera, list) ->
                            Surface(
                                onClick = { onMediaClick(list.first()) },
                                shape = RoundedCornerShape(cornerDp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Camera, null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(camera, style = MaterialTheme.typography.titleSmall)
                                        Text("${list.size} foto", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    onClick = onOpenCloudSync,
                    shape = RoundedCornerShape(cornerDp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cloud_vault_1796290632221),
                            contentDescription = "Arsip Cloud Aman",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Arsip Cloud Terenkripsi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Cadangkan kenangan aman dengan enkripsi AES-256-GCM",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
