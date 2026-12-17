package com.example.data

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MessageNotificationHelperTest {

    @Test
    fun ensureChannel_createsHighImportanceChannelWithSoundAndVibration() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = context.getSystemService(NotificationManager::class.java)

        MessageNotificationHelper.ensureChannel(context)

        val channel = manager.getNotificationChannel(MessageNotificationHelper.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertNotNull(channel.sound)
        assertTrue(channel.shouldVibrate())
        assertEquals(Notification.VISIBILITY_PUBLIC, channel.lockscreenVisibility)
    }

    @Test
    fun showIncomingMessageNotification_postsNotificationWithConversationExtra() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        MessageNotificationHelper.showIncomingMessageNotification(
            context = app,
            conversationId = "uidA_uidB",
            senderName = "Amina Koné",
            messageText = "Bonjour, êtes-vous disponible ?"
        )

        val manager = app.getSystemService(NotificationManager::class.java)
        val shadowManager = shadowOf(manager)
        val notifications = shadowManager.allNotifications
        assertEquals(1, notifications.size)

        val posted = notifications.first()
        assertEquals("Amina Koné", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Bonjour, êtes-vous disponible ?", posted.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(Notification.CATEGORY_MESSAGE, posted.category)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertEquals(MessageNotificationHelper.CHANNEL_ID, posted.channelId)
        }

        val pendingIntentShadow = shadowOf(posted.contentIntent)
        val launchIntent = pendingIntentShadow.savedIntent
        assertEquals(
            "uidA_uidB",
            launchIntent.getStringExtra(MessageNotificationHelper.EXTRA_CONVERSATION_ID)
        )
    }

    @Test
    fun showAssistantAdminNotification_postsNotificationWithAssistantDeepLinkExtras() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        MessageNotificationHelper.showAssistantAdminNotification(
            context = app,
            messageId = "admin_msg_42",
            title = "Annonce importante · RELATION MG",
            body = "Nouvelle mise à jour disponible.",
            isImportant = true
        )

        val manager = app.getSystemService(NotificationManager::class.java)
        val notifications = shadowOf(manager).allNotifications
        assertEquals(1, notifications.size)

        val posted = notifications.first()
        assertEquals("Annonce importante · RELATION MG", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Nouvelle mise à jour disponible.", posted.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(Notification.CATEGORY_MESSAGE, posted.category)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertEquals(MessageNotificationHelper.CHANNEL_ID, posted.channelId)
        }

        val launchIntent = shadowOf(posted.contentIntent).savedIntent
        assertTrue(launchIntent.getBooleanExtra(MessageNotificationHelper.EXTRA_OPEN_ASSISTANT, false))
        assertEquals(
            "admin_msg_42",
            launchIntent.getStringExtra(MessageNotificationHelper.EXTRA_ASSISTANT_MSG_ID)
        )
    }

    @Test
    fun showAdminAssistantThreadNotification_postsNotificationWithThreadUserIdExtra() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        MessageNotificationHelper.showAdminAssistantThreadNotification(
            context = app,
            threadUserId = "uid_client_77",
            messageId = "msg_99",
            senderName = "Amina Koné",
            body = "Pouvez-vous vérifier mon profil ?"
        )

        val manager = app.getSystemService(NotificationManager::class.java)
        val notifications = shadowOf(manager).allNotifications
        assertEquals(1, notifications.size)

        val posted = notifications.first()
        assertEquals("Amina Koné · Assistant FILANT225", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Pouvez-vous vérifier mon profil ?", posted.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(Notification.CATEGORY_MESSAGE, posted.category)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertEquals(MessageNotificationHelper.CHANNEL_ID, posted.channelId)
        }

        val launchIntent = shadowOf(posted.contentIntent).savedIntent
        assertEquals(
            "uid_client_77",
            launchIntent.getStringExtra(MessageNotificationHelper.EXTRA_ADMIN_THREAD_USER_ID)
        )
        assertEquals(
            "msg_99",
            launchIntent.getStringExtra(MessageNotificationHelper.EXTRA_ASSISTANT_MSG_ID)
        )
    }
}
