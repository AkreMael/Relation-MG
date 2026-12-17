package com.example.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.data.CguPolicyConfig
import com.example.data.UserSessionStore
import com.example.ui.theme.RelationMgTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
class TermsOfUseScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun termsOfUseScreen_displaysExactCopyRequiresFullScrollAndManualCheckBeforeContinue() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var acceptedCount = 0

        composeTestRule.setContent {
            RelationMgTheme {
                TermsOfUseScreen(
                    isSubmitting = false,
                    onAcceptAndContinue = { acceptedCount++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Displays exact required title, subtitle, intro, and articles
        composeTestRule.onNodeWithTag("cgu_blocking_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.cgu_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.cgu_subtitle)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.cgu_intro)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.cgu_section_1_title)).assertIsDisplayed()

        // 2. Checkbox starts unchecked and disabled; CTA button starts disabled before scrolling to bottom
        composeTestRule.onNodeWithTag("cgu_scroll_hint_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cgu_accept_checkbox")
            .assertIsDisplayed()
            .assertIsOff()
            .assertIsNotEnabled()
        composeTestRule.onNodeWithTag("cgu_accept_continue_button")
            .assertIsDisplayed()
            .assertIsNotEnabled()

        // Attempting to click disabled checkbox / button must NOT trigger callback
        composeTestRule.onNodeWithTag("cgu_accept_checkbox").performClick()
        composeTestRule.onNodeWithTag("cgu_accept_continue_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, acceptedCount)

        // 3. Scroll down to bottom sentinel -> checkbox unlocks, button stays disabled until manually checked
        composeTestRule.onNodeWithTag("cgu_bottom_sentinel").performScrollTo()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("cgu_scroll_hint_pill").assertDoesNotExist()
        composeTestRule.onNodeWithTag("cgu_accept_checkbox")
            .assertIsOff()
            .assertIsEnabled()
        composeTestRule.onNodeWithTag("cgu_accept_continue_button")
            .assertIsNotEnabled()

        // 4. Manually check the box -> button unlocks and invokes onAcceptAndContinue once clicked
        composeTestRule.onNodeWithTag("cgu_accept_checkbox").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("cgu_accept_checkbox").assertIsOn()
        composeTestRule.onNodeWithTag("cgu_accept_continue_button").assertIsEnabled()

        composeTestRule.onNodeWithTag("cgu_accept_continue_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, acceptedCount)
    }

    @Test
    fun userSessionStore_persistsCguAcceptanceVersionAndSupportsVersionUpdates() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserSessionStore(context)

        // Initial version is 0 (triggers CGU screen on very first install)
        assertEquals(0L, store.loadAcceptedCguVersion())
        assertEquals(0L, store.observeAcceptedCguVersion().first())

        // Accepting current CGU stores CURRENT_CGU_VERSION locally
        store.saveAcceptedCguVersion(CguPolicyConfig.CURRENT_CGU_VERSION)
        assertEquals(CguPolicyConfig.CURRENT_CGU_VERSION, store.loadAcceptedCguVersion())

        // Bumping version persists higher version cleanly
        val updatedVersion = CguPolicyConfig.CURRENT_CGU_VERSION + 1L
        store.saveAcceptedCguVersion(updatedVersion)
        assertEquals(updatedVersion, store.loadAcceptedCguVersion())
    }
}
