package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PartnerActivityType(
    val firestoreValue: String,
    val title: String,
    val shortLabel: String
) {
    ENTREPRISE(
        firestoreValue = "ENTREPRISE",
        title = "Entreprise",
        shortLabel = "Entreprise"
    ),
    AGENCE_IMMOBILIERE(
        firestoreValue = "AGENCE_IMMOBILIERE",
        title = "Agence immobilière (maisons, terrains, appartements et autres biens immobiliers)",
        shortLabel = "Agence immobilière"
    ),
    AGENCE_AUTOMOBILE(
        firestoreValue = "AGENCE_AUTOMOBILE",
        title = "Agence automobile (vente, achat, location de véhicules)",
        shortLabel = "Agence automobile"
    ),
    AUTRE(
        firestoreValue = "AUTRE",
        title = "Autre type d'agence ou d'entreprise",
        shortLabel = "Autre partenaire"
    );

    companion object {
        fun fromFirestore(value: String): PartnerActivityType {
            return entries.firstOrNull { it.firestoreValue == value } ?: ENTREPRISE
        }
    }
}

enum class PartnershipRequestStatus(val firestoreValue: String, val label: String) {
    EN_ATTENTE("EN_ATTENTE", "En attente"),
    ACCEPTEE("ACCEPTEE", "Acceptée"),
    REFUSEE("REFUSEE", "Refusée");

    companion object {
        fun fromFirestore(value: String): PartnershipRequestStatus {
            return entries.firstOrNull { it.firestoreValue == value } ?: EN_ATTENTE
        }
    }
}

enum class PartnershipPaymentStatus(val firestoreValue: String, val label: String) {
    AUCUN("AUCUN", "Aucun"),
    EN_ATTENTE_WAVE("EN_ATTENTE_WAVE", "En attente de confirmation Wave"),
    CONFIRME("CONFIRME", "Confirmé"),
    REJETE("REJETE", "Rejeté");

    companion object {
        fun fromFirestore(value: String): PartnershipPaymentStatus {
            return entries.firstOrNull { it.firestoreValue == value } ?: EN_ATTENTE_WAVE
        }
    }
}

enum class PartnershipPaymentType(val firestoreValue: String, val label: String) {
    MISE_EN_LIGNE_PARTENAIRE("MISE_EN_LIGNE_PARTENAIRE", "Mise en ligne partenaire (290 F CFA)"),
    ACTIVATION_ESPACE("ACTIVATION_ESPACE", "Mise en ligne + Mon Espace"),
    PUBLICATION_PARTENAIRE("PUBLICATION_PARTENAIRE", "Publication partenaire (150 F CFA)");

    companion object {
        fun fromFirestore(value: String): PartnershipPaymentType {
            return entries.firstOrNull { it.firestoreValue == value } ?: PUBLICATION_PARTENAIRE
        }
    }
}

@IgnoreExtraProperties
data class PartnershipFormFieldSpec(
    val id: String = "",
    val label: String = "",
    val placeholder: String = "",
    val fieldType: String = "TEXT", // TEXT, MULTILINE, PHONE, EMAIL, URL
    val requiredField: Boolean = false,
    val privateField: Boolean = false,
    val systemKey: String = "",
    val sortOrder: Int = 0
)

@IgnoreExtraProperties
data class PartnershipFormConfig(
    @DocumentId val id: String = "",
    val activityType: String = PartnerActivityType.ENTREPRISE.firestoreValue,
    val fields: List<PartnershipFormFieldSpec> = emptyList(),
    val spaceActivationFeeCfa: Long = DEFAULT_SPACE_ACTIVATION_FEE_CFA,
    val publicationFeeCfa: Long = DEFAULT_PUBLICATION_FEE_CFA,
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DEFAULT_PARTNER_LISTING_FEE_CFA = 290L
        const val DEFAULT_SPACE_ACTIVATION_FEE_CFA = 1000L
        const val DEFAULT_PUBLICATION_FEE_CFA = 150L
        const val PUBLICATION_WHATSAPP_EXTRA_CFA = 190L
        const val PUBLICATION_WITH_WHATSAPP_FEE_CFA = DEFAULT_PUBLICATION_FEE_CFA + PUBLICATION_WHATSAPP_EXTRA_CFA
        const val PARTNER_REWARD_PER_PUBLICATION_CFA = 150L
        const val MAX_PARTNERSHIPS_PER_USER = 2L
    }
}

