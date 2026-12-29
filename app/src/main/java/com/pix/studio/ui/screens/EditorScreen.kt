package com.pix.studio.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.PixUiState
import com.pix.studio.engine.DateStampRenderer
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.model.AdjustCategory
import com.pix.studio.model.AdjustTool
import com.pix.studio.model.BokehMode
import com.pix.studio.model.CameraFilters
import com.pix.studio.model.CropAspect
import com.pix.studio.model.DateStampColors
import com.pix.studio.model.DateStampConfig
import com.pix.studio.model.DateStampFont
import com.pix.studio.model.DateStampFormat
import com.pix.studio.model.DateStampPosition
import com.pix.studio.model.EditHistoryEntry
import com.pix.studio.model.EditState
import com.pix.studio.model.FilterCategory
import com.pix.studio.model.HslBand
import com.pix.studio.model.HslChannel
import com.pix.studio.model.Recipe
import com.pix.studio.ui.components.AnalogDialSlider
import com.pix.studio.ui.components.FisheyeTrackball3D
import com.pix.studio.ui.components.PixConfirmDialog
import com.pix.studio.ui.components.StudioTextTab
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.PixColors
import com.pix.studio.ui.theme.PixUiFont
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class EditorTab(val label: String, val icon: ImageVector) {
    FILTERS("Filtros", Icons.Rounded.FilterVintage),
    ADJUST("Ajustes", Icons.Rounded.Tune),
    HSL("HSL", Icons.Rounded.ColorLens),
    OPTICS("Óptica", Icons.Rounded.Camera),
    RECIPES("Receitas", Icons.Rounded.BookmarkBorder)
}

private enum class OpticsSubTab(val label: String) {
    BOKEH("Bokeh"),
    FISHEYE("Fisheye"),
    CROP("Recorte"),
    DATE("Data")
}

