package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object ModerationVisibility {
    const val PENDING_PAYMENT = "pending_payment"
    const val PENDING_VALIDATION = "pending_validation"
    const val PUBLIC = "public"
    const val REJECTED = "rejected"
}

enum class ModerationStatus(val firestoreValue: String, val label: String) {
    EN_ATTENTE_PAIEMENT("EN_ATTENTE_PAIEMENT", "EN ATTENTE DE PAIEMENT WAVE"),
    EN_ATTENTE_VALIDATION("EN_ATTENTE_VALIDATION", "EN ATTENTE DE VALIDATION"),
    ACCEPTEE("ACCEPTEE", "ACCEPTÉE"),
    REFUSEE("REFUSEE", "REFUSÉE");

    companion object {
        fun fromFirestore(status: String, visibility: String = ""): ModerationStatus {
            entries.firstOrNull { it.firestoreValue == status }?.let { return it }
            return when (visibility) {
                ModerationVisibility.PUBLIC -> ACCEPTEE
                ModerationVisibility.REJECTED -> REFUSEE
                ModerationVisibility.PENDING_PAYMENT -> EN_ATTENTE_PAIEMENT
                ModerationVisibility.PENDING_VALIDATION -> EN_ATTENTE_VALIDATION
                else -> EN_ATTENTE_VALIDATION
            }
        }
    }
}

val DEFAULT_REFUSAL_REASONS = listOf(
    "Photos non conformes ou floues",
    "Informations incomplètes ou imprécises",
    "Prix ou tarif incohérent",
    "Contenu non autorisé ou hors catégorie",
    "Coordonnées incorrectes"
)

@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nom: String = "",
    val ville: String = "",
    val whatsapp: String = "",
    val email: String = "",
    val phoneNormalized: String = "",
    @field:JvmField val isAccountBound: Boolean = false,
    val selfiePhotoBase64: String = "",
    val idDocTypes: List<String> = emptyList(),
    val idRectoBase64: String = "",
    val idVersoBase64: String = "",
    @field:JvmField val idTermsAccepted: Boolean = false,
    @field:JvmField val idVerified: Boolean = false,
    val idStatus: String = "",
    val idRejectionReason: String = "",
    val idReviewedBy: String = "",
    val idReviewedAt: Timestamp? = null,
    val fcmToken: String = "",
    val cguVersion: Long = 0L,
    val cguAcceptedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ServiceProvider(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val visibility: String = ModerationVisibility.PENDING_VALIDATION,
    val moderationStatus: String = ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
    val rejectionReason: String = "",
    val rejectionMessage: String = "",
    val validatedBy: String = "",
    val walletDebitTxId: String = "",
    val targetType: String = "",
    val contactPhone: String = "",
    val ownerPhone: String = "",
    val whatsappNumber: String = "",
    val whatsappSource: String = "",
    @field:JvmField val showWhatsapp: Boolean = false,
    val totalFee: Long = 290L,
    val nom: String = "",
    val ville: String = "",
    val domaine: String = "",
    val metier: String = "",
    val experience: String = "",
    val dispo: String = "",
    val zone: String = "",
    val presentation: String = "",
    val opportunite: String = "",
    val photoDataList: List<String> = emptyList(),
    val associatedPartnerId: String = "",
    val associatedPartnerName: String = "",
    val associatedPartnerLogo: String = "",
    val locationLink: String = "",
    val socialLink: String = "",
    @field:JvmField val isOnline: Boolean = true,
    val publishedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedWhatsappPhone(): String {
        return if (whatsappSource == "RELATIVE_NUMBER" && whatsappNumber.isBlank()) {
            contactPhone.ifBlank { ownerPhone }
        } else {
            whatsappNumber.ifBlank { ownerPhone }.ifBlank { contactPhone }
        }
    }
}

@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val visitorUid: String = "",
    val workerUid: String = "",
    val visitorName: String = "",
    val workerName: String = "",
    val providerId: String = "",
    val providerService: String = "",
    val lastMessageText: String = "",
    val lastSenderUid: String = "",
    val lastSenderName: String = "",
    val unreadByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun visibilityFingerprint(): String {
        return "${updatedAt?.seconds ?: 0L}_${updatedAt?.nanoseconds ?: 0}|$lastSenderUid|$lastMessageText"
    }
}

@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class BoutiqueCategory(val firestoreValue: String, val maxPhotos: Int) {
    AFFICHES("AFFICHES", 2),
    LOCATION("LOCATION", 2),
    VENTE("VENTE", 2),
    IMMOBILIER("IMMOBILIER", 3),
    RESIDENCE("RESIDENCE", 3),
    HOTEL("HOTEL", 3),
    RESTAURANT("RESTAURANT", 3);

    companion object {
        fun fromFirestore(value: String): BoutiqueCategory {
            return entries.firstOrNull { it.firestoreValue == value } ?: AFFICHES
        }
    }
}

enum class ImmobilierTransactionMode(val firestoreValue: String) {
    A_LOUER("A_LOUER"),
    A_VENDRE("A_VENDRE");

    companion object {
        fun fromFirestore(value: String): ImmobilierTransactionMode? {
            return entries.firstOrNull { it.firestoreValue == value }
        }
    }
}

