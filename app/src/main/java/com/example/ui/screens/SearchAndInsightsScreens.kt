package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.media.GalleryImageLoader
import com.example.data.model.GalleryFilterChip
import com.example.data.model.GallerySortOrder
import com.example.data.model.MediaItemEntity
import com.example.ui.components.MediaThumbnailTile
import com.example.ui.util.Formatters
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartSearchScreen(
    allMedia: List<MediaItemEntity>,
    query: String,
    selectedFilter: GalleryFilterChip,
    sortOrder: GallerySortOrder,
    gridColumns: Int,
    aiScanProgress: Pair<Int, Int>?,
    filterAndSearch: (List<MediaItemEntity>, GalleryFilterChip, String) -> List<MediaItemEntity>,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (GalleryFilterChip) -> Unit,
    onSelectSortOrder: (GallerySortOrder) -> Unit,
    onScanAi: () -> Unit,
    onMediaClick: (MediaItemEntity) -> Unit,
    onBack: () -> Unit
) {
    var showSortMenu by remember { mutableStateOf(false) }

    val filteredResults = remember(allMedia, selectedFilter, query) {
        filterAndSearch(allMedia, selectedFilter, query)
    }

    val topAiLabels = remember(allMedia) {
        allMedia.flatMap { item ->
            item.detectedLabelsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key }
    }

    val faceCountTotal = remember(allMedia) { allMedia.count { it.faceCount > 0 } }
    val ocrCountTotal = remember(allMedia) { allMedia.count { it.detectedText.isNotBlank() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pencarian Cerdas") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier.testTag("smart_search_sort_btn")
                        ) {
                            Icon(Icons.Filled.Sort, contentDescription = "Urutkan")
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            GallerySortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            order.label,
                                            fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        onSelectSortOrder(order)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Cari nama, tanggal, objek, wajah, OCR, lokasi...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Bersihkan")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("smart_search_input")
            )

            // AI Scanner Bar
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Analisis AI Lokal (ML Kit)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "$faceCountTotal foto wajah • $ocrCountTotal foto berteks OCR",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onScanAi,
                            enabled = aiScanProgress == null && allMedia.isNotEmpty(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("smart_search_scan_ai_btn")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (aiScanProgress != null) "Memindai..." else "Pindai AI")
                        }
                    }
                    aiScanProgress?.let { (cur, total) ->
                        val prog = if (total > 0) cur.toFloat() / total.toFloat() else 0f
                        LinearProgressIndicator(
                            progress = { prog },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Memindai foto $cur dari $total...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Quick AI & Smart Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                item {
                    AssistChip(
                        onClick = { onSelectFilter(GalleryFilterChip.FACES) },
                        label = { Text("Wajah ($faceCountTotal)") },
                        leadingIcon = { Icon(Icons.Filled.Face, null, Modifier.size(16.dp)) }
                    )
                }
                if (ocrCountTotal > 0) {
                    item {
                        AssistChip(
                            onClick = {
                                val firstWord = allMedia.firstOrNull { it.detectedText.isNotBlank() }
                                    ?.detectedText?.trim()?.split(Regex("\\s+"))?.firstOrNull() ?: ""
                                if (firstWord.isNotBlank()) onQueryChange(firstWord)
                            },
                            label = { Text("Teks OCR ($ocrCountTotal)") },
                            leadingIcon = { Icon(Icons.Filled.TextFields, null, Modifier.size(16.dp)) }
                        )
                    }
                }
                items(topAiLabels) { label ->
                    AssistChip(
                        onClick = { onQueryChange(label) },
                        label = { Text(label) }
                    )
                }
            }

            // Format Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(GalleryFilterChip.entries) { chip ->
                    FilterChip(
                        selected = chip == selectedFilter,
                        onClick = { onSelectFilter(chip) },
                        label = { Text(chip.label) }
                    )
                }
            }

            Text(
                text = "${filteredResults.size} hasil • Urutan: ${sortOrder.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )

            if (filteredResults.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tidak ditemukan media yang sesuai. Coba pindai AI atau ubah kata kunci pencarian.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = filteredResults,
                        key = { it.id },
                        contentType = { if (it.isVideo) "video_tile" else "photo_tile" }
                    ) { item ->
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
    }
}

