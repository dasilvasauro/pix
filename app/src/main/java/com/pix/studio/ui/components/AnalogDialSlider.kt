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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure AMOLED straight-line analog dial slider synced to the active Pix accent color.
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
        val display = (v * 100f).roundToInt()
        if (display > 0 && min < 0f) "+$display" else "$display"
    },
    accentColor: Color = LocalPixAccent.current.foreground,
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
    val valueTextColor by animateColorAsState(
        targetValue = if (isModified) accentColor else PixColors.TextSecondary,
        label = "dialValueColor"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                color = if (isModified) PixColors.TextPrimary else PixColors.TextSecondary,
                fontFamily = MichromaFont,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
                maxLines = 1
            )

            Box(
                modifier = Modifier
                    .background(PixColors.Void, RectangleShape)
                    .border(
                        width = 0.75.dp,
                        color = if (isModified) accentColor else PixColors.Hairline,
                        shape = RectangleShape
                    )
                    .clickable {
                        feedback.playDialZero()
                        currentOnChange(defaultValue)
                        currentOnFinish()
                    }
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = formatValue(value),
                    color = valueTextColor,
                    fontFamily = MichromaFont,
                    fontSize = 9.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(PixColors.Void, RectangleShape)
                .border(0.75.dp, PixColors.HairlineSubtle, RectangleShape)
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
                    .height(28.dp)
                    .padding(horizontal = 12.dp)
            ) {
                val w = size.width
                val h = size.height
                val cy = h / 2f
                val totalTicks = 40

                val normVal = ((value - min) / range).coerceIn(0f, 1f)
                val normDef = ((defaultValue - min) / range).coerceIn(0f, 1f)
                val valX = normVal * w
                val defX = normDef * w
                val startRail = minOf(valX, defX)
                val endRail = maxOf(valX, defX)

                if (endRail - startRail > 1f) {
                    drawLine(
                        color = accentColor,
                        start = Offset(startRail, cy),
                        end = Offset(endRail, cy),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Square
                    )
                }

                for (i in 0..totalTicks) {
                    val frac = i.toFloat() / totalTicks
                    val x = frac * w
                    val isMajor = i % 10 == 0
                    val isMid = i % 5 == 0
                    val isZero = abs(frac - normDef) < 0.015f
                    val inSpan = x in startRail..endRail && abs(value - defaultValue) > 0.005f

                    val tickH = when {
                        isZero -> h * 0.72f
                        isMajor -> h * 0.50f
                        isMid -> h * 0.34f
                        else -> h * 0.20f
                    }
                    val tickColor = when {
                        isZero && !isModified -> Color.White.copy(alpha = 0.85f)
                        inSpan -> accentColor
                        isMajor -> PixColors.TextSecondary.copy(alpha = 0.65f)
                        else -> PixColors.TextTertiary.copy(alpha = 0.55f)
                    }
                    drawLine(
                        color = tickColor,
                        start = Offset(x, cy - tickH / 2f),
                        end = Offset(x, cy + tickH / 2f),
                        strokeWidth = if (isZero || isMajor) 1.4.dp.toPx() else 0.9.dp.toPx(),
                        cap = StrokeCap.Square
                    )
                }

                drawLine(
                    color = if (isModified) accentColor else Color.White,
                    start = Offset(valX, cy - h * 0.45f),
                    end = Offset(valX, cy + h * 0.45f),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Square
                )
            }
        }
    }
}

/**
 * Clean editorial text-only tab — no border box, no shadow.
 * Active state shows bright foreground + thin accent underline.
 */
@Composable
fun StudioTextTab(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasIndicator: Boolean = false,
    accentColor: Color = LocalPixAccent.current.foreground
) {
    val fg by animateColorAsState(
        targetValue = if (active) Color.White else PixColors.TextTertiary,
        label = "textTabFg"
    )
    Column(
        modifier = modifier
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(),
            color = fg,
            fontFamily = MichromaFont,
            fontSize = 8.sp,
            letterSpacing = 0.7.sp,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (active) 20.dp else if (hasIndicator) 8.dp else 0.dp)
                .height(1.5.dp)
                .background(
                    when {
                        active -> accentColor
                        hasIndicator -> accentColor.copy(alpha = 0.75f)
                        else -> Color.Transparent
                    }
                )
        )
    }
}

/**
 * Square bordered action chip used where explicit framed buttons are clearest.
 */
@Composable
fun StudioToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalPixAccent.current
    val fg by animateColorAsState(
        targetValue = if (active) Color.White else PixColors.TextTertiary,
        label = "chipFg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) accent.foreground else PixColors.HairlineSubtle,
        label = "chipBorder"
    )
    Box(
        modifier = modifier
            .background(PixColors.Void, RectangleShape)
            .border(
                width = if (active) 1.dp else 0.75.dp,
                color = borderColor,
                shape = RectangleShape
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.uppercase(),
            color = fg,
            fontFamily = MichromaFont,
            fontSize = 8.sp,
            letterSpacing = 0.5.sp,
            maxLines = 1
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
