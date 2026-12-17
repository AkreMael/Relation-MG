package com.example.ui

import android.net.Uri
import com.example.data.BoostAdPlatform
import com.example.data.BoostDurationOption
import com.example.data.BoutiqueCategory
import com.example.data.ImmobilierTransactionMode
import com.example.data.ModerationStatus
import com.example.data.PublicationBoostPayload
import com.example.data.WorkerSelfRegistration

enum class WorkerListingTarget {
    SELF,
    RELATIVE
}

enum class RelativeWhatsappSource {
    MY_NUMBER,
    RELATIVE_NUMBER
}

enum class FormFieldKey {
    NOM,
    VILLE,
    WHATSAPP,
    DOMAINE,
    METIER,
    ZONE_AUTRE,
    PRESENTATION,
    PHOTOS,
    OPPORTUNITE,
    RELATIVE_WHATSAPP
}

fun extractIvorianLocalDigits(raw: String): String {
    val trimmed = raw.trim()
    val allDigits = trimmed.filter { it.isDigit() }
    val withoutIntlPrefix = when {
        trimmed.startsWith("+225") -> allDigits.removePrefix("225")
        allDigits.startsWith("00225") && allDigits.length > 5 -> allDigits.removePrefix("00225")
        allDigits.startsWith("225") && allDigits.length >= 11 -> allDigits.removePrefix("225")
        else -> allDigits
    }
    return withoutIntlPrefix.take(10)
}

enum class BoutiqueFieldKey {
    TITLE,
    PRICE,
    PASSAGE_PRICE,
    JOURNEE_PRICE,
    PROPERTY_TYPE,
    TRANSACTION_MODE,
    LOCATION,
    DESCRIPTION,
    SERVICES_INFO,
    PHOTOS
}

enum class PaymentFlowType {
    WORKER_PROFILE,
    BOUTIQUE_LISTING,
    PARTNERSHIP_SPACE_ACTIVATION,
    PARTNER_PUBLICATION,
    PROFESSIONAL_STUDY,
    PUBLICATION_BOOST
}

enum class BoostContactSource {
    MY_NUMBER,
    OTHER_NUMBER
}

data class BoostRequestFormState(
    val payload: PublicationBoostPayload? = null,
    val selectedPlatform: BoostAdPlatform = BoostAdPlatform.FACEBOOK,
    val selectedDuration: BoostDurationOption = BoostDurationOption.ONE_WEEK,
    val contactSource: BoostContactSource = BoostContactSource.MY_NUMBER,
    val customContactPhone: String = "",
    val websiteUrl: String = "",
    val videoFileName: String = "",
    val videoMimeType: String = "",
    val videoSizeBytes: Long = 0L,
    val videoBase64: String = "",
    val keepExistingVideo: Boolean = false,
    val editingRejectedBoostId: String? = null,
    val rejectionReasonBanner: String = "",
    val isReadingVideo: Boolean = false,
    val isRecapDialogVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val contactError: String? = null,
    val websiteError: String? = null
) {
    val hasVideoAttached: Boolean
        get() = videoFileName.isNotBlank() && (videoBase64.isNotBlank() || keepExistingVideo)

    val priceCfa: Int
        get() = selectedDuration.priceCfa

    fun resolvedPhone(accountPhone: String): String {
        return when (contactSource) {
            BoostContactSource.MY_NUMBER -> accountPhone.trim().ifBlank { payload?.phone.orEmpty().trim() }
            BoostContactSource.OTHER_NUMBER -> customContactPhone.trim()
        }
    }
}

enum class ProfessionalStudyFieldKey {
    FULL_NAME,
    CITY,
    PHONE_WHATSAPP,
    STUDY_FIELD,
    INSTITUTION,
    EDUCATION_LEVEL,
    DIPLOMA,
    SPECIALTY,
    SKILLS,
    CV
}

object ProfessionalStudyOptions {
    const val OTHER_OPTION = "Autre"

    val EDUCATION_LEVEL_OPTIONS = listOf(
        "Primaire",
        "Collège",
        "Lycée",
        "Formation professionnelle",
        "Baccalauréat",
        "BTS / DUT",
        "Licence",
        "Master",
        "Doctorat",
        OTHER_OPTION
    )

