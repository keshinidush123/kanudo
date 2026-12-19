package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.app.WallpaperManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.ClockFaceConfig
import com.example.data.ClockFaceId
import com.example.data.ClockFontStyle
import com.example.data.ClockPalette
import com.example.data.ClockShape
import com.example.data.DepthBackdrop
import com.example.data.DigitDepthLayer
import com.example.data.FaceCategory
import com.example.data.NumeralScript
import com.example.ui.LocalChronoStrings
import com.example.wallpaper.ChronoWallpaperService
import com.example.widget.ChronoFaceRenderer
import com.example.widget.ChronoWidgetProvider
import kotlin.math.roundToInt

@Composable
fun ClockStudioScreen(
    savedConfig: ClockFaceConfig,
    is24Hour: Boolean,
    language: AppLanguage,
    nowMillis: Long,
    onApplyConfig: (ClockFaceConfig) -> Unit,
    onShowMessage: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val strings = LocalChronoStrings.current
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    // Local live draft updated instantly during slider drags
    var draft by remember(savedConfig) { mutableStateOf(savedConfig) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Face, 1=Shape, 2=Depth, 3=Adjust
    var dragMovesDigits by remember { mutableStateOf(false) }

    // Interactive 3D parallax drag offsets with smooth spring rebound
    var targetParallaxX by remember { mutableFloatStateOf(0f) }
    var targetParallaxY by remember { mutableFloatStateOf(0f) }
    val parallaxX by animateFloatAsState(
        targetValue = targetParallaxX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "px"
    )
    val parallaxY by animateFloatAsState(
        targetValue = targetParallaxY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "py"
    )
    val latestDraft by rememberUpdatedState(draft)
    val latestDragMovesDigits by rememberUpdatedState(dragMovesDigits)

    // Keep draft synced when user first opens or picks a preset
    LaunchedEffect(savedConfig) {
        draft = savedConfig
    }

    // Smooth 60fps local clock ONLY when previewing a 3D page-flip seconds face
    var flipPreviewMillis by remember { mutableLongStateOf(nowMillis) }
    LaunchedEffect(draft.faceId.isFlipPageFace) {
        if (draft.faceId.isFlipPageFace) {
            while (true) {
                withFrameMillis {
                    flipPreviewMillis = System.currentTimeMillis()
                }
            }
        }
    }
    val previewNowMillis = if (draft.faceId.isFlipPageFace) flipPreviewMillis else nowMillis

    // Zero-permission Android Photo Picker for custom Depth Effect backdrop
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val updated = draft.copy(
                backdrop = DepthBackdrop.CUSTOM,
                customPhotoUri = uri.toString(),
                depthEnabled = true
            )
            draft = updated
            onApplyConfig(updated)
        }
    }

    val requestPinWidget = {
        onApplyConfig(draft)
        pinHomeScreenWidget(context, strings.widgetPinnedHint, strings.widgetManualHint, onShowMessage)
    }

    val launchWallpaperPicker = {
        onApplyConfig(draft)
        openLiveWallpaperPicker(context, onShowMessage)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Interactive Lock-Screen Depth Preview
        item(key = "studio_preview") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .fillMaxWidth()
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(32.dp))
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(32.dp)
                        )
                        .pointerInput(Unit) {
                            var draggingTopHalf = true
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    draggingTopHalf = startOffset.y < size.height * 0.5f
                                },
                                onDragEnd = {
                                    targetParallaxX = 0f
                                    targetParallaxY = 0f
                                },
                                onDragCancel = {
                                    targetParallaxX = 0f
                                    targetParallaxY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    if (latestDragMovesDigits) {
                                        val deltaRatio = dragAmount.y / size.height.coerceAtLeast(1).toFloat()
                                        val current = latestDraft
                                        draft = if (draggingTopHalf) {
                                            current.copy(
                                                hourOffsetY = (current.hourOffsetY + deltaRatio).coerceIn(-0.25f, 0.25f)
                                            )
                                        } else {
                                            current.copy(
                                                minuteOffsetY = (current.minuteOffsetY + deltaRatio).coerceIn(-0.25f, 0.25f)
                                            )
                                        }
                                    } else {
                                        targetParallaxX = (targetParallaxX + dragAmount.x / 180f).coerceIn(-1f, 1f)
                                        targetParallaxY = (targetParallaxY + dragAmount.y / 240f).coerceIn(-1f, 1f)
                                    }
                                }
                            )
                        }
                        .testTag("studio_depth_preview")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawIntoCanvas { canvas ->
                            ChronoFaceRenderer.render(
                                canvas = canvas.nativeCanvas,
                                width = size.width.roundToInt().coerceAtLeast(1),
                                height = size.height.roundToInt().coerceAtLeast(1),
                                context = context,
                                config = draft,
                                nowMillis = previewNowMillis,
                                is24Hour = is24Hour,
                                parallaxX = parallaxX,
                                parallaxY = parallaxY,
                                drawBackdrop = true,
                                isWidgetCompact = false
                            )
                        }
                    }

                    // Minimal lock-screen top notch & hint pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .size(width = 52.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.35f))
                    )

                    if (dragMovesDigits || (draft.depthEnabled && draft.backdrop != DepthBackdrop.OBSIDIAN)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.45f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFFFFC166),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (dragMovesDigits) strings.previewModeDigits else strings.dragToPreviewDepth,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Toggle preview drag behavior between 3D parallax tilt and direct digit positioning
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .fillMaxWidth()
                ) {
                    SegmentedButton(
                        selected = !dragMovesDigits,
                        onClick = { dragMovesDigits = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("preview_mode_parallax")
                    ) {
                        Text(strings.previewModeParallax, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    SegmentedButton(
                        selected = dragMovesDigits,
                        onClick = { dragMovesDigits = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("preview_mode_digits")
                    ) {
                        Text(strings.previewModeDigits, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick actions: Apply / Widget / Lock & Home Wallpaper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = requestPinWidget,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pin_widget_button")
                    ) {
                        Icon(Icons.Outlined.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(strings.addToHomeWidget, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = launchWallpaperPicker,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("set_wallpaper_button")
                    ) {
                        Icon(Icons.Outlined.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(strings.setLockHomeWallpaper, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                FilledTonalButton(
                    onClick = {
                        onApplyConfig(draft)
                        onShowMessage(strings.appliedToClock)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("apply_face_button")
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.applyDesign, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Studio control category switcher
        item(key = "studio_tabs") {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
            ) {
                val labels = listOf(
                    strings.tabFaceStyle,
                    strings.tabFaceShape,
                    strings.tabFaceDepth,
                    strings.tabFaceAdjust
                )
                labels.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, labels.size),
                        modifier = Modifier.testTag("studio_tab_$idx")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }

        // Panel content
        item(key = "studio_panel") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (activeTab) {
                        0 -> FaceStylePanel(
                            draft = draft,
                            is24Hour = is24Hour,
                            isGu = isGu,
                            nowMillis = nowMillis,
                            onChange = { draft = it }
                        )
                        1 -> ShapePanel(
                            draft = draft,
                            isGu = isGu,
                            onChange = { draft = it }
                        )
                        2 -> DepthPanel(
                            draft = draft,
                            isGu = isGu,
                            onChange = { draft = it },
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        else -> AdjustPanel(
                            draft = draft,
                            isGu = isGu,
                            onChange = { draft = it },
                            onReset = {
                                draft = draft.copy(
                                    clockScale = 1.0f,
                                    verticalOffset = -0.02f,
                                    clockOpacity = 0.94f,
                                    depthStrength = 0.85f,
                                    showDate = true,
                                    showSeconds = false,
                                    showShadow = true,
                                    hourOffsetY = 0f,
                                    minuteOffsetY = 0f,
                                    digitSpacingY = 1.0f,
                                    digitStretchY = 1.0f,
                                    digitDepthLayer = DigitDepthLayer.BEHIND,
                                    useGujaratiDigits = false,
                                    numeralScript = NumeralScript.DEFAULT
                                )
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun FaceStylePanel(
    draft: ClockFaceConfig,
    is24Hour: Boolean,
    isGu: Boolean,
    nowMillis: Long,
    onChange: (ClockFaceConfig) -> Unit
) {
    val strings = LocalChronoStrings.current
    val context = LocalContext.current

    var selectedCategory by remember { mutableStateOf(FaceCategory.ALL) }
    val filteredFaces = remember(selectedCategory) {
        if (selectedCategory == FaceCategory.ALL) ClockFaceId.entries
        else ClockFaceId.entries.filter { it.category == selectedCategory }
    }

    // Category filter chips
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(FaceCategory.entries, key = { it.name }) { cat ->
            val count = if (cat == FaceCategory.ALL) ClockFaceId.entries.size
            else ClockFaceId.entries.count { it.category == cat }
            FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = {
                    Text(
                        text = "${if (isGu) cat.displayGu else cat.displayEn} ($count)",
                        maxLines = 1
                    )
                },
                modifier = Modifier.testTag("face_cat_${cat.name.lowercase()}")
            )
        }
    }

    // Crisp 3-column live-rendered gallery for all 57 clock faces
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        filteredFaces.chunked(3).forEach { rowFaces ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowFaces.forEach { face ->
                    val selected = draft.faceId == face
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer
                            )
                            .border(
                                width = if (selected) 2.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                val defaultFont = when (face) {
                                    ClockFaceId.EDITORIAL_STACK,
                                    ClockFaceId.HOLLOW_OUTLINE,
                                    ClockFaceId.SIDE_BY_SIDE,
                                    ClockFaceId.BRUTAL_BOX,
                                    ClockFaceId.ITALIC_RACING,
                                    ClockFaceId.GRADIENT_HERO,
                                    ClockFaceId.WORD_CLOCK,
                                    ClockFaceId.STENCIL_CUT,
                                    ClockFaceId.TALL_STRETCH,
                                    ClockFaceId.DOUBLE_DECK,
                                    ClockFaceId.SPLIT_DEPTH,
                                    ClockFaceId.BIG_MINUTES -> ClockFontStyle.POSTER
                                    ClockFaceId.ROMAN_CLASSIC,
                                    ClockFaceId.CALIFORNIA_DIAL,
                                    ClockFaceId.SQUARE_TANK,
                                    ClockFaceId.GUJARATI_ANALOG,
                                    ClockFaceId.SANSKRIT_ANALOG -> ClockFontStyle.SERIF
                                    ClockFaceId.SPLIT_FLIP,
                                    ClockFaceId.DOT_MATRIX,
                                    ClockFaceId.SEVEN_SEGMENT,
                                    ClockFaceId.CAPSULE_PILL,
                                    ClockFaceId.NEON_GLOW,
                                    ClockFaceId.BINARY_LED,
                                    ClockFaceId.TYPEWRITER_STRIP,
                                    ClockFaceId.RETRO_COMPASS,
                                    ClockFaceId.FLIP_SECONDS,
                                    ClockFaceId.FLIP_FULL_DECK -> ClockFontStyle.MONO
                                    ClockFaceId.GLASS_STACK,
                                    ClockFaceId.SOFT_ROUND,
                                    ClockFaceId.GUJARATI_STACK,
                                    ClockFaceId.GUJARATI_OUTLINE,
                                    ClockFaceId.GUJARATI_TALL,
                                    ClockFaceId.GUJARATI_GLASS,
                                    ClockFaceId.GUJARATI_DIGITAL,
                                    ClockFaceId.FLIP_GUJARATI,
                                    ClockFaceId.SANSKRIT_STACK,
                                    ClockFaceId.SANSKRIT_OUTLINE,
                                    ClockFaceId.SANSKRIT_TALL,
                                    ClockFaceId.SANSKRIT_GLASS,
                                    ClockFaceId.SANSKRIT_FLIP -> ClockFontStyle.GEOMETRIC
                                    else -> ClockFontStyle.GEOMETRIC
                                }
                                onChange(draft.copy(faceId = face, fontStyle = defaultFont))
                            }
                            .padding(8.dp)
                            .testTag("face_card_${face.name.lowercase()}")
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0E1016))
                        ) {
                            drawIntoCanvas { canvas ->
                                ChronoFaceRenderer.render(
                                    canvas = canvas.nativeCanvas,
                                    width = size.width.roundToInt().coerceAtLeast(1),
                                    height = size.height.roundToInt().coerceAtLeast(1),
                                    context = context,
                                    config = draft.copy(
                                        faceId = face,
                                        verticalOffset = 0f,
                                        clockScale = 1.0f,
                                        showDate = false,
                                        showShadow = false
                                    ),
                                    nowMillis = nowMillis,
                                    is24Hour = is24Hour,
                                    drawBackdrop = false,
                                    isWidgetCompact = true
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isGu) face.displayGu else face.displayEn,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat(3 - rowFaces.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    // Quick script picker to render English (0-9), Gujarati (૦-૯), or Sanskrit (०-९) on ANY supported face
    val dedicatedScriptFace = draft.faceId.isGujaratiFace || draft.faceId.isSanskritFace
    val activeScript = draft.effectiveNumeralScript
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = strings.numeralScriptLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val scripts = NumeralScript.entries
            scripts.forEachIndexed { idx, script ->
                SegmentedButton(
                    selected = activeScript == script,
                    enabled = !dedicatedScriptFace,
                    onClick = {
                        onChange(
                            draft.copy(
                                numeralScript = script,
                                useGujaratiDigits = script == NumeralScript.GUJARATI
                            )
                        )
                    },
                    shape = SegmentedButtonDefaults.itemShape(idx, scripts.size),
                    modifier = Modifier.testTag("numeral_script_${script.name.lowercase()}")
                ) {
                    Text(
                        text = if (isGu) script.displayGu else script.displayEn,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Typography selector
    Text(strings.fontStyleLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ClockFontStyle.entries.forEach { font ->
            FilterChip(
                selected = draft.fontStyle == font,
                onClick = { onChange(draft.copy(fontStyle = font)) },
                label = { Text(if (isGu) font.displayGu else font.displayEn, maxLines = 1) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    // Color theme swatches
    Text(strings.colorPaletteLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(ClockPalette.entries, key = { it.name }) { palette ->
            val selected = draft.palette == palette
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable { onChange(draft.copy(palette = palette)) }
                    .padding(vertical = 2.dp)
                    .testTag("palette_${palette.name.lowercase()}")
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceColor)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.accentColor)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isGu) palette.displayGu else palette.displayEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ShapePanel(
    draft: ClockFaceConfig,
    isGu: Boolean,
    onChange: (ClockFaceConfig) -> Unit
) {
    val strings = LocalChronoStrings.current
    Text(strings.containerShapeLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(ClockShape.entries, key = { it.name }) { shape ->
            val selected = draft.shape == shape
            Surface(
                onClick = { onChange(draft.copy(shape = shape)) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainer,
                border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier.testTag("shape_${shape.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val previewShape = when (shape) {
                        ClockShape.CIRCLE -> CircleShape
                        ClockShape.CAPSULE -> RoundedCornerShape(50)
                        ClockShape.ARCH -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                        ClockShape.SQUIRCLE -> RoundedCornerShape(10.dp)
                        ClockShape.FLOATING -> RoundedCornerShape(4.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(width = if (shape == ClockShape.CAPSULE) 42.dp else 32.dp, height = 32.dp)
                            .clip(previewShape)
                            .background(
                                if (shape == ClockShape.FLOATING) Color.Transparent
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                            )
                            .border(
                                width = 2.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = previewShape
                            )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isGu) shape.displayGu else shape.displayEn,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }

    SliderRow(
        label = strings.cornerRoundness,
        value = draft.cornerRadiusRatio,
        valueText = "${(draft.cornerRadiusRatio * 100).roundToInt()}%",
        valueRange = 0f..0.45f,
        onValueChange = { onChange(draft.copy(cornerRadiusRatio = it)) }
    )
}

@Composable
private fun DepthPanel(
    draft: ClockFaceConfig,
    isGu: Boolean,
    onChange: (ClockFaceConfig) -> Unit,
    onPickPhoto: () -> Unit
) {
    val strings = LocalChronoStrings.current

    Text(strings.backdropLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(DepthBackdrop.entries.filter { it != DepthBackdrop.CUSTOM }, key = { it.name }) { scene ->
            val selected = draft.backdrop == scene
            val chipBg = when (scene) {
                DepthBackdrop.ALPINE -> Color(0xFF1F2D45)
                DepthBackdrop.DESERT -> Color(0xFF8C5A3C)
                DepthBackdrop.RIDGE -> Color(0xFF182A30)
                DepthBackdrop.OBSIDIAN -> Color(0xFF111216)
                DepthBackdrop.CUSTOM -> Color(0xFF22252E)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable {
                        val idealOffset = when (scene) {
                            DepthBackdrop.ALPINE -> 0.04f
                            DepthBackdrop.DESERT -> -0.02f
                            DepthBackdrop.RIDGE -> -0.04f
                            else -> 0f
                        }
                        onChange(draft.copy(backdrop = scene, verticalOffset = idealOffset))
                    }
                    .testTag("scene_${scene.name.lowercase()}")
            ) {
                val thumbRes = when (scene) {
                    DepthBackdrop.ALPINE -> R.drawable.img_depth_alpine_1797692763388
                    DepthBackdrop.DESERT -> R.drawable.img_depth_desert_1797692765327
                    DepthBackdrop.RIDGE -> R.drawable.img_depth_ridge_1797692765431
                    else -> null
                }
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 84.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(chipBg)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(14.dp)
                        )
                ) {
                    if (thumbRes != null) {
                        Image(
                            painter = painterResource(id = thumbRes),
                            contentDescription = if (isGu) scene.displayGu else scene.displayEn,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isGu) scene.displayGu else scene.displayEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "custom_photo_picker") {
            val selected = draft.backdrop == DepthBackdrop.CUSTOM
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable { onPickPhoto() }
                    .testTag("pick_custom_photo_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 84.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = strings.pickPhoto,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.pickPhoto,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(strings.depthEffectLabel, style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = draft.depthEnabled,
            onCheckedChange = { onChange(draft.copy(depthEnabled = it)) },
            modifier = Modifier.testTag("depth_effect_switch")
        )
    }

    if (draft.depthEnabled) {
        SliderRow(
            label = strings.depthIntensity,
            value = draft.depthStrength,
            valueText = "${(draft.depthStrength * 100).roundToInt()}%",
            valueRange = 0f..1f,
            onValueChange = { onChange(draft.copy(depthStrength = it)) }
        )

        DigitDepthLayerSelector(
            label = strings.digitDepthLayerLabel,
            selectedLayer = draft.digitDepthLayer,
            isGu = isGu,
            testTagPrefix = "depth_digit_layer",
            onSelect = { onChange(draft.copy(digitDepthLayer = it)) }
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(strings.dropShadow, style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = draft.showShadow,
            onCheckedChange = { onChange(draft.copy(showShadow = it)) }
        )
    }
}

@Composable
private fun AdjustPanel(
    draft: ClockFaceConfig,
    isGu: Boolean,
    onChange: (ClockFaceConfig) -> Unit,
    onReset: () -> Unit
) {
    val strings = LocalChronoStrings.current

    SliderRow(
        label = strings.hourPositionY,
        value = draft.hourOffsetY,
        valueText = formatSignedPercent(draft.hourOffsetY),
        valueRange = -0.25f..0.25f,
        onValueChange = { onChange(draft.copy(hourOffsetY = it)) },
        testTag = "slider_hour_offset_y"
    )

    SliderRow(
        label = strings.minutePositionY,
        value = draft.minuteOffsetY,
        valueText = formatSignedPercent(draft.minuteOffsetY),
        valueRange = -0.25f..0.25f,
        onValueChange = { onChange(draft.copy(minuteOffsetY = it)) },
        testTag = "slider_minute_offset_y"
    )

    SliderRow(
        label = strings.digitSpacing,
        value = draft.digitSpacingY,
        valueText = "${(draft.digitSpacingY * 100).roundToInt()}%",
        valueRange = 0.65f..1.40f,
        onValueChange = { onChange(draft.copy(digitSpacingY = it)) },
        testTag = "slider_digit_spacing_y"
    )

    SliderRow(
        label = strings.digitStretch,
        value = draft.digitStretchY,
        valueText = "${(draft.digitStretchY * 100).roundToInt()}%",
        valueRange = 0.85f..1.65f,
        onValueChange = { onChange(draft.copy(digitStretchY = it)) },
        testTag = "slider_digit_stretch_y"
    )

    DigitDepthLayerSelector(
        label = strings.digitDepthLayerLabel,
        selectedLayer = draft.digitDepthLayer,
        isGu = isGu,
        testTagPrefix = "adjust_digit_layer",
        onSelect = { onChange(draft.copy(digitDepthLayer = it)) }
    )

    SliderRow(
        label = strings.clockSize,
        value = draft.clockScale,
        valueText = "${(draft.clockScale * 100).roundToInt()}%",
        valueRange = 0.65f..1.35f,
        onValueChange = { onChange(draft.copy(clockScale = it)) }
    )

    SliderRow(
        label = strings.verticalPosition,
        value = draft.verticalOffset,
        valueText = formatSignedPercent(draft.verticalOffset),
        valueRange = -0.30f..0.30f,
        onValueChange = { onChange(draft.copy(verticalOffset = it)) }
    )

    SliderRow(
        label = strings.clockOpacity,
        value = draft.clockOpacity,
        valueText = "${(draft.clockOpacity * 100).roundToInt()}%",
        valueRange = 0.40f..1.0f,
        onValueChange = { onChange(draft.copy(clockOpacity = it)) }
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(strings.showDate, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = draft.showDate, onCheckedChange = { onChange(draft.copy(showDate = it)) })
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(strings.showSeconds, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = draft.showSeconds, onCheckedChange = { onChange(draft.copy(showSeconds = it)) })
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        TextButton(
            onClick = onReset,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .testTag("reset_adjustments_button")
        ) {
            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(strings.resetAdjustments)
        }
    }
}

@Composable
private fun DigitDepthLayerSelector(
    label: String,
    selectedLayer: DigitDepthLayer,
    isGu: Boolean,
    testTagPrefix: String,
    onSelect: (DigitDepthLayer) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val layers = DigitDepthLayer.entries
            layers.forEachIndexed { idx, layer ->
                SegmentedButton(
                    selected = selectedLayer == layer,
                    onClick = { onSelect(layer) },
                    shape = SegmentedButtonDefaults.itemShape(idx, layers.size),
                    modifier = Modifier.testTag("${testTagPrefix}_${layer.name.lowercase()}")
                ) {
                    Text(
                        text = if (isGu) layer.displayGu else layer.displayEn,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun formatSignedPercent(value: Float): String {
    val v = (value * 100).roundToInt()
    return if (v > 0) "+$v" else "$v"
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

private fun pinHomeScreenWidget(
    context: Context,
    pinnedHint: String,
    manualHint: String,
    onShowMessage: (String) -> Unit
) {
    val manager = AppWidgetManager.getInstance(context)
    val provider = ComponentName(context, ChronoWidgetProvider::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
        val requested = runCatching { manager.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        onShowMessage(if (requested) pinnedHint else manualHint)
    } else {
        onShowMessage(manualHint)
    }
}

private fun openLiveWallpaperPicker(
    context: Context,
    onShowMessage: (String) -> Unit
) {
    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
        putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, ChronoWallpaperService::class.java)
        )
    }
    val launched = runCatching { context.startActivity(intent) }.isSuccess
    if (!launched) {
        runCatching { context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
            .onFailure { onShowMessage("Long-press home screen -> Wallpaper -> lcu clock") }
    }
}
