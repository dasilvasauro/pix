package com.pix.studio.ui.screens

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
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import com.pix.studio.ui.components.StudioColorEditor
import com.pix.studio.ui.components.StudioToggleChip
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private enum class CollageTab(val label: String, val icon: ImageVector) {
    FRAMES("Molduras", Icons.Rounded.CropPortrait),
    COLORS("Cores", Icons.Rounded.Palette),
    CAPTION("Legenda", Icons.Rounded.TextFields),
    LAYOUT("Layout", Icons.Rounded.GridView)
}

@Composable
fun CollageScreen(
    collageState: CollageState,
    extractedColors: List<Int>,
    isExporting: Boolean,
    renderer: CollageRenderer,
    feedback: AsmrFeedbackEngine,
    onBack: () -> Unit,
    onAddPhotos: () -> Unit,
    onSelectItem: (String?) -> Unit,
    onTransformItem: (String, Float, Float, Float, Float) -> Unit,
    onSetFrameStyle: (FrameStyle) -> Unit,
    onSetBorderColor: (Int) -> Unit,
    onSetCaption: (String, CaptionFontStyle?) -> Unit,
    onToggleShadow: () -> Unit,
    onRemoveSelected: () -> Unit,
    onSetBackgroundColor: (Int) -> Unit,
    onSetAspect: (CollageAspect) -> Unit,
    onSetLayout: (CollageLayoutMode) -> Unit,
    onExport: (Boolean) -> Unit
) {
    var activeTab by remember { mutableStateOf(CollageTab.FRAMES) }
    var activeFrameCategory by remember { mutableStateOf(FrameCategory.POLAROID_REAL) }
    val selectedItem = collageState.items.firstOrNull { it.id == collageState.selectedItemId }
        ?: collageState.items.lastOrNull()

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
                        icon = Icons.Rounded.DeleteOutline,
                        desc = "Remover foto",
                        tint = PixColors.Danger,
                        onClick = onRemoveSelected
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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
                        text = collageState.aspect.label,
                        color = PixColors.TextPrimary,
                        fontFamily = MichromaFont,
                        fontSize = 9.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .background(if (collageState.items.isNotEmpty()) Color.White else PixColors.Card, RectangleShape)
                        .clickable(enabled = collageState.items.isNotEmpty() && !isExporting) { onExport(false) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            color = PixColors.Void,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Text(
                            text = "EXPORTAR",
                            color = if (collageState.items.isNotEmpty()) PixColors.Void else PixColors.TextTertiary,
                            fontFamily = MichromaFont,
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
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "ADICIONAR FOTOS",
                            color = Color.White,
                            fontFamily = MichromaFont,
                            fontSize = 11.sp,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Polaroids realistas, 2D e 35mm",
                            color = PixColors.TextSecondary,
                            fontFamily = MichromaFont,
                            fontSize = 8.sp
                        )
                    }
                }
            } else {
                val sortedItems = remember(collageState.items) { collageState.items.sortedBy { it.zIndex } }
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
                                if (hit != null) feedback.playPolaroidSnap()
                            }
                        }
                        .pointerInput(collageState.selectedItemId) {
                            detectTransformGestures { _, pan, zoom, rotation ->
                                val targetId = collageState.selectedItemId ?: return@detectTransformGestures
                                val cw = size.width.toFloat().coerceAtLeast(1f)
                                val ch = size.height.toFloat().coerceAtLeast(1f)
                                onTransformItem(targetId, pan.x / cw, pan.y / ch, zoom, rotation)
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
                    .height(272.dp)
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
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(FrameCategory.entries) { cat ->
                                        StudioToggleChip(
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

                        CollageTab.COLORS -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selectedItem != null && selectedItem.frameStyle.editableBorderColor) {
                                    StudioColorEditor(
                                        title = "Borda · ${selectedItem.frameStyle.label}",
                                        selectedColorArgb = selectedItem.borderColorArgb,
                                        studioSwatches = StudioPalette.FRAME_SWATCHES,
                                        extractedColors = extractedColors,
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
                                            text = "Molduras realistas preservam a textura do papel. Use uma Polaroid 2D ou Clássica para editar a cor.",
                                            color = PixColors.TextSecondary,
                                            fontFamily = MichromaFont,
                                            fontSize = 8.sp
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "FUNDO",
                                        color = PixColors.TextSecondary,
                                        fontFamily = MichromaFont,
                                        fontSize = 8.sp,
                                        letterSpacing = 1.sp
                                    )
                                    StudioToggleChip(
                                        label = if (selectedItem?.showShadow != false) "Sombra ON" else "Sombra OFF",
                                        active = selectedItem?.showShadow != false,
                                        onClick = onToggleShadow
                                    )
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(StudioPalette.CANVAS_BACKGROUNDS) { bgArgb ->
                                        val active = collageState.backgroundColorArgb == bgArgb
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .background(Color(bgArgb), RectangleShape)
                                                .border(
                                                    width = if (active) 1.5.dp else 0.75.dp,
                                                    color = if (active) Color.White else PixColors.Hairline,
                                                    shape = RectangleShape
                                                )
                                                .clickable { onSetBackgroundColor(bgArgb) }
                                        )
                                    }
                                }
                            }
                        }

                        CollageTab.CAPTION -> {
                            val todayStamp = remember {
                                SimpleDateFormat("dd.MM.yy", Locale.getDefault()).format(Date())
                            }
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = selectedItem?.caption ?: "",
                                    onValueChange = { onSetCaption(it, null) },
                                    label = { Text("Legenda na borda", fontFamily = MichromaFont, fontSize = 9.sp) },
                                    singleLine = true,
                                    enabled = selectedItem != null,
                                    shape = RectangleShape,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color.White,
                                        focusedLabelColor = Color.White,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        StudioToggleChip(
                                            label = todayStamp,
                                            active = selectedItem?.caption == todayStamp,
                                            onClick = {
                                                feedback.playPolaroidSnap()
                                                onSetCaption(todayStamp, CaptionFontStyle.MONO)
                                            }
                                        )
                                    }
                                    items(CaptionFontStyle.entries) { font ->
                                        StudioToggleChip(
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
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "COMPOSIÇÃO",
                                    color = PixColors.TextSecondary,
                                    fontFamily = MichromaFont,
                                    fontSize = 8.sp,
                                    letterSpacing = 1.2.sp
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(CollageLayoutMode.entries) { mode ->
                                        StudioToggleChip(
                                            label = mode.label,
                                            active = collageState.layoutMode == mode,
                                            onClick = { onSetLayout(mode) }
                                        )
                                    }
                                }
                                Text(
                                    text = "Toque para selecionar · 1 dedo move · 2 dedos giram e ampliam.",
                                    color = PixColors.TextTertiary,
                                    fontFamily = MichromaFont,
                                    fontSize = 8.sp
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

            // Shadowless monochrome bottom 4-tab bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PixColors.Void)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CollageTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val tint by animateColorAsState(
                        targetValue = if (selected) PixColors.TextPrimary else PixColors.TextTertiary,
                        label = "collageTabTint"
                    )
                    Column(
                        modifier = Modifier
                            .clickable {
                                activeTab = tab
                                feedback.playUiPop()
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tab.label.uppercase(),
                            color = tint,
                            fontFamily = MichromaFont,
                            fontSize = 7.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrameStylePreviewCard(
    style: FrameStyle,
    active: Boolean,
    borderColor: Int,
    onClick: () -> Unit
) {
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
                color = if (active) Color.White else PixColors.HairlineSubtle,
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
            fontFamily = MichromaFont,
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