    val STUDY_FIELD_OPTIONS = listOf(
        "Informatique",
        "Comptabilité",
        "Gestion",
        "Génie civil",
        "Commerce",
        "Électricité",
        "Santé",
        "Droit",
        "Communication",
        "Agriculture",
        OTHER_OPTION
    )

    private val DIPLOMA_BY_LEVEL = mapOf(
        "Primaire" to listOf("CEPE", OTHER_OPTION),
        "Collège" to listOf("BEPC", "Niveau 3ème", OTHER_OPTION),
        "Lycée" to listOf(
            "Seconde",
            "Première",
            "Terminale A",
            "Terminale C",
            "Terminale D",
            "Terminale F",
            OTHER_OPTION
        ),
        "Formation professionnelle" to listOf(
            "CAP",
            "BEP",
            "BT",
            "CQP",
            "Certificat professionnel",
            OTHER_OPTION
        ),
        "Baccalauréat" to listOf(
            "BAC A",
            "BAC B",
            "BAC C",
            "BAC D",
            "BAC E",
            "BAC F",
            "BAC G",
            OTHER_OPTION
        ),
        "BTS / DUT" to listOf("BTS", "DUT", "DEUG", OTHER_OPTION),
        "Licence" to listOf(
            "Licence 1",
            "Licence 2",
            "Licence 3 / Licence",
            "Licence Professionnelle",
            OTHER_OPTION
        ),
        "Master" to listOf(
            "Master 1",
            "Master 2",
            "Master Professionnel",
            "Master Recherche",
            "Diplôme d'Ingénieur",
            OTHER_OPTION
        ),
        "Doctorat" to listOf("Doctorat / PhD", "Thèse en cours", OTHER_OPTION)
    )

    val DEFAULT_DIPLOMA_OPTIONS = listOf(
        "BEPC",
        "BAC A",
        "BAC C",
        "BAC D",
        "BAC F",
        "BTS",
        "Licence",
        "Master",
        "Doctorat",
        OTHER_OPTION
    )

    fun diplomaOptionsForLevel(levelOption: String): List<String> {
        return DIPLOMA_BY_LEVEL[levelOption] ?: DEFAULT_DIPLOMA_OPTIONS
    }

    fun formatCombinedEducationLevel(levelText: String, diplomaText: String): String {
        val cleanLevel = levelText.trim()
        val cleanDiploma = diplomaText.trim()
        return when {
            cleanLevel.isBlank() -> cleanDiploma
            cleanDiploma.isBlank() -> cleanLevel
            cleanDiploma.equals(cleanLevel, ignoreCase = true) -> cleanLevel
            else -> "$cleanLevel · $cleanDiploma"
        }.take(120)
    }

    fun parseStoredStudyField(raw: String): Pair<String, String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "" to ""
        val match = STUDY_FIELD_OPTIONS.firstOrNull {
            it != OTHER_OPTION && it.equals(trimmed, ignoreCase = true)
        }
        return if (match != null) match to "" else OTHER_OPTION to trimmed
    }

    data class ParsedEducationLevel(
        val levelOption: String,
        val levelCustom: String,
        val diplomaOption: String,
        val diplomaCustom: String
    )

    fun parseStoredEducationLevel(raw: String): ParsedEducationLevel {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ParsedEducationLevel("", "", "", "")
        val parts = trimmed.split(" · ", limit = 2).map { it.trim() }
        if (parts.size == 2) {
            val levelPart = parts[0]
            val diplomaPart = parts[1]
            val levelMatch = EDUCATION_LEVEL_OPTIONS.firstOrNull {
                it != OTHER_OPTION && it.equals(levelPart, ignoreCase = true)
            }
            val levelOpt = levelMatch ?: OTHER_OPTION
            val levelCustom = if (levelMatch == null) levelPart else ""
            val diplomaChoices = diplomaOptionsForLevel(levelOpt)
            val diplomaMatch = diplomaChoices.firstOrNull {
                it != OTHER_OPTION && it.equals(diplomaPart, ignoreCase = true)
            }
            val diplomaOpt = when {
                diplomaPart.isBlank() -> ""
                diplomaMatch != null -> diplomaMatch
                else -> OTHER_OPTION
            }
            val diplomaCustom = if (diplomaPart.isNotBlank() && diplomaMatch == null) diplomaPart else ""
            return ParsedEducationLevel(levelOpt, levelCustom, diplomaOpt, diplomaCustom)
        }

        val directLevelMatch = EDUCATION_LEVEL_OPTIONS.firstOrNull {
            it != OTHER_OPTION && it.equals(trimmed, ignoreCase = true)
        }
        if (directLevelMatch != null) {
            return ParsedEducationLevel(directLevelMatch, "", "", "")
        }

        for ((lvl, diplomas) in DIPLOMA_BY_LEVEL) {
            val matchedDiploma = diplomas.firstOrNull {
                it != OTHER_OPTION && it.equals(trimmed, ignoreCase = true)
            }
            if (matchedDiploma != null) {
                return ParsedEducationLevel(lvl, "", matchedDiploma, "")
            }
        }

        return ParsedEducationLevel(OTHER_OPTION, trimmed, "", "")
    }
}

