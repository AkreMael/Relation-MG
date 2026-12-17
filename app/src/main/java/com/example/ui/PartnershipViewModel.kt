@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveChatTracker
import com.example.data.AssistantAdminMessage
import com.example.data.AssistantAdminMessageKind
import com.example.data.AssistantAdminTargetType
import com.example.data.AssistantMessage
import com.example.data.AssistantSenderRole
import com.example.data.AssistantThread
import com.example.data.BoostRequestDoc
import com.example.data.BoutiqueListing
import com.example.data.DefaultPartnershipFormSchemas
import com.example.data.ImageCompressionHelper
import com.example.data.InsufficientWalletBalanceException
import com.example.data.OwnedPartnerSpaceEntry
import com.example.data.PartnerActivityType
import com.example.data.PartnerPrivateProfile
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.PartnerWallet
import com.example.data.PartnerWalletTransaction
import com.example.data.PartnershipFormConfig
import com.example.data.PartnershipFormFieldSpec
import com.example.data.PartnershipPayment
import com.example.data.PartnershipPaymentStatus
import com.example.data.PartnershipPaymentType
import com.example.data.PartnershipQuota
import com.example.data.PartnershipRepository
import com.example.data.PartnershipRequest
import com.example.data.PartnershipRequestStatus
import com.example.data.PartnershipSubmissionOutcome
import com.example.data.PendingPublicationOutcome
import com.example.data.ProfessionalStudyProfile
import com.example.data.RelationRepository
import com.example.data.ServiceProvider
import com.example.data.UserDirectoryEntry
import com.example.data.UserProfileDoc
import com.example.data.formatAmountWithCfa
import com.example.data.openBoostVideoExternally
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext

data class PartnershipUiState(
    val isAdmin: Boolean = false,
    val selectedActivityType: PartnerActivityType = PartnerActivityType.ENTREPRISE,
    val formFieldValues: Map<String, String> = emptyMap(),
    val invalidFormFieldIds: Set<String> = emptySet(),
    val allowPublicGmail: Boolean = false,
    val logoBase64: String = "",
    val spaceRequested: Boolean = false,
    val isSubmittingApplication: Boolean = false,
    val isValidatedForSpacePayment: Boolean = false,
    val editingRejectedPartnerId: String? = null,
    val activatingSpaceForPartnerId: String? = null,
    val activatingSpacePartnerIsAccepted: Boolean = false,
    val existingActivationPaymentId: String = "",
    val existingActivationPaymentStatus: String = "",
    val existingActivationFeeCfa: Long = 0L,
    val pendingSpaceActivationOutcome: PartnershipSubmissionOutcome? = null,
    val waveReferenceInput: String = "",
    val isConfirmingWavePayment: Boolean = false,
    val isPayingWithWallet: Boolean = false,
    // Mon Espace publication form
    val editingPublicationId: String? = null,
    val isResubmittingRejectedPub: Boolean = false,
    val pubCategoryTag: String = "",
    val pubTitle: String = "",
    val pubDescription: String = "",
    val pubHasPrice: Boolean = true,
    val pubPriceText: String = "",
    val pubCity: String = "",
    val pubContactPhone: String = "",
    val pubPhotos: List<SelectedPhoto> = emptyList(),
    val pubExistingPhotoBase64List: List<String> = emptyList(),
    val pubExtraDetails: Map<String, String> = emptyMap(),
    val pubAssociatedPartnerId: String = "",
    val pubAssociatedPartnerName: String = "",
    val pubAssociatedPartnerLogo: String = "",
    val pubLocationLink: String = "",
    val pubSocialLink: String = "",
    val pubIncludeWhatsapp: Boolean = false,
    val pubInvalidFields: Set<String> = emptySet(),
    val isValidatedForPubPayment: Boolean = false,
    val isProcessingPubAction: Boolean = false,
    val pendingPublicationOutcome: PendingPublicationOutcome? = null,
    val selectedSpacePartnerId: String? = null,
    val pendingPublicationPartnerId: String = "",
    val pendingPublicationFeeCfa: Long = PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA,
    val pendingPublicationTitle: String = "",
    val pendingPublicationCategory: String = "",
    val pendingPublicationCompanyName: String = "",
    val pendingPublicationPriceSummary: String = "",
    val pendingPrePaymentConfirmationFlow: PaymentFlowType? = null
) {
    fun currentOnboardingFeeCfa(configs: Map<PartnerActivityType, PartnershipFormConfig>): Long {
        val listingFee = PartnershipFormConfig.DEFAULT_PARTNER_LISTING_FEE_CFA
        val spaceFee = (configs[selectedActivityType]?.spaceActivationFeeCfa
            ?: PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA)
            .coerceAtLeast(PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA)
        if (activatingSpaceForPartnerId != null) {
            return spaceFee
        }
        return if (spaceRequested) listingFee + spaceFee else listingFee
    }

    fun currentSpaceFeeCfa(configs: Map<PartnerActivityType, PartnershipFormConfig>): Long {
        return currentOnboardingFeeCfa(configs)
    }

    fun currentPublicationFeeCfa(
        configs: Map<PartnerActivityType, PartnershipFormConfig>,
        partnerActivityType: PartnerActivityType = selectedActivityType
    ): Long {
        val base = configs[partnerActivityType]?.publicationFeeCfa
            ?: PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA
        val extra = if (pubIncludeWhatsapp) PartnershipFormConfig.PUBLICATION_WHATSAPP_EXTRA_CFA else 0L
        return base + extra
    }
}

sealed interface PartnershipEvent {
    data class ShowToast(val message: String) : PartnershipEvent
    data object NavigateToPartnershipForm : PartnershipEvent
    data class NavigateToPartnershipPayment(val flowType: PaymentFlowType) : PartnershipEvent
    data class OpenWavePaymentUrl(val amountCfa: Int) : PartnershipEvent
    data object NavigateAfterFreeApplication : PartnershipEvent
    data object NavigateAfterSpacePaymentConfirmed : PartnershipEvent
    data object NavigateAfterPublicationConfirmed : PartnershipEvent
    data object NavigateToPartnerSpacePublish : PartnershipEvent
    data class InsufficientWalletBalance(val availableCfa: Long, val requiredCfa: Long) : PartnershipEvent
}

