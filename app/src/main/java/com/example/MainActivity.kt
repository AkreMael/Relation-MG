package com.example

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppUpdateManager
import com.example.data.BoostRequestStatus
import com.example.data.CguPolicyConfig
import com.example.data.CvStorageHelper
import com.example.data.ImageCompressionHelper
import com.example.data.MessageNotificationHelper
import com.example.data.PartnershipRepository
import com.example.data.ProfessionalStudyProfile
import com.example.data.RelationRepository
import com.example.data.SecurityCodeManager
import com.example.data.UserSessionStore
import com.example.data.buildWhatsappUri
import com.example.data.configureAppCheck
import com.example.data.formatPublicationWhatsappPrefillMessage
import com.example.data.isExpired
import com.example.data.launchBoostPlatform
import com.example.data.openExternalLinkSafely
import com.example.data.openWhatsappForPublication
import com.example.ui.AdminPartnershipsScreen
import com.example.ui.ApercuScreen
import com.example.ui.AppUpdateScreen
import com.example.ui.AuthScreen
import com.example.ui.BoostRequestFormScreen
import com.example.ui.BoutiqueFormScreen
import com.example.ui.BoutiqueScreen
import com.example.ui.ChatScreen
import com.example.ui.ConversationsScreen
import com.example.ui.DisableSecurityCodeDialog
import com.example.ui.FormFieldKey
import com.example.ui.HomeScreen
import com.example.ui.IdCardSide
import com.example.ui.IdentityVerificationScreen
import com.example.ui.LoginScreen
import com.example.ui.MainViewModel
import com.example.ui.PaiementScreen
import com.example.ui.PartnerDetailScreen
import com.example.ui.PartnerSpaceScreen
import com.example.ui.PartnerWalletScreen
import com.example.ui.PartnersDirectoryScreen
import com.example.ui.PartnershipEvent
import com.example.ui.PartnershipFormScreen
import com.example.ui.PartnershipViewModel
import com.example.ui.PartnershipWelcomeScreen
import com.example.ui.PaymentFlowType
import com.example.ui.ProfessionalStudyScreen
import com.example.ui.RelationProfileDrawerContent
import com.example.ui.SecurityCodeLockScreen
import com.example.ui.SecurityCodeSetupDialog
import com.example.ui.StartupSplashScreen
import com.example.ui.StreamUiState
import com.example.ui.TakeFrontSelfieContract
import com.example.ui.TermsOfUseScreen
import com.example.ui.UiEvent
import com.example.ui.WorkerFormStandaloneScreen
import com.example.ui.authStateFlow
import com.example.ui.components.BottomToast
import com.example.ui.components.FloatingMenuAudioOverlay
import com.example.ui.components.LocalMenuAudioController
import com.example.ui.components.PageContainer
import com.example.ui.components.PrePublicationConfirmationDialog
import com.example.ui.components.ProvideFieldSpeech
import com.example.ui.components.ProvideMenuAudioPlayback
import com.example.ui.signOutFromFirebase
import com.example.ui.theme.LocalRelationColors
import com.example.ui.theme.RelationMgTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingConversationId by mutableStateOf<String?>(null)
    private var pendingOpenAssistant by mutableStateOf(false)
    private var pendingAdminThreadUserId by mutableStateOf<String?>(null)

    private fun extractNotificationTargets(intent: Intent?) {
        if (intent == null) return
        val adminThreadUid = intent.getStringExtra(MessageNotificationHelper.EXTRA_ADMIN_THREAD_USER_ID)
            ?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("openAdminAssistantThreadUserId")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("threadUserId")?.takeIf {
                it.isNotBlank() && intent.getStringExtra("type")
                    .orEmpty()
                    .trim()
                    .equals("admin_assistant_user_message", ignoreCase = true)
            }
        if (!adminThreadUid.isNullOrBlank()) {
            pendingAdminThreadUserId = adminThreadUid.trim()
            pendingOpenAssistant = false
            pendingConversationId = null
            return
        }
        val localOpenAssistant = intent.getBooleanExtra(MessageNotificationHelper.EXTRA_OPEN_ASSISTANT, false)
        val rawFcmOpenAssistant = intent.getStringExtra("openAssistant")?.equals("true", ignoreCase = true) == true
        val rawFcmType = intent.getStringExtra("type").orEmpty().trim().lowercase()
        if (localOpenAssistant || rawFcmOpenAssistant || rawFcmType == "assistant_admin_message" || rawFcmType == "assistant_announcement") {
            pendingOpenAssistant = true
            pendingAdminThreadUserId = null
            pendingConversationId = null
            return
        }
        val convId = intent.getStringExtra(MessageNotificationHelper.EXTRA_CONVERSATION_ID)
            ?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("conversationId")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("convId")?.takeIf { it.isNotBlank() }
        if (!convId.isNullOrBlank()) {
            pendingConversationId = convId
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        MessageNotificationHelper.ensureChannel(this)
        extractNotificationTargets(intent)

        setContent {
            RelationMgTheme {
                ProvideFieldSpeech {
                    ProvideMenuAudioPlayback {
                        RelationMgRoot(
                            pendingConversationId = pendingConversationId,
                            onConsumePendingConversation = { pendingConversationId = null },
                            pendingOpenAssistant = pendingOpenAssistant,
                            onConsumePendingAssistant = { pendingOpenAssistant = false },
                            pendingAdminThreadUserId = pendingAdminThreadUserId,
                            onConsumePendingAdminThread = { pendingAdminThreadUserId = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationTargets(intent)
    }
}

const val ROUTE_LOGIN = "login"
const val ROUTE_HOME = "home"
const val ROUTE_WORKER_FORM = "worker_form"
const val ROUTE_APERCU = "apercu"
const val ROUTE_PROFESSIONAL_STUDY = "professional_study"
const val ROUTE_BOUTIQUE = "boutique"
const val ROUTE_BOUTIQUE_FORM = "boutique_form"
const val ROUTE_BOOST_FORM = "boost_form"
const val ROUTE_PAIEMENT = "paiement"
const val ROUTE_CONVERSATIONS = "conversations"
const val ROUTE_CHAT = "chat/{conversationId}"
const val ROUTE_IDENTITY_VERIFICATION = "identity_verification"
const val ROUTE_PARTNERSHIP_WELCOME = "partnership_welcome"
const val ROUTE_PARTNERSHIP_FORM = "partnership_form"
const val ROUTE_PARTNERS_DIRECTORY = "partners_directory"
const val ROUTE_PARTNER_DETAIL = "partner_detail/{partnerId}"
const val ROUTE_PARTNER_SPACE = "partner_space"
const val ROUTE_PARTNER_WALLET = "partner_wallet"
const val ROUTE_ADMIN_PARTNERSHIPS = "admin_partnerships"
const val ROUTE_APP_UPDATE = "app_update"

fun chatRoute(conversationId: String): String = "chat/${Uri.encode(conversationId)}"
fun partnerDetailRoute(partnerId: String): String = "partner_detail/${Uri.encode(partnerId)}"

private enum class PendingCameraTarget {
    NONE,
    PROFILE_SELFIE,
    ID_RECTO,
    ID_VERSO
}

@Composable
fun RelationMgRoot(
    pendingConversationId: String?,
    onConsumePendingConversation: () -> Unit,
    pendingOpenAssistant: Boolean = false,
    onConsumePendingAssistant: () -> Unit = {},
    pendingAdminThreadUserId: String? = null,
    onConsumePendingAdminThread: () -> Unit = {},
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sessionStore = remember(context) { UserSessionStore(context.applicationContext) }
    val acceptedCguVersion by sessionStore
        .observeAcceptedCguVersion()
        .collectAsStateWithLifecycle(initialValue = null)
    var isSavingCgu by remember { mutableStateOf(false) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    var isVerifyingAuthBinding by remember { mutableStateOf(false) }
    var isStartupSplashDismissed by rememberSaveable { mutableStateOf(false) }
    var isAuthenticatedAppReady by remember { mutableStateOf(false) }

    val isCguStateLoaded = acceptedCguVersion != null
    val isCguAccepted = (acceptedCguVersion ?: 0L) >= CguPolicyConfig.CURRENT_CGU_VERSION

    val menuAudioController = LocalMenuAudioController.current
    LaunchedEffect(user) {
        if (user == null) {
            menuAudioController?.stopAndResetSession()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (isCguStateLoaded) {
            if (!isCguAccepted) {
                if (isStartupSplashDismissed) {
                    TermsOfUseScreen(
                        isSubmitting = isSavingCgu,
                        onAcceptAndContinue = {
                            if (!isSavingCgu) {
                                isSavingCgu = true
                                coroutineScope.launch {
                                    try {
                                        sessionStore.saveAcceptedCguVersion(
                                            version = CguPolicyConfig.CURRENT_CGU_VERSION
                                        )
                                    } finally {
                                        isSavingCgu = false
                                    }
                                }
                            }
                        }
                    )
                }
            } else if (user == null || isVerifyingAuthBinding) {
                if (isStartupSplashDismissed) {
                    AuthScreen(
                        onAuthSuccess = { isVerifyingAuthBinding = false },
                        onBindingAttemptStarted = { isVerifyingAuthBinding = true },
                        onBindingFinished = { isVerifyingAuthBinding = false }
                    )
                }
            } else {
                val uid = user.uid
                key(uid) {
                    AuthenticatedRelationMgApp(
                        currentUserId = uid,
                        displayName = user.displayName.orEmpty(),
                        userEmail = user.email.orEmpty(),
                        pendingConversationId = pendingConversationId,
                        onConsumePendingConversation = onConsumePendingConversation,
                        pendingOpenAssistant = pendingOpenAssistant,
                        onConsumePendingAssistant = onConsumePendingAssistant,
                        pendingAdminThreadUserId = pendingAdminThreadUserId,
                        onConsumePendingAdminThread = onConsumePendingAdminThread,
                        isStartupSplashActive = !isStartupSplashDismissed,
                        onAppReadyChanged = { ready -> isAuthenticatedAppReady = ready }
                    )
                }
            }
        }

        if (!isStartupSplashDismissed) {
            val isSplashReady = isCguStateLoaded && (
                !isCguAccepted ||
                    (user == null && !isVerifyingAuthBinding) ||
                    isAuthenticatedAppReady
                )
            StartupSplashScreen(
                isAppReady = isSplashReady,
                onSplashFinished = { isStartupSplashDismissed = true }
            )
        }
    }
}

@Composable
fun AuthenticatedRelationMgApp(
    currentUserId: String,
    displayName: String,
    userEmail: String,
    pendingConversationId: String?,
    onConsumePendingConversation: () -> Unit,
    pendingOpenAssistant: Boolean = false,
    onConsumePendingAssistant: () -> Unit = {},
    pendingAdminThreadUserId: String? = null,
    onConsumePendingAdminThread: () -> Unit = {},
    isStartupSplashActive: Boolean = false,
    onAppReadyChanged: (Boolean) -> Unit = {}
) {
    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    repository = RelationRepository(db, Firebase.auth),
                    sessionStore = UserSessionStore(app.applicationContext),
                    securityCodeManager = SecurityCodeManager(app.applicationContext)
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val providersState by viewModel.providersState.collectAsStateWithLifecycle()
    val boutiqueListingsState by viewModel.boutiqueListingsState.collectAsStateWithLifecycle()
    val myProviders by viewModel.myProvidersState.collectAsStateWithLifecycle()
    val myBoutiqueListings by viewModel.myBoutiqueListingsState.collectAsStateWithLifecycle()
    val publicProfessionalStudiesState by viewModel.publicProfessionalStudiesState.collectAsStateWithLifecycle()
    val myProfessionalStudies by viewModel.myProfessionalStudiesState.collectAsStateWithLifecycle()
    val myBoostRequests by viewModel.myBoostRequestsState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val myAssistantThread by viewModel.myAssistantThreadState.collectAsStateWithLifecycle()
    val assistantMessages by viewModel.assistantThreadMessagesState.collectAsStateWithLifecycle()
    val unreadAssistantCount by viewModel.unreadAssistantCount.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val pendingAutoInstall by viewModel.pendingAutoInstall.collectAsStateWithLifecycle()
    val menuImagesState by viewModel.menuImagesState.collectAsStateWithLifecycle()

    val partnershipViewModel: PartnershipViewModel = viewModel(
        key = "partnership_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PartnershipViewModel(
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    repository = PartnershipRepository(db, Firebase.auth),
                    relationRepository = RelationRepository(db, Firebase.auth)
                )
            }
        }
    )

    val partnershipState by partnershipViewModel.uiState.collectAsStateWithLifecycle()
    val partnershipConfigs by partnershipViewModel.formConfigs.collectAsStateWithLifecycle()
    val publicPartnersState by partnershipViewModel.publicPartnersState.collectAsStateWithLifecycle()
    val selectedPartnerPubsState by partnershipViewModel.selectedPartnerPublicationsState.collectAsStateWithLifecycle()
    val myPartnerRequests by partnershipViewModel.myRequests.collectAsStateWithLifecycle()
    val partnershipCreationCount by partnershipViewModel.partnershipCreationCount.collectAsStateWithLifecycle()
    val isPartnershipLimitReached by partnershipViewModel.isPartnershipLimitReached.collectAsStateWithLifecycle()
    val myPartnerPublicProfiles by partnershipViewModel.myPublicProfiles.collectAsStateWithLifecycle()
    val myPartnerPrivateProfiles by partnershipViewModel.myPrivateProfiles.collectAsStateWithLifecycle()
    val myPartnerSpaces by partnershipViewModel.mySpaces.collectAsStateWithLifecycle()
    val myPartnerPublications by partnershipViewModel.myPublications.collectAsStateWithLifecycle()
    val myPartnerPayments by partnershipViewModel.myPayments.collectAsStateWithLifecycle()
    val myPartnerWallets by partnershipViewModel.myWallets.collectAsStateWithLifecycle()
    val myPartnerWalletTransactions by partnershipViewModel.myWalletTransactions.collectAsStateWithLifecycle()
    val adminPartnerRequests by partnershipViewModel.adminRequests.collectAsStateWithLifecycle()
    val adminPartnerPrivateProfiles by partnershipViewModel.adminPrivateProfiles.collectAsStateWithLifecycle()
    val adminPartnerPublicProfiles by partnershipViewModel.adminPublicProfiles.collectAsStateWithLifecycle()
    val adminPartnerSpaces by partnershipViewModel.adminSpaces.collectAsStateWithLifecycle()
    val adminPartnerPublications by partnershipViewModel.adminPublications.collectAsStateWithLifecycle()
    val adminPartnerPayments by partnershipViewModel.adminPayments.collectAsStateWithLifecycle()
    val adminAllProviders by partnershipViewModel.adminAllProviders.collectAsStateWithLifecycle()
    val adminAllBoutiqueListings by partnershipViewModel.adminAllBoutiqueListings.collectAsStateWithLifecycle()
    val adminAllProfessionalStudies by partnershipViewModel.adminAllProfessionalStudies.collectAsStateWithLifecycle()
    val adminUserDirectory by partnershipViewModel.adminUserDirectory.collectAsStateWithLifecycle()
    val adminAssistantMessages by partnershipViewModel.adminAssistantMessages.collectAsStateWithLifecycle()
    val adminAssistantThreads by partnershipViewModel.adminAssistantThreads.collectAsStateWithLifecycle()
    val adminUnreadAssistantThreadsCount by partnershipViewModel.adminUnreadAssistantThreadsCount.collectAsStateWithLifecycle()
    val selectedAdminAssistantThreadUserId by partnershipViewModel.selectedAdminAssistantThreadUserId.collectAsStateWithLifecycle()
    val adminActiveThreadMessages by partnershipViewModel.adminActiveThreadMessages.collectAsStateWithLifecycle()
    val adminIdentitySubmissions by partnershipViewModel.adminIdentitySubmissions.collectAsStateWithLifecycle()
    val adminAllBoostRequests by partnershipViewModel.adminAllBoostRequests.collectAsStateWithLifecycle()

    val publicPartnersList = (publicPartnersState as? StreamUiState.Success)?.data ?: emptyList()
    val ownedPartnerSpaces = remember(
        myPartnerRequests,
        myPartnerPublicProfiles,
        myPartnerSpaces,
        publicPartnersList,
        currentUserId
    ) {
        com.example.data.PartnerSpaceResolver.resolveOwnedSpaces(
            requests = myPartnerRequests,
            publicProfiles = myPartnerPublicProfiles,
            spaces = myPartnerSpaces,
            fallbackPublicPartners = publicPartnersList,
            currentUserId = currentUserId
        )
    }
    val activatedPartnerSpaces = remember(ownedPartnerSpaces) {
        ownedPartnerSpaces.filter { it.isActivated }
    }
    val isPartnerUser = myPartnerRequests.isNotEmpty() ||
        myPartnerPublicProfiles.isNotEmpty() ||
        myPartnerSpaces.isNotEmpty() ||
        myPartnerWallets.isNotEmpty()
    val selectedPartnerSpaceEntry = remember(
        activatedPartnerSpaces,
        ownedPartnerSpaces,
        partnershipState.selectedSpacePartnerId
    ) {
        when {
            activatedPartnerSpaces.size == 1 -> activatedPartnerSpaces.first()
            activatedPartnerSpaces.size >= 2 -> activatedPartnerSpaces.firstOrNull {
                it.partnerId == partnershipState.selectedSpacePartnerId
            }
            else -> ownedPartnerSpaces.firstOrNull()
        }
    }
    val paymentTargetPartnerProfile = remember(
        partnershipState.pendingPublicationPartnerId,
        partnershipState.selectedSpacePartnerId,
        activatedPartnerSpaces,
        ownedPartnerSpaces
    ) {
        val targetId = partnershipState.pendingPublicationPartnerId.ifBlank {
            partnershipState.selectedSpacePartnerId.orEmpty()
        }
        activatedPartnerSpaces.firstOrNull { it.partnerId == targetId }?.publicProfile
            ?: ownedPartnerSpaces.firstOrNull { it.partnerId == targetId }?.publicProfile
            ?: activatedPartnerSpaces.singleOrNull()?.publicProfile
            ?: ownedPartnerSpaces.firstOrNull()?.publicProfile
    }

    val navController = rememberNavController()
    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStack?.destination?.route
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val safeNavigateBack: () -> Unit = {
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        }
    }
    val myOwnPartnerIds = remember(
        myPartnerRequests,
        myPartnerPublicProfiles,
        myPartnerSpaces,
        myPartnerWallets,
        publicPartnersList,
        currentUserId
    ) {
        buildSet {
            myPartnerRequests.forEach { if (it.partnerId.isNotBlank()) add(it.partnerId) }
            myPartnerPublicProfiles.forEach { if (it.partnerId.isNotBlank()) add(it.partnerId) }
            myPartnerSpaces.forEach { if (it.partnerId.isNotBlank()) add(it.partnerId) }
            myPartnerWallets.forEach { if (it.partnerId.isNotBlank()) add(it.partnerId) }
            if (currentUserId.isNotBlank()) {
                publicPartnersList
                    .filter { it.ownerUid == currentUserId && it.partnerId.isNotBlank() }
                    .forEach { add(it.partnerId) }
            }
        }
    }
    val adminPendingCount = remember(
        partnershipState.isAdmin,
        adminPartnerRequests,
        adminPartnerPublications,
        adminAllProviders,
        adminAllBoutiqueListings,
        adminAllProfessionalStudies,
        adminPartnerPayments,
        adminUnreadAssistantThreadsCount,
        adminIdentitySubmissions,
        adminAllBoostRequests
    ) {
        if (!partnershipState.isAdmin) 0
        else {
            adminPartnerRequests.count {
                com.example.data.PartnershipRequestStatus.fromFirestore(it.status) ==
                    com.example.data.PartnershipRequestStatus.EN_ATTENTE
            } + adminPartnerPublications.count {
                com.example.data.ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) ==
                    com.example.data.ModerationStatus.EN_ATTENTE_VALIDATION
            } + adminAllProviders.count {
                com.example.data.ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) ==
                    com.example.data.ModerationStatus.EN_ATTENTE_VALIDATION
            } + adminAllBoutiqueListings.count {
                com.example.data.ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) ==
                    com.example.data.ModerationStatus.EN_ATTENTE_VALIDATION
            } + adminAllProfessionalStudies.count {
                com.example.data.ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) ==
                    com.example.data.ModerationStatus.EN_ATTENTE_VALIDATION
            } + adminPartnerPayments.count {
                com.example.data.PartnershipPaymentStatus.fromFirestore(it.status) ==
                    com.example.data.PartnershipPaymentStatus.EN_ATTENTE_WAVE
            } + adminUnreadAssistantThreadsCount + adminIdentitySubmissions.count {
                it.idStatus == com.example.data.RelationRepository.ID_STATUS_PENDING_VALIDATION ||
                    (!it.idVerified && it.idStatus.isBlank() && it.idRectoBase64.isNotBlank())
            } + adminAllBoostRequests.count {
                it.status == BoostRequestStatus.EN_ATTENTE_ADMIN ||
                    it.status == BoostRequestStatus.EN_COURS
            }
        }
    }
    val onOpenAssociatedPartner: (String) -> Unit = { partnerId ->
        if (partnerId.isNotBlank()) {
            partnershipViewModel.selectPublicPartner(partnerId)
            navController.navigate(partnerDetailRoute(partnerId)) {
                launchSingleTop = true
            }
        }
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var toastMessage by remember { mutableStateOf<String?>(null) }
    var toastNonce by remember { mutableIntStateOf(0) }
    var walletInsufficientDialogNonce by remember { mutableIntStateOf(0) }
    var openAssistantTrigger by rememberSaveable { mutableIntStateOf(0) }
    var partnerSpacePublishTabNonce by rememberSaveable { mutableIntStateOf(0) }
    var pendingAdminInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var pendingAdminAssistantTargetUserId by remember { mutableStateOf<String?>(null) }
    var openAdminAssistantThreadNonce by rememberSaveable { mutableIntStateOf(0) }
    val scrollRequests = remember { MutableSharedFlow<FormFieldKey>(extraBufferCapacity = 1) }

    var showSecuritySetupDialog by remember { mutableStateOf(false) }
    var securityDialogIsChangeMode by remember { mutableStateOf(false) }
    var showDisableSecurityDialog by remember { mutableStateOf(false) }

    var pendingCameraTarget by remember { mutableStateOf(PendingCameraTarget.NONE) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var pendingIdSideForGallery by remember { mutableStateOf(IdCardSide.RECTO) }

    var idRectoBase64Draft by remember(uiState.idRectoBase64) {
        mutableStateOf(uiState.idRectoBase64)
    }
    var idVersoBase64Draft by remember(uiState.idVersoBase64) {
        mutableStateOf(uiState.idVersoBase64)
    }

    val notImageFormat = stringResource(R.string.toast_not_image_format)
    val tooLargeFormat = stringResource(R.string.toast_too_large_format)
    val maxPhotosMsg = stringResource(R.string.toast_max_photos)
    val fillRequiredMsg = stringResource(R.string.toast_fill_required)
    val loginFillRequiredMsg = stringResource(R.string.login_err_fill_required)
    val loginPhoneRequiredMsg = stringResource(R.string.login_err_phone_required)
    val loginConsentRequiredMsg = stringResource(R.string.login_err_consent)
    val bindingGmailTakenMsg = stringResource(R.string.binding_err_gmail_taken)
    val bindingPhoneTakenMsg = stringResource(R.string.binding_err_phone_taken)
    val noBrowserMsg = stringResource(R.string.toast_no_browser)
    val waveUrl = stringResource(R.string.wave_payment_url)
    val otherZoneTrigger = stringResource(R.string.zone_other_trigger)
    val publishSuccessMsg = stringResource(R.string.apercu_publish_success)
    val walletPublishSuccessMsg = stringResource(R.string.apercu_wallet_publish_success)
    val publishErrorFormat = stringResource(R.string.apercu_publish_error)
    val deleteSuccessMsg = stringResource(R.string.apercu_delete_success)
    val deleteErrorFormat = stringResource(R.string.apercu_delete_error)
    val editDescSavedMsg = stringResource(R.string.pub_edit_desc_saved)
    val editDescErrorFormat = stringResource(R.string.pub_edit_desc_error_format)
    val newMessageFormat = stringResource(R.string.notif_new_message_format)

    val boutiqueSelectTypeMsg = stringResource(R.string.boutique_err_select_type)
    val boutiqueMissingPhoneMsg = stringResource(R.string.boutique_err_missing_phone)
    val boutiqueMaxPhotosFormat = stringResource(R.string.boutique_toast_max_photos)
    val boutiquePublishSuccessMsg = stringResource(R.string.boutique_publish_success)
    val boutiqueWalletPublishSuccessMsg = stringResource(R.string.boutique_wallet_publish_success)
    val boutiqueDeleteSuccessMsg = stringResource(R.string.boutique_delete_success)
    val boutiqueNoWhatsappMsg = stringResource(R.string.boutique_no_whatsapp_app)
    val boutiqueNoDialerMsg = stringResource(R.string.boutique_no_dialer_app)
    val boutiqueNoPhoneMsg = stringResource(R.string.boutique_no_phone)

    val selfieSavedMsg = stringResource(R.string.profile_selfie_saved)
    val cameraPermissionDeniedMsg = stringResource(R.string.profile_camera_permission_denied)
    val pinSavedMsg = stringResource(R.string.pin_saved_toast)
    val pinChangedMsg = stringResource(R.string.pin_changed_toast)
    val pinDisabledMsg = stringResource(R.string.pin_disabled_toast)
    val pinWrongMsg = stringResource(R.string.pin_lock_wrong)
    val pinWrongOldMsg = stringResource(R.string.pin_change_wrong_old)
    val idSavedMsg = stringResource(R.string.id_saved_toast)
    val notifPermEnabledToast = stringResource(R.string.notif_perm_enabled_toast)
    val notifPermDeniedToast = stringResource(R.string.notif_perm_denied_toast)

    val studyMissingCvMsg = stringResource(R.string.prof_study_cv_missing_err)
    val studyCvInvalidFormatMsg = stringResource(R.string.prof_study_cv_invalid_format)
    val studyCvTooLargeMsg = stringResource(R.string.prof_study_cv_too_large)
    val studyCvReadErrorMsg = stringResource(R.string.prof_study_cv_read_error)
    val studyCvDownloadSuccessFormat = stringResource(R.string.prof_study_cv_download_success)
    val studyCvNoViewer = stringResource(R.string.prof_study_cv_no_viewer)
    val studyPublishSuccessMsg = stringResource(R.string.prof_study_publish_success)
    val studyWalletPublishSuccessMsg = stringResource(R.string.prof_study_wallet_publish_success)
    val studyDeleteSuccessMsg = stringResource(R.string.prof_study_delete_success)
    val selfAlreadyOnlineToast = stringResource(R.string.worker_self_already_online_toast)
    val selfPendingToast = stringResource(R.string.worker_self_pending_toast)
    val boostVideoTooLargeMsg = stringResource(R.string.boost_form_video_too_large)
    val boostVideoReadErrorMsg = stringResource(R.string.boost_form_video_read_error)
    val boostContactErrorMsg = stringResource(R.string.boost_form_contact_error)
    val boostWebsiteErrorMsg = stringResource(R.string.boost_form_website_error)
    val boostWaveSubmittedMsgFormat = stringResource(R.string.boost_wave_submitted_msg)
    val boostWalletSubmittedMsgFormat = stringResource(R.string.boost_wallet_submitted_msg)
    val dossierUnavailableMsg = stringResource(R.string.payment_dossier_unavailable_toast)

    val hostActivity = remember(context) {
        generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>()
            .firstOrNull()
    }
    var showNotificationRationaleDialog by remember { mutableStateOf(false) }
    var showNotificationSettingsDialog by remember { mutableStateOf(false) }
    var hasPromptedNotificationThisSession by remember(currentUserId) { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            MessageNotificationHelper.ensureChannel(context)
            viewModel.syncFcmToken()
            viewModel.emitToast(notifPermEnabledToast)
        } else {
            val canAskAgain = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                hostActivity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    hostActivity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (!canAskAgain) {
                showNotificationSettingsDialog = true
            }
            viewModel.emitToast(notifPermDeniedToast)
        }
    }

    val isAuthenticatedReady = uiState.isPinCheckCompleted && uiState.isProfileLoaded
    LaunchedEffect(isAuthenticatedReady) {
        onAppReadyChanged(isAuthenticatedReady)
    }

    var launchInstallerAfterSettingsReturn by remember { mutableStateOf(false) }
    val unknownSourcesSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val canInstall = viewModel.onInstallPermissionUpdated(context)
        if (canInstall && launchInstallerAfterSettingsReturn) {
            launchInstallerAfterSettingsReturn = false
            viewModel.requestInstallOrPermission(context)?.let { apkFile ->
                launchAndroidApkInstaller(
                    context = context,
                    apkFile = apkFile,
                    onError = viewModel::emitToast
                )
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(currentUserId) {
        viewModel.checkForAppUpdate(context)
    }
    DisposableEffect(lifecycleOwner, currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    viewModel.checkForAppUpdate(context)
                }
                Lifecycle.Event.ON_RESUME -> {
                    val canInstall = viewModel.onInstallPermissionUpdated(context)
                    if (canInstall && launchInstallerAfterSettingsReturn) {
                        launchInstallerAfterSettingsReturn = false
                        viewModel.requestInstallOrPermission(context)?.let { apkFile ->
                            launchAndroidApkInstaller(
                                context = context,
                                apkFile = apkFile,
                                onError = viewModel::emitToast
                            )
                        }
                    } else if (!canInstall) {
                        launchInstallerAfterSettingsReturn = false
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(currentUserId, uiState.isAppUnlocked, uiState.isProfileLoaded, isStartupSplashActive) {
        if (isStartupSplashActive || !uiState.isAppUnlocked || !uiState.isProfileLoaded) return@LaunchedEffect
        if (MessageNotificationHelper.hasPostNotificationsPermission(context)) {
            viewModel.syncFcmToken()
            if (!hasPromptedNotificationThisSession &&
                !MessageNotificationHelper.areSystemNotificationsEnabled(context)
            ) {
                hasPromptedNotificationThisSession = true
                showNotificationSettingsDialog = true
            }
        } else if (!hasPromptedNotificationThisSession) {
            hasPromptedNotificationThisSession = true
            showNotificationRationaleDialog = true
        }
    }

    LaunchedEffect(uiState.isAccountBound) {
        if (uiState.isAccountBound) {
            viewModel.syncFcmToken()
        }
    }

    // Automatically advance past ROUTE_LOGIN only when account is permanently bound and coordinates exist
    LaunchedEffect(uiState.isProfileLoaded, uiState.isAccountBound, currentRoute) {
        if (uiState.isProfileLoaded &&
            uiState.isAccountBound &&
            currentRoute == ROUTE_LOGIN &&
            uiState.nom.trim().length >= 3 &&
            uiState.ville.trim().length >= 2 &&
            uiState.whatsapp.isNotBlank()
        ) {
            navController.navigate(ROUTE_HOME) {
                popUpTo(ROUTE_LOGIN) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // Camera-only launcher for user selfie
    val selfieCameraLauncher = rememberLauncherForActivityResult(
        contract = TakeFrontSelfieContract()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) {
            viewModel.saveUserSelfieFromCameraUri(
                context = context,
                uri = uri,
                savedMsg = selfieSavedMsg,
                errorMsg = cameraPermissionDeniedMsg
            )
        }
    }

    // Standard camera launcher for ID Recto / Verso
    val idCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        val target = pendingCameraTarget
        if (success && uri != null) {
            coroutineScope.launch {
                val base64 = ImageCompressionHelper.compressUriToBase64(
                    context = context.applicationContext,
                    uri = uri,
                    maxBase64Length = ImageCompressionHelper.PROFILE_MAX_BASE64_LENGTH
                )
                if (!base64.isNullOrBlank()) {
                    if (target == PendingCameraTarget.ID_RECTO) {
                        idRectoBase64Draft = base64
                    } else if (target == PendingCameraTarget.ID_VERSO) {
                        idVersoBase64Draft = base64
                    }
                }
            }
        }
    }

    fun launchCameraForTarget(target: PendingCameraTarget) {
        pendingCameraTarget = target
        val uri = ImageCompressionHelper.createCameraCaptureUri(
            context = context,
            prefix = target.name.lowercase()
        )
        pendingCaptureUri = uri
        if (target == PendingCameraTarget.PROFILE_SELFIE) {
            selfieCameraLauncher.launch(uri)
        } else {
            idCameraLauncher.launch(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingCameraTarget != PendingCameraTarget.NONE) {
            launchCameraForTarget(pendingCameraTarget)
        } else {
            pendingCameraTarget = PendingCameraTarget.NONE
            viewModel.emitToast(cameraPermissionDeniedMsg)
        }
    }

    fun requestCameraForTarget(target: PendingCameraTarget) {
        pendingCameraTarget = target
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraForTarget(target)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val idPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val side = pendingIdSideForGallery
            coroutineScope.launch {
                val base64 = ImageCompressionHelper.compressUriToBase64(
                    context = context.applicationContext,
                    uri = uri,
                    maxBase64Length = ImageCompressionHelper.PROFILE_MAX_BASE64_LENGTH
                )
                if (!base64.isNullOrBlank()) {
                    if (side == IdCardSide.RECTO) {
                        idRectoBase64Draft = base64
                    } else {
                        idVersoBase64Draft = base64
                    }
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MainViewModel.MAX_PHOTOS)
    ) { uris ->
        viewModel.addPickedPhotos(
            context = context,
            uris = uris,
            notImageFormat = notImageFormat,
            tooLargeFormat = tooLargeFormat,
            maxPhotosMsg = maxPhotosMsg
        )
    }

    val boutiquePhotoPickerMax2 = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(2)
    ) { uris ->
        viewModel.addBoutiquePickedPhotos(
            context = context,
            uris = uris,
            notImageFormat = notImageFormat,
            tooLargeFormat = tooLargeFormat,
            maxPhotosFormat = boutiqueMaxPhotosFormat
        )
    }

    val boutiquePhotoPickerMax3 = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        viewModel.addBoutiquePickedPhotos(
            context = context,
            uris = uris,
            notImageFormat = notImageFormat,
            tooLargeFormat = tooLargeFormat,
            maxPhotosFormat = boutiqueMaxPhotosFormat
        )
    }

    val partnerLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            partnershipViewModel.setPartnerLogoFromUri(
                context = context,
                uri = uri,
                errorMsg = notImageFormat.format("Logo")
            )
        }
    }

    val partnerPubPhotosPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        partnershipViewModel.addPubPhotos(context = context, uris = uris)
    }

    val studyPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setProfessionalStudyPhotoFromUri(
                context = context,
                uri = uri,
                errorMsg = notImageFormat.format("Photo")
            )
        }
    }

    val studyCvDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachProfessionalStudyCv(
                context = context,
                uri = uri,
                invalidFormatMsg = studyCvInvalidFormatMsg,
                tooLargeMsg = studyCvTooLargeMsg,
                readErrorMsg = studyCvReadErrorMsg
            )
        }
    }

    val boostVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onBoostVideoPicked(
                context = context,
                uri = uri,
                tooLargeMsg = boostVideoTooLargeMsg,
                readErrorMsg = boostVideoReadErrorMsg
            )
        }
    }

    val openOrDownloadStudyCv: (ProfessionalStudyProfile) -> Unit = { study ->
        if (study.cvDataBase64.isBlank()) {
            viewModel.emitToast(studyCvReadErrorMsg)
        } else {
            coroutineScope.launch {
                CvStorageHelper.saveAndOpenCvFile(
                    context = context,
                    fileName = study.cvFileName,
                    mimeType = study.cvMimeType,
                    base64Data = study.cvDataBase64,
                    onSavedAndOpened = { savedName ->
                        viewModel.emitToast(studyCvDownloadSuccessFormat.format(savedName))
                    },
                    onSavedNoViewer = {
                        viewModel.emitToast(studyCvNoViewer)
                    },
                    onError = { err ->
                        viewModel.emitToast(err)
                    }
                )
            }
        }
    }

    LaunchedEffect(toastNonce) {
        if (toastMessage != null) {
            delay(3200L)
            toastMessage = null
        }
    }

    LaunchedEffect(
        pendingConversationId,
        uiState.isAppUnlocked,
        uiState.isProfileLoaded,
        uiState.isAccountBound,
        currentRoute
    ) {
        if (uiState.isAppUnlocked && uiState.isProfileLoaded && !pendingConversationId.isNullOrBlank()) {
            if (!uiState.isAccountBound || currentRoute == ROUTE_LOGIN) {
                return@LaunchedEffect
            }
            navController.navigate(chatRoute(pendingConversationId)) {
                launchSingleTop = true
            }
            onConsumePendingConversation()
        }
    }

    LaunchedEffect(
        pendingOpenAssistant,
        uiState.isAppUnlocked,
        uiState.isProfileLoaded,
        uiState.isAccountBound,
        currentRoute
    ) {
        if (uiState.isAppUnlocked && uiState.isProfileLoaded && pendingOpenAssistant) {
            if (!uiState.isAccountBound || currentRoute == ROUTE_LOGIN) {
                return@LaunchedEffect
            }
            openAssistantTrigger++
            navController.navigate(ROUTE_CONVERSATIONS) {
                launchSingleTop = true
            }
            onConsumePendingAssistant()
        }
    }

    LaunchedEffect(
        pendingAdminThreadUserId,
        uiState.isAppUnlocked,
        uiState.isProfileLoaded,
        uiState.isAccountBound,
        partnershipState.isAdmin,
        currentRoute
    ) {
        val targetUid = pendingAdminThreadUserId?.trim().orEmpty()
        if (uiState.isAppUnlocked && uiState.isProfileLoaded && targetUid.isNotEmpty()) {
            if (!uiState.isAccountBound || currentRoute == ROUTE_LOGIN) {
                return@LaunchedEffect
            }
            if (partnershipState.isAdmin) {
                pendingAdminInitialTab = 7
                pendingAdminAssistantTargetUserId = targetUid
                openAdminAssistantThreadNonce++
                partnershipViewModel.openAdminAssistantThread(targetUid)
                navController.navigate(ROUTE_ADMIN_PARTNERSHIPS) {
                    launchSingleTop = true
                }
                onConsumePendingAdminThread()
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.incomingAlerts.collect { alert ->
            MessageNotificationHelper.showIncomingMessageNotification(
                context = context,
                conversationId = alert.conversationId,
                senderName = alert.senderName,
                messageText = alert.messagePreview
            )
            toastMessage = newMessageFormat.format(alert.senderName, alert.messagePreview)
            toastNonce++
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.incomingAssistantAlerts.collect { alert ->
            MessageNotificationHelper.showAssistantAdminNotification(
                context = context,
                messageId = alert.messageId,
                title = alert.title,
                body = alert.body,
                isImportant = alert.isImportant
            )
            toastMessage = newMessageFormat.format(alert.title, alert.body)
            toastNonce++
        }
    }

    LaunchedEffect(partnershipViewModel) {
        partnershipViewModel.incomingAdminAssistantAlerts.collect { alert ->
            MessageNotificationHelper.showAdminAssistantThreadNotification(
                context = context,
                threadUserId = alert.threadUserId,
                messageId = alert.messageId,
                senderName = alert.senderName,
                body = alert.body
            )
            toastMessage = newMessageFormat.format(alert.senderName, alert.body)
            toastNonce++
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowToast -> {
                    toastMessage = event.message
                    toastNonce++
                }
                is UiEvent.ScrollToInvalidField -> {
                    scrollRequests.tryEmit(event.field)
                }
                UiEvent.NavigateToHome -> {
                    navController.navigate(ROUTE_HOME) {
                        popUpTo(ROUTE_LOGIN) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                UiEvent.NavigateToPaiement -> {
                    navController.navigate(ROUTE_PAIEMENT) {
                        launchSingleTop = true
                    }
                }
                UiEvent.NavigateToBoutiqueForm -> {
                    navController.navigate(ROUTE_BOUTIQUE_FORM) {
                        launchSingleTop = true
                    }
                }
                UiEvent.NavigateToBoostForm -> {
                    navController.navigate(ROUTE_BOOST_FORM) {
                        launchSingleTop = true
                    }
                }
                is UiEvent.PublishSucceededAndOpenWave -> {
                    navController.navigate(ROUTE_APERCU) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                    val targetUrl = buildWaveUrlWithAmount(waveUrl, event.amountCfa)
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        viewModel.emitToast(noBrowserMsg)
                    }
                }
                UiEvent.WalletPublishSucceeded -> {
                    navController.navigate(ROUTE_APERCU) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                }
                is UiEvent.BoutiquePublishSucceededAndOpenWave -> {
                    navController.navigate(ROUTE_BOUTIQUE) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                    val targetUrl = buildWaveUrlWithAmount(waveUrl, event.amountCfa)
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        viewModel.emitToast(noBrowserMsg)
                    }
                }
                UiEvent.BoutiqueWalletPublishSucceeded -> {
                    navController.navigate(ROUTE_BOUTIQUE) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                }
                is UiEvent.ProfessionalStudyPublishSucceededAndOpenWave -> {
                    if (!navController.popBackStack(ROUTE_PROFESSIONAL_STUDY, inclusive = false)) {
                        navController.navigate(ROUTE_PROFESSIONAL_STUDY) {
                            popUpTo(ROUTE_HOME) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                    val targetUrl = buildWaveUrlWithAmount(waveUrl, event.amountCfa)
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        viewModel.emitToast(noBrowserMsg)
                    }
                }
                UiEvent.ProfessionalStudyWalletPublishSucceeded -> {
                    if (!navController.popBackStack(ROUTE_PROFESSIONAL_STUDY, inclusive = false)) {
                        navController.navigate(ROUTE_PROFESSIONAL_STUDY) {
                            popUpTo(ROUTE_HOME) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                }
                is UiEvent.BoostWaveSubmittedAndOpenWave -> {
                    openAssistantTrigger++
                    navController.navigate(ROUTE_CONVERSATIONS) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                    val targetUrl = buildWaveUrlWithAmount(waveUrl, event.amountCfa)
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        viewModel.emitToast(noBrowserMsg)
                    }
                }
                UiEvent.BoostWalletSucceeded -> {
                    openAssistantTrigger++
                    navController.navigate(ROUTE_CONVERSATIONS) {
                        popUpTo(ROUTE_HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                }
                is UiEvent.InsufficientWalletBalance -> {
                    walletInsufficientDialogNonce++
                }
                is UiEvent.NavigateToChat -> {
                    navController.navigate(chatRoute(event.conversationId)) {
                        launchSingleTop = true
                    }
                }
                UiEvent.IdentityVerificationSaved -> Unit
            }
        }
    }

    LaunchedEffect(partnershipViewModel) {
        partnershipViewModel.events.collect { event ->
            when (event) {
                is PartnershipEvent.ShowToast -> {
                    toastMessage = event.message
                    toastNonce++
                }
                PartnershipEvent.NavigateToPartnershipForm -> {
                    navController.navigate(ROUTE_PARTNERSHIP_FORM) {
                        launchSingleTop = true
                    }
                }
                is PartnershipEvent.NavigateToPartnershipPayment -> {
                    viewModel.setActivePaymentFlow(event.flowType)
                    navController.navigate(ROUTE_PAIEMENT) {
                        launchSingleTop = true
                    }
                }
                is PartnershipEvent.OpenWavePaymentUrl -> {
                    val targetUrl = buildWaveUrlWithAmount(waveUrl, event.amountCfa)
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        partnershipViewModel.emitToast(noBrowserMsg)
                    }
                }
                PartnershipEvent.NavigateAfterFreeApplication,
                PartnershipEvent.NavigateAfterSpacePaymentConfirmed -> {
                    if (!navController.popBackStack(ROUTE_PARTNERSHIP_WELCOME, inclusive = false)) {
                        navController.navigate(ROUTE_PARTNERSHIP_WELCOME) {
                            launchSingleTop = true
                        }
                    }
                }
                PartnershipEvent.NavigateAfterPublicationConfirmed -> {
                    if (!navController.popBackStack(ROUTE_PARTNER_SPACE, inclusive = false)) {
                        navController.navigate(ROUTE_PARTNER_SPACE) {
                            launchSingleTop = true
                        }
                    }
                }
                PartnershipEvent.NavigateToPartnerSpacePublish -> {
                    partnerSpacePublishTabNonce++
                    navController.navigate(ROUTE_PARTNER_SPACE) {
                        launchSingleTop = true
                    }
                }
                is PartnershipEvent.InsufficientWalletBalance -> {
                    walletInsufficientDialogNonce++
                }
            }
        }
    }

    val conversationsList = (conversationsState as? StreamUiState.Success)?.data.orEmpty()
    val colors = LocalRelationColors.current

    Box(modifier = Modifier.fillMaxSize()) {
        if (!uiState.isPinCheckCompleted) {
            PageContainer {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    CircularProgressIndicator(color = colors.pureWhite)
                }
            }
        } else if (uiState.isSecurityCodeEnabled && !uiState.isAppUnlocked) {
            SecurityCodeLockScreen(
                onSubmitPinWithResult = { pin, onResult ->
                    viewModel.unlockWithSecurityCode(
                        pin = pin,
                        wrongMsg = pinWrongMsg,
                        onResult = onResult
                    )
                },
                onSignOutClick = {
                    coroutineScope.launch {
                        val messaging = com.google.firebase.messaging.FirebaseMessaging.getInstance()
                        if (currentUserId.isNotBlank()) {
                            runCatching {
                                messaging.unsubscribeFromTopic("assistant_user_$currentUserId")
                            }
                        }
                        runCatching {
                            messaging.unsubscribeFromTopic("assistant_admin_inbox")
                        }
                        UserSessionStore(context.applicationContext).clearProfile()
                        signOutFromFirebase(
                            credentialManager = credentialManager,
                            scope = coroutineScope
                        )
                    }
                }
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = currentRoute == ROUTE_HOME,
                drawerContent = {
                    RelationProfileDrawerContent(
                        uiState = uiState,
                        userEmail = userEmail,
                        isAdmin = partnershipState.isAdmin,
                        adminPendingCount = adminPendingCount,
                        hasPartnerSpaceAccess = myPartnerRequests.isNotEmpty() || activatedPartnerSpaces.isNotEmpty(),
                        isPartnerUser = isPartnerUser,
                        partnerWallets = myPartnerWallets,
                        onTakeSelfieClick = {
                            requestCameraForTarget(PendingCameraTarget.PROFILE_SELFIE)
                        },
                        onOpenSecuritySetup = {
                            securityDialogIsChangeMode = uiState.isSecurityCodeEnabled
                            showSecuritySetupDialog = true
                        },
                        onOpenDisableSecurity = {
                            showDisableSecurityDialog = true
                        },
                        onOpenIdentityVerification = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate(ROUTE_IDENTITY_VERIFICATION) {
                                launchSingleTop = true
                            }
                        },
                        onOpenSignPartnership = {
                            coroutineScope.launch { drawerState.close() }
                            partnershipViewModel.startNewPartnershipRequest()
                            partnershipViewModel.prefillDefaultsIfBlank(uiState.whatsapp, uiState.ville)
                            navController.navigate(ROUTE_PARTNERSHIP_WELCOME) {
                                launchSingleTop = true
                            }
                        },
                        onOpenPartnerSpace = {
                            coroutineScope.launch { drawerState.close() }
                            partnershipViewModel.preparePartnerSpaceEntry(activatedPartnerSpaces)
                            navController.navigate(ROUTE_PARTNER_SPACE) {
                                launchSingleTop = true
                            }
                        },
                        onOpenPartnerWallet = {
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate(ROUTE_PARTNER_WALLET) {
                                launchSingleTop = true
                            }
                        },
                        onOpenAdminPartnerships = {
                            pendingAdminInitialTab = 0
                            pendingAdminAssistantTargetUserId = null
                            coroutineScope.launch { drawerState.close() }
                            navController.navigate(ROUTE_ADMIN_PARTNERSHIPS) {
                                launchSingleTop = true
                            }
                        },
                        appUpdateState = appUpdateState,
                        onOpenAppUpdate = {
                            coroutineScope.launch { drawerState.close() }
                            viewModel.startAppUpdateDownload(context)
                            navController.navigate(ROUTE_APP_UPDATE) {
                                launchSingleTop = true
                            }
                        },
                        onCheckForUpdateClick = {
                            viewModel.checkForAppUpdate(context, showCheckingState = true)
                        },
                        onQrInstallClick = {
                            coroutineScope.launch { drawerState.close() }
                            viewModel.startAppUpdateDownload(
                                context = context,
                                forceRestart = true,
                                allowSameVersion = true,
                                autoLaunchInstaller = true
                            )
                            navController.navigate(ROUTE_APP_UPDATE) {
                                launchSingleTop = true
                            }
                        },
                        onSignOutClick = {
                            coroutineScope.launch {
                                val messaging = com.google.firebase.messaging.FirebaseMessaging.getInstance()
                                if (currentUserId.isNotBlank()) {
                                    runCatching {
                                        messaging.unsubscribeFromTopic("assistant_user_$currentUserId")
                                    }
                                }
                                runCatching {
                                    messaging.unsubscribeFromTopic("assistant_admin_inbox")
                                }
                                UserSessionStore(context.applicationContext).clearProfile()
                                signOutFromFirebase(
                                    credentialManager = credentialManager,
                                    scope = coroutineScope,
                                    onSignOutComplete = {
                                        coroutineScope.launch { drawerState.close() }
                                    }
                                )
                            }
                        }
                    )
                }
            ) {
                BackHandler(enabled = drawerState.isOpen) {
                    coroutineScope.launch { drawerState.close() }
                }
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_LOGIN,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(ROUTE_LOGIN) {
                        LoginScreen(
                            uiState = uiState,
                            userEmail = userEmail,
                            onNomChange = viewModel::onNomChange,
                            onVilleChange = viewModel::onVilleChange,
                            onWhatsappChange = viewModel::onWhatsappChange,
                            onConsentChange = viewModel::onLoginConsentChange,
                            onConnectClick = {
                                viewModel.submitLogin(
                                    fillRequiredToast = loginFillRequiredMsg,
                                    phoneRequiredToast = loginPhoneRequiredMsg,
                                    consentRequiredToast = loginConsentRequiredMsg,
                                    gmailTakenToast = bindingGmailTakenMsg,
                                    phoneTakenToast = bindingPhoneTakenMsg
                                )
                            }
                        )
                    }

                    composable(ROUTE_HOME) {
                        val zoneOptions = remember(context) {
                            context.resources.getStringArray(R.array.zone_options).toList()
                        }
                        HomeScreen(
                            uiState = uiState,
                            unreadCount = unreadCount,
                            scrollRequests = scrollRequests.asSharedFlow(),
                            onNavigateToApercu = {
                                navController.navigate(ROUTE_APERCU) {
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToInbox = {
                                navController.navigate(ROUTE_CONVERSATIONS) {
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToBoutique = {
                                navController.navigate(ROUTE_BOUTIQUE) {
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToPartnersDirectory = {
                                navController.navigate(ROUTE_PARTNERS_DIRECTORY) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenProfile = {
                                coroutineScope.launch { drawerState.open() }
                            },
                            onNomChange = viewModel::onNomChange,
                            onVilleChange = viewModel::onVilleChange,
                            onWhatsappChange = viewModel::onWhatsappChange,
                            onDomaineSelect = viewModel::onDomaineSelect,
                            onMetierChange = viewModel::onMetierChange,
                            onExperienceSelect = viewModel::onExperienceSelect,
                            onDispoSelect = viewModel::onDispoSelect,
                            onZoneSelect = viewModel::onZoneSelect,
                            onZoneAutreChange = viewModel::onZoneAutreChange,
                            onPresentationChange = viewModel::onPresentationChange,
                            onPickPhotos = {
                                if (uiState.photos.size >= MainViewModel.MAX_PHOTOS) {
                                    viewModel.emitToast(maxPhotosMsg)
                                } else {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            onRemovePhoto = viewModel::removePhoto,
                            onOpportuniteChange = viewModel::onOpportuniteChange,
                            onLocationLinkChange = viewModel::onLocationLinkChange,
                            onSocialLinkChange = viewModel::onSocialLinkChange,
                            onCancelEditRefusedProvider = viewModel::cancelEditingRefusedProvider,
                            publicPartnersState = publicPartnersState,
                            onSelectWorkerPartner = { partner ->
                                viewModel.onSelectWorkerPartner(partner, myOwnPartnerIds)
                            },
                            onClearWorkerPartner = viewModel::onClearWorkerPartner,
                            currentUserId = currentUserId,
                            excludedPartnerIds = myOwnPartnerIds,
                            onSubmitClick = { otherTrigger ->
                                viewModel.validateAndSubmit(
                                    otherZoneTrigger = otherTrigger,
                                    fillRequiredToast = fillRequiredMsg,
                                    selfLockedToast = selfAlreadyOnlineToast
                                )
                            },
                            providersState = providersState,
                            conversations = conversationsList,
                            isSendingMessage = uiState.isSendingMessage,
                            myProviders = myProviders,
                            publicPartners = publicPartnersList,
                            onOpenPartner = onOpenAssociatedPartner,
                            onOpenExternalUrl = { url ->
                                openExternalLinkSafely(context, url, viewModel::emitToast)
                            },
                            onOpenConversation = { convId ->
                                navController.navigate(chatRoute(convId)) {
                                    launchSingleTop = true
                                }
                            },
                            onToggleOnline = viewModel::toggleMyProviderOnline,
                            onDeleteProvider = { provider ->
                                viewModel.deleteMyProvider(
                                    provider = provider,
                                    deleteSuccessMsg = deleteSuccessMsg,
                                    deleteErrorFormat = deleteErrorFormat
                                )
                            },
                            onSendServiceRequest = { provider, text, onDone ->
                                viewModel.sendServiceRequest(provider, text, onSuccess = { onDone() })
                            },
                            onResubmitRefusedProvider = { provider ->
                                viewModel.startEditRefusedProvider(
                                    context = context,
                                    provider = provider,
                                    zoneOptions = zoneOptions,
                                    otherZoneTrigger = otherZoneTrigger,
                                    excludedPartnerIds = myOwnPartnerIds
                                ) {}
                            },
                            onNavigateToProfessionalStudy = {
                                navController.navigate(ROUTE_PROFESSIONAL_STUDY) {
                                    launchSingleTop = true
                                }
                            },
                            onWorkerRelativeNomChange = viewModel::onWorkerRelativeNomChange,
                            onWorkerRelativeVilleChange = viewModel::onWorkerRelativeVilleChange,
                            onWorkerRelativeWhatsappChange = viewModel::onWorkerRelativeWhatsappChange,
                            onOpenSelfWorkerForm = {
                                val refusedSelfProvider = if (uiState.isSelfWorkerRefused) {
                                    myProviders.firstOrNull { provider ->
                                        com.example.data.ModerationStatus.fromFirestore(
                                            provider.moderationStatus,
                                            provider.visibility
                                        ) == com.example.data.ModerationStatus.REFUSEE &&
                                            !provider.targetType.equals(
                                                com.example.data.WorkerProviderTargetType.RELATIVE,
                                                ignoreCase = true
                                            )
                                    }
                                } else {
                                    null
                                }
                                val expiredSelfProvider = myProviders.firstOrNull { provider ->
                                    !provider.targetType.equals(
                                        com.example.data.WorkerProviderTargetType.RELATIVE,
                                        ignoreCase = true
                                    ) && provider.isExpired()
                                }
                                val editableSelfProvider = refusedSelfProvider ?: expiredSelfProvider
                                if (editableSelfProvider != null) {
                                    viewModel.startEditRefusedProvider(
                                        context = context,
                                        provider = editableSelfProvider,
                                        zoneOptions = zoneOptions,
                                        otherZoneTrigger = otherZoneTrigger,
                                        excludedPartnerIds = myOwnPartnerIds
                                    ) {}
                                } else {
                                    viewModel.openWorkerFormForSelf(
                                        alreadyOnlineMsg = selfAlreadyOnlineToast,
                                        pendingMsg = selfPendingToast
                                    )
                                }
                            },
                            onOpenRelativeWorkerForm = viewModel::openWorkerFormForRelative,
                            onCloseWorkerFormPopup = viewModel::closeWorkerFormPopup,
                            onWorkerIncludeWhatsappChange = viewModel::onWorkerIncludeWhatsappChange,
                            onRelativeWhatsappSourceChange = viewModel::onRelativeWhatsappSourceChange,
                            onRelativeWhatsappCustomNumberChange = viewModel::onRelativeWhatsappCustomNumberChange,
                            onCallOwner = { phone ->
                                openDialerForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noDialerMsg = boutiqueNoDialerMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            onOpenWhatsapp = { phone ->
                                openWhatsappForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            menuImages = menuImagesState.savedImagesBySlot,
                            onOpenWhatsappWithTitle = { phone, publicationTitle ->
                                openWhatsappForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast,
                                    prefilledMessage = formatPublicationWhatsappPrefillMessage(
                                        context = context,
                                        publicationTitle = publicationTitle
                                    )
                                )
                            },
                            onOpenWhatsappPublication = { payload ->
                                openWhatsappForPublication(
                                    context = context,
                                    payload = payload,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            onUpdateProviderDescriptions = { providerId, presentation, opportunite, onResult ->
                                viewModel.updateProviderDescriptions(
                                    providerId = providerId,
                                    presentation = presentation,
                                    opportunite = opportunite,
                                    successMsg = editDescSavedMsg,
                                    errorFormat = editDescErrorFormat,
                                    onResult = onResult
                                )
                            },
                            onBoostFeedback = viewModel::emitToast,
                            onOpenBoostForm = viewModel::openBoostRequestForm
                        )
                    }

                    composable(ROUTE_PROFESSIONAL_STUDY) {
                        ProfessionalStudyScreen(
                            studyForm = uiState.professionalStudyForm,
                            publicStudiesState = publicProfessionalStudiesState,
                            myStudies = myProfessionalStudies,
                            currentUserId = currentUserId,
                            onBack = safeNavigateBack,
                            onToggleFormExpanded = viewModel::toggleProfessionalStudyFormExpanded,
                            onCollapseForm = { viewModel.setProfessionalStudyFormExpanded(false) },
                            onFullNameChange = viewModel::onStudyFullNameChange,
                            onCityChange = viewModel::onStudyCityChange,
                            onPhoneChange = viewModel::onStudyPhoneChange,
                            onStudyFieldOptionSelect = viewModel::onStudyFieldOptionSelected,
                            onStudyFieldCustomChange = viewModel::onStudyFieldCustomChange,
                            onInstitutionChange = viewModel::onStudyInstitutionChange,
                            onEducationLevelOptionSelect = viewModel::onStudyEducationLevelOptionSelected,
                            onEducationLevelCustomChange = viewModel::onStudyEducationLevelCustomChange,
                            onDiplomaOptionSelect = viewModel::onStudyDiplomaOptionSelected,
                            onDiplomaCustomChange = viewModel::onStudyDiplomaCustomChange,
                            onSpecialtyChange = viewModel::onStudySpecialtyChange,
                            onSkillsChange = viewModel::onStudySkillsChange,
                            onExperiencesChange = viewModel::onStudyExperiencesChange,
                            onDescriptionChange = viewModel::onStudyDescriptionChange,
                            onPickPhoto = {
                                studyPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearPhoto = viewModel::clearProfessionalStudyPhoto,
                            onPickCv = {
                                studyCvDocumentLauncher.launch(arrayOf("application/pdf", "image/*"))
                            },
                            onClearCv = viewModel::clearProfessionalStudyCv,
                            onSubmitClick = {
                                viewModel.validateAndSubmitProfessionalStudy(
                                    fillRequiredToast = fillRequiredMsg,
                                    missingCvToast = studyMissingCvMsg
                                )
                            },
                            onCancelEditRefused = viewModel::cancelEditingRefusedProfessionalStudy,
                            onResubmitRefusedStudy = viewModel::startEditRefusedProfessionalStudy,
                            onDeleteStudy = { study ->
                                viewModel.deleteMyProfessionalStudy(
                                    study = study,
                                    deleteSuccessMsg = studyDeleteSuccessMsg,
                                    deleteErrorFormat = deleteErrorFormat
                                )
                            },
                            onDownloadOrOpenCv = openOrDownloadStudyCv,
                            accountPhoneNumber = uiState.whatsapp,
                            conversations = conversationsList,
                            isSendingMessage = uiState.isSendingMessage,
                            onIncludeWhatsappChange = viewModel::onStudyIncludeWhatsappChange,
                            onOpenInbox = {
                                navController.navigate(ROUTE_CONVERSATIONS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenConversation = { convId ->
                                navController.navigate(chatRoute(convId)) {
                                    launchSingleTop = true
                                }
                            },
                            onSendMessageToOwner = { study, text, onDone ->
                                viewModel.sendProfessionalStudyMessage(study, text, onSuccess = { onDone() })
                            },
                            onCallOwner = { phone ->
                                openDialerForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noDialerMsg = boutiqueNoDialerMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            onOpenWhatsapp = { phone ->
                                openWhatsappForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            onOpenWhatsappWithTitle = { phone, publicationTitle ->
                                openWhatsappForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast,
                                    prefilledMessage = formatPublicationWhatsappPrefillMessage(
                                        context = context,
                                        publicationTitle = publicationTitle
                                    )
                                )
                            },
                            onOpenWhatsappPublication = { payload ->
                                openWhatsappForPublication(
                                    context = context,
                                    payload = payload,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            onUpdateStudyDescriptions = { studyId, description, experiences, onResult ->
                                viewModel.updateProfessionalStudyDescriptions(
                                    studyId = studyId,
                                    description = description,
                                    experiences = experiences,
                                    successMsg = editDescSavedMsg,
                                    errorFormat = editDescErrorFormat,
                                    onResult = onResult
                                )
                            },
                            onBoostFeedback = viewModel::emitToast,
                            onOpenBoostForm = viewModel::openBoostRequestForm
                        )
                    }

                    composable(ROUTE_APERCU) {
                        val zoneOptions = remember(context) {
                            context.resources.getStringArray(R.array.zone_options).toList()
                        }
                        ApercuScreen(
                            currentUserId = currentUserId,
                            providersState = providersState,
                            conversations = conversationsList,
                            unreadCount = unreadCount,
                            isSendingMessage = uiState.isSendingMessage,
                            onBack = safeNavigateBack,
                            onOpenInbox = {
                                navController.navigate(ROUTE_CONVERSATIONS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenConversation = { convId ->
                                navController.navigate(chatRoute(convId)) {
                                    launchSingleTop = true
                                }
                            },
                            onToggleOnline = viewModel::toggleMyProviderOnline,
                            onDeleteProvider = { provider ->
                                viewModel.deleteMyProvider(
                                    provider = provider,
                                    deleteSuccessMsg = deleteSuccessMsg,
                                    deleteErrorFormat = deleteErrorFormat
                                )
                            },
                            onSendServiceRequest = { provider, text, onDone ->
                                viewModel.sendServiceRequest(provider, text, onSuccess = { onDone() })
                            },
                            myProviders = myProviders,
                            onResubmitRefusedProvider = { provider ->
                                viewModel.startEditRefusedProvider(
                                    context = context,
                                    provider = provider,
                                    zoneOptions = zoneOptions,
                                    otherZoneTrigger = otherZoneTrigger,
                                    excludedPartnerIds = myOwnPartnerIds
                                ) {
                                    navController.navigate(ROUTE_HOME) {
                                        popUpTo(ROUTE_HOME) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            publicPartners = publicPartnersList,
                            onOpenPartner = onOpenAssociatedPartner,
                            onOpenExternalUrl = { url ->
                                openExternalLinkSafely(context, url, viewModel::emitToast)
                            },
                            onCallOwner = { phone ->
                                openDialerForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noDialerMsg = boutiqueNoDialerMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            onOpenWhatsapp = { phone ->
                                openWhatsappForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            onOpenWhatsappWithTitle = { phone, publicationTitle ->
                                openWhatsappForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast,
                                    prefilledMessage = formatPublicationWhatsappPrefillMessage(
                                        context = context,
                                        publicationTitle = publicationTitle
                                    )
                                )
                            },
                            onOpenWhatsappPublication = { payload ->
                                openWhatsappForPublication(
                                    context = context,
                                    payload = payload,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            onUpdateProviderDescriptions = { providerId, presentation, opportunite, onResult ->
                                viewModel.updateProviderDescriptions(
                                    providerId = providerId,
                                    presentation = presentation,
                                    opportunite = opportunite,
                                    successMsg = editDescSavedMsg,
                                    errorFormat = editDescErrorFormat,
                                    onResult = onResult
                                )
                            },
                            onBoostFeedback = viewModel::emitToast,
                            onOpenBoostForm = viewModel::openBoostRequestForm
                        )
                    }

                    composable(ROUTE_BOUTIQUE) {
                        BoutiqueScreen(
                            currentUserId = currentUserId,
                            selectedSelectorCategory = uiState.boutiqueForm.selectedSelectorCategory,
                            listingsState = boutiqueListingsState,
                            conversations = conversationsList,
                            unreadCount = unreadCount,
                            isSendingMessage = uiState.isSendingMessage,
                            onBack = safeNavigateBack,
                            onOpenInbox = {
                                navController.navigate(ROUTE_CONVERSATIONS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenConversation = { convId ->
                                navController.navigate(chatRoute(convId)) {
                                    launchSingleTop = true
                                }
                            },
                            onSelectorCategoryChange = viewModel::onBoutiqueSelectorChange,
                            onProceedToForm = {
                                viewModel.proceedToSelectedBoutiqueForm(boutiqueSelectTypeMsg)
                            },
                            onDeleteListing = { listing ->
                                viewModel.deleteMyBoutiqueListing(
                                    listing = listing,
                                    deleteSuccessMsg = boutiqueDeleteSuccessMsg,
                                    deleteErrorFormat = deleteErrorFormat
                                )
                            },
                            onSendMessageToOwner = { listing, text, onDone ->
                                viewModel.sendBoutiqueMessage(listing, text, onSuccess = { onDone() })
                            },
                            onCallOwner = { phone ->
                                openDialerForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noDialerMsg = boutiqueNoDialerMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            onOpenWhatsapp = { phone ->
                                openWhatsappForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            onOpenWhatsappWithTitle = { phone, publicationTitle ->
                                openWhatsappForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast,
                                    prefilledMessage = formatPublicationWhatsappPrefillMessage(
                                        context = context,
                                        publicationTitle = publicationTitle
                                    )
                                )
                            },
                            onOpenWhatsappPublication = { payload ->
                                openWhatsappForPublication(
                                    context = context,
                                    payload = payload,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = viewModel::emitToast
                                )
                            },
                            myListings = myBoutiqueListings,
                            onResubmitRefusedListing = { listing ->
                                viewModel.startEditRefusedBoutiqueListing(
                                    context = context,
                                    listing = listing,
                                    excludedPartnerIds = myOwnPartnerIds
                                ) {
                                    navController.navigate(ROUTE_BOUTIQUE_FORM) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            publicPartners = publicPartnersList,
                            onOpenPartner = onOpenAssociatedPartner,
                            onOpenExternalUrl = { url ->
                                openExternalLinkSafely(context, url, viewModel::emitToast)
                            },
                            onUpdateListingDescriptions = { listingId, category, description, servicesInfo, onResult ->
                                viewModel.updateBoutiqueListingDescriptions(
                                    listingId = listingId,
                                    category = category,
                                    description = description,
                                    servicesInfo = servicesInfo,
                                    successMsg = editDescSavedMsg,
                                    errorFormat = editDescErrorFormat,
                                    onResult = onResult
                                )
                            },
                            onBoostFeedback = viewModel::emitToast,
                            onOpenBoostForm = viewModel::openBoostRequestForm
                        )
                    }

                    composable(ROUTE_BOUTIQUE_FORM) {
                        val bForm = uiState.boutiqueForm
                        val maxPhotosForCategory = bForm.activeCategory.maxPhotos
                        BoutiqueFormScreen(
                            boutiqueForm = bForm,
                            accountPhoneNumber = uiState.whatsapp,
                            onBack = safeNavigateBack,
                            onTitleChange = viewModel::onBoutiqueTitleChange,
                            onPriceChange = viewModel::onBoutiquePriceChange,
                            onHasPassageChange = viewModel::onBoutiqueHasPassageChange,
                            onPassagePriceChange = viewModel::onBoutiquePassagePriceChange,
                            onHasJourneeChange = viewModel::onBoutiqueHasJourneeChange,
                            onJourneePriceChange = viewModel::onBoutiqueJourneePriceChange,
                            onPropertyTypeSelect = viewModel::onBoutiquePropertyTypeSelect,
                            onTransactionModeSelect = viewModel::onBoutiqueTransactionModeSelect,
                            onLocationChange = viewModel::onBoutiqueLocationChange,
                            onLocationLinkChange = viewModel::onBoutiqueLocationLinkChange,
                            onSocialLinkChange = viewModel::onBoutiqueSocialLinkChange,
                            onDescriptionChange = viewModel::onBoutiqueDescriptionChange,
                            onServicesInfoChange = viewModel::onBoutiqueServicesInfoChange,
                            onPickPhotos = {
                                if (bForm.photos.size >= maxPhotosForCategory) {
                                    viewModel.emitToast(boutiqueMaxPhotosFormat.format(maxPhotosForCategory))
                                } else {
                                    val req = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    if (maxPhotosForCategory <= 2) {
                                        boutiquePhotoPickerMax2.launch(req)
                                    } else {
                                        boutiquePhotoPickerMax3.launch(req)
                                    }
                                }
                            },
                            onRemovePhoto = viewModel::removeBoutiquePhoto,
                            onIncludeWhatsappChange = viewModel::onBoutiqueIncludeWhatsappChange,
                            onCancelEditRefusedListing = viewModel::cancelEditingRefusedBoutiqueListing,
                            publicPartnersState = publicPartnersState,
                            onSelectPartner = { partner ->
                                viewModel.onSelectBoutiquePartner(partner, myOwnPartnerIds)
                            },
                            onClearPartner = viewModel::onClearBoutiquePartner,
                            currentUserId = currentUserId,
                            excludedPartnerIds = myOwnPartnerIds,
                            onPublishClick = {
                                viewModel.validateAndSubmitBoutiqueForPayment(
                                    fillRequiredToast = fillRequiredMsg,
                                    missingPhoneToast = boutiqueMissingPhoneMsg
                                )
                            }
                        )
                    }

                    composable(ROUTE_BOOST_FORM) {
                        BoostRequestFormScreen(
                            formState = uiState.boostForm,
                            accountPhone = uiState.whatsapp,
                            onBack = safeNavigateBack,
                            onSelectDuration = viewModel::onBoostDurationSelected,
                            onSelectContactSource = viewModel::onBoostContactSourceSelected,
                            onCustomContactChange = viewModel::onBoostCustomContactChanged,
                            onWebsiteUrlChange = viewModel::onBoostWebsiteChanged,
                            onPickVideoClick = {
                                boostVideoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onRemoveVideoClick = viewModel::onRemoveBoostVideo,
                            onSubmitForRecapClick = {
                                viewModel.openBoostRecapIfValid(
                                    invalidPhoneMsg = boostContactErrorMsg,
                                    invalidWebsiteMsg = boostWebsiteErrorMsg
                                )
                            },
                            onDismissRecapDialog = viewModel::dismissBoostRecapDialog,
                            onConfirmRecapAndProceedToPayment = viewModel::proceedBoostToPayment
                        )
                    }

                    composable(ROUTE_PAIEMENT) {
                        val canShowPayment = when (uiState.activePaymentFlow) {
                            PaymentFlowType.WORKER_PROFILE -> uiState.isValidatedForPayment
                            PaymentFlowType.BOUTIQUE_LISTING -> uiState.boutiqueForm.isValidatedForPayment
                            PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION -> partnershipState.isValidatedForSpacePayment
                            PaymentFlowType.PARTNER_PUBLICATION -> partnershipState.isValidatedForPubPayment
                            PaymentFlowType.PROFESSIONAL_STUDY -> uiState.professionalStudyForm.isValidatedForPayment
                            PaymentFlowType.PUBLICATION_BOOST -> {
                                uiState.boostForm.payload != null &&
                                    uiState.boostForm.resolvedPhone(uiState.whatsapp).count { it.isDigit() } >= 8
                            }
                        }
                        if (canShowPayment) {
                            val compressor: suspend (List<com.example.ui.SelectedPhoto>) -> List<String> = { photos ->
                                photos.mapNotNull { photo ->
                                    ImageCompressionHelper.compressUriToBase64(
                                        context.applicationContext,
                                        photo.uri
                                    )
                                }
                            }
                            PaiementScreen(
                                uiState = uiState,
                                onBack = safeNavigateBack,
                                onConfirmWavePayment = {
                                    when (uiState.activePaymentFlow) {
                                        PaymentFlowType.BOUTIQUE_LISTING -> {
                                            viewModel.confirmBoutiquePaymentAndPublish(
                                                compressPhotos = compressor,
                                                publishSuccessMsg = boutiquePublishSuccessMsg,
                                                publishErrorFormat = publishErrorFormat
                                            )
                                        }
                                        PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION -> {
                                            partnershipViewModel.createPendingActivationPaymentAndOpenWave()
                                        }
                                        PaymentFlowType.PARTNER_PUBLICATION -> {
                                            val partnerProfile = paymentTargetPartnerProfile
                                            if (partnerProfile != null) {
                                                partnershipViewModel.createPendingPublicationAndOpenWave(
                                                    context = context,
                                                    partner = partnerProfile,
                                                    ownerPhone = uiState.whatsapp
                                                )
                                            } else {
                                                partnershipViewModel.emitToast("Profil partenaire introuvable.")
                                            }
                                        }
                                        PaymentFlowType.PROFESSIONAL_STUDY -> {
                                            viewModel.confirmProfessionalStudyPaymentAndPublish(
                                                publishSuccessMsg = studyPublishSuccessMsg,
                                                publishErrorFormat = publishErrorFormat
                                            )
                                        }
                                        PaymentFlowType.PUBLICATION_BOOST -> {
                                            viewModel.confirmBoostWavePayment(
                                                successMsgFormat = boostWaveSubmittedMsgFormat,
                                                errorFormat = publishErrorFormat
                                            )
                                        }
                                        PaymentFlowType.WORKER_PROFILE -> {
                                            viewModel.confirmPaymentAndPublish(
                                                otherZoneTrigger = otherZoneTrigger,
                                                compressPhotos = compressor,
                                                publishSuccessMsg = publishSuccessMsg,
                                                publishErrorFormat = publishErrorFormat
                                            )
                                        }
                                    }
                                },
                                partnershipState = partnershipState,
                                partnershipConfigs = partnershipConfigs,
                                onWaveReferenceChange = partnershipViewModel::onWaveReferenceInputChange,
                                onValidatePartnershipWaveReference = {
                                    if (uiState.activePaymentFlow == PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION) {
                                        partnershipViewModel.confirmPendingSpaceActivationWave()
                                    } else if (uiState.activePaymentFlow == PaymentFlowType.PARTNER_PUBLICATION) {
                                        partnershipViewModel.confirmPendingPublicationWave()
                                    }
                                },
                                onReopenWaveForAmount = { amountCfa ->
                                    val targetUrl = buildWaveUrlWithAmount(waveUrl, amountCfa)
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                                    } catch (_: ActivityNotFoundException) {
                                        partnershipViewModel.emitToast(noBrowserMsg)
                                    }
                                },
                                myWallets = myPartnerWallets,
                                preferredWalletPartnerId = paymentTargetPartnerProfile?.partnerId,
                                isPayingWithWallet = partnershipState.isPayingWithWallet,
                                insufficientBalanceDialogSignal = walletInsufficientDialogNonce,
                                onPayWithWallet = { walletPartnerId ->
                                    when (uiState.activePaymentFlow) {
                                        PaymentFlowType.BOUTIQUE_LISTING -> {
                                            viewModel.confirmBoutiqueWalletPaymentAndPublish(
                                                walletPartnerId = walletPartnerId,
                                                compressPhotos = compressor,
                                                publishSuccessMsg = boutiqueWalletPublishSuccessMsg,
                                                publishErrorFormat = publishErrorFormat
                                            )
                                        }
                                        PaymentFlowType.PARTNERSHIP_SPACE_ACTIVATION -> {
                                            partnershipViewModel.paySpaceActivationWithWallet(walletPartnerId)
                                        }
                                        PaymentFlowType.PARTNER_PUBLICATION -> {
                                            val partnerProfile = paymentTargetPartnerProfile
                                            if (partnerProfile != null) {
                                                partnershipViewModel.payPublicationWithWallet(
                                                    context = context,
                                                    partner = partnerProfile,
                                                    walletPartnerId = walletPartnerId,
                                                    ownerPhone = uiState.whatsapp
                                                )
                                            } else {
                                                partnershipViewModel.emitToast("Profil partenaire introuvable.")
                                            }
                                        }
                                        PaymentFlowType.PROFESSIONAL_STUDY -> {
                                            viewModel.confirmProfessionalStudyWalletPaymentAndPublish(
                                                walletPartnerId = walletPartnerId,
                                                publishSuccessMsg = studyWalletPublishSuccessMsg,
                                                publishErrorFormat = publishErrorFormat
                                            )
                                        }
                                        PaymentFlowType.PUBLICATION_BOOST -> {
                                            viewModel.payBoostWithWallet(
                                                walletPartnerId = walletPartnerId,
                                                successMsgFormat = boostWalletSubmittedMsgFormat,
                                                errorFormat = publishErrorFormat
                                            )
                                        }
                                        PaymentFlowType.WORKER_PROFILE -> {
                                            viewModel.confirmWalletPaymentAndPublish(
                                                walletPartnerId = walletPartnerId,
                                                otherZoneTrigger = otherZoneTrigger,
                                                compressPhotos = compressor,
                                                publishSuccessMsg = walletPublishSuccessMsg,
                                                publishErrorFormat = publishErrorFormat
                                            )
                                        }
                                    }
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                if (!navController.popBackStack(ROUTE_HOME, inclusive = false)) {
                                    navController.navigate(ROUTE_HOME) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        }
                    }

                    composable(ROUTE_CONVERSATIONS) {
                        val zoneOptions = remember(context) {
                            context.resources.getStringArray(R.array.zone_options).toList()
                        }
                        val convNowMs = com.example.data.rememberCurrentEpochMs()
                        val hasExpiredSelfProvider = remember(myProviders, convNowMs) {
                            myProviders.any { provider ->
                                !provider.targetType.equals(
                                    com.example.data.WorkerProviderTargetType.RELATIVE,
                                    ignoreCase = true
                                ) && provider.isExpired(convNowMs)
                            }
                        }
                        val isSelfOnlineForShortcuts = uiState.isSelfWorkerOnlineConfirmed && !hasExpiredSelfProvider
                        ConversationsScreen(
                            currentUserId = currentUserId,
                            conversationsState = conversationsState,
                            onBack = safeNavigateBack,
                            onOpenConversation = { convId ->
                                navController.navigate(chatRoute(convId)) {
                                    launchSingleTop = true
                                }
                            },
                            onHideConversation = viewModel::hideConversation,
                            assistantThread = myAssistantThread,
                            assistantMessages = assistantMessages,
                            isSendingAssistantMessage = uiState.isSendingAssistantMessage,
                            onSendAssistantMessage = { text -> viewModel.sendUserAssistantMessage(text) },
                            onSelectBoutiqueCategory = { category ->
                                viewModel.openBoutiqueCategoryFormDirect(category)
                            },
                            onOpenPersonalInfoSelfForm = {
                                val refusedSelfProvider = if (uiState.isSelfWorkerRefused) {
                                    myProviders.firstOrNull { provider ->
                                        com.example.data.ModerationStatus.fromFirestore(
                                            provider.moderationStatus,
                                            provider.visibility
                                        ) == com.example.data.ModerationStatus.REFUSEE &&
                                            !provider.targetType.equals(
                                                com.example.data.WorkerProviderTargetType.RELATIVE,
                                                ignoreCase = true
                                            )
                                    }
                                } else {
                                    null
                                }
                                val expiredSelfProvider = myProviders.firstOrNull { provider ->
                                    !provider.targetType.equals(
                                        com.example.data.WorkerProviderTargetType.RELATIVE,
                                        ignoreCase = true
                                    ) && provider.isExpired(convNowMs)
                                }
                                val editableSelfProvider = refusedSelfProvider ?: expiredSelfProvider
                                if (editableSelfProvider != null) {
                                    viewModel.startEditRefusedProvider(
                                        context = context,
                                        provider = editableSelfProvider,
                                        zoneOptions = zoneOptions,
                                        otherZoneTrigger = otherZoneTrigger,
                                        excludedPartnerIds = myOwnPartnerIds
                                    ) {
                                        navController.navigate(ROUTE_WORKER_FORM) {
                                            launchSingleTop = true
                                        }
                                    }
                                } else if (uiState.isSelfWorkerPendingValidation) {
                                    viewModel.emitToast(selfPendingToast)
                                } else if (!isSelfOnlineForShortcuts) {
                                    viewModel.openWorkerFormForSelf(
                                        alreadyOnlineMsg = selfAlreadyOnlineToast,
                                        pendingMsg = selfPendingToast
                                    )
                                    navController.navigate(ROUTE_WORKER_FORM) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onOpenPersonalInfoRelativeForm = {
                                viewModel.openWorkerFormForRelative()
                                navController.navigate(ROUTE_WORKER_FORM) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenProfessionalStudyForm = {
                                viewModel.setProfessionalStudyFormExpanded(true)
                                navController.navigate(ROUTE_PROFESSIONAL_STUDY) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenPartnershipForm = { activityType ->
                                partnershipViewModel.startNewPartnershipRequest()
                                partnershipViewModel.prefillDefaultsIfBlank(uiState.whatsapp, uiState.ville)
                                partnershipViewModel.selectActivityType(activityType)
                                if (isPartnershipLimitReached) {
                                    navController.navigate(ROUTE_PARTNERSHIP_WELCOME) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    partnershipViewModel.proceedFromWelcomeToForm()
                                }
                            },
                            onOpenPartnershipWelcome = {
                                partnershipViewModel.startNewPartnershipRequest()
                                partnershipViewModel.prefillDefaultsIfBlank(uiState.whatsapp, uiState.ville)
                                navController.navigate(ROUTE_PARTNERSHIP_WELCOME) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenPartnerSpace = {
                                partnershipViewModel.preparePartnerSpaceEntry(activatedPartnerSpaces)
                                navController.navigate(ROUTE_PARTNER_SPACE) {
                                    launchSingleTop = true
                                }
                            },
                            hasPartnerSpace = activatedPartnerSpaces.isNotEmpty(),
                            onOpenIdentityVerification = {
                                navController.navigate(ROUTE_IDENTITY_VERIFICATION) {
                                    launchSingleTop = true
                                }
                            },
                            isSelfWorkerOnlineConfirmed = isSelfOnlineForShortcuts,
                            isSelfWorkerPendingValidation = uiState.isSelfWorkerPendingValidation,
                            onViewMyOnlineProfile = {
                                navController.navigate(ROUTE_APERCU) {
                                    launchSingleTop = true
                                }
                            },
                            unreadAssistantCount = unreadAssistantCount,
                            openAssistantTrigger = openAssistantTrigger,
                            onAssistantOpened = viewModel::markAssistantThreadRead,
                            onDeleteConversation = viewModel::deleteConversation,
                            onDeleteAssistantMessage = viewModel::deleteAssistantMessage,
                            onDeleteAssistantThread = viewModel::deleteMyAssistantThread,
                            myBoostRequests = myBoostRequests,
                            onOpenExternalUrl = { url ->
                                openExternalLinkSafely(context, url, viewModel::emitToast)
                            },
                            myPartnerPayments = myPartnerPayments,
                            myPartnerSpaces = myPartnerSpaces,
                            myPartnerRequests = myPartnerRequests,
                            myPartnerPublications = myPartnerPublications,
                            onEditPaymentDossier = { msg ->
                                when (msg.paymentDossierType) {
                                    com.example.data.PaymentDossierTypes.PUBLICATION_BOOST -> {
                                        val targetBoostId = msg.paymentTargetId.ifBlank { msg.boostRequestId }
                                        val req = myBoostRequests.firstOrNull {
                                            it.boostId == targetBoostId || it.id == targetBoostId
                                        }
                                        if (req == null) {
                                            viewModel.emitToast(dossierUnavailableMsg)
                                        } else {
                                            viewModel.startEditRejectedBoostRequest(req)
                                        }
                                    }
                                    com.example.data.PaymentDossierTypes.PUBLICATION_PARTENAIRE -> {
                                        partnershipViewModel.startEditRejectedPublicationFromDossier(
                                            publicationId = msg.paymentTargetId
                                        ) {
                                            partnershipViewModel.emitToast(dossierUnavailableMsg)
                                        }
                                    }
                                    com.example.data.PaymentDossierTypes.MISE_EN_LIGNE_PARTENAIRE,
                                    com.example.data.PaymentDossierTypes.ACTIVATION_ESPACE -> {
                                        partnershipViewModel.startEditRejectedPartnershipFromDossier(
                                            partnerId = msg.paymentPartnerId.ifBlank { msg.paymentTargetId },
                                            paymentId = msg.paymentId,
                                            amountCfa = msg.paymentAmountCfa
                                        ) {
                                            partnershipViewModel.emitToast(dossierUnavailableMsg)
                                        }
                                    }
                                    else -> {
                                        val targetBoostId = msg.paymentTargetId.ifBlank { msg.boostRequestId }
                                        val req = if (targetBoostId.isNotBlank()) {
                                            myBoostRequests.firstOrNull {
                                                it.boostId == targetBoostId || it.id == targetBoostId
                                            }
                                        } else {
                                            null
                                        }
                                        if (req != null) {
                                            viewModel.startEditRejectedBoostRequest(req)
                                        } else {
                                            viewModel.emitToast(dossierUnavailableMsg)
                                        }
                                    }
                                }
                            },
                            onRetryPaymentDossier = { msg ->
                                when (msg.paymentDossierType) {
                                    com.example.data.PaymentDossierTypes.PUBLICATION_BOOST -> {
                                        val targetBoostId = msg.paymentTargetId.ifBlank { msg.boostRequestId }
                                        val req = myBoostRequests.firstOrNull {
                                            it.boostId == targetBoostId || it.id == targetBoostId
                                        }
                                        if (req == null) {
                                            viewModel.emitToast(dossierUnavailableMsg)
                                        } else {
                                            viewModel.retryRejectedBoostPayment(req)
                                        }
                                    }
                                    com.example.data.PaymentDossierTypes.PUBLICATION_PARTENAIRE -> {
                                        partnershipViewModel.startRetryRejectedPublicationPayment(
                                            publicationId = msg.paymentTargetId
                                        ) {
                                            partnershipViewModel.emitToast(dossierUnavailableMsg)
                                        }
                                    }
                                    com.example.data.PaymentDossierTypes.MISE_EN_LIGNE_PARTENAIRE,
                                    com.example.data.PaymentDossierTypes.ACTIVATION_ESPACE -> {
                                        partnershipViewModel.startRetryRejectedPartnershipPayment(
                                            paymentId = msg.paymentId,
                                            partnerId = msg.paymentPartnerId.ifBlank { msg.paymentTargetId },
                                            amountCfa = msg.paymentAmountCfa
                                        ) {
                                            partnershipViewModel.emitToast(dossierUnavailableMsg)
                                        }
                                    }
                                    else -> {
                                        val targetBoostId = msg.paymentTargetId.ifBlank { msg.boostRequestId }
                                        val req = if (targetBoostId.isNotBlank()) {
                                            myBoostRequests.firstOrNull {
                                                it.boostId == targetBoostId || it.id == targetBoostId
                                            }
                                        } else {
                                            null
                                        }
                                        if (req != null) {
                                            viewModel.retryRejectedBoostPayment(req)
                                        } else {
                                            viewModel.emitToast(dossierUnavailableMsg)
                                        }
                                    }
                                }
                            }
                        )
                    }

                    composable(ROUTE_WORKER_FORM) {
                        WorkerFormStandaloneScreen(
                            uiState = uiState,
                            scrollRequests = scrollRequests.asSharedFlow(),
                            publicPartnersState = publicPartnersState,
                            currentUserId = currentUserId,
                            excludedPartnerIds = myOwnPartnerIds,
                            onBack = {
                                viewModel.closeWorkerFormPopup()
                                safeNavigateBack()
                            },
                            onCancelEditRefusedProvider = {
                                viewModel.cancelEditingRefusedProvider()
                                safeNavigateBack()
                            },
                            onWorkerRelativeNomChange = viewModel::onWorkerRelativeNomChange,
                            onWorkerRelativeVilleChange = viewModel::onWorkerRelativeVilleChange,
                            onWorkerRelativeWhatsappChange = viewModel::onWorkerRelativeWhatsappChange,
                            onDomaineSelect = viewModel::onDomaineSelect,
                            onMetierChange = viewModel::onMetierChange,
                            onExperienceSelect = viewModel::onExperienceSelect,
                            onDispoSelect = viewModel::onDispoSelect,
                            onZoneSelect = viewModel::onZoneSelect,
                            onZoneAutreChange = viewModel::onZoneAutreChange,
                            onPresentationChange = viewModel::onPresentationChange,
                            onPickPhotos = {
                                if (uiState.photos.size >= MainViewModel.MAX_PHOTOS) {
                                    viewModel.emitToast(maxPhotosMsg)
                                } else {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            onRemovePhoto = viewModel::removePhoto,
                            onOpportuniteChange = viewModel::onOpportuniteChange,
                            onLocationLinkChange = viewModel::onLocationLinkChange,
                            onSocialLinkChange = viewModel::onSocialLinkChange,
                            onSelectWorkerPartner = { partner ->
                                viewModel.onSelectWorkerPartner(partner, myOwnPartnerIds)
                            },
                            onClearWorkerPartner = viewModel::onClearWorkerPartner,
                            onIncludeWhatsappChange = viewModel::onWorkerIncludeWhatsappChange,
                            onRelativeWhatsappSourceChange = viewModel::onRelativeWhatsappSourceChange,
                            onRelativeWhatsappCustomNumberChange = viewModel::onRelativeWhatsappCustomNumberChange,
                            onSubmitClick = { otherTrigger ->
                                viewModel.validateAndSubmit(
                                    otherZoneTrigger = otherTrigger,
                                    fillRequiredToast = fillRequiredMsg,
                                    selfLockedToast = selfAlreadyOnlineToast
                                )
                            }
                        )
                    }

                    composable(
                        route = ROUTE_CHAT,
                        arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val conversationId = backStackEntry.arguments?.getString("conversationId").orEmpty()
                        val conversation = conversationsList.firstOrNull { it.id == conversationId }
                        ChatScreen(
                            conversationId = conversationId,
                            currentUserId = currentUserId,
                            conversation = conversation,
                            messagesState = activeMessagesState,
                            isSendingMessage = uiState.isSendingMessage,
                            onEnterChat = { id -> viewModel.setActiveChatConversation(id) },
                            onLeaveChat = { viewModel.setActiveChatConversation(null) },
                            onMarkRead = viewModel::markConversationRead,
                            onSendReply = { conv, text, onSent ->
                                viewModel.sendReplyInConversation(conv, text, onSent = onSent)
                            },
                            onBack = safeNavigateBack,
                            onDeleteConversation = { conv, onDeleted ->
                                viewModel.deleteConversation(conv, onDeleted = onDeleted)
                            },
                            onDeleteConversationById = { convId, onDeleted ->
                                viewModel.deleteConversationById(convId, onDeleted = onDeleted)
                            }
                        )
                    }

                    composable(ROUTE_IDENTITY_VERIFICATION) {
                        IdentityVerificationScreen(
                            uiState = uiState,
                            rectoBase64Draft = idRectoBase64Draft,
                            versoBase64Draft = idVersoBase64Draft,
                            onRequestCaptureIdSide = { side, useCamera ->
                                if (useCamera) {
                                    val target = if (side == IdCardSide.RECTO) {
                                        PendingCameraTarget.ID_RECTO
                                    } else {
                                        PendingCameraTarget.ID_VERSO
                                    }
                                    requestCameraForTarget(target)
                                } else {
                                    pendingIdSideForGallery = side
                                    idPhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            onBack = safeNavigateBack,
                            onSubmit = { docs, recto, verso, accepted ->
                                viewModel.saveIdentityVerification(
                                    docTypes = docs,
                                    rectoBase64 = recto,
                                    versoBase64 = verso,
                                    termsAccepted = accepted,
                                    savedMsg = idSavedMsg
                                )
                            },
                            onValidationError = viewModel::emitToast
                        )
                    }

                    composable(ROUTE_PARTNERSHIP_WELCOME) {
                        PartnershipWelcomeScreen(
                            selectedActivityType = partnershipState.selectedActivityType,
                            myRequests = myPartnerRequests,
                            mySpaces = myPartnerSpaces,
                            onSelectActivityType = partnershipViewModel::selectActivityType,
                            onNextClick = {
                                partnershipViewModel.startNewPartnershipRequest()
                                partnershipViewModel.prefillDefaultsIfBlank(uiState.whatsapp, uiState.ville)
                                partnershipViewModel.proceedFromWelcomeToForm()
                            },
                            onOpenMyPartnerSpace = {
                                partnershipViewModel.preparePartnerSpaceEntry(activatedPartnerSpaces)
                                navController.navigate(ROUTE_PARTNER_SPACE) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenPartnersDirectory = {
                                navController.navigate(ROUTE_PARTNERS_DIRECTORY) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = safeNavigateBack,
                            myPrivateProfiles = myPartnerPrivateProfiles,
                            myPublicProfiles = myPartnerPublicProfiles,
                            createdPartnershipsCount = partnershipCreationCount,
                            isCreationLimitReached = isPartnershipLimitReached,
                            onActivatePartnerSpace = partnershipViewModel::loadPartnershipForSpaceActivation,
                            onResubmitRefusedRequest = partnershipViewModel::loadRejectedPartnershipRequestForEdit,
                            onDeleteRefusedRequest = partnershipViewModel::deleteMyRefusedPartnershipRequest
                        )
                    }

                    composable(ROUTE_PARTNERSHIP_FORM) {
                        val activeConfig = partnershipConfigs[partnershipState.selectedActivityType]
                            ?: com.example.data.DefaultPartnershipFormSchemas.defaultConfigFor(
                                partnershipState.selectedActivityType
                            )
                        PartnershipFormScreen(
                            uiState = partnershipState,
                            formConfig = activeConfig,
                            onBack = safeNavigateBack,
                            onFieldChange = partnershipViewModel::onFormFieldChange,
                            onAllowPublicGmailChange = partnershipViewModel::onAllowPublicGmailChange,
                            onPickLogoClick = {
                                partnerLogoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearLogoClick = partnershipViewModel::clearPartnerLogo,
                            onSpaceRequestedChange = partnershipViewModel::onSpaceRequestedChange,
                            onSubmitClick = {
                                partnershipViewModel.validateAndSubmitOrContinuePayment(fillRequiredMsg)
                            },
                            isCreationLimitReached = isPartnershipLimitReached,
                            onViewMyPartnershipsClick = {
                                if (!navController.popBackStack(ROUTE_PARTNERSHIP_WELCOME, inclusive = false)) {
                                    navController.navigate(ROUTE_PARTNERSHIP_WELCOME) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    }

                    composable(ROUTE_PARTNERS_DIRECTORY) {
                        PartnersDirectoryScreen(
                            partnersState = publicPartnersState,
                            onBack = safeNavigateBack,
                            onSelectPartner = { partner ->
                                partnershipViewModel.selectPublicPartner(partner.partnerId)
                                navController.navigate(partnerDetailRoute(partner.partnerId)) {
                                    launchSingleTop = true
                                }
                            },
                            onBecomePartnerClick = {
                                partnershipViewModel.prefillDefaultsIfBlank(uiState.whatsapp, uiState.ville)
                                navController.navigate(ROUTE_PARTNERSHIP_WELCOME) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(
                        route = ROUTE_PARTNER_DETAIL,
                        arguments = listOf(navArgument("partnerId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val partnerId = backStackEntry.arguments?.getString("partnerId").orEmpty()
                        val partner = (publicPartnersState as? StreamUiState.Success)
                            ?.data
                            ?.firstOrNull { it.partnerId == partnerId }
                        PartnerDetailScreen(
                            partner = partner,
                            publicationsState = selectedPartnerPubsState,
                            onSelectPartnerForStream = {
                                partnershipViewModel.selectPublicPartner(partnerId)
                            },
                            onBack = safeNavigateBack,
                            onCallPhone = { phone ->
                                openDialerForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noDialerMsg = boutiqueNoDialerMsg,
                                    onError = partnershipViewModel::emitToast
                                )
                            },
                            onWhatsappPhone = { phone ->
                                openWhatsappForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = partnershipViewModel::emitToast
                                )
                            },
                            onOpenGmailEmail = { gmail, companyName ->
                                openEmailForPartner(
                                    context = context,
                                    gmailAddress = gmail,
                                    companyName = companyName,
                                    onError = partnershipViewModel::emitToast
                                )
                            },
                            onOpenWebsiteUrl = { url ->
                                openWebsiteUrl(
                                    context = context,
                                    rawUrl = url,
                                    onError = partnershipViewModel::emitToast
                                )
                            },
                            publicPartners = publicPartnersList,
                            onOpenPartner = onOpenAssociatedPartner,
                            currentUserId = currentUserId,
                            conversations = conversationsList,
                            isSendingMessage = uiState.isSendingMessage,
                            onOpenInbox = {
                                navController.navigate(ROUTE_CONVERSATIONS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenConversation = { convId ->
                                navController.navigate(chatRoute(convId)) {
                                    launchSingleTop = true
                                }
                            },
                            onSendPublicationMessage = { pub, text, onDone ->
                                viewModel.sendPartnerPublicationMessage(pub, text, onSuccess = { onDone() })
                            },
                            onWhatsappPublication = { phone, publicationTitle ->
                                openWhatsappForPhone(
                                    context = context,
                                    rawPhone = phone,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = partnershipViewModel::emitToast,
                                    prefilledMessage = formatPublicationWhatsappPrefillMessage(
                                        context = context,
                                        publicationTitle = publicationTitle
                                    )
                                )
                            },
                            onWhatsappPublicationShare = { payload ->
                                openWhatsappForPublication(
                                    context = context,
                                    payload = payload,
                                    noPhoneMsg = boutiqueNoPhoneMsg,
                                    noWhatsappMsg = boutiqueNoWhatsappMsg,
                                    onError = partnershipViewModel::emitToast
                                )
                            },
                            isAdmin = partnershipState.isAdmin,
                            onDeletePublication = partnershipViewModel::deletePublication,
                            onUpdatePublicationDescription = { publicationId, description, onResult ->
                                partnershipViewModel.updatePartnerPublicationDescription(
                                    publicationId = publicationId,
                                    description = description,
                                    successMsg = editDescSavedMsg,
                                    errorFormat = editDescErrorFormat,
                                    onResult = onResult
                                )
                            },
                            onUpdatePartnerDescriptions = { partnerIdValue, publicDescription, offeredServices, offeredProducts, onResult ->
                                partnershipViewModel.updatePartnerPublicDescriptions(
                                    partnerId = partnerIdValue,
                                    publicDescription = publicDescription,
                                    offeredServices = offeredServices,
                                    offeredProducts = offeredProducts,
                                    successMsg = editDescSavedMsg,
                                    errorFormat = editDescErrorFormat,
                                    onResult = onResult
                                )
                            },
                            onBoostFeedback = partnershipViewModel::emitToast,
                            onOpenBoostForm = viewModel::openBoostRequestForm
                        )
                    }

                    composable(ROUTE_PARTNER_SPACE) {
                        PartnerSpaceScreen(
                            partner = selectedPartnerSpaceEntry?.publicProfile,
                            partnerSpace = selectedPartnerSpaceEntry?.partnerSpace,
                            uiState = partnershipState,
                            myPublications = myPartnerPublications,
                            myPayments = myPartnerPayments,
                            onBack = safeNavigateBack,
                            onCategoryChange = partnershipViewModel::onPubCategoryChange,
                            onTitleChange = partnershipViewModel::onPubTitleChange,
                            onDescriptionChange = partnershipViewModel::onPubDescriptionChange,
                            onHasPriceChange = partnershipViewModel::onPubHasPriceChange,
                            onPriceChange = partnershipViewModel::onPubPriceChange,
                            onCityChange = partnershipViewModel::onPubCityChange,
                            onPhoneChange = partnershipViewModel::onPubPhoneChange,
                            onLocationLinkChange = partnershipViewModel::onPubLocationLinkChange,
                            onSocialLinkChange = partnershipViewModel::onPubSocialLinkChange,
                            onExtraDetailChange = partnershipViewModel::onPubExtraDetailChange,
                            onPickPhotosClick = {
                                val totalSelected = partnershipState.pubPhotos.size +
                                    partnershipState.pubExistingPhotoBase64List.size
                                if (totalSelected >= 3) {
                                    partnershipViewModel.emitToast(maxPhotosMsg)
                                } else {
                                    partnerPubPhotosPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            onRemoveNewPhoto = partnershipViewModel::removePubPhoto,
                            onRemoveExistingPhoto = partnershipViewModel::removePubExistingPhoto,
                            onSubmitOrEditClick = { partnerProfile, onSaved ->
                                partnershipViewModel.submitOrEditPartnerPublication(
                                    context = context,
                                    partner = partnerProfile,
                                    onEditSaved = onSaved
                                )
                            },
                            onCancelEditClick = partnershipViewModel::startNewPublicationDraft,
                            onEditPublication = partnershipViewModel::loadPublicationForEditing,
                            onDeletePublication = partnershipViewModel::deletePublication,
                            onResumePendingPayment = partnershipViewModel::resumePendingPublicationPayment,
                            onResubmitRejectedPublication = partnershipViewModel::loadRejectedPartnerPublicationForResubmit,
                            onIncludeWhatsappChange = partnershipViewModel::onPubIncludeWhatsappChange,
                            formConfigs = partnershipConfigs,
                            accountPhoneNumber = uiState.whatsapp,
                            activatedSpaces = activatedPartnerSpaces,
                            onSelectSpace = partnershipViewModel::selectPartnerSpaceForPublication,
                            onChangeSelectedSpace = partnershipViewModel::clearSelectedPartnerSpace,
                            onDeletePayment = partnershipViewModel::deleteMyPayment,
                            onDeletePartnerSpace = partnershipViewModel::deleteMyPartnershipDossier,
                            openPublishTabNonce = partnerSpacePublishTabNonce
                        )
                    }

                    composable(ROUTE_PARTNER_WALLET) {
                        PartnerWalletScreen(
                            wallets = myPartnerWallets,
                            transactions = myPartnerWalletTransactions,
                            myRequests = myPartnerRequests,
                            myPublicProfiles = myPartnerPublicProfiles,
                            onBack = safeNavigateBack,
                            onBecomePartnerClick = {
                                partnershipViewModel.startNewPartnershipRequest()
                                partnershipViewModel.prefillDefaultsIfBlank(uiState.whatsapp, uiState.ville)
                                navController.navigate(ROUTE_PARTNERSHIP_WELCOME) {
                                    launchSingleTop = true
                                }
                            },
                            onDeleteWalletTransaction = partnershipViewModel::deleteWalletTransaction
                        )
                    }

                    composable(ROUTE_ADMIN_PARTNERSHIPS) {
                        val menuImgInvalidMsg = stringResource(R.string.admin_menu_img_invalid_msg)
                        val menuImgPrepareErrorMsg = stringResource(R.string.admin_menu_img_prepare_error)
                        val menuImgSavedToast = stringResource(R.string.admin_menu_img_saved_toast)
                        val menuImgResetToast = stringResource(R.string.admin_menu_img_reset_toast)
                        val menuImgSaveErrorMsg = stringResource(R.string.admin_menu_img_save_error)

                        AdminPartnershipsScreen(
                            isAdmin = partnershipState.isAdmin,
                            requests = adminPartnerRequests,
                            privateProfiles = adminPartnerPrivateProfiles,
                            publicProfiles = adminPartnerPublicProfiles,
                            spaces = adminPartnerSpaces,
                            publications = adminPartnerPublications,
                            payments = adminPartnerPayments,
                            formConfigs = partnershipConfigs,
                            onBack = safeNavigateBack,
                            onDecideRequest = partnershipViewModel::adminDecideRequest,
                            onSetPartnerStatus = partnershipViewModel::adminSetPartnerStatus,
                            onUpdatePartnerPublicInfo = partnershipViewModel::adminUpdatePartnerPublicInfo,
                            onTogglePublicationHidden = partnershipViewModel::adminTogglePublicationHidden,
                            onDeletePublication = partnershipViewModel::deletePublication,
                            onConfirmOrRejectPayment = partnershipViewModel::adminConfirmOrRejectPayment,
                            onSaveFormConfig = partnershipViewModel::adminSaveFormConfig,
                            providers = adminAllProviders,
                            boutiqueListings = adminAllBoutiqueListings,
                            onDecideRequestWithReason = partnershipViewModel::adminDecideRequest,
                            onDecidePartnerPublication = partnershipViewModel::adminDecidePartnerPublication,
                            onDecideProvider = partnershipViewModel::adminDecideProvider,
                            onDeleteProvider = partnershipViewModel::adminDeleteProvider,
                            onDecideBoutiqueListing = partnershipViewModel::adminDecideBoutiqueListing,
                            onDeleteBoutiqueListing = partnershipViewModel::adminDeleteBoutiqueListing,
                            professionalStudies = adminAllProfessionalStudies,
                            onDecideProfessionalStudy = partnershipViewModel::adminDecideProfessionalStudy,
                            onDeleteProfessionalStudy = partnershipViewModel::adminDeleteProfessionalStudy,
                            onOpenStudyCv = openOrDownloadStudyCv,
                            appUpdateState = appUpdateState,
                            onPublishAppUpdate = { versionCodeText, versionName, apkUrl, notes ->
                                viewModel.adminPublishAppUpdate(
                                    versionCodeText = versionCodeText,
                                    versionName = versionName,
                                    apkDownloadUrl = apkUrl,
                                    releaseNotes = notes
                                )
                            },
                            onPublishApkFileUpdate = { stagedApk, versionCodeText, versionName, notes, onDone ->
                                viewModel.adminPublishApkFileUpdate(
                                    context = context,
                                    stagedApk = stagedApk,
                                    versionCodeText = versionCodeText,
                                    versionName = versionName,
                                    releaseNotes = notes,
                                    onDone = onDone
                                )
                            },
                            onDeleteRequest = partnershipViewModel::adminDeleteRefusedPartnershipRequest,
                            menuImagesState = menuImagesState,
                            onPickMenuImageUri = { slot, uri ->
                                viewModel.stageMenuImageDraft(
                                    context = context,
                                    slot = slot,
                                    uri = uri,
                                    invalidImageMsg = menuImgInvalidMsg,
                                    prepareErrorMsg = menuImgPrepareErrorMsg
                                )
                            },
                            onDiscardMenuImageDraft = viewModel::discardMenuImageDraft,
                            onSaveMenuImageSlot = { slot ->
                                viewModel.saveMenuImageSlot(
                                    slot = slot,
                                    savedSuccessMsg = menuImgSavedToast,
                                    errorFallbackMsg = menuImgSaveErrorMsg
                                )
                            },
                            onResetMenuImageSlot = { slot ->
                                viewModel.resetMenuImageSlot(
                                    slot = slot,
                                    resetSuccessMsg = menuImgResetToast,
                                    errorFallbackMsg = menuImgSaveErrorMsg
                                )
                            },
                            userDirectory = adminUserDirectory,
                            assistantAdminMessages = adminAssistantMessages,
                            onSendAssistantAdminMessage = partnershipViewModel::adminSendAssistantMessage,
                            assistantThreads = adminAssistantThreads,
                            unreadAssistantThreadsCount = adminUnreadAssistantThreadsCount,
                            activeAssistantThreadUserId = selectedAdminAssistantThreadUserId,
                            activeAssistantThreadMessages = adminActiveThreadMessages,
                            onOpenAssistantThread = partnershipViewModel::openAdminAssistantThread,
                            onCloseAssistantThread = partnershipViewModel::closeAdminAssistantThread,
                            onSendAssistantReply = partnershipViewModel::adminReplyInAssistantThread,
                            initialSelectedTab = pendingAdminInitialTab,
                            initialAssistantThreadUserId = pendingAdminAssistantTargetUserId,
                            openAssistantThreadNonce = openAdminAssistantThreadNonce,
                            onDeletePartner = partnershipViewModel::adminDeletePartnershipDossier,
                            onDeletePayment = partnershipViewModel::adminDeletePayment,
                            onDeleteAppUpdate = { viewModel.adminDeleteAppUpdateConfig() },
                            onDeleteAssistantThread = partnershipViewModel::adminDeleteAssistantThread,
                            onDeleteAssistantMessage = partnershipViewModel::adminDeleteAssistantMessage,
                            onDeleteAssistantBroadcast = partnershipViewModel::adminDeleteAssistantBroadcast,
                            identitySubmissions = adminIdentitySubmissions,
                            onDecideIdentitySubmission = partnershipViewModel::adminDecideIdentitySubmission,
                            boostRequests = adminAllBoostRequests,
                            onMarkBoostInProgress = partnershipViewModel::adminMarkBoostInProgress,
                            onCompleteBoostWithUrl = partnershipViewModel::adminCompleteBoostWithUrl,
                            onRejectBoostPayment = partnershipViewModel::adminRejectBoostPayment,
                            onDeleteBoostRequest = partnershipViewModel::adminDeleteBoostRequest,
                            onPlayBoostVideo = { boostId, onFinished ->
                                partnershipViewModel.adminPlayBoostVideo(context, boostId, onFinished)
                            },
                            onLaunchBoostPlatform = { payload, platform ->
                                launchBoostPlatform(context, payload, platform, partnershipViewModel::emitToast)
                            }
                        )
                    }

                    composable(ROUTE_APP_UPDATE) {
                        LaunchedEffect(appUpdateState.status, pendingAutoInstall) {
                            if (pendingAutoInstall) {
                                when (appUpdateState.status) {
                                    com.example.data.AppUpdateStatus.READY_TO_INSTALL -> {
                                        viewModel.consumePendingAutoInstall()
                                        val apkFile = viewModel.requestInstallOrPermission(context)
                                        if (apkFile != null) {
                                            launchAndroidApkInstaller(
                                                context = context,
                                                apkFile = apkFile,
                                                onError = viewModel::emitToast
                                            )
                                        }
                                    }
                                    com.example.data.AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION,
                                    com.example.data.AppUpdateStatus.ERROR,
                                    com.example.data.AppUpdateStatus.UP_TO_DATE -> {
                                        viewModel.consumePendingAutoInstall()
                                    }
                                    else -> Unit
                                }
                            }
                        }
                        AppUpdateScreen(
                            appUpdateState = appUpdateState,
                            onBack = safeNavigateBack,
                            onRetryDownload = {
                                viewModel.startAppUpdateDownload(
                                    context = context,
                                    forceRestart = true,
                                    allowSameVersion = appUpdateState.hasDownloadableApk,
                                    autoLaunchInstaller = true
                                )
                            },
                            onInstallClick = {
                                val apkFile = viewModel.requestInstallOrPermission(context)
                                if (apkFile != null) {
                                    launchAndroidApkInstaller(
                                        context = context,
                                        apkFile = apkFile,
                                        onError = viewModel::emitToast
                                    )
                                }
                            },
                            onOpenUnknownSourcesSettings = {
                                launchInstallerAfterSettingsReturn = true
                                try {
                                    unknownSourcesSettingsLauncher.launch(
                                        AppUpdateManager.createUnknownSourcesSettingsIntent(context)
                                    )
                                } catch (_: Exception) {
                                    launchInstallerAfterSettingsReturn = false
                                    viewModel.emitToast("Ouvrez les paramètres Android pour autoriser l'installation depuis cette source.")
                                }
                            }
                        )
                    }
                }
            }
        }

        if (showSecuritySetupDialog) {
            SecurityCodeSetupDialog(
                isChangingExisting = securityDialogIsChangeMode,
                onVerifyOldPin = { oldPin, onResult ->
                    viewModel.verifyCurrentSecurityCode(pin = oldPin, onResult = onResult)
                },
                onConfirmChangePinWithResult = { oldPin, newPin, onResult ->
                    viewModel.changeSecurityCodeWithVerification(
                        oldPin = oldPin,
                        newPin = newPin,
                        changedMsg = pinChangedMsg,
                        wrongMsg = pinWrongOldMsg,
                        onResult = { ok ->
                            onResult(ok)
                            if (ok) showSecuritySetupDialog = false
                        }
                    )
                },
                onDismiss = { showSecuritySetupDialog = false },
                onConfirmPinWithResult = { pin, onResult ->
                    if (!securityDialogIsChangeMode) {
                        viewModel.activateSecurityCode(
                            pin = pin,
                            savedMsg = pinSavedMsg,
                            onResult = { ok ->
                                onResult(ok)
                                if (ok) showSecuritySetupDialog = false
                            }
                        )
                    } else {
                        onResult(false)
                    }
                }
            )
        }

        if (showDisableSecurityDialog) {
            DisableSecurityCodeDialog(
                onDismiss = { showDisableSecurityDialog = false },
                onVerifyAndDisableWithResult = { pin, onResult ->
                    viewModel.disableSecurityCodeWithVerification(
                        pin = pin,
                        disabledMsg = pinDisabledMsg,
                        wrongMsg = pinWrongMsg,
                        onResult = { ok ->
                            onResult(ok)
                            if (ok) showDisableSecurityDialog = false
                        }
                    )
                }
            )
        }

        if (uiState.pendingPrePaymentConfirmationFlow != null) {
            PrePublicationConfirmationDialog(
                onDismiss = viewModel::dismissPrePaymentConfirmation,
                onConfirm = viewModel::confirmPrePaymentAndProceed
            )
        } else if (partnershipState.pendingPrePaymentConfirmationFlow != null) {
            PrePublicationConfirmationDialog(
                onDismiss = partnershipViewModel::dismissPrePaymentConfirmation,
                onConfirm = partnershipViewModel::confirmPrePaymentAndProceed
            )
        }

        if (showNotificationRationaleDialog) {
            AlertDialog(
                onDismissRequest = { showNotificationRationaleDialog = false },
                containerColor = colors.pureWhite,
                titleContentColor = colors.inkBlack,
                textContentColor = colors.cardSubtitle,
                title = { Text(text = stringResource(R.string.notif_perm_title)) },
                text = { Text(text = stringResource(R.string.notif_perm_message)) },
                confirmButton = {
                    Button(
                        onClick = {
                            showNotificationRationaleDialog = false
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.greenPrimary,
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier.testTag("notification_permission_allow_button")
                    ) {
                        Text(text = stringResource(R.string.notif_perm_allow))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showNotificationRationaleDialog = false },
                        modifier = Modifier.testTag("notification_permission_later_button")
                    ) {
                        Text(text = stringResource(R.string.notif_perm_later), color = colors.cardSubtitle)
                    }
                },
                modifier = Modifier.testTag("notification_permission_dialog")
            )
        }

        if (showNotificationSettingsDialog) {
            AlertDialog(
                onDismissRequest = { showNotificationSettingsDialog = false },
                containerColor = colors.pureWhite,
                titleContentColor = colors.inkBlack,
                textContentColor = colors.cardSubtitle,
                title = { Text(text = stringResource(R.string.notif_settings_title)) },
                text = { Text(text = stringResource(R.string.notif_settings_message)) },
                confirmButton = {
                    Button(
                        onClick = {
                            showNotificationSettingsDialog = false
                            val settingsIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                            } else {
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                            }
                            runCatching { context.startActivity(settingsIntent) }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.greenPrimary,
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier.testTag("notification_settings_open_button")
                    ) {
                        Text(text = stringResource(R.string.notif_settings_open))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showNotificationSettingsDialog = false },
                        modifier = Modifier.testTag("notification_settings_later_button")
                    ) {
                        Text(text = stringResource(R.string.notif_perm_later), color = colors.cardSubtitle)
                    }
                },
                modifier = Modifier.testTag("notification_settings_dialog")
            )
        }

        val menuAudioController = LocalMenuAudioController.current
        val showFloatingMenuAudio = menuAudioController?.hasActiveSession == true &&
            !isStartupSplashActive &&
            uiState.isProfileLoaded &&
            (!uiState.isSecurityCodeEnabled || uiState.isAppUnlocked) &&
            currentRoute != null &&
            currentRoute != ROUTE_HOME &&
            currentRoute != ROUTE_LOGIN

        FloatingMenuAudioOverlay(
            visible = showFloatingMenuAudio
        )

        BottomToast(
            message = toastMessage,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

private fun buildWaveUrlWithAmount(baseWaveUrl: String, amountCfa: Int): String {
    return if (baseWaveUrl.contains("amount=")) {
        baseWaveUrl.replace(Regex("amount=\\d+"), "amount=$amountCfa")
    } else {
        val separator = if (baseWaveUrl.contains("?")) "&" else "?"
        "$baseWaveUrl${separator}amount=$amountCfa"
    }
}

private fun openDialerForPhone(
    context: android.content.Context,
    rawPhone: String,
    noPhoneMsg: String,
    noDialerMsg: String,
    onError: (String) -> Unit
) {
    val cleanPhone = rawPhone.trim().filter { it.isDigit() || it == '+' }
    if (cleanPhone.count { it.isDigit() } < 8) {
        onError(noPhoneMsg)
        return
    }
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onError(noDialerMsg)
    }
}

private fun openWhatsappForPhone(
    context: android.content.Context,
    rawPhone: String,
    noPhoneMsg: String,
    noWhatsappMsg: String,
    onError: (String) -> Unit,
    prefilledMessage: String = ""
) {
    val directIntents = com.example.data.buildWhatsappDirectViewIntents(
        rawPhone = rawPhone,
        prefilledMessage = prefilledMessage,
        addNewTaskFlag = context !is android.app.Activity
    )
    if (directIntents.isEmpty()) {
        onError(noPhoneMsg)
        return
    }
    for (intent in directIntents) {
        try {
            context.startActivity(intent)
            return
        } catch (_: ActivityNotFoundException) {
            // Try next WhatsApp target
        }
    }
    onError(noWhatsappMsg)
}

private fun openEmailForPartner(
    context: android.content.Context,
    gmailAddress: String,
    companyName: String,
    onError: (String) -> Unit
) {
    val cleanEmail = gmailAddress.trim()
    if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
        onError("Adresse Gmail invalide.")
        return
    }
    try {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$cleanEmail")
            putExtra(Intent.EXTRA_SUBJECT, "Contact partenariat RELATION MG - $companyName")
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onError("Aucune application de messagerie Gmail trouvée sur cet appareil.")
    }
}

private fun openWebsiteUrl(
    context: android.content.Context,
    rawUrl: String,
    onError: (String) -> Unit
) {
    openExternalLinkSafely(context, rawUrl, onError)
}

private fun launchAndroidApkInstaller(
    context: Context,
    apkFile: File,
    onError: (String) -> Unit
) {
    try {
        val installIntent = AppUpdateManager.createInstallApkIntent(context, apkFile)
        context.startActivity(installIntent)
    } catch (_: Exception) {
        onError("Impossible d'ouvrir l'installateur Android pour cette mise à jour.")
    }
}
