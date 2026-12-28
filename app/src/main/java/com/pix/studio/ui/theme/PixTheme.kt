package com.pix.studio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pix.studio.R

val MichromaFont = FontFamily(
    Font(R.font.michroma_regular, FontWeight.Normal)
)

/**
 * Pure VSCO AMOLED Black design system with straight architectural lines,
 * restrained monochrome hierarchy, subtle petrol-blue accent, and Michroma typography.
 */
object PixColors {
    val Void = Color(0xFF000000)
    val CanvasBg = Color(0xFF000000)
    val Dock = Color(0xFF000000)
    val DockGlass = Color(0xFF000000)
    val Card = Color(0xFF070708)
    val CardElevated = Color(0xFF0E0E10)
    val Hairline = Color(0xFF2A2A2E)
    val HairlineSubtle = Color(0xFF1A1A1E)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF8A8A92)
    val TextTertiary = Color(0xFF4A4A52)

    val Petrol = Color(0xFF0F4C5C)
    val PetrolAccent = Color(0xFF2A8A9E)
    // Minimal monochrome primary accent (maps cleanly across components)
    val Champagne = Color(0xFFFFFFFF)
    val ChampagneSoft = Color(0x00000000)
    val Pearl = Color(0xFFFFFFFF)
    val Danger = Color(0xFFD65A62)
    val Success = Color(0xFF6BA884)
}

object PixRadii {
    val Dock = 0.dp
    val Card = 0.dp
    val Thumb = 0.dp
    val Pill = 0.dp
}

private val PixDarkScheme = darkColorScheme(
    primary = PixColors.TextPrimary,
    onPrimary = PixColors.Void,
    secondary = PixColors.PetrolAccent,
    onSecondary = PixColors.Void,
    background = PixColors.Void,
    onBackground = PixColors.TextPrimary,
    surface = PixColors.Void,
    onSurface = PixColors.TextPrimary,
    surfaceVariant = PixColors.Card,
    onSurfaceVariant = PixColors.TextSecondary,
    outline = PixColors.Hairline,
    error = PixColors.Danger
)

private val PixShapes = Shapes(
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp)
)

private val PixTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = MichromaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        letterSpacing = 8.sp,
        color = PixColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = MichromaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        letterSpacing = 1.sp,
        color = PixColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = MichromaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        letterSpacing = 0.5.sp,
        color = PixColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = MichromaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = PixColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = MichromaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        color = PixColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = MichromaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        color = PixColors.TextSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = MichromaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp,
        color = PixColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = MichromaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        letterSpacing = 0.4.sp,
        color = PixColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = MichromaFont,
        fontWeight = FontWeight.Normal,
        fontSize = 8.sp,
        letterSpacing = 0.5.sp,
        color = PixColors.TextSecondary
    )
)

@Composable
fun PixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixDarkScheme,
        shapes = PixShapes,
        typography = PixTypography
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides PixTypography.bodyMedium,
            content = content
        )
    }
}
