package com.pix.studio

import com.pix.studio.engine.PhotoShaders
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShaderContractTest {

    @Test
    fun allShadersTargetGlslEs300WithoutLegacyCalls() {
        val shaders = listOf(
            "FULLSCREEN_VERT" to PhotoShaders.FULLSCREEN_VERT,
            "PASS1_GEOMETRY_DENOISE_FRAG" to PhotoShaders.PASS1_GEOMETRY_DENOISE_FRAG,
            "PASS2_BOKEH_FRAG" to PhotoShaders.PASS2_BOKEH_FRAG,
            "PASS3_COLOR_DETAIL_FRAG" to PhotoShaders.PASS3_COLOR_DETAIL_FRAG
        )
        for ((name, src) in shaders) {
            assertTrue("$name must start with #version 300 es", src.startsWith("#version 300 es"))
            assertTrue("$name must declare precision highp float", src.contains("precision highp float;"))
            assertFalse("$name must not use legacy texture2D()", src.contains("texture2D("))
        }
    }

    @Test
    fun coreUniformsExistAcrossPasses() {
        assertTrue(PhotoShaders.PASS1_GEOMETRY_DENOISE_FRAG.contains("uniform float uFisheyeStrength;"))
        assertTrue(PhotoShaders.PASS1_GEOMETRY_DENOISE_FRAG.contains("uniform float uFisheyeCircular;"))
        assertTrue(PhotoShaders.PASS1_GEOMETRY_DENOISE_FRAG.contains("uniform vec2 uFisheyeCenter;"))
        assertTrue(PhotoShaders.PASS1_GEOMETRY_DENOISE_FRAG.contains("uniform float uDenoise;"))

        assertTrue(PhotoShaders.PASS2_BOKEH_FRAG.contains("uniform float uBokehMode;"))
        assertTrue(PhotoShaders.PASS2_BOKEH_FRAG.contains("uniform float uBokehStrength;"))
        assertFalse("Removed AI mask uniform must be absent", PhotoShaders.PASS2_BOKEH_FRAG.contains("uMaskTex"))

        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform mat3 uFilterMatrix;"))
        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform float uFilterShadows;"))
        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform float uFilterWhites;"))
        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform float uFilterVignette;"))
        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform float uFilterChromatic;"))
        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform float uFilterHalation;"))
        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform vec3 uFilterHsl[8];"))
        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform vec3 uHsl[8];"))
        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform float uGrain;"))
        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform float uSharpness;"))
        assertTrue(PhotoShaders.PASS3_COLOR_DETAIL_FRAG.contains("uniform float uClarity;"))
    }
}