data class ProfessionalStudyFormState(
    val fullName: String = "",
    val city: String = "",
    val phoneWhatsapp: String = "",
    val studyField: String = "",
    val studyFieldOption: String = "",
    val studyFieldCustom: String = "",
    val institution: String = "",
    val educationLevel: String = "",
    val educationLevelOption: String = "",
    val educationLevelCustom: String = "",
    val diplomaOption: String = "",
    val diplomaCustom: String = "",
    val specialty: String = "",
    val skills: String = "",
    val experiences: String = "",
    val description: String = "",
    val photoBase64: String = "",
    val cvFileName: String = "",
    val cvMimeType: String = "",
    val cvDataBase64: String = "",
    val cvSizeBytes: Long = 0L,
    val includeWhatsapp: Boolean = false,
    val isExpanded: Boolean = false,
    val isReadingCv: Boolean = false,
    val isValidatedForPayment: Boolean = false,
    val isPublishing: Boolean = false,
    val editingStudyId: String? = null,
    val invalidFields: Set<ProfessionalStudyFieldKey> = emptySet()
) {
    val totalFeeCfa: Int
        get() = if (includeWhatsapp) STUDY_WHATSAPP_FEE_CFA else STUDY_FEE_CFA
    val hasCvAttached: Boolean
        get() = cvFileName.isNotBlank() && cvMimeType.isNotBlank() && cvDataBase64.isNotBlank()

    val resolvedStudyField: String
        get() = when {
            studyFieldOption == ProfessionalStudyOptions.OTHER_OPTION -> studyFieldCustom.trim()
            studyFieldOption.isNotBlank() -> studyFieldOption.trim()
            else -> studyField.trim()
        }

    val resolvedEducationLevelOnly: String
        get() = when {
            educationLevelOption == ProfessionalStudyOptions.OTHER_OPTION -> educationLevelCustom.trim()
            educationLevelOption.isNotBlank() -> educationLevelOption.trim()
            else -> ""
        }

    val resolvedDiplomaOnly: String
        get() = when {
            diplomaOption == ProfessionalStudyOptions.OTHER_OPTION -> diplomaCustom.trim()
            diplomaOption.isNotBlank() -> diplomaOption.trim()
            else -> ""
        }

    val resolvedCombinedEducationLevel: String
        get() = if (educationLevelOption.isNotBlank() || diplomaOption.isNotBlank()) {
            ProfessionalStudyOptions.formatCombinedEducationLevel(
                resolvedEducationLevelOnly,
                resolvedDiplomaOnly
            )
        } else {
            educationLevel.trim()
        }

    companion object {
        const val STUDY_FEE_CFA = 290
        const val STUDY_WHATSAPP_EXTRA_CFA = 190
        const val STUDY_WHATSAPP_FEE_CFA = STUDY_FEE_CFA + STUDY_WHATSAPP_EXTRA_CFA
    }
}

data class SelectedPhoto(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long
)

