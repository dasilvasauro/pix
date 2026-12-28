package com.pix.studio.model

enum class FilterCategory(val label: String) {
    CAMERAS("Câmeras"),
    RETRATO("Retrato"),
    CINEMA("Cinema"),
    VINTAGE("Vintage"),
    SEPIA("Sépia"),
    PB("P&B")
}

data class CameraFilterPreset(
    val id: String,
    val name: String,
    val category: FilterCategory,
    val subtitle: String,
    val badge: String? = null,
    // Row-major 3x3 RGB color matrix
    val colorMatrix3x3: FloatArray = IDENTITY_3X3,
    val warmth: Float = 0f,
    val tint: Float = 0f,
    val contrast: Float = 0f,
    val blacks: Float = 0f,
    val highlights: Float = 0f,
    val clarity: Float = 0f,
    val sharpness: Float = 0f,
    val saturation: Float = 0f,
    val fade: Float = 0f,
    val grain: Float = 0f,
    val shadowTintRgb: FloatArray = ZERO_RGB,
    val highlightTintRgb: FloatArray = ZERO_RGB,
    // 8 bands: Red, Orange, Yellow, Green, Aqua, Blue, Purple, Magenta -> (hue, sat, lum)
    val hslOffsets: Array<FloatArray> = ZERO_HSL,
    val monochrome: Boolean = false,
    val monoWeights: FloatArray = floatArrayOf(0.299f, 0.587f, 0.114f),
    val defaultStrength: Float = 0.85f
) {
    override fun equals(other: Any?): Boolean = other is CameraFilterPreset && id == other.id
    override fun hashCode(): Int = id.hashCode()

    companion object {
        val IDENTITY_3X3 = floatArrayOf(
            1f, 0f, 0f,
            0f, 1f, 0f,
            0f, 0f, 1f
        )
        val ZERO_RGB = floatArrayOf(0f, 0f, 0f)
        val ZERO_HSL: Array<FloatArray> = Array(8) { floatArrayOf(0f, 0f, 0f) }
    }
}

private fun hsl(
    red: Triple<Float, Float, Float> = Triple(0f, 0f, 0f),
    orange: Triple<Float, Float, Float> = Triple(0f, 0f, 0f),
    yellow: Triple<Float, Float, Float> = Triple(0f, 0f, 0f),
    green: Triple<Float, Float, Float> = Triple(0f, 0f, 0f),
    aqua: Triple<Float, Float, Float> = Triple(0f, 0f, 0f),
    blue: Triple<Float, Float, Float> = Triple(0f, 0f, 0f),
    purple: Triple<Float, Float, Float> = Triple(0f, 0f, 0f),
    magenta: Triple<Float, Float, Float> = Triple(0f, 0f, 0f)
): Array<FloatArray> = arrayOf(
    floatArrayOf(red.first, red.second, red.third),
    floatArrayOf(orange.first, orange.second, orange.third),
    floatArrayOf(yellow.first, yellow.second, yellow.third),
    floatArrayOf(green.first, green.second, green.third),
    floatArrayOf(aqua.first, aqua.second, aqua.third),
    floatArrayOf(blue.first, blue.second, blue.third),
    floatArrayOf(purple.first, purple.second, purple.third),
    floatArrayOf(magenta.first, magenta.second, magenta.third)
)

object CameraFilters {
    val NONE = CameraFilterPreset(
        id = "none",
        name = "Original",
        category = FilterCategory.CAMERAS,
        subtitle = "Sem filtro",
        defaultStrength = 1f
    )

