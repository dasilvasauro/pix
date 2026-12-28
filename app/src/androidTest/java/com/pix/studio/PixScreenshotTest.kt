package com.pix.studio

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pix.studio.model.AccentOption
import com.pix.studio.model.HslChannel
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
        composeRule.waitForIdle()
        Thread.sleep(750)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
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
        assertTrue("Screenshot $filename must be non-empty ($byteCount bytes)", byteCount > 10_000L)
    }

    @Test
    fun captureAllAppScreens() {
        val portrait = loadTestAsset("sample_portrait.jpg")
        val coffee = loadTestAsset("sample_coffee.jpg")

        // Use strong Navy default explicitly so screenshots demonstrate the vivid navy fallback
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.setAccentOption(AccentOption.NAVY)
        }

        // 1) Scrollable Home (Navy accent + Michroma)
        composeRule.onNodeWithText("PIX").fetchSemanticsNode()
        saveScreenshot("01_home.png")

        // 2) Settings with Accent Color picker + Sound + Haptics
        composeRule.onNodeWithContentDescription("Configurações").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activity.pixViewModel.uiState.value.destination == PixDestination.SETTINGS
        }
        saveScreenshot("02_settings.png")

        // 3) Editor — iPhone filter + accent SALVAR
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.loadBitmapForTesting(portrait)
        }
        composeRule.waitUntil(timeoutMillis = 25_000) {
            composeRule.activity.pixViewModel.uiState.value.filterThumbnails.size >= 8
        }
        composeRule.onNodeWithText("iPhone").performClick()
        Thread.sleep(900)
        saveScreenshot("03_editor_iphone_filter.png")

        // 4) Editor — Clean 2-level text-only Adjustments hierarchy
        composeRule.onNodeWithText("AJUSTES").performClick()
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.updateEditState(
                { it.copy(exposure = 0.16f, contrast = 0.12f, highlights = -0.18f, shadows = 0.14f) },
                commitHistory = true
            )
        }
        Thread.sleep(800)
        saveScreenshot("04_editor_adjust_hierarchy.png")

        // 5) Editor — HSL with clean text-only tabs
        composeRule.onNodeWithText("HSL").performClick()
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.updateEditState({ cur ->
                val list = cur.normalizedHsl().toMutableList()
                list[1] = HslChannel(hue = 0.06f, saturation = 0.18f, luminance = 0.08f)
                cur.copy(hsl = list)
            }, commitHistory = false)
        }
        Thread.sleep(700)
        saveScreenshot("05_editor_hsl.png")

        // 6) Collage — Rotation Assistant precision dial + alignment guides + degree badge
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.loadCollageForTesting(listOf(portrait, coffee))
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.activity.pixViewModel.uiState.value.destination == PixDestination.COLLAGE &&
                composeRule.activity.pixViewModel.uiState.value.collageState.items.size == 2
        }
        composeRule.onNodeWithText("AJUSTAR").performClick()
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.setSelectedRotation(0f)
        }
        Thread.sleep(800)
        saveScreenshot("06_collage_adjust_rotation.png")

        // 7) Collage — Cores -> FUNDO full HSV color picker on a custom background color
        composeRule.onNodeWithText("CORES").performClick()
        composeRule.onNodeWithText("FUNDO").performClick()
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.setCollageBackground(0xFF1F2B3D.toInt())
        }
        Thread.sleep(700)
        saveScreenshot("07_collage_bg_color_picker.png")

        // 8) Collage — Layout tab with Instagram sizes
        composeRule.onNodeWithText("LAYOUT").performClick()
        Thread.sleep(700)
        saveScreenshot("08_collage_instagram_layout.png")
    }
}
