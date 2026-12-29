package com.pix.studio.model

import kotlinx.serialization.Serializable

@Serializable
enum class BokehMode(val label: String) {
    OFF("Desligado"),
    RADIAL("Circular"),
    TILT_SHIFT("Tilt-Shift")
}

@Serializable
enum class CropAspect(val label: String, val subtitle: String, val ratio: Float?) {
    ORIGINAL("Original", "Sem corte", null),
    PORTRAIT_4_5("Feed 4:5", "Instagram Feed", 4f / 5f),
    SQUARE("Post 1:1", "Instagram Post", 1f),
    PORTRAIT_9_16("Stories 9:16", "Stories / Reels", 9f / 16f),
    PORTRAIT_3_4("Grid 3:4", "Instagram Grid", 3f / 4f),
    LANDSCAPE_4_3("Clássico 4:3", "Horizontal", 4f / 3f),
    LANDSCAPE_16_9("Capa 16:9", "Horizontal", 16f / 9f)
}

@Serializable
enum class DateStampFormat(val label: String, val pattern: String) {
    BR_SLASH("28/12/26", "dd/MM/yy"),
    BR_FULL("28/12/2026", "dd/MM/yyyy"),
    BR_DOTS("28.12.26", "dd.MM.yy"),
    BR_SPACE("28 12 '26", "dd MM ''yy"),
    QUARTZ_CLASSIC("'26 12 28", "''yy MM dd")
}

@Serializable
enum class DateStampFont(val label: String) {
    QUARTZ_LED("Quartz LED"),
    FILM_MONO("35mm Data"),
    VINTAGE_SERIF("Editorial"),
    CLEAN_CONDENSED("Limpa")
}

@Serializable
enum class DateStampPosition(val label: String) {
    BOTTOM_RIGHT("Inf. Dir"),
    BOTTOM_LEFT("Inf. Esq"),
    TOP_RIGHT("Sup. Dir"),
    TOP_LEFT("Sup. Esq")
}

object DateStampColors {
    val PRESETS = listOf(
        0xFFFF6B1A.toInt() to "Âmbar 90s",
        0xFFFF8C2E.toInt() to "Laranja Quartz",
        0xFFFF2E2E.toInt() to "Vermelho LED",
        0xFFFFD147.toInt() to "Ouro Vintage",
        0xFFF5F3EE.toInt() to "Branco Papel",
        0xFF7CE87C.toInt() to "Verde Digital"
    )
}

@Serializable
data class DateStampConfig(
    val enabled: Boolean = false,
    val dateMillis: Long = 0L,
    val isExifDate: Boolean = false,
    val format: DateStampFormat = DateStampFormat.BR_SLASH,
    val font: DateStampFont = DateStampFont.QUARTZ_LED,
    val colorArgb: Int = 0xFFFF6B1A.toInt(),
    val position: DateStampPosition = DateStampPosition.BOTTOM_RIGHT,
    val scale: Float = 1.0f,
    val showGlow: Boolean = true
) {
    fun withoutPhotoDate(): DateStampConfig = copy(dateMillis = 0L, isExifDate = false)
}

@Serializable
data class HslChannel(
    val hue: Float = 0f,
    val saturation: Float = 0f,
    val luminance: Float = 0f
) {
    fun isNeutral(): Boolean =
        kotlin.math.abs(hue) < 0.001f &&
            kotlin.math.abs(saturation) < 0.001f &&
            kotlin.math.abs(luminance) < 0.001f
}

object HslBand {
    val NAMES = listOf(
        "Vermelho",
        "Laranja",
        "Amarelo",
        "Verde",
        "Ciano",
        "Azul",
        "Roxo",
        "Magenta"
    )
    val COLORS = longArrayOf(
        0xFFE34B4B,
        0xFFEB8B38,
        0xFFE9C942,
        0xFF4FB368,
        0xFF3CB8C4,
        0xFF4A7FE0,
        0xFF9361DB,
        0xFFD9589E
    )
}

