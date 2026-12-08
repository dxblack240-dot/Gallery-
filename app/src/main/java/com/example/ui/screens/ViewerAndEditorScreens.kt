package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurCircular
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MotionPhotosOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.media.GalleryImageLoader
import com.example.data.media.MediaInspector
import com.example.data.model.CloudSyncState
import com.example.data.model.MediaFormat
import com.example.data.model.MediaItemEntity
import com.example.ui.util.Formatters
import com.example.ui.util.TextShareStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MediaViewerScreen(
    items: List<MediaItemEntity>,
    initialMediaId: String,
    isVaultScope: Boolean,
    startSlideshow: Boolean = false,
    autoPlayMotionPhotos: Boolean = true,
    copiedEditPresetAvailable: Boolean = false,
    decryptedUriMap: Map<String, String> = emptyMap(),
    onBack: () -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onEditPhoto: (MediaItemEntity) -> Unit,
    onRemasterPhoto: (MediaItemEntity) -> Unit = {},
    onEraseObjectsPhoto: (MediaItemEntity) -> Unit = {},
    onBackgroundBokehPhoto: (MediaItemEntity) -> Unit = {},
    onPasteEditsToPhoto: (MediaItemEntity) -> Unit = {},
    onEditVideo: (MediaItemEntity) -> Unit,
    onConvertVideoToAudio: (MediaItemEntity) -> Unit = {},
    onCaptureVideoFrame: (MediaItemEntity, Long) -> Unit,
    onRevertToOriginal: (MediaItemEntity) -> Unit,
    onUpdateTags: (MediaItemEntity, String) -> Unit,
    onShare: (MediaItemEntity, stripLocationOverride: Boolean?, captionText: String?, captionStyle: TextShareStyle) -> Unit,
    onShareStyledTextOnly: (rawText: String, style: TextShareStyle, metadataLabel: String?) -> Unit = { _, _, _ -> },
    onMoveToAlbum: (MediaItemEntity) -> Unit,
    onToggleVaultLock: (MediaItemEntity) -> Unit,
    onDelete: (MediaItemEntity) -> Unit
) {
    if (items.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val initialIndex = remember(items, initialMediaId) {
        items.indexOfFirst { it.id == initialMediaId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { items.size })
    val currentItem = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val currentEffectiveUri = decryptedUriMap[currentItem.id] ?: currentItem.uriString

    var showChrome by remember { mutableStateOf(!startSlideshow) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var isSlideshowPlaying by remember { mutableStateOf(startSlideshow) }
    var playMotionPhoto by remember(currentItem.id, autoPlayMotionPhotos) { mutableStateOf(currentItem.isMotionPhoto && autoPlayMotionPhotos) }
    var showTagsDialog by remember { mutableStateOf(false) }
    var tagsInput by remember(currentItem.id) { mutableStateOf(currentItem.tagsCsv) }
    var showStyledTextShareDialog by remember { mutableStateOf(false) }
    var shareCaptionDraft by remember(currentItem.id) {
        mutableStateOf(
            currentItem.detectedText.takeIf { it.isNotBlank() }?.take(160)
                ?: currentItem.displayName.substringBeforeLast('.')
        )
    }
    var selectedTextShareStyle by remember { mutableStateOf(TextShareStyle.KUTIPAN_EDITORIAL) }

    LaunchedEffect(isSlideshowPlaying, pagerState.currentPage, items.size) {
        if (isSlideshowPlaying && items.size > 1) {
            delay(3000L)
            val nextPage = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(nextPage)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(currentItem.id) {
                var accumDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        accumDrag += dragAmount
                        if (accumDrag < -72f) {
                            showInfoSheet = true
                            accumDrag = 0f
                        }
                    }
                )
            }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = items[page]
            val effectiveUri = decryptedUriMap[item.id] ?: item.uriString
            val isCurrent = page == pagerState.currentPage

            if (item.isVideo) {
                VideoViewerPage(
                    uriString = effectiveUri,
                    durationMs = item.durationMs,
                    isActivePage = isCurrent,
                    showControls = showChrome,
                    onToggleControls = { showChrome = !showChrome },
                    onCaptureFrame = { posMs -> onCaptureVideoFrame(item, posMs) }
                )
            } else if (item.isMotionPhoto && playMotionPhoto && isCurrent) {
                MotionPhotoPlaybackPage(
                    item = item,
                    fallbackUri = effectiveUri,
                    onTap = { playMotionPhoto = false }
                )
            } else {
                ZoomableImagePage(
                    uriString = effectiveUri,
                    displayName = item.displayName,
                    onTap = { showChrome = !showChrome }
                )
            }
        }

        // Motion Photo live toggle pill
        if (currentItem.isMotionPhoto && showChrome) {
            Surface(
                onClick = { playMotionPhoto = !playMotionPhoto },
                shape = CircleShape,
                color = if (playMotionPhoto) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.68f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 64.dp, end = 16.dp)
                    .heightIn(min = 48.dp)
                    .testTag("motion_photo_toggle")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.MotionPhotosOn, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (playMotionPhoto) "Hentikan Motion" else "Putar Motion",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Slideshow active indicator pill
        if (isSlideshowPlaying) {
            Surface(
                onClick = { isSlideshowPlaying = false },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 62.dp)
                    .heightIn(min = 48.dp)
                    .testTag("slideshow_stop_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Pause, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Slideshow aktif • Ketuk untuk jeda", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }

        // Top Bar Overlay
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("viewer_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentItem.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Formatters.formatDateTime(currentItem.dateTakenMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }

                IconButton(
                    onClick = { isSlideshowPlaying = !isSlideshowPlaying },
                    modifier = Modifier.testTag("viewer_slideshow_btn")
                ) {
                    Icon(
                        imageVector = if (isSlideshowPlaying) Icons.Filled.Pause else Icons.Filled.Slideshow,
                        contentDescription = "Slideshow",
                        tint = if (isSlideshowPlaying) MaterialTheme.colorScheme.primary else Color.White
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = currentItem.mediaFormat.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (currentItem.syncState == CloudSyncState.SYNCED_ARCHIVE) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = "Tersinkron Cloud",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Lainnya", tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Info & Metadata EXIF") },
                            leadingIcon = { Icon(Icons.Filled.Info, null) },
                            onClick = {
                                showMoreMenu = false
                                showInfoSheet = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Kelola Tag Media") },
                            leadingIcon = { Icon(Icons.Filled.Label, null) },
                            onClick = {
                                showMoreMenu = false
                                tagsInput = currentItem.tagsCsv
                                showTagsDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Bagikan dengan Gaya Teks...") },
                            leadingIcon = { Icon(Icons.Filled.Share, null) },
                            onClick = {
                                showMoreMenu = false
                                showStyledTextShareDialog = true
                            }
                        )
                        if (!currentItem.isVideo) {
                            DropdownMenuItem(
                                text = { Text("Bagikan Tanpa Lokasi GPS") },
                                leadingIcon = { Icon(Icons.Filled.LocationOff, null) },
                                onClick = {
                                    showMoreMenu = false
                                    onShare(currentItem, true, null, TextShareStyle.POLOS)
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Konversi Video ke Audio (.m4a)") },
                                leadingIcon = { Icon(Icons.Filled.AudioFile, null) },
                                onClick = {
                                    showMoreMenu = false
                                    onConvertVideoToAudio(currentItem)
                                }
                            )
                        }
                        if (currentItem.originalSourceUri != null) {
                            DropdownMenuItem(
                                text = { Text("Kembalikan ke Asli") },
                                leadingIcon = { Icon(Icons.Filled.Restore, null) },
                                onClick = {
                                    showMoreMenu = false
                                    onRevertToOriginal(currentItem)
                                }
                            )
                        }
                        if (!isVaultScope) {
                            DropdownMenuItem(
                                text = { Text("Salin / Pindah ke Album") },
                                leadingIcon = { Icon(Icons.Filled.DriveFileMove, null) },
                                onClick = {
                                    showMoreMenu = false
                                    onMoveToAlbum(currentItem)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (isVaultScope) "Keluarkan dari Brankas" else "Kunci ke Brankas (AES-256)") },
                            leadingIcon = {
                                Icon(if (isVaultScope) Icons.Filled.LockOpen else Icons.Filled.Lock, null)
                            },
                            onClick = {
                                showMoreMenu = false
                                onToggleVaultLock(currentItem)
                            }
                        )
                    }
                }
            }
        }

        // Bottom Samsung Gallery Action Bar
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewerActionButton(
                    icon = if (currentItem.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    label = "Favorit",
                    tint = if (currentItem.isFavorite) MaterialTheme.colorScheme.secondary else Color.White,
                    testTag = "viewer_favorite_btn",
                    onClick = { onToggleFavorite(currentItem) }
                )

                val canEditPhoto = !currentItem.isVideo && currentItem.mediaFormat != MediaFormat.SVG
                if (canEditPhoto || currentItem.isVideo) {
                    ViewerActionButton(
                        icon = Icons.Filled.Edit,
                        label = if (currentItem.isVideo) "Edit Video" else "Edit",
                        tint = Color.White,
                        testTag = "viewer_edit_btn",
                        onClick = {
                            if (currentItem.isVideo) onEditVideo(currentItem) else onEditPhoto(currentItem)
                        }
                    )
                }

                ViewerActionButton(
                    icon = Icons.Filled.Share,
                    label = "Bagikan",
                    tint = Color.White,
                    testTag = "viewer_share_btn",
                    onClick = { onShare(currentItem, null, null, TextShareStyle.POLOS) }
                )

                ViewerActionButton(
                    icon = Icons.Filled.Info,
                    label = "Detail",
                    tint = Color.White,
                    testTag = "viewer_info_btn",
                    onClick = { showInfoSheet = true }
                )

                ViewerActionButton(
                    icon = Icons.Filled.DeleteOutline,
                    label = "Hapus",
                    tint = Color.White,
                    testTag = "viewer_delete_btn",
                    onClick = { onDelete(currentItem) }
                )
            }
        }
    }

    if (showInfoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 8.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Detail, Saran Edit & EXIF", style = MaterialTheme.typography.titleLarge)
                if (!currentItem.isVideo) {
                    Text(
                        text = "Saran Edit Samsung-Style",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            AssistChip(
                                onClick = {
                                    showInfoSheet = false
                                    onRemasterPhoto(currentItem)
                                },
                                leadingIcon = { Icon(Icons.Filled.AutoFixHigh, null, modifier = Modifier.size(16.dp)) },
                                label = { Text(if (currentItem.blurScore < 28f) "Remaster (Perjelas)" else "Remaster Foto") }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    showInfoSheet = false
                                    onEraseObjectsPhoto(currentItem)
                                },
                                leadingIcon = { Icon(Icons.Filled.CleaningServices, null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Hapus Objek") }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    showInfoSheet = false
                                    onBackgroundBokehPhoto(currentItem)
                                },
                                leadingIcon = { Icon(Icons.Filled.BlurCircular, null, modifier = Modifier.size(16.dp)) },
                                label = { Text(if (currentItem.faceCount > 0) "Efek Potret Bokeh" else "Ganti / Blur Latar") }
                            )
                        }
                        if (copiedEditPresetAvailable) {
                            item {
                                AssistChip(
                                    onClick = {
                                        showInfoSheet = false
                                        onPasteEditsToPhoto(currentItem)
                                    },
                                    leadingIcon = { Icon(Icons.Filled.ContentPaste, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Tempel Edit") }
                                )
                            }
                        }
                    }
                }
                InfoRow("Nama Berkas", currentItem.displayName)
                InfoRow("Format / MIME", "${currentItem.mediaFormat.badgeLabel} (${currentItem.mimeType})")
                InfoRow("Ukuran", Formatters.formatFileSize(currentItem.sizeBytes))
                if (currentItem.width > 0 && currentItem.height > 0) {
                    val mp = (currentItem.width * currentItem.height) / 1_000_000.0
                    InfoRow("Resolusi", "${currentItem.width} x ${currentItem.height} (${String.format("%.1f MP", mp)})")
                }
                if (currentItem.isVideo && currentItem.durationMs > 0) {
                    InfoRow("Durasi", Formatters.formatDuration(currentItem.durationMs))
                }
                InfoRow("Tanggal Diambil", Formatters.formatDateTime(currentItem.dateTakenMs))
                currentItem.cameraModel?.let { InfoRow("Kamera", it) }
                currentItem.exposureInfo?.let { InfoRow("Eksposur", it) }
                currentItem.locationLabel?.let { InfoRow("Lokasi GPS", it) }
                if (currentItem.isMotionPhoto) {
                    InfoRow("Motion Photo", "Aktif (MP4 tertanam)")
                }
                if (currentItem.faceCount > 0) {
                    InfoRow("Deteksi Wajah AI", "${currentItem.faceCount} wajah")
                }
                if (currentItem.detectedLabelsCsv.isNotBlank()) {
                    InfoRow("Objek AI", currentItem.detectedLabelsCsv)
                }
                if (currentItem.detectedText.isNotBlank()) {
                    InfoRow("Teks OCR", currentItem.detectedText.take(120))
                }
                if (!currentItem.isVideo) {
                    val sharpnessLabel = if (currentItem.blurScore < 24f) "Agak Buram (${currentItem.blurScore.toInt()})" else "Tajam (${currentItem.blurScore.toInt()})"
                    InfoRow("Ketajaman", sharpnessLabel)
                }
                InfoRow("Status Cloud", currentItem.syncState.label)
                if (currentItem.tagList.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        currentItem.tagList.forEach { tag ->
                            AssistChip(onClick = { showTagsDialog = true }, label = { Text("#$tag") })
                        }
                    }
                }
            }
        }
    }

    if (showTagsDialog) {
        AlertDialog(
            onDismissRequest = { showTagsDialog = false },
            title = { Text("Kelola Tag Media") },
            text = {
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("Pisahkan dengan koma (misal: Liburan, Keluarga)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateTags(currentItem, tagsInput)
                    showTagsDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showTagsDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showStyledTextShareDialog) {
        val previewFormatted = remember(shareCaptionDraft, selectedTextShareStyle, currentItem.cameraModel) {
            Formatters.formatStyledShareText(
                rawText = shareCaptionDraft.ifBlank { currentItem.displayName.substringBeforeLast('.') },
                style = selectedTextShareStyle,
                metadataLabel = currentItem.cameraModel ?: Formatters.formatDateTime(currentItem.dateTakenMs)
            )
        }
        AlertDialog(
            onDismissRequest = { showStyledTextShareDialog = false },
            title = { Text("Gaya Berbagi Teks") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = shareCaptionDraft,
                        onValueChange = { shareCaptionDraft = it },
                        label = { Text("Teks / Kutipan / OCR") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TextShareStyle.entries) { styleOpt ->
                            FilterChip(
                                selected = selectedTextShareStyle == styleOpt,
                                onClick = { selectedTextShareStyle = styleOpt },
                                label = { Text(styleOpt.label) }
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = previewFormatted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val caption = shareCaptionDraft.trim()
                        showStyledTextShareDialog = false
                        onShare(currentItem, null, caption, selectedTextShareStyle)
                    }
                ) {
                    Text("Bagikan + Media")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val caption = shareCaptionDraft.trim().ifBlank { currentItem.displayName }
                            showStyledTextShareDialog = false
                            onShareStyledTextOnly(
                                caption,
                                selectedTextShareStyle,
                                currentItem.cameraModel ?: Formatters.formatDateTime(currentItem.dateTakenMs)
                            )
                        }
                    ) {
                        Text("Teks Saja")
                    }
                    TextButton(onClick = { showStyledTextShareDialog = false }) { Text("Batal") }
                }
            }
        )
    }
}

