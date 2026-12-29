package com.pix.studio.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.collage.CollageRenderer
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.model.CaptionFontStyle
import com.pix.studio.model.CollageAspect
import com.pix.studio.model.CollageLayoutMode
import com.pix.studio.model.CollageState
import com.pix.studio.model.FrameCategory
import com.pix.studio.model.FrameStyle
import com.pix.studio.model.StudioPalette
import com.pix.studio.ui.components.AnalogDialSlider
import com.pix.studio.ui.components.PixConfirmDialog
import com.pix.studio.ui.components.StudioColorEditor
import com.pix.studio.ui.components.StudioTextTab
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.PixColors
import com.pix.studio.ui.theme.PixUiFont
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class CollageTab(val label: String, val icon: ImageVector) {
    FRAMES("Molduras", Icons.Rounded.CropPortrait),
    ADJUST("Ajustar", Icons.Rounded.RotateRight),
    COLORS("Cores", Icons.Rounded.Palette),
    CAPTION("Legenda", Icons.Rounded.TextFields),
    LAYOUT("Layout", Icons.Rounded.GridView)
}

private enum class CollageAdjustSubTab(val label: String) {
    ROTATION("Rotação"),
    FRAMING("Enquadrar foto")
}

private enum class CollageColorSubTab(val label: String) {
    BORDER("Borda"),
    BACKGROUND("Fundo")
}

