package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.AppUpdateUiState
import com.example.data.AssistantAdminMessage
import com.example.data.AssistantAdminMessageKind
import com.example.data.AssistantAdminTargetType
import com.example.data.AssistantMessage
import com.example.data.AssistantSenderRole
import com.example.data.AssistantThread
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.DefaultPartnershipFormSchemas
import com.example.data.ModerationStatus
import com.example.data.PartnerActivityType
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.PartnerWallet
import com.example.data.PartnerWalletSourceType
import com.example.data.PartnerWalletTransaction
import com.example.data.PartnerWalletTransactionType
import com.example.data.PartnershipPayment
import com.example.data.PartnershipPaymentStatus
import com.example.data.PartnershipPaymentType
import com.example.data.PartnershipRequest
import com.example.data.PartnershipRequestStatus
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
class DeleteActionsUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun conversationsAndChat_deleteConversationRequiresConfirmation() {
        val deletedConvIds = mutableListOf<String>()
        val sampleConv = Conversation(
            id = "conv_1",
            participantUids = listOf("u_1", "u_2"),
            visitorUid = "u_1",
            workerUid = "u_2",
            visitorName = "Alice",
            workerName = "Bob",
            providerService = "Plomberie",
            lastMessageText = "Bonjour"
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ConversationsScreen(
                    currentUserId = "u_1",
                    conversationsState = StreamUiState.Success(listOf(sampleConv)),
                    onBack = {},
                    onOpenConversation = {},
                    onDeleteConversation = { deletedConvIds.add(it.id) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("conversation_delete_conv_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("conversation_delete_dialog").assertIsDisplayed()
        assertTrue(deletedConvIds.isEmpty())

        composeTestRule.onNodeWithTag("confirm_delete_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("conv_1"), deletedConvIds)
    }

    @Test
    fun chatScreen_deleteButtonConfirmsAndDeletesConversation() {
        var deletedId = ""
        var backCalled = false
        val conv = Conversation(
            id = "conv_chat",
            participantUids = listOf("u_1", "u_2"),
            visitorUid = "u_1",
            workerUid = "u_2",
            visitorName = "Alice",
            workerName = "Bob",
            providerService = "Coiffure"
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ChatScreen(
                    conversationId = "conv_chat",
                    currentUserId = "u_1",
                    conversation = conv,
                    messagesState = StreamUiState.Success(
                        listOf(
                            ChatMessage(
                                id = "m1",
                                senderUid = "u_1",
                                senderName = "Alice",
                                text = "Salut"
                            )
                        )
                    ),
                    isSendingMessage = false,
                    onEnterChat = {},
                    onLeaveChat = {},
                    onMarkRead = {},
                    onSendReply = { _, _, _ -> },
                    onBack = { backCalled = true },
                    onDeleteConversation = { target, done ->
                        deletedId = target.id
                        done()
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_delete_conversation_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_delete_conversation_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_delete_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("conv_chat", deletedId)
        assertTrue(backCalled)
    }

    @Test
    fun assistantPane_deletesBothUserAndAdminMessagesAndEntireThreadWithConfirmation() {
        val deletedMessages = mutableListOf<String>()
        var deletedThreadCount = 0
        val messages = listOf(
            AssistantMessage(
                id = "msg_u1",
                messageId = "msg_u1",
                threadUserId = "u_1",
                senderUid = "u_1",
                senderRole = AssistantSenderRole.USER,
                senderName = "Alice",
                body = "Mon message"
            ),
            AssistantMessage(
                id = "msg_a1",
                messageId = "msg_a1",
                threadUserId = "u_1",
                senderUid = "admin",
                senderRole = AssistantSenderRole.ADMIN,
                senderName = "Administration RELATION MG",
                messageKind = AssistantAdminMessageKind.MESSAGE,
                body = "Réponse administrateur"
            )
        )

        composeTestRule.setContent {
            RelationMgTheme {
                ConversationsScreen(
                    currentUserId = "u_1",
                    conversationsState = StreamUiState.Success(emptyList()),
                    onBack = {},
                    onOpenConversation = {},
                    assistantMessages = messages,
                    initialAssistantOpen = true,
                    onDeleteAssistantMessage = { deletedMessages.add(it) },
                    onDeleteAssistantThread = { deletedThreadCount++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Delete USER message
        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_delete_msg_msg_u1"))
        composeTestRule.onNodeWithTag("assistant_delete_msg_msg_u1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_delete_msg_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_delete_button").performClick()
        composeTestRule.waitForIdle()

        // Delete ADMIN message
        composeTestRule.onNodeWithTag("assistant_messages_list")
            .performScrollToNode(hasTestTag("assistant_delete_msg_msg_a1"))
        composeTestRule.onNodeWithTag("assistant_delete_msg_msg_a1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_delete_msg_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_delete_button").performClick()
        composeTestRule.waitForIdle()

        // Delete entire thread
        composeTestRule.onNodeWithTag("assistant_delete_thread_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_delete_thread_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_delete_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf("msg_u1", "msg_a1"), deletedMessages)
        assertEquals(1, deletedThreadCount)
    }

    @Test
    fun partnerSpaceAndWallet_confirmDeletionsOfAcceptedPostPaymentSpaceAndWalletTx() {
        val deletedSpaceIds = mutableListOf<String>()
        val deletedPubIds = mutableListOf<String>()
        val deletedPayIds = mutableListOf<String>()
        val partner = PartnerPublicProfile(
            id = "p1",
            partnerId = "p1",
            ownerUid = "u1",
            activityType = PartnerActivityType.ENTREPRISE.firestoreValue,
            companyName = "Ivoire Tech",
            publicActive = true,
            spaceEnabled = true
        )
        val space = PartnerSpace(
            id = "p1",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Ivoire Tech",
            spaceEnabled = true
        )
        val acceptedPub = PartnerPublication(
            id = "pub_ok",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Ivoire Tech",
            title = "Site Web Pro",
            description = "Création rapide",
            visibility = "public",
            moderationStatus = ModerationStatus.ACCEPTEE.firestoreValue
        )
        val pay = PartnershipPayment(
            id = "pay_ok",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Ivoire Tech",
            type = PartnershipPaymentType.PUBLICATION_PARTENAIRE.firestoreValue,
            amountCfa = 150L,
            status = PartnershipPaymentStatus.CONFIRME.firestoreValue
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerSpaceScreen(
                    partner = partner,
                    partnerSpace = space,
                    uiState = PartnershipUiState(),
                    myPublications = listOf(acceptedPub),
                    myPayments = listOf(pay),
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
                    onDeletePublication = { deletedPubIds.add(it) },
                    onResumePendingPayment = {},
                    onDeletePayment = { deletedPayIds.add(it) },
                    onDeletePartnerSpace = { id, _ -> deletedSpaceIds.add(id) }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Delete active space from header
        composeTestRule.onNodeWithTag("partner_space_header_delete_p1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_dossier_delete_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_delete_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("p1"), deletedSpaceIds)

        // Delete accepted pub in Mes posts
        composeTestRule.onNodeWithText("Mes posts (1)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_pub_delete_icon_pub_ok")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_pub_delete_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_pub_delete_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("pub_ok"), deletedPubIds)

        // Delete confirmed payment in Paiements
        composeTestRule.onNodeWithText("Paiements (1)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_payment_delete_pay_ok")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("partner_payment_delete_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_delete_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("pay_ok"), deletedPayIds)
    }

    @Test
    fun partnerWallet_deletesTransactionLogEntryWithConfirmation() {
        val deletedTxIds = mutableListOf<String>()
        val wallet = PartnerWallet(
            id = "p1",
            partnerId = "p1",
            ownerUid = "u1",
            companyName = "Ivoire Tech",
            balanceCfa = 300L,
            totalEarnedCfa = 300L,
            creditedPublicationsCount = 2L
        )
        val tx = PartnerWalletTransaction(
            id = "tx_1",
            partnerId = "p1",
            partnerOwnerUid = "u1",
            amountCfa = 150L,
            sourceType = PartnerWalletSourceType.BOUTIQUE,
            sourceTitle = "Annonce Boutique",
            transactionType = PartnerWalletTransactionType.CREDIT
        )

        composeTestRule.setContent {
            RelationMgTheme {
                PartnerWalletScreen(
                    wallets = listOf(wallet),
                    transactions = listOf(tx),
                    myRequests = emptyList(),
                    myPublicProfiles = emptyList(),
                    onBack = {},
                    onBecomePartnerClick = {},
                    onDeleteWalletTransaction = { deletedTxIds.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("wallet_tx_delete_tx_1")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wallet_tx_delete_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_delete_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf("tx_1"), deletedTxIds)
    }

    @Test
    fun adminScreen_displaysDeleteIconsForAcceptedDataAndAssistantWithConfirmation() {
        val deletedPartners = mutableListOf<String>()
        val deletedPayments = mutableListOf<String>()
        var deletedAppUpdate = false
        val deletedThreads = mutableListOf<String>()
        val deletedBroadcasts = mutableListOf<String>()

        composeTestRule.setContent {
            RelationMgTheme {
                AdminPartnershipsScreen(
                    isAdmin = true,
                    requests = listOf(
                        PartnershipRequest(
                            id = "p_acc",
                            partnerId = "p_acc",
                            ownerUid = "u1",
                            companyName = "Partenaire Validé",
                            managerName = "Koffi",
                            city = "Abidjan",
                            phone = "0700000000",
                            status = PartnershipRequestStatus.ACCEPTEE.firestoreValue
                        )
                    ),
                    privateProfiles = emptyList(),
                    publicProfiles = listOf(
                        PartnerPublicProfile(
                            id = "p_acc",
                            partnerId = "p_acc",
                            ownerUid = "u1",
                            companyName = "Partenaire Validé",
                            publicActive = true
                        )
                    ),
                    spaces = emptyList(),
                    publications = emptyList(),
                    payments = listOf(
                        PartnershipPayment(
                            id = "pay_conf",
                            partnerId = "p_acc",
                            ownerUid = "u1",
                            companyName = "Partenaire Validé",
                            amountCfa = 150L,
                            status = PartnershipPaymentStatus.CONFIRME.firestoreValue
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
                    appUpdateState = AppUpdateUiState(
                        latestVersionCode = 5L,
                        latestVersionName = "1.5",
                        apkDownloadUrl = "https://example.com/app.apk"
                    ),
                    assistantThreads = listOf(
                        AssistantThread(
                            id = "u_thread_1",
                            userId = "u_thread_1",
                            userName = "Koffi Marc",
                            lastMessageText = "Bonjour"
                        )
                    ),
                    assistantAdminMessages = listOf(
                        AssistantAdminMessage(
                            id = "bc_1",
                            messageId = "bc_1",
                            targetType = AssistantAdminTargetType.ALL,
                            messageKind = AssistantAdminMessageKind.ANNONCE_IMPORTANTE,
                            title = "Info",
                            body = "Annonce test"
                        )
                    ),
                    onDeleteRequest = { deletedPartners.add(it) },
                    onDeletePartner = { deletedPartners.add(it) },
                    onDeletePayment = { deletedPayments.add(it) },
                    onDeleteAppUpdate = { deletedAppUpdate = true },
                    onDeleteAssistantThread = { deletedThreads.add(it) },
                    onDeleteAssistantBroadcast = { deletedBroadcasts.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Accepted request shows trash icon + confirmation
        composeTestRule.onNodeWithTag("admin_delete_request_p_acc")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_delete_request_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_delete_request_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("p_acc"), deletedPartners)

        // Confirmed payment shows trash icon + confirmation
        composeTestRule.onNodeWithTag("admin_tab_payments")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_payment_delete_pay_conf")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_delete_payment_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_delete_payment_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("pay_conf"), deletedPayments)

        // App update tab shows delete button + confirmation
        composeTestRule.onNodeWithTag("admin_tab_app_update")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_app_update_delete_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_delete_update_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_delete_update_confirm_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(deletedAppUpdate)

        // Assistant FILANT225 admin tab shows thread delete + confirmation
        composeTestRule.onNodeWithTag("admin_tab_assistant_filant225")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_assistant_delete_thread_u_thread_1")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_delete_assistant_thread_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_delete_assistant_thread_confirm").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf("u_thread_1"), deletedThreads)
    }
}
