package com.pix.studio.model

import android.graphics.Bitmap
import android.graphics.RectF

enum class FrameCategory(val label: String) {
    POLAROID_REAL("Polaroids Realistas"),
    POLAROID_2D("Polaroids 2D"),
    CLASSIC("Molduras Clássicas")
}

enum class CaptionFontStyle(val label: String) {
    EDITORIAL("Editorial"),
    MONO("Máquina"),
    SERIF_ITALIC("Manuscrita")
}

enum class FrameStyle(
    val label: String,
    val category: FrameCategory,
    val cardAspect: Float, // width / height of full framed card
    val windowNormalized: RectF, // photo aperture inside card (0..1)
    val assetPath: String? = null,
    val editableBorderColor: Boolean = true,
    val cornerRadiusRatio: Float = 0f,
    val supportsCaption: Boolean = false
) {
    // 1) Realistic Nano Banana Polaroid Frames (exact sub-pixel measured apertures)
    REAL_POLAROID_CLASSIC(
        label = "Polaroid 600",
        category = FrameCategory.POLAROID_REAL,
        cardAspect = 0.75f,
        windowNormalized = RectF(0.0949f, 0.0851f, 0.9051f, 0.7118f),
        assetPath = "frames/polaroid_classic_real.png",
        editableBorderColor = false,
        supportsCaption = true
    ),
    REAL_POLAROID_MINI(
        label = "Instax Mini",
        category = FrameCategory.POLAROID_REAL,
        cardAspect = 0.6667f,
        windowNormalized = RectF(0.0649f, 0.0817f, 0.9363f, 0.8325f),
        assetPath = "frames/polaroid_mini_real.png",
        editableBorderColor = false,
        supportsCaption = true
    ),
    REAL_POLAROID_WIDE(
        label = "Instax Wide",
        category = FrameCategory.POLAROID_REAL,
        cardAspect = 1.3333f,
        windowNormalized = RectF(0.0625f, 0.0856f, 0.9375f, 0.8056f),
        assetPath = "frames/polaroid_wide_real.png",
        editableBorderColor = false,
        supportsCaption = true
    ),
    REAL_POLAROID_VINTAGE(
        label = "Vintage 70s",
        category = FrameCategory.POLAROID_REAL,
        cardAspect = 0.75f,
        windowNormalized = RectF(0.0671f, 0.0547f, 0.9340f, 0.8030f),
        assetPath = "frames/polaroid_vintage_real.png",
        editableBorderColor = false,
        supportsCaption = true
    ),

    // 2) Flat 2D Polaroids (editable border color + caption!)
    FLAT_POLAROID_CLASSIC(
        label = "2D Clássica",
        category = FrameCategory.POLAROID_2D,
        cardAspect = 0.83f,
        windowNormalized = RectF(0.065f, 0.055f, 0.935f, 0.785f),
        editableBorderColor = true,
        cornerRadiusRatio = 0.012f,
        supportsCaption = true
    ),
    FLAT_POLAROID_MINI(
        label = "2D Mini",
        category = FrameCategory.POLAROID_2D,
        cardAspect = 0.63f,
        windowNormalized = RectF(0.075f, 0.052f, 0.925f, 0.792f),
        editableBorderColor = true,
        cornerRadiusRatio = 0.016f,
        supportsCaption = true
    ),
    FLAT_POLAROID_WIDE(
        label = "2D Wide",
        category = FrameCategory.POLAROID_2D,
        cardAspect = 1.26f,
        windowNormalized = RectF(0.052f, 0.056f, 0.948f, 0.815f),
        editableBorderColor = true,
        cornerRadiusRatio = 0.012f,
        supportsCaption = true
    ),
    FLAT_POLAROID_STORY(
        label = "2D Story",
        category = FrameCategory.POLAROID_2D,
        cardAspect = 0.58f,
        windowNormalized = RectF(0.055f, 0.036f, 0.945f, 0.840f),
        editableBorderColor = true,
        cornerRadiusRatio = 0.022f,
        supportsCaption = true
    ),

    // 3) Classic Frames (editable border color!)
    CLASSIC_GALLERY_THIN(
        label = "Galeria Fina",
        category = FrameCategory.CLASSIC,
        cardAspect = 0.82f,
        windowNormalized = RectF(0.042f, 0.035f, 0.958f, 0.965f),
        editableBorderColor = true,
        cornerRadiusRatio = 0f,
        supportsCaption = false
    ),
    CLASSIC_EDITORIAL_MATTE(
        label = "Editorial",
        category = FrameCategory.CLASSIC,
        cardAspect = 0.80f,
        windowNormalized = RectF(0.11f, 0.09f, 0.89f, 0.91f),
        editableBorderColor = true,
        cornerRadiusRatio = 0f,
        supportsCaption = true
    ),
    CLASSIC_FILM_35MM(
        label = "Filme 35mm",
        category = FrameCategory.CLASSIC,
        cardAspect = 0.72f,
        windowNormalized = RectF(0.13f, 0.05f, 0.87f, 0.95f),
        editableBorderColor = true,
        cornerRadiusRatio = 0.01f,
        supportsCaption = false
    ),
    CLASSIC_ONEUI_ROUNDED(
        label = "One UI Card",
        category = FrameCategory.CLASSIC,
        cardAspect = 0.80f,
        windowNormalized = RectF(0.035f, 0.028f, 0.965f, 0.972f),
        editableBorderColor = true,
        cornerRadiusRatio = 0.09f,
        supportsCaption = false
    ),
    BORDERLESS(
        label = "Sem Borda",
        category = FrameCategory.CLASSIC,
        cardAspect = 0.80f,
        windowNormalized = RectF(0f, 0f, 1f, 1f),
        editableBorderColor = false,
        cornerRadiusRatio = 0.025f,
        supportsCaption = false
    )
}

