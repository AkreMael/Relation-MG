package com.example.data

import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class RelationMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        val auth = Firebase.auth
        if (auth.currentUser == null) return

        serviceScope.launch {
            runCatching {
                val databaseId = applicationContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                RelationRepository(db, auth).saveFcmToken(token)
            }.onFailure { err ->
                Log.w(TAG, "Unable to sync refreshed FCM token", err)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data
        val currentUid = Firebase.auth.currentUser?.uid.orEmpty()
        val targetRecipientUid = data["recipientUid"].orEmpty().trim()
        if (targetRecipientUid.isNotEmpty() && currentUid.isNotEmpty() && targetRecipientUid != currentUid) {
            return
        }

        val msgType = data["type"].orEmpty().trim().lowercase()
        if (msgType == "admin_assistant_user_message") {
            val currentEmail = Firebase.auth.currentUser?.email.orEmpty().trim().lowercase()
            if (currentEmail != PartnershipRepository.ADMIN_EMAIL.lowercase()) {
                return
            }
            val threadUserId = (data["openAdminAssistantThreadUserId"] ?: data["threadUserId"]).orEmpty().trim()
            if (threadUserId.isEmpty() || ActiveChatTracker.activeAdminThreadUserId == threadUserId) {
                return
            }
            val messageId = (data["messageId"] ?: remoteMessage.messageId).orEmpty().trim()
            val senderName = (data["senderName"] ?: remoteMessage.notification?.title)
                .orEmpty()
                .trim()
                .ifBlank { getString(R.string.notif_default_sender) }
            val body = (data["body"] ?: data["messageText"] ?: remoteMessage.notification?.body)
                .orEmpty()
                .trim()
                .ifBlank { getString(R.string.notif_default_preview) }

            MessageNotificationHelper.showAdminAssistantThreadNotification(
                context = applicationContext,
                threadUserId = threadUserId,
                messageId = messageId,
                senderName = senderName,
                body = body
            )
            return
        }

        val isAssistantPayload = msgType == "assistant_admin_message" ||
            msgType == "assistant_announcement" ||
            data["openAssistant"].equals("true", ignoreCase = true)

        if (isAssistantPayload) {
            if (ActiveChatTracker.isAssistantOpen) return
            val messageId = (data["messageId"] ?: remoteMessage.messageId).orEmpty().trim()
            val isImportant = msgType == "assistant_announcement" ||
                data["messageKind"] == AssistantAdminMessageKind.ANNONCE_IMPORTANTE
            val title = (data["title"] ?: remoteMessage.notification?.title).orEmpty().trim()
                .ifBlank {
                    if (isImportant) {
                        getString(R.string.notif_assistant_important_title)
                    } else {
                        getString(R.string.notif_assistant_default_title)
                    }
                }
            val body = (data["body"] ?: data["messageText"] ?: remoteMessage.notification?.body)
                .orEmpty()
                .trim()
                .ifBlank { getString(R.string.notif_default_preview) }

            MessageNotificationHelper.showAssistantAdminNotification(
                context = applicationContext,
                messageId = messageId,
                title = title,
                body = body,
                isImportant = isImportant
            )
            return
        }

        val conversationId = (data["conversationId"] ?: data["convId"]).orEmpty().trim()
        if (conversationId.isEmpty()) return

        if (ActiveChatTracker.activeConversationId == conversationId) {
            return
        }

        val senderName = (data["senderName"] ?: remoteMessage.notification?.title)
            .orEmpty()
            .trim()
            .ifBlank { getString(R.string.notif_default_sender) }

        val messageText = (data["messageText"] ?: data["body"] ?: remoteMessage.notification?.body)
            .orEmpty()
            .trim()
            .ifBlank { getString(R.string.notif_default_preview) }

        MessageNotificationHelper.showIncomingMessageNotification(
            context = applicationContext,
            conversationId = conversationId,
            senderName = senderName,
            messageText = messageText
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "RelationMessagingSvc"
    }
}