class PartnershipViewModel(
    val currentUserId: String,
    private val userEmail: String,
    private val repository: PartnershipRepository,
    private val relationRepository: RelationRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PartnershipUiState(
            isAdmin = repository.isCurrentUserPrimaryAdminEmail()
        )
    )
    val uiState: StateFlow<PartnershipUiState> = _uiState.asStateFlow()

    private val _events = Channel<PartnershipEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val _incomingAdminAssistantAlerts = Channel<IncomingAdminAssistantAlert>(Channel.BUFFERED)
    val incomingAdminAssistantAlerts = _incomingAdminAssistantAlerts.receiveAsFlow()

    private val _isAdminFlow = MutableStateFlow(repository.isCurrentUserPrimaryAdminEmail())
    private val _selectedPublicPartnerId = MutableStateFlow<String?>(null)
    private val _selectedAdminAssistantThreadUserId = MutableStateFlow<String?>(null)
    val selectedAdminAssistantThreadUserId: StateFlow<String?> = _selectedAdminAssistantThreadUserId.asStateFlow()
    private var pendingPubConfirmationPartner: PartnerPublicProfile? = null
    private var hasInitializedAdminThreadsSnapshot = false
    private val seenAdminThreadFingerprints = mutableMapOf<String, String>()

    val formConfigs: StateFlow<Map<PartnerActivityType, PartnershipFormConfig>> =
        repository.observeFormConfigs()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DefaultPartnershipFormSchemas.allDefaultConfigs()
            )

    val publicPartnersState: StateFlow<StreamUiState<List<PartnerPublicProfile>>> =
        repository.observePublicPartners()
            .map<List<PartnerPublicProfile>, StreamUiState<List<PartnerPublicProfile>>> {
                StreamUiState.Success(it)
            }
            .catch { error ->
                val fs = unwrapFirestoreException(error)
                if (fs == null && error is CancellationException) throw error
                emit(StreamUiState.Error((fs ?: error).localizedMessage ?: "Erreur de chargement des partenaires."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = StreamUiState.Loading
            )

    val selectedPartnerPublicationsState: StateFlow<StreamUiState<List<PartnerPublication>>> =
        _selectedPublicPartnerId
            .flatMapLatest { partnerId ->
                if (partnerId.isNullOrBlank()) {
                    flowOf(StreamUiState.Success(emptyList()))
                } else {
                    repository.observePartnerPublicPublications(partnerId)
                        .map<List<PartnerPublication>, StreamUiState<List<PartnerPublication>>> {
                            StreamUiState.Success(it)
                        }
                        .catch { error ->
                            val fs = unwrapFirestoreException(error)
                            if (fs == null && error is CancellationException) throw error
                            emit(
                                StreamUiState.Error(
                                    (fs ?: error).localizedMessage ?: "Erreur de chargement des publications."
                                )
                            )
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = StreamUiState.Loading
            )

    val myRequests: StateFlow<List<PartnershipRequest>> =
        repository.observeMyRequests(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val myQuota: StateFlow<PartnershipQuota?> =
        repository.observeMyPartnershipQuota(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val partnershipCreationCount: StateFlow<Int> =
        combine(myQuota, myRequests) { quota, requests ->
            maxOf((quota?.createdCount ?: 0L).toInt(), requests.size)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    val isPartnershipLimitReached: StateFlow<Boolean> =
        partnershipCreationCount
            .map { it >= PartnershipFormConfig.MAX_PARTNERSHIPS_PER_USER.toInt() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    val myPublicProfiles: StateFlow<List<PartnerPublicProfile>> =
        repository.observeMyPublicProfiles(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val myPrivateProfiles: StateFlow<List<PartnerPrivateProfile>> =
        repository.observeMyPrivateProfiles(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val mySpaces: StateFlow<List<PartnerSpace>> =
        repository.observeMySpaces(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val myPublications: StateFlow<List<PartnerPublication>> =
        repository.observeMyPublications(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val myPayments: StateFlow<List<PartnershipPayment>> =
        repository.observeMyPayments(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val myWallets: StateFlow<List<PartnerWallet>> =
        repository.observeMyWallets(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val myWalletTransactions: StateFlow<List<PartnerWalletTransaction>> =
        repository.observeMyWalletTransactions(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // Admin streams (active only when admin authenticated)
    val adminRequests: StateFlow<List<PartnershipRequest>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin) repository.observeAllRequestsAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminPrivateProfiles: StateFlow<List<PartnerPrivateProfile>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin) repository.observeAllPrivateProfilesAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminPublicProfiles: StateFlow<List<PartnerPublicProfile>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin) repository.observeAllPublicProfilesAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminSpaces: StateFlow<List<PartnerSpace>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin) repository.observeAllSpacesAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminPublications: StateFlow<List<PartnerPublication>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin) repository.observeAllPublicationsAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminPayments: StateFlow<List<PartnershipPayment>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin) repository.observeAllPaymentsAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminAllProviders: StateFlow<List<ServiceProvider>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && relationRepository != null) relationRepository.observeAllProvidersAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminAllBoutiqueListings: StateFlow<List<BoutiqueListing>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && relationRepository != null) relationRepository.observeAllBoutiqueListingsAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminAllProfessionalStudies: StateFlow<List<ProfessionalStudyProfile>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && relationRepository != null) relationRepository.observeAllProfessionalStudiesAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminUserDirectory: StateFlow<List<UserDirectoryEntry>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && relationRepository != null) relationRepository.observeUserDirectoryAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminAssistantMessages: StateFlow<List<AssistantAdminMessage>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && relationRepository != null) relationRepository.observeAllAssistantAdminMessagesAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminAssistantThreads: StateFlow<List<AssistantThread>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && relationRepository != null) {
                    relationRepository.observeAllAssistantThreadsAdmin()
                        .map { list ->
                            processIncomingAdminThreadAlerts(list)
                            list
                        }
                        .catch { e ->
                            if (e is CancellationException) throw e
                            emit(emptyList())
                        }
                } else {
                    flowOf(emptyList())
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminUnreadAssistantThreadsCount: StateFlow<Int> =
        adminAssistantThreads
            .map { threads -> threads.count { it.unreadCountForAdmin > 0L } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    val adminActiveThreadMessages: StateFlow<List<AssistantMessage>> =
        combine(_isAdminFlow, _selectedAdminAssistantThreadUserId) { isAdmin, threadUid ->
            if (isAdmin && !threadUid.isNullOrBlank()) threadUid else null
        }.flatMapLatest { threadUid ->
            if (threadUid.isNullOrBlank() || relationRepository == null) {
                flowOf(emptyList())
            } else {
                relationRepository.observeAssistantThreadMessages(threadUid).catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminIdentitySubmissions: StateFlow<List<UserProfileDoc>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && relationRepository != null) relationRepository.observeIdentitySubmissionsAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminAllBoostRequests: StateFlow<List<BoostRequestDoc>> =
        _isAdminFlow
            .flatMapLatest { isAdmin ->
                if (isAdmin && relationRepository != null) relationRepository.observeAllBoostRequestsAdmin().catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
                else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    init {
        viewModelScope.launch {
            val confirmedAdmin = repository.checkIsAdmin()
            _isAdminFlow.value = confirmedAdmin
            _uiState.update { state ->
                val initialValues = state.formFieldValues.toMutableMap()
                if (initialValues[DefaultPartnershipFormSchemas.KEY_GMAIL].isNullOrBlank() && userEmail.isNotBlank()) {
                    initialValues[DefaultPartnershipFormSchemas.KEY_GMAIL] = userEmail
                }
                state.copy(
                    isAdmin = confirmedAdmin,
                    formFieldValues = initialValues
                )
            }
        }
    }

    fun prefillDefaultsIfBlank(defaultPhone: String, defaultCity: String) {
        _uiState.update { state ->
            val values = state.formFieldValues.toMutableMap()
            if (values[DefaultPartnershipFormSchemas.KEY_PHONE].isNullOrBlank() && defaultPhone.isNotBlank()) {
                values[DefaultPartnershipFormSchemas.KEY_PHONE] = defaultPhone
            }
            if (values[DefaultPartnershipFormSchemas.KEY_CITY].isNullOrBlank() && defaultCity.isNotBlank()) {
                values[DefaultPartnershipFormSchemas.KEY_CITY] = defaultCity
            }
            if (values[DefaultPartnershipFormSchemas.KEY_GMAIL].isNullOrBlank() && userEmail.isNotBlank()) {
                values[DefaultPartnershipFormSchemas.KEY_GMAIL] = userEmail
            }
            state.copy(formFieldValues = values)
        }
    }

    fun selectActivityType(type: PartnerActivityType) {
        _uiState.update {
            it.copy(
                selectedActivityType = type,
                invalidFormFieldIds = emptySet()
            )
        }
    }

    fun startNewPartnershipRequest() {
        _uiState.update {
            it.copy(
                editingRejectedPartnerId = null,
                activatingSpaceForPartnerId = null,
                activatingSpacePartnerIsAccepted = false,
                existingActivationPaymentId = "",
                existingActivationPaymentStatus = "",
                existingActivationFeeCfa = 0L,
                invalidFormFieldIds = emptySet(),
                pendingSpaceActivationOutcome = null,
                isValidatedForSpacePayment = false
            )
        }
    }

    private fun prefillValuesFromPartnerDocs(
        req: PartnershipRequest,
        priv: PartnerPrivateProfile?,
        pub: PartnerPublicProfile?
    ): Pair<PartnerActivityType, LinkedHashMap<String, String>> {
        val type = PartnerActivityType.fromFirestore(req.activityType)
        val config = formConfigs.value[type] ?: DefaultPartnershipFormSchemas.defaultConfigFor(type)
        val values = linkedMapOf<String, String>()
        values[DefaultPartnershipFormSchemas.KEY_COMPANY_NAME] = req.companyName
        values[DefaultPartnershipFormSchemas.KEY_MANAGER_NAME] = priv?.managerName?.ifBlank { req.managerName } ?: req.managerName
        values[DefaultPartnershipFormSchemas.KEY_ADDRESS] = priv?.address.orEmpty()
        values[DefaultPartnershipFormSchemas.KEY_CITY] = req.city
        values[DefaultPartnershipFormSchemas.KEY_PHONE] = req.phone
        values[DefaultPartnershipFormSchemas.KEY_GMAIL] = priv?.gmail?.ifBlank { pub?.publicGmail.orEmpty() } ?: pub?.publicGmail.orEmpty()
        values[DefaultPartnershipFormSchemas.KEY_ACTIVITY_LABEL] = pub?.activityLabel.orEmpty()
        values[DefaultPartnershipFormSchemas.KEY_DESCRIPTION] = pub?.publicDescription.orEmpty()
        values[DefaultPartnershipFormSchemas.KEY_SERVICES] = pub?.offeredServices.orEmpty()
        values[DefaultPartnershipFormSchemas.KEY_PRODUCTS] = pub?.offeredProducts.orEmpty()
        values[DefaultPartnershipFormSchemas.KEY_WEBSITE] = pub?.website.orEmpty()
        values[DefaultPartnershipFormSchemas.KEY_OTHER_CONTACTS] = pub?.otherContacts.orEmpty()

        val combinedExtras = (pub?.publicExtraFields.orEmpty() + priv?.privateExtraFields.orEmpty())
        config.fields.forEach { spec ->
            val match = combinedExtras[spec.label]
            if (!match.isNullOrBlank()) {
                values[spec.id] = match
            }
        }
        return type to values
    }

    fun loadRejectedPartnershipRequestForEdit(
        req: PartnershipRequest,
        priv: PartnerPrivateProfile?,
        pub: PartnerPublicProfile?,
        space: PartnerSpace?
    ) {
        val (type, values) = prefillValuesFromPartnerDocs(req, priv, pub)
        _uiState.update {
            it.copy(
                selectedActivityType = type,
                formFieldValues = values,
                invalidFormFieldIds = emptySet(),
                allowPublicGmail = priv?.allowPublicGmail ?: pub?.allowPublicGmail ?: false,
                logoBase64 = pub?.logoBase64.orEmpty(),
                spaceRequested = req.spaceRequested,
                editingRejectedPartnerId = req.partnerId,
                activatingSpaceForPartnerId = null,
                activatingSpacePartnerIsAccepted = false,
                existingActivationPaymentId = space?.activationPaymentId.orEmpty(),
                existingActivationPaymentStatus = space?.activationPaymentStatus.orEmpty(),
                existingActivationFeeCfa = req.activationFeeCfa,
                isValidatedForSpacePayment = false,
                pendingSpaceActivationOutcome = null
            )
        }
        viewModelScope.launch {
            _events.send(PartnershipEvent.NavigateToPartnershipForm)
        }
    }

    fun loadPartnershipForSpaceActivation(
        req: PartnershipRequest,
        priv: PartnerPrivateProfile?,
        pub: PartnerPublicProfile?,
        space: PartnerSpace?
    ) {
        val statusEnum = PartnershipRequestStatus.fromFirestore(req.status)
        if (statusEnum == PartnershipRequestStatus.REFUSEE) {
            loadRejectedPartnershipRequestForEdit(req, priv, pub, space)
            return
        }
        val (type, values) = prefillValuesFromPartnerDocs(req, priv, pub)
        _uiState.update {
            it.copy(
                selectedActivityType = type,
                formFieldValues = values,
                invalidFormFieldIds = emptySet(),
                allowPublicGmail = priv?.allowPublicGmail ?: pub?.allowPublicGmail ?: false,
                logoBase64 = pub?.logoBase64.orEmpty(),
                spaceRequested = true,
                editingRejectedPartnerId = null,
                activatingSpaceForPartnerId = req.partnerId,
                activatingSpacePartnerIsAccepted = statusEnum == PartnershipRequestStatus.ACCEPTEE,
                existingActivationPaymentId = "",
                existingActivationPaymentStatus = "",
                existingActivationFeeCfa = 0L,
                isValidatedForSpacePayment = false,
                pendingSpaceActivationOutcome = null
            )
        }
        viewModelScope.launch {
            _events.send(PartnershipEvent.NavigateToPartnershipForm)
        }
    }

    fun proceedFromWelcomeToForm() {
        val state = _uiState.value
        if (state.editingRejectedPartnerId == null &&
            state.activatingSpaceForPartnerId == null &&
            isPartnershipLimitReached.value
        ) {
            emitToast("LIMITE DE CRÉATION DE PARTENARIATS ATTEINTE !")
            return
        }
        viewModelScope.launch {
            _events.send(PartnershipEvent.NavigateToPartnershipForm)
        }
    }

    fun onFormFieldChange(fieldId: String, value: String) {
        _uiState.update { state ->
            val updated = state.formFieldValues.toMutableMap().apply { put(fieldId, value) }
            state.copy(
                formFieldValues = updated,
                invalidFormFieldIds = state.invalidFormFieldIds - fieldId
            )
        }
    }

    fun onAllowPublicGmailChange(allowed: Boolean) {
        _uiState.update { it.copy(allowPublicGmail = allowed) }
    }

    fun onSpaceRequestedChange(requested: Boolean) {
        _uiState.update { it.copy(spaceRequested = requested) }
    }

    fun setPartnerLogoFromUri(context: Context, uri: Uri, errorMsg: String) {
        viewModelScope.launch {
            val base64 = ImageCompressionHelper.compressUriToBase64(
                context = context.applicationContext,
                uri = uri,
                maxBase64Length = ImageCompressionHelper.PROFILE_MAX_BASE64_LENGTH
            )
            if (base64.isNullOrBlank()) {
                emitToast(errorMsg)
            } else {
                _uiState.update { it.copy(logoBase64 = base64) }
            }
        }
    }

    fun clearPartnerLogo() {
        _uiState.update { it.copy(logoBase64 = "") }
    }

    fun validateAndSubmitOrContinuePayment(fillRequiredToast: String) {
        val state = _uiState.value
        if (state.isSubmittingApplication) return
        if (state.editingRejectedPartnerId == null &&
            state.activatingSpaceForPartnerId == null &&
            isPartnershipLimitReached.value
        ) {
            emitToast("LIMITE DE CRÉATION DE PARTENARIATS ATTEINTE !")
            return
        }
        if (state.activatingSpaceForPartnerId != null && !state.spaceRequested) {
            emitToast("Veuillez cocher la case d'activation de Mon Espace Partenaire pour continuer.")
            return
        }
        val config = formConfigs.value[state.selectedActivityType]
            ?: DefaultPartnershipFormSchemas.defaultConfigFor(state.selectedActivityType)

        val invalid = linkedSetOf<String>()
        for (field in config.fields) {
            val value = state.formFieldValues[field.id]?.trim().orEmpty()
            if (field.requiredField) {
                val minLen = if (field.fieldType == "PHONE") 8 else 2
                if (field.fieldType == "PHONE") {
                    if (value.count { it.isDigit() } < 8) invalid.add(field.id)
                } else if (value.length < minLen) {
                    invalid.add(field.id)
                }
            }
        }

        if (invalid.isNotEmpty()) {
            _uiState.update { it.copy(invalidFormFieldIds = invalid) }
            emitToast(fillRequiredToast)
            return
        }

        val isLateSpaceActivation = state.activatingSpaceForPartnerId != null
        val requiredFeeCfa = state.currentOnboardingFeeCfa(formConfigs.value)
        val alreadyConfirmedForTier = !isLateSpaceActivation &&
            state.existingActivationPaymentStatus == PartnershipPaymentStatus.CONFIRME.firestoreValue &&
            state.existingActivationFeeCfa >= requiredFeeCfa
        val needsActivationPayment = isLateSpaceActivation || !alreadyConfirmedForTier

        if (needsActivationPayment) {
            _uiState.update {
                it.copy(
                    invalidFormFieldIds = emptySet(),
                    pendingPrePaymentConfirmationFlow = PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION
                )
            }
        } else {
            _uiState.update { it.copy(isSubmittingApplication = true, invalidFormFieldIds = emptySet()) }
            viewModelScope.launch {
                val rejectedId = state.editingRejectedPartnerId
                val res = if (!rejectedId.isNullOrBlank()) {
                    repository.resubmitPartnershipApplication(
                        partnerId = rejectedId,
                        existingActivationPaymentId = state.existingActivationPaymentId,
                        existingActivationPaymentStatus = state.existingActivationPaymentStatus,
                        existingActivationFeeCfa = state.existingActivationFeeCfa,
                        activityType = state.selectedActivityType,
                        fieldsConfig = config.fields,
                        fieldValues = state.formFieldValues,
                        allowPublicGmail = state.allowPublicGmail,
                        logoBase64 = state.logoBase64,
                        spaceRequested = state.spaceRequested,
                        spaceActivationFeeCfa = config.spaceActivationFeeCfa
                    )
                } else {
                    repository.submitPartnershipApplication(
                        activityType = state.selectedActivityType,
                        fieldsConfig = config.fields,
                        fieldValues = state.formFieldValues,
                        allowPublicGmail = state.allowPublicGmail,
                        logoBase64 = state.logoBase64,
                        spaceRequested = state.spaceRequested,
                        spaceActivationFeeCfa = config.spaceActivationFeeCfa
                    )
                }
                _uiState.update { it.copy(isSubmittingApplication = false) }
                res.fold(
                    onSuccess = {
                        resetApplicationFormKeepContacts()
                        emitToast("Votre demande de partenariat a été envoyée avec succès !")
                        _events.send(PartnershipEvent.NavigateAfterFreeApplication)
                    },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Erreur lors de l'envoi de la demande.")
                    }
                )
            }
        }
    }

    fun createPendingActivationPaymentAndOpenWave() {
        val state = _uiState.value
        if (state.isSubmittingApplication || state.pendingSpaceActivationOutcome != null) return
        val activatingPartnerId = state.activatingSpaceForPartnerId
        val rejectedId = state.editingRejectedPartnerId
        if (activatingPartnerId == null && rejectedId == null && isPartnershipLimitReached.value) {
            emitToast("LIMITE DE CRÉATION DE PARTENARIATS ATTEINTE !")
            return
        }
        val config = formConfigs.value[state.selectedActivityType]
            ?: DefaultPartnershipFormSchemas.defaultConfigFor(state.selectedActivityType)

        _uiState.update { it.copy(isSubmittingApplication = true) }
        viewModelScope.launch {
            val res = when {
                !activatingPartnerId.isNullOrBlank() -> {
                    repository.submitLateSpaceActivation(
                        partnerId = activatingPartnerId,
                        activityType = state.selectedActivityType,
                        fieldsConfig = config.fields,
                        fieldValues = state.formFieldValues,
                        allowPublicGmail = state.allowPublicGmail,
                        logoBase64 = state.logoBase64,
                        spaceActivationFeeCfa = config.spaceActivationFeeCfa
                    )
                }
                !rejectedId.isNullOrBlank() -> {
                    repository.resubmitPartnershipApplication(
                        partnerId = rejectedId,
                        existingActivationPaymentId = state.existingActivationPaymentId,
                        existingActivationPaymentStatus = state.existingActivationPaymentStatus,
                        existingActivationFeeCfa = state.existingActivationFeeCfa,
                        activityType = state.selectedActivityType,
                        fieldsConfig = config.fields,
                        fieldValues = state.formFieldValues,
                        allowPublicGmail = state.allowPublicGmail,
                        logoBase64 = state.logoBase64,
                        spaceRequested = state.spaceRequested,
                        spaceActivationFeeCfa = config.spaceActivationFeeCfa
                    )
                }
                else -> {
                    repository.submitPartnershipApplication(
                        activityType = state.selectedActivityType,
                        fieldsConfig = config.fields,
                        fieldValues = state.formFieldValues,
                        allowPublicGmail = state.allowPublicGmail,
                        logoBase64 = state.logoBase64,
                        spaceRequested = state.spaceRequested,
                        spaceActivationFeeCfa = config.spaceActivationFeeCfa
                    )
                }
            }
            res.fold(
                onSuccess = { outcome ->
                    _uiState.update {
                        it.copy(
                            isSubmittingApplication = false,
                            pendingSpaceActivationOutcome = outcome
                        )
                    }
                    emitToast("Redirection vers Wave pour régler ${outcome.amountCfa} F CFA.")
                    _events.send(PartnershipEvent.OpenWavePaymentUrl(outcome.amountCfa.toInt()))
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSubmittingApplication = false) }
                    emitToast(err.localizedMessage ?: "Impossible d'enregistrer votre demande.")
                }
            )
        }
    }

    fun onWaveReferenceInputChange(value: String) {
        _uiState.update { it.copy(waveReferenceInput = value) }
    }

    fun confirmPendingSpaceActivationWave() {
        val state = _uiState.value
        val outcome = state.pendingSpaceActivationOutcome ?: return
        val ref = state.waveReferenceInput.trim()
        if (ref.length < 4) {
            emitToast("Veuillez saisir votre référence de transaction Wave (4 caractères minimum).")
            return
        }
        if (state.isConfirmingWavePayment) return

        val wasLateAccepted = state.activatingSpaceForPartnerId != null && state.activatingSpacePartnerIsAccepted
        _uiState.update { it.copy(isConfirmingWavePayment = true) }
        viewModelScope.launch {
            val res = repository.confirmSpaceActivationWavePayment(
                partnerId = outcome.partnerId,
                paymentId = outcome.activationPaymentId,
                waveReference = ref
            )
            res.fold(
                onSuccess = {
                    resetApplicationFormKeepContacts()
                    _uiState.update {
                        it.copy(
                            isConfirmingWavePayment = false,
                            isValidatedForSpacePayment = false,
                            pendingSpaceActivationOutcome = null,
                            waveReferenceInput = ""
                        )
                    }
                    emitToast(
                        if (wasLateAccepted) {
                            "Paiement Wave confirmé ! Votre Mon Espace Partenaire est désormais activé."
                        } else {
                            "Paiement Wave enregistré ! Votre demande est en cours de validation par l'admin."
                        }
                    )
                    _events.send(PartnershipEvent.NavigateAfterSpacePaymentConfirmed)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isConfirmingWavePayment = false) }
                    emitToast(err.localizedMessage ?: "Erreur lors de la confirmation du paiement.")
                }
            )
        }
    }

    fun paySpaceActivationWithWallet(walletPartnerId: String) {
        val state = _uiState.value
        if (state.isPayingWithWallet || state.isSubmittingApplication || state.isConfirmingWavePayment) return
        val activatingPartnerId = state.activatingSpaceForPartnerId
        val rejectedId = state.editingRejectedPartnerId
        val pendingOutcome = state.pendingSpaceActivationOutcome
        if (activatingPartnerId == null &&
            rejectedId == null &&
            pendingOutcome == null &&
            isPartnershipLimitReached.value
        ) {
            emitToast("LIMITE DE CRÉATION DE PARTENARIATS ATTEINTE !")
            return
        }

        val config = formConfigs.value[state.selectedActivityType]
            ?: DefaultPartnershipFormSchemas.defaultConfigFor(state.selectedActivityType)
        val wasLateAccepted = activatingPartnerId != null && state.activatingSpacePartnerIsAccepted

        _uiState.update { it.copy(isPayingWithWallet = true) }
        viewModelScope.launch {
            val res = repository.payPartnershipOnboardingWithWallet(
                walletPartnerId = walletPartnerId,
                activityType = state.selectedActivityType,
                fieldsConfig = config.fields,
                fieldValues = state.formFieldValues,
                allowPublicGmail = state.allowPublicGmail,
                logoBase64 = state.logoBase64,
                spaceRequested = state.spaceRequested,
                spaceActivationFeeCfa = config.spaceActivationFeeCfa,
                activatingSpaceForPartnerId = activatingPartnerId,
                existingRejectedPartnerId = if (pendingOutcome == null) rejectedId else null,
                existingPendingPartnerId = pendingOutcome?.partnerId,
                existingPendingPaymentId = pendingOutcome?.activationPaymentId,
                existingActivationPaymentId = state.existingActivationPaymentId,
                existingActivationPaymentStatus = state.existingActivationPaymentStatus,
                existingActivationFeeCfa = state.existingActivationFeeCfa
            )
            res.fold(
                onSuccess = {
                    resetApplicationFormKeepContacts()
                    _uiState.update {
                        it.copy(
                            isPayingWithWallet = false,
                            isValidatedForSpacePayment = false,
                            pendingSpaceActivationOutcome = null,
                            waveReferenceInput = ""
                        )
                    }
                    emitToast(
                        if (wasLateAccepted) {
                            "Paiement par portefeuille effectué ! Votre Mon Espace Partenaire est désormais activé."
                        } else {
                            "Paiement par portefeuille effectué ! Votre demande est en cours de validation par l'administrateur."
                        }
                    )
                    _events.send(PartnershipEvent.NavigateAfterSpacePaymentConfirmed)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isPayingWithWallet = false) }
                    if (err is InsufficientWalletBalanceException) {
                        _events.send(
                            PartnershipEvent.InsufficientWalletBalance(
                                availableCfa = err.availableCfa,
                                requiredCfa = err.requiredCfa
                            )
                        )
                    } else {
                        emitToast(err.localizedMessage ?: "Erreur lors du paiement par portefeuille.")
                    }
                }
            )
        }
    }

    private fun resetApplicationFormKeepContacts() {
        _uiState.update { state ->
            val kept = linkedMapOf<String, String>()
            state.formFieldValues[DefaultPartnershipFormSchemas.KEY_GMAIL]?.let {
                kept[DefaultPartnershipFormSchemas.KEY_GMAIL] = it
            }
            state.formFieldValues[DefaultPartnershipFormSchemas.KEY_PHONE]?.let {
                kept[DefaultPartnershipFormSchemas.KEY_PHONE] = it
            }
            state.formFieldValues[DefaultPartnershipFormSchemas.KEY_CITY]?.let {
                kept[DefaultPartnershipFormSchemas.KEY_CITY] = it
            }
            state.copy(
                formFieldValues = kept,
                invalidFormFieldIds = emptySet(),
                logoBase64 = "",
                spaceRequested = false,
                editingRejectedPartnerId = null,
                activatingSpaceForPartnerId = null,
                activatingSpacePartnerIsAccepted = false,
                existingActivationPaymentId = "",
                existingActivationPaymentStatus = "",
                existingActivationFeeCfa = 0L
            )
        }
    }

    fun selectPublicPartner(partnerId: String?) {
        _selectedPublicPartnerId.value = partnerId
    }

    // ---- Mon Espace Publication Form ----

    fun preparePartnerSpaceEntry(activatedSpaces: List<OwnedPartnerSpaceEntry>) {
        when {
            activatedSpaces.size >= 2 -> clearSelectedPartnerSpace()
            activatedSpaces.size == 1 -> selectPartnerSpaceForPublication(activatedSpaces.first().publicProfile)
            else -> _uiState.update { it.copy(selectedSpacePartnerId = null) }
        }
    }

    fun selectPartnerSpaceForPublication(partner: PartnerPublicProfile) {
        if (_uiState.value.selectedSpacePartnerId == partner.partnerId) return
        pendingPubConfirmationPartner = null
        _uiState.update {
            it.copy(
                selectedSpacePartnerId = partner.partnerId,
                editingPublicationId = null,
                isResubmittingRejectedPub = false,
                pubCategoryTag = "",
                pubTitle = "",
                pubDescription = "",
                pubHasPrice = true,
                pubPriceText = "",
                pubCity = partner.city,
                pubContactPhone = partner.publicPhone,
                pubPhotos = emptyList(),
                pubExistingPhotoBase64List = emptyList(),
                pubExtraDetails = emptyMap(),
                pubAssociatedPartnerId = "",
                pubAssociatedPartnerName = "",
                pubAssociatedPartnerLogo = "",
                pubLocationLink = "",
                pubSocialLink = "",
                pubIncludeWhatsapp = false,
                pubInvalidFields = emptySet(),
                isValidatedForPubPayment = false,
                pendingPublicationOutcome = null,
                pendingPublicationPartnerId = "",
                pendingPublicationFeeCfa = PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA
            )
        }
    }

    fun clearSelectedPartnerSpace() {
        pendingPubConfirmationPartner = null
        _uiState.update {
            it.copy(
                selectedSpacePartnerId = null,
                editingPublicationId = null,
                isResubmittingRejectedPub = false,
                pubCategoryTag = "",
                pubTitle = "",
                pubDescription = "",
                pubHasPrice = true,
                pubPriceText = "",
                pubCity = "",
                pubContactPhone = "",
                pubPhotos = emptyList(),
                pubExistingPhotoBase64List = emptyList(),
                pubExtraDetails = emptyMap(),
                pubAssociatedPartnerId = "",
                pubAssociatedPartnerName = "",
                pubAssociatedPartnerLogo = "",
                pubLocationLink = "",
                pubSocialLink = "",
                pubIncludeWhatsapp = false,
                pubInvalidFields = emptySet(),
                isValidatedForPubPayment = false,
                pendingPublicationOutcome = null,
                pendingPublicationPartnerId = "",
                pendingPublicationFeeCfa = PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA
            )
        }
    }

    fun startNewPublicationDraft(partner: PartnerPublicProfile) {
        _uiState.update {
            it.copy(
                selectedSpacePartnerId = partner.partnerId.ifBlank { it.selectedSpacePartnerId },
                editingPublicationId = null,
                isResubmittingRejectedPub = false,
                pubCategoryTag = "",
                pubTitle = "",
                pubDescription = "",
                pubHasPrice = true,
                pubPriceText = "",
                pubCity = partner.city,
                pubContactPhone = partner.publicPhone,
                pubPhotos = emptyList(),
                pubExistingPhotoBase64List = emptyList(),
                pubExtraDetails = emptyMap(),
                pubAssociatedPartnerId = "",
                pubAssociatedPartnerName = "",
                pubAssociatedPartnerLogo = "",
                pubLocationLink = "",
                pubSocialLink = "",
                pubIncludeWhatsapp = false,
                pubInvalidFields = emptySet(),
                isValidatedForPubPayment = false,
                pendingPublicationOutcome = null,
                pendingPublicationPartnerId = "",
                pendingPublicationFeeCfa = PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA
            )
        }
    }

    fun loadPublicationForEditing(publication: PartnerPublication) {
        _uiState.update {
            it.copy(
                selectedSpacePartnerId = publication.partnerId.ifBlank { it.selectedSpacePartnerId },
                editingPublicationId = publication.id,
                isResubmittingRejectedPub = false,
                pubCategoryTag = publication.categoryTag,
                pubTitle = publication.title,
                pubDescription = publication.description,
                pubHasPrice = publication.hasPrice,
                pubPriceText = publication.priceText,
                pubCity = publication.city,
                pubContactPhone = publication.contactPhone,
                pubPhotos = emptyList(),
                pubExistingPhotoBase64List = publication.photoDataList,
                pubExtraDetails = publication.extraDetails,
                pubAssociatedPartnerId = publication.associatedPartnerId,
                pubAssociatedPartnerName = publication.associatedPartnerName,
                pubAssociatedPartnerLogo = publication.associatedPartnerLogo,
                pubLocationLink = publication.locationLink,
                pubSocialLink = publication.socialLink,
                pubIncludeWhatsapp = publication.showWhatsapp,
                pubInvalidFields = emptySet(),
                isValidatedForPubPayment = false,
                pendingPublicationOutcome = null
            )
        }
    }

    fun loadRejectedPartnerPublicationForResubmit(publication: PartnerPublication) {
        _uiState.update {
            it.copy(
                selectedSpacePartnerId = publication.partnerId.ifBlank { it.selectedSpacePartnerId },
                editingPublicationId = publication.id,
                isResubmittingRejectedPub = true,
                pubCategoryTag = publication.categoryTag,
                pubTitle = publication.title,
                pubDescription = publication.description,
                pubHasPrice = publication.hasPrice,
                pubPriceText = publication.priceText,
                pubCity = publication.city,
                pubContactPhone = publication.contactPhone,
                pubPhotos = emptyList(),
                pubExistingPhotoBase64List = publication.photoDataList,
                pubExtraDetails = publication.extraDetails,
                pubAssociatedPartnerId = publication.associatedPartnerId,
                pubAssociatedPartnerName = publication.associatedPartnerName,
                pubAssociatedPartnerLogo = publication.associatedPartnerLogo,
                pubLocationLink = publication.locationLink,
                pubSocialLink = publication.socialLink,
                pubIncludeWhatsapp = publication.showWhatsapp,
                pubInvalidFields = emptySet(),
                isValidatedForPubPayment = false,
                pendingPublicationOutcome = null
            )
        }
    }

    fun resumePendingPublicationPayment(publication: PartnerPublication) {
        val fee = if (publication.feeCfa > 0L) {
            publication.feeCfa
        } else if (publication.showWhatsapp) {
            PartnershipFormConfig.PUBLICATION_WITH_WHATSAPP_FEE_CFA
        } else {
            PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA
        }
        _uiState.update {
            it.copy(
                selectedSpacePartnerId = publication.partnerId.ifBlank { it.selectedSpacePartnerId },
                pendingPublicationPartnerId = publication.partnerId,
                isValidatedForPubPayment = true,
                pubIncludeWhatsapp = publication.showWhatsapp,
                pendingPublicationFeeCfa = fee,
                pendingPublicationOutcome = PendingPublicationOutcome(
                    publicationId = publication.id,
                    paymentId = publication.paymentId
                ),
                pendingPublicationTitle = publication.title,
                pendingPublicationCategory = publication.categoryTag,
                pendingPublicationCompanyName = publication.companyName,
                pendingPublicationPriceSummary = if (publication.hasPrice && publication.priceText.isNotBlank()) {
                    formatAmountWithCfa(publication.priceText)
                } else {
                    ""
                },
                waveReferenceInput = ""
            )
        }
        viewModelScope.launch {
            _events.send(PartnershipEvent.NavigateToPartnershipPayment(PaymentFlowType.PARTNER_PUBLICATION))
        }
    }

    fun onPubCategoryChange(value: String) {
        _uiState.update { it.copy(pubCategoryTag = value, pubInvalidFields = it.pubInvalidFields - "category") }
    }

    fun onPubTitleChange(value: String) {
        _uiState.update { it.copy(pubTitle = value, pubInvalidFields = it.pubInvalidFields - "title") }
    }

    fun onPubDescriptionChange(value: String) {
        _uiState.update { it.copy(pubDescription = value, pubInvalidFields = it.pubInvalidFields - "description") }
    }

    fun onPubHasPriceChange(hasPrice: Boolean) {
        _uiState.update {
            it.copy(
                pubHasPrice = hasPrice,
                pubPriceText = if (hasPrice) it.pubPriceText else "",
                pubInvalidFields = it.pubInvalidFields - "price"
            )
        }
    }

    fun onPubPriceChange(value: String) {
        _uiState.update { it.copy(pubPriceText = value, pubInvalidFields = it.pubInvalidFields - "price") }
    }

    fun onPubCityChange(value: String) {
        _uiState.update { it.copy(pubCity = value) }
    }

    fun onPubPhoneChange(value: String) {
        _uiState.update { it.copy(pubContactPhone = value) }
    }

    fun onPubExtraDetailChange(key: String, value: String) {
        _uiState.update { state ->
            val updated = state.pubExtraDetails.toMutableMap().apply { put(key, value) }
            state.copy(pubExtraDetails = updated)
        }
    }

    fun onPubLocationLinkChange(value: String) {
        _uiState.update { it.copy(pubLocationLink = value) }
    }

    fun onPubSocialLinkChange(value: String) {
        _uiState.update { it.copy(pubSocialLink = value) }
    }

    fun onPubIncludeWhatsappChange(checked: Boolean) {
        _uiState.update { it.copy(pubIncludeWhatsapp = checked) }
    }

    fun onPubSelectAssociatedPartner(partner: PartnerPublicProfile) {
        _uiState.update {
            it.copy(
                pubAssociatedPartnerId = partner.partnerId,
                pubAssociatedPartnerName = partner.companyName,
                pubAssociatedPartnerLogo = partner.logoBase64
            )
        }
    }

    fun onPubClearAssociatedPartner() {
        _uiState.update {
            it.copy(
                pubAssociatedPartnerId = "",
                pubAssociatedPartnerName = "",
                pubAssociatedPartnerLogo = ""
            )
        }
    }

    fun addPubPhotos(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val resolver = context.contentResolver
        val current = _uiState.value.pubPhotos.toMutableList()
        val existingCount = _uiState.value.pubExistingPhotoBase64List.size
        for (uri in uris) {
            if (current.size + existingCount >= 3) break
            val mime = resolver.getType(uri)
            if (mime != null && !mime.startsWith("image/")) continue
            current.add(SelectedPhoto(uri = uri, displayName = "photo", sizeBytes = 0L))
        }
        _uiState.update {
            it.copy(
                pubPhotos = current,
                pubInvalidFields = if (current.isNotEmpty() || existingCount > 0) it.pubInvalidFields - "photos" else it.pubInvalidFields
            )
        }
    }

    fun removePubPhoto(index: Int) {
        _uiState.update { state ->
            if (index !in state.pubPhotos.indices) return@update state
            val updated = state.pubPhotos.toMutableList().apply { removeAt(index) }
            state.copy(pubPhotos = updated)
        }
    }

    fun removePubExistingPhoto(index: Int) {
        _uiState.update { state ->
            if (index !in state.pubExistingPhotoBase64List.indices) return@update state
            val updated = state.pubExistingPhotoBase64List.toMutableList().apply { removeAt(index) }
            state.copy(pubExistingPhotoBase64List = updated)
        }
    }

    fun submitOrEditPartnerPublication(
        context: Context,
        partner: PartnerPublicProfile,
        onEditSaved: () -> Unit
    ) {
        val state = _uiState.value
        if (state.isProcessingPubAction) return

        val invalid = linkedSetOf<String>()
        if (state.pubTitle.trim().length < 2) invalid.add("title")
        if (state.pubDescription.trim().length < 5) invalid.add("description")
        if (state.pubPhotos.isEmpty() && state.pubExistingPhotoBase64List.isEmpty()) invalid.add("photos")

        if (invalid.isNotEmpty()) {
            _uiState.update { it.copy(pubInvalidFields = invalid) }
            emitToast("Veuillez remplir tous les champs obligatoires de la publication.")
            return
        }

        val editingId = state.editingPublicationId
        if (editingId != null && !state.isResubmittingRejectedPub) {
            _uiState.update { it.copy(isProcessingPubAction = true) }
            viewModelScope.launch {
                val compressedNew = withContext(Dispatchers.IO) {
                    state.pubPhotos.mapNotNull { photo ->
                        ImageCompressionHelper.compressUriToBase64(context.applicationContext, photo.uri)
                    }
                }
                val finalPhotos = (state.pubExistingPhotoBase64List + compressedNew).take(3)
                if (finalPhotos.isEmpty()) {
                    _uiState.update { it.copy(isProcessingPubAction = false) }
                    emitToast("Veuillez conserver ou ajouter au moins une photo.")
                    return@launch
                }
                val formattedPrice = if (state.pubHasPrice && state.pubPriceText.trim().isNotEmpty()) {
                    formatAmountWithCfa(state.pubPriceText).take(80)
                } else {
                    ""
                }
                val effectiveHasPrice = formattedPrice.isNotEmpty()
                val res = repository.updatePartnerPublicationContent(
                    publicationId = editingId,
                    categoryTag = state.pubCategoryTag,
                    title = state.pubTitle,
                    description = state.pubDescription,
                    hasPrice = effectiveHasPrice,
                    priceText = formattedPrice,
                    city = state.pubCity.ifBlank { partner.city },
                    contactPhone = state.pubContactPhone.ifBlank { partner.publicPhone },
                    photoDataList = finalPhotos,
                    extraDetails = state.pubExtraDetails.filterValues { it.isNotBlank() },
                    associatedPartnerId = state.pubAssociatedPartnerId,
                    associatedPartnerName = state.pubAssociatedPartnerName,
                    associatedPartnerLogo = state.pubAssociatedPartnerLogo,
                    locationLink = state.pubLocationLink,
                    socialLink = state.pubSocialLink
                )
                _uiState.update { it.copy(isProcessingPubAction = false) }
                res.fold(
                    onSuccess = {
                        emitToast("Publication mise à jour avec succès !")
                        startNewPublicationDraft(partner)
                        onEditSaved()
                    },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Erreur lors de la modification.")
                    }
                )
            }
        } else {
            pendingPubConfirmationPartner = partner
            _uiState.update {
                it.copy(
                    pubInvalidFields = emptySet(),
                    pendingPrePaymentConfirmationFlow = PaymentFlowType.PARTNER_PUBLICATION
                )
            }
        }
    }

    fun dismissPrePaymentConfirmation() {
        pendingPubConfirmationPartner = null
        _uiState.update {
            it.copy(pendingPrePaymentConfirmationFlow = null)
        }
    }

    fun confirmPrePaymentAndProceed() {
        val state = _uiState.value
        when (state.pendingPrePaymentConfirmationFlow) {
            PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION -> {
                _uiState.update {
                    it.copy(
                        pendingPrePaymentConfirmationFlow = null,
                        invalidFormFieldIds = emptySet(),
                        isValidatedForSpacePayment = true,
                        pendingSpaceActivationOutcome = null,
                        waveReferenceInput = ""
                    )
                }
                viewModelScope.launch {
                    _events.send(
                        PartnershipEvent.NavigateToPartnershipPayment(
                            PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION
                        )
                    )
                }
            }
            PaymentFlowType.PARTNER_PUBLICATION -> {
                val partner = pendingPubConfirmationPartner
                pendingPubConfirmationPartner = null
                if (partner == null) {
                    _uiState.update { it.copy(pendingPrePaymentConfirmationFlow = null) }
                    return
                }
                val formattedPrice = if (state.pubHasPrice && state.pubPriceText.trim().isNotEmpty()) {
                    formatAmountWithCfa(state.pubPriceText).take(80)
                } else {
                    ""
                }
                val resolvedFee = state.currentPublicationFeeCfa(
                    configs = formConfigs.value,
                    partnerActivityType = PartnerActivityType.fromFirestore(partner.activityType)
                )
                _uiState.update {
                    it.copy(
                        pendingPrePaymentConfirmationFlow = null,
                        pubInvalidFields = emptySet(),
                        isValidatedForPubPayment = true,
                        selectedSpacePartnerId = partner.partnerId.ifBlank { it.selectedSpacePartnerId },
                        pendingPublicationPartnerId = partner.partnerId,
                        pendingPublicationOutcome = null,
                        pendingPublicationFeeCfa = resolvedFee,
                        pendingPublicationTitle = state.pubTitle.trim(),
                        pendingPublicationCategory = state.pubCategoryTag.trim(),
                        pendingPublicationCompanyName = partner.companyName,
                        pendingPublicationPriceSummary = formattedPrice,
                        waveReferenceInput = ""
                    )
                }
                viewModelScope.launch {
                    _events.send(PartnershipEvent.NavigateToPartnershipPayment(PaymentFlowType.PARTNER_PUBLICATION))
                }
            }
            else -> {
                pendingPubConfirmationPartner = null
                _uiState.update { it.copy(pendingPrePaymentConfirmationFlow = null) }
            }
        }
    }

    fun createPendingPublicationAndOpenWave(
        context: Context,
        partner: PartnerPublicProfile,
        ownerPhone: String = ""
    ) {
        val state = _uiState.value
        if (state.isProcessingPubAction || state.pendingPublicationOutcome != null) return

        val resolvedFee = state.currentPublicationFeeCfa(
            configs = formConfigs.value,
            partnerActivityType = PartnerActivityType.fromFirestore(partner.activityType)
        )
        val resolvedOwnerPhone = ownerPhone.trim().ifBlank { partner.publicPhone }
        val showWhatsapp = state.pubIncludeWhatsapp

        _uiState.update { it.copy(isProcessingPubAction = true) }
        viewModelScope.launch {
            val compressedNew = withContext(Dispatchers.IO) {
                state.pubPhotos.mapNotNull { photo ->
                    ImageCompressionHelper.compressUriToBase64(context.applicationContext, photo.uri)
                }
            }
            val finalPhotos = (state.pubExistingPhotoBase64List + compressedNew).take(3)
            if (finalPhotos.isEmpty()) {
                _uiState.update { it.copy(isProcessingPubAction = false) }
                emitToast("Impossible de préparer les photos sélectionnées.")
                return@launch
            }
            val formattedPrice = if (state.pubHasPrice && state.pubPriceText.trim().isNotEmpty()) {
                formatAmountWithCfa(state.pubPriceText).take(80)
            } else {
                ""
            }
            val effectiveHasPrice = formattedPrice.isNotEmpty()
            val resubmitId = if (state.isResubmittingRejectedPub) state.editingPublicationId else null
            val res = if (!resubmitId.isNullOrBlank()) {
                repository.resubmitPendingPartnerPublication(
                    publicationId = resubmitId,
                    partner = partner,
                    categoryTag = state.pubCategoryTag,
                    title = state.pubTitle,
                    description = state.pubDescription,
                    hasPrice = effectiveHasPrice,
                    priceText = formattedPrice,
                    city = state.pubCity.ifBlank { partner.city },
                    contactPhone = state.pubContactPhone.ifBlank { partner.publicPhone },
                    photoDataList = finalPhotos,
                    extraDetails = state.pubExtraDetails.filterValues { it.isNotBlank() },
                    associatedPartnerId = state.pubAssociatedPartnerId,
                    associatedPartnerName = state.pubAssociatedPartnerName,
                    associatedPartnerLogo = state.pubAssociatedPartnerLogo,
                    locationLink = state.pubLocationLink,
                    socialLink = state.pubSocialLink,
                    ownerPhone = resolvedOwnerPhone,
                    showWhatsapp = showWhatsapp
                )
            } else {
                repository.createPendingPartnerPublication(
                    partner = partner,
                    categoryTag = state.pubCategoryTag,
                    title = state.pubTitle,
                    description = state.pubDescription,
                    hasPrice = effectiveHasPrice,
                    priceText = formattedPrice,
                    city = state.pubCity.ifBlank { partner.city },
                    contactPhone = state.pubContactPhone.ifBlank { partner.publicPhone },
                    photoDataList = finalPhotos,
                    extraDetails = state.pubExtraDetails.filterValues { it.isNotBlank() },
                    associatedPartnerId = state.pubAssociatedPartnerId,
                    associatedPartnerName = state.pubAssociatedPartnerName,
                    associatedPartnerLogo = state.pubAssociatedPartnerLogo,
                    locationLink = state.pubLocationLink,
                    socialLink = state.pubSocialLink,
                    ownerPhone = resolvedOwnerPhone,
                    showWhatsapp = showWhatsapp
                )
            }
            res.fold(
                onSuccess = { outcome ->
                    _uiState.update {
                        it.copy(
                            isProcessingPubAction = false,
                            pendingPublicationPartnerId = partner.partnerId,
                            pendingPublicationOutcome = outcome,
                            pendingPublicationFeeCfa = resolvedFee
                        )
                    }
                    emitToast("Publication enregistrée en attente. Réglez $resolvedFee F CFA sur Wave puis validez.")
                    _events.send(
                        PartnershipEvent.OpenWavePaymentUrl(resolvedFee.toInt())
                    )
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isProcessingPubAction = false) }
                    emitToast(err.localizedMessage ?: "Erreur lors de l'enregistrement de la publication.")
                }
            )
        }
    }

    fun confirmPendingPublicationWave() {
        val state = _uiState.value
        val outcome = state.pendingPublicationOutcome ?: return
        val ref = state.waveReferenceInput.trim()
        if (ref.length < 4) {
            emitToast("Veuillez saisir votre référence de transaction Wave (4 caractères minimum).")
            return
        }
        if (state.isConfirmingWavePayment) return

        val feePaid = state.pendingPublicationFeeCfa
        _uiState.update { it.copy(isConfirmingWavePayment = true) }
        viewModelScope.launch {
            val res = repository.confirmPublicationWavePayment(
                publicationId = outcome.publicationId,
                paymentId = outcome.paymentId,
                waveReference = ref
            )
            res.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isConfirmingWavePayment = false,
                            isValidatedForPubPayment = false,
                            editingPublicationId = null,
                            isResubmittingRejectedPub = false,
                            pendingPublicationOutcome = null,
                            pendingPublicationPartnerId = "",
                            pendingPublicationFeeCfa = PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA,
                            waveReferenceInput = "",
                            pubCategoryTag = "",
                            pubTitle = "",
                            pubDescription = "",
                            pubHasPrice = true,
                            pubPriceText = "",
                            pubPhotos = emptyList(),
                            pubExistingPhotoBase64List = emptyList(),
                            pubExtraDetails = emptyMap(),
                            pubAssociatedPartnerId = "",
                            pubAssociatedPartnerName = "",
                            pubAssociatedPartnerLogo = "",
                            pubLocationLink = "",
                            pubSocialLink = "",
                            pubIncludeWhatsapp = false
                        )
                    }
                    emitToast("Paiement de $feePaid F CFA confirmé ! Votre publication est EN ATTENTE DE VALIDATION par l'administrateur.")
                    _events.send(PartnershipEvent.NavigateAfterPublicationConfirmed)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isConfirmingWavePayment = false) }
                    emitToast(err.localizedMessage ?: "Erreur lors de la confirmation du paiement.")
                }
            )
        }
    }

    fun payPublicationWithWallet(
        context: Context,
        partner: PartnerPublicProfile,
        walletPartnerId: String,
        ownerPhone: String = ""
    ) {
        val state = _uiState.value
        if (state.isPayingWithWallet || state.isProcessingPubAction || state.isConfirmingWavePayment) return

        val pendingOutcome = state.pendingPublicationOutcome
        val resolvedFee = if (pendingOutcome != null) {
            state.pendingPublicationFeeCfa
        } else {
            state.currentPublicationFeeCfa(
                configs = formConfigs.value,
                partnerActivityType = PartnerActivityType.fromFirestore(partner.activityType)
            )
        }
        val resolvedOwnerPhone = ownerPhone.trim().ifBlank { partner.publicPhone }
        val showWhatsapp = state.pubIncludeWhatsapp
        _uiState.update { it.copy(isPayingWithWallet = true) }
        viewModelScope.launch {
            val finalPhotos = if (pendingOutcome == null) {
                val compressedNew = withContext(Dispatchers.IO) {
                    state.pubPhotos.mapNotNull { photo ->
                        ImageCompressionHelper.compressUriToBase64(context.applicationContext, photo.uri)
                    }
                }
                val combined = (state.pubExistingPhotoBase64List + compressedNew).take(3)
                if (combined.isEmpty()) {
                    _uiState.update { it.copy(isPayingWithWallet = false) }
                    emitToast("Impossible de préparer les photos sélectionnées.")
                    return@launch
                }
                combined
            } else {
                emptyList()
            }

            val resubmitId = if (pendingOutcome == null && state.isResubmittingRejectedPub) {
                state.editingPublicationId
            } else {
                null
            }

            val formattedPrice = if (state.pubHasPrice && state.pubPriceText.trim().isNotEmpty()) {
                formatAmountWithCfa(state.pubPriceText).take(80)
            } else {
                ""
            }
            val effectiveHasPrice = formattedPrice.isNotEmpty()
            val res = repository.payPartnerPublicationWithWallet(
                walletPartnerId = walletPartnerId,
                partner = partner,
                categoryTag = state.pubCategoryTag,
                title = state.pubTitle,
                description = state.pubDescription,
                hasPrice = effectiveHasPrice,
                priceText = formattedPrice,
                city = state.pubCity.ifBlank { partner.city },
                contactPhone = state.pubContactPhone.ifBlank { partner.publicPhone },
                photoDataList = finalPhotos,
                extraDetails = state.pubExtraDetails.filterValues { it.isNotBlank() },
                existingPendingPublicationId = pendingOutcome?.publicationId,
                existingPendingPaymentId = pendingOutcome?.paymentId,
                resubmitRejectedPublicationId = resubmitId,
                associatedPartnerId = state.pubAssociatedPartnerId,
                associatedPartnerName = state.pubAssociatedPartnerName,
                associatedPartnerLogo = state.pubAssociatedPartnerLogo,
                locationLink = state.pubLocationLink,
                socialLink = state.pubSocialLink,
                ownerPhone = resolvedOwnerPhone,
                showWhatsapp = showWhatsapp
            )
            res.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isPayingWithWallet = false,
                            isValidatedForPubPayment = false,
                            editingPublicationId = null,
                            isResubmittingRejectedPub = false,
                            pendingPublicationOutcome = null,
                            pendingPublicationPartnerId = "",
                            pendingPublicationFeeCfa = PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA,
                            waveReferenceInput = "",
                            pubCategoryTag = "",
                            pubTitle = "",
                            pubDescription = "",
                            pubHasPrice = true,
                            pubPriceText = "",
                            pubPhotos = emptyList(),
                            pubExistingPhotoBase64List = emptyList(),
                            pubExtraDetails = emptyMap(),
                            pubAssociatedPartnerId = "",
                            pubAssociatedPartnerName = "",
                            pubAssociatedPartnerLogo = "",
                            pubLocationLink = "",
                            pubSocialLink = "",
                            pubIncludeWhatsapp = false
                        )
                    }
                    emitToast("Paiement de $resolvedFee F CFA effectué avec votre portefeuille ! Votre publication a été validée et mise en ligne automatiquement.")
                    _events.send(PartnershipEvent.NavigateAfterPublicationConfirmed)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isPayingWithWallet = false) }
                    if (err is InsufficientWalletBalanceException) {
                        _events.send(
                            PartnershipEvent.InsufficientWalletBalance(
                                availableCfa = err.availableCfa,
                                requiredCfa = err.requiredCfa
                            )
                        )
                    } else {
                        emitToast(err.localizedMessage ?: "Erreur lors du paiement par portefeuille.")
                    }
                }
            )
        }
    }

    fun deletePublication(publicationId: String) {
        viewModelScope.launch {
            repository.deletePartnerPublication(publicationId).fold(
                onSuccess = {
                    _uiState.update { state ->
                        if (state.editingPublicationId == publicationId) {
                            state.copy(
                                editingPublicationId = null,
                                isResubmittingRejectedPub = false,
                                pendingPublicationOutcome = null,
                                isValidatedForPubPayment = false
                            )
                        } else {
                            state
                        }
                    }
                    emitToast("Publication supprimée.")
                },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression impossible.") }
            )
        }
    }

    fun deleteMyRefusedPartnershipRequest(partnerId: String) = deleteMyPartnershipDossier(partnerId)

    fun deleteMyPartnershipDossier(partnerId: String, onDeleted: () -> Unit = {}) {
        if (partnerId.isBlank()) return
        viewModelScope.launch {
            repository.deletePartnershipDossier(partnerId, isAdminOverride = false).fold(
                onSuccess = {
                    _uiState.update { state ->
                        val resetEdit = state.editingRejectedPartnerId == partnerId
                        val resetSpace = state.selectedSpacePartnerId == partnerId
                        state.copy(
                            editingRejectedPartnerId = if (resetEdit) null else state.editingRejectedPartnerId,
                            existingActivationPaymentId = if (resetEdit) "" else state.existingActivationPaymentId,
                            existingActivationPaymentStatus = if (resetEdit) "" else state.existingActivationPaymentStatus,
                            existingActivationFeeCfa = if (resetEdit) 0L else state.existingActivationFeeCfa,
                            formFieldValues = if (resetEdit) emptyMap() else state.formFieldValues,
                            invalidFormFieldIds = if (resetEdit) emptySet() else state.invalidFormFieldIds,
                            allowPublicGmail = if (resetEdit) false else state.allowPublicGmail,
                            logoBase64 = if (resetEdit) "" else state.logoBase64,
                            spaceRequested = if (resetEdit) false else state.spaceRequested,
                            pendingSpaceActivationOutcome = if (resetEdit) null else state.pendingSpaceActivationOutcome,
                            isValidatedForSpacePayment = if (resetEdit) false else state.isValidatedForSpacePayment,
                            selectedSpacePartnerId = if (resetSpace) null else state.selectedSpacePartnerId
                        )
                    }
                    emitToast("Dossier partenaire supprimé définitivement.")
                    onDeleted()
                },
                onFailure = { err ->
                    emitToast(err.localizedMessage ?: "Suppression impossible.")
                }
            )
        }
    }

    fun deleteMyPayment(paymentId: String) {
        if (paymentId.isBlank()) return
        viewModelScope.launch {
            repository.deletePartnershipPayment(paymentId, isAdminOverride = false).fold(
                onSuccess = { emitToast("Dossier de paiement supprimé.") },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression du paiement impossible.") }
            )
        }
    }

    fun deleteWalletTransaction(transactionId: String) {
        if (transactionId.isBlank()) return
        viewModelScope.launch {
            repository.deleteWalletTransaction(transactionId, isAdminOverride = false).fold(
                onSuccess = { emitToast("Élément supprimé de l'historique.") },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression impossible.") }
            )
        }
    }

    private val inFlightAdminActions = mutableSetOf<String>()

    // ---- Admin Actions ----

    fun adminDeleteRefusedPartnershipRequest(partnerId: String) = adminDeletePartnershipDossier(partnerId)

    fun adminDeletePartnershipDossier(partnerId: String) {
        if (partnerId.isBlank()) return
        val actionKey = "del_req_$partnerId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                repository.deletePartnershipDossier(partnerId, isAdminOverride = true).fold(
                    onSuccess = {
                        if (_selectedPublicPartnerId.value == partnerId) {
                            _selectedPublicPartnerId.value = null
                        }
                        _uiState.update { state ->
                            val resetEdit = state.editingRejectedPartnerId == partnerId
                            val resetSpace = state.selectedSpacePartnerId == partnerId
                            state.copy(
                                editingRejectedPartnerId = if (resetEdit) null else state.editingRejectedPartnerId,
                                existingActivationPaymentId = if (resetEdit) "" else state.existingActivationPaymentId,
                                existingActivationPaymentStatus = if (resetEdit) "" else state.existingActivationPaymentStatus,
                                existingActivationFeeCfa = if (resetEdit) 0L else state.existingActivationFeeCfa,
                                pendingSpaceActivationOutcome = if (resetEdit) null else state.pendingSpaceActivationOutcome,
                                isValidatedForSpacePayment = if (resetEdit) false else state.isValidatedForSpacePayment,
                                selectedSpacePartnerId = if (resetSpace) null else state.selectedSpacePartnerId
                            )
                        }
                        emitToast("Dossier partenaire supprimé définitivement.")
                    },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDecideRequest(
        partnerId: String,
        accept: Boolean,
        adminNote: String,
        enableSpaceAlso: Boolean,
        rejectionReason: String = "",
        rejectionMessage: String = ""
    ) {
        val actionKey = "req_$partnerId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                repository.adminDecideRequest(
                    partnerId = partnerId,
                    accept = accept,
                    adminNote = adminNote,
                    enableSpaceAlso = enableSpaceAlso,
                    rejectionReason = rejectionReason,
                    rejectionMessage = rejectionMessage
                ).fold(
                    onSuccess = {
                        emitToast(if (accept) "Demande de partenariat acceptée !" else "Demande refusée avec motif envoyé.")
                    },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Action impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDecidePartnerPublication(
        publicationId: String,
        accept: Boolean,
        rejectionReason: String = "",
        rejectionMessage: String = ""
    ) {
        val actionKey = "pub_$publicationId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                repository.adminDecidePartnerPublication(
                    publicationId = publicationId,
                    accept = accept,
                    rejectionReason = rejectionReason,
                    rejectionMessage = rejectionMessage
                ).fold(
                    onSuccess = {
                        emitToast(if (accept) "Publication partenaire acceptée et mise en ligne !" else "Publication partenaire refusée.")
                    },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Action impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDecideProvider(
        providerId: String,
        accept: Boolean,
        rejectionReason: String = "",
        rejectionMessage: String = ""
    ) {
        val relRepo = relationRepository ?: run {
            emitToast("Service de modération indisponible.")
            return
        }
        val actionKey = "prov_$providerId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.adminDecideProvider(
                    providerId = providerId,
                    accept = accept,
                    rejectionReason = rejectionReason,
                    rejectionMessage = rejectionMessage
                ).fold(
                    onSuccess = {
                        emitToast(if (accept) "Profil prestataire accepté et mis en ligne !" else "Profil prestataire refusé.")
                    },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Action impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDecideBoutiqueListing(
        listingId: String,
        accept: Boolean,
        rejectionReason: String = "",
        rejectionMessage: String = ""
    ) {
        val relRepo = relationRepository ?: run {
            emitToast("Service de modération indisponible.")
            return
        }
        val actionKey = "bout_$listingId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.adminDecideBoutiqueListing(
                    listingId = listingId,
                    accept = accept,
                    rejectionReason = rejectionReason,
                    rejectionMessage = rejectionMessage
                ).fold(
                    onSuccess = {
                        emitToast(if (accept) "Annonce Boutique acceptée et mise en ligne !" else "Annonce Boutique refusée.")
                    },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Action impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDeleteProvider(providerId: String) {
        val relRepo = relationRepository ?: run {
            emitToast("Service de modération indisponible.")
            return
        }
        val actionKey = "del_prov_$providerId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.deleteProvider(providerId, isAdminOverride = true).fold(
                    onSuccess = { emitToast("Publication prestataire supprimée.") },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDeleteBoutiqueListing(listingId: String) {
        val relRepo = relationRepository ?: run {
            emitToast("Service de modération indisponible.")
            return
        }
        val actionKey = "del_bout_$listingId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.deleteBoutiqueListing(listingId, isAdminOverride = true).fold(
                    onSuccess = { emitToast("Annonce Boutique supprimée.") },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDecideProfessionalStudy(
        studyId: String,
        accept: Boolean,
        rejectionReason: String = "",
        rejectionMessage: String = ""
    ) {
        val relRepo = relationRepository ?: run {
            emitToast("Service de modération indisponible.")
            return
        }
        val actionKey = "study_$studyId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.adminDecideProfessionalStudy(
                    studyId = studyId,
                    accept = accept,
                    rejectionReason = rejectionReason,
                    rejectionMessage = rejectionMessage
                ).fold(
                    onSuccess = {
                        emitToast(if (accept) "Profil professionnel accepté et mis en ligne !" else "Dossier professionnel refusé.")
                    },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Action impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDeleteProfessionalStudy(studyId: String) {
        val relRepo = relationRepository ?: run {
            emitToast("Service de modération indisponible.")
            return
        }
        val actionKey = "del_study_$studyId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.deleteProfessionalStudy(studyId, isAdminOverride = true).fold(
                    onSuccess = { emitToast("Dossier professionnel supprimé.") },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminSetPartnerStatus(partnerId: String, publicActive: Boolean, spaceEnabled: Boolean) {
        val actionKey = "status_$partnerId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                repository.adminSetPartnerStatus(partnerId, publicActive, spaceEnabled).fold(
                    onSuccess = { emitToast("Statut du partenaire mis à jour.") },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Mise à jour impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminUpdatePartnerPublicInfo(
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
        privateGmailFallback: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.adminUpdatePartnerPublicInfo(
                partner = partner,
                companyName = companyName,
                activityLabel = activityLabel,
                city = city,
                publicDescription = publicDescription,
                offeredServices = offeredServices,
                offeredProducts = offeredProducts,
                publicPhone = publicPhone,
                website = website,
                otherContacts = otherContacts,
                allowPublicGmail = allowPublicGmail,
                privateGmailFallback = privateGmailFallback
            ).fold(
                onSuccess = {
                    emitToast("Informations publiques mises à jour.")
                    onDone()
                },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Modification impossible.") }
            )
        }
    }

    fun updatePartnerPublicationDescription(
        publicationId: String,
        description: String,
        successMsg: String,
        errorFormat: String,
        onResult: (Boolean) -> Unit
    ) {
        if (publicationId.isBlank()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            repository.updatePartnerPublicationDescription(
                publicationId = publicationId,
                description = description
            ).fold(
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

    fun updatePartnerPublicDescriptions(
        partnerId: String,
        publicDescription: String,
        offeredServices: String,
        offeredProducts: String,
        successMsg: String,
        errorFormat: String,
        onResult: (Boolean) -> Unit
    ) {
        if (partnerId.isBlank()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            repository.updatePartnerPublicDescriptions(
                partnerId = partnerId,
                publicDescription = publicDescription,
                offeredServices = offeredServices,
                offeredProducts = offeredProducts
            ).fold(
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

    fun adminTogglePublicationHidden(publication: PartnerPublication) {
        val actionKey = "hide_${publication.id}"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                repository.adminSetPublicationHidden(publication.id, !publication.hiddenByAdmin).fold(
                    onSuccess = {
                        emitToast(if (!publication.hiddenByAdmin) "Publication masquée." else "Publication rétablie.")
                    },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Action impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminConfirmOrRejectPayment(
        payment: PartnershipPayment,
        confirm: Boolean,
        rejectionReason: String = ""
    ) {
        val actionKey = "pay_${payment.id}"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                repository.adminConfirmOrRejectPayment(
                    payment = payment,
                    confirm = confirm,
                    referenceNote = rejectionReason
                ).fold(
                    onSuccess = {
                        emitToast(
                            if (confirm) "Paiement confirmé !"
                            else "Paiement refusé et notification envoyée à l'utilisateur."
                        )
                    },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Opération impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDeletePayment(paymentId: String) {
        if (paymentId.isBlank()) return
        val actionKey = "del_pay_$paymentId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                repository.deletePartnershipPayment(paymentId, isAdminOverride = true).fold(
                    onSuccess = { emitToast("Paiement supprimé.") },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression du paiement impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminSaveFormConfig(
        activityType: PartnerActivityType,
        fields: List<PartnershipFormFieldSpec>,
        spaceActivationFeeCfa: Long,
        publicationFeeCfa: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.adminSaveFormConfig(
                activityType = activityType,
                fields = fields,
                spaceActivationFeeCfa = spaceActivationFeeCfa,
                publicationFeeCfa = publicationFeeCfa
            ).fold(
                onSuccess = {
                    emitToast("Configuration du formulaire enregistrée !")
                    onDone()
                },
                onFailure = { err -> emitToast(err.localizedMessage ?: "Enregistrement impossible.") }
            )
        }
    }

    private fun processIncomingAdminThreadAlerts(threads: List<AssistantThread>) {
        if (!hasInitializedAdminThreadsSnapshot) {
            hasInitializedAdminThreadsSnapshot = true
            threads.forEach { thread ->
                val uid = thread.userId.ifBlank { thread.id }
                if (uid.isNotBlank()) {
                    seenAdminThreadFingerprints[uid] = threadFingerprint(thread)
                }
            }
            return
        }

        threads.forEach { thread ->
            val uid = thread.userId.ifBlank { thread.id }
            if (uid.isBlank()) return@forEach
            val fp = threadFingerprint(thread)
            val prevFp = seenAdminThreadFingerprints.put(uid, fp)
            if (prevFp != fp &&
                thread.unreadCountForAdmin > 0L &&
                thread.lastSenderRole == AssistantSenderRole.USER &&
                ActiveChatTracker.activeAdminThreadUserId != uid
            ) {
                _incomingAdminAssistantAlerts.trySend(
                    IncomingAdminAssistantAlert(
                        threadUserId = uid,
                        messageId = "${uid}_${thread.updatedAt?.seconds ?: System.currentTimeMillis()}",
                        senderName = thread.userName.ifBlank { thread.lastSenderName }.ifBlank { "Utilisateur" },
                        body = thread.lastMessageText
                    )
                )
            }
        }
    }

    private fun threadFingerprint(thread: AssistantThread): String {
        val sec = thread.updatedAt?.seconds ?: 0L
        val nano = thread.updatedAt?.nanoseconds ?: 0
        return "${sec}_${nano}_${thread.lastSenderRole}_${thread.lastMessageText}_${thread.unreadCountForAdmin}"
    }

    fun openAdminAssistantThread(userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        _selectedAdminAssistantThreadUserId.value = cleanUid
        ActiveChatTracker.activeAdminThreadUserId = cleanUid
        val relRepo = relationRepository ?: return
        viewModelScope.launch {
            relRepo.markAssistantThreadReadByAdmin(cleanUid)
        }
    }

    fun closeAdminAssistantThread() {
        _selectedAdminAssistantThreadUserId.value = null
        ActiveChatTracker.activeAdminThreadUserId = null
    }

    fun adminReplyInAssistantThread(
        targetUserId: String,
        messageKind: String,
        title: String,
        body: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        val relRepo = relationRepository ?: run {
            emitToast("Service d'envoi indisponible.")
            onDone(false)
            return
        }
        val cleanUid = targetUserId.trim()
        if (cleanUid.isEmpty()) {
            onDone(false)
            return
        }
        val actionKey = "assistant_admin_reply_$cleanUid"
        if (!inFlightAdminActions.add(actionKey)) {
            onDone(false)
            return
        }
        val fallbackUser = adminUserDirectory.value.firstOrNull {
            it.userId == cleanUid || it.id == cleanUid
        }
        viewModelScope.launch {
            var succeeded = false
            try {
                relRepo.sendAdminAssistantReply(
                    targetUserId = cleanUid,
                    fallbackUser = fallbackUser,
                    messageKind = messageKind,
                    title = title,
                    body = body
                ).fold(
                    onSuccess = { succeeded = true },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Échec de l'envoi de la réponse.")
                    }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
                onDone(succeeded)
            }
        }
    }

    fun adminSendAssistantMessage(
        targetType: String,
        recipientUids: List<String>,
        recipientLabels: List<String>,
        messageKind: String,
        title: String,
        body: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        val relRepo = relationRepository ?: run {
            emitToast("Service d'envoi indisponible.")
            onDone(false)
            return
        }
        val actionKey = "assistant_admin_send"
        if (!inFlightAdminActions.add(actionKey)) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            var succeeded = false
            try {
                relRepo.sendAdminAssistantBroadcastToThreads(
                    targetType = targetType,
                    selectedUserIds = recipientUids,
                    userDirectoryEntries = adminUserDirectory.value,
                    existingThreads = adminAssistantThreads.value,
                    messageKind = messageKind,
                    title = title,
                    body = body
                ).fold(
                    onSuccess = { count ->
                        succeeded = true
                        val successMsg = when {
                            targetType == AssistantAdminTargetType.ALL &&
                                messageKind == AssistantAdminMessageKind.ANNONCE_IMPORTANTE ->
                                "Annonce importante envoyée à tous les utilisateurs ($count) !"
                            targetType == AssistantAdminTargetType.ALL ->
                                "Message envoyé à tous les utilisateurs ($count) via l'Assistant FILANT225 !"
                            else ->
                                "Message envoyé à $count utilisateur(s) via l'Assistant FILANT225 !"
                        }
                        emitToast(successMsg)
                    },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Envoi impossible.")
                    }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
                onDone(succeeded)
            }
        }
    }

    fun adminDeleteAssistantThread(userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isEmpty()) return
        val relRepo = relationRepository ?: run {
            emitToast("Service indisponible.")
            return
        }
        val actionKey = "del_asst_thread_$cleanUid"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.deleteAssistantThread(threadUserId = cleanUid, isAdminOverride = true).fold(
                    onSuccess = {
                        if (_selectedAdminAssistantThreadUserId.value == cleanUid) {
                            closeAdminAssistantThread()
                        }
                        emitToast("Discussion supprimée.")
                    },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDeleteAssistantMessage(userId: String, messageId: String) {
        val cleanUid = userId.trim()
        val cleanMsgId = messageId.trim()
        if (cleanUid.isEmpty() || cleanMsgId.isEmpty()) return
        val relRepo = relationRepository ?: run {
            emitToast("Service indisponible.")
            return
        }
        val actionKey = "del_asst_msg_${cleanUid}_$cleanMsgId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.deleteAssistantMessage(
                    threadUserId = cleanUid,
                    messageId = cleanMsgId,
                    isAdminOverride = true
                ).fold(
                    onSuccess = { emitToast("Message supprimé.") },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDeleteAssistantBroadcast(messageId: String) {
        val cleanMsgId = messageId.trim()
        if (cleanMsgId.isEmpty()) return
        val relRepo = relationRepository ?: run {
            emitToast("Service indisponible.")
            return
        }
        val actionKey = "del_asst_bc_$cleanMsgId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.deleteAdminAssistantBroadcastMessage(cleanMsgId).fold(
                    onSuccess = { emitToast("Annonce supprimée.") },
                    onFailure = { err -> emitToast(err.localizedMessage ?: "Suppression impossible.") }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminDecideIdentitySubmission(
        targetUserId: String,
        accept: Boolean,
        rejectionReason: String = ""
    ) {
        val cleanUid = targetUserId.trim()
        if (cleanUid.isEmpty()) return
        val relRepo = relationRepository ?: run {
            emitToast("Service de modération indisponible.")
            return
        }
        val actionKey = "id_review_$cleanUid"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.adminDecideIdentitySubmission(
                    targetUserId = cleanUid,
                    accept = accept,
                    rejectionReason = rejectionReason
                ).fold(
                    onSuccess = {
                        emitToast(
                            if (accept) "Pièce d'identité validée !" else "Pièce d'identité refusée."
                        )
                    },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Décision impossible.")
                    }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminMarkBoostInProgress(boostId: String) {
        val cleanId = boostId.trim()
        if (cleanId.isEmpty()) return
        val relRepo = relationRepository ?: run {
            emitToast("Service de gestion indisponible.")
            return
        }
        val actionKey = "boost_in_progress_$cleanId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.adminMarkBoostInProgress(cleanId).fold(
                    onSuccess = {
                        emitToast("Statut mis à jour : BOOSTAGE EN COURS.")
                    },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Mise à jour du boostage impossible.")
                    }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminCompleteBoostWithUrl(
        boostId: String,
        finalUrl: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        val cleanId = boostId.trim()
        if (cleanId.isEmpty()) {
            onDone(false)
            return
        }
        val relRepo = relationRepository ?: run {
            emitToast("Service de gestion indisponible.")
            onDone(false)
            return
        }
        val actionKey = "boost_complete_$cleanId"
        if (!inFlightAdminActions.add(actionKey)) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            var succeeded = false
            try {
                relRepo.adminCompleteBoostWithUrl(cleanId, finalUrl).fold(
                    onSuccess = {
                        succeeded = true
                        emitToast("Boostage validé et lien envoyé à l'utilisateur !")
                    },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Validation du boostage impossible.")
                    }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
                onDone(succeeded)
            }
        }
    }

    fun adminRejectBoostPayment(
        boostId: String,
        rejectionReason: String
    ) {
        val cleanId = boostId.trim()
        if (cleanId.isEmpty()) return
        val relRepo = relationRepository ?: run {
            emitToast("Service de gestion indisponible.")
            return
        }
        val actionKey = "boost_reject_$cleanId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.adminRejectBoostPayment(cleanId, rejectionReason).fold(
                    onSuccess = {
                        emitToast("Paiement refusé et notification envoyée à l'utilisateur.")
                    },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Refus du paiement impossible.")
                    }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun startEditRejectedPartnershipFromDossier(
        partnerId: String,
        paymentId: String = "",
        amountCfa: Long = 0L,
        onUnavailable: () -> Unit
    ) {
        val req = myRequests.value.firstOrNull {
            it.partnerId == partnerId || it.id == partnerId
        }
        if (req == null) {
            onUnavailable()
            return
        }
        val priv = myPrivateProfiles.value.firstOrNull { it.partnerId == partnerId || it.id == partnerId }
        val pub = myPublicProfiles.value.firstOrNull { it.partnerId == partnerId || it.id == partnerId }
        val space = mySpaces.value.firstOrNull { it.partnerId == partnerId || it.id == partnerId }
        val pay = myPayments.value.firstOrNull {
            (paymentId.isNotBlank() && it.id == paymentId) ||
                (it.partnerId == partnerId && it.status == PartnershipPaymentStatus.REJETE.firestoreValue)
        }
        val resolvedAmount = pay?.amountCfa?.takeIf { it > 0L }
            ?: req.activationFeeCfa.takeIf { it > 0L }
            ?: amountCfa
        val isLateSpaceActivation = req.status == PartnershipRequestStatus.ACCEPTEE.firestoreValue ||
            (pay?.type == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue &&
                resolvedAmount == PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA)
        if (isLateSpaceActivation) {
            loadPartnershipForSpaceActivation(req, priv, pub, space)
            return
        }
        val resolvedPayId = space?.activationPaymentId?.ifBlank { pay?.id.orEmpty() }
            ?: pay?.id.orEmpty()
        val resolvedPayStatus = space?.activationPaymentStatus?.ifBlank { pay?.status.orEmpty() }
            ?: pay?.status.orEmpty()
        val effectiveSpaceRequested = req.spaceRequested ||
            pay?.type == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue
        val (type, values) = prefillValuesFromPartnerDocs(req, priv, pub)
        _uiState.update {
            it.copy(
                selectedActivityType = type,
                formFieldValues = values,
                invalidFormFieldIds = emptySet(),
                allowPublicGmail = priv?.allowPublicGmail ?: pub?.allowPublicGmail ?: false,
                logoBase64 = pub?.logoBase64.orEmpty(),
                spaceRequested = effectiveSpaceRequested,
                editingRejectedPartnerId = req.partnerId,
                activatingSpaceForPartnerId = null,
                activatingSpacePartnerIsAccepted = false,
                existingActivationPaymentId = resolvedPayId,
                existingActivationPaymentStatus = resolvedPayStatus,
                existingActivationFeeCfa = resolvedAmount,
                isValidatedForSpacePayment = false,
                pendingSpaceActivationOutcome = null
            )
        }
        viewModelScope.launch {
            _events.send(PartnershipEvent.NavigateToPartnershipForm)
        }
    }

    fun startRetryRejectedPartnershipPayment(
        paymentId: String,
        partnerId: String,
        amountCfa: Long,
        onUnavailable: () -> Unit
    ) {
        val pay = myPayments.value.firstOrNull {
            (paymentId.isNotBlank() && it.id == paymentId) ||
                (partnerId.isNotBlank() && it.partnerId == partnerId &&
                    it.status == PartnershipPaymentStatus.REJETE.firestoreValue)
        }
        val resolvedPartnerId = partnerId.ifBlank { pay?.partnerId.orEmpty() }
        val req = myRequests.value.firstOrNull {
            it.partnerId == resolvedPartnerId || it.id == resolvedPartnerId
        }
        val space = mySpaces.value.firstOrNull {
            it.partnerId == resolvedPartnerId || it.id == resolvedPartnerId
        }
        val resolvedPaymentId = paymentId.ifBlank { pay?.id.orEmpty() }
            .ifBlank { space?.activationPaymentId.orEmpty() }
        if (resolvedPartnerId.isBlank() || resolvedPaymentId.isBlank() || (pay == null && space == null)) {
            onUnavailable()
            return
        }
        val currentStatus = pay?.status?.ifBlank { space?.activationPaymentStatus.orEmpty() }
            ?: space?.activationPaymentStatus.orEmpty()
        if (currentStatus == PartnershipPaymentStatus.CONFIRME.firestoreValue) {
            emitToast("Ce paiement est déjà confirmé.")
            return
        }
        val priv = myPrivateProfiles.value.firstOrNull {
            it.partnerId == resolvedPartnerId || it.id == resolvedPartnerId
        }
        val pub = myPublicProfiles.value.firstOrNull {
            it.partnerId == resolvedPartnerId || it.id == resolvedPartnerId
        }
        val resolvedAmount = pay?.amountCfa?.takeIf { it > 0L }
            ?: req?.activationFeeCfa?.takeIf { it > 0L }
            ?: space?.activationFeeCfa?.takeIf { it > 0L }
            ?: amountCfa.takeIf { it > 0L }
            ?: PartnershipFormConfig.DEFAULT_PARTNER_LISTING_FEE_CFA
        val prefilled = if (req != null) {
            prefillValuesFromPartnerDocs(req, priv, pub)
        } else {
            val fallbackValues = LinkedHashMap<String, String>(_uiState.value.formFieldValues)
            if (!pay?.companyName.isNullOrBlank()) {
                fallbackValues[DefaultPartnershipFormSchemas.KEY_COMPANY_NAME] = pay!!.companyName
            }
            _uiState.value.selectedActivityType to fallbackValues
        }
        val isAcceptedPartner = req?.status == PartnershipRequestStatus.ACCEPTEE.firestoreValue
        val isLateSpaceOnly = isAcceptedPartner ||
            (pay?.type == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue &&
                resolvedAmount == PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA)
        val effectiveSpaceRequested = (req?.spaceRequested == true) ||
            pay?.type == PartnershipPaymentType.ACTIVATION_ESPACE.firestoreValue
        _uiState.update {
            it.copy(
                selectedActivityType = prefilled.first,
                formFieldValues = prefilled.second,
                invalidFormFieldIds = emptySet(),
                allowPublicGmail = priv?.allowPublicGmail ?: pub?.allowPublicGmail ?: false,
                logoBase64 = pub?.logoBase64.orEmpty(),
                spaceRequested = effectiveSpaceRequested,
                editingRejectedPartnerId = if (isLateSpaceOnly) null else resolvedPartnerId,
                activatingSpaceForPartnerId = if (isLateSpaceOnly) resolvedPartnerId else null,
                activatingSpacePartnerIsAccepted = isAcceptedPartner,
                existingActivationPaymentId = resolvedPaymentId,
                existingActivationPaymentStatus = currentStatus.ifBlank {
                    PartnershipPaymentStatus.REJETE.firestoreValue
                },
                existingActivationFeeCfa = resolvedAmount,
                isValidatedForSpacePayment = true,
                pendingSpaceActivationOutcome = PartnershipSubmissionOutcome(
                    partnerId = resolvedPartnerId,
                    activationPaymentId = resolvedPaymentId,
                    amountCfa = resolvedAmount
                ),
                waveReferenceInput = ""
            )
        }
        viewModelScope.launch {
            _events.send(
                PartnershipEvent.NavigateToPartnershipPayment(
                    PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION
                )
            )
        }
    }

    fun startEditRejectedPublicationFromDossier(
        publicationId: String,
        onUnavailable: () -> Unit
    ) {
        val pub = myPublications.value.firstOrNull { it.id == publicationId }
        if (pub == null) {
            onUnavailable()
            return
        }
        loadRejectedPartnerPublicationForResubmit(pub)
        viewModelScope.launch {
            _events.send(PartnershipEvent.NavigateToPartnerSpacePublish)
        }
    }

    fun startRetryRejectedPublicationPayment(
        publicationId: String,
        onUnavailable: () -> Unit
    ) {
        val pub = myPublications.value.firstOrNull { it.id == publicationId }
        if (pub == null) {
            onUnavailable()
            return
        }
        if (pub.paymentStatus == PartnershipPaymentStatus.CONFIRME.firestoreValue) {
            emitToast("Ce paiement est déjà confirmé.")
            return
        }
        resumePendingPublicationPayment(pub)
    }

    fun adminDeleteBoostRequest(boostId: String) {
        val cleanId = boostId.trim()
        if (cleanId.isEmpty()) return
        val relRepo = relationRepository ?: run {
            emitToast("Service de suppression indisponible.")
            return
        }
        val actionKey = "boost_delete_$cleanId"
        if (!inFlightAdminActions.add(actionKey)) return
        viewModelScope.launch {
            try {
                relRepo.deleteBoostRequest(cleanId, isAdminOverride = true).fold(
                    onSuccess = {
                        emitToast("Demande de boostage supprimée.")
                    },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Suppression du boostage impossible.")
                    }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
            }
        }
    }

    fun adminPlayBoostVideo(
        context: Context,
        boostId: String,
        onFinished: () -> Unit = {}
    ) {
        val cleanId = boostId.trim()
        if (cleanId.isEmpty()) {
            onFinished()
            return
        }
        val relRepo = relationRepository ?: run {
            emitToast("Service vidéo indisponible.")
            onFinished()
            return
        }
        val actionKey = "boost_video_$cleanId"
        if (!inFlightAdminActions.add(actionKey)) {
            onFinished()
            return
        }
        viewModelScope.launch {
            try {
                relRepo.fetchBoostVideo(cleanId).fold(
                    onSuccess = { doc ->
                        if (doc == null) {
                            emitToast("Vidéo indisponible ou déjà supprimée.")
                        } else {
                            openBoostVideoExternally(
                                context = context,
                                videoDoc = doc,
                                onError = ::emitToast
                            )
                        }
                    },
                    onFailure = { err ->
                        emitToast(err.localizedMessage ?: "Impossible de charger la vidéo.")
                    }
                )
            } finally {
                inFlightAdminActions.remove(actionKey)
                onFinished()
            }
        }
    }

    fun emitToast(message: String) {
        viewModelScope.launch {
            _events.send(PartnershipEvent.ShowToast(message))
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
