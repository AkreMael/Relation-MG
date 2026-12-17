package com.example.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ActiveChatTracker {
    @Volatile
    var activeConversationId: String? = null

    @Volatile
    var isAssistantOpen: Boolean = false

    @Volatile
    var activeAdminThreadUserId: String? = null
}

object MessageNotificationHelper {

    private const val LEGACY_CHANNEL_ID = "relation_mg_messages"
    const val CHANNEL_ID = "relation_mg_messages_v2"
    const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
    const val EXTRA_OPEN_ASSISTANT = "extra_open_assistant"
    const val EXTRA_ASSISTANT_MSG_ID = "extra_assistant_msg_id"
    const val EXTRA_ADMIN_THREAD_USER_ID = "extra_admin_thread_user_id"

    private val VIBRATION_PATTERN = longArrayOf(0L, 250L, 120L, 250L)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(LEGACY_CHANNEL_ID) != null) {
                manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
            }
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notif_channel_desc)
                    setSound(soundUri, audioAttributes)
                    enableVibration(true)
                    vibrationPattern = VIBRATION_PATTERN
                    enableLights(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasPostNotificationsPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun areSystemNotificationsEnabled(context: Context): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            hasPostNotificationsPermission(context)
    }

    fun showIncomingMessageNotification(
        context: Context,
        conversationId: String,
        senderName: String,
        messageText: String
    ) {
        ensureChannel(context)
        if (!hasPostNotificationsPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            conversationId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val safeSender = senderName.trim().ifBlank {
            context.getString(R.string.notif_default_sender)
        }
        val safePreview = messageText.trim().ifBlank {
            context.getString(R.string.notif_default_preview)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_message)
            .setContentTitle(safeSender)
            .setContentText(safePreview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(safePreview))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(soundUri)
            .setVibrate(VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(conversationId.hashCode(), notification)
        }
    }

    fun showAssistantAdminNotification(
        context: Context,
        messageId: String,
        title: String,
        body: String,
        isImportant: Boolean = false
    ) {
        ensureChannel(context)
        if (!hasPostNotificationsPermission(context)) return

        val safeId = messageId.ifBlank { "assistant_${System.currentTimeMillis()}" }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ASSISTANT, true)
            putExtra(EXTRA_ASSISTANT_MSG_ID, safeId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("assistant_$safeId").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val safeTitle = title.trim().ifBlank {
            if (isImportant) {
                context.getString(R.string.notif_assistant_important_title)
            } else {
                context.getString(R.string.notif_assistant_default_title)
            }
        }
        val safeBody = body.trim().ifBlank {
            context.getString(R.string.notif_default_preview)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_message)
            .setContentTitle(safeTitle)
            .setContentText(safeBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(safeBody))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(soundUri)
            .setVibrate(VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("assistant_$safeId").hashCode(), notification)
        }
    }

    fun showAdminAssistantThreadNotification(
        context: Context,
        threadUserId: String,
        messageId: String,
        senderName: String,
        body: String
    ) {
        val cleanUid = threadUserId.trim()
        if (cleanUid.isEmpty()) return
        ensureChannel(context)
        if (!hasPostNotificationsPermission(context)) return

        val safeMsgId = messageId.ifBlank { "${cleanUid}_${System.currentTimeMillis()}" }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ADMIN_THREAD_USER_ID, cleanUid)
            putExtra(EXTRA_ASSISTANT_MSG_ID, safeMsgId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("admin_assistant_$cleanUid").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val cleanSender = senderName.trim().ifBlank {
            context.getString(R.string.notif_default_sender)
        }
        val safeTitle = context.getString(R.string.notif_assistant_admin_inbox_title, cleanSender)
        val safeBody = body.trim().ifBlank {
            context.getString(R.string.notif_default_preview)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_message)
            .setContentTitle(safeTitle)
            .setContentText(safeBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(safeBody))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(soundUri)
            .setVibrate(VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("admin_assistant_$cleanUid").hashCode(), notification)
        }
    }
}