    val ALL: List<CameraFilterPreset> = listOf(
        NONE,
        // ==================== CÂMERAS ====================
        CameraFilterPreset(
            id = "iphone",
            name = "iPhone",
            category = FilterCategory.CAMERAS,
            subtitle = "Photonic Engine Natural",
            badge = "PRO",
            colorMatrix3x3 = floatArrayOf(
                1.020f, 0.012f, -0.014f,
                -0.008f, 1.006f, 0.008f,
                -0.016f, 0.010f, 0.992f
            ),
            warmth = 0.06f,
            tint = 0.02f,
            contrast = 0.12f,
            blacks = -0.09f,
            highlights = -0.11f,
            clarity = 0.12f,
            sharpness = 0.08f,
            saturation = -0.04f,
            fade = 0.01f,
            grain = 0.03f,
            shadowTintRgb = floatArrayOf(0.015f, 0.012f, 0.008f),
            highlightTintRgb = floatArrayOf(0.024f, 0.014f, -0.006f),
            hslOffsets = hsl(
                red = Triple(0.02f, -0.05f, 0.01f),
                orange = Triple(0.04f, 0.07f, 0.05f),
                yellow = Triple(-0.04f, -0.12f, 0.02f),
                green = Triple(-0.10f, -0.16f, -0.04f),
                aqua = Triple(-0.04f, -0.08f, 0.02f),
                blue = Triple(-0.06f, -0.14f, -0.03f),
                purple = Triple(-0.02f, -0.08f, 0f),
                magenta = Triple(0.02f, -0.06f, 0f)
            ),
            defaultStrength = 0.90f
        ),
        CameraFilterPreset(
            id = "iphone_amber",
            name = "iPhone Amber",
            category = FilterCategory.CAMERAS,
            subtitle = "Estilo Fotográfico Âmbar",
            badge = "NEW",
            colorMatrix3x3 = floatArrayOf(
                1.045f, 0.025f, -0.032f,
                0.002f, 1.008f, -0.006f,
                -0.025f, 0.004f, 0.955f
            ),
            warmth = 0.18f,
            tint = 0.04f,
            contrast = 0.14f,
            blacks = -0.11f,
            highlights = -0.14f,
            clarity = 0.10f,
            sharpness = 0.06f,
            saturation = -0.02f,
            fade = 0.03f,
            grain = 0.04f,
            shadowTintRgb = floatArrayOf(0.028f, 0.016f, -0.008f),
            highlightTintRgb = floatArrayOf(0.045f, 0.024f, -0.018f),
            hslOffsets = hsl(
                red = Triple(0.04f, -0.04f, 0.02f),
                orange = Triple(0.05f, 0.11f, 0.06f),
                yellow = Triple(-0.08f, -0.08f, 0.03f),
                green = Triple(-0.14f, -0.22f, -0.06f),
                aqua = Triple(-0.08f, -0.14f, 0f),
                blue = Triple(-0.08f, -0.18f, -0.05f)
            ),
            defaultStrength = 0.85f
        ),
        CameraFilterPreset(
            id = "hasselblad",
            name = "Hasselblad",
            category = FilterCategory.CAMERAS,
            subtitle = "Médio Formato Editorial",
            colorMatrix3x3 = floatArrayOf(
                1.015f, 0.006f, -0.010f,
                -0.005f, 1.012f, 0.005f,
                -0.008f, 0.008f, 1.010f
            ),
            warmth = 0.03f,
            tint = 0.01f,
            contrast = 0.09f,
            blacks = -0.06f,
            highlights = -0.16f,
            clarity = 0.14f,
            sharpness = 0.10f,
            saturation = -0.05f,
            fade = 0.02f,
            grain = 0.02f,
            shadowTintRgb = floatArrayOf(0.005f, 0.010f, 0.014f),
            highlightTintRgb = floatArrayOf(0.018f, 0.015f, 0.008f),
            hslOffsets = hsl(
                orange = Triple(0.02f, 0.05f, 0.04f),
                yellow = Triple(-0.03f, -0.10f, 0.02f),
                green = Triple(-0.08f, -0.12f, -0.02f),
                blue = Triple(-0.04f, -0.08f, -0.04f)
            ),
            defaultStrength = 0.85f
        ),
        CameraFilterPreset(
            id = "portra_400",
            name = "Portra 400",
            category = FilterCategory.CAMERAS,
            subtitle = "Pele suave e tons pastéis",
            colorMatrix3x3 = floatArrayOf(
                1.030f, 0.018f, -0.022f,
                -0.006f, 1.010f, 0.014f,
                -0.012f, 0.015f, 0.972f
            ),
            warmth = 0.11f,
            tint = 0.03f,
            contrast = -0.04f,
            blacks = 0.04f,
            highlights = -0.14f,
            clarity = -0.04f,
            saturation = -0.08f,
            fade = 0.09f,
            grain = 0.14f,
            shadowTintRgb = floatArrayOf(0.002f, 0.018f, 0.024f),
            highlightTintRgb = floatArrayOf(0.036f, 0.020f, 0.004f),
            hslOffsets = hsl(
                red = Triple(0.04f, -0.08f, 0.03f),
                orange = Triple(0.03f, 0.06f, 0.07f),
                yellow = Triple(-0.06f, -0.16f, 0.04f),
                green = Triple(0.10f, -0.24f, -0.04f),
                blue = Triple(-0.08f, -0.16f, 0.04f)
            ),
            defaultStrength = 0.85f
        ),
        CameraFilterPreset(
            id = "classic_chrome",
            name = "Classic Chrome",
            category = FilterCategory.CAMERAS,
            subtitle = "Documental Fuji X100",
            colorMatrix3x3 = floatArrayOf(
                0.985f, 0.022f, -0.012f,
                -0.010f, 0.995f, 0.015f,
                -0.018f, 0.010f, 1.020f
            ),
            warmth = -0.02f,
            tint = -0.01f,
            contrast = 0.14f,
            blacks = -0.05f,
            highlights = -0.12f,
            clarity = 0.10f,
            saturation = -0.18f,
            fade = 0.05f,
            grain = 0.10f,
            shadowTintRgb = floatArrayOf(-0.006f, 0.008f, 0.018f),
            highlightTintRgb = floatArrayOf(0.024f, 0.016f, 0.002f),
            hslOffsets = hsl(
                red = Triple(-0.04f, -0.10f, -0.04f),
                orange = Triple(0.02f, -0.06f, 0.02f),
                yellow = Triple(-0.06f, -0.18f, 0f),
                green = Triple(0.08f, -0.32f, -0.08f),
                aqua = Triple(-0.10f, -0.14f, -0.04f),
                blue = Triple(-0.14f, -0.16f, -0.08f)
            ),
            defaultStrength = 0.88f
        ),
        CameraFilterPreset(
            id = "ricoh_gr",
            name = "Ricoh GR",
            category = FilterCategory.CAMERAS,
            subtitle = "Filme positivo de rua",
            colorMatrix3x3 = floatArrayOf(
                1.028f, -0.005f, -0.012f,
                -0.008f, 1.015f, -0.004f,
                -0.012f, -0.006f, 1.022f
            ),
            warmth = 0.02f,
            tint = 0f,
            contrast = 0.24f,
            blacks = -0.14f,
            highlights = -0.06f,
            clarity = 0.22f,
            sharpness = 0.12f,
            saturation = -0.04f,
            fade = 0.02f,
            grain = 0.12f,
            shadowTintRgb = floatArrayOf(-0.006f, 0.004f, 0.010f),
            highlightTintRgb = floatArrayOf(0.018f, 0.014f, 0.004f),
            defaultStrength = 0.85f
        ),
        CameraFilterPreset(
            id = "gold_200",
            name = "Kodak Gold",
            category = FilterCategory.CAMERAS,
            subtitle = "Tarde dourada retrô",
            colorMatrix3x3 = floatArrayOf(
                1.055f, 0.020f, -0.030f,
                0.008f, 1.012f, -0.014f,
                -0.028f, -0.005f, 0.935f
            ),
            warmth = 0.22f,
            tint = 0.01f,
            contrast = 0.08f,
            blacks = -0.02f,
            highlights = -0.06f,
            clarity = 0.02f,
            saturation = 0.04f,
            fade = 0.06f,
            grain = 0.16f,
            shadowTintRgb = floatArrayOf(0.018f, 0.010f, -0.014f),
            highlightTintRgb = floatArrayOf(0.055f, 0.034f, -0.024f),
            hslOffsets = hsl(
                yellow = Triple(-0.08f, 0.12f, 0.05f),
                green = Triple(-0.14f, -0.12f, -0.04f),
                blue = Triple(-0.08f, -0.12f, -0.02f)
            ),
            defaultStrength = 0.82f
        ),
        CameraFilterPreset(
            id = "superia_400",
            name = "Superia 400",
            category = FilterCategory.CAMERAS,
            subtitle = "Sombras esmeraldas 90s",
            colorMatrix3x3 = floatArrayOf(
                0.995f, 0.010f, 0.006f,
                -0.006f, 1.028f, -0.006f,
                0.008f, 0.018f, 0.995f
            ),
            warmth = -0.02f,
            tint = -0.08f,
            contrast = 0.08f,
            blacks = 0.02f,
            highlights = -0.08f,
            saturation = -0.06f,
            fade = 0.08f,
            grain = 0.18f,
            shadowTintRgb = floatArrayOf(-0.010f, 0.026f, 0.016f),
            highlightTintRgb = floatArrayOf(0.026f, 0.012f, 0.022f),
            hslOffsets = hsl(
                green = Triple(0.08f, 0.08f, -0.02f),
                magenta = Triple(0.05f, 0.10f, 0.02f),
                blue = Triple(-0.04f, -0.10f, -0.02f)
            ),
            defaultStrength = 0.80f
        ),

        // ==================== RETRATO ====================
        CameraFilterPreset(
            id = "retrato_porcelana",
            name = "Porcelana",
            category = FilterCategory.RETRATO,
            subtitle = "Pele limpa e luminosa",
            colorMatrix3x3 = floatArrayOf(
                1.022f, 0.010f, -0.006f,
                -0.002f, 1.012f, 0.006f,
                -0.004f, 0.008f, 1.018f
            ),
            warmth = 0.04f,
            tint = 0.04f,
            contrast = -0.03f,
            blacks = 0.02f,
            highlights = -0.12f,
            clarity = -0.08f,
            sharpness = 0.05f,
            saturation = -0.10f,
            fade = 0.06f,
            grain = 0.03f,
            highlightTintRgb = floatArrayOf(0.022f, 0.016f, 0.020f),
            hslOffsets = hsl(
                red = Triple(0.04f, -0.10f, 0.06f),
                orange = Triple(0.03f, -0.04f, 0.10f),
                yellow = Triple(-0.06f, -0.22f, 0.05f)
            ),
            defaultStrength = 0.85f
        ),
        CameraFilterPreset(
            id = "retrato_pessego",
            name = "Pêssego",
            category = FilterCategory.RETRATO,
            subtitle = "Brilho quente suave",
            colorMatrix3x3 = floatArrayOf(
                1.045f, 0.018f, -0.018f,
                0.002f, 1.010f, -0.004f,
                -0.016f, 0.006f, 0.968f
            ),
            warmth = 0.14f,
            tint = 0.06f,
            contrast = 0.02f,
            blacks = 0.02f,
            highlights = -0.14f,
            clarity = -0.06f,
            saturation = -0.04f,
            fade = 0.07f,
            grain = 0.04f,
            shadowTintRgb = floatArrayOf(0.020f, 0.010f, 0.004f),
            highlightTintRgb = floatArrayOf(0.040f, 0.024f, 0.010f),
            hslOffsets = hsl(
                red = Triple(0.05f, 0.04f, 0.04f),
                orange = Triple(0.02f, 0.08f, 0.08f),
                green = Triple(-0.08f, -0.24f, -0.02f)
            ),
            defaultStrength = 0.82f
        ),
        CameraFilterPreset(
            id = "retrato_veludo",
            name = "Veludo",
            category = FilterCategory.RETRATO,
            subtitle = "Sombras macias de estúdio",
            colorMatrix3x3 = floatArrayOf(
                1.018f, 0.012f, -0.014f,
                -0.004f, 1.002f, 0.012f,
                -0.008f, 0.012f, 0.992f
            ),
            warmth = 0.05f,
            tint = 0.03f,
            contrast = 0.06f,
            blacks = 0.05f,
            highlights = -0.16f,
            clarity = -0.04f,
            sharpness = 0.08f,
            saturation = -0.14f,
            fade = 0.12f,
            grain = 0.08f,
            shadowTintRgb = floatArrayOf(0.016f, 0.012f, 0.022f),
            highlightTintRgb = floatArrayOf(0.026f, 0.018f, 0.010f),
            defaultStrength = 0.85f
        ),
        CameraFilterPreset(
            id = "retrato_luz_natural",
            name = "Luz Natural",
            category = FilterCategory.RETRATO,
            subtitle = "Janela fria e neutra",
            colorMatrix3x3 = floatArrayOf(
                0.998f, 0.008f, -0.002f,
                -0.002f, 1.008f, 0.006f,
                -0.004f, 0.008f, 1.018f
            ),
            warmth = -0.04f,
            tint = 0.02f,
            contrast = 0.04f,
            blacks = -0.02f,
            highlights = -0.10f,
            clarity = 0.04f,
            sharpness = 0.08f,
            saturation = -0.08f,
            fade = 0.03f,
            grain = 0.03f,
            shadowTintRgb = floatArrayOf(0.004f, 0.010f, 0.018f),
            highlightTintRgb = floatArrayOf(0.012f, 0.012f, 0.014f),
            defaultStrength = 0.85f
        ),

        // ==================== CINEMA ====================
        CameraFilterPreset(
            id = "cinestill_800t",
            name = "CineStill 800T",
            category = FilterCategory.CINEMA,
            subtitle = "Tungstênio noturno cinema",
            colorMatrix3x3 = floatArrayOf(
                0.975f, 0.008f, 0.022f,
                -0.010f, 1.008f, 0.018f,
                0.012f, 0.020f, 1.045f
            ),
            warmth = -0.14f,
            tint = -0.04f,
            contrast = 0.16f,
            blacks = -0.08f,
            highlights = -0.04f,
            clarity = 0.08f,
            saturation = 0.02f,
            fade = 0.05f,
            grain = 0.22f,
            shadowTintRgb = floatArrayOf(-0.018f, 0.024f, 0.042f),
            highlightTintRgb = floatArrayOf(0.050f, 0.020f, -0.010f),
            hslOffsets = hsl(
                red = Triple(-0.04f, 0.16f, 0.04f),
                aqua = Triple(-0.06f, 0.18f, 0.02f),
                blue = Triple(-0.08f, 0.12f, -0.04f)
            ),
            defaultStrength = 0.85f
        ),
        CameraFilterPreset(
            id = "cinema_teal_orange",
            name = "Teal & Orange",
            category = FilterCategory.CINEMA,
            subtitle = "Contraste clássico 35mm",
            colorMatrix3x3 = floatArrayOf(
                1.045f, 0.010f, -0.032f,
                -0.008f, 1.002f, 0.012f,
                -0.024f, 0.018f, 1.028f
            ),
            warmth = 0.04f,
            tint = -0.02f,
            contrast = 0.20f,
            blacks = -0.10f,
            highlights = -0.08f,
            clarity = 0.12f,
            saturation = 0.06f,
            fade = 0.03f,
            grain = 0.10f,
            shadowTintRgb = floatArrayOf(-0.026f, 0.022f, 0.044f),
            highlightTintRgb = floatArrayOf(0.052f, 0.024f, -0.020f),
            hslOffsets = hsl(
                orange = Triple(0.02f, 0.16f, 0.04f),
                aqua = Triple(-0.08f, 0.22f, -0.02f),
                blue = Triple(-0.14f, 0.14f, -0.06f)
            ),
            defaultStrength = 0.82f
        ),
        CameraFilterPreset(
            id = "cinema_anamorfico",
            name = "Anamórfico",
            category = FilterCategory.CINEMA,
            subtitle = "Sombras verde-petróleo",
            colorMatrix3x3 = floatArrayOf(
                0.985f, 0.014f, -0.006f,
                -0.008f, 1.018f, 0.008f,
                -0.006f, 0.016f, 1.018f
            ),
            warmth = -0.06f,
            tint = -0.06f,
            contrast = 0.18f,
            blacks = -0.06f,
            highlights = -0.14f,
            clarity = 0.10f,
            saturation = -0.14f,
            fade = 0.09f,
            grain = 0.14f,
            shadowTintRgb = floatArrayOf(-0.016f, 0.026f, 0.030f),
            highlightTintRgb = floatArrayOf(0.026f, 0.022f, 0.010f),
            defaultStrength = 0.85f
        ),
        CameraFilterPreset(
            id = "cinema_noir_azul",
            name = "Noir Azul",
            category = FilterCategory.CINEMA,
            subtitle = "Chuva e neon frio",
            colorMatrix3x3 = floatArrayOf(
                0.945f, 0.012f, 0.020f,
                -0.010f, 0.992f, 0.022f,
                0.016f, 0.024f, 1.068f
            ),
            warmth = -0.22f,
            tint = 0.02f,
            contrast = 0.22f,
            blacks = -0.12f,
            highlights = -0.08f,
            clarity = 0.16f,
            saturation = -0.22f,
            fade = 0.06f,
            grain = 0.16f,
            shadowTintRgb = floatArrayOf(-0.014f, 0.010f, 0.052f),
            highlightTintRgb = floatArrayOf(0.010f, 0.018f, 0.032f),
            defaultStrength = 0.85f
        ),

        // ==================== VINTAGE ====================
        CameraFilterPreset(
            id = "sx70",
            name = "SX-70",
            category = FilterCategory.VINTAGE,
            subtitle = "Filme instantâneo nostálgico",
            colorMatrix3x3 = floatArrayOf(
                1.035f, 0.026f, -0.020f,
                0.005f, 1.002f, 0.005f,
                -0.018f, 0.022f, 0.950f
            ),
            warmth = 0.14f,
            tint = 0.03f,
            contrast = -0.08f,
            blacks = 0.09f,
            highlights = -0.10f,
            clarity = -0.08f,
            saturation = -0.14f,
            fade = 0.18f,
            grain = 0.16f,
            shadowTintRgb = floatArrayOf(0.020f, 0.018f, 0.034f),
            highlightTintRgb = floatArrayOf(0.044f, 0.030f, -0.006f),
            defaultStrength = 0.84f
        ),
        CameraFilterPreset(
            id = "vsco_a6",
            name = "Studio A6",
            category = FilterCategory.VINTAGE,
            subtitle = "Minimalista e limpo",
            colorMatrix3x3 = floatArrayOf(
                1.008f, 0.012f, -0.008f,
                -0.004f, 1.004f, 0.008f,
                -0.006f, 0.010f, 0.996f
            ),
            warmth = 0.04f,
            tint = 0.02f,
            contrast = 0.06f,
            blacks = 0.03f,
            highlights = -0.08f,
            clarity = 0.05f,
            saturation = -0.14f,
            fade = 0.11f,
            grain = 0.08f,
            shadowTintRgb = floatArrayOf(0.010f, 0.012f, 0.018f),
            highlightTintRgb = floatArrayOf(0.020f, 0.018f, 0.012f),
            hslOffsets = hsl(
                orange = Triple(0.02f, -0.04f, 0.05f),
                yellow = Triple(-0.04f, -0.18f, 0.03f),
                green = Triple(-0.06f, -0.26f, -0.04f),
                blue = Triple(-0.04f, -0.16f, 0.02f)
            ),
            defaultStrength = 0.85f
        ),
        CameraFilterPreset(
            id = "vintage_fita_90s",
            name = "Fita 90s",
            category = FilterCategory.VINTAGE,
            subtitle = "Desbotado VHS editorial",
            colorMatrix3x3 = floatArrayOf(
                1.022f, 0.024f, -0.012f,
                -0.006f, 1.018f, 0.010f,
                0.004f, 0.026f, 0.968f
            ),
            warmth = 0.08f,
            tint = -0.04f,
            contrast = -0.10f,
            blacks = 0.10f,
            highlights = -0.12f,
            clarity = -0.06f,
            saturation = -0.20f,
            fade = 0.22f,
            grain = 0.24f,
            shadowTintRgb = floatArrayOf(0.012f, 0.028f, 0.026f),
            highlightTintRgb = floatArrayOf(0.036f, 0.020f, 0.026f),
            defaultStrength = 0.85f
        ),
        CameraFilterPreset(
            id = "vintage_sol_74",
            name = "Sol de 74",
            category = FilterCategory.VINTAGE,
            subtitle = "Âmbar queimado e fade",
            colorMatrix3x3 = floatArrayOf(
                1.072f, 0.032f, -0.038f,
                0.014f, 1.008f, -0.018f,
                -0.032f, 0.004f, 0.902f
            ),
            warmth = 0.28f,
            tint = 0.04f,
            contrast = -0.04f,
            blacks = 0.07f,
            highlights = -0.14f,
            clarity = -0.06f,
            saturation = -0.08f,
            fade = 0.16f,
            grain = 0.20f,
            shadowTintRgb = floatArrayOf(0.032f, 0.016f, -0.012f),
            highlightTintRgb = floatArrayOf(0.062f, 0.038f, -0.024f),
            defaultStrength = 0.84f
        ),

        // ==================== SÉPIA ====================
        // Uses calibrated 3x3 sepia matrices (R > G > B) instead of monochrome=true so Pass 3 preserves warm tint
        CameraFilterPreset(
            id = "sepia_classico",
            name = "Sépia Clássico",
            category = FilterCategory.SEPIA,
            subtitle = "Prata virada em marrom",
            colorMatrix3x3 = floatArrayOf(
                0.393f, 0.769f, 0.189f,
                0.349f, 0.686f, 0.168f,
                0.272f, 0.534f, 0.131f
            ),
            contrast = 0.10f,
            blacks = -0.04f,
            highlights = -0.06f,
            fade = 0.06f,
            grain = 0.12f,
            shadowTintRgb = floatArrayOf(0.024f, 0.014f, 0.004f),
            highlightTintRgb = floatArrayOf(0.036f, 0.024f, 0.006f),
            defaultStrength = 1.0f
        ),
        CameraFilterPreset(
            id = "sepia_cobre",
            name = "Cobre Quente",
            category = FilterCategory.SEPIA,
            subtitle = "Sépia avermelhado forte",
            colorMatrix3x3 = floatArrayOf(
                0.440f, 0.790f, 0.180f,
                0.315f, 0.610f, 0.145f,
                0.215f, 0.420f, 0.110f
            ),
            contrast = 0.14f,
            blacks = -0.06f,
            highlights = -0.08f,
            clarity = 0.08f,
            fade = 0.04f,
            grain = 0.14f,
            shadowTintRgb = floatArrayOf(0.032f, 0.012f, 0.002f),
            highlightTintRgb = floatArrayOf(0.046f, 0.022f, 0.004f),
            defaultStrength = 1.0f
        ),
        CameraFilterPreset(
            id = "sepia_papel_antigo",
            name = "Papel Antigo",
            category = FilterCategory.SEPIA,
            subtitle = "Albumina suave com fade",
            colorMatrix3x3 = floatArrayOf(
                0.385f, 0.735f, 0.195f,
                0.352f, 0.672f, 0.178f,
                0.286f, 0.548f, 0.145f
            ),
            contrast = -0.06f,
            blacks = 0.09f,
            highlights = -0.10f,
            clarity = -0.04f,
            fade = 0.18f,
            grain = 0.18f,
            shadowTintRgb = floatArrayOf(0.028f, 0.022f, 0.012f),
            highlightTintRgb = floatArrayOf(0.042f, 0.036f, 0.018f),
            defaultStrength = 1.0f
        ),
        CameraFilterPreset(
            id = "sepia_cafe_escuro",
            name = "Café Escuro",
            category = FilterCategory.SEPIA,
            subtitle = "Sépia profundo de alto contraste",
            colorMatrix3x3 = floatArrayOf(
                0.370f, 0.720f, 0.175f,
                0.312f, 0.618f, 0.148f,
                0.232f, 0.456f, 0.112f
            ),
            contrast = 0.22f,
            blacks = -0.14f,
            highlights = -0.08f,
            clarity = 0.14f,
            fade = 0.03f,
            grain = 0.14f,
            shadowTintRgb = floatArrayOf(0.018f, 0.008f, 0.002f),
            highlightTintRgb = floatArrayOf(0.030f, 0.020f, 0.008f),
            defaultStrength = 1.0f
        ),

        // ==================== P&B ====================
        CameraFilterPreset(
            id = "leica_m",
            name = "Leica M",
            category = FilterCategory.PB,
            subtitle = "Prata gelatinosa P&B",
            badge = "B&W",
            contrast = 0.24f,
            blacks = -0.12f,
            highlights = -0.08f,
            clarity = 0.20f,
            sharpness = 0.12f,
            fade = 0.04f,
            grain = 0.15f,
            monochrome = true,
            monoWeights = floatArrayOf(0.42f, 0.48f, 0.10f),
            shadowTintRgb = floatArrayOf(0.004f, 0.004f, 0.008f),
            highlightTintRgb = floatArrayOf(0.010f, 0.008f, 0.004f),
            defaultStrength = 1.0f
        ),
        CameraFilterPreset(
            id = "trix_400",
            name = "Tri-X 400",
            category = FilterCategory.PB,
            subtitle = "Grão clássico de rua",
            contrast = 0.26f,
            blacks = -0.10f,
            highlights = -0.06f,
            clarity = 0.18f,
            sharpness = 0.10f,
            fade = 0.06f,
            grain = 0.28f,
            monochrome = true,
            monoWeights = floatArrayOf(0.34f, 0.54f, 0.12f),
            defaultStrength = 1.0f
        ),
        CameraFilterPreset(
            id = "ilford_hp5",
            name = "Ilford HP5",
            category = FilterCategory.PB,
            subtitle = "Cinzas amplos e suaves",
            contrast = 0.06f,
            blacks = 0.04f,
            highlights = -0.12f,
            clarity = 0.06f,
            sharpness = 0.06f,
            fade = 0.12f,
            grain = 0.18f,
            monochrome = true,
            monoWeights = floatArrayOf(0.28f, 0.56f, 0.16f),
            defaultStrength = 1.0f
        ),
        CameraFilterPreset(
            id = "pb_alto_contraste",
            name = "Alto Contraste",
            category = FilterCategory.PB,
            subtitle = "Dramático editorial P&B",
            contrast = 0.42f,
            blacks = -0.22f,
            highlights = 0.08f,
            clarity = 0.26f,
            sharpness = 0.14f,
            fade = 0.0f,
            grain = 0.10f,
            monochrome = true,
            monoWeights = floatArrayOf(0.46f, 0.44f, 0.10f),
            defaultStrength = 1.0f
        )
    )

    fun byCategory(category: FilterCategory): List<CameraFilterPreset> =
        ALL.filter { it.category == category }

    fun findById(id: String): CameraFilterPreset =
        ALL.firstOrNull { it.id == id } ?: NONE
}
