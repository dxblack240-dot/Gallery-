package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.CloudSyncState
import com.example.data.model.GalleryFilterChip
import com.example.data.model.MediaItemEntity
import com.example.data.model.TimelineGroupingMode
import com.example.ui.TimelineSection
import com.example.ui.components.EmptyGalleryStateCard
import com.example.ui.components.MediaThumbnailTile
import com.example.ui.util.Formatters
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PicturesTabScreen(
    sections: List<TimelineSection>,
    allActiveMedia: List<MediaItemEntity>,
    selectedFilter: GalleryFilterChip,
    searchQuery: String,
    gridColumns: Int,
    groupingMode: TimelineGroupingMode,
    selectedIds: Set<String>,
    onSelectFilter: (GalleryFilterChip) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectGroupingMode: (TimelineGroupingMode) -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onMediaClick: (MediaItemEntity) -> Unit,
    onToggleSelection: (String) -> Unit,
    onSetSelection: (String, Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onOpenImportSheet: () -> Unit,
    onPickPhotoPickerDirect: () -> Unit,
    onPickDocumentsDirect: () -> Unit,
    onTakePhotoDirect: () -> Unit,
    onOpenCloudSync: () -> Unit,
    onOpenSmartSearch: () -> Unit,
    onOpenCollageGif: (List<String>) -> Unit,
    onFavoriteSelected: () -> Unit,
    onMoveToAlbumSelected: () -> Unit,
    onLockSelected: () -> Unit,
    onShareSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearchBar by remember { mutableStateOf(false) }
    var showGroupingMenu by remember { mutableStateOf(false) }
    val isSelectionMode = selectedIds.isNotEmpty()
    val syncedCount = remember(allActiveMedia) {
        allActiveMedia.count { it.syncState == CloudSyncState.SYNCED_ARCHIVE }
    }

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    // Flat index -> MediaItemEntity lookup for fast scroller date bubble
    val flatGridItems = remember(sections) {
        buildList<MediaItemEntity?> {
            sections.forEach { sec ->
                add(null) // section header slot
                addAll(sec.items)
            }
        }
    }

    val currentDateBubble by remember(flatGridItems, groupingMode) {
        derivedStateOf {
            val firstIdx = gridState.firstVisibleItemIndex.coerceIn(0, (flatGridItems.size - 1).coerceAtLeast(0))
            val item = flatGridItems.getOrNull(firstIdx)
                ?: flatGridItems.drop(firstIdx).firstOrNull { it != null }
            item?.let { Formatters.formatFastScrollLabel(it.dateTakenMs, groupingMode) } ?: ""
        }
    }

    val scrollFraction by remember {
        derivedStateOf {
            val total = gridState.layoutInfo.totalItemsCount
            val visible = gridState.layoutInfo.visibleItemsInfo.size
            val maxFirst = (total - visible).coerceAtLeast(1)
            (gridState.firstVisibleItemIndex.toFloat() / maxFirst.toFloat()).coerceIn(0f, 1f)
        }
    }

    var isFastDragging by remember { mutableStateOf(false) }
    var scrollerHeightPx by remember { mutableFloatStateOf(1f) }

    // Tile bounds for Drag-to-Select (Pilih banyak dengan geser)
    val itemBounds = remember { mutableStateMapOf<String, Rect>() }
    var pinchAccumulated by remember { mutableFloatStateOf(1f) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Samsung One UI Header / Multi-Select Action Header
            if (isSelectionMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onClearSelection,
                            modifier = Modifier.testTag("clear_selection_btn")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Batal pilih")
                        }
                        Text(
                            text = "${selectedIds.size} dipilih",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedIds.size >= 2) {
                            IconButton(
                                onClick = { onOpenCollageGif(selectedIds.toList()) },
                                modifier = Modifier.testTag("selection_collage_btn")
                            ) {
                                Icon(Icons.Filled.ViewCarousel, contentDescription = "Kolase / GIF")
                            }
                        }
                        IconButton(onClick = onSelectAll) {
                            Icon(Icons.Filled.SelectAll, contentDescription = "Pilih semua")
                        }
                    }
                }
            } else {
                // One UI Signature Large Title Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Foto",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${allActiveMedia.size} item • $syncedCount cloud • ${groupingMode.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Grouping Mode (Hari / Bulan / Tahun)
                        Box {
                            IconButton(
                                onClick = { showGroupingMenu = true },
                                modifier = Modifier.testTag("grouping_mode_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Kelompokkan per Hari/Bulan/Tahun"
                                )
                            }
                            DropdownMenu(
                                expanded = showGroupingMenu,
                                onDismissRequest = { showGroupingMenu = false }
                            ) {
                                TimelineGroupingMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text("Kelompok: ${mode.label}") },
                                        onClick = {
                                            onSelectGroupingMode(mode)
                                            showGroupingMenu = false
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Pencarian Cerdas (AI & Filter)") },
                                    onClick = {
                                        showGroupingMenu = false
                                        onOpenSmartSearch()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sinkronisasi Cloud") },
                                    leadingIcon = { Icon(Icons.Filled.CloudQueue, null) },
                                    onClick = {
                                        showGroupingMenu = false
                                        onOpenCloudSync()
                                    }
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) onSearchQueryChange("")
                            },
                            modifier = Modifier.testTag("toggle_search_btn")
                        ) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Filled.Close else Icons.Filled.Search,
                                contentDescription = "Cari media"
                            )
                        }

                        IconButton(
                            onClick = {
                                val next = when (gridColumns) {
                                    2 -> 3
                                    3 -> 4
                                    4 -> 5
                                    5 -> 6
                                    else -> 2
                                }
                                onSetGridColumns(next)
                            },
                            modifier = Modifier.testTag("cycle_grid_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = "Ubah ukuran grid ($gridColumns kolom)"
                            )
                        }

                        IconButton(
                            onClick = onOpenImportSheet,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("header_add_media_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Tambah Media",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    AnimatedVisibility(visible = showSearchBar) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = { Text("Cari nama, tanggal, lokasi, wajah, OCR...") },
                                singleLine = true,
                                shape = RoundedCornerShape(22.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("search_media_input")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                onClick = onOpenSmartSearch,
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text("Filter AI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            // Format Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(GalleryFilterChip.entries) { chip ->
                    val selected = chip == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(chip) },
                        label = { Text(chip.label, style = MaterialTheme.typography.labelLarge) },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("filter_chip_${chip.name}")
                    )
                }
            }

            // Main Grid or Empty State
            if (allActiveMedia.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyGalleryStateCard(
                        onPickPhotos = onPickPhotoPickerDirect,
                        onPickMultiFormat = onPickDocumentsDirect,
                        onTakePhoto = onTakePhotoDirect,
                        onOpenCloudSync = onOpenCloudSync
                    )
                }
            } else if (sections.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().weight(1f).padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tidak ada media yang cocok", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ubah filter format atau kata kunci pencarian Anda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        // Pinch-to-resize grid columns (2..6)
                        .pointerInput(gridColumns) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                pinchAccumulated = 1f
                                do {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } >= 2) {
                                        val zoom = event.calculateZoom()
                                        pinchAccumulated *= zoom
                                        if (pinchAccumulated > 1.22f && gridColumns > 2) {
                                            onSetGridColumns(gridColumns - 1)
                                            pinchAccumulated = 1f
                                        } else if (pinchAccumulated < 0.82f && gridColumns < 6) {
                                            onSetGridColumns(gridColumns + 1)
                                            pinchAccumulated = 1f
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                ) {
                    val dragProcessedIds = remember { mutableSetOf<String>() }

                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(gridColumns),
                        contentPadding = PaddingValues(
                            start = 4.dp,
                            end = 14.dp,
                            top = 4.dp,
                            bottom = if (isSelectionMode) 92.dp else 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            // Drag-to-select across items (long-press + slide finger across grid)
                            .pointerInput(sections) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { offset ->
                                        dragProcessedIds.clear()
                                        itemBounds.entries.firstOrNull { (_, rect) -> rect.contains(offset) }?.key?.let { hitId ->
                                            dragProcessedIds.add(hitId)
                                            onSetSelection(hitId, true)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val pos = change.position
                                        itemBounds.entries.firstOrNull { (_, rect) -> rect.contains(pos) }?.key?.let { hitId ->
                                            if (dragProcessedIds.add(hitId)) {
                                                onSetSelection(hitId, true)
                                            }
                                        }
                                    },
                                    onDragEnd = { dragProcessedIds.clear() },
                                    onDragCancel = { dragProcessedIds.clear() }
                                )
                            }
                    ) {
                        sections.forEach { section ->
                            item(
                                key = "header_${section.header}",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = section.header,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${section.items.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            items(
                                items = section.items,
                                key = { it.id }
                            ) { mediaItem ->
                                MediaThumbnailTile(
                                    item = mediaItem,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = mediaItem.id in selectedIds,
                                    onClick = {
                                        if (isSelectionMode) onToggleSelection(mediaItem.id)
                                        else onMediaClick(mediaItem)
                                    },
                                    onLongClick = { onToggleSelection(mediaItem.id) },
                                    modifier = Modifier.onGloballyPositioned { coords ->
                                        itemBounds[mediaItem.id] = coords.boundsInParent()
                                    }
                                )
                            }
                        }
                    }

                    // Samsung-style Fast Scroller with floating Date Label
                    if (flatGridItems.size > 12) {
                        val density = LocalDensity.current
                        val thumbSizePx = with(density) { 42.dp.toPx() }
                        val trackRangePx = (scrollerHeightPx - thumbSizePx).coerceAtLeast(1f)
                        val thumbOffsetY = (scrollFraction * trackRangePx).roundToInt()

                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(28.dp)
                                .onGloballyPositioned { scrollerHeightPx = it.size.height.toFloat().coerceAtLeast(1f) }
                                .pointerInput(flatGridItems.size) {
                                    detectVerticalDragGestures(
                                        onDragStart = { yOffset ->
                                            isFastDragging = true
                                            val frac = (yOffset.y / scrollerHeightPx).coerceIn(0f, 1f)
                                            val target = (frac * (flatGridItems.size - 1)).roundToInt()
                                            scope.launch { gridState.scrollToItem(target) }
                                        },
                                        onVerticalDrag = { change, _ ->
                                            change.consume()
                                            val frac = (change.position.y / scrollerHeightPx).coerceIn(0f, 1f)
                                            val target = (frac * (flatGridItems.size - 1)).roundToInt()
                                            scope.launch { gridState.scrollToItem(target) }
                                        },
                                        onDragEnd = { isFastDragging = false },
                                        onDragCancel = { isFastDragging = false }
                                    )
                                }
                                .testTag("timeline_fast_scroller")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isFastDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                                tonalElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset { IntOffset(0, thumbOffsetY) }
                                    .padding(end = 4.dp)
                                    .width(8.dp)
                                    .height(42.dp)
                            ) {}
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = (isFastDragging || gridState.isScrollInProgress) && currentDateBubble.isNotEmpty(),
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset { IntOffset(0, thumbOffsetY) }
                                .padding(end = 36.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 6.dp
                            ) {
                                Text(
                                    text = currentDateBubble,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Samsung One UI Floating Multi-Select Action Bar
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectionActionItem(Icons.Filled.Favorite, "Favorit", onClick = onFavoriteSelected)
                    SelectionActionItem(Icons.Filled.DriveFileMove, "Album", onClick = onMoveToAlbumSelected)
                    SelectionActionItem(Icons.Filled.Lock, "Brankas", onClick = onLockSelected)
                    SelectionActionItem(Icons.Filled.Share, "Bagikan", onClick = onShareSelected)
                    SelectionActionItem(Icons.Filled.DeleteOutline, "Hapus", isDestructive = true, onClick = onDeleteSelected)
                }
            }
        }
    }
}

@Composable
private fun SelectionActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
