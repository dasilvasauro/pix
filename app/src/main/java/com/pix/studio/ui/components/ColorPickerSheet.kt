package com.pix.studio.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors
import kotlin.math.roundToInt

/**
 * Full-range AMOLED RGB Color Picker:
 *  - Live preview square + exact #RRGGBB hex readout
 *  - Harmonious photo color suggestions (derived from collage images) + studio swatches
 *  - Interactive full-spectrum Hue Strip
 *  - 3 visual R / G / B (0–255) gradient bars allowing literally ANY RGB color.
 */
@Composable
fun StudioColorEditor(
    title: String,
    selectedColorArgb: Int,
    studioSwatches: List<Int>,
    extractedColors: List<Int>,
    feedback: AsmrFeedbackEngine,
    harmoniousColors: List<Int> = emptyList(),
    onColorSelected: (Int) -> Unit
) {
    val r = AndroidColor.red(selectedColorArgb)
    val g = AndroidColor.green(selectedColorArgb)
    val b = AndroidColor.blue(selectedColorArgb)
    val hex = String.format("#%02X%02X%02X", r, g, b)
    val suggestions = if (harmoniousColors.isNotEmpty()) harmoniousColors else extractedColors

    Column(modifier = Modifier.fillMaxWidth()) {
        // Header with live preview square + hex code
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title.uppercase(),
                color = PixColors.TextSecondary,
                fontFamily = MichromaFont,
                fontSize = 8.sp,
                letterSpacing = 1.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = hex,
                    color = PixColors.TextPrimary,
                    fontFamily = MichromaFont,
                    fontSize = 8.sp,
                    letterSpacing = 0.8.sp
                )
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 16.dp)
                        .background(Color(selectedColorArgb), RectangleShape)
                        .border(0.75.dp, Color.White, RectangleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Studio presets
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(studioSwatches) { argb ->
                val active = argb == selectedColorArgb
                Box(
                    modifier = Modifier
                        .size(if (active) 24.dp else 21.dp)
                        .background(Color(argb), RectangleShape)
                        .border(
                            width = if (active) 1.5.dp else 0.75.dp,
                            color = if (active) Color.White else PixColors.Hairline,
                            shape = RectangleShape
                        )
                        .clickable {
                            feedback.playDialTick(0.9f)
                            onColorSelected(argb)
                        }
                )
            }
        }

        // Photo-derived harmonious suggestions
        if (suggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "DA FOTO",
                    color = PixColors.TextTertiary,
                    fontFamily = MichromaFont,
                    fontSize = 7.sp,
                    letterSpacing = 0.8.sp
                )
                suggestions.forEach { argb ->
                    val active = argb == selectedColorArgb
                    Box(
                        modifier = Modifier
                            .size(if (active) 21.dp else 18.dp)
                            .background(Color(argb), RectangleShape)
                            .border(
                                width = if (active) 1.5.dp else 0.75.dp,
                                color = if (active) Color.White else PixColors.Hairline,
                                shape = RectangleShape
                            )
                            .clickable {
                                feedback.playDialTick(0.85f)
                                onColorSelected(argb)
                            }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Full-spectrum Hue Strip for rapid color selection
        val hsv = FloatArray(3).also { AndroidColor.colorToHSV(selectedColorArgb, it) }
        HueSpectrumStrip(
            hueDeg = hsv[0],
            feedback = feedback,
            onHueChange = { newHue ->
                val s = if (hsv[1] < 0.15f) 0.72f else hsv[1]
                val v = if (hsv[2] < 0.18f) 0.86f else hsv[2]
                onColorSelected(AndroidColor.HSVToColor(floatArrayOf(newHue, s, v)))
            }
        )

        Spacer(modifier = Modifier.height(7.dp))

        // True RGB 0-255 Gradient Sliders
        RgbGradientSlider(
            channel = "R",
            value = r,
            startColor = Color(0, g, b),
            endColor = Color(255, g, b),
            feedback = feedback
        ) { nextR ->
            onColorSelected(AndroidColor.rgb(nextR, g, b))
        }
        Spacer(modifier = Modifier.height(5.dp))
        RgbGradientSlider(
            channel = "G",
            value = g,
            startColor = Color(r, 0, b),
            endColor = Color(r, 255, b),
            feedback = feedback
        ) { nextG ->
            onColorSelected(AndroidColor.rgb(r, nextG, b))
        }
        Spacer(modifier = Modifier.height(5.dp))
        RgbGradientSlider(
            channel = "B",
            value = b,
            startColor = Color(r, g, 0),
            endColor = Color(r, g, 255),
            feedback = feedback
        ) { nextB ->
            onColorSelected(AndroidColor.rgb(r, g, nextB))
        }
    }
}

