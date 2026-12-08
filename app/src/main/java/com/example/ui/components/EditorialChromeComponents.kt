package com.example.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FilterVintage
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.data.media.GalleryImageLoader
import com.example.data.model.MediaItemEntity
import com.example.data.prefs.GallerySettings
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CornerStyle
import com.example.ui.theme.LocalEditorialCornerDp
import com.example.ui.util.Formatters

data class EditorialNavItem(
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val SmoothTransitionSpec = tween<Float>(durationMillis = 230, easing = FastOutSlowInEasing)

@Composable
fun FloatingCapsuleBottomBar(
    items: List<EditorialNavItem>,
    selectedIndex: Int,
    visibleProvider: () -> Boolean,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visibleProvider(),
        enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it },
        exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
            slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { it },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            // Datar tanpa bayangan: shadowElevation/tonalElevation memaksa lapisan render tambahan
            // yang berat di GPU perangkat low-end. Pemisahan visual cukup lewat border tipis.
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .height(62.dp)
            ) {
                // Tanpa BoxWithConstraints (subcomposition): lebar diukur sekali via onSizeChanged,
                // pil indikator digeser murni di fase Draw lewat graphicsLayer.
                var rowWidthPx by remember { mutableIntStateOf(0) }
                val itemCount = items.size.coerceAtLeast(1)
                val targetIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
                val indicatorIndex by animateFloatAsState(
                    targetValue = targetIndex.toFloat(),
                    animationSpec = SmoothTransitionSpec,
                    label = "capsule_pill_slide"
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .onSizeChanged { rowWidthPx = it.width }
                ) {
                    // GPU-accelerated sliding soft indicator pill
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(1f / itemCount)
                            .graphicsLayer {
                                translationX = indicatorIndex * (rowWidthPx.toFloat() / itemCount)
                            }
                            .background(
                                MaterialTheme.colorScheme.primaryContainer,
                                RoundedCornerShape(24.dp)
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items.forEachIndexed { idx, navItem ->
                            val isSelected = idx == selectedIndex
                            val tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { onSelectIndex(idx) }
                                    .testTag(navItem.testTag)
                            ) {
                                Icon(
                                    imageVector = navItem.icon,
                                    contentDescription = navItem.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = navItem.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = tint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditorialCollapsingTopBar(
    title: String,
    subtitle: String,
    isCollapsed: Boolean,
    onSearchClick: () -> Unit,
    overflowMenuContent: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    extraAction: @Composable (() -> Unit)? = null,
    // Bila diisi, status collapse dibaca DI DALAM top bar (bukan di layar induk) sehingga
    // perubahan saat scroll hanya me-recompose top bar, tidak seluruh layar.
    isCollapsedProvider: (() -> Boolean)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val collapsed = isCollapsedProvider?.invoke() ?: isCollapsed

    // GPU-only scale + alpha avoid grid relayout jitter while scrolling
    val titleScale by animateFloatAsState(
        targetValue = if (collapsed) 0.70f else 1f,
        animationSpec = SmoothTransitionSpec,
        label = "topbar_title_scale"
    )
    val subtitleAlpha by animateFloatAsState(
        targetValue = if (!collapsed && subtitle.isNotBlank()) 1f else 0f,
        animationSpec = SmoothTransitionSpec,
        label = "topbar_subtitle_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 14.dp, top = 8.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        scaleX = titleScale
                        scaleY = titleScale
                        transformOrigin = TransformOrigin(0f, 0.55f)
                    }
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .graphicsLayer { alpha = subtitleAlpha }
                    )
                }
            }

            extraAction?.invoke()

            IconButton(
                onClick = onSearchClick,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("topbar_search_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Cari",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("topbar_more_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Opsi lainnya",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    overflowMenuContent { menuExpanded = false }
                }
            }
        }
    }
}

@Composable
fun LongPressBlurPreviewOverlay(
    item: MediaItemEntity?,
    onDismiss: () -> Unit,
    onShare: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onEdit: (MediaItemEntity) -> Unit,
    onShowInfo: (MediaItemEntity) -> Unit,
    onDelete: (MediaItemEntity) -> Unit
) {
    if (item == null) return

    BackHandler { onDismiss() }

    val context = LocalContext.current
    val imageLoader = remember(context) { GalleryImageLoader.get(context) }
    val cornerDp = LocalEditorialCornerDp.current

    val previewScale by animateFloatAsState(
        targetValue = 1.04f,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "longpress_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.70f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            // Enlarged Photo Card
            Surface(
                shape = RoundedCornerShape(cornerDp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(0.92f)
                    .graphicsLayer {
                        scaleX = previewScale
                        scaleY = previewScale
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(item.uriString)
                            .apply { if (item.isVideo) videoFrameMillis(700) }
                            .crossfade(true)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.56f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${Formatters.formatDateTime(item.dateTakenMs)} • ${Formatters.formatFileSize(item.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // 5-action pill bar: Bagikan · Favorit · Edit · Info · Hapus (red)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LongPressMenuButton(
                        icon = Icons.Outlined.Share,
                        label = "Bagikan",
                        tint = MaterialTheme.colorScheme.onSurface,
                        testTag = "lp_share",
                        onClick = {
                            onDismiss()
                            onShare(item)
                        }
                    )
                    LongPressMenuButton(
                        icon = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        label = "Favorit",
                        tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        testTag = "lp_favorite",
                        onClick = {
                            onDismiss()
                            onToggleFavorite(item)
                        }
                    )
                    LongPressMenuButton(
                        icon = Icons.Outlined.Edit,
                        label = "Edit",
                        tint = MaterialTheme.colorScheme.onSurface,
                        testTag = "lp_edit",
                        onClick = {
                            onDismiss()
                            onEdit(item)
                        }
                    )
                    LongPressMenuButton(
                        icon = Icons.Outlined.Info,
                        label = "Info",
                        tint = MaterialTheme.colorScheme.onSurface,
                        testTag = "lp_info",
                        onClick = {
                            onDismiss()
                            onShowInfo(item)
                        }
                    )
                    LongPressMenuButton(
                        icon = Icons.Outlined.Delete,
                        label = "Hapus",
                        tint = MaterialTheme.colorScheme.error,
                        testTag = "lp_delete",
                        onClick = {
                            onDismiss()
                            onDelete(item)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LongPressMenuButton(
    icon: ImageVector,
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
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuPanelBottomSheet(
    settings: GallerySettings,
    favoriteCount: Int,
    videoCount: Int,
    hiddenOrLockedCount: Int,
    trashCount: Int,
    duplicateCount: Int,
    blurryCount: Int,
    geotaggedCount: Int,
    onDismiss: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenHiddenOrVault: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenStudioEdit: () -> Unit,
    onOpenStudioSticker: () -> Unit,
    onOpenStudioEmoji: () -> Unit,
    onOpenStudioCollage: () -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectAccentPreset: (AccentPreset) -> Unit,
    onSelectCornerStyle: (CornerStyle) -> Unit,
    onSelectGridColumns: (Int) -> Unit,
    onOpenPhotoMap: () -> Unit,
    onOpenCleaner: () -> Unit,
    onOpenCloudSync: () -> Unit,
    onConvertLatestVideoToAudio: () -> Unit = {},
    onOpenSettings: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cornerDp = LocalEditorialCornerDp.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = cornerDp, topEnd = cornerDp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Sheet Title
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Menu",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Koleksi pilihan, studio kreatif & personalisasi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Grid Ikon Garis Tipis: Favorit, Video, Tersembunyi, Sampah
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThinLineGridTile(
                    icon = Icons.Outlined.FavoriteBorder,
                    label = "Favorit",
                    count = favoriteCount,
                    cornerDp = cornerDp,
                    testTag = "menu_sheet_favorites",
                    modifier = Modifier.weight(1f),
                    onClick = { onDismiss(); onOpenFavorites() }
                )
                ThinLineGridTile(
                    icon = Icons.Outlined.Videocam,
                    label = "Video",
                    count = videoCount,
                    cornerDp = cornerDp,
                    testTag = "menu_sheet_videos",
                    modifier = Modifier.weight(1f),
                    onClick = { onDismiss(); onOpenVideos() }
                )
                ThinLineGridTile(
                    icon = Icons.Outlined.VisibilityOff,
                    label = "Tersembunyi",
                    count = hiddenOrLockedCount,
                    cornerDp = cornerDp,
                    testTag = "menu_sheet_hidden",
                    modifier = Modifier.weight(1f),
                    onClick = { onDismiss(); onOpenHiddenOrVault() }
                )
                ThinLineGridTile(
                    icon = Icons.Outlined.Delete,
                    label = "Sampah",
                    count = trashCount,
                    cornerDp = cornerDp,
                    testTag = "menu_sheet_trash",
                    modifier = Modifier.weight(1f),
                    onClick = { onDismiss(); onOpenTrash() }
                )
            }

            // 2. Studio Kreatif: Edit, Stiker, Emoji, Kolase
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Studio Kreatif",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioCreativeItem(
                        icon = Icons.Outlined.Edit,
                        label = "Edit",
                        cornerDp = cornerDp,
                        testTag = "studio_edit_btn",
                        modifier = Modifier.weight(1f),
                        onClick = { onDismiss(); onOpenStudioEdit() }
                    )
                    StudioCreativeItem(
                        icon = Icons.Outlined.FilterVintage,
                        label = "Stiker",
                        cornerDp = cornerDp,
                        testTag = "studio_sticker_btn",
                        modifier = Modifier.weight(1f),
                        onClick = { onDismiss(); onOpenStudioSticker() }
                    )
                    StudioCreativeItem(
                        icon = Icons.Outlined.Mood,
                        label = "Emoji",
                        cornerDp = cornerDp,
                        testTag = "studio_emoji_btn",
                        modifier = Modifier.weight(1f),
                        onClick = { onDismiss(); onOpenStudioEmoji() }
                    )
                    StudioCreativeItem(
                        icon = Icons.Outlined.ViewCarousel,
                        label = "Kolase",
                        cornerDp = cornerDp,
                        testTag = "studio_collage_btn",
                        modifier = Modifier.weight(1f),
                        onClick = { onDismiss(); onOpenStudioCollage() }
                    )
                }
            }

            // Compact Smart Utilities Strip (Peta, Duplikat & Buram, Cloud Aman)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onDismiss(); onOpenPhotoMap() },
                        label = { Text("Peta Foto ($geotaggedCount)") },
                        leadingIcon = { Icon(Icons.Outlined.Map, null, Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(16.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onDismiss(); onOpenCleaner() },
                        label = { Text("Duplikat & Buram (${duplicateCount + blurryCount})") },
                        leadingIcon = { Icon(Icons.Outlined.AutoFixHigh, null, Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(16.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onDismiss(); onOpenCloudSync() },
                        label = { Text("Cloud Aman") },
                        leadingIcon = { Icon(Icons.Outlined.CloudQueue, null, Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(16.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onDismiss(); onConvertLatestVideoToAudio() },
                        label = { Text("Video → Audio") },
                        leadingIcon = { Icon(Icons.Outlined.MusicNote, null, Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(16.dp)
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onDismiss(); onOpenHiddenOrVault() },
                        label = { Text("Brankas Terkunci") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, null, Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }

            // 3. Personalisasi: tema, warna aksen, bentuk sudut, ukuran grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Personalisasi",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(cornerDp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Tema
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Tema", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.themeMode == mode,
                                        onClick = { onSelectTheme(mode) },
                                        label = { Text(mode.label) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        // Warna Aksen
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Warna Aksen", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AccentPreset.entries.forEach { preset ->
                                    val selected = settings.accentPreset == preset
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectAccentPreset(preset) }
                                            .padding(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(preset.color)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                    shape = CircleShape
                                                )
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        // Bentuk Sudut
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Bentuk Sudut", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CornerStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = settings.cornerStyle == style,
                                        onClick = { onSelectCornerStyle(style) },
                                        label = { Text(style.label) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        // Ukuran Grid
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Ukuran Grid (${settings.gridColumns} kolom)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(2, 3, 4, 5, 6)) { cols ->
                                    FilterChip(
                                        selected = settings.gridColumns == cols,
                                        onClick = { onSelectGridColumns(cols) },
                                        label = { Text("$cols") },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Pengaturan di bagian paling bawah
            Surface(
                onClick = {
                    onDismiss()
                    onOpenSettings()
                },
                shape = RoundedCornerShape(cornerDp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("menu_sheet_settings_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Pengaturan",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pengaturan", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Privasi GPS, biometrik, sampah & cadangan cloud",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ThinLineGridTile(
    icon: ImageVector,
    label: String,
    count: Int,
    cornerDp: androidx.compose.ui.unit.Dp,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(cornerDp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .heightIn(min = 68.dp)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(23.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StudioCreativeItem(
    icon: ImageVector,
    label: String,
    cornerDp: androidx.compose.ui.unit.Dp,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(cornerDp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .heightIn(min = 64.dp)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

fun Modifier.conditionalBlur(enabled: Boolean): Modifier {
    return if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.then(Modifier.graphicsLayer {
            // RenderEffect blur handled via Modifier.blur in Compose Foundation when available
        })
    } else this
}
