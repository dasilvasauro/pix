package com.pix.studio

import com.pix.studio.model.CameraFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CameraFiltersTest {

    @Test
    fun allFiltersHaveUniqueIdsAndValidColorScienceParameters() {
        assertTrue("Expected at least 12 presets", CameraFilters.ALL.size >= 12)
        val ids = CameraFilters.ALL.map { it.id }
        assertEquals("Filter IDs must be unique", ids.size, ids.toSet().size)

        for (preset in CameraFilters.ALL) {
            assertEquals("${preset.id}: matrix must have 9 values", 9, preset.colorMatrix3x3.size)
            assertTrue("${preset.id}: matrix values must be finite", preset.colorMatrix3x3.all { it.isFinite() })
            assertEquals("${preset.id}: hslOffsets must have 8 bands", 8, preset.hslOffsets.size)
            preset.hslOffsets.forEachIndexed { idx, row ->
                assertEquals("${preset.id} band $idx must have 3 values", 3, row.size)
                assertTrue(row.all { it.isFinite() })
            }
            assertEquals("${preset.id}: shadowTintRgb must have 3 values", 3, preset.shadowTintRgb.size)
            assertEquals("${preset.id}: highlightTintRgb must have 3 values", 3, preset.highlightTintRgb.size)
            assertTrue("${preset.id}: strength must be 0..1", preset.defaultStrength in 0f..1f)
        }
    }

    @Test
    fun iphoneFilterMatchesPhotonicEngineColorScience() {
        val iphone = CameraFilters.ALL.firstOrNull { it.id == "iphone" }
        assertNotNull("iPhone filter must exist", iphone)
        iphone!!
        assertEquals("iPhone", iphone.name)
        assertFalse("iPhone filter must be color", iphone.monochrome)
        assertTrue("Warmth should be slightly positive", iphone.warmth > 0f)
        assertTrue("Contrast should be crisp and positive", iphone.contrast > 0f)
        assertTrue("Highlights should roll off gently", iphone.highlights < 0f)
        assertTrue("Blacks should deepen slightly", iphone.blacks < 0f)
        // Orange (index 1) skin undertone warmth & lift
        assertTrue("Orange skin saturation should be enriched", iphone.hslOffsets[1][1] > 0f)
        // Green (index 3) and Blue (index 5) tamed vs Samsung saturation
        assertTrue("Green saturation should be tamed", iphone.hslOffsets[3][1] < 0f)
        assertTrue("Blue saturation should be tamed", iphone.hslOffsets[5][1] < 0f)
    }

    @Test
    fun leicaMonochromeWeightsSumToOne() {
        val leica = CameraFilters.findById("leica_m")
        assertTrue("Leica M must be monochrome", leica.monochrome)
        val sum = leica.monoWeights.sum()
        assertTrue("Mono weights should sum to 1.0 (was $sum)", abs(sum - 1f) < 0.001f)
        assertTrue("Leica red weight should be elevated for skin tones", leica.monoWeights[0] > 0.35f)
    }

    @Test
    fun findByIdFallsBackToNoneForUnknownFilter() {
        assertEquals("none", CameraFilters.findById("non_existent_filter").id)
    }
}
