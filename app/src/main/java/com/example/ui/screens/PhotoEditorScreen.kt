package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurCircular
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoFilter
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.media.BackgroundReplaceMode
import com.example.data.media.CropAspectRatio
import com.example.data.media.DrawStroke
import com.example.data.media.EraserStroke
import com.example.data.media.GalleryImageLoader
import com.example.data.media.MotionBlurMode
import com.example.data.media.PhotoAutoEnhancer
import com.example.data.media.PhotoEditParams
import com.example.data.media.PhotoEditorEngine
import com.example.data.media.PhotoFilterPreset
import com.example.data.media.StickerOverlayItem
import com.example.data.media.SubjectMaskExtractor
import com.example.data.media.SubjectMaskResult
import com.example.data.media.TextOverlayItem
import com.example.data.media.TextOverlayStyle
import com.example.data.model.MediaItemEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val EDITOR_COLORS = listOf(
    Color.White,
    Color(0xFF0A0C12),
    Color(0xFF0381FE),
    Color(0xFFFF4D67),
    Color(0xFFFFD166),
    Color(0xFF06D6A0),
    Color(0xFFB388FF)
)

private val BUILTIN_EMOJIS = listOf(
    "😍", "🔥", "✨", "❤️", "🎉", "😎", "🌟", "📸", "🏆", "🎵", "🌴", "🐾"
)

