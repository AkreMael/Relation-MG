package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.example.data.Conversation
import com.example.data.ModerationStatus
import com.example.data.ModerationVisibility
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.ProfessionalStudyProfile
import com.example.data.ServiceProvider
import com.example.ui.components.ProvideFieldSpeech
import com.example.ui.theme.RelationMgTheme
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class CorrectionsFourUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun workerPopup_whatsappOptionAdds190Cfa() {
        var uiState by mutableStateOf(
            FormUiState(
                nom = "Yao Paul",
                ville = "Abidjan",
                whatsapp = "+2250701020304",
                workerListingTarget = WorkerListingTarget.SELF,
                isWorkerFormPopupOpen = true
            )
        )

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
                    onNomChange = {},
                    onVilleChange = {},
                    onWhatsappChange = {},
                    onWorkerIncludeWhatsappChange = { uiState = uiState.copy(includeWhatsapp = it) },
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

        composeTestRule.onNodeWithTag("home_worker_form_popup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("submit_tarif_button")
            .performScrollTo()
            .assertTextContains("290", substring = true)

        composeTestRule.onNodeWithTag("worker_whatsapp_checkbox")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("submit_tarif_button")
            .performScrollTo()
            .assertTextContains("480", substring = true)
    }

    @Test
    fun apercu_hidesRawPhoneAndGatesContactIconsByWhatsappOption() {
        val pNoWa = ServiceProvider(
            id = "p_no_wa",
            ownerUid = "u1",
            nom = "Koffi Marc",
            ville = "Abidjan",
            domaine = "Informatique",
            metier = "Technicien",
            contactPhone = "+2250711223344",
            ownerPhone = "+2250711223344",
            showWhatsapp = false,
            isOnline = true
        )
        val pWithWa = ServiceProvider(
            id = "p_with_wa",
            ownerUid = "u2",
            nom = "Bamba Ali",
            ville = "Bouaké",
            domaine = "Bâtiment",
            metier = "Plombier",
            contactPhone = "+2250599887766",
            ownerPhone = "+2250599887766",
            showWhatsapp = true,
            isOnline = true
        )
        var calledPhone = ""
        var whatsappPhone = ""

        composeTestRule.setContent {
            RelationMgTheme {
                ApercuScreen(
                    currentUserId = "viewer",
                    providersState = StreamUiState.Success(listOf(pNoWa, pWithWa)),
                    conversations = emptyList(),
                    unreadCount = 0,
                    isSendingMessage = false,
                    onBack = {},
                    onOpenInbox = {},
                    onOpenConversation = {},
                    onSendServiceRequest = { _, _, _ -> },
                    onToggleOnline = {},
                    onDeleteProvider = {},
                    onCallOwner = { calledPhone = it },
                    onOpenWhatsapp = { whatsappPhone = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("provider_card_p_no_wa").performScrollTo()
        composeTestRule.onNodeWithTag("provider_chat_icon_p_no_wa").assertExists()
        composeTestRule.onNodeWithTag("provider_whatsapp_icon_p_no_wa").assertDoesNotExist()
        composeTestRule.onNodeWithTag("provider_call_icon_p_no_wa").assertDoesNotExist()

        composeTestRule.onNodeWithTag("provider_card_p_with_wa").performScrollTo()
        composeTestRule.onNodeWithTag("provider_chat_icon_p_with_wa").assertExists()
        composeTestRule.onNodeWithTag("provider_whatsapp_icon_p_with_wa").assertExists().performClick()
        assertEquals("+2250599887766", whatsappPhone)
        composeTestRule.onNodeWithTag("provider_call_icon_p_with_wa").assertExists().performClick()
        assertEquals("+2250599887766", calledPhone)

        // No raw phone digits anywhere on public view
        composeTestRule.onNodeWithText("+2250711223344", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("+2250599887766", substring = true).assertDoesNotExist()

        // Updated bottom subtitle on Apercu
        composeTestRule.onNodeWithTag("apercu_bottom_subtitle")
            .assertIsDisplayed()
            .assertTextContains("Découvrez Tous Les Prestataires en Ligne")
        composeTestRule.onNodeWithText("Voici l’aperçu de l’application RELATION MG.").assertDoesNotExist()
    }

    @Test
    fun professionalStudy_whatsappOptionAdds190Cfa_and_cardsGateContactAndHideRawNumber() {
        var studyForm by mutableStateOf(ProfessionalStudyFormState(isExpanded = true))
        val studyNoWa = ProfessionalStudyProfile(
            id = "s_no_wa",
            ownerUid = "u_study_1",
            visibility = ModerationVisibility.PUBLIC,
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue,
            fullName = "Touré Fatou",
            city = "Abidjan",
            phoneWhatsapp = "+2250123456789",
            ownerPhone = "+2250123456789",
            showWhatsapp = false,
            studyField = "Finance",
            institution = "UFHB",
            educationLevel = "Master",
            specialty = "Audit",
            skills = "Comptabilité",
            cvFileName = "cv_fatou.pdf",
            cvDataBase64 = "JVBERi0xLjQ="
        )
        val studyWithWa = studyNoWa.copy(
            id = "s_with_wa",
            ownerUid = "u_study_2",
            fullName = "N'Dri Kevin",
            phoneWhatsapp = "+2250544332211",
            ownerPhone = "+2250544332211",
            showWhatsapp = true
        )
        var called = ""
        var wa = ""

        composeTestRule.setContent {
            RelationMgTheme {
                ProvideFieldSpeech {
                    ProfessionalStudyScreen(
                        studyForm = studyForm,
                        publicStudiesState = StreamUiState.Success(listOf(studyNoWa, studyWithWa)),
                        myStudies = emptyList(),
                        currentUserId = "viewer",
                        accountPhoneNumber = "+2250700001122",
                        onBack = {},
                        onToggleFormExpanded = {},
                        onCollapseForm = {},
                        onFullNameChange = {},
                        onCityChange = {},
                        onPhoneChange = {},
                        onStudyFieldOptionSelect = {},
                        onStudyFieldCustomChange = {},
                        onInstitutionChange = {},
                        onEducationLevelOptionSelect = {},
                        onEducationLevelCustomChange = {},
                        onDiplomaOptionSelect = {},
                        onDiplomaCustomChange = {},
                        onSpecialtyChange = {},
                        onSkillsChange = {},
                        onExperiencesChange = {},
                        onDescriptionChange = {},
                        onPickPhoto = {},
                        onClearPhoto = {},
                        onPickCv = {},
                        onClearCv = {},
                        onIncludeWhatsappChange = { studyForm = studyForm.copy(includeWhatsapp = it) },
                        onSubmitClick = {},
                        onCancelEditRefused = {},
                        onResubmitRefusedStudy = {},
                        onDeleteStudy = {},
                        onDownloadOrOpenCv = {},
                        onCallOwner = { called = it },
                        onOpenWhatsapp = { wa = it }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("prof_study_submit_button")
            .performScrollTo()
            .assertTextContains("290 F CFA", substring = true)
        composeTestRule.onNodeWithTag("prof_study_whatsapp_checkbox")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prof_study_submit_button")
            .performScrollTo()
            .assertTextContains("480 F CFA", substring = true)

        // Scroll lazy list to first validated study card
        composeTestRule.onNodeWithTag("prof_study_lazy_list")
            .performScrollToNode(hasTestTag("prof_study_card_s_no_wa"))
        composeTestRule.onNodeWithText("+2250123456789", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("prof_study_download_cv_s_no_wa")
            .performScrollTo()
            .assertTextContains("TÉLÉCHARGER MON CV")
        composeTestRule.onNodeWithTag("prof_study_message_button_s_no_wa").assertExists()
        composeTestRule.onNodeWithTag("prof_study_whatsapp_button_s_no_wa").assertDoesNotExist()
        composeTestRule.onNodeWithTag("prof_study_call_button_s_no_wa").assertDoesNotExist()

        // Scroll lazy list to second validated study card
        composeTestRule.onNodeWithTag("prof_study_lazy_list")
            .performScrollToNode(hasTestTag("prof_study_card_s_with_wa"))
        composeTestRule.onNodeWithText("+2250544332211", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("prof_study_message_button_s_with_wa").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("prof_study_whatsapp_button_s_with_wa").performScrollTo().performClick()
        assertEquals("+2250544332211", wa)
        composeTestRule.onNodeWithTag("prof_study_call_button_s_with_wa").performScrollTo().performClick()
        assertEquals("+2250544332211", called)
    }

    @Test
    fun partnerSpace_whatsappOptionAdds190Cfa() {
        var state by mutableStateOf(PartnershipUiState())
        val partner = PartnerPublicProfile(
            partnerId = "part_1",
            ownerUid = "u_part",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Atelier Pro",
            city = "Abidjan",
            publicPhone = "+2250709080706",
            spaceEnabled = true
        )
        val space = PartnerSpace(
            partnerId = "part_1",
            ownerUid = "u_part",
            companyName = "Atelier Pro",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            spaceEnabled = true
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerSpaceScreen(
                    partner = partner,
                    partnerSpace = space,
                    uiState = state,
                    myPublications = emptyList(),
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
                    onIncludeWhatsappChange = { state = state.copy(pubIncludeWhatsapp = it) },
                    accountPhoneNumber = "+2250709080706"
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_space_publish_button")
            .performScrollTo()
            .assertTextContains("150 F CFA", substring = true)

        composeTestRule.onNodeWithTag("partner_space_whatsapp_checkbox")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_space_publish_button")
            .performScrollTo()
            .assertTextContains("340 F CFA", substring = true)
    }

    @Test
    fun partnerDetail_gatesPublicationContactIconsByWhatsappOption() {
        val partner = PartnerPublicProfile(
            partnerId = "part_1",
            ownerUid = "u_part",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Atelier Pro",
            city = "Abidjan",
            publicPhone = "+2250709080706",
            spaceEnabled = true
        )
        val pubNoWa = PartnerPublication(
            id = "pub_no_wa",
            partnerId = "part_1",
            ownerUid = "u_part",
            companyName = "Atelier Pro",
            title = "Offre Standard",
            description = "Desc 1",
            contactPhone = "+2250709080706",
            ownerPhone = "+2250709080706",
            showWhatsapp = false
        )
        val pubWithWa = pubNoWa.copy(
            id = "pub_with_wa",
            title = "Offre Plus",
            showWhatsapp = true
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerDetailScreen(
                    partner = partner,
                    publicationsState = StreamUiState.Success(listOf(pubNoWa, pubWithWa)),
                    onSelectPartnerForStream = {},
                    onBack = {},
                    onCallPhone = {},
                    onWhatsappPhone = {},
                    onOpenGmailEmail = { _, _ -> },
                    onOpenWebsiteUrl = {},
                    currentUserId = "viewer"
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("partner_pub_message_button_pub_no_wa").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("partner_pub_whatsapp_button_pub_no_wa").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_pub_call_button_pub_no_wa").assertDoesNotExist()

        composeTestRule.onNodeWithTag("partner_pub_message_button_pub_with_wa").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("partner_pub_whatsapp_button_pub_with_wa").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("partner_pub_call_button_pub_with_wa").performScrollTo().assertExists()
    }

    @Test
    fun conversationsScreen_swipeLeftOpensAndSwipeRightHides_andNewMessageChangesFingerprint() {
        val conv1 = Conversation(
            id = "conv_1",
            participantUids = listOf("me", "other"),
            visitorUid = "me",
            workerUid = "other",
            visitorName = "Moi",
            workerName = "Awa",
            providerService = "Coiffure",
            lastMessageText = "Bonjour",
            lastSenderUid = "other",
            updatedAt = Timestamp(1000L, 0)
        )
        val conv1NewMsg = conv1.copy(
            lastMessageText = "Je suis disponible",
            updatedAt = Timestamp(1020L, 0)
        )
        assertNotEquals(conv1.visibilityFingerprint(), conv1NewMsg.visibilityFingerprint())

        var openedId = ""
        var hiddenConv: Conversation? = null

        composeTestRule.setContent {
            RelationMgTheme {
                ConversationsScreen(
                    currentUserId = "me",
                    conversationsState = StreamUiState.Success(listOf(conv1)),
                    onBack = {},
                    onOpenConversation = { openedId = it },
                    onHideConversation = { hiddenConv = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Swipe left -> OUVRIR
        composeTestRule.onNodeWithTag("conversation_swipe_conv_1")
            .performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()
        assertEquals("conv_1", openedId)

        // Swipe right -> MASQUER
        composeTestRule.onNodeWithTag("conversation_swipe_conv_1")
            .performTouchInput { swipeRight() }
        composeTestRule.waitForIdle()
        assertEquals("conv_1", hiddenConv?.id)
    }
}