data class BoutiqueFormState(
    val selectedSelectorCategory: BoutiqueCategory? = null,
    val activeCategory: BoutiqueCategory = BoutiqueCategory.AFFICHES,
    val title: String = "",
    val priceText: String = "",
    val hasPassage: Boolean = false,
    val passagePrice: String = "",
    val hasJournee: Boolean = false,
    val journeePrice: String = "",
    val propertyType: String = "",
    val transactionMode: ImmobilierTransactionMode = ImmobilierTransactionMode.A_LOUER,
    val location: String = "",
    val description: String = "",
    val servicesInfo: String = "",
    val photos: List<SelectedPhoto> = emptyList(),
    val includeWhatsapp: Boolean = false,
    val selectedPartnerId: String = "",
    val selectedPartnerName: String = "",
    val selectedPartnerLogo: String = "",
    val locationLink: String = "",
    val socialLink: String = "",
    val invalidFields: Set<BoutiqueFieldKey> = emptySet(),
    val isValidatedForPayment: Boolean = false,
    val isPublishing: Boolean = false,
    val editingListingId: String? = null
) {
    val totalFeeCfa: Int
        get() = if (includeWhatsapp) BOUTIQUE_WHATSAPP_FEE_CFA else BOUTIQUE_BASE_FEE_CFA

    companion object {
        const val BOUTIQUE_BASE_FEE_CFA = 150
        const val BOUTIQUE_WHATSAPP_EXTRA_CFA = 190
        const val BOUTIQUE_WHATSAPP_FEE_CFA = BOUTIQUE_BASE_FEE_CFA + BOUTIQUE_WHATSAPP_EXTRA_CFA
    }
}

data class FormUiState(
    val nom: String = "",
    val ville: String = "",
    val whatsapp: String = "",
    val domaine: String = "",
    val metier: String = "",
    val experience: String = "",
    val dispo: String = "Immédiatement disponible",
    val zone: String = "Partout en Côte d’Ivoire",
    val zoneAutre: String = "",
    val presentation: String = "",
    val photos: List<SelectedPhoto> = emptyList(),
    val opportunite: String = "",
    val invalidFields: Set<FormFieldKey> = emptySet(),
    val loginInvalidFields: Set<FormFieldKey> = emptySet(),
    val loginConsentChecked: Boolean = false,
    val loginConsentError: Boolean = false,
    val isValidatedForPayment: Boolean = false,
    val isPublishing: Boolean = false,
    val isSendingMessage: Boolean = false,
    val isSendingAssistantMessage: Boolean = false,
    val isProfileLoaded: Boolean = false,
    val isAccountBound: Boolean = false,
    val selfiePhotoBase64: String = "",
    val idDocTypes: Set<String> = emptySet(),
    val idRectoBase64: String = "",
    val idVersoBase64: String = "",
    val idTermsAccepted: Boolean = false,
    val idVerified: Boolean = false,
    val idStatus: String = "",
    val idRejectionReason: String = "",
    val isSecurityCodeEnabled: Boolean = false,
    val isPinCheckCompleted: Boolean = false,
    val isAppUnlocked: Boolean = true,
    val isSavingProfileAction: Boolean = false,
    val activePaymentFlow: PaymentFlowType = PaymentFlowType.WORKER_PROFILE,
    val editingProviderId: String? = null,
    val selectedPartnerId: String = "",
    val selectedPartnerName: String = "",
    val selectedPartnerLogo: String = "",
    val locationLink: String = "",
    val socialLink: String = "",
    val pendingPrePaymentConfirmationFlow: PaymentFlowType? = null,
    val workerListingTarget: WorkerListingTarget = WorkerListingTarget.SELF,
    val isWorkerChoicesExpanded: Boolean = false,
    val isWorkerFormPopupOpen: Boolean = false,
    val workerRelativeNom: String = "",
    val workerRelativeVille: String = "",
    val workerRelativeWhatsapp: String = "",
    val includeWhatsapp: Boolean = false,
    val relativeWhatsappSource: RelativeWhatsappSource = RelativeWhatsappSource.MY_NUMBER,
    val relativeWhatsappCustomNumber: String = "",
    val selfWorkerRegistration: WorkerSelfRegistration? = null,
    val boutiqueForm: BoutiqueFormState = BoutiqueFormState(),
    val professionalStudyForm: ProfessionalStudyFormState = ProfessionalStudyFormState(),
    val boostForm: BoostRequestFormState = BoostRequestFormState()
) {
    val workerFeeCfa: Int
        get() = if (includeWhatsapp) WORKER_WHATSAPP_FEE_CFA else WORKER_BASE_FEE_CFA

    companion object {
        const val WORKER_BASE_FEE_CFA = 290
        const val WORKER_WHATSAPP_EXTRA_CFA = 190
        const val WORKER_WHATSAPP_FEE_CFA = WORKER_BASE_FEE_CFA + WORKER_WHATSAPP_EXTRA_CFA
    }
    val isSelfWorkerOnlineConfirmed: Boolean
        get() = selfWorkerRegistration?.let {
            it.isOnlineConfirmed || it.status == ModerationStatus.ACCEPTEE.firestoreValue
        } == true

    val isSelfWorkerPendingValidation: Boolean
        get() = selfWorkerRegistration?.status == ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue

    val isSelfWorkerRefused: Boolean
        get() = selfWorkerRegistration?.status == ModerationStatus.REFUSEE.firestoreValue

    val isSelfWorkerLockedForNewSubmission: Boolean
        get() = isSelfWorkerOnlineConfirmed || isSelfWorkerPendingValidation

    val activeWorkerNom: String
        get() = if (workerListingTarget == WorkerListingTarget.RELATIVE) workerRelativeNom else nom

    val activeWorkerVille: String
        get() = if (workerListingTarget == WorkerListingTarget.RELATIVE) workerRelativeVille else ville

    val activeWorkerWhatsapp: String
        get() = if (workerListingTarget == WorkerListingTarget.RELATIVE) workerRelativeWhatsapp else whatsapp

    val formattedRelativeCustomWhatsapp: String
        get() {
            val digits = extractIvorianLocalDigits(relativeWhatsappCustomNumber)
            return if (digits.isBlank()) "" else "+225$digits"
        }

    val resolvedWorkerWhatsappAndCallPhone: String
        get() = if (workerListingTarget == WorkerListingTarget.RELATIVE && includeWhatsapp) {
            when (relativeWhatsappSource) {
                RelativeWhatsappSource.MY_NUMBER -> whatsapp.trim()
                RelativeWhatsappSource.RELATIVE_NUMBER -> formattedRelativeCustomWhatsapp
            }
        } else {
            whatsapp.trim()
        }
}

