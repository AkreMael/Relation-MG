package com.example.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Date

fun computeOneMonthExpirationDate(startDate: Date): Date {
    val calendar = Calendar.getInstance()
    calendar.time = startDate
    calendar.add(Calendar.MONTH, 1)
    return calendar.time
}

fun computeOneMonthExpirationTimestamp(startDate: Date = Date()): Timestamp {
    return Timestamp(computeOneMonthExpirationDate(startDate))
}

fun isPublicationExpired(
    visibility: String,
    moderationStatus: String,
    publishedAt: Timestamp?,
    expiresAt: Timestamp?,
    createdAt: Timestamp?,
    updatedAt: Timestamp?,
    nowMillis: Long = System.currentTimeMillis()
): Boolean {
    if (visibility != ModerationVisibility.PUBLIC) return false
    val status = ModerationStatus.fromFirestore(moderationStatus, visibility)
    if (status != ModerationStatus.ACCEPTEE) return false

    val deadlineMs = when {
        expiresAt != null -> expiresAt.toDate().time
        publishedAt != null -> computeOneMonthExpirationDate(publishedAt.toDate()).time
        createdAt != null -> computeOneMonthExpirationDate(createdAt.toDate()).time
        updatedAt != null -> computeOneMonthExpirationDate(updatedAt.toDate()).time
        else -> return false
    }
    return nowMillis >= deadlineMs
}

fun DocumentSnapshot.isDocumentExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (!exists()) return false
    return isPublicationExpired(
        visibility = getString("visibility").orEmpty(),
        moderationStatus = getString("moderationStatus").orEmpty(),
        publishedAt = getTimestamp("publishedAt"),
        expiresAt = getTimestamp("expiresAt"),
        createdAt = getTimestamp("createdAt"),
        updatedAt = getTimestamp("updatedAt"),
        nowMillis = nowMillis
    )
}

fun ServiceProvider.isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
    return isPublicationExpired(
        visibility = visibility,
        moderationStatus = moderationStatus,
        publishedAt = publishedAt,
        expiresAt = expiresAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        nowMillis = nowMillis
    )
}

fun BoutiqueListing.isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
    return isPublicationExpired(
        visibility = visibility,
        moderationStatus = moderationStatus,
        publishedAt = publishedAt,
        expiresAt = expiresAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        nowMillis = nowMillis
    )
}

fun ProfessionalStudyProfile.isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
    return isPublicationExpired(
        visibility = visibility,
        moderationStatus = moderationStatus,
        publishedAt = publishedAt,
        expiresAt = expiresAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        nowMillis = nowMillis
    )
}

fun PartnerPublication.isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
    return isPublicationExpired(
        visibility = visibility,
        moderationStatus = moderationStatus,
        publishedAt = publishedAt,
        expiresAt = expiresAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        nowMillis = nowMillis
    )
}

@Composable
fun rememberCurrentEpochMs(refreshIntervalMs: Long = 30_000L): Long {
    val currentTime by produceState(initialValue = System.currentTimeMillis(), refreshIntervalMs) {
        while (true) {
            value = System.currentTimeMillis()
            delay(refreshIntervalMs)
        }
    }
    return currentTime
}
