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
    val shadows: Float = 0f,
    val highlights: Float = 0f,
    val whites: Float = 0f,
    val clarity: Float = 0f,
    val sharpness: Float = 0f,
    val saturation: Float = 0f,
    val fade: Float = 0f,
    val grain: Float = 0f,
    val vignette: Float = 0f,
    val chromaticAberration: Float = 0f,
    val halation: Float = 0f,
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

private fun colorPreset(
    id: String,
    name: String,
    category: FilterCategory,
    subtitle: String,
    rGain: Float = 1f,
    gGain: Float = 1f,
    bGain: Float = 1f,
    crossRG: Float = 0f,
    crossRB: Float = 0f,
    crossGR: Float = 0f,
    crossGB: Float = 0f,
    crossBR: Float = 0f,
    crossBG: Float = 0f,
    warmth: Float = 0f,
    tint: Float = 0f,
    contrast: Float = 0.06f,
    blacks: Float = -0.04f,
    shadows: Float = 0f,
    highlights: Float = -0.08f,
    whites: Float = 0f,
    clarity: Float = 0.04f,
    sharpness: Float = 0.04f,
    saturation: Float = -0.04f,
    fade: Float = 0.04f,
    grain: Float = 0.06f,
    vignette: Float = 0f,
    chromatic: Float = 0f,
    halation: Float = 0f,
    sTint: FloatArray = CameraFilterPreset.ZERO_RGB,
    hTint: FloatArray = CameraFilterPreset.ZERO_RGB,
    hslOffsets: Array<FloatArray> = CameraFilterPreset.ZERO_HSL,
    strength: Float = 0.85f,
    badge: String? = null
) = CameraFilterPreset(
    id = id,
    name = name,
    category = category,
    subtitle = subtitle,
    badge = badge,
    colorMatrix3x3 = floatArrayOf(
        rGain, crossRG, crossRB,
        crossGR, gGain, crossGB,
        crossBR, crossBG, bGain
    ),
    warmth = warmth,
    tint = tint,
    contrast = contrast,
    blacks = blacks,
    shadows = shadows,
    highlights = highlights,
    whites = whites,
    clarity = clarity,
    sharpness = sharpness,
    saturation = saturation,
    fade = fade,
    grain = grain,
    vignette = vignette,
    chromaticAberration = chromatic,
    halation = halation,
    shadowTintRgb = sTint,
    highlightTintRgb = hTint,
    hslOffsets = hslOffsets,
    defaultStrength = strength
)

private fun sepiaPreset(
    id: String,
    name: String,
    subtitle: String,
    rScale: Float = 1.0f,
    gScale: Float = 0.88f,
    bScale: Float = 0.68f,
    contrast: Float = 0.10f,
    blacks: Float = -0.04f,
    highlights: Float = -0.08f,
    clarity: Float = 0.04f,
    fade: Float = 0.06f,
    grain: Float = 0.12f,
    vignette: Float = -0.10f,
    warmShift: Float = 0.025f,
    badge: String? = null
): CameraFilterPreset {
    // Base Rec.601 luminance scaled into calibrated sepia tones guaranteeing R > G > B
    val rw = 0.31f
    val gw = 0.56f
    val bw = 0.13f
    return CameraFilterPreset(
        id = id,
        name = name,
        category = FilterCategory.SEPIA,
        subtitle = subtitle,
        badge = badge,
        colorMatrix3x3 = floatArrayOf(
            rw * 1.24f * rScale, gw * 1.24f * rScale, bw * 1.24f * rScale,
            rw * 1.18f * gScale, gw * 1.18f * gScale, bw * 1.18f * gScale,
            rw * 1.10f * bScale, gw * 1.10f * bScale, bw * 1.10f * bScale
        ),
        contrast = contrast,
        blacks = blacks,
        highlights = highlights,
        clarity = clarity,
        fade = fade,
        grain = grain,
        vignette = vignette,
        shadowTintRgb = floatArrayOf(warmShift, warmShift * 0.56f, warmShift * 0.14f),
        highlightTintRgb = floatArrayOf(warmShift * 1.45f, warmShift * 0.92f, warmShift * 0.28f),
        monochrome = false,
        defaultStrength = 1.0f
    )
}

private fun monoPreset(
    id: String,
    name: String,
    subtitle: String,
    wR: Float,
    wG: Float,
    wB: Float,
    contrast: Float = 0.18f,
    blacks: Float = -0.08f,
    highlights: Float = -0.08f,
    clarity: Float = 0.14f,
    sharpness: Float = 0.08f,
    fade: Float = 0.04f,
    grain: Float = 0.14f,
    vignette: Float = -0.08f,
    badge: String? = null
): CameraFilterPreset {
    val sum = wR + wG + wB
    return CameraFilterPreset(
        id = id,
        name = name,
        category = FilterCategory.PB,
        subtitle = subtitle,
        badge = badge,
        contrast = contrast,
        blacks = blacks,
        highlights = highlights,
        clarity = clarity,
        sharpness = sharpness,
        fade = fade,
        grain = grain,
        vignette = vignette,
        monochrome = true,
        monoWeights = floatArrayOf(wR / sum, wG / sum, wB / sum),
        defaultStrength = 1.0f
    )
}

/**
 * 174 curated camera & creative presets — 29 distinct looks in every one of the 6 categories.
 */
object CameraFilters {
    val NONE = CameraFilterPreset(
        id = "none",
        name = "Original",
        category = FilterCategory.CAMERAS,
        subtitle = "Sem filtro",
        defaultStrength = 1f
    )