sealed interface StreamUiState<out T> {
    data object Loading : StreamUiState<Nothing>
    data class Success<T>(val data: T) : StreamUiState<T>
    data class Error(val message: String) : StreamUiState<Nothing>
}

data class IncomingMessageAlert(
    val conversationId: String,
    val senderName: String,
    val messagePreview: String
)

data class IncomingAssistantAlert(
    val messageId: String,
    val title: String,
    val body: String,
    val isImportant: Boolean
)

data class IncomingAdminAssistantAlert(
    val threadUserId: String,
    val messageId: String,
    val senderName: String,
    val body: String
)

sealed interface UiEvent {
    data class ShowToast(val message: String) : UiEvent
    data class ScrollToInvalidField(val field: FormFieldKey) : UiEvent
    data object NavigateToHome : UiEvent
    data object NavigateToPaiement : UiEvent
    data object NavigateToBoutiqueForm : UiEvent
    data object NavigateToBoostForm : UiEvent
    data class PublishSucceededAndOpenWave(val amountCfa: Int) : UiEvent
    data object WalletPublishSucceeded : UiEvent
    data class BoutiquePublishSucceededAndOpenWave(val amountCfa: Int) : UiEvent
    data object BoutiqueWalletPublishSucceeded : UiEvent
    data class ProfessionalStudyPublishSucceededAndOpenWave(val amountCfa: Int) : UiEvent
    data object ProfessionalStudyWalletPublishSucceeded : UiEvent
    data class BoostWaveSubmittedAndOpenWave(val amountCfa: Int) : UiEvent
    data object BoostWalletSucceeded : UiEvent
    data class InsufficientWalletBalance(val availableCfa: Long, val requiredCfa: Long) : UiEvent
    data class NavigateToChat(val conversationId: String) : UiEvent
    data object IdentityVerificationSaved : UiEvent
}
