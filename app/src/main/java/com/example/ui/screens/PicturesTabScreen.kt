package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.data.media.GalleryImageLoader
import com.example.data.model.GalleryFilterChip
import com.example.data.model.GallerySortOrder
import com.example.data.model.MediaItemEntity
import com.example.data.model.TimelineGroupingMode
import com.example.ui.TimelineSection
import com.example.ui.components.EditorialCollapsingTopBar
import com.example.ui.components.EmptyGalleryState
import com.example.ui.components.MediaThumbnailTile
import com.example.ui.theme.LocalEditorialCornerDp
import com.example.ui.util.Formatters
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val FilterPillShape = RoundedCornerShape(20.dp)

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

    // CompositionLocal dibaca sekali di sini lalu diteruskan sebagai nilai biasa ke item lazy.
    val colors = MaterialTheme.colorScheme
    val headerColor = colors.onBackground
    val countColor = colors.onSurfaceVariant
    val headerStyle = MaterialTheme.typography.titleSmall
    val countStyle = MaterialTheme.typography.labelMedium

    val gridState = rememberLazyGridState()

    // State turunan (Boolean) -> hanya berubah dua kali per arah scroll. Dibaca DI DALAM top bar
    // lewat provider, sehingga layar Foto tidak ikut recompose ketika header collapse.
    val isHeaderCollapsed = remember {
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

    val currentGridColumns by rememberUpdatedState(gridColumns)
    val currentOnSetGridColumns by rememberUpdatedState(onSetGridColumns)
    val currentOnSetSelection by rememberUpdatedState(onSetSelection)

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isSelectionMode) {
                Surface(color = colors.surface) {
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
                EditorialCollapsingTopBar(
                    title = "Foto",
                    subtitle = "${allActiveMedia.size} item • ${groupingMode.label} • ${sortOrder.label}",
                    isCollapsed = false,
                    isCollapsedProvider = { isHeaderCollapsed.value },
                    onSearchClick = {
                        showInlineSearch = !showInlineSearch
                        if (!showInlineSearch) onSearchQueryChange("")
                    },
                    // Satu-satunya pintu impor foto & video: ikon "+" di bilah atas.
                    extraAction = {
                        FilledTonalIconButton(
                            onClick = onOpenImportSheet,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colors.primaryContainer,
                                contentColor = colors.primary
                            ),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("header_add_media_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Tambah Media")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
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
                    enter = fadeIn(tween(200, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(160, easing = FastOutSlowInEasing))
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
                            shape = RoundedCornerShape(26.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = colors.surfaceContainer,
                                focusedContainerColor = colors.surfaceContainer,
                                unfocusedBorderColor = colors.outlineVariant,
                                focusedBorderColor = colors.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_media_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = onOpenSmartSearch,
                            shape = RoundedCornerShape(26.dp),
                            color = colors.primaryContainer,
                            modifier = Modifier.height(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text("Filter AI", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                            }
                        }
                    }
                }
            }

            FilterPillRow(
                selected = selectedFilter,
                onSelect = onSelectFilter
            )

            if (allActiveMedia.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyGalleryState()
                }
            } else if (sections.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tidak ada media yang cocok", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ubah filter format atau kata kunci pencarian Anda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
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
                                // Variabel lokal biasa (bukan MutableState): tidak ada tulis-snapshot per event sentuh.
                                var pinchAccumulated = 1f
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
                    val hitTestVisibleItemId: (Offset) -> String? = { pos ->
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
                            start = 10.dp,
                            end = 20.dp,
                            top = 2.dp,
                            bottom = 104.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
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
                                        .padding(start = 6.dp, end = 4.dp, top = 18.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = section.header,
                                        style = headerStyle,
                                        color = headerColor
                                    )
                                    Text(
                                        text = section.items.size.toString(),
                                        style = countStyle,
                                        color = countColor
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

                    // Fast scroller dipisah ke composable sendiri: semua pembacaan posisi scroll terjadi
                    // di fase Layout/Draw di dalamnya, jadi scroll tidak me-recompose layar ini.
                    if (flatGridItems.size > 12) {
                        TimelineFastScroller(
                            gridState = gridState,
                            flatItems = flatGridItems,
                            groupingMode = groupingMode,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }
            }
        }

        // Multi-Select Action Bar
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = fadeIn(tween(200, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(160, easing = FastOutSlowInEasing)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Datar (tanpa shadow/tonal elevation) agar ringan di GPU low-end.
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.outlineVariant),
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

/**
 * Filter format. Hanya 8 entri tetap -> Row biasa + horizontalScroll (tanpa mesin LazyRow),
 * dan pil ringan (Box + Text) menggantikan FilterChip Material yang jauh lebih berat.
 */
@Composable
private fun FilterPillRow(
    selected: GalleryFilterChip,
    onSelect: (GalleryFilterChip) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 2.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GalleryFilterChip.entries.forEach { chip ->
            FilterPill(
                label = chip.label,
                isSelected = chip == selected,
                onClick = { onSelect(chip) },
                modifier = Modifier.testTag("filter_chip_${chip.name}")
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(FilterPillShape)
            .then(if (isSelected) Modifier.background(colors.primaryContainer) else Modifier)
            .border(
                width = 1.dp,
                color = if (isSelected) colors.primary.copy(alpha = 0.55f) else colors.outlineVariant,
                shape = FilterPillShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isSelected) colors.primary else colors.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/** Posisi scroll 0..1 (dengan pecahan offset agar gerak thumb halus, bukan melompat per baris). */
private fun scrollFractionOf(state: LazyGridState): Float {
    val info = state.layoutInfo
    val total = info.totalItemsCount
    val visible = info.visibleItemsInfo
    if (total <= 0 || visible.isEmpty()) return 0f
    val firstHeight = visible[0].size.height.coerceAtLeast(1)
    val position = state.firstVisibleItemIndex + state.firstVisibleItemScrollOffset / firstHeight.toFloat()
    val maxFirst = (total - visible.size).coerceAtLeast(1)
    return (position / maxFirst).coerceIn(0f, 1f)
}

/**
 * Menempatkan child di sepanjang track vertikal. Posisi dihitung di blok placement (fase Layout),
 * sehingga perubahan scroll hanya memicu penempatan ulang node ini, bukan recomposition.
 */
private fun Modifier.placeAlongTrack(
    thumbHeightPx: Int,
    endInsetPx: Int,
    fractionProvider: () -> Float
): Modifier = this.layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints())
    val w = constraints.maxWidth
    val h = if (constraints.hasBoundedHeight) constraints.maxHeight else placeable.height
    layout(w, h) {
        val range = (h - thumbHeightPx).coerceAtLeast(0)
        val y = (fractionProvider() * range).roundToInt() + (thumbHeightPx - placeable.height) / 2
        placeable.placeRelative(w - placeable.width - endInsetPx, y)
    }
}

@Composable
private fun TimelineFastScroller(
    gridState: LazyGridState,
    flatItems: List<MediaItemEntity?>,
    groupingMode: TimelineGroupingMode,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val thumbHeightPx = with(density) { 44.dp.toPx() }
    val thumbWidthPx = with(density) { 5.dp.toPx() }
    val thumbInsetPx = with(density) { 3.dp.toPx() }
    val bubbleEndInsetPx = with(density) { 18.dp.roundToPx() }
    val thumbHeightInt = thumbHeightPx.roundToInt()

    val colors = MaterialTheme.colorScheme
    val idleColor = colors.onSurfaceVariant
    val activeColor = colors.primary
    val bubbleColor = colors.primary
    val bubbleTextColor = colors.onPrimary
    val bubbleTextStyle = MaterialTheme.typography.labelLarge

    // Label tanggal hanya berubah string-nya saat melewati batas grup -> recomposition jarang.
    val label by remember(flatItems, groupingMode) {
        derivedStateOf {
            val last = flatItems.size - 1
            if (last < 0) {
                ""
            } else {
                var i = gridState.firstVisibleItemIndex.coerceIn(0, last)
                var item = flatItems[i]
                while (item == null && i < last) {
                    i++
                    item = flatItems[i]
                }
                item?.let { Formatters.formatFastScrollLabel(it.dateTakenMs, groupingMode) } ?: ""
            }
        }
    }

    val active = isDragging || gridState.isScrollInProgress
    // Nilai alpha dibaca hanya di lambda draw/graphicsLayer (bukan di Composition).
    val fade = animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(
            durationMillis = 160,
            delayMillis = if (active) 0 else 650,
            easing = FastOutSlowInEasing
        ),
        label = "scroller_fade"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(20.dp)
            .pointerInput(flatItems.size) {
                val lastIndex = (flatItems.size - 1).coerceAtLeast(0)
                var lastTarget = -1
                fun scrub(y: Float) {
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val target = ((y / h).coerceIn(0f, 1f) * lastIndex).roundToInt()
                    // Lewati target yang sama: tidak meluncurkan coroutine baru per event sentuh.
                    if (target != lastTarget) {
                        lastTarget = target
                        scope.launch { gridState.scrollToItem(target) }
                    }
                }
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        scrub(offset.y)
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        scrub(change.position.y)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false }
                )
            }
            // Thumb digambar langsung di fase Draw (tanpa node Canvas/Box tambahan).
            .drawBehind {
                val a = fade.value
                if (a > 0.01f) {
                    val range = (size.height - thumbHeightPx).coerceAtLeast(0f)
                    drawRoundRect(
                        color = if (isDragging) activeColor else idleColor,
                        topLeft = Offset(
                            x = size.width - thumbWidthPx - thumbInsetPx,
                            y = scrollFractionOf(gridState) * range
                        ),
                        size = Size(thumbWidthPx, thumbHeightPx),
                        cornerRadius = CornerRadius(thumbWidthPx / 2f, thumbWidthPx / 2f),
                        alpha = a * (if (isDragging) 1f else 0.7f)
                    )
                }
            }
            .testTag("timeline_fast_scroller")
    ) {
        if (label.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .placeAlongTrack(
                        thumbHeightPx = thumbHeightInt,
                        endInsetPx = bubbleEndInsetPx,
                        fractionProvider = { scrollFractionOf(gridState) }
                    )
                    .graphicsLayer { alpha = fade.value }
                    .background(bubbleColor, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = label,
                    style = bubbleTextStyle,
                    color = bubbleTextColor,
                    maxLines = 1
                )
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
