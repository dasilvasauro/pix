package com.pix.studio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors

/**
 * Sleek architectural 2.dp top loading indicator shown globally whenever
 * PIX loads photos, analyzes light, exports, shares, or processes a batch.
 */
@Composable
fun PixTopLoadingBar(
    label: String?,
    progress: Float?,
    modifier: Modifier = Modifier
) {
    val accent = LocalPixAccent.current
    val visible = label != null

    val infiniteTransition = rememberInfiniteTransition(label = "pixTopLoader")
    val shimmerPos by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pixTopLoaderPos"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(180)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PixColors.Void.copy(alpha = 0.94f))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
            ) {
                drawRect(color = PixColors.HairlineStrong)
                if (progress != null) {
                    val clamped = progress.coerceIn(0f, 1f)
                    drawRect(
                        color = accent.foreground,
                        topLeft = Offset.Zero,
                        size = Size(size.width * clamped, size.height)
                    )
                } else {
                    val segW = size.width * 0.34f
                    val startX = shimmerPos * size.width
                    drawRect(
                        color = accent.foreground,
                        topLeft = Offset(startX, 0f),
                        size = Size(segW, size.height)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label.orEmpty().uppercase(),
                    color = PixColors.TextPrimary,
                    fontFamily = MichromaFont,
                    fontSize = 7.sp,
                    letterSpacing = 1.0.sp
                )
                if (progress != null) {
                    Text(
                        text = "${(progress.coerceIn(0f, 1f) * 100f).toInt()}%",
                        color = accent.foreground,
                        fontFamily = MichromaFont,
                        fontSize = 7.sp,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
    }
}