@Composable
private fun HueSpectrumStrip(
    hueDeg: Float,
    feedback: AsmrFeedbackEngine,
    onHueChange: (Float) -> Unit
) {
    val currentOnChange by rememberUpdatedState(onHueChange)
    val rainbow = listOf(
        Color(0xFFFF0000),
        Color(0xFFFFFF00),
        Color(0xFF00FF00),
        Color(0xFF00FFFF),
        Color(0xFF0000FF),
        Color(0xFFFF00FF),
        Color(0xFFFF0000)
    )
    var lastBucket = -1

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp)
            .border(0.75.dp, PixColors.Hairline, RectangleShape)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val frac = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                    feedback.playDialTick(0.7f)
                    currentOnChange(frac * 360f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val bucket = (frac * 24f).toInt()
                    if (bucket != lastBucket) {
                        lastBucket = bucket
                        feedback.playDialTick(0.55f)
                    }
                    currentOnChange(frac * 360f)
                }
            }
    ) {
        drawRect(brush = Brush.horizontalGradient(rainbow))
        val markerX = ((hueDeg / 360f).coerceIn(0f, 1f)) * size.width
        drawRect(
            color = Color.Black,
            topLeft = Offset(markerX - 3f, 0f),
            size = Size(6f, size.height)
        )
        drawRect(
            color = Color.White,
            topLeft = Offset(markerX - 1.5f, 0f),
            size = Size(3f, size.height)
        )
    }
}

@Composable
private fun RgbGradientSlider(
    channel: String,
    value: Int,
    startColor: Color,
    endColor: Color,
    feedback: AsmrFeedbackEngine,
    onValueChange: (Int) -> Unit
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    var lastBucket = value / 12

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = channel,
            color = PixColors.TextPrimary,
            fontFamily = MichromaFont,
            fontSize = 8.sp,
            modifier = Modifier.width(12.dp)
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(16.dp)
                .border(0.75.dp, PixColors.Hairline, RectangleShape)
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val v = ((pos.x / size.width.toFloat()).coerceIn(0f, 1f) * 255f).roundToInt()
                        feedback.playDialTick(0.65f)
                        currentOnChange(v)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val v = ((change.position.x / size.width.toFloat()).coerceIn(0f, 1f) * 255f).roundToInt()
                        if (v / 12 != lastBucket) {
                            lastBucket = v / 12
                            feedback.playDialTick(0.50f)
                        }
                        currentOnChange(v)
                    }
                }
        ) {
            drawRect(brush = Brush.horizontalGradient(listOf(startColor, endColor)))
            val frac = (value / 255f).coerceIn(0f, 1f)
            val markerX = frac * size.width
            drawRect(
                color = Color.Black,
                topLeft = Offset(markerX - 3f, 0f),
                size = Size(6f, size.height)
            )
            drawRect(
                color = Color.White,
                topLeft = Offset(markerX - 1.5f, 0f),
                size = Size(3f, size.height)
            )
            drawRect(
                color = PixColors.HairlineStrong,
                topLeft = Offset.Zero,
                size = size,
                style = Stroke(width = 0.75f)
            )
        }
        Text(
            text = value.toString().padStart(3, ' '),
            color = PixColors.TextSecondary,
            fontFamily = MichromaFont,
            fontSize = 8.sp,
            modifier = Modifier.width(26.dp)
        )
    }
}
