package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ActiveChatTracker
import com.example.data.AppMenuImagesUiState
import com.example.data.AppUpdateManager
import com.example.data.AppUpdateUiState
import com.example.data.StagedAdminApk
import com.example.data.AssistantAdminMessage
import com.example.data.AssistantAdminMessageKind
import com.example.data.AssistantAdminTargetType
import com.example.data.AssistantMessage
import com.example.data.AssistantSenderRole
import com.example.data.AssistantThread
import com.example.data.BoostAdPlatform
import com.example.data.BoostRequestDoc
import com.example.data.BoostRequestStatus
import com.example.data.BoutiqueCategory
import com.example.data.BoutiqueListing
import com.example.data.DefaultPartnershipFormSchemas
import com.example.data.ImageCompressionHelper
import com.example.data.MenuImageSlot
import com.example.data.ModerationStatus
import com.example.data.PartnerActivityType
import com.example.data.PartnerPrivateProfile
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerPublication
import com.example.data.PartnerSpace
import com.example.data.PartnershipFormConfig
import com.example.data.PartnershipFormFieldSpec
import com.example.data.PartnershipPayment
import com.example.data.PartnershipPaymentStatus
import com.example.data.PartnershipPaymentType
import com.example.data.PartnershipRequest
import com.example.data.PartnershipRequestStatus
import com.example.data.ProfessionalStudyProfile
import com.example.data.PublicationBoostPayload
import com.example.data.RelationRepository
import com.example.data.ServiceProvider
import com.example.data.UserDirectoryEntry
import com.example.data.UserProfileDoc
import com.example.data.formatAmountWithCfa
import com.example.data.isValidMandatoryBoostFinalUrl
import com.example.data.openExternalLinkSafely
import com.example.ui.components.AdminPaymentRefusalDialog
import com.example.ui.components.AdminRefusalDialog
import com.example.ui.components.BackPillButton
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ModerationStatusBadge
import com.example.ui.components.PageContainer
import com.example.ui.components.SmallWhiteAudioIcon
import com.example.ui.components.appWhiteOutlinedTextFieldColors
import com.example.ui.theme.LocalRelationColors
import kotlinx.coroutines.launch
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private fun Timestamp?.toEpochNanos(): Long {
    if (this == null) return 0L
    return seconds * 1_000_000_000L + nanoseconds.toLong()
}

private fun ModerationStatus.adminSortPriority(): Int = when (this) {
    ModerationStatus.EN_ATTENTE_VALIDATION -> 0
    ModerationStatus.EN_ATTENTE_PAIEMENT -> 1
    ModerationStatus.REFUSEE -> 2
    ModerationStatus.ACCEPTEE -> 3
}

@Composable
private fun PendingGreenDot(
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(colors.greenPrimary)
            .border(1.5.dp, colors.pureWhite, CircleShape)
            .testTag(testTag)
    )
}