@Composable
private fun MotionPhotoPlaybackPage(
    item: MediaItemEntity,
    fallbackUri: String,
    onTap: () -> Unit
) {
    val context = LocalContext.current
    var motionVideoUri by remember(item.id) { mutableStateOf<Uri?>(null) }

    LaunchedEffect(item.id) {
        motionVideoUri = MediaInspector.extractMotionVideoTempUri(context, item)
    }

    if (motionVideoUri == null) {
        ZoomableImagePage(uriString = fallbackUri, displayName = item.displayName, onTap = onTap)
    } else {
        val lifecycleOwner = LocalLifecycleOwner.current
        val exoPlayer = remember(motionVideoUri) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(motionVideoUri!!))
                prepare()
                playWhenReady = true
                repeatMode = Player.REPEAT_MODE_ONE
            }
        }
        DisposableEffect(lifecycleOwner, exoPlayer) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                    exoPlayer.pause()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                exoPlayer.release()
            }
        }
        Box(modifier = Modifier.fillMaxSize().clickable(onClick = onTap)) {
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
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.6f)
        )
    }
}

@Composable
private fun ViewerActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(23.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
private fun ZoomableImagePage(
    uriString: String,
    displayName: String,
    onTap: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { GalleryImageLoader.get(context) }
    var targetScale by remember(uriString) { mutableFloatStateOf(1f) }
    var targetOffset by remember(uriString) { mutableStateOf(Offset.Zero) }
    val smoothScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "viewer_zoom_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(uriString) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        if (targetScale > 1.2f) {
                            targetScale = 1f
                            targetOffset = Offset.Zero
                        } else {
                            targetScale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(uriString) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2 || targetScale > 1.02f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newScale = (targetScale * zoomChange).coerceIn(1f, 4.5f)
                            targetScale = newScale
                            targetOffset = if (newScale > 1.02f) targetOffset + panChange else Offset.Zero
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(uriString)
                .crossfade(true)
                .build(),
            imageLoader = imageLoader,
            contentDescription = displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = smoothScale
                    scaleY = smoothScale
                    translationX = targetOffset.x
                    translationY = targetOffset.y
                }
        )
    }
}

