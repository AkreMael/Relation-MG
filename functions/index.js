const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onRequest } = require("firebase-functions/v2/https");
const logger = require("firebase-functions/logger");

initializeApp();

const DATABASE_ID = "ai-studio-android-relation-73897b59-f467-4a7c-857f-8e9d84fc2fc8";
const REGION = "europe-west1";
const CHANNEL_ID = "relation_mg_messages_v2";

function getDb() {
  return getFirestore(DATABASE_ID);
}

function buildAndroidPushConfig(title, body, tag) {
  return {
    priority: "high",
    notification: {
      channelId: CHANNEL_ID,
      title,
      body,
      sound: "default",
      priority: "high",
      visibility: "public",
      defaultSound: true,
      defaultVibrateTimings: true,
      defaultLightSettings: true,
      tag,
    },
  };
}

exports.notifyOnChatMessage = onDocumentCreated(
  {
    document: "conversations/{conversationId}/messages/{messageId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const msg = snap.data() || {};
    const conversationId = String(event.params.conversationId || "").trim();
    const senderUid = String(msg.senderUid || "").trim();
    const senderName = String(msg.senderName || "Nouveau message RELATION MG").trim().slice(0, 100);
    const messageText = String(msg.text || "Vous avez reçu un nouveau message.").trim().slice(0, 500);

    if (!conversationId || !senderUid) return;

    const db = getDb();
    let participantUids = Array.isArray(msg.participantUids) ? msg.participantUids : [];
    if (participantUids.length < 2) {
      const convSnap = await db.collection("conversations").doc(conversationId).get();
      if (convSnap.exists) {
        const convData = convSnap.data() || {};
        if (Array.isArray(convData.participantUids)) {
          participantUids = convData.participantUids;
        }
      }
    }

    const recipientUid = participantUids
      .map((u) => String(u || "").trim())
      .find((u) => u && u !== senderUid);

    if (!recipientUid) {
      logger.info("No recipientUid resolved for chat message", { conversationId });
      return;
    }

    const userSnap = await db.collection("users").doc(recipientUid).get();
    const fcmToken = userSnap.exists ? String((userSnap.data() || {}).fcmToken || "").trim() : "";
    if (!fcmToken) {
      logger.info("Recipient has no FCM token", { recipientUid, conversationId });
      return;
    }

    const payload = {
      token: fcmToken,
      notification: {
        title: senderName,
        body: messageText,
      },
      data: {
        type: "chat_message",
        conversationId,
        senderName,
        messageText,
        recipientUid,
      },
      android: buildAndroidPushConfig(senderName, messageText, `chat_${conversationId}`),
    };

    try {
      await getMessaging().send(payload);
    } catch (err) {
      logger.error("Failed sending chat FCM push", { conversationId, recipientUid, err: err?.message });
    }
  }
);

exports.notifyOnAssistantThreadMessage = onDocumentCreated(
  {
    document: "assistant_threads/{userId}/messages/{messageId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const msg = snap.data() || {};
    const userId = String(event.params.userId || msg.threadUserId || "").trim();
    const messageId = String(event.params.messageId || msg.messageId || "").trim();
    if (!userId) return;

    const senderUid = String(msg.senderUid || "").trim();
    const senderRole = String(msg.senderRole || "").trim().toUpperCase();
    const senderName = String(msg.senderName || "Utilisateur RELATION MG").trim().slice(0, 100);
    const messageKind = String(msg.messageKind || "MESSAGE").trim().toUpperCase();
    const isImportant = messageKind === "ANNONCE_IMPORTANTE";
    const rawTitle = String(msg.title || "").trim();
    const rawBody = String(msg.body || "Nouveau message Assistant FILANT225.").trim().slice(0, 1000);

    const messaging = getMessaging();
    const db = getDb();

    if (senderRole === "USER") {
      const notifTitle = `${senderName} · Assistant FILANT225`.slice(0, 160);
      try {
        await messaging.send({
          topic: "assistant_admin_inbox",
          notification: {
            title: notifTitle,
            body: rawBody,
          },
          data: {
            type: "admin_assistant_user_message",
            threadUserId: userId,
            openAdminAssistantThreadUserId: userId,
            messageId,
            senderName,
            body: rawBody,
          },
          android: buildAndroidPushConfig(notifTitle, rawBody, `admin_assistant_${userId}`),
        });
      } catch (err) {
        logger.error("Failed sending user->admin Assistant FCM push", {
          userId,
          messageId,
          err: err?.message,
        });
      }
      return;
    }

    if (senderRole === "ADMIN") {
      if (senderUid && senderUid === userId) {
        return;
      }
      const msgType = isImportant ? "assistant_announcement" : "assistant_admin_message";
      const safeTitle = (
        rawTitle ||
        (isImportant
          ? "Annonce importante · Assistant FILANT225"
          : "Assistant FILANT225 · RELATION MG")
      ).slice(0, 160);
      const androidConfig = buildAndroidPushConfig(safeTitle, rawBody, `assistant_${messageId || userId}`);
      const payloadData = {
        type: msgType,
        openAssistant: "true",
        messageId,
        messageKind,
        title: safeTitle,
        body: rawBody,
        recipientUid: userId,
      };

      const userSnap = await db.collection("users").doc(userId).get().catch(() => null);
      const fcmToken =
        userSnap && userSnap.exists ? String((userSnap.data() || {}).fcmToken || "").trim() : "";

      if (fcmToken) {
        try {
          await messaging.send({
            token: fcmToken,
            notification: {
              title: safeTitle,
              body: rawBody,
            },
            data: payloadData,
            android: androidConfig,
          });
          return;
        } catch (err) {
          logger.warn("Token send failed, falling back to user topic", { userId, err: err?.message });
        }
      }

      try {
        await messaging.send({
          topic: `assistant_user_${userId}`,
          notification: {
            title: safeTitle,
            body: rawBody,
          },
          data: payloadData,
          android: androidConfig,
        });
      } catch (err) {
        logger.error("Failed sending admin->user Assistant topic push", {
          userId,
          messageId,
          err: err?.message,
        });
      }
    }
  }
);

exports.notifyOnAssistantAdminMessage = onDocumentCreated(
  {
    document: "assistant_admin_messages/{messageId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    logger.info("Audit entry recorded in assistant_admin_messages; push dispatched via assistant_threads.", {
      messageId: event.params.messageId,
    });
  }
);

exports.downloadRelationMgApk = onRequest(
  {
    region: REGION,
    cors: true,
    timeoutSeconds: 60,
    memory: "256MiB",
  },
  async (req, res) => {
    if (req.method !== "GET" && req.method !== "HEAD") {
      res.status(405).send("Method Not Allowed");
      return;
    }

    try {
      const db = getDb();
      const configSnap = await db.collection("app_config").doc("android_update").get();
      if (!configSnap.exists) {
        res.status(404).send("Aucun APK de mise à jour publié.");
        return;
      }

      const config = configSnap.data() || {};
      const targetUrl = String(config.apkDownloadUrl || "").trim();
      if (targetUrl.startsWith("https://") && !targetUrl.includes("/downloadRelationMgApk")) {
        res.setHeader("Cache-Control", "no-store");
        res.redirect(302, targetUrl);
        return;
      }

      res.status(404).send("Aucun fichier APK disponible.");
    } catch (err) {
      logger.error("Failed resolving Relation MG APK", { err: err?.message });
      if (!res.headersSent) {
        res.status(500).send("Erreur lors du téléchargement de l'APK.");
      } else {
        res.end();
      }
    }
  }
);

