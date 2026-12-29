package com.pix.studio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pix.studio.collage.CollageRenderer
import com.pix.studio.collage.ColorPaletteExtractor
import com.pix.studio.engine.AutoEnhanceAnalyzer
import com.pix.studio.engine.DateStampRenderer
import com.pix.studio.model.CaptionFontStyle
import com.pix.studio.model.CollageAspect
import com.pix.studio.model.CollageItem
import com.pix.studio.model.CollageState
import com.pix.studio.model.DateStampConfig
import com.pix.studio.model.DateStampFont
import com.pix.studio.model.DateStampFormat
import com.pix.studio.model.DateStampPosition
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

    @Test
    fun recipeFoldersPersistAndDeleteFallsBackToGeral() {
        val repo = RecipeRepository(context)
        val folderName = "ViagemCI"
        val foldersAfterAdd = repo.addFolder(folderName)
        assertTrue("New folder should persist", foldersAfterAdd.contains(folderName))

        val r = Recipe(
            id = "inst_folder_recipe",
            name = "Lisboa Sol",
            folder = folderName,
            editState = EditState(filterId = "gold_200")
        )
        repo.saveUserRecipe(r)
        val loaded = repo.loadAll().firstOrNull { it.id == "inst_folder_recipe" }
        assertNotNull(loaded)
        assertEquals(folderName, loaded!!.folder)

        val (foldersAfterDel, recipesAfterDel) = repo.deleteFolder(folderName)
        assertTrue("Deleted folder should be removed", foldersAfterDel.none { it == folderName })
        val fallbackRecipe = recipesAfterDel.firstOrNull { it.id == "inst_folder_recipe" }
        assertNotNull(fallbackRecipe)
        assertEquals(Recipe.DEFAULT_FOLDER, fallbackRecipe!!.folder)
        repo.deleteRecipe("inst_folder_recipe")
    }

    @Test
    fun harmoniousPaletteAndReferenceCafeAssetWork() {
        val cafe = context.assets.open("reference/recipe_reference_cafe.jpg").use { stream ->
            BitmapFactory.decodeStream(stream)
        }
        assertNotNull("Bundled recipe_reference_cafe.jpg must decode cleanly", cafe)
        assertTrue("Reference cafe must have usable dimensions", cafe.width >= 300 && cafe.height >= 300)

        val palette = ColorPaletteExtractor.extractHarmoniousPalette(listOf(cafe), maxColors = 6)
        assertTrue("Expected at least 3 harmonious colors (got ${palette.size})", palette.size >= 3)
        cafe.recycle()
    }

    @Test
    fun dateStampRendererDrawsBrazilianQuartzDateStamp() {
        val base = Bitmap.createBitmap(480, 640, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(24, 24, 28))
        }
        val ts = DateStampRenderer.parseBrDate("28/12/2026")
        assertNotNull("Brazilian date dd/MM/yyyy should parse", ts)

        val cfg = DateStampConfig(
            enabled = true,
            dateMillis = ts!!,
            isExifDate = true,
            format = DateStampFormat.BR_SLASH,
            font = DateStampFont.QUARTZ_LED,
            colorArgb = Color.rgb(255, 107, 26),
            position = DateStampPosition.BOTTOM_RIGHT,
            showGlow = true
        )
        assertEquals("28/12/26", DateStampRenderer.formatDate(cfg))

        val stamped = DateStampRenderer.applyDateStamp(context, base, cfg)
        var orangeHits = 0
        for (y in (stamped.height * 0.80).toInt() until stamped.height) {
            for (x in (stamped.width * 0.45).toInt() until stamped.width) {
                val p = stamped.getPixel(x, y)
                if (Color.red(p) > 170 && Color.green(p) > 65 && Color.blue(p) < 110) {
                    orangeHits++
                }
            }
        }
        assertTrue("Expected visible warm amber quartz date stamp pixels in bottom-right (found $orangeHits)", orangeHits > 80)
        stamped.recycle()
        base.recycle()
    }

    @Test
    fun collagePhotoZoomPanAndCustomBackgroundColorRenderAccurately() {
        val renderer = CollageRenderer(context)
        // Left half pure red, right half pure blue
        val splitPhoto = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val c = Canvas(splitPhoto)
        val p = Paint()
        p.color = Color.rgb(220, 30, 30)
        c.drawRect(0f, 0f, 200f, 400f, p)
        p.color = Color.rgb(30, 60, 220)
        c.drawRect(200f, 0f, 400f, 400f, p)

        val customBg = Color.rgb(58, 28, 74)
        val stateLeft = CollageState(
            aspect = CollageAspect.SQUARE_1_1,
            backgroundColorArgb = customBg,
            items = listOf(
                CollageItem(
                    id = "framed",
                    bitmap = splitPhoto,
                    x = 0.5f,
                    y = 0.5f,
                    scale = 0.5f,
                    frameStyle = FrameStyle.BORDERLESS,
                    photoZoom = 2.2f,
                    photoOffsetX = 1.0f // show left (red) side
                )
            )
        )
        val stateRight = stateLeft.copy(
            items = listOf(stateLeft.items[0].copy(photoOffsetX = -1.0f)) // show right (blue) side
        )

        val bmpLeft = renderer.renderCollage(stateLeft, targetWidth = 400)
        val bmpRight = renderer.renderCollage(stateRight, targetWidth = 400)

        // Confirm custom background color painted in corner
        val bgPx = bmpLeft.getPixel(10, 10)
        assertTrue("Custom background color must render accurately", abs(Color.red(bgPx) - 58) < 4 && abs(Color.blue(bgPx) - 74) < 4)

        // Confirm zoom + pan inside frame shifts visible photo region
        val leftCenter = bmpLeft.getPixel(200, 200)
        val rightCenter = bmpRight.getPixel(200, 200)
        assertTrue("Left-panned photo center should be red", Color.red(leftCenter) > Color.blue(leftCenter) + 100)
        assertTrue("Right-panned photo center should be blue", Color.blue(rightCenter) > Color.red(rightCenter) + 100)
    }
}
