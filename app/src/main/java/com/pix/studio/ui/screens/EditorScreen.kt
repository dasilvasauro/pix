package com.pix.studio.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.PixUiState
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.model.AdjustTool
import com.pix.studio.model.BokehMode
import com.pix.studio.model.CameraFilters
import com.pix.studio.model.CropAspect
import com.pix.studio.model.EditState
import com.pix.studio.model.HslBand
import com.pix.studio.model.HslChannel
import com.pix.studio.model.Recipe
import com.pix.studio.ui.components.AnalogDialSlider
import com.pix.studio.ui.components.StudioToggleChip
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors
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
    CROP("Recorte")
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
    onSendToCollage: () -> Unit,
    onUpdateEdit: ((EditState) -> EditState, Boolean) -> Unit,
    onCommitEdit: () -> Unit,
    onAutoEnhance: () -> Unit,
    onSaveRecipe: (String, String) -> Unit,
    onApplyRecipe: (Recipe) -> Unit,
    onDeleteRecipe: (String) -> Unit,
    onImportRecipeCode: (String) -> Boolean
) {
    var activeTab by remember { mutableStateOf(EditorTab.FILTERS) }
    var selectedAdjustTool by remember { mutableStateOf(AdjustTool.EXPOSURE) }
    var selectedHslBand by remember { mutableIntStateOf(1) }
    var selectedHslAxis by remember { mutableIntStateOf(0) }
    var opticsSubTab by remember { mutableStateOf(OpticsSubTab.BOKEH) }
    var showOriginal by remember { mutableStateOf(false) }
    var showFilterIntensity by remember { mutableStateOf(false) }
    var showSaveRecipeDialog by remember { mutableStateOf(false) }
    var showImportRecipeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PixColors.Void)
    ) {
        // --- Top Straight-Line AMOLED Utility Bar ---
        Row(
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
                TopSquareButton(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") { onBack() }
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
                if (!uiState.editState.isDefault()) {
                    TopSquareButton(Icons.Rounded.Refresh, "Restaurar") { onReset() }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TopSquareButton(Icons.Rounded.GridView, "Enviar para Polaroid") { onSendToCollage() }

                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .background(Color.White, RectangleShape)
                        .clickable(enabled = !uiState.isExporting) { onExport(false) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isExporting) {
                        CircularProgressIndicator(
                            color = PixColors.Void,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Text(
                            text = "SALVAR",
                            color = PixColors.Void,
                            fontFamily = MichromaFont,
                            fontSize = 9.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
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
                CircularProgressIndicator(color = Color.White, strokeWidth = 1.5.dp)
            } else if (activeBmp != null) {
                val bmpAspect = (activeBmp.width.toFloat() / activeBmp.height.coerceAtLeast(1)).coerceIn(0.35f, 3.0f)
                Box(
                    modifier = Modifier
                        .aspectRatio(bmpAspect, matchHeightConstraintsFirst = true)
                        .pointerInput(uiState.editState.bokehMode) {
                            detectTapGestures(
                                onPress = {
                                    tryAwaitRelease()
                                    showOriginal = false
                                },
                                onLongPress = {
                                    feedback.playDialTick(0.6f)
                                    showOriginal = true
                                },
                                onTap = { offset ->
                                    if (uiState.editState.bokehMode == BokehMode.RADIAL ||
                                        uiState.editState.bokehMode == BokehMode.TILT_SHIFT
                                    ) {
                                        val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        feedback.playPolaroidSnap()
                                        onUpdateEdit(
                                            { it.copy(bokehFocusX = nx, bokehFocusY = ny) },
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
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (activeTab == EditorTab.OPTICS &&
                        opticsSubTab == OpticsSubTab.BOKEH &&
                        uiState.editState.bokehMode != BokehMode.OFF &&
                        !showOriginal
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val fx = uiState.editState.bokehFocusX * size.width
                            val fy = uiState.editState.bokehFocusY * size.height
                            val rad = uiState.editState.bokehFocusRadius * size.minDimension * 0.8f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f),
                                radius = rad,
                                center = Offset(fx, fy),
                                style = Stroke(width = 1.dp.toPx())
                            )
                            drawRect(
                                color = Color.White,
                                topLeft = Offset(fx - 3.dp.toPx(), fy - 3.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showOriginal,
                        enter = fadeIn(tween(100)),
                        exit = fadeOut(tween(100)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(PixColors.Void, RectangleShape)
                                .border(0.75.dp, Color.White, RectangleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "ORIGINAL",
                                color = Color.White,
                                fontFamily = MichromaFont,
                                fontSize = 8.sp,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }
                }
            }
        }

        // --- Straight-Line AMOLED Control Dock ---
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
                    .height(190.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                    label = "editorTabContent"
                ) { tab ->
                    when (tab) {
                        EditorTab.FILTERS -> FiltersPanel(
                            editState = uiState.editState,
                            thumbnails = uiState.filterThumbnails,
                            showIntensity = showFilterIntensity,
                            feedback = feedback,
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
                            selectedTool = selectedAdjustTool,
                            feedback = feedback,
                            onAutoEnhance = onAutoEnhance,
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
                            feedback = feedback,
                            onApply = onApplyRecipe,
                            onDelete = onDeleteRecipe,
                            onOpenSaveDialog = { showSaveRecipeDialog = true },
                            onOpenImportDialog = { showImportRecipeDialog = true }
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

            // Shadowless monochrome bottom 5-tab bar:
            // active = pure white, inactive = dim gray, zero background box or shadow!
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
                        targetValue = if (selected) PixColors.TextPrimary else PixColors.TextTertiary,
                        label = "tabTint"
                    )
                    Column(
                        modifier = Modifier
                            .clickable {
                                activeTab = tab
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
                            fontFamily = MichromaFont,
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
            onDismiss = { showSaveRecipeDialog = false },
            onSave = { name, tag ->
                onSaveRecipe(name, tag)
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
    thumbnails: Map<String, Bitmap>,
    showIntensity: Boolean,
    feedback: AsmrFeedbackEngine,
    onSelectFilter: (String, Float) -> Unit,
    onStrengthChange: (Float) -> Unit,
    onCommit: () -> Unit
) {
    val activePreset = CameraFilters.findById(editState.filterId)
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CameraFilters.ALL, key = { it.id }) { preset ->
                val selected = editState.filterId == preset.id
                val thumb = thumbnails[preset.id]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(72.dp)
                        .clickable { onSelectFilter(preset.id, preset.defaultStrength) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(PixColors.Card, RectangleShape)
                            .border(
                                width = if (selected) 1.5.dp else 0.75.dp,
                                color = if (selected) Color.White else PixColors.HairlineSubtle,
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
                                    color = if (selected) Color.White else PixColors.TextSecondary,
                                    fontFamily = MichromaFont,
                                    fontSize = 6.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = preset.name,
                        color = if (selected) Color.White else PixColors.TextTertiary,
                        fontFamily = MichromaFont,
                        fontSize = 7.sp,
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
                    .border(0.75.dp, PixColors.HairlineSubtle, RectangleShape)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (activePreset.id == "none") {
                        "TOQUE EM UM FILTRO · TOQUE NOVAMENTE PARA INTENSIDADE"
                    } else {
                        "${activePreset.name.uppercase()} · ${activePreset.subtitle.uppercase()}"
                    },
                    color = PixColors.TextTertiary,
                    fontFamily = MichromaFont,
                    fontSize = 7.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AdjustPanel(
    editState: EditState,
    selectedTool: AdjustTool,
    feedback: AsmrFeedbackEngine,
    onAutoEnhance: () -> Unit,
    onSelectTool: (AdjustTool) -> Unit,
    onValueChange: (AdjustTool, Float) -> Unit,
    onCommit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Box(
                    modifier = Modifier
                        .background(PixColors.Void, RectangleShape)
                        .border(0.75.dp, PixColors.PetrolAccent, RectangleShape)
                        .clickable { onAutoEnhance() }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = "Auto",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "AUTO",
                            color = Color.White,
                            fontFamily = MichromaFont,
                            fontSize = 8.sp
                        )
                    }
                }
            }
            items(AdjustTool.entries, key = { it.id }) { tool ->
                val selected = tool == selectedTool
                val modified = abs(tool.get(editState) - tool.defaultValue) > 0.005f
                Column(
                    modifier = Modifier
                        .background(PixColors.Void, RectangleShape)
                        .border(
                            width = if (selected) 1.dp else 0.75.dp,
                            color = if (selected) Color.White else PixColors.HairlineSubtle,
                            shape = RectangleShape
                        )
                        .clickable { onSelectTool(tool) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tool.label.uppercase(),
                        color = if (selected) Color.White else PixColors.TextTertiary,
                        fontFamily = MichromaFont,
                        fontSize = 8.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(1.5.dp)
                            .background(if (modified) Color.White else Color.Transparent)
                    )
                }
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
                            .background(if (modified) Color.White else Color.Transparent)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Matiz", "Sat", "Lum").forEachIndexed { idx, name ->
                StudioToggleChip(
                    label = name,
                    active = selectedAxis == idx,
                    onClick = { onSelectAxis(idx) },
                    modifier = Modifier.weight(1f)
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
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OpticsSubTab.entries.forEach { t ->
                StudioToggleChip(
                    label = t.label,
                    active = subTab == t,
                    onClick = { onSelectSubTab(t) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (subTab) {
            OpticsSubTab.BOKEH -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BokehMode.entries.forEach { mode ->
                        StudioToggleChip(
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
                            },
                            modifier = Modifier.weight(1f)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioToggleChip(
                        label = "Cheia",
                        active = !editState.fisheyeCircular,
                        onClick = {
                            feedback.playPolaroidSnap()
                            onUpdateEdit({ it.copy(fisheyeCircular = false) }, true)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StudioToggleChip(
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
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                        StudioToggleChip(
                            label = aspect.label,
                            active = editState.aspectRatio == aspect,
                            onClick = {
                                feedback.playUiPop()
                                onUpdateEdit({ it.copy(aspectRatio = aspect) }, true)
                            }
                        )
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
        }
    }
}

@Composable
private fun RecipesPanel(
    recipes: List<Recipe>,
    feedback: AsmrFeedbackEngine,
    onApply: (Recipe) -> Unit,
    onDelete: (String) -> Unit,
    onOpenSaveDialog: () -> Unit,
    onOpenImportDialog: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(Color.White, RectangleShape)
                    .clickable {
                        feedback.playUiPop()
                        onOpenSaveDialog()
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = PixColors.Void, modifier = Modifier.size(14.dp))
                    Text("SALVAR", color = PixColors.Void, fontFamily = MichromaFont, fontSize = 8.sp)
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
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("IMPORTAR", color = PixColors.TextPrimary, fontFamily = MichromaFont, fontSize = 8.sp)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recipes, key = { it.id }) { recipe ->
                val filterName = CameraFilters.findById(recipe.editState.filterId).name
                Column(
                    modifier = Modifier
                        .width(156.dp)
                        .background(PixColors.Void, RectangleShape)
                        .border(0.75.dp, PixColors.HairlineSubtle, RectangleShape)
                        .clickable { onApply(recipe) }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = recipe.tag.uppercase(),
                            color = PixColors.PetrolAccent,
                            fontFamily = MichromaFont,
                            fontSize = 7.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copiar código",
                                tint = PixColors.TextTertiary,
                                modifier = Modifier
                                    .size(13.dp)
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
                                        .size(13.dp)
                                        .clickable { onDelete(recipe.id) }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = recipe.name,
                        color = PixColors.TextPrimary,
                        fontFamily = MichromaFont,
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                    Text(
                        text = filterName,
                        color = PixColors.TextTertiary,
                        fontFamily = MichromaFont,
                        fontSize = 8.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SaveRecipeDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("Autoral") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = PixColors.CardElevated,
        title = { Text("NOVA RECEITA", color = PixColors.TextPrimary, fontFamily = MichromaFont, fontSize = 12.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Salva filtro, ajustes, HSL, bokeh e fisheye.",
                    color = PixColors.TextSecondary,
                    fontFamily = MichromaFont,
                    fontSize = 9.sp
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome", fontFamily = MichromaFont, fontSize = 9.sp) },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        focusedLabelColor = Color.White,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("Estilo", fontFamily = MichromaFont, fontSize = 9.sp) },
                    singleLine = true,
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        focusedLabelColor = Color.White,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onSave(name, tag) }) {
                Text("SALVAR", color = Color.White, fontFamily = MichromaFont, fontSize = 10.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = PixColors.TextSecondary, fontFamily = MichromaFont, fontSize = 10.sp)
            }
        }
    )
}

@Composable
private fun ImportRecipeDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Boolean
) {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RectangleShape,
        containerColor = PixColors.CardElevated,
        title = { Text("IMPORTAR", color = PixColors.TextPrimary, fontFamily = MichromaFont, fontSize = 12.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        error = false
                    },
                    label = { Text("Código PIX1:...", fontFamily = MichromaFont, fontSize = 9.sp) },
                    isError = error,
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        focusedLabelColor = Color.White,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                if (error) {
                    Text("Código inválido.", color = PixColors.Danger, fontFamily = MichromaFont, fontSize = 9.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (!onImport(code)) error = true }) {
                Text("IMPORTAR", color = Color.White, fontFamily = MichromaFont, fontSize = 10.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = PixColors.TextSecondary, fontFamily = MichromaFont, fontSize = 10.sp)
            }
        }
    )
}
