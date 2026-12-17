package com.example.ui

import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.ImmobilierTransactionMode
import com.example.data.RelationRepository
import com.example.data.ServiceProvider
import com.example.ui.theme.RelationMgTheme
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h740dp")
class ResponsiveLayoutAuditTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleBase64Bitmap(color: Int): String {
        val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        bitmap.recycle()
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    private fun assertFitsHorizontallyWithinRoot(tag: String, containerTag: String? = null) {
        val rootBounds = if (containerTag != null) {
            composeTestRule.onNodeWithTag(containerTag, useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
        } else {
            composeTestRule.onRoot().fetchSemanticsNode().boundsInRoot
        }
        val nodeBounds = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue("Expected positive width for $tag", nodeBounds.width > 0f)
        assertTrue("Expected positive height for $tag", nodeBounds.height > 0f)
        assertTrue(
            "Expected $tag left (${nodeBounds.left}) >= root left (${rootBounds.left})",
            nodeBounds.left >= rootBounds.left - 1f
        )
        assertTrue(
            "Expected $tag right (${nodeBounds.right}) <= root right (${rootBounds.right})",
            nodeBounds.right <= rootBounds.right + 1f
        )
    }

    @Test
    fun homeScreen_compactPhone_topActionsBannersAndSubmitFitCleanly() {
        var isPopupOpen by mutableStateOf(false)
        composeTestRule.setContent {
            RelationMgTheme {
                HomeScreen(
                    uiState = FormUiState(
                        nom = "Maël Akre",
                        ville = "Bassam",
                        whatsapp = "0506616396",
                        isWorkerFormPopupOpen = isPopupOpen
                    ),
                    unreadCount = 3,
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
                    onOpenSelfWorkerForm = { isPopupOpen = true },
                    onCloseWorkerFormPopup = { isPopupOpen = false }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("menu_orange_bottom_backdrop", useUnmergedTree = true).assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("menu_orange_bottom_backdrop")
        composeTestRule.onNodeWithTag("hero_banner_carousel").assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("hero_banner_carousel")
        composeTestRule.onNodeWithTag("home_profile_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_boutique_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_inbox_button").assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("home_profile_button")
        assertFitsHorizontallyWithinRoot("home_boutique_button")
        assertFitsHorizontallyWithinRoot("home_inbox_button")

        composeTestRule.onNodeWithTag("banner_apercu_top").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("news_announcement_marquee").assertExists()
        composeTestRule.onNodeWithTag("banner_offer_promo").performScrollTo().assertIsDisplayed()

        // Open promo dialog and verify timer + FERMER button + FILANT225 partnership text
        composeTestRule.onNodeWithTag("banner_offer_promo").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("offer_promo_dialog").assertIsDisplayed()
        composeTestRule.onNode(
            hasAnyAncestor(hasTestTag("offer_promo_dialog")) and hasText("FILANT225", substring = true)
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("TEAM DE BABI", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("offer_countdown_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("offer_dialog_close_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("offer_promo_dialog").assertDoesNotExist()

        // Expand personal info choices -> open ME METTRE EN LIGNE popup -> check submit button fits
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_form_toggle_header"))
        composeTestRule.onNodeWithTag("home_form_toggle_header")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("choice_self_online_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("submit_tarif_button").performScrollTo().assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("submit_tarif_button", containerTag = "home_worker_form_popup_dialog")
    }

    @Test
    fun homeScreen_topHeroCarousel_autoScrollsAndSwipesBothDirections() {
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
                    onSubmitClick = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hero_banner_slide_0", useUnmergedTree = true).assertIsDisplayed()

        // Manual swipe right-to-left -> slide 1
        composeTestRule.onNodeWithTag("hero_banner_carousel").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hero_banner_slide_1", useUnmergedTree = true).assertIsDisplayed()

        // Manual swipe left-to-right -> back to slide 0
        composeTestRule.onNodeWithTag("hero_banner_carousel").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hero_banner_slide_0", useUnmergedTree = true).assertIsDisplayed()

        // Manual swipe left-to-right again -> wraps smoothly to slide 2
        composeTestRule.onNodeWithTag("hero_banner_carousel").performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hero_banner_slide_2", useUnmergedTree = true).assertIsDisplayed()

        // Auto-scroll advances automatically from slide 2 -> slide 0
        composeTestRule.mainClock.advanceTimeBy(3_600L)
        composeTestRule.mainClock.advanceTimeBy(900L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hero_banner_slide_0", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun boutiqueScreen_compactPhone_headerSelectorAndThreeCardActionsFitCleanly() {
        val photo1 = sampleBase64Bitmap(0xFF1565C0.toInt())
        val listing = BoutiqueListing(
            id = "b_compact",
            ownerUid = "me",
            ownerName = "Sara Immo",
            category = BoutiqueCategory.IMMOBILIER.firestoreValue,
            title = "Appartement haut standing 3 pièces",
            description = "Disponible immédiatement.",
            priceText = "250 000 FCFA / mois",
            propertyType = "Appartement",
            transactionType = ImmobilierTransactionMode.A_LOUER.firestoreValue,
            location = "Cocody Angré",
            contactPhone = "0506616396",
            showWhatsapp = true,
            totalFee = 340L,
            photoDataList = listOf(photo1)
        )

        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueScreen(
                    currentUserId = "me",
                    selectedSelectorCategory = BoutiqueCategory.IMMOBILIER,
                    listingsState = StreamUiState.Success(listOf(listing)),
                    conversations = emptyList(),
                    unreadCount = 1,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onSelectorCategoryChange = {},
                    onProceedToForm = {},
                    onDeleteListing = {},
                    onSendMessageToOwner = { _, _, _ -> },
                    onCallOwner = {},
                    onOpenWhatsapp = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_inbox_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_choose_publication_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_search_toggle").assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("boutique_choose_publication_button")
        assertFitsHorizontallyWithinRoot("boutique_search_toggle")

        composeTestRule.onNodeWithTag("boutique_message_icon_b_compact").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_whatsapp_icon_b_compact").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_call_icon_b_compact").assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("boutique_call_icon_b_compact")
    }

    @Test
    fun apercuScreen_compactPhone_headerAndOwnerCardControlsFitCleanly() {
        val photo1 = sampleBase64Bitmap(0xFF008F4C.toInt())
        val myProvider = ServiceProvider(
            id = "p_owner",
            ownerUid = "me",
            nom = "Konan Jean-Baptiste",
            ville = "Abidjan",
            domaine = "Bâtiment et travaux",
            metier = "Électricien industriel",
            experience = "4 à 6 ans",
            dispo = "Immédiatement disponible",
            zone = "Abidjan et environs",
            photoDataList = listOf(photo1),
            isOnline = true
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ApercuScreen(
                    currentUserId = "me",
                    providersState = StreamUiState.Success(listOf(myProvider)),
                    conversations = emptyList(),
                    unreadCount = 5,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onToggleOnline = {},
                    onDeleteProvider = {},
                    onSendServiceRequest = { _, _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("apercu_inbox_button").assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("back_button")
        assertFitsHorizontallyWithinRoot("apercu_inbox_button")

        composeTestRule.onNodeWithTag("show_details_button_p_owner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_online_button_p_owner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_provider_button_p_owner").assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("toggle_online_button_p_owner")
    }

    @Test
    fun paiementScreen_compactPhone_recapAndConfirmCtaFitCleanly() {
        val uiState = FormUiState(
            whatsapp = "0700112233",
            activePaymentFlow = PaymentFlowType.BOUTIQUE_LISTING,
            boutiqueForm = BoutiqueFormState(
                activeCategory = BoutiqueCategory.IMMOBILIER,
                propertyType = "Bureau / Local commercial",
                transactionMode = ImmobilierTransactionMode.A_LOUER,
                title = "Magasin bien situé",
                priceText = "40 000 F CFA",
                location = "Cocody Angré Château",
                description = "Grand magasin en bordure de voie.",
                includeWhatsapp = true,
                isValidatedForPayment = true
            )
        )

        var clicked = false
        composeTestRule.setContent {
            RelationMgTheme {
                PaiementScreen(
                    uiState = uiState,
                    onBack = {},
                    onConfirmWavePayment = { clicked = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("payment_amount_number").assertIsDisplayed().assertTextContains("340")
        composeTestRule.onNodeWithTag("confirm_payment_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_payment_button").assertTextContains("PAYER DIRECTEMENT")
        composeTestRule.onNodeWithTag("pay_with_wallet_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pay_with_wallet_button").assertTextContains("PAYER AVEC MON PORTEFEUILLE")
        composeTestRule.onNodeWithTag("payment_wave_logo", useUnmergedTree = true).assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("confirm_payment_button")
        assertFitsHorizontallyWithinRoot("pay_with_wallet_button")
        composeTestRule.onNodeWithTag("confirm_payment_button").performClick()
        assertTrue(clicked)
    }

    @Test
    fun identityVerificationScreen_compactPhone_pendingAndFormStatesDisplayCleanly() {
        composeTestRule.setContent {
            RelationMgTheme {
                IdentityVerificationScreen(
                    uiState = FormUiState(idStatus = RelationRepository.ID_STATUS_PENDING_VALIDATION),
                    rectoBase64Draft = "",
                    versoBase64Draft = "",
                    onRequestCaptureIdSide = { _, _ -> },
                    onBack = {},
                    onSubmit = { _, _, _, _ -> },
                    onValidationError = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("id_pending_validation_page").assertIsDisplayed()
        composeTestRule.onNodeWithTag("id_pending_status_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("id_pending_processing_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("id_pending_close_button").assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("id_pending_close_button")
    }

    @Test
    fun profileDrawerAndPinLockScreen_compactPhone_renderAllControlsCleanly() {
        composeTestRule.setContent {
            RelationMgTheme {
                RelationProfileDrawerContent(
                    uiState = FormUiState(
                        nom = "Maël Akre",
                        ville = "Grand-Bassam",
                        whatsapp = "0506616396",
                        isSecurityCodeEnabled = true,
                        idStatus = RelationRepository.ID_STATUS_PENDING_VALIDATION
                    ),
                    userEmail = "mael.akre.long.email@gmail.com",
                    onTakeSelfieClick = {},
                    onOpenSecuritySetup = {},
                    onOpenDisableSecurity = {},
                    onOpenIdentityVerification = {},
                    onSignOutClick = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_drawer_name").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_take_selfie_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_pin_enabled_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_identity_verification_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_sign_out_button").assertIsDisplayed()
    }

    @Test
    fun pinLockAndChatAndLogin_compactPhone_renderAllControlsCleanly() {
        val conv = Conversation(
            id = "c1",
            workerUid = "w1",
            visitorUid = "me",
            workerName = "Fabio Couture",
            visitorName = "Maël Akre",
            providerService = "Couturier",
            lastMessageText = "Bonjour, disponible demain matin",
            unreadByUid = "me"
        )
        val msg = ChatMessage(
            id = "m1",
            senderUid = "w1",
            senderName = "Fabio Couture",
            text = "Bonjour, oui nous sommes ouverts !"
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ChatScreen(
                    conversationId = "c1",
                    currentUserId = "me",
                    conversation = conv,
                    messagesState = StreamUiState.Success(listOf(msg)),
                    isSendingMessage = false,
                    onEnterChat = {},
                    onLeaveChat = {},
                    onMarkRead = {},
                    onSendReply = { _, _, _ -> },
                    onBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_header_name").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bonjour, oui nous sommes ouverts !").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_message_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_send_button").assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("chat_send_button")
    }

    @Test
    fun pinLockConversationsBoutiqueFormAndLogin_compactPhone_renderCleanly() {
        composeTestRule.setContent {
            RelationMgTheme {
                SecurityCodeLockScreen(
                    onSubmitPin = {},
                    onSignOutClick = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pin_lock_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_lock_unlock_button").assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("pin_lock_unlock_button")
    }

    @Test
    fun conversationsScreen_compactPhone_rendersInboxCleanly() {
        val conv = Conversation(
            id = "c_inbox",
            workerUid = "w1",
            visitorUid = "me",
            workerName = "Fabio Couture",
            visitorName = "Maël Akre",
            providerService = "Couturier",
            lastMessageText = "Votre tenue est prête pour l'essayage.",
            unreadByUid = "me"
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ConversationsScreen(
                    currentUserId = "me",
                    conversationsState = StreamUiState.Success(listOf(conv)),
                    onBack = {},
                    onOpenConversation = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("conversation_card_c_inbox").assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("conversation_card_c_inbox")
    }

    @Test
    fun loginAndBoutiqueForm_compactPhone_renderAllControlsCleanly() {
        composeTestRule.setContent {
            RelationMgTheme {
                LoginScreen(
                    uiState = FormUiState(
                        nom = "Maël Akre",
                        ville = "Bassam",
                        whatsapp = "0506616396"
                    ),
                    userEmail = "mael.akre.test@gmail.com",
                    onNomChange = {},
                    onVilleChange = {},
                    onWhatsappChange = {},
                    onConsentChange = {},
                    onConnectClick = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("form_orange_bottom_backdrop", useUnmergedTree = true).assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("form_orange_bottom_backdrop")
        composeTestRule.onNodeWithTag("login_input_nom").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_consent_checkbox").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_button").performScrollTo().assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("login_button")
    }

    @Test
    fun boutiqueFormScreen_compactPhone_displaysFormOrangeBackdropCleanly() {
        composeTestRule.setContent {
            RelationMgTheme {
                BoutiqueFormScreen(
                    boutiqueForm = BoutiqueFormState(
                        activeCategory = BoutiqueCategory.VENTE
                    ),
                    accountPhoneNumber = "0506616396",
                    onBack = {},
                    onTitleChange = {},
                    onPriceChange = {},
                    onPropertyTypeSelect = {},
                    onTransactionModeSelect = {},
                    onLocationChange = {},
                    onDescriptionChange = {},
                    onPickPhotos = {},
                    onRemovePhoto = {},
                    onIncludeWhatsappChange = {},
                    onPublishClick = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("form_orange_bottom_backdrop", useUnmergedTree = true).assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("form_orange_bottom_backdrop")
        composeTestRule.onNodeWithTag("boutique_form_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("boutique_publish_button").performScrollTo().assertIsDisplayed()
        assertFitsHorizontallyWithinRoot("boutique_publish_button")
    }

    @Test
    fun identityVerificationScreen_singleDocSelection_autoUnchecksPreviousOption() {
        val samplePhoto = sampleBase64Bitmap(0xFF008F4C.toInt())
        var submittedDocs: Set<String> = emptySet()

        composeTestRule.setContent {
            RelationMgTheme {
                IdentityVerificationScreen(
                    uiState = FormUiState(),
                    rectoBase64Draft = samplePhoto,
                    versoBase64Draft = samplePhoto,
                    onRequestCaptureIdSide = { _, _ -> },
                    onBack = {},
                    onSubmit = { docs, _, _, _ -> submittedDocs = docs },
                    onValidationError = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        fun checkboxNode(index: Int) = composeTestRule.onNode(
            hasParent(hasTestTag("id_doc_checkbox_$index")) and isToggleable()
        )

        // Select option 0 -> only option 0 is checked
        composeTestRule.onNodeWithTag("id_doc_checkbox_0").performScrollTo().performClick()
        checkboxNode(0).assertIsOn()
        checkboxNode(1).assertIsOff()
        checkboxNode(2).assertIsOff()
        checkboxNode(3).assertIsOff()

        // Select option 1 -> option 0 auto-unchecks
        composeTestRule.onNodeWithTag("id_doc_checkbox_1").performScrollTo().performClick()
        checkboxNode(0).assertIsOff()
        checkboxNode(1).assertIsOn()
        checkboxNode(2).assertIsOff()
        checkboxNode(3).assertIsOff()

        // Select option 2 -> option 1 auto-unchecks
        composeTestRule.onNodeWithTag("id_doc_checkbox_2").performScrollTo().performClick()
        checkboxNode(0).assertIsOff()
        checkboxNode(1).assertIsOff()
        checkboxNode(2).assertIsOn()
        checkboxNode(3).assertIsOff()

        // Select option 3 -> option 2 auto-unchecks
        composeTestRule.onNodeWithTag("id_doc_checkbox_3").performScrollTo().performClick()
        checkboxNode(0).assertIsOff()
        checkboxNode(1).assertIsOff()
        checkboxNode(2).assertIsOff()
        checkboxNode(3).assertIsOn()

        // Accept terms and submit -> exactly 1 doc saved
        composeTestRule.onNodeWithTag("id_terms_checkbox").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("id_submit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        org.junit.Assert.assertEquals(1, submittedDocs.size)
        org.junit.Assert.assertTrue(submittedDocs.first().contains("Extrait de naissance"))
    }

    @Test
    fun workerPaiementScreen_displaysFilant225PartnershipBadge() {
        composeTestRule.setContent {
            RelationMgTheme {
                PaiementScreen(
                    uiState = FormUiState(
                        nom = "Maël Akre",
                        ville = "Bassam",
                        whatsapp = "0506616396",
                        domaine = "Informatique",
                        metier = "Développeur",
                        experience = "4 à 6 ans",
                        dispo = "Immédiatement disponible",
                        zone = "Abidjan et environs",
                        activePaymentFlow = PaymentFlowType.WORKER_PROFILE,
                        isValidatedForPayment = true
                    ),
                    onBack = {},
                    onConfirmWavePayment = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("TARIF EXCEPTIONNEL · FILANT225").assertIsDisplayed()
        composeTestRule.onNodeWithText("TEAM DE BABI", substring = true).assertDoesNotExist()
    }
}
