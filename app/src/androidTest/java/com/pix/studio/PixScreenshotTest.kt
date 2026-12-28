package com.pix.studio

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pix.studio.model.BokehMode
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
        Thread.sleep(700)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bmp = instrumentation.uiAutomation.takeScreenshot()
            ?: error("uiAutomation.takeScreenshot() returned null for $filename")
        val targetCtx = instrumentation.targetContext

        // Write to MediaStore Downloads so screenshots survive connectedDebugAndroidTest APK uninstall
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
            val buf = java.io.ByteArrayOutputStream()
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

        // 1) Home Studio (One UI 9 × VSCO Dark)
        composeRule.onNodeWithText("PIX").fetchSemanticsNode()
        saveScreenshot("01_home.png")

        // 2) Editor — iPhone filter + live thumbnails + intensity dial
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.loadBitmapForTesting(portrait)
        }
        composeRule.waitUntil(timeoutMillis = 25_000) {
            composeRule.activity.pixViewModel.uiState.value.filterThumbnails.size >= 8
        }
        composeRule.onNodeWithText("iPhone").performClick()
        Thread.sleep(900)
        saveScreenshot("02_editor_iphone_filter.png")

        // 3) Editor — Ajustes + tactile AnalogDialSlider + Auto button
        composeRule.onNodeWithText("Ajustes").performClick()
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.updateEditState(
                { it.copy(exposure = 0.16f, contrast = 0.12f, highlights = -0.18f, shadows = 0.14f) },
                commitHistory = true
            )
        }
        Thread.sleep(800)
        saveScreenshot("03_editor_adjust_dial.png")

        // 4) Editor — 8-Channel HSL
        composeRule.onNodeWithText("HSL").performClick()
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.updateEditState({ cur ->
                val list = cur.normalizedHsl().toMutableList()
                list[1] = HslChannel(hue = 0.06f, saturation = 0.18f, luminance = 0.08f)
                cur.copy(hsl = list)
            }, commitHistory = false)
        }
        Thread.sleep(700)
        saveScreenshot("04_editor_hsl.png")

        // 5) Editor — Óptica (Bokeh Natural with golden focus reticle)
        composeRule.onNodeWithText("Óptica").performClick()
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.updateEditState({
                it.copy(
                    bokehMode = BokehMode.RADIAL,
                    bokehStrength = 0.72f,
                    bokehFocusX = 0.50f,
                    bokehFocusY = 0.42f,
                    bokehFocusRadius = 0.24f
                )
            }, commitHistory = true)
        }
        Thread.sleep(1000)
        saveScreenshot("05_editor_optics_bokeh.png")

        // 6) Collage — Realistic Nano Banana Polaroid 600 + Dusty Rose Flat 2D Polaroid
        composeRule.runOnIdle {
            composeRule.activity.pixViewModel.loadCollageForTesting(listOf(portrait, coffee))
        }
        Thread.sleep(1000)
        saveScreenshot("06_collage_polaroids.png")

        // 7) Collage — Editable border colors + extracted photo palette
        composeRule.onNodeWithText("Cores").performClick()
        Thread.sleep(700)
        saveScreenshot("07_collage_colors.png")
    }
}
