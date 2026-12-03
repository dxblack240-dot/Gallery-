package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RawOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.R
import com.example.data.media.GalleryImageLoader
import com.example.data.model.AlbumEntity
import com.example.data.model.MediaItemEntity
import com.example.ui.AlbumSummary
import com.example.ui.GalleryViewModel
import com.example.ui.StoryCollection
import com.example.ui.components.CreateAlbumDialog
import com.example.ui.components.MediaThumbnailTile
import com.example.ui.util.Formatters

@Composable
fun AlbumsTabScreen(
    albums: List<AlbumSummary>,
    userAlbums: List<AlbumEntity>,
    showHiddenAlbums: Boolean,
    onToggleShowHidden: (Boolean) -> Unit,
    onAlbumClick: (AlbumSummary) -> Unit,
    onCreateAlbum: (String) -> Unit,
    onRenameAlbum: (String, String) -> Unit,
    onSetAlbumPinned: (String, Boolean) -> Unit,
    onSetAlbumHidden: (String, Boolean) -> Unit,
    onMergeAlbums: (sourceId: String, targetId: String, deleteSource: Boolean) -> Unit,
    onDeleteAlbum: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<AlbumSummary?>(null) }
    var mergeSourceTarget by remember { mutableStateOf<AlbumSummary?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Album",
                    style = MaterialTheme.typography.displaySmall
                )
                Text(
                    text = "${albums.size} koleksi cerdas & album kustom",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { onToggleShowHidden(!showHiddenAlbums) },
                modifier = Modifier.testTag("toggle_hidden_albums_btn")
            ) {
                Icon(
                    imageVector = if (showHiddenAlbums) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = if (showHiddenAlbums) "Sembunyikan album tersembunyi" else "Lihat album tersembunyi"
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .testTag("create_album_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.CreateNewFolder,
                    contentDescription = "Buat Album Baru",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val cols = if (maxWidth >= 700.dp) 4 else if (maxWidth >= 480.dp) 3 else 2
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(albums, key = { it.id }) { album ->
                    AlbumSquircleCard(
                        album = album,
                        canMerge = userAlbums.size >= 2,
                        onClick = { onAlbumClick(album) },
                        onPinToggle = { onSetAlbumPinned(album.id, !album.isPinned) },
                        onHideToggle = { onSetAlbumHidden(album.id, !album.isHidden) },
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
                            shape = RoundedCornerShape(12.dp),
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
}

@Composable
private fun AlbumSquircleCard(
    album: AlbumSummary,
    canMerge: Boolean,
    onClick: () -> Unit,
    onPinToggle: () -> Unit,
    onHideToggle: () -> Unit,
    onRename: () -> Unit,
    onMerge: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { GalleryImageLoader.get(context) }
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("album_card_${album.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (album.coverUri != null) {
                val isVideoCover = album.id == GalleryViewModel.VIRTUAL_VIDEOS
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(album.coverUri)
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
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.Center)
                )
            }

            if (album.isPinned && !album.isSmartVirtual) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                ) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = "Disematkan",
                        tint = Color.White,
                        modifier = Modifier.padding(5.dp).size(14.dp)
                    )
                }
            }

            if (album.isHidden) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                ) {
                    Text(
                        text = "Tersembunyi",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (album.isSmartVirtual) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                ) {
                    Icon(
                        imageVector = iconForAlbum(album.id),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(6.dp).size(16.dp)
                    )
                }
            } else {
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Opsi album", tint = Color.White, modifier = Modifier.size(18.dp))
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

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = album.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Text(
            text = "${album.count} item",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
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
                        Text(albumName, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                items(items, key = { it.id }) { item ->
                    MediaThumbnailTile(
                        item = item,
                        isSelectionMode = false,
                        isSelected = false,
                        onClick = { onMediaClick(item) },
                        onLongClick = {}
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
    val formatGroups = remember(activeMedia) {
        activeMedia.groupBy { it.mediaFormat }.entries.sortedByDescending { it.value.size }
    }
    val cameraGroups = remember(activeMedia) {
        activeMedia.filter { !it.cameraModel.isNullOrBlank() }
            .groupBy { it.cameraModel!! }
            .entries
            .sortedByDescending { it.value.size }
    }
    val totalBytes = remember(activeMedia) { activeMedia.sumOf { it.sizeBytes } }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Column {
                Text("Cerita", style = MaterialTheme.typography.displaySmall)
                Text(
                    text = "Kilas balik otomatis, peta lokasi & kreasi pintar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Story Cards Carousel
        if (stories.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(stories, key = { it.id }) { story ->
                        Card(
                            onClick = { onOpenStory(story, false) },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.width(240.dp).height(168.dp).testTag("story_card_${story.id}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (story.coverUri != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(story.coverUri)
                                            .crossfade(true)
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
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                                            )
                                        )
                                )
                                Surface(
                                    onClick = { onOpenStory(story, true) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Slideshow,
                                        contentDescription = "Putar Slideshow",
                                        tint = Color.White,
                                        modifier = Modifier.padding(8.dp).size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                                    Text(story.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(story.subtitle, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Smart Features Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StoryQuickToolCard("Peta Foto", Icons.Filled.Map, Modifier.weight(1f), onOpenPhotoMap)
                StoryQuickToolCard("Pencarian AI", Icons.Filled.Search, Modifier.weight(1f), onOpenSmartSearch)
                StoryQuickToolCard("Kolase & GIF", Icons.Filled.ViewCarousel, Modifier.weight(1f), onOpenCollageGif)
                StoryQuickToolCard("Pembersih", Icons.Filled.AutoFixHigh, Modifier.weight(1f), onOpenCleaner)
            }
        }

        // Cloud Highlight Card
        item {
            Card(
                onClick = onOpenCloudSync,
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cloud_vault_1796290632221),
                        contentDescription = "Ilustrasi Cloud Vault Terenkripsi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(136.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))))
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        Text("Brankas & Sinkronisasi Cloud Aman", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${activeMedia.size} item (${Formatters.formatFileSize(totalBytes)}) • Enkripsi AES-256-GCM", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }

        // Media Formats Breakdown
        item {
            Text("Dukungan Multi-Format Aktif", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            if (formatGroups.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Mendukung JPG, PNG, WebP, GIF, HEIC, SVG, Motion Photo, RAW/DNG, MP4, MKV, MOV & WebM.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(formatGroups) { (format, list) ->
                        val formatSize = list.sumOf { it.sizeBytes }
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
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(format.badgeLabel, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("${list.size} file", style = MaterialTheme.typography.titleSmall)
                                Text(Formatters.formatFileSize(formatSize), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        if (cameraGroups.isNotEmpty()) {
            item {
                Text("Perangkat Kamera (EXIF)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    cameraGroups.forEach { (camera, list) ->
                        Surface(
                            onClick = { onMediaClick(list.first()) },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Camera, null, tint = MaterialTheme.colorScheme.primary)
                                }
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
    }
}

@Composable
private fun StoryQuickToolCard(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun MenuTabScreen(
    trashCount: Int,
    lockedCount: Int,
    favoriteCount: Int,
    videoCount: Int,
    syncedCount: Int,
    duplicateCount: Int,
    blurryCount: Int,
    geotaggedCount: Int,
    onOpenTrash: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenCloudSync: () -> Unit,
    onOpenSmartSearch: () -> Unit,
    onOpenPhotoMap: () -> Unit,
    onOpenCleaner: () -> Unit,
    onOpenCollageGif: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text("Menu", style = MaterialTheme.typography.displaySmall)
        Text(
            text = "Utilitas galeri, pembersih, peta, kolase & keamanan",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        val entries = listOf(
            MenuTileData("Pencarian Cerdas", "Wajah, Objek & OCR", Icons.Filled.Search, "menu_search_btn", onOpenSmartSearch),
            MenuTileData("Peta Foto", "$geotaggedCount lokasi GPS", Icons.Filled.Map, "menu_map_btn", onOpenPhotoMap),
            MenuTileData("Duplikat & Buram", "${duplicateCount + blurryCount} perlu dicek", Icons.Filled.AutoFixHigh, "menu_cleaner_btn", onOpenCleaner),
            MenuTileData("Kolase & GIF", "Gabung foto & animasi", Icons.Filled.ViewCarousel, "menu_collage_btn", onOpenCollageGif),
            MenuTileData("Brankas Terkunci", "$lockedCount terenkripsi", Icons.Filled.Lock, "menu_vault_btn", onOpenVault),
            MenuTileData("Sampah", "$trashCount item (30 hari)", Icons.Filled.DeleteOutline, "menu_trash_btn", onOpenTrash),
            MenuTileData("Cloud Aman", "$syncedCount tersinkron", Icons.Filled.CloudQueue, "menu_cloud_btn", onOpenCloudSync),
            MenuTileData("Favorit", "$favoriteCount item", Icons.Filled.Favorite, "menu_favorites_btn", onOpenFavorites),
            MenuTileData("Video", "$videoCount video", Icons.Filled.Videocam, "menu_videos_btn", onOpenVideos),
            MenuTileData("Pengaturan", "Tema, Grid & Privasi", Icons.Filled.Settings, "menu_settings_btn", onOpenSettings)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(entries, key = { it.title }) { entry ->
                Surface(
                    onClick = entry.onClick,
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                        .testTag(entry.testTag)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = entry.title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = entry.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

private data class MenuTileData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)
