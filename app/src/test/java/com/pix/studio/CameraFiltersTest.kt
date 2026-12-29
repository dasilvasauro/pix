package com.pix.studio

import com.pix.studio.model.CameraFilters
import com.pix.studio.model.FilterCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CameraFiltersTest {

    @Test
    fun allFiltersHaveUniqueIdsAndValidColorScienceParameters() {
        assertTrue("Expected at least 174 presets (got ${CameraFilters.ALL.size})", CameraFilters.ALL.size >= 174)
        val ids = CameraFilters.ALL.map { it.id }
        assertEquals("Filter IDs must be unique", ids.size, ids.toSet().size)

        assertEquals("Expected 6 filter categories", 6, FilterCategory.entries.size)
        for (cat in FilterCategory.entries) {
            val list = CameraFilters.byCategory(cat)
            assertTrue("Category ${cat.name} must have at least 29 presets (got ${list.size})", list.size >= 29)
        }

        // Sepia presets must produce warm R > G > B matrix luminance response
        val sepiaPresets = CameraFilters.byCategory(FilterCategory.SEPIA)
        assertTrue("Expected at least 29 sepia presets", sepiaPresets.size >= 29)
        for (sepia in sepiaPresets) {
            assertFalse("${sepia.id}: sepia must not set monochrome=true", sepia.monochrome)
            val m = sepia.colorMatrix3x3
            val rSum = m[0] + m[1] + m[2]
            val gSum = m[3] + m[4] + m[5]
            val bSum = m[6] + m[7] + m[8]
            assertTrue("${sepia.id}: expected warm sepia R > G > B ($rSum, $gSum, $bSum)", rSum > gSum && gSum > bSum)
        }

        // B&W presets must all be monochrome
        val bwPresets = CameraFilters.byCategory(FilterCategory.PB)
        assertTrue("Expected at least 29 B&W presets", bwPresets.size >= 29)
        for (bw in bwPresets) {
            assertTrue("${bw.id}: B&W preset must be monochrome", bw.monochrome)
            val sum = bw.monoWeights.sum()
            assertTrue("${bw.id}: mono weights should sum to 1.0 (was $sum)", abs(sum - 1f) < 0.001f)
        }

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

    @Test
    fun researchedCameraFiltersUseOpticalEffectsAndRealisticGrain() {
        val cinestill = CameraFilters.findById("cinestill_800t")
        assertTrue("CineStill 800T must have strong red-orange halation", cinestill.halation > 0.5f)
        assertTrue("CineStill 800T must have gritty night grain", cinestill.grain >= 0.30f)

        val lomo = CameraFilters.findById("vin_lomo_lc")
        assertTrue("Lomo LC-A must have strong vignette", lomo.vignette < -0.35f)
        assertTrue("Lomo LC-A must have chromatic aberration", lomo.chromaticAberration > 0.25f)

        val ricoh = CameraFilters.findById("ricoh_gr")
        assertTrue("Ricoh GR Positive Film must have strong street vignette", ricoh.vignette < -0.25f)

        val technicolor = CameraFilters.findById("cin_technicolor")
        assertTrue("Technicolor 3-strip must use chromatic aberration", technicolor.chromaticAberration > 0.15f)
        assertTrue("Technicolor must have high saturation boost", technicolor.saturation > 0.25f)

        // Digital / fine-grain film stocks stay clean; high-ISO stocks show pronounced silver grain
        assertTrue("Hasselblad HNCS should be near-grainless", CameraFilters.findById("hasselblad").grain < 0.04f)
        assertTrue("Ektar 100 should have ultra-fine grain", CameraFilters.findById("cam_ektar_100").grain < 0.04f)
        assertTrue("Acros 100 should have ultra-fine grain", CameraFilters.findById("pb_acros_100").grain < 0.04f)
        assertTrue("Tri-X 400 should have classic gritty grain", CameraFilters.findById("trix_400").grain >= 0.30f)
        assertTrue("Delta 3200 should have heavy night grain", CameraFilters.findById("pb_delta_3200").grain >= 0.40f)
    }
}
