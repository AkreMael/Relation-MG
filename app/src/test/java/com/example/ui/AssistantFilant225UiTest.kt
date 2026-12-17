package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.AssistantAdminMessageKind
import com.example.data.AssistantMessage
import com.example.data.AssistantSenderRole
import com.example.data.AssistantThread
import com.example.data.BoutiqueCategory
import com.example.data.PartnerActivityType
import com.example.ui.theme.RelationMgTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class AssistantFilant225UiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun conversationsScreen_showsPinnedAssistantCardAndOpensAdminChatWithoutAi() {
        val sentMessages = mutableListOf<String>()
        var openedCount = 0
        val thread = AssistantThread(
            id = "user_1",
            userId = "user_1",
            userName = "Koffi Marc",
            lastMessageText = "Votre dossier est validé.",
            lastSenderRole = AssistantSenderRole.ADMIN,
            unreadCountForUser = 1L
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ConversationsScreen(
                    currentUserId = "user_1",
                    conversationsState = StreamUiState.Success(emptyList()),
                    onBack = {},
                    onOpenConversation = {},
                    assistantThread = thread,
                    unreadAssistantCount = 1,
                    onSendAssistantMessage = { sentMessages.add(it) },
                    onAssistantOpened = { openedCount++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inbox_assistant_filant225_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("inbox_pinned_assistant_card")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertTrue(openedCount >= 1)
        composeTestRule.onNodeWithTag("assistant_filant225_pane").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_gemma_settings_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("litert_panel_toggle_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("assistant_unavailable_pane").assertDoesNotExist()

        composeTestRule.onNodeWithTag("assistant_input_field")
            .assertIsDisplayed()
            .performTextInput("Bonjour Administrateur, besoin d'aide sur mon annonce.")
        composeTestRule.onNodeWithTag("assistant_send_button").performClick()
        assertEquals(
            listOf("Bonjour Administrateur, besoin d'aide sur mon annonce."),
            sentMessages
        )

        composeTestRule.onNodeWithTag("back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_filant225_pane").assertDoesNotExist()
        composeTestRule.onNodeWithTag("inbox_pinned_assistant_card").assertIsDisplayed()
    }

    @Test
    fun conversationsScreen_assistantPane_showsAllSevenShortcutsAndRendersAdminUserMessages() {
        val selectedBoutiqueCategories = mutableListOf<BoutiqueCategory>()
        var personalSelfClicks = 0
        var personalRelativeClicks = 0
        var studyClicks = 0
        val selectedPartnerTypes = mutableListOf<PartnerActivityType>()
        var partnerSpaceClicks = 0
        var idVerifClicks = 0
        val sentMessages = mutableListOf<String>()

        val messages = listOf(
            AssistantMessage(
                id = "m_user_1",
                messageId = "m_user_1",
                threadUserId = "user_1",
                senderUid = "user_1",
                senderRole = AssistantSenderRole.USER,
                senderName = "Koffi Marc",
                body = "Bonjour, ma demande est-elle bien reçue ?"
            ),
            AssistantMessage(
                id = "m_admin_1",
                messageId = "m_admin_1",
                threadUserId = "user_1",
                senderUid = "admin_1",
                senderRole = AssistantSenderRole.ADMIN,
                senderName = "Administration RELATION MG",
                messageKind = AssistantAdminMessageKind.ANNONCE_IMPORTANTE,
                title = "Mise à jour officielle",
                body = "Oui, votre profil vient d'être approuvé par l'administrateur."
            )
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ConversationsScreen(
                    currentUserId = "user_1",
                    conversationsState = StreamUiState.Success(emptyList()),
                    onBack = {},
                    onOpenConversation = {},
                    assistantMessages = messages,
                    onSendAssistantMessage = { sentMessages.add(it) },
                    onSelectBoutiqueCategory = { selectedBoutiqueCategories.add(it) },
                    onOpenPersonalInfoSelfForm = { personalSelfClicks++ },
                    onOpenPersonalInfoRelativeForm = { personalRelativeClicks++ },
                    onOpenProfessionalStudyForm = { studyClicks++ },
                    onOpenPartnershipForm = { selectedPartnerTypes.add(it) },
                    onOpenPartnershipWelcome = {},
                    onOpenPartnerSpace = { partnerSpaceClicks++ },
                    hasPartnerSpace = true,
                    onOpenIdentityVerification = { idVerifClicks++ },
                    isSelfWorkerOnlineConfirmed = false,
                    isSelfWorkerPendingValidation = false,
                    onViewMyOnlineProfile = {},
                    initialAssistantOpen = true
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("assistant_filant225_pane").assertIsDisplayed()

        // Choice 1: Boutique expands ALL 7 categories
        composeTestRule.onNodeWithTag("assistant_choice_boutique")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        BoutiqueCategory.entries.forEach { category ->
            composeTestRule.onNodeWithTag("assistant_messages_list")
                .performScrollToNode(hasTestTag("assistant_boutique_cat_${category.firestoreValue}"))
            composeTestRule.onNodeWithTag("assistant_boutique_cat_${category.firestoreValue}")
                .assertIsDisplayed()
        }
        composeTestRule.onNodeWithTag("assistant_boutique_cat_RESIDENCE").performClick()
        assertEquals(listOf(BoutiqueCategory.RESIDENCE), selectedBoutiqueCategories)

        // Collapse Boutique
        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_choice_boutique"))
        composeTestRule.onNodeWithTag("assistant_choice_boutique").performClick()
        composeTestRule.waitForIdle()

        // Quick form choices
        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_choice_personal_info"))
        composeTestRule.onNodeWithTag("assistant_choice_personal_info").performClick()
        assertEquals(1, personalSelfClicks)

        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_choice_professional_study"))
        composeTestRule.onNodeWithTag("assistant_choice_professional_study").performClick()
        assertEquals(1, studyClicks)

        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_choice_relative_info"))
        composeTestRule.onNodeWithTag("assistant_choice_relative_info").performClick()
        assertEquals(1, personalRelativeClicks)

        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_choice_partnership"))
        composeTestRule.onNodeWithTag("assistant_choice_partnership").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_partner_type_AGENCE_IMMOBILIERE"))
        composeTestRule.onNodeWithTag("assistant_partner_type_AGENCE_IMMOBILIERE").performClick()
        assertEquals(listOf(PartnerActivityType.AGENCE_IMMOBILIERE), selectedPartnerTypes)

        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_choice_partner_space"))
        composeTestRule.onNodeWithTag("assistant_choice_partner_space").performClick()
        assertEquals(1, partnerSpaceClicks)

        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_choice_identity_verification"))
        composeTestRule.onNodeWithTag("assistant_choice_identity_verification").performClick()
        assertEquals(1, idVerifClicks)

        // Real-time user and admin messages render properly
        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_user_msg_m_user_1"))
        composeTestRule.onNodeWithTag("assistant_user_msg_m_user_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bonjour, ma demande est-elle bien reçue ?").assertIsDisplayed()

        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_admin_msg_m_admin_1"))
        composeTestRule.onNodeWithTag("assistant_admin_msg_m_admin_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mise à jour officielle").assertIsDisplayed()

        // Free text send
        composeTestRule.onNodeWithTag("assistant_input_field")
            .performTextInput("Merci beaucoup pour votre réponse !")
        composeTestRule.onNodeWithTag("assistant_send_button").performClick()
        assertEquals(listOf("Merci beaucoup pour votre réponse !"), sentMessages)
    }

    @Test
    fun adminPartnershipsScreen_tabAssistant_displaysUserThreadsAndSendsReply() {
        val sentReplies = mutableListOf<Triple<String, String, String>>()
        val sampleThread = AssistantThread(
            id = "u_koffi",
            userId = "u_koffi",
            userName = "Koffi Marc",
            userVille = "Abidjan",
            userWhatsapp = "0700000000",
            lastMessageText = "Bonjour admin, j'ai besoin d'aide.",
            lastSenderRole = AssistantSenderRole.USER,
            unreadCountForAdmin = 2L
        )
        val sampleMessages = listOf(
            AssistantMessage(
                id = "msg_u1",
                messageId = "msg_u1",
                threadUserId = "u_koffi",
                senderUid = "u_koffi",
                senderRole = AssistantSenderRole.USER,
                senderName = "Koffi Marc",
                body = "Bonjour admin, j'ai besoin d'aide."
            )
        )

        composeTestRule.setContent {
            RelationMgTheme {
                var activeUid by remember { mutableStateOf<String?>(null) }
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
                    onUpdatePartnerPublicInfo = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTogglePublicationHidden = {},
                    onDeletePublication = {},
                    onConfirmOrRejectPayment = { _, _, _ -> },
                    onSaveFormConfig = { _, _, _, _, _ -> },
                    assistantThreads = listOf(sampleThread),
                    unreadAssistantThreadsCount = 1,
                    activeAssistantThreadUserId = activeUid,
                    activeAssistantThreadMessages = if (activeUid == "u_koffi") sampleMessages else emptyList(),
                    onOpenAssistantThread = { uid -> activeUid = uid },
                    onCloseAssistantThread = { activeUid = null },
                    onSendAssistantReply = { targetUid, kind, title, body, onDone ->
                        sentReplies.add(Triple(targetUid, kind, body))
                        onDone(true)
                    },
                    initialSelectedTab = 7
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_tab_assistant_dot", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_assistant_thread_card_u_koffi")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_assistant_thread_detail_u_koffi")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Bonjour admin, j'ai besoin d'aide.").assertIsDisplayed()

        composeTestRule.onNodeWithTag("admin_assistant_reply_input")
            .performTextInput("Bonjour Koffi, je m'en occupe tout de suite.")
        composeTestRule.onNodeWithTag("admin_assistant_reply_send").performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            listOf(
                Triple(
                    "u_koffi",
                    AssistantAdminMessageKind.MESSAGE,
                    "Bonjour Koffi, je m'en occupe tout de suite."
                )
            ),
            sentReplies
        )
    }
}
