package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.PartnerWallet
import com.example.ui.theme.RelationMgTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp")
class ProfileSecurityAndSignOutUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun profileDrawer_keepsOnlyTopWalletAboveVille_andRemovesDuplicateWalletButton() {
        var walletOpens = 0
        val wallets = listOf(
            PartnerWallet(
                id = "p1",
                partnerId = "p1",
                ownerUid = "u1",
                companyName = "Agence Horizon",
                balanceCfa = 450L,
                totalEarnedCfa = 450L,
                creditedPublicationsCount = 3L
            )
        )

        composeTestRule.setContent {
            RelationMgTheme {
                RelationProfileDrawerContent(
                    uiState = FormUiState(nom = "Koffi Marc", ville = "Abidjan", whatsapp = "0707070707"),
                    userEmail = "koffi@gmail.com",
                    isPartnerUser = true,
                    partnerWallets = wallets,
                    onTakeSelfieClick = {},
                    onOpenSecuritySetup = {},
                    onOpenDisableSecurity = {},
                    onOpenIdentityVerification = {},
                    onOpenPartnerWallet = { walletOpens++ },
                    onSignOutClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_wallet_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("profile_wallet_info_row")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("450 F CFA", substring = true)
            .performClick()
        assertEquals(1, walletOpens)
    }

    @Test
    fun securityCodeChange_verifiesOldPin_checksMatchingNewPins_andSavesOnlyOnMatch() {
        var savedOldPin: String? = null
        var savedNewPin: String? = null
        var dismissed = false
        var showDialog by mutableStateOf(false)

        composeTestRule.setContent {
            RelationMgTheme {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                    RelationProfileDrawerContent(
                        uiState = FormUiState(
                            nom = "Koffi Marc",
                            ville = "Abidjan",
                            whatsapp = "0707070707",
                            isSecurityCodeEnabled = true
                        ),
                        userEmail = "koffi@gmail.com",
                        onTakeSelfieClick = {},
                        onOpenSecuritySetup = { showDialog = true },
                        onOpenDisableSecurity = {},
                        onOpenIdentityVerification = {},
                        onSignOutClick = {}
                    )
                    if (showDialog) {
                        SecurityCodeSetupDialog(
                            isChangingExisting = true,
                            onVerifyOldPin = { candidate, onResult ->
                                onResult(candidate == "1234")
                            },
                            onConfirmChangePin = { oldPin, newPin ->
                                savedOldPin = oldPin
                                savedNewPin = newPin
                            },
                            onDismiss = {
                                dismissed = true
                                showDialog = false
                            },
                            onConfirmPin = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_change_pin_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Step 0: old PIN must be verified first
        composeTestRule.onNodeWithTag("pin_input_old").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_input_first").assertDoesNotExist()

        // Wrong old PIN is rejected and does not advance
        composeTestRule.onNodeWithTag("pin_input_old").performTextInput("9999")
        composeTestRule.onNodeWithTag("pin_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pin_dialog_error_text")
            .assertIsDisplayed()
            .assertTextContains("Ancien code incorrect", substring = true)
        composeTestRule.onNodeWithTag("pin_input_old").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_input_first").assertDoesNotExist()

        // Correct old PIN advances to new PIN entry
        composeTestRule.onNodeWithTag("pin_input_old").performTextInput("1234")
        composeTestRule.onNodeWithTag("pin_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pin_input_first").assertIsDisplayed()

        // Enter new PIN -> advance to confirmation
        composeTestRule.onNodeWithTag("pin_input_first").performTextInput("5678")
        composeTestRule.onNodeWithTag("pin_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pin_input_confirm").assertIsDisplayed()

        // Mismatched confirmation PIN does not save
        composeTestRule.onNodeWithTag("pin_input_confirm").performTextInput("0000")
        composeTestRule.onNodeWithTag("pin_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pin_dialog_error_text")
            .assertIsDisplayed()
            .assertTextContains("Les deux codes ne correspondent pas", substring = true)
        assertNull(savedNewPin)

        // Matching confirmation PIN saves the change
        composeTestRule.onNodeWithTag("pin_input_confirm").performTextInput("5678")
        composeTestRule.onNodeWithTag("pin_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("1234", savedOldPin)
        assertEquals("5678", savedNewPin)
        assertEquals(false, dismissed)
    }

    @Test
    fun profileDrawer_signOut_asksConfirmation_cancelKeepsConnected_confirmShowsLoadingThenSignsOut() {
        var signOutCount = 0
        var isPartner by mutableStateOf(false)

        composeTestRule.setContent {
            RelationMgTheme {
                RelationProfileDrawerContent(
                    uiState = FormUiState(nom = "Awa Touré", ville = "Bouaké", whatsapp = "0102030405"),
                    userEmail = "awa@gmail.com",
                    isPartnerUser = isPartner,
                    onTakeSelfieClick = {},
                    onOpenSecuritySetup = {},
                    onOpenDisableSecurity = {},
                    onOpenIdentityVerification = {},
                    onSignOutClick = { signOutCount++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Clicking SE DÉCONNECTER opens confirmation dialog instead of immediate sign out
        composeTestRule.onNodeWithTag("profile_sign_out_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, signOutCount)

        composeTestRule.onNodeWithTag("sign_out_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Êtes-vous sûr de vouloir vous déconnecter ?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sign_out_cancel_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sign_out_confirm_button").assertIsDisplayed()

        // 2. Clicking ANNULER closes dialog and keeps user connected
        composeTestRule.onNodeWithTag("sign_out_cancel_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sign_out_confirm_dialog").assertDoesNotExist()
        assertEquals(0, signOutCount)

        // 3. Clicking SE DÉCONNECTER in dialog shows loading then signs out
        composeTestRule.onNodeWithTag("profile_sign_out_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag("sign_out_confirm_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(50L)
        composeTestRule.onNodeWithTag("sign_out_loading_indicator").assertIsDisplayed()
        assertEquals(0, signOutCount)

        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()
        assertEquals(1, signOutCount)
    }

    @Test
    fun securityCodeSetup_retainsPinDuringAsyncSave_showsSpinnerInButton_andBlocksDoubleClicks() {
        var saveCalls = 0
        var capturedCallback: ((Boolean) -> Unit)? = null
        var dismissed = false
        var showDialog by mutableStateOf(true)

        composeTestRule.setContent {
            RelationMgTheme {
                if (showDialog) {
                    SecurityCodeSetupDialog(
                        isChangingExisting = false,
                        onDismiss = { dismissed = true; showDialog = false },
                        onConfirmPinWithResult = { _, onResult ->
                            saveCalls++
                            capturedCallback = onResult
                        }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Step 1: Enter 4-digit PIN -> click SUIVANT
        composeTestRule.onNodeWithTag("pin_input_first").performTextInput("2468")
        composeTestRule.onNodeWithTag("pin_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()

        // Step 2: Confirm PIN -> click VALIDER (async pending)
        composeTestRule.onNodeWithTag("pin_input_confirm").performTextInput("2468")
        composeTestRule.onNodeWithTag("pin_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()

        // While processing: loading indicator is visible in button, PIN field still has masked bullets (not cleared), double click blocked
        composeTestRule.onNodeWithTag("pin_dialog_loading_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_input_confirm").assertTextContains("••••", substring = true)
        composeTestRule.onNodeWithTag("pin_dialog_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, saveCalls)
        assertEquals(false, dismissed)

        // Complete async operation -> dialog closes only now
        capturedCallback?.invoke(true)
        composeTestRule.waitForIdle()
        assertEquals(true, dismissed)
    }

    @Test
    fun disableSecurityCode_andLockScreen_retainCodeDuringAsync_showLoading_andKeepOpenOnWrongPin() {
        var disableCalls = 0
        var disableCallback: ((Boolean) -> Unit)? = null
        var disableDismissed = false
        var showDisable by mutableStateOf(true)

        var unlockCalls = 0
        var unlockCallback: ((Boolean) -> Unit)? = null
        var showLock by mutableStateOf(false)

        composeTestRule.setContent {
            RelationMgTheme {
                if (showDisable) {
                    DisableSecurityCodeDialog(
                        onDismiss = { disableDismissed = true; showDisable = false },
                        onVerifyAndDisableWithResult = { _, onResult ->
                            disableCalls++
                            disableCallback = onResult
                        }
                    )
                }
                if (showLock) {
                    SecurityCodeLockScreen(
                        onSignOutClick = {},
                        onSubmitPinWithResult = { _, onResult ->
                            unlockCalls++
                            unlockCallback = onResult
                        }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pin_disable_input").performTextInput("1234")
        composeTestRule.onNodeWithTag("pin_disable_confirm_button").performClick()
        composeTestRule.waitForIdle()

        // Loading indicator inside button, code kept masked during processing, double click ignored
        composeTestRule.onNodeWithTag("pin_disable_loading_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_disable_input").assertTextContains("••••", substring = true)
        composeTestRule.onNodeWithTag("pin_disable_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, disableCalls)
        assertEquals(false, disableDismissed)

        // Wrong PIN result displays error after completion and keeps dialog open
        disableCallback?.invoke(false)
        composeTestRule.waitForIdle()
        assertEquals(false, disableDismissed)
        composeTestRule.onNodeWithTag("pin_disable_error_text").assertIsDisplayed()

        // Switch to SecurityCodeLockScreen and verify same loading & retained code behavior
        showDisable = false
        showLock = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pin_lock_input").performTextInput("5678")
        composeTestRule.onNodeWithTag("pin_lock_unlock_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pin_lock_loading_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_lock_input").assertTextContains("••••", substring = true)
        composeTestRule.onNodeWithTag("pin_lock_unlock_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, unlockCalls)

        unlockCallback?.invoke(false)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pin_lock_error_text").assertIsDisplayed()
    }
}
