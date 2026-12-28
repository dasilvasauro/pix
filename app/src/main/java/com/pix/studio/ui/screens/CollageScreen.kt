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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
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
import com.pix.studio.ui.theme.PixColors
import com.pix.studio.ui.theme.PixRadii
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
        // --- Top Bar ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallCircleIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", onBack)
                SmallCircleIcon(Icons.Rounded.AddPhotoAlternate, "Adicionar fotos", onAddPhotos)
                if (selectedItem != null) {
                    SmallCircleIcon(
                        icon = Icons.Rounded.DeleteOutline,
                        desc = "Remover foto",
                        tint = PixColors.Danger.copy(alpha = 0.9f),
                        onClick = onRemoveSelected
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Aspect ratio quick cycle pill
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PixColors.Card)
                        .border(0.75.dp, PixColors.Hairline, CircleShape)
                        .clickable {
                            val list = CollageAspect.entries
                            val next = list[(list.indexOf(collageState.aspect) + 1) % list.size]
                            onSetAspect(next)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = collageState.aspect.label,
                        color = PixColors.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Export Pill
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (collageState.items.isNotEmpty()) PixColors.Pearl else PixColors.Card)
                        .clickable(enabled = collageState.items.isNotEmpty() && !isExporting) { onExport(false) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            color = PixColors.Void,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Text(
                            text = "Exportar",
                            color = if (collageState.items.isNotEmpty()) PixColors.Void else PixColors.TextTertiary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // --- Interactive Polaroid Canvas ---
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (collageState.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(PixRadii.Dock))
                        .background(PixColors.Dock)
                        .border(1.dp, PixColors.Hairline, RoundedCornerShape(PixRadii.Dock))
                        .clickable { onAddPhotos() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = PixColors.Champagne,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Adicionar fotos à colagem",
                            color = PixColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Polaroids realistas, 2D coloridas e molduras 35mm",
                            color = PixColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                val sortedItems = remember(collageState.items) { collageState.items.sortedBy { it.zIndex } }
                Box(
                    modifier = Modifier
                        .aspectRatio(collageState.aspect.ratio, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(collageState.backgroundColorArgb))
                        .border(0.75.dp, PixColors.Hairline, RoundedCornerShape(14.dp))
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
                                    kotlin.math.abs(lx) <= halfW && kotlin.math.abs(ly) <= halfH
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
                            nc.drawColor(collageState.backgroundColorArgb)
                            sortedItems.forEach { item ->
                                renderer.drawCollageItem(
                                    canvas = nc,
                                    item = item,
                                    canvasW = size.width,
                                    canvasH = size.height,
                                    isSelected = item.id == collageState.selectedItemId
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- Lower One UI 9 Dock ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = PixRadii.Dock, topEnd = PixRadii.Dock))
                .background(PixColors.Dock)
                .border(0.75.dp, PixColors.HairlineSubtle, RoundedCornerShape(topStart = PixRadii.Dock, topEnd = PixRadii.Dock))
                .navigationBarsPadding()
                .padding(top = 12.dp, bottom = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(34.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(PixColors.Hairline)
            )
            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .padding(horizontal = 16.dp)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                    label = "collageTabContent"
                ) { tab ->
                    when (tab) {
                        CollageTab.FRAMES -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                if (selectedItem != null && selectedItem.frameStyle.editableBorderColor) {
                                    StudioColorEditor(
                                        title = "Cor da Borda (${selectedItem.frameStyle.label})",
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
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(PixColors.Card.copy(alpha = 0.65f))
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = "Molduras realistas mantêm textura autêntica de papel. Selecione uma Polaroid 2D ou Moldura Clássica para personalizar a cor da borda!",
                                            color = PixColors.TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "FUNDO DA COLAGEM",
                                        color = PixColors.TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.2.sp
                                    )
                                    StudioToggleChip(
                                        label = if (selectedItem?.showShadow != false) "Sombra: On" else "Sombra: Off",
                                        active = selectedItem?.showShadow != false,
                                        onClick = onToggleShadow
                                    )
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(StudioPalette.CANVAS_BACKGROUNDS) { bgArgb ->
                                        val active = collageState.backgroundColorArgb == bgArgb
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(bgArgb))
                                                .border(
                                                    width = if (active) 2.2.dp else 0.8.dp,
                                                    color = if (active) PixColors.Champagne else PixColors.Hairline,
                                                    shape = CircleShape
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
                                    label = { Text("Legenda na borda da Polaroid") },
                                    singleLine = true,
                                    enabled = selectedItem != null,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PixColors.Champagne,
                                        focusedLabelColor = PixColors.Champagne,
                                        focusedTextColor = PixColors.TextPrimary,
                                        unfocusedTextColor = PixColors.TextPrimary
                                    )
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.2.sp
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(CollageLayoutMode.entries) { mode ->
                                        StudioToggleChip(
                                            label = mode.label,
                                            active = collageState.layoutMode == mode,
                                            onClick = { onSetLayout(mode) }
                                        )
                                    }
                                }
                                Text(
                                    text = "Dica: toque em uma foto para selecioná-la. Use 1 dedo para mover e 2 dedos para girar ou ampliar livremente.",
                                    color = PixColors.TextTertiary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            // Bottom navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CollageTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val tint by animateColorAsState(
                        targetValue = if (selected) PixColors.Champagne else PixColors.TextTertiary,
                        label = "collageTabTint"
                    )
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) PixColors.ChampagneSoft else Color.Transparent)
                            .clickable {
                                activeTab = tab
                                feedback.playUiPop()
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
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
        else -> if (style == FrameStyle.BORDERLESS) Color(0xFF2B2B33) else Color(borderColor)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) PixColors.ChampagneSoft else PixColors.Card)
            .border(
                width = if (active) 1.6.dp else 0.75.dp,
                color = if (active) PixColors.Champagne else PixColors.HairlineSubtle,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(10.dp)
    ) {
        // Miniature wireframe diagram representing the exact frame proportion & aperture!
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(60.dp),
            contentAlignment = Alignment.Center
        ) {
            val wFrac = style.cardAspect.coerceIn(0.55f, 1.33f)
            val cardW = if (wFrac > 1f) 52.dp else (52.dp * (wFrac / 1f)).coerceAtLeast(32.dp)
            val cardH = if (wFrac > 1f) (52.dp / wFrac) else 56.dp
            Box(
                modifier = Modifier
                    .width(cardW)
                    .height(cardH)
                    .clip(RoundedCornerShape(if (style == FrameStyle.CLASSIC_ONEUI_ROUNDED) 8.dp else 2.dp))
                    .background(previewBg)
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
                        .background(Color(0xFF1A1A20))
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = style.label,
            color = if (active) PixColors.Champagne else PixColors.TextPrimary,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun SmallCircleIcon(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    tint: Color = PixColors.TextPrimary
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(PixColors.Card)
            .border(0.75.dp, PixColors.HairlineSubtle, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(18.dp))
    }
}
