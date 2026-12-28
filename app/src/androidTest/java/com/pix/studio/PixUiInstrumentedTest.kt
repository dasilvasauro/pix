package com.pix.studio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PixUiInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScreenDisplaysCoreStudioControlsAndTogglesAsmr() {
        composeRule.onNodeWithText("PIX").assertIsDisplayed()
        composeRule.onNodeWithText("Editar Foto").assertIsDisplayed()
        composeRule.onNodeWithText("Polaroids").assertIsDisplayed()
        composeRule.onNodeWithText("iPhone Natural").assertIsDisplayed()

        composeRule.onNodeWithText("ASMR").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("MUDO").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("ASMR").assertIsDisplayed()
    }
}
