package com.pix.studio.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.feedback.AsmrFeedbackEngine
import com.pix.studio.ui.theme.LocalPixAccent
import com.pix.studio.ui.theme.MichromaFont
import com.pix.studio.ui.theme.PixColors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Interactive 3D-shaded spherical trackball / joystick for choosing the focal center
 * of the Fisheye optical distortion, paired with a quick CENTRALIZAR reset button.
 */
@Composable
fun FisheyeTrackball3D(
    centerX: Float,
    centerY: Float,
    feedback: AsmrFeedbackEngine,
    onCenterChanged: (Float, Float) -> Unit,
    onCenterReset: () -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalPixAccent.current
    val currentX by rememberUpdatedState(centerX)
    val currentY by rememberUpdatedState(centerY)
    val currentOnChange by rememberUpdatedState(onCenterChanged)
    val currentOnCommit by rememberUpdatedState(onCommit)
    var lastTickPos by remember { mutableStateOf(Offset(centerX, centerY)) }
    var snappedToCenter by remember { mutableStateOf(true) }

    val isCentered = abs(centerX - 0.5f) < 0.015f && abs(centerY - 0.5f) < 0.015f
    val relX = ((centerX - 0.5f) * 200f).toInt()
    val relY = ((centerY - 0.5f) * 200f).toInt()

    fun updateFromPointer(pos: Offset, sizePx: Float) {
        val half = sizePx / 2f
        val maxR = half * 0.86f
        val dx = (pos.x - half) / maxR
        val dy = (pos.y - half) / maxR
        val dist = hypot(dx, dy)
        val clampedDx = if (dist > 1f) dx / dist else dx
        val clampedDy = if (dist > 1f) dy / dist else dy

        var nx = 0.5f + clampedDx * 0.38f
        var ny = 0.5f + clampedDy * 0.38f

        // Magnetic detent at true image center (0.5, 0.5)
        val nearCenter = abs(nx - 0.5f) < 0.025f && abs(ny - 0.5f) < 0.025f
        if (nearCenter) {
            nx = 0.5f
            ny = 0.5f
            if (!snappedToCenter) {
                snappedToCenter = true
                feedback.playDialZero()
            }
        } else {
            snappedToCenter = false
            val step = hypot(nx - lastTickPos.x, ny - lastTickPos.y)
            if (step > 0.045f) {
                lastTickPos = Offset(nx, ny)
                feedback.playDialTick(0.65f)
            }
        }
        currentOnChange(nx.coerceIn(0.12f, 0.88f), ny.coerceIn(0.12f, 0.88f))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(PixColors.Void, RectangleShape)
            .border(0.75.dp, PixColors.Hairline, RectangleShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { pos ->
                            updateFromPointer(pos, size.width.toFloat())
                            currentOnCommit()
                        },
                        onDoubleTap = {
                            feedback.playDialZero()
                            onCenterReset()
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            lastTickPos = Offset(currentX, currentY)
                            updateFromPointer(pos, size.width.toFloat())
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            updateFromPointer(change.position, size.width.toFloat())
                        },
                        onDragEnd = { currentOnCommit() },
                        onDragCancel = { currentOnCommit() }
                    )
                }
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                if (size.minDimension <= 2f) return@Canvas
                val r = size.minDimension * 0.44f
                val cx = size.width / 2f
                val cy = size.height / 2f
                val center = Offset(cx, cy)

                // Normalized joystick displacement (-1..1) mapped onto sphere surface
                val nx = ((centerX - 0.5f) / 0.38f).coerceIn(-1f, 1f)
                val ny = ((centerY - 0.5f) / 0.38f).coerceIn(-1f, 1f)
                val mag = hypot(nx, ny)
                val jx = if (mag > 1f) nx / mag else nx
                val jy = if (mag > 1f) ny / mag else ny
                val focusPx = Offset(cx + jx * r * 0.72f, cy + jy * r * 0.72f)

                // Recessed square housing corners / crosshair behind sphere
                drawLine(PixColors.Hairline, Offset(cx - r * 1.12f, cy), Offset(cx + r * 1.12f, cy), 1f)
                drawLine(PixColors.Hairline, Offset(cx, cy - r * 1.12f), Offset(cx, cy + r * 1.12f), 1f)

                // Deep matte 3D sphere body with directional studio lighting shifted toward focal dot
                val lightCenter = Offset(
                    cx - r * 0.28f + jx * r * 0.25f,
                    cy - r * 0.30f + jy * r * 0.25f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF4A4A54),
                            Color(0xFF232329),
                            Color(0xFF0E0E12),
                            Color(0xFF040406)
                        ),
                        center = lightCenter,
                        radius = r * 1.32f
                    ),
                    radius = r,
                    center = center
                )

                // Curved 3D latitude & longitude meridian arcs bending toward the active center
                val meridianColor = Color.White.copy(alpha = 0.20f)
                for (band in listOf(-0.55f, 0f, 0.55f)) {
                    // Horizontal curved latitude line
                    val yOff = band * r * 0.78f
                    val halfSpan = sqrt((r * r - yOff * yOff).coerceAtLeast(0f))
                    val pathH = Path().apply {
                        moveTo(cx - halfSpan, cy + yOff)
                        quadraticBezierTo(
                            cx + jx * r * 0.32f,
                            cy + yOff + jy * r * 0.36f,
                            cx + halfSpan,
                            cy + yOff
                        )
                    }
                    drawPath(pathH, color = meridianColor, style = Stroke(width = if (band == 0f) 1.3f else 0.8f))

                    // Vertical curved longitude line
                    val xOff = band * r * 0.78f
                    val halfSpanV = sqrt((r * r - xOff * xOff).coerceAtLeast(0f))
                    val pathV = Path().apply {
                        moveTo(cx + xOff, cy - halfSpanV)
                        quadraticBezierTo(
                            cx + xOff + jx * r * 0.36f,
                            cy + jy * r * 0.32f,
                            cx + xOff,
                            cy + halfSpanV
                        )
                    }
                    drawPath(pathV, color = meridianColor, style = Stroke(width = if (band == 0f) 1.3f else 0.8f))
                }

                // True geometric center reticle (0.5, 0.5)
                drawLine(Color.White.copy(alpha = 0.40f), Offset(cx - 5f, cy), Offset(cx + 5f, cy), 1.2f)
                drawLine(Color.White.copy(alpha = 0.40f), Offset(cx, cy - 5f), Offset(cx, cy + 5f), 1.2f)

                // Specular glass dome rim & reflection
                drawCircle(
                    color = PixColors.HairlineStrong,
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.4f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(cx - r * 0.36f, cy - r * 0.36f),
                        radius = r * 0.38f
                    ),
                    radius = r * 0.38f,
                    center = Offset(cx - r * 0.36f, cy - r * 0.36f)
                )

                // Vector tether from true center to focal point
                if (!isCentered) {
                    drawLine(
                        color = accent.foreground.copy(alpha = 0.75f),
                        start = center,
                        end = focusPx,
                        strokeWidth = 1.8f
                    )
                }

                // Active focal point puck
                drawCircle(
                    color = Color.Black.copy(alpha = 0.7f),
                    radius = 9.5f,
                    center = focusPx
                )
                drawCircle(
                    color = if (isCentered) Color.White else accent.foreground,
                    radius = 6.5f,
                    center = focusPx
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.2f,
                    center = focusPx
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "CENTRO DO FISHEYE",
                color = PixColors.TextPrimary,
                fontFamily = MichromaFont,
                fontSize = 8.sp,
                letterSpacing = 0.9.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Arraste a esfera 3D ou toque na foto para mover o ponto focal.",
                color = PixColors.TextSecondary,
                fontFamily = MichromaFont,
                fontSize = 7.sp,
                lineHeight = 11.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "X ${if (relX >= 0) "+" else ""}$relX",
                    color = accent.foreground,
                    fontFamily = MichromaFont,
                    fontSize = 8.sp
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "Y ${if (relY >= 0) "+" else ""}$relY",
                    color = accent.foreground,
                    fontFamily = MichromaFont,
                    fontSize = 8.sp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .background(
                        color = if (isCentered) PixColors.Void else accent.fill,
                        shape = RectangleShape
                    )
                    .border(
                        width = 0.75.dp,
                        color = if (isCentered) PixColors.HairlineStrong else accent.foreground,
                        shape = RectangleShape
                    )
                    .clickable {
                        feedback.playDialZero()
                        onCenterReset()
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "CENTRALIZAR",
                    color = if (isCentered) PixColors.TextSecondary else accent.onFill,
                    fontFamily = MichromaFont,
                    fontSize = 7.sp,
                    letterSpacing = 0.9.sp
                )
            }
        }
    }
}