@Composable
fun CollageScreen(
    collageState: CollageState,
    extractedColors: List<Int>,
    isExporting: Boolean,
    renderer: CollageRenderer,
    feedback: AsmrFeedbackEngine,
    harmoniousColors: List<Int> = emptyList(),
    onBack: () -> Unit,
    onAddPhotos: () -> Unit,
    onSelectItem: (String?) -> Unit,
    onTransformItem: (String, Float, Float, Float, Float) -> Unit,
    onSetRotation: (Float) -> Unit,
    onAdjustPhotoFraming: (Float, Float, Float) -> Unit,
    onSetPhotoZoom: (Float) -> Unit,
    onResetPhotoFraming: () -> Unit,
    onSetFrameStyle: (FrameStyle) -> Unit,
    onSetBorderColor: (Int) -> Unit,
    onSetCaption: (String, CaptionFontStyle?) -> Unit,
    onToggleShadow: () -> Unit,
    onRemoveSelected: () -> Unit,
    onSetBackgroundColor: (Int) -> Unit,
    onSetAspect: (CollageAspect) -> Unit,
    onSetLayout: (CollageLayoutMode) -> Unit,
    onExport: (Boolean) -> Unit,
    onShare: () -> Unit = { onExport(true) },
    onEditSelectedPhoto: (String) -> Unit = {}
) {
    val accent = LocalPixAccent.current
    var activeTab by remember { mutableStateOf(CollageTab.FRAMES) }
    var activeFrameCategory by remember { mutableStateOf(FrameCategory.POLAROID_REAL) }
    var adjustSubTab by remember { mutableStateOf(CollageAdjustSubTab.ROTATION) }
    var colorSubTab by remember { mutableStateOf(CollageColorSubTab.BORDER) }
    var framingGestureMode by remember { mutableStateOf(false) }
    var showRemoveConfirm by remember { mutableStateOf(false) }

    BackHandler {
        when {
            framingGestureMode -> framingGestureMode = false
            activeTab != CollageTab.FRAMES -> activeTab = CollageTab.FRAMES
            else -> onBack()
        }
    }

    // Rotation assistant snapping state
    var rawGestureAngle by remember(collageState.selectedItemId) { mutableFloatStateOf(0f) }
    var isSnappedToCardinal by remember { mutableStateOf(false) }
    var showAngleBadge by remember { mutableStateOf(false) }

    val selectedItem = collageState.items.firstOrNull { it.id == collageState.selectedItemId }
        ?: collageState.items.lastOrNull()

    val snapAngles = remember { floatArrayOf(-180f, -90f, -45f, 0f, 45f, 90f, 180f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PixColors.Void)
    ) {
        // --- Top Straight-Line Bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallSquareIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", onBack)
                SmallSquareIcon(Icons.Rounded.AddPhotoAlternate, "Adicionar fotos", onAddPhotos)
                if (selectedItem != null) {
                    SmallSquareIcon(
                        icon = Icons.Rounded.Tune,
                        desc = "Editar foto",
                        tint = accent.foreground,
                        onClick = { onEditSelectedPhoto(selectedItem.id) }
                    )
                    SmallSquareIcon(
                        icon = Icons.Rounded.DeleteOutline,
                        desc = "Remover foto",
                        tint = PixColors.Danger,
                        onClick = { showRemoveConfirm = true }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Instagram-friendly aspect ratio quick cycle
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .background(PixColors.Void, RectangleShape)
                        .border(0.75.dp, PixColors.Hairline, RectangleShape)
                        .clickable {
                            val list = CollageAspect.entries
                            val next = list[(list.indexOf(collageState.aspect) + 1) % list.size]
                            onSetAspect(next)
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = collageState.aspect.label.uppercase(),
                        color = PixColors.TextPrimary,
                        fontFamily = PixUiFont,
                        fontSize = 8.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(PixColors.Void, RectangleShape)
                        .border(
                            width = 0.75.dp,
                            color = if (collageState.items.isNotEmpty() && !isExporting) PixColors.Hairline else PixColors.HairlineSubtle,
                            shape = RectangleShape
                        )
                        .clickable(enabled = collageState.items.isNotEmpty() && !isExporting) { onShare() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Compartilhar colagem",
                        tint = if (collageState.items.isNotEmpty() && !isExporting) PixColors.TextPrimary else PixColors.TextTertiary.copy(alpha = 0.45f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .background(if (collageState.items.isNotEmpty()) accent.fill else PixColors.Card, RectangleShape)
                        .clickable(enabled = collageState.items.isNotEmpty() && !isExporting) { onExport(false) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            color = accent.onFill,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Text(
                            text = "EXPORTAR",
                            color = if (collageState.items.isNotEmpty()) accent.onFill else PixColors.TextTertiary,
                            fontFamily = PixUiFont,
                            fontSize = 8.sp,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }

        // --- Sharp Polaroid Canvas ---
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (collageState.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .background(PixColors.Void, RectangleShape)
                        .border(0.75.dp, PixColors.Hairline, RectangleShape)
                        .clickable { onAddPhotos() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = accent.foreground,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "ADICIONAR FOTOS",
                            color = Color.White,
                            fontFamily = PixUiFont,
                            fontSize = 11.sp,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Polaroids realistas, 2D e 35mm",
                            color = PixColors.TextSecondary,
                            fontFamily = PixUiFont,
                            fontSize = 8.sp
                        )
                    }
                }
            } else {
                val sortedItems = remember(collageState.items) { collageState.items.sortedBy { it.zIndex } }
                val inPhotoFramingMode = activeTab == CollageTab.ADJUST &&
                    adjustSubTab == CollageAdjustSubTab.FRAMING &&
                    framingGestureMode &&
                    selectedItem != null

                Box(
                    modifier = Modifier
                        .aspectRatio(collageState.aspect.ratio, matchHeightConstraintsFirst = true)
                        .background(Color(collageState.backgroundColorArgb), RectangleShape)
                        .border(0.75.dp, PixColors.HairlineSubtle, RectangleShape)
                        .clipToBounds()
                        .pointerInput(sortedItems) {
                            detectTapGestures { tapOffset ->
                                val cw = size.width.toFloat()
                                val ch = size.height.toFloat()
                                val hit = sortedItems.asReversed().firstOrNull { item ->
                                    val dx = tapOffset.x - item.x * cw
                                    val dy = tapOffset.y - item.y * ch
                                    val rad = Math.toRadians(-item.rotationDeg.toDouble())
                                    val lx = (dx * cos(rad) - dy * sin(rad)).toFloat()
                                    val ly = (dx * sin(rad) + dy * cos(rad)).toFloat()
                                    val halfW = (cw * item.scale) / 2f
                                    val halfH = (cw * item.scale / item.frameStyle.cardAspect) / 2f
                                    abs(lx) <= halfW && abs(ly) <= halfH
                                }
                                onSelectItem(hit?.id)
                                if (hit != null) {
                                    rawGestureAngle = hit.rotationDeg
                                    feedback.playPolaroidSnap()
                                }
                            }
                        }
                        .pointerInput(collageState.selectedItemId, inPhotoFramingMode) {
                            detectTransformGestures { _, pan, zoom, rotation ->
                                val target = collageState.items.firstOrNull { it.id == collageState.selectedItemId }
                                    ?: return@detectTransformGestures
                                val cw = size.width.toFloat().coerceAtLeast(1f)
                                val ch = size.height.toFloat().coerceAtLeast(1f)

                                if (inPhotoFramingMode) {
                                    onAdjustPhotoFraming(
                                        (pan.x / cw) * 2.8f,
                                        (pan.y / ch) * 2.8f,
                                        zoom
                                    )
                                } else {
                                    // Smart magnetic rotation snap to 0°, ±45°, ±90°, ±180°
                                    var nextAngle = target.rotationDeg + rotation
                                    if (abs(rotation) > 0.01f) {
                                        showAngleBadge = true
                                        rawGestureAngle = (rawGestureAngle + rotation).let {
                                            ((it + 180f) % 360f + 360f) % 360f - 180f
                                        }
                                        val snap = snapAngles.firstOrNull { abs(rawGestureAngle - it) <= 3.5f }
                                        if (snap != null) {
                                            if (!isSnappedToCardinal) feedback.playDialZero()
                                            isSnappedToCardinal = true
                                            nextAngle = if (snap == -180f) 180f else snap
                                        } else {
                                            isSnappedToCardinal = false
                                            nextAngle = rawGestureAngle
                                        }
                                    }
                                    onTransformItem(target.id, pan.x / cw, pan.y / ch, zoom, nextAngle)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            nc.save()
                            nc.clipRect(0f, 0f, size.width, size.height)
                            sortedItems.forEach { item ->
                                renderer.drawCollageItem(
                                    canvas = nc,
                                    item = item,
                                    canvasW = size.width,
                                    canvasH = size.height,
                                    isSelected = item.id == collageState.selectedItemId
                                )
                            }
                            nc.restore()
                        }

                        // Rotation assistant alignment crosshair when snapped or inside Rotation tab
                        if (selectedItem != null &&
                            ((activeTab == CollageTab.ADJUST && adjustSubTab == CollageAdjustSubTab.ROTATION) || isSnappedToCardinal)
                        ) {
                            val cx = selectedItem.x * size.width
                            val cy = selectedItem.y * size.height
                            val snappedNow = snapAngles.any { abs(selectedItem.rotationDeg - it) < 0.6f }
                            val guideColor = if (snappedNow) accent.foreground.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f)
                            drawLine(guideColor, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1.dp.toPx())
                            drawLine(guideColor, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 1.dp.toPx())
                        }
                    }

                    // Degree badge for Rotation Assistant
                    if (selectedItem != null &&
                        (showAngleBadge || (activeTab == CollageTab.ADJUST && adjustSubTab == CollageAdjustSubTab.ROTATION))
                    ) {
                        val degInt = selectedItem.rotationDeg.roundToInt()
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                                .background(PixColors.Void.copy(alpha = 0.86f), RectangleShape)
                                .border(0.75.dp, accent.foreground, RectangleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${degInt}°",
                                color = Color.White,
                                fontFamily = PixUiFont,
                                fontSize = 9.sp
                            )
                        }
                    }

                    // Photo framing indicator badge
                    if (inPhotoFramingMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                                .background(accent.fill, RectangleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "ARRASTE A FOTO NA MOLDURA",
                                color = accent.onFill,
                                fontFamily = PixUiFont,
                                fontSize = 7.sp
                            )
                        }
                    }
                }
            }
        }

        // --- Straight-Line AMOLED Bottom Dock ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PixColors.Void)
                .navigationBarsPadding()
        ) {
            HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(264.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                    label = "collageTabContent"
                ) { tab ->
                    when (tab) {
                        CollageTab.FRAMES -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(FrameCategory.entries) { cat ->
                                        StudioTextTab(
                                            label = cat.label,
                                            active = activeFrameCategory == cat,
                                            onClick = {
                                                activeFrameCategory = cat
                                                feedback.playUiPop()
                                            }
                                        )
                                    }
                                }

                                val styles = FrameStyle.entries.filter { it.category == activeFrameCategory }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(styles) { style ->
                                        val isActive = selectedItem?.frameStyle == style
                                        FrameStylePreviewCard(
                                            style = style,
                                            active = isActive,
                                            borderColor = selectedItem?.borderColorArgb ?: 0xFFF7F5F0.toInt(),
                                            onClick = { onSetFrameStyle(style) }
                                        )
                                    }
                                }
                            }
                        }

                        CollageTab.ADJUST -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    CollageAdjustSubTab.entries.forEach { st ->
                                        StudioTextTab(
                                            label = st.label,
                                            active = adjustSubTab == st,
                                            onClick = {
                                                adjustSubTab = st
                                                if (st == CollageAdjustSubTab.FRAMING) framingGestureMode = true
                                                feedback.playUiPop()
                                            }
                                        )
                                    }
                                }

                                HorizontalDivider(thickness = 0.5.dp, color = PixColors.HairlineSubtle)

                                if (selectedItem == null) {
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Text(
                                            "SELECIONE UMA FOTO",
                                            color = PixColors.TextTertiary,
                                            fontFamily = PixUiFont,
                                            fontSize = 9.sp
                                        )
                                    }
                                } else if (adjustSubTab == CollageAdjustSubTab.ROTATION) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        listOf(-90f to "-90°", -5f to "-5°", 0f to "0°", 5f to "+5°", 90f to "+90°").forEach { (deg, lbl) ->
                                            val isZero = deg == 0f
                                            Text(
                                                text = lbl,
                                                color = if (isZero) accent.foreground else PixColors.TextSecondary,
                                                fontFamily = PixUiFont,
                                                fontSize = 9.sp,
                                                modifier = Modifier
                                                    .clickable {
                                                        val target = if (isZero) 0f else selectedItem.rotationDeg + deg
                                                        rawGestureAngle = target
                                                        showAngleBadge = true
                                                        feedback.playDialZero()
                                                        onSetRotation(target)
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    AnalogDialSlider(
                                        label = "Ângulo preciso",
                                        value = selectedItem.rotationDeg.coerceIn(-45f, 45f),
                                        min = -45f,
                                        max = 45f,
                                        defaultValue = 0f,
                                        feedback = feedback,
                                        formatValue = { "${it.roundToInt()}°" },
                                        onValueChange = { deg ->
                                            rawGestureAngle = deg
                                            showAngleBadge = true
                                            onSetRotation(deg)
                                        }
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StudioTextTab(
                                            label = if (framingGestureMode) "Toque: Foto na moldura" else "Toque: Mover card",
                                            active = framingGestureMode,
                                            onClick = {
                                                framingGestureMode = !framingGestureMode
                                                feedback.playUiPop()
                                            }
                                        )
                                        Text(
                                            text = "RESET",
                                            color = accent.foreground,
                                            fontFamily = PixUiFont,
                                            fontSize = 8.sp,
                                            modifier = Modifier
                                                .clickable { onResetPhotoFraming() }
                                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                        )
                                    }

                                    AnalogDialSlider(
                                        label = "Zoom na moldura",
                                        value = selectedItem.photoZoom,
                                        min = 1f,
                                        max = 3f,
                                        defaultValue = 1f,
                                        feedback = feedback,
                                        formatValue = { "${((it * 10f).roundToInt() / 10f)}x" },
                                        onValueChange = { z -> onSetPhotoZoom(z) }
                                    )
                                }
                            }
                        }

                        CollageTab.COLORS -> {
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        CollageColorSubTab.entries.forEach { st ->
                                            StudioTextTab(
                                                label = st.label,
                                                active = colorSubTab == st,
                                                onClick = {
                                                    colorSubTab = st
                                                    feedback.playUiPop()
                                                }
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (selectedItem?.showShadow != false) "SOMBRA ON" else "SOMBRA OFF",
                                        color = if (selectedItem?.showShadow != false) accent.foreground else PixColors.TextTertiary,
                                        fontFamily = PixUiFont,
                                        fontSize = 7.sp,
                                        modifier = Modifier
                                            .clickable { onToggleShadow() }
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                    )
                                }

                                if (colorSubTab == CollageColorSubTab.BORDER) {
                                    if (selectedItem != null && selectedItem.frameStyle.editableBorderColor) {
                                        StudioColorEditor(
                                            title = "Borda · ${selectedItem.frameStyle.label}",
                                            selectedColorArgb = selectedItem.borderColorArgb,
                                            studioSwatches = StudioPalette.FRAME_SWATCHES,
                                            extractedColors = extractedColors,
                                            harmoniousColors = harmoniousColors,
                                            feedback = feedback,
                                            onColorSelected = onSetBorderColor
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(0.75.dp, PixColors.HairlineSubtle, RectangleShape)
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = "Molduras realistas preservam a textura do papel. Selecione uma Polaroid 2D ou Clássica para editar a cor da borda.",
                                                color = PixColors.TextSecondary,
                                                fontFamily = PixUiFont,
                                                fontSize = 8.sp
                                            )
                                        }
                                    }
                                } else {
                                    // Full HSV color picker for ANY collage background color
                                    StudioColorEditor(
                                        title = "Fundo da colagem",
                                        selectedColorArgb = collageState.backgroundColorArgb,
                                        studioSwatches = StudioPalette.CANVAS_BACKGROUNDS,
                                        extractedColors = extractedColors,
                                        harmoniousColors = harmoniousColors,
                                        feedback = feedback,
                                        onColorSelected = onSetBackgroundColor
                                    )
                                }
                            }
                        }

                        CollageTab.CAPTION -> {
                            val todayStamp = remember {
                                SimpleDateFormat("dd.MM.yy", Locale.getDefault()).format(Date())
                            }
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = selectedItem?.caption ?: "",
                                    onValueChange = { onSetCaption(it, null) },
                                    label = { Text("Legenda na borda", fontFamily = PixUiFont, fontSize = 9.sp) },
                                    singleLine = true,
                                    enabled = selectedItem != null,
                                    shape = RectangleShape,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = accent.foreground,
                                        focusedLabelColor = accent.foreground,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    item {
                                        StudioTextTab(
                                            label = todayStamp,
                                            active = selectedItem?.caption == todayStamp,
                                            onClick = {
                                                feedback.playPolaroidSnap()
                                                onSetCaption(todayStamp, CaptionFontStyle.MONO)
                                            }
                                        )
                                    }
                                    items(CaptionFontStyle.entries) { font ->
                                        StudioTextTab(
                                            label = font.label,
                                            active = selectedItem?.captionFont == font,
                                            onClick = {
                                                feedback.playUiPop()
                                                onSetCaption(selectedItem?.caption ?: "", font)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        CollageTab.LAYOUT -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "TAMANHO (INSTAGRAM)",
                                    color = PixColors.TextSecondary,
                                    fontFamily = PixUiFont,
                                    fontSize = 8.sp,
                                    letterSpacing = 1.sp
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(CollageAspect.entries) { aspect ->
                                        val selected = collageState.aspect == aspect
                                        Column(
                                            modifier = Modifier
                                                .background(PixColors.Void, RectangleShape)
                                                .border(
                                                    width = if (selected) 1.dp else 0.75.dp,
                                                    color = if (selected) accent.foreground else PixColors.HairlineSubtle,
                                                    shape = RectangleShape
                                                )
                                                .clickable { onSetAspect(aspect) }
                                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                text = aspect.label.uppercase(),
                                                color = if (selected) Color.White else PixColors.TextSecondary,
                                                fontFamily = PixUiFont,
                                                fontSize = 8.sp
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = aspect.description,
                                                color = PixColors.TextTertiary,
                                                fontFamily = PixUiFont,
                                                fontSize = 7.sp
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "COMPOSIÇÃO",
                                    color = PixColors.TextSecondary,
                                    fontFamily = PixUiFont,
                                    fontSize = 8.sp,
                                    letterSpacing = 1.sp
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(CollageLayoutMode.entries) { mode ->
                                        StudioTextTab(
                                            label = mode.label,
                                            active = collageState.layoutMode == mode,
                                            onClick = { onSetLayout(mode) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

            // Shadowless monochrome bottom 5-tab bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PixColors.Void)
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CollageTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val tint by animateColorAsState(
                        targetValue = if (selected) accent.foreground else PixColors.TextTertiary,
                        label = "collageTabTint"
                    )
                    Column(
                        modifier = Modifier
                            .clickable {
                                activeTab = tab
                                if (tab != CollageTab.ADJUST) showAngleBadge = false
                                feedback.playUiPop()
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tab.label.uppercase(),
                            color = tint,
                            fontFamily = PixUiFont,
                            fontSize = 6.5.sp,
                            letterSpacing = 0.4.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showRemoveConfirm) {
        PixConfirmDialog(
            title = "Remover foto",
            message = "Deseja remover esta foto da moldura na colagem?",
            confirmLabel = "Remover",
            onConfirm = {
                showRemoveConfirm = false
                onRemoveSelected()
            },
            onDismiss = { showRemoveConfirm = false }
        )
    }
}

@Composable
private fun FrameStylePreviewCard(
    style: FrameStyle,
    active: Boolean,
    borderColor: Int,
    onClick: () -> Unit
) {
    val accent = LocalPixAccent.current
    val previewBg = when (style.category) {
        FrameCategory.POLAROID_REAL -> if (style == FrameStyle.REAL_POLAROID_VINTAGE) Color(0xFFECE4D2) else Color(0xFFF6F4EF)
        else -> if (style == FrameStyle.BORDERLESS) Color(0xFF222228) else Color(borderColor)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(96.dp)
            .background(PixColors.Void, RectangleShape)
            .border(
                width = if (active) 1.dp else 0.75.dp,
                color = if (active) accent.foreground else PixColors.HairlineSubtle,
                shape = RectangleShape
            )
            .clickable { onClick() }
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(64.dp),
            contentAlignment = Alignment.Center
        ) {
            val wFrac = style.cardAspect.coerceIn(0.55f, 1.33f)
            val cardW = if (wFrac > 1f) 56.dp else (56.dp * wFrac).coerceAtLeast(34.dp)
            val cardH = if (wFrac > 1f) (56.dp / wFrac) else 60.dp
            Box(
                modifier = Modifier
                    .width(cardW)
                    .height(cardH)
                    .background(previewBg, RectangleShape)
            ) {
                val wn = style.windowNormalized
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = cardW * wn.left,
                            top = cardH * wn.top,
                            end = cardW * (1f - wn.right),
                            bottom = cardH * (1f - wn.bottom)
                        )
                        .background(Color(0xFF0A0A0C), RectangleShape)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = style.label,
            color = if (active) Color.White else PixColors.TextTertiary,
            fontFamily = PixUiFont,
            fontSize = 7.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun SmallSquareIcon(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    tint: Color = PixColors.TextPrimary
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .background(PixColors.Void, RectangleShape)
            .border(0.75.dp, PixColors.Hairline, RectangleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(17.dp))
    }
}