@Composable
fun PhotoEditorScreen(
    item: MediaItemEntity,
    isSaving: Boolean,
    initialTab: Int = 0,
    initialAutoEnhance: Boolean = false,
    copiedEditPreset: PhotoEditParams? = null,
    onCopyEdits: (PhotoEditParams) -> Unit = {},
    onCancel: () -> Unit,
    onSaveCopy: (PhotoEditParams) -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { GalleryImageLoader.get(context) }
    val editorScope = rememberCoroutineScope()

    var params by remember { mutableStateOf(PhotoEditParams()) }
    // 0: Filter, 1: Adjust, 2: Crop & Straighten, 3: Coret & Mosaik, 4: Teks & Stiker, 5: Motion, 6: Latar
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 7)) }
    var showBeforeOriginal by remember { mutableStateOf(false) }
    var eraserRadiusNorm by remember { mutableFloatStateOf(0.035f) }
    val activeEraserPoints = remember { mutableStateListOf<Pair<Float, Float>>() }

    var previewBaseBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var subjectMask by remember { mutableStateOf<SubjectMaskResult?>(null) }
    var customBgBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderedPreviewImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var isExtractingMask by remember { mutableStateOf(false) }
    var isRenderingEffects by remember { mutableStateOf(false) }
    var isAutoAnalyzing by remember { mutableStateOf(false) }

    // Brush state
    var brushIsMosaic by remember { mutableStateOf(false) }
    var brushColor by remember { mutableStateOf(Color(0xFF0381FE)) }
    var brushWidthNorm by remember { mutableFloatStateOf(0.02f) }
    val activeStrokePoints = remember { mutableStateListOf<Pair<Float, Float>>() }

    // Text dialog & selected overlay state
    var showAddTextDialog by remember { mutableStateOf(false) }
    var newTextDraft by remember { mutableStateOf("") }
    var newTextColor by remember { mutableStateOf(Color.White) }
    var newTextStyle by remember { mutableStateOf(TextOverlayStyle.CLASSIC) }
    var newTextScale by remember { mutableFloatStateOf(1f) }
    var selectedOverlayId by remember { mutableStateOf<String?>(null) }

    val colorMatrix = remember(params) {
        ColorMatrix(PhotoEditorEngine.buildCombinedColorMatrix(params).array)
    }

    val runSmartAutoEnhance: () -> Unit = {
        if (!isAutoAnalyzing) {
            editorScope.launch {
                isAutoAnalyzing = true
                val existing = previewBaseBitmap
                val analysisBmp = existing ?: PhotoEditorEngine.loadPreviewSourceBitmap(
                    context = context,
                    sourceUri = Uri.parse(item.uriString),
                    rotationDegrees = params.rotationDegrees,
                    straightenDegrees = params.straightenDegrees,
                    flipHorizontal = params.flipHorizontal,
                    cropRatio = params.cropRatio,
                    maxDim = 540
                )
                if (analysisBmp != null) {
                    val plan = PhotoAutoEnhancer.computeAutoEnhance(analysisBmp)
                    params = params.copy(
                        brightness = plan.brightness,
                        contrast = plan.contrast,
                        saturation = plan.saturation,
                        highlights = plan.highlights,
                        sharpness = plan.sharpness,
                        denoiseStrength = plan.denoiseStrength,
                        highlightProtection = plan.highlightProtection,
                        autoEnhanceApplied = true,
                        autoEnhanceSummary = plan.summary
                    )
                }
                isAutoAnalyzing = false
            }
        }
    }

    val bgPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            params = params.copy(
                backgroundMode = BackgroundReplaceMode.CUSTOM_PHOTO,
                customBackgroundUri = uri.toString()
            )
        }
    }

    val customStickerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val newSticker = StickerOverlayItem(
                customImageUri = uri.toString(),
                xNorm = 0.5f,
                yNorm = 0.5f,
                scale = 1f
            )
            params = params.copy(stickerOverlays = params.stickerOverlays + newSticker)
            selectedOverlayId = newSticker.id
        }
    }

    LaunchedEffect(initialAutoEnhance, item.id) {
        if (initialAutoEnhance && !params.autoEnhanceApplied) {
            runSmartAutoEnhance()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            renderedPreviewImage = null
            previewBaseBitmap = null
            customBgBitmap = null
        }
    }

    LaunchedEffect(
        item.uriString,
        params.hasPixelPipelineEffects,
        params.rotationDegrees,
        params.straightenDegrees,
        params.flipHorizontal,
        params.cropRatio
    ) {
        if (!params.hasPixelPipelineEffects) {
            previewBaseBitmap = null
            subjectMask = null
            renderedPreviewImage = null
            return@LaunchedEffect
        }
        val base = PhotoEditorEngine.loadPreviewSourceBitmap(
            context = context,
            sourceUri = Uri.parse(item.uriString),
            rotationDegrees = params.rotationDegrees,
            straightenDegrees = params.straightenDegrees,
            flipHorizontal = params.flipHorizontal,
            cropRatio = params.cropRatio
        )
        previewBaseBitmap = base
        subjectMask = null
    }

    LaunchedEffect(previewBaseBitmap, params.requiresMask) {
        val base = previewBaseBitmap
        if (base == null || base.isRecycled || !params.requiresMask || subjectMask != null) return@LaunchedEffect

        isExtractingMask = true
        subjectMask = SubjectMaskExtractor.extractMask(base, context)
        isExtractingMask = false
    }

    LaunchedEffect(params.customBackgroundUri) {
        customBgBitmap = PhotoEditorEngine.loadCustomBackgroundBitmap(
            context = context,
            uriString = params.customBackgroundUri
        )
    }

    LaunchedEffect(
        previewBaseBitmap,
        subjectMask,
        customBgBitmap,
        params.brightness,
        params.contrast,
        params.saturation,
        params.warmth,
        params.highlights,
        params.sharpness,
        params.denoiseStrength,
        params.highlightProtection,
        params.filterPreset,
        params.motionBlurMode,
        params.motionBlurIntensity,
        params.motionBlurAngle,
        params.backgroundMode,
        params.subjectThreshold,
        params.edgeFeather,
        params.eraserStrokes
    ) {
        val base = previewBaseBitmap
        if (base == null || !params.hasPixelPipelineEffects) {
            renderedPreviewImage = null
            return@LaunchedEffect
        }
        if (params.requiresMask && subjectMask == null) return@LaunchedEffect

        isRenderingEffects = true
        delay(45L)
        val rendered = PhotoEditorEngine.renderEffectPreview(
            baseBitmap = base,
            params = params,
            maskResult = subjectMask,
            customBackgroundBitmap = customBgBitmap
        )
        if (rendered != null && !rendered.isRecycled) {
            renderedPreviewImage = rendered.asImageBitmap()
        }
        isRenderingEffects = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C0D12))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Editor Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = onCancel,
                enabled = !isSaving,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text("Batal", color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = runSmartAutoEnhance,
                    enabled = !isSaving && !isAutoAnalyzing,
                    shape = RoundedCornerShape(18.dp),
                    color = if (params.autoEnhanceApplied) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("editor_auto_enhance_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        if (isAutoAnalyzing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoFixHigh,
                                contentDescription = "Otomatis Cerdas",
                                tint = if (params.autoEnhanceApplied) MaterialTheme.colorScheme.onPrimary else Color(0xFFC8A97E),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Auto",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (params.autoEnhanceApplied) MaterialTheme.colorScheme.onPrimary else Color.White
                        )
                    }
                }
                IconButton(
                    onClick = {
                        params = PhotoEditParams()
                        selectedOverlayId = null
                    },
                    enabled = !isSaving,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Reset", tint = Color.White)
                }
            }
            Button(
                onClick = { onSaveCopy(params) },
                enabled = !isSaving,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("editor_save_btn")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Salinan")
                }
            }
        }

        // Samsung-style Quick Action Strip: Hold Compare + Copy/Paste Edits
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (showBeforeOriginal) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.10f),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                showBeforeOriginal = true
                                tryAwaitRelease()
                                showBeforeOriginal = false
                            }
                        )
                    }
                    .testTag("editor_compare_hold_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Compare, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (showBeforeOriginal) "Asli" else "Tahan Bandingkan",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            Surface(
                onClick = { onCopyEdits(params) },
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.10f),
                modifier = Modifier.heightIn(min = 36.dp).testTag("editor_copy_edits_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Salin Edit", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }

            if (copiedEditPreset != null) {
                Surface(
                    onClick = { params = params.applyTransferablePreset(copiedEditPreset) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier.heightIn(min = 36.dp).testTag("editor_paste_edits_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tempel Edit", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }

        // Live Interactive Preview Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            val cropRatio = params.cropRatio.ratio
            val currentBrushColor by rememberUpdatedState(brushColor)
            val currentBrushMosaic by rememberUpdatedState(brushIsMosaic)
            val currentBrushWidth by rememberUpdatedState(brushWidthNorm)
            BoxWithConstraints(
                modifier = Modifier
                    .then(if (cropRatio != null) Modifier.aspectRatio(cropRatio) else Modifier.fillMaxSize())
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (selectedTab == 3 || selectedTab == 7) {
                            Modifier.pointerInput(selectedTab, eraserRadiusNorm) {
                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        selectedOverlayId = null
                                        val nx = (startOffset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val ny = (startOffset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        if (selectedTab == 7) {
                                            activeEraserPoints.clear()
                                            activeEraserPoints.add(nx to ny)
                                        } else {
                                            activeStrokePoints.clear()
                                            activeStrokePoints.add(nx to ny)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        if (selectedTab == 7) {
                                            activeEraserPoints.add(nx to ny)
                                        } else {
                                            activeStrokePoints.add(nx to ny)
                                        }
                                    },
                                    onDragEnd = {
                                        if (selectedTab == 7 && activeEraserPoints.isNotEmpty()) {
                                            val committed = EraserStroke(
                                                points = activeEraserPoints.toList(),
                                                radiusNorm = eraserRadiusNorm
                                            )
                                            params = params.copy(eraserStrokes = params.eraserStrokes + committed)
                                            activeEraserPoints.clear()
                                        } else if (activeStrokePoints.isNotEmpty()) {
                                            val committed = DrawStroke(
                                                points = activeStrokePoints.toList(),
                                                colorArgb = currentBrushColor.toArgb(),
                                                strokeWidthNorm = currentBrushWidth,
                                                isMosaic = currentBrushMosaic
                                            )
                                            params = params.copy(drawStrokes = params.drawStrokes + committed)
                                            activeStrokePoints.clear()
                                        }
                                    },
                                    onDragCancel = {
                                        activeStrokePoints.clear()
                                        activeEraserPoints.clear()
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val effectBitmap = renderedPreviewImage

                if (showBeforeOriginal) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(item.uriString)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = "Foto Asli",
                        contentScale = if (cropRatio != null) ContentScale.Crop else ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (params.hasPixelPipelineEffects && effectBitmap != null) {
                    Image(
                        bitmap = effectBitmap,
                        contentDescription = "Pratinjau Efek Edit",
                        contentScale = if (cropRatio != null) ContentScale.Crop else ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val straightenZoom = remember(params.straightenDegrees) {
                        val deg = abs(params.straightenDegrees)
                        if (deg < 0.2f) 1f else {
                            val rad = deg * (PI / 180.0)
                            (cos(rad) + sin(rad) * 1.4f).toFloat()
                        }
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(item.uriString)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = "Pratinjau Edit",
                        contentScale = if (cropRatio != null) ContentScale.Crop else ContentScale.Fit,
                        colorFilter = ColorFilter.colorMatrix(colorMatrix),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = params.rotationDegrees.toFloat() + params.straightenDegrees
                                scaleX = (if (params.flipHorizontal) -1f else 1f) * straightenZoom
                                scaleY = straightenZoom
                            }
                    )
                }

                // Vignette + Draw & Mosaic Overlay Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (activeEraserPoints.isNotEmpty()) {
                        val rPx = (eraserRadiusNorm * minOf(size.width, size.height)).coerceAtLeast(8f)
                        activeEraserPoints.forEach { (nx, ny) ->
                            drawCircle(
                                color = Color(0x88FF4D67),
                                radius = rPx,
                                center = Offset(nx * size.width, ny * size.height)
                            )
                        }
                    }
                    if (params.vignette > 0.02f) {
                        val radius = kotlin.math.hypot(size.width * 0.5f, size.height * 0.5f).coerceAtLeast(1f)
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to Color.Transparent,
                                0.45f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = (params.vignette * 0.85f).coerceIn(0f, 0.9f)),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = radius
                            )
                        )
                    }

                    val minDim = minOf(size.width, size.height)
                    val renderStroke: (List<Pair<Float, Float>>, Color, Float, Boolean) -> Unit =
                        { pts, color, widthNorm, mosaic ->
                            if (pts.isNotEmpty()) {
                                val strokePx = (widthNorm * minDim).coerceAtLeast(4f)
                                if (mosaic) {
                                    // Visual mosaic grid preview tiles along brush path
                                    pts.forEachIndexed { idx, (nx, ny) ->
                                        if (idx % 2 == 0 || pts.size < 4) {
                                            val cx = nx * size.width
                                            val cy = ny * size.height
                                            drawCircle(
                                                color = Color.White.copy(alpha = 0.28f),
                                                radius = strokePx * 0.8f,
                                                center = Offset(cx, cy)
                                            )
                                            drawCircle(
                                                color = Color(0xFF90A4AE).copy(alpha = 0.45f),
                                                radius = strokePx * 0.45f,
                                                center = Offset(cx - strokePx * 0.25f, cy - strokePx * 0.25f)
                                            )
                                        }
                                    }
                                } else {
                                    val path = Path().apply {
                                        pts.forEachIndexed { i, (nx, ny) ->
                                            val x = nx * size.width
                                            val y = ny * size.height
                                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = color,
                                        style = Stroke(
                                            width = strokePx,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }

                    params.drawStrokes.forEach { stroke ->
                        renderStroke(stroke.points, Color(stroke.colorArgb), stroke.strokeWidthNorm, stroke.isMosaic)
                    }
                    if (activeStrokePoints.isNotEmpty()) {
                        renderStroke(activeStrokePoints, brushColor, brushWidthNorm, brushIsMosaic)
                    }
                }

                // Draggable Sticker Overlays (Emoji & Manual Custom Image Stickers)
                val latestCanvasW by rememberUpdatedState(canvasW)
                val latestCanvasH by rememberUpdatedState(canvasH)
                params.stickerOverlays.forEach { sticker ->
                    key(sticker.id) {
                        val currentSticker by rememberUpdatedState(sticker)
                        var stickerBoxSize by remember { mutableStateOf(IntSize.Zero) }
                        val isSelected = selectedOverlayId == sticker.id
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .onSizeChanged { stickerBoxSize = it }
                                .offset {
                                    IntOffset(
                                        x = (sticker.xNorm * canvasW - stickerBoxSize.width / 2f).roundToInt(),
                                        y = (sticker.yNorm * canvasH - stickerBoxSize.height / 2f).roundToInt()
                                    )
                                }
                                .then(
                                    if (isSelected) {
                                        Modifier.border(1.5.dp, Color(0xFFC8A97E), RoundedCornerShape(12.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .pointerInput(sticker.id) {
                                    detectTapGestures {
                                        selectedOverlayId = sticker.id
                                    }
                                }
                                .pointerInput(sticker.id) {
                                    detectDragGestures(
                                        onDragStart = { selectedOverlayId = sticker.id },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val cur = currentSticker
                                            val nextX = (cur.xNorm + dragAmount.x / latestCanvasW).coerceIn(0.05f, 0.95f)
                                            val nextY = (cur.yNorm + dragAmount.y / latestCanvasH).coerceIn(0.05f, 0.95f)
                                            params = params.copy(
                                                stickerOverlays = params.stickerOverlays.map {
                                                    if (it.id == cur.id) it.copy(xNorm = nextX, yNorm = nextY) else it
                                                }
                                            )
                                        }
                                    )
                                }
                                .padding(10.dp)
                        ) {
                            if (!sticker.customImageUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = sticker.customImageUri,
                                    imageLoader = imageLoader,
                                    contentDescription = "Stiker Kustom",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size((72.dp * sticker.scale))
                                )
                            } else if (!sticker.emoji.isNullOrBlank()) {
                                Text(
                                    text = sticker.emoji,
                                    fontSize = (46 * sticker.scale).sp
                                )
                            }
                            Box(
                                contentAlignment = Alignment.TopEnd,
                                modifier = Modifier
                                    .size(48.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = 12.dp, y = (-12).dp)
                                    .clickable {
                                        params = params.copy(
                                            stickerOverlays = params.stickerOverlays.filterNot { it.id == sticker.id }
                                        )
                                        if (selectedOverlayId == sticker.id) selectedOverlayId = null
                                    }
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.78f),
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(22.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Hapus stiker",
                                        tint = Color.White,
                                        modifier = Modifier.padding(4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Draggable Text Overlays (fixed drag tracking + dynamic centering + 7 styles)
                params.textOverlays.forEach { txt ->
                    key(txt.id) {
                        val currentTxt by rememberUpdatedState(txt)
                        var textBoxSize by remember { mutableStateOf(IntSize.Zero) }
                        val isSelected = selectedOverlayId == txt.id
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .onSizeChanged { textBoxSize = it }
                                .offset {
                                    IntOffset(
                                        x = (txt.xNorm * canvasW - textBoxSize.width / 2f).roundToInt(),
                                        y = (txt.yNorm * canvasH - textBoxSize.height / 2f).roundToInt()
                                    )
                                }
                                .then(
                                    if (isSelected) {
                                        Modifier.border(1.5.dp, Color(0xFFC8A97E), RoundedCornerShape(14.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .pointerInput(txt.id) {
                                    detectTapGestures {
                                        selectedOverlayId = txt.id
                                    }
                                }
                                .pointerInput(txt.id) {
                                    detectDragGestures(
                                        onDragStart = { selectedOverlayId = txt.id },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val cur = currentTxt
                                            val nextX = (cur.xNorm + dragAmount.x / latestCanvasW).coerceIn(0.05f, 0.95f)
                                            val nextY = (cur.yNorm + dragAmount.y / latestCanvasH).coerceIn(0.05f, 0.95f)
                                            params = params.copy(
                                                textOverlays = params.textOverlays.map {
                                                    if (it.id == cur.id) it.copy(xNorm = nextX, yNorm = nextY) else it
                                                }
                                            )
                                        }
                                    )
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(4.dp)
                            ) {
                                StyledTextOverlayContent(
                                    text = txt.text,
                                    colorArgb = txt.colorArgb,
                                    scale = txt.scale,
                                    style = txt.style
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable {
                                            params = params.copy(
                                                textOverlays = params.textOverlays.filterNot { it.id == txt.id }
                                            )
                                            if (selectedOverlayId == txt.id) selectedOverlayId = null
                                        }
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.72f),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Hapus teks",
                                            tint = Color.White,
                                            modifier = Modifier.padding(4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isExtractingMask || isRenderingEffects) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isExtractingMask) "Mendeteksi subjek AI..." else "Menerapkan efek...",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                } else if (params.requiresMask && subjectMask != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                    ) {
                        Text(
                            text = "Masker: ${subjectMask!!.sourceLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Bottom Controls Surface
        Surface(
            color = Color(0xFF171820),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    edgePadding = 8.dp
                ) {
                    EditorTabItem(0, selectedTab, "Filter", Icons.Filled.PhotoFilter, "editor_tab_filter") { selectedTab = 0 }
                    EditorTabItem(1, selectedTab, "Sesuaikan", Icons.Filled.Tune, "editor_tab_adjust") { selectedTab = 1 }
                    EditorTabItem(2, selectedTab, "Potong", Icons.Filled.AspectRatio, "editor_tab_crop") { selectedTab = 2 }
                    EditorTabItem(3, selectedTab, "Coret", Icons.Filled.Brush, "editor_tab_draw") { selectedTab = 3 }
                    EditorTabItem(4, selectedTab, "Stiker", Icons.Filled.EmojiEmotions, "editor_tab_sticker") { selectedTab = 4 }
                    EditorTabItem(5, selectedTab, "Motion", Icons.Filled.BlurOn, "editor_tab_motion") { selectedTab = 5 }
                    EditorTabItem(6, selectedTab, "Latar", Icons.Filled.Wallpaper, "editor_tab_background") { selectedTab = 6 }
                    EditorTabItem(7, selectedTab, "Hapus Objek", Icons.Filled.CleaningServices, "editor_tab_eraser") { selectedTab = 7 }
                }

                Spacer(modifier = Modifier.height(8.dp))

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(150, easing = FastOutSlowInEasing))
                    },
                    label = "editor_tab_transition"
                ) { tabIndex ->
                    when (tabIndex) {
                    0 -> {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            items(PhotoFilterPreset.entries) { preset ->
                                FilterChip(
                                    selected = params.filterPreset == preset,
                                    onClick = {
                                        val nextSharpen = if (preset == PhotoFilterPreset.HDR_CLEAR && params.sharpness < 0.25f) {
                                            0.28f
                                        } else {
                                            params.sharpness
                                        }
                                        params = params.copy(filterPreset = preset, sharpness = nextSharpen)
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(preset.swatchHex))
                                                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    ),
                                    label = { Text(preset.label) }
                                )
                            }
                        }
                    }
                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(225.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = runSmartAutoEnhance,
                                enabled = !isAutoAnalyzing,
                                shape = RoundedCornerShape(16.dp),
                                color = if (params.autoEnhanceApplied) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                } else {
                                    Color.White.copy(alpha = 0.08f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.AutoFixHigh,
                                        contentDescription = "Auto Cerdas",
                                        tint = Color(0xFFC8A97E),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (params.autoEnhanceApplied) "Edit Otomatis Diterapkan" else "Edit Otomatis Cerdas",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                        Text(
                                            text = params.autoEnhanceSummary
                                                ?: "Analisis cahaya & ketajaman: atasi buram/gelap tanpa overexposure atau bintik.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                            }
                            EditorSlider("Pertajam ${(params.sharpness * 100).roundToInt()}%", params.sharpness, 0f..1f) {
                                params = params.copy(sharpness = it)
                            }
                            EditorSlider("Anti-Bintik", params.denoiseStrength, 0f..1f) {
                                params = params.copy(denoiseStrength = it)
                            }
                            EditorSlider("Kecerahan", params.brightness, -0.45f..0.45f) {
                                params = params.copy(brightness = it)
                            }
                            EditorSlider("Lindung Sorotan", params.highlightProtection, 0f..1f) {
                                params = params.copy(highlightProtection = it)
                            }
                            EditorSlider("Kontras", params.contrast, 0.6f..1.6f) {
                                params = params.copy(contrast = it)
                            }
                            EditorSlider("Saturasi", params.saturation, 0f..1.8f) {
                                params = params.copy(saturation = it)
                            }
                            EditorSlider("Kehangatan", params.warmth, -0.35f..0.35f) {
                                params = params.copy(warmth = it)
                            }
                            EditorSlider("Sorotan", params.highlights, -0.35f..0.35f) {
                                params = params.copy(highlights = it)
                            }
                            EditorSlider("Vignette", params.vignette, 0f..0.75f) {
                                params = params.copy(vignette = it)
                            }
                        }
                    }
                    2 -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilterChip(
                                    selected = false,
                                    onClick = { params = params.copy(rotationDegrees = (params.rotationDegrees + 90) % 360) },
                                    label = { Text("Putar 90°") },
                                    leadingIcon = { Icon(Icons.Filled.RotateRight, null, Modifier.size(18.dp)) }
                                )
                                FilterChip(
                                    selected = params.flipHorizontal,
                                    onClick = { params = params.copy(flipHorizontal = !params.flipHorizontal) },
                                    label = { Text("Balik H") },
                                    leadingIcon = { Icon(Icons.Filled.Flip, null, Modifier.size(18.dp)) }
                                )
                            }
                            EditorSlider(
                                label = "Lurus ${params.straightenDegrees.roundToInt()}°",
                                value = params.straightenDegrees,
                                range = -45f..45f
                            ) {
                                params = params.copy(straightenDegrees = it)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CropAspectRatio.entries.forEach { ratio ->
                                    FilterChip(
                                        selected = params.cropRatio == ratio,
                                        onClick = { params = params.copy(cropRatio = ratio) },
                                        label = { Text(ratio.label) }
                                    )
                                }
                            }
                        }
                    }
                    3 -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !brushIsMosaic,
                                    onClick = { brushIsMosaic = false },
                                    label = { Text("Kuas Coretan") },
                                    leadingIcon = { Icon(Icons.Filled.Brush, null, Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = brushIsMosaic,
                                    onClick = { brushIsMosaic = true },
                                    label = { Text("Blur / Mosaik") },
                                    leadingIcon = { Icon(Icons.Filled.BlurCircular, null, Modifier.size(16.dp)) }
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        if (params.drawStrokes.isNotEmpty()) {
                                            params = params.copy(drawStrokes = params.drawStrokes.dropLast(1))
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Urungkan", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { params = params.copy(drawStrokes = emptyList()) }
                                ) {
                                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Bersihkan", tint = Color.White)
                                }
                            }
                            if (!brushIsMosaic) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    items(EDITOR_COLORS) { col ->
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { brushColor = col }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(col)
                                                    .border(
                                                        width = if (brushColor == col) 2.5.dp else 1.dp,
                                                        color = if (brushColor == col) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.4f),
                                                        shape = CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            EditorSlider("Ukuran Kuas", brushWidthNorm, 0.008f..0.055f) {
                                brushWidthNorm = it
                            }
                        }
                    }
                    4 -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        newTextDraft = ""
                                        showAddTextDialog = true
                                    },
                                    label = { Text("+ Teks") },
                                    leadingIcon = { Icon(Icons.Filled.TextFields, null, Modifier.size(16.dp)) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        customStickerPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    label = { Text("+ Stiker Manual") },
                                    leadingIcon = { Icon(Icons.Filled.AddPhotoAlternate, null, Modifier.size(16.dp)) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("add_manual_sticker_btn")
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(BUILTIN_EMOJIS) { emoji ->
                                    Surface(
                                        onClick = {
                                            val next = StickerOverlayItem(emoji = emoji)
                                            params = params.copy(stickerOverlays = params.stickerOverlays + next)
                                            selectedOverlayId = next.id
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.09f),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text(text = emoji, fontSize = 24.sp)
                                        }
                                    }
                                }
                            }
                            val selectedSticker = params.stickerOverlays.firstOrNull { it.id == selectedOverlayId }
                            val selectedText = params.textOverlays.firstOrNull { it.id == selectedOverlayId }
                            if (selectedSticker != null) {
                                EditorSlider("Ukuran Stiker", selectedSticker.scale, 0.55f..2.2f) { newScale ->
                                    params = params.copy(
                                        stickerOverlays = params.stickerOverlays.map {
                                            if (it.id == selectedSticker.id) it.copy(scale = newScale) else it
                                        }
                                    )
                                }
                            } else if (selectedText != null) {
                                EditorSlider("Ukuran Teks", selectedText.scale, 0.65f..2.2f) { newScale ->
                                    params = params.copy(
                                        textOverlays = params.textOverlays.map {
                                            if (it.id == selectedText.id) it.copy(scale = newScale) else it
                                        }
                                    )
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(TextOverlayStyle.entries) { styleOpt ->
                                        FilterChip(
                                            selected = selectedText.style == styleOpt,
                                            onClick = {
                                                params = params.copy(
                                                    textOverlays = params.textOverlays.map {
                                                        if (it.id == selectedText.id) it.copy(style = styleOpt) else it
                                                    }
                                                )
                                            },
                                            label = { Text(styleOpt.label) }
                                        )
                                    }
                                }
                            } else if (params.stickerOverlays.isNotEmpty() || params.textOverlays.isNotEmpty()) {
                                Text(
                                    text = "Ketuk & geser stiker atau teks di foto untuk memindahkan atau mengatur ukuran.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                    5 -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(MotionBlurMode.entries) { mode ->
                                    FilterChip(
                                        selected = params.motionBlurMode == mode,
                                        onClick = { params = params.copy(motionBlurMode = mode) },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.testTag("motion_mode_${mode.name.lowercase()}")
                                    )
                                }
                            }
                            if (params.motionBlurMode != MotionBlurMode.NONE) {
                                EditorSlider("Intensitas", params.motionBlurIntensity, 0.05f..1f) {
                                    params = params.copy(motionBlurIntensity = it)
                                }
                                if (params.motionBlurMode == MotionBlurMode.LINEAR ||
                                    params.motionBlurMode == MotionBlurMode.SUBJECT_BG
                                ) {
                                    EditorSlider("Sudut ${params.motionBlurAngle.toInt()}°", params.motionBlurAngle, 0f..360f) {
                                        params = params.copy(motionBlurAngle = it)
                                    }
                                }
                            }
                        }
                    }
                    6 -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(BackgroundReplaceMode.entries) { bgMode ->
                                    FilterChip(
                                        selected = params.backgroundMode == bgMode,
                                        onClick = {
                                            if (bgMode == BackgroundReplaceMode.CUSTOM_PHOTO) {
                                                bgPhotoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            } else {
                                                params = params.copy(backgroundMode = bgMode)
                                            }
                                        },
                                        leadingIcon = {
                                            when {
                                                bgMode.previewHex != null -> {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(bgMode.previewHex))
                                                            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                                                    )
                                                }
                                                bgMode == BackgroundReplaceMode.CUSTOM_PHOTO -> {
                                                    Icon(Icons.Filled.Image, null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        },
                                        label = { Text(bgMode.label) },
                                        modifier = Modifier.testTag("bg_mode_${bgMode.name.lowercase()}")
                                    )
                                }
                            }
                            if (params.backgroundMode != BackgroundReplaceMode.ORIGINAL) {
                                EditorSlider("Batas Subjek", params.subjectThreshold, 0.2f..0.85f) {
                                    params = params.copy(subjectThreshold = it)
                                }
                                EditorSlider("Halus Tepian", params.edgeFeather, 0.05f..0.45f) {
                                    params = params.copy(edgeFeather = it)
                                }
                            }
                        }
                    }
                    7 -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Usap area objek atau noda yang ingin dihapus dari foto.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            EditorSlider("Ukuran Kuas Penghapus", eraserRadiusNorm, 0.015f..0.08f) {
                                eraserRadiusNorm = it
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilterChip(
                                    selected = false,
                                    enabled = params.eraserStrokes.isNotEmpty(),
                                    onClick = {
                                        if (params.eraserStrokes.isNotEmpty()) {
                                            params = params.copy(eraserStrokes = params.eraserStrokes.dropLast(1))
                                        }
                                    },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Undo, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Urungkan (${params.eraserStrokes.size})") }
                                )
                                FilterChip(
                                    selected = false,
                                    enabled = params.eraserStrokes.isNotEmpty(),
                                    onClick = { params = params.copy(eraserStrokes = emptyList()) },
                                    leadingIcon = { Icon(Icons.Filled.DeleteSweep, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Bersihkan") }
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }

    if (showAddTextDialog) {
        AlertDialog(
            onDismissRequest = { showAddTextDialog = false },
            title = { Text("Tambah Teks ke Foto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF15171E))
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                    ) {
                        StyledTextOverlayContent(
                            text = newTextDraft.ifBlank { "Pratinjau Gaya Teks" },
                            colorArgb = newTextColor.toArgb(),
                            scale = newTextScale.coerceIn(0.7f, 1.35f),
                            style = newTextStyle
                        )
                    }
                    OutlinedTextField(
                        value = newTextDraft,
                        onValueChange = { newTextDraft = it },
                        label = { Text("Tulis teks...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Gaya Teks", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TextOverlayStyle.entries) { styleOpt ->
                            FilterChip(
                                selected = newTextStyle == styleOpt,
                                onClick = { newTextStyle = styleOpt },
                                label = { Text(styleOpt.label) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ukuran", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                        Slider(
                            value = newTextScale,
                            onValueChange = { newTextScale = it },
                            valueRange = 0.7f..1.8f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(EDITOR_COLORS) { col ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { newTextColor = col }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            width = if (newTextColor == col) 2.5.dp else 1.dp,
                                            color = if (newTextColor == col) MaterialTheme.colorScheme.primary else Color.Gray,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newTextDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            val item = TextOverlayItem(
                                text = trimmed,
                                colorArgb = newTextColor.toArgb(),
                                scale = newTextScale,
                                style = newTextStyle
                            )
                            params = params.copy(textOverlays = params.textOverlays + item)
                            selectedOverlayId = item.id
                        }
                        showAddTextDialog = false
                    }
                ) { Text("Tambahkan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTextDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun StyledTextOverlayContent(
    text: String,
    colorArgb: Int,
    scale: Float,
    style: TextOverlayStyle
) {
    val baseColor = Color(colorArgb)
    val fontSize = (22 * scale).sp
    when (style) {
        TextOverlayStyle.CLASSIC -> {
            Text(
                text = text,
                color = baseColor,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                style = TextStyle(
                    shadow = Shadow(color = Color.Black.copy(alpha = 0.65f), offset = Offset(1f, 2f), blurRadius = 6f)
                ),
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        TextOverlayStyle.EDITORIAL_SERIF -> {
            Text(
                text = text,
                color = baseColor,
                fontSize = fontSize,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(
                    shadow = Shadow(color = Color.Black.copy(alpha = 0.72f), offset = Offset(1f, 2f), blurRadius = 8f)
                ),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        TextOverlayStyle.TYPEWRITER -> {
            Text(
                text = text,
                color = baseColor,
                fontSize = (19 * scale).sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .background(Color(0xD6121212), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
        TextOverlayStyle.PILL_DARK -> {
            Surface(
                shape = CircleShape,
                color = Color(0xDF121212),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Text(
                    text = text,
                    color = baseColor,
                    fontSize = (20 * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
        TextOverlayStyle.PILL_GOLD -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFC8A97E)
            ) {
                Text(
                    text = text,
                    color = Color(0xFF121212),
                    fontSize = (20 * scale).sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
        TextOverlayStyle.OUTLINE -> {
            Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                val outlineColor = Color.Black.copy(alpha = 0.92f)
                listOf(
                    Offset(-1.5f, 0f),
                    Offset(1.5f, 0f),
                    Offset(0f, -1.5f),
                    Offset(0f, 1.5f)
                ).forEach { off ->
                    Text(
                        text = text,
                        color = outlineColor,
                        fontSize = fontSize,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.offset { IntOffset(off.x.roundToInt(), off.y.roundToInt()) }
                    )
                }
                Text(
                    text = text,
                    color = baseColor,
                    fontSize = fontSize,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        TextOverlayStyle.NEON_GLOW -> {
            Text(
                text = text,
                color = Color.White,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                style = TextStyle(
                    shadow = Shadow(
                        color = if (baseColor == Color.White) Color(0xFFC8A97E) else baseColor,
                        offset = Offset.Zero,
                        blurRadius = 20f
                    )
                ),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun EditorTabItem(
    index: Int,
    selectedIndex: Int,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Tab(
        selected = selectedIndex == index,
        onClick = onClick,
        text = { Text(label) },
        icon = { Icon(icon, null, modifier = Modifier.size(18.dp)) },
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(tag)
    )
}

@Composable
private fun EditorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.width(92.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
    }
}