@Serializable
data class EditState(
    val filterId: String = "none",
    val filterStrength: Float = 0.85f,

    // Light
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val whites: Float = 0f,
    val blacks: Float = 0f,
    val fade: Float = 0f,

    // Color
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val vibrance: Float = 0f,
    val saturation: Float = 0f,
    val skinTone: Float = 0f,

    // Detail
    val sharpness: Float = 0f,
    val clarity: Float = 0f,
    val denoise: Float = 0f,
    val grain: Float = 0f,

    // Optics & Split Toning
    val vignette: Float = 0f,
    val chromaticAberration: Float = 0f,
    val shadowTintHue: Float = 0.58f,
    val shadowTintStrength: Float = 0f,
    val highlightTintHue: Float = 0.10f,
    val highlightTintStrength: Float = 0f,

    // Fun & Depth
    val fisheyeStrength: Float = 0f,
    val fisheyeCircular: Boolean = false,
    val fisheyeCenterX: Float = 0.5f,
    val fisheyeCenterY: Float = 0.5f,
    val bokehMode: BokehMode = BokehMode.OFF,
    val bokehStrength: Float = 0f,
    val bokehHighlightBloom: Float = 0.55f,
    val bokehFocusX: Float = 0.5f,
    val bokehFocusY: Float = 0.5f,
    val bokehFocusRadius: Float = 0.24f,
    val bokehTiltAngle: Float = 0f,

    // Analog Quartz Date Stamp
    val dateStamp: DateStampConfig = DateStampConfig(),

    // Geometry (excluded when saving Recipes)
    val straightenDegrees: Float = 0f,
    val rotationQuarterTurns: Int = 0,
    val flipHorizontal: Boolean = false,
    val aspectRatio: CropAspect = CropAspect.ORIGINAL,

    // Precision 8-channel HSL
    val hsl: List<HslChannel> = List(8) { HslChannel() }
) {
    fun withoutGeometry(): EditState = copy(
        straightenDegrees = 0f,
        rotationQuarterTurns = 0,
        flipHorizontal = false,
        aspectRatio = CropAspect.ORIGINAL,
        fisheyeCenterX = 0.5f,
        fisheyeCenterY = 0.5f,
        bokehFocusX = 0.5f,
        bokehFocusY = 0.5f,
        dateStamp = dateStamp.withoutPhotoDate()
    )

    fun normalizedHsl(): List<HslChannel> =
        if (hsl.size == 8) hsl else List(8) { idx -> hsl.getOrNull(idx) ?: HslChannel() }

    fun applyRecipe(recipeState: EditState): EditState = recipeState.copy(
        straightenDegrees = straightenDegrees,
        rotationQuarterTurns = rotationQuarterTurns,
        flipHorizontal = flipHorizontal,
        aspectRatio = aspectRatio,
        bokehFocusX = bokehFocusX,
        bokehFocusY = bokehFocusY,
        dateStamp = recipeState.dateStamp.copy(
            dateMillis = dateStamp.dateMillis,
            isExifDate = dateStamp.isExifDate
        ),
        hsl = recipeState.normalizedHsl()
    )

    fun isDefault(): Boolean {
        return filterId == "none" &&
            exposure == 0f && contrast == 0f && highlights == 0f && shadows == 0f &&
            whites == 0f && blacks == 0f && fade == 0f &&
            temperature == 0f && tint == 0f && vibrance == 0f && saturation == 0f && skinTone == 0f &&
            sharpness == 0f && clarity == 0f && denoise == 0f && grain == 0f &&
            vignette == 0f && chromaticAberration == 0f &&
            shadowTintStrength == 0f && highlightTintStrength == 0f &&
            fisheyeStrength == 0f && !fisheyeCircular &&
            fisheyeCenterX == 0.5f && fisheyeCenterY == 0.5f &&
            bokehMode == BokehMode.OFF && bokehStrength == 0f &&
            !dateStamp.enabled &&
            straightenDegrees == 0f && rotationQuarterTurns == 0 && !flipHorizontal &&
            aspectRatio == CropAspect.ORIGINAL &&
            normalizedHsl().all { it.isNeutral() }
    }

    companion object {
        val DEFAULT = EditState()
    }
}

enum class AdjustCategory(val label: String) {
    LIGHT("Luz"),
    COLOR("Cor"),
    DETAIL("Detalhe"),
    TONES("Tons");

    fun tools(): List<AdjustTool> = AdjustTool.entries.filter { it.category == this }
}

