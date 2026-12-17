package com.example.ui

import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.RelationRepository
import com.example.data.UserProfileDoc
import com.example.ui.theme.RelationMgTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class IdentityVerificationAdminUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createTinyPngBase64(): String {
        val bmp = Bitmap.createBitmap(16, 10, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun adminPartnershipsScreen_identityTabInspectsZoomsValidatesAndRefusesWithMotif() {
        val sampleImage = createTinyPngBase64()
        val pendingUser = UserProfileDoc(
            id = "u_pending",
            userId = "u_pending",
            nom = "Awa Traoré",
            ville = "Abidjan",
            whatsapp = "0701020304",
            email = "awa@gmail.com",
            idDocTypes = listOf("Pièce d'identité (CNI)"),
            idRectoBase64 = sampleImage,
            idVersoBase64 = sampleImage,
            idTermsAccepted = true,
            idVerified = false,
            idStatus = RelationRepository.ID_STATUS_PENDING_VALIDATION
        )
        val verifiedUser = UserProfileDoc(
            id = "u_done",
            userId = "u_done",
            nom = "Koffi Yao",
            ville = "Bouaké",
            whatsapp = "0505050505",
            email = "koffi@gmail.com",
            idDocTypes = listOf("Permis de conduire"),
            idRectoBase64 = sampleImage,
            idVersoBase64 = sampleImage,
            idTermsAccepted = true,
            idVerified = true,
            idStatus = RelationRepository.ID_STATUS_VERIFIED
        )

        val decisions = mutableListOf<Triple<String, Boolean, String>>()

        composeTestRule.setContent {
            RelationMgTheme {
                AdminPartnershipsScreen(
                    isAdmin = true,
                    requests = emptyList(),
                    privateProfiles = emptyList(),
                    publicProfiles = emptyList(),
                    spaces = emptyList(),
                    publications = emptyList(),
                    payments = emptyList(),
                    formConfigs = emptyMap(),
                    onBack = {},
                    onDecideRequest = { _, _, _, _ -> },
                    onSetPartnerStatus = { _, _, _ -> },
                    onUpdatePartnerPublicInfo = { _, _, _, _, _, _, _, _, _, _, _, _, done -> done() },
                    onTogglePublicationHidden = {},
                    onDeletePublication = {},
                    onConfirmOrRejectPayment = { _, _, _ -> },
                    onSaveFormConfig = { _, _, _, _, done -> done() },
                    identitySubmissions = listOf(pendingUser, verifiedUser),
                    onDecideIdentitySubmission = { uid, accept, reason ->
                        decisions.add(Triple(uid, accept, reason))
                    },
                    initialSelectedTab = 8
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_tab_identity").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_tab_identity_pending_dot", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_identity_section_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_id_card_u_pending").assertIsDisplayed()
        composeTestRule.onNodeWithText("Awa Traoré").assertIsDisplayed()

        // Tap Recto thumbnail to open zoom dialog and switch to Verso + zoom controls
        composeTestRule.onNodeWithTag("admin_id_recto_u_pending").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_id_zoom_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_id_zoom_in").performClick()
        composeTestRule.onNodeWithTag("admin_id_zoom_switch_verso").performClick()
        composeTestRule.onNodeWithTag("admin_id_zoom_reset").performClick()
        composeTestRule.onNodeWithTag("admin_id_zoom_close").performClick()
        composeTestRule.waitForIdle()

        // Tap VALIDER on pending user
        composeTestRule.onNodeWithTag("admin_id_validate_u_pending").performClick()
        composeTestRule.waitForIdle()
        assertEquals(Triple("u_pending", true, ""), decisions.last())

        // Verified user's VALIDER button is disabled
        composeTestRule.onNodeWithTag("admin_id_validate_u_done").performScrollTo()
        composeTestRule.onNodeWithTag("admin_id_validate_u_done").assertIsNotEnabled()

        // Tap REFUSER on pending user -> pick refusal reason chip -> confirm refusal
        composeTestRule.onNodeWithTag("admin_id_refuse_u_pending").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_id_refusal_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_id_refusal_preset_2").performClick()
        composeTestRule.onNodeWithTag("admin_id_refusal_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            Triple("u_pending", false, "Recto ou verso manquant / incorrect"),
            decisions.last()
        )
    }

    @Test
    fun identityVerificationScreen_showsVerifiedState_andAllowsResubmitAfterRefusal() {
        val sampleImage = createTinyPngBase64()
        var currentState = FormUiState(
            idDocTypes = setOf("Pièce d'identité (CNI)"),
            idTermsAccepted = true,
            idVerified = false,
            idStatus = RelationRepository.ID_STATUS_REJECTED,
            idRejectionReason = "Photo recto trop sombre"
        )
        var submittedCount = 0

        composeTestRule.setContent {
            RelationMgTheme {
                IdentityVerificationScreen(
                    uiState = currentState,
                    rectoBase64Draft = sampleImage,
                    versoBase64Draft = sampleImage,
                    onRequestCaptureIdSide = { _, _ -> },
                    onBack = {},
                    onSubmit = { _, _, _, _ -> submittedCount++ },
                    onValidationError = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Shows refusal banner and motif
        composeTestRule.onNodeWithTag("id_rejected_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("id_rejected_reason_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("Motif du refus : Photo recto trop sombre").assertIsDisplayed()

        // Resubmit transitions immediately to pending validation page
        composeTestRule.onNodeWithTag("id_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, submittedCount)
        composeTestRule.onNodeWithTag("id_pending_validation_page").assertIsDisplayed()
    }

    @Test
    fun identityVerificationScreen_showsVerifiedPageWhenValidated() {
        val sampleImage = createTinyPngBase64()
        composeTestRule.setContent {
            RelationMgTheme {
                IdentityVerificationScreen(
                    uiState = FormUiState(
                        idVerified = true,
                        idStatus = RelationRepository.ID_STATUS_VERIFIED
                    ),
                    rectoBase64Draft = sampleImage,
                    versoBase64Draft = sampleImage,
                    onRequestCaptureIdSide = { _, _ -> },
                    onBack = {},
                    onSubmit = { _, _, _, _ -> },
                    onValidationError = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("id_verified_page").assertIsDisplayed()
        composeTestRule.onNodeWithTag("id_verified_status_badge").assertIsDisplayed()
    }
}
