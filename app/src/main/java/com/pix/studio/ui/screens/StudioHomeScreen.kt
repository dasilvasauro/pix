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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.model.CameraFilters
import com.pix.studio.model.Recipe
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors

/**
 * Pure VSCO AMOLED Black Home screen:
 *  - Straight architectural lines, 0dp square buttons, zero decorative clutter
 *  - Clean Settings icon top-right (no "STUDIO", no "ASMR" label)
 *  - Michroma typography throughout
 */
@Composable
fun StudioHomeScreen(
    recipes: List<Recipe>,
    hasActivePhoto: Boolean,
    hasCollageItems: Boolean,
    onOpenSettings: () -> Unit,
    onPickPhoto: () -> Unit,
    onResumeEditor: () -> Unit,
    onPickCollagePhotos: () -> Unit,
    onResumeCollage: () -> Unit,
    onRecipeClick: (Recipe) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PixColors.Void)
            .statusBarsPadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimalist top bar — Settings only on right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(PixColors.Void, RectangleShape)
                    .border(0.75.dp, PixColors.Hairline, RectangleShape)
                    .clickable { onOpenSettings() },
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

        // Stark AMOLED Hero with subtle straight architectural viewfinder brackets
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(210.dp)) {
                val len = 18.dp.toPx()
                val stroke = 1.dp.toPx()
                val c = PixColors.Hairline
                // Top-left
                drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke)
                drawLine(c, Offset(0f, 0f), Offset(0f, len), stroke)
                // Top-right
                drawLine(c, Offset(size.width, 0f), Offset(size.width - len, 0f), stroke)
                drawLine(c, Offset(size.width, 0f), Offset(size.width, len), stroke)
                // Bottom-left
                drawLine(c, Offset(0f, size.height), Offset(len, size.height), stroke)
                drawLine(c, Offset(0f, size.height), Offset(0f, size.height - len), stroke)
                // Bottom-right
                drawLine(c, Offset(size.width, size.height), Offset(size.width - len, size.height), stroke)
                drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - len), stroke)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "PIX",
                    color = PixColors.TextPrimary,
                    fontFamily = MichromaFont,
                    fontSize = 40.sp,
                    letterSpacing = 12.sp
                )
            }
        }

        // Straight-line lower action architecture
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Primary square action: EDITAR FOTO
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PixColors.Void, RectangleShape)
                    .border(1.dp, Color.White, RectangleShape)
                    .clickable { onPickPhoto() }
                    .padding(horizontal = 20.dp, vertical = 22.dp)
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
                            fontFamily = MichromaFont,
                            fontSize = 15.sp,
                            letterSpacing = 1.6.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Filtros · HSL · Bokeh · Fisheye",
                            color = PixColors.TextSecondary,
                            fontFamily = MichromaFont,
                            fontSize = 9.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.White, RectangleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Abrir foto",
                            tint = PixColors.Void,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Secondary sharp 2-column row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(PixColors.Void, RectangleShape)
                        .border(0.75.dp, PixColors.Hairline, RectangleShape)
                        .clickable { if (hasCollageItems) onResumeCollage() else onPickCollagePhotos() }
                        .padding(16.dp)
                ) {
                    Column {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = PixColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "POLAROIDS",
                            color = PixColors.TextPrimary,
                            fontFamily = MichromaFont,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (hasCollageItems) "Continuar" else "Colagem",
                            color = PixColors.TextSecondary,
                            fontFamily = MichromaFont,
                            fontSize = 9.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(PixColors.Void, RectangleShape)
                        .border(0.75.dp, PixColors.Hairline, RectangleShape)
                        .clickable { if (hasActivePhoto) onResumeEditor() else onPickPhoto() }
                        .padding(16.dp)
                ) {
                    Column {
                        Icon(
                            imageVector = if (hasActivePhoto) Icons.Rounded.Tune else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = PixColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (hasActivePhoto) "CONTINUAR" else "RECEITAS",
                            color = PixColors.TextPrimary,
                            fontFamily = MichromaFont,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (hasActivePhoto) "Ajuste ativo" else "${recipes.size} salvas",
                            color = PixColors.TextSecondary,
                            fontFamily = MichromaFont,
                            fontSize = 9.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(thickness = 0.75.dp, color = PixColors.HairlineSubtle)

            // Receitas Rápidas (clean straight rectangular cards)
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
                        fontFamily = MichromaFont,
                        fontSize = 9.sp,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "${recipes.size}",
                        color = PixColors.TextTertiary,
                        fontFamily = MichromaFont,
                        fontSize = 9.sp
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(recipes, key = { it.id }) { recipe ->
                        val filterName = CameraFilters.findById(recipe.editState.filterId).name
                        Box(
                            modifier = Modifier
                                .width(164.dp)
                                .background(PixColors.Void, RectangleShape)
                                .border(0.75.dp, PixColors.HairlineSubtle, RectangleShape)
                                .clickable { onRecipeClick(recipe) }
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = recipe.tag.uppercase(),
                                    color = PixColors.PetrolAccent,
                                    fontFamily = MichromaFont,
                                    fontSize = 7.sp,
                                    letterSpacing = 1.sp,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = recipe.name,
                                    color = PixColors.TextPrimary,
                                    fontFamily = MichromaFont,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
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
        }
    }
}
