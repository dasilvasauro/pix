package com.pix.studio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * PIX Dark Studio palette harmonized with Samsung One UI 9 concentric curves
 * and VSCO editorial minimalism.
 */
object PixColors {
    val Void = Color(0xFF08080A)
    val CanvasBg = Color(0xFF0C0C0F)
    val Dock = Color(0xFF141418)
    val DockGlass = Color(0xE816161B)
    val Card = Color(0xFF1E1E25)
    val CardElevated = Color(0xFF282832)
    val Hairline = Color(0x1FFFFFFF)
    val HairlineSubtle = Color(0x12FFFFFF)

    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF9898A3)
    val TextTertiary = Color(0xFF64646E)

    val Champagne = Color(0xFFD8C7B0)
    val ChampagneSoft = Color(0x33D8C7B0)
    val Pearl = Color(0xFFF2F2F5)
    val Danger = Color(0xFFE06C75)
    val Success = Color(0xFF8CC0A0)
}

object PixRadii {
    val Dock = 28.dp        // Outer One UI 9 panel
    val Card = 20.dp        // Inner nested card
    val Thumb = 14.dp       // Filter thumbnail / swatch
    val Pill = 100.dp       // Floating pill buttons
}

private val PixDarkScheme = darkColorScheme(
    primary = PixColors.Champagne,
    onPrimary = PixColors.Void,
    secondary = PixColors.Pearl,
    onSecondary = PixColors.Void,
    background = PixColors.Void,
    onBackground = PixColors.TextPrimary,
    surface = PixColors.Dock,
    onSurface = PixColors.TextPrimary,
    surfaceVariant = PixColors.Card,
    onSurfaceVariant = PixColors.TextSecondary,
    outline = PixColors.Hairline,
    error = PixColors.Danger
)

private val PixShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

private val PixTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 34.sp,
        letterSpacing = 6.sp,
        color = PixColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = (-0.2).sp,
        color = PixColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        color = PixColors.TextPrimary
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp,
        color = PixColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.3.sp,
        color = PixColors.TextSecondary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = PixColors.TextSecondary
    )
)

@Composable
fun PixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixDarkScheme,
        shapes = PixShapes,
        typography = PixTypography,
        content = content
    )
}
