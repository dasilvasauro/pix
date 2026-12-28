package com.pix.studio

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pix.studio.model.AccentOption
import com.pix.studio.model.FilterCategory
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class PixScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun loadTestAsset(name: String): Bitmap {
        val testCtx = InstrumentationRegistry.getInstrumentation().context
        return testCtx.assets.open(name).use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    }

    private fun saveScreenshot(filename: String) {
        Log.i("PIX_SHOT", "SAVING $filename")
        composeRule.waitForIdle()
        Log.i("PIX_SHOT", "AFTER waitForIdle $filename")
        Thread.sleep(750)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        Log.i("PIX_SHOT", "CALLING takeScreenshot $filename")
        val bmp = instrumentation.uiAutomation.takeScreenshot()
            ?: error("uiAutomation.takeScreenshot() returned null for $filename")
        val targetCtx = instrumentation.targetContext

        val resolver = targetCtx.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/pix_shots")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Failed to create MediaStore entry for $filename")
        var byteCount = 0L
        resolver.openOutputStream(uri)?.use { out ->
            val buf = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 95, buf)
            val bytes = buf.toByteArray()
            out.write(bytes)
            byteCount = bytes.size.toLong()
        } ?: error("Failed to open OutputStream for $filename")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        bmp.recycle()
        Log.i("PIX_SHOT", "SAVED $filename ($byteCount bytes)")
        assertTrue("Screenshot $filename must be non-empty ($byteCount bytes)", byteCount > 10_000L)
    }

    @Test
    fun captureAllAppScreens() {
        Log.i("PIX_SHOT", "START captureAllAppScreens")
        val portrait = loadTestAsset("sample_portrait.jpg")
        val coffee = loadTestAsset("sample_coffee.jpg")

        // Use strong Navy default explicitly so screenshots show crisp accent contrast
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.setAccentOption(AccentOption.NAVY)
        }

        // Wait for launch flash animation + cafe reference recipe thumbnails
        Log.i("PIX_SHOT", "STEP 1 waiting launch flash + cafe recipe thumbs")
        composeRule.waitUntil(timeoutMillis = 15_000) {
            val st = composeRule.activity.pixViewModel.uiState.value
            st.hasPlayedLaunchFlash && st.recipeThumbnails.isNotEmpty()
        }
        Log.i("PIX_SHOT", "READY step1 thumbs=${composeRule.activity.pixViewModel.uiState.value.recipeThumbnails.size}")
        Thread.sleep(600)
        // 1) Home screen after flash settled + COLEÇÃO card + cafe-rendered RECEITAS RÁPIDAS
        saveScreenshot("01_home_recipes_cafe.png")

        // 2) Collection screen with photos, format filter tabs & 2 batch-selected items
        Log.i("PIX_SHOT", "STEP 2 collection batch")
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.loadCollectionForTesting(
                listOf(portrait, coffee, portrait, coffee),
                preselectCount = 2
            )
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.activity.pixViewModel.uiState.value.destination == PixDestination.COLLECTION &&
                composeRule.activity.pixViewModel.uiState.value.selectedBatchIds.size == 2
        }
        saveScreenshot("02_collection_batch.png")

        // 3) Editor — 6 Filter categories + Share button + Câmeras thumbnails (29)
        Log.i("PIX_SHOT", "STEP 3 editor filter categories")
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.loadBitmapForTesting(portrait)
        }
        composeRule.waitUntil(timeoutMillis = 45_000) {
            val st = composeRule.activity.pixViewModel.uiState.value
            st.destination == PixDestination.EDITOR &&
                st.filterThumbnails.size >= 29 &&
                !st.isRenderingThumbnails
        }
        Log.i("PIX_SHOT", "READY step3 thumbs=${composeRule.activity.pixViewModel.uiState.value.filterThumbnails.size}")
        composeRule.onNodeWithText("iPhone").performClick()
        Thread.sleep(800)
        saveScreenshot("03_editor_filter_categories.png")

        // 4) Editor — Sépia category + Sépia Clássico applied
        Log.i("PIX_SHOT", "STEP 4 editor sepia filter")
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.ensureCategoryThumbnails(FilterCategory.SEPIA)
        }
        composeRule.waitUntil(timeoutMillis = 45_000) {
            val st = composeRule.activity.pixViewModel.uiState.value
            st.filterThumbnails.containsKey("sepia_classico") && !st.isRenderingThumbnails
        }
        Log.i("PIX_SHOT", "READY step4 thumbs=${composeRule.activity.pixViewModel.uiState.value.filterThumbnails.size}")
        composeRule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("SÉPIA"))
        composeRule.onNodeWithText("SÉPIA").performClick()
        composeRule.onNodeWithText("Sépia Clássico").performClick()
        Thread.sleep(800)
        saveScreenshot("04_editor_sepia_filter.png")

        // 5) Editor — Óptica -> Fisheye with 3D trackball + off-center crosshair on canvas
        Log.i("PIX_SHOT", "STEP 5 editor fisheye 3D trackball")
        composeRule.onNodeWithText("ÓPTICA").performClick()
        composeRule.onNodeWithText("FISHEYE").performClick()
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.updateEditState(
                {
                    it.copy(
                        filterId = "none",
                        fisheyeStrength = 0.72f,
                        fisheyeCircular = false,
                        fisheyeCenterX = 0.34f,
                        fisheyeCenterY = 0.38f
                    )
                },
                commitHistory = true
            )
        }
        Thread.sleep(800)
        saveScreenshot("05_editor_fisheye_3d_trackball.png")

        // 6) Editor — Receitas tab with folder strip + live rendered thumbnails
        Log.i("PIX_SHOT", "STEP 6 editor recipes folders")
        composeRule.onNodeWithText("RECEITAS").performClick()
        composeRule.waitUntil(timeoutMillis = 25_000) {
            val st = composeRule.activity.pixViewModel.uiState.value
            st.recipeThumbnails.size >= 4 && !st.isRenderingThumbnails
        }
        Log.i("PIX_SHOT", "READY step6 recipes=${composeRule.activity.pixViewModel.uiState.value.recipeThumbnails.size}")
        Thread.sleep(700)
        saveScreenshot("06_editor_recipes_folders.png")

        // 7) Collage — Cores -> Fundo with photo-derived suggestions + full RGB color picker + Share button
        Log.i("PIX_SHOT", "STEP 7 collage RGB bg picker")
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.loadCollageForTesting(listOf(portrait, coffee))
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.activity.pixViewModel.uiState.value.destination == PixDestination.COLLAGE &&
                composeRule.activity.pixViewModel.uiState.value.collageState.items.size == 2
        }
        composeRule.onNodeWithText("CORES").performClick()
        composeRule.onNodeWithText("FUNDO").performClick()
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.setCollageBackground(0xFF1F3B5C.toInt())
        }
        Thread.sleep(800)
        saveScreenshot("07_collage_rgb_bg_picker.png")

        // 8) Settings screen with accent color options
        Log.i("PIX_SHOT", "STEP 8 settings accents")
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.navigate(PixDestination.SETTINGS)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activity.pixViewModel.uiState.value.destination == PixDestination.SETTINGS
        }
        saveScreenshot("08_settings_accents.png")
        Log.i("PIX_SHOT", "DONE captureAllAppScreens")
    }
}
