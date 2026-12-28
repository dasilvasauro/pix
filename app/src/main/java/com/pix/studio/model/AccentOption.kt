package com.pix.studio.model

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

data class PixAccentPalette(
    val fill: Color,
    val onFill: Color,
    val foreground: Color,
    val swatch: Color
)

enum class AccentOption(val id: String, val label: String) {
    SYSTEM("system", "Sistema"),
    NAVY("navy", "Azul Marinho"),
    WHITE("white", "Branco"),
    ORANGE("orange", "Laranja"),
    RED("red", "Vermelho"),
    YELLOW("yellow", "Amarelo");

    fun staticPalette(): PixAccentPalette = when (this) {
        SYSTEM, NAVY -> PixAccentPalette(
            fill = Color(0xFF13389C),
            onFill = Color(0xFFFFFFFF),
            foreground = Color(0xFF4D7CFE),
            swatch = Color(0xFF1A45BF)
        )
        WHITE -> PixAccentPalette(
            fill = Color(0xFFFFFFFF),
            onFill = Color(0xFF000000),
            foreground = Color(0xFFFFFFFF),
            swatch = Color(0xFFFFFFFF)
        )
        ORANGE -> PixAccentPalette(
            fill = Color(0xFFE8621A),
            onFill = Color(0xFF000000),
            foreground = Color(0xFFFF7A2F),
            swatch = Color(0xFFFF7A2F)
        )
        RED -> PixAccentPalette(
            fill = Color(0xFFD92638),
            onFill = Color(0xFFFFFFFF),
            foreground = Color(0xFFFF4D5E),
            swatch = Color(0xFFFF4D5E)
        )
        YELLOW -> PixAccentPalette(
            fill = Color(0xFFEAB308),
            onFill = Color(0xFF000000),
            foreground = Color(0xFFFFD43B),
            swatch = Color(0xFFFFD43B)
        )
    }

    companion object {
        fun fromId(id: String?): AccentOption =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

/**
 * Resolves the active accent palette.
 * When [AccentOption.SYSTEM] is selected, uses Android 12+ (One UI 9) Material You
 * dynamic accent if available and legible on AMOLED #000000; otherwise falls back to
 * strong high-contrast Navy Blue.
 */
fun resolvePixAccent(context: Context, option: AccentOption): PixAccentPalette {
    if (option != AccentOption.SYSTEM) {
        return option.staticPalette()
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return try {
            val dynamic = dynamicDarkColorScheme(context)
            val dynPrimary = dynamic.primary
            if (dynPrimary.luminance() >= 0.18f) {
                val onFill = if (dynPrimary.luminance() > 0.48f) Color.Black else Color.White
                PixAccentPalette(
                    fill = dynPrimary,
                    onFill = onFill,
                    foreground = dynPrimary,
                    swatch = dynPrimary
                )
            } else {
                AccentOption.NAVY.staticPalette()
            }
        } catch (_: Exception) {
            AccentOption.NAVY.staticPalette()
        }
    }
    return AccentOption.NAVY.staticPalette()
}

class PixPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pix_prefs", Context.MODE_PRIVATE)

    var accentOption: AccentOption
        get() = AccentOption.fromId(prefs.getString("accent_option", AccentOption.SYSTEM.id))
        set(value) { prefs.edit().putString("accent_option", value.id).apply() }

    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", true)
        set(value) { prefs.edit().putBoolean("sound_enabled", value).apply() }

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean("haptics_enabled", true)
        set(value) { prefs.edit().putBoolean("haptics_enabled", value).apply() }
}
