package com.pix.studio

import com.pix.studio.model.AdjustTool
import com.pix.studio.model.BokehMode
import com.pix.studio.model.CropAspect
import com.pix.studio.model.EditDelta
import com.pix.studio.model.EditHistoryEngine
import com.pix.studio.model.EditHistoryEntry
import com.pix.studio.model.EditState
import com.pix.studio.model.HslChannel
import com.pix.studio.model.Recipe
import com.pix.studio.model.RecipeRepository
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditStateAndRecipeTest {

    @Test
    fun defaultEditStateReportsIsDefaultTrue() {
        assertTrue(EditState.DEFAULT.isDefault())
        assertFalse(EditState(filterId = "iphone").isDefault())
        assertFalse(EditState(exposure = 0.1f).isDefault())
        assertFalse(EditState(fisheyeStrength = 0.4f).isDefault())
    }

    @Test
    fun allAdjustToolsRoundTripAndClampBounds() {
        for (tool in AdjustTool.entries) {
            val atMax = tool.set(EditState.DEFAULT, tool.max + 5f)
            assertEquals("${tool.id} max clamp", tool.max, tool.get(atMax), 0.0001f)

            val atMin = tool.set(EditState.DEFAULT, tool.min - 5f)
            assertEquals("${tool.id} min clamp", tool.min, tool.get(atMin), 0.0001f)

            val reset = tool.set(atMax, tool.defaultValue)
            assertEquals("${tool.id} reset", tool.defaultValue, tool.get(reset), 0.0001f)
        }
    }

    @Test
    fun withoutGeometryAndApplyRecipePreserveTargetCropAndRotation() {
        val customHsl = List(8) { idx -> if (idx == 1) HslChannel(hue = 0.2f, saturation = 0.3f, luminance = 0.1f) else HslChannel() }
        val sourceRecipeState = EditState(
            filterId = "portra_400",
            exposure = 0.18f,
            grain = 0.12f,
            bokehMode = BokehMode.RADIAL,
            bokehStrength = 0.4f,
            straightenDegrees = 12f,
            rotationQuarterTurns = 2,
            flipHorizontal = true,
            aspectRatio = CropAspect.SQUARE,
            hsl = customHsl
        ).withoutGeometry()

        assertEquals(0f, sourceRecipeState.straightenDegrees, 0.0001f)
        assertEquals(0, sourceRecipeState.rotationQuarterTurns)
        assertFalse(sourceRecipeState.flipHorizontal)
        assertEquals(CropAspect.ORIGINAL, sourceRecipeState.aspectRatio)
        assertEquals("portra_400", sourceRecipeState.filterId)

        val currentPhoto = EditState(
            straightenDegrees = -4.5f,
            rotationQuarterTurns = 1,
            flipHorizontal = true,
            aspectRatio = CropAspect.PORTRAIT_4_5
        )
        val merged = currentPhoto.applyRecipe(sourceRecipeState)
        assertEquals("portra_400", merged.filterId)
        assertEquals(0.18f, merged.exposure, 0.0001f)
        assertEquals(0.3f, merged.hsl[1].saturation, 0.0001f)
        assertEquals(-4.5f, merged.straightenDegrees, 0.0001f)
        assertEquals(1, merged.rotationQuarterTurns)
        assertTrue(merged.flipHorizontal)
        assertEquals(CropAspect.PORTRAIT_4_5, merged.aspectRatio)
    }

    @Test
    fun recipeJsonSerializationRoundTripsCompletely() {
        val original = Recipe(
            id = "test_recipe",
            name = "Verão Analógico",
            tag = "Praia",
            editState = EditState(
                filterId = "iphone_amber",
                filterStrength = 0.78f,
                exposure = 0.1f,
                fisheyeStrength = 0.25f,
                hsl = List(8) { idx -> HslChannel(hue = idx * 0.05f, saturation = -0.1f, luminance = 0.05f) }
            )
        )
        val encoded = RecipeRepository.json.encodeToString(original)
        val decoded = RecipeRepository.json.decodeFromString<Recipe>(encoded)
        assertEquals(original.id, decoded.id)
        assertEquals(original.name, decoded.name)
        assertEquals(original.editState.filterId, decoded.editState.filterId)
        assertEquals(original.editState.filterStrength, decoded.editState.filterStrength, 0.0001f)
        assertEquals(original.editState.fisheyeStrength, decoded.editState.fisheyeStrength, 0.0001f)
        assertEquals(8, decoded.editState.hsl.size)
        assertEquals(0.15f, decoded.editState.hsl[3].hue, 0.0001f)
    }

    @Test
    fun builtInRecipesAreValidAndNonEmpty() {
        val builtIns = RecipeRepository.builtInRecipes()
        assertTrue("Expected at least 4 built-in recipes", builtIns.size >= 4)
        assertTrue(builtIns.all { it.isBuiltIn && it.name.isNotBlank() })
    }

    @Test
    fun editHistoryToggleRecomputesStateIndependently() {
        val e1 = EditHistoryEntry(
            id = "h1",
            label = "Filtro iPhone",
            category = "Filtro",
            delta = EditDelta.Filter("iphone", 0.90f),
            enabled = true
        )
        val e2 = EditHistoryEntry(
            id = "h2",
            label = "Exposição +30",
            category = "Luz",
            delta = EditDelta.Adjust(AdjustTool.EXPOSURE.name, 0.30f),
            enabled = true
        )
        val e3 = EditHistoryEntry(
            id = "h3",
            label = "Grão +20",
            category = "Detalhe",
            delta = EditDelta.Adjust(AdjustTool.GRAIN.name, 0.20f),
            enabled = true
        )

        val allOn = EditHistoryEngine.recomputeEditState(listOf(e1, e2, e3))
        assertEquals("iphone", allOn.filterId)
        assertEquals(0.30f, allOn.exposure, 0.0001f)
        assertEquals(0.20f, allOn.grain, 0.0001f)

        // Toggle off ONLY step 2 — steps 1 & 3 must stay applied!
        val middleOff = EditHistoryEngine.recomputeEditState(listOf(e1, e2.copy(enabled = false), e3))
        assertEquals("iphone", middleOff.filterId)
        assertEquals(0f, middleOff.exposure, 0.0001f)
        assertEquals(0.20f, middleOff.grain, 0.0001f)
    }
}
