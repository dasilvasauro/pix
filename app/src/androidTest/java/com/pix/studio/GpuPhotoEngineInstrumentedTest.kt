package com.pix.studio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pix.studio.engine.GpuPhotoEngine
import com.pix.studio.model.BokehMode
import com.pix.studio.model.CropAspect
import com.pix.studio.model.EditState
import com.pix.studio.model.HslChannel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@RunWith(AndroidJUnit4::class)
class GpuPhotoEngineInstrumentedTest {

    private lateinit var engine: GpuPhotoEngine

    @Before
    fun setUp() {
        engine = GpuPhotoEngine()
    }

    @After
    fun tearDown() {
        engine.release()
    }

    private fun buildColorChart(): Bitmap {
        val bmp = Bitmap.createBitmap(240, 160, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        // Quadrant 1 (top-left): Samsung-like vibrant electric blue
        p.color = Color.rgb(0, 100, 255)
        c.drawRect(0f, 0f, 120f, 80f, p)
        // Quadrant 2 (top-right): Vibrant neon green
        p.color = Color.rgb(20, 230, 50)
        c.drawRect(120f, 0f, 240f, 80f, p)
        // Quadrant 3 (bottom-left): Warm peach skin tone
        p.color = Color.rgb(225, 165, 128)
        c.drawRect(0f, 80f, 120f, 160f, p)
        // Quadrant 4 (bottom-right): Pure vivid red
        p.color = Color.rgb(235, 35, 35)
        c.drawRect(120f, 80f, 240f, 160f, p)
        return bmp
    }

    private fun saturationOf(color: Int): Float {
        val r = Color.red(color) / 255f
        val g = Color.green(color) / 255f
        val b = Color.blue(color) / 255f
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        return if (mx <= 0.0001f) 0f else (mx - mn) / mx
    }

    private fun lumaOf(color: Int): Double =
        0.2126 * Color.red(color) + 0.7152 * Color.green(color) + 0.0722 * Color.blue(color)

    private fun meanLuma(bmp: Bitmap): Double {
        var sum = 0.0
        var count = 0
        for (y in 0 until bmp.height step 4) {
            for (x in 0 until bmp.width step 4) {
                sum += lumaOf(bmp.getPixel(x, y))
                count++
            }
        }
        return sum / count
    }

    @Test
    fun gpuShadersCompileAndExecuteWithoutFallback() = runBlocking {
        val src = buildColorChart()
        val out = engine.render(src, EditState.DEFAULT, maxDimension = 240)
        assertNull("GLSL shader/program error: ${engine.lastShaderError}", engine.lastShaderError)
        assertTrue("Expected real OpenGL ES 3.0 GPU rendering (no CPU fallback)", engine.isUsingGpu)
        assertEquals(240, out.width)
        assertEquals(160, out.height)
    }

    @Test
    fun iphoneFilterTamesBlueAndGreenWhileKeepingWarmSkin() = runBlocking {
        val src = buildColorChart()
        val baseline = engine.render(src, EditState.DEFAULT, maxDimension = 240)
        val iphone = engine.render(src, EditState(filterId = "iphone", filterStrength = 1.0f), maxDimension = 240)
        assertTrue(engine.isUsingGpu)

        val baseBlueSat = saturationOf(baseline.getPixel(60, 40))
        val iphBlueSat = saturationOf(iphone.getPixel(60, 40))
        assertTrue("iPhone filter should tame electric blue ($iphBlueSat vs $baseBlueSat)", iphBlueSat < baseBlueSat)

        val baseGreenSat = saturationOf(baseline.getPixel(180, 40))
        val iphGreenSat = saturationOf(iphone.getPixel(180, 40))
        assertTrue("iPhone filter should tame neon green ($iphGreenSat vs $baseGreenSat)", iphGreenSat < baseGreenSat)

        val skinPx = iphone.getPixel(60, 120)
        assertTrue("iPhone skin tone must remain warm (R > G > B)", Color.red(skinPx) > Color.green(skinPx) && Color.green(skinPx) > Color.blue(skinPx))
    }

    @Test
    fun leicaFilterOutputsTrueMonochrome() = runBlocking {
        val src = buildColorChart()
        val out = engine.render(src, EditState(filterId = "leica_m", filterStrength = 1.0f), maxDimension = 240)
        assertTrue(engine.isUsingGpu)
        val points = listOf(60 to 40, 180 to 40, 60 to 120, 180 to 120)
        for ((x, y) in points) {
            val px = out.getPixel(x, y)
            assertTrue("Expected grayscale at ($x,$y)", abs(Color.red(px) - Color.green(px)) <= 2 && abs(Color.green(px) - Color.blue(px)) <= 2)
        }
    }

    @Test
    fun exposureAdjustmentsBrightenAndDarkenDeterministically() = runBlocking {
        val src = buildColorChart()
        val base = meanLuma(engine.render(src, EditState.DEFAULT, maxDimension = 240))
        val bright = meanLuma(engine.render(src, EditState(exposure = 0.6f), maxDimension = 240))
        val dark = meanLuma(engine.render(src, EditState(exposure = -0.6f), maxDimension = 240))
        assertTrue("Positive exposure must brighten ($bright > $base)", bright > base + 20.0)
        assertTrue("Negative exposure must darken ($dark < $base)", dark < base - 20.0)
    }

    @Test
    fun hslRedDesaturationAffectsRedOnly() = runBlocking {
        val src = buildColorChart()
        val hsl = List(8) { i -> if (i == 0) HslChannel(saturation = -1.0f) else HslChannel() }
        val base = engine.render(src, EditState.DEFAULT, maxDimension = 240)
        val edited = engine.render(src, EditState(hsl = hsl), maxDimension = 240)
        val baseRedSat = saturationOf(base.getPixel(180, 120))
        val newRedSat = saturationOf(edited.getPixel(180, 120))
        val baseBlueSat = saturationOf(base.getPixel(60, 40))
        val newBlueSat = saturationOf(edited.getPixel(60, 40))
        assertTrue("Red band saturation must drop sharply ($newRedSat vs $baseRedSat)", newRedSat < baseRedSat * 0.4f)
        assertTrue("Blue patch must remain unaffected ($newBlueSat vs $baseBlueSat)", abs(newBlueSat - baseBlueSat) < 0.08f)
    }

    @Test
    fun circularFisheyeMasksCornersWhileKeepingCenterVisible() = runBlocking {
        val src = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(200, 180, 150)) }
        val out = engine.render(src, EditState(fisheyeStrength = 0.7f, fisheyeCircular = true), maxDimension = 240)
        assertTrue(engine.isUsingGpu)
        val cornerLum = lumaOf(out.getPixel(4, 4))
        val centerLum = lumaOf(out.getPixel(120, 120))
        assertTrue("Circular fisheye corner should be black (was $cornerLum)", cornerLum < 5.0)
        assertTrue("Circular fisheye center should be bright (was $centerLum)", centerLum > 120.0)
    }

    @Test
    fun offCenterFisheyeShiftsDomeToTargetQuadrant() = runBlocking {
        val src = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(215, 200, 180)) }
        val out = engine.render(
            src,
            EditState(
                fisheyeStrength = 0.75f,
                fisheyeCircular = true,
                fisheyeCenterX = 0.25f,
                fisheyeCenterY = 0.25f
            ),
            maxDimension = 240
        )
        assertTrue(engine.isUsingGpu)
        val topLeftLum = lumaOf(out.getPixel(60, 60))
        val bottomRightLum = lumaOf(out.getPixel(210, 210))
        assertTrue(
            "Off-center fisheye must keep top-left dome bright ($topLeftLum) and bottom-right masked ($bottomRightLum)",
            topLeftLum > 140.0 && bottomRightLum < 10.0
        )
    }

    @Test
    fun radialBokehBlursOuterCornerMoreThanFocalCenter() = runBlocking {
        val size = 256
        val checker = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val cell = ((x / 8) + (y / 8)) % 2
                checker.setPixel(x, y, if (cell == 0) Color.WHITE else Color.BLACK)
            }
        }
        val out = engine.render(
            checker,
            EditState(
                bokehMode = BokehMode.RADIAL,
                bokehStrength = 0.9f,
                bokehFocusX = 0.5f,
                bokehFocusY = 0.5f,
                bokehFocusRadius = 0.16f
            ),
            maxDimension = 256
        )
        assertTrue(engine.isUsingGpu)

        fun regionContrast(startX: Int, startY: Int, w: Int): Double {
            var sumDiff = 0.0
            var cnt = 0
            for (y in startY until startY + w - 1) {
                for (x in startX until startX + w - 1) {
                    val l0 = lumaOf(out.getPixel(x, y))
                    val l1 = lumaOf(out.getPixel(x + 1, y))
                    sumDiff += abs(l1 - l0)
                    cnt++
                }
            }
            return sumDiff / cnt
        }

        val centerSharpness = regionContrast(108, 108, 40)
        val cornerSharpness = regionContrast(8, 8, 40)
        assertTrue(
            "Focal center ($centerSharpness) must stay much sharper than blurred corner ($cornerSharpness)",
            centerSharpness > cornerSharpness * 2.0
        )
    }

    @Test
    fun cropAndRotateProduceExpectedDimensions() = runBlocking {
        val src = buildColorChart() // 240 x 160 (landscape)
        val square = engine.render(src, EditState(aspectRatio = CropAspect.SQUARE), maxDimension = 240)
        assertEquals("Square crop width == height", square.width, square.height)

        val rotated = engine.render(src, EditState(rotationQuarterTurns = 1), maxDimension = 240)
        assertTrue("90° rotation must turn landscape into portrait (${rotated.width}x${rotated.height})", rotated.height > rotated.width)
    }

    @Test
    fun opticalCameraFiltersRenderHalationAndVignetteOnGpu() = runBlocking {
        val src = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(200, 195, 190))
        }
        val lomo = engine.render(src, EditState(filterId = "vin_lomo_lc", filterStrength = 1.0f), maxDimension = 240)
        assertNull("GLSL shader error: ${engine.lastShaderError}", engine.lastShaderError)
        assertTrue(engine.isUsingGpu)
        val centerL = lumaOf(lomo.getPixel(120, 120))
        val cornerL = lumaOf(lomo.getPixel(6, 6))
        assertTrue("Lomo LC-A must darken corners with optical vignette ($cornerL < $centerL)", cornerL < centerL * 0.85)

        val cinestill = engine.render(src, EditState(filterId = "cinestill_800t", filterStrength = 1.0f), maxDimension = 240)
        assertNull("GLSL shader error: ${engine.lastShaderError}", engine.lastShaderError)
        assertTrue(engine.isUsingGpu)
        assertEquals(240, cinestill.width)
    }
}
