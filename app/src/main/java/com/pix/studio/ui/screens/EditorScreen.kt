package com.pix.studio.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.PixUiState
import com.pix.studio.ai.DetectedSubject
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
import com.pix.studio.ui.theme.PixColors
import com.pix.studio.ui.theme.PixRadii
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class EditorTab(val label: String, val icon: ImageVector) {
    FILTERS("Filtros", Icons.Rounded.FilterVintage),
    ADJUST("Ajustes", Icons.Rounded.Tune),
    HSL("HSL", Icons.Rounded.ColorLens),
    OPTICS("Óptica", Icons.Rounded.Camera),
    AI("IA", Icons.Rounded.AutoAwesome),
    RECIPES("Receitas", Icons.Rounded.BookmarkBorder)
}

private enum class OpticsSubTab(val label: String) {
    BOKEH("Bokeh Natural"),
    FISHEYE("Fisheye"),
    CROP("Recorte & Girar")
}

@Composable
fun EditorScreen(
    uiState: PixUiState,
    feedback: AsmrFeedbackEngine,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onToggleSound: () -> Unit,
    onExport: (Boolean) -> Unit,
    onSendToCollage: () -> Unit,
    onUpdateEdit: ((EditState) -> EditState, Boolean) -> Unit,
    onCommitEdit: () -> Unit,
    onRunAi: (Boolean) -> Unit,
    onAutoEnhance: () -> Unit,
    onApplyAiSuggestion: () -> Unit,
    onFocusObject: (DetectedSubject) -> Unit,
    onToggleAiOverlay: () -> Unit,
    onSaveRecipe: (String, String) -> Unit,
    onApplyRecipe: (Recipe) -> Unit,
    onDeleteRecipe: (String) -> Unit,
    onImportRecipeCode: (String) -> Boolean
) {
    var activeTab by remember { mutableStateOf(EditorTab.FILTERS) }
    var selectedAdjustTool by remember { mutableStateOf(AdjustTool.EXPOSURE) }
    var selectedHslBand by remember { mutableIntStateOf(1) } // Orange / Skin default
    var selectedHslAxis by remember { mutableIntStateOf(0) } // 0=Hue, 1=Sat, 2=Lum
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
        // --- Top One UI 9 Floating Utility Bar ---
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
                TopIconPill(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar") { onBack() }
                TopIconPill(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    desc = "Desfazer",
                    enabled = uiState.canUndo
                ) { onUndo() }
                TopIconPill(
                    icon = Icons.AutoMirrored.Rounded.Redo,
                    desc = "Refazer",
                    enabled = uiState.canRedo
                ) { onRedo() }
                if (!uiState.editState.isDefault()) {
                    TopIconPill(Icons.Rounded.Refresh, "Restaurar") { onReset() }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TopIconPill(
                    icon = if (uiState.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    desc = "Som ASMR",
                    tint = if (uiState.soundEnabled) PixColors.Champagne else PixColors.TextTertiary
                ) { onToggleSound() }
                TopIconPill(Icons.Rounded.GridView, "Enviar para Polaroid") { onSendToCollage() }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PixColors.Pearl)
                        .clickable(enabled = !uiState.isExporting) { onExport(false) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isExporting) {
                        CircularProgressIndicator(
                            color = PixColors.Void,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Text(
                            text = "Salvar",
                            color = PixColors.Void,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // --- Upper Viewing Canvas (press & hold to compare Original, tap to focus Bokeh / AI object) ---
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val activeBmp = if (showOriginal) uiState.sourceBitmap else (uiState.previewBitmap ?: uiState.sourceBitmap)
            if (uiState.isLoadingImage) {
                CircularProgressIndicator(color = PixColors.Champagne, strokeWidth = 2.dp)
            } else if (activeBmp != null) {
                val bmpAspect = (activeBmp.width.toFloat() / activeBmp.height.coerceAtLeast(1)).coerceIn(0.35f, 3.0f)
                Box(
                    modifier = Modifier
                        .aspectRatio(bmpAspect, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(16.dp))
                        .pointerInput(uiState.editState.bokehMode, uiState.showAiOverlay, uiState.aiResult) {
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
                                    val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                    // Check if tapping a detected AI object box first
                                    val hit = if (uiState.showAiOverlay) {
                                        uiState.aiResult?.detectedObjects?.firstOrNull { obj ->
                                            nx in obj.boundsNormalized.left..obj.boundsNormalized.right &&
                                                ny in obj.boundsNormalized.top..obj.boundsNormalized.bottom
                                        }
                                    } else null
                                    if (hit != null) {
                                        onFocusObject(hit)
                                    } else if (uiState.editState.bokehMode == BokehMode.RADIAL ||
                                        uiState.editState.bokehMode == BokehMode.TILT_SHIFT
                                    ) {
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

                    // Interactive Focus Reticle when in Radial / Tilt-Shift Bokeh
                    if (activeTab == EditorTab.OPTICS &&
                        opticsSubTab == OpticsSubTab.BOKEH &&
                        (uiState.editState.bokehMode == BokehMode.RADIAL || uiState.editState.bokehMode == BokehMode.TILT_SHIFT) &&
                        !showOriginal
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val fx = uiState.editState.bokehFocusX * size.width
                            val fy = uiState.editState.bokehFocusY * size.height
                            val rad = uiState.editState.bokehFocusRadius * size.minDimension * 0.8f
                            drawCircle(
                                color = PixColors.Champagne.copy(alpha = 0.85f),
                                radius = rad,
                                center = Offset(fx, fy),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                            drawCircle(
                                color = PixColors.Champagne,
                                radius = 4.dp.toPx(),
                                center = Offset(fx, fy)
                            )
                        }
                    }

                    // Offline AI Object Detection Overlay Boxes
                    if (uiState.showAiOverlay && uiState.aiResult != null && !showOriginal) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            uiState.aiResult.detectedObjects.forEach { obj ->
                                val b = obj.boundsNormalized
                                val left = b.left * size.width
                                val top = b.top * size.height
                                val w = (b.right - b.left) * size.width
                                val h = (b.bottom - b.top) * size.height
                                drawRoundRect(
                                    color = PixColors.Champagne.copy(alpha = 0.88f),
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                    style = Stroke(width = 1.8.dp.toPx())
                                )
                            }
                        }
                    }

                    // "ORIGINAL" indicator badge on long press
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showOriginal,
                        enter = fadeIn(tween(120)),
                        exit = fadeOut(tween(120)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PixColors.Void.copy(alpha = 0.78f))
                                .border(0.75.dp, PixColors.Hairline, CircleShape)
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "ORIGINAL",
                                color = PixColors.Champagne,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.4.sp
                            )
                        }
                    }
                }
            }
        }

        // --- Lower One UI 9 Floating Glass Dock ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = PixRadii.Dock, topEnd = PixRadii.Dock))
                .background(PixColors.Dock)
                .border(
                    width = 0.75.dp,
                    color = PixColors.HairlineSubtle,
                    shape = RoundedCornerShape(topStart = PixRadii.Dock, topEnd = PixRadii.Dock)
                )
                .navigationBarsPadding()
                .padding(top = 12.dp, bottom = 6.dp)
        ) {
            // Subtle handle bar
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(34.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(PixColors.Hairline)
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Active panel content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(198.dp)
                    .padding(horizontal = 16.dp)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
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
                            hasAiMask = uiState.aiResult?.subjectMaskBitmap != null,
                            feedback = feedback,
                            onSelectSubTab = {
                                opticsSubTab = it
                                feedback.playUiPop()
                            },
                            onUpdateEdit = onUpdateEdit,
                            onCommit = onCommitEdit,
                            onTriggerAiForBokeh = { onRunAi(true) }
                        )

                        EditorTab.AI -> OfflineAiPanel(
                            uiState = uiState,
                            feedback = feedback,
                            onRunAi = { onRunAi(false) },
                            onAutoEnhance = onAutoEnhance,
                            onApplySuggestion = onApplyAiSuggestion,
                            onToggleOverlay = onToggleAiOverlay,
                            onFocusObject = onFocusObject,
                            onSubjectPopChange = { pop ->
                                onUpdateEdit({ it.copy(aiSubjectPop = pop) }, false)
                            },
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

            // Bottom 6-tab One UI 9 Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val tint by animateColorAsState(
                        targetValue = if (selected) PixColors.Champagne else PixColors.TextTertiary,
                        label = "tabTint"
                    )
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) PixColors.ChampagneSoft else Color.Transparent)
                            .clickable {
                                activeTab = tab
                                feedback.playUiPop()
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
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
private fun TopIconPill(
    icon: ImageVector,
    desc: String,
    enabled: Boolean = true,
    tint: Color = PixColors.TextPrimary,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(PixColors.Card.copy(alpha = if (enabled) 0.92f else 0.4f))
            .border(0.75.dp, PixColors.HairlineSubtle, CircleShape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (enabled) tint else PixColors.TextTertiary.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp)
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
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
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
                            .clip(RoundedCornerShape(PixRadii.Thumb))
                            .background(PixColors.Card)
                            .border(
                                width = if (selected) 2.dp else 0.75.dp,
                                color = if (selected) PixColors.Champagne else PixColors.HairlineSubtle,
                                shape = RoundedCornerShape(PixRadii.Thumb)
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
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(PixColors.Void.copy(alpha = 0.78f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = preset.badge,
                                    color = PixColors.Champagne,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (selected && preset.id != "none") {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(PixColors.Void.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = PixColors.Pearl,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = preset.name,
                        color = if (selected) PixColors.Champagne else PixColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        if (showIntensity && activePreset.id != "none") {
            AnalogDialSlider(
                label = "Intensidade · ${activePreset.name}",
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
                    .clip(RoundedCornerShape(14.dp))
                    .background(PixColors.Card.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (activePreset.id == "none") {
                        "Toque em \"iPhone\" ou outro filme · Toque novamente para intensidade"
                    } else {
                        "${activePreset.name} · ${activePreset.subtitle} (toque de novo para ajustar)"
                    },
                    color = PixColors.TextSecondary,
                    fontSize = 11.sp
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
    onSelectTool: (AdjustTool) -> Unit,
    onValueChange: (AdjustTool, Float) -> Unit,
    onCommit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(AdjustTool.entries, key = { it.id }) { tool ->
                val selected = tool == selectedTool
                val modified = abs(tool.get(editState) - tool.defaultValue) > 0.005f
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) PixColors.ChampagneSoft else PixColors.Card.copy(alpha = 0.72f))
                        .border(
                            0.75.dp,
                            if (selected) PixColors.Champagne else PixColors.HairlineSubtle,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectTool(tool) }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tool.label,
                        color = if (selected) PixColors.Champagne else PixColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (modified) PixColors.Champagne else Color.Transparent)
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
        // 8 hue band dots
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
                            .size(if (selected) 32.dp else 26.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (selected) 2.2.dp else 0.75.dp,
                                color = if (selected) PixColors.Pearl else PixColors.Hairline,
                                shape = CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (modified) PixColors.Champagne else Color.Transparent)
                    )
                }
            }
        }

        // Axis selector chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Matiz", "Saturação", "Luminância").forEachIndexed { idx, name ->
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
            1 -> "${HslBand.NAMES[selectedBand]} · Saturação" to ch.saturation
            else -> "${HslBand.NAMES[selectedBand]} · Luminância" to ch.luminance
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
    hasAiMask: Boolean,
    feedback: AsmrFeedbackEngine,
    onSelectSubTab: (OpticsSubTab) -> Unit,
    onUpdateEdit: ((EditState) -> EditState, Boolean) -> Unit,
    onCommit: () -> Unit,
    onTriggerAiForBokeh: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            label = mode.label,
                            active = editState.bokehMode == mode,
                            onClick = {
                                if (mode == BokehMode.AI_SUBJECT && !hasAiMask) {
                                    onTriggerAiForBokeh()
                                } else {
                                    feedback.playPolaroidSnap()
                                    onUpdateEdit({
                                        it.copy(
                                            bokehMode = mode,
                                            bokehStrength = if (mode != BokehMode.OFF && it.bokehStrength < 0.1f) 0.48f else it.bokehStrength
                                        )
                                    }, true)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                AnalogDialSlider(
                    label = "Abertura (Bokeh Natural)",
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioToggleChip(
                        label = "Tela Cheia",
                        active = !editState.fisheyeCircular,
                        onClick = {
                            feedback.playPolaroidSnap()
                            onUpdateEdit({ it.copy(fisheyeCircular = false) }, true)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StudioToggleChip(
                        label = "Olho de Peixe Circular",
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
                    label = "Distorção Fisheye",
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        TopIconPill(Icons.Rounded.Rotate90DegreesCw, "Girar 90°") {
                            feedback.playPolaroidSnap()
                            onUpdateEdit({ it.copy(rotationQuarterTurns = (it.rotationQuarterTurns + 1) % 4) }, true)
                        }
                    }
                    item {
                        TopIconPill(Icons.Rounded.Flip, "Espelhar") {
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
                    label = "Endireitar Horizonte",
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
private fun OfflineAiPanel(
    uiState: PixUiState,
    feedback: AsmrFeedbackEngine,
    onRunAi: () -> Unit,
    onAutoEnhance: () -> Unit,
    onApplySuggestion: () -> Unit,
    onToggleOverlay: () -> Unit,
    onFocusObject: (DetectedSubject) -> Unit,
    onSubjectPopChange: (Float) -> Unit,
    onCommit: () -> Unit
) {
    val result = uiState.aiResult
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PixColors.ChampagneSoft)
                    .border(0.75.dp, PixColors.Champagne.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable(enabled = !uiState.isAnalyzingAi) { onRunAi() }
                    .padding(vertical = 12.dp, horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (uiState.isAnalyzingAi) {
                        CircularProgressIndicator(
                            color = PixColors.Champagne,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Icon(
                            Icons.Rounded.CenterFocusStrong,
                            contentDescription = null,
                            tint = PixColors.Champagne,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = if (result == null) "Detectar Objetos" else "Reanalisar",
                        color = PixColors.Champagne,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PixColors.Card)
                    .border(0.75.dp, PixColors.Hairline, RoundedCornerShape(16.dp))
                    .clickable(enabled = !uiState.isAnalyzingAi) { onAutoEnhance() }
                    .padding(vertical = 12.dp, horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = PixColors.Pearl,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Auto Melhorar",
                        color = PixColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (result != null) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    StudioToggleChip(
                        label = "Sugestão: ${result.suggestedFilterName}",
                        active = true,
                        onClick = onApplySuggestion
                    )
                }
                if (result.detectedObjects.isNotEmpty()) {
                    item {
                        StudioToggleChip(
                            label = if (uiState.showAiOverlay) "Ocultar Caixas" else "Mostrar Caixas",
                            active = uiState.showAiOverlay,
                            onClick = onToggleOverlay
                        )
                    }
                }
                items(result.detectedObjects) { obj ->
                    StudioToggleChip(
                        label = "Focar: ${obj.label}",
                        active = false,
                        onClick = { onFocusObject(obj) }
                    )
                }
            }
        } else {
            Text(
                text = "100% offline no celular · detecta pessoas, objetos e cena para foco automático e cor inteligente.",
                color = PixColors.TextSecondary,
                fontSize = 11.sp
            )
        }

        AnalogDialSlider(
            label = "Destaque no Sujeito (IA)",
            value = uiState.editState.aiSubjectPop,
            min = 0f,
            max = 1f,
            defaultValue = 0f,
            feedback = feedback,
            onValueChangeFinished = onCommit,
            onValueChange = { v ->
                if (v > 0.05f && result?.subjectMaskBitmap == null && !uiState.isAnalyzingAi) {
                    onRunAi()
                }
                onSubjectPopChange(v)
            }
        )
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(PixColors.Champagne)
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
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = PixColors.Void, modifier = Modifier.size(16.dp))
                    Text("Salvar Receita", color = PixColors.Void, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(PixColors.Card)
                    .border(0.75.dp, PixColors.Hairline, RoundedCornerShape(14.dp))
                    .clickable {
                        feedback.playUiPop()
                        onOpenImportDialog()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Importar", color = PixColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(recipes, key = { it.id }) { recipe ->
                val filterName = CameraFilters.findById(recipe.editState.filterId).name
                Column(
                    modifier = Modifier
                        .width(148.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(PixColors.Card)
                        .border(0.75.dp, PixColors.HairlineSubtle, RoundedCornerShape(16.dp))
                        .clickable { onApply(recipe) }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = recipe.tag.uppercase(),
                            color = PixColors.Champagne,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copiar código",
                                tint = PixColors.TextTertiary,
                                modifier = Modifier
                                    .size(15.dp)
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
                                    tint = PixColors.Danger.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { onDelete(recipe.id) }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = recipe.name,
                        color = PixColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    Text(
                        text = filterName,
                        color = PixColors.TextTertiary,
                        fontSize = 10.sp,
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
        containerColor = PixColors.Dock,
        title = { Text("Nova Receita", color = PixColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Salva filtro, ajustes finos, HSL, bokeh e fisheye para reutilizar em qualquer foto.",
                    color = PixColors.TextSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome da receita") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PixColors.Champagne,
                        focusedLabelColor = PixColors.Champagne,
                        focusedTextColor = PixColors.TextPrimary,
                        unfocusedTextColor = PixColors.TextPrimary
                    )
                )
                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("Estilo (ex: Retrato, Praia)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PixColors.Champagne,
                        focusedLabelColor = PixColors.Champagne,
                        focusedTextColor = PixColors.TextPrimary,
                        unfocusedTextColor = PixColors.TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onSave(name, tag) }) {
                Text("Salvar", color = PixColors.Champagne, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = PixColors.TextSecondary)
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
        containerColor = PixColors.Dock,
        title = { Text("Importar Receita", color = PixColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        error = false
                    },
                    label = { Text("Cole o código PIX1:...") },
                    isError = error,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PixColors.Champagne,
                        focusedLabelColor = PixColors.Champagne,
                        focusedTextColor = PixColors.TextPrimary,
                        unfocusedTextColor = PixColors.TextPrimary
                    )
                )
                if (error) {
                    Text("Código inválido.", color = PixColors.Danger, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (!onImport(code)) error = true }) {
                Text("Importar", color = PixColors.Champagne, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = PixColors.TextSecondary)
            }
        }
    )
}
