package com.example.ui

import android.graphics.Bitmap
import android.util.Base64
import java.io.ByteArrayOutputStream
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.data.AssistantAdminMessageKind
import com.example.data.AssistantMessage
import com.example.data.AssistantSenderRole
import com.example.data.BoostAdPlatform
import com.example.data.BoostDurationOption
import com.example.data.BoostPaymentStatus
import com.example.data.BoostRequestDoc
import com.example.data.BoostRequestStatus
import com.example.data.PublicationBoostPayload
import com.example.data.PublicationBoostSourceType
import com.example.data.isValidBoostWebsiteUrl
import com.example.data.isValidMandatoryBoostFinalUrl
import com.example.ui.theme.RelationMgTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp")
class BoostWorkflowUiAndLogicTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val samplePayload = PublicationBoostPayload(
        publicationId = "bout_boost_1",
        publicationType = PublicationBoostSourceType.BOUTIQUE,
        title = "Résidence Cocody Angré",
        categoryLabel = "Résidence meublée",
        description = "Studio climatisé haut standing avec Wi-Fi.",
        priceText = "25 000 F CFA",
        location = "Cocody Angré",
        details = listOf("Type" to "Studio", "Annonceur" to "Awa"),
        phone = "0701020304",
        websiteUrl = "https://residence-cocody.ci"
    )

    private fun sampleBase64Jpeg(): String {
        val bmp = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        bmp.recycle()
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun boostPricingAndUrlHelpers_enforceExactTariffsAndValidation() {
        assertEquals(200, BoostDurationOption.THREE_DAYS.priceCfa)
        assertEquals(450, BoostDurationOption.ONE_WEEK.priceCfa)
        assertEquals(800, BoostDurationOption.TWO_WEEKS.priceCfa)
        assertEquals(1500, BoostDurationOption.ONE_MONTH.priceCfa)
        assertEquals(1500, BoostDurationOption.MAX_PRICE_CFA)
        assertTrue(BoostDurationOption.entries.all { it.priceCfa <= 1500 })

        assertTrue(isValidBoostWebsiteUrl(""))
        assertTrue(isValidBoostWebsiteUrl("https://relation-mg.ci/offre"))
        assertFalse(isValidBoostWebsiteUrl("not-a-valid-url"))
        assertFalse(isValidBoostWebsiteUrl("ftp://bad-scheme.com"))

        assertFalse(isValidMandatoryBoostFinalUrl(""))
        assertFalse(isValidMandatoryBoostFinalUrl("facebook.com/post"))
        assertTrue(isValidMandatoryBoostFinalUrl("https://www.facebook.com/ads/123"))
    }

    @Test
    fun boostRequestFormScreen_displaysPrePopulatedData_durationOptions_andRecapConfirmationDialog() {
        var formState by mutableStateOf(
            BoostRequestFormState(
                payload = samplePayload,
                selectedPlatform = BoostAdPlatform.FACEBOOK,
                selectedDuration = BoostDurationOption.ONE_WEEK,
                contactSource = BoostContactSource.MY_NUMBER,
                websiteUrl = samplePayload.websiteUrl
            )
        )
        var confirmedPaymentCalls = 0

        composeTestRule.setContent {
            RelationMgTheme {
                BoostRequestFormScreen(
                    formState = formState,
                    accountPhone = "0701020304",
                    onBack = {},
                    onSelectDuration = { dur -> formState = formState.copy(selectedDuration = dur) },
                    onSelectContactSource = { src -> formState = formState.copy(contactSource = src) },
                    onCustomContactChange = { v -> formState = formState.copy(customContactPhone = v) },
                    onWebsiteUrlChange = { v -> formState = formState.copy(websiteUrl = v) },
                    onPickVideoClick = {},
                    onRemoveVideoClick = {},
                    onSubmitForRecapClick = { formState = formState.copy(isRecapDialogVisible = true) },
                    onDismissRecapDialog = { formState = formState.copy(isRecapDialogVisible = false) },
                    onConfirmRecapAndProceedToPayment = {
                        confirmedPaymentCalls++
                        formState = formState.copy(isRecapDialogVisible = false)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boost_request_form_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Résidence Cocody Angré").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_duration_slider").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_duration_3_JOURS").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_duration_1_SEMAINE").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_duration_2_SEMAINES").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_duration_1_MOIS")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(1500, formState.priceCfa)
        composeTestRule.onNodeWithTag("boost_duration_selected_price")
            .assertTextContains("1 500 F CFA")

        composeTestRule.onNodeWithTag("boost_duration_3_JOURS").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(200, formState.priceCfa)
        composeTestRule.onNodeWithTag("boost_duration_selected_price")
            .assertTextContains("200 F CFA")

        composeTestRule.onNodeWithTag("boost_contact_other_number").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("boost_contact_other_input")
            .performScrollTo()
            .performTextReplacement("+2250506070809")

        composeTestRule.onNodeWithTag("boost_submit_recap_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("boost_recap_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_recap_confirm_pay_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, confirmedPaymentCalls)
    }

    @Test
    fun adminPartnershipsScreen_boostTab_handlesInProgress_completionUrlValidation_andDelete() {
        val pendingBoost = BoostRequestDoc(
            id = "boost_req_1",
            boostId = "boost_req_1",
            userId = "user_1",
            userName = "Koffi Marc",
            userAccountPhone = "0701020304",
            publicationId = "bout_1",
            publicationTitle = "Villa Riviera",
            publicationCategory = "Immobilier",
            publicationDescription = "Villa 4 pièces avec jardin.",
            publicationPriceText = "120 000 000 F CFA",
            publicationLocation = "Cocody Riviera",
            mainImageBase64 = sampleBase64Jpeg(),
            platform = BoostAdPlatform.WHATSAPP.name,
            durationKey = BoostDurationOption.ONE_MONTH.firestoreValue,
            durationLabel = BoostDurationOption.ONE_MONTH.shortLabel,
            priceCfa = 1500L,
            contactPhone = "0701020304",
            websiteUrl = "https://agence.ci",
            hasVideo = true,
            videoFileName = "visite.mp4",
            paymentMethod = "WAVE",
            paymentStatus = BoostPaymentStatus.EN_ATTENTE_WAVE,
            status = BoostRequestStatus.EN_ATTENTE_ADMIN,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )

        var markedInProgressId = ""
        var completedId = ""
        var completedUrl = ""
        var deletedId = ""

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
                    initialSelectedTab = 9,
                    boostRequests = listOf(pendingBoost),
                    onMarkBoostInProgress = { markedInProgressId = it },
                    onCompleteBoostWithUrl = { id, url, onDone ->
                        completedId = id
                        completedUrl = url
                        onDone(true)
                    },
                    onDeleteBoostRequest = { deletedId = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_tab_boosts").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_boost_card_boost_req_1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_boost_image_thumb_boost_req_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_boost_image_zoom_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_boost_image_zoom_close").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_boost_open_details_boost_req_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_boost_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_boost_detail_close_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_boost_copy_info_boost_req_1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("admin_boost_play_video_boost_req_1").performScrollTo().assertIsDisplayed()

        // Mark EN COURS
        composeTestRule.onNodeWithTag("admin_boost_mark_in_progress_boost_req_1").performScrollTo().performClick()
        assertEquals("boost_req_1", markedInProgressId)

        // Open completion modal -> reject invalid URL, accept valid https URL
        composeTestRule.onNodeWithTag("admin_boost_complete_boost_req_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_boost_complete_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("admin_boost_complete_url_input").performTextReplacement("invalid-url")
        composeTestRule.onNodeWithTag("admin_boost_complete_confirm_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_boost_complete_url_error").assertIsDisplayed()
        assertEquals("", completedId)

        composeTestRule.onNodeWithTag("admin_boost_complete_url_input")
            .performTextReplacement("https://www.instagram.com/p/boost123/")
        composeTestRule.onNodeWithTag("admin_boost_complete_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("boost_req_1", completedId)
        assertEquals("https://www.instagram.com/p/boost123/", completedUrl)

        // Delete with confirmation dialog
        composeTestRule.onNodeWithTag("admin_boost_delete_boost_req_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_boost_delete_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_boost_delete_confirm").performClick()
        composeTestRule.waitForIdle()
        assertEquals("boost_req_1", deletedId)
    }

    @Test
    fun filant225AssistantScreen_displaysBoostStatusTrackingAndFinalUrlButton() {
        val boostDoc = BoostRequestDoc(
            id = "boost_track_1",
            boostId = "boost_track_1",
            userId = "user_1",
            publicationTitle = "Hôtel Lagune",
            platform = BoostAdPlatform.FACEBOOK.name,
            durationLabel = "1 mois",
            priceCfa = 1500L,
            contactPhone = "0701020304",
            paymentMethod = "WALLET",
            paymentStatus = BoostPaymentStatus.CONFIRME,
            status = BoostRequestStatus.TERMINE,
            boostedPublicationUrl = "https://www.facebook.com/ads/hotel_lagune"
        )
        val assistantMsg = AssistantMessage(
            id = "msg_boost_1",
            messageId = "msg_boost_1",
            threadUserId = "user_1",
            senderUid = "admin_uid_1",
            senderRole = AssistantSenderRole.ADMIN,
            senderName = "Administration RELATION MG",
            messageKind = AssistantAdminMessageKind.ANNONCE_IMPORTANTE,
            title = "BOOSTAGE TERMINÉ",
            body = "Votre publication est en ligne sur Facebook.",
            boostRequestId = "boost_track_1",
            boostStatus = BoostRequestStatus.TERMINE,
            boostPlatform = BoostAdPlatform.FACEBOOK.name,
            boostedPublicationUrl = "https://www.facebook.com/ads/hotel_lagune",
            createdAt = Timestamp.now()
        )
        var openedUrl = ""

        composeTestRule.setContent {
            RelationMgTheme {
                Filant225AssistantScreen(
                    assistantMessages = listOf(assistantMsg),
                    onBack = {},
                    onSendAssistantMessage = {},
                    onSelectBoutiqueCategory = {},
                    onOpenPersonalInfoSelfForm = {},
                    onOpenPersonalInfoRelativeForm = {},
                    onOpenProfessionalStudyForm = {},
                    onOpenPartnershipForm = {},
                    onOpenPartnershipWelcome = {},
                    onOpenPartnerSpace = {},
                    hasPartnerSpace = false,
                    onOpenIdentityVerification = {},
                    isSelfWorkerOnlineConfirmed = false,
                    isSelfWorkerPendingValidation = false,
                    onViewMyOnlineProfile = {},
                    myBoostRequests = listOf(boostDoc),
                    onOpenExternalUrl = { openedUrl = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("assistant_boost_badge_msg_boost_1")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onAllNodesWithText("BOOSTAGE TERMINÉ")[1]
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_boost_open_url_msg_boost_1")
            .performScrollTo()
            .performClick()
        assertEquals("https://www.facebook.com/ads/hotel_lagune", openedUrl)

        composeTestRule.onNodeWithTag("assistant_boost_track_msg_boost_1")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("boost_tracking_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boost_tracking_open_url_button").assertIsDisplayed()
    }
}
