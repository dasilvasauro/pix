package com.pix.studio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.ui.theme.PixColors
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Tactile analog camera ruler dial slider with:
 *  - Precision tick ruler with illuminated active span
 *  - Magnetic snap-to-zero detent
 *  - Double-tap or value-pill tap to reset
 *  - ASMR mechanical click audio + Samsung haptic feedback on every detent step
 */
@Composable
fun AnalogDialSlider(
    label: String,
    value: Float,
    min: Float = -1f,
    max: Float = 1f,
    defaultValue: Float = 0f,
    feedback: AsmrFeedbackEngine,
    modifier: Modifier = Modifier,
    formatValue: (Float) -> String = { v ->
        val display = if (min < 0f) (v * 100f).roundToInt() else (v * 100f).roundToInt()
        if (display > 0 && min < 0f) "+$display" else "$display"
    },
    accentColor: Color = PixColors.Champagne,
    onValueChangeFinished: () -> Unit = {},
    onValueChange: (Float) -> Unit
) {
    val currentVal by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinish by rememberUpdatedState(onValueChangeFinished)

    var widthPx by remember { mutableFloatStateOf(1f) }
    var lastDetent by remember { mutableIntStateOf(0) }

    val range = (max - min).coerceAtLeast(0.0001f)
    val isModified = abs(value - defaultValue) > 0.005f
    val pillColor by animateColorAsState(
        targetValue = if (isModified) accentColor.copy(alpha = 0.2f) else PixColors.Card,
        label = "dialPillColor"
    )
    val valueTextColor by animateColorAsState(
        targetValue = if (isModified) accentColor else PixColors.TextSecondary,
        label = "dialValueColor"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                color = PixColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            )

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pillColor)
                    .border(0.75.dp, if (isModified) accentColor.copy(alpha = 0.45f) else PixColors.Hairline, CircleShape)
                    .clickable {
                        feedback.playDialZero()
                        currentOnChange(defaultValue)
                        currentOnFinish()
                    }
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formatValue(value),
                    color = valueTextColor,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(PixColors.Card.copy(alpha = 0.72f))
                .border(0.75.dp, PixColors.HairlineSubtle, RoundedCornerShape(14.dp))
                .onSizeChanged { size -> widthPx = size.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(min, max, defaultValue) {
                    detectTapGestures(
                        onDoubleTap = {
                            feedback.playDialZero()
                            currentOnChange(defaultValue)
                            currentOnFinish()
                        },
                        onTap = { offset ->
                            val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                            var raw = min + frac * range
                            if (abs(raw - defaultValue) < range * 0.028f) {
                                raw = defaultValue
                                feedback.playDialZero()
                            } else {
                                feedback.playDialTick(0.85f)
                            }
                            currentOnChange(raw)
                            currentOnFinish()
                        }
                    )
                }
                .pointerInput(min, max, defaultValue) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            lastDetent = (((currentVal - min) / range) * 40f).roundToInt()
                        },
                        onDragEnd = { currentOnFinish() },
                        onDragCancel = { currentOnFinish() },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val delta = (dragAmount / widthPx) * range * 0.92f
                            var next = (currentVal + delta).coerceIn(min, max)
                            val wasZero = abs(currentVal - defaultValue) < 0.002f
                            val snapWindow = range * 0.018f
                            if (abs(next - defaultValue) < snapWindow && !wasZero) {
                                next = defaultValue
                                feedback.playDialZero()
                                lastDetent = (((next - min) / range) * 40f).roundToInt()
                            } else {
                                val newDetent = (((next - min) / range) * 40f).roundToInt()
                                if (newDetent != lastDetent) {
                                    lastDetent = newDetent
                                    if (abs(next - defaultValue) < 0.004f) {
                                        feedback.playDialZero()
                                    } else {
                                        val intensity = 0.72f + 0.28f * (abs(next - defaultValue) / range)
                                        feedback.playDialTick(intensity)
                                    }
                                }
                            }
                            currentOnChange(next)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .padding(horizontal = 14.dp)
            ) {
                val w = size.width
                val h = size.height
                val cy = h / 2f
                val totalTicks = 40

                val normVal = ((value - min) / range).coerceIn(0f, 1f)
                val normDef = ((defaultValue - min) / range).coerceIn(0f, 1f)
                val valX = normVal * w
                val defX = normDef * w

                // Active glow rail
                val startRail = minOf(valX, defX)
                val endRail = maxOf(valX, defX)
                if (endRail - startRail > 1f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accentColor.copy(alpha = 0.35f), accentColor)
                        ),
                        start = Offset(startRail, cy),
                        end = Offset(endRail, cy),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Mechanical ruler ticks
                for (i in 0..totalTicks) {
                    val frac = i.toFloat() / totalTicks
                    val x = frac * w
                    val isMajor = i % 10 == 0
                    val isMid = i % 5 == 0
                    val isZero = abs(frac - normDef) < 0.015f
                    val inSpan = x in startRail..endRail && abs(value - defaultValue) > 0.005f

                    val tickH = when {
                        isZero -> h * 0.68f
                        isMajor -> h * 0.48f
                        isMid -> h * 0.34f
                        else -> h * 0.22f
                    }
                    val tickColor = when {
                        isZero && !isModified -> PixColors.Pearl.copy(alpha = 0.9f)
                        inSpan -> accentColor
                        isMajor -> PixColors.TextSecondary.copy(alpha = 0.62f)
                        else -> PixColors.TextTertiary.copy(alpha = 0.42f)
                    }
                    val stroke = if (isZero || isMajor) 1.6.dp.toPx() else 1.dp.toPx()
                    drawLine(
                        color = tickColor,
                        start = Offset(x, cy - tickH / 2f),
                        end = Offset(x, cy + tickH / 2f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }

                // Needle thumb indicator
                drawLine(
                    color = if (isModified) accentColor else PixColors.Pearl,
                    start = Offset(valX, cy - h * 0.40f),
                    end = Offset(valX, cy + h * 0.40f),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = PixColors.Void,
                    radius = 5.5.dp.toPx(),
                    center = Offset(valX, cy)
                )
                drawCircle(
                    color = if (isModified) accentColor else PixColors.Pearl,
                    radius = 3.8.dp.toPx(),
                    center = Offset(valX, cy)
                )
            }
        }
    }
}

@Composable
fun StudioToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (active) PixColors.Champagne else PixColors.Card,
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (active) PixColors.Void else PixColors.TextPrimary,
        label = "chipFg"
    )
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.75.dp,
                color = if (active) Color.Transparent else PixColors.Hairline,
                shape = CircleShape
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun VerticalDividerPill() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(PixColors.Hairline)
    )
}
