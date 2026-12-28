package com.pix.studio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pix.studio.collage.CollageRenderer
import com.pix.studio.collage.ColorPaletteExtractor
import com.pix.studio.engine.AutoEnhanceAnalyzer
import com.pix.studio.model.CaptionFontStyle
import com.pix.studio.model.CollageAspect
import com.pix.studio.model.CollageItem
import com.pix.studio.model.CollageState
import com.pix.studio.model.EditState
import com.pix.studio.model.FrameCategory
import com.pix.studio.model.FrameStyle
import com.pix.studio.model.Recipe
import com.pix.studio.model.RecipeRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class CollageAndPersistenceInstrumentedTest {

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun allFourNanoBananaPolaroidAssetsLoadCleanly() {
        val renderer = CollageRenderer(context)
        val realFrames = FrameStyle.entries.filter { it.category == FrameCategory.POLAROID_REAL }
        assertEquals("Expected 4 realistic Nano Banana Polaroid frames", 4, realFrames.size)
        for (style in realFrames) {
            assertNotNull("${style.name} must define assetPath", style.assetPath)
            val bmp = renderer.getAssetFrame(style.assetPath!!)
            assertNotNull("${style.assetPath} failed to decode", bmp)
            assertTrue("${style.assetPath} should be high-res (${bmp!!.width}x${bmp.height})", bmp.width >= 500 && bmp.height >= 500)
        }
    }

    @Test
    fun collageRendererDrawsRealisticAndCustomColoredFlatPolaroid() {
        val renderer = CollageRenderer(context)
        val photo = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(80, 120, 160))
        }
        val customBorder = Color.rgb(200, 64, 80)

        val state = CollageState(
            aspect = CollageAspect.PORTRAIT_4_5,
            backgroundColorArgb = Color.rgb(16, 16, 20),
            items = listOf(
                CollageItem(
                    id = "real1",
                    bitmap = photo,
                    x = 0.30f,
                    y = 0.35f,
                    scale = 0.45f,
                    zIndex = 0,
                    frameStyle = FrameStyle.REAL_POLAROID_CLASSIC
                ),
                CollageItem(
                    id = "flat1",
                    bitmap = photo,
                    x = 0.70f,
                    y = 0.65f,
                    scale = 0.45f,
                    zIndex = 1,
                    frameStyle = FrameStyle.FLAT_POLAROID_MINI,
                    borderColorArgb = customBorder,
                    caption = "28.12.26",
                    captionFont = CaptionFontStyle.MONO
                )
            )
        )
        val rendered = renderer.renderCollage(state, targetWidth = 1080)
        assertEquals(1080, rendered.width)
        assertEquals(1350, rendered.height)

        // Confirm custom border color pixels actually appeared on the rendered collage
        var customBorderHits = 0
        for (y in 0 until rendered.height step 6) {
            for (x in 0 until rendered.width step 6) {
                val p = rendered.getPixel(x, y)
                if (abs(Color.red(p) - 200) < 6 && abs(Color.green(p) - 64) < 6 && abs(Color.blue(p) - 80) < 6) {
                    customBorderHits++
                }
            }
        }
        assertTrue("Expected custom border color pixels in collage (found $customBorderHits)", customBorderHits > 40)
    }

    @Test
    fun colorPaletteExtractorFindsDistinctColors() {
        val bmp = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.color = Color.rgb(210, 80, 60)
        c.drawRect(0f, 0f, 100f, 100f, p)
        p.color = Color.rgb(50, 140, 200)
        c.drawRect(100f, 0f, 200f, 100f, p)
        p.color = Color.rgb(90, 180, 110)
        c.drawRect(0f, 100f, 200f, 200f, p)

        val palette = ColorPaletteExtractor.extractPalette(listOf(bmp), maxColors = 4)
        assertTrue("Expected at least 3 distinct extracted colors (got ${palette.size})", palette.size >= 3)
    }

    @Test
    fun autoEnhanceAnalyzerMovesExposureInRightDirection() {
        val darkBmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(30, 30, 30)) }
        val brightBmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(235, 235, 235)) }
        val darkFix = AutoEnhanceAnalyzer.analyze(darkBmp)
        val brightFix = AutoEnhanceAnalyzer.analyze(brightBmp)
        assertTrue("Underexposed photo needs positive exposure fix (${darkFix.exposure})", darkFix.exposure > 0.1f)
        assertTrue("Overexposed photo needs negative exposure fix (${brightFix.exposure})", brightFix.exposure < -0.1f)
    }

    @Test
    fun recipeRepositoryPersistsSharesAndDeletesRecipes() {
        val repo = RecipeRepository(context)
        val created = Recipe(
            id = "inst_test_recipe",
            name = "Teste CI",
            tag = "Lab",
            editState = EditState(filterId = "iphone", exposure = 0.12f)
        )
        val savedList = repo.saveUserRecipe(created)
        assertTrue(savedList.any { it.id == "inst_test_recipe" })

        val shareCode = created.encodeToShareCode()
        assertTrue(shareCode.startsWith("PIX1:"))
        val imported = repo.importFromCode(shareCode)
        assertNotNull("Share code import must succeed", imported)
        assertEquals("Teste CI", imported!!.name)
        assertEquals("iphone", imported.editState.filterId)

        val afterDelete = repo.deleteRecipe("inst_test_recipe")
        assertTrue(afterDelete.none { it.id == "inst_test_recipe" })
    }
}