enum class AdjustTool(
    val id: String,
    val label: String,
    val category: AdjustCategory,
    val min: Float = -1f,
    val max: Float = 1f,
    val defaultValue: Float = 0f,
    val unitSuffix: String = ""
) {
    // Luz
    EXPOSURE("exposure", "Exposição", AdjustCategory.LIGHT, -1f, 1f, 0f),
    CONTRAST("contrast", "Contraste", AdjustCategory.LIGHT, -1f, 1f, 0f),
    HIGHLIGHTS("highlights", "Realces", AdjustCategory.LIGHT, -1f, 1f, 0f),
    SHADOWS("shadows", "Sombras", AdjustCategory.LIGHT, -1f, 1f, 0f),
    WHITES("whites", "Brancos", AdjustCategory.LIGHT, -1f, 1f, 0f),
    BLACKS("blacks", "Pretos", AdjustCategory.LIGHT, -1f, 1f, 0f),
    FADE("fade", "Fade", AdjustCategory.LIGHT, 0f, 1f, 0f),

    // Cor
    TEMPERATURE("temperature", "Temp", AdjustCategory.COLOR, -1f, 1f, 0f),
    TINT("tint", "Matiz", AdjustCategory.COLOR, -1f, 1f, 0f),
    VIBRANCE("vibrance", "Vibração", AdjustCategory.COLOR, -1f, 1f, 0f),
    SATURATION("saturation", "Saturação", AdjustCategory.COLOR, -1f, 1f, 0f),
    SKIN_TONE("skinTone", "Pele", AdjustCategory.COLOR, -1f, 1f, 0f),

    // Detalhe
    SHARPNESS("sharpness", "Nitidez", AdjustCategory.DETAIL, 0f, 1f, 0f),
    CLARITY("clarity", "Estrutura", AdjustCategory.DETAIL, -1f, 1f, 0f),
    DENOISE("denoise", "Ruído", AdjustCategory.DETAIL, 0f, 1f, 0f),
    GRAIN("grain", "Grão", AdjustCategory.DETAIL, 0f, 1f, 0f),

    // Tons & Óptica
    VIGNETTE("vignette", "Vinheta", AdjustCategory.TONES, -1f, 1f, 0f),
    SHADOW_TINT("shadowTintStrength", "Sombras+", AdjustCategory.TONES, 0f, 1f, 0f),
    HIGHLIGHT_TINT("highlightTintStrength", "Realces+", AdjustCategory.TONES, 0f, 1f, 0f),
    CHROMATIC("chromaticAberration", "Aberração", AdjustCategory.TONES, 0f, 1f, 0f);

    fun get(state: EditState): Float = when (this) {
        EXPOSURE -> state.exposure
        CONTRAST -> state.contrast
        HIGHLIGHTS -> state.highlights
        SHADOWS -> state.shadows
        WHITES -> state.whites
        BLACKS -> state.blacks
        TEMPERATURE -> state.temperature
        TINT -> state.tint
        VIBRANCE -> state.vibrance
        SATURATION -> state.saturation
        SKIN_TONE -> state.skinTone
        SHARPNESS -> state.sharpness
        CLARITY -> state.clarity
        DENOISE -> state.denoise
        GRAIN -> state.grain
        FADE -> state.fade
        VIGNETTE -> state.vignette
        SHADOW_TINT -> state.shadowTintStrength
        HIGHLIGHT_TINT -> state.highlightTintStrength
        CHROMATIC -> state.chromaticAberration
    }

    fun set(state: EditState, value: Float): EditState {
        val clamped = value.coerceIn(min, max)
        return when (this) {
            EXPOSURE -> state.copy(exposure = clamped)
            CONTRAST -> state.copy(contrast = clamped)
            HIGHLIGHTS -> state.copy(highlights = clamped)
            SHADOWS -> state.copy(shadows = clamped)
            WHITES -> state.copy(whites = clamped)
            BLACKS -> state.copy(blacks = clamped)
            TEMPERATURE -> state.copy(temperature = clamped)
            TINT -> state.copy(tint = clamped)
            VIBRANCE -> state.copy(vibrance = clamped)
            SATURATION -> state.copy(saturation = clamped)
            SKIN_TONE -> state.copy(skinTone = clamped)
            SHARPNESS -> state.copy(sharpness = clamped)
            CLARITY -> state.copy(clarity = clamped)
            DENOISE -> state.copy(denoise = clamped)
            GRAIN -> state.copy(grain = clamped)
            FADE -> state.copy(fade = clamped)
            VIGNETTE -> state.copy(vignette = clamped)
            SHADOW_TINT -> state.copy(shadowTintStrength = clamped)
            HIGHLIGHT_TINT -> state.copy(highlightTintStrength = clamped)
            CHROMATIC -> state.copy(chromaticAberration = clamped)
        }
    }
}
