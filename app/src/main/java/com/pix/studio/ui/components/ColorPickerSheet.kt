package com.pix.studio.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.ui.theme.PixColors

/**
 * Refined border & canvas color editor with Studio swatches,
 * auto-extracted photo tones, and custom HSV analog dials.
 */
@Composable
fun StudioColorEditor(
    title: String,
    selectedColorArgb: Int,
    studioSwatches: List<Int>,
    extractedColors: List<Int>,
    feedback: AsmrFeedbackEngine,
    onColorSelected: (Int) -> Unit
) {
    val hsvInit = remember(selectedColorArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(selectedColorArgb, it) }
    }
    val initialHue = remember { hsvInit[0] / 360f }
    var hue by remember(selectedColorArgb) { mutableFloatStateOf(hsvInit[0] / 360f) }
    var sat by remember(selectedColorArgb) { mutableFloatStateOf(hsvInit[1]) }
    var brightness by remember(selectedColorArgb) { mutableFloatStateOf(hsvInit[2]) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            color = PixColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(studioSwatches) { argb ->
                val active = argb == selectedColorArgb
                Box(
                    modifier = Modifier
                        .size(if (active) 34.dp else 30.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (active) 2.2.dp else 0.8.dp,
                            color = if (active) PixColors.Champagne else PixColors.Hairline,
                            shape = CircleShape
                        )
                        .clickable {
                            feedback.playDialTick(0.9f)
                            onColorSelected(argb)
                        }
                )
            }
        }

        if (extractedColors.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "DO ENSAIO",
                    color = PixColors.TextTertiary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
                extractedColors.forEach { argb ->
                    val active = argb == selectedColorArgb
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (active) 2.dp else 0.8.dp,
                                color = if (active) PixColors.Champagne else PixColors.Hairline,
                                shape = CircleShape
                            )
                            .clickable {
                                feedback.playDialTick(0.85f)
                                onColorSelected(argb)
                            }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        AnalogDialSlider(
            label = "Tom da Cor",
            value = hue,
            min = 0f,
            max = 1f,
            defaultValue = initialHue,
            feedback = feedback,
            formatValue = { "${(it * 360f).toInt()}°" },
            accentColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue * 360f, 0.72f, 0.92f)))
        ) { next ->
            hue = next
            onColorSelected(AndroidColor.HSVToColor(floatArrayOf(hue * 360f, sat, brightness)))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                AnalogDialSlider(
                    label = "Saturação",
                    value = sat,
                    min = 0f,
                    max = 1f,
                    defaultValue = 0.08f,
                    feedback = feedback
                ) { next ->
                    sat = next
                    onColorSelected(AndroidColor.HSVToColor(floatArrayOf(hue * 360f, sat, brightness)))
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                AnalogDialSlider(
                    label = "Brilho",
                    value = brightness,
                    min = 0.06f,
                    max = 1f,
                    defaultValue = 0.96f,
                    feedback = feedback
                ) { next ->
                    brightness = next
                    onColorSelected(AndroidColor.HSVToColor(floatArrayOf(hue * 360f, sat, brightness)))
                }
            }
        }
    }
}
