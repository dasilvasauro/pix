package com.pix.studio

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PixUiInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScrollsAndSettingsAccentOptionsWork() {
        composeRule.onNodeWithText("PIX").assertIsDisplayed()
        composeRule.onNodeWithText("EDITAR FOTO").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("POLAROIDS").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("iPhone Natural").performScrollTo().assertIsDisplayed()

        // Removed labels stay absent
        composeRule.onNodeWithText("STUDIO").assertDoesNotExist()
        composeRule.onNodeWithText("ASMR").assertDoesNotExist()

        // Settings screen: accent options + sound toggle
        composeRule.onNodeWithContentDescription("Configurações").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithText("CONFIGURAÇÕES").assertIsDisplayed()
        composeRule.onNodeWithText("Azul Marinho").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Laranja").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Sistema").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Sons da interface").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Vibração tátil").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Voltar").performScrollTo().performClick()
        composeRule.onNodeWithText("PIX").assertIsDisplayed()
    }
}
