package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class PartnershipSubmissionOutcome(
    val partnerId: String,
    val activationPaymentId: String,
    val amountCfa: Long
)

data class PendingPublicationOutcome(
    val publicationId: String,
    val paymentId: String
)

class PartnershipRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("L'utilisateur doit être connecté.")
    }

    private fun Timestamp?.toEpochNanos(): Long {
        if (this == null) return 0L
        return seconds * 1_000_000_000L + nanoseconds.toLong()
    }

    fun isCurrentUserPrimaryAdminEmail(): Boolean {
        val email = auth.currentUser?.email?.trim()?.lowercase().orEmpty()
        return email == ADMIN_EMAIL
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.email?.trim()?.lowercase() == ADMIN_EMAIL) {
            return true
        }
        return try {
            val snap = db.collection(COLLECTION_ADMINS).document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeFormConfigs(): Flow<Map<PartnerActivityType, PartnershipFormConfig>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_FORM_CONFIGS)
                .snapshots()
                .map { snapshot ->
                    val merged = DefaultPartnershipFormSchemas.allDefaultConfigs().toMutableMap()
                    for (doc in snapshot.documents) {
                        val parsed = runCatching {
                            doc.toObject(
                                PartnershipFormConfig::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }.getOrNull() ?: continue
                        val type = PartnerActivityType.fromFirestore(
                            parsed.activityType.ifBlank { doc.id }
                        )
                        val cleanFields = if (parsed.fields.isNotEmpty()) {
                            parsed.fields.sortedBy { it.sortOrder }
                        } else {
                            merged.getValue(type).fields
                        }
                        merged[type] = parsed.copy(
                            id = doc.id,
                            activityType = type.firestoreValue,
                            fields = cleanFields
                        )
                    }
                    merged.toMap()
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeFormConfigs", error)
        emit(DefaultPartnershipFormSchemas.allDefaultConfigs())
    }

    fun observePublicPartners(): Flow<List<PartnerPublicProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_PUBLIC)
                .whereEqualTo("publicActive", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            PartnerPublicProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { it.createdAt.toEpochNanos() }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observePublicPartners", error)
        throw error
    }

    fun observePartnerPublicPublications(partnerId: String): Flow<List<PartnerPublication>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_PUBLICATIONS)
                .whereEqualTo("partnerId", partnerId)
                .whereEqualTo("visibility", VISIBILITY_PUBLIC)
                .whereEqualTo("hiddenByAdmin", false)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            PartnerPublication::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { it.createdAt.toEpochNanos() }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observePartnerPublicPublications", error)
        throw error
    }

    fun observeMyRequests(ownerUid: String): Flow<List<PartnershipRequest>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_REQUESTS)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            PartnershipRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeMyRequests", error)
        emit(emptyList())
    }

    fun observeMyPartnershipQuota(ownerUid: String): Flow<PartnershipQuota?> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNERSHIP_QUOTAS)
                .document(ownerUid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(
                        PartnershipQuota::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeMyPartnershipQuota", error)
        emit(null)
    }

    fun observeMyPublicProfiles(ownerUid: String): Flow<List<PartnerPublicProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_PUBLIC)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            PartnerPublicProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeMyPublicProfiles", error)
        emit(emptyList())
    }

    fun observeMyPrivateProfiles(ownerUid: String): Flow<List<PartnerPrivateProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_PRIVATE)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            PartnerPrivateProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeMyPrivateProfiles", error)
        emit(emptyList())
    }

    fun observeMySpaces(ownerUid: String): Flow<List<PartnerSpace>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_SPACES)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            PartnerSpace::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeMySpaces", error)
        emit(emptyList())
    }

    fun observeMyPublications(ownerUid: String): Flow<List<PartnerPublication>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_PUBLICATIONS)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            PartnerPublication::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeMyPublications", error)
        emit(emptyList())
    }

    fun observeMyPayments(ownerUid: String): Flow<List<PartnershipPayment>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PAYMENTS)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            PartnershipPayment::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeMyPayments", error)
        emit(emptyList())
    }

    fun observeMyWallets(ownerUid: String): Flow<List<PartnerWallet>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_WALLETS)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            PartnerWallet::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { maxOf(it.updatedAt.toEpochNanos(), it.createdAt.toEpochNanos()) }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeMyWallets", error)
        emit(emptyList())
    }

    fun observeMyWalletTransactions(ownerUid: String): Flow<List<PartnerWalletTransaction>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_WALLET_TRANSACTIONS)
                .whereEqualTo("partnerOwnerUid", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            PartnerWalletTransaction::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { it.createdAt.toEpochNanos() }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeMyWalletTransactions", error)
        emit(emptyList())
    }

    // ---- Admin Streams ----

    fun observeAllRequestsAdmin(): Flow<List<PartnershipRequest>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_REQUESTS)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull {
                        it.toObject(
                            PartnershipRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeAllRequestsAdmin", error)
        throw error
    }

    fun observeAllPrivateProfilesAdmin(): Flow<List<PartnerPrivateProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_PRIVATE)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull {
                        it.toObject(
                            PartnerPrivateProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeAllPrivateProfilesAdmin", error)
        emit(emptyList())
    }

    fun observeAllPublicProfilesAdmin(): Flow<List<PartnerPublicProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_PUBLIC)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull {
                        it.toObject(
                            PartnerPublicProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeAllPublicProfilesAdmin", error)
        emit(emptyList())
    }

    fun observeAllSpacesAdmin(): Flow<List<PartnerSpace>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_SPACES)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull {
                        it.toObject(
                            PartnerSpace::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeAllSpacesAdmin", error)
        emit(emptyList())
    }

    fun observeAllPublicationsAdmin(): Flow<List<PartnerPublication>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PARTNER_PUBLICATIONS)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull {
                        it.toObject(
                            PartnerPublication::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeAllPublicationsAdmin", error)
        emit(emptyList())
    }

    fun observeAllPaymentsAdmin(): Flow<List<PartnershipPayment>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_PAYMENTS)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull {
                        it.toObject(
                            PartnershipPayment::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        handleFirestoreError("observeAllPaymentsAdmin", error)
        emit(emptyList())
    }

    // ---- Write Operations ----

    suspend fun submitPartnershipApplication(
        activityType: PartnerActivityType,
        fieldsConfig: List<PartnershipFormFieldSpec>,
        fieldValues: Map<String, String>,
        allowPublicGmail: Boolean,
        logoBase64: String,
        spaceRequested: Boolean,
        spaceActivationFeeCfa: Long
    ): Result<PartnershipSubmissionOutcome> {
        return try {
            val uid = requireUserId()
            val existingReqCount = db.collection(COLLECTION_REQUESTS)
                .whereEqualTo("ownerUid", uid)
                .get()
                .await()
                .size()
                .toLong()
            if (existingReqCount >= PartnershipFormConfig.MAX_PARTNERSHIPS_PER_USER) {
                return Result.failure(
                    IllegalStateException("LIMITE DE CRÉATION DE PARTENARIATS ATTEINTE !")
                )
            }

            val partnerRef = db.collection(COLLECTION_REQUESTS).document()
            val partnerId = partnerRef.id
            val paymentId = db.collection(COLLECTION_PAYMENTS).document().id
            val quotaRef = db.collection(COLLECTION_PARTNERSHIP_QUOTAS).document(uid)
            val listingFee = PartnershipFormConfig.DEFAULT_PARTNER_LISTING_FEE_CFA
            val spaceAddOnFee = spaceActivationFeeCfa.coerceAtLeast(PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA)
            val actualFee = if (spaceRequested) listingFee + spaceAddOnFee else listingFee
            val paymentType = if (spaceRequested) {
                PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue
            } else {
                PartnershipPaymentType.MISE_EN_LIGNE_PARTENAIRE.firestoreValue
            }

            val companyName = fieldValues[DefaultPartnershipFormSchemas.KEY_COMPANY_NAME]?.trim().orEmpty()
            val managerName = fieldValues[DefaultPartnershipFormSchemas.KEY_MANAGER_NAME]?.trim().orEmpty()
            val activityLabel = fieldValues[DefaultPartnershipFormSchemas.KEY_ACTIVITY_LABEL]?.trim()
                ?.ifBlank { activityType.shortLabel } ?: activityType.shortLabel
            val city = fieldValues[DefaultPartnershipFormSchemas.KEY_CITY]?.trim().orEmpty()
            val address = fieldValues[DefaultPartnershipFormSchemas.KEY_ADDRESS]?.trim().orEmpty()
            val phone = fieldValues[DefaultPartnershipFormSchemas.KEY_PHONE]?.trim().orEmpty()
            val gmail = fieldValues[DefaultPartnershipFormSchemas.KEY_GMAIL]?.trim().orEmpty()
            val publicDescription = fieldValues[DefaultPartnershipFormSchemas.KEY_DESCRIPTION]?.trim().orEmpty()
            val offeredServices = fieldValues[DefaultPartnershipFormSchemas.KEY_SERVICES]?.trim().orEmpty()
            val offeredProducts = fieldValues[DefaultPartnershipFormSchemas.KEY_PRODUCTS]?.trim().orEmpty()
            val website = fieldValues[DefaultPartnershipFormSchemas.KEY_WEBSITE]?.trim().orEmpty()
            val otherContacts = fieldValues[DefaultPartnershipFormSchemas.KEY_OTHER_CONTACTS]?.trim().orEmpty()

            val coreKeys = setOf(
                DefaultPartnershipFormSchemas.KEY_COMPANY_NAME,
                DefaultPartnershipFormSchemas.KEY_MANAGER_NAME,
                DefaultPartnershipFormSchemas.KEY_ACTIVITY_LABEL,
                DefaultPartnershipFormSchemas.KEY_CITY,
                DefaultPartnershipFormSchemas.KEY_ADDRESS,
                DefaultPartnershipFormSchemas.KEY_PHONE,
                DefaultPartnershipFormSchemas.KEY_GMAIL,
                DefaultPartnershipFormSchemas.KEY_DESCRIPTION,
                DefaultPartnershipFormSchemas.KEY_SERVICES,
                DefaultPartnershipFormSchemas.KEY_PRODUCTS,
                DefaultPartnershipFormSchemas.KEY_WEBSITE,
                DefaultPartnershipFormSchemas.KEY_OTHER_CONTACTS
            )

            val publicExtras = linkedMapOf<String, String>()
            val privateExtras = linkedMapOf<String, String>()
            for (spec in fieldsConfig) {
                if (spec.id in coreKeys || spec.systemKey in coreKeys) continue
                val value = fieldValues[spec.id]?.trim().orEmpty()
                if (value.isBlank()) continue
                if (spec.privateField) {
                    privateExtras[spec.label.take(80)] = value.take(500)
                } else {
                    publicExtras[spec.label.take(80)] = value.take(500)
                }
            }

            val sanitizedPublicGmail = if (allowPublicGmail && gmail.isNotBlank()) gmail else ""
            val walletCompanyName = companyName.take(140).let { if (it.length >= 2) it else "Partenaire RELATION MG" }

            db.runTransaction { tx ->
                val quotaSnap = tx.get(quotaRef)
                val quotaCount = if (quotaSnap.exists()) (quotaSnap.getLong("createdCount") ?: 0L) else 0L
                val currentCount = maxOf(quotaCount, existingReqCount)
                if (currentCount >= PartnershipFormConfig.MAX_PARTNERSHIPS_PER_USER) {
                    throw IllegalStateException("LIMITE DE CRÉATION DE PARTENARIATS ATTEINTE !")
                }
                val nextCount = (currentCount + 1L).coerceIn(1L, PartnershipFormConfig.MAX_PARTNERSHIPS_PER_USER)
                val now = FieldValue.serverTimestamp()

                if (quotaSnap.exists()) {
                    tx.update(
                        quotaRef,
                        mapOf(
                            "ownerUid" to uid,
                            "createdCount" to nextCount,
                            "updatedAt" to now
                        )
                    )
                } else {
                    tx.set(
                        quotaRef,
                        mapOf(
                            "ownerUid" to uid,
                            "createdCount" to nextCount,
                            "updatedAt" to now
                        )
                    )
                }

                tx.set(
                    partnerRef,
                    mapOf(
                        "partnerId" to partnerId,
                        "ownerUid" to uid,
                        "activityType" to activityType.firestoreValue,
                        "companyName" to companyName,
                        "managerName" to managerName,
                        "city" to city,
                        "phone" to phone,
                        "spaceRequested" to spaceRequested,
                        "activationFeeCfa" to actualFee,
                        "status" to PartnershipRequestStatus.EN_ATTENTE.firestoreValue,
                        "adminNote" to "",
                        "rejectionReason" to "",
                        "rejectionMessage" to "",
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )

                tx.set(
                    db.collection(COLLECTION_PARTNER_PRIVATE).document(partnerId),
                    mapOf(
                        "partnerId" to partnerId,
                        "ownerUid" to uid,
                        "activityType" to activityType.firestoreValue,
                        "companyName" to companyName,
                        "managerName" to managerName,
                        "address" to address,
                        "city" to city,
                        "phone" to phone,
                        "gmail" to gmail,
                        "allowPublicGmail" to allowPublicGmail,
                        "privateExtraFields" to privateExtras,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )

                tx.set(
                    db.collection(COLLECTION_PARTNER_PUBLIC).document(partnerId),
                    mapOf(
                        "partnerId" to partnerId,
                        "ownerUid" to uid,
                        "activityType" to activityType.firestoreValue,
                        "companyName" to companyName,
                        "activityLabel" to activityLabel,
                        "city" to city,
                        "publicDescription" to publicDescription,
                        "offeredServices" to offeredServices,
                        "offeredProducts" to offeredProducts,
                        "publicPhone" to phone,
                        "publicGmail" to sanitizedPublicGmail,
                        "allowPublicGmail" to allowPublicGmail,
                        "website" to website,
                        "otherContacts" to otherContacts,
                        "logoBase64" to logoBase64,
                        "publicExtraFields" to publicExtras,
                        "publicActive" to false,
                        "spaceEnabled" to false,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )

                tx.set(
                    db.collection(COLLECTION_PARTNER_SPACES).document(partnerId),
                    mapOf(
                        "partnerId" to partnerId,
                        "ownerUid" to uid,
                        "activityType" to activityType.firestoreValue,
                        "companyName" to companyName,
                        "spaceEnabled" to false,
                        "activationFeeCfa" to actualFee,
                        "activationPaymentStatus" to PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
                        "activationPaymentId" to paymentId,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )

                tx.set(
                    db.collection(COLLECTION_PAYMENTS).document(paymentId),
                    mapOf(
                        "partnerId" to partnerId,
                        "ownerUid" to uid,
                        "companyName" to companyName,
                        "type" to paymentType,
                        "publicationId" to "",
                        "amountCfa" to actualFee,
                        "status" to PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
                        "waveReference" to "",
                        "confirmedBy" to "",
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )

                tx.set(
                    db.collection(COLLECTION_PARTNER_WALLETS).document(partnerId),
                    mapOf(
                        "partnerId" to partnerId,
                        "ownerUid" to uid,
                        "companyName" to walletCompanyName,
                        "balanceCfa" to 0L,
                        "totalEarnedCfa" to 0L,
                        "creditedPublicationsCount" to 0L,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }.await()

            Result.success(
                PartnershipSubmissionOutcome(
                    partnerId = partnerId,
                    activationPaymentId = paymentId,
                    amountCfa = actualFee
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("submitPartnershipApplication", e)
            Result.failure(e)
        }
    }

    suspend fun submitLateSpaceActivation(
        partnerId: String,
        activityType: PartnerActivityType,
        fieldsConfig: List<PartnershipFormFieldSpec>,
        fieldValues: Map<String, String>,
        allowPublicGmail: Boolean,
        logoBase64: String,
        spaceActivationFeeCfa: Long
    ): Result<PartnershipSubmissionOutcome> {
        return try {
            val uid = requireUserId()
            require(partnerId.isNotBlank()) { "Partenariat introuvable." }
            val spaceAddOnFee = spaceActivationFeeCfa.coerceAtLeast(
                PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA
            )
            val paymentId = db.collection(COLLECTION_PAYMENTS).document().id

            val companyName = fieldValues[DefaultPartnershipFormSchemas.KEY_COMPANY_NAME]?.trim().orEmpty()
            val managerName = fieldValues[DefaultPartnershipFormSchemas.KEY_MANAGER_NAME]?.trim().orEmpty()
            val activityLabel = fieldValues[DefaultPartnershipFormSchemas.KEY_ACTIVITY_LABEL]?.trim()
                ?.ifBlank { activityType.shortLabel } ?: activityType.shortLabel
            val city = fieldValues[DefaultPartnershipFormSchemas.KEY_CITY]?.trim().orEmpty()
            val address = fieldValues[DefaultPartnershipFormSchemas.KEY_ADDRESS]?.trim().orEmpty()
            val phone = fieldValues[DefaultPartnershipFormSchemas.KEY_PHONE]?.trim().orEmpty()
            val gmail = fieldValues[DefaultPartnershipFormSchemas.KEY_GMAIL]?.trim().orEmpty()
            val publicDescription = fieldValues[DefaultPartnershipFormSchemas.KEY_DESCRIPTION]?.trim().orEmpty()
            val offeredServices = fieldValues[DefaultPartnershipFormSchemas.KEY_SERVICES]?.trim().orEmpty()
            val offeredProducts = fieldValues[DefaultPartnershipFormSchemas.KEY_PRODUCTS]?.trim().orEmpty()
            val website = fieldValues[DefaultPartnershipFormSchemas.KEY_WEBSITE]?.trim().orEmpty()
            val otherContacts = fieldValues[DefaultPartnershipFormSchemas.KEY_OTHER_CONTACTS]?.trim().orEmpty()

            val coreKeys = setOf(
                DefaultPartnershipFormSchemas.KEY_COMPANY_NAME,
                DefaultPartnershipFormSchemas.KEY_MANAGER_NAME,
                DefaultPartnershipFormSchemas.KEY_ACTIVITY_LABEL,
                DefaultPartnershipFormSchemas.KEY_CITY,
                DefaultPartnershipFormSchemas.KEY_ADDRESS,
                DefaultPartnershipFormSchemas.KEY_PHONE,
                DefaultPartnershipFormSchemas.KEY_GMAIL,
                DefaultPartnershipFormSchemas.KEY_DESCRIPTION,
                DefaultPartnershipFormSchemas.KEY_SERVICES,
                DefaultPartnershipFormSchemas.KEY_PRODUCTS,
                DefaultPartnershipFormSchemas.KEY_WEBSITE,
                DefaultPartnershipFormSchemas.KEY_OTHER_CONTACTS
            )
            val publicExtras = linkedMapOf<String, String>()
            val privateExtras = linkedMapOf<String, String>()
            for (spec in fieldsConfig) {
                if (spec.id in coreKeys || spec.systemKey in coreKeys) continue
                val value = fieldValues[spec.id]?.trim().orEmpty()
                if (value.isBlank()) continue
                if (spec.privateField) {
                    privateExtras[spec.label.take(80)] = value.take(500)
                } else {
                    publicExtras[spec.label.take(80)] = value.take(500)
                }
            }
            val sanitizedPublicGmail = if (allowPublicGmail && gmail.isNotBlank()) gmail else ""

            val reqRef = db.collection(COLLECTION_REQUESTS).document(partnerId)
            val privRef = db.collection(COLLECTION_PARTNER_PRIVATE).document(partnerId)
            val pubRef = db.collection(COLLECTION_PARTNER_PUBLIC).document(partnerId)
            val spaceRef = db.collection(COLLECTION_PARTNER_SPACES).document(partnerId)
            val payRef = db.collection(COLLECTION_PAYMENTS).document(paymentId)

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val privSnap = tx.get(privRef)
                val pubSnap = tx.get(pubRef)
                val spaceSnap = tx.get(spaceRef)

                if (!reqSnap.exists() || reqSnap.getString("ownerUid") != uid) {
                    throw IllegalStateException("Partenariat introuvable.")
                }
                val reqStatus = reqSnap.getString("status").orEmpty()
                if (reqStatus != PartnershipRequestStatus.EN_ATTENTE.firestoreValue &&
                    reqStatus != PartnershipRequestStatus.ACCEPTEE.firestoreValue
                ) {
                    throw IllegalStateException("Ce partenariat ne peut pas activer Mon Espace.")
                }

                val now = FieldValue.serverTimestamp()
                if (privSnap.exists()) {
                    tx.update(
                        privRef,
                        mapOf(
                            "activityType" to activityType.firestoreValue,
                            "companyName" to companyName,
                            "managerName" to managerName,
                            "address" to address,
                            "city" to city,
                            "phone" to phone,
                            "gmail" to gmail,
                            "allowPublicGmail" to allowPublicGmail,
                            "privateExtraFields" to privateExtras,
                            "updatedAt" to now
                        )
                    )
                }
                if (pubSnap.exists()) {
                    tx.update(
                        pubRef,
                        mapOf(
                            "activityType" to activityType.firestoreValue,
                            "companyName" to companyName,
                            "activityLabel" to activityLabel,
                            "city" to city,
                            "publicDescription" to publicDescription,
                            "offeredServices" to offeredServices,
                            "offeredProducts" to offeredProducts,
                            "publicPhone" to phone,
                            "publicGmail" to sanitizedPublicGmail,
                            "allowPublicGmail" to allowPublicGmail,
                            "website" to website,
                            "otherContacts" to otherContacts,
                            "logoBase64" to logoBase64,
                            "publicExtraFields" to publicExtras,
                            "updatedAt" to now
                        )
                    )
                }
                if (spaceSnap.exists()) {
                    tx.update(
                        spaceRef,
                        mapOf(
                            "activityType" to activityType.firestoreValue,
                            "companyName" to companyName,
                            "activationFeeCfa" to spaceAddOnFee,
                            "activationPaymentStatus" to PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
                            "activationPaymentId" to paymentId,
                            "updatedAt" to now
                        )
                    )
                }
                tx.set(
                    payRef,
                    mapOf(
                        "partnerId" to partnerId,
                        "ownerUid" to uid,
                        "companyName" to companyName,
                        "type" to PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue,
                        "publicationId" to "",
                        "amountCfa" to spaceAddOnFee,
                        "status" to PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
                        "waveReference" to "",
                        "confirmedBy" to "",
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }.await()

            Result.success(
                PartnershipSubmissionOutcome(
                    partnerId = partnerId,
                    activationPaymentId = paymentId,
                    amountCfa = spaceAddOnFee
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("submitLateSpaceActivation", e)
            Result.failure(e)
        }
    }

    suspend fun resubmitPartnershipApplication(
        partnerId: String,
        existingActivationPaymentId: String,
        existingActivationPaymentStatus: String,
        existingActivationFeeCfa: Long = 0L,
        activityType: PartnerActivityType,
        fieldsConfig: List<PartnershipFormFieldSpec>,
        fieldValues: Map<String, String>,
        allowPublicGmail: Boolean,
        logoBase64: String,
        spaceRequested: Boolean,
        spaceActivationFeeCfa: Long
    ): Result<PartnershipSubmissionOutcome> {
        return try {
            val uid = requireUserId()
            val listingFee = PartnershipFormConfig.DEFAULT_PARTNER_LISTING_FEE_CFA
            val spaceAddOnFee = spaceActivationFeeCfa.coerceAtLeast(PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA)
            val actualFee = if (spaceRequested) listingFee + spaceAddOnFee else listingFee
            val paymentType = if (spaceRequested) {
                PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue
            } else {
                PartnershipPaymentType.MISE_EN_LIGNE_PARTENAIRE.firestoreValue
            }
            val alreadyConfirmed =
                existingActivationPaymentStatus == PartnershipPaymentStatus.CONFIRME.firestoreValue &&
                    existingActivationFeeCfa >= actualFee
            val canReusePaymentDoc = !alreadyConfirmed &&
                existingActivationPaymentId.isNotBlank() &&
                (existingActivationPaymentStatus == PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue ||
                    existingActivationPaymentStatus == PartnershipPaymentStatus.REJETE.firestoreValue) &&
                existingActivationFeeCfa == actualFee
            val wasRejectedPayment = existingActivationPaymentStatus == PartnershipPaymentStatus.REJETE.firestoreValue
            val needsNewPayment = !alreadyConfirmed && !canReusePaymentDoc
            val paymentId = if (needsNewPayment) {
                db.collection(COLLECTION_PAYMENTS).document().id
            } else {
                existingActivationPaymentId
            }

            val companyName = fieldValues[DefaultPartnershipFormSchemas.KEY_COMPANY_NAME]?.trim().orEmpty()
            val managerName = fieldValues[DefaultPartnershipFormSchemas.KEY_MANAGER_NAME]?.trim().orEmpty()
            val activityLabel = fieldValues[DefaultPartnershipFormSchemas.KEY_ACTIVITY_LABEL]?.trim()
                ?.ifBlank { activityType.shortLabel } ?: activityType.shortLabel
            val city = fieldValues[DefaultPartnershipFormSchemas.KEY_CITY]?.trim().orEmpty()
            val address = fieldValues[DefaultPartnershipFormSchemas.KEY_ADDRESS]?.trim().orEmpty()
            val phone = fieldValues[DefaultPartnershipFormSchemas.KEY_PHONE]?.trim().orEmpty()
            val gmail = fieldValues[DefaultPartnershipFormSchemas.KEY_GMAIL]?.trim().orEmpty()
            val publicDescription = fieldValues[DefaultPartnershipFormSchemas.KEY_DESCRIPTION]?.trim().orEmpty()
            val offeredServices = fieldValues[DefaultPartnershipFormSchemas.KEY_SERVICES]?.trim().orEmpty()
            val offeredProducts = fieldValues[DefaultPartnershipFormSchemas.KEY_PRODUCTS]?.trim().orEmpty()
            val website = fieldValues[DefaultPartnershipFormSchemas.KEY_WEBSITE]?.trim().orEmpty()
            val otherContacts = fieldValues[DefaultPartnershipFormSchemas.KEY_OTHER_CONTACTS]?.trim().orEmpty()

            val coreKeys = setOf(
                DefaultPartnershipFormSchemas.KEY_COMPANY_NAME,
                DefaultPartnershipFormSchemas.KEY_MANAGER_NAME,
                DefaultPartnershipFormSchemas.KEY_ACTIVITY_LABEL,
                DefaultPartnershipFormSchemas.KEY_CITY,
                DefaultPartnershipFormSchemas.KEY_ADDRESS,
                DefaultPartnershipFormSchemas.KEY_PHONE,
                DefaultPartnershipFormSchemas.KEY_GMAIL,
                DefaultPartnershipFormSchemas.KEY_DESCRIPTION,
                DefaultPartnershipFormSchemas.KEY_SERVICES,
                DefaultPartnershipFormSchemas.KEY_PRODUCTS,
                DefaultPartnershipFormSchemas.KEY_WEBSITE,
                DefaultPartnershipFormSchemas.KEY_OTHER_CONTACTS
            )
            val publicExtras = linkedMapOf<String, String>()
            val privateExtras = linkedMapOf<String, String>()
            for (spec in fieldsConfig) {
                if (spec.id in coreKeys || spec.systemKey in coreKeys) continue
                val value = fieldValues[spec.id]?.trim().orEmpty()
                if (value.isBlank()) continue
                if (spec.privateField) {
                    privateExtras[spec.label.take(80)] = value.take(500)
                } else {
                    publicExtras[spec.label.take(80)] = value.take(500)
                }
            }

            val sanitizedPublicGmail = if (allowPublicGmail && gmail.isNotBlank()) gmail else ""
            val reqRef = db.collection(COLLECTION_REQUESTS).document(partnerId)
            val privRef = db.collection(COLLECTION_PARTNER_PRIVATE).document(partnerId)
            val pubRef = db.collection(COLLECTION_PARTNER_PUBLIC).document(partnerId)
            val spaceRef = db.collection(COLLECTION_PARTNER_SPACES).document(partnerId)
            val payRef = db.collection(COLLECTION_PAYMENTS).document(paymentId)

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val existingReqStatus = reqSnap.getString("status").orEmpty()
                val existingPubActive = reqSnap.exists() &&
                    existingReqStatus == PartnershipRequestStatus.ACCEPTEE.firestoreValue
                val now = FieldValue.serverTimestamp()

                tx.update(
                    reqRef,
                    mapOf(
                        "activityType" to activityType.firestoreValue,
                        "companyName" to companyName,
                        "managerName" to managerName,
                        "city" to city,
                        "phone" to phone,
                        "spaceRequested" to spaceRequested,
                        "activationFeeCfa" to actualFee,
                        "status" to if (existingPubActive) {
                            PartnershipRequestStatus.ACCEPTEE.firestoreValue
                        } else {
                            PartnershipRequestStatus.EN_ATTENTE.firestoreValue
                        },
                        "adminNote" to "",
                        "rejectionReason" to "",
                        "rejectionMessage" to "",
                        "updatedAt" to now
                    )
                )
                tx.update(
                    privRef,
                    mapOf(
                        "activityType" to activityType.firestoreValue,
                        "companyName" to companyName,
                        "managerName" to managerName,
                        "address" to address,
                        "city" to city,
                        "phone" to phone,
                        "gmail" to gmail,
                        "allowPublicGmail" to allowPublicGmail,
                        "privateExtraFields" to privateExtras,
                        "updatedAt" to now
                    )
                )
                val pubUpdates = linkedMapOf<String, Any>(
                    "activityType" to activityType.firestoreValue,
                    "companyName" to companyName,
                    "activityLabel" to activityLabel,
                    "city" to city,
                    "publicDescription" to publicDescription,
                    "offeredServices" to offeredServices,
                    "offeredProducts" to offeredProducts,
                    "publicPhone" to phone,
                    "publicGmail" to sanitizedPublicGmail,
                    "allowPublicGmail" to allowPublicGmail,
                    "website" to website,
                    "otherContacts" to otherContacts,
                    "logoBase64" to logoBase64,
                    "publicExtraFields" to publicExtras,
                    "updatedAt" to now
                )
                if (!existingPubActive) {
                    pubUpdates["publicActive"] = false
                    pubUpdates["spaceEnabled"] = false
                }
                tx.update(pubRef, pubUpdates)
                tx.update(
                    spaceRef,
                    mapOf(
                        "activityType" to activityType.firestoreValue,
                        "companyName" to companyName,
                        "spaceEnabled" to false,
                        "activationFeeCfa" to actualFee,
                        "activationPaymentStatus" to if (alreadyConfirmed) {
                            PartnershipPaymentStatus.CONFIRME.firestoreValue
                        } else {
                            PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue
                        },
                        "activationPaymentId" to paymentId,
                        "updatedAt" to now
                    )
                )
                if (needsNewPayment) {
                    tx.set(
                        payRef,
                        mapOf(
                            "partnerId" to partnerId,
                            "ownerUid" to uid,
                            "companyName" to companyName,
                            "type" to paymentType,
                            "publicationId" to "",
                            "amountCfa" to actualFee,
                            "status" to PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
                            "waveReference" to "",
                            "confirmedBy" to "",
                            "rejectionReason" to "",
                            "createdAt" to now,
                            "updatedAt" to now
                        )
                    )
                } else if (wasRejectedPayment) {
                    tx.update(
                        payRef,
                        mapOf(
                            "status" to PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
                            "waveReference" to "",
                            "confirmedBy" to "",
                            "rejectionReason" to "",
                            "updatedAt" to now
                        )
                    )
                }
            }.await()
            Result.success(
                PartnershipSubmissionOutcome(
                    partnerId = partnerId,
                    activationPaymentId = paymentId,
                    amountCfa = if (!alreadyConfirmed) actualFee else 0L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("resubmitPartnershipApplication", e)
            Result.failure(e)
        }
    }

    suspend fun confirmSpaceActivationWavePayment(
        partnerId: String,
        paymentId: String,
        waveReference: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanRef = waveReference.trim().take(80)
            require(cleanRef.length >= 4) { "Veuillez saisir une référence Wave valide (4 caractères minimum)." }
            require(partnerId.isNotBlank() && paymentId.isNotBlank()) { "Référence de paiement introuvable." }

            val payRef = db.collection(COLLECTION_PAYMENTS).document(paymentId)
            val spaceRef = db.collection(COLLECTION_PARTNER_SPACES).document(partnerId)
            val reqRef = db.collection(COLLECTION_REQUESTS).document(partnerId)
            val partnerPubRef = db.collection(COLLECTION_PARTNER_PUBLIC).document(partnerId)
            val threadRef = db.collection(RelationRepository.COLLECTION_ASSISTANT_THREADS).document(uid)
            val confirmedStatus = PartnershipPaymentStatus.CONFIRME.firestoreValue

            db.runTransaction { tx ->
                val paySnap = tx.get(payRef)
                val spaceSnap = tx.get(spaceRef)
                val reqSnap = tx.get(reqRef)
                val partnerPubSnap = tx.get(partnerPubRef)
                val threadSnap = tx.get(threadRef)
                if (!paySnap.exists()) {
                    throw IllegalStateException("Paiement introuvable.")
                }

                val now = FieldValue.serverTimestamp()
                val existingStatus = paySnap.getString("status").orEmpty()
                val wasRejected = existingStatus == PartnershipPaymentStatus.REJETE.firestoreValue ||
                    spaceSnap.getString("activationPaymentStatus").orEmpty() == PartnershipPaymentStatus.REJETE.firestoreValue
                val payType = paySnap.getString("type").orEmpty()
                val payAmount = paySnap.getLong("amountCfa") ?: 0L
                val reqStatus = reqSnap.getString("status").orEmpty()
                val isLateSpaceActivation =
                    payType == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue &&
                        payAmount >= PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA
                val shouldActivateAcceptedSpaceNow =
                    isLateSpaceActivation &&
                        reqSnap.exists() &&
                        reqStatus == PartnershipRequestStatus.ACCEPTEE.firestoreValue

                if (existingStatus == confirmedStatus) {
                    tx.update(
                        payRef,
                        mapOf(
                            "waveReference" to cleanRef,
                            "updatedAt" to now
                        )
                    )
                } else {
                    tx.update(
                        payRef,
                        mapOf(
                            "status" to confirmedStatus,
                            "waveReference" to cleanRef,
                            "confirmedBy" to uid,
                            "rejectionReason" to "",
                            "updatedAt" to now
                        )
                    )
                }

                if (isLateSpaceActivation &&
                    reqSnap.exists() &&
                    reqSnap.getBoolean("spaceRequested") != true &&
                    (reqStatus == PartnershipRequestStatus.EN_ATTENTE.firestoreValue ||
                        reqStatus == PartnershipRequestStatus.ACCEPTEE.firestoreValue)
                ) {
                    tx.update(
                        reqRef,
                        mapOf(
                            "spaceRequested" to true,
                            "activationFeeCfa" to payAmount,
                            "updatedAt" to now
                        )
                    )
                }

                if (spaceSnap.exists()) {
                    val spaceUpdates = linkedMapOf<String, Any>(
                        "activationPaymentStatus" to confirmedStatus,
                        "activationPaymentId" to paymentId,
                        "updatedAt" to now
                    )
                    if (shouldActivateAcceptedSpaceNow && spaceSnap.getBoolean("spaceEnabled") != true) {
                        spaceUpdates["spaceEnabled"] = true
                    }
                    if (spaceSnap.getString("activationPaymentStatus") != confirmedStatus ||
                        spaceUpdates.containsKey("spaceEnabled")
                    ) {
                        tx.update(spaceRef, spaceUpdates)
                    }
                }

                if (shouldActivateAcceptedSpaceNow &&
                    partnerPubSnap.exists() &&
                    partnerPubSnap.getBoolean("spaceEnabled") != true
                ) {
                    tx.update(
                        partnerPubRef,
                        mapOf(
                            "spaceEnabled" to true,
                            "updatedAt" to now
                        )
                    )
                }

                if (wasRejected) {
                    val companyLabel = paySnap.getString("companyName")?.takeIf { it.isNotBlank() }
                        ?: reqSnap.getString("companyName")?.takeIf { it.isNotBlank() }
                        ?: "Dossier partenaire"
                    val msgRef = threadRef.collection(RelationRepository.SUBCOLLECTION_MESSAGES).document()
                    val existingAdminUnread = (threadSnap.getLong("unreadCountForAdmin") ?: 0L).coerceAtLeast(0L)
                    val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                    val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                    val safeName = threadSnap.getString("userName")?.takeIf { it.isNotBlank() } ?: companyLabel
                    val titleText = "Nouveau paiement envoyé – $companyLabel".take(160)
                    val bodyText = "Nouveau paiement Wave ($payAmount F CFA · Réf. $cleanRef) soumis pour votre dossier partenaire. Demande renvoyée à l'administration pour validation."
                    tx.set(
                        threadRef,
                        mapOf(
                            "userId" to uid,
                            "userName" to safeName.take(100),
                            "userVille" to threadSnap.getString("userVille").orEmpty().take(100),
                            "userWhatsapp" to threadSnap.getString("userWhatsapp").orEmpty().take(30),
                            "userEmail" to (auth.currentUser?.email?.trim()?.lowercase().orEmpty()
                                .ifBlank { threadSnap.getString("userEmail").orEmpty() }).take(160),
                            "lastMessageText" to bodyText,
                            "lastMessageKind" to AssistantAdminMessageKind.MESSAGE,
                            "lastMessageTitle" to titleText,
                            "lastSenderUid" to uid,
                            "lastSenderRole" to AssistantSenderRole.USER,
                            "lastSenderName" to safeName.take(100),
                            "unreadCountForUser" to existingUserUnread,
                            "unreadCountForAdmin" to (existingAdminUnread + 1L).coerceAtMost(100_000L),
                            "createdAt" to (existingCreatedAt ?: now),
                            "updatedAt" to now
                        )
                    )
                    tx.set(
                        msgRef,
                        mapOf(
                            "messageId" to msgRef.id,
                            "threadUserId" to uid,
                            "senderUid" to uid,
                            "senderRole" to AssistantSenderRole.USER,
                            "senderName" to safeName.take(100),
                            "messageKind" to AssistantAdminMessageKind.MESSAGE,
                            "title" to titleText,
                            "body" to bodyText,
                            "createdAt" to now
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("confirmSpaceActivationWavePayment", e)
            Result.failure(e)
        }
    }

    suspend fun createPendingPartnerPublication(
        partner: PartnerPublicProfile,
        categoryTag: String,
        title: String,
        description: String,
        hasPrice: Boolean,
        priceText: String,
        city: String,
        contactPhone: String,
        photoDataList: List<String>,
        extraDetails: Map<String, String>,
        associatedPartnerId: String = "",
        associatedPartnerName: String = "",
        associatedPartnerLogo: String = "",
        locationLink: String = "",
        socialLink: String = "",
        ownerPhone: String = "",
        showWhatsapp: Boolean = false
    ): Result<PendingPublicationOutcome> {
        return try {
            val uid = requireUserId()
            val pubRef = db.collection(COLLECTION_PARTNER_PUBLICATIONS).document()
            val payRef = db.collection(COLLECTION_PAYMENTS).document()
            val publicationId = pubRef.id
            val paymentId = payRef.id
            val now = FieldValue.serverTimestamp()
            val cleanAssocId = associatedPartnerId.trim().take(128)
            val cleanAssocName = if (cleanAssocId.isNotEmpty()) associatedPartnerName.trim().take(140) else ""
            val cleanAssocLogo = if (cleanAssocId.isNotEmpty()) associatedPartnerLogo.take(350_000) else ""
            val cleanLocationLink = sanitizeExternalUrlForStorage(locationLink)
            val cleanSocialLink = sanitizeExternalUrlForStorage(socialLink)
            val cleanContactPhone = contactPhone.trim().ifBlank { partner.publicPhone }.take(30)
            val cleanOwnerPhone = ownerPhone.trim().take(30).ifBlank { cleanContactPhone }
            val resolvedFeeCfa = if (showWhatsapp) {
                PartnershipFormConfig.PUBLICATION_WITH_WHATSAPP_FEE_CFA
            } else {
                PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA
            }

            val batch = db.batch()
            batch.set(
                pubRef,
                mapOf(
                    "partnerId" to partner.partnerId,
                    "ownerUid" to uid,
                    "companyName" to partner.companyName,
                    "activityType" to partner.activityType,
                    "categoryTag" to categoryTag.trim().take(80),
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "hasPrice" to hasPrice,
                    "priceText" to if (hasPrice) priceText.trim() else "",
                    "city" to city.trim().ifBlank { partner.city },
                    "contactPhone" to cleanContactPhone,
                    "ownerPhone" to cleanOwnerPhone,
                    "showWhatsapp" to showWhatsapp,
                    "photoDataList" to photoDataList.take(3),
                    "associatedPartnerId" to cleanAssocId,
                    "associatedPartnerName" to cleanAssocName,
                    "associatedPartnerLogo" to cleanAssocLogo,
                    "locationLink" to cleanLocationLink,
                    "socialLink" to cleanSocialLink,
                    "extraDetails" to extraDetails,
                    "visibility" to VISIBILITY_PENDING_PAYMENT,
                    "moderationStatus" to ModerationStatus.EN_ATTENTE_PAIEMENT.firestoreValue,
                    "rejectionReason" to "",
                    "rejectionMessage" to "",
                    "validatedBy" to "",
                    "hiddenByAdmin" to false,
                    "feeCfa" to resolvedFeeCfa,
                    "paymentId" to paymentId,
                    "paymentStatus" to PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )
            batch.set(
                payRef,
                mapOf(
                    "partnerId" to partner.partnerId,
                    "ownerUid" to uid,
                    "companyName" to partner.companyName,
                    "type" to PartnershipPaymentType.PUBLICATION_PARTENAIRE.firestoreValue,
                    "publicationId" to publicationId,
                    "amountCfa" to resolvedFeeCfa,
                    "status" to PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
                    "waveReference" to "",
                    "confirmedBy" to "",
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )
            batch.commit().await()
            Result.success(
                PendingPublicationOutcome(
                    publicationId = publicationId,
                    paymentId = paymentId
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("createPendingPartnerPublication", e)
            Result.failure(e)
        }
    }

    suspend fun resubmitPendingPartnerPublication(
        publicationId: String,
        partner: PartnerPublicProfile,
        categoryTag: String,
        title: String,
        description: String,
        hasPrice: Boolean,
        priceText: String,
        city: String,
        contactPhone: String,
        photoDataList: List<String>,
        extraDetails: Map<String, String>,
        associatedPartnerId: String = "",
        associatedPartnerName: String = "",
        associatedPartnerLogo: String = "",
        locationLink: String = "",
        socialLink: String = "",
        ownerPhone: String = "",
        showWhatsapp: Boolean = false
    ): Result<PendingPublicationOutcome> {
        return try {
            val uid = requireUserId()
            val pubRef = db.collection(COLLECTION_PARTNER_PUBLICATIONS).document(publicationId)
            val payRef = db.collection(COLLECTION_PAYMENTS).document()
            val paymentId = payRef.id
            val now = FieldValue.serverTimestamp()
            val cleanAssocId = associatedPartnerId.trim().take(128)
            val cleanAssocName = if (cleanAssocId.isNotEmpty()) associatedPartnerName.trim().take(140) else ""
            val cleanAssocLogo = if (cleanAssocId.isNotEmpty()) associatedPartnerLogo.take(350_000) else ""
            val cleanLocationLink = sanitizeExternalUrlForStorage(locationLink)
            val cleanSocialLink = sanitizeExternalUrlForStorage(socialLink)
            val cleanContactPhone = contactPhone.trim().ifBlank { partner.publicPhone }.take(30)
            val cleanOwnerPhone = ownerPhone.trim().take(30).ifBlank { cleanContactPhone }
            val resolvedFeeCfa = if (showWhatsapp) {
                PartnershipFormConfig.PUBLICATION_WITH_WHATSAPP_FEE_CFA
            } else {
                PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA
            }

            val batch = db.batch()
            batch.update(
                pubRef,
                mapOf(
                    "categoryTag" to categoryTag.trim().take(80),
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "hasPrice" to hasPrice,
                    "priceText" to if (hasPrice) priceText.trim() else "",
                    "city" to city.trim().ifBlank { partner.city },
                    "contactPhone" to cleanContactPhone,
                    "ownerPhone" to cleanOwnerPhone,
                    "showWhatsapp" to showWhatsapp,
                    "photoDataList" to photoDataList.take(3),
                    "associatedPartnerId" to cleanAssocId,
                    "associatedPartnerName" to cleanAssocName,
                    "associatedPartnerLogo" to cleanAssocLogo,
                    "locationLink" to cleanLocationLink,
                    "socialLink" to cleanSocialLink,
                    "extraDetails" to extraDetails,
                    "visibility" to VISIBILITY_PENDING_PAYMENT,
                    "moderationStatus" to ModerationStatus.EN_ATTENTE_PAIEMENT.firestoreValue,
                    "rejectionReason" to "",
                    "rejectionMessage" to "",
                    "validatedBy" to "",
                    "hiddenByAdmin" to false,
                    "feeCfa" to resolvedFeeCfa,
                    "paymentId" to paymentId,
                    "paymentStatus" to PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
                    "updatedAt" to now
                )
            )
            batch.set(
                payRef,
                mapOf(
                    "partnerId" to partner.partnerId,
                    "ownerUid" to uid,
                    "companyName" to partner.companyName,
                    "type" to PartnershipPaymentType.PUBLICATION_PARTENAIRE.firestoreValue,
                    "publicationId" to publicationId,
                    "amountCfa" to resolvedFeeCfa,
                    "status" to PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue,
                    "waveReference" to "",
                    "confirmedBy" to "",
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )
            batch.commit().await()
            Result.success(
                PendingPublicationOutcome(
                    publicationId = publicationId,
                    paymentId = paymentId
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("resubmitPendingPartnerPublication", e)
            Result.failure(e)
        }
    }

    suspend fun confirmPublicationWavePayment(
        publicationId: String,
        paymentId: String,
        waveReference: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanRef = waveReference.trim().take(80)
            require(cleanRef.length >= 4) { "Veuillez saisir une référence Wave valide (4 caractères minimum)." }
            require(publicationId.isNotBlank() && paymentId.isNotBlank()) { "Référence de paiement introuvable." }

            val payRef = db.collection(COLLECTION_PAYMENTS).document(paymentId)
            val pubRef = db.collection(COLLECTION_PARTNER_PUBLICATIONS).document(publicationId)
            val threadRef = db.collection(RelationRepository.COLLECTION_ASSISTANT_THREADS).document(uid)
            val confirmedStatus = PartnershipPaymentStatus.CONFIRME.firestoreValue

            db.runTransaction { tx ->
                val paySnap = tx.get(payRef)
                val pubSnap = tx.get(pubRef)
                val threadSnap = tx.get(threadRef)
                if (!paySnap.exists()) {
                    throw IllegalStateException("Paiement introuvable.")
                }

                val now = FieldValue.serverTimestamp()
                val existingPayStatus = paySnap.getString("status").orEmpty()
                val wasRejected = existingPayStatus == PartnershipPaymentStatus.REJETE.firestoreValue ||
                    pubSnap.getString("paymentStatus").orEmpty() == PartnershipPaymentStatus.REJETE.firestoreValue
                if (existingPayStatus == confirmedStatus) {
                    tx.update(
                        payRef,
                        mapOf(
                            "waveReference" to cleanRef,
                            "updatedAt" to now
                        )
                    )
                } else {
                    tx.update(
                        payRef,
                        mapOf(
                            "status" to confirmedStatus,
                            "waveReference" to cleanRef,
                            "confirmedBy" to uid,
                            "rejectionReason" to "",
                            "updatedAt" to now
                        )
                    )
                }

                if (pubSnap.exists()) {
                    val existingVis = pubSnap.getString("visibility").orEmpty()
                    val existingMod = pubSnap.getString("moderationStatus").orEmpty()
                    val alreadyPublic = (existingVis == VISIBILITY_PUBLIC ||
                        existingMod == ModerationStatus.ACCEPTEE.firestoreValue) &&
                        !pubSnap.isDocumentExpired()
                    if (alreadyPublic) {
                        if (pubSnap.getString("paymentStatus") != confirmedStatus) {
                            tx.update(
                                pubRef,
                                mapOf(
                                    "paymentStatus" to confirmedStatus,
                                    "updatedAt" to now
                                )
                            )
                        }
                    } else if (existingVis == VISIBILITY_PENDING_PAYMENT) {
                        tx.update(
                            pubRef,
                            mapOf(
                                "visibility" to VISIBILITY_PENDING_VALIDATION,
                                "moderationStatus" to ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
                                "rejectionReason" to "",
                                "rejectionMessage" to "",
                                "validatedBy" to "",
                                "paymentStatus" to confirmedStatus,
                                "updatedAt" to now
                            )
                        )
                    } else if (pubSnap.getString("paymentStatus") != confirmedStatus) {
                        tx.update(
                            pubRef,
                            mapOf(
                                "paymentStatus" to confirmedStatus,
                                "updatedAt" to now
                            )
                        )
                    }
                }

                if (wasRejected) {
                    val pubTitle = pubSnap.getString("title")?.takeIf { it.isNotBlank() }
                        ?: paySnap.getString("companyName")?.takeIf { it.isNotBlank() }
                        ?: "Publication partenaire"
                    val payAmount = paySnap.getLong("amountCfa") ?: 0L
                    val msgRef = threadRef.collection(RelationRepository.SUBCOLLECTION_MESSAGES).document()
                    val existingAdminUnread = (threadSnap.getLong("unreadCountForAdmin") ?: 0L).coerceAtLeast(0L)
                    val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                    val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                    val safeName = threadSnap.getString("userName")?.takeIf { it.isNotBlank() }
                        ?: paySnap.getString("companyName").orEmpty().ifBlank { "Partenaire" }
                    val titleText = "Nouveau paiement envoyé – $pubTitle".take(160)
                    val bodyText = "Nouveau paiement Wave ($payAmount F CFA · Réf. $cleanRef) envoyé pour la publication « $pubTitle ». Demande renvoyée à l'administration pour validation."
                    tx.set(
                        threadRef,
                        mapOf(
                            "userId" to uid,
                            "userName" to safeName.take(100),
                            "userVille" to threadSnap.getString("userVille").orEmpty().take(100),
                            "userWhatsapp" to threadSnap.getString("userWhatsapp").orEmpty().take(30),
                            "userEmail" to (auth.currentUser?.email?.trim()?.lowercase().orEmpty()
                                .ifBlank { threadSnap.getString("userEmail").orEmpty() }).take(160),
                            "lastMessageText" to bodyText,
                            "lastMessageKind" to AssistantAdminMessageKind.MESSAGE,
                            "lastMessageTitle" to titleText,
                            "lastSenderUid" to uid,
                            "lastSenderRole" to AssistantSenderRole.USER,
                            "lastSenderName" to safeName.take(100),
                            "unreadCountForUser" to existingUserUnread,
                            "unreadCountForAdmin" to (existingAdminUnread + 1L).coerceAtMost(100_000L),
                            "createdAt" to (existingCreatedAt ?: now),
                            "updatedAt" to now
                        )
                    )
                    tx.set(
                        msgRef,
                        mapOf(
                            "messageId" to msgRef.id,
                            "threadUserId" to uid,
                            "senderUid" to uid,
                            "senderRole" to AssistantSenderRole.USER,
                            "senderName" to safeName.take(100),
                            "messageKind" to AssistantAdminMessageKind.MESSAGE,
                            "title" to titleText,
                            "body" to bodyText,
                            "createdAt" to now
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("confirmPublicationWavePayment", e)
            Result.failure(e)
        }
    }

    suspend fun payPartnerPublicationWithWallet(
        walletPartnerId: String,
        partner: PartnerPublicProfile,
        categoryTag: String,
        title: String,
        description: String,
        hasPrice: Boolean,
        priceText: String,
        city: String,
        contactPhone: String,
        photoDataList: List<String>,
        extraDetails: Map<String, String>,
        existingPendingPublicationId: String? = null,
        existingPendingPaymentId: String? = null,
        resubmitRejectedPublicationId: String? = null,
        associatedPartnerId: String = "",
        associatedPartnerName: String = "",
        associatedPartnerLogo: String = "",
        locationLink: String = "",
        socialLink: String = "",
        ownerPhone: String = "",
        showWhatsapp: Boolean = false
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val requestedFeeCfa = if (showWhatsapp) {
                PartnershipFormConfig.PUBLICATION_WITH_WHATSAPP_FEE_CFA
            } else {
                PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA
            }
            val cleanWalletPartnerId = walletPartnerId.trim()
            if (cleanWalletPartnerId.isBlank()) {
                return Result.failure(InsufficientWalletBalanceException(0L, requestedFeeCfa))
            }

            val isExistingPending = !existingPendingPublicationId.isNullOrBlank() &&
                !existingPendingPaymentId.isNullOrBlank()
            val isResubmitRejected = !isExistingPending && !resubmitRejectedPublicationId.isNullOrBlank()

            val pubRef = when {
                isExistingPending -> db.collection(COLLECTION_PARTNER_PUBLICATIONS).document(existingPendingPublicationId!!)
                isResubmitRejected -> db.collection(COLLECTION_PARTNER_PUBLICATIONS).document(resubmitRejectedPublicationId!!)
                else -> db.collection(COLLECTION_PARTNER_PUBLICATIONS).document()
            }
            val payRef = if (isExistingPending) {
                db.collection(COLLECTION_PAYMENTS).document(existingPendingPaymentId!!)
            } else {
                db.collection(COLLECTION_PAYMENTS).document()
            }
            val publicationId = pubRef.id
            val paymentId = payRef.id
            val walletRef = db.collection(COLLECTION_PARTNER_WALLETS).document(cleanWalletPartnerId)
            val txRef = db.collection(COLLECTION_PARTNER_WALLET_TRANSACTIONS).document("paydebit_$paymentId")
            val threadRef = db.collection(RelationRepository.COLLECTION_ASSISTANT_THREADS).document(uid)

            val cleanAssocId = associatedPartnerId.trim().take(128)
            val cleanAssocName = if (cleanAssocId.isNotEmpty()) associatedPartnerName.trim().take(140) else ""
            val cleanAssocLogo = if (cleanAssocId.isNotEmpty()) associatedPartnerLogo.take(350_000) else ""
            val cleanLocationLink = sanitizeExternalUrlForStorage(locationLink)
            val cleanSocialLink = sanitizeExternalUrlForStorage(socialLink)
            val cleanContactPhone = contactPhone.trim().ifBlank { partner.publicPhone }.take(30)
            val cleanOwnerPhone = ownerPhone.trim().take(30).ifBlank { cleanContactPhone }
            val safeSourceTitle = title.trim().ifBlank { partner.companyName }.take(160)
            val walletRefCode = "WALLET-${cleanWalletPartnerId.take(40)}"

            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val existingPaySnap = if (isExistingPending) tx.get(payRef) else null
                val existingPubSnap = if (isExistingPending || isResubmitRejected) tx.get(pubRef) else null
                val threadSnap = if (isExistingPending || isResubmitRejected) tx.get(threadRef) else null

                if (existingPubSnap != null) {
                    if (!existingPubSnap.exists()) {
                        throw IllegalStateException("Publication partenaire introuvable.")
                    }
                    val existingVis = existingPubSnap.getString("visibility").orEmpty()
                    val existingMod = existingPubSnap.getString("moderationStatus").orEmpty()
                    if ((existingVis == VISIBILITY_PUBLIC ||
                            existingMod == ModerationStatus.ACCEPTEE.firestoreValue) &&
                        !existingPubSnap.isDocumentExpired()
                    ) {
                        throw IllegalStateException("Cette publication est déjà acceptée et en ligne.")
                    }
                }
                if (isExistingPending && existingPaySnap != null) {
                    if (!existingPaySnap.exists()) {
                        throw IllegalStateException("Paiement introuvable.")
                    }
                    if (existingPaySnap.getString("status") == PartnershipPaymentStatus.CONFIRME.firestoreValue) {
                        throw IllegalStateException("Ce paiement a déjà été confirmé.")
                    }
                }

                val wasRejectedPayment = existingPaySnap?.getString("status") == PartnershipPaymentStatus.REJETE.firestoreValue ||
                    existingPubSnap?.getString("paymentStatus") == PartnershipPaymentStatus.REJETE.firestoreValue

                val effectiveFeeCfa = if (isExistingPending) {
                    existingPubSnap?.getLong("feeCfa")
                        ?: existingPaySnap?.getLong("amountCfa")
                        ?: requestedFeeCfa
                } else {
                    requestedFeeCfa
                }

                val walletOwner = walletSnap.getString("ownerUid")?.trim().orEmpty()
                val currentBalance = walletSnap.getLong("balanceCfa") ?: 0L
                if (!walletSnap.exists() || walletOwner != uid || currentBalance < effectiveFeeCfa) {
                    throw InsufficientWalletBalanceException(
                        availableCfa = currentBalance,
                        requiredCfa = effectiveFeeCfa
                    )
                }

                val now = FieldValue.serverTimestamp()
                tx.update(
                    walletRef,
                    mapOf(
                        "balanceCfa" to (currentBalance - effectiveFeeCfa),
                        "updatedAt" to now
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "partnerId" to cleanWalletPartnerId,
                        "partnerOwnerUid" to uid,
                        "transactionType" to PartnerWalletTransactionType.DEBIT,
                        "amountCfa" to effectiveFeeCfa,
                        "sourceType" to PartnerWalletSourceType.PARTNER_PUBLICATION,
                        "sourcePublicationId" to publicationId,
                        "sourceTitle" to safeSourceTitle,
                        "creditedByUid" to uid,
                        "createdAt" to now
                    )
                )

                if (isExistingPending) {
                    tx.update(
                        payRef,
                        mapOf(
                            "status" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                            "waveReference" to walletRefCode,
                            "confirmedBy" to uid,
                            "rejectionReason" to "",
                            "updatedAt" to now
                        )
                    )
                    tx.update(
                        pubRef,
                        mapOf(
                            "visibility" to VISIBILITY_PUBLIC,
                            "moderationStatus" to ModerationStatus.ACCEPTEE.firestoreValue,
                            "rejectionReason" to "",
                            "rejectionMessage" to "",
                            "validatedBy" to "AUTO_WALLET",
                            "paymentStatus" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                            "publishedAt" to now,
                            "expiresAt" to computeOneMonthExpirationTimestamp(),
                            "updatedAt" to now
                        )
                    )
                } else if (isResubmitRejected) {
                    tx.set(
                        payRef,
                        mapOf(
                            "partnerId" to partner.partnerId,
                            "ownerUid" to uid,
                            "companyName" to partner.companyName,
                            "type" to PartnershipPaymentType.PUBLICATION_PARTENAIRE.firestoreValue,
                            "publicationId" to publicationId,
                            "amountCfa" to effectiveFeeCfa,
                            "status" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                            "waveReference" to walletRefCode,
                            "confirmedBy" to uid,
                            "createdAt" to now,
                            "updatedAt" to now
                        )
                    )
                    tx.update(
                        pubRef,
                        mapOf(
                            "categoryTag" to categoryTag.trim().take(80),
                            "title" to title.trim(),
                            "description" to description.trim(),
                            "hasPrice" to hasPrice,
                            "priceText" to if (hasPrice) priceText.trim() else "",
                            "city" to city.trim().ifBlank { partner.city },
                            "contactPhone" to cleanContactPhone,
                            "ownerPhone" to cleanOwnerPhone,
                            "showWhatsapp" to showWhatsapp,
                            "photoDataList" to photoDataList.take(3),
                            "associatedPartnerId" to cleanAssocId,
                            "associatedPartnerName" to cleanAssocName,
                            "associatedPartnerLogo" to cleanAssocLogo,
                            "locationLink" to cleanLocationLink,
                            "socialLink" to cleanSocialLink,
                            "extraDetails" to extraDetails,
                            "visibility" to VISIBILITY_PUBLIC,
                            "moderationStatus" to ModerationStatus.ACCEPTEE.firestoreValue,
                            "rejectionReason" to "",
                            "rejectionMessage" to "",
                            "validatedBy" to "AUTO_WALLET",
                            "hiddenByAdmin" to false,
                            "feeCfa" to effectiveFeeCfa,
                            "paymentId" to paymentId,
                            "paymentStatus" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                            "publishedAt" to now,
                            "expiresAt" to computeOneMonthExpirationTimestamp(),
                            "updatedAt" to now
                        )
                    )
                } else {
                    tx.set(
                        payRef,
                        mapOf(
                            "partnerId" to partner.partnerId,
                            "ownerUid" to uid,
                            "companyName" to partner.companyName,
                            "type" to PartnershipPaymentType.PUBLICATION_PARTENAIRE.firestoreValue,
                            "publicationId" to publicationId,
                            "amountCfa" to effectiveFeeCfa,
                            "status" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                            "waveReference" to walletRefCode,
                            "confirmedBy" to uid,
                            "createdAt" to now,
                            "updatedAt" to now
                        )
                    )
                    tx.set(
                        pubRef,
                        mapOf(
                            "partnerId" to partner.partnerId,
                            "ownerUid" to uid,
                            "companyName" to partner.companyName,
                            "activityType" to partner.activityType,
                            "categoryTag" to categoryTag.trim().take(80),
                            "title" to title.trim(),
                            "description" to description.trim(),
                            "hasPrice" to hasPrice,
                            "priceText" to if (hasPrice) priceText.trim() else "",
                            "city" to city.trim().ifBlank { partner.city },
                            "contactPhone" to cleanContactPhone,
                            "ownerPhone" to cleanOwnerPhone,
                            "showWhatsapp" to showWhatsapp,
                            "photoDataList" to photoDataList.take(3),
                            "associatedPartnerId" to cleanAssocId,
                            "associatedPartnerName" to cleanAssocName,
                            "associatedPartnerLogo" to cleanAssocLogo,
                            "locationLink" to cleanLocationLink,
                            "socialLink" to cleanSocialLink,
                            "extraDetails" to extraDetails,
                            "visibility" to VISIBILITY_PUBLIC,
                            "moderationStatus" to ModerationStatus.ACCEPTEE.firestoreValue,
                            "rejectionReason" to "",
                            "rejectionMessage" to "",
                            "validatedBy" to "AUTO_WALLET",
                            "hiddenByAdmin" to false,
                            "feeCfa" to effectiveFeeCfa,
                            "paymentId" to paymentId,
                            "paymentStatus" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                            "publishedAt" to now,
                            "expiresAt" to computeOneMonthExpirationTimestamp(),
                            "createdAt" to now,
                            "updatedAt" to now
                        )
                    )
                }
                if (wasRejectedPayment && threadSnap != null) {
                    val msgRef = threadRef.collection(RelationRepository.SUBCOLLECTION_MESSAGES).document()
                    val existingAdminUnread = (threadSnap.getLong("unreadCountForAdmin") ?: 0L).coerceAtLeast(0L)
                    val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                    val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                    val safeName = threadSnap.getString("userName")?.takeIf { it.isNotBlank() }
                        ?: partner.companyName.ifBlank { "Partenaire" }
                    val titleText = "Paiement portefeuille confirmé – $safeSourceTitle".take(160)
                    val bodyText = "Nouveau paiement portefeuille ($effectiveFeeCfa F CFA) confirmé pour la publication « $safeSourceTitle »."
                    tx.set(
                        threadRef,
                        mapOf(
                            "userId" to uid,
                            "userName" to safeName.take(100),
                            "userVille" to threadSnap.getString("userVille").orEmpty().take(100),
                            "userWhatsapp" to threadSnap.getString("userWhatsapp").orEmpty().take(30),
                            "userEmail" to (auth.currentUser?.email?.trim()?.lowercase().orEmpty()
                                .ifBlank { threadSnap.getString("userEmail").orEmpty() }).take(160),
                            "lastMessageText" to bodyText,
                            "lastMessageKind" to AssistantAdminMessageKind.MESSAGE,
                            "lastMessageTitle" to titleText,
                            "lastSenderUid" to uid,
                            "lastSenderRole" to AssistantSenderRole.USER,
                            "lastSenderName" to safeName.take(100),
                            "unreadCountForUser" to existingUserUnread,
                            "unreadCountForAdmin" to (existingAdminUnread + 1L).coerceAtMost(100_000L),
                            "createdAt" to (existingCreatedAt ?: now),
                            "updatedAt" to now
                        )
                    )
                    tx.set(
                        msgRef,
                        mapOf(
                            "messageId" to msgRef.id,
                            "threadUserId" to uid,
                            "senderUid" to uid,
                            "senderRole" to AssistantSenderRole.USER,
                            "senderName" to safeName.take(100),
                            "messageKind" to AssistantAdminMessageKind.MESSAGE,
                            "title" to titleText,
                            "body" to bodyText,
                            "createdAt" to now
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("payPartnerPublicationWithWallet", e)
            Result.failure(e)
        }
    }

    suspend fun payPartnershipOnboardingWithWallet(
        walletPartnerId: String,
        activityType: PartnerActivityType,
        fieldsConfig: List<PartnershipFormFieldSpec>,
        fieldValues: Map<String, String>,
        allowPublicGmail: Boolean,
        logoBase64: String,
        spaceRequested: Boolean,
        spaceActivationFeeCfa: Long,
        activatingSpaceForPartnerId: String? = null,
        existingRejectedPartnerId: String? = null,
        existingPendingPartnerId: String? = null,
        existingPendingPaymentId: String? = null,
        existingActivationPaymentId: String = "",
        existingActivationPaymentStatus: String = "",
        existingActivationFeeCfa: Long = 0L
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val listingFee = PartnershipFormConfig.DEFAULT_PARTNER_LISTING_FEE_CFA
            val spaceAddOnFee = spaceActivationFeeCfa.coerceAtLeast(PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA)
            val isLateSpaceActivation = !activatingSpaceForPartnerId.isNullOrBlank()
            val actualFee = when {
                isLateSpaceActivation -> spaceAddOnFee
                spaceRequested -> listingFee + spaceAddOnFee
                else -> listingFee
            }
            val cleanWalletPartnerId = walletPartnerId.trim()
            if (cleanWalletPartnerId.isBlank()) {
                return Result.failure(InsufficientWalletBalanceException(0L, actualFee))
            }

            val effectiveSpaceRequested = if (isLateSpaceActivation) true else spaceRequested
            val paymentType = if (effectiveSpaceRequested) {
                PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue
            } else {
                PartnershipPaymentType.MISE_EN_LIGNE_PARTENAIRE.firestoreValue
            }

            val isExistingPendingPayment = !existingPendingPartnerId.isNullOrBlank() &&
                !existingPendingPaymentId.isNullOrBlank()
            val isResubmitRejected = !isLateSpaceActivation &&
                !isExistingPendingPayment &&
                !existingRejectedPartnerId.isNullOrBlank()
            val isNewCreation = !isLateSpaceActivation && !isExistingPendingPayment && !isResubmitRejected

            val existingReqCount = if (isNewCreation) {
                val count = db.collection(COLLECTION_REQUESTS)
                    .whereEqualTo("ownerUid", uid)
                    .get()
                    .await()
                    .size()
                    .toLong()
                if (count >= PartnershipFormConfig.MAX_PARTNERSHIPS_PER_USER) {
                    return Result.failure(
                        IllegalStateException("LIMITE DE CRÉATION DE PARTENARIATS ATTEINTE !")
                    )
                }
                count
            } else {
                0L
            }

            val partnerId = when {
                isLateSpaceActivation -> activatingSpaceForPartnerId!!
                isExistingPendingPayment -> existingPendingPartnerId!!
                isResubmitRejected -> existingRejectedPartnerId!!
                else -> db.collection(COLLECTION_REQUESTS).document().id
            }

            val canReusePendingRejectedPayment = isResubmitRejected &&
                existingActivationPaymentId.isNotBlank() &&
                (existingActivationPaymentStatus == PartnershipPaymentStatus.EN_ATTENTE_WAVE.firestoreValue ||
                    existingActivationPaymentStatus == PartnershipPaymentStatus.REJETE.firestoreValue) &&
                existingActivationFeeCfa == actualFee

            val paymentId = when {
                isExistingPendingPayment -> existingPendingPaymentId!!
                canReusePendingRejectedPayment -> existingActivationPaymentId
                else -> db.collection(COLLECTION_PAYMENTS).document().id
            }

            val companyName = fieldValues[DefaultPartnershipFormSchemas.KEY_COMPANY_NAME]?.trim().orEmpty()
            val managerName = fieldValues[DefaultPartnershipFormSchemas.KEY_MANAGER_NAME]?.trim().orEmpty()
            val activityLabel = fieldValues[DefaultPartnershipFormSchemas.KEY_ACTIVITY_LABEL]?.trim()
                ?.ifBlank { activityType.shortLabel } ?: activityType.shortLabel
            val city = fieldValues[DefaultPartnershipFormSchemas.KEY_CITY]?.trim().orEmpty()
            val address = fieldValues[DefaultPartnershipFormSchemas.KEY_ADDRESS]?.trim().orEmpty()
            val phone = fieldValues[DefaultPartnershipFormSchemas.KEY_PHONE]?.trim().orEmpty()
            val gmail = fieldValues[DefaultPartnershipFormSchemas.KEY_GMAIL]?.trim().orEmpty()
            val publicDescription = fieldValues[DefaultPartnershipFormSchemas.KEY_DESCRIPTION]?.trim().orEmpty()
            val offeredServices = fieldValues[DefaultPartnershipFormSchemas.KEY_SERVICES]?.trim().orEmpty()
            val offeredProducts = fieldValues[DefaultPartnershipFormSchemas.KEY_PRODUCTS]?.trim().orEmpty()
            val website = fieldValues[DefaultPartnershipFormSchemas.KEY_WEBSITE]?.trim().orEmpty()
            val otherContacts = fieldValues[DefaultPartnershipFormSchemas.KEY_OTHER_CONTACTS]?.trim().orEmpty()

            val coreKeys = setOf(
                DefaultPartnershipFormSchemas.KEY_COMPANY_NAME,
                DefaultPartnershipFormSchemas.KEY_MANAGER_NAME,
                DefaultPartnershipFormSchemas.KEY_ACTIVITY_LABEL,
                DefaultPartnershipFormSchemas.KEY_CITY,
                DefaultPartnershipFormSchemas.KEY_ADDRESS,
                DefaultPartnershipFormSchemas.KEY_PHONE,
                DefaultPartnershipFormSchemas.KEY_GMAIL,
                DefaultPartnershipFormSchemas.KEY_DESCRIPTION,
                DefaultPartnershipFormSchemas.KEY_SERVICES,
                DefaultPartnershipFormSchemas.KEY_PRODUCTS,
                DefaultPartnershipFormSchemas.KEY_WEBSITE,
                DefaultPartnershipFormSchemas.KEY_OTHER_CONTACTS
            )
            val publicExtras = linkedMapOf<String, String>()
            val privateExtras = linkedMapOf<String, String>()
            for (spec in fieldsConfig) {
                if (spec.id in coreKeys || spec.systemKey in coreKeys) continue
                val value = fieldValues[spec.id]?.trim().orEmpty()
                if (value.isBlank()) continue
                if (spec.privateField) {
                    privateExtras[spec.label.take(80)] = value.take(500)
                } else {
                    publicExtras[spec.label.take(80)] = value.take(500)
                }
            }

            val sanitizedPublicGmail = if (allowPublicGmail && gmail.isNotBlank()) gmail else ""
            val walletRef = db.collection(COLLECTION_PARTNER_WALLETS).document(cleanWalletPartnerId)
            val txRef = db.collection(COLLECTION_PARTNER_WALLET_TRANSACTIONS).document("paydebit_$paymentId")
            val quotaRef = db.collection(COLLECTION_PARTNERSHIP_QUOTAS).document(uid)
            val reqRef = db.collection(COLLECTION_REQUESTS).document(partnerId)
            val privRef = db.collection(COLLECTION_PARTNER_PRIVATE).document(partnerId)
            val pubRef = db.collection(COLLECTION_PARTNER_PUBLIC).document(partnerId)
            val spaceRef = db.collection(COLLECTION_PARTNER_SPACES).document(partnerId)
            val walletRefCode = "WALLET-${cleanWalletPartnerId.take(40)}"
            val safeSourceTitle = companyName.ifBlank { "Partenaire RELATION MG" }.take(160)

            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val quotaSnap = if (isNewCreation) tx.get(quotaRef) else null
                val reqSnap = if (isLateSpaceActivation || isExistingPendingPayment) tx.get(reqRef) else null
                val privSnap = if (isLateSpaceActivation) tx.get(privRef) else null
                val pubSnap = if (isLateSpaceActivation) tx.get(pubRef) else null
                val spaceSnap = if (isLateSpaceActivation || isExistingPendingPayment) tx.get(spaceRef) else null

                val walletOwner = walletSnap.getString("ownerUid")?.trim().orEmpty()
                val currentBalance = walletSnap.getLong("balanceCfa") ?: 0L
                if (!walletSnap.exists() || walletOwner != uid || currentBalance < actualFee) {
                    throw InsufficientWalletBalanceException(
                        availableCfa = currentBalance,
                        requiredCfa = actualFee
                    )
                }

                if (isNewCreation) {
                    val quotaCount = if (quotaSnap?.exists() == true) {
                        quotaSnap.getLong("createdCount") ?: 0L
                    } else {
                        0L
                    }
                    val currentCount = maxOf(quotaCount, existingReqCount)
                    if (currentCount >= PartnershipFormConfig.MAX_PARTNERSHIPS_PER_USER) {
                        throw IllegalStateException("LIMITE DE CRÉATION DE PARTENARIATS ATTEINTE !")
                    }
                    val nextCount = (currentCount + 1L).coerceIn(1L, PartnershipFormConfig.MAX_PARTNERSHIPS_PER_USER)
                    val nowTs = FieldValue.serverTimestamp()
                    if (quotaSnap?.exists() == true) {
                        tx.update(
                            quotaRef,
                            mapOf(
                                "ownerUid" to uid,
                                "createdCount" to nextCount,
                                "updatedAt" to nowTs
                            )
                        )
                    } else {
                        tx.set(
                            quotaRef,
                            mapOf(
                                "ownerUid" to uid,
                                "createdCount" to nextCount,
                                "updatedAt" to nowTs
                            )
                        )
                    }
                }

                if (isLateSpaceActivation) {
                    if (reqSnap == null || !reqSnap.exists() || reqSnap.getString("ownerUid") != uid) {
                        throw IllegalStateException("Partenariat introuvable.")
                    }
                    val reqStatus = reqSnap.getString("status").orEmpty()
                    if (reqStatus != PartnershipRequestStatus.EN_ATTENTE.firestoreValue &&
                        reqStatus != PartnershipRequestStatus.ACCEPTEE.firestoreValue
                    ) {
                        throw IllegalStateException("Ce partenariat ne peut pas activer Mon Espace.")
                    }
                }

                val now = FieldValue.serverTimestamp()
                tx.update(
                    walletRef,
                    mapOf(
                        "balanceCfa" to (currentBalance - actualFee),
                        "updatedAt" to now
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "partnerId" to cleanWalletPartnerId,
                        "partnerOwnerUid" to uid,
                        "transactionType" to PartnerWalletTransactionType.DEBIT,
                        "amountCfa" to actualFee,
                        "sourceType" to PartnerWalletSourceType.PARTNERSHIP_ONBOARDING,
                        "sourcePublicationId" to partnerId,
                        "sourceTitle" to safeSourceTitle,
                        "creditedByUid" to uid,
                        "createdAt" to now
                    )
                )

                if (isLateSpaceActivation) {
                    val reqStatus = reqSnap?.getString("status").orEmpty()
                    val isAccepted = reqStatus == PartnershipRequestStatus.ACCEPTEE.firestoreValue
                    if (isExistingPendingPayment) {
                        tx.update(
                            db.collection(COLLECTION_PAYMENTS).document(paymentId),
                            mapOf(
                                "status" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                                "waveReference" to walletRefCode,
                                "confirmedBy" to uid,
                                "rejectionReason" to "",
                                "updatedAt" to now
                            )
                        )
                    } else {
                        tx.set(
                            db.collection(COLLECTION_PAYMENTS).document(paymentId),
                            mapOf(
                                "partnerId" to partnerId,
                                "ownerUid" to uid,
                                "companyName" to companyName,
                                "type" to PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue,
                                "publicationId" to "",
                                "amountCfa" to actualFee,
                                "status" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                                "waveReference" to walletRefCode,
                                "confirmedBy" to uid,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                    }

                    if (reqSnap != null && reqSnap.exists() && reqSnap.getBoolean("spaceRequested") != true) {
                        tx.update(
                            reqRef,
                            mapOf(
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "managerName" to managerName,
                                "city" to city,
                                "phone" to phone,
                                "spaceRequested" to true,
                                "activationFeeCfa" to actualFee,
                                "updatedAt" to now
                            )
                        )
                    }
                    if (privSnap != null && privSnap.exists()) {
                        tx.update(
                            privRef,
                            mapOf(
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "managerName" to managerName,
                                "address" to address,
                                "city" to city,
                                "phone" to phone,
                                "gmail" to gmail,
                                "allowPublicGmail" to allowPublicGmail,
                                "privateExtraFields" to privateExtras,
                                "updatedAt" to now
                            )
                        )
                    }
                    if (pubSnap != null && pubSnap.exists()) {
                        tx.update(
                            pubRef,
                            mapOf(
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "activityLabel" to activityLabel,
                                "city" to city,
                                "publicDescription" to publicDescription,
                                "offeredServices" to offeredServices,
                                "offeredProducts" to offeredProducts,
                                "publicPhone" to phone,
                                "publicGmail" to sanitizedPublicGmail,
                                "allowPublicGmail" to allowPublicGmail,
                                "website" to website,
                                "otherContacts" to otherContacts,
                                "logoBase64" to logoBase64,
                                "publicExtraFields" to publicExtras,
                                "spaceEnabled" to (isAccepted || pubSnap.getBoolean("spaceEnabled") == true),
                                "updatedAt" to now
                            )
                        )
                    }
                    if (spaceSnap != null && spaceSnap.exists()) {
                        tx.update(
                            spaceRef,
                            mapOf(
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "spaceEnabled" to (isAccepted || spaceSnap.getBoolean("spaceEnabled") == true),
                                "activationFeeCfa" to actualFee,
                                "activationPaymentStatus" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                                "activationPaymentId" to paymentId,
                                "updatedAt" to now
                            )
                        )
                    }
                } else if (isExistingPendingPayment) {
                    val reqStatus = reqSnap?.getString("status").orEmpty()
                    val isAccepted = reqStatus == PartnershipRequestStatus.ACCEPTEE.firestoreValue
                    val isLateReq = reqSnap?.exists() == true && reqSnap.getBoolean("spaceRequested") != true && effectiveSpaceRequested
                    tx.update(
                        db.collection(COLLECTION_PAYMENTS).document(paymentId),
                        mapOf(
                            "status" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                            "waveReference" to walletRefCode,
                            "confirmedBy" to uid,
                            "rejectionReason" to "",
                            "updatedAt" to now
                        )
                    )
                    if (isLateReq && reqSnap != null) {
                        tx.update(
                            reqRef,
                            mapOf(
                                "spaceRequested" to true,
                                "activationFeeCfa" to actualFee,
                                "updatedAt" to now
                            )
                        )
                    }
                    val spaceUpdates = linkedMapOf<String, Any>(
                        "activationPaymentStatus" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                        "activationPaymentId" to paymentId,
                        "updatedAt" to now
                    )
                    if (isAccepted && effectiveSpaceRequested && spaceSnap?.getBoolean("spaceEnabled") != true) {
                        spaceUpdates["spaceEnabled"] = true
                    }
                    tx.update(spaceRef, spaceUpdates)
                } else {
                    if (canReusePendingRejectedPayment) {
                        tx.update(
                            db.collection(COLLECTION_PAYMENTS).document(paymentId),
                            mapOf(
                                "status" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                                "waveReference" to walletRefCode,
                                "confirmedBy" to uid,
                                "rejectionReason" to "",
                                "updatedAt" to now
                            )
                        )
                    } else {
                        tx.set(
                            db.collection(COLLECTION_PAYMENTS).document(paymentId),
                            mapOf(
                                "partnerId" to partnerId,
                                "ownerUid" to uid,
                                "companyName" to companyName,
                                "type" to paymentType,
                                "publicationId" to "",
                                "amountCfa" to actualFee,
                                "status" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                                "waveReference" to walletRefCode,
                                "confirmedBy" to uid,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                    }

                    if (isResubmitRejected) {
                        tx.update(
                            reqRef,
                            mapOf(
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "managerName" to managerName,
                                "city" to city,
                                "phone" to phone,
                                "spaceRequested" to spaceRequested,
                                "activationFeeCfa" to actualFee,
                                "status" to PartnershipRequestStatus.EN_ATTENTE.firestoreValue,
                                "adminNote" to "",
                                "rejectionReason" to "",
                                "rejectionMessage" to "",
                                "updatedAt" to now
                            )
                        )
                        tx.update(
                            privRef,
                            mapOf(
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "managerName" to managerName,
                                "address" to address,
                                "city" to city,
                                "phone" to phone,
                                "gmail" to gmail,
                                "allowPublicGmail" to allowPublicGmail,
                                "privateExtraFields" to privateExtras,
                                "updatedAt" to now
                            )
                        )
                        tx.update(
                            pubRef,
                            mapOf(
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "activityLabel" to activityLabel,
                                "city" to city,
                                "publicDescription" to publicDescription,
                                "offeredServices" to offeredServices,
                                "offeredProducts" to offeredProducts,
                                "publicPhone" to phone,
                                "publicGmail" to sanitizedPublicGmail,
                                "allowPublicGmail" to allowPublicGmail,
                                "website" to website,
                                "otherContacts" to otherContacts,
                                "logoBase64" to logoBase64,
                                "publicExtraFields" to publicExtras,
                                "publicActive" to false,
                                "spaceEnabled" to false,
                                "updatedAt" to now
                            )
                        )
                        tx.update(
                            spaceRef,
                            mapOf(
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "spaceEnabled" to false,
                                "activationFeeCfa" to actualFee,
                                "activationPaymentStatus" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                                "activationPaymentId" to paymentId,
                                "updatedAt" to now
                            )
                        )
                    } else {
                        tx.set(
                            reqRef,
                            mapOf(
                                "partnerId" to partnerId,
                                "ownerUid" to uid,
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "managerName" to managerName,
                                "city" to city,
                                "phone" to phone,
                                "spaceRequested" to spaceRequested,
                                "activationFeeCfa" to actualFee,
                                "status" to PartnershipRequestStatus.EN_ATTENTE.firestoreValue,
                                "adminNote" to "",
                                "rejectionReason" to "",
                                "rejectionMessage" to "",
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                        tx.set(
                            privRef,
                            mapOf(
                                "partnerId" to partnerId,
                                "ownerUid" to uid,
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "managerName" to managerName,
                                "address" to address,
                                "city" to city,
                                "phone" to phone,
                                "gmail" to gmail,
                                "allowPublicGmail" to allowPublicGmail,
                                "privateExtraFields" to privateExtras,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                        tx.set(
                            pubRef,
                            mapOf(
                                "partnerId" to partnerId,
                                "ownerUid" to uid,
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "activityLabel" to activityLabel,
                                "city" to city,
                                "publicDescription" to publicDescription,
                                "offeredServices" to offeredServices,
                                "offeredProducts" to offeredProducts,
                                "publicPhone" to phone,
                                "publicGmail" to sanitizedPublicGmail,
                                "allowPublicGmail" to allowPublicGmail,
                                "website" to website,
                                "otherContacts" to otherContacts,
                                "logoBase64" to logoBase64,
                                "publicExtraFields" to publicExtras,
                                "publicActive" to false,
                                "spaceEnabled" to false,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                        tx.set(
                            spaceRef,
                            mapOf(
                                "partnerId" to partnerId,
                                "ownerUid" to uid,
                                "activityType" to activityType.firestoreValue,
                                "companyName" to companyName,
                                "spaceEnabled" to false,
                                "activationFeeCfa" to actualFee,
                                "activationPaymentStatus" to PartnershipPaymentStatus.CONFIRME.firestoreValue,
                                "activationPaymentId" to paymentId,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                        val walletCompanyName = companyName.take(140).let {
                            if (it.length >= 2) it else "Partenaire RELATION MG"
                        }
                        tx.set(
                            db.collection(COLLECTION_PARTNER_WALLETS).document(partnerId),
                            mapOf(
                                "partnerId" to partnerId,
                                "ownerUid" to uid,
                                "companyName" to walletCompanyName,
                                "balanceCfa" to 0L,
                                "totalEarnedCfa" to 0L,
                                "creditedPublicationsCount" to 0L,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("payPartnershipOnboardingWithWallet", e)
            Result.failure(e)
        }
    }

    suspend fun updatePartnerPublicationContent(
        publicationId: String,
        categoryTag: String,
        title: String,
        description: String,
        hasPrice: Boolean,
        priceText: String,
        city: String,
        contactPhone: String,
        photoDataList: List<String>,
        extraDetails: Map<String, String>,
        associatedPartnerId: String = "",
        associatedPartnerName: String = "",
        associatedPartnerLogo: String = "",
        locationLink: String = "",
        socialLink: String = ""
    ): Result<Unit> {
        return try {
            requireUserId()
            val cleanAssocId = associatedPartnerId.trim().take(128)
            val cleanAssocName = if (cleanAssocId.isNotEmpty()) associatedPartnerName.trim().take(140) else ""
            val cleanAssocLogo = if (cleanAssocId.isNotEmpty()) associatedPartnerLogo.take(350_000) else ""
            val cleanLocationLink = sanitizeExternalUrlForStorage(locationLink)
            val cleanSocialLink = sanitizeExternalUrlForStorage(socialLink)
            db.collection(COLLECTION_PARTNER_PUBLICATIONS)
                .document(publicationId)
                .update(
                    mapOf(
                        "categoryTag" to categoryTag.trim().take(80),
                        "title" to title.trim(),
                        "description" to description.trim(),
                        "hasPrice" to hasPrice,
                        "priceText" to if (hasPrice) priceText.trim() else "",
                        "city" to city.trim(),
                        "contactPhone" to contactPhone.trim(),
                        "photoDataList" to photoDataList.take(3),
                        "associatedPartnerId" to cleanAssocId,
                        "associatedPartnerName" to cleanAssocName,
                        "associatedPartnerLogo" to cleanAssocLogo,
                        "locationLink" to cleanLocationLink,
                        "socialLink" to cleanSocialLink,
                        "extraDetails" to extraDetails,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("updatePartnerPublicationContent", e)
            Result.failure(e)
        }
    }

    suspend fun updatePartnerPublicationDescription(
        publicationId: String,
        description: String
    ): Result<Unit> {
        val cleanDescription = description.trim()
        if (publicationId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de publication invalide."))
        }
        if (cleanDescription.length < 2 || cleanDescription.length > 1500) {
            return Result.failure(
                IllegalArgumentException("La description doit contenir entre 2 et 1500 caractères.")
            )
        }
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_PARTNER_PUBLICATIONS).document(publicationId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Publication introuvable."))
            }
            if (snap.getString("ownerUid") != uid) {
                return Result.failure(
                    SecurityException("Seul le propriétaire peut modifier la description de cette publication.")
                )
            }
            docRef.update(
                mapOf(
                    "description" to cleanDescription,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("updatePartnerPublicationDescription", e)
            Result.failure(e)
        }
    }

    suspend fun updatePartnerPublicDescriptions(
        partnerId: String,
        publicDescription: String,
        offeredServices: String,
        offeredProducts: String
    ): Result<Unit> {
        val cleanDescription = publicDescription.trim()
        val cleanServices = offeredServices.trim()
        val cleanProducts = offeredProducts.trim()
        if (partnerId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de partenaire invalide."))
        }
        if (cleanDescription.length < 2 || cleanDescription.length > 1500) {
            return Result.failure(
                IllegalArgumentException("La description doit contenir entre 2 et 1500 caractères.")
            )
        }
        if (cleanServices.length > 1000 || cleanProducts.length > 1000) {
            return Result.failure(
                IllegalArgumentException("Les services et produits ne doivent pas dépasser 1000 caractères.")
            )
        }
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_PARTNER_PUBLIC).document(partnerId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Fiche partenaire introuvable."))
            }
            if (snap.getString("ownerUid") != uid) {
                return Result.failure(
                    SecurityException("Seul le propriétaire peut modifier la description de ce partenaire.")
                )
            }
            docRef.update(
                mapOf(
                    "publicDescription" to cleanDescription,
                    "offeredServices" to cleanServices,
                    "offeredProducts" to cleanProducts,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("updatePartnerPublicDescriptions", e)
            Result.failure(e)
        }
    }

    suspend fun deletePartnerPublication(publicationId: String): Result<Unit> {
        if (publicationId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de publication invalide."))
        }
        return try {
            requireUserId()
            db.collection(COLLECTION_PARTNER_PUBLICATIONS).document(publicationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("deletePartnerPublication", e)
            Result.failure(e)
        }
    }

    suspend fun deleteRefusedPartnershipRequest(
        partnerId: String,
        isAdminOverride: Boolean = false
    ): Result<Unit> = deletePartnershipDossier(partnerId = partnerId, isAdminOverride = isAdminOverride)

    suspend fun deletePartnershipDossier(
        partnerId: String,
        isAdminOverride: Boolean = false
    ): Result<Unit> {
        val cleanPartnerId = partnerId.trim()
        if (cleanPartnerId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de partenariat invalide."))
        }
        return try {
            val uid = requireUserId()
            // Remove partner publications first so no orphaned public posts remain
            val pubQuery = if (isAdminOverride) {
                db.collection(COLLECTION_PARTNER_PUBLICATIONS)
                    .whereEqualTo("partnerId", cleanPartnerId)
            } else {
                db.collection(COLLECTION_PARTNER_PUBLICATIONS)
                    .whereEqualTo("ownerUid", uid)
                    .whereEqualTo("partnerId", cleanPartnerId)
            }
            val partnerPubDocs = runCatching { pubQuery.get().await().documents }.getOrDefault(emptyList())
            for (chunk in partnerPubDocs.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }

            val reqRef = db.collection(COLLECTION_REQUESTS).document(cleanPartnerId)
            val privRef = db.collection(COLLECTION_PARTNER_PRIVATE).document(cleanPartnerId)
            val pubRef = db.collection(COLLECTION_PARTNER_PUBLIC).document(cleanPartnerId)
            val spaceRef = db.collection(COLLECTION_PARTNER_SPACES).document(cleanPartnerId)
            val walletRef = db.collection(COLLECTION_PARTNER_WALLETS).document(cleanPartnerId)

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val privSnap = tx.get(privRef)
                val pubSnap = tx.get(pubRef)
                val spaceSnap = tx.get(spaceRef)
                val walletSnap = tx.get(walletRef)

                if (!reqSnap.exists() && !privSnap.exists() && !pubSnap.exists() &&
                    !spaceSnap.exists() && !walletSnap.exists()
                ) {
                    return@runTransaction
                }

                if (!isAdminOverride) {
                    val knownOwner = listOf(reqSnap, privSnap, pubSnap, spaceSnap, walletSnap)
                        .firstOrNull { it.exists() }
                        ?.getString("ownerUid")
                        .orEmpty()
                    if (knownOwner != uid) {
                        throw SecurityException("Seul le propriétaire peut supprimer ce dossier partenaire.")
                    }
                }

                if (reqSnap.exists() && (isAdminOverride || reqSnap.getString("ownerUid") == uid)) {
                    tx.delete(reqRef)
                }
                if (privSnap.exists() && (isAdminOverride || privSnap.getString("ownerUid") == uid)) {
                    tx.delete(privRef)
                }
                if (pubSnap.exists() && (isAdminOverride || pubSnap.getString("ownerUid") == uid)) {
                    tx.delete(pubRef)
                }
                if (spaceSnap.exists() && (isAdminOverride || spaceSnap.getString("ownerUid") == uid)) {
                    tx.delete(spaceRef)
                }
                if (walletSnap.exists()) {
                    val balance = walletSnap.getLong("balanceCfa") ?: 0L
                    val totalEarned = walletSnap.getLong("totalEarnedCfa") ?: 0L
                    val creditedCount = walletSnap.getLong("creditedPublicationsCount") ?: 0L
                    val walletOwner = walletSnap.getString("ownerUid").orEmpty()
                    if (isAdminOverride || (walletOwner == uid && balance == 0L && totalEarned == 0L && creditedCount == 0L)) {
                        tx.delete(walletRef)
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("deletePartnershipDossier", e)
            Result.failure(e)
        }
    }

    suspend fun deletePartnershipPayment(
        paymentId: String,
        isAdminOverride: Boolean = false
    ): Result<Unit> {
        val cleanId = paymentId.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de paiement invalide."))
        }
        return try {
            val uid = requireUserId()
            val payRef = db.collection(COLLECTION_PAYMENTS).document(cleanId)
            val snap = payRef.get().await()
            if (snap.exists()) {
                val ownerUid = snap.getString("ownerUid").orEmpty()
                if (!isAdminOverride && ownerUid != uid) {
                    throw SecurityException("Seul le propriétaire peut supprimer ce dossier de paiement.")
                }
                payRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("deletePartnershipPayment", e)
            Result.failure(e)
        }
    }

    suspend fun deleteWalletTransaction(
        transactionId: String,
        isAdminOverride: Boolean = false
    ): Result<Unit> {
        val cleanId = transactionId.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de transaction invalide."))
        }
        return try {
            val uid = requireUserId()
            val txRef = db.collection(COLLECTION_PARTNER_WALLET_TRANSACTIONS).document(cleanId)
            val snap = txRef.get().await()
            if (snap.exists()) {
                val ownerUid = snap.getString("partnerOwnerUid").orEmpty()
                if (!isAdminOverride && ownerUid != uid) {
                    throw SecurityException("Seul le propriétaire peut supprimer cet élément d'historique.")
                }
                txRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("deleteWalletTransaction", e)
            Result.failure(e)
        }
    }

    // ---- Admin Operations ----

    suspend fun adminDecideRequest(
        partnerId: String,
        accept: Boolean,
        adminNote: String,
        enableSpaceAlso: Boolean,
        rejectionReason: String = "",
        rejectionMessage: String = ""
    ): Result<Unit> {
        return try {
            requireUserId()
            require(partnerId.isNotBlank()) { "Identifiant du partenaire manquant." }

            val newStatus = if (accept) {
                PartnershipRequestStatus.ACCEPTEE.firestoreValue
            } else {
                PartnershipRequestStatus.REFUSEE.firestoreValue
            }
            val spaceActive = accept && enableSpaceAlso
            val cleanReason = if (accept) "" else rejectionReason.trim().take(200)
            val cleanMessage = if (accept) "" else rejectionMessage.trim().take(1000)
            val finalNote = if (accept) {
                adminNote.trim().take(500)
            } else {
                adminNote.trim().ifBlank { cleanMessage }.take(500)
            }

            val reqRef = db.collection(COLLECTION_REQUESTS).document(partnerId)
            val pubRef = db.collection(COLLECTION_PARTNER_PUBLIC).document(partnerId)
            val spaceRef = db.collection(COLLECTION_PARTNER_SPACES).document(partnerId)
            val walletRef = db.collection(COLLECTION_PARTNER_WALLETS).document(partnerId)

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val pubSnap = tx.get(pubRef)
                val spaceSnap = tx.get(spaceRef)
                val walletSnap = tx.get(walletRef)

                if (!reqSnap.exists()) {
                    throw IllegalStateException("Demande de partenariat introuvable.")
                }

                val now = FieldValue.serverTimestamp()
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to newStatus,
                        "adminNote" to finalNote,
                        "rejectionReason" to cleanReason,
                        "rejectionMessage" to cleanMessage,
                        "updatedAt" to now
                    )
                )
                if (pubSnap.exists()) {
                    tx.update(
                        pubRef,
                        mapOf(
                            "publicActive" to accept,
                            "spaceEnabled" to spaceActive,
                            "updatedAt" to now
                        )
                    )
                }
                if (spaceSnap.exists()) {
                    tx.update(
                        spaceRef,
                        mapOf(
                            "spaceEnabled" to spaceActive,
                            "updatedAt" to now
                        )
                    )
                }
                if (accept && !walletSnap.exists()) {
                    val ownerUid = reqSnap.getString("ownerUid")?.trim().orEmpty()
                        .ifBlank { pubSnap.getString("ownerUid")?.trim().orEmpty() }
                        .ifBlank { spaceSnap.getString("ownerUid")?.trim().orEmpty() }
                    val safeName = reqSnap.getString("companyName")?.trim().orEmpty()
                        .ifBlank { pubSnap.getString("companyName")?.trim().orEmpty() }
                        .ifBlank { spaceSnap.getString("companyName")?.trim().orEmpty() }
                        .take(140)
                        .let { if (it.length >= 2) it else "Partenaire RELATION MG" }
                    if (ownerUid.isNotBlank()) {
                        tx.set(
                            walletRef,
                            mapOf(
                                "partnerId" to partnerId,
                                "ownerUid" to ownerUid,
                                "companyName" to safeName,
                                "balanceCfa" to 0L,
                                "totalEarnedCfa" to 0L,
                                "creditedPublicationsCount" to 0L,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("adminDecideRequest", e)
            Result.failure(e)
        }
    }

    suspend fun adminDecidePartnerPublication(
        publicationId: String,
        accept: Boolean,
        rejectionReason: String = "",
        rejectionMessage: String = ""
    ): Result<Unit> {
        return try {
            val adminUid = requireUserId()
            require(publicationId.isNotBlank()) { "Identifiant de publication manquant." }
            val docRef = db.collection(COLLECTION_PARTNER_PUBLICATIONS).document(publicationId)
            if (accept) {
                db.runTransaction { tx ->
                    val pubSnap = tx.get(docRef)
                    if (!pubSnap.exists()) {
                        throw IllegalStateException("Publication partenaire introuvable.")
                    }
                    val existingVis = pubSnap.getString("visibility").orEmpty()
                    val existingMod = pubSnap.getString("moderationStatus").orEmpty()
                    if (existingVis == VISIBILITY_PUBLIC &&
                        existingMod == ModerationStatus.ACCEPTEE.firestoreValue &&
                        !pubSnap.isDocumentExpired()
                    ) {
                        return@runTransaction
                    }
                    val associatedPartnerId = pubSnap.getString("associatedPartnerId").orEmpty()
                    val title = pubSnap.getString("title")?.trim().orEmpty()
                        .ifBlank { pubSnap.getString("companyName")?.trim().orEmpty() }
                    val creditPlan = prepareAssociatedPartnerWalletCredit(
                        tx = tx,
                        db = db,
                        associatedPartnerId = associatedPartnerId,
                        txDocId = "partnerpub_$publicationId",
                        sourceType = PartnerWalletSourceType.PARTNER_PUBLICATION,
                        sourcePublicationId = publicationId,
                        sourceTitle = title,
                        adminUid = adminUid
                    )
                    val now = FieldValue.serverTimestamp()
                    tx.update(
                        docRef,
                        mapOf(
                            "visibility" to VISIBILITY_PUBLIC,
                            "moderationStatus" to ModerationStatus.ACCEPTEE.firestoreValue,
                            "rejectionReason" to "",
                            "rejectionMessage" to "",
                            "validatedBy" to adminUid,
                            "publishedAt" to now,
                            "expiresAt" to computeOneMonthExpirationTimestamp(),
                            "updatedAt" to now
                        )
                    )
                    executeAssociatedPartnerWalletCredit(tx, creditPlan)
                }.await()
            } else {
                docRef.update(
                    mapOf(
                        "visibility" to VISIBILITY_REJECTED,
                        "moderationStatus" to ModerationStatus.REFUSEE.firestoreValue,
                        "rejectionReason" to rejectionReason.trim(),
                        "rejectionMessage" to rejectionMessage.trim(),
                        "validatedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("adminDecidePartnerPublication", e)
            Result.failure(e)
        }
    }

    suspend fun adminSetPartnerStatus(
        partnerId: String,
        publicActive: Boolean,
        spaceEnabled: Boolean
    ): Result<Unit> {
        return try {
            requireUserId()
            require(partnerId.isNotBlank()) { "Identifiant du partenaire manquant." }
            val pubRef = db.collection(COLLECTION_PARTNER_PUBLIC).document(partnerId)
            val spaceRef = db.collection(COLLECTION_PARTNER_SPACES).document(partnerId)
            db.runTransaction { tx ->
                val pubSnap = tx.get(pubRef)
                val spaceSnap = tx.get(spaceRef)
                val now = FieldValue.serverTimestamp()
                if (pubSnap.exists()) {
                    tx.update(
                        pubRef,
                        mapOf(
                            "publicActive" to publicActive,
                            "spaceEnabled" to spaceEnabled,
                            "updatedAt" to now
                        )
                    )
                }
                if (spaceSnap.exists()) {
                    tx.update(
                        spaceRef,
                        mapOf(
                            "spaceEnabled" to spaceEnabled,
                            "updatedAt" to now
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("adminSetPartnerStatus", e)
            Result.failure(e)
        }
    }

    suspend fun adminUpdatePartnerPublicInfo(
        partner: PartnerPublicProfile,
        companyName: String,
        activityLabel: String,
        city: String,
        publicDescription: String,
        offeredServices: String,
        offeredProducts: String,
        publicPhone: String,
        website: String,
        otherContacts: String,
        allowPublicGmail: Boolean,
        privateGmailFallback: String
    ): Result<Unit> {
        return try {
            requireUserId()
            val cleanGmail = if (allowPublicGmail) {
                partner.publicGmail.ifBlank { privateGmailFallback }.trim()
            } else {
                ""
            }
            val now = FieldValue.serverTimestamp()
            val batch = db.batch()
            batch.update(
                db.collection(COLLECTION_PARTNER_PUBLIC).document(partner.partnerId),
                mapOf(
                    "companyName" to companyName.trim(),
                    "activityLabel" to activityLabel.trim(),
                    "city" to city.trim(),
                    "publicDescription" to publicDescription.trim(),
                    "offeredServices" to offeredServices.trim(),
                    "offeredProducts" to offeredProducts.trim(),
                    "publicPhone" to publicPhone.trim(),
                    "allowPublicGmail" to allowPublicGmail,
                    "publicGmail" to cleanGmail,
                    "website" to website.trim(),
                    "otherContacts" to otherContacts.trim(),
                    "updatedAt" to now
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("adminUpdatePartnerPublicInfo", e)
            Result.failure(e)
        }
    }

    suspend fun adminSetPublicationHidden(publicationId: String, hiddenByAdmin: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection(COLLECTION_PARTNER_PUBLICATIONS)
                .document(publicationId)
                .update(
                    mapOf(
                        "hiddenByAdmin" to hiddenByAdmin,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("adminSetPublicationHidden", e)
            Result.failure(e)
        }
    }

    suspend fun adminConfirmOrRejectPayment(
        payment: PartnershipPayment,
        confirm: Boolean,
        referenceNote: String = ""
    ): Result<Unit> {
        return try {
            val adminUid = requireUserId()
            require(payment.id.isNotBlank()) { "Identifiant de paiement manquant." }

            val cleanReason = if (confirm) "" else referenceNote.trim().take(300)
            if (!confirm) {
                require(cleanReason.length >= 2) { "Veuillez indiquer une raison de refus (2 caractères minimum)." }
            }

            val newStatus = if (confirm) {
                PartnershipPaymentStatus.CONFIRME.firestoreValue
            } else {
                PartnershipPaymentStatus.REJETE.firestoreValue
            }
            val finalRef = payment.waveReference.trim().ifBlank {
                if (confirm) "ADMIN-CONFIRME" else "ADMIN-REJETE"
            }.take(80)

            val payRef = db.collection(COLLECTION_PAYMENTS).document(payment.id)
            val isPartnerPub = payment.type == PartnershipPaymentType.PUBLICATION_PARTENAIRE.firestoreValue &&
                payment.publicationId.isNotBlank()
            val pubRef = if (isPartnerPub) {
                db.collection(COLLECTION_PARTNER_PUBLICATIONS).document(payment.publicationId)
            } else null
            val spaceRef = if (payment.partnerId.isNotBlank() && (
                    payment.type == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue ||
                        payment.type == PartnershipPaymentType.MISE_EN_LIGNE_PARTENAIRE.firestoreValue
                    )
            ) {
                db.collection(COLLECTION_PARTNER_SPACES).document(payment.partnerId)
            } else null
            val partnerPubRef = if (payment.partnerId.isNotBlank() &&
                (payment.type == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue ||
                    payment.type == PartnershipPaymentType.MISE_EN_LIGNE_PARTENAIRE.firestoreValue)
            ) {
                db.collection(COLLECTION_PARTNER_PUBLIC).document(payment.partnerId)
            } else null
            val walletRef = if (confirm && payment.partnerId.isNotBlank() &&
                (payment.type == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue ||
                    payment.type == PartnershipPaymentType.MISE_EN_LIGNE_PARTENAIRE.firestoreValue)
            ) {
                db.collection(COLLECTION_PARTNER_WALLETS).document(payment.partnerId)
            } else null
            val preOwnerUid = payment.ownerUid.trim()
            val threadRef = if (!confirm && preOwnerUid.isNotBlank()) {
                db.collection(RelationRepository.COLLECTION_ASSISTANT_THREADS).document(preOwnerUid)
            } else null

            db.runTransaction { tx ->
                val paySnap = tx.get(payRef)
                val pubSnap = pubRef?.let { tx.get(it) }
                val spaceSnap = spaceRef?.let { tx.get(it) }
                val partnerPubSnap = partnerPubRef?.let { tx.get(it) }
                val walletSnap = walletRef?.let { tx.get(it) }
                val threadSnap = threadRef?.let { tx.get(it) }

                if (!paySnap.exists()) {
                    throw IllegalStateException("Paiement introuvable.")
                }

                val now = FieldValue.serverTimestamp()
                tx.update(
                    payRef,
                    mapOf(
                        "status" to newStatus,
                        "waveReference" to finalRef,
                        "confirmedBy" to adminUid,
                        "rejectionReason" to cleanReason,
                        "updatedAt" to now
                    )
                )

                if (pubRef != null && pubSnap != null && pubSnap.exists()) {
                    val existingVis = pubSnap.getString("visibility").orEmpty()
                    val existingMod = pubSnap.getString("moderationStatus").orEmpty()
                    val alreadyAccepted = (existingVis == VISIBILITY_PUBLIC ||
                        existingMod == ModerationStatus.ACCEPTEE.firestoreValue) &&
                        !pubSnap.isDocumentExpired()
                    if (confirm && alreadyAccepted) {
                        tx.update(
                            pubRef,
                            mapOf(
                                "paymentStatus" to newStatus,
                                "rejectionReason" to "",
                                "rejectionMessage" to "",
                                "updatedAt" to now
                            )
                        )
                    } else {
                        tx.update(
                            pubRef,
                            mapOf(
                                "visibility" to if (confirm) VISIBILITY_PENDING_VALIDATION else VISIBILITY_PENDING_PAYMENT,
                                "moderationStatus" to if (confirm) {
                                    ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue
                                } else {
                                    ModerationStatus.EN_ATTENTE_PAIEMENT.firestoreValue
                                },
                                "rejectionReason" to cleanReason,
                                "rejectionMessage" to if (confirm) "" else "Paiement invalide : $cleanReason",
                                "validatedBy" to "",
                                "paymentStatus" to newStatus,
                                "updatedAt" to now
                            )
                        )
                    }
                } else if (payment.type == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue) {
                    if (spaceRef != null && spaceSnap != null && spaceSnap.exists()) {
                        tx.update(
                            spaceRef,
                            mapOf(
                                "activationPaymentStatus" to newStatus,
                                "spaceEnabled" to confirm,
                                "updatedAt" to now
                            )
                        )
                    }
                    if (partnerPubRef != null && partnerPubSnap != null && partnerPubSnap.exists()) {
                        tx.update(
                            partnerPubRef,
                            mapOf(
                                "spaceEnabled" to confirm,
                                "updatedAt" to now
                            )
                        )
                    }
                } else if (payment.type == PartnershipPaymentType.MISE_EN_LIGNE_PARTENAIRE.firestoreValue) {
                    if (spaceRef != null && spaceSnap != null && spaceSnap.exists()) {
                        tx.update(
                            spaceRef,
                            mapOf(
                                "activationPaymentStatus" to newStatus,
                                "updatedAt" to now
                            )
                        )
                    }
                }

                if (confirm && walletRef != null && walletSnap != null && !walletSnap.exists()) {
                    val ownerUid = paySnap.getString("ownerUid")?.trim().orEmpty()
                        .ifBlank { payment.ownerUid.trim() }
                        .ifBlank { partnerPubSnap?.getString("ownerUid")?.trim().orEmpty() }
                        .ifBlank { spaceSnap?.getString("ownerUid")?.trim().orEmpty() }
                    val safeName = paySnap.getString("companyName")?.trim().orEmpty()
                        .ifBlank { payment.companyName.trim() }
                        .ifBlank { partnerPubSnap?.getString("companyName")?.trim().orEmpty() }
                        .take(140)
                        .let { if (it.length >= 2) it else "Partenaire RELATION MG" }
                    if (ownerUid.isNotBlank()) {
                        tx.set(
                            walletRef,
                            mapOf(
                                "partnerId" to payment.partnerId,
                                "ownerUid" to ownerUid,
                                "companyName" to safeName,
                                "balanceCfa" to 0L,
                                "totalEarnedCfa" to 0L,
                                "creditedPublicationsCount" to 0L,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                    }
                }

                if (!confirm && threadRef != null && threadSnap != null && preOwnerUid.isNotBlank()) {
                    val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                    val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                    val resolvedName = threadSnap.getString("userName")?.takeIf { it.isNotBlank() }
                        ?: paySnap.getString("companyName")?.takeIf { it.isNotBlank() }
                        ?: payment.companyName.takeIf { it.isNotBlank() }
                        ?: "Partenaire"
                    val amountCfa = paySnap.getLong("amountCfa") ?: payment.amountCfa
                    val targetLabel = when {
                        isPartnerPub -> pubSnap?.getString("title")?.takeIf { it.isNotBlank() } ?: "Publication partenaire"
                        payment.type == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue ->
                            "Activation Espace partenaire (${payment.companyName.ifBlank { resolvedName }})"
                        else -> "Dossier partenaire (${payment.companyName.ifBlank { resolvedName }})"
                    }
                    val dossierType = when {
                        isPartnerPub -> PaymentDossierTypes.PUBLICATION_PARTENAIRE
                        payment.type == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue ->
                            PaymentDossierTypes.ACTIVATION_ESPACE
                        else -> PaymentDossierTypes.MISE_EN_LIGNE_PARTENAIRE
                    }
                    val targetId = if (isPartnerPub) payment.publicationId else payment.partnerId
                    val titleText = "PAIEMENT INVALIDE – VEUILLEZ RÉESSAYER"
                    val bodyText = "Votre paiement de $amountCfa F CFA pour « $targetLabel » a été refusé.\nRaison du refus : $cleanReason\nUtilisez les boutons ci-dessous pour modifier votre dossier ou réessayer le paiement."
                    val msgRef = threadRef.collection(RelationRepository.SUBCOLLECTION_MESSAGES).document()

                    tx.set(
                        threadRef,
                        mapOf(
                            "userId" to preOwnerUid,
                            "userName" to resolvedName.take(100),
                            "userVille" to threadSnap.getString("userVille").orEmpty().take(100),
                            "userWhatsapp" to threadSnap.getString("userWhatsapp").orEmpty().take(30),
                            "userEmail" to threadSnap.getString("userEmail").orEmpty().take(160),
                            "lastMessageText" to bodyText.take(2000),
                            "lastMessageKind" to AssistantAdminMessageKind.ANNONCE_IMPORTANTE,
                            "lastMessageTitle" to titleText,
                            "lastSenderUid" to adminUid,
                            "lastSenderRole" to AssistantSenderRole.ADMIN,
                            "lastSenderName" to "Administration RELATION MG",
                            "unreadCountForUser" to (existingUserUnread + 1L).coerceAtMost(100_000L),
                            "unreadCountForAdmin" to 0L,
                            "createdAt" to (existingCreatedAt ?: now),
                            "updatedAt" to now
                        )
                    )
                    tx.set(
                        msgRef,
                        mapOf(
                            "messageId" to msgRef.id,
                            "threadUserId" to preOwnerUid,
                            "senderUid" to adminUid,
                            "senderRole" to AssistantSenderRole.ADMIN,
                            "senderName" to "Administration RELATION MG",
                            "messageKind" to AssistantAdminMessageKind.ANNONCE_IMPORTANTE,
                            "title" to titleText,
                            "body" to bodyText.take(2000),
                            "paymentId" to payment.id,
                            "paymentDossierType" to dossierType,
                            "paymentPartnerId" to payment.partnerId,
                            "paymentTargetId" to targetId,
                            "paymentAmountCfa" to amountCfa,
                            "paymentStatus" to PartnershipPaymentStatus.REJETE.firestoreValue,
                            "paymentRejectionReason" to cleanReason,
                            "createdAt" to now
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("adminConfirmOrRejectPayment", e)
            Result.failure(e)
        }
    }

    suspend fun adminSaveFormConfig(
        activityType: PartnerActivityType,
        fields: List<PartnershipFormFieldSpec>,
        spaceActivationFeeCfa: Long,
        publicationFeeCfa: Long
    ): Result<Unit> {
        return try {
            val adminUid = requireUserId()
            val orderedFields = fields.mapIndexed { idx, spec ->
                mapOf(
                    "id" to spec.id,
                    "label" to spec.label.trim(),
                    "placeholder" to spec.placeholder.trim(),
                    "fieldType" to spec.fieldType,
                    "requiredField" to spec.requiredField,
                    "privateField" to spec.privateField,
                    "systemKey" to spec.systemKey,
                    "sortOrder" to (idx + 1)
                )
            }
            db.collection(COLLECTION_FORM_CONFIGS)
                .document(activityType.firestoreValue)
                .set(
                    mapOf(
                        "activityType" to activityType.firestoreValue,
                        "fields" to orderedFields,
                        "spaceActivationFeeCfa" to spaceActivationFeeCfa,
                        "publicationFeeCfa" to publicationFeeCfa,
                        "updatedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError("adminSaveFormConfig", e)
            Result.failure(e)
        }
    }

    private fun handleFirestoreError(operation: String, error: Throwable) {
        if (error is FirebaseFirestoreException) {
            Log.e(
                TAG,
                "Firestore error during $operation [${error.code}]: ${error.localizedMessage}",
                error
            )
        } else {
            Log.e(TAG, "Error during $operation: ${error.localizedMessage}", error)
        }
    }

    companion object {
        private const val TAG = "PartnershipRepo"
        const val ADMIN_EMAIL = "filantmael225@gmail.com"
        const val VISIBILITY_PUBLIC = ModerationVisibility.PUBLIC
        const val VISIBILITY_PENDING_PAYMENT = ModerationVisibility.PENDING_PAYMENT
        const val VISIBILITY_PENDING_VALIDATION = ModerationVisibility.PENDING_VALIDATION
        const val VISIBILITY_REJECTED = ModerationVisibility.REJECTED

        const val COLLECTION_ADMINS = "admins"
        const val COLLECTION_FORM_CONFIGS = "partnership_form_configs"
        const val COLLECTION_REQUESTS = "partnership_requests"
        const val COLLECTION_PARTNERSHIP_QUOTAS = "partnership_quotas"
        const val COLLECTION_PARTNER_PRIVATE = "partner_private"
        const val COLLECTION_PARTNER_PUBLIC = "partner_public"
        const val COLLECTION_PARTNER_SPACES = "partner_spaces"
        const val COLLECTION_PARTNER_PUBLICATIONS = "partner_publications"
        const val COLLECTION_PAYMENTS = "partnership_payments"
        const val COLLECTION_PARTNER_WALLETS = "partner_wallets"
        const val COLLECTION_PARTNER_WALLET_TRANSACTIONS = "partner_wallet_transactions"
    }
}

internal data class WalletCreditPlan(
    val associatedPartnerId: String,
    val txRef: DocumentReference,
    val walletRef: DocumentReference,
    val partnerOwnerUid: String,
    val partnerCompanyName: String,
    val sourceType: String,
    val sourcePublicationId: String,
    val sourceTitle: String,
    val adminUid: String,
    val walletExists: Boolean,
    val hasCreatedAt: Boolean,
    val walletHasOwnerUid: Boolean,
    val currentBalance: Long,
    val currentEarned: Long,
    val currentCount: Long
)

private val VALID_FIRESTORE_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

internal fun prepareAssociatedPartnerWalletCredit(
    tx: Transaction,
    db: FirebaseFirestore,
    associatedPartnerId: String,
    txDocId: String,
    sourceType: String,
    sourcePublicationId: String,
    sourceTitle: String,
    adminUid: String
): WalletCreditPlan? {
    val cleanPartnerId = associatedPartnerId.trim()
    val cleanTxDocId = txDocId.trim()
    val cleanPubId = sourcePublicationId.trim()
    if (!VALID_FIRESTORE_DOC_ID_REGEX.matches(cleanPartnerId) ||
        !VALID_FIRESTORE_DOC_ID_REGEX.matches(cleanTxDocId) ||
        !VALID_FIRESTORE_DOC_ID_REGEX.matches(cleanPubId)
    ) {
        return null
    }

    val txRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document(cleanTxDocId)
    val walletRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLETS).document(cleanPartnerId)
    val partnerPubRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_PUBLIC).document(cleanPartnerId)
    val partnerReqRef = db.collection(PartnershipRepository.COLLECTION_REQUESTS).document(cleanPartnerId)
    val partnerSpaceRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_SPACES).document(cleanPartnerId)

    val txSnap = tx.get(txRef)
    val walletSnap = tx.get(walletRef)
    val partnerPubSnap = tx.get(partnerPubRef)
    val partnerReqSnap = tx.get(partnerReqRef)
    val partnerSpaceSnap = tx.get(partnerSpaceRef)

    if (txSnap.exists()) return null

    val walletOwner = walletSnap.getString("ownerUid")?.trim().orEmpty()
    val ownerUid = walletOwner
        .ifBlank { partnerPubSnap.getString("ownerUid")?.trim().orEmpty() }
        .ifBlank { partnerReqSnap.getString("ownerUid")?.trim().orEmpty() }
        .ifBlank { partnerSpaceSnap.getString("ownerUid")?.trim().orEmpty() }
    if (ownerUid.isBlank()) return null

    val rawName = walletSnap.getString("companyName")?.trim().orEmpty()
        .ifBlank { partnerPubSnap.getString("companyName")?.trim().orEmpty() }
        .ifBlank { partnerReqSnap.getString("companyName")?.trim().orEmpty() }
        .ifBlank { partnerSpaceSnap.getString("companyName")?.trim().orEmpty() }
    val safeCompanyName = rawName.take(140).let { if (it.length >= 2) it else "Partenaire RELATION MG" }
    val safeTitle = sourceTitle.trim().ifBlank { PartnerWalletSourceType.labelFor(sourceType) }.take(160)

    return WalletCreditPlan(
        associatedPartnerId = cleanPartnerId,
        txRef = txRef,
        walletRef = walletRef,
        partnerOwnerUid = ownerUid,
        partnerCompanyName = safeCompanyName,
        sourceType = sourceType,
        sourcePublicationId = cleanPubId,
        sourceTitle = safeTitle,
        adminUid = adminUid,
        walletExists = walletSnap.exists(),
        hasCreatedAt = walletSnap.getTimestamp("createdAt") != null,
        walletHasOwnerUid = walletOwner.isNotBlank(),
        currentBalance = (walletSnap.get("balanceCfa") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
        currentEarned = (walletSnap.get("totalEarnedCfa") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
        currentCount = (walletSnap.get("creditedPublicationsCount") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
    )
}

internal fun executeAssociatedPartnerWalletCredit(tx: Transaction, plan: WalletCreditPlan?) {
    if (plan == null) return
    val reward = PartnershipFormConfig.PARTNER_REWARD_PER_PUBLICATION_CFA
    val now = FieldValue.serverTimestamp()
    if (plan.walletExists) {
        val updates = mutableMapOf<String, Any>(
            "partnerId" to plan.associatedPartnerId,
            "balanceCfa" to (plan.currentBalance + reward),
            "totalEarnedCfa" to (plan.currentEarned + reward),
            "creditedPublicationsCount" to (plan.currentCount + 1L),
            "companyName" to plan.partnerCompanyName,
            "updatedAt" to now
        )
        if (!plan.hasCreatedAt) {
            updates["createdAt"] = now
        }
        if (!plan.walletHasOwnerUid) {
            updates["ownerUid"] = plan.partnerOwnerUid
        }
        tx.update(plan.walletRef, updates)
    } else {
        tx.set(
            plan.walletRef,
            mapOf(
                "partnerId" to plan.associatedPartnerId,
                "ownerUid" to plan.partnerOwnerUid,
                "companyName" to plan.partnerCompanyName,
                "balanceCfa" to reward,
                "totalEarnedCfa" to reward,
                "creditedPublicationsCount" to 1L,
                "createdAt" to now,
                "updatedAt" to now
            )
        )
    }
    tx.set(
        plan.txRef,
        mapOf(
            "partnerId" to plan.associatedPartnerId,
            "partnerOwnerUid" to plan.partnerOwnerUid,
            "transactionType" to PartnerWalletTransactionType.CREDIT,
            "amountCfa" to reward,
            "sourceType" to plan.sourceType,
            "sourcePublicationId" to plan.sourcePublicationId,
            "sourceTitle" to plan.sourceTitle,
            "creditedByUid" to plan.adminUid,
            "createdAt" to now
        )
    )
}