@Composable
fun EditorScreen(
    uiState: PixUiState,
    feedback: AsmrFeedbackEngine,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onExport: (Boolean) -> Unit,
    onShare: () -> Unit,
    onSendToCollage: () -> Unit,
    onUpdateEdit: ((EditState) -> EditState, Boolean) -> Unit,
    onCommitEdit: () -> Unit,
    onAutoEnhance: () -> Unit,
    onSelectFilterCategory: (FilterCategory) -> Unit,
    onSelectBatchIndex: (Int) -> Unit,
    onRemoveBatchPhoto: (String) -> Unit,
    onToggleBatchExclude: (String) -> Unit,
    onExportBatch: () -> Unit,
    onExitBatch: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onOpenRecipesTab: () -> Unit = {},
    onSaveRecipe: (String, String, String) -> Unit,
    onApplyRecipe: (Recipe) -> Unit,
    onDeleteRecipe: (String) -> Unit,
    onImportRecipeCode: (String) -> Boolean,
    onToggleHistoryEntry: (String) -> Unit = {},
    onDeleteHistoryEntry: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onApplyCollageEdit: () -> Unit = {},
    onCancelCollageEdit: () -> Unit = {}
) {
    val accent = LocalPixAccent.current
    var activeTab by remember { mutableStateOf(EditorTab.FILTERS) }
    var selectedFilterCategory by remember { mutableStateOf(FilterCategory.CAMERAS) }
    var selectedAdjustCategory by remember { mutableStateOf(AdjustCategory.LIGHT) }
    var selectedAdjustTool by remember { mutableStateOf(AdjustTool.EXPOSURE) }
    var selectedHslBand by remember { mutableIntStateOf(1) }
    var selectedHslAxis by remember { mutableIntStateOf(0) }
    var opticsSubTab by remember { mutableStateOf(OpticsSubTab.BOKEH) }
    var activeRecipeFolder by remember { mutableStateOf("TODAS") }
    var showOriginal by remember { mutableStateOf(false) }
    var showFilterIntensity by remember { mutableStateOf(false) }
    var showSaveRecipeDialog by remember { mutableStateOf(false) }
    var showImportRecipeDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var pendingDeleteRecipeId by remember { mutableStateOf<String?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var isFullscreenPreview by remember { mutableStateOf(false) }
    var fsScale by remember { mutableFloatStateOf(1f) }
    var fsOffsetX by remember { mutableFloatStateOf(0f) }
    var fsOffsetY by remember { mutableFloatStateOf(0f) }

    val inBatchMode = uiState.activeBatchPhotos.isNotEmpty()
    val inCollageEditMode = uiState.editingCollageItemId != null
    val activeBatchPhoto = uiState.activeBatchPhotos.getOrNull(uiState.activeBatchIndex)
    val isActiveBatchExcluded = activeBatchPhoto?.id in uiState.excludedBatchIds
    val includedBatchCount = uiState.activeBatchPhotos.count { it.id !in uiState.excludedBatchIds }

    val handleTopBack: () -> Unit = {
        if (inCollageEditMode) onCancelCollageEdit() else onBack()
    }

    BackHandler {
        when {
            showHistorySheet -> showHistorySheet = false
            isFullscreenPreview -> {
                isFullscreenPreview = false
                fsScale = 1f; fsOffsetX = 0f; fsOffsetY = 0f
            }
            activeTab == EditorTab.FILTERS && showFilterIntensity -> showFilterIntensity = false
            activeTab != EditorTab.FILTERS -> activeTab = EditorTab.FILTERS
            else -> handleTopBack()
        }
    }

    val photoFadeAlpha = remember { Animatable(0f) }
    LaunchedEffect(uiState.sourceBitmap) {
        if (uiState.sourceBitmap != null) {
            photoFadeAlpha.snapTo(0f)
            photoFadeAlpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PixColors.Void)
    ) {
        // --- Top Straight-Line AMOLED Utility Bar (hidden in fullscreen preview) ---
        if (!isFullscreenPreview) Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TopSquareButton(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") { handleTopBack() }
                TopSquareButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    desc = "Desfazer",
                    enabled = uiState.canUndo
                ) { onUndo() }
                TopSquareButton(
                    icon = Icons.AutoMirrored.Rounded.Redo,
                    desc = "Refazer",
                    enabled = uiState.canRedo
                ) { onRedo() }
                // History button with count badge
                Box {
                    TopSquareButton(
                        icon = Icons.Rounded.History,
                        desc = "Histórico",
                        tint = if (uiState.editHistory.isNotEmpty()) accent.foreground else PixColors.TextPrimary
                    ) {
                        feedback.playUiPop()
                        showHistorySheet = true
                    }
                    if (uiState.editHistory.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .background(accent.fill, RectangleShape)
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = uiState.editHistory.size.toString(),
                                color = accent.onFill,
                                fontFamily = PixUiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.sp
                            )
                        }
                    }
                }
                if (!uiState.editState.isDefault()) {
                    TopSquareButton(Icons.Rounded.Refresh, "Restaurar") { showResetConfirmDialog = true }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TopSquareButton(Icons.Rounded.Fullscreen, "Tela cheia") {
                    feedback.playUiPop()
                    fsScale = 1f; fsOffsetX = 0f; fsOffsetY = 0f
                    isFullscreenPreview = true
                }
                if (!inCollageEditMode) {
                    TopSquareButton(Icons.Rounded.GridView, "Enviar para Colagem") { onSendToCollage() }
                    TopSquareButton(
                        icon = Icons.Rounded.Share,
                        desc = "Compartilhar",
                        enabled = !uiState.isExporting && uiState.sourceBitmap != null
                    ) { onShare() }
                }

                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .background(
                            color = if (!inBatchMode || includedBatchCount > 0) accent.fill else PixColors.Card,
                            shape = RectangleShape
                        )
                        .clickable(enabled = !uiState.isExporting && (!inBatchMode || includedBatchCount > 0)) {
                            when {
                                inCollageEditMode -> onApplyCollageEdit()
                                inBatchMode -> onExportBatch()
                                else -> onExport(false)
                            }
                        }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isExporting) {
                        CircularProgressIndicator(
                            color = accent.onFill,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Text(
                            text = when {
                                inCollageEditMode -> "APLICAR"
                                inBatchMode -> "LOTE ($includedBatchCount)"
                                else -> "SALVAR"
                            },
                            color = if (!inBatchMode || includedBatchCount > 0) accent.onFill else PixColors.TextTertiary,
                            fontFamily = PixUiFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }

        // --- Batch Editing Switcher Strip (swipe-up to remove + exclude toggle) ---
        if (inBatchMode && !isFullscreenPreview) {
            val swipeRemoveThresholdPx = with(LocalDensity.current) { 28.dp.toPx() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(PixColors.Card)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = "LOTE $includedBatchCount/${uiState.activeBatchPhotos.size}",
                        color = accent.foreground,
                        fontFamily = PixUiFont,
                        fontSize = 7.sp,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "↑ ARRASTE",
                        color = PixColors.TextTertiary,
                        fontFamily = PixUiFont,
                        fontSize = 5.5.sp
                    )
                }

                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(uiState.activeBatchPhotos, key = { _, p -> p.id }) { idx, photo ->
                        val active = idx == uiState.activeBatchIndex
                        val excluded = photo.id in uiState.excludedBatchIds
                        val thumb = uiState.batchThumbnails[photo.id]
                        var dragY by remember(photo.id) { mutableFloatStateOf(0f) }
                        val removing = dragY < -swipeRemoveThresholdPx

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(0, dragY.roundToInt()) }
                                .size(42.dp)
                                .alpha(if (excluded) 0.42f else 1f)
                                .background(if (removing) PixColors.Danger.copy(alpha = 0.35f) else PixColors.Void, RectangleShape)
                                .border(
                                    width = if (active || removing) 1.5.dp else 0.75.dp,
                                    color = when {
                                        removing -> PixColors.Danger
                                        active -> accent.foreground
                                        else -> PixColors.Hairline
                                    },
                                    shape = RectangleShape
                                )
                                .clickable { onSelectBatchIndex(idx) }
                                .pointerInput(photo.id) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            if (dragY < -swipeRemoveThresholdPx) {
                                                onRemoveBatchPhoto(photo.id)
                                            }
                                            dragY = 0f
                                        },
                                        onDragCancel = { dragY = 0f },
                                        onVerticalDrag = { change, dragAmount ->
                                            val next = (dragY + dragAmount).coerceAtMost(0f)
                                            dragY = next
                                            if (dragAmount < 0f) change.consume()
                                        }
                                    )
                                }
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb.asImageBitmap(),
                                    contentDescription = photo.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (excluded) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawLine(
                                        color = PixColors.Danger,
                                        start = Offset(0f, size.height),
                                        end = Offset(size.width, 0f),
                                        strokeWidth = 1.5.dp.toPx()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .background(PixColors.Void.copy(alpha = 0.9f), RectangleShape)
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "OFF",
                                        color = PixColors.Danger,
                                        fontFamily = PixUiFont,
                                        fontSize = 5.5.sp
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeBatchPhoto != null) {
                    Box(
                        modifier = Modifier
                            .background(
                                if (isActiveBatchExcluded) accent.fill else PixColors.Void,
                                RectangleShape
                            )
                            .border(
                                0.75.dp,
                                if (isActiveBatchExcluded) accent.foreground else PixColors.Hairline,
                                RectangleShape
                            )
                            .clickable { onToggleBatchExclude(activeBatchPhoto.id) }
                            .padding(horizontal = 7.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isActiveBatchExcluded) "INCLUIR" else "IGNORAR",
                            color = if (isActiveBatchExcluded) accent.onFill else PixColors.TextPrimary,
                            fontFamily = PixUiFont,
                            fontSize = 6.sp
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Sair do lote",
                    tint = PixColors.TextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onExitBatch() }
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = PixColors.HairlineSubtle)
        }

        // --- Sharp VSCO Photo Canvas ---
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val activeBmp = if (showOriginal) uiState.sourceBitmap else (uiState.previewBitmap ?: uiState.sourceBitmap)
            if (uiState.isLoadingImage) {
                CircularProgressIndicator(color = accent.foreground, strokeWidth = 1.5.dp)
            } else if (activeBmp != null) {
                val bmpAspect = (activeBmp.width.toFloat() / activeBmp.height.coerceAtLeast(1)).coerceIn(0.35f, 3.0f)
                val inFisheyeOverlay = activeTab == EditorTab.OPTICS && opticsSubTab == OpticsSubTab.FISHEYE
                val inBokehOverlay = activeTab == EditorTab.OPTICS &&
                    opticsSubTab == OpticsSubTab.BOKEH &&
                    uiState.editState.bokehMode != BokehMode.OFF

                Box(
                    modifier = Modifier
                        .then(
                            if (isFullscreenPreview) Modifier.fillMaxSize()
                            else Modifier.aspectRatio(bmpAspect, matchHeightConstraintsFirst = true)
                        )
                        .pointerInput(isFullscreenPreview) {
                            if (isFullscreenPreview) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val next = (fsScale * zoom).coerceIn(1f, 4f)
                                    fsScale = next
                                    if (next > 1.01f) {
                                        fsOffsetX += pan.x
                                        fsOffsetY += pan.y
                                    } else {
                                        fsOffsetX = 0f; fsOffsetY = 0f
                                    }
                                }
                            }
                        }
                        .pointerInput(uiState.editState.bokehMode, activeTab, opticsSubTab, isFullscreenPreview) {
                            detectTapGestures(
                                onPress = {
                                    tryAwaitRelease()
                                    showOriginal = false
                                },
                                onDoubleTap = {
                                    if (isFullscreenPreview) {
                                        if (fsScale > 1.2f) {
                                            fsScale = 1f; fsOffsetX = 0f; fsOffsetY = 0f
                                        } else {
                                            fsScale = 2.4f
                                        }
                                    }
                                },
                                onLongPress = {
                                    feedback.playDialTick(0.6f)
                                    showOriginal = true
                                },
                                onTap = { offset ->
                                    if (isFullscreenPreview) return@detectTapGestures
                                    val nx = (offset.x / size.width.toFloat()).coerceIn(0.12f, 0.88f)
                                    val ny = (offset.y / size.height.toFloat()).coerceIn(0.12f, 0.88f)
                                    if (inFisheyeOverlay) {
                                        feedback.playPolaroidSnap()
                                        onUpdateEdit(
                                            { it.copy(fisheyeCenterX = nx, fisheyeCenterY = ny) },
                                            true
                                        )
                                    } else if (inBokehOverlay) {
                                        feedback.playPolaroidSnap()
                                        onUpdateEdit(
                                            {
                                                it.copy(
                                                    bokehFocusX = (offset.x / size.width.toFloat()).coerceIn(0f, 1f),
                                                    bokehFocusY = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                                )
                                            },
                                            true
                                        )
                                    }
                                }
                            )
                        }
                ) {
                    Image(
                        bitmap = activeBmp.asImageBitmap(),
                        contentDescription = "Prévia da foto",
                        contentScale = if (isFullscreenPreview) ContentScale.Fit else ContentScale.FillBounds,
                        alpha = photoFadeAlpha.value,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isFullscreenPreview) Modifier.graphicsLayer {
                                    scaleX = fsScale
                                    scaleY = fsScale
                                    translationX = fsOffsetX
                                    translationY = fsOffsetY
                                } else Modifier
                            )
                    )

                    if (isFullscreenPreview) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(12.dp)
                                .size(38.dp)
                                .background(PixColors.Void.copy(alpha = 0.78f), RectangleShape)
                                .border(0.75.dp, PixColors.Hairline, RectangleShape)
                                .clickable {
                                    feedback.playUiPop()
                                    isFullscreenPreview = false
                                    fsScale = 1f; fsOffsetX = 0f; fsOffsetY = 0f
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "Sair da tela cheia",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (inBokehOverlay && !showOriginal) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val fx = uiState.editState.bokehFocusX * size.width
                            val fy = uiState.editState.bokehFocusY * size.height
                            val rad = uiState.editState.bokehFocusRadius * size.minDimension * 0.8f
                            drawCircle(
                                color = accent.foreground.copy(alpha = 0.85f),
                                radius = rad,
                                center = Offset(fx, fy),
                                style = Stroke(width = 1.dp.toPx())
                            )
                            drawRect(
                                color = accent.foreground,
                                topLeft = Offset(fx - 3.dp.toPx(), fy - 3.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }

                    // Fisheye visible center-of-photo crosshair + movable focal point indicator
                    if (inFisheyeOverlay && !showOriginal) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val photoCx = size.width * 0.5f
                            val photoCy = size.height * 0.5f
                            val fx = uiState.editState.fisheyeCenterX * size.width
                            val fy = uiState.editState.fisheyeCenterY * size.height
                            val crossLen = 10.dp.toPx()

                            // Visible true center of photo crosshair
                            val centerColor = Color.White.copy(alpha = 0.52f)
                            drawLine(
                                centerColor,
                                Offset(photoCx - crossLen, photoCy),
                                Offset(photoCx + crossLen, photoCy),
                                strokeWidth = 1.2.dp.toPx()
                            )
                            drawLine(
                                centerColor,
                                Offset(photoCx, photoCy - crossLen),
                                Offset(photoCx, photoCy + crossLen),
                                strokeWidth = 1.2.dp.toPx()
                            )

                            val offCenter = abs(uiState.editState.fisheyeCenterX - 0.5f) > 0.015f ||
                                abs(uiState.editState.fisheyeCenterY - 0.5f) > 0.015f
                            if (offCenter) {
                                drawLine(
                                    color = accent.foreground.copy(alpha = 0.72f),
                                    start = Offset(photoCx, photoCy),
                                    end = Offset(fx, fy),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            drawCircle(
                                color = Color.Black.copy(alpha = 0.55f),
                                radius = 14.dp.toPx(),
                                center = Offset(fx, fy),
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawCircle(
                                color = accent.foreground,
                                radius = 14.dp.toPx(),
                                center = Offset(fx, fy),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 3.dp.toPx(),
                                center = Offset(fx, fy)
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showOriginal || isActiveBatchExcluded,
                        enter = fadeIn(tween(100)),
                        exit = fadeOut(tween(100)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(PixColors.Void, RectangleShape)
                                .border(
                                    0.75.dp,
                                    if (isActiveBatchExcluded && !showOriginal) PixColors.Danger else accent.foreground,
                                    RectangleShape
                                )
                                .clickable(enabled = isActiveBatchExcluded && activeBatchPhoto != null) {
                                    activeBatchPhoto?.id?.let(onToggleBatchExclude)
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (showOriginal) "ORIGINAL" else "FORA DO LOTE · SEM AJUSTES",
                                color = Color.White,
                                fontFamily = PixUiFont,
                                fontSize = 7.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }
        }

        // --- Straight-Line AMOLED Control Dock (hidden in fullscreen preview) ---
        if (!isFullscreenPreview) Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PixColors.Void)
                .navigationBarsPadding()
        ) {
            HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                    label = "editorTabContent"
                ) { tab ->
                    when (tab) {
                        EditorTab.FILTERS -> FiltersPanel(
                            editState = uiState.editState,
                            selectedCategory = selectedFilterCategory,
                            thumbnails = uiState.filterThumbnails,
                            showIntensity = showFilterIntensity,
                            feedback = feedback,
                            onSelectCategory = { cat ->
                                selectedFilterCategory = cat
                                onSelectFilterCategory(cat)
                                feedback.playUiPop()
                            },
                            onSelectFilter = { id, defStrength ->
                                if (uiState.editState.filterId == id && id != "none") {
                                    showFilterIntensity = !showFilterIntensity
                                    feedback.playUiPop()
                                } else {
                                    showFilterIntensity = id != "none"
                                    feedback.playShutter()
                                    onUpdateEdit(
                                        { it.copy(filterId = id, filterStrength = defStrength) },
                                        true
                                    )
                                }
                            },
                            onStrengthChange = { str ->
                                onUpdateEdit({ it.copy(filterStrength = str) }, false)
                            },
                            onCommit = onCommitEdit
                        )

                        EditorTab.ADJUST -> AdjustPanel(
                            editState = uiState.editState,
                            selectedCategory = selectedAdjustCategory,
                            selectedTool = selectedAdjustTool,
                            feedback = feedback,
                            onAutoEnhance = onAutoEnhance,
                            onSelectCategory = { cat ->
                                selectedAdjustCategory = cat
                                if (selectedAdjustTool.category != cat) {
                                    selectedAdjustTool = cat.tools().first()
                                }
                                feedback.playUiPop()
                            },
                            onSelectTool = {
                                selectedAdjustTool = it
                                feedback.playUiPop()
                            },
                            onValueChange = { tool, v ->
                                onUpdateEdit({ tool.set(it, v) }, false)
                            },
                            onCommit = onCommitEdit
                        )

                        EditorTab.HSL -> HslPanel(
                            editState = uiState.editState,
                            selectedBand = selectedHslBand,
                            selectedAxis = selectedHslAxis,
                            feedback = feedback,
                            onSelectBand = {
                                selectedHslBand = it
                                feedback.playUiPop()
                            },
                            onSelectAxis = {
                                selectedHslAxis = it
                                feedback.playUiPop()
                            },
                            onUpdateChannel = { bandIdx, channel ->
                                onUpdateEdit({ cur ->
                                    val list = cur.normalizedHsl().toMutableList()
                                    list[bandIdx] = channel
                                    cur.copy(hsl = list)
                                }, false)
                            },
                            onCommit = onCommitEdit
                        )

                        EditorTab.OPTICS -> OpticsPanel(
                            editState = uiState.editState,
                            detectedExifDateMillis = uiState.detectedExifDateMillis,
                            subTab = opticsSubTab,
                            feedback = feedback,
                            onSelectSubTab = {
                                opticsSubTab = it
                                feedback.playUiPop()
                            },
                            onUpdateEdit = onUpdateEdit,
                            onCommit = onCommitEdit
                        )

                        EditorTab.RECIPES -> RecipesPanel(
                            recipes = uiState.recipes,
                            folders = uiState.recipeFolders,
                            activeFolder = activeRecipeFolder,
                            thumbnails = uiState.recipeThumbnails,
                            feedback = feedback,
                            onSelectFolder = {
                                activeRecipeFolder = it
                                feedback.playUiPop()
                            },
                            onApply = onApplyRecipe,
                            onDelete = { id -> pendingDeleteRecipeId = id },
                            onOpenSaveDialog = { showSaveRecipeDialog = true },
                            onOpenImportDialog = { showImportRecipeDialog = true },
                            onOpenCreateFolderDialog = { showCreateFolderDialog = true }
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

            // Shadowless bottom 5-tab bar: active = accent/white, inactive = dim gray
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PixColors.Void)
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val tint by animateColorAsState(
                        targetValue = if (selected) accent.foreground else PixColors.TextTertiary,
                        label = "tabTint"
                    )
                    Column(
                        modifier = Modifier
                            .clickable {
                                activeTab = tab
                                if (tab == EditorTab.RECIPES) onOpenRecipesTab()
                                feedback.playUiPop()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tab.label.uppercase(),
                            color = tint,
                            fontFamily = PixUiFont,
                            fontSize = 7.sp,
                            letterSpacing = 0.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showSaveRecipeDialog) {
        SaveRecipeDialog(
            folders = uiState.recipeFolders,
            initialFolder = if (activeRecipeFolder != "TODAS") activeRecipeFolder else Recipe.DEFAULT_FOLDER,
            onDismiss = { showSaveRecipeDialog = false },
            onCreateFolder = onCreateFolder,
            onSave = { name, tag, folder ->
                onSaveRecipe(name, tag, folder)
                showSaveRecipeDialog = false
            }
        )
    }
    if (showImportRecipeDialog) {
        ImportRecipeDialog(
            onDismiss = { showImportRecipeDialog = false },
            onImport = { code ->
                val ok = onImportRecipeCode(code)
                if (ok) showImportRecipeDialog = false
                ok
            }
        )
    }
    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onCreate = { folderName ->
                onCreateFolder(folderName)
                activeRecipeFolder = folderName.trim()
                showCreateFolderDialog = false
            }
        )
    }
    if (showResetConfirmDialog) {
        PixConfirmDialog(
            title = "Apagar ajustes",
            message = "Deseja restaurar a foto original e apagar todos os ajustes feitos?",
            confirmLabel = "Apagar",
            onConfirm = {
                showResetConfirmDialog = false
                onReset()
            },
            onDismiss = { showResetConfirmDialog = false }
        )
    }
    pendingDeleteRecipeId?.let { idToDelete ->
        PixConfirmDialog(
            title = "Apagar receita",
            message = "Deseja remover esta receita salva permanentemente?",
            confirmLabel = "Apagar",
            onConfirm = {
                pendingDeleteRecipeId = null
                onDeleteRecipe(idToDelete)
            },
            onDismiss = { pendingDeleteRecipeId = null }
        )
    }
    if (showHistorySheet) {
        EditHistorySheet(
            history = uiState.editHistory,
            onToggle = onToggleHistoryEntry,
            onDelete = onDeleteHistoryEntry,
            onClearAll = {
                showHistorySheet = false
                onClearHistory()
            },
            onDismiss = { showHistorySheet = false }
        )
    }
}

@Composable
private fun TopSquareButton(
    icon: ImageVector,
    desc: String,
    enabled: Boolean = true,
    tint: Color = PixColors.TextPrimary,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .background(PixColors.Void, RectangleShape)
            .border(
                width = 0.75.dp,
                color = if (enabled) PixColors.Hairline else PixColors.HairlineSubtle,
                shape = RectangleShape
            )
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (enabled) tint else PixColors.TextTertiary.copy(alpha = 0.45f),
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun FiltersPanel(
    editState: EditState,
    selectedCategory: FilterCategory,
    thumbnails: Map<String, Bitmap>,
    showIntensity: Boolean,
    feedback: AsmrFeedbackEngine,
    onSelectCategory: (FilterCategory) -> Unit,
    onSelectFilter: (String, Float) -> Unit,
    onStrengthChange: (Float) -> Unit,
    onCommit: () -> Unit
) {
    val accent = LocalPixAccent.current
    val activePreset = CameraFilters.findById(editState.filterId)
    val categoryPresets = remember(selectedCategory) { CameraFilters.byCategory(selectedCategory) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 6-category strip: CÂMERAS · RETRATO · CINEMA · VINTAGE · SÉPIA · P&B
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(FilterCategory.entries) { cat ->
                val hasSelected = CameraFilters.byCategory(cat).any { it.id == editState.filterId && it.id != "none" }
                StudioTextTab(
                    label = cat.label,
                    active = cat == selectedCategory,
                    hasIndicator = hasSelected,
                    onClick = { onSelectCategory(cat) }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categoryPresets, key = { it.id }) { preset ->
                val selected = editState.filterId == preset.id
                val thumb = thumbnails[preset.id]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(68.dp)
                        .clickable { onSelectFilter(preset.id, preset.defaultStrength) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .background(PixColors.Card, RectangleShape)
                            .border(
                                width = if (selected) 1.5.dp else 0.75.dp,
                                color = if (selected) accent.foreground else PixColors.HairlineSubtle,
                                shape = RectangleShape
                            )
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = preset.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (preset.badge != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .background(PixColors.Void.copy(alpha = 0.85f), RectangleShape)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = preset.badge,
                                    color = if (selected) accent.foreground else PixColors.TextSecondary,
                                    fontFamily = PixUiFont,
                                    fontSize = 6.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = preset.name,
                        color = if (selected) Color.White else PixColors.TextTertiary,
                        fontFamily = PixUiFont,
                        fontSize = 6.5.sp,
                        maxLines = 1
                    )
                }
            }
        }

        if (showIntensity && activePreset.id != "none") {
            AnalogDialSlider(
                label = activePreset.name,
                value = editState.filterStrength,
                min = 0f,
                max = 1f,
                defaultValue = activePreset.defaultStrength,
                feedback = feedback,
                onValueChangeFinished = onCommit,
                onValueChange = onStrengthChange
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (activePreset.id == "none") {
                        "${categoryPresets.size} FILTROS · TOQUE PARA INTENSIDADE"
                    } else {
                        "${activePreset.name.uppercase()} · ${activePreset.subtitle.uppercase()}"
                    },
                    color = PixColors.TextTertiary,
                    fontFamily = PixUiFont,
                    fontSize = 6.5.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AdjustPanel(
    editState: EditState,
    selectedCategory: AdjustCategory,
    selectedTool: AdjustTool,
    feedback: AsmrFeedbackEngine,
    onAutoEnhance: () -> Unit,
    onSelectCategory: (AdjustCategory) -> Unit,
    onSelectTool: (AdjustTool) -> Unit,
    onValueChange: (AdjustTool, Float) -> Unit,
    onCommit: () -> Unit
) {
    val accent = LocalPixAccent.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdjustCategory.entries.forEach { cat ->
                    val modified = cat.tools().any { abs(it.get(editState) - it.defaultValue) > 0.005f }
                    StudioTextTab(
                        label = cat.label,
                        active = cat == selectedCategory,
                        hasIndicator = modified,
                        onClick = { onSelectCategory(cat) }
                    )
                }
            }

            Text(
                text = "AUTO",
                color = accent.foreground,
                fontFamily = PixUiFont,
                fontSize = 8.sp,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .clickable { onAutoEnhance() }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            )
        }

        HorizontalDivider(thickness = 0.5.dp, color = PixColors.HairlineSubtle)

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            items(selectedCategory.tools(), key = { it.id }) { tool ->
                val selected = tool == selectedTool
                val modified = abs(tool.get(editState) - tool.defaultValue) > 0.005f
                StudioTextTab(
                    label = tool.label,
                    active = selected,
                    hasIndicator = modified,
                    onClick = { onSelectTool(tool) }
                )
            }
        }

        AnalogDialSlider(
            label = selectedTool.label,
            value = selectedTool.get(editState),
            min = selectedTool.min,
            max = selectedTool.max,
            defaultValue = selectedTool.defaultValue,
            feedback = feedback,
            onValueChangeFinished = onCommit,
            onValueChange = { onValueChange(selectedTool, it) }
        )
    }
}

@Composable
private fun HslPanel(
    editState: EditState,
    selectedBand: Int,
    selectedAxis: Int,
    feedback: AsmrFeedbackEngine,
    onSelectBand: (Int) -> Unit,
    onSelectAxis: (Int) -> Unit,
    onUpdateChannel: (Int, HslChannel) -> Unit,
    onCommit: () -> Unit
) {
    val accent = LocalPixAccent.current
    val channels = editState.normalizedHsl()
    val ch = channels[selectedBand]
    val bandColor = Color(HslBand.COLORS[selectedBand])

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HslBand.COLORS.forEachIndexed { idx, hex ->
                val selected = idx == selectedBand
                val modified = !channels[idx].isNeutral()
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onSelectBand(idx) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 28.dp else 22.dp)
                            .background(Color(hex), RectangleShape)
                            .border(
                                width = if (selected) 1.5.dp else 0.5.dp,
                                color = if (selected) Color.White else PixColors.Hairline,
                                shape = RectangleShape
                            )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(1.5.dp)
                            .background(if (modified) accent.foreground else Color.Transparent)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf("Matiz", "Sat", "Lum").forEachIndexed { idx, name ->
                StudioTextTab(
                    label = name,
                    active = selectedAxis == idx,
                    accentColor = bandColor,
                    onClick = { onSelectAxis(idx) }
                )
            }
        }

        val (axisLabel, axisVal) = when (selectedAxis) {
            0 -> "${HslBand.NAMES[selectedBand]} · Matiz" to ch.hue
            1 -> "${HslBand.NAMES[selectedBand]} · Sat" to ch.saturation
            else -> "${HslBand.NAMES[selectedBand]} · Lum" to ch.luminance
        }
        AnalogDialSlider(
            label = axisLabel,
            value = axisVal,
            min = -1f,
            max = 1f,
            defaultValue = 0f,
            accentColor = bandColor,
            feedback = feedback,
            onValueChangeFinished = onCommit,
            onValueChange = { v ->
                val next = when (selectedAxis) {
                    0 -> ch.copy(hue = v)
                    1 -> ch.copy(saturation = v)
                    else -> ch.copy(luminance = v)
                }
                onUpdateChannel(selectedBand, next)
            }
        )
    }
}

@Composable
private fun OpticsPanel(
    editState: EditState,
    detectedExifDateMillis: Long?,
    subTab: OpticsSubTab,
    feedback: AsmrFeedbackEngine,
    onSelectSubTab: (OpticsSubTab) -> Unit,
    onUpdateEdit: ((EditState) -> EditState, Boolean) -> Unit,
    onCommit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            OpticsSubTab.entries.forEach { t ->
                StudioTextTab(
                    label = t.label,
                    active = subTab == t,
                    onClick = { onSelectSubTab(t) }
                )
            }
        }

        when (subTab) {
            OpticsSubTab.BOKEH -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    BokehMode.entries.forEach { mode ->
                        StudioTextTab(
                            label = if (mode == BokehMode.OFF) "Off" else mode.label,
                            active = editState.bokehMode == mode,
                            onClick = {
                                feedback.playPolaroidSnap()
                                onUpdateEdit({
                                    it.copy(
                                        bokehMode = mode,
                                        bokehStrength = if (mode != BokehMode.OFF && it.bokehStrength < 0.1f) 0.50f else it.bokehStrength
                                    )
                                }, true)
                            }
                        )
                    }
                }
                AnalogDialSlider(
                    label = "Abertura",
                    value = editState.bokehStrength,
                    min = 0f,
                    max = 1f,
                    defaultValue = 0f,
                    feedback = feedback,
                    formatValue = { "f/${(1.2f + (1f - it) * 6.8f).let { v -> ((v * 10).roundToInt() / 10f) }}" },
                    onValueChangeFinished = onCommit,
                    onValueChange = { v ->
                        onUpdateEdit({
                            val m = if (v > 0.02f && it.bokehMode == BokehMode.OFF) BokehMode.RADIAL else it.bokehMode
                            it.copy(bokehMode = m, bokehStrength = v)
                        }, false)
                    }
                )
            }

            OpticsSubTab.FISHEYE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StudioTextTab(
                        label = "Cheia",
                        active = !editState.fisheyeCircular,
                        onClick = {
                            feedback.playPolaroidSnap()
                            onUpdateEdit({ it.copy(fisheyeCircular = false) }, true)
                        }
                    )
                    StudioTextTab(
                        label = "Circular",
                        active = editState.fisheyeCircular,
                        onClick = {
                            feedback.playPolaroidSnap()
                            onUpdateEdit({
                                it.copy(
                                    fisheyeCircular = true,
                                    fisheyeStrength = it.fisheyeStrength.coerceAtLeast(0.55f)
                                )
                            }, true)
                        }
                    )
                }

                FisheyeTrackball3D(
                    centerX = editState.fisheyeCenterX,
                    centerY = editState.fisheyeCenterY,
                    feedback = feedback,
                    onCenterChanged = { nx, ny ->
                        onUpdateEdit({ it.copy(fisheyeCenterX = nx, fisheyeCenterY = ny) }, false)
                    },
                    onCenterReset = {
                        onUpdateEdit({ it.copy(fisheyeCenterX = 0.5f, fisheyeCenterY = 0.5f) }, true)
                    },
                    onCommit = onCommit
                )

                AnalogDialSlider(
                    label = "Distorção",
                    value = editState.fisheyeStrength,
                    min = 0f,
                    max = 1f,
                    defaultValue = 0f,
                    feedback = feedback,
                    onValueChangeFinished = onCommit,
                    onValueChange = { v -> onUpdateEdit({ it.copy(fisheyeStrength = v) }, false) }
                )
            }

            OpticsSubTab.CROP -> {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        TopSquareButton(Icons.Rounded.Rotate90DegreesCw, "Girar 90°") {
                            feedback.playPolaroidSnap()
                            onUpdateEdit({ it.copy(rotationQuarterTurns = (it.rotationQuarterTurns + 1) % 4) }, true)
                        }
                    }
                    item {
                        TopSquareButton(Icons.Rounded.Flip, "Espelhar") {
                            feedback.playPolaroidSnap()
                            onUpdateEdit({ it.copy(flipHorizontal = !it.flipHorizontal) }, true)
                        }
                    }
                    items(CropAspect.entries) { aspect ->
                        val selected = editState.aspectRatio == aspect
                        val accent = LocalPixAccent.current
                        Column(
                            modifier = Modifier
                                .background(PixColors.Void, RectangleShape)
                                .border(
                                    width = if (selected) 1.dp else 0.75.dp,
                                    color = if (selected) accent.foreground else PixColors.HairlineSubtle,
                                    shape = RectangleShape
                                )
                                .clickable {
                                    feedback.playUiPop()
                                    onUpdateEdit({ it.copy(aspectRatio = aspect) }, true)
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = aspect.label.uppercase(),
                                color = if (selected) Color.White else PixColors.TextSecondary,
                                fontFamily = PixUiFont,
                                fontSize = 7.5.sp,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = aspect.subtitle,
                                color = PixColors.TextTertiary,
                                fontFamily = PixUiFont,
                                fontSize = 6.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
                AnalogDialSlider(
                    label = "Horizonte",
                    value = editState.straightenDegrees,
                    min = -25f,
                    max = 25f,
                    defaultValue = 0f,
                    feedback = feedback,
                    formatValue = { "${it.roundToInt()}°" },
                    onValueChangeFinished = onCommit,
                    onValueChange = { v -> onUpdateEdit({ it.copy(straightenDegrees = v) }, false) }
                )
            }

            OpticsSubTab.DATE -> {
                DateStampPanel(
                    config = editState.dateStamp,
                    detectedExifDateMillis = detectedExifDateMillis,
                    feedback = feedback,
                    onChange = { next, commit ->
                        onUpdateEdit({ it.copy(dateStamp = next) }, commit)
                    },
                    onCommit = onCommit
                )
            }
        }
    }
}