@Composable
private fun VideoViewerPage(
    uriString: String,
    durationMs: Long,
    isActivePage: Boolean,
    showControls: Boolean,
    onToggleControls: () -> Unit,
    onCaptureFrame: (Long) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val exoPlayer = remember(uriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
            prepare()
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(true) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var totalDurationMs by remember { mutableLongStateOf(durationMs.coerceAtLeast(1L)) }

    LaunchedEffect(isActivePage) {
        if (isActivePage) {
            exoPlayer.playWhenReady = true
            isPlaying = true
        } else {
            exoPlayer.pause()
            isPlaying = false
        }
    }

    LaunchedEffect(exoPlayer, isActivePage) {
        while (isActivePage) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration
            if (dur > 0L) totalDurationMs = dur
            isPlaying = exoPlayer.isPlaying
            delay(250L)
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleControls
            )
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

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Surface(
                    onClick = {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        isPlaying = exoPlayer.isPlaying
                    },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .size(68.dp)
                        .align(Alignment.Center)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Jeda" else "Putar",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxSize()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 86.dp)
                        .fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Slider(
                            value = currentPosMs.toFloat().coerceIn(0f, totalDurationMs.toFloat()),
                            onValueChange = { pos ->
                                currentPosMs = pos.toLong()
                                exoPlayer.seekTo(currentPosMs)
                            },
                            valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${Formatters.formatDuration(currentPosMs)} / ${Formatters.formatDuration(totalDurationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onCaptureFrame(currentPosMs) },
                                    modifier = Modifier.testTag("video_capture_frame_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoCamera,
                                        contentDescription = "Ambil Frame",
                                        tint = Color.White
                                    )
                                }
                                TextButton(onClick = {
                                    playbackSpeed = when (playbackSpeed) {
                                        1f -> 1.5f
                                        1.5f -> 2f
                                        2f -> 0.5f
                                        else -> 1f
                                    }
                                    exoPlayer.setPlaybackSpeed(playbackSpeed)
                                }) {
                                    Text("${playbackSpeed}x", color = Color.White)
                                }
                                IconButton(onClick = {
                                    isMuted = !isMuted
                                    exoPlayer.volume = if (isMuted) 0f else 1f
                                }) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                        contentDescription = "Suara",
                                        tint = Color.White
                                    )
                                }
                                IconButton(onClick = {
                                    isLooping = !isLooping
                                    exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                                }) {
                                    Icon(
                                        imageVector = Icons.Filled.Repeat,
                                        contentDescription = "Ulangi",
                                        tint = if (isLooping) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f)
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
