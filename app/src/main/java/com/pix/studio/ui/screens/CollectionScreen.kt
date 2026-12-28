package com.pix.studio.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.model.CollectionPhoto
import com.pix.studio.model.CollectionRepository
import com.pix.studio.model.PhotoFormatFilter
import com.pix.studio.ui.components.PixConfirmDialog
import com.pix.studio.ui.components.StudioTextTab
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CollectionScreen(
    photos: List<CollectionPhoto>,
    thumbnails: Map<String, Bitmap>,
    formatFilter: PhotoFormatFilter,
    selectedBatchIds: List<String>,
    feedback: AsmrFeedbackEngine,
    onBack: () -> Unit,
    onAddPhotos: () -> Unit,
    onSelectFilter: (PhotoFormatFilter) -> Unit,
    onOpenSinglePhoto: (CollectionPhoto) -> Unit,
    onToggleBatchSelection: (String) -> Unit,
    onClearBatchSelection: () -> Unit,
    onRemoveStaged: (String) -> Unit,
    onStartBatchEdit: () -> Unit
) {
    val accent = LocalPixAccent.current
    var batchMode by remember { mutableStateOf(selectedBatchIds.isNotEmpty()) }
    val activeBatchMode = batchMode || selectedBatchIds.isNotEmpty()
    var pendingRemoveStagedId by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (activeBatchMode) {
            batchMode = false
            onClearBatchSelection()
        } else {
            onBack()
        }
    }
    val filtered = remember(photos, formatFilter) {
        CollectionRepository.filterPhotos(photos, formatFilter)
    }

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
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(PixColors.Void, RectangleShape)
                        .border(0.75.dp, PixColors.Hairline, RectangleShape)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = PixColors.TextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = "COLEÇÃO",
                    color = PixColors.TextPrimary,
                    fontFamily = MichromaFont,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .background(
                            color = if (activeBatchMode) accent.fill else PixColors.Void,
                            shape = RectangleShape
                        )
                        .border(
                            width = 0.75.dp,
                            color = if (activeBatchMode) accent.foreground else PixColors.Hairline,
                            shape = RectangleShape
                        )
                        .clickable {
                            feedback.playUiPop()
                            if (activeBatchMode) {
                                batchMode = false
                                onClearBatchSelection()
                            } else {
                                batchMode = true
                            }
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (activeBatchMode) "SAIR LOTE" else "LOTE",
                        color = if (activeBatchMode) accent.onFill else PixColors.TextPrimary,
                        fontFamily = MichromaFont,
                        fontSize = 7.sp,
                        letterSpacing = 0.7.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .background(PixColors.Void, RectangleShape)
                        .border(0.75.dp, accent.foreground, RectangleShape)
                        .clickable {
                            feedback.playUiPop()
                            onAddPhotos()
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Adicionar",
                            tint = accent.foreground,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "ADICIONAR",
                            color = PixColors.TextPrimary,
                            fontFamily = MichromaFont,
                            fontSize = 7.sp,
                            letterSpacing = 0.7.sp
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

        // --- Format Filter Text Tabs ---
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(PhotoFormatFilter.entries) { filter ->
                StudioTextTab(
                    label = filter.label,
                    active = formatFilter == filter,
                    onClick = { onSelectFilter(filter) }
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = PixColors.HairlineSubtle)

        // --- Photo Grid or Empty State ---
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Collections,
                        contentDescription = null,
                        tint = PixColors.TextTertiary,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (photos.isEmpty()) "COLEÇÃO VAZIA" else "NENHUMA FOTO NESTE FORMATO",
                        color = PixColors.TextPrimary,
                        fontFamily = MichromaFont,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Fotos salvas no álbum PIX ou adicionadas à fila aparecem aqui.",
                        color = PixColors.TextSecondary,
                        fontFamily = MichromaFont,
                        fontSize = 8.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .background(accent.fill, RectangleShape)
                            .clickable {
                                feedback.playUiPop()
                                onAddPhotos()
                            }
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "ADICIONAR FOTOS À COLEÇÃO",
                            color = accent.onFill,
                            fontFamily = MichromaFont,
                            fontSize = 8.sp,
                            letterSpacing = 0.9.sp
                        )
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(filtered, key = { it.id }) { photo ->
                    val batchOrder = selectedBatchIds.indexOf(photo.id)
                    val isSelected = batchOrder >= 0
                    val thumb = thumbnails[photo.id]

                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .background(PixColors.Card, RectangleShape)
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (isSelected) accent.foreground else Color.Transparent,
                                shape = RectangleShape
                            )
                            .combinedClickable(
                                onClick = {
                                    if (activeBatchMode) {
                                        onToggleBatchSelection(photo.id)
                                    } else {
                                        onOpenSinglePhoto(photo)
                                    }
                                },
                                onLongClick = {
                                    batchMode = true
                                    onToggleBatchSelection(photo.id)
                                }
                            )
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = photo.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(accent.fill.copy(alpha = 0.22f))
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .background(accent.fill, RectangleShape)
                                    .border(0.75.dp, Color.White, RectangleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${batchOrder + 1}",
                                    color = accent.onFill,
                                    fontFamily = MichromaFont,
                                    fontSize = 9.sp
                                )
                            }
                        } else if (photo.isStaged && !activeBatchMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(20.dp)
                                    .background(PixColors.Void.copy(alpha = 0.85f), RectangleShape)
                                    .border(0.5.dp, PixColors.Hairline, RectangleShape)
                                    .clickable { pendingRemoveStagedId = photo.id },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remover",
                                    tint = PixColors.TextPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        // Corner format / staged tag
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(PixColors.Void.copy(alpha = 0.82f), RectangleShape)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = photo.formatTag,
                                    color = PixColors.TextPrimary,
                                    fontFamily = MichromaFont,
                                    fontSize = 6.sp
                                )
                            }
                            if (photo.isStaged) {
                                Box(
                                    modifier = Modifier
                                        .background(accent.fill.copy(alpha = 0.9f), RectangleShape)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "FILA",
                                        color = accent.onFill,
                                        fontFamily = MichromaFont,
                                        fontSize = 6.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Sticky Bottom Batch Bar ---
        if (selectedBatchIds.isNotEmpty()) {
            HorizontalDivider(thickness = 0.75.dp, color = accent.foreground)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PixColors.Void)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${selectedBatchIds.size}/${CollectionRepository.MAX_BATCH_SELECTION} SELECIONADAS",
                        color = PixColors.TextPrimary,
                        fontFamily = MichromaFont,
                        fontSize = 8.sp,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "LIMPAR",
                        color = PixColors.TextTertiary,
                        fontFamily = MichromaFont,
                        fontSize = 7.sp,
                        modifier = Modifier.clickable { onClearBatchSelection() }
                    )
                }

                Box(
                    modifier = Modifier
                        .background(accent.fill, RectangleShape)
                        .clickable {
                            feedback.playShutter()
                            onStartBatchEdit()
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = "EDITAR EM LOTE",
                        color = accent.onFill,
                        fontFamily = MichromaFont,
                        fontSize = 8.sp,
                        letterSpacing = 0.9.sp
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }

    pendingRemoveStagedId?.let { idToRemove ->
        PixConfirmDialog(
            title = "Remover da fila",
            message = "Deseja remover esta foto da fila da coleção? Ela não será apagada da sua galeria.",
            confirmLabel = "Remover",
            onConfirm = {
                pendingRemoveStagedId = null
                onRemoveStaged(idToRemove)
            },
            onDismiss = { pendingRemoveStagedId = null }
        )
    }
}