enum class CollageAspect(
    val label: String,
    val description: String,
    val ratio: Float
) {
    PORTRAIT_4_5("Feed 4:5", "Instagram Feed (4:5)", 4f / 5f),
    PORTRAIT_3_4("Grid 3:4", "Instagram Grid (3:4)", 3f / 4f),
    STORY_9_16("Stories 9:16", "Stories / Reels (9:16)", 9f / 16f),
    SQUARE_1_1("Post 1:1", "Instagram Quadrado (1:1)", 1f),
    LANDSCAPE_16_9("Capa 16:9", "Horizontal (16:9)", 16f / 9f)
}

enum class CollageLayoutMode(val label: String) {
    FREEFORM("Livre"),
    POLAROID_SCATTER("Polaroids"),
    SINGLE_HERO("Hero"),
    DUO_SIDE("Duo"),
    TRIO_EDITORIAL("Trio"),
    QUAD_GRID("2×2")
}

data class CollageItem(
    val id: String,
    val bitmap: Bitmap,
    val originalBitmap: Bitmap = bitmap,
    val editState: EditState = EditState.DEFAULT,
    val x: Float = 0.5f, // normalized canvas center
    val y: Float = 0.5f,
    val scale: Float = 0.72f, // width fraction of canvas width
    val rotationDeg: Float = 0f,
    val zIndex: Int = 0,
    val frameStyle: FrameStyle = FrameStyle.REAL_POLAROID_CLASSIC,
    val borderColorArgb: Int = 0xFFF7F5F0.toInt(),
    val caption: String = "",
    val captionFont: CaptionFontStyle = CaptionFontStyle.EDITORIAL,
    val showShadow: Boolean = true,
    // Framing of the photograph inside its frame aperture
    val photoZoom: Float = 1f,
    val photoOffsetX: Float = 0f, // -1f..1f within available crop slack
    val photoOffsetY: Float = 0f  // -1f..1f within available crop slack
)

data class CollageState(
    val aspect: CollageAspect = CollageAspect.PORTRAIT_4_5,
    val layoutMode: CollageLayoutMode = CollageLayoutMode.FREEFORM,
    val backgroundColorArgb: Int = 0xFF141418.toInt(),
    val items: List<CollageItem> = emptyList(),
    val selectedItemId: String? = null
)

object StudioPalette {
    val FRAME_SWATCHES = listOf(
        0xFFF7F5F0.toInt(), // Archival Warm White
        0xFFFFFFFF.toInt(), // Pure Gallery White
        0xFFEDE4D4.toInt(), // Vintage Cream
        0xFFD8C7B0.toInt(), // Champagne Sand
        0xFF121215.toInt(), // Obsidian Black
        0xFF232227.toInt(), // Dark Graphite
        0xFFC8A5A1.toInt(), // Dusty Rose
        0xFFA8B5A2.toInt(), // Sage Linen
        0xFF9AA8B8.toInt(), // Slate Blue
        0xFFC4A88B.toInt(), // Terracotta Kraft
        0xFF6B5344.toInt(), // Espresso Film
        0xFF2E3A46.toInt()  // Midnight Navy
    )

    val CANVAS_BACKGROUNDS = listOf(
        0xFF0E0E11.toInt(), // Deep Studio
        0xFF18181D.toInt(), // Charcoal
        0xFF24211E.toInt(), // Warm Darkroom
        0xFFF2EFE9.toInt(), // Paper Light
        0xFFE4DDD1.toInt(), // Warm Linen
        0xFFD8CCC4.toInt(), // Soft Clay
        0xFFC5CBC3.toInt(), // Mist Sage
        0xFF1F2730.toInt()  // Night Slate
    )
}
