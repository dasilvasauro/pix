package com.pix.studio

import androidx.compose.ui.graphics.luminance
import com.pix.studio.model.AccentOption
import com.pix.studio.model.AdjustCategory
import com.pix.studio.model.AdjustTool
import com.pix.studio.model.CollageAspect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdjustHierarchyAndAccentTest {

    @Test
    fun everyAdjustToolBelongsToExactlyOneCategory() {
        val grouped = AdjustCategory.entries.flatMap { it.tools() }
        assertEquals(
            "All AdjustTool entries must be covered by categories",
            AdjustTool.entries.size,
            grouped.size
        )
        assertEquals(
            "No duplicate AdjustTool entries across categories",
            grouped.size,
            grouped.toSet().size
        )
        for (cat in AdjustCategory.entries) {
            assertTrue("${cat.name} must contain at least 3 tools", cat.tools().size >= 3)
        }
    }

    @Test
    fun accentOptionsIncludeRequestedColorsWithReadableContrast() {
        val labels = AccentOption.entries.map { it.label }.toSet()
        assertTrue(labels.contains("Sistema"))
        assertTrue(labels.contains("Azul Marinho"))
        assertTrue(labels.contains("Branco"))
        assertTrue(labels.contains("Laranja"))
        assertTrue(labels.contains("Vermelho"))
        assertTrue(labels.contains("Amarelo"))

        // Fallback Navy blue must be distinctly strong blue
        val navy = AccentOption.NAVY.staticPalette().foreground
        assertTrue("Navy foreground blue channel must dominate", navy.blue > navy.red && navy.blue > navy.green)

        // Every accent foreground must be clearly legible on AMOLED #000000
        for (opt in AccentOption.entries) {
            val lum = opt.staticPalette().foreground.luminance()
            assertTrue("${opt.name} foreground luminance ($lum) too dark for AMOLED #000000", lum >= 0.18f)
        }
    }

    @Test
    fun collageAspectsIncludeInstagramFormats() {
        val descriptions = CollageAspect.entries.joinToString(" ") { it.description.lowercase() }
        assertTrue(descriptions.contains("instagram feed"))
        assertTrue(descriptions.contains("instagram grid"))
        assertTrue(descriptions.contains("stories"))
        assertTrue(descriptions.contains("instagram quadrado"))
    }
}
