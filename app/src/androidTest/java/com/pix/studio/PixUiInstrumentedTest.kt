package com.pix.studio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
    fun homeScreenAndSettingsMatchMinimalVscoSpec() {
        composeRule.onNodeWithText("PIX").assertIsDisplayed()
        composeRule.onNodeWithText("EDITAR FOTO").assertIsDisplayed()
        composeRule.onNodeWithText("POLAROIDS").assertIsDisplayed()
        composeRule.onNodeWithText("iPhone Natural").assertIsDisplayed()

        // Ensure removed labels are absent
        composeRule.onNodeWithText("STUDIO").assertDoesNotExist()
        composeRule.onNodeWithText("ASMR").assertDoesNotExist()

        // Navigate to Settings and toggle interface sound
        composeRule.onNodeWithContentDescription("Configurações").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("CONFIGURAÇÕES").assertIsDisplayed()
        composeRule.onNodeWithText("Sons da interface").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Vibração tátil").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        composeRule.onNodeWithText("EDITAR FOTO").assertIsDisplayed()
    }
}
