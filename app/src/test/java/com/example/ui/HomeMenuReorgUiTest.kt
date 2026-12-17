package com.example.ui

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.ModerationStatus
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.ServiceProvider
import com.example.ui.theme.RelationMgTheme
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class HomeMenuReorgUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleBase64Bitmap(color: Int = AndroidColor.CYAN): String {
        val bitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        bitmap.recycle()
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    @Test
    fun homeScreen_collapsibleForm_opensTwoChoices_opensPopupAndClosesOnDismiss() {
        var uiState by mutableStateOf(FormUiState())
        var submittedTrigger: String? = null

        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
                    uiState = uiState,
                    unreadCount = 0,
                    scrollRequests = emptyFlow(),
                    onNavigateToApercu = {},
                    onNavigateToInbox = {},
                    onNavigateToBoutique = {},
                    onOpenProfile = {},
                    onNomChange = { uiState = uiState.copy(nom = it) },
                    onVilleChange = { uiState = uiState.copy(ville = it) },
                    onWhatsappChange = { uiState = uiState.copy(whatsapp = it) },
                    onWorkerRelativeNomChange = { uiState = uiState.copy(workerRelativeNom = it) },
                    onWorkerRelativeVilleChange = { uiState = uiState.copy(workerRelativeVille = it) },
                    onWorkerRelativeWhatsappChange = { uiState = uiState.copy(workerRelativeWhatsapp = it) },
                    onOpenSelfWorkerForm = {
                        uiState = uiState.copy(
                            workerListingTarget = WorkerListingTarget.SELF,
                            isWorkerFormPopupOpen = true
                        )
                    },
                    onOpenRelativeWorkerForm = {
                        uiState = uiState.copy(
                            workerListingTarget = WorkerListingTarget.RELATIVE,
                            isWorkerFormPopupOpen = true
                        )
                    },
                    onCloseWorkerFormPopup = {
                        uiState = uiState.copy(isWorkerFormPopupOpen = false)
                    },
                    onDomaineSelect = { uiState = uiState.copy(domaine = it) },
                    onMetierChange = { uiState = uiState.copy(metier = it) },
                    onExperienceSelect = { uiState = uiState.copy(experience = it) },
                    onDispoSelect = { uiState = uiState.copy(dispo = it) },
                    onZoneSelect = { zone, _ -> uiState = uiState.copy(zone = zone) },
                    onZoneAutreChange = { uiState = uiState.copy(zoneAutre = it) },
                    onPresentationChange = { uiState = uiState.copy(presentation = it) },
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onOpportuniteChange = { uiState = uiState.copy(opportunite = it) },
                    onSubmitClick = { submittedTrigger = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Initially collapsed: choices & popup are hidden
        composeTestRule.onNodeWithTag("home_worker_choice_container").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_worker_form_popup_dialog").assertDoesNotExist()

        // Click Personal Info header -> displays 2 choices (ME METTRE EN LIGNE / METTRE UN PROCHE EN LIGNE)
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_form_toggle_header"))
        composeTestRule.onNodeWithTag("home_form_toggle_header")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("choice_self_online_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("choice_relative_online_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_worker_form_popup_dialog").assertDoesNotExist()

        // Click METTRE UN PROCHE EN LIGNE -> opens large popup dialog
        composeTestRule.onNodeWithTag("choice_relative_online_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_worker_form_popup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_form_expanded_content").assertExists()
        composeTestRule.onNodeWithTag("input_nom").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_ville").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_nom").performTextInput("Kouamé Yves")
        composeTestRule.waitForIdle()
        assertEquals("Kouamé Yves", uiState.workerRelativeNom)

        // Submit inside popup
        composeTestRule.onNodeWithTag("submit_tarif_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertTrue(!submittedTrigger.isNullOrBlank())

        // Close popup via close button -> popup disappears
        composeTestRule.onNodeWithTag("home_worker_popup_close_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_worker_form_popup_dialog").assertDoesNotExist()
    }

    @Test
    fun homeScreen_displaysAllValidatedOnlineProvidersBelowForms_withPhotosDetailsAndChat() {
        val photo = sampleBase64Bitmap(AndroidColor.BLUE)
        val partner = PartnerPublicProfile(
            id = "p_inline",
            partnerId = "p_inline",
            ownerUid = "u_partner",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Ivoire Services Pro",
            city = "Abidjan",
            logoBase64 = sampleBase64Bitmap(AndroidColor.YELLOW),
            publicActive = true,
            spaceEnabled = true
        )
        val p1 = ServiceProvider(
            id = "prov_1",
            ownerUid = "u_other_1",
            nom = "Bamba Souleymane",
            domaine = "Électricité et plomberie",
            metier = "Plombier qualifié",
            ville = "Abidjan",
            zone = "Cocody",
            presentation = "Interventions rapides",
            photoDataList = listOf(photo),
            associatedPartnerId = partner.partnerId,
            associatedPartnerName = partner.companyName,
            associatedPartnerLogo = partner.logoBase64,
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            isOnline = true
        )
        val p2 = ServiceProvider(
            id = "prov_2",
            ownerUid = "u_other_2",
            nom = "Konaté Mariam",
            domaine = "Couture et mode",
            metier = "Styliste modéliste",
            ville = "Bouaké",
            zone = "Partout en Côte d’Ivoire",
            presentation = "Tenues sur mesure",
            photoDataList = listOf(photo),
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            isOnline = true
        )

        var openedPartnerId = ""
        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
                    uiState = FormUiState(),
                    unreadCount = 0,
                    scrollRequests = emptyFlow(),
                    onNavigateToApercu = {},
                    onNavigateToInbox = {},
                    onNavigateToBoutique = {},
                    onOpenProfile = {},
                    onNomChange = {},
                    onVilleChange = {},
                    onWhatsappChange = {},
                    onDomaineSelect = {},
                    onMetierChange = {},
                    onExperienceSelect = {},
                    onDispoSelect = {},
                    onZoneSelect = { _, _ -> },
                    onZoneAutreChange = {},
                    onPresentationChange = {},
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onOpportuniteChange = {},
                    onSubmitClick = {},
                    currentUserId = "viewer_uid",
                    providersState = StreamUiState.Success(listOf(p1, p2)),
                    publicPartners = listOf(partner),
                    onOpenPartner = { openedPartnerId = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_online_providers_section_header"))
        composeTestRule.onNodeWithTag("home_online_providers_section_header").assertIsDisplayed()

        // First provider card with photo, associated partner, details & chat buttons
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("provider_card_prov_1"))
        composeTestRule.onNodeWithTag("provider_card_prov_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("provider_photo_prov_1_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("provider_prov_1_associated_partner_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("provider_chat_icon_prov_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("show_details_button_prov_1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("provider_prov_1_partner_name").performClick()
        assertEquals("p_inline", openedPartnerId)

        // Second provider card below
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("provider_card_prov_2"))
        composeTestRule.onNodeWithTag("provider_card_prov_2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Konaté Mariam").assertIsDisplayed()

        // Open details sheet from inline menu card
        composeTestRule.onNodeWithTag("show_details_button_prov_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("request_service_button").assertIsDisplayed()
    }

    @Test
    fun homeScreen_scrollToTopFloatingButton_appearsOnScrollDownAndReturnsToTop() {
        val photo = sampleBase64Bitmap(AndroidColor.GREEN)
        val manyProviders = (1..6).map { idx ->
            ServiceProvider(
                id = "prov_scroll_$idx",
                ownerUid = "owner_$idx",
                nom = "Prestataire Numéro $idx",
                domaine = "Bâtiment et travaux publics",
                metier = "Artisan $idx",
                ville = "Abidjan",
                photoDataList = listOf(photo),
                visibility = "public",
                moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
                isOnline = true
            )
        }

        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
                    uiState = FormUiState(),
                    unreadCount = 0,
                    scrollRequests = emptyFlow(),
                    onNavigateToApercu = {},
                    onNavigateToInbox = {},
                    onNavigateToBoutique = {},
                    onOpenProfile = {},
                    onNomChange = {},
                    onVilleChange = {},
                    onWhatsappChange = {},
                    onDomaineSelect = {},
                    onMetierChange = {},
                    onExperienceSelect = {},
                    onDispoSelect = {},
                    onZoneSelect = { _, _ -> },
                    onZoneAutreChange = {},
                    onPresentationChange = {},
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onOpportuniteChange = {},
                    onSubmitClick = {},
                    currentUserId = "viewer_uid",
                    providersState = StreamUiState.Success(manyProviders)
                )
            }
        }
        composeTestRule.waitForIdle()

        // Initially at the top -> scroll-to-top button should NOT be shown
        composeTestRule.onNodeWithTag("home_scroll_to_top_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("hero_banner_carousel").assertIsDisplayed()

        // Scroll down to providers list
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("provider_card_prov_scroll_4"))
        composeTestRule.waitForIdle()

        // Floating scroll-to-top button MUST now be displayed
        composeTestRule.onNodeWithTag("home_scroll_to_top_button")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        // Returned to the very top
        composeTestRule.onNodeWithTag("hero_banner_carousel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_scroll_to_top_button").assertDoesNotExist()
    }
}