@Composable
private fun DateStampPanel(
    config: DateStampConfig,
    detectedExifDateMillis: Long?,
    feedback: AsmrFeedbackEngine,
    onChange: (DateStampConfig, Boolean) -> Unit,
    onCommit: () -> Unit
) {
    val accent = LocalPixAccent.current
    var showCustomDateDialog by remember { mutableStateOf(false) }
    val activeDateMs = if (config.dateMillis > 0L) config.dateMillis else (detectedExifDateMillis ?: System.currentTimeMillis())
    val dayMs = 24L * 60L * 60L * 1000L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(if (config.enabled) accent.fill else PixColors.Void, RectangleShape)
                    .border(0.75.dp, if (config.enabled) accent.foreground else PixColors.Hairline, RectangleShape)
                    .clickable {
                        feedback.playPolaroidSnap()
                        onChange(
                            config.copy(
                                enabled = !config.enabled,
                                dateMillis = activeDateMs,
                                isExifDate = config.isExifDate || (config.dateMillis == 0L && detectedExifDateMillis != null)
                            ),
                            true
                        )
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (config.enabled) "DATA ON" else "DATA OFF",
                    color = if (config.enabled) accent.onFill else PixColors.TextSecondary,
                    fontFamily = PixUiFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "−1D",
                    color = PixColors.TextSecondary,
                    fontFamily = PixUiFont,
                    fontSize = 10.sp,
                    modifier = Modifier.clickable {
                        feedback.playUiPop()
                        onChange(config.copy(dateMillis = activeDateMs - dayMs, isExifDate = false), true)
                    }.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                Box(
                    modifier = Modifier
                        .border(0.75.dp, PixColors.Hairline, RectangleShape)
                        .clickable { showCustomDateDialog = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = DateStampRenderer.formatBrFull(activeDateMs) + if (config.isExifDate) " · EXIF" else "",
                        color = PixColors.TextPrimary,
                        fontFamily = PixUiFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp
                    )
                }
                Text(
                    text = "+1D",
                    color = PixColors.TextSecondary,
                    fontFamily = PixUiFont,
                    fontSize = 10.sp,
                    modifier = Modifier.clickable {
                        feedback.playUiPop()
                        onChange(config.copy(dateMillis = activeDateMs + dayMs, isExifDate = false), true)
                    }.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(DateStampFormat.entries) { fmt ->
                StudioTextTab(
                    label = fmt.label,
                    active = config.format == fmt,
                    onClick = {
                        feedback.playUiPop()
                        onChange(config.copy(enabled = true, format = fmt, dateMillis = activeDateMs), true)
                    }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(DateStampFont.entries) { f ->
                StudioTextTab(
                    label = f.label,
                    active = config.font == f,
                    onClick = {
                        feedback.playUiPop()
                        onChange(config.copy(enabled = true, font = f, dateMillis = activeDateMs), true)
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                DateStampColors.PRESETS.forEach { (argb, _) ->
                    val sel = config.colorArgb == argb
                    Box(
                        modifier = Modifier
                            .size(if (sel) 22.dp else 18.dp)
                            .background(Color(argb), RectangleShape)
                            .border(
                                width = if (sel) 1.5.dp else 0.75.dp,
                                color = if (sel) Color.White else PixColors.Hairline,
                                shape = RectangleShape
                            )
                            .clickable {
                                feedback.playUiPop()
                                onChange(config.copy(enabled = true, colorArgb = argb, dateMillis = activeDateMs), true)
                            }
                    )
                }
            }
            Text(
                text = if (config.showGlow) "BRILHO ON" else "BRILHO OFF",
                color = if (config.showGlow) accent.foreground else PixColors.TextTertiary,
                fontFamily = PixUiFont,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                modifier = Modifier.clickable {
                    feedback.playUiPop()
                    onChange(config.copy(enabled = true, showGlow = !config.showGlow, dateMillis = activeDateMs), true)
                }
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(DateStampPosition.entries) { pos ->
                StudioTextTab(
                    label = pos.label,
                    active = config.position == pos,
                    onClick = {
                        feedback.playUiPop()
                        onChange(config.copy(enabled = true, position = pos, dateMillis = activeDateMs), true)
                    }
                )
            }
        }

        AnalogDialSlider(
            label = "Tamanho",
            value = config.scale,
            min = 0.6f,
            max = 1.6f,
            defaultValue = 1.0f,
            feedback = feedback,
            formatValue = { "${(it * 100).roundToInt()}%" },
            onValueChangeFinished = onCommit,
            onValueChange = { s -> onChange(config.copy(enabled = true, scale = s, dateMillis = activeDateMs), false) }
        )
    }

    if (showCustomDateDialog) {
        var text by remember { mutableStateOf(DateStampRenderer.formatBrFull(activeDateMs)) }
        var hasErr by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showCustomDateDialog = false },
            shape = RectangleShape,
            containerColor = PixColors.CardElevated,
            title = { Text("DATA (DD/MM/AAAA)", color = PixColors.TextPrimary, fontFamily = PixUiFont, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it; hasErr = false },
                        singleLine = true,
                        isError = hasErr,
                        label = { Text("Ex: 28/12/2026", fontFamily = PixUiFont, fontSize = 11.sp) },
                        shape = RectangleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.foreground,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    if (detectedExifDateMillis != null) {
                        Text(
                            text = "Usar data EXIF (${DateStampRenderer.formatBrFull(detectedExifDateMillis)})",
                            color = accent.foreground,
                            fontFamily = PixUiFont,
                            fontSize = 11.sp,
                            modifier = Modifier.clickable {
                                onChange(config.copy(enabled = true, dateMillis = detectedExifDateMillis, isExifDate = true), true)
                                showCustomDateDialog = false
                            }
                        )
                    }
                    if (hasErr) {
                        Text("Use o formato DD/MM/AAAA.", color = PixColors.Danger, fontFamily = PixUiFont, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = DateStampRenderer.parseBrDate(text)
                    if (parsed != null) {
                        onChange(config.copy(enabled = true, dateMillis = parsed, isExifDate = false), true)
                        showCustomDateDialog = false
                    } else {
                        hasErr = true
                    }
                }) {
                    Text("APLICAR", color = accent.foreground, fontFamily = PixUiFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDateDialog = false }) {
                    Text("CANCELAR", color = PixColors.TextSecondary, fontFamily = PixUiFont, fontSize = 12.sp)
                }
            }
        )
    }
}

@Composable
private fun EditHistorySheet(
    history: List<EditHistoryEntry>,
    onToggle: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalPixAccent.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(PixColors.CardElevated, RectangleShape)
                .border(0.75.dp, PixColors.Hairline, RectangleShape)
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "HISTÓRICO DE EDIÇÕES (${history.size})",
                    color = PixColors.TextPrimary,
                    fontFamily = PixUiFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (history.isNotEmpty()) {
                        Text(
                            text = "LIMPAR",
                            color = PixColors.Danger,
                            fontFamily = PixUiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            modifier = Modifier.clickable { onClearAll() }
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar",
                        tint = PixColors.TextSecondary,
                        modifier = Modifier.size(20.dp).clickable { onDismiss() }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Toque em qualquer passo para ativar/desativar individualmente.",
                color = PixColors.TextSecondary,
                fontFamily = PixUiFont,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

            if (history.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Nenhuma modificação registrada ainda.",
                        color = PixColors.TextTertiary,
                        fontFamily = PixUiFont,
                        fontSize = 12.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(history.asReversed(), key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (entry.enabled) PixColors.Void else PixColors.Card, RectangleShape)
                                .border(
                                    0.5.dp,
                                    if (entry.enabled) PixColors.Hairline else PixColors.HairlineSubtle,
                                    RectangleShape
                                )
                                .clickable { onToggle(entry.id) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(if (entry.enabled) accent.fill else PixColors.CardElevated, RectangleShape)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (entry.enabled) "ON" else "OFF",
                                        color = if (entry.enabled) accent.onFill else PixColors.TextTertiary,
                                        fontFamily = PixUiFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                                Column {
                                    Text(
                                        text = entry.label,
                                        color = if (entry.enabled) PixColors.TextPrimary else PixColors.TextTertiary,
                                        fontFamily = PixUiFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = entry.category.uppercase(),
                                        color = PixColors.TextTertiary,
                                        fontFamily = PixUiFont,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Excluir passo",
                                tint = PixColors.TextTertiary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onDelete(entry.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipesPanel(
    recipes: List<Recipe>,
    folders: List<String>,
    activeFolder: String,
    thumbnails: Map<String, Bitmap>,
    feedback: AsmrFeedbackEngine,
    onSelectFolder: (String) -> Unit,
    onApply: (Recipe) -> Unit,
    onDelete: (String) -> Unit,
    onOpenSaveDialog: () -> Unit,
    onOpenImportDialog: () -> Unit,
    onOpenCreateFolderDialog: () -> Unit
) {
    val accent = LocalPixAccent.current
    val context = LocalContext.current
    val visibleRecipes = remember(recipes, activeFolder) {
        if (activeFolder == "TODAS") recipes
        else recipes.filter { it.folder.equals(activeFolder, ignoreCase = true) }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Folder filter tabs + create folder action
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                StudioTextTab(
                    label = "Todas",
                    active = activeFolder == "TODAS",
                    onClick = { onSelectFolder("TODAS") }
                )
            }
            items(folders, key = { it }) { folder ->
                StudioTextTab(
                    label = folder,
                    active = activeFolder.equals(folder, ignoreCase = true),
                    onClick = { onSelectFolder(folder) }
                )
            }
            item {
                Text(
                    text = "+ PASTA",
                    color = accent.foreground,
                    fontFamily = PixUiFont,
                    fontSize = 7.sp,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier
                        .clickable {
                            feedback.playUiPop()
                            onOpenCreateFolderDialog()
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }

        // Save / Import compact buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(accent.fill, RectangleShape)
                    .clickable {
                        feedback.playUiPop()
                        onOpenSaveDialog()
                    }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = accent.onFill, modifier = Modifier.size(13.dp))
                    Text("SALVAR RECEITA", color = accent.onFill, fontFamily = PixUiFont, fontSize = 7.sp)
                }
            }

            Box(
                modifier = Modifier
                    .background(PixColors.Void, RectangleShape)
                    .border(0.75.dp, PixColors.Hairline, RectangleShape)
                    .clickable {
                        feedback.playUiPop()
                        onOpenImportDialog()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("IMPORTAR", color = PixColors.TextPrimary, fontFamily = PixUiFont, fontSize = 7.sp)
            }
        }

        // Recipe cards with live rendered thumbnail preview
        if (visibleRecipes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp)
                    .border(0.75.dp, PixColors.HairlineSubtle, RectangleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "NENHUMA RECEITA NESTA PASTA",
                    color = PixColors.TextTertiary,
                    fontFamily = PixUiFont,
                    fontSize = 7.sp
                )
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visibleRecipes, key = { it.id }) { recipe ->
                    val filterName = CameraFilters.findById(recipe.editState.filterId).name
                    val thumb = thumbnails[recipe.id]
                    Column(
                        modifier = Modifier
                            .width(118.dp)
                            .background(PixColors.Void, RectangleShape)
                            .border(0.75.dp, PixColors.HairlineSubtle, RectangleShape)
                            .clickable { onApply(recipe) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp)
                                .background(PixColors.Card, RectangleShape)
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb.asImageBitmap(),
                                    contentDescription = recipe.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .background(PixColors.Void.copy(alpha = 0.78f), RectangleShape)
                                    .padding(horizontal = 4.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copiar código",
                                    tint = PixColors.TextSecondary,
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clickable {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("PIX Recipe", recipe.encodeToShareCode()))
                                            feedback.playPolaroidSnap()
                                        }
                                )
                                if (!recipe.isBuiltIn) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remover",
                                        tint = PixColors.Danger,
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clickable { onDelete(recipe.id) }
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .background(PixColors.Void.copy(alpha = 0.78f), RectangleShape)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = recipe.folder.uppercase(),
                                    color = accent.foreground,
                                    fontFamily = PixUiFont,
                                    fontSize = 5.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)) {
                            Text(
                                text = recipe.name,
                                color = PixColors.TextPrimary,
                                fontFamily = PixUiFont,
                                fontSize = 7.5.sp,
                                maxLines = 1
                            )
                            Text(
                                text = filterName,
                                color = PixColors.TextTertiary,
                                fontFamily = PixUiFont,
                                fontSize = 6.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateFolderDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    val accent = LocalPixAccent.current
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = PixColors.CardElevated,
        title = { Text("NOVA PASTA", color = PixColors.TextPrimary, fontFamily = PixUiFont, fontSize = 11.sp) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome da pasta", fontFamily = PixUiFont, fontSize = 8.sp) },
                singleLine = true,
                shape = RectangleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent.foreground,
                    focusedLabelColor = accent.foreground,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onCreate(name) }) {
                Text("CRIAR", color = accent.foreground, fontFamily = PixUiFont, fontSize = 9.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = PixColors.TextSecondary, fontFamily = PixUiFont, fontSize = 9.sp)
            }
        }
    )
}

@Composable
private fun SaveRecipeDialog(
    folders: List<String>,
    initialFolder: String,
    onDismiss: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val accent = LocalPixAccent.current
    var name by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("Autoral") }
    var selectedFolder by remember { mutableStateOf(initialFolder) }
    var showNewFolderField by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = PixColors.CardElevated,
        title = { Text("NOVA RECEITA", color = PixColors.TextPrimary, fontFamily = PixUiFont, fontSize = 11.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Salva filtro, ajustes, HSL, bokeh e fisheye.",
                    color = PixColors.TextSecondary,
                    fontFamily = PixUiFont,
                    fontSize = 8.sp
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome", fontFamily = PixUiFont, fontSize = 8.sp) },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent.foreground,
                        focusedLabelColor = accent.foreground,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("Estilo", fontFamily = PixUiFont, fontSize = 8.sp) },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent.foreground,
                        focusedLabelColor = accent.foreground,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                Text(
                    "PASTA",
                    color = PixColors.TextSecondary,
                    fontFamily = PixUiFont,
                    fontSize = 7.sp,
                    letterSpacing = 0.8.sp
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(folders, key = { it }) { folder ->
                        val active = selectedFolder.equals(folder, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .background(if (active) accent.fill else PixColors.Void, RectangleShape)
                                .border(
                                    0.75.dp,
                                    if (active) accent.foreground else PixColors.Hairline,
                                    RectangleShape
                                )
                                .clickable { selectedFolder = folder }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = folder.uppercase(),
                                color = if (active) accent.onFill else PixColors.TextSecondary,
                                fontFamily = PixUiFont,
                                fontSize = 7.sp
                            )
                        }
                    }
                    item {
                        Text(
                            text = "+ NOVA",
                            color = accent.foreground,
                            fontFamily = PixUiFont,
                            fontSize = 7.sp,
                            modifier = Modifier
                                .clickable { showNewFolderField = !showNewFolderField }
                                .padding(horizontal = 4.dp, vertical = 5.dp)
                        )
                    }
                }
                if (showNewFolderField) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        label = { Text("Nova pasta", fontFamily = PixUiFont, fontSize = 8.sp) },
                        singleLine = true,
                        shape = RectangleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.foreground,
                            focusedLabelColor = accent.foreground,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        val finalFolder = if (showNewFolderField && newFolderName.isNotBlank()) {
                            onCreateFolder(newFolderName.trim())
                            newFolderName.trim()
                        } else selectedFolder
                        onSave(name, tag, finalFolder)
                    }
                }
            ) {
                Text("SALVAR", color = accent.foreground, fontFamily = PixUiFont, fontSize = 9.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = PixColors.TextSecondary, fontFamily = PixUiFont, fontSize = 9.sp)
            }
        }
    )
}

@Composable
private fun ImportRecipeDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Boolean
) {
    val accent = LocalPixAccent.current
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = PixColors.CardElevated,
        title = { Text("IMPORTAR", color = PixColors.TextPrimary, fontFamily = PixUiFont, fontSize = 11.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        error = false
                    },
                    label = { Text("Código PIX1:...", fontFamily = PixUiFont, fontSize = 8.sp) },
                    isError = error,
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent.foreground,
                        focusedLabelColor = accent.foreground,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                if (error) {
                    Text("Código inválido.", color = PixColors.Danger, fontFamily = PixUiFont, fontSize = 8.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (!onImport(code)) error = true }) {
                Text("IMPORTAR", color = accent.foreground, fontFamily = PixUiFont, fontSize = 9.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = PixColors.TextSecondary, fontFamily = PixUiFont, fontSize = 9.sp)
            }
        }
    )
}