@IgnoreExtraProperties
data class PartnershipRequest(
    @DocumentId val id: String = "",
    val partnerId: String = "",
    val ownerUid: String = "",
    val activityType: String = PartnerActivityType.ENTREPRISE.firestoreValue,
    val companyName: String = "",
    val managerName: String = "",
    val city: String = "",
    val phone: String = "",
    val spaceRequested: Boolean = false,
    val activationFeeCfa: Long = 0L,
    val status: String = PartnershipRequestStatus.EN_ATTENTE.firestoreValue,
    val adminNote: String = "",
    val rejectionReason: String = "",
    val rejectionMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PartnershipQuota(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val createdCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PartnerPrivateProfile(
    @DocumentId val id: String = "",
    val partnerId: String = "",
    val ownerUid: String = "",
    val activityType: String = PartnerActivityType.ENTREPRISE.firestoreValue,
    val companyName: String = "",
    val managerName: String = "",
    val address: String = "",
    val city: String = "",
    val phone: String = "",
    val gmail: String = "",
    val allowPublicGmail: Boolean = false,
    val privateExtraFields: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PartnerPublicProfile(
    @DocumentId val id: String = "",
    val partnerId: String = "",
    val ownerUid: String = "",
    val activityType: String = PartnerActivityType.ENTREPRISE.firestoreValue,
    val companyName: String = "",
    val activityLabel: String = "",
    val city: String = "",
    val publicDescription: String = "",
    val offeredServices: String = "",
    val offeredProducts: String = "",
    val publicPhone: String = "",
    val publicGmail: String = "",
    val allowPublicGmail: Boolean = false,
    val website: String = "",
    val otherContacts: String = "",
    val logoBase64: String = "",
    val publicExtraFields: Map<String, String> = emptyMap(),
    val publicActive: Boolean = false,
    val spaceEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PartnerSpace(
    @DocumentId val id: String = "",
    val partnerId: String = "",
    val ownerUid: String = "",
    val activityType: String = PartnerActivityType.ENTREPRISE.firestoreValue,
    val companyName: String = "",
    val spaceEnabled: Boolean = false,
    val activationFeeCfa: Long = 0L,
    val activationPaymentStatus: String = PartnershipPaymentStatus.AUCUN.firestoreValue,
    val activationPaymentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PartnerPublication(
    @DocumentId val id: String = "",
    val partnerId: String = "",
    val ownerUid: String = "",
    val companyName: String = "",
    val activityType: String = PartnerActivityType.ENTREPRISE.firestoreValue,
    val categoryTag: String = "",
    val title: String = "",
    val description: String = "",
    val hasPrice: Boolean = true,
    val priceText: String = "",
    val city: String = "",
    val contactPhone: String = "",
    val ownerPhone: String = "",
    @field:JvmField val showWhatsapp: Boolean = false,
    val photoDataList: List<String> = emptyList(),
    val associatedPartnerId: String = "",
    val associatedPartnerName: String = "",
    val associatedPartnerLogo: String = "",
    val locationLink: String = "",
    val socialLink: String = "",
    val extraDetails: Map<String, String> = emptyMap(),
    val visibility: String = "pending_payment",
    val moderationStatus: String = ModerationStatus.EN_ATTENTE_PAIEMENT.firestoreValue,
    val rejectionReason: String = "",
    val rejectionMessage: String = "",
    val validatedBy: String = "",
    val hiddenByAdmin: Boolean = false,
    val feeCfa: Long = PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA,
    val paymentId: String = "",
    val paymentStatus: String = PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
    val publishedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PartnershipPayment(
    @DocumentId val id: String = "",
    val partnerId: String = "",
    val ownerUid: String = "",
    val companyName: String = "",
    val type: String = PartnershipPaymentType.PUBLICATION_PARTENAIRE.firestoreValue,
    val publicationId: String = "",
    val amountCfa: Long = PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA,
    val status: String = PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
    val waveReference: String = "",
    val confirmedBy: String = "",
    val rejectionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object PaymentDossierTypes {
    const val MISE_EN_LIGNE_PARTENAIRE = "MISE_EN_LIGNE_PARTENAIRE"
    const val ACTIVATION_ESPACE = "ACTIVATION_ESPACE"
    const val PUBLICATION_PARTENAIRE = "PUBLICATION_PARTENAIRE"
    const val PUBLICATION_BOOST = "PUBLICATION_BOOST"
}

val DEFAULT_PAYMENT_REFUSAL_REASONS = listOf(
    "Paiement non reçu sur Wave",
    "Montant envoyé insuffisant ou incorrect",
    "Référence Wave invalide ou introuvable",
    "Transaction déjà utilisée ou en double",
    "Preuve de paiement incomplète"
)

object PartnerWalletTransactionType {
    const val CREDIT = "CREDIT"
    const val DEBIT = "DEBIT"
}

object PartnerWalletSourceType {
    const val PROVIDER = "PROVIDER"
    const val BOUTIQUE = "BOUTIQUE"
    const val PARTNER_PUBLICATION = "PARTNER_PUBLICATION"
    const val PARTNERSHIP_ONBOARDING = "PARTNERSHIP_ONBOARDING"
    const val PROFESSIONAL_STUDY = "PROFESSIONAL_STUDY"
    const val PUBLICATION_BOOST = "PUBLICATION_BOOST"

    fun labelFor(
        sourceType: String,
        transactionType: String = PartnerWalletTransactionType.CREDIT
    ): String {
        return if (transactionType == PartnerWalletTransactionType.DEBIT) {
            when (sourceType) {
                PROVIDER -> "Paiement profil prestataire"
                BOUTIQUE -> "Paiement annonce boutique"
                PARTNER_PUBLICATION -> "Paiement publication partenaire"
                PARTNERSHIP_ONBOARDING -> "Paiement dossier partenaire"
                PROFESSIONAL_STUDY -> "Paiement profil professionnel (Nouvelle étude)"
                PUBLICATION_BOOST -> "Paiement boostage de publication"
                else -> "Paiement avec portefeuille"
            }
        } else {
            when (sourceType) {
                PROVIDER -> "Publication prestataire"
                BOUTIQUE -> "Annonce boutique"
                PARTNER_PUBLICATION -> "Publication espace partenaire"
                PARTNERSHIP_ONBOARDING -> "Dossier partenaire"
                PROFESSIONAL_STUDY -> "Profil professionnel (Nouvelle étude)"
                PUBLICATION_BOOST -> "Boostage de publication"
                else -> "Publication associée"
            }
        }
    }
}

class InsufficientWalletBalanceException(
    val availableCfa: Long,
    val requiredCfa: Long
) : IllegalStateException(
    "SOLDE INSUFFISANT ! Souhaitez-vous effectuer un paiement direct pour valider votre publication ?"
)

@IgnoreExtraProperties
data class PartnerWallet(
    @DocumentId val id: String = "",
    val partnerId: String = "",
    val ownerUid: String = "",
    val companyName: String = "",
    val balanceCfa: Long = 0L,
    val totalEarnedCfa: Long = 0L,
    val creditedPublicationsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class PartnerWalletTransaction(
    @DocumentId val id: String = "",
    val partnerId: String = "",
    val partnerOwnerUid: String = "",
    val transactionType: String = PartnerWalletTransactionType.CREDIT,
    val amountCfa: Long = PartnershipFormConfig.PARTNER_REWARD_PER_PUBLICATION_CFA,
    val sourceType: String = "",
    val sourcePublicationId: String = "",
    val sourceTitle: String = "",
    val creditedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

object DefaultPartnershipFormSchemas {
    const val KEY_COMPANY_NAME = "companyName"
    const val KEY_MANAGER_NAME = "managerName"
    const val KEY_ACTIVITY_LABEL = "activityLabel"
    const val KEY_CITY = "city"
    const val KEY_ADDRESS = "address"
    const val KEY_PHONE = "phone"
    const val KEY_GMAIL = "gmail"
    const val KEY_DESCRIPTION = "publicDescription"
    const val KEY_SERVICES = "offeredServices"
    const val KEY_PRODUCTS = "offeredProducts"
    const val KEY_WEBSITE = "website"
    const val KEY_OTHER_CONTACTS = "otherContacts"

    fun defaultConfigFor(type: PartnerActivityType): PartnershipFormConfig {
        val base = mutableListOf(
            PartnershipFormFieldSpec(
                id = KEY_COMPANY_NAME,
                label = when (type) {
                    PartnerActivityType.AGENCE_IMMOBILIERE -> "Nom de l'agence immobilière"
                    PartnerActivityType.AGENCE_AUTOMOBILE -> "Nom de l'agence automobile"
                    PartnerActivityType.ENTREPRISE -> "Nom de l'entreprise"
                    PartnerActivityType.AUTRE -> "Nom de l'entreprise ou structure"
                },
                placeholder = "Ex. : Prestige Services CI",
                fieldType = "TEXT",
                requiredField = true,
                privateField = false,
                systemKey = KEY_COMPANY_NAME,
                sortOrder = 1
            ),
            PartnershipFormFieldSpec(
                id = KEY_MANAGER_NAME,
                label = "Nom complet du responsable",
                placeholder = "Nom et prénom du gérant ou directeur",
                fieldType = "TEXT",
                requiredField = true,
                privateField = true,
                systemKey = KEY_MANAGER_NAME,
                sortOrder = 2
            ),
            PartnershipFormFieldSpec(
                id = KEY_ACTIVITY_LABEL,
                label = "Spécialité / Sous-type d'activité",
                placeholder = when (type) {
                    PartnerActivityType.AGENCE_IMMOBILIERE -> "Ex. : Promotion, location & vente immobilière"
                    PartnerActivityType.AGENCE_AUTOMOBILE -> "Ex. : Concessionnaire, location & entretien auto"
                    PartnerActivityType.ENTREPRISE -> "Ex. : BTP, Informatique, Logistique, Restauration…"
                    PartnerActivityType.AUTRE -> "Ex. : Agence de voyage, cabinet conseil, école…"
                },
                fieldType = "TEXT",
                requiredField = true,
                privateField = false,
                systemKey = KEY_ACTIVITY_LABEL,
                sortOrder = 3
            ),
            PartnershipFormFieldSpec(
                id = KEY_CITY,
                label = "Ville / Zone principale",
                placeholder = "Ex. : Abidjan Cocody, Bouaké, San-Pédro…",
                fieldType = "TEXT",
                requiredField = true,
                privateField = false,
                systemKey = KEY_CITY,
                sortOrder = 4
            ),
            PartnershipFormFieldSpec(
                id = KEY_ADDRESS,
                label = "Adresse complète / Siège (usage administratif privé)",
                placeholder = "Quartier, rue, lot, repère précis",
                fieldType = "TEXT",
                requiredField = true,
                privateField = true,
                systemKey = KEY_ADDRESS,
                sortOrder = 5
            ),
            PartnershipFormFieldSpec(
                id = KEY_PHONE,
                label = "Téléphone de contact",
                placeholder = "Ex. : 0700000000",
                fieldType = "PHONE",
                requiredField = true,
                privateField = false,
                systemKey = KEY_PHONE,
                sortOrder = 6
            ),
            PartnershipFormFieldSpec(
                id = KEY_GMAIL,
                label = "Adresse Gmail (optionnelle)",
                placeholder = "contact.entreprise@gmail.com",
                fieldType = "EMAIL",
                requiredField = false,
                privateField = false,
                systemKey = KEY_GMAIL,
                sortOrder = 7
            ),
            PartnershipFormFieldSpec(
                id = KEY_DESCRIPTION,
                label = "Présentation publique de votre activité",
                placeholder = "Décrivez clairement votre entreprise et vos atouts pour les visiteurs…",
                fieldType = "MULTILINE",
                requiredField = true,
                privateField = false,
                systemKey = KEY_DESCRIPTION,
                sortOrder = 8
            ),
            PartnershipFormFieldSpec(
                id = KEY_SERVICES,
                label = "Services proposés",
                placeholder = "Listez vos prestations principales",
                fieldType = "MULTILINE",
                requiredField = true,
                privateField = false,
                systemKey = KEY_SERVICES,
                sortOrder = 9
            ),
            PartnershipFormFieldSpec(
                id = KEY_PRODUCTS,
                label = when (type) {
                    PartnerActivityType.AGENCE_IMMOBILIERE -> "Biens immobiliers proposés (Maisons, Terrains, Appartements…)"
                    PartnerActivityType.AGENCE_AUTOMOBILE -> "Véhicules & produits proposés"
                    else -> "Produits ou biens proposés"
                },
                placeholder = when (type) {
                    PartnerActivityType.AGENCE_IMMOBILIERE -> "Ex. : Villas duplex, terrains titrés, studios meublés…"
                    PartnerActivityType.AGENCE_AUTOMOBILE -> "Ex. : Berlines, SUV 4x4, utilitaires, pièces…"
                    else -> "Facultatif si vous proposez uniquement des services"
                },
                fieldType = "MULTILINE",
                requiredField = type == PartnerActivityType.AGENCE_IMMOBILIERE,
                privateField = false,
                systemKey = KEY_PRODUCTS,
                sortOrder = 10
            ),
            PartnershipFormFieldSpec(
                id = KEY_WEBSITE,
                label = "Site web (si disponible)",
                placeholder = "https://www.votre-site.ci",
                fieldType = "URL",
                requiredField = false,
                privateField = false,
                systemKey = KEY_WEBSITE,
                sortOrder = 11
            ),
            PartnershipFormFieldSpec(
                id = KEY_OTHER_CONTACTS,
                label = "Autres contacts (WhatsApp, ligne fixe…)",
                placeholder = "Facultatif",
                fieldType = "TEXT",
                requiredField = false,
                privateField = false,
                systemKey = KEY_OTHER_CONTACTS,
                sortOrder = 12
            )
        )

        when (type) {
            PartnerActivityType.ENTREPRISE -> {
                base += PartnershipFormFieldSpec(
                    id = "rccm_admin",
                    label = "N° RCCM / Registre de commerce (optionnel, privé)",
                    placeholder = "Ex. : CI-ABJ-2026-B-0000",
                    fieldType = "TEXT",
                    requiredField = false,
                    privateField = true,
                    sortOrder = 13
                )
            }
            PartnerActivityType.AGENCE_IMMOBILIERE -> {
                base += PartnershipFormFieldSpec(
                    id = "immo_operations",
                    label = "Opérations immobilières proposées",
                    placeholder = "Ex. : Vente de terrains, Location d'appartements, Syndic…",
                    fieldType = "TEXT",
                    requiredField = true,
                    privateField = false,
                    sortOrder = 13
                )
                base += PartnershipFormFieldSpec(
                    id = "immo_zones",
                    label = "Zones couvertes",
                    placeholder = "Ex. : Cocody, Marcory, Bingerville, Grand-Bassam",
                    fieldType = "TEXT",
                    requiredField = true,
                    privateField = false,
                    sortOrder = 14
                )
                base += PartnershipFormFieldSpec(
                    id = "immo_agrement",
                    label = "Agrément ou référence fiscale (privé, optionnel)",
                    placeholder = "Réservé à l'administration",
                    fieldType = "TEXT",
                    requiredField = false,
                    privateField = true,
                    sortOrder = 15
                )
            }
            PartnerActivityType.AGENCE_AUTOMOBILE -> {
                base += PartnershipFormFieldSpec(
                    id = "auto_operations",
                    label = "Prestations automobiles",
                    placeholder = "Ex. : Vente neufs/occasion, Achat, Location avec/sans chauffeur",
                    fieldType = "TEXT",
                    requiredField = true,
                    privateField = false,
                    sortOrder = 13
                )
                base += PartnershipFormFieldSpec(
                    id = "auto_brands",
                    label = "Marques ou catégories de véhicules",
                    placeholder = "Ex. : Toyota, Hyundai, Mercedes, Utilitaires…",
                    fieldType = "TEXT",
                    requiredField = false,
                    privateField = false,
                    sortOrder = 14
                )
                base += PartnershipFormFieldSpec(
                    id = "auto_rccm",
                    label = "N° RCCM / Licence transport (privé, optionnel)",
                    placeholder = "Réservé à l'administration",
                    fieldType = "TEXT",
                    requiredField = false,
                    privateField = true,
                    sortOrder = 15
                )
            }
            PartnerActivityType.AUTRE -> {
                base += PartnershipFormFieldSpec(
                    id = "autre_precisions",
                    label = "Précisions complémentaires sur votre offre",
                    placeholder = "Horaires, conditions particulières, avantages clients…",
                    fieldType = "MULTILINE",
                    requiredField = false,
                    privateField = false,
                    sortOrder = 13
                )
            }
        }

        return PartnershipFormConfig(
            id = type.firestoreValue,
            activityType = type.firestoreValue,
            fields = base.sortedBy { it.sortOrder },
            spaceActivationFeeCfa = PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA,
            publicationFeeCfa = PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA,
            updatedByUid = "system"
        )
    }

    fun allDefaultConfigs(): Map<PartnerActivityType, PartnershipFormConfig> {
        return PartnerActivityType.entries.associateWith { defaultConfigFor(it) }
    }
}

data class OwnedPartnerSpaceEntry(
    val partnerId: String,
    val publicProfile: PartnerPublicProfile,
    val partnerSpace: PartnerSpace?,
    val isActivated: Boolean
)

object PartnerSpaceResolver {
    fun resolveOwnedSpaces(
        requests: List<PartnershipRequest>,
        publicProfiles: List<PartnerPublicProfile>,
        spaces: List<PartnerSpace>,
        fallbackPublicPartners: List<PartnerPublicProfile> = emptyList(),
        currentUserId: String = ""
    ): List<OwnedPartnerSpaceEntry> {
        val publicById = linkedMapOf<String, PartnerPublicProfile>()
        publicProfiles.forEach { if (it.partnerId.isNotBlank()) publicById[it.partnerId] = it }
        if (currentUserId.isNotBlank()) {
            fallbackPublicPartners
                .filter { it.ownerUid == currentUserId && it.partnerId.isNotBlank() }
                .forEach { publicById.putIfAbsent(it.partnerId, it) }
        }
        val spaceById = spaces.filter { it.partnerId.isNotBlank() }.associateBy { it.partnerId }
        val reqById = requests.filter { it.partnerId.isNotBlank() }.associateBy { it.partnerId }

        val orderedPartnerIds = buildList {
            spaces.forEach { if (it.partnerId.isNotBlank() && it.partnerId !in this) add(it.partnerId) }
            publicProfiles.forEach { if (it.partnerId.isNotBlank() && it.partnerId !in this) add(it.partnerId) }
            requests.forEach { if (it.partnerId.isNotBlank() && it.partnerId !in this) add(it.partnerId) }
        }

        return orderedPartnerIds.mapNotNull { partnerId ->
            val space = spaceById[partnerId]
            val pub = publicById[partnerId]
            val req = reqById[partnerId]
            val isActivated = space?.spaceEnabled == true || pub?.spaceEnabled == true
            val resolvedProfile = pub ?: if (space != null || req != null) {
                PartnerPublicProfile(
                    id = partnerId,
                    partnerId = partnerId,
                    ownerUid = space?.ownerUid?.ifBlank { req?.ownerUid.orEmpty() } ?: req?.ownerUid.orEmpty(),
                    activityType = space?.activityType?.ifBlank { req?.activityType.orEmpty() }
                        ?: req?.activityType.orEmpty(),
                    companyName = space?.companyName?.ifBlank { req?.companyName.orEmpty() }
                        ?: req?.companyName.orEmpty(),
                    city = req?.city.orEmpty(),
                    publicPhone = req?.phone.orEmpty(),
                    spaceEnabled = isActivated
                )
            } else {
                null
            }
            resolvedProfile?.let {
                OwnedPartnerSpaceEntry(
                    partnerId = partnerId,
                    publicProfile = it,
                    partnerSpace = space,
                    isActivated = isActivated
                )
            }
        }
    }

    fun resolveActivatedSpaces(
        requests: List<PartnershipRequest>,
        publicProfiles: List<PartnerPublicProfile>,
        spaces: List<PartnerSpace>,
        fallbackPublicPartners: List<PartnerPublicProfile> = emptyList(),
        currentUserId: String = ""
    ): List<OwnedPartnerSpaceEntry> = resolveOwnedSpaces(
        requests = requests,
        publicProfiles = publicProfiles,
        spaces = spaces,
        fallbackPublicPartners = fallbackPublicPartners,
        currentUserId = currentUserId
    ).filter { it.isActivated }
}
