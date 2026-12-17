package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await

sealed interface AccountBindingResult {
    data class Success(val profile: UserProfileDoc) : AccountBindingResult
    data object EmailAlreadyBoundToDifferentPhone : AccountBindingResult
    data object PhoneAlreadyBoundToDifferentEmail : AccountBindingResult
    data object NeedsRegistrationInfo : AccountBindingResult
    data class Error(val message: String) : AccountBindingResult
}

class RelationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("L'utilisateur doit être connecté avant d'accéder à Firestore.")
    }

    private fun Timestamp?.toEpochNanos(): Long {
        if (this == null) return 0L
        return seconds * 1_000_000_000L + nanoseconds.toLong()
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        val email = user.email?.trim()?.lowercase().orEmpty()
        if (email == PartnershipRepository.ADMIN_EMAIL && user.isEmailVerified) {
            return true
        }
        return try {
            val snap = db.collection(PartnershipRepository.COLLECTION_ADMINS).document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun verifyOrBindAccount(
        nomInput: String,
        villeInput: String,
        phoneInput: String,
        allowReconnectOnlyWhenFieldsEmpty: Boolean = true,
        acceptedCguVersion: Long = 0L
    ): AccountBindingResult {
        val currentUser = auth.currentUser
            ?: return AccountBindingResult.Error("L'utilisateur doit être connecté avant de vérifier son compte.")
        val uid = currentUser.uid
        val normalizedEmail = currentUser.email?.trim()?.lowercase().orEmpty()
        if (normalizedEmail.isBlank()) {
            return AccountBindingResult.Error("Impossible de récupérer l'adresse Gmail depuis votre compte Google.")
        }

        val emailHash = sha256Hex(normalizedEmail)
        val cleanNom = nomInput.trim()
        val cleanVille = villeInput.trim()
        val cleanPhoneDisplay = phoneInput.trim()
        val enteredPhoneNorm = normalizePhoneNumber(cleanPhoneDisplay)

        if (cleanPhoneDisplay.isNotEmpty() && enteredPhoneNorm.length !in 8..15) {
            return AccountBindingResult.Error("Veuillez saisir un numéro de téléphone valide (8 chiffres minimum).")
        }

        val userRef = db.collection("users").document(uid)
        val emailBindingRef = db.collection("email_bindings").document(emailHash)
        val phoneBindingRef = enteredPhoneNorm
            .takeIf { it.length in 8..15 }
            ?.let { db.collection("phone_bindings").document(it) }

        return try {
            val userSnap = userRef.get().await()
            val existingProfile = if (userSnap.exists()) {
                userSnap.toObject(
                    UserProfileDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            val emailBindingSnap = emailBindingRef.get().await()
            val phoneBindingSnap = phoneBindingRef?.get()?.await()

            // 1. Existing bound account on this UID
            if (existingProfile != null && existingProfile.isAccountBound) {
                val boundPhone = existingProfile.phoneNormalized.ifBlank {
                    normalizePhoneNumber(existingProfile.whatsapp)
                }
                val boundEmail = existingProfile.email.trim().lowercase()
                if (boundEmail.isNotBlank() && boundEmail != normalizedEmail) {
                    return AccountBindingResult.EmailAlreadyBoundToDifferentPhone
                }
                if (enteredPhoneNorm.isNotEmpty() && enteredPhoneNorm != boundPhone) {
                    return AccountBindingResult.EmailAlreadyBoundToDifferentPhone
                }
                if (phoneBindingSnap != null && phoneBindingSnap.exists()) {
                    val phoneOwner = phoneBindingSnap.getString("ownerUid").orEmpty()
                    val phoneEmailHash = phoneBindingSnap.getString("emailHash").orEmpty()
                    if (phoneOwner != uid || phoneEmailHash != emailHash) {
                        return AccountBindingResult.PhoneAlreadyBoundToDifferentEmail
                    }
                }
                if (acceptedCguVersion > existingProfile.cguVersion) {
                    runCatching {
                        userRef.update(
                            mapOf(
                                "cguVersion" to acceptedCguVersion,
                                "cguAcceptedAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                syncUserDirectoryEntry(
                    userId = uid,
                    nom = existingProfile.nom,
                    ville = existingProfile.ville,
                    whatsapp = existingProfile.whatsapp,
                    email = existingProfile.email.ifBlank { normalizedEmail },
                    hasFcmToken = existingProfile.fcmToken.isNotBlank()
                )
                return AccountBindingResult.Success(
                    if (acceptedCguVersion > existingProfile.cguVersion) {
                        existingProfile.copy(cguVersion = acceptedCguVersion)
                    } else {
                        existingProfile
                    }
                )
            }

            // 2. Email hash index already owned by another UID
            if (emailBindingSnap.exists()) {
                val existingEmailOwner = emailBindingSnap.getString("ownerUid").orEmpty()
                if (existingEmailOwner != uid) {
                    return AccountBindingResult.EmailAlreadyBoundToDifferentPhone
                }
            }

            // 3. Reconnect-only attempt (blank inputs) on an account never bound yet
            if (allowReconnectOnlyWhenFieldsEmpty &&
                cleanNom.isEmpty() &&
                cleanVille.isEmpty() &&
                enteredPhoneNorm.isEmpty()
            ) {
                return AccountBindingResult.NeedsRegistrationInfo
            }

            // 4. Validate required registration info before creating permanent binding
            if (cleanNom.length < 3 || cleanVille.length < 2 || enteredPhoneNorm.length !in 8..15) {
                return AccountBindingResult.NeedsRegistrationInfo
            }

            // 5. Phone already bound to another Gmail / UID
            if (phoneBindingSnap != null && phoneBindingSnap.exists()) {
                val existingPhoneOwner = phoneBindingSnap.getString("ownerUid").orEmpty()
                val existingPhoneEmailHash = phoneBindingSnap.getString("emailHash").orEmpty()
                if (existingPhoneOwner != uid || existingPhoneEmailHash != emailHash) {
                    return AccountBindingResult.PhoneAlreadyBoundToDifferentEmail
                }
            }

            // 6. Atomically create phone_bindings, email_bindings, and bound users/{uid}
            val batch = db.batch()
            if (phoneBindingRef != null && (phoneBindingSnap == null || !phoneBindingSnap.exists())) {
                batch.set(
                    phoneBindingRef,
                    mapOf(
                        "phoneNormalized" to enteredPhoneNorm,
                        "ownerUid" to uid,
                        "emailHash" to emailHash,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (!emailBindingSnap.exists()) {
                batch.set(
                    emailBindingRef,
                    mapOf(
                        "emailHash" to emailHash,
                        "ownerUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (userSnap.exists()) {
                val updatePayload = linkedMapOf<String, Any>(
                    "nom" to cleanNom,
                    "ville" to cleanVille,
                    "whatsapp" to cleanPhoneDisplay,
                    "email" to normalizedEmail,
                    "phoneNormalized" to enteredPhoneNorm,
                    "isAccountBound" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (acceptedCguVersion > 0L) {
                    updatePayload["cguVersion"] = acceptedCguVersion
                    updatePayload["cguAcceptedAt"] = FieldValue.serverTimestamp()
                }
                batch.update(userRef, updatePayload)
            } else {
                val createPayload = linkedMapOf<String, Any>(
                    "userId" to uid,
                    "nom" to cleanNom,
                    "ville" to cleanVille,
                    "whatsapp" to cleanPhoneDisplay,
                    "email" to normalizedEmail,
                    "phoneNormalized" to enteredPhoneNorm,
                    "isAccountBound" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (acceptedCguVersion > 0L) {
                    createPayload["cguVersion"] = acceptedCguVersion
                    createPayload["cguAcceptedAt"] = FieldValue.serverTimestamp()
                }
                batch.set(userRef, createPayload)
            }

            try {
                batch.commit().await()
            } catch (e: Exception) {
                val fsEx = generateSequence<Throwable>(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsEx?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    fsEx?.code == FirebaseFirestoreException.Code.ALREADY_EXISTS
                ) {
                    val recheckPhone = phoneBindingRef?.get()?.await()
                    if (recheckPhone != null && recheckPhone.exists() &&
                        recheckPhone.getString("ownerUid") != uid
                    ) {
                        return AccountBindingResult.PhoneAlreadyBoundToDifferentEmail
                    }
                    val recheckEmail = emailBindingRef.get().await()
                    if (recheckEmail.exists() && recheckEmail.getString("ownerUid") != uid) {
                        return AccountBindingResult.EmailAlreadyBoundToDifferentPhone
                    }
                }
                throw e
            }

            val savedSnap = userRef.get().await()
            val savedProfile = savedSnap.toObject(
                UserProfileDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfileDoc(
                id = uid,
                userId = uid,
                nom = cleanNom,
                ville = cleanVille,
                whatsapp = cleanPhoneDisplay,
                email = normalizedEmail,
                phoneNormalized = enteredPhoneNorm,
                isAccountBound = true
            )
            syncUserDirectoryEntry(
                userId = uid,
                nom = savedProfile.nom.ifBlank { cleanNom },
                ville = savedProfile.ville.ifBlank { cleanVille },
                whatsapp = savedProfile.whatsapp.ifBlank { cleanPhoneDisplay },
                email = savedProfile.email.ifBlank { normalizedEmail },
                hasFcmToken = savedProfile.fcmToken.isNotBlank()
            )
            AccountBindingResult.Success(savedProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            AccountBindingResult.Error(e.localizedMessage ?: "Erreur lors de la vérification du compte.")
        }
    }

    suspend fun loadUserProfile(): Result<UserProfileDoc?> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(
                    UserProfileDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfile(nom: String, ville: String, whatsapp: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docRef = db.collection("users").document(uid)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val isBound = existing.getBoolean("isAccountBound") == true
                val updates = if (isBound) {
                    mapOf(
                        "nom" to nom.trim(),
                        "ville" to ville.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf(
                        "nom" to nom.trim(),
                        "ville" to ville.trim(),
                        "whatsapp" to whatsapp.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "nom" to nom.trim(),
                    "ville" to ville.trim(),
                    "whatsapp" to whatsapp.trim(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            val currentEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty()
            syncUserDirectoryEntry(
                userId = uid,
                nom = nom.trim(),
                ville = ville.trim(),
                whatsapp = whatsapp.trim(),
                email = currentEmail,
                hasFcmToken = existing.getString("fcmToken").orEmpty().isNotBlank()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveUserSelfie(
        nomFallback: String,
        villeFallback: String,
        whatsappFallback: String,
        selfieBase64: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docRef = db.collection("users").document(uid)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "selfiePhotoBase64" to selfieBase64,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val safeNom = nomFallback.trim().let { if (it.length >= 2) it else "Utilisateur" }
                val safeVille = villeFallback.trim().let { if (it.length >= 2) it else "Abidjan" }
                val payload = mapOf(
                    "userId" to uid,
                    "nom" to safeNom,
                    "ville" to safeVille,
                    "whatsapp" to whatsappFallback.trim(),
                    "selfiePhotoBase64" to selfieBase64,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Mismatch between active user and requested profile." }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfileDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    emit(null)
                }
        )
    }

    fun observeIdentitySubmissionsAdmin(): Flow<List<UserProfileDoc>> = flow {
        requireUserId()
        val path = "users"
        emitAll(
            db.collection(path)
                .whereEqualTo("idTermsAccepted", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { doc ->
                        doc.idRectoBase64.isNotBlank() ||
                            doc.idVersoBase64.isNotBlank() ||
                            doc.idStatus.isNotBlank()
                    }.sortedWith(
                        compareBy<UserProfileDoc>(
                            {
                                when {
                                    it.idStatus == ID_STATUS_PENDING_VALIDATION -> 0
                                    it.idStatus == ID_STATUS_REJECTED -> 1
                                    it.idVerified || it.idStatus == ID_STATUS_VERIFIED -> 2
                                    else -> 3
                                }
                            },
                            { -maxOf(it.updatedAt.toEpochNanos(), it.createdAt.toEpochNanos()) }
                        )
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun adminDecideIdentitySubmission(
        targetUserId: String,
        accept: Boolean,
        rejectionReason: String = ""
    ): Result<Unit> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanTargetUid = targetUserId.trim()
        if (cleanTargetUid.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant utilisateur invalide."))
        }
        val cleanReason = rejectionReason.trim().take(500)
        if (!accept && cleanReason.length < 2) {
            return Result.failure(IllegalArgumentException("Veuillez indiquer un motif de refus."))
        }
        val docRef = db.collection("users").document(cleanTargetUid)
        return try {
            val updates = if (accept) {
                mapOf(
                    "idVerified" to true,
                    "idStatus" to ID_STATUS_VERIFIED,
                    "idRejectionReason" to "",
                    "idReviewedBy" to adminUid,
                    "idReviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "idVerified" to false,
                    "idStatus" to ID_STATUS_REJECTED,
                    "idRejectionReason" to cleanReason,
                    "idReviewedBy" to adminUid,
                    "idReviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveIdentityVerification(
        nomFallback: String,
        villeFallback: String,
        whatsappFallback: String,
        docTypes: List<String>,
        rectoBase64: String,
        versoBase64: String,
        termsAccepted: Boolean
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docRef = db.collection("users").document(uid)
        val cleanDocTypes = docTypes.take(4)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "idDocTypes" to cleanDocTypes,
                        "idRectoBase64" to rectoBase64,
                        "idVersoBase64" to versoBase64,
                        "idTermsAccepted" to termsAccepted,
                        "idVerified" to false,
                        "idStatus" to ID_STATUS_PENDING_VALIDATION,
                        "idRejectionReason" to "",
                        "idReviewedBy" to "",
                        "idReviewedAt" to null,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val safeNom = nomFallback.trim().let { if (it.length >= 2) it else "Utilisateur" }
                val safeVille = villeFallback.trim().let { if (it.length >= 2) it else "Abidjan" }
                val payload = mapOf(
                    "userId" to uid,
                    "nom" to safeNom,
                    "ville" to safeVille,
                    "whatsapp" to whatsappFallback.trim(),
                    "idDocTypes" to cleanDocTypes,
                    "idRectoBase64" to rectoBase64,
                    "idVersoBase64" to versoBase64,
                    "idTermsAccepted" to termsAccepted,
                    "idVerified" to false,
                    "idStatus" to ID_STATUS_PENDING_VALIDATION,
                    "idRejectionReason" to "",
                    "idReviewedBy" to "",
                    "idReviewedAt" to null,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveFcmToken(token: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanToken = token.trim()
        if (cleanToken.isEmpty() || cleanToken.length > 512) {
            return Result.success(Unit)
        }
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existingToken = snap.getString("fcmToken").orEmpty()
                if (existingToken != cleanToken) {
                    docRef.update(
                        mapOf(
                            "fcmToken" to cleanToken,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                syncUserDirectoryEntry(
                    userId = uid,
                    nom = snap.getString("nom").orEmpty(),
                    ville = snap.getString("ville").orEmpty(),
                    whatsapp = snap.getString("whatsapp").orEmpty(),
                    email = snap.getString("email").orEmpty()
                        .ifBlank { auth.currentUser?.email?.trim()?.lowercase().orEmpty() },
                    hasFcmToken = true
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveUserCguAcceptance(cguVersion: Long): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (cguVersion <= 0L) return Result.success(Unit)
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existingVersion = snap.getLong("cguVersion") ?: 0L
                if (cguVersion > existingVersion) {
                    docRef.update(
                        mapOf(
                            "cguVersion" to cguVersion,
                            "cguAcceptedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncUserDirectoryEntry(
        userId: String,
        nom: String,
        ville: String,
        whatsapp: String,
        email: String,
        hasFcmToken: Boolean
    ) {
        if (userId.isBlank()) return
        val authUid = auth.currentUser?.uid ?: return
        if (authUid != userId) return
        val safeNom = nom.trim().ifBlank {
            auth.currentUser?.displayName?.trim().orEmpty()
        }.ifBlank { "Utilisateur" }.take(100)
        val safeVille = ville.trim().ifBlank { "Côte d'Ivoire" }.take(100)
        val safeWhatsapp = whatsapp.trim().take(30)
        val safeEmail = email.trim().lowercase()
            .ifBlank { auth.currentUser?.email?.trim()?.lowercase().orEmpty() }
            .take(160)
        val dirRef = db.collection(COLLECTION_USER_DIRECTORY).document(userId)
        runCatching {
            dirRef.set(
                mapOf(
                    "userId" to userId,
                    "nom" to safeNom,
                    "ville" to safeVille,
                    "whatsapp" to safeWhatsapp,
                    "email" to safeEmail,
                    "hasFcmToken" to hasFcmToken,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }.onFailure { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err as? Exception ?: Exception(err), OperationType.WRITE, dirRef.path)
        }
    }

    fun observeUserDirectoryAdmin(): Flow<List<UserDirectoryEntry>> = flow {
        requireUserId()
        val path = COLLECTION_USER_DIRECTORY
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserDirectoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<UserDirectoryEntry> { it.nom.lowercase() }
                            .thenByDescending { it.updatedAt.toEpochNanos() }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAssistantAdminMessagesForUser(userId: String): Flow<List<AssistantAdminMessage>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Mismatch between active user and assistant messages." }
        val path = COLLECTION_ASSISTANT_ADMIN_MESSAGES
        val allFlow = db.collection(path)
            .whereEqualTo("targetType", AssistantAdminTargetType.ALL)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AssistantAdminMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
        val directFlow = db.collection(path)
            .whereArrayContains("recipientUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AssistantAdminMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
        emitAll(
            combine(allFlow, directFlow) { broadcastList, directList ->
                (broadcastList + directList)
                    .distinctBy { it.id.ifBlank { it.messageId } }
                    .sortedWith(
                        compareBy<AssistantAdminMessage> {
                            maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos())
                        }.thenBy { it.id }
                    )
            }.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser != null) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                emit(emptyList())
            }
        )
    }

    fun observeAllAssistantAdminMessagesAdmin(): Flow<List<AssistantAdminMessage>> = flow {
        requireUserId()
        val path = COLLECTION_ASSISTANT_ADMIN_MESSAGES
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AssistantAdminMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending {
                        maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos())
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun sendAdminAssistantMessage(
        targetType: String,
        recipientUids: List<String>,
        recipientLabels: List<String>,
        messageKind: String,
        title: String,
        body: String
    ): Result<String> {
        val senderUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanType = targetType.trim().uppercase()
        if (cleanType !in setOf(
                AssistantAdminTargetType.SINGLE,
                AssistantAdminTargetType.MULTI,
                AssistantAdminTargetType.ALL
            )
        ) {
            return Result.failure(IllegalArgumentException("Type de destinataire invalide."))
        }
        val cleanUids = if (cleanType == AssistantAdminTargetType.ALL) {
            emptyList()
        } else {
            recipientUids.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(100)
        }
        if (cleanType == AssistantAdminTargetType.SINGLE && cleanUids.size != 1) {
            return Result.failure(IllegalArgumentException("Sélectionnez exactement un utilisateur."))
        }
        if (cleanType == AssistantAdminTargetType.MULTI && cleanUids.isEmpty()) {
            return Result.failure(IllegalArgumentException("Sélectionnez au moins un utilisateur."))
        }
        val cleanLabels = if (cleanType == AssistantAdminTargetType.ALL) {
            listOf("Tous les utilisateurs")
        } else {
            recipientLabels.map { it.trim().take(120) }.filter { it.isNotBlank() }.take(100)
        }
        val cleanKind = if (messageKind.trim().uppercase() == AssistantAdminMessageKind.ANNONCE_IMPORTANTE) {
            AssistantAdminMessageKind.ANNONCE_IMPORTANTE
        } else {
            AssistantAdminMessageKind.MESSAGE
        }
        val cleanBody = body.trim().take(2000)
        if (cleanBody.length < 2) {
            return Result.failure(IllegalArgumentException("Veuillez saisir un message d'au moins 2 caractères."))
        }
        val cleanTitle = title.trim().take(160)
        val docRef = db.collection(COLLECTION_ASSISTANT_ADMIN_MESSAGES).document()
        return try {
            docRef.set(
                mapOf(
                    "messageId" to docRef.id,
                    "senderUid" to senderUid,
                    "senderName" to "Administration RELATION MG",
                    "targetType" to cleanType,
                    "recipientUids" to cleanUids,
                    "recipientLabels" to cleanLabels,
                    "messageKind" to cleanKind,
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeMyAssistantThread(userId: String): Flow<AssistantThread?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Mismatch between active user and assistant thread." }
        val docRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            AssistantThread::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    emit(null)
                }
        )
    }

    fun observeAssistantThreadMessages(userId: String): Flow<List<AssistantMessage>> = flow {
        requireUserId()
        val path = "$COLLECTION_ASSISTANT_THREADS/$userId/$SUBCOLLECTION_MESSAGES"
        emitAll(
            db.collection(COLLECTION_ASSISTANT_THREADS)
                .document(userId)
                .collection(SUBCOLLECTION_MESSAGES)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AssistantMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<AssistantMessage> { it.createdAt.toEpochNanos() }
                            .thenBy { it.id }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAllAssistantThreadsAdmin(): Flow<List<AssistantThread>> = flow {
        requireUserId()
        val path = COLLECTION_ASSISTANT_THREADS
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AssistantThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<AssistantThread> { it.unreadCountForAdmin > 0L }
                            .thenByDescending { maxOf(it.updatedAt.toEpochNanos(), it.createdAt.toEpochNanos()) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun sendUserAssistantMessage(
        userId: String,
        senderName: String,
        userVille: String,
        userWhatsapp: String,
        userEmail: String,
        body: String
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (uid != userId) {
            return Result.failure(IllegalArgumentException("Compte utilisateur invalide."))
        }
        val cleanBody = body.trim().take(2000)
        if (cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Veuillez saisir un message."))
        }
        val safeName = senderName.trim().ifBlank { "Utilisateur RELATION MG" }.take(100)
        val safeVille = userVille.trim().take(100)
        val safeWhatsapp = userWhatsapp.trim().take(30)
        val safeEmail = userEmail.trim().lowercase()
            .ifBlank { auth.currentUser?.email?.trim()?.lowercase().orEmpty() }
            .take(160)

        val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(uid)
        val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document()
        return try {
            db.runTransaction { tx ->
                val existingSnap = tx.get(threadRef)
                val existingAdminUnread = (existingSnap.getLong("unreadCountForAdmin") ?: 0L).coerceAtLeast(0L)
                val existingUserUnread = (existingSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                val existingCreatedAt = existingSnap.getTimestamp("createdAt")
                val threadPayload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "userName" to safeName,
                    "userVille" to safeVille,
                    "userWhatsapp" to safeWhatsapp,
                    "userEmail" to safeEmail,
                    "lastMessageText" to cleanBody,
                    "lastMessageKind" to AssistantAdminMessageKind.MESSAGE,
                    "lastMessageTitle" to "",
                    "lastSenderUid" to uid,
                    "lastSenderRole" to AssistantSenderRole.USER,
                    "lastSenderName" to safeName,
                    "unreadCountForUser" to existingUserUnread,
                    "unreadCountForAdmin" to (existingAdminUnread + 1L).coerceAtMost(100_000L),
                    "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(threadRef, threadPayload)
                tx.set(
                    msgRef,
                    mapOf(
                        "messageId" to msgRef.id,
                        "threadUserId" to uid,
                        "senderUid" to uid,
                        "senderRole" to AssistantSenderRole.USER,
                        "senderName" to safeName,
                        "messageKind" to AssistantAdminMessageKind.MESSAGE,
                        "title" to "",
                        "body" to cleanBody,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                msgRef.id
            }.await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, threadRef.path)
            Result.failure(e)
        }
    }

    suspend fun markAssistantThreadReadByUser(userId: String) {
        val uid = auth.currentUser?.uid ?: return
        if (uid != userId) return
        val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(userId)
        runCatching {
            val snap = threadRef.get().await()
            if (snap.exists() && (snap.getLong("unreadCountForUser") ?: 0L) > 0L) {
                threadRef.update("unreadCountForUser", 0L).await()
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
    }

    suspend fun markAssistantThreadReadByAdmin(userId: String) {
        if (auth.currentUser == null || userId.isBlank()) return
        val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(userId)
        runCatching {
            val snap = threadRef.get().await()
            if (snap.exists() && (snap.getLong("unreadCountForAdmin") ?: 0L) > 0L) {
                threadRef.update("unreadCountForAdmin", 0L).await()
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
    }

    suspend fun sendAdminAssistantReply(
        targetUserId: String,
        fallbackUser: UserDirectoryEntry?,
        messageKind: String,
        title: String,
        body: String
    ): Result<String> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanUserId = targetUserId.trim()
        if (cleanUserId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Utilisateur cible invalide."))
        }
        val cleanBody = body.trim().take(2000)
        if (cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Veuillez saisir un message."))
        }
        val cleanKind = if (messageKind.trim().uppercase() == AssistantAdminMessageKind.ANNONCE_IMPORTANTE) {
            AssistantAdminMessageKind.ANNONCE_IMPORTANTE
        } else {
            AssistantAdminMessageKind.MESSAGE
        }
        val cleanTitle = title.trim().take(160)
        val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(cleanUserId)
        val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document()
        return try {
            db.runTransaction { tx ->
                val existingSnap = tx.get(threadRef)
                val existingUserUnread = (existingSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                val existingCreatedAt = existingSnap.getTimestamp("createdAt")
                val resolvedName = existingSnap.getString("userName")?.takeIf { it.isNotBlank() }
                    ?: fallbackUser?.nom?.trim()?.takeIf { it.isNotBlank() }
                    ?: "Utilisateur"
                val resolvedVille = existingSnap.getString("userVille")
                    ?: fallbackUser?.ville?.trim().orEmpty()
                val resolvedWhatsapp = existingSnap.getString("userWhatsapp")
                    ?: fallbackUser?.whatsapp?.trim().orEmpty()
                val resolvedEmail = existingSnap.getString("userEmail")
                    ?: fallbackUser?.email?.trim().orEmpty()
                tx.set(
                    threadRef,
                    mapOf(
                        "userId" to cleanUserId,
                        "userName" to resolvedName.take(100),
                        "userVille" to resolvedVille.take(100),
                        "userWhatsapp" to resolvedWhatsapp.take(30),
                        "userEmail" to resolvedEmail.take(160),
                        "lastMessageText" to cleanBody,
                        "lastMessageKind" to cleanKind,
                        "lastMessageTitle" to cleanTitle,
                        "lastSenderUid" to adminUid,
                        "lastSenderRole" to AssistantSenderRole.ADMIN,
                        "lastSenderName" to "Administration RELATION MG",
                        "unreadCountForUser" to (existingUserUnread + 1L).coerceAtMost(100_000L),
                        "unreadCountForAdmin" to 0L,
                        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    msgRef,
                    mapOf(
                        "messageId" to msgRef.id,
                        "threadUserId" to cleanUserId,
                        "senderUid" to adminUid,
                        "senderRole" to AssistantSenderRole.ADMIN,
                        "senderName" to "Administration RELATION MG",
                        "messageKind" to cleanKind,
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                msgRef.id
            }.await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, threadRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendAdminAssistantBroadcastToThreads(
        targetType: String,
        selectedUserIds: List<String>,
        userDirectoryEntries: List<UserDirectoryEntry>,
        existingThreads: List<AssistantThread>,
        messageKind: String,
        title: String,
        body: String
    ): Result<Int> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanType = targetType.trim().uppercase()
        val cleanKind = if (messageKind.trim().uppercase() == AssistantAdminMessageKind.ANNONCE_IMPORTANTE) {
            AssistantAdminMessageKind.ANNONCE_IMPORTANTE
        } else {
            AssistantAdminMessageKind.MESSAGE
        }
        val cleanTitle = title.trim().take(160)
        val cleanBody = body.trim().take(2000)
        if (cleanBody.length < 2) {
            return Result.failure(IllegalArgumentException("Veuillez saisir un message d'au moins 2 caractères."))
        }

        val directoryById = userDirectoryEntries.associateBy { it.userId.ifBlank { it.id } }
        val threadById = existingThreads.associateBy { it.userId.ifBlank { it.id } }

        val targetUids: List<String> = when (cleanType) {
            AssistantAdminTargetType.SINGLE -> selectedUserIds.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(1)
            AssistantAdminTargetType.MULTI -> selectedUserIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            AssistantAdminTargetType.ALL -> (directoryById.keys + threadById.keys).map { it.trim() }.filter { it.isNotBlank() }.distinct()
            else -> return Result.failure(IllegalArgumentException("Type de destinataire invalide."))
        }
        if (targetUids.isEmpty()) {
            return Result.failure(IllegalArgumentException("Aucun utilisateur destinataire trouvé."))
        }

        return try {
            val existingSnapshots = db.collection(COLLECTION_ASSISTANT_THREADS).get().await()
                .documents
                .associateBy { it.id }

            for (chunk in targetUids.chunked(200)) {
                val batch = db.batch()
                for (uid in chunk) {
                    val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(uid)
                    val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document()
                    val existingSnap = existingSnapshots[uid]
                    val existingThread = threadById[uid]
                    val dirUser = directoryById[uid]
                    val prevUnread = ((existingSnap?.getLong("unreadCountForUser") ?: existingThread?.unreadCountForUser ?: 0L)).coerceAtLeast(0L)
                    val existingCreatedAt = existingSnap?.getTimestamp("createdAt") ?: existingThread?.createdAt
                    val resolvedName = (existingSnap?.getString("userName")?.takeIf { it.isNotBlank() }
                        ?: existingThread?.userName?.takeIf { it.isNotBlank() }
                        ?: dirUser?.nom?.takeIf { it.isNotBlank() }
                        ?: "Utilisateur").take(100)
                    val resolvedVille = (existingSnap?.getString("userVille")
                        ?: existingThread?.userVille
                        ?: dirUser?.ville.orEmpty()).take(100)
                    val resolvedWhatsapp = (existingSnap?.getString("userWhatsapp")
                        ?: existingThread?.userWhatsapp
                        ?: dirUser?.whatsapp.orEmpty()).take(30)
                    val resolvedEmail = (existingSnap?.getString("userEmail")
                        ?: existingThread?.userEmail
                        ?: dirUser?.email.orEmpty()).take(160)

                    batch.set(
                        threadRef,
                        mapOf(
                            "userId" to uid,
                            "userName" to resolvedName,
                            "userVille" to resolvedVille,
                            "userWhatsapp" to resolvedWhatsapp,
                            "userEmail" to resolvedEmail,
                            "lastMessageText" to cleanBody,
                            "lastMessageKind" to cleanKind,
                            "lastMessageTitle" to cleanTitle,
                            "lastSenderUid" to adminUid,
                            "lastSenderRole" to AssistantSenderRole.ADMIN,
                            "lastSenderName" to "Administration RELATION MG",
                            "unreadCountForUser" to (prevUnread + 1L).coerceAtMost(100_000L),
                            "unreadCountForAdmin" to 0L,
                            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.set(
                        msgRef,
                        mapOf(
                            "messageId" to msgRef.id,
                            "threadUserId" to uid,
                            "senderUid" to adminUid,
                            "senderRole" to AssistantSenderRole.ADMIN,
                            "senderName" to "Administration RELATION MG",
                            "messageKind" to cleanKind,
                            "title" to cleanTitle,
                            "body" to cleanBody,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            // Optional audit entry for admin broadcast history when <= 100 recipients or ALL
            val labels = if (cleanType == AssistantAdminTargetType.ALL) {
                listOf("Tous les utilisateurs (${targetUids.size})")
            } else {
                targetUids.take(100).map { uid ->
                    directoryById[uid]?.nom?.ifBlank { uid }
                        ?: threadById[uid]?.userName?.ifBlank { uid }
                        ?: uid
                }
            }
            val auditUids = if (cleanType == AssistantAdminTargetType.ALL) emptyList() else targetUids.take(100)
            if (cleanType == AssistantAdminTargetType.ALL || auditUids.isNotEmpty()) {
                runCatching {
                    sendAdminAssistantMessage(
                        targetType = if (cleanType == AssistantAdminTargetType.MULTI && auditUids.size == 1) {
                            AssistantAdminTargetType.SINGLE
                        } else {
                            cleanType
                        },
                        recipientUids = auditUids,
                        recipientLabels = labels,
                        messageKind = cleanKind,
                        title = cleanTitle,
                        body = cleanBody
                    )
                }
            }

            Result.success(targetUids.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_ASSISTANT_THREADS)
            Result.failure(e)
        }
    }

    suspend fun deleteAssistantMessage(
        threadUserId: String,
        messageId: String,
        isAdminOverride: Boolean = false
    ): Result<Unit> {
        val cleanThreadUid = threadUserId.trim()
        val cleanMessageId = messageId.trim()
        if (cleanThreadUid.isEmpty() || cleanMessageId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant de message invalide."))
        }
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (!isAdminOverride && uid != cleanThreadUid) {
            return Result.failure(SecurityException("Action non autorisée sur cette discussion."))
        }

        val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(cleanThreadUid)
        val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document(cleanMessageId)
        return try {
            msgRef.delete().await()
            val remainingSnap = threadRef.collection(SUBCOLLECTION_MESSAGES).get().await()
            val remainingMessages = remainingSnap.toObjects(
                AssistantMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedWith(
                compareBy<AssistantMessage> { it.createdAt.toEpochNanos() }
                    .thenBy { it.id.ifBlank { it.messageId } }
            )
            if (remainingMessages.isEmpty()) {
                threadRef.delete().await()
            } else {
                val threadSnap = threadRef.get().await()
                if (threadSnap.exists()) {
                    val latest = remainingMessages.last()
                    val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                    val existingAdminUnread = (threadSnap.getLong("unreadCountForAdmin") ?: 0L).coerceAtLeast(0L)
                    val newUserUnread = if (latest.senderRole == AssistantSenderRole.ADMIN) existingUserUnread else 0L
                    val newAdminUnread = if (latest.senderRole == AssistantSenderRole.USER) existingAdminUnread else 0L
                    val safeUserName = threadSnap.getString("userName")?.trim()
                        ?.takeIf { it.isNotBlank() }?.take(100) ?: "Utilisateur"
                    val safeLastKind = if (latest.messageKind == AssistantAdminMessageKind.ANNONCE_IMPORTANTE) {
                        AssistantAdminMessageKind.ANNONCE_IMPORTANTE
                    } else {
                        AssistantAdminMessageKind.MESSAGE
                    }
                    val safeLastRole = if (latest.senderRole == AssistantSenderRole.ADMIN) {
                        AssistantSenderRole.ADMIN
                    } else {
                        AssistantSenderRole.USER
                    }
                    val safeLastSenderUid = latest.senderUid.trim().ifBlank { uid }.take(128)
                    val safeLastSenderName = latest.senderName.trim().ifBlank {
                        if (safeLastRole == AssistantSenderRole.ADMIN) "Administration RELATION MG" else safeUserName
                    }.take(100)
                    val safeLastText = latest.body.trim().ifBlank { "Message" }.take(2000)
                    val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                        ?: latest.createdAt
                        ?: FieldValue.serverTimestamp()
                    val resolvedUpdatedAt: Any = latest.createdAt ?: FieldValue.serverTimestamp()

                    threadRef.set(
                        mapOf(
                            "userId" to cleanThreadUid,
                            "userName" to safeUserName,
                            "userVille" to threadSnap.getString("userVille").orEmpty().take(100),
                            "userWhatsapp" to threadSnap.getString("userWhatsapp").orEmpty().take(30),
                            "userEmail" to threadSnap.getString("userEmail").orEmpty().take(160),
                            "lastMessageText" to safeLastText,
                            "lastMessageKind" to safeLastKind,
                            "lastMessageTitle" to latest.title.trim().take(160),
                            "lastSenderUid" to safeLastSenderUid,
                            "lastSenderRole" to safeLastRole,
                            "lastSenderName" to safeLastSenderName,
                            "unreadCountForUser" to newUserUnread.coerceAtMost(existingUserUnread),
                            "unreadCountForAdmin" to newAdminUnread.coerceAtMost(existingAdminUnread),
                            "createdAt" to existingCreatedAt,
                            "updatedAt" to resolvedUpdatedAt
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAssistantThread(
        threadUserId: String,
        isAdminOverride: Boolean = false
    ): Result<Unit> {
        val cleanThreadUid = threadUserId.trim()
        if (cleanThreadUid.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant de discussion invalide."))
        }
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (!isAdminOverride && uid != cleanThreadUid) {
            return Result.failure(SecurityException("Action non autorisée sur cette discussion."))
        }

        val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(cleanThreadUid)
        return try {
            val msgsSnap = threadRef.collection(SUBCOLLECTION_MESSAGES).get().await()
            for (chunk in msgsSnap.documents.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            threadRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, threadRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminAssistantBroadcastMessage(messageId: String): Result<Unit> {
        val cleanId = messageId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant d'annonce invalide."))
        }
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docRef = db.collection(COLLECTION_ASSISTANT_ADMIN_MESSAGES).document(cleanId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observePublicProviders(): Flow<List<ServiceProvider>> = flow {
        requireUserId()
        val path = "providers"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", ModerationVisibility.PUBLIC)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceProvider::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyProviders(ownerUid: String): Flow<List<ServiceProvider>> = flow {
        val uid = requireUserId()
        require(uid == ownerUid) { "Mismatch between active user and requested providers." }
        val path = "providers"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceProvider::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == ownerUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeMySelfWorkerRegistration(ownerUid: String): Flow<WorkerSelfRegistration?> = flow {
        val uid = requireUserId()
        require(uid == ownerUid) { "Mismatch between active user and requested self registration." }
        val docRef = db.collection(COLLECTION_WORKER_SELF_REGISTRATIONS).document(ownerUid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            WorkerSelfRegistration::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == ownerUid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    emit(null)
                }
        )
    }

    fun observeAllProvidersAdmin(): Flow<List<ServiceProvider>> = flow {
        requireUserId()
        val path = "providers"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceProvider::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun publishProvider(
        nom: String,
        ville: String,
        domaine: String,
        metier: String,
        experience: String,
        dispo: String,
        zone: String,
        presentation: String,
        opportunite: String,
        photoDataList: List<String>,
        associatedPartnerId: String = "",
        associatedPartnerName: String = "",
        associatedPartnerLogo: String = "",
        locationLink: String = "",
        socialLink: String = "",
        existingProviderId: String? = null,
        targetType: String = "",
        contactPhone: String = "",
        ownerPhone: String = "",
        whatsappNumber: String = "",
        whatsappSource: String = "",
        showWhatsapp: Boolean = false
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val isResubmit = !existingProviderId.isNullOrBlank()
        val docRef = if (isResubmit) {
            db.collection("providers").document(existingProviderId!!)
        } else {
            db.collection("providers").document()
        }
        val cleanPartnerId = associatedPartnerId.trim().take(128)
        val cleanPartnerName = if (cleanPartnerId.isNotEmpty()) associatedPartnerName.trim().take(140) else ""
        val cleanPartnerLogo = if (cleanPartnerId.isNotEmpty()) associatedPartnerLogo.take(350_000) else ""
        val cleanLocationLink = sanitizeExternalUrlForStorage(locationLink)
        val cleanSocialLink = sanitizeExternalUrlForStorage(socialLink)
        val cleanTargetType = targetType.trim()
        val cleanContactPhone = contactPhone.trim().take(30)
        val cleanWhatsappNumber = if (showWhatsapp) {
            whatsappNumber.trim().take(30)
                .ifBlank { ownerPhone.trim().take(30) }
                .ifBlank { cleanContactPhone }
        } else {
            ""
        }
        val cleanWhatsappSource = if (showWhatsapp) {
            whatsappSource.trim().take(30).let { src ->
                if (src == "MY_NUMBER" || src == "RELATIVE_NUMBER") src else ""
            }
        } else {
            ""
        }
        val cleanOwnerPhone = ownerPhone.trim().take(30)
            .ifBlank { cleanWhatsappNumber }
            .ifBlank { cleanContactPhone }
        val resolvedFee = if (showWhatsapp) PROVIDER_WHATSAPP_TOTAL_FEE else PROVIDER_FEE_CFA
        val isSelfTarget = cleanTargetType == WorkerProviderTargetType.SELF
        val selfRegRef = db.collection(COLLECTION_WORKER_SELF_REGISTRATIONS).document(uid)

        return try {
            if (isSelfTarget) {
                db.runTransaction { tx ->
                    val selfRegSnap = tx.get(selfRegRef)
                    val existingSnap = if (isResubmit) tx.get(docRef) else null
                    val now = FieldValue.serverTimestamp()

                    if (!isResubmit) {
                        if (selfRegSnap.exists()) {
                            throw IllegalStateException("Vous avez déjà soumis vos informations personnelles en ligne.")
                        }
                        val payload = buildMap<String, Any> {
                            put("ownerUid", uid)
                            put("visibility", ModerationVisibility.PENDING_VALIDATION)
                            put("moderationStatus", ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue)
                            put("rejectionReason", "")
                            put("rejectionMessage", "")
                            put("validatedBy", "")
                            put("targetType", cleanTargetType)
                            put("contactPhone", cleanContactPhone)
                            put("ownerPhone", cleanOwnerPhone)
                            put("whatsappNumber", cleanWhatsappNumber)
                            put("whatsappSource", cleanWhatsappSource)
                            put("showWhatsapp", showWhatsapp)
                            put("totalFee", resolvedFee)
                            put("nom", nom.trim())
                            put("ville", ville.trim())
                            put("domaine", domaine.trim())
                            put("metier", metier.trim())
                            put("experience", experience.trim())
                            put("dispo", dispo.trim())
                            put("zone", zone.trim())
                            put("presentation", presentation.trim())
                            put("opportunite", opportunite.trim())
                            put("photoDataList", photoDataList)
                            put("associatedPartnerId", cleanPartnerId)
                            put("associatedPartnerName", cleanPartnerName)
                            put("associatedPartnerLogo", cleanPartnerLogo)
                            put("locationLink", cleanLocationLink)
                            put("socialLink", cleanSocialLink)
                            put("isOnline", true)
                            put("createdAt", now)
                            put("updatedAt", now)
                        }
                        tx.set(docRef, payload)
                        tx.set(
                            selfRegRef,
                            mapOf(
                                "ownerUid" to uid,
                                "providerId" to docRef.id,
                                "status" to ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
                                "isOnlineConfirmed" to false,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                    } else {
                        if (existingSnap == null || !existingSnap.exists()) {
                            throw IllegalStateException("Profil prestataire introuvable.")
                        }
                        if (selfRegSnap.exists() &&
                            selfRegSnap.getBoolean("isOnlineConfirmed") == true &&
                            !existingSnap.isDocumentExpired()
                        ) {
                            throw IllegalStateException("Vous êtes déjà en ligne.")
                        }
                        val lockedNom = existingSnap.getString("nom").orEmpty().ifBlank { nom.trim() }
                        val lockedVille = existingSnap.getString("ville").orEmpty().ifBlank { ville.trim() }
                        val lockedPhone = existingSnap.getString("contactPhone").orEmpty().ifBlank { cleanContactPhone }
                        val updates = mapOf(
                            "visibility" to ModerationVisibility.PENDING_VALIDATION,
                            "moderationStatus" to ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
                            "rejectionReason" to "",
                            "rejectionMessage" to "",
                            "validatedBy" to "",
                            "nom" to lockedNom,
                            "ville" to lockedVille,
                            "contactPhone" to lockedPhone,
                            "ownerPhone" to cleanOwnerPhone.ifBlank { lockedPhone },
                            "whatsappNumber" to if (showWhatsapp) cleanWhatsappNumber.ifBlank { lockedPhone } else "",
                            "whatsappSource" to cleanWhatsappSource,
                            "showWhatsapp" to showWhatsapp,
                            "totalFee" to resolvedFee,
                            "domaine" to domaine.trim(),
                            "metier" to metier.trim(),
                            "experience" to experience.trim(),
                            "dispo" to dispo.trim(),
                            "zone" to zone.trim(),
                            "presentation" to presentation.trim(),
                            "opportunite" to opportunite.trim(),
                            "photoDataList" to photoDataList,
                            "associatedPartnerId" to cleanPartnerId,
                            "associatedPartnerName" to cleanPartnerName,
                            "associatedPartnerLogo" to cleanPartnerLogo,
                            "locationLink" to cleanLocationLink,
                            "socialLink" to cleanSocialLink,
                            "isOnline" to true,
                            "updatedAt" to now
                        )
                        tx.update(docRef, updates)
                        if (selfRegSnap.exists()) {
                            tx.update(
                                selfRegRef,
                                mapOf(
                                    "status" to ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
                                    "isOnlineConfirmed" to false,
                                    "updatedAt" to now
                                )
                            )
                        }
                    }
                }.await()
            } else if (isResubmit) {
                val updates = buildMap<String, Any> {
                    put("visibility", ModerationVisibility.PENDING_VALIDATION)
                    put("moderationStatus", ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue)
                    put("rejectionReason", "")
                    put("rejectionMessage", "")
                    put("validatedBy", "")
                    put("nom", nom.trim())
                    put("ville", ville.trim())
                    if (cleanContactPhone.isNotEmpty() || cleanTargetType == WorkerProviderTargetType.RELATIVE) {
                        put("contactPhone", cleanContactPhone)
                    }
                    put("ownerPhone", cleanOwnerPhone)
                    put("whatsappNumber", cleanWhatsappNumber)
                    put("whatsappSource", cleanWhatsappSource)
                    put("showWhatsapp", showWhatsapp)
                    put("totalFee", resolvedFee)
                    put("domaine", domaine.trim())
                    put("metier", metier.trim())
                    put("experience", experience.trim())
                    put("dispo", dispo.trim())
                    put("zone", zone.trim())
                    put("presentation", presentation.trim())
                    put("opportunite", opportunite.trim())
                    put("photoDataList", photoDataList)
                    put("associatedPartnerId", cleanPartnerId)
                    put("associatedPartnerName", cleanPartnerName)
                    put("associatedPartnerLogo", cleanPartnerLogo)
                    put("locationLink", cleanLocationLink)
                    put("socialLink", cleanSocialLink)
                    put("isOnline", true)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("ownerUid", uid)
                    put("visibility", ModerationVisibility.PENDING_VALIDATION)
                    put("moderationStatus", ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue)
                    put("rejectionReason", "")
                    put("rejectionMessage", "")
                    put("validatedBy", "")
                    if (cleanTargetType.isNotEmpty()) {
                        put("targetType", cleanTargetType)
                    }
                    if (cleanContactPhone.isNotEmpty()) {
                        put("contactPhone", cleanContactPhone)
                    }
                    put("ownerPhone", cleanOwnerPhone)
                    put("whatsappNumber", cleanWhatsappNumber)
                    put("whatsappSource", cleanWhatsappSource)
                    put("showWhatsapp", showWhatsapp)
                    put("totalFee", resolvedFee)
                    put("nom", nom.trim())
                    put("ville", ville.trim())
                    put("domaine", domaine.trim())
                    put("metier", metier.trim())
                    put("experience", experience.trim())
                    put("dispo", dispo.trim())
                    put("zone", zone.trim())
                    put("presentation", presentation.trim())
                    put("opportunite", opportunite.trim())
                    put("photoDataList", photoDataList)
                    put("associatedPartnerId", cleanPartnerId)
                    put("associatedPartnerName", cleanPartnerName)
                    put("associatedPartnerLogo", cleanPartnerLogo)
                    put("locationLink", cleanLocationLink)
                    put("socialLink", cleanSocialLink)
                    put("isOnline", true)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isResubmit) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishProviderWithWallet(
        walletPartnerId: String,
        nom: String,
        ville: String,
        domaine: String,
        metier: String,
        experience: String,
        dispo: String,
        zone: String,
        presentation: String,
        opportunite: String,
        photoDataList: List<String>,
        associatedPartnerId: String = "",
        associatedPartnerName: String = "",
        associatedPartnerLogo: String = "",
        locationLink: String = "",
        socialLink: String = "",
        existingProviderId: String? = null,
        targetType: String = "",
        contactPhone: String = "",
        ownerPhone: String = "",
        whatsappNumber: String = "",
        whatsappSource: String = "",
        showWhatsapp: Boolean = false
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val feeCfa = if (showWhatsapp) PROVIDER_WHATSAPP_TOTAL_FEE else PROVIDER_FEE_CFA
        val cleanWalletPartnerId = walletPartnerId.trim()
        if (cleanWalletPartnerId.isBlank()) {
            return Result.failure(InsufficientWalletBalanceException(0L, feeCfa))
        }
        val isResubmit = !existingProviderId.isNullOrBlank()
        val docRef = if (isResubmit) {
            db.collection("providers").document(existingProviderId!!)
        } else {
            db.collection("providers").document()
        }
        val walletRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLETS).document(cleanWalletPartnerId)
        val generatedTxId = "paydebit_" + db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document().id
        val txRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document(generatedTxId)
        val selfRegRef = db.collection(COLLECTION_WORKER_SELF_REGISTRATIONS).document(uid)

        val cleanPartnerId = associatedPartnerId.trim().take(128)
        val cleanPartnerName = if (cleanPartnerId.isNotEmpty()) associatedPartnerName.trim().take(140) else ""
        val cleanPartnerLogo = if (cleanPartnerId.isNotEmpty()) associatedPartnerLogo.take(350_000) else ""
        val cleanLocationLink = sanitizeExternalUrlForStorage(locationLink)
        val cleanSocialLink = sanitizeExternalUrlForStorage(socialLink)
        val cleanTargetType = targetType.trim()
        val cleanContactPhone = contactPhone.trim().take(30)
        val cleanWhatsappNumber = if (showWhatsapp) {
            whatsappNumber.trim().take(30)
                .ifBlank { ownerPhone.trim().take(30) }
                .ifBlank { cleanContactPhone }
        } else {
            ""
        }
        val cleanWhatsappSource = if (showWhatsapp) {
            whatsappSource.trim().take(30).let { src ->
                if (src == "MY_NUMBER" || src == "RELATIVE_NUMBER") src else ""
            }
        } else {
            ""
        }
        val cleanOwnerPhone = ownerPhone.trim().take(30)
            .ifBlank { cleanWhatsappNumber }
            .ifBlank { cleanContactPhone }
        val isSelfTarget = cleanTargetType == WorkerProviderTargetType.SELF
        val safeTitle = metier.trim().ifBlank { nom.trim() }.ifBlank { "Profil prestataire" }.take(160)

        return try {
            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val existingSnap = if (isResubmit) tx.get(docRef) else null
                val selfRegSnap = if (isSelfTarget) tx.get(selfRegRef) else null
                val walletOwner = walletSnap.getString("ownerUid")?.trim().orEmpty()
                val currentBalance = walletSnap.getLong("balanceCfa") ?: 0L
                if (!walletSnap.exists() || walletOwner != uid || currentBalance < feeCfa) {
                    throw InsufficientWalletBalanceException(
                        availableCfa = currentBalance,
                        requiredCfa = feeCfa
                    )
                }
                if (isSelfTarget) {
                    if (!isResubmit && selfRegSnap?.exists() == true) {
                        throw IllegalStateException("Vous avez déjà soumis vos informations personnelles en ligne.")
                    }
                    if (isResubmit &&
                        selfRegSnap?.exists() == true &&
                        selfRegSnap.getBoolean("isOnlineConfirmed") == true &&
                        existingSnap?.isDocumentExpired() != true
                    ) {
                        throw IllegalStateException("Vous êtes déjà en ligne.")
                    }
                }
                if (existingSnap != null) {
                    if (!existingSnap.exists()) {
                        throw IllegalStateException("Profil prestataire introuvable.")
                    }
                    val existingVis = existingSnap.getString("visibility").orEmpty()
                    val existingMod = existingSnap.getString("moderationStatus").orEmpty()
                    if ((existingVis == ModerationVisibility.PUBLIC ||
                            existingMod == ModerationStatus.ACCEPTEE.firestoreValue) &&
                        !existingSnap.isDocumentExpired()
                    ) {
                        throw IllegalStateException("Ce profil prestataire est déjà accepté et en ligne.")
                    }
                }

                val now = FieldValue.serverTimestamp()
                tx.update(
                    walletRef,
                    mapOf(
                        "balanceCfa" to (currentBalance - feeCfa),
                        "updatedAt" to now
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "partnerId" to cleanWalletPartnerId,
                        "partnerOwnerUid" to uid,
                        "transactionType" to PartnerWalletTransactionType.DEBIT,
                        "amountCfa" to feeCfa,
                        "sourceType" to PartnerWalletSourceType.PROVIDER,
                        "sourcePublicationId" to docRef.id,
                        "sourceTitle" to safeTitle,
                        "creditedByUid" to uid,
                        "createdAt" to now
                    )
                )

                if (isResubmit) {
                    val lockedNom = if (isSelfTarget) {
                        existingSnap?.getString("nom").orEmpty().ifBlank { nom.trim() }
                    } else {
                        nom.trim()
                    }
                    val lockedVille = if (isSelfTarget) {
                        existingSnap?.getString("ville").orEmpty().ifBlank { ville.trim() }
                    } else {
                        ville.trim()
                    }
                    val lockedPhone = if (isSelfTarget) {
                        existingSnap?.getString("contactPhone").orEmpty().ifBlank { cleanContactPhone }
                    } else {
                        cleanContactPhone
                    }
                    val updates = buildMap<String, Any> {
                        put("visibility", ModerationVisibility.PUBLIC)
                        put("moderationStatus", ModerationStatus.ACCEPTEE.firestoreValue)
                        put("rejectionReason", "")
                        put("rejectionMessage", "")
                        put("validatedBy", "AUTO_WALLET")
                        put("walletDebitTxId", txRef.id)
                        put("nom", lockedNom)
                        put("ville", lockedVille)
                        if (lockedPhone.isNotEmpty() || cleanTargetType == WorkerProviderTargetType.RELATIVE) {
                            put("contactPhone", lockedPhone)
                        }
                        put("ownerPhone", cleanOwnerPhone.ifBlank { lockedPhone })
                        put(
                            "whatsappNumber",
                            if (showWhatsapp) cleanWhatsappNumber.ifBlank { lockedPhone } else ""
                        )
                        put("whatsappSource", cleanWhatsappSource)
                        put("showWhatsapp", showWhatsapp)
                        put("totalFee", feeCfa)
                        put("domaine", domaine.trim())
                        put("metier", metier.trim())
                        put("experience", experience.trim())
                        put("dispo", dispo.trim())
                        put("zone", zone.trim())
                        put("presentation", presentation.trim())
                        put("opportunite", opportunite.trim())
                        put("photoDataList", photoDataList)
                        put("associatedPartnerId", cleanPartnerId)
                        put("associatedPartnerName", cleanPartnerName)
                        put("associatedPartnerLogo", cleanPartnerLogo)
                        put("locationLink", cleanLocationLink)
                        put("socialLink", cleanSocialLink)
                        put("isOnline", true)
                        put("publishedAt", now)
                        put("expiresAt", computeOneMonthExpirationTimestamp())
                        put("updatedAt", now)
                    }
                    tx.update(docRef, updates)
                    if (isSelfTarget && selfRegSnap?.exists() == true) {
                        tx.update(
                            selfRegRef,
                            mapOf(
                                "status" to ModerationStatus.ACCEPTEE.firestoreValue,
                                "isOnlineConfirmed" to true,
                                "updatedAt" to now
                            )
                        )
                    }
                } else {
                    val payload = buildMap<String, Any> {
                        put("ownerUid", uid)
                        put("visibility", ModerationVisibility.PUBLIC)
                        put("moderationStatus", ModerationStatus.ACCEPTEE.firestoreValue)
                        put("rejectionReason", "")
                        put("rejectionMessage", "")
                        put("validatedBy", "AUTO_WALLET")
                        put("walletDebitTxId", txRef.id)
                        if (cleanTargetType.isNotEmpty()) {
                            put("targetType", cleanTargetType)
                        }
                        if (cleanContactPhone.isNotEmpty()) {
                            put("contactPhone", cleanContactPhone)
                        }
                        put("ownerPhone", cleanOwnerPhone)
                        put("whatsappNumber", cleanWhatsappNumber)
                        put("whatsappSource", cleanWhatsappSource)
                        put("showWhatsapp", showWhatsapp)
                        put("totalFee", feeCfa)
                        put("nom", nom.trim())
                        put("ville", ville.trim())
                        put("domaine", domaine.trim())
                        put("metier", metier.trim())
                        put("experience", experience.trim())
                        put("dispo", dispo.trim())
                        put("zone", zone.trim())
                        put("presentation", presentation.trim())
                        put("opportunite", opportunite.trim())
                        put("photoDataList", photoDataList)
                        put("associatedPartnerId", cleanPartnerId)
                        put("associatedPartnerName", cleanPartnerName)
                        put("associatedPartnerLogo", cleanPartnerLogo)
                        put("locationLink", cleanLocationLink)
                        put("socialLink", cleanSocialLink)
                        put("isOnline", true)
                        put("publishedAt", now)
                        put("expiresAt", computeOneMonthExpirationTimestamp())
                        put("createdAt", now)
                        put("updatedAt", now)
                    }
                    tx.set(docRef, payload)
                    if (isSelfTarget) {
                        tx.set(
                            selfRegRef,
                            mapOf(
                                "ownerUid" to uid,
                                "providerId" to docRef.id,
                                "status" to ModerationStatus.ACCEPTEE.firestoreValue,
                                "isOnlineConfirmed" to true,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                    }
                }
            }.await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isResubmit) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDecideProvider(
        providerId: String,
        accept: Boolean,
        rejectionReason: String = "",
        rejectionMessage: String = ""
    ): Result<Unit> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (providerId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de publication invalide."))
        }
        val docRef = db.collection("providers").document(providerId)
        return try {
            db.runTransaction { tx ->
                val providerSnap = tx.get(docRef)
                if (!providerSnap.exists()) {
                    throw IllegalStateException("Profil prestataire introuvable.")
                }
                val ownerUid = providerSnap.getString("ownerUid").orEmpty()
                val targetType = providerSnap.getString("targetType").orEmpty()
                val isSelfTarget = targetType == WorkerProviderTargetType.SELF && ownerUid.isNotBlank()
                val selfRegRef = if (isSelfTarget) {
                    db.collection(COLLECTION_WORKER_SELF_REGISTRATIONS).document(ownerUid)
                } else {
                    null
                }
                val selfRegSnap = selfRegRef?.let { tx.get(it) }
                val now = FieldValue.serverTimestamp()

                if (accept) {
                    val existingVis = providerSnap.getString("visibility").orEmpty()
                    val existingMod = providerSnap.getString("moderationStatus").orEmpty()
                    if (existingVis == ModerationVisibility.PUBLIC &&
                        existingMod == ModerationStatus.ACCEPTEE.firestoreValue &&
                        !providerSnap.isDocumentExpired()
                    ) {
                        if (selfRegRef != null && selfRegSnap != null) {
                            if (selfRegSnap.exists()) {
                                if (selfRegSnap.getBoolean("isOnlineConfirmed") != true) {
                                    tx.update(
                                        selfRegRef,
                                        mapOf(
                                            "status" to ModerationStatus.ACCEPTEE.firestoreValue,
                                            "isOnlineConfirmed" to true,
                                            "updatedAt" to now
                                        )
                                    )
                                }
                            }
                        }
                        return@runTransaction
                    }
                    val associatedPartnerId = providerSnap.getString("associatedPartnerId").orEmpty()
                    val title = providerSnap.getString("metier")?.trim().orEmpty()
                        .ifBlank { providerSnap.getString("nom")?.trim().orEmpty() }
                    val creditPlan = prepareAssociatedPartnerWalletCredit(
                        tx = tx,
                        db = db,
                        associatedPartnerId = associatedPartnerId,
                        txDocId = "provider_$providerId",
                        sourceType = PartnerWalletSourceType.PROVIDER,
                        sourcePublicationId = providerId,
                        sourceTitle = title,
                        adminUid = adminUid
                    )
                    tx.update(
                        docRef,
                        mapOf(
                            "visibility" to ModerationVisibility.PUBLIC,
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
                    if (selfRegRef != null && selfRegSnap != null && selfRegSnap.exists()) {
                        tx.update(
                            selfRegRef,
                            mapOf(
                                "status" to ModerationStatus.ACCEPTEE.firestoreValue,
                                "isOnlineConfirmed" to true,
                                "updatedAt" to now
                            )
                        )
                    }
                } else {
                    tx.update(
                        docRef,
                        mapOf(
                            "visibility" to ModerationVisibility.REJECTED,
                            "moderationStatus" to ModerationStatus.REFUSEE.firestoreValue,
                            "rejectionReason" to rejectionReason.trim(),
                            "rejectionMessage" to rejectionMessage.trim(),
                            "validatedBy" to adminUid,
                            "updatedAt" to now
                        )
                    )
                    if (selfRegRef != null &&
                        selfRegSnap != null &&
                        selfRegSnap.exists() &&
                        selfRegSnap.getString("providerId") == providerId &&
                        selfRegSnap.getBoolean("isOnlineConfirmed") != true
                    ) {
                        tx.update(
                            selfRegRef,
                            mapOf(
                                "status" to ModerationStatus.REFUSEE.firestoreValue,
                                "isOnlineConfirmed" to false,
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
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun setProviderOnlineStatus(providerId: String, isOnline: Boolean): Result<Unit> {
        requireUserId()
        val docRef = db.collection("providers").document(providerId)
        return try {
            docRef.update(
                mapOf(
                    "isOnline" to isOnline,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProviderDescriptions(
        providerId: String,
        presentation: String,
        opportunite: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (providerId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de publication invalide."))
        }
        val cleanPresentation = presentation.trim()
        val cleanOpportunite = opportunite.trim()
        if (cleanPresentation.length < 2 || cleanPresentation.length > 1500) {
            return Result.failure(
                IllegalArgumentException("La description doit contenir entre 2 et 1500 caractères.")
            )
        }
        if (cleanOpportunite.length > 1000) {
            return Result.failure(
                IllegalArgumentException("Le texte complémentaire ne doit pas dépasser 1000 caractères.")
            )
        }
        val docRef = db.collection("providers").document(providerId)
        return try {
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
                    "presentation" to cleanPresentation,
                    "opportunite" to cleanOpportunite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteProvider(providerId: String, isAdminOverride: Boolean = false): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (providerId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de publication invalide."))
        }
        val docRef = db.collection("providers").document(providerId)
        return try {
            val snap = docRef.get().await()
            val ownerUid = snap.getString("ownerUid").orEmpty()
            if (!isAdminOverride && snap.exists() && ownerUid != uid) {
                return Result.failure(
                    SecurityException("Seul le propriétaire peut supprimer cette publication.")
                )
            }
            val targetType = snap.getString("targetType").orEmpty()
            if (snap.exists() && targetType == WorkerProviderTargetType.SELF && ownerUid.isNotBlank()) {
                val selfRegRef = db.collection(COLLECTION_WORKER_SELF_REGISTRATIONS).document(ownerUid)
                val selfRegSnap = selfRegRef.get().await()
                val canResetSelfLock = selfRegSnap.exists() &&
                    selfRegSnap.getString("providerId") == providerId &&
                    (
                        (selfRegSnap.getBoolean("isOnlineConfirmed") != true &&
                            selfRegSnap.getString("status") == ModerationStatus.REFUSEE.firestoreValue) ||
                            snap.isDocumentExpired()
                    )
                if (canResetSelfLock) {
                    val batch = db.batch()
                    batch.delete(docRef)
                    batch.delete(selfRegRef)
                    batch.commit().await()
                    return Result.success(Unit)
                }
            }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observePublicBoutiqueListings(): Flow<List<BoutiqueListing>> = flow {
        requireUserId()
        val path = "boutique_listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", ModerationVisibility.PUBLIC)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BoutiqueListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyBoutiqueListings(ownerUid: String): Flow<List<BoutiqueListing>> = flow {
        val uid = requireUserId()
        require(uid == ownerUid) { "Mismatch between active user and requested listings." }
        val path = "boutique_listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BoutiqueListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == ownerUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAllBoutiqueListingsAdmin(): Flow<List<BoutiqueListing>> = flow {
        requireUserId()
        val path = "boutique_listings"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BoutiqueListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun publishBoutiqueListing(
        category: BoutiqueCategory,
        ownerName: String,
        title: String,
        description: String,
        priceText: String,
        propertyType: String,
        transactionType: String,
        location: String,
        contactPhone: String,
        showWhatsapp: Boolean,
        photoDataList: List<String>,
        hasPassage: Boolean = false,
        passagePrice: String = "",
        hasJournee: Boolean = false,
        journeePrice: String = "",
        servicesInfo: String = "",
        associatedPartnerId: String = "",
        associatedPartnerName: String = "",
        associatedPartnerLogo: String = "",
        locationLink: String = "",
        socialLink: String = "",
        existingListingId: String? = null
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val isResubmit = !existingListingId.isNullOrBlank()
        val docRef = if (isResubmit) {
            db.collection("boutique_listings").document(existingListingId!!)
        } else {
            db.collection("boutique_listings").document()
        }
        val resolvedFee = if (showWhatsapp) BOUTIQUE_WHATSAPP_TOTAL_FEE else BOUTIQUE_BASE_FEE
        val safeOwnerName = ownerName.trim().ifBlank { "Utilisateur" }
        val cleanPartnerId = associatedPartnerId.trim().take(128)
        val cleanPartnerName = if (cleanPartnerId.isNotEmpty()) associatedPartnerName.trim().take(140) else ""
        val cleanPartnerLogo = if (cleanPartnerId.isNotEmpty()) associatedPartnerLogo.take(350_000) else ""
        val cleanLocationLink = sanitizeExternalUrlForStorage(locationLink)
        val cleanSocialLink = sanitizeExternalUrlForStorage(socialLink)
        return try {
            if (isResubmit) {
                val updates = mapOf(
                    "ownerName" to safeOwnerName,
                    "visibility" to ModerationVisibility.PENDING_VALIDATION,
                    "moderationStatus" to ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
                    "rejectionReason" to "",
                    "rejectionMessage" to "",
                    "validatedBy" to "",
                    "category" to category.firestoreValue,
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "priceText" to priceText.trim(),
                    "propertyType" to propertyType.trim(),
                    "transactionType" to transactionType.trim(),
                    "location" to location.trim(),
                    "hasPassage" to hasPassage,
                    "passagePrice" to if (hasPassage) passagePrice.trim() else "",
                    "hasJournee" to hasJournee,
                    "journeePrice" to if (hasJournee) journeePrice.trim() else "",
                    "servicesInfo" to servicesInfo.trim(),
                    "contactPhone" to contactPhone.trim(),
                    "showWhatsapp" to showWhatsapp,
                    "totalFee" to resolvedFee,
                    "photoDataList" to photoDataList.take(category.maxPhotos),
                    "associatedPartnerId" to cleanPartnerId,
                    "associatedPartnerName" to cleanPartnerName,
                    "associatedPartnerLogo" to cleanPartnerLogo,
                    "locationLink" to cleanLocationLink,
                    "socialLink" to cleanSocialLink,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "ownerUid" to uid,
                    "ownerName" to safeOwnerName,
                    "visibility" to ModerationVisibility.PENDING_VALIDATION,
                    "moderationStatus" to ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
                    "rejectionReason" to "",
                    "rejectionMessage" to "",
                    "validatedBy" to "",
                    "category" to category.firestoreValue,
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "priceText" to priceText.trim(),
                    "propertyType" to propertyType.trim(),
                    "transactionType" to transactionType.trim(),
                    "location" to location.trim(),
                    "hasPassage" to hasPassage,
                    "passagePrice" to if (hasPassage) passagePrice.trim() else "",
                    "hasJournee" to hasJournee,
                    "journeePrice" to if (hasJournee) journeePrice.trim() else "",
                    "servicesInfo" to servicesInfo.trim(),
                    "contactPhone" to contactPhone.trim(),
                    "showWhatsapp" to showWhatsapp,
                    "totalFee" to resolvedFee,
                    "photoDataList" to photoDataList.take(category.maxPhotos),
                    "associatedPartnerId" to cleanPartnerId,
                    "associatedPartnerName" to cleanPartnerName,
                    "associatedPartnerLogo" to cleanPartnerLogo,
                    "locationLink" to cleanLocationLink,
                    "socialLink" to cleanSocialLink,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isResubmit) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishBoutiqueListingWithWallet(
        walletPartnerId: String,
        category: BoutiqueCategory,
        ownerName: String,
        title: String,
        description: String,
        priceText: String,
        propertyType: String,
        transactionType: String,
        location: String,
        contactPhone: String,
        showWhatsapp: Boolean,
        photoDataList: List<String>,
        hasPassage: Boolean = false,
        passagePrice: String = "",
        hasJournee: Boolean = false,
        journeePrice: String = "",
        servicesInfo: String = "",
        associatedPartnerId: String = "",
        associatedPartnerName: String = "",
        associatedPartnerLogo: String = "",
        locationLink: String = "",
        socialLink: String = "",
        existingListingId: String? = null
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val resolvedFee = if (showWhatsapp) BOUTIQUE_WHATSAPP_TOTAL_FEE else BOUTIQUE_BASE_FEE
        val cleanWalletPartnerId = walletPartnerId.trim()
        if (cleanWalletPartnerId.isBlank()) {
            return Result.failure(InsufficientWalletBalanceException(0L, resolvedFee))
        }
        val isResubmit = !existingListingId.isNullOrBlank()
        val docRef = if (isResubmit) {
            db.collection("boutique_listings").document(existingListingId!!)
        } else {
            db.collection("boutique_listings").document()
        }
        val walletRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLETS).document(cleanWalletPartnerId)
        val generatedTxId = "paydebit_" + db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document().id
        val txRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document(generatedTxId)

        val safeOwnerName = ownerName.trim().ifBlank { "Utilisateur" }
        val cleanPartnerId = associatedPartnerId.trim().take(128)
        val cleanPartnerName = if (cleanPartnerId.isNotEmpty()) associatedPartnerName.trim().take(140) else ""
        val cleanPartnerLogo = if (cleanPartnerId.isNotEmpty()) associatedPartnerLogo.take(350_000) else ""
        val cleanLocationLink = sanitizeExternalUrlForStorage(locationLink)
        val cleanSocialLink = sanitizeExternalUrlForStorage(socialLink)
        val safeSourceTitle = title.trim().ifBlank { category.firestoreValue }.take(160)

        return try {
            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val existingSnap = if (isResubmit) tx.get(docRef) else null
                val walletOwner = walletSnap.getString("ownerUid")?.trim().orEmpty()
                val currentBalance = walletSnap.getLong("balanceCfa") ?: 0L
                if (!walletSnap.exists() || walletOwner != uid || currentBalance < resolvedFee) {
                    throw InsufficientWalletBalanceException(
                        availableCfa = currentBalance,
                        requiredCfa = resolvedFee
                    )
                }
                if (existingSnap != null) {
                    if (!existingSnap.exists()) {
                        throw IllegalStateException("Annonce Boutique introuvable.")
                    }
                    val existingVis = existingSnap.getString("visibility").orEmpty()
                    val existingMod = existingSnap.getString("moderationStatus").orEmpty()
                    if ((existingVis == ModerationVisibility.PUBLIC ||
                            existingMod == ModerationStatus.ACCEPTEE.firestoreValue) &&
                        !existingSnap.isDocumentExpired()
                    ) {
                        throw IllegalStateException("Cette annonce est déjà acceptée et en ligne.")
                    }
                }

                val now = FieldValue.serverTimestamp()
                tx.update(
                    walletRef,
                    mapOf(
                        "balanceCfa" to (currentBalance - resolvedFee),
                        "updatedAt" to now
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "partnerId" to cleanWalletPartnerId,
                        "partnerOwnerUid" to uid,
                        "transactionType" to PartnerWalletTransactionType.DEBIT,
                        "amountCfa" to resolvedFee,
                        "sourceType" to PartnerWalletSourceType.BOUTIQUE,
                        "sourcePublicationId" to docRef.id,
                        "sourceTitle" to safeSourceTitle,
                        "creditedByUid" to uid,
                        "createdAt" to now
                    )
                )

                if (isResubmit) {
                    val updates = mapOf(
                        "ownerName" to safeOwnerName,
                        "visibility" to ModerationVisibility.PUBLIC,
                        "moderationStatus" to ModerationStatus.ACCEPTEE.firestoreValue,
                        "rejectionReason" to "",
                        "rejectionMessage" to "",
                        "validatedBy" to "AUTO_WALLET",
                        "walletDebitTxId" to txRef.id,
                        "category" to category.firestoreValue,
                        "title" to title.trim(),
                        "description" to description.trim(),
                        "priceText" to priceText.trim(),
                        "propertyType" to propertyType.trim(),
                        "transactionType" to transactionType.trim(),
                        "location" to location.trim(),
                        "hasPassage" to hasPassage,
                        "passagePrice" to if (hasPassage) passagePrice.trim() else "",
                        "hasJournee" to hasJournee,
                        "journeePrice" to if (hasJournee) journeePrice.trim() else "",
                        "servicesInfo" to servicesInfo.trim(),
                        "contactPhone" to contactPhone.trim(),
                        "showWhatsapp" to showWhatsapp,
                        "totalFee" to resolvedFee,
                        "photoDataList" to photoDataList.take(category.maxPhotos),
                        "associatedPartnerId" to cleanPartnerId,
                        "associatedPartnerName" to cleanPartnerName,
                        "associatedPartnerLogo" to cleanPartnerLogo,
                        "locationLink" to cleanLocationLink,
                        "socialLink" to cleanSocialLink,
                        "publishedAt" to now,
                        "expiresAt" to computeOneMonthExpirationTimestamp(),
                        "updatedAt" to now
                    )
                    tx.update(docRef, updates)
                } else {
                    val payload = mapOf(
                        "ownerUid" to uid,
                        "ownerName" to safeOwnerName,
                        "visibility" to ModerationVisibility.PUBLIC,
                        "moderationStatus" to ModerationStatus.ACCEPTEE.firestoreValue,
                        "rejectionReason" to "",
                        "rejectionMessage" to "",
                        "validatedBy" to "AUTO_WALLET",
                        "walletDebitTxId" to txRef.id,
                        "category" to category.firestoreValue,
                        "title" to title.trim(),
                        "description" to description.trim(),
                        "priceText" to priceText.trim(),
                        "propertyType" to propertyType.trim(),
                        "transactionType" to transactionType.trim(),
                        "location" to location.trim(),
                        "hasPassage" to hasPassage,
                        "passagePrice" to if (hasPassage) passagePrice.trim() else "",
                        "hasJournee" to hasJournee,
                        "journeePrice" to if (hasJournee) journeePrice.trim() else "",
                        "servicesInfo" to servicesInfo.trim(),
                        "contactPhone" to contactPhone.trim(),
                        "showWhatsapp" to showWhatsapp,
                        "totalFee" to resolvedFee,
                        "photoDataList" to photoDataList.take(category.maxPhotos),
                        "associatedPartnerId" to cleanPartnerId,
                        "associatedPartnerName" to cleanPartnerName,
                        "associatedPartnerLogo" to cleanPartnerLogo,
                        "locationLink" to cleanLocationLink,
                        "socialLink" to cleanSocialLink,
                        "publishedAt" to now,
                        "expiresAt" to computeOneMonthExpirationTimestamp(),
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                    tx.set(docRef, payload)
                }
            }.await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isResubmit) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDecideBoutiqueListing(
        listingId: String,
        accept: Boolean,
        rejectionReason: String = "",
        rejectionMessage: String = ""
    ): Result<Unit> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (listingId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant d'annonce invalide."))
        }
        val docRef = db.collection("boutique_listings").document(listingId)
        return try {
            if (accept) {
                db.runTransaction { tx ->
                    val listingSnap = tx.get(docRef)
                    if (!listingSnap.exists()) {
                        throw IllegalStateException("Annonce Boutique introuvable.")
                    }
                    val existingVis = listingSnap.getString("visibility").orEmpty()
                    val existingMod = listingSnap.getString("moderationStatus").orEmpty()
                    if (existingVis == ModerationVisibility.PUBLIC &&
                        existingMod == ModerationStatus.ACCEPTEE.firestoreValue &&
                        !listingSnap.isDocumentExpired()
                    ) {
                        return@runTransaction
                    }
                    val associatedPartnerId = listingSnap.getString("associatedPartnerId").orEmpty()
                    val title = listingSnap.getString("title")?.trim().orEmpty()
                        .ifBlank { listingSnap.getString("category")?.trim().orEmpty() }
                    val creditPlan = prepareAssociatedPartnerWalletCredit(
                        tx = tx,
                        db = db,
                        associatedPartnerId = associatedPartnerId,
                        txDocId = "boutique_$listingId",
                        sourceType = PartnerWalletSourceType.BOUTIQUE,
                        sourcePublicationId = listingId,
                        sourceTitle = title,
                        adminUid = adminUid
                    )
                    val now = FieldValue.serverTimestamp()
                    tx.update(
                        docRef,
                        mapOf(
                            "visibility" to ModerationVisibility.PUBLIC,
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
                        "visibility" to ModerationVisibility.REJECTED,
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
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateBoutiqueListingDescriptions(
        listingId: String,
        category: String,
        description: String,
        servicesInfo: String? = null
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (listingId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant d'annonce invalide."))
        }
        val cleanDescription = description.trim()
        if (cleanDescription.length < 2 || cleanDescription.length > 1500) {
            return Result.failure(
                IllegalArgumentException("La description doit contenir entre 2 et 1500 caractères.")
            )
        }
        val cleanServicesInfo = servicesInfo?.trim()
        if (category == BoutiqueCategory.HOTEL.name && (cleanServicesInfo == null || cleanServicesInfo.length < 2)) {
            return Result.failure(
                IllegalArgumentException("Les services et équipements doivent contenir au moins 2 caractères.")
            )
        }
        if (cleanServicesInfo != null && cleanServicesInfo.length > 1000) {
            return Result.failure(
                IllegalArgumentException("Les services et équipements ne doivent pas dépasser 1000 caractères.")
            )
        }
        val docRef = db.collection("boutique_listings").document(listingId)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Annonce introuvable."))
            }
            if (snap.getString("ownerUid") != uid) {
                return Result.failure(
                    SecurityException("Seul le propriétaire peut modifier la description de cette annonce.")
                )
            }
            val updates = linkedMapOf<String, Any>(
                "description" to cleanDescription,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanServicesInfo != null) {
                updates["servicesInfo"] = cleanServicesInfo
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBoutiqueListing(listingId: String, isAdminOverride: Boolean = false): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (listingId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant d'annonce invalide."))
        }
        val docRef = db.collection("boutique_listings").document(listingId)
        return try {
            val snap = docRef.get().await()
            if (!isAdminOverride && snap.exists() && snap.getString("ownerUid") != uid) {
                return Result.failure(
                    SecurityException("Seul le propriétaire peut supprimer cette annonce.")
                )
            }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observePublicProfessionalStudies(): Flow<List<ProfessionalStudyProfile>> = flow {
        requireUserId()
        val path = COLLECTION_PROFESSIONAL_STUDIES
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", ModerationVisibility.PUBLIC)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProfessionalStudyProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyProfessionalStudies(ownerUid: String): Flow<List<ProfessionalStudyProfile>> = flow {
        val uid = requireUserId()
        require(uid == ownerUid) { "Mismatch between active user and requested studies." }
        val path = COLLECTION_PROFESSIONAL_STUDIES
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProfessionalStudyProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == ownerUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAllProfessionalStudiesAdmin(): Flow<List<ProfessionalStudyProfile>> = flow {
        requireUserId()
        val path = COLLECTION_PROFESSIONAL_STUDIES
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProfessionalStudyProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun publishProfessionalStudy(
        fullName: String,
        city: String,
        phoneWhatsapp: String,
        studyField: String,
        institution: String,
        educationLevel: String,
        specialty: String,
        skills: String,
        experiences: String,
        description: String,
        photoBase64: String,
        cvFileName: String,
        cvMimeType: String,
        cvDataBase64: String,
        existingStudyId: String? = null,
        ownerPhone: String = "",
        showWhatsapp: Boolean = false
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val isResubmit = !existingStudyId.isNullOrBlank()
        val docRef = if (isResubmit) {
            db.collection(COLLECTION_PROFESSIONAL_STUDIES).document(existingStudyId!!)
        } else {
            db.collection(COLLECTION_PROFESSIONAL_STUDIES).document()
        }

        val cleanFullName = fullName.trim().take(120)
        val cleanCity = city.trim().take(100)
        val cleanPhone = phoneWhatsapp.trim().take(30)
        val cleanOwnerPhone = ownerPhone.trim().take(30).ifBlank { cleanPhone }
        val resolvedFee = if (showWhatsapp) STUDY_WHATSAPP_TOTAL_FEE else STUDY_FEE_CFA
        val cleanStudyField = studyField.trim().take(160)
        val cleanInstitution = institution.trim().take(200)
        val cleanLevel = educationLevel.trim().take(120)
        val cleanSpecialty = specialty.trim().take(200)
        val cleanSkills = skills.trim().take(800)
        val cleanExperiences = experiences.trim().take(1500)
        val cleanDescription = description.trim().take(1500)
        val cleanPhoto = photoBase64.take(250_000)
        val cleanCvName = cvFileName.trim().take(180)
        val cleanCvMime = cvMimeType.trim()
        val cleanCvData = cvDataBase64.trim()

        return try {
            if (isResubmit) {
                val updates = mapOf(
                    "visibility" to ModerationVisibility.PENDING_VALIDATION,
                    "moderationStatus" to ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
                    "rejectionReason" to "",
                    "rejectionMessage" to "",
                    "validatedBy" to "",
                    "fullName" to cleanFullName,
                    "city" to cleanCity,
                    "phoneWhatsapp" to cleanPhone,
                    "ownerPhone" to cleanOwnerPhone,
                    "showWhatsapp" to showWhatsapp,
                    "studyField" to cleanStudyField,
                    "institution" to cleanInstitution,
                    "educationLevel" to cleanLevel,
                    "specialty" to cleanSpecialty,
                    "skills" to cleanSkills,
                    "experiences" to cleanExperiences,
                    "description" to cleanDescription,
                    "photoBase64" to cleanPhoto,
                    "cvFileName" to cleanCvName,
                    "cvMimeType" to cleanCvMime,
                    "cvDataBase64" to cleanCvData,
                    "feeCfa" to resolvedFee,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "ownerUid" to uid,
                    "visibility" to ModerationVisibility.PENDING_VALIDATION,
                    "moderationStatus" to ModerationStatus.EN_ATTENTE_VALIDATION.firestoreValue,
                    "rejectionReason" to "",
                    "rejectionMessage" to "",
                    "validatedBy" to "",
                    "fullName" to cleanFullName,
                    "city" to cleanCity,
                    "phoneWhatsapp" to cleanPhone,
                    "ownerPhone" to cleanOwnerPhone,
                    "showWhatsapp" to showWhatsapp,
                    "studyField" to cleanStudyField,
                    "institution" to cleanInstitution,
                    "educationLevel" to cleanLevel,
                    "specialty" to cleanSpecialty,
                    "skills" to cleanSkills,
                    "experiences" to cleanExperiences,
                    "description" to cleanDescription,
                    "photoBase64" to cleanPhoto,
                    "cvFileName" to cleanCvName,
                    "cvMimeType" to cleanCvMime,
                    "cvDataBase64" to cleanCvData,
                    "feeCfa" to resolvedFee,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isResubmit) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishProfessionalStudyWithWallet(
        walletPartnerId: String,
        fullName: String,
        city: String,
        phoneWhatsapp: String,
        studyField: String,
        institution: String,
        educationLevel: String,
        specialty: String,
        skills: String,
        experiences: String,
        description: String,
        photoBase64: String,
        cvFileName: String,
        cvMimeType: String,
        cvDataBase64: String,
        existingStudyId: String? = null,
        ownerPhone: String = "",
        showWhatsapp: Boolean = false
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val feeCfa = if (showWhatsapp) STUDY_WHATSAPP_TOTAL_FEE else STUDY_FEE_CFA
        val cleanWalletPartnerId = walletPartnerId.trim()
        if (cleanWalletPartnerId.isBlank()) {
            return Result.failure(InsufficientWalletBalanceException(0L, feeCfa))
        }
        val isResubmit = !existingStudyId.isNullOrBlank()
        val docRef = if (isResubmit) {
            db.collection(COLLECTION_PROFESSIONAL_STUDIES).document(existingStudyId!!)
        } else {
            db.collection(COLLECTION_PROFESSIONAL_STUDIES).document()
        }
        val walletRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLETS).document(cleanWalletPartnerId)
        val generatedTxId = "paydebit_" + db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document().id
        val txRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document(generatedTxId)

        val cleanFullName = fullName.trim().take(120)
        val cleanCity = city.trim().take(100)
        val cleanPhone = phoneWhatsapp.trim().take(30)
        val cleanOwnerPhone = ownerPhone.trim().take(30).ifBlank { cleanPhone }
        val cleanStudyField = studyField.trim().take(160)
        val cleanInstitution = institution.trim().take(200)
        val cleanLevel = educationLevel.trim().take(120)
        val cleanSpecialty = specialty.trim().take(200)
        val cleanSkills = skills.trim().take(800)
        val cleanExperiences = experiences.trim().take(1500)
        val cleanDescription = description.trim().take(1500)
        val cleanPhoto = photoBase64.take(250_000)
        val cleanCvName = cvFileName.trim().take(180)
        val cleanCvMime = cvMimeType.trim()
        val cleanCvData = cvDataBase64.trim()
        val safeTitle = cleanFullName.ifBlank { cleanStudyField }.ifBlank { "Profil professionnel" }.take(160)

        return try {
            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val existingSnap = if (isResubmit) tx.get(docRef) else null
                val walletOwner = walletSnap.getString("ownerUid")?.trim().orEmpty()
                val currentBalance = walletSnap.getLong("balanceCfa") ?: 0L
                if (!walletSnap.exists() || walletOwner != uid || currentBalance < feeCfa) {
                    throw InsufficientWalletBalanceException(
                        availableCfa = currentBalance,
                        requiredCfa = feeCfa
                    )
                }
                if (existingSnap != null) {
                    if (!existingSnap.exists()) {
                        throw IllegalStateException("Dossier professionnel introuvable.")
                    }
                    val existingVis = existingSnap.getString("visibility").orEmpty()
                    val existingMod = existingSnap.getString("moderationStatus").orEmpty()
                    if ((existingVis == ModerationVisibility.PUBLIC ||
                            existingMod == ModerationStatus.ACCEPTEE.firestoreValue) &&
                        !existingSnap.isDocumentExpired()
                    ) {
                        throw IllegalStateException("Ce profil professionnel est déjà accepté et en ligne.")
                    }
                }

                val now = FieldValue.serverTimestamp()
                tx.update(
                    walletRef,
                    mapOf(
                        "balanceCfa" to (currentBalance - feeCfa),
                        "updatedAt" to now
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "partnerId" to cleanWalletPartnerId,
                        "partnerOwnerUid" to uid,
                        "transactionType" to PartnerWalletTransactionType.DEBIT,
                        "amountCfa" to feeCfa,
                        "sourceType" to PartnerWalletSourceType.PROFESSIONAL_STUDY,
                        "sourcePublicationId" to docRef.id,
                        "sourceTitle" to safeTitle,
                        "creditedByUid" to uid,
                        "createdAt" to now
                    )
                )

                if (isResubmit) {
                    val updates = mapOf(
                        "visibility" to ModerationVisibility.PUBLIC,
                        "moderationStatus" to ModerationStatus.ACCEPTEE.firestoreValue,
                        "rejectionReason" to "",
                        "rejectionMessage" to "",
                        "validatedBy" to "AUTO_WALLET",
                        "walletDebitTxId" to txRef.id,
                        "fullName" to cleanFullName,
                        "city" to cleanCity,
                        "phoneWhatsapp" to cleanPhone,
                        "ownerPhone" to cleanOwnerPhone,
                        "showWhatsapp" to showWhatsapp,
                        "studyField" to cleanStudyField,
                        "institution" to cleanInstitution,
                        "educationLevel" to cleanLevel,
                        "specialty" to cleanSpecialty,
                        "skills" to cleanSkills,
                        "experiences" to cleanExperiences,
                        "description" to cleanDescription,
                        "photoBase64" to cleanPhoto,
                        "cvFileName" to cleanCvName,
                        "cvMimeType" to cleanCvMime,
                        "cvDataBase64" to cleanCvData,
                        "feeCfa" to feeCfa,
                        "publishedAt" to now,
                        "expiresAt" to computeOneMonthExpirationTimestamp(),
                        "updatedAt" to now
                    )
                    tx.update(docRef, updates)
                } else {
                    val payload = mapOf(
                        "ownerUid" to uid,
                        "visibility" to ModerationVisibility.PUBLIC,
                        "moderationStatus" to ModerationStatus.ACCEPTEE.firestoreValue,
                        "rejectionReason" to "",
                        "rejectionMessage" to "",
                        "validatedBy" to "AUTO_WALLET",
                        "walletDebitTxId" to txRef.id,
                        "fullName" to cleanFullName,
                        "city" to cleanCity,
                        "phoneWhatsapp" to cleanPhone,
                        "ownerPhone" to cleanOwnerPhone,
                        "showWhatsapp" to showWhatsapp,
                        "studyField" to cleanStudyField,
                        "institution" to cleanInstitution,
                        "educationLevel" to cleanLevel,
                        "specialty" to cleanSpecialty,
                        "skills" to cleanSkills,
                        "experiences" to cleanExperiences,
                        "description" to cleanDescription,
                        "photoBase64" to cleanPhoto,
                        "cvFileName" to cleanCvName,
                        "cvMimeType" to cleanCvMime,
                        "cvDataBase64" to cleanCvData,
                        "feeCfa" to feeCfa,
                        "publishedAt" to now,
                        "expiresAt" to computeOneMonthExpirationTimestamp(),
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                    tx.set(docRef, payload)
                }
            }.await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isResubmit) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDecideProfessionalStudy(
        studyId: String,
        accept: Boolean,
        rejectionReason: String = "",
        rejectionMessage: String = ""
    ): Result<Unit> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (studyId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de dossier invalide."))
        }
        val docRef = db.collection(COLLECTION_PROFESSIONAL_STUDIES).document(studyId)
        return try {
            if (accept) {
                db.runTransaction { tx ->
                    val snap = tx.get(docRef)
                    if (!snap.exists()) {
                        throw IllegalStateException("Dossier professionnel introuvable.")
                    }
                    val existingVis = snap.getString("visibility").orEmpty()
                    val existingMod = snap.getString("moderationStatus").orEmpty()
                    if (existingVis == ModerationVisibility.PUBLIC &&
                        existingMod == ModerationStatus.ACCEPTEE.firestoreValue &&
                        !snap.isDocumentExpired()
                    ) {
                        return@runTransaction
                    }
                    val now = FieldValue.serverTimestamp()
                    tx.update(
                        docRef,
                        mapOf(
                            "visibility" to ModerationVisibility.PUBLIC,
                            "moderationStatus" to ModerationStatus.ACCEPTEE.firestoreValue,
                            "rejectionReason" to "",
                            "rejectionMessage" to "",
                            "validatedBy" to adminUid,
                            "publishedAt" to now,
                            "expiresAt" to computeOneMonthExpirationTimestamp(),
                            "updatedAt" to now
                        )
                    )
                }.await()
            } else {
                docRef.update(
                    mapOf(
                        "visibility" to ModerationVisibility.REJECTED,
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
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfessionalStudyDescriptions(
        studyId: String,
        description: String,
        experiences: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (studyId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de dossier invalide."))
        }
        val cleanDescription = description.trim()
        val cleanExperiences = experiences.trim()
        if (cleanDescription.length > 1500) {
            return Result.failure(
                IllegalArgumentException("La description ne doit pas dépasser 1500 caractères.")
            )
        }
        if (cleanExperiences.length > 1500) {
            return Result.failure(
                IllegalArgumentException("Les expériences ne doivent pas dépasser 1500 caractères.")
            )
        }
        val docRef = db.collection(COLLECTION_PROFESSIONAL_STUDIES).document(studyId)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Dossier introuvable."))
            }
            if (snap.getString("ownerUid") != uid) {
                return Result.failure(
                    SecurityException("Seul le propriétaire peut modifier la description de ce dossier.")
                )
            }
            docRef.update(
                mapOf(
                    "description" to cleanDescription,
                    "experiences" to cleanExperiences,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteProfessionalStudy(studyId: String, isAdminOverride: Boolean = false): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (studyId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de dossier invalide."))
        }
        val docRef = db.collection(COLLECTION_PROFESSIONAL_STUDIES).document(studyId)
        return try {
            val snap = docRef.get().await()
            if (!isAdminOverride && snap.exists() && snap.getString("ownerUid") != uid) {
                return Result.failure(
                    SecurityException("Seul le propriétaire peut supprimer ce dossier professionnel.")
                )
            }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Mismatch between active user and requested conversations." }
        val path = "conversations"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(conversationId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Mismatch between active user and requested messages." }
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations")
                .document(conversationId)
                .collection("messages")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendMessageToProvider(
        provider: ServiceProvider,
        visitorName: String,
        text: String
    ): Result<String> {
        val visitorUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val workerUid = provider.ownerUid
        if (visitorUid == workerUid) {
            return Result.failure(IllegalArgumentException("Vous ne pouvez pas vous envoyer une demande."))
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Le message ne peut pas être vide."))
        }

        val conversationId = buildConversationId(visitorUid, workerUid)
        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        val participants = listOf(visitorUid, workerUid).sorted()

        return try {
            val existingSnap = db.collection("conversations")
                .whereArrayContains("participantUids", visitorUid)
                .get()
                .await()
            val existingConv = existingSnap.documents.firstOrNull { it.id == conversationId }
            val batch = db.batch()
            val cleanVisitorName = visitorName.trim().ifEmpty { "Utilisateur" }
            val serviceLabel = provider.metier.ifBlank { provider.domaine }

            if (existingConv == null) {
                if (!provider.isOnline) {
                    return Result.failure(
                        IllegalStateException("Ce prestataire est actuellement hors ligne.")
                    )
                }
                val convPayload = mapOf(
                    "participantUids" to participants,
                    "visitorUid" to visitorUid,
                    "workerUid" to workerUid,
                    "visitorName" to cleanVisitorName,
                    "workerName" to provider.nom.trim(),
                    "providerId" to provider.id,
                    "providerService" to serviceLabel,
                    "lastMessageText" to cleanText,
                    "lastSenderUid" to visitorUid,
                    "lastSenderName" to cleanVisitorName,
                    "unreadByUid" to workerUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(convRef, convPayload)
            } else {
                val convUpdates = mapOf(
                    "lastMessageText" to cleanText,
                    "lastSenderUid" to visitorUid,
                    "lastSenderName" to cleanVisitorName,
                    "unreadByUid" to workerUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "providerService" to serviceLabel
                )
                batch.update(convRef, convUpdates)
            }

            val msgPayload = mapOf(
                "participantUids" to participants,
                "senderUid" to visitorUid,
                "senderName" to cleanVisitorName,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(msgRef, msgPayload)
            batch.commit().await()
            Result.success(conversationId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, convRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendMessageToBoutiqueOwner(
        listing: BoutiqueListing,
        visitorName: String,
        text: String
    ): Result<String> {
        val visitorUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val ownerUid = listing.ownerUid
        if (visitorUid == ownerUid) {
            return Result.failure(IllegalArgumentException("Vous ne pouvez pas vous envoyer un message."))
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Le message ne peut pas être vide."))
        }

        val conversationId = buildConversationId(visitorUid, ownerUid)
        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        val participants = listOf(visitorUid, ownerUid).sorted()

        return try {
            val existingSnap = db.collection("conversations")
                .whereArrayContains("participantUids", visitorUid)
                .get()
                .await()
            val existingConv = existingSnap.documents.firstOrNull { it.id == conversationId }
            val batch = db.batch()
            val cleanVisitorName = visitorName.trim().ifEmpty { "Utilisateur" }
            val serviceLabel = listing.title.ifBlank { listing.category }
            val ownerDisplayName = listing.ownerName.trim().ifBlank { "Annonceur" }

            if (existingConv == null) {
                val convPayload = mapOf(
                    "participantUids" to participants,
                    "visitorUid" to visitorUid,
                    "workerUid" to ownerUid,
                    "visitorName" to cleanVisitorName,
                    "workerName" to ownerDisplayName,
                    "providerId" to listing.id,
                    "providerService" to serviceLabel,
                    "lastMessageText" to cleanText,
                    "lastSenderUid" to visitorUid,
                    "lastSenderName" to cleanVisitorName,
                    "unreadByUid" to ownerUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(convRef, convPayload)
            } else {
                val convUpdates = mapOf(
                    "lastMessageText" to cleanText,
                    "lastSenderUid" to visitorUid,
                    "lastSenderName" to cleanVisitorName,
                    "unreadByUid" to ownerUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "providerService" to serviceLabel
                )
                batch.update(convRef, convUpdates)
            }

            val msgPayload = mapOf(
                "participantUids" to participants,
                "senderUid" to visitorUid,
                "senderName" to cleanVisitorName,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(msgRef, msgPayload)
            batch.commit().await()
            Result.success(conversationId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, convRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendMessageToProfessionalStudyOwner(
        study: ProfessionalStudyProfile,
        visitorName: String,
        text: String
    ): Result<String> {
        val visitorUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val ownerUid = study.ownerUid
        if (visitorUid == ownerUid) {
            return Result.failure(IllegalArgumentException("Vous ne pouvez pas vous envoyer un message."))
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Le message ne peut pas être vide."))
        }

        val conversationId = buildConversationId(visitorUid, ownerUid)
        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        val participants = listOf(visitorUid, ownerUid).sorted()

        return try {
            val existingSnap = db.collection("conversations")
                .whereArrayContains("participantUids", visitorUid)
                .get()
                .await()
            val existingConv = existingSnap.documents.firstOrNull { it.id == conversationId }
            val batch = db.batch()
            val cleanVisitorName = visitorName.trim().ifEmpty { "Utilisateur" }
            val serviceLabel = study.specialty.ifBlank { study.studyField }.ifBlank { "Profil professionnel" }.take(200)
            val ownerDisplayName = study.fullName.trim().ifBlank { "Professionnel" }.take(100)

            if (existingConv == null) {
                val convPayload = mapOf(
                    "participantUids" to participants,
                    "visitorUid" to visitorUid,
                    "workerUid" to ownerUid,
                    "visitorName" to cleanVisitorName,
                    "workerName" to ownerDisplayName,
                    "providerId" to study.id,
                    "providerService" to serviceLabel,
                    "lastMessageText" to cleanText,
                    "lastSenderUid" to visitorUid,
                    "lastSenderName" to cleanVisitorName,
                    "unreadByUid" to ownerUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(convRef, convPayload)
            } else {
                val convUpdates = mapOf(
                    "lastMessageText" to cleanText,
                    "lastSenderUid" to visitorUid,
                    "lastSenderName" to cleanVisitorName,
                    "unreadByUid" to ownerUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "providerService" to serviceLabel
                )
                batch.update(convRef, convUpdates)
            }

            val msgPayload = mapOf(
                "participantUids" to participants,
                "senderUid" to visitorUid,
                "senderName" to cleanVisitorName,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(msgRef, msgPayload)
            batch.commit().await()
            Result.success(conversationId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, convRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendMessageToPartnerPublicationOwner(
        publication: PartnerPublication,
        visitorName: String,
        text: String
    ): Result<String> {
        val visitorUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val ownerUid = publication.ownerUid
        if (visitorUid == ownerUid) {
            return Result.failure(IllegalArgumentException("Vous ne pouvez pas vous envoyer un message."))
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Le message ne peut pas être vide."))
        }

        val conversationId = buildConversationId(visitorUid, ownerUid)
        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        val participants = listOf(visitorUid, ownerUid).sorted()

        return try {
            val existingSnap = db.collection("conversations")
                .whereArrayContains("participantUids", visitorUid)
                .get()
                .await()
            val existingConv = existingSnap.documents.firstOrNull { it.id == conversationId }
            val batch = db.batch()
            val cleanVisitorName = visitorName.trim().ifEmpty { "Utilisateur" }
            val serviceLabel = publication.title.ifBlank { publication.categoryTag }
                .ifBlank { publication.companyName }
                .ifBlank { "Publication partenaire" }
                .take(200)
            val ownerDisplayName = publication.companyName.trim().ifBlank { "Partenaire" }.take(100)

            if (existingConv == null) {
                val convPayload = mapOf(
                    "participantUids" to participants,
                    "visitorUid" to visitorUid,
                    "workerUid" to ownerUid,
                    "visitorName" to cleanVisitorName,
                    "workerName" to ownerDisplayName,
                    "providerId" to publication.id,
                    "providerService" to serviceLabel,
                    "lastMessageText" to cleanText,
                    "lastSenderUid" to visitorUid,
                    "lastSenderName" to cleanVisitorName,
                    "unreadByUid" to ownerUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(convRef, convPayload)
            } else {
                val convUpdates = mapOf(
                    "lastMessageText" to cleanText,
                    "lastSenderUid" to visitorUid,
                    "lastSenderName" to cleanVisitorName,
                    "unreadByUid" to ownerUid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "providerService" to serviceLabel
                )
                batch.update(convRef, convUpdates)
            }

            val msgPayload = mapOf(
                "participantUids" to participants,
                "senderUid" to visitorUid,
                "senderName" to cleanVisitorName,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(msgRef, msgPayload)
            batch.commit().await()
            Result.success(conversationId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, convRef.path)
            Result.failure(e)
        }
    }

    fun observeHiddenConversationFingerprints(userId: String): Flow<Map<String, String>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Mismatch between active user and hidden conversations." }
        val path = "users/$userId/hidden_conversations"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("hidden_conversations")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.associate { doc ->
                        val id = doc.getString("conversationId")?.ifBlank { doc.id } ?: doc.id
                        id to doc.getString("fingerprint").orEmpty()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyMap())
                }
        )
    }

    suspend fun hideConversation(
        userId: String,
        conversationId: String,
        fingerprint: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (uid != userId || conversationId.isBlank()) {
            return Result.failure(IllegalArgumentException("Identifiant de conversation invalide."))
        }
        val docRef = db.collection("users")
            .document(uid)
            .collection("hidden_conversations")
            .document(conversationId)
        return try {
            docRef.set(
                mapOf(
                    "conversationId" to conversationId,
                    "fingerprint" to fingerprint.take(1700),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendReplyInConversation(
        conversation: Conversation,
        senderName: String,
        text: String
    ): Result<Unit> {
        val senderUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Le message ne peut pas être vide."))
        }
        val recipientUid = conversation.participantUids.firstOrNull { it != senderUid }.orEmpty()
        val cleanSenderName = senderName.trim().ifEmpty { "Utilisateur" }

        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document()

        return try {
            val batch = db.batch()
            batch.update(
                convRef,
                mapOf(
                    "lastMessageText" to cleanText,
                    "lastSenderUid" to senderUid,
                    "lastSenderName" to cleanSenderName,
                    "unreadByUid" to recipientUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                msgRef,
                mapOf(
                    "participantUids" to conversation.participantUids,
                    "senderUid" to senderUid,
                    "senderName" to cleanSenderName,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, convRef.path)
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(conversation: Conversation): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (conversation.unreadByUid != uid) return Result.success(Unit)
        val convRef = db.collection("conversations").document(conversation.id)
        return try {
            convRef.update("unreadByUid", "").await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(
        conversationId: String,
        isAdminOverride: Boolean = false
    ): Result<Unit> {
        val cleanId = conversationId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant de conversation invalide."))
        }
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val convRef = db.collection("conversations").document(cleanId)
        return try {
            val convSnap = convRef.get().await()
            if (convSnap.exists()) {
                val participants = (convSnap.get("participantUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                if (!isAdminOverride && uid !in participants) {
                    throw SecurityException("Seuls les participants peuvent supprimer cette conversation.")
                }
                while (true) {
                    val msgsSnap = try {
                        convRef.collection("messages").limit(400).get().await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        if (isAdminOverride) {
                            convRef.collection("messages").limit(400).get().await()
                        } else {
                            convRef.collection("messages")
                                .whereArrayContains("participantUids", uid)
                                .limit(400)
                                .get()
                                .await()
                        }
                    }
                    if (msgsSnap.isEmpty) break
                    val batch = db.batch()
                    msgsSnap.documents.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                    if (msgsSnap.size() < 400) break
                }
                convRef.delete().await()
            } else {
                runCatching {
                    val orphanQuery = if (isAdminOverride) {
                        convRef.collection("messages").limit(400)
                    } else {
                        convRef.collection("messages")
                            .whereArrayContains("participantUids", uid)
                            .limit(400)
                    }
                    val orphanSnap = orphanQuery.get().await()
                    if (!orphanSnap.isEmpty) {
                        val batch = db.batch()
                        orphanSnap.documents.forEach { doc -> batch.delete(doc.reference) }
                        batch.commit().await()
                    }
                }
            }
            runCatching {
                db.collection("users")
                    .document(uid)
                    .collection("hidden_conversations")
                    .document(cleanId)
                    .delete()
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, convRef.path)
            Result.failure(e)
        }
    }

    fun observeAppUpdateConfig(): Flow<AppUpdateConfig?> = flow {
        requireUserId()
        val docRef = db.collection(COLLECTION_APP_CONFIG).document(DOC_ANDROID_UPDATE)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AppUpdateConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun fetchAppUpdateConfig(): Result<AppUpdateConfig?> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docRef = db.collection(COLLECTION_APP_CONFIG).document(DOC_ANDROID_UPDATE)
        return try {
            val snap = docRef.get().await()
            val config = if (snap.exists()) {
                snap.toObject(
                    AppUpdateConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            Result.success(config)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishAppUpdateConfig(
        versionCode: Long,
        versionName: String,
        apkDownloadUrl: String,
        releaseNotes: String = "",
        mandatory: Boolean = false
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanName = versionName.trim().take(40)
        val cleanUrl = apkDownloadUrl.trim().take(1000)
        val cleanNotes = releaseNotes.trim().take(1000)
        if (versionCode < 1L) {
            return Result.failure(IllegalArgumentException("Le code de version doit être supérieur ou égal à 1."))
        }
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Veuillez indiquer le nom de version (ex. 1.1)."))
        }
        if (!cleanUrl.startsWith("https://", ignoreCase = true) || cleanUrl.length < 12) {
            return Result.failure(IllegalArgumentException("L'URL de l'APK doit commencer par https://."))
        }
        val docRef = db.collection(COLLECTION_APP_CONFIG).document(DOC_ANDROID_UPDATE)
        return try {
            val payload = mapOf(
                "latestVersionCode" to versionCode,
                "latestVersionName" to cleanName,
                "apkDownloadUrl" to cleanUrl,
                "releaseNotes" to cleanNotes,
                "mandatory" to mandatory,
                "apkStorageMode" to AppUpdateStorageMode.DIRECT_URL,
                "apkStoragePath" to "",
                "apkReleaseId" to "",
                "apkFileName" to "",
                "apkFileSizeBytes" to 0L,
                "apkSha256" to "",
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishAppUpdateApkFile(
        stagedApk: StagedAdminApk,
        versionCode: Long,
        versionName: String,
        releaseNotes: String = "",
        mandatory: Boolean = false,
        onProgress: (percent: Int, transferredBytes: Long, totalBytes: Long, stageLabel: String) -> Unit = { _, _, _, _ -> }
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanName = versionName.trim().take(40)
        val cleanNotes = releaseNotes.trim().take(1000)
        if (versionCode < 1L) {
            return Result.failure(IllegalArgumentException("Le code de version doit être supérieur ou égal à 1."))
        }
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Veuillez indiquer le nom de version (ex. 1.1)."))
        }
        val sourceFile = File(stagedApk.localTempPath)
        if (!sourceFile.exists() || sourceFile.length() < 1024L || !AppUpdateManager.isValidApkZipFile(sourceFile)) {
            return Result.failure(IllegalArgumentException("Le fichier APK sélectionné est introuvable ou invalide."))
        }
        val structureErr = AppUpdateManager.validateSimpleInstallableApkZip(sourceFile)
        if (structureErr != null) {
            return Result.failure(IllegalArgumentException(structureErr))
        }

        val totalBytes = sourceFile.length()
        val releaseId = "apk_${versionCode}_${System.currentTimeMillis()}"
        val safeFileName = stagedApk.fileName
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.lowercase().endsWith(".apk")) it else "${it}.apk" }
            .take(180)
        val storagePath = "app_releases/$releaseId/$safeFileName"
        val configRef = db.collection(COLLECTION_APP_CONFIG).document(DOC_ANDROID_UPDATE)
        val previousStoragePath = runCatching {
            configRef.get().await().getString("apkStoragePath").orEmpty().trim()
        }.getOrDefault("")

        val storage = FirebaseStorage.getInstance().apply {
            maxUploadRetryTimeMillis = 30L * 60L * 1000L
            maxOperationRetryTimeMillis = 5L * 60L * 1000L
        }
        val storageRef = storage.reference.child(storagePath)
        val metadata = StorageMetadata.Builder()
            .setContentType("application/vnd.android.package-archive")
            .setContentDisposition("attachment; filename=\"$safeFileName\"")
            .setCustomMetadata("versionCode", versionCode.toString())
            .setCustomMetadata("versionName", cleanName)
            .setCustomMetadata("sha256", stagedApk.sha256)
            .build()

        return try {
            onProgress(1, 0L, totalBytes, "Initialisation du téléversement Cloud Storage…")
            coroutineScope {
                val uploadTask = storageRef.putFile(Uri.fromFile(sourceFile), metadata)
                val lastProgressMs = AtomicLong(System.currentTimeMillis())
                val lastTransferred = AtomicLong(0L)
                var highestPct = 1

                val watchdogJob = launch {
                    while (true) {
                        delay(5_000L)
                        val idleMs = System.currentTimeMillis() - lastProgressMs.get()
                        if (idleMs > 60_000L && uploadTask.isInProgress) {
                            uploadTask.cancel()
                            break
                        }
                    }
                }

                try {
                    suspendCancellableCoroutine { cont ->
                        uploadTask.addOnProgressListener { snap ->
                            val transferred = snap.bytesTransferred.coerceAtLeast(0L)
                            val reportedTotal = snap.totalByteCount.coerceAtLeast(totalBytes)
                            if (transferred > lastTransferred.get()) {
                                lastTransferred.set(transferred)
                                lastProgressMs.set(System.currentTimeMillis())
                            }
                            val pct = ((transferred * 94L) / reportedTotal.coerceAtLeast(1L))
                                .toInt()
                                .coerceIn(1, 94)
                            if (pct > highestPct) highestPct = pct
                            onProgress(
                                highestPct,
                                transferred,
                                reportedTotal,
                                "Téléversement sécurisé vers Cloud Storage…"
                            )
                        }
                        uploadTask.addOnSuccessListener {
                            if (cont.isActive) cont.resume(Unit)
                        }
                        uploadTask.addOnFailureListener { err ->
                            if (cont.isActive) cont.resumeWithException(err)
                        }
                        uploadTask.addOnCanceledListener {
                            if (cont.isActive) {
                                cont.resumeWithException(
                                    IOException("Le téléversement s'est interrompu faute de progression réseau. Veuillez réessayer.")
                                )
                            }
                        }
                        cont.invokeOnCancellation {
                            runCatching { uploadTask.cancel() }
                        }
                    }
                } finally {
                    watchdogJob.cancel()
                }
            }

            onProgress(95, totalBytes, totalBytes, "Génération du lien de téléchargement permanent…")
            val permanentUrl = storageRef.downloadUrl.await().toString().trim()
            if (!permanentUrl.startsWith("https://", ignoreCase = true)) {
                runCatching { storageRef.delete().await() }
                throw IOException("Lien de téléchargement permanent invalide reçu du serveur.")
            }

            onProgress(97, totalBytes, totalBytes, "Vérification du téléchargement sur le serveur…")
            val verifyRes = AppUpdateManager.verifyHostedApkReachable(
                urlString = permanentUrl,
                expectedSizeBytes = totalBytes
            )
            if (verifyRes.isFailure) {
                runCatching { storageRef.delete().await() }
                throw (verifyRes.exceptionOrNull()
                    ?: IOException("L'APK envoyé n'est pas accessible en téléchargement public."))
            }

            onProgress(99, totalBytes, totalBytes, "Enregistrement des informations de version…")
            val payload = mapOf(
                "latestVersionCode" to versionCode,
                "latestVersionName" to cleanName,
                "apkDownloadUrl" to permanentUrl,
                "releaseNotes" to cleanNotes,
                "mandatory" to mandatory,
                "apkStorageMode" to AppUpdateStorageMode.FIREBASE_STORAGE,
                "apkStoragePath" to storagePath,
                "apkReleaseId" to releaseId,
                "apkFileName" to safeFileName,
                "apkFileSizeBytes" to totalBytes,
                "apkSha256" to stagedApk.sha256,
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            configRef.set(payload).await()

            if (previousStoragePath.isNotBlank() && previousStoragePath != storagePath) {
                runCatching { storage.reference.child(previousStoragePath).delete().await() }
            }
            runCatching { sourceFile.delete() }
            onProgress(100, totalBytes, totalBytes, "APK hébergé et prêt à être téléchargé !")
            Result.success(permanentUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val friendlyException = mapStorageUploadException(e, storage.reference.bucket)
            handleFirestoreError(friendlyException, OperationType.WRITE, configRef.path)
            Result.failure(friendlyException)
        }
    }

    private fun mapStorageUploadException(error: Exception, bucketName: String): Exception {
        if (error is StorageException) {
            val httpCode = error.httpResultCode
            return when {
                error.errorCode == StorageException.ERROR_BUCKET_NOT_FOUND || httpCode == 404 ->
                    IllegalStateException(
                        "Firebase Storage / Google Cloud Storage ($bucketName) n'est pas encore activé sur ce projet. Activez Storage dans la console Firebase et déployez storage.rules."
                    )
                error.errorCode == StorageException.ERROR_NOT_AUTHORIZED ||
                    error.errorCode == StorageException.ERROR_NOT_AUTHENTICATED ||
                    httpCode == 401 ||
                    httpCode == 403 ->
                    IllegalStateException(
                        "Accès refusé lors de l'envoi vers Cloud Storage. Déployez storage.rules et reconnectez le compte administrateur."
                    )
                error.errorCode == StorageException.ERROR_RETRY_LIMIT_EXCEEDED ->
                    IOException("Le téléversement a expiré en raison d'une connexion instable. Réessayez sur un réseau stable.")
                error.errorCode == StorageException.ERROR_CANCELED ->
                    IOException("Téléversement annulé.")
                else -> error
            }
        }
        return error
    }

    suspend fun deleteAppUpdateConfig(): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docRef = db.collection(COLLECTION_APP_CONFIG).document(DOC_ANDROID_UPDATE)
        return try {
            val previousStoragePath = runCatching {
                docRef.get().await().getString("apkStoragePath").orEmpty().trim()
            }.getOrDefault("")
            docRef.delete().await()
            if (previousStoragePath.isNotBlank()) {
                runCatching {
                    FirebaseStorage.getInstance().reference.child(previousStoragePath).delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeAppMenuImages(): Flow<Map<MenuImageSlot, String>> = flow {
        requireUserId()
        val path = COLLECTION_APP_MENU_IMAGES
        val validSlotIds = MenuImageSlot.entries.map { it.slotId }
        emitAll(
            db.collection(path)
                .whereIn("slotId", validSlotIds)
                .snapshots()
                .map { snapshot ->
                    buildMap {
                        snapshot.documents.forEach { doc ->
                            val parsed = doc.toObject(
                                AppMenuImageDoc::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            val rawSlot = parsed?.slotId?.takeIf { it.isNotBlank() } ?: doc.id
                            val slot = MenuImageSlot.fromSlotId(rawSlot)
                            val imageBase64 = parsed?.imageBase64?.takeIf { it.length >= 16 }
                            if (slot != null && imageBase64 != null) {
                                put(slot, imageBase64)
                            }
                        }
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyMap())
                }
        )
    }

    suspend fun saveAppMenuImage(
        slot: MenuImageSlot,
        imageBase64: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanBase64 = imageBase64.trim()
        if (cleanBase64.length < 16) {
            return Result.failure(IllegalArgumentException("Image sélectionnée invalide ou vide."))
        }
        if (cleanBase64.length > MAX_MENU_IMAGE_BASE64_LENGTH) {
            return Result.failure(IllegalArgumentException("L'image dépasse la taille maximale autorisée."))
        }
        val docRef = db.collection(COLLECTION_APP_MENU_IMAGES).document(slot.slotId)
        return try {
            val payload = mapOf(
                "slotId" to slot.slotId,
                "imageBase64" to cleanBase64,
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun resetAppMenuImage(slot: MenuImageSlot): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val docRef = db.collection(COLLECTION_APP_MENU_IMAGES).document(slot.slotId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeMyBoostRequests(userId: String): Flow<List<BoostRequestDoc>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Mismatch between active user and boost requests." }
        emitAll(
            db.collection(COLLECTION_BOOST_REQUESTS)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BoostRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { maxOf(it.updatedAt.toEpochNanos(), it.createdAt.toEpochNanos()) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, COLLECTION_BOOST_REQUESTS)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAllBoostRequestsAdmin(): Flow<List<BoostRequestDoc>> = flow {
        requireUserId()
        emitAll(
            db.collection(COLLECTION_BOOST_REQUESTS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BoostRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<BoostRequestDoc>(
                            {
                                when (it.status) {
                                    BoostRequestStatus.EN_ATTENTE_ADMIN -> 0
                                    BoostRequestStatus.EN_COURS -> 1
                                    else -> 2
                                }
                            },
                            { -maxOf(it.updatedAt.toEpochNanos(), it.createdAt.toEpochNanos()) }
                        )
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, COLLECTION_BOOST_REQUESTS)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun fetchBoostVideo(boostId: String): Result<BoostVideoDoc?> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanId = boostId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant de boostage invalide."))
        }
        val docRef = db.collection(COLLECTION_BOOST_VIDEOS).document(cleanId)
        return try {
            val snap = docRef.get().await()
            val doc = if (snap.exists()) {
                snap.toObject(
                    BoostVideoDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            Result.success(doc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    private fun buildBoostInitialRecapBody(
        payload: PublicationBoostPayload,
        platform: BoostAdPlatform,
        duration: BoostDurationOption,
        contactPhone: String,
        websiteUrl: String,
        videoFileName: String,
        paymentLabel: String
    ): String {
        return buildString {
            append("Demande de boostage envoyée (${platform.displayLabel})\n")
            append("• Publication : ").append(payload.title.trim()).append('\n')
            if (payload.categoryLabel.isNotBlank()) {
                append("• Catégorie : ").append(payload.categoryLabel.trim()).append('\n')
            }
            append("• Durée & tarif : ").append(duration.shortLabel)
                .append(" (").append(duration.priceCfa).append(" F CFA)\n")
            append("• Paiement : ").append(paymentLabel).append('\n')
            append("• Contact : ").append(contactPhone)
            if (websiteUrl.isNotBlank()) {
                append("\n• Site web : ").append(websiteUrl)
            }
            if (videoFileName.isNotBlank()) {
                append("\n• Vidéo jointe : ").append(videoFileName)
            }
        }.take(1950)
    }

    suspend fun submitBoostRequestWithWave(
        payload: PublicationBoostPayload,
        platform: BoostAdPlatform,
        duration: BoostDurationOption,
        contactPhone: String,
        contactSource: String,
        websiteUrl: String,
        videoFileName: String,
        videoMimeType: String,
        videoSizeBytes: Long,
        videoBase64: String,
        userName: String,
        userVille: String,
        userAccountPhone: String
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanPhone = contactPhone.trim().take(30)
        if (cleanPhone.count { it.isDigit() } < 8) {
            return Result.failure(IllegalArgumentException("Veuillez saisir un numéro de contact valide."))
        }
        val cleanWebsite = websiteUrl.trim().let { raw ->
            if (raw.isEmpty()) "" else normalizeExternalUrl(raw).orEmpty()
        }.take(500)
        if (websiteUrl.trim().isNotEmpty() && cleanWebsite.isEmpty()) {
            return Result.failure(IllegalArgumentException("Lien du site web invalide."))
        }
        val hasVideo = videoFileName.isNotBlank() && videoBase64.isNotBlank()
        if (hasVideo && videoBase64.length > 950_000) {
            return Result.failure(IllegalArgumentException("La vidéo dépasse la taille maximale autorisée."))
        }

        val boostRef = db.collection(COLLECTION_BOOST_REQUESTS).document()
        val videoRef = db.collection(COLLECTION_BOOST_VIDEOS).document(boostRef.id)
        val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(uid)
        val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document()

        val safeUserName = userName.trim().ifBlank { "Utilisateur RELATION MG" }.take(100)
        val safeVille = userVille.trim().take(100)
        val safeAccountPhone = userAccountPhone.trim().take(30).ifBlank { cleanPhone }
        val safeEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty().take(160)
        val recapTitle = "Demande de boostage · ${platform.displayLabel}".take(160)
        val recapBody = buildBoostInitialRecapBody(
            payload = payload,
            platform = platform,
            duration = duration,
            contactPhone = cleanPhone,
            websiteUrl = cleanWebsite,
            videoFileName = if (hasVideo) videoFileName.trim() else "",
            paymentLabel = "Wave (${duration.priceCfa} F CFA)"
        )
        val detailsLines = payload.details
            .mapNotNull { (k, v) ->
                val cv = v.trim()
                if (cv.isEmpty()) null
                else if (k.isNotBlank()) "${k.trim()} : $cv".take(300)
                else cv.take(300)
            }
            .take(8)

        return try {
            db.runTransaction { tx ->
                val threadSnap = tx.get(threadRef)
                val existingAdminUnread = (threadSnap.getLong("unreadCountForAdmin") ?: 0L).coerceAtLeast(0L)
                val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                val now = FieldValue.serverTimestamp()

                tx.set(
                    boostRef,
                    mapOf(
                        "boostId" to boostRef.id,
                        "userId" to uid,
                        "userName" to safeUserName,
                        "userAccountPhone" to safeAccountPhone,
                        "publicationId" to payload.publicationId.trim().take(128),
                        "publicationType" to payload.publicationType.trim().take(60),
                        "publicationTitle" to payload.title.trim().take(200),
                        "publicationCategory" to payload.categoryLabel.trim().take(120),
                        "publicationDescription" to payload.description.trim().take(1500),
                        "publicationPriceText" to payload.priceText.trim().take(160),
                        "publicationLocation" to payload.location.trim().take(160),
                        "publicationDetails" to detailsLines,
                        "mainImageBase64" to payload.firstImageBase64.take(250_000),
                        "platform" to platform.name,
                        "durationKey" to duration.firestoreValue,
                        "durationLabel" to duration.shortLabel,
                        "priceCfa" to duration.priceCfa.toLong(),
                        "contactPhone" to cleanPhone,
                        "contactSource" to contactSource.trim().take(30),
                        "websiteUrl" to cleanWebsite,
                        "hasVideo" to hasVideo,
                        "videoFileName" to if (hasVideo) videoFileName.trim().take(180) else "",
                        "videoMimeType" to if (hasVideo) videoMimeType.trim().take(80) else "",
                        "videoSizeBytes" to if (hasVideo) videoSizeBytes else 0L,
                        "paymentMethod" to "WAVE",
                        "paymentStatus" to BoostPaymentStatus.EN_ATTENTE_WAVE,
                        "waveReference" to "",
                        "status" to BoostRequestStatus.EN_ATTENTE_ADMIN,
                        "boostedPublicationUrl" to "",
                        "adminNote" to "",
                        "rejectionReason" to "",
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )

                if (hasVideo) {
                    tx.set(
                        videoRef,
                        mapOf(
                            "boostId" to boostRef.id,
                            "ownerUid" to uid,
                            "fileName" to videoFileName.trim().take(180),
                            "mimeType" to videoMimeType.trim().ifBlank { "video/mp4" }.take(80),
                            "sizeBytes" to videoSizeBytes,
                            "videoBase64" to videoBase64,
                            "createdAt" to now
                        )
                    )
                }

                tx.set(
                    threadRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to safeUserName,
                        "userVille" to safeVille,
                        "userWhatsapp" to safeAccountPhone,
                        "userEmail" to safeEmail,
                        "lastMessageText" to recapBody,
                        "lastMessageKind" to AssistantAdminMessageKind.MESSAGE,
                        "lastMessageTitle" to recapTitle,
                        "lastSenderUid" to uid,
                        "lastSenderRole" to AssistantSenderRole.USER,
                        "lastSenderName" to safeUserName,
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
                        "senderName" to safeUserName,
                        "messageKind" to AssistantAdminMessageKind.MESSAGE,
                        "title" to recapTitle,
                        "body" to recapBody,
                        "boostRequestId" to boostRef.id,
                        "boostStatus" to BoostRequestStatus.EN_ATTENTE_ADMIN,
                        "boostPlatform" to platform.name,
                        "boostedPublicationUrl" to "",
                        "createdAt" to now
                    )
                )
                boostRef.id
            }.await()
            Result.success(boostRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, boostRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitBoostRequestWithWallet(
        walletPartnerId: String,
        payload: PublicationBoostPayload,
        platform: BoostAdPlatform,
        duration: BoostDurationOption,
        contactPhone: String,
        contactSource: String,
        websiteUrl: String,
        videoFileName: String,
        videoMimeType: String,
        videoSizeBytes: Long,
        videoBase64: String,
        userName: String,
        userVille: String,
        userAccountPhone: String
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val feeCfa = duration.priceCfa.toLong()
        val cleanWalletPartnerId = walletPartnerId.trim()
        if (cleanWalletPartnerId.isBlank()) {
            return Result.failure(InsufficientWalletBalanceException(0L, feeCfa))
        }
        val cleanPhone = contactPhone.trim().take(30)
        if (cleanPhone.count { it.isDigit() } < 8) {
            return Result.failure(IllegalArgumentException("Veuillez saisir un numéro de contact valide."))
        }
        val cleanWebsite = websiteUrl.trim().let { raw ->
            if (raw.isEmpty()) "" else normalizeExternalUrl(raw).orEmpty()
        }.take(500)
        if (websiteUrl.trim().isNotEmpty() && cleanWebsite.isEmpty()) {
            return Result.failure(IllegalArgumentException("Lien du site web invalide."))
        }
        val hasVideo = videoFileName.isNotBlank() && videoBase64.isNotBlank()
        if (hasVideo && videoBase64.length > 950_000) {
            return Result.failure(IllegalArgumentException("La vidéo dépasse la taille maximale autorisée."))
        }

        val boostRef = db.collection(COLLECTION_BOOST_REQUESTS).document()
        val videoRef = db.collection(COLLECTION_BOOST_VIDEOS).document(boostRef.id)
        val walletRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLETS).document(cleanWalletPartnerId)
        val generatedTxId = "paydebit_" + db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document().id
        val txRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document(generatedTxId)
        val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(uid)
        val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document()

        val safeUserName = userName.trim().ifBlank { "Utilisateur RELATION MG" }.take(100)
        val safeVille = userVille.trim().take(100)
        val safeAccountPhone = userAccountPhone.trim().take(30).ifBlank { cleanPhone }
        val safeEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty().take(160)
        val recapTitle = "Demande de boostage · ${platform.displayLabel}".take(160)
        val recapBody = buildBoostInitialRecapBody(
            payload = payload,
            platform = platform,
            duration = duration,
            contactPhone = cleanPhone,
            websiteUrl = cleanWebsite,
            videoFileName = if (hasVideo) videoFileName.trim() else "",
            paymentLabel = "Portefeuille partenaire (${duration.priceCfa} F CFA)"
        )
        val detailsLines = payload.details
            .mapNotNull { (k, v) ->
                val cv = v.trim()
                if (cv.isEmpty()) null
                else if (k.isNotBlank()) "${k.trim()} : $cv".take(300)
                else cv.take(300)
            }
            .take(8)
        val safeSourceTitle = payload.title.trim().ifBlank { "Boost ${platform.displayLabel}" }.take(160)

        return try {
            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val threadSnap = tx.get(threadRef)
                val walletOwner = walletSnap.getString("ownerUid")?.trim().orEmpty()
                val currentBalance = walletSnap.getLong("balanceCfa") ?: 0L
                if (!walletSnap.exists() || walletOwner != uid || currentBalance < feeCfa) {
                    throw InsufficientWalletBalanceException(
                        availableCfa = currentBalance,
                        requiredCfa = feeCfa
                    )
                }

                val existingAdminUnread = (threadSnap.getLong("unreadCountForAdmin") ?: 0L).coerceAtLeast(0L)
                val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                val now = FieldValue.serverTimestamp()

                tx.update(
                    walletRef,
                    mapOf(
                        "balanceCfa" to (currentBalance - feeCfa),
                        "updatedAt" to now
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "partnerId" to cleanWalletPartnerId,
                        "partnerOwnerUid" to uid,
                        "transactionType" to PartnerWalletTransactionType.DEBIT,
                        "amountCfa" to feeCfa,
                        "sourceType" to PartnerWalletSourceType.PUBLICATION_BOOST,
                        "sourcePublicationId" to boostRef.id,
                        "sourceTitle" to safeSourceTitle,
                        "creditedByUid" to uid,
                        "createdAt" to now
                    )
                )
                tx.set(
                    boostRef,
                    mapOf(
                        "boostId" to boostRef.id,
                        "userId" to uid,
                        "userName" to safeUserName,
                        "userAccountPhone" to safeAccountPhone,
                        "publicationId" to payload.publicationId.trim().take(128),
                        "publicationType" to payload.publicationType.trim().take(60),
                        "publicationTitle" to payload.title.trim().take(200),
                        "publicationCategory" to payload.categoryLabel.trim().take(120),
                        "publicationDescription" to payload.description.trim().take(1500),
                        "publicationPriceText" to payload.priceText.trim().take(160),
                        "publicationLocation" to payload.location.trim().take(160),
                        "publicationDetails" to detailsLines,
                        "mainImageBase64" to payload.firstImageBase64.take(250_000),
                        "platform" to platform.name,
                        "durationKey" to duration.firestoreValue,
                        "durationLabel" to duration.shortLabel,
                        "priceCfa" to feeCfa,
                        "contactPhone" to cleanPhone,
                        "contactSource" to contactSource.trim().take(30),
                        "websiteUrl" to cleanWebsite,
                        "hasVideo" to hasVideo,
                        "videoFileName" to if (hasVideo) videoFileName.trim().take(180) else "",
                        "videoMimeType" to if (hasVideo) videoMimeType.trim().take(80) else "",
                        "videoSizeBytes" to if (hasVideo) videoSizeBytes else 0L,
                        "paymentMethod" to "WALLET",
                        "paymentStatus" to BoostPaymentStatus.CONFIRME,
                        "waveReference" to txRef.id,
                        "status" to BoostRequestStatus.EN_ATTENTE_ADMIN,
                        "boostedPublicationUrl" to "",
                        "adminNote" to "",
                        "rejectionReason" to "",
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
                if (hasVideo) {
                    tx.set(
                        videoRef,
                        mapOf(
                            "boostId" to boostRef.id,
                            "ownerUid" to uid,
                            "fileName" to videoFileName.trim().take(180),
                            "mimeType" to videoMimeType.trim().ifBlank { "video/mp4" }.take(80),
                            "sizeBytes" to videoSizeBytes,
                            "videoBase64" to videoBase64,
                            "createdAt" to now
                        )
                    )
                }
                tx.set(
                    threadRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to safeUserName,
                        "userVille" to safeVille,
                        "userWhatsapp" to safeAccountPhone,
                        "userEmail" to safeEmail,
                        "lastMessageText" to recapBody,
                        "lastMessageKind" to AssistantAdminMessageKind.MESSAGE,
                        "lastMessageTitle" to recapTitle,
                        "lastSenderUid" to uid,
                        "lastSenderRole" to AssistantSenderRole.USER,
                        "lastSenderName" to safeUserName,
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
                        "senderName" to safeUserName,
                        "messageKind" to AssistantAdminMessageKind.MESSAGE,
                        "title" to recapTitle,
                        "body" to recapBody,
                        "boostRequestId" to boostRef.id,
                        "boostStatus" to BoostRequestStatus.EN_ATTENTE_ADMIN,
                        "boostPlatform" to platform.name,
                        "boostedPublicationUrl" to "",
                        "createdAt" to now
                    )
                )
                boostRef.id
            }.await()
            Result.success(boostRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, boostRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminMarkBoostInProgress(boostId: String): Result<Unit> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanId = boostId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant de boostage invalide."))
        }
        val boostRef = db.collection(COLLECTION_BOOST_REQUESTS).document(cleanId)
        return try {
            db.runTransaction { tx ->
                val boostSnap = tx.get(boostRef)
                if (!boostSnap.exists()) {
                    throw IllegalStateException("Demande de boostage introuvable.")
                }
                val targetUserId = boostSnap.getString("userId")?.trim().orEmpty()
                if (targetUserId.isEmpty()) {
                    throw IllegalStateException("Utilisateur cible introuvable.")
                }
                val pubTitle = boostSnap.getString("publicationTitle")?.trim().orEmpty().ifBlank { "Publication" }
                val platformName = boostSnap.getString("platform")?.trim().orEmpty()
                val platformLabel = BoostAdPlatform.fromName(platformName).displayLabel
                val durationLabel = boostSnap.getString("durationLabel")?.trim().orEmpty()
                val priceCfa = boostSnap.getLong("priceCfa") ?: 0L

                val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(targetUserId)
                val threadSnap = tx.get(threadRef)
                val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document()
                val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                val resolvedName = threadSnap.getString("userName")?.takeIf { it.isNotBlank() }
                    ?: boostSnap.getString("userName")?.takeIf { it.isNotBlank() }
                    ?: "Utilisateur"
                val titleText = "BOOSTAGE EN COURS"
                val bodyText = "Votre boostage sur $platformLabel pour « $pubTitle » ($durationLabel · $priceCfa F CFA) est maintenant en cours de traitement."
                val now = FieldValue.serverTimestamp()

                tx.update(
                    boostRef,
                    mapOf(
                        "status" to BoostRequestStatus.EN_COURS,
                        "paymentStatus" to BoostPaymentStatus.CONFIRME,
                        "rejectionReason" to "",
                        "inProgressAt" to now,
                        "updatedAt" to now
                    )
                )
                tx.set(
                    threadRef,
                    mapOf(
                        "userId" to targetUserId,
                        "userName" to resolvedName.take(100),
                        "userVille" to threadSnap.getString("userVille").orEmpty().take(100),
                        "userWhatsapp" to (threadSnap.getString("userWhatsapp")?.takeIf { it.isNotBlank() }
                            ?: boostSnap.getString("userAccountPhone").orEmpty()).take(30),
                        "userEmail" to threadSnap.getString("userEmail").orEmpty().take(160),
                        "lastMessageText" to bodyText,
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
                        "threadUserId" to targetUserId,
                        "senderUid" to adminUid,
                        "senderRole" to AssistantSenderRole.ADMIN,
                        "senderName" to "Administration RELATION MG",
                        "messageKind" to AssistantAdminMessageKind.ANNONCE_IMPORTANTE,
                        "title" to titleText,
                        "body" to bodyText,
                        "boostRequestId" to cleanId,
                        "boostStatus" to BoostRequestStatus.EN_COURS,
                        "boostPlatform" to platformName,
                        "boostedPublicationUrl" to "",
                        "createdAt" to now
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boostRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminCompleteBoostWithUrl(boostId: String, finalUrl: String): Result<Unit> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanId = boostId.trim()
        val trimmedUrl = finalUrl.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant de boostage invalide."))
        }
        if (!isValidMandatoryBoostFinalUrl(trimmedUrl)) {
            return Result.failure(IllegalArgumentException("Veuillez saisir un lien valide commençant par http:// ou https://."))
        }
        val cleanUrl = normalizeExternalUrl(trimmedUrl)
            ?: return Result.failure(IllegalArgumentException("Lien de publication boostée invalide."))

        val boostRef = db.collection(COLLECTION_BOOST_REQUESTS).document(cleanId)
        return try {
            db.runTransaction { tx ->
                val boostSnap = tx.get(boostRef)
                if (!boostSnap.exists()) {
                    throw IllegalStateException("Demande de boostage introuvable.")
                }
                val targetUserId = boostSnap.getString("userId")?.trim().orEmpty()
                if (targetUserId.isEmpty()) {
                    throw IllegalStateException("Utilisateur cible introuvable.")
                }
                val pubTitle = boostSnap.getString("publicationTitle")?.trim().orEmpty().ifBlank { "Publication" }
                val platformName = boostSnap.getString("platform")?.trim().orEmpty()
                val platformLabel = BoostAdPlatform.fromName(platformName).displayLabel

                val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(targetUserId)
                val threadSnap = tx.get(threadRef)
                val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document()
                val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                val resolvedName = threadSnap.getString("userName")?.takeIf { it.isNotBlank() }
                    ?: boostSnap.getString("userName")?.takeIf { it.isNotBlank() }
                    ?: "Utilisateur"
                val titleText = "BOOSTAGE TERMINÉ"
                val bodyText = "Votre publication « $pubTitle » a été boostée sur $platformLabel. Cliquez ci-dessous pour consulter votre annonce en ligne."
                val now = FieldValue.serverTimestamp()

                tx.update(
                    boostRef,
                    mapOf(
                        "status" to BoostRequestStatus.TERMINE,
                        "paymentStatus" to BoostPaymentStatus.CONFIRME,
                        "boostedPublicationUrl" to cleanUrl.take(500),
                        "rejectionReason" to "",
                        "completedAt" to now,
                        "updatedAt" to now
                    )
                )
                tx.set(
                    threadRef,
                    mapOf(
                        "userId" to targetUserId,
                        "userName" to resolvedName.take(100),
                        "userVille" to threadSnap.getString("userVille").orEmpty().take(100),
                        "userWhatsapp" to (threadSnap.getString("userWhatsapp")?.takeIf { it.isNotBlank() }
                            ?: boostSnap.getString("userAccountPhone").orEmpty()).take(30),
                        "userEmail" to threadSnap.getString("userEmail").orEmpty().take(160),
                        "lastMessageText" to bodyText,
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
                        "threadUserId" to targetUserId,
                        "senderUid" to adminUid,
                        "senderRole" to AssistantSenderRole.ADMIN,
                        "senderName" to "Administration RELATION MG",
                        "messageKind" to AssistantAdminMessageKind.ANNONCE_IMPORTANTE,
                        "title" to titleText,
                        "body" to bodyText,
                        "boostRequestId" to cleanId,
                        "boostStatus" to BoostRequestStatus.TERMINE,
                        "boostPlatform" to platformName,
                        "boostedPublicationUrl" to cleanUrl.take(500),
                        "createdAt" to now
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boostRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminRejectBoostPayment(
        boostId: String,
        rejectionReason: String
    ): Result<Unit> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanId = boostId.trim()
        val cleanReason = rejectionReason.trim().take(300)
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant de boostage invalide."))
        }
        if (cleanReason.length < 2) {
            return Result.failure(IllegalArgumentException("Veuillez indiquer une raison de refus (2 caractères minimum)."))
        }
        val boostRef = db.collection(COLLECTION_BOOST_REQUESTS).document(cleanId)
        return try {
            db.runTransaction { tx ->
                val boostSnap = tx.get(boostRef)
                if (!boostSnap.exists()) {
                    throw IllegalStateException("Demande de boostage introuvable.")
                }
                val targetUserId = boostSnap.getString("userId")?.trim().orEmpty()
                if (targetUserId.isEmpty()) {
                    throw IllegalStateException("Utilisateur cible introuvable.")
                }
                val pubTitle = boostSnap.getString("publicationTitle")?.trim().orEmpty().ifBlank { "Publication" }
                val platformName = boostSnap.getString("platform")?.trim().orEmpty()
                val platformLabel = BoostAdPlatform.fromName(platformName).displayLabel
                val priceCfa = boostSnap.getLong("priceCfa") ?: 0L

                val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(targetUserId)
                val threadSnap = tx.get(threadRef)
                val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document()
                val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                val resolvedName = threadSnap.getString("userName")?.takeIf { it.isNotBlank() }
                    ?: boostSnap.getString("userName")?.takeIf { it.isNotBlank() }
                    ?: "Utilisateur"
                val titleText = "PAIEMENT INVALIDE – VEUILLEZ RÉESSAYER"
                val bodyText = "Votre paiement de $priceCfa F CFA pour le boostage « $pubTitle » ($platformLabel) a été refusé.\nRaison du refus : $cleanReason\nUtilisez les boutons ci-dessous pour modifier votre demande ou réessayer le paiement."
                val now = FieldValue.serverTimestamp()

                tx.update(
                    boostRef,
                    mapOf(
                        "status" to BoostRequestStatus.PAIEMENT_REJETE,
                        "paymentStatus" to BoostPaymentStatus.REJETE,
                        "rejectionReason" to cleanReason,
                        "updatedAt" to now
                    )
                )
                tx.set(
                    threadRef,
                    mapOf(
                        "userId" to targetUserId,
                        "userName" to resolvedName.take(100),
                        "userVille" to threadSnap.getString("userVille").orEmpty().take(100),
                        "userWhatsapp" to (threadSnap.getString("userWhatsapp")?.takeIf { it.isNotBlank() }
                            ?: boostSnap.getString("userAccountPhone").orEmpty()).take(30),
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
                        "threadUserId" to targetUserId,
                        "senderUid" to adminUid,
                        "senderRole" to AssistantSenderRole.ADMIN,
                        "senderName" to "Administration RELATION MG",
                        "messageKind" to AssistantAdminMessageKind.ANNONCE_IMPORTANTE,
                        "title" to titleText,
                        "body" to bodyText.take(2000),
                        "boostRequestId" to cleanId,
                        "boostStatus" to BoostRequestStatus.PAIEMENT_REJETE,
                        "boostPlatform" to platformName,
                        "boostedPublicationUrl" to "",
                        "paymentId" to cleanId,
                        "paymentDossierType" to PaymentDossierTypes.PUBLICATION_BOOST,
                        "paymentPartnerId" to "",
                        "paymentTargetId" to cleanId,
                        "paymentAmountCfa" to priceCfa,
                        "paymentStatus" to BoostPaymentStatus.REJETE,
                        "paymentRejectionReason" to cleanReason,
                        "createdAt" to now
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boostRef.path)
            Result.failure(e)
        }
    }

    suspend fun resubmitBoostRequestWithWave(
        boostId: String,
        duration: BoostDurationOption,
        contactPhone: String,
        contactSource: String,
        websiteUrl: String,
        videoFileName: String,
        videoMimeType: String,
        videoSizeBytes: Long,
        videoBase64: String,
        keepExistingVideo: Boolean,
        userName: String,
        userVille: String,
        userAccountPhone: String
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanId = boostId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant de boostage invalide."))
        }
        val cleanPhone = contactPhone.trim().take(30)
        if (cleanPhone.count { it.isDigit() } < 8) {
            return Result.failure(IllegalArgumentException("Veuillez saisir un numéro de contact valide."))
        }
        val cleanWebsite = websiteUrl.trim().let { raw ->
            if (raw.isEmpty()) "" else normalizeExternalUrl(raw).orEmpty()
        }.take(500)
        if (websiteUrl.trim().isNotEmpty() && cleanWebsite.isEmpty()) {
            return Result.failure(IllegalArgumentException("Lien du site web invalide."))
        }
        val hasNewVideo = videoFileName.isNotBlank() && videoBase64.isNotBlank()
        if (hasNewVideo && videoBase64.length > 950_000) {
            return Result.failure(IllegalArgumentException("La vidéo dépasse la taille maximale autorisée."))
        }

        val boostRef = db.collection(COLLECTION_BOOST_REQUESTS).document(cleanId)
        val videoRef = db.collection(COLLECTION_BOOST_VIDEOS).document(cleanId)
        val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(uid)
        val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document()
        val safeUserName = userName.trim().ifBlank { "Utilisateur RELATION MG" }.take(100)
        val safeVille = userVille.trim().take(100)
        val safeAccountPhone = userAccountPhone.trim().take(30).ifBlank { cleanPhone }
        val safeEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty().take(160)

        return try {
            db.runTransaction { tx ->
                val boostSnap = tx.get(boostRef)
                val threadSnap = tx.get(threadRef)
                val existingVideoSnap = tx.get(videoRef)

                if (!boostSnap.exists()) {
                    throw IllegalStateException("Demande de boostage introuvable.")
                }
                if (boostSnap.getString("userId")?.trim() != uid) {
                    throw SecurityException("Vous ne pouvez pas modifier cette demande.")
                }
                if (boostSnap.getString("status") != BoostRequestStatus.PAIEMENT_REJETE) {
                    throw IllegalStateException("Cette demande n'est pas en attente de correction de paiement.")
                }

                val finalHasVideo = hasNewVideo || (keepExistingVideo && existingVideoSnap.exists())
                val finalVideoName = when {
                    hasNewVideo -> videoFileName.trim().take(180)
                    finalHasVideo -> boostSnap.getString("videoFileName").orEmpty().take(180)
                    else -> ""
                }
                val finalVideoMime = when {
                    hasNewVideo -> videoMimeType.trim().ifBlank { "video/mp4" }.take(80)
                    finalHasVideo -> boostSnap.getString("videoMimeType").orEmpty().ifBlank { "video/mp4" }.take(80)
                    else -> ""
                }
                val finalVideoSize = when {
                    hasNewVideo -> videoSizeBytes
                    finalHasVideo -> boostSnap.getLong("videoSizeBytes") ?: 0L
                    else -> 0L
                }

                val platformName = boostSnap.getString("platform")?.trim().orEmpty()
                val platform = BoostAdPlatform.fromName(platformName)
                val pubTitle = boostSnap.getString("publicationTitle")?.trim().orEmpty().ifBlank { "Publication" }
                val recapTitle = "Nouveau paiement boostage · ${platform.displayLabel}".take(160)
                val recapBody = "Nouveau paiement Wave (${duration.priceCfa} F CFA · ${duration.shortLabel}) envoyé pour « $pubTitle » (${platform.displayLabel}). Contact : $cleanPhone. Demande renvoyée à l'administration."

                val existingAdminUnread = (threadSnap.getLong("unreadCountForAdmin") ?: 0L).coerceAtLeast(0L)
                val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                val now = FieldValue.serverTimestamp()

                tx.update(
                    boostRef,
                    mapOf(
                        "durationKey" to duration.firestoreValue,
                        "durationLabel" to duration.shortLabel,
                        "priceCfa" to duration.priceCfa.toLong(),
                        "contactPhone" to cleanPhone,
                        "contactSource" to contactSource.trim().take(30),
                        "websiteUrl" to cleanWebsite,
                        "hasVideo" to finalHasVideo,
                        "videoFileName" to finalVideoName,
                        "videoMimeType" to finalVideoMime,
                        "videoSizeBytes" to finalVideoSize,
                        "paymentMethod" to "WAVE",
                        "paymentStatus" to BoostPaymentStatus.EN_ATTENTE_WAVE,
                        "waveReference" to "",
                        "status" to BoostRequestStatus.EN_ATTENTE_ADMIN,
                        "boostedPublicationUrl" to "",
                        "adminNote" to "",
                        "rejectionReason" to "",
                        "updatedAt" to now
                    )
                )

                if (hasNewVideo) {
                    tx.set(
                        videoRef,
                        mapOf(
                            "boostId" to cleanId,
                            "ownerUid" to uid,
                            "fileName" to finalVideoName,
                            "mimeType" to finalVideoMime,
                            "sizeBytes" to finalVideoSize,
                            "videoBase64" to videoBase64,
                            "createdAt" to (existingVideoSnap.getTimestamp("createdAt") ?: now)
                        )
                    )
                } else if (!finalHasVideo && existingVideoSnap.exists()) {
                    tx.delete(videoRef)
                }

                tx.set(
                    threadRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to safeUserName,
                        "userVille" to safeVille,
                        "userWhatsapp" to safeAccountPhone,
                        "userEmail" to safeEmail,
                        "lastMessageText" to recapBody,
                        "lastMessageKind" to AssistantAdminMessageKind.MESSAGE,
                        "lastMessageTitle" to recapTitle,
                        "lastSenderUid" to uid,
                        "lastSenderRole" to AssistantSenderRole.USER,
                        "lastSenderName" to safeUserName,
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
                        "senderName" to safeUserName,
                        "messageKind" to AssistantAdminMessageKind.MESSAGE,
                        "title" to recapTitle,
                        "body" to recapBody,
                        "boostRequestId" to cleanId,
                        "boostStatus" to BoostRequestStatus.EN_ATTENTE_ADMIN,
                        "boostPlatform" to platform.name,
                        "boostedPublicationUrl" to "",
                        "createdAt" to now
                    )
                )
                cleanId
            }.await()
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boostRef.path)
            Result.failure(e)
        }
    }

    suspend fun resubmitBoostRequestWithWallet(
        boostId: String,
        walletPartnerId: String,
        duration: BoostDurationOption,
        contactPhone: String,
        contactSource: String,
        websiteUrl: String,
        videoFileName: String,
        videoMimeType: String,
        videoSizeBytes: Long,
        videoBase64: String,
        keepExistingVideo: Boolean,
        userName: String,
        userVille: String,
        userAccountPhone: String
    ): Result<String> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanId = boostId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant de boostage invalide."))
        }
        val feeCfa = duration.priceCfa.toLong()
        val cleanWalletPartnerId = walletPartnerId.trim()
        if (cleanWalletPartnerId.isBlank()) {
            return Result.failure(InsufficientWalletBalanceException(0L, feeCfa))
        }
        val cleanPhone = contactPhone.trim().take(30)
        if (cleanPhone.count { it.isDigit() } < 8) {
            return Result.failure(IllegalArgumentException("Veuillez saisir un numéro de contact valide."))
        }
        val cleanWebsite = websiteUrl.trim().let { raw ->
            if (raw.isEmpty()) "" else normalizeExternalUrl(raw).orEmpty()
        }.take(500)
        if (websiteUrl.trim().isNotEmpty() && cleanWebsite.isEmpty()) {
            return Result.failure(IllegalArgumentException("Lien du site web invalide."))
        }
        val hasNewVideo = videoFileName.isNotBlank() && videoBase64.isNotBlank()
        if (hasNewVideo && videoBase64.length > 950_000) {
            return Result.failure(IllegalArgumentException("La vidéo dépasse la taille maximale autorisée."))
        }

        val boostRef = db.collection(COLLECTION_BOOST_REQUESTS).document(cleanId)
        val videoRef = db.collection(COLLECTION_BOOST_VIDEOS).document(cleanId)
        val walletRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLETS).document(cleanWalletPartnerId)
        val generatedTxId = "paydebit_" + db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document().id
        val txRef = db.collection(PartnershipRepository.COLLECTION_PARTNER_WALLET_TRANSACTIONS).document(generatedTxId)
        val threadRef = db.collection(COLLECTION_ASSISTANT_THREADS).document(uid)
        val msgRef = threadRef.collection(SUBCOLLECTION_MESSAGES).document()
        val safeUserName = userName.trim().ifBlank { "Utilisateur RELATION MG" }.take(100)
        val safeVille = userVille.trim().take(100)
        val safeAccountPhone = userAccountPhone.trim().take(30).ifBlank { cleanPhone }
        val safeEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty().take(160)

        return try {
            db.runTransaction { tx ->
                val boostSnap = tx.get(boostRef)
                val walletSnap = tx.get(walletRef)
                val threadSnap = tx.get(threadRef)
                val existingVideoSnap = tx.get(videoRef)

                if (!boostSnap.exists()) {
                    throw IllegalStateException("Demande de boostage introuvable.")
                }
                if (boostSnap.getString("userId")?.trim() != uid) {
                    throw SecurityException("Vous ne pouvez pas modifier cette demande.")
                }
                if (boostSnap.getString("status") != BoostRequestStatus.PAIEMENT_REJETE) {
                    throw IllegalStateException("Cette demande n'est pas en attente de correction de paiement.")
                }
                val walletOwner = walletSnap.getString("ownerUid")?.trim().orEmpty()
                val currentBalance = walletSnap.getLong("balanceCfa") ?: 0L
                if (!walletSnap.exists() || walletOwner != uid || currentBalance < feeCfa) {
                    throw InsufficientWalletBalanceException(
                        availableCfa = currentBalance,
                        requiredCfa = feeCfa
                    )
                }

                val finalHasVideo = hasNewVideo || (keepExistingVideo && existingVideoSnap.exists())
                val finalVideoName = when {
                    hasNewVideo -> videoFileName.trim().take(180)
                    finalHasVideo -> boostSnap.getString("videoFileName").orEmpty().take(180)
                    else -> ""
                }
                val finalVideoMime = when {
                    hasNewVideo -> videoMimeType.trim().ifBlank { "video/mp4" }.take(80)
                    finalHasVideo -> boostSnap.getString("videoMimeType").orEmpty().ifBlank { "video/mp4" }.take(80)
                    else -> ""
                }
                val finalVideoSize = when {
                    hasNewVideo -> videoSizeBytes
                    finalHasVideo -> boostSnap.getLong("videoSizeBytes") ?: 0L
                    else -> 0L
                }

                val platformName = boostSnap.getString("platform")?.trim().orEmpty()
                val platform = BoostAdPlatform.fromName(platformName)
                val pubTitle = boostSnap.getString("publicationTitle")?.trim().orEmpty().ifBlank { "Publication" }
                val safeSourceTitle = pubTitle.ifBlank { "Boost ${platform.displayLabel}" }.take(160)
                val recapTitle = "Nouveau paiement boostage · ${platform.displayLabel}".take(160)
                val recapBody = "Nouveau paiement portefeuille ($feeCfa F CFA · ${duration.shortLabel}) confirmé pour « $pubTitle » (${platform.displayLabel}). Contact : $cleanPhone. Demande renvoyée à l'administration."

                val existingAdminUnread = (threadSnap.getLong("unreadCountForAdmin") ?: 0L).coerceAtLeast(0L)
                val existingUserUnread = (threadSnap.getLong("unreadCountForUser") ?: 0L).coerceAtLeast(0L)
                val existingCreatedAt = threadSnap.getTimestamp("createdAt")
                val now = FieldValue.serverTimestamp()

                tx.update(
                    walletRef,
                    mapOf(
                        "balanceCfa" to (currentBalance - feeCfa),
                        "updatedAt" to now
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "partnerId" to cleanWalletPartnerId,
                        "partnerOwnerUid" to uid,
                        "transactionType" to PartnerWalletTransactionType.DEBIT,
                        "amountCfa" to feeCfa,
                        "sourceType" to PartnerWalletSourceType.PUBLICATION_BOOST,
                        "sourcePublicationId" to cleanId,
                        "sourceTitle" to safeSourceTitle,
                        "creditedByUid" to uid,
                        "createdAt" to now
                    )
                )
                tx.update(
                    boostRef,
                    mapOf(
                        "durationKey" to duration.firestoreValue,
                        "durationLabel" to duration.shortLabel,
                        "priceCfa" to feeCfa,
                        "contactPhone" to cleanPhone,
                        "contactSource" to contactSource.trim().take(30),
                        "websiteUrl" to cleanWebsite,
                        "hasVideo" to finalHasVideo,
                        "videoFileName" to finalVideoName,
                        "videoMimeType" to finalVideoMime,
                        "videoSizeBytes" to finalVideoSize,
                        "paymentMethod" to "WALLET",
                        "paymentStatus" to BoostPaymentStatus.CONFIRME,
                        "waveReference" to txRef.id,
                        "status" to BoostRequestStatus.EN_ATTENTE_ADMIN,
                        "boostedPublicationUrl" to "",
                        "adminNote" to "",
                        "rejectionReason" to "",
                        "updatedAt" to now
                    )
                )
                if (hasNewVideo) {
                    tx.set(
                        videoRef,
                        mapOf(
                            "boostId" to cleanId,
                            "ownerUid" to uid,
                            "fileName" to finalVideoName,
                            "mimeType" to finalVideoMime,
                            "sizeBytes" to finalVideoSize,
                            "videoBase64" to videoBase64,
                            "createdAt" to (existingVideoSnap.getTimestamp("createdAt") ?: now)
                        )
                    )
                } else if (!finalHasVideo && existingVideoSnap.exists()) {
                    tx.delete(videoRef)
                }
                tx.set(
                    threadRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to safeUserName,
                        "userVille" to safeVille,
                        "userWhatsapp" to safeAccountPhone,
                        "userEmail" to safeEmail,
                        "lastMessageText" to recapBody,
                        "lastMessageKind" to AssistantAdminMessageKind.MESSAGE,
                        "lastMessageTitle" to recapTitle,
                        "lastSenderUid" to uid,
                        "lastSenderRole" to AssistantSenderRole.USER,
                        "lastSenderName" to safeUserName,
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
                        "senderName" to safeUserName,
                        "messageKind" to AssistantAdminMessageKind.MESSAGE,
                        "title" to recapTitle,
                        "body" to recapBody,
                        "boostRequestId" to cleanId,
                        "boostStatus" to BoostRequestStatus.EN_ATTENTE_ADMIN,
                        "boostPlatform" to platform.name,
                        "boostedPublicationUrl" to "",
                        "createdAt" to now
                    )
                )
                cleanId
            }.await()
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, boostRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBoostRequest(boostId: String, isAdminOverride: Boolean = false): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanId = boostId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Identifiant de boostage invalide."))
        }
        val docRef = db.collection(COLLECTION_BOOST_REQUESTS).document(cleanId)
        val videoRef = db.collection(COLLECTION_BOOST_VIDEOS).document(cleanId)
        return try {
            val snap = docRef.get().await()
            if (!isAdminOverride && snap.exists() && snap.getString("userId") != uid) {
                return Result.failure(
                    SecurityException("Seul le propriétaire peut supprimer cette demande de boostage.")
                )
            }
            docRef.delete().await()
            runCatching { videoRef.delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_APP_CONFIG = "app_config"
        const val COLLECTION_APP_MENU_IMAGES = "app_menu_images"
        const val COLLECTION_PROFESSIONAL_STUDIES = "professional_studies"
        const val COLLECTION_WORKER_SELF_REGISTRATIONS = "worker_self_registrations"
        const val COLLECTION_USER_DIRECTORY = "user_directory"
        const val COLLECTION_ASSISTANT_ADMIN_MESSAGES = "assistant_admin_messages"
        const val COLLECTION_ASSISTANT_THREADS = "assistant_threads"
        const val COLLECTION_BOOST_REQUESTS = "boost_requests"
        const val COLLECTION_BOOST_VIDEOS = "boost_videos"
        const val SUBCOLLECTION_MESSAGES = "messages"
        const val DOC_ANDROID_UPDATE = "android_update"
        const val MAX_MENU_IMAGE_BASE64_LENGTH = 350_000
        const val ID_STATUS_PENDING_VALIDATION = "EN ATTENTE DE VALIDATION"
        const val ID_STATUS_VERIFIED = "VALIDÉ"
        const val ID_STATUS_REJECTED = "REFUSÉ"
        const val PROVIDER_FEE_CFA = 290L
        const val PROVIDER_WHATSAPP_TOTAL_FEE = 480L
        const val STUDY_FEE_CFA = 290L
        const val STUDY_WHATSAPP_TOTAL_FEE = 480L
        const val BOUTIQUE_BASE_FEE = 150L
        const val BOUTIQUE_WHATSAPP_TOTAL_FEE = 340L

        fun buildConversationId(uidA: String, uidB: String): String {
            return listOf(uidA, uidB).sorted().joinToString("_")
        }

        fun normalizePhoneNumber(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            return when {
                digits.startsWith("00225") && digits.length >= 13 -> digits.removePrefix("00225")
                digits.startsWith("225") && digits.length >= 11 -> digits.removePrefix("225")
                else -> digits
            }
        }

        fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
