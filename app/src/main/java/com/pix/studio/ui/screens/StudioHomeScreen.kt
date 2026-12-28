package com.pix.studio.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.model.CameraFilters
import com.pix.studio.model.Recipe
import com.pix.studio.ui.theme.PixColors
import com.pix.studio.ui.theme.PixRadii

/**
 * One UI 9 Two-Hemisphere Home Studio:
 *  - Upper viewing hemisphere: editorial PIX wordmark & minimalist aperture ambiance
 *  - Lower thumb-friendly interaction hemisphere: quick hero cards & Recipes carousel
 */
@Composable
fun StudioHomeScreen(
    soundEnabled: Boolean,
    recipes: List<Recipe>,
    hasActivePhoto: Boolean,
    hasCollageItems: Boolean,
    onToggleSound: () -> Unit,
    onPickPhoto: () -> Unit,
    onResumeEditor: () -> Unit,
    onPickCollagePhotos: () -> Unit,
    onResumeCollage: () -> Unit,
    onRecipeClick: (Recipe) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0A0D),
                        Color(0xFF070709),
                        Color(0xFF0E0E12)
                    )
                )
            )
    ) {
        // Subtle editorial concentric aperture aura in upper viewing space
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .align(Alignment.TopCenter)
        ) {
            val center = Offset(size.width / 2f, size.height * 0.56f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PixColors.Champagne.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.65f
                ),
                radius = size.minDimension * 0.65f,
                center = center
            )
            drawCircle(
                color = PixColors.HairlineSubtle,
                radius = size.minDimension * 0.30f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = PixColors.Champagne.copy(alpha = 0.14f),
                radius = size.minDimension * 0.18f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimalist top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(PixColors.Champagne)
                    )
                    Text(
                        text = "STUDIO",
                        color = PixColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.4.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PixColors.Card)
                        .border(0.75.dp, PixColors.Hairline, CircleShape)
                        .clickable { onToggleSound() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "ASMR",
                            tint = if (soundEnabled) PixColors.Champagne else PixColors.TextTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (soundEnabled) "ASMR" else "MUDO",
                            color = if (soundEnabled) PixColors.TextPrimary else PixColors.TextTertiary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            // One UI 9 Upper Viewing Hemisphere: Hero Title
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PIX",
                    color = PixColors.TextPrimary,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.ExtraLight,
                    letterSpacing = 16.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Fotografia, cor e polaroids analógicas",
                    color = PixColors.TextSecondary,
                    fontSize = 13.sp,
                    letterSpacing = 0.4.sp
                )
            }

            // One UI 9 Lower Interaction Hemisphere: Thumb-friendly rounded action blocks
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Primary Action: Edit Photo
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(PixRadii.Dock))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF232229), Color(0xFF17171D))
                            )
                        )
                        .border(0.9.dp, PixColors.Champagne.copy(alpha = 0.28f), RoundedCornerShape(PixRadii.Dock))
                        .clickable { onPickPhoto() }
                        .padding(22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(PixColors.ChampagneSoft)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "EDITOR GPU · COR & FILTROS",
                                    color = PixColors.Champagne,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Editar Foto",
                                color = PixColors.TextPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Filtros iPhone & analógicos, HSL, Bokeh e Fisheye",
                                color = PixColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(PixColors.Champagne),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Abrir foto",
                                tint = PixColors.Void,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // Secondary Action Row: Collage & Resume
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(PixRadii.Card))
                            .background(PixColors.Dock)
                            .border(0.75.dp, PixColors.Hairline, RoundedCornerShape(PixRadii.Card))
                            .clickable { if (hasCollageItems) onResumeCollage() else onPickCollagePhotos() }
                            .padding(18.dp)
                    ) {
                        Column {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = null,
                                tint = PixColors.Pearl,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Polaroids",
                                color = PixColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (hasCollageItems) "Continuar colagem" else "Colagem & molduras",
                                color = PixColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(PixRadii.Card))
                            .background(PixColors.Dock)
                            .border(0.75.dp, PixColors.Hairline, RoundedCornerShape(PixRadii.Card))
                            .clickable {
                                if (hasActivePhoto) onResumeEditor() else onPickPhoto()
                            }
                            .padding(18.dp)
                    ) {
                        Column {
                            Icon(
                                imageVector = if (hasActivePhoto) Icons.Rounded.Tune else Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = PixColors.Champagne,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (hasActivePhoto) "Continuar" else "Receitas",
                                color = PixColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (hasActivePhoto) "Voltar ao ajuste" else "${recipes.size} estilos prontos",
                                color = PixColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Quick Recipes Carousel
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECEITAS RÁPIDAS",
                            color = PixColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "${recipes.size} salvas",
                            color = PixColors.TextTertiary,
                            fontSize = 11.sp
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(recipes, key = { it.id }) { recipe ->
                            val filterName = CameraFilters.findById(recipe.editState.filterId).name
                            Box(
                                modifier = Modifier
                                    .width(150.dp)
                                    .clip(RoundedCornerShape(PixRadii.Thumb + 2.dp))
                                    .background(PixColors.Card)
                                    .border(0.75.dp, PixColors.HairlineSubtle, RoundedCornerShape(PixRadii.Thumb + 2.dp))
                                    .clickable { onRecipeClick(recipe) }
                                    .padding(14.dp)
                            ) {
                                Column {
                                    Text(
                                        text = recipe.tag.uppercase(),
                                        color = PixColors.Champagne,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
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
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