    val ALL: List<CameraFilterPreset> = listOf(
        // ==================== 1) CÂMERAS (29) ====================
        NONE,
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
            warmth = 0.06f, tint = 0.02f, contrast = 0.12f, blacks = -0.09f, highlights = -0.11f,
            clarity = 0.12f, sharpness = 0.08f, saturation = -0.04f, fade = 0.01f, grain = 0.03f,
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
            warmth = 0.18f, tint = 0.04f, contrast = 0.14f, blacks = -0.11f, highlights = -0.14f,
            clarity = 0.10f, sharpness = 0.06f, saturation = -0.02f, fade = 0.03f, grain = 0.04f,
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
        colorPreset("hasselblad", "Hasselblad", FilterCategory.CAMERAS, "HNCS Médio Formato", rGain = 1.012f, gGain = 1.010f, bGain = 1.008f, crossRG = 0.005f, crossRB = -0.008f, warmth = 0.02f, tint = 0.01f, contrast = 0.08f, blacks = -0.06f, shadows = 0.06f, highlights = -0.18f, whites = 0.04f, clarity = 0.14f, sharpness = 0.12f, saturation = -0.04f, fade = 0.0f, grain = 0.01f, hslOffsets = hsl(green = Triple(-0.06f, -0.12f, -0.02f), orange = Triple(0.01f, 0.04f, 0.04f))),
        colorPreset("portra_400", "Portra 400", FilterCategory.CAMERAS, "Pele suave e tons pastéis", rGain = 1.032f, gGain = 1.012f, bGain = 0.970f, crossRG = 0.018f, crossRB = -0.022f, warmth = 0.12f, tint = 0.03f, contrast = -0.06f, blacks = 0.05f, shadows = 0.12f, highlights = -0.18f, whites = -0.04f, clarity = -0.04f, saturation = -0.10f, fade = 0.10f, grain = 0.16f, vignette = -0.08f, sTint = floatArrayOf(0.002f, 0.018f, 0.024f), hTint = floatArrayOf(0.038f, 0.022f, 0.004f), hslOffsets = hsl(orange = Triple(0.03f, 0.07f, 0.08f), green = Triple(0.10f, -0.26f, -0.04f), yellow = Triple(-0.06f, -0.16f, 0.04f))),
        colorPreset("classic_chrome", "Classic Chrome", FilterCategory.CAMERAS, "Documental Fuji X100", rGain = 0.985f, gGain = 0.996f, bGain = 1.022f, crossRG = 0.022f, crossRB = -0.012f, warmth = -0.02f, tint = -0.01f, contrast = 0.16f, blacks = -0.08f, shadows = -0.06f, highlights = -0.14f, clarity = 0.12f, saturation = -0.22f, fade = 0.06f, grain = 0.18f, vignette = -0.14f, sTint = floatArrayOf(-0.008f, 0.010f, 0.020f), hTint = floatArrayOf(0.026f, 0.018f, 0.002f), hslOffsets = hsl(red = Triple(-0.05f, -0.12f, -0.04f), green = Triple(0.09f, -0.34f, -0.08f), blue = Triple(-0.14f, -0.18f, -0.08f))),
        colorPreset("ricoh_gr", "Ricoh GR", FilterCategory.CAMERAS, "Positive Film de rua", rGain = 1.034f, gGain = 1.014f, bGain = 1.028f, warmth = 0.02f, contrast = 0.28f, blacks = -0.18f, shadows = -0.08f, highlights = -0.04f, whites = 0.06f, clarity = 0.24f, sharpness = 0.14f, saturation = 0.04f, fade = 0.01f, grain = 0.14f, vignette = -0.34f, hslOffsets = hsl(red = Triple(-0.03f, 0.12f, -0.02f), blue = Triple(-0.08f, 0.14f, -0.06f), green = Triple(0.06f, -0.18f, -0.06f))),
        colorPreset("gold_200", "Kodak Gold", FilterCategory.CAMERAS, "Tarde dourada retrô", rGain = 1.058f, gGain = 1.014f, bGain = 0.930f, crossRG = 0.020f, crossRB = -0.030f, warmth = 0.24f, contrast = 0.10f, blacks = -0.02f, shadows = 0.06f, highlights = -0.08f, saturation = 0.06f, fade = 0.07f, grain = 0.22f, vignette = -0.14f, halation = 0.14f, hTint = floatArrayOf(0.055f, 0.034f, -0.024f)),
        colorPreset("superia_400", "Superia 400", FilterCategory.CAMERAS, "Sombras esmeraldas 90s", rGain = 0.995f, gGain = 1.030f, bGain = 0.996f, warmth = -0.02f, tint = -0.09f, contrast = 0.10f, blacks = 0.02f, shadows = 0.06f, saturation = -0.06f, fade = 0.08f, grain = 0.24f, vignette = -0.14f, sTint = floatArrayOf(-0.012f, 0.030f, 0.018f)),
        colorPreset("cam_iphone_cool", "iPhone Cool", FilterCategory.CAMERAS, "Estilo Fotográfico Frio", rGain = 0.985f, gGain = 1.005f, bGain = 1.032f, warmth = -0.08f, contrast = 0.12f, blacks = -0.08f, highlights = -0.14f, clarity = 0.10f, sharpness = 0.08f, saturation = -0.06f, grain = 0.02f),
        colorPreset("cam_iphone_gold", "iPhone Gold", FilterCategory.CAMERAS, "Luz solar calibrada", rGain = 1.040f, gGain = 1.016f, bGain = 0.962f, warmth = 0.14f, contrast = 0.10f, blacks = -0.07f, highlights = -0.15f, clarity = 0.08f, saturation = -0.02f, grain = 0.02f),
        colorPreset("cam_leica_q3", "Leica Q3", FilterCategory.CAMERAS, "Micro-contraste alemão", rGain = 1.022f, gGain = 1.002f, bGain = 0.992f, warmth = 0.04f, contrast = 0.18f, blacks = -0.12f, shadows = 0.04f, highlights = -0.12f, whites = 0.04f, clarity = 0.20f, sharpness = 0.14f, saturation = -0.08f, fade = 0.0f, grain = 0.03f, vignette = -0.18f),
        colorPreset("cam_leica_sl", "Leica SL", FilterCategory.CAMERAS, "Natural editorial profundo", rGain = 1.012f, gGain = 1.008f, bGain = 1.015f, warmth = 0.01f, contrast = 0.16f, blacks = -0.10f, highlights = -0.12f, clarity = 0.14f, sharpness = 0.10f, saturation = -0.10f, fade = 0.02f, grain = 0.03f),
        colorPreset("cam_portra_160", "Portra 160", FilterCategory.CAMERAS, "Grão fino e creme suave", rGain = 1.022f, gGain = 1.012f, bGain = 0.986f, warmth = 0.08f, contrast = -0.06f, blacks = 0.05f, highlights = -0.16f, clarity = -0.04f, saturation = -0.12f, fade = 0.10f, grain = 0.08f),
        colorPreset("cam_portra_800", "Portra 800", FilterCategory.CAMERAS, "Alta sensibilidade quente", rGain = 1.042f, gGain = 1.008f, bGain = 0.958f, warmth = 0.15f, contrast = 0.04f, blacks = 0.01f, highlights = -0.10f, saturation = 0.02f, fade = 0.06f, grain = 0.20f),
        colorPreset("cam_ektar_100", "Ektar 100", FilterCategory.CAMERAS, "Cores vivas e grão mínimo", rGain = 1.052f, gGain = 1.008f, bGain = 1.028f, warmth = 0.08f, contrast = 0.20f, blacks = -0.12f, highlights = -0.08f, clarity = 0.16f, sharpness = 0.12f, saturation = 0.20f, fade = 0.0f, grain = 0.02f, vignette = -0.10f),
        colorPreset("cam_velvia_50", "Velvia 50", FilterCategory.CAMERAS, "Slide vibrante de paisagem", rGain = 1.044f, gGain = 1.036f, bGain = 1.052f, warmth = 0.02f, tint = 0.04f, contrast = 0.26f, blacks = -0.14f, highlights = 0.04f, clarity = 0.18f, sharpness = 0.10f, saturation = 0.26f, fade = 0f, grain = 0.02f, vignette = -0.12f),
        colorPreset("cam_provia_100", "Provia 100F", FilterCategory.CAMERAS, "Equilíbrio fiel em slide", rGain = 1.006f, gGain = 1.008f, bGain = 1.018f, warmth = -0.02f, contrast = 0.12f, blacks = -0.06f, highlights = -0.08f, clarity = 0.10f, saturation = 0.04f, fade = 0.01f, grain = 0.04f),
        colorPreset("cam_astia_100", "Astia Soft", FilterCategory.CAMERAS, "Suavidade tonal Fuji", rGain = 1.020f, gGain = 1.006f, bGain = 0.996f, warmth = 0.06f, tint = 0.04f, contrast = -0.02f, blacks = 0.03f, highlights = -0.14f, saturation = -0.06f, fade = 0.06f, grain = 0.06f),
        colorPreset("cam_reala_ace", "Reala Ace", FilterCategory.CAMERAS, "Cores limpas e contraste", rGain = 1.010f, gGain = 1.016f, bGain = 1.012f, warmth = 0.01f, contrast = 0.14f, blacks = -0.08f, highlights = -0.12f, clarity = 0.12f, sharpness = 0.08f, saturation = -0.08f, fade = 0.02f, grain = 0.05f),
        colorPreset("cam_nostalgic_neg", "Nostalgic Neg", FilterCategory.CAMERAS, "Âmbar denso e sombras frias", rGain = 1.052f, gGain = 1.008f, bGain = 0.950f, warmth = 0.18f, contrast = 0.16f, blacks = -0.04f, highlights = -0.16f, saturation = -0.06f, fade = 0.07f, grain = 0.12f, sTint = floatArrayOf(-0.012f, 0.012f, 0.022f)),
        colorPreset("cam_eterna", "Fuji Eterna", FilterCategory.CAMERAS, "Baixo contraste cinematográfico", rGain = 0.992f, gGain = 1.002f, bGain = 1.008f, warmth = -0.04f, contrast = -0.08f, blacks = 0.06f, highlights = -0.18f, saturation = -0.24f, fade = 0.12f, grain = 0.09f),
        colorPreset("cam_pro_neg_hi", "Pro Neg Hi", FilterCategory.CAMERAS, "Estúdio editorial nítido", rGain = 1.016f, gGain = 1.008f, bGain = 1.006f, warmth = 0.04f, contrast = 0.18f, blacks = -0.09f, highlights = -0.10f, clarity = 0.12f, saturation = -0.10f, fade = 0.03f, grain = 0.06f),
        colorPreset("cam_colorplus", "ColorPlus 200", FilterCategory.CAMERAS, "Amarelo clássico de dia", rGain = 1.046f, gGain = 1.018f, bGain = 0.946f, warmth = 0.19f, contrast = 0.06f, blacks = 0.02f, highlights = -0.08f, saturation = -0.02f, fade = 0.08f, grain = 0.16f),
        colorPreset("cam_ultramax", "Ultramax 400", FilterCategory.CAMERAS, "Saturação urbana azul/ouro", rGain = 1.032f, gGain = 1.002f, bGain = 1.030f, warmth = 0.06f, contrast = 0.14f, blacks = -0.06f, saturation = 0.08f, fade = 0.04f, grain = 0.20f),
        colorPreset("cam_sony_fl", "Sony FL", FilterCategory.CAMERAS, "Foscado documental frio", rGain = 0.988f, gGain = 1.006f, bGain = 1.022f, warmth = -0.04f, contrast = 0.16f, blacks = -0.04f, highlights = -0.12f, clarity = 0.12f, saturation = -0.16f, fade = 0.08f, grain = 0.07f),
        colorPreset("cam_canon_soft", "Canon Warm", FilterCategory.CAMERAS, "Vermelhos e pele radiantes", rGain = 1.036f, gGain = 1.004f, bGain = 0.982f, warmth = 0.10f, tint = 0.05f, contrast = 0.08f, highlights = -0.12f, clarity = 0.04f, saturation = 0.02f, fade = 0.03f, grain = 0.03f),
        colorPreset("cam_nikon_vivid", "Nikon Crisp", FilterCategory.CAMERAS, "Nitidez limpa e céu azul", rGain = 1.008f, gGain = 1.010f, bGain = 1.030f, warmth = -0.02f, contrast = 0.16f, blacks = -0.08f, highlights = -0.10f, clarity = 0.14f, sharpness = 0.12f, saturation = 0.04f, fade = 0.01f, grain = 0.03f),
        colorPreset("cam_mamiya_rz", "Mamiya RZ", FilterCategory.CAMERAS, "Moda médio formato", rGain = 1.024f, gGain = 1.010f, bGain = 0.990f, warmth = 0.07f, tint = 0.02f, contrast = 0.10f, blacks = -0.04f, highlights = -0.16f, clarity = 0.10f, sharpness = 0.08f, saturation = -0.08f, fade = 0.05f, grain = 0.06f),

        // ==================== 2) RETRATO (29) ====================
        colorPreset("retrato_porcelana", "Porcelana", FilterCategory.RETRATO, "Pele limpa e luminosa", rGain = 1.022f, gGain = 1.012f, bGain = 1.018f, warmth = 0.04f, tint = 0.04f, contrast = -0.03f, blacks = 0.02f, highlights = -0.12f, clarity = -0.08f, sharpness = 0.05f, saturation = -0.10f, fade = 0.06f, grain = 0.03f),
        colorPreset("retrato_pessego", "Pêssego", FilterCategory.RETRATO, "Brilho quente suave", rGain = 1.045f, gGain = 1.010f, bGain = 0.968f, warmth = 0.14f, tint = 0.06f, contrast = 0.02f, blacks = 0.02f, highlights = -0.14f, clarity = -0.06f, saturation = -0.04f, fade = 0.07f, grain = 0.04f),
        colorPreset("retrato_veludo", "Veludo", FilterCategory.RETRATO, "Sombras macias de estúdio", rGain = 1.018f, gGain = 1.002f, bGain = 0.992f, warmth = 0.05f, tint = 0.03f, contrast = 0.06f, blacks = 0.05f, highlights = -0.16f, clarity = -0.04f, sharpness = 0.08f, saturation = -0.14f, fade = 0.12f, grain = 0.08f),
        colorPreset("retrato_luz_natural", "Luz Natural", FilterCategory.RETRATO, "Janela fria e neutra", rGain = 0.998f, gGain = 1.008f, bGain = 1.018f, warmth = -0.04f, tint = 0.02f, contrast = 0.04f, blacks = -0.02f, highlights = -0.10f, clarity = 0.04f, sharpness = 0.08f, saturation = -0.08f, fade = 0.03f, grain = 0.03f),
        colorPreset("ret_rosa_cha", "Rosa Chá", FilterCategory.RETRATO, "Subtom rosado delicado", rGain = 1.032f, gGain = 0.998f, bGain = 1.012f, warmth = 0.05f, tint = 0.10f, contrast = -0.02f, blacks = 0.03f, saturation = -0.08f, fade = 0.08f, grain = 0.04f),
        colorPreset("ret_mel", "Mel Suave", FilterCategory.RETRATO, "Pele dourada natural", rGain = 1.048f, gGain = 1.018f, bGain = 0.952f, warmth = 0.18f, tint = 0.02f, contrast = 0.04f, highlights = -0.14f, saturation = -0.02f, fade = 0.06f, grain = 0.05f),
        colorPreset("ret_creme", "Creme Editorial", FilterCategory.RETRATO, "Tons claros de revista", rGain = 1.028f, gGain = 1.018f, bGain = 0.994f, warmth = 0.08f, tint = 0.02f, contrast = -0.06f, blacks = 0.06f, highlights = -0.18f, saturation = -0.14f, fade = 0.12f, grain = 0.04f),
        colorPreset("ret_bronze", "Bronze", FilterCategory.RETRATO, "Sol de fim de tarde", rGain = 1.055f, gGain = 1.008f, bGain = 0.940f, warmth = 0.22f, tint = 0.04f, contrast = 0.10f, blacks = -0.05f, highlights = -0.12f, saturation = 0.02f, fade = 0.04f, grain = 0.06f),
        colorPreset("ret_seda", "Seda Clara", FilterCategory.RETRATO, "Realces macios e pele lisa", rGain = 1.016f, gGain = 1.010f, bGain = 1.010f, warmth = 0.03f, tint = 0.03f, contrast = -0.08f, blacks = 0.04f, clarity = -0.10f, saturation = -0.12f, fade = 0.09f, grain = 0.02f),
        colorPreset("ret_caramelo", "Caramelo", FilterCategory.RETRATO, "Calor âmbar refinado", rGain = 1.044f, gGain = 1.004f, bGain = 0.954f, warmth = 0.17f, tint = 0.05f, contrast = 0.08f, blacks = -0.02f, fade = 0.07f, grain = 0.07f),
        colorPreset("ret_marfim", "Marfim", FilterCategory.RETRATO, "Noiva e luz difusa", rGain = 1.022f, gGain = 1.016f, bGain = 1.002f, warmth = 0.05f, tint = 0.01f, contrast = -0.05f, blacks = 0.05f, highlights = -0.16f, saturation = -0.18f, fade = 0.11f, grain = 0.03f),
        colorPreset("ret_coral", "Coral Fino", FilterCategory.RETRATO, "Bochechas quentes vivas", rGain = 1.046f, gGain = 0.996f, bGain = 0.986f, warmth = 0.11f, tint = 0.08f, contrast = 0.06f, highlights = -0.12f, saturation = 0.04f, fade = 0.04f, grain = 0.04f),
        colorPreset("ret_perola", "Pérola", FilterCategory.RETRATO, "Frio luminoso de beleza", rGain = 1.004f, gGain = 1.010f, bGain = 1.030f, warmth = -0.05f, tint = 0.04f, contrast = 0.02f, blacks = 0.01f, highlights = -0.10f, saturation = -0.12f, fade = 0.05f, grain = 0.02f),
        colorPreset("ret_bruma", "Bruma", FilterCategory.RETRATO, "Contraste baixo sonhador", rGain = 1.014f, gGain = 1.012f, bGain = 1.016f, warmth = 0.02f, tint = 0.02f, contrast = -0.12f, blacks = 0.09f, highlights = -0.16f, clarity = -0.10f, saturation = -0.16f, fade = 0.18f, grain = 0.07f),
        colorPreset("ret_sol_manha", "Sol da Manhã", FilterCategory.RETRATO, "Brilho limpo matinal", rGain = 1.034f, gGain = 1.018f, bGain = 0.974f, warmth = 0.12f, contrast = 0.04f, highlights = -0.14f, saturation = -0.04f, fade = 0.05f, grain = 0.03f),
        colorPreset("ret_cafe_leite", "Café com Leite", FilterCategory.RETRATO, "Tons terrosos acolhedores", rGain = 1.036f, gGain = 1.008f, bGain = 0.962f, warmth = 0.14f, tint = -0.01f, contrast = 0.04f, blacks = 0.03f, saturation = -0.22f, fade = 0.10f, grain = 0.09f),
        colorPreset("ret_linho", "Linho", FilterCategory.RETRATO, "Neutro quente minimalista", rGain = 1.018f, gGain = 1.014f, bGain = 0.996f, warmth = 0.06f, contrast = -0.02f, blacks = 0.04f, highlights = -0.12f, saturation = -0.20f, fade = 0.10f, grain = 0.06f),
        colorPreset("ret_orvalho", "Orvalho", FilterCategory.RETRATO, "Frescor verde-água sutil", rGain = 0.996f, gGain = 1.018f, bGain = 1.022f, warmth = -0.06f, tint = -0.04f, contrast = 0.02f, highlights = -0.12f, saturation = -0.08f, fade = 0.06f, grain = 0.03f),
        colorPreset("ret_amendoa", "Amêndoa", FilterCategory.RETRATO, "Pele morena realçada", rGain = 1.042f, gGain = 1.010f, bGain = 0.958f, warmth = 0.15f, tint = 0.03f, contrast = 0.10f, blacks = -0.04f, highlights = -0.14f, clarity = 0.06f, saturation = 0.0f, fade = 0.04f, grain = 0.04f),
        colorPreset("ret_champanhe", "Champanhe", FilterCategory.RETRATO, "Dourado pálido festivo", rGain = 1.032f, gGain = 1.020f, bGain = 0.980f, warmth = 0.11f, tint = 0.03f, contrast = 0.06f, highlights = -0.10f, saturation = -0.10f, fade = 0.06f, grain = 0.05f),
        colorPreset("ret_alvorada", "Alvorada", FilterCategory.RETRATO, "Violeta e rosa matinais", rGain = 1.022f, gGain = 0.998f, bGain = 1.028f, warmth = 0.02f, tint = 0.09f, contrast = 0.04f, blacks = 0.02f, saturation = -0.08f, fade = 0.08f, grain = 0.05f),
        colorPreset("ret_trigo", "Trigo", FilterCategory.RETRATO, "Campo dourado suave", rGain = 1.040f, gGain = 1.022f, bGain = 0.956f, warmth = 0.16f, tint = -0.02f, contrast = 0.02f, highlights = -0.12f, saturation = -0.10f, fade = 0.08f, grain = 0.07f),
        colorPreset("ret_camelia", "Camélia", FilterCategory.RETRATO, "Contraste limpo rosado", rGain = 1.030f, gGain = 1.000f, bGain = 1.008f, warmth = 0.06f, tint = 0.07f, contrast = 0.10f, blacks = -0.06f, clarity = 0.04f, sharpness = 0.08f, saturation = -0.04f, fade = 0.02f, grain = 0.03f),
        colorPreset("ret_neblina_rosa", "Neblina Rosa", FilterCategory.RETRATO, "Sombras lilás suaves", rGain = 1.020f, gGain = 0.996f, bGain = 1.022f, warmth = 0.03f, tint = 0.08f, contrast = -0.06f, blacks = 0.07f, saturation = -0.16f, fade = 0.15f, grain = 0.06f),
        colorPreset("ret_studio_claro", "Estúdio Claro", FilterCategory.RETRATO, "High-key limpo e nítido", rGain = 1.016f, gGain = 1.014f, bGain = 1.016f, warmth = 0.02f, contrast = 0.08f, blacks = 0.01f, highlights = -0.04f, clarity = 0.06f, sharpness = 0.10f, saturation = -0.10f, fade = 0.04f, grain = 0.02f),
        colorPreset("ret_studio_dram", "Estúdio Escuro", FilterCategory.RETRATO, "Key light contrastada", rGain = 1.024f, gGain = 1.006f, bGain = 0.994f, warmth = 0.06f, contrast = 0.24f, blacks = -0.14f, highlights = -0.08f, clarity = 0.14f, sharpness = 0.10f, saturation = -0.12f, fade = 0.01f, grain = 0.06f),
        colorPreset("ret_golden_skin", "Pele Dourada", FilterCategory.RETRATO, "Luz quente sem exagero", rGain = 1.050f, gGain = 1.014f, bGain = 0.950f, warmth = 0.20f, tint = 0.03f, contrast = 0.06f, highlights = -0.16f, clarity = -0.02f, saturation = -0.02f, fade = 0.04f, grain = 0.04f),
        colorPreset("ret_janela_sul", "Janela Sul", FilterCategory.RETRATO, "Equilíbrio natural suave", rGain = 1.010f, gGain = 1.010f, bGain = 1.012f, warmth = 0.01f, tint = 0.01f, contrast = 0.05f, blacks = -0.01f, highlights = -0.14f, clarity = 0.02f, sharpness = 0.06f, saturation = -0.06f, fade = 0.04f, grain = 0.03f),
        colorPreset("ret_terracota", "Terracota", FilterCategory.RETRATO, "Argila quente editorial", rGain = 1.048f, gGain = 0.998f, bGain = 0.946f, warmth = 0.19f, tint = 0.06f, contrast = 0.08f, blacks = -0.02f, highlights = -0.14f, saturation = -0.10f, fade = 0.08f, grain = 0.08f),

        // ==================== 3) CINEMA (29) ====================
        colorPreset("cinestill_800t", "CineStill 800T", FilterCategory.CINEMA, "Halation tungstênio noturno", rGain = 0.975f, gGain = 1.008f, bGain = 1.048f, crossRG = 0.008f, crossRB = 0.022f, warmth = -0.16f, tint = -0.04f, contrast = 0.18f, blacks = -0.08f, shadows = 0.06f, highlights = -0.02f, clarity = 0.08f, saturation = 0.04f, fade = 0.06f, grain = 0.34f, vignette = -0.22f, chromatic = 0.14f, halation = 0.72f, sTint = floatArrayOf(-0.020f, 0.026f, 0.046f), hTint = floatArrayOf(0.054f, 0.022f, -0.012f)),
        colorPreset("cinema_teal_orange", "Teal & Orange", FilterCategory.CINEMA, "Contraste clássico 35mm", rGain = 1.045f, gGain = 1.002f, bGain = 1.028f, crossRG = 0.010f, crossRB = -0.032f, warmth = 0.04f, tint = -0.02f, contrast = 0.20f, blacks = -0.10f, highlights = -0.08f, clarity = 0.12f, saturation = 0.06f, fade = 0.03f, grain = 0.12f, vignette = -0.18f, sTint = floatArrayOf(-0.026f, 0.022f, 0.044f), hTint = floatArrayOf(0.052f, 0.024f, -0.020f)),
        colorPreset("cinema_anamorfico", "Anamórfico", FilterCategory.CINEMA, "Sombras petróleo e franja", rGain = 0.985f, gGain = 1.018f, bGain = 1.018f, warmth = -0.06f, tint = -0.06f, contrast = 0.18f, blacks = -0.06f, highlights = -0.14f, clarity = 0.10f, saturation = -0.14f, fade = 0.09f, grain = 0.16f, vignette = -0.24f, chromatic = 0.24f, halation = 0.20f, sTint = floatArrayOf(-0.016f, 0.026f, 0.030f)),
        colorPreset("cinema_noir_azul", "Noir Azul", FilterCategory.CINEMA, "Chuva e neon frio", rGain = 0.945f, gGain = 0.992f, bGain = 1.068f, warmth = -0.22f, tint = 0.02f, contrast = 0.22f, blacks = -0.12f, highlights = -0.08f, clarity = 0.16f, saturation = -0.22f, fade = 0.06f, grain = 0.20f, vignette = -0.34f, chromatic = 0.12f, sTint = floatArrayOf(-0.014f, 0.010f, 0.052f)),
        colorPreset("cin_2383", "Kodak 2383", FilterCategory.CINEMA, "Print de sala de cinema", rGain = 1.032f, gGain = 1.008f, bGain = 0.996f, warmth = 0.06f, contrast = 0.24f, blacks = -0.12f, shadows = 0.04f, highlights = -0.14f, clarity = 0.12f, saturation = -0.02f, fade = 0.04f, grain = 0.14f, vignette = -0.18f, halation = 0.28f, sTint = floatArrayOf(-0.010f, 0.014f, 0.022f)),
        colorPreset("cin_neon_toquio", "Neon Tóquio", FilterCategory.CINEMA, "Halation magenta e ciano", rGain = 1.028f, gGain = 0.978f, bGain = 1.058f, warmth = -0.12f, tint = 0.14f, contrast = 0.22f, blacks = -0.12f, saturation = 0.18f, fade = 0.03f, grain = 0.24f, vignette = -0.24f, chromatic = 0.22f, halation = 0.55f, sTint = floatArrayOf(-0.012f, 0.028f, 0.046f), hTint = floatArrayOf(0.048f, 0.008f, 0.038f)),
        colorPreset("cin_matrix", "Verde Fosco", FilterCategory.CINEMA, "Thrillers anos 2000", rGain = 0.952f, gGain = 1.048f, bGain = 0.978f, warmth = -0.08f, tint = -0.18f, contrast = 0.20f, blacks = -0.10f, saturation = -0.22f, fade = 0.05f, grain = 0.14f),
        colorPreset("cin_blade", "Duna Âmbar", FilterCategory.CINEMA, "Deserto laranja cinematográfico", rGain = 1.080f, gGain = 1.006f, bGain = 0.892f, warmth = 0.30f, tint = 0.02f, contrast = 0.18f, blacks = -0.08f, highlights = -0.12f, saturation = -0.06f, fade = 0.06f, grain = 0.12f),
        colorPreset("cin_wes", "Pastel Hotel", FilterCategory.CINEMA, "Rosa e ocre simétrico", rGain = 1.036f, gGain = 1.008f, bGain = 0.986f, warmth = 0.10f, tint = 0.08f, contrast = -0.04f, blacks = 0.05f, saturation = 0.04f, fade = 0.11f, grain = 0.08f),
        colorPreset("cin_fincher", "Aço Verde", FilterCategory.CINEMA, "Thriller sombrio e tenso", rGain = 0.968f, gGain = 1.016f, bGain = 0.990f, warmth = -0.06f, tint = -0.10f, contrast = 0.24f, blacks = -0.14f, clarity = 0.18f, saturation = -0.28f, fade = 0.05f, grain = 0.12f),
        colorPreset("cin_wong", "Hong Kong 95", FilterCategory.CINEMA, "Verde tungstênio e halation", rGain = 1.012f, gGain = 1.030f, bGain = 0.964f, warmth = 0.06f, tint = -0.12f, contrast = 0.18f, blacks = -0.06f, saturation = 0.04f, fade = 0.09f, grain = 0.28f, vignette = -0.22f, halation = 0.48f),
        colorPreset("cin_nordic", "Nórdico", FilterCategory.CINEMA, "Inverno azul dessaturado", rGain = 0.962f, gGain = 1.000f, bGain = 1.046f, warmth = -0.16f, contrast = 0.12f, blacks = -0.04f, highlights = -0.14f, saturation = -0.30f, fade = 0.10f, grain = 0.10f),
        colorPreset("cin_sicario", "Fronteira", FilterCategory.CINEMA, "Sol duro e poeira seca", rGain = 1.050f, gGain = 1.016f, bGain = 0.930f, warmth = 0.20f, tint = -0.04f, contrast = 0.24f, blacks = -0.12f, clarity = 0.20f, saturation = -0.16f, fade = 0.04f, grain = 0.14f),
        colorPreset("cin_her", "Verão Mel", FilterCategory.CINEMA, "Vermelho suave romântico", rGain = 1.048f, gGain = 1.002f, bGain = 0.972f, warmth = 0.14f, tint = 0.07f, contrast = 0.02f, blacks = 0.04f, saturation = 0.04f, fade = 0.10f, grain = 0.08f),
        colorPreset("cin_moonlight", "Meia-Noite", FilterCategory.CINEMA, "Azul profundo oceânico", rGain = 0.940f, gGain = 0.996f, bGain = 1.076f, warmth = -0.24f, tint = 0.04f, contrast = 0.18f, blacks = -0.10f, saturation = 0.08f, fade = 0.06f, grain = 0.16f),
        colorPreset("cin_paris_tx", "Estrada 84", FilterCategory.CINEMA, "Verde e neon desértico", rGain = 0.996f, gGain = 1.032f, bGain = 0.986f, warmth = 0.02f, tint = -0.08f, contrast = 0.16f, blacks = -0.04f, saturation = 0.06f, fade = 0.08f, grain = 0.18f),
        colorPreset("cin_drive", "Avenida 80s", FilterCategory.CINEMA, "Âmbar de poste e azul noite", rGain = 1.032f, gGain = 0.990f, bGain = 1.048f, warmth = -0.04f, tint = 0.08f, contrast = 0.22f, blacks = -0.12f, saturation = 0.12f, fade = 0.04f, grain = 0.18f),
        colorPreset("cin_amelie", "Montmartre", FilterCategory.CINEMA, "Verde-oliva e vermelho vivo", rGain = 1.042f, gGain = 1.028f, bGain = 0.920f, warmth = 0.18f, tint = -0.08f, contrast = 0.16f, blacks = -0.08f, saturation = 0.08f, fade = 0.05f, grain = 0.10f),
        colorPreset("cin_bleach", "Bleach Bypass", FilterCategory.CINEMA, "Prata retida de ação", rGain = 1.000f, gGain = 1.000f, bGain = 1.000f, warmth = -0.02f, contrast = 0.34f, blacks = -0.16f, clarity = 0.24f, saturation = -0.46f, fade = 0.04f, grain = 0.18f),
        colorPreset("cin_cross_proc", "Cross Process", FilterCategory.CINEMA, "Amarelo alto e sombra ciano", rGain = 1.028f, gGain = 1.022f, bGain = 0.946f, warmth = 0.10f, tint = -0.06f, contrast = 0.18f, blacks = -0.02f, saturation = 0.14f, fade = 0.06f, grain = 0.16f, sTint = floatArrayOf(-0.022f, 0.024f, 0.036f)),
        colorPreset("cin_vision3_250d", "Vision3 250D", FilterCategory.CINEMA, "Luz do dia em película", rGain = 1.020f, gGain = 1.008f, bGain = 0.990f, warmth = 0.06f, contrast = 0.10f, blacks = -0.04f, highlights = -0.16f, saturation = -0.04f, fade = 0.06f, grain = 0.12f),
        colorPreset("cin_vision3_500t", "Vision3 500T", FilterCategory.CINEMA, "Película tungstênio 35mm", rGain = 0.986f, gGain = 1.004f, bGain = 1.032f, warmth = -0.10f, contrast = 0.14f, blacks = -0.06f, shadows = 0.06f, highlights = -0.12f, saturation = -0.06f, fade = 0.07f, grain = 0.26f, vignette = -0.16f, halation = 0.42f),
        colorPreset("cin_imax", "IMAX Limpo", FilterCategory.CINEMA, "Profundidade e alcance amplo", rGain = 1.012f, gGain = 1.010f, bGain = 1.018f, warmth = 0.0f, contrast = 0.18f, blacks = -0.10f, highlights = -0.16f, clarity = 0.16f, sharpness = 0.12f, saturation = 0.02f, fade = 0.01f, grain = 0.03f),
        colorPreset("cin_technicolor", "Technicolor", FilterCategory.CINEMA, "3-Strip RGB dye transfer", rGain = 1.095f, gGain = 1.032f, bGain = 1.045f, crossRG = -0.040f, crossRB = -0.028f, crossGR = -0.022f, crossGB = 0.016f, crossBR = -0.030f, crossBG = 0.018f, warmth = 0.08f, contrast = 0.26f, blacks = -0.14f, highlights = 0.04f, whites = 0.08f, clarity = 0.16f, sharpness = 0.10f, saturation = 0.34f, fade = 0.02f, grain = 0.14f, vignette = -0.22f, chromatic = 0.20f, halation = 0.18f),
        colorPreset("cin_crepusculo", "Crepúsculo", FilterCategory.CINEMA, "Hora azul suave", rGain = 0.956f, gGain = 0.998f, bGain = 1.052f, warmth = -0.18f, tint = -0.02f, contrast = 0.14f, blacks = -0.06f, saturation = -0.14f, fade = 0.08f, grain = 0.12f),
        colorPreset("cin_hora_magica", "Hora Mágica", FilterCategory.CINEMA, "Laranja e violeta do pôr", rGain = 1.052f, gGain = 0.996f, bGain = 1.016f, warmth = 0.16f, tint = 0.10f, contrast = 0.12f, blacks = -0.04f, highlights = -0.14f, saturation = 0.04f, fade = 0.06f, grain = 0.10f),
        colorPreset("cin_vapor", "Chuva Ácida", FilterCategory.CINEMA, "Esmeralda escuro noturno", rGain = 0.960f, gGain = 1.036f, bGain = 1.018f, warmth = -0.12f, tint = -0.14f, contrast = 0.20f, blacks = -0.10f, saturation = -0.08f, fade = 0.06f, grain = 0.16f),
        colorPreset("cin_day_for_night", "Noite Americana", FilterCategory.CINEMA, "Azul cobalto dramático", rGain = 0.910f, gGain = 0.968f, bGain = 1.088f, warmth = -0.28f, contrast = 0.24f, blacks = -0.14f, saturation = -0.20f, fade = 0.02f, grain = 0.12f),
        colorPreset("cin_velvet_dark", "Terciopelo", FilterCategory.CINEMA, "Sombras vinho e dourado", rGain = 1.034f, gGain = 0.986f, bGain = 0.998f, warmth = 0.08f, tint = 0.08f, contrast = 0.20f, blacks = -0.10f, saturation = -0.10f, fade = 0.08f, grain = 0.14f),

        // ==================== 4) VINTAGE (29) ====================
        colorPreset("sx70", "SX-70", FilterCategory.VINTAGE, "Filme instantâneo nostálgico", rGain = 1.035f, gGain = 1.002f, bGain = 0.950f, crossRG = 0.026f, crossRB = -0.020f, warmth = 0.14f, tint = 0.03f, contrast = -0.08f, blacks = 0.09f, shadows = 0.08f, highlights = -0.12f, clarity = -0.10f, saturation = -0.14f, fade = 0.18f, grain = 0.20f, vignette = -0.24f, chromatic = 0.16f, sTint = floatArrayOf(0.020f, 0.018f, 0.034f)),
        colorPreset("vsco_a6", "Studio A6", FilterCategory.VINTAGE, "Minimalista e limpo", rGain = 1.008f, gGain = 1.004f, bGain = 0.996f, warmth = 0.04f, tint = 0.02f, contrast = 0.06f, blacks = 0.03f, highlights = -0.08f, clarity = 0.05f, saturation = -0.14f, fade = 0.11f, grain = 0.10f),
        colorPreset("vintage_fita_90s", "Fita 90s", FilterCategory.VINTAGE, "VHS chroma bleed editorial", rGain = 1.022f, gGain = 1.018f, bGain = 0.968f, warmth = 0.08f, tint = -0.04f, contrast = -0.10f, blacks = 0.10f, highlights = -0.12f, clarity = -0.08f, saturation = -0.20f, fade = 0.22f, grain = 0.34f, vignette = -0.26f, chromatic = 0.42f),
        colorPreset("vintage_sol_74", "Sol de 74", FilterCategory.VINTAGE, "Âmbar queimado e fade", rGain = 1.072f, gGain = 1.008f, bGain = 0.902f, warmth = 0.28f, tint = 0.04f, contrast = -0.04f, blacks = 0.07f, highlights = -0.14f, clarity = -0.06f, saturation = -0.08f, fade = 0.16f, grain = 0.20f),
        colorPreset("vin_polaroid_600", "Polaroid 600", FilterCategory.VINTAGE, "Instantâneo azulado clássico", rGain = 1.006f, gGain = 1.012f, bGain = 1.018f, warmth = 0.02f, tint = -0.02f, contrast = -0.06f, blacks = 0.08f, saturation = -0.16f, fade = 0.16f, grain = 0.15f),
        colorPreset("vin_instax_soft", "Instax Pastel", FilterCategory.VINTAGE, "Branco leitoso suave", rGain = 1.018f, gGain = 1.016f, bGain = 1.008f, warmth = 0.04f, contrast = -0.12f, blacks = 0.10f, highlights = -0.12f, saturation = -0.22f, fade = 0.20f, grain = 0.10f),
        colorPreset("vin_kodachrome_64", "Kodachrome 64", FilterCategory.VINTAGE, "Vermelhos ricos anos 60", rGain = 1.046f, gGain = 1.008f, bGain = 0.962f, warmth = 0.14f, contrast = 0.20f, blacks = -0.08f, clarity = 0.12f, saturation = 0.06f, fade = 0.06f, grain = 0.14f),
        colorPreset("vin_agfa_vista", "Agfa Vista", FilterCategory.VINTAGE, "Contrastado com verde quente", rGain = 1.038f, gGain = 1.022f, bGain = 0.958f, warmth = 0.12f, tint = -0.04f, contrast = 0.14f, blacks = -0.02f, saturation = 0.08f, fade = 0.08f, grain = 0.18f),
        colorPreset("vin_lomo_lc", "Lomo LC-A", FilterCategory.VINTAGE, "Vinheta pesada e aberração", rGain = 1.048f, gGain = 1.016f, bGain = 1.032f, warmth = 0.08f, contrast = 0.26f, blacks = -0.10f, saturation = 0.20f, fade = 0.06f, grain = 0.28f, vignette = -0.44f, chromatic = 0.36f),
        colorPreset("vin_diana_f", "Diana F+", FilterCategory.VINTAGE, "Lente plástica e franja RGB", rGain = 1.026f, gGain = 1.004f, bGain = 1.018f, warmth = 0.06f, tint = 0.05f, contrast = -0.08f, blacks = 0.09f, clarity = -0.14f, saturation = -0.10f, fade = 0.18f, grain = 0.24f, vignette = -0.50f, chromatic = 0.46f),
        colorPreset("vin_super8", "Super 8", FilterCategory.VINTAGE, "Película caseira com halation", rGain = 1.064f, gGain = 1.022f, bGain = 0.916f, warmth = 0.24f, contrast = 0.08f, blacks = 0.04f, saturation = -0.08f, fade = 0.14f, grain = 0.36f, vignette = -0.32f, chromatic = 0.34f, halation = 0.38f),
        colorPreset("vin_cassetta", "Cassete 88", FilterCategory.VINTAGE, "Festa flash de sala", rGain = 1.030f, gGain = 1.010f, bGain = 0.978f, warmth = 0.10f, contrast = 0.10f, blacks = 0.06f, saturation = -0.14f, fade = 0.16f, grain = 0.22f),
        colorPreset("vin_desbotado", "Desbotado", FilterCategory.VINTAGE, "Álbum guardado ao sol", rGain = 1.028f, gGain = 1.016f, bGain = 0.968f, warmth = 0.10f, contrast = -0.16f, blacks = 0.14f, highlights = -0.14f, saturation = -0.28f, fade = 0.26f, grain = 0.16f),
        colorPreset("vin_verao_79", "Verão 79", FilterCategory.VINTAGE, "Praia queimada nostálgica", rGain = 1.058f, gGain = 1.016f, bGain = 0.928f, warmth = 0.22f, tint = 0.02f, contrast = 0.02f, blacks = 0.05f, saturation = -0.06f, fade = 0.16f, grain = 0.18f),
        colorPreset("vin_outono_72", "Outono 72", FilterCategory.VINTAGE, "Ferrugem e mostarda", rGain = 1.062f, gGain = 1.006f, bGain = 0.908f, warmth = 0.24f, tint = 0.04f, contrast = 0.10f, blacks = 0.02f, saturation = -0.12f, fade = 0.14f, grain = 0.18f),
        colorPreset("vin_kiosk_98", "Quiosque 98", FilterCategory.VINTAGE, "Câmera descartável verde", rGain = 0.996f, gGain = 1.036f, bGain = 0.986f, warmth = -0.02f, tint = -0.10f, contrast = 0.12f, blacks = 0.04f, saturation = -0.08f, fade = 0.14f, grain = 0.24f),
        colorPreset("vin_fun_saver", "Descartável", FilterCategory.VINTAGE, "Flash direto e sombra verde", rGain = 1.024f, gGain = 1.030f, bGain = 0.968f, warmth = 0.06f, tint = -0.08f, contrast = 0.14f, blacks = 0.05f, saturation = -0.06f, fade = 0.12f, grain = 0.26f),
        colorPreset("vin_revista_80", "Revista 80", FilterCategory.VINTAGE, "Impressão offset macia", rGain = 1.026f, gGain = 1.010f, bGain = 0.978f, warmth = 0.08f, tint = 0.03f, contrast = 0.04f, blacks = 0.07f, saturation = -0.22f, fade = 0.18f, grain = 0.14f),
        colorPreset("vin_m4", "VSCO M4", FilterCategory.VINTAGE, "Oliva fosco silencioso", rGain = 1.008f, gGain = 1.018f, bGain = 0.978f, warmth = 0.06f, tint = -0.04f, contrast = 0.02f, blacks = 0.06f, saturation = -0.24f, fade = 0.18f, grain = 0.12f),
        colorPreset("vin_hb2", "HB Clássico", FilterCategory.VINTAGE, "Frio limpo com contraste", rGain = 0.982f, gGain = 1.004f, bGain = 1.028f, warmth = -0.08f, contrast = 0.14f, blacks = -0.04f, saturation = -0.18f, fade = 0.10f, grain = 0.10f),
        colorPreset("vin_f2", "F2 Creme", FilterCategory.VINTAGE, "Leve e arejado com fade", rGain = 1.012f, gGain = 1.014f, bGain = 1.008f, warmth = 0.02f, contrast = -0.04f, blacks = 0.06f, saturation = -0.18f, fade = 0.16f, grain = 0.10f),
        colorPreset("vin_g3", "G3 Quente", FilterCategory.VINTAGE, "Sombra suave e pele dourada", rGain = 1.042f, gGain = 1.014f, bGain = 0.958f, warmth = 0.15f, contrast = 0.04f, blacks = 0.03f, saturation = -0.12f, fade = 0.14f, grain = 0.12f),
        colorPreset("vin_c1", "C1 Vibrante", FilterCategory.VINTAGE, "Verão retrô saturado", rGain = 1.044f, gGain = 1.018f, bGain = 0.988f, warmth = 0.12f, contrast = 0.14f, blacks = -0.02f, saturation = 0.10f, fade = 0.10f, grain = 0.14f),
        colorPreset("vin_a4", "A4 Editorial", FilterCategory.VINTAGE, "Analógico neutro clássico", rGain = 1.018f, gGain = 1.010f, bGain = 0.990f, warmth = 0.06f, contrast = 0.06f, blacks = 0.04f, saturation = -0.16f, fade = 0.14f, grain = 0.12f),
        colorPreset("vin_kk2", "KK2 Solar", FilterCategory.VINTAGE, "Dourado forte vintage", rGain = 1.060f, gGain = 1.016f, bGain = 0.922f, warmth = 0.22f, contrast = 0.08f, blacks = 0.02f, saturation = -0.04f, fade = 0.12f, grain = 0.18f),
        colorPreset("vin_t1", "T1 Melancólico", FilterCategory.VINTAGE, "Fade profundo e sombras frias", rGain = 0.992f, gGain = 1.004f, bGain = 1.018f, warmth = -0.06f, contrast = -0.10f, blacks = 0.12f, saturation = -0.26f, fade = 0.24f, grain = 0.14f),
        colorPreset("vin_e6", "E6 Slide Velho", FilterCategory.VINTAGE, "Azul-petróleo e ocre", rGain = 1.028f, gGain = 1.020f, bGain = 0.976f, warmth = 0.08f, tint = -0.06f, contrast = 0.12f, blacks = 0.02f, saturation = -0.10f, fade = 0.14f, grain = 0.18f),
        colorPreset("vin_orwo", "ORWO 70", FilterCategory.VINTAGE, "Leste europeu fosco", rGain = 1.016f, gGain = 1.026f, bGain = 0.946f, warmth = 0.10f, tint = -0.08f, contrast = 0.06f, blacks = 0.05f, saturation = -0.24f, fade = 0.16f, grain = 0.22f),
        colorPreset("vin_caixa_sapatos", "Caixa Antiga", FilterCategory.VINTAGE, "Memória de papel fosco", rGain = 1.038f, gGain = 1.016f, bGain = 0.946f, warmth = 0.14f, contrast = -0.08f, blacks = 0.09f, saturation = -0.32f, fade = 0.20f, grain = 0.20f),

        // ==================== 5) SÉPIA (29) ====================
        // All 29 sepia presets keep monochrome=false and calibrated matrices guaranteeing R > G > B
        sepiaPreset("sepia_classico", "Sépia Clássico", "Prata virada em marrom", rScale = 1.04f, gScale = 0.92f, bScale = 0.72f, contrast = 0.10f, blacks = -0.04f, fade = 0.06f, grain = 0.12f),
        sepiaPreset("sepia_cobre", "Cobre Quente", "Sépia avermelhado forte", rScale = 1.12f, gScale = 0.84f, bScale = 0.58f, contrast = 0.14f, blacks = -0.06f, clarity = 0.08f, fade = 0.04f, grain = 0.14f, warmShift = 0.032f),
        sepiaPreset("sepia_papel_antigo", "Papel Antigo", "Albumina suave com fade", rScale = 1.02f, gScale = 0.92f, bScale = 0.76f, contrast = -0.06f, blacks = 0.09f, fade = 0.18f, grain = 0.18f),
        sepiaPreset("sepia_cafe_escuro", "Café Escuro", "Sépia profundo de alto contraste", rScale = 1.00f, gScale = 0.84f, bScale = 0.62f, contrast = 0.22f, blacks = -0.14f, clarity = 0.14f, fade = 0.03f, grain = 0.14f),
        sepiaPreset("sep_daguerre", "Daguerre", "Prata oxidada de 1850", rScale = 0.98f, gScale = 0.90f, bScale = 0.78f, contrast = 0.18f, blacks = -0.10f, clarity = 0.12f, fade = 0.06f, grain = 0.18f, warmShift = 0.016f),
        sepiaPreset("sep_cha_preto", "Chá Preto", "Infusão âmbar fechada", rScale = 1.06f, gScale = 0.88f, bScale = 0.64f, contrast = 0.12f, blacks = -0.06f, fade = 0.08f, grain = 0.14f),
        sepiaPreset("sep_mel_velho", "Mel Velho", "Dourado doce e macio", rScale = 1.10f, gScale = 0.94f, bScale = 0.66f, contrast = 0.04f, blacks = 0.02f, fade = 0.10f, grain = 0.10f, warmShift = 0.030f),
        sepiaPreset("sep_cacau", "Cacau", "Chocolate quente contrastado", rScale = 1.02f, gScale = 0.86f, bScale = 0.66f, contrast = 0.20f, blacks = -0.12f, fade = 0.04f, grain = 0.12f),
        sepiaPreset("sep_canela", "Canela", "Especiaria quente editorial", rScale = 1.10f, gScale = 0.88f, bScale = 0.62f, contrast = 0.12f, blacks = -0.04f, fade = 0.06f, grain = 0.12f),
        sepiaPreset("sep_pergaminho", "Pergaminho", "Branco amarelado suave", rScale = 1.05f, gScale = 0.96f, bScale = 0.80f, contrast = -0.08f, blacks = 0.10f, fade = 0.20f, grain = 0.14f),
        sepiaPreset("sep_areia", "Areia", "Bege fino e luminoso", rScale = 1.04f, gScale = 0.94f, bScale = 0.78f, contrast = -0.02f, blacks = 0.04f, fade = 0.12f, grain = 0.08f),
        sepiaPreset("sep_ouro_fosco", "Ouro Fosco", "Sépia solar minimalista", rScale = 1.08f, gScale = 0.94f, bScale = 0.68f, contrast = 0.06f, blacks = 0.03f, fade = 0.14f, grain = 0.10f),
        sepiaPreset("sep_terracota", "Barro", "Terracota monocromático", rScale = 1.12f, gScale = 0.86f, bScale = 0.60f, contrast = 0.10f, blacks = -0.02f, fade = 0.08f, grain = 0.14f),
        sepiaPreset("sep_nogueira", "Nogueira", "Madeira nobre escura", rScale = 1.01f, gScale = 0.86f, bScale = 0.68f, contrast = 0.18f, blacks = -0.10f, clarity = 0.10f, fade = 0.04f, grain = 0.12f),
        sepiaPreset("sep_bronze", "Bronze Antigo", "Escultura quente clássica", rScale = 1.06f, gScale = 0.90f, bScale = 0.66f, contrast = 0.16f, blacks = -0.08f, clarity = 0.14f, fade = 0.04f, grain = 0.12f),
        sepiaPreset("sep_ambar", "Âmbar Puro", "Luz de vela profunda", rScale = 1.14f, gScale = 0.90f, bScale = 0.56f, contrast = 0.12f, blacks = -0.05f, fade = 0.06f, grain = 0.12f, warmShift = 0.034f),
        sepiaPreset("sep_tabaco", "Tabaco", "Folha seca de arquivo", rScale = 1.05f, gScale = 0.89f, bScale = 0.68f, contrast = 0.14f, blacks = -0.04f, fade = 0.10f, grain = 0.16f),
        sepiaPreset("sep_espresso", "Espresso", "Preto quente de cafeteria", rScale = 0.98f, gScale = 0.84f, bScale = 0.68f, contrast = 0.28f, blacks = -0.16f, clarity = 0.16f, fade = 0.02f, grain = 0.12f),
        sepiaPreset("sep_seda_creme", "Seda Creme", "Sépia leve de retrato", rScale = 1.02f, gScale = 0.95f, bScale = 0.82f, contrast = 0.02f, blacks = 0.03f, fade = 0.12f, grain = 0.06f),
        sepiaPreset("sep_album_1920", "Álbum 1920", "Memória de família macia", rScale = 1.04f, gScale = 0.92f, bScale = 0.72f, contrast = -0.04f, blacks = 0.08f, fade = 0.22f, grain = 0.24f),
        sepiaPreset("sep_selênio_quente", "Selênio", "Viragem quente de laboratório", rScale = 1.00f, gScale = 0.90f, bScale = 0.78f, contrast = 0.16f, blacks = -0.08f, clarity = 0.12f, fade = 0.04f, grain = 0.10f),
        sepiaPreset("sep_siena", "Siena", "Pigmento mineral quente", rScale = 1.09f, gScale = 0.87f, bScale = 0.63f, contrast = 0.10f, blacks = -0.02f, fade = 0.08f, grain = 0.14f),
        sepiaPreset("sep_linho_velho", "Linho Seco", "Desbotado quente editorial", rScale = 1.03f, gScale = 0.94f, bScale = 0.78f, contrast = -0.10f, blacks = 0.12f, fade = 0.24f, grain = 0.16f),
        sepiaPreset("sep_carvalho", "Carvalho", "Médio contraste amadeirado", rScale = 1.04f, gScale = 0.89f, bScale = 0.69f, contrast = 0.12f, blacks = -0.06f, clarity = 0.08f, fade = 0.06f, grain = 0.12f),
        sepiaPreset("sep_latao", "Latão", "Brilho metálico dourado", rScale = 1.08f, gScale = 0.96f, bScale = 0.66f, contrast = 0.14f, blacks = -0.06f, clarity = 0.14f, fade = 0.04f, grain = 0.10f),
        sepiaPreset("sep_poeira", "Poeira", "Grão fino sépia leve", rScale = 1.03f, gScale = 0.92f, bScale = 0.76f, contrast = 0.02f, blacks = 0.06f, fade = 0.16f, grain = 0.20f),
        sepiaPreset("sep_tinta_cafe", "Tinta Café", "Contraste artístico marrom", rScale = 1.02f, gScale = 0.84f, bScale = 0.62f, contrast = 0.24f, blacks = -0.12f, fade = 0.05f, grain = 0.14f),
        sepiaPreset("sep_marfim_sep", "Marfim Sépia", "Clareira quente suave", rScale = 1.04f, gScale = 0.96f, bScale = 0.84f, contrast = -0.02f, blacks = 0.05f, fade = 0.14f, grain = 0.08f),
        sepiaPreset("sep_vinho_sep", "Mogno", "Sépia profundo avermelhado", rScale = 1.08f, gScale = 0.82f, bScale = 0.60f, contrast = 0.18f, blacks = -0.10f, clarity = 0.10f, fade = 0.04f, grain = 0.14f, warmShift = 0.030f),

        // ==================== 6) P&B (29) ====================
        monoPreset("leica_m", "Leica M", "Prata gelatinosa P&B", 0.42f, 0.48f, 0.10f, contrast = 0.24f, blacks = -0.12f, highlights = -0.08f, clarity = 0.20f, sharpness = 0.12f, fade = 0.04f, grain = 0.15f, badge = "B&W"),
        monoPreset("trix_400", "Tri-X 400", "Grão clássico de rua", 0.34f, 0.54f, 0.12f, contrast = 0.28f, blacks = -0.12f, highlights = -0.06f, clarity = 0.20f, sharpness = 0.12f, fade = 0.05f, grain = 0.34f, vignette = -0.18f),
        monoPreset("ilford_hp5", "Ilford HP5", "Cinzas amplos e suaves", 0.28f, 0.56f, 0.16f, contrast = 0.08f, blacks = 0.04f, highlights = -0.14f, clarity = 0.06f, sharpness = 0.06f, fade = 0.12f, grain = 0.22f, vignette = -0.10f),
        monoPreset("pb_alto_contraste", "Alto Contraste", "Dramático editorial P&B", 0.46f, 0.44f, 0.10f, contrast = 0.42f, blacks = -0.22f, highlights = 0.08f, clarity = 0.26f, sharpness = 0.14f, fade = 0.0f, grain = 0.12f, vignette = -0.22f),
        monoPreset("pb_delta_100", "Delta 100", "Grão finíssimo de estúdio", 0.30f, 0.58f, 0.12f, contrast = 0.14f, blacks = -0.06f, clarity = 0.12f, sharpness = 0.12f, fade = 0.02f, grain = 0.04f),
        monoPreset("pb_delta_3200", "Delta 3200", "Noturno granulado intenso", 0.36f, 0.50f, 0.14f, contrast = 0.18f, blacks = 0.02f, clarity = 0.10f, fade = 0.10f, grain = 0.44f, vignette = -0.22f),
        monoPreset("pb_acros_100", "Fuji Acros", "Pretos puros e grão mínimo", 0.38f, 0.52f, 0.10f, contrast = 0.22f, blacks = -0.14f, clarity = 0.18f, sharpness = 0.14f, fade = 0.01f, grain = 0.02f, vignette = -0.12f),
        monoPreset("pb_tmax_400", "T-Max 400", "Definição clínica moderna", 0.32f, 0.56f, 0.12f, contrast = 0.16f, blacks = -0.08f, clarity = 0.14f, sharpness = 0.10f, fade = 0.03f, grain = 0.12f),
        monoPreset("pb_pan_f", "Pan F 50", "Riqueza extrema de tons", 0.34f, 0.54f, 0.12f, contrast = 0.22f, blacks = -0.10f, clarity = 0.18f, sharpness = 0.14f, fade = 0.01f, grain = 0.05f),
        monoPreset("pb_double_x", "Double-X", "Cinema clássico 35mm", 0.36f, 0.52f, 0.12f, contrast = 0.24f, blacks = -0.10f, clarity = 0.16f, fade = 0.06f, grain = 0.22f),
        monoPreset("pb_fp4", "FP4 Plus", "Equilíbrio analógico neutro", 0.30f, 0.57f, 0.13f, contrast = 0.12f, blacks = -0.04f, clarity = 0.10f, fade = 0.05f, grain = 0.12f),
        monoPreset("pb_noir", "Noir 1948", "Sombras profundas dramáticas", 0.44f, 0.44f, 0.12f, contrast = 0.36f, blacks = -0.18f, clarity = 0.24f, fade = 0.02f, grain = 0.18f, vignette = -0.36f),
        monoPreset("pb_prata", "Prata Viva", "Branco brilhante e limpo", 0.33f, 0.55f, 0.12f, contrast = 0.18f, blacks = -0.06f, highlights = 0.06f, clarity = 0.12f, fade = 0.0f, grain = 0.06f),
        monoPreset("pb_carvao", "Carvão", "Preto fosco com fade", 0.38f, 0.50f, 0.12f, contrast = 0.16f, blacks = 0.06f, clarity = 0.12f, fade = 0.18f, grain = 0.20f),
        monoPreset("pb_grafite", "Grafite", "Cinzas suaves de lápis", 0.29f, 0.58f, 0.13f, contrast = 0.02f, blacks = 0.05f, clarity = 0.04f, fade = 0.14f, grain = 0.12f),
        monoPreset("pb_chumbo", "Chumbo", "Denso urbano e áspero", 0.40f, 0.48f, 0.12f, contrast = 0.28f, blacks = -0.12f, clarity = 0.22f, fade = 0.05f, grain = 0.22f),
        monoPreset("pb_algodao", "Algodão", "High-key macio e arejado", 0.35f, 0.55f, 0.10f, contrast = -0.06f, blacks = 0.08f, highlights = 0.04f, clarity = -0.04f, fade = 0.16f, grain = 0.08f),
        monoPreset("pb_filtro_vermelho", "Filtro Verm.", "Céu negro e pele clara", 0.72f, 0.22f, 0.06f, contrast = 0.28f, blacks = -0.14f, clarity = 0.20f, fade = 0.02f, grain = 0.14f),
        monoPreset("pb_filtro_laranja", "Filtro Laranja", "Pele luminosa e nuvens", 0.56f, 0.36f, 0.08f, contrast = 0.20f, blacks = -0.10f, clarity = 0.16f, fade = 0.03f, grain = 0.12f),
        monoPreset("pb_filtro_amarelo", "Filtro Amarelo", "Contraste suave de rua", 0.44f, 0.48f, 0.08f, contrast = 0.16f, blacks = -0.08f, clarity = 0.14f, fade = 0.04f, grain = 0.12f),
        monoPreset("pb_filtro_verde", "Filtro Verde", "Folhagens abertas e ricas", 0.18f, 0.70f, 0.12f, contrast = 0.14f, blacks = -0.06f, clarity = 0.12f, fade = 0.04f, grain = 0.12f),
        monoPreset("pb_filtro_azul", "Filtro Azul", "Névoa e textura de pele", 0.10f, 0.30f, 0.60f, contrast = 0.18f, blacks = -0.08f, clarity = 0.14f, fade = 0.06f, grain = 0.14f),
        monoPreset("pb_jornal", "Jornal", "Contraste cru de impresso", 0.34f, 0.54f, 0.12f, contrast = 0.30f, blacks = 0.04f, clarity = 0.20f, fade = 0.14f, grain = 0.28f),
        monoPreset("pb_moda_bw", "Moda P&B", "Satinado e contraste chic", 0.40f, 0.50f, 0.10f, contrast = 0.26f, blacks = -0.14f, clarity = 0.16f, sharpness = 0.12f, fade = 0.04f, grain = 0.08f),
        monoPreset("pb_cinza_urbano", "Concreto", "Arquitetura limpa e seca", 0.30f, 0.56f, 0.14f, contrast = 0.22f, blacks = -0.10f, clarity = 0.24f, sharpness = 0.14f, fade = 0.02f, grain = 0.10f),
        monoPreset("pb_neve", "Neve", "Tons altos e pureza fria", 0.26f, 0.56f, 0.18f, contrast = 0.04f, blacks = 0.02f, highlights = 0.04f, clarity = 0.06f, fade = 0.10f, grain = 0.08f),
        monoPreset("pb_obsidiana", "Obsidiana", "Sombra total dramática", 0.42f, 0.46f, 0.12f, contrast = 0.38f, blacks = -0.22f, clarity = 0.22f, fade = 0.0f, grain = 0.12f),
        monoPreset("pb_platina", "Platina", "Meios-tons sedosos de arte", 0.34f, 0.52f, 0.14f, contrast = 0.08f, blacks = 0.03f, clarity = 0.10f, fade = 0.10f, grain = 0.10f),
        monoPreset("pb_estacao", "Estação", "Documental de inverno", 0.32f, 0.54f, 0.14f, contrast = 0.18f, blacks = -0.06f, clarity = 0.16f, fade = 0.08f, grain = 0.18f)
    )

    fun byCategory(category: FilterCategory): List<CameraFilterPreset> =
        ALL.filter { it.category == category }

    fun findById(id: String): CameraFilterPreset =
        ALL.firstOrNull { it.id == id } ?: NONE
}