@IgnoreExtraProperties
data class BoutiqueListing(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val visibility: String = ModerationVisibility.PENDING_VALIDATION,
    val moderationStatus: String = ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
    val rejectionReason: String = "",
    val rejectionMessage: String = "",
    val validatedBy: String = "",
    val walletDebitTxId: String = "",
    val category: String = "",
    val title: String = "",
    val description: String = "",
    val priceText: String = "",
    val propertyType: String = "",
    val transactionType: String = "",
    val location: String = "",
    @field:JvmField val hasPassage: Boolean = false,
    val passagePrice: String = "",
    @field:JvmField val hasJournee: Boolean = false,
    val journeePrice: String = "",
    val servicesInfo: String = "",
    val contactPhone: String = "",
    @field:JvmField val showWhatsapp: Boolean = false,
    val totalFee: Long = 150L,
    val photoDataList: List<String> = emptyList(),
    val associatedPartnerId: String = "",
    val associatedPartnerName: String = "",
    val associatedPartnerLogo: String = "",
    val locationLink: String = "",
    val socialLink: String = "",
    val publishedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ProfessionalStudyProfile(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val visibility: String = ModerationVisibility.PENDING_VALIDATION,
    val moderationStatus: String = ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
    val rejectionReason: String = "",
    val rejectionMessage: String = "",
    val validatedBy: String = "",
    val walletDebitTxId: String = "",
    val fullName: String = "",
    val city: String = "",
    val phoneWhatsapp: String = "",
    val ownerPhone: String = "",
    @field:JvmField val showWhatsapp: Boolean = false,
    val studyField: String = "",
    val institution: String = "",
    val educationLevel: String = "",
    val specialty: String = "",
    val skills: String = "",
    val experiences: String = "",
    val description: String = "",
    val photoBase64: String = "",
    val cvFileName: String = "",
    val cvMimeType: String = "",
    val cvDataBase64: String = "",
    val feeCfa: Long = STUDY_FEE_CFA,
    val publishedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val STUDY_FEE_CFA = 290L
    }
}

object WorkerProviderTargetType {
    const val SELF = "SELF"
    const val RELATIVE = "RELATIVE"
}

@IgnoreExtraProperties
data class WorkerSelfRegistration(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val providerId: String = "",
    val status: String = ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
    @field:JvmField val isOnlineConfirmed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class UserDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nom: String = "",
    val ville: String = "",
    val whatsapp: String = "",
    val email: String = "",
    @field:JvmField val hasFcmToken: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object AssistantAdminTargetType {
    const val SINGLE = "SINGLE"
    const val MULTI = "MULTI"
    const val ALL = "ALL"
}

object AssistantAdminMessageKind {
    const val MESSAGE = "MESSAGE"
    const val ANNONCE_IMPORTANTE = "ANNONCE_IMPORTANTE"
}

@IgnoreExtraProperties
data class AssistantAdminMessage(
    @DocumentId val id: String = "",
    val messageId: String = "",
    val senderUid: String = "",
    val senderName: String = "Administration RELATION MG",
    val targetType: String = AssistantAdminTargetType.SINGLE,
    val recipientUids: List<String> = emptyList(),
    val recipientLabels: List<String> = emptyList(),
    val messageKind: String = AssistantAdminMessageKind.MESSAGE,
    val title: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveTimestampMs(): Long {
        val ts = createdAt ?: updatedAt ?: return 0L
        return ts.seconds * 1000L + (ts.nanoseconds / 1_000_000L)
    }
}

object AssistantSenderRole {
    const val USER = "USER"
    const val ADMIN = "ADMIN"
}

@IgnoreExtraProperties
data class AssistantThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userVille: String = "",
    val userWhatsapp: String = "",
    val userEmail: String = "",
    val lastMessageText: String = "",
    val lastMessageKind: String = AssistantAdminMessageKind.MESSAGE,
    val lastMessageTitle: String = "",
    val lastSenderUid: String = "",
    val lastSenderRole: String = AssistantSenderRole.USER,
    val lastSenderName: String = "",
    val unreadCountForUser: Long = 0L,
    val unreadCountForAdmin: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveUpdatedMs(): Long {
        val ts = updatedAt ?: createdAt ?: return 0L
        return ts.seconds * 1000L + (ts.nanoseconds / 1_000_000L)
    }
}

@IgnoreExtraProperties
data class AssistantMessage(
    @DocumentId val id: String = "",
    val messageId: String = "",
    val threadUserId: String = "",
    val senderUid: String = "",
    val senderRole: String = AssistantSenderRole.USER,
    val senderName: String = "",
    val messageKind: String = AssistantAdminMessageKind.MESSAGE,
    val title: String = "",
    val body: String = "",
    val boostRequestId: String = "",
    val boostStatus: String = "",
    val boostPlatform: String = "",
    val boostedPublicationUrl: String = "",
    val paymentId: String = "",
    val paymentDossierType: String = "",
    val paymentPartnerId: String = "",
    val paymentTargetId: String = "",
    val paymentAmountCfa: Long = 0L,
    val paymentStatus: String = "",
    val paymentRejectionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun effectiveTimestampMs(): Long {
        val ts = createdAt ?: return 0L
        return ts.seconds * 1000L + (ts.nanoseconds / 1_000_000L)
    }

    fun hasPaymentDossier(): Boolean {
        return paymentDossierType.isNotBlank() || paymentId.isNotBlank() || paymentTargetId.isNotBlank()
    }
}



