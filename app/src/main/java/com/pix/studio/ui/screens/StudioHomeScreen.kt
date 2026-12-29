package com.pix.studio.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.model.CameraFilters
import com.pix.studio.model.Recipe
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors
import com.pix.studio.ui.theme.PixUiFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pure VSCO AMOLED Black scrollable Home screen:
 *  - Slow darkroom intro: "PIX" (Michroma) brightens slowly -> camera flash pulse
 *  - Menu buttons & Quick Recipes ONLY appear after the flash animation completes
 *  - Roboto Condensed typography across all UI controls
 */
@Composable
fun StudioHomeScreen(
    recipes: List<Recipe>,
    recipeThumbnails: Map<String, Bitmap>,
    collectionCount: Int,
    hasActivePhoto: Boolean,
    hasCollageItems: Boolean,
    hasPlayedLaunchFlash: Boolean,
    feedback: AsmrFeedbackEngine,
    onLaunchFlashFinished: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCollection: () -> Unit,
    onPickPhoto: () -> Unit,
    onResumeEditor: () -> Unit,
    onPickCollagePhotos: () -> Unit,
    onResumeCollage: () -> Unit,
    onRecipeClick: (Recipe) -> Unit
) {
    val accent = LocalPixAccent.current
    val scrollState = rememberScrollState()

    val logoAlpha = remember { Animatable(if (hasPlayedLaunchFlash) 1f else 0.08f) }
    val flashAlpha = remember { Animatable(0f) }
    val menuAlpha = remember { Animatable(if (hasPlayedLaunchFlash) 1f else 0f) }

    LaunchedEffect(hasPlayedLaunchFlash) {
        if (!hasPlayedLaunchFlash) {
            // Stage 1: PIX wordmark slowly brightens in the darkroom
            logoAlpha.animateTo(0.82f, tween(1300, easing = LinearOutSlowInEasing))
            delay(120)
            // Stage 2: Crisp camera flash pulse
            feedback.playShutter()
            launch {
                flashAlpha.animateTo(0.90f, tween(55, easing = FastOutSlowInEasing))
                flashAlpha.animateTo(0f, tween(460, easing = FastOutSlowInEasing))
            }
            launch {
                logoAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
            }
            delay(520)
            // Stage 3: Only NOW reveal menu buttons and quick recipes
            menuAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            onLaunchFlashFinished()
        } else {
            logoAlpha.snapTo(1f)
            flashAlpha.snapTo(0f)
            menuAlpha.snapTo(1f)
        }
    }

    val controlsInteractive = hasPlayedLaunchFlash || menuAlpha.value > 0.65f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PixColors.Void)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            // Minimalist top bar — Settings only on right (reveals after flash)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = menuAlpha.value }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(PixColors.Void, RectangleShape)
                        .border(0.75.dp, PixColors.Hairline, RectangleShape)
                        .clickable(enabled = controlsInteractive) { onOpenSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Configurações",
                        tint = PixColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stark AMOLED Hero with straight viewfinder corner brackets & Michroma brand mark
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(212.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(196.dp)) {
                    val len = 18.dp.toPx()
                    val stroke = 1.dp.toPx()
                    val c = PixColors.Hairline.copy(alpha = 0.25f + 0.75f * logoAlpha.value)
                    drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke)
                    drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke)
                    drawLine(c, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke)
                    drawLine(c, Offset(size.width, 0f), Offset(size.width, len), stroke)
                    drawLine(c, Offset(0f, size.height), Offset(len, size.height), stroke)
                    drawLine(c, Offset(0f, size.height), Offset(0f, size.height - len), stroke)
                    drawLine(c, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke)
                    drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke)
                }

                // Brand name stays in Michroma!
                Text(
                    text = "PIX",
                    color = PixColors.TextPrimary.copy(alpha = logoAlpha.value),
                    fontFamily = MichromaFont,
                    fontSize = 40.sp,
                    letterSpacing = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Straight-line lower action architecture — fades in strictly after launch flash
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = menuAlpha.value }
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PixColors.Void, RectangleShape)
                        .border(1.dp, accent.foreground, RectangleShape)
                        .clickable(enabled = controlsInteractive) { onPickPhoto() }
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EDITAR FOTO",
                                color = PixColors.TextPrimary,
                                fontFamily = PixUiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 1.6.sp
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = "174 filtros · HSL · Data analógica · Fisheye",
                                color = PixColors.TextSecondary,
                                fontFamily = PixUiFont,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(accent.fill, RectangleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Abrir foto",
                                tint = accent.onFill,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeActionTile(
                        icon = Icons.Rounded.Collections,
                        title = "COLEÇÃO",
                        subtitle = if (collectionCount > 0) "$collectionCount fotos" else "Álbum e lote",
                        enabled = controlsInteractive,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenCollection
                    )

                    HomeActionTile(
                        icon = Icons.Rounded.GridView,
                        title = "COLAGENS",
                        subtitle = if (hasCollageItems) "Continuar" else "Polaroids e molduras",
                        enabled = controlsInteractive,
                        modifier = Modifier.weight(1f),
                        onClick = { if (hasCollageItems) onResumeCollage() else onPickCollagePhotos() }
                    )
                }

                if (hasActivePhoto) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PixColors.Void, RectangleShape)
                            .border(0.75.dp, PixColors.Hairline, RectangleShape)
                            .clickable(enabled = controlsInteractive) { onResumeEditor() }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = accent.foreground,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "CONTINUAR EDIÇÃO",
                                    color = PixColors.TextPrimary,
                                    fontFamily = PixUiFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                            Text(
                                text = "ATIVA",
                                color = accent.foreground,
                                fontFamily = PixUiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

                // Receitas Rápidas with live cafe-reference / active-photo thumbnails
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECEITAS RÁPIDAS",
                            color = PixColors.TextSecondary,
                            fontFamily = PixUiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "${recipes.size}",
                            color = PixColors.TextTertiary,
                            fontFamily = PixUiFont,
                            fontSize = 11.sp
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(recipes, key = { it.id }) { recipe ->
                            val filterName = CameraFilters.findById(recipe.editState.filterId).name
                            val thumb = recipeThumbnails[recipe.id]
                            Column(
                                modifier = Modifier
                                    .width(120.dp)
                                    .background(PixColors.Void, RectangleShape)
                                    .border(0.75.dp, PixColors.HairlineSubtle, RectangleShape)
                                    .clickable(enabled = controlsInteractive) { onRecipeClick(recipe) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(88.dp)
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
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .background(PixColors.Void.copy(alpha = 0.80f), RectangleShape)
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = recipe.folder.uppercase(),
                                            color = accent.foreground,
                                            fontFamily = PixUiFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            letterSpacing = 0.6.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = recipe.name,
                                        color = PixColors.TextPrimary,
                                        fontFamily = PixUiFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = filterName,
                                        color = PixColors.TextTertiary,
                                        fontFamily = PixUiFont,
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Camera flash overlay on initial launch
        if (flashAlpha.value > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashAlpha.value))
            )
        }
    }
}

@Composable
private fun HomeActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .background(PixColors.Void, RectangleShape)
            .border(0.75.dp, PixColors.Hairline, RectangleShape)
            .clickable(enabled = enabled) { onClick() }
            .padding(16.dp)
    ) {
        Column {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PixColors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                color = PixColors.TextPrimary,
                fontFamily = PixUiFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 0.8.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = PixColors.TextSecondary,
                fontFamily = PixUiFont,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}