private data class MapCluster(
    val id: String,
    val centerLat: Double,
    val centerLon: Double,
    val items: List<MediaItemEntity>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoMapScreen(
    activeMedia: List<MediaItemEntity>,
    onBack: () -> Unit,
    onMediaClick: (MediaItemEntity) -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { GalleryImageLoader.get(context) }

    val geotagged = remember(activeMedia) {
        activeMedia.filter { it.latitude != null && it.longitude != null }
    }

    // Group nearby geotagged photos into clusters (~0.02 deg bucket)
    val clusters = remember(geotagged) {
        geotagged.groupBy { item ->
            val latBucket = ((item.latitude ?: 0.0) * 50.0).roundToInt()
            val lonBucket = ((item.longitude ?: 0.0) * 50.0).roundToInt()
            "${latBucket}_$lonBucket"
        }.entries.map { (key, list) ->
            val avgLat = list.mapNotNull { it.latitude }.average()
            val avgLon = list.mapNotNull { it.longitude }.average()
            MapCluster(key, avgLat, avgLon, list)
        }
    }

    var selectedClusterId by remember(clusters) { mutableStateOf(clusters.firstOrNull()?.id) }
    val selectedCluster = remember(clusters, selectedClusterId) {
        clusters.firstOrNull { it.id == selectedClusterId } ?: clusters.firstOrNull()
    }

    var mapZoom by remember { mutableFloatStateOf(1f) }
    var mapPan by remember { mutableStateOf(Offset.Zero) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Peta Foto GPS")
                        Text(
                            "${geotagged.size} foto di ${clusters.size} titik lokasi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        if (geotagged.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Belum Ada Foto Berlokasi GPS", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Impor foto yang memiliki metadata EXIF koordinat GPS untuk melihat persebarannya di Peta Foto.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val minLat = remember(clusters) { (clusters.minOf { it.centerLat } - 0.15).coerceAtLeast(-85.0) }
            val maxLat = remember(clusters) { (clusters.maxOf { it.centerLat } + 0.15).coerceAtMost(85.0) }
            val minLon = remember(clusters) { (clusters.minOf { it.centerLon } - 0.15).coerceAtLeast(-180.0) }
            val maxLon = remember(clusters) { (clusters.maxOf { it.centerLon } + 0.15).coerceAtMost(180.0) }
            val latSpan = (maxLat - minLat).coerceAtLeast(0.05)
            val lonSpan = (maxLon - minLon).coerceAtLeast(0.05)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Interactive Coordinate Geo-Canvas Map
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF0E1B2A))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                mapZoom = (mapZoom * zoom).coerceIn(0.8f, 4f)
                                mapPan = Offset(
                                    x = (mapPan.x + pan.x).coerceIn(-600f, 600f),
                                    y = (mapPan.y + pan.y).coerceIn(-600f, 600f)
                                )
                            }
                        }
                ) {
                    val density = LocalDensity.current
                    val widthPx = with(density) { maxWidth.toPx() }
                    val heightPx = with(density) { maxHeight.toPx() }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridColor = Color(0xFF213A56)
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                        for (i in 1..7) {
                            val x = size.width * (i / 8f)
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f, pathEffect = dash)
                            val y = size.height * (i / 8f)
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f, pathEffect = dash)
                        }
                    }

                    clusters.forEach { cluster ->
                        val normX = ((cluster.centerLon - minLon) / lonSpan).toFloat()
                        val normY = (1.0 - (cluster.centerLat - minLat) / latSpan).toFloat()

                        val baseX = widthPx * (0.12f + normX * 0.76f)
                        val baseY = heightPx * (0.12f + normY * 0.76f)

                        val screenX = ((baseX - widthPx / 2f) * mapZoom + widthPx / 2f + mapPan.x).roundToInt()
                        val screenY = ((baseY - heightPx / 2f) * mapZoom + heightPx / 2f + mapPan.y).roundToInt()
                        val pinSizePx = with(density) { 58.dp.toPx() }
                        val isSelected = selectedCluster?.id == cluster.id

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (screenX - pinSizePx / 2f).roundToInt(),
                                        (screenY - pinSizePx / 2f).roundToInt()
                                    )
                                }
                                .clickable { selectedClusterId = cluster.id }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 62.dp else 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (isSelected) 3.dp else 2.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(cluster.items.first().uriString)
                                        .size(220)
                                        .allowRgb565(true)
                                        .crossfade(false)
                                        .build(),
                                    imageLoader = imageLoader,
                                    contentDescription = cluster.items.first().displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)
                                ) {
                                    Text(
                                        text = "${cluster.items.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                    ) {
                        Text(
                            text = "Cubit untuk zoom • Geser untuk jelajah",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Selected Cluster Strip
                selectedCluster?.let { cluster ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cluster.items.first().locationLabel
                                            ?: String.format(Locale.US, "%.4f, %.4f", cluster.centerLat, cluster.centerLon),
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${cluster.items.size} foto di area koordinat ini",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val geoUri = Uri.parse("geo:${cluster.centerLat},${cluster.centerLon}?q=${cluster.centerLat},${cluster.centerLon}")
                                        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        runCatching { context.startActivity(mapIntent) }
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Filled.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Buka Peta")
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(cluster.items, key = { it.id }) { item ->
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(item.uriString)
                                            .size(220)
                                            .allowRgb565(true)
                                            .crossfade(false)
                                            .build(),
                                        imageLoader = imageLoader,
                                        contentDescription = item.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onMediaClick(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanerScreen(
    duplicateGroups: List<List<MediaItemEntity>>,
    blurryPhotos: List<MediaItemEntity>,
    onMoveToTrash: (List<String>) -> Unit,
    onRescanAiAndBlur: () -> Unit,
    onMediaClick: (MediaItemEntity) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val extraDuplicateIds = remember(duplicateGroups) {
        duplicateGroups.flatMap { it.drop(1) }.map { it.id }
    }
    val extraDuplicateBytes = remember(duplicateGroups) {
        duplicateGroups.flatMap { it.drop(1) }.sumOf { it.sizeBytes }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Deteksi Duplikat & Foto Buram") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Filled.FilterNone, null, Modifier.size(16.dp)) }
                ) { Text("Duplikat (${extraDuplicateIds.size})") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Filled.BlurOn, null, Modifier.size(16.dp)) }
                ) { Text("Foto Buram (${blurryPhotos.size})") }
            }

            if (selectedTab == 0) {
                if (duplicateGroups.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "Tidak ada file duplikat berdasarkan sidik jari SHA-256.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Button(
                        onClick = { onMoveToTrash(extraDuplicateIds) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clean_duplicates_btn")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hapus ${extraDuplicateIds.size} Duplikat Ekstra (Hemat ${Formatters.formatFileSize(extraDuplicateBytes)})")
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(duplicateGroups) { group ->
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "${group.size} salinan identik • ${Formatters.formatFileSize(group.first().sizeBytes)}/file",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(group.indices.toList()) { idx ->
                                            val item = group[idx]
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Box(modifier = Modifier.size(92.dp)) {
                                                    MediaThumbnailTile(
                                                        item = item,
                                                        isSelectionMode = false,
                                                        isSelected = false,
                                                        onClick = { onMediaClick(item) },
                                                        onLongClick = {}
                                                    )
                                                }
                                                Text(
                                                    text = if (idx == 0) "Asli Disimpan" else "Duplikat",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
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
                OutlinedButton(
                    onClick = onRescanAiAndBlur,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pindai Ulang Ketajaman & AI Semua Foto")
                }

                if (blurryPhotos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "Semua foto terlihat tajam (skor Laplacian >= 24).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Button(
                        onClick = { onMoveToTrash(blurryPhotos.map { it.id }) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clean_blurry_btn")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pindahkan ${blurryPhotos.size} Foto Buram ke Sampah")
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = blurryPhotos,
                            key = { it.id },
                            contentType = { "blurry_tile" }
                        ) { item ->
                            Box {
                                MediaThumbnailTile(
                                    item = item,
                                    isSelectionMode = false,
                                    isSelected = false,
                                    onClick = { onMediaClick(item) },
                                    onLongClick = {}
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                ) {
                                    Text(
                                        text = "Skor ${item.blurScore.toInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
