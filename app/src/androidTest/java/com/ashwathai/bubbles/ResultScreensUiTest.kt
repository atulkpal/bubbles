package com.ashwathai.bubbles

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ashwathai.bubbles.ui.result.GameOverScreen
import com.ashwathai.bubbles.ui.result.LevelCompleteScreen
import com.ashwathai.bubbles.ui.result.PauseOverlay
import com.ashwathai.bubbles.ui.theme.BubblesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 1.4: Pause, Level Complete and Game Over in the Soap style; every button does its job. */
@RunWith(AndroidJUnit4::class)
class ResultScreensUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pauseHasResumeRestartHome() {
        val taps = mutableListOf<String>()
        composeRule.setContent {
            BubblesTheme { PauseOverlay(onResume = { taps += "resume" }, onRestart = { taps += "restart" }, onHome = { taps += "home" }) }
        }
        composeRule.onNodeWithText("Paused").assertIsDisplayed()
        composeRule.onNodeWithText("Resume").performClick()
        composeRule.onNodeWithText("Restart level").performClick()
        composeRule.onNodeWithText("Home").performClick()
        assertEquals(listOf("resume", "restart", "home"), taps)
    }

    @Test
    fun levelCompleteShowsResultAndNextGoesOn() {
        var next = 0
        composeRule.setContent {
            BubblesTheme {
                LevelCompleteScreen(
                    score = 420, highScore = 900, completedLevel = 4, nextLevel = 5, milestoneCoins = 55,
                    stars = 2, unlockedNextLevel = true, reducedMotion = true,
                    onNext = { next++ }, onHome = {}, onCoinBonus = null
                )
            }
        }
        composeRule.onNodeWithText("Level 4").assertIsDisplayed()
        composeRule.onNodeWithText("Clear!").assertIsDisplayed()
        composeRule.onNodeWithText("420").assertIsDisplayed()
        composeRule.onNodeWithText("+55 coins").assertIsDisplayed()
        composeRule.onNodeWithText("Level 5 unlocked").assertIsDisplayed()
        composeRule.onNodeWithText("Next: level 5").performClick()
        assertEquals(1, next)
    }

    @Test
    fun timeUpOffersRetryContinueAndNeverSaysNewBestWhenItIsNot() {
        var retry = 0
        var cont = 0
        composeRule.setContent {
            BubblesTheme {
                GameOverScreen(
                    finalScore = 120, highScore = 900, isNewHighScore = false, won = false, coins = 80,
                    canContinueWithCoins = true, onRestart = { retry++ }, onHome = {},
                    onContinue = {}, onContinueWithCoins = { cont++ }, adsRemaining = 3
                )
            }
        }
        composeRule.onNodeWithText("Time's up").assertIsDisplayed()
        composeRule.onAllNodesWithText("New best!").assertCountEquals(0)
        composeRule.onNodeWithText("Best 900").assertIsDisplayed()
        composeRule.onNodeWithText("3 videos left today").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        composeRule.onNodeWithText("Continue · 50 coins").performClick()
        assertEquals(1, retry)
        assertEquals(1, cont)
    }

    @Test
    fun allLevelsClearedHasNoContinue() {
        composeRule.setContent {
            BubblesTheme {
                GameOverScreen(
                    finalScore = 20, highScore = 20, isNewHighScore = false, won = true, coins = 0,
                    onRestart = {}, onHome = {}, onContinue = {}, adsRemaining = 5
                )
            }
        }
        composeRule.onNodeWithText("All levels cleared").assertIsDisplayed()
        composeRule.onAllNodesWithText("Continue · watch a short video").assertCountEquals(0)
    }
}
