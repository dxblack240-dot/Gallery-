package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.media.GalleryImageLoader
import com.example.data.model.GalleryFilterChip
import com.example.data.model.GallerySortOrder
import com.example.data.model.MediaItemEntity
import com.example.data.model.TimelineGroupingMode
import com.example.ui.TimelineSection
import com.example.ui.components.EditorialCollapsingTopBar
import com.example.ui.components.EmptyGalleryStateCard
import com.example.ui.components.MediaThumbnailTile
import com.example.ui.theme.LocalEditorialCornerDp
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
    sortOrder: GallerySortOrder,
    selectedIds: Set<String>,
    onSelectFilter: (GalleryFilterChip) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectGroupingMode: (TimelineGroupingMode) -> Unit,
    onSelectSortOrder: (GallerySortOrder) -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onMediaClick: (MediaItemEntity) -> Unit,
    onLongPressPreview: (MediaItemEntity) -> Unit,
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
    copiedEditPresetAvailable: Boolean = false,
    onSavePdfSelected: () -> Unit = {},
    onPasteEditsSelected: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showInlineSearch by remember { mutableStateOf(false) }
    val isSelectionMode = selectedIds.isNotEmpty()
    val context = LocalContext.current
    val imageLoader = remember(context) { GalleryImageLoader.get(context) }
    val cornerDp = LocalEditorialCornerDp.current

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    val isHeaderCollapsed by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 36
        }
    }

    val flatGridItems = remember(sections) {
        buildList<MediaItemEntity?> {
            sections.forEach { sec ->
                add(null)
                addAll(sec.items)
            }
        }
    }

    val currentDateBubble by remember(flatGridItems, groupingMode) {
        derivedStateOf {
            val firstIdx = gridState.firstVisibleItemIndex.coerceIn(0, (flatGridItems.size - 1).coerceAtLeast(0))
            // Tanpa drop(): hindari alokasi list O(N) di setiap perubahan indeks scroll
            var item = flatGridItems.getOrNull(firstIdx)
            var probe = firstIdx
            while (item == null && probe < flatGridItems.size) {
                item = flatGridItems[probe]
                probe++
            }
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
    var pinchAccumulated by remember { mutableFloatStateOf(1f) }
    val currentGridColumns by rememberUpdatedState(gridColumns)
    val currentOnSetGridColumns by rememberUpdatedState(onSetGridColumns)
    val currentOnSetSelection by rememberUpdatedState(onSetSelection)

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isSelectionMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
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
                // Editorial Collapsing Top Bar: Large serif shrinking on scroll + Cari & ⋮
                EditorialCollapsingTopBar(
                    title = "Foto",
                    subtitle = "${allActiveMedia.size} item • ${groupingMode.label} • ${sortOrder.label}",
                    isCollapsed = isHeaderCollapsed,
                    onSearchClick = {
                        showInlineSearch = !showInlineSearch
                        if (!showInlineSearch) onSearchQueryChange("")
                    },
                    extraAction = {
                        IconButton(
                            onClick = onOpenImportSheet,
                            modifier = Modifier.size(48.dp).testTag("header_add_media_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Tambah Media")
                        }
                    },
                    overflowMenuContent = { dismiss ->
                        DropdownMenuItem(
                            text = { Text("Pilih") },
                            leadingIcon = { Icon(Icons.Outlined.CheckBox, null) },
                            onClick = {
                                dismiss()
                                allActiveMedia.firstOrNull()?.let { onSetSelection(it.id, true) }
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                val nextSort = GallerySortOrder.entries[
                                    (GallerySortOrder.entries.indexOf(sortOrder) + 1) % GallerySortOrder.entries.size
                                ]
                                Text("Urutkan: ${sortOrder.label} → ${nextSort.label}")
                            },
                            leadingIcon = { Icon(Icons.Outlined.Sort, null) },
                            onClick = {
                                val nextSort = GallerySortOrder.entries[
                                    (GallerySortOrder.entries.indexOf(sortOrder) + 1) % GallerySortOrder.entries.size
                                ]
                                onSelectSortOrder(nextSort)
                                dismiss()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                val nextGrid = when (gridColumns) {
                                    2 -> 3
                                    3 -> 4
                                    4 -> 5
                                    5 -> 6
                                    else -> 2
                                }
                                Text("Ukuran Grid: ${gridColumns} Kolom → ${nextGrid}")
                            },
                            leadingIcon = { Icon(Icons.Outlined.GridView, null) },
                            onClick = {
                                val nextGrid = when (gridColumns) {
                                    2 -> 3
                                    3 -> 4
                                    4 -> 5
                                    5 -> 6
                                    else -> 2
                                }
                                onSetGridColumns(nextGrid)
                                dismiss()
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        TimelineGroupingMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Kelompok ${mode.label}",
                                        fontWeight = if (mode == groupingMode) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = { Icon(Icons.Outlined.Tune, null) },
                                onClick = {
                                    onSelectGroupingMode(mode)
                                    dismiss()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Tambah Media") },
                            leadingIcon = { Icon(Icons.Outlined.AddPhotoAlternate, null) },
                            onClick = {
                                dismiss()
                                onOpenImportSheet()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Cloud Aman") },
                            leadingIcon = { Icon(Icons.Outlined.CloudQueue, null) },
                            onClick = {
                                dismiss()
                                onOpenCloudSync()
                            }
                        )
                    }
                )

                AnimatedVisibility(
                    visible = showInlineSearch,
                    enter = fadeIn(tween(220, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(180, easing = FastOutSlowInEasing))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 10.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("Cari nama, tanggal, lokasi, wajah, OCR...") },
                            singleLine = true,
                            shape = RoundedCornerShape(cornerDp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_media_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = onOpenSmartSearch,
                            shape = RoundedCornerShape(cornerDp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.height(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text("Filter AI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Editorial Filter Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                items(items = GalleryFilterChip.entries, key = { it.name }, contentType = { "filter_chip" }) { chip ->
                    val selected = chip == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(chip) },
                        label = { Text(chip.label, style = MaterialTheme.typography.labelMedium) },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("filter_chip_${chip.name}")
                    )
                }
            }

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
                        Text("Tidak ada media yang cocok", style = MaterialTheme.typography.titleLarge)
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
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                pinchAccumulated = 1f
                                do {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } >= 2) {
                                        val zoom = event.calculateZoom()
                                        pinchAccumulated *= zoom
                                        val cols = currentGridColumns
                                        if (pinchAccumulated > 1.22f && cols > 2) {
                                            currentOnSetGridColumns(cols - 1)
                                            pinchAccumulated = 1f
                                        } else if (pinchAccumulated < 0.82f && cols < 6) {
                                            currentOnSetGridColumns(cols + 1)
                                            pinchAccumulated = 1f
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                ) {
                    val dragProcessedIds = remember { mutableSetOf<String>() }
                    val hitTestVisibleItemId: (androidx.compose.ui.geometry.Offset) -> String? = { pos ->
                        val px = pos.x.roundToInt()
                        val py = pos.y.roundToInt()
                        gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                            val ox = info.offset.x
                            val oy = info.offset.y
                            val w = info.size.width
                            val h = info.size.height
                            px in ox..(ox + w) && py in oy..(oy + h)
                        }?.let { info ->
                            (info.key as? String)?.takeIf { !it.startsWith("header_") }
                        }
                    }

                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(gridColumns),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 18.dp,
                            top = 4.dp,
                            bottom = 104.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isSelectionMode) {
                                    Modifier.pointerInput(isSelectionMode) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { offset ->
                                                dragProcessedIds.clear()
                                                hitTestVisibleItemId(offset)?.let { hitId ->
                                                    dragProcessedIds.add(hitId)
                                                    currentOnSetSelection(hitId, true)
                                                }
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                hitTestVisibleItemId(change.position)?.let { hitId ->
                                                    if (dragProcessedIds.add(hitId)) {
                                                        currentOnSetSelection(hitId, true)
                                                    }
                                                }
                                            },
                                            onDragEnd = { dragProcessedIds.clear() },
                                            onDragCancel = { dragProcessedIds.clear() }
                                        )
                                    }
                                } else Modifier
                            )
                    ) {
                        sections.forEach { section ->
                            item(
                                key = "header_${section.header}",
                                contentType = "section_header",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = section.header,
                                        style = MaterialTheme.typography.titleMedium,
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
                                key = { it.id },
                                contentType = { if (it.isVideo) "video_tile" else "photo_tile" }
                            ) { mediaItem ->
                                MediaThumbnailTile(
                                    item = mediaItem,
                                    isSelectionMode = isSelectionMode,
                                    isSelectedProvider = { mediaItem.id in selectedIds },
                                    thumbnailSizePx = if (gridColumns >= 4) 220 else 300,
                                    parentContext = context,
                                    parentImageLoader = imageLoader,
                                    parentCornerDp = cornerDp,
                                    onClick = {
                                        if (isSelectionMode) onToggleSelection(mediaItem.id)
                                        else onMediaClick(mediaItem)
                                    },
                                    onLongClick = {
                                        if (isSelectionMode) onToggleSelection(mediaItem.id)
                                        else onLongPressPreview(mediaItem)
                                    }
                                )
                            }
                        }
                    }

                    // Fast Scroller with Date Label
                    if (flatGridItems.size > 12) {
                        val density = LocalDensity.current
                        val thumbSizePx = with(density) { 42.dp.toPx() }
                        val trackRangePx = (scrollerHeightPx - thumbSizePx).coerceAtLeast(1f)
                        val thumbOffsetY = (scrollFraction * trackRangePx).roundToInt()

                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(40.dp)
                                .onSizeChanged { scrollerHeightPx = it.height.toFloat().coerceAtLeast(1f) }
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
                                color = if (isFastDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset { IntOffset(0, thumbOffsetY) }
                                    .padding(end = 4.dp)
                                    .width(6.dp)
                                    .height(42.dp)
                            ) {}
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = (isFastDragging || gridState.isScrollInProgress) && currentDateBubble.isNotEmpty(),
                            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(200, easing = FastOutSlowInEasing)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset { IntOffset(0, thumbOffsetY) }
                                .padding(end = 36.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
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

        // Multi-Select Action Bar
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = fadeIn(tween(220, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(200, easing = FastOutSlowInEasing)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(cornerDp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                var moreSelectionMenu by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectionActionItem(Icons.Filled.Favorite, "Favorit", onClick = onFavoriteSelected)
                    SelectionActionItem(Icons.Filled.DriveFileMove, "Album", onClick = onMoveToAlbumSelected)
                    SelectionActionItem(Icons.Filled.Share, "Bagikan", onClick = onShareSelected)
                    SelectionActionItem(Icons.Filled.DeleteOutline, "Hapus", isDestructive = true, onClick = onDeleteSelected)
                    Box {
                        SelectionActionItem(Icons.Filled.MoreVert, "Lainnya", onClick = { moreSelectionMenu = true })
                        DropdownMenu(
                            expanded = moreSelectionMenu,
                            onDismissRequest = { moreSelectionMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Simpan sebagai PDF") },
                                leadingIcon = { Icon(Icons.Filled.PictureAsPdf, null) },
                                onClick = {
                                    moreSelectionMenu = false
                                    onSavePdfSelected()
                                }
                            )
                            if (copiedEditPresetAvailable) {
                                DropdownMenuItem(
                                    text = { Text("Tempel Edit ke Pilihan") },
                                    leadingIcon = { Icon(Icons.Filled.ContentPaste, null) },
                                    onClick = {
                                        moreSelectionMenu = false
                                        onPasteEditsSelected()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Kunci ke Brankas") },
                                leadingIcon = { Icon(Icons.Filled.Lock, null) },
                                onClick = {
                                    moreSelectionMenu = false
                                    onLockSelected()
                                }
                            )
                        }
                    }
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
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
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
