@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.ui

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountBindingResult
import com.example.data.ActiveChatTracker
import com.example.data.AppMenuImagesUiState
import com.example.data.AppUpdateConfig
import com.example.data.AppUpdateManager
import com.example.data.AppUpdateStatus
import com.example.data.AppUpdateStorageMode
import com.example.data.AppUpdateUiState
import com.example.data.AssistantAdminMessageKind
import com.example.data.AssistantMessage
import com.example.data.AssistantSenderRole
import com.example.data.AssistantThread
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.BoostAdPlatform
import com.example.data.BoostDurationOption
import com.example.data.BoostRequestDoc
import com.example.data.BoostVideoPickResult
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.CvReadResult
import com.example.data.CvStorageHelper
import com.example.data.ImageCompressionHelper
import com.example.data.ImmobilierTransactionMode
import com.example.data.InsufficientWalletBalanceException
import com.example.data.MenuImageSlot
import com.example.data.ModerationStatus
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.ProfessionalStudyProfile
import com.example.data.PublicationBoostPayload
import com.example.data.RelationRepository
import com.example.data.SecurityCodeManager
import com.example.data.ServiceProvider
import com.example.data.StagedAdminApk
import com.example.data.UserSessionStore
import com.example.data.WorkerProviderTargetType
import com.example.data.formatAmountWithCfa
import com.example.data.isValidBoostWebsiteUrl
import com.example.data.readBoostVideoFromUri
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.FirebaseMessaging
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class MainViewModel(
    val currentUserId: String,
    private val initialDisplayName: String,
    private val repository: RelationRepository,
    private val sessionStore: UserSessionStore,
    private val securityCodeManager: SecurityCodeManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(FormUiState())
    val uiState: StateFlow<FormUiState> = _uiState.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val _incomingAlerts = Channel<IncomingMessageAlert>(Channel.BUFFERED)
    val incomingAlerts = _incomingAlerts.receiveAsFlow()

    private val _incomingAssistantAlerts = Channel<IncomingAssistantAlert>(Channel.BUFFERED)
    val incomingAssistantAlerts = _incomingAssistantAlerts.receiveAsFlow()

    private val _activeChatConversationId = MutableStateFlow<String?>(null)
    val activeChatConversationId: StateFlow<String?> = _activeChatConversationId.asStateFlow()

    private val _appUpdateState = MutableStateFlow(AppUpdateUiState())
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()

    private val _pendingAutoInstall = MutableStateFlow(false)
    val pendingAutoInstall: StateFlow<Boolean> = _pendingAutoInstall.asStateFlow()

    private val _menuImagesState = MutableStateFlow(AppMenuImagesUiState())
    val menuImagesState: StateFlow<AppMenuImagesUiState> = _menuImagesState.asStateFlow()

    private val _optimisticHiddenFingerprints = MutableStateFlow<Map<String, String>>(emptyMap())

    private var updateDownloadJob: Job? = null
    private var hasInitializedConversationSnapshot = false
    private val seenUnreadFingerprints = mutableMapOf<String, String>()
    private var hasInitializedAssistantSnapshot = false
    private val seenAssistantMessageIds = mutableSetOf<String>()

    val providersState: StateFlow<StreamUiState<List<ServiceProvider>>> =
        repository.observePublicProviders()
            .map<List<ServiceProvider>, StreamUiState<List<ServiceProvider>>> { StreamUiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing providers", rootError)
                emit(StreamUiState.Error(rootError.localizedMessage ?: "Erreur de chargement des prestataires."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StreamUiState.Loading
            )

    val boutiqueListingsState: StateFlow<StreamUiState<List<BoutiqueListing>>> =
        repository.observePublicBoutiqueListings()
            .map<List<BoutiqueListing>, StreamUiState<List<BoutiqueListing>>> { StreamUiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing boutique listings", rootError)
                emit(StreamUiState.Error(rootError.localizedMessage ?: "Erreur de chargement de la boutique."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StreamUiState.Loading
            )

    val myProvidersState: StateFlow<List<ServiceProvider>> =
        repository.observeMyProviders(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing my providers", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val myBoutiqueListingsState: StateFlow<List<BoutiqueListing>> =
        repository.observeMyBoutiqueListings(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing my boutique listings", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val publicProfessionalStudiesState: StateFlow<StreamUiState<List<ProfessionalStudyProfile>>> =
        repository.observePublicProfessionalStudies()
            .map<List<ProfessionalStudyProfile>, StreamUiState<List<ProfessionalStudyProfile>>> {
                StreamUiState.Success(it)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing professional studies", rootError)
                emit(StreamUiState.Error(rootError.localizedMessage ?: "Erreur de chargement des profils professionnels."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StreamUiState.Loading
            )

    val myProfessionalStudiesState: StateFlow<List<ProfessionalStudyProfile>> =
        repository.observeMyProfessionalStudies(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing my professional studies", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val myBoostRequestsState: StateFlow<List<BoostRequestDoc>> =
        repository.observeMyBoostRequests(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing my boost requests", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    private val rawConversationsState: StateFlow<StreamUiState<List<Conversation>>> =
        repository.observeConversations(currentUserId)
            .map<List<Conversation>, StreamUiState<List<Conversation>>> { list ->
                processIncomingNotifications(list)
                StreamUiState.Success(list)
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing conversations", rootError)
                emit(StreamUiState.Error(rootError.localizedMessage ?: "Erreur de chargement des messages."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StreamUiState.Loading
            )

    private val hiddenConversationFingerprintsFlow =
        repository.observeHiddenConversationFingerprints(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing hidden conversations", firestoreError ?: error)
                emit(emptyMap())
            }

    val conversationsState: StateFlow<StreamUiState<List<Conversation>>> =
        combine(
            rawConversationsState,
            hiddenConversationFingerprintsFlow,
            _optimisticHiddenFingerprints
        ) { rawState, remoteHidden, optimisticHidden ->
            when (rawState) {
                is StreamUiState.Success -> {
                    val hiddenMap = remoteHidden + optimisticHidden
                    val visible = rawState.data.filter { conv ->
                        val hiddenFp = hiddenMap[conv.id]
                        hiddenFp == null || hiddenFp != conv.visibilityFingerprint()
                    }
                    StreamUiState.Success(visible)
                }
                else -> rawState
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StreamUiState.Loading
        )

    val myAssistantThreadState: StateFlow<AssistantThread?> =
        repository.observeMyAssistantThread(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing assistant thread", firestoreError ?: error)
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null
            )

    val assistantThreadMessagesState: StateFlow<List<AssistantMessage>> =
        repository.observeAssistantThreadMessages(currentUserId)
            .map { list ->
                processIncomingAssistantNotifications(list)
                list
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreException(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing assistant thread messages", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val unreadAssistantCount: StateFlow<Int> =
        myAssistantThreadState
            .map { thread -> (thread?.unreadCountForUser ?: 0L).toInt().coerceAtLeast(0) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = 0
            )

    val unreadCount: StateFlow<Int> =
        combine(rawConversationsState, unreadAssistantCount) { state, assistantUnread ->
            val convUnread = when (state) {
                is StreamUiState.Success -> state.data.count { it.unreadByUid == currentUserId }
                else -> 0
            }
            convUnread + assistantUnread
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0
        )

    val activeMessagesState: StateFlow<StreamUiState<List<ChatMessage>>> =
        _activeChatConversationId
            .flatMapLatest { convId ->
                if (convId.isNullOrBlank()) {
                    flowOf(StreamUiState.Success(emptyList()))
                } else {
                    repository.observeMessages(convId, currentUserId)
                        .map<List<ChatMessage>, StreamUiState<List<ChatMessage>>> { StreamUiState.Success(it) }
                        .catch { error ->
                            val firestoreError = unwrapFirestoreException(error)
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            Log.w(TAG, "Error observing messages for $convId", rootError)
                            emit(StreamUiState.Error(rootError.localizedMessage ?: "Erreur de chargement de la discussion."))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StreamUiState.Loading
            )

    init {
        viewModelScope.launch {
            val pinEnabled = securityCodeManager.isEnabled(currentUserId)
            _uiState.update {
                it.copy(
                    isSecurityCodeEnabled = pinEnabled,
                    isPinCheckCompleted = true,
                    isAppUnlocked = !pinEnabled
                )
            }
        }

        viewModelScope.launch {
            val cloudProfile = repository.loadUserProfile().getOrNull()
            val localProfile = sessionStore.loadProfile()
            val isBound = cloudProfile?.isAccountBound == true

            val resolvedNom = if (isBound) {
                cloudProfile?.nom?.takeIf { it.isNotBlank() }
                    ?: localProfile.nom.takeIf { it.trim().length >= 3 }
                    ?: initialDisplayName
            } else {
                localProfile.nom.takeIf { it.trim().length >= 3 }
                    ?: cloudProfile?.nom?.takeIf { it.isNotBlank() }
                    ?: initialDisplayName
            }
            val resolvedVille = if (isBound) {
                cloudProfile?.ville?.takeIf { it.isNotBlank() }
                    ?: localProfile.ville
            } else {
                localProfile.ville.takeIf { it.trim().length >= 2 }
                    ?: cloudProfile?.ville.orEmpty()
            }
            val resolvedWhatsapp = if (isBound) {
                cloudProfile?.whatsapp?.takeIf { it.isNotBlank() }
                    ?: cloudProfile?.phoneNormalized.orEmpty()
            } else {
                localProfile.whatsapp.takeIf { it.isNotBlank() }
                    ?: cloudProfile?.whatsapp.orEmpty()
            }

            if (isBound) {
                if (resolvedNom.isNotBlank() && resolvedVille.isNotBlank()) {
                    sessionStore.saveProfile(
                        nom = resolvedNom.trim(),
                        ville = resolvedVille.trim(),
                        whatsapp = resolvedWhatsapp.trim()
                    )
                }
            } else if (resolvedNom.trim().length >= 3 && resolvedVille.trim().length >= 2 &&
                (cloudProfile == null || cloudProfile.nom != resolvedNom.trim() || cloudProfile.ville != resolvedVille.trim())
            ) {
                repository.saveUserProfile(
                    nom = resolvedNom.trim(),
                    ville = resolvedVille.trim(),
                    whatsapp = resolvedWhatsapp.trim()
                )
            }

            _uiState.update { current ->
                current.copy(
                    nom = if (isBound) resolvedNom else current.nom.ifEmpty { resolvedNom },
                    ville = if (isBound) resolvedVille else current.ville.ifEmpty { resolvedVille },
                    whatsapp = if (isBound) resolvedWhatsapp else current.whatsapp.ifEmpty { resolvedWhatsapp },
                    isAccountBound = isBound,
                    selfiePhotoBase64 = cloudProfile?.selfiePhotoBase64.orEmpty(),
                    idDocTypes = cloudProfile?.idDocTypes?.toSet().orEmpty(),
                    idRectoBase64 = cloudProfile?.idRectoBase64.orEmpty(),
                    idVersoBase64 = cloudProfile?.idVersoBase64.orEmpty(),
                    idTermsAccepted = cloudProfile?.idTermsAccepted ?: false,
                    idVerified = cloudProfile?.idVerified ?: false,
                    idStatus = cloudProfile?.idStatus.orEmpty(),
                    idRejectionReason = cloudProfile?.idRejectionReason.orEmpty(),
                    isProfileLoaded = true
                )
            }

            if (resolvedNom.isNotBlank()) {
                repository.syncUserDirectoryEntry(
                    userId = currentUserId,
                    nom = resolvedNom,
                    ville = resolvedVille,
                    whatsapp = resolvedWhatsapp,
                    email = cloudProfile?.email.orEmpty(),
                    hasFcmToken = !cloudProfile?.fcmToken.isNullOrBlank()
                )
            }

            val localCguVersion = sessionStore.loadAcceptedCguVersion()
            if (localCguVersion > 0L && (cloudProfile == null || localCguVersion > cloudProfile.cguVersion)) {
                repository.saveUserCguAcceptance(localCguVersion)
            }
        }

        viewModelScope.launch {
            repository.observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing user profile", firestoreError ?: error)
                }
                .collect { cloudProfile ->
                    if (cloudProfile != null) {
                        _uiState.update { current ->
                            current.copy(
                                isAccountBound = cloudProfile.isAccountBound || current.isAccountBound,
                                selfiePhotoBase64 = cloudProfile.selfiePhotoBase64.ifBlank { current.selfiePhotoBase64 },
                                idDocTypes = cloudProfile.idDocTypes.toSet(),
                                idRectoBase64 = cloudProfile.idRectoBase64,
                                idVersoBase64 = cloudProfile.idVersoBase64,
                                idTermsAccepted = cloudProfile.idTermsAccepted,
                                idVerified = cloudProfile.idVerified,
                                idStatus = cloudProfile.idStatus,
                                idRejectionReason = cloudProfile.idRejectionReason
                            )
                        }
                    }
                }
        }

        viewModelScope.launch {
            repository.observeMySelfWorkerRegistration(currentUserId)
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing self worker registration", firestoreError ?: error)
                }
                .collect { registration ->
                    _uiState.update { it.copy(selfWorkerRegistration = registration) }
                }
        }

        viewModelScope.launch {
            repository.observeAppUpdateConfig()
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "observeAppUpdateConfig error", error)
                }
                .collect { config ->
                    applyRemoteAppUpdateConfig(config)
                }
        }

        viewModelScope.launch {
            repository.observeAppMenuImages()
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "observeAppMenuImages error", firestoreError ?: error)
                }
                .collect { remoteMap ->
                    _menuImagesState.update { current ->
                        current.copy(savedImagesBySlot = remoteMap)
                    }
                }
        }
    }

    fun consumePendingAutoInstall() {
        _pendingAutoInstall.value = false
    }

    private fun applyRemoteAppUpdateConfig(config: AppUpdateConfig?) {
        _appUpdateState.update { current ->
            if (config == null) {
                if (current.status == AppUpdateStatus.DOWNLOADING ||
                    current.status == AppUpdateStatus.READY_TO_INSTALL ||
                    current.status == AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION
                ) {
                    current
                } else {
                    current.copy(
                        latestVersionCode = 0L,
                        latestVersionName = "",
                        apkDownloadUrl = "",
                        releaseNotes = "",
                        apkStorageMode = "",
                        apkStoragePath = "",
                        apkReleaseId = "",
                        apkFileName = "",
                        apkFileSizeBytes = 0L,
                        apkSha256 = "",
                        downloadedApkPath = "",
                        status = AppUpdateStatus.UP_TO_DATE
                    )
                }
            } else {
                val available = config.isNewerThan(current.installedVersionCode)
                val sameActiveRelease = current.latestVersionCode == config.latestVersionCode &&
                    current.apkReleaseId == config.apkReleaseId &&
                    current.apkSha256 == config.apkSha256 &&
                    current.apkDownloadUrl == config.apkDownloadUrl &&
                    (current.status == AppUpdateStatus.DOWNLOADING ||
                        current.status == AppUpdateStatus.READY_TO_INSTALL ||
                        current.status == AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION)
                if (sameActiveRelease) {
                    current.copy(
                        latestVersionName = config.latestVersionName,
                        apkDownloadUrl = config.apkDownloadUrl,
                        releaseNotes = config.releaseNotes,
                        apkStorageMode = config.apkStorageMode,
                        apkStoragePath = config.apkStoragePath,
                        apkReleaseId = config.apkReleaseId,
                        apkFileName = config.apkFileName,
                        apkFileSizeBytes = config.apkFileSizeBytes,
                        apkSha256 = config.apkSha256
                    )
                } else {
                    current.copy(
                        latestVersionCode = config.latestVersionCode,
                        latestVersionName = config.latestVersionName,
                        apkDownloadUrl = config.apkDownloadUrl,
                        releaseNotes = config.releaseNotes,
                        apkStorageMode = config.apkStorageMode,
                        apkStoragePath = config.apkStoragePath,
                        apkReleaseId = config.apkReleaseId,
                        apkFileName = config.apkFileName,
                        apkFileSizeBytes = config.apkFileSizeBytes,
                        apkSha256 = config.apkSha256,
                        downloadedApkPath = "",
                        status = if (available) AppUpdateStatus.AVAILABLE else AppUpdateStatus.UP_TO_DATE,
                        downloadProgress = 0,
                        downloadedBytes = 0L,
                        totalBytes = 0L,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun checkForAppUpdate(context: Context, showCheckingState: Boolean = false) {
        val (installedCode, installedName) = AppUpdateManager.getInstalledVersionInfo(context.applicationContext)
        _appUpdateState.update { current ->
            val shouldMarkChecking = showCheckingState &&
                current.status != AppUpdateStatus.DOWNLOADING &&
                current.status != AppUpdateStatus.READY_TO_INSTALL
            current.copy(
                installedVersionCode = installedCode,
                installedVersionName = installedName,
                status = if (shouldMarkChecking) AppUpdateStatus.CHECKING else current.status
            )
        }
        viewModelScope.launch {
            val result = repository.fetchAppUpdateConfig()
            result.fold(
                onSuccess = { config ->
                    applyRemoteAppUpdateConfig(config)
                },
                onFailure = {
                    _appUpdateState.update { current ->
                        if (current.status == AppUpdateStatus.CHECKING) {
                            current.copy(
                                status = if (current.isUpdateAvailable) {
                                    AppUpdateStatus.AVAILABLE
                                } else {
                                    AppUpdateStatus.UP_TO_DATE
                                }
                            )
                        } else {
                            current
                        }
                    }
                }
            )
        }
    }

    fun startAppUpdateDownload(
        context: Context,
        forceRestart: Boolean = false,
        allowSameVersion: Boolean = false,
        autoLaunchInstaller: Boolean = false
    ) {
        val appContext = context.applicationContext
        val (installedCode, installedName) = AppUpdateManager.getInstalledVersionInfo(appContext)
        val snapshot = _appUpdateState.value.copy(
            installedVersionCode = installedCode,
            installedVersionName = installedName
        )
        if (!snapshot.hasDownloadableApk) {
            _pendingAutoInstall.value = false
            _appUpdateState.value = snapshot.copy(status = AppUpdateStatus.UP_TO_DATE)
            if (allowSameVersion) {
                emitToast("Aucun APK disponible pour le moment.")
            }
            return
        }
        if (!allowSameVersion && !snapshot.isUpdateAvailable) {
            _pendingAutoInstall.value = false
            _appUpdateState.value = snapshot.copy(status = AppUpdateStatus.UP_TO_DATE)
            return
        }
        if (updateDownloadJob?.isActive == true) {
            if (autoLaunchInstaller) {
                _pendingAutoInstall.value = true
            }
            return
        }

        val targetFile = AppUpdateManager.getUpdateApkFile(appContext)
        if (!forceRestart &&
            (snapshot.status == AppUpdateStatus.READY_TO_INSTALL ||
                snapshot.status == AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION) &&
            snapshot.downloadedApkPath == targetFile.absolutePath &&
            targetFile.exists() &&
            targetFile.length() > 1024L
        ) {
            val canInstall = AppUpdateManager.canRequestPackageInstalls(appContext)
            _pendingAutoInstall.value = autoLaunchInstaller && canInstall
            _appUpdateState.value = snapshot.copy(
                downloadedApkPath = targetFile.absolutePath,
                downloadProgress = 100,
                status = if (canInstall) {
                    AppUpdateStatus.READY_TO_INSTALL
                } else {
                    AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION
                }
            )
            return
        }

        _pendingAutoInstall.value = autoLaunchInstaller
        _appUpdateState.value = snapshot.copy(
            status = AppUpdateStatus.DOWNLOADING,
            downloadProgress = 0,
            downloadedBytes = 0L,
            totalBytes = snapshot.apkFileSizeBytes.coerceAtLeast(0L),
            errorMessage = null
        )

        updateDownloadJob = viewModelScope.launch {
            val res = AppUpdateManager.downloadApk(
                urlString = snapshot.apkDownloadUrl,
                targetFile = targetFile,
                expectedSha256 = snapshot.apkSha256
            ) { percent, downloaded, total ->
                _appUpdateState.update { current ->
                    current.copy(
                        status = AppUpdateStatus.DOWNLOADING,
                        downloadProgress = percent,
                        downloadedBytes = downloaded,
                        totalBytes = total
                    )
                }
            }
            res.fold(
                onSuccess = { downloadedFile ->
                    val canInstall = AppUpdateManager.canRequestPackageInstalls(appContext)
                    _appUpdateState.update { current ->
                        current.copy(
                            downloadProgress = 100,
                            downloadedApkPath = downloadedFile.absolutePath,
                            errorMessage = null,
                            status = if (canInstall) {
                                AppUpdateStatus.READY_TO_INSTALL
                            } else {
                                AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION
                            }
                        )
                    }
                },
                onFailure = { err ->
                    _pendingAutoInstall.value = false
                    _appUpdateState.update { current ->
                        current.copy(
                            status = AppUpdateStatus.ERROR,
                            errorMessage = err.localizedMessage
                                ?: "Impossible de télécharger la mise à jour."
                        )
                    }
                }
            )
        }
    }

    fun onInstallPermissionUpdated(context: Context): Boolean {
        val appContext = context.applicationContext
        val canInstall = AppUpdateManager.canRequestPackageInstalls(appContext)
        val apkFile = getReadyApkFileOrNull(appContext)
        if (apkFile != null) {
            _appUpdateState.update { current ->
                current.copy(
                    status = if (canInstall) {
                        AppUpdateStatus.READY_TO_INSTALL
                    } else {
                        AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION
                    }
                )
            }
        }
        return canInstall && apkFile != null
    }

    fun requestInstallOrPermission(context: Context): File? {
        val appContext = context.applicationContext
        val apkFile = getReadyApkFileOrNull(appContext)
        if (apkFile == null) {
            startAppUpdateDownload(
                context = appContext,
                forceRestart = true,
                allowSameVersion = _appUpdateState.value.hasDownloadableApk
            )
            return null
        }
        if (!AppUpdateManager.canRequestPackageInstalls(appContext)) {
            _appUpdateState.update { current ->
                current.copy(status = AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION)
            }
            return null
        }
        return apkFile
    }

    private fun getReadyApkFileOrNull(context: Context): File? {
        val path = _appUpdateState.value.downloadedApkPath
        val file = if (path.isNotBlank()) File(path) else AppUpdateManager.getUpdateApkFile(context)
        return file.takeIf { it.exists() && it.length() > 4L }
    }

    fun adminPublishAppUpdate(
        versionCodeText: String,
        versionName: String,
        apkDownloadUrl: String,
        releaseNotes: String,
        onSuccess: () -> Unit = {}
    ) {
        val versionCode = versionCodeText.trim().toLongOrNull() ?: 0L
        viewModelScope.launch {
            repository.publishAppUpdateConfig(
                versionCode = versionCode,
                versionName = versionName,
                apkDownloadUrl = apkDownloadUrl,
                releaseNotes = releaseNotes
            ).fold(
                onSuccess = {
                    emitToast("Mise à jour v${versionName.trim()} publiée !")
                    onSuccess()
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Publication impossible.")
                }
            )
        }
    }

    fun adminPublishApkFileUpdate(
        context: Context,
        stagedApk: StagedAdminApk,
        versionCodeText: String,
        versionName: String,
        releaseNotes: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        if (_appUpdateState.value.isUploadingApk) return
        val versionCode = versionCodeText.trim().toLongOrNull() ?: 0L
        val appContext = context.applicationContext
        _appUpdateState.update { current ->
            current.copy(
                isUploadingApk = true,
                apkUploadProgress = 0,
                apkUploadTransferredBytes = 0L,
                apkUploadTotalBytes = stagedApk.fileSizeBytes,
                apkUploadStatusText = "Préparation du téléversement sécurisé…"
            )
        }
        viewModelScope.launch {
            try {
                repository.publishAppUpdateApkFile(
                    stagedApk = stagedApk,
                    versionCode = versionCode,
                    versionName = versionName,
                    releaseNotes = releaseNotes,
                    onProgress = { pct, transferredBytes, totalBytes, stageLabel ->
                        _appUpdateState.update { current ->
                            current.copy(
                                apkUploadProgress = pct,
                                apkUploadTransferredBytes = transferredBytes,
                                apkUploadTotalBytes = totalBytes,
                                apkUploadStatusText = stageLabel
                            )
                        }
                    }
                ).fold(
                    onSuccess = {
                        AppUpdateManager.clearCachedUpdateApk(appContext)
                        emitToast("APK v${versionName.trim()} hébergé, vérifié et publié !")
                        onDone(true)
                    },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Enregistrement de l'APK impossible.")
                        onDone(false)
                    }
                )
            } finally {
                _appUpdateState.update { current ->
                    current.copy(
                        isUploadingApk = false,
                        apkUploadProgress = 0,
                        apkUploadTransferredBytes = 0L,
                        apkUploadTotalBytes = 0L,
                        apkUploadStatusText = ""
                    )
                }
            }
        }
    }

    fun adminDeleteAppUpdateConfig(onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteAppUpdateConfig().fold(
                onSuccess = {
                    emitToast("Configuration de mise à jour supprimée.")
                    onDeleted()
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Suppression impossible.")
                }
            )
        }
    }

    fun stageMenuImageDraft(
        context: Context,
        slot: MenuImageSlot,
        uri: Uri,
        invalidImageMsg: String,
        prepareErrorMsg: String
    ) {
        val appContext = context.applicationContext
        val mime = appContext.contentResolver.getType(uri)
        if (mime != null && !mime.startsWith("image/")) {
            emitToast(invalidImageMsg)
            return
        }
        _menuImagesState.update { current ->
            current.copy(compressingSlot = slot, errorMessage = null)
        }
        viewModelScope.launch {
            val base64 = runCatching {
                ImageCompressionHelper.compressUriToBase64(
                    context = appContext,
                    uri = uri,
                    maxBase64Length = ImageCompressionHelper.BANNER_MAX_BASE64_LENGTH,
                    maxDimensionPx = ImageCompressionHelper.BANNER_MAX_DIMENSION_PX
                )
            }.getOrNull()
            if (base64.isNullOrBlank()) {
                _menuImagesState.update { current ->
                    current.copy(
                        compressingSlot = if (current.compressingSlot == slot) null else current.compressingSlot,
                        errorMessage = prepareErrorMsg
                    )
                }
                emitToast(prepareErrorMsg)
            } else {
                _menuImagesState.update { current ->
                    current.copy(
                        draftImagesBySlot = current.draftImagesBySlot + (slot to base64),
                        compressingSlot = if (current.compressingSlot == slot) null else current.compressingSlot,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun discardMenuImageDraft(slot: MenuImageSlot) {
        _menuImagesState.update { current ->
            current.copy(
                draftImagesBySlot = current.draftImagesBySlot - slot,
                errorMessage = null
            )
        }
    }

    fun saveMenuImageSlot(
        slot: MenuImageSlot,
        savedSuccessMsg: String,
        errorFallbackMsg: String
    ) {
        val draftBase64 = _menuImagesState.value.draftBase64For(slot) ?: return
        if (_menuImagesState.value.savingSlot != null) return
        _menuImagesState.update { current ->
            current.copy(savingSlot = slot, errorMessage = null)
        }
        viewModelScope.launch {
            repository.saveAppMenuImage(slot, draftBase64).fold(
                onSuccess = {
                    _menuImagesState.update { current ->
                        current.copy(
                            savedImagesBySlot = current.savedImagesBySlot + (slot to draftBase64),
                            draftImagesBySlot = current.draftImagesBySlot - slot,
                            savingSlot = null,
                            errorMessage = null
                        )
                    }
                    emitToast(savedSuccessMsg)
                },
                onFailure = { err ->
                    val message = err.localizedMessage ?: errorFallbackMsg
                    _menuImagesState.update { current ->
                        current.copy(savingSlot = null, errorMessage = message)
                    }
                    emitToast(message)
                }
            )
        }
    }

    fun resetMenuImageSlot(
        slot: MenuImageSlot,
        resetSuccessMsg: String,
        errorFallbackMsg: String
    ) {
        if (_menuImagesState.value.resettingSlot != null) return
        _menuImagesState.update { current ->
            current.copy(resettingSlot = slot, errorMessage = null)
        }
        viewModelScope.launch {
            repository.resetAppMenuImage(slot).fold(
                onSuccess = {
                    _menuImagesState.update { current ->
                        current.copy(
                            savedImagesBySlot = current.savedImagesBySlot - slot,
                            draftImagesBySlot = current.draftImagesBySlot - slot,
                            resettingSlot = null,
                            errorMessage = null
                        )
                    }
                    emitToast(resetSuccessMsg)
                },
                onFailure = { err ->
                    val message = err.localizedMessage ?: errorFallbackMsg
                    _menuImagesState.update { current ->
                        current.copy(resettingSlot = null, errorMessage = message)
                    }
                    emitToast(message)
                }
            )
        }
    }

    private fun processIncomingNotifications(conversations: List<Conversation>) {
        if (!hasInitializedConversationSnapshot) {
            hasInitializedConversationSnapshot = true
            conversations.forEach { conv ->
                if (conv.unreadByUid == currentUserId && conv.lastSenderUid != currentUserId) {
                    seenUnreadFingerprints[conv.id] = conv.fingerprint()
                }
            }
            return
        }

        val activeId = _activeChatConversationId.value
        conversations.forEach { conv ->
            val fp = conv.fingerprint()
            if (conv.unreadByUid == currentUserId && conv.lastSenderUid != currentUserId) {
                val previousFp = seenUnreadFingerprints[conv.id]
                if (previousFp != fp) {
                    seenUnreadFingerprints[conv.id] = fp
                    if (conv.id != activeId) {
                        _incomingAlerts.trySend(
                            IncomingMessageAlert(
                                conversationId = conv.id,
                                senderName = conv.lastSenderName.ifBlank { "Nouveau message" },
                                messagePreview = conv.lastMessageText
                            )
                        )
                    }
                }
            } else {
                seenUnreadFingerprints.remove(conv.id)
            }
        }
    }

    private fun Conversation.fingerprint(): String {
        val sec = updatedAt?.seconds ?: 0L
        val nano = updatedAt?.nanoseconds ?: 0
        return "${sec}_${nano}_${lastSenderUid}_${lastMessageText}"
    }

    private fun processIncomingAssistantNotifications(messages: List<AssistantMessage>) {
        if (!hasInitializedAssistantSnapshot) {
            hasInitializedAssistantSnapshot = true
            messages.forEach { msg ->
                val id = msg.id.ifBlank { msg.messageId }
                if (id.isNotBlank()) seenAssistantMessageIds.add(id)
            }
            return
        }

        messages.forEach { msg ->
            val id = msg.id.ifBlank { msg.messageId }
            if (id.isNotBlank() && seenAssistantMessageIds.add(id)) {
                if (msg.senderRole == AssistantSenderRole.ADMIN && !ActiveChatTracker.isAssistantOpen) {
                    val isImportant = msg.messageKind == AssistantAdminMessageKind.ANNONCE_IMPORTANTE
                    val resolvedTitle = msg.title.ifBlank {
                        if (isImportant) "Annonce importante · Assistant FILANT225" else "Assistant FILANT225 · RELATION MG"
                    }
                    _incomingAssistantAlerts.trySend(
                        IncomingAssistantAlert(
                            messageId = id,
                            title = resolvedTitle,
                            body = msg.body,
                            isImportant = isImportant
                        )
                    )
                }
            }
        }
    }

    fun markAssistantThreadRead() {
        viewModelScope.launch {
            repository.markAssistantThreadReadByUser(currentUserId)
        }
    }

    fun sendUserAssistantMessage(
        text: String,
        onSent: () -> Unit = {}
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() || _uiState.value.isSendingAssistantMessage) return
        val currentState = _uiState.value
        val senderName = currentState.nom.trim()
            .ifBlank { initialDisplayName.trim() }
            .ifBlank { "Utilisateur" }

        _uiState.update { it.copy(isSendingAssistantMessage = true) }
        viewModelScope.launch {
            val result = repository.sendUserAssistantMessage(
                userId = currentUserId,
                senderName = senderName,
                userVille = currentState.ville.trim(),
                userWhatsapp = currentState.whatsapp.trim(),
                userEmail = "",
                body = cleanText
            )
            _uiState.update { it.copy(isSendingAssistantMessage = false) }
            result.fold(
                onSuccess = { onSent() },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Échec de l'envoi du message à l'administrateur.")
                }
            )
        }
    }

    fun deleteAssistantMessage(messageId: String) {
        val cleanId = messageId.trim()
        if (cleanId.isBlank() || currentUserId.isBlank()) return
        viewModelScope.launch {
            repository.deleteAssistantMessage(
                threadUserId = currentUserId,
                messageId = cleanId,
                isAdminOverride = false
            ).fold(
                onSuccess = {
                    seenAssistantMessageIds.remove(cleanId)
                    emitToast("Message supprimé.")
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Suppression du message impossible.")
                }
            )
        }
    }

    fun deleteMyAssistantThread() {
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            repository.deleteAssistantThread(
                threadUserId = currentUserId,
                isAdminOverride = false
            ).fold(
                onSuccess = {
                    seenAssistantMessageIds.clear()
                    emitToast("Discussion supprimée.")
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Suppression de la discussion impossible.")
                }
            )
        }
    }

    fun setActiveChatConversation(conversationId: String?) {
        _activeChatConversationId.value = conversationId
        ActiveChatTracker.activeConversationId = conversationId
    }

    fun syncFcmToken() {
        viewModelScope.launch {
            try {
                val messaging = FirebaseMessaging.getInstance()
                val token = messaging.token.await()
                if (token.isNotBlank()) {
                    repository.saveFcmToken(token)
                }
                runCatching { messaging.subscribeToTopic("assistant_all_users").await() }
                if (currentUserId.isNotBlank()) {
                    runCatching { messaging.subscribeToTopic("assistant_user_$currentUserId").await() }
                }
                if (repository.checkIsAdmin()) {
                    runCatching { messaging.subscribeToTopic("assistant_admin_inbox").await() }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Unable to obtain or save FCM token", e)
            }
        }
    }

    fun syncCguAcceptance(cguVersion: Long) {
        if (cguVersion <= 0L) return
        viewModelScope.launch {
            sessionStore.saveAcceptedCguVersion(cguVersion)
            repository.saveUserCguAcceptance(cguVersion)
        }
    }

    override fun onCleared() {
        ActiveChatTracker.activeConversationId = null
        ActiveChatTracker.isAssistantOpen = false
        ActiveChatTracker.activeAdminThreadUserId = null
        super.onCleared()
    }

    fun onNomChange(value: String) {
        _uiState.update {
            it.copy(
                nom = value,
                invalidFields = it.invalidFields - FormFieldKey.NOM,
                loginInvalidFields = it.loginInvalidFields - FormFieldKey.NOM
            )
        }
    }

    fun onVilleChange(value: String) {
        _uiState.update {
            it.copy(
                ville = value,
                invalidFields = it.invalidFields - FormFieldKey.VILLE,
                loginInvalidFields = it.loginInvalidFields - FormFieldKey.VILLE
            )
        }
    }

    fun onWhatsappChange(value: String) {
        _uiState.update { state ->
            if (state.isAccountBound) return@update state
            state.copy(
                whatsapp = value,
                invalidFields = state.invalidFields - FormFieldKey.WHATSAPP,
                loginInvalidFields = state.loginInvalidFields - FormFieldKey.WHATSAPP
            )
        }
    }

    fun onWorkerRelativeNomChange(value: String) {
        _uiState.update {
            it.copy(
                workerRelativeNom = value,
                invalidFields = it.invalidFields - FormFieldKey.NOM
            )
        }
    }

    fun onWorkerRelativeVilleChange(value: String) {
        _uiState.update {
            it.copy(
                workerRelativeVille = value,
                invalidFields = it.invalidFields - FormFieldKey.VILLE
            )
        }
    }

    fun onWorkerRelativeWhatsappChange(value: String) {
        _uiState.update {
            it.copy(
                workerRelativeWhatsapp = value,
                invalidFields = it.invalidFields - FormFieldKey.WHATSAPP
            )
        }
    }

    fun openWorkerFormForSelf(
        alreadyOnlineMsg: String = "",
        pendingMsg: String = ""
    ) {
        val state = _uiState.value
        if (state.isSelfWorkerOnlineConfirmed) {
            if (alreadyOnlineMsg.isNotBlank()) emitToast(alreadyOnlineMsg)
            return
        }
        if (state.isSelfWorkerPendingValidation) {
            if (pendingMsg.isNotBlank()) emitToast(pendingMsg)
            return
        }
        val wasEditingRelative = state.workerListingTarget == WorkerListingTarget.RELATIVE &&
            state.editingProviderId != null
        _uiState.update { current ->
            current.copy(
                workerListingTarget = WorkerListingTarget.SELF,
                isWorkerFormPopupOpen = true,
                invalidFields = emptySet(),
                editingProviderId = if (wasEditingRelative) null else current.editingProviderId,
                domaine = if (wasEditingRelative) "" else current.domaine,
                metier = if (wasEditingRelative) "" else current.metier,
                experience = if (wasEditingRelative) "" else current.experience,
                presentation = if (wasEditingRelative) "" else current.presentation,
                photos = if (wasEditingRelative) emptyList() else current.photos,
                opportunite = if (wasEditingRelative) "" else current.opportunite,
                locationLink = if (wasEditingRelative) "" else current.locationLink,
                socialLink = if (wasEditingRelative) "" else current.socialLink,
                includeWhatsapp = if (wasEditingRelative) false else current.includeWhatsapp,
                relativeWhatsappSource = RelativeWhatsappSource.MY_NUMBER,
                relativeWhatsappCustomNumber = ""
            )
        }
    }

    fun openWorkerFormForRelative() {
        _uiState.update { current ->
            current.copy(
                workerListingTarget = WorkerListingTarget.RELATIVE,
                isWorkerFormPopupOpen = true,
                editingProviderId = null,
                workerRelativeNom = "",
                workerRelativeVille = "",
                workerRelativeWhatsapp = "",
                domaine = "",
                metier = "",
                experience = "",
                dispo = "Temps plein",
                zone = "Abidjan et environs",
                zoneAutre = "",
                presentation = "",
                photos = emptyList(),
                opportunite = "",
                selectedPartnerId = "",
                selectedPartnerName = "",
                selectedPartnerLogo = "",
                locationLink = "",
                socialLink = "",
                includeWhatsapp = false,
                relativeWhatsappSource = RelativeWhatsappSource.MY_NUMBER,
                relativeWhatsappCustomNumber = "",
                invalidFields = emptySet(),
                isValidatedForPayment = false
            )
        }
    }

    fun onWorkerIncludeWhatsappChange(checked: Boolean) {
        _uiState.update { state ->
            state.copy(
                includeWhatsapp = checked,
                invalidFields = if (!checked) state.invalidFields - FormFieldKey.RELATIVE_WHATSAPP else state.invalidFields
            )
        }
    }

    fun onRelativeWhatsappSourceChange(source: RelativeWhatsappSource) {
        _uiState.update { state ->
            state.copy(
                relativeWhatsappSource = source,
                invalidFields = state.invalidFields - FormFieldKey.RELATIVE_WHATSAPP
            )
        }
    }

    fun onRelativeWhatsappCustomNumberChange(value: String) {
        val localDigits = extractIvorianLocalDigits(value)
        _uiState.update { state ->
            state.copy(
                relativeWhatsappSource = RelativeWhatsappSource.RELATIVE_NUMBER,
                relativeWhatsappCustomNumber = localDigits,
                invalidFields = state.invalidFields - FormFieldKey.RELATIVE_WHATSAPP
            )
        }
    }

    fun closeWorkerFormPopup() {
        _uiState.update {
            it.copy(
                isWorkerFormPopupOpen = false,
                invalidFields = emptySet()
            )
        }
    }

    fun onLoginConsentChange(checked: Boolean) {
        _uiState.update {
            it.copy(
                loginConsentChecked = checked,
                loginConsentError = false
            )
        }
    }

    fun onDomaineSelect(value: String) {
        _uiState.update {
            it.copy(domaine = value, invalidFields = it.invalidFields - FormFieldKey.DOMAINE)
        }
    }

    fun onMetierChange(value: String) {
        _uiState.update {
            it.copy(metier = value, invalidFields = it.invalidFields - FormFieldKey.METIER)
        }
    }

    fun onExperienceSelect(value: String) {
        _uiState.update { it.copy(experience = value) }
    }

    fun onDispoSelect(value: String) {
        _uiState.update { it.copy(dispo = value) }
    }

    fun onZoneSelect(value: String, otherTrigger: String) {
        _uiState.update { state ->
            val clearOther = if (value != otherTrigger) {
                state.invalidFields - FormFieldKey.ZONE_AUTRE
            } else {
                state.invalidFields
            }
            state.copy(zone = value, invalidFields = clearOther)
        }
    }

    fun onZoneAutreChange(value: String) {
        _uiState.update {
            it.copy(zoneAutre = value, invalidFields = it.invalidFields - FormFieldKey.ZONE_AUTRE)
        }
    }

    fun onPresentationChange(value: String) {
        _uiState.update {
            it.copy(
                presentation = value,
                invalidFields = it.invalidFields - FormFieldKey.PRESENTATION
            )
        }
    }

    fun onOpportuniteChange(value: String) {
        _uiState.update {
            it.copy(
                opportunite = value,
                invalidFields = it.invalidFields - FormFieldKey.OPPORTUNITE
            )
        }
    }

    fun onLocationLinkChange(value: String) {
        _uiState.update { it.copy(locationLink = value) }
    }

    fun onSocialLinkChange(value: String) {
        _uiState.update { it.copy(socialLink = value) }
    }

    fun onSelectWorkerPartner(
        partner: PartnerPublicProfile,
        excludedPartnerIds: Set<String> = emptySet()
    ) {
        val resolvedPartnerId = partner.partnerId.ifBlank { partner.id }
        val isOwnPartner = (currentUserId.isNotBlank() && partner.ownerUid == currentUserId) ||
            (resolvedPartnerId.isNotBlank() && resolvedPartnerId in excludedPartnerIds)
        if (isOwnPartner || resolvedPartnerId.isBlank()) {
            onClearWorkerPartner()
            return
        }
        _uiState.update {
            it.copy(
                selectedPartnerId = resolvedPartnerId,
                selectedPartnerName = partner.companyName,
                selectedPartnerLogo = partner.logoBase64
            )
        }
    }

    fun onClearWorkerPartner() {
        _uiState.update {
            it.copy(
                selectedPartnerId = "",
                selectedPartnerName = "",
                selectedPartnerLogo = ""
            )
        }
    }

    fun addPickedPhotos(
        context: Context,
        uris: List<Uri>,
        notImageFormat: String,
        tooLargeFormat: String,
        maxPhotosMsg: String
    ) {
        if (uris.isEmpty()) return
        val contentResolver = context.contentResolver
        val currentPhotos = _uiState.value.photos.toMutableList()
        var toastToShow: String? = null

        for (uri in uris) {
            val (name, size) = queryFileMeta(contentResolver, uri)
            val mimeType = contentResolver.getType(uri)
            if (mimeType != null && !mimeType.startsWith("image/")) {
                toastToShow = notImageFormat.format(name)
                continue
            }
            if (size > MAX_PHOTO_BYTES) {
                toastToShow = tooLargeFormat.format(name)
                continue
            }
            if (currentPhotos.size >= MAX_PHOTOS) {
                toastToShow = maxPhotosMsg
                continue
            }
            currentPhotos.add(
                SelectedPhoto(
                    uri = uri,
                    displayName = name,
                    sizeBytes = size
                )
            )
        }

        _uiState.update { state ->
            val updatedInvalid = if (currentPhotos.isNotEmpty()) {
                state.invalidFields - FormFieldKey.PHOTOS
            } else {
                state.invalidFields
            }
            state.copy(photos = currentPhotos, invalidFields = updatedInvalid)
        }

        if (toastToShow != null) {
            emitToast(toastToShow)
        }
    }

    fun removePhoto(index: Int) {
        _uiState.update { state ->
            if (index !in state.photos.indices) return@update state
            val updated = state.photos.toMutableList().apply { removeAt(index) }
            state.copy(photos = updated)
        }
    }

    fun saveUserSelfieFromCameraUri(
        context: Context,
        uri: Uri,
        savedMsg: String,
        errorMsg: String
    ) {
        if (_uiState.value.isSavingProfileAction) return
        _uiState.update { it.copy(isSavingProfileAction = true) }
        viewModelScope.launch {
            val base64 = ImageCompressionHelper.compressUriToBase64(
                context = context.applicationContext,
                uri = uri,
                maxBase64Length = ImageCompressionHelper.PROFILE_MAX_BASE64_LENGTH
            )
            if (base64.isNullOrBlank()) {
                _uiState.update { it.copy(isSavingProfileAction = false) }
                emitToast(errorMsg)
                return@launch
            }
            val state = _uiState.value
            val result = repository.saveUserSelfie(
                nomFallback = state.nom,
                villeFallback = state.ville,
                whatsappFallback = state.whatsapp,
                selfieBase64 = base64
            )
            _uiState.update { current ->
                if (result.isSuccess) {
                    current.copy(
                        selfiePhotoBase64 = base64,
                        isSavingProfileAction = false
                    )
                } else {
                    current.copy(isSavingProfileAction = false)
                }
            }
            result.fold(
                onSuccess = { emitToast(savedMsg) },
                onFailure = { err -> emitToast(err.localizedMessage ?: errorMsg) }
            )
        }
    }

    fun activateSecurityCode(
        pin: String,
        savedMsg: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                securityCodeManager.setSecurityCode(currentUserId, pin)
                _uiState.update {
                    it.copy(
                        isSecurityCodeEnabled = true,
                        isAppUnlocked = true
                    )
                }
                emitToast(savedMsg)
                onResult(true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onResult(false)
            }
        }
    }

    fun unlockWithSecurityCode(
        pin: String,
        wrongMsg: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val valid = securityCodeManager.verifySecurityCode(currentUserId, pin)
                if (valid) {
                    _uiState.update { it.copy(isAppUnlocked = true) }
                    onResult(true)
                } else {
                    emitToast(wrongMsg)
                    onResult(false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emitToast(wrongMsg)
                onResult(false)
            }
        }
    }

    fun verifyCurrentSecurityCode(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val valid = securityCodeManager.verifySecurityCode(currentUserId, pin)
                onResult(valid)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onResult(false)
            }
        }
    }

    fun changeSecurityCodeWithVerification(
        oldPin: String,
        newPin: String,
        changedMsg: String,
        wrongMsg: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val valid = securityCodeManager.verifySecurityCode(currentUserId, oldPin)
                if (valid) {
                    securityCodeManager.setSecurityCode(currentUserId, newPin)
                    _uiState.update {
                        it.copy(
                            isSecurityCodeEnabled = true,
                            isAppUnlocked = true
                        )
                    }
                    emitToast(changedMsg)
                    onResult(true)
                } else {
                    emitToast(wrongMsg)
                    onResult(false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emitToast(wrongMsg)
                onResult(false)
            }
        }
    }

    fun disableSecurityCodeWithVerification(
        pin: String,
        disabledMsg: String,
        wrongMsg: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val valid = securityCodeManager.verifySecurityCode(currentUserId, pin)
                if (valid) {
                    securityCodeManager.clearSecurityCode(currentUserId)
                    _uiState.update {
                        it.copy(
                            isSecurityCodeEnabled = false,
                            isAppUnlocked = true
                        )
                    }
                    emitToast(disabledMsg)
                    onResult(true)
                } else {
                    emitToast(wrongMsg)
                    onResult(false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emitToast(wrongMsg)
                onResult(false)
            }
        }
    }

    fun saveIdentityVerification(
        docTypes: Set<String>,
        rectoBase64: String,
        versoBase64: String,
        termsAccepted: Boolean,
        savedMsg: String
    ) {
        val state = _uiState.value
        if (state.isSavingProfileAction) return
        val singleDocTypes = docTypes.take(1).toSet()
        _uiState.update { it.copy(isSavingProfileAction = true) }
        viewModelScope.launch {
            val result = repository.saveIdentityVerification(
                nomFallback = state.nom,
                villeFallback = state.ville,
                whatsappFallback = state.whatsapp,
                docTypes = singleDocTypes.toList(),
                rectoBase64 = rectoBase64,
                versoBase64 = versoBase64,
                termsAccepted = termsAccepted
            )
            _uiState.update { current ->
                if (result.isSuccess) {
                    current.copy(
                        idDocTypes = singleDocTypes,
                        idRectoBase64 = rectoBase64,
                        idVersoBase64 = versoBase64,
                        idTermsAccepted = termsAccepted,
                        idVerified = false,
                        idStatus = RelationRepository.ID_STATUS_PENDING_VALIDATION,
                        idRejectionReason = "",
                        isSavingProfileAction = false
                    )
                } else {
                    current.copy(isSavingProfileAction = false)
                }
            }
            result.fold(
                onSuccess = {
                    _events.send(UiEvent.ShowToast(savedMsg))
                    _events.send(UiEvent.IdentityVerificationSaved)
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Erreur lors de l'enregistrement.")
                }
            )
        }
    }

    fun validateAndSubmit(
        otherZoneTrigger: String,
        fillRequiredToast: String,
        selfLockedToast: String = ""
    ) {
        val state = _uiState.value
        if (state.workerListingTarget == WorkerListingTarget.SELF &&
            state.isSelfWorkerLockedForNewSubmission &&
            state.editingProviderId.isNullOrBlank()
        ) {
            if (selfLockedToast.isNotBlank()) {
                emitToast(selfLockedToast)
            }
            return
        }

        val invalid = linkedSetOf<FormFieldKey>()

        if (state.activeWorkerNom.trim().length < 3) invalid.add(FormFieldKey.NOM)
        if (state.activeWorkerVille.trim().length < 2) invalid.add(FormFieldKey.VILLE)
        if (state.activeWorkerWhatsapp.count { it.isDigit() } < 8) invalid.add(FormFieldKey.WHATSAPP)
        if (state.domaine.isBlank()) invalid.add(FormFieldKey.DOMAINE)
        if (state.metier.trim().length < 3) invalid.add(FormFieldKey.METIER)
        if (state.zone == otherZoneTrigger && state.zoneAutre.trim().length < 2) {
            invalid.add(FormFieldKey.ZONE_AUTRE)
        }
        if (state.presentation.trim().length < 5) invalid.add(FormFieldKey.PRESENTATION)
        if (state.photos.isEmpty()) invalid.add(FormFieldKey.PHOTOS)
        if (state.workerListingTarget == WorkerListingTarget.RELATIVE && state.includeWhatsapp) {
            val isValidRelativeWhatsappChoice = when (state.relativeWhatsappSource) {
                RelativeWhatsappSource.MY_NUMBER -> state.whatsapp.count { it.isDigit() } >= 8
                RelativeWhatsappSource.RELATIVE_NUMBER -> extractIvorianLocalDigits(state.relativeWhatsappCustomNumber).length >= 8
            }
            if (!isValidRelativeWhatsappChoice) {
                invalid.add(FormFieldKey.RELATIVE_WHATSAPP)
            }
        }

        if (invalid.isNotEmpty()) {
            _uiState.update { it.copy(invalidFields = invalid) }
            val firstBad = invalid.first()
            viewModelScope.launch {
                _events.send(UiEvent.ScrollToInvalidField(firstBad))
                _events.send(UiEvent.ShowToast(fillRequiredToast))
            }
            return
        }

        _uiState.update {
            it.copy(
                invalidFields = emptySet(),
                pendingPrePaymentConfirmationFlow = PaymentFlowType.WORKER_PROFILE
            )
        }
    }

    fun dismissPrePaymentConfirmation() {
        _uiState.update {
            it.copy(pendingPrePaymentConfirmationFlow = null)
        }
    }

    fun confirmPrePaymentAndProceed() {
        val state = _uiState.value
        when (state.pendingPrePaymentConfirmationFlow) {
            PaymentFlowType.WORKER_PROFILE -> {
                _uiState.update {
                    it.copy(
                        pendingPrePaymentConfirmationFlow = null,
                        invalidFields = emptySet(),
                        isValidatedForPayment = true,
                        isWorkerFormPopupOpen = false,
                        activePaymentFlow = PaymentFlowType.WORKER_PROFILE
                    )
                }
                viewModelScope.launch {
                    if (state.workerListingTarget == WorkerListingTarget.SELF) {
                        sessionStore.saveProfile(
                            nom = state.nom.trim(),
                            ville = state.ville.trim(),
                            whatsapp = state.whatsapp.trim()
                        )
                        repository.saveUserProfile(
                            nom = state.nom.trim(),
                            ville = state.ville.trim(),
                            whatsapp = state.whatsapp.trim()
                        )
                    }
                    _events.send(UiEvent.NavigateToPaiement)
                }
            }
            PaymentFlowType.BOUTIQUE_LISTING -> {
                _uiState.update {
                    it.copy(
                        pendingPrePaymentConfirmationFlow = null,
                        activePaymentFlow = PaymentFlowType.BOUTIQUE_LISTING,
                        boutiqueForm = it.boutiqueForm.copy(
                            invalidFields = emptySet(),
                            isValidatedForPayment = true
                        )
                    )
                }
                viewModelScope.launch {
                    _events.send(UiEvent.NavigateToPaiement)
                }
            }
            PaymentFlowType.PROFESSIONAL_STUDY -> {
                _uiState.update {
                    it.copy(
                        pendingPrePaymentConfirmationFlow = null,
                        activePaymentFlow = PaymentFlowType.PROFESSIONAL_STUDY,
                        professionalStudyForm = it.professionalStudyForm.copy(
                            invalidFields = emptySet(),
                            isValidatedForPayment = true
                        )
                    )
                }
                viewModelScope.launch {
                    _events.send(UiEvent.NavigateToPaiement)
                }
            }
            else -> {
                _uiState.update { it.copy(pendingPrePaymentConfirmationFlow = null) }
            }
        }
    }

    fun onBoutiqueSelectorChange(category: BoutiqueCategory) {
        _uiState.update { state ->
            state.copy(
                boutiqueForm = state.boutiqueForm.copy(selectedSelectorCategory = category)
            )
        }
    }

    fun proceedToSelectedBoutiqueForm(selectTypeToast: String) {
        val selected = _uiState.value.boutiqueForm.selectedSelectorCategory
        if (selected == null) {
            emitToast(selectTypeToast)
            return
        }
        openBoutiqueCategoryFormDirect(selected)
    }

    fun openBoutiqueCategoryFormDirect(category: BoutiqueCategory) {
        _uiState.update { state ->
            state.copy(
                boutiqueForm = BoutiqueFormState(
                    selectedSelectorCategory = category,
                    activeCategory = category
                )
            )
        }
        viewModelScope.launch {
            _events.send(UiEvent.NavigateToBoutiqueForm)
        }
    }

    fun onBoutiqueTitleChange(value: String) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            state.copy(
                boutiqueForm = form.copy(
                    title = value,
                    invalidFields = form.invalidFields - BoutiqueFieldKey.TITLE
                )
            )
        }
    }

    fun onBoutiquePriceChange(value: String) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            state.copy(
                boutiqueForm = form.copy(
                    priceText = value,
                    invalidFields = form.invalidFields - BoutiqueFieldKey.PRICE
                )
            )
        }
    }

    fun onBoutiquePropertyTypeSelect(value: String) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            state.copy(
                boutiqueForm = form.copy(
                    propertyType = value,
                    invalidFields = form.invalidFields - BoutiqueFieldKey.PROPERTY_TYPE
                )
            )
        }
    }

    fun onBoutiqueTransactionModeSelect(mode: ImmobilierTransactionMode) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            state.copy(
                boutiqueForm = form.copy(
                    transactionMode = mode,
                    invalidFields = form.invalidFields - BoutiqueFieldKey.TRANSACTION_MODE
                )
            )
        }
    }

    fun onBoutiqueLocationChange(value: String) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            state.copy(
                boutiqueForm = form.copy(
                    location = value,
                    invalidFields = form.invalidFields - BoutiqueFieldKey.LOCATION
                )
            )
        }
    }

    fun onBoutiqueDescriptionChange(value: String) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            state.copy(
                boutiqueForm = form.copy(
                    description = value,
                    invalidFields = form.invalidFields - BoutiqueFieldKey.DESCRIPTION
                )
            )
        }
    }

    fun onBoutiqueHasPassageChange(checked: Boolean) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            val updatedInvalid = if (!checked) {
                form.invalidFields - BoutiqueFieldKey.PASSAGE_PRICE
            } else {
                form.invalidFields
            }
            state.copy(
                boutiqueForm = form.copy(
                    hasPassage = checked,
                    invalidFields = updatedInvalid
                )
            )
        }
    }

    fun onBoutiquePassagePriceChange(value: String) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            state.copy(
                boutiqueForm = form.copy(
                    passagePrice = value,
                    invalidFields = form.invalidFields - BoutiqueFieldKey.PASSAGE_PRICE
                )
            )
        }
    }

    fun onBoutiqueHasJourneeChange(checked: Boolean) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            val updatedInvalid = if (!checked) {
                form.invalidFields - BoutiqueFieldKey.JOURNEE_PRICE
            } else {
                form.invalidFields
            }
            state.copy(
                boutiqueForm = form.copy(
                    hasJournee = checked,
                    invalidFields = updatedInvalid
                )
            )
        }
    }

    fun onBoutiqueJourneePriceChange(value: String) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            state.copy(
                boutiqueForm = form.copy(
                    journeePrice = value,
                    invalidFields = form.invalidFields - BoutiqueFieldKey.JOURNEE_PRICE
                )
            )
        }
    }

    fun onBoutiqueServicesInfoChange(value: String) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            state.copy(
                boutiqueForm = form.copy(
                    servicesInfo = value,
                    invalidFields = form.invalidFields - BoutiqueFieldKey.SERVICES_INFO
                )
            )
        }
    }

    fun onBoutiqueIncludeWhatsappChange(checked: Boolean) {
        _uiState.update { state ->
            state.copy(
                boutiqueForm = state.boutiqueForm.copy(includeWhatsapp = checked)
            )
        }
    }

    fun onBoutiqueLocationLinkChange(value: String) {
        _uiState.update { state ->
            state.copy(
                boutiqueForm = state.boutiqueForm.copy(locationLink = value)
            )
        }
    }

    fun onBoutiqueSocialLinkChange(value: String) {
        _uiState.update { state ->
            state.copy(
                boutiqueForm = state.boutiqueForm.copy(socialLink = value)
            )
        }
    }

    fun onSelectBoutiquePartner(
        partner: PartnerPublicProfile,
        excludedPartnerIds: Set<String> = emptySet()
    ) {
        val resolvedPartnerId = partner.partnerId.ifBlank { partner.id }
        val isOwnPartner = (currentUserId.isNotBlank() && partner.ownerUid == currentUserId) ||
            (resolvedPartnerId.isNotBlank() && resolvedPartnerId in excludedPartnerIds)
        if (isOwnPartner || resolvedPartnerId.isBlank()) {
            onClearBoutiquePartner()
            return
        }
        _uiState.update { state ->
            state.copy(
                boutiqueForm = state.boutiqueForm.copy(
                    selectedPartnerId = resolvedPartnerId,
                    selectedPartnerName = partner.companyName,
                    selectedPartnerLogo = partner.logoBase64
                )
            )
        }
    }

    fun onClearBoutiquePartner() {
        _uiState.update { state ->
            state.copy(
                boutiqueForm = state.boutiqueForm.copy(
                    selectedPartnerId = "",
                    selectedPartnerName = "",
                    selectedPartnerLogo = ""
                )
            )
        }
    }

    fun addBoutiquePickedPhotos(
        context: Context,
        uris: List<Uri>,
        notImageFormat: String,
        tooLargeFormat: String,
        maxPhotosFormat: String
    ) {
        if (uris.isEmpty()) return
        val contentResolver = context.contentResolver
        val activeForm = _uiState.value.boutiqueForm
        val maxAllowed = activeForm.activeCategory.maxPhotos
        val currentPhotos = activeForm.photos.toMutableList()
        var toastToShow: String? = null

        for (uri in uris) {
            val (name, size) = queryFileMeta(contentResolver, uri)
            val mimeType = contentResolver.getType(uri)
            if (mimeType != null && !mimeType.startsWith("image/")) {
                toastToShow = notImageFormat.format(name)
                continue
            }
            if (size > MAX_PHOTO_BYTES) {
                toastToShow = tooLargeFormat.format(name)
                continue
            }
            if (currentPhotos.size >= maxAllowed) {
                toastToShow = maxPhotosFormat.format(maxAllowed)
                continue
            }
            currentPhotos.add(
                SelectedPhoto(
                    uri = uri,
                    displayName = name,
                    sizeBytes = size
                )
            )
        }

        _uiState.update { state ->
            val form = state.boutiqueForm
            val updatedInvalid = if (currentPhotos.isNotEmpty()) {
                form.invalidFields - BoutiqueFieldKey.PHOTOS
            } else {
                form.invalidFields
            }
            state.copy(
                boutiqueForm = form.copy(
                    photos = currentPhotos,
                    invalidFields = updatedInvalid
                )
            )
        }

        if (toastToShow != null) {
            emitToast(toastToShow)
        }
    }

    fun removeBoutiquePhoto(index: Int) {
        _uiState.update { state ->
            val form = state.boutiqueForm
            if (index !in form.photos.indices) return@update state
            val updated = form.photos.toMutableList().apply { removeAt(index) }
            state.copy(boutiqueForm = form.copy(photos = updated))
        }
    }

    fun validateAndSubmitBoutiqueForPayment(
        fillRequiredToast: String,
        missingPhoneToast: String
    ) {
        val state = _uiState.value
        val form = state.boutiqueForm
        val invalid = linkedSetOf<BoutiqueFieldKey>()

        if (form.activeCategory == BoutiqueCategory.IMMOBILIER) {
            if (form.propertyType.isBlank()) invalid.add(BoutiqueFieldKey.PROPERTY_TYPE)
            if (form.location.trim().length < 2) invalid.add(BoutiqueFieldKey.LOCATION)
        }
        if (form.activeCategory == BoutiqueCategory.RESIDENCE || form.activeCategory == BoutiqueCategory.HOTEL) {
            if (form.location.trim().length < 2) invalid.add(BoutiqueFieldKey.LOCATION)
            if (form.hasPassage && form.passagePrice.trim().length < 2) {
                invalid.add(BoutiqueFieldKey.PASSAGE_PRICE)
            }
            if (form.hasJournee && form.journeePrice.trim().length < 2) {
                invalid.add(BoutiqueFieldKey.JOURNEE_PRICE)
            }
        }
        if (form.activeCategory == BoutiqueCategory.HOTEL) {
            if (form.servicesInfo.trim().length < 3) invalid.add(BoutiqueFieldKey.SERVICES_INFO)
        }
        if (form.title.trim().length < 3) invalid.add(BoutiqueFieldKey.TITLE)
        val isPriceRequired = form.activeCategory == BoutiqueCategory.LOCATION ||
            form.activeCategory == BoutiqueCategory.VENTE ||
            form.activeCategory == BoutiqueCategory.IMMOBILIER ||
            form.activeCategory == BoutiqueCategory.RESTAURANT
        if (isPriceRequired && form.priceText.trim().length < 2) {
            invalid.add(BoutiqueFieldKey.PRICE)
        }
        if (form.description.trim().length < 5) invalid.add(BoutiqueFieldKey.DESCRIPTION)
        if (form.photos.isEmpty()) invalid.add(BoutiqueFieldKey.PHOTOS)

        if (invalid.isNotEmpty()) {
            _uiState.update {
                it.copy(boutiqueForm = form.copy(invalidFields = invalid))
            }
            emitToast(fillRequiredToast)
            return
        }

        if (state.whatsapp.count { it.isDigit() } < 8) {
            emitToast(missingPhoneToast)
            return
        }

        _uiState.update {
            it.copy(
                pendingPrePaymentConfirmationFlow = PaymentFlowType.BOUTIQUE_LISTING,
                boutiqueForm = form.copy(
                    invalidFields = emptySet()
                )
            )
        }
    }

    fun submitLogin(
        fillRequiredToast: String,
        phoneRequiredToast: String,
        consentRequiredToast: String,
        gmailTakenToast: String,
        phoneTakenToast: String
    ) {
        val state = _uiState.value
        if (state.isSavingProfileAction) return
        val invalid = linkedSetOf<FormFieldKey>()

        val cleanNom = state.nom.trim()
        val cleanVille = state.ville.trim()
        val cleanWhatsapp = state.whatsapp.trim()
        val phoneNorm = RelationRepository.normalizePhoneNumber(cleanWhatsapp)

        if (cleanNom.length < 3) invalid.add(FormFieldKey.NOM)
        if (cleanVille.length < 2) invalid.add(FormFieldKey.VILLE)
        if (phoneNorm.length !in 8..15) invalid.add(FormFieldKey.WHATSAPP)

        if (invalid.isNotEmpty()) {
            _uiState.update { it.copy(loginInvalidFields = invalid) }
            val toast = if (invalid == setOf(FormFieldKey.WHATSAPP)) phoneRequiredToast else fillRequiredToast
            emitToast(toast)
            return
        }

        if (!state.loginConsentChecked) {
            _uiState.update { it.copy(loginConsentError = true) }
            emitToast(consentRequiredToast)
            return
        }

        if (state.isAccountBound) {
            _uiState.update {
                it.copy(
                    nom = cleanNom,
                    ville = cleanVille,
                    loginInvalidFields = emptySet(),
                    loginConsentError = false,
                    invalidFields = it.invalidFields - setOf(
                        FormFieldKey.NOM,
                        FormFieldKey.VILLE,
                        FormFieldKey.WHATSAPP
                    )
                )
            }
            viewModelScope.launch {
                sessionStore.saveProfile(
                    nom = cleanNom,
                    ville = cleanVille,
                    whatsapp = state.whatsapp
                )
                repository.saveUserProfile(
                    nom = cleanNom,
                    ville = cleanVille,
                    whatsapp = state.whatsapp
                )
                _events.send(UiEvent.NavigateToHome)
            }
            return
        }

        _uiState.update {
            it.copy(
                isSavingProfileAction = true,
                loginInvalidFields = emptySet(),
                loginConsentError = false
            )
        }
        viewModelScope.launch {
            val acceptedCguVersion = sessionStore.loadAcceptedCguVersion()
            val result = repository.verifyOrBindAccount(
                nomInput = cleanNom,
                villeInput = cleanVille,
                phoneInput = cleanWhatsapp,
                allowReconnectOnlyWhenFieldsEmpty = false,
                acceptedCguVersion = acceptedCguVersion
            )
            when (result) {
                is AccountBindingResult.Success -> {
                    val saved = result.profile
                    val boundNom = saved.nom.ifBlank { cleanNom }
                    val boundVille = saved.ville.ifBlank { cleanVille }
                    val boundPhone = saved.whatsapp.ifBlank { cleanWhatsapp }
                    sessionStore.saveProfile(
                        nom = boundNom,
                        ville = boundVille,
                        whatsapp = boundPhone
                    )
                    _uiState.update {
                        it.copy(
                            nom = boundNom,
                            ville = boundVille,
                            whatsapp = boundPhone,
                            isAccountBound = true,
                            isSavingProfileAction = false,
                            loginInvalidFields = emptySet(),
                            loginConsentError = false,
                            invalidFields = it.invalidFields - setOf(
                                FormFieldKey.NOM,
                                FormFieldKey.VILLE,
                                FormFieldKey.WHATSAPP
                            )
                        )
                    }
                    _events.send(UiEvent.NavigateToHome)
                }
                AccountBindingResult.EmailAlreadyBoundToDifferentPhone -> {
                    _uiState.update {
                        it.copy(
                            isSavingProfileAction = false,
                            loginInvalidFields = setOf(FormFieldKey.WHATSAPP)
                        )
                    }
                    emitToast(gmailTakenToast)
                }
                AccountBindingResult.PhoneAlreadyBoundToDifferentEmail -> {
                    _uiState.update {
                        it.copy(
                            isSavingProfileAction = false,
                            loginInvalidFields = setOf(FormFieldKey.WHATSAPP)
                        )
                    }
                    emitToast(phoneTakenToast)
                }
                AccountBindingResult.NeedsRegistrationInfo -> {
                    _uiState.update {
                        it.copy(
                            isSavingProfileAction = false,
                            loginInvalidFields = setOf(FormFieldKey.NOM, FormFieldKey.VILLE, FormFieldKey.WHATSAPP)
                        )
                    }
                    emitToast(fillRequiredToast)
                }
                is AccountBindingResult.Error -> {
                    _uiState.update { it.copy(isSavingProfileAction = false) }
                    emitToast(result.message)
                }
            }
        }
    }

    fun confirmPaymentAndPublish(
        otherZoneTrigger: String,
        compressPhotos: suspend (List<SelectedPhoto>) -> List<String>,
        publishSuccessMsg: String,
        publishErrorFormat: String
    ) {
        val state = _uiState.value
        if (state.isPublishing) return

        val resolvedZone = if (state.zone == otherZoneTrigger) {
            state.zoneAutre.trim().ifBlank { state.zone }
        } else {
            state.zone
        }
        val targetType = if (state.workerListingTarget == WorkerListingTarget.RELATIVE) {
            WorkerProviderTargetType.RELATIVE
        } else {
            WorkerProviderTargetType.SELF
        }
        val resolvedNom = state.activeWorkerNom.trim()
        val resolvedVille = state.activeWorkerVille.trim()
        val resolvedContactPhone = state.activeWorkerWhatsapp.trim()
        val resolvedWhatsappAndCallPhone = state.resolvedWorkerWhatsappAndCallPhone
        val showWhatsapp = state.includeWhatsapp
        val resolvedWhatsappNumber = if (showWhatsapp) resolvedWhatsappAndCallPhone else ""
        val resolvedWhatsappSource = if (showWhatsapp) {
            if (targetType == WorkerProviderTargetType.RELATIVE) {
                state.relativeWhatsappSource.name
            } else {
                RelativeWhatsappSource.MY_NUMBER.name
            }
        } else {
            ""
        }
        val totalFee = state.workerFeeCfa

        _uiState.update { it.copy(isPublishing = true) }
        viewModelScope.launch {
            try {
                val compressedPhotos = withContext(Dispatchers.IO) {
                    compressPhotos(state.photos)
                }
                if (compressedPhotos.isEmpty()) {
                    _uiState.update { it.copy(isPublishing = false) }
                    _events.send(
                        UiEvent.ShowToast(
                            publishErrorFormat.format("Impossible de préparer les photos sélectionnées.")
                        )
                    )
                    return@launch
                }

                val result = repository.publishProvider(
                    nom = resolvedNom,
                    ville = resolvedVille,
                    domaine = state.domaine.trim(),
                    metier = state.metier.trim(),
                    experience = state.experience.trim(),
                    dispo = state.dispo.trim(),
                    zone = resolvedZone,
                    presentation = state.presentation.trim(),
                    opportunite = state.opportunite.trim(),
                    photoDataList = compressedPhotos,
                    associatedPartnerId = state.selectedPartnerId,
                    associatedPartnerName = state.selectedPartnerName,
                    associatedPartnerLogo = state.selectedPartnerLogo,
                    locationLink = state.locationLink,
                    socialLink = state.socialLink,
                    existingProviderId = state.editingProviderId,
                    targetType = targetType,
                    contactPhone = resolvedContactPhone,
                    ownerPhone = resolvedWhatsappAndCallPhone,
                    whatsappNumber = resolvedWhatsappNumber,
                    whatsappSource = resolvedWhatsappSource,
                    showWhatsapp = showWhatsapp
                )

                _uiState.update { current ->
                    if (result.isSuccess) {
                        val isRelative = targetType == WorkerProviderTargetType.RELATIVE
                        current.copy(
                            isPublishing = false,
                            isValidatedForPayment = false,
                            isWorkerFormPopupOpen = false,
                            editingProviderId = null,
                            workerRelativeNom = "",
                            workerRelativeVille = "",
                            workerRelativeWhatsapp = "",
                            domaine = if (isRelative) "" else current.domaine,
                            metier = if (isRelative) "" else current.metier,
                            zoneAutre = if (isRelative) "" else current.zoneAutre,
                            presentation = if (isRelative) "" else current.presentation,
                            photos = if (isRelative) emptyList() else current.photos,
                            opportunite = if (isRelative) "" else current.opportunite,
                            selectedPartnerId = "",
                            selectedPartnerName = "",
                            selectedPartnerLogo = "",
                            locationLink = "",
                            socialLink = "",
                            includeWhatsapp = false,
                            relativeWhatsappSource = RelativeWhatsappSource.MY_NUMBER,
                            relativeWhatsappCustomNumber = ""
                        )
                    } else {
                        current.copy(isPublishing = false)
                    }
                }
                result.fold(
                    onSuccess = {
                        _events.send(UiEvent.ShowToast(publishSuccessMsg))
                        _events.send(UiEvent.PublishSucceededAndOpenWave(totalFee))
                    },
                    onFailure = { error ->
                        _events.send(
                            UiEvent.ShowToast(
                                publishErrorFormat.format(error.localizedMessage ?: "Réessayez.")
                            )
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isPublishing = false) }
                _events.send(
                    UiEvent.ShowToast(
                        publishErrorFormat.format(e.localizedMessage ?: "Erreur inattendue.")
                    )
                )
            }
        }
    }

    fun confirmWalletPaymentAndPublish(
        walletPartnerId: String,
        otherZoneTrigger: String,
        compressPhotos: suspend (List<SelectedPhoto>) -> List<String>,
        publishSuccessMsg: String,
        publishErrorFormat: String
    ) {
        val state = _uiState.value
        if (state.isPublishing) return

        val resolvedZone = if (state.zone == otherZoneTrigger) {
            state.zoneAutre.trim().ifBlank { state.zone }
        } else {
            state.zone
        }
        val targetType = if (state.workerListingTarget == WorkerListingTarget.RELATIVE) {
            WorkerProviderTargetType.RELATIVE
        } else {
            WorkerProviderTargetType.SELF
        }
        val resolvedNom = state.activeWorkerNom.trim()
        val resolvedVille = state.activeWorkerVille.trim()
        val resolvedContactPhone = state.activeWorkerWhatsapp.trim()
        val resolvedWhatsappAndCallPhone = state.resolvedWorkerWhatsappAndCallPhone
        val showWhatsapp = state.includeWhatsapp
        val resolvedWhatsappNumber = if (showWhatsapp) resolvedWhatsappAndCallPhone else ""
        val resolvedWhatsappSource = if (showWhatsapp) {
            if (targetType == WorkerProviderTargetType.RELATIVE) {
                state.relativeWhatsappSource.name
            } else {
                RelativeWhatsappSource.MY_NUMBER.name
            }
        } else {
            ""
        }

        _uiState.update { it.copy(isPublishing = true) }
        viewModelScope.launch {
            try {
                val compressedPhotos = withContext(Dispatchers.IO) {
                    compressPhotos(state.photos)
                }
                if (compressedPhotos.isEmpty()) {
                    _uiState.update { it.copy(isPublishing = false) }
                    _events.send(
                        UiEvent.ShowToast(
                            publishErrorFormat.format("Impossible de préparer les photos sélectionnées.")
                        )
                    )
                    return@launch
                }

                val result = repository.publishProviderWithWallet(
                    walletPartnerId = walletPartnerId,
                    nom = resolvedNom,
                    ville = resolvedVille,
                    domaine = state.domaine.trim(),
                    metier = state.metier.trim(),
                    experience = state.experience.trim(),
                    dispo = state.dispo.trim(),
                    zone = resolvedZone,
                    presentation = state.presentation.trim(),
                    opportunite = state.opportunite.trim(),
                    photoDataList = compressedPhotos,
                    associatedPartnerId = state.selectedPartnerId,
                    associatedPartnerName = state.selectedPartnerName,
                    associatedPartnerLogo = state.selectedPartnerLogo,
                    locationLink = state.locationLink,
                    socialLink = state.socialLink,
                    existingProviderId = state.editingProviderId,
                    targetType = targetType,
                    contactPhone = resolvedContactPhone,
                    ownerPhone = resolvedWhatsappAndCallPhone,
                    whatsappNumber = resolvedWhatsappNumber,
                    whatsappSource = resolvedWhatsappSource,
                    showWhatsapp = showWhatsapp
                )

                _uiState.update { current ->
                    if (result.isSuccess) {
                        val isRelative = targetType == WorkerProviderTargetType.RELATIVE
                        current.copy(
                            isPublishing = false,
                            isValidatedForPayment = false,
                            isWorkerFormPopupOpen = false,
                            editingProviderId = null,
                            workerRelativeNom = "",
                            workerRelativeVille = "",
                            workerRelativeWhatsapp = "",
                            domaine = if (isRelative) "" else current.domaine,
                            metier = if (isRelative) "" else current.metier,
                            zoneAutre = if (isRelative) "" else current.zoneAutre,
                            presentation = if (isRelative) "" else current.presentation,
                            photos = if (isRelative) emptyList() else current.photos,
                            opportunite = if (isRelative) "" else current.opportunite,
                            selectedPartnerId = "",
                            selectedPartnerName = "",
                            selectedPartnerLogo = "",
                            locationLink = "",
                            socialLink = "",
                            includeWhatsapp = false,
                            relativeWhatsappSource = RelativeWhatsappSource.MY_NUMBER,
                            relativeWhatsappCustomNumber = ""
                        )
                    } else {
                        current.copy(isPublishing = false)
                    }
                }
                result.fold(
                    onSuccess = {
                        _events.send(UiEvent.ShowToast(publishSuccessMsg))
                        _events.send(UiEvent.WalletPublishSucceeded)
                    },
                    onFailure = { error ->
                        if (error is InsufficientWalletBalanceException) {
                            _events.send(
                                UiEvent.InsufficientWalletBalance(
                                    availableCfa = error.availableCfa,
                                    requiredCfa = error.requiredCfa
                                )
                            )
                        } else {
                            _events.send(
                                UiEvent.ShowToast(
                                    publishErrorFormat.format(error.localizedMessage ?: "Réessayez.")
                                )
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isPublishing = false) }
                _events.send(
                    UiEvent.ShowToast(
                        publishErrorFormat.format(e.localizedMessage ?: "Erreur inattendue.")
                    )
                )
            }
        }
    }

    fun startEditRefusedProvider(
        context: Context,
        provider: ServiceProvider,
        zoneOptions: List<String>,
        otherZoneTrigger: String,
        excludedPartnerIds: Set<String> = emptySet(),
        onReadyToEdit: () -> Unit
    ) {
        viewModelScope.launch {
            val restored = withContext(Dispatchers.IO) {
                ImageCompressionHelper.writeBase64PhotosToCacheUris(
                    context = context.applicationContext,
                    base64List = provider.photoDataList,
                    prefix = "provider_${provider.id.ifBlank { "draft" }}"
                )
            }.mapIndexed { idx, (uri, size) ->
                SelectedPhoto(
                    uri = uri,
                    displayName = "Photo ${idx + 1}",
                    sizeBytes = size
                )
            }

            val isPresetZone = provider.zone in zoneOptions && provider.zone != otherZoneTrigger
            val keepAssociatedPartner = provider.associatedPartnerId.isNotBlank() &&
                provider.associatedPartnerId !in excludedPartnerIds
            val currentAccountPhoneNorm = RelationRepository.normalizePhoneNumber(_uiState.value.whatsapp)
            val providerPhoneNorm = RelationRepository.normalizePhoneNumber(provider.contactPhone)
            val isRelative = provider.targetType.equals(WorkerProviderTargetType.RELATIVE, ignoreCase = true) ||
                (provider.targetType.isBlank() &&
                    providerPhoneNorm.isNotBlank() &&
                    currentAccountPhoneNorm.isNotBlank() &&
                    providerPhoneNorm != currentAccountPhoneNorm)
            val publishedWhatsappPhone = provider.resolvedWhatsappPhone()
            val publishedWhatsappNorm = RelationRepository.normalizePhoneNumber(publishedWhatsappPhone)
            val useCustomRelativeWhatsapp = isRelative && provider.showWhatsapp && (
                provider.whatsappSource == RelativeWhatsappSource.RELATIVE_NUMBER.name ||
                    (provider.whatsappSource != RelativeWhatsappSource.MY_NUMBER.name &&
                        publishedWhatsappNorm.isNotBlank() &&
                        (currentAccountPhoneNorm.isBlank() || publishedWhatsappNorm != currentAccountPhoneNorm))
                )
            _uiState.update { current ->
                current.copy(
                    editingProviderId = provider.id.ifBlank { null },
                    workerListingTarget = if (isRelative) WorkerListingTarget.RELATIVE else WorkerListingTarget.SELF,
                    isWorkerFormPopupOpen = true,
                    workerRelativeNom = if (isRelative) provider.nom else "",
                    workerRelativeVille = if (isRelative) provider.ville else "",
                    workerRelativeWhatsapp = if (isRelative) provider.contactPhone else "",
                    domaine = provider.domaine,
                    metier = provider.metier,
                    experience = provider.experience.ifBlank { current.experience },
                    dispo = provider.dispo.ifBlank { current.dispo },
                    zone = if (isPresetZone) provider.zone else otherZoneTrigger,
                    zoneAutre = if (isPresetZone) "" else provider.zone,
                    presentation = provider.presentation,
                    opportunite = provider.opportunite,
                    photos = restored,
                    selectedPartnerId = if (keepAssociatedPartner) provider.associatedPartnerId else "",
                    selectedPartnerName = if (keepAssociatedPartner) provider.associatedPartnerName else "",
                    selectedPartnerLogo = if (keepAssociatedPartner) provider.associatedPartnerLogo else "",
                    locationLink = provider.locationLink,
                    socialLink = provider.socialLink,
                    includeWhatsapp = provider.showWhatsapp,
                    relativeWhatsappSource = if (useCustomRelativeWhatsapp) {
                        RelativeWhatsappSource.RELATIVE_NUMBER
                    } else {
                        RelativeWhatsappSource.MY_NUMBER
                    },
                    relativeWhatsappCustomNumber = if (useCustomRelativeWhatsapp) {
                        extractIvorianLocalDigits(publishedWhatsappPhone)
                    } else {
                        ""
                    },
                    invalidFields = emptySet(),
                    isValidatedForPayment = false,
                    activePaymentFlow = PaymentFlowType.WORKER_PROFILE
                )
            }
            onReadyToEdit()
        }
    }

    fun cancelEditingRefusedProvider() {
        _uiState.update {
            it.copy(
                editingProviderId = null,
                isWorkerFormPopupOpen = false,
                isValidatedForPayment = false,
                includeWhatsapp = false,
                relativeWhatsappSource = RelativeWhatsappSource.MY_NUMBER,
                relativeWhatsappCustomNumber = "",
                selectedPartnerId = "",
                selectedPartnerName = "",
                selectedPartnerLogo = "",
                locationLink = "",
                socialLink = ""
            )
        }
    }

    fun toggleMyProviderOnline(provider: ServiceProvider) {
        if (provider.ownerUid != currentUserId || provider.id.isBlank()) return
        viewModelScope.launch {
            val res = repository.setProviderOnlineStatus(provider.id, !provider.isOnline)
            res.onFailure { err ->
                emitToast(err.localizedMessage ?: "Impossible de modifier votre disponibilité.")
            }
        }
    }

    fun deleteMyProvider(
        provider: ServiceProvider,
        deleteSuccessMsg: String,
        deleteErrorFormat: String
    ) {
        if (provider.ownerUid != currentUserId || provider.id.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteProvider(provider.id)
            res.fold(
                onSuccess = {
                    if (_uiState.value.editingProviderId == provider.id) {
                        cancelEditingRefusedProvider()
                    }
                    emitToast(deleteSuccessMsg)
                },
                onFailure = { err ->
                    emitToast(deleteErrorFormat.format(err.localizedMessage ?: "Réessayez."))
                }
            )
        }
    }

    fun updateProviderDescriptions(
        providerId: String,
        presentation: String,
        opportunite: String,
        successMsg: String,
        errorFormat: String,
        onResult: (Boolean) -> Unit
    ) {
        if (providerId.isBlank()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val res = repository.updateProviderDescriptions(
                providerId = providerId,
                presentation = presentation,
                opportunite = opportunite
            )
            res.fold(
                onSuccess = {
                    emitToast(successMsg)
                    onResult(true)
                },
                onFailure = { err ->
                    emitToast(errorFormat.format(err.localizedMessage ?: "Réessayez."))
                    onResult(false)
                }
            )
        }
    }

    fun confirmBoutiquePaymentAndPublish(
        compressPhotos: suspend (List<SelectedPhoto>) -> List<String>,
        publishSuccessMsg: String,
        publishErrorFormat: String
    ) {
        val state = _uiState.value
        val form = state.boutiqueForm
        if (form.isPublishing) return

        val ownerDisplayName = state.nom.trim()
            .ifBlank { initialDisplayName.trim() }
            .ifBlank { "Utilisateur" }
        val totalFee = form.totalFeeCfa

        _uiState.update {
            it.copy(boutiqueForm = form.copy(isPublishing = true))
        }
        viewModelScope.launch {
            try {
                val compressedPhotos = withContext(Dispatchers.IO) {
                    compressPhotos(form.photos)
                }
                if (compressedPhotos.isEmpty()) {
                    _uiState.update {
                        it.copy(boutiqueForm = it.boutiqueForm.copy(isPublishing = false))
                    }
                    _events.send(
                        UiEvent.ShowToast(
                            publishErrorFormat.format("Impossible de préparer les photos sélectionnées.")
                        )
                    )
                    return@launch
                }

                val isImmo = form.activeCategory == BoutiqueCategory.IMMOBILIER
                val isStayCategory = form.activeCategory == BoutiqueCategory.RESIDENCE ||
                    form.activeCategory == BoutiqueCategory.HOTEL
                val hasLocation = isImmo || isStayCategory
                val formattedPassagePrice = if (isStayCategory && form.hasPassage) {
                    formatAmountWithCfa(form.passagePrice).take(80)
                } else {
                    ""
                }
                val formattedJourneePrice = if (isStayCategory && form.hasJournee) {
                    formatAmountWithCfa(form.journeePrice).take(80)
                } else {
                    ""
                }
                val stayFormulaParts = buildList {
                    if (formattedPassagePrice.isNotBlank()) {
                        add("Passage : $formattedPassagePrice")
                    }
                    if (formattedJourneePrice.isNotBlank()) {
                        val label = if (form.activeCategory == BoutiqueCategory.RESIDENCE) {
                            "Nue nuit"
                        } else {
                            "Journée"
                        }
                        add("$label : $formattedJourneePrice")
                    }
                }
                val resolvedPriceText = when (form.activeCategory) {
                    BoutiqueCategory.AFFICHES -> ""
                    BoutiqueCategory.RESIDENCE, BoutiqueCategory.HOTEL -> {
                        stayFormulaParts.joinToString(" · ").take(160)
                    }
                    else -> formatAmountWithCfa(form.priceText).take(160)
                }
                val result = repository.publishBoutiqueListing(
                    category = form.activeCategory,
                    ownerName = ownerDisplayName,
                    title = form.title.trim(),
                    description = form.description.trim(),
                    priceText = resolvedPriceText,
                    propertyType = if (isImmo) form.propertyType.trim() else "",
                    transactionType = if (isImmo) form.transactionMode.firestoreValue else "",
                    location = if (hasLocation) form.location.trim() else "",
                    contactPhone = state.whatsapp.trim(),
                    showWhatsapp = form.includeWhatsapp,
                    photoDataList = compressedPhotos,
                    hasPassage = isStayCategory && form.hasPassage,
                    passagePrice = formattedPassagePrice,
                    hasJournee = isStayCategory && form.hasJournee,
                    journeePrice = formattedJourneePrice,
                    servicesInfo = if (form.activeCategory == BoutiqueCategory.HOTEL) form.servicesInfo.trim() else "",
                    associatedPartnerId = form.selectedPartnerId,
                    associatedPartnerName = form.selectedPartnerName,
                    associatedPartnerLogo = form.selectedPartnerLogo,
                    locationLink = form.locationLink,
                    socialLink = form.socialLink,
                    existingListingId = form.editingListingId
                )

                result.fold(
                    onSuccess = {
                        _uiState.update { current ->
                            current.copy(
                                activePaymentFlow = PaymentFlowType.WORKER_PROFILE,
                                boutiqueForm = BoutiqueFormState(
                                    selectedSelectorCategory = current.boutiqueForm.selectedSelectorCategory,
                                    activeCategory = current.boutiqueForm.activeCategory
                                )
                            )
                        }
                        _events.send(UiEvent.ShowToast(publishSuccessMsg))
                        _events.send(UiEvent.BoutiquePublishSucceededAndOpenWave(totalFee))
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(boutiqueForm = it.boutiqueForm.copy(isPublishing = false))
                        }
                        _events.send(
                            UiEvent.ShowToast(
                                publishErrorFormat.format(error.localizedMessage ?: "Réessayez.")
                            )
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(boutiqueForm = it.boutiqueForm.copy(isPublishing = false))
                }
                _events.send(
                    UiEvent.ShowToast(
                        publishErrorFormat.format(e.localizedMessage ?: "Erreur inattendue.")
                    )
                )
            }
        }
    }

    fun confirmBoutiqueWalletPaymentAndPublish(
        walletPartnerId: String,
        compressPhotos: suspend (List<SelectedPhoto>) -> List<String>,
        publishSuccessMsg: String,
        publishErrorFormat: String
    ) {
        val state = _uiState.value
        val form = state.boutiqueForm
        if (form.isPublishing) return

        val ownerDisplayName = state.nom.trim()
            .ifBlank { initialDisplayName.trim() }
            .ifBlank { "Utilisateur" }

        _uiState.update {
            it.copy(boutiqueForm = form.copy(isPublishing = true))
        }
        viewModelScope.launch {
            try {
                val compressedPhotos = withContext(Dispatchers.IO) {
                    compressPhotos(form.photos)
                }
                if (compressedPhotos.isEmpty()) {
                    _uiState.update {
                        it.copy(boutiqueForm = it.boutiqueForm.copy(isPublishing = false))
                    }
                    _events.send(
                        UiEvent.ShowToast(
                            publishErrorFormat.format("Impossible de préparer les photos sélectionnées.")
                        )
                    )
                    return@launch
                }

                val isImmo = form.activeCategory == BoutiqueCategory.IMMOBILIER
                val isStayCategory = form.activeCategory == BoutiqueCategory.RESIDENCE ||
                    form.activeCategory == BoutiqueCategory.HOTEL
                val hasLocation = isImmo || isStayCategory
                val formattedPassagePrice = if (isStayCategory && form.hasPassage) {
                    formatAmountWithCfa(form.passagePrice).take(80)
                } else {
                    ""
                }
                val formattedJourneePrice = if (isStayCategory && form.hasJournee) {
                    formatAmountWithCfa(form.journeePrice).take(80)
                } else {
                    ""
                }
                val stayFormulaParts = buildList {
                    if (formattedPassagePrice.isNotBlank()) {
                        add("Passage : $formattedPassagePrice")
                    }
                    if (formattedJourneePrice.isNotBlank()) {
                        val label = if (form.activeCategory == BoutiqueCategory.RESIDENCE) {
                            "Nue nuit"
                        } else {
                            "Journée"
                        }
                        add("$label : $formattedJourneePrice")
                    }
                }
                val resolvedPriceText = when (form.activeCategory) {
                    BoutiqueCategory.AFFICHES -> ""
                    BoutiqueCategory.RESIDENCE, BoutiqueCategory.HOTEL -> {
                        stayFormulaParts.joinToString(" · ").take(160)
                    }
                    else -> formatAmountWithCfa(form.priceText).take(160)
                }
                val result = repository.publishBoutiqueListingWithWallet(
                    walletPartnerId = walletPartnerId,
                    category = form.activeCategory,
                    ownerName = ownerDisplayName,
                    title = form.title.trim(),
                    description = form.description.trim(),
                    priceText = resolvedPriceText,
                    propertyType = if (isImmo) form.propertyType.trim() else "",
                    transactionType = if (isImmo) form.transactionMode.firestoreValue else "",
                    location = if (hasLocation) form.location.trim() else "",
                    contactPhone = state.whatsapp.trim(),
                    showWhatsapp = form.includeWhatsapp,
                    photoDataList = compressedPhotos,
                    hasPassage = isStayCategory && form.hasPassage,
                    passagePrice = formattedPassagePrice,
                    hasJournee = isStayCategory && form.hasJournee,
                    journeePrice = formattedJourneePrice,
                    servicesInfo = if (form.activeCategory == BoutiqueCategory.HOTEL) form.servicesInfo.trim() else "",
                    associatedPartnerId = form.selectedPartnerId,
                    associatedPartnerName = form.selectedPartnerName,
                    associatedPartnerLogo = form.selectedPartnerLogo,
                    locationLink = form.locationLink,
                    socialLink = form.socialLink,
                    existingListingId = form.editingListingId
                )

                result.fold(
                    onSuccess = {
                        _uiState.update { current ->
                            current.copy(
                                activePaymentFlow = PaymentFlowType.WORKER_PROFILE,
                                boutiqueForm = BoutiqueFormState(
                                    selectedSelectorCategory = current.boutiqueForm.selectedSelectorCategory,
                                    activeCategory = current.boutiqueForm.activeCategory
                                )
                            )
                        }
                        _events.send(UiEvent.ShowToast(publishSuccessMsg))
                        _events.send(UiEvent.BoutiqueWalletPublishSucceeded)
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(boutiqueForm = it.boutiqueForm.copy(isPublishing = false))
                        }
                        if (error is InsufficientWalletBalanceException) {
                            _events.send(
                                UiEvent.InsufficientWalletBalance(
                                    availableCfa = error.availableCfa,
                                    requiredCfa = error.requiredCfa
                                )
                            )
                        } else {
                            _events.send(
                                UiEvent.ShowToast(
                                    publishErrorFormat.format(error.localizedMessage ?: "Réessayez.")
                                )
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(boutiqueForm = it.boutiqueForm.copy(isPublishing = false))
                }
                _events.send(
                    UiEvent.ShowToast(
                        publishErrorFormat.format(e.localizedMessage ?: "Erreur inattendue.")
                    )
                )
            }
        }
    }

    fun startEditRefusedBoutiqueListing(
        context: Context,
        listing: BoutiqueListing,
        excludedPartnerIds: Set<String> = emptySet(),
        onReadyToEdit: () -> Unit
    ) {
        viewModelScope.launch {
            val cat = BoutiqueCategory.fromFirestore(listing.category)
            val restored = withContext(Dispatchers.IO) {
                ImageCompressionHelper.writeBase64PhotosToCacheUris(
                    context = context.applicationContext,
                    base64List = listing.photoDataList,
                    prefix = "boutique_${listing.id.ifBlank { "draft" }}"
                )
            }.take(cat.maxPhotos).mapIndexed { idx, (uri, size) ->
                SelectedPhoto(
                    uri = uri,
                    displayName = "Photo ${idx + 1}",
                    sizeBytes = size
                )
            }
            val txMode = ImmobilierTransactionMode.fromFirestore(listing.transactionType)
                ?: ImmobilierTransactionMode.A_LOUER
            val keepAssociatedPartner = listing.associatedPartnerId.isNotBlank() &&
                listing.associatedPartnerId !in excludedPartnerIds
            _uiState.update { state ->
                state.copy(
                    boutiqueForm = BoutiqueFormState(
                        editingListingId = listing.id.ifBlank { null },
                        selectedSelectorCategory = cat,
                        activeCategory = cat,
                        title = listing.title,
                        priceText = listing.priceText,
                        hasPassage = listing.hasPassage,
                        passagePrice = listing.passagePrice,
                        hasJournee = listing.hasJournee,
                        journeePrice = listing.journeePrice,
                        propertyType = listing.propertyType,
                        transactionMode = txMode,
                        location = listing.location,
                        description = listing.description,
                        servicesInfo = listing.servicesInfo,
                        photos = restored,
                        includeWhatsapp = listing.showWhatsapp,
                        selectedPartnerId = if (keepAssociatedPartner) listing.associatedPartnerId else "",
                        selectedPartnerName = if (keepAssociatedPartner) listing.associatedPartnerName else "",
                        selectedPartnerLogo = if (keepAssociatedPartner) listing.associatedPartnerLogo else "",
                        locationLink = listing.locationLink,
                        socialLink = listing.socialLink,
                        invalidFields = emptySet(),
                        isValidatedForPayment = false,
                        isPublishing = false
                    )
                )
            }
            onReadyToEdit()
        }
    }

    fun cancelEditingRefusedBoutiqueListing() {
        _uiState.update { state ->
            state.copy(
                boutiqueForm = state.boutiqueForm.copy(
                    editingListingId = null,
                    isValidatedForPayment = false
                )
            )
        }
    }

    fun deleteMyBoutiqueListing(
        listing: BoutiqueListing,
        deleteSuccessMsg: String,
        deleteErrorFormat: String
    ) {
        if (listing.ownerUid != currentUserId || listing.id.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteBoutiqueListing(listing.id)
            res.fold(
                onSuccess = {
                    if (_uiState.value.boutiqueForm.editingListingId == listing.id) {
                        cancelEditingRefusedBoutiqueListing()
                    }
                    emitToast(deleteSuccessMsg)
                },
                onFailure = { err ->
                    emitToast(deleteErrorFormat.format(err.localizedMessage ?: "Réessayez."))
                }
            )
        }
    }

    fun updateBoutiqueListingDescriptions(
        listingId: String,
        category: String,
        description: String,
        servicesInfo: String?,
        successMsg: String,
        errorFormat: String,
        onResult: (Boolean) -> Unit
    ) {
        if (listingId.isBlank()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val res = repository.updateBoutiqueListingDescriptions(
                listingId = listingId,
                category = category,
                description = description,
                servicesInfo = servicesInfo
            )
            res.fold(
                onSuccess = {
                    emitToast(successMsg)
                    onResult(true)
                },
                onFailure = { err ->
                    emitToast(errorFormat.format(err.localizedMessage ?: "Réessayez."))
                    onResult(false)
                }
            )
        }
    }

    fun toggleProfessionalStudyFormExpanded() {
        setProfessionalStudyFormExpanded(!_uiState.value.professionalStudyForm.isExpanded)
    }

    fun setProfessionalStudyFormExpanded(expanded: Boolean) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            val shouldPrefill = expanded && form.editingStudyId == null
            val nextFullName = if (shouldPrefill && form.fullName.isBlank()) state.nom else form.fullName
            val nextCity = if (shouldPrefill && form.city.isBlank()) state.ville else form.city
            val nextPhone = if (shouldPrefill && form.phoneWhatsapp.isBlank()) state.whatsapp else form.phoneWhatsapp
            state.copy(
                professionalStudyForm = form.copy(
                    isExpanded = expanded,
                    fullName = nextFullName,
                    city = nextCity,
                    phoneWhatsapp = nextPhone
                )
            )
        }
    }

    fun onStudyFullNameChange(value: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            state.copy(
                professionalStudyForm = form.copy(
                    fullName = value,
                    invalidFields = form.invalidFields - ProfessionalStudyFieldKey.FULL_NAME
                )
            )
        }
    }

    fun onStudyCityChange(value: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            state.copy(
                professionalStudyForm = form.copy(
                    city = value,
                    invalidFields = form.invalidFields - ProfessionalStudyFieldKey.CITY
                )
            )
        }
    }

    fun onStudyPhoneChange(value: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            state.copy(
                professionalStudyForm = form.copy(
                    phoneWhatsapp = value,
                    invalidFields = form.invalidFields - ProfessionalStudyFieldKey.PHONE_WHATSAPP
                )
            )
        }
    }

    fun onStudyFieldOptionSelected(option: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            val nextCustom = if (option == ProfessionalStudyOptions.OTHER_OPTION) {
                form.studyFieldCustom
            } else {
                ""
            }
            val temp = form.copy(
                studyFieldOption = option,
                studyFieldCustom = nextCustom,
                invalidFields = form.invalidFields - ProfessionalStudyFieldKey.STUDY_FIELD
            )
            state.copy(
                professionalStudyForm = temp.copy(studyField = temp.resolvedStudyField)
            )
        }
    }

    fun onStudyFieldCustomChange(value: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            val temp = form.copy(
                studyFieldOption = ProfessionalStudyOptions.OTHER_OPTION,
                studyFieldCustom = value,
                invalidFields = form.invalidFields - ProfessionalStudyFieldKey.STUDY_FIELD
            )
            state.copy(
                professionalStudyForm = temp.copy(studyField = temp.resolvedStudyField)
            )
        }
    }

    fun onStudyFieldChange(value: String) {
        val (opt, custom) = ProfessionalStudyOptions.parseStoredStudyField(value)
        _uiState.update { state ->
            val form = state.professionalStudyForm
            state.copy(
                professionalStudyForm = form.copy(
                    studyField = value,
                    studyFieldOption = opt,
                    studyFieldCustom = custom,
                    invalidFields = form.invalidFields - ProfessionalStudyFieldKey.STUDY_FIELD
                )
            )
        }
    }

    fun onStudyInstitutionChange(value: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            state.copy(
                professionalStudyForm = form.copy(
                    institution = value,
                    invalidFields = form.invalidFields - ProfessionalStudyFieldKey.INSTITUTION
                )
            )
        }
    }

    fun onStudyEducationLevelOptionSelected(option: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            val nextLevelCustom = if (option == ProfessionalStudyOptions.OTHER_OPTION) {
                form.educationLevelCustom
            } else {
                ""
            }
            val allowedDiplomas = ProfessionalStudyOptions.diplomaOptionsForLevel(option)
            val keepDiploma = form.diplomaOption.isNotBlank() &&
                form.diplomaOption in allowedDiplomas &&
                form.diplomaOption != ProfessionalStudyOptions.OTHER_OPTION
            val nextDiplomaOption = if (keepDiploma) form.diplomaOption else ""
            val nextDiplomaCustom = if (keepDiploma) form.diplomaCustom else ""

            val temp = form.copy(
                educationLevelOption = option,
                educationLevelCustom = nextLevelCustom,
                diplomaOption = nextDiplomaOption,
                diplomaCustom = nextDiplomaCustom,
                invalidFields = form.invalidFields -
                    ProfessionalStudyFieldKey.EDUCATION_LEVEL -
                    ProfessionalStudyFieldKey.DIPLOMA
            )
            state.copy(
                professionalStudyForm = temp.copy(educationLevel = temp.resolvedCombinedEducationLevel)
            )
        }
    }

    fun onStudyEducationLevelCustomChange(value: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            val temp = form.copy(
                educationLevelOption = ProfessionalStudyOptions.OTHER_OPTION,
                educationLevelCustom = value,
                invalidFields = form.invalidFields - ProfessionalStudyFieldKey.EDUCATION_LEVEL
            )
            state.copy(
                professionalStudyForm = temp.copy(educationLevel = temp.resolvedCombinedEducationLevel)
            )
        }
    }

    fun onStudyDiplomaOptionSelected(option: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            val nextCustom = if (option == ProfessionalStudyOptions.OTHER_OPTION) {
                form.diplomaCustom
            } else {
                ""
            }
            val temp = form.copy(
                diplomaOption = option,
                diplomaCustom = nextCustom,
                invalidFields = form.invalidFields - ProfessionalStudyFieldKey.DIPLOMA
            )
            state.copy(
                professionalStudyForm = temp.copy(educationLevel = temp.resolvedCombinedEducationLevel)
            )
        }
    }

    fun onStudyDiplomaCustomChange(value: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            val temp = form.copy(
                diplomaOption = ProfessionalStudyOptions.OTHER_OPTION,
                diplomaCustom = value,
                invalidFields = form.invalidFields - ProfessionalStudyFieldKey.DIPLOMA
            )
            state.copy(
                professionalStudyForm = temp.copy(educationLevel = temp.resolvedCombinedEducationLevel)
            )
        }
    }

    fun onStudyEducationLevelChange(value: String) {
        val parsed = ProfessionalStudyOptions.parseStoredEducationLevel(value)
        _uiState.update { state ->
            val form = state.professionalStudyForm
            state.copy(
                professionalStudyForm = form.copy(
                    educationLevel = value,
                    educationLevelOption = parsed.levelOption,
                    educationLevelCustom = parsed.levelCustom,
                    diplomaOption = parsed.diplomaOption,
                    diplomaCustom = parsed.diplomaCustom,
                    invalidFields = form.invalidFields -
                        ProfessionalStudyFieldKey.EDUCATION_LEVEL -
                        ProfessionalStudyFieldKey.DIPLOMA
                )
            )
        }
    }

    fun onStudySpecialtyChange(value: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            state.copy(
                professionalStudyForm = form.copy(
                    specialty = value,
                    invalidFields = form.invalidFields - ProfessionalStudyFieldKey.SPECIALTY
                )
            )
        }
    }

    fun onStudySkillsChange(value: String) {
        _uiState.update { state ->
            val form = state.professionalStudyForm
            state.copy(
                professionalStudyForm = form.copy(
                    skills = value,
                    invalidFields = form.invalidFields - ProfessionalStudyFieldKey.SKILLS
                )
            )
        }
    }

    fun onStudyExperiencesChange(value: String) {
        _uiState.update { state ->
            state.copy(
                professionalStudyForm = state.professionalStudyForm.copy(experiences = value)
            )
        }
    }

    fun onStudyDescriptionChange(value: String) {
        _uiState.update { state ->
            state.copy(
                professionalStudyForm = state.professionalStudyForm.copy(description = value)
            )
        }
    }

    fun onStudyIncludeWhatsappChange(checked: Boolean) {
        _uiState.update { state ->
            state.copy(
                professionalStudyForm = state.professionalStudyForm.copy(includeWhatsapp = checked)
            )
        }
    }

    fun setProfessionalStudyPhotoFromUri(context: Context, uri: Uri, errorMsg: String) {
        viewModelScope.launch {
            val base64 = ImageCompressionHelper.compressUriToBase64(
                context = context.applicationContext,
                uri = uri,
                maxBase64Length = ImageCompressionHelper.PROFILE_MAX_BASE64_LENGTH
            )
            if (base64.isNullOrBlank()) {
                emitToast(errorMsg)
                return@launch
            }
            _uiState.update { state ->
                state.copy(
                    professionalStudyForm = state.professionalStudyForm.copy(photoBase64 = base64)
                )
            }
        }
    }

    fun clearProfessionalStudyPhoto() {
        _uiState.update { state ->
            state.copy(
                professionalStudyForm = state.professionalStudyForm.copy(photoBase64 = "")
            )
        }
    }

    fun attachProfessionalStudyCv(
        context: Context,
        uri: Uri,
        invalidFormatMsg: String,
        tooLargeMsg: String,
        readErrorMsg: String
    ) {
        if (_uiState.value.professionalStudyForm.isReadingCv) return
        _uiState.update { state ->
            state.copy(professionalStudyForm = state.professionalStudyForm.copy(isReadingCv = true))
        }
        viewModelScope.launch {
            when (val res = CvStorageHelper.readCvAttachmentFromUri(context.applicationContext, uri)) {
                is CvReadResult.Success -> {
                    _uiState.update { state ->
                        val form = state.professionalStudyForm
                        state.copy(
                            professionalStudyForm = form.copy(
                                cvFileName = res.fileName,
                                cvMimeType = res.mimeType,
                                cvDataBase64 = res.base64Data,
                                cvSizeBytes = res.sizeBytes,
                                isReadingCv = false,
                                invalidFields = form.invalidFields - ProfessionalStudyFieldKey.CV
                            )
                        )
                    }
                }
                CvReadResult.InvalidFormat -> {
                    _uiState.update {
                        it.copy(professionalStudyForm = it.professionalStudyForm.copy(isReadingCv = false))
                    }
                    emitToast(invalidFormatMsg)
                }
                CvReadResult.TooLarge -> {
                    _uiState.update {
                        it.copy(professionalStudyForm = it.professionalStudyForm.copy(isReadingCv = false))
                    }
                    emitToast(tooLargeMsg)
                }
                CvReadResult.ReadError -> {
                    _uiState.update {
                        it.copy(professionalStudyForm = it.professionalStudyForm.copy(isReadingCv = false))
                    }
                    emitToast(readErrorMsg)
                }
            }
        }
    }

    fun clearProfessionalStudyCv() {
        _uiState.update { state ->
            state.copy(
                professionalStudyForm = state.professionalStudyForm.copy(
                    cvFileName = "",
                    cvMimeType = "",
                    cvDataBase64 = "",
                    cvSizeBytes = 0L
                )
            )
        }
    }

    fun validateAndSubmitProfessionalStudy(
        fillRequiredToast: String,
        missingCvToast: String
    ) {
        val form = _uiState.value.professionalStudyForm
        val invalid = linkedSetOf<ProfessionalStudyFieldKey>()

        if (form.fullName.trim().length < 2) invalid.add(ProfessionalStudyFieldKey.FULL_NAME)
        if (form.city.trim().length < 2) invalid.add(ProfessionalStudyFieldKey.CITY)
        if (form.phoneWhatsapp.trim().length < 8 || form.phoneWhatsapp.count { it.isDigit() } < 8) {
            invalid.add(ProfessionalStudyFieldKey.PHONE_WHATSAPP)
        }
        val levelValue = form.resolvedEducationLevelOnly
        val hasValidLevel = if (form.educationLevelOption.isNotBlank()) {
            levelValue.length >= 2
        } else {
            form.educationLevel.trim().length >= 2
        }
        if (!hasValidLevel) invalid.add(ProfessionalStudyFieldKey.EDUCATION_LEVEL)

        val diplomaValue = form.resolvedDiplomaOnly
        val hasValidDiploma = if (form.educationLevelOption.isNotBlank() || form.diplomaOption.isNotBlank()) {
            diplomaValue.length >= 2
        } else {
            form.educationLevel.trim().length >= 2
        }
        if (!hasValidDiploma) invalid.add(ProfessionalStudyFieldKey.DIPLOMA)

        if (form.resolvedStudyField.length < 2) invalid.add(ProfessionalStudyFieldKey.STUDY_FIELD)
        if (form.institution.trim().length < 2) invalid.add(ProfessionalStudyFieldKey.INSTITUTION)
        if (form.specialty.trim().length < 2) invalid.add(ProfessionalStudyFieldKey.SPECIALTY)
        if (!form.hasCvAttached) invalid.add(ProfessionalStudyFieldKey.CV)

        if (invalid.isNotEmpty()) {
            _uiState.update { state ->
                state.copy(
                    professionalStudyForm = form.copy(
                        isExpanded = true,
                        invalidFields = invalid
                    )
                )
            }
            emitToast(if (invalid == setOf(ProfessionalStudyFieldKey.CV)) missingCvToast else fillRequiredToast)
            return
        }

        _uiState.update { state ->
            state.copy(
                pendingPrePaymentConfirmationFlow = PaymentFlowType.PROFESSIONAL_STUDY,
                professionalStudyForm = form.copy(invalidFields = emptySet())
            )
        }
    }

    fun confirmProfessionalStudyPaymentAndPublish(
        publishSuccessMsg: String,
        publishErrorFormat: String
    ) {
        val state = _uiState.value
        val form = state.professionalStudyForm
        if (form.isPublishing) return
        val totalFee = form.totalFeeCfa
        val accountOwnerPhone = state.whatsapp.trim()
        val showWhatsapp = form.includeWhatsapp
        _uiState.update {
            it.copy(professionalStudyForm = form.copy(isPublishing = true))
        }
        viewModelScope.launch {
            try {
                val result = repository.publishProfessionalStudy(
                    fullName = form.fullName,
                    city = form.city,
                    phoneWhatsapp = form.phoneWhatsapp,
                    studyField = form.resolvedStudyField,
                    institution = form.institution,
                    educationLevel = form.resolvedCombinedEducationLevel,
                    specialty = form.specialty,
                    skills = form.skills,
                    experiences = form.experiences,
                    description = form.description,
                    photoBase64 = form.photoBase64,
                    cvFileName = form.cvFileName,
                    cvMimeType = form.cvMimeType,
                    cvDataBase64 = form.cvDataBase64,
                    ownerPhone = accountOwnerPhone,
                    showWhatsapp = showWhatsapp,
                    existingStudyId = form.editingStudyId
                )
                result.fold(
                    onSuccess = {
                        _uiState.update { current ->
                            current.copy(
                                activePaymentFlow = PaymentFlowType.WORKER_PROFILE,
                                professionalStudyForm = ProfessionalStudyFormState()
                            )
                        }
                        _events.send(UiEvent.ShowToast(publishSuccessMsg))
                        _events.send(
                            UiEvent.ProfessionalStudyPublishSucceededAndOpenWave(totalFee)
                        )
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(professionalStudyForm = it.professionalStudyForm.copy(isPublishing = false))
                        }
                        _events.send(
                            UiEvent.ShowToast(
                                publishErrorFormat.format(error.localizedMessage ?: "Réessayez.")
                            )
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(professionalStudyForm = it.professionalStudyForm.copy(isPublishing = false))
                }
                _events.send(
                    UiEvent.ShowToast(
                        publishErrorFormat.format(e.localizedMessage ?: "Erreur inattendue.")
                    )
                )
            }
        }
    }

    fun confirmProfessionalStudyWalletPaymentAndPublish(
        walletPartnerId: String,
        publishSuccessMsg: String,
        publishErrorFormat: String
    ) {
        val state = _uiState.value
        val form = state.professionalStudyForm
        if (form.isPublishing) return
        val accountOwnerPhone = state.whatsapp.trim()
        val showWhatsapp = form.includeWhatsapp
        _uiState.update {
            it.copy(professionalStudyForm = form.copy(isPublishing = true))
        }
        viewModelScope.launch {
            try {
                val result = repository.publishProfessionalStudyWithWallet(
                    walletPartnerId = walletPartnerId,
                    fullName = form.fullName,
                    city = form.city,
                    phoneWhatsapp = form.phoneWhatsapp,
                    studyField = form.resolvedStudyField,
                    institution = form.institution,
                    educationLevel = form.resolvedCombinedEducationLevel,
                    specialty = form.specialty,
                    skills = form.skills,
                    experiences = form.experiences,
                    description = form.description,
                    photoBase64 = form.photoBase64,
                    cvFileName = form.cvFileName,
                    cvMimeType = form.cvMimeType,
                    cvDataBase64 = form.cvDataBase64,
                    ownerPhone = accountOwnerPhone,
                    showWhatsapp = showWhatsapp,
                    existingStudyId = form.editingStudyId
                )
                result.fold(
                    onSuccess = {
                        _uiState.update { current ->
                            current.copy(
                                activePaymentFlow = PaymentFlowType.WORKER_PROFILE,
                                professionalStudyForm = ProfessionalStudyFormState()
                            )
                        }
                        _events.send(UiEvent.ShowToast(publishSuccessMsg))
                        _events.send(UiEvent.ProfessionalStudyWalletPublishSucceeded)
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(professionalStudyForm = it.professionalStudyForm.copy(isPublishing = false))
                        }
                        if (error is InsufficientWalletBalanceException) {
                            _events.send(
                                UiEvent.InsufficientWalletBalance(
                                    availableCfa = error.availableCfa,
                                    requiredCfa = error.requiredCfa
                                )
                            )
                        } else {
                            _events.send(
                                UiEvent.ShowToast(
                                    publishErrorFormat.format(error.localizedMessage ?: "Réessayez.")
                                )
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(professionalStudyForm = it.professionalStudyForm.copy(isPublishing = false))
                }
                _events.send(
                    UiEvent.ShowToast(
                        publishErrorFormat.format(e.localizedMessage ?: "Erreur inattendue.")
                    )
                )
            }
        }
    }

    fun startEditRefusedProfessionalStudy(study: ProfessionalStudyProfile) {
        val (fieldOpt, fieldCustom) = ProfessionalStudyOptions.parseStoredStudyField(study.studyField)
        val parsedLevel = ProfessionalStudyOptions.parseStoredEducationLevel(study.educationLevel)
        _uiState.update { state ->
            state.copy(
                professionalStudyForm = ProfessionalStudyFormState(
                    editingStudyId = study.id.ifBlank { null },
                    fullName = study.fullName,
                    city = study.city,
                    phoneWhatsapp = study.phoneWhatsapp,
                    studyField = study.studyField,
                    studyFieldOption = fieldOpt,
                    studyFieldCustom = fieldCustom,
                    institution = study.institution,
                    educationLevel = study.educationLevel,
                    educationLevelOption = parsedLevel.levelOption,
                    educationLevelCustom = parsedLevel.levelCustom,
                    diplomaOption = parsedLevel.diplomaOption,
                    diplomaCustom = parsedLevel.diplomaCustom,
                    specialty = study.specialty,
                    skills = study.skills,
                    experiences = study.experiences,
                    description = study.description,
                    photoBase64 = study.photoBase64,
                    cvFileName = study.cvFileName,
                    cvMimeType = study.cvMimeType,
                    cvDataBase64 = study.cvDataBase64,
                    cvSizeBytes = (study.cvDataBase64.length * 3L) / 4L,
                    includeWhatsapp = study.showWhatsapp,
                    isExpanded = true,
                    isValidatedForPayment = false,
                    isPublishing = false
                )
            )
        }
    }

    fun cancelEditingRefusedProfessionalStudy() {
        _uiState.update { state ->
            state.copy(
                professionalStudyForm = state.professionalStudyForm.copy(
                    editingStudyId = null,
                    isValidatedForPayment = false
                )
            )
        }
    }

    fun deleteMyProfessionalStudy(
        study: ProfessionalStudyProfile,
        deleteSuccessMsg: String,
        deleteErrorFormat: String
    ) {
        if (study.ownerUid != currentUserId || study.id.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteProfessionalStudy(study.id)
            res.fold(
                onSuccess = {
                    if (_uiState.value.professionalStudyForm.editingStudyId == study.id) {
                        cancelEditingRefusedProfessionalStudy()
                    }
                    emitToast(deleteSuccessMsg)
                },
                onFailure = { err ->
                    emitToast(deleteErrorFormat.format(err.localizedMessage ?: "Réessayez."))
                }
            )
        }
    }

    fun updateProfessionalStudyDescriptions(
        studyId: String,
        description: String,
        experiences: String,
        successMsg: String,
        errorFormat: String,
        onResult: (Boolean) -> Unit
    ) {
        if (studyId.isBlank()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val res = repository.updateProfessionalStudyDescriptions(
                studyId = studyId,
                description = description,
                experiences = experiences
            )
            res.fold(
                onSuccess = {
                    emitToast(successMsg)
                    onResult(true)
                },
                onFailure = { err ->
                    emitToast(errorFormat.format(err.localizedMessage ?: "Réessayez."))
                    onResult(false)
                }
            )
        }
    }

    fun sendBoutiqueMessage(
        listing: BoutiqueListing,
        messageText: String,
        onSuccess: (String) -> Unit = {}
    ) {
        val cleanText = messageText.trim()
        if (cleanText.isEmpty() || _uiState.value.isSendingMessage) return

        val senderName = _uiState.value.nom.trim()
            .ifBlank { initialDisplayName.trim() }
            .ifBlank { "Utilisateur" }

        _uiState.update { it.copy(isSendingMessage = true) }
        viewModelScope.launch {
            val result = repository.sendMessageToBoutiqueOwner(
                listing = listing,
                visitorName = senderName,
                text = cleanText
            )
            _uiState.update { it.copy(isSendingMessage = false) }
            result.fold(
                onSuccess = { convId ->
                    onSuccess(convId)
                    _events.send(UiEvent.NavigateToChat(convId))
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Impossible d'envoyer votre message.")
                }
            )
        }
    }

    fun sendServiceRequest(
        provider: ServiceProvider,
        messageText: String,
        onSuccess: (String) -> Unit = {}
    ) {
        val cleanText = messageText.trim()
        if (cleanText.isEmpty() || _uiState.value.isSendingMessage) return

        val senderName = _uiState.value.nom.trim()
            .ifBlank { initialDisplayName.trim() }
            .ifBlank { "Utilisateur" }

        _uiState.update { it.copy(isSendingMessage = true) }
        viewModelScope.launch {
            val result = repository.sendMessageToProvider(
                provider = provider,
                visitorName = senderName,
                text = cleanText
            )
            _uiState.update { it.copy(isSendingMessage = false) }
            result.fold(
                onSuccess = { convId ->
                    onSuccess(convId)
                    _events.send(UiEvent.NavigateToChat(convId))
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Impossible d'envoyer votre demande.")
                }
            )
        }
    }

    fun sendProfessionalStudyMessage(
        study: ProfessionalStudyProfile,
        messageText: String,
        onSuccess: (String) -> Unit = {}
    ) {
        val cleanText = messageText.trim()
        if (cleanText.isEmpty() || _uiState.value.isSendingMessage) return

        val senderName = _uiState.value.nom.trim()
            .ifBlank { initialDisplayName.trim() }
            .ifBlank { "Utilisateur" }

        _uiState.update { it.copy(isSendingMessage = true) }
        viewModelScope.launch {
            val result = repository.sendMessageToProfessionalStudyOwner(
                study = study,
                visitorName = senderName,
                text = cleanText
            )
            _uiState.update { it.copy(isSendingMessage = false) }
            result.fold(
                onSuccess = { convId ->
                    onSuccess(convId)
                    _events.send(UiEvent.NavigateToChat(convId))
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Impossible d'envoyer votre message.")
                }
            )
        }
    }

    fun sendPartnerPublicationMessage(
        publication: PartnerPublication,
        messageText: String,
        onSuccess: (String) -> Unit = {}
    ) {
        val cleanText = messageText.trim()
        if (cleanText.isEmpty() || _uiState.value.isSendingMessage) return

        val senderName = _uiState.value.nom.trim()
            .ifBlank { initialDisplayName.trim() }
            .ifBlank { "Utilisateur" }

        _uiState.update { it.copy(isSendingMessage = true) }
        viewModelScope.launch {
            val result = repository.sendMessageToPartnerPublicationOwner(
                publication = publication,
                visitorName = senderName,
                text = cleanText
            )
            _uiState.update { it.copy(isSendingMessage = false) }
            result.fold(
                onSuccess = { convId ->
                    onSuccess(convId)
                    _events.send(UiEvent.NavigateToChat(convId))
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Impossible d'envoyer votre message.")
                }
            )
        }
    }

    fun sendReplyInConversation(
        conversation: Conversation,
        text: String,
        onSent: () -> Unit = {}
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() || _uiState.value.isSendingMessage) return

        val senderName = _uiState.value.nom.trim()
            .ifBlank { initialDisplayName.trim() }
            .ifBlank { "Utilisateur" }

        _uiState.update { it.copy(isSendingMessage = true) }
        viewModelScope.launch {
            val result = repository.sendReplyInConversation(
                conversation = conversation,
                senderName = senderName,
                text = cleanText
            )
            _uiState.update { it.copy(isSendingMessage = false) }
            result.fold(
                onSuccess = { onSent() },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Échec de l'envoi du message.")
                }
            )
        }
    }

    fun markConversationRead(conversation: Conversation) {
        if (conversation.unreadByUid != currentUserId) return
        viewModelScope.launch {
            repository.markConversationRead(conversation)
        }
    }

    fun hideConversation(conversation: Conversation) {
        if (conversation.id.isBlank()) return
        val fp = conversation.visibilityFingerprint()
        _optimisticHiddenFingerprints.update { it + (conversation.id to fp) }
        viewModelScope.launch {
            repository.hideConversation(
                userId = currentUserId,
                conversationId = conversation.id,
                fingerprint = fp
            ).onFailure { err ->
                _optimisticHiddenFingerprints.update { it - conversation.id }
                emitToast(err.localizedMessage ?: "Impossible de masquer la conversation.")
            }
        }
    }

    fun deleteConversation(
        conversation: Conversation,
        onDeleted: () -> Unit = {}
    ) {
        deleteConversationById(conversation.id, onDeleted)
    }

    fun deleteConversationById(
        conversationId: String,
        onDeleted: () -> Unit = {}
    ) {
        val convId = conversationId.trim()
        if (convId.isBlank()) return
        viewModelScope.launch {
            repository.deleteConversation(conversationId = convId, isAdminOverride = false).fold(
                onSuccess = {
                    seenUnreadFingerprints.remove(convId)
                    _optimisticHiddenFingerprints.update { it - convId }
                    if (_activeChatConversationId.value == convId) {
                        _activeChatConversationId.value = null
                        ActiveChatTracker.activeConversationId = null
                    }
                    emitToast("Conversation supprimée définitivement.")
                    onDeleted()
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Suppression de la conversation impossible.")
                }
            )
        }
    }

    fun setActivePaymentFlow(flow: PaymentFlowType) {
        _uiState.update { it.copy(activePaymentFlow = flow) }
    }

    fun openBoostRequestForm(
        payload: PublicationBoostPayload,
        platform: BoostAdPlatform
    ) {
        val accountDigits = _uiState.value.whatsapp.filter { it.isDigit() }
        val payloadDigits = payload.phone.filter { it.isDigit() }
        val useOtherNumber = accountDigits.length < 8 && payloadDigits.length >= 8
        _uiState.update { current ->
            current.copy(
                boostForm = BoostRequestFormState(
                    payload = payload,
                    selectedPlatform = platform,
                    selectedDuration = BoostDurationOption.ONE_WEEK,
                    contactSource = if (useOtherNumber) BoostContactSource.OTHER_NUMBER else BoostContactSource.MY_NUMBER,
                    customContactPhone = if (useOtherNumber) payload.phone.trim() else "",
                    websiteUrl = payload.websiteUrl.trim()
                )
            )
        }
        viewModelScope.launch {
            _events.send(UiEvent.NavigateToBoostForm)
        }
    }

    fun onBoostDurationSelected(option: BoostDurationOption) {
        _uiState.update { current ->
            current.copy(boostForm = current.boostForm.copy(selectedDuration = option))
        }
    }

    fun onBoostContactSourceSelected(source: BoostContactSource) {
        _uiState.update { current ->
            current.copy(
                boostForm = current.boostForm.copy(
                    contactSource = source,
                    contactError = null
                )
            )
        }
    }

    fun onBoostCustomContactChanged(phone: String) {
        _uiState.update { current ->
            current.copy(
                boostForm = current.boostForm.copy(
                    customContactPhone = phone,
                    contactError = null
                )
            )
        }
    }

    fun onBoostWebsiteChanged(url: String) {
        _uiState.update { current ->
            current.copy(
                boostForm = current.boostForm.copy(
                    websiteUrl = url,
                    websiteError = null
                )
            )
        }
    }

    fun onBoostVideoPicked(
        context: Context,
        uri: Uri,
        tooLargeMsg: String,
        readErrorMsg: String
    ) {
        if (_uiState.value.boostForm.isReadingVideo) return
        _uiState.update { current ->
            current.copy(boostForm = current.boostForm.copy(isReadingVideo = true))
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                readBoostVideoFromUri(context.applicationContext, uri)
            }
            when (result) {
                is BoostVideoPickResult.Success -> {
                    _uiState.update { current ->
                        current.copy(
                            boostForm = current.boostForm.copy(
                                videoFileName = result.fileName,
                                videoMimeType = result.mimeType,
                                videoSizeBytes = result.sizeBytes,
                                videoBase64 = result.base64Data,
                                keepExistingVideo = false,
                                isReadingVideo = false
                            )
                        )
                    }
                }
                BoostVideoPickResult.TooLarge -> {
                    _uiState.update { current ->
                        current.copy(boostForm = current.boostForm.copy(isReadingVideo = false))
                    }
                    emitToast(tooLargeMsg)
                }
                BoostVideoPickResult.ReadError -> {
                    _uiState.update { current ->
                        current.copy(boostForm = current.boostForm.copy(isReadingVideo = false))
                    }
                    emitToast(readErrorMsg)
                }
            }
        }
    }

    fun onRemoveBoostVideo() {
        _uiState.update { current ->
            current.copy(
                boostForm = current.boostForm.copy(
                    videoFileName = "",
                    videoMimeType = "",
                    videoSizeBytes = 0L,
                    videoBase64 = "",
                    keepExistingVideo = false
                )
            )
        }
    }

    fun startEditRejectedBoostRequest(req: BoostRequestDoc) {
        val id = req.boostId.ifBlank { req.id }
        if (id.isBlank()) return
        val source = if (req.contactSource == BoostContactSource.OTHER_NUMBER.name) {
            BoostContactSource.OTHER_NUMBER
        } else {
            BoostContactSource.MY_NUMBER
        }
        _uiState.update { current ->
            current.copy(
                boostForm = BoostRequestFormState(
                    payload = req.toBoostPayload(),
                    selectedPlatform = req.resolvedPlatform(),
                    selectedDuration = BoostDurationOption.fromFirestore(req.durationKey),
                    contactSource = source,
                    customContactPhone = if (source == BoostContactSource.OTHER_NUMBER) {
                        req.contactPhone.trim()
                    } else {
                        ""
                    },
                    websiteUrl = req.websiteUrl.trim(),
                    videoFileName = req.videoFileName,
                    videoMimeType = req.videoMimeType,
                    videoSizeBytes = req.videoSizeBytes,
                    videoBase64 = "",
                    keepExistingVideo = req.hasVideo,
                    editingRejectedBoostId = id,
                    rejectionReasonBanner = req.rejectionReason
                )
            )
        }
        viewModelScope.launch {
            _events.send(UiEvent.NavigateToBoostForm)
        }
    }

    fun retryRejectedBoostPayment(req: BoostRequestDoc) {
        val id = req.boostId.ifBlank { req.id }
        if (id.isBlank()) return
        val source = if (req.contactSource == BoostContactSource.OTHER_NUMBER.name) {
            BoostContactSource.OTHER_NUMBER
        } else {
            BoostContactSource.MY_NUMBER
        }
        _uiState.update { current ->
            current.copy(
                activePaymentFlow = PaymentFlowType.PUBLICATION_BOOST,
                boostForm = BoostRequestFormState(
                    payload = req.toBoostPayload(),
                    selectedPlatform = req.resolvedPlatform(),
                    selectedDuration = BoostDurationOption.fromFirestore(req.durationKey),
                    contactSource = source,
                    customContactPhone = if (source == BoostContactSource.OTHER_NUMBER) {
                        req.contactPhone.trim()
                    } else {
                        ""
                    },
                    websiteUrl = req.websiteUrl.trim(),
                    videoFileName = req.videoFileName,
                    videoMimeType = req.videoMimeType,
                    videoSizeBytes = req.videoSizeBytes,
                    videoBase64 = "",
                    keepExistingVideo = req.hasVideo,
                    editingRejectedBoostId = id,
                    rejectionReasonBanner = req.rejectionReason
                )
            )
        }
        viewModelScope.launch {
            _events.send(UiEvent.NavigateToPaiement)
        }
    }

    fun openBoostRecapIfValid(
        invalidPhoneMsg: String,
        invalidWebsiteMsg: String
    ) {
        val state = _uiState.value
        val form = state.boostForm
        if (form.payload == null || form.isReadingVideo || form.isSubmitting) return

        val resolvedPhone = form.resolvedPhone(state.whatsapp)
        val hasValidPhone = resolvedPhone.count { it.isDigit() } >= 8
        val hasValidWebsite = isValidBoostWebsiteUrl(form.websiteUrl)

        if (!hasValidPhone || !hasValidWebsite) {
            _uiState.update { current ->
                current.copy(
                    boostForm = current.boostForm.copy(
                        contactError = if (!hasValidPhone) invalidPhoneMsg else null,
                        websiteError = if (!hasValidWebsite) invalidWebsiteMsg else null
                    )
                )
            }
            return
        }

        _uiState.update { current ->
            current.copy(
                boostForm = current.boostForm.copy(
                    contactError = null,
                    websiteError = null,
                    isRecapDialogVisible = true
                )
            )
        }
    }

    fun dismissBoostRecapDialog() {
        _uiState.update { current ->
            current.copy(boostForm = current.boostForm.copy(isRecapDialogVisible = false))
        }
    }

    fun proceedBoostToPayment() {
        val form = _uiState.value.boostForm
        if (form.payload == null) return
        _uiState.update { current ->
            current.copy(
                activePaymentFlow = PaymentFlowType.PUBLICATION_BOOST,
                boostForm = current.boostForm.copy(isRecapDialogVisible = false)
            )
        }
        viewModelScope.launch {
            _events.send(UiEvent.NavigateToPaiement)
        }
    }

    fun confirmBoostWavePayment(
        successMsgFormat: String,
        errorFormat: String
    ) {
        val state = _uiState.value
        val form = state.boostForm
        val payload = form.payload ?: return
        if (form.isSubmitting) return
        val contactPhone = form.resolvedPhone(state.whatsapp)
        val userName = state.nom.trim().ifBlank { initialDisplayName.trim() }.ifBlank { "Utilisateur" }
        val feeCfa = form.priceCfa

        _uiState.update {
            it.copy(boostForm = it.boostForm.copy(isSubmitting = true))
        }
        viewModelScope.launch {
            try {
                val resubmitId = form.editingRejectedBoostId
                val res = if (!resubmitId.isNullOrBlank()) {
                    repository.resubmitBoostRequestWithWave(
                        boostId = resubmitId,
                        duration = form.selectedDuration,
                        contactPhone = contactPhone,
                        contactSource = form.contactSource.name,
                        websiteUrl = form.websiteUrl.trim(),
                        videoFileName = form.videoFileName,
                        videoMimeType = form.videoMimeType,
                        videoSizeBytes = form.videoSizeBytes,
                        videoBase64 = form.videoBase64,
                        keepExistingVideo = form.keepExistingVideo,
                        userName = userName,
                        userVille = state.ville.trim(),
                        userAccountPhone = state.whatsapp.trim()
                    )
                } else {
                    repository.submitBoostRequestWithWave(
                        payload = payload,
                        platform = form.selectedPlatform,
                        duration = form.selectedDuration,
                        contactPhone = contactPhone,
                        contactSource = form.contactSource.name,
                        websiteUrl = form.websiteUrl.trim(),
                        videoFileName = form.videoFileName,
                        videoMimeType = form.videoMimeType,
                        videoSizeBytes = form.videoSizeBytes,
                        videoBase64 = form.videoBase64,
                        userName = userName,
                        userVille = state.ville.trim(),
                        userAccountPhone = state.whatsapp.trim()
                    )
                }
                res.fold(
                    onSuccess = {
                        _uiState.update { current ->
                            current.copy(
                                activePaymentFlow = PaymentFlowType.WORKER_PROFILE,
                                boostForm = BoostRequestFormState()
                            )
                        }
                        _events.send(UiEvent.ShowToast(successMsgFormat.format(feeCfa)))
                        _events.send(UiEvent.BoostWaveSubmittedAndOpenWave(feeCfa))
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(boostForm = it.boostForm.copy(isSubmitting = false))
                        }
                        _events.send(
                            UiEvent.ShowToast(
                                errorFormat.format(err.localizedMessage ?: "Réessayez.")
                            )
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(boostForm = it.boostForm.copy(isSubmitting = false))
                }
                _events.send(
                    UiEvent.ShowToast(
                        errorFormat.format(e.localizedMessage ?: "Erreur inattendue.")
                    )
                )
            }
        }
    }

    fun payBoostWithWallet(
        walletPartnerId: String,
        successMsgFormat: String,
        errorFormat: String
    ) {
        val state = _uiState.value
        val form = state.boostForm
        val payload = form.payload ?: return
        if (form.isSubmitting) return
        val contactPhone = form.resolvedPhone(state.whatsapp)
        val userName = state.nom.trim().ifBlank { initialDisplayName.trim() }.ifBlank { "Utilisateur" }
        val feeCfa = form.priceCfa

        _uiState.update {
            it.copy(boostForm = it.boostForm.copy(isSubmitting = true))
        }
        viewModelScope.launch {
            try {
                val resubmitId = form.editingRejectedBoostId
                val res = if (!resubmitId.isNullOrBlank()) {
                    repository.resubmitBoostRequestWithWallet(
                        boostId = resubmitId,
                        walletPartnerId = walletPartnerId,
                        duration = form.selectedDuration,
                        contactPhone = contactPhone,
                        contactSource = form.contactSource.name,
                        websiteUrl = form.websiteUrl.trim(),
                        videoFileName = form.videoFileName,
                        videoMimeType = form.videoMimeType,
                        videoSizeBytes = form.videoSizeBytes,
                        videoBase64 = form.videoBase64,
                        keepExistingVideo = form.keepExistingVideo,
                        userName = userName,
                        userVille = state.ville.trim(),
                        userAccountPhone = state.whatsapp.trim()
                    )
                } else {
                    repository.submitBoostRequestWithWallet(
                        walletPartnerId = walletPartnerId,
                        payload = payload,
                        platform = form.selectedPlatform,
                        duration = form.selectedDuration,
                        contactPhone = contactPhone,
                        contactSource = form.contactSource.name,
                        websiteUrl = form.websiteUrl.trim(),
                        videoFileName = form.videoFileName,
                        videoMimeType = form.videoMimeType,
                        videoSizeBytes = form.videoSizeBytes,
                        videoBase64 = form.videoBase64,
                        userName = userName,
                        userVille = state.ville.trim(),
                        userAccountPhone = state.whatsapp.trim()
                    )
                }
                res.fold(
                    onSuccess = {
                        _uiState.update { current ->
                            current.copy(
                                activePaymentFlow = PaymentFlowType.WORKER_PROFILE,
                                boostForm = BoostRequestFormState()
                            )
                        }
                        _events.send(UiEvent.ShowToast(successMsgFormat.format(feeCfa)))
                        _events.send(UiEvent.BoostWalletSucceeded)
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(boostForm = it.boostForm.copy(isSubmitting = false))
                        }
                        if (err is InsufficientWalletBalanceException) {
                            _events.send(
                                UiEvent.InsufficientWalletBalance(
                                    availableCfa = err.availableCfa,
                                    requiredCfa = err.requiredCfa
                                )
                            )
                        } else {
                            _events.send(
                                UiEvent.ShowToast(
                                    errorFormat.format(err.localizedMessage ?: "Réessayez.")
                                )
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(boostForm = it.boostForm.copy(isSubmitting = false))
                }
                _events.send(
                    UiEvent.ShowToast(
                        errorFormat.format(e.localizedMessage ?: "Erreur inattendue.")
                    )
                )
            }
        }
    }

    fun emitToast(message: String) {
        viewModelScope.launch {
            _events.send(UiEvent.ShowToast(message))
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    private fun queryFileMeta(resolver: ContentResolver, uri: Uri): Pair<String, Long> {
        var name = "image"
        var size = -1L
        resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    name = cursor.getString(nameIdx)
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    size = cursor.getLong(sizeIdx)
                }
            }
        }
        if (size < 0L) {
            size = runCatching {
                resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
            }.getOrDefault(0L)
        }
        return name to size.coerceAtLeast(0L)
    }

    companion object {
        private const val TAG = "MainVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
        const val MAX_PHOTOS = 3
        const val MAX_PHOTO_BYTES = 10L * 1024L * 1024L
    }
}
