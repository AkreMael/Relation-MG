package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.ui.theme.RelationMgTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp")
class StartupSplashScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun startupSplash_showsBothLogosSpinsCrossesStacksRelationMgAboveAndWaitsUntilReady() {
        composeTestRule.mainClock.autoAdvance = false
        var isAppReady by mutableStateOf(false)
        var finished = false

        composeTestRule.setContent {
            RelationMgTheme {
                StartupSplashScreen(
                    isAppReady = isAppReady,
                    onSplashFinished = { finished = true }
                )
            }
        }

        // 1. Immediately displays both logos and loading indicator on launch
        composeTestRule.mainClock.advanceTimeBy(50L)
        composeTestRule.onNodeWithTag("startup_splash_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_logo_relation_mg").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_logo_filant225").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_loading_indicator").assertIsDisplayed()
        assertFalse(finished)

        // 2. Mid-spin phase: both logos remain visible and fit cleanly within 360dp width
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.onNodeWithTag("splash_logo_relation_mg").assertIsDisplayed()
        composeTestRule.onNodeWithTag("splash_logo_filant225").assertIsDisplayed()
        val rootBounds = composeTestRule.onNodeWithTag("startup_splash_screen").getUnclippedBoundsInRoot()
        val midTopLogo = composeTestRule.onNodeWithTag("splash_logo_relation_mg").getUnclippedBoundsInRoot()
        val midBottomLogo = composeTestRule.onNodeWithTag("splash_logo_filant225").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected top logo ($midTopLogo) and bottom logo ($midBottomLogo) within root ($rootBounds)",
            midTopLogo.left >= rootBounds.left && midTopLogo.right <= rootBounds.right &&
                midBottomLogo.left >= rootBounds.left && midBottomLogo.right <= rootBounds.right
        )

        // 3 & 4. After spin + cross completes: RELATION MG is above FilanT 225
        val afterCrossAdvance = (
            StartupSplashDefaults.SPIN_DURATION_MS +
                StartupSplashDefaults.CROSS_DURATION_MS +
                StartupSplashDefaults.MIN_SETTLED_HOLD_MS
            )
        composeTestRule.mainClock.advanceTimeBy(afterCrossAdvance)

        val finalRelationBounds = composeTestRule.onNodeWithTag("splash_logo_relation_mg").getUnclippedBoundsInRoot()
        val finalFilantBounds = composeTestRule.onNodeWithTag("splash_logo_filant225").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected RELATION MG (${finalRelationBounds.bottom}) to sit above FILANT225 (${finalFilantBounds.top})",
            finalRelationBounds.bottom <= finalFilantBounds.top
        )

        // 5. While isAppReady is false, loading indicator remains visible and splash does not dismiss
        composeTestRule.onNodeWithTag("splash_loading_indicator").assertIsDisplayed()
        assertFalse(finished)

        // Once app signals ready, exit fade finishes and invokes onSplashFinished
        isAppReady = true
        composeTestRule.mainClock.advanceTimeBy(StartupSplashDefaults.EXIT_FADE_MS + 150L)
        assertTrue(finished)
    }
}