@Composable
fun AdminPartnershipsScreen(
    isAdmin: Boolean,
    requests: List<PartnershipRequest>,
    privateProfiles: List<PartnerPrivateProfile>,
    publicProfiles: List<PartnerPublicProfile>,
    spaces: List<PartnerSpace>,
    publications: List<PartnerPublication>,
    payments: List<PartnershipPayment>,
    formConfigs: Map<PartnerActivityType, PartnershipFormConfig>,
    onBack: () -> Unit,
    onDecideRequest: (partnerId: String, accept: Boolean, adminNote: String, enableSpaceAlso: Boolean) -> Unit,
    onSetPartnerStatus: (partnerId: String, publicActive: Boolean, spaceEnabled: Boolean) -> Unit,
    onUpdatePartnerPublicInfo: (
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
    ) -> Unit,
    onTogglePublicationHidden: (PartnerPublication) -> Unit,
    onDeletePublication: (String) -> Unit,
    onConfirmOrRejectPayment: (PartnershipPayment, confirm: Boolean, rejectionReason: String) -> Unit,
    onSaveFormConfig: (
        activityType: PartnerActivityType,
        fields: List<PartnershipFormFieldSpec>,
        spaceActivationFeeCfa: Long,
        publicationFeeCfa: Long,
        onDone: () -> Unit
    ) -> Unit,
    providers: List<ServiceProvider> = emptyList(),
    boutiqueListings: List<BoutiqueListing> = emptyList(),
    onDecideRequestWithReason: ((partnerId: String, accept: Boolean, adminNote: String, enableSpaceAlso: Boolean, rejectionReason: String, rejectionMessage: String) -> Unit)? = null,
    onDecidePartnerPublication: (publicationId: String, accept: Boolean, rejectionReason: String, rejectionMessage: String) -> Unit = { _, _, _, _ -> },
    onDecideProvider: (providerId: String, accept: Boolean, rejectionReason: String, rejectionMessage: String) -> Unit = { _, _, _, _ -> },
    onDeleteProvider: (String) -> Unit = {},
    onDecideBoutiqueListing: (listingId: String, accept: Boolean, rejectionReason: String, rejectionMessage: String) -> Unit = { _, _, _, _ -> },
    onDeleteBoutiqueListing: (String) -> Unit = {},
    professionalStudies: List<ProfessionalStudyProfile> = emptyList(),
    onDecideProfessionalStudy: (studyId: String, accept: Boolean, rejectionReason: String, rejectionMessage: String) -> Unit = { _, _, _, _ -> },
    onDeleteProfessionalStudy: (String) -> Unit = {},
    onOpenStudyCv: (ProfessionalStudyProfile) -> Unit = {},
    appUpdateState: AppUpdateUiState = AppUpdateUiState(),
    onPublishAppUpdate: (versionCodeText: String, versionName: String, apkDownloadUrl: String, releaseNotes: String) -> Unit = { _, _, _, _ -> },
    onPublishApkFileUpdate: (
        stagedApk: StagedAdminApk,
        versionCodeText: String,
        versionName: String,
        releaseNotes: String,
        onDone: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, onDone -> onDone(false) },
    onDeleteRequest: (partnerId: String) -> Unit = {},
    menuImagesState: AppMenuImagesUiState = AppMenuImagesUiState(),
    onPickMenuImageUri: (MenuImageSlot, Uri) -> Unit = { _, _ -> },
    onDiscardMenuImageDraft: (MenuImageSlot) -> Unit = {},
    onSaveMenuImageSlot: (MenuImageSlot) -> Unit = {},
    onResetMenuImageSlot: (MenuImageSlot) -> Unit = {},
    userDirectory: List<UserDirectoryEntry> = emptyList(),
    assistantAdminMessages: List<AssistantAdminMessage> = emptyList(),
    onSendAssistantAdminMessage: (
        targetType: String,
        recipientUids: List<String>,
        recipientLabels: List<String>,
        messageKind: String,
        title: String,
        body: String,
        onDone: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    assistantThreads: List<AssistantThread> = emptyList(),
    unreadAssistantThreadsCount: Int = 0,
    activeAssistantThreadUserId: String? = null,
    activeAssistantThreadMessages: List<AssistantMessage> = emptyList(),
    onOpenAssistantThread: (String) -> Unit = {},
    onCloseAssistantThread: () -> Unit = {},
    onSendAssistantReply: (
        targetUserId: String,
        messageKind: String,
        title: String,
        body: String,
        onDone: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    initialSelectedTab: Int = 0,
    initialAssistantThreadUserId: String? = null,
    openAssistantThreadNonce: Int = 0,
    onDeletePartner: (partnerId: String) -> Unit = onDeleteRequest,
    onDeletePayment: (paymentId: String) -> Unit = {},
    onDeleteAppUpdate: () -> Unit = {},
    onDeleteAssistantThread: (userId: String) -> Unit = {},
    onDeleteAssistantMessage: (userId: String, messageId: String) -> Unit = { _, _ -> },
    onDeleteAssistantBroadcast: (messageId: String) -> Unit = {},
    identitySubmissions: List<UserProfileDoc> = emptyList(),
    onDecideIdentitySubmission: (userId: String, accept: Boolean, rejectionReason: String) -> Unit = { _, _, _ -> },
    boostRequests: List<BoostRequestDoc> = emptyList(),
    onMarkBoostInProgress: (boostId: String) -> Unit = {},
    onCompleteBoostWithUrl: (boostId: String, finalUrl: String, onDone: (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onRejectBoostPayment: (boostId: String, rejectionReason: String) -> Unit = { _, _ -> },
    onDeleteBoostRequest: (boostId: String) -> Unit = {},
    onPlayBoostVideo: (boostId: String, onFinished: () -> Unit) -> Unit = { _, onDone -> onDone() },
    onLaunchBoostPlatform: (PublicationBoostPayload, BoostAdPlatform) -> Unit = { _, _ -> }
) {
    val colors = LocalRelationColors.current
    var selectedTab by remember { mutableIntStateOf(initialSelectedTab.coerceIn(0, 9)) }

    LaunchedEffect(openAssistantThreadNonce, initialSelectedTab, initialAssistantThreadUserId) {
        if (openAssistantThreadNonce > 0) {
            selectedTab = initialSelectedTab.coerceIn(0, 9)
            val targetUid = initialAssistantThreadUserId?.trim().orEmpty()
            if (selectedTab == 7 && targetUid.isNotEmpty()) {
                onOpenAssistantThread(targetUid)
            }
        }
    }

    LaunchedEffect(Unit) {
        val initialUid = initialAssistantThreadUserId?.trim().orEmpty()
        if (initialSelectedTab == 7 && initialUid.isNotEmpty() && openAssistantThreadNonce == 0) {
            onOpenAssistantThread(initialUid)
        }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab != 7 && activeAssistantThreadUserId != null) {
            onCloseAssistantThread()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onCloseAssistantThread()
        }
    }

    val pendingRequestsCount = remember(requests) {
        requests.count {
            PartnershipRequestStatus.fromFirestore(it.status) == PartnershipRequestStatus.EN_ATTENTE
        }
    }
    val pendingPublicationsCount = remember(publications, providers, boutiqueListings, professionalStudies) {
        publications.count {
            ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) == ModerationStatus.EN_ATTENTE_VALIDATION
        } + providers.count {
            ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) == ModerationStatus.EN_ATTENTE_VALIDATION
        } + boutiqueListings.count {
            ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) == ModerationStatus.EN_ATTENTE_VALIDATION
        } + professionalStudies.count {
            ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) == ModerationStatus.EN_ATTENTE_VALIDATION
        }
    }
    val pendingPaymentsCount = remember(payments) {
        payments.count {
            PartnershipPaymentStatus.fromFirestore(it.status) == PartnershipPaymentStatus.EN_ATTENTE_WAVE
        }
    }
    val pendingIdentityCount = remember(identitySubmissions) {
        identitySubmissions.count {
            it.idStatus == RelationRepository.ID_STATUS_PENDING_VALIDATION ||
                (!it.idVerified && it.idStatus.isBlank() && it.idRectoBase64.isNotBlank())
        }
    }
    val pendingBoostsCount = remember(boostRequests) {
        boostRequests.count {
            it.status == BoostRequestStatus.EN_ATTENTE_ADMIN ||
                it.status == BoostRequestStatus.EN_COURS
        }
    }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_menu,
        bottomBackdropAlpha = 0.28f,
        bottomBackdropOverlayBottomAlpha = 0.14f,
        bottomBackdropHeightFraction = 0.45f
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
            ) {
                BackPillButton(onClick = onBack)

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.amountBoxBlack,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = colors.brandOrange,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.admin_partnerships_title),
                            color = colors.pureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            modifier = Modifier.testTag("admin_partnerships_title")
                        )
                        Text(
                            text = "Administration exclusive · Partenariats & Mon Espace",
                            color = colors.pureWhite.copy(alpha = 0.88f),
                            fontSize = 12.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!isAdmin) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.pureWhite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_access_denied_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(
                                text = "Accès réservé à l'administrateur",
                                color = colors.errorBorder,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = "Cette console est exclusivement accessible au compte administrateur autorisé.",
                                color = colors.cardSubtitle,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.pureWhite
                    ) {
                        ScrollableTabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = colors.pureWhite,
                            contentColor = colors.boutiqueBlue,
                            edgePadding = 8.dp
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (pendingRequestsCount > 0) {
                                            PendingGreenDot(testTag = "admin_tab_requests_pending_dot")
                                        }
                                        Text(
                                            text = "Demandes (${requests.size})",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("admin_tab_requests")
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = {
                                    Text(
                                        text = "Partenaires (${publicProfiles.size})",
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                modifier = Modifier.testTag("admin_tab_partners")
                            )
                            Tab(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                text = {
                                    val totalPubs = publications.size + providers.size + boutiqueListings.size + professionalStudies.size
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (pendingPublicationsCount > 0) {
                                            PendingGreenDot(testTag = "admin_tab_publications_pending_dot")
                                        }
                                        Text(
                                            text = "Publications ($totalPubs)",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("admin_tab_publications")
                            )
                            Tab(
                                selected = selectedTab == 3,
                                onClick = { selectedTab = 3 },
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (pendingPaymentsCount > 0) {
                                            PendingGreenDot(testTag = "admin_tab_payments_pending_dot")
                                        }
                                        Text(
                                            text = "Paiements (${payments.size})",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("admin_tab_payments")
                            )
                            Tab(
                                selected = selectedTab == 4,
                                onClick = { selectedTab = 4 },
                                text = {
                                    Text(
                                        text = "Formulaires",
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                modifier = Modifier.testTag("admin_tab_forms")
                            )
                            Tab(
                                selected = selectedTab == 5,
                                onClick = { selectedTab = 5 },
                                text = {
                                    Text(
                                        text = "Mise à jour",
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                modifier = Modifier.testTag("admin_tab_app_update")
                            )
                            Tab(
                                selected = selectedTab == 6,
                                onClick = { selectedTab = 6 },
                                text = {
                                    Text(
                                        text = stringResource(R.string.admin_tab_app_images),
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                modifier = Modifier.testTag("admin_tab_app_images")
                            )
                            Tab(
                                selected = selectedTab == 7,
                                onClick = { selectedTab = 7 },
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SupportAgent,
                                            contentDescription = null,
                                            tint = if (selectedTab == 7) colors.boutiqueBlue else colors.cardSubtitle,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        val tabTitle = stringResource(R.string.admin_tab_assistant_filant225)
                                        Text(
                                            text = if (unreadAssistantThreadsCount > 0) {
                                                "$tabTitle ($unreadAssistantThreadsCount)"
                                            } else {
                                                tabTitle
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (unreadAssistantThreadsCount > 0) {
                                            PendingGreenDot(testTag = "admin_tab_assistant_dot")
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("admin_tab_assistant_filant225")
                            )
                            Tab(
                                selected = selectedTab == 8,
                                onClick = { selectedTab = 8 },
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (pendingIdentityCount > 0) {
                                            PendingGreenDot(testTag = "admin_tab_identity_pending_dot")
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Badge,
                                            contentDescription = null,
                                            tint = if (selectedTab == 8) colors.boutiqueBlue else colors.cardSubtitle,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${stringResource(R.string.admin_tab_identity_submissions)} (${identitySubmissions.size})",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("admin_tab_identity")
                            )
                            Tab(
                                selected = selectedTab == 9,
                                onClick = { selectedTab = 9 },
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (pendingBoostsCount > 0) {
                                            PendingGreenDot(testTag = "admin_tab_boosts_pending_dot")
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Campaign,
                                            contentDescription = null,
                                            tint = if (selectedTab == 9) colors.boutiqueBlue else colors.cardSubtitle,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${stringResource(R.string.admin_tab_boosts)} (${boostRequests.size})",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("admin_tab_boosts")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when (selectedTab) {
                        0 -> AdminRequestsTab(
                            requests = requests,
                            privateProfiles = privateProfiles,
                            publicProfiles = publicProfiles,
                            spaces = spaces,
                            onDecideRequest = { partnerId, accept, note, enableSpace, reason, message ->
                                if (onDecideRequestWithReason != null) {
                                    onDecideRequestWithReason(partnerId, accept, note, enableSpace, reason, message)
                                } else {
                                    onDecideRequest(partnerId, accept, note.ifBlank { message }, enableSpace)
                                }
                            },
                            onDeleteRequest = onDeleteRequest
                        )
                        1 -> AdminPartnersTab(
                            publicProfiles = publicProfiles,
                            privateProfiles = privateProfiles,
                            spaces = spaces,
                            onSetPartnerStatus = onSetPartnerStatus,
                            onUpdatePartnerPublicInfo = onUpdatePartnerPublicInfo,
                            onDeletePartner = onDeletePartner
                        )
                        2 -> AdminPublicationsTab(
                            publications = publications,
                            providers = providers,
                            boutiqueListings = boutiqueListings,
                            professionalStudies = professionalStudies,
                            onToggleHidden = onTogglePublicationHidden,
                            onDeletePublication = onDeletePublication,
                            onDecidePartnerPublication = onDecidePartnerPublication,
                            onDecideProvider = onDecideProvider,
                            onDeleteProvider = onDeleteProvider,
                            onDecideBoutiqueListing = onDecideBoutiqueListing,
                            onDeleteBoutiqueListing = onDeleteBoutiqueListing,
                            onDecideProfessionalStudy = onDecideProfessionalStudy,
                            onDeleteProfessionalStudy = onDeleteProfessionalStudy,
                            onOpenStudyCv = onOpenStudyCv
                        )
                        3 -> AdminPaymentsTab(
                            payments = payments,
                            onConfirmOrReject = onConfirmOrRejectPayment,
                            onDeletePayment = onDeletePayment
                        )
                        4 -> AdminFormsTab(
                            formConfigs = formConfigs,
                            onSaveFormConfig = onSaveFormConfig
                        )
                        5 -> AdminAppUpdateTab(
                            appUpdateState = appUpdateState,
                            onPublishAppUpdate = onPublishAppUpdate,
                            onPublishApkFileUpdate = onPublishApkFileUpdate,
                            onDeleteAppUpdate = onDeleteAppUpdate
                        )
                        6 -> AdminMenuImagesTab(
                            menuImagesState = menuImagesState,
                            onPickSlotImageUri = onPickMenuImageUri,
                            onDiscardSlotDraft = onDiscardMenuImageDraft,
                            onSaveSlotImage = onSaveMenuImageSlot,
                            onResetSlotToDefault = onResetMenuImageSlot
                        )
                        7 -> AdminAssistantFilant225Tab(
                            userDirectory = userDirectory,
                            sentMessages = assistantAdminMessages,
                            threads = assistantThreads,
                            unreadThreadsCount = unreadAssistantThreadsCount,
                            activeThreadUserId = activeAssistantThreadUserId,
                            activeThreadMessages = activeAssistantThreadMessages,
                            onOpenThread = onOpenAssistantThread,
                            onCloseThread = onCloseAssistantThread,
                            onSendReply = onSendAssistantReply,
                            onSendMessage = onSendAssistantAdminMessage,
                            onDeleteThread = onDeleteAssistantThread,
                            onDeleteMessage = onDeleteAssistantMessage,
                            onDeleteSentMessage = onDeleteAssistantBroadcast
                        )
                        8 -> AdminIdentitySubmissionsTab(
                            submissions = identitySubmissions,
                            onValidateSubmission = { userId ->
                                onDecideIdentitySubmission(userId, true, "")
                            },
                            onRefuseSubmission = { userId, reason ->
                                onDecideIdentitySubmission(userId, false, reason)
                            }
                        )
                        else -> AdminBoostRequestsTab(
                            boostRequests = boostRequests,
                            onMarkInProgress = onMarkBoostInProgress,
                            onCompleteWithUrl = onCompleteBoostWithUrl,
                            onRejectPayment = onRejectBoostPayment,
                            onDeleteRequest = onDeleteBoostRequest,
                            onPlayVideo = onPlayBoostVideo,
                            onLaunchPlatform = onLaunchBoostPlatform
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRequestsTab(
    requests: List<PartnershipRequest>,
    privateProfiles: List<PartnerPrivateProfile>,
    publicProfiles: List<PartnerPublicProfile>,
    spaces: List<PartnerSpace>,
    onDecideRequest: (partnerId: String, accept: Boolean, adminNote: String, enableSpaceAlso: Boolean, rejectionReason: String, rejectionMessage: String) -> Unit,
    onDeleteRequest: (partnerId: String) -> Unit = {}
) {
    val colors = LocalRelationColors.current
    var statusFilter by remember { mutableStateOf<PartnershipRequestStatus?>(null) }
    var requestPendingRefusal by remember { mutableStateOf<PartnershipRequest?>(null) }
    var requestPendingDelete by remember { mutableStateOf<PartnershipRequest?>(null) }

    val pendingRequestsCount = remember(requests) {
        requests.count {
            PartnershipRequestStatus.fromFirestore(it.status) == PartnershipRequestStatus.EN_ATTENTE
        }
    }

    val filtered = remember(requests, statusFilter) {
        val base = if (statusFilter == null) requests
        else requests.filter { it.status == statusFilter?.firestoreValue }
        base.sortedWith(
            compareBy<PartnershipRequest>(
                {
                    if (PartnershipRequestStatus.fromFirestore(it.status) == PartnershipRequestStatus.EN_ATTENTE) 0
                    else 1
                },
                { -maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
            )
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = statusFilter == null,
                onClick = { statusFilter = null },
                label = { Text("Toutes") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.boutiqueBlue,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                )
            )
            PartnershipRequestStatus.entries.forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = if (statusFilter == st) null else st },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (st == PartnershipRequestStatus.EN_ATTENTE && pendingRequestsCount > 0) {
                                PendingGreenDot(testTag = "admin_requests_pending_chip_dot")
                            }
                            Text(st.label)
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.boutiqueBlue,
                        selectedLabelColor = colors.pureWhite,
                        containerColor = colors.pureWhite,
                        labelColor = colors.inkBlack
                    )
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyAdminCard("Aucune demande de partenariat correspondante.")
        } else {
            filtered.forEach { req ->
                key(req.partnerId) {
                    val priv = privateProfiles.firstOrNull { it.partnerId == req.partnerId }
                    val pub = publicProfiles.firstOrNull { it.partnerId == req.partnerId }
                    val space = spaces.firstOrNull { it.partnerId == req.partnerId }
                    val reqStatus = PartnershipRequestStatus.fromFirestore(req.status)

                    var noteText by remember(req.partnerId, req.adminNote) { mutableStateOf(req.adminNote) }
                    var enableSpace by remember(req.partnerId, req.spaceRequested, space?.spaceEnabled) {
                        mutableStateOf(space?.spaceEnabled == true || req.spaceRequested)
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.pureWhite,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_request_card_${req.partnerId}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (reqStatus == PartnershipRequestStatus.EN_ATTENTE) {
                                        PendingGreenDot(testTag = "admin_request_pending_dot_${req.partnerId}")
                                    }
                                    Text(
                                        text = req.companyName,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = colors.inkBlack,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                            val badgeColor = when (reqStatus) {
                                PartnershipRequestStatus.ACCEPTEE -> colors.greenPrimary
                                PartnershipRequestStatus.REFUSEE -> colors.errorBorder
                                PartnershipRequestStatus.EN_ATTENTE -> colors.brandOrange
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Surface(shape = CircleShape, color = badgeColor) {
                                    Text(
                                        text = reqStatus.label,
                                        color = colors.pureWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { requestPendingDelete = req },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("admin_delete_request_${req.partnerId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(
                                            if (reqStatus == PartnershipRequestStatus.REFUSEE) {
                                                R.string.cd_delete_refused_item
                                            } else {
                                                R.string.cd_delete_item
                                            }
                                        ),
                                        tint = colors.errorBorder,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${PartnerActivityType.fromFirestore(req.activityType).shortLabel} · ${req.city} · Tél: ${req.phone}",
                            color = colors.boutiqueBlue,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )

                        if (priv != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.searchBarBg.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = colors.brandOrange,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Coordonnées privées (Admin uniquement)",
                                            color = colors.inkBlack,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Text("Responsable : ${priv.managerName}", fontSize = 12.5.sp, color = colors.inkBlack)
                                    if (priv.address.isNotBlank()) {
                                        Text("Adresse : ${priv.address}", fontSize = 12.5.sp, color = colors.inkBlack)
                                    }
                                    if (priv.gmail.isNotBlank()) {
                                        Text(
                                            text = "Gmail : ${priv.gmail} (${if (priv.allowPublicGmail) "Public autorisé" else "Privé"})",
                                            fontSize = 12.5.sp,
                                            color = colors.inkBlack
                                        )
                                    }
                                    priv.privateExtraFields.forEach { (k, v) ->
                                        if (v.isNotBlank()) {
                                            Text("$k : $v", fontSize = 12.sp, color = colors.cardSubtitle)
                                        }
                                    }
                                }
                            }
                        }

                        if (pub != null && pub.publicDescription.isNotBlank()) {
                            Text(
                                text = "Présentation : ${pub.publicDescription}",
                                color = colors.cardSubtitle,
                                fontSize = 12.5.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = if (req.spaceRequested) {
                                "Formule : Mise en ligne + Espace partenaire (${req.activationFeeCfa} F CFA) · Paiement : ${space?.activationPaymentStatus ?: "EN_ATTENTE"}"
                            } else {
                                "Formule : Mise en ligne simple (${req.activationFeeCfa} F CFA) · Paiement : ${space?.activationPaymentStatus ?: "EN_ATTENTE"}"
                            },
                            color = colors.brandOrange,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )

                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = { Text("Note administrateur (optionnel)") },
                            trailingIcon = {
                                SmallWhiteAudioIcon(spokenText = "Note administrateur, optionnel")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = enableSpace,
                                onCheckedChange = { enableSpace = it },
                                colors = CheckboxDefaults.colors(checkedColor = colors.greenPrimary)
                            )
                            Text(
                                text = "Activer aussi « Mon Espace » à l'acceptation",
                                color = colors.inkBlack,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            SmallWhiteAudioIcon(spokenText = "Activer aussi Mon Espace à l'acceptation")
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val isAlreadyAccepted = reqStatus == PartnershipRequestStatus.ACCEPTEE
                            Button(
                                onClick = {
                                    onDecideRequest(req.partnerId, true, noteText, enableSpace, "", "")
                                },
                                enabled = !isAlreadyAccepted,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.greenPrimary,
                                    contentColor = colors.pureWhite,
                                    disabledContainerColor = colors.validatedGray,
                                    disabledContentColor = colors.pureWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("admin_accept_request_${req.partnerId}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(
                                        if (isAlreadyAccepted) R.string.admin_btn_already_accepted
                                        else R.string.admin_btn_accept
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            OutlinedButton(
                                onClick = { requestPendingRefusal = req },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                border = BorderStroke(1.5.dp, colors.errorBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("admin_reject_request_${req.partnerId}")
                            ) {
                                Icon(Icons.Rounded.Close, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.admin_btn_reject), fontWeight = FontWeight.Bold)
                            }
                        }
                        if (reqStatus == PartnershipRequestStatus.REFUSEE &&
                            (req.rejectionReason.isNotBlank() || req.rejectionMessage.isNotBlank())
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.refusalRedBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    if (req.rejectionReason.isNotBlank()) {
                                        Text(
                                            text = "Motif : ${req.rejectionReason}",
                                            color = colors.errorText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (req.rejectionMessage.isNotBlank()) {
                                        Text(
                                            text = req.rejectionMessage,
                                            color = colors.inkBlack,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    requestPendingRefusal?.let { target ->
        AdminRefusalDialog(
            targetTitle = target.companyName,
            ownerName = target.managerName,
            onDismiss = { requestPendingRefusal = null },
            onSubmitRefusal = { reason, message ->
                requestPendingRefusal = null
                onDecideRequest(target.partnerId, false, message, false, reason, message)
            }
        )
    }

    requestPendingDelete?.let { target ->
        val isRefused = PartnershipRequestStatus.fromFirestore(target.status) == PartnershipRequestStatus.REFUSEE
        AlertDialog(
            onDismissRequest = { requestPendingDelete = null },
            containerColor = colors.pureWhite,
            title = {
                Text(
                    text = stringResource(
                        if (isRefused) R.string.refused_delete_dialog_title
                        else R.string.admin_request_delete_dialog_title
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBlack
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.admin_pub_delete_dialog_message, target.companyName),
                    color = colors.cardSubtitle,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        requestPendingDelete = null
                        onDeleteRequest(target.partnerId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.errorBorder,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_delete_request_confirm_button")
                ) {
                    Text(stringResource(R.string.refused_delete_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { requestPendingDelete = null },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_delete_request_cancel_button")
                ) {
                    Text(stringResource(R.string.apercu_delete_cancel), color = colors.inkBlack)
                }
            },
            modifier = Modifier.testTag("admin_delete_request_dialog")
        )
    }
}

@Composable
private fun AdminPartnersTab(
    publicProfiles: List<PartnerPublicProfile>,
    privateProfiles: List<PartnerPrivateProfile>,
    spaces: List<PartnerSpace>,
    onSetPartnerStatus: (partnerId: String, publicActive: Boolean, spaceEnabled: Boolean) -> Unit,
    onUpdatePartnerPublicInfo: (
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
    ) -> Unit,
    onDeletePartner: (partnerId: String) -> Unit = {}
) {
    val colors = LocalRelationColors.current
    var onlyWithSpace by remember { mutableStateOf(false) }
    var editingPartner by remember { mutableStateOf<PartnerPublicProfile?>(null) }
    var partnerPendingDelete by remember { mutableStateOf<PartnerPublicProfile?>(null) }

    val filtered = remember(publicProfiles, spaces, onlyWithSpace) {
        val base = if (!onlyWithSpace) publicProfiles
        else publicProfiles.filter { p ->
            p.spaceEnabled || spaces.any { it.partnerId == p.partnerId && it.spaceEnabled }
        }
        base.sortedByDescending { maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = !onlyWithSpace,
                onClick = { onlyWithSpace = false },
                label = { Text("Tous (${publicProfiles.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.boutiqueBlue,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                )
            )
            FilterChip(
                selected = onlyWithSpace,
                onClick = { onlyWithSpace = true },
                label = { Text("Avec Mon Espace") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.boutiqueBlue,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                ),
                modifier = Modifier.testTag("admin_filter_with_space_chip")
            )
        }

        if (filtered.isEmpty()) {
            EmptyAdminCard("Aucun partenaire dans cette catégorie.")
        } else {
            filtered.forEach { partner ->
                key(partner.partnerId) {
                val priv = privateProfiles.firstOrNull { it.partnerId == partner.partnerId }
                val space = spaces.firstOrNull { it.partnerId == partner.partnerId }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.pureWhite,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_partner_card_${partner.partnerId}")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = partner.companyName,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = colors.inkBlack,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { partnerPendingDelete = partner },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("admin_partner_delete_icon_${partner.partnerId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    tint = colors.errorBorder,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = "${PartnerActivityType.fromFirestore(partner.activityType).shortLabel} · ${partner.city} · ${partner.publicPhone}",
                            color = colors.boutiqueBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (priv != null) {
                            Text(
                                text = "Privé · Resp: ${priv.managerName} · Gmail: ${priv.gmail.ifBlank { "-" }} · Adr: ${priv.address.ifBlank { "-" }}",
                                color = colors.cardSubtitle,
                                fontSize = 12.sp
                            )
                        }
                        if (space != null) {
                            Text(
                                text = "Paiement activation espace : ${space.activationPaymentStatus}",
                                color = colors.brandOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        HorizontalDivider(color = colors.recapDivider)

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Fiche publique visible", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Switch(
                                checked = partner.publicActive,
                                onCheckedChange = { checked ->
                                    onSetPartnerStatus(partner.partnerId, checked, partner.spaceEnabled)
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.pureWhite, checkedTrackColor = colors.greenPrimary),
                                modifier = Modifier.testTag("admin_toggle_public_${partner.partnerId}")
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Accès « Mon Espace » activé", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Switch(
                                checked = partner.spaceEnabled,
                                onCheckedChange = { checked ->
                                    onSetPartnerStatus(partner.partnerId, partner.publicActive, checked)
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.pureWhite, checkedTrackColor = colors.boutiqueBlue),
                                modifier = Modifier.testTag("admin_toggle_space_${partner.partnerId}")
                            )
                        }

                        OutlinedButton(
                            onClick = { editingPartner = partner },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Modifier informations publiques", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { partnerPendingDelete = partner },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                            border = BorderStroke(1.dp, colors.errorBorder.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("admin_partner_delete_${partner.partnerId}")
                        ) {
                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Supprimer ce partenaire", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    editingPartner?.let { target ->
        val privGmail = privateProfiles.firstOrNull { it.partnerId == target.partnerId }?.gmail.orEmpty()
        EditPartnerPublicInfoDialog(
            partner = target,
            privateGmailFallback = privGmail.ifBlank { target.publicGmail },
            onDismiss = { editingPartner = null },
            onSave = { comp, act, city, desc, serv, prod, phone, web, other, allowGmail ->
                onUpdatePartnerPublicInfo(
                    target,
                    comp,
                    act,
                    city,
                    desc,
                    serv,
                    prod,
                    phone,
                    web,
                    other,
                    allowGmail,
                    privGmail.ifBlank { target.publicGmail }
                ) {
                    editingPartner = null
                }
            }
        )
    }

    partnerPendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.admin_partner_delete_dialog_title),
            message = stringResource(R.string.admin_partner_delete_dialog_message, target.companyName),
            onConfirm = {
                partnerPendingDelete = null
                onDeletePartner(target.partnerId)
            },
            onDismiss = { partnerPendingDelete = null },
            dialogTag = "admin_delete_partner_dialog",
            confirmTag = "admin_delete_partner_confirm_button",
            cancelTag = "admin_delete_partner_cancel_button"
        )
    }
}

@Composable
private fun EditPartnerPublicInfoDialog(
    partner: PartnerPublicProfile,
    privateGmailFallback: String,
    onDismiss: () -> Unit,
    onSave: (
        companyName: String,
        activityLabel: String,
        city: String,
        publicDescription: String,
        offeredServices: String,
        offeredProducts: String,
        publicPhone: String,
        website: String,
        otherContacts: String,
        allowPublicGmail: Boolean
    ) -> Unit
) {
    val colors = LocalRelationColors.current
    var companyName by remember { mutableStateOf(partner.companyName) }
    var activityLabel by remember { mutableStateOf(partner.activityLabel) }
    var city by remember { mutableStateOf(partner.city) }
    var publicDescription by remember { mutableStateOf(partner.publicDescription) }
    var offeredServices by remember { mutableStateOf(partner.offeredServices) }
    var offeredProducts by remember { mutableStateOf(partner.offeredProducts) }
    var publicPhone by remember { mutableStateOf(partner.publicPhone) }
    var website by remember { mutableStateOf(partner.website) }
    var otherContacts by remember { mutableStateOf(partner.otherContacts) }
    var allowPublicGmail by remember { mutableStateOf(partner.allowPublicGmail) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.pureWhite,
        title = {
            Text("Modifier la fiche publique", fontWeight = FontWeight.ExtraBold, color = colors.inkBlack)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it },
                    label = { Text("Nom") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Nom") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = activityLabel,
                    onValueChange = { activityLabel = it },
                    label = { Text("Spécialité") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Spécialité") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Ville") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Ville") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = publicDescription,
                    onValueChange = { publicDescription = it },
                    label = { Text("Présentation") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Présentation") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = offeredServices,
                    onValueChange = { offeredServices = it },
                    label = { Text("Services") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Services") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = offeredProducts,
                    onValueChange = { offeredProducts = it },
                    label = { Text("Produits / Biens") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Produits et biens") },
                    minLines = 2
                )
                OutlinedTextField(
                    value = publicPhone,
                    onValueChange = { publicPhone = it },
                    label = { Text("Téléphone public") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Téléphone public") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    label = { Text("Site web") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Site web") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = otherContacts,
                    onValueChange = { otherContacts = it },
                    label = { Text("Autres contacts") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Autres contacts") },
                    singleLine = true
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(checked = allowPublicGmail, onCheckedChange = { allowPublicGmail = it })
                    Text(
                        text = "Autoriser Gmail public ($privateGmailFallback)",
                        fontSize = 12.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    SmallWhiteAudioIcon(spokenText = "Autoriser Gmail public")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        companyName,
                        activityLabel,
                        city,
                        publicDescription,
                        offeredServices,
                        offeredProducts,
                        publicPhone,
                        website,
                        otherContacts,
                        allowPublicGmail
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.greenPrimary, contentColor = colors.pureWhite)
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = colors.cardSubtitle)
            }
        }
    )
}

private enum class AdminPubCategoryFilter(val label: String) {
    ALL("Toutes"),
    PROVIDERS("Prestataires"),
    BOUTIQUE("Boutique"),
    STUDIES("Études / CV"),
    PARTNERS("Partenaires")
}

private sealed interface AdminRefusalTarget {
    val title: String
    val owner: String
    data class PartnerPub(val item: PartnerPublication) : AdminRefusalTarget {
        override val title: String = item.title
        override val owner: String = item.companyName
    }
    data class ProviderItem(val item: ServiceProvider) : AdminRefusalTarget {
        override val title: String = item.metier.ifBlank { item.domaine }
        override val owner: String = item.nom
    }
    data class BoutiqueItem(val item: BoutiqueListing) : AdminRefusalTarget {
        override val title: String = item.title
        override val owner: String = item.ownerName
    }
    data class ProfessionalStudyItem(val item: ProfessionalStudyProfile) : AdminRefusalTarget {
        override val title: String = item.specialty.ifBlank { item.studyField }
        override val owner: String = item.fullName
    }
}

private sealed interface AdminPublicationEntry {
    val sortStatusPriority: Int
    val sortTimestampNanos: Long
    val stableKey: String

    data class PartnerPubEntry(
        val pub: PartnerPublication,
        val modStatus: ModerationStatus,
        override val sortStatusPriority: Int,
        override val sortTimestampNanos: Long
    ) : AdminPublicationEntry {
        override val stableKey: String = "pub_${pub.id}"
    }

    data class ProviderEntry(
        val provider: ServiceProvider,
        val modStatus: ModerationStatus,
        override val sortStatusPriority: Int,
        override val sortTimestampNanos: Long
    ) : AdminPublicationEntry {
        override val stableKey: String = "prov_${provider.id}"
    }

    data class BoutiqueEntry(
        val listing: BoutiqueListing,
        val modStatus: ModerationStatus,
        override val sortStatusPriority: Int,
        override val sortTimestampNanos: Long
    ) : AdminPublicationEntry {
        override val stableKey: String = "bout_${listing.id}"
    }

    data class ProfessionalStudyEntry(
        val study: ProfessionalStudyProfile,
        val modStatus: ModerationStatus,
        override val sortStatusPriority: Int,
        override val sortTimestampNanos: Long
    ) : AdminPublicationEntry {
        override val stableKey: String = "study_${study.id}"
    }
}

@Composable
private fun AdminPublicationsTab(
    publications: List<PartnerPublication>,
    providers: List<ServiceProvider>,
    boutiqueListings: List<BoutiqueListing>,
    professionalStudies: List<ProfessionalStudyProfile>,
    onToggleHidden: (PartnerPublication) -> Unit,
    onDeletePublication: (String) -> Unit,
    onDecidePartnerPublication: (publicationId: String, accept: Boolean, rejectionReason: String, rejectionMessage: String) -> Unit,
    onDecideProvider: (providerId: String, accept: Boolean, rejectionReason: String, rejectionMessage: String) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onDecideBoutiqueListing: (listingId: String, accept: Boolean, rejectionReason: String, rejectionMessage: String) -> Unit,
    onDeleteBoutiqueListing: (String) -> Unit,
    onDecideProfessionalStudy: (studyId: String, accept: Boolean, rejectionReason: String, rejectionMessage: String) -> Unit,
    onDeleteProfessionalStudy: (String) -> Unit,
    onOpenStudyCv: (ProfessionalStudyProfile) -> Unit
) {
    val colors = LocalRelationColors.current
    var categoryFilter by remember { mutableStateOf(AdminPubCategoryFilter.ALL) }
    var statusFilter by remember { mutableStateOf<ModerationStatus?>(null) }
    var refusalTarget by remember { mutableStateOf<AdminRefusalTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<Pair<AdminRefusalTarget, Boolean>?>(null) }

    val pendingProvidersCount = remember(providers) {
        providers.count {
            ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) == ModerationStatus.EN_ATTENTE_VALIDATION
        }
    }
    val pendingBoutiqueCount = remember(boutiqueListings) {
        boutiqueListings.count {
            ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) == ModerationStatus.EN_ATTENTE_VALIDATION
        }
    }
    val pendingStudiesCount = remember(professionalStudies) {
        professionalStudies.count {
            ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) == ModerationStatus.EN_ATTENTE_VALIDATION
        }
    }
    val pendingPartnersCount = remember(publications) {
        publications.count {
            ModerationStatus.fromFirestore(it.moderationStatus, it.visibility) == ModerationStatus.EN_ATTENTE_VALIDATION
        }
    }
    val totalPendingPublications = pendingProvidersCount + pendingBoutiqueCount + pendingStudiesCount + pendingPartnersCount

    val unifiedEntries = remember(publications, providers, boutiqueListings, professionalStudies, categoryFilter, statusFilter) {
        val entries = mutableListOf<AdminPublicationEntry>()
        if (categoryFilter == AdminPubCategoryFilter.ALL || categoryFilter == AdminPubCategoryFilter.PARTNERS) {
            publications.forEach { pub ->
                val st = ModerationStatus.fromFirestore(pub.moderationStatus, pub.visibility)
                if (statusFilter == null || st == statusFilter) {
                    entries += AdminPublicationEntry.PartnerPubEntry(
                        pub = pub,
                        modStatus = st,
                        sortStatusPriority = st.adminSortPriority(),
                        sortTimestampNanos = maxOf(pub.createdAt.toEpochNanos(), pub.updatedAt.toEpochNanos())
                    )
                }
            }
        }
        if (categoryFilter == AdminPubCategoryFilter.ALL || categoryFilter == AdminPubCategoryFilter.PROVIDERS) {
            providers.forEach { p ->
                val st = ModerationStatus.fromFirestore(p.moderationStatus, p.visibility)
                if (statusFilter == null || st == statusFilter) {
                    entries += AdminPublicationEntry.ProviderEntry(
                        provider = p,
                        modStatus = st,
                        sortStatusPriority = st.adminSortPriority(),
                        sortTimestampNanos = maxOf(p.createdAt.toEpochNanos(), p.updatedAt.toEpochNanos())
                    )
                }
            }
        }
        if (categoryFilter == AdminPubCategoryFilter.ALL || categoryFilter == AdminPubCategoryFilter.BOUTIQUE) {
            boutiqueListings.forEach { b ->
                val st = ModerationStatus.fromFirestore(b.moderationStatus, b.visibility)
                if (statusFilter == null || st == statusFilter) {
                    entries += AdminPublicationEntry.BoutiqueEntry(
                        listing = b,
                        modStatus = st,
                        sortStatusPriority = st.adminSortPriority(),
                        sortTimestampNanos = maxOf(b.createdAt.toEpochNanos(), b.updatedAt.toEpochNanos())
                    )
                }
            }
        }
        if (categoryFilter == AdminPubCategoryFilter.ALL || categoryFilter == AdminPubCategoryFilter.STUDIES) {
            professionalStudies.forEach { s ->
                val st = ModerationStatus.fromFirestore(s.moderationStatus, s.visibility)
                if (statusFilter == null || st == statusFilter) {
                    entries += AdminPublicationEntry.ProfessionalStudyEntry(
                        study = s,
                        modStatus = st,
                        sortStatusPriority = st.adminSortPriority(),
                        sortTimestampNanos = maxOf(s.createdAt.toEpochNanos(), s.updatedAt.toEpochNanos())
                    )
                }
            }
        }
        entries.sortedWith(
            compareBy<AdminPublicationEntry>(
                { it.sortStatusPriority },
                { -it.sortTimestampNanos }
            )
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            AdminPubCategoryFilter.entries.forEach { cat ->
                val count = when (cat) {
                    AdminPubCategoryFilter.ALL -> providers.size + boutiqueListings.size + professionalStudies.size + publications.size
                    AdminPubCategoryFilter.PROVIDERS -> providers.size
                    AdminPubCategoryFilter.BOUTIQUE -> boutiqueListings.size
                    AdminPubCategoryFilter.STUDIES -> professionalStudies.size
                    AdminPubCategoryFilter.PARTNERS -> publications.size
                }
                val hasPendingInCat = when (cat) {
                    AdminPubCategoryFilter.ALL -> totalPendingPublications > 0
                    AdminPubCategoryFilter.PROVIDERS -> pendingProvidersCount > 0
                    AdminPubCategoryFilter.BOUTIQUE -> pendingBoutiqueCount > 0
                    AdminPubCategoryFilter.STUDIES -> pendingStudiesCount > 0
                    AdminPubCategoryFilter.PARTNERS -> pendingPartnersCount > 0
                }
                FilterChip(
                    selected = categoryFilter == cat,
                    onClick = { categoryFilter = cat },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (hasPendingInCat) {
                                PendingGreenDot(testTag = "admin_pub_cat_${cat.name.lowercase()}_pending_dot")
                            }
                            Text("${cat.label} ($count)")
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.boutiqueBlue,
                        selectedLabelColor = colors.pureWhite,
                        containerColor = colors.pureWhite,
                        labelColor = colors.inkBlack
                    ),
                    modifier = Modifier.testTag("admin_pub_cat_${cat.name.lowercase()}")
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = statusFilter == null,
                onClick = { statusFilter = null },
                label = { Text("Tous statuts") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.brandOrange,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                )
            )
            listOf(
                ModerationStatus.EN_ATTENTE_VALIDATION to "En attente",
                ModerationStatus.ACCEPTEE to "Acceptées",
                ModerationStatus.REFUSEE to "Refusées",
                ModerationStatus.EN_ATTENTE_PAIEMENT to "Attente Wave"
            ).forEach { (st, lbl) ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = if (statusFilter == st) null else st },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (st == ModerationStatus.EN_ATTENTE_VALIDATION && totalPendingPublications > 0) {
                                PendingGreenDot(testTag = "admin_pub_status_pending_dot")
                            }
                            Text(lbl)
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.brandOrange,
                        selectedLabelColor = colors.pureWhite,
                        containerColor = colors.pureWhite,
                        labelColor = colors.inkBlack
                    )
                )
            }
        }

        if (unifiedEntries.isEmpty()) {
            EmptyAdminCard("Aucune publication correspondante.")
        } else {
            unifiedEntries.forEach { entry ->
                key(entry.stableKey) {
                    when (entry) {
                        is AdminPublicationEntry.PartnerPubEntry -> {
                            val pub = entry.pub
                            val modStatus = entry.modStatus
                            val isAlreadyAccepted = modStatus == ModerationStatus.ACCEPTEE
                            val canModerate = modStatus != ModerationStatus.EN_ATTENTE_PAIEMENT

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.pureWhite,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_pub_card_${pub.id}")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (modStatus == ModerationStatus.EN_ATTENTE_VALIDATION) {
                                                PendingGreenDot(testTag = "admin_pub_pending_dot_${pub.id}")
                                            }
                                            Text(
                                                text = pub.title,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.5.sp,
                                                color = colors.inkBlack,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        ModerationStatusBadge(status = modStatus)
                                        IconButton(
                                            onClick = { deleteTarget = AdminRefusalTarget.PartnerPub(pub) to (modStatus == ModerationStatus.REFUSEE) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("admin_pub_refused_delete_icon_${pub.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = stringResource(
                                                    if (modStatus == ModerationStatus.REFUSEE) R.string.cd_delete_refused_item
                                                    else R.string.cd_delete_item
                                                ),
                                                tint = colors.errorBorder,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    val partnerPubMeta = listOfNotNull(
                                        "Partenaire : ${pub.companyName}",
                                        pub.categoryTag.ifBlank { "Offre" },
                                        if (pub.hasPrice && pub.priceText.isNotBlank()) formatAmountWithCfa(pub.priceText) else null
                                    ).joinToString(" · ")
                                    Text(
                                        text = partnerPubMeta,
                                        color = colors.boutiqueBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = pub.description,
                                        color = colors.cardSubtitle,
                                        fontSize = 12.5.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (modStatus == ModerationStatus.REFUSEE && pub.rejectionReason.isNotBlank()) {
                                        Text(
                                            text = "Motif refus : ${pub.rejectionReason} — ${pub.rejectionMessage}",
                                            color = colors.errorText,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (canModerate) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Button(
                                                onClick = { onDecidePartnerPublication(pub.id, true, "", "") },
                                                enabled = !isAlreadyAccepted,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = colors.greenPrimary,
                                                    contentColor = colors.pureWhite,
                                                    disabledContainerColor = colors.validatedGray,
                                                    disabledContentColor = colors.pureWhite
                                                ),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("admin_pub_accept_${pub.id}")
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        if (isAlreadyAccepted) R.string.admin_btn_already_accepted
                                                        else R.string.admin_btn_accept
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { refusalTarget = AdminRefusalTarget.PartnerPub(pub) },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                                border = BorderStroke(1.5.dp, colors.errorBorder),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("admin_pub_reject_${pub.id}")
                                            ) {
                                                Text(stringResource(R.string.admin_btn_reject), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = { onToggleHidden(pub) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("admin_pub_hide_${pub.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (pub.hiddenByAdmin) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (pub.hiddenByAdmin) "Rétablir" else "Masquer")
                                        }
                                        OutlinedButton(
                                            onClick = { deleteTarget = AdminRefusalTarget.PartnerPub(pub) to (modStatus == ModerationStatus.REFUSEE) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("admin_pub_delete_${pub.id}")
                                        ) {
                                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Supprimer")
                                        }
                                    }
                                }
                            }
                        }

                        is AdminPublicationEntry.ProviderEntry -> {
                            val provider = entry.provider
                            val modStatus = entry.modStatus
                            val isAlreadyAccepted = modStatus == ModerationStatus.ACCEPTEE

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.pureWhite,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_provider_card_${provider.id}")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (modStatus == ModerationStatus.EN_ATTENTE_VALIDATION) {
                                                PendingGreenDot(testTag = "admin_provider_pending_dot_${provider.id}")
                                            }
                                            Text(
                                                text = "${provider.nom} · ${provider.metier}",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.5.sp,
                                                color = colors.inkBlack,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        ModerationStatusBadge(status = modStatus)
                                        IconButton(
                                            onClick = { deleteTarget = AdminRefusalTarget.ProviderItem(provider) to (modStatus == ModerationStatus.REFUSEE) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("admin_provider_refused_delete_icon_${provider.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = stringResource(
                                                    if (modStatus == ModerationStatus.REFUSEE) R.string.cd_delete_refused_item
                                                    else R.string.cd_delete_item
                                                ),
                                                tint = colors.errorBorder,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Prestataire · ${provider.domaine} · ${provider.ville} (${provider.zone})",
                                        color = colors.boutiqueBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = provider.presentation,
                                        color = colors.cardSubtitle,
                                        fontSize = 12.5.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (modStatus == ModerationStatus.REFUSEE && provider.rejectionReason.isNotBlank()) {
                                        Text(
                                            text = "Motif refus : ${provider.rejectionReason} — ${provider.rejectionMessage}",
                                            color = colors.errorText,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { onDecideProvider(provider.id, true, "", "") },
                                            enabled = !isAlreadyAccepted,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.greenPrimary,
                                                contentColor = colors.pureWhite,
                                                disabledContainerColor = colors.validatedGray,
                                                disabledContentColor = colors.pureWhite
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("admin_provider_accept_${provider.id}")
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    if (isAlreadyAccepted) R.string.admin_btn_already_accepted
                                                    else R.string.admin_btn_accept
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { refusalTarget = AdminRefusalTarget.ProviderItem(provider) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                            border = BorderStroke(1.5.dp, colors.errorBorder),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("admin_provider_reject_${provider.id}")
                                        ) {
                                            Text(stringResource(R.string.admin_btn_reject), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { deleteTarget = AdminRefusalTarget.ProviderItem(provider) to (modStatus == ModerationStatus.REFUSEE) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("admin_provider_delete_${provider.id}")
                                    ) {
                                        Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Supprimer")
                                    }
                                }
                            }
                        }

                        is AdminPublicationEntry.BoutiqueEntry -> {
                            val listing = entry.listing
                            val modStatus = entry.modStatus
                            val isAlreadyAccepted = modStatus == ModerationStatus.ACCEPTEE
                            val cat = BoutiqueCategory.fromFirestore(listing.category)

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.pureWhite,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_boutique_card_${listing.id}")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (modStatus == ModerationStatus.EN_ATTENTE_VALIDATION) {
                                                PendingGreenDot(testTag = "admin_boutique_pending_dot_${listing.id}")
                                            }
                                            Text(
                                                text = listing.title,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.5.sp,
                                                color = colors.inkBlack,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        ModerationStatusBadge(status = modStatus)
                                        IconButton(
                                            onClick = { deleteTarget = AdminRefusalTarget.BoutiqueItem(listing) to (modStatus == ModerationStatus.REFUSEE) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("admin_boutique_refused_delete_icon_${listing.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = stringResource(
                                                    if (modStatus == ModerationStatus.REFUSEE) R.string.cd_delete_refused_item
                                                    else R.string.cd_delete_item
                                                ),
                                                tint = colors.errorBorder,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Boutique (${cat.name.lowercase()}) · ${listing.ownerName} · ${formatAmountWithCfa(listing.priceText).ifBlank { "Affiché" }}",
                                        color = colors.boutiqueBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = listing.description,
                                        color = colors.cardSubtitle,
                                        fontSize = 12.5.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (modStatus == ModerationStatus.REFUSEE && listing.rejectionReason.isNotBlank()) {
                                        Text(
                                            text = "Motif refus : ${listing.rejectionReason} — ${listing.rejectionMessage}",
                                            color = colors.errorText,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { onDecideBoutiqueListing(listing.id, true, "", "") },
                                            enabled = !isAlreadyAccepted,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.greenPrimary,
                                                contentColor = colors.pureWhite,
                                                disabledContainerColor = colors.validatedGray,
                                                disabledContentColor = colors.pureWhite
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("admin_boutique_accept_${listing.id}")
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    if (isAlreadyAccepted) R.string.admin_btn_already_accepted
                                                    else R.string.admin_btn_accept
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { refusalTarget = AdminRefusalTarget.BoutiqueItem(listing) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                            border = BorderStroke(1.5.dp, colors.errorBorder),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("admin_boutique_reject_${listing.id}")
                                        ) {
                                            Text(stringResource(R.string.admin_btn_reject), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { deleteTarget = AdminRefusalTarget.BoutiqueItem(listing) to (modStatus == ModerationStatus.REFUSEE) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("admin_boutique_delete_${listing.id}")
                                    ) {
                                        Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Supprimer")
                                    }
                                }
                            }
                        }

                        is AdminPublicationEntry.ProfessionalStudyEntry -> {
                            val study = entry.study
                            val modStatus = entry.modStatus
                            val isAlreadyAccepted = modStatus == ModerationStatus.ACCEPTEE

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.pureWhite,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_study_card_${study.id}")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            if (modStatus == ModerationStatus.EN_ATTENTE_VALIDATION) {
                                                PendingGreenDot(testTag = "admin_study_pending_dot_${study.id}")
                                            }
                                            Text(
                                                text = "${study.fullName} · ${study.specialty.ifBlank { study.studyField }}",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.5.sp,
                                                color = colors.inkBlack,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        ModerationStatusBadge(status = modStatus)
                                        IconButton(
                                            onClick = { deleteTarget = AdminRefusalTarget.ProfessionalStudyItem(study) to (modStatus == ModerationStatus.REFUSEE) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("admin_study_refused_delete_icon_${study.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = stringResource(
                                                    if (modStatus == ModerationStatus.REFUSEE) R.string.cd_delete_refused_item
                                                    else R.string.cd_delete_item
                                                ),
                                                tint = colors.errorBorder,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Étude / CV · ${study.studyField} · ${study.institution} (${study.educationLevel})",
                                        color = colors.boutiqueBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = buildString {
                                            append("Ville : ${study.city} · WhatsApp : ${study.phoneWhatsapp}")
                                            if (study.skills.isNotBlank()) {
                                                append(" · Compétences : ${study.skills}")
                                            }
                                        },
                                        color = colors.cardSubtitle,
                                        fontSize = 12.5.sp
                                    )
                                    if (study.experiences.isNotBlank()) {
                                        Text(
                                            text = "Expériences : ${study.experiences}",
                                            color = colors.cardSubtitle,
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (study.cvDataBase64.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { onOpenStudyCv(study) },
                                            border = BorderStroke(1.2.dp, colors.brandOrange),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("admin_study_open_cv_${study.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = null,
                                                tint = colors.brandOrange,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Voir / Télécharger le CV (${study.cvFileName.ifBlank { "CV" }})",
                                                color = colors.brandOrange,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (modStatus == ModerationStatus.REFUSEE && study.rejectionReason.isNotBlank()) {
                                        Text(
                                            text = "Motif refus : ${study.rejectionReason} — ${study.rejectionMessage}",
                                            color = colors.errorText,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { onDecideProfessionalStudy(study.id, true, "", "") },
                                            enabled = !isAlreadyAccepted,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.greenPrimary,
                                                contentColor = colors.pureWhite,
                                                disabledContainerColor = colors.validatedGray,
                                                disabledContentColor = colors.pureWhite
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("admin_study_accept_${study.id}")
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    if (isAlreadyAccepted) R.string.admin_btn_already_accepted
                                                    else R.string.admin_btn_accept
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { refusalTarget = AdminRefusalTarget.ProfessionalStudyItem(study) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                            border = BorderStroke(1.5.dp, colors.errorBorder),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("admin_study_reject_${study.id}")
                                        ) {
                                            Text(stringResource(R.string.admin_btn_reject), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { deleteTarget = AdminRefusalTarget.ProfessionalStudyItem(study) to (modStatus == ModerationStatus.REFUSEE) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.errorBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("admin_study_delete_${study.id}")
                                    ) {
                                        Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Supprimer")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    refusalTarget?.let { target ->
        AdminRefusalDialog(
            targetTitle = target.title,
            ownerName = target.owner,
            onDismiss = { refusalTarget = null },
            onSubmitRefusal = { reason, message ->
                refusalTarget = null
                when (target) {
                    is AdminRefusalTarget.PartnerPub ->
                        onDecidePartnerPublication(target.item.id, false, reason, message)
                    is AdminRefusalTarget.ProviderItem ->
                        onDecideProvider(target.item.id, false, reason, message)
                    is AdminRefusalTarget.BoutiqueItem ->
                        onDecideBoutiqueListing(target.item.id, false, reason, message)
                    is AdminRefusalTarget.ProfessionalStudyItem ->
                        onDecideProfessionalStudy(target.item.id, false, reason, message)
                }
            }
        )
    }

    deleteTarget?.let { (target, isRefused) ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = colors.pureWhite,
            title = {
                Text(
                    text = stringResource(
                        if (isRefused) R.string.refused_delete_dialog_title
                        else R.string.admin_pub_delete_dialog_title
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBlack
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.admin_pub_delete_dialog_message, target.title),
                    color = colors.cardSubtitle,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteTarget = null
                        when (target) {
                            is AdminRefusalTarget.PartnerPub -> onDeletePublication(target.item.id)
                            is AdminRefusalTarget.ProviderItem -> onDeleteProvider(target.item.id)
                            is AdminRefusalTarget.BoutiqueItem -> onDeleteBoutiqueListing(target.item.id)
                            is AdminRefusalTarget.ProfessionalStudyItem -> onDeleteProfessionalStudy(target.item.id)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.errorBorder,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_delete_publication_confirm_button")
                ) {
                    Text(stringResource(R.string.refused_delete_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTarget = null },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_delete_publication_cancel_button")
                ) {
                    Text(stringResource(R.string.apercu_delete_cancel), color = colors.inkBlack)
                }
            },
            modifier = Modifier.testTag("admin_delete_publication_dialog")
        )
    }
}

@Composable
private fun AdminPaymentsTab(
    payments: List<PartnershipPayment>,
    onConfirmOrReject: (PartnershipPayment, confirm: Boolean, rejectionReason: String) -> Unit,
    onDeletePayment: (String) -> Unit = {}
) {
    val colors = LocalRelationColors.current
    var filterStatus by remember { mutableStateOf<PartnershipPaymentStatus?>(null) }
    var paymentPendingDelete by remember { mutableStateOf<PartnershipPayment?>(null) }
    var paymentPendingRefusal by remember { mutableStateOf<PartnershipPayment?>(null) }

    val pendingWaveCount = remember(payments) {
        payments.count {
            PartnershipPaymentStatus.fromFirestore(it.status) == PartnershipPaymentStatus.EN_ATTENTE_WAVE
        }
    }

    val filtered = remember(payments, filterStatus) {
        val base = if (filterStatus == null) payments
        else payments.filter { it.status == filterStatus?.firestoreValue }
        base.sortedWith(
            compareBy<PartnershipPayment>(
                {
                    when (PartnershipPaymentStatus.fromFirestore(it.status)) {
                        PartnershipPaymentStatus.EN_ATTENTE_WAVE -> 0
                        PartnershipPaymentStatus.CONFIRME -> 1
                        PartnershipPaymentStatus.REJETE -> 2
                        PartnershipPaymentStatus.AUCUN -> 3
                    }
                },
                { -maxOf(it.createdAt.toEpochNanos(), it.updatedAt.toEpochNanos()) }
            )
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = filterStatus == null,
                onClick = { filterStatus = null },
                label = { Text("Tous") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.boutiqueBlue,
                    selectedLabelColor = colors.pureWhite,
                    containerColor = colors.pureWhite,
                    labelColor = colors.inkBlack
                )
            )
            listOf(
                PartnershipPaymentStatus.EN_ATTENTE_WAVE,
                PartnershipPaymentStatus.CONFIRME,
                PartnershipPaymentStatus.REJETE
            ).forEach { st ->
                FilterChip(
                    selected = filterStatus == st,
                    onClick = { filterStatus = if (filterStatus == st) null else st },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (st == PartnershipPaymentStatus.EN_ATTENTE_WAVE && pendingWaveCount > 0) {
                                PendingGreenDot(testTag = "admin_payments_pending_chip_dot")
                            }
                            Text(st.label)
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.boutiqueBlue,
                        selectedLabelColor = colors.pureWhite,
                        containerColor = colors.pureWhite,
                        labelColor = colors.inkBlack
                    )
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyAdminCard("Aucun paiement enregistré.")
        } else {
            filtered.forEach { pay ->
                key(pay.id) {
                val pStatus = PartnershipPaymentStatus.fromFirestore(pay.status)
                val pType = PartnershipPaymentType.fromFirestore(pay.type)
                val badgeColor = when (pStatus) {
                    PartnershipPaymentStatus.CONFIRME -> colors.greenPrimary
                    PartnershipPaymentStatus.REJETE -> colors.errorBorder
                    else -> colors.brandOrange
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.pureWhite,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_payment_card_${pay.id}")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (pStatus == PartnershipPaymentStatus.EN_ATTENTE_WAVE) {
                                    PendingGreenDot(testTag = "admin_payment_pending_dot_${pay.id}")
                                }
                                Text(
                                    text = pay.companyName.ifBlank { "Partenaire" },
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.5.sp,
                                    color = colors.inkBlack,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Surface(shape = CircleShape, color = badgeColor) {
                                    Text(
                                        text = pStatus.label,
                                        color = colors.pureWhite,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { paymentPendingDelete = pay },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("admin_payment_delete_${pay.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        tint = colors.errorBorder,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${pType.label} · ${pay.amountCfa} F CFA",
                            color = colors.boutiqueBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        if (pay.waveReference.isNotBlank()) {
                            Text(
                                text = "Référence Wave : ${pay.waveReference}",
                                color = colors.inkBlack,
                                fontSize = 12.5.sp
                            )
                        }
                        if (pStatus == PartnershipPaymentStatus.REJETE && pay.rejectionReason.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.refusalRedBg,
                                border = BorderStroke(1.dp, colors.errorBorder.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.payment_invalid_reason_format, pay.rejectionReason),
                                    color = colors.errorText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        val isAlreadyConfirmed = pStatus == PartnershipPaymentStatus.CONFIRME
                        val isAlreadyRejected = pStatus == PartnershipPaymentStatus.REJETE
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { onConfirmOrReject(pay, true, "") },
                                enabled = !isAlreadyConfirmed,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.greenPrimary,
                                    contentColor = colors.pureWhite,
                                    disabledContainerColor = colors.validatedGray,
                                    disabledContentColor = colors.pureWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("admin_confirm_payment_${pay.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(
                                        if (isAlreadyConfirmed) R.string.admin_btn_already_confirmed
                                        else R.string.admin_btn_confirm
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            OutlinedButton(
                                onClick = { paymentPendingRefusal = pay },
                                enabled = !isAlreadyRejected,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = colors.errorBorder,
                                    disabledContentColor = colors.validatedGray
                                ),
                                border = BorderStroke(
                                    1.5.dp,
                                    if (isAlreadyRejected) colors.validatedGray else colors.errorBorder
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("admin_reject_payment_${pay.id}")
                            ) {
                                Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Rejeter", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    paymentPendingRefusal?.let { target ->
        val pType = PartnershipPaymentType.fromFirestore(target.type)
        AdminPaymentRefusalDialog(
            targetTitle = "${target.companyName.ifBlank { "Partenaire" }} · ${pType.label}",
            amountCfa = target.amountCfa,
            onDismiss = { paymentPendingRefusal = null },
            onSubmitRefusal = { reason ->
                paymentPendingRefusal = null
                onConfirmOrReject(target, false, reason)
            }
        )
    }

    paymentPendingDelete?.let { target ->
        val pType = PartnershipPaymentType.fromFirestore(target.type)
        ConfirmDeleteDialog(
            title = stringResource(R.string.admin_payment_delete_dialog_title),
            message = stringResource(
                R.string.admin_payment_delete_dialog_message,
                "${target.companyName.ifBlank { "Partenaire" }} · ${pType.label} · ${target.amountCfa} F CFA"
            ),
            onConfirm = {
                paymentPendingDelete = null
                onDeletePayment(target.id)
            },
            onDismiss = { paymentPendingDelete = null },
            dialogTag = "admin_delete_payment_dialog",
            confirmTag = "admin_delete_payment_confirm_button",
            cancelTag = "admin_delete_payment_cancel_button"
        )
    }
}

@Composable
private fun AdminFormsTab(
    formConfigs: Map<PartnerActivityType, PartnershipFormConfig>,
    onSaveFormConfig: (
        activityType: PartnerActivityType,
        fields: List<PartnershipFormFieldSpec>,
        spaceActivationFeeCfa: Long,
        publicationFeeCfa: Long,
        onDone: () -> Unit
    ) -> Unit
) {
    val colors = LocalRelationColors.current
    var selectedType by remember { mutableStateOf(PartnerActivityType.ENTREPRISE) }
    val remoteConfig = formConfigs[selectedType] ?: DefaultPartnershipFormSchemas.defaultConfigFor(selectedType)

    var editableFields by remember(selectedType, remoteConfig) {
        mutableStateOf(remoteConfig.fields.sortedBy { it.sortOrder })
    }
    var activationFeeText by remember(selectedType, remoteConfig) {
        mutableStateOf(remoteConfig.spaceActivationFeeCfa.toString())
    }
    var publicationFeeText by remember(selectedType, remoteConfig) {
        mutableStateOf(remoteConfig.publicationFeeCfa.toString())
    }
    var editingField by remember { mutableStateOf<PartnershipFormFieldSpec?>(null) }
    var fieldPendingDelete by remember { mutableStateOf<PartnershipFormFieldSpec?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            PartnerActivityType.entries.forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(type.shortLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.boutiqueBlue,
                        selectedLabelColor = colors.pureWhite,
                        containerColor = colors.pureWhite,
                        labelColor = colors.inkBlack
                    )
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.pureWhite,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Tarifs (${selectedType.shortLabel})",
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkBlack,
                    fontSize = 15.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = activationFeeText,
                        onValueChange = { activationFeeText = it.filter(Char::isDigit) },
                        label = { Text("Activation Mon Espace (F CFA)") },
                        trailingIcon = { SmallWhiteAudioIcon(spokenText = "Activation Mon Espace en francs CFA") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = publicationFeeText,
                        onValueChange = { publicationFeeText = it.filter(Char::isDigit) },
                        label = { Text("Publication post (F CFA)") },
                        trailingIcon = { SmallWhiteAudioIcon(spokenText = "Publication post en francs CFA") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = colors.recapDivider)

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Champs du formulaire (${editableFields.size})",
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBlack,
                        fontSize = 15.sp
                    )
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("admin_add_form_field_button")
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ajouter un champ", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                editableFields.forEachIndexed { idx, spec ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.searchBarBg.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, colors.recapDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${idx + 1}. ${spec.label}",
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBlack,
                                    fontSize = 13.5.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val list = editableFields.toMutableList()
                                            val moved = list.removeAt(idx)
                                            list.add(idx - 1, moved)
                                            editableFields = list.mapIndexed { i, item -> item.copy(sortOrder = i + 1) }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, "Monter")
                                    }
                                    IconButton(
                                        enabled = idx < editableFields.lastIndex,
                                        onClick = {
                                            val list = editableFields.toMutableList()
                                            val moved = list.removeAt(idx)
                                            list.add(idx + 1, moved)
                                            editableFields = list.mapIndexed { i, item -> item.copy(sortOrder = i + 1) }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, "Descendre")
                                    }
                                    IconButton(onClick = { editingField = spec }) {
                                        Icon(Icons.Rounded.Edit, "Modifier le champ")
                                    }
                                    if (spec.systemKey.isBlank()) {
                                        IconButton(
                                            onClick = { fieldPendingDelete = spec },
                                            modifier = Modifier.testTag("admin_form_field_delete_${spec.id}")
                                        ) {
                                            Icon(Icons.Rounded.Delete, stringResource(R.string.cd_delete_item), tint = colors.errorBorder)
                                        }
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = spec.requiredField,
                                        onCheckedChange = { req ->
                                            editableFields = editableFields.map {
                                                if (it.id == spec.id) it.copy(requiredField = req) else it
                                            }
                                        }
                                    )
                                    Text("Obligatoire", fontSize = 12.sp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = spec.privateField,
                                        onCheckedChange = { priv ->
                                            editableFields = editableFields.map {
                                                if (it.id == spec.id) it.copy(privateField = priv) else it
                                            }
                                        }
                                    )
                                    Text("Privé (Admin)", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val actFee = activationFeeText.toLongOrNull()?.coerceAtLeast(0L)
                            ?: PartnershipFormConfig.DEFAULT_SPACE_ACTIVATION_FEE_CFA
                        val pubFee = publicationFeeText.toLongOrNull()?.coerceAtLeast(150L)
                            ?: PartnershipFormConfig.DEFAULT_PUBLICATION_FEE_CFA
                        onSaveFormConfig(
                            selectedType,
                            editableFields.mapIndexed { i, f -> f.copy(sortOrder = i + 1) },
                            actFee,
                            pubFee
                        ) {}
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_save_form_config_button")
                ) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Enregistrer le formulaire", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showAddDialog) {
        FormFieldEditDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { newSpec ->
                val nextOrder = (editableFields.maxOfOrNull { it.sortOrder } ?: 0) + 1
                editableFields = editableFields + newSpec.copy(sortOrder = nextOrder)
                showAddDialog = false
            }
        )
    }

    editingField?.let { target ->
        FormFieldEditDialog(
            initial = target,
            onDismiss = { editingField = null },
            onConfirm = { updated ->
                editableFields = editableFields.map {
                    if (it.id == target.id) updated else it
                }
                editingField = null
            }
        )
    }

    fieldPendingDelete?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.admin_form_field_delete_title),
            message = stringResource(R.string.admin_form_field_delete_message, target.label),
            onConfirm = {
                editableFields = editableFields
                    .filterNot { it.id == target.id }
                    .mapIndexed { i, item -> item.copy(sortOrder = i + 1) }
                fieldPendingDelete = null
            },
            onDismiss = { fieldPendingDelete = null },
            dialogTag = "admin_delete_field_dialog",
            confirmTag = "admin_delete_field_confirm_button",
            cancelTag = "admin_delete_field_cancel_button"
        )
    }
}

@Composable
private fun FormFieldEditDialog(
    initial: PartnershipFormFieldSpec?,
    onDismiss: () -> Unit,
    onConfirm: (PartnershipFormFieldSpec) -> Unit
) {
    val colors = LocalRelationColors.current
    var label by remember { mutableStateOf(initial?.label.orEmpty()) }
    var placeholder by remember { mutableStateOf(initial?.placeholder.orEmpty()) }
    var fieldType by remember { mutableStateOf(initial?.fieldType ?: "TEXT") }
    var required by remember { mutableStateOf(initial?.requiredField ?: false) }
    var privateField by remember { mutableStateOf(initial?.privateField ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.pureWhite,
        title = {
            Text(
                text = if (initial == null) "Nouveau champ" else "Modifier le champ",
                fontWeight = FontWeight.ExtraBold,
                color = colors.inkBlack
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Libellé du champ *") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Libellé du champ") },
                    singleLine = true,
                    modifier = Modifier.testTag("admin_field_dialog_label_input")
                )
                OutlinedTextField(
                    value = placeholder,
                    onValueChange = { placeholder = it },
                    label = { Text("Texte indicatif (placeholder)") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Texte indicatif") },
                    singleLine = true
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf("TEXT", "MULTILINE", "PHONE", "EMAIL", "URL").forEach { t ->
                        FilterChip(
                            selected = fieldType == t,
                            onClick = { fieldType = t },
                            label = { Text(t, fontSize = 11.sp) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = required, onCheckedChange = { required = it })
                    Text("Champ obligatoire", fontSize = 13.sp, modifier = Modifier.weight(1f))
                    SmallWhiteAudioIcon(spokenText = "Champ obligatoire")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = privateField, onCheckedChange = { privateField = it })
                    Text(
                        text = "Information privée (non visible aux visiteurs)",
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    SmallWhiteAudioIcon(spokenText = "Information privée, non visible aux visiteurs")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = label.trim().length >= 2,
                onClick = {
                    val generatedId = initial?.id ?: ("custom_" + label.trim().lowercase()
                        .replace(Regex("[^a-z0-9]+"), "_")
                        .trim('_')
                        .ifBlank { "field" } + "_" + System.currentTimeMillis().toString().takeLast(4))
                    onConfirm(
                        PartnershipFormFieldSpec(
                            id = generatedId,
                            label = label.trim(),
                            placeholder = placeholder.trim(),
                            fieldType = fieldType,
                            requiredField = required,
                            privateField = privateField,
                            systemKey = initial?.systemKey.orEmpty(),
                            sortOrder = initial?.sortOrder ?: 1
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.greenPrimary, contentColor = colors.pureWhite),
                modifier = Modifier.testTag("admin_field_dialog_confirm_button")
            ) {
                Text("Valider")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = colors.cardSubtitle)
            }
        }
    )
}

@Composable
private fun AdminAppUpdateTab(
    appUpdateState: AppUpdateUiState,
    onPublishAppUpdate: (versionCodeText: String, versionName: String, apkDownloadUrl: String, releaseNotes: String) -> Unit,
    onPublishApkFileUpdate: (
        stagedApk: StagedAdminApk,
        versionCodeText: String,
        versionName: String,
        releaseNotes: String,
        onDone: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, onDone -> onDone(false) },
    onDeleteAppUpdate: () -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var stagedApk by remember { mutableStateOf<StagedAdminApk?>(null) }
    var apkSelectionError by remember { mutableStateOf<String?>(null) }
    var isInspectingApk by remember { mutableStateOf(false) }
    var versionCodeText by remember(appUpdateState.latestVersionCode, appUpdateState.installedVersionCode) {
        val initialCode = if (appUpdateState.latestVersionCode > 0L) {
            appUpdateState.latestVersionCode
        } else {
            appUpdateState.installedVersionCode + 1L
        }
        mutableStateOf(initialCode.toString())
    }
    var versionNameText by remember(appUpdateState.latestVersionName, appUpdateState.installedVersionName) {
        val initialName = appUpdateState.latestVersionName.ifBlank { appUpdateState.installedVersionName }
        mutableStateOf(initialName)
    }
    var apkUrlText by remember(appUpdateState.apkDownloadUrl) {
        mutableStateOf(appUpdateState.apkDownloadUrl)
    }
    var releaseNotesText by remember(appUpdateState.releaseNotes) {
        mutableStateOf(appUpdateState.releaseNotes)
    }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        apkSelectionError = null
        isInspectingApk = true
        coroutineScope.launch {
            val result = AppUpdateManager.inspectSelectableApk(context, uri)
            isInspectingApk = false
            result.fold(
                onSuccess = { picked ->
                    stagedApk = picked
                    apkSelectionError = null
                    versionCodeText = picked.versionCode.toString()
                    versionNameText = picked.versionName
                },
                onFailure = { err ->
                    stagedApk = null
                    apkSelectionError = err.localizedMessage
                        ?: context.getString(R.string.admin_apk_invalid_error)
                }
            )
        }
    }

    val parsedCode = versionCodeText.trim().toLongOrNull() ?: 0L
    val isUrlValid = apkUrlText.trim().startsWith("https://", ignoreCase = true)
    val canPublish = !appUpdateState.isUploadingApk &&
        !isInspectingApk &&
        parsedCode >= 1L &&
        versionNameText.trim().isNotBlank() &&
        (stagedApk != null || isUrlValid)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.pureWhite,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_app_update_card")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = colors.greenPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.app_update_section_title),
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkBlack,
                        fontSize = 15.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (appUpdateState.latestVersionCode > 0L) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("admin_app_update_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.cd_delete_item),
                                tint = colors.errorBorder,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.greenPrimary.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Text(
                            text = "Version installée sur cet appareil : code ${appUpdateState.installedVersionCode} (v${appUpdateState.installedVersionName})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkBlack
                        )
                        Text(
                            text = if (appUpdateState.latestVersionCode > 0L) {
                                "Dernière version publiée : code ${appUpdateState.latestVersionCode} (v${appUpdateState.latestVersionName})"
                            } else {
                                "Aucune mise à jour publiée pour le moment."
                            },
                            fontSize = 12.sp,
                            color = colors.cardSubtitle
                        )
                        if (appUpdateState.apkFileName.isNotBlank()) {
                            Text(
                                text = stringResource(
                                    R.string.admin_apk_saved_label,
                                    "${appUpdateState.apkFileName} (${AppUpdateManager.formatApkFileSize(appUpdateState.apkFileSizeBytes)})"
                                ),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.greenDark
                            )
                        }
                        if (appUpdateState.hasDownloadableApk) {
                            Text(
                                text = stringResource(R.string.admin_apk_hosted_link_active),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.greenPrimary,
                                modifier = Modifier.testTag("admin_apk_hosted_link_status")
                            )
                        }
                    }
                }

                // Sélecteur d'un APK simple et installable (.apk) depuis le téléphone
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.searchBarBg.copy(alpha = 0.7f),
                    border = BorderStroke(
                        1.dp,
                        if (stagedApk != null) colors.greenPrimary.copy(alpha = 0.55f) else colors.recapDivider
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.admin_apk_picker_title),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = colors.inkBlack
                        )
                        Text(
                            text = stringResource(R.string.admin_apk_picker_hint),
                            fontSize = 11.5.sp,
                            color = colors.cardSubtitle
                        )
                        OutlinedButton(
                            enabled = !isInspectingApk && !appUpdateState.isUploadingApk,
                            onClick = {
                                apkPickerLauncher.launch(
                                    arrayOf(
                                        "application/vnd.android.package-archive",
                                        "application/octet-stream"
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("admin_select_apk_button")
                        ) {
                            if (isInspectingApk) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Vérification de l'APK…", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        if (stagedApk == null) R.string.admin_apk_picker_button
                                        else R.string.admin_apk_picker_change_button
                                    ),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        val currentPicked = stagedApk
                        if (currentPicked != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.greenPrimary.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_selected_apk_card")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.greenPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentPicked.fileName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = colors.inkBlack,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "v${currentPicked.versionName} (code ${currentPicked.versionCode}) · ${AppUpdateManager.formatApkFileSize(currentPicked.fileSizeBytes)}",
                                            fontSize = 11.5.sp,
                                            color = colors.greenDark
                                        )
                                    }
                                    IconButton(
                                        enabled = !appUpdateState.isUploadingApk,
                                        onClick = { stagedApk = null },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("admin_clear_selected_apk_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Retirer l'APK sélectionné",
                                            tint = colors.cardSubtitle,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (!apkSelectionError.isNullOrBlank()) {
                            Text(
                                text = apkSelectionError.orEmpty(),
                                color = colors.errorBorder,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("admin_apk_selection_error")
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = versionCodeText,
                        onValueChange = { versionCodeText = it.filter(Char::isDigit) },
                        label = { Text("Code version *") },
                        trailingIcon = { SmallWhiteAudioIcon(spokenText = "Code version") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_update_version_code_input")
                    )
                    OutlinedTextField(
                        value = versionNameText,
                        onValueChange = { versionNameText = it },
                        label = { Text("Nom version *") },
                        placeholder = { Text("ex: 1.1") },
                        trailingIcon = { SmallWhiteAudioIcon(spokenText = "Nom version") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_update_version_name_input")
                    )
                }

                OutlinedTextField(
                    value = if (stagedApk != null) {
                        stringResource(R.string.admin_apk_auto_permanent_link_hint)
                    } else {
                        apkUrlText
                    },
                    onValueChange = { if (stagedApk == null) apkUrlText = it },
                    readOnly = stagedApk != null,
                    enabled = !appUpdateState.isUploadingApk && stagedApk == null,
                    label = {
                        Text(
                            if (stagedApk != null) stringResource(R.string.admin_apk_url_label_with_file)
                            else "Lien APK HTTPS *"
                        )
                    },
                    placeholder = { Text("https://.../relation-mg-v1.1.apk") },
                    trailingIcon = {
                        if (stagedApk == null) {
                            SmallWhiteAudioIcon(spokenText = "Lien APK HTTPS")
                        }
                    },
                    singleLine = stagedApk == null,
                    isError = stagedApk == null && apkUrlText.isNotBlank() && !isUrlValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_update_url_input")
                )

                OutlinedTextField(
                    value = releaseNotesText,
                    onValueChange = { releaseNotesText = it },
                    enabled = !appUpdateState.isUploadingApk,
                    label = { Text("Notes de version (optionnel)") },
                    trailingIcon = { SmallWhiteAudioIcon(spokenText = "Notes de version, optionnel") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_update_notes_input")
                )

                if (appUpdateState.isUploadingApk) {
                    val uploadTotal = appUpdateState.apkUploadTotalBytes.coerceAtLeast(
                        stagedApk?.fileSizeBytes ?: 0L
                    )
                    val stageLabel = appUpdateState.apkUploadStatusText.ifBlank {
                        stringResource(R.string.admin_apk_upload_stage_default)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.greenPrimary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_apk_upload_progress_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stageLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkBlack,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${appUpdateState.apkUploadProgress.coerceIn(0, 100)} %",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.greenPrimary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { appUpdateState.apkUploadProgress.coerceIn(0, 100) / 100f },
                                color = colors.greenPrimary,
                                trackColor = colors.recapDivider,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            if (uploadTotal > 0L) {
                                Text(
                                    text = stringResource(
                                        R.string.admin_apk_upload_bytes_progress,
                                        AppUpdateManager.formatApkFileSize(appUpdateState.apkUploadTransferredBytes),
                                        AppUpdateManager.formatApkFileSize(uploadTotal)
                                    ),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.cardSubtitle
                                )
                            }
                        }
                    }
                }

                Button(
                    enabled = canPublish,
                    onClick = {
                        val picked = stagedApk
                        if (picked != null) {
                            onPublishApkFileUpdate(
                                picked,
                                versionCodeText.trim(),
                                versionNameText.trim(),
                                releaseNotesText.trim()
                            ) { ok ->
                                if (ok) {
                                    stagedApk = null
                                }
                            }
                        } else {
                            onPublishAppUpdate(
                                versionCodeText.trim(),
                                versionNameText.trim(),
                                apkUrlText.trim(),
                                releaseNotesText.trim()
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_publish_update_button")
                ) {
                    if (appUpdateState.isUploadingApk) {
                        CircularProgressIndicator(
                            color = colors.pureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                R.string.admin_apk_uploading_progress,
                                appUpdateState.apkUploadProgress
                            ),
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (stagedApk != null) "Enregistrer l'APK et publier" else "Publier la mise à jour",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.admin_app_update_delete_title),
            message = stringResource(
                R.string.admin_app_update_delete_message,
                appUpdateState.latestVersionName.ifBlank { appUpdateState.latestVersionCode.toString() }
            ),
            onConfirm = {
                showDeleteConfirm = false
                onDeleteAppUpdate()
            },
            onDismiss = { showDeleteConfirm = false },
            dialogTag = "admin_delete_update_dialog",
            confirmTag = "admin_delete_update_confirm_button",
            cancelTag = "admin_delete_update_cancel_button"
        )
    }
}

@Composable
private fun AdminAssistantFilant225Tab(
    userDirectory: List<UserDirectoryEntry>,
    sentMessages: List<AssistantAdminMessage>,
    threads: List<AssistantThread>,
    unreadThreadsCount: Int,
    activeThreadUserId: String?,
    activeThreadMessages: List<AssistantMessage>,
    onOpenThread: (String) -> Unit,
    onCloseThread: () -> Unit,
    onSendReply: (
        targetUserId: String,
        messageKind: String,
        title: String,
        body: String,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onSendMessage: (
        targetType: String,
        recipientUids: List<String>,
        recipientLabels: List<String>,
        messageKind: String,
        title: String,
        body: String,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onDeleteThread: (String) -> Unit = {},
    onDeleteMessage: (userId: String, messageId: String) -> Unit = { _, _ -> },
    onDeleteSentMessage: (messageId: String) -> Unit = {}
) {
    val activeUid = activeThreadUserId?.trim().orEmpty()
    if (activeUid.isNotEmpty()) {
        val activeThread = remember(threads, activeUid) {
            threads.firstOrNull { (it.userId.ifBlank { it.id }) == activeUid }
        }
        val directoryUser = remember(userDirectory, activeUid) {
            userDirectory.firstOrNull { (it.userId.ifBlank { it.id }) == activeUid }
        }
        AdminAssistantThreadDetailView(
            targetUserId = activeUid,
            thread = activeThread,
            directoryUser = directoryUser,
            messages = activeThreadMessages,
            onBack = onCloseThread,
            onSendReply = { messageKind, title, body, onDone ->
                onSendReply(activeUid, messageKind, title, body, onDone)
            },
            onDeleteThread = { onDeleteThread(activeUid) },
            onDeleteMessage = { msgId -> onDeleteMessage(activeUid, msgId) }
        )
        return
    }

    val colors = LocalRelationColors.current
    var subMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Conversations, 1 = Nouvel envoi / Annonce
    var threadFilterUnreadOnly by rememberSaveable { mutableStateOf(false) }
    var threadSearchQuery by rememberSaveable { mutableStateOf("") }

    var targetType by remember { mutableStateOf(AssistantAdminTargetType.SINGLE) }
    var messageKind by remember { mutableStateOf(AssistantAdminMessageKind.MESSAGE) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedUserIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var threadPendingDelete by remember { mutableStateOf<AssistantThread?>(null) }
    var broadcastPendingDelete by remember { mutableStateOf<AssistantAdminMessage?>(null) }

    val filteredThreads = remember(threads, threadFilterUnreadOnly, threadSearchQuery) {
        val q = threadSearchQuery.trim().lowercase()
        threads.filter { thread ->
            val matchesUnread = !threadFilterUnreadOnly || thread.unreadCountForAdmin > 0L
            val matchesQuery = q.isEmpty() ||
                thread.userName.lowercase().contains(q) ||
                thread.userVille.lowercase().contains(q) ||
                thread.userWhatsapp.lowercase().contains(q) ||
                thread.userEmail.lowercase().contains(q) ||
                thread.lastMessageText.lowercase().contains(q)
            matchesUnread && matchesQuery
        }
    }

    val filteredUsers = remember(userDirectory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) userDirectory
        else userDirectory.filter { user ->
            user.nom.lowercase().contains(q) ||
                user.ville.lowercase().contains(q) ||
                user.whatsapp.lowercase().contains(q) ||
                user.email.lowercase().contains(q)
        }
    }

    val selectedUsers = remember(userDirectory, selectedUserIds) {
        userDirectory.filter { entry ->
            val uid = entry.userId.ifBlank { entry.id }
            uid in selectedUserIds
        }
    }

    val canSend = remember(targetType, selectedUserIds, bodyInput, isSending) {
        !isSending &&
            bodyInput.trim().length >= 2 &&
            when (targetType) {
                AssistantAdminTargetType.SINGLE -> selectedUserIds.size == 1
                AssistantAdminTargetType.MULTI -> selectedUserIds.isNotEmpty()
                AssistantAdminTargetType.ALL -> true
                else -> false
            }
    }

    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Sub-navigation: Conversations vs Compose Broadcast
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.pureWhite,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.boutiqueNavy,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = null,
                                tint = colors.pureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.admin_assistant_section_title),
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkBlack,
                            fontSize = 15.sp
                        )
                        Text(
                            text = stringResource(R.string.admin_assistant_section_subtitle),
                            color = colors.cardSubtitle,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = subMode == 0,
                        onClick = { subMode = 0 },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_assistant_mode_threads, threads.size),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                if (unreadThreadsCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.greenPrimary
                                    ) {
                                        Text(
                                            text = unreadThreadsCount.toString(),
                                            color = colors.pureWhite,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.boutiqueNavy,
                            selectedLabelColor = colors.pureWhite,
                            containerColor = colors.fieldWhitePressed,
                            labelColor = colors.inkBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_assistant_mode_threads")
                    )
                    FilterChip(
                        selected = subMode == 1,
                        onClick = { subMode = 1 },
                        label = {
                            Text(
                                text = stringResource(R.string.admin_assistant_mode_compose),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.boutiqueNavy,
                            selectedLabelColor = colors.pureWhite,
                            containerColor = colors.fieldWhitePressed,
                            labelColor = colors.inkBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_assistant_mode_compose")
                    )
                }
            }
        }

        if (subMode == 0) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.pureWhite,
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    OutlinedTextField(
                        value = threadSearchQuery,
                        onValueChange = { threadSearchQuery = it },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.cardSubtitle
                            )
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.admin_assistant_search_threads),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_assistant_threads_search")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = !threadFilterUnreadOnly,
                            onClick = { threadFilterUnreadOnly = false },
                            label = {
                                Text(
                                    text = stringResource(R.string.admin_assistant_filter_all),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.boutiqueBlue,
                                selectedLabelColor = colors.pureWhite,
                                containerColor = colors.fieldWhitePressed,
                                labelColor = colors.inkBlack
                            ),
                            modifier = Modifier.testTag("admin_assistant_filter_all")
                        )
                        FilterChip(
                            selected = threadFilterUnreadOnly,
                            onClick = { threadFilterUnreadOnly = true },
                            label = {
                                Text(
                                    text = stringResource(R.string.admin_assistant_filter_unread, unreadThreadsCount),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.greenPrimary,
                                selectedLabelColor = colors.pureWhite,
                                containerColor = colors.fieldWhitePressed,
                                labelColor = colors.inkBlack
                            ),
                            modifier = Modifier.testTag("admin_assistant_filter_unread")
                        )
                    }
                }
            }

            if (filteredThreads.isEmpty()) {
                EmptyAdminCard(
                    if (threadFilterUnreadOnly) {
                        stringResource(R.string.admin_assistant_threads_unread_empty)
                    } else {
                        stringResource(R.string.admin_assistant_threads_empty)
                    }
                )
            } else {
                filteredThreads.forEach { thread ->
                    val uid = thread.userId.ifBlank { thread.id }
                    val unread = thread.unreadCountForAdmin.toInt().coerceAtLeast(0)
                    val dateText = remember(thread.updatedAt, thread.createdAt) {
                        val ts = thread.updatedAt ?: thread.createdAt
                        if (ts != null) dateFormatter.format(ts.toDate()) else ""
                    }
                    Surface(
                        onClick = { if (uid.isNotBlank()) onOpenThread(uid) },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.pureWhite,
                        border = BorderStroke(
                            width = if (unread > 0) 2.dp else 1.dp,
                            color = if (unread > 0) colors.greenPrimary else colors.fieldBorderDefault
                        ),
                        shadowElevation = if (unread > 0) 5.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 74.dp)
                            .testTag("admin_assistant_thread_card_$uid")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (unread > 0) colors.greenPrimary else colors.boutiqueNavy)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = thread.userName.ifBlank { "Utilisateur" },
                                        color = colors.inkBlack,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (unread > 0) {
                                        PendingGreenDot(testTag = "admin_assistant_thread_dot_$uid")
                                    }
                                }
                                val contactMeta = listOfNotNull(
                                    thread.userVille.takeIf { it.isNotBlank() },
                                    thread.userWhatsapp.takeIf { it.isNotBlank() },
                                    thread.userEmail.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (contactMeta.isNotBlank()) {
                                    Text(
                                        text = contactMeta,
                                        color = colors.cardSubtitle,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val senderPrefix = if (thread.lastSenderRole == AssistantSenderRole.ADMIN) {
                                    "Vous : "
                                } else {
                                    ""
                                }
                                Text(
                                    text = "$senderPrefix${thread.lastMessageText}",
                                    color = if (unread > 0) colors.inkBlack else colors.cardSubtitle,
                                    fontWeight = if (unread > 0) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (dateText.isNotEmpty()) {
                                        Text(
                                            text = dateText,
                                            color = colors.cardSubtitle,
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (uid.isNotBlank()) {
                                        IconButton(
                                            onClick = { threadPendingDelete = thread },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("admin_assistant_delete_thread_$uid")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = stringResource(R.string.cd_delete_item),
                                                tint = colors.errorBorder,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                                if (unread > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.greenPrimary
                                    ) {
                                        Text(
                                            text = stringResource(R.string.admin_assistant_unread_badge_format, unread),
                                            color = colors.pureWhite,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.5.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.pureWhite,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_assistant_compose_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    // Target mode selector: Single / Multi / All
                    Text(
                        text = "Destinataires",
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBlack,
                        fontSize = 13.5.sp
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        listOf(
                            AssistantAdminTargetType.SINGLE to stringResource(R.string.admin_assistant_target_single),
                            AssistantAdminTargetType.MULTI to stringResource(R.string.admin_assistant_target_multi),
                            AssistantAdminTargetType.ALL to stringResource(R.string.admin_assistant_target_all)
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = targetType == mode,
                                onClick = {
                                    targetType = mode
                                    if (mode == AssistantAdminTargetType.SINGLE && selectedUserIds.size > 1) {
                                        selectedUserIds = selectedUserIds.firstOrNull()?.let { setOf(it) } ?: emptySet()
                                    }
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.boutiqueNavy,
                                    selectedLabelColor = colors.pureWhite,
                                    containerColor = colors.fieldWhitePressed,
                                    labelColor = colors.inkBlack
                                ),
                                modifier = Modifier.testTag("admin_assistant_target_$mode")
                            )
                        }
                    }

                    // Message kind selector: Message / Annonce importante
                    Text(
                        text = "Type d'envoi",
                        fontWeight = FontWeight.Bold,
                        color = colors.inkBlack,
                        fontSize = 13.5.sp
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = messageKind == AssistantAdminMessageKind.MESSAGE,
                            onClick = { messageKind = AssistantAdminMessageKind.MESSAGE },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.admin_assistant_kind_message),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.boutiqueBlue,
                                selectedLabelColor = colors.pureWhite,
                                selectedLeadingIconColor = colors.pureWhite,
                                containerColor = colors.fieldWhitePressed,
                                labelColor = colors.inkBlack
                            ),
                            modifier = Modifier.testTag("admin_assistant_kind_message")
                        )
                        FilterChip(
                            selected = messageKind == AssistantAdminMessageKind.ANNONCE_IMPORTANTE,
                            onClick = { messageKind = AssistantAdminMessageKind.ANNONCE_IMPORTANTE },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.admin_assistant_kind_announcement),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.brandOrange,
                                selectedLabelColor = colors.pureWhite,
                                selectedLeadingIconColor = colors.pureWhite,
                                containerColor = colors.fieldWhitePressed,
                                labelColor = colors.inkBlack
                            ),
                            modifier = Modifier.testTag("admin_assistant_kind_announcement")
                        )
                    }

                    if (targetType == AssistantAdminTargetType.ALL) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.greenPrimary.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Ce message apparaîtra dans l'Assistant FILANT225 de tous les utilisateurs inscrits (${userDirectory.size} compte(s) répertoriés) avec notification push.",
                                color = colors.inkBlack,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = colors.cardSubtitle
                                )
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.admin_assistant_search_users),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_assistant_user_search")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Sélectionnés : ${selectedUserIds.size} / ${userDirectory.size}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = colors.boutiqueNavy
                            )
                            if (targetType == AssistantAdminTargetType.MULTI && filteredUsers.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = {
                                            selectedUserIds = filteredUsers
                                                .map { it.userId.ifBlank { it.id } }
                                                .filter { it.isNotBlank() }
                                                .toSet()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.admin_assistant_select_all),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (selectedUserIds.isNotEmpty()) {
                                        TextButton(
                                            onClick = { selectedUserIds = emptySet() },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.admin_assistant_clear_selection),
                                                fontSize = 12.sp,
                                                color = colors.errorText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredUsers.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.fieldWhitePressed,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_assistant_no_users),
                                    color = colors.cardSubtitle,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.fieldWhitePressed,
                                border = BorderStroke(1.dp, colors.fieldBorderDefault),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    filteredUsers.take(30).forEachIndexed { idx, user ->
                                        val uid = user.userId.ifBlank { user.id }
                                        val isSelected = uid in selectedUserIds
                                        val toggleUser = {
                                            if (uid.isNotBlank()) {
                                                selectedUserIds = if (targetType == AssistantAdminTargetType.SINGLE) {
                                                    setOf(uid)
                                                } else {
                                                    if (isSelected) selectedUserIds - uid else selectedUserIds + uid
                                                }
                                            }
                                        }
                                        Surface(
                                            onClick = toggleUser,
                                            color = if (isSelected) {
                                                colors.boutiqueBlue.copy(alpha = 0.08f)
                                            } else {
                                                colors.pureWhite.copy(alpha = 0f)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("admin_assistant_user_row_$uid")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                if (targetType == AssistantAdminTargetType.SINGLE) {
                                                    RadioButton(
                                                        selected = isSelected,
                                                        onClick = toggleUser,
                                                        colors = RadioButtonDefaults.colors(
                                                            selectedColor = colors.boutiqueNavy
                                                        )
                                                    )
                                                } else {
                                                    Checkbox(
                                                        checked = isSelected,
                                                        onCheckedChange = { toggleUser() },
                                                        colors = CheckboxDefaults.colors(
                                                            checkedColor = colors.boutiqueNavy
                                                        )
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = user.nom.ifBlank { "Utilisateur" },
                                                        color = colors.inkBlack,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val meta = listOfNotNull(
                                                        user.ville.takeIf { it.isNotBlank() },
                                                        user.whatsapp.takeIf { it.isNotBlank() },
                                                        user.email.takeIf { it.isNotBlank() }
                                                    ).joinToString(" · ")
                                                    if (meta.isNotBlank()) {
                                                        Text(
                                                            text = meta,
                                                            color = colors.cardSubtitle,
                                                            fontSize = 11.5.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                if (user.hasFcmToken) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = colors.greenPrimary.copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            text = "Push prêt",
                                                            color = colors.greenPrimary,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (idx < filteredUsers.take(30).lastIndex) {
                                            HorizontalDivider(color = colors.fieldBorderDefault.copy(alpha = 0.5f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(stringResource(R.string.admin_assistant_title_label)) },
                        placeholder = { Text(stringResource(R.string.admin_assistant_title_placeholder)) },
                        trailingIcon = { SmallWhiteAudioIcon(spokenText = stringResource(R.string.admin_assistant_title_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_assistant_title_input")
                    )

                    OutlinedTextField(
                        value = bodyInput,
                        onValueChange = { bodyInput = it },
                        label = { Text(stringResource(R.string.admin_assistant_body_label)) },
                        placeholder = { Text(stringResource(R.string.admin_assistant_body_placeholder)) },
                        trailingIcon = { SmallWhiteAudioIcon(spokenText = stringResource(R.string.admin_assistant_body_label)) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_assistant_body_input")
                    )

                    Button(
                        enabled = canSend,
                        onClick = {
                            isSending = true
                            val uids = if (targetType == AssistantAdminTargetType.ALL) {
                                emptyList()
                            } else {
                                selectedUsers.map { it.userId.ifBlank { it.id } }
                            }
                            val labels = if (targetType == AssistantAdminTargetType.ALL) {
                                listOf("Tous les utilisateurs")
                            } else {
                                selectedUsers.map { entry ->
                                    val phoneSuffix = entry.whatsapp.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                                    "${entry.nom.ifBlank { "Utilisateur" }}$phoneSuffix"
                                }
                            }
                            onSendMessage(
                                targetType,
                                uids,
                                labels,
                                messageKind,
                                titleInput.trim(),
                                bodyInput.trim()
                            ) { success ->
                                isSending = false
                                if (success) {
                                    titleInput = ""
                                    bodyInput = ""
                                    if (targetType != AssistantAdminTargetType.ALL) {
                                        selectedUserIds = emptySet()
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (messageKind == AssistantAdminMessageKind.ANNONCE_IMPORTANTE) {
                                colors.brandOrange
                            } else {
                                colors.greenPrimary
                            },
                            contentColor = colors.pureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("admin_assistant_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.admin_assistant_send_cta),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.admin_assistant_history_title, sentMessages.size),
                color = colors.pureWhite,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (sentMessages.isEmpty()) {
                EmptyAdminCard(stringResource(R.string.admin_assistant_history_empty))
            } else {
                sentMessages.forEach { msg ->
                    val isAnnouncement = msg.messageKind == AssistantAdminMessageKind.ANNONCE_IMPORTANTE
                    val targetSummary = when (msg.targetType) {
                        AssistantAdminTargetType.ALL -> stringResource(R.string.admin_assistant_target_all)
                        else -> msg.recipientLabels.ifEmpty { msg.recipientUids }.joinToString(", ")
                    }
                    val dateText = remember(msg.createdAt, msg.updatedAt) {
                        val ts = msg.createdAt ?: msg.updatedAt
                        if (ts != null) dateFormatter.format(ts.toDate()) else ""
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.pureWhite,
                        shadowElevation = 3.dp,
                        border = if (isAnnouncement) {
                            BorderStroke(1.5.dp, colors.brandOrange.copy(alpha = 0.65f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_assistant_history_card_${msg.id}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isAnnouncement) {
                                        colors.brandOrange.copy(alpha = 0.14f)
                                    } else {
                                        colors.boutiqueBlue.copy(alpha = 0.12f)
                                    }
                                ) {
                                    Text(
                                        text = if (isAnnouncement) {
                                            stringResource(R.string.assistant_admin_announcement_badge)
                                        } else {
                                            stringResource(R.string.assistant_admin_message_badge)
                                        },
                                        color = if (isAnnouncement) colors.brandOrange else colors.boutiqueBlue,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (dateText.isNotEmpty()) {
                                        Text(
                                            text = dateText,
                                            color = colors.cardSubtitle,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    val bcId = msg.id.ifBlank { msg.messageId }
                                    if (bcId.isNotBlank()) {
                                        IconButton(
                                            onClick = { broadcastPendingDelete = msg },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("admin_assistant_delete_broadcast_$bcId")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = stringResource(R.string.cd_delete_item),
                                                tint = colors.errorBorder,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = colors.boutiqueNavy,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Pour : $targetSummary",
                                    color = colors.boutiqueNavy,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (msg.title.isNotBlank()) {
                                Text(
                                    text = msg.title,
                                    color = colors.inkBlack,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp
                                )
                            }
                            Text(
                                text = msg.body,
                                color = colors.inkBlack,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    threadPendingDelete?.let { target ->
        val targetUid = target.userId.ifBlank { target.id }
        ConfirmDeleteDialog(
            title = stringResource(R.string.admin_assistant_delete_thread_title),
            message = stringResource(
                R.string.admin_assistant_delete_thread_message,
                target.userName.ifBlank { "Utilisateur" }
            ),
            onConfirm = {
                threadPendingDelete = null
                if (targetUid.isNotBlank()) {
                    onDeleteThread(targetUid)
                }
            },
            onDismiss = { threadPendingDelete = null },
            dialogTag = "admin_delete_assistant_thread_dialog",
            confirmTag = "admin_delete_assistant_thread_confirm",
            cancelTag = "admin_delete_assistant_thread_cancel"
        )
    }

    broadcastPendingDelete?.let { target ->
        val bcId = target.id.ifBlank { target.messageId }
        ConfirmDeleteDialog(
            title = stringResource(R.string.admin_assistant_delete_broadcast_title),
            message = stringResource(R.string.admin_assistant_delete_broadcast_message),
            onConfirm = {
                broadcastPendingDelete = null
                if (bcId.isNotBlank()) {
                    onDeleteSentMessage(bcId)
                }
            },
            onDismiss = { broadcastPendingDelete = null },
            dialogTag = "admin_delete_assistant_broadcast_dialog",
            confirmTag = "admin_delete_assistant_broadcast_confirm",
            cancelTag = "admin_delete_assistant_broadcast_cancel"
        )
    }
}

@Composable
private fun AdminAssistantThreadDetailView(
    targetUserId: String,
    thread: AssistantThread?,
    directoryUser: UserDirectoryEntry?,
    messages: List<AssistantMessage>,
    onBack: () -> Unit,
    onSendReply: (
        messageKind: String,
        title: String,
        body: String,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onDeleteThread: () -> Unit = {},
    onDeleteMessage: (String) -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val listState = rememberLazyListState()
    var replyText by rememberSaveable(targetUserId) { mutableStateOf("") }
    var isAnnouncement by rememberSaveable(targetUserId) { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }
    var showDeleteThreadDialog by remember { mutableStateOf(false) }
    var messagePendingDelete by remember { mutableStateOf<AssistantMessage?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE) }

    BackHandler(onBack = onBack)

    DisposableEffect(targetUserId) {
        ActiveChatTracker.activeAdminThreadUserId = targetUserId
        onDispose {
            if (ActiveChatTracker.activeAdminThreadUserId == targetUserId) {
                ActiveChatTracker.activeAdminThreadUserId = null
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val userName = thread?.userName?.takeIf { it.isNotBlank() }
        ?: directoryUser?.nom?.takeIf { it.isNotBlank() }
        ?: "Utilisateur"
    val userMeta = listOfNotNull(
        (thread?.userVille ?: directoryUser?.ville)?.takeIf { it.isNotBlank() },
        (thread?.userWhatsapp ?: directoryUser?.whatsapp)?.takeIf { it.isNotBlank() },
        (thread?.userEmail ?: directoryUser?.email)?.takeIf { it.isNotBlank() }
    ).joinToString(" · ")

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_assistant_thread_detail_$targetUserId")
    ) {
        // Conversation header card with Back action and user info
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.pureWhite,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_assistant_thread_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.boutiqueNavy
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userName,
                        color = colors.inkBlack,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (userMeta.isNotBlank()) {
                        Text(
                            text = userMeta,
                            color = colors.cardSubtitle,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.greenPrimary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "En direct",
                        color = colors.greenPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(
                    onClick = { showDeleteThreadDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_assistant_thread_detail_delete_$targetUserId")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = colors.errorBorder,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Chronological message thread
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("admin_assistant_thread_messages_list")
        ) {
            if (messages.isEmpty()) {
                item(key = "admin_thread_empty") {
                    EmptyAdminCard("Aucun message échangé dans cette conversation pour le moment.")
                }
            } else {
                items(
                    items = messages,
                    key = { "admin_thread_msg_${it.id.ifBlank { it.messageId }}" }
                ) { msg ->
                    val isAdminSender = msg.senderRole == AssistantSenderRole.ADMIN
                    val isImportant = isAdminSender && msg.messageKind == AssistantAdminMessageKind.ANNONCE_IMPORTANTE
                    val timeText = remember(msg.createdAt) {
                        val ts = msg.createdAt
                        if (ts != null) dateFormat.format(ts.toDate()) else ""
                    }
                    Row(
                        horizontalArrangement = if (isAdminSender) Arrangement.End else Arrangement.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = if (isAdminSender) 18.dp else 4.dp,
                                topEnd = if (isAdminSender) 4.dp else 18.dp,
                                bottomStart = 18.dp,
                                bottomEnd = 18.dp
                            ),
                            color = if (isAdminSender) colors.chatBubbleSentBg else colors.pureWhite,
                            border = if (isImportant) {
                                BorderStroke(1.5.dp, colors.brandOrange)
                            } else {
                                null
                            },
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .testTag("admin_thread_msg_${msg.id.ifBlank { msg.messageId }}")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isAdminSender) "Administration RELATION MG" else msg.senderName.ifBlank { userName },
                                        color = if (isImportant) colors.brandOrange else colors.boutiqueNavy,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isImportant) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = colors.brandOrange.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.assistant_admin_announcement_badge),
                                                color = colors.brandOrange,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 9.5.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    val msgKey = msg.id.ifBlank { msg.messageId }
                                    if (msgKey.isNotBlank()) {
                                        IconButton(
                                            onClick = { messagePendingDelete = msg },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("admin_thread_delete_msg_$msgKey")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = stringResource(R.string.cd_delete_item),
                                                tint = colors.errorBorder.copy(alpha = 0.8f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                if (msg.title.isNotBlank()) {
                                    Text(
                                        text = msg.title,
                                        color = colors.inkBlack,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.5.sp
                                    )
                                }
                                Text(
                                    text = msg.body,
                                    color = colors.inkBlack,
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                )
                                if (timeText.isNotEmpty()) {
                                    Text(
                                        text = timeText,
                                        color = colors.cardSubtitle,
                                        fontSize = 10.5.sp,
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Admin reply composer
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.pureWhite,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isAnnouncement,
                        onClick = { isAnnouncement = false },
                        label = { Text(stringResource(R.string.admin_assistant_kind_message), fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.boutiqueBlue,
                            selectedLabelColor = colors.pureWhite,
                            containerColor = colors.fieldWhitePressed,
                            labelColor = colors.inkBlack
                        )
                    )
                    FilterChip(
                        selected = isAnnouncement,
                        onClick = { isAnnouncement = true },
                        label = { Text(stringResource(R.string.admin_assistant_kind_announcement), fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.brandOrange,
                            selectedLabelColor = colors.pureWhite,
                            containerColor = colors.fieldWhitePressed,
                            labelColor = colors.inkBlack
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.fieldWhitePressed,
                        border = BorderStroke(1.dp, colors.fieldBorderDefault),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            if (replyText.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.admin_assistant_reply_placeholder),
                                    color = colors.fieldPlaceholder,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp)
                                )
                            }
                            BasicTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences
                                ),
                                cursorBrush = SolidColor(colors.inkBlack),
                                textStyle = TextStyle(
                                    color = colors.inkBlack,
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_assistant_reply_input")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            val toSend = replyText.trim()
                            if (toSend.isNotEmpty() && !isSending) {
                                isSending = true
                                val kind = if (isAnnouncement) {
                                    AssistantAdminMessageKind.ANNONCE_IMPORTANTE
                                } else {
                                    AssistantAdminMessageKind.MESSAGE
                                }
                                onSendReply(kind, "", toSend) { ok ->
                                    isSending = false
                                    if (ok) {
                                        replyText = ""
                                    }
                                }
                            }
                        },
                        enabled = !isSending && replyText.isNotBlank(),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (isAnnouncement) colors.brandOrange else colors.greenPrimary,
                            contentColor = colors.pureWhite,
                            disabledContainerColor = colors.greenPrimary.copy(alpha = 0.4f),
                            disabledContentColor = colors.pureWhite
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("admin_assistant_reply_send")
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                color = colors.pureWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.admin_assistant_send_reply_cta)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteThreadDialog) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.admin_assistant_delete_thread_title),
            message = stringResource(R.string.admin_assistant_delete_thread_message, userName),
            onConfirm = {
                showDeleteThreadDialog = false
                onDeleteThread()
            },
            onDismiss = { showDeleteThreadDialog = false },
            dialogTag = "admin_delete_thread_detail_dialog",
            confirmTag = "admin_delete_thread_detail_confirm",
            cancelTag = "admin_delete_thread_detail_cancel"
        )
    }

    messagePendingDelete?.let { targetMsg ->
        val msgKey = targetMsg.id.ifBlank { targetMsg.messageId }
        ConfirmDeleteDialog(
            title = stringResource(R.string.assistant_delete_msg_title),
            message = stringResource(R.string.assistant_delete_msg_message),
            onConfirm = {
                messagePendingDelete = null
                if (msgKey.isNotBlank()) {
                    onDeleteMessage(msgKey)
                }
            },
            onDismiss = { messagePendingDelete = null },
            dialogTag = "admin_delete_msg_dialog",
            confirmTag = "admin_delete_msg_confirm",
            cancelTag = "admin_delete_msg_cancel"
        )
    }
}

@Composable
private fun EmptyAdminCard(message: String) {
    val colors = LocalRelationColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.pureWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            color = colors.cardSubtitle,
            modifier = Modifier.padding(18.dp)
        )
    }
}


