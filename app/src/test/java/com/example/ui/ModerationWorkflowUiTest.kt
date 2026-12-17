package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.google.firebase.Timestamp
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.DefaultPartnershipFormSchemas
import com.example.data.ModerationStatus
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.PartnershipPayment
import com.example.data.PartnershipPaymentStatus
import com.example.data.PartnershipPaymentType
import com.example.data.PartnershipRequest
import com.example.data.PartnershipRequestStatus
import com.example.data.ProfessionalStudyProfile
import com.example.data.ServiceProvider
import com.example.ui.theme.RelationMgTheme
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp")
class ModerationWorkflowUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun adminScreen_confirmAndAcceptButtonsTransitionToDisabledAlreadyDoneLabels() {
        var reqStatus by mutableStateOf(PartnershipRequestStatus.EN_ATTENTE.firestoreValue)
        var pubModStatus by mutableStateOf(ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue)
        var providerModStatus by mutableStateOf(ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue)
        var boutiqueModStatus by mutableStateOf(ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue)
        var paymentStatus by mutableStateOf(PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue)

        composeTestRule.setContent {
            RelationMgTheme {
                AdminPartnershipsScreen(
                    isAdmin = true,
                    requests = listOf(
                        PartnershipRequest(
                            id = "req1",
                            partnerId = "req1",
                            ownerUid = "u1",
                            companyName = "Agence Alpha",
                            managerName = "Koffi",
                            city = "Abidjan",
                            phone = "0700000001",
                            status = reqStatus
                        )
                    ),
                    privateProfiles = emptyList(),
                    publicProfiles = emptyList(),
                    spaces = emptyList(),
                    publications = listOf(
                        PartnerPublication(
                            id = "pp1",
                            partnerId = "req1",
                            ownerUid = "u1",
                            companyName = "Agence Alpha",
                            title = "Villa Cocody",
                            description = "Grande villa moderne",
                            visibility = if (pubModStatus == ModerationStatus.ACCEPTEE.firestoreValue) "public" else "pending_validation",
                            moderationStatus = pubModStatus
                        )
                    ),
                    payments = listOf(
                        PartnershipPayment(
                            id = "pay1",
                            partnerId = "req1",
                            ownerUid = "u1",
                            companyName = "Agence Alpha",
                            type = PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue,
                            amountCfa = 1000L,
                            status = paymentStatus,
                            waveReference = "WV1234"
                        )
                    ),
                    formConfigs = DefaultPartnershipFormSchemas.allDefaultConfigs(),
                    onBack = {},
                    onDecideRequest = { _, accept, _, _ ->
                        if (accept) reqStatus = PartnershipRequestStatus.ACCEPTEE.firestoreValue
                    },
                    onSetPartnerStatus = { _, _, _ -> },
                    onUpdatePartnerPublicInfo = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTogglePublicationHidden = {},
                    onDeletePublication = {},
                    onConfirmOrRejectPayment = { _, confirm, _ ->
                        if (confirm) paymentStatus = PartnershipPaymentStatus.CONFIRME.firestoreValue
                    },
                    onSaveFormConfig = { _, _, _, _, _ -> },
                    providers = listOf(
                        ServiceProvider(
                            id = "sp1",
                            ownerUid = "u2",
                            nom = "Koné Bakary",
                            domaine = "Bâtiment",
                            metier = "Électricien",
                            ville = "Bouaké",
                            zone = "Centre",
                            presentation = "Travaux électriques complets",
                            visibility = if (providerModStatus == ModerationStatus.ACCEPTEE.firestoreValue) "public" else "pending_validation",
                            moderationStatus = providerModStatus
                        )
                    ),
                    boutiqueListings = listOf(
                        BoutiqueListing(
                            id = "bl1",
                            ownerUid = "u3",
                            ownerName = "Awa",
                            category = BoutiqueCategory.RESIDENCE.firestoreValue,
                            title = "Résidence Soleil",
                            description = "Appartement meublé calme",
                            priceText = "Passage : 10 000 F",
                            visibility = if (boutiqueModStatus == ModerationStatus.ACCEPTEE.firestoreValue) "public" else "pending_validation",
                            moderationStatus = boutiqueModStatus
                        )
                    ),
                    onDecideRequestWithReason = { _, accept, _, _, _, _ ->
                        if (accept) reqStatus = PartnershipRequestStatus.ACCEPTEE.firestoreValue
                    },
                    onDecidePartnerPublication = { _, accept, _, _ ->
                        if (accept) pubModStatus = ModerationStatus.ACCEPTEE.firestoreValue
                    },
                    onDecideProvider = { _, accept, _, _ ->
                        if (accept) providerModStatus = ModerationStatus.ACCEPTEE.firestoreValue
                    },
                    onDecideBoutiqueListing = { _, accept, _, _ ->
                        if (accept) boutiqueModStatus = ModerationStatus.ACCEPTEE.firestoreValue
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Partnership request: ACCEPTER -> DÉJÀ ACCEPTÉ
        composeTestRule.onNodeWithTag("admin_accept_request_req1")
            .performScrollTo()
            .assertIsEnabled()
            .assertTextContains("ACCEPTER")
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_accept_request_req1")
            .assertIsNotEnabled()
            .assertTextContains("DÉJÀ ACCEPTÉ")

        // 2. Unified Publications tab: Partner pub, ServiceProvider, BoutiqueListing
        composeTestRule.onNodeWithTag("admin_tab_publications").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_pub_accept_pp1")
            .performScrollTo()
            .assertIsEnabled()
            .assertTextContains("ACCEPTER")
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_pub_accept_pp1")
            .assertIsNotEnabled()
            .assertTextContains("DÉJÀ ACCEPTÉ")

        composeTestRule.onNodeWithTag("admin_provider_accept_sp1")
            .performScrollTo()
            .assertIsEnabled()
            .assertTextContains("ACCEPTER")
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_provider_accept_sp1")
            .assertIsNotEnabled()
            .assertTextContains("DÉJÀ ACCEPTÉ")

        composeTestRule.onNodeWithTag("admin_boutique_accept_bl1")
            .performScrollTo()
            .assertIsEnabled()
            .assertTextContains("ACCEPTER")
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_boutique_accept_bl1")
            .assertIsNotEnabled()
            .assertTextContains("DÉJÀ ACCEPTÉ")

        // 3. Payments tab: CONFIRMER -> DÉJÀ CONFIRMÉ
        composeTestRule.onNodeWithTag("admin_tab_payments").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_confirm_payment_pay1")
            .performScrollTo()
            .assertIsEnabled()
            .assertTextContains("CONFIRMER")
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_confirm_payment_pay1")
            .assertIsNotEnabled()
            .assertTextContains("DÉJÀ CONFIRMÉ")
    }

    @Test
    fun adminScreen_refusalDialogRequiresMessageAndSendsStructuredReason() {
        var refusedProviderId = ""
        var refusedReason = ""
        var refusedMessage = ""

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
                    formConfigs = DefaultPartnershipFormSchemas.allDefaultConfigs(),
                    onBack = {},
                    onDecideRequest = { _, _, _, _ -> },
                    onSetPartnerStatus = { _, _, _ -> },
                    onUpdatePartnerPublicInfo = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTogglePublicationHidden = {},
                    onDeletePublication = {},
                    onConfirmOrRejectPayment = { _, _, _ -> },
                    onSaveFormConfig = { _, _, _, _, _ -> },
                    providers = listOf(
                        ServiceProvider(
                            id = "sp_ref",
                            ownerUid = "u2",
                            nom = "Yao Paul",
                            domaine = "Transport",
                            metier = "Chauffeur",
                            ville = "Abidjan",
                            zone = "Plateau",
                            visibility = "pending_validation",
                            moderationStatus = ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue
                        )
                    ),
                    onDecideProvider = { id, accept, reason, msg ->
                        if (!accept) {
                            refusedProviderId = id
                            refusedReason = reason
                            refusedMessage = msg
                        }
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_tab_publications").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_provider_reject_sp_ref").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_refusal_dialog").assertIsDisplayed()
        // Clicking send with empty explanation keeps dialog open and shows error
        composeTestRule.onNodeWithTag("moderation_refusal_send_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_refusal_dialog").assertIsDisplayed()

        // Select second preset chip and enter explanation message
        composeTestRule.onNodeWithTag("refusal_preset_chip_1").performClick()
        composeTestRule.onNodeWithTag("moderation_refusal_message_input")
            .performTextInput("Ajoutez deux photos plus nettes de votre activité.")
        composeTestRule.onNodeWithTag("moderation_refusal_send_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("sp_ref", refusedProviderId)
        assertTrue(refusedReason.isNotBlank())
        assertEquals("Ajoutez deux photos plus nettes de votre activité.", refusedMessage)
    }

    @Test
    fun apercuAndHome_displayRefusalFeedbackAndTriggerPrefilledResubmit() {
        var retriedProvider: ServiceProvider? = null
        val refusedProvider = ServiceProvider(
            id = "prov1",
            ownerUid = "u1",
            nom = "Diallo Moussa",
            domaine = "Informatique",
            metier = "Développeur",
            ville = "Abidjan",
            zone = "Cocody",
            visibility = "rejected",
            moderationStatus = ModerationStatus.REFUSEE.firestoreValue,
            rejectionReason = "Photos floues",
            rejectionMessage = "Merci de remplacer votre photo principale."
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ApercuScreen(
                    currentUserId = "u1",
                    providersState = StreamUiState.Success(emptyList()),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onToggleOnline = {},
                    onDeleteProvider = {},
                    onSendServiceRequest = { _, _, _ -> },
                    myProviders = listOf(refusedProvider),
                    onResubmitRefusedProvider = { retriedProvider = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("my_provider_mod_prov1_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Motif : Photos floues").assertIsDisplayed()
        composeTestRule.onNodeWithText("Explication : Merci de remplacer votre photo principale.").assertIsDisplayed()

        composeTestRule.onNodeWithTag("my_provider_mod_prov1_retry_button")
            .performScrollTo()
            .performClick()
        assertEquals("prov1", retriedProvider?.id)
    }

    @Test
    fun homeAndBoutiqueForm_showResubmitBannerWhenEditingRefusedSubmission() {
        var cancelledProviderEdit = false
        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
                    uiState = FormUiState(
                        editingProviderId = "prov1",
                        nom = "Diallo Moussa",
                        ville = "Abidjan",
                        whatsapp = "0506616396"
                    ),
                    unreadCount = 0,
                    scrollRequests = emptyFlow(),
                    onNavigateToApercu = {},
                    onNavigateToInbox = {},
                    onNavigateToBoutique = {},
                    onNavigateToPartnersDirectory = {},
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
                    onCancelEditRefusedProvider = { cancelledProviderEdit = true },
                    onSubmitClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("resubmit_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("resubmit_cancel_button").performScrollTo().performClick()
        assertTrue(cancelledProviderEdit)
    }

    @Test
    fun boutiqueScreen_showsNonPublicListingsAndRetriesRefusedItem() {
        var retriedListing: BoutiqueListing? = null
        val pendingListing = BoutiqueListing(
            id = "b_pend",
            ownerUid = "u1",
            category = BoutiqueCategory.HOTEL.firestoreValue,
            title = "Hôtel Lagune",
            priceText = "Journée : 25 000 F",
            visibility = "pending_validation",
            moderationStatus = ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue
        )
        val refusedListing = BoutiqueListing(
            id = "b_ref",
            ownerUid = "u1",
            category = BoutiqueCategory.RESTAURANT.firestoreValue,
            title = "Maquis Saveur",
            priceText = "Plats dès 2 000 F",
            visibility = "rejected",
            moderationStatus = ModerationStatus.REFUSEE.firestoreValue,
            rejectionReason = "Description insuffisante",
            rejectionMessage = "Précisez vos horaires et tarifs."
        )

        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueScreen(
                    currentUserId = "u1",
                    selectedSelectorCategory = BoutiqueCategory.RESIDENCE,
                    listingsState = StreamUiState.Success(emptyList()),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onSelectorCategoryChange = {},
                    onProceedToForm = {},
                    onDeleteListing = {},
                    onSendMessageToOwner = { _, _, _ -> },
                    onCallOwner = {},
                    onOpenWhatsapp = {},
                    myListings = listOf(pendingListing, refusedListing),
                    onResubmitRefusedListing = { retriedListing = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("my_boutique_mod_b_pend_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("my_boutique_mod_b_ref_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Motif : Description insuffisante").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("my_boutique_mod_b_ref_retry_button")
            .performScrollTo()
            .performClick()
        assertEquals("b_ref", retriedListing?.id)
    }

    @Test
    fun partnerScreensAndSpace_displayRefusalReasonAndOpenPrefilledEdit() {
        var retriedRequestId = ""
        val rejectedReq = PartnershipRequest(
            id = "p_rej",
            partnerId = "p_rej",
            ownerUid = "u1",
            activityType = PartnerActivityType.AGENCE_IMMOBILIERE.firestoreValue,
            companyName = "Immo Avenir",
            city = "Abidjan",
            status = PartnershipRequestStatus.REFUSEE.firestoreValue,
            rejectionReason = "Coordonnées invalides",
            rejectionMessage = "Vérifiez le numéro WhatsApp de l'agence."
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnershipWelcomeScreen(
                    selectedActivityType = PartnerActivityType.AGENCE_IMMOBILIERE,
                    myRequests = listOf(rejectedReq),
                    mySpaces = emptyList(),
                    onSelectActivityType = {},
                    onNextClick = {},
                    onOpenMyPartnerSpace = {},
                    onOpenPartnersDirectory = {},
                    onBack = {},
                    onResubmitRefusedRequest = { req, _, _, _ -> retriedRequestId = req.partnerId }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partnership_my_request_p_rej").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Motif : Coordonnées invalides").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partnership_retry_request_p_rej").performScrollTo().performClick()
        assertEquals("p_rej", retriedRequestId)
    }

    @Test
    fun partnerSpace_switchesToResubmitBannerWhenRetryingRefusedPublication() {
        var pState by mutableStateOf(PartnershipUiState())
        val partner = PartnerPublicProfile(
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Auto Plus",
            city = "Abidjan",
            publicPhone = "0506616396",
            activityType = PartnerActivityType.AGENCE_AUTOMOBILE.firestoreValue,
            spaceEnabled = true,
            publicActive = true
        )
        val space = PartnerSpace(
            id = "p1",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Auto Plus",
            spaceEnabled = true
        )
        val rejectedPub = PartnerPublication(
            id = "pub_rej",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Auto Plus",
            title = "SUV 4x4 Occasion",
            description = "Véhicule révisé",
            visibility = "rejected",
            moderationStatus = ModerationStatus.REFUSEE.firestoreValue,
            rejectionReason = "Informations incomplètes",
            rejectionMessage = "Indiquez le kilométrage et l'année."
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerSpaceScreen(
                    partner = partner,
                    partnerSpace = space,
                    uiState = pState,
                    myPublications = listOf(rejectedPub),
                    myPayments = emptyList(),
                    onBack = {},
                    onCategoryChange = {},
                    onTitleChange = {},
                    onDescriptionChange = {},
                    onHasPriceChange = {},
                    onPriceChange = {},
                    onCityChange = {},
                    onPhoneChange = {},
                    onExtraDetailChange = { _, _ -> },
                    onPickPhotosClick = {},
                    onRemoveNewPhoto = {},
                    onRemoveExistingPhoto = {},
                    onSubmitOrEditClick = { _, _ -> },
                    onCancelEditClick = {},
                    onEditPublication = {},
                    onDeletePublication = {},
                    onResumePendingPayment = {},
                    onResubmitRejectedPublication = { pub ->
                        pState = pState.copy(
                            editingPublicationId = pub.id,
                            isResubmittingRejectedPub = true,
                            pubTitle = pub.title
                        )
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Mes posts (1)").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_my_pub_card_pub_rej").assertIsDisplayed()
        composeTestRule.onNodeWithText("Motif : Informations incomplètes").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_pub_retry_pub_rej").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("resubmit_banner").assertIsDisplayed()
    }

    @Test
    fun adminScreen_ordersNewestPendingFirstAcrossSections_andShowsThenHidesGreenDots() {
        var reqStatus by mutableStateOf(PartnershipRequestStatus.EN_ATTENTE.firestoreValue)
        var boutiqueStatus by mutableStateOf(ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue)
        var paymentStatus by mutableStateOf(PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue)

        composeTestRule.setContent {
            RelationMgTheme {
                AdminPartnershipsScreen(
                    isAdmin = true,
                    requests = listOf(
                        PartnershipRequest(
                            id = "req_old_acc",
                            partnerId = "req_old_acc",
                            ownerUid = "u1",
                            companyName = "Ancien Accepté",
                            managerName = "A",
                            status = PartnershipRequestStatus.ACCEPTEE.firestoreValue,
                            createdAt = Timestamp(1000L, 0),
                            updatedAt = Timestamp(1000L, 0)
                        ),
                        PartnershipRequest(
                            id = "req_old_pend",
                            partnerId = "req_old_pend",
                            ownerUid = "u2",
                            companyName = "Ancien En Attente",
                            managerName = "B",
                            status = PartnershipRequestStatus.EN_ATTENTE.firestoreValue,
                            createdAt = Timestamp(2000L, 0),
                            updatedAt = Timestamp(2000L, 0)
                        ),
                        PartnershipRequest(
                            id = "req_new_pend",
                            partnerId = "req_new_pend",
                            ownerUid = "u3",
                            companyName = "Nouvelle Demande",
                            managerName = "C",
                            status = reqStatus,
                            createdAt = Timestamp(5000L, 0),
                            updatedAt = Timestamp(5000L, 0)
                        )
                    ).filter {
                        // Allow clearing all pending by treating req_old_pend as accepted in this test only after req_new_pend is decided?
                        // Better: keep req_old_pend also controlled by reqStatus so accepting removes ALL pending in Demandes.
                        true
                    }.map {
                        if (it.partnerId == "req_old_pend" && reqStatus == PartnershipRequestStatus.ACCEPTEE.firestoreValue) {
                            it.copy(status = PartnershipRequestStatus.ACCEPTEE.firestoreValue)
                        } else it
                    },
                    privateProfiles = emptyList(),
                    publicProfiles = emptyList(),
                    spaces = emptyList(),
                    publications = listOf(
                        PartnerPublication(
                            id = "pp_old",
                            partnerId = "p1",
                            ownerUid = "u1",
                            companyName = "Agence Alpha",
                            title = "Vieux Post Partenaire",
                            description = "Ancien",
                            visibility = "public",
                            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
                            createdAt = Timestamp(1000L, 0),
                            updatedAt = Timestamp(1000L, 0)
                        )
                    ),
                    payments = listOf(
                        PartnershipPayment(
                            id = "pay_old",
                            partnerId = "p1",
                            ownerUid = "u1",
                            companyName = "Ancien Paiement",
                            amountCfa = 150L,
                            status = PartnershipPaymentStatus.CONFIRME.firestoreValue,
                            createdAt = Timestamp(1000L, 0),
                            updatedAt = Timestamp(1000L, 0)
                        ),
                        PartnershipPayment(
                            id = "pay_new",
                            partnerId = "p2",
                            ownerUid = "u2",
                            companyName = "Nouveau Paiement",
                            amountCfa = 1290L,
                            status = paymentStatus,
                            createdAt = Timestamp(6000L, 0),
                            updatedAt = Timestamp(6000L, 0)
                        )
                    ),
                    formConfigs = DefaultPartnershipFormSchemas.allDefaultConfigs(),
                    onBack = {},
                    onDecideRequest = { _, accept, _, _ ->
                        if (accept) reqStatus = PartnershipRequestStatus.ACCEPTEE.firestoreValue
                    },
                    onSetPartnerStatus = { _, _, _ -> },
                    onUpdatePartnerPublicInfo = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTogglePublicationHidden = {},
                    onDeletePublication = {},
                    onConfirmOrRejectPayment = { _, confirm, _ ->
                        if (confirm) paymentStatus = PartnershipPaymentStatus.CONFIRME.firestoreValue
                    },
                    onSaveFormConfig = { _, _, _, _, _ -> },
                    providers = listOf(
                        ServiceProvider(
                            id = "sp_mid",
                            ownerUid = "u2",
                            nom = "Koné Bakary",
                            domaine = "Bâtiment",
                            metier = "Maçon",
                            ville = "Abidjan",
                            zone = "Centre",
                            presentation = "Expérimenté",
                            visibility = if (boutiqueStatus == ModerationStatus.ACCEPTEE.firestoreValue) "public" else "pending_validation",
                            moderationStatus = boutiqueStatus,
                            createdAt = Timestamp(4000L, 0),
                            updatedAt = Timestamp(4000L, 0)
                        )
                    ),
                    boutiqueListings = listOf(
                        BoutiqueListing(
                            id = "bl_newest",
                            ownerUid = "u3",
                            ownerName = "Awa",
                            category = BoutiqueCategory.VENTE.firestoreValue,
                            title = "Nouvelle Annonce Boutique",
                            description = "Tout neuf",
                            priceText = "5 000 F",
                            visibility = if (boutiqueStatus == ModerationStatus.ACCEPTEE.firestoreValue) "public" else "pending_validation",
                            moderationStatus = boutiqueStatus,
                            createdAt = Timestamp(8000L, 0),
                            updatedAt = Timestamp(8000L, 0)
                        )
                    ),
                    onDecideRequestWithReason = { _, accept, _, _, _, _ ->
                        if (accept) reqStatus = PartnershipRequestStatus.ACCEPTEE.firestoreValue
                    },
                    onDecideBoutiqueListing = { _, accept, _, _ ->
                        if (accept) boutiqueStatus = ModerationStatus.ACCEPTEE.firestoreValue
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Green dots present on Demandes, Publications, Paiements tabs initially
        composeTestRule.onNodeWithTag("admin_tab_requests_pending_dot", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_tab_publications_pending_dot", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_tab_payments_pending_dot", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_requests_pending_chip_dot", useUnmergedTree = true)
            .assertIsDisplayed()

        // Demandes ordering: newest pending at top above older pending & older accepted
        val newReqTop = composeTestRule.onNodeWithTag("admin_request_card_req_new_pend").getBoundsInRoot().top
        val oldPendReqTop = composeTestRule.onNodeWithTag("admin_request_card_req_old_pend").getBoundsInRoot().top
        assertTrue(newReqTop < oldPendReqTop)

        // Accept pending requests -> Demandes green dots disappear
        composeTestRule.onNodeWithTag("admin_accept_request_req_new_pend").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_tab_requests_pending_dot", useUnmergedTree = true)
            .assertDoesNotExist()
        composeTestRule.onNodeWithTag("admin_requests_pending_chip_dot", useUnmergedTree = true)
            .assertDoesNotExist()

        // Publications tab: Boutique newest (8000s) MUST appear ABOVE ServiceProvider (4000s) and PartnerPub (1000s)
        composeTestRule.onNodeWithTag("admin_tab_publications").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_pub_cat_all_pending_dot", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_pub_cat_boutique_pending_dot", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_pub_status_pending_dot", useUnmergedTree = true)
            .assertIsDisplayed()

        val newestBoutiqueTop = composeTestRule.onNodeWithTag("admin_boutique_card_bl_newest").getBoundsInRoot().top
        val midProviderTop = composeTestRule.onNodeWithTag("admin_provider_card_sp_mid").getBoundsInRoot().top
        assertTrue(newestBoutiqueTop < midProviderTop)

        // Accept pending -> Publications green dots disappear
        composeTestRule.onNodeWithTag("admin_boutique_accept_bl_newest").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_tab_publications_pending_dot", useUnmergedTree = true)
            .assertDoesNotExist()
        composeTestRule.onNodeWithTag("admin_pub_status_pending_dot", useUnmergedTree = true)
            .assertDoesNotExist()

        // Payments tab: newest EN_ATTENTE_WAVE appears above old CONFIRME, dot disappears after confirm
        composeTestRule.onNodeWithTag("admin_tab_payments").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_payments_pending_chip_dot", useUnmergedTree = true)
            .assertIsDisplayed()
        val newPayTop = composeTestRule.onNodeWithTag("admin_payment_card_pay_new").getBoundsInRoot().top
        val oldPayTop = composeTestRule.onNodeWithTag("admin_payment_card_pay_old").getBoundsInRoot().top
        assertTrue(newPayTop < oldPayTop)

        composeTestRule.onNodeWithTag("admin_confirm_payment_pay_new").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_tab_payments_pending_dot", useUnmergedTree = true)
            .assertDoesNotExist()
        composeTestRule.onNodeWithTag("admin_payments_pending_chip_dot", useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test
    fun profileDrawer_adminButtonShowsGreenDotOnlyWhenPendingItemsExist() {
        var pendingCount by mutableStateOf(2)

        composeTestRule.setContent {
            RelationMgTheme {
                RelationProfileDrawerContent(
                    uiState = FormUiState(nom = "Admin Test", ville = "Abidjan", whatsapp = "0700000000"),
                    userEmail = "admin@example.com",
                    isAdmin = true,
                    adminPendingCount = pendingCount,
                    onTakeSelfieClick = {},
                    onOpenSecuritySetup = {},
                    onOpenDisableSecurity = {},
                    onOpenIdentityVerification = {},
                    onSignOutClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_admin_partnerships_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_admin_pending_dot", useUnmergedTree = true).assertIsDisplayed()

        pendingCount = 0
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_admin_pending_dot", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun adminScreen_walletAutoAcceptedPublicationsShowDisabledAlreadyAcceptedAndNoPendingDots() {
        composeTestRule.setContent {
            RelationMgTheme {
                AdminPartnershipsScreen(
                    isAdmin = true,
                    requests = emptyList(),
                    privateProfiles = emptyList(),
                    publicProfiles = emptyList(),
                    spaces = emptyList(),
                    publications = listOf(
                        PartnerPublication(
                            id = "pp_wallet",
                            partnerId = "partner_w",
                            ownerUid = "u1",
                            companyName = "Partenaire Portefeuille",
                            title = "Offre auto-validée",
                            description = "Payée par portefeuille.",
                            visibility = "public",
                            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
                            validatedBy = "AUTO_WALLET",
                            paymentId = "pay_wallet_pub",
                            paymentStatus = PartnershipPaymentStatus.CONFIRME.firestoreValue
                        )
                    ),
                    payments = listOf(
                        PartnershipPayment(
                            id = "pay_wallet_pub",
                            partnerId = "partner_w",
                            ownerUid = "u1",
                            companyName = "Partenaire Portefeuille",
                            type = PartnershipPaymentType.PUBLICATION_PARTENAIRE.firestoreValue,
                            publicationId = "pp_wallet",
                            amountCfa = 150L,
                            status = PartnershipPaymentStatus.CONFIRME.firestoreValue,
                            waveReference = "WALLET-partner_w",
                            confirmedBy = "u1"
                        )
                    ),
                    formConfigs = DefaultPartnershipFormSchemas.allDefaultConfigs(),
                    onBack = {},
                    onDecideRequest = { _, _, _, _ -> },
                    onSetPartnerStatus = { _, _, _ -> },
                    onUpdatePartnerPublicInfo = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTogglePublicationHidden = {},
                    onDeletePublication = {},
                    onConfirmOrRejectPayment = { _, _, _ -> },
                    onSaveFormConfig = { _, _, _, _, _ -> },
                    providers = listOf(
                        ServiceProvider(
                            id = "sp_wallet",
                            ownerUid = "u1",
                            nom = "Prestataire Portefeuille",
                            domaine = "Services",
                            metier = "Consultant",
                            ville = "Abidjan",
                            zone = "Plateau",
                            visibility = "public",
                            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
                            validatedBy = "AUTO_WALLET",
                            walletDebitTxId = "paydebit_sp_1"
                        )
                    ),
                    boutiqueListings = listOf(
                        BoutiqueListing(
                            id = "bl_wallet",
                            ownerUid = "u1",
                            ownerName = "Partenaire Portefeuille",
                            category = BoutiqueCategory.VENTE.firestoreValue,
                            title = "Produit auto-validé",
                            description = "Publié via portefeuille.",
                            priceText = "15 000 F",
                            visibility = "public",
                            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
                            validatedBy = "AUTO_WALLET",
                            walletDebitTxId = "paydebit_bl_1"
                        )
                    )
                )
            }
        }
        composeTestRule.waitForIdle()

        // No pending green dots on Publications or Payments tabs
        composeTestRule.onNodeWithTag("admin_tab_publications_pending_dot", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("admin_tab_payments_pending_dot", useUnmergedTree = true).assertDoesNotExist()

        // Switch to Publications tab: all three wallet-paid items already show DÉJÀ ACCEPTÉ (disabled)
        composeTestRule.onNodeWithTag("admin_tab_publications").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_pub_status_pending_dot", useUnmergedTree = true).assertDoesNotExist()

        composeTestRule.onNodeWithTag("admin_pub_accept_pp_wallet")
            .performScrollTo()
            .assertIsNotEnabled()
            .assertTextContains("DÉJÀ ACCEPTÉ")
        composeTestRule.onNodeWithTag("admin_provider_accept_sp_wallet")
            .performScrollTo()
            .assertIsNotEnabled()
            .assertTextContains("DÉJÀ ACCEPTÉ")
        composeTestRule.onNodeWithTag("admin_boutique_accept_bl_wallet")
            .performScrollTo()
            .assertIsNotEnabled()
            .assertTextContains("DÉJÀ ACCEPTÉ")

        // Switch to Payments tab: wallet payment already shows DÉJÀ CONFIRMÉ (disabled)
        composeTestRule.onNodeWithTag("admin_tab_payments").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_confirm_payment_pay_wallet_pub")
            .performScrollTo()
            .assertIsNotEnabled()
            .assertTextContains("DÉJÀ CONFIRMÉ")
    }

    @Test
    fun adminScreen_refusedRequestsAndPublications_showDeleteIconRequireConfirmationAndTriggerDelete() {
        var deletedRequestId = ""
        var deletedProviderId = ""
        var deletedStudyId = ""

        composeTestRule.setContent {
            RelationMgTheme {
                AdminPartnershipsScreen(
                    isAdmin = true,
                    requests = listOf(
                        PartnershipRequest(
                            id = "req_rej",
                            partnerId = "req_rej",
                            ownerUid = "u1",
                            companyName = "Agence Refusée",
                            managerName = "Koffi",
                            status = PartnershipRequestStatus.REFUSEE.firestoreValue,
                            rejectionReason = "Dossier incomplet",
                            rejectionMessage = "Ajoutez le RCCM."
                        ),
                        PartnershipRequest(
                            id = "req_acc",
                            partnerId = "req_acc",
                            ownerUid = "u2",
                            companyName = "Agence Acceptée",
                            managerName = "Awa",
                            status = PartnershipRequestStatus.ACCEPTEE.firestoreValue
                        )
                    ),
                    privateProfiles = emptyList(),
                    publicProfiles = emptyList(),
                    spaces = emptyList(),
                    publications = listOf(
                        PartnerPublication(
                            id = "pub_rej",
                            partnerId = "p1",
                            ownerUid = "u1",
                            companyName = "Partner X",
                            title = "Post refusé",
                            description = "Description",
                            visibility = "rejected",
                            moderationStatus = ModerationStatus.REFUSEE.firestoreValue
                        )
                    ),
                    payments = emptyList(),
                    formConfigs = DefaultPartnershipFormSchemas.allDefaultConfigs(),
                    onBack = {},
                    onDecideRequest = { _, _, _, _ -> },
                    onSetPartnerStatus = { _, _, _ -> },
                    onUpdatePartnerPublicInfo = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTogglePublicationHidden = {},
                    onDeletePublication = {},
                    onConfirmOrRejectPayment = { _, _, _ -> },
                    onSaveFormConfig = { _, _, _, _, _ -> },
                    providers = listOf(
                        ServiceProvider(
                            id = "sp_rej",
                            ownerUid = "u1",
                            nom = "Bamba Ali",
                            domaine = "Services",
                            metier = "Plombier",
                            ville = "Abidjan",
                            zone = "Yopougon",
                            visibility = "rejected",
                            moderationStatus = ModerationStatus.REFUSEE.firestoreValue
                        ),
                        ServiceProvider(
                            id = "sp_acc",
                            ownerUid = "u2",
                            nom = "Touré Paul",
                            domaine = "Services",
                            metier = "Menuisier",
                            ville = "Abidjan",
                            zone = "Cocody",
                            visibility = "public",
                            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue
                        )
                    ),
                    boutiqueListings = listOf(
                        BoutiqueListing(
                            id = "bl_rej",
                            ownerUid = "u1",
                            ownerName = "Amina",
                            category = BoutiqueCategory.VENTE.firestoreValue,
                            title = "Produit refusé",
                            description = "Test",
                            visibility = "rejected",
                            moderationStatus = ModerationStatus.REFUSEE.firestoreValue
                        )
                    ),
                    professionalStudies = listOf(
                        ProfessionalStudyProfile(
                            id = "st_rej",
                            ownerUid = "u1",
                            fullName = "N'Guessan Yao",
                            studyField = "Informatique",
                            institution = "INP-HB",
                            educationLevel = "Master",
                            specialty = "Réseaux",
                            visibility = "rejected",
                            moderationStatus = ModerationStatus.REFUSEE.firestoreValue
                        )
                    ),
                    onDeleteProvider = { deletedProviderId = it },
                    onDeleteProfessionalStudy = { deletedStudyId = it },
                    onDeleteRequest = { deletedRequestId = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Demandes tab: delete icon on both REFUSEE and ACCEPTEE requests
        composeTestRule.onNodeWithTag("admin_delete_request_req_rej").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_delete_request_req_acc").performScrollTo().assertIsDisplayed()

        // Cancel does not delete
        composeTestRule.onNodeWithTag("admin_delete_request_req_rej").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_delete_request_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_delete_request_cancel_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("", deletedRequestId)

        // Confirm deletes permanently
        composeTestRule.onNodeWithTag("admin_delete_request_req_rej").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_delete_request_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("req_rej", deletedRequestId)

        // Publications tab: delete icons on refused and validated items, with confirmation dialog
        composeTestRule.onNodeWithTag("admin_tab_publications").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_pub_refused_delete_icon_pub_rej").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_provider_refused_delete_icon_sp_rej").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_provider_refused_delete_icon_sp_acc").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_boutique_refused_delete_icon_bl_rej").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_study_refused_delete_icon_st_rej").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("admin_provider_refused_delete_icon_sp_rej").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_delete_publication_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_delete_publication_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("sp_rej", deletedProviderId)

        composeTestRule.onNodeWithTag("admin_study_refused_delete_icon_st_rej").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_delete_publication_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("st_rej", deletedStudyId)
    }

    @Test
    fun userRefusedPartnershipRequest_supportsDeleteWithConfirmationAndPreservesResubmit() {
        var deletedReqId = ""
        var retriedReqId = ""
        val rejectedReq = PartnershipRequest(
            id = "p_rej_user",
            partnerId = "p_rej_user",
            ownerUid = "u1",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Entreprise Test",
            city = "Abidjan",
            status = PartnershipRequestStatus.REFUSEE.firestoreValue,
            rejectionReason = "Pièce illisible",
            rejectionMessage = "Téléversez un nouveau logo."
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnershipWelcomeScreen(
                    selectedActivityType = PartnerActivityType.ENTREPRISE,
                    myRequests = listOf(rejectedReq),
                    mySpaces = emptyList(),
                    onSelectActivityType = {},
                    onNextClick = {},
                    onOpenMyPartnerSpace = {},
                    onOpenPartnersDirectory = {},
                    onBack = {},
                    onResubmitRefusedRequest = { req, _, _, _ -> retriedReqId = req.partnerId },
                    onDeleteRefusedRequest = { deletedReqId = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partnership_retry_request_p_rej_user").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("partnership_delete_request_p_rej_user").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partnership_delete_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partnership_delete_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("p_rej_user", deletedReqId)
        assertEquals("", retriedReqId)
    }

    @Test
    fun userRefusedModerationCardAndPartnerPub_showDeleteIconWithConfirmation() {
        var deletedPartnerPubId = ""
        var cardDeleteClicked = false
        val partner = PartnerPublicProfile(
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Auto Plus",
            city = "Abidjan",
            publicPhone = "0506616396",
            activityType = PartnerActivityType.AGENCE_AUTOMOBILE.firestoreValue,
            spaceEnabled = true,
            publicActive = true
        )
        val space = PartnerSpace(
            id = "p1",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Auto Plus",
            spaceEnabled = true
        )
        val rejectedPub = PartnerPublication(
            id = "pub_rej_del",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Auto Plus",
            title = "Berline Refusée",
            description = "À corriger",
            visibility = "rejected",
            moderationStatus = ModerationStatus.REFUSEE.firestoreValue,
            rejectionReason = "Photos floues"
        )

        composeTestRule.setContent {
            RelationMgTheme {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.UserModerationStatusCard(
                        title = "Mon Profil Refusé",
                        subtitle = "Abidjan",
                        moderationStatus = ModerationStatus.REFUSEE,
                        rejectionReason = "Profil incomplet",
                        rejectionMessage = "Ajoutez une description.",
                        onRetryClick = {},
                        onDeleteClick = { cardDeleteClicked = true },
                        testTagPrefix = "test_refused_card"
                    )
                    PartnerSpaceScreen(
                        partner = partner,
                        partnerSpace = space,
                        uiState = PartnershipUiState(),
                        myPublications = listOf(rejectedPub),
                        myPayments = emptyList(),
                        onBack = {},
                        onCategoryChange = {},
                        onTitleChange = {},
                        onDescriptionChange = {},
                        onHasPriceChange = {},
                        onPriceChange = {},
                        onCityChange = {},
                        onPhoneChange = {},
                        onExtraDetailChange = { _, _ -> },
                        onPickPhotosClick = {},
                        onRemoveNewPhoto = {},
                        onRemoveExistingPhoto = {},
                        onSubmitOrEditClick = { _, _ -> },
                        onCancelEditClick = {},
                        onEditPublication = {},
                        onDeletePublication = { deletedPartnerPubId = it },
                        onResumePendingPayment = {},
                        onResubmitRejectedPublication = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("test_refused_card_delete_icon").performClick()
        assertTrue(cardDeleteClicked)
        composeTestRule.onNodeWithTag("test_refused_card_retry_button").assertIsDisplayed()

        composeTestRule.onNodeWithText("Mes posts (1)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_pub_delete_icon_pub_rej_del").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_pub_delete_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_pub_delete_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("pub_rej_del", deletedPartnerPubId)
    }
}
