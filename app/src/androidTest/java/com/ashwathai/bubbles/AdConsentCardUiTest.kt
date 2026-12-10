package com.ashwathai.bubbles

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ashwathai.bubbles.ui.consent.AdConsentCard
import com.ashwathai.bubbles.ui.theme.BubblesTheme
import com.ashwathai.bubbles.ui.theme.soap.SoapColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** V1.4_SPEC §1: a fair choice. Both answers are there, the same size, and each one is reported. */
@RunWith(AndroidJUnit4::class)
class AdConsentCardUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var answer: Boolean? = null

    private fun show() = composeRule.setContent {
        BubblesTheme { AdConsentCard(SoapColors.Lamp, onAllow = { answer = true }, onDeny = { answer = false }) }
    }

    @Test
    fun explainsTheChoiceAndShowsBothAnswers() {
        show()
        composeRule.onNodeWithText("Ads help keep Hushpop free").assertIsDisplayed()
        composeRule.onNodeWithText("change this any time in Settings", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Allow").assertIsDisplayed()
        composeRule.onNodeWithText("Don't allow").assertIsDisplayed()
    }

    @Test
    fun bothButtonsAreTheSameSize() {
        show()
        val allow = composeRule.onNodeWithTag("consent_allow").getBoundsInRoot()
        val deny = composeRule.onNodeWithTag("consent_deny").getBoundsInRoot()
        assertEquals((allow.right - allow.left).value, (deny.right - deny.left).value, 0.5f)
        assertEquals((allow.bottom - allow.top).value, (deny.bottom - deny.top).value, 0.5f)
    }

    @Test
    fun allowReportsYes() {
        show()
        composeRule.onNodeWithTag("consent_allow").performClick()
        assertEquals(true, answer)
    }

    @Test
    fun denyReportsNo() {
        show()
        composeRule.onNodeWithTag("consent_deny").performClick()
        assertEquals(false, answer)
    }
}
