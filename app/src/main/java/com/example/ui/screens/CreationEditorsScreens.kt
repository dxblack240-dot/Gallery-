package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.media.CollageLayoutMode
import com.example.data.media.GalleryImageLoader
import com.example.data.media.VideoCompressionPreset
import com.example.data.media.VideoEditConfig
import com.example.data.media.VideoEditorEngine
import com.example.data.media.VideoFilterMode
import com.example.data.model.MediaItemEntity
import com.example.ui.util.Formatters
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoEditorScreen(
    primaryItem: MediaItemEntity,
    allVideos: List<MediaItemEntity>,
    exportProgress: Float?,
    audioConvertProgress: Float? = null,
    onCancel: () -> Unit,
    onExportVideo: (VideoEditConfig) -> Unit,
    onConvertToAudio: (trimStartMs: Long, trimEndMs: Long?) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val totalDurationMs = primaryItem.durationMs.coerceAtLeast(1000L)

    var trimRange by remember { mutableStateOf(0f..totalDurationMs.toFloat()) }
    var speed by remember { mutableFloatStateOf(1f) }
    var muteAudio by remember { mutableStateOf(false) }
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(0f) }
    var sharpness by remember { mutableFloatStateOf(0f) }
    var filterMode by remember { mutableStateOf(VideoFilterMode.NONE) }
    var compression by remember { mutableStateOf(VideoCompressionPreset.ORIGINAL) }
    val mergeClipIds = remember { mutableStateListOf(primaryItem.id) }
    var showMergePickerDialog by remember { mutableStateOf(false) }

    val exoPlayer = remember(primaryItem.uriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(primaryItem.uriString)))
            prepare()
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    var isPlaying by remember { mutableStateOf(false) }

    var hasAppliedVideoEffects by remember { mutableStateOf(false) }

    LaunchedEffect(speed, muteAudio) {
        exoPlayer.setPlaybackSpeed(speed)
        exoPlayer.volume = if (muteAudio) 0f else 1f
    }

    LaunchedEffect(filterMode, brightness, contrast, sharpness, rotationDegrees) {
        delay(50L)
        val previewEffects = VideoEditorEngine.buildPreviewVideoEffects(
            filterMode = filterMode,
            brightness = brightness,
            contrast = contrast,
            sharpness = sharpness,
            rotationDegrees = rotationDegrees
        )
        if (previewEffects.isEmpty() && !hasAppliedVideoEffects) {
            return@LaunchedEffect
        }
        runCatching {
            exoPlayer.setVideoEffects(previewEffects)
            hasAppliedVideoEffects = previewEffects.isNotEmpty()
            if (!exoPlayer.isPlaying) {
                exoPlayer.seekTo(exoPlayer.currentPosition)
            }
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
                isPlaying = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    val isExporting = exportProgress != null || audioConvertProgress != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C0D12))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onCancel, enabled = !isExporting) {
                Text("Batal", color = Color.White)
            }
            Text("Editor Video", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Button(
                onClick = {
                    val mergeUris = mergeClipIds.mapNotNull { id ->
                        allVideos.firstOrNull { it.id == id }?.let { Uri.parse(it.uriString) }
                    }
                    onExportVideo(
                        VideoEditConfig(
                            trimStartMs = trimRange.start.toLong(),
                            trimEndMs = trimRange.endInclusive.toLong(),
                            speedMultiplier = speed,
                            removeAudio = muteAudio,
                            rotationDegrees = rotationDegrees,
                            brightness = brightness,
                            contrast = contrast,
                            sharpness = sharpness,
                            filterMode = filterMode,
                            compression = compression,
                            mergeUris = mergeUris
                        )
                    )
                },
                enabled = !isExporting,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("video_editor_export_btn")
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                val activePct = exportProgress ?: audioConvertProgress
                Text(if (isExporting) "${((activePct ?: 0f) * 100).toInt()}%" else "Ekspor")
            }
        }

        if (isExporting) {
            LinearProgressIndicator(
                progress = { exportProgress ?: audioConvertProgress ?: 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
        }

        // Video Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.45f)
                .padding(14.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    isPlaying = exoPlayer.isPlaying
                },
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = exoPlayer
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                onClick = {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    isPlaying = exoPlayer.isPlaying
                },
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Putar/Jeda",
                    tint = Color.White,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Controls Panel
        Surface(
            color = Color(0xFF171820),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.55f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Potong Durasi (${Formatters.formatDuration(trimRange.start.toLong())} - ${Formatters.formatDuration(trimRange.endInclusive.toLong())})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
                RangeSlider(
                    value = trimRange,
                    onValueChange = { range ->
                        if (range.endInclusive - range.start >= 500f) {
                            trimRange = range
                            exoPlayer.seekTo(range.start.toLong())
                        }
                    },
                    valueRange = 0f..totalDurationMs.toFloat()
                )

                // Merge Multiple Clips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Gabung Klip (${mergeClipIds.size} klip)", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    TextButton(onClick = { showMergePickerDialog = true }) {
                        Icon(Icons.Filled.MergeType, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah Klip")
                    }
                }
                if (mergeClipIds.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(mergeClipIds) { clipId ->
                            val clipName = allVideos.firstOrNull { it.id == clipId }?.displayName ?: "Klip"
                            FilterChip(
                                selected = true,
                                onClick = { if (clipId != primaryItem.id) mergeClipIds.remove(clipId) },
                                label = { Text(clipName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                trailingIcon = if (clipId != primaryItem.id) {
                                    { Icon(Icons.Filled.Close, null, Modifier.size(14.dp)) }
                                } else null
                            )
                        }
                    }
                }

                // Speed & Mute & Rotate
                Text("Kecepatan & Personalisasi", style = MaterialTheme.typography.titleSmall, color = Color.White)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0.5f, 1f, 1.5f, 2f)) { spd ->
                        FilterChip(
                            selected = speed == spd,
                            onClick = { speed = spd },
                            label = { Text("${spd}x") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = rotationDegrees != 0,
                            onClick = { rotationDegrees = (rotationDegrees + 90) % 360 },
                            label = { Text("Putar ${rotationDegrees}°") },
                            leadingIcon = { Icon(Icons.Filled.RotateRight, null, Modifier.size(16.dp)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Bisukan Audio Video", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Switch(checked = muteAudio, onCheckedChange = { muteAudio = it })
                }

                // Filter Video
                Text("Filter & Warna Video", style = MaterialTheme.typography.titleSmall, color = Color.White)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VideoFilterMode.entries) { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { filterMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cerah", color = Color.White.copy(alpha = 0.8f), modifier = Modifier.width(86.dp))
                    Slider(
                        value = brightness,
                        onValueChange = { brightness = it },
                        valueRange = -0.35f..0.35f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Kontras", color = Color.White.copy(alpha = 0.8f), modifier = Modifier.width(86.dp))
                    Slider(
                        value = contrast,
                        onValueChange = { contrast = it },
                        valueRange = -0.35f..0.45f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pertajam ${(sharpness * 100).roundToInt()}%", color = Color.White.copy(alpha = 0.8f), modifier = Modifier.width(86.dp))
                    Slider(
                        value = sharpness,
                        onValueChange = { sharpness = it },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (sharpness > 0.02f || filterMode != VideoFilterMode.NONE ||
                    kotlin.math.abs(brightness) > 0.02f || kotlin.math.abs(contrast) > 0.02f ||
                    rotationDegrees != 0
                ) {
                    Text(
                        text = "Filter, warna, rotasi & pertajam aktif real-time di pratinjau dan saat ekspor.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFC8A97E)
                    )
                }

                // Konversi Video ke Audio (.m4a)
                OutlinedButton(
                    onClick = {
                        onConvertToAudio(
                            trimRange.start.toLong(),
                            trimRange.endInclusive.toLong()
                        )
                    },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_to_audio_btn")
                ) {
                    Icon(Icons.Filled.AudioFile, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Konversi Video ke Audio (.m4a)")
                }

                // Compression
                Text("Kompresi Resolusi", style = MaterialTheme.typography.titleSmall, color = Color.White)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VideoCompressionPreset.entries) { preset ->
                        FilterChip(
                            selected = compression == preset,
                            onClick = { compression = preset },
                            label = { Text(preset.label) }
                        )
                    }
                }
            }
        }
    }

    if (showMergePickerDialog) {
        AlertDialog(
            onDismissRequest = { showMergePickerDialog = false },
            title = { Text("Pilih Video untuk Digabung") },
            text = {
                val otherVideos = allVideos.filter { it.id != primaryItem.id }
                if (otherVideos.isEmpty()) {
                    Text("Tambahkan lebih banyak video ke galeri untuk menggabungkan klip.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        otherVideos.take(10).forEach { vid ->
                            val added = vid.id in mergeClipIds
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (added) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (added) mergeClipIds.remove(vid.id) else mergeClipIds.add(vid.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(vid.displayName, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text(Formatters.formatDuration(vid.durationMs), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMergePickerDialog = false }) { Text("Selesai") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollageGifScreen(
    allPhotos: List<MediaItemEntity>,
    initialIds: List<String>,
    startWithGif: Boolean,
    isSaving: Boolean,
    onBack: () -> Unit,
    onCreateCollage: (
        items: List<MediaItemEntity>,
        layout: CollageLayoutMode,
        spacingPx: Int,
        cornerRadiusPx: Float,
        bgColorArgb: Int
    ) -> Unit,
    onCreateGif: (items: List<MediaItemEntity>, frameDelayMs: Int) -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { GalleryImageLoader.get(context) }

    var isGifMode by remember { mutableStateOf(startWithGif) }
    val selectedPhotos = remember {
        mutableStateListOf<MediaItemEntity>().apply {
            val initial = allPhotos.filter { it.id in initialIds }
            if (initial.isNotEmpty()) addAll(initial)
            else addAll(allPhotos.take(4))
        }
    }

    var layoutMode by remember { mutableStateOf(CollageLayoutMode.GRID_AUTO) }
    var spacingPx by remember { mutableIntStateOf(16) }
    var cornerRadiusPx by remember { mutableFloatStateOf(24f) }
    var bgColor by remember { mutableStateOf(Color(0xFF11131A)) }
    var gifDelayMs by remember { mutableIntStateOf(450) }
    var showAddPhotoDialog by remember { mutableStateOf(false) }

    // Animated GIF preview index
    var previewFrameIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(isGifMode, selectedPhotos.size, gifDelayMs) {
        while (isGifMode && selectedPhotos.isNotEmpty()) {
            delay(gifDelayMs.toLong().coerceAtLeast(150L))
            previewFrameIdx = (previewFrameIdx + 1) % selectedPhotos.size
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isGifMode) "Pembuat GIF Animasi" else "Kolase & Gabung Foto") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (isGifMode) onCreateGif(selectedPhotos.toList(), gifDelayMs)
                            else onCreateCollage(
                                selectedPhotos.toList(),
                                layoutMode,
                                spacingPx,
                                cornerRadiusPx,
                                bgColor.toArgb()
                            )
                        },
                        enabled = selectedPhotos.size >= 2 && !isSaving,
                        modifier = Modifier.padding(end = 8.dp).testTag("collage_gif_save_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text("Simpan")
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isGifMode,
                    onClick = { isGifMode = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Filled.ViewCarousel, null, Modifier.size(18.dp)) }
                ) { Text("Kolase / Gabung") }
                SegmentedButton(
                    selected = isGifMode,
                    onClick = { isGifMode = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Filled.GifBox, null, Modifier.size(18.dp)) }
                ) { Text("Buat GIF") }
            }

            // Live Preview Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = bgColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (selectedPhotos.size < 2) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
                        Text(
                            text = "Pilih minimal 2 foto di bawah untuk membuat ${if (isGifMode) "GIF animasi" else "kolase / gabungan foto"}.",
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                } else if (isGifMode) {
                    val frame = selectedPhotos[previewFrameIdx % selectedPhotos.size]
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AsyncImage(
                            model = frame.uriString,
                            imageLoader = imageLoader,
                            contentDescription = frame.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize(0.86f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.align(Alignment.TopEnd).padding(14.dp)
                        ) {
                            Text(
                                text = "GIF Frame ${(previewFrameIdx % selectedPhotos.size) + 1}/${selectedPhotos.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                } else {
                    val previewItems = selectedPhotos.take(6)
                    val gap = (spacingPx / 4).dp
                    val corner = (cornerRadiusPx / 3f).dp
                    when (layoutMode) {
                        CollageLayoutMode.STITCH_HORIZONTAL -> {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(gap)
                            ) {
                                previewItems.forEach { p ->
                                    AsyncImage(
                                        model = p.uriString,
                                        imageLoader = imageLoader,
                                        contentDescription = p.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(corner))
                                    )
                                }
                            }
                        }
                        CollageLayoutMode.STITCH_VERTICAL -> {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(gap)
                            ) {
                                previewItems.forEach { p ->
                                    AsyncImage(
                                        model = p.uriString,
                                        imageLoader = imageLoader,
                                        contentDescription = p.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(corner))
                                    )
                                }
                            }
                        }
                        CollageLayoutMode.GRID_AUTO -> {
                            val rows = previewItems.chunked(2)
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(gap)
                            ) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(gap)
                                    ) {
                                        rowItems.forEach { p ->
                                            AsyncImage(
                                                model = p.uriString,
                                                imageLoader = imageLoader,
                                                contentDescription = p.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(corner))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Photo Strip Selector
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Foto (${selectedPhotos.size})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = { showAddPhotoDialog = true }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pilih Foto")
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selectedPhotos, key = { it.id }) { photo ->
                    Box(modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))) {
                        AsyncImage(
                            model = remember(photo.uriString) {
                                ImageRequest.Builder(context)
                                    .data(photo.uriString)
                                    .size(220)
                                    .allowRgb565(true)
                                    .crossfade(false)
                                    .build()
                            },
                            imageLoader = imageLoader,
                            contentDescription = photo.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            contentAlignment = Alignment.TopEnd,
                            modifier = Modifier
                                .size(48.dp)
                                .align(Alignment.TopEnd)
                                .clickable { selectedPhotos.remove(photo) }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(20.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Hapus foto", tint = Color.White, modifier = Modifier.padding(3.dp))
                            }
                        }
                    }
                }
            }

            // Mode Specific Controls
            if (!isGifMode) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CollageLayoutMode.entries) { mode ->
                        FilterChip(
                            selected = layoutMode == mode,
                            onClick = { layoutMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Jarak", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                    Slider(
                        value = spacingPx.toFloat(),
                        onValueChange = { spacingPx = it.roundToInt() },
                        valueRange = 0f..48f,
                        modifier = Modifier.weight(1f)
                    )
                    Text("Sudut", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 8.dp))
                    Slider(
                        value = cornerRadiusPx,
                        onValueChange = { cornerRadiusPx = it },
                        valueRange = 0f..64f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    listOf(Color(0xFF11131A), Color.White, Color(0xFF0381FE), Color(0xFFFFD6E0), Color(0xFF1B4332)).forEach { c ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { bgColor = c }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (bgColor == c) 2.5.dp else 1.dp,
                                        color = if (bgColor == c) MaterialTheme.colorScheme.primary else Color.Gray,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            } else {
                Text("Kecepatan Frame GIF (${gifDelayMs} ms/frame)", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    items(listOf(200, 350, 500, 750, 1000)) { ms ->
                        FilterChip(
                            selected = gifDelayMs == ms,
                            onClick = { gifDelayMs = ms },
                            label = { Text("${ms}ms") }
                        )
                    }
                }
            }
        }
    }

    if (showAddPhotoDialog) {
        AlertDialog(
            onDismissRequest = { showAddPhotoDialog = false },
            title = { Text("Pilih Foto dari Galeri") },
            text = {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allPhotos, key = { it.id }) { p ->
                        val picked = selectedPhotos.any { it.id == p.id }
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (picked) 3.dp else 0.dp,
                                    color = if (picked) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (picked) selectedPhotos.removeAll { it.id == p.id }
                                    else if (selectedPhotos.size < 12) selectedPhotos.add(p)
                                }
                        ) {
                            AsyncImage(
                                model = remember(p.uriString) {
                                    ImageRequest.Builder(context)
                                        .data(p.uriString)
                                        .size(260)
                                        .allowRgb565(true)
                                        .crossfade(false)
                                        .build()
                                },
                                imageLoader = imageLoader,
                                contentDescription = p.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddPhotoDialog = false }) { Text("Selesai") }
            }
        )
    }
}
